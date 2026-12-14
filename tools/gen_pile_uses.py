"""
What the graphite pile is for, beyond its elements (0.133.0, card 117's pick; design/periodic-table.md's table of uses:
"Polonium heater | Po | heat with no fuel, for a few months"), on the picks of cards 125 to 127 (project memory,
element-goal-stage-10-uses):

  the heater      (cards 125 to 127; PoloniumHeaterBlockEntity) polonium beads set into a steel drum, up to four beads'
                  worth: Searing over two, Hot over one, Warm over half a bead, falling as polonium halves every 138
                  game days; broken, it keeps its polonium

The Radioisotope Generator (cards 118 to 124: plutonium-238 from neptunium targets, lead telluride couples, the
generator) was taken out in 0.139.0, with everything that only fed it.

art_pile_uses.py draws the pictures; this file writes the models, recipes, tags, loot, Ponder structure and text.
gen_assets.py calls run() after gen_pile, passing itself.
"""
import gen_decor as D

G = None  # gen_assets, set by run()

# the heaters' heats, as their block states name them (PoloniumHeaterBlock.HEAT)
HEATS = ['cold', 'warm', 'hot', 'searing']


def run(gen):
    global G
    G = gen
    models()
    loot()
    tags()
    recipes()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ models

def face(tex, uv=None, cull=None):
    f = {'texture': tex}
    if uv is not None:
        f['uv'] = uv
    if cull:
        f['cullface'] = cull
    return f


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
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:polonium_heater'])


def recipes():
    # the heater (card 125): a steel drum with a window each side
    G.recipe('crafting/polonium_heater', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'G G', 'SSS'],
        'key': {'S': {'tag': 'forge:plates/steel'}, 'G': G.item('minecraft:glass_pane')},
        'result': G.item('esoterra_core:polonium_heater')})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """polonium_heater/intro (PoloniumHeaterScenes.heater): a heater in the middle of a plate five across, cold, and a
    basin on it."""
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('esoterra_core:polonium_heater', {'heat': 'cold'}, {'id': ('string', 'esoterra_core:polonium_heater')})
    b[(2, 2, 2)] = ('create:basin', {'facing': 'down'}, {'id': ('string', 'create:basin')})
    G.lamp_post(b, 0, 4)
    G.save_structure('polonium_heater/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {'block.esoterra_core.polonium_heater': 'Polonium Heater'}
    tip = lambda name, line, kind='item': text.__setitem__(f'{kind}.esoterra_core.{name}.tooltip.summary', line)
    rule = lambda name, n, condition, behaviour, kind='block': text.update({
        f'{kind}.esoterra_core.{name}.tooltip.condition{n}': condition,
        f'{kind}.esoterra_core.{name}.tooltip.behaviour{n}': behaviour})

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
        'esoterra_core.jei.info.polonium_heater': (
            'Polonium beads set into a Polonium Heater heat whatever stands on it as a fire would: Searing over two '
            'beads\' worth, Hot over one, Warm over half a bead, up to four. Polonium halves every 138 days, so it '
            'cools a step about every 138 days: top it up as it fades. Broken, it keeps its polonium.'),
    })

    # what the bead is for now, after the line gen_pile gave it
    uses = [('item.esoterra_core.polonium_bead', 'In a Polonium Heater',
             'Its heat warms whatever stands on the heater, with no fuel, for a few months.')]

    def merge(obj):
        obj.update(text)
        for key, condition, behaviour in uses:
            n = 1
            while obj.get(f'{key}.tooltip.condition{n}') not in (None, condition):
                n += 1
            obj[f'{key}.tooltip.condition{n}'] = condition
            obj[f'{key}.tooltip.behaviour{n}'] = behaviour

    D.merge_json(G.asset('lang', 'en_us.json'), merge)
