"""
What stage 8's rare earths are for (0.130.0, card 76's pick), on the picks of cards 79 to 89 (project memory,
element-goal-stage-8-uses): field magnets for Power Grid's generators, superconducting cable, and the gas lamp's
mantle. art_rare_earth_uses.py draws their pictures and gen_chem_items.py the powders; this file writes their models,
recipes, tags, loot, Ponder structures and text. gen_assets.py calls run() after gen_rare_earths, passing itself.

  the magnets  (cards 79 to 81) neodymium, iron and boron melted together at Blazing and cast thin, or the same with a
               button of dysprosium, or samarium and cobalt with a little iron, copper and zirconium: brittle flakes,
               which hydrogen soaks into and bursts into powder, as magnet makers crumble theirs. Four of the powder
               compacted onto a steel plate and sintered in the Sintering Clamp make a field magnet with no field yet,
               until Power Grid's Electromagnet magnetizes it drawing 5 A or more (magnets/StrongField). Set round a
               generator's rotor, faces toward it, magnets give it a field as windings do, for nothing; heat weakens
               them, and past their kind's limit for good (magnets/MagnetKind)
  the cable    (cards 82 to 85) yttria boiled out of the bank's yttrium liquor, witherite from barium sulfide and soda
               ash, black copper oxide fired from copper: one, two and three of them stirred hot in oxygen make YBCO,
               the 1-2-3 superconductor of 1987, laid on a nickel tape under silver, wound round a copper former and
               sealed under vacuum in an aluminium jacket. Its terminations, piped liquid nitrogen, join as one point
               of the circuit while it is cold (superconductor/CableTerminationBlockEntity)
  the lamp     (cards 86 to 88) a brass lantern on a burner, piped any gas that burns clean; a cotton stocking soaked in
               thorium and cerium in nitric acid is Welsbach's mantle, which burns away to the glowing ash that lit
               the world's streets from the 1890s (gaslamp/GasLampBlock)
"""
import itertools

import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

KINDS = ['neodymium', 'neodymium_dysprosium', 'samarium_cobalt']
# drawn as the chemicals' items are (gen_chem_items.POWDERS)
DRAWN = [f'{kind}_magnet_powder' for kind in KINDS] + ['yttria', 'barium_carbonate', 'copper_oxide', 'ybco_blend',
                                                       'ybco']
# drawn by hand (art_rare_earth_uses)
HAND = ([f'{kind}_magnet_alloy' for kind in KINDS] + [f'pressed_{kind}_magnet' for kind in KINDS]
        + ['incomplete_superconducting_tape', 'superconducting_tape', 'superconducting_cable_core', 'mantle_stocking',
           'gas_mantle'])
MAGNETS = [f'{kind}_field_magnet' for kind in KINDS]
BLOCKS = MAGNETS + ['superconducting_cable', 'cable_termination', 'gas_lamp']

# ---- the magnets: how hot each keeps its field, as MagnetKind.limit has it (card 80's pick), for the text
LIMITS = {'neodymium': 80, 'neodymium_dysprosium': 180, 'samarium_cobalt': 300}
# the Sintering Clamp's joules and least watts: magnets sinter at about 1,080 C (samarium-cobalt nearer 1,200), far
# below tungsten's 120 kJ at 2 kW
SINTERING = {'neodymium': (40000, 1000), 'neodymium_dysprosium': (40000, 1000), 'samarium_cobalt': (50000, 1000)}
# powder a pressed magnet takes, compacted onto a steel plate, its yoke
POWDER_PER_MAGNET = 4
# the field a strong-field magnetizing wants, as StrongField.CURRENT has it
MAGNETIZING_AMPS = 5
# ---- the cable's liquid nitrogen (CableNetwork): a millibucket a block of cable every 30 s, and one a second at each
# termination, where it meets the warm world
CABLE_BOIL_SECONDS, END_BOIL = 30, 1
# ---- the lamp (GasLampBlockEntity.TICKS_PER_MB): a millibucket every 20 s
LAMP_SECONDS_PER_MB = 20
LAMP_GASES = ['fuel_gas', 'methane', 'hydrogen', 'ethylene']

SIDES = ['north', 'east', 'south', 'west', 'up', 'down']
AXIS = {'north': 'z', 'south': 'z', 'east': 'x', 'west': 'x', 'up': 'y', 'down': 'y'}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east', 'up': 'down', 'down': 'up'}
# a part drawn facing north, turned to face each side (as a furnace's front is)
TURN = {'north': {}, 'south': {'y': 180}, 'east': {'y': 90}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}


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


def textures():
    for name in DRAWN:
        G.save_png(gen_chem_items.texture(name), G.asset('textures', 'item', name + '.png'))


# ------------------------------------------------------------------------------------------------ models

def face(tex, uv=None, cull=None, rotation=None):
    f = {'texture': tex}
    if uv is not None:
        f['uv'] = uv
    if cull:
        f['cullface'] = cull
    if rotation:
        f['rotation'] = rotation
    return f


