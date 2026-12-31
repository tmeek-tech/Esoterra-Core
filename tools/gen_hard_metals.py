"""
The hard metals (0.127.0), the sixth stage of the goal of collecting every element (design/periodic-table.md, stage 6),
on the picks of cards 52 to 59 (project memory, element-goal-stage-6): fluorine, chromium, manganese, cobalt, nickel,
molybdenum, tungsten and rhenium, the metals that harden steel and stand heat, and the two things card 6's table has
them for, heaters that go hotter than iron wire and vessels that hold fluorine.

  chromium    chromite, black grains in seams through the deep layered rock (ores/Formation CHROMITE), roasted with
              soda ash in a heated basin into yellow sodium chromate; sulfur turns that to green chromium oxide, and
              thermite frees the metal as a button (the Thermite Crucible, gen_refinery)
  manganese   nodules lying on the deep ocean floors (card 58; ManganeseNoduleFeature), leached in sulfuric acid; soda
  cobalt      ash brings the manganese down as its pink carbonate, fired Hot to its oxide and freed by thermite. One
              nodule in four leaves a cobalt residue, as crude nickel's carbonyl does: leached, brought down as its
              carbonate, fired to its oxide, and reduced by hydrogen in a Steel Furnace at Hot
  nickel      pentlandite, bronze pods at the foot of the same rock (Formation PENTLANDITE), roasted Hot (giving off
              sulfur dioxide), reduced to crude nickel by hydrogen at Hot, and carried off as nickel carbonyl by carbon
              monoxide in a vat (the Mond process, card 53): the iron and copper stay behind, the cobalt as a residue.
              Piped into a Steel Furnace at Warm over a pellet (an iron nugget will seed the first), the carbonyl lays
              its nickel down as another, giving its carbon monoxide back. Carbon monoxide is carbon dioxide run over
              coke at Searing. Escaping carbonyl is a slow, hard poison (card 54; NickelCarbonylCloud). Pellets melt
              Blazing and cast as ingots, nuggets and blocks (card 57); four of nickel to one button of chromium, melted
              together, is nichrome
  molybdenum  molybdenite, leaves out of crystal pockets (gen_pockets), roasted Hot into pale
  rhenium     molybdenum oxide; its rhenium goes off in the fumes, which a vat scrubs with water into rhenium liquor,
              and ammonium chloride brings that down as ammonium perrhenate. Hydrogen reduces the oxide to powder at
              Blazing and the perrhenate at Searing
  tungsten    wolframite, black blades out of crystal pockets, fused with soda ash; hydrochloric acid brings down the
              yellow oxide, and hydrogen at Blazing reduces it to powder. Its powder and molybdenum's are pressed into
              bars, and the bars sintered by current in a Sintering Clamp (card 56; SinteringClampBlockEntity)
  fluorine    potassium fluoride (molten potassium and hydrofluoric acid) stirred into more acid in a vat makes the
              bifluoride melt, which an Electrolyser on a nickel vat splits: fluorine at one electrode, hydrogen at the
              other. Fluorine eats every pipe, pump and tank but nickel's (card 55): nickel makes all three, and a
              Nickel Cylinder holds a sealed 100 mB of it

  heaters     (card 52) Power Grid's iron-wound heaters give Hot at most (BasinHeaterBlockEntityMixin, HeaterWire); a
              Nichrome Heater, nichrome wound on a fire brick, holds Searing in plain air; a Tungsten Heater goes on to
              Blazing, superheating a basin, with argon piped into it, and burns out without

This file writes their models, recipes, tags, loot, worldgen, Ponder structures and text; the buttons', pellets',
bars', filament's, cylinders', heaters', clamp's and nodules' textures are art_hard_metals.py's, the minerals', salts'
and powders' gen_chem_items.py's, the ores' gen_ores', the liquors and gases gen_fluids'. gen_assets.py calls run()
after gen_platinum, passing itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

# nine shades each, darkest first, for Create's drawing of ingots, nuggets and sheets: nickel a faintly warm silver,
# nichrome a plainer grey a little darker
SHADES = {
    'nickel': [(0x58, 0x54, 0x4C), (0x74, 0x70, 0x66), (0x92, 0x8D, 0x82), (0xAE, 0xA9, 0x9D), (0xC6, 0xC1, 0xB5),
               (0xD8, 0xD4, 0xC9), (0xE6, 0xE2, 0xD8), (0xF1, 0xEE, 0xE6), (0xFA, 0xF8, 0xF3)],
    'nichrome': [(0x50, 0x50, 0x4E), (0x6A, 0x69, 0x66), (0x86, 0x84, 0x80), (0xA0, 0x9E, 0x99), (0xB8, 0xB5, 0xAF),
                 (0xCA, 0xC7, 0xC1), (0xD8, 0xD6, 0xD0), (0xE6, 0xE4, 0xDF), (0xF2, 0xF1, 0xED)],
}
CREATE_SHAPED = [('nickel_ingot', 'nickel', 'ingot'), ('nickel_nugget', 'nickel', 'nugget'),
                 ('nickel_sheet', 'nickel', 'sheet'), ('nichrome_ingot', 'nichrome', 'ingot')]
# the minerals, salts, oxides and powders, drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['chromite', 'pentlandite', 'molybdenite', 'wolframite', 'sodium_chromate', 'chromium_oxide',
         'chromium_thermite', 'manganese_carbonate', 'manganese_oxide', 'manganese_thermite', 'cobalt_residue',
         'cobalt_carbonate', 'cobalt_oxide', 'cobalt_powder', 'nickel_calcine', 'crude_nickel', 'molybdenum_oxide',
         'molybdenum_powder', 'ammonium_perrhenate', 'rhenium_powder', 'sodium_tungstate', 'tungsten_oxide',
         'tungsten_powder', 'potassium_fluoride']
# drawn by hand (art_hard_metals)
HAND = ['chromium_button', 'manganese_button', 'nickel_pellet', 'nichrome_wire', 'nichrome_coil',
        'pressed_molybdenum_bar', 'molybdenum_bar', 'pressed_tungsten_bar', 'tungsten_bar', 'tungsten_filament',
        'nickel_cylinder', 'fluorine_cylinder']

# hydrogen run over a salt or oxide in a Steel Furnace for each powder
HYDROGEN = 100
# carbon monoxide a batch of crude nickel takes up in the vat, and the carbonyl it makes: Ni + 4 CO -> Ni(CO)4
CARBONYL_CO, CARBONYL = 400, 100
# carbon dioxide run over coke for carbon monoxide (CO2 + C -> 2 CO), and how much a coke lasts
BOUDOUARD_CO2, COKE_LASTS = 100, 1000
# a seed pellet lasts this much carbonyl laid down on it before another takes its place: hundreds of pellets
SEED_LASTS = 64000
# powder pressed into a bar
POWDER_PER_BAR = 4
# the sintering: joules a bar takes, and the least power that keeps it heating faster than it cools
SINTERING = {'molybdenum': (60000, 1000), 'tungsten': (120000, 2000)}
# nickel's tanks and fluorine: fluorine a Nickel Cylinder holds
CYLINDER = 100
# the bifluoride melt a batch of fluorine wears away: the current splits the acid in it, and the melt stays for the next
MELT_WEAR = 5

# ---- the Sintering Clamp (SinteringClampBlock), facing north, the bar across it along x: a steel bed, a copper jaw
# at each end, a terminal on each jaw's top, and the bar gripped between them
BED = ([0, 0, 2], [16, 3, 14])
JAWS = [([1, 3, 4], [5, 10, 12]), ([11, 3, 4], [15, 10, 12])]
COLLARS = [([2, 10, 7], [4, 12, 9]), ([12, 10, 7], [14, 12, 9])]
STUDS = [([2.5, 12, 7.5], [3.5, 13, 8.5]), ([12.5, 12, 7.5], [13.5, 13, 8.5])]
BAR = ([4, 6, 7], [12, 8, 9])
TURNS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
SIDES = ('north', 'south', 'east', 'west')

# ---- the manganese nodules (ManganeseNoduleBlock.LUMPS): each lump x, z, side and height in pixels, for 1, 2 and 3
LUMPS = {1: [(5, 5, 6, 4)], 2: [(3, 4, 5, 4), (9, 8, 4, 3)], 3: [(2, 3, 5, 4), (9, 4, 4, 3), (5, 10, 4, 3)]}
# nodules a chunk: columns tried, each finding a deep enough sea floor or nothing (ManganeseNoduleFeature)
NODULE_TRIES = 6

HEAT_LEVELS = ('none', 'smouldering', 'fading', 'kindled', 'seething')


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    worldgen()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for name in DRAWN:
        item_png(gen_chem_items.texture(name), name)
    for name, metal, shape in CREATE_SHAPED:
        item_png(G.create_item_texture(shape, SHADES[metal]), name)
    # the rest are drawn by hand (art_hard_metals)


def items():
    """Every plain item this file adds."""
    return DRAWN + HAND + [name for name, _, _ in CREATE_SHAPED]


# ------------------------------------------------------------------------------------------------ models

def face(tex, uv, cull=None):
    f = {'texture': tex, 'uv': uv}
    if cull:
        f['cullface'] = cull
    return f


def placed(frm, to, tex, faces, cull=()):
    """A box with the faces named, each given the UVs it would take where the box stands in its block."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    uv = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
          'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0],
          'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    return {'from': list(frm), 'to': list(to),
            'faces': {f: face(tex, uv[f], cull=f if f in cull else None) for f in faces}}


