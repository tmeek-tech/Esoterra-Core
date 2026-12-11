"""
The rare earths (0.129.0), the eighth stage of the goal of collecting every element (design/periodic-table.md, stage 8),
on the picks of cards 70 to 78 (project memory, element-goal-stage-8): scandium, yttrium, the lanthanides but
promethium, zirconium, hafnium, niobium, tantalum and thorium, parted by a bank of separation cells.

  heavy sand  (card 70) the heavy grains that settle with stream tin, dug out of a sand or gravel stream tin ore, one
              in five, more with Fortune, or crushed out of it with the cassiterite (gen_ores). Power Grid's
              Electromagnet pulls its weakly magnetic grains off a depot or belt: honey-brown monazite and
              yellow-brown xenotime; what it leaves is zircon. Black columbite comes up with stream tin by itself, as
              its bismuth and wolframite do (the Electromagnet shows no more than three results)
  the bank    (cards 71 to 74) steel cells set end to end, up to 32 in a row, a Mechanical Mixer over each
              (rareearths/SeparationCellBlock): a liquor poured in at one end is parted element by element along the
              row, each coming out at its own cell, the most readily taken by the solvent first. The solvent is
              naphthenic acid in kerosene: the column's warm kerosene washed with caustic soda gives up its naphthenic
              acids as a soap, sulfuric acid frees the acid, and kerosene thins it, as plants in China have parted
              yttrium with it since the 1970s. It stays in the cells, a millibucket lost for each bucket of liquor run
  monazite    cracked in caustic soda, heated, and taken up in hydrochloric acid, which leaves thorium's hydroxide
              behind now and then; bleach raises cerium to its higher charge, and it falls out as ceric hydroxide, the
              one rare earth no bank is needed for. The bank parts the rest in 12 cells: gadolinium, samarium,
              neodymium, praseodymium four cells on (the hardest pair), and lanthanum last
  xenotime    tougher: fused with caustic soda at Blazing, taken up in sulfuric acid with zinc dust, which brings
              europium down to its lower charge, so it falls out as the sulfate. The bank parts the rest in 24 cells,
              the heaviest first: lutetium, ytterbium, thulium, erbium, holmium, dysprosium, terbium, gadolinium, and
              yttrium last, as naphthenic acid takes it least of all
  the forms   (card 75) each element liquor boils dry to its oxide, or hydrofluoric acid brings down its fluoride.
              Lanthanum, cerium, praseodymium and neodymium are cast from the Electrolyser's melt of their oxides, as
              neodymium for magnets still is; samarium, europium, thulium and ytterbium boil out of a Blazing basin of
              their oxide and lanthanum and set as crystals on a coil condenser; the rest, with thorium, are fluorides
              taken to their metal by calcium in a Thermite Crucible, a button each, leaving fluorite
  zirconium   zircon in briquettes with coke and pitch, chlorinated Blazing in a Steel Furnace as rutile is, and the
              tetrachloride taken to a sponge by molten magnesium in a vat (the Kroll process); the Arc Furnace melts
              it into ingots. Its tetrachloride in water is a liquor whose few parts of hafnium the bank takes out at
              its fifth cell; hafnia, boiled out of that, goes the same way to hafnium
  niobium,    columbite in hydrofluoric acid, heated: the bank takes tantalum out first and niobium two cells on.
  tantalum    Niobium's oxide and aluminium make a thermite; tantalum's liquor with potash brings down its fluoride
              salt, which molten sodium takes to a powder, pressed and sintered into a bar as tungsten is
  scandium    red mud, the Bayer process's leftover, taken up in hydrochloric acid: the bank finds its trace of
              scandium at the second cell
  thorium     (card 78) radioactive in its tooltip only, until stage 9's radiation

The uses card 76 picked (magnets, superconducting cable, gas mantles) are 0.130.0's. This file writes the models,
recipes, tags, loot, Ponder structure and text, and draws the ingots, nuggets, briquettes and sponges; the cell's steel,
the blocks, buttons, crystals and bars are art_rare_earths.py's, the minerals, salts, oxides, fluorides and charges
gen_chem_items.py's, the heavy sand in the stream tin's loot gen_ores', the liquors gen_fluids', the cast metals
gen_molten's. gen_assets.py calls run() after gen_pegmatites, passing itself.
"""
import gen_car_items
import gen_chem_items
import gen_decor as D
import gen_ingredient_items

G = None  # gen_assets, set by run()

CAST = ['lanthanum', 'cerium', 'praseodymium', 'neodymium']
DISTILLED = ['samarium', 'europium', 'thulium', 'ytterbium']
CALCIUM_REDUCED = ['gadolinium', 'terbium', 'dysprosium', 'holmium', 'erbium', 'lutetium', 'yttrium', 'scandium',
                   'thorium']
KROLL = ['zirconium', 'hafnium']
# the oxides an element liquor boils dry to: the cast metals' (cerium's ceria comes another way) and the distilled ones'
BOILED = ['lanthanum', 'praseodymium', 'neodymium', 'samarium', 'thulium', 'ytterbium']
OXIDES = BOILED + ['europium']

