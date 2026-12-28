"""
Resources for the first hour's two changes (0.41.0, Taran's ask of 2026-11-26): bread from the mill, and flint tools in
place of wooden and stone ones. gen_assets.py calls run() after gen_powergrid, passing itself; this file adds to the
lang, tag and loot modifier files written before it rather than owning any shared file.

Bread: vanilla's bread and cake recipes are off and its cookies take flour, so wheat is milled into flour first (a
millstone or crushing wheels, Create's own recipe), worked into dough with water and baked on a campfire or by fan
smoking (Create's recipes). Besides Create's water bucket, mixer and fan, a water bottle kneads flour into dough and is
given back (food/KeepBottleRecipe), so the first bread needs glass, not iron. Create's cake takes dough.

Fire (0.85.0, Taran's ask of 2026-12-01): the campfire is two sticks on two logs, so the first fire needs no coal.

Flint: flint knapped on stone (flint/Knapping) gives Knapped Flint, which makes a pickaxe, hatchet, shovel, hoe and
knife in vanilla's shapes (flint/FlintTools), but for the hatchet: logs break only with an axe (flint/LogsNeedAnAxe,
the esoterra_core:needs_an_axe tag written here), so the hatchet comes first and crafts in the inventory's 2x2 grid, from
knapped flint and a stick that leaves drop more often (flint/LeafSticksModifier, written here). Wooden and stone tools
are no longer made: their recipes are off, the loot modifier written here swaps them for flint ones in any loot, and
the code takes them out of JEI, the creative tabs, mobs' hands and trades (flint/OldTools). The Ponder scene's text is
gen_assets' ponder_lang's, from FlintScenes.java.

Loose flint (0.108.0, Taran's ask of 2026-12-07; one or two dark grey cubes a block since 0.108.2, Taran's word): flint
is placeable (flint/LooseFlintBlock, placed by flint/LooseFlint) and lies loose on stone and gravel cave floors near the
surface (flint/LooseFlintFeature). Its texture, two models, blockstate, loot table, ground tag, name and world generation
are written here. (Esoterra: Depths lays the same block on its badlands and shingle beaches itself.)
"""
from PIL import Image

import gen_decor as D

G = None  # gen_assets, set by run()

TOOLS = ['pickaxe', 'hatchet', 'shovel', 'hoe', 'knife']
# what each replaces: wooden and stone tools by their vanilla name
REPLACES = {'pickaxe': 'pickaxe', 'hatchet': 'axe', 'shovel': 'shovel', 'hoe': 'hoe', 'knife': 'sword'}
# vanilla's item tag for each kind of tool
KIND_TAGS = {'pickaxe': 'pickaxes', 'hatchet': 'axes', 'shovel': 'shovels', 'hoe': 'hoes', 'knife': 'swords'}


def run(gen):
    global G
    G = gen
    textures()
    models()
    recipes()
    tags()
    loot()
    advancements()
    weapon_attributes()
    ponder_schematics()
    lang()
    loose_flint()


# ------------------------------------------------------------------------------------------------ textures

# flint, dark and glassy, lit from the top left: outline, dark, mid-dark, mid, light, the glint along a knapped edge
FLINT = {'O': (17, 17, 21), 'D': (36, 36, 42), 'd': (51, 51, 58), 'M': (69, 69, 78), 'L': (102, 103, 114),
         'W': (152, 155, 166)}
# a stick for the handle: its outline, then dark, mid and light
WOOD = {'o': (40, 29, 13), 'h': (77, 56, 26), 'w': (108, 80, 40), 'l': (141, 107, 58)}
# the cord lashing a head to its handle
CORD = {'C': (110, 92, 60), 'c': (176, 158, 114)}
PALETTE = dict(FLINT, **WOOD, **CORD)

