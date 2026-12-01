"""
Each wood's own look for its chest, trapped chest, crafting table and barrel (0.75.0, Taran's ask of 2026-11-30: "Can
you make a unique look for every chest and crafting table and do barrels in every wood type with a unique look too?
Make the textures high quality."). gen_wood.py saves what this draws.

Every look is drawn new at vanilla's sixteen pixels a block, in the wood's own colours and in the way that wood is
built where it grows: iron-strapped spruce, birch trimmed in its bark, vine-grown jungle panels, acacia in grey bark
posts with copper caps, dark oak raised panels with silver caps, mangrove's clinker hull with rope and sea-green
copper, a cute cherry hope chest with a gold heart lock and fallen blossoms (0.80.0, Taran: "Can you make the cherry
ones cuter?"), woven bamboo in a cane frame, gold-banded crimson and warped with blackstone and glowing studs.
Vanilla's oak chest and crafting table stay as they are, and vanilla's barrel is the spruce one; oak gets a barrel of
its own.

A surface is painted as tones on a material: tone 0 is the material's own colour, each tone down STEP of the OKLab
lightness of the one above (so darks are a share of the surface's own lightness, as texture-style asks), with hue and
chroma following the material's own palette as it darkens. Wood grain runs in short streaks along each board, boards
are lit on their top or left edge and parted by a darker seam, fittings are raised (lit top and left, shaded bottom and
right), and every face has vanilla's frame. Light comes from the top left.

A chest is painted as its faces look from outside, W wide (14 for a single chest, 30 for both halves of a double one),
14 deep and 14 tall, and packed into vanilla's 64x64 chest layout (ChestRenderer's boxes): the lid's five rows over the
base's ten, sharing the row where they meet, and the lock, 2 by 4 at the front (one column on each half of a double).
"""
import math
import random

from PIL import Image

import gen_colours as C

STEP = 0.95


# ------------------------------------------------------------------------------------------------ colours

def _rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def _lab(c):
    return C.oklab(c if isinstance(c, tuple) else _rgb(c))


class Mat:
    """A material's colours by tone. `colours` are the tones from `lo` up, one each; a tone past either end takes the
    end's hue and chroma at STEP's lightness."""

    def __init__(self, colours, zero, name=''):
        self.labs = [_lab(c) for c in colours]
        self.zero = zero
        self.name = name
        self.cache = {}

    def colour(self, tone):
        t = round(tone)
        if t not in self.cache:
            i = t + self.zero
            j = min(max(i, 0), len(self.labs) - 1)
            L, a, b = self.labs[j]
            k = STEP ** (j - i)
            self.cache[t] = C.from_oklab((L * k, a * k, b * k)) + (255,)
        return self.cache[t]

    def __repr__(self):
        return f'Mat({self.name})'


def ramp(hexes, zero, name=''):
    """A material from hand-picked colours, darkest first; tone 0 is hexes[zero]."""
    return Mat([_rgb(h) for h in hexes], zero, name)


def fitted(pixels, lo=-9, hi=4, name='', lift=0.0, chroma=1.0):
    """A material from a texture's pixels: tone 0 their mean colour (lifted by `lift` in OKLab L), the others STEP
    apart in lightness, hue and chroma fitted to the pixels' own as they darken."""
    labs = [C.oklab(p[:3]) for p in pixels if p[3]]
    n = len(labs)
    Lm = sum(l[0] for l in labs) / n
    am = sum(l[1] for l in labs) / n
    bm = sum(l[2] for l in labs) / n
    var = sum((l[0] - Lm) ** 2 for l in labs) / n or 1e-9
    a1 = sum((l[0] - Lm) * (l[1] - am) for l in labs) / n / var
    b1 = sum((l[0] - Lm) * (l[2] - bm) for l in labs) / n / var
    cmax = max(math.hypot(l[1], l[2]) for l in labs)
    Lmin, Lmax = min(l[0] for l in labs), max(l[0] for l in labs)
    Lm += lift
    out = []
    for t in range(lo, hi + 1):
        L = Lm * STEP ** -t
        # hue and chroma as the pixels' own at this lightness, held at the ends of their range
        Lc = min(max(L, Lmin), Lmax)
        a, b = am + a1 * (Lc - Lm + lift), bm + b1 * (Lc - Lm + lift)
        c = math.hypot(a, b)
        if c > cmax:
            a, b = a * cmax / c, b * cmax / c
        a, b = a * chroma, b * chroma
        out.append(C.from_oklab((L, a, b)))
    return Mat(out, -lo, name)


def vanilla(path):
    return C.jar_png(C.MC, f'assets/minecraft/textures/{path}.png').convert('RGBA')


def texture_mat(path, **kw):
    kw.setdefault('name', path)
    return fitted(list(vanilla(path).getdata()), **kw)


# fittings, their colours drawn from vanilla's own (iron bars and anvil, gold ingot and bell, copper, oxidized copper,
# leather, lead's rope, string, blackstone, the warped forest's glow, vine, leaves, cherry blossom and the cherry
# trapdoor's cream nail heads)
IRON = ramp(['2e2e31', '3a3a3e', '48484c', '58585c', '6a6a6e', '7e7e82', '96969a', 'b0b0b3'], 3, 'wrought iron')
SILVER = ramp(['55565c', '6c6d73', '85868c', '9e9fa4', 'b7b8bc', 'cecfd2', 'e2e3e5', 'f4f4f5'], 3, 'silver')
GOLD = ramp(['7b4a10', '965f12', 'b67a16', 'd39a1c', 'e9b72a', 'f7d34a', 'fde87a', 'fff6b8'], 3, 'gold')
BRASS = ramp(['6a4a1c', '82602a', '9c7834', 'b48f40', 'c9a650', 'dcbd66', 'ecd486'], 3, 'brass')
COPPER = ramp(['5e2c1c', '7a3a24', '96482b', 'b05834', 'c66a40', 'dd8457', 'f0a27c'], 3, 'copper')
VERDIGRIS = ramp(['24493f', '2f5f50', '3c7562', '4b8b74', '5ba287', '6fb99a', '8acfb0'], 3, 'verdigris')
LEATHER = ramp(['3b1d12', '4f2817', '65331d', '7c4024', '914d2b', 'a65b33', 'bb6c40'], 3, 'leather')
ROPE = ramp(['5a3f26', '6f5232', '86663f', '9c7b4e', 'b0915f', 'c3a671', 'd4ba86'], 3, 'rope')
CORD = ramp(['6b5a44', '83705a', '9b8870', 'b2a088', 'c8b79f', 'dbcdb7', 'ebe2d1'], 3, 'cord')
BLACKSTONE = ramp(['1f1a20', '27222a', '302b35', '3a3641', '45414d', '524e5a', '615d69'], 3, 'blackstone')
GLOW = ramp(['0f5a55', '127066', '15877a', '18a08c', '2bbb9f', '5fd6b6', 'a2f0d6'], 3, 'warped glow')
VINE = ramp(['24461c', '2d5822', '386a27', '45792d', '548a33', '67a03c', '7fb54a'], 3, 'vine')
LEAF = ramp(['2a5420', '336526', '3f772c', '4d8932', '5d9b39', '70ad42', '88c052'], 3, 'leaf')
BLOSSOM = ramp(['b04f84', 'c9659b', 'dd7fb2', 'ec98c6', 'f5b3d6', 'fbcde5', 'fde3f1'], 3, 'blossom')
TRAP = ramp(['4c1a12', '62231a', '7c2f1f', '963d22', 'ab5026', 'bf6730'], 3, 'trap red')
CREAM = ramp(['a89f93', 'bfb6aa', 'd3cbbf', 'e2dbd0', 'eee6de', 'f7f2ec', 'fdfbf8'], 4, 'cream')
PINK_HANDLE = ramp(['8f3a62', 'a8497a', 'c05b8f', 'd46fa3', 'e486b6', 'f0a0c8'], 3, 'pink handle')
ROSE_RED = ramp(['7c1d2b', '98263a', 'b33148', 'cc3f55', 'e05466', 'ee6f7d', 'f78f99', 'fdb3b9'], 3, 'rose red')


def wood(w):
    """A wood's own planks' colours."""
    return texture_mat(f'block/{w}_planks', name=w)


def bark(w, **kw):
    return texture_mat(f'block/{w}_log', name=w + ' bark', **kw)


def stripped(w, **kw):
    return texture_mat(f'block/stripped_{w}_log', name='stripped ' + w, **kw)


# ------------------------------------------------------------------------------------------------ painting

