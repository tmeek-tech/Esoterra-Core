"""
The pegmatites (0.128.0), the seventh stage of the goal of collecting every element (design/periodic-table.md, stage 7),
on the picks of cards 61 to 69 (project memory, element-goal-stage-7): lithium, rubidium and caesium, which gather in
the last of a granite's melt, and the battery card 6's table has lithium for.

  pegmatite   the coarsest granite, in steep dikes under hills, mountains and taiga (ores/Formation PEGMATITE), a
              building stone with granite's set of shapes (card 61). Spodumene grows all through a dike, lilac
              lepidolite along its walls and pollucite at its heart
  lithium     spodumene fired Searing (its crystals open up, so acid can take them), leached in sulfuric acid in a
              heated basin into lithium liquor; soda ash brings lithium carbonate down out of it, hydrochloric acid
              turns that to the chloride, melted Hot and split by the Electrolyser, as lithium is made. Ingots, nuggets
              and blocks (card 62) that fizz away in water (card 63; LithiumItem, LithiumBlock, LithiumFizz)
  rubidium    lepidolite leached in sulfuric acid in a heated basin; its liquor settles out a mixed alum of potassium
              and rubidium, leaving lithium liquor, which goes on as spodumene's does. The mixed alum, dissolved and
              settled again, parts into rubidium alum and potash alum, which fires Searing to alumina. Slaked lime takes
              rubidium alum to its hydroxide (leaving aluminium hydroxide), hydrochloric acid that to the chloride, and
              molten calcium in a Steel Furnace at Searing takes the chlorine and boils the rubidium off as vapour, for
              a steel condenser to catch
  caesium     the same from pollucite, its alum the least soluble of all and settling out of the liquor at once. Both
              metals are sealed in glass by the Pressurizer (card 62): poured out, they burn in air, and in water
              rubidium bangs and caesium blasts (card 63; fluids/AlkaliMetalBlock)

  battery     (cards 64 to 68) the real cell: lithium cobalt oxide (lithium carbonate fired Searing with cobalt oxide)
              pressed onto aluminium, petroleum coke onto copper, polyethylene film between, wound into a jelly roll by
              the Coil Winder, canned in aluminium and filled with lithium hexafluorophosphate in ethylene carbonate.
              The salt is lithium fluoride (the carbonate in hydrofluoric acid) taking up phosphorus pentafluoride,
              which red phosphorus gives burning in fluorine in a Pressurizer, the one vessel here that holds fluorine
              and takes a solid; the solvent is ethylene oxide (ethylene and oxygen over silver in a Steel Furnace at
              Warm) taking up carbon dioxide in a vat. Six cells in an aluminium casing make a Lithium Battery
              (pegmatites/LithiumBatteryBlock), eight times Power Grid's Battery, which turns a charge past full into
              heat and runs away burning from 150 °C, leaving a burnt shell whose cobalt crushing gets back

This file writes their models, recipes, tags, loot, Ponder structure and text, and draws the battery's faces, its burnt
shell and the coated sheets; the stone, block, ampoules and cell parts are art_pegmatites.py's, the minerals, salts and
powders gen_chem_items.py's, the rock and its ores gen_ores', the liquors and gases gen_fluids', molten lithium
gen_molten's. gen_assets.py calls run() after gen_hard_metals, passing itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

# nine shades, darkest first, for Create's drawing of ingots and nuggets: lithium a soft silver, faintly warm, duller
# than aluminium, as it tarnishes grey in air
SHADES = {
    'lithium': [(0x5A, 0x5A, 0x57), (0x72, 0x72, 0x6E), (0x8C, 0x8C, 0x87), (0xA5, 0xA5, 0xA0), (0xBA, 0xBA, 0xB5),
                (0xCB, 0xCB, 0xC6), (0xD9, 0xD9, 0xD4), (0xE6, 0xE6, 0xE2), (0xF3, 0xF3, 0xF0)],
}
CREATE_SHAPED = [('lithium_ingot', 'lithium', 'ingot'), ('lithium_nugget', 'lithium', 'nugget')]
# the minerals, salts and powders, drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['spodumene', 'lepidolite', 'pollucite', 'roasted_spodumene', 'lithium_carbonate', 'lithium_chloride',
         'mixed_alum', 'potash_alum', 'rubidium_alum', 'caesium_alum', 'rubidium_chloride', 'caesium_chloride',
         'lithium_cobalt_blend', 'lithium_cobalt_oxide', 'lithium_fluoride', 'lithium_hexafluorophosphate']
# drawn by hand (art_pegmatites)
HAND = ['rubidium_ampoule', 'caesium_ampoule', 'jelly_roll', 'lithium_cell', 'incomplete_lithium_cell',
        'incomplete_lithium_battery']
# drawn here: foil coated on its face, the bare foil showing along its far edge where the tab is left; and the
# separator, a milky film
SHEETS = ['cathode_sheet', 'anode_sheet', 'separator_film']

# the stone (card 61): granite's set, the rough rock's stairs, slab and wall, and the polished rock's stairs and slab
STONE = {'pegmatite': ('stairs', 'slab', 'wall'), 'polished_pegmatite': ('stairs', 'slab')}

# ---- the chemistry, in mB
# acid a batch of roasted spodumene, lepidolite or pollucite takes, and the liquor it gives
LEACH = 250
# carbon dioxide a carbonate gives off, fired or in acid
CO2 = 50
# the molten chloride the Electrolyser splits, and what it gives: half an ingot of lithium, and chlorine
CHLORIDE, LITHIUM, CHLORINE = 100, 45, 50
# molten calcium a chloride takes in the Steel Furnace, and the metal vapour it boils off (2 RbCl + Ca -> CaCl2 + 2 Rb)
CALCIUM, VAPOUR = 50, 50
# the metal a Pressurizer seals in an ampoule
AMPOULE = 10
# fluorine burned with a red phosphorus for phosphorus pentafluoride (2 P + 5 F2 -> 2 PF5)
FLUORINE, PF5 = 250, 100
# ethylene and oxygen over silver for ethylene oxide (C2H4 + 1/2 O2 -> C2H4O), and how long the silver lasts
ETHYLENE, OXYGEN, OXIDE, SILVER_LASTS = 250, 125, 250, 64000
# electrolyte a cell is filled with
FILL = 50
# cells in a battery: two a loop
LOOPS = 3

# ---- the battery's look (card 68): Power Grid's Battery (tools/powergrid_textures.json; Power Grid is Apache-2.0)
# with its frame aluminium, its copper ribs and the bars of its top cobalt blue, and the pale panels beside the ribs a
# blue-grey wrap
FACES = {'_side': 'battery_side', '_side_connected': 'battery_side_connected', '_top': 'battery_top',
         '_top_connected': 'battery_top_connected'}
# cobalt blue for Create's eight shades of copper (gen_assets.COPPER_RAMP), darkest first, one for one: cobalt glass's
# blue, a little greyed, so it sits on the aluminium rather than glowing off it
COBALT = [(0x26, 0x34, 0x74), (0x2C, 0x40, 0x8C), (0x34, 0x4E, 0xA2), (0x3E, 0x5E, 0xB4), (0x4C, 0x70, 0xC4),
          (0x5E, 0x82, 0xD0), (0x74, 0x98, 0xDC), (0x92, 0xB2, 0xE8)]
# how light Power Grid's grey frame is (its mean of red, green and blue) against a shade of aluminium
# (gen_assets.ALUMINIUM_SHADES, 0 to 8): its darkest corner, its plain grey and its lit edge
FRAME_LIGHT = ((56, 1.3), (97, 3.0), (186, 6.0))
# the panels' blue-grey wrap, darkest first, for Power Grid's four pale greens
WRAP = [(0x8E, 0x9C, 0xB8), (0xA4, 0xB2, 0xCC), (0xBA, 0xC8, 0xDE), (0xCE, 0xDA, 0xEA)]
# a burnt shell: the aluminium sooted a warm grey-brown, darkened as a share of its own lightness (no near-black), the
# bands a dull scorched slate, the wrap charred
SOOT = [(0x48, 0x42, 0x3E), (0x56, 0x4E, 0x48), (0x66, 0x5C, 0x54), (0x76, 0x6A, 0x60), (0x86, 0x7A, 0x6E),
        (0x96, 0x8A, 0x7E), (0xA6, 0x9A, 0x8E), (0xB4, 0xA8, 0x9C), (0xC2, 0xB6, 0xAA)]
SCORCHED = [(0x40, 0x42, 0x4C), (0x46, 0x48, 0x54), (0x4C, 0x4F, 0x5C), (0x53, 0x56, 0x63), (0x5A, 0x5D, 0x6A),
            (0x62, 0x65, 0x72), (0x6A, 0x6D, 0x7A), (0x74, 0x77, 0x84)]
CHAR = [(0x50, 0x4A, 0x46), (0x5C, 0x55, 0x50), (0x68, 0x60, 0x5A), (0x74, 0x6C, 0x66)]

# ---- the coated sheets: Create's sheet in the coating's shades, the far edge bare foil
COATS = {
    # lithium cobalt oxide, a dark blue-grey
    'cathode_sheet': ([(0x3A, 0x3C, 0x46), (0x44, 0x46, 0x51), (0x4E, 0x51, 0x5D), (0x59, 0x5C, 0x69),
                       (0x64, 0x68, 0x76), (0x70, 0x74, 0x83), (0x7E, 0x82, 0x91), (0x90, 0x94, 0xA2),
                       (0xA6, 0xAA, 0xB6)], 'aluminium'),
    # petroleum coke, a warm graphite grey
    'anode_sheet': ([(0x3C, 0x3A, 0x39), (0x46, 0x43, 0x42), (0x51, 0x4D, 0x4B), (0x5C, 0x58, 0x55),
                     (0x68, 0x63, 0x60), (0x74, 0x6F, 0x6B), (0x82, 0x7C, 0x78), (0x94, 0x8E, 0x89),
                     (0xAA, 0xA4, 0x9E)], 'copper'),
}
# polyethylene film, a milky white faintly blue, its body a little see-through
FILM = [(0x8E, 0x94, 0x9C), (0xA6, 0xAC, 0xB4), (0xBC, 0xC2, 0xC8), (0xCC, 0xD1, 0xD6), (0xDA, 0xDE, 0xE2),
        (0xE4, 0xE8, 0xEB), (0xEC, 0xEF, 0xF1), (0xF3, 0xF5, 0xF6), (0xFB, 0xFC, 0xFC)]
FILM_ALPHA = 215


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


# ------------------------------------------------------------------------------------------------ textures

def recoloured(name, burnt=False):
    """
    One of Power Grid's battery textures in the lithium battery's colours (card 68): its copper ribs cobalt blue,
    shade for shade; its grey frame aluminium, as much lighter or darker than its neighbours as it was; its pale green
    panels a blue-grey wrap beside the ribs, and cobalt in the bars of its top. Burnt, the same sooted and scorched.
    """
    from PIL import Image
    t = G.POWERGRID_TEXTURES[name]
    top = name.startswith('battery_top')
    shells = SOOT if burnt else [tuple(c) for c in G.ALUMINIUM_SHADES]
    bands = SCORCHED if burnt else COBALT
    wrap = CHAR if burnt else WRAP

    def shell(i):
        i = max(0.0, min(8.0, i))
        lo = min(7, int(i))
        return G.mix(shells[lo], shells[lo + 1], i - lo)

    def frame(colour):
        light = sum(colour[:3]) / 3
        (l0, s0), (l1, s1), (l2, s2) = FRAME_LIGHT
        if light <= l1:
            return shell(s0 + (s1 - s0) * (light - l0) / (l1 - l0))
        return shell(s1 + (s2 - s1) * (light - l1) / (l2 - l1))

    palette = []
    for r, g, b, a in t['palette']:
        light = (r + g + b) / 3
        if a == 0:
            palette.append((0, 0, 0, 0))
        elif r - g > 40:
            # copper: its own shade in Create's ramp, or the nearest
            near = min(range(len(G.COPPER_RAMP)), key=lambda i: sum(abs(c - d) for c, d in zip(G.COPPER_RAMP[i],
                                                                                               (r, g, b))))
            palette.append(bands[near] + (a,))
        elif g - b >= 12:
            if top:
                # the top's pale bars, cobalt from the middle of the ramp up
                palette.append(bands[max(0, min(7, round(3 + (light - 90) / (192 - 90) * 4)))] + (a,))
            else:
                palette.append(wrap[max(0, min(3, round((light - 116) / (192 - 116) * 3)))] + (a,))
        else:
            palette.append(frame((r, g, b)) + (a,))
    img = Image.new('RGBA', (len(t['rows'][0]), len(t['rows'])))
    for y, row in enumerate(t['rows']):
        for x, c in enumerate(row):
            img.putpixel((x, y), palette[G.INDEX_CHARS.index(c)])
    return img


def coated_sheet(name):
    """Create's sheet drawn in a coating's shades, the bare foil (aluminium under the cathode, copper under the anode)
    showing along its far edge, where a real electrode's tab is left uncoated."""
    coat, foil = COATS[name]
    img = G.create_item_texture('sheet', coat)
    rows = G.CREATE_ITEM_SHAPES['sheet']
    # the foil's lit face, and its edge in shade: aluminium near white, copper in Create's own shades
    lit, edge = ((G.ALUMINIUM_SHADES[6], G.ALUMINIUM_SHADES[3]) if foil == 'aluminium'
                 else (G.COPPER_RAMP[7], G.COPPER_RAMP[3]))
    for y, row in enumerate(rows):
        drawn = [x for x, c in enumerate(row) if c != '.']
        if not drawn or y < 5 or y > 8:
            continue
        # the run of lit far-edge pixels ('5' then '1') that ends the row
        for x in drawn[-3:]:
            if row[x] in '51':
                img.putpixel((x, y), tuple(lit if row[x] == '5' else edge) + (255,))
    return img


