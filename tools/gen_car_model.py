"""
The off-roader's look (0.48.0; reworked in 0.50.1 to Taran's "make it look more fun, make the wheels bigger, and make
the front pixel art", and wheels "big enough that it doesn't look jarring for cars to roll up blocky hills"): its parts
built from boxes and prisms in metres, every face packed into one texture at 16 texels a metre (a block's), and written
as models/entity/offroader.json for CarModel.java to read and OffRoaderRenderer.java to place. gen_car.py calls run().

Frames, as in the Java: x to the car's left, y up from its centre of mass (1.40 m over flat ground at rest), z forward.
The body's parts are in that frame; a seat's is its cushion's top middle at the rider's hips; a wheel's its hub, the
axle along x with the outer face to +x; an axle's its middle, along x; a spring and a damper stand a metre tall from
their foot (the renderer stretches them); the steering wheel's rim lies in its own x-y plane round its hub.

The look is an original lifted, open-topped four-by-four on tyres two blocks tall, set wide and bare (no fenders since
0.51.1) outside a flat-sided tub: a flat hood, a fold-down-style windscreen with a bar of lamps on top, a tube roll
cage, a step between the tyres, red coil springs and yellow dampers on solid axles. Its front is pixel art in relief
(Picture and relief(): one texel a pixel, each pixel standing out by its kind's depth): round lamps in chrome rings
either side of a slatted grille, amber lamps under them, and a steel bumper with a winch and tow hooks.

Since 0.52.0 (Taran's "improve its looks and give a few different options. Don't worry about making it look like a
Jeep") a body comes in four looks, each its own item: the open-top above; a desert racer (a striped wedge nose over a
low radiator, a raked windscreen, a cage under a roof with a light bar, a wing); an expedition truck (a glass cab under
a cream roof and a loaded rack, a snorkel, a bull bar, a ladder); and a Create-style rover (brass and andesite casing
round a plank deck, a striped awning on brass poles, a cog on the hood, a copper tank and stack). A look's own parts
carry its name (body_racer); CarModel.part() draws the plain part wherever a look has none. Dye paints the racer's
and the truck's bodywork and the rover's awning.
"""
import json
import math

from PIL import Image

PX = 16  # texels a metre
TINT, HEADLIGHT, BRAKE, REVERSE, GLASS = 1, 2, 4, 8, 16

# the car's sizes, as in CarSpec.java and OffRoader.java
HALF_TRACK = 1.17
FRONT_AXLE, REAR_AXLE = 1.175, -1.325
WHEEL_R, WHEEL_W = 1.0, 0.60
RIM_R = 0.52  # the rim's edge, inside the tyre's sidewall
WHEEL_SIDES = 20
SEAT_Y = 0.22
SEATS = [(0.40, SEAT_Y, -0.20), (-0.40, SEAT_Y, -0.20), (0.40, SEAT_Y, -1.25), (-0.40, SEAT_Y, -1.25)]


# ------------------------------------------------------------------------------------------------ vectors

def add(a, b):
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def mul(a, k):
    return (a[0] * k, a[1] * k, a[2] * k)


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def norm(a):
    length = math.sqrt(dot(a, a))
    return mul(a, 1 / length) if length > 1e-12 else a


def rotate(p, axis, degrees, pivot=(0, 0, 0)):
    """p turned about an axis ('x', 'y' or 'z') through pivot, right-handed."""
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    x, y, z = sub(p, pivot)
    if axis == 'x':
        y, z = y * c - z * s, y * s + z * c
    elif axis == 'y':
        z, x = z * c - x * s, z * s + x * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return add((x, y, z), pivot)


# ------------------------------------------------------------------------------------------------ meshes

