"""
The accelerator (0.134.0), the element goal's eleventh and last stage (design/periodic-table.md, "The accelerator"), on
the picks of cards 129 to 142 (project memory, element-goal-stage-11):

  the cyclotron   (cards 129, 132, 137, 138; CyclotronLayout, CyclotronBlockEntity) a magnet five blocks square and three
                  tall: two plates of Create's industrial iron on four corner pillars, a ring of copper or superconducting
                  coils on each round its pole, and between the poles the dee chamber, sealed under vacuum when made; the
                  RF resonator on its west side with the two terminals, the ion source behind, the target chamber in
                  front with the trap port, and a viewport east. Built of ordinary blocks, it forms when the last goes in
  its coils       (cards 130, 131) copper coils, wound from Power Grid's copper wire on iron, bend the light beams, helium
                  to oxygen, and draw 6 kW; superconducting coils, niobium-titanium wire sealed in a stainless cryostat,
                  bend the heavy ones too, calcium to zinc, drawing nothing while liquid helium keeps them cold
  liquid helium   squeezed and cooled as hydrogen is, but chilled by liquid hydrogen through the expansion valve, as Kamerlingh
                  Onnes chilled it at Leiden in 1908 (air/Liquefying)
  targets         (card 136) titanium wheels with an element deposited round their rims on a Deployer, nine kinds, worn
                  bare again in six hours of beam
  the trap        (cards 139, 140) a glass cell sealed under vacuum round two gold-plated ring electrodes between two
                  samarium-cobalt discs, on an etched die: an empty Atom Trap, which the cyclotron fills with an atom of
                  each of the twenty elements it makes, drawn with the atom moving inside (client/AtomGlow)

art_accelerator.py draws the pictures; this file writes the textures, models, blockstates, recipes, tags, loot,
radioactivity, Ponder structures and text. gen_assets.py calls run() after gen_pile_uses, passing itself.
"""
import math

import art_accelerator as A
import art_hard_metals as HM
import art_platinum as PT
import gen_arc_furnace as AF
import gen_decor as D
import gen_rocket_looks as R
import gen_uranium as U
import gen_vacuum as V
import hand_drawn as H

G = None  # gen_assets, set by run()

TEX = 'esoterra_core:block/cyclotron/'
TRAP = 'esoterra_core:block/atom_trap/'

# ---- the design's pairs (design/periodic-table.md, "The accelerator"): the element made, its beam, its target, minutes
# of beam an atom (card 133's pick: a minute to an hour, by the real odds, nihonium the slowest), whether its beam needs
# superconducting coils (card 130's pick: calcium and heavier), the isotope a pair makes and how long it lasts outside a
# trap, as the trap's tooltip says it
PAIRS = [
    ('astatine', 'helium', 'bismuth', 1, False, 211, '_7.2 hours_'),
    ('francium', 'oxygen', 'gold', 2, False, 210, '_3.2 minutes_'),
    ('mendelevium', 'helium', 'einsteinium', 4, False, 256, '_78 minutes_'),
    ('nobelium', 'carbon', 'curium', 5, False, 254, '_51 seconds_'),
    ('lawrencium', 'boron', 'californium', 6, False, 258, '_4 seconds_'),
    ('rutherfordium', 'carbon', 'californium', 8, False, 257, '_5 seconds_'),
    ('dubnium', 'nitrogen', 'californium', 10, False, 260, '_1.5 seconds_'),
    ('seaborgium', 'oxygen', 'californium', 14, False, 263, 'about _a second_'),
    ('bohrium', 'chromium', 'bismuth', 16, True, 262, '_84 thousandths_ of a second'),
    ('hassium', 'iron', 'lead', 18, True, 265, '_2 thousandths_ of a second'),
    ('meitnerium', 'iron', 'bismuth', 24, True, 266, '_a thousandth_ of a second'),
    ('darmstadtium', 'nickel', 'lead', 28, True, 269, '_a quarter_ of a thousandth of a second'),
    ('roentgenium', 'nickel', 'bismuth', 30, True, 272, '_2 thousandths_ of a second'),
    ('copernicium', 'zinc', 'lead', 40, True, 277, '_under a thousandth_ of a second'),
    ('nihonium', 'zinc', 'bismuth', 60, True, 278, '_1.4 thousandths_ of a second'),
    ('flerovium', 'calcium', 'plutonium', 24, True, 289, '_2 seconds_'),
    ('moscovium', 'calcium', 'americium', 22, True, 288, '_a sixth_ of a second'),
    ('livermorium', 'calcium', 'curium', 30, True, 293, '_57 thousandths_ of a second'),
    ('tennessine', 'calcium', 'berkelium', 34, True, 294, '_51 thousandths_ of a second'),
    ('oganesson', 'calcium', 'californium', 40, True, 294, '_under a thousandth_ of a second'),
]
TRAPS = [made for made, *_ in PAIRS]

# ---- the target wheels (card 136): what each is coated with on a Deployer, and the colour its rim takes, the element's
# own (PeriodicTable); the actinides are radioactive as their buttons are (gen_pile's pile.json)
COATS = {
    'gold': ('forge:ingots/gold', 0xFFD123),
    'lead': ('forge:ingots/lead', 0x9497AE),
    'bismuth': ('forge:ingots/bismuth', 0xB87EC9),
    'plutonium': ('esoterra_core:plutonium_button', 0x5A97ED),
    'americium': ('esoterra_core:americium_button', 0x5A61ED),
    'curium': ('esoterra_core:curium_button', 0x7D62E4),
    'berkelium': ('esoterra_core:berkelium_button', 0x9661E6),
    'californium': ('esoterra_core:californium_button', 0xB868DF),
    'einsteinium': ('esoterra_core:einsteinium_film', 0xCF5FE8),
}
WHEEL_ACTIVITY = {'plutonium': 0.05, 'americium': 0.3, 'curium': 2.0, 'berkelium': 0.3, 'californium': 6.0,
                  'einsteinium': 3.0}

# niobium-titanium, half and half: a light grey, the faintest violet of niobium in it
NBTI_SHADES = [((c >> 16) & 255, (c >> 8) & 255, c & 255) for c in (
    0x36343E, 0x4A4854, 0x605E6B, 0x777584, 0x908E9D, 0xAAA8B6, 0xC4C2CE, 0xDCDAE4, 0xF2F0F6)]
BILLET_COLOURS = {'p': '#77747F', 'h': '#AEABB6', 'g': '#C4C1CB', 'm': '#908D98', 'o': '#5C5964'}
# the wire: niobium-titanium filaments in copper, which is what shows, but for the cut end
WIRE_COLOURS = {'H': '#F2B48A', 'h': '#DE9466', 'k': '#B86C44', 'm': '#A25C38', 'p': '#7C4026', 'o': '#6A3620',
                'e': '#C8C6D0', 'f': '#8E8C98'}

