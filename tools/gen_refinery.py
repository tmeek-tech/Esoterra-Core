"""
Refinery leftovers (0.124.0), the fourth stage of the goal of collecting every element (design/periodic-table.md,
stage 4), on the picks of cards 35 to 39 (project memory, element-goal-stage-4): vanadium, gallium, germanium,
selenium, cadmium, indium, tellurium and thallium, eight elements nobody mines for, found in what the big works throw
away, and thermite, which frees vanadium from its oxide.

  vanadium   every pig iron the Bessemer converter blows leaves a little vanadium slag, one for every 9 ingots (810
             mB), tipped out after the steel (card 35; BessemerConverterBlockEntity). Roasted with soda ash in a heated
             basin, it gives water a yellow vanadate liquor, out of which ammonium chloride (ammonia meeting hydrogen
             chloride in a vat, as white smoke) brings down ammonium vanadate; fired Hot, that leaves orange vanadium
             oxide, giving its ammonia back. Stirred with aluminium powder it makes thermite, which, lit by a burning
             magnesium ribbon in a Thermite Crucible, burns down in five seconds of sparks into a vanadium button under
             a crust of alumina (card 36; ThermiteCrucibleBlockEntity)
  gallium    Bayer liquor that has settled out its aluminium hydroxide is spent liquor, no longer caustic soda: it
             still dissolves bauxite (the esoterra_core:bayer_caustic tag), and an Electrolyser draws gallium out of it,
             giving the caustic soda back. Liquid gallium crumbles the aluminium pipes, pumps and tanks it runs through
             (card 38; FluidHeat.crumbles)
  cadmium    zinc calcine dissolved in sulfuric acid, the wet road to zinc, gives zinc liquor and now and then a
             leach residue; zinc dust stirred through the liquor brings cadmium down as a sponge, and the purified
             liquor splits in an Electrolyser into zinc ingots and the sulfuric acid back
  germanium  the residue in hydrochloric acid gives a liquor whose germanium chloride a still boils off first, at 86
  indium     C, leaving indium liquor; water turns the chloride into germanium oxide, which charcoal reduces in a
             heated basin, and aluminium brings indium down out of the indium liquor
  selenium   a sulfuric acid vat settles out acid sludge now and then (card 37); fired Hot, the sludge gives off
  thallium   selenium dioxide, which sulfur dioxide and water in a vat bring down as red selenium (warmed, it turns
             grey), and leaves a calcine out of which zinc dust and sulfuric acid bring down thallium
  tellurium  calaverite, a gold telluride, out of crystal pockets (gen_pockets); fused with soda ash and charcoal, its tellurium
             goes into a frit that water leaches, leaving its gold behind, and air blown through the liquor brings the
             tellurium down

Gallium, cadmium, indium and thallium come as ingots, nuggets and blocks; vanadium as buttons; germanium and tellurium
as lumps; selenium as a red powder that turns grey when warmed (card 39).

This file writes their models, recipes, tags, loot, Ponder structure and text; the metal blocks', the button's, the
ribbon's and the crucible's textures are art_refinery.py's, the minerals' and compounds' gen_chem_items.py's, the
molten metals gen_molten's (gen_assets' MOLTEN), and the liquors gen_fluids'. gen_assets.py calls run() after
gen_halogens, passing itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

METALS = ['gallium', 'cadmium', 'indium', 'thallium']
# nine shades each, darkest first, for Create's drawing of ingots and nuggets: gallium a bluish silver; cadmium a
# plainer, softer one; indium the brightest and whitest; thallium a duller grey, as it tarnishes in hours
SHADES = {
    'gallium': [(0x4E, 0x55, 0x60), (0x68, 0x70, 0x7C), (0x84, 0x8C, 0x98), (0x9F, 0xA8, 0xB4), (0xB8, 0xC0, 0xCB),
                (0xCC, 0xD3, 0xDD), (0xDC, 0xE2, 0xEA), (0xEA, 0xEE, 0xF3), (0xF7, 0xF9, 0xFB)],
    'cadmium': [(0x52, 0x56, 0x5C), (0x6C, 0x70, 0x77), (0x87, 0x8B, 0x92), (0xA1, 0xA5, 0xAB), (0xB9, 0xBC, 0xC1),
                (0xCC, 0xCF, 0xD3), (0xDB, 0xDE, 0xE1), (0xE8, 0xEA, 0xEC), (0xF5, 0xF6, 0xF7)],
    'indium': [(0x5A, 0x5E, 0x66), (0x74, 0x79, 0x81), (0x90, 0x95, 0x9D), (0xAA, 0xAF, 0xB6), (0xC2, 0xC6, 0xCC),
               (0xD5, 0xD8, 0xDD), (0xE3, 0xE6, 0xEA), (0xEF, 0xF1, 0xF3), (0xFA, 0xFB, 0xFC)],
    'thallium': [(0x44, 0x47, 0x4E), (0x5B, 0x5F, 0x67), (0x74, 0x78, 0x81), (0x8C, 0x91, 0x9A), (0xA2, 0xA7, 0xAF),
                 (0xB5, 0xBA, 0xC1), (0xC5, 0xC9, 0xCF), (0xD3, 0xD6, 0xDB), (0xE1, 0xE3, 0xE7)],
}
# the minerals, compounds, powders and sponges, drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['vanadium_slag', 'roasted_vanadium_slag', 'ammonium_chloride', 'ammonium_vanadate', 'vanadium_oxide',
         'aluminium_powder', 'vanadium_thermite', 'zinc_dust', 'zinc_leach_residue', 'cadmium_sponge', 'germanium_oxide',
         'germanium', 'indium_sponge', 'acid_sludge', 'roasted_acid_sludge', 'red_selenium', 'grey_selenium',
         'thallium_sponge', 'calaverite', 'telluride_frit', 'tellurium']
# drawn by hand (art_refinery): the button thermite leaves, and the ribbon that lights it
HAND = ['vanadium_button', 'magnesium_ribbon']

# what a sponge melts into: a third of an ingot, as the metal comes out of the liquor spongy and full of it
SPONGE = 30
# the Bayer liquor's gallium: what an Electrolyser draws from 250 mB of spent liquor, so an ingot for six batches
GALLIUM_PER_BATCH = 15
# a batch of the zinc residue's liquor in the still, and the germanium chloride that comes over first
RESIDUE_BATCH, GERMANIUM_CUT = 1000, 50

# ---- the Thermite Crucible (ThermiteCrucibleBlock): a narrow foot and a wider body of fire brick, open at the top
FOOT = ([3, 0, 3], [13, 3, 13])
BODY = ([2, 3, 2], [14, 10, 14])
CAVITY = ([4, 3, 4], [12, 10, 12])
# what fills it (ThermiteCrucibleBlock.FILL) and how high a level of charges stands (ThermiteCrucibleBlock.LEVEL)
FILLS = {'charge': 'thermite_charge', 'burning': 'thermite_burning', 'glowing': 'thermite_glowing',
         'slag': 'thermite_slag'}
LEVELS = range(1, 5)
# the fills that light the crucible's mouth from within (ThermiteCrucibleBlock's light)
GLOWS = ('burning', 'glowing')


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
    # the metal blocks, the button, the ribbon and the crucible are drawn by hand (art_refinery)


def items():
    """Every plain item this file adds."""
    return DRAWN + HAND + [f'{metal}_{shape}' for metal in METALS for shape in ('ingot', 'nugget')]


# ------------------------------------------------------------------------------------------------ models

def element(frm, to, faces, light=False):
    e = {'from': frm, 'to': to, 'faces': faces}
    if light:
        e['forge_data'] = {'block_light': 15, 'sky_light': 15}
        e['shade'] = False
    return e


def crucible_elements():
    """
    The crucible: its foot, whose top is the floor of the hollow, and the body's four walls round the hollow, their
    outer faces in fire brick, their inner faces smoked, the rim on top. Each face is drawn once, and only where it
    can be seen (the z-fighting checker, tools/zfight.py).
    """
    (fx0, fy0, fz0), (fx1, fy1, fz1) = FOOT
    (bx0, by0, bz0), (bx1, by1, bz1) = BODY
    (cx0, _, cz0), (cx1, _, cz1) = CAVITY
    side, top, inside = '#side', '#top', '#inside'
    t = lambda tex: {'texture': tex}
    return [
        element([fx0, fy0, fz0], [fx1, fy1, fz1],
                {'north': t(side), 'south': t(side), 'east': t(side), 'west': t(side), 'down': t(side), 'up': t(inside)}),
        # north and south walls run the body's whole width; west and east ones fit between them
        element([bx0, by0, bz0], [bx1, by1, cz0],
                {'north': t(side), 'east': t(side), 'west': t(side), 'up': t(top), 'down': t(side), 'south': t(inside)}),
        element([bx0, by0, cz1], [bx1, by1, bz1],
                {'south': t(side), 'east': t(side), 'west': t(side), 'up': t(top), 'down': t(side), 'north': t(inside)}),
        element([bx0, by0, cz0], [cx0, by1, cz1], {'west': t(side), 'up': t(top), 'down': t(side), 'east': t(inside)}),
        element([cx1, by0, cz0], [bx1, by1, cz1], {'east': t(side), 'up': t(top), 'down': t(side), 'west': t(inside)}),
    ]


def fill_top(level):
    """How high the charges, or what they burn down to, stand at {@code level} (ThermiteCrucibleBlock.fillTop)."""
    return CAVITY[0][1] + 1.5 * level


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for metal in METALS:
        name = f'{metal}_block'
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    # the crucible, and what fills it, by level: the charges, burning, glowing as they cool, and the slag crust
    D.model('thermite_crucible', {
        'parent': 'minecraft:block/block',
        'textures': {'side': 'esoterra_core:block/thermite_crucible_side',
                     'top': 'esoterra_core:block/thermite_crucible_top',
                     'inside': 'esoterra_core:block/thermite_crucible_inside',
                     'particle': 'esoterra_core:block/thermite_crucible_side'},
        'elements': crucible_elements()})
    (cx0, cy0, cz0), (cx1, _, cz1) = CAVITY
    for fill, texture in FILLS.items():
        for level in LEVELS:
            D.model(f'thermite_crucible_{fill}_{level}', {
                'textures': {'fill': f'esoterra_core:block/{texture}', 'particle': f'esoterra_core:block/{texture}'},
                'elements': [element([cx0, cy0, cz0], [cx1, fill_top(level), cz1], {'up': {'texture': '#fill'}},
                                     light=fill in GLOWS)]})
    # a magnesium ribbon stuck in the charges, its end bent over
    for level in LEVELS:
        y = fill_top(level)
        D.model(f'thermite_crucible_fuse_{level}', {
            'textures': {'ribbon': 'esoterra_core:block/magnesium_block',
                         'particle': 'esoterra_core:block/magnesium_block'},
            'elements': [
                element([7.5, y - 1, 7.75], [8.5, y + 4, 8.25],
                        {f: {'texture': '#ribbon', 'uv': [4, 4, 5, 9]} for f in ('north', 'south', 'east', 'west')}
                        | {'up': {'texture': '#ribbon', 'uv': [4, 4, 5, 5]}}),
                element([8.5, y + 3, 7.75], [10, y + 4, 8.25],
                        {f: {'texture': '#ribbon', 'uv': [5, 4, 6.5, 5]} for f in ('north', 'south', 'up', 'down')}
                        | {'east': {'texture': '#ribbon', 'uv': [6, 4, 6.5, 5]}}),
            ]})
    parts = [{'apply': {'model': 'esoterra_core:block/thermite_crucible'}}]
    for fill in FILLS:
        for level in LEVELS:
            parts.append({'when': {'fill': fill, 'level': str(level)},
                          'apply': {'model': f'esoterra_core:block/thermite_crucible_{fill}_{level}'}})
    for level in LEVELS:
        parts.append({'when': {'fill': 'charge', 'level': str(level), 'fused': 'true'},
                      'apply': {'model': f'esoterra_core:block/thermite_crucible_fuse_{level}'}})
    D.states('thermite_crucible', {'multipart': parts})
    D.item_model('thermite_crucible', {'parent': 'esoterra_core:block/thermite_crucible'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    # the crucible drops itself; what is in it its block entity drops as it goes (ThermiteCrucibleBlock.onRemove)
    for name in [f'{metal}_block' for metal in METALS] + ['thermite_crucible']:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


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
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks + m(['thermite_crucible']))
    # rough metal needs the pickaxe its metal's block needs, as tin's and lead's
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', blocks + m([f'rough_{metal}' for metal in METALS]))
    # what dissolves bauxite: caustic soda, or the spent liquor the hydroxide leaves, which still holds most of it
    D.add_tag('esoterra_core', 'fluids', 'bayer_caustic', m(['caustic_soda', 'flowing_caustic_soda', 'spent_liquor',
                                                             'flowing_spent_liquor']))
    # what crumbles aluminium's pipes, pumps and tanks (FluidHeat.crumbles; card 38)
    D.add_tag('esoterra_core', 'fluids', 'crumbles_aluminium', m(['molten_gallium', 'flowing_molten_gallium']))


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    for metal in METALS:
        G.recipe(f'{metal}_block', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
            'key': {'I': {'tag': f'forge:ingots/{metal}'}}, 'result': item(f'esoterra_core:{metal}_block')})
        G.recipe(f'{metal}_ingot_from_block', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_block')], 'result': item(f'esoterra_core:{metal}_ingot', 9)})
        G.recipe(f'{metal}_nugget', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                     'ingredients': [item(f'esoterra_core:{metal}_ingot')],
                                     'result': item(f'esoterra_core:{metal}_nugget', 9)})
        G.recipe(f'{metal}_ingot_from_nuggets', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
            'key': {'N': item(f'esoterra_core:{metal}_nugget')}, 'result': item(f'esoterra_core:{metal}_ingot')})

    # ---- vanadium: the converter's slag (BessemerConverterBlockEntity) salt-roasted with soda ash, turning its
    # vanadium into sodium vanadate, which water leaches out of it, leaving the iron slag behind
    mixing('roasted_vanadium_slag', [item('esoterra_core:vanadium_slag'), item('esoterra_core:soda_ash')],
           [item('esoterra_core:roasted_vanadium_slag')], heat='heated')
    mixing('vanadate_liquor', [item('esoterra_core:roasted_vanadium_slag'), water(250)],
           [fluid('vanadate_liquor', 250), item('esoterra_core:slag')])
    # ammonia and hydrogen chloride meeting in a vat: the white smoke of ammonium chloride, settling as sal ammoniac
    G.recipe('vat_mixing/ammonium_chloride', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 60,
        'ingredients': [fluid('ammonia', 100), fluid('hydrogen_chloride', 100)],
        'results': [item('esoterra_core:ammonium_chloride')]})
    # which brings ammonium vanadate down out of the liquor (NaVO3 + NH4Cl -> NH4VO3 + NaCl), leaving salt water
    mixing('ammonium_vanadate', [item('esoterra_core:ammonium_chloride'), fluid('vanadate_liquor', 250)],
           [item('esoterra_core:ammonium_vanadate'), fluid('salt_water', 250)])
    # fired, it gives its ammonia back and leaves vanadium oxide (2 NH4VO3 -> V2O5 + 2 NH3 + H2O)
    G.firing('vanadium_oxide', item('esoterra_core:ammonium_vanadate'), 'esoterra_core:vanadium_oxide', 'hot', 200,
             byproduct=('esoterra_core:ammonia', 25))
    # thermite: two of the oxide to an aluminium's powder (3 V2O5 + 10 Al -> 6 V + 5 Al2O3), lit by a magnesium
    # ribbon, as Goldschmidt lit his; a charge burns down into a button and the alumina crust (ThermiteRecipe)
    G.recipe('milling/aluminium_powder', {
        'type': 'create:milling', 'processingTime': 150,
        'ingredients': [{'tag': 'forge:ingots/aluminium'}], 'results': [item('esoterra_core:aluminium_powder')]})
    G.recipe('crafting/vanadium_thermite', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('esoterra_core:vanadium_oxide'), item('esoterra_core:vanadium_oxide'),
                        item('esoterra_core:aluminium_powder')],
        'result': item('esoterra_core:vanadium_thermite')})
    G.recipe('coiling/magnesium_ribbon', {
        'type': 'esoterra_core:coiling', 'processingTime': 160, 'colour': '#c9cdd3',
        'ingredients': [{'tag': 'forge:ingots/magnesium'}], 'results': [item('esoterra_core:magnesium_ribbon', 4)]})
    G.recipe('crafting/thermite_crucible', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['B B', 'B B', 'BBB'],
        'key': {'B': item('esoterra_core:fire_brick')}, 'result': item('esoterra_core:thermite_crucible')})
    G.recipe('thermite/vanadium', {
        'type': 'esoterra_core:thermite', 'processingTime': 100,
        'ingredients': [item('esoterra_core:vanadium_thermite')],
        'results': [item('esoterra_core:vanadium_button'), item('esoterra_core:alumina')]})

    # ---- gallium: the Bayer process's spent liquor (gen_assets' settling) carries the bauxite's gallium round and
    # round; an Electrolyser plates it out as a liquid, and the caustic soda is left
    G.recipe('electrolysis/spent_liquor', {
        'type': 'esoterra_core:electrolysis', 'charge': 100,
        'ingredients': [fluid('spent_liquor', 250)],
        'results': [fluid('molten_gallium', GALLIUM_PER_BATCH), fluid('caustic_soda', 250), fluid('oxygen', 25)]})

    # ---- cadmium and zinc: calcine leached with sulfuric acid, now and then leaving a residue; zinc dust cements the
    # cadmium out of the liquor (Zn + Cd2+ -> Zn2+ + Cd), and the purified liquor is electrolysed into zinc, giving the
    # acid back, as zinc has mostly been made since 1916
    G.recipe('milling/zinc_dust', {
        'type': 'create:milling', 'processingTime': 150,
        'ingredients': [{'tag': 'forge:ingots/zinc'}], 'results': [item('esoterra_core:zinc_dust')]})
    mixing('zinc_liquor', [item('esoterra_core:zinc_calcine'), fluid('sulfuric_acid', 250)],
           [fluid('zinc_liquor', 250), {'item': 'esoterra_core:zinc_leach_residue', 'chance': 0.25}])
    mixing('purified_zinc_liquor', [item('esoterra_core:zinc_dust'), fluid('zinc_liquor', 1000)],
           [fluid('purified_zinc_liquor', 1000), item('esoterra_core:cadmium_sponge')])
    G.recipe('electrolysis/purified_zinc_liquor', {
        'type': 'esoterra_core:electrolysis', 'charge': 200,
        'ingredients': [fluid('purified_zinc_liquor', 250)],
        'results': [item('create:zinc_ingot'), fluid('sulfuric_acid', 250), fluid('oxygen', 25)]})
    for metal in ('cadmium', 'indium', 'thallium'):
        G.melting(f'{metal}_sponge', item(f'esoterra_core:{metal}_sponge'), metal, SPONGE)

    # ---- germanium and indium: the residue in hydrochloric acid; germanium chloride boils off first (86 C), water
    # turns it into the oxide (GeCl4 + 2 H2O -> GeO2 + 4 HCl), giving the acid back, and charcoal takes its oxygen
    # over Searing heat; aluminium cements indium out of what the still leaves
    mixing('residue_liquor', [item('esoterra_core:zinc_leach_residue'), fluid('hydrochloric_acid', 250)],
           [fluid('residue_liquor', 250)])
    G.recipe('distilling/residue_liquor', {
        'type': 'esoterra_core:distilling', 'heat': 'warm', 'processingTime': 600,
        'ingredients': [fluid('residue_liquor', RESIDUE_BATCH)],
        'results': [fluid('germanium_chloride', GERMANIUM_CUT), fluid('indium_liquor', RESIDUE_BATCH - GERMANIUM_CUT)],
        'boiling_points': [86, 100], 'close': [False]})
    mixing('germanium_oxide', [fluid('germanium_chloride', GERMANIUM_CUT), water(100)],
           [item('esoterra_core:germanium_oxide'), fluid('hydrochloric_acid', 100)])
    mixing('germanium', [item('esoterra_core:germanium_oxide'), {'tag': 'minecraft:coals'}],
           [item('esoterra_core:germanium'), fluid('carbon_dioxide', 50)], heat='heated')
    mixing('indium_sponge', [{'tag': 'forge:nuggets/aluminium'}, fluid('indium_liquor', 500)],
           [item('esoterra_core:indium_sponge')])

    # ---- selenium and thallium: the sludge a sulfuric acid vat settles (gen_dyes' acids, card 37) fired Hot gives off
    # selenium dioxide, which sulfur dioxide and water bring down as red selenium (SeO2 + 2 SO2 + 2 H2O -> Se + 2
    # H2SO4), as Berzelius found it in the sludge of a vitriol works in 1817; warmed, it turns grey. Zinc dust and
    # sulfuric acid cement thallium out of what is left, as Crookes found thallium in that same kind of sludge
    G.firing('roasted_acid_sludge', item('esoterra_core:acid_sludge'), 'esoterra_core:roasted_acid_sludge', 'hot', 200,
             byproduct=('esoterra_core:selenium_dioxide', 100))
    G.recipe('vat_mixing/red_selenium', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [fluid('selenium_dioxide', 100), fluid('sulfur_dioxide', 100), water(250)],
        'results': [item('esoterra_core:red_selenium'), fluid('sulfuric_acid', 250)]})
    G.firing('grey_selenium', item('esoterra_core:red_selenium'), 'esoterra_core:grey_selenium', 'warm', 100)
    mixing('thallium_sponge', [item('esoterra_core:roasted_acid_sludge'), item('esoterra_core:zinc_dust'),
                               fluid('sulfuric_acid', 250)],
           [item('esoterra_core:thallium_sponge'), fluid('zinc_liquor', 250)])

    # ---- tellurium: calaverite (AuTe2) fused with soda ash and charcoal into sodium telluride, which water leaches
    # out, leaving the gold; air blown through the wine-red liquor brings the tellurium down (2 Na2Te + O2 + 2 H2O ->
    # 2 Te + 4 NaOH), leaving caustic soda
    mixing('telluride_frit', [item('esoterra_core:calaverite'), item('esoterra_core:soda_ash'),
                              {'tag': 'minecraft:coals'}], [item('esoterra_core:telluride_frit')], heat='heated')
    mixing('telluride_liquor', [item('esoterra_core:telluride_frit'), water(250)],
           [fluid('telluride_liquor', 250), item('minecraft:gold_nugget', 3)])
    G.recipe('airing/telluride_liquor', {
        'type': 'esoterra_core:airing', 'processingTime': 400,
        'ingredients': [fluid('telluride_liquor', 250)],
        'results': [item('esoterra_core:tellurium'), fluid('caustic_soda', 250)]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    thermite/intro, looked at from the north-west, on the Hearth's mud brick floor: a Thermite Crucible at (2,1,2), a
    hay bale at (4,1,1) and a barrel with a lantern on it at (0,1,4) for the sparks to find, and a few loose planks'
    worth of oak slabs at (3,1,4) (ThermiteScenes). The scene fills the crucible, sticks a ribbon in, lights it, and
    the sparks set the hay alight.
    """
    b = {}
    G.plate(b, 5, 'hearth')
    b[(2, 1, 2)] = ('esoterra_core:thermite_crucible', {'fill': 'empty', 'level': '0', 'fused': 'false'})
    G.prop(b, (4, 1, 1), ('minecraft:hay_block', {'axis': 'y'}))
    G.prop(b, (0, 1, 4), G.barrel())
    G.prop(b, (0, 2, 4), G.lantern())
    G.prop(b, (3, 1, 4), ('minecraft:oak_slab', {'type': 'bottom', 'waterlogged': 'false'}))
    G.save_structure('thermite/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        # vanadium
        'item.esoterra_core.vanadium_slag': 'Vanadium Slag',
        'item.esoterra_core.vanadium_slag.tooltip.summary': (
            'What a _Bessemer Converter_ tips out after its steel: _one for every 9 ingots_ of pig iron it blows. Iron '
            'ore carries a little vanadium, and the blast burns it out into the slag. _Roast_ it with _soda ash_ in a '
            'heated basin.'),
        'item.esoterra_core.roasted_vanadium_slag': 'Roasted Vanadium Slag',
        'item.esoterra_core.roasted_vanadium_slag.tooltip.summary': (
            'The soda ash has turned its vanadium into a salt that dissolves: stir it with _water_ for _vanadate '
            'liquor_, and the iron is left behind as slag.'),
        'item.esoterra_core.ammonium_chloride': 'Ammonium Chloride',
        'item.esoterra_core.ammonium_chloride.tooltip.summary': (
            'Sal ammoniac: the white smoke where _ammonia_ meets _hydrogen chloride_, settled out in a vat. Stirred '
            'into _vanadate liquor_, it brings _ammonium vanadate_ down.'),
        'item.esoterra_core.ammonium_vanadate': 'Ammonium Vanadate',
        'item.esoterra_core.ammonium_vanadate.tooltip.summary': (
            '_Fire_ it _Hot_: its ammonia comes off, and it leaves _vanadium oxide_.'),
        'item.esoterra_core.vanadium_oxide': 'Vanadium Oxide',
        'item.esoterra_core.vanadium_oxide.tooltip.summary': (
            'An orange powder no fire will part from its oxygen. Two of it and an _aluminium powder_ make _thermite_, '
            'and aluminium will.'),
        'item.esoterra_core.aluminium_powder': 'Aluminium Powder',
        'item.esoterra_core.aluminium_powder.tooltip.summary': (
            'An aluminium ingot ground fine in a _millstone_. Aluminium wants oxygen more than almost anything: mixed '
            'with a metal\'s oxide, it takes it.'),
        'item.esoterra_core.vanadium_thermite': 'Vanadium Thermite',
        'item.esoterra_core.vanadium_thermite.tooltip.summary': (
            'Vanadium oxide and aluminium powder. A spark won\'t light it: put it in a _Thermite Crucible_ with a '
            '_magnesium ribbon_ for a fuse, and light the ribbon.'),
        'item.esoterra_core.vanadium_button': 'Vanadium Button',
        'item.esoterra_core.vanadium_button.tooltip.summary': (
            'A button of vanadium, as thermite leaves it at the bottom of its crucible. A little of it in steel makes '
            'the steel tough.'),
        'item.esoterra_core.magnesium_ribbon': 'Magnesium Ribbon',
        'item.esoterra_core.magnesium_ribbon.tooltip.summary': (
            'Magnesium drawn thin by a _coil winder_. Lit, it burns with a white light too bright to look at, hot '
            'enough to light _thermite_.'),
        # the crucible
        'block.esoterra_core.thermite_crucible': 'Thermite Crucible',
        'block.esoterra_core.thermite_crucible.tooltip.summary': (
            'Fire brick, to hold _thermite_ while it burns. It takes _four charges_ and a _magnesium ribbon_ for a '
            'fuse; light the ribbon with _flint and steel_.'),
        'block.esoterra_core.thermite_crucible.tooltip.condition1': 'Lit',
        'block.esoterra_core.thermite_crucible.tooltip.behaviour1': (
            'Five seconds of white-hot sparks, which _set alight_ what burns nearby and anyone standing over it. '
            'Once it has cooled, take out a _button of metal_ and a crust of _alumina_ for every charge.'),
        'esoterra_core.thermite_crucible.no_fuse': 'A spark won\'t light thermite: it needs a magnesium ribbon fuse',
        'esoterra_core.thermite_crucible.empty': 'Nothing in it to light',
        'esoterra_core.thermite_crucible.too_hot': 'Too hot to touch',
        'esoterra_core.goggles.thermite_crucible.charges': 'Thermite: %s of %s charges',
        'esoterra_core.goggles.thermite_crucible.fused': 'Fused with a magnesium ribbon: light it',
        'esoterra_core.goggles.thermite_crucible.not_fused': 'Needs a magnesium ribbon for a fuse',
        'esoterra_core.goggles.thermite_crucible.lighting': 'The ribbon is burning down',
        'esoterra_core.goggles.thermite_crucible.burning': 'Burning: %ss',
        'esoterra_core.goggles.thermite_crucible.glowing': 'Cooling',
        'esoterra_core.goggles.thermite_crucible.ready': 'Cooled: take out what it left',
        'esoterra_core.goggles.thermite_crucible.empty': 'Empty',
        'esoterra_core.jei.thermite': 'Thermite',
        'esoterra_core.jei.thermite.fuse': 'One ribbon lights every charge in the crucible',
        'esoterra_core.jei.thermite.time': 'Burns in %ss',
        'esoterra_core.jei.thermite.lighter': 'Lights the ribbon',
        'esoterra_core.jei.thermite.charges': 'Up to %s charges at once, all of one thermite',
        'esoterra_core.jei.thermite.sparks': 'Its sparks set alight what burns within %s blocks',
        'esoterra_core.jei.bessemer_converter.slag': 'One for every 9 ingots of pig iron blown (810 mB)',
        'esoterra_core.goggles.bessemer_converter.slag': 'Vanadium slag: %s, tipped out after the steel',
        # gallium
        'item.esoterra_core.gallium_ingot': 'Gallium Ingot',
        'item.esoterra_core.gallium_ingot.tooltip.summary': (
            'It _melts in your hand_, at 30 °C, and as a liquid it _crumbles aluminium_: never run molten gallium '
            'through aluminium pipes, pumps or tanks.'),
        'item.esoterra_core.gallium_nugget': 'Gallium Nugget',
        'block.esoterra_core.gallium_block': 'Block of Gallium',
        # cadmium, germanium, indium
        'item.esoterra_core.zinc_dust': 'Zinc Dust',
        'item.esoterra_core.zinc_dust.tooltip.summary': (
            'A zinc ingot ground fine in a _millstone_. Stirred into a liquor, it takes the place of metals that '
            'want their electrons less, bringing them down as a _sponge_.'),
        'item.esoterra_core.zinc_leach_residue': 'Zinc Leach Residue',
        'item.esoterra_core.zinc_leach_residue.tooltip.summary': (
            'What _sulfuric acid_ leaves of _zinc calcine_ now and then: iron, with the zinc ore\'s _germanium_ and '
            '_indium_ in it. Dissolve it in _hydrochloric acid_.'),
        'item.esoterra_core.cadmium_sponge': 'Cadmium Sponge',
        'item.esoterra_core.cadmium_sponge.tooltip.summary': (
            'What _zinc dust_ brings down out of _zinc liquor_. _Melt_ it for _cadmium_.'),
        'item.esoterra_core.germanium_oxide': 'Germanium Oxide',
        'item.esoterra_core.germanium_oxide.tooltip.summary': (
            'What water makes of _germanium chloride_. _Charcoal_ takes its oxygen over _Searing_ heat.'),
        'item.esoterra_core.germanium': 'Germanium',
        'item.esoterra_core.germanium.tooltip.summary': (
            'Grey-white, lustrous and brittle: a metal to look at, but it carries a current only as silicon does. '
            'Mendeleev said it would be found, and how heavy it would be, fifteen years before it was.'),
        'item.esoterra_core.indium_sponge': 'Indium Sponge',
        'item.esoterra_core.indium_sponge.tooltip.summary': (
            'What _aluminium_ brings down out of _indium liquor_. _Melt_ it for _indium_.'),
        'item.esoterra_core.cadmium_ingot': 'Cadmium Ingot',
        'item.esoterra_core.cadmium_ingot.tooltip.summary': 'Soft and blue-white. Bent, it creaks.',
        'item.esoterra_core.cadmium_nugget': 'Cadmium Nugget',
        'block.esoterra_core.cadmium_block': 'Block of Cadmium',
        'item.esoterra_core.indium_ingot': 'Indium Ingot',
        'item.esoterra_core.indium_ingot.tooltip.summary': (
            'So soft a fingernail marks it, and bent, it cries: a high, thin crackle.'),
        'item.esoterra_core.indium_nugget': 'Indium Nugget',
        'block.esoterra_core.indium_block': 'Block of Indium',
        # selenium, thallium
        'item.esoterra_core.acid_sludge': 'Acid Sludge',
        'item.esoterra_core.acid_sludge.tooltip.summary': (
            'Red mud out of the bottom of a _sulfuric acid_ vat, now and then: the _selenium_ and _thallium_ the '
            'sulfur carried. _Fire_ it _Hot_, with a pipe on the Furnace for what comes off.'),
        'item.esoterra_core.roasted_acid_sludge': 'Roasted Acid Sludge',
        'item.esoterra_core.roasted_acid_sludge.tooltip.summary': (
            'The sludge with its selenium burnt off. _Zinc dust_ and _sulfuric acid_ bring its _thallium_ down.'),
        'item.esoterra_core.red_selenium': 'Red Selenium',
        'item.esoterra_core.red_selenium.tooltip.summary': (
            'What _sulfur dioxide_ brings down out of _selenium dioxide_ in water. _Fired Warm_, it turns grey.'),
        'item.esoterra_core.grey_selenium': 'Grey Selenium',
        'item.esoterra_core.grey_selenium.tooltip.summary': (
            'Red selenium warmed into its grey, metallic form, which carries a current better in the light than in '
            'the dark.'),
        'item.esoterra_core.thallium_sponge': 'Thallium Sponge',
        'item.esoterra_core.thallium_sponge.tooltip.summary': '_Melt_ it for _thallium_.',
        'item.esoterra_core.thallium_ingot': 'Thallium Ingot',
        'item.esoterra_core.thallium_ingot.tooltip.summary': (
            'Soft as lead and as heavy, greying within hours in the air. Named for the bright green line in its '
            'flame\'s spectrum, a green twig\'s colour.'),
        'item.esoterra_core.thallium_nugget': 'Thallium Nugget',
        'block.esoterra_core.thallium_block': 'Block of Thallium',
        # tellurium
        'item.esoterra_core.calaverite': 'Calaverite',
        'item.esoterra_core.calaverite.tooltip.summary': (
            "Brassy blades of _gold telluride_ from _crystal pockets_ in the _tuff_ of old volcanoes, down in the _Wasteland_ "
            '(under _mountains_, _hills_ and _badlands_ without it). The miners of Kalgoorlie took it for fool\'s gold and '
            'filled potholes with it. Fuse it with _soda ash_ and _charcoal_ in a heated basin.'),
        'item.esoterra_core.telluride_frit': 'Telluride Frit',
        'item.esoterra_core.telluride_frit.tooltip.summary': (
            'Stirred with _water_, its tellurium dissolves, and the _gold_ is left behind.'),
        'item.esoterra_core.tellurium': 'Tellurium',
        'item.esoterra_core.tellurium.tooltip.summary': (
            'Silver-white and brittle, brought down out of its liquor by the air. Gold hides in it more than in '
            'anything else.'),
        # the liquids
        'item.esoterra_core.spent_liquor_bucket.tooltip.summary': (
            'What _bauxite liquor_ leaves once it has settled out its _aluminium hydroxide_: still caustic enough to '
            'dissolve more _bauxite_, and carrying the bauxite\'s _gallium_, which an _Electrolyser_ draws out of it.'),
        'item.esoterra_core.vanadate_liquor_bucket.tooltip.summary': (
            'Water that has leached _roasted vanadium slag_. Stir _ammonium chloride_ into it.'),
        'item.esoterra_core.zinc_liquor_bucket.tooltip.summary': (
            '_Zinc calcine_ dissolved in _sulfuric acid_. Stir _zinc dust_ through a bucket of it to bring down its '
            '_cadmium_ first: the _Electrolyser_ only takes it purified.'),
        'item.esoterra_core.purified_zinc_liquor_bucket.tooltip.summary': (
            'Zinc liquor with its cadmium taken out. An _Electrolyser_ splits it into _zinc ingots_ and the _sulfuric '
            'acid_ back.'),
        'item.esoterra_core.residue_liquor_bucket.tooltip.summary': (
            '_Zinc leach residue_ in _hydrochloric acid_. Boil it in a still at _Warm_: _germanium chloride_ comes over '
            'first, and _indium liquor_ is left.'),
        'item.esoterra_core.germanium_chloride_bucket.tooltip.summary': (
            'A clear liquid that fumes in damp air. Stirred into _water_, it settles out as _germanium oxide_.'),
        'item.esoterra_core.indium_liquor_bucket.tooltip.summary': (
            'What the still leaves of the residue liquor. An _aluminium nugget_ stirred through it brings down '
            '_indium_.'),
        'item.esoterra_core.telluride_liquor_bucket.tooltip.summary': (
            'Telluride frit leached with water, wine-red. _Air_ it, in an open basin or a vat with oxygen, and '
            '_tellurium_ settles out.'),
        # the selenium dioxide cloud
        'entity.esoterra_core.selenium_dioxide_cloud': 'Selenium Dioxide',
    }
    for metal in METALS:
        text[f'block.esoterra_core.rough_{metal}.tooltip.summary'] = (
            f'Molten {metal} that _set where it spilled_. Mine it for the {metal} back: an ingot for every _90 mB_ in '
            'it, the rest as nuggets.')
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
