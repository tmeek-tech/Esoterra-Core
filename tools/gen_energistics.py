"""
Applied Energistics made to fit Esoterra (0.165.0; Taran, 2026-12-29: "Can you add Applied Energistics to the modpack? Add
quests for it to the quest book, ponder scenes, and change recipes to fit Esoterra. Meteorites should be on the moon
only."; and 0.166.0, the same day: "Can you please remove the guide so that ponder replaces it? Make the presses photo
masks instead, remove the inscriber, and make the processors crafted using different semiconductor materials. Change the
energy accepter so that it takes power from Power Grid. Remove the crystal resonance generator, energy cells, fluid cells,
and sky stone tank. Also add cables and paint balls in every new color."). It is a mod of its own, and optional: every
recipe here asks for it first, so a game without it reads none of them.

  meteorites   none of its own fall: the tag that names their biomes is emptied, and the moon's craters hold them instead
               (moon/SkyStoneMeteorite). All of the mod waits for the moon, as its masks and its certus quartz are only
               in them
  growing      certus quartz is grown at home from the moon's crystals the way real quartz is: quartz taken up in hot
               caustic soda, which is water glass, and laid down again on seed crystals in a hot steel vessel. Its own
               way, budding quartz, still works
  processors   its silicon, presses and inscriber are gone: three semiconductors, each worked as the real one is
               (gen_energistics_chips)
  power        its Energy Acceptor is this mod's, with posts for Power Grid's wires (acceptor(), below). Its Energy Cells
               are gone, so what holds a night's power is a battery on Power Grid's side; what it carries about runs off a
               lithium cell
  gone         its guide, crystal resonance generator, energy cells, fluid cells and sky stone tank, by Taran's list
               (gone(), below; compat/Leftovers hides them)
  quartz glass quartz melted by itself: Blazing in a furnace, or a block of it in the Arc Furnace
  fibre        drawn on the Coil Winder out of quartz glass, as wire is out of an ingot; germanium in its core, as real
               fibre has, draws it further
  machines     steel where they push and get hot, aluminium where they only hold, copper coils and diodes where current
               comes in, and Create's own Mechanical Crafter in the assembler
  elements     only at the top: every four times the storage takes what real storage took to get there (germanium,
               antimony and tellurium; ruthenium; hafnium), wireless takes gallium arsenide, a bridge between worlds
               ytterbium and tantalum, and the three sizes of spatial storage what the metre was measured by

Its files under data/ae2 win over its own because this mod loads after it (mods.toml), as with Power Grid's. gen_assets.py
calls run() late, passing itself.
"""
import sys

import gen_decor as D

G = None  # gen_assets, set by run()

AE2 = 'ae2'
# whether the game has it; energistics/Energistics asks the same
HERE = {'type': 'forge:mod_loaded', 'modid': AE2}


def there(item):
    """An entry for a tag read in every game, for a thing that is only in one that has the mod: a tag that names what is
    not there is dropped whole."""
    return {'id': item, 'required': False}


# this mod's Energy Acceptor, registered only alongside (registry/ModEnergistics)
ACCEPTOR = there('esoterra_core:energy_acceptor')


def run(gen):
    global G
    G = gen
    meteorites()
    advancements()
    recipes()
    gone()
    tunnels()
    acceptor()
    lang()
    import gen_energistics_chips
    gen_energistics_chips.run(G, sys.modules[__name__])
    import gen_energistics_colours
    gen_energistics_colours.run(G)
    import gen_energistics_ponder
    gen_energistics_ponder.run(G)


def meteorites():
    # its structure is set down only in biomes with this tag, which holds every Overworld one
    G.write_json(G.data(AE2, 'tags', 'worldgen', 'biome', 'has_meteorites.json'), {'replace': True, 'values': []})


