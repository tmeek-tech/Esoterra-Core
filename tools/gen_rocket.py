"""
The rocket and the moon (0.46.0, Taran's ask of 2026-11-28, "Can you add a rocket that lets you fly to the moon?";
design in the project folder's design/rocket-moon.md). gen_assets.py calls run() last, passing itself; this file adds
to the lang and tag files written before it and owns the files of its own blocks, items and the moon dimension.

Liquid oxygen is made as liquid air and liquid nitrogen are: squeezed hot in a Pressurizer, chilled on coolant in a
steel condenser and let through the expansion valve, a fifth of it turning liquid. It is cryogenic, so steel, iron and
PVC crack with it in them.

The moon is a dimension of its own (MoonChunkGenerator.java draws its ground): regolith, dark regolith on the plains,
and anorthosite, the highlands' white-grey rock, with cobbled, polished and brick forms. Their textures are vanilla's
sand, diorite, cobblestone, polished diorite and stone bricks recoloured, so the grain is vanilla's and the contrast
low. Regolith takes footprints, drawn as boot treads pressed into its top. The sky's sun and Earth are drawn here too.
"""
import math
import random

from PIL import Image

import gen_colours as C
import gen_decor as D
import gen_ores as O

G = None  # gen_assets, set by run()


def run(gen):
    global G
    G = gen
    moon_textures()
    moon_models()
    moon_data()
    rocket_textures()
    rocket_models()
    rocket_data()
    rocket_ponder()
    recipes()
    tags()
    lang()


def fluid(name, amount):
    return {'fluid': name if ':' in name else f'mcremix:{name}', 'amount': amount}


def item(name, count=1):
    return G.item(name if ':' in name else f'mcremix:{name}', count)


# ------------------------------------------------------------------------------------------------ the moon's rock

REGOLITH = [(118, 116, 112), (134, 132, 128), (149, 147, 143), (164, 162, 158)]
DARK_REGOLITH = [(78, 76, 74), (89, 87, 84), (100, 98, 95), (112, 110, 106)]
ANORTHOSITE = [(156, 156, 153), (174, 174, 171), (190, 190, 187), (206, 206, 203)]
COBBLED = [(138, 138, 135), (160, 160, 157), (180, 180, 177), (198, 198, 195)]

# the anorthosite family: block id, the vanilla texture its grain comes from, its palette
ROCKS = [
    ('anorthosite', 'diorite', ANORTHOSITE),
    ('cobbled_anorthosite', 'cobblestone', COBBLED),
    ('polished_anorthosite', 'polished_diorite', ANORTHOSITE),
    ('anorthosite_bricks', 'stone_bricks', ANORTHOSITE),
]
# stairs, slabs and walls: family name, the full block, which shapes
SHAPES = [
    ('cobbled_anorthosite', 'cobbled_anorthosite', ('stairs', 'slab', 'wall')),
    ('polished_anorthosite', 'polished_anorthosite', ('stairs', 'slab')),
    ('anorthosite_brick', 'anorthosite_bricks', ('stairs', 'slab', 'wall')),
]


def vanilla(name):
    return C.jar_png(C.MC, f'assets/minecraft/textures/block/{name}.png')


def footprints(img, seed):
    """Two boot prints pressed into a top, toes to the north (up): each pixel darkened by a share of its own
    lightness, the treads a little deeper than the sole, the edges soft."""
    out = img.copy()
    px = out.load()
    rng = random.Random(seed)
    for x0, y0 in ((3, 8), (9, 2)):
        for dy in range(6):
            for dx in range(3):
                edge = dx in (0, 2) and dy in (0, 5)
                # the heel and the ball of the foot, with a narrow arch between
                if dy == 3 and dx != 1:
                    continue
                share = 0.9 if edge else (0.8 if dy % 2 == 0 else 0.85)
                share += rng.uniform(-0.015, 0.015)
                x, y = x0 + dx, y0 + dy
                r, g, b, a = px[x, y]
                px[x, y] = (round(r * share), round(g * share), round(b * share), a)
    return out


def moon_textures():
    sand = vanilla('sand')
    for name, pal in (('regolith', REGOLITH), ('dark_regolith', DARK_REGOLITH)):
        img = O.recolour(sand, pal)
        G.save_png(img, G.asset('textures', 'block', name + '.png'))
        G.save_png(footprints(img, 4601), G.asset('textures', 'block', name + '_footprints.png'))
    for name, grain, pal in ROCKS:
        G.save_png(O.recolour(vanilla(grain), pal), G.asset('textures', 'block', name + '.png'))
    G.save_png(sun_texture(), G.asset('textures', 'environment', 'moon_sun.png'))
    G.save_png(earth_texture(), G.asset('textures', 'environment', 'earth_phases.png'))


def sun_texture():
    """The sun with no air to scatter its light: a hard white disc, no glow round it."""
    size, r = 32, 12.5
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - size / 2, y + 0.5 - size / 2)
            cover = max(0.0, min(1.0, r + 0.5 - d))
            if cover > 0:
                # a touch dimmer at the limb, as the real sun is
                limb = 0.9 + 0.1 * math.sqrt(max(0.0, 1 - (d / r) ** 2))
                img.putpixel((x, y), (round(255 * limb), round(250 * limb), round(236 * limb), round(255 * cover)))
    return img


def value_noise(rng, cells):
    grid = [[rng.random() for _ in range(cells + 1)] for _ in range(cells + 1)]

    def at(u, v):
        x, y = u * cells, v * cells
        x0, y0 = min(cells - 1, int(x)), min(cells - 1, int(y))
        fx, fy = x - x0, y - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a = grid[y0][x0] + (grid[y0][x0 + 1] - grid[y0][x0]) * fx
        b = grid[y0 + 1][x0] + (grid[y0 + 1][x0 + 1] - grid[y0 + 1][x0]) * fx
        return a + (b - a) * fy
    return at


