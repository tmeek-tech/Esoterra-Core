"""
What the graphite pile is for, beyond its elements (0.133.0, card 117's pick; design/periodic-table.md's table of uses:
"Nuclear battery | Pu, Te | power with no fuel, for the moon" and "Polonium heater | Po | heat with no fuel, for a few
months"), on the picks of cards 118 to 128 (project memory, element-goal-stage-10-uses):

  plutonium-238   (cards 118, 123) a neptunium button sealed in aluminium is a target: pushed through a pile, each
                  neutron it takes makes it plutonium-238, as Oak Ridge's reactor makes NASA's from neptunium targets
                  today. Dissolved in hot nitric acid, a bank parts the plutonium-238 from the neptunium the neutrons
                  missed; the liquor boiled dry is the oxide, pressed and sintered into a pellet that glows by its own
                  heat, sealed in iridium and packed in graphite for a heat source, as a GPHS module's are
  thermocouples   (card 122) lead and tellurium sealed in a vacuum over a Hot fire fuse into lead telluride, as it is
                  made in sealed, evacuated quartz; hot-pressed with iodine it is N-type, with sodium P-type, and an N
                  and a P leg under a copper strap are a thermoelectric couple
  the generator   (cards 119 to 121, 124; RtgBlockEntity) four couples round a steel core, aluminium fins at its corners:
                  56 V behind 6.3 ohms, about 124 W to a load taking 28 V, as Curiosity's gives about 110 W at 28 V.
                  Its heat source is set in by hand where it stands and taken out by a wrench; each finned side against
                  anything solid costs a quarter of its power; it is as radioactive as its heat source
  the heater      (cards 125 to 127; PoloniumHeaterBlockEntity) polonium beads set into a steel drum, up to four beads'
                  worth: Searing over two, Hot over one, Warm over half a bead, falling as polonium halves every 138
                  game days; broken, it keeps its polonium

art_pile_uses.py draws the pictures, gen_chem_items.py the oxide and lead telluride; this file writes the models, recipes,
tags, loot, radioactivity, Ponder structures and text. gen_assets.py calls run() after gen_pile, passing itself.
"""
import gen_chem_items
import gen_decor as D
import gen_pile as P
import gen_uranium as U
import gen_vacuum as V

G = None  # gen_assets, set by run()

# drawn as the chemicals' items are (gen_chem_items), and by hand (art_pile_uses)
DRAWN = ['plutonium_238_oxide', 'lead_telluride']
HAND = ['neptunium_target', 'irradiated_neptunium_target', 'pressed_plutonium_238_pellet', 'plutonium_238_pellet',
        'plutonium_238_heat_source', 'n_type_lead_telluride_leg', 'p_type_lead_telluride_leg', 'thermoelectric_couple']

# ---- the chemistry, in mB. What the bank finds in a pass of a neptunium target's liquor, in the order it leaves the
# bank, and the cells between outlets: plutonium-238 at the first cell, the neptunium the neutrons missed at the third,
# to go round again, the fission waste at the fourth (card 118). A target is worth two fifths of a pellet, so a heat
# source takes about one neptunium button for good, the rest coming back
NEPTUNIUM_TARGET = [('plutonium_238_liquor', 40, 0), ('neptunium_liquor', 60, 1), ('fission_waste_liquor', 15, 0)]
# what a neptunium target takes of the pile's neutrons, MJ (IrradiatingRecipe): neptunium-237 catches them readily
FLUENCE = 100
# plutonium-238 liquor boiled dry into an oxide
PER_OXIDE = 100
# the sodium a P leg's lead telluride is pressed with, mB
SODIUM = 10
# the heaters' heats, as their block states name them (PoloniumHeaterBlock.HEAT)
HEATS = ['cold', 'warm', 'hot', 'searing']