# Each tool is a head drawn over a handle: the handle runs from the bottom left corner up to the row given, as
# vanilla's tools do, and the head (flint and its lashing) is drawn over it. '.' leaves what is under it.
SPRITES = {
    'knapped_flint': (None, [
        '................',
        '................',
        '............OO..',
        '...........OWO..',
        '..........OWLDO.',
        '.........OWMLdO.',
        '........OWLMdDO.',
        '.......OWMLdMDO.',
        '......OLWMdMDO..',
        '.....OWLMLdDDO..',
        '....OLWMdMDDO...',
        '....OWMLdDDO....',
        '...OLMdMDDO.....',
        '...OMdDDOO......',
        '...OOOO.........',
        '................']),
    'flint_pickaxe': (5, [
        '................',
        '................',
        '.....OOOOOO.....',
        '....OWLLLMMOO...',
        '...OWLMMdddDcO..',
        '....OOODDOOCcCO.',
        '...........OMdDO',
        '............OMdO',
        '............OdDO',
        '............OMdO',
        '............OdDO',
        '.............OO.']),
    'flint_hatchet': (3, [
        '................',
        '.......OOO......',
        '......OWLLO.....',
        '.....OWLMMdO....',
        '.....OLMMddCcC..',
        '.....OLMdDDcCo..',
        '......OdDDOCcO..',
        '.......OOO......']),
    'flint_shovel': (9, [
        '................',
        '................',
        '...........OOO..',
        '..........OWLLO.',
        '.........OWLMMdO',
        '.........OLMMdDO',
        '.........OLMdDO.',
        '..........OdDO..',
        '.........CcCO...',
        '.........cC.....']),
    'flint_hoe': (3, [
        '................',
        '......OOOO......',
        '.....OWLLLOO....',
        '......OMdDDcCO..',
        '.......OOOOCcCo.']),
    'flint_knife': (11, [
        '................',
        '................',
        '............OO..',
        '...........OWLO.',
        '..........OWLMO.',
        '.........OWLMdO.',
        '........OWLMdO..',
        '.......OWLMdO...',
        '......OLMdDO....',
        '......OMdDO.....',
        '.....CcCOO......',
        '....cCc.........']),
}


def handle(top):
    """A stick from the bottom left corner up to row `top`, two pixels wide with an outline on its lower edge."""
    pixels = {}
    for y in range(top, 14):
        x = 15 - y
        pixels[(x, y)] = 'h'
        pixels[(x + 1, y)] = 'l' if y % 2 else 'w'
        pixels[(x + 2, y)] = 'o'
    pixels[(2, 14)] = pixels[(3, 14)] = 'o'
    return pixels


def sprite(name):
    top, rows = SPRITES[name]
    pixels = handle(top) if top is not None else {}
    for y, row in enumerate(rows):
        if len(row) != 16:
            raise SystemExit(f'{name}: row {y} is {len(row)} wide')
        for x, ch in enumerate(row):
            if ch != '.':
                pixels[(x, y)] = ch
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (x, y), ch in pixels.items():
        img.putpixel((x, y), PALETTE[ch] + (255,))
    return img


def textures():
    for name in SPRITES:
        G.save_png(sprite(name), G.asset('textures', 'item', name + '.png'))


def models():
    D.item_model('knapped_flint', {'parent': 'minecraft:item/generated',
                                   'textures': {'layer0': 'esoterra_core:item/knapped_flint'}})
    for tool in TOOLS:
        D.item_model('flint_' + tool, {'parent': 'minecraft:item/handheld',
                                       'textures': {'layer0': f'esoterra_core:item/flint_{tool}'}})


# ------------------------------------------------------------------------------------------------ data