BLOCKS = ['copper_magnet_coil', 'superconducting_magnet_coil', 'dee_chamber', 'rf_resonator', 'ion_source',
          'target_chamber']
ITEMS = ['niobium_titanium_billet', 'niobium_titanium_ingot', 'niobium_titanium_wire', 'ring_electrode',
         'samarium_cobalt_disc', 'target_wheel'] + [f'{coat}_target_wheel' for coat in COATS]


def run(gen):
    global G
    G = gen
    textures()
    models()
    blockstates()
    loot()
    tags()
    recipes()
    data()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    block = lambda name: G.asset('textures', 'block', *name.split('/')) + '.png'
    item = lambda name: G.asset('textures', 'item', name + '.png')
    for name, img in {
        # the formed cyclotron's
        'cyclotron/yoke_low': A.yoke(False), 'cyclotron/yoke_high': A.yoke(True), 'cyclotron/pillar': A.pillar(),
        'cyclotron/coil': A.coil_side(), 'cyclotron/coil_top': A.coil_top(), 'cyclotron/cryostat': A.cryostat(),
        'cyclotron/cryostat_top': A.cryostat_top(), 'cyclotron/chamber': A.chamber_side(), 'cyclotron/steel': A.steel(),
        'cyclotron/target_face': A.target_face(), 'cyclotron/target_inside': A.target_inside(),
        'cyclotron/source_face': A.source_face(), 'cyclotron/viewport': A.viewport(),
        'cyclotron/resonator': A.resonator(), 'cyclotron/resonator_top': A.resonator_top(),
        'cyclotron/wheel_rim': A.wheel_rim(), 'cyclotron/wheel_hub': A.wheel_hub(),
        # the blocks it is built of
        'copper_magnet_coil': A.copper_coil_block(), 'copper_magnet_coil_top': A.copper_coil_block_top(),
        'superconducting_magnet_coil': A.sc_coil_block(), 'superconducting_magnet_coil_top': A.sc_coil_block_top(),
        'dee_chamber': A.dee_block(), 'dee_chamber_top': A.dee_block_top(),
        'rf_resonator': A.resonator_block(), 'rf_resonator_top': A.resonator_block_top(),
        'ion_source': A.source_block(), 'ion_source_top': A.source_block_top(),
        'target_chamber': A.target_block(), 'target_chamber_top': A.target_block_top(),
        # the trap
        'atom_trap/glass': A.trap_glass(), 'atom_trap/gold': A.trap_gold(), 'atom_trap/magnet': A.trap_magnet(),
        'atom_trap/magnet_side': A.trap_magnet_side(), 'atom_trap/die': A.trap_die(),
        'atom_trap/die_side': A.trap_die_side(), 'atom_trap/hook': A.trap_hook(),
    }.items():
        G.save_png(img, block(name))
    G.save_png(H.draw(HM.PRESSED_BAR, BILLET_COLOURS), item('niobium_titanium_billet'))
    G.save_png(G.create_item_texture('ingot', NBTI_SHADES), item('niobium_titanium_ingot'))
    G.save_png(H.draw(PT.COIL, WIRE_COLOURS), item('niobium_titanium_wire'))
    G.save_png(A.ring_electrode(), item('ring_electrode'))
    G.save_png(A.samarium_cobalt_disc(), item('samarium_cobalt_disc'))
    G.save_png(A.target_wheel(), item('target_wheel'))
    for coat, (_, colour) in COATS.items():
        G.save_png(A.target_wheel(((colour >> 16) & 255, (colour >> 8) & 255, colour & 255)),
                   item(f'{coat}_target_wheel'))


# ------------------------------------------------------------------------------------------------ the cyclotron's shape

# In pixels across the whole cyclotron as drawn facing north, its target chamber to the north (CyclotronLayout draws its
# shapes and its renderer its wheel and glows to the same numbers): 80 square and 48 tall.
SIZE = (80, 48, 80)
# the yoke's plates, a block wide at each end of the stack, and its corner pillars
LOW_PLATE, HIGH_PLATE = ((0, 0, 0), (80, 10, 80)), ((0, 38, 0), (80, 48, 80))
PILLAR, PILLARS = 12, ((0, 0), (68, 0), (0, 68), (68, 68))
# each coil ring's height, and the chamber's between them
LOW_COIL, HIGH_COIL, GAP = (10, 20), (28, 38), (20, 28)
# a ring of coils seen from above: eight-sided, stepped, as boxes that don't overlap ((x0, z0), (x1, z1))
RING = [((8, 22), (72, 58)), ((22, 8), (58, 22)), ((22, 58), (58, 72)),
        ((15, 15), (22, 22)), ((58, 15), (65, 22)), ((15, 58), (22, 65)), ((58, 58), (65, 65))]
# the vacuum chamber between the rings, set in from them all round
CHAMBER = [((14, 27), (66, 53)), ((27, 14), (53, 27)), ((27, 53), (53, 66)),
           ((20, 20), (27, 27)), ((53, 20), (60, 27)), ((20, 53), (27, 60)), ((53, 53), (60, 60))]
# the target chamber in front, its window (x, y) open onto its inside, which ends at WINDOW_BACK; the wheel turns inside
TARGET, TARGET_PIPE = ((33, 17, 1), (47, 31, 8)), ((37, 21, 8), (43, 27, 14))
WINDOW, WINDOW_BACK = ((35, 19), (45, 29)), 6
# the ion source behind, its gas line up to the yoke
SOURCE, SOURCE_PIPE, GAS_LINE = ((34, 18, 72), (46, 30, 79)), ((37, 21, 66), (43, 27, 72)), ((39, 30, 75), (41, 38, 77))
# the RF resonator west, on its stem into the chamber, and its two terminals (z ranges; CyclotronBlock's TERMINALS)
RESONATOR, STEM = ((2, 16, 32), (8, 32, 48)), ((8, 21, 37), (14, 27, 43))
TERMINAL_Y, TERMINAL_Z = (23, 27), ((35, 39), (41, 45))
# the viewport east
VIEWPORT = ((66, 20, 36), (74, 28, 44))

SIDES4 = {'n': '#chamber', 's': '#chamber', 'e': '#chamber', 'w': '#chamber'}


def all_sides(tex, up=None, down=None):
    t = {k: tex for k in 'nsew'}
    if up:
        t['u'] = up
    if down:
        t['d'] = down
    return t


def flat(frm, to, side, tex, uv):
    """A face with no box behind it, as the target chamber's inside is drawn."""
    return R.element(frm, to, {side: R.face(tex, uv)})


