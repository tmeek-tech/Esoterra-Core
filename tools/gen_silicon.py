"""
Silicon wafers grown and made as real ones are (0.116.0, Taran, 2026-12-10: "Can you make a more realistic recipe chain
for silicon wafers and add p and n type doping? Give etched wafers a shiny rainbow texture."), on the picks of the
nine cards that came with it (project memory, silicon-wafer-cards). 0.40.0's purification (gen_powergrid: crude
silicon, trichlorosilane, polysilicon) is kept; after it:

  dopants     borax (out of the clay of dried-up lakes, gen_ores) + sulfuric acid -> boric acid, fired Hot -> boron
              oxide; bone meal, quartz and coke pressed with pitch -> phosphate briquette, in the Arc Furnace -> red
              phosphorus (the electric furnace's way, since 1888)
  crystal     the Crystal Puller (registry/ModSilicon, silicon/CrystalPuller*): 2 polysilicon + a dopant + a quartz
              crucible (quartz block fused in the Arc Furnace), melted at Blazing under argon and drawn up as one
              crystal at 16 RPM at most -> a P-type or N-type boule
  wafers      a saw slices a boule into 16 sawn wafers; on a belt they are lapped with alumina, etched clean in caustic
              soda and polished with sandpaper -> P-type or N-type wafers
  etching     a polished wafer fired Searing grows its oxide -> oxidized wafer; three times over on a belt: a spout of
              photoresist (phenol and formaldehyde's novolac, with naphthol for its diazo), a photomask held over it
              (kept), a spout of caustic soda to develop it and one of hydrofluoric acid (fluorite with sulfuric acid)
              to etch it -> etched wafer
  dies        (0.119.0, Taran, 2026-12-10: "make components crafted with dies cut from wafers instead of using the whole
              wafer") a saw dices a polished or etched wafer into the four whole dies inside its rim, as the etched
              wafer's picture shows them, the part-dies round the edge lost -> P-type, N-type or etched dies. A gold
              blade is too soft for silicon as it is for stone (tag sawn_as_stone)

The parts that take them are gen_powergrid's and gen_assets' integrated circuit: dies since 0.119.0, but for the solar
cell, which is a whole wafer as real ones are. This file writes the Crystal Puller's
models, the items' models, the recipes, tags, loot, Ponder structure and text; the pictures are art_silicon.py's
(written with the other hand-drawn ones), and the two fluids are in gen_assets' CHEMICALS and gen_fluids' LOOKS.
gen_assets.py calls run() last, passing itself.
"""
import gen_decor as D

G = None  # gen_assets, set by run()

# items drawn flat (art_silicon), each with a plain generated model
ITEMS = ['borax', 'boric_acid', 'boron_oxide', 'phosphate_briquette', 'red_phosphorus', 'fluorite', 'quartz_crucible',
         'p_type_boule', 'n_type_boule', 'sawn_p_type_wafer', 'sawn_n_type_wafer', 'incomplete_p_type_wafer',
         'incomplete_n_type_wafer', 'p_type_wafer', 'n_type_wafer', 'oxidized_wafer', 'photomask',
         'incomplete_etched_wafer', 'etched_wafer', 'p_type_die', 'n_type_die', 'etched_die']
# the etched wafer's and etched die's rainbow runs through its eight frames, blended, in two seconds
ETCHED_FRAMETIME = 5
# the whole dies inside a wafer's rim, which a saw cuts out of it (the dies card's pick: as many as its picture shows)
DIES_PER_WAFER = 4
FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))
GLOW = {'block_light': 15, 'sky_light': 15}


def run(gen):
    global G
    G = gen
    item_models()
    puller_models()
    partials()
    states_loot_tags()
    recipes()
    ponder_schematics()
    lang()


# ------------------------------------------------------------------------------------------------ models

def item_models():
    for name in ITEMS:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for name in ('etched_wafer', 'etched_die'):
        G.write_json(G.asset('textures', 'item', f'{name}.png.mcmeta'),
                     {'animation': {'frametime': ETCHED_FRAMETIME, 'interpolate': True}})


def face(tex, cull=None):
    f = {'texture': tex}
    if cull:
        f['cullface'] = cull
    return f


def box(frm, to, faces, glow=False):
    e = {'from': frm, 'to': to, 'faces': faces}
    if glow:
        e['forge_data'] = dict(GLOW)
        e['shade'] = False
    return e


