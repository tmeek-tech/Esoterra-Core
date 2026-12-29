"""
The builds in Applied Energistics' Ponder scenes (0.165.0; ponder/EnergisticsScenes and ponder/NetworkScenes show them). Only a
game with that mod has the scenes; their schematics, energistics/*, name its blocks.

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


def run(gen):
    global G
    G = gen
    meteorite()
    growing()
    charger()
    inscriber()
    network()
    channels()
    buses()
    autocrafting()
    bridge()
    tunnel()


# ------------------------------------------------------------------------------------------------ blocks

def off(pos, side):
    return tuple(a + b for a, b in zip(pos, STEP[side]))


def turned(name, facing='north', spin=0, nbt=None, **props):
    """A block of the mod's that turns any way: which way its front looks."""
    state = {'facing': facing, 'spin': spin, **props}
    return (f'ae2:{name}', state, nbt) if nbt else (f'ae2:{name}', state)


def drive(facing, cells, online=True):
    """An ME Drive with these cells in it, from the top left, each lit as one with room to spare."""
    look = {'online': YES if online else NO}
    for i, cell in enumerate(cells):
        if cell:
            look[f'cell{i}'] = ('compound', {'id': ('string', f'ae2:{cell}'), 'state': ('string', 'not_empty')})
    return turned('drive', facing, nbt={'id': ('string', 'ae2:drive'), 'visual': ('compound', look)})


def laid(b, cables, parts=None, joins=(), on=True, channels=None):
    """
    Lays a network's cables: {pos: the cable's item}. Each joins the cables next to it, unless both are dyed and not alike,
    and the blocks at {@code joins}, but not through a part on that side of either. {@code parts}: {(pos, side): the part's
    item}, or (item, {more of its look}), facing that way. {@code channels}: {pos: {side: how many run through it there}},
    which a smart cable shows.
    """
    parts, channels = parts or {}, channels or {}
    dye = lambda kind: kind[:kind.index('_smart' if '_smart' in kind else '_covered' if '_covered' in kind else '_glass')]
    for pos, kind in cables.items():
        sides = []
        for side in STEP:
            there = off(pos, side)
            if (pos, side) in parts or (there, BACK[side]) in parts:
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


def connector(facing, rotation=1):
    """Power Grid's Device Connector, against the block on its {@code facing} side."""
    return ('powergrid:device_connector', {'facing': facing, 'rotation': rotation, 'polarized': 'false'})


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


def inscriber():
    """
    energistics/inscriber (EnergisticsScenes.inscriber): three Inscribers one on another at x 2 z 2, their fronts to the
    west; behind the lowest an Energy Acceptor at (3,1,2), a Device Connector on its north side and a battery for it.
    """
    b = {}
    G.plate(b, 5, 'plant')
    for y in (1, 2, 3):
        b[(2, y, 2)] = turned('inscriber', 'west', waterlogged='false')
    b[(3, 1, 2)] = ('ae2:energy_acceptor', {})
    b[(3, 1, 1)] = connector('south')
    b[(4, 1, 0)] = battery()
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/inscriber', (5, 5, 5), b)


def network():
    """
    energistics/network (NetworkScenes.first): a first network in a row along z 3, its fronts to the north. On the floor
    from the left an Energy Acceptor (4,1,3), with a Device Connector on its front and a battery before it; an Energy Cell;
    an ME Drive; and plate steel under the terminal. Over them the cable, x 4 to 1 at y 2, with a Storage Monitor and a
    Crafting Terminal on its last two.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = ('ae2:energy_acceptor', {})
    b[(4, 1, 2)] = connector('south')
    b[(4, 1, 0)] = battery()
    b[(3, 1, 3)] = ('ae2:energy_cell', {'fullness': 4})
    b[(2, 1, 3)] = drive('north', ['item_storage_cell_1k'] * 3 + ['item_storage_cell_4k'] * 2 + ['fluid_storage_cell_1k'] * 2)
    b.update(stand((1, 1, 3)))
    laid(b, row('fluix_glass_cable', (4, 2, 3), (1, 2, 3)),
         {((1, 2, 3), 'north'): 'crafting_terminal',
          ((2, 2, 3), 'north'): ('storage_monitor', {'amount': ('long', 23040), 'canCraft': NO})},
         [(4, 1, 3), (3, 1, 3), (2, 1, 3)])
    # what the monitor is set to
    b[(2, 2, 3)][2]['north'][1]['configuredItem'] = ('compound', {'#c': ('string', 'ae2:i'),
                                                                  'id': ('string', 'minecraft:iron_ingot')})
    G.lamp_post(b, 0, 4)
    G.save_structure('energistics/network', (5, 4, 5), b)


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
        b[pos] = drive('north', [('item_storage_cell_16k', 'fluid_storage_cell_4k')[(i + k) % 5 == 0] for k in range(10)])
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/channels', (6, 5, 6), b)


def buses():
    """
    energistics/buses (NetworkScenes.buses): a row along z 3 with a cable over it at y 2, x 4 to 0. From the left an ME Drive;
    a Millstone at (3,1,3), an Export Bus over it and an Import Bus on its right, on the cable that comes down at (2,1,3);
    an Item Vault with a Storage Bus on it; and a steel tank of molten copper with an Import Bus on it. A cogwheel behind
    the Millstone turns it.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(4, 1, 3)] = drive('north', ['item_storage_cell_4k'] * 6 + ['fluid_storage_cell_4k'] * 2)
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
    b[(5, 1, 1)] = drive('north', ['item_storage_cell_16k'] * 6 + ['fluid_storage_cell_16k'] * 3)
    G.plant(b, (4, 1, 6), 'minecraft:grass')
    G.plant(b, (6, 1, 2), 'minecraft:dandelion')
    G.plant(b, (4, 1, 1), 'minecraft:grass')
    G.save_structure('energistics/bridge', (7, 5, 7), b)


def tunnel():
    """
    energistics/tunnel (NetworkScenes.tunnel): a pipe through a cable. Along z 3 from the left a steel tank of molten copper, a
    pump out of it, and the first P2P Tunnel, on a cable that climbs over an Energy Acceptor and down again to the
    second, against another tank.
    """
    b = {}
    G.plate(b, 6, 'plant')
    b[(5, 1, 3)] = G.steel_tank((5, 1, 3), 'esoterra_core:molten_copper', 8000)
    b[(4, 1, 3)] = ('esoterra_core:steel_mechanical_pump', {'facing': 'west', 'waterlogged': 'false', 'patina': 'none'})
    b[(4, 1, 4)] = G.bracketed('create:cogwheel', 'create:metal_bracket', axis='x')
    b[(5, 1, 4)] = ('create:creative_motor', {'facing': 'west'})
    b[(0, 1, 3)] = G.steel_tank((0, 1, 3))
    b[(2, 1, 3)] = ('ae2:energy_acceptor', {})
    b[(2, 1, 2)] = connector('south')
    b[(3, 1, 0)] = battery()
    cable = 'fluix_glass_cable'
    laid(b, {(3, 1, 3): cable, **row(cable, (3, 2, 3), (1, 2, 3)), (1, 1, 3): cable},
         {((3, 1, 3), 'east'): 'fluid_p2p_tunnel', ((1, 1, 3), 'west'): 'fluid_p2p_tunnel'}, [(2, 1, 3)])
    G.lamp_post(b, 0, 5)
    G.save_structure('energistics/tunnel', (6, 4, 6), b)
