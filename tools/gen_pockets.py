"""
The crystal pockets (0.170.0; Taran, 2026-12-31: "I didn't want to add ore that the player wouldn't care about ... Are you
able to make the useless ores like a treasure hunt? Maybe give them things that indicate their presence and finding them
should feel like a satisfying discovery"). The eight minerals a player has little use for are in no ordinary ore body any
more. Each fills sealed rooms of its own, grown over with crystals (pockets/PocketKind.java), with a trail of clues to it:

  loose pieces   the mineral's own item lying on the ground, thicker toward the outcrop: what prospectors call float, and
                 follow uphill
  an outcrop     where the vein comes to the surface, stained by the ochre its ore rusts to
  a thread       of vein quartz, or the pocket's own rock, leading down, richer as it goes; rock near the room rings
  the pocket     lined with crystals in three sizes, with one showpiece, which rings a note of its own

This writes their models (shape_pockets.py builds them, from art_pockets.py's sheets), block states, loot, tags, recipes,
the structures and where they lie, the glint, the sounds, the advancements and the text. The kinds' order, their ochres and
their notes are PocketKind.java's.
"""
import json
import os
import re
import shutil

import gen_decor as D
import shape_pockets as S

G = None
KINDS = os.path.join('java', 'com', 'mcremix', 'pockets', 'PocketKind.java')
SOUNDS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'crystal_pockets')
LOOKS = 2  # of each size of a cluster
SIZES, PIECES = (1, 2, 3), (1, 2, 3)


def read_kinds():
    """The kinds in their order: id -> (its rock, its form, its company, its ochre or None), from PocketKind.java."""
    text = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', KINDS)).read()
    kinds = {}
    for m in re.finditer(r'^\t([A-Z_]+)\(Mineral\.\1, Host\.([A-Z_]+), Form\.([A-Z]+), "(\w+)", [\d.f]+, ("(\w+)"|null)', text,
                         re.M):
        kinds[m.group(1).lower()] = (m.group(2).lower(), m.group(3), m.group(4), m.group(6))
    assert len(kinds) == 8, kinds
    return kinds


KIND = read_kinds()
MINERALS = list(KIND)
OCHRES = {ochre: mineral for mineral, (_, _, _, ochre) in KIND.items() if ochre}
CLUSTERS = MINERALS + ['rock_crystal']
NOTES = ('C', 'D', 'E', 'F', 'G', 'A', 'B', 'high C')


def run(gen):
    global G
    G = gen
    models()
    loot()
    tags()
    recipes()
    worldgen()
    glint()
    sounds()
    advancements()
    lang()


# ------------------------------------------------------------------------------------------------ models

def write_model(name, model):
    """A crystal's model, a box to a line, as some have a hundred."""
    head = json.dumps({k: v for k, v in model.items() if k != 'elements'}, indent=2)[:-2]
    boxes = ',\n'.join('    ' + json.dumps(box, separators=(',', ':')) for box in model['elements'])
    path = G.asset('models', 'block', *name.split('/')) + '.json'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(head + ',\n  "elements": [\n' + boxes + '\n  ]\n}\n')


def ref(name, **turn):
    return dict({'model': f'esoterra_core:block/{name}'}, **{k: v for k, v in turn.items() if v})


# a crystal standing on the floor turned onto each side: the way it points
ON = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'east': {'x': 90, 'y': 90}, 'south': {'x': 90, 'y': 180},
      'west': {'x': 90, 'y': 270}}
TURN = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}
# a crust lies on the north side of its space, as glow lichen's does
SIDE = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}

# a showpiece in a slot, small enough to be seen whole
SHOWN = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -2.6, 0], 'scale': [.42] * 3},
         'ground': {'translation': [0, 2, 0], 'scale': [.25] * 3},
         'fixed': {'rotation': [0, 180, 0], 'translation': [0, -3, 0], 'scale': [.5] * 3},
         'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.3] * 3},
         'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 1, 0], 'scale': [.32] * 3},
         'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 1, 0], 'scale': [.32] * 3}}
CLUSTER_SHOWN = {'gui': {'rotation': [30, 225, 0], 'translation': [0, .5, 0], 'scale': [.68] * 3}}