def earth_texture():
    """Earth as seen from the moon in eight looks, four to a row as vanilla's moon phases are: full (0), lit on the
    east side shrinking to new (1 to 4), then lit on the west side growing back (5 to 7). Blue sea, green and brown
    land, white cloud and ice caps; its night side dark and solid, so stars don't show through it."""
    frame, r = 32, 14.5
    rng = random.Random(4602)
    land = value_noise(rng, 5)
    land2 = value_noise(rng, 11)
    cloud = value_noise(rng, 9)
    cloud2 = value_noise(rng, 17)
    day = {}
    for y in range(frame):
        for x in range(frame):
            u, v = (x + 0.5 - frame / 2) / r, (y + 0.5 - frame / 2) / r
            if u * u + v * v > 1.08:
                continue
            su, sv = (u + 1) / 2, (v + 1) / 2
            su, sv = min(max(su, 0), 1), min(max(sv, 0), 1)
            h = 0.7 * land(su, sv) + 0.3 * land2(su, sv)
            if abs(v) > 0.82:
                col = (226, 234, 240)
            elif h > 0.56:
                col = (96, 124, 66) if h < 0.66 else (138, 122, 86)
            else:
                col = (38, 84, 156)
            c = 0.6 * cloud(su, sv) + 0.4 * cloud2(su, sv)
            if c > 0.55:
                k = min(1.0, (c - 0.55) / 0.15) * 0.85
                col = tuple(round(col[i] + (238 - col[i]) * k) for i in range(3))
            limb = 0.72 + 0.28 * math.sqrt(max(0.0, 1 - min(1.0, u * u + v * v)))
            day[(x, y)] = tuple(round(col[i] * limb) for i in range(3))
    img = Image.new('RGBA', (frame * 4, frame * 2), (0, 0, 0, 0))
    night = (12, 15, 24)
    for k in range(8):
        alpha = math.radians(45 * (k if k <= 4 else 8 - k))
        side = 1 if k <= 4 else -1
        ox, oy = (k % 4) * frame, (k // 4) * frame
        for (x, y), col in day.items():
            u, v = (x + 0.5 - frame / 2) / r, (y + 0.5 - frame / 2) / r
            d = math.hypot(u, v)
            cover = max(0.0, min(1.0, (1 - d) * r + 0.5))
            if cover <= 0:
                continue
            edge = -math.cos(alpha) * math.sqrt(max(0.0, 1 - v * v))
            # new Earth is dark all over: its terminator is the limb, and the softened rim past the poles would
            # otherwise catch light
            lit = 0.0 if k == 4 else max(0.0, min(1.0, (u * side - edge) * r + 0.5))
            c = tuple(round(night[i] + (col[i] - night[i]) * lit) for i in range(3))
            img.putpixel((ox + x, oy + y), c + (round(255 * cover),))
    return img


# ------------------------------------------------------------------------------------------------ models

def write_model(name, parent, textures):
    G.write_json(G.asset('models', 'block', name + '.json'), {'parent': parent, 'textures': textures})


def moon_models():
    for name in ('regolith', 'dark_regolith'):
        tex = f'mcremix:block/{name}'
        write_model(name, 'minecraft:block/cube_all', {'all': tex})
        write_model(name + '_footprints', 'minecraft:block/cube_bottom_top',
                    {'top': tex + '_footprints', 'side': tex, 'bottom': tex})
        # plain dust turned at random, as sand is, so it doesn't tile; prints point the way the walker went
        variants = {'footprints=none': [{'model': f'mcremix:block/{name}', 'y': y} if y else
                                        {'model': f'mcremix:block/{name}'} for y in (0, 90, 180, 270)]}
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v = {'model': f'mcremix:block/{name}_footprints'}
            if y:
                v['y'] = y
            variants[f'footprints={facing}'] = v
        G.write_json(G.asset('blockstates', name + '.json'), {'variants': variants})
        G.write_json(G.asset('models', 'item', name + '.json'), {'parent': f'mcremix:block/{name}'})
    for name, _, _ in ROCKS:
        write_model(name, 'minecraft:block/cube_all', {'all': f'mcremix:block/{name}'})
        G.write_json(G.asset('blockstates', name + '.json'), {'variants': {'': {'model': f'mcremix:block/{name}'}}})
        G.write_json(G.asset('models', 'item', name + '.json'), {'parent': f'mcremix:block/{name}'})
    for family, full, shapes in SHAPES:
        tex = f'mcremix:block/{full}'
        faces = {'bottom': tex, 'top': tex, 'side': tex}
        if 'stairs' in shapes:
            write_model(family + '_stairs', 'minecraft:block/stairs', faces)
            write_model(family + '_stairs_inner', 'minecraft:block/inner_stairs', faces)
            write_model(family + '_stairs_outer', 'minecraft:block/outer_stairs', faces)
            G.write_json(G.asset('blockstates', family + '_stairs.json'),
                         G.stairs_states(f'mcremix:block/{family}_stairs'))
            G.write_json(G.asset('models', 'item', family + '_stairs.json'),
                         {'parent': f'mcremix:block/{family}_stairs'})
        if 'slab' in shapes:
            write_model(family + '_slab', 'minecraft:block/slab', faces)
            write_model(family + '_slab_top', 'minecraft:block/slab_top', faces)
            G.write_json(G.asset('blockstates', family + '_slab.json'), {'variants': {
                'type=bottom': {'model': f'mcremix:block/{family}_slab'},
                'type=top': {'model': f'mcremix:block/{family}_slab_top'},
                'type=double': {'model': f'mcremix:block/{full}'}}})
            G.write_json(G.asset('models', 'item', family + '_slab.json'), {'parent': f'mcremix:block/{family}_slab'})
        if 'wall' in shapes:
            for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'),
                                   ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
                write_model(family + '_wall' + suffix, f'minecraft:block/{parent}', {'wall': tex})
            G.write_json(G.asset('blockstates', family + '_wall.json'), G.wall_states(f'mcremix:block/{family}_wall'))
            G.write_json(G.asset('models', 'item', family + '_wall.json'),
                         {'parent': f'mcremix:block/{family}_wall_inventory'})


def shaped_ids():
    """Every stairs, slab and wall of the family, by shape."""
    return {shape: [f'mcremix:{family}_{shape}' for family, _, shapes in SHAPES if shape in shapes]
            for shape in ('stairs', 'slab', 'wall')}


# ------------------------------------------------------------------------------------------------ the moon's data

def slab_loot(name):
    return {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:item', 'name': f'mcremix:{name}',
            'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False,
                           'conditions': [{'condition': 'minecraft:block_state_property',
                                           'block': f'mcremix:{name}', 'properties': {'type': 'double'}}]},
                          {'function': 'minecraft:explosion_decay'}]}]}]}


def biome(sky):
    """A moon biome: no rain, nothing that lives, black sky and fog (MoonSky draws the sky itself)."""
    return {
        'carvers': {},
        'downfall': 0.0,
        'effects': {'fog_color': 0, 'sky_color': sky, 'water_color': 4159204, 'water_fog_color': 329011},
        'features': [],
        'has_precipitation': False,
        'spawn_costs': {},
        'spawners': {k: [] for k in ('ambient', 'axolotls', 'creature', 'misc', 'monster',
                                      'underground_water_creature', 'water_ambient', 'water_creature')},
        'temperature': 0.5,
    }


