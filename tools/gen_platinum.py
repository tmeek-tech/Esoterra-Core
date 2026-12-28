"""
The platinum metals (0.126.0), the fifth stage of the goal of collecting every element (design/periodic-table.md, stage
5), on the picks of cards 46 to 51 (project memory, element-goal-stage-5): ruthenium, rhodium and palladium, and pure
platinum, all out of the crude platinum washed out of red sand, parted by aqua regia; the last steps of osmium and
iridium; and the two things they are for in card 6's table, the thermocouple (platinum and rhodium) and the palladium
membrane.

  aqua regia  nitric and hydrochloric acid stirred one to three: royal water, as it dissolves gold and platinum, which
              neither acid can alone. Crude platinum stirred into it, heated, gives platinum liquor; one nugget in four
              leaves a black residue it can't touch (card 46)
  platinum    ammonium chloride brings it down out of the liquor as a yellow salt, which fired Hot leaves platinum
              sponge, giving off chlorine; nine sponges hot-pressed weld into an ingot
  palladium   ammonia in a vat brings down the palladium the liquor still holds as a pale salt; fired Hot, it leaves
              palladium sponge, giving its ammonia back
  rhodium     what the ammonia leaves is rose-red rhodium liquor; boiled down, its dark red chloride, which hydrogen run
              over it in a Steel Furnace at Hot turns to rhodium sponge (SteelFurnaceBlockEntity takes hydrogen first only
              while a salt or oxide it reduces lies in the chamber)
  ruthenium   the black residue fused with soda ash and saltpetre, and the frit stirred with water and chlorine in a
              vat, gives off ruthenium tetroxide, which the vat keeps. With hydrogen in a Steel Furnace at Hot, it leaves
              its metal as a powder
  osmium      come out of the moon's meteorites since 0.160.0 (gen_meteorites; until then, out of the residue too): the
  iridium     one as its tetroxide, which reeks, and blinds (card 47; OsmiumTetroxideCloud), the other as its oxide.
              Hydrogen in a Steel Furnace at Hot turns the one to a powder and the other to sponge

Four crude nuggets give four platinum sponges, a palladium and a rhodium sponge, and, from the one black residue among
them, a ruthenium powder (card 46). Platinum and palladium come as sponges, ingots and blocks; rhodium and iridium as
sponges, osmium and ruthenium as powders (card 48).

  thermocouple       platinum wire and platinum-rhodium wire (an ingot of platinum and a rhodium sponge, a tenth of
                     rhodium, as the real one is) joined in an alumina sheath, bolted to a block as a lever is: one
                     redstone strength for every 100 C of what it touches, 15 at 1500 C (card 50; ThermocoupleBlock)
  palladium membrane a palladium foil in a steel case, over heat: Hot, it lets the hydrogen in fuel gas through and keeps
                     the methane, pushing the one up into a tank on its top and the other out of its ends (card 51);
                     hydrogen in it below Hot cracks it (card 49; PalladiumMembraneBlockEntity), and a foil mends it

This file writes their models, recipes, tags, loot, Ponder structures and text; the metal blocks', the wires', the foil's,
the thermocouple's and the membrane's textures are art_platinum.py's, the salts', sponges' and powders' gen_chem_items.py's,
and the liquors gen_fluids'. gen_assets.py calls run() after gen_refinery_uses, passing itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

METALS = ['platinum', 'palladium']
# nine shades each, darkest first, for Create's drawing of ingots: platinum a bright, faintly warm white, whiter than
# the crude nugget it came out of; palladium a little cooler and greyer; platinum with a tenth of rhodium the same white
# but a touch harder and bluer in its shade
SHADES = {
    'platinum': [(0x50, 0x50, 0x52), (0x6C, 0x6C, 0x6E), (0x8A, 0x8A, 0x8C), (0xA8, 0xA8, 0xA9), (0xC2, 0xC2, 0xC3),
                 (0xD6, 0xD6, 0xD6), (0xE5, 0xE5, 0xE4), (0xF1, 0xF1, 0xEF), (0xFB, 0xFB, 0xFA)],
    'palladium': [(0x4E, 0x52, 0x58), (0x68, 0x6C, 0x72), (0x84, 0x88, 0x8E), (0xA0, 0xA4, 0xAA), (0xBA, 0xBE, 0xC3),
                  (0xCE, 0xD1, 0xD5), (0xDE, 0xE0, 0xE3), (0xEB, 0xED, 0xEF), (0xF7, 0xF8, 0xF9)],
    'platinum_rhodium': [(0x4E, 0x50, 0x56), (0x6A, 0x6C, 0x72), (0x88, 0x8A, 0x90), (0xA5, 0xA7, 0xAC),
                         (0xBF, 0xC1, 0xC5), (0xD3, 0xD5, 0xD8), (0xE2, 0xE4, 0xE6), (0xEE, 0xEF, 0xF1),
                         (0xF9, 0xFA, 0xFB)],
}
INGOTS = ['platinum_ingot', 'palladium_ingot', 'platinum_rhodium_ingot']
# the residue, salts, sponges and powders, drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['black_residue', 'fused_residue', 'iridium_oxide', 'platinum_salt', 'palladium_salt', 'rhodium_salt',
         'platinum_sponge', 'palladium_sponge', 'rhodium_sponge', 'iridium_sponge', 'osmium_powder', 'ruthenium_powder']
# drawn by hand (art_platinum): the thermocouple's two wires and the membrane's foil
HAND = ['platinum_wire', 'platinum_rhodium_wire', 'palladium_foil']

# a crude nugget's worth of aqua regia, and what one nugget in four leaves undissolved (card 46)
LIQUOR, RESIDUE_CHANCE = 250, 0.25
# the vat's batch of palladium liquor: four nuggets' worth, so a palladium salt for every four nuggets, and the rhodium
# liquor left a rhodium salt's worth
PALLADIUM_BATCH = 1000
# a powder's worth of a tetroxide: what the vat gives off a fused residue, and a Furnace off a meteorite's
TETROXIDE = 25
# hydrogen run over a salt or oxide in a Steel Furnace for each sponge
HYDROGEN = 100
# sponges hot-pressed into an ingot: one sponge is a crude nugget's platinum, as a nugget is a ninth of an ingot
SPONGES_PER_INGOT = 9
# wire a coil winder draws from an ingot: platinum is drawn very thin for a thermocouple, so an ingot goes a long way
WIRES_PER_INGOT = 8

# ---- the thermocouple (ThermocoupleBlock): its boxes lying on a floor, as SacrificialAnodeBlock's are: the alumina
# sheath standing out of the block it reads, the cast head its wires are joined in, and the brass gland their lead
# leaves by (north)
STUB = ([7, -2, 7], [9, 3, 9])
HEAD = ([5, 3, 5], [11, 7, 11])
LID = ([6, 7, 6], [10, 8, 10])
GLAND = ([7, 4, 3.5], [9, 6, 5])
# how much lower it sits on a face that isn't whole, a pipe's or a shaft's (ThermocoupleBlock.SINK)
SINK = 4
# how a model lying on a floor is turned for each face and facing, as vanilla's buttons are (x, y), as gen_earths' anodes
TURNS = {('floor', 'north'): (0, 0), ('floor', 'east'): (0, 90), ('floor', 'south'): (0, 180),
         ('floor', 'west'): (0, 270), ('wall', 'north'): (90, 0), ('wall', 'east'): (90, 90),
         ('wall', 'south'): (90, 180), ('wall', 'west'): (90, 270), ('ceiling', 'north'): (180, 180),
         ('ceiling', 'east'): (180, 270), ('ceiling', 'south'): (180, 0), ('ceiling', 'west'): (180, 90)}

# ---- the palladium membrane (PalladiumMembraneBlock), running along x: a steel shell on two saddles, a flanged end
# each way, where fuel gas goes in and methane comes out, and a port on top for the hydrogen
SADDLES = [([3, 0, 4], [5, 3, 12]), ([11, 0, 4], [13, 3, 12])]
SHELL = ([1, 3, 4], [15, 11, 12])
# the shell rounded off by a second box, wider and lower, as the transistor's can is (gen_refinery_uses)
ROUNDING = ([1, 4, 3], [15, 10, 13])
FLANGES = [([0, 2, 2], [1, 12, 14]), ([15, 2, 2], [16, 12, 14])]
PORT = ([6, 11, 6], [10, 15, 10])
PORT_FLANGE = ([5, 15, 5], [11, 16, 11])

SIDES = ('north', 'south', 'east', 'west')


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for name in DRAWN:
        item_png(gen_chem_items.texture(name), name)
    for ingot in INGOTS:
        item_png(G.create_item_texture('ingot', SHADES[ingot[:-len('_ingot')]]), ingot)
    # the blocks, the wires, the foil, the thermocouple and the membrane are drawn by hand (art_platinum)


def items():
    """Every plain item this file adds."""
    return DRAWN + HAND + INGOTS


# ------------------------------------------------------------------------------------------------ models

def face(tex, uv, cull=None):
    f = {'texture': tex, 'uv': uv}
    if cull:
        f['cullface'] = cull
    return f


def placed(frm, to, tex, faces):
    """A box with the faces named, each given the UVs it would take where the box stands in its block."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    uv = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
          'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0],
          'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    return {'from': list(frm), 'to': list(to), 'faces': {f: face(tex, uv[f]) for f in faces}}


