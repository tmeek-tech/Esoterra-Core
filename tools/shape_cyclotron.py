"""
The shapes of the cyclotron's parts (0.135.0, Taran: "make the cyclotron composed of several multiblock components
instead of being one closed box"): the magnet, the RF cavities, the ion injector, the target station, and the beamline's
and turbo pumps' blocks. gen_accelerator.py writes them as models; art_cyclotron.py draws their textures, whose regions
(art_cyclotron.REGIONS) the faces here are mapped to.

Each multiblock is drawn in whole pixels across it as it stands facing north, as its Java layout (CyclotronLayout,
RfCavityLayout, IonInjectorLayout, TargetStationLayout) gives its shapes, then cut at the blocks' edges, each block's
part drawing its own share in its own frame. A face is given its whole texture region however many blocks it crosses,
and each block's share of it takes its share of the region, so a design runs on across blocks unbroken. Faces turned
45 degrees (the magnet's eight sides, the tanks' flats) are drawn whole, by the block their middle is in.
"""
import math

import art_cyclotron as AC

SQ2 = math.sqrt(2)
TAN8 = math.tan(math.radians(22.5))
# a face turned 45 degrees round y lies between two directions the game shades by: shaded by hand halfway between
# north's 0.8 and east's 0.6 (gen_rocket_looks' SLANT_SHADE); round z, halfway between up's 1 and east's 0.6, or
# down's 0.5 and east's 0.6
SLANT = 'FFB3B3B3'
SLANT_UP, SLANT_DOWN = 'FFCCCCCC', 'FF8C8C8C'

SIDES = ('north', 'south', 'west', 'east', 'up', 'down')
NORMAL = {'north': (2, -1), 'south': (2, 1), 'west': (0, -1), 'east': (0, 1), 'down': (1, -1), 'up': (1, 1)}
# how a face's texture runs across it, as the game maps a face by where it is: the world axis its u runs along and
# whether u grows along it, then the same for v
RUNS = {'north': ((0, False), (1, False)), 'south': ((0, True), (1, False)), 'west': ((2, True), (1, False)),
        'east': ((2, False), (1, False)), 'up': ((0, True), (2, True)), 'down': ((0, True), (2, False))}


def r4(v):
    return round(v, 4)


def face(tex, region, cull=None, rotation=0, light=False):
    """A face drawn with a region of a texture: region is (u0, v0, u1, v1) in the texture's own pixels (u1 < u0 mirrors
    it), or a name in its REGIONS, optionally with (du0, dv0, du1, dv1) trimmed off."""
    return {'tex': tex, 'region': region, 'cull': cull, 'rotation': rotation, 'light': light}


def region_px(f):
    tex, region = f['tex'], f['region']
    if isinstance(region, str):
        region = AC.REGIONS[tex][region]
    elif isinstance(region, tuple) and len(region) == 2 and isinstance(region[0], str):
        (name, (a, b, c, d)) = region
        u0, v0, u1, v1 = AC.REGIONS[tex][name]
        region = (u0 + a, v0 + b, u1 - c, v1 - d)
    return region


def baked(f, sub=(0, 0, 1, 1)):
    """A face for a model: its region (or the share sub of it, fractions along u then v) in model UV units."""
    u0, v0, u1, v1 = region_px(f)
    k = 16 / AC.SIZE[f['tex']]
    a, b, c, d = sub
    uv = [u0 + (u1 - u0) * a, v0 + (v1 - v0) * b, u0 + (u1 - u0) * c, v0 + (v1 - v0) * d]
    out = {'texture': '#' + f['tex'], 'uv': [r4(v * k) for v in uv]}
    if f['cull']:
        out['cullface'] = f['cull']
    if f['rotation']:
        out['rotation'] = f['rotation']
    return out