def moon_data():
    loot = lambda name, obj: G.write_json(G.data('mcremix', 'loot_tables', 'blocks', name + '.json'), obj)
    for name in ('regolith', 'dark_regolith', 'cobbled_anorthosite', 'polished_anorthosite', 'anorthosite_bricks'):
        loot(name, G.loot_self(name))
    # anorthosite breaks into cobbles, as stone does, but for silk touch
    loot('anorthosite', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': 'mcremix:anorthosite', 'conditions': [{
                'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{
                    'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}]},
            {'type': 'minecraft:item', 'name': 'mcremix:cobbled_anorthosite',
             'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}]}]})
    for shape, ids in shaped_ids().items():
        for full_id in ids:
            name = full_id.split(':')[1]
            loot(name, slab_loot(name) if shape == 'slab' else G.loot_self(name))

    # the dimension: from bedrock at y 0 up 256, ultrawarm so water boils away as in the Nether, beds working
    G.write_json(G.data('mcremix', 'dimension_type', 'moon.json'), {
        'ambient_light': 0.0, 'bed_works': True, 'coordinate_scale': 1.0, 'effects': 'mcremix:moon',
        'has_ceiling': False, 'has_raids': False, 'has_skylight': True, 'height': 256,
        'infiniburn': '#minecraft:infiniburn_overworld', 'logical_height': 256, 'min_y': 0,
        'monster_spawn_block_light_limit': 0, 'monster_spawn_light_level': 0, 'natural': True,
        'piglin_safe': False, 'respawn_anchor_works': False, 'ultrawarm': True})
    G.write_json(G.data('mcremix', 'dimension', 'moon.json'), {
        'type': 'mcremix:moon',
        'generator': {'type': 'mcremix:moon', 'biome_source': {
            'type': 'mcremix:moon', 'highlands': 'mcremix:lunar_highlands', 'plains': 'mcremix:lunar_mare'}}})
    G.write_json(G.data('mcremix', 'worldgen', 'biome', 'lunar_highlands.json'), biome(0))
    G.write_json(G.data('mcremix', 'worldgen', 'biome', 'lunar_mare.json'), biome(0))
    # running out of air where there is none: like drowning, it goes through armour and doesn't knock you back
    G.write_json(G.data('mcremix', 'damage_type', 'vacuum.json'), {
        'effects': 'drowning', 'exhaustion': 0.0, 'message_id': 'mcremix.vacuum', 'scaling': 'never'})
    D.add_tag('minecraft', 'damage_type', 'bypasses_armor', ['mcremix:vacuum'])
    D.add_tag('minecraft', 'damage_type', 'no_impact', ['mcremix:vacuum'])


# ------------------------------------------------------------------------------------------------ the rocket's looks

# vanilla's copper block and the steel block, darkest first
COPPER = [(144, 73, 49), (154, 80, 56), (167, 90, 64), (178, 98, 71), (194, 107, 76), (200, 116, 86), (214, 123, 91),
          (227, 130, 108)]
STEEL = [(60, 60, 65), (68, 68, 73), (77, 77, 82), (86, 86, 91), (95, 95, 99), (104, 103, 107), (114, 113, 116),
         (124, 123, 126)]
# a nozzle glowing as it fires, from dull red at its mouth to yellow at its throat; white-hot inside the throat
GLOW = [(150, 44, 24), (196, 64, 28), (232, 106, 40), (250, 158, 66), (255, 212, 124), (255, 242, 206)]
# steel's heat tints under the throat, hottest first: straw, bronze, purple, blue; and how much of each shows
HEAT_TINT = [((196, 168, 112), 0.16), ((196, 168, 112), 0.14), ((164, 118, 86), 0.12), ((164, 118, 86), 0.11),
             ((120, 96, 128), 0.1), ((120, 96, 128), 0.09), ((86, 104, 148), 0.08), ((86, 104, 148), 0.06)]
# Bakelite, from its item: the plate, mottled; cream keys on it and a red launch key
BAKELITE = [(118, 52, 23), (130, 58, 26), (142, 66, 30)]
KEY = (226, 214, 190)
LAUNCH_KEY = [(178, 50, 42), (206, 76, 62)]
# the screen's green glow, dimmest first
PHOSPHOR = [(42, 72, 52), (52, 88, 64), (96, 186, 118), (150, 240, 166), (210, 255, 216)]

# the bell, from its throat at the top of the block down to its mouth: (bottom, top, half width) of each ring
BELL = [(14, 16, 3), (12, 14, 3.75), (10, 12, 4.5), (8, 10, 5.25), (6, 8, 5.75), (4, 6, 6.25), (2, 4, 6.75), (0, 2, 7)]


def round_light(t):
    """How lit a cylinder is t of its radius across from its middle (-1 its left edge, 1 its right), seen side on and
    lit from the front left: a third where the light misses it, full where it falls square."""
    t = max(-1.0, min(1.0, t))
    return 0.35 + 0.65 * max(0.0, 0.893 * math.sqrt(1 - t * t) - 0.45 * t)


def ramp(pal, k):
    """The palette's shade k of the way from its darkest (0) to its lightest (1)."""
    return pal[max(0, min(len(pal) - 1, round(k * (len(pal) - 1))))]


def blend(pal, k):
    """k of the way along the palette, blended between its shades."""
    k = max(0.0, min(1.0, k)) * (len(pal) - 1)
    i = min(len(pal) - 2, int(k))
    return mix(pal[i], pal[i + 1], k - i)


def mix(a, b, k):
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))


def times(c, share):
    return tuple(max(0, min(255, round(v * share))) for v in c)


def painted(fn, seed=None):
    """A 16 by 16 texture, each pixel fn(u, v), or fn(u, v, rng) given a seed."""
    rng = random.Random(seed) if seed is not None else None
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for v in range(16):
        for u in range(16):
            px[u, v] = (fn(u, v, rng) if rng else fn(u, v)) + (255,)
    return img


def bell_half_width(v):
    """The half width of the ring of the bell that texture row v wraps (row 0 at the top of the block)."""
    y = 15.5 - v
    return next(hw for y0, y1, hw in BELL if y0 <= y < y1)


