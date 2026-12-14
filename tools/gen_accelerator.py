"""
The accelerator (0.134.0), the element goal's eleventh and last stage (design/periodic-table.md, "The accelerator"), on
the picks of cards 129 to 142 (project memory, element-goal-stage-11), and since 0.135.0 built of separate multiblocks
(Taran: "make the cyclotron composed of several multiblock components instead of being one closed box"; cards 143 to
153, project memory cyclotron-components-cards):

  the magnet      (card 147; CyclotronLayout, CyclotronBlockEntity) eight-sided, seven across and four tall since 0.140.0
                  (Taran's pick, "a bigger, open magnet"): two plates of Create's industrial iron cut at the corners
                  on four return posts, the upper one stepped up to a cap over the pole, a ring of copper or
                  superconducting coils round each pole, and between them the dee chamber, its ports out to the yoke's
                  edge: the beam's in front, an RF cavity's each side, two pumps' at the back. Its heart, the middle of
                  the upper plate's back, has the magnet's terminals and does the whole cyclotron's sums
  RF cavities     (card 148; RfCavityLayout) an eight-sided copper tank on saddles against each side port, its tuning
                  drive on top and its RF amplifier's cabinet at the back, with a valve window glowing while it drives
  ion injector    (card 146; IonInjectorLayout) a tower on the magnet's top: the ion source on a solenoid coil
  vacuum          (card 145) a turbomolecular pump on each back port, turning at 256 RPM; none on the moon
  beamline        (card 144) beam pipes, red quadrupoles at least every four blocks, blue bending magnets at the turns
  target station  (card 150; TargetStationLayout) the target chamber on a steel plinth, a blue separator dipole on copper
                  coils before it, lead at the corners and the trap port in front
  its coils       (cards 130, 131, 149) copper coils bend the light beams, helium to oxygen, drawing 6 kW and cooled by
                  water piped through them; superconducting coils, niobium-titanium wire sealed in a stainless cryostat,
                  bend the heavy ones too, calcium to zinc, drawing nothing while liquid helium keeps them cold
  liquid helium   squeezed and cooled as hydrogen is, but chilled by liquid hydrogen through the expansion valve, as
                  Kamerlingh Onnes chilled it at Leiden in 1908 (air/Liquefying)
  targets         (card 136) titanium wheels with an element deposited round their rims on a Deployer, nine kinds, worn
                  bare again in six hours of beam
  the trap        (cards 139, 140) a glass cell sealed under vacuum round two gold-plated ring electrodes between two
                  samarium-cobalt discs, on an etched die: an empty Atom Trap, which the cyclotron fills with an atom of
                  each of the twenty elements it makes, drawn with the atom moving inside (client/AtomGlow)

shape_cyclotron.py shapes the parts' models and art_cyclotron.py draws their textures; art_accelerator.py draws the
rest. This file writes the textures, models, blockstates, recipes, tags, loot, radioactivity, Ponder structures and
text. gen_assets.py calls run() after gen_pile_uses, passing itself.
"""
import math

import art_accelerator as A
import art_cyclotron as AC
import art_hard_metals as HM
import art_platinum as PT
import gen_arc_furnace as AF
import gen_decor as D
import gen_rocket_looks as R
import gen_uranium as U
import gen_vacuum as V
import hand_drawn as H
import shape_cyclotron as S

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

# the blocks a cyclotron's parts are built of, which drop themselves; and the beamline's blocks and the pumps
BLOCKS = ['copper_magnet_coil', 'superconducting_magnet_coil', 'dee_chamber', 'rf_amplifier', 'ion_source',
          'target_chamber']
CRAFTED = ['beam_pipe', 'quadrupole_magnet', 'bending_magnet', 'turbomolecular_pump']
# the formed multiblocks (0.135.0): each its heart's block and its parts' block, their parts' count, the heart's part,
# the icon item it shows as (its blueprint's), and the textures its models draw
FORMED = {
    'cyclotron': (S.magnet, 196, 143, 'esoterra_core:block/cyclotron/yoke'),
    'rf_cavity': (S.rf_cavity, 27, 7, 'minecraft:block/copper_block'),
    'ion_injector': (S.ion_injector, 2, 1, 'minecraft:block/copper_block'),
    'target_station': (S.target_station, 18, 16, 'esoterra_core:block/steel_casing'),
}
SHEETS = {'cyclotron': ['yoke', 'yoke_top', 'yoke_tier', 'yoke_rim', 'yoke_under', 'coil', 'coil_top', 'chamber'],
          'rf_cavity': ['cavity', 'cavity_cap', 'cavity_back', 'amplifier', 'chamber'],
          'ion_injector': ['injector'], 'target_station': ['station', 'station_parts'],
          'turbomolecular_pump': ['chamber', 'pump'], 'beam_pipe': ['beamline'], 'quadrupole_magnet': ['beamline'],
          'bending_magnet': ['beamline']}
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
    # the cyclotron's parts, formed (art_cyclotron), and the target wheel its station's renderer draws
    for name, img in AC.textures().items():
        G.save_png(img, block('cyclotron/' + name))
    G.save_png(A.wheel_rim(), block('cyclotron/wheel_rim'))
    G.save_png(A.wheel_hub(), block('cyclotron/wheel_hub'))
    for name, img in {
        # the blocks they are built of
        'copper_magnet_coil': A.copper_coil_block(), 'copper_magnet_coil_top': A.copper_coil_block_top(),
        'superconducting_magnet_coil': A.sc_coil_block(), 'superconducting_magnet_coil_top': A.sc_coil_block_top(),
        'dee_chamber': A.dee_block(), 'dee_chamber_top': A.dee_block_top(),
        'rf_amplifier': AC.amplifier_block(), 'rf_amplifier_top': AC.amplifier_block_top(),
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


# ------------------------------------------------------------------------------------------------ the parts' models

BASE = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}