def cyclotron_elements():
    """
    The whole cyclotron as drawn facing north (CyclotronLayout), in pixels across it, every box cut at each block's
    edges (gen_arc_furnace's tiled) so that each part draws its own share with its faces mapped as the textures tile.
    The coils' textures are named #coil and #coil_top, which the superconducting cyclotron's models swap.
    """
    tiled = AF.tiled
    out = []
    # the yoke: its plates, sides in industrial iron's depth and tops as industrial iron's, and its four pillars
    out += tiled(*LOW_PLATE, {**all_sides('#yoke_low'), 'u': '#iron_top', 'd': '#iron_top'})
    out += tiled(*HIGH_PLATE, {**all_sides('#yoke_high'), 'u': '#iron_top', 'd': '#iron_top'})
    for x0, z0 in PILLARS:
        pieces = tiled((x0, LOW_PLATE[1][1], z0), (x0 + PILLAR, HIGH_PLATE[0][1], z0 + PILLAR), '#pillar', 'nsew')
        for e in pieces:
            # a pillar is twelve pixels wide, its texture's columns 2 to 13, whichever way it faces
            for f in e['faces'].values():
                f['uv'] = [2, f['uv'][1], 14, f['uv'][3]]
        out += pieces
    # the coils: a ring on each plate, its top (or bottom) showing round the chamber
    for (y0, y1), cap in ((LOW_COIL, 'u'), (HIGH_COIL, 'd')):
        for (x0, z0), (x1, z1) in RING:
            out += tiled((x0, y0, z0), (x1, y1, z1), {**all_sides('#coil'), cap: '#coil_top'}, 'nsew' + cap)
    # the chamber between them: its rim, its two halves bolted along their seam
    for (x0, z0), (x1, z1) in CHAMBER:
        out += tiled((x0, GAP[0], z0), (x1, GAP[1], z1), SIDES4, 'nsew')
    # the target chamber: steel, its window open onto its dull inside, where the wheel turns (CyclotronRenderer)
    out += tiled(*TARGET, {**all_sides('#steel', '#steel', '#steel'), 'n': '#target'})
    (wx0, wy0), (wx1, wy1) = WINDOW
    z0 = TARGET[0][2]
    inside = lambda u0, v0, u1, v1: [u0, v0, u1, v1]
    out += [
        flat((wx0, wy0, WINDOW_BACK), (wx1, wy1, WINDOW_BACK), 'north', '#inside', inside(3, 3, 13, 13)),
        flat((wx0, wy0, z0), (wx0, wy1, WINDOW_BACK), 'east', '#inside', inside(0, 3, 5, 13)),
        flat((wx1, wy0, z0), (wx1, wy1, WINDOW_BACK), 'west', '#inside', inside(0, 3, 5, 13)),
        flat((wx0, wy1, z0), (wx1, wy1, WINDOW_BACK), 'down', '#inside', inside(3, 0, 13, 5)),
        flat((wx0, wy0, z0), (wx1, wy0, WINDOW_BACK), 'up', '#inside', inside(3, 0, 13, 5)),
    ]
    out += tiled(*TARGET_PIPE, '#steel', 'udew')
    # the ion source behind, its window to the south, and its gas line
    out += tiled(*SOURCE, {**all_sides('#steel', '#steel', '#steel'), 's': '#source'})
    out += tiled(*SOURCE_PIPE, '#steel', 'udew')
    out += tiled(*GAS_LINE, '#steel', 'nsew')
    # the resonator west, a copper tank on a copper stem, and its terminals: porcelain bushings under brass studs
    out += tiled(*RESONATOR, {**all_sides('#resonator', '#resonator_top', '#resonator_top')})
    out += tiled(*STEM, '#copper', 'udns')
    x0 = RESONATOR[0][0]
    for za, zb in TERMINAL_Z:
        out.append(R.element((x0 - 1, TERMINAL_Y[0], za), (x0, TERMINAL_Y[1], zb), {
            'west': R.face('#insulator', [5, 4, 9, 8]), 'north': R.face('#insulator', [5, 4, 6, 8]),
            'south': R.face('#insulator', [5, 4, 6, 8]), 'up': R.face('#insulator', [5, 4, 6, 8]),
            'down': R.face('#insulator', [5, 4, 6, 8])}))
        out.append(R.element((x0 - 2, TERMINAL_Y[0] + 1, za + 1), (x0 - 1, TERMINAL_Y[1] - 1, zb - 1), {
            'west': R.face('#brass', [6, 6, 8, 8]), 'north': R.face('#brass', [6, 6, 7, 8]),
            'south': R.face('#brass', [6, 6, 7, 8]), 'up': R.face('#brass', [6, 6, 8, 7]),
            'down': R.face('#brass', [6, 6, 8, 7])}))
    # the viewport east
    out += tiled(*VIEWPORT, {**all_sides('#steel', '#steel', '#steel'), 'e': '#viewport'})
    return out


DIRS = {'north': (2, 0, False), 'south': (2, 80, True), 'west': (0, 0, False), 'east': (0, 80, True),
        'down': (1, 0, False), 'up': (1, 48, True)}


def culled(elements):
    """Faces lying on the cyclotron's outside cull against a solid block there, as a block's own faces do."""
    for e in elements:
        for side, f in e['faces'].items():
            axis, at, high = DIRS[side]
            if (e['to'] if high else e['from'])[axis] == at:
                f['cullface'] = side
    return elements


def cells(elements):
    """The elements shared out among the parts whose block each lies in (CyclotronLayout.part: x + 5z + 25y), moved
    into that block's own frame."""
    out = {part: [] for part in range(75)}
    for e in elements:
        centre = [(e['from'][i] + e['to'][i]) / 2 for i in range(3)]
        cx = min(4, max(0, math.floor(centre[0] / 16)))
        cy = min(2, max(0, math.floor(centre[1] / 16)))
        cz = min(4, max(0, math.floor(centre[2] / 16)))
        moved = AF.shifted([e], -16 * cx, -16 * cy, -16 * cz)[0]
        for v in moved['from'] + moved['to']:
            assert -16 <= v <= 32, (e, cx, cy, cz)
        out[cx + 5 * cz + 25 * cy].append(moved)
    return out


BASE = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}


def cyclotron_textures(superconducting=False):
    t = {'particle': 'create:block/industrial_iron_block', 'iron_top': 'create:block/industrial_iron_block_top',
         'yoke_low': TEX + 'yoke_low', 'yoke_high': TEX + 'yoke_high', 'pillar': TEX + 'pillar',
         'coil': TEX + 'coil', 'coil_top': TEX + 'coil_top', 'chamber': TEX + 'chamber', 'steel': TEX + 'steel',
         'target': TEX + 'target_face', 'inside': TEX + 'target_inside', 'source': TEX + 'source_face',
         'viewport': TEX + 'viewport', 'resonator': TEX + 'resonator', 'resonator_top': TEX + 'resonator_top',
         'copper': 'minecraft:block/copper_block', 'insulator': 'esoterra_core:block/arc_furnace/insulator',
         'brass': 'create:block/brass_block'}
    if superconducting:
        t.update(coil=TEX + 'cryostat', coil_top=TEX + 'cryostat_top')
    return t


# ------------------------------------------------------------------------------------------------ the trap's shape