def thermocouple_elements(sink=0):
    """
    The thermocouple lying on a floor, {@code sink} px lower: its sheath's sides (its foot reaches 2 px down into what it
    reads, hidden in a full block and meeting the top of a pipe under one sunk), the head's sides and underside, the
    lid, and the gland's end and sides. Its texture is a sheet (art_platinum's THERMOCOUPLE): the head's side at 0-6 x
    0-4, the lid at 6-12 x 0-6, the gland's end at 12-14 x 0-2 and its sides below, the sheath at 0-2 x 10-14.
    """
    low = lambda box: ([box[0][0], box[0][1] - sink, box[0][2]], [box[1][0], box[1][1] - sink, box[1][2]])
    t = '#0'
    stub_from, stub_to = low(STUB)
    head_from, head_to = low(HEAD)
    lid_from, lid_to = low(LID)
    gland_from, gland_to = low(GLAND)
    return [
        {'from': stub_from, 'to': stub_to, 'faces': {d: face(t, [0, 10, 2, 15]) for d in SIDES}},
        {'from': head_from, 'to': head_to,
         'faces': {**{d: face(t, [0, 0, 6, 4]) for d in SIDES}, 'up': face(t, [6, 0, 12, 6]),
                   'down': face(t, [6, 0, 12, 6])}},
        {'from': lid_from, 'to': lid_to,
         'faces': {**{d: face(t, [7, 5, 11, 6]) for d in SIDES}, 'up': face(t, [7, 1, 11, 5])}},
        {'from': gland_from, 'to': gland_to,
         'faces': {'north': face(t, [12, 0, 14, 2]), 'east': face(t, [12, 2, 13.5, 4]),
                   'west': face(t, [12, 2, 13.5, 4]), 'up': face(t, [12, 2, 14, 3.5]),
                   'down': face(t, [12, 2, 14, 3.5])}},
    ]