def models():
    for mineral in CLUSTERS:
        name = f'{mineral}_cluster'
        for size in SIZES:
            for look in range(LOOKS):
                write_model(f'crystal/{name}_{size}_{look}', S.cluster(mineral, size, look).model())
        variants = {}
        for facing, turn in ON.items():
            for size in SIZES:
                looks = [ref(f'crystal/{name}_{size}_{look}', **turn) for look in range(LOOKS)]
                if facing in ('up', 'down'):  # turned any way round
                    looks = [dict(look, y=y) if y else look for look in looks for y in (0, 90, 180, 270)]
                variants[f'facing={facing},size={size}'] = looks
        D.states(name, {'variants': variants})
        D.item_model(name, {'parent': f'esoterra_core:block/crystal/{name}_2_0', 'display': CLUSTER_SHOWN})
    for mineral in MINERALS:
        for count in PIECES:
            write_model(f'crystal/loose_{mineral}_{count}', S.loose(mineral, count).model())
        D.states(f'loose_{mineral}', {'variants': {f'facing={facing},pieces={count}': ref(f'crystal/loose_{mineral}_{count}', **turn)
                                                  for facing, turn in TURN.items() for count in PIECES}})
        name = f'{mineral}_showpiece'
        write_model(f'crystal/{name}', S.showpiece(mineral).model())
        D.states(name, {'variants': {f'facing={facing}': ref(f'crystal/{name}', **turn) for facing, turn in TURN.items()}})
        D.item_model(name, {'parent': f'esoterra_core:block/crystal/{name}', 'display': SHOWN})
    for ochre in OCHRES:
        looks = [f'{ochre}_{k}' if k else ochre for k in range(5)]
        for look in looks:
            texture = f'esoterra_core:block/{look}'
            D.model(look, {'ambientocclusion': False, 'textures': {'particle': texture, 'crust': texture}, 'elements': [{
                'from': [0, 0, 0.1], 'to': [16, 16, 0.1], 'faces': {
                    'north': {'uv': [16, 0, 0, 16], 'texture': '#crust'}, 'south': {'uv': [0, 0, 16, 16], 'texture': '#crust'}}}]})
        parts, bare = [], {side: 'false' for side in SIDE}
        for side, turn in SIDE.items():
            # the last two have run down the rock, so they are for upright faces
            all_looks = [dict(ref(look, **turn), uvlock=True) for look in (looks[:3] if side in ('up', 'down') else looks)]
            parts += [{'when': {side: 'true'}, 'apply': all_looks}, {'when': bare, 'apply': all_looks}]
        D.states(ochre, {'multipart': parts})
        D.item_model(ochre, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:block/{ochre}'}})


# ------------------------------------------------------------------------------------------------ data

SILK = {'condition': 'minecraft:match_tool', 'predicate': {
    'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
# what a cluster breaks into by its size, before Fortune: a mineral's, and rock crystal's quartz
GIVES = {1: (1, 1), 2: (2, 3), 3: (5, 7)}
QUARTZ_GIVES = {1: (1, 1), 2: (1, 2), 3: (3, 4)}


def has(block, **state):
    return {'condition': 'minecraft:block_state_property', 'block': f'esoterra_core:{block}', 'properties': state}


def count(n, when):
    lo, hi = n if isinstance(n, tuple) else (n, n)
    return {'function': 'minecraft:set_count', 'add': False,
            'count': lo if lo == hi else {'type': 'minecraft:uniform', 'min': lo, 'max': hi}, 'conditions': [when]}


def table(name, entry):
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [entry]}],
        'random_sequence': f'esoterra_core:blocks/{name}'})


