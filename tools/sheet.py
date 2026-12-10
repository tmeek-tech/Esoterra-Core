"""Review sheets of the hand-drawn textures (hand_drawn.py): each texture large, and tiled three by three beside itself,
so seams and repeats show; with --before, the texture as an older commit drew it beside the new one; with --options,
the drawings still open on one of Taran's cards side by side.

  python3 tools/sheet.py OUT.png block/kiln_embers block/crucible ...      the textures named (all if none)
  python3 tools/sheet.py --before dev OUT.png block/kiln_embers ...        old (as dev has it) beside new
  python3 tools/sheet.py --options kiln_fire OUT.png                       one card's choices (art_*.OPTIONS)

Needs Pillow and the DejaVu fonts (fonts-dejavu-core); without them it labels in Pillow's small default font.
"""
import io
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw, ImageFont  # noqa: E402

import hand_drawn  # noqa: E402
import art_kinetic  # noqa: E402,F401  (registers its textures)
import art_metals  # noqa: E402,F401
import art_workshop  # noqa: E402,F401
import art_silicon  # noqa: E402,F401
import art_elements  # noqa: E402,F401

ART = [art_workshop, art_kinetic, art_metals, art_silicon, art_elements]
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'esoterra_core', 'textures')
BACK = (46, 48, 52)
INK = (226, 228, 232)


def font(size):
    try:
        return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', size)
    except OSError:
        return ImageFont.load_default()


def checker(w, h, cell=8):
    img = Image.new('RGBA', (w, h), (96, 96, 96, 255))
    d = ImageDraw.Draw(img)
    for y in range(0, h, cell):
        for x in range(0, w, cell):
            if (x // cell + y // cell) % 2:
                d.rectangle([x, y, x + cell - 1, y + cell - 1], fill=(120, 120, 120, 255))
    return img


def big(img, scale):
    out = img.resize((img.size[0] * scale, img.size[1] * scale), Image.NEAREST)
    under = checker(*out.size)
    under.alpha_composite(out)
    return under


def tiled(img, n=3, scale=3):
    w, h = img.size
    sheet = Image.new('RGBA', (w * n, h * n))
    for j in range(n):
        for i in range(n):
            sheet.paste(img, (i * w, j * h))
    return big(sheet, scale)


def panel(img, label, scale=None):
    """One texture: large, then tiled, with its label under them."""
    s = scale or max(2, 128 // img.size[0])
    a, b = big(img, s), tiled(img, 3, max(1, 128 // img.size[0]))
    w = a.size[0] + 12 + b.size[0]
    h = max(a.size[1], b.size[1]) + 26
    out = Image.new('RGBA', (w, h), BACK + (255,))
    out.paste(a, (0, 0))
    out.paste(b, (a.size[0] + 12, 0))
    ImageDraw.Draw(out).text((2, h - 22), label, fill=INK, font=font(14))
    return out


def stack(panels, cols=2, pad=16, title=None):
    if not panels:
        raise SystemExit('nothing to draw')
    cw = max(p.size[0] for p in panels)
    ch = max(p.size[1] for p in panels)
    rows = (len(panels) + cols - 1) // cols
    top = 40 if title else 0
    out = Image.new('RGBA', (cols * (cw + pad) + pad, rows * (ch + pad) + pad + top), BACK + (255,))
    if title:
        ImageDraw.Draw(out).text((pad, 10), title, fill=INK, font=font(20))
    for i, p in enumerate(panels):
        out.paste(p, (pad + (i % cols) * (cw + pad), top + pad + (i // cols) * (ch + pad)))
    return out


def old(rev, name):
    path = f'src/main/resources/assets/esoterra_core/textures/{name}.png'
    try:
        data = subprocess.run(['git', '-C', ROOT, 'show', f'{rev}:{path}'], capture_output=True, check=True).stdout
    except subprocess.CalledProcessError:
        return None
    img = Image.open(io.BytesIO(data)).convert('RGBA')
    w, h = img.size
    return img.crop((0, 0, w, w)) if h > w else img


def options(group):
    for module in ART:
        table = getattr(module, 'OPTIONS', {})
        if group in table:
            return table[group]
    raise SystemExit(f'no options called {group}: ' + ', '.join(k for m in ART for k in getattr(m, 'OPTIONS', {})))


def main(argv):
    before = None
    if argv and argv[0] == '--before':
        before, argv = argv[1], argv[2:]
    if argv and argv[0] == '--options':
        group, out = argv[1], argv[2]
        choice = options(group)
        panels = []
        for key, (label, textures) in choice['looks'].items():
            for name, fn in textures:
                panels.append(panel(fn(), f'{key}: {label} - {name}'))
        stack(panels, cols=choice.get('cols', 2), title=choice['title']).convert('RGB').save(out)
        print(out)
        return
    out, names = argv[0], argv[1:] or list(hand_drawn.TEXTURES)
    panels = []
    for name in names:
        img = hand_drawn.TEXTURES[name]()
        if before:
            was = old(before, name)
            if was is not None:
                panels.append(panel(was, f'{name}, before'))
        bad = hand_drawn.problems(img, **{k: v for k, v in hand_drawn.LIMITS[name].items()})
        panels.append(panel(img, name + ('' if not bad else '  !! ' + '; '.join(bad))))
    stack(panels, cols=2 if before else 3).convert('RGB').save(out)
    print(out)


if __name__ == '__main__':
    main(sys.argv[1:])
