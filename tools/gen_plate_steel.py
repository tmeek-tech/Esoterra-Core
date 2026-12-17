"""
Plate steel (0.153.0, Taran: "Can you rename block of industrial iron to plate steel, change its recipe so four blocks
of steel crafts 8 plate steel, and make slab and stair variations of it? Make plate steel weather into block of
weathered iron but rename it to weathered plate steel."): Create's Block of Industrial Iron and Block of Weathered Iron
are Plate Steel and Weathered Plate Steel (com.mcremix.kinetics.PlateSteel gives them this mod's lang keys), made from
steel and no longer stonecut from iron; their slabs and stairs, and a waxed twin of each, are this mod's
(com.mcremix.registry.ModPlateSteel), drawn in Create's own textures. gen_assets.py runs this near the end, after
gen_earths, whose anode tag it adds to.
"""

G = None

BRIGHT, WEATHERED = 'create:industrial_iron_block', 'create:weathered_iron_block'
# each look: its full block, the textures its slabs and stairs take, and the blocks cut from it, waxed and not
LOOKS = {
    'plate_steel': (BRIGHT, 'create:block/industrial_iron_block'),
    'weathered_plate_steel': (WEATHERED, 'create:block/weathered_iron_block'),
}
WAXED = {'plate_steel': 'waxed_plate_steel', 'weathered_plate_steel': 'waxed_weathered_plate_steel'}


def full(look, waxed):
    """The full block of a look, as an item id."""
    return f'esoterra_core:{WAXED[look]}' if waxed else LOOKS[look][0]


def cut(look, waxed, shape):
    """The registry name of a look's slab or stairs."""
    return f'{WAXED[look] if waxed else look}_{shape}'


def run(gen):
    global G
    G = gen
    import gen_decor as D
    model = lambda name, obj: G.write_json(G.asset('models', 'block', name + '.json'), obj)
    states = lambda name, obj: G.write_json(G.asset('blockstates', name + '.json'), obj)
    loot = lambda name, obj: G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), obj)
    names = []
    for look, (block, tex) in LOOKS.items():
        faces = {'bottom': tex + '_top', 'top': tex + '_top', 'side': tex}
        for suffix, parent in (('stairs', 'stairs'), ('stairs_inner', 'inner_stairs'),
                               ('stairs_outer', 'outer_stairs'), ('slab', 'slab'), ('slab_top', 'slab_top')):
            model(f'{look}_{suffix}', {'parent': f'minecraft:block/{parent}', 'textures': faces})
        double = block.replace(':', ':block/')
        # a waxed block looks as it did unwaxed, so it shares its models
        for waxed in (False, True):
            stairs, slab = cut(look, waxed, 'stairs'), cut(look, waxed, 'slab')
            states(stairs, G.stairs_states(f'esoterra_core:block/{look}_stairs'))
            states(slab, {'variants': {
                'type=bottom': {'model': f'esoterra_core:block/{look}_slab'},
                'type=top': {'model': f'esoterra_core:block/{look}_slab_top'},
                'type=double': {'model': double}}})
            G.write_json(G.asset('models', 'item', stairs + '.json'), {'parent': f'esoterra_core:block/{look}_stairs'})
            G.write_json(G.asset('models', 'item', slab + '.json'), {'parent': f'esoterra_core:block/{look}_slab'})
            loot(stairs, G.loot_self(stairs))
            loot(slab, slab_loot(slab))
            names += [stairs, slab]
        states(WAXED[look], {'variants': {'': {'model': double}}})
        G.write_json(G.asset('models', 'item', WAXED[look] + '.json'), {'parent': double})
        loot(WAXED[look], G.loot_self(WAXED[look]))
        names.append(WAXED[look])
    ids = [f'esoterra_core:{n}' for n in names]
    waxed_ids = [i for i in ids if ':waxed_' in i]

    for kind in ('blocks', 'items'):
        D.add_tag('minecraft', kind, 'stairs', [i for i in ids if i.endswith('_stairs')])
        D.add_tag('minecraft', kind, 'slabs', [i for i in ids if i.endswith('_slab')])
        # plate steel in any form, as the Bessemer converter takes it and the multiblocks are built of it
        D.add_tag('esoterra_core', kind, 'plate_steel',
                  [BRIGHT, WEATHERED, 'esoterra_core:waxed_plate_steel', 'esoterra_core:waxed_weathered_plate_steel'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ids)
    D.add_tag('create', 'blocks', 'wrench_pickup', ids)
    # waxed steel carries an anode's protection on, as waxed Blocks of Steel do; the rest is steel by its class
    D.add_tag('esoterra_core', 'blocks', 'iron_and_steel', waxed_ids)

    recipes()
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(lang()))


