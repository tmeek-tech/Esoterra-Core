#!/usr/bin/env python3
"""
Finds z-fighting in Esoterra: Core's models (0.62.0, Taran: "Can you find and fix any z fighting issues?"): two faces
drawn together that lie in one plane, face the same way and overlap, so the game draws both at the same depth and they
flicker in stripes as the camera moves. Run from the repository root, once the mod has compiled (it reads vanilla's,
Create's and Power Grid's models and textures out of Gradle's caches):

    python3 tools/check_zfight.py              # every fight, worst first
    python3 tools/check_zfight.py --all        # also the faces that overlap but cannot be seen to fight
    python3 tools/check_zfight.py --json out.json

What it looks at:
- every block and item model of the mod's, with the elements, textures and loader it inherits (Create's and
  vanilla's parents included), element rotations (rescale too) and Forge's OBJ meshes and composite models;
- every multipart blockstate, across each two parts that can show together (their `when`s can both hold), each part
  turned as the blockstate turns it.

A pair is reported when both faces are in one plane (or under NEAR pixels apart: a 24-bit depth buffer with Minecraft's
near plane of 0.05 blocks splits two faces 0.01 px apart only within about 16 blocks, 0.1 px within about 50) and
their overlap shows different pixels: where either face's texel is see-through (alpha under 0.1, cut out), or both
show the same colour with the same tint and shading, nothing can be seen to fight.

Two faces with exactly the same corners are a stacked overlay, as vanilla's grass block draws its tinted sides: both
have the same depth at every pixel, so the one drawn second always wins and nothing flickers. They are listed as
`stacked`, not as fights, unless both are translucent.

Not covered (look at these by hand): quads made in code (block entity renderers, Flywheel visuals, baked models in
src/main/java/com/mcremix/client), fluids drawn inside glass or tanks, faces of two neighbouring blocks, and the
off-roader's quads (models/entity/offroader.json, each part in its own frame). A machine whose item model is drawn
whole (the Bessemer converter, the arc furnace, the bellows, the crucible, the pressurizer, the coil winder, the
rocket's sections) has its moving parts checked at rest that way.
"""
import argparse
import glob
import io
import json
import math
import os
import re
import sys
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
MOD = 'esoterra_core'

NEAR = 0.1          # pixels: faces this close (and parallel) are checked as well as faces in one plane
CLOSE = 0.02        # pixels: closer than this fights within about 20 blocks ('near'); farther only far off ('far')
EPS = 1e-4          # pixels: closer than this is the same plane
MIN_AREA = 1e-3     # square pixels: smaller overlaps are edges touching
ALPHA_CUT = 0.1     # a cut-out layer discards texels under this alpha
COLOUR_TOL = 6      # 0..255: colours closer than this in every channel look the same

DIRS = {
    'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1),
    'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0),
}


# --- where models and textures come from -------------------------------------------------------------------------

def gradle_properties():
    props = {}
    with open(os.path.join(ROOT, 'gradle.properties')) as f:
        for line in f:
            line = line.strip()
            if line and not line.startswith('#') and '=' in line:
                k, v = line.split('=', 1)
                props[k.strip()] = v.strip()
    return props


def build_number(path):
    return [int(n) for n in re.findall(r'\d+', os.path.basename(path))]


def gradle_jar(*patterns):
    home = os.path.expanduser('~/.gradle/caches')
    for p in patterns:
        found = glob.glob(os.path.join(home, p), recursive=True)
        if found:
            return zipfile.ZipFile(max(found, key=build_number))
    return None


