"""
Smooth shapes for Forge's OBJ loader (0.54.0, Taran: "Can you make the cones on the rocket and blast furnace?"). Block
JSON draws boxes that turn on one axis by at most 45 degrees, so a cone in boxes steps in; an OBJ mesh can slope. Forge
1.20.1 loads one with `"loader": "forge:obj"`, as Create loads its flywheel, so this needs no code of the mod's own.

A shape is a profile turned about an upright axis: (y, r) pairs from its foot up, in pixels, where r is how far its flats
lie from the axis (its apothem), with `sides` flats round it. Two pairs at the same y step it out or in (a flange, a
ledge); a pair with r = 0 closes it (a point, or a flat cap if its y is the pair before's). Flats face north, north-east
and so on round from north for eight sides, the way the rocket's octagons face; `turn` (degrees, clockwise from above)
turns them; `flats`, if given, are the only ones written; `mode` is how its texture is mapped (below) unless write()
is told.

Shading: Minecraft shades a face by the way it faces (up 1, north and south 0.8, east and west 0.6, down 0.5), but only
for the six ways, by the nearest. Forge's formula for any normal (QuadLighter.calculateShade) gives the same six and
everything between, so it is worked out here at each vertex and baked into the vertex's colour (Forge's `vc`, an OBJ
extension), and the model sets `"shade_quads": false` so the game doesn't shade it again. Along the profile, normals are
averaged where it bends gently (under SMOOTH degrees), so a curve shades smoothly and a step keeps its edge; round it,
each flat keeps its own, so eight flats read as eight, as the octagonal bodies below them do. An item's copy is written
without colours, since an item is lit by its normals.

Texture: each flat is unrolled at a texel to the pixel and centred across the texture (FACET), so one flat's drawing,
painted with `half_width(s)`, shows on every flat; or the texture goes once round the whole shape (WRAP), its columns
narrowing as the shape does. Rows run down the texture from the top of the shape; the foot of the profile is the bottom
row of the texture, a slant of `length` above it the top of the shape.

    shape = Revolved([(24, 23), (48, 15), (80, 0)], sides=8)
    shape.write(path, (32, 64), centre=(8, 8), foot=32, below=48)    # the part of it under y 48, drawn from a block
                                                                      # whose foot is at y 32
    model = obj_model('esoterra_core:models/block/rocket/nose_tip.obj', {'surface': 'esoterra_core:block/rocket/nose_cone'})
"""
import math
import os

FACET, WRAP = 'facet', 'wrap'
SMOOTH = 35  # degrees: where the profile bends less than this, its normals are averaged across the bend


def shade(nx, ny, nz):
    """Forge's diffuse light for a normal (QuadLighter.calculateShade, without the nether's flat light)."""
    return min(nx * nx * 0.6 + ny * ny * (3 + ny) / 4 + nz * nz * 0.8, 1.0)


def _unit(a, b):
    d = math.hypot(a, b)
    return (a / d, b / d) if d else (0.0, 1.0)