def film():
    """The separator: Create's sheet in milky polyethylene, its body a little see-through, its outline whole."""
    img = G.create_item_texture('sheet', FILM)
    rows = G.CREATE_ITEM_SHAPES['sheet']
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in '45678':
                r, g, b, _ = img.getpixel((x, y))
                img.putpixel((x, y), (r, g, b, FILM_ALPHA))
    return img


def textures():
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for name in DRAWN:
        item_png(gen_chem_items.texture(name), name)
    for name, metal, shape in CREATE_SHAPED:
        item_png(G.create_item_texture(shape, SHADES[metal]), name)
    for name in COATS:
        item_png(coated_sheet(name), name)
    item_png(film(), 'separator_film')
    for face, theirs in FACES.items():
        D.png(recoloured(theirs), 'lithium_battery' + face)
    for face in ('_side', '_top'):
        D.png(recoloured(FACES[face], burnt=True), 'burnt_lithium_battery' + face)
    # the rest are drawn by hand (art_pegmatites)


def items():
    """Every plain item this file adds."""
    return DRAWN + HAND + SHEETS + [name for name, _, _ in CREATE_SHAPED]


# ------------------------------------------------------------------------------------------------ models

def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    # the block of lithium and polished pegmatite
    for name in ('lithium_block', 'polished_pegmatite'):
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    # the stone's shapes, as vanilla's granite's are
    for base, shapes in STONE.items():
        tex = f'esoterra_core:block/{base}'
        faces = {'bottom': tex, 'top': tex, 'side': tex}
        if 'stairs' in shapes:
            for suffix, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
                D.model(f'{base}_stairs{suffix}', {'parent': f'minecraft:block/{parent}', 'textures': faces})
            G.write_json(G.asset('blockstates', f'{base}_stairs.json'), G.stairs_states(f'esoterra_core:block/{base}_stairs'))
            D.item_model(f'{base}_stairs', {'parent': f'esoterra_core:block/{base}_stairs'})
        if 'slab' in shapes:
            D.model(f'{base}_slab', {'parent': 'minecraft:block/slab', 'textures': faces})
            D.model(f'{base}_slab_top', {'parent': 'minecraft:block/slab_top', 'textures': faces})
            D.states(f'{base}_slab', {'variants': {
                'type=bottom': {'model': f'esoterra_core:block/{base}_slab'},
                'type=top': {'model': f'esoterra_core:block/{base}_slab_top'},
                # the rock's own block picks one of its four looks; a double slab shows the first
                'type=double': {'model': f'esoterra_core:block/{base}'}}})
            D.item_model(f'{base}_slab', {'parent': f'esoterra_core:block/{base}_slab'})
        if 'wall' in shapes:
            for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'),
                                   ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
                D.model(f'{base}_wall{suffix}', {'parent': f'minecraft:block/{parent}', 'textures': {'wall': tex}})
            G.write_json(G.asset('blockstates', f'{base}_wall.json'), G.wall_states(f'esoterra_core:block/{base}_wall'))
            D.item_model(f'{base}_wall', {'parent': f'esoterra_core:block/{base}_wall_inventory'})
    # the battery, its sides joining up across it (ModSpriteShifts.LITHIUM_BATTERY), and its burnt shell
    for name in ('lithium_battery', 'burnt_lithium_battery'):
        D.model(name, {'parent': 'minecraft:block/cube_column', 'textures': {
            'side': f'esoterra_core:block/{name}_side', 'end': f'esoterra_core:block/{name}_top',
            'particle': f'esoterra_core:block/{name}_side'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    blocks = ['lithium_block', 'polished_pegmatite', 'lithium_battery', 'burnt_lithium_battery']
    for base, shapes in STONE.items():
        blocks += [f'{base}_{shape}' for shape in shapes if shape != 'slab']
    for name in blocks:
        # Power Grid's Battery adds what charge a broken one held to the item this drops; a lithium battery broken
        # while it runs away drops its burnt shell instead (LithiumBatteryBlock.getDrops)
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))
    # a double slab drops both halves
    for base, shapes in STONE.items():
        if 'slab' not in shapes:
            continue
        name = f'esoterra_core:{base}_slab'
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', f'{base}_slab.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
                'type': 'minecraft:item', 'name': name,
                'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False,
                               'conditions': [{'condition': 'minecraft:block_state_property', 'block': name,
                                               'properties': {'type': 'double'}}]},
                              {'function': 'minecraft:explosion_decay'}]}]}],
            'random_sequence': f'esoterra_core:blocks/{base}_slab'})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    D.add_tag('forge', 'items', 'ingots/lithium', m(['lithium_ingot']))
    D.add_tag('forge', 'items', 'nuggets/lithium', m(['lithium_nugget']))
    D.add_tag('forge', 'items', 'ingots', m(['lithium_ingot']))
    D.add_tag('forge', 'items', 'nuggets', m(['lithium_nugget']))
    for kind in ('items', 'blocks'):
        D.add_tag('forge', kind, 'storage_blocks/lithium', m(['lithium_block']))
        D.add_tag('forge', kind, 'storage_blocks', m(['lithium_block']))
        for shape, family in (('stairs', 'stairs'), ('slab', 'slabs'), ('wall', 'walls')):
            D.add_tag('minecraft', kind, family, m([f'{base}_{shape}' for base, shapes in STONE.items()
                                                    if shape in shapes]))
    stone = ['polished_pegmatite'] + [f'{base}_{shape}' for base, shapes in STONE.items() for shape in shapes]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', m(stone + ['lithium_block', 'lithium_battery',
                                                                    'burnt_lithium_battery']))
    # lithium is soft enough to cut with a knife: any pickaxe takes the block
    D.add_tag('forge', 'items', 'dusts/lithium_carbonate', m(['lithium_carbonate']))


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    vat = lambda name, ingredients, results, time=100: G.recipe(f'vat_mixing/{name}', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': time, 'ingredients': ingredients, 'results': results})
    settling = lambda name, ingredients, results, time=200: G.recipe(f'settling/{name}', {
        'type': 'esoterra_core:settling', 'processingTime': time, 'ingredients': ingredients, 'results': results})

    # ---- the stone (card 61): granite's set, crafted and cut as granite's are
    rock, polished = item('esoterra_core:pegmatite'), item('esoterra_core:polished_pegmatite')
    shaped = lambda name, pattern, key, count: G.recipe(name, {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': key,
        'result': item(f'esoterra_core:{name}', count)})
    shaped('polished_pegmatite', ['##', '##'], {'#': rock}, 4)
    for base, block in (('pegmatite', rock), ('polished_pegmatite', polished)):
        shaped(f'{base}_stairs', ['#  ', '## ', '###'], {'#': block}, 4)
        shaped(f'{base}_slab', ['###'], {'#': block}, 6)
    shaped('pegmatite_wall', ['###', '###'], {'#': rock}, 6)
    cuts = {'pegmatite': [('pegmatite_stairs', 1), ('pegmatite_slab', 2), ('pegmatite_wall', 1),
                          ('polished_pegmatite', 1), ('polished_pegmatite_stairs', 1), ('polished_pegmatite_slab', 2)],
            'polished_pegmatite': [('polished_pegmatite_stairs', 1), ('polished_pegmatite_slab', 2)]}
    for base, results in cuts.items():
        for name, count in results:
            G.recipe(f'stonecutting/{name}_from_{base}', {
                'type': 'minecraft:stonecutting', 'ingredient': item(f'esoterra_core:{base}'),
                'result': f'esoterra_core:{name}', 'count': count})

    # ---- lithium: spodumene fired Searing (near 1,050 °C its crystals turn to a looser form acid can open), leached in
    # sulfuric acid (Li2O.Al2O3.4SiO2 + H2SO4 -> Li2SO4 + the rest), soda ash bringing the carbonate down (Li2SO4 +
    # Na2CO3 -> Li2CO3 + Na2SO4), hydrochloric acid turning it to the chloride, and the molten chloride split by a current
    G.firing('roasted_spodumene', item('esoterra_core:spodumene'), 'esoterra_core:roasted_spodumene', 'searing', 200)
    mixing('lithium_liquor', [item('esoterra_core:roasted_spodumene'), fluid('sulfuric_acid', LEACH)],
           [fluid('lithium_liquor', LEACH)], heat='heated')
    mixing('lithium_carbonate', [fluid('lithium_liquor', LEACH), item('esoterra_core:soda_ash')],
           [item('esoterra_core:lithium_carbonate')], heat='heated')
    mixing('lithium_chloride', [item('esoterra_core:lithium_carbonate'), fluid('hydrochloric_acid', 250)],
           [item('esoterra_core:lithium_chloride', 2), fluid('carbon_dioxide', CO2)])
    G.melting('lithium_chloride', item('esoterra_core:lithium_chloride'), 'lithium_chloride', CHLORIDE)
    G.recipe('electrolysis/molten_lithium_chloride', {
        'type': 'esoterra_core:electrolysis', 'charge': 100, 'ingredients': [fluid('molten_lithium_chloride', CHLORIDE)],
        'results': [fluid('molten_lithium', LITHIUM), fluid('chlorine', CHLORINE)]})
    # its ingots, nuggets and blocks melt as every metal's do (gen_assets METAL_FORMS), and cast as lithium
    # (MoltenMetal.LITHIUM)
    G.recipe('lithium_block', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
        'key': {'I': {'tag': 'forge:ingots/lithium'}}, 'result': item('esoterra_core:lithium_block')})
    G.recipe('lithium_ingot_from_block', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item('esoterra_core:lithium_block')],
        'result': item('esoterra_core:lithium_ingot', 9)})
    G.recipe('lithium_ingot_from_nuggets', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
        'key': {'N': {'tag': 'forge:nuggets/lithium'}}, 'result': item('esoterra_core:lithium_ingot')})
    G.recipe('lithium_nugget', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': 'forge:ingots/lithium'}],
        'result': item('esoterra_core:lithium_nugget', 9)})

    # ---- rubidium and caesium, crystallised as alums, as they were first won: lepidolite leached in sulfuric acid,
    # its liquor settling out a mixed alum of potassium and rubidium and giving back the lithium in it; that alum
    # dissolved again and settled once more, the rubidium alum coming out first as the less soluble. Pollucite's caesium
    # alum, the least soluble of all, settles out of its liquor at once
    mixing('lepidolite_liquor', [item('esoterra_core:lepidolite'), fluid('sulfuric_acid', LEACH)],
           [fluid('lepidolite_liquor', LEACH)], heat='heated')
    settling('mixed_alum', [fluid('lepidolite_liquor', LEACH)],
             [item('esoterra_core:mixed_alum'), fluid('lithium_liquor', 100)])
    mixing('alum_liquor', [item('esoterra_core:mixed_alum'), water(LEACH)], [fluid('alum_liquor', LEACH)],
           heat='heated')
    settling('rubidium_alum', [fluid('alum_liquor', LEACH)],
             [item('esoterra_core:rubidium_alum'), item('esoterra_core:potash_alum')])
    mixing('pollucite_liquor', [item('esoterra_core:pollucite'), fluid('sulfuric_acid', LEACH)],
           [fluid('pollucite_liquor', LEACH)], heat='heated')
    settling('caesium_alum', [fluid('pollucite_liquor', LEACH)], [item('esoterra_core:caesium_alum')])
    # potash alum fired gives off its sulfur as sulfur trioxide and leaves alumina with potassium sulfate in it, as
    # alum was once burnt; here, alumina
    G.firing('alumina_from_potash_alum', item('esoterra_core:potash_alum'), 'esoterra_core:alumina', 'searing', 200,
             byproduct=('esoterra_core:sulfur_trioxide', 100))
    for metal in ('rubidium', 'caesium'):
        # slaked lime takes the alum's sulfate and aluminium (leaving aluminium hydroxide), hydrochloric acid turns
        # the hydroxide to the chloride, and molten calcium takes its chlorine, boiling the metal off as vapour for a
        # steel condenser to catch (WarmCuts): a chloride for every 50 mB
        mixing(f'{metal}_hydroxide', [item(f'esoterra_core:{metal}_alum'), item('esoterra_core:slaked_lime'),
                                      water(250)],
               [fluid(f'{metal}_hydroxide', 250), item('esoterra_core:aluminium_hydroxide')])
        mixing(f'{metal}_chloride', [fluid(f'{metal}_hydroxide', 250), fluid('hydrochloric_acid', 250)],
               [item(f'esoterra_core:{metal}_chloride')], heat='heated')
        G.recipe(f'steel_furnace/{metal}', {
            'type': 'esoterra_core:steel_furnace', 'heat': 'searing', 'processingTime': 100,
            'catalyst_lasts': CALCIUM,
            'ingredients': [item(f'esoterra_core:{metal}_chloride'), fluid('molten_calcium', CALCIUM)],
            'results': [fluid(f'{metal}_vapour', VAPOUR), fluid('molten_calcium_chloride', CALCIUM)]})
        # sealed in glass by the Pressurizer, its valve shut and its glass melted closed (card 62)
        import gen_vacuum as V
        G.recipe(f'vacuum_sealing/{metal}_ampoule', {
            'type': 'esoterra_core:vacuum_sealing',
            'ingredients': [item('minecraft:glass_bottle'), fluid(f'molten_{metal}', AMPOULE)],
            'results': [item(f'esoterra_core:{metal}_ampoule')], 'min_speed': V.BULB, 'heat': 'hot',
            'processingTime': V.SEAL_TICKS})

    # ---- the lithium cell (card 67): Sony's first, in 1991, was lithium cobalt oxide on aluminium and petroleum coke
    # on copper, a porous plastic film between them, wound up and soaked in a lithium salt in an organic solvent
    mixing('lithium_cobalt_blend', [item('esoterra_core:lithium_carbonate'), item('esoterra_core:cobalt_oxide')],
           [item('esoterra_core:lithium_cobalt_blend')])
    G.firing('lithium_cobalt_oxide', item('esoterra_core:lithium_cobalt_blend'), 'esoterra_core:lithium_cobalt_oxide',
             'searing', 300, byproduct=('esoterra_core:carbon_dioxide', CO2))
    G.recipe('deploying/cathode_sheet', {
        'type': 'create:deploying',
        'ingredients': [{'tag': 'forge:plates/aluminium'}, item('esoterra_core:lithium_cobalt_oxide')],
        'results': [item('esoterra_core:cathode_sheet')]})
    G.recipe('deploying/anode_sheet', {
        'type': 'create:deploying', 'ingredients': [{'tag': 'forge:plates/copper'}, item('esoterra_core:petroleum_coke')],
        'results': [item('esoterra_core:anode_sheet')]})
    # the separator, pressed from polyethylene pellets (the esoterra_core:polyethylene tag is the bushing's)
    G.recipe('pressing/separator_film', {
        'type': 'create:pressing', 'ingredients': [item('esoterra_core:polyethylene_pellets')],
        'results': [item('esoterra_core:separator_film')]})
    G.recipe('coiling/jelly_roll', {
        'type': 'esoterra_core:coiling', 'processingTime': 240, 'colour': '#5c6070',
        'ingredients': [item('esoterra_core:cathode_sheet'), item('esoterra_core:separator_film'),
                        item('esoterra_core:anode_sheet'), item('esoterra_core:separator_film')],
        'results': [item('esoterra_core:jelly_roll')]})
    # the electrolyte: lithium fluoride (Li2CO3 + 2 HF -> 2 LiF + H2O + CO2) taking up phosphorus pentafluoride (LiF +
    # PF5 -> LiPF6), dissolved in ethylene carbonate. Red phosphorus burns in fluorine to the pentafluoride, in a
    # Pressurizer, which holds fluorine where any vat a mixer turns in would be eaten; ethylene oxide comes of
    # ethylene and oxygen run over silver at about 250 °C, and takes up carbon dioxide into ethylene carbonate
    mixing('lithium_fluoride', [item('esoterra_core:lithium_carbonate'), fluid('hydrofluoric_acid', 250)],
           [item('esoterra_core:lithium_fluoride', 2), fluid('carbon_dioxide', CO2)])
    G.recipe('pressurizing/phosphorus_pentafluoride', {
        'type': 'esoterra_core:pressurizing', 'heat': 'cold', 'min_speed': 64, 'processingTime': 40,
        'catalyst_lasts': PF5,
        'ingredients': [item('esoterra_core:red_phosphorus'), fluid('fluorine', FLUORINE)],
        'results': [fluid('phosphorus_pentafluoride', PF5)]})
    vat('lithium_hexafluorophosphate', [item('esoterra_core:lithium_fluoride'), fluid('phosphorus_pentafluoride', PF5)],
        [item('esoterra_core:lithium_hexafluorophosphate')])
    G.recipe('steel_furnace/ethylene_oxide', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'warm', 'processingTime': 100, 'catalyst_lasts': SILVER_LASTS,
        'ingredients': [{'tag': 'forge:ingots/silver'}, fluid('ethylene', ETHYLENE), fluid('oxygen', OXYGEN)],
        'results': [fluid('ethylene_oxide', OXIDE)]})
    vat('ethylene_carbonate', [fluid('ethylene_oxide', OXIDE), fluid('carbon_dioxide', OXIDE)],
        [fluid('ethylene_carbonate', OXIDE)])
    mixing('lithium_electrolyte', [item('esoterra_core:lithium_hexafluorophosphate'), fluid('ethylene_carbonate', 250)],
           [fluid('lithium_electrolyte', 250)])
    # a cell: the roll canned in aluminium, filled, and the can pressed shut
    cell = item('esoterra_core:incomplete_lithium_cell')
    G.recipe('sequenced_assembly/lithium_cell', {
        'type': 'create:sequenced_assembly', 'ingredient': item('esoterra_core:jelly_roll'), 'loops': 1,
        'results': [item('esoterra_core:lithium_cell')], 'transitionalItem': cell,
        'sequence': [
            {'type': 'create:deploying', 'ingredients': [cell, {'tag': 'forge:plates/aluminium'}], 'results': [cell]},
            {'type': 'create:filling', 'ingredients': [cell, fluid('lithium_electrolyte', FILL)], 'results': [cell]},
            {'type': 'create:pressing', 'ingredients': [cell], 'results': [cell]}]})
    # the battery: six cells in an aluminium casing, joined by nickel strip, as a pack's cells are spot-welded
    pack = item('esoterra_core:incomplete_lithium_battery')
    G.recipe('sequenced_assembly/lithium_battery', {
        'type': 'create:sequenced_assembly', 'ingredient': item('esoterra_core:aluminium_casing'), 'loops': LOOPS,
        'results': [item('esoterra_core:lithium_battery')], 'transitionalItem': pack,
        'sequence': [
            {'type': 'create:deploying', 'ingredients': [pack, item('esoterra_core:lithium_cell')], 'results': [pack]},
            {'type': 'create:deploying', 'ingredients': [pack, item('esoterra_core:lithium_cell')], 'results': [pack]},
            {'type': 'create:deploying', 'ingredients': [pack, {'tag': 'forge:plates/nickel'}], 'results': [pack]}]})
    # a burnt shell crushed: some of its cobalt back as oxide, and the casing's aluminium and the copper foil
    G.recipe('crushing/burnt_lithium_battery', {
        'type': 'create:crushing', 'processingTime': 250,
        'ingredients': [item('esoterra_core:burnt_lithium_battery')],
        'results': [item('esoterra_core:cobalt_oxide', 2), {'item': 'esoterra_core:cobalt_oxide', 'chance': 0.5},
                    item('esoterra_core:aluminium_nugget', 4), {'item': 'create:copper_nugget', 'count': 3,
                                                                 'chance': 0.75}]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    lithium_battery/intro (BatteryScenes.lithium): a lithium battery two blocks high at (2,1,2), joined into one, a
    Threshold Switch on its north face at (2,1,1) reading it, a lit campfire against its west face at (1,1,2), the near
    side, and the plant's lamp post in the far corner, as the sodium-sulfur battery's scene has.
    """
    b = {}
    G.plate(b, 5, 'plant')
    for y in (1, 2):
        nbt = {'id': ('string', 'esoterra_core:lithium_battery'), 'LastKnownPos': G.block_pos_nbt((2, y, 2))}
        if y == 1:
            nbt.update({'Size': ('int', 1), 'Height': ('int', 2)})
        else:
            nbt['Controller'] = G.block_pos_nbt((2, 1, 2))
        b[(2, y, 2)] = ('esoterra_core:lithium_battery', {}, nbt)
    # a switch on a wall reads the block its facing points to (Create's DirectedDirectionalBlock)
    b[(2, 1, 1)] = ('create:stockpile_switch', {'facing': 'south', 'level': '0', 'target': 'wall'})
    b[(1, 1, 2)] = ('minecraft:campfire', {'facing': 'east', 'lit': 'true', 'signal_fire': 'false',
                                           'waterlogged': 'false'})
    G.lamp_post(b, 0, 4)
    G.save_structure('lithium_battery/intro', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    battery = 'esoterra_core.goggles.lithium_battery'
    text = {
        # the stone
        'block.esoterra_core.pegmatite_stairs': 'Pegmatite Stairs',
        'block.esoterra_core.pegmatite_slab': 'Pegmatite Slab',
        'block.esoterra_core.pegmatite_wall': 'Pegmatite Wall',
        'block.esoterra_core.polished_pegmatite': 'Polished Pegmatite',
        'block.esoterra_core.polished_pegmatite_stairs': 'Polished Pegmatite Stairs',
        'block.esoterra_core.polished_pegmatite_slab': 'Polished Pegmatite Slab',
        # the minerals
        'item.esoterra_core.spodumene': 'Spodumene',
        'item.esoterra_core.spodumene.tooltip.summary': (
            "Lithium's ore, pale green laths all through a _pegmatite_ dike. They grow huge: one from a South Dakota "
            'mine was over twelve metres long. _Fire_ it _Searing_ so acid can take it.'),
        'item.esoterra_core.lepidolite': 'Lepidolite',
        'item.esoterra_core.lepidolite.tooltip.summary': (
            'Lilac mica along the walls of a _pegmatite_ dike, with lithium in it and a little _rubidium_ in place of '
            'its potassium. _Leach_ it in _sulfuric acid_ in a heated basin.'),
        'item.esoterra_core.pollucite': 'Pollucite',
        'item.esoterra_core.pollucite.tooltip.summary': (
            "Caesium's ore, glassy white masses at the heart of a _pegmatite_ dike: nearly a third caesium. _Leach_ it "
            'in _sulfuric acid_ in a heated basin.'),
        # lithium
        'item.esoterra_core.roasted_spodumene': 'Roasted Spodumene',
        'item.esoterra_core.roasted_spodumene.tooltip.summary': (
            'Spodumene fired open: its crystals have swollen into a looser form, crumbly and white. _Leach_ it in '
            '_sulfuric acid_ in a heated basin for _lithium liquor_.'),
        'item.esoterra_core.lithium_liquor_bucket.tooltip.summary': (
            'Lithium sulfate in water. Stir _soda ash_ into it, heated, for _lithium carbonate_.'),
        'item.esoterra_core.lithium_carbonate': 'Lithium Carbonate',
        'item.esoterra_core.lithium_carbonate.tooltip.summary': (
            'The form lithium is sold in. _Hydrochloric acid_ turns it to _lithium chloride_; fired with _cobalt '
            'oxide_ it is a lithium cell\'s cathode.'),
        'item.esoterra_core.lithium_chloride': 'Lithium Chloride',
        'item.esoterra_core.lithium_chloride.tooltip.summary': (
            'Melt it _Hot_ and an _Electrolyser_ splits it into _lithium_ and _chlorine_.'),
        'item.esoterra_core.molten_lithium_chloride_bucket.tooltip.summary': (
            'An _Electrolyser_ in it frees molten _lithium_ at one electrode and _chlorine_ at the other.'),
        'item.esoterra_core.lithium_ingot': 'Lithium Ingot',
        'item.esoterra_core.lithium_ingot.tooltip.summary': (
            'The lightest metal, about half as dense as water, and soft enough to cut with a knife. Named in 1817 for '
            'lithos, stone, as the alkali metal found in a rock rather than in plant ash.'),
        'item.esoterra_core.lithium_ingot.tooltip.condition1': 'In water',
        'item.esoterra_core.lithium_ingot.tooltip.behaviour1': (
            'Floats, and _fizzes_ away into hydrogen and lithium hydroxide, one ingot a second.'),
        'item.esoterra_core.lithium_nugget': 'Lithium Nugget',
        'item.esoterra_core.lithium_nugget.tooltip.condition1': 'In water',
        'item.esoterra_core.lithium_nugget.tooltip.behaviour1': 'Floats, and _fizzes_ away.',
        'block.esoterra_core.lithium_block': 'Block of Lithium',
        'block.esoterra_core.lithium_block.tooltip.summary': (
            'Keep it _dry_: water against it eats it away, fizzing.'),
        'item.esoterra_core.molten_lithium_bucket.tooltip.summary': (
            'Melts at 180 °C. Poured into _water_, it _fizzes_ away, burning crimson.'),
        # rubidium and caesium
        'item.esoterra_core.lepidolite_liquor_bucket.tooltip.summary': (
            'Lepidolite leached in sulfuric acid. Left _still_ in a basin or vat, a _mixed alum_ settles out of it, '
            'and what is left is _lithium liquor_.'),
        'item.esoterra_core.mixed_alum': 'Mixed Alum',
        'item.esoterra_core.mixed_alum.tooltip.summary': (
            'Potash alum and rubidium alum, crystallised together. Dissolve it in hot _water_ and let it settle again: '
            'the _rubidium alum_ comes out first.'),
        'item.esoterra_core.alum_liquor_bucket.tooltip.summary': (
            'Mixed alum dissolved in hot water. Left _still_, it settles out _rubidium alum_ and _potash alum_.'),
        'item.esoterra_core.potash_alum': 'Potash Alum',
        'item.esoterra_core.potash_alum.tooltip.summary': (
            'The alum dyers fixed their colours with for thousands of years. _Fire_ it _Searing_ for _alumina_, with a '
            'pipe on the Furnace for the _sulfur trioxide_.'),
        'item.esoterra_core.rubidium_alum': 'Rubidium Alum',
        'item.esoterra_core.rubidium_alum.tooltip.summary': (
            'Stir it with _slaked lime_ and _water_ for _rubidium hydroxide_.'),
        'item.esoterra_core.pollucite_liquor_bucket.tooltip.summary': (
            'Pollucite leached in sulfuric acid. Left _still_ in a basin or vat, _caesium alum_ settles out of it: of '
            'all the alums, it dissolves least.'),
        'item.esoterra_core.caesium_alum': 'Caesium Alum',
        'item.esoterra_core.caesium_alum.tooltip.summary': (
            'Stir it with _slaked lime_ and _water_ for _caesium hydroxide_.'),
        'item.esoterra_core.rubidium_hydroxide_bucket.tooltip.summary': (
            'Heat it with _hydrochloric acid_ for _rubidium chloride_.'),
        'item.esoterra_core.caesium_hydroxide_bucket.tooltip.summary': (
            'Heat it with _hydrochloric acid_ for _caesium chloride_.'),
        'item.esoterra_core.rubidium_chloride': 'Rubidium Chloride',
        'item.esoterra_core.rubidium_chloride.tooltip.summary': (
            'Lay it in a _Steel Furnace_ at _Searing_ and run _molten calcium_ over it: the calcium takes its '
            'chlorine, and _rubidium vapour_ boils off for a _steel condenser_ to catch.'),
        'item.esoterra_core.caesium_chloride': 'Caesium Chloride',
        'item.esoterra_core.caesium_chloride.tooltip.summary': (
            'Lay it in a _Steel Furnace_ at _Searing_ and run _molten calcium_ over it: the calcium takes its '
            'chlorine, and _caesium vapour_ boils off for a _steel condenser_ to catch.'),
        'item.esoterra_core.molten_rubidium_bucket.tooltip.summary': (
            'Melts at 39 °C. In air it catches fire; in _water_ it goes off with a _bang_, harder than potassium, in a '
            'red-violet flame. A _Pressurizer_ seals it in glass.'),
        'item.esoterra_core.molten_caesium_bucket.tooltip.summary': (
            'The one gold-coloured metal besides gold, melting at 28 °C, a warm day\'s heat. In air it catches fire; '
            'in _water_ it _explodes_, breaking the blocks round it. A _Pressurizer_ seals it in glass.'),
        'item.esoterra_core.rubidium_ampoule': 'Rubidium Ampoule',
        'item.esoterra_core.rubidium_ampoule.tooltip.summary': (
            f'{AMPOULE} mB of _rubidium_ sealed in glass with nothing round it, as it is sold: in air it would burn.'),
        'item.esoterra_core.caesium_ampoule': 'Caesium Ampoule',
        'item.esoterra_core.caesium_ampoule.tooltip.summary': (
            f'{AMPOULE} mB of _caesium_ sealed in glass with nothing round it. Hold it in your hand and it melts.'),
        # the cell
        'item.esoterra_core.lithium_cobalt_blend': 'Lithium Cobalt Blend',
        'item.esoterra_core.lithium_cobalt_blend.tooltip.summary': (
            '_Fire_ it _Searing_ for _lithium cobalt oxide_.'),
        'item.esoterra_core.lithium_cobalt_oxide': 'Lithium Cobalt Oxide',
        'item.esoterra_core.lithium_cobalt_oxide.tooltip.summary': (
            'Layers of cobalt oxide that lithium slips in and out of as a cell charges and runs down. A _deployer_ '
            'presses it onto an _aluminium sheet_ for a cathode.'),
        'item.esoterra_core.cathode_sheet': 'Cathode Sheet',
        'item.esoterra_core.cathode_sheet.tooltip.summary': (
            'Aluminium foil coated with lithium cobalt oxide: where the lithium sits while the cell is flat.'),
        'item.esoterra_core.anode_sheet': 'Anode Sheet',
        'item.esoterra_core.anode_sheet.tooltip.summary': (
            'Copper foil coated with _petroleum coke_: where the lithium goes as the cell charges, held between its '
            'carbon layers.'),
        'item.esoterra_core.separator_film': 'Separator Film',
        'item.esoterra_core.separator_film.tooltip.summary': (
            'Polyethylene pressed thin and full of pores: it keeps the plates apart and lets the lithium through. '
            'Too hot, it melts shut.'),
        'item.esoterra_core.jelly_roll': 'Jelly Roll',
        'item.esoterra_core.jelly_roll.tooltip.summary': (
            'A cathode, an anode and two films wound up tight by a _Coil Winder_, as every round cell is.'),
        'item.esoterra_core.lithium_fluoride': 'Lithium Fluoride',
        'item.esoterra_core.lithium_fluoride.tooltip.summary': (
            'Stir it with _phosphorus pentafluoride_ in a _vat_ for the electrolyte\'s salt.'),
        'item.esoterra_core.lithium_hexafluorophosphate': 'Lithium Hexafluorophosphate',
        'item.esoterra_core.lithium_hexafluorophosphate.tooltip.summary': (
            'The salt in nearly every lithium cell. Dissolve it in _ethylene carbonate_ for _lithium electrolyte_.'),
        'item.esoterra_core.ethylene_carbonate_bucket.tooltip.summary': (
            'Ethylene oxide that has taken up carbon dioxide. A solvent lithium salts dissolve well in, and it melts '
            'at 36 °C.'),
        'item.esoterra_core.lithium_electrolyte_bucket.tooltip.summary': (
            'Lithium hexafluorophosphate in ethylene carbonate: what a lithium cell is filled with, a _spout_\'s '
            f'worth, {FILL} mB, to a cell.'),
        'item.esoterra_core.incomplete_lithium_cell': 'Incomplete Lithium Cell',
        'item.esoterra_core.lithium_cell': 'Lithium Cell',
        'item.esoterra_core.lithium_cell.tooltip.summary': (
            'A round lithium cell, as Sony first sold them in 1991 for camcorders: lithium cobalt oxide and petroleum '
            f'coke. {2 * LOOPS} in an _aluminium casing_ make a _Lithium Battery_.'),
        'item.esoterra_core.incomplete_lithium_battery': 'Incomplete Lithium Battery',
        # the battery
        'block.esoterra_core.lithium_battery': 'Lithium Battery',
        'block.esoterra_core.lithium_battery.tooltip.summary': (
            "Power Grid's Battery eight times over, and it needs no heat. It comes _30%%_ charged, the most a lithium "
            'battery may hold to fly as cargo on its own.'),
        'block.esoterra_core.lithium_battery.tooltip.condition1': 'Charged past full',
        'block.esoterra_core.lithium_battery.tooltip.behaviour1': (
            'Nothing in it stops the charge: what goes in past full turns to _heat_. Let a _Threshold Switch_ on it '
            'stop the generator through a _Clutch_.'),
        'block.esoterra_core.lithium_battery.tooltip.condition2': 'At 150 °C',
        'block.esoterra_core.lithium_battery.tooltip.behaviour2': (
            '_Runs away_: it vents smoke, then burns for up to forty seconds, the fuller the longer, setting fires and '
            'heating any lithium battery against it. Fire, lava or magma beside it heats it too.'),
        'block.esoterra_core.burnt_lithium_battery': 'Burnt Lithium Battery',
        'block.esoterra_core.burnt_lithium_battery.tooltip.summary': (
            'What a lithium battery leaves when it runs away: its shell, sooted and split. _Crush_ it to get some of '
            'its _cobalt_ back.'),
        battery + '.charge': 'Charge: %s of %s Wh',
        battery + '.temperature': '%s °C',
        battery + '.venting': 'Venting: it has run away',
        battery + '.burning': 'Burning',
        battery + '.overcharged': 'Charged past full: heating',
        battery + '.hot': 'Hot: it runs away at 150 °C',
        # the gases
        'entity.esoterra_core.ethylene_oxide_cloud': 'Ethylene Oxide',
        'entity.esoterra_core.phosphorus_pentafluoride_cloud': 'Phosphorus Pentafluoride',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