def nozzle_texture(glow):
    """
    The bell's outside, each ring shaded round across its own width. Cold, it is steel, tinted straw, bronze, purple
    and blue under the throat where it runs hottest; firing, it glows from yellow at the throat to dull red at the
    mouth, still shaded round.
    """
    def colour(u, v):
        k = round_light((u + 0.5 - 8) / bell_half_width(v))
        if glow:
            return times(blend(GLOW[:5], 1 - 0.85 * v / 15), 0.8 + 0.2 * k)
        c = ramp(STEEL, k)
        if v < len(HEAT_TINT):
            c = mix(c, *HEAT_TINT[v])
        return c
    return painted(colour)


def nozzle_mouth(glow):
    """The bell seen from below: a square rim round its round mouth, then its inside narrowing up to the throat, darker
    the deeper it goes. Firing, its inside glows, white-hot at the throat."""
    def colour(u, v):
        r = math.hypot(u + 0.5 - 8, v + 0.5 - 8)
        if r >= 6.3:
            return blend(GLOW, 0.35) if glow else ramp(STEEL, 0.75)
        depth = min(1.0, (6.3 - r) / 3.3)
        if glow:
            return blend(GLOW, 0.5 + 0.5 * depth)
        return times(ramp(STEEL, 0.6), 0.86 - 0.3 * depth)
    return painted(colour)


def nozzle_ledge(glow):
    """The narrow tops of the bell's rings: steel catching the light, or glowing with the rest of it."""
    def colour(u, v, rng):
        if glow:
            return blend(GLOW[:5], 0.55 + rng.uniform(-0.04, 0.04))
        return ramp(STEEL, 0.72 + (0.14 if rng.random() < 0.12 else 0) - (0.14 if rng.random() < 0.12 else 0))
    return painted(colour, 4611)


def chamber_texture():
    """The combustion chamber's copper, shaded round across its ten pixels (the dome's eight above them), with two
    raised bands of its cooling jacket, each lit along its top and shadowed under."""
    def colour(u, v):
        c = ramp(COPPER, round_light((u + 0.5 - 8) / (4 if v < 3 else 5)))
        if v in (4, 10):
            return times(c, 1.07)
        if v in (5, 11):
            return times(c, 0.86)
        return c
    return painted(colour)


def engine_top():
    """The engine from above: the chamber's copper shoulder, the dome's, and in the middle the steel injector plate
    with the port the rocket's tanks feed."""
    def colour(u, v):
        d = max(abs(u + 0.5 - 8), abs(v + 0.5 - 8))
        if d > 4:
            return ramp(COPPER, 0.7)
        if d > 2.5:
            return ramp(COPPER, 0.85)
        return ramp(STEEL, 0.85 if d > 1 else 0.45)
    return painted(colour)


# the engine's small steel parts, each in a band of rows shaded round across its own width: (first row, rows, half
# width); the turbopump's end is drawn at its own place beside them
STEEL_PARTS = {'injector': (0, 2, 2.5), 'throat': (2, 2, 3), 'flange': (4, 1, 4), 'pump': (5, 5, 2.5)}
PUMP_END = (8, 5)  # top left corner of the pump's 5 by 5 end


def engine_steel():
    """The engine's steel parts: its injector, its throat, the flange the bell hangs from and the turbopump on its
    side, whose end is a bolted cap."""
    def colour(u, v):
        ex, ey = PUMP_END
        if ex <= u < ex + 5 and ey <= v < ey + 5:
            r = math.hypot(u - ex - 2, v - ey - 2)
            return ramp(STEEL, 0.4 if r < 0.5 else 0.85 if r < 1.5 else 0.6)
        for first, rows, hw in STEEL_PARTS.values():
            if first <= v < first + rows:
                if first == STEEL_PARTS['pump'][0]:
                    # the pump lies on its side: round across its rows, lit from above
                    return ramp(STEEL, round_light((v + 0.5 - first - rows / 2) / hw))
                return ramp(STEEL, round_light((u + 0.5 - 8) / hw))
        return ramp(STEEL, 0.6)
    return painted(colour)


def computer_screen():
    """The Flight Computer's screen, in the top left 10 by 7: dim green glass, darker into its curved corners, with
    Earth low on the left, the moon high on the right, and the way between them."""
    marks = {(1, 4): 3, (2, 4): 3, (1, 5): 3, (2, 5): 3,
             (3, 3): 2, (4, 2): 2, (5, 2): 2, (6, 1): 2, (7, 1): 2, (8, 1): 4}
    corners = {(0, 0), (1, 0), (0, 1), (9, 0), (8, 0), (9, 1), (0, 6), (1, 6), (0, 5), (9, 6), (8, 6), (9, 5)}

    def colour(u, v):
        if (u, v) in marks:
            return PHOSPHOR[marks[u, v]]
        return PHOSPHOR[0] if (u, v) in corners else PHOSPHOR[1]
    return painted(colour)


def computer_keys():
    """Bakelite, mottled, for the screen's bezel and the keypad; the keys sit at the keypad's place, rows 2 and 3:
    eight cream keys and a red one to launch."""
    def colour(u, v, rng):
        if v in (2, 3):
            if u in (3, 4):
                return LAUNCH_KEY[1] if (u, v) == (3, 2) else LAUNCH_KEY[0]
            if u in (6, 8, 10, 12):
                return KEY if v == 2 else times(KEY, 0.9)
        return BAKELITE[1 + (rng.random() < 0.15) - (rng.random() < 0.15)]
    return painted(colour, 4612)


def rocket_textures():
    png = lambda img, name: G.save_png(img, G.asset('textures', 'block', name + '.png'))
    for glow, suffix in ((False, ''), (True, '_lit')):
        png(nozzle_texture(glow), 'rocket_engine_nozzle' + suffix)
        png(nozzle_mouth(glow), 'rocket_engine_nozzle_mouth' + suffix)
        png(nozzle_ledge(glow), 'rocket_engine_nozzle_ledge' + suffix)
    png(chamber_texture(), 'rocket_engine_chamber')
    png(engine_top(), 'rocket_engine_top')
    png(engine_steel(), 'rocket_engine_steel')
    png(computer_screen(), 'flight_computer_screen')
    png(computer_keys(), 'flight_computer_keys')


# ------------------------------------------------------------------------------------------------ the rocket's models

def el(frm, to, faces, light=False):
    e = {'from': list(frm), 'to': list(to), 'faces': faces}
    if light:
        # full bright, whatever the light round it: it glows
        e['forge_data'] = {'block_light': 15, 'sky_light': 15}
        e['shade'] = False
    return e