# ---- radiation (card 121): what each gives at a block away, a dose a second (radiation/Radioactivity). A heat source
# beside you builds your radiation to about a third (Radiation: 0.767 fills); a bare pellet is worse, the iridium round
# a heat source's stopping its pellet's alphas
ITEMS = {
    'esoterra_core:neptunium_target': 0.01,
    'esoterra_core:irradiated_neptunium_target': 3.0,
    'esoterra_core:plutonium_238_oxide': 0.4,
    'esoterra_core:pressed_plutonium_238_pellet': 0.4,
    'esoterra_core:plutonium_238_pellet': 0.5,
    'esoterra_core:plutonium_238_heat_source': 0.25,
}
FLUIDS = {
    'esoterra_core:neptunium_target_liquor': 12.0,
    'esoterra_core:plutonium_238_liquor': 4.0,
}


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    data()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    for name in DRAWN:
        G.save_png(gen_chem_items.texture(name), G.asset('textures', 'item', name + '.png'))


def items():
    """Every plain item this file adds (the neptunium target is a target, with its own class)."""
    return DRAWN + HAND


# ------------------------------------------------------------------------------------------------ models

def face(tex, uv=None, cull=None):
    f = {'texture': tex}
    if uv is not None:
        f['uv'] = uv
    if cull:
        f['cullface'] = cull
    return f


# the generator's straight and diagonal fins: how far a fin reaches from the middle, and the diagonal fins' half length
# (they stand out from the core's corners, at 45 degrees, as far as the straight ones from its sides)
FIN_REACH, DIAGONAL_HALF = 7, 8.5
# its core, a square column six pixels across, and its end rings, ten
CORE, RING = (5, 11), (3, 13)
# its terminals' collars and studs on its top ring, where RtgBlock's terminals are: + to the west, - to the east
TERMINALS = [((3, 14, 7), (5, 15, 9)), ((11, 14, 7), (13, 15, 9))]


def generator_elements(lit):
    """
    The Radioisotope Generator (RtgBlock): a slate grey core between two steel end rings, eight fins standing out of it
    (four from its sides, four from its corners at 45 degrees, as Curiosity's has eight), the terminals' collars on its
    top beside the sight port, which glows while a heat source is in. Only faces that can be seen are drawn.
    """
    body, fin, ring, top, port, term = '#body', '#fin', '#ring', '#top', '#port', '#terminal'
    lo, hi = RING
    out = [
        # the bottom ring: its sides and its top, round the core's foot
        {'from': [lo, 0, lo], 'to': [hi, 1, hi], 'faces': {
            **{d: face(ring, [lo, 0, hi, 1]) for d in ('north', 'south', 'east', 'west')},
            'up': face(ring, [lo, lo, hi, hi]), 'down': face(ring, [lo, lo, hi, hi], cull='down')}},
        # the core, its sides only: the rings cover its ends
        {'from': [CORE[0], 1, CORE[0]], 'to': [CORE[1], 13, CORE[1]], 'faces': {
            d: face(body) for d in ('north', 'south', 'east', 'west')}},
    ]
    # the straight fins: a plate along x through the core, and one along z
    span = [8 - FIN_REACH, 8 + FIN_REACH]
    broad = [8 - FIN_REACH, 1, 8 + FIN_REACH, 13]
    edge, top_edge, foot = [0, 1, 1, 13], [span[0], 0, span[1], 1], [span[0], 15, span[1], 16]
    out.append({'from': [span[0], 1, 7.5], 'to': [span[1], 13, 8.5], 'faces': {
        'north': face(fin, broad), 'south': face(fin, broad), 'east': face(fin, edge), 'west': face(fin, edge),
        'up': face(fin, top_edge), 'down': face(fin, foot)}})
    out.append({'from': [7.5, 1, span[0]], 'to': [8.5, 13, span[1]], 'faces': {
        'east': face(fin, broad), 'west': face(fin, broad), 'north': face(fin, edge), 'south': face(fin, edge),
        'up': face(fin, top_edge), 'down': face(fin, foot)}})
    # the diagonal fins: the same plate, longer, turned 45 degrees each way about the middle
    for angle in (45, -45):
        out.append({'from': [8 - DIAGONAL_HALF, 1, 7.5], 'to': [8 + DIAGONAL_HALF, 13, 8.5],
                    'rotation': {'angle': angle, 'axis': 'y', 'origin': [8, 8, 8]},
                    'faces': {'north': face(fin, [0, 1, 16, 13]), 'south': face(fin, [0, 1, 16, 13]),
                              'east': face(fin, edge), 'west': face(fin, edge),
                              'up': face(fin, [0, 0, 16, 1]), 'down': face(fin, [0, 15, 16, 16])}})
    # the top ring, its face bolted at its corners round the core's end
    out.append({'from': [lo, 13, lo], 'to': [hi, 14, hi], 'faces': {
        **{d: face(ring, [lo, 0, hi, 1]) for d in ('north', 'south', 'east', 'west')},
        'up': face(top), 'down': face(ring, [lo, lo, hi, hi])}})
    # the sight port: a collar of steel round its glass, which glows while a heat source is in
    port_element = {'from': [6, 14, 6], 'to': [10, 14.25, 10], 'faces': {
        **{d: face(top, [6, 3, 10, 3.25]) for d in ('north', 'south', 'east', 'west')}, 'up': face(port)}}
    if lit:
        port_element['forge_data'] = {'block_light': 15, 'sky_light': 15}
    out.append(port_element)
    # the terminals: a collar each, red for + and blue for -, under a copper stud (the Flow Cell's)
    for ((x0, y0, z0), (x1, y1, z1)), row in zip(TERMINALS, (0, 4)):
        out.append({'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': dict(
            {d: face(term, [0, row, 2, row + 1]) for d in ('north', 'south', 'east', 'west')},
            up=face(term, [2, row, 4, row + 2]))})
        cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
        out.append({'from': [cx - 0.5, y1, cz - 0.5], 'to': [cx + 0.5, y1 + 1, cz + 0.5], 'faces': dict(
            {d: face(term, [0, 8, 1, 9]) for d in ('north', 'south', 'east', 'west')}, up=face(term, [1, 8, 2, 9]))})
    return out