def recipes():
    flint, stick = G.item('esoterra_core:knapped_flint'), {'tag': 'forge:rods/wooden'}
    shapes = {
        'pickaxe': ['KKK', ' S ', ' S '],
        'hatchet': ['KK', 'KS'],  # 2x2, so it can come first: logs need an axe
        'shovel': ['K', 'S', 'S'],
        'hoe': ['KK', ' S', ' S'],
        'knife': ['K', 'S'],
    }
    for tool, pattern in shapes.items():
        G.recipe('crafting/flint_' + tool, {
            'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
            'key': {'K': flint, 'S': stick}, 'result': G.item('esoterra_core:flint_' + tool)})
    for material in ('wooden', 'stone'):
        for kind in REPLACES.values():
            G.disabled('minecraft', f'{material}_{kind}')
    # the recipe book learns each once there is Knapped Flint to make it with, as vanilla's did with cobblestone
    for tool in TOOLS:
        unlock('combat' if tool == 'knife' else 'tools', 'crafting/flint_' + tool, 'has_knapped_flint',
               {'items': ['esoterra_core:knapped_flint']})

    # a campfire is two sticks on two logs (Taran, 0.85.0): no coal, and it crafts in the inventory's 2x2 grid. It goes
    # down unlit, and a stick rubbed on it lights it (kiln/FireByFriction). Vanilla's own id, so the recipe book still
    # offers it once a stick is picked up. The soul campfire keeps vanilla's recipe
    G.write_json(G.data('minecraft', 'recipes', 'campfire.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['##', 'LL'],
        'key': {'#': stick, 'L': {'tag': 'minecraft:logs'}}, 'result': G.item('minecraft:campfire')})

    # bread is baked from dough, and dough is milled flour and water (Create's recipes); vanilla's three wheat is off,
    # and so is its wheat cake, Create's dough cake standing in for it
    G.disabled('minecraft', 'bread')
    G.disabled('minecraft', 'cake')
    G.write_json(G.data('minecraft', 'recipes', 'cookie.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['#X#'],
        'key': {'#': {'tag': 'forge:flour/wheat'}, 'X': G.item('minecraft:cocoa_beans')},
        'result': G.item('minecraft:cookie', 8), 'show_notification': True})
    # a water bottle kneads flour into dough as Create's water bucket does, and is given back
    G.recipe('crafting/dough_from_water_bottle', {
        'type': 'esoterra_core:crafting_shapeless_keep_bottle', 'category': 'misc',
        'ingredients': [{'tag': 'forge:flour/wheat'},
                        {'type': 'forge:partial_nbt', 'item': 'minecraft:potion', 'nbt': {'Potion': 'minecraft:water'}}],
        'result': G.item('create:dough')})
    unlock('food', 'crafting/dough_from_water_bottle', 'has_flour', {'tag': 'forge:flour/wheat'})


def unlock(group, recipe, criterion, items):
    """A recipe advancement as vanilla's: the recipe book learns `recipe` once the player holds `items`."""
    G.write_json(G.data('esoterra_core', 'advancements', 'recipes', group, recipe.split('/')[-1] + '.json'), {
        'parent': 'minecraft:recipes/root',
        'criteria': {
            criterion: {'conditions': {'items': [items]}, 'trigger': 'minecraft:inventory_changed'},
            'has_the_recipe': {'conditions': {'recipe': 'esoterra_core:' + recipe}, 'trigger': 'minecraft:recipe_unlocked'}},
        'requirements': [[criterion, 'has_the_recipe']],
        'rewards': {'recipes': ['esoterra_core:' + recipe]},
        'sends_telemetry_event': False})


def tags():
    tools = [f'esoterra_core:flint_{tool}' for tool in TOOLS]
    D.add_tag('esoterra_core', 'items', 'flint_tools', tools)
    for tool in TOOLS:
        D.add_tag('minecraft', 'items', KIND_TAGS[tool], [f'esoterra_core:flint_{tool}'])
    # vanilla lists its pickaxes by name for amethyst clusters to drop all four shards
    D.add_tag('minecraft', 'items', 'cluster_max_harvestables', ['esoterra_core:flint_pickaxe'])
    # what flint is knapped on: natural stone of the overworld and the nether, cobblestone, and the stone anvils
    D.add_tag('esoterra_core', 'blocks', 'knapping_stones', [
        '#minecraft:base_stone_overworld', '#minecraft:base_stone_nether', '#forge:cobblestone', '#forge:stone',
        'minecraft:smooth_stone', 'esoterra_core:stone_anvil', 'esoterra_core:chipped_stone_anvil', 'esoterra_core:damaged_stone_anvil'])
    # nothing needs flint in particular (FlintTools.FLINT ranks after stone, so it mines whatever stone did)
    D.add_tag('esoterra_core', 'blocks', 'needs_flint_tool', [])
    # what bare hands, or any tool but an axe, make no headway on (flint/LogsNeedAnAxe)
    D.add_tag('esoterra_core', 'blocks', 'needs_an_axe', ['#minecraft:logs'])


def loot():
    G.write_json(G.data('esoterra_core', 'loot_modifiers', 'swap_old_tools.json'),
                 {'type': 'esoterra_core:swap_old_tools', 'conditions': []})
    # leaves drop a stick a tenth of the time on top of vanilla's fiftieth, unless taken whole by shears or silk touch
    G.write_json(G.data('esoterra_core', 'loot_modifiers', 'leaf_sticks.json'),
                 {'type': 'esoterra_core:leaf_sticks', 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                  'chance': 0.1})
    D.merge_json(G.data('forge', 'loot_modifiers', 'global_loot_modifiers.json'),
                 lambda obj: obj['entries'].extend(['esoterra_core:swap_old_tools', 'esoterra_core:leaf_sticks']))