def loot():
    decay = {'function': 'minecraft:explosion_decay'}
    for mineral in CLUSTERS:
        name = f'{mineral}_cluster'
        drop, gives = (f'esoterra_core:{mineral}', GIVES) if mineral in KIND else ('minecraft:quartz', QUARTZ_GIVES)
        table(name, {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': f'esoterra_core:{name}', 'conditions': [SILK],
             'functions': [count(size, has(name, size=str(size))) for size in SIZES if size > 1] + [decay]},
            {'type': 'minecraft:item', 'name': drop, 'functions': [
                count(gives[size], has(name, size=str(size))) for size in SIZES if gives[size] != (1, 1)] + [
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, decay]}]})
    for mineral in MINERALS:
        name = f'loose_{mineral}'
        table(name, {'type': 'minecraft:item', 'name': f'esoterra_core:{mineral}', 'functions': [
            count(n, has(name, pieces=str(n))) for n in PIECES if n > 1] + [decay]})
        # one always comes away whole, an explosion's too: there is no other in its pocket
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', f'{mineral}_showpiece.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
                {'type': 'minecraft:item', 'name': f'esoterra_core:{mineral}_showpiece'}]}]})
    for ochre in OCHRES:  # one for each side of its space it covers
        table(ochre, {'type': 'minecraft:item', 'name': f'esoterra_core:{ochre}', 'functions': [
            {'function': 'minecraft:set_count', 'add': True, 'count': 1, 'conditions': [has(ochre, **{side: 'true'})]}
            for side in SIDE] + [{'function': 'minecraft:set_count', 'add': True, 'count': -1}, decay]})


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', [f'esoterra_core:{name}' for name in
              [f'{m}_cluster' for m in CLUSTERS] + [f'{m}_showpiece' for m in MINERALS] + list(OCHRES)])
    # the eight minerals themselves, for whatever asks after all of them
    D.add_tag('esoterra_core', 'items', 'crystal_pocket_minerals', [f'esoterra_core:{m}' for m in MINERALS])
    D.add_tag('esoterra_core', 'items', 'showpieces', [f'esoterra_core:{m}_showpiece' for m in MINERALS])


def recipes():
    item = G.item
    # a cluster brought home whole and broken up after all
    for mineral in CLUSTERS:
        drop = f'esoterra_core:{mineral}' if mineral in KIND else 'minecraft:quartz'
        G.recipe(f'crushing/{mineral}_cluster', {
            'type': 'create:crushing', 'ingredients': [item(f'esoterra_core:{mineral}_cluster')], 'processingTime': 150,
            'results': [item(drop), {'item': drop, 'chance': 0.75}]})
    # what painters ground such earths up for; and mustard gold is gold, if a dull sponge of it
    into = {'antimony_ochre': 'esoterra_core:ochre_dye', 'bismuth_ochre': 'minecraft:yellow_dye',
            'tungstic_ochre': 'minecraft:yellow_dye', 'molybdic_ochre': 'minecraft:yellow_dye',
            'scorodite': 'esoterra_core:mint_dye', 'mustard_gold': 'minecraft:gold_nugget'}
    for ochre in OCHRES:
        what = into[ochre]
        G.recipe(f'crafting/{what.split(":")[1]}_from_{ochre}', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item(f'esoterra_core:{ochre}')],
            'result': item(what)})


# ------------------------------------------------------------------------------------------------ where they lie

def maybe(*tags):
    return [{'id': tag, 'required': False} for tag in tags]