# nine shades, darkest first, for Create's drawing of ingots and nuggets: each metal's darkest and lightest, between
# them lithium's spread (gen_pegmatites)
_SPREAD = [0, .157, .327, .49, .627, .739, .83, .915, 1]
_ENDS = {
    'lanthanum': ((0x5C, 0x5B, 0x58), (0xF4, 0xF3, 0xEF)),     # a soft silver, faintly warm
    'cerium': ((0x58, 0x55, 0x50), (0xEA, 0xE7, 0xE0)),        # iron-grey, as it tarnishes
    'praseodymium': ((0x5A, 0x5D, 0x56), (0xF0, 0xF3, 0xEA)),  # silver going faintly green
    'neodymium': ((0x5C, 0x5A, 0x62), (0xF3, 0xF1, 0xF6)),     # bright silver, the faintest violet
    'zirconium': ((0x5C, 0x5F, 0x64), (0xF4, 0xF6, 0xF8)),     # a clean, cool silver
    'hafnium': ((0x4E, 0x51, 0x56), (0xE2, 0xE5, 0xE8)),       # a darker steel grey
}
SHADES = {metal: [tuple(round(d + (l - d) * t) for d, l in zip(dark, light)) for t in _SPREAD]
          for metal, (dark, light) in _ENDS.items()}
CREATE_SHAPED = [(f'{metal}_{shape}', metal, shape) for metal in CAST + KROLL for shape in ('ingot', 'nugget')]

# the minerals, salts, oxides, fluorides and charges, drawn as the chemicals' items are (gen_chem_items)
DRAWN = (['heavy_sand', 'zircon', 'monazite', 'xenotime', 'columbite', 'cracked_monazite', 'cracked_xenotime',
          'thorium_hydroxide', 'ceric_hydroxide', 'europium_sulfate', 'ceria']
         + [f'{e}_oxide' for e in OXIDES] + ['niobium_oxide', 'hafnia']
         + [f'{e}_fluoride' for e in CALCIUM_REDUCED] + [f'{e}_charge' for e in CALCIUM_REDUCED]
         + ['niobium_thermite', 'potassium_tantalum_fluoride', 'tantalum_powder'])
# drawn by hand (art_rare_earths)
HAND = ([f'{e}_button' for e in CALCIUM_REDUCED] + ['niobium_button'] + [f'{e}_crystal' for e in DISTILLED]
        + ['pressed_tantalum_bar', 'tantalum_bar'])
# drawn here, in rutile's briquette and titanium's sponge (gen_ingredient_items): zircon's briquette flecked with its
# pale honey sand, hafnia's with white; zirconium's sponge a lighter, cooler grey than titanium's, hafnium's darker
_BRIQUETTE_ROWS, _BRIQUETTE = gen_ingredient_items.ART['rutile_briquette']
_SPONGE_ROWS, _ = gen_ingredient_items.ART['titanium_sponge']
ART = {
    'zirconium_briquette': (_BRIQUETTE_ROWS, dict(_BRIQUETTE, G='#E0C8A0', g='#BCA27C', q='#8C785A')),
    'hafnium_briquette': (_BRIQUETTE_ROWS, dict(_BRIQUETTE, G='#EEEEEA', g='#CACAC4', q='#9A9A94')),
    'zirconium_sponge': (_SPONGE_ROWS, {'O': '#3C3E41', '8': '#F2F3F4', '7': '#D9DBDE', '6': '#BEC1C5',
                                        '5': '#A4A7AC', '4': '#8B8E93', '3': '#75787D', '2': '#626569',
                                        '1': '#525559'}),
    'hafnium_sponge': (_SPONGE_ROWS, {'O': '#36383B', '8': '#E2E3E5', '7': '#C6C8CB', '6': '#ABAEB2', '5': '#919498',
                                      '4': '#797C80', '3': '#64676B', '2': '#535659', '1': '#45484B'}),
}

# ---- the chemistry, in mB
# acid or caustic soda a batch of a mineral takes, and the liquor it gives
LEACH = 250
# liquor a pass of the bank takes (SeparatingRecipe), and an element liquor's worth of one oxide, fluoride or button
PASS, PER_ITEM = 250, 100
# hydrofluoric acid that brings down a fluoride
HF = 50
# the bank's passes, as (liquor, [(element liquor, mB a pass, cells between its outlet and the one before)]): each
# liquor's elements in the order they leave it, the one most readily taken by the solvent first. Neighbours along the
# table need two cells between their outlets, praseodymium and neodymium (the famous pair) and zirconium and hafnium
# four, elements two apart one (card 74's pick)
BANK = {
    'light_rare_earth_liquor': [('gadolinium', 20, 0), ('samarium', 30, 1), ('neodymium', 75, 1),
                                ('praseodymium', 35, 4), ('lanthanum', 90, 1)],
    'heavy_rare_earth_liquor': [('lutetium', 11, 0), ('ytterbium', 25, 2), ('thulium', 12, 2), ('erbium', 25, 2),
                                ('holmium', 15, 2), ('dysprosium', 30, 2), ('terbium', 12, 2), ('gadolinium', 20, 2),
                                ('yttrium', 100, 1)],
    'zirconium_liquor': [('hafnium', 25, 4)],
    'columbite_liquor': [('tantalum', 60, 0), ('niobium', 190, 1)],
    'red_mud_liquor': [('scandium', 25, 1)],
}
# the Kroll process: tetrachloride a briquette gives, and the molten magnesium that takes it to a sponge
TETRACHLORIDE, MAGNESIUM = 100, 100
# the Electrolyser's charge for an oxide's melt, and the metal it gives: an ingot
CHARGE, INGOT = 600, 90
# the Sintering Clamp: tantalum melts at 3,017 C, a little under tungsten
SINTERING = (100000, 2000)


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
    for name, metal, shape in CREATE_SHAPED:
        item_png(G.create_item_texture(shape, SHADES[metal]), name)
    for name, art in ART.items():
        item_png(gen_car_items.texture(name, art), name)


