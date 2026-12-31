"""
Uranium ore and what decays out of it (0.131.0), the ninth stage of the goal of collecting every element
(design/periodic-table.md, stage 9), on the picks of cards 90 to 102 and Taran's answers (project memory,
element-goal-stage-9): uranium, radium, radon, actinium and protactinium, radiation, the Radiation Counter and the Lead
Pig.

  the ores     uraninite, pitchblende, black and heavy, deep in granite, tuff and deepslate; carnotite, a canary-yellow
               crust in the sandstone and clay beds under badlands (gen_ores, Formation)
  uranium      (cards 95, 96) uraninite taken up in sulfuric acid with a little bleach to raise its uranium to the charge
               that dissolves, giving off a breath of helium, as cleveite did for Ramsay in 1895 (a vat keeps it, a
               basin lets it go); carnotite in plain acid, with some of its vanadium. Caustic soda brings the uranium
               down out of the liquor as yellowcake, hydrogen over it in a Steel Furnace at Hot takes it to the brown
               dioxide, and hot hydrofluoric acid to green salt. Two of green salt and a magnesium ingot sealed in a
               steel can and fired Hot give a derby of the metal (the Ames process, 1942), melted and cast into ingots
  radium       (card 97) what the acid leaves of uraninite holds the radium: hot hydrochloric acid with barium chloride
               takes it into crystals of barium chloride, which recrystallising four into one, three times over, as the
               Curies did, leaves radium chloride, the barium coming back each time. In water it is a solution the
               Electrolyser takes into a mercury cathode as an amalgam (Curie and Debierne, 1910), and hydrogen over that
               in a Steel Furnace boils the mercury off and leaves a bead
  radon        (cards 98, 99) radium solution in a vat fills its top with radium's emanation (uranium/Emanation), and
               liquid nitrogen in a second vat freezes the radon out of it, a millibucket from twenty, to seal in an
               ampoule that keeps it (Taran's pick). Let loose, radon is an unseen cloud that sinks (RadonCloud); the
               still air of a cave by bare uranium ore holds its own, which nothing clears (card 93, Taran's pick)
  Ac and Pa    (card 100) what the residue's hydrochloric acid leaves is the tailings liquor, with the last traces in it:
               a bank of five separation cells finds protactinium at its first cell and actinium at its fifth, two
               millibuckets a pass. Hydrofluoric acid brings down each one's fluoride, which calcium takes to a button
               in the Thermite Crucible
  radiation    (cards 91, 102, Taran's ask) data/esoterra_core/radioactivity/esoterra_core.json, written here, says what
               every radioactive item, block and fluid gives (radiation/Radioactivity); radiation/Radiation builds it up
               in whoever is near, as a haze over their sight, and hurts them once it is full
  the counter  (card 94) thallium-doped sodium iodide pulled in the Crystal Puller, a photomultiplier tube sealed with
               caesium and antimony on its window, a germanium transistor, in a brass case: it clicks from the hotbar,
               faster the more radiation there is, its needle swinging to match, and set down gives its reading as
               redstone
  the pig      (card 92) a pot of lead holding a stack, letting out a hundredth

art_uranium.py draws the pictures (the block, the derby, the can, the bead, the buttons, the counter's parts, the
counter in its sixteen readings and the pig); gen_chem_items.py the minerals and salts; this file draws uranium's ingots
and nuggets and the haze over the screen, and writes the models, recipes, tags, loot, sounds, radioactivity, Ponder
structures and text. gen_assets.py calls run() after gen_rare_earth_uses, passing itself.
"""
import math
import os
import random
import shutil

from PIL import Image

import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

# drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['uraninite', 'carnotite', 'uranium_leach_residue', 'yellowcake', 'uranium_dioxide', 'green_salt',
         'radium_barium_chloride', 'enriched_radium_barium_chloride', 'concentrated_radium_barium_chloride',
         'radium_chloride', 'protactinium_fluoride', 'protactinium_charge', 'actinium_fluoride', 'actinium_charge',
         'sodium_iodide']
# drawn by hand (art_uranium)
HAND = ['uranium_derby', 'reduction_can', 'radium_bead', 'protactinium_button', 'actinium_button',
        'scintillation_crystal', 'photomultiplier_tube']
# nine shades, darkest first, for Create's drawing of ingots and nuggets: a darker grey than iron, with the faint olive
# of the oxide uranium tarnishes with
_DARK, _LIGHT = (0x48, 0x4A, 0x46), (0xD8, 0xDA, 0xD2)
_SPREAD = [0, .157, .327, .49, .627, .739, .83, .915, 1]
SHADES = [tuple(round(d + (l - d) * t) for d, l in zip(_DARK, _LIGHT)) for t in _SPREAD]
CREATE_SHAPED = [('uranium_ingot', 'ingot'), ('uranium_nugget', 'nugget')]
READINGS = 16
SOUNDS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'radiation_counter')
CLICKS = ['click_1', 'click_2', 'click_3']

# ---- the chemistry, in mB
LEACH = 250
# helium a batch of uraninite gives off
HELIUM = 5
# barium chloride crystals recrystallised into one, each round (card 97), and the rounds
ROUND, ROUNDS = 4, 3
# the separation bank's pass of tailings liquor, what it gives of each, and the cells between their outlets
PASS, TRACE = 250, 2
GAPS = {'protactinium': 0, 'actinium': 3}
# an element liquor's worth of a fluoride, and the hydrofluoric acid that brings it down
PER_ITEM, HF = 100, 50
# the radium solution's emanation that a millibucket of radon is frozen out of, and the liquid nitrogen it takes
EMANATION, NITROGEN = 20, 25

