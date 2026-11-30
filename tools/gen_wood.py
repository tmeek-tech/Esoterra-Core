"""
A chest, a trapped chest and a crafting table in every wood (0.66.0, Taran's ask of 2026-11-30: "Can you add chests and
crafting tables in every wood type?", and on the card, trapped chests too; barrels stay vanilla's). Vanilla's are the
oak ones, so the other ten woods each get their own, read from WoodSpecies.java so the Java stays the one list.
gen_assets.py calls run() after gen_flasks, passing itself; this file adds to the lang and tag files written before it
and owns the files of its own blocks and of the vanilla recipes it takes over.

Each is vanilla's, drawn in its wood. A chest's wood is vanilla's chest moved into the wood's palette in OKLab: its
lightness scaled by the ratio of the woods' planks' mean lightness, its chroma by their chroma (damped, so orange
acacia and yellow bamboo don't glare), its hue turned so oak's lands on the wood's, and nothing darker than FLOOR
(eased in, so the darkest woods' iron bands keep their grain instead of going flat); its lock and the black inside are
vanilla's. A trapped chest is the wood's chest with vanilla's trapped marks laid on as they differ from its plain one.
A crafting table's boards are the wood's own planks, pixel for pixel, where vanilla's are oak's; its frame, legs and
top are vanilla's moved as a chest's wood is, and the tools on it are vanilla's.

Eight of a wood's own planks make its chest and four its table, and its chest with a tripwire hook its trapped chest.
Oak planks, planks of different woods, or another mod's planks make vanilla's, through the recipe type
mcremix:crafting_shaped_mixed_planks (MixedPlanksRecipe), so there is never more than one answer in the grid. Every
recipe that takes vanilla's chest (the hopper, chest minecart, shulker box and chest boats) takes any wood's, and every
one that takes vanilla's crafting table (Create's blueprint and mechanical crafter) any wood's.
"""
import math
import os
import re

import gen_colours as C
import gen_decor as D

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
    """WoodSpecies.java's woods but oak, whose chest and table are vanilla's, and whether each burns."""
    src = open(JAVA).read()
    woods = [(m.group(1), m.group(2) == 'true')
             for m in re.finditer(r'^\t[A-Z_]+\("(\w+)", .*, (true|false)\),?;?$', src, re.M)]
    assert len(woods) == 11 and woods[0][0] == 'oak', woods
    return [w for w, _ in woods[1:]], [w for w, fireproof in woods if fireproof]


WOODS, FIREPROOF = read_woods()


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
    return [f'{w}_{kind}' for w in WOODS]


def m(ids):
    return [f'mcremix:{i}' for i in ids]


# ------------------------------------------------------------------------------------------------ textures

def vanilla(path):
    return C.jar_png(C.MC, f'assets/minecraft/textures/{path}.png')


def lch(lab):
    L, a, b = lab
    return L, math.hypot(a, b), math.atan2(b, a)


def mean_lab(colours):
    labs = [C.oklab(c) for c in colours]
    return tuple(sum(v[k] for v in labs) / len(labs) for k in range(3))


def opaque(img):
    px = img.load()
    return [px[x, y] for y in range(img.height) for x in range(img.width) if px[x, y][3]]


def planks(w):
    return vanilla(f'block/{w}_planks')


class Move:
    """Colours moved from oak's palette into a wood's: the ratio of the planks' mean lightness and (damped) chroma, the
    hue turned by the difference of their mean hues, or by the wood's mean hue less `hue_from` when a region of
    vanilla's texture is a different hue from the planks (a table's top, its legs)."""

    def __init__(self, w):
        self.src = lch(mean_lab(opaque(planks('oak'))))
        self.dst = lch(mean_lab(opaque(planks(w))))

    def __call__(self, rgba, hue_from=None):
        L, c, h = lch(C.oklab(rgba))
        Ls, cs, hs = self.src
        Ld, cd, hd = self.dst
        L = L * Ld / Ls
        L = (L ** EASE + FLOOR ** EASE) ** (1 / EASE)
        c = c * (cd / cs) ** CHROMA
        h = h + hd - (hs if hue_from is None else hue_from)
        return C.from_oklab((L, c * math.cos(h), c * math.sin(h))) + (rgba[3],)


def chest_part(c, x, y):
    """What a pixel of vanilla's chest texture is: clear, the black inside, the iron lock or wood (bands included)."""
    if c[3] == 0:
        return 'clear'
    if c[:3] == (0, 0, 0):
        return 'black'
    if lch(C.oklab(c))[1] < 0.012 and x < 6 and y < 5:
        return 'lock'
    return 'wood'


def chest_texture(w, name, move):
    """A wood's chest texture: vanilla's plain one moved into the wood, and for a trapped one vanilla's trapped marks
    laid on in OKLab as far as they differ from its plain one."""
    plain = vanilla('entity/chest/' + name.replace('trapped', 'normal'))
    pp = plain.load()
    out = plain.copy()
    po = out.load()
    for y in range(plain.height):
        for x in range(plain.width):
            if chest_part(pp[x, y], x, y) == 'wood':
                po[x, y] = move(pp[x, y])
    if name.startswith('trapped'):
        pt = vanilla('entity/chest/' + name).load()
        for y in range(plain.height):
            for x in range(plain.width):
                if pt[x, y] != pp[x, y]:
                    n, t, o = C.oklab(pp[x, y]), C.oklab(pt[x, y]), C.oklab(po[x, y])
                    po[x, y] = C.from_oklab(tuple(o[i] + t[i] - n[i] for i in range(3))) + (pt[x, y][3],)
    return out