def clamp_elements(bar=None, glowing=False):
    """
    The Sintering Clamp facing north (SinteringClampBlock's SHAPE_NORTH and terminals): the bed, its top at 0-16 x 0-12
    of its texture and its sides below; the jaws, their sides at 0-8 x 0-7 and tops at 0-4 x 8-16 of theirs; the
    terminals in the Flow Cell's layout; and, with one clamped, the bar, its ends inside the jaws, lit from within while
    the current runs through it.
    """
    bed, jaw, terminal = '#bed', '#jaw', '#terminal'
    out = [{'from': BED[0], 'to': BED[1], 'faces': {
        'up': face(bed, [0, 0, 16, 12]), 'down': face(bed, [0, 0, 16, 12], cull='down'),
        'north': face(bed, [0, 12, 16, 15]), 'south': face(bed, [0, 12, 16, 15]),
        'east': face(bed, [0, 12, 12, 15]), 'west': face(bed, [0, 12, 12, 15])}}]
    for frm, to in JAWS:
        out.append({'from': frm, 'to': to, 'faces': {
            'north': face(jaw, [0, 0, 4, 7]), 'south': face(jaw, [0, 0, 4, 7]),
            'east': face(jaw, [0, 0, 8, 7]), 'west': face(jaw, [0, 0, 8, 7]), 'up': face(jaw, [0, 8, 4, 16])}})
    for (frm, to), (sfrm, sto) in zip(COLLARS, STUDS):
        out.append({'from': frm, 'to': to, 'faces': dict({d: face(terminal, [0, 0, 2, 2]) for d in SIDES},
                                                         up=face(terminal, [2, 0, 4, 2]))})
        out.append({'from': sfrm, 'to': sto, 'faces': dict({d: face(terminal, [0, 8, 1, 9]) for d in SIDES},
                                                           up=face(terminal, [1, 8, 2, 9]))})
    if bar:
        element = {'from': BAR[0], 'to': BAR[1], 'faces': {
            d: face('#bar', [4, 0, 12, 2]) for d in ('north', 'south', 'up', 'down')}}
        if glowing:
            element['forge_data'] = {'block_light': 15, 'sky_light': 15}
        out.append(element)
    return out


