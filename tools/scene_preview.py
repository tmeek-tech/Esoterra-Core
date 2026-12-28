#!/usr/bin/env python3
"""Scene preview: a structure of many blocks (a Ponder schematic, or blocks set out in a script) drawn as the game would
show it, in seconds and without the game, for judging a multiblock's look while drawing it: every block's model as its
block state picks it (variants and multipart, x and y turns, each model's render type), drawn with look_preview's
renderer from 30 degrees above. Not drawn: block entity renderers and Flywheel visuals (chests, turning shafts, a
target wheel), connected textures, animations, the sky's light (only the game's face shading).

  python3 tools/scene_preview.py cyclotron/intro             a schematic by its path under ponder/
  python3 tools/scene_preview.py some/file.nbt               any structure file
Options: --view se|nw|sw|ne (repeatable; default se and nw), --az DEG --el DEG (a camera of one's own), --scale N
  (pixels per model unit, default 3), --hide ID (blocks not to draw, globs work; repeatable), --out FILE.png (default
  build/scene-preview/<name>.png). Prints the picture's path.

From a script: render_blocks({(x, y, z): (id, {property: value}), ...}, view='se', scale=3) gives a PIL image, with
blocks set out as gen_assets' save_structure takes them.
"""
import argparse
import fnmatch
import gzip
import math
import struct
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import look_preview as L  # noqa: E402

ROOT = L.ROOT
BG = (36, 38, 43)


def read_nbt(data):
    """A gzipped (or plain) NBT file as Python values: compounds as dicts, lists and arrays as lists."""
    if data[:2] == b'\x1f\x8b':
        data = gzip.decompress(data)
    at = 0

    def take(fmt, n):
        nonlocal at
        v = struct.unpack_from('>' + fmt, data, at)[0]
        at += n
        return v

    def text():
        nonlocal at
        n = take('H', 2)
        s = data[at:at + n].decode('utf-8', 'replace')
        at += n
        return s

    def payload(t):
        nonlocal at
        if t == 1:
            return take('b', 1)
        if t == 2:
            return take('h', 2)
        if t == 3:
            return take('i', 4)
        if t == 4:
            return take('q', 8)
        if t == 5:
            return take('f', 4)
        if t == 6:
            return take('d', 8)
        if t == 7:
            n = take('i', 4)
            b = list(data[at:at + n])
            at += n
            return b
        if t == 8:
            return text()
        if t == 9:
            et, n = take('b', 1), take('i', 4)
            return [payload(et) for _ in range(n)]
        if t == 10:
            out = {}
            while True:
                tt = take('b', 1)
                if tt == 0:
                    return out
                name = text()
                out[name] = payload(tt)
        if t == 11:
            return [take('i', 4) for _ in range(take('i', 4))]
        if t == 12:
            return [take('q', 8) for _ in range(take('i', 4))]
        raise ValueError(f'unknown NBT tag {t} at {at}')

    t = take('b', 1)
    text()
    return payload(t)


def structure_blocks(path):
    """A structure file's blocks as {(x, y, z): (id, properties)}."""
    nbt = read_nbt(Path(path).read_bytes())
    palette = [(p['Name'], {k: str(v) for k, v in p.get('Properties', {}).items()}) for p in nbt['palette']]
    return {tuple(b['pos']): palette[b['state']] for b in nbt['blocks']}


def matches(when, props):
    if not when:
        return True
    if 'OR' in when:
        return any(matches(w, props) for w in when['OR'])
    if 'AND' in when:
        return all(matches(w, props) for w in when['AND'])
    return all(str(props.get(k, '')).lower() in str(v).lower().split('|') for k, v in when.items())


def look_at(x, y, z):
    """A number for where a block stands, to pick among its looks: any, but always the same for the same place."""
    h = (x * 73856093 ^ y * 19349663 ^ z * 83492791) & 0xffffffff
    return (h ^ h >> 13) * 0x5bd1e995 >> 7 & 0xffff