def trap_elements(hanging):
    """
    The Atom Trap (AtomTrapBlock), standing or hanging three pixels higher by a gold link: an etched die at its foot, a
    samarium-cobalt magnet, the glass cell with a gold-plated ring electrode round its foot and another round its top,
    and the second magnet; the magnets' gold-plated faces are the cell's floor and ceiling, its end caps. The cell's
    walls are drawn from inside too, so its far edges show through it; the atom is drawn in it (AtomTrapRenderer).
    """
    lift = 3 if hanging else 0
    y = lambda v: v + lift
    out = []
    # the die
    out.append(R.element((4, y(0), 4), (12, y(1), 12), {
        'up': R.face('#die', [4, 4, 12, 12]), 'down': R.face('#die_side', [4, 4, 12, 12], None if hanging else 'down'),
        **{d: R.face('#die_side', [4, 7, 12, 8]) for d in ('north', 'south', 'east', 'west')}}))
    # the magnets, their gold faces toward the cell
    for y0, inner in ((1, 'up'), (9, 'down')):
        outer = 'down' if inner == 'up' else 'up'
        faces = {d: R.face('#magnet_side', [5, 7, 11, 9]) for d in ('north', 'south', 'east', 'west')}
        faces[inner] = R.face('#gold', [5, 5, 11, 11])
        faces[outer] = R.face('#magnet', [5, 5, 11, 11])
        out.append(R.element((5, y(y0), 5), (11, y(y0 + 2), 11), faces))
    # the cell: its walls outside, and again from inside
    lo, hi = 5, 11
    cell = {'north': ((lo, 3, lo), (hi, 9, lo)), 'south': ((lo, 3, hi), (hi, 9, hi)),
            'west': ((lo, 3, lo), (lo, 9, hi)), 'east': ((hi, 3, lo), (hi, 9, hi))}
    inward = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}
    for side, (frm, to) in cell.items():
        frm, to = (frm[0], y(frm[1]), frm[2]), (to[0], y(to[1]), to[2])
        out.append(R.element(frm, to, {side: R.face('#glass', [5, 5, 11, 11])}))
        out.append(R.element(frm, to, {inward[side]: R.face('#glass', [5, 5, 11, 11])}))
    # the two ring electrodes, a pixel tall round the cell's foot and top, each four strips half a pixel thick
    for y0 in (3, 8):
        a, b = y(y0), y(y0 + 1)
        band = lambda u0, u1: R.face('#gold', [u0, 7, u1, 8])
        out += [
            R.element((4.5, a, 4.5), (11.5, b, 5), {'north': band(4.5, 11.5), 'east': band(4.5, 5),
                                                    'west': band(4.5, 5), 'up': band(4.5, 11.5), 'down': band(4.5, 11.5)}),
            R.element((4.5, a, 11), (11.5, b, 11.5), {'south': band(4.5, 11.5), 'east': band(4.5, 5),
                                                      'west': band(4.5, 5), 'up': band(4.5, 11.5),
                                                      'down': band(4.5, 11.5)}),
            R.element((4.5, a, 5), (5, b, 11), {'west': band(5, 11), 'up': band(5, 11), 'down': band(5, 11)}),
            R.element((11, a, 5), (11.5, b, 11), {'east': band(5, 11), 'up': band(5, 11), 'down': band(5, 11)}),
        ]
    if hanging:
        # the link it hangs by: two crossed rings, as a chain's are
        for angle in (45, -45):
            out.append({'from': [6, 13, 8], 'to': [10, 16, 8], 'shade': False,
                        'rotation': {'angle': angle, 'axis': 'y', 'origin': [8, 8, 8]},
                        'faces': {'north': R.face('#hook', [6, 0, 10, 3]), 'south': R.face('#hook', [6, 0, 10, 3])}})
    return out


TRAP_TEXTURES = {'particle': TRAP + 'gold', 'glass': TRAP + 'glass', 'gold': TRAP + 'gold', 'magnet': TRAP + 'magnet',
                 'magnet_side': TRAP + 'magnet_side', 'die': TRAP + 'die', 'die_side': TRAP + 'die_side',
                 'hook': TRAP + 'hook'}
# the trap in the hand and in a slot, filled or empty: shown as a block is, a little larger, as it is small
TRAP_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 1.5, 0], 'scale': [1.0, 1.0, 1.0]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.9, 0.9, 0.9]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.6, 0.6, 0.6]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.7, 0.7, 0.7]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.7, 0.7, 0.7]},
}


# ------------------------------------------------------------------------------------------------ models

def models():
    # the formed cyclotron: each part draws its own block's share, copper or superconducting
    whole = culled(cyclotron_elements())
    shares = cells(whole)
    for part, elements in shares.items():
        D.model(f'cyclotron/part_{part}', {**BASE, 'textures': cyclotron_textures(), 'elements': elements})
        D.model(f'cyclotron/part_{part}_superconducting', {
            'parent': f'esoterra_core:block/cyclotron/part_{part}',
            'textures': {'coil': TEX + 'cryostat', 'coil_top': TEX + 'cryostat_top'}})
    # what the two kinds are shown as in JEI, Ponder and the quests: the whole at three tenths of its size
    k = 0.3
    small = AF.shifted(R.scaled(cyclotron_elements(), k, (40, 0, 40)), -32, 0, -32)
    for e in small:
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, e
    for name, sc in (('cyclotron', False), ('superconducting_cyclotron', True)):
        D.item_model(name, {**BASE, 'textures': cyclotron_textures(sc), 'elements': small,
                            'display': R.display(k, 48 * k / 2, 0.14, 225)})

    # the blocks it is built of
    for name in BLOCKS:
        D.model(name, {'parent': 'minecraft:block/cube_column',
                       'textures': {'side': f'esoterra_core:block/{name}', 'end': f'esoterra_core:block/{name}_top'}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})

    # the trap, standing and hanging; empty as its block's item, and filled as its atom's, drawn moving
    for hanging in (False, True):
        D.model('atom_trap' + ('_hanging' if hanging else ''), {
            'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
            'textures': TRAP_TEXTURES, 'elements': trap_elements(hanging)})
    D.item_model('atom_trap', {'parent': 'esoterra_core:block/atom_trap', 'display': TRAP_DISPLAY})
    for made in TRAPS:
        D.item_model(f'{made}_atom_trap', {'parent': 'minecraft:builtin/entity', 'gui_light': 'side',
                                           'textures': {'particle': TRAP + 'gold'}, 'display': TRAP_DISPLAY})

    for name in ITEMS:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