def advancements():
    # its tab opened with the first copper ingot, where its own way began; here it begins on the moon
    first = ['certus_quartz_crystal', 'sky_stone_block', 'mysterious_cube']
    G.write_json(G.data(AE2, 'advancements', 'main', 'root.json'), {
        'conditions': [HERE],
        'criteria': {'from_the_moon': {
            'trigger': 'minecraft:inventory_changed',
            'conditions': {'items': [{'items': [f'{AE2}:{i}' for i in first]}]}}},
        'display': {'announce_to_chat': False, 'background': f'{AE2}:textures/block/sky_stone_brick.png',
                    'description': {'translate': 'achievement.ae2.Root.desc'}, 'frame': 'task', 'hidden': False,
                    'icon': {'item': f'{AE2}:certus_quartz_crystal'}, 'show_toast': False,
                    'title': {'translate': 'achievement.ae2.Root'}},
        'requirements': [['from_the_moon']], 'sends_telemetry_event': False})


def tunnels():
    # a P2P Tunnel carries whatever kind of thing it was last touched with, by these tags of its; this game's own pipes,
    # funnels and connectors say it as well as a bucket or a chest does
    pipes = ['create:fluid_pipe'] + [f'esoterra_core:{m}_fluid_pipe' for m in ('iron', 'steel', 'brass', 'aluminium', 'nickel')]
    for kind, touched in (('fluid', pipes + ['esoterra_core:pvc_pipe']),
                          ('item', ['create:andesite_funnel', 'create:brass_funnel', 'create:chute', 'create:smart_chute'])):
        D.add_tag(AE2, 'items', f'p2p_attunements/{kind}_p2p_tunnel', touched)
    # its own list for power was its acceptors and cells, which are gone
    G.write_json(G.data(AE2, 'tags', 'items', 'p2p_attunements', 'fe_p2p_tunnel.json'),
                 {'replace': True, 'values': ['powergrid:device_connector', ACCEPTOR]})


def gone():
    """
    What makes the things Taran had taken out (2026-12-29): its guide, inscriber, crystal resonance generator, energy
    cells, fluid cells and sky stone tank, and its Energy Acceptor, which this mod's replaces. The things themselves stay
    registered, as its code names them, and are hidden (compat/Leftovers). The inscriber ground its dusts too; Create's
    millstone does that.
    """
    for name in ('calculation_processor', 'engineering_processor', 'logic_processor'):
        for step in ('', '_press', '_print'):
            G.disabled(AE2, f'inscriber/{name}{step}')
    for path in ('silicon_press', 'silicon_print', 'certus_quartz_dust', 'ender_dust', 'fluix_dust', 'sky_stone_dust'):
        G.disabled(AE2, 'inscriber/' + path)
    for path in ('charger/guide', 'misc/tank_sky_stone', 'network/crystal_resonance_generator',
                 'network/blocks/inscribers', 'network/blocks/energy_energy_cell',
                 'network/blocks/energy_dense_energy_cell', 'network/blocks/energy_energy_acceptor',
                 'network/blocks/energy_energy_acceptor_alt', 'network/parts/energy_acceptor',
                 'network/cells/fluid_cell_housing'):
        G.disabled(AE2, path)
    for size in SIZES:
        for path in (f'network/cells/fluid_storage_cell_{size}', f'network/cells/fluid_storage_cell_{size}_storage',
                     f'tools/portable_fluid_cell_{size}'):
            G.disabled(AE2, path)


# ------------------------------------------------------------------------------------------------ the Energy Acceptor

# where the two bushings stand on its lid, which is where EnergyAcceptorBlock's terminals are
ACCEPTOR_BUSHINGS = (([2, 12, 6], [6, 16, 10]), ([10, 12, 6], [14, 16, 10]))


