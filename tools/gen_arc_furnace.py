"""
The Arc Furnace as a multiblock (0.49.0, Taran's ask of 2026-11-29: "Can you make the arc furnace a cool,
industrial-looking multiblock?"), formed since 0.70.0 from the blocks it is built of (ArcFurnaceLayout.BLUEPRINT), so it
has no recipe or loot. gen_assets.py calls run() last, passing itself; this file owns the furnace's textures, models,
blockstates and Ponder schematic, and adds to the lang and tag files written before it.

The furnace is three blocks across and four tall, drawn here facing north with its spout to the north, in pixels from
its lowest north-west corner, to the same numbers as ArcFurnaceLayout.java:
- a deck of steel plates, with two rails on it;
- the vessel: an eight-sided shell on a cradle whose rockers sit on the rails, steel bands round a lower shell lined
  with refractory, water-cooled copper panels above it and a copper roof with a refractory strip, the delta, that the
  electrodes go down through; a slag door in its front and a spout over it, which it pours from as it tips;
- a gantry of Create's girders on four corner posts, a beam along each side and a crossbeam behind the vessel, with
  three copper arms reaching forward from two bus bars in the crossbeam to the clamps the electrodes hang in;
- the transformer, sitting where the crossbeam meets the east beam, with the furnace's two terminals on top.

The deck, gantry, arms and bus bars are block models, drawn by the middle block of the bottom layer and of the third
(each model reaches a block either side of the block that draws it, so those two between them draw the whole square),
and the transformer by the core; the vessel and spout tip and the electrodes rise, so ArcFurnaceRenderer draws them.

Textures are painted as Create paints its own (as gen_rocket_looks.py's are): a few shades of each metal, picked by
hand. Steel is Create's industrial iron, the vessel's bands and the transformer a darker blue-grey steel, the copper
the mod's own copper at each weathering stage (only the copper weathers), the delta and spout pale refractory and the
electrodes graphite, a mid grey. The girders are Create's own textures.
"""
import math

from PIL import Image

import gen_rocket_looks as R

G = None  # gen_assets, set by run()

# Create's industrial iron and the vessel's darker steel, darkest first (gen_rocket_looks's)
IRON = R.IRON
STEEL = R.STEEL
# high-alumina refractory, pale and warm, darkest first
REFRACTORY = [(138, 122, 104), (156, 139, 119), (172, 156, 134), (186, 171, 149), (200, 187, 166), (214, 203, 184)]
# graphite: a mid grey, never near black
GRAPHITE = [(72, 72, 76), (82, 82, 86), (92, 92, 96), (102, 102, 106), (114, 114, 118), (128, 128, 132)]
# the transformer's lamp, off and lit
AMBER = [(92, 58, 30), (118, 76, 36), (142, 94, 44)]
AMBER_LIT = [(255, 170, 64), (255, 206, 120), (255, 238, 196)]
GLOW = R.GLOW

STAGES = ('unaffected', 'exposed', 'weathered', 'oxidized')

# the parts that draw the furnace (ArcFurnaceLayout: x + 3z + 9y) and the corner of each one's block, in pixels
LOWER_PART, UPPER_PART = 4, 22
FRAMES = {'lower': (16, 0, 16), 'upper': (16, 32, 16), 'core': (32, 48, 32), 'vessel': (16, 16, 16),
          'spout': (16, 16, 0)}

# the electrodes: middles across, middle front to back, width, tip and top when new (ArcFurnaceLayout)
ELECTRODE_X = (14, 24, 34)
ELECTRODE_Z = 24
ELECTRODE_SIZE = 6
ELECTRODE_TIP, ELECTRODE_TOP = 18, 72
# the vessel's heights: bands, lower shell, copper panels, roof and delta
BOTTOM_BAND, LOWER_SHELL, MID_BAND, PANELS, TOP_BAND, ROOF = (12, 15), (15, 22), (22, 24), (24, 35), (35, 38), (38, 40)
DELTA = ((9, 40, 19), (39, 43, 29))
# texture rows down from this height: the vessel's sides share one row layout in both its textures
SIDE_TOP = 40
# the slag door's frame and its opening
DOOR = ((20, 15, 4), (28, 22, 5))
OPENING = (21, 27, 16, 21)


def run(gen):
    global G
    G = gen
    R.G = gen
    textures()
    models()
    blockstates()
    ponder()
    tags()
    lang()


def tex(name):
    return f'esoterra_core:block/arc_furnace/{name}'


def save(img, name):
    G.save_png(img, G.asset('textures', 'block', 'arc_furnace', name + '.png'))


def sfx(stage):
    return '' if stage == 'unaffected' else '_' + stage


# ------------------------------------------------------------------------------------------------ painting

def copper(stage, t):
    """The mod's copper at a weathering stage, t from its dark (0) to its light (1)."""
    return G.ramp(G.PALETTES[G.copper_look(stage)], t)


def copper_shade(stage, i):
    """Shade i of eight of the copper at a stage, as Create's copper ramp has eight."""
    return copper(stage, max(0, min(7, i)) / 7)


def painted(w, h, colour_at):
    img = R.sheet(w, h)
    for y in range(h):
        for x in range(w):
            c = colour_at(x, y)
            if c is not None:
                R.put(img, x, y, c)
    return img


def shade(pal, i):
    return pal[max(0, min(len(pal) - 1, i))]


def deck_top():
    """The deck: nine steel plates, each lit along its top and left edges, a groove along its bottom and right, and a
    bolt in each corner."""
    def at(x, y):
        px, py = x % 16, y % 16
        if px == 15 or py == 15:
            return shade(IRON, 3)
        if px == 0 or py == 0:
            return shade(IRON, 7)
        if (px, py) in ((3, 3), (12, 3), (3, 12), (12, 12)):
            return shade(IRON, 8)
        if (px, py) in ((4, 4), (13, 4), (4, 13), (13, 13)):
            return shade(IRON, 3)
        return shade(IRON, 6 if px == 1 or py == 1 else 5 if px + py < 22 else 4)
    return painted(48, 48, at)


