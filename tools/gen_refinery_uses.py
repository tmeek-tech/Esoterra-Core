"""
What stage 4's elements are for (0.125.0, card 40's pick; design/periodic-table.md, card 6's table of uses): the
vanadium flow battery and the germanium transistor. art_refinery_uses.py draws their pictures; this file writes their
models, recipes, tags, loot, Ponder structure and text. gen_assets.py calls run() after gen_refinery, passing itself.

  the flow battery   vanadium oxide, sulfuric acid and sulfur dioxide stirred in a vat make vanadium electrolyte,
                     vanadyl sulfate in the acid (V2O5 + SO2 + H2SO4 -> 2 VOSO4 + H2O), one oxide a bucket (card 42).
                     A Flow Cell between two tanks of it takes the electrolyte for its charge, 120 Wh a bucket on each
                     side (card 41; FlowCellBlockEntity); its sight glasses show the four colours of vanadium's four
                     charges (card 43; FlowCellBlock.CHARGE)
  germanium          pulled into a single crystal in the Crystal Puller at Hot, out of a carbon crucible under hydrogen,
                     with a nugget of antimony for N-type or of gallium for P-type, as Teal and Little pulled the first
                     ones at Bell Labs in 1950; the crucible comes back from most pulls, where quartz cracks
                     (CrystalPullingRecipe.kept). A saw cuts a crystal into dies; indium dotted on an N die, or lead
                     with antimony on a P die, and fired Hot, alloys into it: a PNP or an NPN junction, which canned on
                     copper legs is the transistor Power Grid's boards take (card 44; GermaniumTransistorComponent,
                     card 45)
"""
import json

import gen_decor as D

G = None  # gen_assets, set by run()

# plain items, drawn by hand (art_refinery_uses)
ITEMS = ['unbaked_carbon_crucible', 'carbon_crucible', 'n_type_germanium_boule', 'p_type_germanium_boule',
         'n_type_germanium_die', 'p_type_germanium_die', 'indium_dotted_germanium_die',
         'lead_antimony_dotted_germanium_die', 'pnp_germanium_junction', 'npn_germanium_junction',
         'germanium_npn_transistor', 'germanium_pnp_transistor']
# the Flow Cell's charge, as its sight glasses show it (FlowCellBlock.CHARGE): 0 with no electrolyte, 1 flat to 5 full
CHARGES = range(6)
# its model faces north; the blockstate turns it to face the rest
TURNS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
# what a bucket of electrolyte takes: one vanadium oxide, and the sulfur dioxide that brings its vanadium down from
# five to four (card 42)
ELECTROLYTE, ELECTROLYTE_SO2 = 1000, 100
# the dies a saw cuts from a germanium crystal: a thin slice of it cut into small squares, as alloy transistors' were
DIES_PER_BOULE = 32
# how often a carbon crucible comes back from a pull: it wears, a little each time, and lasts about five
KEPT = 0.8
# the Ponder scene's tanks: two blocks of Create's fluid tank on each side, each block 8 buckets, full
TANK_HEIGHT, TANK_FULL = 2, 16000


def run(gen):
    global G
    G = gen
    models()
    components()
    puller_partials()
    loot()
    tags()
    recipes()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ models

def face(tex, uv, cull=None, rotation=None):
    f = {'texture': tex, 'uv': uv}
    if cull:
        f['cullface'] = cull
    if rotation:
        f['rotation'] = rotation
    return f