def acceptor_elements(lit):
    """
    The Energy Acceptor, facing north: a steel tank twelve pixels high, open at the front, where a bolted frame holds a
    window eight pixels square; behind the glass a well four deep, and in it a ring wound with copper round a fluix
    crystal, which glows when the network is fed; and two porcelain bushings on the lid, the Cable Termination's.
    """
    face, box = D.face, lambda frm, to, faces, **more: {'from': frm, 'to': to, 'faces': faces, **more}
    glow = {'forge_data': {'block_light': 15, 'sky_light': 15}, 'shade': False} if lit else {}
    front, well, ring = '#front', '#well', '#ring'
    elements = [
        # the tank's lid, foot and other three sides
        box([0, 0, 0], [16, 12, 16], {
            'east': face('#side', cull='east'), 'south': face('#side', cull='south'), 'west': face('#side', cull='west'),
            'up': face('#top'), 'down': face('#bottom', cull='down')}),
        # the window's frame, and the well's sides behind it
        box([0, 0, 0], [4, 12, 4], {'north': face(front, cull='north'), 'east': face(well, [0, 4, 4, 16])}),
        box([12, 0, 0], [16, 12, 4], {'north': face(front, cull='north'), 'west': face(well, [0, 4, 4, 16])}),
        box([4, 10, 0], [12, 12, 4], {'north': face(front, cull='north'), 'down': face(well, [4, 0, 12, 4])}),
        box([4, 0, 0], [12, 2, 4], {'north': face(front, cull='north'), 'up': face(well, [4, 12, 12, 16])}),
        box([4, 2, 4], [12, 10, 4], {'north': face(well, [4, 4, 12, 12])}, **glow),
        # the ring: its limb on the lit side, the one across from it, and the ones over and under the crystal
        box([10, 3, 1], [12, 9, 4], {'north': face(ring, [0, 0, 2, 6]), 'west': face(ring, [2, 0, 4, 6]),
                                     'up': face(ring, [4, 0, 6, 3]), 'down': face(ring, [4, 2, 6, 4])}),
        box([4, 3, 1], [6, 9, 4], {'north': face(ring, [2, 0, 4, 6]), 'east': face(ring, [0, 0, 2, 6]),
                                   'up': face(ring, [4, 0, 6, 3]), 'down': face(ring, [4, 2, 6, 4])}),
        box([6, 8, 1], [10, 10, 4], {'north': face(ring, [4, 0, 8, 2]), 'down': face(ring, [4, 2, 8, 4]),
                                     'east': face(ring, [0, 0, 2, 2]), 'west': face(ring, [2, 0, 4, 2])}),
        box([6, 2, 1], [10, 4, 4], {'north': face(ring, [4, 2, 8, 4]), 'up': face(ring, [4, 0, 8, 2]),
                                    'east': face(ring, [0, 0, 2, 2]), 'west': face(ring, [2, 0, 4, 2])}),
        box([7, 5, 2], [9, 7, 4], {'north': face(ring, [4, 4, 6, 6]), 'east': face(ring, [4, 4, 5, 6]),
                                   'west': face(ring, [5, 4, 6, 6]), 'up': face(ring, [4, 4, 6, 5]),
                                   'down': face(ring, [4, 5, 6, 6])}, **glow),
        box([4, 2, 0.5], [12, 10, 0.5], {'north': face('#glass')}),
    ]
    for frm, to in ACCEPTOR_BUSHINGS:
        elements.append(box(frm, to, dict({d: face('#bushing', [0, 0, 4, 4]) for d in ('north', 'south', 'east', 'west')},
                                          up=face('#bushing_top', [6, 6, 10, 10], cull='up'))))
    return elements