def deck_side():
    """The deck's edge, three pixels deep: lit along its top, a bolt every eight pixels."""
    def at(x, y):
        if y == 0:
            return shade(IRON, 7)
        if y == 1 and x % 8 == 4:
            return shade(IRON, 8)
        if y == 2 and x % 8 == 5:
            return shade(IRON, 3)
        return shade(IRON, 4 if y == 2 else 5)
    return painted(48, 16, at)


def steel(pal=IRON, base=5):
    """Plain steel plate, a soft streak or two as rolled plate has: tiles every way."""
    def at(x, y):
        return shade(pal, base + (1 if x in (3, 4, 11) else 0))
    return painted(16, 16, at)


def sheen(x):
    """How much lighter a column of a flat is (the flat's design centred across columns 8 to 23 of its texture), lit
    from the left as the light comes: its left edge catching the light, its left half lighter, its right half falling
    away into shadow at its right edge, as Create shades its fluid tank's faces (0.70.0, Taran: "Can you draw some
    better shading on the arc furnace textures?")."""
    if x <= 8:
        return 1
    if x >= 23:
        return -2
    return 1 if x <= 13 else 0 if x <= 18 else -1


def vessel_steel():
    """
    The vessel's steel, in the rows its sides share (SIDE_TOP): its three bands, each lit along its top and shadowed
    along its foot with a rivet every five pixels, and its lower shell between them, plain plate a shade lighter under
    the band over it. Each flat is lit from its left and falls into shadow at its right (sheen), so the shell reads
    round.
    """
    bands = [TOP_BAND, MID_BAND, BOTTOM_BAND]

    def at(x, y):
        h = SIDE_TOP - y - 0.5
        dark = sheen(x)
        for lo, hi in bands:
            if lo <= h < hi:
                row = int(hi - 0.5 - h)
                tall = hi - lo
                if row == 0:
                    return shade(STEEL, 6 + dark)
                if row == tall - 1:
                    return shade(STEEL, 2 + dark)
                if (x - 1) % 5 == 0:
                    return shade(STEEL, 7)
                if (x - 2) % 5 == 0 and tall > 2:
                    return shade(STEEL, 2)
                return shade(STEEL, 4 + dark)
        under_band = LOWER_SHELL[1] - h < 2
        return shade(STEEL, 3 + dark + (1 if under_band else 0))
    return painted(32, 32, at)


def vessel_panel(stage):
    """
    The vessel's water-cooled copper, in the rows its sides share: the panels are rows of tube, four pixels each: each
    tube's top catching the light, round through its middle and in shadow along the joint under it, the light strongest
    at each flat's left and falling away to its right (sheen), so the tubes and the shell both read round. The roof's
    edge over them is copper too.
    """
    def at(x, y):
        h = SIDE_TOP - y - 0.5
        dark = sheen(x)
        if ROOF[0] <= h < ROOF[1]:
            return copper_shade(stage, (6 if h > ROOF[0] + 1 else 3) + dark)
        row = int(PANELS[1] - 0.5 - h) % 4
        return copper_shade(stage, (6, 5, 4, 2)[row] + dark)
    return painted(32, 32, at)


def octagon_ring_shades(depth, lit, rings):
    """
    Copper tubes laid in rings round an octagon, four pixels a ring, from its edge in: each tube round, so on the side
    of the roof towards the light (lit, the nearest edge's) its outer half catches it and its inner half is in shadow,
    and on the far side the other way about; the joint between tubes in shadow.
    """
    row = int(depth) % 4
    towards = 1 if lit > 0.3 else -1 if lit < -0.3 else 0
    return (5 + 2 * towards if towards > 0 else 5 + towards, 5, 4 - towards, 2)[row]


def vessel_roof(stage):
    """The roof, 36 across: rings of water-cooled copper tube round the middle, where the delta sits."""
    img = R.sheet(64)
    R.octagon_mask(img, 36, lambda x, y, depth, lit: copper_shade(stage, octagon_ring_shades(depth, lit, 4)))
    return img


def band_top():
    """The tops and feet of the bands, 40 across: a steel ring, lit at its outer edge; inside it is hidden."""
    img = R.sheet(64)
    R.octagon_mask(img, 40, lambda x, y, depth, lit: shade(STEEL, (6 if lit > 0 else 4) if depth < 1 else 3))
    return img


def refractory(w=16, h=16):
    """Pale refractory, cast whole: a little lighter at the top of every face and a shade down towards its foot, with a
    few pits and flecks in it as cast refractory has."""
    def at(x, y):
        v = 4 if y == 0 else 3 if y < 12 else 2
        k = (x * 7 + y * 13) % 29
        return shade(REFRACTORY, v - 1 if k == 0 else v + 1 if k == 11 else v)
    return painted(w, h, at)


def delta_top():
    """
    The delta, the refractory strip on the roof that the electrodes go down through, 30 by 10 on a 32 by 16 texture
    (from texel 1 across and 3 down): three ports, each a dark hole six across in a steel collar a pixel wide. With an
    electrode in, it covers the hole and only the collar shows.
    """
    ports = [(x - DELTA[0][0] + 1, ELECTRODE_Z - DELTA[0][2] + 3) for x in ELECTRODE_X]

    def at(x, y):
        for px, py in ports:
            dx, dy = x + 0.5 - px, y + 0.5 - py
            if abs(dx) < 3 and abs(dy) < 3:
                # the hole, darkest under its collar's top and left, where it goes down out of the light
                return R.mix((0, 0, 0), shade(REFRACTORY, 1), 0.5 if dy < -2 or dx < -2 else 0.6)
            if abs(dx) < 4 and abs(dy) < 4:
                return shade(IRON, 8 if dy < -3 or dx < -3 else 4 if dy > 3 or dx > 3 else 6)
        edge = y in (3,) or x in (1,)
        return shade(REFRACTORY, 4 if edge else 3)
    return painted(32, 16, at)