def furnace_elements(lit):
    """
    The furnace, the lower block, facing north: a steel shell (its front the viewport face, its other sides steel
    casing, its foot the Pressurizer's sooted plate) left open at the top but for a ring round a 6-pixel hole the
    crystal rises through into the pull chamber; and inside it, facing in, the hot zone's walls and floor, which glow
    when it is lit (on elements of their own, so the shell does not).
    """
    shell = box([0, 0, 0], [16, 16, 16], {
        'north': face('#front', 'north'), 'south': face('#side', 'south'), 'east': face('#side', 'east'),
        'west': face('#side', 'west'), 'down': face('#bottom', 'down')})
    ring = [
        box([0, 15, 0], [16, 16, 5], {'up': face('#side'), 'down': face('#inside'), 'south': face('#inside')}, lit),
        box([0, 15, 11], [16, 16, 16], {'up': face('#side'), 'down': face('#inside'), 'north': face('#inside')}, lit),
        box([0, 15, 5], [5, 16, 11], {'up': face('#side'), 'down': face('#inside'), 'east': face('#inside')}, lit),
        box([11, 15, 5], [16, 16, 11], {'up': face('#side'), 'down': face('#inside'), 'west': face('#inside')}, lit),
    ]
    liners = [
        box([1, 2, 15], [15, 15, 15], {'north': face('#inside')}, lit),
        box([1, 2, 1], [1, 15, 15], {'east': face('#inside')}, lit),
        box([15, 2, 1], [15, 15, 15], {'west': face('#inside')}, lit),
        box([1, 2, 1], [15, 2, 15], {'up': face('#inside')}, lit),
    ]
    return [shell] + ring + liners


def head_elements():
    """
    The pull chamber and pull head, the upper block, facing north: a flange on the furnace with the same hole through
    it; the chamber, a steel tube 12 pixels square with a window up its front, the boule seen through it; and the pull
    head on top, a steel housing the shaft comes down into, the seed rod hanging from its middle.
    """
    flange = [
        box([1, 0, 1], [15, 2, 5], {'north': face('#casing'), 'east': face('#casing'), 'west': face('#casing'),
                                    'up': face('#casing'), 'south': face('#inner')}),
        box([1, 0, 11], [15, 2, 15], {'south': face('#casing'), 'east': face('#casing'), 'west': face('#casing'),
                                      'up': face('#casing'), 'north': face('#inner')}),
        box([1, 0, 5], [5, 2, 11], {'west': face('#casing'), 'up': face('#casing'), 'east': face('#inner')}),
        box([11, 0, 5], [15, 2, 11], {'east': face('#casing'), 'up': face('#casing'), 'west': face('#inner')}),
    ]
    tube = [
        box([2, 2, 2], [14, 13, 14], {'south': face('#shell'), 'east': face('#shell'), 'west': face('#shell')}),
        # the front round the window: its two sides, the sill and the lintel, their edges into the window bare steel
        box([2, 2, 2], [5, 13, 3], {'north': face('#shell'), 'east': face('#inner')}),
        box([11, 2, 2], [14, 13, 3], {'north': face('#shell'), 'west': face('#inner')}),
        box([5, 2, 2], [11, 3, 3], {'north': face('#shell'), 'up': face('#inner')}),
        box([5, 12, 2], [11, 13, 3], {'north': face('#shell'), 'down': face('#inner')}),
        box([5, 3, 2.5], [11, 12, 2.5], {'north': face('#glass'), 'south': face('#glass')}),
        # inside, facing in
        box([3, 2, 13], [13, 13, 13], {'north': face('#inner')}),
        box([3, 2, 3], [3, 13, 13], {'east': face('#inner')}),
        box([13, 2, 3], [13, 13, 13], {'west': face('#inner')}),
    ]
    housing = box([1, 13, 1], [15, 16, 15], {
        'north': face('#casing'), 'south': face('#casing'), 'east': face('#casing'), 'west': face('#casing'),
        'up': face('#top', 'up'), 'down': face('#inner')})
    return flange + tube + [housing]


FURNACE_TEXTURES = {'front': 'esoterra_core:block/crystal_puller_front', 'side': 'esoterra_core:block/steel_casing',
                    'bottom': 'esoterra_core:block/pressurizer_bottom',
                    'particle': 'esoterra_core:block/steel_casing'}
HEAD_TEXTURES = {'casing': 'esoterra_core:block/steel_casing', 'shell': 'esoterra_core:block/steel_condenser_shell',
                 'top': 'esoterra_core:block/steel_gearbox', 'inner': 'esoterra_core:block/steel_encased_inside',
                 'glass': 'esoterra_core:block/crystal_puller_glass', 'particle': 'esoterra_core:block/steel_casing'}