def nodule_elements(pieces):
    """The nodules lying on the floor: a lump for each, rounded by a smaller cap on its top."""
    out = []
    for x, z, side, height in LUMPS[pieces]:
        out.append(placed([x, 0, z], [x + side, height, z + side], '#skin', SIDES + ('up', 'down'), cull=('down',)))
        out.append(placed([x + 1, height, z + 1], [x + side - 1, height + 1, z + side - 1], '#skin', SIDES + ('up',)))
    return out


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    # nickel
    D.model('nickel_block', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'esoterra_core:block/nickel_block'}})
    D.states('nickel_block', {'variants': {'': {'model': 'esoterra_core:block/nickel_block'}}})
    D.item_model('nickel_block', {'parent': 'esoterra_core:block/nickel_block'})
    # the nodules, one to three, turned as they were laid; the item is the nodule as it is drawn
    for pieces in LUMPS:
        D.model(f'manganese_nodule_{pieces}', {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'skin': 'esoterra_core:block/manganese_nodule',
                         'particle': 'esoterra_core:block/manganese_nodule'},
            'elements': nodule_elements(pieces)})
    D.states('manganese_nodule', {'variants': {
        f'facing={facing},pieces={pieces},waterlogged={wet}': dict(
            {'model': f'esoterra_core:block/manganese_nodule_{pieces}'}, **({'y': turn} if turn else {}))
        for facing, turn in TURNS.items() for pieces in LUMPS for wet in ('false', 'true')}})
    D.item_model('manganese_nodule', {'parent': 'minecraft:item/generated',
                                      'textures': {'layer0': 'esoterra_core:item/manganese_nodule'}})
    # the heaters: Power Grid's basin heater's own models with their sheets swapped (art_hard_metals); the light it
    # gives off white hot stays Power Grid's
    for heater in ('nichrome_heater', 'tungsten_heater'):
        sheet, lit = f'esoterra_core:block/{heater}', f'esoterra_core:block/{heater}_on'
        D.model(heater, {'parent': 'powergrid:block/basin_heater', 'textures': {'1': sheet}})
        D.model(heater + '_on', {'parent': 'powergrid:block/basin_heater_on', 'textures': {'1': sheet, '2': lit}})
        D.model(heater + '_seething', {'parent': 'powergrid:block/basin_heater_seething',
                                       'textures': {'1': sheet, '2': lit}})
        if heater == 'tungsten_heater':
            D.model(heater + '_burnt', {'parent': 'powergrid:block/basin_heater',
                                        'textures': {'1': f'esoterra_core:block/{heater}_burnt'}})
        variants = {}
        for heat in HEAT_LEVELS:
            look = '' if heat in ('none', 'smouldering') else '_on' if heat in ('fading', 'kindled') else '_seething'
            variants[f'blaze={heat},burnt=false'] = {'model': f'esoterra_core:block/{heater}{look}'}
            burnt = '_burnt' if heater == 'tungsten_heater' else ''
            variants[f'blaze={heat},burnt=true'] = {'model': f'esoterra_core:block/{heater}{burnt}'}
        D.states(heater, {'variants': variants})
        D.item_model(heater, {'parent': f'esoterra_core:block/{heater}'})
    # the Sintering Clamp: empty, with a pressed bar, with a sintered one, and with either glowing
    textures = {'bed': 'esoterra_core:block/sintering_clamp_bed', 'jaw': 'esoterra_core:block/sintering_clamp_jaw',
                'terminal': 'esoterra_core:block/sintering_clamp_terminal',
                'particle': 'esoterra_core:block/sintering_clamp_jaw'}
    D.model('sintering_clamp', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': clamp_elements()})
    for look in ('pressed', 'sintered', 'glowing'):
        D.model(f'sintering_clamp_{look}', {
            'parent': 'minecraft:block/block',
            'textures': dict(textures, bar=f'esoterra_core:block/sintering_bar_{look}'),
            'elements': clamp_elements(bar=look, glowing=look == 'glowing')})
    variants = {}
    for facing, turn in TURNS.items():
        for bar in ('none', 'pressed', 'sintered'):
            for lit in ('false', 'true'):
                look = '' if bar == 'none' else '_glowing' if lit == 'true' else '_' + bar
                variant = {'model': f'esoterra_core:block/sintering_clamp{look}'}
                if turn:
                    variant['y'] = turn
                variants[f'bar={bar},facing={facing},lit={lit}'] = variant
    D.states('sintering_clamp', {'variants': variants})
    D.item_model('sintering_clamp', {'parent': 'esoterra_core:block/sintering_clamp'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    for name in ('nickel_block', 'nichrome_heater', 'sintering_clamp'):
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))
    # a burnt-out tungsten heater comes away burnt out, and goes back down still wanting a filament
    name = 'esoterra_core:tungsten_heater'
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'tungsten_heater.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0,
                   'entries': [{'type': 'minecraft:item', 'name': name, 'functions': [
                       {'function': 'minecraft:copy_state', 'block': name, 'properties': ['burnt']}]}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        'random_sequence': 'esoterra_core:blocks/tungsten_heater'})
    # the nodules: as many as lay there, as loose flint gives
    name = 'esoterra_core:manganese_nodule'
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'manganese_nodule.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:item', 'name': name,
            'functions': [{'function': 'minecraft:set_count', 'count': n, 'add': False, 'conditions': [{
                'condition': 'minecraft:block_state_property', 'block': name, 'properties': {'pieces': str(n)}}]}
                for n in LUMPS if n > 1] + [{'function': 'minecraft:explosion_decay'}]}]}],
        'random_sequence': 'esoterra_core:blocks/manganese_nodule'})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    D.add_tag('forge', 'items', 'ingots/nickel', m(['nickel_ingot']))
    D.add_tag('forge', 'items', 'nuggets/nickel', m(['nickel_nugget']))
    D.add_tag('forge', 'items', 'plates/nickel', m(['nickel_sheet']))
    D.add_tag('forge', 'items', 'ingots/nichrome', m(['nichrome_ingot']))
    D.add_tag('forge', 'items', 'ingots', m(['nickel_ingot', 'nichrome_ingot']))
    D.add_tag('forge', 'items', 'nuggets', m(['nickel_nugget']))
    D.add_tag('forge', 'items', 'plates', m(['nickel_sheet']))
    D.add_tag('forge', 'items', 'wires/nichrome', m(['nichrome_wire']))
    D.add_tag('forge', 'items', 'wires', m(['nichrome_wire']))
    for kind in ('items', 'blocks'):
        D.add_tag('forge', kind, 'storage_blocks/nickel', m(['nickel_block']))
        D.add_tag('forge', kind, 'storage_blocks', m(['nickel_block']))
    D.add_tag('forge', 'items', 'rods/molybdenum', m(['molybdenum_bar']))
    D.add_tag('forge', 'items', 'rods/tungsten', m(['tungsten_bar']))
    D.add_tag('forge', 'items', 'dusts/cobalt', m(['cobalt_powder']))
    D.add_tag('forge', 'items', 'dusts/molybdenum', m(['molybdenum_powder']))
    D.add_tag('forge', 'items', 'dusts/tungsten', m(['tungsten_powder']))
    D.add_tag('forge', 'items', 'dusts/rhenium', m(['rhenium_powder']))
    D.add_tag('forge', 'items', 'dusts', m(['cobalt_powder', 'molybdenum_powder', 'tungsten_powder', 'rhenium_powder']))
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', m(['nickel_block', 'nichrome_heater', 'tungsten_heater',
                                                            'sintering_clamp']))
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', m(['nickel_block']))
    # the heaters are read by their temperature, as Power Grid's are (HeatSources); bellows can't fan them
    D.add_tag('esoterra_core', 'blocks', 'heat_sources/electric', m(['nichrome_heater', 'tungsten_heater']))
    # fluorine eats every pipe, pump and tank but nickel's (card 55; FluidHeat.attacks), and glass, as hydrofluoric
    # acid does; so does the bifluoride melt it is split from, which is hydrofluoric acid's own salt
    D.add_tag('esoterra_core', 'fluids', 'eats_metal', m(['fluorine', 'flowing_fluorine']))
    D.add_tag('esoterra_core', 'fluids', 'etches_glass', m(['fluorine', 'flowing_fluorine', 'potassium_bifluoride',
                                                             'flowing_potassium_bifluoride']))


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    steel_furnace = lambda name, heat, obj: G.recipe(f'steel_furnace/{name}', dict(
        {'type': 'esoterra_core:steel_furnace', 'heat': heat}, **obj))

    def reduced(name, ore, heat, result):
        """Hydrogen run over a salt or oxide lying in a Steel Furnace, taking its oxygen as water."""
        steel_furnace(name, heat, {
            'processingTime': 100, 'catalyst_lasts': HYDROGEN,
            'ingredients': [item(f'esoterra_core:{ore}'), fluid('hydrogen', HYDROGEN)],
            'results': [item(f'esoterra_core:{result}'), water(HYDROGEN)]})

    def thermite(metal):
        """Two of the oxide and a powder of aluminium make a charge; the crucible leaves a button and alumina."""
        G.recipe(f'crafting/{metal}_thermite', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_oxide')] * 2 + [item('esoterra_core:aluminium_powder')],
            'result': item(f'esoterra_core:{metal}_thermite')})
        G.recipe(f'thermite/{metal}', {
            'type': 'esoterra_core:thermite', 'processingTime': 100,
            'ingredients': [item(f'esoterra_core:{metal}_thermite')],
            'results': [item(f'esoterra_core:{metal}_button'), item('esoterra_core:alumina')]})

    # ---- chromium: chromite roasted with soda ash in air turns its chromium to sodium chromate (4 FeCr2O4 + 8 Na2CO3 +
    # 7 O2 -> 8 Na2CrO4 + 2 Fe2O3 + 8 CO2), sulfur takes it down to green chromium oxide (Na2Cr2O7 + S -> Cr2O3 +
    # Na2SO4), and aluminium frees the metal, as much of the world's pure chromium still is made
    mixing('sodium_chromate', [G.mineral('chromite'), item('esoterra_core:soda_ash')],
           [item('esoterra_core:sodium_chromate')], heat='heated')
    mixing('chromium_oxide', [item('esoterra_core:sodium_chromate'), item('esoterra_core:sulfur')],
           [item('esoterra_core:chromium_oxide')], heat='heated')
    thermite('chromium')

    # ---- manganese and cobalt: the nodules leached in sulfuric acid (with one in four leaving its cobalt behind), soda
    # ash bringing the manganese down as its carbonate (MnSO4 + Na2CO3 -> MnCO3 + Na2SO4), fired to the oxide, which
    # thermite frees as Mn3O4 is freed; the cobalt the same way to its oxide, which hydrogen takes down at Hot. (Where
    # Esoterra: Depths' caves hold cobaltite, nothing but that gives cobalt: gen_element_caves)
    mixing('manganese_liquor', [item('esoterra_core:manganese_nodule'), fluid('sulfuric_acid', 250)],
           [fluid('manganese_liquor', 250), {'item': 'esoterra_core:cobalt_residue', 'chance': 0.25}], heat='heated')
    mixing('manganese_carbonate', [fluid('manganese_liquor', 250), item('esoterra_core:soda_ash')],
           [item('esoterra_core:manganese_carbonate')])
    G.firing('manganese_oxide', item('esoterra_core:manganese_carbonate'), 'esoterra_core:manganese_oxide', 'hot', 200,
             byproduct=('esoterra_core:carbon_dioxide', 50))
    thermite('manganese')
    mixing('cobalt_liquor', [item('esoterra_core:cobalt_residue'), fluid('sulfuric_acid', 250)],
           [fluid('cobalt_liquor', 250)], heat='heated')
    mixing('cobalt_carbonate', [fluid('cobalt_liquor', 250), item('esoterra_core:soda_ash')],
           [item('esoterra_core:cobalt_carbonate')])
    G.firing('cobalt_oxide', item('esoterra_core:cobalt_carbonate'), 'esoterra_core:cobalt_oxide', 'hot', 200,
             byproduct=('esoterra_core:carbon_dioxide', 50))
    reduced('cobalt_powder', 'cobalt_oxide', 'hot', 'cobalt_powder')

    # ---- nickel: pentlandite roasted to its oxide, giving off sulfur dioxide; hydrogen takes that down to crude
    # nickel at Hot, as Mond's own works at Clydach did with water gas
    G.firing('nickel_calcine', G.mineral('pentlandite'), 'esoterra_core:nickel_calcine', 'hot', 200,
             byproduct=('esoterra_core:sulfur_dioxide', 100))
    reduced('crude_nickel', 'nickel_calcine', 'hot', 'crude_nickel')
    # carbon monoxide: carbon dioxide run over red-hot coke (CO2 + C -> 2 CO), the coke wearing away as it goes
    steel_furnace('carbon_monoxide', 'searing', {
        'processingTime': 100, 'catalyst_lasts': COKE_LASTS,
        'ingredients': [{'tag': 'esoterra_core:coke'}, fluid('carbon_dioxide', BOUDOUARD_CO2)],
        'results': [fluid('carbon_monoxide', 2 * BOUDOUARD_CO2)]})
    # the Mond process (card 53): carbon monoxide takes the nickel up out of the crude metal at a gentle warmth (Ni +
    # 4 CO -> Ni(CO)4) and leaves the rest: iron, copper and the cobalt, which comes out as a residue one time in four
    # (gen_element_caves has the same without the cobalt)
    G.recipe('vat_mixing/nickel_carbonyl', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [item('esoterra_core:crude_nickel'), fluid('carbon_monoxide', CARBONYL_CO)],
        'results': [fluid('nickel_carbonyl', CARBONYL), {'item': 'esoterra_core:cobalt_residue', 'chance': 0.25}]})
    # and the carbonyl, a little hotter, lays its nickel down on a pellet (or the iron nugget that seeds the first),
    # layer on layer, giving its carbon monoxide back to go round again
    steel_furnace('nickel_pellet', 'warm', {
        'processingTime': 100, 'catalyst_lasts': SEED_LASTS,
        'ingredients': [[item('esoterra_core:nickel_pellet'), {'tag': 'forge:nuggets/iron'}],
                        fluid('nickel_carbonyl', CARBONYL)],
        'results': [item('esoterra_core:nickel_pellet'), fluid('carbon_monoxide', CARBONYL_CO)]})
    # pellets melt Blazing, an ingot's worth each (card 57), and the metal casts as nickel (MoltenMetal.NICKEL)
    G.melting('nickel_pellet', item('esoterra_core:nickel_pellet'), 'nickel', 90)
    # its ingots, nuggets, sheets and blocks melt as every metal's do (gen_assets METAL_FORMS)
    G.recipe('nickel_block', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
        'key': {'I': {'tag': 'forge:ingots/nickel'}}, 'result': item('esoterra_core:nickel_block')})
    G.recipe('nickel_ingot_from_block', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item('esoterra_core:nickel_block')],
        'result': item('esoterra_core:nickel_ingot', 9)})
    G.recipe('nickel_ingot_from_nuggets', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
        'key': {'N': {'tag': 'forge:nuggets/nickel'}}, 'result': item('esoterra_core:nickel_ingot')})
    G.recipe('nickel_nugget', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': 'forge:ingots/nickel'}],
        'result': item('esoterra_core:nickel_nugget', 9)})
    G.recipe('pressing/nickel_sheet', {
        'type': 'create:pressing', 'ingredients': [{'tag': 'forge:ingots/nickel'}],
        'results': [item('esoterra_core:nickel_sheet')]})

    # ---- nichrome: four of nickel to one of chromium, melted together Blazing, as the alloy patented in 1906 that
    # first made a heating wire that lasts in air
    G.recipe('alloying/nichrome', {
        'type': 'esoterra_core:alloying', 'fluids': [fluid('molten_nickel', 360)],
        'items': [{'ingredient': item('esoterra_core:chromium_button'), 'count': 1}],
        'result': fluid('molten_nichrome', 450), 'heat': 'blazing', 'time': 100})
    G.recipe('coiling/nichrome_wire', {
        'type': 'esoterra_core:coiling', 'processingTime': 160, 'colour': '#bcb8b0',
        'ingredients': [{'tag': 'forge:ingots/nichrome'}], 'results': [item('esoterra_core:nichrome_wire', 4)]})
    # wound on a fire brick, as Power Grid's iron coil is wound on a brick (gen_coiling)
    G.recipe('coiling/nichrome_coil', {
        'type': 'esoterra_core:coiling', 'processingTime': 300, 'colour': '#bcb8b0',
        'ingredients': [{'tag': 'forge:wires/nichrome'}] * 4 + [item('esoterra_core:fire_brick')],
        'results': [item('esoterra_core:nichrome_coil')]})
    # the heaters, laid out as Power Grid's basin heater is
    G.recipe('mechanical_crafting/nichrome_heater', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True,
        'pattern': ['RRRRR', ' C C ', ' CEC '],
        'key': {'R': item('esoterra_core:nichrome_coil'), 'C': {'tag': 'forge:plates/copper'},
                'E': item('powergrid:conductive_casing')},
        'result': item('esoterra_core:nichrome_heater')})
    G.recipe('mechanical_crafting/tungsten_heater', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True,
        'pattern': ['FFFFF', ' M M ', ' NEN '],
        'key': {'F': item('esoterra_core:tungsten_filament'), 'M': {'tag': 'forge:rods/molybdenum'},
                'N': {'tag': 'forge:plates/nickel'}, 'E': item('powergrid:conductive_casing')},
        'result': item('esoterra_core:tungsten_heater')})

    # ---- molybdenum and rhenium: molybdenite roasted Hot to its oxide (2 MoS2 + 7 O2 -> 2 MoO3 + 4 SO2), the
    # rhenium in it going off with the sulfur as fumes (as Re2O7), which water scrubs out in a vat as perrhenic acid;
    # ammonium chloride brings that down as ammonium perrhenate. Hydrogen takes the oxide down at Blazing (MoO3 + 3 H2
    # -> Mo + 3 H2O) and the perrhenate at Searing
    G.firing('molybdenum_oxide', item('esoterra_core:molybdenite'), 'esoterra_core:molybdenum_oxide', 'hot', 200,
             byproduct=('esoterra_core:molybdenite_fumes', 100))
    G.recipe('vat_mixing/rhenium_liquor', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 200,
        'ingredients': [fluid('molybdenite_fumes', 1000), water(250)],
        'results': [fluid('rhenium_liquor', 250), fluid('sulfur_dioxide', 1000)]})
    mixing('ammonium_perrhenate', [fluid('rhenium_liquor', 250), item('esoterra_core:ammonium_chloride')],
           [item('esoterra_core:ammonium_perrhenate')])
    reduced('molybdenum_powder', 'molybdenum_oxide', 'blazing', 'molybdenum_powder')
    reduced('rhenium_powder', 'ammonium_perrhenate', 'searing', 'rhenium_powder')

    # ---- tungsten: wolframite fused with soda ash into sodium tungstate, which hydrochloric acid turns to the yellow
    # oxide (Na2WO4 + 2 HCl -> WO3 + 2 NaCl + H2O); hydrogen takes that down at Blazing (WO3 + 3 H2 -> W + 3 H2O)
    mixing('sodium_tungstate', [item('esoterra_core:wolframite'), item('esoterra_core:soda_ash')],
           [item('esoterra_core:sodium_tungstate')], heat='heated')
    mixing('tungsten_oxide', [item('esoterra_core:sodium_tungstate'), fluid('hydrochloric_acid', 250)],
           [item('esoterra_core:tungsten_oxide'), fluid('salt_water', 250)])
    reduced('tungsten_powder', 'tungsten_oxide', 'blazing', 'tungsten_powder')

    # ---- the bars: powder pressed cold, and sintered by a current through it (card 56; SinteringRecipe)
    for metal, (energy, power) in SINTERING.items():
        G.recipe(f'compacting/pressed_{metal}_bar', {
            'type': 'create:compacting', 'ingredients': [item(f'esoterra_core:{metal}_powder')] * POWDER_PER_BAR,
            'results': [item(f'esoterra_core:pressed_{metal}_bar')]})
        G.recipe(f'sintering/{metal}_bar', {
            'type': 'esoterra_core:sintering', 'energy': energy, 'min_power': power,
            'ingredients': [item(f'esoterra_core:pressed_{metal}_bar')],
            'results': [item(f'esoterra_core:{metal}_bar')]})
    G.recipe('coiling/tungsten_filament', {
        'type': 'esoterra_core:coiling', 'processingTime': 200, 'colour': '#a8acb2',
        'ingredients': [{'tag': 'forge:rods/tungsten'}], 'results': [item('esoterra_core:tungsten_filament', 4)]})
    G.recipe('crafting/sintering_clamp', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CWC', 'C C', 'SSS'],
        'key': {'C': {'tag': 'forge:ingots/copper'}, 'W': {'tag': 'forge:wires/copper'},
                'S': {'tag': 'forge:plates/steel'}},
        'result': item('esoterra_core:sintering_clamp')})

    # ---- fluorine: potassium fluoride from molten potassium and hydrofluoric acid (2 K + 2 HF -> 2 KF + H2); stirred
    # into more acid in a vat, the bifluoride melt KF.2HF; split by a current in a vat, its acid gives fluorine at the
    # anode and hydrogen at the cathode (2 HF -> H2 + F2), as Moissan first isolated it in 1886. The melt stays in the
    # vat for the next batch, as a real cell's electrolyte does while acid is fed in, a little wearing away each time
    mixing('potassium_fluoride', [fluid('molten_potassium', 100), fluid('hydrofluoric_acid', 250)],
           [item('esoterra_core:potassium_fluoride'), fluid('hydrogen', 50)])
    G.recipe('vat_mixing/potassium_bifluoride', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [item('esoterra_core:potassium_fluoride'), fluid('hydrofluoric_acid', 500)],
        'results': [fluid('potassium_bifluoride', 500)]})
    G.recipe('electrolysis/fluorine', {
        'type': 'esoterra_core:electrolysis', 'charge': 200,
        'ingredients': [fluid('potassium_bifluoride', MELT_WEAR), fluid('hydrofluoric_acid', 100)],
        'results': [fluid('fluorine', 50), fluid('hydrogen', 50)]})
    # the Nickel Cylinder, and fluorine sealed in one by a Pressurizer (its valve shut; no heat needed)
    G.recipe('crafting/nickel_cylinder', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['N', 'S', 'S'],
        'key': {'N': {'tag': 'forge:nuggets/nickel'}, 'S': {'tag': 'forge:plates/nickel'}},
        'result': item('esoterra_core:nickel_cylinder')})
    import gen_vacuum as V
    G.recipe('vacuum_sealing/fluorine_cylinder', {
        'type': 'esoterra_core:vacuum_sealing',
        'ingredients': [item('esoterra_core:nickel_cylinder'), fluid('fluorine', CYLINDER)],
        'results': [item('esoterra_core:fluorine_cylinder')], 'min_speed': V.BULB, 'heat': 'cold',
        'processingTime': V.SEAL_TICKS})


