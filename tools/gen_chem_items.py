"""
The chemicals' and the dyes' items, drawn again and shaded as vanilla shades its items (Taran, 2026-11-30: "Can you
improve the shading on textures for chemicals and dyes?"). Before this the powders were flat mounds with no outline, a
third of vanilla's contrast; the crystals, needles and granules were outlined round every piece in one fixed colour, so
a heap read as a honeycomb; and the six crystal dyes' outlines and the iron catalyst's were all but black.

Every picture here is lit from the top left, as vanilla's items are, in a few tones of its own colours moved in OKLab
lightness, the shadows leaning cool and the lights warm. Each piece is shaded as the solid it is: a heap of powder as a
cone (its left flank lit, its right in shade, speckled with grains), a crystal by its faces (the top lit, the left in
light shade, the right in deeper), a bead or a lump as a ball. A pixel on a piece's lit edge steps a tone up, one on its
shadowed edge a tone down, and where a piece lies over the one behind it, that one's edge is creased a little darker.
The outline round the whole takes the colour beside it, darkened as the ore items' and the car's are (gen_ore_items,
0.65.0): to 0.45 of its lightness on the top and left, 0.36 on the bottom and right and 0.5 in a gap the pieces close
round, never below OKLab lightness 0.20. No inner pixel goes below 0.45 of the picture's mean lightness.

The dyes: the six crystal dyes (the coal tar dyes and verdigris) keep their heap of shards, shaded the same way; the
earth dyes (ochre, sienna) and the mixed ones (the pale shades and orchid) keep vanilla's brown and purple dyes'
drawings, as vanilla's own mixed dyes share one, moved to their colour keeping vanilla's contrast: each pixel's
lightness is scaled from the template's mean rather than offset from it, so a pale dye's outline is as dark beside its
body as purple's is (it had been 0.70 of the body's lightness; vanilla's are 0.47 to 0.50).

gen_assets, gen_powergrid, gen_air_art and gen_dyes_art save texture(name) for each chemical; gen_colours.dye_texture
calls crystal_dye() or restyled_dye() for each new colour's dye.
"""
import math
import random

from PIL import Image

import gen_colours as C

N4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
# where the light comes from: the left, above and in front (x right, y up, z towards the eye)
_L = (-0.52, 0.62, 0.59)
LIGHT = tuple(c / math.sqrt(sum(v * v for v in _L)) for c in _L)
STEP = 0.075              # OKLab lightness between two tones
OUTLINE_LIT, OUTLINE_SHADOW, OUTLINE_CORNER, OUTLINE_CREVICE = 0.45, 0.36, 0.405, 0.5
SEAM = 0.72               # where a piece lies over another, that one's edge is creased to this share of its lightness
FLOOR = 0.20              # OKLab L no outline goes below (luma ~22; vanilla's flint and coal sit at 14 to 21)
INNER = 0.45              # no inner pixel is shaded below this share of the picture's mean luma
COOL, WARM = (0.0, -0.012), (0.002, 0.008)   # OKLab a/b a shadow and a light lean by, each tone


def luma(rgb):
    return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]


def tone(base, k, cool=COOL, warm=WARM, step=STEP):
    """`base` moved k tones in OKLab lightness; a shadow leans `cool` and a light `warm` (OKLab a/b per tone)."""
    L, a, b = C.oklab(base)
    shift = cool if k < 0 else warm
    return C.from_oklab((min(1.0, L + k * step), a + shift[0] * abs(k), b + shift[1] * abs(k)))


def lambert(n):
    m = math.sqrt(sum(c * c for c in n)) or 1.0
    return sum(a * b / m for a, b in zip(n, LIGHT))


def darken(rgb, share, chroma=0.85):
    """rgb at `share` of its luma (its OKLab L times share ** 0.733), its chroma times `chroma`, no darker than FLOOR."""
    L, a, b = C.oklab(rgb)
    return C.from_oklab((max(FLOOR, L * share ** 0.733), a * chroma, b * chroma))


def lift(rgb, target):
    """rgb lightened until its luma reaches `target`."""
    L, a, b = C.oklab(rgb)
    while luma(C.from_oklab((L, a, b))) < target and L < 1:
        L += 0.005
    return C.from_oklab((L, a, b))


def bands(values, lit=0.3, far=0.25):
    """Each pixel's tone from how lit it is: the most lit `lit` share +1, the least lit `far` share -1, the rest 0."""
    order = sorted(values, key=values.get)
    n = len(order)
    out = {}
    for i, p in enumerate(order):
        out[p] = -1 if i < far * n else 1 if i >= (1 - lit) * n else 0
    return out


# ------------------------------------------------------------------------------------------------ the picture

class Picture:
    """A 16x16 picture built back to front. Each pixel keeps its tone (whole steps from its piece's colour), its piece
    and the piece's colour, so the creases and the outline can be worked out from what lies beside them at the end."""

    def __init__(self, seam=SEAM):
        self.seam = seam     # how dark a crease is, as a share of the lightness it creases
        self.k = {}          # (x, y): tone
        self.base = {}       # (x, y): its piece's colour
        self.piece = {}      # (x, y): which piece
        self.opts = []       # each piece's tone options
        self.fixed = {}      # (x, y): a colour set outright (a glint, a fleck)
        self.creased = set()

    def add(self, pixels, base, edges=True, seam='all', **opts):
        """pixels: {(x, y): tone}; the piece lies over what is drawn already. Its lit edge (open above or to the left)
        steps a tone up and its shadowed edge (open below or to the right) a tone down. Where it lies over a piece
        drawn before, that one's pixels along its edge are creased: all round it, or with seam='shadow' only below and
        to the right of it, as a little lump casts its shadow."""
        pid = len(self.opts)
        self.opts.append(opts)
        pixels = {p: k for p, k in pixels.items() if 0 <= p[0] < 16 and 0 <= p[1] < 16}
        if seam:
            sides = N4 if seam == 'all' else ((1, 0), (0, 1))
            for (x, y) in pixels:
                for dx, dy in sides:
                    n = (x + dx, y + dy)
                    if n not in pixels and n in self.piece and n not in self.fixed:
                        self.creased.add(n)
        for p, k in pixels.items():
            if edges:
                x, y = p
                lit = (x, y - 1) not in pixels or (x - 1, y) not in pixels
                dim = (x, y + 1) not in pixels or (x + 1, y) not in pixels
                k += 1 if lit and not dim else -1 if dim and not lit else 0
            self.k[p] = k
            self.base[p] = base
            self.piece[p] = pid
            self.fixed.pop(p, None)
            self.creased.discard(p)
        return pid

    def put(self, p, rgb):
        """A colour set outright on a pixel already drawn (a glint, a fleck)."""
        if p in self.k:
            self.fixed[p] = rgb
            self.creased.discard(p)

    def shift(self, p, dk):
        if p in self.k:
            self.k[p] += dk

    def render(self):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = img.load()
        cols = {}
        for p in self.k:
            if p in self.fixed:
                cols[p] = self.fixed[p]
                continue
            rgb = tone(self.base[p], self.k[p], **self.opts[self.piece[p]])
            cols[p] = darken(rgb, self.seam, chroma=1.0) if p in self.creased else rgb
        mean = sum(luma(c) for c in cols.values()) / max(1, len(cols))
        for p, c in cols.items():
            if p not in self.fixed and luma(c) < INNER * mean:
                c = lift(c, INNER * mean)
            px[p] = c + (255,)
        outline(px, set(self.k), self.base)
        return img


def outline(px, body, base):
    """Each empty pixel beside the body takes the colour of the pieces beside it, darkened: to 0.45 of its lightness on
    the top and left, 0.36 on the bottom and right, 0.405 where it is both, and 0.5 in a gap the body closes round."""
    outside, todo = set(), [(x, y) for x in range(16) for y in (0, 15)] + [(x, y) for x in (0, 15) for y in range(16)]
    while todo:
        p = todo.pop()
        if p in outside or p in body or not (0 <= p[0] < 16 and 0 <= p[1] < 16):
            continue
        outside.add(p)
        todo += [(p[0] + dx, p[1] + dy) for dx, dy in N4]
    for y in range(16):
        for x in range(16):
            if (x, y) in body:
                continue
            near = [(dx, dy) for dx, dy in N4 if (x + dx, y + dy) in body]
            if not near:
                continue
            labs = [C.oklab(base[(x + dx, y + dy)]) for dx, dy in near]
            mean = C.from_oklab(tuple(sum(v[i] for v in labs) / len(labs) for i in range(3)))
            lit = (1, 0) in near or (0, 1) in near
            shadow = (-1, 0) in near or (0, -1) in near
            share = (OUTLINE_CREVICE if (x, y) not in outside else OUTLINE_CORNER if lit and shadow
                     else OUTLINE_LIT if lit else OUTLINE_SHADOW)
            px[x, y] = darken(mean, share) + (255,)


# ------------------------------------------------------------------------------------------------ shapes

FOOT = (0.84, 0.66, 0.36)   # the last three rows of a heap, as a share of its width: the front of its round foot


def cone(cx, top, shoulder, bottom, left, right, rng, lit=0.32, far=0.28, ragged=0.3, crown=1.0):
    """A heap of powder as it pours, as vanilla heaps its powders: its rounded crown `crown` wide either side at
    (cx, top), its sides running straight out to half-widths `left` and `right` at row `shoulder`, straight down from
    there, and the front of its round foot curving in over its last three rows to `bottom`. Each pixel's tone is how a
    cone at the angle of repose takes the light; returns {(x, y): tone}."""
    lit_by = {}
    foot = bottom - len(FOOT) + 1
    for y in range(top, bottom + 1):
        if y < shoulder:
            f = (y - top) / max(1, shoulder - top)
            hl, hr = crown + (left - crown) * f, crown + (right - crown) * f
            up = 0.75
        elif y < foot:
            hl, hr, up = left, right, 0.55
        else:
            s = FOOT[y - foot]
            hl, hr, up = left * s, right * s, 0.45 - 0.35 * (y - foot) / len(FOOT)
        if top < y < bottom:
            hl += rng.uniform(-ragged, ragged)
            hr += rng.uniform(-ragged, ragged)
        for x in range(16):
            c = x + 0.5
            if not cx - max(hl, 0.5) <= c <= cx + max(hr, 0.5):
                continue
            u = (c - cx) / max(hl if c < cx else hr, 0.5)
            u = max(-1.0, min(1.0, u))
            lit_by[(x, y)] = lambert((u * (1 - up * 0.5), up, math.sqrt(1 - u * u) * (1 - up * 0.5)))
    return bands(lit_by, lit, far)