def puller_models():
    for lit in (False, True):
        inside = 'esoterra_core:block/crystal_puller_inside' + ('_lit' if lit else '')
        G.write_json(G.asset('models', 'block', 'crystal_puller' + ('_lit' if lit else '') + '.json'), {
            'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
            'textures': dict(FURNACE_TEXTURES, inside=inside), 'elements': furnace_elements(lit)})
    G.write_json(G.asset('models', 'block', 'crystal_puller_head.json'), {
        'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': HEAD_TEXTURES,
        'elements': head_elements()})
    # the item: both blocks, shrunk to fit a slot, as the Pressurizer's item is (gen_assets.pressurizer_item_model)
    elements = [dict(G.lifted(e, 0)) for e in furnace_elements(False)] + [G.lifted(e, 16) for e in head_elements()]
    G.write_json(G.asset('models', 'item', 'crystal_puller.json'), {
        'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
        'textures': dict(FURNACE_TEXTURES, inside='esoterra_core:block/crystal_puller_inside', **HEAD_TEXTURES),
        'elements': elements,
        'display': {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, -3.2, 0], 'scale': [0.4, 0.4, 0.4]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.18, 0.18, 0.18]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, -2.8, 0], 'scale': [0.35, 0.35, 0.35]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [0.25, 0.25, 0.25]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1.5, 0], 'scale': [0.28, 0.28, 0.28]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1.5, 0],
                                     'scale': [0.28, 0.28, 0.28]}}})


def all_six(tex, skip=()):
    return {d: face(tex) for d in ('north', 'south', 'east', 'west', 'up', 'down') if d not in skip}


def partials():
    """
    What CrystalPullerRenderer draws inside: the crucible on the furnace's floor, a cup of graphite (its susceptor)
    lined with fused quartz, cold or glowing; the melt's surface; the boule's body (16 pixels tall, drawn out to its
    length), its crown narrowing to the seed and its tail; and the seed rod (16 tall, drawn to the pull head).
    """
    out = lambda name: G.asset('models', 'block', 'crystal_puller', name + '.json')
    for hot in (False, True):
        sfx = '_hot' if hot else ''
        tex = {'susceptor': f'esoterra_core:block/crystal_puller_susceptor{sfx}',
               'quartz': f'esoterra_core:block/crystal_puller_quartz{sfx}',
               'particle': f'esoterra_core:block/crystal_puller_quartz{sfx}'}
        s, q = '#susceptor', '#quartz'
        G.write_json(out('crucible' + sfx), {'textures': tex, 'elements': [
            box([4, 2, 4], [12, 7, 5], {'north': face(s), 'east': face(s), 'west': face(s), 'down': face(s),
                                        'south': face(q), 'up': face(q)}),
            box([4, 2, 11], [12, 7, 12], {'south': face(s), 'east': face(s), 'west': face(s), 'down': face(s),
                                          'north': face(q), 'up': face(q)}),
            box([4, 2, 5], [5, 7, 11], {'west': face(s), 'down': face(s), 'east': face(q), 'up': face(q)}),
            box([11, 2, 5], [12, 7, 11], {'east': face(s), 'down': face(s), 'west': face(q), 'up': face(q)}),
            box([5, 2, 5], [11, 2.5, 11], {'up': face(q), 'down': face(s)}),
        ]})
    G.write_json(out('melt'), {'textures': {'melt': 'esoterra_core:block/crystal_puller_melt',
                                            'particle': 'esoterra_core:block/crystal_puller_melt'},
                               'elements': [box([5, 0, 5], [11, 0.1, 11], {'up': face('#melt')})]})
    boule = {'boule': 'esoterra_core:block/crystal_puller_boule',
             'particle': 'esoterra_core:block/crystal_puller_boule'}
    G.write_json(out('boule'), {'textures': boule, 'elements': [box([6, 0, 6], [10, 16, 10], all_six('#boule'))]})
    G.write_json(out('crown'), {'textures': boule, 'elements': [
        box([6, 0, 6], [10, 1, 10], all_six('#boule')),
        box([6.75, 1, 6.75], [9.25, 2, 9.25], all_six('#boule')),
        box([7.5, 2, 7.5], [8.5, 3, 8.5], all_six('#boule'))]})
    G.write_json(out('tail'), {'textures': boule, 'elements': [
        box([7.25, 0, 7.25], [8.75, 1, 8.75], all_six('#boule')),
        box([6.5, 1, 6.5], [9.5, 2, 9.5], all_six('#boule'))]})
    G.write_json(out('seed'), {'textures': boule, 'elements': [
        box([7.6, 0, 7.6], [8.4, 16, 8.4], all_six('#boule', skip=('up', 'down')))]})