def items():
    """Every plain item this file adds."""
    return DRAWN + HAND + list(ART) + [name for name, _, _ in CREATE_SHAPED]


def blocks():
    """The metal blocks: the cast metals' and the Kroll metals'."""
    return [f'{metal}_block' for metal in CAST + KROLL]


# ------------------------------------------------------------------------------------------------ models

def cell_model(negative, positive):
    """
    A separation cell along x: its floor, two long walls, and at each end a wall, or where a cell joins it a weir half
    a cell's height and a pixel thick (with the next cell's, two). Faces where two cells meet are left out.
    """
    side, inside, top, bottom = (f'#{t}' for t in ('side', 'inside', 'top', 'bottom'))

    def faces(**named):
        return {face: dict(texture=tex, **({'cullface': cull} if cull else {})) for face, (tex, cull) in named.items()}

    west = {} if negative else {'west': (side, 'west')}
    east = {} if positive else {'east': (side, 'east')}
    elements = [
        {'from': [0, 0, 0], 'to': [16, 2, 16],
         'faces': faces(down=(bottom, 'down'), up=(inside, None), north=(side, 'north'), south=(side, 'south'),
                        **west, **east)},
        {'from': [0, 2, 0], 'to': [16, 16, 2],
         'faces': faces(north=(side, 'north'), south=(inside, None), up=(top, 'up'), **west, **east)},
        {'from': [0, 2, 14], 'to': [16, 16, 16],
         'faces': faces(south=(side, 'south'), north=(inside, None), up=(top, 'up'), **west, **east)},
    ]
    if negative:
        elements.append({'from': [0, 2, 2], 'to': [1, 12, 14], 'faces': faces(east=(inside, None), up=(top, None))})
    else:
        elements.append({'from': [0, 2, 2], 'to': [2, 16, 14],
                         'faces': faces(west=(side, 'west'), east=(inside, None), up=(top, 'up'))})
    if positive:
        elements.append({'from': [15, 2, 2], 'to': [16, 12, 14], 'faces': faces(west=(inside, None), up=(top, None))})
    else:
        elements.append({'from': [14, 2, 2], 'to': [16, 16, 14],
                         'faces': faces(east=(side, 'east'), west=(inside, None), up=(top, 'up'))})
    return {'parent': 'minecraft:block/block',
            'textures': {t: f'esoterra_core:block/separation_cell_{t}' for t in ('side', 'inside', 'top', 'bottom')}
            | {'particle': 'esoterra_core:block/separation_cell_side'},
            'elements': elements}


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for name in blocks():
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    variants = {}
    for negative in (False, True):
        for positive in (False, True):
            suffix = ('_negative' if negative else '') + ('_positive' if positive else '')
            D.model('separation_cell' + suffix, cell_model(negative, positive))
            for axis, turn in (('x', 0), ('z', 90)):
                variant = {'model': f'esoterra_core:block/separation_cell{suffix}'}
                if turn:
                    variant['y'] = turn
                variants[f'axis={axis},negative={str(negative).lower()},positive={str(positive).lower()}'] = variant
    D.states('separation_cell', {'variants': variants})
    D.item_model('separation_cell', {'parent': 'esoterra_core:block/separation_cell'})


