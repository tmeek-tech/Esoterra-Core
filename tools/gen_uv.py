"""
The UV Lamp and the minerals that glow under it (0.158.0; Taran, 2026-12-28: "it would be fun to add a UV light to the
game if any of the minerals fluoresce", and "Yes please to all of those" to the lamp, the glowing minerals and the ores
hidden in plain stone), the first part of giving each element a home of its own (project memory, element-places-plan).

  the lamp     a short-wave mercury lamp, as a mineral collector carries: quartz melted in the Arc Furnace into a tube
               (window glass stops the ultraviolet, fused quartz lets it through), sealed with a drop of mercury and two
               electrodes by the Pressurizer, in an aluminium case with a coil to steady the arc and a Bakelite handle.
               Held or set down (uv/UvLampItem, uv/UvLampBlock), it shows what glows (client/uv/UvBeam)
  what glows   a picture beside each texture that does, at textures/block/uv/<namespace>/<path>: the light its pixels
               give off, clear where they stay dark (client/uv/UvGlow). What each mineral glows is what the real one
               does, checked against sources (docs/BUILD_NOTES.md, section 197):
                 scheelite    blue-white, tungsten's ore, found by lamp at night
                 powellite    yellow, molybdenum's, its twin
                 willemite    green, zinc's silicate, and the calcite it lies in red-orange, as at Franklin, New Jersey;
                              the black franklinite with them stays dark. Everything cut from calcite glows red too
                 autunite     green, the brightest: the uranyl ion's
                 zircon       orange, in the dark layers of a beach's heavy sand
                 spodumene    orange-pink, some of it
                 diamond      blue, one in three or four
                 fluorite     blue-violet, which gave fluorescence its name: every block of its ore (0.169.0)
                 phosphor     green, being willemite made in a basin
  hidden ores  scheelite's and powellite's ore blocks are drawn as the rock they are in (gen_ores), so their glow goes by
               the mineral, block/uv/hidden/<mineral>_0 to _3, and calcite's, which glows round them, has its own
  the crust    autunite in square scales on cave walls round uranium veins (uv/MineralCrustBlock, ores/AutuniteCrusts)

art_uv.py draws the lamp, its parts and the crust; gen_ore_items.py the minerals' items. gen_assets.py calls run() last of
the features, after the ores, passing itself.
"""
import json
import random

from PIL import Image

import gen_colours as C
import gen_decor as D
import gen_ore_items as I
import gen_ores as O

G = None  # gen_assets, set by run()

ITEMS = ['quartz_tube', 'mercury_vapour_tube', 'autunite']  # scheelite, powellite and willemite are gen_ores' items
# how many looks each hidden ore's glow has (UvGlow.HIDDEN_LOOKS), and each crust
LOOKS = 4

# what each mineral gives off: at the heart of a grain, and at its edge. It is added to what is already there, so each is
# deeper than it looks laid over the rock
SCHEELITE = ((0xD6, 0xEA, 0xFF), (0x70, 0xAA, 0xFF))
POWELLITE = ((0xFF, 0xEC, 0x84), (0xEE, 0xBC, 0x30))
WILLEMITE = ((0x90, 0xFF, 0x70), (0x28, 0xDE, 0x3C))
CALCITE = ((0xFF, 0x5C, 0x1C), (0xDC, 0x28, 0x08))
AUTUNITE = ((0xBE, 0xFF, 0x4C), (0x54, 0xE4, 0x1C))
ZIRCON = ((0xFF, 0xB4, 0x3C), (0xF4, 0x7E, 0x10))
SPODUMENE = ((0xFF, 0x96, 0x68), (0xF6, 0x58, 0x34))
DIAMOND = ((0x9C, 0xC2, 0xFF), (0x3C, 0x6C, 0xFF))
FLUORITE = ((0x96, 0x82, 0xFF), (0x5A, 0x3C, 0xF4))


def run(gen):
    global G
    G = gen
    glows()
    lit_ores()
    models()
    loot()
    tags()
    recipes()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ what glows

def mix(a, b, t):
    return tuple(round(p + (q - p) * t) for p, q in zip(a, b))