def acceptor():
    """This mod's Energy Acceptor (registry/ModEnergistics): its model, states, tags, recipe and goggles' text. It drops
    itself in code (EnergyAcceptorBlock.getDrops), as a loot table for it would be an error in a game without the mod."""
    block = lambda name: f'esoterra_core:block/{name}'
    for lit in (False, True):
        suffix = '_lit' if lit else ''
        D.model('energy_acceptor' + suffix, {
            'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
            'textures': {'side': block('energy_acceptor_side'), 'front': block('energy_acceptor_front'),
                         'top': block('energy_acceptor_top'), 'bottom': block('steel_casing'),
                         'well': block('energy_acceptor_well' + suffix), 'ring': block('energy_acceptor_ring' + suffix),
                         'glass': block('energy_acceptor_glass'), 'bushing': block('cable_termination_bushing'),
                         'bushing_top': block('cable_termination_bushing_top'),
                         'particle': block('energy_acceptor_top')},
            'elements': acceptor_elements(lit)})
    variants = {}
    for facing, turn in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for lit in ('false', 'true'):
            variants[f'facing={facing},lit={lit}'] = dict(
                {'model': block('energy_acceptor' + ('_lit' if lit == 'true' else ''))}, **({'y': turn} if turn else {}))
    D.states('energy_acceptor', {'variants': variants})
    D.item_model('energy_acceptor', {'parent': block('energy_acceptor')})
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', [ACCEPTOR])
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', [ACCEPTOR])
    # what's inside a real one: a coil, a diode either side of it to turn the current one way, and two capacitors to
    # smooth it; in a steel tank with a window, and copper studs to bolt the wires to
    shaped('energy_acceptor', ['CSC', 'dOd', 'cGc'],
           {**METAL, 'd': G.item('powergrid:diode'), 'c': G.item('powergrid:capacitor'), 'G': ae('quartz_glass')},
           mr('energy_acceptor'), write=ours)
    text = {
        'block.esoterra_core.energy_acceptor': 'Energy Acceptor',
        'block.esoterra_core.energy_acceptor.tooltip.summary': (
            'Where an _ME network_ gets its power. Tie _Power Grid_ wires to the two posts on top, either way round, and '
            'join the network to any other side. It draws what the network uses, up to _1,000 W_ and _25 A_, and holds '
            '_4,000 AE_ for sudden loads. For the night, keep a _battery_ on the wires.'),
        'esoterra_core.goggles.energy_acceptor': 'Energy Acceptor:',
        'esoterra_core.goggles.energy_acceptor.alone': 'No network on it: join a cable to any side but the top',
        'esoterra_core.goggles.energy_acceptor.dead': 'No voltage across its posts',
        'esoterra_core.goggles.energy_acceptor.full': 'Network full, drawing nothing at %s V',
        'esoterra_core.goggles.energy_acceptor.taking': 'Drawing %s W at %s V',
        'esoterra_core.goggles.energy_acceptor.short': 'Drawing %s W at %s V: the network wants %s W',
        'esoterra_core.goggles.energy_acceptor.feeding': 'Feeding the network %s AE/t',
        'esoterra_core.goggles.energy_acceptor.holding': 'Holding %s of %s AE in its capacitors',
        # the page of Ponder's index that stands in for that mod's guide
        'esoterra_core.ponder.tag.me_networks': 'Storage Networks',
        'esoterra_core.ponder.tag.me_networks.description':
            'Applied Energistics, from a meteorite on the moon to a network that stores, sorts and crafts',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))


# ------------------------------------------------------------------------------------------------ recipes

def ae(name, count=1):
    return G.item(f'{AE2}:{name}', count)


def mr(name, count=1):
    return G.item(f'esoterra_core:{name}', count)


def tag(name):
    return {'tag': name}


def theirs(path, obj):
    """One of its recipes, replaced."""
    G.write_json(G.data(AE2, 'recipes', *path.split('/')) + '.json', {'conditions': [HERE], **obj})


def ours(path, obj):
    """A recipe this mod adds, read only in a game that has the mod."""
    G.recipe(path, {'conditions': [HERE], **obj})


def shaped(path, pattern, key, result, write=theirs):
    used = {c for row in pattern for c in row if c != ' '}
    write(path, {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
                 'key': {c: v for c, v in sorted(key.items()) if c in used}, 'result': result})


def shapeless(path, ingredients, result, write=theirs):
    write(path, {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ingredients,
                 'result': result})


def recipes():
    materials()
    machines()
    storage()
    parts()
    top()


# the metals: steel where a machine pushes or gets hot, aluminium where it only holds, copper where current runs
METAL = {'S': tag('forge:plates/steel'), 'A': tag('forge:plates/aluminium'), 'C': tag('forge:plates/copper'),
         'T': tag('forge:plates/titanium'), 'O': tag('forge:copper_coils')}
GOLD_SHEET = tag('forge:plates/gold')
SOLDER, GOLD_WIRE, COPPER_WIRE = tag('forge:wires/solder'), tag('forge:wires/gold'), tag('forge:wires/copper')
CERTUS, FLUIX, FLUIX_DUST = tag('forge:gems/certus_quartz'), tag('ae2:all_fluix'), tag('forge:dusts/fluix')


