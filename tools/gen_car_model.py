"""
The off-roader's look (0.48.0): its parts built from boxes and prisms in metres, every face packed into one texture
at 16 texels a metre (a block's), and written as models/entity/offroader.json for CarModel.java to read and
OffRoaderRenderer.java to place. gen_car.py calls run().

Frames, as in the Java: x to the car's left, y up from its centre of mass (0.80 m over flat ground at rest), z forward.
The body's parts are in that frame; a seat's is its cushion's top middle at the rider's hips; a wheel's its hub, the
axle along x with the outer face to +x; an axle's its middle, along x; a spring and a damper stand a metre tall from
their foot (the renderer stretches them); the steering wheel's rim lies in its own x-y plane round its hub.

The look is an original lifted, open-topped four-by-four: a flat-sided tub on a ladder frame with no doors, a long
flat hood, flat-topped fenders with plastic flares, a grille of plain horizontal bars between round lamps, a
fold-down-style windscreen, a tube roll cage, rock sliders, steel bumpers with red tow hooks and a spare on the
tailgate, on big chunky tyres, solid axles, red coil springs and yellow dampers.
"""
import json
import math

from PIL import Image

PX = 16  # texels a metre
TINT, HEADLIGHT, BRAKE, REVERSE, GLASS = 1, 2, 4, 8, 16

# the car's sizes, as in CarSpec.java and OffRoader.java
HALF_TRACK = 0.78
FRONT_AXLE, REAR_AXLE = 1.175, -1.325
WHEEL_R, WHEEL_W = 0.45, 0.32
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


# ------------------------------------------------------------------------------------------------ the parts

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
    # bumpers, on the frame's ends, with tow hooks
    m.box((-0.92, -0.10, 1.86), (0.92, 0.08, 1.98), 'bumper')
    for side in (1, -1):
        x0, x1 = sorted((side * 0.50, side * 0.58))
        m.box((x0, -0.06, 1.98), (x1, 0.04, 2.03), 'tow')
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
    # the tub's floor, cut away over the rear wheels
    m.box((-0.80, 0.04, -2.00), (0.80, 0.08, -1.82), 'floor', skip='d')
    m.box((-0.56, 0.04, -1.82), (0.56, 0.08, -0.82), 'floor', skip='d')
    m.box((-0.80, 0.04, -0.82), (0.80, 0.08, 0.40), 'floor', skip='d')
    for side in (1, -1):
        s = side

        def xs(a, b):
            return sorted((s * a, s * b))

        x0, x1 = xs(0.80, 0.86)
        # the side: a sill under the doorway, full height behind it, over the rear arch, full height behind that
        m.box((x0, 0.04, -0.46), (x1, 0.30, 0.42), p, flags=TINT)
        m.box((x0, 0.04, -0.82), (x1, 0.66, -0.46), p, flags=TINT)
        m.box((x0, 0.42, -1.82), (x1, 0.66, -0.82), p, flags=TINT)
        m.box((x0, 0.04, -2.06), (x1, 0.66, -1.82), p, flags=TINT)
        # the rear wheel's tub inside, and its flare
        ix0, ix1 = xs(0.56, 0.60)
        m.box((ix0, 0.04, -1.82), (ix1, 0.42, -0.82), p, flags=TINT)
        tx0, tx1 = xs(0.56, 0.80)
        m.box((tx0, 0.38, -1.82), (tx1, 0.42, -0.82), p, flags=TINT)
        fx0, fx1 = xs(0.86, 0.96)
        m.box((fx0, 0.36, -1.80), (fx1, 0.42, -0.84), 'flare')
        for z, turn in ((-0.84, -50), (-1.80, 50)):
            m.box((fx0, 0.20, z - 0.04), (fx1, 0.40, z + 0.04), 'flare',
                  turn=('x', turn, (0, 0.38, z)))
        # the cowl's side, ahead of the doorway
        m.box((x0, 0.04, 0.42), (x1, 0.70, 0.62), p, flags=TINT)
        # the front fender, flat on top, its flare round the wheel, and the engine bay's wall under the hood
        ffx0, ffx1 = xs(0.62, 0.92)
        m.box((ffx0, 0.38, 0.62), (ffx1, 0.44, 1.84), p, flags=TINT)
        fl0, fl1 = xs(0.92, 0.98)
        m.box((fl0, 0.34, 0.78), (fl1, 0.44, 1.58), 'flare')
        for z, turn in ((1.58, -50), (0.78, 50)):
            m.box((fl0, 0.18, z - 0.04), (fl1, 0.40, z + 0.04), 'flare',
                  turn=('x', turn, (0, 0.40, z)))
        # the fender's front, coming down ahead of the wheel
        m.box((ffx0, 0.20, 1.78), (ffx1, 0.38, 1.84), p, flags=TINT)
        wx0, wx1 = xs(0.54, 0.58)
        m.box((wx0, 0.20, 0.62), (wx1, 0.62, 1.84), p, flags=TINT)
        # rock sliders under the doorway
        rx0, rx1 = xs(0.84, 0.94)
        m.box((rx0, -0.02, -0.80), (rx1, 0.06, 0.56), 'frame')
        # a mirror on an arm off the windscreen's post
        arm = rotate((s * 0.80, 0.95, 0.57), 'x', -10, (0, 0.72, 0.56))
        m.bar(arm, (s * 0.90, arm[1], arm[2]), 0.025, 'frame')
        mx0, mx1 = xs(0.90, 0.98)
        m.box((mx0, arm[1] - 0.06, arm[2] - 0.03), (mx1, arm[1] + 0.06, arm[2] + 0.01), 'frame')
        # the tail lamp: red over white
        lx0, lx1 = xs(0.66, 0.78)
        m.box((lx0, 0.40, -2.075), (lx1, 0.58, -2.06), 'lamp_red', flags=BRAKE, skip='f')
        m.box((lx0, 0.32, -2.075), (lx1, 0.40, -2.06), 'lamp_white', flags=REVERSE, skip='f')
        # the round headlamp in its bezel, and an amber lamp under it
        m.prism((s * 0.47, 0.46, 1.905), 'z', 0.095, 0.03, 10, 'chrome', cap='lamp_head', cap_flags=HEADLIGHT,
                caps='far')
        m.box((s * 0.47 - 0.05, 0.25, 1.88), (s * 0.47 + 0.05, 0.31, 1.91), 'lamp_amber', skip='b')
    # the tailgate
    m.box((-0.80, 0.04, -2.06), (0.80, 0.66, -2.00), p, flags=TINT)
    # the spare's carrier
    m.box((-0.06, 0.14, -2.12), (0.06, 0.46, -2.06), 'frame')
    # the hood, its cowl, and the grille panel with its bars
    m.box((-0.66, 0.62, 0.62), (0.66, 0.70, 1.88), p, flags=TINT)
    m.box((-0.80, 0.62, 0.42), (0.80, 0.72, 0.62), p, flags=TINT)
    m.box((-0.62, 0.10, 1.84), (0.62, 0.66, 1.88), 'grille')
    for y in (0.32, 0.40, 0.48, 0.56):
        m.box((-0.34, y - 0.02, 1.88), (0.34, y + 0.02, 1.90), 'chrome', skip='b')
    m.box((-0.62, 0.62, 1.88), (0.62, 0.66, 1.90), p, flags=TINT, skip='b')
    m.box((-0.62, 0.10, 1.88), (0.62, 0.16, 1.90), p, flags=TINT, skip='b')
    # the windscreen: its frame and glass, raked back about its foot
    rake = ('x', -10, (0, 0.72, 0.56))
    m.box((-0.80, 0.72, 0.54), (0.80, 0.78, 0.60), p, flags=TINT, turn=rake)
    m.box((-0.80, 1.20, 0.54), (0.80, 1.26, 0.60), p, flags=TINT, turn=rake)
    for side in (1, -1):
        x0, x1 = sorted((side * 0.74, side * 0.80))
        m.box((x0, 0.78, 0.54), (x1, 1.20, 0.60), p, flags=TINT, turn=rake)
    # one pane, not a box: looked through from the seat, two faces would cloud it twice
    m.box((-0.74, 0.78, 0.565), (0.74, 1.20, 0.575), 'glass', flags=GLASS, turn=rake, skip='blrud')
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