def luma(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def grains(cells, colour, halo=70):
    """The light grains give off: brightest in the middle of each, and a faint fringe of it on the rock round them."""
    heart, edge = colour
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    near = ((1, 0), (-1, 0), (0, 1), (0, -1))
    if halo:
        for x, y in cells:
            for dx, dy in near:
                if 0 <= x + dx < 16 and 0 <= y + dy < 16:
                    px[x + dx, y + dy] = edge + (halo,)
    for x, y in cells:
        inside = sum((x + dx, y + dy) in cells for dx, dy in near)
        px[x, y] = mix(edge, heart, min(1, inside / 3)) + (255,)
    return img


def by_light(img, colour, low, high, only=None):
    """
    The light a whole texture gives off, by its own light and dark, so that its marks still show in it: its darkest pixel
    at {@code low} of full strength, its brightest at {@code high}. {@code only}: the pixels that glow, or all of them.
    """
    heart, edge = colour
    img = img.convert('RGBA')
    src = img.load()
    spots = [(x, y) for x in range(img.width) for y in range(img.height)
             if src[x, y][3] and (only is None or (x, y) in only)]
    out = Image.new('RGBA', img.size, (0, 0, 0, 0))
    px = out.load()
    shades = sorted(luma(src[s]) for s in spots)
    # a stray dark or bright pixel does not set the scale
    dark, bright = shades[len(shades) // 50], shades[-1 - len(shades) // 50]
    for s in spots:
        t = min(1, max(0, (luma(src[s]) - dark) / max(1, bright - dark)))
        px[s] = mix(edge, heart, t) + (round(255 * (low + (high - low) * t)),)
    return out


def by_letter(name, colour, strength):
    """The light an item gives off, by the letters it is drawn with (gen_ore_items.ART): how strongly each glows."""
    heart, edge = colour
    out = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = out.load()
    for y, row in enumerate(I.ART[name][0]):
        for x, ch in enumerate(row):
            if ch in strength:
                px[x, y] = mix(edge, heart, strength[ch]) + (round(255 * (0.45 + 0.55 * strength[ch])),)
    return out


def save_glow(img, texture, *kind):
    """
    Beside {@code texture}, <namespace>:<path>, at block/uv/<namespace>/<path>, where UvGlow looks; or, as {@code lingers},
    what of it goes on glowing a while once the light is gone, at block/uv/lingers/<namespace>/<path>.
    """
    G.save_png(img, G.asset('textures', 'block', 'uv', *kind, *texture.replace(':', '/').split('/')) + '.png')


def calcite(img, dark=()):
    """Calcite's red-orange over a texture of it, but for the pixels of it that are something else."""
    cells = {(x, y) for x in range(img.width) for y in range(img.height)} - set(dark)
    return by_light(img, CALCITE, 0.42, 0.8, cells)


def coloured(face, *palettes):
    """The pixels of an ore's face drawn in these palettes' colours."""
    colours = {c for name in palettes for c in O.PAL[name]}
    return {s for s in face.taken if face.px[s][:3] in colours}


def ore(mineral, host, k):
    """Each face of an ore's k-th look as it is drawn (gen_ores.Face), and the name its texture goes by; and of its lean
    look, if it has one."""
    for lean in (False, True) if mineral in O.OUTCROPS else (False,):
        for face_name, img in O.ore_faces(mineral, host, k).items():
            suffix = '' if face_name == 'all' else '_' + face_name
            yield (O.ore_drawing(mineral, host, face_name, img, k, lean),
                   f'esoterra_core:block/ore/{O.variant(O.block_id(mineral, host), k, lean)}{suffix}')


def glows():
    # calcite, plain and cut into Create's blocks, and every ore in it: red round grains that stay dark, but for
    # willemite's and fluorite's
    save_glow(calcite(C.jar_png(C.MC, 'assets/minecraft/textures/block/calcite.png')), 'minecraft:block/calcite')
    prefix = 'assets/create/textures/'
    for name in C.jar_names(C.CREATE, prefix):
        if name.endswith('.png') and '/calcite_' in name:
            save_glow(calcite(C.jar_png(C.CREATE, name)), 'create:' + name[len(prefix):-len('.png')])
    for k in range(O.VARIANTS):
        for mineral, (_, _, _, _, hosts) in O.MINERALS.items():
            if 'calcite' not in hosts or mineral in O.HIDDEN:
                continue
            for face, texture in ore(mineral, 'calcite', k):
                img = calcite(face.img, face.taken)
                if mineral == 'willemite':
                    green = grains(face.taken - face.dark, WILLEMITE, halo=0)
                    img.alpha_composite(green)
                    save_glow(green, texture, 'lingers')
                elif mineral == 'fluorite':
                    img.alpha_composite(grains(face.taken, FLUORITE, halo=0))
                save_glow(img, texture)
        # half of spodumene's looks glow, a quarter of the diamonds, all of the fluorite, and the zircons in a beach's
        # heavy sand
        if k in (0, 2):
            for face, texture in ore('spodumene', 'pegmatite', k):
                save_glow(grains(coloured(face, 'spodumene'), SPODUMENE), texture)
        if k == 1:
            for face, texture in ore('diamond', 'kimberlite', k):
                save_glow(grains(coloured(face, 'diamond'), DIAMOND), texture)
        for host in O.MINERALS['fluorite'][4]:
            if host != 'calcite':
                for face, texture in ore('fluorite', host, k):
                    save_glow(grains(face.taken, FLUORITE), texture)
        for face, texture in ore('heavy_sand', 'sand', k):
            zircons = {s for s in face.taken if face.px[s][:3] in O.PAL['heavy_grains'][1:]}  # but not the honey monazite
            save_glow(grains(zircons, (ZIRCON[0], ZIRCON[0]), halo=48), texture)

    for mineral, draw, colour in (('scheelite', scheelite_grains, SCHEELITE),
                                  ('powellite', powellite_flakes, POWELLITE)):
        for k in range(LOOKS):
            light = grains(draw(k), colour)
            G.save_png(light, G.asset('textures', 'block', 'uv', 'hidden', f'{mineral}_{k}.png'))
            if 'calcite' in O.MINERALS[mineral][4]:
                red = calcite(O.host_faces('calcite')['all'], draw(k))
                red.alpha_composite(light)
                G.save_png(red, G.asset('textures', 'block', 'uv', 'hidden', f'calcite_{mineral}_{k}.png'))
    for k in range(LOOKS):
        crust = f'block/autunite_crust{f"_{k}" if k else ""}'
        img = Image.open(G.asset('textures', *crust.split('/')) + '.png')
        save_glow(by_light(img, AUTUNITE, 0.6, 1), f'esoterra_core:{crust}')

    # the items: the crystal that glows, and not the rock it sits in
    save_glow(by_letter('scheelite', SCHEELITE, dict(W=1, T=0.9, L=0.6, R=0.45, D=0.2)), 'esoterra_core:item/scheelite')
    save_glow(by_letter('powellite', POWELLITE, dict(W=1, T=0.9, L=0.6, R=0.45, D=0.2, w=1, t=0.8, r=0.4, l=0.5, d=0.2)),
              'esoterra_core:item/powellite')
    img = by_letter('willemite', WILLEMITE, dict(G=0.8, g=0.35))
    img.alpha_composite(by_letter('willemite', CALCITE, dict(C=0.7, c=0.3)))
    save_glow(img, 'esoterra_core:item/willemite')
    save_glow(by_letter('autunite', AUTUNITE, dict(T=1, t=0.75, a=0.4, b=0.15)), 'esoterra_core:item/autunite')
    save_glow(by_letter('spodumene', SPODUMENE, dict(T=1, L=0.7, s=0.4, e=0.15)), 'esoterra_core:item/spodumene')
    for name, colour in (('zircon', ZIRCON), ('fluorite', FLUORITE), ('phosphor', WILLEMITE)):
        save_glow(by_light(Image.open(G.asset('textures', 'item', name + '.png')), colour, 0.3, 1),
                  f'esoterra_core:item/{name}')
    sand = Image.open(G.asset('textures', 'item', 'heavy_sand.png')).convert('RGBA')
    pale = sorted(((x, y) for x in range(16) for y in range(16) if sand.getpixel((x, y))[3]),
                  key=lambda s: -luma(sand.getpixel(s)))[:7]
    save_glow(grains(set(pale), ZIRCON, halo=0), 'esoterra_core:item/heavy_sand')
    save_glow(by_light(C.jar_png(C.MC, 'assets/minecraft/textures/item/diamond.png'), DIAMOND, 0.25, 0.95),
              'minecraft:item/diamond')


# grains a few pixels across, no two sides of one alike
GRAINS = {
    8: (((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (1, 2), (2, 2)),),
    5: (((0, 0), (1, 0), (0, 1), (1, 1), (2, 1)), ((1, 0), (0, 1), (1, 1), (0, 2), (1, 2))),
    4: (((0, 0), (1, 0), (0, 1), (1, 1)), ((0, 0), (1, 0), (1, 1), (2, 1))),
    3: (((0, 0), (1, 0), (0, 1)), ((0, 0), (0, 1), (1, 1))),
    2: (((0, 0), (1, 0)), ((0, 0), (0, 1)), ((0, 0), (1, 1))),
    1: (((0, 0),),),
}


def grain(rng, size):
    """A grain of about this many pixels, turned some way."""
    cells = rng.choice(GRAINS[size])
    for _ in range(rng.randrange(4)):
        cells = [(-y, x) for x, y in cells]
    return cells


def strew(face, rng, sizes):
    for size in sizes:
        cells = grain(rng, size)
        for cell in O.place(face, rng, lambda x, y: {(x + dx, y + dy) for dx, dy in cells}, margin=0) or ():
            face.put(*cell, (255, 255, 255))


def scheelite_grains(k):
    """Scheelite as skarn holds it: grains strewn through the rock, and in two looks of the four a broken thread too."""
    rng = random.Random(7420 + 31 * k)
    face = O.Face(Image.new('RGBA', (16, 16)))
    if k in (1, 3):
        # from one side to the other, or from the foot to the top, wandering as it goes
        at = rng.randint(4, 7) + 4 * (k // 3)
        for along in range(16):
            at = min(14, max(1, at + rng.choice((-1, 0, 0, 1))))
            if (along + k) % 6 != 5:
                face.put(*((along, at) if k == 1 else (at, along)), (255, 255, 255))
        strew(face, rng, (5, 4, 3, 2, 2, 1, 1, 1))
    else:
        strew(face, rng, (8, 5, 4, 4, 3, 2, 2, 1, 1, 1, 1))
    return face.taken


def powellite_flakes(k):
    """Powellite as it takes the place of molybdenite: thin flakes, lying together one way or the other."""
    rng = random.Random(9042 + 31 * k)
    face = O.Face(Image.new('RGBA', (16, 16)))
    dx, dy = ((1, 0.5), (1, -1), (-0.5, 1), (1, 1))[k]
    for length, thick in ((5, 2), (4, 2), (4, 1), (3, 2), (3, 1), (3, 1)):
        flake = {(round(i * dx), round(i * dy) + j) if abs(dx) == 1 else (round(i * dx) + j, round(i * dy))
                 for i in range(length) for j in range(thick)}
        for cell in O.place(face, rng, lambda x, y: {(x + fx, y + fy) for fx, fy in flake}, margin=0) or ():
            face.put(*cell, (255, 255, 255))
    strew(face, rng, (1, 1, 1, 1))
    return face.taken


def lit_ores():
    """The hidden ores as a UV Lamp shows them, for their items: the rock in its violet light, the mineral aglow."""
    for mineral in O.HIDDEN:
        for host in O.MINERALS[mineral][4]:
            faces = O.host_faces(host)
            img = faces['all' if 'all' in faces else 'side'].convert('RGBA')
            px = img.load()
            for x in range(16):
                for y in range(16):
                    r, g, b, a = px[x, y]
                    grey = luma((r, g, b))
                    px[x, y] = (round(0.5 * r * 0.4 + 0.5 * grey * 0.42), round(0.5 * g * 0.36 + 0.5 * grey * 0.34),
                                round(0.5 * b * 0.6 + 0.5 * grey * 0.74), a)
            glow = 'calcite_' if host == 'calcite' else ''
            img.alpha_composite(Image.open(G.asset('textures', 'block', 'uv', 'hidden', f'{glow}{mineral}_0.png')))
            G.save_png(img, G.asset('textures', 'block', 'ore', O.block_id(mineral, host) + '_lit.png'))


# ------------------------------------------------------------------------------------------------ models

GLOW = {'block_light': 15, 'sky_light': 15}
# the lamp shining north, and how its model is turned to shine each way
TURN = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'down': {'x': 90}, 'up': {'x': 270}}
# how far its case is moved up and back from where it stands on its feet to where a bracket holds it by its back
STANDING, BRACKET = (0, 0), (3, 4)


def lamp_elements(at, lit):
    """
    The lamp shining north: its case open at the front on a tube between two sockets, a polished trough behind it, and
    the handle, feet and switch it stands with or the plate that holds it to a wall. UvLampBlock's shapes match it.
    """
    up, back = at

    def uv(d, f, t):
        (x0, y0, z0), (x1, y1, z1) = f, t
        return {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
                'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0],
                'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}[d]

    def part(f, t, faces, glows=False, turn=None):
        """faces: direction -> texture, mapped where it stands on its feet, or (texture, uv)."""
        out = {}
        for d, tex in faces.items():
            tex, u = tex if isinstance(tex, tuple) else (tex, uv(d, f, t))
            out[d] = {'texture': tex, 'uv': u}
        moved = lambda p: [p[0], p[1] + up, round(p[2] + back, 2)]
        element = {'from': moved(f), 'to': moved(t), 'faces': out}
        if turn:
            angle, origin = turn
            element['rotation'] = {'angle': angle, 'axis': 'x', 'origin': moved(origin)}
        if glows and lit:
            element['forge_data'] = dict(GLOW)
            element['shade'] = False
        return element

    case = [
        part((2, 1, 5), (3, 9, 11), {'north': '#rim', 'south': '#back', 'west': '#side', 'up': '#top', 'down': '#top'}),
        part((13, 1, 5), (14, 9, 11), {'north': '#rim', 'south': '#back', 'east': '#side', 'up': '#top',
                                       'down': '#top'}),
        part((3, 8, 5), (13, 9, 11), {'north': '#rim', 'south': '#back', 'up': '#top'}),
        part((3, 1, 5), (13, 2, 11), {'north': '#rim', 'south': '#back', 'down': '#top'}),
        part((3, 2, 10), (13, 8, 11), {'south': '#back'}),
    ]
    # the trough: its two walls from the front edges back to a strip, and its ends
    trough = [
        part((3, 8, 5), (13, 8, 10.41), {'down': ('#trough', [3, 5, 13, 0])}, True, (22.5, (8, 8, 5))),
        part((3, 2, 5), (13, 2, 10.41), {'up': ('#trough', [3, 12, 13, 7])}, True, (-22.5, (8, 2, 5))),
        part((3, 2, 10), (13, 8, 10), {'north': ('#trough', [3, 3, 13, 9])}, True),
        part((3, 1, 5), (3, 9, 11), {'east': ('#trough', [5, 3, 11, 11])}, True),
        part((13, 1, 5), (13, 9, 11), {'west': ('#trough', [5, 3, 11, 11])}, True),
    ]
    tube = [part((4, 4, 6), (12, 6, 8), {'north': ('#tube', [4, 0, 12, 2]), 'up': ('#tube', [4, 2, 12, 4]),
                                         'down': ('#tube', [4, 0, 12, 2])}, True)]
    for x, inner in ((3, 'east'), (12, 'west')):
        tube.append(part((x, 3.5, 5.5), (x + 1, 6.5, 8.5), {
            'north': ('#tube', [0, 4, 1, 7]), 'up': ('#tube', [0, 4, 1, 7]), 'down': ('#tube', [0, 5, 1, 7]),
            inner: ('#tube', [0, 4, 3, 7])}, True))
    elements = case + trough + tube
    if lit:
        elements.append(part((2, 1, 11.02), (14, 9, 11.02), {'south': '#louvres'}, True))

    def handle(f, t, faces):
        return part(f, t, {d: ('#handle', u) for d, u in faces.items()})

    sides = lambda wide, deep, top, tall: {
        'north': [0, top, wide, top + tall], 'south': [0, top, wide, top + tall],
        'west': [0, top, deep, top + tall], 'east': [0, top, deep, top + tall]}
    if at == STANDING:
        for x in (4, 11):
            elements.append(handle((x, 9, 7.5), (x + 1, 11, 8.5), sides(1, 1, 2, 2)))
        elements.append(handle((4, 11, 7.5), (12, 12, 8.5), dict(sides(8, 1, 1, 1), up=[0, 0, 8, 1], down=[0, 4, 8, 5])))
        elements.append(handle((12, 9, 9), (13, 10, 10), dict(sides(1, 1, 1, 1), up=[0, 0, 1, 1])))
        for x in (3, 11):
            foot = handle((x, 0, 6), (x + 2, 1, 10), dict(sides(2, 4, 2, 1), down=[0, 4, 4, 6]))
            foot['faces']['down'].update(cullface='down', rotation=90)
            elements.append(foot)
    else:
        plate = {'from': [4, 6, 15], 'to': [12, 10, 16], 'faces': {
            d: {'texture': '#handle', 'uv': u} for d, u in (('up', [0, 0, 8, 1]), ('down', [0, 4, 8, 5]),
                                                            ('west', [0, 0, 1, 4]), ('east', [0, 0, 1, 4]))}}
        elements.append(plate)
    return elements


def lamp_model(at, lit):
    on = '_lit' if lit else ''
    textures = {'side': 'uv_lamp_side', 'back': 'uv_lamp_back', 'top': 'uv_lamp_top', 'rim': 'uv_lamp_rim' + on,
                'trough': 'uv_lamp_trough' + on, 'tube': 'uv_lamp_tube' + on, 'handle': 'uv_lamp_handle',
                'particle': 'uv_lamp_side'}
    if lit:
        textures['louvres'] = 'uv_lamp_louvres'
    return {'parent': 'minecraft:block/block', 'textures': {k: f'esoterra_core:block/{v}' for k, v in textures.items()},
            'elements': lamp_elements(at, lit)}


# the lamp in hand, held out by its handle and shining the way its holder looks
LAMP_DISPLAY = {
    'thirdperson_righthand': {'rotation': [90, 0, 0], 'translation': [0, 1.5, 2.5], 'scale': [0.55, 0.55, 0.55]},
    'thirdperson_lefthand': {'rotation': [90, 0, 0], 'translation': [0, 1.5, 2.5], 'scale': [0.55, 0.55, 0.55]},
    'firstperson_righthand': {'rotation': [0, 14, 0], 'translation': [1.5, 4.6, -1.5], 'scale': [0.42, 0.42, 0.42]},
    'firstperson_lefthand': {'rotation': [0, 14, 0], 'translation': [1.5, 4.6, -1.5], 'scale': [0.42, 0.42, 0.42]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 2, 0], 'scale': [0.75, 0.75, 0.75]},
    'gui': {'rotation': [22, 205, 0], 'translation': [0, 1.6, 0], 'scale': [0.86, 0.86, 0.86]},
}


def models():
    # drawn with the ores' minerals, though no ore block drops it
    G.save_png(I.texture('autunite'), G.asset('textures', 'item', 'autunite.png'))
    for name in ITEMS:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})

    for lit in (False, True):
        on = '_lit' if lit else ''
        D.model('uv_lamp' + on, lamp_model(STANDING, lit))
        D.model('uv_lamp_wall' + on, lamp_model(BRACKET, lit))
    D.states('uv_lamp', {'variants': {
        f'facing={facing},lit={str(lit).lower()},standing={str(standing).lower()}': dict(
            # one on its feet only ever shines to a side
            model='esoterra_core:block/uv_lamp' + ('' if standing and 'x' not in turn else '_wall')
                  + ('_lit' if lit else ''), **turn)
        for facing, turn in TURN.items() for lit in (False, True) for standing in (False, True)}})
    # its switch shows in hand by the item's esoterra_core:lit (UvLampClient)
    D.item_model('uv_lamp_lit', {'parent': 'esoterra_core:block/uv_lamp_lit', 'display': LAMP_DISPLAY})
    D.item_model('uv_lamp', {'parent': 'esoterra_core:block/uv_lamp', 'display': LAMP_DISPLAY, 'overrides': [
        {'predicate': {'esoterra_core:lit': 1}, 'model': 'esoterra_core:item/uv_lamp_lit'}]})

    # the crust lies on the north side of its space as glow lichen does, in one of its looks; its item is a patch of it
    for k in range(LOOKS):
        look = f'esoterra_core:block/autunite_crust{f"_{k}" if k else ""}'
        D.model('autunite_crust' + (f'_{k}' if k else ''), {
            'ambientocclusion': False, 'textures': {'particle': look, 'crust': look}, 'elements': [{
                'from': [0, 0, 0.1], 'to': [16, 16, 0.1], 'faces': {
                    'north': {'uv': [16, 0, 0, 16], 'texture': '#crust'},
                    'south': {'uv': [0, 0, 16, 16], 'texture': '#crust'}}}]})
    sides = [side for side in TURN]
    bare = {side: 'false' for side in sides}
    parts = []
    for side, turn in TURN.items():
        looks = [dict(model=f'esoterra_core:block/autunite_crust{f"_{k}" if k else ""}', **turn, uvlock=True)
                 for k in range(LOOKS)]
        parts += [{'when': {side: 'true'}, 'apply': looks}, {'when': bare, 'apply': looks}]
    D.states('autunite_crust', {'multipart': parts})
    D.item_model('autunite_crust', {'parent': 'minecraft:item/generated',
                                    'textures': {'layer0': 'esoterra_core:block/autunite_crust'}})


# ------------------------------------------------------------------------------------------------ data

SIDES = ('down', 'up', 'north', 'south', 'west', 'east')


def loot():
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'uv_lamp.json'), G.loot_self('uv_lamp'))
    # a crust comes away as a tablet of autunite for each side of its space it covers, or whole with Silk Touch, as many
    # crusts as sides
    sides = [{'function': 'minecraft:set_count', 'add': True, 'count': 1, 'conditions': [{
        'condition': 'minecraft:block_state_property', 'block': 'esoterra_core:autunite_crust',
        'properties': {side: 'true'}}]} for side in SIDES]
    count = sides + [{'function': 'minecraft:set_count', 'add': True, 'count': -1},
                     {'function': 'minecraft:explosion_decay'}]
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'autunite_crust.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:alternatives', 'children': [
                {'type': 'minecraft:item', 'name': 'esoterra_core:autunite_crust', 'functions': count, 'conditions': [{
                    'condition': 'minecraft:match_tool', 'predicate': {
                        'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}]},
                {'type': 'minecraft:item', 'name': 'esoterra_core:autunite', 'functions': count}]}]}],
        'random_sequence': 'esoterra_core:blocks/autunite_crust'})


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:uv_lamp', 'esoterra_core:autunite_crust'])


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}

    # ---- the lamp: a pillar of quartz melted in the arc and drawn into tubes, clear to ultraviolet as window glass is
    # not; one sealed hot with an iron electrode in each end and a drop of mercury
    G.recipe('arc_furnace/quartz_tube', {
        'type': 'esoterra_core:arc_furnace', 'energy': 16000, 'ingredients': [item('minecraft:quartz_pillar')],
        'results': [item('esoterra_core:quartz_tube', 2)]})
    import gen_vacuum as V
    G.recipe('vacuum_sealing/mercury_vapour_tube', {
        'type': 'esoterra_core:vacuum_sealing',
        'ingredients': [item('esoterra_core:quartz_tube'), {'tag': 'forge:wires/iron'}, {'tag': 'forge:wires/iron'},
                        fluid('mercury', 10)],
        'results': [item('esoterra_core:mercury_vapour_tube')], 'min_speed': V.TUBE, 'heat': 'hot',
        'processingTime': V.SEAL_TICKS})
    G.recipe('crafting/uv_lamp', {
        'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': [' BL', 'ACA', 'ATA'],
        'key': {'B': item('esoterra_core:bakelite'), 'L': item('minecraft:lever'),
                'A': {'tag': 'forge:plates/aluminum'}, 'C': item('powergrid:copper_coil'),
                'T': item('esoterra_core:mercury_vapour_tube')},
        'result': item('esoterra_core:uv_lamp')})

    # ---- the hidden ores: hot hydrochloric acid takes the calcium out of either as its chloride and leaves the metal's
    # oxide, with no fusing or roasting first (CaWO4 + 2 HCl -> WO3 + CaCl2 + H2O, and so for molybdenum)
    for mineral, oxide in (('scheelite', 'tungsten_oxide'), ('powellite', 'molybdenum_oxide')):
        G.recipe(f'mixing/{oxide}_from_{mineral}', {
            'type': 'create:mixing', 'heatRequirement': 'heated',
            'ingredients': [item(f'esoterra_core:{mineral}'), fluid('hydrochloric_acid', 250)],
            'results': [item(f'esoterra_core:{oxide}'), item('esoterra_core:calcium_chloride')]})
    # ---- willemite melts as zinc calcine does; ground, it is the very phosphor a cathode ray tube's screen takes
    G.melting('willemite', item('esoterra_core:willemite'), 'zinc', 90, heat='searing')
    G.recipe('milling/phosphor_from_willemite', {
        'type': 'create:milling', 'ingredients': [item('esoterra_core:willemite')], 'processingTime': 200,
        'results': [item('esoterra_core:phosphor'), {'item': 'esoterra_core:phosphor', 'chance': 0.5}]})
    # ---- autunite's uranium is uranyl already, as carnotite's is, and goes into plain acid
    G.recipe('mixing/uranium_liquor_from_autunite', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:autunite'), fluid('sulfuric_acid', 250)],
        'results': [fluid('uranium_liquor', 125)]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    uv_lamp/intro (UvScenes.intro): on a cave floor five across, a UV Lamp at (2,1,0) shining south at a wall of
    deepslate along z 4, three high, that hides scheelite at (2,2,4) and powellite at (2,1,4), with willemite in marble
    at its left end and a crust of autunite over (1,1,4), (1,2,4) and (0,1,4) at its right; and a block of glass at
    (2,1,2) that the scene shows only when it says so. The beam is whole over the two middle rows and gone past them.
    """
    b = {}
    G.plate(b, 5, 'cave')
    rock = lambda name: (f'esoterra_core:{name}', {})
    deepslate = ('minecraft:deepslate', {'axis': 'y'})
    marble = ('minecraft:calcite', {})
    for x in range(5):
        for y in (1, 2, 3):
            b[(x, y, 4)] = deepslate
    for pos in ((3, 1, 4), (4, 1, 4), (3, 2, 4), (4, 3, 4)):
        b[pos] = marble
    b[(4, 2, 4)] = b[(3, 1, 4)] = rock('calcite_willemite_ore')
    b[(2, 2, 4)] = rock('deepslate_scheelite_ore')
    b[(2, 1, 4)] = rock('deepslate_powellite_ore')
    crust = ('esoterra_core:autunite_crust', dict({side: 'false' for side in SIDES}, south='true', waterlogged='false'))
    b[(1, 1, 3)] = b[(1, 2, 3)] = b[(0, 1, 3)] = crust
    b[(2, 1, 0)] = ('esoterra_core:uv_lamp', {'facing': 'south', 'lit': 'false', 'powered': 'false', 'standing': 'true'},
                    {'id': ('string', 'esoterra_core:uv_lamp')})
    b[(2, 1, 2)] = ('minecraft:glass', {})
    G.save_structure('uv_lamp/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'item.esoterra_core.quartz_tube': 'Quartz Tube',
        'item.esoterra_core.quartz_tube.tooltip.summary': (
            'Fused quartz lets _ultraviolet_ through, where window glass stops it. Seal _mercury_ in it with a '
            '_Pressurizer_.'),
        'item.esoterra_core.mercury_vapour_tube': 'Mercury Vapour Tube',
        'item.esoterra_core.mercury_vapour_tube.tooltip.summary': (
            'A current through it boils its drop of _mercury_ to a vapour that shines in _ultraviolet_, with a little '
            'violet to see it by. Hospitals kill germs with the same tube.'),
        'item.esoterra_core.autunite': 'Autunite',
        'item.esoterra_core.autunite.tooltip.summary': (
            'Uranium and phosphate, named for Autun in France. Hardly anything glows brighter under a _UV Lamp_. It goes '
            'into _sulfuric acid_ as easily as carnotite.'),
        'block.esoterra_core.autunite_crust': 'Autunite Crust',
        'block.esoterra_core.autunite_crust.tooltip.summary': (
            'Yellow-green scales on the walls of caves by _uraninite_, blazing _green_ under a _UV Lamp_: follow them to '
            'the vein.'),
        'block.esoterra_core.uv_lamp': 'UV Lamp',
        'block.esoterra_core.uv_lamp.tooltip.summary': (
            'Shines _ultraviolet_: you can\'t see it, but some _minerals_ glow in it, and some _ores_ that look like '
            'plain stone give themselves away. Best in the _dark_.'),
        'block.esoterra_core.uv_lamp.tooltip.condition1': 'When used',
        'block.esoterra_core.uv_lamp.tooltip.behaviour1': 'Switches it on or off. It shines wherever you look.',
        'block.esoterra_core.uv_lamp.tooltip.condition2': 'When used while sneaking',
        'block.esoterra_core.uv_lamp.tooltip.behaviour2': (
            'Sets it down on a floor, a _wall_ or a _ceiling_, where a hand or _redstone_ switches it.'),
        'esoterra_core.jei.info.uv_glow': (
            'What glows under a UV Lamp, seen best in the dark: scheelite blue-white, powellite yellow, willemite green '
            'and the calcite round it red, autunite the brightest green of all, zircon orange in heavy sand, fluorite '
            'violet, half of all spodumene ore orange-pink, and one diamond ore in four blue. The ores of iron, copper, '
            'tin, lead, chromium, nickel and gold stay dark. The light goes sixteen blocks and stops at anything solid, '
            'glass too.'),
        'esoterra_core.jei.info.hidden_ores': (
            'Scheelite and powellite, the ores of tungsten and molybdenum, lie scattered through big pods of stone and '
            'deepslate from y 56 down to y -56, and look exactly like the rock round them. Walk a dark cave with a UV Lamp '
            'on: scheelite glows blue-white and powellite yellow.'),
    }
    # an ore that hides says so once it is in hand
    for mineral, colour in (('scheelite', '_blue-white_'), ('powellite', '_yellow_')):
        for name in O.ore_blocks(mineral):
            text[f'block.esoterra_core.{name}.tooltip.summary'] = (
                f'Set down, it looks like the rock round it. Only a _UV Lamp_ gives it away, glowing {colour}.')
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