class Sources:
    """Reads assets/<namespace>/... from the mod's resources first, then from vanilla's, Create's and Power Grid's
    jars (and any other jar given)."""

    def __init__(self, extra_jars=()):
        props = gradle_properties()
        mc, create = props['minecraft_version'], props['create_version'].rstrip('+')
        self.jars = [j for j in (
            gradle_jar(f'neoformruntime/artifacts/minecraft_{mc}_client.jar', f'**/client-{mc}*.jar'),
            gradle_jar(f'modules-2/files-2.1/com.simibubi.create/create-{mc}/{create}*/**/'
                       f'create-{mc}-{create}*-slim.jar'),
            gradle_jar('modules-2/files-2.1/maven.modrinth/power-grid/**/power-grid-*.jar'),
        ) if j is not None]
        self.jars += [zipfile.ZipFile(p) for p in extra_jars]
        if len(self.jars) < 3:
            print('check_zfight: some jars are missing from the Gradle cache (run ./gradlew compileJava first); '
                  'models with their parents can not be checked', file=sys.stderr)
        self.names = [set(j.namelist()) for j in self.jars]
        self._cache = {}

    def read(self, path):
        """Bytes of assets/<path>, or None."""
        if path in self._cache:
            return self._cache[path]
        data = None
        local = os.path.join(ASSETS, path)
        if os.path.isfile(local):
            with open(local, 'rb') as f:
                data = f.read()
        else:
            for jar, names in zip(self.jars, self.names):
                if 'assets/' + path in names:
                    data = jar.read('assets/' + path)
                    break
        self._cache[path] = data
        return data


def split_id(rid, default=MOD):
    if ':' in rid:
        ns, path = rid.split(':', 1)
    else:
        ns, path = 'minecraft', rid
    return ns, path


# --- textures ------------------------------------------------------------------------------------------------------

class Textures:
    def __init__(self, sources):
        self.sources = sources
        self._cache = {}

    def get(self, tex):
        """(pixels, width, frame height) of a texture id, its first frame only; None if missing."""
        if tex in self._cache:
            return self._cache[tex]
        ns, path = split_id(tex)
        data = self.sources.read(f'{ns}/textures/{path}.png')
        result = None
        if data is not None:
            img = Image.open(io.BytesIO(data)).convert('RGBA')
            w, h = img.size
            fh = min(w, h) if h > w else h   # an animation strip: its first square frame
            result = (img.load(), w, fh)
        self._cache[tex] = result
        return result

    def sample(self, tex, u, v):
        """RGBA at (u, v) in 0..16 texture pixels; None when the texture is missing."""
        got = self.get(tex)
        if got is None:
            return None
        px, w, h = got
        x = min(max(int(math.floor(u / 16.0 * w)), 0), w - 1)
        y = min(max(int(math.floor(v / 16.0 * h)), 0), h - 1)
        return px[x, y]


# --- models -----------------------------------------------------------------------------------------------------------

class Box:
    """An element as a solid: a point strictly inside one whose six faces are all drawn can't be seen."""
    __slots__ = ('f', 't', 'rot', 'x', 'y', 'closed', 'lo', 'hi', 'key')

    def __init__(self, f, t, rot, x, y, closed, key):
        self.f, self.t, self.rot, self.x, self.y, self.closed, self.key = f, t, rot, x, y, closed, key
        pts = []
        for cx in (f[0], t[0]):
            for cy in (f[1], t[1]):
                for cz in (f[2], t[2]):
                    pts.append(variant_turn(element_rotation((cx, cy, cz), rot), x, y))
        self.lo = tuple(min(p[i] for p in pts) for i in range(3))
        self.hi = tuple(max(p[i] for p in pts) for i in range(3))

    def contains(self, p, margin=1e-3):
        if any(p[i] <= self.lo[i] + margin or p[i] >= self.hi[i] - margin for i in range(3)):
            return False
        q = unturn(p, self.x, self.y)
        q = element_unrotation(q, self.rot)
        return all(self.f[i] + margin < q[i] < self.t[i] - margin for i in range(3))


class Quad:
    __slots__ = ('verts', 'normal', 'uvs', 'texture', 'tint', 'shade', 'layer', 'where', 'part', 'key', 'owner',
                 'element')

    def __init__(self, verts, normal, uvs, texture, tint, shade, layer, where, part=0, key=None, owner=None,
                 element=None):
        self.verts = verts       # four (or more, for OBJ polygons) corners in pixels, in order round the face
        self.normal = normal
        self.uvs = uvs           # one (u, v) in 0..16 per corner, or None (textures not compared)
        self.texture = texture   # resolved texture id, or None
        self.tint = tint
        self.shade = shade
        self.layer = layer
        self.where = where       # text naming the model, element and face
        self.part = part         # which multipart part (or composite child) it came from
        self.key = key           # (part, element) to skip pairs within one element
        self.owner = owner       # the model whose elements these are (a parent's, for a texture swap)
        self.element = element   # (owner, element index): which element of the owner's