def flow_cell_elements():
    """
    The Flow Cell, facing north (FlowCellBlock): two steel end plates, a pixel short of the block's front and back,
    clamp the stack of cells between them, held by four tie rods along its top and foot; a sight glass stands half a
    pixel proud over each half of the stack, front and back, and the two terminals stand on top, red for positive on
    the west (the cell's right, seen from the front) and blue for negative on the east, where FlowCellBlock's terminals
    are. Each face is drawn only where it can be seen (tools/zfight.py), and the plates' outer faces are culled against
    a block beside them, as a tank's is.
    """
    plate, stack, top, window, terminal = '#plate', '#stack', '#stack_top', '#window', '#terminal'
    edge, outer = [0, 1, 2, 15], [2, 1, 16, 15]
    rod = [2, 0, 14, 1]
    elements = []
    # the end plates
    for x0, x1, side in ((0, 2, 'west'), (14, 16, 'east')):
        elements.append({'from': [x0, 0, 1], 'to': [x1, 14, 15], 'faces': {
            'north': face(plate, edge), 'south': face(plate, edge), side: face(plate, outer, cull=side),
            'up': face(plate, edge), 'down': face(plate, edge, cull='down')}})
    # the stack: its front and back, and its top and foot between the rods
    elements.append({'from': [2, 1, 2], 'to': [14, 13, 14], 'faces': {
        'north': {'texture': stack}, 'south': {'texture': stack}, 'up': {'texture': top},
        'down': {'texture': top}}})
    # the tie rods, along the stack's top and foot at its front and back, from plate to plate
    for y0, y1, lid in ((13, 14, 'up'), (0, 1, 'down')):
        for z0, z1 in ((2, 3), (13, 14)):
            faces = {'north': face(plate, rod), 'south': face(plate, rod),
                     lid: face(plate, rod, cull='down' if lid == 'down' else None)}
            elements.append({'from': [2, y0, z0], 'to': [14, y1, z1], 'faces': faces})
    # the sight glasses: from the front, negative on the left (the east) and positive on the right; from the back the
    # other way round, so the back's pick the other half of their picture
    rim = {'east': face(window, [0, 0, 0.5, 4]), 'west': face(window, [0, 0, 0.5, 4]),
           'up': face(window, [0, 0, 4, 0.5]), 'down': face(window, [0, 0, 4, 0.5])}
    for x0, glass in ((9, [3, 6, 7, 10]), (3, [9, 6, 13, 10])):
        elements.append({'from': [x0, 6, 1.5], 'to': [x0 + 4, 10, 2], 'faces': dict(rim, north=face(window, glass))})
    for x0, glass in ((3, [9, 6, 13, 10]), (9, [3, 6, 7, 10])):
        elements.append({'from': [x0, 6, 14], 'to': [x0 + 4, 10, 14.5], 'faces': dict(rim, south=face(window, glass))})
    # the terminals: a collar each, red and blue, under a copper stud
    for x0, row in ((3, 0), (11, 4)):
        sides = {d: face(terminal, [0, row, 2, row + 2]) for d in ('north', 'south', 'east', 'west')}
        elements.append({'from': [x0, 13, 7], 'to': [x0 + 2, 15, 9],
                         'faces': dict(sides, up=face(terminal, [2, row, 4, row + 2]))})
        studs = {d: face(terminal, [0, 8, 1, 9]) for d in ('north', 'south', 'east', 'west')}
        elements.append({'from': [x0 + 0.5, 15, 7.5], 'to': [x0 + 1.5, 16, 8.5],
                         'faces': dict(studs, up=face(terminal, [1, 8, 2, 9]))})
    return elements


def models():
    for name in ITEMS:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    D.model('flow_cell', {
        'parent': 'minecraft:block/block',
        'textures': {'plate': 'esoterra_core:block/flow_cell_plate', 'stack': 'esoterra_core:block/flow_cell_stack',
                     'stack_top': 'esoterra_core:block/flow_cell_stack_top',
                     'terminal': 'esoterra_core:block/flow_cell_terminals',
                     'window': 'esoterra_core:block/flow_cell_window_0',
                     'particle': 'esoterra_core:block/flow_cell_plate'},
        'elements': flow_cell_elements()})
    for charge in CHARGES:
        D.model(f'flow_cell_{charge}', {'parent': 'esoterra_core:block/flow_cell',
                                        'textures': {'window': f'esoterra_core:block/flow_cell_window_{charge}'}})
    variants = {}
    for facing, turn in TURNS.items():
        for charge in CHARGES:
            variant = {'model': f'esoterra_core:block/flow_cell_{charge}'}
            if turn:
                variant['y'] = turn
            variants[f'charge={charge},facing={facing}'] = variant
    D.states('flow_cell', {'variants': variants})
    # in the hand, flat: green and blue, the electrolyte in the glasses but no charge
    D.item_model('flow_cell', {'parent': 'esoterra_core:block/flow_cell_1'})


