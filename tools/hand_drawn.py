"""Hand-drawn textures: each one typed as a grid of letters, one letter a pixel (0.109.0).

Taran, 9 Dec 2026: move Esoterra: Core from procedurally generated textures to the method Esoterra: Depths draws its
own with. Until 0.108.2 most of the mod's block textures were painted by functions that picked a shade at random for
every pixel (a `rnd.uniform` inside a loop over the pixels), mixed between two or three colours, and then strewed
random specks over it. That gave a 16 x 16 face 100 to 200 colours where vanilla's have 4 to 12, and most of its
pixels matched none of the eight round them, so the faces read as static: the Furnace's embers had 153 colours and 97
pixels in 100 alone, vanilla's blocks 1 to 22 in 100. The ore items (gen_ore_items, 0.61.1) were already typed as grids;
this file makes that the way for every texture redrawn from now on, and gen_assets calls save() to write them.

The rules a drawing keeps. check() enforces the first three on every texture written through here.
 1. Letters, not noise. Every pixel is placed by hand: no random shades and no random flecks, so a texture changes only
    when its grid does. Its colours are its palette's and no others.
 2. Few colours. A block face has at most 16, most 5 to 10, as vanilla's do.
 3. No salt and pepper. At most a quarter of a face's pixels stand alone, with none of the eight round them in their
    colour (a glint or a rivet's highlight may; a field of them may not).
 4. Colours from vanilla's ranges. A palette starts from the vanilla texture nearest the material
    (`python3 tools/hand_drawn.py vanilla block/furnace_side` prints one as a grid and its colours), shaded in the same
    steps, so the new faces sit beside vanilla's. Nothing new in cyan, and no warm accent a material does not have.
 5. Forms lit from the upper left. Every stone, lump, board or fold is lighter along its top and left edges and darker
    along its bottom and right, and casts its shadow down and to the right, as vanilla's cobblestone and Create's
    casings are.
 6. Faces that tile wrap. A shape cut by the right edge goes on at the left, and one cut by the bottom at the top, so a
    wall of the block shows no seams. sheet.py draws every texture tiled three by three beside itself to see it.
 7. Tiles that stack share their edges. A tall block's halves, a column's sections or a strip that repeats keep their
    shapes on the same rows and columns where they meet.
 8. One drawing, many palettes. A family (one block in thirteen metals, a part in every wood) is one grid recoloured
    letter by letter, so they read as one block in different materials.

A drawing file (art_*.py) lists its textures with texture(): a name under assets/esoterra_core/textures, such as
'block/kiln_embers', and a function that returns the image. A choice still open on one of Taran's cards keeps its
other drawings in the file under OPTIONS, so a card's answer is a word away; sheet.py draws them side by side.
"""
import os
import sys

from PIL import Image

N8 = [(dx, dy) for dy in (-1, 0, 1) for dx in (-1, 0, 1) if dx or dy]

# name under textures/ -> function returning the image, filled by texture() in the art files
TEXTURES = {}
# name -> how check() treats it: {'colours': n, 'lone': share, 'wrap': bool}
LIMITS = {}


def colour(c):
    """'#RRGGBB' or an (r, g, b) tuple as (r, g, b, 255)."""
    if isinstance(c, str):
        c = c.lstrip('#')
        return int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), 255
    return tuple(c[:3]) + (255,)


def draw(rows, palette):
    """The image a grid of letters gives: rows of equal length, '.' clear, every other letter a key of palette."""
    h, w = len(rows), len(rows[0])
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = img.load()
    table = {k: colour(v) for k, v in palette.items()}
    for y, row in enumerate(rows):
        assert len(row) == w, f'row {y} is {len(row)} letters, not {w}: {row!r}'
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            assert ch in table, f'letter {ch!r} at ({x}, {y}) is not in the palette ({"".join(sorted(table))})'
            px[x, y] = table[ch]
    return img


def rows_of(text):
    """A grid written as one string, a row a line (leading spaces and blank lines dropped)."""
    return [line.strip() for line in text.strip('\n').splitlines() if line.strip()]


def lay(base, rows, x0=0, y0=0):
    """base (a list of rows) with rows written over it from (x0, y0); '.' in rows keeps what is under it, ' ' too."""
    out = [list(r) for r in base]
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch not in '. ':
                out[y0 + dy][x0 + dx] = ch
    return [''.join(r) for r in out]