def states_loot_tags():
    variants = {}
    for facing, turn in FACINGS:
        for lit in ('false', 'true'):
            v = {'model': 'esoterra_core:block/crystal_puller' + ('_lit' if lit == 'true' else '')}
            if turn:
                v['y'] = turn
            variants[f'facing={facing},lit={lit}'] = v
    D.states('crystal_puller', {'variants': variants})
    D.states('crystal_puller_head', {'variants': {
        f'facing={facing}': dict({'model': 'esoterra_core:block/crystal_puller_head'}, **({'y': turn} if turn else {}))
        for facing, turn in FACINGS}})
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'crystal_puller.json'), G.loot_self('crystal_puller'))
    # the pull chamber is part of the furnace: breaking it breaks the furnace, which drops the one item
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'crystal_puller_head.json'),
                 {'type': 'minecraft:block', 'pools': []})
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:crystal_puller', 'esoterra_core:crystal_puller_head'])
    # either polished wafer is fired into the same oxidized wafer
    D.add_tag('esoterra_core', 'items', 'polished_wafers', ['esoterra_core:p_type_wafer', 'esoterra_core:n_type_wafer'])
    D.add_tag('esoterra_core', 'items', 'wafers', ['esoterra_core:p_type_wafer', 'esoterra_core:n_type_wafer',
                                                   'esoterra_core:oxidized_wafer', 'esoterra_core:etched_wafer'])
    D.add_tag('esoterra_core', 'items', 'dies', ['esoterra_core:p_type_die', 'esoterra_core:n_type_die',
                                                 'esoterra_core:etched_die'])
    # silicon is as hard as stone: a gold blade skates on what a saw slices of it (SawBlades.SAWN_AS_STONE)
    D.add_tag('esoterra_core', 'items', 'sawn_as_stone', ['esoterra_core:p_type_boule', 'esoterra_core:n_type_boule',
                                                          'esoterra_core:p_type_wafer', 'esoterra_core:n_type_wafer',
                                                          'esoterra_core:etched_wafer'])
    D.add_tag('forge', 'items', 'gems/fluorite', ['esoterra_core:fluorite'])
    D.add_tag('forge', 'items', 'gems', ['esoterra_core:fluorite'])
    D.add_tag('forge', 'items', 'dusts/phosphorus', ['esoterra_core:red_phosphorus'])
    D.add_tag('forge', 'items', 'dusts', ['esoterra_core:red_phosphorus'])
    D.add_tag('forge', 'items', 'silicon', ['esoterra_core:polysilicon'])
    # hydrofluoric acid eats glass (the acid card's pick): the fluids that do, for Etching.etchesGlass
    D.add_tag('esoterra_core', 'fluids', 'etches_glass', ['esoterra_core:hydrofluoric_acid',
                                                          'esoterra_core:flowing_hydrofluoric_acid'])


# ------------------------------------------------------------------------------------------------ recipes