def box(frm, to, tex, skip=(), cull=()):
    """A box with every face but those in `skip`, each mapped where it lies on the texture, as Minecraft maps a box with
    no uv given, those in `cull` culled against a block beside them."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    auto = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
            'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0],
            'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    return {'from': list(frm), 'to': list(to),
            'faces': {d: face(tex, uv, cull=d if d in cull else None) for d, uv in auto.items() if d not in skip}}


def magnet_model(kind):
    """
    A field magnet facing north (FieldMagnetBlock): a slab of magnet tiles half a block deep, a pixel in from the
    block's edges, on a laminated steel yoke filling the back half, bolted across its back. The slab's face is the
    one turned to the rotor.
    """
    return {
        'parent': 'minecraft:block/block',
        'textures': {'face': f'esoterra_core:block/{kind}_field_magnet',
                     'side': f'esoterra_core:block/{kind}_field_magnet_side',
                     'yoke': 'esoterra_core:block/field_magnet_yoke', 'back': 'esoterra_core:block/field_magnet_back',
                     'particle': f'esoterra_core:block/{kind}_field_magnet'},
        'elements': [
            {'from': [1, 1, 0], 'to': [15, 15, 8], 'faces': {
                'north': face('#face', [1, 1, 15, 15], cull='north'),
                'east': face('#side', [8, 1, 16, 15]), 'west': face('#side', [0, 1, 8, 15]),
                'up': face('#side', [1, 0, 15, 8]), 'down': face('#side', [1, 8, 15, 16])}},
            {'from': [0, 0, 8], 'to': [16, 16, 16], 'faces': {
                'north': face('#yoke', [0, 0, 16, 16]), 'south': face('#back', [0, 0, 16, 16], cull='south'),
                'east': face('#yoke', [0, 0, 8, 16], cull='east'), 'west': face('#yoke', [8, 0, 16, 16], cull='west'),
                'up': face('#yoke', [0, 8, 16, 16], cull='up'), 'down': face('#yoke', [0, 0, 16, 8], cull='down')}},
        ]}


# The cable, half a block across as Create's pipes are (SuperconductingCableBlock): its corrugated jacket's ridges run
# round it, so the texture's columns (ridge, groove, ridge...) go along its length and its rows 4 to 11 across it
CABLE = 'esoterra_core:block/superconducting_cable'
CABLE_END = 'esoterra_core:block/superconducting_cable_end'


def cable_side(uv):
    """An arm's or a middle's four long faces along z, lit across its top: the top and foot take the picture turned a
    quarter, so its ridges still run round the cable."""
    return {'east': face('#cable', uv), 'west': face('#cable', uv), 'up': face('#cable', uv, rotation=90),
            'down': face('#cable', uv, rotation=90)}


def cable_models():
    textures = {'cable': CABLE, 'end': CABLE_END, 'particle': CABLE}
    model = lambda name, elements: D.model(name, {'parent': 'minecraft:block/block', 'textures': textures,
                                                  'elements': elements})
    # an arm from the middle to the north edge, open at both ends: it meets the next block's arm, or a termination's
    # port (the ridge stays on even columns, so ridges and grooves alternate on across the joins)
    model('superconducting_cable_arm', [{'from': [4, 4, 0], 'to': [12, 12, 4], 'faces': cable_side([2, 4, 6, 12])}])
    # the middle of a straight run along z, open at both ends, where its arms or caps go
    model('superconducting_cable_middle', [{'from': [4, 4, 4], 'to': [12, 12, 12], 'faces': cable_side([4, 4, 12, 12])}])
    # where it turns or branches, a joint: a bolted cover on every face no arm leaves by
    model('superconducting_cable_joint', [{'from': [4, 4, 4], 'to': [12, 12, 12], 'faces': {
        d: face('#end', [4, 4, 12, 12]) for d in SIDES}}])
    # a dead end's flange, on the north end of the middle
    model('superconducting_cable_cap', [{'from': [3, 3, 3], 'to': [13, 13, 4], 'faces': {
        'north': face('#end', [3, 3, 13, 13]), 'south': face('#end', [3, 3, 13, 13]),
        'west': face('#end', [3, 3, 4, 13]), 'east': face('#end', [12, 3, 13, 13]),
        'up': face('#end', [3, 3, 13, 4]), 'down': face('#end', [3, 12, 13, 13])}}])
    # in the hand: a straight length, flanged at both ends
    D.item_model('superconducting_cable', {
        'parent': 'minecraft:block/block', 'textures': textures,
        'elements': [
            {'from': [4, 4, 1], 'to': [12, 12, 15], 'faces': cable_side([1, 4, 15, 12])},
            {'from': [3, 3, 0], 'to': [13, 13, 1], 'faces': {
                'north': face('#end', [3, 3, 13, 13]), 'south': face('#end', [3, 3, 13, 13]),
                'west': face('#end', [3, 3, 4, 13]), 'east': face('#end', [12, 3, 13, 13]),
                'up': face('#end', [3, 3, 13, 4]), 'down': face('#end', [3, 12, 13, 13])}},
            {'from': [3, 3, 15], 'to': [13, 13, 16], 'faces': {
                'north': face('#end', [3, 3, 13, 13]), 'south': face('#end', [3, 3, 13, 13]),
                'west': face('#end', [3, 3, 4, 13]), 'east': face('#end', [12, 3, 13, 13]),
                'up': face('#end', [3, 3, 13, 4]), 'down': face('#end', [3, 12, 13, 13])}},
        ],
        'display': {'gui': {'rotation': [30, 45, 0], 'scale': [0.625, 0.625, 0.625]}}})

    # its blockstate: an arm toward every side it joins; a straight middle while everything it joins lies along one
    # axis (along x with nothing joined), a flange on each end of that axis nothing joins, else a joint
    def only_along(axis, joined):
        """Conditions for: every side joined lies along `axis`, and `joined` is."""
        others = {s: 'false' for s in SIDES if AXIS[s] != axis}
        return dict(others, **{joined: 'true'})

    off_axes = lambda axis: {s: 'false' for s in SIDES if AXIS[s] != axis}
    parts = [{'when': {side: 'true'}, 'apply': dict(model='esoterra_core:block/superconducting_cable_arm', **TURN[side])}
             for side in SIDES]
    middle = 'esoterra_core:block/superconducting_cable_middle'
    parts.append({'when': off_axes('x'), 'apply': {'model': middle, 'y': 90}})
    parts.append({'when': {'OR': [only_along('y', 'up'), only_along('y', 'down')]}, 'apply': {'model': middle, 'x': 90}})
    parts.append({'when': {'OR': [only_along('z', 'north'), only_along('z', 'south')]}, 'apply': {'model': middle}})
    # a flange where a straight run ends: along x with or without its other end joined, along y and z only with it
    cap = 'esoterra_core:block/superconducting_cable_cap'
    for side in SIDES:
        axis = AXIS[side]
        when = dict(off_axes(axis), **{side: 'false'})
        if axis != 'x':
            when[OPPOSITE[side]] = 'true'
        parts.append({'when': when, 'apply': dict(model=cap, **TURN[side])})
    # a joint wherever two axes meet: a side of one axis and a side of another both joined
    joint = []
    for a, b in itertools.combinations(['x', 'y', 'z'], 2):
        for s in (s for s in SIDES if AXIS[s] == a):
            for t in (t for t in SIDES if AXIS[t] == b):
                joint.append({s: 'true', t: 'true'})
    parts.append({'when': {'OR': joint}, 'apply': {'model': 'esoterra_core:block/superconducting_cable_joint'}})
    D.states('superconducting_cable', {'multipart': parts})


# The Cable Termination (CableTerminationBlock): an aluminium cryostat a pixel in from the block's sides and 12 high,
# two porcelain bushings on its lid, the positive west and the negative east, where its terminals are; a port toward
# each side a cable joins, from the block's edge to the cryostat's wall
TERMINATION_VESSEL = ([1, 0, 1], [15, 12, 15])
BUSHINGS = (([2, 12, 6], [6, 16, 10]), ([10, 12, 6], [14, 16, 10]))


def termination_models():
    (x0, y0, z0), (x1, y1, z1) = TERMINATION_VESSEL
    vessel = {'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': {
        'north': face('#side', [1, 4, 15, 16]), 'south': face('#side', [1, 4, 15, 16]),
        'east': face('#side', [1, 4, 15, 16]), 'west': face('#side', [1, 4, 15, 16]),
        'up': face('#top', [1, 1, 15, 15]), 'down': face('#top', [1, 1, 15, 15], cull='down')}}
    bushings = [{'from': frm, 'to': to, 'faces': dict(
        {d: face('#bushing', [0, 0, 4, 4]) for d in ('north', 'south', 'east', 'west')},
        up=face('#bushing_top', [6, 6, 10, 10], cull='up'))} for frm, to in BUSHINGS]
    for suffix in ('', '_cold'):
        D.model('cable_termination' + suffix, {
            'parent': 'minecraft:block/block',
            'textures': {'side': f'esoterra_core:block/cable_termination_side{suffix}',
                         'top': f'esoterra_core:block/cable_termination_top{suffix}',
                         'bushing': 'esoterra_core:block/cable_termination_bushing',
                         'bushing_top': 'esoterra_core:block/cable_termination_bushing_top',
                         'particle': f'esoterra_core:block/cable_termination_side{suffix}'},
            'elements': [vessel] + bushings})
    D.model('cable_termination_port', {
        'parent': 'minecraft:block/block', 'textures': {'cable': CABLE, 'particle': CABLE},
        'elements': [{'from': [4, 4, 0], 'to': [12, 12, 1], 'faces': cable_side([2, 4, 3, 12])}]})
    parts = [{'when': {'cold': 'false'}, 'apply': {'model': 'esoterra_core:block/cable_termination'}},
             {'when': {'cold': 'true'}, 'apply': {'model': 'esoterra_core:block/cable_termination_cold'}}]
    for side in ('north', 'east', 'south', 'west'):
        parts.append({'when': {side: 'true'},
                      'apply': dict(model='esoterra_core:block/cable_termination_port', **TURN[side])})
    D.states('cable_termination', {'multipart': parts})
    D.item_model('cable_termination', {'parent': 'esoterra_core:block/cable_termination'})


# The Gas Lamp (GasLampBlock), standing: a brass floor two pixels thick, a post at each corner of the glass, the four
# panes half a pixel in from the posts' outer faces, a brim and a cap over them and a vent on top; a burner on the
# floor, and over it the mantle or the bare flame. Hanging, all of it a pixel higher, the vent the pipe it hangs from
LAMP_TEXTURES = {'brass': 'esoterra_core:block/gas_lamp_brass', 'glass': 'esoterra_core:block/gas_lamp_glass',
                 'particle': 'esoterra_core:block/gas_lamp_brass'}
# the glass's faces show the texture's pixels 4 to 10 across and 2 to 10 down, where its streaks are
GLASS_UV = [4, 2, 11, 11]


def lamp_body(dy):
    brass = '#brass'
    elements = [box([3, dy, 3], [13, 2 + dy, 13], brass, cull=('down',) if dy == 0 else ())]
    for x in (4, 11):
        for z in (4, 11):
            elements.append(box([x, 2 + dy, z], [x + 1, 11 + dy, z + 1], brass, skip=('up', 'down')))
    elements.append({'from': [4.5, 2 + dy, 4.5], 'to': [11.5, 11 + dy, 11.5], 'faces': {
        d: face('#glass', GLASS_UV) for d in ('north', 'south', 'east', 'west')}})
    elements.append(box([3, 11 + dy, 3], [13, 13 + dy, 13], brass))
    elements.append(box([5, 13 + dy, 5], [11, 15, 11], brass, skip=('down',)))
    elements.append(box([7, 15, 7], [9, 16, 9], brass, skip=('down',), cull=('up',)))
    elements.append(box([7, 2 + dy, 7], [9, 4 + dy, 9], brass, skip=('down',)))
    return elements


def lamp_mantle(dy, look):
    """The mantle on the burner, a stocking's knit gathered at its top: cloth, its ash, or the ash glowing white."""
    element = {'from': [6, 4 + dy, 6], 'to': [10, 9 + dy, 10], 'faces': dict(
        {d: face('#mantle', [0, 0, 4, 5]) for d in ('north', 'south', 'east', 'west')},
        up=face('#mantle', [0, 0, 4, 4]), down=face('#mantle', [0, 1, 4, 5]))}
    if look == 'glow':
        element['forge_data'] = {'block_light': 15, 'sky_light': 15}
        element['shade'] = False
    return {'parent': 'minecraft:block/block',
            'textures': {'mantle': f'esoterra_core:block/gas_lamp_mantle_{look}',
                         'particle': 'esoterra_core:block/gas_lamp_brass'},
            'elements': [element]}