def swap(rows, table):
    """rows with letters swapped by table ({'a': 'b'}), as a second look of one drawing."""
    return [''.join(table.get(ch, ch) for ch in row) for row in rows]


def tile(rows, across, down):
    """A grid repeated across and down: a texture larger than a block (a big crucible's) built from one that wraps."""
    return [row * across for _ in range(down) for row in rows]


def texture(name, fn, colours=16, lone=0.25, wrap=True):
    """Registers a drawing: name under textures/ (no .png), fn returning its image. colours and lone are check()'s
    limits for it; wrap says whether it tiles (and so is checked as tiling)."""
    assert name not in TEXTURES, name
    TEXTURES[name] = fn
    LIMITS[name] = {'colours': colours, 'lone': lone, 'wrap': wrap}


def lone_share(img, wrap=True):
    """The share of its drawn pixels that have none of the eight round them in their colour."""
    px = img.load()
    w, h = img.size
    drawn = alone = 0
    for y in range(h):
        for x in range(w):
            c = px[x, y]
            if not c[3]:
                continue
            drawn += 1
            near = []
            for dx, dy in N8:
                nx, ny = x + dx, y + dy
                if wrap:
                    nx, ny = nx % w, ny % h
                elif not (0 <= nx < w and 0 <= ny < h):
                    continue
                near.append(px[nx, ny])
            if near and all(n != c for n in near):
                alone += 1
    return alone / max(1, drawn)


def colours_in(img):
    px = img.load()
    return {px[x, y] for y in range(img.size[1]) for x in range(img.size[0]) if px[x, y][3]}


def problems(img, colours=16, lone=0.25, wrap=True):
    """What breaks rules 1 to 3 in img, as sentences (none if it keeps them). Larger faces (a big crucible's 48 x 48)
    may have colours in proportion to their area."""
    out = []
    scale = max(1, img.size[0] * img.size[1] // 256)
    n = len(colours_in(img))
    if n > colours * (1 if scale == 1 else 2):
        out.append(f'{n} colours (at most {colours})')
    share = lone_share(img, wrap)
    if share > lone:
        out.append(f'{share:.2f} of its pixels stand alone (at most {lone})')
    return out


def check(name, img):
    limits = LIMITS.get(name, {})
    bad = problems(img, limits.get('colours', 16), limits.get('lone', 0.25), limits.get('wrap', True))
    assert not bad, f'{name}: ' + '; '.join(bad)
    return img


def save(gen, names=None):
    """Writes the registered drawings (all, or those named) under the mod's textures, checking each."""
    for name, fn in TEXTURES.items():
        if names is not None and name not in names:
            continue
        img = check(name, fn())
        gen.save_png(img, gen.asset('textures', *name.split('/')) + '.png')


# ------------------------------------------------------------------------------------------------ vanilla palettes

LETTERS = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'


def as_grid(img):
    """A texture as letter rows and a palette, darkest letter first: a starting point read off vanilla's."""
    w, h = img.size
    if h > w:
        img = img.crop((0, 0, w, w))
        h = w
    px = img.load()
    luma = lambda c: .299 * c[0] + .587 * c[1] + .114 * c[2]
    cols = sorted({px[x, y] for y in range(h) for x in range(w) if px[x, y][3]}, key=luma)
    key = {c: LETTERS[i] for i, c in enumerate(cols[:len(LETTERS)])}
    rows = [''.join(key.get(px[x, y], '?') if px[x, y][3] else '.' for x in range(w)) for y in range(h)]
    return rows, {key[c]: '#%02X%02X%02X' % c[:3] for c in cols[:len(LETTERS)]}


def main(argv):
    if len(argv) >= 2 and argv[0] == 'vanilla':
        import gen_colours
        for name in argv[1:]:
            ns, _, path = name.rpartition(':')
            jar = gen_colours.CREATE if ns == 'create' else gen_colours.MC
            img = gen_colours.jar_png(jar, f'assets/{ns or "minecraft"}/textures/{path}.png')
            rows, palette = as_grid(img)
            print(name)
            for row in rows:
                print(f"    '{row}',")
            print('    ' + str(palette))
        return
    print(__doc__)
    print('usage: python3 tools/hand_drawn.py vanilla block/furnace_side [create:block/andesite_casing ...]')


if __name__ == '__main__':
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    main(sys.argv[1:])