def loot():
    for name in blocks() + ['separation_cell']:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    for metal in CAST + KROLL:
        D.add_tag('forge', 'items', f'ingots/{metal}', m([f'{metal}_ingot']))
        D.add_tag('forge', 'items', f'nuggets/{metal}', m([f'{metal}_nugget']))
        for kind in ('items', 'blocks'):
            D.add_tag('forge', kind, f'storage_blocks/{metal}', m([f'{metal}_block']))
    D.add_tag('forge', 'items', 'ingots', m([f'{metal}_ingot' for metal in CAST + KROLL]))
    D.add_tag('forge', 'items', 'nuggets', m([f'{metal}_nugget' for metal in CAST + KROLL]))
    for kind in ('items', 'blocks'):
        D.add_tag('forge', kind, 'storage_blocks', m(blocks()))
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', m(blocks() + ['separation_cell']))
    # zirconium and hafnium are hard metals, mined as titanium's and nickel's blocks are; the cast rare earths are soft
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', m([f'{metal}_block' for metal in KROLL]))
    D.add_tag('forge', 'items', 'dusts/tantalum', m(['tantalum_powder']))
    D.add_tag('forge', 'items', 'rods/tantalum', m(['tantalum_bar']))
    # the four distilled metals go off as a vapour (lab/Sublimation), a metal's grey one
    D.add_tag('esoterra_core', 'items', 'sublimes', m([f'{e}_crystal' for e in DISTILLED]))
    D.add_tag('esoterra_core', 'items', 'metal_vapour', m([f'{e}_crystal' for e in DISTILLED]))


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    vat = lambda name, ingredients, results, time=100: G.recipe(f'vat_mixing/{name}', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': time, 'ingredients': ingredients, 'results': results})
    boiling = lambda name, liquor, result: G.recipe(f'boiling/{name}', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [fluid(liquor, PER_ITEM)], 'results': [item(f'esoterra_core:{result}')]})
    thermite = lambda name, charge, results: G.recipe(f'thermite/{name}', {
        'type': 'esoterra_core:thermite', 'processingTime': 100, 'ingredients': [item(f'esoterra_core:{charge}')],
        'results': results})

    # ---- the heavy sand: the Electromagnet pulls its weakly magnetic grains apart and leaves the zircon (card 70)
    G.recipe('magnetization/heavy_sand', {
        'type': 'powergrid:magnetization', 'ingredients': [item('esoterra_core:heavy_sand')],
        'results': [item('esoterra_core:zircon'), {'item': 'esoterra_core:monazite', 'chance': 0.5},
                    {'item': 'esoterra_core:xenotime', 'chance': 0.35}]})

    # ---- the solvent (card 73): naphthenic acids washed out of the warm kerosene cut with caustic soda as their soap
    # (RCOOH + NaOH -> RCOONa + H2O), freed by sulfuric acid, and thinned in kerosene to a tenth
    mixing('naphthenic_soap', [fluid('hot_kerosene', 500), fluid('caustic_soda', 100)],
           [fluid('kerosene', 450), fluid('naphthenic_soap', 100)])
    mixing('naphthenic_acid', [fluid('naphthenic_soap', 100), fluid('sulfuric_acid', 50)],
           [fluid('naphthenic_acid', 50)])
    mixing('extractant', [fluid('naphthenic_acid', 50), fluid('kerosene', 450)], [fluid('extractant', 500)])
    G.recipe('crafting/separation_cell', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['S S', 'S S', 'SSS'],
        'key': {'S': {'tag': 'forge:plates/steel'}}, 'result': item('esoterra_core:separation_cell', 2)})

    # ---- monazite: cracked in hot caustic soda (its phosphate washed out as sodium phosphate, the rare earths and
    # thorium left as hydroxides), taken up in hydrochloric acid, which leaves thorium's hydroxide behind; bleach
    # raises cerium to Ce4+, and it falls out yellow as ceric hydroxide
    mixing('cracked_monazite', [item('esoterra_core:monazite'), fluid('caustic_soda', LEACH)],
           [item('esoterra_core:cracked_monazite')], heat='heated')
    mixing('monazite_liquor', [item('esoterra_core:cracked_monazite'), fluid('hydrochloric_acid', LEACH)],
           [fluid('monazite_liquor', LEACH), {'item': 'esoterra_core:thorium_hydroxide', 'chance': 0.25}])
    mixing('light_rare_earth_liquor', [fluid('monazite_liquor', LEACH), fluid('bleach', 100)],
           [fluid('light_rare_earth_liquor', LEACH), item('esoterra_core:ceric_hydroxide')])
    G.firing('ceria', item('esoterra_core:ceric_hydroxide'), 'esoterra_core:ceria', 'hot', 200)

    # ---- xenotime: fused with caustic soda at Blazing, taken up in sulfuric acid with zinc dust, which brings
    # europium down to Eu2+, whose sulfate is the one that won't dissolve; fired Searing, it gives up sulfur trioxide
    mixing('cracked_xenotime', [item('esoterra_core:xenotime'), fluid('caustic_soda', LEACH)],
           [item('esoterra_core:cracked_xenotime')], heat='superheated')
    mixing('heavy_rare_earth_liquor', [item('esoterra_core:cracked_xenotime'), item('esoterra_core:zinc_dust'),
                                       fluid('sulfuric_acid', LEACH)],
           [fluid('heavy_rare_earth_liquor', LEACH), {'item': 'esoterra_core:europium_sulfate', 'chance': 0.25}])
    G.firing('europium_oxide', item('esoterra_core:europium_sulfate'), 'esoterra_core:europium_oxide', 'searing', 200,
             byproduct=('esoterra_core:sulfur_trioxide', 50))

    # ---- zircon: briquetted and chlorinated as rutile is (ZrO2 + 2 C + 2 Cl2 -> ZrCl4 + 2 CO), the tetrachloride
    # taken to a sponge by magnesium (ZrCl4 + 2 Mg -> Zr + 2 MgCl2), whose chloride the Electrolyser splits again; in
    # water, the tetrachloride is a liquor of zirconyl chloride, with hafnium's few parts in it
    for metal, ore in (('zirconium', 'zircon'), ('hafnium', 'hafnia')):
        G.recipe(f'compacting/{metal}_briquette', {
            'type': 'create:compacting',
            'ingredients': [item(f'esoterra_core:{ore}'), {'tag': 'esoterra_core:coke'}, fluid('pitch', 50)],
            'results': [item(f'esoterra_core:{metal}_briquette')]})
        G.recipe(f'steel_furnace/{metal}_tetrachloride', {
            'type': 'esoterra_core:steel_furnace', 'heat': 'blazing', 'processingTime': 100, 'catalyst_lasts': 200,
            'ingredients': [item(f'esoterra_core:{metal}_briquette'), fluid('chlorine', 200)],
            'results': [fluid(f'{metal}_tetrachloride', TETRACHLORIDE)]})
        vat(f'{metal}_sponge', [fluid(f'{metal}_tetrachloride', TETRACHLORIDE), fluid('molten_magnesium', MAGNESIUM)],
            [item(f'esoterra_core:{metal}_sponge'), fluid('molten_magnesium_chloride', MAGNESIUM)])
        G.recipe(f'arc_furnace/{metal}_ingot', {
            'type': 'esoterra_core:arc_furnace', 'energy': 16000,
            'ingredients': [item(f'esoterra_core:{metal}_sponge')], 'results': [item(f'esoterra_core:{metal}_ingot')]})
    vat('zirconium_liquor', [fluid('zirconium_tetrachloride', TETRACHLORIDE), water(LEACH)],
        [fluid('zirconium_liquor', LEACH)])

    # ---- columbite in hot hydrofluoric acid; red mud in hydrochloric acid
    mixing('columbite_liquor', [item('esoterra_core:columbite'), fluid('hydrofluoric_acid', LEACH)],
           [fluid('columbite_liquor', LEACH)], heat='heated')
    mixing('red_mud_liquor', [item('esoterra_core:red_mud'), fluid('hydrochloric_acid', LEACH)],
           [fluid('red_mud_liquor', LEACH)])

    # ---- the bank (cards 71 and 74)
    for liquor, results in BANK.items():
        G.recipe(f'separating/{liquor}', {
            'type': 'esoterra_core:separating', 'ingredients': [fluid(liquor, PASS)],
            'results': [fluid(f'{element}_liquor', amount) for element, amount, _ in results],
            'gaps': [gap for _, _, gap in results]})

    # ---- the element liquors: boiled dry to oxides, or their fluorides brought down by hydrofluoric acid
    for element in BOILED:
        boiling(f'{element}_oxide', f'{element}_liquor', f'{element}_oxide')
    boiling('niobium_oxide', 'niobium_liquor', 'niobium_oxide')
    boiling('hafnia', 'hafnium_liquor', 'hafnia')
    for element in CALCIUM_REDUCED:
        if element == 'thorium':
            mixing('thorium_fluoride', [item('esoterra_core:thorium_hydroxide'), fluid('hydrofluoric_acid', HF)],
                   [item('esoterra_core:thorium_fluoride')])
        else:
            mixing(f'{element}_fluoride', [fluid(f'{element}_liquor', PER_ITEM), fluid('hydrofluoric_acid', HF)],
                   [item(f'esoterra_core:{element}_fluoride')])

    # ---- the forms (card 75). The cast metals: the oxide's melt split by the Electrolyser
    for metal in CAST:
        oxide = 'ceria' if metal == 'cerium' else f'{metal}_oxide'
        G.recipe(f'electrolysis/{metal}', {
            'type': 'esoterra_core:electrolysis', 'charge': CHARGE, 'ingredients': [item(f'esoterra_core:{oxide}')],
            'results': [fluid(f'molten_{metal}', INGOT)]})
    for metal in CAST + KROLL:
        G.recipe(f'{metal}_block', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
            'key': {'I': {'tag': f'forge:ingots/{metal}'}}, 'result': item(f'esoterra_core:{metal}_block')})
        G.recipe(f'{metal}_ingot_from_block', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_block')], 'result': item(f'esoterra_core:{metal}_ingot', 9)})
        G.recipe(f'{metal}_ingot_from_nuggets', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
            'key': {'N': {'tag': f'forge:nuggets/{metal}'}}, 'result': item(f'esoterra_core:{metal}_ingot')})
        G.recipe(f'{metal}_nugget', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': f'forge:ingots/{metal}'}],
            'result': item(f'esoterra_core:{metal}_nugget', 9)})
    # the distilled metals: the oxide and lanthanum in a Blazing basin (Sm2O3 + 2 La -> La2O3 + 2 Sm), the metal boiled
    # off as a vapour that only a coil condenser sets into crystals (lab/Sublimation)
    for metal in DISTILLED:
        mixing(f'{metal}_crystal', [item(f'esoterra_core:{metal}_oxide'), {'tag': 'forge:ingots/lanthanum'}],
               [item(f'esoterra_core:{metal}_crystal'), item('esoterra_core:lanthanum_oxide')], heat='superheated')
    # the calcium-reduced metals: the fluoride and three nuggets of calcium (2 GdF3 + 3 Ca -> 2 Gd + 3 CaF2), lit in a
    # Thermite Crucible, a button under a slag of fluorite
    for metal in CALCIUM_REDUCED:
        G.recipe(f'crafting/{metal}_charge', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_fluoride')] + [{'tag': 'forge:nuggets/calcium'}] * 3,
            'result': item(f'esoterra_core:{metal}_charge')})
        thermite(metal, f'{metal}_charge', [item(f'esoterra_core:{metal}_button'), item('esoterra_core:fluorite')])
    # niobium: two of the oxide to an aluminium's powder (3 Nb2O5 + 10 Al -> 6 Nb + 5 Al2O3)
    G.recipe('crafting/niobium_thermite', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('esoterra_core:niobium_oxide')] * 2 + [item('esoterra_core:aluminium_powder')],
        'result': item('esoterra_core:niobium_thermite')})
    thermite('niobium', 'niobium_thermite', [item('esoterra_core:niobium_button'), item('esoterra_core:alumina')])
    # tantalum: its liquor with potash brings down K2TaF7, which molten sodium takes to a powder (K2TaF7 + 5 Na -> Ta +
    # 2 KF + 5 NaF), pressed and sintered as tungsten is
    mixing('potassium_tantalum_fluoride', [fluid('tantalum_liquor', PER_ITEM), item('esoterra_core:sylvite')],
           [item('esoterra_core:potassium_tantalum_fluoride')])
    mixing('tantalum_powder', [item('esoterra_core:potassium_tantalum_fluoride'), fluid('molten_sodium', 100)],
           [item('esoterra_core:tantalum_powder'), item('esoterra_core:potassium_fluoride')], heat='heated')
    import gen_hard_metals
    G.recipe('compacting/pressed_tantalum_bar', {
        'type': 'create:compacting',
        'ingredients': [item('esoterra_core:tantalum_powder')] * gen_hard_metals.POWDER_PER_BAR,
        'results': [item('esoterra_core:pressed_tantalum_bar')]})
    G.recipe('sintering/tantalum_bar', {
        'type': 'esoterra_core:sintering', 'energy': SINTERING[0], 'min_power': SINTERING[1],
        'ingredients': [item('esoterra_core:pressed_tantalum_bar')], 'results': [item('esoterra_core:tantalum_bar')]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    separation_cell/intro (SeparationScenes.intro): a bank of five cells along z at (2,1,1..5) on a plate seven
    across, running from the near corner away to the right, clear of the title; a Mechanical Mixer over each at
    (2,3,z), and in front of the first a cogwheel at (2,3,0) on a shaft up from a creative motor on the plate (a mixer
    has no shaft of its own: it meshes as a cog, so the cog turns the whole row), and the plant's lamp post in the right
    corner. The cells are joined, their ends weirs where they meet; the scene fills them.
    """
    b = {}
    G.plate(b, 7, 'plant')
    for z in range(1, 6):
        b[(2, 1, z)] = ('esoterra_core:separation_cell', {'axis': 'z', 'negative': str(z > 1).lower(),
                                                          'positive': str(z < 5).lower()},
                        {'id': ('string', 'esoterra_core:separation_cell'), 'LastKnownPos': G.block_pos_nbt((2, 1, z)),
                         'Length': ('int', 5 if z == 1 else 1),
                         **({} if z == 1 else {'Controller': G.block_pos_nbt((2, 1, 1))})})
        b[(2, 3, z)] = ('create:mechanical_mixer', {})
    b[(2, 1, 0)] = ('create:creative_motor', {'facing': 'up'})
    b[(2, 2, 0)] = ('create:shaft', {'axis': 'y', 'waterlogged': 'false'})
    b[(2, 3, 0)] = ('create:cogwheel', {'axis': 'y', 'waterlogged': 'false'})
    G.lamp_post(b, 0, 6)
    G.save_structure('separation_cell/intro', (7, 5, 7), b)


# ------------------------------------------------------------------------------------------------ text

NAMES = {
    'heavy_sand': 'Heavy Sand', 'zircon': 'Zircon', 'monazite': 'Monazite', 'xenotime': 'Xenotime',
    'columbite': 'Columbite', 'cracked_monazite': 'Cracked Monazite', 'cracked_xenotime': 'Cracked Xenotime',
    'thorium_hydroxide': 'Thorium Hydroxide', 'ceric_hydroxide': 'Ceric Hydroxide',
    'europium_sulfate': 'Europium Sulfate', 'ceria': 'Ceria', 'hafnia': 'Hafnia', 'niobium_oxide': 'Niobium Oxide',
    'niobium_thermite': 'Niobium Thermite', 'potassium_tantalum_fluoride': 'Potassium Tantalum Fluoride',
    'tantalum_powder': 'Tantalum Powder', 'pressed_tantalum_bar': 'Pressed Tantalum Bar', 'tantalum_bar': 'Tantalum Bar',
    'zirconium_briquette': 'Zircon Briquette', 'hafnium_briquette': 'Hafnia Briquette',
    'zirconium_sponge': 'Zirconium Sponge', 'hafnium_sponge': 'Hafnium Sponge', 'niobium_button': 'Niobium Button',
}


def lang():
    title = lambda s: s.replace('_', ' ').title()
    text = {'block.esoterra_core.separation_cell': 'Separation Cell'}
    for name, shown in NAMES.items():
        text[f'item.esoterra_core.{name}'] = shown
    for element in OXIDES:
        text[f'item.esoterra_core.{element}_oxide'] = f'{title(element)} Oxide'
    for element in CALCIUM_REDUCED:
        text[f'item.esoterra_core.{element}_fluoride'] = f'{title(element)} Fluoride'
        text[f'item.esoterra_core.{element}_charge'] = f'{title(element)} Charge'
        text[f'item.esoterra_core.{element}_button'] = f'{title(element)} Button'
    for element in DISTILLED:
        text[f'item.esoterra_core.{element}_crystal'] = f'{title(element)} Crystal'
    for metal in CAST + KROLL:
        text[f'item.esoterra_core.{metal}_ingot'] = f'{title(metal)} Ingot'
        text[f'item.esoterra_core.{metal}_nugget'] = f'{title(metal)} Nugget'
        text[f'block.esoterra_core.{metal}_block'] = f'Block of {title(metal)}'

    tip = lambda name, line, kind='item': text.__setitem__(f'{kind}.esoterra_core.{name}.tooltip.summary', line)
    tip('separation_cell', (
        'A steel trough for parting the rare earths, which are too alike for any one step to tell apart. Set cells end '
        'to end, up to _32_, with a _Mechanical Mixer_ over each; fill them with _extractant_ and pour a _liquor_ in at '
        'one end. Each element comes out at its own cell, counted from that end.'), 'block')
    tip('heavy_sand', (
        'The heavy grains that settle with _stream tin_: mostly zircon, with honey-brown monazite and xenotime. Run it '
        'under an _Electromagnet_ to pull them apart.'))
    tip('zircon', (
        'Zirconium silicate, which no magnet pulls. It is so tough that grains of it have outlasted every rock they '
        'grew in: the oldest bits of Earth yet found are 4.4 billion-year-old zircons.'))
    tip('monazite', (
        'The light rare earths\' phosphate, with a little _thorium_. Crack it in hot _caustic soda_, then take it up in '
        '_hydrochloric acid_.'))
    tip('xenotime', (
        'Yttrium\'s phosphate, carrying the heavy rare earths. Tougher than monazite: crack it in _caustic soda_ at '
        '_Blazing_.'))
    tip('columbite', (
        'Niobium\'s ore, black and heavy, with tantalum in it. It turns up with _stream tin_, as on Nigeria\'s tin '
        'fields, the biggest deposits of it known. Take it up in hot _hydrofluoric acid_.'))
    tip('thorium_hydroxide', (
        'What hydrochloric acid leaves of cracked monazite. _Hydrofluoric acid_ turns it to the fluoride.'))
    tip('ceric_hydroxide', (
        'Cerium, the one rare earth bleach can push to a higher charge, falling out of the liquor on its own. Fire it '
        'into _ceria_.'))
    tip('ceria', (
        'Cerium oxide, the powder glass and lenses are polished with. An _Electrolyser_ melts it down to _cerium_.'))
    tip('europium_sulfate', (
        'Zinc pulls europium down to a lower charge, and then its sulfate won\'t dissolve: the one heavy rare earth '
        'that falls out on its own. Fire it _Searing_.'))
    for element in BOILED:
        tip(f'{element}_oxide', (
            'An _Electrolyser_ melts it down to the metal.' if element in CAST else
            'Stir it with a _lanthanum_ ingot in a _Blazing_ basin: the metal boils off, and only a watered _coil '
            'condenser_ on the basin catches it.'))
    tip('europium_oxide', (
        'Stir it with a _lanthanum_ ingot in a _Blazing_ basin: europium boils off, and only a watered _coil '
        'condenser_ on the basin catches it.'))
    tip('praseodymium_oxide', (
        'Dark brown, though praseodymium\'s salts are green: the name means green twin. An _Electrolyser_ melts it '
        'down to the metal.'))
    for element in CALCIUM_REDUCED:
        tip(f'{element}_fluoride', 'Shapeless craft it with three _calcium nuggets_ for a charge.')
        tip(f'{element}_charge', 'Light it in a _Thermite Crucible_: calcium takes the fluorine, and the metal sinks.')
    tip('niobium_thermite', 'Light it in a _Thermite Crucible_ for a button of _niobium_.')
    tip('potassium_tantalum_fluoride', 'Stir it into _molten sodium_, heated, for _tantalum powder_.')
    tip('tantalum_powder', 'Too refractory to melt: press four into a bar for the _Sintering Clamp_.')
    tip('zirconium_briquette', 'Chlorinate it in a _Steel Furnace_ at _Blazing_, as rutile is.')
    tip('hafnium_briquette', 'Chlorinate it in a _Steel Furnace_ at _Blazing_, as rutile is.')
    tip('zirconium_sponge', 'Melt it in an _Arc Furnace_ for an ingot.')
    tip('hafnium_sponge', 'Melt it in an _Arc Furnace_ for an ingot.')
    tip('zirconium_ingot', (
        'Neutrons pass through zirconium as if it were hardly there, which is why reactor fuel is clad in it. Its twin '
        'hafnium does the opposite.'))
    tip('hafnium_ingot', (
        'Zirconium\'s twin, so alike that it hid in zirconium ores until 1923. It soaks up neutrons, so it makes '
        'reactor control rods.'))
    tip('lanthanum_ingot', (
        'The first of the lanthanides, which take their name from it: lanthanein, to lie hidden. It frees samarium, '
        'europium, thulium and ytterbium from their oxides.'))
    tip('cerium_ingot', (
        'The commonest rare earth, more common than copper. Scratch it and it sparks: the flint in a lighter is cerium '
        'with iron.'))
    tip('praseodymium_ingot', (
        'Neodymium\'s twin: the two were taken for one element, didymium, until 1885, when crystallising its salts '
        'over and over split it in two.'))
    tip('neodymium_ingot', (
        'With iron and boron, it makes the strongest permanent magnets there are.'))
    tip('samarium_crystal', 'Set out of its vapour on a cold coil. Samarium and cobalt make magnets that keep their pull hot.')
    tip('europium_crystal', (
        'The most reactive rare earth: it tarnishes in moments. Its glow is the red on old colour TVs, and the '
        'hidden marks on euro banknotes.'))
    tip('thulium_crystal', 'The scarcest of the rare earths you can keep.')
    tip('ytterbium_crystal', (
        'One of four elements named for Ytterby, a quarry village in Sweden: yttrium, terbium and erbium are the '
        'others.'))
    tip('gadolinium_button', 'Magnetic only below about 20 C: on a cold day, a magnet picks it up.')
    tip('terbium_button', 'Its salts glow green under ultraviolet: the green in fluorescent lamps.')
    tip('dysprosium_button', (
        'From the Greek for hard to get at: parting it from holmium took hundreds of rounds.'))
    tip('holmium_button', 'Named for Holmia, Latin for Stockholm.')
    tip('erbium_button', 'Its salts are rose pink. Erbium in glass fibre boosts the light carrying the internet under the sea.')
    tip('lutetium_button', 'The last lanthanide, the heaviest and hardest, and the dearest of them.')
    tip('yttrium_button', 'The first rare earth ever found, in 1794, in a black rock from Ytterby.')
    tip('scandium_button', (
        'Mendeleev left a gap for it, ekaboron, in 1871. Found eight years later, it fit his guess almost exactly.'))
    tip('thorium_button', (
        'Thorium is _radioactive_, slowly: half of it is still here after 14 billion years. It may yet fuel reactors.'))
    text['item.esoterra_core.thorium_button.tooltip.condition1'] = 'Radioactive'
    text['item.esoterra_core.thorium_button.tooltip.behaviour1'] = (
        'Harmless in a pocket for now. Stage 9\'s _Geiger counter_ will hear it.')
    tip('niobium_button', (
        'Named for Niobe, daughter of Tantalus, as it was found beside tantalum. Alloyed with titanium, it makes the '
        'superconducting magnets in MRI scanners.'))
    tip('tantalum_bar', (
        'Named for Tantalus, who stood in water he could never drink: tantalum sits in acid and takes none of it up.'))
    tip('pressed_tantalum_bar', 'Clamp it in a _Sintering Clamp_ to weld its grains into one.')
    for liquor, line in (
            ('light_rare_earth_liquor', 'Pour it into an end of a bank of _separation cells_ at least _12_ long.'),
            ('heavy_rare_earth_liquor', 'Pour it into an end of a bank of _separation cells_ at least _24_ long.'),
            ('zirconium_liquor', 'A bank of _5_ separation cells takes out its _hafnium_.'),
            ('columbite_liquor', 'A bank of _3_ separation cells parts its _tantalum_ and _niobium_.'),
            ('red_mud_liquor', 'A bank of _2_ separation cells finds its trace of _scandium_.'),
            ('monazite_liquor', 'Stir in _bleach_ to take out the cerium first.'),
            ('extractant', 'Fill _separation cells_ with it: it floats on the liquor and takes the rare earths in.'),
            ('naphthenic_soap', 'Sour it with _sulfuric acid_ for _naphthenic acid_.'),
            ('naphthenic_acid', 'Thin it in _kerosene_ for the separation bank\'s _extractant_.')):
        text[f'item.esoterra_core.{liquor}_bucket.tooltip.summary'] = line

    goggles = 'esoterra_core.goggles.separation_cell'
    text.update({
        f'{goggles}.alone': 'A single cell',
        f'{goggles}.bank': 'A bank of %s cells',
        f'{goggles}.idle': 'Idle: no liquor',
        f'{goggles}.unknown': 'Nothing to part in %s',
        f'{goggles}.waiting': 'Waiting for liquor: %s mB a pass',
        f'{goggles}.no_mixer': 'A cell has no turning mixer over it',
        f'{goggles}.no_mixers': '%s cells have no turning mixer over them',
        f'{goggles}.no_solvent': 'Cell %s needs more extractant',
        f'{goggles}.outlet_full': 'Cell %s\'s outlet is full',
        f'{goggles}.running': 'Parting %s',
        f'{goggles}.liquor': 'Liquor: %s / %s mB of %s',
        f'{goggles}.cell': 'Cell %s from the liquor end',
        f'{goggles}.solvent': 'Extractant: %s / %s mB',
        f'{goggles}.outlet_for': 'Outlet for %s',
        f'{goggles}.outlet': 'Outlet: %s / %s mB of %s',
        f'{goggles}.lost': 'Lost with the spent liquor: %s',
        f'{goggles}.lost_cells': 'A bank of %s cells parts them all',
        'esoterra_core.jei.separating': 'Separation Bank',
        'esoterra_core.jei.separating.cells': '%s cells',
        'esoterra_core.jei.separating.pass': '%s mB a pass',
        'esoterra_core.jei.separating.cell': 'Cell %s',
        'esoterra_core.jei.separating.outlet': 'Out at cell %s from the liquor end',
        'esoterra_core.jei.separating.mixers': 'A turning Mechanical Mixer over every cell, and extractant in each',
    })
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
