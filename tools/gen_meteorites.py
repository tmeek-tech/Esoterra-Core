"""
The moon's meteorites (0.160.0; Taran, 2026-12-28: "add iridium and osmium to meteorites in craters on the moon"): the
iron ones, whose metal carries both. Where they lie and what shape they are is moon/Meteorite's; their osmium and iridium
come nowhere else.

  iron meteorite   the lump in the floor of the crater it dug, about a third of the middling craters and half of the big
                   ones, cut to half blocks: IronMeteoriteBlock has any of its eight corners. It breaks into its pieces,
                   one for each upright quarter with metal in it, so a whole block gives the four that make one
  meteoritic iron  a piece of it, lying loose in and round the crater, one to three to a block: iron with a sixteenth or
                   so of nickel. Melted, an ingot's worth of plain iron
  impact glass     the dust the blow melted, frozen dark round the lump: what shows from the crater's rim

  nickel     carbon monoxide in a vat carries it off as nickel carbonyl, as it does crude nickel's (gen_hard_metals, the
             Mond process), and the iron is left. It has been proposed for mining asteroids
  residue    what neither of them takes: the osmium and iridium, with a little of the rest of their kind
  osmium     the residue roasted Hot in a Furnace gives off its osmium as the tetroxide, as osmium does wherever it is
             heated in air. What the Furnace's tank has no room for comes out of the chimney, and blinds
             (KilnBlockEntity.giveOff, OsmiumTetroxideCloud)
  iridium    stays in the ash as its oxide. Hydrogen in a Steel Furnace turns each to its metal (gen_platinum)

Until 0.160.0 both came out of crude platinum's black residue too, which now gives ruthenium alone.

This file writes their models, recipes, tags, loot and text; the blocks' textures are art_meteorites.py's, the piece's
item gen_ore_items.py's and the residue gen_chem_items.py's. gen_assets.py calls run() after gen_hard_metals, passing
itself.
"""
import gen_chem_items
import gen_decor as D
import gen_ore_items

G = None  # gen_assets, set by run()

LOOKS = 4
# how common each look is: mostly the plain ones, so that a wall of them stays quiet
WEIGHTS = {'iron_meteorite': (4, 1, 1, 4), 'impact_glass': (1, 1, 1, 5)}
# a block's eight corners, in the order of their bits in Meteorite.corners: 1 for the east half, 2 the south, 4 the upper
CORNERS = [f'{v}_{ns}_{we}' for v in ('lower', 'upper') for ns in ('north', 'south') for we in ('west', 'east')]
SIDES = ('north', 'south', 'west', 'east')
OUTER = {'west': (0, 0), 'east': (0, 16), 'down': (1, 0), 'up': (1, 16), 'north': (2, 0), 'south': (2, 16)}
TURNS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}

# where a loose piece's faces take their pixels from in its texture: a big and a small box's top and side (x, y)
PATCHES = {'big': ((0, 0), (8, 0)), 'small': ((0, 8), (8, 8))}
# the pieces, one to three a block: each a list of boxes, (from, to, patch, axis and angle, or None)
PIECES = {
    1: [([3, 0, 5], [11, 3, 11], 'big', ('z', 22.5)), ([5, 0, 6], [9, 6, 9], 'small', ('x', 22.5))],
    2: [([1, 0, 2], [8, 3, 8], 'big', ('x', -22.5)), ([4, 0, 3], [7, 5, 7], 'small', ('z', -22.5)),
        ([9, 0, 9], [14, 2, 13], 'small', ('z', 22.5))],
    3: [([1, 0, 1], [7, 3, 6], 'big', ('x', 22.5)), ([8, 0, 5], [15, 3, 10], 'big', ('z', 22.5)),
        ([10, 0, 6], [13, 5, 9], 'small', ('x', -22.5)), ([3, 0, 10], [8, 2, 14], 'small', ('z', -22.5))],
}


# pieces to a block of it, and a piece's metal melted: an ingot's worth
PIECES_PER_BLOCK, PIECE = 4, 90
# a batch's carbon monoxide and the carbonyl it makes: a quarter of a crude nickel's (gen_hard_metals), so four batches
# are a nickel pellet, a sixteenth of the metal, which is about what these irons hold
CARBONYL_CO, CARBONYL = 100, 25
# the iron left of a batch: three of its four ingots' worth and a bit, in nuggets
NUGGETS = 33
# the tetroxide a roasted residue gives off: an osmium powder's worth (gen_platinum.TETROXIDE)
TETROXIDE = 25


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    lang()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    # the blocks are drawn by hand (art_meteorites)
    G.save_png(gen_ore_items.texture('meteoritic_iron'), G.asset('textures', 'item', 'meteoritic_iron.png'))
    G.save_png(gen_chem_items.texture('meteorite_residue'), G.asset('textures', 'item', 'meteorite_residue.png'))