def vsub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def vdot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def vcross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def vnorm(a):
    d = math.sqrt(vdot(a, a))
    return (a[0] / d, a[1] / d, a[2] / d) if d > 1e-12 else (0.0, 0.0, 0.0)


def rot_axis(p, axis, angle_deg, origin=(8.0, 8.0, 8.0)):
    """Turns p by angle_deg about an axis through origin, right-handed (as JOML's rotationAxis)."""
    a = math.radians(angle_deg)
    c, s = math.cos(a), math.sin(a)
    x, y, z = p[0] - origin[0], p[1] - origin[1], p[2] - origin[2]
    if axis == 'x':
        x, y, z = x, y * c - z * s, y * s + z * c
    elif axis == 'y':
        x, y, z = x * c + z * s, y, -x * s + z * c
    else:
        x, y, z = x * c - y * s, x * s + y * c, z
    return (x + origin[0], y + origin[1], z + origin[2])


def snap(v):
    """Rounds away the float dust of a quarter turn."""
    return tuple(round(c, 6) for c in v)


# FaceInfo's corner order for each face, as (x from min or max, y, z)
FACE_CORNERS = {
    'down': [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)],
    'up': [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    'north': [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
    'south': [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    'west': [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)],
    'east': [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)],
}


def default_uv(face, f, t):
    """BlockElement.uvsByFace: a face's UVs when the model gives none."""
    if face == 'down':
        return [f[0], 16 - t[2], t[0], 16 - f[2]]
    if face == 'up':
        return [f[0], f[2], t[0], t[2]]
    if face == 'north':
        return [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]]
    if face == 'south':
        return [f[0], 16 - t[1], t[0], 16 - f[1]]
    if face == 'west':
        return [f[2], 16 - t[1], t[2], 16 - f[1]]
    return [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]