def sheets(name, particle, superconducting=False):
    t = {n: f'esoterra_core:block/cyclotron/{n}' for n in SHEETS[name]}
    if superconducting:
        t.update(coil='esoterra_core:block/cyclotron/cryostat', coil_top='esoterra_core:block/cyclotron/cryostat_top')
    t['particle'] = particle
    return t


def icon(parts, k, centre):
    """A multiblock's elements in a single model, shrunk by k about its foot's middle (centre), for its icon."""
    whole = S.whole(parts)
    small = R.scaled(whole, k, centre)
    return AF.shifted(small, 8 - centre[0], -centre[1], 8 - centre[2])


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

def magnet_glows():
    """The magnet's parts with something lit while its beam runs (CyclotronLayout.glows)."""
    size = S.SIZE
    return [x + size * z + size * size * y for x, y, z in S.magnet_glows()]


def models():
    # the formed multiblocks: each part draws its own block's share; the magnet copper or superconducting, the RF
    # cavity's heart again with its valve's window lit
    for name, (shape, count, heart, particle) in FORMED.items():
        parts = shape()
        assert len(parts.parts) == count, name
        for part, elements in parts.parts.items():
            D.model(f'{name}/part_{part}', {**BASE, 'textures': sheets(name, particle), 'elements': elements})
            if name == 'cyclotron':
                D.model(f'cyclotron/part_{part}_superconducting', {
                    'parent': f'esoterra_core:block/cyclotron/part_{part}',
                    'textures': {'coil': TEX + 'cryostat', 'coil_top': TEX + 'cryostat_top'}})
    # the magnet's parts with something lit while its beam runs (its viewports and beam-on lamps), again lit
    lit_magnet = S.magnet(lit=True)
    for part in magnet_glows():
        D.model(f'cyclotron/part_{part}_lit', {**BASE, 'textures': sheets('cyclotron', FORMED['cyclotron'][3]),
                                               'elements': lit_magnet.parts[part]})
        D.model(f'cyclotron/part_{part}_lit_superconducting', {
            'parent': f'esoterra_core:block/cyclotron/part_{part}_lit',
            'textures': {'coil': TEX + 'cryostat', 'coil_top': TEX + 'cryostat_top'}})
    lit = S.rf_cavity(lit=True).parts[FORMED['rf_cavity'][2]]
    D.model('rf_cavity/part_7_lit', {**BASE, 'textures': sheets('rf_cavity', FORMED['rf_cavity'][3]),
                                      'elements': lit})
    # what they show as in JEI, Ponder and the quests: the whole, shrunk to an item's size
    for name, sc, k, centre, gui in (('cyclotron', False, 0.15, (56, 0, 56), 0.15),
                                     ('superconducting_cyclotron', True, 0.15, (56, 0, 56), 0.15),
                                     ('rf_cavity', False, 0.32, (24, 0, 24), 0.24),
                                     ('ion_injector', False, 0.5, (8, 0, 8), 0.42),
                                     ('target_station', False, 0.32, (24, 0, 24), 0.24)):
        kind = 'cyclotron' if 'cyclotron' in name else name
        shape, _, _, particle = FORMED[kind]
        small = icon(shape(), k, centre)
        height = max(e['to'][1] for e in small)
        for e in small:
            for v in e['from'] + e['to']:
                assert -16 <= v <= 32, (name, e)
        D.item_model(name, {**BASE, 'textures': sheets(kind, particle, sc), 'elements': small,
                            'display': R.display(k, height / 2, gui, 225)})

    # the beamline's blocks and the pumps
    for name, parts in (('beam_pipe', S.beam_pipe()), ('quadrupole_magnet', S.beam_pipe(True)),
                        ('bending_magnet', S.bending_magnet()), ('turbomolecular_pump', S.turbo_pump())):
        D.model(name, {**BASE, 'textures': sheets(name, 'esoterra_core:block/cyclotron/beamline'
                                                  if name != 'turbomolecular_pump' else
                                                  'esoterra_core:block/cyclotron/pump'),
                       'elements': parts.parts[0]})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})

    # the blocks they are built of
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
        a = {'model': f'esoterra_core:block/{model}'}
        if AF.FACING_Y[facing]:
            a['y'] = AF.FACING_Y[facing]
        return a
    sfx = lambda sc: '_superconducting' if sc == 'true' else ''
    heart = FORMED['cyclotron'][2]
    D.states('cyclotron', {'multipart': [
        {'when': {'facing': facing, 'superconducting': sc}, 'apply': apply(f'cyclotron/part_{heart}{sfx(sc)}', facing)}
        for facing in AF.FACING_Y for sc in ('false', 'true')]})
    glows = magnet_glows()
    lit = lambda part, on: '_lit' if on == 'true' else ''
    D.states('cyclotron_part', {'multipart': [
        {'when': {'part': str(part), 'facing': facing, 'superconducting': sc},
         'apply': apply(f'cyclotron/part_{part}{sfx(sc)}', facing)}
        for part in range(FORMED['cyclotron'][1]) if part not in glows
        for facing in AF.FACING_Y for sc in ('false', 'true')] + [
        {'when': {'part': str(part), 'facing': facing, 'superconducting': sc, 'lit': on},
         'apply': apply(f'cyclotron/part_{part}{lit(part, on)}{sfx(sc)}', facing)}
        for part in glows for facing in AF.FACING_Y for sc in ('false', 'true') for on in ('false', 'true')]})
    for name in ('rf_cavity', 'ion_injector', 'target_station'):
        _, count, heart, _ = FORMED[name]
        if name == 'rf_cavity':
            heart_states = [{'when': {'facing': f, 'lit': lit},
                             'apply': apply(f'rf_cavity/part_{heart}{"_lit" if lit == "true" else ""}', f)}
                            for f in AF.FACING_Y for lit in ('false', 'true')]
        else:
            heart_states = [{'when': {'facing': f}, 'apply': apply(f'{name}/part_{heart}', f)} for f in AF.FACING_Y]
        D.states(name, {'multipart': heart_states})
        D.states(f'{name}_part', {'multipart': [
            {'when': {'part': str(part), 'facing': f}, 'apply': apply(f'{name}/part_{part}', f)}
            for part in range(count) for f in AF.FACING_Y]})
    D.states('turbomolecular_pump', {'variants': {f'facing={f}': apply('turbomolecular_pump', f)
                                                  for f in AF.FACING_Y}})
    for name in ('beam_pipe', 'quadrupole_magnet'):
        D.states(name, {'variants': {'axis=z': {'model': f'esoterra_core:block/{name}'},
                                     'axis=x': {'model': f'esoterra_core:block/{name}', 'y': 90}}})
    D.states('bending_magnet', {'variants': {
        f'corner={corner}': {'model': 'esoterra_core:block/bending_magnet', **({'y': y} if y else {})}
        for corner, y in (('north_east', 0), ('east_south', 90), ('south_west', 180), ('west_north', 270))}})
    for name in BLOCKS:
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
    D.states('atom_trap', {'variants': {
        'hanging=false': {'model': 'esoterra_core:block/atom_trap'},
        'hanging=true': {'model': 'esoterra_core:block/atom_trap_hanging'}}})