class Face:
    """A face being painted: a material and a tone at each pixel."""

    def __init__(self, w, h, mat, tone=0):
        self.w, self.h = w, h
        self.mat = [[mat] * w for _ in range(h)]
        self.tone = [[tone] * w for _ in range(h)]

    def inside(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h

    def put(self, x, y, mat, tone=0):
        if self.inside(x, y):
            self.mat[y][x] = mat
            self.tone[y][x] = tone

    def add(self, x, y, d):
        if self.inside(x, y):
            self.tone[y][x] += d

    def at(self, x, y):
        return self.mat[y][x], self.tone[y][x]

    def copy(self):
        f = Face(self.w, self.h, None)
        f.mat = [row[:] for row in self.mat]
        f.tone = [row[:] for row in self.tone]
        return f

    def crop(self, x0, y0, x1, y1):
        f = Face(x1 - x0, y1 - y0, None)
        f.mat = [row[x0:x1] for row in self.mat[y0:y1]]
        f.tone = [row[x0:x1] for row in self.tone[y0:y1]]
        return f

    def flipped(self):
        """Mirrored left to right."""
        f = self.copy()
        f.mat = [row[::-1] for row in f.mat]
        f.tone = [row[::-1] for row in f.tone]
        return f

    def image(self):
        img = Image.new('RGBA', (self.w, self.h))
        px = img.load()
        for y in range(self.h):
            for x in range(self.w):
                px[x, y] = self.mat[y][x].colour(self.tone[y][x])
        return img


def fill(f, x0, y0, x1, y1, mat, tone=0):
    for y in range(y0, y1):
        for x in range(x0, x1):
            f.put(x, y, mat, tone)


def shift(f, x0, y0, x1, y1, d):
    for y in range(y0, y1):
        for x in range(x0, x1):
            f.add(x, y, d)


def streaks(n, rng, runs=(2, 5), amp=(-1, 0, 1), start=None):
    """A line of grain n long: runs of 2 to 5 pixels, each a tone off the board's own, no two in a row the same."""
    out, last = [], start
    while len(out) < n:
        t = rng.choice([a for a in amp if a != last] or amp)
        out += [t] * rng.randint(*runs)
        last = t
    return out[:n]


def grain(f, x0, y0, x1, y1, mat, axis, rng, base=0, runs=(2, 5), amp=(-1, 0, 1)):
    """Wood grain over a rectangle, running along `axis` ('h' across, 'v' up and down)."""
    lines = range(y0, y1) if axis == 'h' else range(x0, x1)
    n = (x1 - x0) if axis == 'h' else (y1 - y0)
    prev = None
    for i in lines:
        # a line often follows the one before it, a pixel or two along, as grain does
        if prev is not None and rng.random() < 0.45:
            k = rng.choice((-2, -1, 1, 2))
            line = prev[k:] + prev[:k]
        else:
            line = streaks(n, rng, runs, amp)
        prev = line
        for j, t in enumerate(line):
            if axis == 'h':
                f.put(x0 + j, i, mat, base + t)
            else:
                f.put(i, y0 + j, mat, base + t)


def boards(f, x0, y0, x1, y1, mat, axis, sizes, rng, seam=-3, lit=1, shade=-1, base=0, runs=(2, 5),
           amp=(-1, 0, 1), vary=(0,)):
    """Boards across a rectangle, running along `axis`, `sizes` wide each (across the axis) with a one-pixel seam
    between: each lit on its first line and shaded on its last, as light from the top left falls on them."""
    span = (y1 - y0) if axis == 'h' else (x1 - x0)
    assert sum(sizes) + len(sizes) - 1 == span, (sizes, span)
    at = y0 if axis == 'h' else x0
    for i, size in enumerate(sizes):
        if i:
            if axis == 'h':
                for x in range(x0, x1):
                    f.put(x, at, mat, base + seam)
            else:
                for y in range(y0, y1):
                    f.put(at, y, mat, base + seam)
            at += 1
        b = base + rng.choice(vary)
        if axis == 'h':
            grain(f, x0, at, x1, at + size, mat, 'h', rng, b, runs, amp)
            if size > 1:
                shift(f, x0, at, x1, at + 1, lit)
                shift(f, x0, at + size - 1, x1, at + size, shade)
        else:
            grain(f, at, y0, at + size, y1, mat, 'v', rng, b, runs, amp)
            if size > 1:
                shift(f, at, y0, at + 1, y1, lit)
                shift(f, at + size - 1, y0, at + size, y1, shade)
        at += size


def split(span, n):
    """n board widths that, with a seam between each, fill span pixels, the wider ones spread through."""
    body = span - (n - 1)
    return [body * (i + 1) // n - body * i // n for i in range(n)]


def frame(f, x0, y0, x1, y1, mat, tl, br):
    """A one-pixel frame round a rectangle: its top and left at tone tl, its bottom and right at br."""
    mid = (tl + br) / 2
    for x in range(x0, x1):
        f.put(x, y0, mat, tl)
        f.put(x, y1 - 1, mat, br)
    for y in range(y0, y1):
        f.put(x0, y, mat, tl)
        f.put(x1 - 1, y, mat, br)
    f.put(x1 - 1, y0, mat, mid)
    f.put(x0, y1 - 1, mat, br)


def bevel(f, x0, y0, x1, y1, up=1, down=-1):
    """Raise a rectangle: its top and left lit by `up`, its bottom and right shaded by `down` (an inset: the other way
    round)."""
    for x in range(x0, x1):
        f.add(x, y0, up)
        f.add(x, y1 - 1, down)
    for y in range(y0 + 1, y1 - 1):
        f.add(x0, y, up)
        f.add(x1 - 1, y, down)


def plate(f, x0, y0, x1, y1, mat, tone=0, up=1, down=-2):
    """A flat raised plate of a material."""
    fill(f, x0, y0, x1, y1, mat, tone)
    bevel(f, x0, y0, x1, y1, up, down)


def sprite(f, x, y, rows, legend, flip=False):
    """Pixel art: one letter a pixel, each standing for a (material, tone) in `legend`; '.' leaves the face as it is.
    A legend value of ('+', d) or ('-', d) shades the face's own pixel by d instead."""
    for j, row in enumerate(rows):
        if flip:
            row = row[::-1]
        for i, ch in enumerate(row):
            if ch == '.':
                continue
            mat, tone = legend[ch]
            if mat == '+':
                f.add(x + i, y + j, tone)
            else:
                f.put(x + i, y + j, mat, tone)


def raised(f, pixels, mat, tone=0, up=1, down=-1, edge=None):
    """A raised shape of a material over the given pixels, shaded by its own outline: lit where its top or left edge
    is, shaded where its bottom or right edge is (both: neither). `edge` overrides the tone of every edge pixel."""
    pixels = set(pixels)
    for x, y in pixels:
        lit = (x - 1, y) not in pixels or (x, y - 1) not in pixels
        dark = (x + 1, y) not in pixels or (x, y + 1) not in pixels
        t = tone + (up if lit else 0) + (down if dark else 0)
        f.put(x, y, mat, t)


def box(x0, y0, x1, y1):
    return {(x, y) for y in range(y0, y1) for x in range(x0, x1)}


def corners(f, shape, inset=0):
    """A shape drawn for the top left corner (a set of pixels) at all four of a face's corners, mirrored."""
    out = set()
    for x, y in shape:
        x, y = x + inset, y + inset
        out |= {(x, y), (f.w - 1 - x, y), (x, f.h - 1 - y), (f.w - 1 - x, f.h - 1 - y)}
    return out


def circle(cx, cy, r):
    return {(x, y) for y in range(16) for x in range(16) if (x - cx) ** 2 + (y - cy) ** 2 <= r * r}


def hole(f, r=5.6):
    """The open barrel's dark inside, its far wall catching a little light."""
    for x, y in circle(7.5, 7.5, r):
        d = math.hypot(x - 7.5, y - 7.5)
        f.put(x, y, INSIDE, 1 if d > r - 1.2 and y < 7.5 else 0)


def rivet(f, x, y, mat, tone=2):
    """A round rivet head: lit, its shadow below it and to its right."""
    f.put(x, y, mat, tone)
    f.add(x + 1, y + 1, -1)


# ------------------------------------------------------------------------------------------------ chests

# the chest's boxes in vanilla's 64x64 texture (ChestRenderer): lid at (0, 0), W x 5 x 14, base at (0, 19), W x 10 x 14,
# lock at (0, 0), its width x 4 x 1, with W = 14 for a single chest and 15 for each half of a double one
def _regions(u, v, w, h, d):
    return {'down': (u + d, v, u + d + w, v + d), 'up': (u + d + w, v, u + d + w + w, v + d),
            'west': (u, v + d, u + d, v + d + h), 'north': (u + d, v + d, u + d + w, v + d + h),
            'east': (u + d + w, v + d, u + d + w + d, v + d + h), 'south': (u + d + w + d, v + d, u + 2 * (d + w), v + d + h)}


def _boxes(half):
    w, lw = (15, 1) if half else (14, 2)
    return {'lid': _regions(0, 0, w, 5, 14), 'base': _regions(0, 19, w, 10, 14), 'lock': _regions(0, 0, lw, 4, 1)}


def _stored(img, face):
    """A face as it looks from outside, turned as the texture stores it: sides upside down and mirrored, the top
    flipped front to back, the underside as it is."""
    if face in ('west', 'north', 'east', 'south'):
        return img.rotate(180)
    if face == 'up':
        return img.transpose(Image.FLIP_TOP_BOTTOM)
    return img


def _pack(faces, half):
    tex = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    for part in ('lid', 'base', 'lock'):  # the lock last: its regions overlap the lid's unused corner
        for face, box in _boxes(half)[part].items():
            tex.paste(_stored(faces[(part, face)], face), box[:2])
    return tex


class Chest:
    """A chest's faces as they look from outside. front and back: W x 14, the lid's rows 0 to 4 over the base's 4 to
    13 (row 4 both, where they meet); west and east: 14 x 14, the back on the west's left and the front on the east's;
    top: W x 14, the front edge at the bottom; lid_in, the lid's underside, and bottom: W x 14, the front edge at the
    top; floor, inside the base, as the top; and the lock, 2 x 4 at the front, columns lx and lx + 1, rows 3 to 6."""
    SEAM = 4

    def __init__(self, W, mat):
        self.W = W
        self.front, self.back = Face(W, 14, mat), Face(W, 14, mat)
        self.west, self.east = Face(14, 14, mat), Face(14, 14, mat)
        self.top, self.lid_in, self.floor, self.bottom = (Face(W, 14, mat) for _ in range(4))
        self.lock = {'south': Face(2, 4, mat), 'north': Face(2, 4, mat), 'west': Face(1, 4, mat),
                     'east': Face(1, 4, mat), 'up': Face(2, 1, mat), 'down': Face(2, 1, mat)}
        self.lx = W // 2 - 1

    def sides(self):
        return (self.front, self.back, self.west, self.east)

    def textures(self):
        """The chest's texture, or for a double chest its left and right halves' (vanilla's normal_left and
        normal_right: the right half is the west one, as the chest faces south)."""
        img = {k: getattr(self, k).image() for k in ('front', 'back', 'west', 'east', 'top', 'lid_in', 'floor',
                                                      'bottom')}
        lock = {k: f.image() for k, f in self.lock.items()}

        def faces(x0, x1, back0, back1, west, east, lx):
            out = {}
            for part, y0, y1 in (('lid', 0, 5), ('base', 4, 14)):
                out[(part, 'south')] = img['front'].crop((x0, y0, x1, y1))
                out[(part, 'north')] = img['back'].crop((back0, y0, back1, y1))
                out[(part, 'west')] = west.crop((0, y0, 14, y1))
                out[(part, 'east')] = east.crop((0, y0, 14, y1))
            out[('lid', 'up')] = img['top'].crop((x0, 0, x1, 14))
            out[('lid', 'down')] = img['lid_in'].crop((x0, 0, x1, 14))
            out[('base', 'up')] = img['floor'].crop((x0, 0, x1, 14))
            out[('base', 'down')] = img['bottom'].crop((x0, 0, x1, 14))
            for k in ('south', 'up', 'down'):
                out[('lock', k)] = lock[k].crop((lx[0], 0, lx[1], lock[k].height))
            out[('lock', 'north')] = lock['north'].crop((lx[0], 0, lx[1], 4))
            out[('lock', 'west')], out[('lock', 'east')] = lock['west'], lock['east']
            return out

        if self.W == 14:
            return _pack(faces(0, 14, 0, 14, img['west'], img['east'], (0, 2)), False)
        # the halves' inner sides, where they meet, are never seen
        right = faces(0, 15, 15, 30, img['west'], img['east'], (0, 1))
        left = faces(15, 30, 0, 15, img['west'], img['east'], (1, 2))
        return _pack(left, True), _pack(right, True)


# ------------------------------------------------------------------------------------------------ tools on the tables

HANDLE = ramp(['3a2414', '4b2f1a', '5e3c21', '734a29', '885a32', '9d6b3d'], 3, 'handle')
PALE_HANDLE = ramp(['6b4a2a', '82603a', '9a764a', 'b08b5b', 'c4a06c', 'd6b47e'], 3, 'pale handle')

# the tools hung on a crafting table's sides, each wood's own: one letter a pixel, light from the top left.
# S s z: bright steel, light to dark; I i: iron; W w v: a wooden handle; R r q: rope or cord; B b: brass
TOOL_LEGEND = {'S': (SILVER, 3), 's': (SILVER, 1), 'z': (SILVER, -1), 'I': (IRON, 2), 'i': (IRON, 0),
               'W': (HANDLE, 1), 'w': (HANDLE, 0), 'v': (HANDLE, -2), 'R': (ROPE, 2), 'r': (ROPE, 0), 'q': (ROPE, -2),
               'B': (BRASS, 2), 'b': (BRASS, 0)}
TOOLS = {
    # a hatchet, head up, its bit to the left
    'axe': ('.Ssi.',
            'Sssiw',
            'Szzi.',
            '.zi.v',
            '...w.',
            '...w.',
            '..w..',
            '..w..',
            '..v..'),
    # a bow saw: a wooden bow, the blade across its foot
    'bow_saw': ('..w..',
                '.w.v.',
                'w...v',
                'w...v',
                'w...v',
                'w...v',
                'w...v',
                'Ssssz',
                '.zzz.'),
    # a coil of rope hung on a peg
    'rope': ('..w..',
             '.RRr.',
             'Rr.rq',
             'R...q',
             'Rr.qq',
             '.rqq.',
             '..r..',
             '..q..'),
    # a drawknife, blade across, a handle at each end
    'drawknife': ('W...W',
                  'w...w',
                  'wSssw',
                  '.zzz.'),
    # a mallet, its wooden head up
    'mallet': ('WWwv',
               'Wwwv',
               'wwvv',
               '.w..',
               '.w..',
               '.w..',
               '.v..'),
    # a chisel, edge down
    'chisel': ('Ww',
               'wv',
               'wv',
               'Ii',
               'Ss',
               'Sz',
               'Sz',
               'sz',
               's.'),
    # a machete, curved blade down
    'machete': ('.w.',
                'Wv.',
                'wv.',
                'Ssz',
                'Ssz',
                'Ssz',
                'Ssz',
                '.Sz',
                '.sz',
                '..z'),
    # a pair of dividers
    'dividers': ('..B..',
                 '..b..',
                 '.S.z.',
                 '.S.z.',
                 'S...z',
                 'S...z',
                 's...z',
                 's....'),
    # an awl
    'awl': ('Ww',
            'Wv',
            'wv',
            'wv',
            '.I',
            '.S',
            '.s',
            '.z'),
    # a rasp
    'file': ('.w',
             '.v',
             'Ss',
             'Sz',
             'sz',
             'Sz',
             'sz',
             'Sz',
             'sz',
             '.z'),
    # a smoothing plane, side on
    'plane': ('...W.',
              '..Wv.',
              'WWWwv',
              'wwSwv',
              'vvzvv'),
    # a carpenter's square
    'square': ('Ss...',
               'sz...',
               'sz...',
               'sz...',
               'sz...',
               'sz...',
               'sSSss',
               'zzzzz'),
    # a sailor's hook
    'hook': ('..r.',
             '..q.',
             '..I.',
             '..I.',
             '..I.',
             'I.I.',
             'I.i.',
             '.ii.'),
    # a marlinspike
    'spike': ('.R.',
              'RrR',
              '.q.',
              '.S.',
              '.S.',
              '.s.',
              '.s.',
              '.z.'),
    # pruning shears
    'shears': ('S...z',
               '.S.z.',
               '..s..',
               '.w.v.',
               'w...v',
               'v...v'),
    # a trowel
    'trowel': ('.w.',
               '.v.',
               '.i.',
               'SSz',
               'Ssz',
               'ssz',
               '.z.'),
    # a brush
    'brush': ('.W.',
              '.w.',
              '.w.',
              '.v.',
              'IBb',
              'RRr',
              'Rrq',
              'rrq',
              '.q.'),
    # a knife
    'knife': ('W.',
              'w.',
              'v.',
              'Ss',
              'Ss',
              'sz',
              'z.'),
    # tongs
    'tongs': ('.Ss.',
              'S..z',
              'S..z',
              '.sz.',
              '.Iz.',
              '.Iz.',
              'I..i',
              'I..i'),
    # a smith's hammer
    'hammer': ('IIsz',
               'iisz',
               '.w..',
               '.w..',
               '.w..',
               '.w..',
               '.v..'),
    # pliers
    'pliers': ('.S.z.',
               '.Sz..',
               '..s..',
               '.w.w.',
               '.w.w.',
               'w...v',
               'v...v'),
    # a handsaw, its handle up
    'handsaw': ('.ww.',
                'wW.v',
                'Ssz.',
                'Ssz.',
                'Ssz.',
                'Ssz.',
                'Ss..',
                'Sz..',
                's...'),
}


INSIDE = ramp(['1d1612', '2a2019'], 0, 'inside')  # the dark inside a chest, deep shadow rather than black


class Look:
    """A wood's look. The defaults draw a chest as vanilla's is built (boards, a dark frame round every face, the lid's
    lower edge a band, a lock at the front) in the wood's own colours; each wood's look draws its own over them."""
    name = None
    has_chest = True   # oak's chest and table are vanilla's
    has_barrel = True  # vanilla's barrel is the spruce one

    def __init__(self):
        self.w = wood(self.name)
        self.frame_mat = self.w
        self.lock_mat = IRON

    # ---------------------------------------------------------------- chest

    def chest(self, W, trapped=False):
        """The chest painted W wide: 14 a single chest, 30 a double. A trapped one is the same with its marks."""
        ch = Chest(W, self.w)
        self.paint_chest(ch, random.Random(f'{self.name} chest {W}'))
        if trapped:
            self.trap(ch)
        return ch

    def paint_chest(self, ch, rng):
        for name in ('front', 'back', 'west', 'east'):
            self.side_boards(getattr(ch, name), name, rng)
        self.top_boards(ch.top, rng)
        self.inside(ch, rng)
        self.frames(ch)
        self.seam(ch)
        self.fittings(ch, rng)
        self.lock(ch)

    def side_boards(self, f, name, rng):
        boards(f, 1, 1, f.w - 1, 4, self.w, 'h', [3], rng)
        boards(f, 1, 5, f.w - 1, 13, self.w, 'h', [4, 3], rng)

    def top_boards(self, f, rng):
        boards(f, 1, 1, f.w - 1, 13, self.w, 'h', [3, 4, 3], rng)

    def inside(self, ch, rng):
        """The lid's underside: boards in its shadow inside a rim. Inside the base: dark, inside its rim. The bottom:
        boards, shaded."""
        W = ch.W
        boards(ch.lid_in, 1, 1, W - 1, 13, self.w, 'h', [3, 4, 3], rng, base=-4, lit=0, shade=0)
        boards(ch.bottom, 1, 1, W - 1, 13, self.w, 'h', [3, 4, 3], rng, base=-2)
        fill(ch.floor, 2, 2, W - 2, 12, INSIDE, 0)
        for x in range(2, W - 2):
            ch.floor.put(x, 2, INSIDE, 1)  # the inner wall's lip catches a little light
        for f in (ch.lid_in, ch.floor):
            frame(f, 1, 1, W - 1, 13, self.w, 0, -1)

    def frames(self, ch):
        for f in ch.sides():
            frame(f, 0, 0, f.w, 14, self.frame_mat, -4, -6)
        for f in (ch.top, ch.lid_in, ch.floor, ch.bottom):
            frame(f, 0, 0, ch.W, 14, self.frame_mat, -4, -5)

    def seam(self, ch):
        """The lid's lower edge, where it meets the base, and the shadow under it."""
        for f in ch.sides():
            for x in range(1, f.w - 1):
                f.put(x, 4, self.frame_mat, -5)
                f.add(x, 5, -2)

    def fittings(self, ch, rng):
        pass

    LOCK = ('hm',
            'mD',
            'mD',
            'dD')

    def lock(self, ch):
        """The lock: 2 by 4 at the front, one column on each half of a double chest."""
        m = self.lock_mat
        legend = {'h': (m, 2), 'm': (m, 1), 'd': (m, 0), 'D': (m, -1), 'k': (m, -2)}
        sprite(ch.lock['south'], 0, 0, self.LOCK, legend)
        for k in ('north', 'west', 'east'):
            fill(ch.lock[k], 0, 0, ch.lock[k].w, 4, m, 0)
            ch.lock[k].add(0, 3, -1)
        ch.lock['east'].add(0, 0, -1)
        fill(ch.lock['up'], 0, 0, 2, 1, m, 2)
        fill(ch.lock['down'], 0, 0, 2, 1, m, -1)

    # ---------------------------------------------------------------- crafting table

    TOOLS = ('handsaw', 'hammer', 'shears')  # hung on the front, left and right, and on the side

    def table(self):
        """The crafting table's top, front (its north and west faces) and side (east and south), each 16 x 16: the
        worktop with its three by three grid, legs and a post between them, and the wood's own tools hung up."""
        rng = random.Random(f'{self.name} table')
        top, front, side = (Face(16, 16, self.w) for _ in range(3))
        self.table_top(top, rng)
        for f in (front, side):
            self.table_body(f, rng, f is front)
        self.hang(front, self.TOOLS[0], 1, 6)
        self.hang(front, self.TOOLS[1], 9, 15)
        self.hang(side, self.TOOLS[2], 1, 6)
        self.table_extra(top, front, side, rng)
        return top, front, side

    def table_top(self, f, rng):
        boards(f, 1, 1, 15, 15, self.w, 'h', split(14, 4), rng, base=1)
        frame(f, 0, 0, 16, 16, self.frame_mat, -4, -6)
        self.table_corners(f)
        self.grid(f)

    GRID = {3, 6, 9, 12}

    def grid(self, f, mat=None, tone=-4, cells=None):
        """The crafting grid: three by three cells, two pixels each, between lines a pixel wide."""
        mat = mat or self.w
        for y in range(3, 13):
            for x in range(3, 13):
                if x in self.GRID or y in self.GRID:
                    f.put(x, y, mat, tone + (1 if (x in (3, 12) or y in (3, 12)) and (x == 3 or y == 3) else 0))
                elif cells is not None:
                    f.put(x, y, *cells(x, y))

    def table_corners(self, f):
        raised(f, corners(f, {(1, 1), (2, 1), (1, 2)}), self.w, 3)

    def table_body(self, f, rng, front):
        boards(f, 1, 2, 15, 15, self.w, 'h', split(13, 4), rng)
        self.table_frame(f)

    def table_frame(self, f, post=None):
        """The worktop's edge along the top, lit, with its shadow under it; a leg at each side and a post between."""
        for x in range(16):
            f.put(x, 0, self.frame_mat, 0)
            f.put(x, 1, self.frame_mat, -3)
            f.put(x, 15, self.frame_mat, -5)
        for y in range(16):
            f.put(0, y, self.frame_mat, -3)
            f.put(15, y, self.frame_mat, -5)
        mat = post or self.frame_mat
        for y in range(2, 15):
            f.put(7, y, mat, -1)
            f.put(8, y, mat, -2)

    def hang(self, f, tool, x0, x1, y=3):
        rows = TOOLS[tool]
        w = max(len(r) for r in rows)
        legend = dict(TOOL_LEGEND)
        legend.update({k: (self.handle, t) for k, t in (('W', 1), ('w', 0), ('v', -2))})
        sprite(f, x0 + (x1 - x0 - w) // 2, y, rows, legend)

    @property
    def handle(self):
        return HANDLE

    def table_extra(self, top, front, side, rng):
        pass

    # ---------------------------------------------------------------- barrel

    HOOPS = (3, 11)  # the rows each hoop starts at, two rows tall

    def barrel(self):
        """The barrel's side (its staves and hoops, the top edge up), top, open top and bottom, each 16 x 16."""
        rng = random.Random(f'{self.name} barrel')
        side, top, open_, bottom = (Face(16, 16, self.w) for _ in range(4))
        self.staves(side, rng)
        for y in self.HOOPS:
            self.hoop(side, y, rng)
        self.head(top, rng)
        self.rim(open_, rng)
        hole(open_)
        boards(bottom, 1, 1, 15, 15, self.w, 'h', split(14, 4), rng, base=-1)
        frame(bottom, 0, 0, 16, 16, self.w, -3, -5)
        self.barrel_extra(side, top, open_, bottom, rng)
        return side, top, open_, bottom

    def staves(self, f, rng):
        """Staves, four pixels apart, each rounded a little (lit left, shaded right), the end grain at top and bottom."""
        boards(f, 0, 0, 15, 16, self.w, 'v', [3, 3, 3, 3], rng, runs=(3, 6))
        for y in range(16):
            f.put(15, y, self.w, -3)  # the seam to the next face's first stave
        for x in range(16):
            f.add(x, 0, 1)
            f.add(x, 15, -1)

    def hoop(self, f, y, rng, mat=IRON, rivets=True):
        hband(f, y, 2, 0, 16, mat, rivets=(2, 7, 12) if rivets else (), tone=-1)
        for x in range(16):
            f.add(x, y + 2, -2)  # the hoop's shadow on the staves

    def rim(self, f, rng):
        """The barrel's top edge: its staves' ends round a square, each lit on its outer edge."""
        fill(f, 0, 0, 16, 16, self.w, 0)
        for i in range(16):
            for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
                f.put(x, y, self.w, (1, 0, 0, -1)[i % 4])
            for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
                if 1 <= i <= 14:
                    f.put(x, y, self.w, -1)

    def head(self, f, rng):
        """The barrel's head inside its rim: a round lid of boards, shadowed where it sits down in the staves."""
        self.rim(f, rng)
        disc = circle(7.5, 7.5, 6.2)
        boards(f, 2, 2, 14, 14, self.w, 'h', split(12, 3), rng, base=1)
        for x, y in box(2, 2, 14, 14) - disc:
            f.put(x, y, self.w, -3)
        for x, y in disc:
            if (x - 1, y) not in disc or (x, y - 1) not in disc:
                f.add(x, y, -2)
            elif (x + 1, y) not in disc or (x, y + 1) not in disc:
                f.add(x, y, 1)

    def barrel_extra(self, side, top, open_, bottom, rng):
        pass

    def trap_box(self, ch):
        """The rectangle a trapped chest's marks go round: the lock, and anything fitted round it."""
        return ch.lx - 1, 2, ch.lx + 3, 8

    def trap(self, ch):
        """A trapped chest's marks, as vanilla's: tripwire red round the lock."""
        x0, y0, x1, y1 = self.trap_box(ch)
        for y in range(y0, y1):
            for x in range(x0, x1):
                if x in (x0, x1 - 1) or y in (y0, y1 - 1):
                    ch.front.put(x, y, TRAP, 1 if y == y0 else -1 if y == y1 - 1 else 0)


def strap(f, x, width, y0, y1, mat, rivets=(), tone=0):
    """An upright strap of a material, lit on its left and shaded on its right, with rivets at the rows given."""
    for y in range(y0, y1):
        for i in range(width):
            f.put(x + i, y, mat, tone + (1 if i == 0 else -1 if i == width - 1 else 0))
    for y in rivets:
        f.put(x, y, mat, tone + 3)
        f.put(x + width - 1, y, mat, tone + 1)
        f.add(x + width - 1, y + 1, -1)


def hband(f, y, height, x0, x1, mat, rivets=(), tone=0):
    """A band across a face of a material, lit along its top and shaded along its bottom, with rivets at the columns
    given."""
    for x in range(x0, x1):
        for j in range(height):
            f.put(x, y + j, mat, tone + (1 if j == 0 else -1 if j == height - 1 else 0))
    for x in rivets:
        f.put(x, y, mat, tone + 3)


class Spruce(Look):
    """A northern sea chest: upright spruce boards bound with two wrought iron straps over the lid, riveted, and an
    iron band where the lid shuts; a big iron hasp for its lock."""
    name = 'spruce'
    has_barrel = False
    TOOLS = ('axe', 'bow_saw', 'rope')
    handle = PALE_HANDLE

    def table_top(self, f, rng):
        boards(f, 1, 1, 15, 15, self.w, 'v', split(14, 4), rng, base=1, runs=(2, 4))
        frame(f, 0, 0, 16, 16, self.w, -4, -6)
        raised(f, corners(f, {(0, 0), (1, 0), (2, 0), (3, 0), (0, 1), (0, 2), (0, 3)}), IRON, 0)
        self.grid(f, IRON, -1)

    def table_body(self, f, rng, front):
        boards(f, 1, 2, 15, 15, self.w, 'v', split(14, 4), rng, runs=(2, 4))
        self.table_frame(f)
        strap(f, 7, 2, 1, 16, IRON, rivets=(3, 8, 13))


    def __init__(self):
        super().__init__()
        self.lock_mat = IRON

    def side_boards(self, f, name, rng):
        boards(f, 1, 1, f.w - 1, 13, self.w, 'v', split(f.w - 2, 3 if f.w == 14 else 7), rng, runs=(2, 4))

    def top_boards(self, f, rng):
        boards(f, 1, 1, f.w - 1, 13, self.w, 'v', split(f.w - 2, 3 if f.w == 14 else 7), rng, runs=(2, 4))

    def straps(self, W):
        return {14: (3, 9), 30: (3, 10, 18, 25)}[W]

    def fittings(self, ch, rng):
        for x in self.straps(ch.W):
            strap(ch.front, x, 2, 0, 14, IRON, rivets=(1, 7, 11))
            strap(ch.top, x, 2, 0, 14, IRON, rivets=(2, 7, 12))
            strap(ch.back, ch.W - 2 - x, 2, 0, 14, IRON, rivets=(1, 7, 11))
        for f in ch.sides():
            hband(f, 4, 1, 0, f.w, IRON, tone=-1)
        # iron corners round the sides' edges
        for f in (ch.west, ch.east):
            for x in (0, 13):
                for y in range(14):
                    f.put(x, y, IRON, -1 if x == 13 else 0)


BIRCH_BARK = ramp(['6e6a5f', '8f8b7f', 'b3b0a4', 'cfccc1', 'e2e0d8', 'efeee9', 'f8f8f5', 'ffffff'], 4, 'birch bark')
ACACIA_BARK = ramp(['4a453c', '555046', '615b51', '6d675c', '7a7468', '898276', '989185'], 3, 'acacia bark')
CANE = ramp(['3f5a1c', '4d6a22', '5b7a28', '6a8b2f', '7a9c36', '8cae40', 'a0c150', 'b6d368'], 4, 'bamboo cane')


def bark_strip(f, pixels, rng, mat=BIRCH_BARK, dash=-4, every=5):
    """Birch bark over the given pixels: white, a little uneven, with short dark dashes across it as birch has."""
    pixels = sorted(pixels, key=lambda p: (p[1], p[0]))
    for x, y in pixels:
        f.put(x, y, mat, rng.choice((0, 0, 1, -1)))
    rows = {}
    for x, y in pixels:
        rows.setdefault(y, []).append(x)
    ys = sorted(rows)
    i = rng.randrange(every)
    while i < len(ys):
        y = ys[i]
        xs = rows[y]
        n = min(len(xs), rng.choice((2, 2, 3)))
        start = rng.randrange(len(xs) - n + 1)
        for x in xs[start:start + n]:
            f.put(x, y, mat, dash)
            if (x, y + 1) in set(pixels):
                f.add(x, y + 1, -1)
        i += rng.randint(every - 1, every + 2)


def stalk(f, x0, y0, x1, y1, mat, axis, rng, nodes=4):
    """A bamboo cane across a rectangle along `axis`: lit along its upper or left side, shaded along its lower or right,
    and ringed at its nodes, a pale band with a dark line beside it."""
    n = (x1 - x0) if axis == 'h' else (y1 - y0)
    across = (y1 - y0) if axis == 'h' else (x1 - x0)
    first = rng.randrange(2, nodes + 1)
    for i in range(n):
        node = i >= first and (i - first) % nodes == 0
        for j in range(across):
            t = 1 if j == 0 else -1 if j == across - 1 else 0
            if node:
                t = 2
            x, y = (x0 + i, y0 + j) if axis == 'h' else (x0 + j, y0 + i)
            f.put(x, y, mat, t)
            if node and i + 1 < n:
                xx, yy = (x + 1, y) if axis == 'h' else (x, y + 1)
                f.put(xx, yy, mat, -2)


def weave(f, x0, y0, x1, y1, mat, cell=3, dy=0):
    """A basket weave: strands `cell` wide passing over and under each other, each rounded where it shows (lit along
    its top or left, shaded along its bottom or right) and darker at its ends, where it dips under the next; those
    running up and down a tone darker than those running across."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            i, j = (x - x0) // cell, (y - y0 + dy) // cell
            u, v = (x - x0) % cell, (y - y0 + dy) % cell
            if (i + j) % 2 == 0:  # a strand running across, on top here
                t = (1, 0, -1)[min(v, 2)] - (1 if u == cell - 1 else 0)
            else:  # a strand running up and down, on top here
                t = (0, -1, -2)[min(u, 2)] - (1 if v == cell - 1 else 0)
            f.put(x, y, mat, t)


def rope(f, pixels_in_order, mat=ROPE):
    """Twisted rope along a line of pixels: its strands lit and shaded in turn."""
    for i, (x, y) in enumerate(pixels_in_order):
        f.put(x, y, mat, (1, 0, -1)[i % 3])


class Birch(Look):
    """Birch boards, pale and plain, trimmed in their own white bark: bark posts at every corner, a bark band where the
    lid shuts, and a small brass lock."""
    name = 'birch'
    TOOLS = ('mallet', 'chisel', 'plane')

    def table_top(self, f, rng):
        boards(f, 2, 2, 14, 14, self.w, 'h', split(12, 3), rng, base=1)
        bark_strip(f, box(0, 0, 16, 16) - box(2, 2, 14, 14), rng)
        for i in range(2, 14):
            f.add(i, 2, -1)
            f.add(2, i, -1)
        self.grid(f)

    def table_body(self, f, rng, front):
        boards(f, 2, 2, 14, 15, self.w, 'h', split(13, 4), rng)
        bark_strip(f, box(0, 0, 2, 16) | box(14, 0, 16, 16) | box(0, 0, 16, 1) | box(7, 1, 9, 16), rng)
        for y in range(1, 16):
            f.add(1, y, -1)
            f.add(15, y, -1)
            f.add(8, y, -1)
        for x in range(16):
            f.add(x, 1, -2)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        bark_strip(f, box(0, y, 16, y + 2), rng, every=3)
        for x in range(16):
            f.add(x, y + 1, -1)
            f.add(x, y + 2, -2)


    def __init__(self):
        super().__init__()
        self.lock_mat = BRASS

    def fittings(self, ch, rng):
        for f in ch.sides():
            posts = box(0, 0, 2, 14) | box(f.w - 2, 0, f.w, 14)
            bark_strip(f, posts | box(0, 0, f.w, 1) | box(0, 13, f.w, 14), rng)
            bark_strip(f, box(2, 4, f.w - 2, 5), rng, every=6)
            for y in range(14):
                f.add(1, y, -1)        # the posts' inner edges in shadow
                f.add(f.w - 1, y, -1)
        bark_strip(ch.top, box(0, 0, 2, 14) | box(ch.W - 2, 0, ch.W, 14) | box(0, 0, ch.W, 1) | box(0, 13, ch.W, 14),
                   rng)
        for y in range(1, 13):
            ch.top.add(2, y, -1)


class Jungle(Look):
    """A temple chest: jungle wood framed round sunken panels, a gold lock, and a vine grown over its lid and down
    one corner."""
    name = 'jungle'
    TOOLS = ('machete', 'rope', 'trowel')

    def table_top(self, f, rng):
        fill(f, 1, 1, 15, 15, self.w, 1)
        grain(f, 1, 1, 15, 15, self.w, 'h', rng, base=1, amp=(0, 1))
        self.panel(f, 2, 2, 14, 14, rng)
        frame(f, 0, 0, 16, 16, self.w, -4, -6)
        self.grid(f, tone=-6)
        sprite(f, 0, 0, self.VINE_TOP[:9], {'v': (VINE, 0), 'L': (LEAF, 1), 'l': (LEAF, -1)})

    def table_body(self, f, rng, front):
        fill(f, 1, 2, 15, 15, self.w, 1)
        grain(f, 1, 2, 15, 15, self.w, 'h', rng, base=1, amp=(0, 1))
        self.panel(f, 2, 3, 7, 14, rng)
        self.panel(f, 9, 3, 14, 14, rng)
        self.table_frame(f)
        if front:
            sprite(f, 0, 0, self.VINE_FRONT, {'v': (VINE, 0), 'L': (LEAF, 1), 'l': (LEAF, -1)})

    def hoop(self, f, y, rng, mat=None, rivets=True):
        """A hoop of vine, twisted round."""
        for x in range(16):
            f.put(x, y, VINE, (1, 0, -1, 0)[x % 4])
            f.put(x, y + 1, VINE, (-1, 0, 1, 0)[x % 4] - 1)
            f.add(x, y + 2, -2)
        for x in (5, 12) if y == self.HOOPS[0] else (9,):
            sprite(f, x, y - 1, ['LL', 'lL'], {'L': (LEAF, 1), 'l': (LEAF, -1)})

    def barrel_extra(self, side, top, open_, bottom, rng):
        sprite(top, 9, 5, ['.LL', 'LlL', 'l..'], {'L': (LEAF, 1), 'l': (LEAF, -1)})


    def __init__(self):
        super().__init__()
        self.lock_mat = GOLD

    def side_boards(self, f, name, rng):
        boards(f, 1, 1, f.w - 1, 4, self.w, 'h', [3], rng, base=1)
        fill(f, 1, 5, f.w - 1, 13, self.w, 1)
        grain(f, 1, 5, f.w - 1, 13, self.w, 'h', rng, base=1, amp=(0, 1))
        if name in ('front', 'back'):
            mid = f.w // 2
            panels = [(2, mid - 1), (mid + 1, f.w - 2)]
        else:
            panels = [(2, f.w - 2)]
        for x0, x1 in panels:
            self.panel(f, x0, 6, x1, 12, rng)

    def panel(self, f, x0, y0, x1, y1, rng):
        grain(f, x0, y0, x1, y1, self.w, 'h', rng, base=-1, amp=(0, 1, -1))
        bevel(f, x0, y0, x1, y1, -2, 1)  # sunken: its top and left in shadow

    def top_boards(self, f, rng):
        fill(f, 1, 1, f.w - 1, 13, self.w, 1)
        grain(f, 1, 1, f.w - 1, 13, self.w, 'h', rng, base=1, amp=(0, 1))
        if f.w == 14:
            self.panel(f, 2, 2, 12, 12, rng)
        else:
            self.panel(f, 2, 2, 14, 12, rng)
            self.panel(f, 16, 2, 28, 12, rng)

    VINE_TOP = ['.v....',
                '.vLL..',
                'vlL...',
                'v.....',
                '.v....',
                '.v....',
                'Llv...',
                'Ll.v..',
                '...vLL',
                '..vlL.',
                '.v....',
                '.v....',
                'vLL...',
                'vlL...']
    VINE_FRONT = ['v.....',
                  'v.....',
                  '.vLL..',
                  '.vlL..',
                  'v.....',
                  'v.....',
                  'LL....',
                  'lL....']

    def fittings(self, ch, rng):
        legend = {'v': (VINE, 0), 'L': (LEAF, 1), 'l': (LEAF, -1)}
        sprite(ch.top, 0, 0, self.VINE_TOP, legend)
        sprite(ch.front, 0, 0, self.VINE_FRONT, legend)
        sprite(ch.west, 8, 0, self.VINE_FRONT, legend, flip=True)


class Acacia(Look):
    """A savanna chest: orange acacia boards between posts of its grey bark, lozenges of the bark set into the base,
    copper caps on the lid's corners and a copper lock."""
    name = 'acacia'
    TOOLS = ('awl', 'knife', 'file')

    def table_top(self, f, rng):
        boards(f, 2, 2, 14, 14, self.w, 'h', split(12, 3), rng, base=1)
        for x, y in box(0, 0, 16, 16) - box(2, 2, 14, 14):
            f.put(x, y, self.bark, rng.choice((0, 0, 1, -1)))
        bevel(f, 0, 0, 16, 16, 1, -2)
        raised(f, corners(f, {(0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (0, 2)}), COPPER, 0)
        self.grid(f, self.bark, -1)

    def table_body(self, f, rng, front):
        boards(f, 2, 2, 14, 15, self.w, 'h', split(13, 4), rng)
        for x0 in (0, 7, 14):
            for y in range(16):
                for x in (x0, x0 + 1):
                    f.put(x, y, self.bark, rng.choice((0, 0, 1, -1)) + (1 if x == x0 else -1))
        for x in range(16):
            f.put(x, 0, self.bark, 1)
            f.add(x, 1, -2)
        if not front:
            self.lozenge(f, 11, 8)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        """A leather strap for a hoop, fixed with copper rivets."""
        hband(f, y, 2, 0, 16, LEATHER, tone=-2)
        for x in (2, 7, 12):
            f.put(x, y, COPPER, 2)
            f.put(x, y + 1, COPPER, -1)
        for x in range(16):
            f.add(x, y + 2, -2)

    def barrel_extra(self, side, top, open_, bottom, rng):
        raised(top, box(9, 7, 11, 9), COPPER, 0)


    def __init__(self):
        super().__init__()
        self.lock_mat = COPPER
        self.bark = ACACIA_BARK

    def fittings(self, ch, rng):
        for f in ch.sides():
            for x0 in (0, f.w - 2):
                for y in range(14):
                    for x in (x0, x0 + 1):
                        f.put(x, y, self.bark, rng.choice((0, 0, 1, -1)) + (1 if x == x0 else -1))
            for x in range(2, f.w - 2):
                f.put(x, 0, self.bark, 0)
                f.put(x, 13, self.bark, -2)
        # lozenges of the grey bark wood set into the base, either side of the lock and on each end
        for f in ch.sides():
            if f is ch.front or f is ch.back:
                mid = f.w // 2
                centres = [(mid - 1) // 2 + 1, f.w - 1 - ((mid - 1) // 2 + 1)] if f.w == 14 else \
                          [5, 10, f.w - 11, f.w - 6]
            else:
                centres = [f.w // 2 - 1]
            for cx in centres:
                self.lozenge(f, cx, 9)
        caps = corners(ch.top, {(0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (0, 2)})
        raised(ch.top, caps, COPPER, 0)

    def lozenge(self, f, cx, cy):
        pixels = {(cx + dx, cy + dy) for dx in range(-2, 3) for dy in range(-2, 3) if abs(dx) + abs(dy) <= 2}
        raised(f, pixels, self.bark, 1, up=1, down=-2)
        f.put(cx, cy, self.bark, 3)


class DarkOak(Look):
    """A manor chest: dark oak raised panels in a darker frame, silver caps on every corner and a silver escutcheon
    round the lock."""
    name = 'dark_oak'
    TOOLS = ('square', 'handsaw', 'dividers')
    handle = PALE_HANDLE
    HOOPS = (2, 7, 12)

    def table_top(self, f, rng):
        grain(f, 1, 1, 15, 15, self.w, 'h', rng, base=0, amp=(0, 1))
        grain(f, 2, 2, 14, 14, self.w, 'h', rng, base=2, amp=(0, 1))
        bevel(f, 2, 2, 14, 14, 1, -3)
        frame(f, 0, 0, 16, 16, self.w, -4, -6)
        raised(f, corners(f, {(0, 0), (1, 0), (2, 0), (0, 1), (0, 2)}), SILVER, 0)
        self.grid(f, SILVER, -2)

    def table_body(self, f, rng, front):
        grain(f, 1, 2, 15, 15, self.w, 'h', rng, base=0, amp=(0, 1))
        for x0, x1 in ((2, 7), (9, 14)):
            grain(f, x0, 3, x1, 14, self.w, 'h', rng, base=2, amp=(0, 1))
            bevel(f, x0, 3, x1, 14, 1, -3)
        self.table_frame(f)
        raised(f, {(0, 13), (0, 14), (0, 15), (1, 15), (2, 15)}, SILVER, 0)
        raised(f, {(15, 13), (15, 14), (15, 15), (14, 15), (13, 15)}, SILVER, 0)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        hband(f, y, 1, 0, 16, SILVER, tone=-2)
        for x in range(16):
            f.add(x, y + 1, -2)

    def barrel_extra(self, side, top, open_, bottom, rng):
        raised(top, {(7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)}, SILVER, 1)


    def __init__(self):
        super().__init__()
        self.lock_mat = SILVER

    def side_boards(self, f, name, rng):
        boards(f, 1, 1, f.w - 1, 4, self.w, 'h', [3], rng, base=1, amp=(0, 1))
        grain(f, 1, 5, f.w - 1, 13, self.w, 'h', rng, base=0, amp=(0, 1))
        if name in ('front', 'back'):
            mid = f.w // 2
            panels = [(2, mid - 1), (mid + 1, f.w - 2)]
        else:
            panels = [(2, f.w - 2)]
        for x0, x1 in panels:
            grain(f, x0, 6, x1, 12, self.w, 'h', rng, base=2, amp=(0, 1))
            bevel(f, x0, 6, x1, 12, 1, -3)

    def top_boards(self, f, rng):
        grain(f, 1, 1, f.w - 1, 13, self.w, 'h', rng, base=0, amp=(0, 1))
        spans = [(2, 12)] if f.w == 14 else [(2, 14), (16, 28)]
        for x0, x1 in spans:
            grain(f, x0, 2, x1, 12, self.w, 'h', rng, base=2, amp=(0, 1))
            bevel(f, x0, 2, x1, 12, 1, -3)

    def trap_box(self, ch):
        return ch.lx - 2, 1, ch.lx + 4, 9

    def fittings(self, ch, rng):
        cap = {(0, 0), (1, 0), (2, 0), (0, 1), (0, 2)}
        for f in ch.sides() + (ch.top,):
            raised(f, corners(f, cap), SILVER, 0)
        lx = ch.lx
        # an escutcheon behind the lock, its rim showing round it
        raised(ch.front, box(lx - 1, 2, lx + 3, 8) - {(lx - 1, 2), (lx + 2, 2), (lx - 1, 7), (lx + 2, 7)}, SILVER, -1)


class Mangrove(Look):
    """A sailor's chest: mangrove boards laid clinker like a hull, a rope round it where the lid shuts and rope handles
    on its ends, its corners capped and its lock in sea-green copper."""
    name = 'mangrove'
    TOOLS = ('hook', 'rope', 'spike')
    handle = PALE_HANDLE

    def table_top(self, f, rng):
        boards(f, 1, 1, 15, 15, self.w, 'h', split(14, 4), rng, base=1)
        rope(f, [(x, 0) for x in range(16)] + [(15, y) for y in range(1, 16)] +
             [(x, 15) for x in range(14, -1, -1)] + [(0, y) for y in range(14, 0, -1)])
        raised(f, corners(f, {(1, 1), (2, 1), (1, 2)}), VERDIGRIS, 0)
        self.grid(f, tone=-4)

    def table_body(self, f, rng, front):
        self.clinker(f, 1, 2, 15, 15, rng)
        self.table_frame(f)
        rope(f, [(x, 1) for x in range(16)])

    def hoop(self, f, y, rng, mat=None, rivets=True):
        rope(f, [(x, y) for x in range(16)])
        rope(f, [(x, y + 1) for x in range(1, 17)])
        for x in range(16):
            f.add(x, y + 1, -1)
            f.add(x, y + 2, -2)

    def barrel_extra(self, side, top, open_, bottom, rng):
        raised(top, box(9, 7, 11, 9), CORD, 0)  # a cork bung


    def __init__(self):
        super().__init__()
        self.lock_mat = VERDIGRIS

    def clinker(self, f, x0, y0, x1, y1, rng):
        """Boards laid clinker, each lapping over the one below: shaded where it tucks under the one above, lit along
        its lower edge."""
        grain(f, x0, y0, x1, y1, self.w, 'h', rng, amp=(0, 1), runs=(3, 6))
        for y in range(y0, y1):
            k = (y - y0) % 3
            shift(f, x0, y, x1, y + 1, (-2, 0, 1)[k])

    def side_boards(self, f, name, rng):
        self.clinker(f, 1, 1, f.w - 1, 4, rng)
        self.clinker(f, 1, 5, f.w - 1, 13, rng)

    def top_boards(self, f, rng):
        boards(f, 1, 1, f.w - 1, 13, self.w, 'h', [3, 4, 3], rng)

    def fittings(self, ch, rng):
        for f in ch.sides():
            rope(f, [(x, 4) for x in range(f.w)])
        # rope handles on the ends, hung from two copper cleats
        for f in (ch.west, ch.east):
            for x in (4, 9):
                raised(f, {(x, 6)}, VERDIGRIS, 1)
            rope(f, [(4, 7), (4, 8), (5, 9), (6, 10), (7, 10), (8, 9), (9, 8), (9, 7)])
        cap = {(0, 0), (1, 0), (0, 1)}
        for f in (ch.front, ch.back, ch.top):
            raised(f, corners(f, cap), VERDIGRIS, 0)


class Cherry(Look):
    """A cherry hope chest, as cute as the wood's blossom (0.80.0, Taran: "Can you make the cherry ones cuter?"): soft
    pink boards with cream nail heads like vanilla's cherry trapdoor's, a gold heart hung on the lock (a rose red one
    on a trapped chest), a heart carved in each side and blossoms fallen on the lid, drawn as vanilla's pink petals
    draw them. Its table hangs pink-handled garden tools under a heart carved where its post meets the top, and its
    barrel has cream hoops, a heart carved between them and a blossom on its head."""
    name = 'cherry'
    TOOLS = ('shears', 'trowel', 'brush')

    # pink petals' flowers: big, middle and small; their petals lit, their hearts deeper pink
    BIG = ('..aaa..',
           '..cac..',
           'acdedca',
           'aaefeaa',
           'acdedca',
           '..cac..',
           '..aaa..')
    MID = ('.aaa.',
           'acdca',
           'adfda',
           'acdca',
           '.aaa.')
    SMALL = ('.a.',
             'ada',
             '.a.')
    FLOWER = {'a': (BLOSSOM, 2), 'c': (BLOSSOM, 1), 'e': (BLOSSOM, 0), 'd': (BLOSSOM, -1), 'f': (BLOSSOM, -3)}

    HEART = ('.XX..XX.',  # the lock's, its dip where the latch hangs
             'XXXXXXXX',
             'XXXXXXXX',
             'XXXXXXXX',
             '.XXXXXX.',
             '..XXXX..',
             '...XX...')
    SIDE_HEART = ('XX.XX',
                  'XXXXX',
                  '.XXX.',
                  '..X..')
    POST_HEART = ('X..X',
                  'XXXX',
                  '.XX.')

    def __init__(self):
        super().__init__()
        self.lock_mat = GOLD

    @property
    def handle(self):
        return PINK_HANDLE

    # ---------------------------------------------------------------- shapes

    @staticmethod
    def shape(rows, x, y):
        return {(x + i, y + j) for j, r in enumerate(rows) for i, c in enumerate(r) if c != '.'}

    def blossom(self, f, rows, x, y):
        """A blossom lying on a face: its petals, and their soft shadow on the wood below and to the right."""
        petals = self.shape(rows, x, y)
        for i, j in petals:
            if (i + 1, j + 1) not in petals:
                f.add(i + 1, j + 1, -1)
        sprite(f, x, y, rows, self.FLOWER)

    def carve(self, f, rows, x, y, depth=-4):
        """A shape carved into smoothed wood: darker, its top and left walls in shadow, its bottom and right lit."""
        cut = self.shape(rows, x, y)
        for i, j in cut:
            t = depth
            if (i - 1, j) not in cut or (i, j - 1) not in cut:
                t -= 1
            elif (i + 1, j) not in cut or (i, j + 1) not in cut:
                t += 1
            f.put(i, j, self.w, t)

    @staticmethod
    def nail(f, x, y):
        f.put(x, y, CREAM, 1)
        f.add(x + 1, y + 1, -1)

    # ---------------------------------------------------------------- chest

    def side_boards(self, f, name, rng):
        boards(f, 1, 1, f.w - 1, 4, self.w, 'h', [3], rng, amp=(0, 1), runs=(3, 6))
        boards(f, 1, 5, f.w - 1, 13, self.w, 'h', [4, 3], rng, amp=(0, 1), runs=(3, 6))

    def top_boards(self, f, rng):
        boards(f, 1, 1, f.w - 1, 13, self.w, 'h', [3, 4, 3], rng, amp=(0, 1), runs=(3, 6))

    def frames(self, ch):
        """A softer frame than the other woods', the lid's edge too."""
        for f in ch.sides():
            frame(f, 0, 0, f.w, 14, self.w, -3, -5)
        for f in (ch.top, ch.lid_in, ch.floor, ch.bottom):
            frame(f, 0, 0, ch.W, 14, self.w, -3, -4)

    def seam(self, ch):
        for f in ch.sides():
            for x in range(1, f.w - 1):
                f.put(x, 4, self.w, -4)
                f.add(x, 5, -1)

    def heart(self, ch):
        return self.shape(self.HEART, ch.lx - 3, 6)

    @staticmethod
    def outlined(f, shape, mat):
        """A raised metal shape that reads at a distance: its rim a tone or two darker all round (the top and left
        less), the inside lit just within its top and left rim, and a glint on it."""
        def out(x, y):
            return (x, y) not in shape
        for x, y in shape:
            if out(x + 1, y) or out(x, y + 1):
                t = -2
            elif out(x - 1, y) or out(x, y - 1):
                t = -1
            elif out(x - 1, y - 1) or out(x - 2, y) or out(x, y - 2):
                t = 1
            else:
                t = 0
            f.put(x, y, mat, t)

    def fittings(self, ch, rng):
        for f in ch.sides():
            for x in (1, f.w - 2):
                for y in (2, 11):
                    self.nail(f, x, y)
        for f in (ch.west, ch.east):
            self.carve(f, self.SIDE_HEART, 5, 7)
        heart = self.heart(ch)
        self.outlined(ch.front, heart, GOLD)
        ch.front.put(ch.lx - 2, 7, GOLD, 3)  # a glint on its left lobe
        for x, y in heart:
            if (x + 1, y + 1) not in heart:
                ch.front.add(x + 1, y + 1, -1)
        if ch.W == 14:
            self.blossom(ch.top, self.BIG, 6, 1)
            self.blossom(ch.top, self.SMALL, 2, 8)
            self.blossom(ch.top, ('a',), 10, 10)
        else:
            self.blossom(ch.top, self.BIG, 19, 1)
            self.blossom(ch.top, self.MID, 6, 6)
            self.blossom(ch.top, self.SMALL, 14, 9)
            self.blossom(ch.top, ('a',), 26, 10)

    def trap(self, ch):
        """A trapped one's heart is rose red."""
        for x, y in self.heart(ch):
            ch.front.put(x, y, ROSE_RED, ch.front.at(x, y)[1])

    # ---------------------------------------------------------------- table

    def table_top(self, f, rng):
        boards(f, 1, 1, 15, 15, self.w, 'h', split(14, 4), rng, base=1, amp=(0, 1), runs=(3, 6))
        frame(f, 0, 0, 16, 16, self.w, -3, -5)
        self.grid(f, tone=-5)
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            f.put(x, y, CREAM, 0)
        self.blossom(f, self.MID, 11, 0)
        self.blossom(f, self.SMALL, 1, 12)

    def table_body(self, f, rng, front):
        boards(f, 1, 2, 15, 15, self.w, 'h', split(13, 4), rng, amp=(0, 1), runs=(3, 6))
        self.table_frame(f)
        for x in (1, 14):
            f.put(x, 2, CREAM, 0)
        self.carve(f, self.POST_HEART, 6, 2, depth=-5)

    # ---------------------------------------------------------------- barrel

    def hoop(self, f, y, rng, mat=None, rivets=True):
        hband(f, y, 2, 0, 16, CREAM, tone=-1)
        for x in range(16):
            f.add(x, y + 2, -1)

    def barrel_extra(self, side, top, open_, bottom, rng):
        self.carve(side, self.SIDE_HEART, 5, 6)
        self.blossom(top, self.BIG, 4, 4)


class Bamboo(Look):
    """A bamboo hamper: woven bamboo panels in a frame of green canes, cord lashed where the canes cross, shut with a
    toggle and loop."""
    name = 'bamboo'
    TOOLS = ('drawknife', 'knife', 'awl')

    def table_top(self, f, rng):
        weave(f, 1, 1, 15, 15, self.w)
        for a, b in ((0, 1), (15, 16)):
            stalk(f, 0, a, 16, b, CANE, 'h', rng)
            stalk(f, a, 0, b, 16, CANE, 'v', rng)
        self.grid(f, CANE, -1)
        for x, y in corners(f, {(0, 0)}):
            f.put(x, y, CORD, 1)

    def table_body(self, f, rng, front):
        weave(f, 1, 2, 15, 15, self.w)
        stalk(f, 0, 0, 16, 1, CANE, 'h', rng)
        stalk(f, 0, 15, 16, 16, CANE, 'h', rng)
        for x in (0, 15):
            stalk(f, x, 0, x + 1, 16, CANE, 'v', rng)
        stalk(f, 7, 1, 9, 15, CANE, 'v', rng)
        for x in range(1, 15):
            f.add(x, 1, -2)
        for x, y in ((0, 0), (15, 0), (7, 0), (8, 0), (0, 15), (15, 15)):
            f.put(x, y, CORD, 1)

    def staves(self, f, rng):
        """Canes for staves, each with its nodes."""
        for x in range(0, 16, 4):
            stalk(f, x, 0, x + 3, 16, self.w, 'v', rng, nodes=5)
            for y in range(16):
                f.put(x + 3, y, self.w, -4)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        rope(f, [(x, y) for x in range(16)], CORD)
        rope(f, [(x, y + 1) for x in range(1, 17)], CORD)
        for x in range(16):
            f.add(x, y + 1, -1)
            f.add(x, y + 2, -2)

    def head(self, f, rng):
        self.rim(f, rng)
        disc = circle(7.5, 7.5, 6.2)
        weave(f, 2, 2, 14, 14, self.w)
        for x, y in box(2, 2, 14, 14) - disc:
            f.put(x, y, self.w, -3)
        for x, y in disc:
            if (x - 1, y) not in disc or (x, y - 1) not in disc:
                f.add(x, y, -2)


    def __init__(self):
        super().__init__()
        self.frame_mat = CANE
        self.lock_mat = CANE

    def side_boards(self, f, name, rng):
        weave(f, 1, 1, f.w - 1, 4, self.w)
        weave(f, 1, 5, f.w - 1, 13, self.w, dy=1)

    def top_boards(self, f, rng):
        weave(f, 1, 1, f.w - 1, 13, self.w)

    def frames(self, ch):
        rng = random.Random(f'bamboo canes {ch.W}')
        for f in ch.sides():
            stalk(f, 0, 0, f.w, 1, CANE, 'h', rng)
            stalk(f, 0, 13, f.w, 14, CANE, 'h', rng)
            stalk(f, 0, 0, 1, 14, CANE, 'v', rng)
            stalk(f, f.w - 1, 0, f.w, 14, CANE, 'v', rng)
        for f in (ch.top, ch.lid_in, ch.floor, ch.bottom):
            stalk(f, 0, 0, f.w, 1, CANE, 'h', rng)
            stalk(f, 0, 13, f.w, 14, CANE, 'h', rng)
            stalk(f, 0, 0, 1, 14, CANE, 'v', rng)
            stalk(f, f.w - 1, 0, f.w, 14, CANE, 'v', rng)

    def seam(self, ch):
        rng = random.Random(f'bamboo seam {ch.W}')
        for f in ch.sides():
            stalk(f, 1, 4, f.w - 1, 5, CANE, 'h', rng)
            shift(f, 1, 5, f.w - 1, 6, -1)

    def fittings(self, ch, rng):
        for f in ch.sides():
            for x in (0, f.w - 1):
                for y in (0, 4, 13):
                    f.put(x, y, CORD, 1 if y != 13 else 0)

    LOCK = ('cc',
            'cC',
            'hm',
            'cC')

    def lock(self, ch):
        legend = {'c': (CORD, 1), 'C': (CORD, -1), 'h': (CANE, 2), 'm': (CANE, 0)}
        sprite(ch.lock['south'], 0, 0, self.LOCK, legend)
        for k in ('north', 'west', 'east'):
            sprite(ch.lock[k], 0, 0, [r[:ch.lock[k].w] for r in ('cC', 'cC', 'mm', 'cC')], legend)
        fill(ch.lock['up'], 0, 0, 2, 1, CORD, 1)
        fill(ch.lock['down'], 0, 0, 2, 1, CORD, -1)


class Crimson(Look):
    """A bastion's treasure chest: crimson boards bound in gold, a gold band studded round it where the lid shuts, gold
    caps on its corners and a gold lock."""
    name = 'crimson'
    TOOLS = ('tongs', 'hammer', 'file')
    handle = PALE_HANDLE

    def table_top(self, f, rng):
        boards(f, 1, 1, 15, 15, self.w, 'h', split(14, 4), rng, base=1)
        frame(f, 0, 0, 16, 16, self.w, -4, -6)
        raised(f, corners(f, {(0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (0, 2)}), GOLD, -1)
        self.grid(f, GOLD, -1)

    def table_body(self, f, rng, front):
        boards(f, 1, 2, 15, 15, self.w, 'h', split(13, 4), rng)
        self.table_frame(f)
        hband(f, 1, 2, 0, 16, GOLD, rivets=range(1, 16, 3), tone=-1)
        raised(f, {(0, 15), (1, 15), (0, 14), (15, 15), (14, 15), (15, 14)}, GOLD, -1)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        hband(f, y, 2, 0, 16, GOLD, rivets=(1, 5, 9, 13), tone=-1)
        for x in range(16):
            f.add(x, y + 2, -2)

    def barrel_extra(self, side, top, open_, bottom, rng):
        raised(top, box(9, 7, 11, 9), GOLD, 0)


    def __init__(self):
        super().__init__()
        self.lock_mat = GOLD

    def seam(self, ch):
        for f in ch.sides():
            hband(f, 4, 2, 0, f.w, GOLD, rivets=range(2, f.w - 1, 3), tone=-1)

    def fittings(self, ch, rng):
        cap = {(0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (0, 2)}
        for f in ch.sides() + (ch.top,):
            raised(f, corners(f, cap), GOLD, -1)


class Warped(Look):
    """A chest of the warped forest: teal boards in a heavy frame of polished blackstone, studded with warped wart that
    glows, and a blackstone lock with a glowing keyhole."""
    name = 'warped'
    TOOLS = ('pliers', 'dividers', 'hammer')
    handle = PALE_HANDLE

    def table_top(self, f, rng):
        boards(f, 2, 2, 14, 14, self.w, 'h', split(12, 3), rng, base=1)
        raised(f, box(0, 0, 16, 16) - box(2, 2, 14, 14), BLACKSTONE, 1)
        self.grid(f, BLACKSTONE, 0)
        for x, y in corners(f, {(1, 1)}):
            f.put(x, y, GLOW, 2)

    def table_body(self, f, rng, front):
        boards(f, 2, 2, 14, 14, self.w, 'h', split(12, 3), rng)
        raised(f, box(0, 0, 16, 16) - box(2, 2, 14, 14), BLACKSTONE, 1)
        for x, y in corners(f, {(1, 1)}):
            f.put(x, y, GLOW, 2)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        hband(f, y, 2, 0, 16, BLACKSTONE, tone=0)
        for x in (3, 11):
            f.put(x, y, GLOW, 2)
            f.put(x, y + 1, GLOW, 0)
        for x in range(16):
            f.add(x, y + 2, -2)

    def barrel_extra(self, side, top, open_, bottom, rng):
        top.put(9, 7, GLOW, 2)
        top.put(10, 7, GLOW, 1)
        top.put(9, 8, GLOW, 0)
        top.put(10, 8, GLOW, -1)


    def __init__(self):
        super().__init__()
        self.lock_mat = BLACKSTONE

    def side_boards(self, f, name, rng):
        boards(f, 2, 2, f.w - 2, 4, self.w, 'h', [2], rng)
        boards(f, 2, 5, f.w - 2, 12, self.w, 'h', split(7, 2), rng)

    def top_boards(self, f, rng):
        boards(f, 2, 2, f.w - 2, 12, self.w, 'h', split(10, 3), rng)

    def frames(self, ch):
        for f in ch.sides() + (ch.top,):
            raised(f, box(0, 0, f.w, 14) - box(2, 2, f.w - 2, 12), BLACKSTONE, 1)
        for f in (ch.lid_in, ch.floor, ch.bottom):
            frame(f, 0, 0, ch.W, 14, BLACKSTONE, 1, -1)

    def seam(self, ch):
        for f in ch.sides():
            hband(f, 4, 1, 0, f.w, BLACKSTONE, tone=0)
            shift(f, 2, 5, f.w - 2, 6, -2)

    def fittings(self, ch, rng):
        for f in ch.sides() + (ch.top,):
            for x, y in corners(f, {(1, 1)}):
                f.put(x, y, GLOW, 2)
        for f in ch.sides():
            for x in range(3, f.w - 3, 4 if f.w == 14 else 5):
                if f is ch.front and abs(x - ch.lx - 0.5) < 3:
                    continue
                f.put(x, 4, GLOW, 1)

    def lock(self, ch):
        super().lock(ch)
        ch.lock['south'].put(0, 2, GLOW, 2)
        ch.lock['south'].put(1, 2, GLOW, 0)


class Oak(Look):
    """Oak's barrel (its chest and table are vanilla's): a cask of oak staves bound with two pairs of thin iron hoops
    near its ends, and an oak head with a batten across it and a wooden bung."""
    name = 'oak'
    has_chest = False
    HOOPS = (1, 3, 11, 13)

    def hoop(self, f, y, rng, mat=None, rivets=True):
        hband(f, y, 1, 0, 16, IRON, rivets=(5, 13) if y in (3, 11) else (), tone=0)
        for x in range(16):
            f.add(x, y + 1, -2)

    def barrel_extra(self, side, top, open_, bottom, rng):
        # a batten nailed across the head's boards, and a bung beside it
        for x in range(3, 13):
            top.put(x, 7, self.w, 1)
            top.put(x, 8, self.w, -1)
        for x in (4, 11):
            top.put(x, 7, IRON, 2)
        raised(top, box(7, 10, 9, 12), self.w, -3)


LOOKS = {look.name: look for look in (Oak(), Spruce(), Birch(), Jungle(), Acacia(), DarkOak(), Mangrove(), Cherry(),
                                       Bamboo(), Crimson(), Warped())}