def corner_uv(uv, rotation, i):
    """BlockFaceUV.getU/getV for corner i."""
    k = (i + rotation // 90) % 4
    u = uv[0] if k in (0, 1) else uv[2]
    v = uv[1] if k in (0, 3) else uv[3]
    return (u, v)


RESCALE_22_5 = 1.0 / math.cos(math.radians(22.5)) - 1.0
RESCALE_45 = 1.0 / math.cos(math.radians(45.0)) - 1.0


def element_rotation(p, rot):
    if not rot or not rot.get('angle'):
        return p
    axis, angle = rot['axis'], float(rot['angle'])
    origin = tuple(float(c) for c in rot.get('origin', (8, 8, 8)))
    q = rot_axis(p, axis, angle, origin)
    if rot.get('rescale'):
        r = RESCALE_22_5 if abs(angle) == 22.5 else RESCALE_45
        scale = {'x': (1, 1 + r, 1 + r), 'y': (1 + r, 1, 1 + r), 'z': (1 + r, 1 + r, 1)}[axis]
        q = tuple(origin[i] + (q[i] - origin[i]) * scale[i] for i in range(3))
    return q


def element_unrotation(p, rot):
    if not rot or not rot.get('angle'):
        return p
    axis, angle = rot['axis'], float(rot['angle'])
    origin = tuple(float(c) for c in rot.get('origin', (8, 8, 8)))
    if rot.get('rescale'):
        r = RESCALE_22_5 if abs(angle) == 22.5 else RESCALE_45
        scale = {'x': (1, 1 + r, 1 + r), 'y': (1 + r, 1, 1 + r), 'z': (1 + r, 1 + r, 1)}[axis]
        p = tuple(origin[i] + (p[i] - origin[i]) / scale[i] for i in range(3))
    return rot_axis(p, axis, -angle, origin)


def element_normal(n, rot):
    if not rot or not rot.get('angle'):
        return n
    return rot_axis(n, rot['axis'], float(rot['angle']), (0.0, 0.0, 0.0))


def variant_turn(p, x, y, origin=(8.0, 8.0, 8.0)):
    """BlockModelRotation: x first (by -x about X), then y (by -y about Y), about the block's middle."""
    if x:
        p = rot_axis(p, 'x', -x, origin)
    if y:
        p = rot_axis(p, 'y', -y, origin)
    return p


def unturn(p, x, y, origin=(8.0, 8.0, 8.0)):
    if y:
        p = rot_axis(p, 'y', y, origin)
    if x:
        p = rot_axis(p, 'x', x, origin)
    return p


class Models:
    def __init__(self, sources):
        self.sources = sources
        self._raw = {}

    def raw(self, mid):
        if mid in self._raw:
            return self._raw[mid]
        ns, path = split_id(mid)
        data = self.sources.read(f'{ns}/models/{path}.json')
        m = json.loads(data) if data is not None else None
        self._raw[mid] = m
        return m

    def chain(self, mid, inline=None):
        """The model and its parents, child first."""
        out, seen = [], set()
        m = inline if inline is not None else self.raw(mid)
        while m is not None:
            out.append(m)
            parent = m.get('parent')
            if not parent or parent in seen or parent.startswith('builtin/'):
                break
            seen.add(parent)
            m = self.raw(parent)
        return out

    def resolve(self, mid, inline=None):
        """Textures, elements, loader and layer of a model as the game bakes it."""
        chain = self.chain(mid, inline)
        textures = {}
        for m in reversed(chain):
            textures.update(m.get('textures', {}))
        elements = next((m['elements'] for m in chain if 'elements' in m), None)
        owner = mid
        if inline is None:
            cur = mid
            for m in chain:
                if 'elements' in m:
                    owner = cur
                    break
                cur = m.get('parent')
        loader = next((m['loader'] for m in chain if 'loader' in m), None)
        layer = next((m['render_type'] for m in chain if 'render_type' in m), None)
        obj = next((m for m in chain if m.get('loader') == 'forge:obj'), None)
        composite = next((m for m in chain if m.get('loader') == 'forge:composite'), None)
        return {'textures': textures, 'elements': elements, 'loader': loader, 'layer': layer, 'obj': obj,
                'composite': composite, 'chain': chain, 'owner': owner}


def resolve_texture(textures, ref, depth=0):
    if ref is None or depth > 16:
        return None
    if ref.startswith('#'):
        return resolve_texture(textures, textures.get(ref[1:]), depth + 1)
    return ref


def world_uv(direction, p):
    """The UV a face with no `uv` of its own shows at world point p under uvlock: its default UV, laid on the world."""
    x, y, z = p
    return {'up': (x, z), 'down': (x, 16 - z), 'north': (16 - x, 16 - y), 'south': (x, 16 - y),
            'west': (z, 16 - y), 'east': (16 - z, 16 - y)}[direction]


def direction_of(n):
    return max(DIRS, key=lambda d: vdot(DIRS[d], n))


def model_quads(models, mid, x=0, y=0, part=0, inline=None, where=None, layer=None, boxes=None, uvlock=False):
    """Every quad a model draws, turned as a blockstate turns it; solid elements go into `boxes`."""
    if boxes is None:
        boxes = []
    r = models.resolve(mid, inline)
    where = where or mid
    layer = r['layer'] or layer
    quads = []
    if r['composite'] is not None:
        children = r['composite'].get('children', {})
        for i, (name, child) in enumerate(sorted(children.items())):
            if isinstance(child, str):
                quads += model_quads(models, child, x, y, part, where=f'{where}[{name}]', layer=layer, boxes=boxes,
                                     uvlock=uvlock)
            else:
                quads += model_quads(models, None, x, y, part, inline=child, where=f'{where}[{name}]', layer=layer,
                                     boxes=boxes, uvlock=uvlock)
        return quads
    if r['obj'] is not None:
        return obj_quads(models, r, x, y, part, where, layer)
    if not r['elements']:
        return quads
    for ei, el in enumerate(r['elements']):
        f = [float(c) for c in el['from']]
        t = [float(c) for c in el['to']]
        rot = el.get('rotation')
        shade = el.get('shade', True)
        faces = el.get('faces', {})
        # a box with all six faces, or five (the sixth against a neighbour, as Create leaves them), hides what is in it
        closed = len(faces) >= 5 and all(f[i] < t[i] for i in range(3))
        boxes.append(Box(f, t, rot, x, y, closed, (part, where, ei)))
        for face, spec in faces.items():
            corners = []
            for c in FACE_CORNERS[face]:
                p = (t[0] if c[0] else f[0], t[1] if c[1] else f[1], t[2] if c[2] else f[2])
                p = element_rotation(p, rot)
                p = variant_turn(p, x, y)
                corners.append(snap(p))
            n = variant_turn(element_normal(DIRS[face], rot), x, y, (0.0, 0.0, 0.0))
            if uvlock and (x or y) and not spec.get('uv') and not (rot and rot.get('angle')):
                world = direction_of(n)
                uvs = [world_uv(world, c) for c in corners]
            else:
                uv = spec.get('uv') or default_uv(face, f, t)
                rotation = int(spec.get('rotation', 0))
                uvs = [corner_uv(uv, rotation, i) for i in range(4)]
            tex = resolve_texture(r['textures'], spec.get('texture'))
            quads.append(Quad(corners, vnorm(n), uvs, tex, spec.get('tintindex'), shade, layer,
                              f'{where} #{ei} {face}', part, (part, where, ei), r['owner'], (r['owner'], ei, face)))
    return quads


def obj_quads(models, r, x, y, part, where, layer):
    spec = r['obj']
    ns, path = split_id(spec['model'])
    data = models.sources.read(f'{ns}/{path}')
    if data is None:
        return []
    flip_v = spec.get('flip_v', False)
    textures = r['textures']
    v, vt, quads = [], [], []
    material = None
    for line in data.decode('utf-8', 'replace').splitlines():
        bits = line.split()
        if not bits:
            continue
        if bits[0] == 'v':
            v.append(tuple(float(c) * 16.0 for c in bits[1:4]))
        elif bits[0] == 'vt':
            vt.append((float(bits[1]), float(bits[2])))
        elif bits[0] == 'usemtl':
            material = bits[1]
        elif bits[0] == 'f':
            pts, uvs = [], []
            for b in bits[1:]:
                idx = b.split('/')
                p = v[int(idx[0]) - 1]
                pts.append(snap(variant_turn(p, x, y)))
                if len(idx) > 1 and idx[1]:
                    u, vv = vt[int(idx[1]) - 1]
                    uvs.append((u * 16.0, (vv if flip_v else 1.0 - vv) * 16.0))
            if len(pts) < 3:
                continue
            n = vnorm(vcross(vsub(pts[1], pts[0]), vsub(pts[2], pts[0])))
            if n == (0.0, 0.0, 0.0):
                continue
            tex = resolve_texture(textures, '#' + material) if material else None
            if tex is None and material:
                tex = resolve_texture(textures, textures.get(material))
            quads.append(Quad(pts, n, uvs if len(uvs) == len(pts) else None, tex, None, True, layer,
                              f'{where} (obj {material})', part, (part, where, 'obj')))
    return quads


# --- geometry of two faces ----------------------------------------------------------------------------------------

def plane_basis(n):
    a = (1.0, 0.0, 0.0) if abs(n[0]) < 0.9 else (0.0, 1.0, 0.0)
    u = vnorm(vcross(n, a))
    w = vcross(n, u)
    return u, w


def to2d(pts, u, w):
    return [(vdot(p, u), vdot(p, w)) for p in pts]


def area2d(poly):
    s = 0.0
    for i in range(len(poly)):
        x0, y0 = poly[i]
        x1, y1 = poly[(i + 1) % len(poly)]
        s += x0 * y1 - x1 * y0
    return s / 2.0


def ccw(poly):
    return poly if area2d(poly) >= 0 else list(reversed(poly))


def clip(subject, clipper):
    """Sutherland-Hodgman: the part of convex `subject` inside convex, anticlockwise `clipper`."""
    out = subject
    for i in range(len(clipper)):
        if not out:
            break
        a, b = clipper[i], clipper[(i + 1) % len(clipper)]
        inp, out = out, []

        def inside(p):
            return (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]) >= -1e-9

        def cross_point(p, q):
            dx1, dy1 = q[0] - p[0], q[1] - p[1]
            dx2, dy2 = b[0] - a[0], b[1] - a[1]
            den = dx1 * dy2 - dy1 * dx2
            if abs(den) < 1e-12:
                return q
            tt = ((a[0] - p[0]) * dy2 - (a[1] - p[1]) * dx2) / den
            return (p[0] + tt * dx1, p[1] + tt * dy1)

        for j in range(len(inp)):
            p, q = inp[j], inp[(j + 1) % len(inp)]
            if inside(q):
                if not inside(p):
                    out.append(cross_point(p, q))
                out.append(q)
            elif inside(p):
                out.append(cross_point(p, q))
    return out


