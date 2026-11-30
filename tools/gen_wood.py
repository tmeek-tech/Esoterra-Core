"""
A chest, a trapped chest and a crafting table in every wood (0.67.0, Taran's ask of 2026-11-30: "Can you add chests and
crafting tables in every wood type?", and on the card, trapped chests too), and a barrel in every wood (0.73.0, Taran:
"... do barrels in every wood type with a unique look too"). Vanilla's chests and crafting table are the oak ones and
vanilla's barrel the spruce one, so the other woods each get their own, read from WoodSpecies.java so the Java stays
the one list. gen_assets.py calls run() after gen_assembly, passing itself; this file adds to the lang and tag files
written before it and owns the files of its own blocks and of the vanilla recipes it takes over.

Each is drawn in its wood's own look by gen_wood_looks.py (0.73.0, Taran: "a unique look for every chest and crafting
table ... Make the textures high quality"), which this saves.

Eight of a wood's own planks make its chest and four its table, six with two of its slabs its barrel, and its chest
with a tripwire hook its trapped chest. Vanilla's wood's planks, planks of different woods, or another mod's make
vanilla's, through the recipe type mcremix:crafting_shaped_mixed_planks (MixedPlanksRecipe), so there is never more
than one answer in the grid. Every recipe that takes vanilla's chest (the hopper, chest minecart, shulker box and chest
boats) takes any wood's, every one that takes vanilla's crafting table (Create's blueprint and mechanical crafter) any
wood's, and every one that takes vanilla's barrel (Create's postboxes) any wood's.
"""
import math
import os
import re

import gen_colours as C
import gen_decor as D
import gen_wood_looks as LOOKS

G = None  # gen_assets, set by run()

JAVA = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'java', 'com',
                    'mcremix', 'kinetics', 'WoodSpecies.java')
# no pixel of a wood's own darker than this OKLab lightness (eased in), but the black inside a chest and vanilla's tools
FLOOR = 0.20
EASE = 6
# how much of the ratio of the woods' chroma a pixel takes: 1 is all of it
CHROMA = 0.7
# the vanilla chest textures each wood redraws, with the names they take (WoodChestMaterials)
CHESTS = {'normal': '', 'normal_left': '_left', 'normal_right': '_right',
          'trapped': '_trapped', 'trapped_left': '_trapped_left', 'trapped_right': '_trapped_right'}
KINDS = ('chest', 'trapped_chest', 'crafting_table')


def read_woods():
    """WoodSpecies.java's woods, the ones but oak, whose chests and table are vanilla's, the ones but spruce, whose
    barrel is vanilla's, and the ones that never burn."""
    src = open(JAVA).read()
    woods = [(m.group(1), m.group(2) == 'true')
             for m in re.finditer(r'^\t[A-Z_]+\("(\w+)", .*, (true|false)\),?;?$', src, re.M)]
    assert len(woods) == 11 and woods[0][0] == 'oak' and woods[1][0] == 'spruce', woods
    every = [w for w, _ in woods]
    return ([w for w in every if w != 'oak'], [w for w in every if w != 'spruce'],
            [w for w, fireproof in woods if fireproof])


WOODS, BARREL_WOODS, FIREPROOF = read_woods()


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    recipes()
    advancements()
    tags()
    lang()


def names(kind):
    return [f'{w}_{kind}' for w in (BARREL_WOODS if kind == 'barrel' else WOODS)]


def m(ids):
    return [f'mcremix:{i}' for i in ids]


# ------------------------------------------------------------------------------------------------ textures

def vanilla(path):
    return C.jar_png(C.MC, f'assets/minecraft/textures/{path}.png')


def textures():
    """Each wood's look (gen_wood_looks): its chest's textures, single and both halves of a double, plain and trapped
    (the names WoodChestMaterials reads), its crafting table's faces and its barrel's."""
    for w in WOODS:
        look = LOOKS.LOOKS[w]
        for trapped in (False, True):
            tag = '_trapped' if trapped else ''
            G.save_png(look.chest(14, trapped).textures(), G.asset('textures', 'entity', 'chest', f'{w}{tag}.png'))
            left, right = look.chest(30, trapped).textures()
            G.save_png(left, G.asset('textures', 'entity', 'chest', f'{w}{tag}_left.png'))
            G.save_png(right, G.asset('textures', 'entity', 'chest', f'{w}{tag}_right.png'))
        for face, img in zip(('top', 'front', 'side'), look.table()):
            G.save_png(img.image(), G.asset('textures', 'block', f'{w}_crafting_table_{face}.png'))
    for w in BARREL_WOODS:
        for face, img in zip(('side', 'top', 'top_open', 'bottom'), LOOKS.LOOKS[w].barrel()):
            G.save_png(img.image(), G.asset('textures', 'block', f'{w}_barrel_{face}.png'))