def advancements():
    """Vanilla's first tool advancements, pointed at flint: getting an upgrade is the flint pickaxe now, the stone age
    shows one, and a flint hatchet scrapes wax off copper as any axe does."""
    pick = {'item': 'esoterra_core:flint_pickaxe', 'nbt': '{Damage:0}'}
    G.write_json(G.data('minecraft', 'advancements', 'story', 'mine_stone.json'), {
        'parent': 'minecraft:story/root',
        'criteria': {'get_stone': {'conditions': {'items': [{'tag': 'minecraft:stone_tool_materials'}]},
                                   'trigger': 'minecraft:inventory_changed'}},
        'display': {'announce_to_chat': True, 'description': {'translate': 'advancements.story.mine_stone.description'},
                    'frame': 'task', 'hidden': False, 'icon': pick, 'show_toast': True,
                    'title': {'translate': 'advancements.story.mine_stone.title'}},
        'requirements': [['get_stone']], 'sends_telemetry_event': True})
    G.write_json(G.data('minecraft', 'advancements', 'story', 'upgrade_tools.json'), {
        'parent': 'minecraft:story/mine_stone',
        'criteria': {'flint_pickaxe': {'conditions': {'items': [{'items': ['esoterra_core:flint_pickaxe']}]},
                                       'trigger': 'minecraft:inventory_changed'}},
        'display': {'announce_to_chat': True,
                    'description': {'translate': 'advancements.story.upgrade_tools.description'},
                    'frame': 'task', 'hidden': False, 'icon': pick, 'show_toast': True,
                    'title': {'translate': 'advancements.story.upgrade_tools.title'}},
        'requirements': [['flint_pickaxe']], 'sends_telemetry_event': True})
    waxed = ['minecraft:waxed_' + b for b in (
        'copper_block', 'exposed_copper', 'weathered_copper', 'oxidized_copper', 'cut_copper', 'exposed_cut_copper',
        'weathered_cut_copper', 'oxidized_cut_copper', 'cut_copper_slab', 'exposed_cut_copper_slab',
        'weathered_cut_copper_slab', 'oxidized_cut_copper_slab', 'cut_copper_stairs', 'exposed_cut_copper_stairs',
        'weathered_cut_copper_stairs', 'oxidized_cut_copper_stairs')]
    # any axe: vanilla's, the flint hatchet and the bronze axe (0.46.1: a list by name had left the bronze one out)
    axes = {'tag': 'minecraft:axes'}
    G.write_json(G.data('minecraft', 'advancements', 'husbandry', 'wax_off.json'), {
        'parent': 'minecraft:husbandry/wax_on',
        'criteria': {'wax_off': {'conditions': {'location': [
            {'condition': 'minecraft:location_check', 'predicate': {'block': {'blocks': waxed}}},
            {'condition': 'minecraft:match_tool', 'predicate': axes}]},
            'trigger': 'minecraft:item_used_on_block'}},
        'display': {'announce_to_chat': True, 'description': {'translate': 'advancements.husbandry.wax_off.description'},
                    'frame': 'task', 'hidden': False, 'icon': {'item': 'esoterra_core:flint_hatchet', 'nbt': '{Damage:0}'},
                    'show_toast': True, 'title': {'translate': 'advancements.husbandry.wax_off.title'}},
        'requirements': [['wax_off']], 'sends_telemetry_event': True})


def weapon_attributes():
    """Better Combat's moves for each, where it is installed: the knife a dagger's, the rest their kind's."""
    for tool, preset in (('knife', 'dagger'), ('hatchet', 'axe'), ('pickaxe', 'pickaxe')):
        G.write_json(G.data('esoterra_core', 'weapon_attributes', f'flint_{tool}.json'), {'parent': 'bettercombat:' + preset})