class Revolved:
    def __init__(self, profile, sides=8, turn=0.0, smooth=SMOOTH, flats=None, mode=FACET):
        assert len(profile) >= 2 and sides >= 3
        self.mode = mode  # how write() maps its texture unless told: FACET or WRAP
        # which flats it writes (0 the one facing north, round clockwise from above), for a shape in more than one
        # material, one Revolved for each (0.105.0, the blast furnace's stack rings: stone on four flats, casing on four)
        self.flats = None if flats is None else frozenset(flats)
        self.profile = [(float(y), float(r)) for y, r in profile]
        assert all(r >= 0 for _, r in self.profile)
        assert all(y1 >= y0 for (y0, _), (y1, _) in zip(self.profile, self.profile[1:])), 'the profile goes up'
        self.sides = sides
        self.turn = math.radians(turn)
        self.k = math.tan(math.pi / sides)  # a flat's half-width over its apothem
        # the slant along a flat's middle from the foot to each pair
        self.slant = [0.0]
        for (y0, r0), (y1, r1) in zip(self.profile, self.profile[1:]):
            self.slant.append(self.slant[-1] + math.hypot(y1 - y0, r1 - r0))
        self.length = self.slant[-1]
        # each segment's outward normal in (out, up), and at each of its ends the normal its vertices take
        segs = [_unit(y1 - y0, -(r1 - r0)) for (y0, r0), (y1, r1) in zip(self.profile, self.profile[1:])]
        cos_limit = math.cos(math.radians(smooth))

        def blend(a, b):
            if a[0] * b[0] + a[1] * b[1] >= cos_limit:
                return _unit(a[0] + b[0], a[1] + b[1])
            return None
        self.ends = []
        for i, n in enumerate(segs):
            low = blend(segs[i - 1], n) if i > 0 else None
            high = blend(n, segs[i + 1]) if i + 1 < len(segs) else None
            self.ends.append((low or n, high or n))

    def half_width(self, s):
        """How far a flat reaches either side of its middle, in pixels, a slant s above the foot: for painting a FACET
        texture. None above the top or below the foot."""
        if s < 0 or s > self.length:
            return None
        for i in range(len(self.profile) - 1):
            s0, s1 = self.slant[i], self.slant[i + 1]
            if s <= s1 or i == len(self.profile) - 2:
                t = (s - s0) / (s1 - s0) if s1 > s0 else 0
                r = self.profile[i][1] + (self.profile[i + 1][1] - self.profile[i][1]) * t
                return r * self.k
        return None

    def y_at(self, s):
        """The height a slant s above the foot reaches, for painting a band at a height."""
        for i in range(len(self.profile) - 1):
            s0, s1 = self.slant[i], self.slant[i + 1]
            if s <= s1:
                t = (s - s0) / (s1 - s0) if s1 > s0 else 0
                return self.profile[i][0] + (self.profile[i + 1][0] - self.profile[i][0]) * t
        return self.profile[-1][0]

    def slant_at(self, y):
        """The slant from the foot to height y, along a flat's middle (the first place it reaches y)."""
        for i in range(len(self.profile) - 1):
            (y0, _), (y1, _) = self.profile[i], self.profile[i + 1]
            if y <= y1 and y1 > y0:
                t = max(0.0, (y - y0) / (y1 - y0))
                return self.slant[i] + (self.slant[i + 1] - self.slant[i]) * t
        return self.length

    def _corner(self, side, r, y, way):
        """A flat's corner: way -1 or 1 along it."""
        theta = self.turn + side * 2 * math.pi / self.sides
        dx, dz = math.sin(theta), -math.cos(theta)  # out: side 0 faces north
        px, pz = math.cos(theta), math.sin(theta)  # along it, clockwise from above
        return (dx * r + px * r * self.k * way, y, dz * r + pz * r * self.k * way)

    def write(self, path, size, centre=(8.0, 8.0), foot=0.0, below=None, above=None, colours=True, mode=None,
              transform=None, material='surface', mtllib='surface.mtl'):
        """
        Writes the shape's mesh, in the block frame of the block that draws it, to an OBJ file at path, and its
        material library beside it. size: the texture's (width, height) in texels. centre: where the axis stands, (x, z)
        in pixels across that block (8, 8 is its middle, 0, 0 its north-west corner). foot: the height in the profile's
        pixels of that block's foot. above, below: only the segments between those heights, to split a tall shape
        between blocks (split where a pair is). colours: bake the shading in (blocks) or not (items). transform: a
        last move of each vertex, (x, y, z) in pixels to the same, for an item drawn at another size.
        """
        width, height = size
        mode = mode or self.mode
        assert self.length <= height + 1e-6, f'{path}: the shape is {self.length:.1f} texels long; the texture {height}'
        positions, uvs, normals, tints, faces = [], [], [], [], []

        def vertex(p, uv, n, c):
            x, y, z = p
            x, y, z = x + centre[0], y, z + centre[1]
            if transform:
                x, y, z = transform((x, y, z))
            positions.append((x / 16, (y - foot) / 16, z / 16))
            uvs.append(uv)
            normals.append(n)
            tints.append(c)
            return len(positions)

        for i in range(len(self.profile) - 1):
            (y0, r0), (y1, r1) = self.profile[i], self.profile[i + 1]
            if (above is not None and min(y0, y1) < above - 1e-6) or (below is not None and max(y0, y1) > below + 1e-6):
                continue
            if r0 == 0 and r1 == 0:
                continue
            s0, s1 = self.slant[i], self.slant[i + 1]
            (n0, n1) = self.ends[i]
            for side in range(self.sides):
                if self.flats is not None and side not in self.flats:
                    continue
                theta = self.turn + side * 2 * math.pi / self.sides
                out = (math.sin(theta), -math.cos(theta))

                def normal(n):
                    return (out[0] * n[0], n[1], out[1] * n[0])

                def uv(r, s, way):
                    # seen from outside, the corner clockwise from above (way 1) is on the flat's left, and the flat
                    # to its right is the one before it
                    if mode == WRAP:
                        u = (self.sides - 1 - side + (1 - way) / 2) / self.sides
                    else:
                        u = (width / 2 - way * r * self.k) / width
                    return (u, (height - s) / height)

                corners = []
                for r, y, s, n in ((r0, y0, s0, n0), (r1, y1, s1, n1)):
                    nn = normal(n)
                    c = shade(*nn) if colours else 1.0
                    ways = (1, -1) if r > 0 else (0,)
                    corners.append([(self._corner(side, r, y, w), uv(r, s, w if r > 0 else 0), nn, c) for w in ways])
                # from outside: the foot's left corner, its right, then the top's right and left (anticlockwise)
                lower, upper = corners
                loop = list(lower) + list(reversed(upper))
                if len(loop) < 3:
                    continue
                ids = [vertex(*v) for v in loop]
                # wind it to face out (the normal by the right-hand rule along the outward one)
                a, b, c_ = (positions[j - 1] for j in ids[:3])
                cross = ((b[1] - a[1]) * (c_[2] - a[2]) - (b[2] - a[2]) * (c_[1] - a[1]),
                         (b[2] - a[2]) * (c_[0] - a[0]) - (b[0] - a[0]) * (c_[2] - a[2]),
                         (b[0] - a[0]) * (c_[1] - a[1]) - (b[1] - a[1]) * (c_[0] - a[0]))
                facing = normal(_unit((y1 - y0), -(r1 - r0)))
                if sum(cross[k] * facing[k] for k in range(3)) < 0:
                    ids.reverse()
                faces.append(ids)

        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w') as f:
            f.write('# made by tools/gen_obj.py\n')
            f.write(f'mtllib {mtllib}\no shape\n')
            for p in positions:
                f.write('v %.6f %.6f %.6f\n' % p)
            for u, v in uvs:
                f.write('vt %.6f %.6f\n' % (u, v))
            for n in normals:
                f.write('vn %.6f %.6f %.6f\n' % n)
            if colours:
                for c in tints:
                    f.write('vc %.4f %.4f %.4f 1\n' % (c, c, c))
            f.write(f'usemtl {material}\n')
            for ids in faces:
                f.write('f ' + ' '.join(f'{j}/{j}/{j}/{j}' if colours else f'{j}/{j}/{j}' for j in ids) + '\n')
        with open(os.path.join(os.path.dirname(path), mtllib), 'w') as f:
            f.write('# made by tools/gen_obj.py: each material takes the texture its model names after it\n')
            f.write(f'newmtl {material}\nmap_Kd #{material}\n')
        return len(faces)


def obj_model(model, textures, item=False, render_type='minecraft:cutout'):
    """
    The JSON for a model drawn from an OBJ file: model is its location ('esoterra_core:models/block/x.obj'), textures what
    its materials take (the material's name to a texture). A block's carries its shading in its colours; an item's is
    lit by its normals, so it lets the game shade it.
    """
    return {'loader': 'forge:obj', 'model': model, 'flip_v': False, 'automatic_culling': False,
            'shade_quads': item, 'emissive_ambient': False, 'ambientocclusion': False, 'render_type': render_type,
            'textures': dict(textures)}