def lamp_flame(dy):
    """The bare flame on the burner, two crossed panes of it, at full light."""
    glow = {'forge_data': {'block_light': 15, 'sky_light': 15}, 'shade': False}
    uv = [5, 4, 11, 11]
    return {'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'flame': 'esoterra_core:block/gas_lamp_flame',
                         'particle': 'esoterra_core:block/gas_lamp_flame'},
            'elements': [
                dict({'from': [5, 4 + dy, 8], 'to': [11, 11 + dy, 8], 'faces': {
                    'north': face('#flame', uv), 'south': face('#flame', uv)}}, **glow),
                dict({'from': [8, 4 + dy, 5], 'to': [8, 11 + dy, 11], 'faces': {
                    'east': face('#flame', uv), 'west': face('#flame', uv)}}, **glow)]}


def lamp_models():
    for dy, suffix in ((0, ''), (1, '_hanging')):
        D.model('gas_lamp' + suffix, {'parent': 'minecraft:block/block', 'textures': LAMP_TEXTURES,
                                      'elements': lamp_body(dy)})
        for look in ('cloth', 'ash', 'glow'):
            D.model(f'gas_lamp_mantle_{look}{suffix}', lamp_mantle(dy, look))
        D.model('gas_lamp_flame' + suffix, lamp_flame(dy))
    parts = []
    for hanging, suffix in (('false', ''), ('true', '_hanging')):
        model = lambda name: {'model': f'esoterra_core:block/{name}{suffix}'}
        parts += [
            {'when': {'hanging': hanging}, 'apply': model('gas_lamp')},
            {'when': {'hanging': hanging, 'mantle': 'new'}, 'apply': model('gas_lamp_mantle_cloth')},
            {'when': {'hanging': hanging, 'mantle': 'ash', 'lit': 'false'}, 'apply': model('gas_lamp_mantle_ash')},
            {'when': {'hanging': hanging, 'mantle': 'ash', 'lit': 'true'}, 'apply': model('gas_lamp_mantle_glow')},
            # a bare burner's flame, or the flame burning off a new mantle
            {'when': {'hanging': hanging, 'mantle': 'none|new', 'lit': 'true'}, 'apply': model('gas_lamp_flame')},
        ]
    D.states('gas_lamp', {'multipart': parts})
    D.item_model('gas_lamp', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/gas_lamp'}})


def models():
    for name in DRAWN + HAND:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for kind in KINDS:
        name = f'{kind}_field_magnet'
        D.model(name, magnet_model(kind))
        D.states(name, {'variants': {f'facing={side}': dict(model=f'esoterra_core:block/{name}', **turn)
                                     for side, turn in TURN.items()}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    cable_models()
    termination_models()
    lamp_models()


# ------------------------------------------------------------------------------------------------ data

def loot():
    for name in BLOCKS:
        table = G.loot_self(name)
        if name == 'gas_lamp':
            # a mantle not yet burnt off comes back with the lamp; its ash crumbles (card 87's pick)
            table['pools'].append({
                'rolls': 1, 'bonus_rolls': 0,
                'entries': [{'type': 'minecraft:item', 'name': 'esoterra_core:gas_mantle'}],
                'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'esoterra_core:gas_lamp',
                                'properties': {'mantle': 'new'}},
                               {'condition': 'minecraft:survives_explosion'}]})
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), table)


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', [f'esoterra_core:{name}' for name in BLOCKS])
    # the gases a Gas Lamp burns (GasLampBlockEntity.GASES): those that burn clean, with no soot to blacken its glass
    D.add_tag('esoterra_core', 'fluids', 'lamp_gases', [f'esoterra_core:{gas}' for gas in LAMP_GASES])


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    shaped = lambda name, pattern, key, result, count=1: G.recipe(f'crafting/{name}', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': key,
        'result': item(f'esoterra_core:{result}', count)})

    # ---- the magnets (card 81). The alloys, melted at Blazing and cast thin: Nd2Fe14B, two neodymium to fourteen
    # iron and a boron; with dysprosium in for some of the neodymium; and Sm2Co17's samarium and cobalt, with iron,
    # copper and zirconium in it as the hot-running magnets have
    iron = {'tag': 'forge:ingots/iron'}
    mixing('neodymium_magnet_alloy',
           [{'tag': 'forge:ingots/neodymium'}, iron, iron, iron, item('esoterra_core:boron')],
           [item('esoterra_core:neodymium_magnet_alloy', 4)], heat='superheated')
    mixing('neodymium_dysprosium_magnet_alloy',
           [{'tag': 'forge:ingots/neodymium'}, item('esoterra_core:dysprosium_button'), iron, iron, iron,
            item('esoterra_core:boron')],
           [item('esoterra_core:neodymium_dysprosium_magnet_alloy', 4)], heat='superheated')
    mixing('samarium_cobalt_magnet_alloy',
           [item('esoterra_core:samarium_crystal')] + [item('esoterra_core:cobalt_powder')] * 3
           + [iron, {'tag': 'forge:nuggets/copper'}, {'tag': 'forge:nuggets/zirconium'}],
           [item('esoterra_core:samarium_cobalt_magnet_alloy', 4)], heat='superheated')
    for kind in KINDS:
        # hydrogen soaks into the flakes and swells them till they burst into powder
        mixing(f'{kind}_magnet_powder', [item(f'esoterra_core:{kind}_magnet_alloy'), fluid('hydrogen', 50)],
               [item(f'esoterra_core:{kind}_magnet_powder')])
        # four of it compacted onto a steel plate, the magnet's yoke
        G.recipe(f'compacting/pressed_{kind}_magnet', {
            'type': 'create:compacting',
            'ingredients': [item(f'esoterra_core:{kind}_magnet_powder')] * POWDER_PER_MAGNET
            + [{'tag': 'forge:plates/steel'}],
            'results': [item(f'esoterra_core:pressed_{kind}_magnet')]})
        # sintered: a field magnet, as yet with no field
        energy, power = SINTERING[kind]
        G.recipe(f'sintering/{kind}_field_magnet', {
            'type': 'esoterra_core:sintering', 'energy': energy, 'min_power': power,
            'ingredients': [item(f'esoterra_core:pressed_{kind}_magnet')],
            'results': [dict(item(f'esoterra_core:{kind}_field_magnet'),
                             nbt='{BlockEntityTag:{Magnetization:0.0f}}')]})
        # magnetized under Power Grid's Electromagnet, whose field must be strong (StrongField)
        G.recipe(f'magnetization/{kind}_field_magnet', {
            'type': 'powergrid:magnetization', 'ingredients': [item(f'esoterra_core:{kind}_field_magnet')],
            'results': [item(f'esoterra_core:{kind}_field_magnet')]})

    # ---- the cable (card 85): yttria boiled out of the bank's yttrium liquor; witherite from barium sulfide and soda
    # ash (BaS + Na2CO3 -> BaCO3 + Na2S); copper fired in air to its black oxide
    G.recipe('boiling/yttria', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [fluid('yttrium_liquor', 100)], 'results': [item('esoterra_core:yttria')]})
    mixing('barium_carbonate', [item('esoterra_core:barium_sulfide'), item('esoterra_core:soda_ash'),
                                {'fluid': 'minecraft:water', 'amount': 250}],
           [item('esoterra_core:barium_carbonate')])
    G.firing('copper_oxide', {'tag': 'forge:ingots/copper'}, 'esoterra_core:copper_oxide', 'hot', 200)
    # one, two and three: YBa2Cu3O7 takes its name, 1-2-3, from them
    mixing('ybco_blend', [item('esoterra_core:yttria')] + [item('esoterra_core:barium_carbonate')] * 2
           + [item('esoterra_core:copper_oxide')] * 3, [item('esoterra_core:ybco_blend', 2)])
    # fired, and soaked in oxygen as it cools: without its seventh oxygen it never superconducts
    mixing('ybco', [item('esoterra_core:ybco_blend'), fluid('oxygen', 100)], [item('esoterra_core:ybco')],
           heat='heated')
    # the tape: YBCO laid on a nickel tape, capped with silver, and rolled down
    tape = item('esoterra_core:incomplete_superconducting_tape')
    G.recipe('sequenced_assembly/superconducting_tape', {
        'type': 'create:sequenced_assembly', 'ingredient': {'tag': 'forge:plates/nickel'},
        'transitionalItem': tape, 'loops': 1,
        'results': [dict(item('esoterra_core:superconducting_tape', 2), chance=1.0)],
        'sequence': [
            {'type': 'create:deploying', 'ingredients': [tape, item('esoterra_core:ybco')], 'results': [tape]},
            {'type': 'create:deploying', 'ingredients': [tape, {'tag': 'forge:nuggets/silver'}], 'results': [tape]},
            {'type': 'create:pressing', 'ingredients': [tape], 'results': [tape]}]})
    # wound round a copper former, and sealed in an evacuated aluminium jacket
    G.recipe('coiling/superconducting_cable_core', {
        'type': 'esoterra_core:coiling', 'processingTime': 200, 'colour': '#d6dadf',
        'ingredients': [{'tag': 'forge:ingots/copper'}, item('esoterra_core:superconducting_tape'),
                        item('esoterra_core:superconducting_tape')],
        'results': [item('esoterra_core:superconducting_cable_core')]})
    G.recipe('vacuum_sealing/superconducting_cable', {
        'type': 'esoterra_core:vacuum_sealing',
        'ingredients': [item('esoterra_core:superconducting_cable_core'), {'tag': 'forge:plates/aluminium'},
                        {'tag': 'forge:plates/aluminium'}],
        'results': [item('esoterra_core:superconducting_cable', 4)], 'min_speed': 128, 'heat': 'hot',
        'processingTime': 100})
    # the termination: an aluminium cryostat round the cable's end, Power Grid's heavy connectors on top
    shaped('cable_termination', ['H H', 'ACA', 'AAA'],
           {'H': item('powergrid:heavy_wire_connector'), 'A': {'tag': 'forge:plates/aluminium'},
            'C': item('esoterra_core:superconducting_cable')}, 'cable_termination')

    # ---- the lamp (cards 86 to 88): a stocking knitted of cotton, soaked in thorium and cerium nitrates, as
    # Welsbach's mantles were: thorium hydroxide and a little ceric hydroxide in nitric acid
    G.recipe('crafting/mantle_stocking', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('minecraft:string'), item('minecraft:string')],
        'result': item('esoterra_core:mantle_stocking')})
    mixing('gas_mantle', [item('esoterra_core:mantle_stocking')] * 4
           + [item('esoterra_core:thorium_hydroxide'), item('esoterra_core:ceric_hydroxide'), fluid('nitric_acid', 100)],
           [item('esoterra_core:gas_mantle', 4)])
    shaped('gas_lamp', [' S ', 'G G', 'NPN'],
           {'S': {'tag': 'forge:plates/brass'}, 'G': {'tag': 'forge:glass_panes'},
            'N': {'tag': 'forge:nuggets/brass'}, 'P': item('create:fluid_pipe')}, 'gas_lamp')