def blockstates():
    def apply(model, facing):
        a = {'model': f'esoterra_core:block/cyclotron/{model}'}
        if AF.FACING_Y[facing]:
            a['y'] = AF.FACING_Y[facing]
        return a
    sfx = lambda sc: '_superconducting' if sc == 'true' else ''
    core = 5 * 2 + 25  # CyclotronLayout.CORE: part(0, 1, 2)
    G.write_json(G.asset('blockstates', 'cyclotron.json'), {'multipart': [
        {'when': {'facing': facing, 'superconducting': sc}, 'apply': apply(f'part_{core}{sfx(sc)}', facing)}
        for facing in AF.FACING_Y for sc in ('false', 'true')]})
    G.write_json(G.asset('blockstates', 'cyclotron_part.json'), {'multipart': [
        {'when': {'part': str(part), 'facing': facing, 'superconducting': sc},
         'apply': apply(f'part_{part}{sfx(sc)}', facing)}
        for part in range(75) for facing in AF.FACING_Y for sc in ('false', 'true')]})
    for name in BLOCKS:
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
    D.states('atom_trap', {'variants': {
        'hanging=false': {'model': 'esoterra_core:block/atom_trap'},
        'hanging=true': {'model': 'esoterra_core:block/atom_trap_hanging'}}})


# ------------------------------------------------------------------------------------------------ data

def loot():
    # the formed cyclotron's blocks drop what was built into their cells (Blueprint.drops), a filled trap its atom's
    # item (AtomTrapBlock): neither needs a table, but an empty trap and the blocks it is built of drop themselves
    for name in BLOCKS + ['atom_trap']:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


def tags():
    mr = lambda names: [f'esoterra_core:{n}' for n in names]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', mr(BLOCKS + ['cyclotron', 'cyclotron_part', 'atom_trap']))
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', mr(BLOCKS + ['cyclotron', 'cyclotron_part']))
    # both its blocks, for the quest that watches for one being looked at
    D.add_tag('esoterra_core', 'blocks', 'cyclotron', mr(['cyclotron', 'cyclotron_part']))
    D.add_tag('esoterra_core', 'items', 'target_wheels', mr([f'{coat}_target_wheel' for coat in COATS]))
    D.add_tag('esoterra_core', 'items', 'atom_traps', mr([f'{made}_atom_trap' for made in TRAPS]))
    D.add_tag('forge', 'items', 'ingots/niobium_titanium', mr(['niobium_titanium_ingot']))
    D.add_tag('forge', 'items', 'wires/niobium_titanium', mr(['niobium_titanium_wire']))
    # liquid helium, at 4 K, cracks what liquid nitrogen does
    D.add_tag('esoterra_core', 'fluids', 'cryogenic', mr(['liquid_helium']))


def data():
    G.write_json(G.data('esoterra_core', 'radioactivity', 'accelerator.json'), {
        'items': {f'esoterra_core:{coat}_target_wheel': activity for coat, activity in WHEEL_ACTIVITY.items()},
        'fluids': {}})