# a thermocouple drawn larger in the hand and the inventory, standing as it would on a floor
THERMOCOUPLE_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 1, 0], 'scale': [1.1, 1.1, 1.1]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 4, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 4, 0], 'scale': [0.6, 0.6, 0.6]},
}


def membrane_elements():
    """
    The membrane running along x (PalladiumMembraneBlock.AXIS): the saddles, the shell and its rounding, the flanges at
    its ends, their outer faces culled against a block beside them, and the port on top. Each face is drawn once, and
    only where it can be seen (tools/check_zfight.py).
    """
    body, end = '#body', '#end'
    out = []
    for frm, to in SADDLES:
        out.append(placed(frm, to, body, SIDES))
    out.append(placed(*SHELL, body, ('north', 'south', 'up', 'down')))
    out.append(placed(*ROUNDING, body, ('north', 'south', 'up', 'down')))
    for (frm, to), side in zip(FLANGES, ('west', 'east')):
        box = placed(frm, to, end, ('north', 'south', 'up', 'down', side))
        # its face, the flange drawn at 2-14 x 2-12 of its texture, culled against a block beside it
        box['faces'][side] = face(end, [2, 2, 14, 12], cull=side)
        # its thin rims take the flange's lit edge
        for rim in ('north', 'south', 'up', 'down'):
            box['faces'][rim]['uv'] = [2, 2, 3, 12] if rim in ('north', 'south') else [2, 2, 3, 11]
        out.append(box)
    out.append(placed(*PORT, body, SIDES))
    # the port's flange: its ring and bore on top, where a pipe meets it, its rims the flange's lit edge
    flange = placed(*PORT_FLANGE, end, SIDES + ('up', 'down'))
    flange['faces']['up'] = face(end, [5, 4, 11, 10], cull='up')
    flange['faces']['down'] = face(end, [5, 4, 11, 10])
    for rim in SIDES:
        flange['faces'][rim]['uv'] = [5, 2, 11, 3]
    out.append(flange)
    return out


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for metal in METALS:
        name = f'{metal}_block'
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    # the thermocouple, as an anode is turned and sunk (ThermocoupleBlock.SUNK)
    for sunk, suffix in ((0, ''), (SINK, '_sunk')):
        D.model(f'thermocouple{suffix}', {
            'parent': 'minecraft:block/block', 'display': THERMOCOUPLE_DISPLAY,
            'textures': {'0': 'esoterra_core:block/thermocouple', 'particle': 'esoterra_core:block/platinum_block'},
            'elements': thermocouple_elements(sunk)})
    variants = {}
    for (face_, facing), (x, y) in TURNS.items():
        for sunk in ('false', 'true'):
            v = {'model': 'esoterra_core:block/thermocouple' + ('_sunk' if sunk == 'true' else '')}
            if x:
                v['x'] = x
            if y:
                v['y'] = y
            variants[f'face={face_},facing={facing},sunk={sunk}'] = v
    D.states('thermocouple', {'variants': variants})
    D.item_model('thermocouple', {'parent': 'esoterra_core:block/thermocouple'})
    # the membrane along x, turned for z; cracked, its shell split where the foil is (art_platinum)
    for suffix in ('', '_cracked'):
        D.model('palladium_membrane' + suffix, {
            'parent': 'minecraft:block/block',
            'textures': {'body': 'esoterra_core:block/palladium_membrane_body' + suffix,
                         'end': 'esoterra_core:block/palladium_membrane_end',
                         'particle': 'esoterra_core:block/palladium_membrane_body'},
            'elements': membrane_elements()})
    D.states('palladium_membrane', {'variants': {
        f'axis={axis},cracked={cracked}': dict(
            {'model': 'esoterra_core:block/palladium_membrane' + ('_cracked' if cracked == 'true' else '')},
            **({'y': 90} if axis == 'z' else {}))
        for axis in ('x', 'z') for cracked in ('false', 'true')}})
    D.item_model('palladium_membrane', {'parent': 'esoterra_core:block/palladium_membrane'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    for name in [f'{metal}_block' for metal in METALS] + ['thermocouple']:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))
    # a cracked membrane comes away cracked, and goes back down still wanting a foil
    name = 'esoterra_core:palladium_membrane'
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'palladium_membrane.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0,
                   'entries': [{'type': 'minecraft:item', 'name': name, 'functions': [
                       {'function': 'minecraft:copy_state', 'block': name, 'properties': ['cracked']}]}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        'random_sequence': 'esoterra_core:blocks/palladium_membrane'})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    for metal in METALS:
        D.add_tag('forge', 'items', f'ingots/{metal}', m([f'{metal}_ingot']))
        for kind in ('items', 'blocks'):
            D.add_tag('forge', kind, f'storage_blocks/{metal}', m([f'{metal}_block']))
            D.add_tag('forge', kind, 'storage_blocks', m([f'{metal}_block']))
    D.add_tag('forge', 'items', 'ingots', m(INGOTS[:2]))
    D.add_tag('forge', 'items', 'wires/platinum', m(['platinum_wire']))
    D.add_tag('forge', 'items', 'wires', m(['platinum_wire', 'platinum_rhodium_wire']))
    blocks = m([f'{metal}_block' for metal in METALS])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks + m(['thermocouple', 'palladium_membrane']))
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', blocks)


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    steel_furnace = lambda name, obj: G.recipe(f'steel_furnace/{name}', dict(
        {'type': 'esoterra_core:steel_furnace', 'heat': 'hot'}, **obj))
    for metal in METALS:
        G.recipe(f'{metal}_block', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
            'key': {'I': {'tag': f'forge:ingots/{metal}'}}, 'result': item(f'esoterra_core:{metal}_block')})
        G.recipe(f'{metal}_ingot_from_block', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_block')], 'result': item(f'esoterra_core:{metal}_ingot', 9)})
        # sponge hot-pressed until it welds, as platinum was first worked: no fire then could melt it
        G.recipe(f'compacting/{metal}_ingot', {
            'type': 'create:compacting', 'heatRequirement': 'heated',
            'ingredients': [item(f'esoterra_core:{metal}_sponge')] * SPONGES_PER_INGOT,
            'results': [item(f'esoterra_core:{metal}_ingot')]})

    # ---- aqua regia: one part nitric acid to three of hydrochloric; the nitric acid oxidises the metal and the chloride
    # takes it into the liquor, which neither does alone
    mixing('aqua_regia', [fluid('nitric_acid', 250), fluid('hydrochloric_acid', 750)], [fluid('aqua_regia', 1000)])
    # crude platinum dissolved in it, heated; its ruthenium, which no acid touches, is left behind (where Esoterra:
    # Depths' caves have a reef of platinum ore, this is what that does, and crude platinum is platinum alone:
    # gen_element_caves)
    mixing('platinum_liquor', [item('esoterra_core:platinum_nugget'), fluid('aqua_regia', LIQUOR)],
           [fluid('platinum_liquor', LIQUOR), {'item': 'esoterra_core:black_residue', 'chance': RESIDUE_CHANCE}],
           heat='heated')

    # ---- platinum: sal ammoniac brings down ammonium chloroplatinate, yellow ((NH4)2PtCl6); fired, it leaves sponge
    mixing('platinum_salt', [item('esoterra_core:ammonium_chloride'), fluid('platinum_liquor', LIQUOR)],
           [item('esoterra_core:platinum_salt'), fluid('palladium_liquor', LIQUOR)])
    G.firing('platinum_sponge', item('esoterra_core:platinum_salt'), 'esoterra_core:platinum_sponge', 'hot', 200,
             byproduct=('esoterra_core:chlorine', 50))

    # ---- palladium: ammonia, kept in a vat, brings it down as a pale salt (Pd(NH3)2Cl2); fired, it leaves sponge
    G.recipe('vat_mixing/palladium_salt', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [fluid('palladium_liquor', PALLADIUM_BATCH), fluid('ammonia', 100)],
        'results': [item('esoterra_core:palladium_salt'), fluid('rhodium_liquor', PALLADIUM_BATCH)]})
    G.firing('palladium_sponge', item('esoterra_core:palladium_salt'), 'esoterra_core:palladium_sponge', 'hot', 200,
             byproduct=('esoterra_core:ammonia', 25))
    # pressed flat while soft, a sponge is a foil
    G.recipe('pressing/palladium_foil', {
        'type': 'create:pressing', 'ingredients': [item('esoterra_core:palladium_sponge')],
        'results': [item('esoterra_core:palladium_foil')]})

    # ---- rhodium: the liquor boiled down to its chloride (RhCl3), and hydrogen run over that in a Steel Furnace
    # (2 RhCl3 + 3 H2 -> 2 Rh + 6 HCl), a salt for every batch
    G.recipe('boiling/rhodium_salt', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [fluid('rhodium_liquor', PALLADIUM_BATCH)], 'results': [item('esoterra_core:rhodium_salt')]})
    steel_furnace('rhodium_sponge', {
        'processingTime': 100, 'catalyst_lasts': HYDROGEN,
        'ingredients': [item('esoterra_core:rhodium_salt'), fluid('hydrogen', HYDROGEN)],
        'results': [item('esoterra_core:rhodium_sponge'), fluid('hydrogen_chloride', 200)]})

    # ---- the black residue: fused with soda ash and saltpetre, its ruthenium turns to a salt that dissolves; chlorine in
    # a vat oxidises it on to the tetroxide, which boils off
    mixing('fused_residue', [item('esoterra_core:black_residue'), item('esoterra_core:soda_ash'),
                             item('esoterra_core:saltpetre')], [item('esoterra_core:fused_residue')], heat='heated')
    G.recipe('vat_mixing/ruthenium_tetroxide', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 200,
        'ingredients': [item('esoterra_core:fused_residue'), water(250), fluid('chlorine', 50)],
        'results': [fluid('ruthenium_tetroxide', TETROXIDE)]})
    # hydrogen takes its oxygen, and that of a meteorite's osmium tetroxide and iridium oxide (gen_meteorites): RuO4 +
    # 4 H2 -> Ru + 4 H2O, the same for osmium, and IrO2 + 2 H2 -> Ir + 2 H2O
    for metal in ('osmium', 'ruthenium'):
        steel_furnace(f'{metal}_powder', {
            'processingTime': 100,
            'ingredients': [fluid(f'{metal}_tetroxide', TETROXIDE), fluid('hydrogen', HYDROGEN)],
            'results': [item(f'esoterra_core:{metal}_powder'), {'fluid': 'minecraft:water', 'amount': HYDROGEN}]})
    steel_furnace('iridium_sponge', {
        'processingTime': 100, 'catalyst_lasts': HYDROGEN,
        'ingredients': [item('esoterra_core:iridium_oxide'), fluid('hydrogen', HYDROGEN)],
        'results': [item('esoterra_core:iridium_sponge'), {'fluid': 'minecraft:water', 'amount': HYDROGEN}]})

    # ---- the thermocouple: platinum against platinum with a tenth of rhodium, as the 1886 one and the standard since;
    # a rhodium sponge is about a tenth of an ingot
    G.recipe('compacting/platinum_rhodium_ingot', {
        'type': 'create:compacting', 'heatRequirement': 'heated',
        'ingredients': [{'tag': 'forge:ingots/platinum'}, item('esoterra_core:rhodium_sponge')],
        'results': [item('esoterra_core:platinum_rhodium_ingot')]})
    for wire, ingot in (('platinum_wire', {'tag': 'forge:ingots/platinum'}),
                        ('platinum_rhodium_wire', item('esoterra_core:platinum_rhodium_ingot'))):
        G.recipe(f'coiling/{wire}', {
            'type': 'esoterra_core:coiling', 'processingTime': 160, 'colour': '#d8d8d6',
            'ingredients': [ingot], 'results': [item(f'esoterra_core:{wire}', WIRES_PER_INGOT)]})
    G.recipe('crafting/thermocouple', {
        'type': 'minecraft:crafting_shapeless', 'category': 'redstone',
        'ingredients': [item('esoterra_core:platinum_wire'), item('esoterra_core:platinum_rhodium_wire'),
                        item('esoterra_core:alumina'), item('minecraft:redstone')],
        'result': item('esoterra_core:thermocouple')})

    # ---- the palladium membrane: a foil in a steel case, a steel pipe in at each end
    G.recipe('crafting/palladium_membrane', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'PFP', ' S '],
        'key': {'S': {'tag': 'forge:plates/steel'}, 'P': item('esoterra_core:steel_fluid_pipe'),
                'F': item('esoterra_core:palladium_foil')},
        'result': item('esoterra_core:palladium_membrane')})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    thermocouple/intro, looked at from the north-west (ThermocoupleScenes): a Furnace at (2,1,2), its front west, a
    thermocouple bolted to its north wall at (2,1,1), and redstone along the floor from it to a lamp at (0,1,1).

    membrane/intro (MembraneScenes), all along the plate's north edge so that nothing stands in front of the membrane
    and the tank on it stays clear of the title: a Furnace at (2,1,0), its front north, and the membrane on it at
    (2,2,0) along x; a tank of fuel gas at the near corner (0,1,0), two high, whose steel pump at (1,2,0) feeds the
    membrane's west end, turned by a cog over it from a motor on the tank; a tank against its east end, two high at
    (3,1,0), that it pushes its methane into, and one on its top at (2,3,0) for its hydrogen (card 51).
    """
    kiln = G.kiln_state('west', chimney=True)

    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = kiln
    b[(2, 1, 1)] = ('esoterra_core:thermocouple', {'face': 'wall', 'facing': 'north', 'power': '0', 'sunk': 'false'})
    b[(1, 1, 1)] = ('minecraft:redstone_wire', {'east': 'side', 'west': 'side', 'north': 'none', 'south': 'none',
                                                 'power': '0'})
    b[(0, 1, 1)] = ('minecraft:redstone_lamp', {'lit': 'false'})
    G.lamp_post(b, 4, 0)
    G.save_structure('thermocouple/intro', (5, 4, 5), b)

    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 0)] = G.kiln_state('north', chimney=False)
    b[(2, 2, 0)] = ('esoterra_core:palladium_membrane', {'axis': 'x', 'cracked': 'false'})
    tank(b, (0, 1, 0), 2, 'esoterra_core:fuel_gas', 12000)
    tank(b, (3, 1, 0), 2, 'esoterra_core:methane', 2000)
    tank(b, (2, 3, 0), 1, 'esoterra_core:hydrogen', 2000)
    # the feed pump, pushing east into the membrane's west end, turned by a cog over it from a motor on the tank
    b[(1, 2, 0)] = ('esoterra_core:steel_mechanical_pump', {'facing': 'east', 'waterlogged': 'false'})
    b[(1, 3, 0)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='x')
    b[(0, 3, 0)] = ('create:creative_motor', {'facing': 'east'})
    G.lamp_post(b, 0, 4)
    G.save_structure('membrane/intro', (5, 4, 5), b)


def tank(b, bottom, height, fluid_name, amount):
    """A windowed Create tank a block wide, {@code height} high from {@code bottom}, holding {@code amount} mB."""
    x, y0, z = bottom
    for y in range(y0, y0 + height):
        b[(x, y, z)] = ('create:fluid_tank', {'top': 'true' if y == y0 + height - 1 else 'false',
                                              'bottom': 'true' if y == y0 else 'false', 'shape': 'window'},
                        G.tank_nbt((x, y, z), bottom, 1, height, fluid_name, amount))


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        # aqua regia and the liquors
        'item.esoterra_core.aqua_regia_bucket.tooltip.summary': (
            'One part _nitric acid_ to three of _hydrochloric_: royal water, as it dissolves gold and _platinum_, which '
            'neither acid touches alone. Stir _platinum\'s ore_ into it in a heated basin.'),
        'item.esoterra_core.platinum_liquor_bucket.tooltip.summary': (
            'Platinum\'s ore dissolved in aqua regia: mostly _platinum_, with _palladium_ and a little _rhodium_. Stir '
            '_ammonium chloride_ into it to bring the platinum down.'),
        'item.esoterra_core.palladium_liquor_bucket.tooltip.summary': (
            'The liquor once its platinum is out. _Ammonia_ stirred through a bucket of it in a _vat_ brings down its '
            '_palladium_.'),
        'item.esoterra_core.rhodium_liquor_bucket.tooltip.summary': (
            'Rose-red: rhodium\'s name is the Greek for rose, after the colour of its salts. _Boil it down_ in a basin '
            'over heat for its salt.'),
        # the residue
        'item.esoterra_core.black_residue': 'Black Residue',
        'item.esoterra_core.black_residue.tooltip.summary': (
            'What _aqua regia_ can\'t touch of platinum\'s ore: its _ruthenium_, in dark grains, one time in four. _Fuse_ '
            'it with _soda ash_ and _saltpetre_ in a heated basin.'),
        'item.esoterra_core.fused_residue': 'Fused Residue',
        'item.esoterra_core.fused_residue.tooltip.summary': (
            'Stir it with _water_ and _chlorine_ in a _vat_: its ruthenium comes off as a golden _tetroxide_, which the '
            'vat keeps. _Hydrogen_ in a _Hot Steel Furnace_ turns that to the metal.'),
        'item.esoterra_core.iridium_oxide': 'Iridium Oxide',
        'item.esoterra_core.iridium_oxide.tooltip.summary': (
            'Lay it in a _Steel Furnace_ at _Hot_ and run _hydrogen_ over it: the hydrogen takes its oxygen, and '
            'leaves _iridium sponge_.'),
        # the salts
        'item.esoterra_core.platinum_salt': 'Platinum Salt',
        'item.esoterra_core.platinum_salt.tooltip.summary': (
            'Ammonium chloroplatinate, a bright yellow. _Fire_ it _Hot_, with a pipe on the Furnace for the '
            '_chlorine_, and it leaves _platinum sponge_.'),
        'item.esoterra_core.palladium_salt': 'Palladium Salt',
        'item.esoterra_core.palladium_salt.tooltip.summary': (
            '_Fire_ it _Hot_: its ammonia comes off, and it leaves _palladium sponge_.'),
        'item.esoterra_core.rhodium_salt': 'Rhodium Salt',
        'item.esoterra_core.rhodium_salt.tooltip.summary': (
            'Dark red crystals of rhodium chloride. Lay them in a _Steel Furnace_ at _Hot_ and run _hydrogen_ over '
            'them for _rhodium sponge_, a salt for every 100 mB.'),
        # the metals
        'item.esoterra_core.platinum_sponge': 'Platinum Sponge',
        'item.esoterra_core.platinum_sponge.tooltip.summary': (
            'Pure platinum, grey and full of holes, as the fire leaves it. _Nine_, hot-pressed in a heated basin, weld '
            'into an _ingot_: no fire then could melt it.'),
        'item.esoterra_core.palladium_sponge': 'Palladium Sponge',
        'item.esoterra_core.palladium_sponge.tooltip.summary': (
            '_Nine_ hot-pressed in a heated basin weld into an _ingot_. _Pressed_ on its own, it flattens into a '
            '_palladium foil_.'),
        'item.esoterra_core.rhodium_sponge': 'Rhodium Sponge',
        'item.esoterra_core.rhodium_sponge.tooltip.summary': (
            'Hard, bright, and never tarnishes. Hot-pressed into a _platinum ingot_, it makes the second wire of a '
            '_thermocouple_.'),
        'item.esoterra_core.iridium_sponge': 'Iridium Sponge',
        'item.esoterra_core.iridium_sponge.tooltip.summary': (
            'Named for the rainbow of colours its salts take. It\'s rare in the earth\'s crust and common in '
            'asteroids: a thin layer of clay rich in it, all round the world, is the dust of the one that ended the '
            'dinosaurs.'),
        'item.esoterra_core.osmium_powder': 'Osmium Powder',
        'item.esoterra_core.osmium_powder.tooltip.summary': (
            'The densest of all the elements, twice as heavy as lead. Its name is the Greek for smell, after its '
            'tetroxide\'s reek.'),
        'item.esoterra_core.ruthenium_powder': 'Ruthenium Powder',
        'item.esoterra_core.ruthenium_powder.tooltip.summary': (
            'The last of the six to be found, in 1844, in what Russia\'s platinum left undissolved: its name is the '
            'old Latin for Russia.'),
        'item.esoterra_core.platinum_ingot': 'Platinum Ingot',
        'item.esoterra_core.platinum_ingot.tooltip.summary': (
            'Never tarnishes, and melts at 1768 °C, hotter than steel. For 130 years the kilogram was a '
            'cylinder of platinum with a tenth of iridium in it, kept in a vault near Paris.'),
        'block.esoterra_core.platinum_block': 'Block of Platinum',
        'item.esoterra_core.palladium_ingot': 'Palladium Ingot',
        'item.esoterra_core.palladium_ingot.tooltip.summary': (
            'Named for the asteroid Pallas, found the year before. It was first offered for sale, unnamed, in a London '
            'shop in 1803, and chemists took it for a fake: platinum alloyed with mercury.'),
        'block.esoterra_core.palladium_block': 'Block of Palladium',
        'item.esoterra_core.platinum_rhodium_ingot': 'Platinum-Rhodium Ingot',
        'item.esoterra_core.platinum_rhodium_ingot.tooltip.summary': (
            'Platinum with a tenth of rhodium: a _coil winder_ draws it into a thermocouple\'s second wire.'),
        'item.esoterra_core.platinum_wire': 'Platinum Wire',
        'item.esoterra_core.platinum_wire.tooltip.summary': (
            f'Drawn very thin by a _coil winder_: _{WIRES_PER_INGOT}_ from an ingot. Joined to _platinum-rhodium wire_, '
            'it makes a _thermocouple_.'),
        'item.esoterra_core.platinum_rhodium_wire': 'Platinum-Rhodium Wire',
        'item.esoterra_core.platinum_rhodium_wire.tooltip.summary': (
            'Joined to _platinum wire_, it makes a _thermocouple_: two metals touching make a tiny voltage, and it '
            'grows with the heat.'),
        'item.esoterra_core.palladium_foil': 'Palladium Foil',
        'item.esoterra_core.palladium_foil.tooltip.summary': (
            'Palladium pressed thin. _Hot_, hydrogen soaks straight through it, as through nothing else. The heart of '
            'a _palladium membrane_, and what mends a cracked one.'),
        # the thermocouple
        'block.esoterra_core.thermocouple': 'Thermocouple',
        'block.esoterra_core.thermocouple.tooltip.summary': (
            'Bolt it to anything hot, as a lever goes on, for a _redstone signal_: _1_ for every _100 °C_ of what it '
            'touches, _15_ at _1500 °C_ or hotter.'),
        'block.esoterra_core.thermocouple.tooltip.condition1': 'What it reads',
        'block.esoterra_core.thermocouple.tooltip.behaviour1': (
            'A _tank_ or _pipe_ by the fluid in it, a _fire_ or _furnace_ by its heat, and Power Grid\'s _heaters_ and '
            '_parts_ by their own temperature.'),
        'esoterra_core.goggles.thermocouple.reading': 'Reads %s °C',
        'esoterra_core.goggles.thermocouple.signal': 'Redstone signal: %s',
        'esoterra_core.goggles.thermocouple.nothing': 'Nothing hot where it\'s bolted',
        # the membrane
        'block.esoterra_core.palladium_membrane': 'Palladium Membrane',
        'block.esoterra_core.palladium_membrane.tooltip.summary': (
            'A _palladium foil_ in a steel case, set over heat. _Hot_, hydrogen soaks through palladium and nothing '
            'else does: pump _fuel gas_ in at an end, and it pushes _hydrogen_ out of its top and _methane_ out of its '
            'ends, into tanks set against them.'),
        'block.esoterra_core.palladium_membrane.tooltip.condition1': 'Hydrogen in it below Hot',
        'block.esoterra_core.palladium_membrane.tooltip.behaviour1': (
            'Makes the palladium brittle: within _5 seconds_ it _cracks_, and parts nothing until a _palladium foil_ '
            'mends it. Heat it before the gas goes in, and let it run dry before the fire goes out.'),
        'esoterra_core.goggles.palladium_membrane.feed': 'Fuel gas in: %s mB',
        'esoterra_core.goggles.palladium_membrane.hydrogen': 'Hydrogen out: %s mB',
        'esoterra_core.goggles.palladium_membrane.methane': 'Methane out: %s mB',
        'esoterra_core.goggles.palladium_membrane.splitting': 'Splitting %s mB a second',
        'esoterra_core.goggles.palladium_membrane.cold': 'Needs to be Hot to split anything',
        'esoterra_core.goggles.palladium_membrane.full': 'Full: its hydrogen and methane need a tank or a pump',
        'esoterra_core.goggles.palladium_membrane.cracking': 'Hydrogen in it below Hot: cracks in %ss',
        'esoterra_core.goggles.palladium_membrane.cracked': 'Cracked: parts nothing. Mend it with palladium foil',
        'esoterra_core.palladium_membrane.mended': 'Mended with a new foil',
        'esoterra_core.palladium_membrane.not_cracked': 'Not cracked',
        'esoterra_core.palladium_membrane.cracked_item': 'Cracked: a palladium foil mends it',
        'esoterra_core.jei.palladium_membrane': 'Palladium Membrane',
        'esoterra_core.jei.palladium_membrane.ports': 'In at an end; methane out of the ends, hydrogen out of the top',
        'esoterra_core.jei.palladium_membrane.rate': '%s · %s mB/t',
        'esoterra_core.jei.palladium_membrane.rates': '%s: %s mB of fuel gas a tick',
        'esoterra_core.jei.palladium_membrane.in': 'Pumped in at an end',
        'esoterra_core.jei.palladium_membrane.top': 'Comes through the foil: out of the top',
        'esoterra_core.jei.palladium_membrane.ends': 'Left behind: out of the ends',
        'esoterra_core.jei.palladium_membrane.cracks': 'Hydrogen in it below Hot cracks it',
        # the gases
        'entity.esoterra_core.osmium_tetroxide_cloud': 'Osmium Tetroxide',
        'entity.esoterra_core.ruthenium_tetroxide_cloud': 'Ruthenium Tetroxide',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