def door():
    """The slag door in the lower shell, its frame eight by seven from the texture's top: a steel frame round an
    arched opening into the dark refractory inside, lit along its top and left."""
    x0, x1, y0, y1 = OPENING

    def at(x, y):
        # the face's columns 4 to 12 run west to east as seen from the north: 12 - x pixels from its west side
        px = DOOR[1][0] - (x - 4) - 0.5
        py = DOOR[1][1] - y - 0.5
        inside = x0 <= px < x1 and y0 <= py < y1 and not (py >= y1 - 1 and (px < x0 + 1 or px >= x1 - 1))
        if inside:
            return R.mix((0, 0, 0), shade(REFRACTORY, 1), 0.5 if py > y0 + 1 else 0.6)
        if y == 0 or x == 4:
            return shade(IRON, 7)
        if y == 6 or x == 11:
            return shade(IRON, 3)
        return shade(IRON, 5)
    return painted(16, 16, at)


def door_glow():
    """The arc seen through the slag door: white at its heart, orange at its edges; clear outside the opening."""
    x0, x1, y0, y1 = OPENING

    def at(x, y):
        px = DOOR[1][0] - (x - 4) - 0.5
        py = DOOR[1][1] - y - 0.5
        if not (x0 <= px < x1 and y0 <= py < y1) or (py >= y1 - 1 and (px < x0 + 1 or px >= x1 - 1)):
            return None
        d = max(abs(px - (x0 + x1) / 2) / ((x1 - x0) / 2), abs(py - y0) / (y1 - y0))
        return GLOW[max(2, min(5, round(5 - d * 3)))]
    return painted(16, 16, at)


def port_glow():
    """The glow round an electrode where it goes into the delta: a ring a pixel wide round the six across it fills."""
    def at(x, y):
        dx, dy = x + 0.5 - 8, y + 0.5 - 8
        if abs(dx) < 3 and abs(dy) < 3 or abs(dx) >= 4 or abs(dy) >= 4:
            return None
        return GLOW[4 if (dx + dy) < 0 else 3]
    return painted(16, 16, at)


def melt():
    """Molten metal running from the spout: near white, streaked down its length with orange."""
    return painted(16, 16, lambda x, y: GLOW[5 if x % 4 in (1, 2) else 4 if x % 4 == 0 else 3])


# a graphite electrode across its face (ArcFurnaceRenderer maps its six pixels to columns 5 to 10): lit left of its
# middle, round into shadow at its right
ELECTRODE_ROUND = {5: 3, 6: 5, 7: 4, 8: 3, 9: 2, 10: 1}


def electrode():
    """
    A graphite electrode's side: shaded round across it, a faint grain along it, and at the top of every sixteen
    pixels the joint where one length screws into the next, a darker line with a lit one under it.
    """
    def at(x, y):
        v = ELECTRODE_ROUND.get(x, 2)
        if y == 0:
            return shade(GRAPHITE, v - 2)
        if y == 1:
            return shade(GRAPHITE, v + 1)
        return shade(GRAPHITE, v + (1 if x == 6 and y % 5 == 2 else 0))
    return painted(16, 16, at)


def electrode_top():
    """An electrode's top: its threaded socket, a ring round a darker middle, where the next length screws in; its
    rim lit round its north-west and in shadow round its south-east."""
    def at(x, y):
        dx, dy = x + 0.5 - 8, y + 0.5 - 8
        r = max(abs(dx), abs(dy))
        if r < 1:
            return shade(GRAPHITE, 0)
        if r < 2:
            return shade(GRAPHITE, 1)
        if r > 2.5:
            return shade(GRAPHITE, 4 if dx + dy < 0 else 2)
        return shade(GRAPHITE, 3)
    return painted(16, 16, at)


def clamp_side(stage):
    """A clamp's side, eight across in the middle of the texture (columns and rows 4 to 11): water-cooled copper, as a
    real furnace's electrode holders are, lit along its top and left and in shadow along its foot and right, with the
    seam between its two halves, a dark line with a lit one under it."""
    def at(x, y):
        v = 6 if y == 4 else 3 if y == 7 else 5 if y == 8 else 2 if y == 11 else 4
        return copper_shade(stage, v + (1 if x == 4 and y not in (7, 11) else -1 if x == 11 else 0))
    return painted(16, 16, at)


def clamp_top(stage):
    """A clamp's top, eight across: a copper ring round the six across hole the electrode goes down through, lit round
    its north and west and in shadow round its south and east, the hole in its own shadow along its north and west."""
    def at(x, y):
        dx, dy = x + 0.5 - 8, y + 0.5 - 8
        if abs(dx) < 3 and abs(dy) < 3:
            return copper_shade(stage, 0 if dx < -2 or dy < -2 else 1)
        return copper_shade(stage, 6 if dx < -3 or dy < -3 else 3 if dx > 3 or dy > 3 else 4)
    return painted(16, 16, at)


def copper_plain(stage):
    """Plain copper, for the arms, bus bars and strap: brushed along its length, lit along the top and left of every
    tile and a shade down along its foot and right, so a bar of any size catches the light along one edge."""
    def at(x, y):
        if y == 0 or x == 0:
            return copper_shade(stage, 6)
        if y == 15 or x == 15:
            return copper_shade(stage, 3)
        return copper_shade(stage, 4 + (1 if y in (3, 4, 9) else 0))
    return painted(16, 16, at)