def ball(cx, cy, rx, ry, lumps=None, rng=None, high=0.93, lit=0.72, mid=0.3):
    """A bead, a lump or a ball: {(x, y): tone}, +2 where it shines, +1 lit, 0 and -1 turning away. `lumps`: how far
    out it bulges at each of eight angles, as a share of its radius, for a rough lump."""
    out = {}
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            r = math.hypot(dx, dy)
            if lumps:
                ang = int((math.atan2(dy, dx) + math.pi) / (2 * math.pi) * len(lumps)) % len(lumps)
                r /= lumps[ang]
            if r > 1:
                continue
            n = (dx, -dy, math.sqrt(max(0.0, 1 - min(1.0, r) ** 2)))
            i = lambert(n)
            out[(x, y)] = 2 if i > high else 1 if i > lit else 0 if i > mid else -1
    return out


# ------------------------------------------------------------------------------------------------ the chemicals

def speckle(pic, pixels, rng, share, up=0.5):
    """Grains: about `share` of a heap's pixels a tone lighter (`up` of them) or darker than the cone gives them."""
    for p in sorted(pixels):
        if rng.random() < share and p in pic.k:
            pic.shift(p, 1 if rng.random() < up else -1)


def glints(pic, pixels, rng, n, rgb):
    """n glinting grains on the lit side of a heap, where a crystal face catches the light."""
    spots = [p for p in sorted(pixels) if pixels[p] >= 0 and pic.k.get(p, -9) >= 1]
    for p in rng.sample(spots, min(n, len(spots))):
        pic.put(p, rgb)


def clumps(pic, rng, n, area):
    """n little clumps standing out of a heap: a grain a tone lit with one in shade below and to the right of it."""
    spots = [p for p in sorted(area) if (p[0] + 1, p[1] + 1) in area]
    for (x, y) in rng.sample(spots, min(n, len(spots))):
        pic.shift((x, y), 1)
        pic.shift((x + 1, y + 1), -2)