def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}

    # ---- the dopants
    # borax and sulfuric acid in hot water give boric acid, the sodium going off as its sulfate:
    # Na2B4O7 + H2SO4 + 5 H2O -> 4 H3BO3 + Na2SO4
    G.recipe('mixing/boric_acid', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:borax'), fluid('sulfuric_acid', 100)],
        'results': [item('esoterra_core:boric_acid', 2)]})
    # fired dry, it gives up its water as a glass: 2 H3BO3 -> B2O3 + 3 H2O
    G.firing('boron_oxide', item('esoterra_core:boric_acid'), 'esoterra_core:boron_oxide', 'hot', 200)
    # bone meal is bone ash, calcium phosphate: pressed with quartz and coke, bound with pitch, as the quartz
    # briquette is for silicon
    G.recipe('compacting/phosphate_briquette', {
        'type': 'create:compacting',
        'ingredients': [item('minecraft:bone_meal'), item('minecraft:bone_meal'), item('minecraft:bone_meal'),
                        {'tag': 'forge:gems/quartz'}, {'tag': 'esoterra_core:coke'}, fluid('pitch', 50)],
        'results': [item('esoterra_core:phosphate_briquette')]})
    # the arc drives the phosphorus out of the bones, the quartz taking the lime as slag and the coke the oxygen:
    # 2 Ca3(PO4)2 + 6 SiO2 + 10 C -> 6 CaSiO3 + 10 CO + P4, the phosphorus condensed and baked red (Readman, 1888)
    G.recipe('arc_furnace/red_phosphorus', {'type': 'esoterra_core:arc_furnace', 'energy': 24000,
                                            'ingredients': [item('esoterra_core:phosphate_briquette')],
                                            'results': [item('esoterra_core:red_phosphorus', 2)]})

    # ---- the crystal
    # a crucible is fused out of quartz in an arc, as real ones are, spun in a mould
    G.recipe('arc_furnace/quartz_crucible', {'type': 'esoterra_core:arc_furnace', 'energy': 16000,
                                             'ingredients': [item('minecraft:quartz_block')],
                                             'results': [item('esoterra_core:quartz_crucible')]})
    for kind, dopant in (('p', 'boron_oxide'), ('n', 'red_phosphorus')):
        G.recipe(f'crystal_pulling/{kind}_type_boule', {
            'type': 'esoterra_core:crystal_pulling', 'heat': 'blazing', 'max_speed': 16, 'processingTime': 1200,
            'ingredients': [item('esoterra_core:polysilicon'), item('esoterra_core:polysilicon'),
                            item(f'esoterra_core:{dopant}'), item('esoterra_core:quartz_crucible'), fluid('argon', 250)],
            'results': [item(f'esoterra_core:{kind}_type_boule')]})

        # ---- wafers: a boule sawn into sixteen, then lapped, etched clean and polished on a belt
        G.recipe(f'cutting/{kind}_type_boule', {
            'type': 'create:cutting', 'ingredients': [item(f'esoterra_core:{kind}_type_boule')], 'processingTime': 400,
            'results': [item(f'esoterra_core:sawn_{kind}_type_wafer', 16)]})
        wafer = item(f'esoterra_core:incomplete_{kind}_type_wafer')
        G.recipe(f'sequenced_assembly/{kind}_type_wafer', {
            'type': 'create:sequenced_assembly', 'ingredient': item(f'esoterra_core:sawn_{kind}_type_wafer'),
            'transitionalItem': wafer, 'loops': 1,
            'results': [dict(item(f'esoterra_core:{kind}_type_wafer'), chance=1.0)],
            'sequence': [
                # alumina grit laps it flat, taking off the saw's marks
                {'type': 'create:deploying', 'ingredients': [wafer, item('esoterra_core:alumina')], 'results': [wafer]},
                # caustic soda etches off the damaged skin the lapping leaves
                {'type': 'create:filling', 'ingredients': [wafer, fluid('caustic_soda', 25)], 'results': [wafer]},
                # and sandpaper polishes it to a mirror, wearing as it does
                {'type': 'create:deploying', 'ingredients': [wafer, {'tag': 'create:sandpaper'}],
                 'results': [wafer]}]})
        # ---- dies: the polished wafer diced along the streets between them, as a dicing saw's diamond blade does
        dice(f'{kind}_type_wafer', f'{kind}_type_die')

    # ---- etching
    # fired Searing in air, a polished wafer of either type grows a film of glass, the oxide the pattern is cut in
    G.firing('oxidized_wafer', {'tag': 'esoterra_core:polished_wafers'}, 'esoterra_core:oxidized_wafer', 'searing', 200)
    # photoresist: phenol and formaldehyde heated into novolac, a Bakelite not yet set, with naphthol for the diazo
    # that makes it give way to light (Kalle's positive resist of the 1950s)
    G.recipe('mixing/photoresist', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:naphthol'), fluid('phenol', 100), fluid('formaldehyde', 100)],
        'results': [fluid('photoresist', 250)]})
    # hydrofluoric acid: fluorite and sulfuric acid heated, CaF2 + H2SO4 -> 2 HF + CaSO4
    G.recipe('mixing/hydrofluoric_acid', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:fluorite'), fluid('sulfuric_acid', 250)],
        'results': [fluid('hydrofluoric_acid', 250)]})
    # a photomask: a chip's layer drawn on paper, photographed down onto a plate of glass in iron oxide
    G.recipe('crafting/photomask', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('minecraft:glass_pane'), item('minecraft:paper'), item('minecraft:iron_nugget')],
        'result': item('esoterra_core:photomask')})
    # three layers, each coated, exposed through the mask (kept), developed and etched
    etching = item('esoterra_core:incomplete_etched_wafer')
    G.recipe('sequenced_assembly/etched_wafer', {
        'type': 'create:sequenced_assembly', 'ingredient': item('esoterra_core:oxidized_wafer'),
        'transitionalItem': etching, 'loops': 3,
        'results': [dict(item('esoterra_core:etched_wafer'), chance=1.0)],
        'sequence': [
            {'type': 'create:filling', 'ingredients': [etching, fluid('photoresist', 25)], 'results': [etching]},
            {'type': 'create:deploying', 'ingredients': [etching, item('esoterra_core:photomask')],
             'results': [etching], 'keepHeldItem': True},
            {'type': 'create:filling', 'ingredients': [etching, fluid('caustic_soda', 25)], 'results': [etching]},
            {'type': 'create:filling', 'ingredients': [etching, fluid('hydrofluoric_acid', 25)], 'results': [etching]}]})

    # and an etched wafer into its chips
    dice('etched_wafer', 'etched_die')

    # ---- the Crystal Puller: a steel shaft to turn the seed, a window and a steel chamber to watch it grow in, and a
    # hot zone of graphite on a steel casing
    G.recipe('crystal_puller', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'PGP', 'ECE'],
        'key': {'S': item('esoterra_core:steel_shaft'), 'P': {'tag': 'forge:plates/steel'},
                'G': item('minecraft:glass_pane'), 'E': item('esoterra_core:carbon_electrode'),
                'C': item('esoterra_core:steel_casing')},
        'result': item('esoterra_core:crystal_puller')})


