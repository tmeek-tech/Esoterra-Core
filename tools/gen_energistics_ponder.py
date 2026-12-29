"""
The builds in Applied Energistics' Ponder scenes (0.165.0; ponder/EnergisticsScenes and ponder/Network*Scenes show them). Only a
game with that mod has the scenes; their schematics, energistics/*, name its blocks. Since 0.166.0 they stand in for that
mod's guide, which Taran had taken out ("remove the guide so that ponder replaces it"), and cover what it did.

That mod works out how a cable, a drive or a terminal looks on the server and sends it to the client. A Ponder scene has no
server, so a schematic carries the look itself, in a compound called visual: which of a cable's sides are joined and how
many channels run through it, whether a part is lit, what cells a drive holds. (mixin/EnergisticsPonderMixin makes the mod
keep it when a scene is wound back.) laid() writes it for a whole network, each cable finding what it touches.

gen_energistics.run() calls run().
"""
G = None  # gen_assets, set by run()

STEP = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
BACK = {'down': 'up', 'up': 'down', 'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}
YES, NO = ('byte', 1), ('byte', 0)
# parts that lead on to the next cable
BRIDGES = {'toggle_bus', 'inverted_toggle_bus', 'quartz_fiber'}


def run(gen):
    global G
    G = gen
    # before a network
    meteorite()
    growing()
    budding()
    charger()
    crystals()
    processors()
    # a network
    network()
    power()
    channels()
    cables()
    buses()
    autocrafting()
    bridge()
    tunnel()
    # what it keeps, and what shows it
    cells()
    sorting()
    terminals()
    wireless()
    # what works for it
    emitter()
    planes()
    interfaces()
    patterns()
    # what reaches further
    condenser()
    anchor()
    spatial()
    # what a player holds
    painting()
    tools()


# ------------------------------------------------------------------------------------------------ blocks

def off(pos, side):
    return tuple(a + b for a, b in zip(pos, STEP[side]))


def turned(name, facing='north', spin=0, nbt=None, **props):
    """A block of the mod's that turns any way: which way its front looks."""
    state = {'facing': facing, 'spin': spin, **props}
    return (f'ae2:{name}', state, nbt) if nbt else (f'ae2:{name}', state)


def drive(facing, cells, online=True):
    """An ME Drive with these cells in it, from the top left, each lit as one with room to spare or as (cell, state) says."""
    look = {'online': YES if online else NO}
    for i, cell in enumerate(cells):
        if cell:
            name, state = cell if isinstance(cell, tuple) else (cell, 'not_empty')
            look[f'cell{i}'] = ('compound', {'id': ('string', f'ae2:{name}'), 'state': ('string', state)})
    return turned('drive', facing, nbt={'id': ('string', 'ae2:drive'), 'visual': ('compound', look)})


def laid(b, cables, parts=None, joins=(), on=True, channels=None):
    """
    Lays a network's cables: {pos: the cable's item}. Each joins the cables next to it, unless both are dyed and not alike,
    and the blocks at {@code joins}, but not through a part on that side of either, unless it is one of BRIDGES, which the
    cable across from it joins. {@code parts}: {(pos, side): the part's item}, or (item, {more of its look}), facing that
    way. {@code channels}: {pos: {side: how many run through it there}}, which a smart cable shows.
    """
    parts, channels = parts or {}, channels or {}
    dye = lambda kind: kind[:kind.index('_smart' if '_smart' in kind else '_covered' if '_covered' in kind else '_glass')]
    for pos, kind in cables.items():
        sides = []
        for side in STEP:
            there = off(pos, side)
            across = parts.get((there, BACK[side]))
            if across and (across[0] if isinstance(across, tuple) else across) in BRIDGES and (pos, side) not in parts:
                sides.append(side)
                continue
            if (pos, side) in parts or across:
                continue
            if there in cables and dye(kind) != dye(cables[there]) and 'fluix' not in (dye(kind), dye(cables[there])):
                continue
            if there in cables or there in joins:
                sides.append(side)
        lit = YES if on else NO
        lines = {f'channels{side.capitalize()}': ('int', n) for side, n in channels.get(pos, {}).items()}
        nbt = {'id': ('string', 'ae2:cable_bus'), 'hasRedstone': ('int', 1), 'cable': ('compound', {
            'id': ('string', f'ae2:{kind}'),
            'visual': ('compound', {'powered': lit, 'missingChannel': NO, **(lines or {'channels': ('int', 0)}),
                                    'connections': ('list', ('string', sides))})})}
        for (at, side), part in parts.items():
            if at != pos:
                continue
            name, more = part if isinstance(part, tuple) else (part, {})
            nbt[side] = ('compound', {'id': ('string', f'ae2:{name}'),
                                      'visual': ('compound', {'powered': lit, 'missingChannel': NO, **more})})
        b[pos] = ('ae2:cable_bus', {'light_level': 0, 'waterlogged': 'false'}, nbt)


def row(kind, *ends):
    """Cables of one kind in straight runs from corner to corner of {@code ends}."""
    out = {}
    for a, z in zip(ends, ends[1:]):
        step = tuple((q > p) - (q < p) for p, q in zip(a, z))
        at = a
        while True:
            out[at] = kind
            if at == z:
                break
            at = tuple(p + s for p, s in zip(at, step))
    return out


def acceptor(facing='north'):
    """This mod's Energy Acceptor, dark until its scene wires it up."""
    return ('esoterra_core:energy_acceptor', {'facing': facing, 'lit': 'false'})


def storage(side, *cells, on=True):
    """An ME Chest with a cell in it, or none, its screen the colour of plain cable."""
    look = {'powered': YES if on else NO, 'color': ('string', 'TRANSPARENT'),
            'cellStatus': ('string', 'NOT_EMPTY' if cells else 'ABSENT'),
            'cellId': ('string', f'ae2:{cells[0]}' if cells else 'minecraft:air')}
    return turned('chest', side, lights_on='true' if on else 'false',
                  nbt={'id': ('string', 'ae2:chest'), 'visual': ('compound', look)})


def stand(*at):
    """What holds a block up: plate steel."""
    return {pos: ('create:industrial_iron_block', {}) for pos in at}


def battery():
    return ('powergrid:battery', {})


# ------------------------------------------------------------------------------------------------ the scenes' builds

def meteorite():
    """
    energistics/meteorite (EnergisticsScenes.meteorite): a sky stone meteorite as the moon's craters hold them, on moon
    dust seven across. Its split runs along x: the far half, z 5 and 6, and the near one, z 0 and 1, which the scene lifts
    off, with the crystals on it at z 2. Between them the hollow, its floor and the far half's face certus quartz, budding
    in places, crystals on it at z 4, and the Mysterious Cube at (3,1,3). The rock is tallest right of the middle, to keep
    off the title.
    """
    b = {}
    G.plate(b, 7, 'moon')
    rock = ('ae2:sky_stone_block', {})

    def stairs(facing):
        return ('ae2:sky_stone_stairs', {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'})
    slab = ('ae2:sky_stone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    # how high each column of the rock stands, along x from 1, and what tops it
    for z, heights, tops in ((5, (2, 4, 3, 3, 1), (stairs('east'), None, stairs('west'), slab, stairs('west'))),
                             (6, (1, 3, 2, 2, 0), (slab, None, stairs('west'), stairs('north'), stairs('north'))),
                             (1, (1, 3, 3, 2, 1), (stairs('east'), None, slab, stairs('west'), slab)),
                             (0, (0, 2, 2, 1, 0), (stairs('south'), stairs('south'), stairs('south'), stairs('south'), None))):
        for x, (high, top) in enumerate(zip(heights, tops), 1):
            for y in range(1, high + 1):
                b[(x, y, z)] = rock
            if top:
                b[(x, high + 1, z)] = top
    quartz = lambda name: (f'ae2:{name}', {})
    for (x, y), name in {(2, 1): 'quartz_block', (3, 1): 'chipped_budding_quartz', (4, 1): 'quartz_block',
                         (2, 2): 'damaged_budding_quartz', (3, 2): 'flawless_budding_quartz', (4, 2): 'flawed_budding_quartz',
                         (2, 3): 'quartz_block', (3, 3): 'damaged_budding_quartz'}.items():
        b[(x, y, 5)] = quartz(name)
    # the hollow goes in: the rock comes round its left side, and over it
    b[(5, 1, 4)] = rock
    b[(5, 2, 4)] = rock
    b[(5, 3, 4)] = slab
    b[(4, 3, 4)] = ('ae2:sky_stone_stairs', {'facing': 'south', 'half': 'top', 'shape': 'straight', 'waterlogged': 'false'})
    b[(5, 1, 3)] = stairs('south')
    for (x, z), name in {(2, 3): 'quartz_block', (2, 4): 'damaged_budding_quartz', (3, 2): 'quartz_block',
                         (3, 3): 'quartz_block', (3, 4): 'quartz_block', (4, 3): 'chipped_budding_quartz',
                         (4, 4): 'quartz_block', (4, 2): 'quartz_block'}.items():
        b[(x, 0, z)] = quartz(name)
    grown = lambda name, facing: (f'ae2:{name}', {'facing': facing, 'waterlogged': 'false'})
    b[(3, 2, 4)] = grown('quartz_cluster', 'north')
    b[(4, 2, 4)] = grown('large_quartz_bud', 'north')
    b[(2, 2, 4)] = grown('small_quartz_bud', 'north')
    b[(3, 3, 4)] = grown('medium_quartz_bud', 'north')
    b[(2, 3, 4)] = grown('quartz_cluster', 'north')
    b[(3, 1, 4)] = grown('medium_quartz_bud', 'north')
    b[(2, 1, 4)] = grown('large_quartz_bud', 'up')
    b[(4, 1, 3)] = grown('quartz_cluster', 'up')
    b[(3, 1, 2)] = grown('small_quartz_bud', 'south')
    b[(3, 1, 3)] = quartz('mysterious_cube')
    # dust the blow melted, and a piece of the rock thrown clear
    for x, z in ((0, 2), (0, 3), (6, 4), (6, 3), (6, 2), (0, 6), (6, 6), (6, 1)):
        b[(x, 0, z)] = ('esoterra_core:impact_glass', {})
    G.prop(b, (6, 1, 1), slab)
    G.save_structure('energistics/meteorite', (7, 6, 7), b)


def growing():
    """
    energistics/growing (EnergisticsScenes.growing): a Steel Furnace at (2,2,2), its front to the west, on the elbow its
    fuel gas comes up through from a pump and a tank behind it (x 3 and 4), as in the furnace's own scene; and north of it
    a tank of water glass two high, x 2 z 0, whose pump (2,2,1) sends it in, turned by a cogwheel on a motor beside it.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'up', 'east')
    b[(2, 2, 2)] = ('esoterra_core:steel_furnace', {'facing': 'west', 'heat': 0, 'lit': 'false'})
    pump = 'esoterra_core:steel_mechanical_pump'
    b[(3, 1, 2)] = (pump, {'facing': 'west', 'waterlogged': 'false', 'patina': 'none'})
    b[(3, 1, 3)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='x')
    b[(4, 1, 3)] = ('create:creative_motor', {'facing': 'west'})
    b[(4, 1, 2)] = G.steel_tank((4, 1, 2), 'esoterra_core:fuel_gas', 6000)
    b.update(stand((2, 1, 0), (1, 1, 0), (1, 1, 1)))
    b[(2, 2, 0)] = G.steel_tank((2, 2, 0), 'esoterra_core:water_glass', 8000)
    b[(2, 2, 1)] = (pump, {'facing': 'south', 'waterlogged': 'false', 'patina': 'none'})
    b[(1, 2, 1)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='z')
    b[(1, 2, 0)] = ('create:creative_motor', {'facing': 'south'})
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/growing', (5, 4, 5), b)


def budding():
    """
    energistics/budding (EnergisticsScenes.budding): a block of Flawed Budding Quartz at (2,1,2) with buds on the three sides
    that show; on the other two a Growth Accelerator each, lying so that one end of each is against the Energy Acceptor in
    the corner between them, (3,1,3); and its battery behind.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('ae2:flawed_budding_quartz', {})
    for pos, facing in (((2, 2, 2), 'up'), ((2, 1, 1), 'north'), ((1, 1, 2), 'west')):
        b[pos] = ('ae2:small_quartz_bud', {'facing': facing, 'waterlogged': 'false'})
    b[(3, 1, 2)] = ('ae2:growth_accelerator', {'facing': 'south', 'powered': 'false'})
    b[(2, 1, 3)] = ('ae2:growth_accelerator', {'facing': 'east', 'powered': 'false'})
    b[(3, 1, 3)] = acceptor('south')
    b[(4, 1, 4)] = battery()
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/budding', (5, 4, 5), b)


def charger():
    """
    energistics/charger (EnergisticsScenes.charger): a Charger at (3,1,1), its front to the west and a crank on top; and
    behind it, for fluix, a basin at (1,1,3) under a Mechanical Mixer, turned by a cogwheel behind on a shaft up from a
    motor.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(3, 1, 1)] = turned('charger', 'west')
    b[(3, 2, 1)] = ('ae2:crank', {'facing': 'up'})
    b[(1, 1, 3)] = ('create:basin', {'facing': 'down'})
    b[(1, 3, 3)] = ('create:mechanical_mixer', {})
    b[(1, 1, 4)] = ('create:creative_motor', {'facing': 'up'})
    b[(1, 2, 4)] = ('create:shaft', {'axis': 'y', 'waterlogged': 'false'})
    b[(1, 3, 4)] = ('create:cogwheel', {'axis': 'y', 'waterlogged': 'false'})
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/charger', (5, 5, 5), b)


def crystals():
    """
    energistics/crystals (EnergisticsScenes.crystals): two Crystal Pullers side by side, at x 4 for gallium arsenide over a
    Blaze Burner, and at x 1 for silicon carbide over another the scene feeds a Blaze Cake; between them a tank of argon,
    piped up and into both; and a motor on each one's head.
    """
    b = {}
    G.plate(b, 6, 'plant')
    for x in (4, 1):
        b[(x, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
        b[(x, 2, 2)] = ('esoterra_core:crystal_puller', {'facing': 'north', 'lit': 'false'})
        b[(x, 3, 2)] = ('esoterra_core:crystal_puller_head', {'facing': 'north'})
        b[(x, 4, 2)] = ('create:creative_motor', {'facing': 'down'})
    b[(3, 1, 2)] = G.steel_tank((3, 1, 2), 'esoterra_core:argon', 6000)
    b[(3, 2, 2)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'down', 'east', 'west')
    b[(2, 2, 2)] = G.axis_pipe('esoterra_core:steel_fluid_pipe', 'east', 'west')
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/crystals', (6, 5, 6), b)


def processors():
    """
    energistics/processors (EnergisticsScenes.processors): a Deployer over a Depot at (3,1,2) and a Mechanical Press over
    another at (1,1,2), both turned by one shaft along x at y 3 from a motor on a stand at x 4.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b.update(stand((4, 1, 2), (4, 2, 2)))
    b[(4, 3, 2)] = ('create:creative_motor', {'facing': 'west'})
    b[(3, 3, 2)] = ('create:deployer', {'facing': 'down', 'axis_along_first': 'true'})
    b[(2, 3, 2)] = ('create:shaft', {'axis': 'x', 'waterlogged': 'false'})
    b[(1, 3, 2)] = ('create:mechanical_press', {'facing': 'east'})
    for x in (3, 1):
        b[(x, 1, 2)] = ('create:depot', {'waterlogged': 'false'})
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/processors', (5, 5, 5), b)


def network():
    """
    energistics/network (NetworkScenes.first): a first network in a row along z 3, its fronts to the north. From the left an
    Energy Acceptor (4,1,3) with a battery before it, a cable, and an ME Drive; and from the cable another up and along over
    the drive, x 3 to 1 at y 2, with a Storage Monitor and a Crafting Terminal on its last two. Plate steel holds up the
    terminal.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = acceptor()
    b[(4, 1, 0)] = battery()
    b[(2, 1, 3)] = drive('north', ['item_storage_cell_1k'] * 4 + ['item_storage_cell_4k'] * 3)
    b.update(stand((1, 1, 3)))
    laid(b, {(3, 1, 3): 'fluix_glass_cable', **row('fluix_glass_cable', (3, 2, 3), (1, 2, 3))},
         {((1, 2, 3), 'north'): 'crafting_terminal', ((2, 2, 3), 'north'): monitor('iron_ingot', 23040)},
         [(4, 1, 3), (2, 1, 3)])
    counts(b, (2, 2, 3), 'north', 'iron_ingot')
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/network', (5, 4, 5), b)


def monitor(item, amount, kind='storage_monitor'):
    """A Storage Monitor's look, counting this many of a thing of the game's own; counts() says which."""
    return (kind, {'amount': ('long', amount), 'canCraft': NO})


def counts(b, pos, side, item):
    """What the monitor on that side of a cable is set to."""
    b[pos][2][side][1]['configuredItem'] = ('compound', {'#c': ('string', 'ae2:i'), 'id': ('string', f'minecraft:{item}')})


def power():
    """
    energistics/power (NetworkScenes.power): along z 3 from the left an Energy Acceptor with its battery before it, a cable, an
    ME Controller and a Vibration Chamber; and over the cable a redstone lamp, on an Energy Level Emitter.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = acceptor()
    b[(4, 1, 0)] = battery()
    b[(2, 1, 3)] = ('ae2:controller', {'state': 'offline', 'type': 'block'})
    b[(1, 1, 3)] = turned('vibration_chamber', active='false')
    b[(3, 2, 3)] = ('minecraft:redstone_lamp', {'lit': 'false'})
    laid(b, {(3, 1, 3): 'fluix_covered_cable'}, {((3, 1, 3), 'up'): ('energy_level_emitter', {'on': NO})},
         [(4, 1, 3), (2, 1, 3)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/power', (5, 4, 5), b)


def channels():
    """
    energistics/channels (NetworkScenes.channels): along z 4 a wall of nine terminals, x 1 to 3 and three high, each on a
    cable of its own row, the rows joined by a column of cable at x 4 that the scene changes for a controller. For once the
    wall is gone: a dense smart cable out of the controller's left side and along x 5, and off it, side by side and dyed
    apart, a yellow one at z 2 with eight drives behind it, two high, and a light blue one at z 1 with two terminals on it.
    """
    b = {}
    G.plate(b, 6, 'plant')
    wall = {}
    for y in (1, 2, 3):
        wall.update(row('fluix_glass_cable', (4, y, 4), (1, y, 4)))
    laid(b, wall, {((x, y, 4), 'north'): 'terminal' for x in (1, 2, 3) for y in (1, 2, 3)})
    tree = row('fluix_smart_dense_cable', (5, 1, 4), (5, 1, 1))
    tree.update(row('yellow_smart_cable', (4, 1, 2), (0, 1, 2)))
    tree.update(row('light_blue_smart_cable', (4, 1, 1), (1, 1, 1)))
    drives = [(x, y, 3) for x in (0, 1, 2, 3) for y in (1, 2)]
    # each drive on the floor takes a channel off the cable for itself and one for the drive on it
    flow = {(5, 1, 4): {'west': 10, 'north': 10}, (5, 1, 3): {'south': 10, 'north': 10},
            (5, 1, 2): {'south': 10, 'west': 8, 'north': 2}, (5, 1, 1): {'south': 2, 'west': 2},
            (4, 1, 2): {'east': 8, 'west': 8}, (3, 1, 2): {'east': 8, 'south': 2, 'west': 6},
            (2, 1, 2): {'east': 6, 'south': 2, 'west': 4}, (1, 1, 2): {'east': 4, 'south': 2, 'west': 2},
            (0, 1, 2): {'east': 2, 'south': 2}, (4, 1, 1): {'east': 2, 'west': 2}, (3, 1, 1): {'east': 2, 'west': 1},
            (2, 1, 1): {'east': 1, 'west': 1}, (1, 1, 1): {'east': 1}}
    laid(b, tree, {((3, 1, 1), 'north'): 'crafting_terminal', ((1, 1, 1), 'north'): 'terminal'},
         [pos for pos in drives if pos[1] == 1] + [(4, 1, 4)], channels=flow)
    for i, pos in enumerate(drives):
        b[pos] = drive('north', [('item_storage_cell_16k', 'item_storage_cell_4k')[(i + k) % 5 == 0] for k in range(10)])
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/channels', (6, 5, 6), b)


def cables():
    """
    energistics/cables (NetworkPartScenes.cables): cables lying side by side along x 5 to 2, which don't join: at z 4 and 3
    two of one colour with anchors between them, at z 2 another, and at z 1 one with a Toggle Bus in it at x 3, its lever
    in front; a Quartz Fiber between the last two; and across all their ends, at x 1, plain cable, which joins them all.
    """
    b = {}
    G.plate(b, 6, 'plant')
    lines = {4: 'plum_covered_cable', 3: 'plum_covered_cable', 2: 'aqua_smart_cable', 1: 'coral_glass_cable'}
    cable = {(x, 1, z): kind for z, kind in lines.items() for x in (5, 4, 3, 2)}
    cable.update(row('fluix_covered_cable', (1, 1, 4), (1, 1, 1)))
    parts = {((x, 1, 3), 'south'): 'cable_anchor' for x in (5, 4, 3, 2)}
    parts[((3, 1, 1), 'west')] = ('toggle_bus', {'on': YES})
    parts[((4, 1, 2), 'north')] = 'quartz_fiber'
    parts[((5, 1, 1), 'north')] = 'terminal'
    laid(b, cable, parts, channels={(x, 1, 2): {'east': 3, 'west': 3} for x in (5, 4, 3, 2)})
    b[(3, 1, 0)] = ('minecraft:lever', {'face': 'floor', 'facing': 'west', 'powered': 'true'})
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/cables', (6, 4, 6), b)


def buses():
    """
    energistics/buses (NetworkScenes.buses): a row along z 3 with a cable over it at y 2, x 4 to 0. From the left an ME Drive;
    a Millstone at (3,1,3), an Export Bus over it and an Import Bus on its right, on the cable that comes down at (2,1,3);
    an Item Vault with a Storage Bus on it; and a steel tank of molten copper with an Import Bus on it. A cogwheel behind
    the Millstone turns it.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = drive('north', ['item_storage_cell_4k'] * 8)
    b[(3, 1, 3)] = ('create:millstone', {})
    b[(3, 1, 4)] = ('create:cogwheel', {'axis': 'y', 'waterlogged': 'false'})
    b[(3, 2, 4)] = ('create:creative_motor', {'facing': 'down'})
    b[(1, 1, 3)] = ('create:item_vault', {'axis': 'z', 'large': 'false'})
    b[(0, 1, 3)] = G.steel_tank((0, 1, 3), 'esoterra_core:molten_copper', 6000)
    cable = row('fluix_glass_cable', (4, 2, 3), (0, 2, 3))
    cable[(2, 1, 3)] = 'fluix_glass_cable'
    laid(b, cable, {((3, 2, 3), 'down'): 'export_bus', ((2, 1, 3), 'east'): 'import_bus',
                    ((1, 2, 3), 'down'): 'storage_bus', ((0, 2, 3), 'down'): 'import_bus'}, [(4, 1, 3)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/buses', (5, 4, 5), b)


def autocrafting():
    """
    energistics/autocrafting (NetworkScenes.autocrafting): along z 3 from the left a crafting CPU two blocks each way (x 4 and
    5, z 3 and 4), its monitor to the front; a cable with a Pattern Encoding Terminal over it; a Pattern Provider at (2,1,3)
    with Molecular Assemblers over it and on its right. For the second half, in front along z 1, another cable off the
    first to a provider at (2,1,1) and a Millstone at (1,1,1), its Import Bus on a cable over them.
    """
    b = {}
    G.plate(b, 6, 'plant')
    formed = {'formed': 'true', 'powered': 'true'}
    for pos, name in {(4, 1, 3): 'crafting_accelerator', (5, 1, 3): '4k_crafting_storage', (5, 2, 3): '4k_crafting_storage',
                      (4, 1, 4): 'crafting_unit', (5, 1, 4): 'crafting_unit', (4, 2, 4): 'crafting_unit',
                      (5, 2, 4): 'crafting_unit'}.items():
        b[pos] = (f'ae2:{name}', formed)
    b[(4, 2, 3)] = ('ae2:crafting_monitor', {'facing': 'north', 'spin': 0, **formed})
    b[(2, 1, 3)] = ('ae2:pattern_provider', {'push_direction': 'all'})
    for pos in ((2, 2, 3), (1, 1, 3)):
        b[pos] = ('ae2:molecular_assembler', {'powered': 'true'})
    cable = 'fluix_glass_cable'
    laid(b, {**row(cable, (3, 1, 3), (3, 1, 1)), **row(cable, (3, 2, 1), (1, 2, 1)), (3, 2, 3): cable},
         {((3, 2, 3), 'north'): 'pattern_encoding_terminal', ((1, 2, 1), 'down'): 'import_bus'},
         [(4, 1, 3), (4, 2, 3), (2, 1, 3), (2, 1, 1), (2, 2, 3)])
    b[(2, 1, 1)] = ('ae2:pattern_provider', {'push_direction': 'all'})
    b[(1, 1, 1)] = ('create:millstone', {})
    b[(0, 1, 1)] = ('create:cogwheel', {'axis': 'y', 'waterlogged': 'false'})
    b[(0, 2, 1)] = ('create:creative_motor', {'facing': 'down'})
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/autocrafting', (6, 4, 6), b)


def bridge():
    """
    energistics/bridge (NetworkScenes.bridge): two pieces of ground with nothing between them, a strip of Earth on the left
    (x 4 to 6) and one of the moon on the right (x 0 to 2). On each stands a Quantum Bridge, eight rings round a Link
    Chamber in the plane z 4, joined to a dense cable before it: on Earth to a drive, on the moon to a terminal.
    """
    b = {}
    for style, xs in (('field', (4, 5, 6)), ('moon', (0, 1, 2))):
        ground = {}
        G.plate(ground, 7, style)
        b.update({pos: state for pos, state in ground.items() if pos[0] in xs})
    formed = {'formed': 'true', 'waterlogged': 'false'}
    for middle in (5, 1):
        for x in (middle - 1, middle, middle + 1):
            for y in (1, 2, 3):
                b[(x, y, 4)] = ('ae2:quantum_link' if (x, y) == (middle, 2) else 'ae2:quantum_ring', formed)
    dense = 'fluix_covered_dense_cable'
    laid(b, {**row(dense, (5, 1, 3), (5, 1, 2)), (1, 1, 3): dense, (1, 1, 2): 'fluix_glass_cable'},
         {((1, 1, 2), 'north'): 'crafting_terminal'}, [(5, 1, 4), (1, 1, 4), (5, 1, 1)])
    b[(5, 1, 1)] = drive('north', ['item_storage_cell_16k'] * 9)
    G.plant(b, (4, 1, 6), 'minecraft:grass')
    G.plant(b, (6, 1, 2), 'minecraft:dandelion')
    G.plant(b, (4, 1, 1), 'minecraft:grass')
    G.save_structure('energistics/bridge', (7, 5, 7), b)


def tunnel():
    """
    energistics/tunnel (NetworkScenes.tunnel): a pipe through a cable. Along z 3 from the left a steel tank of molten copper, a
    pump out of it, and the first P2P Tunnel, on a cable joined through an Energy Acceptor to another with the second,
    against another tank.
    """
    b = {}
    G.plate(b, 6, 'plant')
    b[(5, 1, 3)] = G.steel_tank((5, 1, 3), 'esoterra_core:molten_copper', 8000)
    b[(4, 1, 3)] = ('esoterra_core:steel_mechanical_pump', {'facing': 'west', 'waterlogged': 'false', 'patina': 'none'})
    b[(4, 1, 4)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='x')
    b[(5, 1, 4)] = ('create:creative_motor', {'facing': 'west'})
    b[(0, 1, 3)] = G.steel_tank((0, 1, 3))
    b[(2, 1, 3)] = acceptor()
    b[(2, 1, 0)] = battery()
    cable = 'fluix_glass_cable'
    laid(b, {(3, 1, 3): cable, (1, 1, 3): cable},
         {((3, 1, 3), 'east'): 'fluid_p2p_tunnel', ((1, 1, 3), 'west'): 'fluid_p2p_tunnel'}, [(2, 1, 3)])
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/tunnel', (6, 4, 6), b)


# ---- what a network keeps, and what shows it

def cells():
    """
    energistics/cells (NetworkStorageScenes.cells): along z 3 an ME Drive at (4,1,3) with a cell in each state its lights have,
    a cable, and an ME Chest at (2,1,3), empty until the scene fills it; and in front a Cell Workbench at (2,1,1).
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = drive('north', [('item_storage_cell_4k', state) for state in ('empty', 'not_empty', 'types_full', 'full')])
    b[(2, 1, 3)] = storage('north')
    b[(2, 1, 1)] = ('ae2:cell_workbench', {})
    laid(b, {(3, 1, 3): 'fluix_glass_cable'}, joins=[(4, 1, 3), (2, 1, 3)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/cells', (5, 4, 5), b)


def sorting():
    """
    energistics/sorting (NetworkStorageScenes.sorting): under a cable along x 4 to 1 at y 2, z 2, an ME Drive, an ME IO Port at
    (3,1,2) and an Item Vault with a Storage Bus on it, (1,1,2).
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 2)] = drive('north', ['item_storage_cell_4k'] * 5)
    b[(3, 1, 2)] = turned('io_port', powered='true')
    b[(1, 1, 2)] = ('create:item_vault', {'axis': 'z', 'large': 'false'})
    laid(b, row('fluix_glass_cable', (4, 2, 2), (1, 2, 2)), {((1, 2, 2), 'down'): 'storage_bus'}, [(4, 1, 2), (3, 1, 2)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/sorting', (5, 4, 5), b)


def terminals():
    """
    energistics/terminals (NetworkStorageScenes.terminals): a wall of screens at z 4, x 4 to 1, each column on cable of its own
    colour, joined up by plain cable behind. At the top a Terminal, a Crafting Terminal, a Pattern Access Terminal and a
    Conversion Monitor; under them Storage Monitors; and at the foot bare panels, bright, half lit and dark.
    """
    b = {}
    G.plate(b, 6, 'plant')
    colours = {4: 'fluix', 3: 'malachite_green', 2: 'coral', 1: 'aqua'}
    cable = {(x, y, 4): f'{colour}_glass_cable' for x, colour in colours.items() for y in (1, 2, 3)}
    cable.update({(x, 2, 5): 'fluix_glass_cable' for x in colours})
    top = {4: 'terminal', 3: 'crafting_terminal', 2: 'pattern_access_terminal',
           1: monitor('certus_quartz_crystal', 512, 'conversion_monitor')}
    shown = {4: ('iron_ingot', 23040), 3: ('copper_ingot', 8192), 2: ('redstone', 1337), 1: ('gold_ingot', 960)}
    parts = {((x, 3, 4), 'north'): screen for x, screen in top.items()}
    parts.update({((x, 2, 4), 'north'): monitor(*shown[x]) for x in colours})
    parts.update({((x, 1, 4), 'north'): panel
                  for x, panel in zip((4, 3, 2, 1), ('monitor', 'semi_dark_monitor', 'monitor', 'dark_monitor'))})
    laid(b, cable, parts)
    for x, (item, _) in shown.items():
        counts(b, (x, 2, 4), 'north', item)
    counts(b, (1, 3, 4), 'north', 'diamond')
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/terminals', (6, 5, 6), b)


def wireless():
    """
    energistics/wireless (NetworkStorageScenes.wireless): an ME Drive at (3,1,3), a cable at (2,1,3) and on it a Wireless Access
    Point looking up; and in front a Charger at (1,1,1), its front to the west.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(3, 1, 3)] = drive('north', ['item_storage_cell_4k'] * 6)
    b[(2, 2, 3)] = ('ae2:wireless_access_point', {'facing': 'up', 'state': 'off', 'waterlogged': 'false'})
    b[(1, 1, 1)] = turned('charger', 'west')
    laid(b, {(2, 1, 3): 'fluix_glass_cable'}, joins=[(3, 1, 3), (2, 2, 3)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/wireless', (5, 4, 5), b)


# ---- what works for a network

def emitter():
    """
    energistics/emitter (NetworkPartScenes.emitter): an ME Drive at (3,1,2) with a cable up behind it, and on that a Level
    Emitter at (3,2,3) against a clutch, (2,2,3), between a motor over it and the cogwheel that turns the Millstone at
    (2,1,2).
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(3, 1, 2)] = drive('north', ['item_storage_cell_4k'] * 6)
    b[(2, 1, 2)] = ('create:millstone', {})
    b[(2, 1, 3)] = ('create:cogwheel', {'axis': 'y', 'waterlogged': 'false'})
    b[(2, 2, 3)] = ('create:clutch', {'axis': 'y', 'powered': 'false'})
    b[(2, 3, 3)] = ('create:creative_motor', {'facing': 'down'})
    laid(b, row('fluix_glass_cable', (3, 1, 3), (3, 2, 3)), {((3, 2, 3), 'west'): ('level_emitter', {'on': NO})},
         [(3, 1, 2)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/emitter', (5, 5, 5), b)


def planes():
    """
    energistics/planes (NetworkPartScenes.planes): at the back an ME Drive at (4,1,3) and a cable with an Annihilation Plane on
    its right, against the cluster at (2,1,3) that grows from the budding quartz behind it. In front a Formation Plane
    on a cable of its own, (3,1,1), with an Import Bus out of an Item Vault, and bricks where it sets them down; and
    between the two networks a Quartz Fiber, which powers the second.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = drive('north', ['item_storage_cell_4k'] * 4)
    b[(2, 1, 4)] = ('ae2:flawless_budding_quartz', {})
    b[(2, 1, 3)] = ('ae2:quartz_cluster', {'facing': 'north', 'waterlogged': 'false'})
    b[(4, 1, 1)] = ('create:item_vault', {'axis': 'x', 'large': 'false'})
    b[(2, 1, 1)] = ('minecraft:bricks', {})
    laid(b, {(3, 1, 3): 'fluix_glass_cable', **row('ochre_glass_cable', (3, 1, 2), (3, 1, 1))},
         {((3, 1, 3), 'west'): 'annihilation_plane', ((3, 1, 1), 'west'): 'formation_plane',
          ((3, 1, 1), 'east'): 'import_bus', ((3, 1, 2), 'south'): 'quartz_fiber'}, [(4, 1, 3)])
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/planes', (5, 4, 5), b)


def interfaces():
    """
    energistics/interfaces (NetworkPartScenes.interfaces): along z 4 an ME Drive, a cable and an ME Interface at (3,1,4), a
    funnel on its front; to its right another network's cable, off to the edge, with a Storage Bus on the interface and a
    terminal. In front along z 1 a network that is only a pipe: an Import Bus out of one Item Vault and a Storage Bus on
    another, with cable between, and power off a cable of the first through a Quartz Fiber.
    """
    b = {}
    G.plate(b, 6, 'plant')
    b[(5, 1, 4)] = drive('north', ['item_storage_cell_4k'] * 7)
    b[(3, 1, 4)] = ('ae2:interface', {})
    b[(3, 1, 3)] = ('create:andesite_funnel', {'facing': 'north', 'extracting': 'true', 'powered': 'false',
                                               'waterlogged': 'false'})
    for x in (5, 2):
        b[(x, 1, 1)] = ('create:item_vault', {'axis': 'x', 'large': 'false'})
    laid(b, {**row('fluix_glass_cable', (4, 1, 4), (4, 1, 2)), **row('malachite_green_glass_cable', (2, 1, 4), (0, 1, 4)),
             **row('ochre_glass_cable', (4, 1, 1), (3, 1, 1))},
         {((2, 1, 4), 'east'): 'storage_bus', ((1, 1, 4), 'north'): 'terminal', ((4, 1, 1), 'east'): 'import_bus',
          ((3, 1, 1), 'west'): 'storage_bus', ((4, 1, 1), 'south'): 'quartz_fiber'}, [(5, 1, 4), (3, 1, 4)])
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/interfaces', (6, 4, 6), b)


def patterns():
    """
    energistics/patterns (NetworkPartScenes.patterns): a Furnace fed through one Pattern Provider. Along z 3 an ME Drive, a cable
    with a Pattern Encoding Terminal, and the provider at (3,1,3), which the scene turns to push up into the interface on
    it. From that another network's cable goes over the Furnace, (2,2,3), and down its far side, with a Storage Bus on its
    top and one on its side; and a hopper under it leads back into the provider. A Quartz Fiber powers the second network,
    off a cable over the first's.
    """
    b = {}
    G.plate(b, 6, 'plant')
    b[(5, 1, 3)] = drive('north', ['item_storage_cell_4k'] * 5)
    b[(3, 1, 3)] = ('ae2:pattern_provider', {'push_direction': 'all'})
    b[(3, 2, 3)] = ('ae2:interface', {})
    b[(2, 2, 3)] = G.kiln_state('north', chimney=False)
    b[(2, 1, 3)] = ('minecraft:hopper', {'enabled': 'true', 'facing': 'east'})
    b.update(stand((1, 1, 3)))
    laid(b, {**row('fluix_glass_cable', (4, 1, 3), (4, 2, 3)), **row('ochre_glass_cable', (3, 3, 3), (1, 3, 3), (1, 2, 3))},
         {((4, 1, 3), 'north'): 'pattern_encoding_terminal', ((4, 2, 3), 'west'): 'quartz_fiber',
          ((2, 3, 3), 'down'): 'storage_bus', ((1, 2, 3), 'east'): 'storage_bus'}, [(5, 1, 3), (3, 1, 3), (3, 2, 3)])
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/patterns', (6, 5, 6), b)


# ---- what reaches further

def condenser():
    """
    energistics/condenser (NetworkFarScenes.condenser): a Matter Condenser at (2,1,2) under a chute, with a funnel out of its
    right side.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('ae2:condenser', {})
    b[(2, 2, 2)] = ('create:chute', {'facing': 'down', 'shape': 'normal', 'waterlogged': 'false'})
    b[(1, 1, 2)] = ('create:andesite_funnel', {'facing': 'west', 'extracting': 'true', 'powered': 'false',
                                               'waterlogged': 'false'})
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/condenser', (5, 4, 5), b)


def anchor():
    """
    energistics/anchor (NetworkFarScenes.anchor): out on the grass a long cable along z 3 from the Spatial Anchor and an ME
    Drive at its left end, x 6 and 5, over a chunk's edge between x 4 and 3, to an Import Bus on an Item Vault at the other.
    """
    b = {}
    G.plate(b, 7, 'field')
    b[(6, 1, 3)] = ('ae2:spatial_anchor', {'facing': 'up', 'powered': 'true'})
    b[(5, 1, 3)] = drive('north', ['item_storage_cell_16k'] * 4)
    b[(0, 1, 3)] = ('create:item_vault', {'axis': 'x', 'large': 'false'})
    laid(b, row('fluix_covered_cable', (4, 1, 3), (1, 1, 3)), {((1, 1, 3), 'west'): 'import_bus'}, [(5, 1, 3)])
    G.plant(b, (2, 1, 5), 'minecraft:grass')
    G.plant(b, (5, 1, 5), 'minecraft:dandelion')
    G.plant(b, (1, 1, 1), 'minecraft:grass')
    G.save_structure('energistics/anchor', (7, 4, 7), b)


def spatial():
    """
    energistics/spatial (NetworkFarScenes.spatial): three lines of Spatial Pylons meeting at a corner, a cable in it to join
    them: let into the floor, x 1 to 4 at z 5 and z 1 to 4 at x 5, and up from it, y 1 to 4. That marks out x and z 2 to 4 and
    y 1 to 3, where a Flawless Budding Quartz block stands with its cluster on a patch of sky stone. In front at the left
    the Spatial IO Port, on a cable in the floor to the end of a line, and a lever.
    """
    b = {}
    G.plate(b, 7, 'plant')
    corner, way = (5, 0, 5), (5, 0, 0)
    lines = {'x': [(x, 0, 5) for x in (1, 2, 3, 4)], 'z': [(5, 0, z) for z in (1, 2, 3, 4)],
             'y': [(5, y, 5) for y in (1, 2, 3, 4)]}
    for axis, line in lines.items():
        for i, pos in enumerate(line):
            place = 'START' if i == 0 else 'END' if i == len(line) - 1 else 'MIDDLE'
            b[pos] = ('ae2:spatial_pylon', {'powered_on': 'true'}, {'id': ('string', 'ae2:spatial_pylon'), 'visual': (
                'compound', {'powered': YES, 'online': YES, 'axisPosition': ('string', place),
                             'axis': ('string', axis.upper())})})
    for x in (2, 3, 4):
        for z in (2, 3, 4):
            if (x, z) != (3, 3):
                b[(x, 1, z)] = ('ae2:smooth_sky_stone_slab' if (x + z) % 2 else 'ae2:sky_stone_slab',
                                {'type': 'bottom', 'waterlogged': 'false'})
    b[(3, 1, 3)] = ('ae2:flawless_budding_quartz', {})
    b[(3, 2, 3)] = ('ae2:quartz_cluster', {'facing': 'up', 'waterlogged': 'false'})
    b[(5, 1, 0)] = turned('spatial_io_port', powered='true')
    b[(4, 1, 0)] = ('minecraft:lever', {'face': 'floor', 'facing': 'west', 'powered': 'false'})
    laid(b, {corner: 'fluix_covered_cable', way: 'fluix_covered_cable'},
         joins=[(4, 0, 5), (5, 0, 4), (5, 1, 5), (5, 1, 0), (5, 0, 1)])
    G.lamp_post(b, 0, 6)
    G.save_structure('energistics/spatial', (7, 6, 7), b)


# ---- what a player holds

def splats(*shots):
    """Paint on the wall to the south of a block: {@code shots} are (the colour's place in that mod's list, glowing, x and y
    on the wall from 0 to 15), as Splotch and SplotchMixin write them."""
    signed = lambda n: n - 256 if n > 127 else n
    south = 3
    dots = [len(shots)]
    for colour, glows, x, y in shots:
        dots += [signed(x | y << 4), signed(south | (colour & 15) << 3 | (128 if glows else 0)), colour]
    return ('ae2:paint', {'light_level': min(2, sum(1 for shot in shots if shot[1]))},
            {'id': ('string', 'ae2:paint'), 'dots': ('byte_array', dots)})


def painting():
    """
    energistics/painting (NetworkToolScenes.painting): a wall of white concrete at z 4, x 4 to 1 and three high, with paint on it
    at z 3 that the scene shows when it is thrown; and before it, along z 1, a cable for the Color Applicator.
    """
    b = {}
    G.plate(b, 6, 'plant')
    for x in (4, 3, 2, 1):
        for y in (1, 2, 3):
            b[(x, y, 4)] = ('minecraft:white_concrete', {})
    # that mod's list: the game's sixteen colours, plain Fluix, then this mod's from plum
    plum, malachite, orchid, ochre, sienna, teal = 17, 21, 24, 25, 27, 29
    b[(4, 2, 3)] = splats((sienna, False, 5, 9), (ochre, False, 12, 3))
    b[(3, 3, 3)] = splats((teal, False, 8, 6), (malachite, False, 2, 12))
    b[(3, 1, 3)] = splats((plum, False, 9, 10))
    b[(2, 2, 3)] = splats((orchid, True, 7, 8), (teal, False, 13, 13), (ochre, True, 3, 2))
    laid(b, row('fluix_covered_cable', (4, 1, 1), (1, 1, 1)))
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/painting', (6, 5, 6), b)


def tools():
    """
    energistics/tools (NetworkToolScenes.tools): along z 3 two Item Vaults with a cable over them, a Storage Bus on each and a
    terminal between; and in the floor in front water at (3,0,1) and cobblestone at (2,0,1).
    """
    b = {}
    G.plate(b, 5, 'plant')
    for x in (3, 1):
        b[(x, 1, 3)] = ('create:item_vault', {'axis': 'z', 'large': 'false'})
    laid(b, row('fluix_glass_cable', (3, 2, 3), (1, 2, 3)),
         {((3, 2, 3), 'down'): 'storage_bus', ((1, 2, 3), 'down'): 'storage_bus', ((2, 2, 3), 'north'): 'terminal'})
    b[(3, 0, 1)] = ('minecraft:water', {'level': 0})
    b[(2, 0, 1)] = ('minecraft:cobblestone', {})
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/tools', (5, 4, 5), b)