# ------------------------------------------------------------------------------------------------ data

def loot():
    # the formed cyclotron's blocks drop what was built into their cells (Blueprint.drops), a filled trap its atom's
    # item (AtomTrapBlock): neither needs a table, but an empty trap and the blocks it is built of drop themselves
    for name in BLOCKS + CRAFTED + ['atom_trap']:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


def tags():
    mr = lambda names: [f'esoterra_core:{n}' for n in names]
    formed = [n for name in FORMED for n in (name, name + '_part')]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', mr(BLOCKS + CRAFTED + formed + ['atom_trap']))
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', mr(BLOCKS + CRAFTED + formed))
    # both blocks of each part, for the quests that watch for one being looked at
    for name in FORMED:
        D.add_tag('esoterra_core', 'blocks', name, mr([name, name + '_part']))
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
    shaped('rf_amplifier', ['CTC', 'WKW', 'CTC'], {
        'C': copper, 'T': item('powergrid:triode'), 'W': item('powergrid:copper_coil'),
        'K': item('powergrid:conductive_casing')}, mr('rf_amplifier'), 'redstone')

    # ---- the beamline (card 144's pick) and the pumps (card 145's): stainless pipe rolled from steel plate; a
    # quadrupole's four coils round it on an iron yoke painted red, a bending magnet's two on one painted blue; a
    # turbomolecular pump's titanium blades on a shaft, spun by a precision mechanism's bearings
    wire = tag('forge:wires/copper')
    shaped('beam_pipe', [' S ', 'S S', ' S '], {'S': steel}, mr('beam_pipe', 4))
    shaped('quadrupole_magnet', ['IWI', 'WPW', 'IRI'], {
        'I': iron, 'W': wire, 'P': mr('beam_pipe'), 'R': tag('forge:dyes/red')}, mr('quadrupole_magnet'))
    shaped('bending_magnet', ['III', 'WPW', 'IBI'], {
        'I': iron, 'W': wire, 'P': mr('beam_pipe'), 'B': tag('forge:dyes/blue')}, mr('bending_magnet'))
    shaped('turbomolecular_pump', ['STS', 'THT', 'SMS'], {
        'S': steel, 'T': titanium, 'H': item('create:shaft'), 'M': item('create:precision_mechanism')},
        mr('turbomolecular_pump'))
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