def insulator():
    """Bakelite, brown and glossy: lit along its top, a glint on its left, a shade down at its foot."""
    pal = G.BAKELITE_SHADES
    return painted(16, 16, lambda x, y: pal[6] if y == 0 or x == 5 and y == 1 else pal[4] if y in (1, 15) and x > 6
                   else pal[5])


def transformer():
    """
    The transformer's tank: dark blue-grey steel. Its sides show rows 2 to 7 (the tank's six pixels, y 56 to 62), so
    there it is lit along its top edge, a shade lighter under it and shadowed along its foot, its fins the same; above
    and below, plain.
    """
    def at(x, y):
        v = {2: 7, 3: 6, 4: 5, 5: 5, 6: 4, 7: 3}.get(y, 4)
        return shade(STEEL, v + (1 if x in (3, 10) and 3 <= y <= 6 else 0))
    return painted(16, 16, at)


def transformer_top():
    """The transformer's lid (columns 2 to 14, rows 1 to 14 of its texture): plain steel, lit round its north and west
    edges and in shadow round its south and east, a bolt in each corner."""
    def at(x, y):
        if (x, y) in ((4, 3), (12, 3), (4, 12), (12, 12)):
            return shade(STEEL, 7)
        if (x, y) in ((5, 4), (13, 4), (5, 13), (13, 13)):
            return shade(STEEL, 3)
        if x == 2 or y == 1:
            return shade(STEEL, 7)
        if x == 14 or y == 14:
            return shade(STEEL, 3)
        return shade(STEEL, 5)
    return painted(16, 16, at)


def lamp(lit):
    pal = AMBER_LIT if lit else AMBER
    return painted(16, 16, lambda x, y: pal[2] if (x + y) % 5 == 0 else pal[1])


def textures():
    save(deck_top(), 'deck')
    save(deck_side(), 'deck_side')
    save(steel(), 'steel')
    save(vessel_steel(), 'vessel_steel')
    save(band_top(), 'band_top')
    for stage in STAGES:
        save(vessel_panel(stage), 'vessel_panel' + sfx(stage))
        save(vessel_roof(stage), 'vessel_roof' + sfx(stage))
        save(copper_plain(stage), 'copper' + sfx(stage))
        save(clamp_side(stage), 'clamp' + sfx(stage))
        save(clamp_top(stage), 'clamp_top' + sfx(stage))
    save(refractory(), 'refractory')
    save(delta_top(), 'delta')
    save(door(), 'door')
    save(door_glow(), 'door_glow')
    save(port_glow(), 'port_glow')
    save(melt(), 'melt')
    save(electrode(), 'electrode')
    save(electrode_top(), 'electrode_top')
    save(insulator(), 'insulator')
    save(transformer(), 'transformer')
    save(transformer_top(), 'transformer_top')
    save(lamp(False), 'lamp')
    save(lamp(True), 'lamp_lit')


# ------------------------------------------------------------------------------------------------ geometry

face = R.face
element = R.element

SIDES = {'n': 'north', 's': 'south', 'w': 'west', 'e': 'east', 'u': 'up', 'd': 'down'}


def tiled(frm, to, texture, faces='nsewud', size=16, light=False):
    """
    A box between two corners, in pixels, split wherever it crosses a tile of `size` pixels, each face mapped a texel
    to the pixel from its tile's corner, as Minecraft maps a face by where it is: so a texture that tiles runs on
    unbroken across boxes and blocks. `texture` is one texture for every face or a map from a face's letter to one.
    Only the box's own outside faces are drawn, those in `faces`.
    """
    cuts = []
    for axis in range(3):
        a, b = frm[axis], to[axis]
        pts = [a] + [k * size for k in range(math.floor(a / size) + 1, math.ceil(b / size)) if a < k * size < b] + [b]
        cuts.append(list(zip(pts, pts[1:])))
    out = []
    unit = 16 / size
    for x0, x1 in cuts[0]:
        for y0, y1 in cuts[1]:
            for z0, z1 in cuts[2]:
                tx, ty, tz = (math.floor(x0 / size + 1e-6) * size, math.floor(y0 / size + 1e-6) * size,
                              math.floor(z0 / size + 1e-6) * size)
                lx0, lx1, ly0, ly1, lz0, lz1 = x0 - tx, x1 - tx, y0 - ty, y1 - ty, z0 - tz, z1 - tz
                s = size
                uvs = {'n': (s - lx1, s - ly1, s - lx0, s - ly0), 's': (lx0, s - ly1, lx1, s - ly0),
                       'w': (lz0, s - ly1, lz1, s - ly0), 'e': (s - lz1, s - ly1, s - lz0, s - ly0),
                       'u': (lx0, lz0, lx1, lz1), 'd': (lx0, s - lz1, lx1, s - lz0)}
                outer = {'n': z0 == frm[2], 's': z1 == to[2], 'w': x0 == frm[0], 'e': x1 == to[0], 'd': y0 == frm[1],
                         'u': y1 == to[1]}
                fs = {}
                for k in faces:
                    if not outer[k]:
                        continue
                    t = texture.get(k) if isinstance(texture, dict) else texture
                    if t is None:
                        continue
                    fs[SIDES[k]] = face(t, [v * unit for v in uvs[k]])
                if fs:
                    out.append(element((x0, y0, z0), (x1, y1, z1), fs, light=light))
    return out