# ---- radiation, as radiation/Radiation.java has it: what has built up settles by half every SETTLE seconds and builds
# by the dose a second; it is full at FULL. Kept in step by hand, for the tooltips' numbers
SETTLE, FULL, GAIN = 90, 100, 1
FADE = 0.5 ** (1 / SETTLE)
# the steady dose a second that fills it in the end
FILLS = FULL * (1 - FADE) / GAIN

# what each thing gives at a block away, a dose a second: one item, one block, or a bucket of a fluid (card 91). A
# radium bead fills whoever carries it in about three minutes; uranium itself is so long-lived that a counter clicks
# by it and little more
ITEMS = {
    'esoterra_core:uraninite': 0.0008,
    'esoterra_core:carnotite': 0.0004,
    '#esoterra_core:ores/uraninite': 0.002,
    '#esoterra_core:ores/carnotite': 0.001,
    # (0.158.0) autunite, in tablets and in the crust they come off (gen_uv)
    'esoterra_core:autunite': 0.0004,
    'esoterra_core:autunite_crust': 0.0004,
    'esoterra_core:uranium_leach_residue': 0.0015,
    'esoterra_core:yellowcake': 0.0006,
    'esoterra_core:uranium_dioxide': 0.0006,
    'esoterra_core:green_salt': 0.0006,
    'esoterra_core:reduction_can': 0.0012,
    'esoterra_core:uranium_derby': 0.0012,
    '#forge:ingots/uranium': 0.0006,
    '#forge:nuggets/uranium': 0.00007,
    '#forge:storage_blocks/uranium': 0.0054,
    'esoterra_core:radium_barium_chloride': 0.006,
    'esoterra_core:enriched_radium_barium_chloride': 0.03,
    'esoterra_core:concentrated_radium_barium_chloride': 0.15,
    'esoterra_core:radium_chloride': 0.8,
    'esoterra_core:radium_bead': 1.0,
    'esoterra_core:radon_ampoule': 0.5,
    'esoterra_core:protactinium_fluoride': 0.2,
    'esoterra_core:protactinium_charge': 0.2,
    'esoterra_core:protactinium_button': 0.25,
    'esoterra_core:actinium_fluoride': 1.5,
    'esoterra_core:actinium_charge': 1.5,
    'esoterra_core:actinium_button': 2.0,
    # stage 8's thorium (gen_rare_earths), and the gas mantle's thoria (gen_rare_earth_uses)
    'esoterra_core:thorium_button': 0.0004,
    'esoterra_core:thorium_fluoride': 0.0004,
    'esoterra_core:thorium_charge': 0.0004,
    'esoterra_core:thorium_hydroxide': 0.0003,
    'esoterra_core:monazite': 0.0002,
    'esoterra_core:cracked_monazite': 0.0002,
    'esoterra_core:heavy_sand': 0.0001,
    '#esoterra_core:ores/heavy_sand': 0.0002,
    'esoterra_core:gas_mantle': 0.0002,
}
BLOCKS = {
    '#esoterra_core:ores/uraninite': 0.002,
    '#esoterra_core:ores/carnotite': 0.001,
    # the monazite in a beach's heavy sand (0.169.0): a counter clicks a few times faster over it, as on Kerala's coast
    '#esoterra_core:ores/heavy_sand': 0.0002,
    'esoterra_core:autunite_crust': 0.0004,
    '#forge:storage_blocks/uranium': 0.0054,
}
FLUIDS = {
    'esoterra_core:uranium_liquor': 0.002,
    'esoterra_core:tailings_liquor': 0.004,
    'esoterra_core:protactinium_liquor': 2.0,
    'esoterra_core:actinium_liquor': 15.0,
    'esoterra_core:radium_solution': 3.2,
    'esoterra_core:radium_amalgam': 10.0,
    'esoterra_core:radium_emanation': 25.0,
    'esoterra_core:radon': 500.0,
    'esoterra_core:molten_uranium': 0.0067,
}


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    data()
    sounds()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures

def haze():
    """
    What radiation leaves over the screen as it builds up (client/RadiationOverlay), drawn stretched over it at a
    strength that grows with how much has built up: a pale green haze, clear over the middle, thickening toward the
    edges and thickest in the corners, as powder snow's frost frames it. Its inner edge wanders, in soft lobes, so it
    reads as a haze creeping in rather than a frame.
    """
    size = 256
    rnd = random.Random(9131)
    # a few soft lobes round the edge: (angle, width, depth)
    lobes = [(rnd.uniform(0, 2 * math.pi), rnd.uniform(0.25, 0.6), rnd.uniform(-0.07, 0.07)) for _ in range(14)]
    inner, outer = (0xD2, 0xEC, 0x8A), (0x9A, 0xCC, 0x5C)
    img = Image.new('RGBA', (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            u, v = (x + 0.5) / size * 2 - 1, (y + 0.5) / size * 2 - 1
            angle = math.atan2(v, u)
            # toward the edges, the corners furthest
            e = 0.55 * max(abs(u), abs(v)) + 0.45 * math.hypot(u, v) / math.sqrt(2)
            for a, w, depth in lobes:
                da = math.atan2(math.sin(angle - a), math.cos(angle - a))
                e += depth * math.exp(-(da / w) ** 2)
            t = min(1.0, max(0.0, (e - 0.48) / 0.5))
            t = t * t * (3 - 2 * t)
            alpha = round(235 * t ** 1.4)
            colour = tuple(round(i + (o - i) * t) for i, o in zip(inner, outer))
            px[x, y] = colour + (alpha,)
    return img


def speck():
    """A speck of radiation flashing in the haze: a soft cross three pixels across, its middle bright."""
    img = Image.new('RGBA', (3, 3), (0, 0, 0, 0))
    px = img.load()
    px[1, 1] = (0xF6, 0xFF, 0xEA, 255)
    for x, y in ((0, 1), (2, 1), (1, 0), (1, 2)):
        px[x, y] = (0xE2, 0xF6, 0xC8, 130)
    return img


def textures():
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for name in DRAWN:
        item_png(gen_chem_items.texture(name), name)
    for name, shape in CREATE_SHAPED:
        item_png(G.create_item_texture(shape, SHADES), name)
    G.save_png(haze(), G.asset('textures', 'misc', 'radiation_haze.png'))
    G.save_png(speck(), G.asset('textures', 'misc', 'radiation_speck.png'))


def items():
    """Every plain item this file adds."""
    return DRAWN + HAND + [name for name, _ in CREATE_SHAPED]


# ------------------------------------------------------------------------------------------------ models

# a part drawn facing north, turned to face each side
TURN = {'north': {}, 'south': {'y': 180}, 'east': {'y': 90}, 'west': {'y': 270}}


def face(tex, uv, cull=None):
    f = {'texture': tex, 'uv': uv}
    if cull:
        f['cullface'] = cull
    return f


def counter_model(reading):
    """
    A Radiation Counter facing north (RadiationCounterBlock): a brass case twelve pixels across, eight high and six
    deep, its dial in its face, a handle across its top.
    """
    side, top, dial, handle = '#side', '#top', '#dial', '#handle'
    case = {'from': [2, 0, 5], 'to': [14, 8, 11], 'faces': {
        'north': face(dial, [2, 8, 14, 16]), 'south': face(side, [2, 8, 14, 16]),
        'west': face(side, [5, 8, 11, 16]), 'east': face(side, [5, 8, 11, 16]),
        'up': face(top, [2, 5, 14, 11]), 'down': face(side, [2, 0, 14, 6], 'down')}}

    def bar(frm, to):
        x0, y0, z0 = frm
        x1, y1, z1 = to
        return {'from': list(frm), 'to': list(to), 'faces': {
            'north': face(handle, [16 - x1, 16 - y1, 16 - x0, 16 - y0]), 'south': face(handle, [x0, 16 - y1, x1, 16 - y0]),
            'west': face(handle, [z0, 16 - y1, z1, 16 - y0]), 'east': face(handle, [16 - z1, 16 - y1, 16 - z0, 16 - y0]),
            'up': face(handle, [x0, z0, x1, z1]), 'down': face(handle, [x0, 16 - z1, x1, 16 - z0])}}

    return {'parent': 'minecraft:block/block',
            'textures': {'side': 'esoterra_core:block/radiation_counter_side',
                         'top': 'esoterra_core:block/radiation_counter_top',
                         'dial': f'esoterra_core:block/radiation_counter_dial_{reading}',
                         'handle': 'esoterra_core:block/radiation_counter_handle',
                         'particle': 'esoterra_core:block/radiation_counter_side'},
            'elements': [case, bar([4, 8, 7.5], [5, 9.5, 8.5]), bar([11, 8, 7.5], [12, 9.5, 8.5]),
                         bar([4, 9.5, 7.5], [12, 10.5, 8.5])]}


def pig_model():
    """
    A Lead Pig (LeadPigBlock), cast as the game's pig since 0.152.0 and drawn facing north: four legs, a body eight
    pixels wide and nine long whose back is the lid, with the knob on it, and a head with a snout. Each face takes its
    texture's pixels where the game's own UVs would (art_uranium lays the drawings out to match), but for the few that
    name their rows.
    """
    def uv(d, f, t):
        (x0, y0, z0), (x1, y1, z1) = f, t
        return {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
                'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0],
                'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}[d]

    def part(f, t, faces):
        """faces: direction -> texture, or (texture, uv)."""
        out = {}
        for d, tex in faces.items():
            tex, u = tex if isinstance(tex, tuple) else (tex, uv(d, f, t))
            out[d] = face(tex, u, 'down' if d == 'down' and f[1] == 0 else None)
        return {'from': list(f), 'to': list(t), 'faces': out}

    sides = ('north', 'south', 'west', 'east')
    legs = [part((x, 0, z), (x + 2, 3, z + 2), dict({d: '#body' for d in sides}, down='#bottom'))
            for x in (5, 9) for z in (7, 12)]
    body = part((4, 3, 6), (12, 8, 15), dict({d: '#body' for d in sides}, down='#bottom'))
    lid = part((4, 8, 6), (12, 10, 15), dict(
        {d: ('#lid', [0, 4, 9 if d in ('west', 'east') else 8, 6]) for d in sides}, up='#lid'))
    knob = part((7, 10, 9), (9, 11, 11), dict({d: ('#lid', [7, 0, 9, 1]) for d in sides}, up=('#lid', [7, 2, 9, 4])))
    head = part((5, 4, 2), (11, 10, 6), {'north': '#head', 'west': ('#head', [0, 6, 4, 12]),
                                          'east': ('#head', [0, 6, 4, 12]), 'up': '#head',
                                          'down': ('#bottom', [5, 2, 11, 6])})
    snout = part((6, 5, 1), (10, 8, 2), {'north': '#snout', 'west': '#snout', 'east': '#snout', 'up': '#snout',
                                          'down': '#snout'})
    return {'parent': 'minecraft:block/block',
            'textures': {'body': 'esoterra_core:block/lead_pig_body', 'lid': 'esoterra_core:block/lead_pig_lid',
                         'head': 'esoterra_core:block/lead_pig_head', 'snout': 'esoterra_core:block/lead_pig_snout',
                         'bottom': 'esoterra_core:block/lead_pig_bottom',
                         'particle': 'esoterra_core:block/lead_pig_body'},
            'elements': legs + [body, lid, knob, head, snout]}


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    D.model('uranium_block', {'parent': 'minecraft:block/cube_all',
                              'textures': {'all': 'esoterra_core:block/uranium_block'}})
    D.states('uranium_block', {'variants': {'': {'model': 'esoterra_core:block/uranium_block'}}})
    D.item_model('uranium_block', {'parent': 'esoterra_core:block/uranium_block'})

    # the counter: a model for each reading, turned to face each way; in hand or a slot, a picture of it whose needle
    # stands where the player's reading puts it (RadiationClient's esoterra_core:reading, 0 to 1)
    for r in range(READINGS):
        D.model(f'radiation_counter_{r}', counter_model(r))
        if r:
            D.item_model(f'radiation_counter_{r}', {'parent': 'minecraft:item/generated',
                                                     'textures': {'layer0': f'esoterra_core:item/radiation_counter_{r}'}})
    D.states('radiation_counter', {'variants': {
        f'facing={facing},reading={r}': dict(model=f'esoterra_core:block/radiation_counter_{r}', **turn)
        for facing, turn in TURN.items() for r in range(READINGS)}})
    D.item_model('radiation_counter', {
        'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/radiation_counter_0'},
        'overrides': [{'predicate': {'esoterra_core:reading': round((r - 0.5) / (READINGS - 1), 4)},
                       'model': f'esoterra_core:item/radiation_counter_{r}'} for r in range(1, READINGS)]})

    D.model('lead_pig', pig_model())
    # turned to face the player who set it down, its snout toward them
    D.states('lead_pig', {'variants': {f'facing={facing}': dict(model='esoterra_core:block/lead_pig', **turn)
                                       for facing, turn in TURN.items()}})
    D.item_model('lead_pig', {'parent': 'esoterra_core:block/lead_pig'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    for name in ('uranium_block', 'radiation_counter'):
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))
    # a Lead Pig comes away whole, with what it holds (LeadPigBlockEntity's Item)
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'lead_pig.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': 'esoterra_core:lead_pig', 'functions': [{
                       'function': 'minecraft:copy_nbt', 'source': 'block_entity',
                       'ops': [{'source': 'Item', 'target': 'BlockEntityTag.Item', 'op': 'replace'}]}]}]}],
        'random_sequence': 'esoterra_core:blocks/lead_pig'})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    D.add_tag('forge', 'items', 'ingots/uranium', m(['uranium_ingot']))
    D.add_tag('forge', 'items', 'nuggets/uranium', m(['uranium_nugget']))
    D.add_tag('forge', 'items', 'ingots', m(['uranium_ingot']))
    D.add_tag('forge', 'items', 'nuggets', m(['uranium_nugget']))
    for kind in ('items', 'blocks'):
        D.add_tag('forge', kind, 'storage_blocks/uranium', m(['uranium_block']))
        D.add_tag('forge', kind, 'storage_blocks', m(['uranium_block']))
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', m(['uranium_block', 'radiation_counter', 'lead_pig']))
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', m(['uranium_block']))
    # the ores whose radon seeps into still cave air beside them (Radiation.SEEPS_RADON, card 93)
    D.add_tag('esoterra_core', 'blocks', 'seeps_radon', ['#esoterra_core:ores/uraninite', '#esoterra_core:ores/carnotite'])
    # lead, which stops all but a fiftieth of what passes through it (Radiation.LEAD, card 91)
    D.add_tag('esoterra_core', 'blocks', 'lead_shielding', ['#forge:storage_blocks/lead', 'esoterra_core:lead_pig'])
    D.add_tag('minecraft', 'damage_type', 'bypasses_armor', ['esoterra_core:radiation'])