def f(tex, uv=None, cull=None):
    face = {'texture': tex}
    if uv is not None:
        face['uv'] = list(uv)
    if cull:
        face['cullface'] = cull
    return face


SIDES = ('north', 'south', 'east', 'west')


def nozzle_elements(glow, dy=0):
    """The bell, ring by ring, its throat at the top meeting the chamber above. Its mouth is a face of its own, so that
    it can glow; the ring's tops are its narrow ledges. Firing, all of it glows."""
    elements = []
    for y0, y1, hw in BELL:
        a, b = 8 - hw, 8 + hw
        faces = {d: f('#bell') for d in SIDES}
        if y1 < 16:
            faces['up'] = f('#ledge')
        elements.append(el((a, y0 + dy, a), (b, y1 + dy, b), faces, light=glow))
    elements.append(el((1, dy, 1), (15, dy, 15), {'down': f('#mouth')}, light=glow))
    return elements


def chamber_elements(dy=0):
    """
    The chamber over the bell: the throat, the flange it hangs the bell from, the copper chamber with its dome, the
    injector on top that the tanks above feed, and the turbopump on its west side. The small steel parts take their
    rows of the steel texture (STEEL_PARTS), so each is shaded round across its own width.
    """
    def band(part, a, b):
        first, rows, _ = STEEL_PARTS[part]
        return (a, first, b, first + rows)

    def steel(frm, to, part, ends=None):
        faces = {d: f('#steel', band(part, frm[0], to[0]) if d in ('north', 'south') else band(part, frm[2], to[2]))
                 for d in SIDES}
        if ends:
            faces.update(ends)
        return el((frm[0], frm[1] + dy, frm[2]), (to[0], to[1] + dy, to[2]), faces)

    pump_first = STEEL_PARTS['pump'][0]
    ex, ey = PUMP_END
    # the copper's sides are mapped where they stand in the block, given so that the item, which lifts the chamber
    # a block, maps them the same
    return [
        steel((5, 0, 5), (11, 2, 11), 'throat'),
        steel((4, 2, 4), (12, 3, 12), 'flange', {'down': f('#ledge')}),
        el((3, 3 + dy, 3), (13, 13 + dy, 13), {**{d: f('#chamber', (3, 3, 13, 13)) for d in SIDES},
                                               'down': f('#chamber', (3, 3, 13, 13)), 'up': f('#top')}),
        el((4, 13 + dy, 4), (12, 14.5 + dy, 12), {**{d: f('#chamber', (4, 1.5, 12, 3)) for d in SIDES},
                                                  'up': f('#top')}),
        steel((5.5, 14.5, 5.5), (10.5, 16, 10.5), 'injector', {'up': f('#top', cull='up')}),
        # the turbopump, lying along the chamber's west side
        el((1, 5.5 + dy, 5.5), (3, 10.5 + dy, 10.5), {
            'west': f('#steel', (ex, ey, ex + 5, ey + 5)),
            'north': f('#steel', (0, pump_first, 2, pump_first + 5)),
            'south': f('#steel', (0, pump_first, 2, pump_first + 5)),
            'up': f('#steel', (0, pump_first, 2, pump_first + 5), None),
            'down': f('#steel', (0, pump_first, 2, pump_first + 5))}),
    ]


def engine_textures(glow, particle='rocket_engine_chamber'):
    lit = '_lit' if glow else ''
    return {'particle': f'mcremix:block/{particle}', 'bell': f'mcremix:block/rocket_engine_nozzle{lit}',
            'mouth': f'mcremix:block/rocket_engine_nozzle_mouth{lit}',
            'ledge': f'mcremix:block/rocket_engine_nozzle_ledge{lit}', 'chamber': 'mcremix:block/rocket_engine_chamber',
            'top': 'mcremix:block/rocket_engine_top', 'steel': 'mcremix:block/rocket_engine_steel'}


def used(textures, elements):
    names = {'particle'} | {face['texture'][1:] for e in elements for face in e['faces'].values()}
    return {k: v for k, v in textures.items() if k in names}


def computer_elements():
    """
    The Flight Computer, facing north: an aluminium plinth, the console standing on its back two thirds, a Bakelite
    bezel round its screen and a Bakelite keypad in front, the launch key on its right as you face it. The screen is a
    face of its own, glowing.
    """
    C, P, K = '#casing', '#panel', '#keys'
    return [
        el((0, 0, 0), (16, 6, 16), {**{d: f(C, cull=d) for d in SIDES}, 'down': f(C, cull='down'), 'up': f(C)}),
        el((1, 6, 5), (15, 16, 15), {**{d: f(P) for d in SIDES}, 'up': f(P, cull='up')}),
        el((2, 7, 4.5), (14, 16, 5), {'north': f(K, (2, 6, 14, 15)), 'east': f(K, (0, 6, 0.5, 15)),
                                      'west': f(K, (0, 6, 0.5, 15)), 'down': f(K, (2, 6, 14, 6.5)),
                                      'up': f(K, (2, 6, 14, 6.5), 'up')}),
        el((3, 8, 4.45), (13, 15, 4.45), {'north': f('#screen', (0, 0, 10, 7))}, light=True),
        el((2, 6, 1), (14, 7, 5), {'up': f(K, (2, 1, 14, 5)), 'north': f(K, (2, 8, 14, 9)),
                                   'east': f(K, (1, 8, 5, 9)), 'west': f(K, (1, 8, 5, 9))}),
    ]


TWO_TALL_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -3.2, 0], 'scale': [0.4, 0.4, 0.4]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.18, 0.18, 0.18]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, -2.8, 0], 'scale': [0.35, 0.35, 0.35]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [0.25, 0.25, 0.25]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1.5, 0], 'scale': [0.28, 0.28, 0.28]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1.5, 0], 'scale': [0.28, 0.28, 0.28]}}