# the lands over each kind's pockets: every land has two kinds or more, and Esoterra: Depths' own lands are in every list
# the land they are cut from is in
LANDS = {
    'native_bismuth': ['#minecraft:is_taiga', '#minecraft:is_hill', '#minecraft:is_mountain', 'minecraft:snowy_plains',
                       'minecraft:ice_spikes', *maybe('#forge:is_mountain', '#forge:is_peak')],
    'calaverite': ['#minecraft:is_mountain', '#minecraft:is_hill', '#minecraft:is_badlands', 'minecraft:savanna_plateau',
                   'minecraft:windswept_savanna', *maybe('#forge:is_mountain', '#forge:is_peak')],
    'wolframite': ['#minecraft:is_hill', '#minecraft:is_mountain', '#minecraft:is_taiga', 'minecraft:birch_forest',
                   'minecraft:old_growth_birch_forest', *maybe('#esoterra_depths:rock/granite', '#forge:is_mountain')],
    'arsenopyrite': ['#minecraft:is_mountain', '#minecraft:is_hill', '#minecraft:is_jungle', '#minecraft:is_savanna',
                     'minecraft:dark_forest', *maybe('#forge:is_mountain', '#forge:is_jungle')],
    'molybdenite': ['#minecraft:is_mountain', '#minecraft:is_hill', 'minecraft:grove', 'minecraft:snowy_plains',
                    'minecraft:ice_spikes', *maybe('#forge:is_mountain', '#forge:is_peak', '#forge:is_slope')],
    'stibnite': ['#minecraft:is_forest', '#minecraft:is_taiga', '#minecraft:is_jungle', 'minecraft:plains',
                 'minecraft:sunflower_plains', 'minecraft:swamp', 'minecraft:mangrove_swamp', 'minecraft:mushroom_fields',
                 *maybe('#forge:is_plains', '#forge:is_swamp', '#forge:is_jungle')],
    'barite': ['minecraft:desert', '#minecraft:is_badlands', '#minecraft:is_savanna', 'minecraft:plains',
               'minecraft:sunflower_plains', *maybe('#forge:is_desert', '#forge:is_plains')],
    'celestine': ['minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:meadow', 'minecraft:cherry_grove',
                  'minecraft:desert', 'minecraft:swamp', 'minecraft:mangrove_swamp', 'minecraft:mushroom_fields',
                  '#minecraft:is_forest', *maybe('#forge:is_plains', '#forge:is_swamp', '#forge:is_desert')],
}
# one trail to every 256 blocks square of dry land, and in the Wasteland one pocket to every 192
SPACING, SEPARATION = 16, 7
DEEP_SPACING, DEEP_SEPARATION = 12, 5


def worldgen():
    def structure(name, mineral, biomes, **more):
        G.write_json(G.data('esoterra_core', 'worldgen', 'structure', name + '.json'), dict({
            'type': 'esoterra_core:crystal_pocket', 'mineral': mineral, 'biomes': biomes, 'spawn_overrides': {},
            # after the ores, and after the springs, one of which would run into calaverite's tuff
            'step': 'vegetal_decoration'}, **more))

    def lands(name, values):
        G.write_json(G.data('esoterra_core', 'tags', 'worldgen', 'biome', 'has_structure', name + '.json'),
                     {'replace': False, 'values': values})

    def laid(name, structures, spacing, separation, salt, **more):
        G.write_json(G.data('esoterra_core', 'worldgen', 'structure_set', name + '.json'), {
            'structures': [{'structure': f'esoterra_core:{s}', 'weight': 1} for s in structures],
            'placement': dict({'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': separation, 'salt': salt},
                              **more)})

    assert list(LANDS) == MINERALS, 'a kind without its lands'
    for mineral in MINERALS:
        structure(f'{mineral}_pocket', mineral, f'#esoterra_core:has_structure/{mineral}_pocket')
        lands(f'{mineral}_pocket', LANDS[mineral])
    laid('crystal_pockets', [f'{m}_pocket' for m in MINERALS], SPACING, SEPARATION, 1700170, exclusion_zone={
        'other_set': 'minecraft:villages', 'chunk_count': 6})
    # Esoterra: Depths' calaverite, in its Wasteland: laid out from the surface, so any land may be over one, and the
    # biome at the pocket itself decides (PocketStructure.DEEP_BIOMES)
    deep = 'calaverite_pocket_deep'
    structure(deep, 'calaverite', '#minecraft:is_overworld', deep=True)
    lands(deep, maybe('esoterra_depths:wasteland', 'esoterra_depths:ash_hollows'))
    laid('crystal_pockets_deep', [deep], DEEP_SPACING, DEEP_SEPARATION, 1700171)
    G.write_json(G.data('esoterra_core', 'tags', 'worldgen', 'structure', 'crystal_pockets.json'),
                 {'replace': False, 'values': [f'esoterra_core:{m}_pocket' for m in MINERALS] + [f'esoterra_core:{deep}']})


# ------------------------------------------------------------------------------------------------ the find

def glint():
    G.write_json(G.asset('particles', 'crystal_glint.json'),
                 {'textures': [f'esoterra_core:crystal_glint_{k}' for k in range(3)]})


