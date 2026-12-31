"""The shapes of the crystal pockets' crystals (0.170.0): eight minerals' and rock crystal's, in clusters of three sizes,
loose pieces and showpieces, each with the habit of the real one. art_pockets.py draws the sheets they take their pixels
from, gen_pockets.py writes them out.

A crystal is built of boxes, as everything else in the game is: a prism with a point, an edge or a flat end on it, straight
or leaning (the game turns a box about one axis by 22.5 or 45 degrees). All are built standing on the floor of their
block, y 0; block states turn them onto walls and roofs.

  stibnite        long thin swords in a spray (Ichinokawa, Japan)
  calaverite      short blades grooved along their length, on purple fluorite (Cripple Creek, Colorado)
  celestine       stout blades with a chisel edge (Crystal Cave, Ohio)
  barite          roses of thin plates (Noble, Oklahoma)
  native bismuth  feathers of metal (Schneeberg, Saxony)
  wolframite      broad blades with an edge (Panasqueira, Portugal)
  molybdenite     six-sided leaves, one on another, turned every way (Kingsgate, New South Wales)
  arsenopyrite    stubby prisms, diamond-shaped in section (Freiberg, Saxony)
  rock crystal    six-sided points of quartz: the company most of the others keep
"""
import random

import art_pockets as A

U = 16 / A.S  # a pixel of a sheet in a face's uv