def components():
    """
    The transistors on a circuit board, at Power Grid's scale, a board square to a unit: the top-hat can on its flanged
    base, round as two crossed boxes make it, banded in its colour, standing on three legs where Power Grid's BJT's
    are (models/component, keyed by the part's name); and which item is which part (powergrid/component_items).
    """
    t = '#0'
    side, narrow, lid = [0, 0, 4, 4], [0.5, 0, 3.5, 4], [4, 0, 8, 4]
    rim_side, rim_top, leg = [0, 4, 4, 5], [8, 0, 12, 4], [12, 0, 13, 2]
    for kind in ('npn', 'pnp'):
        name = f'germanium_{kind}'
        legs = [{'name': name, 'from': frm, 'to': to,
                 'faces': {'north': face(t, leg), 'south': face(t, leg)}}
                for name, frm, to in (('base', [1, 0, 1.5], [2, 1, 1.5]), ('emitter', [0, 0, 0.5], [1, 1, 0.5]),
                                      ('collector', [2, 0, 0.5], [3, 1, 0.5]))]
        G.write_json(G.asset('models', 'component', name + '.json'), {
            'textures': {'0': f'esoterra_core:block/component/{name}',
                         'particle': f'esoterra_core:block/component/{name}'},
            'elements': [
                {'name': 'base', 'from': [0.25, 1, 0], 'to': [2.75, 1.25, 2],
                 'faces': {**{d: face(t, rim_side) for d in ('north', 'south', 'east', 'west')},
                           'up': face(t, rim_top), 'down': face(t, rim_top)}},
                {'name': 'can', 'from': [0.5, 1.25, 0.25], 'to': [2.5, 3.45, 1.75],
                 'faces': {'north': face(t, side), 'south': face(t, side), 'east': face(t, narrow),
                           'west': face(t, narrow), 'up': face(t, lid)}},
                {'name': 'can_round', 'from': [0.75, 1.25, 0.1], 'to': [2.25, 3.5, 1.9],
                 'faces': {'north': face(t, narrow), 'south': face(t, narrow), 'east': face(t, side),
                           'west': face(t, side), 'up': face(t, lid)}},
            ] + legs})
        G.write_json(G.data('esoterra_core', 'powergrid', 'component_items', name + '.json'),
                     {'item': f'esoterra_core:germanium_{kind}_transistor'})


def puller_partials():
    """
    The carbon crucible as CrystalPullerRenderer draws it: gen_silicon's quartz crucible (written before this file runs,
    gen_assets calling gen_silicon first), in carbon, cold or glowing the dull orange of germanium's Hot pull, its
    graphite cup glowing with it.
    """
    out = lambda name: G.asset('models', 'block', 'crystal_puller', name + '.json')
    for sfx, cup in (('', 'crystal_puller_susceptor'), ('_hot', 'crystal_puller_susceptor_red')):
        with open(out('crucible' + sfx)) as f:
            model = json.load(f)
        wall = f'esoterra_core:block/crystal_puller_carbon{sfx}'
        model['textures'] = {'susceptor': f'esoterra_core:block/{cup}', 'quartz': wall, 'particle': wall}
        G.write_json(out('carbon_crucible' + sfx), model)


# ------------------------------------------------------------------------------------------------ data