def sounds():
    out = G.asset('sounds', 'crystal_pockets')
    os.makedirs(out, exist_ok=True)
    for name in sorted(os.listdir(SOUNDS)):
        shutil.copyfile(os.path.join(SOUNDS, name), os.path.join(out, name))

    def sound(files, subtitle, **more):
        return dict({'sounds': [dict({'name': f'esoterra_core:crystal_pockets/{file}'}, **more) for file in files],
                     'subtitle': f'subtitles.esoterra_core.{subtitle}'})
    D.merge_json(G.asset('sounds.json'), lambda obj: obj.update({
        'pocket.hollow_ring': sound([f'hollow_ring_{k}' for k in (1, 2, 3)], 'pocket.hollow_ring'),
        'pocket.found': sound(['found'], 'pocket.found', attenuation_distance=32),
        'showpiece.note': sound(['note'], 'showpiece.note', attenuation_distance=48)}))


# each pocket's advancement: its title, and what finding one is
FOUND = {
    'native_bismuth': ('Light as a Feather', 'Find a pocket of native bismuth, grown in plumes heavier than iron'),
    'calaverite': ('A Room of Gold', 'Find a pocket of calaverite. The miners who found the richest hung a steel door on it'),
    'wolframite': ("The Wolf's Den", 'Find a pocket of wolframite, black blades among points of quartz'),
    'arsenopyrite': ('The Garlic Cellar', 'Find a pocket of arsenopyrite. The smell of garlic is arsenic'),
    'molybdenite': ('The Silver Library', 'Find a pocket of molybdenite, its leaves grown in books'),
    'stibnite': ('The Sword Room', 'Find a pocket of stibnite, its blades as long as your arm'),
    'barite': ('A Bed of Roses', 'Find a pocket of barite, every crystal of it a rose of stone'),
    'celestine': ('A Piece of the Sky', 'Find a pocket of celestine, named for its blue'),
}


def advancements():
    def write(name, obj):
        G.write_json(G.data('esoterra_core', 'advancements', 'pockets', name + '.json'), obj)

    def shown(icon, title, frame='task', **more):
        key = f'advancements.esoterra_core.pockets.{title}'
        return dict({'icon': {'item': f'esoterra_core:{icon}'}, 'title': {'translate': key + '.title'},
                     'description': {'translate': key + '.description'}, 'frame': frame}, **more)

    found = lambda mineral: {'trigger': 'esoterra_core:found_pocket', 'conditions': {'mineral': mineral}}
    write('root', {
        'display': shown('stibnite', 'root', background='minecraft:textures/block/deepslate.png'),
        'criteria': {'crystal': {'trigger': 'minecraft:inventory_changed', 'conditions': {
            'items': [{'tag': 'esoterra_core:crystal_pocket_minerals'}]}},
            'pocket': {'trigger': 'esoterra_core:found_pocket'}},
        'requirements': [['crystal', 'pocket']]})
    for mineral in MINERALS:
        write(mineral, {'parent': 'esoterra_core:pockets/root', 'display': shown(f'{mineral}_showpiece', mineral, 'goal'),
                        'criteria': {'found': found(mineral)}})
    write('all', {'parent': 'esoterra_core:pockets/root', 'display': shown('vein_quartz', 'all', 'challenge'),
                  'criteria': {mineral: found(mineral) for mineral in MINERALS}, 'rewards': {'experience': 100}})
    # the first of any, for the quest book: nobody is told of it
    write('any', {'criteria': {'found': {'trigger': 'esoterra_core:found_pocket'}}})


# ------------------------------------------------------------------------------------------------ text

NAMES = {'native_bismuth': 'Native Bismuth', 'rock_crystal': 'Rock Crystal'}
SHOWPIECES = {'native_bismuth': 'Bismuth Plumes', 'calaverite': 'Calaverite Blades', 'wolframite': 'Wolframite Fangs',
              'arsenopyrite': 'Arsenopyrite Crown', 'molybdenite': 'Molybdenite Book', 'stibnite': 'Stibnite Swords',
              'barite': 'Barite Rose', 'celestine': 'Celestine Spires'}
