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


# ------------------------------------------------------------------------------------------------ the rocket's data

# the rocket's sections: block, (height, the core part that drops it, faces a way)
SECTIONS = {
    'launch_pad': (1, 4, False),
    'rocket_engine': (2, 4, False),
    'rocket_kerosene_tank': (2, 4, False),
    'rocket_oxygen_tank': (2, 4, False),
    'rocket_cargo_hold': (2, 4, True),
    'rocket_nose': (5, 13, True),
}


def section_blocks(b, name, y, facing='west', **props):
    """A whole section into a Ponder schematic, its lowest north-west corner at (2, y, 2)."""
    height, _, faces = SECTIONS[name]
    for part in range(9 * height):
        state = {'part': str(part), **props}
        if faces:
            state['facing'] = facing
        b[(2 + part % 3, y + part // 9, 2 + part // 3 % 3)] = (f'mcremix:{name}', state)


def rocket_ponder():
    """
    rocket/intro: a 7 by 7 plate with a launch pad in its middle and a rocket stacked on it: engine, a kerosene tank,
    two oxygen tanks, a cargo hold and the nose, the hold's door and the nose's hatch facing west, to the viewer. A pipe
    runs into the pad's west side and one into its north.
    """
    b = {}
    G.plate(b, 7)
    section_blocks(b, 'launch_pad', 1, powered='false')
    section_blocks(b, 'rocket_engine', 2, lit='false')
    section_blocks(b, 'rocket_kerosene_tank', 4)
    section_blocks(b, 'rocket_oxygen_tank', 6)
    section_blocks(b, 'rocket_oxygen_tank', 8)
    section_blocks(b, 'rocket_cargo_hold', 10)
    section_blocks(b, 'rocket_nose', 12)
    pipe = lambda **sides: ('create:fluid_pipe', {d: 'true' if sides.get(d) else 'false'
                                                  for d in ('north', 'south', 'east', 'west', 'up', 'down')})
    b[(0, 1, 3)] = pipe(east=True, west=True)
    b[(1, 1, 3)] = pipe(east=True, west=True)
    b[(3, 1, 0)] = pipe(north=True, south=True)
    b[(3, 1, 1)] = pipe(north=True, south=True)
    G.save_structure('rocket/intro', (7, 17, 7), b)


def rocket_data():
    loot = lambda name, obj: G.write_json(G.data('mcremix', 'loot_tables', 'blocks', name + '.json'), obj)
    # a section drops once, from whichever part is broken: the rest go with it, dropping nothing (a player's break
    # drops from the core instead), so a drill or an explosion that takes one part still leaves the section's item
    for name in SECTIONS:
        loot(name, G.loot_self(name))


# ------------------------------------------------------------------------------------------------ recipes

def recipes():
    # oxygen squeezed hot for the liquefier, as air and nitrogen are: from 256 RPM, 100 mB every 10 ticks
    G.recipe('pressurizing/hot_compressed_oxygen', {
        'type': 'mcremix:pressurizing', 'heat': 'cold', 'min_speed': 256, 'processingTime': 10,
        'ingredients': [fluid('oxygen', 100)], 'results': [fluid('hot_compressed_oxygen', 100)]})

    # the rocket's sections, each built on the mechanical crafter: the pad a steel deck with fuel lines through it, the
    # engine a titanium chamber and pumps over a steel bell between its fins, the tanks plated round a fluid tank, the
    # hold plated round two chests, the nose a titanium cone over a cabin of three seats with its windows, circuit and
    # screen (the countdown and the sums are the nose's). No copper (Taran, 0.47.1): titanium in its place.
    crafted = lambda name, pattern, key: G.recipe(f'mechanical_crafting/{name}', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True, 'key': key, 'pattern': pattern,
        'result': item(name)})
    plates = lambda metal: {'tag': f'forge:plates/{metal}'}
    crafted('launch_pad', ['SSS', 'PAP', 'SSS'],
            {'S': plates('steel'), 'P': item('create:fluid_pipe'), 'A': item('create:andesite_casing')})
    crafted('rocket_engine', ['  S  ', ' TPT ', 'TTPTT', ' TET ', 'T E T'],
            {'S': item('spark_plug'), 'P': item('create:mechanical_pump'), 'T': plates('titanium'),
             'E': plates('steel')})
    crafted('rocket_kerosene_tank', ['BTB', 'TFT', 'BTB'],
            {'B': plates('brass'), 'T': plates('titanium'), 'F': item('create:fluid_tank')})
    crafted('rocket_oxygen_tank', ['BAB', 'ATA', 'BAB'],
            {'B': plates('brass'), 'A': plates('aluminium'), 'T': item('aluminium_fluid_tank')})
    crafted('rocket_cargo_hold', ['EBE', 'CEC', 'EBE'],
            {'E': plates('steel'), 'B': plates('brass'), 'C': {'tag': 'forge:chests/wooden'}})
    crafted('rocket_nose', ['  B  ', ' TRT ', 'TGIGT', 'TSSST', 'TTTTT'],
            {'B': plates('brass'), 'T': plates('titanium'), 'R': item('powergrid:crt'),
             'G': item('minecraft:glass_pane'), 'I': item('powergrid:integrated_circuit'), 'S': {'tag': 'create:seats'}})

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
    sections = [f'mcremix:{name}' for name in SECTIONS]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', rock + shapes['stairs'] + shapes['slab'] + shapes['wall']
              + sections)
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', sections)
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
        # the rocket (0.47.0): its sections
        'block.mcremix.launch_pad': 'Launch Pad',
        'block.mcremix.launch_pad.tooltip.summary': (
            'Where a rocket _stands_ and _fuels_. Stack its sections on it, _engine first_. Pipe _kerosene_ and '
            '_liquid oxygen_ into its _sides_: each goes up to its own tanks, lowest first.'),
        'block.mcremix.launch_pad.tooltip.condition1': 'Given a redstone signal',
        'block.mcremix.launch_pad.tooltip.behaviour1': (
            'Starts the _10 second_ countdown, if someone sits in the nose and the rocket can make the trip.'),
        'block.mcremix.rocket_engine': 'Rocket Engine',
        'block.mcremix.rocket_engine.tooltip.summary': (
            'Burns _kerosene_ in _liquid oxygen_ for _1,500 kN_ of thrust: enough to lift a rocket of up to _139 '
            "tonnes_ off the ground. Goes at the _bottom_ of a rocket, on its fins. _Blazing_ hot while it burns."),
        # JEI's Furnace heat page notes when it heats from below (0.46.1)
        'mcremix.jei.below.rocket_engine': 'Only while it burns, from three seconds before lift-off',
        'block.mcremix.rocket_engine.tooltip.condition1': 'Burning',
        'block.mcremix.rocket_engine.tooltip.behaviour1': (
            "Drinks _182 mB_ of kerosene and _326 mB_ of liquid oxygen a second from the rocket's tanks: nearly _two "
            'parts oxygen to one_. Whatever is under it gets _scorched_.'),
        'block.mcremix.rocket_kerosene_tank': 'Rocket Kerosene Tank',
        'block.mcremix.rocket_kerosene_tank.tooltip.summary': (
            'Holds _12,000 mB_ of _kerosene_. Stacks between a rocket\'s _engine_ and its _nose_; about _two oxygen '
            'tanks_ burn with each one.'),
        'block.mcremix.rocket_oxygen_tank': 'Rocket Oxygen Tank',
        'block.mcremix.rocket_oxygen_tank.tooltip.summary': (
            'Holds _12,000 mB_ of _liquid oxygen_, in aluminium, which the cold doesn\'t crack. Stacks between a '
            "rocket's _engine_ and its _nose_, about _two_ to each kerosene tank."),
        'block.mcremix.rocket_cargo_hold': 'Rocket Cargo Hold',
        'block.mcremix.rocket_cargo_hold.tooltip.summary': (
            'Holds as much as a _double chest_ and keeps it through the flight. Goes over a rocket\'s _tanks_, under '
            'its _nose_. Every item aboard weighs _10 kg_.'),
        'block.mcremix.rocket_nose': 'Rocket Nose',
        'block.mcremix.rocket_nose.tooltip.summary': (
            "The top of a rocket, with a _cabin_ for _three_. Wear _Goggles_ to see whether the rocket can make the "
            'trip, and why not; _sneak_ for the whole flight plan.'),
        'block.mcremix.rocket_nose.tooltip.condition1': 'Boarding',
        'block.mcremix.rocket_nose.tooltip.behaviour1': (
            '_Use_ it to take a seat. Use it again from your seat, or power the _pad_, to start the _10 second_ '
            'countdown. Anyone using it then _holds_ the launch.'),
        'block.mcremix.rocket_nose.tooltip.condition2': 'Flying',
        'block.mcremix.rocket_nose.tooltip.behaviour2': (
            'It flies itself, from Earth to the _moon_ or back, and lands over the _same spot_ on the other side. '
            'Bring fuel for the _way home_.'),
        'entity.mcremix.rocket': 'Rocket',
        'entity.mcremix.rocket_seat': 'Rocket Seat',
        'mcremix.goggles.rocket.title': 'Rocket',
        'mcremix.goggles.rocket.ready.to_moon': 'Ready for the moon',
        'mcremix.goggles.rocket.ready.to_earth': 'Ready to fly home',
        'mcremix.goggles.rocket.not_ready': 'Not ready to launch:',
        'mcremix.goggles.rocket.mass': 'Mass: %s t full, %s t empty',
        'mcremix.goggles.rocket.thrust': 'Thrust: %s kN',
        'mcremix.goggles.rocket.lift': 'Thrust to weight: %s on Earth, %s on the moon',
        'mcremix.goggles.rocket.delta_v.to_moon': 'Delta-v: %s of %s m/s to the moon',
        'mcremix.goggles.rocket.delta_v.to_earth': 'Delta-v: %s of %s m/s home',
        'mcremix.goggles.rocket.fuel': 'Kerosene %s mB (tanks: %s), liquid oxygen %s mB (tanks: %s)',
        'mcremix.goggles.rocket.seats': 'Seats: %s of %s taken',
        'mcremix.goggles.rocket.climb': 'Climb: %s s, %s m/s',
        'mcremix.goggles.rocket.crossing': 'Crossing: %s m/s',
        'mcremix.goggles.rocket.landing': 'Landing: %s s, %s m/s',
        'mcremix.goggles.rocket.weights': '%s sections: %s t of rocket, %s t of fuel, %s t of cargo and crew',
        'mcremix.goggles.rocket.counting': 'Lift-off in %s',
        'mcremix.goggles.rocket.surveying': 'Sizing up the rocket...',
        'mcremix.goggles.rocket.tank': '%s of %s mB',
        'mcremix.goggles.rocket.hold': 'Holds a double chest of cargo',
        'mcremix.goggles.rocket.no_nose': 'Put a Rocket Nose on top to see its sums',
        'mcremix.rocket.problem.nowhere': 'Rockets only fly between Earth and the moon',
        'mcremix.rocket.problem.no_engine': 'No Rocket Engine at the bottom',
        'mcremix.rocket.problem.no_nose': 'No Rocket Nose on top',
        'mcremix.rocket.problem.out_of_order': (
            '%s at %s is out of place: the engine, then tanks, any holds, and the nose on top'),
        'mcremix.rocket.problem.no_kerosene_tank': 'No kerosene tank',
        'mcremix.rocket.problem.no_oxygen_tank': 'No liquid oxygen tank',
        'mcremix.rocket.problem.no_pad': 'Not standing on a Launch Pad',
        'mcremix.rocket.problem.no_crew': 'Nobody aboard: someone has to sit in the nose',
        'mcremix.rocket.problem.blocked': "Something's in the way above, at %s",
        'mcremix.rocket.problem.too_heavy': 'Too heavy to lift off: thrust to weight %s, needs %s',
        'mcremix.rocket.problem.short': 'Not enough fuel: %s of %s m/s',
        'mcremix.rocket.problem.cant_land': 'Too heavy to land softly: it would hit at %s m/s',
        'mcremix.rocket.problem.spare_kerosene': "%s mB of kerosene won't burn: not enough liquid oxygen for it",
        'mcremix.rocket.problem.spare_oxygen': "%s mB of liquid oxygen won't burn: not enough kerosene for it",
        'mcremix.rocket.problem.one_way': 'Not enough fuel left for the trip home',
        'mcremix.rocket.no_room': 'No room for it: %s is in the way',
        'mcremix.rocket.full': 'Every seat is taken',
        'mcremix.rocket.held': 'Launch held',
        'mcremix.rocket.countdown': 'Lift-off in %s',
        'mcremix.rocket.aborted': 'Launch aborted: %s',
        'mcremix.rocket.ignition': 'Ignition',
        'mcremix.rocket.lift_off': 'Lift-off!',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