def materials():
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}

    # ---- certus quartz, grown: quartz goes into hot caustic soda as sodium silicate, which is water glass
    # (SiO2 + 2 NaOH -> Na2SiO3 + H2O), and comes back out of it onto a crystal hung in a hot steel vessel, giving the
    # caustic soda up again. The seed sets what grows on it, so a moon crystal grows moon quartz; grown over, it cracks
    # in the end. Nickel grows on its pellets the same way (gen_hard_metals)
    ours('mixing/water_glass', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [tag('forge:gems/quartz'), tag('forge:gems/quartz'), fluid('caustic_soda', 250)],
        'results': [fluid('water_glass', 250)]})
    ours('steel_furnace/certus_quartz_crystal', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 600, 'catalyst_lasts': 2000,
        'ingredients': [ae('certus_quartz_crystal'), fluid('water_glass', 250)],
        'results': [ae('certus_quartz_crystal', 2), fluid('caustic_soda', 200)]})

    # ---- quartz glass: nothing but quartz, melted. It takes Blazing heat, or an arc, as the crucible silicon is grown in
    # does (gen_silicon)
    G.disabled(AE2, 'decorative/quartz_glass')
    ours('firing/quartz_glass', {
        'type': 'esoterra_core:firing', 'ingredient': [CERTUS, tag('forge:gems/quartz')], 'result': ae('quartz_glass'),
        'heat': 'blazing', 'time': 200})
    ours('arc_furnace/quartz_glass', {
        'type': 'esoterra_core:arc_furnace', 'energy': 16000, 'ingredients': [ae('quartz_block')],
        'results': [ae('quartz_glass', 4)]})

    # ---- quartz fibre: a rod of quartz glass drawn out and wound, one into four as an ingot is into wire. A core with
    # germanium in it bends light back in, so it can be drawn thinner still
    G.disabled(AE2, 'network/parts/quartz_fiber_part')
    fibre = {'type': 'esoterra_core:coiling', 'processingTime': 160, 'colour': '#cfe6ec'}
    ours('coiling/quartz_fiber', {**fibre, 'ingredients': [ae('quartz_glass')], 'results': [ae('quartz_fiber', 4)]})
    ours('coiling/quartz_fiber_from_germanium_oxide', {
        **fibre, 'ingredients': [ae('quartz_glass'), ae('quartz_glass'), mr('germanium_oxide')],
        'results': [ae('quartz_fiber', 16)]})

    # ---- no silicon comes out of a furnace here: its chips are etched dies (gen_energistics_chips)
    for kind in ('smelting', 'blasting'):
        G.disabled(AE2, f'{kind}/silicon_from_certus_quartz_dust')

    # ---- sky stone: the meteorites are cut on the slant, so theirs comes home in slabs and stairs too
    for part, count in (('slab', 2), ('stairs', 1)):
        shapeless(f'sky_stone_block_from_{part}', [ae(f'sky_stone_{part}')] * count, ae('sky_stone_block'), write=ours)


def machines():
    key = {**METAL, 'G': ae('quartz_glass'), 'W': ae('fluix_glass_cable'), 'F': FLUIX_DUST, 'Q': CERTUS,
           'L': ae('logic_processor'), 'P': ae('calculation_processor'), 'E': ae('engineering_processor'),
           'N': ae('annihilation_core'), 'M': ae('formation_core')}

    def machine(path, pattern, result, count=1, **more):
        shaped('network/' + path, pattern, {**key, **more}, ae(result, count))
    machine('blocks/crystal_processing_charger', ['SOS', 'S  ', 'SOS'], 'charger')
    machine('blocks/crystal_processing_growth_accelerator', ['SWS', 'GfG', 'SWS'], 'growth_accelerator',
            f=ae('fluix_block'))
    # what it burns turns to power behind the same rectifier the acceptor has
    machine('blocks/energy_vibration_chamber', ['CfC', 'SkS', 'SeS'], 'vibration_chamber', f=tag('forge:gems/fluix'),
            k=mr('kiln'), e=mr('energy_acceptor'))
    machine('blocks/storage_drive', ['SES', 'W W', 'SES'], 'drive')
    machine('blocks/storage_chest', ['GtG', 'W W', 'ACA'], 'chest', t=ae('terminal'))
    # its mat is rubber, as an electronics bench's is
    machine('blocks/cell_workbench', ['rPr', 'AcA', 'AAA'], 'cell_workbench', r=tag('forge:rubber'),
            c=tag('forge:chests/wooden'))
    machine('blocks/io_port', ['ggg', 'dWd', 'SLS'], 'io_port', g=tag('forge:glass'), d=ae('drive'))
    machine('blocks/io_condenser', ['SgS', 'gFg', 'SgS'], 'condenser', g=tag('forge:glass'))
    machine('blocks/interfaces_interface', ['AgA', 'N M', 'AgA'], 'interface', g=tag('forge:glass'))
    machine('blocks/pattern_providers_interface', ['AtA', 'N M', 'AtA'], 'pattern_provider',
            t=G.item('minecraft:crafting_table'))
    machine('crafting/molecular_assembler', ['SGS', 'NmM', 'SGS'], 'molecular_assembler',
            m=G.item('create:mechanical_crafter'))
    machine('crafting/cpu_crafting_unit', ['APA', 'WLW', 'APA'], 'crafting_unit')