SAYS = {
    'antimony_ochre': 'What _stibnite_ rusts to, straw yellow: there is a _crystal pocket_ of it near. It grinds into _ochre '
                      'dye_.',
    'bismuth_ochre': 'What _native bismuth_ rusts to, greenish yellow: there is a _crystal pocket_ of it near. It grinds into '
                     '_yellow dye_.',
    'tungstic_ochre': 'What _wolframite_ rusts to, bright yellow: there is a _crystal pocket_ of it near. It grinds into '
                      '_yellow dye_.',
    'molybdic_ochre': 'What _molybdenite_ rusts to, canary yellow: there is a _crystal pocket_ of it near. It grinds into '
                      '_yellow dye_.',
    'scorodite': 'What _arsenopyrite_ rusts to, sea green: there is a _crystal pocket_ of it near. It grinds into _mint dye_.',
    'mustard_gold': 'What weather leaves of _calaverite_ once its tellurium has washed out: a dull brown sponge of nearly pure '
                    '_gold_. There is a _crystal pocket_ of it near.',
}


def name_of(mineral):
    return NAMES.get(mineral, mineral.replace('_', ' ').title())


def lang():
    text = {
        'subtitles.esoterra_core.pocket.hollow_ring': 'Rock rings hollow',
        'subtitles.esoterra_core.pocket.found': 'Crystals ring',
        'subtitles.esoterra_core.showpiece.note': 'Crystal rings',
        'advancements.esoterra_core.pockets.root.title': 'Float',
        'advancements.esoterra_core.pockets.root.description':
            "Pick up a loose crystal. Prospectors call them float, and whatever this one came from is uphill",
        'advancements.esoterra_core.pockets.all.title': 'The Full Octave',
        'advancements.esoterra_core.pockets.all.description':
            'Find a pocket of each of the eight minerals, and with their showpieces, a note for each',
        'esoterra_core.jei.info.crystal_pockets': (
            'Crystals like these fill sealed pockets under the ground. The weather breaks a few off where the vein comes to '
            'the surface, and they roll downhill: follow loose ones uphill to a stained outcrop, then dig after the thread of '
            'rock that leads down from it. In caves, stains and loose crystals mean a pocket is within twenty blocks. Rock '
            'near one rings when you break it, higher the closer you are. The finest crystal in each is its showpiece, which '
            'rings a note when struck.'),
    }
    for mineral in CLUSTERS:
        drop = f'_{name_of(mineral).lower()}_' if mineral in KIND else '_quartz_'
        text[f'block.esoterra_core.{mineral}_cluster'] = f'{name_of(mineral)} Cluster'
        text[f'block.esoterra_core.{mineral}_cluster.tooltip.summary'] = (
            f'Grows on the walls of _crystal pockets_, and breaks into {drop}. Whole with _Silk Touch_, and one used on another '
            'makes it _bigger_, twice over.')
    for mineral, note in zip(MINERALS, NOTES):
        text[f'block.esoterra_core.loose_{mineral}'] = name_of(mineral)
        key = f'block.esoterra_core.{mineral}_showpiece'
        text[key] = SHOWPIECES[mineral]
        text[f'{key}.tooltip.summary'] = (
            f'The finest {name_of(mineral).lower()} in its _crystal pocket_, one to each. It comes away _whole_, whatever breaks '
            'it.')
        text[f'{key}.tooltip.condition1'] = 'When struck, used or powered by redstone'
        text[f'{key}.tooltip.behaviour1'] = (
            f'Rings {"an" if note == "A" or note == "E" or note == "F" else "a"} _{note}_. The _heavier_ the mineral, the lower '
            'its note: the eight make a scale.')
        title, says = FOUND[mineral]
        text[f'advancements.esoterra_core.pockets.{mineral}.title'] = title
        text[f'advancements.esoterra_core.pockets.{mineral}.description'] = says
    for ochre, says in SAYS.items():
        text[f'block.esoterra_core.{ochre}'] = ochre.replace('_', ' ').title()
        text[f'block.esoterra_core.{ochre}.tooltip.summary'] = says
    assert set(SAYS) == set(OCHRES), 'an ochre without its words'
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