# ------------------------------------------------------------------------------------------------ models

def vanilla_model(path):
    """A vanilla model's id, once it is known to be in this version's jar: a missing parent draws an item as the
    magenta and black cube, which no GameTest sees (item/template_chest, which later versions have, is not in 1.20.1)."""
    C.MC.getinfo(f'assets/minecraft/models/{path}.json')
    return 'minecraft:' + path


def models():
    for w in WOODS:
        # a chest is drawn by its block entity's renderer; its model only gives the particles it breaks into, and in
        # the hand vanilla's chest item model (built in, with its places in the hand) hands it to WoodChestItemRenderer
        for kind in ('chest', 'trapped_chest'):
            name = f'{w}_{kind}'
            D.model(name, {'textures': {'particle': f'minecraft:block/{w}_planks'}})
            D.states(name, {'variants': {'': {'model': f'mcremix:block/{name}'}}})
            D.item_model(name, {'parent': vanilla_model('item/chest'),
                                'textures': {'particle': f'minecraft:block/{w}_planks'}})
        name = f'{w}_crafting_table'
        tex = lambda face: f'mcremix:block/{name}_{face}'
        D.model(name, {'parent': vanilla_model('block/cube'), 'textures': {
            'down': f'minecraft:block/{w}_planks', 'up': tex('top'), 'north': tex('front'), 'west': tex('front'),
            'east': tex('side'), 'south': tex('side'), 'particle': tex('front')}})
        D.states(name, {'variants': {'': {'model': f'mcremix:block/{name}'}}})
        D.item_model(name, {'parent': f'mcremix:block/{name}'})
    # a barrel as vanilla's: its top shut or open, turned to face the way it was placed
    states = C.jar_json(C.MC, 'assets/minecraft/blockstates/barrel.json')
    for w in BARREL_WOODS:
        name = f'{w}_barrel'
        tex = lambda face: f'mcremix:block/{name}_{face}'
        for model, top in ((name, tex('top')), (name + '_open', tex('top_open'))):
            D.model(model, {'parent': vanilla_model('block/cube_bottom_top'),
                            'textures': {'bottom': tex('bottom'), 'side': tex('side'), 'top': top}})
        D.states(name, {'variants': {k: dict(v, model=v['model'].replace('minecraft:block/barrel', 'mcremix:block/' + name))
                                     for k, v in states['variants'].items()}})
        D.item_model(name, {'parent': f'mcremix:block/{name}'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    """As vanilla's: a chest or barrel keeps the name it was given in an anvil, a crafting table is itself."""
    for kind in KINDS + ('barrel',):
        for name in names(kind):
            entry = {'type': 'minecraft:item', 'name': 'mcremix:' + name}
            if kind != 'crafting_table':
                entry['functions'] = [{'function': 'minecraft:copy_name', 'source': 'block_entity'}]
            G.write_json(G.data('mcremix', 'loot_tables', 'blocks', name + '.json'), {
                'type': 'minecraft:block',
                'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [entry],
                           'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
                'random_sequence': f'mcremix:blocks/{name}'})


# vanilla's own planks of a wood with no chest of its own, or another mod's: what makes vanilla's chest and table
OTHER_PLANKS = {'type': 'forge:difference', 'base': {'tag': 'minecraft:planks'},
                'subtracted': {'tag': 'mcremix:planks_with_own_chests'}}
# and the planks and slabs of a wood with no barrel of its own (spruce's), or another mod's: what makes vanilla's barrel
BARREL_PLANKS = {'type': 'forge:difference', 'base': {'tag': 'minecraft:planks'},
                 'subtracted': {'tag': 'mcremix:planks_with_own_barrels'}}
BARREL_SLABS = {'type': 'forge:difference', 'base': {'tag': 'minecraft:wooden_slabs'},
                'subtracted': {'tag': 'mcremix:slabs_with_own_barrels'}}
CHEST = ['###', '# #', '###']
TABLE = ['##', '##']
BARREL = ['PSP', 'P P', 'PSP']


def vanilla_recipe(path, obj):
    G.write_json(G.data('minecraft', 'recipes', path + '.json'), obj)


def recipes():
    for w in WOODS:
        own = {'item': f'minecraft:{w}_planks'}
        G.recipe(f'{w}_chest', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'group': 'chest',
                                'pattern': CHEST, 'key': {'#': own}, 'result': {'item': f'mcremix:{w}_chest'},
                                'show_notification': True})
        G.recipe(f'{w}_trapped_chest', {'type': 'minecraft:crafting_shapeless', 'category': 'redstone',
                                        'group': 'trapped_chest',
                                        'ingredients': [{'item': f'mcremix:{w}_chest'},
                                                        {'item': 'minecraft:tripwire_hook'}],
                                        'result': {'item': f'mcremix:{w}_trapped_chest'}})
        G.recipe(f'{w}_crafting_table', {'type': 'minecraft:crafting_shaped', 'category': 'misc',
                                         'group': 'crafting_table', 'pattern': TABLE, 'key': {'#': own},
                                         'result': {'item': f'mcremix:{w}_crafting_table'},
                                         'show_notification': False})
    for w in BARREL_WOODS:
        G.recipe(f'{w}_barrel', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'group': 'barrel',
                                 'pattern': BARREL, 'key': {'P': {'item': f'minecraft:{w}_planks'},
                                                            'S': {'item': f'minecraft:{w}_slab'}},
                                 'result': {'item': f'mcremix:{w}_barrel'}, 'show_notification': True})
    # vanilla's from oak, mixed or other mods' planks (the key is what JEI and the recipe book show; MixedPlanksRecipe
    # takes any planks but all one wood that has its own)
    vanilla_recipe('chest', {'type': 'mcremix:crafting_shaped_mixed_planks', 'category': 'misc', 'group': 'chest',
                             'pattern': CHEST, 'key': {'#': OTHER_PLANKS}, 'result': {'item': 'minecraft:chest'},
                             'show_notification': True})
    vanilla_recipe('crafting_table', {'type': 'mcremix:crafting_shaped_mixed_planks', 'category': 'misc',
                                      'group': 'crafting_table', 'pattern': TABLE, 'key': {'#': OTHER_PLANKS},
                                      'result': {'item': 'minecraft:crafting_table'}, 'show_notification': False})
    vanilla_recipe('barrel', {'type': 'mcremix:crafting_shaped_mixed_planks', 'category': 'misc', 'group': 'barrel',
                              'pattern': BARREL, 'key': {'P': BARREL_PLANKS, 'S': BARREL_SLABS},
                              'takes': {'P': 'minecraft:planks', 'S': 'minecraft:wooden_slabs'},
                              'own': 'mcremix:planks_with_own_barrels',
                              'result': {'item': 'minecraft:barrel'}, 'show_notification': True})
    trapped = C.jar_json(C.MC, 'data/minecraft/recipes/trapped_chest.json')
    trapped['group'] = 'trapped_chest'
    vanilla_recipe('trapped_chest', trapped)
    # what takes vanilla's chest takes any wood's
    chest_boats = [f'{w}_chest_boat' for w in ('oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove',
                                                 'cherry')]
    for path in ['hopper', 'chest_minecart', 'shulker_box', 'bamboo_chest_raft'] + chest_boats:
        vanilla_recipe(path, swapped(C.jar_json(C.MC, f'data/minecraft/recipes/{path}.json'),
                                     'minecraft:chest', 'mcremix:wooden_chests'))
    # and what takes vanilla's crafting table, any wood's
    for path in ('crafting/appliances/crafting_blueprint', 'crafting/kinetics/mechanical_crafter'):
        G.write_json(G.data('create', 'recipes', path + '.json'),
                     swapped(C.jar_json(C.CREATE, f'data/create/recipes/{path}.json'),
                             'minecraft:crafting_table', 'mcremix:crafting_tables'))
    # and what takes vanilla's barrel, any wood's: Create's postboxes, its own colours' and the new colours' (written
    # by gen_colours before this)
    for path in postboxes('recipes'):
        G.write_json(G.data('create', 'recipes', path + '.json'),
                     swapped(postbox_json('recipes', path), 'minecraft:barrel', 'mcremix:wooden_barrels'))