SIZES = ('1k', '4k', '16k', '64k', '256k')
# what everything carried about runs off, where it had an Energy Cell
CARRIED_POWER = {'item': 'esoterra_core:lithium_cell'}


def storage():
    glass, wire = ae('quartz_glass'), COPPER_WIRE
    # a cell is housed in aluminium, and wired where it had redstone
    shaped('network/cells/item_cell_housing', ['GWG', 'W W', 'MMM'], {'G': glass, 'W': wire, 'M': METAL['A']},
           ae('item_cell_housing'))
    for size in SIZES:
        shaped(f'network/cells/item_storage_cell_{size}', ['GWG', 'WKW', 'MMM'],
               {'G': glass, 'W': wire, 'M': METAL['A'], 'K': ae(f'cell_component_{size}')},
               ae(f'item_storage_cell_{size}'))
        # one to carry runs off a lithium cell, as everything carried does
        shapeless(f'tools/portable_item_cell_{size}',
                  [ae('chest'), ae(f'cell_component_{size}'), CARRIED_POWER, ae('item_cell_housing')],
                  ae(f'portable_item_cell_{size}'))
    for size in (2, 16, 128):
        shaped(f'network/cells/spatial_storage_cell_{size}_cubed', ['GWG', 'WKW', 'MMM'],
               {'G': glass, 'W': wire, 'M': METAL['A'], 'K': ae(f'spatial_cell_component_{size}')},
               ae(f'spatial_storage_cell_{size}'))
    shaped('network/cells/view_cell', ['GWG', 'WKW', 'MMM'],
           {'G': glass, 'W': wire, 'M': METAL['A'], 'K': tag('ae2:all_certus_quartz')}, ae('view_cell'))

    # each component holds four times the last, out of three of it. The first two are quartz, gold wire and a chip; the
    # next three each take what storage in the real world took to get as much further
    def component(size, pattern, **key):
        shaped(f'network/cells/item_storage_components_cell_{size}_part', pattern,
               {'W': GOLD_WIRE, 'P': ae('calculation_processor'), 'G': glass, **key}, ae(f'cell_component_{size}'))
    component('1k', ['WQW', 'QLQ', 'WQW'], Q=tag('ae2:all_certus_quartz'), L=ae('logic_processor'))
    component('4k', ['WPW', 'cGc', 'WcW'], c=ae('cell_component_1k'))
    # a rewritable disc's film is germanium, antimony and tellurium, set glassy or crystal by a flash of heat
    component('16k', ['TPT', 'cGc', 'gca'], c=ae('cell_component_4k'), T=mr('tellurium'), g=mr('germanium'),
              a=tag('forge:ingots/antimony'))
    # three atoms of ruthenium between a hard disk's two layers, which quadrupled what one held (IBM, 2001)
    component('64k', ['WPW', 'cRc', 'WcW'], c=ae('cell_component_16k'), R=mr('ruthenium_powder'))
    # hafnium oxide in a transistor's gate, which let chips go on shrinking (Intel, 2007)
    component('256k', ['WPW', 'cHc', 'WcW'], c=ae('cell_component_64k'), H=tag('forge:ingots/hafnium'))

    # a pattern is a disc: a mirror of aluminium under glass
    shaped('network/crafting/patterns_blank', ['GQG', 'AAA'], {'G': glass, 'Q': tag('ae2:all_certus_quartz'),
                                                               'A': METAL['A']}, ae('blank_pattern', 2))