def ponder_schematics():
    """flint/knapping: a 5x5 plate, gravel at (1,1,2) to dig and stone at (3,1,2) to strike."""
    b = {}
    G.plate(b, 5, 'field')
    b[(1, 1, 2)] = ('minecraft:gravel', {})
    b[(3, 1, 2)] = ('minecraft:stone', {})
    # room over the stone for the flint set down on it at the end: a scene sets blocks only where its schematic reaches
    b[(3, 2, 2)] = ('minecraft:air', {})
    # a log fallen at the back, and grass and a flower round it
    for x in (2, 3):
        G.prop(b, (x, 1, 4), G.log('minecraft:oak_log', 'x'))
    G.plant(b, (4, 1, 4), 'minecraft:fern')
    G.plant(b, (4, 1, 1), 'minecraft:grass')
    G.plant(b, (0, 1, 4), 'minecraft:dandelion')
    G.save_structure('flint/knapping', (5, 3, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'item.esoterra_core.knapped_flint': 'Knapped Flint',
        'item.esoterra_core.knapped_flint.tooltip.summary': (
            'Flint struck on _stone_ until a sharp flake comes away: use flint on any stone _four times_. Makes '
            '_flint tools_, the _hatchet_ first, since logs need an axe.'),
        'esoterra_core.jei.knapping': 'Knapping',
        'esoterra_core.jei.knapping.strikes': '%s strikes on stone',
        # vanilla's first tutorial hint says to punch the tree
        'tutorial.find_tree.description': 'Its logs need a flint hatchet',
    }
    summaries = {
        'pickaxe': ('_Sharp but brittle_: mines whatever stone did, _iron ore_ included, as fast as _iron_, but lasts '
                    '_half as long_ as stone.'),
        'knife': ('In place of the sword: it _stabs_ rather than sweeps, a little softer than a stone sword but '
                  'quicker. _Brittle_: lasts _half as long_ as stone.'),
        'hatchet': ('_Logs_ need an axe, so this comes first, and it crafts right in the _inventory grid_. _Sharp but '
                    'brittle_: as fast as _iron_, but lasts _half as long_ as stone.'),
    }
    for tool in TOOLS:
        key = f'item.esoterra_core.flint_{tool}'
        text[key] = 'Flint ' + tool.capitalize()
        text[key + '.tooltip.summary'] = summaries.get(
            tool, '_Sharp but brittle_: as fast as _iron_, but lasts _half as long_ as stone.')
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))


# ------------------------------------------------------------------------------------------------ loose flint

# Loose flint (Taran, 2026-12-08: "Can you make flint place in groups of 1-2 but as dark grey cubes?", after one to
# four lumps in 0.108.0 and a flat flake in 0.108.1): one or two little cubes of dark grey flint a block. The texture is
# a patch for each kind of face: the cubes' tops, a little lighter, with a glint in one corner as broken flint catches
# the light, and their sides, darker along the bottom. Nothing near-black. The rest of the texture is the sides' grey,
# which only the particles it breaks into show.
CUBE_PALETTE = {
    't': (86, 86, 96), 'g': (118, 119, 131),  # top, its glint
    's': (72, 72, 80), 'd': (62, 62, 69),  # side, its bottom row
}
CUBE_TEXTURE = [
    'gtt' + 's' + 'sss' + 's' * 9,
    'ttt' + 's' + 'sss' + 's' * 9,
    'ttt' + 's' + 'ddd' + 's' * 9,
] + ['s' * 16] * 13
CUBE = 3  # a cube's side, in pixels
CUBE_TOP, CUBE_SIDE = (0, 0), (4, 0)  # where each patch starts in the texture
# Each count's cubes facing north, by the corner nearest north-west (x, z) and a turn about y; LooseFlintBlock.SHAPES
# follows them, unturned, in each facing. Two lie apart, the second turned, so they look dropped, not set out.
LOOSE_CUBES = {
    1: [(7, 6, 0)],
    2: [(4, 5, 0), (9, 8, 22.5)],
}


def cube_texture():
    img = Image.new('RGBA', (16, 16))
    for z, row in enumerate(CUBE_TEXTURE):
        if len(row) != 16:
            raise SystemExit(f'loose flint: row {z} is {len(row)} wide')
        for x, ch in enumerate(row):
            img.putpixel((x, z), CUBE_PALETTE[ch] + (255,))
    return img