def data():
    G.write_json(G.data('esoterra_core', 'radioactivity', 'esoterra_core.json'),
                 {'items': ITEMS, 'blocks': BLOCKS, 'fluids': FLUIDS})
    # radiation hurts once it has built up full, through any armour (Radiation.damage)
    G.write_json(G.data('esoterra_core', 'damage_type', 'radiation.json'),
                 {'message_id': 'esoterra_core.radiation', 'scaling': 'never', 'exhaustion': 0.0})


def sounds():
    out = G.asset('sounds', 'radiation_counter')
    os.makedirs(out, exist_ok=True)
    for name in CLICKS:
        shutil.copyfile(os.path.join(SOUNDS, name + '.ogg'), os.path.join(out, name + '.ogg'))
    D.merge_json(G.asset('sounds.json'), lambda obj: obj.update({'radiation_counter.click': {
        'sounds': [{'name': f'esoterra_core:radiation_counter/{name}'} for name in CLICKS],
        'subtitle': 'subtitles.esoterra_core.radiation_counter.click'}}))


def recipes():
    item = G.item
    tag = lambda name: {'tag': name}
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    shapeless = lambda name, ingredients, result: G.recipe(f'crafting/{name}', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ingredients, 'result': result})

    # ---- uranium (cards 95, 96). Uraninite in sulfuric acid, a little bleach raising U4+ to the uranyl ion that
    # dissolves (UO2 + 2 H+ + ClO- -> UO2^2+ + Cl- + H2O), giving off the helium its decay has left in it; carnotite's
    # uranium is already uranyl, and its vanadium comes out with it
    mixing('uranium_liquor', [G.mineral('uraninite'), fluid('sulfuric_acid', LEACH), fluid('bleach', 50)],
           [fluid('uranium_liquor', LEACH), {'item': 'esoterra_core:uranium_leach_residue', 'chance': 0.5},
            fluid('helium', HELIUM)])
    mixing('uranium_liquor_from_carnotite', [item('esoterra_core:carnotite'), fluid('sulfuric_acid', LEACH)],
           [fluid('uranium_liquor', LEACH // 2), {'item': 'esoterra_core:vanadium_oxide', 'chance': 0.25}])
    # caustic soda brings it down as sodium diuranate, yellowcake (2 UO2SO4 + 6 NaOH -> Na2U2O7 + 2 Na2SO4 + 3 H2O)
    mixing('yellowcake', [fluid('uranium_liquor', LEACH), fluid('caustic_soda', 100)],
           [item('esoterra_core:yellowcake')])
    # hydrogen over it at Hot takes it to the dioxide; hot hydrofluoric acid to the tetrafluoride, green salt
    G.recipe('steel_furnace/uranium_dioxide', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 100, 'catalyst_lasts': 100,
        'ingredients': [item('esoterra_core:yellowcake'), fluid('hydrogen', 100)],
        'results': [item('esoterra_core:uranium_dioxide'), water(100)]})
    mixing('green_salt', [item('esoterra_core:uranium_dioxide'), fluid('hydrofluoric_acid', 100)],
           [item('esoterra_core:green_salt')], heat='heated')
    # the Ames process: green salt and magnesium sealed in a steel can and fired (UF4 + 2 Mg -> U + 2 MgF2), the metal
    # running together under the slag as a derby, melted and cast
    shapeless('reduction_can', [tag('forge:plates/steel'), item('esoterra_core:green_salt'),
                                item('esoterra_core:green_salt'), tag('forge:ingots/magnesium')],
              item('esoterra_core:reduction_can'))
    G.firing('uranium_derby', item('esoterra_core:reduction_can'), 'esoterra_core:uranium_derby', 'hot', 400)
    G.melting('uranium_derby', item('esoterra_core:uranium_derby'), 'uranium', 180)
    G.recipe('uranium_block', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
        'key': {'I': tag('forge:ingots/uranium')}, 'result': item('esoterra_core:uranium_block')})
    G.recipe('uranium_ingot_from_block', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('esoterra_core:uranium_block')], 'result': item('esoterra_core:uranium_ingot', 9)})
    G.recipe('uranium_ingot_from_nuggets', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
        'key': {'N': tag('forge:nuggets/uranium')}, 'result': item('esoterra_core:uranium_ingot')})
    G.recipe('uranium_nugget', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [tag('forge:ingots/uranium')],
        'result': item('esoterra_core:uranium_nugget', 9)})

    # ---- radium (card 97): the residue in hot hydrochloric acid with barium chloride, the radium crystallising out
    # with the barium; what is left is the tailings liquor. Each round dissolves four in hot water and lets one
    # crystallise, with all the radium, the barium chloride of the other three coming back
    mixing('radium_barium_chloride', [item('esoterra_core:uranium_leach_residue'),
                                      item('esoterra_core:barium_chloride'), fluid('hydrochloric_acid', LEACH)],
           [item('esoterra_core:radium_barium_chloride'), fluid('tailings_liquor', LEACH)], heat='heated')
    stages = ['radium_barium_chloride', 'enriched_radium_barium_chloride', 'concentrated_radium_barium_chloride',
              'radium_chloride']
    assert len(stages) == ROUNDS + 1
    for crude, finer in zip(stages, stages[1:]):
        mixing(finer, [item(f'esoterra_core:{crude}')] * ROUND + [water(LEACH)],
               [item(f'esoterra_core:{finer}'), item('esoterra_core:barium_chloride', ROUND - 1)], heat='heated')
    # in water, a solution; the Electrolyser takes its radium into a mercury cathode (Curie and Debierne, 1910), and
    # hydrogen over the amalgam at Hot boils the mercury away
    mixing('radium_solution', [item('esoterra_core:radium_chloride'), water(LEACH)], [fluid('radium_solution', LEACH)])
    G.recipe('electrolysis/radium_amalgam', {
        'type': 'esoterra_core:electrolysis', 'charge': 400,
        'ingredients': [fluid('radium_solution', LEACH), fluid('mercury', 100)],
        'results': [fluid('radium_amalgam', 100), fluid('chlorine', 50)]})
    G.recipe('steel_furnace/radium_bead', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 200,
        'ingredients': [fluid('radium_amalgam', 100), fluid('hydrogen', 50)],
        'results': [item('esoterra_core:radium_bead'), fluid('mercury_vapour', 100)]})

    # ---- radon (card 98): liquid nitrogen freezes the radon out of the emanation a vat of radium solution gives
    G.recipe('settling/radon', {
        'type': 'esoterra_core:settling', 'processingTime': 100,
        'ingredients': [fluid('radium_emanation', EMANATION), fluid('liquid_nitrogen', NITROGEN)],
        'results': [fluid('radon', 1)]})

    # ---- actinium and protactinium (card 100): the bank finds their traces in the tailings liquor; their fluorides,
    # with calcium, light in the Thermite Crucible (4 PaF4... as 2 AcF3 + 3 Ca -> 2 Ac + 3 CaF2)
    order = sorted(GAPS, key=lambda e: GAPS[e])
    G.recipe('separating/tailings_liquor', {
        'type': 'esoterra_core:separating', 'ingredients': [fluid('tailings_liquor', PASS)],
        'results': [fluid(f'{e}_liquor', TRACE) for e in order], 'gaps': [GAPS[e] for e in order]})
    for e in order:
        mixing(f'{e}_fluoride', [fluid(f'{e}_liquor', PER_ITEM), fluid('hydrofluoric_acid', HF)],
               [item(f'esoterra_core:{e}_fluoride')])
        shapeless(f'{e}_charge', [item(f'esoterra_core:{e}_fluoride')] + [tag('forge:nuggets/calcium')] * 3,
                  item(f'esoterra_core:{e}_charge'))
        G.recipe(f'thermite/{e}', {
            'type': 'esoterra_core:thermite', 'processingTime': 100,
            'ingredients': [item(f'esoterra_core:{e}_charge')],
            'results': [item(f'esoterra_core:{e}_button'), item('esoterra_core:fluorite')]})

    # ---- the counter (card 94): sodium iodide from iodine, iron and soda ash (Fe + I2 -> FeI2, then with Na2CO3 ->
    # 2 NaI + FeCO3, the iron carbonate breaking down hot), pulled in argon from a quartz crucible with a trace of
    # thallium; the photomultiplier tube's window sensitised with antimony and caesium, its dynodes nickel
    mixing('sodium_iodide', [item('esoterra_core:iodine'), tag('forge:nuggets/iron'), item('esoterra_core:soda_ash'),
                             water(100)],
           [item('esoterra_core:sodium_iodide'), fluid('carbon_dioxide', 25)], heat='heated')
    G.recipe('crystal_pulling/scintillation_crystal', {
        'type': 'esoterra_core:crystal_pulling', 'heat': 'hot', 'max_speed': 16, 'processingTime': 1200,
        'ingredients': [item('esoterra_core:sodium_iodide'), item('esoterra_core:sodium_iodide'),
                        item('esoterra_core:thallium_nugget'), item('esoterra_core:quartz_crucible'),
                        fluid('argon', 250)],
        'results': [item('esoterra_core:scintillation_crystal'),
                    {'item': 'esoterra_core:quartz_crucible', 'chance': 0.8}]})
    import gen_vacuum as V
    G.recipe('vacuum_sealing/photomultiplier_tube', {
        'type': 'esoterra_core:vacuum_sealing',
        'ingredients': [item('minecraft:glass_pane'), item('minecraft:glass_pane'),
                        item('esoterra_core:antimony_nugget'), tag('forge:plates/nickel'), tag('forge:wires/iron'),
                        fluid('caesium_vapour', 10)],
        'results': [item('esoterra_core:photomultiplier_tube')], 'min_speed': V.TUBE, 'heat': 'hot',
        'processingTime': V.SEAL_TICKS})
    G.recipe('crafting/radiation_counter', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SDS', 'CPT', 'SSS'],
        'key': {'S': tag('forge:plates/brass'), 'D': item('minecraft:glass_pane'),
                'C': item('esoterra_core:scintillation_crystal'), 'P': item('esoterra_core:photomultiplier_tube'),
                'T': item('esoterra_core:germanium_npn_transistor')},
        'result': item('esoterra_core:radiation_counter')})
    # the pig (card 92): a pot cast of lead, a sheet of it for the lid
    G.recipe('crafting/lead_pig', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'I I', 'III'],
        'key': {'S': tag('forge:plates/lead'), 'I': tag('forge:ingots/lead')},
        'result': item('esoterra_core:lead_pig')})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    radiation_counter/intro (RadiationScenes.intro): on a plate five across, a Radiation Counter at (2,1,1) facing
    north, toward the viewer's right, a redstone lamp east of it at (3,1,1) that its signal lights; a depot at (2,1,4) for the scene to
    set a radium bead on, and a block of lead at (2,1,3) between them that the scene shows only when it says so; and a
    Lead Pig at (0,1,3). The scene sets the counter's reading itself, as a Ponder level reads no radiation.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 1)] = ('esoterra_core:radiation_counter', {'facing': 'north', 'reading': '0'},
                    {'id': ('string', 'esoterra_core:radiation_counter')})
    b[(3, 1, 1)] = ('minecraft:redstone_lamp', {'lit': 'false'})
    b[(2, 1, 4)] = ('create:depot', {})
    b[(2, 1, 3)] = ('esoterra_core:lead_block', {})
    b[(0, 1, 3)] = ('esoterra_core:lead_pig', {'facing': 'east'}, {'id': ('string', 'esoterra_core:lead_pig')})
    G.lamp_post(b, 4, 4)
    G.save_structure('radiation_counter/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

NAMES = {
    'uraninite': 'Uraninite', 'carnotite': 'Carnotite', 'uranium_leach_residue': 'Uranium Leach Residue',
    'yellowcake': 'Yellowcake', 'uranium_dioxide': 'Uranium Dioxide', 'green_salt': 'Green Salt',
    'reduction_can': 'Reduction Can', 'uranium_derby': 'Uranium Derby', 'uranium_ingot': 'Uranium Ingot',
    'uranium_nugget': 'Uranium Nugget', 'radium_barium_chloride': 'Radium-Barium Chloride',
    'enriched_radium_barium_chloride': 'Enriched Radium-Barium Chloride',
    'concentrated_radium_barium_chloride': 'Concentrated Radium-Barium Chloride', 'radium_chloride': 'Radium Chloride',
    'radium_bead': 'Radium Bead', 'protactinium_fluoride': 'Protactinium Fluoride',
    'protactinium_charge': 'Protactinium Charge', 'protactinium_button': 'Protactinium Button',
    'actinium_fluoride': 'Actinium Fluoride', 'actinium_charge': 'Actinium Charge', 'actinium_button': 'Actinium Button',
    'sodium_iodide': 'Sodium Iodide', 'scintillation_crystal': 'Scintillation Crystal',
    'photomultiplier_tube': 'Photomultiplier Tube',
}


def fills_in(activity):
    """Seconds one thing of {@code activity} carried takes to fill whoever carries it, or None if it never does."""
    if activity <= FILLS:
        return None
    most = activity * GAIN / (1 - FADE)
    return math.log(1 - FULL / most) / math.log(FADE)


def how_radioactive(activity, stack=64):
    """
    The tooltip's line for something radioactive, by what one gives carried: how long it takes to fill its carrier, or
    how many of them would, or that a counter hears it and no pocketful could hurt. {@code stack}: how many stack
    together (a bucket, one).
    """
    seconds = fills_in(activity)
    if seconds is not None:
        if seconds < 50:
            when = f'about {max(2, round(seconds)) if seconds < 10 else 5 * round(seconds / 5)} seconds'
        elif seconds < 90:
            when = 'about a minute'
        else:
            when = f'about {round(seconds / 60)} minutes'
        return f'_Strongly_. Carried, it fills you with radiation in {when}: keep it in a _Lead Pig_.'
    many = math.ceil(FILLS / activity)
    if many <= stack:
        return f'_{many}_ of them carried would fill you with radiation in the end: keep them in a _Lead Pig_.'
    # the inventory's 36 slots: more than they hold could never be carried
    if stack == 1 and many <= 36:
        return (f'Weakly: a _Radiation Counter_ clicks fast by it, and _{many}_ of them carried would fill you with '
                'radiation in the end.')
    stacks = math.ceil(FILLS / (stack * activity))
    if stack > 1 and stacks <= 36:
        return (f'Weakly: a _Radiation Counter_ clicks fast by it, and _{stacks} stacks_ carried would fill you with '
                'radiation in the end.')
    return 'Barely: a _Radiation Counter_ hears it, but no pocketful could hurt you.'


def lang():
    text = {'block.esoterra_core.uranium_block': 'Block of Uranium',
            'block.esoterra_core.radiation_counter': 'Radiation Counter',
            'block.esoterra_core.lead_pig': 'Lead Pig',
            'block.esoterra_core.lead_pig.holds': 'Holds %s × %s',
            'subtitles.esoterra_core.radiation_counter.click': 'Radiation Counter clicks',
            'death.attack.esoterra_core.radiation': '%1$s took a lethal dose of radiation',
            'death.attack.esoterra_core.radiation.player': '%1$s took a lethal dose of radiation while fighting %2$s'}
    for name, shown in NAMES.items():
        text[f'item.esoterra_core.{name}'] = shown

    tip = lambda name, line, kind='item': text.__setitem__(f'{kind}.esoterra_core.{name}.tooltip.summary', line)
    tip('uraninite', (
        'Pitchblende: black, heavy and pitchy, the ore the Curies found radium and polonium in. Take it up in '
        '_sulfuric acid_ with a little _bleach_, in a vat to keep the _helium_ it gives off.'))
    tip('carnotite', (
        'A canary-yellow crust of uranium and vanadium, the ore America\'s radium came from before 1923. It goes into '
        '_sulfuric acid_ easily.'))
    tip('uranium_leach_residue', (
        'What the acid leaves of uraninite, with the radium in it, and the last of the actinium and protactinium. Stir '
        'it into hot _hydrochloric acid_ with _barium chloride_.'))
    tip('yellowcake', (
        'What _caustic soda_ brings down out of uranium liquor: the form uranium is sold in. A _Steel Furnace_ takes '
        'it to the dioxide with _hydrogen_ at _Hot_.'))
    tip('uranium_dioxide', 'Stir it into hot _hydrofluoric acid_ for _green salt_.')
    tip('green_salt', (
        'Uranium tetrafluoride. Seal two in a _steel can_ with a _magnesium ingot_ and fire it.'))
    tip('reduction_can', (
        'Fire it _Hot_: the magnesium takes the fluorine, and the uranium runs together at the bottom as a derby. In '
        '1942 a college in Iowa made two tons of uranium this way, for the first nuclear reactor.'))
    tip('uranium_derby', 'Melt it in a crucible and cast it.')
    tip('uranium_ingot', (
        'Uranium is so long-lived that half of it is still here after four and a half billion years, the age of the '
        'Earth, so a counter hears it and little more.'))
    tip('radium_barium_chloride', (
        'Barium chloride crystals with the radium in them, a trace in a great deal. Dissolve _four_ in hot water and '
        'one crystallises out, with all the radium: _three_ rounds leave radium chloride, as the Curies did it by '
        'hand.'))
    tip('enriched_radium_barium_chloride', 'Four of them, recrystallised, make one with all their radium.')
    tip('concentrated_radium_barium_chloride', 'Four of them, recrystallised, make radium chloride.')
    tip('radium_chloride', (
        'Colourless, and glowing a faint blue in the dark. In water it is _radium solution_: in a vat it gives off '
        'radon, and an _Electrolyser_ with _mercury_ in the basin takes its radium out.'))
    tip('radium_bead', (
        'Radium, white as it comes out of the mercury, blackening in the air. The Curies found it in 1898; in 1921, '
        'American women raised $100,000 to give Marie Curie a single gram.'))
    for e in ('protactinium', 'actinium'):
        tip(f'{e}_fluoride', 'Shapeless craft it with three _calcium nuggets_ for a charge.')
        tip(f'{e}_charge', 'Light it in a _Thermite Crucible_: calcium takes the fluorine, and the metal sinks.')
    tip('protactinium_button', (
        'Its name means before actinium, which it decays into. A tonne of uraninite holds about a third of a gram.'))
    tip('actinium_button', (
        'So radioactive that it glows a pale blue in the dark, the air round it lit by its rays. A tonne of uraninite '
        'holds about a fifth of a milligram.'))
    tip('sodium_iodide', (
        'Pull it in a _Crystal Puller_ with a _thallium nugget_ for a crystal that flashes when radiation strikes it.'))
    tip('scintillation_crystal', (
        'Sodium iodide with a trace of thallium: each ray that strikes it makes a flash too faint to see.'))
    tip('photomultiplier_tube', (
        'Turns a flash too faint to see into a pulse of current, by knocking electrons off one plate onto the next, '
        'many more at each.'))
    tip('radiation_counter', (
        'Clicks from your _hotbar_ or _off hand_, faster the more radiation where you stand, its needle swinging to '
        'match. Past about _770_ clicks a second, where the dial turns red, radiation _builds up_ in whoever stays.'), 'block')
    text['block.esoterra_core.radiation_counter.tooltip.condition1'] = 'Set down'
    text['block.esoterra_core.radiation_counter.tooltip.behaviour1'] = (
        'It reads where it stands once a second, and gives its reading as _redstone_ out of every side, _0_ to _15_.')
    tip('lead_pig', (
        'A thick pot of lead. It holds one _stack_ and lets out a _hundredth_ of its radiation, standing or carried, '
        'and comes away whole with what it holds. Use it with something in hand to put it in, with an empty hand to '
        'take it out.'), 'block')
    tip('uranium_block', 'Nine uranium ingots.', 'block')
    # how strongly each thing of this mod is radioactive, carried: a condition of its tooltip's, the one already saying
    # so if it has one, else the first free (merged in below, where the rest of the text is known)
    radioactive = {}
    for name, activity in ITEMS.items():
        if not name.startswith('#'):
            radioactive[f'{"block" if name in BLOCKS else "item"}.{name.replace(":", ".")}'] = activity
    radioactive['item.esoterra_core.uranium_ingot'] = ITEMS['#forge:ingots/uranium']
    radioactive['item.esoterra_core.uranium_nugget'] = ITEMS['#forge:nuggets/uranium']
    radioactive['block.esoterra_core.uranium_block'] = ITEMS['#forge:storage_blocks/uranium']
    # a bucket of a radioactive liquid gives a bucket's worth (FLUIDS); buckets stack to one. Molten uranium's bucket,
    # like every molten metal's, has no tooltip to put it in
    buckets = {f'item.esoterra_core.{name.split(":")[1]}_bucket': activity for name, activity in FLUIDS.items()
               if name.split(':')[1] in ('uranium_liquor', 'tailings_liquor', 'protactinium_liquor', 'actinium_liquor',
                                         'radium_solution', 'radium_amalgam')}
    for liquor, line in (
            ('uranium_liquor', 'Stir in _caustic soda_ to bring down _yellowcake_.'),
            ('tailings_liquor', 'A bank of _5_ separation cells finds its traces of _protactinium_ and _actinium_.'),
            ('radium_solution', (
                'In a _vat_ it fills the vat\'s top with _radium emanation_, which liquid nitrogen in a second vat '
                'freezes radon out of. An _Electrolyser_ takes its radium into _mercury_.')),
            ('radium_amalgam', 'Run it with _hydrogen_ through a _Steel Furnace_ at _Hot_ to boil the mercury off.'),
            ('protactinium_liquor', 'Stir in _hydrofluoric acid_ to bring down _protactinium fluoride_.'),
            ('actinium_liquor', 'Stir in _hydrofluoric acid_ to bring down _actinium fluoride_.')):
        text[f'item.esoterra_core.{liquor}_bucket.tooltip.summary'] = line

    text.update({
        'esoterra_core.jei.info.radiation': (
            'Radioactive things give off radiation that builds up in whoever is near, slowly, as a green haze over '
            'their sight, and settles again by half every minute and a half. Once it is full it hurts, through any '
            'armour. What you carry counts in full; anything else falls off fast with distance, and every block '
            'between cuts it: lead to a fiftieth, water to a quarter, stone, brick and metal by half, earth and wood '
            'by a fifth. A Radiation Counter in the hotbar tells you how much there is.'),
        'esoterra_core.jei.info.cave_radon': (
            'Radon, a radioactive gas, seeps out of uraninite and carnotite into the still air of the caves round '
            'them: anywhere out of the sky within four blocks of the bare ore, you breathe it in. Nothing clears it. '
            'Mine the ore out, or wall it off.'),
        'esoterra_core.jei.info.radium_solution': (
            'Radium solution left in a vat fills the vat\'s top with radium emanation, a third of a millibucket a '
            'second for each bucket of solution, up to a tenth of a bucket. Pipe the emanation off into a second vat of '
            'liquid nitrogen, which freezes radon out of it: a millibucket from every twenty. The vat keeps the '
            'solution: no pipe draws it out.'),
    })

    def merge(obj):
        obj.update(text)
        for table, stack in ((radioactive, 64), (buckets, 1)):
            for key, activity in table.items():
                n = 1
                while obj.get(f'{key}.tooltip.condition{n}') not in (None, 'Radioactive'):
                    n += 1
                obj[f'{key}.tooltip.condition{n}'] = 'Radioactive'
                obj[f'{key}.tooltip.behaviour{n}'] = how_radioactive(activity, stack)

    D.merge_json(G.asset('lang', 'en_us.json'), merge)