def parts():
    key = {**METAL, 'G': ae('quartz_glass'), 'F': FLUIX, 'P': ae('calculation_processor'),
           'E': ae('engineering_processor'), 'N': ae('annihilation_core'), 'M': ae('formation_core')}

    def part(path, pattern, result, count=1, **more):
        shaped('network/parts/' + path, pattern, {**key, **more}, ae(result, count))
    for core, name, flat, tall in (('N', 'annihilation_plane', 'annihilation_plane_alt', 'annihilation_plane_alt2'),
                                   ('M', 'formation_plane', 'formation_plane', 'formation_plane_alt')):
        part(flat, ['FFF', f'A{core}A'], name)
        part(tall, ['AF', f'{core}F', 'AF'], name)
    part('export_bus', ['AMA', ' p '], 'export_bus', p=G.item('minecraft:piston'))
    part('import_bus', [' N ', 'ApA'], 'import_bus', p=G.item('minecraft:sticky_piston'))
    part('tunnels_me', [' A ', 'AEA', 'FFF'], 'me_p2p_tunnel')
    # a screen's light is a diode's, behind phosphor
    diode, phosphor = G.item('powergrid:diode'), mr('phosphor')
    part('panels_semi_dark_monitor', [' pG', 'AdG', ' pG'], 'semi_dark_monitor', 3, d=diode, p=phosphor)

    # ---- cables: sheathed in PVC four at a time, as copper wire is, and lit by the same little lamps
    glass_cable, covered, dense = ae('fluix_glass_cable'), ae('fluix_covered_cable'), ae('fluix_covered_dense_cable')
    shapeless('network/cables/covered_fluix', [glass_cable] * 4 + [mr('pvc_sheet')], ae('fluix_covered_cable', 4))
    shapeless('network/cables/smart_fluix', [covered] * 4 + [diode, phosphor], ae('fluix_smart_cable', 4))
    shapeless('network/cables/dense_smart_fluix', [dense, diode, phosphor], ae('fluix_smart_dense_cable'))

    # ---- cards: circuit boards, Bakelite with gold along the edge that plugs in
    board = {'B': mr('bakelite'), 'O': SOLDER, 'P': ae('calculation_processor'), 'G': GOLD_SHEET,
             'D': tag('forge:gems/diamond')}
    shaped('materials/basiccard', ['GB ', 'OPB', 'GB '], board, ae('basic_card', 2))
    shaped('materials/advancedcard', ['DB ', 'OPB', 'DB '], board, ae('advanced_card', 2))
    shapeless('materials/cardenergy', [ae('advanced_card'), CARRIED_POWER], ae('energy_card'))
    shaped('tools/network_memory_card', ['PBB', 'GOG'], board, ae('memory_card'))

    # ---- tools: steel, and coils to throw with
    tool = {**METAL, 'M': ae('formation_core'), 'K': ae('cell_component_4k'), 'E': CARRIED_POWER, 'F': FLUIX,
            'P': ae('engineering_processor'), 'Q': ae('charged_certus_quartz_crystal'), 'I': tag('forge:ingots/steel')}
    shaped('tools/matter_cannon', ['OOM', 'KE ', 'S  '], tool, ae('matter_cannon'))
    shaped('tools/misctools_entropy_manipulator', ['FE ', 'PI ', '  I'], tool, ae('entropy_manipulator'))
    shaped('tools/misctools_charged_staff', ['Q  ', ' I ', '  I'], tool, ae('charged_staff'))
    shaped('tools/network_color_applicator', ['MS ', 'SK ', '  E'], tool, ae('color_applicator'))
    # it knows a nugget by its metal, and has no weight for these of ours
    for metal, weight in (('hafnium', 178.49), ('neodymium', 144.242), ('praseodymium', 140.908),
                          ('thallium', 204.38)):
        ours(f'matter_cannon/{metal}', {'type': 'ae2:matter_cannon', 'ammo': tag(f'forge:nuggets/{metal}'),
                                        'weight': weight})


