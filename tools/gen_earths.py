"""
The earths (0.122.0), the second stage of the goal of collecting every element (design/periodic-table.md, stage 2),
on the picks of cards 24 to 29 (project memory, element-goal-stage-2): potassium, magnesium, calcium, strontium, barium,
boron and beryllium, the metals locked in what chemists called earths and alkalis, which no fire could part from their
oxygen until Humphry Davy put a current through them in 1807 and 1808.

  magnesium   salt water boiled down in a heated basin leaves 25 mB of bittern beside each salt, running off when the
              basin has no room for it (card 26); slaked lime stirred into 100 mB of bittern brings down magnesium
              hydroxide, hydrochloric acid turns that into magnesium chloride, and the chloride melted Hot in a crucible
              is split by an Electrolyser into molten magnesium and chlorine (card 25), as Dow's seawater plant made it
              from 1941
  calcium     limestone, calcite or chalk dissolved in hydrochloric acid gives calcium chloride (and carbon dioxide),
              melted and split the same way
  barium      barite, heavy cream blades in roses out of crystal pockets (gen_pockets), fired Searing into barium sulfide
              (the fire's carbon takes its oxygen), which hydrochloric acid turns into barium chloride, giving off
              hydrogen sulfide; melted and split
  strontium   celestine, pale blue blades out of crystal pockets, the same way as barite (not by its carbonate as
              the design had it: one route for both spars)
  potassium   sylvite, red salt in the top of the rock salt beds, lies in a Steel Furnace at Searing while molten sodium
              runs over it: the sodium takes its chlorine as molten salt, and the potassium boils off as vapour, which a
              steel condenser turns into molten potassium (WarmCuts; card 24), as potassium is made today. Molten
              potassium in water goes off harder than sodium, in a lilac flame, and breaks nothing (card 28)
  boron       boron oxide stirred with a magnesium ingot over Searing heat burns into crude boron, caked with magnesia,
              which hydrochloric acid washes out as magnesium chloride, leaving brown boron
  beryllium   emerald, which is beryl, stirred with soda ash over Blazing heat fuses into a frit; water leaches
              beryllium hydroxide out of it, hydrofluoric acid makes that beryllium fluoride, and molten magnesium takes
              the fluorine, leaving beryllium pebbles and magnesium fluoride, from which sulfuric acid gets the
              hydrofluoric acid back

Magnesium, calcium, strontium and barium come as ingots, nuggets and blocks, each block under its own tarnish (card
27); potassium as a liquid, boron as a brown powder, beryllium as pebbles. Magnesium and zinc make sacrificial anodes
(card 6's uses table, card 29): bolted to iron or steel, one keeps the iron and steel joined to it from rusting, 16
blocks along the metal for magnesium and 8 for zinc, and is eaten away in its place (SacrificialAnodes).

This file writes their models, recipes, tags, loot and text; the metal blocks' and the anodes' textures are
art_earths.py's, the minerals' and compounds' gen_chem_items.py's, the molten metals gen_molten's (gen_assets' MOLTEN),
and the fluids gen_fluids'. gen_assets.py calls run() after gen_old_metals, passing itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

METALS = ['magnesium', 'calcium', 'strontium', 'barium']
# nine shades each, darkest first, for Create's drawing of ingots and nuggets: magnesium a bright, cool silver; calcium
# a paler, chalkier one; strontium yellowing; barium a darker grey with a faint gold cast
SHADES = {
    'magnesium': [(0x50, 0x54, 0x5A), (0x6A, 0x6E, 0x75), (0x86, 0x8A, 0x91), (0xA1, 0xA5, 0xAB), (0xBA, 0xBE, 0xC3),
                  (0xCF, 0xD2, 0xD6), (0xE0, 0xE2, 0xE5), (0xEC, 0xEE, 0xF0), (0xF8, 0xF9, 0xFA)],
    'calcium': [(0x56, 0x55, 0x50), (0x70, 0x6F, 0x69), (0x8B, 0x8A, 0x84), (0xA6, 0xA4, 0x9E), (0xBE, 0xBC, 0xB6),
                (0xD2, 0xD0, 0xCA), (0xE2, 0xE0, 0xDA), (0xEE, 0xEC, 0xE7), (0xF8, 0xF7, 0xF3)],
    'strontium': [(0x58, 0x55, 0x48), (0x72, 0x6E, 0x60), (0x8D, 0x89, 0x7A), (0xA8, 0xA3, 0x93), (0xC0, 0xBB, 0xAA),
                  (0xD3, 0xCE, 0xBD), (0xE2, 0xDE, 0xCD), (0xEE, 0xEA, 0xDB), (0xF8, 0xF5, 0xE8)],
    'barium': [(0x4C, 0x4A, 0x42), (0x64, 0x61, 0x58), (0x7E, 0x7B, 0x70), (0x98, 0x94, 0x88), (0xB0, 0xAC, 0x9F),
               (0xC4, 0xC0, 0xB3), (0xD5, 0xD1, 0xC4), (0xE3, 0xDF, 0xD3), (0xF0, 0xED, 0xE2)],
}
# the minerals, compounds and powders, drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['sylvite', 'barite', 'celestine', 'magnesium_hydroxide', 'magnesium_chloride', 'calcium_chloride',
         'barium_sulfide', 'barium_chloride', 'strontium_sulfide', 'strontium_chloride', 'crude_boron', 'boron',
         'beryl_frit', 'beryllium_hydroxide', 'beryllium_fluoride', 'magnesium_fluoride', 'beryllium_pebbles']
# the sacrificial anodes, by metal (AnodeMetal): its reach along joined iron and steel, and what it's cast from
ANODES = {'magnesium': (16, {'tag': 'forge:ingots/magnesium'}), 'zinc': (8, {'tag': 'forge:ingots/zinc'})}
# its looks, fresh to nearly gone (SacrificialAnodeBlock.WEAR)
WEARS = range(4)
# the boxes of an anode lying on a floor with its bar running east and west, by wear, as SacrificialAnodeBlock.BOXES:
# its two iron feet, and the bar on them, chamfered by a narrower course on top; eaten, the bar shrinks round its strap,
# whose ends show. The feet reach 2 px further down, into what it's bolted to: hidden in a full block, they meet the top
# of a pipe or shaft under an anode sunk SINK px (SacrificialAnodeBlock.SUNK; on a pipe it floated a gap above it in a
# dev client)
FEET = [([3, -2, 7], [5, 2, 9]), ([11, -2, 7], [13, 2, 9])]
# how much lower an anode sits on a face that isn't whole, a pipe's or a shaft's (SacrificialAnodeBlock.SINK)
SINK = 4
# where on the strap's texture a foot's faces are drawn: it reaches below its block, so its faces can't take the UVs
# Minecraft works out from where they are
FOOT_UV = {'north': [7, 4, 9, 12], 'south': [7, 4, 9, 12], 'east': [7, 4, 9, 12], 'west': [7, 4, 9, 12],
           'down': [7, 7, 9, 9]}
BARS = [[([2, 2, 5], [14, 5, 11]), ([3, 5, 6], [13, 6, 10])],
        [([2, 2, 5], [14, 5, 11]), ([3, 5, 6], [13, 6, 10])],
        [([3, 2, 6], [13, 4, 10]), ([4, 4, 7], [12, 5, 9])],
        [([4, 2, 6], [12, 4, 10])]]
STRAP_ENDS = [([2, 2, 7], [4, 3, 9]), ([12, 2, 7], [14, 3, 9])]
# how a model lying on a floor is turned for each face and facing, as vanilla's buttons are (x, y)
TURNS = {('floor', 'north'): (0, 0), ('floor', 'east'): (0, 90), ('floor', 'south'): (0, 180),
         ('floor', 'west'): (0, 270), ('wall', 'north'): (90, 0), ('wall', 'east'): (90, 90),
         ('wall', 'south'): (90, 180), ('wall', 'west'): (90, 270), ('ceiling', 'north'): (180, 180),
         ('ceiling', 'east'): (180, 270), ('ceiling', 'south'): (180, 0), ('ceiling', 'west'): (180, 90)}
# what joins an anode to what it covers though it never rusts itself (SacrificialAnodes.IRON_AND_STEEL)
IRON_AND_STEEL = ['minecraft:iron_block', 'minecraft:iron_bars', 'minecraft:iron_door', 'minecraft:iron_trapdoor',
                  'minecraft:chain', 'minecraft:heavy_weighted_pressure_plate', 'minecraft:anvil',
                  'minecraft:chipped_anvil', 'minecraft:damaged_anvil', 'minecraft:cauldron',
                  'minecraft:water_cauldron', 'minecraft:lava_cauldron', 'minecraft:powder_snow_cauldron',
                  'minecraft:hopper', 'create:industrial_iron_block', 'create:weathered_iron_block',
                  'esoterra_core:waxed_steel_block', 'esoterra_core:waxed_exposed_steel_block',
                  '#forge:storage_blocks/iron', '#forge:storage_blocks/steel']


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
    for metal in METALS:
        for shape in ('ingot', 'nugget'):
            item_png(G.create_item_texture(shape, SHADES[metal]), f'{metal}_{shape}')
    # the metal blocks under their tarnish and the anodes as they're eaten are drawn by hand (art_earths)


def items():
    """Every plain item this file adds."""
    return DRAWN + [f'{metal}_{shape}' for metal in METALS for shape in ('ingot', 'nugget')]


# ------------------------------------------------------------------------------------------------ models

SIDES = ('north', 'south', 'east', 'west')


def box(frm, to, tex, faces):
    return {'from': frm, 'to': to, 'faces': {f: {'texture': tex} for f in faces}}


def anode_elements(wear, sink=0):
    """
    An anode lying on a floor (SacrificialAnodeBlock.BOXES), {@code sink} px lower: its feet show their sides and
    undersides, their tops being under the bar; the bar every face, its underside between the feet as well; a nearly
    eaten one's strap ends their tops, outer ends, sides and undersides. Boxes below the block's floor take the UVs
    their faces would have on it, as Minecraft's own reach past the texture.
    """
    low = lambda frm, to: ([frm[0], frm[1] - sink, frm[2]], [to[0], to[1] - sink, to[2]])
    out = [{'from': f, 'to': t, 'faces': {face: {'texture': '#strap', 'uv': FOOT_UV[face]} for face in SIDES + ('down',)}}
           for f, t in (low(frm, to) for frm, to in FEET)]
    for frm, to in BARS[wear]:
        out.append(placed(box(*low(frm, to), '#metal', SIDES + ('up', 'down')), frm, to))
    if wear == 3:
        for frm, to in STRAP_ENDS:
            out.append(placed(box(*low(frm, to), '#strap', ('north', 'south', 'up', 'down',
                                                            'west' if frm[0] < 8 else 'east')), frm, to))
    return out


def placed(element, frm, to):
    """An element given the UVs its faces would take at {@code frm} to {@code to}, wherever it is drawn."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    uv = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
          'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0],
          'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    for face, spec in element['faces'].items():
        spec['uv'] = uv[face]
    return element