def worldgen():
    """Nodules on the deep ocean floors (card 58): a few columns a chunk, each looked down to the sea floor, which the
    feature takes only with twelve blocks of water over it (ManganeseNoduleFeature)."""
    G.write_json(G.data('esoterra_core', 'worldgen', 'configured_feature', 'manganese_nodules.json'),
                 {'type': 'esoterra_core:manganese_nodules', 'config': {}})
    G.write_json(G.data('esoterra_core', 'worldgen', 'placed_feature', 'manganese_nodules.json'), {
        'feature': 'esoterra_core:manganese_nodules',
        'placement': [{'type': 'minecraft:count', 'count': NODULE_TRIES}, {'type': 'minecraft:in_square'},
                      {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}]})
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'manganese_nodules.json'), {
        'type': 'forge:add_features', 'biomes': '#minecraft:is_deep_ocean', 'features': 'esoterra_core:manganese_nodules',
        'step': 'vegetal_decoration'})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    element_heater/intro (HeaterScenes), looked at from the north-west, so that x runs right to left across the screen
    and z away to the right: Power Grid's Basin Heater at (3,1,2), a Nichrome Heater at (2,1,2) and a Tungsten Heater
    at (1,1,2), each under a basin, reading left to right from iron to tungsten; off the tungsten one's far side, where
    nothing stands in front of them, a tank of argon at (1,1,4) and a nickel pump between at (1,1,3) pushing it into the
    heater's south side, turned by a cog over it from a motor on the tank. No lamp post: at the far corner it ran off
    the top of the screen, and at a side it stood under the title or crowded the tank.

    sintering_clamp/intro (SinteringScenes): a Sintering Clamp at (1,1,1) facing north, its bar across it along x, on a
    plate three blocks across, drawn close in: it is a small thing, and a lamp post at the far corner ran off the top of
    the screen.
    """
    b = {}
    G.plate(b, 5, 'plant')
    for x, heater in ((3, 'powergrid:basin_heater'), (2, 'esoterra_core:nichrome_heater'),
                      (1, 'esoterra_core:tungsten_heater')):
        state = {'blaze': 'none'}
        if heater.startswith('esoterra_core'):
            state['burnt'] = 'false'
        b[(x, 1, 2)] = (heater, state)
        b[(x, 2, 2)] = ('create:basin', {'facing': 'down'})
    b[(1, 1, 3)] = ('esoterra_core:nickel_mechanical_pump', {'facing': 'north', 'waterlogged': 'false'})
    b[(1, 2, 3)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='z')
    b[(1, 2, 4)] = ('create:creative_motor', {'facing': 'north'})
    b[(1, 1, 4)] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'},
                    G.tank_nbt((1, 1, 4), (1, 1, 4), 1, 1, 'esoterra_core:argon', 4000))
    G.save_structure('element_heater/intro', (5, 4, 5), b)

    b = {}
    G.plate(b, 3, 'plant')
    b[(1, 1, 1)] = ('esoterra_core:sintering_clamp', {'facing': 'north', 'bar': 'none', 'lit': 'false'})
    G.save_structure('sintering_clamp/intro', (3, 2, 3), b)


# ------------------------------------------------------------------------------------------------ text

# minutes a bucket of argon keeps a hot Tungsten Heater going (ElementHeaterBlockEntity.ARGON_PER_SECOND)
ARGON_MINUTES = round(1000 / 60)


def lang():
    text = {
        # the ores
        'item.esoterra_core.chromite': 'Chromite',
        'item.esoterra_core.chromite.tooltip.summary': (
            "Chromium's ore, black grains of chromium iron oxide in thin _seams_ low in the _Basalt Galleries_, from y "
            '-707 down (in the _deepslate_ from y -24 down without them). _Roast_ it with _soda ash_ in a heated basin.'),
        'item.esoterra_core.pentlandite': 'Pentlandite',
        'item.esoterra_core.pentlandite.tooltip.summary': (
            "Nickel's ore, a bronze nickel iron sulfide, in _pods_ at the very bottom of the _Basalt Galleries_, from y "
            '-752 down (of the _deepslate_ without them). _Fire_ it _Hot_, with a pipe on the Furnace for the _sulfur '
            "dioxide_."),
        'item.esoterra_core.molybdenite': 'Molybdenite',
        'item.esoterra_core.molybdenite.tooltip.summary': (
            'Soft lead-grey leaves, as greasy as graphite and long mistaken for it, from _crystal pockets_ under '
            '_mountains_, _hills_ and _snowy plains_: follow loose ones _uphill_. _Fire_ it _Hot_ for its oxide: the _fumes_ '
            'carry off its rhenium, so pipe them to a tank.'),
        'item.esoterra_core.wolframite': 'Wolframite',
        'item.esoterra_core.wolframite.tooltip.summary': (
            "Tungsten's ore, black blades from _crystal pockets_ under _hills_, _mountains_, _taiga_ and _birch forests_: "
            "follow loose ones _uphill_. Smelters named it wolf's froth, for the way it ate their tin; tungsten is W after "
            'it. _Fuse_ it with _soda ash_ in a heated basin.'),
        'block.esoterra_core.manganese_nodule': 'Manganese Nodule',
        'block.esoterra_core.manganese_nodule.tooltip.summary': (
            'Lies loose on the floor of the _deep ocean_, grown a few millimetres in a million years round a shark\'s '
            'tooth or a shell. Mostly oxides of manganese and iron, with a little _cobalt_ and _nickel_. _Leach_ it in _sulfuric '
            'acid_.'),
        # chromium
        'item.esoterra_core.sodium_chromate': 'Sodium Chromate',
        'item.esoterra_core.sodium_chromate.tooltip.summary': (
            'Chromite roasted with soda ash: the yellow its chromium turns. Heat it with _sulfur_ in a basin for '
            '_chromium oxide_.'),
        'item.esoterra_core.chromium_oxide': 'Chromium Oxide',
        'item.esoterra_core.chromium_oxide.tooltip.summary': (
            'Chrome green, the pigment. Two with a powder of _aluminium_ make _chromium thermite_.'),
        'item.esoterra_core.chromium_thermite': 'Chromium Thermite',
        'item.esoterra_core.chromium_thermite.tooltip.summary': (
            'Burn it in a _Thermite Crucible_ for a button of _chromium_.'),
        'item.esoterra_core.chromium_button': 'Chromium Button',
        'item.esoterra_core.chromium_button.tooltip.summary': (
            "Chromium, named for the colours of its salts. Hard and bright: a quarter of it in _nickel_ is "
            '_nichrome_, and a tenth of it in steel makes steel stainless.'),
        # manganese and cobalt
        'item.esoterra_core.manganese_liquor_bucket.tooltip.summary': (
            'Nodules leached in sulfuric acid: manganese sulfate, a faint pink. Stir _soda ash_ into it for '
            '_manganese carbonate_.'),
        'item.esoterra_core.manganese_carbonate': 'Manganese Carbonate',
        'item.esoterra_core.manganese_carbonate.tooltip.summary': (
            '_Fire_ it _Hot_: its carbon dioxide goes off, leaving _manganese oxide_.'),
        'item.esoterra_core.manganese_oxide': 'Manganese Oxide',
        'item.esoterra_core.manganese_oxide.tooltip.summary': (
            'Two with a powder of _aluminium_ make _manganese thermite_.'),
        'item.esoterra_core.manganese_thermite': 'Manganese Thermite',
        'item.esoterra_core.manganese_thermite.tooltip.summary': (
            'Burn it in a _Thermite Crucible_ for a button of _manganese_.'),
        'item.esoterra_core.manganese_button': 'Manganese Button',
        'item.esoterra_core.manganese_button.tooltip.summary': (
            'Hard and brittle on its own. In steel it ties up the sulfur that would crack it as it is rolled hot, so '
            'nearly every tonne of steel has some.'),
        'item.esoterra_core.cobalt_residue': 'Cobalt Residue',
        'item.esoterra_core.cobalt_residue.tooltip.summary': (
            'What nodules and crude nickel leave behind, one time in four: _cobalt_, with copper and iron. _Leach_ it '
            'in _sulfuric acid_.'),
        'item.esoterra_core.cobalt_liquor_bucket.tooltip.summary': (
            'Cobalt sulfate, rose red. Stir _soda ash_ into it for _cobalt carbonate_.'),
        'item.esoterra_core.cobalt_carbonate': 'Cobalt Carbonate',
        'item.esoterra_core.cobalt_carbonate.tooltip.summary': (
            '_Fire_ it _Hot_ for _cobalt oxide_.'),
        'item.esoterra_core.cobalt_oxide': 'Cobalt Oxide',
        'item.esoterra_core.cobalt_oxide.tooltip.summary': (
            'Lay it in a _Steel Furnace_ at _Hot_ and run _hydrogen_ over it for _cobalt_. A pinch of it turns glass '
            'the deep blue named after it.'),
        'item.esoterra_core.cobalt_powder': 'Cobalt Powder',
        'item.esoterra_core.cobalt_powder.tooltip.summary': (
            'Named for the kobolds German miners blamed for ore that looked rich and gave only poison fumes: its '
            'arsenic. Like iron and nickel, a magnet picks it up.'),
        # nickel
        'item.esoterra_core.nickel_calcine': 'Nickel Calcine',
        'item.esoterra_core.nickel_calcine.tooltip.summary': (
            'Roasted pentlandite: green-black nickel oxide. Lay it in a _Steel Furnace_ at _Hot_ and run _hydrogen_ '
            'over it for _crude nickel_.'),
        'item.esoterra_core.crude_nickel': 'Crude Nickel',
        'item.esoterra_core.crude_nickel.tooltip.summary': (
            'Nickel still full of iron and copper. In a _vat_ of _carbon monoxide_, the nickel alone leaves it as '
            '_nickel carbonyl_: the Mond process.'),
        'item.esoterra_core.carbon_monoxide_bucket.tooltip.summary': (
            'Run _carbon dioxide_ over _coke_ in a _Steel Furnace_ at _Searing_ for it. No smell, no colour, and it '
            'smothers: keep it in its pipes.'),
        'item.esoterra_core.nickel_carbonyl_bucket.tooltip.summary': (
            'Nickel carried off by carbon monoxide: Mond found it in 1890, tracing why the nickel valves at his works kept '
            'wasting away. '
            'Pipe it into a _Steel Furnace_ at _Warm_ over a _pellet_, or an _iron nugget_ for the first.'),
        'item.esoterra_core.nickel_carbonyl_bucket.tooltip.condition1': 'Breathed in',
        'item.esoterra_core.nickel_carbonyl_bucket.tooltip.behaviour1': (
            'You hardly notice it at first. The harm comes _later_, and stays a long while.'),
        'item.esoterra_core.nickel_pellet': 'Nickel Pellet',
        'item.esoterra_core.nickel_pellet.tooltip.summary': (
            'Pure nickel the carbonyl laid down, layer on layer, as round as a pea. Melts _Blazing_, an ingot\'s '
            'worth each.'),
        'item.esoterra_core.nickel_nugget': 'Nickel Nugget',
        'item.esoterra_core.nickel_ingot': 'Nickel Ingot',
        'item.esoterra_core.nickel_ingot.tooltip.summary': (
            'Named for Old Nick: copper ore that gave no copper was _kupfernickel_, the devil\'s copper. A film of its '
            'fluoride seals it, so it holds _fluorine_.'),
        'item.esoterra_core.nickel_sheet': 'Nickel Sheet',
        'block.esoterra_core.nickel_block': 'Block of Nickel',
        'item.esoterra_core.nichrome_ingot': 'Nichrome Ingot',
        'item.esoterra_core.nichrome_ingot.tooltip.summary': (
            'Four parts nickel to one of chromium, patented in 1906: the first wire that could glow red in air day after '
            'day without burning away. A _coil winder_ draws it into wire.'),
        'item.esoterra_core.nichrome_wire': 'Nichrome Wire',
        'item.esoterra_core.nichrome_wire.tooltip.summary': (
            'Four, wound on a _fire brick_ by a _coil winder_, make a _nichrome coil_.'),
        'item.esoterra_core.nichrome_coil': 'Nichrome Coil',
        'item.esoterra_core.nichrome_coil.tooltip.summary': (
            "A Nichrome Heater's element, as a toaster's: it holds a bright orange glow."),
        # molybdenum, rhenium and tungsten
        'item.esoterra_core.molybdenite_fumes_bucket.tooltip.summary': (
            'Sulfur dioxide off roasting molybdenite, with its _rhenium_ in it. Scrub it with _water_ in a _vat_ for '
            '_rhenium liquor_.'),
        'item.esoterra_core.molybdenum_oxide': 'Molybdenum Oxide',
        'item.esoterra_core.molybdenum_oxide.tooltip.summary': (
            'Lay it in a _Steel Furnace_ at _Blazing_ and run _hydrogen_ over it for _molybdenum powder_.'),
        'item.esoterra_core.molybdenum_powder': 'Molybdenum Powder',
        'item.esoterra_core.molybdenum_powder.tooltip.summary': (
            f'_{POWDER_PER_BAR}_ pressed together make a bar for the _Sintering Clamp_: it melts at 2623 °C.'),
        'item.esoterra_core.pressed_molybdenum_bar': 'Pressed Molybdenum Bar',
        'item.esoterra_core.pressed_molybdenum_bar.tooltip.summary': (
            'Powder pressed into a bar, still crumbly. Sinter it in a _Sintering Clamp_ with _1 kW_ or more through it.'),
        'item.esoterra_core.molybdenum_bar': 'Molybdenum Bar',
        'item.esoterra_core.molybdenum_bar.tooltip.summary': (
            'Holds its strength past red heat: what a lamp\'s tungsten filament hangs on.'),
        'item.esoterra_core.rhenium_liquor_bucket.tooltip.summary': (
            'Perrhenic acid scrubbed out of the fumes. Stir _ammonium chloride_ into it for _ammonium perrhenate_.'),
        'item.esoterra_core.ammonium_perrhenate': 'Ammonium Perrhenate',
        'item.esoterra_core.ammonium_perrhenate.tooltip.summary': (
            'Lay it in a _Steel Furnace_ at _Searing_ and run _hydrogen_ over it for _rhenium_.'),
        'item.esoterra_core.rhenium_powder': 'Rhenium Powder',
        'item.esoterra_core.rhenium_powder.tooltip.summary': (
            'Named for the Rhine: the last stable element found, in 1925, and one of the rarest. Jet engines\' '
            'hottest blades have some in them.'),
        'item.esoterra_core.sodium_tungstate': 'Sodium Tungstate',
        'item.esoterra_core.sodium_tungstate.tooltip.summary': (
            'Stir it with _hydrochloric acid_ to bring down _tungsten oxide_.'),
        'item.esoterra_core.tungsten_oxide': 'Tungsten Oxide',
        'item.esoterra_core.tungsten_oxide.tooltip.summary': (
            'Lemon yellow. Lay it in a _Steel Furnace_ at _Blazing_ and run _hydrogen_ over it for _tungsten powder_.'),
        'item.esoterra_core.tungsten_powder': 'Tungsten Powder',
        'item.esoterra_core.tungsten_powder.tooltip.summary': (
            f'Tungsten melts at 3422 °C, hotter than any furnace, so it is never cast: _{POWDER_PER_BAR}_ pressed '
            'together make a bar for the _Sintering Clamp_.'),
        'item.esoterra_core.pressed_tungsten_bar': 'Pressed Tungsten Bar',
        'item.esoterra_core.pressed_tungsten_bar.tooltip.summary': (
            'Powder pressed into a bar, still crumbly. Sinter it in a _Sintering Clamp_ with _2 kW_ or more through it.'),
        'item.esoterra_core.tungsten_bar': 'Tungsten Bar',
        'item.esoterra_core.tungsten_bar.tooltip.summary': (
            'As heavy as gold. A _coil winder_ draws it into _filaments_, as lamp makers first managed in 1910.'),
        'item.esoterra_core.tungsten_filament': 'Tungsten Filament',
        'item.esoterra_core.tungsten_filament.tooltip.summary': (
            "A Tungsten Heater's element, and what mends a burnt-out one: use it on the heater."),
        # fluorine
        'item.esoterra_core.potassium_fluoride': 'Potassium Fluoride',
        'item.esoterra_core.potassium_fluoride.tooltip.summary': (
            'Stir it into _hydrofluoric acid_ in a _vat_ for the bifluoride melt fluorine is split from.'),
        'item.esoterra_core.potassium_bifluoride_bucket.tooltip.summary': (
            'Potassium fluoride in hydrofluoric acid. An _Electrolyser_ on a _nickel vat_ splits the _acid_ in it into '
            '_fluorine_ and _hydrogen_: keep adding acid and the melt goes on, a little wearing away each time.'),
        'item.esoterra_core.fluorine_bucket.tooltip.summary': (
            'The most reactive element of all: chemists tried for seventy years to isolate it, and it poisoned many of '
            'them. It eats glass and _every pipe, pump and tank_ but _nickel\'s_.'),
        'item.esoterra_core.fluorine_bucket.tooltip.condition1': 'Let out',
        'item.esoterra_core.fluorine_bucket.tooltip.behaviour1': 'It _burns_ whoever breathes it, and sets fire where it lands.',
        'item.esoterra_core.nickel_cylinder': 'Nickel Cylinder',
        'item.esoterra_core.nickel_cylinder.tooltip.summary': (
            f'A small nickel bottle. A _Pressurizer_ seals _{CYLINDER} mB_ of _fluorine_ in it: glass would never hold '
            'it.'),
        'item.esoterra_core.fluorine_cylinder': 'Fluorine Cylinder',
        'item.esoterra_core.fluorine_cylinder.tooltip.summary': (
            f'{CYLINDER} mB of pale yellow _fluorine_, sealed in nickel.'),
        # nickel's pipes, pump and tank
        'block.esoterra_core.nickel_fluid_pipe': 'Nickel Fluid Pipe',
        'block.esoterra_core.nickel_fluid_pipe.tooltip.summary': (
            'Holds fluids up to _Searing_, and the only pipe _fluorine_ doesn\'t eat: a film of its fluoride seals it.'),
        'block.esoterra_core.nickel_mechanical_pump': 'Nickel Mechanical Pump',
        'block.esoterra_core.nickel_mechanical_pump.tooltip.summary': (
            'Turns up to _256 RPM_ like Create\'s, holds fluids up to _Searing_, and pumps _fluorine_.'),
        'block.esoterra_core.nickel_fluid_tank': 'Nickel Fluid Tank',
        'block.esoterra_core.nickel_fluid_tank.tooltip.summary': (
            'Holds fluids up to _Searing_ and holds _fluorine_. Makes _no boiler_, and a vat of nickel tanks takes '
            'no mixer, but an _Electrolyser_ goes on its side.'),
        # the heaters
        'block.esoterra_core.nichrome_heater': 'Nichrome Heater',
        'block.esoterra_core.nichrome_heater.tooltip.summary': (
            "Power Grid's basin heater wound with _nichrome_, which doesn't scale in air: it heats up to _Searing_, "
            'where an iron-wound one stops at _Hot_. Wire it just as you would Power Grid\'s.'),
        'block.esoterra_core.tungsten_heater': 'Tungsten Heater',
        'block.esoterra_core.tungsten_heater.tooltip.summary': (
            'Goes white hot: up to _Blazing_, and it _superheats_ a basin. Tungsten burns in air, though, so pipe '
            '_argon_ into its side.'),
        'block.esoterra_core.tungsten_heater.tooltip.condition1': 'Hot, with no argon left',
        'block.esoterra_core.tungsten_heater.tooltip.behaviour1': (
            f'Smokes for two seconds and _burns out_. A bucket of argon lasts about {ARGON_MINUTES} minutes of '
            'heating; a _Tungsten Filament_ mends a burnt-out one.'),
        'esoterra_core.goggles.heater.nichrome': 'Nichrome Heater: up to Searing',
        'esoterra_core.goggles.heater.tungsten': 'Tungsten Heater: up to Blazing in argon',
        'esoterra_core.goggles.heater.heat': '%s heat, %s °C',
        'esoterra_core.goggles.heater.burnt': 'Burnt out: a Tungsten Filament mends it',
        'esoterra_core.goggles.heater.argon': 'Argon: %s / %s mB',
        # the Sintering Clamp
        'block.esoterra_core.sintering_clamp': 'Sintering Clamp',
        'block.esoterra_core.sintering_clamp.tooltip.summary': (
            'Two water-cooled copper jaws that grip a _pressed bar_ so a heavy current runs through it, heating it '
            'from within until its grains weld into one. A _Power Grid_ device: wire its two terminals across a '
            'supply.'),
        'block.esoterra_core.sintering_clamp.tooltip.condition1': 'Use',
        'block.esoterra_core.sintering_clamp.tooltip.behaviour1': (
            'A _pressed bar_ in hand clamps it; an _empty hand_ takes out what is clamped. Funnels, chutes and '
            'hoppers do the same.'),
        'block.esoterra_core.sintering_clamp.tooltip.condition2': 'Too little power',
        'block.esoterra_core.sintering_clamp.tooltip.behaviour2': (
            'The bar loses its heat as fast as it gains it and never sinters: _1 kW_ for molybdenum, _2 kW_ for '
            'tungsten.'),
        'esoterra_core.goggles.sintering_clamp.empty': 'Nothing clamped',
        'esoterra_core.goggles.sintering_clamp.bar': 'Clamped: %s',
        'esoterra_core.goggles.sintering_clamp.done': 'Sintered: take it out',
        'esoterra_core.goggles.sintering_clamp.progress': 'Sintering: %s%% at %s kW',
        'esoterra_core.goggles.sintering_clamp.short': 'Needs %s kW, drawing %s kW',
        'esoterra_core.jei.sintering': 'Sintering',
        'esoterra_core.jei.sintering.energy': '%s kJ through the bar',
        'esoterra_core.jei.sintering.power': 'At %s kW or more',
        'esoterra_core.jei.sintering.glows': 'Below that, it only glows: its heat leaks away as fast as it comes',
        # the gases
        'entity.esoterra_core.carbon_monoxide_cloud': 'Carbon Monoxide',
        'entity.esoterra_core.nickel_carbonyl_cloud': 'Nickel Carbonyl',
        'entity.esoterra_core.fluorine_cloud': 'Fluorine',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