def inside_convex(poly, p):
    for i in range(len(poly)):
        a, b = poly[i], poly[(i + 1) % len(poly)]
        if (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]) < -1e-9:
            return False
    return True


def uv_at(q2d, quv, p):
    """(u, v) at 2D point p on a face, from its first, second and last corners (a parallelogram, or a triangle)."""
    if quv is None:
        return None
    o, a, b = q2d[0], q2d[1], q2d[-1]
    e1 = (b[0] - o[0], b[1] - o[1])
    e2 = (a[0] - o[0], a[1] - o[1])
    den = e1[0] * e2[1] - e1[1] * e2[0]
    if abs(den) < 1e-12:
        return None
    dx, dy = p[0] - o[0], p[1] - o[1]
    s = (dx * e2[1] - dy * e2[0]) / den
    t = (e1[0] * dy - e1[1] * dx) / den
    uo, ua, ub = quv[0], quv[1], quv[-1]
    return (uo[0] + s * (ub[0] - uo[0]) + t * (ua[0] - uo[0]), uo[1] + s * (ub[1] - uo[1]) + t * (ua[1] - uo[1]))


def look(textures, q, uv):
    """What a face shows at a point: ('cut',) where its texel is discarded, else a comparable colour."""
    if q.texture is None or uv is None:
        return ('unknown', q.texture, q.tint, q.shade)
    c = textures.sample(q.texture, uv[0], uv[1])
    if c is None:
        return ('missing', q.texture, round(uv[0], 1), round(uv[1], 1), q.tint, q.shade)
    if c[3] < ALPHA_CUT * 255 and (q.layer or '').split(':')[-1] != 'solid':
        return ('cut',)
    return ('rgba', c, q.tint, q.shade)