def rocket_models():
    model = lambda name, obj: G.write_json(G.asset('models', 'block', name + '.json'), obj)
    for glow, suffix in ((False, ''), (True, '_lit')):
        elements = nozzle_elements(glow)
        model('rocket_engine/nozzle' + suffix, {'parent': 'minecraft:block/block', 'ambientocclusion': False,
                                                'textures': used(engine_textures(glow, 'rocket_engine_nozzle'),
                                                                 elements),
                                                'elements': elements})
    elements = chamber_elements()
    model('rocket_engine/chamber', {'parent': 'minecraft:block/block', 'ambientocclusion': False,
                                    'textures': used(engine_textures(False), elements), 'elements': elements})
    G.write_json(G.asset('blockstates', 'rocket_engine.json'), {'variants': {
        'half=lower,lit=false': {'model': 'mcremix:block/rocket_engine/nozzle'},
        'half=lower,lit=true': {'model': 'mcremix:block/rocket_engine/nozzle_lit'},
        'half=upper': {'model': 'mcremix:block/rocket_engine/chamber'}}})
    # the item: the whole engine, the chamber on the bell, shrunk to fit a slot
    elements = nozzle_elements(False) + chamber_elements(16)
    G.write_json(G.asset('models', 'item', 'rocket_engine.json'), {
        'parent': 'minecraft:block/block', 'textures': used(engine_textures(False), elements), 'elements': elements,
        'display': TWO_TALL_DISPLAY})

    elements = computer_elements()
    model('flight_computer', {'parent': 'minecraft:block/block', 'textures': {
        'particle': 'mcremix:block/aluminium_casing', 'casing': 'mcremix:block/aluminium_casing',
        'panel': 'mcremix:block/aluminium_block', 'keys': 'mcremix:block/flight_computer_keys',
        'screen': 'mcremix:block/flight_computer_screen'}, 'elements': elements})
    G.write_json(G.asset('blockstates', 'flight_computer.json'), {'variants': {
        f'facing={facing}': ({'model': 'mcremix:block/flight_computer', 'y': y} if y else
                             {'model': 'mcremix:block/flight_computer'})
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    G.write_json(G.asset('models', 'item', 'flight_computer.json'), {'parent': 'mcremix:block/flight_computer'})


# ------------------------------------------------------------------------------------------------ the rocket's data

# kilograms a block, for RocketMass: what a rocket is built of. Anything not here is guessed from its sound and shape.
# Machines and casings are mostly air; a block of solid metal is a cubic metre of it.
ROCKET_MASS = {
    'mcremix:rocket_engine': 500,  # each half: a tonne an engine
    'mcremix:flight_computer': 100,
    '#create:seats': 20,
    'create:fluid_tank': 160,
    'mcremix:aluminium_fluid_tank': 50,
    'mcremix:steel_fluid_tank': 140,
    'mcremix:iron_fluid_tank': 140,
    'mcremix:brass_fluid_tank': 150,
    'create:andesite_casing': 400,
    'create:brass_casing': 500,
    'create:copper_casing': 500,
    'create:railway_casing': 500,
    'mcremix:aluminium_casing': 170,
    'mcremix:titanium_casing': 280,
    'mcremix:steel_casing': 500,
    'mcremix:iron_casing': 500,
    'mcremix:titanium_plating': 450,
    'mcremix:blue_tinted_titanium_plating': 450,
    'mcremix:gold_tinted_titanium_plating': 450,
    'mcremix:purple_tinted_titanium_plating': 450,
    'mcremix:steel_catwalk': 150,
    'mcremix:steel_catwalk_stairs': 150,
    'mcremix:aluminium_block': 2700,
    'mcremix:titanium_block': 4500,
    'mcremix:steel_block': 7850,
    'minecraft:iron_block': 7870,
    'minecraft:copper_block': 8960,
    'minecraft:gold_block': 19300,
    'minecraft:netherite_block': 20000,
    'minecraft:diamond_block': 3500,
    'minecraft:emerald_block': 2700,
    'minecraft:lapis_block': 2800,
    'minecraft:redstone_block': 5000,
    'minecraft:coal_block': 1400,
}


def rocket_ponder():
    """
    rocket/intro: a 5x5 plate and a rocket one block across in its middle: the engine's nozzle at (2,1,2) and chamber
    over it, a copper tank (liquid oxygen) and a steel tank (kerosene) on that, a seat on top, and the Flight Computer
    east of the seat facing west, its screen to the seat.
    """
    b = {}
    G.plate(b)
    b[(2, 1, 2)] = ('mcremix:rocket_engine', {'half': 'lower', 'lit': 'false'})
    b[(2, 2, 2)] = ('mcremix:rocket_engine', {'half': 'upper', 'lit': 'false'})
    b[(2, 3, 2)] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'}, G.lone_tank_nbt((2, 3, 2)))
    steel = dict(G.lone_tank_nbt((2, 4, 2)))
    steel['id'] = ('string', 'mcremix:steel_fluid_tank')
    b[(2, 4, 2)] = ('mcremix:steel_fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'}, steel)
    b[(2, 5, 2)] = ('create:white_seat', {})
    b[(3, 5, 2)] = ('mcremix:flight_computer', {'facing': 'west', 'powered': 'false'})
    G.save_structure('rocket/intro', (5, 7, 5), b)


def rocket_data():
    loot = lambda name, obj: G.write_json(G.data('mcremix', 'loot_tables', 'blocks', name + '.json'), obj)
    # one engine for its two halves: only the bell drops it, breaking the chamber breaks the bell with it
    loot('rocket_engine', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0,
                   'entries': [{'type': 'minecraft:item', 'name': 'mcremix:rocket_engine'}],
                   'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'mcremix:rocket_engine',
                                   'properties': {'half': 'lower'}},
                                  {'condition': 'minecraft:survives_explosion'}]}]})
    loot('flight_computer', G.loot_self('flight_computer'))
    G.write_json(G.data('mcremix', 'rocket_mass', 'default.json'), {'blocks': ROCKET_MASS})


# ------------------------------------------------------------------------------------------------ recipes