def heater_elements(glowing):
    """
    The polonium heater (PoloniumHeaterBlock): a steel drum a block whole, so a basin or boiler stands square on it,
    with a round window half a pixel proud of each side, its glass and the capsule behind it full bright while warm.
    """
    side, window = '#side', '#window'
    out = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {
        **{d: face(side, cull=d) for d in ('north', 'south', 'east', 'west')},
        'up': face('#top', cull='up'), 'down': face('#bottom', cull='down')}}]
    # the frame's thin sides, the colour of the frame round the window on the side texture: lit above and to the left
    # (row and column 3), shaded below and to the right (row and column 12)
    lit_rim, shaded_rim = face(side, [4, 3, 12, 3.5]), face(side, [12, 4, 12.5, 12])
    for facing, (frm, to) in {
            'north': ([4, 4, -0.5], [12, 12, 0]), 'south': ([4, 4, 16], [12, 12, 16.5]),
            'west': ([-0.5, 4, 4], [0, 12, 12]), 'east': ([16, 4, 4], [16.5, 12, 12])}.items():
        across = ('east', 'west') if facing in ('north', 'south') else ('north', 'south')
        thin = {'up': lit_rim, 'down': shaded_rim, across[0]: shaded_rim, across[1]: lit_rim}
        element = {'from': frm, 'to': to, 'faces': dict(thin, **{facing: face(window, [4, 4, 12, 12], cull=facing)})}
        if glowing:
            element['forge_data'] = {'block_light': 15, 'sky_light': 15}
        out.append(element)
    return out


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})

    # the generator, empty and loaded
    textures = {'body': 'esoterra_core:block/radioisotope_generator_body',
                'fin': 'esoterra_core:block/radioisotope_generator_fin',
                'ring': 'esoterra_core:block/radioisotope_generator_ring',
                'top': 'esoterra_core:block/radioisotope_generator_top',
                'terminal': 'esoterra_core:block/flow_cell_terminals',
                'particle': 'esoterra_core:block/radioisotope_generator_body'}
    for loaded, look in (('false', ''), ('true', '_loaded')):
        lit = loaded == 'true'
        D.model('radioisotope_generator' + look, {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': dict(textures, port='esoterra_core:block/radioisotope_generator_port' + ('_lit' if lit else '')),
            'elements': generator_elements(lit)})
    D.states('radioisotope_generator', {'variants': {
        f'loaded={loaded}': {'model': 'esoterra_core:block/radioisotope_generator' + look}
        for loaded, look in (('false', ''), ('true', '_loaded'))}})
    D.item_model('radioisotope_generator', {'parent': 'esoterra_core:block/radioisotope_generator'})

    # the heater, by its heat
    for heat in HEATS:
        D.model(f'polonium_heater_{heat}', {
            'parent': 'minecraft:block/block',
            'textures': {'side': 'esoterra_core:block/polonium_heater_side',
                         'top': 'esoterra_core:block/polonium_heater_top',
                         'bottom': 'esoterra_core:block/polonium_heater_bottom',
                         'window': f'esoterra_core:block/polonium_heater_window_{heat}',
                         'particle': 'esoterra_core:block/polonium_heater_side'},
            'elements': heater_elements(heat != 'cold')})
    D.states('polonium_heater', {'variants': {
        f'heat={heat}': {'model': f'esoterra_core:block/polonium_heater_{heat}'} for heat in HEATS}})
    D.item_model('polonium_heater', {'parent': 'esoterra_core:block/polonium_heater_cold'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    # the generator's heat source drops by itself when it is broken (RtgBlockEntity.destroy)
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'radioisotope_generator.json'),
                 G.loot_self('radioisotope_generator'))
    # the heater keeps its polonium (card 127): what it held and since when, which it goes on losing in the pocket
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'polonium_heater.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': 'esoterra_core:polonium_heater', 'functions': [{
                       'function': 'minecraft:copy_nbt', 'source': 'block_entity',
                       'ops': [{'source': 'Worth', 'target': 'BlockEntityTag.Worth', 'op': 'replace'},
                               {'source': 'Since', 'target': 'BlockEntityTag.Since', 'op': 'replace'}]}]}]}],
        'random_sequence': 'esoterra_core:blocks/polonium_heater'})


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:radioisotope_generator',
                                                          'esoterra_core:polonium_heater'])