def slab_loot(name):
    """A slab's loot: two when it is a double slab."""
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
        'type': 'minecraft:item', 'name': f'esoterra_core:{name}',
        'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False,
                       'conditions': [{'condition': 'minecraft:block_state_property',
                                       'block': f'esoterra_core:{name}', 'properties': {'type': 'double'}}]},
                      {'function': 'minecraft:explosion_decay'}]}]}]}


def recipes():
    # plate steel comes from steel, not iron: Create's two stonecutting recipes from iron ingots are gone, and
    # weathered plate steel only comes from the rain (or Create's fan washing it)
    G.disabled('create', 'industrial_iron_block_from_ingots_iron_stonecutting')
    G.disabled('create', 'weathered_iron_block_from_ingots_iron_stonecutting')
    steel = {'tag': 'forge:storage_blocks/steel'}
    G.recipe('plate_steel', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'],
                             'key': {'#': steel}, 'result': G.item(BRIGHT, 8)})
    G.recipe('stonecutting/plate_steel', {'type': 'minecraft:stonecutting', 'ingredient': steel, 'result': BRIGHT,
                                          'count': 2})
    for look in LOOKS:
        for waxed in (False, True):
            block = G.item(full(look, waxed))
            stairs, slab = cut(look, waxed, 'stairs'), cut(look, waxed, 'slab')
            G.recipe(stairs, {'type': 'minecraft:crafting_shaped', 'category': 'building',
                              'pattern': ['#  ', '## ', '###'], 'key': {'#': block},
                              'result': G.item(f'esoterra_core:{stairs}', 4)})
            G.recipe(slab, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['###'],
                            'key': {'#': block}, 'result': G.item(f'esoterra_core:{slab}', 6)})
            for name, count in ((stairs, 1), (slab, 2)):
                G.recipe(f'stonecutting/{name}', {'type': 'minecraft:stonecutting', 'ingredient': block,
                                                   'result': f'esoterra_core:{name}', 'count': count})
    # a fan through water weathers plate steel's slabs and stairs as Create's own recipe does the block
    for shape in ('stairs', 'slab'):
        G.recipe(f'splashing/plate_steel_{shape}', {
            'type': 'create:splashing', 'ingredients': [G.item(f'esoterra_core:plate_steel_{shape}')],
            'results': [G.item(f'esoterra_core:weathered_plate_steel_{shape}')]})


def lang():
    text = {
        'block.esoterra_core.plate_steel': 'Plate Steel',
        'block.esoterra_core.plate_steel.tooltip.summary': (
            'Steel rolled into riveted plate. Left _wet_ it rusts into _Weathered Plate Steel_ and no rustier. _Wax_ '
            'keeps it bright; an _axe_ scrapes the rust back off.'),
        'block.esoterra_core.weathered_plate_steel': 'Weathered Plate Steel',
        'block.esoterra_core.weathered_plate_steel.tooltip.summary': (
            'Plate steel the rain got to. An _axe_ scrapes it bright again; _wax_ keeps it as it is.'),
        'block.esoterra_core.plate_steel_window': 'Plate Steel Window',
        'block.esoterra_core.plate_steel_window_pane': 'Plate Steel Window Pane',
        'block.esoterra_core.weathered_plate_steel_window': 'Weathered Plate Steel Window',
        'block.esoterra_core.weathered_plate_steel_window_pane': 'Weathered Plate Steel Window Pane',
    }
    for look, title in (('plate_steel', 'Plate Steel'), ('weathered_plate_steel', 'Weathered Plate Steel')):
        for waxed in (False, True):
            prefix = 'Waxed ' if waxed else ''
            text[f'block.esoterra_core.{cut(look, waxed, "stairs")}'] = f'{prefix}{title} Stairs'
            text[f'block.esoterra_core.{cut(look, waxed, "slab")}'] = f'{prefix}{title} Slab'
        text[f'block.esoterra_core.{WAXED[look]}'] = f'Waxed {title}'
    return text