# ------------------------------------------------------------------------------------------------ models


def corner(i):
    """The box of a block's corner: a half block across."""
    lo = [8 * (i & 1), 8 * (i >> 2 & 1), 8 * (i >> 1 & 1)]
    return lo, [c + 8 for c in lo]


def corner_model(i, look):
    lo, hi = corner(i)
    faces = {}
    for side, (axis, edge) in OUTER.items():
        at = lo[axis] if edge == 0 else hi[axis]
        faces[side] = {'texture': '#all', **({'cullface': side} if at == edge else {})}
    tex = f'esoterra_core:block/iron_meteorite_{look}'
    return {'parent': 'minecraft:block/block', 'textures': {'all': tex, 'particle': tex},
            'elements': [{'from': lo, 'to': hi, 'faces': faces}]}


def looks(name, kind=None):
    """A block's looks, the plain ones commoner; name is the models', kind the block's where they differ."""
    return [{'model': f'esoterra_core:block/{name}_{n}', 'weight': w} for n, w in enumerate(WEIGHTS[kind or name])]


def piece_element(frm, to, patch, turn):
    (tx, ty), (sx, sy) = PATCHES[patch]
    w, h, d = (to[i] - frm[i] for i in range(3))
    faces = {'up': {'uv': [tx, ty, tx + w, ty + d], 'texture': '#metal'},
             'down': {'uv': [tx, ty, tx + w, ty + d], 'texture': '#metal'}}
    for side in SIDES:
        across = w if side in ('north', 'south') else d
        faces[side] = {'uv': [sx, sy, sx + across, sy + h], 'texture': '#metal'}
    el = {'from': frm, 'to': to, 'faces': faces}
    if turn:
        el['rotation'] = {'origin': [(frm[0] + to[0]) / 2, 0, (frm[2] + to[2]) / 2], 'axis': turn[0], 'angle': turn[1]}
    return el


def models():
    # a whole block of it is a cube; one cut to some of its corners is those corners, each a box
    parts = [{'when': {c: 'true' for c in CORNERS}, 'apply': looks('iron_meteorite')}]
    for n in range(LOOKS):
        D.model(f'iron_meteorite_{n}', {'parent': 'minecraft:block/cube_all',
                                        'textures': {'all': f'esoterra_core:block/iron_meteorite_{n}'}})
        D.model(f'impact_glass_{n}', {'parent': 'minecraft:block/cube_all',
                                      'textures': {'all': f'esoterra_core:block/impact_glass_{n}'}})
    for i, name in enumerate(CORNERS):
        for n in range(LOOKS):
            D.model(f'iron_meteorite_{name}_{n}', corner_model(i, n))
        parts.append({'when': {'OR': [{name: 'true', other: 'false'} for other in CORNERS if other != name]},
                      'apply': looks(f'iron_meteorite_{name}', 'iron_meteorite')})
    D.states('iron_meteorite', {'multipart': parts})
    D.item_model('iron_meteorite', {'parent': 'esoterra_core:block/iron_meteorite_1'})  # the look with the tear
    # each look of the glass turned four ways, as vanilla's stone and sand are, so that a pool of it shows no repeat
    D.states('impact_glass', {'variants': {'': [{**look, **({'y': turn} if turn else {})}
                                                for look in looks('impact_glass') for turn in TURNS.values()]}})
    D.item_model('impact_glass', {'parent': 'esoterra_core:block/impact_glass_0'})
    # the loose pieces, turned as they fell
    for count, boxes in PIECES.items():
        D.model(f'meteoritic_iron_{count}', {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'metal': 'esoterra_core:block/meteoritic_iron',
                         'particle': 'esoterra_core:block/meteoritic_iron'},
            'elements': [piece_element(*box) for box in boxes]})
    D.states('meteoritic_iron', {'variants': {
        f'facing={facing},pieces={count},waterlogged={wet}': dict(
            {'model': f'esoterra_core:block/meteoritic_iron_{count}'}, **({'y': turn} if turn else {}))
        for facing, turn in TURNS.items() for count in PIECES for wet in ('false', 'true')}})
    for name in ('meteoritic_iron', 'meteorite_residue'):
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


# ------------------------------------------------------------------------------------------------ data