def turn(x, z, size, facing):
    """Where a cell a local (x, z) from a multiblock's lowest north-west corner, as drawn facing north, is faced
    {@code facing}: Footprint.turn's sums."""
    m = size - 1
    return {'north': (x, z), 'east': (m - z, x), 'south': (m - x, m - z), 'west': (z, m - x)}[facing]


SIZES = {'cyclotron': (7, 4), 'rf_cavity': (3, 3), 'ion_injector': (1, 2), 'target_station': (3, 2)}


def formed(b, name, origin, facing='north', **props):
    """
    One of the cyclotron's multiblocks, formed, into a Ponder schematic: its heart and its parts, its lowest north-west
    corner at {@code origin}, faced {@code facing}; {@code props} go on every block of it (lit, superconducting).
    """
    _, count, heart, _ = FORMED[name]
    size, height = SIZES[name]
    ox, oy, oz = origin
    for part in range(count):
        x, y, z = part % size, part // (size * size), part // size % size
        tx, tz = turn(x, z, size, facing)
        state = dict({k: str(v).lower() for k, v in props.items()}, facing=facing)
        state.setdefault('lit', 'false')
        if part == heart:
            b[(ox + tx, oy + y, oz + tz)] = (f'esoterra_core:{name}', state, {'id': ('string', f'esoterra_core:{name}')})
        else:
            b[(ox + tx, oy + y, oz + tz)] = (f'esoterra_core:{name}_part', dict(state, part=str(part)),
                                             {'id': ('string', 'esoterra_core:cyclotron_part')})


def beamline(b, pos, name, axis):
    b[pos] = (f'esoterra_core:{name}', {'axis': axis})


def pump(b, pos, facing):
    b[pos] = ('esoterra_core:turbomolecular_pump', {'facing': facing},
              {'id': ('string', 'esoterra_core:turbomolecular_pump')})


def motor(b, pos, facing):
    b[pos] = ('create:creative_motor', {'facing': facing}, {'id': ('string', 'create:creative_motor')})


def facility(b, superconducting=False):
    """
    A whole cyclotron on a plate fifteen across, as cyclotron/intro shows it: the magnet facing north at (4, 1, 6) to
    (10, 4, 12), its heart at (7, 3, 12); an RF cavity against each side, the west one at (1, 1, 8) to (3, 3, 10), its
    amplifier at (1, 1, 9), and the east one at (11, 1, 8) to (13, 3, 10), its amplifier at (13, 1, 9); the ion
    injector on top at (7, 5, 9) and (7, 6, 9); a turbomolecular pump on each back port at (6, 2, 13) and (8, 2, 13),
    each on a block of industrial iron, turned by a creative motor behind it at z 14; the beamline, a beam pipe at
    (7, 2, 5) and a quadrupole at (7, 2, 4), into the target station at (6, 1, 1) to (8, 2, 3), its heart at (7, 2, 3),
    and a chest before its trap port at (7, 2, 0), on a block of industrial iron. A creative voltage source stands by
    each amplifier's back, at (0, 1, 9) and (14, 1, 9), and one behind the magnet's heart at (7, 1, 13).
    """
    formed(b, 'cyclotron', (4, 1, 6), superconducting=superconducting)
    formed(b, 'rf_cavity', (1, 1, 8), 'east')
    formed(b, 'rf_cavity', (11, 1, 8), 'west')
    formed(b, 'ion_injector', (7, 5, 9))
    for x in (6, 8):
        b[(x, 1, 13)] = ('create:industrial_iron_block', {})
        pump(b, (x, 2, 13), 'north')
        b[(x, 1, 14)] = ('create:industrial_iron_block', {})
        motor(b, (x, 2, 14), 'north')
    beamline(b, (7, 2, 5), 'beam_pipe', 'z')
    beamline(b, (7, 2, 4), 'quadrupole_magnet', 'z')
    formed(b, 'target_station', (6, 1, 1))
    b[(7, 1, 0)] = ('create:industrial_iron_block', {})
    b[(7, 2, 0)] = ('minecraft:chest', {'facing': 'north', 'type': 'single', 'waterlogged': 'false'},
                    {'id': ('string', 'minecraft:chest')})
    b[(0, 1, 9)] = ('powergrid:creative_voltage_source', {'facing': 'east'})
    b[(14, 1, 9)] = ('powergrid:creative_voltage_source', {'facing': 'west'})
    b[(7, 1, 13)] = ('powergrid:creative_voltage_source', {'facing': 'north'})