# ------------------------------------------------------------------------------------------------ Ponder

def termination_state(cold=False, **joined):
    return ('esoterra_core:cable_termination', dict(
        {side: 'true' if joined.get(side) else 'false' for side in ('north', 'east', 'south', 'west')},
        cold='true' if cold else 'false'))


def cable_state(*joined):
    return ('esoterra_core:superconducting_cable', {side: 'true' if side in joined else 'false' for side in SIDES})


def ponder_schematics():
    """
    Each looked at from the north-west, so that x runs away to the left and z away to the right.

    field_magnet/intro (FieldMagnetScenes.intro), a plate seven across: a Power Grid generator along x at (1..5,2,3),
    a block up, its commutator at the west end facing east, two rotors, its clutch, and a creative motor driving it from
    the east, on andesite casings; round the rotors, neodymium field magnets below (y 1), above (y 3) and on the far
    side (z 4), each facing its rotor, so the near side shows the rotors turning. In front, an Electromagnet at (5,3,1)
    over a depot at (5,1,1), on a column of casings at (6,1..3,1). The plant's lamp post stands in the right corner.

    superconducting_cable/intro (SuperconductorScenes.intro), a plate seven across: two Cable Terminations at (1,1,3)
    and (5,1,3), cable between them along x; a tank of liquid nitrogen at (1,1,5) feeding the near one through an
    aluminium pump at (1,1,4), turned by a cog over it from a motor on the tank; a creative voltage source at (1,1,1)
    for the near one's wires, and an electric motor at (5,1,1) on the far one's.

    gas_lamp/intro (GasLampScenes.intro), a plate five across: a brass pipe coming in along z at the foot of the plate,
    up a post at (2,1..3,2) to a Gas Lamp standing on it at (2,4,2), and an arm off the post's top west to (0,3,2),
    toward the viewer and clear of the title, a second lamp hanging under its end at (0,2,2) over a lever (0,1,2).
    """
    b = {}
    G.plate(b, 7, 'plant')
    for x in (1, 4, 5):
        b[(x, 1, 3)] = ('create:andesite_casing', {})
    b[(1, 2, 3)] = ('powergrid:generator_commutator', {'facing': 'east'})
    for x in (2, 3):
        b[(x, 2, 3)] = ('powergrid:generator_induction_rotor', {'axis': 'x'})
        b[(x, 1, 3)] = ('esoterra_core:neodymium_field_magnet', {'facing': 'up'})
        b[(x, 3, 3)] = ('esoterra_core:neodymium_field_magnet', {'facing': 'down'})
        b[(x, 2, 4)] = ('esoterra_core:neodymium_field_magnet', {'facing': 'north'})
    b[(4, 2, 3)] = ('powergrid:generator_clutch', {'facing': 'east', 'powered': 'false'})
    b[(5, 2, 3)] = ('create:creative_motor', {'facing': 'west'})
    b[(5, 1, 1)] = ('create:depot', {})
    b[(5, 3, 1)] = ('powergrid:electromagnet', {})
    for y in (1, 2, 3):
        b[(6, y, 1)] = ('create:andesite_casing', {})
    G.lamp_post(b, 0, 6)
    G.save_structure('field_magnet/intro', (7, 5, 7), b)

    b = {}
    G.plate(b, 7, 'plant')
    b[(1, 1, 3)] = termination_state(east=True)
    for x in (2, 3, 4):
        b[(x, 1, 3)] = cable_state('east', 'west')
    b[(5, 1, 3)] = termination_state(west=True)
    b[(1, 1, 4)] = ('esoterra_core:aluminium_mechanical_pump', {'facing': 'north', 'waterlogged': 'false'})
    b[(1, 2, 4)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='z')
    b[(1, 2, 5)] = ('create:creative_motor', {'facing': 'north'})
    b[(1, 1, 5)] = ('esoterra_core:aluminium_fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'},
                    G.tank_nbt((1, 1, 5), (1, 1, 5), 1, 1, 'esoterra_core:liquid_nitrogen', 6000,
                               be='esoterra_core:aluminium_fluid_tank'))
    b[(1, 1, 1)] = ('powergrid:creative_voltage_source', {'facing': 'north'})
    b[(5, 1, 1)] = ('powergrid:electric_motor', {'facing': 'west'})
    G.save_structure('superconducting_cable/intro', (7, 4, 7), b)

    b = {}
    G.plate(b, 5, 'plant')
    pipe = lambda *sides: G.axis_pipe('esoterra_core:brass_fluid_pipe', *sides)
    b[(2, 1, 0)] = pipe('north', 'south')
    b[(2, 1, 1)] = pipe('north', 'south')
    b[(2, 1, 2)] = pipe('north', 'up')
    b[(2, 2, 2)] = pipe('up', 'down')
    b[(2, 3, 2)] = pipe('down', 'up', 'west')
    b[(1, 3, 2)] = pipe('east', 'west')
    b[(0, 3, 2)] = pipe('east', 'down')
    b[(2, 4, 2)] = ('esoterra_core:gas_lamp', {'hanging': 'false', 'lit': 'false', 'mantle': 'none'})
    b[(0, 2, 2)] = ('esoterra_core:gas_lamp', {'hanging': 'true', 'lit': 'false', 'mantle': 'none'})
    # the lever that shuts the hanging lamp's gas, on the floor under it
    b[(0, 1, 2)] = ('minecraft:lever', {'face': 'floor', 'facing': 'west', 'powered': 'false'})
    G.save_structure('gas_lamp/intro', (5, 5, 5), b)