class Parts:
    """
    A multiblock's elements, size blocks square and height tall, shared out among its parts (x + size * z + size * size
    * y, as Footprint numbers them), each in its own block's frame.
    """

    def __init__(self, size, height, footprint=None):
        self.size, self.height = size, height
        self.parts = {p: [] for p in range(size * size * height)}

    def part(self, cx, cy, cz):
        return cx + self.size * cz + self.size * self.size * cy

    def cell(self, x, y, z):
        f = lambda v, n: min(n - 1, max(0, math.floor(v / 16 + 1e-6)))
        return f(x, self.size), f(y, self.height), f(z, self.size)

    def put(self, element, cell):
        cx, cy, cz = cell
        dx, dy, dz = -16 * cx, -16 * cy, -16 * cz
        e = dict(element)
        e['from'] = [r4(e['from'][0] + dx), r4(e['from'][1] + dy), r4(e['from'][2] + dz)]
        e['to'] = [r4(e['to'][0] + dx), r4(e['to'][1] + dy), r4(e['to'][2] + dz)]
        if 'rotation' in e:
            o = e['rotation']['origin']
            e['rotation'] = dict(e['rotation'], origin=[r4(o[0] + dx), r4(o[1] + dy), r4(o[2] + dz)])
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, (element, cell)
        self.parts[self.part(cx, cy, cz)].append(e)

    def box(self, frm, to, faces, light=False, cell=None):
        """An upright box between two corners in whole pixels, faces {side: face(...)}, cut at the blocks' edges; each
        piece draws its share of each face it has a piece of, and only faces on the box's outside. Cell puts it all in
        one block (something sticking out of the multiblock's side)."""
        cuts = []
        for axis in range(3):
            a, b = frm[axis], to[axis]
            pts = [a] + [k * 16 for k in range(math.floor(a / 16) + 1, math.ceil(b / 16)) if a < k * 16 < b] + [b]
            cuts.append(list(zip(pts, pts[1:])) if cell is None else [(a, b)])
        for x0, x1 in cuts[0]:
            for y0, y1 in cuts[1]:
                for z0, z1 in cuts[2]:
                    lo, hi = (x0, y0, z0), (x1, y1, z1)
                    fs = {}
                    for side, f in faces.items():
                        if f is None:
                            continue
                        axis, sign = NORMAL[side]
                        if (hi if sign > 0 else lo)[axis] != (to if sign > 0 else frm)[axis]:
                            continue
                        (ua, ugrow), (va, vgrow) = RUNS[side]
                        share = []
                        for ax, grow in ((ua, ugrow), (va, vgrow)):
                            span = to[ax] - frm[ax]
                            p0, p1 = (lo[ax] - frm[ax]) / span, (hi[ax] - frm[ax]) / span
                            share += [p0, p1] if grow else [1 - p1, 1 - p0]
                        fs[side] = baked(f, (share[0], share[2], share[1], share[3]))
                    if not fs:
                        continue
                    e = {'from': [r4(v) for v in lo], 'to': [r4(v) for v in hi], 'faces': fs}
                    if light:
                        e['forge_data'] = {'block_light': 15, 'sky_light': 15}
                        e['shade'] = False
                    self.put(e, cell or self.cell((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2))

    def turned(self, centre, length, depth, y0, y1, angle, faces, axis='y', shade=SLANT, cell=None, light=False):
        """
        A box turned 45 degrees round y: length along its own x, depth along its own z, its middle at centre (x, z),
        from y0 to y1, cut at the blocks' edges up its height. Its own north face, turned +45, faces north-west. Round
        z (axis='z'): its middle at centre (x, y), length along its own x, depth along its own y, and y0 to y1 are its
        z, cut at the blocks' edges along it; its own up face, turned -45, faces up and east, turned +45 up and west.
        Its faces are shaded by hand (shade), not by the game.
        """
        cx, cz = centre
        cuts = [y0] + [k * 16 for k in range(math.floor(y0 / 16) + 1, math.ceil(y1 / 16)) if y0 < k * 16 < y1] + [y1]
        for a, b in zip(cuts, cuts[1:]):
            fs = {}
            for side, f in faces.items():
                if f is None:
                    continue
                ends = ('up', 'down') if axis == 'y' else ('north', 'south')
                if side in ends:
                    if (side == ends[0] and b != y1) or (side == ends[1] and a != y0):
                        continue
                    fs[side] = baked(f)
                    continue
                p0, p1 = (a - y0) / (y1 - y0), (b - y0) / (y1 - y0)
                if axis == 'y':
                    fs[side] = baked(f, (0, 1 - p1, 1, 1 - p0))      # the share of its height
                elif side == 'up':
                    fs[side] = baked(f, (0, p0, 1, p1))              # of its length, v along z
                elif side == 'down':
                    fs[side] = baked(f, (0, 1 - p1, 1, 1 - p0))
                elif side == 'west':
                    fs[side] = baked(f, (p0, 0, p1, 1))              # u along z
                else:
                    fs[side] = baked(f, (1 - p1, 0, 1 - p0, 1))
            if not fs:
                continue
            if axis == 'y':
                e = {'from': [r4(cx - length / 2), r4(a), r4(cz - depth / 2)],
                     'to': [r4(cx + length / 2), r4(b), r4(cz + depth / 2)], 'faces': fs,
                     'rotation': {'angle': angle, 'axis': 'y', 'origin': [r4(cx), r4((a + b) / 2), r4(cz)]}}
                at = (cx, (a + b) / 2, cz)
            else:
                e = {'from': [r4(cx - length / 2), r4(cz - depth / 2), r4(a)],
                     'to': [r4(cx + length / 2), r4(cz + depth / 2), r4(b)], 'faces': fs,
                     'rotation': {'angle': angle, 'axis': 'z', 'origin': [r4(cx), r4(cz), r4((a + b) / 2)]}}
                at = (cx, cz, (a + b) / 2)
            if light:
                e['forge_data'] = {'block_light': 15, 'sky_light': 15}
                e['shade'] = False
            elif shade:
                e['forge_data'] = {'color': shade}
                e['shade'] = False
            self.put(e, cell or self.cell(*at))

    def element(self, e, cell=None):
        """An element already in whole pixels, its faces given as face(...)s."""
        e = dict(e, faces={k: baked(f) for k, f in e['faces'].items()})
        c = cell or self.cell(*[(e['from'][i] + e['to'][i]) / 2 for i in range(3)])
        self.put(e, c)


# ================================================================================================ octagons

def octagon_flats(c, a, b):
    """
    An eight-sided outline round (c, c): its four straight sides a out from the middle, its four corners cut where
    |dx| + |dz| = b * sqrt(2), b out from the middle along the diagonals. Each flat as (side, (x0, z0), (x1, z1), its
    length), the straight ones first: north, south, west, east; then the cut corners, north-west, north-east,
    south-west, south-east, as (corner, middle (x, z), length, the angle a box takes to lie along it, the side of that
    box that faces out).
    """
    k = b * SQ2 - a          # how far along a straight side its corner cut starts, from the middle
    straight = [('north', (c - k, c - a), (c + k, c - a), 2 * k), ('south', (c - k, c + a), (c + k, c + a), 2 * k),
                ('west', (c - a, c - k), (c - a, c + k), 2 * k), ('east', (c + a, c - k), (c + a, c + k), 2 * k)]
    cut = (a - k) * SQ2      # each corner cut's length
    m = b / SQ2              # its middle, out along the diagonal
    corners = [('north_west', (c - m, c - m), cut, 45, 'north'), ('north_east', (c + m, c - m), cut, -45, 'north'),
               ('south_west', (c - m, c + m), cut, -45, 'south'), ('south_east', (c + m, c + m), cut, 45, 'south')]
    return straight, corners


def ring(parts, c, a, b, y0, y1, tex, flat_region, cut_region, top=None, bottom=None, cull=None):
    """The outside of an eight-sided body from y0 to y1: its straight sides drawn with flat_region, its cut corners with
    cut_region, as thin boxes (only their outer faces)."""
    straight, corners = octagon_flats(c, a, b)
    for side, (x0, z0), (x1, z1), length in straight:
        if side in ('north', 'south'):
            frm, to = (x0, y0, z0), (x1, y1, z0)
        else:
            frm, to = (x0, y0, z0), (x0, y1, z1)
        parts.box(frm, to, {side: face(tex, flat_region, cull=cull and cull.get(side))})
    for corner, (mx, mz), length, angle, out in corners:
        parts.turned((mx, mz), length, 0, y0, y1, angle, {out: face(tex, cut_region)})


# ================================================================================================ the magnet

# The magnet (0.138.0, Taran: "A bigger, open magnet"): seven blocks across and four tall, the middle of it 56 pixels
# from each side. Its outlines are eight-sided round (C, C), each cut at its corners along x + z = s at the north-west.
SIZE, HEIGHT = 7, 4
C = 56


def cut_b(nw_sum):
    """The b of an outline round (C, C) whose north-west corner is cut along x + z = nw_sum."""
    return (2 * C - nw_sum) / SQ2


# the yoke's plates, a block deep with their corners cut 24 from each end; over the upper one a tier and the pole's cap
PLATE = (56, cut_b(24))
TIER = (42, cut_b(50))
BOSS = (26, cut_b(72))
LOW_PLATE, HIGH_PLATE, TIER_Y, BOSS_Y = (0, 8), (40, 48), (48, 56), (56, 64)
# the return posts on the plates' cut corners: a pixel in from the cut, 8 deep and 28 along it
POST_IN, POST_DEPTH, POST_LENGTH = 1, 8, 28
# the coils' rings round the poles, below and above the dee chamber, six pixels in from the plates' edge so they show
# whole between them; and the chamber's rim between the rings, six in from theirs, in a gap opened wide to show it
COIL = (50, cut_b(40))
LOW_COIL, HIGH_COIL = (8, 17), (31, 40)
CHAMBER = (44, cut_b(48))
GAP = (17, 31)
# the chamber's ports: an 8-pixel tube from its rim to a 12-pixel flange 2 thick at the plates' edge: the beam's out of
# the front, an RF cavity's stem into each side, a pump's two at the back (their middles)
PORT_TUBE, PORT_FLANGE, FLANGE_THICK = 4, 6, 2
BEAM_PORT_X, SIDE_PORT_Z, PUMP_PORT_X = 56, 56, (40, 72)
PORT_Y = 24
# the viewports either side of the beam port, on the chamber's front: an 8-pixel bolted ring round 6 pixels of glass
VIEWPORTS_X = (42, 70)
VIEWPORT_HALF = 4
# the heart's terminals, on the back of the upper plate in the middle block (CyclotronBlock.TERMINALS)
TERMINALS_X, TERMINALS_Y = ((51, 55), (57, 61)), (40, 44)
# the lifting lugs on the rim's cut corners
LUG_IN, LUG_LENGTH, LUG_THICK, LUG_TALL = 5, 10, 2, 6
# the beam-on lamps on the tier's four cut corners, lit while the beam runs: a steel foot, a red lens in a cage
LAMPS = ((28, 28), (84, 28), (28, 84), (84, 84))
LAMP_FOOT, LAMP_LENS = (4, 3), (3, 5)       # half width, height

CORNERS = {'north_west': (-1, -1, 45, 'north'), 'north_east': (1, -1, -45, 'north'),
           'south_west': (-1, 1, -45, 'south'), 'south_east': (1, 1, 45, 'south')}


def on_cut(sx, sz, nw_sum, inward):
    """A point on a corner's diagonal, inward pixels in from that corner's cut of an outline cut along nw_sum."""
    m = (2 * C - nw_sum) / 2                  # the cut's middle, that far along each axis from the middle
    return C + sx * (m - inward / SQ2), C + sz * (m - inward / SQ2)


def magnet_glows():
    """The parts of the magnet with something lit while its beam runs, as (x, y, z) blocks (CyclotronLayout.glows):
    the viewports' and the lamps'."""
    out = [(math.floor(vx / 16), math.floor(PORT_Y / 16), math.floor((C - CHAMBER[0] - 1) / 16)) for vx in VIEWPORTS_X]
    out += [(math.floor(lx / 16), math.floor(TIER_Y[1] / 16), math.floor(lz / 16)) for lx, lz in LAMPS]
    return out


def magnet(superconducting=False, lit=False):
    """The cyclotron's magnet, its parts' elements (CyclotronLayout): the coils' textures are #coil and #coil_top, which
    the superconducting magnet's models set to its cryostat's. Lit, the lamps' lenses and the viewports' rings glow."""
    p = Parts(SIZE, HEIGHT)
    outside = {s: s for s in ('north', 'south', 'west', 'east')}
    # ---- the plates' sides, the tier's and the cap's, the coils' rings and the chamber's rim
    ring(p, C, *PLATE, *LOW_PLATE, 'yoke', 'plate', 'plate_cut', cull=outside)
    ring(p, C, *PLATE, *HIGH_PLATE, 'yoke', 'rim', 'rim_cut', cull=outside)
    ring(p, C, *TIER, *TIER_Y, 'yoke', 'tier', 'tier_cut')
    ring(p, C, *BOSS, *BOSS_Y, 'yoke', 'boss', 'boss_cut')
    for y0, y1 in (LOW_COIL, HIGH_COIL):
        ring(p, C, *COIL, y0, y1, 'coil', 'flat', 'cut')
    ring(p, C, *CHAMBER, *GAP, 'chamber', 'flat', 'cut')
    # ---- the tops and bottoms, a block at a time (their pictures are of the whole magnet, cut to its outlines)
    for cx in range(SIZE):
        for cz in range(SIZE):
            x0, z0 = cx * 16, cz * 16
            cell = AC.cell_region(cx, cz)
            flipped = (cell[0], cell[3], cell[2], cell[1])      # a face seen from below runs the other way
            at = lambda y: ((x0, y, z0), (x0 + 16, y, z0 + 16))
            p.box(*at(0), {'down': face('yoke_under', flipped, cull='down')})
            p.box(*at(LOW_PLATE[1]), {'up': face('yoke_under', cell)})
            p.box(*at(HIGH_PLATE[0]), {'down': face('yoke_under', flipped)})
            p.box(*at(HIGH_PLATE[1]), {'up': face('yoke_rim', cell)})
            if 1 <= cx <= 5 and 1 <= cz <= 5:
                p.box(*at(TIER_Y[1]), {'up': face('yoke_tier', cell)})
            if 1 <= cx <= 5 and 1 <= cz <= 5 and (cx, cz) not in ((1, 1), (5, 1), (1, 5), (5, 5)):
                p.box(*at(BOSS_Y[1]), {'up': face('yoke_top', cell, cull='up' if 2 <= cx <= 4 and 2 <= cz <= 4
                                                                    else None)})
            p.box(*at(LOW_COIL[1]), {'up': face('coil_top', cell)})
            p.box(*at(HIGH_COIL[0]), {'down': face('coil_top', flipped)})
    # ---- the return posts on the cut corners, and a lifting lug on the rim over each
    for name, (sx, sz, angle, out) in CORNERS.items():
        centre = on_cut(sx, sz, 24, POST_IN + POST_DEPTH / 2)
        back = 'south' if out == 'north' else 'north'
        p.turned(centre, POST_LENGTH, POST_DEPTH, LOW_PLATE[1], HIGH_PLATE[0], angle, {
            out: face('yoke', 'post'), 'east': face('yoke', 'post_end'), 'west': face('yoke', 'post_end')})
        lug = on_cut(sx, sz, 24, LUG_IN)
        p.turned(lug, LUG_LENGTH, LUG_THICK, HIGH_PLATE[1], HIGH_PLATE[1] + LUG_TALL, angle, {
            out: face('yoke', 'lug'), back: face('yoke', 'lug'), 'east': face('yoke', 'lug_edge'),
            'west': face('yoke', 'lug_edge'), 'up': face('yoke', 'lug_top')})
    # ---- the beam-on lamps on the tier
    fh, fy = LAMP_FOOT
    lh, ly = LAMP_LENS
    y = TIER_Y[1]
    for lx, lz in LAMPS:
        p.box((lx - fh, y, lz - fh), (lx + fh, y + fy, lz + fh), {
            s: face('chamber', 'lamp_foot') for s in ('north', 'south', 'west', 'east')} | {
            'up': face('chamber', 'lamp_foot_top')})
        lens = 'lamp_lens_lit' if lit else 'lamp_lens'
        p.box((lx - lh, y + fy, lz - lh), (lx + lh, y + fy + ly, lz + lh), {
            s: face('chamber', lens) for s in ('north', 'south', 'west', 'east')} | {
            'up': face('chamber', 'lamp_cap')}, light=lit)
    # ---- the ports: a tube from the chamber's rim to a flange at the plates' edge
    t, f, th = PORT_TUBE, PORT_FLANGE, FLANGE_THICK
    y = PORT_Y
    a = CHAMBER[0]
    W = 2 * C
    tube = lambda: face('chamber', 'tube')
    flange = lambda cull=None: face('chamber', 'flange', cull=cull)
    edge = lambda: face('chamber', 'flange_edge')
    side = lambda: face('chamber', 'flange_side')
    # beam out of the front
    x = BEAM_PORT_X
    p.box((x - t, y - t, th), (x + t, y + t, C - a), {'up': face('chamber', 'tube_top'), 'down': tube(),
                                                       'west': tube(), 'east': tube()})
    p.box((x - f, y - f, 0), (x + f, y + f, th), {'north': flange('north'), 'up': edge(), 'down': edge(),
                                                  'west': side(), 'east': side(), 'south': side()})
    # RF stems into the sides
    z = SIDE_PORT_Z
    for x0, x1, fx0, fx1, outer, inner in ((th, C - a, 0, th, 'west', 'east'), (C + a, W - th, W - th, W, 'east', 'west')):
        p.box((x0, y - t, z - t), (x1, y + t, z + t), {'up': face('chamber', 'tube_top'), 'down': tube(),
                                                       'north': tube(), 'south': tube()})
        p.box((fx0, y - f, z - f), (fx1, y + f, z + f), {outer: flange(outer), 'up': edge(), 'down': edge(),
                                                          'north': side(), 'south': side(), inner: side()})
    # pumps' at the back
    for x in PUMP_PORT_X:
        p.box((x - t, y - t, C + a), (x + t, y + t, W - th), {'up': face('chamber', 'tube_top'), 'down': tube(),
                                                               'west': tube(), 'east': tube()})
        p.box((x - f, y - f, W - th), (x + f, y + f, W), {'south': flange('south'), 'up': edge(), 'down': edge(),
                                                          'west': side(), 'east': side(), 'north': side()})
    # ---- the viewports: a bolted ring a pixel proud of the chamber's front, round its glass (the renderer draws the
    # beam's glow over the glass); lit, the ring takes the glow's light
    for vx in VIEWPORTS_X:
        v = VIEWPORT_HALF
        z = C - a
        ring_face = 'viewport_lit' if lit else 'viewport'
        p.box((vx - v, y - v, z - 1), (vx + v, y + v, z), {
            'north': face('chamber', ring_face), 'up': face('chamber', 'viewport_edge'),
            'down': face('chamber', 'viewport_edge'), 'west': face('chamber', 'viewport_edge'),
            'east': face('chamber', 'viewport_edge')}, light=lit)
    # ---- the heart's terminals: porcelain bushings under brass studs, on the upper plate's back
    (ty0, ty1) = TERMINALS_Y
    heart = (3, 2, 6)
    for tx0, tx1 in TERMINALS_X:
        p.box((tx0, ty0, W), (tx1, ty1, W + 1.5), {
            'south': face('chamber', 'bushing'), 'up': face('chamber', 'bushing_side'),
            'down': face('chamber', 'bushing_side'), 'west': face('chamber', 'bushing_side'),
            'east': face('chamber', 'bushing_side')}, cell=heart)
        p.box((tx0 + 1, ty0 + 1, W + 1.5), (tx1 - 1, ty1 - 1, W + 2.5), {
            'south': face('chamber', 'stud'), 'up': face('chamber', 'stud'), 'down': face('chamber', 'stud'),
            'west': face('chamber', 'stud'), 'east': face('chamber', 'stud')}, cell=heart)
    return p


if __name__ == '__main__':
    m = magnet()
    print(sum(len(v) for v in m.parts.values()), 'elements')
    print('glows', magnet_glows())


# ================================================================================================ the RF cavities

def tank_z(p, centre, r, z0, z1, tex, across, along, length=None):
    """The flats of an eight-sided tank lying along z round centre (x, y), r out to each flat, from z0 to z1: across
    is the region its up and down flats (and the turned ones) are drawn with, u across the flat, v along the tank;
    along the same for its west and east flats, u along the tank, v across."""
    cx, cy = centre
    s = 2 * r * TAN8
    p.box((cx - s / 2, cy + r, z0), (cx + s / 2, cy + r, z1), {'up': face(tex, across)})
    p.box((cx - s / 2, cy - r, z0), (cx + s / 2, cy - r, z1), {'down': face(tex, across)})
    p.box((cx - r, cy - s / 2, z0), (cx - r, cy + s / 2, z1), {'west': face(tex, along)})
    p.box((cx + r, cy - s / 2, z0), (cx + r, cy + s / 2, z1), {'east': face(tex, along)})
    m = r / SQ2
    for dx, dy, angle, side, shade in ((1, 1, -45, 'up', SLANT_UP), (-1, 1, 45, 'up', SLANT_UP),
                                       (1, -1, 45, 'down', SLANT_DOWN), (-1, -1, -45, 'down', SLANT_DOWN)):
        p.turned((cx + dx * m, cy + dy * m), s, 0, z0, z1, angle, {side: face(tex, across)}, axis='z', shade=shade)


def cap_z(p, centre, r, z, side, tex, region='cap'):
    """An eight-sided tank's end, r out to each flat, at z, facing side: a square face cut to the outline by its
    picture."""
    cx, cy = centre
    p.box((cx - r, cy - r, z), (cx + r, cy + r, z), {side: face(tex, region)})


# The cavity as it stands facing north, its stem toward the magnet's side: a copper tank lying along it, eight-sided,
# on two saddles, its axis at the stem's height; its stem and flange at the front; the tuning drive on top; and the
# RF amplifier's cabinet against its back end, at the foot (RfCavityLayout)
TANK_AXIS = (24, 24)
TANK_R, TANK_BAND_R = 18, 19
TANK_Z, FRONT_BAND, BACK_BAND = (6, 34), (4, 6), (34, 36)
STEM_TUBE, STEM_FLANGE = 4, 6
SADDLES_Z = ((9, 13), (27, 31))
SADDLE = (9, 39, 8)            # x from, x to, height
DRIVE = ((18, 42, 12), (30, 46, 24))
MOTOR = ((20, 46, 14), (28, 48, 22))
CABINET = ((10, 0, 36), (38, 30, 48))
# the amplifier's terminals, on the cabinet's back (RfCavityBlock.TERMINALS), and its valve's window above them
CAVITY_TERMINALS_X, CAVITY_TERMINALS_Y = ((19, 23), (25, 29)), (2, 6)
VALVE_WINDOW = ((19, 8), (29, 15))


def rf_cavity(lit=False):
    p = Parts(3, 3)
    T, Ca, A = 'cavity', 'cavity_cap', 'amplifier'
    z0, z1 = TANK_Z
    tank_z(p, TANK_AXIS, TANK_R, z0, z1, T, 'flat_h', 'flat_v')
    for b0, b1 in (FRONT_BAND, BACK_BAND):
        tank_z(p, TANK_AXIS, TANK_BAND_R, b0, b1, T, 'band_h', 'band_v')
    cap_z(p, TANK_AXIS, TANK_BAND_R, FRONT_BAND[0], 'north', Ca)
    cap_z(p, TANK_AXIS, TANK_BAND_R, BACK_BAND[1], 'south', 'cavity_back')
    # the stem: a neck out of the front cap, and its flange against the magnet's side port's
    cx, cy = TANK_AXIS
    t, f = STEM_TUBE, STEM_FLANGE
    p.box((cx - t, cy - t, FLANGE_THICK), (cx + t, cy + t, FRONT_BAND[0]), {
        'up': face('chamber', 'tube_top'), 'down': face('chamber', 'tube_top'), 'west': face('chamber', 'tube_top'),
        'east': face('chamber', 'tube_top')})
    p.box((cx - f, cy - f, 0), (cx + f, cy + f, FLANGE_THICK), {
        'north': face('chamber', 'flange', cull='north'), 'up': face('chamber', 'flange_edge'),
        'down': face('chamber', 'flange_edge'), 'west': face('chamber', 'flange_side'),
        'east': face('chamber', 'flange_side')})
    # the saddles it lies on
    sx0, sx1, sh = SADDLE
    for a, b in SADDLES_Z:
        p.box((sx0, 0, a), (sx1, sh, b), {
            'north': face(T, 'saddle_side'), 'south': face(T, 'saddle_side'), 'up': face(T, 'saddle_top'),
            'west': face(T, 'saddle_end'), 'east': face(T, 'saddle_end'), 'down': face(T, 'saddle_top', cull='down')})
    # the tuning drive on top: its gearbox, and the motor that moves the tuning panel inside
    p.box(*DRIVE, {'north': face(T, 'drive_end'), 'south': face(T, 'drive_end'), 'west': face(T, 'drive_side'),
                   'east': face(T, 'drive_side'), 'up': face(T, 'drive_top')})
    p.box(*MOTOR, {'north': face(T, 'motor_end'), 'south': face(T, 'motor_end'), 'west': face(T, 'motor_side'),
                   'east': face(T, 'motor_side'), 'up': face(T, 'motor_top')})
    # the amplifier's cabinet: louvred steel, its valve's window and terminals on its back
    (ax0, ay0, az0), (ax1, ay1, az1) = CABINET
    p.box(*CABINET, {'south': face(A, 'back', cull='south'), 'west': face(A, 'side'), 'east': face(A, 'side'),
                     'up': face(A, 'top'), 'north': face(A, 'front'), 'down': face(A, 'top', cull='down')})
    if lit:
        (wx0, wy0), (wx1, wy1) = VALVE_WINDOW
        p.box((wx0, wy0, az1 + 0.01), (wx1, wy1, az1 + 0.01), {'south': face(A, 'window_lit')}, light=True,
              cell=(1, 0, 2))
    (ty0, ty1) = CAVITY_TERMINALS_Y
    for tx0, tx1 in CAVITY_TERMINALS_X:
        p.box((tx0, ty0, az1), (tx1, ty1, az1 + 1.5), {
            'south': face('chamber', 'bushing'), 'up': face('chamber', 'bushing_side'),
            'down': face('chamber', 'bushing_side'), 'west': face('chamber', 'bushing_side'),
            'east': face('chamber', 'bushing_side')}, cell=(1, 0, 2))
        p.box((tx0 + 1, ty0 + 1, az1 + 1.5), (tx1 - 1, ty1 - 1, az1 + 2.5), {
            'south': face('chamber', 'stud'), 'up': face('chamber', 'stud'), 'down': face('chamber', 'stud'),
            'west': face('chamber', 'stud'), 'east': face('chamber', 'stud')}, cell=(1, 0, 2))
    return p


# ================================================================================================ round things upright

def octagon_y(p, c, r, y0, y1, tex, flat, cut=None, top=None, bottom=None, cull=None):
    """A regular eight-sided body standing upright round (c, c) [c may be (x, z)], r out to each flat, from y0 to y1:
    flat (and cut, for the turned flats) the regions its sides are drawn with, top and bottom (tex, region) for its
    ends, square faces cut to the outline by their pictures."""
    cx, cz = c if isinstance(c, tuple) else (c, c)
    s = 2 * r * TAN8
    for side, frm, to in (('north', (cx - s / 2, y0, cz - r), (cx + s / 2, y1, cz - r)),
                          ('south', (cx - s / 2, y0, cz + r), (cx + s / 2, y1, cz + r)),
                          ('west', (cx - r, y0, cz - s / 2), (cx - r, y1, cz + s / 2)),
                          ('east', (cx + r, y0, cz - s / 2), (cx + r, y1, cz + s / 2))):
        p.box(frm, to, {side: face(tex, flat, cull=cull and cull.get(side))})
    m = r / SQ2
    for sx, sz, angle, side in ((-1, -1, 45, 'north'), (1, -1, -45, 'north'), (-1, 1, -45, 'south'),
                                (1, 1, 45, 'south')):
        p.turned((cx + sx * m, cz + sz * m), s, 0, y0, y1, angle, {side: face(tex, cut or flat)})
    for y, end, side in ((y1, top, 'up'), (y0, bottom, 'down')):
        if end:
            t, region = end
            p.box((cx - r, y, cz - r), (cx + r, y, cz + r), {side: face(t, region)})


# ================================================================================================ the ion injector

# The ion injector on the magnet's top, a block wide and two tall (IonInjectorLayout): a solenoid of copper turns
# that focuses the ions down into the magnet, between steel plates; a neck; the source's chamber, stainless, its window
# to the front where the arc glows; and on top the ceramic insulator stack the gas comes in through, under a brass cap
INJECTOR_TIERS = [
    # (r, y0, y1, side region, top region or None)
    (7.5, 0, 1.5, 'plate', 'plate_top'),
    (7, 1.5, 12, 'coil', None),
    (7.5, 12, 13.5, 'plate', 'plate_top'),
    (3, 13.5, 17, 'neck', None),
    (5.5, 17, 18, 'ring', None),
    (5, 18, 26, 'chamber', None),
    (5.5, 26, 27, 'ring', 'ring_top'),
    (4, 27, 28.5, 'insulator', 'insulator_top'),
    (3, 28.5, 29.5, 'insulator_neck', None),
    (4, 29.5, 31, 'insulator', 'insulator_top'),
    (2.5, 31, 32, 'cap', 'cap_top'),
]
INJECTOR_WINDOW = (8, 22, 2)   # its middle (x, y) on the chamber's front flat, half its size


def ion_injector():
    p = Parts(1, 2)
    for r, y0, y1, side, top in INJECTOR_TIERS:
        octagon_y(p, 8, r, y0, y1, 'injector', side, top=('injector', top) if top else None)
    wx, wy, h = INJECTOR_WINDOW
    p.box((wx - h - 0.5, wy - h - 0.5, 8 - 5 - 0.5), (wx + h + 0.5, wy + h + 0.5, 8 - 5), {
        'north': face('injector', 'window'), 'up': face('injector', 'window_edge'),
        'down': face('injector', 'window_edge'), 'west': face('injector', 'window_edge'),
        'east': face('injector', 'window_edge')})
    # the gas line: down the back from the top of the stack into the source
    p.box((7.5, 20, 13), (8.5, 30, 14), {'north': None, 'south': face('injector', 'gas'),
                                         'west': face('injector', 'gas'), 'east': face('injector', 'gas'),
                                         'up': face('injector', 'gas')})
    p.box((7.5, 29, 10), (8.5, 30, 13), {'up': face('injector', 'gas'), 'down': face('injector', 'gas'),
                                         'west': face('injector', 'gas'), 'east': face('injector', 'gas')})
    return p


# ================================================================================================ the turbo pump

def turbo_pump():
    """A turbomolecular pump, facing north, its inlet there (TurbomolecularPumpBlock): its flange, the same as the
    magnet's ports', the stainless body its rotor's blades turn in, and the drive housing the shaft comes into at the
    back."""
    p = Parts(1, 1)
    p.box((2, 2, 0), (14, 14, 2), {'north': face('chamber', 'flange', cull='north'),
                                   'up': face('chamber', 'flange_edge'), 'down': face('chamber', 'flange_edge'),
                                   'west': face('chamber', 'flange_side'), 'east': face('chamber', 'flange_side'),
                                   'south': face('chamber', 'flange')})
    tank_z(p, (8, 8), 5, 2, 12, 'pump', 'body_h', 'body_v')
    tank_z(p, (8, 8), 5.5, 5, 6, 'pump', 'rib_h', 'rib_v')
    tank_z(p, (8, 8), 5.5, 8, 9, 'pump', 'rib_h', 'rib_v')
    p.box((4, 4, 12), (12, 12, 16), {'up': face('pump', 'drive_top'), 'down': face('pump', 'drive_top'),
                                     'west': face('pump', 'drive_side'), 'east': face('pump', 'drive_side'),
                                     'south': face('pump', 'drive_back', cull='south')})
    return p


# ================================================================================================ the beamline

def beam_pipe(quadrupole=False):
    """A beamline block along z: an eight-sided stainless pipe between two flanges; a quadrupole's iron yoke, painted
    red, round its middle, its four coils' ends showing at each end of it."""
    p = Parts(1, 1)
    tank_z(p, (8, 8), 3, 2, 14, 'beamline', 'pipe_h', 'pipe_v')
    for z0, z1, side in ((0, 2, 'north'), (14, 16, 'south')):
        tank_z(p, (8, 8), 4, z0, z1, 'beamline', 'flange_h', 'flange_v')
        cap_z(p, (8, 8), 4, z0 if side == 'north' else z1, side, 'beamline', 'flange_face')
    if quadrupole:
        tank_z(p, (8, 8), 7, 4, 12, 'beamline', 'quad_h', 'quad_v')
        cap_z(p, (8, 8), 7, 4, 'north', 'beamline', 'quad_face')
        cap_z(p, (8, 8), 7, 12, 'south', 'beamline', 'quad_face')
        # its coils' ends, out of the yoke's ends between its poles
        m = 4.2
        for sx, sy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            cx, cy = 8 + sx * m, 8 + sy * m
            for z0, z1 in ((3, 4), (12, 13)):
                p.box((cx - 1.5, cy - 1.5, z0), (cx + 1.5, cy + 1.5, z1), {
                    'north': face('beamline', 'coil_end'), 'south': face('beamline', 'coil_end'),
                    'up': face('beamline', 'coil_side'), 'down': face('beamline', 'coil_side'),
                    'west': face('beamline', 'coil_side'), 'east': face('beamline', 'coil_side')})
    return p


def bending_magnet():
    """A bending magnet turning the beam from its north side to its east (BendingMagnetBlock's north_east corner; the
    others are this turned): an H of iron painted blue, its top and bottom plates joined round its two closed sides,
    the copper coils round its poles, and between them the chamber, bent, with a flange at each of its two open sides."""
    p = Parts(1, 1)
    B = 'beamline'
    for y0, y1 in ((1, 4), (12, 15)):
        p.box((1, y0, 1), (15, y1, 15), {'north': face(B, 'dipole_plate'), 'south': face(B, 'dipole_plate'),
                                         'west': face(B, 'dipole_plate'), 'east': face(B, 'dipole_plate'),
                                         'up': face(B, 'dipole_top'), 'down': face(B, 'dipole_top',
                                                                                  cull='down' if y0 == 1 else None)})
    # the return yoke round its closed sides, south and west
    p.box((1, 4, 13), (15, 12, 15), {'south': face(B, 'dipole_wall'), 'north': face(B, 'dipole_wall_in'),
                                     'west': face(B, 'dipole_wall_end'), 'east': face(B, 'dipole_wall_end')})
    p.box((1, 4, 1), (3, 12, 13), {'west': face(B, 'dipole_wall_short'), 'east': face(B, 'dipole_wall_in_short'),
                                   'north': face(B, 'dipole_wall_end')})
    # the coils round the poles, above and below the gap
    for y0, y1 in ((4, 6), (10, 12)):
        p.box((3, y0, 3), (13, y1, 13), {'north': face(B, 'dipole_coil'), 'east': face(B, 'dipole_coil'),
                                         'up' if y0 == 4 else 'down': face(B, 'dipole_coil_top')})
    # the bent chamber between them, out to a flange at each open side
    p.box((5, 6, 2), (11, 10, 5), {'west': face(B, 'chamber_side'), 'east': face(B, 'chamber_side'),
                                   'up': face(B, 'chamber_side'), 'down': face(B, 'chamber_side')})
    p.box((5, 6, 5), (14, 10, 11), {'north': face(B, 'chamber_side'), 'south': face(B, 'chamber_side'),
                                    'west': face(B, 'chamber_side'), 'up': face(B, 'chamber_side'),
                                    'down': face(B, 'chamber_side')})
    p.box((4, 4, 0), (12, 12, 2), {'north': face(B, 'flange_square', cull='north'), 'up': face(B, 'flange_edge'),
                                   'down': face(B, 'flange_edge'), 'west': face(B, 'flange_edge'),
                                   'east': face(B, 'flange_edge'), 'south': face(B, 'flange_square')})
    p.box((14, 4, 4), (16, 12, 12), {'east': face(B, 'flange_square', cull='east'), 'up': face(B, 'flange_edge'),
                                     'down': face(B, 'flange_edge'), 'north': face(B, 'flange_edge'),
                                     'south': face(B, 'flange_edge'), 'west': face(B, 'flange_square')})
    return p


# ================================================================================================ the target station

# As it stands facing north, the beam coming in from the south into its back middle (TargetStationLayout): a steel
# plinth; on it, at the back, the target chamber where the wheel turns under a window; in the middle the separator, a
# dipole painted blue, its coils either side of the gap the atoms fly through; at the front the port the traps wait
# in; and lead bricks stacked round the four corners
STATION_PLINTH = 16
LEAD_PILES = (((1, 1), (15, 15)), ((33, 1), (47, 15)), ((1, 33), (15, 47)), ((33, 33), (47, 47)))
LEAD_TOP = 30
TARGET_CHAMBER = ((17, 16, 32), (31, 31, 48))
SEPARATOR_YOKES = (((2, 16, 18), (14, 30, 30)), ((34, 16, 18), (46, 30, 30)))
SEPARATOR_COILS = (((14, 17, 19), (17, 29, 29)), ((31, 17, 19), (34, 29, 29)))
SEPARATOR_BRIDGE = ((14, 27, 18), (34, 30, 30))
SEPARATOR_TUBE = ((20, 20, 16), (28, 28, 32))
TRAP_PORT = ((17, 16, 2), (31, 26, 16))
# its end lies on the lead beside it, a pixel over the bricks' top (level with it until 0.160.0, and the two flickered)
WHEEL_MOTOR = ((31, 26, 37), (35, 31, 43))


def target_station():
    p = Parts(3, 2)
    S, P = 'station', 'station_parts'
    # the plinth: framed steel panels a block wide, under a plate a pixel proud of them
    p.box((1, 0, 1), (47, 14, 47), {'north': face(S, 'plinth'), 'south': face(S, 'plinth'),
                                    'west': face(S, 'plinth'), 'east': face(S, 'plinth'),
                                    'down': face(S, 'plinth_top', cull='down')})
    p.box((0, 14, 0), (48, 16, 48), {'north': face(S, 'plate_edge'), 'south': face(S, 'plate_edge'),
                                     'west': face(S, 'plate_edge'), 'east': face(S, 'plate_edge'),
                                     'up': face(S, 'plinth_top'), 'down': face(S, 'plinth_top')})
    # lead bricks round the corners
    for (x0, z0), (x1, z1) in LEAD_PILES:
        p.box((x0, 16, z0), (x1, LEAD_TOP, z1), {'north': face(S, 'lead'), 'south': face(S, 'lead'),
                                                 'west': face(S, 'lead'), 'east': face(S, 'lead'),
                                                 'up': face(S, 'lead_top')})
    # the target chamber
    p.box(*TARGET_CHAMBER, {'north': face(P, 'chamber_front'), 'south': face(P, 'chamber_back', cull='south'),
                            'west': face(P, 'chamber_side'), 'east': face(P, 'chamber_side'),
                            'up': face(P, 'chamber_top')})
    # its inside, under the window: dark steel, the wheel turning in it (TargetStationRenderer)
    (cx0, cy0, cz0), (cx1, cy1, cz1) = TARGET_CHAMBER
    i0, i1, j0, j1, floor = cx0 + 2, cx1 - 2, cz0 + 2, cz1 - 2, cy1 - 6
    p.box((i0, floor - 1, j0), (i1, floor, j1), {'up': face(P, 'inside')})
    p.box((i0, floor, j0 - 1), (i1, cy1, j0), {'south': face(P, 'inside')})
    p.box((i0, floor, j1), (i1, cy1, j1 + 1), {'north': face(P, 'inside')})
    p.box((i0 - 1, floor, j0), (i0, cy1, j1), {'east': face(P, 'inside')})
    p.box((i1, floor, j0), (i1 + 1, cy1, j1), {'west': face(P, 'inside')})
    p.box(*WHEEL_MOTOR, {'north': face(P, 'motor_end'), 'south': face(P, 'motor_end'),
                         'east': face(P, 'motor_side'), 'up': face(P, 'motor_side')})
    # the separator: its two yokes, its coils facing the gap, the bridge over it, and the tube through it
    for frm, to in SEPARATOR_YOKES:
        p.box(frm, to, {'north': face(P, 'yoke_end'), 'south': face(P, 'yoke_end'), 'west': face(P, 'yoke_side'),
                        'east': face(P, 'yoke_side'), 'up': face(P, 'yoke_top')})
    for frm, to in SEPARATOR_COILS:
        p.box(frm, to, {'north': face(P, 'coil_end'), 'south': face(P, 'coil_end'), 'west': face(P, 'coil_face'),
                        'east': face(P, 'coil_face'), 'up': face(P, 'coil_end')})
    p.box(*SEPARATOR_BRIDGE, {'north': face(P, 'bridge_end'), 'south': face(P, 'bridge_end'),
                              'up': face(P, 'bridge_top'), 'down': face(P, 'bridge_top')})
    p.box(*SEPARATOR_TUBE, {'west': face(P, 'tube_v'), 'east': face(P, 'tube_v'), 'up': face(P, 'tube'),
                            'down': face(P, 'tube')})
    # the trap port
    p.box(*TRAP_PORT, {'north': face(P, 'port_front', cull=None), 'west': face(P, 'port_side'),
                       'east': face(P, 'port_side'), 'up': face(P, 'port_top'), 'south': face(P, 'port_side')})
    return p


def whole(parts):
    """A multiblock's elements back in whole pixels across it, every part's together (for an icon)."""
    out = []
    for part, elements in parts.parts.items():
        cx, cz, cy = part % parts.size, part // parts.size % parts.size, part // (parts.size * parts.size)
        for e in elements:
            e = dict(e)
            e['from'] = [r4(e['from'][0] + 16 * cx), r4(e['from'][1] + 16 * cy), r4(e['from'][2] + 16 * cz)]
            e['to'] = [r4(e['to'][0] + 16 * cx), r4(e['to'][1] + 16 * cy), r4(e['to'][2] + 16 * cz)]
            if 'rotation' in e:
                o = e['rotation']['origin']
                e['rotation'] = dict(e['rotation'], origin=[r4(o[0] + 16 * cx), r4(o[1] + 16 * cy), r4(o[2] + 16 * cz)])
            out.append(e)
    return out