def loot():
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'impact_glass.json'), G.loot_self('impact_glass'))
    # a piece for each upright quarter of the block with metal in it, high or low: four from a whole one
    block, piece = 'esoterra_core:iron_meteorite', 'esoterra_core:meteoritic_iron'
    has = lambda corner: {'condition': 'minecraft:block_state_property', 'block': block, 'properties': {corner: 'true'}}
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'iron_meteorite.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0,
                   'entries': [{'type': 'minecraft:item', 'name': piece,
                                'functions': [{'function': 'minecraft:explosion_decay'}]}],
                   'conditions': [{'condition': 'minecraft:any_of', 'terms': [has(low), has(high)]}]}
                  for low, high in zip(CORNERS[:4], CORNERS[4:])],
        'random_sequence': 'esoterra_core:blocks/iron_meteorite'})
    # the loose ones: as many as lay there, as the manganese nodules give
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'meteoritic_iron.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:item', 'name': piece,
            'functions': [{'function': 'minecraft:set_count', 'count': n, 'add': False, 'conditions': [{
                'condition': 'minecraft:block_state_property', 'block': piece, 'properties': {'pieces': str(n)}}]}
                for n in PIECES if n > 1] + [{'function': 'minecraft:explosion_decay'}]}]}],
        'random_sequence': 'esoterra_core:blocks/meteoritic_iron'})


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:iron_meteorite', 'esoterra_core:impact_glass'])
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', ['esoterra_core:iron_meteorite'])


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    piece = item('esoterra_core:meteoritic_iron')
    G.recipe('iron_meteorite', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['II', 'II'], 'key': {'I': piece},
        'result': item('esoterra_core:iron_meteorite')})
    # melted whole, its nickel and the rest go into the iron
    G.melting('meteoritic_iron', piece, 'iron', PIECE)
    G.melting('iron_meteorite', item('esoterra_core:iron_meteorite'), 'iron', PIECE * PIECES_PER_BLOCK)
    # the Mond process on native metal: the nickel in it goes up as nickel carbonyl at a gentle warmth, the iron falls
    # to grains, and the platinum metals are left as a residue
    G.recipe('vat_mixing/meteorite_carbonyl', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 200,
        'ingredients': [piece] * PIECES_PER_BLOCK + [fluid('carbon_monoxide', CARBONYL_CO)],
        'results': [item('esoterra_core:meteorite_residue'), item('minecraft:iron_nugget', NUGGETS),
                    fluid('nickel_carbonyl', CARBONYL)]})
    # roasted in air: Os + 2 O2 -> OsO4, which boils at 130 C; the iridium stays as its oxide, IrO2
    G.firing('iridium_oxide', item('esoterra_core:meteorite_residue'), 'esoterra_core:iridium_oxide', 'hot', 200,
             byproduct=('esoterra_core:osmium_tetroxide', TETROXIDE))


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'block.esoterra_core.iron_meteorite': 'Iron Meteorite',
        'block.esoterra_core.iron_meteorite.tooltip.summary': (
            'Iron from space, lying in the _crater_ it dug on the _moon_. The air melts smooth any that fall to Earth: '
            'up there they stay torn. Breaks into _Meteoritic Iron_.'),
        'block.esoterra_core.meteoritic_iron': 'Meteoritic Iron',
        'block.esoterra_core.meteoritic_iron.tooltip.summary': (
            'A torn piece of an _iron meteorite_, from a crater on the _moon_: iron and _nickel_, with a trace of '
            '_osmium_ and _iridium_. Stir _4_ with _carbon monoxide_ in a _vat_ to part them, or _melt_ it for its iron.'),
        'block.esoterra_core.impact_glass': 'Impact Glass',
        'block.esoterra_core.impact_glass.tooltip.summary': (
            'Moon dust _melted_ by a _meteorite_ as it struck, and frozen dark. A patch of it on a crater\'s floor means '
            'there\'s _metal_ in the middle.'),
        'item.esoterra_core.meteorite_residue': 'Meteorite Residue',
        'item.esoterra_core.meteorite_residue.tooltip.summary': (
            'All that _carbon monoxide_ leaves of a meteorite but its iron: its _osmium_ and _iridium_. _Fire_ it _Hot_ '
            'with a _pipe_ on the Furnace: the osmium comes off as its _tetroxide_, which _blinds_ if it gets out, and '
            '_iridium oxide_ stays.'),
        'esoterra_core.jei.info.meteorite': (
            'Iron meteorites lie in craters on the moon: in about a third of the middling ones, and half of the big ones, '
            'at the foot of the peak. From the rim, look for a patch of dark glass. Loose pieces lie round it.'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