def engine():
    m = Mesh()
    # the block, its brass rocker cover, the radiator behind the grille and the air box
    m.box((-0.22, 0.08, 0.80), (0.22, 0.46, 1.50), 'engine')
    m.box((-0.17, 0.46, 0.84), (0.17, 0.54, 1.46), 'brass')
    m.box((-0.50, 0.12, 1.70), (0.50, 0.60, 1.80), 'radiator')
    m.box((0.24, 0.30, 0.90), (0.44, 0.50, 1.20), 'engine_dark')
    # the exhaust manifold down the right side
    m.box((-0.30, 0.16, 0.86), (-0.22, 0.30, 1.44), 'exhaust')
    # the fan and its belt pulley
    m.prism((0, 0.36, 1.58), 'z', 0.14, 0.03, 8, 'frame_dark', cap='fan')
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
    segments = 16
    hw = WHEEL_W / 2
    # the tread, its sidewalls and the steel rim sunk into the outside, with its hub
    m.prism((0, 0, 0), 'x', WHEEL_R, WHEEL_W, segments, 'tread', side_kind='tread')
    m.ring((hw, 0, 0), 'x', 0.30, WHEEL_R, segments, 'wheel', disc_radius=WHEEL_R)
    m.ring((-hw, 0, 0), 'x', 0.30, WHEEL_R, segments, 'wheel', facing=-1, disc_radius=WHEEL_R)
    m.prism((hw - 0.04, 0, 0), 'x', 0.30, 0.08, segments, 'rim_lip', cap=None)
    m.ring((hw - 0.08, 0, 0), 'x', 0.0, 0.30, segments, 'wheel', disc_radius=WHEEL_R)
    m.ring((-hw + 0.02, 0, 0), 'x', 0.0, 0.30, segments, 'wheel', facing=-1, disc_radius=WHEEL_R)
    m.prism((hw - 0.06, 0, 0), 'x', 0.07, 0.04, 8, 'chrome', cap='hub')
    return m