def same_look(a, b):
    if a[0] == 'cut' or b[0] == 'cut':
        return True
    if a[0] == 'rgba' and b[0] == 'rgba':
        ca, cb = a[1], b[1]
        return (all(abs(ca[i] - cb[i]) <= COLOUR_TOL for i in range(4)) and a[2] == b[2] and a[3] == b[3])
    return a == b


def compare(textures, qa, qb, boxes=()):
    """A finding for two faces, or None when they do not overlap where they can be seen."""
    if vdot(qa.normal, qb.normal) < 0.9999:
        return None
    n = qa.normal
    gap = abs(vdot(n, qa.verts[0]) - vdot(n, qb.verts[0]))
    if gap > NEAR:
        return None
    # both flat?
    for q in (qa, qb):
        d0 = vdot(n, q.verts[0])
        if any(abs(vdot(n, p) - d0) > EPS for p in q.verts):
            return None
    u, w = plane_basis(n)
    a2, b2 = to2d(qa.verts, u, w), to2d(qb.verts, u, w)
    poly = clip(ccw(a2), ccw(b2))
    if len(poly) < 3:
        return None
    area = abs(area2d(poly))
    if area < MIN_AREA:
        return None
    stacked = gap < EPS and sorted(qa.verts) == sorted(qb.verts)
    # solids that could cover part of the overlap: every closed element but the two faces' own
    da = vdot(n, qa.verts[0])
    xs, ys = [p[0] for p in poly], [p[1] for p in poly]
    lo3 = [min(c) for c in zip(*(qa.verts + qb.verts))]
    hi3 = [max(c) for c in zip(*(qa.verts + qb.verts))]
    covers = [bx for bx in boxes if bx.closed and bx.key not in (qa.key, qb.key)
              and all(bx.lo[i] < hi3[i] + 1e-3 and bx.hi[i] > lo3[i] - 1e-3 for i in range(3))]
    # sample what each face shows across the overlap
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    step = max(0.125, max(x1 - x0, y1 - y0) / 48.0)
    seen = differ = covered = 0
    cpoly = ccw(poly)
    pts = []
    yy = y0 + step / 2
    while yy < y1:
        xx = x0 + step / 2
        while xx < x1:
            if inside_convex(cpoly, (xx, yy)):
                pts.append((xx, yy))
            xx += step
        yy += step
    if not pts:
        pts = [(sum(xs) / len(xs), sum(ys) / len(ys))]
    for p in pts:
        if covers:
            p3 = tuple(p[0] * u[i] + p[1] * w[i] + da * n[i] for i in range(3))
            if any(bx.contains(p3) for bx in covers):
                covered += 1
                continue
        seen += 1
        la = look(textures, qa, uv_at(a2, qa.uvs, p))
        lb = look(textures, qb, uv_at(b2, qb.uvs, p))
        if not same_look(la, lb):
            differ += 1
    translucent = all((q.layer or '').endswith('translucent') for q in (qa, qb))
    if seen == 0:
        kind = 'covered'
    elif differ == 0:
        kind = 'hidden'
    elif stacked and not translucent:
        kind = 'stacked'
    elif gap < EPS:
        kind = 'fight'
    elif gap < CLOSE:
        kind = 'near'
    else:
        kind = 'far'
    return {'kind': kind, 'gap': round(gap, 5), 'area': round(area, 3),
            'differ': round(differ / seen, 3) if seen else 0.0,
            'covered': round(covered / len(pts), 3), 'a': qa.where, 'b': qb.where, 'ta': qa.texture,
            'tb': qb.texture, 'ea': qa.element, 'eb': qb.element,
            'normal': [round(c, 3) for c in n], 'plane': round(vdot(n, qa.verts[0]), 4)}


