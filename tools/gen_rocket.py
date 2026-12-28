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

The rocket (0.47.0, Taran's card answer "Sections stacked as a multiblock"): six blocks, each a section three blocks
across placed whole, stacked on a launch pad. gen_rocket_looks.py draws them; this file gives them their recipes,
loot, tags, text and Ponder schematic.
"""
import math
import random

from PIL import Image

import gen_colours as C
import gen_decor as D
import gen_ores as O
import gen_rocket_looks

G = None  # gen_assets, set by run()


def run(gen):
    global G
    G = gen
    moon_textures()
    moon_models()
    moon_data()
    gen_rocket_looks.run(gen)
    rocket_data()
    rocket_ponder()
    recipes()
    tags()
    lang()


def fluid(name, amount):
    return {'fluid': name if ':' in name else f'esoterra_core:{name}', 'amount': amount}


def item(name, count=1):
    return G.item(name if ':' in name else f'esoterra_core:{name}', count)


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
        tex = f'esoterra_core:block/{name}'
        write_model(name, 'minecraft:block/cube_all', {'all': tex})
        write_model(name + '_footprints', 'minecraft:block/cube_bottom_top',
                    {'top': tex + '_footprints', 'side': tex, 'bottom': tex})
        # plain dust turned at random, as sand is, so it doesn't tile; prints point the way the walker went
        variants = {'footprints=none': [{'model': f'esoterra_core:block/{name}', 'y': y} if y else
                                        {'model': f'esoterra_core:block/{name}'} for y in (0, 90, 180, 270)]}
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v = {'model': f'esoterra_core:block/{name}_footprints'}
            if y:
                v['y'] = y
            variants[f'footprints={facing}'] = v
        G.write_json(G.asset('blockstates', name + '.json'), {'variants': variants})
        G.write_json(G.asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{name}'})
    for name, _, _ in ROCKS:
        write_model(name, 'minecraft:block/cube_all', {'all': f'esoterra_core:block/{name}'})
        G.write_json(G.asset('blockstates', name + '.json'), {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        G.write_json(G.asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{name}'})
    for family, full, shapes in SHAPES:
        tex = f'esoterra_core:block/{full}'
        faces = {'bottom': tex, 'top': tex, 'side': tex}
        if 'stairs' in shapes:
            write_model(family + '_stairs', 'minecraft:block/stairs', faces)
            write_model(family + '_stairs_inner', 'minecraft:block/inner_stairs', faces)
            write_model(family + '_stairs_outer', 'minecraft:block/outer_stairs', faces)
            G.write_json(G.asset('blockstates', family + '_stairs.json'),
                         G.stairs_states(f'esoterra_core:block/{family}_stairs'))
            G.write_json(G.asset('models', 'item', family + '_stairs.json'),
                         {'parent': f'esoterra_core:block/{family}_stairs'})
        if 'slab' in shapes:
            write_model(family + '_slab', 'minecraft:block/slab', faces)
            write_model(family + '_slab_top', 'minecraft:block/slab_top', faces)
            G.write_json(G.asset('blockstates', family + '_slab.json'), {'variants': {
                'type=bottom': {'model': f'esoterra_core:block/{family}_slab'},
                'type=top': {'model': f'esoterra_core:block/{family}_slab_top'},
                'type=double': {'model': f'esoterra_core:block/{full}'}}})
            G.write_json(G.asset('models', 'item', family + '_slab.json'), {'parent': f'esoterra_core:block/{family}_slab'})
        if 'wall' in shapes:
            for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'),
                                   ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
                write_model(family + '_wall' + suffix, f'minecraft:block/{parent}', {'wall': tex})
            G.write_json(G.asset('blockstates', family + '_wall.json'), G.wall_states(f'esoterra_core:block/{family}_wall'))
            G.write_json(G.asset('models', 'item', family + '_wall.json'),
                         {'parent': f'esoterra_core:block/{family}_wall_inventory'})


def shaped_ids():
    """Every stairs, slab and wall of the family, by shape."""
    return {shape: [f'esoterra_core:{family}_{shape}' for family, _, shapes in SHAPES if shape in shapes]
            for shape in ('stairs', 'slab', 'wall')}


# ------------------------------------------------------------------------------------------------ the moon's data

def slab_loot(name):
    return {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:item', 'name': f'esoterra_core:{name}',
            'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False,
                           'conditions': [{'condition': 'minecraft:block_state_property',
                                           'block': f'esoterra_core:{name}', 'properties': {'type': 'double'}}]},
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
    loot = lambda name, obj: G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), obj)
    for name in ('regolith', 'dark_regolith', 'cobbled_anorthosite', 'polished_anorthosite', 'anorthosite_bricks'):
        loot(name, G.loot_self(name))
    # anorthosite breaks into cobbles, as stone does, but for silk touch
    loot('anorthosite', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': 'esoterra_core:anorthosite', 'conditions': [{
                'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{
                    'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}]},
            {'type': 'minecraft:item', 'name': 'esoterra_core:cobbled_anorthosite',
             'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}]}]})
    for shape, ids in shaped_ids().items():
        for full_id in ids:
            name = full_id.split(':')[1]
            loot(name, slab_loot(name) if shape == 'slab' else G.loot_self(name))

    # the dimension: from bedrock at y 0 up 256, ultrawarm so water boils away as in the Nether, beds working
    G.write_json(G.data('esoterra_core', 'dimension_type', 'moon.json'), {
        'ambient_light': 0.0, 'bed_works': True, 'coordinate_scale': 1.0, 'effects': 'esoterra_core:moon',
        'has_ceiling': False, 'has_raids': False, 'has_skylight': True, 'height': 256,
        'infiniburn': '#minecraft:infiniburn_overworld', 'logical_height': 256, 'min_y': 0,
        'monster_spawn_block_light_limit': 0, 'monster_spawn_light_level': 0, 'natural': True,
        'piglin_safe': False, 'respawn_anchor_works': False, 'ultrawarm': True})
    G.write_json(G.data('esoterra_core', 'dimension', 'moon.json'), {
        'type': 'esoterra_core:moon',
        'generator': {'type': 'esoterra_core:moon', 'biome_source': {
            'type': 'esoterra_core:moon', 'highlands': 'esoterra_core:lunar_highlands', 'plains': 'esoterra_core:lunar_mare'}}})
    G.write_json(G.data('esoterra_core', 'worldgen', 'biome', 'lunar_highlands.json'), biome(0))
    G.write_json(G.data('esoterra_core', 'worldgen', 'biome', 'lunar_mare.json'), biome(0))
    # running out of air where there is none: like drowning, it goes through armour and doesn't knock you back
    G.write_json(G.data('esoterra_core', 'damage_type', 'vacuum.json'), {
        'effects': 'drowning', 'exhaustion': 0.0, 'message_id': 'esoterra_core.vacuum', 'scaling': 'never'})
    D.add_tag('minecraft', 'damage_type', 'bypasses_armor', ['esoterra_core:vacuum'])
    D.add_tag('minecraft', 'damage_type', 'no_impact', ['esoterra_core:vacuum'])


# ------------------------------------------------------------------------------------------------ the rocket's data

# the rocket's sections: block, (height, the core part that drops it, faces a way)
SECTIONS = {
    # its flame trench runs the way it faces, out of vents in that side and the one opposite (0.54.0)
    'launch_pad': (1, 4, True),
    'rocket_engine': (2, 4, False),
    'rocket_kerosene_tank': (2, 4, False),
    'rocket_oxygen_tank': (2, 4, False),
    'rocket_hydrogen_tank': (2, 4, False),
    'rocket_decoupler': (1, 4, False),
    'rocket_cargo_hold': (2, 4, True),
    'rocket_nose': (5, 13, True),
}


def section_blocks(b, name, y, facing='west', origin=(2, 2), **props):
    """A whole section into a Ponder schematic, its lowest north-west corner at (x, y, z) for an origin (x, z)."""
    height, _, faces = SECTIONS[name]
    x0, z0 = origin
    for part in range(9 * height):
        state = {'part': str(part), **props}
        if faces:
            state['facing'] = facing
        b[(x0 + part % 3, y + part // 9, z0 + part // 3 % 3)] = (f'esoterra_core:{name}', state)


def stack_blocks(b, y, *names, **props):
    """Sections one over another from {@code y} up, each as section_blocks sets it; the engines unlit. The top's y."""
    for name in names:
        extra = dict(lit='false', heat='0', crumpled='false') if name == 'rocket_engine' else {}
        section_blocks(b, name, y, **extra, **props)
        y += SECTIONS[name][0]
    return y


def rocket_ponder():
    """
    rocket/intro: a 7 by 7 plate with a launch pad in its middle, its vents north and south, and a rocket stacked on
    it: engine, a kerosene tank, two oxygen tanks, a cargo hold and the nose, the hold's door and the nose's hatch
    facing west, to the viewer. Kerosene comes into the pad's west side in steel, liquid oxygen beside it in aluminium.

    rocket/stages (0.54.0): the same plate and pad under a rocket of two stages: an engine, a kerosene tank and two
    oxygen tanks, a decoupler; an engine, two hydrogen tanks and an oxygen tank over it; and the nose.

    rocket/landing (0.54.0): a 7 by 7 plate of moon dust and a rocket standing on it, engine, a kerosene tank, two
    oxygen tanks and the nose; two anorthosite boulders at the back.

    fusion_heater/intro (0.54.0): a 5 by 5 plate, a fusion heater under one corner of a 2 by 2 boiler with a steam
    engine on its north side and the engine's shaft, as the Furnace's boiler scene has them; steel piers under the
    boiler's other corners, and a steel pipe bringing helium-3 into the heater's west side.
    """
    # kerosene in steel; liquid oxygen and hydrogen, which would crack steel, in aluminium
    def fuel_lines(b):
        for x in (0, 1):
            b[(x, 1, 2)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'east', 'west')
            b[(x, 1, 4)] = G.axis_pipe('esoterra_core:aluminium_fluid_pipe', 'east', 'west')

    b = {}
    G.plate(b, 7, 'plant')
    section_blocks(b, 'launch_pad', 1, 'north', powered='false')
    stack_blocks(b, 2, 'rocket_engine', 'rocket_kerosene_tank', 'rocket_oxygen_tank', 'rocket_oxygen_tank',
                 'rocket_cargo_hold', 'rocket_nose')
    fuel_lines(b)
    G.lamp_post(b, 0, 6)
    G.lamp_post(b, 6, 0)
    G.save_structure('rocket/intro', (7, 17, 7), b)

    b = {}
    G.plate(b, 7, 'plant')
    section_blocks(b, 'launch_pad', 1, 'north', powered='false')
    top = stack_blocks(b, 2, 'rocket_engine', 'rocket_kerosene_tank', 'rocket_oxygen_tank', 'rocket_oxygen_tank',
                       'rocket_decoupler', 'rocket_engine', 'rocket_hydrogen_tank', 'rocket_hydrogen_tank',
                       'rocket_oxygen_tank', 'rocket_nose')
    G.lamp_post(b, 0, 6)
    G.lamp_post(b, 6, 0)
    G.save_structure('rocket/stages', (7, top, 7), b)

    b = {}
    G.plate(b, 7, 'moon')
    top = stack_blocks(b, 1, 'rocket_engine', 'rocket_kerosene_tank', 'rocket_oxygen_tank', 'rocket_oxygen_tank',
                       'rocket_nose')
    G.prop(b, (6, 1, 4), ('esoterra_core:anorthosite', {}))
    G.prop(b, (5, 1, 6), ('esoterra_core:cobbled_anorthosite', {}))
    G.prop(b, (6, 1, 5), ('esoterra_core:cobbled_anorthosite_slab', {'type': 'bottom', 'waterlogged': 'false'}))
    G.save_structure('rocket/landing', (7, top, 7), b)

    b = {}
    G.plate(b, 5, 'plant')
    b[(3, 1, 3)] = ('esoterra_core:fusion_heater', {'lit': 'false'})
    controller = (3, 2, 3)
    for x in (3, 4):
        for z in (3, 4):
            pos = (x, 2, z)
            nbt = {'id': ('string', 'create:fluid_tank'), 'LastKnownPos': G.block_pos_nbt(pos),
                   'Luminosity': ('int', 0),
                   'Boiler': ('compound', {'Supply': ('float', 0.0), 'ActiveHeat': ('int', 0),
                                           'PassiveHeat': ('byte', 0), 'Engines': ('int', 1 if pos == controller else 0),
                                           'Whistles': ('int', 0), 'Update': ('byte', 0)})}
            if pos == controller:
                nbt.update({'Size': ('int', 2), 'Height': ('int', 1), 'Window': ('byte', 0),
                            'TankContent': ('compound', {'FluidName': ('string', 'minecraft:water'),
                                                         'Amount': ('int', 16000)})})
            else:
                nbt['Controller'] = G.block_pos_nbt(controller)
            b[pos] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'plain'}, nbt)
    b[(3, 2, 2)] = ('create:steam_engine', {'face': 'wall', 'facing': 'north', 'waterlogged': 'false'},
                    {'id': ('string', 'create:steam_engine'), 'ScrollValue': ('int', 0)})
    b[(3, 2, 0)] = ('create:powered_shaft', {'axis': 'x', 'waterlogged': 'false'},
                    {'id': ('string', 'create:powered_shaft'), 'Direction': ('int', 1),
                     'EnginePos': G.block_pos_nbt((0, 0, -2)), 'EnginePower': ('float', 0.0),
                     'EngineType': ('string', 'create:steam_engine')})
    for x in (0, 1, 2):
        b[(x, 1, 3)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'east', 'west')
    for pier in ((4, 1, 3), (3, 1, 4), (4, 1, 4)):
        G.prop(b, pier, ('create:industrial_iron_block', {}))
    G.lamp_post(b, 4, 0)
    G.prop(b, (0, 1, 4), G.barrel())
    G.prop(b, (1, 1, 4), G.barrel('north'))
    G.save_structure('fusion_heater/intro', (5, 4, 5), b)