POSTBOX_DIR = 'crafting/logistics'


def postboxes(kind):
    """The paths of every postbox's recipe or recipe advancement, Create's own colours' and the new colours'."""
    sub = 'recipes' if kind == 'recipes' else 'advancements/recipes/building_blocks'
    made = lambda name: name.endswith('_postbox.json') and '_from_' not in name  # not those dyed from another
    own = {n[len(f'data/create/{sub}/'):-5] for n in C.CREATE.namelist()
           if n.startswith(f'data/create/{sub}/{POSTBOX_DIR}/') and made(n)}
    folder = G.data('create', *sub.split('/'), *POSTBOX_DIR.split('/'))
    new = {f'{POSTBOX_DIR}/{f[:-5]}' for f in os.listdir(folder) if made(f)} if os.path.isdir(folder) else set()
    assert len(own) == 16 and len(new) == 16, (kind, len(own), len(new))
    return sorted(own | new)


def postbox_json(kind, path):
    """A postbox's recipe or advancement as it stands: the new colours' as gen_colours wrote it, Create's from its jar."""
    sub = 'recipes' if kind == 'recipes' else 'advancements/recipes/building_blocks'
    written = G.data('create', *sub.split('/'), *(path + '.json').split('/'))
    if os.path.exists(written):
        with open(written) as f:
            return __import__('json').load(f)
    return C.jar_json(C.CREATE, f'data/create/{sub}/{path}.json')