def shifted(elements, dx, dy, dz):
    """The elements moved, rotation origins and all."""
    out = []
    for e in elements:
        e = dict(e)
        e['from'] = [round(e['from'][0] + dx, 4), round(e['from'][1] + dy, 4), round(e['from'][2] + dz, 4)]
        e['to'] = [round(e['to'][0] + dx, 4), round(e['to'][1] + dy, 4), round(e['to'][2] + dz, 4)]
        if 'rotation' in e:
            o = e['rotation']['origin']
            e['rotation'] = dict(e['rotation'], origin=[round(o[0] + dx, 4), round(o[1] + dy, 4), round(o[2] + dz, 4)])
        out.append(e)
    return out


def framed(elements, frame):
    """Local elements into the frame of the block that draws them, checked to lie where a model can reach."""
    out = shifted(elements, *(-v for v in FRAMES[frame]))
    for e in out:
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, (frame, e)
    return out


def girder_post(x0, z0, y0, y1):
    """A corner post of Create's girder pole, eight across, from y0 to y1."""
    out = []
    for a, b in pieces(y0, y1):
        top = math.floor(a / 16 + 1e-6) * 16 + 16
        uv = [4, top - b, 12, top - a]
        out.append(element((x0, a, z0), (x0 + 8, b, z0 + 8),
                           {side: face('#pole_side', uv) for side in ('north', 'south', 'east', 'west')}))
    return out


def pieces(a, b, size=16):
    pts = [a] + [k * size for k in range(math.floor(a / size) + 1, math.ceil(b / size)) if a < k * size < b] + [b]
    return list(zip(pts, pts[1:]))


def rot(f, r):
    f = dict(f)
    f['rotation'] = r
    return f


def girder_z(x0, y0, z0, z1):
    """A beam of Create's girder running north to south, its flanges from x0 eight across, from y0 up twelve, as
    Create's own beam is drawn, a length to every sixteen pixels."""
    out = []
    for a, b in [(z, min(z + 16, z1)) for z in range(z0, z1, 16)]:
        first, last = a == z0, b == z1
        web = {'east': face('#girder', [0, 5, 8, 9]), 'west': face('#girder', [0, 5, 8, 9])}
        low = {'east': rot(face('#girder', [0, 4, 8, 5]), 180), 'west': rot(face('#girder', [0, 4, 8, 5]), 180),
               'up': rot(face('#girder', [8, 0, 16, 4]), 90), 'down': rot(face('#girder', [0, 0, 8, 4]), 90)}
        high = {'east': face('#girder', [0, 4, 8, 5]), 'west': face('#girder', [0, 4, 8, 5]),
                'up': rot(face('#girder', [0, 0, 8, 4]), 270), 'down': rot(face('#girder', [8, 0, 16, 4]), 270)}
        for side, on in (('north', first), ('south', last)):
            if on:
                web[side] = rot(face('#girder', [8, 1, 12, 3]), 270)
                low[side] = face('#girder', [12, 2, 16, 3])
                high[side] = face('#girder', [12, 1, 16, 2])
        out.append(element((x0 + 2, y0 + 2, a), (x0 + 6, y0 + 10, b), web))
        out.append(element((x0, y0, a), (x0 + 8, y0 + 2, b), low))
        out.append(element((x0, y0 + 10, a), (x0 + 8, y0 + 12, b), high))
    return out


def girder_x(z0, y0, x0, x1):
    """A beam of Create's girder running east to west, its flanges from z0 eight across, from y0 up twelve."""
    out = []
    for a, b in [(x, min(x + 16, x1)) for x in range(x0, x1, 16)]:
        web = {'north': face('#girder', [0, 5, 8, 9]), 'south': face('#girder', [0, 5, 8, 9])}
        low = {'north': rot(face('#girder', [0, 4, 8, 5]), 180), 'south': rot(face('#girder', [0, 4, 8, 5]), 180),
               'up': rot(face('#girder', [8, 0, 16, 4]), 180), 'down': face('#girder', [0, 0, 8, 4])}
        high = {'north': face('#girder', [0, 4, 8, 5]), 'south': face('#girder', [0, 4, 8, 5]),
                'up': face('#girder', [0, 0, 8, 4]), 'down': rot(face('#girder', [8, 0, 16, 4]), 180)}
        out.append(element((a, y0 + 2, z0 + 2), (b, y0 + 10, z0 + 6), web))
        out.append(element((a, y0, z0), (b, y0 + 2, z0 + 8), low))
        out.append(element((a, y0 + 10, z0), (b, y0 + 12, z0 + 8), high))
    return out


def lower_elements():
    """The bottom layer's static parts: the deck, its rails and the corner posts up to the second layer's top."""
    out = [element((0, 0, 0), (48, 3, 48), {
        'up': face('#deck', [0, 0, 16, 16]), 'down': face('#deck', [0, 0, 16, 16]),
        'north': face('#deck_side', [0, 0, 16, 3]), 'south': face('#deck_side', [0, 0, 16, 3]),
        'east': face('#deck_side', [0, 0, 16, 3]), 'west': face('#deck_side', [0, 0, 16, 3])})]
    for x in (10, 32):
        out += tiled((x, 3, 4), (x + 6, 6, 44), '#steel', 'nsewu')
    for x in (0, 40):
        for z in (0, 40):
            out += girder_post(x, z, 3, 32)
    return out