def dice(wafer, die):
    """A saw cuts the whole dies out of a wafer; the part-dies round its rim are lost (the edge card's pick)."""
    G.recipe(f'cutting/{wafer}', {
        'type': 'create:cutting', 'ingredients': [G.item(f'esoterra_core:{wafer}')], 'processingTime': 200,
        'results': [G.item(f'esoterra_core:{die}', DIES_PER_WAFER)]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    silicon/crystal_puller, looked at from the north-west: a 5x5 plate, a Blaze Burner at (2,1,2) under the Crystal
    Puller (furnace at (2,2,2), facing north, its pull chamber at (2,3,2)), a creative motor on the pull head at (2,4,2)
    turning its shaft, and a tank of argon at (0,1,2) piped up and into the furnace's west side. The scene puts the
    charge in, superheats the burner and works the puller (PonderScenes: SiliconScenes).
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
    b[(2, 2, 2)] = ('esoterra_core:crystal_puller', {'facing': 'north', 'lit': 'false'})
    b[(2, 3, 2)] = ('esoterra_core:crystal_puller_head', {'facing': 'north'})
    b[(2, 4, 2)] = ('create:creative_motor', {'facing': 'down'})
    b[(0, 1, 2)] = G.steel_tank((0, 1, 2), 'esoterra_core:argon', 4000)
    b[(0, 2, 2)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'down', 'east')
    b[(1, 2, 2)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'west', 'east')
    G.lamp_post(b, 4, 4)
    G.save_structure('silicon/crystal_puller', (5, 5, 5), b)


# ------------------------------------------------------------------------------------------------ lang

def lang():
    text = {
        # dopants
        'item.esoterra_core.borax': 'Borax',
        'item.esoterra_core.borax.tooltip.summary': (
            'White crystals in the _clay_ of dried-up lakes, a few blocks under _deserts_ and _badlands_. Teams of twenty '
            'mules hauled it out of California\'s in the 1880s. With _sulfuric acid_ in a heated basin, it gives _boric '
            'acid_.'),
        'item.esoterra_core.boric_acid': 'Boric Acid',
        'item.esoterra_core.boric_acid.tooltip.summary': '_Fired Hot_, it dries into _boron oxide_.',
        'item.esoterra_core.boron_oxide': 'Boron Oxide',
        'item.esoterra_core.boron_oxide.tooltip.summary': (
            'The _boron_ that makes silicon _P-type_: melted with _polysilicon_ in a _Crystal Puller_, it grows a '
            'P-type boule.'),
        'item.esoterra_core.phosphate_briquette': 'Phosphate Briquette',
        'item.esoterra_core.phosphate_briquette.tooltip.summary': (
            '_Bone meal_, _quartz_ and _coke_, pressed with _pitch_. In the _Arc Furnace_ the coke drives the '
            '_phosphorus_ out of the bones, as electric furnaces have done since 1888.'),
        'item.esoterra_core.red_phosphorus': 'Red Phosphorus',
        'item.esoterra_core.red_phosphorus.tooltip.summary': (
            'The _phosphorus_ that makes silicon _N-type_: melted with _polysilicon_ in a _Crystal Puller_, it grows '
            'an N-type boule. The red kind, which keeps its temper in air.'),
        'item.esoterra_core.fluorite': 'Fluorite',
        'item.esoterra_core.fluorite.tooltip.summary': (
            'Violet cubes in steep veins through _limestone_ and most other rock. _Fluorescence_ is named after it, and a '
            '_UV Lamp_ shows why. With _sulfuric acid_ in a heated basin, it gives _hydrofluoric acid_.'),
        # the crystal
        'item.esoterra_core.quartz_crucible': 'Quartz Crucible',
        'item.esoterra_core.quartz_crucible.tooltip.summary': (
            'A _quartz block_ fused into a pot in the _Arc Furnace_. A _Crystal Puller_ melts each charge in a fresh '
            'one: it cracks as it cools.'),
        'item.esoterra_core.p_type_boule': 'P-Type Boule',
        'item.esoterra_core.p_type_boule.tooltip.summary': (
            'One crystal of silicon with a trace of _boron_ through it. A _saw_ with any blade but soft _gold_ slices it into _16 wafers_.'),
        'item.esoterra_core.n_type_boule': 'N-Type Boule',
        'item.esoterra_core.n_type_boule.tooltip.summary': (
            'One crystal of silicon with a trace of _phosphorus_ through it. A _saw_ with any blade but soft _gold_ slices it into _16 wafers_.'),
        # wafers
        'item.esoterra_core.sawn_p_type_wafer': 'Sawn P-Type Wafer',
        'item.esoterra_core.sawn_n_type_wafer': 'Sawn N-Type Wafer',
        'item.esoterra_core.incomplete_p_type_wafer': 'Unfinished P-Type Wafer',
        'item.esoterra_core.incomplete_n_type_wafer': 'Unfinished N-Type Wafer',
        'item.esoterra_core.p_type_wafer': 'P-Type Wafer',
        'item.esoterra_core.p_type_wafer.tooltip.summary': (
            'Silicon a few electrons short, so _holes_ carry its current. A _saw_ dices it into _4 dies_ for diodes '
            'and transistors; whole, it\'s the back of a _solar cell_. Its _flats_ are at the _bottom_ and the '
            '_left_.'),
        'item.esoterra_core.n_type_wafer': 'N-Type Wafer',
        'item.esoterra_core.n_type_wafer.tooltip.summary': (
            'Silicon with electrons to spare, which carry its current. A _saw_ dices it into _4 dies_ for diodes '
            'and transistors; whole, it\'s the face of a _solar cell_. Its _flats_ are at the _bottom_ and the '
            '_top_.'),
        'item.esoterra_core.oxidized_wafer': 'Oxidized Wafer',
        'item.esoterra_core.oxidized_wafer.tooltip.summary': (
            'A polished wafer _fired Searing_ until a film of glass grows over it, blue for how thick it is. The '
            'pattern of a chip is etched into that film.'),
        'item.esoterra_core.photomask': 'Photomask',
        'item.esoterra_core.photomask.tooltip.summary': (
            'One layer of a chip, drawn on glass. A _Deployer_ holds it over each coated wafer to expose it, and '
            '_keeps_ it.'),
        'item.esoterra_core.incomplete_etched_wafer': 'Unfinished Etched Wafer',
        'item.esoterra_core.etched_wafer': 'Etched Wafer',
        'item.esoterra_core.etched_wafer.tooltip.summary': (
            'Rows of chips etched _three layers_ deep into a wafer\'s oxide. The rainbow is light split by their '
            'pattern. A _saw_ cuts out the _4_ whole ones inside its rim.'),
        # dies
        'item.esoterra_core.p_type_die': 'P-Type Die',
        'item.esoterra_core.p_type_die.tooltip.summary': (
            'A square of _P-type_ silicon sawn from its wafer, a touch _warm_ beside an N-type die. Against an '
            '_N-type_ die it makes a _junction_: a _diode_ takes one of each, a _transistor_ three, in the order its '
            'name gives.'),
        'item.esoterra_core.n_type_die': 'N-Type Die',
        'item.esoterra_core.n_type_die.tooltip.summary': (
            'A square of _N-type_ silicon sawn from its wafer, a touch _cool_ beside a P-type die. Against a '
            '_P-type_ die it makes a _junction_: a _diode_ takes one of each, a _transistor_ three, in the order its '
            'name gives.'),
        'item.esoterra_core.etched_die': 'Etched Die',
        'item.esoterra_core.etched_die.tooltip.summary': (
            'One chip of an etched wafer, its _bond pads_ round the edge where gold wires join it. _Integrated '
            'circuits_ and _static induction transistors_ are built on one.'),
        'item.esoterra_core.hydrofluoric_acid_bucket.tooltip.summary': (
            '_Eats glass_: a _windowed pipe_ or _lab glass_ it fills cracks through and breaks, spilling it. Plain '
            'metal pipes and tanks carry it safely. It etches a wafer\'s oxide away.'),
        'item.esoterra_core.photoresist_bucket.tooltip.summary': (
            '_Novolac_, a Bakelite not yet set, with a _diazo_ that gives way to light. Spouted on a wafer, a '
            '_photomask_ marks where _caustic soda_ will wash it off.'),
        # the Crystal Puller
        'block.esoterra_core.crystal_puller': 'Crystal Puller',
        'block.esoterra_core.crystal_puller_head': 'Crystal Puller',
        'block.esoterra_core.crystal_puller.tooltip.summary': (
            'Grows _one crystal_ of silicon out of a melt, as the _Czochralski_ process does. It needs _Blazing_ heat '
            'under it, _argon_ piped in and its _shaft_ turned _slowly_ from above. It needs _room above_ for its '
            'pull chamber.'),
        'block.esoterra_core.crystal_puller.tooltip.condition1': 'Its charge',
        'block.esoterra_core.crystal_puller.tooltip.behaviour1': (
            '_Two polysilicon_, a _dopant_ and a _quartz crucible_, by hand, funnel or chute: _boron oxide_ grows a '
            '_P-type_ boule, _red phosphorus_ an _N-type_ one. It melts them, then draws the crystal up.'),
        'block.esoterra_core.crystal_puller.tooltip.condition2': 'Speed',
        'block.esoterra_core.crystal_puller.tooltip.behaviour2': (
            '_16 RPM at most_. Any faster and the crystal loses its structure, so it is _melted back_ to start '
            'again. Slower works, only longer.'),
        'block.esoterra_core.crystal_puller.tooltip.condition3': 'Argon',
        'block.esoterra_core.crystal_puller.tooltip.behaviour3': (
            'A _quarter bucket_ flows over the melt while a crystal grows, piped into the furnace\'s sides. Without '
            'it the pull waits.'),
        'block.esoterra_core.crystal_puller.tooltip.condition4': 'The boule',
        'block.esoterra_core.crystal_puller.tooltip.behaviour4': (
            'Hangs in the pull chamber until an _empty hand_, a _funnel_ or a _chute_ takes it out. _Saw_ it into '
            'wafers.'),
        'esoterra_core.goggles.crystal_puller.idle': 'Idle: put a charge in',
        'esoterra_core.goggles.crystal_puller.wants': 'Waiting for %s',
        'esoterra_core.goggles.crystal_puller.full': 'Full: take the boule out',
        'esoterra_core.goggles.crystal_puller.too_cold': 'Too cold: this needs %s heat under it',
        'esoterra_core.goggles.crystal_puller.melting': 'Melting the charge',
        'esoterra_core.goggles.crystal_puller.no_gas': 'Waiting for %s',
        'esoterra_core.goggles.crystal_puller.still': 'Melted: turn its shaft, %s RPM at most',
        'esoterra_core.goggles.crystal_puller.too_fast': 'Too fast: past %s RPM the crystal melts back',
        'esoterra_core.goggles.crystal_puller.pulling': 'Pulling the crystal (%s RPM at most)',
        'esoterra_core.goggles.crystal_puller.melted': '%s: %s%% melted',
        'esoterra_core.goggles.crystal_puller.drawn': '%s: %s%% drawn',
        'esoterra_core.goggles.crystal_puller.gas': '%s: %s mB',
        'esoterra_core.goggles.crystal_puller.charge': '%s %s',
        'esoterra_core.goggles.crystal_puller.made': '%s %s ready',
        'esoterra_core.jei.crystal_pulling': 'Crystal Pulling',
        'esoterra_core.jei.crystal_pulling.conditions': 'Up to %s RPM · %s · %ss',
        'esoterra_core.jei.crystal_pulling.speed': (
            'At most %s RPM: any faster melts the crystal back. Slower works, only longer.'),
        'esoterra_core.jei.crystal_pulling.heat': 'The heat it needs under the furnace: %s',
        'esoterra_core.jei.crystal_pulling.gas': 'Flows over the melt while the crystal grows',
        'esoterra_core.jei.crystal_pulling.crucible': 'Used up: it cracks as it cools',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