# an anode drawn larger in the hand and the inventory, lying as it would on a floor
ANODE_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 3, 0], 'scale': [1.0, 1.0, 1.0]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [90, 0, 0], 'translation': [0, 0, -4], 'scale': [0.9, 0.9, 0.9]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 4, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 4, 0], 'scale': [0.6, 0.6, 0.6]},
}


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for metal in METALS:
        name = f'{metal}_block'
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    for metal in ANODES:
        name = f'{metal}_anode'
        for wear in WEARS:
            for sunk, suffix in ((0, ''), (SINK, '_sunk')):
                D.model(f'{name}_{wear}{suffix}', {
                    'parent': 'minecraft:block/block', 'display': ANODE_DISPLAY,
                    'textures': {'metal': f'esoterra_core:block/{name}_{wear}', 'strap': 'minecraft:block/iron_block',
                                 'particle': f'esoterra_core:block/{name}_{wear}'},
                    'elements': anode_elements(wear, sunk)})
        variants = {}
        for (face, facing), (x, y) in TURNS.items():
            for wear in WEARS:
                for sunk in ('false', 'true'):
                    v = {'model': f'esoterra_core:block/{name}_{wear}' + ('_sunk' if sunk == 'true' else '')}
                    if x:
                        v['x'] = x
                    if y:
                        v['y'] = y
                    variants[f'face={face},facing={facing},sunk={sunk},wear={wear}'] = v
        D.states(name, {'variants': variants})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}_0'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    for name in [f'{metal}_block' for metal in METALS]:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))
    # an anode keeps how far it's eaten when mined, and goes back up as eaten as it came down
    for metal in ANODES:
        name = f'esoterra_core:{metal}_anode'
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', f'{metal}_anode.json'), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0,
                       'entries': [{'type': 'minecraft:item', 'name': name, 'functions': [
                           {'function': 'minecraft:copy_state', 'block': name, 'properties': ['wear']}]}],
                       'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
            'random_sequence': f'esoterra_core:blocks/{metal}_anode'})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    for metal in METALS:
        D.add_tag('forge', 'items', f'ingots/{metal}', m([f'{metal}_ingot']))
        D.add_tag('forge', 'items', f'nuggets/{metal}', m([f'{metal}_nugget']))
        for kind in ('items', 'blocks'):
            D.add_tag('forge', kind, f'storage_blocks/{metal}', m([f'{metal}_block']))
            D.add_tag('forge', kind, 'storage_blocks', m([f'{metal}_block']))
    D.add_tag('forge', 'items', 'ingots', m([f'{metal}_ingot' for metal in METALS]))
    D.add_tag('forge', 'items', 'nuggets', m([f'{metal}_nugget' for metal in METALS]))
    blocks = m([f'{metal}_block' for metal in METALS])
    anodes = m([f'{metal}_anode' for metal in ANODES])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks + anodes)
    # rough metal needs the pickaxe its metal's block needs, as tin's and lead's
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', blocks + m([f'rough_{metal}' for metal in METALS]))
    D.add_tag('esoterra_core', 'blocks', 'iron_and_steel', IRON_AND_STEEL)
    D.add_tag('forge', 'items', 'dusts/boron', m(['boron']))
    D.add_tag('forge', 'items', 'dusts', m(['boron']))


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    for metal in METALS:
        G.recipe(f'{metal}_block', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
            'key': {'I': {'tag': f'forge:ingots/{metal}'}}, 'result': item(f'esoterra_core:{metal}_block')})
        G.recipe(f'{metal}_ingot_from_block', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item(f'esoterra_core:{metal}_block')],
            'result': item(f'esoterra_core:{metal}_ingot', 9)})
        G.recipe(f'{metal}_nugget', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                     'ingredients': [item(f'esoterra_core:{metal}_ingot')],
                                     'result': item(f'esoterra_core:{metal}_nugget', 9)})
        G.recipe(f'{metal}_ingot_from_nuggets', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
            'key': {'N': item(f'esoterra_core:{metal}_nugget')}, 'result': item(f'esoterra_core:{metal}_ingot')})

    # ---- magnesium: bittern (left by boiling salt water, gen_assets' boiling/salt) stirred with slaked lime brings
    # down magnesium hydroxide (Mg2+ + Ca(OH)2 -> Mg(OH)2 + Ca2+), and hydrochloric acid turns that into the chloride
    # (since 0.123.0 any bittern, spent bittern too once the still has taken its bromine: gen_halogens' tag)
    G.recipe('mixing/magnesium_hydroxide', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:slaked_lime'), {'fluidTag': 'esoterra_core:bittern', 'amount': 100}],
        'results': [item('esoterra_core:magnesium_hydroxide')]})
    G.recipe('mixing/magnesium_chloride', {
        'type': 'create:mixing', 'ingredients': [item('esoterra_core:magnesium_hydroxide'), fluid('hydrochloric_acid', 100)],
        'results': [item('esoterra_core:magnesium_chloride')]})

    # ---- calcium: limestone, calcite or chalk dissolved in hydrochloric acid, fizzing off carbon dioxide
    G.recipe('mixing/calcium_chloride', {
        'type': 'create:mixing',
        'ingredients': [[item('create:limestone'), item('minecraft:calcite'), item('esoterra_core:chalk')],
                        fluid('hydrochloric_acid', 100)],
        'results': [item('esoterra_core:calcium_chloride'), fluid('carbon_dioxide', 50)]})

    # ---- barium and strontium: the spars fired Searing, the fire's carbon taking their oxygen (BaSO4 + 4 C -> BaS +
    # 4 CO), and the sulfides dissolved in hydrochloric acid, giving off hydrogen sulfide
    for metal, spar in (('barium', 'barite'), ('strontium', 'celestine')):
        G.firing(f'{metal}_sulfide', item(f'esoterra_core:{spar}'), f'esoterra_core:{metal}_sulfide', 'searing', 200)
        G.recipe(f'mixing/{metal}_chloride', {
            'type': 'create:mixing',
            'ingredients': [item(f'esoterra_core:{metal}_sulfide'), fluid('hydrochloric_acid', 100)],
            'results': [item(f'esoterra_core:{metal}_chloride'), fluid('hydrogen_sulfide', 50)]})

    # ---- the chlorides melted Hot and split, as molten salt is: half an ingot of metal at the cathode, chlorine at the
    # anode; twice the charge salt takes, as each of these metals gives up two electrons to sodium's one
    for metal in METALS:
        G.melting(f'{metal}_chloride', item(f'esoterra_core:{metal}_chloride'), f'{metal}_chloride', 100)
        G.recipe(f'electrolysis/molten_{metal}_chloride', {
            'type': 'esoterra_core:electrolysis', 'charge': 200,
            'ingredients': [fluid(f'molten_{metal}_chloride', 100)],
            'results': [fluid(f'molten_{metal}', 45), fluid('chlorine', 50)]})

    # ---- potassium: molten sodium run over sylvite in a Steel Furnace at Searing takes its chlorine (Na + KCl -> NaCl
    # + K) and boils the potassium off; a sylvite for every 50 mB, and the molten salt goes back to the Electrolyser
    G.recipe('steel_furnace/potassium', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'searing', 'processingTime': 100, 'catalyst_lasts': 50,
        'ingredients': [item('esoterra_core:sylvite'), fluid('molten_sodium', 50)],
        'results': [fluid('potassium_vapour', 50), fluid('molten_salt', 100)]})

    # ---- boron: boron oxide and magnesium over Searing heat (B2O3 + 3 Mg -> 2 B + 3 MgO), and the magnesia washed out
    # with hydrochloric acid as magnesium chloride, which goes round again
    G.recipe('mixing/crude_boron', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:boron_oxide'), {'tag': 'forge:ingots/magnesium'}],
        'results': [item('esoterra_core:crude_boron')]})
    G.recipe('mixing/boron', {
        'type': 'create:mixing', 'ingredients': [item('esoterra_core:crude_boron'), fluid('hydrochloric_acid', 100)],
        'results': [item('esoterra_core:boron'), item('esoterra_core:magnesium_chloride')]})

    # ---- beryllium: emerald (beryl) fused with soda ash at Blazing, the frit leached with water, the hydroxide turned
    # into the fluoride with hydrofluoric acid, and the fluoride reduced with molten magnesium (BeF2 + Mg -> Be +
    # MgF2) into pebbles, as beryllium metal is still made; sulfuric acid gets the hydrofluoric acid back out of the
    # magnesium fluoride, as it does out of fluorite
    G.recipe('mixing/beryl_frit', {
        'type': 'create:mixing', 'heatRequirement': 'superheated',
        'ingredients': [item('minecraft:emerald'), item('esoterra_core:soda_ash')],
        'results': [item('esoterra_core:beryl_frit')]})
    G.recipe('mixing/beryllium_hydroxide', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:beryl_frit'), {'fluid': 'minecraft:water', 'amount': 250}],
        'results': [item('esoterra_core:beryllium_hydroxide')]})
    G.recipe('mixing/beryllium_fluoride', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:beryllium_hydroxide'), fluid('hydrofluoric_acid', 250)],
        'results': [item('esoterra_core:beryllium_fluoride')]})
    G.recipe('mixing/beryllium_pebbles', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:beryllium_fluoride'), fluid('molten_magnesium', 90)],
        'results': [item('esoterra_core:beryllium_pebbles'), item('esoterra_core:magnesium_fluoride')]})
    G.recipe('mixing/hydrofluoric_acid_from_magnesium_fluoride', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:magnesium_fluoride'), fluid('sulfuric_acid', 250)],
        'results': [fluid('hydrofluoric_acid', 250)]})

    # ---- sacrificial anodes: three ingots cast round an iron strap, its two ends the nuggets
    for metal, (_, ingot) in ANODES.items():
        G.recipe(f'crafting/{metal}_anode', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['III', 'N N'],
            'key': {'I': ingot, 'N': {'tag': 'forge:nuggets/iron'}}, 'result': item(f'esoterra_core:{metal}_anode')})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    anode/intro, looked at from the north-west: a pond let into a field, two runs of iron pipe across it west to east,
    one at z 1 and one at z 3, each dipping into the ground at both ends, with lily pads on the water between them. The
    scene bolts a magnesium anode on top of the north run's middle pipe, and rusts the south run while the north one
    stays bright, until the anode is eaten away (AnodeScenes).
    """
    b = {}
    G.plate(b, 5, 'field')
    for x in range(1, 4):
        for z in range(1, 4):
            b[(x, 0, z)] = ('minecraft:water', {'level': '0'})
    for z in (1, 3):
        b[(0, 1, z)] = iron_pipe('east', 'down')
        for x in range(1, 4):
            b[(x, 1, z)] = iron_pipe('east', 'west')
        b[(4, 1, z)] = iron_pipe('west', 'down')
    b[(2, 2, 1)] = ('esoterra_core:magnesium_anode', {'face': 'floor', 'facing': 'east', 'wear': '0',
                                                      'sunk': 'true', 'waterlogged': 'false'})
    G.prop(b, (1, 1, 2), ('minecraft:lily_pad', {}))
    G.prop(b, (3, 1, 2), ('minecraft:lily_pad', {}))
    G.prop(b, (0, 1, 4), ('minecraft:grass', {}))
    G.prop(b, (4, 1, 0), ('minecraft:fern', {}))
    G.prop(b, (3, 1, 4), ('minecraft:grass', {}))
    G.save_structure('anode/intro', (5, 4, 5), b)


def iron_pipe(*sides):
    return ('esoterra_core:iron_fluid_pipe', dict({d: 'true' if d in sides else 'false'
                                                   for d in ('north', 'south', 'east', 'west', 'up', 'down')},
                                                  waterlogged='false', patina='none'))


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        # the minerals
        'item.esoterra_core.sylvite': 'Sylvite',
        'item.esoterra_core.sylvite.tooltip.summary': (
            "_Potassium's_ ore, red cubes near the top of the _rock salt_ beds, among the last things a drying sea lets "
            'go of. Lay it in a _Steel Furnace_ at _Searing_ and run _molten sodium_ over it.'),
        'item.esoterra_core.barite': 'Barite',
        'item.esoterra_core.barite.tooltip.summary': (
            'Heavy cream blades grown into roses, from _crystal pockets_ under _deserts_, _badlands_, _savannas_ and '
            "_plains_: follow loose ones _uphill_. _Fired Searing_, the fire's carbon takes its oxygen and leaves _barium "
            'sulfide_.'),
        'item.esoterra_core.celestine': 'Celestine',
        'item.esoterra_core.celestine.tooltip.summary': (
            'Pale blue blades from _crystal pockets_ under _plains_, _forests_, _deserts_ and _swamps_: follow loose ones '
            '_uphill_. _Fired Searing_, it leaves _strontium sulfide_.'),
        # magnesium
        'item.esoterra_core.magnesium_hydroxide': 'Magnesium Hydroxide',
        'item.esoterra_core.magnesium_hydroxide.tooltip.summary': (
            'What _slaked lime_ stirred into _bittern_ brings down: milk of magnesia. _Hydrochloric acid_ turns it into '
            '_magnesium chloride_.'),
        'item.esoterra_core.magnesium_chloride': 'Magnesium Chloride',
        'item.esoterra_core.magnesium_chloride.tooltip.summary': (
            '_Melted Hot_ in a crucible, an _Electrolyser_ splits it into _molten magnesium_ and _chlorine_, as it does '
            'molten salt.'),
        'item.esoterra_core.calcium_chloride': 'Calcium Chloride',
        'item.esoterra_core.calcium_chloride.tooltip.summary': (
            '_Limestone_, _calcite_ or _chalk_ dissolved in _hydrochloric acid_. _Melted Hot_ and split, it gives '
            '_calcium_.'),
        'item.esoterra_core.barium_sulfide': 'Barium Sulfide',
        'item.esoterra_core.barium_sulfide.tooltip.summary': (
            'Barite fired Searing: grey "black ash". _Hydrochloric acid_ turns it into _barium chloride_, giving off '
            '_hydrogen sulfide_.'),
        'item.esoterra_core.barium_chloride': 'Barium Chloride',
        'item.esoterra_core.barium_chloride.tooltip.summary': '_Melted Hot_ and split, it gives _barium_.',
        'item.esoterra_core.strontium_sulfide': 'Strontium Sulfide',
        'item.esoterra_core.strontium_sulfide.tooltip.summary': (
            'Celestine fired Searing. _Hydrochloric acid_ turns it into _strontium chloride_, giving off _hydrogen '
            'sulfide_.'),
        'item.esoterra_core.strontium_chloride': 'Strontium Chloride',
        'item.esoterra_core.strontium_chloride.tooltip.summary': '_Melted Hot_ and split, it gives _strontium_.',
        # boron
        'item.esoterra_core.crude_boron': 'Crude Boron',
        'item.esoterra_core.crude_boron.tooltip.summary': (
            '_Boron oxide_ burnt with _magnesium_ over Searing heat: boron caked with magnesia. _Hydrochloric acid_ '
            'washes the magnesia out as _magnesium chloride_.'),
        'item.esoterra_core.boron': 'Boron',
        'item.esoterra_core.boron.tooltip.summary': 'A brown powder, as boron was for a century after it was found.',
        # beryllium
        'item.esoterra_core.beryl_frit': 'Beryl Frit',
        'item.esoterra_core.beryl_frit.tooltip.summary': (
            '_Emerald_, which is beryl, fused with _soda ash_ over _Blazing_ heat. Stirred with _water_, it gives up '
            '_beryllium hydroxide_.'),
        'item.esoterra_core.beryllium_hydroxide': 'Beryllium Hydroxide',
        'item.esoterra_core.beryllium_hydroxide.tooltip.summary': (
            '_Hydrofluoric acid_ turns it into _beryllium fluoride_.'),
        'item.esoterra_core.beryllium_fluoride': 'Beryllium Fluoride',
        'item.esoterra_core.beryllium_fluoride.tooltip.summary': (
            'Stirred with _molten magnesium_, the magnesium takes its fluorine and leaves _beryllium pebbles_.'),
        'item.esoterra_core.magnesium_fluoride': 'Magnesium Fluoride',
        'item.esoterra_core.magnesium_fluoride.tooltip.summary': (
            'What molten magnesium leaves of beryllium fluoride. With _sulfuric acid_ in a heated basin it gives the '
            '_hydrofluoric acid_ back.'),
        'item.esoterra_core.beryllium_pebbles': 'Beryllium Pebbles',
        'item.esoterra_core.beryllium_pebbles.tooltip.summary': (
            'Beryllium as the magnesium leaves it: grey pebbles, lighter than aluminium and stiffer than steel.'),
        # the metals
        'item.esoterra_core.magnesium_ingot': 'Magnesium Ingot',
        'item.esoterra_core.magnesium_ingot.tooltip.summary': (
            'Light and bright, under a dull grey skin. Cast round an iron strap it makes a _Magnesium Anode_.'),
        'item.esoterra_core.magnesium_nugget': 'Magnesium Nugget',
        'block.esoterra_core.magnesium_block': 'Block of Magnesium',
        'item.esoterra_core.calcium_ingot': 'Calcium Ingot',
        'item.esoterra_core.calcium_ingot.tooltip.summary': 'Soft and silver, dulling white where the air gets at it.',
        'item.esoterra_core.calcium_nugget': 'Calcium Nugget',
        'block.esoterra_core.calcium_block': 'Block of Calcium',
        'item.esoterra_core.strontium_ingot': 'Strontium Ingot',
        'item.esoterra_core.strontium_ingot.tooltip.summary': 'Soft and silver, yellowing where the air gets at it.',
        'item.esoterra_core.strontium_nugget': 'Strontium Nugget',
        'block.esoterra_core.strontium_block': 'Block of Strontium',
        'item.esoterra_core.barium_ingot': 'Barium Ingot',
        'item.esoterra_core.barium_ingot.tooltip.summary': (
            'Soft and silver with a faint gold cast, greying where the air gets at it.'),
        'item.esoterra_core.barium_nugget': 'Barium Nugget',
        'block.esoterra_core.barium_block': 'Block of Barium',
        # the fluids
        'item.esoterra_core.bittern_bucket.tooltip.summary': (
            'What _salt water_ boiled down in a heated basin leaves beside its salt, bitter with magnesium chloride. '
            'With no room for it in the basin it runs off. Stir _slaked lime_ into it for _magnesium hydroxide_, or '
            '_chlorine_ through it in a vat for _bromine liquor_.'),
        'item.esoterra_core.molten_potassium_bucket.tooltip.summary': (
            'Keep it away from _water_: it goes off _harder than sodium_, in a lilac flame.'),
        # the anodes
        'block.esoterra_core.magnesium_anode': 'Magnesium Anode',
        'block.esoterra_core.zinc_anode': 'Zinc Anode',
        'esoterra_core.goggles.anode.covers': 'Keeps %s blocks of iron and steel from rusting, up to %s along it',
        'esoterra_core.goggles.anode.not_on_iron': 'Bolted to nothing that rusts: bolt it to iron or steel',
        'esoterra_core.goggles.anode.wear.0': 'Fresh',
        'esoterra_core.goggles.anode.wear.1': 'Pitted',
        'esoterra_core.goggles.anode.wear.2': 'Half eaten away',
        'esoterra_core.goggles.anode.wear.3': 'Nearly eaten away',
    }
    for metal, (reach, _) in ANODES.items():
        key = f'block.esoterra_core.{metal}_anode.tooltip'
        text[key + '.summary'] = (
            f'A bar of {metal} cast round an iron strap. Bolted to _iron_ or _steel_, it _corrodes in its place_: iron '
            f'and steel joined to it stops rusting, out to _{reach} blocks_ along the metal.')
        text[key + '.condition1'] = 'Eaten away'
        text[key + '.behaviour1'] = (
            ('Twice as fast as zinc, reaching twice as far. ' if metal == 'magnesium'
             else 'Half as fast as magnesium, reaching half as far. ')
            + 'It only wears where the iron would have rusted, wet or under rustier iron, so dry iron costs it '
            'nothing. Mined, it keeps how far it\'s eaten.')
    for metal in METALS:
        text[f'block.esoterra_core.rough_{metal}.tooltip.summary'] = (
            f'Molten {metal} that _set where it spilled_. Mine it for the {metal} back: an ingot for every _90 mB_ in '
            'it, the rest as nuggets.')
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