def pairs_in(quads, compatible=None):
    """Every two faces of different elements that could fight, bucketed by the way they face."""
    buckets = {}
    for q in quads:
        k = tuple(round(c, 2) for c in q.normal)
        buckets.setdefault(k, []).append(q)
    for qs in buckets.values():
        if len(qs) < 2:
            continue
        qs.sort(key=lambda q: vdot(q.normal, q.verts[0]))
        for i in range(len(qs)):
            di = vdot(qs[i].normal, qs[i].verts[0])
            for j in range(i + 1, len(qs)):
                dj = vdot(qs[j].normal, qs[j].verts[0])
                if dj - di > NEAR + 1e-6:
                    break
                a, b = qs[i], qs[j]
                if a.key == b.key:
                    continue
                if compatible is not None and not compatible(a.part, b.part):
                    continue
                yield a, b


# --- blockstates --------------------------------------------------------------------------------------------------

def when_terms(when):
    """A multipart `when` as alternatives, each a {property: set of values}; [] means always."""
    if not when:
        return [{}]
    if 'OR' in when:
        out = []
        for alt in when['OR']:
            out += when_terms(alt)
        return out
    if 'AND' in when:
        terms = [{}]
        for sub in when['AND']:
            new = []
            for t in terms:
                for s in when_terms(sub):
                    merged = dict(t)
                    ok = True
                    for k, vals in s.items():
                        merged[k] = merged[k] & vals if k in merged else vals
                        if not merged[k]:
                            ok = False
                    if ok:
                        new.append(merged)
            terms = new
        return terms
    term = {}
    for k, v in when.items():
        term[k] = set(str(v).lower().split('|'))
    return [term]


def can_both(ta, tb):
    for a in ta:
        for b in tb:
            if all(a[k] & b[k] for k in a if k in b):
                return True
    return False


# --- running it ---------------------------------------------------------------------------------------------------

def mod_models():
    root = os.path.join(ASSETS, MOD, 'models')
    out = []
    for dp, _, fn in os.walk(root):
        for f in fn:
            if f.endswith('.json'):
                rel = os.path.relpath(os.path.join(dp, f), root)[:-5].replace(os.sep, '/')
                out.append(f'{MOD}:{rel}')
    return sorted(out)


def model_findings(models, textures, mid):
    boxes = []
    quads = model_quads(models, mid, boxes=boxes)
    out = []
    for a, b in pairs_in(quads):
        f = compare(textures, a, b, boxes)
        if f:
            f['model'] = mid
            out.append(f)
    return out


def element_pair(f):
    return tuple(sorted([tuple(f['ea'] or ()), tuple(f['eb'] or ())]))