POWDERS = {
    # name: colour, shadow lean (OKLab a/b per tone), heaps back to front [(cx, top, shoulder, bottom, left, right,
    # crown)], grain, extras. The white powders each have their own white and their own heap, so no two read alike
    'alumina': ((0xEA, 0xEB, 0xEE), (-0.002, -0.010), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.10, {}),
    'aluminium_hydroxide': ((0xE0, 0xE4, 0xEA), (-0.004, -0.014), [(7.5, 5, 9, 13, 6.5, 6.5, 2.0)], 0.10,
                            {'clumps': 3}),
    'titanium_dioxide': ((0xF4, 0xF4, 0xF6), (-0.002, -0.012),
                         [(9.5, 3, 8, 12, 5.5, 5.5, 1.0), (4.5, 9, 11, 13, 3.0, 3.0, 0.8)], 0.06, {}),
    'zinc_oxide': ((0xEC, 0xEB, 0xF2), (0.008, -0.016), [(6.5, 3, 8, 13, 5.0, 7.5, 1.0)], 0.12, {}),
    'soda_ash': ((0xF0, 0xF0, 0xEA), (-0.002, -0.010), [(8, 5, 9, 13, 7.0, 7.0, 2.0)], 0.18, {'glints': 3}),
    'slaked_lime': ((0xF2, 0xF2, 0xEE), (-0.002, -0.009), [(8, 2, 8, 13, 5.5, 5.5, 0.8)], 0.06, {}),
    'quicklime': ((0xEA, 0xE6, 0xDA), (0.000, -0.010), [(8, 4, 9, 13, 6.5, 6.5, 1.5)], 0.08, {'clumps': 4}),
    'chalk': ((0xEE, 0xE8, 0xD8), (0.002, -0.008), [(7, 4, 8, 13, 6.0, 6.0, 1.0), (12.5, 10, 11, 13, 2.4, 2.4, 0.8)],
              0.10, {'clumps': 2}),
    'salt': ((0xE8, 0xEC, 0xF0), (-0.004, -0.014), [(8, 3, 9, 13, 6.5, 6.5, 1.0)], 0.22, {'glints': 5}),
    'pvc_resin': ((0xF0, 0xF0, 0xEC), (-0.002, -0.010), [(9, 4, 8, 13, 5.8, 5.8, 1.0), (3.5, 10, 11, 13, 2.5, 2.5, 0.8)],
                  0.08, {}),
    'naphthalene': ((0xEE, 0xF0, 0xF2), (-0.002, -0.012), [(8, 4, 9, 13, 6.8, 6.8, 1.5)], 0.12, {'glints': 6}),
    'phenylglycine': ((0xF0, 0xEE, 0xE4), (0.000, -0.010), [(9, 4, 8, 13, 7.0, 5.0, 1.0)], 0.10, {}),
    'kelp_ash': ((0x6C, 0x72, 0x64), (-0.004, -0.006), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.22, {'flecks': 4}),
    'phosphor': ((0xBC, 0xEA, 0x9E), (-0.006, -0.010), [(8, 3, 8, 13, 6.2, 6.0, 1.0)], 0.14, {'glints': 4}),
    # the old metals (0.121.0): white arsenic, a heavy white powder with a faint grey cast, settled off fumes; bone
    # ash, chalky and a little warm, burnt bones crumbled, a cupel's worth heaped with a crumb of bone beside it
    'white_arsenic': ((0xEC, 0xEC, 0xEA), (-0.002, -0.012), [(8, 4, 9, 13, 6.6, 6.6, 1.2)], 0.12, {'glints': 2}),
    'bone_ash': ((0xEC, 0xE6, 0xD8), (0.002, -0.008), [(7, 3, 8, 13, 5.8, 6.2, 1.0), (12.5, 10, 11, 13, 2.2, 2.2, 0.8)],
                 0.10, {'clumps': 3}),
    # the earths (0.122.0): magnesium hydroxide, milk of magnesia, a soft cool white heaped low and broad; beryllium
    # hydroxide, a gelatinous white settled in clumps; magnesium fluoride, a fine white with a faint violet cast, in
    # two heaps; crude boron, a greyer brown flecked with the white magnesia caked in it; boron, the brown powder
    'magnesium_hydroxide': ((0xF0, 0xF2, 0xF2), (-0.004, -0.012), [(8, 5, 10, 13, 7.0, 7.0, 1.6)], 0.08,
                            {'clumps': 2}),
    'beryllium_hydroxide': ((0xEE, 0xEE, 0xE8), (-0.002, -0.010), [(7.5, 4, 9, 13, 6.2, 6.6, 1.4)], 0.10,
                            {'clumps': 5}),
    'magnesium_fluoride': ((0xF0, 0xEE, 0xF2), (0.004, -0.012),
                           [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 6, 10, 13, 4.0, 4.0, 1.0)], 0.06, {}),
    'crude_boron': ((0x66, 0x5A, 0x50), (0.002, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.18, {'glints': 8}),
    'boron': ((0x74, 0x56, 0x3E), (0.004, -0.004), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.14, {}),
    # the refinery leftovers (0.124.0): ammonium vanadate a white powder with the faint straw cast it settles with;
    # vanadium oxide the orange powder fired out of it, caked in a few clumps; aluminium powder a fine silver grey that
    # glints; thermite the two stirred together, grey flecked with the oxide's orange; zinc dust a blue-grey; germanium
    # oxide a fine white in two heaps; roasted acid sludge a grey-brown calcine; red selenium the brick-red powder sulfur
    # dioxide drops out of its acid
    'ammonium_vanadate': ((0xF0, 0xEC, 0xD8), (0.002, -0.010), [(8, 4, 9, 13, 6.6, 6.6, 1.4)], 0.10, {'clumps': 2}),
    'vanadium_oxide': ((0xD2, 0x82, 0x2E), (0.012, -0.002), [(8, 3, 8, 13, 6.2, 6.2, 1.0)], 0.16, {'clumps': 3}),
    'aluminium_powder': ((0xC6, 0xCA, 0xCE), (-0.004, -0.010), [(8, 4, 9, 13, 6.8, 6.8, 1.4)], 0.12, {'glints': 9}),
    'vanadium_thermite': ((0xAE, 0xA4, 0x9A), (0.002, -0.006), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                          {'glints': 4, 'dots': [((0xD8, 0x86, 0x32), 9)]}),
    'zinc_dust': ((0x9C, 0xA4, 0xAE), (-0.004, -0.010), [(7.5, 4, 9, 13, 6.4, 6.6, 1.2)], 0.12, {'glints': 3}),
    'germanium_oxide': ((0xEE, 0xEE, 0xEA), (-0.002, -0.010),
                        [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.06, {}),
    'roasted_acid_sludge': ((0x96, 0x8A, 0x7E), (0.002, -0.006), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.18,
                            {'clumps': 4}),
    'red_selenium': ((0xB4, 0x36, 0x2A), (0.014, 0.000), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.12, {}),
    # the platinum metals (0.126.0): the black residue aqua regia leaves, a dark grey grit glinting with the osmium and
    # iridium grains in it; iridium oxide a blue-black powder; the platinum salt the bright yellow ammonium chloride brings
    # down, a little crystalline; osmium a blue-grey powder, as the metal is the bluest of the white metals, in two heaps;
    # ruthenium a plainer steel grey
    'black_residue': ((0x5C, 0x5A, 0x5E), (0.000, -0.008), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.20, {'glints': 6}),
    'iridium_oxide': ((0x5A, 0x62, 0x78), (-0.002, -0.012), [(8, 3, 8, 13, 6.2, 6.2, 1.0)], 0.14, {'clumps': 3}),
    'platinum_salt': ((0xEC, 0xD2, 0x4A), (0.012, -0.002), [(8, 3, 8, 13, 6.2, 6.4, 1.0)], 0.12, {'glints': 3}),
    'osmium_powder': ((0x80, 0x8C, 0xA2), (-0.004, -0.012),
                      [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.12, {'glints': 5}),
    'ruthenium_powder': ((0x88, 0x8A, 0x90), (-0.002, -0.008), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.14, {'glints': 4}),
    # the hard metals (0.127.0): sodium chromate the bright yellow chromite roasts to; chromium oxide the green of the
    # pigment named for it; the two thermites grey, flecked with their oxides' green and brown; manganese carbonate a
    # soft pink, its oxide brown-black; the cobalt residue a dark grey grit, cobalt carbonate rose-violet, its oxide
    # nearly black, cobalt itself a grey with a faint blue; nickel calcine green-black; molybdenum oxide pale cream,
    # its metal a light grey in two heaps; rhenium a darker grey; tungsten oxide lemon yellow, tungsten itself a
    # dark steel grey
    'sodium_chromate': ((0xF0, 0xC8, 0x2C), (0.012, -0.002), [(8, 3, 8, 13, 6.2, 6.2, 1.0)], 0.12, {'glints': 3}),
    'chromium_oxide': ((0x5E, 0x84, 0x48), (-0.004, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.14, {'clumps': 3}),
    'chromium_thermite': ((0xA8, 0xAA, 0xA4), (0.000, -0.006), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                          {'glints': 4, 'dots': [((0x5E, 0x84, 0x48), 9)]}),
    'manganese_carbonate': ((0xE8, 0xBC, 0xB8), (0.008, -0.008), [(7.5, 4, 9, 13, 6.4, 6.6, 1.3)], 0.10,
                            {'clumps': 2}),
    'manganese_oxide': ((0x68, 0x54, 0x48), (0.004, -0.004), [(8, 3, 8, 13, 6.2, 6.2, 1.0)], 0.16, {'clumps': 3}),
    'manganese_thermite': ((0xA6, 0xA2, 0x9C), (0.002, -0.006), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                           {'glints': 4, 'dots': [((0x6A, 0x54, 0x46), 9)]}),
    'cobalt_residue': ((0x66, 0x62, 0x68), (0.002, -0.008), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.20, {'glints': 5}),
    'cobalt_carbonate': ((0xCC, 0x7E, 0xA4), (0.010, -0.010), [(8, 3, 8, 13, 6.2, 6.4, 1.0)], 0.10, {'clumps': 2}),
    'cobalt_oxide': ((0x56, 0x58, 0x64), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.14, {'clumps': 3}),
    'cobalt_powder': ((0x96, 0x9A, 0xA6), (-0.004, -0.012), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.12, {'glints': 5}),
    'nickel_calcine': ((0x50, 0x56, 0x48), (-0.002, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.18, {'clumps': 4}),
    'molybdenum_oxide': ((0xEC, 0xE8, 0xCC), (0.004, -0.010), [(8, 4, 9, 13, 6.6, 6.6, 1.4)], 0.10, {'clumps': 2}),
    'molybdenum_powder': ((0x90, 0x94, 0x9C), (-0.004, -0.010),
                          [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.12, {'glints': 4}),
    'rhenium_powder': ((0x7E, 0x82, 0x8A), (-0.002, -0.010), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.14, {'glints': 4}),
    'tungsten_oxide': ((0xD8, 0xD0, 0x48), (0.010, -0.002), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.12, {}),
    'tungsten_powder': ((0x6E, 0x72, 0x7A), (-0.004, -0.010), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.14, {'glints': 5}),
    # the pegmatites (0.128.0): roasted spodumene a crumbly off-white, swollen open by the fire; lithium carbonate a fine
    # white in two heaps; lithium fluoride a plain white; the salt of the electrolyte a bright white, a little
    # crystalline; the cathode's blend grey flecked white with its carbonate, and what the fire makes of it, lithium
    # cobalt oxide, a dark blue-grey with a metallic glint
    'roasted_spodumene': ((0xE0, 0xDC, 0xCC), (0.002, -0.008), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14, {'clumps': 4}),
    'lithium_carbonate': ((0xF2, 0xF2, 0xEE), (-0.002, -0.010),
                          [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.06, {}),
    'lithium_fluoride': ((0xEC, 0xEE, 0xEE), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'lithium_hexafluorophosphate': ((0xF4, 0xF4, 0xF2), (-0.002, -0.012), [(8, 3, 8, 13, 6.2, 6.2, 1.0)], 0.06,
                                    {'glints': 3}),
    'lithium_cobalt_blend': ((0x78, 0x7A, 0x86), (-0.002, -0.008), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                             {'dots': [((0xEE, 0xEE, 0xEA), 9)]}),
    'lithium_cobalt_oxide': ((0x52, 0x56, 0x66), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.14, {'glints': 6}),
    # the rare earths (0.129.0): heavy sand a grey-brown sand peppered with its dark, honey and pale grains; the cracked
    # minerals the off-whites of their hydroxides; thorium's hydroxide a gelatinous white, cerium's the yellow ceric
    # hydroxide falls as, europium's sulfate a plain white; the oxides each their own: ceria a pale yellow, lanthanum's
    # white, praseodymium's the dark brown Pr6O11 is, neodymium's a pale lilac-blue, samarium's a pale yellow,
    # europium's a white with a pink cast, thulium's faintly green, ytterbium's, niobium's and hafnia white; the
    # fluorides the whites they precipitate as, holmium's a faint straw and erbium's the pink its salts are; a charge
    # the fluoride with calcium's grey granules stirred in; niobium's thermite white oxide in aluminium's grey; tantalum
    # powder a dark blue-grey that glints
    'heavy_sand': ((0x8E, 0x80, 0x6C), (0.004, -0.006), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.22,
                   {'dots': [((0x52, 0x4C, 0x48), 7), ((0xC0, 0x84, 0x52), 5), ((0xE6, 0xDC, 0xC8), 6)]}),
    'cracked_monazite': ((0xDC, 0xD0, 0xBC), (0.002, -0.008), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.12, {'clumps': 3}),
    'cracked_xenotime': ((0xD8, 0xD2, 0xC4), (0.000, -0.008), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.12, {'clumps': 3}),
    'thorium_hydroxide': ((0xEC, 0xEC, 0xE6), (-0.002, -0.010), [(8, 5, 9, 13, 7.0, 7.0, 2.0)], 0.08, {'clumps': 4}),
    'ceric_hydroxide': ((0xE6, 0xD4, 0x82), (0.010, -0.002), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.12, {'clumps': 3}),
    'europium_sulfate': ((0xF0, 0xF0, 0xEC), (-0.002, -0.010), [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.06, {}),
    'ceria': ((0xEC, 0xE2, 0xC0), (0.006, -0.006), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.10, {}),
    'lanthanum_oxide': ((0xF2, 0xF2, 0xEE), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'praseodymium_oxide': ((0x64, 0x52, 0x46), (0.004, -0.004), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.16, {'glints': 3}),
    'neodymium_oxide': ((0xCC, 0xC4, 0xDA), (0.004, -0.014), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.10, {'clumps': 2}),
    'samarium_oxide': ((0xEE, 0xE6, 0xC2), (0.006, -0.006), [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.08, {}),
    'europium_oxide': ((0xF2, 0xE8, 0xEC), (0.006, -0.010), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.08, {}),
    'thulium_oxide': ((0xE6, 0xEE, 0xE2), (-0.006, -0.006), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'ytterbium_oxide': ((0xF2, 0xF2, 0xEC), (-0.002, -0.010), [(7, 4, 8, 13, 6.0, 6.0, 1.0), (12.5, 10, 11, 13, 2.4, 2.4, 0.8)], 0.08, {}),
    'niobium_oxide': ((0xEE, 0xEE, 0xE6), (-0.002, -0.010), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.08, {'clumps': 2}),
    'hafnia': ((0xEC, 0xEC, 0xEA), (-0.002, -0.012), [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.08, {}),
    'gadolinium_fluoride': ((0xF0, 0xF0, 0xEE), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'terbium_fluoride': ((0xF0, 0xEE, 0xEA), (0.000, -0.010), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.08, {}),
    'dysprosium_fluoride': ((0xEE, 0xEE, 0xE2), (-0.002, -0.008), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.08, {}),
    'holmium_fluoride': ((0xF0, 0xE6, 0xCA), (0.006, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'erbium_fluoride': ((0xF2, 0xDE, 0xE4), (0.008, -0.008), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'lutetium_fluoride': ((0xEE, 0xF0, 0xF2), (-0.004, -0.012), [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.06, {}),
    'yttrium_fluoride': ((0xF0, 0xF0, 0xEC), (-0.002, -0.010), [(7, 4, 8, 13, 6.0, 6.0, 1.0), (12.5, 10, 11, 13, 2.4, 2.4, 0.8)], 0.08, {}),
    'scandium_fluoride': ((0xEE, 0xEE, 0xEA), (-0.002, -0.010), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.08, {'clumps': 2}),
    'thorium_fluoride': ((0xEC, 0xEC, 0xE8), (-0.002, -0.010), [(8, 5, 9, 13, 7.0, 7.0, 2.0)], 0.08, {}),
    'niobium_thermite': ((0xB4, 0xB6, 0xBA), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.14,
                         {'dots': [((0xF0, 0xF0, 0xEA), 9)]}),
    'tantalum_powder': ((0x6C, 0x70, 0x7C), (-0.004, -0.012), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.14, {'glints': 5}),
    # the rare earths' uses (0.130.0): the magnet alloys burst by hydrogen into a fine dark metal powder that glints,
    # neodymium's grey, its dysprosium grade's a shade warmer, samarium-cobalt's with a bronze cast; and YBCO's
    # makings: yttria a plain white, barium carbonate a fine white in two heaps, copper oxide the black it is (a dark
    # grey here), the three ground together a grey flecked with white and black, and YBCO itself a black ceramic
    'neodymium_magnet_powder': ((0x7C, 0x7E, 0x84), (-0.004, -0.010), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                                {'glints': 5}),
    'neodymium_dysprosium_magnet_powder': ((0x80, 0x7E, 0x7A), (0.000, -0.008), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                                           {'glints': 5}),
    'samarium_cobalt_magnet_powder': ((0x78, 0x72, 0x6A), (0.004, -0.006), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.14,
                                      {'glints': 5}),
    'yttria': ((0xF2, 0xF2, 0xEE), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {'clumps': 2}),
    'barium_carbonate': ((0xF0, 0xF0, 0xEC), (-0.002, -0.010),
                         [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)], 0.06, {}),
    'copper_oxide': ((0x54, 0x50, 0x4E), (0.002, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.16, {'glints': 3}),
    'ybco_blend': ((0x9C, 0x9A, 0x96), (0.000, -0.008), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                   {'dots': [((0xF0, 0xF0, 0xEC), 8), ((0x54, 0x50, 0x4E), 8)]}),
    'ybco': ((0x4C, 0x4E, 0x54), (-0.002, -0.008), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.14, {'glints': 4}),
    # uranium and what decays out of it (0.131.0): carnotite the canary-yellow earthy crust of the Colorado Plateau's
    # sandstone, in two soft heaps; the residue the acid leaves of uraninite, a grey-brown mud dried to a powder, flecked
    # darker; yellowcake the orange-yellow of sodium diuranate; uranium dioxide the brown-black hydrogen leaves (a
    # dark brown here, never black); green salt, uranium tetrafluoride, the green it is named for; protactinium's
    # fluoride the dark brown needles PaF4 grows as (a heap here); actinium's a plain white
    'carnotite': ((0xEC, 0xD2, 0x4A), (0.010, -0.002), [(5.5, 4, 9, 13, 4.5, 4.5, 1.0), (10.5, 5, 10, 13, 4.2, 4.2, 1.0)],
                  0.12, {'clumps': 3}),
    'uranium_leach_residue': ((0x8E, 0x84, 0x78), (0.004, -0.006), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                              {'dots': [((0x6A, 0x62, 0x5A), 8)]}),
    'yellowcake': ((0xEE, 0xBC, 0x36), (0.014, -0.002), [(8, 3, 8, 13, 6.0, 6.0, 1.0)], 0.10, {'clumps': 3}),
    'uranium_dioxide': ((0x64, 0x58, 0x4E), (0.004, -0.006), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.14, {'clumps': 2}),
    'green_salt': ((0x74, 0xAC, 0x5E), (-0.006, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.10, {'clumps': 2}),
    'protactinium_fluoride': ((0x8A, 0x64, 0x50), (0.006, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.10,
                              {'clumps': 2}),
    'actinium_fluoride': ((0xF0, 0xF0, 0xEC), (-0.002, -0.010), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.08, {}),
    # the graphite pile (0.132.0): the fluorides in their own colours, neptunium's tetrafluoride green, plutonium's
    # brown, americium's and promethium's pinks, curium's off-white, berkelium's yellow-green and californium's a pale
    # green; technetium's metal a silver-grey powder; boron carbide a dark grey grit, glinting; the waste roasted dry a
    # crumbly brown cake, and mixed with boron oxide and sand a pale batch flecked with it
    'neptunium_fluoride': ((0x6E, 0x94, 0x66), (-0.006, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.10, {'clumps': 2}),
    'plutonium_fluoride': ((0x9A, 0x6C, 0x5A), (0.006, -0.004), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.10,
                           {'clumps': 2}),
    'americium_fluoride': ((0xE4, 0xBC, 0xBC), (0.006, -0.006), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.08, {}),
    'curium_fluoride': ((0xEE, 0xEC, 0xDE), (-0.002, -0.010), [(8.5, 4, 9, 13, 6.2, 6.2, 1.1)], 0.08, {}),
    'promethium_fluoride': ((0xEC, 0xC6, 0xD2), (0.008, -0.008), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.08,
                            {'clumps': 2}),
    'berkelium_fluoride': ((0xCC, 0xD6, 0x8E), (-0.004, 0.000), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.10, {}),
    'californium_fluoride': ((0x9C, 0xD0, 0xA6), (-0.008, -0.004), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.10,
                             {'clumps': 2}),
    'technetium_powder': ((0x8E, 0x92, 0x98), (-0.004, -0.010), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14, {'glints': 5}),
    'boron_carbide': ((0x5E, 0x62, 0x6A), (-0.002, -0.010), [(8, 4, 9, 13, 6.4, 6.4, 1.2)], 0.16, {'glints': 6}),
    'calcined_waste': ((0x7C, 0x68, 0x52), (0.006, -0.004), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.14,
                       {'clumps': 3, 'dots': [((0x5E, 0x4E, 0x3E), 8)]}),
    'waste_glass_batch': ((0xD6, 0xCA, 0xB2), (0.004, -0.006), [(8, 4, 9, 13, 6.6, 6.6, 1.3)], 0.12,
                          {'dots': [((0x7C, 0x68, 0x52), 10), ((0xF4, 0xF4, 0xF0), 6)]}),
    # the pile's uses (0.133.0): plutonium-238's oxide a dark olive, as plutonium dioxide is, a few grains in it glowing
    # orange from their own heat
    'plutonium_238_oxide': ((0x6E, 0x6A, 0x48), (0.006, -0.004), [(7.5, 4, 9, 13, 6.4, 6.8, 1.3)], 0.14,
                            {'clumps': 2, 'dots': [((0xE8, 0x8A, 0x40), 5)]}),
}


# the calcium charges (0.129.0): each fluoride with calcium's grey granules stirred through it, for the Thermite Crucible;
# (0.132.0) and the pile's, with calcium's, barium's paler or lithium's silvery granules
_CALCIUM, _BARIUM, _LITHIUM = (0x9C, 0x9A, 0x94), (0xB4, 0xB0, 0xA4), (0xC8, 0xCA, 0xCE)
for _element, _metal in (('gadolinium', _CALCIUM), ('terbium', _CALCIUM), ('dysprosium', _CALCIUM),
                         ('holmium', _CALCIUM), ('erbium', _CALCIUM), ('lutetium', _CALCIUM), ('yttrium', _CALCIUM),
                         ('scandium', _CALCIUM), ('thorium', _CALCIUM), ('protactinium', _CALCIUM),
                         ('actinium', _CALCIUM), ('neptunium', _CALCIUM), ('plutonium', _CALCIUM),
                         ('americium', _BARIUM), ('curium', _BARIUM), ('promethium', _LITHIUM),
                         ('berkelium', _LITHIUM), ('californium', _LITHIUM)):
    _colour, _lean, _heaps, _grain, _ = POWDERS[_element + '_fluoride']
    POWDERS[_element + '_charge'] = (tuple(c - 10 for c in _colour), _lean, [(8, 4, 9, 13, 6.6, 6.6, 1.3)], _grain + 0.04,
                                     {'dots': [(_metal, 10)]})


def powder(name):
    colour, cool, heaps, grain, extra = POWDERS[name]
    rng = random.Random('powder:' + name)
    pic = Picture()
    opts = {'cool': cool}
    area = {}
    for cx, top, shoulder, bottom, left, right, crown in heaps:
        pix = cone(cx, top, shoulder, bottom, left, right, rng, crown=crown)
        pic.add(pix, colour, **opts)
        area.update(pix)
    speckle(pic, area, rng, grain)
    if extra.get('clumps'):
        inner = {p for p in area if all((p[0] + dx, p[1] + dy) in area for dx, dy in N4) and p[1] < 12}
        clumps(pic, rng, extra['clumps'], inner)
    if extra.get('glints'):
        glints(pic, area, rng, extra['glints'], (0xFF, 0xFF, 0xFF))
    if extra.get('flecks'):  # kelp ash: unburnt black flecks and white salt in the grey
        spots = rng.sample(sorted(p for p in area if pic.k.get(p, -9) <= 0), extra['flecks'])
        for i, p in enumerate(spots):
            pic.put(p, tone(colour, -2) if i % 2 else tone(colour, 3))
    for rgb, n in extra.get('dots', ()):  # grains of another powder stirred in: thermite's orange oxide
        inner = sorted(p for p in area if all((p[0] + dx, p[1] + dy) in area for dx, dy in N4))
        for p in rng.sample(inner, min(n, len(inner))):
            pic.put(p, tone(rgb, pic.k.get(p, 0)))
    return pic.render()


# crystals, drawn as they lie in a heap: T a face that takes the light (+1), M one half turned from it (0), R one in
# shade (-1), H a glint (+2); '.' empty. Each lies over those placed before it.
SPRITES = {
    # a chunky prism, its top face lit, its left side half lit and its right in shade
    'chunk': ('..TTT..',
              '.TTTTT.',
              'TTTTTTT',
              'MMTTTRR',
              'MMMMRRR',
              'MMMMRRR',
              '.MMMRR.'),
    'chunk_small': ('.TTT.',
                    'TTTTT',
                    'MMTRR',
                    'MMMRR',
                    '.MMR.'),
    'chunk_big': ('...TTT...',
                  '.TTTTTTT.',
                  'TTTTTTTTT',
                  'MMMTTTRRR',
                  'MMMMMRRRR',
                  'MMMMMRRRR',
                  'MMMMMRRRR',
                  '.MMMMRRR.'),
    # a rhomb as sodium nitrate grows, near enough a cube: its top lit, its front half lit, its right side in shade
    'rhomb': ('.TTTTT',
              'TTTTTR',
              'MMMMMR',
              'MMMMMR',
              'MMMMMR',
              'MMMMM.'),
    'rhomb_small': ('.TTTT',
                    'TTTTR',
                    'MMMMR',
                    'MMMMR',
                    'MMMM.'),
    # sulfur's double pyramid: its upper left face lit, its upper right and lower left half lit, its lower right in
    # shade
    'pyramid': ('...T...',
                '..TTM..',
                '.TTTMM.',
                'TTTTMMM',
                'MMMMRRR',
                '.MMMRR.',
                '..MMR..',
                '...M...'),
    'pyramid_big': ('....T....',
                    '...TTM...',
                    '..TTTMM..',
                    '.TTTTMMM.',
                    'TTTTTMMMM',
                    'MMMMMRRRR',
                    '.MMMMRRR.',
                    '..MMMRR..',
                    '...MMR...',
                    '....M....'),
    # a thin flat crystal lying tilted, as naphthylamine's leaves are: its face lit, its edge below in shade
    'leaf': ('..TTTT.',
             '.TTTTTT',
             'TTTTTTM',
             'MMMMMR.'),
    'leaf_long': ('...TTTTT',
                  '.TTTTTTT',
                  'TTTTTTTM',
                  'MMMMMMR.'),
    # the same plates with a metallic face, a glint where the light strikes it, as iodine's are
    'flake': ('..TTTT.',
              '.THTTTT',
              'TTTTTTM',
              'MMMMMR.'),
    'flake_long': ('...TTTTT',
                   '.THTTTTT',
                   'TTTTTTTM',
                   'MMMMMMR.'),
    # beads and grains: a glint on the lit side, the far side turning into shade
    'prill': ('.TT.',
              'THMM',
              'TMMR',
              '.RR.'),
    'pellet': ('.TTT.',
               'THTMM',
               'MMMMR',
               '.RRR.'),
    'pellet_tall': ('.TT.',
                    'THMM',
                    'TMMR',
                    'MMMR',
                    '.RR.'),
    'granule': ('.TT..',
                'THTM.',
                'TMMMR',
                'MMMRR',
                '.MRR.'),
    'granule_wide': ('..TT..',
                     '.THTM.',
                     'TTMMMR',
                     'MMMMRR',
                     '.MMRR.'),
    'granule_small': ('.TT.',
                      'THMR',
                      'MMRR',
                      '.MR.'),
}
TONE = {'H': 2, 'T': 1, 'M': 0, 'R': -1}
CRYSTAL_STEP = 0.1    # a crystal's faces are flat and sharp, so a little further apart than a heap's tones

CRYSTALS = {
    # name: colour, shadow lean, crystals back to front [(sprite, x, y)], a tint each crystal is moved up to 0.8 of
    # the way to (or 0)
    'sulfur': ((0xEE, 0xDA, 0x3C), (0.012, -0.002),
               [('pyramid', 1, 3), ('pyramid', 8, 1), ('pyramid', 10, 6), ('pyramid_big', 3, 6)], 0),
    'aniline_salt': ((0xE8, 0xE6, 0xDE), (-0.002, -0.012),
                     [('chunk', 2, 3), ('chunk_small', 9, 3), ('chunk_small', 11, 8), ('chunk', 1, 8),
                      ('chunk_big', 5, 7)], 0),
    'saltpetre': ((0xE6, 0xE6, 0xE2), (-0.002, -0.012),
                  [('rhomb_small', 3, 3), ('rhomb', 9, 2), ('rhomb_small', 11, 8), ('rhomb', 2, 8),
                   ('rhomb', 7, 8)], 0),
    'nitroaniline': ((0xF2, 0xB8, 0x2C), (0.014, -0.002),
                     [('chunk_small', 3, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8),
                      ('chunk_big', 5, 7)], 0),
    'leuco_malachite_green': ((0xD8, 0xE8, 0xDC), (-0.008, -0.006),
                              [('chunk', 7, 2), ('chunk_small', 2, 4), ('chunk', 9, 7), ('chunk_big', 1, 7)], 0),
    # the old metals (0.121.0): grey arsenic, brittle steel-grey crystals with a bright metallic face; arsenopyrite,
    # silver-white prisms, rhombic in section, as it grows in gold quartz; cinnabar, vermilion rhombs
    # (0.133.0) lead telluride, fused under vacuum: cubic grains with a metal's shine, the faintly warm white of
    # altaite, the mineral it is
    'lead_telluride': ((0x96, 0x96, 0x90), (-0.002, -0.010),
                       [('chunk_small', 3, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8),
                        ('chunk_big', 5, 7)], 0),
    'arsenic': ((0x8C, 0x90, 0x98), (-0.004, -0.010),
                [('chunk_small', 3, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8), ('chunk_big', 5, 7)],
                0),
    'arsenopyrite': ((0xB4, 0xB6, 0xB4), (0.000, -0.012),
                     [('rhomb_small', 2, 3), ('rhomb', 8, 2), ('rhomb', 2, 8), ('rhomb_small', 11, 8)], 0),
    'cinnabar': ((0xD2, 0x48, 0x22), (0.014, 0.000),
                 [('rhomb_small', 3, 3), ('rhomb', 9, 2), ('rhomb_small', 11, 8), ('rhomb', 2, 8), ('rhomb', 7, 8)],
                 (0xF0, 0x74, 0x40)),
    # the earths (0.122.0): sylvite, salmon-red cubes, some clear; barite, heavy white blades with a honey cast in some;
    # celestine, pale sky-blue blades; magnesium chloride, white flakes; barium chloride, white rhombs; beryl frit,
    # glassy green chunks quenched from the melt; beryllium fluoride, clear glassy lumps
    'sylvite': ((0xD8, 0x7C, 0x5E), (0.010, -0.004),
                [('chunk_small', 2, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8), ('chunk_big', 5, 7)],
                (0xF0, 0xD8, 0xCC)),
    'barite': ((0xEC, 0xE8, 0xDE), (0.002, -0.010),
               [('leaf', 2, 3), ('leaf_long', 7, 2), ('leaf', 9, 7), ('leaf_long', 1, 8), ('leaf', 5, 11)],
               (0xE8, 0xD2, 0xA8)),
    'celestine': ((0xB4, 0xCC, 0xE4), (-0.004, -0.012),
                  [('leaf_long', 2, 2), ('leaf', 9, 3), ('leaf_long', 4, 7), ('leaf', 1, 11), ('leaf', 8, 11)],
                  (0xDC, 0xE8, 0xF4)),
    'magnesium_chloride': ((0xEE, 0xEE, 0xE8), (-0.002, -0.010),
                           [('chunk_small', 2, 3), ('chunk_small', 7, 2), ('chunk_small', 11, 4), ('chunk_small', 1, 8),
                            ('chunk_small', 6, 7), ('chunk_small', 10, 9), ('chunk_small', 4, 11)], 0),
    'barium_chloride': ((0xF0, 0xF0, 0xEC), (-0.002, -0.012),
                        [('rhomb_small', 3, 3), ('rhomb', 8, 2), ('rhomb', 2, 8), ('rhomb_small', 10, 8)], 0),
    'beryl_frit': ((0x8C, 0xBC, 0x96), (-0.006, -0.004),
                   [('chunk', 2, 3), ('chunk_small', 9, 3), ('chunk_small', 11, 8), ('chunk', 1, 8),
                    ('chunk_big', 5, 7)], (0xC4, 0xE0, 0xC8)),
    'beryllium_fluoride': ((0xE2, 0xE8, 0xEA), (-0.004, -0.012),
                           [('chunk', 7, 2), ('chunk_small', 2, 4), ('chunk', 9, 7), ('chunk_big', 1, 7)], 0),
    # the salts and the air (0.123.0): iodine, flat grey-violet plates with a metallic shine, each a little more violet
    # or steelier than the next, as the crystals set from its vapour on a coil condenser
    'iodine': ((0x52, 0x50, 0x60), (0.010, -0.010),
               [('flake', 2, 3), ('leaf_long', 7, 2), ('flake', 9, 7), ('flake_long', 1, 8), ('leaf', 5, 11)],
               (0x66, 0x52, 0x84)),
    # white to pale yellow, each crystal its own
    'sodium_nitrite': ((0xEC, 0xEA, 0xE0), (0.002, -0.010),
                       [('chunk_small', 2, 3), ('chunk_small', 7, 2), ('chunk_small', 11, 4), ('chunk_small', 1, 8),
                        ('chunk_small', 5, 7), ('chunk_small', 10, 9), ('chunk_small', 5, 11)], (0xF2, 0xE2, 0x9C)),
    # the refinery leftovers (0.124.0): sal ammoniac, white feathery plates, as it sets out of the white smoke where
    # ammonia meets hydrogen chloride; germanium, lustrous grey-white lumps, as zone-refined bars break; grey selenium,
    # steel-grey plates with a metallic face; calaverite, brassy blades, some paler, as it grows in Kalgoorlie's gold
    # quartz; tellurium, brittle silver-white lumps
    'ammonium_chloride': ((0xEE, 0xEE, 0xEA), (-0.002, -0.012),
                          [('leaf', 2, 3), ('leaf_long', 7, 2), ('leaf', 9, 7), ('leaf_long', 1, 8), ('leaf', 5, 11)],
                          0),
    'germanium': ((0x9E, 0xA4, 0xAC), (-0.004, -0.010),
                  [('chunk_small', 3, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8), ('chunk_big', 5, 7)],
                  (0xBE, 0xC4, 0xCC)),
    'grey_selenium': ((0x7C, 0x80, 0x88), (-0.002, -0.010),
                      [('flake', 2, 3), ('flake_long', 7, 2), ('flake', 9, 7), ('flake_long', 1, 8), ('flake', 5, 11)],
                      (0x8E, 0x8C, 0x92)),
    'calaverite': ((0xCE, 0xC4, 0x92), (0.008, -0.006),
                   [('leaf_long', 2, 2), ('leaf', 9, 3), ('leaf_long', 4, 7), ('leaf', 1, 11), ('leaf', 8, 11)],
                   (0xE2, 0xDE, 0xCC)),
    'tellurium': ((0xBA, 0xBC, 0xC0), (-0.002, -0.010),
                  [('chunk', 2, 3), ('chunk_small', 9, 3), ('chunk_small', 11, 8), ('chunk', 1, 8), ('chunk_big', 5, 7)],
                  (0xD4, 0xD6, 0xDA)),
    # the platinum metals (0.126.0): the palladium salt pale buff-yellow chunks, as ammonia brings it down; the rhodium
    # salt small dark red crystals, some paler, as rhodium chloride sets out of its rose liquor
    'palladium_salt': ((0xE4, 0xD4, 0x8C), (0.008, -0.006),
                       [('chunk_small', 2, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8),
                        ('chunk_big', 5, 7)], (0xF2, 0xEA, 0xC2)),
    'rhodium_salt': ((0x98, 0x2E, 0x38), (0.014, -0.004),
                     [('chunk_small', 2, 3), ('chunk_small', 7, 2), ('chunk_small', 11, 4), ('chunk_small', 1, 8),
                      ('chunk_small', 6, 7), ('chunk_small', 10, 9), ('chunk_small', 4, 11)], (0xB8, 0x50, 0x5A)),
    # the hard metals (0.127.0): their ores, chromite black chunks with a brown cast and a metallic shine; pentlandite
    # bronze-yellow chunks; molybdenite soft lead-grey flakes, faintly blue, as greasy as graphite; wolframite black-
    # brown blades with a metallic shine. Ammonium perrhenate white rhombs; sodium tungstate white chunks; potassium
    # fluoride small white chunks
    'chromite': ((0x4C, 0x46, 0x46), (0.002, -0.006),
                 [('chunk', 2, 3), ('chunk_small', 9, 3), ('chunk_small', 11, 8), ('chunk', 1, 8), ('chunk_big', 5, 7)],
                 (0x6E, 0x64, 0x60)),
    'pentlandite': ((0xC0, 0xA2, 0x5E), (0.010, -0.004),
                    [('chunk_small', 3, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8),
                     ('chunk_big', 5, 7)], (0xA0, 0x7C, 0x4E)),
    'molybdenite': ((0x8C, 0x90, 0x9A), (-0.004, -0.010),
                    [('flake', 2, 3), ('flake_long', 7, 2), ('flake', 9, 7), ('flake_long', 1, 8), ('flake', 5, 11)],
                    (0xA4, 0xAA, 0xB6)),
    'wolframite': ((0x5A, 0x52, 0x4E), (0.002, -0.006),
                   [('leaf_long', 2, 2), ('leaf', 9, 3), ('leaf_long', 4, 7), ('leaf', 1, 11), ('leaf', 8, 11)],
                   (0x7A, 0x70, 0x68)),
    'ammonium_perrhenate': ((0xEE, 0xEE, 0xEA), (-0.002, -0.012),
                            [('rhomb_small', 3, 3), ('rhomb', 9, 2), ('rhomb_small', 11, 8), ('rhomb', 2, 8),
                             ('rhomb', 7, 8)], 0),
    'sodium_tungstate': ((0xEC, 0xEC, 0xE6), (-0.002, -0.012),
                         [('chunk', 2, 3), ('chunk_small', 9, 3), ('chunk_small', 11, 8), ('chunk', 1, 8),
                          ('chunk_big', 5, 7)], 0),
    'potassium_fluoride': ((0xEE, 0xEE, 0xEC), (-0.002, -0.010),
                           [('chunk_small', 2, 3), ('chunk_small', 7, 2), ('chunk_small', 11, 4), ('chunk_small', 1, 8),
                            ('chunk_small', 6, 7), ('chunk_small', 10, 9), ('chunk_small', 4, 11)], 0),
    # the pegmatites (0.128.0): their minerals, spodumene pale sage laths, lepidolite lilac mica flakes with a pearly
    # glint, pollucite glassy white chunks with a faint pink cast; the alums the clear double pyramids alums grow as,
    # potash alum's plain, the mixed alum's some faintly pink with rubidium, rubidium alum's a faint rose and caesium
    # alum's a faint blue (each the colour of its metal's flame, faint enough to read as white); the chlorides white
    # chunks and cubes
    'spodumene': ((0xB6, 0xC6, 0xAA), (-0.004, -0.008),
                  [('leaf_long', 2, 2), ('leaf', 9, 3), ('leaf_long', 4, 7), ('leaf', 1, 11), ('leaf', 8, 11)],
                  (0xD4, 0xDE, 0xC6)),
    'lepidolite': ((0xB0, 0x8C, 0xC0), (0.004, -0.010),
                   [('flake', 2, 3), ('flake_long', 7, 2), ('flake', 9, 7), ('flake_long', 1, 8), ('flake', 5, 11)],
                   (0xC8, 0xAC, 0xD4)),
    'pollucite': ((0xEA, 0xE2, 0xE4), (-0.002, -0.010),
                  [('chunk', 2, 3), ('chunk_small', 9, 3), ('chunk_small', 11, 8), ('chunk', 1, 8),
                   ('chunk_big', 5, 7)], (0xF2, 0xDA, 0xE0)),
    'lithium_chloride': ((0xF0, 0xF0, 0xEE), (-0.002, -0.010),
                         [('chunk_small', 2, 3), ('chunk_small', 7, 2), ('chunk_small', 11, 4), ('chunk_small', 1, 8),
                          ('chunk_small', 6, 7), ('chunk_small', 10, 9), ('chunk_small', 4, 11)], 0),
    'mixed_alum': ((0xEA, 0xE8, 0xE4), (0.002, -0.010),
                   [('pyramid', 1, 1), ('pyramid', 8, 0), ('pyramid', 4, 5), ('pyramid', 9, 7), ('pyramid', 1, 8)],
                   (0xEE, 0xDE, 0xE8)),
    'potash_alum': ((0xF0, 0xF0, 0xEC), (0.002, -0.010),
                    [('pyramid', 1, 2), ('pyramid', 8, 1), ('pyramid_big', 4, 6)], 0),
    'rubidium_alum': ((0xF0, 0xE2, 0xEA), (0.004, -0.010),
                      [('pyramid', 2, 1), ('pyramid', 9, 3), ('pyramid', 1, 8), ('pyramid', 7, 8)], 0),
    'caesium_alum': ((0xE2, 0xE6, 0xF2), (-0.004, -0.012),
                     [('pyramid', 8, 0), ('pyramid_big', 1, 3), ('pyramid', 8, 8)], 0),
    'rubidium_chloride': ((0xF0, 0xEC, 0xEE), (-0.002, -0.010),
                          [('chunk_small', 2, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8),
                           ('chunk_big', 5, 7)], 0),
    'caesium_chloride': ((0xEC, 0xEE, 0xF2), (-0.002, -0.012),
                         [('rhomb_small', 3, 3), ('rhomb', 9, 2), ('rhomb_small', 11, 8), ('rhomb', 2, 8),
                          ('rhomb', 7, 8)], 0),
    # the rare earths (0.129.0): the heavy sand's grains, zircon pale honey prisms with their pointed ends, monazite
    # honey-brown to red-brown grains, xenotime a duller yellow-brown, columbite stubby black prisms with the bluish
    # tarnish it takes (drawn a dark grey, not black, and blocky, so it is never taken for wolframite's brown blades,
    # which come up with the same stream tin); tantalum's salt the white needles it crystallises as
    'zircon': ((0xD6, 0xB4, 0x8A), (0.006, -0.006),
               [('pyramid', 1, 3), ('pyramid', 8, 1), ('pyramid', 10, 7), ('pyramid_big', 3, 6)], (0xEE, 0xDC, 0xBE)),
    'monazite': ((0xB4, 0x70, 0x40), (0.010, -0.002),
                 [('chunk_small', 3, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8), ('chunk_big', 5, 7)],
                 (0xD0, 0x92, 0x5C)),
    'xenotime': ((0xA6, 0x8A, 0x5E), (0.006, -0.004),
                 [('rhomb_small', 2, 3), ('rhomb', 8, 2), ('rhomb', 2, 8), ('rhomb_small', 11, 8)], 0),
    'columbite': ((0x4E, 0x52, 0x5A), (-0.004, -0.008),
                  [('rhomb_small', 2, 3), ('rhomb', 8, 2), ('rhomb', 2, 8), ('rhomb_small', 11, 8)],
                  (0x5C, 0x66, 0x80)),
    'potassium_tantalum_fluoride': ((0xF0, 0xF0, 0xEE), (-0.002, -0.010),
                                    [('leaf_long', 2, 2), ('leaf', 9, 3), ('leaf_long', 4, 7), ('leaf', 1, 11),
                                     ('leaf', 8, 11)], 0),
    # radium (0.131.0): the barium chloride crystallised out of the residue, white rhombs a little grey with what else
    # came down with it, a little cleaner each round; radium chloride itself white, faintly blue-green where it catches
    # the light, as it glows; sodium iodide, the counter's crystal's makings, white cubes
    'radium_barium_chloride': ((0xE0, 0xDE, 0xD8), (-0.002, -0.010),
                               [('rhomb_small', 3, 3), ('rhomb', 9, 2), ('rhomb_small', 11, 8), ('rhomb', 2, 8),
                                ('rhomb', 7, 8)], (0xC8, 0xC4, 0xBA)),
    'enriched_radium_barium_chloride': ((0xEA, 0xE8, 0xE4), (-0.002, -0.010),
                                        [('rhomb', 2, 3), ('rhomb_small', 9, 3), ('rhomb', 8, 8), ('rhomb_small', 2, 9)],
                                        0),
    'concentrated_radium_barium_chloride': ((0xF0, 0xF0, 0xEC), (-0.002, -0.012),
                                            [('rhomb_small', 4, 3), ('rhomb', 8, 4), ('rhomb', 3, 8)], 0),
    'radium_chloride': ((0xF2, 0xF4, 0xF0), (-0.006, -0.008), [('rhomb', 5, 3), ('rhomb_small', 4, 9)],
                        (0xD2, 0xF0, 0xE6)),
    'sodium_iodide': ((0xF0, 0xF0, 0xEC), (-0.002, -0.010),
                      [('chunk_small', 2, 3), ('chunk', 8, 2), ('chunk', 1, 7), ('chunk_small', 11, 8),
                       ('chunk_big', 5, 7)], 0),
    # (0.132.0) ammonium pertechnetate: colourless crystals, as technetium is sold
    'ammonium_pertechnetate': ((0xEE, 0xEC, 0xF0), (-0.004, -0.012),
                               [('rhomb', 3, 3), ('rhomb_small', 10, 3), ('rhomb', 8, 8), ('rhomb_small', 2, 9),
                                ('rhomb_small', 12, 9)], 0),
}


def sprite(name, x0, y0):
    return {(x0 + x, y0 + y): TONE[ch] for y, row in enumerate(SPRITES[name]) for x, ch in enumerate(row)
            if ch != '.'}


def crystals(name):
    colour, cool, pieces, tint = CRYSTALS[name]
    rng = random.Random('crystals:' + name)
    pic = Picture(seam=0.6)
    for spr, x, y in pieces:
        c = colour if not tint else C.from_oklab(tuple(
            u + (v - u) * rng.uniform(0, 0.8) for u, v in zip(C.oklab(colour), C.oklab(tint))))
        pic.add(sprite(spr, x, y), c, cool=cool, step=CRYSTAL_STEP)
    return pic.render()


def needle(x0, y0, length, way):
    """A long thin crystal lying in a heap, two pixels thick, from (x0, y0) down and to the right (way 1) or the left
    (way -1) at 45 degrees as vanilla's sticks run, or shallower, one row down for every two along (way 2 to the
    right, -2 to the left): the side that faces up to the light lit, the other in shade, its top end catching it."""
    out = {}
    for t in range(length):
        if abs(way) == 1:
            x, y = x0 + t * way, y0 + t
            lit, dim = ((x + 1, y), (x, y)) if way == 1 else ((x, y), (x + 1, y))
        else:
            x, y = x0 + t * (way // 2), y0 + t // 2
            lit, dim = (x, y), (x, y + 1)
        out[lit], out[dim] = 1, -1
    first = min(out, key=lambda p: (p[1], p[0] * (1 if way > 0 else -1)))
    out[first] = 2
    return out


NEEDLES = {
    # name: colour, shadow lean, needles back to front [(x, y, length, way)]: a little pile of them as they fell,
    # most lying one way
    'acetanilide': ((0xF2, 0xF0, 0xE8), (-0.002, -0.012),
                    [(3, 3, 10, 1), (6, 2, 9, 1), (2, 9, 12, 2), (12, 4, 6, -1), (1, 6, 9, 1)]),
    'naphthol': ((0xF4, 0xEE, 0xDE), (0.000, -0.012),
                 [(13, 3, 9, -1), (10, 2, 9, -1), (14, 9, 13, -2), (13, 6, 8, -1), (3, 4, 6, 1)]),
    'nitroacetanilide': ((0xF6, 0xEC, 0xBC), (0.006, -0.006),
                         [(1, 4, 14, 2), (2, 8, 13, 2), (5, 2, 8, 1), (3, 11, 12, 2), (11, 3, 6, -1)]),
    'nitronaphthalene': ((0xF4, 0xDE, 0x7A), (0.010, -0.004),
                         [(4, 2, 9, 1), (13, 4, 13, -2), (2, 5, 10, 1), (7, 3, 9, 1), (14, 9, 10, -2)]),
    'naphthylamine': ((0xF0, 0xD4, 0xCE), (0.010, -0.006),
                      [(12, 2, 9, -1), (2, 4, 13, 2), (14, 4, 9, -1), (9, 5, 7, -1), (3, 10, 11, 2)]),
    # strontium chloride (0.122.0): long white needles, as it crystallises out of water
    'strontium_chloride': ((0xF2, 0xF0, 0xEC), (-0.002, -0.012),
                           [(3, 2, 10, 1), (7, 2, 9, 1), (1, 8, 12, 2), (13, 3, 7, -1), (2, 5, 9, 1)]),
    # stibnite (0.121.0): long lead-grey blades, as its crystals grow, a sheaf of them fallen mostly one way
    'stibnite': ((0x8C, 0x90, 0x9A), (-0.004, -0.010),
                 [(6, 1, 10, 1), (2, 3, 12, 1), (9, 2, 7, 1), (1, 7, 9, 1), (3, 10, 12, 2)]),
}


def needles(name):
    colour, cool, pieces = NEEDLES[name]
    pic = Picture(seam=0.6)
    for x, y, length, way in pieces:
        pic.add(needle(x, y, length, way), colour, edges=False, cool=cool, step=CRYSTAL_STEP)
    return pic.render()


BEADS = {
    # name: colour, shadow lean, beads back to front [(sprite, x, y)], fleck
    # urea prills: tiny smooth beads, a faint off-white
    'urea': ((0xF2, 0xF0, 0xE8), (-0.002, -0.012),
             [('prill', 5, 2), ('prill', 9, 2), ('prill', 3, 5), ('prill', 7, 5), ('prill', 11, 5), ('prill', 1, 8),
              ('prill', 5, 8), ('prill', 9, 8), ('prill', 13, 9), ('prill', 3, 11), ('prill', 7, 11),
              ('prill', 11, 11)], None),
    # polyethylene pellets: milky, waxy lentils, bigger than urea's prills
    'polyethylene_pellets': ((0xDC, 0xE4, 0xE0), (-0.006, -0.006),
                             [('pellet', 3, 3), ('pellet_tall', 9, 2), ('pellet', 1, 7), ('pellet', 10, 7),
                              ('pellet_tall', 6, 6), ('pellet', 3, 11), ('pellet', 9, 11)], None),
    # sodamide: greyish lumps, as it was sold
    'sodamide': ((0xB8, 0xBA, 0xBE), (-0.004, -0.010),
                 [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                  ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], None),
    # native bismuth (0.121.0): pinkish silver grains as they come out of the tin lode, some tarnished blue and gold
    'native_bismuth': ((0xC8, 0xBA, 0xBE), (0.006, -0.010),
                       [('granule', 4, 2), ('granule_wide', 9, 3), ('granule_small', 1, 7), ('granule', 6, 7),
                        ('granule_wide', 10, 9), ('granule', 3, 11)], (0x86, 0x98, 0xD8)),
    # the earths (0.122.0): calcium chloride, white pellets as it's sold to dry the air; barium sulfide, the grey lumps
    # firing barite with the fire's carbon leaves (black ash, as the trade calls it), flecked white; strontium sulfide
    # the same, a little browner; beryllium pebbles, grey and metallic, as the magnesium reduction leaves them
    'calcium_chloride': ((0xEE, 0xEE, 0xE8), (-0.002, -0.010),
                         [('pellet', 3, 3), ('pellet_tall', 9, 2), ('pellet', 1, 7), ('pellet', 10, 7),
                          ('pellet_tall', 6, 6), ('pellet', 3, 11), ('pellet', 9, 11)], None),
    'barium_sulfide': ((0x7A, 0x7A, 0x76), (-0.004, -0.008),
                       [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                        ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], (0xD8, 0xD6, 0xCE)),
    'strontium_sulfide': ((0x8E, 0x86, 0x7A), (0.002, -0.006),
                          [('granule_small', 4, 2), ('granule', 8, 2), ('granule', 1, 6), ('granule_wide', 9, 7),
                           ('granule', 5, 7), ('granule_small', 2, 11), ('granule_wide', 6, 11)], (0xDE, 0xD8, 0xCA)),
    'beryllium_pebbles': ((0xA0, 0xA6, 0xAC), (-0.004, -0.010),
                          [('granule', 4, 2), ('granule_wide', 9, 3), ('granule_small', 1, 7), ('granule', 6, 7),
                           ('granule_wide', 10, 9), ('granule', 3, 11)], None),
    # the refinery leftovers (0.124.0): vanadium slag, glassy grey-brown granules flecked rust where its iron shows;
    # roasted, a tan clinker flecked with the yellow of the vanadate in it; the sponges metal cemented out of a liquor,
    # spongy grains: cadmium a blue-grey, indium a bright silver, thallium a duller grey; telluride frit, the dark cake
    # fused out of calaverite, flecked with the gold it still holds
    'vanadium_slag': ((0x6A, 0x5E, 0x56), (0.004, -0.006),
                      [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                       ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], (0xB8, 0x6E, 0x3A)),
    'roasted_vanadium_slag': ((0x9E, 0x7E, 0x58), (0.006, -0.006),
                              [('granule_small', 4, 2), ('granule', 8, 2), ('granule', 1, 6), ('granule_wide', 9, 7),
                               ('granule', 5, 7), ('granule_small', 2, 11), ('granule_wide', 6, 11)], (0xE2, 0xBC, 0x4E)),
    'cadmium_sponge': ((0x9A, 0xA0, 0xA8), (-0.004, -0.010),
                       [('granule', 4, 2), ('granule_wide', 9, 3), ('granule_small', 1, 7), ('granule', 6, 7),
                        ('granule_wide', 10, 9), ('granule', 3, 11)], None),
    'indium_sponge': ((0xBC, 0xC0, 0xC8), (-0.004, -0.010),
                      [('granule_small', 4, 2), ('granule', 8, 2), ('granule', 1, 6), ('granule_wide', 9, 7),
                       ('granule', 5, 7), ('granule_small', 2, 11), ('granule_wide', 6, 11)], None),
    'thallium_sponge': ((0x92, 0x96, 0x9E), (-0.002, -0.008),
                        [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                         ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], None),
    'telluride_frit': ((0x72, 0x68, 0x74), (0.004, -0.008),
                       [('granule', 4, 2), ('granule_wide', 9, 3), ('granule_small', 1, 7), ('granule', 6, 7),
                        ('granule_wide', 10, 9), ('granule', 3, 11)], (0xD6, 0xB4, 0x52)),
    # the platinum metals (0.126.0): the fused residue, olive-brown frit flecked with the orange of the ruthenate in it;
    # the sponges the fire or hydrogen leaves, each laid out its own way: platinum a warm grey, palladium paler,
    # rhodium a cool bright grey, iridium a darker grey with the faintest yellow in it
    'fused_residue': ((0x72, 0x6C, 0x54), (0.004, -0.004),
                      [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                       ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], (0xD6, 0x8E, 0x3E)),
    'platinum_sponge': ((0xA8, 0xA6, 0xA4), (0.000, -0.008),
                        [('granule', 4, 2), ('granule_wide', 9, 3), ('granule_small', 1, 7), ('granule', 6, 7),
                         ('granule_wide', 10, 9), ('granule', 3, 11)], None),
    'palladium_sponge': ((0xBE, 0xBE, 0xBA), (-0.002, -0.008),
                         [('granule_small', 4, 2), ('granule', 8, 2), ('granule', 1, 6), ('granule_wide', 9, 7),
                          ('granule', 5, 7), ('granule_small', 2, 11), ('granule_wide', 6, 11)], None),
    'rhodium_sponge': ((0xB0, 0xB6, 0xBE), (-0.004, -0.010),
                       [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                        ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], None),
    'iridium_sponge': ((0x9E, 0xA0, 0x9C), (0.002, -0.006),
                       [('granule_wide', 3, 2), ('granule', 10, 3), ('granule', 2, 7), ('granule_small', 8, 7),
                        ('granule_wide', 9, 10), ('granule', 4, 11)], None),
    # (0.127.0) crude nickel, grey granules as hydrogen leaves the calcine, flecked rust where its iron shows
    'crude_nickel': ((0x8E, 0x8A, 0x84), (-0.002, -0.008),
                     [('granule', 3, 2), ('granule_small', 9, 2), ('granule_wide', 9, 6), ('granule', 1, 7),
                      ('granule_wide', 5, 8), ('granule_small', 11, 11), ('granule', 3, 11)], (0xA8, 0x6A, 0x3E)),
    # the iron catalyst: fused magnetite, dark steel-grey granules, some flecked with the alumina in it
    'iron_catalyst': ((0x54, 0x56, 0x5E), (-0.004, -0.010),
                      [('granule_small', 4, 2), ('granule', 8, 2), ('granule', 1, 6), ('granule_wide', 9, 7),
                       ('granule', 5, 7), ('granule_small', 2, 11), ('granule_wide', 6, 11)], (0xEE, 0xEC, 0xE6)),
    # (0.131.0) uraninite, pitchblende: heavy pitch-dark lumps with a greasy shine (a dark grey here, never black),
    # flecked with the orange-yellow gummite it weathers to
    'uraninite': ((0x5E, 0x5E, 0x66), (-0.002, -0.008),
                  [('granule', 3, 2), ('granule_wide', 9, 3), ('granule_small', 1, 7), ('granule', 6, 7),
                   ('granule_wide', 10, 9), ('granule', 3, 11)], (0xD8, 0x9E, 0x42)),
}


def beads(name):
    colour, cool, pieces, fleck = BEADS[name]
    rng = random.Random('beads:' + name)
    pic = Picture(seam=0.7)
    for spr, x, y in pieces:
        pix = sprite(spr, x, y)
        pic.add(pix, colour, edges=False, cool=cool)
        if fleck and rng.random() < 0.6:
            spots = sorted(p for p, k in pix.items() if k == 0 and pic.piece.get(p) == len(pic.opts) - 1)
            if spots:
                pic.put(rng.choice(spots), fleck)
    return pic.render()


MUD = {
    # name: colour, shadow lean, how it shines; red mud: an iron-red ball of sludge; foul red mud: the same gone black
    # with sulfide, a dull sheen on it
    'red_mud': ((0xA4, 0x46, 0x2A), (0.010, -0.004)),
    'foul_red_mud': ((0x48, 0x40, 0x3E), (0.000, -0.006)),
    # the refinery leftovers (0.124.0): zinc leach residue, the ochre-brown iron sludge sulfuric acid leaves of zinc
    # calcine; acid sludge, a brick-red sludge, red with selenium, out of the bottom of a sulfuric acid vat
    'zinc_leach_residue': ((0x9E, 0x7A, 0x42), (0.008, -0.004)),
    'acid_sludge': ((0x86, 0x48, 0x38), (0.010, -0.004)),
}


def mud(name):
    colour, cool = MUD[name]
    rng = random.Random('mud:' + name)
    pic = Picture()
    lumps = [rng.uniform(0.86, 1.06) for _ in range(12)]
    pix = ball(8, 8.5, 5.6, 5.0, lumps, high=2, lit=0.62, mid=0.22)
    pic.add(pix, colour, edges=False, cool=cool)
    # sludge: lumpy, a little wet glint where it bulges towards the light
    speckle(pic, pix, rng, 0.18)
    lit = sorted(p for p, k in pix.items() if k == 1)
    for p in rng.sample(lit, 2):
        pic.put(p, tone(colour, 3, cool=cool))
    return pic.render()


# ------------------------------------------------------------------------------------------------ the dyes

# the crystal dyes' heap of shards (drawn in gen_colours from 0.29.0, its tones and outline fixed there): h a glint,
# l lit, m the dye's colour, d in shade; o and . are left empty, o's that the shards close round becoming crevices
SHARDS = [
    '................',
    '................',
    '.......o........',
    '......olo.......',
    '......ohmo......',
    '.....ohlmmo..o..',
    '..o..olmmdo.olo.',
    '.olo.olmmdooohmo',
    'ohlmooolmddolmmo',
    'ohmmdolhmmdolmdo',
    'olmmdolmmmddlmdo',
    '.ommdoommdddmddo',
    '.oodddmmmdddddoo',
    '..oddddddddddoo.',
    '...oooooooooo...',
    '................',
]
SHARD_TONE = {'h': 2, 'l': 1, 'm': 0, 'd': -1}
DARK_BODY = 0.47   # a dark dye's shards no darker than this OKLab lightness, as vanilla draws its dark dyes lighter


def crystal_dye(rgb):
    """A crystal dye in colour rgb: the shards shaded in its tones, outlined as the chemicals are."""
    L, a, b = C.oklab(rgb)
    pic = Picture()
    pic.add({(x, y): SHARD_TONE[ch] for y, row in enumerate(SHARDS) for x, ch in enumerate(row) if ch in SHARD_TONE},
            C.from_oklab((max(L, DARK_BODY), a, b)), edges=False)
    return pic.render()


def rim_ratio(img):
    """The mean luma of a picture's outline (its pixels beside an empty one) over that of the rest of it."""
    px = img.load()
    w, h = img.size
    body = {(x, y) for y in range(h) for x in range(w) if px[x, y][3]}
    rim = {p for p in body if any((p[0] + dx, p[1] + dy) not in body for dx, dy in N4)}
    inner = body - rim
    mean = lambda ps: sum(luma(px[p]) for p in ps) / max(1, len(ps))
    return mean(rim) / max(1.0, mean(inner))


def restyled_dye(template, src_rgb, rgb):
    """Vanilla's dye `template` (in colour src_rgb) moved to colour rgb in OKLab keeping its contrast. Its mean goes as
    far above the new colour as vanilla's is above its own, in proportion, and each pixel's lightness is that mean
    times its share of the template's mean raised to a power, the power found so the outline is as dark beside the
    body, in luma, as on vanilla's template (a pale colour has little chroma, so the same lightness ratio would show
    less contrast than on vanilla's purple). The lights, where they would pass white, are fitted into what room is
    left above the mean."""
    w, h = template.size
    pts = [(x, y) for y in range(h) for x in range(w) if template.getpixel((x, y))[3]]
    labs = {p: C.oklab(template.getpixel(p)) for p in pts}
    sm = tuple(sum(v[i] for v in labs.values()) / len(labs) for i in range(3))
    sd, td = C.oklab(src_rgb), C.oklab(rgb)
    mean_l = min(0.93, td[0] * sm[0] / sd[0])
    ta, tb = td[1] + (sm[1] - sd[1]) * 0.5, td[2] + (sm[2] - sd[2]) * 0.5
    k = min(math.hypot(ta, tb) / (math.hypot(sm[1], sm[2]) or 1e-6), 1.5)
    top = max(v[0] for v in labs.values()) / sm[0]
    room = min(0.985, mean_l * top)

    def draw(gamma):
        out = template.copy()
        for p, (L, a, b) in labs.items():
            r = L / sm[0]
            L2 = mean_l * r ** gamma if r <= 1 else mean_l + (room - mean_l) * (r - 1) / ((top - 1) or 1)
            out.putpixel(p, C.from_oklab((L2, ta + (a - sm[1]) * k, tb + (b - sm[2]) * k))
                         + (template.getpixel(p)[3],))
        return out

    want = rim_ratio(template)
    lo, hi = 0.6, 3.0
    for _ in range(24):
        mid = (lo + hi) / 2
        if rim_ratio(draw(mid)) > want:
            lo = mid
        else:
            hi = mid
    return draw((lo + hi) / 2)


_DRAWN = {}


def texture(name):
    """The item texture of the chemical `name`, drawn here."""
    if not _DRAWN:
        _DRAWN.update(items())
    return _DRAWN[name]


def items():
    """{name: image} for every chemical drawn here."""
    out = {}
    for name in POWDERS:
        out[name] = powder(name)
    for name in CRYSTALS:
        out[name] = crystals(name)
    for name in NEEDLES:
        out[name] = needles(name)
    for name in BEADS:
        out[name] = beads(name)
    for name in MUD:
        out[name] = mud(name)
    return out