class Mesh:
    """A part's quads, each with the texture it asks for: (material, kind, width, height) in texels."""

    def __init__(self):
        self.quads = []

    def quad(self, corners, normal, request, uvs, flags=0):
        """corners top-left, bottom-left, bottom-right, top-right as seen from outside; uvs as fractions of the
        region asked for, in the same order."""
        self.quads.append((corners, normal, request, uvs, flags))

    def face(self, centre, right, up, w, h, material, flags=0, kind='side'):
        """A rectangle w by h metres, its outside facing right x up."""
        normal = norm(cross(right, up))
        r, u = mul(right, w / 2), mul(up, h / 2)
        corners = [add(sub(centre, r), u), sub(sub(centre, r), u), sub(add(centre, r), u), add(add(centre, r), u)]
        request = (material, kind, max(1, round(w * PX)), max(1, round(h * PX)))
        self.quad(corners, normal, request, [(0, 0), (0, 1), (1, 1), (1, 0)], flags)

    def box(self, lo, hi, material, flags=0, turn=None, skip='', top=None, sides=None, ends=None, bottom=None,
            face_flags=None):
        """An axis-aligned box from lo to hi, turned by turn = (axis, degrees, pivot) if given. Faces named in skip
        ('n'orth = -z ... no: 'f'ront +z, 'b'ack -z, 'l'eft +x, 'r'ight -x, 'u'p, 'd'own) are left out; top, sides,
        ends and bottom give those faces other materials; face_flags maps a face letter to its own flags."""
        x0, y0, z0 = lo
        x1, y1, z1 = hi
        cx, cy, cz = (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2
        w, h, d = x1 - x0, y1 - y0, z1 - z0
        faces = {
            'f': ((cx, cy, z1), (1, 0, 0), (0, 1, 0), w, h, ends, 'side'),
            'b': ((cx, cy, z0), (-1, 0, 0), (0, 1, 0), w, h, ends, 'side'),
            'l': ((x1, cy, cz), (0, 0, -1), (0, 1, 0), d, h, sides, 'side'),
            'r': ((x0, cy, cz), (0, 0, 1), (0, 1, 0), d, h, sides, 'side'),
            'u': ((cx, y1, cz), (-1, 0, 0), (0, 0, 1), w, d, top, 'top'),
            'd': ((cx, y0, cz), (1, 0, 0), (0, 0, 1), w, d, bottom, 'bottom'),
        }
        for key, (centre, right, up, fw, fh, mat, kind) in faces.items():
            if key in skip:
                continue
            if turn:
                axis, degrees, pivot = turn
                centre = rotate(centre, axis, degrees, pivot)
                right = rotate(right, axis, degrees)
                up = rotate(up, axis, degrees)
            f = flags if face_flags is None or key not in face_flags else face_flags[key]
            self.face(centre, right, up, fw, fh, mat or material, f, kind)

    def prism(self, centre, axis, radius, length, segments, material, cap=None, flags=0, cap_flags=None, phase=0.5,
              caps='both', side_kind='side'):
        """A round bar of `segments` sides along an axis ('x', 'y' or 'z'), capped with discs of `cap` (a material
        drawn as a disc, its picture stretched over the cap)."""
        a, b, c = {'x': ((0, 1, 0), (0, 0, 1), (1, 0, 0)), 'y': ((0, 0, 1), (1, 0, 0), (0, 1, 0)),
                   'z': ((1, 0, 0), (0, 1, 0), (0, 0, 1))}[axis]
        half = mul(c, length / 2)
        ring = []
        for i in range(segments):
            t = 2 * math.pi * (i + phase) / segments
            ring.append((math.cos(t), math.sin(t)))
        side = 2 * radius * math.sin(math.pi / segments)
        for i in range(segments):
            (c0, s0), (c1, s1) = ring[i], ring[(i + 1) % segments]
            p0 = add(centre, add(mul(a, radius * c0), mul(b, radius * s0)))
            p1 = add(centre, add(mul(a, radius * c1), mul(b, radius * s1)))
            mid = norm(add(mul(a, c0 + c1), mul(b, s0 + s1)))
            # seen from outside, the far end at the top
            corners = [add(p1, half), sub(p1, half), sub(p0, half), add(p0, half)]
            normal = mid
            # make sure it winds outward
            if dot(cross(sub(corners[1], corners[0]), sub(corners[2], corners[1])), normal) < 0:
                corners = [add(p0, half), sub(p0, half), sub(p1, half), add(p1, half)]
            request = (material, side_kind, max(1, round(side * PX)), max(1, round(length * PX)))
            self.quad(corners, normal, request, [(0, 0), (0, 1), (1, 1), (1, 0)], flags)
        if cap is None:
            return
        size = max(2, round(2 * radius * PX))
        for end, sign in (('far', 1), ('near', -1)):
            if caps != 'both' and caps != end:
                continue
            centre_end = add(centre, mul(half, sign))
            normal = mul(c, sign)
            for i in range(segments):
                (c0, s0), (c1, s1) = ring[i], ring[(i + 1) % segments]
                p0 = add(centre_end, add(mul(a, radius * c0), mul(b, radius * s0)))
                p1 = add(centre_end, add(mul(a, radius * c1), mul(b, radius * s1)))
                corners = [centre_end, p0, p1, centre_end]
                uvs = [(0.5, 0.5), (0.5 + c0 / 2, 0.5 - s0 / 2), (0.5 + c1 / 2, 0.5 - s1 / 2), (0.5, 0.5)]
                if dot(cross(sub(p0, centre_end), sub(p1, centre_end)), normal) < 0:
                    corners = [centre_end, p1, p0, centre_end]
                    uvs = [uvs[0], uvs[2], uvs[1], uvs[3]]
                f = flags if cap_flags is None else cap_flags
                self.quad(corners, normal, (cap, 'disc', size, size), uvs, f)

    def ring(self, centre, axis, inner, outer, segments, material, flags=0, phase=0.5, facing=1, disc_radius=None):
        """A flat ring (an annulus) facing along +axis (or -axis), its picture taken from a disc of disc_radius."""
        a, b, c = {'x': ((0, 1, 0), (0, 0, 1), (1, 0, 0)), 'y': ((0, 0, 1), (1, 0, 0), (0, 1, 0)),
                   'z': ((1, 0, 0), (0, 1, 0), (0, 0, 1))}[axis]
        normal = mul(c, facing)
        disc = disc_radius or outer
        size = max(2, round(2 * disc * PX))
        for i in range(segments):
            t0 = 2 * math.pi * (i + phase) / segments
            t1 = 2 * math.pi * (i + 1 + phase) / segments
            pts = []
            uvs = []
            for r, t in ((outer, t0), (inner, t0), (inner, t1), (outer, t1)):
                pts.append(add(centre, add(mul(a, r * math.cos(t)), mul(b, r * math.sin(t)))))
                uvs.append((0.5 + r * math.cos(t) / disc / 2, 0.5 - r * math.sin(t) / disc / 2))
            if dot(cross(sub(pts[1], pts[0]), sub(pts[2], pts[1])), normal) < 0:
                pts = pts[::-1]
                uvs = uvs[::-1]
            self.quad(pts, normal, (material, 'disc', size, size), uvs, flags)

    def bar(self, a, b, thick, material, flags=0, up=(0, 1, 0)):
        """A square bar thick across from point a to point b."""
        axis = norm(sub(b, a))
        length = math.sqrt(dot(sub(b, a), sub(b, a)))
        side = norm(cross(up, axis)) if abs(dot(norm(up), axis)) < 0.99 else norm(cross((1, 0, 0), axis))
        top = norm(cross(axis, side))
        mid = mul(add(a, b), 0.5)
        for normal in (top, mul(top, -1), side, mul(side, -1)):
            self.face(add(mid, mul(normal, thick / 2)), cross(axis, normal), axis, thick, length, material, flags)
        for end, normal in ((b, axis), (a, mul(axis, -1))):
            self.face(end, cross(top, normal), top, thick, thick, material, flags)


# ------------------------------------------------------------------------------------------------ pictures in relief

PICTURES = {}


class Picture:
    """A pixel-art picture drawn a pixel at a time, one texel a pixel (a sixteenth of a metre, as a block's): rows of
    characters, the top first, each standing for a pixel's colour and its kind; ' ' and '.' are empty. A kind is
    (material its edges are drawn in, how many pixels it stands out, flags)."""

    def __init__(self, name, rows, pixels, kinds):
        self.name, self.rows, self.pixels, self.kinds = name, rows, pixels, kinds
        self.w, self.h = len(rows[0]), len(rows)
        for row in rows:
            assert len(row) == self.w, (name, row)
            for c in row:
                assert c in ' .' or c in pixels, (name, c)
        PICTURES[name] = self

    def kind(self, x, y):
        if not (0 <= x < self.w and 0 <= y < self.h) or self.rows[y][x] in ' .':
            return None
        return self.pixels[self.rows[y][x]][0]

    def draw(self):
        img = Image.new('RGBA', (self.w, self.h), (0, 0, 0, 0))
        for y, row in enumerate(self.rows):
            for x, c in enumerate(row):
                if c not in ' .':
                    img.putpixel((x, y), tuple(self.pixels[c][1]) + (255,))
        return img


def relief(m, pic, origin, right, up, back=2):
    """Builds a picture in relief: each pixel stands out of the plane through origin (the picture's bottom-left corner;
    right and up its unit axes, its outside right x up) by its kind's depth, in pixels, on a slab `back` pixels deep.
    A row's run of one kind is one box, its front showing the picture's own pixels and its edges, where what is beside
    them stands less far out, its kind's plain colour."""
    out = norm(cross(right, up))
    p = 1 / PX

    def at(x, y, d):
        return add(add(add(origin, mul(right, x * p)), mul(up, (pic.h - y) * p)), mul(out, d * p))

    def depth(x, y):
        k = pic.kind(x, y)
        return -back if k is None else pic.kinds[k][1]

    request = (pic.name, 'picture', pic.w, pic.h)
    for y in range(pic.h):
        x = 0
        while x < pic.w:
            k = pic.kind(x, y)
            if k is None:
                x += 1
                continue
            x1 = x
            while x1 < pic.w and pic.kind(x1, y) == k:
                x1 += 1
            material, d, flags = pic.kinds[k]
            m.quad([at(x, y, d), at(x, y + 1, d), at(x1, y + 1, d), at(x1, y, d)], out, request,
                   [(x / pic.w, y / pic.h), (x / pic.w, (y + 1) / pic.h), (x1 / pic.w, (y + 1) / pic.h),
                    (x1 / pic.w, y / pic.h)], flags)
            # its two ends
            for edge, beside, face_right in ((x, x - 1, out), (x1, x1, mul(out, -1))):
                nd = depth(beside, y)
                if nd < d:
                    m.face(at(edge, y + 0.5, (d + nd) / 2), face_right, up, (d - nd) * p, p, material, flags)
            # its top and its foot, pixel by pixel, merged where what is beside them is as deep
            for beside_y, face_up, kind in ((y - 1, mul(out, -1), 'top'), (y + 1, out, 'bottom')):
                i = x
                while i < x1:
                    nd = depth(i, beside_y)
                    j = i
                    while j < x1 and depth(j, beside_y) == nd:
                        j += 1
                    if nd < d:
                        edge_y = y if kind == 'top' else y + 1
                        m.face(at((i + j) / 2, edge_y, (d + nd) / 2), right, face_up, (j - i) * p, (d - nd) * p,
                               material, flags, kind)
                    i = j
            x = x1


# ------------------------------------------------------------------------------------------------ the parts

# the grille panel, seen from ahead: round lamps either side of a slatted grille, amber lamps under them
FACE = Picture('face', [
    'QQQQQQQQQQQQQQQQQQQQQQQQ',
    'PPPcCcPPPggggggPPPPcCcPP',
    'PPcHHLcPPBBBBBBPPPcHHLcP',
    'PcHHLLLcPggggggPPcHHLLLc',
    'PcHLLLLcPBBBBBBPPcHLLLLc',
    'PcLLLLlcPggggggPPcLLLLlc',
    'PPcLLlcPPBBBBBBPPPcLLlcP',
    'PPPkkkPPPggggggPPPPkkkPP',
    'PPPAaaPPPPPPPPPPPPPAaaPP',
    'pppppppppppppppppppppppp',
], {
    'P': ('paint', (232, 232, 232)), 'Q': ('paint', (244, 244, 244)), 'p': ('paint', (206, 206, 206)),
    'c': ('ring', (200, 202, 206)), 'C': ('ring', (226, 228, 232)), 'k': ('ring', (164, 166, 170)),
    'L': ('lamp', (236, 234, 220)), 'H': ('lamp', (255, 254, 244)), 'l': ('lamp', (216, 214, 200)),
    'B': ('bar', (188, 190, 194)), 'g': ('slot', (78, 80, 84)),
    'A': ('amber', (244, 182, 96)), 'a': ('amber', (230, 154, 58)),
}, {
    'paint': ('paint', 0, TINT), 'ring': ('chrome', 1, 0), 'lamp': ('lamp_head', 0.5, HEADLIGHT),
    'bar': ('chrome', 0, 0), 'slot': ('grille', -1, 0), 'amber': ('lamp_amber', 0.5, 0),
})

# the front bumper: a steel bar with a winch in its middle, its hook hanging, and a tow hook either side
BUMPER = Picture('bumper', [
    'TTTTTTTTTTWWWWWWTTTTTTTTTT',
    'SSSSSSSSSSWRRRRWSSSSSSSSSS',
    'SSSOOSSSSSWWKKWWSSSSSOOSSS',
    'ssssssssssssKKssssssssssss',
], {
    'S': ('steel', (112, 114, 118)), 'T': ('steel', (124, 126, 130)), 's': ('steel', (98, 100, 104)),
    'W': ('winch', (88, 90, 94)), 'R': ('rope', (198, 180, 142)), 'K': ('hook', (190, 66, 54)),
    'O': ('tow', (190, 66, 54)),
}, {
    'steel': ('bumper', 0, 0), 'winch': ('frame_dark', 1, 0), 'rope': ('rope', 1, 0), 'hook': ('tow', 2, 0),
    'tow': ('tow', 1, 0),
})

# the lamps along the roll cage's top
LIGHT_BAR = Picture('light_bar', [
    'fHLffHLffHLffHLf',
    'fLlffLlffLlffLlf',
], {
    'f': ('frame', (90, 92, 96)), 'H': ('lamp', (255, 254, 244)), 'L': ('lamp', (236, 234, 220)),
    'l': ('lamp', (216, 214, 200)),
}, {
    'frame': ('frame_dark', 0, 0), 'lamp': ('lamp_head', 0.5, HEADLIGHT),
})


def chassis():
    m = Mesh()
    # the ladder frame: two rails and their crossmembers
    for side in (1, -1):
        x0, x1 = sorted((side * 0.34, side * 0.42))
        m.box((x0, -0.10, -2.04), (x1, 0.04, 1.90), 'frame')
        # spring towers over each axle
        for z in (FRONT_AXLE, REAR_AXLE):
            tx0, tx1 = sorted((side * 0.42, side * 0.58))
            m.box((tx0, -0.04, z - 0.09), (tx1, 0.04, z + 0.09), 'frame')
            # the bump stop under it
            bx0, bx1 = sorted((side * 0.45, side * 0.55))
            m.box((bx0, -0.08, z - 0.04), (bx1, -0.04, z + 0.04), 'rubber')
    for z in (-1.98, -1.10, -0.30, 0.65, 1.80):
        m.box((-0.34, -0.08, z - 0.05), (0.34, 0.02, z + 0.05), 'frame')
    # the transfer case and its skid plate
    m.box((-0.22, -0.20, -0.42), (0.22, -0.04, 0.32), 'frame_dark')
    m.box((-0.30, -0.24, -0.50), (0.30, -0.20, 0.40), 'frame')
    # the fuel tank between the rails at the back
    m.box((-0.32, -0.20, -1.92), (0.32, 0.02, -1.42), 'tank')
    # the exhaust down the right rail, out under the back
    m.box((-0.31, -0.08, -2.10), (-0.25, -0.02, 0.70), 'exhaust')
    m.box((-0.35, -0.12, -1.70), (-0.21, 0.00, -1.20), 'exhaust')  # the silencer
    # bumpers, on the frame's ends: the front one with its winch and tow hooks drawn a pixel at a time
    relief(m, BUMPER, (-BUMPER.w / PX / 2, -0.1875, 2.0), (1, 0, 0), (0, 1, 0))
    m.box((-0.86, -0.08, -2.12), (0.86, 0.06, -2.04), 'bumper')
    for side in (1, -1):
        x0, x1 = sorted((side * 0.30, side * 0.38))
        m.box((x0, -0.05, -2.16), (x1, 0.03, -2.12), 'tow')
    # the steering box and the tie rod's arm
    m.box((0.30, -0.06, 1.46), (0.42, 0.06, 1.64), 'frame_dark')
    return m


def body():
    m = Mesh()
    p = 'paint'
    # the tub's floor
    m.box((-0.80, 0.04, -2.00), (0.80, 0.08, 0.40), 'floor', skip='d')
    for side in (1, -1):
        s = side

        def xs(a, b):
            return sorted((s * a, s * b))

        x0, x1 = xs(0.80, 0.86)
        # the side: a sill under the doorway and full height behind it; the tyres stand outside it
        m.box((x0, 0.04, -0.46), (x1, 0.30, 0.42), p, flags=TINT)
        m.box((x0, 0.04, -2.06), (x1, 0.66, -0.46), p, flags=TINT)
        # the cowl's side, ahead of the doorway
        m.box((x0, 0.04, 0.42), (x1, 0.70, 0.62), p, flags=TINT)
        # the engine bay's side, flat up to the hood and flush with the face; the tyres stand bare outside it, with no
        # fenders over them (0.51.1, Taran: "maybe it would look better without the rims over the tires")
        bx0, bx1 = xs(0.75, 0.86)
        m.box((bx0, 0.04, 0.62), (bx1, 0.6875, 1.875), p, flags=TINT)
        # a step up into the doorway, between the tyres
        sx0, sx1 = xs(0.86, 1.02)
        m.box((sx0, -0.02, -0.26), (sx1, 0.04, 0.12), 'frame')
        # a mirror on an arm off the windscreen's post
        arm = rotate((s * 0.80, 0.95, 0.57), 'x', -10, (0, 0.72, 0.56))
        m.bar(arm, (s * 0.92, arm[1], arm[2]), 0.025, 'frame')
        mx0, mx1 = xs(0.92, 1.00)
        m.box((mx0, arm[1] - 0.06, arm[2] - 0.03), (mx1, arm[1] + 0.06, arm[2] + 0.01), 'frame')
        # the tail lamp: red over white
        lx0, lx1 = xs(0.62, 0.76)
        m.box((lx0, 0.40, -2.075), (lx1, 0.58, -2.06), 'lamp_red', flags=BRAKE, skip='f')
        m.box((lx0, 0.32, -2.075), (lx1, 0.40, -2.06), 'lamp_white', flags=REVERSE, skip='f')
    # the tailgate
    m.box((-0.80, 0.04, -2.06), (0.80, 0.66, -2.00), p, flags=TINT)
    # the hood over the engine bay, standing on the fenders, and the cowl behind it
    face_back = 1.875 - 2 / PX
    m.box((-0.75, 0.44, 0.62), (0.75, 0.6875, face_back), p, flags=TINT, skip='f')
    m.box((-0.80, 0.62, 0.42), (0.80, 0.72, 0.62), p, flags=TINT)
    # the grille panel ahead of it, drawn a pixel at a time
    relief(m, FACE, (-FACE.w / PX / 2, 0.6875 - FACE.h / PX, 1.875), (1, 0, 0), (0, 1, 0))
    # the windscreen: its frame and glass, raked back about its foot
    rake = ('x', -10, (0, 0.72, 0.56))
    m.box((-0.80, 0.72, 0.54), (0.80, 0.78, 0.60), p, flags=TINT, turn=rake)
    m.box((-0.80, 1.20, 0.54), (0.80, 1.26, 0.60), p, flags=TINT, turn=rake)
    for side in (1, -1):
        x0, x1 = sorted((side * 0.74, side * 0.80))
        m.box((x0, 0.78, 0.54), (x1, 1.20, 0.60), p, flags=TINT, turn=rake)
    # one pane, not a box: looked through from the seat, two faces would cloud it twice
    m.box((-0.74, 0.78, 0.565), (0.74, 1.20, 0.575), 'glass', flags=GLASS, turn=rake, skip='blrud')
    # a bar of lamps on the windscreen's top, on two short legs
    bar_origin = rotate((-LIGHT_BAR.w / PX / 2, 1.30, 0.60), 'x', -10, (0, 0.72, 0.56))
    relief(m, LIGHT_BAR, bar_origin, (1, 0, 0), rotate((0, 1, 0), 'x', -10))
    for side in (1, -1):
        x0, x1 = sorted((side * 0.30, side * 0.36))
        m.box((x0, 1.26, 0.55), (x1, 1.30, 0.59), 'frame_dark', turn=rake)
    # the dashboard, with two dials before the driver
    m.box((-0.80, 0.46, 0.40), (0.80, 0.66, 0.54), 'dash')
    for x in (0.31, 0.49):
        m.prism((x, 0.58, 0.395), 'z', 0.05, 0.01, 8, 'dash', cap='dial', cap_flags=HEADLIGHT, caps='near')
    # the roll cage: a hoop behind the front seats and one at the back, joined along the top to the windscreen
    tube = 0.07
    for z in (-0.50, -1.94):
        for side in (1, -1):
            x = side * 0.76
            m.bar((x, 0.66, z), (x, 1.30, z), tube, 'tube')
        m.bar((-0.76 - tube / 2, 1.30, z), (0.76 + tube / 2, 1.30, z), tube, 'tube')
    for side in (1, -1):
        x = side * 0.76
        top = rotate((x, 1.23, 0.57), 'x', -10, (0, 0.72, 0.56))
        m.bar((x, 1.30, -1.94 - tube / 2), (x, 1.30, -0.50), tube, 'tube')
        m.bar((x, 1.30, -0.50), top, tube, 'tube')
    # a diagonal brace in the back hoop
    m.bar((-0.76, 0.70, -1.94), (0.76, 1.26, -1.94), 0.05, 'tube')
    return m


# ------------------------------------------------------------------------------------------------ other bodies

def extrude_x(m, pts, x0, x1, material, flags=0, skip=''):
    """A solid with the convex outline pts, (z, y) points in order round it, from x = x0 to x = x1. Its ends ('l' at
    x1, 'r' at x0, as box() names them) can be left out; each edge round the outline is a face of its own."""
    zs, ys = [p[0] for p in pts], [p[1] for p in pts]
    zmin, zmax, ymin, ymax = min(zs), max(zs), min(ys), max(ys)
    request = (material, 'side', max(1, round((zmax - zmin) * PX)), max(1, round((ymax - ymin) * PX)))
    for x, sign, key in ((x1, 1, 'l'), (x0, -1, 'r')):
        if key in skip:
            continue
        for i in range(1, len(pts) - 1):
            tri = [pts[0], pts[i], pts[i + 1], pts[0]]
            uvs = [(((zmax - z) if sign > 0 else (z - zmin)) / (zmax - zmin), (ymax - y) / (ymax - ymin)) for z, y in tri]
            m.quad([(x, y, z) for z, y in tri], (sign, 0, 0), request, uvs, flags)
    cz, cy = sum(zs) / len(zs), sum(ys) / len(ys)
    for i in range(len(pts)):
        (za, ya), (zb, yb) = pts[i], pts[(i + 1) % len(pts)]
        length = math.hypot(zb - za, yb - ya)
        if length < 1e-6:
            continue
        nz, ny = (yb - ya) / length, -(zb - za) / length
        if ((za + zb) / 2 - cz) * nz + ((ya + yb) / 2 - cy) * ny < 0:
            nz, ny = -nz, -ny
        # up the face: along the edge, rising (or forward, on a level edge)
        uz, uy = (zb - za) / length, (yb - ya) / length
        if uy < -1e-6 or (abs(uy) <= 1e-6 and uz < 0):
            uz, uy = -uz, -uy
        up, normal = (0, uy, uz), (0, ny, nz)
        right = cross(up, normal)
        kind = 'top' if ny > 0.7 else 'bottom' if ny < -0.7 else 'side'
        m.face(((x0 + x1) / 2, (ya + yb) / 2, (za + zb) / 2), right, up, x1 - x0, length, material, flags, kind)


def pane(m, corners, normal):
    """One face of glass, not a box: looked through from a seat, two faces would cloud it twice."""
    w = math.dist(corners[0], corners[3])
    h = math.dist(corners[0], corners[1])
    m.quad(corners, normal, ('glass', 'side', max(1, round(w * PX)), max(1, round(h * PX))),
           [(0, 0), (0, 1), (1, 1), (1, 0)], GLASS)


def dash(m, material='dash'):
    """The dashboard under the windscreen, with two dials before the driver."""
    m.box((-0.80, 0.46, 0.40), (0.80, 0.66, 0.54), material)
    for x in (0.31, 0.49):
        m.prism((x, 0.58, 0.395), 'z', 0.05, 0.01, 8, material, cap='dial', cap_flags=HEADLIGHT, caps='near')


def doorstep(m, s):
    """A step up into the doorway, between the tyres."""
    x0, x1 = sorted((s * 0.86, s * 1.02))
    m.box((x0, -0.02, -0.26), (x1, 0.04, 0.12), 'frame')


def tail_lamp(m, s, x=(0.62, 0.76), y=(0.32, 0.40, 0.58), z=-2.06):
    """Red over white on the tail."""
    lx0, lx1 = sorted((s * x[0], s * x[1]))
    m.box((lx0, y[1], z - 0.015), (lx1, y[2], z), 'lamp_red', flags=BRAKE, skip='f')
    m.box((lx0, y[0], z - 0.015), (lx1, y[1], z), 'lamp_white', flags=REVERSE, skip='f')


def side_picture(m, pic, s, x, y, z_mid, back=2):
    """A picture on the car's side (s = 1 the left, -1 the right), read the right way round from outside."""
    w = pic.w / PX
    if s > 0:
        relief(m, pic, (x, y, z_mid + w / 2), (0, 0, -1), (0, 1, 0), back)
    else:
        relief(m, pic, (-x, y, z_mid - w / 2), (0, 0, 1), (0, 1, 0), back)


# the racer's low face: slit lamps either side of a mesh grille, amber lamps at its corners
RACER_FACE = Picture('racer_face', [
    'QQQQQQQQQQQQQQQQQQQQQQQQ',
    'PLLLLLPgBgBgBgBgBPLLLLLP',
    'PHHHLLPBgBgBgBgBgPLLHHHP',
    'PPPPPPPgBgBgBgBgBPPPPPPP',
    'PPPPPPPBgBgBgBgBgPPPPPPP',
    'PAAPPPPPPPPPPPPPPPPPPAAP',
    'pppppppppppppppppppppppp',
], {
    'P': ('paint', (232, 232, 232)), 'Q': ('paint', (244, 244, 244)), 'p': ('paint', (206, 206, 206)),
    'L': ('lamp', (236, 234, 220)), 'H': ('lamp', (255, 254, 244)),
    'B': ('bar', (92, 94, 98)), 'g': ('slot', (70, 72, 76)), 'A': ('amber', (244, 182, 96)),
}, {
    'paint': ('paint', 0, TINT), 'lamp': ('lamp_head', 0.5, HEADLIGHT), 'bar': ('frame_dark', 0, 0),
    'slot': ('grille', -1, 0), 'amber': ('lamp_amber', 0.5, 0),
})

# a racing number on each door
RACER_NUMBER = Picture('racer_number', [
    '.WWWW.',
    'WKKKKW',
    'WWWKWW',
    'WWKWWW',
    'WWKWWW',
    '.WWWW.',
], {
    'W': ('white', (238, 238, 232)), 'K': ('digit', (70, 72, 76)),
}, {
    'white': ('stripe', 0.5, 0), 'digit': ('frame_dark', 0.5, 0),
})


def body_racer():
    """A desert racer: a low wedge of a nose with white stripes over it and the roof, a tube cage under a roof, a
    raked windscreen, a deck at the back with two tailpipes, a lip of a spoiler and a number on each door."""
    m = Mesh()
    p = 'paint'
    m.box((-0.80, 0.04, -2.00), (0.80, 0.08, 0.40), 'floor', skip='d')
    stripes = ((-0.20, -0.08), (0.08, 0.20))

    def striped(x0, x1):
        """x0 to x1 cut where the stripes run: (from, to, material, flags) for each piece."""
        cuts = [x0] + [c for s in stripes for c in s if x0 < c < x1] + [x1]
        out = []
        for a, b in zip(cuts, cuts[1:]):
            white = any(lo <= a and b <= hi for lo, hi in stripes)
            out.append((a, b, 'stripe' if white else p, 0 if white else TINT))
        return out

    # the nose: a wedge from the cowl down to a low face, striped over its top
    face_z = 1.95
    nose = [(0.62, 0.04), (face_z - 2 / PX, 0.04), (face_z - 2 / PX, 0.04 + RACER_FACE.h / PX), (0.62, 0.72)]
    pieces = striped(-0.75, 0.75)
    for i, (a, b, mat, fl) in enumerate(pieces):
        extrude_x(m, nose, a, b, mat, fl, skip=('r' if i else '') + ('l' if i < len(pieces) - 1 else ''))
    relief(m, RACER_FACE, (-0.75, 0.04, face_z), (1, 0, 0), (0, 1, 0))
    # the cowl, its sides and its top, the dashboard under it
    for s in (1, -1):
        x0, x1 = sorted((s * 0.80, s * 0.86))
        m.box((x0, 0.04, 0.42), (x1, 0.72, 0.62), p, flags=TINT)
        # the cockpit's side, low, and the number on its door
        m.box((x0, 0.04, -1.62), (x1, 0.50, 0.42), p, flags=TINT)
        side_picture(m, RACER_NUMBER, s, 0.86, 0.10, -0.05)
        doorstep(m, s)
        tail_lamp(m, s, y=(0.36, 0.44, 0.62))
        # a mirror on an arm off the cowl
        m.bar((s * 0.86, 0.80, 0.50), (s * 0.97, 0.84, 0.50), 0.025, 'tube')
        mx0, mx1 = sorted((s * 0.95, s * 1.03))
        m.box((mx0, 0.78, 0.47), (mx1, 0.90, 0.51), 'frame')
        # a tailpipe either side under the deck
        m.prism((s * 0.30, 0.20, -2.12), 'z', 0.05, 0.14, 8, 'exhaust', cap='hub')
    m.box((-0.80, 0.62, 0.42), (0.80, 0.72, 0.62), p, flags=TINT)
    dash(m)
    # the deck at the back, striped too
    for a, b, mat, fl in striped(-0.86, 0.86):
        m.box((a, 0.04, -2.06), (b, 0.70, -1.62), mat, flags=fl)
    # the cage: raked pillars up from the cowl to a roof over both rows, down at the back to the deck's corners
    t, roof_y, zf, zb = 0.07, 1.46, -0.05, -1.62
    for s in (1, -1):
        x = s * 0.80
        m.bar((x, 0.72, 0.56), (x, roof_y, zf), t, 'tube')
        m.bar((x, roof_y, zf + t / 2), (x, roof_y, zb - t / 2), t, 'tube')
        m.bar((x, 0.50, -0.62), (x, roof_y, -0.62), t, 'tube')
        m.bar((x, 0.70, zb), (x, roof_y, zb), t, 'tube')
        m.bar((x, roof_y, zb), (x, 0.70, -2.00), t, 'tube')
    for z in (zf, zb):
        m.bar((-0.80 - t / 2, roof_y, z), (0.80 + t / 2, roof_y, z), t, 'tube')
    # the windscreen, raked back along the pillars
    rise, run = roof_y - 0.72, 0.56 - zf
    m.box((-0.765, 0.72, 0.555), (0.765, 0.72 + math.hypot(rise, run), 0.565), 'glass', flags=GLASS,
          turn=('x', -math.degrees(math.atan2(run, rise)), (0, 0.72, 0.56)), skip='blrud')
    # the roof, striped, with the lamps along its front and a spoiler's lip at its back
    top = roof_y + t / 2
    for a, b, mat, fl in striped(-0.84, 0.84):
        m.box((a, top, zb - 0.04), (b, top + 0.05, zf + 0.04), mat, flags=fl)
    relief(m, LIGHT_BAR, (-LIGHT_BAR.w / PX / 2, top + 0.05, zf + 0.04), (1, 0, 0), (0, 1, 0))
    for s in (1, -1):
        x0, x1 = sorted((s * 0.50, s * 0.56))
        m.box((x0, top + 0.05, -1.72), (x1, top + 0.08, -1.66), 'tube')
    m.box((-0.86, top + 0.08, -1.90), (0.86, top + 0.12, -1.58), p, flags=TINT, turn=('x', 6, (0, top + 0.08, -1.58)))
    return m


# the expedition truck's face: round lamps in square bezels either side of an upright grille, amber lamps under them
EXPEDITION_FACE = Picture('expedition_face', [
    'QQQQQQQQQQQQQQQQQQQQQQQQQQQ',
    'PkkkkkkPBgBgBgBgBgBPkkkkkkP',
    'PkkHHkkPBgBgBgBgBgBPkkHHkkP',
    'PkHHLLkPBgBgBgBgBgBPkLLHHkP',
    'PkHLLlkPBgBgBgBgBgBPklLLHkP',
    'PkkLlkkPBgBgBgBgBgBPkklLkkP',
    'PkkkkkkPBgBgBgBgBgBPkkkkkkP',
    'PPPPPPPPPPPPPPPPPPPPPPPPPPP',
    'PPAAAAPPPPPPPPPPPPPPPAAAAPP',
    'ppppppppppppppppppppppppppp',
], {
    'P': ('paint', (232, 232, 232)), 'Q': ('paint', (244, 244, 244)), 'p': ('paint', (206, 206, 206)),
    'k': ('bezel', (84, 86, 90)), 'L': ('lamp', (236, 234, 220)), 'H': ('lamp', (255, 254, 244)),
    'l': ('lamp', (216, 214, 200)), 'B': ('bar', (196, 198, 202)), 'g': ('slot', (70, 72, 76)),
    'A': ('amber', (244, 182, 96)),
}, {
    'paint': ('paint', 0, TINT), 'bezel': ('frame_dark', 1, 0), 'lamp': ('lamp_head', 0.5, HEADLIGHT),
    'bar': ('chrome', 0, 0), 'slot': ('grille', -1, 0), 'amber': ('lamp_amber', 0.5, 0),
})


def body_expedition():
    """An expedition truck: a closed cab under a cream roof with glass all round, a roof rack with jerry cans, a crate
    and a rolled tent, a snorkel up the right pillar, a bull bar with two lamps and a ladder up the back."""
    m = Mesh()
    p = 'paint'
    m.box((-0.80, 0.04, -2.00), (0.80, 0.08, 0.40), 'floor', skip='d')
    belt, roof_lo, roof_hi = 0.74, 1.48, 1.56
    rake = ('x', -6, (0, belt, 0.58))
    hood = EXPEDITION_FACE.w / PX / 2
    for s in (1, -1):
        x0, x1 = sorted((s * 0.80, s * 0.86))
        # the side up to the windows, from the cowl to the tail; the engine bay's side, flush with the face
        m.box((x0, 0.04, -2.06), (x1, belt, 0.62), p, flags=TINT)
        bx0, bx1 = sorted((s * (hood - 0.06), s * hood))
        m.box((bx0, 0.04, 0.62), (bx1, 0.6875, 1.875), p, flags=TINT)
        # pillars between the windows, and the corner at the back
        for z in (-0.62, -1.66):
            m.box((x0, belt, z - 0.04), (x1, roof_lo, z + 0.04), p, flags=TINT)
        m.box((x0, belt, -2.06), (x1, roof_lo, -1.98), p, flags=TINT)
        # glass in the three side windows, the front one's edge leaning with the windscreen
        xg = s * 0.83
        front_top = rotate((xg, roof_lo, 0.55), *rake)
        for corners in ([(xg, roof_lo, -0.58), (xg, belt, -0.58), (xg, belt, 0.55), (xg, front_top[1], front_top[2])],
                        [(xg, roof_lo, -1.62), (xg, belt, -1.62), (xg, belt, -0.66), (xg, roof_lo, -0.66)],
                        [(xg, roof_lo, -1.98), (xg, belt, -1.98), (xg, belt, -1.70), (xg, roof_lo, -1.70)]):
            pane(m, corners if s > 0 else corners[::-1], (s, 0, 0))
        # door handles, a step and a mirror
        for z in (0.30, -0.90):
            hx0, hx1 = sorted((s * 0.86, s * 0.88))
            m.box((hx0, 0.62, z - 0.08), (hx1, 0.65, z + 0.04), 'chrome')
        doorstep(m, s)
        arm = rotate((s * 0.86, 0.86, 0.50), *rake)
        m.bar(arm, (s * 0.98, arm[1], arm[2]), 0.025, 'frame')
        mx0, mx1 = sorted((s * 0.96, s * 1.05))
        m.box((mx0, arm[1] - 0.09, arm[2] - 0.03), (mx1, arm[1] + 0.07, arm[2] + 0.01), 'frame')
        tail_lamp(m, s, x=(0.66, 0.80), y=(0.36, 0.46, 0.66))
    # the tailgate and its window
    m.box((-0.80, 0.04, -2.06), (0.80, belt, -2.00), p, flags=TINT)
    pane(m, [(0.80, roof_lo, -2.03), (0.80, belt, -2.03), (-0.80, belt, -2.03), (-0.80, roof_lo, -2.03)], (0, 0, -1))
    # the hood, the cowl and the face
    m.box((-hood, 0.62, 0.62), (hood, 0.6875, 1.875 - 2 / PX), p, flags=TINT, skip='f')
    m.box((-0.86, 0.62, 0.42), (0.86, belt, 0.62), p, flags=TINT)
    relief(m, EXPEDITION_FACE, (-hood, 0.6875 - EXPEDITION_FACE.h / PX, 1.875), (1, 0, 0), (0, 1, 0))
    dash(m)
    # the windscreen, near upright, in two panes
    m.box((-0.86, belt, 0.54), (0.86, belt + 0.06, 0.60), p, flags=TINT, turn=rake)
    m.box((-0.86, roof_lo - 0.06, 0.54), (0.86, roof_lo, 0.60), p, flags=TINT, turn=rake)
    for x0, x1 in ((0.80, 0.86), (-0.86, -0.80), (-0.025, 0.025)):
        m.box((x0, belt + 0.06, 0.54), (x1, roof_lo - 0.06, 0.60), p, flags=TINT, turn=rake)
    for x0, x1 in ((0.025, 0.80), (-0.80, -0.025)):
        m.box((x0, belt + 0.06, 0.565), (x1, roof_lo - 0.06, 0.575), 'glass', flags=GLASS, turn=rake, skip='blrud')
    # the roof, cream whatever the paint, a touch over the windscreen
    m.box((-0.86, roof_lo, -2.06), (0.86, roof_hi, 0.58), 'roof')
    # the roof rack: two rails on posts, bars across, and what rides on it
    rack = roof_hi + 0.06
    for s in (1, -1):
        x = s * 0.78
        m.box((x - 0.03, rack, -1.96), (x + 0.03, rack + 0.05, 0.50), 'tube')
        for z in (0.44, -0.70, -1.90):
            m.box((x - 0.025, roof_hi, z - 0.025), (x + 0.025, rack, z + 0.025), 'tube')
    for z in (0.44, -0.18, -0.80, -1.40, -1.90):
        m.box((-0.81, rack + 0.05, z - 0.025), (0.81, rack + 0.08, z + 0.025), 'tube')
    load = rack + 0.08
    for x0, x1 in ((0.16, 0.40), (0.44, 0.68)):
        m.box((x0, load, -1.94), (x1, load + 0.36, -1.62), 'can')
        m.box((x0 + 0.06, load + 0.36, -1.84), (x1 - 0.06, load + 0.40, -1.72), 'can_dark')
    m.box((-0.68, load, -1.94), (-0.24, load + 0.30, -1.54), 'crate')
    m.prism((0, load + 0.13, -0.80), 'x', 0.13, 1.24, 10, 'canvas', cap='canvas')
    for x in (-0.36, 0.36):
        m.prism((x, load + 0.13, -0.80), 'x', 0.14, 0.05, 10, 'strap')
    relief(m, LIGHT_BAR, (-LIGHT_BAR.w / PX / 2, rack + 0.08, 0.50), (1, 0, 0), (0, 1, 0))
    # the snorkel up the right windscreen pillar, its head facing forward
    sx = -0.92
    foot, head = rotate((sx, 0.74, 0.62), *rake), rotate((sx, 1.66, 0.62), *rake)
    m.bar((-0.86, foot[1], foot[2]), foot, 0.09, 'frame_dark')
    m.bar(foot, head, 0.10, 'frame_dark')
    m.box((sx - 0.06, head[1] - 0.04, head[2] - 0.10), (sx + 0.06, head[1] + 0.10, head[2] + 0.10), 'frame_dark')
    # a bull bar ahead of the face, with two lamps on it
    for s in (1, -1):
        m.bar((s * 0.40, 0.06, 2.12), (s * 0.40, 0.70, 2.12), 0.07, 'tube')
        m.prism((s * 0.62, 0.80, 2.12), 'z', 0.09, 0.10, 10, 'frame_dark', cap='lamp_head', cap_flags=HEADLIGHT,
                caps='far')
        m.box((s * 0.62 - 0.02, 0.70, 2.10), (s * 0.62 + 0.02, 0.72, 2.14), 'tube')
    m.bar((-0.70, 0.70, 2.12), (0.70, 0.70, 2.12), 0.07, 'tube')
    # a ladder up the back to the rack
    for x in (-0.50, -0.26):
        m.box((x - 0.02, 0.20, -2.13), (x + 0.02, rack + 0.05, -2.09), 'tube')
    for i in range(6):
        y = 0.30 + i * 0.22
        m.box((-0.50, y, -2.125), (-0.26, y + 0.03, -2.095), 'tube')
    return m


# the rover's face, a brass casing's: round lamps in brass rings either side of a grille of andesite shafts
ROVER_FACE = Picture('rover_face', [
    'bbbbbbbbbbbbbbbbbbbbbbbb',
    'bddcCcddSgSggSgSddcCcddb',
    'bdcHHLcdSgSggSgSdcLHHcdb',
    'bcHHLLLcSgSggSgScLLLHHcb',
    'bcHLLLLcSgSggSgScLLLLHcb',
    'bcLLLLlcSgSggSgSclLLLLcb',
    'bdcLLlcdSgSggSgSdclLLcdb',
    'bddcccddSgSggSgSddcccddb',
    'bddAaddddddddddddddaAddb',
    'bbbbbbbbbbbbbbbbbbbbbbbb',
], {
    'b': ('brass', (226, 184, 92)), 'd': ('wood', (110, 78, 52)), 'c': ('ring', (212, 170, 84)),
    'C': ('ring', (240, 206, 122)), 'L': ('lamp', (236, 234, 220)), 'H': ('lamp', (255, 254, 244)),
    'l': ('lamp', (216, 214, 200)), 'S': ('shaft', (156, 160, 150)), 'g': ('slot', (78, 60, 44)),
    'A': ('amber', (244, 182, 96)), 'a': ('amber', (230, 154, 58)),
}, {
    'brass': ('brass', 1, 0), 'wood': ('wood_dark', 0, 0), 'ring': ('brass', 1, 0),
    'lamp': ('lamp_head', 0.5, HEADLIGHT), 'shaft': ('alloy', 0.5, 0), 'slot': ('wood_dark', -1, 0),
    'amber': ('lamp_amber', 0.5, 0),
})

# the awning's hem, its stripes running on round the end; and along its sides, where the outer stripe is painted
AWNING_END = Picture('awning_end', [
    'PPPPWWWWPPPPWWWWPPPPWWWWPPPP',
    'PPPPWWWWPPPPWWWWPPPPWWWWPPPP',
    '.PP..WW..PP..WW..PP..WW..PP.',
], {'P': ('paint', (232, 232, 232)), 'W': ('white', (238, 234, 224))},
    {'paint': ('awning', 0, TINT), 'white': ('awning_white', 0, 0)})
AWNING_SIDE = Picture('awning_side', ['P' * 40, 'P' * 40, '.PP.' * 10],
                      {'P': ('paint', (232, 232, 232))}, {'paint': ('awning', 0, TINT)})


def body_rover():
    """A Create-style rover: andesite casing sides on a plank deck, a brass casing hood, a striped awning on brass
    poles that takes the paint, a copper boiler drum behind the back seats and a smokestack up the back."""
    m = Mesh()
    m.box((-0.80, 0.04, -2.00), (0.80, 0.10, 0.40), 'planks', skip='d')
    side_top = 0.60
    for s in (1, -1):
        x0, x1 = sorted((s * 0.80, s * 0.86))
        # andesite casing along each side, a block's worth at a time, with a brass rail along its top
        cuts = [-2.06, -1.39, -0.72, -0.05, 0.62]
        for za, zb in zip(cuts, cuts[1:]):
            m.box((x0, 0.04, za), (x1, side_top, zb), 'andesite_casing')
        rx0, rx1 = sorted((s * 0.79, s * 0.87))
        m.box((rx0, side_top, -2.07), (rx1, side_top + 0.04, 0.63), 'brass')
        # the cowl's side, and the awning's poles
        m.box((x0, 0.04, 0.42), (x1, 0.72, 0.62), 'andesite_casing')
        for z in (0.40, -1.90):
            m.bar((s * 0.80, side_top + 0.04, z), (s * 0.80, 1.52, z), 0.05, 'brass')
        doorstep(m, s)
        # round tail lamps in brass
        m.prism((s * 0.62, 0.40, -2.09), 'z', 0.07, 0.06, 10, 'brass', cap='lamp_red', cap_flags=BRAKE, caps='near')
        m.prism((s * 0.44, 0.40, -2.09), 'z', 0.05, 0.06, 10, 'brass', cap='lamp_white', cap_flags=REVERSE,
                caps='near')
    m.box((-0.80, 0.04, -2.06), (0.80, side_top, -2.00), 'andesite_casing')
    # the hood: two blocks of brass casing, and the face before them
    for za, zb in ((0.62, 1.185), (1.185, 1.875 - 2 / PX)):
        m.box((-0.75, 0.04, za), (0.75, 0.6875, zb), 'brass_casing', skip='f' if zb > 1.5 else '')
    relief(m, ROVER_FACE, (-0.75, 0.6875 - ROVER_FACE.h / PX, 1.875), (1, 0, 0), (0, 1, 0))
    m.box((-0.80, 0.62, 0.42), (0.80, 0.72, 0.62), 'brass')
    dash(m, 'wood_dark')
    # a cogwheel stood on the hood's front, as Create draws one: andesite round a shaft, its teeth in wood
    hub = (0, 0.6875 + 0.17, 1.62)
    m.prism(hub, 'z', 0.12, 0.06, 12, 'planks', cap='cog')
    for k in range(8):
        m.box((-0.025, hub[1] + 0.11, hub[2] - 0.025), (0.025, hub[1] + 0.17, hub[2] + 0.025), 'planks',
              turn=('z', k * 45 + 22.5, hub))
    m.box((-0.02, 0.6875, hub[2] - 0.02), (0.02, hub[1] - 0.11, hub[2] + 0.02), 'alloy')
    # a short windscreen in a brass frame
    rake = ('x', -6, (0, 0.72, 0.56))
    for y0, y1 in ((0.72, 0.76), (1.16, 1.20)):
        m.box((-0.80, y0, 0.54), (0.80, y1, 0.58), 'brass', turn=rake)
    for x0, x1 in ((0.76, 0.80), (-0.80, -0.76)):
        m.box((x0, 0.76, 0.54), (x1, 1.16, 0.58), 'brass', turn=rake)
    m.box((-0.76, 0.76, 0.555), (0.76, 1.16, 0.565), 'glass', flags=GLASS, turn=rake, skip='blrud')
    # the awning: stripes a quarter of a metre wide, the hem hanging round its edges
    lo, hi, back, front = 1.52, 1.56, -1.98, 0.52
    for i in range(7):
        x0 = -0.875 + 0.25 * i
        m.box((x0, lo, back), (x0 + 0.25, hi, front), 'awning' if i % 2 == 0 else 'awning_white',
              flags=TINT if i % 2 == 0 else 0)
    hem = hi - AWNING_END.h / PX
    relief(m, AWNING_END, (-0.875, hem, front + 0.005), (1, 0, 0), (0, 1, 0), back=0.5)
    relief(m, AWNING_END, (0.875, hem, back - 0.005), (-1, 0, 0), (0, 1, 0), back=0.5)
    relief(m, AWNING_SIDE, (0.88, hem, front), (0, 0, -1), (0, 1, 0), back=0.5)
    relief(m, AWNING_SIDE, (-0.88, hem, back), (0, 0, 1), (0, 1, 0), back=0.5)
    # a copper drum across behind the back seats, banded in brass, and the stack up the back
    m.prism((0, 0.84, -1.80), 'x', 0.22, 1.30, 12, 'copper', cap='copper_dark')
    for x in (-0.42, 0.42):
        m.prism((x, 0.84, -1.80), 'x', 0.235, 0.05, 12, 'brass')
    for x in (-0.58, 0.58):
        m.box((x - 0.04, side_top - 0.10, -1.92), (x + 0.04, 0.70, -1.68), 'brass')
    m.bar((-0.55, 0.84, -1.96), (-0.55, 0.84, -2.16), 0.08, 'copper')
    m.prism((-0.55, 1.18, -2.16), 'y', 0.07, 1.32, 10, 'copper')
    m.prism((-0.55, 1.90, -2.16), 'y', 0.11, 0.12, 10, 'copper_dark', cap='copper_dark', caps='far')
    m.prism((-0.55, 1.80, -2.16), 'y', 0.08, 0.10, 10, 'brass')
    return m


def engine(low=False):
    """The engine under the hood; low, its radiator and fan sit lower, under the racer's sloping nose."""
    m = Mesh()
    # the block, its brass rocker cover, the radiator behind the grille and the air box
    m.box((-0.22, 0.08, 0.80), (0.22, 0.46, 1.50), 'engine')
    m.box((-0.17, 0.46, 0.84), (0.17, 0.54, 1.46), 'brass')
    m.box((-0.50, 0.08, 1.70), (0.50, 0.42, 1.80), 'radiator') if low else \
        m.box((-0.50, 0.12, 1.70), (0.50, 0.60, 1.80), 'radiator')
    m.box((0.24, 0.30, 0.90), (0.44, 0.50, 1.20), 'engine_dark')
    # the exhaust manifold down the right side
    m.box((-0.30, 0.16, 0.86), (-0.22, 0.30, 1.44), 'exhaust')
    # the fan and its belt pulley
    m.prism((0, 0.26 if low else 0.36, 1.58), 'z', 0.14, 0.03, 8, 'frame_dark', cap='fan')
    # the gearbox behind it
    m.box((-0.16, 0.00, 0.40), (0.16, 0.30, 0.80), 'engine_dark')
    return m


def seat():
    m = Mesh()
    # the cushion, its back (leaned back about its foot), and the frame it stands on
    m.box((-0.23, -0.10, -0.14), (0.23, 0.0, 0.30), 'seat', flags=TINT, top='seat_top')
    back = ('x', -12, (0, 0.0, -0.16))
    m.box((-0.23, 0.0, -0.24), (0.23, 0.62, -0.13), 'seat', flags=TINT, turn=back, ends='seat_top')
    m.box((-0.18, -0.14, -0.10), (0.18, -0.10, 0.24), 'seat_frame')
    return m


def wheel():
    m = Mesh()
    segments = WHEEL_SIDES
    hw = WHEEL_W / 2
    # the tread, its sidewalls and the rim sunk into the outside, with its hub
    m.prism((0, 0, 0), 'x', WHEEL_R, WHEEL_W, segments, 'tread', side_kind='tread')
    m.ring((hw, 0, 0), 'x', RIM_R, WHEEL_R, segments, 'wheel', disc_radius=WHEEL_R)
    m.ring((-hw, 0, 0), 'x', RIM_R, WHEEL_R, segments, 'wheel', facing=-1, disc_radius=WHEEL_R)
    m.prism((hw - 0.04, 0, 0), 'x', RIM_R, 0.08, segments, 'rim_lip', cap=None)
    m.ring((hw - 0.08, 0, 0), 'x', 0.0, RIM_R, segments, 'wheel', disc_radius=WHEEL_R)
    m.ring((-hw + 0.02, 0, 0), 'x', 0.0, RIM_R, segments, 'wheel', facing=-1, disc_radius=WHEEL_R)
    m.prism((hw - 0.06, 0, 0), 'x', 0.12, 0.06, 8, 'chrome', cap='hub')
    return m


def axle(front):
    m = Mesh()
    # the tube, the differential's housing a little off the middle with its cover, and the hub ends in the wheels
    m.box((-1.06, -0.07, -0.07), (1.06, 0.07, 0.07), 'axle')
    dx = -0.12
    m.prism((dx, 0, 0), 'z', 0.22, 0.32, 10, 'axle', cap='diff')
    m.prism((dx, 0, -0.18 if front else 0.18), 'z', 0.16, 0.05, 10, 'axle', cap='diff_cover')
    for side in (1, -1):
        x0, x1 = sorted((side * 0.96, side * 1.08))
        m.box((x0, -0.14, -0.12), (x1, 0.14, 0.12), 'axle')
        # the spring's seat
        sx0, sx1 = sorted((side * 0.40, side * 0.60))
        m.box((sx0, 0.07, -0.09), (sx1, 0.09, 0.09), 'frame')
    if front:
        # the track bar across, ahead of the axle
        m.box((-0.96, -0.04, 0.16), (0.96, 0.01, 0.21), 'frame')
    return m


def spring():
    m = Mesh()
    m.prism((0, 0.5, 0), 'y', 0.09, 1.0, 8, 'spring', side_kind='coil')
    return m


def shock():
    m = Mesh()
    # the yellow body below and the bright rod above, a metre tall all told; the renderer stretches it
    m.prism((0, 0.30, 0), 'y', 0.045, 0.60, 6, 'shock')
    m.prism((0, 0.80, 0), 'y', 0.02, 0.40, 6, 'chrome')
    return m


def steering_wheel():
    m = Mesh()
    sides = 10
    r = 0.17
    for i in range(sides):
        t0, t1 = 2 * math.pi * i / sides, 2 * math.pi * (i + 1) / sides
        a = (r * math.cos(t0), r * math.sin(t0), 0)
        b = (r * math.cos(t1), r * math.sin(t1), 0)
        m.bar(a, b, 0.03, 'grip', up=(0, 0, 1))
    for t in (math.pi / 2 + 0.2, math.pi * 7 / 6, -math.pi / 6):
        m.bar((0, 0, 0), (r * math.cos(t), r * math.sin(t), 0), 0.02, 'frame', up=(0, 0, 1))
    m.prism((0, 0, 0.015), 'z', 0.04, 0.03, 8, 'frame', cap='hub')
    m.bar((0, 0, 0.02), (0, 0, 0.36), 0.04, 'frame', up=(0, 1, 0))
    return m


def driveshaft():
    m = Mesh()
    # a metre long along z from its foot; the renderer stretches it between the transfer case and an axle
    m.prism((0, 0, 0.5), 'z', 0.03, 1.0, 6, 'frame_dark')
    return m


PARTS = {
    'chassis': chassis, 'body': body, 'engine': engine, 'seat': seat, 'wheel': wheel,
    'front_axle': lambda: axle(True), 'rear_axle': lambda: axle(False), 'spring': spring, 'shock': shock,
    'steering_wheel': steering_wheel, 'driveshaft': driveshaft,
    # the other looks: a part named with a look's name stands in for the plain part on a car of that look
    'body_racer': body_racer, 'engine_racer': lambda: engine(low=True), 'body_expedition': body_expedition,
    'body_rover': body_rover,
}


# ------------------------------------------------------------------------------------------------ the texture

# each material's colour; the painted ones are drawn light grey and tinted by the paint (OffRoaderPaint.java's BASE)
COLOURS = {
    'paint': (232, 232, 232), 'floor': (98, 100, 104), 'frame': (86, 88, 92), 'frame_dark': (74, 76, 80),
    'bumper': (82, 84, 88), 'tow': (178, 60, 50), 'rubber': (72, 72, 74), 'tank': (88, 90, 94),
    'exhaust': (130, 122, 112), 'grille': (70, 72, 76), 'chrome': (196, 198, 202),
    'glass': (188, 210, 218), 'lamp_head': (240, 238, 224), 'lamp_red': (206, 60, 50), 'lamp_white': (234, 234, 228),
    'lamp_amber': (230, 154, 58), 'dash': (90, 92, 96), 'dial': (228, 224, 208), 'tube': (76, 78, 82),
    'engine': (118, 120, 124), 'engine_dark': (94, 96, 100), 'brass': (206, 170, 98), 'radiator': (92, 94, 98),
    'fan': (86, 88, 92), 'seat': (226, 226, 226), 'seat_top': (226, 226, 226), 'seat_frame': (88, 90, 94),
    'tread': (72, 72, 74), 'wheel': (74, 74, 76), 'rim': (230, 228, 218), 'rim_lip': (190, 188, 180),
    'hub': (172, 174, 178), 'rope': (198, 180, 142),
    'axle': (90, 92, 96), 'diff': (98, 100, 104), 'diff_cover': (124, 126, 130), 'spring': (192, 84, 58),
    'shock': (214, 182, 68), 'grip': (74, 76, 80),
    # the other looks'
    'stripe': (238, 238, 232), 'roof': (236, 230, 214), 'can': (110, 124, 76), 'can_dark': (90, 102, 64),
    'crate': (164, 124, 80), 'canvas': (182, 162, 120), 'strap': (104, 88, 66), 'planks': (170, 128, 84),
    'wood_dark': (110, 78, 52), 'alloy': (156, 160, 150), 'andesite_casing': (168, 172, 162),
    'brass_casing': (226, 184, 92), 'copper': (198, 118, 82), 'copper_dark': (164, 92, 64),
    'awning': (232, 232, 232), 'awning_white': (238, 234, 224), 'cog': (156, 160, 150),
}


def shade(rgb, k):
    return tuple(max(0, min(255, round(c * k))) for c in rgb[:3])


def paint_region(material, kind, w, h):
    """The picture of one face: clean and quiet, its edges a touch lighter on top and darker below, as Create's parts
    are shaded, and each mark a share darker than what it is on."""
    if kind == 'picture':
        return PICTURES[material].draw()
    base = COLOURS[material]
    img = Image.new('RGBA', (w, h), base + (255,))
    px = img.load()

    def put(x, y, k, alpha=255):
        if 0 <= x < w and 0 <= y < h:
            px[x, y] = shade(base, k) + (alpha,)

    if kind == 'disc':
        return paint_disc(material, w)
    if material == 'glass':
        for y in range(h):
            for x in range(w):
                edge = x in (0, w - 1) or y in (0, h - 1)
                px[x, y] = base + (120 if edge else 52,)
        # a soft streak of sky across it
        for i in range(min(w, h)):
            put(w // 3 + i, i, 1.08, 84)
        return img
    if kind == 'tread':
        # chunky blocks across the tread, the shoulders' staggered from the middle's, the grooves between them sunk
        third = max(1, h // 3)
        for y in range(h):
            for x in range(w):
                middle = third <= y < h - third
                groove = x == (0 if middle else w - 1)
                put(x, y, 0.84 if groove else 1.0)
        return img
    if kind == 'coil':
        # the coil's turns, a band climbing round it, with the gaps between them in shadow
        for y in range(h):
            for x in range(w):
                band = (y * 2 + x) % 5
                put(x, y, 0.72 if band == 0 else 1.06 if band == 2 else 1.0)
        return img
    if material in ('lamp_red', 'lamp_white', 'lamp_amber'):
        for y in range(h):
            for x in range(w):
                edge = x in (0, w - 1) or y in (0, h - 1)
                put(x, y, 0.84 if edge else 1.0)
        return img
    if material in ('andesite_casing', 'brass_casing') and kind != 'disc':
        # Create's casings: a frame of andesite alloy or brass round planks
        wood = (156, 116, 74) if material == 'andesite_casing' else (110, 78, 52)
        for y in range(h):
            for x in range(w):
                d = min(x, y, w - 1 - x, h - 1 - y)
                if w < 6 or h < 6 or d < 2:
                    put(x, y, 1.07 if d == 0 and (x == 0 or y == 0) else 0.86 if d == 0 else 1.0)
                else:
                    px[x, y] = shade(wood, 0.84 if (y - 2) % 4 == 3 else 1.0) + (255,)
        return img
    if material in ('planks', 'crate'):
        # boards with their seams, the joins staggered; a crate's edges a share darker
        for y in range(h):
            for x in range(w):
                seam = y % 4 == 3 or (x + (8 if (y // 4) % 2 else 0)) % 16 == 15
                edge = material == 'crate' and w >= 4 and h >= 4 and (x in (0, w - 1) or y in (0, h - 1))
                put(x, y, 0.80 if edge else 0.86 if seam else 1.0)
        return img
    if material == 'chrome':
        for y in range(h):
            k = 1.08 - 0.22 * (y / max(1, h - 1))
            for x in range(w):
                put(x, y, k)
        return img
    if material == 'radiator' and kind == 'side':
        for y in range(h):
            for x in range(w):
                put(x, y, 0.84 if x % 2 else 1.04)
        return img
    if material == 'floor' and kind == 'top':
        for y in range(h):
            for x in range(w):
                put(x, y, 0.86 if y % 3 == 1 else 1.0)
        return img
    if material == 'seat_top':
        # pleats sewn across the cushion
        for y in range(h):
            for x in range(w):
                put(x, y, 0.88 if y % 4 == 2 else 1.0)
        return img
    if material == 'grille':
        for y in range(h):
            for x in range(w):
                put(x, y, 0.84 if (x + y) % 2 == 0 else 0.92)
        return img
    if kind == 'top':
        for y in range(h):
            for x in range(w):
                edge = w >= 3 and h >= 3 and (x in (0, w - 1) or y in (0, h - 1))
                put(x, y, 0.95 if edge else 1.02)
        return img
    if kind == 'bottom':
        for y in range(h):
            for x in range(w):
                put(x, y, 0.88)
        return img
    # a side: lit along its top, in shadow along its foot
    for y in range(h):
        for x in range(w):
            k = 1.0
            if h >= 3 and y == 0:
                k = 1.07
            elif h >= 3 and y == h - 1:
                k = 0.88
            elif w >= 4 and x == w - 1:
                k = 0.96
            put(x, y, k)
    return img


def paint_disc(material, size):
    """A round face, drawn square: what sits outside its circle is never seen."""
    base = COLOURS[material]
    img = Image.new('RGBA', (size, size), base + (255,))
    px = img.load()
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy = (x - c) / (size / 2), (y - c) / (size / 2)
            r = math.hypot(dx, dy)
            t = math.atan2(dy, dx)
            col = base
            if material == 'wheel':
                metres = r * WHEEL_R
                rim = COLOURS['rim']
                if metres > WHEEL_R - 0.10:
                    # the tread's blocks, wrapped over the shoulder
                    block = int((t + math.pi) / (2 * math.pi) * WHEEL_SIDES + 0.5) % 2 == 0
                    col = shade(COLOURS['tread'], 1.0 if block else 0.88)
                elif metres > RIM_R + 0.04:
                    col = shade(base, 1.04)
                elif metres > RIM_R - 0.06:
                    # the bead's clamping ring, with its bolts
                    col = shade(rim, 1.05)
                    for k in range(10):
                        a = k * math.pi / 5
                        bx, by = (RIM_R - 0.01) * math.cos(a) / WHEEL_R, (RIM_R - 0.01) * math.sin(a) / WHEEL_R
                        if math.hypot(dx - bx, dy - by) < 0.035:
                            col = shade(rim, 0.82)
                elif metres > 0.17:
                    col = rim
                    # five round holes in the rim's face, sunk
                    for k in range(5):
                        a = k * 2 * math.pi / 5 - math.pi / 2
                        if math.hypot(dx - 0.33 * math.cos(a) / WHEEL_R, dy - 0.33 * math.sin(a) / WHEEL_R) < 0.095:
                            col = shade(rim, 0.72)
                else:
                    col = shade(COLOURS['hub'], 0.86) if metres < 0.07 else COLOURS['hub']
            elif material == 'lamp_head':
                col = shade(base, 1.0) if r < 0.62 else shade(base, 0.86) if r < 0.85 else COLOURS['chrome']
            elif material == 'dial':
                col = base if r < 0.72 else shade(COLOURS['dash'], 1.3)
                if abs(t - 0.6) < 0.18 and r < 0.6:
                    col = (196, 70, 50)
            elif material == 'hub':
                col = shade(base, 0.82) if r < 0.35 else base
            elif material == 'fan':
                col = shade(base, 1.22) if (t % (math.pi / 2)) < 0.7 and r > 0.25 else base
            elif material == 'cog':
                # Create's cogwheel face on: a wooden rim, andesite inside it, the shaft's square in the middle
                col = COLOURS['planks'] if r > 0.78 else COLOURS['alloy']
                if max(abs(dx), abs(dy)) < 0.22:
                    col = shade(COLOURS['alloy'], 0.78)
            elif material in ('diff', 'diff_cover'):
                col = shade(base, 1.18) if 0.72 < r < 0.86 and (t % (math.pi / 4)) < 0.3 else base
            px[x, y] = tuple(col[:3]) + (255,)
    return img


def pack(requests, width=256):
    """Shelf-packs the regions asked for into one texture; returns {request: (u, v)} and the height used."""
    places = {}
    x = y = shelf = 0
    for req in sorted(set(requests), key=lambda r: (-r[3], -r[2], r)):
        w, h = req[2], req[3]
        if x + w > width:
            x, y, shelf = 0, y + shelf, 0
        places[req] = (x, y)
        x += w
        shelf = max(shelf, h)
    used = y + shelf
    height = 64
    while height < used:
        height *= 2
    return places, height


def build():
    """Every part's quads and the texture they are drawn from."""
    meshes = {name: make() for name, make in PARTS.items()}
    requests = [q[2] for mesh in meshes.values() for q in mesh.quads]
    places, height = pack(requests)
    width = 256
    atlas = Image.new('RGBA', (width, height), (0, 0, 0, 0))
    for req, (u, v) in places.items():
        atlas.paste(paint_region(*req), (u, v))
    parts = {}
    for name, mesh in meshes.items():
        out = []
        for corners, normal, req, uvs, flags in mesh.quads:
            u0, v0 = places[req]
            row = []
            for (x, y, z), (fu, fv) in zip(corners, uvs):
                row += [round(x, 4), round(y, 4), round(z, 4), round(u0 + fu * req[2], 3), round(v0 + fv * req[3], 3)]
            row += [round(normal[0], 4), round(normal[1], 4), round(normal[2], 4), flags]
            out.append(row)
        parts[name] = out
    return {'texture_size': [width, height], 'parts': parts}, atlas


def run(gen):
    model, atlas = build()
    gen.save_png(atlas, gen.asset('textures', 'entity', 'offroader.png'))
    path = gen.asset('models', 'entity', 'offroader.json')
    import os
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(model, f, separators=(',', ':'))