def check_models(models, textures, findings):
    """Each model alone. A fight in elements inherited from another mod's model (a texture swap of Create's) is
    `upstream` when the parent fights there with its own textures too: that is how it looks in that mod as well."""
    theirs = {}
    for mid in mod_models():
        r = models.resolve(mid)
        if r['loader'] == 'forge:fluid_container':
            continue
        found = model_findings(models, textures, mid)
        owner = r['owner']
        if found and owner and not owner.startswith(MOD + ':') and r['elements']:
            if owner not in theirs:
                theirs[owner] = {element_pair(f): f['kind'] for f in model_findings(models, textures, owner)}
            for f in found:
                if theirs[owner].get(element_pair(f)) in ('fight', 'near', 'far'):
                    f['upstream'] = owner
        findings += found


def check_multiparts(models, textures, findings):
    root = os.path.join(ASSETS, MOD, 'blockstates')
    for name in sorted(os.listdir(root)):
        with open(os.path.join(root, name)) as fh:
            state = json.load(fh)
        if 'multipart' not in state:
            continue
        quads, terms, boxes = [], [], []
        for pi, part in enumerate(state['multipart']):
            apply = part['apply']
            first = apply[0] if isinstance(apply, list) else apply
            terms.append(when_terms(part.get('when')))
            quads += model_quads(models, first['model'], first.get('x', 0), first.get('y', 0), part=pi,
                                 where=f"{first['model']}(x{first.get('x', 0)} y{first.get('y', 0)}) part {pi}",
                                 boxes=boxes, uvlock=first.get('uvlock', False))
        seen = set()
        for a, b in pairs_in(quads, lambda pa, pb: pa != pb and can_both(terms[pa], terms[pb])):
            # a box covers only when its part can show with both faces' parts
            cover = [bx for bx in boxes if can_both(terms[bx.key[0]], terms[a.part])
                     and can_both(terms[bx.key[0]], terms[b.part])]
            f = compare(textures, a, b, cover)
            if f:
                key = (f['a'], f['b'])
                if key in seen:
                    continue
                seen.add(key)
                f['model'] = f'blockstate {MOD}:{name[:-5]}'
                findings.append(f)


ORDER = {'fight': 0, 'near': 1, 'far': 2, 'stacked': 3, 'hidden': 4, 'covered': 5}
SHOWN = ('fight', 'near')


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    ap.add_argument('--all', action='store_true', help='also list far fights, fights inherited from another mod\'s '
                                                       'model and overlaps nobody can see fighting')
    ap.add_argument('--json', help='write every finding to this file')
    ap.add_argument('--jar', action='append', default=[], help='another jar to read parents and textures from')
    args = ap.parse_args()
    sources = Sources(args.jar)
    models, textures = Models(sources), Textures(sources)
    findings = []
    check_models(models, textures, findings)
    check_multiparts(models, textures, findings)
    findings.sort(key=lambda f: (bool(f.get('upstream')), ORDER[f['kind']], f['model'], -f['area']))
    if args.json:
        with open(args.json, 'w') as fh:
            json.dump(findings, fh, indent=1)
    ours = [f for f in findings if f['kind'] in SHOWN and not f.get('upstream')]
    for f in (findings if args.all else ours):
        up = f" (as in {f['upstream']})" if f.get('upstream') else ''
        print(f"{f['kind']:7} {f['model']}: {f['a']}  x  {f['b']}  plane {f['plane']} gap {f['gap']} "
              f"overlap {f['area']} px2, {int(f['differ'] * 100)}% differs{up}")
    count = {k: sum(1 for f in findings if f['kind'] == k and not f.get('upstream')) for k in ORDER}
    upstream = sum(1 for f in findings if f.get('upstream') and f['kind'] in SHOWN)
    hit = len({f['model'] for f in ours})
    print(f"{count['fight']} fights and {count['near']} near fights in {hit} models or blockstates; not counted: "
          f"{count['far']} far ones (over {CLOSE} px apart), {upstream} as the parent model draws them in its own mod, "
          f"{count['stacked']} stacked overlays, {count['hidden']} showing the same pixels and {count['covered']} "
          f"inside another element")
    return 1 if ours else 0


if __name__ == '__main__':
    sys.exit(main())