def top():
    """Where the elements are for something: density, distance, and room folded away."""
    # ---- wireless: gallium arsenide, the chip that sends a phone's signal; a lithium battery, and a screen that feels a
    # finger through wires of indium tin oxide, too thin to see
    air = {'W': mr('sawn_gallium_arsenide_wafer'), 'P': ae('fluix_pearl'), 'A': METAL['A'],
           'Q': ae('quartz_fiber'), 'F': FLUIX_DUST, 'C': tag('ae2:all_certus_quartz'),
           'E': tag('forge:dusts/ender_pearl')}
    shaped('network/wireless_part', [' P ', 'AWA', ' Q '], air, ae('wireless_receiver'))
    shaped('network/wireless_booster', ['FCE', 'AAA'], air, ae('wireless_booster', 2))
    for name in ('wireless_terminal', 'wireless_crafting_terminal'):
        shaped(f'network/{name}', ['IRN', ' T ', ' L '],
               {'I': tag('forge:nuggets/indium'), 'N': tag('forge:nuggets/tin'), 'R': ae('wireless_receiver'),
                'T': ae(name.replace('wireless_', '')), 'L': mr('lithium_cell')}, ae(name))

    # ---- the bridge: a state has been carried between two atoms of ytterbium a metre apart, with nothing sent across
    # but light, and what caught the light was held near nothing by superconductors. Tantalum powder, pressed and baked, is
    # the capacitor that holds the most for its size, which is what a thing that stands alone needs
    shaped('network/blocks/quantum_link', ['GPG', 'PYP', 'GPG'],
           {'G': ae('quartz_glass'), 'P': ae('fluix_pearl'), 'Y': mr('ytterbium_crystal')}, ae('quantum_link'))
    shaped('network/blocks/quantum_ring', ['TLT', 'PEW', 'TNT'],
           {'T': METAL['T'], 'L': ae('logic_processor'), 'P': ae('engineering_processor'), 'E': mr('tantalum_powder'),
            'W': tag('ae2:smart_dense_cable'), 'N': mr('niobium_titanium_wire')}, ae('quantum_ring'))

    # ---- spatial storage, by what a metre has been: a bar of platinum and iridium (1889), so many waves of krypton's
    # orange light (1960), and how far light goes in a slice of the second that caesium keeps (1983)
    key = {'G': ae('quartz_glass'), 'P': ae('fluix_pearl'), 'E': ae('engineering_processor'),
           'p': tag('forge:ingots/platinum'), 'i': mr('iridium_sponge'), 'k': mr('krypton_ampoule'),
           's': mr('caesium_ampoule'), 'a': ae('spatial_cell_component_2'), 'b': ae('spatial_cell_component_16')}
    shaped('network/cells/spatial_components', ['GpG', 'PEP', 'GiG'], key, ae('spatial_cell_component_2'))
    shaped('network/cells/spatial_components_0', ['GkG', 'aEa', 'GkG'], key, ae('spatial_cell_component_16'))
    shaped('network/cells/spatial_components_1', ['GsG', 'bEb', 'GsG'], key, ae('spatial_cell_component_128'))
    frame = {'T': METAL['T'], 'g': tag('forge:glass'), 'W': ae('fluix_glass_cable'), 'O': ae('io_port'),
             'E': ae('engineering_processor'), 'Y': ae('spatial_pylon'), 'C': ae('spatial_cell_component_128')}
    shaped('network/blocks/spatial_io_port', ['ggg', 'WOW', 'TET'], frame, ae('spatial_io_port'))
    shaped('network/blocks/spatial_anchor', ['YYY', 'WCW', 'TET'], frame, ae('spatial_anchor'))


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'item.esoterra_core.water_glass_bucket.tooltip.summary': (
            '_Quartz_ taken up in hot _caustic soda_. Run _Hot_ over a _Certus Quartz Crystal_ in a _Steel Furnace_ or a '
            '_hot tube_, it lays its quartz down again on the crystal and gives the _caustic soda_ back.'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