def swapped(obj, item, tag):
    """A recipe with every ingredient that is just `item` made the tag instead; it must have one."""
    count = 0

    def swap(i):
        nonlocal count
        if i == {'item': item}:
            count += 1
            return {'tag': tag}
        return i
    if 'key' in obj:
        obj['key'] = {k: swap(v) for k, v in obj['key'].items()}
    if 'ingredients' in obj:
        obj['ingredients'] = [swap(i) for i in obj['ingredients']]
    assert count, (obj, item)
    return obj


def advancements():
    """Each recipe comes to the recipe book as vanilla's would: a chest's, table's or barrel's once the player holds
    its planks (vanilla's table it knows from the start), a trapped chest's once they hold a tripwire hook. The first
    advancement of all, vanilla's for getting a crafting table, takes any wood's, as does Create's for its crafting
    blueprint, and Create's postboxes come to the book with any wood's barrel."""
    for w in WOODS:
        planks_held = [{'items': [f'minecraft:{w}_planks']}]
        unlock('decorations', f'{w}_chest', 'has_planks', planks_held)
        unlock('decorations', f'{w}_crafting_table', 'has_planks', planks_held)
        unlock('redstone', f'{w}_trapped_chest', 'has_tripwire_hook', [{'items': ['minecraft:tripwire_hook']}])
    for w in BARREL_WOODS:
        unlock('decorations', f'{w}_barrel', 'has_planks', [{'items': [f'minecraft:{w}_planks']}])
    for path in postboxes('advancements'):
        adv = postbox_json('advancements', path)
        assert adv['criteria']['has_barrel']['conditions']['items'] == [{'items': ['minecraft:barrel']}], path
        adv['criteria']['has_barrel']['conditions']['items'] = [{'tag': 'mcremix:wooden_barrels'}]
        G.write_json(G.data('create', 'advancements', 'recipes', 'building_blocks', *(path + '.json').split('/')), adv)
    root = C.jar_json(C.MC, 'data/minecraft/advancements/story/root.json')
    assert root['criteria']['crafting_table']['conditions']['items'] == [{'items': ['minecraft:crafting_table']}]
    root['criteria']['crafting_table']['conditions']['items'] = [{'tag': 'mcremix:crafting_tables'}]
    G.write_json(G.data('minecraft', 'advancements', 'story', 'root.json'), root)
    # and Create's blueprint, which takes any wood's table, comes to the book once the player holds any wood's
    path = 'recipes/misc/crafting/appliances/crafting_blueprint'
    blueprint = C.jar_json(C.CREATE, f'data/create/advancements/{path}.json')
    assert blueprint['criteria']['has_item']['conditions']['items'] == [{'items': ['minecraft:crafting_table']}]
    blueprint['criteria']['has_item']['conditions']['items'] = [{'tag': 'mcremix:crafting_tables'}]
    G.write_json(G.data('create', 'advancements', path + '.json'), blueprint)