def state_models(assets, block, props, look=0):
    """The models a block state draws: [(model id, x turn, y turn)]. Of a list of looks the game picks among by where
    the block stands, the one numbered look (counted round)."""
    ns, path = L.split_id(block, 'minecraft')
    bs = assets.json(f'{ns}/blockstates/{path}.json')
    if not bs:
        return []
    pick = lambda v: [m for m in v for _ in range(m.get('weight', 1))][look % sum(m.get('weight', 1) for m in v)] \
        if isinstance(v, list) else v
    out = []
    for key, v in (bs.get('variants') or {}).items():
        pairs = [kv.split('=', 1) for kv in key.split(',') if kv]
        if all(str(props.get(k, '')).lower() == val.lower() for k, val in pairs):
            out.append(pick(v))
            break
    for part in bs.get('multipart', []):
        if matches(part.get('when'), props):
            out.append(pick(part['apply']))
    return [(m['model'], int(m.get('x', 0)), int(m.get('y', 0))) for m in out]


class Scene:
    def __init__(self, assets=None):
        self.assets = assets or L.Assets()
        self.textures = L.Textures(self.assets)
        self.ns = L.mod_id() or 'minecraft'
        self.models = {}

    def model(self, ident):
        if ident not in self.models:
            self.models[ident] = L.Model(self.assets, ident if ':' in ident else 'minecraft:' + ident, self.ns)
        return self.models[ident]

    def quads(self, blocks, hide=()):
        out = []
        for (x, y, z), state in sorted(blocks.items()):
            block, props = state[0], {k: str(v) for k, v in (state[1] if len(state) > 1 else {}).items()}
            if block.endswith(':air') or any(fnmatch.fnmatch(block, h) or fnmatch.fnmatch(block.split(':')[-1], h)
                                             for h in hide):
                continue
            for ident, bx, by in state_models(self.assets, block, props, look_at(x, y, z)):
                m = self.model(ident)
                for el in m.elements:
                    for corners, *rest in L.element_quads(el, m, self.ns, bx, by):
                        moved = [(c[0] + 16 * x, c[1] + 16 * y, c[2] + 16 * z) for c in corners]
                        out.append((moved, *rest, m.render_type))
        return out

    def render(self, blocks, view='se', scale=3, hide=(), az=None, el=None):
        cam = None
        if az is not None:
            e = math.radians(30 if el is None else el)
            c = (math.cos(e) * math.sin(math.radians(az)), math.sin(e), math.cos(e) * math.cos(math.radians(az)))
            fwd = np.array([-c[0], -c[1], -c[2]])
            right = np.cross(fwd, [0, 1, 0])
            right /= np.linalg.norm(right)
            cam = (right, np.cross(right, fwd), fwd)
        img = L.render(self.quads(blocks, hide), self.textures, view, scale, fit=True, cam=cam)
        back = Image.new('RGBA', img.size, BG + (255,))
        back.alpha_composite(img)
        return back


_scene = None


def render_blocks(blocks, view='se', scale=3, hide=(), az=None, el=None):
    global _scene
    _scene = _scene or Scene()
    return _scene.render(blocks, view, scale, hide, az, el)


def side_by_side(images, gap=12):
    w = sum(i.width for i in images) + gap * (len(images) - 1)
    h = max(i.height for i in images)
    out = Image.new('RGBA', (w, h), BG + (255,))
    x = 0
    for i in images:
        out.paste(i, (x, (h - i.height) // 2))
        x += i.width + gap
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    ap.add_argument('structure')
    ap.add_argument('--view', action='append')
    ap.add_argument('--az', type=float)
    ap.add_argument('--el', type=float)
    ap.add_argument('--scale', type=float, default=3)
    ap.add_argument('--hide', action='append', default=[])
    ap.add_argument('--out')
    a = ap.parse_args(argv)
    path = Path(a.structure)
    if not path.is_file():
        path = L.ASSETS / (L.mod_id() or 'minecraft') / 'ponder' / (a.structure + '.nbt')
    blocks = structure_blocks(path)
    scene = Scene()
    if a.az is not None:
        pics = [scene.render(blocks, scale=a.scale, hide=a.hide, az=a.az, el=a.el)]
    else:
        pics = [scene.render(blocks, v, a.scale, a.hide) for v in (a.view or ['se', 'nw'])]
    out = Path(a.out) if a.out else ROOT / 'build/scene-preview' / (a.structure.replace('/', '_').replace('.nbt', '')
                                                                   + '.png')
    out.parent.mkdir(parents=True, exist_ok=True)
    side_by_side(pics).convert('RGB').save(out)
    print(out)


if __name__ == '__main__':
    main()