def hue(colours):
    return lch(mean_lab(colours))[2]


def table_texture(w, face, move):
    """A wood's crafting table face. Top: vanilla's, every pixel moved; its corner brackets are oak's hue, the disc a
    redder one, so each turns from its own. Front and side: the wood's planks wherever vanilla's are oak's, the edge
    boards, middle leg and cap moved as the legs are, vanilla's tools left as they are."""
    van = vanilla(f'block/crafting_table_{face}')
    pv = van.load()
    out = van.copy()
    po = out.load()
    if face == 'top':
        corner = lambda c: lch(C.oklab(c))[2] > math.radians(70)
        disc = hue([pv[x, y] for y in range(16) for x in range(16) if not corner(pv[x, y])])
        for y in range(16):
            for x in range(16):
                po[x, y] = move(pv[x, y], None if corner(pv[x, y]) else disc)
        return out
    front = vanilla('block/crafting_table_front').load()
    legs = hue([front[x, y] for y in range(16) for x in (7, 8)])
    oak, own = planks('oak').load(), planks(w).load()
    for y in range(16):
        for x in range(16):
            if pv[x, y] == oak[x, y]:
                po[x, y] = own[x, y]
            elif x in (0, 15) or x in (7, 8) or (y <= 1 and 5 <= x <= 10):
                po[x, y] = move(pv[x, y], legs)
    return out


def textures():
    for w in WOODS:
        move = Move(w)
        for name, suffix in CHESTS.items():
            G.save_png(chest_texture(w, name, move), G.asset('textures', 'entity', 'chest', w + suffix + '.png'))
        for face in ('top', 'front', 'side'):
            G.save_png(table_texture(w, face, move),
                       G.asset('textures', 'block', f'{w}_crafting_table_{face}.png'))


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


# ------------------------------------------------------------------------------------------------ data

def loot():
    """As vanilla's: a chest keeps the name it was given in an anvil, a crafting table is itself."""
    for w in WOODS:
        for kind in KINDS:
            name = f'{w}_{kind}'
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
CHEST = ['###', '# #', '###']
TABLE = ['##', '##']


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
    # vanilla's from oak, mixed or other mods' planks (the key is what JEI and the recipe book show; MixedPlanksRecipe
    # takes any planks but all one wood that has its own)
    vanilla_recipe('chest', {'type': 'mcremix:crafting_shaped_mixed_planks', 'category': 'misc', 'group': 'chest',
                             'pattern': CHEST, 'key': {'#': OTHER_PLANKS}, 'result': {'item': 'minecraft:chest'},
                             'show_notification': True})
    vanilla_recipe('crafting_table', {'type': 'mcremix:crafting_shaped_mixed_planks', 'category': 'misc',
                                      'group': 'crafting_table', 'pattern': TABLE, 'key': {'#': OTHER_PLANKS},
                                      'result': {'item': 'minecraft:crafting_table'}, 'show_notification': False})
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
    """Each recipe comes to the recipe book as vanilla's would: a chest's or table's once the player holds its planks
    (vanilla's table it knows from the start), a trapped chest's once they hold a tripwire hook. The first advancement
    of all, vanilla's for getting a crafting table, takes any wood's, as does Create's for its crafting blueprint."""
    for w in WOODS:
        planks_held = [{'items': [f'minecraft:{w}_planks']}]
        unlock('decorations', f'{w}_chest', 'has_planks', planks_held)
        unlock('decorations', f'{w}_crafting_table', 'has_planks', planks_held)
        unlock('redstone', f'{w}_trapped_chest', 'has_tripwire_hook', [{'items': ['minecraft:tripwire_hook']}])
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
    D.add_tag('minecraft', 'blocks', 'mineable/axe', m(chests + trapped + tables))
    # as vanilla's chests: piglins guard them, features don't build over them, Create carries their contents on
    # contraptions, and other mods find them through Forge's tags
    D.add_tag('minecraft', 'blocks', 'guarded_by_piglins', m(chests + trapped))
    D.add_tag('minecraft', 'blocks', 'features_cannot_replace', m(chests))
    D.add_tag('create', 'blocks', 'chest_mounted_storage', m(chests + trapped))
    for kind in ('blocks', 'items'):
        D.add_tag('forge', kind, 'chests/wooden', m(chests + trapped))
        D.add_tag('forge', kind, 'chests/trapped', m(trapped))
    D.add_tag('minecraft', 'items', 'non_flammable_wood',
              m(f'{w}_{kind}' for w in FIREPROOF for kind in KINDS))
    # what recipes take in place of vanilla's chest and crafting table, and the planks that make their own
    D.add_tag('mcremix', 'items', 'wooden_chests', ['minecraft:chest'] + m(chests))
    D.add_tag('mcremix', 'items', 'crafting_tables', ['minecraft:crafting_table'] + m(tables))
    D.add_tag('mcremix', 'items', 'planks_with_own_chests', [f'minecraft:{w}_planks' for w in WOODS])


def lang():
    vanilla_names = C.jar_json(C.MC, 'assets/minecraft/lang/en_us.json')
    text = {}
    for w in WOODS:
        wood = vanilla_names[f'block.minecraft.{w}_planks'].removesuffix(' Planks')
        text[f'block.mcremix.{w}_chest'] = f'{wood} Chest'
        text[f'block.mcremix.{w}_trapped_chest'] = f'Trapped {wood} Chest'
        text[f'block.mcremix.{w}_crafting_table'] = f'{wood} Crafting Table'
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