def data():
    G.write_json(G.data('esoterra_core', 'radioactivity', 'pile_uses.json'), {'items': ITEMS, 'fluids': FLUIDS})


def recipes():
    item = G.item
    tag = lambda name: {'tag': name}
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    mr = lambda name, count=1: item(f'esoterra_core:{name}', count)
    shapeless = lambda name, ingredients, result: G.recipe(f'crafting/{name}', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ingredients, 'result': result})
    hot_pressing = lambda name, ingredients, result: G.recipe(f'compacting/{name}', {
        'type': 'create:compacting', 'heatRequirement': 'heated', 'ingredients': ingredients, 'results': [result]})
    aluminium, steel = tag('forge:plates/aluminium'), tag('forge:plates/steel')

    # ---- plutonium-238 (cards 118, 123): neptunium sealed in aluminium, pushed through a pile, dissolved in hot nitric
    # acid and parted in the bank; the liquor boiled dry to the oxide, pressed, sintered, and the pellet sealed in
    # iridium and packed in graphite
    shapeless('neptunium_target', [mr('neptunium_button'), aluminium], mr('neptunium_target'))
    G.recipe('irradiating/neptunium_target', {
        'type': 'esoterra_core:irradiating', 'ingredients': [mr('neptunium_target')],
        'results': [mr('irradiated_neptunium_target')], 'fluence': FLUENCE, 'min_flux': 0})
    G.recipe('mixing/neptunium_target_liquor', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [mr('irradiated_neptunium_target'), fluid('nitric_acid', P.PASS)],
        'results': [fluid('neptunium_target_liquor', P.PASS)]})
    P.bank('neptunium_target_liquor', NEPTUNIUM_TARGET)
    G.recipe('boiling/plutonium_238_oxide', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [fluid('plutonium_238_liquor', PER_OXIDE)], 'results': [mr('plutonium_238_oxide')]})
    G.recipe('compacting/pressed_plutonium_238_pellet', {
        'type': 'create:compacting', 'ingredients': [mr('plutonium_238_oxide')],
        'results': [mr('pressed_plutonium_238_pellet')]})
    G.recipe('sintering/plutonium_238_pellet', {
        'type': 'esoterra_core:sintering', 'energy': 100000, 'min_power': 2000,
        'ingredients': [mr('pressed_plutonium_238_pellet')], 'results': [mr('plutonium_238_pellet')]})
    shapeless('plutonium_238_heat_source', [mr('plutonium_238_pellet'), mr('iridium_sponge'), mr('graphite_block')],
              mr('plutonium_238_heat_source'))

    # ---- thermocouples (card 122): lead and tellurium sealed in a vacuum over a Hot fire melt together into lead
    # telluride; pressed hot with iodine it is N-type, with sodium P-type; a leg of each under a copper strap
    G.recipe('vacuum_sealing/lead_telluride', {
        'type': 'esoterra_core:vacuum_sealing', 'ingredients': [tag('forge:ingots/lead'), mr('tellurium')],
        'results': [mr('lead_telluride', 2)], 'min_speed': V.BULB, 'heat': 'hot', 'processingTime': V.SEAL_TICKS})
    hot_pressing('n_type_lead_telluride_leg', [mr('lead_telluride'), mr('iodine')], mr('n_type_lead_telluride_leg', 2))
    hot_pressing('p_type_lead_telluride_leg', [mr('lead_telluride'), fluid('molten_sodium', SODIUM)],
                 mr('p_type_lead_telluride_leg', 2))
    shapeless('thermoelectric_couple', [mr('n_type_lead_telluride_leg'), mr('p_type_lead_telluride_leg'),
                                        tag('forge:plates/copper')], mr('thermoelectric_couple'))

    # ---- the generator (cards 119 to 121): four couples round a steel core, aluminium fins at its corners; and the
    # heater (card 125): a steel drum with a window each side
    G.recipe('crafting/radioisotope_generator', {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': ['ATA', 'TST', 'ATA'],
        'key': {'A': aluminium, 'T': mr('thermoelectric_couple'), 'S': steel},
        'result': mr('radioisotope_generator')})
    G.recipe('crafting/polonium_heater', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'G G', 'SSS'],
        'key': {'S': steel, 'G': item('minecraft:glass_pane')}, 'result': mr('polonium_heater')})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    radioisotope_generator/intro (RtgScenes.intro): a generator in the middle of a plate five across, empty, and two
    blocks of stone bricks beside it, against its south and east fins (behind it from the camera), for the scene to
    show and take away.

    polonium_heater/intro (RtgScenes.heater): a heater in the middle of a plate five across, cold, and a basin on it.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('esoterra_core:radioisotope_generator', {'loaded': 'false'},
                    {'id': ('string', 'esoterra_core:radioisotope_generator')})
    for pos in ((2, 1, 3), (3, 1, 2)):
        b[pos] = ('minecraft:stone_bricks', {})
    G.lamp_post(b, 0, 4)
    G.save_structure('radioisotope_generator/intro', (5, 4, 5), b)

    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('esoterra_core:polonium_heater', {'heat': 'cold'}, {'id': ('string', 'esoterra_core:polonium_heater')})
    b[(2, 2, 2)] = ('create:basin', {'facing': 'down'}, {'id': ('string', 'create:basin')})
    G.lamp_post(b, 0, 4)
    G.save_structure('polonium_heater/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

NAMES = {
    'neptunium_target': 'Neptunium Target', 'irradiated_neptunium_target': 'Irradiated Neptunium Target',
    'plutonium_238_oxide': 'Plutonium-238 Oxide', 'pressed_plutonium_238_pellet': 'Pressed Plutonium-238 Pellet',
    'plutonium_238_pellet': 'Plutonium-238 Pellet', 'plutonium_238_heat_source': 'Plutonium-238 Heat Source',
    'lead_telluride': 'Lead Telluride', 'n_type_lead_telluride_leg': 'N-Type Lead Telluride Leg',
    'p_type_lead_telluride_leg': 'P-Type Lead Telluride Leg', 'thermoelectric_couple': 'Thermoelectric Couple',
}
BLOCK_NAMES = {'radioisotope_generator': 'Radioisotope Generator', 'polonium_heater': 'Polonium Heater'}


def lang():
    text = {f'block.esoterra_core.{name}': shown for name, shown in BLOCK_NAMES.items()}
    for name, shown in NAMES.items():
        text[f'item.esoterra_core.{name}'] = shown
    # the liquors' names, which chemical_lang would write "Plutonium 238 Liquor"
    for kind in ('fluid', 'block'):
        text[f'{kind}.esoterra_core.plutonium_238_liquor'] = 'Plutonium-238 Liquor'
    text['item.esoterra_core.plutonium_238_liquor_bucket'] = 'Plutonium-238 Liquor Bucket'
    tip = lambda name, line, kind='item': text.__setitem__(f'{kind}.esoterra_core.{name}.tooltip.summary', line)
    rule = lambda name, n, condition, behaviour, kind='block': text.update({
        f'{kind}.esoterra_core.{name}.tooltip.condition{n}': condition,
        f'{kind}.esoterra_core.{name}.tooltip.behaviour{n}': behaviour})

    # ---- plutonium-238
    tip('neptunium_target', (
        'Push it through a pile in place of a slug: each neutron it takes turns a neptunium atom into _plutonium-238_.'))
    tip('irradiated_neptunium_target', 'Dissolve it in hot _nitric acid_, and part it in a separation bank.')
    tip('plutonium_238_oxide', 'Warm in the hand. _Press_ it into a pellet.')
    tip('pressed_plutonium_238_pellet', 'Sinter it in a _Sintering Clamp_.')
    tip('plutonium_238_pellet', (
        'Plutonium-238 halves every _88 years_, giving off so much heat as it does that a pellet glows by itself. Seal '
        'it in _iridium_ and pack it in _graphite_ for a heat source.'))
    tip('plutonium_238_heat_source', (
        'A pellet sealed in _iridium_ and packed in _graphite_, which hold it whole through a fire or a fall. Set it '
        'into a _Radioisotope Generator_.'))

    # ---- thermocouples
    tip('lead_telluride', (
        'Hot-press it with a pinch of _iodine_ for _N-type_ legs, or with a little _molten sodium_ for _P-type_.'))
    tip('n_type_lead_telluride_leg', (
        'Lead telluride whose current is carried by spare _electrons_. With a _P-type_ leg and a _copper sheet_, it '
        'makes a thermoelectric couple.'))
    tip('p_type_lead_telluride_leg', (
        'Lead telluride whose current is carried by _holes_, the gaps where electrons are missing. With an _N-type_ '
        'leg and a _copper sheet_, it makes a thermoelectric couple.'))
    tip('thermoelectric_couple', (
        'Heat the copper end and cool the other, and a current flows: the _Seebeck effect_, found in 1821. Curiosity\'s '
        'generator on Mars carries _768_ of them.'))

    # ---- the generator
    tip('radioisotope_generator', (
        'Power with _no fuel_ and no moving parts: a _plutonium-238_ heat source\'s heat, run through _lead telluride_ '
        'thermocouples to its fins, makes a current. About _124 W_, for good.'), 'block')
    rule('radioisotope_generator', 1, 'A heat source in hand', (
        'Sets it in, by hand, as Apollo\'s crews fuelled theirs on the moon. A _wrench_ takes it out again.'))
    rule('radioisotope_generator', 2, 'Its fins', (
        'Its heat goes out through its _four_ finned sides. Each side against anything _solid_ sheds none, and costs a '
        '_quarter_ of its power.'))
    rule('radioisotope_generator', 3, 'Wired', (
        'Wire its _+_ and _-_ terminals as you would a _Battery\'s_. It gives the most, _124 W_, to a load that takes '
        '_28 V_, as Curiosity\'s generator does.'))
    rule('radioisotope_generator', 4, 'Loaded', (
        '_Mildly_ radioactive: beside it, your radiation builds to about a _third_; two blocks off, hardly at all.'))
    text.update({
        'esoterra_core.goggles.rtg.empty': 'No heat source: set one in by hand',
        'esoterra_core.goggles.rtg.heat': 'Heat source: %s of heat',
        'esoterra_core.goggles.rtg.fins': 'Fins clear: %s of 4',
        'esoterra_core.goggles.rtg.smothered': 'Every fin is blocked: with nowhere for its heat to go, it makes nothing',
        'esoterra_core.goggles.rtg.most': 'Gives at most %s, at %s V',
        'esoterra_core.goggles.rtg.giving': 'Giving %s at %s V',
        'esoterra_core.goggles.rtg.idle': 'Nothing drawing on it: %s V',
        'esoterra_core.rtg.full': 'It has a heat source in already: a wrench takes it out',
    })

    # ---- the heater
    tip('polonium_heater', (
        'Heat with _no fuel_ and _no power_. Set _polonium beads_ into it and whatever stands on it, a _basin_, a '
        '_boiler_ or a _Furnace_, is heated as by a fire.'), 'block')
    rule('polonium_heater', 1, 'Its heat', (
        'Over _two_ beads\' worth it is _Searing_, over _one_ _Hot_, over _half_ a bead _Warm_. It holds _four_.'))
    rule('polonium_heater', 2, 'Fading', (
        'Polonium halves every _138 days_, by the world\'s clock, in the heater or out of it: four fresh beads stay '
        '_Searing_ for 138 days, then _Hot_, then _Warm_. Top it up as it fades.'))
    rule('polonium_heater', 3, 'Broken', (
        'It keeps its polonium, still fading. Its steel stops nearly all the rays: it gives off a _hundredth_ of what '
        'its beads would.'))
    text.update({
        'esoterra_core.goggles.polonium_heater.empty': 'No polonium: set beads into it',
        'esoterra_core.goggles.polonium_heater.worth': 'Polonium: %s of %s beads\' worth',
        'esoterra_core.goggles.polonium_heater.spent': 'Too little left to warm anything',
        'esoterra_core.goggles.polonium_heater.next': 'Down to %s in %s days',
        'esoterra_core.goggles.polonium_heater.halves': 'Polonium halves every %s days',
        'esoterra_core.polonium_heater.full': 'Full: room for another bead in %s days',
        'esoterra_core.polonium_heater.holds': 'Holds %s beads\' worth:',
    })

    # ---- JEI
    text.update({
        'esoterra_core.jei.info.rtg': (
            'A Radioisotope Generator turns a plutonium-238 heat source\'s heat straight into power through its '
            'thermocouples, with no fuel and no moving parts: about 124 W for good, the most at 28 V. Set the heat '
            'source in by hand, and take it out with a wrench. Its fins must shed the heat: each of its four sides '
            'against something solid costs a quarter of its power. On the moon, where nothing burns and the sun sets, '
            'it keeps the lights on.'),
        'esoterra_core.jei.info.polonium_heater': (
            'Polonium beads set into a Polonium Heater heat whatever stands on it as a fire would: Searing over two '
            'beads\' worth, Hot over one, Warm over half a bead, up to four. Polonium halves every 138 days, so it '
            'cools a step about every 138 days: top it up as it fades. Broken, it keeps its polonium.'),
    })

    # ---- the liquors' buckets
    text['item.esoterra_core.neptunium_target_liquor_bucket.tooltip.summary'] = (
        'A bank of _3_ separation cells parts out _plutonium-238_ and the _neptunium_ the neutrons missed.')
    text['item.esoterra_core.plutonium_238_liquor_bucket.tooltip.summary'] = (
        'Boil it dry in a basin over heat into _plutonium-238 oxide_.')
    buckets = {f'item.esoterra_core.{name.split(":")[1]}_bucket': activity for name, activity in FLUIDS.items()}
    radioactive = {f'item.{name.replace(":", ".")}': activity for name, activity in ITEMS.items()}
    stacks = {'item.esoterra_core.plutonium_238_heat_source': 16}

    # what the bead and the neptunium button are for now, after the line gen_pile gave each
    uses = [('item.esoterra_core.polonium_bead', 'In a Polonium Heater',
             'Its heat warms whatever stands on the heater, with no fuel, for a few months.'),
            ('item.esoterra_core.neptunium_button', 'Sealed in aluminium',
             'A target: a pile turns it into _plutonium-238_, the heat a _Radioisotope Generator_ runs on.')]

    def merge(obj):
        obj.update(text)
        for key, condition, behaviour in uses:
            n = 1
            while obj.get(f'{key}.tooltip.condition{n}') not in (None, condition):
                n += 1
            obj[f'{key}.tooltip.condition{n}'] = condition
            obj[f'{key}.tooltip.behaviour{n}'] = behaviour
        for table, stack in ((radioactive, 64), (buckets, 1)):
            for key, activity in table.items():
                n = 1
                while obj.get(f'{key}.tooltip.condition{n}') not in (None, 'Radioactive'):
                    n += 1
                obj[f'{key}.tooltip.condition{n}'] = 'Radioactive'
                obj[f'{key}.tooltip.behaviour{n}'] = U.how_radioactive(activity, stacks.get(key, stack))

    D.merge_json(G.asset('lang', 'en_us.json'), merge)