def upper_elements():
    """
    The top two layers' static parts: the posts' tops, a girder along each side and the crossbeam behind the vessel;
    in the crossbeam, between its flanges, two copper bus bars, a copper strap up its front at the east end into the
    transformer; three copper arms from the bars out to the copper clamps the electrodes hang in.
    """
    out = []
    for x in (0, 40):
        for z in (0, 40):
            out += girder_post(x, z, 32, 44)
        out += girder_z(x, 44, 0, 48)
    out += girder_x(32, 44, 8, 40)
    # the bus bars, in the channel in front of the crossbeam's web
    for y in (47.5, 50.5):
        out += tiled((8, y, 32.5), (40, y + 2, 34), '#copper', 'nud')
    # the strap from the bars up over the crossbeam's front into the transformer
    out += tiled((37, 47, 31.5), (39, 58, 32.5), '#copper', 'nsewu')
    out += tiled((37, 56, 32.5), (39, 58, 34), '#copper', 'sewu')
    for x in ELECTRODE_X:
        out += tiled((x - 2, 49, 28), (x + 2, 53, 32.5), '#copper', 'ewud')
        side, end = face('#clamp', [4, 4, 12, 12]), face('#clamp_top', [4, 4, 12, 12])
        out.append(element((x - 4, 46, 20), (x + 4, 54, 28), {'north': side, 'south': side, 'east': side,
                                                             'west': side, 'up': end, 'down': end}))
    return out


def core_elements(lit):
    """
    The transformer, sitting where the crossbeam meets the east beam: a dark steel tank with cooling fins down its east
    and south sides, a brass plate and a lamp on its front that lights while the arc burns, and on its lid the two
    terminals, Bakelite bushings with brass studs, where Power Grid's wires go (ArcFurnaceBlock.TERMINALS).
    """
    out = tiled((34, 56, 33), (47, 62, 46), {'n': '#body', 's': '#body', 'e': '#body', 'w': '#body', 'u': '#lid'},
                'nsewu')
    for z in (34.5, 36.5, 38.5, 40.5, 42.5, 44.5):
        out += tiled((47, 56.5, z), (48, 61.5, z + 0.75), '#body', 'nsewu')
    for x in (35.5, 37.5, 39.5, 41.5, 43.5, 45.5):
        out += tiled((x, 56.5, 46), (x + 0.75, 61.5, 47), '#body', 'nsewu')
    out.append(element((36, 58, 32.5), (41, 60, 33), {'north': face('#plate', [3, 7, 8, 9]),
                                                     'up': face('#plate', [3, 7, 8, 7.5]),
                                                     'east': face('#plate', [3, 7, 3.5, 9]),
                                                     'west': face('#plate', [3, 7, 3.5, 9])}))
    out.append(element((43, 58.5, 32.25), (45, 60.5, 33), {s: face('#lamp', [6, 6, 8, 8]) for s in
                                                           ('north', 'up', 'east', 'west', 'down')}, light=lit))
    for z in (35, 40):
        out.append(element((38.5, 62, z + 0.5), (41.5, 63.5, z + 3.5), {s: face('#insulator', [5, 0, 8, 1.5 if s not in
                                                                                         ('up',) else 3])
                                                                       for s in ('north', 'south', 'east', 'west', 'up')}))
        out.append(element((39.5, 63.5, z + 1.5), (40.5, 64, z + 2.5), {s: face('#stud', [7, 7, 8, 7.5 if s != 'up'
                                                                                       else 8])
                                                                       for s in ('north', 'south', 'east', 'west', 'up')}))
    return out


def vessel_elements():
    """
    The vessel, in the furnace's own frame (centred on x = z = 24): its rockers on the rails and the cradle on them; the
    eight-sided shell, steel bands round a lower shell and copper panels; the roof; the delta; and the slag door in its
    front. It tips about the rockers' line on the rails (ArcFurnaceLayout.PIVOT), so ArcFurnaceRenderer draws it.
    """
    out = []
    for x in (10, 32):
        for z0, z1, y0 in ((18, 30, 6), (12, 18, 7), (30, 36, 7), (6, 12, 8), (36, 42, 8)):
            out += tiled((x, y0, z0), (x + 6, 10, z1), '#steel', 'nsewd')
    out += tiled((6, 10, 6), (42, 12, 42), '#steel', 'nsewud')

    def side(texture):
        def flat(i, s, y0, y1):
            return face(texture, R.facet_uv(s, y0 - 16, y1 - 16, SIDE_TOP - 16))
        return flat
    shell = []
    for (y0, y1), w, texture in ((BOTTOM_BAND, 40, '#steel_side'), (LOWER_SHELL, 38, '#steel_side'),
                                 (MID_BAND, 40, '#steel_side'), (PANELS, 38, '#panel'),
                                 (TOP_BAND, 40, '#steel_side'), (ROOF, 36, '#panel')):
        flat = side(texture)
        ring = R.cap_face('#band_top', 40) if w == 40 else None
        top = R.cap_face('#roof', 36) if (y0, y1) == ROOF else ring
        shell += R.octagon(w, y0 - 16, y1 - 16, lambda i, s, y0=y0, y1=y1, flat=flat: flat(i, s, y0, y1), top, ring)
    out += shifted(shell, 16, 16, 16)
    (dx0, dy0, dz0), (dx1, dy1, dz1) = DELTA
    out.append(element((dx0, dy0, dz0), (dx1, dy1, dz1), {
        'up': face('#delta', [0.5, 3, 15.5, 13]),
        'north': face('#refractory', [1, 13, 15, 16]), 'south': face('#refractory', [1, 13, 15, 16]),
        'east': face('#refractory', [3, 13, 13, 16]), 'west': face('#refractory', [3, 13, 13, 16])}))
    (fx0, fy0, fz0), (fx1, fy1, fz1) = DOOR
    out.append(element((fx0, fy0, fz0), (fx1, fy1, fz1), {
        'north': face('#door', [4, 0, 12, 7]), 'up': face('#steel', [4, 0, 12, 1]),
        'east': face('#steel', [4, 0, 5, 7]), 'west': face('#steel', [4, 0, 5, 7]), 'down': face('#steel', [4, 0, 12, 1])}))
    return out