def recipes():
    # oxygen squeezed hot for the liquefier, as air and nitrogen are: from 256 RPM, 100 mB every 10 ticks
    G.recipe('pressurizing/hot_compressed_oxygen', {
        'type': 'mcremix:pressurizing', 'heat': 'cold', 'min_speed': 256, 'processingTime': 10,
        'ingredients': [fluid('oxygen', 100)], 'results': [fluid('hot_compressed_oxygen', 100)]})

    # the rocket engine: a spark plug to light it, a pump to feed it, a copper chamber, a titanium throat and a steel
    # bell
    G.recipe('mechanical_crafting/rocket_engine', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True,
        'key': {'S': item('spark_plug'), 'C': {'tag': 'forge:plates/copper'}, 'P': item('create:mechanical_pump'),
                'T': {'tag': 'forge:plates/titanium'}, 'E': {'tag': 'forge:plates/steel'}},
        'pattern': [' S ', 'CPC', 'CCC', 'TET', 'E E'], 'result': item('rocket_engine')})
    G.recipe('flight_computer', {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': [' C ', 'BIB', 'BAB'],
        'key': {'C': item('powergrid:crt'), 'I': item('powergrid:integrated_circuit'), 'B': item('bakelite'),
                'A': item('aluminium_casing')},
        'result': item('flight_computer')})

    shaped = lambda name, pattern, key, count=1: G.recipe(name, {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': key,
        'result': item(name, count)})
    smelt = lambda name, ingredient, result, xp=0.1: G.recipe(f'smelting/{name}', {
        'type': 'minecraft:smelting', 'category': 'blocks', 'ingredient': item(ingredient),
        'result': result if ':' in result else f'mcremix:{result}', 'experience': xp, 'cookingtime': 200})
    smelt('anorthosite', 'cobbled_anorthosite', 'anorthosite')
    # regolith is mostly glass-forming rock dust: it fires into glass, the moon having no sand
    smelt('glass_from_regolith', 'regolith', 'minecraft:glass')
    smelt('glass_from_dark_regolith', 'dark_regolith', 'minecraft:glass')
    shaped('polished_anorthosite', ['##', '##'], {'#': item('anorthosite')}, 4)
    shaped('anorthosite_bricks', ['##', '##'], {'#': item('polished_anorthosite')}, 4)
    for family, full, shapes in SHAPES:
        base = item(full)
        if 'stairs' in shapes:
            shaped(family + '_stairs', ['#  ', '## ', '###'], {'#': base}, 4)
        if 'slab' in shapes:
            shaped(family + '_slab', ['###'], {'#': base}, 6)
        if 'wall' in shapes:
            shaped(family + '_wall', ['###', '###'], {'#': base}, 6)
    cut = lambda source, result, count=1: G.recipe(f'stonecutting/{result}_from_{source}', {
        'type': 'minecraft:stonecutting', 'ingredient': item(source), 'result': f'mcremix:{result}', 'count': count})
    for result in ('polished_anorthosite', 'anorthosite_bricks', 'polished_anorthosite_stairs',
                   'anorthosite_brick_stairs', 'anorthosite_brick_wall'):
        cut('anorthosite', result)
    for result, count in (('polished_anorthosite_slab', 2), ('anorthosite_brick_slab', 2)):
        cut('anorthosite', result, count)
    for result, count in (('cobbled_anorthosite_stairs', 1), ('cobbled_anorthosite_slab', 2),
                          ('cobbled_anorthosite_wall', 1)):
        cut('cobbled_anorthosite', result, count)
    for result, count in (('anorthosite_bricks', 1), ('anorthosite_brick_stairs', 1), ('anorthosite_brick_slab', 2),
                          ('anorthosite_brick_wall', 1), ('polished_anorthosite_stairs', 1),
                          ('polished_anorthosite_slab', 2)):
        cut('polished_anorthosite', result, count)
    for result, count in (('anorthosite_brick_stairs', 1), ('anorthosite_brick_slab', 2), ('anorthosite_brick_wall', 1)):
        cut('anorthosite_bricks', result, count)


# ------------------------------------------------------------------------------------------------ tags