def loot():
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'flow_cell.json'), G.loot_self('flow_cell'))


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:flow_cell'])
    # germanium is as hard and brittle as silicon: a gold blade skates on it too (SawBlades.SAWN_AS_STONE)
    D.add_tag('esoterra_core', 'items', 'sawn_as_stone', ['esoterra_core:n_type_germanium_boule',
                                                          'esoterra_core:p_type_germanium_boule'])


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    shapeless = lambda path, ingredients, result: G.recipe(f'crafting/{path}', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ingredients,
        'result': item(f'esoterra_core:{result}')})

    # ---- the flow battery: the oxide's vanadium brought down from five to four by sulfur dioxide, in the acid
    # (V2O5 + SO2 + H2SO4 -> 2 VOSO4 + H2O), in a vat, as the gas wants keeping in
    G.recipe('vat_mixing/vanadium_electrolyte', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 200,
        'ingredients': [item('esoterra_core:vanadium_oxide'), fluid('sulfuric_acid', ELECTROLYTE),
                        fluid('sulfur_dioxide', ELECTROLYTE_SO2)],
        'results': [fluid('vanadium_electrolyte', ELECTROLYTE)]})
    # the Flow Cell: steel end plates, copper terminals, PVC frames round carbon electrodes, rubber gaskets
    G.recipe('crafting/flow_cell', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SWS', 'PEP', 'SRS'],
        'key': {'S': {'tag': 'forge:plates/steel'}, 'W': {'tag': 'forge:wires/copper'},
                'P': item('esoterra_core:pvc_sheet'), 'E': item('esoterra_core:carbon_electrode'),
                'R': item('esoterra_core:rubber')},
        'result': item('esoterra_core:flow_cell')})

    # ---- germanium: a carbon crucible, an electrode's coke and pitch pressed into a pot while soft, and baked
    G.recipe('pressing/unbaked_carbon_crucible', {
        'type': 'create:pressing', 'ingredients': [item('esoterra_core:unbaked_carbon_electrode')],
        'results': [item('esoterra_core:unbaked_carbon_crucible')]})
    G.firing('carbon_crucible', item('esoterra_core:unbaked_carbon_crucible'), 'esoterra_core:carbon_crucible', 'hot',
             300)
    # the crystal: pulled at Hot, as germanium melts at 938 C, under hydrogen, out of a crucible that mostly comes back
    for kind, dopant in (('n', 'antimony_nugget'), ('p', 'gallium_nugget')):
        G.recipe(f'crystal_pulling/{kind}_type_germanium_boule', {
            'type': 'esoterra_core:crystal_pulling', 'heat': 'hot', 'max_speed': 16, 'processingTime': 1200,
            'ingredients': [item('esoterra_core:germanium'), item('esoterra_core:germanium'),
                            item(f'esoterra_core:{dopant}'), item('esoterra_core:carbon_crucible'),
                            fluid('hydrogen', 250)],
            'results': [item(f'esoterra_core:{kind}_type_germanium_boule'),
                        dict(item('esoterra_core:carbon_crucible'), chance=KEPT)]})
        G.recipe(f'cutting/{kind}_type_germanium_boule', {
            'type': 'create:cutting', 'ingredients': [item(f'esoterra_core:{kind}_type_germanium_boule')],
            'processingTime': 400, 'results': [item(f'esoterra_core:{kind}_type_germanium_die', DIES_PER_BOULE)]})
    # the alloy junction (General Electric and RCA, 1951): a bead each side of the die, fired, dissolves a little of it
    # and freezes back out doped: indium makes P on an N die, antimony in lead N on a P die
    shapeless('indium_dotted_germanium_die', [item('esoterra_core:n_type_germanium_die'),
                                              {'tag': 'forge:nuggets/indium'}, {'tag': 'forge:nuggets/indium'}],
              'indium_dotted_germanium_die')
    shapeless('lead_antimony_dotted_germanium_die', [item('esoterra_core:p_type_germanium_die'),
                                                     item('esoterra_core:lead_nugget'),
                                                     item('esoterra_core:lead_nugget'),
                                                     item('esoterra_core:antimony_nugget')],
              'lead_antimony_dotted_germanium_die')
    G.firing('pnp_germanium_junction', item('esoterra_core:indium_dotted_germanium_die'),
             'esoterra_core:pnp_germanium_junction', 'hot', 100)
    G.firing('npn_germanium_junction', item('esoterra_core:lead_antimony_dotted_germanium_die'),
             'esoterra_core:npn_germanium_junction', 'hot', 100)
    # canned: copper legs and a can of iron
    for kind in ('npn', 'pnp'):
        shapeless(f'germanium_{kind}_transistor', [item(f'esoterra_core:{kind}_germanium_junction'),
                                                   {'tag': 'forge:wires/copper'}, item('minecraft:iron_nugget')],
                  f'germanium_{kind}_transistor')


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    flow_battery/intro, looked at from the north-west (FlowBatteryScenes): two tanks of Create's, two blocks high and
    full of vanadium electrolyte, at (2,1,1) and (2,1,3), and between them a Flow Cell at (2,1,2) facing west, toward
    the camera, so the north tank is its negative side and the south its positive; a second cell over it at (2,2,2),
    on the same two tanks.
    """
    b = {}
    G.plate(b, 5, 'plant')
    for z in (1, 3):
        controller = (2, 1, z)
        for y in range(1, 1 + TANK_HEIGHT):
            b[(2, y, z)] = ('create:fluid_tank', {'top': 'true' if y == TANK_HEIGHT else 'false',
                                                  'bottom': 'true' if y == 1 else 'false', 'shape': 'window'},
                            G.tank_nbt((2, y, z), controller, 1, TANK_HEIGHT, 'esoterra_core:vanadium_electrolyte',
                                       TANK_FULL))
    for y in (1, 2):
        b[(2, y, 2)] = ('esoterra_core:flow_cell', {'facing': 'west', 'charge': '0'})
    G.lamp_post(b, 0, 4)
    G.save_structure('flow_battery/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        # the flow battery
        'block.esoterra_core.flow_cell': 'Flow Cell',
        'block.esoterra_core.flow_cell.tooltip.summary': (
            'Half of a _vanadium flow battery_: the _tanks_ are the other half. Set it between _two tanks_ of '
            '_Vanadium Electrolyte_ and their electrolyte is its charge, _120 Wh a bucket_ on each side.'),
        'block.esoterra_core.flow_cell.tooltip.condition1': 'More cells on the same tanks',
        'block.esoterra_core.flow_cell.tooltip.behaviour1': (
            'More _power_ at once, from the _same charge_: the tanks hold the energy, and the cells only turn it '
            'into current.'),
        'block.esoterra_core.flow_cell.tooltip.condition2': 'Its sight glasses',
        'block.esoterra_core.flow_cell.tooltip.behaviour2': (
            '_Green and blue_ when flat, _violet and yellow_ when full: vanadium takes a different colour at each '
            'charge.'),
        'esoterra_core.goggles.flow_cell.same_tank': 'Both sides are the same tank: it needs one each side',
        'esoterra_core.goggles.flow_cell.negative': 'Negative side: %s mB of electrolyte',
        'esoterra_core.goggles.flow_cell.negative.none': 'Negative side: no tank',
        'esoterra_core.goggles.flow_cell.negative.empty': 'Negative side: no electrolyte',
        'esoterra_core.goggles.flow_cell.positive': 'Positive side: %s mB of electrolyte',
        'esoterra_core.goggles.flow_cell.positive.none': 'Positive side: no tank',
        'esoterra_core.goggles.flow_cell.positive.empty': 'Positive side: no electrolyte',
        'esoterra_core.goggles.flow_cell.charge': 'Charge: %s of %s Wh (%s%%)',
        'esoterra_core.goggles.flow_cell.shared': 'Shared by %s cells on these tanks',
        'item.esoterra_core.vanadium_electrolyte_bucket.tooltip.summary': (
            'Vanadium in _sulfuric acid_, blue as it comes. In tanks either side of a _Flow Cell_, it is the cell\'s '
            'charge: _120 Wh a bucket_.'),
        # germanium
        'item.esoterra_core.unbaked_carbon_crucible': 'Unbaked Carbon Crucible',
        'item.esoterra_core.unbaked_carbon_crucible.tooltip.summary': (
            'An _unbaked carbon electrode_ pressed into a pot while it is soft. _Fire_ it _Hot_ to bake it hard.'),
        'item.esoterra_core.carbon_crucible': 'Carbon Crucible',
        'item.esoterra_core.carbon_crucible.tooltip.summary': (
            'For pulling _germanium_ in a _Crystal Puller_. Molten germanium neither wets carbon nor takes anything '
            'from it, so the crucible comes back from _four pulls in five_.'),
        'item.esoterra_core.n_type_germanium_boule': 'N-Type Germanium Boule',
        'item.esoterra_core.n_type_germanium_boule.tooltip.summary': (
            'One crystal of germanium with a trace of _antimony_ through it. A _saw_ with any blade but soft _gold_ '
            f'cuts it into _{DIES_PER_BOULE} dies_.'),
        'item.esoterra_core.p_type_germanium_boule': 'P-Type Germanium Boule',
        'item.esoterra_core.p_type_germanium_boule.tooltip.summary': (
            'One crystal of germanium with a trace of _gallium_ through it. A _saw_ with any blade but soft _gold_ '
            f'cuts it into _{DIES_PER_BOULE} dies_.'),
        'item.esoterra_core.n_type_germanium_die': 'N-Type Germanium Die',
        'item.esoterra_core.n_type_germanium_die.tooltip.summary': (
            'A chip of _N-type_ germanium. Dot it with _indium_ for a _PNP_ transistor.'),
        'item.esoterra_core.p_type_germanium_die': 'P-Type Germanium Die',
        'item.esoterra_core.p_type_germanium_die.tooltip.summary': (
            'A chip of _P-type_ germanium. Dot it with _lead_ and a little _antimony_ for an _NPN_ transistor.'),
        'item.esoterra_core.indium_dotted_germanium_die': 'Indium-Dotted Germanium Die',
        'item.esoterra_core.indium_dotted_germanium_die.tooltip.summary': (
            'A bead of indium on each face of an N-type die. _Fired Hot_, each bead dissolves a little germanium and '
            'freezes back out of it _P-type_: P, N, P.'),
        'item.esoterra_core.lead_antimony_dotted_germanium_die': 'Lead-Dotted Germanium Die',
        'item.esoterra_core.lead_antimony_dotted_germanium_die.tooltip.summary': (
            'A bead of lead with _antimony_ in it on each face of a P-type die. _Fired Hot_, the antimony makes each '
            'face _N-type_: N, P, N. The lead only carries it.'),
        'item.esoterra_core.pnp_germanium_junction': 'PNP Germanium Junction',
        'item.esoterra_core.pnp_germanium_junction.tooltip.summary': (
            'A transistor but for its legs and can: give it _copper wire_ and an _iron nugget_.'),
        'item.esoterra_core.npn_germanium_junction': 'NPN Germanium Junction',
        'item.esoterra_core.npn_germanium_junction.tooltip.summary': (
            'A transistor but for its legs and can: give it _copper wire_ and an _iron nugget_.'),
        'item.esoterra_core.germanium_npn_transistor': 'Germanium NPN Transistor',
        'item.esoterra_core.germanium_npn_transistor.tooltip.summary': (
            'For a _circuit board_, as the first transistors were made. It _switches on at 0.3 V_, half what a '
            'silicon BJT needs, but _burns out at 90 °C_: a warm board wants a fan.'),
        'item.esoterra_core.germanium_pnp_transistor': 'Germanium PNP Transistor',
        'item.esoterra_core.germanium_pnp_transistor.tooltip.summary': (
            'For a _circuit board_, as the first transistors were made. It _switches on at 0.3 V_, half what a '
            'silicon BJT needs, but _burns out at 90 °C_: a warm board wants a fan.'),
        'esoterra_core.jei.crystal_pulling.crucible_kept': 'Back in for the next charge %s%% of the time: carbon wears thin rather than cracking',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