def unlock(group, recipe, criterion, items):
    G.write_json(G.data('mcremix', 'advancements', 'recipes', group, recipe + '.json'), {
        'parent': 'minecraft:recipes/root',
        'criteria': {
            criterion: {'conditions': {'items': items}, 'trigger': 'minecraft:inventory_changed'},
            'has_the_recipe': {'conditions': {'recipe': 'mcremix:' + recipe}, 'trigger': 'minecraft:recipe_unlocked'}},
        'requirements': [[criterion, 'has_the_recipe']],
        'rewards': {'recipes': ['mcremix:' + recipe]},
        'sends_telemetry_event': False})


def tags():
    chests, trapped, tables = names('chest'), names('trapped_chest'), names('crafting_table')
    barrels = names('barrel')
    D.add_tag('minecraft', 'blocks', 'mineable/axe', m(chests + trapped + tables + barrels))
    # as vanilla's chests: piglins guard them, features don't build over them, Create carries their contents on
    # contraptions, and other mods find them through Forge's tags
    D.add_tag('minecraft', 'blocks', 'guarded_by_piglins', m(chests + trapped + barrels))
    D.add_tag('minecraft', 'blocks', 'features_cannot_replace', m(chests))
    D.add_tag('create', 'blocks', 'chest_mounted_storage', m(chests + trapped))
    for kind in ('blocks', 'items'):
        D.add_tag('forge', kind, 'chests/wooden', m(chests + trapped))
        D.add_tag('forge', kind, 'chests/trapped', m(trapped))
        # Forge's forge:barrels takes these: Create counts a barrel as one inventory through it
        D.add_tag('forge', kind, 'barrels/wooden', m(barrels))
    # as vanilla's barrel: Create carries its contents on contraptions, and copycats can take its look
    D.add_tag('create', 'blocks', 'simple_mounted_storage', m(barrels))
    D.add_tag('create', 'blocks', 'copycat_allow', m(barrels))
    D.add_tag('minecraft', 'items', 'non_flammable_wood',
              m(f'{w}_{kind}' for w in FIREPROOF for kind in KINDS + ('barrel',)))
    # what recipes take in place of vanilla's chest and crafting table, and the planks that make their own
    D.add_tag('mcremix', 'items', 'wooden_chests', ['minecraft:chest'] + m(chests))
    D.add_tag('mcremix', 'items', 'crafting_tables', ['minecraft:crafting_table'] + m(tables))
    D.add_tag('mcremix', 'items', 'planks_with_own_chests', [f'minecraft:{w}_planks' for w in WOODS])
    D.add_tag('mcremix', 'items', 'wooden_barrels', ['minecraft:barrel'] + m(barrels))
    D.add_tag('mcremix', 'items', 'planks_with_own_barrels', [f'minecraft:{w}_planks' for w in BARREL_WOODS])
    D.add_tag('mcremix', 'items', 'slabs_with_own_barrels', [f'minecraft:{w}_slab' for w in BARREL_WOODS])


def lang():
    vanilla_names = C.jar_json(C.MC, 'assets/minecraft/lang/en_us.json')
    text = {}
    for w in WOODS:
        wood = vanilla_names[f'block.minecraft.{w}_planks'].removesuffix(' Planks')
        text[f'block.mcremix.{w}_chest'] = f'{wood} Chest'
        text[f'block.mcremix.{w}_trapped_chest'] = f'Trapped {wood} Chest'
        text[f'block.mcremix.{w}_crafting_table'] = f'{wood} Crafting Table'
    for w in BARREL_WOODS:
        wood = vanilla_names[f'block.minecraft.{w}_planks'].removesuffix(' Planks')
        text[f'block.mcremix.{w}_barrel'] = f'{wood} Barrel'
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