def spout_elements():
    """The spout over the slag door: a steel trough lined with refractory, from inside the shell out past the front,
    on a steel brace; what the vessel pours runs off its lip (ArcFurnaceLayout.LIP)."""
    out = tiled((20, 26, -6), (28, 28, 6), {'n': '#steel', 'e': '#steel', 'w': '#steel', 'd': '#steel',
                                            'u': '#refractory'}, 'newud')
    for x0, x1 in ((20, 21.5), (26.5, 28)):
        out += tiled((x0, 28, -6), (x1, 31, 6), '#steel', 'newu')
    out += tiled((22, 23, -3), (26, 26, 5), '#steel', 'newd')
    return out


def glow_elements():
    """The arc's glow while it burns: in the slag door's opening, and round each electrode where it enters the delta."""
    x0, x1, y0, y1 = OPENING
    out = [element((x0, y0, DOOR[0][2] - 0.1), (x1, y1, DOOR[0][2] - 0.1),
                   {'north': face('#door_glow', [5, 1, 11, 6])}, light=True)]
    for x in ELECTRODE_X:
        out.append(element((x - 4, DELTA[1][1] + 0.1, ELECTRODE_Z - 4), (x + 4, DELTA[1][1] + 0.1, ELECTRODE_Z + 4),
                           {'up': face('#port_glow', [4, 4, 12, 12])}, light=True))
    return out


def electrode_elements():
    """The three electrodes, new and at rest, for the item; in the world ArcFurnaceRenderer draws them."""
    h = ELECTRODE_SIZE / 2
    out = []
    for x in ELECTRODE_X:
        out += tiled((x - h, ELECTRODE_TIP, ELECTRODE_Z - h), (x + h, ELECTRODE_TOP, ELECTRODE_Z + h),
                     {'n': '#electrode', 's': '#electrode', 'e': '#electrode', 'w': '#electrode',
                      'u': '#electrode_top'}, 'nsewu')
    return out


def by_layers(elements, lo, hi):
    out = [e for e in elements if e['from'][1] >= lo and e['to'][1] <= hi]
    return out


# ------------------------------------------------------------------------------------------------ models

BASE = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}


def textures_for(stage):
    t = {
        'particle': tex('steel'), 'deck': tex('deck'), 'deck_side': tex('deck_side'), 'steel': tex('steel'),
        'pole_side': 'create:block/girder_pole_side', 'girder': 'create:block/girder',
        'copper': tex('copper' + sfx(stage)), 'clamp': tex('clamp' + sfx(stage)),
        'clamp_top': tex('clamp_top' + sfx(stage)),
        'steel_side': tex('vessel_steel'), 'panel': tex('vessel_panel' + sfx(stage)), 'band_top': tex('band_top'),
        'roof': tex('vessel_roof' + sfx(stage)), 'delta': tex('delta'), 'refractory': tex('refractory'),
        'door': tex('door'), 'body': tex('transformer'), 'lid': tex('transformer_top'),
        'plate': 'create:block/brass_block', 'insulator': tex('insulator'), 'stud': 'create:block/brass_block',
        'electrode': tex('electrode'), 'electrode_top': tex('electrode_top'),
    }
    return t


def model(name, elements, textures):
    G.write_json(G.asset('models', 'block', 'arc_furnace', name + '.json'),
                 {**BASE, 'textures': textures, 'elements': elements})


def models():
    lower = lower_elements()
    upper = upper_elements()
    assert all(e['to'][1] <= 32 for e in lower) and all(e['from'][1] >= 32 for e in upper)
    model('lower', framed(lower, 'lower'), textures_for('unaffected'))
    for stage in STAGES:
        model('upper' + sfx(stage), framed(upper, 'upper'), textures_for(stage))
        model('vessel' + sfx(stage), framed(vessel_elements(), 'vessel'), textures_for(stage))
    model('spout', framed(spout_elements(), 'spout'), textures_for('unaffected'))
    model('glow', framed(glow_elements(), 'vessel'), {'particle': tex('melt'), 'door_glow': tex('door_glow'),
                                                       'port_glow': tex('port_glow')})
    for lit in (False, True):
        t = {**textures_for('unaffected'), 'lamp': tex('lamp_lit' if lit else 'lamp')}
        model('transformer_lit' if lit else 'transformer', framed(core_elements(lit), 'core'), t)
    # every other block draws nothing, but crumbles as steel
    G.write_json(G.asset('models', 'block', 'arc_furnace', 'part.json'), {'textures': {'particle': tex('steel')}})
    # the electrodes' and the stream's textures, which ArcFurnaceRenderer draws with, stitched through a model
    G.write_json(G.asset('models', 'block', 'arc_furnace', 'electrode.json'), {
        **BASE, 'textures': {'particle': tex('electrode'), 'side': tex('electrode'), 'end': tex('electrode_top'),
                             'melt': tex('melt')},
        'elements': [element((5, 0, 5), (11, 16, 11), {'north': face('#side', [5, 0, 11, 16]),
                                                       'up': face('#end', [5, 5, 11, 11]),
                                                       'down': face('#melt', [5, 5, 11, 11])})]})

    # the item: the whole furnace at half size, its middle column on the middle of the block, down a little so its
    # electrodes' tops fit in the model
    whole = lower + upper + core_elements(False) + vessel_elements() + spout_elements() + electrode_elements()
    small = shifted(R.scaled(whole, 0.5, (24, 0, 24)), -16, -4, -16)
    for e in small:
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, e
    t = {**textures_for('unaffected'), 'lamp': tex('lamp')}
    G.write_json(G.asset('models', 'item', 'arc_furnace.json'), {
        **BASE, 'textures': t, 'elements': R.untinted(small), 'display': R.display(0.5, 14, 0.17, 225)})


FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def blockstates():
    def apply(name, facing):
        a = {'model': f'esoterra_core:block/arc_furnace/{name}'}
        if FACING_Y[facing]:
            a['y'] = FACING_Y[facing]
        return a
    core = []
    for facing in FACING_Y:
        for lit in ('false', 'true'):
            core.append({'when': {'facing': facing, 'lit': lit},
                         'apply': apply('transformer_lit' if lit == 'true' else 'transformer', facing)})
    G.write_json(G.asset('blockstates', 'arc_furnace.json'), {'multipart': core})
    parts = []
    for facing in FACING_Y:
        parts.append({'when': {'part': str(LOWER_PART), 'facing': facing}, 'apply': apply('lower', facing)})
        for stage in STAGES:
            parts.append({'when': {'part': str(UPPER_PART), 'facing': facing, 'patina': G.patina_keys(stage)},
                          'apply': apply('upper' + sfx(stage), facing)})
    others = '|'.join(str(p) for p in range(36) if p not in (LOWER_PART, UPPER_PART))
    parts.append({'when': {'part': others}, 'apply': {'model': 'esoterra_core:block/arc_furnace/part'}})
    G.write_json(G.asset('blockstates', 'arc_furnace_part.json'), {'multipart': parts})


# ------------------------------------------------------------------------------------------------ data

def tags():
    import gen_decor as D
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:arc_furnace_part'])
    # both its blocks, for the quest that watches for one being looked at
    D.add_tag('esoterra_core', 'blocks', 'arc_furnace', ['esoterra_core:arc_furnace', 'esoterra_core:arc_furnace_part'])
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', ['esoterra_core:arc_furnace', 'esoterra_core:arc_furnace_part'])


def furnace_blocks(b, origin, facing='north', **props):
    """A whole furnace into a Ponder schematic, its lowest north-west corner at origin, faced north."""
    ox, oy, oz = origin
    for part in range(36):
        x, y, z = part % 3, part // 9, part // 3 % 3
        state = {'facing': facing, 'lit': 'false', 'patina': 'none', **props}
        if part == 35:
            b[(ox + x, oy + y, oz + z)] = ('esoterra_core:arc_furnace', state)
        else:
            b[(ox + x, oy + y, oz + z)] = ('esoterra_core:arc_furnace_part', {'part': str(part), **state})


def ponder():
    """
    arc_furnace/intro: a 7 by 7 plate with a furnace facing north on it, its lowest north-west corner at (2, 1, 2), so
    its transformer is at (4, 4, 4); a depot under its spout at (3, 1, 1); a creative voltage source at (5, 1, 5);
    and two lengths of pipe running into its west side at (0, 2, 3) and (1, 2, 3).
    """
    b = {}
    G.plate(b, 7, 'plant')
    furnace_blocks(b, (2, 1, 2))
    b[(3, 1, 1)] = ('create:depot', {})
    b[(5, 1, 5)] = ('powergrid:creative_voltage_source', {'facing': 'west'})
    for x in (0, 1):
        b[(x, 2, 3)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'east', 'west')
    G.lamp_post(b, 0, 6)
    G.save_structure('arc_furnace/intro', (7, 5, 7), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    import gen_decor as D
    text = {
        'block.esoterra_core.arc_furnace': 'Arc Furnace',
        'block.esoterra_core.arc_furnace_part': 'Arc Furnace',
        'block.esoterra_core.arc_furnace.tooltip.summary': (
            'A _Power Grid_ multiblock, _three across_ and _four tall_. An arc from '
            '_three Carbon Electrodes_ melts _titanium sponge_ into _ingots_, a _quartz briquette_ down to _crude '
            'silicon_ and _polysilicon_ into a _silicon ingot_, in a water-cooled copper vessel, since molten titanium '
            'eats any other. Funnels, arms and pipes reach it at _any_ of its blocks.'),
        'block.esoterra_core.arc_furnace.tooltip.condition1': 'When powered',
        'block.esoterra_core.arc_furnace.tooltip.behaviour1': (
            'Wire the _transformer_\'s two terminals across a source. The arc is a heavy load of _a quarter ohm_, with '
            'no + or -: _20 V_ drive _80 A_, _1.6 kW_. It melts only from _400 W_; the more power, the faster.'),
        'block.esoterra_core.arc_furnace.tooltip.condition2': 'Cooling',
        'block.esoterra_core.arc_furnace.tooltip.behaviour2': (
            'It sheds only _150 W_ itself. Pipe _water_, _cold water_ or _coolant_ into its sides: its jacket carries '
            'off about _2.5 kW_ on water and gives it back _warm_.'),
        'block.esoterra_core.arc_furnace.tooltip.condition4': 'Pouring',
        'block.esoterra_core.arc_furnace.tooltip.behaviour4': (
            'With _16_ made, or nothing left to melt, it lifts its electrodes and _tips_, pouring onto a _depot_, '
            '_belt_ or _chest_ under its spout.'),
        'esoterra_core.goggles.arc_furnace.electrodes': 'Electrodes:',
        'esoterra_core.goggles.arc_furnace.no_electrode': 'none',
        'esoterra_core.goggles.arc_furnace.temperature': 'Vessel: %s °C',
        'esoterra_core.goggles.arc_furnace.jacket_dry': 'Jacket dry: pipe in water to cool it',
        'esoterra_core.goggles.arc_furnace.no_electrodes': 'Needs a Carbon Electrode in each of its three clamps',
        'esoterra_core.goggles.arc_furnace.nothing_to_melt': 'Nothing in the vessel to melt',
        'esoterra_core.goggles.arc_furnace.full': 'Full: put something under its spout, or take out what it made',
        'esoterra_core.goggles.arc_furnace.pouring': 'Pouring',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