def rocket_data():
    loot = lambda name, obj: G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), obj)
    # a section drops once, from whichever part is broken: the rest go with it, dropping nothing (a player's break
    # drops from the core instead), so a drill or an explosion that takes one part still leaves the section's item.
    # Not the pad: since 0.70.0 it forms from steel casing round andesite bars, and each of its blocks drops what was
    # built into its place, in code
    for name in SECTIONS:
        if name != 'launch_pad':
            loot(name, G.loot_self(name))
    loot('fusion_heater', G.loot_self('fusion_heater'))
    # an engine whose legs crumpled stays crumpled as an item, set down again crumpled, until it's mended (0.54.0);
    # a whole one drops plain, stacking with new ones
    engine = G.loot_self('rocket_engine')
    engine['pools'][0]['entries'][0]['functions'] = [{
        'function': 'minecraft:copy_state', 'block': 'esoterra_core:rocket_engine', 'properties': ['crumpled'],
        'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'esoterra_core:rocket_engine',
                        'properties': {'crumpled': 'true'}}]}]
    loot('rocket_engine', engine)


# ------------------------------------------------------------------------------------------------ recipes

def recipes():
    # oxygen squeezed hot for the liquefier, as air and nitrogen are: from 256 RPM, 100 mB every 10 ticks
    # hydrogen the same way (0.54.0), the valve taking it only with liquid nitrogen chilling it first
    for gas in ('oxygen', 'hydrogen'):
        G.recipe(f'pressurizing/hot_compressed_{gas}', {
            'type': 'esoterra_core:pressurizing', 'heat': 'cold', 'min_speed': 256, 'processingTime': 10,
            'ingredients': [fluid(gas, 100)], 'results': [fluid(f'hot_compressed_{gas}', 100)]})

    # the rocket's sections but the pad (formed from its blocks since 0.70.0), each built on the mechanical crafter. No
    # copper (Taran, 0.47.1): titanium in its place.
    crafted = lambda name, pattern, key: G.recipe(f'mechanical_crafting/{name}', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True, 'key': key, 'pattern': pattern,
        'result': item(name)})
    plates = lambda metal: {'tag': f'forge:plates/{metal}'}
    # Since 0.71.2 (Taran: "Can you make bigger recipes for rocket parts using the mechanical crafter?") each section's
    # recipe is a side view of it, seven crafters wide and as tall as the section is (three rows a block, near enough):
    # the decoupler three, the tanks and the hold five, the engine seven, the nose nine. Each is drawn in its section's
    # own skin, the hull 0.63.0 had built round its item (titanium plating, steel or aluminium casing, wool), between
    # the brass bands its joints wear, round what works inside it. Blanks only at the edges, as Create's own crafter
    # recipes have, so an array never needs a crafter covered in its middle.
    plating, steel_casing = item('titanium_plating'), item('steel_casing')
    band = ' BBBBB '
    # the engine: kerosene through steel and liquid oxygen through aluminium (steel cracks in the cold), each to its
    # own pump, either side of the spark plug that lights the titanium chamber; the steel bell flares out under it
    # between fins of titanium plating, all hung in a steel-cased frame
    crafted('rocket_engine', [band, 'KIPSpiK', 'KKtttKK', 'TKKtKKT', 'TKEEEKT', 'TEEEEET', 'TEE EET'],
            {'B': plates('brass'), 'K': steel_casing, 'I': item('steel_fluid_pipe'),
             'P': item('steel_mechanical_pump'), 'S': item('spark_plug'), 'p': item('aluminium_mechanical_pump'),
             'i': item('aluminium_fluid_pipe'), 't': plates('titanium'), 'T': plating, 'E': plates('steel')})
    # the tanks: a skin round three fluid tanks, a pipe out the bottom band to feed the engine. Kerosene's in
    # titanium with steel tanks and pipe; liquid oxygen's in aluminium casing, aluminium inside too, as the cold wants
    crafted('rocket_kerosene_tank', [band, 'TTTTTTT', 'TTFFFTT', 'TTTTTTT', ' BBIBB '],
            {'B': plates('brass'), 'T': plating, 'F': item('steel_fluid_tank'), 'I': item('steel_fluid_pipe')})
    crafted('rocket_oxygen_tank', [band, 'AAAAAAA', 'AAFFFAA', 'AAAAAAA', ' BBIBB '],
            {'B': plates('brass'), 'A': item('aluminium_casing'), 'F': item('aluminium_fluid_tank'),
             'I': item('aluminium_fluid_pipe')})
    # liquid hydrogen's tank aluminium quilted in wool (0.54.0): blankets round an aluminium wall and its tanks
    crafted('rocket_hydrogen_tank', [band, 'WWWWWWW', 'WAFFFAW', 'WWWWWWW', ' BBIBB '],
            {'B': plates('brass'), 'W': {'tag': 'minecraft:wool'}, 'A': plates('aluminium'),
             'F': item('aluminium_fluid_tank'), 'I': item('aluminium_fluid_pipe')})
    # the decoupler (0.54.0): two titanium flanges bolted in brass, each bolt a charge of gunpowder (it parts with a
    # bang), pistons at its rim to push the stages apart and precision mechanisms to time it
    crafted('rocket_decoupler', ['TBTBTBT', 'NGMGMGN', 'TBTBTBT'],
            {'T': plating, 'B': plates('brass'), 'N': item('minecraft:piston'), 'G': {'tag': 'forge:gunpowder'},
             'M': item('create:precision_mechanism')})
    # the hold: a steel-cased double chest, a bulkhead between its halves and brass funnels at its hatches, as funnels
    # and chutes reach it from any side
    crafted('rocket_cargo_hold', [band, 'KKKKKKK', 'KFCKCFK', 'KKKKKKK', band],
            {'B': plates('brass'), 'K': steel_casing, 'F': item('create:brass_funnel'),
             'C': {'tag': 'forge:chests/wooden'}})
    # the nose: a titanium cone to a brass tip over its brass band, and the cabin under it, the circuit that does the
    # sums over the screen that counts down, a porthole either side, three seats abreast
    crafted('rocket_nose', ['   B   ', '   T   ', '  TTT  ', ' TTTTT ', 'BBBBBBB', 'TTTXTTT', 'TOTRTOT', 'TTSSSTT',
                            'BBBBBBB'],
            {'B': plates('brass'), 'T': plating, 'X': item('powergrid:integrated_circuit'),
             'O': item('minecraft:glass_pane'), 'R': item('powergrid:crt'), 'S': {'tag': 'create:seats'}})

    shaped = lambda name, pattern, key, count=1: G.recipe(name, {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': key,
        'result': item(name, count)})
    smelt = lambda name, ingredient, result, xp=0.1: G.recipe(f'smelting/{name}', {
        'type': 'minecraft:smelting', 'category': 'blocks', 'ingredient': item(ingredient),
        'result': result if ':' in result else f'esoterra_core:{result}', 'experience': xp, 'cookingtime': 200})
    smelt('anorthosite', 'cobbled_anorthosite', 'anorthosite')
    # regolith is mostly glass-forming rock dust: it fires into glass, the moon having no sand
    smelt('glass_from_regolith', 'regolith', 'minecraft:glass')
    smelt('glass_from_dark_regolith', 'dark_regolith', 'minecraft:glass')
    # helium-3 (0.54.0): billions of years of the solar wind left it in the moon's dust, and a Blazing fire drives it out
    # as the dust fires, more from the plains' dark dust, as real mare soil holds more. A Furnace only Hot makes the
    # glass alone, as a cold furnace does
    for name, helium in (('regolith', 10), ('dark_regolith', 25)):
        G.firing(f'glass_from_{name}', item(name), 'minecraft:glass', 'hot', 200)
        G.firing(f'helium_3_from_{name}', item(name), 'minecraft:glass', 'blazing', 200,
                 byproduct=('esoterra_core:helium_3', helium))
    # the fusion heater: an aluminium vessel in a titanium casing, magnets round it to hold the plasma and a circuit
    # to keep it lit
    crafted('fusion_heater', ['TMT', 'MAM', 'TCT'],
            {'T': plates('titanium'), 'M': item('powergrid:magnet'), 'A': item('aluminium_fluid_tank'),
             'C': item('powergrid:integrated_circuit')})
    # the moon's, or any other: Esoterra: Depths' reefs have bands of it, whiter (0.161.0), which polish and cut as this does
    anorthosite = {'tag': 'esoterra_core:anorthosite'}
    shaped('polished_anorthosite', ['##', '##'], {'#': anorthosite}, 4)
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
        'type': 'minecraft:stonecutting', 'ingredient': anorthosite if source == 'anorthosite' else item(source),
        'result': f'esoterra_core:{result}', 'count': count})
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
    D.add_tag('esoterra_core', 'fluids', 'cryogenic', ['esoterra_core:liquid_oxygen', 'esoterra_core:liquid_hydrogen'])
    D.add_tag('minecraft', 'blocks', 'mineable/shovel', ['esoterra_core:regolith', 'esoterra_core:dark_regolith'])
    rock = [f'esoterra_core:{name}' for name, _, _ in ROCKS]
    shapes = shaped_ids()
    sections = [f'esoterra_core:{name}' for name in SECTIONS]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', rock + shapes['stairs'] + shapes['slab'] + shapes['wall']
              + sections + ['esoterra_core:fusion_heater'])
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', sections + ['esoterra_core:fusion_heater'])
    # a burning engine is Blazing (HeatSources reads its lit property): aluminium beside it melts
    D.add_tag('esoterra_core', 'blocks', 'heat_sources/blazing', ['esoterra_core:rocket_engine'])
    for kind in ('blocks', 'items'):
        D.add_tag('minecraft', kind, 'stairs', shapes['stairs'])
        D.add_tag('minecraft', kind, 'slabs', shapes['slab'])
        D.add_tag('minecraft', kind, 'walls', shapes['wall'])
    D.add_tag('esoterra_core', 'items', 'anorthosite', ['esoterra_core:anorthosite'])
    # stone tools and kilns can be made on the moon
    D.add_tag('minecraft', 'items', 'stone_tool_materials', ['esoterra_core:cobbled_anorthosite'])
    D.add_tag('minecraft', 'items', 'stone_crafting_materials', ['esoterra_core:cobbled_anorthosite'])
    D.add_tag('forge', 'items', 'cobblestone', ['esoterra_core:cobbled_anorthosite'])
    D.add_tag('forge', 'blocks', 'cobblestone', ['esoterra_core:cobbled_anorthosite'])


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'block.esoterra_core.expansion_valve.tooltip.summary': (
            'Where gases are _liquefied_. Pipe _compressed air_, _nitrogen_, _oxygen_ or _hydrogen_ into any _side_: it '
            'expands through the valve and a _fifth_ of it turns _liquid_, coming out of the _bottom_. The rest comes '
            'out of the _top_ as the gas again, cold: pipe it back into the _Pressurizer_ to go round again. With '
            'nothing on its top, that gas is _let go_. Like all aluminium it _never rusts_, and _melts_ with anything '
            '_Hot_ beside it.'),
        # hydrogen (0.54.0) only cools as it expands once it starts below about 200 K
        'block.esoterra_core.expansion_valve.tooltip.condition2': 'Hydrogen',
        'block.esoterra_core.expansion_valve.tooltip.behaviour2': (
            'Warms as it expands, unless it starts colder than _200 K_. Pipe _liquid nitrogen_ in too: a mB of it '
            'boils off for each mB of _liquid hydrogen_ made.'),
        'esoterra_core.goggles.expansion_valve.idle': 'Idle: pipe compressed air, nitrogen, oxygen or hydrogen into a side',
        'esoterra_core.goggles.expansion_valve.needs_chill': 'Hydrogen warms as it expands: pipe in liquid nitrogen to chill it',
        'esoterra_core.jei.liquefying.chill': 'Chills it first: a mB boils off for each mB of liquid made',
        'esoterra_core.jei.info.liquid_oxygen': (
            'Made by squeezing oxygen in a Pressurizer, cooling it on coolant in a steel condenser and letting it '
            'through an expansion valve, as liquid air is. A rocket engine burns kerosene or liquid hydrogen in it. '
            'Steel, iron and PVC crack with it in them; copper, aluminium and glass take it. Spilt, it boils away in a '
            'moment into oxygen, freezing water beside it.'),
        'esoterra_core.jei.info.liquid_hydrogen': (
            'Made by squeezing hydrogen in a Pressurizer, cooling it on coolant in a steel condenser and letting it '
            'through an expansion valve with liquid nitrogen piped in to chill it. A rocket engine burns it in liquid '
            'oxygen: kilo for kilo it is worth 38% more than kerosene, but takes nearly three times the room, and it '
            'boils off in its tanks as it waits. Steel, iron and PVC crack with it in them. Spilt, it boils away in a '
            'moment into hydrogen.'),
        # the moon
        'block.esoterra_core.regolith': 'Regolith',
        'block.esoterra_core.regolith.tooltip.summary': (
            "The moon's _grey dust_. Walk on it and your _footprints_ stay: there's no wind to blow them away. Fires "
            'into _glass_, and fired _Blazing_ it gives off _10 mB_ of _helium-3_ too.'),
        'block.esoterra_core.dark_regolith': 'Dark Regolith',
        'block.esoterra_core.dark_regolith.tooltip.summary': (
            "The dust of the moon's _dark plains_, ground out of the _basalt_ under it. _Ilmenite_ lies in beds a few "
            'blocks down, _armalcolite_ at their hearts. Fires into _glass_, and fired _Blazing_ it gives off _25 mB_ '
            'of _helium-3_ too.'),
        'block.esoterra_core.anorthosite': 'Anorthosite',
        'block.esoterra_core.anorthosite.tooltip.summary': (
            "The bright rock of the moon's _highlands_, nearly all one white feldspar."),
        'block.esoterra_core.cobbled_anorthosite': 'Cobbled Anorthosite',
        'block.esoterra_core.cobbled_anorthosite_stairs': 'Cobbled Anorthosite Stairs',
        'block.esoterra_core.cobbled_anorthosite_slab': 'Cobbled Anorthosite Slab',
        'block.esoterra_core.cobbled_anorthosite_wall': 'Cobbled Anorthosite Wall',
        'block.esoterra_core.polished_anorthosite': 'Polished Anorthosite',
        'block.esoterra_core.polished_anorthosite_stairs': 'Polished Anorthosite Stairs',
        'block.esoterra_core.polished_anorthosite_slab': 'Polished Anorthosite Slab',
        'block.esoterra_core.anorthosite_bricks': 'Anorthosite Bricks',
        'block.esoterra_core.anorthosite_brick_stairs': 'Anorthosite Brick Stairs',
        'block.esoterra_core.anorthosite_brick_slab': 'Anorthosite Brick Slab',
        'block.esoterra_core.anorthosite_brick_wall': 'Anorthosite Brick Wall',
        'biome.esoterra_core.lunar_highlands': 'Lunar Highlands',
        'biome.esoterra_core.lunar_mare': 'Lunar Mare',
        'death.attack.esoterra_core.vacuum': '%1$s ran out of air',
        'death.attack.esoterra_core.vacuum.player': '%1$s ran out of air while fighting %2$s',
        # helium-3 and the fusion heater (0.54.0)
        'fluid.esoterra_core.helium_3': 'Helium-3',
        'block.esoterra_core.helium_3': 'Helium-3',
        'block.esoterra_core.fusion_heater': 'Fusion Heater',
        'block.esoterra_core.fusion_heater.tooltip.summary': (
            'Burns _helium-3_ under one of Create\'s _boilers_, as hot as _two superheated_ Blaze Burners. Pipe the '
            'helium-3 into any side but its top.'),
        'block.esoterra_core.fusion_heater.tooltip.condition1': 'Under a working boiler',
        'block.esoterra_core.fusion_heater.tooltip.behaviour1': (
            'Burns _1 mB_ a second, so a bucket lasts _17 minutes_. Under a boiler with no engine or whistle, it waits '
            'and burns nothing.'),
        'esoterra_core.goggles.fusion_heater.fuel': 'Helium-3: %s / %s mB',
        'esoterra_core.goggles.fusion_heater.burning': 'Burning: heat 4 to the boiler, %s minutes left',
        'esoterra_core.goggles.fusion_heater.no_fuel': 'Out of helium-3: pipe some into a side',
        'esoterra_core.goggles.fusion_heater.no_boiler': 'Waiting: put it under a boiler with an engine or whistle',
        # the rocket (0.47.0): its sections
        'block.esoterra_core.launch_pad': 'Launch Pad',
        'block.esoterra_core.launch_pad.tooltip.summary': (
            'Where a rocket _stands_ and _fuels_. Stack its sections on it, _engine first_. Pipe _kerosene_, _liquid '
            'hydrogen_ and _liquid oxygen_ into its _sides_: each goes up to its own tanks, lowest first. The smoke '
            'rolls out of _vents_ at its front and back.'),
        'block.esoterra_core.launch_pad.tooltip.condition1': 'Given a redstone signal',
        'block.esoterra_core.launch_pad.tooltip.behaviour1': (
            'Starts the _10 second_ countdown, if someone sits in the nose and the rocket can make the trip.'),
        'block.esoterra_core.rocket_engine': 'Rocket Engine',
        'block.esoterra_core.rocket_engine.tooltip.summary': (
            'Burns _kerosene_ or _liquid hydrogen_ in _liquid oxygen_ for _1,500 kN_ of thrust: enough to lift a '
            'rocket of up to _139 tonnes_ off the ground. Goes at the _bottom_ of each stage, on its fins. _Blazing_ '
            'hot while it burns, its bell glowing hotter as it climbs.'),
        # JEI's Furnace heat page notes when it heats from below (0.46.1)
        'esoterra_core.jei.below.rocket_engine': 'Only while it burns, from three seconds before lift-off',
        'block.esoterra_core.rocket_engine.tooltip.condition1': 'Burning',
        'block.esoterra_core.rocket_engine.tooltip.behaviour1': (
            'Drinks _182 mB_ of kerosene and _326 mB_ of liquid oxygen a second, or _754 mB_ of liquid hydrogen and '
            '_282 mB_ of liquid oxygen. Whatever is under it gets _scorched_.'),
        # the landing (0.54.0, Taran's card: legs crumple, mend with plates)
        'block.esoterra_core.rocket_engine.tooltip.condition2': 'Landing',
        'block.esoterra_core.rocket_engine.tooltip.behaviour2': (
            "Its fins are its _legs_. Down faster than _3 m/s_, they _crumple_, and it won't fly again until you use "
            '_4 Titanium Sheets_ on it. Faster than _6 m/s_ hurts the crew too.'),
        'esoterra_core.rocket.crumpled_item': 'Legs crumpled: use %s Titanium Sheets on it to mend them',
        'block.esoterra_core.rocket_kerosene_tank': 'Rocket Kerosene Tank',
        'block.esoterra_core.rocket_kerosene_tank.tooltip.summary': (
            "Holds _12,000 mB_ of _kerosene_. Stacks over a stage's _engine_; about _two oxygen tanks_ burn with each "
            'one.'),
        'block.esoterra_core.rocket_oxygen_tank': 'Rocket Oxygen Tank',
        'block.esoterra_core.rocket_oxygen_tank.tooltip.summary': (
            'Holds _12,000 mB_ of _liquid oxygen_, in aluminium, which the cold doesn\'t crack. Stacks over a stage\'s '
            '_engine_: about _two_ to each kerosene tank, or one to nearly _three_ hydrogen tanks.'),
        # the rocket's upgrades (0.54.0): a second fuel and stages
        'block.esoterra_core.rocket_hydrogen_tank': 'Rocket Hydrogen Tank',
        'block.esoterra_core.rocket_hydrogen_tank.tooltip.summary': (
            'Holds _12,000 mB_ of _liquid hydrogen_ under quilted blankets. Kilo for kilo it is worth _38%%_ more than '
            "kerosene, but takes nearly _three times_ the room, and it _boils off_ while it waits: _4 mB_ a second."),
        'block.esoterra_core.rocket_decoupler': 'Rocket Decoupler',
        'block.esoterra_core.rocket_decoupler.tooltip.summary': (
            'Splits a rocket into _stages_, each with its own _engine_ and _tanks_: stack the next engine on it. When '
            'the stage below _runs dry_, it _drops away_ for good and the next engine lights.'),
        'block.esoterra_core.rocket_cargo_hold': 'Rocket Cargo Hold',
        'block.esoterra_core.rocket_cargo_hold.tooltip.summary': (
            'Holds as much as a _double chest_ and keeps it through the flight. Goes over a rocket\'s _tanks_, under '
            'its _nose_. Every item aboard weighs _10 kg_.'),
        'block.esoterra_core.rocket_nose': 'Rocket Nose',
        'block.esoterra_core.rocket_nose.tooltip.summary': (
            "The top of a rocket, with a _cabin_ for _three_. Wear _Goggles_ to see whether the rocket can make the "
            'trip, and why not; _sneak_ for the whole flight plan.'),
        'block.esoterra_core.rocket_nose.tooltip.condition1': 'Boarding',
        'block.esoterra_core.rocket_nose.tooltip.behaviour1': (
            '_Use_ it to take a seat. Use it again from your seat, or power the _pad_, to start the _10 second_ '
            'countdown. Anyone using it then _holds_ the launch.'),
        'block.esoterra_core.rocket_nose.tooltip.condition2': 'Flying',
        'block.esoterra_core.rocket_nose.tooltip.behaviour2': (
            'It climbs and crosses by itself, from Earth to the _moon_ or back, dropping _spent stages_ on the way, and '
            'comes down over the _same spot_ on the other side. Bring fuel for the _way home_.'),
        'block.esoterra_core.rocket_nose.tooltip.condition3': 'Landing',
        'block.esoterra_core.rocket_nose.tooltip.behaviour3': (
            'Whoever boarded first flies it down: _W_ and _S_ work the _throttle_. With no player aboard, it lands '
            'itself.'),
        'entity.esoterra_core.rocket': 'Rocket',
        'entity.esoterra_core.rocket_seat': 'Rocket Seat',
        'esoterra_core.goggles.rocket.title': 'Rocket',
        'esoterra_core.goggles.rocket.ready.to_moon': 'Ready for the moon',
        'esoterra_core.goggles.rocket.ready.to_earth': 'Ready to fly home',
        'esoterra_core.goggles.rocket.not_ready': 'Not ready to launch:',
        'esoterra_core.goggles.rocket.mass': 'Mass: %s t full, %s t empty',
        'esoterra_core.goggles.rocket.thrust': 'Thrust: %s kN',
        'esoterra_core.goggles.rocket.lift': 'Thrust to weight: %s on Earth, %s on the moon',
        'esoterra_core.goggles.rocket.delta_v.to_moon': 'Delta-v: %s of %s m/s to the moon',
        'esoterra_core.goggles.rocket.delta_v.to_earth': 'Delta-v: %s of %s m/s home',
        'esoterra_core.goggles.rocket.fuel.held': 'Tanks: %s',
        'esoterra_core.goggles.rocket.fuel.kerosene_held': 'kerosene %s mB in %s',
        'esoterra_core.goggles.rocket.fuel.hydrogen_held': 'liquid hydrogen %s mB in %s',
        'esoterra_core.goggles.rocket.fuel.oxygen_held': 'liquid oxygen %s mB in %s',
        'esoterra_core.goggles.rocket.fuel.kerosene': 'kerosene',
        'esoterra_core.goggles.rocket.fuel.hydrogen': 'hydrogen',
        'esoterra_core.goggles.rocket.stages': 'Stages: %s',
        'esoterra_core.goggles.rocket.stage': 'Stage %s: %s in %s tanks, oxygen in %s, %s',
        'esoterra_core.goggles.rocket.stage.drops_at': 'drops %s s up',
        'esoterra_core.goggles.rocket.stage.drops_crossing': 'drops in the crossing',
        'esoterra_core.goggles.rocket.stage.lands': 'lands',
        'esoterra_core.goggles.rocket.seats': 'Seats: %s of %s taken',
        'esoterra_core.goggles.rocket.climb': 'Climb: %s s, %s m/s',
        'esoterra_core.goggles.rocket.crossing': 'Crossing: %s m/s',
        'esoterra_core.goggles.rocket.landing': 'Landing: %s m/s kept back',
        'esoterra_core.goggles.rocket.boiling': 'Boils dry in %s minutes',
        'esoterra_core.goggles.rocket.weights': '%s sections: %s t of rocket, %s t of fuel, %s t of cargo and crew',
        'esoterra_core.goggles.rocket.counting': 'Lift-off in %s',
        'esoterra_core.goggles.rocket.surveying': 'Sizing up the rocket...',
        'esoterra_core.goggles.rocket.tank': '%s of %s mB',
        'esoterra_core.goggles.rocket.hold': 'Holds a double chest of cargo',
        'esoterra_core.goggles.rocket.no_nose': 'Put a Rocket Nose on top to see its sums',
        'esoterra_core.rocket.problem.nowhere': 'Rockets only fly between Earth and the moon',
        'esoterra_core.rocket.problem.no_engine': 'No Rocket Engine at the bottom',
        'esoterra_core.rocket.problem.no_nose': 'No Rocket Nose on top',
        'esoterra_core.rocket.problem.out_of_order': (
            '%s at %s is out of place: each stage an engine, then tanks, a decoupler between stages, then any holds '
            'and the nose on top'),
        'esoterra_core.rocket.problem.no_fuel_tank': 'No kerosene or hydrogen tank',
        'esoterra_core.rocket.problem.no_oxygen_tank': 'No liquid oxygen tank',
        'esoterra_core.rocket.problem.stage_no_fuel_tank': 'Stage %s has no kerosene or hydrogen tank',
        'esoterra_core.rocket.problem.stage_no_oxygen_tank': 'Stage %s has no liquid oxygen tank',
        'esoterra_core.rocket.problem.mixed_fuels': 'Stage %s has kerosene and hydrogen tanks: each stage burns one fuel',
        'esoterra_core.rocket.problem.crumpled': 'The legs of the engine at %s are crumpled: mend them with Titanium Sheets',
        'esoterra_core.rocket.problem.boils_off': 'The hydrogen for the way home boils off: fly back within %s minutes',
        'esoterra_core.rocket.problem.no_pad': 'Not standing on a Launch Pad',
        'esoterra_core.rocket.problem.no_crew': 'Nobody aboard: someone has to sit in the nose',
        'esoterra_core.rocket.problem.blocked': "Something's in the way above, at %s",
        'esoterra_core.rocket.problem.too_heavy': 'Too heavy to lift off: thrust to weight %s, needs %s',
        'esoterra_core.rocket.problem.short': 'Not enough fuel: %s of %s m/s',
        'esoterra_core.rocket.problem.cant_land': 'Too heavy to land softly: it would hit at %s m/s',
        'esoterra_core.rocket.problem.spare_kerosene': "%s mB of kerosene won't burn: not enough liquid oxygen for it",
        'esoterra_core.rocket.problem.spare_oxygen': "%s mB of liquid oxygen won't burn: not enough kerosene for it",
        'esoterra_core.rocket.problem.spare_hydrogen': "%s mB of liquid hydrogen won't burn: not enough liquid oxygen for it",
        'esoterra_core.rocket.problem.spare_oxygen_hydrogen': (
            "%s mB of liquid oxygen won't burn: not enough liquid hydrogen for it"),
        'esoterra_core.rocket.problem.spare_kerosene_in_stage': (
            "Stage %2$s: %1$s mB of kerosene won't burn, not enough liquid oxygen for it"),
        'esoterra_core.rocket.problem.spare_oxygen_in_stage': (
            "Stage %2$s: %1$s mB of liquid oxygen won't burn, not enough kerosene for it"),
        'esoterra_core.rocket.problem.spare_hydrogen_in_stage': (
            "Stage %2$s: %1$s mB of liquid hydrogen won't burn, not enough liquid oxygen for it"),
        'esoterra_core.rocket.problem.spare_oxygen_hydrogen_in_stage': (
            "Stage %2$s: %1$s mB of liquid oxygen won't burn, not enough liquid hydrogen for it"),
        'esoterra_core.rocket.problem.one_way': 'Not enough fuel left for the trip home',
        'esoterra_core.rocket.full': 'Every seat is taken',
        'esoterra_core.rocket.held': 'Launch held',
        'esoterra_core.rocket.aborted': 'Launch aborted: %s',
        'esoterra_core.rocket.ignition': 'Ignition',
        'esoterra_core.rocket.lift_off': 'Lift-off!',
        # stages dropping away, and the landing
        'esoterra_core.rocket.staged': 'Stage %s spent and dropped: stage %s lit',
        'esoterra_core.rocket.staged_crossing': 'A spent stage dropped away in the crossing',
        'esoterra_core.rocket.staged_crossing_many': '%s spent stages dropped away in the crossing',
        'esoterra_core.rocket.landed': 'Down at %s m/s',
        'esoterra_core.rocket.crumpled': 'Down at %s m/s: the legs crumpled. Mend them with %s Titanium Sheets',
        'esoterra_core.rocket.mend_short': 'Mending the legs takes %s Titanium Sheets',
        'esoterra_core.rocket.mended': 'Legs mended',
        'esoterra_core.rocket.hud.height': 'Height %s m',
        'esoterra_core.rocket.hud.sink': 'Sink %s m/s',
        'esoterra_core.rocket.hud.speed': 'Climb %s m/s',
        'esoterra_core.rocket.hud.fuel': 'Fuel',
        'esoterra_core.rocket.hud.throttle': 'Throttle %s%%',
        'esoterra_core.rocket.hud.keys': 'W/S: throttle',
        'esoterra_core.rocket.hud.computer': 'Flight computer',
    }

    def update(obj):
        # a section with no room to go down says nothing since 0.70.0, as every placing refusal is (Taran's card)
        obj.pop('esoterra_core.rocket.no_room', None)
        obj.update(text)
    D.merge_json(G.asset('lang', 'en_us.json'), update)