def ponder_schematics():
    """
    cyclotron/intro (AcceleratorScenes.cyclotron): the whole cyclotron of facility() on a plate fifteen across, a lamp
    post in its right corner as the camera sees it, at (0, 14).

    cyclotron/beamline (AcceleratorScenes.beamline): on a plate thirteen across, a copper magnet facing north at
    (0, 1, 6) to (6, 4, 12) with its ion injector on top at (3, 5, 9); out of its front a beam pipe at (3, 2, 5), a
    quadrupole at (3, 2, 4) and a beam pipe at (3, 2, 3), a bending magnet at (3, 2, 2) turning the beam east, then beam
    pipes at (4, 2, 2) and (5, 2, 2), a quadrupole at (6, 2, 2) and a beam pipe at (7, 2, 2), into a target station
    facing east at (8, 1, 1) to (10, 2, 3), its heart at (8, 2, 2); a chest at (11, 2, 2), before its trap port, on a
    block of industrial iron. No lamp post: the right corner is the magnet's, and one in the front corner stood before
    the bend.

    cyclotron/helium (AcceleratorScenes.helium): on a plate eleven across, a copper magnet facing north at (2, 1, 2) to
    (8, 4, 8), its heart at (5, 3, 8); on its west side, toward the camera, its cooling loop on the plate: a tank of
    water two high at (0, 1, 3) and a steel pump at (1, 1, 3) pumping east into the magnet, and a steel pump at (1, 1, 7)
    pumping west out of it into a tank at (0, 1, 7) holding what comes back warm, clear of the side port between them
    (the scene swaps the pumps for aluminium ones and the tanks' water for liquid helium and helium, and the magnet for a
    superconducting one); a lamp post in the right corner, at (0, 10).

    atom_trap/intro (AcceleratorScenes.trap): a plate five across with an empty trap standing at (1, 1, 2), a trap
    holding an atom of oganesson at (3, 1, 2), and one holding francium hanging at (1, 2, 4) from a creosote post lying
    east from the top of one standing at (0, 1, 4), three high, in the plate's right corner as the camera sees it, where
    the lamp post stands in other scenes: there its top stays in sight and clear of the scene's title. Not props, as the
    scene shows them when it comes to them.
    """
    b = {}
    G.plate(b, 15, 'plant')
    facility(b)
    G.lamp_post(b, 0, 14)
    G.save_structure('cyclotron/intro', (15, 7, 15), b)

    b = {}
    G.plate(b, 13, 'plant')
    formed(b, 'cyclotron', (0, 1, 6))
    formed(b, 'ion_injector', (3, 5, 9))
    for z, name in ((5, 'beam_pipe'), (4, 'quadrupole_magnet'), (3, 'beam_pipe')):
        beamline(b, (3, 2, z), name, 'z')
    b[(3, 2, 2)] = ('esoterra_core:bending_magnet', {'corner': 'east_south'})
    for x, name in ((4, 'beam_pipe'), (5, 'beam_pipe'), (6, 'quadrupole_magnet'), (7, 'beam_pipe')):
        beamline(b, (x, 2, 2), name, 'x')
    formed(b, 'target_station', (8, 1, 1), 'east')
    b[(11, 1, 2)] = ('create:industrial_iron_block', {})
    b[(11, 2, 2)] = ('minecraft:chest', {'facing': 'east', 'type': 'single', 'waterlogged': 'false'},
                     {'id': ('string', 'minecraft:chest')})
    G.save_structure('cyclotron/beamline', (13, 7, 13), b)

    b = {}
    G.plate(b, 11, 'plant')
    formed(b, 'cyclotron', (2, 1, 2))
    for z, facing, fluid, amount in ((3, 'east', 'minecraft:water', 12000), (7, 'west', 'esoterra_core:warm_water', 4000)):
        b[(1, 1, z)] = ('esoterra_core:steel_mechanical_pump', {'facing': facing, 'waterlogged': 'false'},
                        {'id': ('string', 'esoterra_core:steel_mechanical_pump')})
        for y in (1, 2):
            b[(0, y, z)] = ('create:fluid_tank', {'top': 'true' if y == 2 else 'false',
                                                  'bottom': 'true' if y == 1 else 'false', 'shape': 'window'},
                            G.tank_nbt((0, y, z), (0, 1, z), 1, 2, fluid, amount))
    G.lamp_post(b, 0, 10)
    G.save_structure('cyclotron/helium', (11, 5, 11), b)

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
    # the icon of a magnet wound with superconducting coils (the copper one's is named as the formed block is)
    'superconducting_cyclotron': 'Superconducting Cyclotron Magnet',
}
BLOCK_NAMES = {
    'copper_magnet_coil': 'Copper Magnet Coil', 'superconducting_magnet_coil': 'Superconducting Magnet Coil',
    'dee_chamber': 'Dee Chamber', 'rf_amplifier': 'RF Amplifier', 'ion_source': 'Ion Source',
    'target_chamber': 'Target Chamber',
    # the cyclotron's multiblocks, each its heart and the rest of its blocks
    'cyclotron': 'Cyclotron Magnet', 'cyclotron_part': 'Cyclotron Magnet', 'rf_cavity': 'RF Cavity',
    'rf_cavity_part': 'RF Cavity', 'ion_injector': 'Ion Injector', 'ion_injector_part': 'Ion Injector',
    'target_station': 'Target Station', 'target_station_part': 'Target Station',
    # what runs between and round them, each a block of its own
    'beam_pipe': 'Beam Pipe', 'quadrupole_magnet': 'Quadrupole Magnet', 'bending_magnet': 'Bending Magnet',
    'turbomolecular_pump': 'Turbomolecular Pump',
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

    # ---- the blocks the cyclotron's parts are built of
    tip('copper_magnet_coil', (
        'Sixteen wind a _cyclotron magnet_ that bends beams of _helium_ to _oxygen_. One under an _ion source_ makes '
        'an _ion injector_; two more, a _target station_\'s separator.'), 'block')
    tip('superconducting_magnet_coil', (
        'Niobium-titanium wound in a steel _cryostat_. Sixteen wind a cyclotron magnet that bends _any_ beam, up to '
        '_zinc_, and draws _nothing_ for its coils while _liquid helium_ keeps them cold.'), 'block')
    tip('dee_chamber', (
        'Two hollow copper _D_ shapes in a tank pumped to a vacuum. A voltage flipping between them flings ions round '
        'and round, faster each turn, in a widening spiral. The middle of a _cyclotron magnet_.'), 'block')
    tip('rf_amplifier', (
        'Valves making the voltage that flips the dees, millions of times a second. Behind _13 copper casings_ it '
        'makes an _RF cavity_, with its _two terminals_ on its back.'), 'block')
    tip('ion_source', (
        'A hot _tungsten filament_ strips atoms of their electrons, making the ions a cyclotron speeds up. On a '
        '_copper magnet coil_ it makes an _ion injector_.'), 'block')
    tip('target_chamber', (
        'Where the beam strikes its _target wheel_, turning under a window. On _steel casings_ between _lead_ and two '
        'copper magnet coils it makes a _target station_.'), 'block')

    # ---- the cyclotron: its magnet, and the parts standing round it
    cyc = 'cyclotron'
    tip(cyc, (
        'Seven across and four tall: _95 industrial iron_ blocks for its yoke, posts and top, _16 magnet coils_ and a _dee '
        'chamber_ in the middle. The rest of the cyclotron stands round it: an _RF cavity_ against each side, an _ion '
        'injector_ on top, a _turbomolecular pump_ on each back port and a _beamline_ from its front to a _target '
        'station_.'), 'block')
    rule(cyc, 1, 'Its coils', (
        f'Copper coils bend beams of {LIGHT}. Those of {HEAVY} are too stiff for them: those need a magnet wound with '
        '_superconducting_ coils.'))
    rule(cyc, 2, 'Copper coils', (
        'Wire its _two terminals_, on its back, across a source: the coils draw _6 kW_ while the beam runs, and warm. '
        'Pipe _water_, _cold water_ or _coolant_ through them, coming back out _warm_; left hot, they stop at _120 '
        '°C_ until they cool.'))
    rule(cyc, 3, 'Its vacuum', (
        'A _turbomolecular pump_ on each back port, turning at _256 RPM_ or faster. On the _moon_ it needs none.'))
    rule(cyc, 4, 'Atoms', (
        'Each pair of beam and target makes an atom every so many minutes of beam, caught in an _Atom Trap_ in the '
        'target station: a minute for the easiest pairs, an hour for _nihonium_.'))
    tip('superconducting_cyclotron', (
        'A cyclotron magnet wound with _superconducting magnet coils_. It bends any beam, up to _zinc_, and its coils '
        'draw _nothing_ while _liquid helium_ keeps them cold.'))
    rule('superconducting_cyclotron', 1, 'Liquid helium', (
        'Keep _100 mB_ or more in it. It boils off a mB every _5 s_, beam or no beam, and gives the helium back out to '
        'be liquefied again.'), 'item')

    rf = 'rf_cavity'
    tip(rf, (
        'A copper tank where the dees\' voltage rings, lying on its saddles against a _cyclotron magnet_\'s side port, '
        'its _RF amplifier_ at the back. A cyclotron needs one on _each side_.'), 'block')
    rule(rf, 1, 'Wired', (
        'Wire its amplifier\'s _two terminals_ across a source, either way round: it draws _1 kW_ for a light beam '
        'and _3 kW_ for a heavy one, up to _25 A_.'))

    inj = 'ion_injector'
    tip(inj, (
        'An _ion source_ on a _copper magnet coil_, standing on the middle of a _cyclotron magnet_\'s top. The coil '
        'focuses its ions down into the dees.'), 'block')
    rule(inj, 1, 'Fed', (
        'Feed it any pure form of the beam\'s element, by hand, pipe or funnel: a _nugget\'s worth_, or a _millibucket_ '
        'of a gas, makes _two minutes_ of beam.'))

    st = 'target_station'
    tip(st, (
        'Where the beam ends. Put a _coated target wheel_ and empty _Atom Traps_ into it; what the beam makes of the '
        'wheel flies past the separator magnet into a trap, and filled traps go out of its front into a _chest_, '
        '_funnel_ or _belt_.'), 'block')
    rule(st, 1, 'Its target', (
        'Pairs of beam and target make the elements past fermium, and astatine and francium; the beam wears a wheel '
        'bare in _six hours_.'))
    rule(st, 2, 'Running', 'Strongly _radioactive_ while the beam runs: stay a few blocks off.')

    # ---- the beamline and the pumps, each a block of its own
    tip('beam_pipe', (
        'Carries a cyclotron\'s beam from its magnet\'s front port to a _target station_, level all the way, up to '
        '_64 blocks_. A beam spreads: more than _4 blocks_ on end without a quadrupole and it is lost.'), 'block')
    tip('quadrupole_magnet', (
        'Four poles round a beam pipe, painted red. It squeezes a spreading beam back into a thin line: put one in a '
        'beamline at least every _4 blocks_.'), 'block')
    tip('bending_magnet', (
        'Turns a beamline round a corner, level. Placed at the end of a beamline it turns right; _sneak_ to turn left. '
        'Between two beamlines it joins them.'), 'block')
    tip('turbomolecular_pump', (
        'Spinning titanium blades knock the last air out of a cyclotron magnet\'s chamber. Put one on each of its '
        '_back ports_ and turn them at _256 RPM_ or faster.'), 'block')

    text.update({
        'esoterra_core.display_source.cyclotron_status': 'Cyclotron Status',
        'esoterra_core.goggles.cyclotron.copper': 'Copper coils: beams of helium to oxygen',
        'esoterra_core.goggles.cyclotron.superconducting': 'Superconducting coils: any beam',
        'esoterra_core.goggles.cyclotron.making': 'Making: %s, %s',
        'esoterra_core.goggles.cyclotron.next': 'Next atom in %s',
        'esoterra_core.goggles.cyclotron.status.working': 'Beam running',
        'esoterra_core.goggles.cyclotron.status.no_injector': 'No ion injector on the magnet\'s top',
        'esoterra_core.goggles.cyclotron.status.no_rf': 'Needs an RF cavity against each side',
        'esoterra_core.goggles.cyclotron.status.no_vacuum': 'No vacuum: turn a pump on each back port at 256 RPM',
        'esoterra_core.goggles.cyclotron.status.no_beamline': 'No beamline out of the magnet\'s front',
        'esoterra_core.goggles.cyclotron.status.beam_stopped': 'The beamline stops short of a target station',
        'esoterra_core.goggles.cyclotron.status.beam_unfocused': 'Beam lost: a quadrupole at least every 4 blocks',
        'esoterra_core.goggles.cyclotron.status.beam_too_long': 'Beamline longer than 64 blocks',
        'esoterra_core.goggles.cyclotron.status.no_target': 'No target: put a coated wheel in the target station',
        'esoterra_core.goggles.cyclotron.status.no_feed': 'No beam: feed the ion injector the beam\'s element',
        'esoterra_core.goggles.cyclotron.status.no_pair': 'This beam makes nothing of this target',
        'esoterra_core.goggles.cyclotron.status.no_trap': 'No empty Atom Trap in the target station',
        'esoterra_core.goggles.cyclotron.status.coils_too_weak': 'This beam is too stiff for copper coils',
        'esoterra_core.goggles.cyclotron.status.coils_warm': 'Coils warm: pipe in liquid helium',
        'esoterra_core.goggles.cyclotron.status.coils_hot': 'Coils too hot: pipe water or coolant through them',
        'esoterra_core.goggles.cyclotron.status.port_full': 'Port full: take the filled traps out',
        'esoterra_core.goggles.cyclotron.status.no_power': 'No power: wire the magnet\'s terminals',
        'esoterra_core.goggles.cyclotron.status.too_weak': 'Not enough power for the coils',
        'esoterra_core.goggles.cyclotron.status.rf_no_power': 'No power: wire each RF cavity\'s terminals',
        'esoterra_core.goggles.cyclotron.status.rf_too_weak': 'Not enough power for the RF cavities',
        'esoterra_core.goggles.cyclotron.cavities': 'RF cavities: %s of 2, drawing %s of %s',
        'esoterra_core.goggles.cyclotron.cavities_idle': 'RF cavities: %s of 2',
        'esoterra_core.goggles.cyclotron.beam': 'Beam: %s, %s of feed in',
        'esoterra_core.goggles.cyclotron.vacuum': 'Pumps at speed: %s of %s (%s RPM)',
        'esoterra_core.goggles.cyclotron.vacuum_airless': 'No pumps needed: the moon is a vacuum already',
        'esoterra_core.goggles.cyclotron.beamline': 'Beamline: %s, %s',
        'esoterra_core.goggles.cyclotron.beamline_broken': 'Beamline: stops after %s',
        'esoterra_core.goggles.cyclotron.block': '%s block',
        'esoterra_core.goggles.cyclotron.blocks': '%s blocks',
        'esoterra_core.goggles.cyclotron.quadrupole': '%s quadrupole',
        'esoterra_core.goggles.cyclotron.quadrupoles': '%s quadrupoles',
        'esoterra_core.goggles.cyclotron.wheel': 'Target: %s, %s of beam left',
        'esoterra_core.goggles.cyclotron.cold': 'Coils cold: %s mB of liquid helium (%s to stay cold)',
        'esoterra_core.goggles.cyclotron.warm': 'Coils warm: %s mB of liquid helium, %s needed',
        'esoterra_core.goggles.cyclotron.coils_temperature': 'Coils: %s °C (they stop at %s °C)',
        'esoterra_core.goggles.cyclotron.coils_hot': 'Coils: %s °C, stopped until under %s °C',
        'esoterra_core.goggles.cyclotron.jacket_dry': 'Nothing piped through the coils to cool them',
        'esoterra_core.goggles.cyclotron.power': 'Coils: %s of %s, at %s V',
        'esoterra_core.goggles.cyclotron.traps': 'Empty traps: %s; filled, waiting: %s',
        'esoterra_core.goggles.rf_cavity': 'RF Cavity',
        'esoterra_core.goggles.rf_cavity.alone': 'Not against a cyclotron magnet\'s side port',
        'esoterra_core.goggles.rf_cavity.idle': 'Idle: no beam to drive',
        'esoterra_core.goggles.rf_cavity.driving': 'Driving the dees: %s of %s, at %s V',
        'esoterra_core.goggles.rf_cavity.short': 'Short of power: %s of %s, at %s V',
        'esoterra_core.goggles.ion_injector': 'Ion Injector',
        'esoterra_core.goggles.ion_injector.empty': 'Empty: feed it the beam\'s element',
        'esoterra_core.goggles.ion_injector.alone': 'Not on a cyclotron magnet\'s top',
        'esoterra_core.goggles.target_station': 'Target Station',
        'esoterra_core.goggles.target_station.no_wheel': 'No target wheel',
        'esoterra_core.goggles.target_station.alone': 'No cyclotron\'s beamline reaches it',
        'esoterra_core.goggles.turbomolecular_pump': 'Turbomolecular Pump',
        'esoterra_core.goggles.turbomolecular_pump.airless': 'Not needed on the moon',
        'esoterra_core.goggles.turbomolecular_pump.pumping': 'Pumping a high vacuum',
        'esoterra_core.goggles.turbomolecular_pump.slow': 'Too slow: needs %s RPM',
    })

    # ---- targets
    tip('target_wheel', (
        'A titanium wheel. Coat it with an element on a _Deployer_ to make a cyclotron\'s target.'))
    for coat in COATS:
        tip(f'{coat}_target_wheel', (
            f'{"An" if coat[0] in "aeiou" else "A"} _{coat}_ target. In a cyclotron it turns under the beam, so the '
            'beam\'s heat spreads round its rim, '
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
            'A cyclotron is five multiblocks working as one. Its magnet, 95 industrial iron blocks round 16 magnet '
            'coils and a dee chamber, seven across and four tall, has an RF cavity against each side (13 copper '
            'casings and an RF amplifier), an ion injector on its top (an ion source on a copper magnet coil), a '
            'turbomolecular pump on each back port turning at 256 RPM or faster, and a beamline from its front port to '
            'a target station (a target chamber on steel casings between lead and two copper magnet coils). Each forms '
            'when its last block goes in. Wire each RF cavity, and a copper magnet, across a source; feed the ion '
            'injector the beam\'s element, and put a coated target wheel and empty Atom Traps into the target station. '
            'Copper coils bend beams of helium to oxygen, cooled by water piped through them; the heavy beams, calcium '
            'to zinc, need superconducting coils kept cold by liquid helium.'),
        'esoterra_core.jei.info.beamline': (
            'A beamline carries a cyclotron\'s beam from its magnet\'s front port to a target station\'s back, level, '
            'any way round, up to 64 blocks. A beam left to itself spreads: put a quadrupole magnet at least every 4 '
            'blocks. A bending magnet turns it round a corner: placed at a beamline\'s end it turns right, or left if '
            'you sneak, and placed between two it joins them.'),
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