def tags():
    D.add_tag('mcremix', 'fluids', 'cryogenic', ['mcremix:liquid_oxygen'])
    D.add_tag('minecraft', 'blocks', 'mineable/shovel', ['mcremix:regolith', 'mcremix:dark_regolith'])
    rock = [f'mcremix:{name}' for name, _, _ in ROCKS]
    shapes = shaped_ids()
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', rock + shapes['stairs'] + shapes['slab'] + shapes['wall']
              + ['mcremix:rocket_engine', 'mcremix:flight_computer'])
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', ['mcremix:rocket_engine'])
    # a burning engine is Blazing (HeatSources reads its lit property): aluminium beside it melts
    D.add_tag('mcremix', 'blocks', 'heat_sources/blazing', ['mcremix:rocket_engine'])
    for kind in ('blocks', 'items'):
        D.add_tag('minecraft', kind, 'stairs', shapes['stairs'])
        D.add_tag('minecraft', kind, 'slabs', shapes['slab'])
        D.add_tag('minecraft', kind, 'walls', shapes['wall'])
    # stone tools and kilns can be made on the moon
    D.add_tag('minecraft', 'items', 'stone_tool_materials', ['mcremix:cobbled_anorthosite'])
    D.add_tag('minecraft', 'items', 'stone_crafting_materials', ['mcremix:cobbled_anorthosite'])
    D.add_tag('forge', 'items', 'cobblestone', ['mcremix:cobbled_anorthosite'])
    D.add_tag('forge', 'blocks', 'cobblestone', ['mcremix:cobbled_anorthosite'])


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'block.mcremix.expansion_valve.tooltip.summary': (
            'Where gases are _liquefied_. Pipe _compressed air_, _nitrogen_ or _oxygen_ into any _side_: it expands '
            'through the valve and a _fifth_ of it turns _liquid_, coming out of the _bottom_. The rest comes out of '
            'the _top_ as the gas again, cold: pipe it back into the _Pressurizer_ to go round again. With nothing on '
            'its top, that gas is _let go_. Like all aluminium it _never rusts_, and _melts_ with anything _Hot_ '
            'beside it.'),
        'mcremix.jei.info.liquid_oxygen': (
            'Made by squeezing oxygen in a Pressurizer, cooling it on coolant in a steel condenser and letting it '
            'through an expansion valve, as liquid air is. A rocket engine burns kerosene in it. Steel, iron and PVC '
            'crack with it in them; copper, aluminium and glass take it. Spilt, it boils away in a moment into oxygen, '
            'freezing water beside it.'),
        # the moon
        'block.mcremix.regolith': 'Regolith',
        'block.mcremix.regolith.tooltip.summary': (
            "The moon's _grey dust_. Walk on it and your _footprints_ stay: there's no wind to blow them away. Fires "
            'into _glass_.'),
        'block.mcremix.dark_regolith': 'Dark Regolith',
        'block.mcremix.dark_regolith.tooltip.summary': (
            "The dust of the moon's _dark plains_, ground out of the _basalt_ under it. _Ilmenite_ lies in beds a few "
            'blocks down. Fires into _glass_.'),
        'block.mcremix.anorthosite': 'Anorthosite',
        'block.mcremix.anorthosite.tooltip.summary': (
            "The bright rock of the moon's _highlands_, nearly all one white feldspar."),
        'block.mcremix.cobbled_anorthosite': 'Cobbled Anorthosite',
        'block.mcremix.cobbled_anorthosite_stairs': 'Cobbled Anorthosite Stairs',
        'block.mcremix.cobbled_anorthosite_slab': 'Cobbled Anorthosite Slab',
        'block.mcremix.cobbled_anorthosite_wall': 'Cobbled Anorthosite Wall',
        'block.mcremix.polished_anorthosite': 'Polished Anorthosite',
        'block.mcremix.polished_anorthosite_stairs': 'Polished Anorthosite Stairs',
        'block.mcremix.polished_anorthosite_slab': 'Polished Anorthosite Slab',
        'block.mcremix.anorthosite_bricks': 'Anorthosite Bricks',
        'block.mcremix.anorthosite_brick_stairs': 'Anorthosite Brick Stairs',
        'block.mcremix.anorthosite_brick_slab': 'Anorthosite Brick Slab',
        'block.mcremix.anorthosite_brick_wall': 'Anorthosite Brick Wall',
        'biome.mcremix.lunar_highlands': 'Lunar Highlands',
        'biome.mcremix.lunar_mare': 'Lunar Mare',
        'death.attack.mcremix.vacuum': '%1$s ran out of air',
        'death.attack.mcremix.vacuum.player': '%1$s ran out of air while fighting %2$s',
        'mcremix.moon.no_fire': 'Nothing burns without air',
        # the rocket
        'block.mcremix.rocket_engine': 'Rocket Engine',
        'block.mcremix.rocket_engine.tooltip.summary': (
            'Burns _kerosene_ in _liquid oxygen_ for _600 kN_ of thrust: enough to lift a rocket of up to _55 '
            'tonnes_ off the ground. _Glue_ it under a rocket with tanks of both, a _seat_ and a _Flight Computer_. '
            "_Blazing_ hot while it burns, so keep _aluminium_ away from it."),
        # JEI's Furnace heat page notes when it heats from below (0.46.1)
        'mcremix.jei.below.rocket_engine': 'Only while it burns, from three seconds before lift-off',
        'block.mcremix.rocket_engine.tooltip.condition1': 'Burning',
        'block.mcremix.rocket_engine.tooltip.behaviour1': (
            "Drinks _73 mB_ of kerosene and _130 mB_ of liquid oxygen a second from the rocket's tanks: nearly _two "
            'parts oxygen to one_. Whatever is under it gets _scorched_.'),
        'block.mcremix.flight_computer': 'Flight Computer',
        'block.mcremix.flight_computer.tooltip.summary': (
            "A rocket's brains: everything _glued_ to it flies with it. Wear _Goggles_ to see whether the rocket can "
            'make the trip, and why not; _sneak_ for the whole flight plan.'),
        'block.mcremix.flight_computer.tooltip.condition1': 'Launching',
        'block.mcremix.flight_computer.tooltip.behaviour1': (
            'Sit in the rocket and _use_ it, or give it a _redstone signal_, to start a _10 second_ countdown. Use it '
            'again to _hold_.'),
        'block.mcremix.flight_computer.tooltip.condition2': 'Flying',
        'block.mcremix.flight_computer.tooltip.behaviour2': (
            'It flies itself, from Earth to the _moon_ or back, and lands at the _same spot_ on the other side. Bring '
            'fuel for the _way home_.'),
        'entity.mcremix.rocket': 'Rocket',
        'mcremix.goggles.flight_computer.ready.to_moon': 'Ready for the moon',
        'mcremix.goggles.flight_computer.ready.to_earth': 'Ready to fly home',
        'mcremix.goggles.flight_computer.not_ready': 'Not ready to launch:',
        'mcremix.goggles.flight_computer.mass': 'Mass: %s t full, %s t empty',
        'mcremix.goggles.flight_computer.thrust': 'Engines: %2$s, thrust %1$s kN',
        'mcremix.goggles.flight_computer.lift': 'Thrust to weight: %s on Earth, %s on the moon',
        'mcremix.goggles.flight_computer.delta_v.to_moon': 'Delta-v: %s of %s m/s to the moon',
        'mcremix.goggles.flight_computer.delta_v.to_earth': 'Delta-v: %s of %s m/s home',
        'mcremix.goggles.flight_computer.fuel': 'Kerosene %s mB, liquid oxygen %s mB',
        'mcremix.goggles.flight_computer.seats': 'Seats: %s of %s taken',
        'mcremix.goggles.flight_computer.climb': 'Climb: %s s, %s m/s',
        'mcremix.goggles.flight_computer.crossing': 'Crossing: %s m/s',
        'mcremix.goggles.flight_computer.landing': 'Landing: %s s, %s m/s',
        'mcremix.goggles.flight_computer.blocks': '%s blocks: %s t of rocket, %s t of fluid, %s t of cargo and crew',
        'mcremix.goggles.flight_computer.counting': 'Lift-off in %s',
        'mcremix.goggles.flight_computer.surveying': 'Sizing up the rocket...',
        'mcremix.rocket.problem.assembly': "Can't put the rocket together: %s",
        'mcremix.rocket.problem.nowhere': 'Rockets only fly between Earth and the moon',
        'mcremix.rocket.problem.no_engine': 'No Rocket Engine glued on',
        'mcremix.rocket.problem.no_crew': 'Nobody aboard: someone has to sit in a seat',
        'mcremix.rocket.problem.fires_into': 'The engine at %s fires into the rocket',
        'mcremix.rocket.problem.aluminium': 'Aluminium at %s would melt beside an engine',
        'mcremix.rocket.problem.blocked': "Something's in the way above, at %s",
        'mcremix.rocket.problem.too_heavy': 'Too heavy to lift off: thrust to weight %s, needs %s',
        'mcremix.rocket.problem.short': 'Not enough fuel: %s of %s m/s',
        'mcremix.rocket.problem.cant_land': 'Too heavy to land softly: it would hit at %s m/s',
        'mcremix.rocket.problem.spare_kerosene': "%s mB of kerosene won't burn: not enough liquid oxygen for it",
        'mcremix.rocket.problem.spare_oxygen': "%s mB of liquid oxygen won't burn: not enough kerosene for it",
        'mcremix.rocket.problem.one_way': 'Not enough fuel left for the trip home',
        'mcremix.rocket.held': 'Launch held',
        'mcremix.rocket.ready_to_board': 'Ready: sit in the rocket and use this, or give it a redstone signal',
        'mcremix.rocket.countdown': 'Lift-off in %s',
        'mcremix.rocket.aborted': 'Launch aborted: %s',
        'mcremix.rocket.ignition': 'Ignition',
        'mcremix.rocket.lift_off': 'Lift-off!',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