def recipes():
    item, tag = G.item, lambda name: {'tag': name}
    mr = lambda name, count=1: item(f'esoterra_core:{name}', count)
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    shaped = lambda name, pattern, key, result, category='misc': G.recipe(f'crafting/{name}', {
        'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern, 'key': key, 'result': result})
    sealing = lambda name, ingredients, result: G.recipe(f'vacuum_sealing/{name}', {
        'type': 'esoterra_core:vacuum_sealing', 'ingredients': ingredients, 'results': [result],
        'min_speed': V.TUBE, 'heat': 'hot', 'processingTime': V.SEAL_TICKS})
    steel, copper, titanium = tag('forge:plates/steel'), tag('forge:plates/copper'), tag('forge:plates/titanium')
    aluminium, iron = tag('forge:plates/aluminium'), tag('forge:plates/iron')

    # ---- niobium-titanium (card 130): niobium and titanium pressed together, melted into one in the Arc Furnace, as
    # it is melted in vacuum arc furnaces, and drawn into wire in a copper jacket
    G.recipe('compacting/niobium_titanium_billet', {
        'type': 'create:compacting', 'ingredients': [mr('niobium_button'), tag('forge:ingots/titanium')],
        'results': [mr('niobium_titanium_billet')]})
    G.recipe('arc_furnace/niobium_titanium_ingot', {
        'type': 'esoterra_core:arc_furnace', 'energy': 48000, 'ingredients': [mr('niobium_titanium_billet')],
        'results': [mr('niobium_titanium_ingot')]})
    G.recipe('coiling/niobium_titanium_wire', {
        'type': 'esoterra_core:coiling', 'processingTime': 200, 'colour': '#d08a5c',
        'ingredients': [tag('forge:ingots/niobium_titanium'), tag('forge:ingots/copper')],
        'results': [mr('niobium_titanium_wire', 4)]})

    # ---- the blocks a cyclotron is built of
    G.recipe('coiling/copper_magnet_coil', {
        'type': 'esoterra_core:coiling', 'processingTime': 240, 'colour': '#c8794a',
        'ingredients': [tag('forge:wires/copper'), tag('forge:wires/copper'), tag('forge:wires/copper'),
                        tag('forge:wires/copper'), iron, iron],
        'results': [mr('copper_magnet_coil')]})
    sealing('superconducting_magnet_coil', [mr('niobium_titanium_wire')] * 4 + [steel, steel, aluminium, aluminium],
            mr('superconducting_magnet_coil'))
    sealing('dee_chamber', [copper] * 4 + [steel] * 4, mr('dee_chamber'))
    shaped('rf_resonator', ['CTC', 'WKW', 'CTC'], {
        'C': copper, 'T': item('powergrid:triode'), 'W': item('powergrid:copper_coil'),
        'K': item('powergrid:conductive_casing')}, mr('rf_resonator'), 'redstone')
    shaped('ion_source', ['SFS', 'GPG', 'SWS'], {
        'S': steel, 'F': mr('tungsten_filament'), 'G': item('minecraft:glass_pane'), 'P': item('create:fluid_pipe'),
        'W': item('powergrid:copper_coil')}, mr('ion_source'), 'redstone')
    shaped('target_chamber', ['SGS', 'T T', 'SHS'], {
        'S': steel, 'G': item('minecraft:glass_pane'), 'T': titanium, 'H': item('create:shaft')},
        mr('target_chamber'))

    # ---- targets (card 136): a titanium wheel on a shaft, coated on a Deployer
    shaped('target_wheel', [' T ', 'TST', ' T '], {'T': titanium, 'S': item('create:shaft')}, mr('target_wheel', 2))
    for coat, (what, _) in COATS.items():
        G.recipe(f'deploying/{coat}_target_wheel', {
            'type': 'create:deploying',
            'ingredients': [mr('target_wheel'), tag(what) if what.startswith('forge:') else item(what)],
            'results': [mr(f'{coat}_target_wheel')]})

    # ---- the trap (card 140): gold-plated rings, two discs sawn from a samarium-cobalt magnet and an etched die,
    # sealed in a glass cell under vacuum
    G.recipe('deploying/ring_electrode', {
        'type': 'create:deploying', 'ingredients': [copper, tag('forge:nuggets/gold')],
        'results': [mr('ring_electrode', 2)]})
    G.recipe('cutting/samarium_cobalt_disc', {
        'type': 'create:cutting', 'processingTime': 200, 'ingredients': [mr('samarium_cobalt_field_magnet')],
        'results': [mr('samarium_cobalt_disc', 8)]})
    sealing('atom_trap', [item('minecraft:glass_bottle'), mr('ring_electrode'), mr('ring_electrode'),
                          mr('samarium_cobalt_disc'), mr('samarium_cobalt_disc'), mr('etched_die')], mr('atom_trap'))

    # ---- liquid helium (card 131): squeezed in the Pressurizer as hydrogen is, cooled, and let through the expansion
    # valve chilled by liquid hydrogen (Liquefying)
    G.recipe('pressurizing/hot_compressed_helium', {
        'type': 'esoterra_core:pressurizing', 'heat': 'cold', 'min_speed': 256, 'processingTime': 10,
        'ingredients': [fluid('helium', 100)], 'results': [fluid('hot_compressed_helium', 100)]})

    # ---- the pairs: what a beam of each element makes of each target, an atom at a time
    for made, beam, target, minutes, sc, *_ in PAIRS:
        G.recipe(f'accelerating/{made}', {
            'type': 'esoterra_core:accelerating',
            'ingredients': [tag(f'esoterra_core:elements/{beam}'), mr(f'{target}_target_wheel'), mr('atom_trap')],
            'results': [mr(f'{made}_atom_trap')], 'beam': beam, 'minutes': minutes, 'superconducting': sc})


# ------------------------------------------------------------------------------------------------ Ponder

def cyclotron_blocks(b, origin, facing='north', superconducting=False):
    """A whole formed cyclotron into a Ponder schematic, its lowest north-west corner at origin, faced north."""
    ox, oy, oz = origin
    sc = 'true' if superconducting else 'false'
    for part in range(75):
        x, y, z = part % 5, part // 25, part // 5 % 5
        if part == 35:
            b[(ox + x, oy + y, oz + z)] = ('esoterra_core:cyclotron', {'facing': facing, 'superconducting': sc,
                                                                       'lit': 'false'},
                                           {'id': ('string', 'esoterra_core:cyclotron')})
        else:
            b[(ox + x, oy + y, oz + z)] = ('esoterra_core:cyclotron_part', {
                'part': str(part), 'facing': facing, 'superconducting': sc, 'lit': 'false'},
                {'id': ('string', 'esoterra_core:cyclotron_part')})


def ponder_schematics():
    """
    cyclotron/intro (AcceleratorScenes.cyclotron): a copper cyclotron facing north on a plate nine across, its lowest
    north-west corner at (2, 1, 2), so its resonator (the core) is at (2, 2, 4) and its target chamber at (4, 2, 2); a
    chest in front of the target chamber at (4, 2, 1), on a block of industrial iron; a creative voltage source at
    (0, 1, 4), west of the resonator.

    cyclotron/helium (AcceleratorScenes.helium): a superconducting cyclotron the same way on the same plate, and west of
    it a Pressurizer's place left to the scene (nothing else).

    atom_trap/intro (AcceleratorScenes.trap): a plate five across with an empty trap standing at (1, 1, 2), a trap
    holding an atom of oganesson at (3, 1, 2), and one holding francium hanging at (1, 2, 4) from a creosote post lying
    east from the top of one standing at (0, 1, 4), three high, in the plate's right corner as the camera sees it, where
    the lamp post stands in other scenes: there its top stays in sight and clear of the scene's title. Not props, as the
    scene shows them when it comes to them.
    """
    b = {}
    G.plate(b, 9, 'plant')
    cyclotron_blocks(b, (2, 1, 2))
    b[(4, 1, 1)] = ('create:industrial_iron_block', {})
    b[(4, 2, 1)] = ('minecraft:chest', {'facing': 'north', 'type': 'single', 'waterlogged': 'false'},
                    {'id': ('string', 'minecraft:chest')})
    b[(0, 1, 4)] = ('powergrid:creative_voltage_source', {'facing': 'east'})
    G.lamp_post(b, 8, 0)
    G.save_structure('cyclotron/intro', (9, 5, 9), b)

    b = {}
    G.plate(b, 9, 'plant')
    cyclotron_blocks(b, (2, 1, 2), superconducting=True)
    G.lamp_post(b, 8, 0)
    G.save_structure('cyclotron/helium', (9, 5, 9), b)

    b = {}
    G.plate(b, 5, 'plant')
    b[(1, 1, 2)] = ('esoterra_core:atom_trap', {'hanging': 'false', 'waterlogged': 'false', 'filled': 'false'},
                    {'id': ('string', 'esoterra_core:atom_trap'), 'Element': ('int', 0)})
    b[(3, 1, 2)] = ('esoterra_core:atom_trap', {'hanging': 'false', 'waterlogged': 'false', 'filled': 'true'},
                    {'id': ('string', 'esoterra_core:atom_trap'), 'Element': ('int', 118)})
    sides = ('north', 'east', 'south', 'west', 'up', 'down')

    def post(axis, *joined, chain='false'):
        return ('esoterra_core:creosote_post', dict({d: 'true' if d in joined else 'false' for d in sides},
                                                    axis=axis, chain=chain, waterlogged='false'))
    b[(0, 1, 4)] = post('y', 'up')
    b[(0, 2, 4)] = post('y', 'up', 'down')
    b[(0, 3, 4)] = post('y', 'down', 'east')
    b[(1, 3, 4)] = post('x', 'west', chain='true')
    b[(1, 2, 4)] = ('esoterra_core:atom_trap', {'hanging': 'true', 'waterlogged': 'false', 'filled': 'true'},
                    {'id': ('string', 'esoterra_core:atom_trap'), 'Element': ('int', 87)})
    G.save_structure('atom_trap/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

NAMES = {
    'niobium_titanium_billet': 'Niobium-Titanium Billet', 'niobium_titanium_ingot': 'Niobium-Titanium Ingot',
    'niobium_titanium_wire': 'Niobium-Titanium Wire', 'ring_electrode': 'Ring Electrode',
    'samarium_cobalt_disc': 'Samarium-Cobalt Disc', 'target_wheel': 'Target Wheel',
    'cyclotron': 'Cyclotron', 'superconducting_cyclotron': 'Superconducting Cyclotron',
}
BLOCK_NAMES = {
    'copper_magnet_coil': 'Copper Magnet Coil', 'superconducting_magnet_coil': 'Superconducting Magnet Coil',
    'dee_chamber': 'Dee Chamber', 'rf_resonator': 'RF Resonator', 'ion_source': 'Ion Source',
    'target_chamber': 'Target Chamber', 'cyclotron': 'Cyclotron', 'cyclotron_part': 'Cyclotron',
    'atom_trap': 'Atom Trap',
}
LIGHT = 'helium, boron, carbon, nitrogen and oxygen'
HEAVY = 'calcium, chromium, iron, nickel and zinc'


# The credits that roll when a player has held every element (card 141's pick), in order, read by client.FinaleScreen,
# which draws the title over the table lighting up square by square and rolls the rest up under it: "mod" and "thanks"
# in gold, "built_on" and "and" in grey. The first lines say where the table came from, a stage a line, in play order.
FINALE = [
    ('title', 'Every Element'),
    ('held', 'All 118 held, from hydrogen to oganesson.'),
    ('fire', 'The first metals came out of the fire,'),
    ('current', 'the light ones out of salt and a current,'),
    ('air', 'the gases out of air cold enough to pour,'),
    ('bank', 'the rare earths out of a bank of cells,'),
    ('ore', "radium out of uranium's ore,"),
    ('pile', 'plutonium and the rest out of a pile,'),
    ('cyclotron', 'and the last twenty out of a cyclotron, an atom at a time.'),
    ('nobody', 'Nobody has ever held a lump of any of those twenty.'),
    ('traps', 'Yours are in traps.'),
    ('mod', 'Esoterra: Core'),
    ('author', 'by Taran'),
    ('built_on', 'Built on'),
    ('create', 'Create'),
    ('power_grid', 'Create: Power Grid'),
    ('ftb_quests', 'FTB Quests'),
    ('and', 'and'),
    ('minecraft', 'Minecraft'),
    ('thanks', 'Thanks for playing.'),
]


def lang():
    text = {f'block.esoterra_core.{name}': shown for name, shown in BLOCK_NAMES.items()}
    for name, shown in NAMES.items():
        text[f'item.esoterra_core.{name}'] = shown
    for coat in COATS:
        text[f'item.esoterra_core.{coat}_target_wheel'] = f'{coat.capitalize()} Target Wheel'
    for made in TRAPS:
        text[f'item.esoterra_core.{made}_atom_trap'] = f'Trapped {made.capitalize()} Atom'
    for kind in ('fluid', 'block'):
        text[f'{kind}.esoterra_core.hot_compressed_helium'] = 'Hot Compressed Helium'
        text[f'{kind}.esoterra_core.compressed_helium'] = 'Compressed Helium'
        text[f'{kind}.esoterra_core.liquid_helium'] = 'Liquid Helium'
    text['item.esoterra_core.liquid_helium_bucket'] = 'Liquid Helium Bucket'
    tip = lambda name, line, kind='item': text.__setitem__(f'{kind}.esoterra_core.{name}.tooltip.summary', line)
    rule = lambda name, n, condition, behaviour, kind='block': text.update({
        f'{kind}.esoterra_core.{name}.tooltip.condition{n}': condition,
        f'{kind}.esoterra_core.{name}.tooltip.behaviour{n}': behaviour})

    # ---- niobium-titanium
    tip('niobium_titanium_billet', 'Melt it in the _Arc Furnace_ into one metal.')
    tip('niobium_titanium_ingot', (
        'Soft enough to draw into wire, and colder than _9 K_ a _superconductor_: current flows through it with no '
        'resistance at all.'))
    tip('niobium_titanium_wire', (
        'Fine niobium-titanium threads in _copper_, which carries the current if they ever warm. Most of the world\'s '
        'superconducting magnets, MRI scanners\' among them, are wound of it.'))

    # ---- the blocks a cyclotron is built of
    tip('copper_magnet_coil', (
        'Sixteen of them make a _cyclotron_\'s magnet, strong enough to bend beams of _helium_ to _oxygen_. They draw '
        '_6 kW_ while it runs.'), 'block')
    tip('superconducting_magnet_coil', (
        'Niobium-titanium wound in a steel _cryostat_. Kept cold by _liquid helium_, sixteen make a cyclotron that bends '
        'any beam, up to _zinc_, and draws _nothing_ for its coils.'), 'block')
    tip('dee_chamber', (
        'Two hollow copper _D_ shapes in a tank sealed under vacuum. A voltage flipping between them flings ions round '
        'and round, faster each turn, in a widening spiral.'), 'block')
    tip('rf_resonator', (
        'Flips the dees\' voltage millions of times a second, in step with the ions going round. A cyclotron\'s _two '
        'terminals_ are on it.'), 'block')
    tip('ion_source', (
        'A hot _tungsten filament_ strips atoms of their electrons, making the ions a cyclotron speeds up.'), 'block')
    tip('target_chamber', (
        'Where a cyclotron\'s beam strikes its _target wheel_, turning behind a window. What it makes comes out of its '
        'front.'), 'block')

    # ---- the cyclotron
    cyc = 'cyclotron'
    tip(cyc, (
        'Five blocks square and three tall: _39 industrial iron_ blocks for its yoke, _16 magnet coils_, a _dee '
        'chamber_, an _RF resonator_, an _ion source_ and a _target chamber_. Speeds the nuclei of a light element '
        'until they hit a heavy one hard enough to _fuse_, now and then, into an element no ore holds.'), 'block')
    rule(cyc, 1, 'Its target', (
        'Put a _coated target wheel_ into it by hand. Pairs of beam and target make the elements past fermium, and '
        'astatine and francium; the beam wears a wheel bare in _six hours_.'))
    rule(cyc, 2, 'Its beam', (
        'Feed it any pure form of the beam\'s element, by hand, pipe or funnel: a _nugget\'s worth_, or a _millibucket_ '
        'of a gas, makes _two minutes_ of beam.'))
    rule(cyc, 3, 'Its coils', (
        f'Copper coils bend beams of {LIGHT}. Those of {HEAVY} are too stiff for them: those need _superconducting_ '
        'coils, kept under _100 mB_ of _liquid helium_. It boils off a mB every _5 s_, piped out of it as helium.'))
    rule(cyc, 4, 'Wired', (
        'Wire its resonator\'s two terminals across a source, either way round. It takes what it needs, up to _50 A_: '
        '_2 kW_ for a light beam, _6 kW_ for a heavy one, and _6 kW_ more for copper coils.'))
    rule(cyc, 5, 'Atoms', (
        'Each atom it makes goes into an empty _Atom Trap_ put into it, and the filled trap out of its front into a '
        '_chest_, _funnel_ or _belt_. A minute an atom for the easiest pairs; an hour for _nihonium_.'))
    rule(cyc, 6, 'Running', (
        'Its target chamber is _strongly_ radioactive while the beam runs: stay a few blocks off.'))
    text.update({
        'esoterra_core.goggles.cyclotron.copper': 'Copper coils: beams of helium to oxygen',
        'esoterra_core.goggles.cyclotron.superconducting': 'Superconducting coils: any beam',
        'esoterra_core.goggles.cyclotron.making': 'Making: %s, %s',
        'esoterra_core.goggles.cyclotron.next': 'Next atom in %s',
        'esoterra_core.goggles.cyclotron.status.working': 'Beam running',
        'esoterra_core.goggles.cyclotron.status.no_target': 'No target: put a coated target wheel in',
        'esoterra_core.goggles.cyclotron.status.no_feed': 'No beam: feed it the beam\'s element',
        'esoterra_core.goggles.cyclotron.status.no_pair': 'This beam makes nothing of this target',
        'esoterra_core.goggles.cyclotron.status.no_trap': 'No empty Atom Trap to catch an atom in',
        'esoterra_core.goggles.cyclotron.status.coils_too_weak': 'This beam is too stiff for copper coils',
        'esoterra_core.goggles.cyclotron.status.coils_warm': 'Coils warm: pipe in liquid helium',
        'esoterra_core.goggles.cyclotron.status.port_full': 'Port full: take the filled traps out',
        'esoterra_core.goggles.cyclotron.status.no_power': 'No power: wire the resonator\'s terminals',
        'esoterra_core.goggles.cyclotron.status.too_weak': 'Not enough power',
        'esoterra_core.goggles.cyclotron.beam': 'Beam: %s, %s of feed in',
        'esoterra_core.goggles.cyclotron.wheel': 'Target: %s, %s of beam left',
        'esoterra_core.goggles.cyclotron.cold': 'Coils cold: %s mB of liquid helium (%s to stay cold)',
        'esoterra_core.goggles.cyclotron.warm': 'Coils warm: %s mB of liquid helium, %s needed',
        'esoterra_core.goggles.cyclotron.power': 'Power: %s of %s, at %s V',
        'esoterra_core.goggles.cyclotron.traps': 'Empty traps: %s; filled, waiting: %s',
    })

    # ---- targets
    tip('target_wheel', (
        'A titanium wheel. Coat it with an element on a _Deployer_ to make a cyclotron\'s target.'))
    for coat in COATS:
        tip(f'{coat}_target_wheel', (
            f'A _{coat}_ target. In a cyclotron it turns under the beam, so the beam\'s heat spreads round its rim, '
            'and wears bare in _six hours_ of beam.'))

    # ---- the trap
    tip('atom_trap', (
        'A glass cell sealed under vacuum, where electric and magnetic fields hold one atom still in empty space: a '
        '_Penning trap_. Put empty ones into a cyclotron for the atoms it makes.'))
    rule('atom_trap', 1, 'Hung or set down', 'Stands on a block, or hangs under one, as a lantern does.', 'item')
    for made, beam, target, minutes, sc, isotope, lasts in PAIRS:
        tip(f'{made}_atom_trap', (
            f'One atom of _{made}_, held still in empty space. {made.capitalize()}-{isotope} lasts {lasts} on its own; '
            'the trap keeps it as long as you like.'))
    tip('liquid_helium_bucket', (
        'At _4 K_ the coldest liquid there is: it keeps a superconducting cyclotron\'s coils cold. Steel, iron and '
        'PVC crack with it in them.'))

    # ---- the expansion valve: helium too, chilled by liquid hydrogen
    text.update({
        'block.esoterra_core.expansion_valve.tooltip.summary': (
            'Where gases are _liquefied_. Pipe _compressed air_, _nitrogen_, _oxygen_, _hydrogen_ or _helium_ into any '
            '_side_: it expands through the valve and a _fifth_ of it turns _liquid_, coming out of the _bottom_. The '
            'rest comes out of the _top_ as the gas again, cold: pipe it back into the _Pressurizer_ to go round '
            'again. With nothing on its top, that gas is _let go_. Like all aluminium it _never rusts_, and _melts_ '
            'with anything _Hot_ beside it.'),
        'block.esoterra_core.expansion_valve.tooltip.condition3': 'Helium',
        'block.esoterra_core.expansion_valve.tooltip.behaviour3': (
            'Warms as it expands, unless it starts colder than _40 K_. Pipe _liquid hydrogen_ in too: a mB of it boils '
            'off for each mB of _liquid helium_ made, as at Leiden in _1908_, where helium was first liquefied.'),
        'esoterra_core.goggles.expansion_valve.idle': (
            'Idle: pipe compressed air, nitrogen, oxygen, hydrogen or helium into a side'),
        'esoterra_core.goggles.expansion_valve.needs_chill': '%s warms as it expands: pipe in %s to chill it',
    })

    # ---- JEI
    text.update({
        'esoterra_core.jei.accelerating': 'Cyclotron',
        'esoterra_core.jei.accelerating.minutes': '%s min of beam an atom',
        'esoterra_core.jei.accelerating.superconducting': 'Needs superconducting coils',
        'esoterra_core.jei.accelerating.copper': 'Copper coils will do',
        'esoterra_core.jei.accelerating.power_light': 'Draws %s kW with copper coils, %s kW with superconducting ones',
        'esoterra_core.jei.accelerating.power_heavy': 'Draws %s kW',
        'esoterra_core.jei.accelerating.feed': (
            "A nugget's worth of the beam's element, or a millibucket of its gas, makes two minutes of beam."),
        'esoterra_core.jei.info.cyclotron': (
            'A cyclotron is built of 39 industrial iron blocks, 16 magnet coils and its four machines in a block five '
            'square and three tall, and forms when the last goes in. Wire its RF resonator across a source, put a '
            'coated target wheel and empty Atom Traps into it, and feed it the beam\'s element: a nugget\'s worth or a '
            'millibucket of gas makes two minutes of beam. Each pair of beam and target makes an atom every so many '
            'minutes of beam, caught in a trap and sent out of its front. Copper coils bend beams of helium to oxygen; '
            'the heavy beams, calcium to zinc, need superconducting coils kept cold by liquid helium.'),
        'esoterra_core.jei.info.liquid_helium': (
            'Made by squeezing helium in a Pressurizer, cooling it on coolant in a steel condenser and letting it '
            'through an expansion valve with liquid hydrogen piped in to chill it. A superconducting cyclotron\'s coils '
            'need it: it boils off a mB every 5 seconds, and the cyclotron gives the helium back to be liquefied again. '
            'Steel, iron and PVC crack with it in them.'),
        'esoterra_core.jei.info.atom_trap': (
            'An Atom Trap holds one atom in empty space for good, between a gold-plated electrode\'s electric field '
            'and two samarium-cobalt magnets\'. A cyclotron fills empty ones, one atom at a time.'),
    })

    # ---- the credits that roll on Every Element (card 141's pick; client.FinaleScreen draws them in FINALE's order)
    text.update({f'esoterra_core.finale.{key}': line for key, line in FINALE})

    radioactive = {f'item.esoterra_core.{coat}_target_wheel': activity for coat, activity in WHEEL_ACTIVITY.items()}

    def merge(obj):
        obj.update(text)
        for key, activity in radioactive.items():
            n = 1
            while obj.get(f'{key}.tooltip.condition{n}') not in (None, 'Radioactive'):
                n += 1
            obj[f'{key}.tooltip.condition{n}'] = 'Radioactive'
            obj[f'{key}.tooltip.behaviour{n}'] = U.how_radioactive(activity, 1)

    D.merge_json(G.asset('lang', 'en_us.json'), merge)