def axle(front):
    m = Mesh()
    # the tube, the differential's housing a little off the middle with its cover, and the hub ends
    m.box((-0.66, -0.05, -0.05), (0.66, 0.05, 0.05), 'axle')
    dx = -0.12
    m.prism((dx, 0, 0), 'z', 0.15, 0.24, 10, 'axle', cap='diff')
    m.prism((dx, 0, -0.14 if front else 0.14), 'z', 0.11, 0.04, 10, 'axle', cap='diff_cover')
    for side in (1, -1):
        x0, x1 = sorted((side * 0.58, side * 0.66))
        m.box((x0, -0.10, -0.08), (x1, 0.10, 0.08), 'axle')
        # the spring's seat
        sx0, sx1 = sorted((side * 0.42, side * 0.58))
        m.box((sx0, 0.05, -0.07), (sx1, 0.07, 0.07), 'frame')
    if front:
        # the track bar across, ahead of the axle
        m.box((-0.60, -0.03, 0.12), (0.60, 0.01, 0.16), 'frame')
    return m


def spring():
    m = Mesh()
    m.prism((0, 0.5, 0), 'y', 0.075, 1.0, 8, 'spring', side_kind='coil')
    return m


def shock():
    m = Mesh()
    # the yellow body below and the bright rod above, a metre tall all told; the renderer stretches it
    m.prism((0, 0.30, 0), 'y', 0.035, 0.60, 6, 'shock')
    m.prism((0, 0.80, 0), 'y', 0.015, 0.40, 6, 'chrome')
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
}


# ------------------------------------------------------------------------------------------------ the texture

# each material's colour; the painted ones are drawn light grey and tinted by the paint (OffRoaderPaint.java's BASE)
COLOURS = {
    'paint': (232, 232, 232), 'floor': (98, 100, 104), 'frame': (86, 88, 92), 'frame_dark': (74, 76, 80),
    'bumper': (82, 84, 88), 'tow': (178, 60, 50), 'rubber': (72, 72, 74), 'tank': (88, 90, 94),
    'exhaust': (130, 122, 112), 'flare': (76, 78, 82), 'grille': (70, 72, 76), 'chrome': (196, 198, 202),
    'glass': (188, 210, 218), 'lamp_head': (240, 238, 224), 'lamp_red': (206, 60, 50), 'lamp_white': (234, 234, 228),
    'lamp_amber': (230, 154, 58), 'dash': (90, 92, 96), 'dial': (228, 224, 208), 'tube': (76, 78, 82),
    'engine': (118, 120, 124), 'engine_dark': (94, 96, 100), 'brass': (206, 170, 98), 'radiator': (92, 94, 98),
    'fan': (86, 88, 92), 'seat': (226, 226, 226), 'seat_top': (226, 226, 226), 'seat_frame': (88, 90, 94),
    'tread': (72, 72, 74), 'wheel': (74, 74, 76), 'rim_lip': (148, 150, 154), 'hub': (172, 174, 178),
    'axle': (90, 92, 96), 'diff': (98, 100, 104), 'diff_cover': (124, 126, 130), 'spring': (192, 84, 58),
    'shock': (214, 182, 68), 'grip': (74, 76, 80),
}


def shade(rgb, k):
    return tuple(max(0, min(255, round(c * k))) for c in rgb[:3])


def paint_region(material, kind, w, h):
    """The picture of one face: clean and quiet, its edges a touch lighter on top and darker below, as Create's parts
    are shaded, and each mark a share darker than what it is on."""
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
        # chunky blocks across the tread, staggered round the tyre, the grooves between them sunk
        for y in range(h):
            for x in range(w):
                groove = (x == w // 2 and y % 2 == 0) or (x in (0, w - 1) and y % 2 == 1)
                put(x, y, 0.86 if groove else 1.0)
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
                if metres > 0.40:
                    col = shade(COLOURS['tread'], 1.0)
                elif metres > 0.31:
                    col = shade(base, 1.04)
                elif metres > 0.27:
                    col = shade(COLOURS['rim_lip'], 0.84)
                elif metres > 0.08:
                    col = COLOURS['rim_lip']
                    # six holes round the rim's face, sunk dark
                    for k in range(6):
                        hx = 0.18 * math.cos(k * math.pi / 3) / WHEEL_R
                        hy = 0.18 * math.sin(k * math.pi / 3) / WHEEL_R
                        if math.hypot(dx - hx, dy - hy) < 0.12:
                            col = shade(COLOURS['rim_lip'], 0.72)
                else:
                    col = COLOURS['hub']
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