class Shape:
    """A model's boxes, and which sheets they use."""

    def __init__(self, mineral):
        self.mineral = mineral
        self.elements = []
        self.sheets = {}

    def tex(self, mineral, which):
        key = {'small': '', 'big': '_big'}[which]
        name = ('crystal' if mineral == self.mineral else mineral) + key
        self.sheets[name] = f'esoterra_core:block/crystal/{mineral}{key}'
        return '#' + name

    def box(self, frm, to, down=0, turn=None, origin=None, mineral=None, dim=False, hidden=('down',)):
        """A box from frm to to. Its sides start `down` pixels from the tip on their strips. turn is (axis, angle) about
        origin. hidden are the sides that lie against another box or in the rock, and are left out."""
        mineral = mineral or self.mineral
        size = [t - f for f, t in zip(frm, to)]
        faces = {}
        for side in ('north', 'south', 'east', 'west'):
            across = size[0] if side in ('north', 'south') else size[2]
            w = max(1, min(8, round(across)))
            w = w if w != 7 else 8
            which, x = A.strip(w, side in ('north', 'west') and not dim)
            y0 = min(down, A.S - 1)
            y1 = min(A.S, y0 + max(1, round(size[1])))
            faces[side] = {'uv': [x * U, y0 * U, (x + w) * U, y1 * U], 'texture': self.tex(mineral, which)}
        # the ends: the brightest pixels of the lit strip, or its foot
        w = max(1, min(5, round(min(size[0], size[2]))))
        which, x = A.strip(w, not dim)
        faces['up'] = {'uv': [x * U, 0, (x + w) * U, min(2, w) * U], 'texture': self.tex(mineral, which)}
        faces['down'] = {'uv': [x * U, 30 * U, (x + w) * U, 32 * U], 'texture': self.tex(mineral, which)}
        for side in hidden:
            del faces[side]
        el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces}
        if turn and turn[1]:
            el['rotation'] = {'origin': [round(v, 3) for v in origin], 'axis': turn[0], 'angle': turn[1]}
        self.elements.append(el)

    def prism(self, x, z, w, h, d=None, turn=None, tip='point', foot=-1, mineral=None):
        """A crystal w across and d deep standing at (x, z), its tip h up, leaning by turn about its foot."""
        d = d or w
        origin = (x, 0, z)
        steps = []  # (how much narrower, how tall), from the top down
        if tip == 'point':
            n = int((max(w, d) - 1) // 2) + (1 if max(w, d) % 2 == 0 else 0)
            steps = [(2 * k, 1) for k in range(n, 0, -1)]
        elif tip == 'steep':
            steps = [(2 * k, 2) for k in range(int((max(w, d)) // 2), 0, -1)]
        elif tip == 'edge':
            steps = [((0, 2 * k), 1) for k in range(int(d // 2), 0, -1)]
        elif tip == 'chisel':
            steps = [((2, 0), 1)] if w >= 4 else []
        top = h
        down = 0
        if tip == 'sword':  # cut off aslant, as a blade's end is: each step a pixel narrower from the same side
            for k in range(1, int(w)):
                tall = 2 if w > 2 else 1
                self.box((x - w / 2, top - tall, z - d / 2), (x - w / 2 + k, top, z + d / 2), down, turn, origin, mineral)
                top -= tall
                down += tall
        for less, tall in steps:
            lw, ld = less if isinstance(less, tuple) else (less, less)
            bw, bd = max(w - lw, .6), max(d - ld, .6)
            self.box((x - bw / 2, top - tall, z - bd / 2), (x + bw / 2, top, z + bd / 2), down, turn, origin, mineral)
            top -= tall
            down += tall
        self.box((x - w / 2, foot, z - d / 2), (x + w / 2, top, z + d / 2), down, turn, origin, mineral)

    def plate(self, x, y, z, r, turn=None, lie='flat', thick=1, mineral=None):
        """A six-sided (or eight-sided) leaf r pixels from its middle to its edge, lying flat, or standing on the x or the
        z axis, turned about its own middle."""
        origin = (x, y, z)
        t = thick / 2
        # six sides out of two boxes, or of three where it is big enough to show
        for a, b in ((r, r * .5), (r * .62, r)) if r < 5 or lie != 'flat' else ((r, r * .36), (r * .82, r * .7), (r * .56, r)):
            if lie == 'flat':
                frm, to = (x - a, y - t, z - b), (x + a, y + t, z + b)
            elif lie == 'x':  # standing, its face to the z axis
                frm, to = (x - a, y - b, z - t), (x + a, y + b, z + t)
            else:
                frm, to = (x - t, y - b, z - a), (x + t, y + b, z + a)
            self.leaf(frm, to, lie, turn, origin, mineral)
            t -= .03  # so that the two never share a plane

    def leaf(self, frm, to, lie, turn, origin, mineral=None):
        """A thin box whose broad faces are lit all over and whose edges catch the light."""
        mineral = mineral or self.mineral
        size = [b - a for a, b in zip(frm, to)]
        faces = {}
        broad = {'flat': ('up', 'down'), 'x': ('north', 'south'), 'z': ('west', 'east')}[lie]
        for side in ('up', 'down', 'north', 'south', 'east', 'west'):
            if side in broad:
                w = 8 if max(size) > 7 else 5
                which, x = A.strip(w, side in ('up', 'north', 'west'))
                n = min(14, max(2, round(max(size))))
                faces[side] = {'uv': [x * U, 2 * U, (x + w) * U, (2 + n) * U], 'texture': self.tex(mineral, which)}
            else:
                which, x = A.strip(1, side in ('up', 'north', 'west'))
                faces[side] = {'uv': [x * U, 4 * U, (x + 1) * U, 6 * U], 'texture': self.tex(mineral, which)}
        el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces}
        if turn and turn[1]:
            el['rotation'] = {'origin': [round(v, 3) for v in origin], 'axis': turn[0], 'angle': turn[1]}
        self.elements.append(el)

    def model(self):
        first = next(iter(self.sheets.values()))
        return {'parent': 'minecraft:block/block', 'ambientocclusion': False,
                'textures': dict({'particle': first}, **self.sheets), 'elements': self.elements}


def outward(dx, dz, angle):
    """The turn that leans a crystal standing dx, dz from the middle outward."""
    if abs(dx) < .6 and abs(dz) < .6:
        return None
    return ('z', -angle if dx > 0 else angle) if abs(dx) >= abs(dz) else ('x', angle if dz > 0 else -angle)


def spray(shape, rng, n, reach, heights, widths, lean=22.5, tip='point', depth=None, mineral=None, middle=True, at=(8, 8)):
    """n crystals round a middle one: the middle straight and tallest, the rest leaning out, shorter the farther out."""
    import math
    lo, hi = heights
    if middle:
        w = max(widths)
        shape.prism(at[0], at[1], w, hi, depth(w) if depth else None, None, tip, mineral=mineral)
    a0 = rng.uniform(0, 360)
    for k in range(n):
        a = math.radians(a0 + 360 * k / n + rng.uniform(-14, 14))
        r = reach * rng.uniform(.62, 1)
        dx, dz = r * math.cos(a), r * math.sin(a)
        w = rng.choice(widths)
        h = lo + (hi - lo) * rng.uniform(.25, .92) * (1 - .25 * r / max(reach, 1))
        shape.prism(at[0] + dx, at[1] + dz, w, round(h), depth(w) if depth else None, outward(dx, dz, lean), tip,
                    mineral=mineral)


# ================================================================================================ the habits

def rose(shape, x, y, z, r):
    """Barite's: plates standing out from a middle as petals do, the outer ones open widest."""
    for lean, out, share in ((45, .62, .95), (22.5, .3, .85)):
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            turn = ('z', -lean * dx) if dx else ('x', lean * dz)
            shape.plate(x + dx * r * out, y + r * (.1 if lean == 45 else .28), z + dz * r * out, r * share, turn,
                        'z' if dx else 'x', 1.2)
    shape.plate(x, y + r * .42, z, r * .6, ('y', 45), 'x', 1.2)


def feather(shape, x, z, h, turn, along, reach):
    """Native bismuth's: a rib with barbs to both sides, shorter toward its tip and its foot, their ends tarnished."""
    origin = (x, 0, z)
    shape.box((x - .5, -1, z - .5), (x + .5, h, z + .5), 0, turn, origin)
    n = 0
    for y in range(1, h - 1, 2):
        share = y / h
        length = max(1, round(reach * (1.25 * share + .35 if share < .4 else 1.35 * (1 - share) + .05)))
        for side in (-1, 1):
            yy = y + (0 if side > 0 else 1)
            a, b = (.5, .5 + length) if side > 0 else (-.5 - length, -.5)
            tip = (b - 1, b) if side > 0 else (a, a + 1)
            body = (a, b - 1) if side > 0 else (a + 1, b)
            ends = ('west', 'east') if along == 'x' else ('north', 'south')  # toward the rib, then away from it
            ends = ends if side > 0 else ends[::-1]
            for (p, q), tarnish in ((body, None), (tip, n)):
                if q - p <= 0:
                    continue
                frm = (x + p, yy, z - .45) if along == 'x' else (x - .45, yy, z + p)
                to = (x + q, yy + 1, z + .45) if along == 'x' else (x + .45, yy + 1, z + q)
                if tarnish is None:
                    shape.box(frm, to, 3, turn, origin, hidden=ends)
                else:
                    shape.dot(frm, to, min(3, int(4 * share)), turn, origin, hidden=ends[:1])
            n += 1


def dot(self, frm, to, which, turn, origin, hidden=()):
    """A pixel of tarnish: one of its four colours, all round."""
    u = (which % 4) * 4
    self.sheets['tarnish'] = 'esoterra_core:block/crystal/tarnish'
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to],
          'faces': {side: {'uv': [u, 0 if side in ('up', 'north', 'west') else 8, u + 4, 8 if side in ('up', 'north', 'west')
                                  else 16], 'texture': '#tarnish'}
                    for side in ('up', 'down', 'north', 'south', 'east', 'west') if side not in hidden}}
    if turn and turn[1]:
        el['rotation'] = {'origin': [round(v, 3) for v in origin], 'axis': turn[0], 'angle': turn[1]}
    self.elements.append(el)


Shape.dot = dot


def cubes(shape, rng, n, sizes, reach, mineral):
    """Little cubes strewn round the foot of a cluster."""
    import math
    for _ in range(n):
        a, r, s = rng.uniform(0, 2 * math.pi), reach * rng.uniform(.5, 1), rng.choice(sizes)
        x, z = 8 + r * math.cos(a), 8 + r * math.sin(a)
        shape.box((x - s / 2, 0, z - s / 2), (x + s / 2, s, z + s / 2), 0, ('y', rng.choice((0, 22.5, 45))), (x, 0, z), mineral)


def cluster(mineral, size, look):
    """A cluster of a mineral's crystals: size 1 a crust of small ones, 2 a fair cluster, 3 the big ones of a pocket's
    heart, which stand well out of their block."""
    rng = random.Random(f'{mineral}/{size}/{look}')
    s = Shape(mineral)
    if mineral == 'stibnite':
        if size == 1:
            spray(s, rng, 7, 6, (3, 7), (1, 1, 2), tip='flat')
        elif size == 2:
            spray(s, rng, 9, 5.5, (6, 15), (1, 2, 2), tip='sword')
        else:
            spray(s, rng, 8, 5.5, (12, 28), (2, 2, 3), tip='sword')
            spray(s, rng, 7, 7, (4, 10), (1, 2), tip='flat', middle=False)
    elif mineral == 'calaverite':
        if size == 1:
            spray(s, rng, 7, 6, (2, 5), (2, 2, 3), depth=lambda w: 1, tip='flat')
            cubes(s, rng, 3, (2,), 6, 'fluorite')
        elif size == 2:
            spray(s, rng, 8, 6, (4, 9), (3, 3, 4), depth=lambda w: 1.5, tip='chisel')
            cubes(s, rng, 4, (2, 3), 6.5, 'fluorite')
        else:
            spray(s, rng, 6, 4.5, (8, 17), (4, 5), depth=lambda w: 2, tip='chisel')
            spray(s, rng, 6, 7, (3, 7), (2, 3), depth=lambda w: 1, tip='flat', middle=False)
            cubes(s, rng, 5, (3, 4), 7, 'fluorite')
    elif mineral == 'celestine':
        if size == 1:
            spray(s, rng, 6, 5.5, (3, 6), (2, 3), depth=lambda w: 2, tip='flat')
        elif size == 2:
            spray(s, rng, 6, 5, (5, 11), (3, 4), depth=lambda w: 3, tip='edge')
        else:
            spray(s, rng, 5, 5, (10, 20), (4, 5, 6), depth=lambda w: 4, tip='edge')
            spray(s, rng, 6, 7, (3, 7), (2, 3), depth=lambda w: 2, tip='flat', middle=False)
    elif mineral == 'barite':
        if size == 1:
            for x, z, r in ((5, 6, 3), (11, 10, 3.4), (10.5, 4, 2)):
                rose(s, x + rng.uniform(-1, 1), r * .5, z + rng.uniform(-1, 1), r)
        elif size == 2:
            rose(s, 7 + rng.uniform(-1, 1), 3, 8 + rng.uniform(-1, 1), 5.4)
            rose(s, 13, 1.4, rng.choice((3, 13)), 2.6)
        else:
            rose(s, 8, 5, 8, 8.6)
            rose(s, rng.choice((1, 15)), 2, rng.choice((1.5, 14.5)), 3.6)
    elif mineral == 'native_bismuth':
        for k, (n, lo, hi, reach) in enumerate({1: [(4, 4, 7, 2)], 2: [(4, 8, 12, 3)], 3: [(4, 13, 22, 5), (3, 6, 9, 3)]}[size]):
            a0 = rng.uniform(0, 6.28)
            for i in range(n):
                import math
                a = a0 + 6.28 * i / n
                r = 0 if i == 0 and k == 0 else 4.5 + k * 1.5
                dx, dz = r * math.cos(a), r * math.sin(a)
                turn = outward(dx, dz, 22.5)
                along = rng.choice('xz') if turn is None else ('z' if turn[0] == 'z' else 'x')
                feather(s, 8 + dx, 8 + dz, hi if r == 0 else rng.randint(lo, hi - 1), turn, along, reach)
    elif mineral == 'wolframite':
        if size == 1:
            spray(s, rng, 5, 5.5, (3, 6), (2, 3), depth=lambda w: 1, tip='flat')
            spray(s, rng, 3, 6, (2, 4), (2,), mineral='rock_crystal', middle=False)
        elif size == 2:
            spray(s, rng, 4, 4.5, (6, 12), (4, 5), depth=lambda w: 2, tip='chisel')
            spray(s, rng, 5, 6.5, (3, 8), (2, 3), mineral='rock_crystal', middle=False)
        else:
            spray(s, rng, 3, 4.5, (12, 22), (5, 6), depth=lambda w: 3, tip='chisel')
            spray(s, rng, 5, 7, (6, 15), (3, 4), mineral='rock_crystal', middle=False)
    elif mineral == 'molybdenite':
        leaves(s, rng, size)
    elif mineral == 'arsenopyrite':
        for n, reach, lo, hi, widths in {1: [(5, 5.5, 2, 5, (2, 3))], 2: [(5, 5, 4, 10, (3, 4))],
                                         3: [(4, 5, 8, 17, (5, 6)), (5, 7, 3, 7, (3,))]}[size]:
            diamonds(s, rng, n, reach, lo, hi, widths)
    else:
        if size == 1:
            spray(s, rng, 6, 6, (3, 6), (2, 2, 3))
        elif size == 2:
            spray(s, rng, 6, 5.5, (6, 13), (3, 3, 4))
        else:
            spray(s, rng, 4, 5, (12, 26), (5, 5, 6))
            spray(s, rng, 5, 7.2, (4, 9), (2, 3), middle=False)
    return s


def leaves(s, rng, size):
    """Molybdenite's: books of six-sided leaves, some lying open and some on edge, among points of quartz."""
    import math
    r, out = {1: (2.6, 4.4), 2: (4.8, 4), 3: (7, 5)}[size]
    a0 = rng.choice((0, 1.57, 3.14, 4.71)) + rng.uniform(-.3, .3)
    for k in range(3 if size == 1 else 2):
        a = a0 + 6.28 * k / (3 if size == 1 else 2) + (.5 if k else 0)
        dx, dz = out * math.cos(a), out * math.sin(a)
        turn = outward(dx, dz, 45 if k % 2 == 0 else 22.5)
        rr = r * (1, .82, .78)[k]
        for n in range(2):  # the leaves of one book, the upper a little smaller
            s.plate(8 + dx, rr * (.62 if k % 2 == 0 else .4) + n * 1.3, 8 + dz, rr * (1 - .16 * n), turn, 'flat', 1)
    if size > 1:
        s.plate(8 - math.cos(a0) * 1.5, r * .9, 8 - math.sin(a0) * 1.5, r * .92, ('y', rng.choice((-45, 45))), 'x', 1.2)
    for k in range({1: 2, 2: 3, 3: 4}[size]):  # the quartz stands clear of them
        a = a0 + 1.57 + 6.28 * k / {1: 2, 2: 3, 3: 4}[size]
        dx, dz = 6.4 * math.cos(a), 6.4 * math.sin(a)
        lo, hi = {1: (2, 4), 2: (4, 9), 3: (8, 17)}[size]
        s.prism(8 + dx, 8 + dz, {1: 2, 2: 3, 3: 4}[size], rng.randint(lo, hi), turn=outward(dx, dz, 22.5), mineral='rock_crystal')


def diamonds(s, rng, n, reach, lo, hi, widths):
    """Arsenopyrite's: prisms turned an eighth, a roof's edge on each, some of them leaning (those stand square)."""
    import math
    a0 = rng.uniform(0, 6.28)
    s.prism(8, 8, max(widths), hi, turn=('y', 45), tip='edge')
    for k in range(n):
        a = a0 + 6.28 * k / n
        dx, dz = reach * math.cos(a), reach * math.sin(a)
        turn = ('y', 45) if k % 2 else outward(dx, dz, 22.5)
        s.prism(8 + dx, 8 + dz, rng.choice(widths), rng.randint(lo, max(lo + 1, int(hi * .8))), turn=turn, tip='edge')


# ================================================================================================ loose pieces

# where the pieces lie, one to three to a block, and the box round each: x, z
SPOTS = {1: ((8, 8),), 2: ((5, 6), (11, 11)), 3: ((4, 5), (12, 6), (8, 12))}


def lying(self, x, z, w, length, along, turn=0, y=0, mineral=None):
    """A crystal lying on the ground, its tip toward the end of the axis it lies along, turned about the upright."""
    mineral = mineral or self.mineral
    origin = (x, 0, z)
    for part, (wide, a, b) in enumerate(((w, -length / 2, length / 2 - (1 if w > 1 else 0)),
                                         (w - 1, length / 2 - 1, length / 2))):
        if wide <= 0 or part and w <= 1:
            continue
        lo, hi = y + (w - wide) / 2, y + (w - wide) / 2 + wide
        frm = (x + a, lo, z - wide / 2) if along == 'x' else (x - wide / 2, lo, z + a)
        to = (x + b, hi, z + wide / 2) if along == 'x' else (x + wide / 2, hi, z + b)
        faces = {}
        n = max(1, round(b - a))
        for side in ('up', 'down', 'north', 'south', 'east', 'west'):
            end = side in (('east', 'west') if along == 'x' else ('north', 'south'))
            cw = max(1, min(5, round(wide)))
            which, x0 = A.strip(cw, side in ('up', 'north', 'west'))
            v = 0 if part else 1
            faces[side] = {'uv': [x0 * U, v * U, (x0 + cw) * U, (v + (cw if end else n)) * U], 'texture': self.tex(mineral, which)}
            if not end and (along == 'x' or side in ('east', 'west')):
                faces[side]['rotation'] = 90
        el = {'from': [round(q, 3) for q in frm], 'to': [round(q, 3) for q in to], 'faces': faces}
        if turn:
            el['rotation'] = {'origin': [round(q, 3) for q in origin], 'axis': 'y', 'angle': turn}
        self.elements.append(el)


Shape.lying = lying


def loose(mineral, count):
    """Pieces of a mineral lying where the weather left them."""
    rng = random.Random(f'loose/{mineral}/{count}')
    s = Shape(mineral)
    for k, (x, z) in enumerate(SPOTS[count]):
        turn, along = rng.choice((-22.5, 0, 22.5, 45)), rng.choice('xz')
        if mineral == 'barite':
            rose(s, x, 1.1, z, 3)
        elif mineral == 'molybdenite':
            for n, r in enumerate((3.1, 2.7)):
                s.plate(x + n * .4, 1.4 + n * 1.1, z, r, (rng.choice('xz'), 22.5) if n == 0 else None, 'flat', 1)
        elif mineral == 'native_bismuth':
            s.lying(x, z, 1, 7, along, turn)
            for d in (-2, 0, 2):
                ox, oz = (d, 0) if along == 'x' else (0, d)
                s.barb(x, z, ox, oz, along, turn, 1.6 if d else 2.4)
        else:
            w, l = {'stibnite': (2, 8), 'calaverite': (2, 5), 'celestine': (3, 6), 'wolframite': (3, 6),
                    'arsenopyrite': (3, 5)}[mineral]
            s.lying(x, z, w, l - (k and 1), along, turn)
            s.lying(x + (1.6 if along == 'z' else .5), z + (1.6 if along == 'x' else .5), max(1, w - 1), l - 2,
                    'x' if along == 'z' else 'z', -turn if turn else 22.5)
    return s


def barb(self, x, z, ox, oz, along, turn, reach):
    origin = (x, 0, z)
    frm = (x + ox - .5, .2, z - reach) if along == 'x' else (x - reach, .2, z + oz - .5)
    to = (x + ox + .5, .9, z + reach) if along == 'x' else (x + reach, .9, z + oz + .5)
    self.dot(frm, to, {-2: 0, 0: 2, 2: 1}[int(ox or oz)], ('y', turn), origin)


Shape.barb = barb


# ================================================================================================ showpieces

def rock(self, frm, to, texture):
    """A box of the rock a showpiece stands on, its faces cut from the rock's own texture."""
    self.sheets['rock'] = texture
    x0, y0, z0 = frm
    x1, y1, z1 = to
    c = lambda v: max(0, min(16, v))
    faces = {'up': [c(x0), c(z0), c(x1), c(z1)], 'down': [c(x0), c(z0), c(x1), c(z1)],
             'north': [c(16 - x1), c(16 - y1), c(16 - x0), c(16 - y0)], 'south': [c(x0), c(16 - y1), c(x1), c(16 - y0)],
             'west': [c(z0), c(16 - y1), c(z1), c(16 - y0)], 'east': [c(16 - z1), c(16 - y1), c(16 - z0), c(16 - y0)]}
    self.elements.append({'from': list(frm), 'to': list(to), 'faces': {
        side: {'uv': uv, 'texture': '#rock'} for side, uv in faces.items()}})


Shape.rock = rock

QUARTZ, LIMESTONE = 'esoterra_core:block/vein_quartz', 'create:block/palettes/stone_types/limestone'
RED_SANDSTONE, TUFF = 'minecraft:block/red_sandstone_top', 'minecraft:block/tuff'


def showpiece(mineral):
    """The finest thing in a pocket: its mineral's best crystals on a piece of the rock they grew from, whole."""
    s = Shape(mineral)
    base = {'celestine': LIMESTONE, 'barite': RED_SANDSTONE, 'calaverite': TUFF}.get(mineral, QUARTZ)
    s.rock((1, 0, 2), (15, 2, 14), base)
    s.rock((2, 0, 1), (14, 2, 15), base)
    s.rock((3, 2, 4), (13, 3.5, 12), base)
    q = 'rock_crystal'
    p = s.prism
    if mineral == 'stibnite':
        for x, z, w, h, turn in ((8, 8, 3, 30, None), (6, 9.5, 2, 26, ('z', 22.5)), (10.5, 7, 3, 25, ('z', -22.5)),
                                 (8.5, 11, 2, 22, ('x', 22.5)), (7, 5, 2, 24, ('x', -22.5)), (11, 10.5, 2, 15, None),
                                 (5, 6, 2, 13, None), (12, 5, 1, 11, ('z', -22.5)), (4, 11, 1, 10, ('z', 22.5)),
                                 (9.5, 13, 1, 9, ('x', 22.5))):
            p(x, z, w, h, turn=turn, tip='sword', foot=1)
    elif mineral == 'calaverite':
        for x, z, w, d, h, turn in ((8, 8, 6, 2, 21, None), (5, 8, 5, 2, 18, ('z', 22.5)), (11, 8, 5, 2, 18, ('z', -22.5)),
                                    (8, 11, 5, 2, 15, ('x', 22.5)), (8, 5, 5, 2, 15, ('x', -22.5)), (4.5, 11, 3, 1, 9, ('z', 22.5)),
                                    (12, 5, 3, 1, 9, ('z', -22.5))):
            p(x, z, w, h, d, turn, 'chisel', 1)
        for x, z, c in ((3.5, 5, 4), (12.5, 11, 4), (10, 13, 3), (5, 13, 3), (13, 7.5, 2), (6, 3, 3)):
            s.box((x - c / 2, 2, z - c / 2), (x + c / 2, 2 + c, z + c / 2), 0, None, None, 'fluorite')
    elif mineral == 'celestine':
        for x, z, w, d, h, turn in ((8, 8, 6, 5, 24, None), (4.5, 8, 5, 4, 20, ('z', 22.5)), (11.5, 7.5, 6, 4, 19, ('z', -22.5)),
                                    (8, 11.5, 5, 4, 15, ('x', 22.5)), (8, 4.5, 5, 4, 17, ('x', -22.5)), (12.5, 12, 3, 3, 8, None),
                                    (3.5, 12.5, 3, 2, 7, None), (3.5, 4, 3, 3, 9, None), (13, 3.5, 2, 2, 6, None)):
            p(x, z, w, h, d, turn, 'edge' if d > 2 else 'flat', 1)
    elif mineral == 'barite':
        rose(s, 8, 11, 8, 10)
        rose(s, 13.5, 4.5, 3, 3.6)
        rose(s, 2.5, 4, 13, 3)
    elif mineral == 'native_bismuth':
        for x, z, h, turn, along, reach in ((8, 8, 30, None, 'x', 7), (5, 10, 22, ('z', 22.5), 'z', 5), (11, 6, 23, ('z', -22.5), 'z', 5),
                                            (9, 11.5, 14, ('x', 22.5), 'x', 4), (6, 4.5, 15, ('x', -22.5), 'x', 4)):
            feather(s, x, z, h, turn, along, reach)
    elif mineral == 'wolframite':
        for x, z, w, d, h, turn in ((7, 8, 6, 3, 27, ('z', 22.5)), (10, 7, 6, 3, 21, ('z', -22.5)), (9, 11, 5, 2, 13, ('x', 22.5)),
                                    (6, 5, 4, 2, 11, ('x', -22.5))):
            p(x, z, w, h, d, turn, 'chisel', 1)
        for x, z, w, h, turn in ((8, 6, 5, 23, None), (12, 11, 4, 14, ('z', -22.5)), (4, 10.5, 4, 12, ('z', 22.5)),
                                 (12.5, 4, 3, 10, None), (3.5, 5, 3, 8, None), (6.5, 13, 3, 9, ('x', 22.5))):
            p(x, z, w, h, turn=turn, foot=1, mineral=q)
    elif mineral == 'molybdenite':
        for k in range(3):  # the great book, standing open to the front
            s.plate(8 - k * .1, 12, 8.5 + k * 1.4, 9 - k * 1.2, ('y', 0), 'x', 1.2)
        for x, y, z, r, turn in ((3.5, 6, 11, 5, ('z', 45)), (12.5, 6.5, 11, 5.4, ('z', -45)), (8, 4.6, 13, 4, ('x', 22.5))):
            for n in range(2):
                s.plate(x, y + n * 1.3, z, r - n * .8, turn, 'flat', 1)
        for x, z, w, h, turn in ((8, 5, 5, 25, None), (12, 5, 4, 17, ('z', -22.5)), (4, 5, 4, 15, ('z', 22.5)), (13, 9, 2, 8, None),
                                 (3, 8.5, 2, 7, None)):
            p(x, z, w, h, turn=turn, foot=1, mineral=q)
    elif mineral == 'arsenopyrite':
        for x, z, w, h, turn in ((8, 8, 8, 21, ('y', 45)), (3.8, 9, 5, 14, ('y', 45)), (12, 6, 6, 15, ('y', 45)), (9, 12.5, 4, 10, ('y', 45)),
                                 (6, 3.6, 4, 11, ('y', 45)), (11.5, 9.5, 5, 17, ('z', -22.5)), (5.5, 6.5, 5, 18, ('z', 22.5))):
            p(x, z, w, h, turn=turn, tip='edge', foot=1)
        for x, z, h in ((13, 12.5, 6), (3, 4, 5)):
            p(x, z, 3, h, foot=1, mineral=q)
    return s