# ------------------------------------------------------------------------------------------------ text

TITLES = {'neodymium': 'Neodymium', 'neodymium_dysprosium': 'Neodymium-Dysprosium',
          'samarium_cobalt': 'Samarium-Cobalt'}


def lang():
    text = {}
    put = lambda key, line: text.__setitem__(key, line)
    tip = lambda name, line, kind='item': put(f'{kind}.esoterra_core.{name}.tooltip.summary', line)

    # ---- the magnets
    alloy_lines = {
        'neodymium': 'Neodymium, iron and boron, cast thin and fast so its grains come out fine.',
        'neodymium_dysprosium': (
            'Neodymium magnet alloy with _dysprosium_ in it, which holds the field to a higher heat: the grade in '
            'electric cars\' motors.'),
        'samarium_cobalt': (
            'Samarium and cobalt, with a little iron, copper and zirconium: weaker than neodymium, but it keeps its '
            'pull hot.'),
    }
    for kind in KINDS:
        title = TITLES[kind]
        put(f'item.esoterra_core.{kind}_magnet_alloy', f'{title} Magnet Alloy')
        tip(f'{kind}_magnet_alloy', alloy_lines[kind] + ' Stir it in _hydrogen_, which soaks in and bursts it to '
                                                        'powder.')
        put(f'item.esoterra_core.{kind}_magnet_powder', f'{title} Magnet Powder')
        tip(f'{kind}_magnet_powder', f'_Compact_ {POWDER_PER_MAGNET} of it onto a _steel plate_.')
        put(f'item.esoterra_core.pressed_{kind}_magnet', f'Pressed {title} Magnet')
        tip(f'pressed_{kind}_magnet', (
            'Clamp it in a _Sintering Clamp_. It comes out a field magnet, but with no field yet.'))
        name = f'{kind}_field_magnet'
        put(f'block.esoterra_core.{name}', f'{title} Field Magnet')
        tip(name, (
            'Set round a Power Grid _generator\'s rotor_ in place of a _winding_, its face toward the rotor: a field '
            'for nothing, and stronger than any winding\'s. Each side of the rotor gives a quarter of it. The '
            'generator\'s voltage then follows its speed alone.'), 'block')
        put(f'block.esoterra_core.{name}.tooltip.condition1', 'Warm')
        put(f'block.esoterra_core.{name}.tooltip.behaviour1', (
            f'Its field weakens as it warms, from its rotor\'s _current_ or anything hot beside it. Past '
            f'_{LIMITS[kind]} °C_ what it loses stays lost.'))
        put(f'block.esoterra_core.{name}.tooltip.condition2', 'Magnetizing')
        put(f'block.esoterra_core.{name}.tooltip.behaviour2', (
            f'Fresh from the Sintering Clamp, or spent by heat, it needs an _Electromagnet_ drawing _{MAGNETIZING_AMPS} '
            f'A_ or more.'))
    text.update({
        'esoterra_core.field_magnet.weakened': 'Weakened: %s%% of its field left',
        'esoterra_core.field_magnet.dead': 'Not magnetized',
        'esoterra_core.field_magnet.magnetize': 'An Electromagnet drawing %s A or more magnetizes it',
        'esoterra_core.goggles.field_magnet.field': 'Field: %s of %s',
        'esoterra_core.goggles.field_magnet.magnetized': 'Magnetized: %s%%',
        'esoterra_core.goggles.field_magnet.temperature': 'Temperature: %s °C (lasting harm past %s °C)',
        'esoterra_core.goggles.field_magnet.no_rotor': 'Faces no rotor',
    })

    # ---- the cable
    for name, shown in (('yttria', 'Yttria'), ('barium_carbonate', 'Barium Carbonate'),
                        ('copper_oxide', 'Copper Oxide'), ('ybco_blend', 'YBCO Blend'), ('ybco', 'YBCO'),
                        ('incomplete_superconducting_tape', 'Incomplete Superconducting Tape'),
                        ('superconducting_tape', 'Superconducting Tape'),
                        ('superconducting_cable_core', 'Superconducting Cable Core')):
        put(f'item.esoterra_core.{name}', shown)
    put('block.esoterra_core.superconducting_cable', 'Superconducting Cable')
    put('block.esoterra_core.cable_termination', 'Cable Termination')
    tip('yttria', 'Yttrium oxide, boiled out of the separation bank\'s _yttrium liquor_. The 1 in YBCO\'s 1-2-3.')
    tip('barium_carbonate', 'Barium sulfide stirred with _soda ash_ in water. The 2 in YBCO\'s 1-2-3.')
    tip('copper_oxide', 'Copper _fired Hot_ in air, black all through. The 3 in YBCO\'s 1-2-3.')
    tip('ybco_blend', (
        'One yttria, two barium carbonate, three copper oxide. Stir it _heated_ in _oxygen_: without its seventh '
        'oxygen it never superconducts.'))
    tip('ybco', (
        'Yttrium barium copper oxide, a black ceramic that loses all resistance below _93 K_. Found in 1987, it was '
        'the first superconductor that liquid nitrogen, at 77 K, could keep cold.'))
    tip('superconducting_tape', (
        'YBCO on nickel tape under a skin of _silver_, which carries the current for the moment the cable goes warm. '
        'Wind two round a copper ingot in a _Coil Winder_.'))
    tip('superconducting_cable_core', 'Seal it in _aluminium_ in a _Pressurizer_: the jacket\'s vacuum keeps the cold in.')
    tip('superconducting_cable', (
        'Laid like a pipe, it joins whatever cable or _Cable Termination_ is beside it. Kept cold with liquid '
        'nitrogen it has _no resistance_ at all: every termination on it is one point of the circuit.'), 'block')
    tip('cable_termination', (
        'Where superconducting cable meets Power Grid\'s _wires_, a terminal on each bushing: _positive_ west, '
        '_negative_ east. Cable joins its sides and foot; pipe _liquid nitrogen_ into it on any side but its top.'),
        'block')
    put('block.esoterra_core.cable_termination.tooltip.condition1', 'Cold')
    put('block.esoterra_core.cable_termination.tooltip.behaviour1', (
        'Every termination on the cable joins: positive to positive, negative to negative, with _no resistance_ and '
        'no limit to the current.'))
    put('block.esoterra_core.cable_termination.tooltip.condition2', 'Nitrogen')
    put('block.esoterra_core.cable_termination.tooltip.behaviour2', (
        f'The cable boils off _1 mB_ a block every _{CABLE_BOIL_SECONDS} s_, and each termination _{END_BOIL} mB a '
        f'second_. Run dry and it _quenches_: its terminations part until it is cold again.'))
    text.update({
        'esoterra_core.goggles.cable_termination.cold': 'Cold: one with %s more, over %s blocks of cable',
        'esoterra_core.goggles.cable_termination.cold_alone': 'Cold, but alone on its cable',
        'esoterra_core.goggles.cable_termination.quenched': 'Quenched: no liquid nitrogen',
        'esoterra_core.goggles.cable_termination.cooling': 'Cooling down',
        'esoterra_core.goggles.cable_termination.nitrogen': 'Liquid nitrogen: %s / %s mB, boiling off %s mB/s',
    })

    # ---- the lamp
    put('item.esoterra_core.mantle_stocking', 'Mantle Stocking')
    put('item.esoterra_core.gas_mantle', 'Gas Mantle')
    put('block.esoterra_core.gas_lamp', 'Gas Lamp')
    tip('mantle_stocking', 'A knitted cotton stocking. Soak four in _nitric acid_ with _thorium_ and _cerium_ for mantles.')
    tip('gas_mantle', (
        'A stocking soaked in thorium with a pinch of cerium, as Carl Auer von Welsbach made them in 1891. Right-click '
        'it onto a _Gas Lamp\'s_ burner.'))
    put('item.esoterra_core.gas_mantle.tooltip.condition1', 'Radioactive')
    put('item.esoterra_core.gas_mantle.tooltip.behaviour1', (
        'Harmless in a pocket for now. Stage 9\'s _Geiger counter_ will hear it.'))
    tip('gas_lamp', (
        'A brass lantern on a gas burner, as streets were lit in the 1800s. Pipe it _fuel gas_, _methane_, _hydrogen_ '
        f'or _ethylene_ from below, or from above if it hangs: _1 mB_ every _{LAMP_SECONDS_PER_MB} s_.'), 'block')
    put('block.esoterra_core.gas_lamp.tooltip.condition1', 'Bare')
    put('block.esoterra_core.gas_lamp.tooltip.behaviour1', 'Its flame gives a weak yellow light.')
    put('block.esoterra_core.gas_lamp.tooltip.condition2', 'With a mantle')
    put('block.esoterra_core.gas_lamp.tooltip.behaviour2', (
        'A _Gas Mantle_ on the burner burns away the first time it lights, to an ash that glows _white_ and lights '
        'as much as a lantern. The ash is so fragile that breaking the lamp loses it.'))
    put('block.esoterra_core.gas_lamp.tooltip.condition3', 'Powered')
    put('block.esoterra_core.gas_lamp.tooltip.behaviour3', 'A redstone signal shuts its gas off.')
    text.update({
        'esoterra_core.goggles.gas_lamp.empty': 'No gas',
        'esoterra_core.goggles.gas_lamp.gas': '%s: %s / %s mB, about %s minutes',
        'esoterra_core.goggles.gas_lamp.shut': 'Shut off by a redstone signal',
        'esoterra_core.goggles.gas_lamp.mantle_none': 'A bare flame',
        'esoterra_core.goggles.gas_lamp.mantle_new': 'A new mantle: it burns off as the lamp lights',
        'esoterra_core.goggles.gas_lamp.mantle_ash': 'Its mantle glows',
    })
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