def cube_element(x, z, turn):
    """A cube of flint, its top and sides from their patches, its bottom left out where a floor covers it."""
    top = [CUBE_TOP[0], CUBE_TOP[1], CUBE_TOP[0] + CUBE, CUBE_TOP[1] + CUBE]
    side = [CUBE_SIDE[0], CUBE_SIDE[1], CUBE_SIDE[0] + CUBE, CUBE_SIDE[1] + CUBE]
    faces = {'up': {'uv': top, 'texture': '#flint'},
             'down': {'uv': top, 'texture': '#flint', 'cullface': 'down'}}
    faces.update({d: {'uv': side, 'texture': '#flint'} for d in ('north', 'east', 'south', 'west')})
    el = {'from': [x, 0, z], 'to': [x + CUBE, CUBE, z + CUBE], 'faces': faces}
    if turn:
        el['rotation'] = {'origin': [x + CUBE / 2, 0, z + CUBE / 2], 'axis': 'y', 'angle': turn}
    return el


def loose_flint():
    G.save_png(cube_texture(), G.asset('textures', 'block', 'loose_flint.png'))
    tex = 'esoterra_core:block/loose_flint'
    for pieces, cubes in LOOSE_CUBES.items():
        G.write_json(G.asset('models', 'block', f'loose_flint_{pieces}.json'), {
            'textures': {'flint': tex, 'particle': tex}, 'elements': [cube_element(*c) for c in cubes]})
    # each count turned by its facing, set when it goes down, so its outline turns with it (LooseFlintBlock.SHAPES; its
    # spot in the block is moved a little too, by where it lies)
    D.states('loose_flint', {'variants': {
        f'facing={facing},pieces={pieces}': dict({'model': f'esoterra_core:block/loose_flint_{pieces}'},
                                                 **({'y': y} if y else {}))
        for pieces in LOOSE_CUBES for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    # it breaks into its flint, a piece for each cube
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'loose_flint.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:flint',
            'functions': [{'function': 'minecraft:set_count', 'count': n, 'add': False, 'conditions': [{
                'condition': 'minecraft:block_state_property', 'block': 'esoterra_core:loose_flint',
                'properties': {'pieces': str(n)}}]} for n in LOOSE_CUBES if n > 1]
            + [{'function': 'minecraft:explosion_decay'}]}]}]})
    # what it lies on in caves (flint/LooseFlintFeature): stone and gravel only (Taran, 2026-12-08: "have them only
    # generate on top of stone or gravel"): the overworld's stones, the dark ones some lands have, Create's, the painted
    # rock of Esoterra: Depths' dry lands where it is installed, and gravel; no dirt, sand, clay, ore or anything built
    # (until 0.161.0 the whole of Depths' cave_rock, which holds dirt, clay, moss and every ore)
    D.add_tag('esoterra_core', 'blocks', 'loose_flint_ground', [
        '#minecraft:base_stone_overworld', '#forge:gravel',
        'minecraft:basalt', 'minecraft:smooth_basalt', 'minecraft:blackstone',
        'create:asurine', 'create:crimsite', 'create:limestone', 'create:ochrum', 'create:scoria', 'create:scorchia',
        'create:veridium', {'id': '#esoterra_depths:painted_rock', 'required': False}])
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update({'block.esoterra_core.loose_flint': 'Flint'}))

    # a few columns a chunk, each looked down from the ground for a cave floor (the feature does the looking)
    G.write_json(G.data('esoterra_core', 'worldgen', 'configured_feature', 'loose_flint.json'),
                 {'type': 'esoterra_core:loose_flint', 'config': {}})
    G.write_json(G.data('esoterra_core', 'worldgen', 'placed_feature', 'loose_flint.json'), {
        'feature': 'esoterra_core:loose_flint',
        'placement': [{'type': 'minecraft:count', 'count': LOOSE_FLINT_TRIES}, {'type': 'minecraft:in_square'},
                      {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}]})
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'loose_flint.json'), {
        'type': 'forge:add_features', 'biomes': '#minecraft:is_overworld', 'features': 'esoterra_core:loose_flint',
        'step': 'underground_decoration'})


# columns a chunk looked down for a cave floor to lay flint on (tuned on a dev server: BUILD_NOTES sections 146 and
# 147; 21 since 0.108.1 keeps the flint a chunk 0.108.0 had, now that each spot is a single flake)
LOOSE_FLINT_TRIES = 21
