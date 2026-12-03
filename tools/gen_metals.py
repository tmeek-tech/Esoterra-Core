"""
Tin and lead (0.45.0, Taran's ask of 2026-11-28: tin and lead as their real ores, and some uses for them), and what
they make, built on the six cards' picks (project memory, tin-lead-cards). gen_assets.py calls run() after gen_rot,
passing itself; this file adds to the lang and tag files written before it and owns the files of its own blocks and
items. The ores (cassiterite, galena, and litharge, roasted galena) are gen_ores.py's; the molten metals' fluids, rough
metal and crucible melting are gen_assets.py's (MOLTEN, METAL_FORMS), as for every metal.

Tin and lead come as ingots, nuggets and blocks, and lead is pressed into sheets. Both melt Warm.

Bronze (the bronze card, "Bronze tools before iron"): three copper ingots and one of tin cut up and packed in clay are a
Bronze Mix, fired Hot into four bronze ingots, so bronze comes before iron, which wants Searing. Create's mixer and the
crucible make it too, as they make brass. Its tools rank between flint and iron (metals/BronzeTools).

Solder (the solder card, "every soldered part"): two parts tin to one of lead alloyed Warm in the crucible and cast
into bars, which the Coil Winder draws into wire. gen_powergrid's recipes for resistors, relays, gauges, the
multimeter, diodes and transistors take it, and gen_assets' integrated circuit.

The lead-acid battery (the lead-acid card, "overcharging fogs acid"): Power Grid's Battery twice over, built as its
Battery is on a Conductive Casing, from lead sheet, litharge and sulfuric acid; charged past full it gasses acid fog
(battery/LeadAcidBatteryBlockEntity). It looks like Power Grid's Battery with lead-grey ribs in a hard-rubber case.
"""
import random

from PIL import Image

import gen_decor as D
import gen_early

G = None  # gen_assets, set by run()

METALS = ['tin', 'lead', 'bronze']
# what each metal comes as besides its ingot and block
FORMS = {'tin': ['nugget'], 'lead': ['nugget', 'sheet'], 'bronze': ['nugget']}
TOOLS = ['pickaxe', 'axe', 'shovel', 'hoe', 'sword']
# vanilla's item tag for each kind of tool
KIND_TAGS = {'pickaxe': 'pickaxes', 'axe': 'axes', 'shovel': 'shovels', 'hoe': 'hoes', 'sword': 'swords'}
# the ingots in each tool, as crafted: the crucible melts a tool back into half of them (gen_assets.gear_melting)
TOOL_INGOTS = {'pickaxe': 3, 'axe': 3, 'shovel': 1, 'hoe': 2, 'sword': 2}
BATTERY = 'lead_acid_battery'
# Power Grid's Battery's faces, which the lead-acid battery's are recoloured from (tools/powergrid_textures.json;
# Power Grid is Apache-2.0)
FACES = {'_side': 'battery_side', '_side_connected': 'battery_side_connected', '_top': 'battery_top',
         '_top_connected': 'battery_top_connected'}


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    weapon_attributes()
    recipes()
    lang()


# ------------------------------------------------------------------------------------------------ textures

def hexes(*cs):
    return [((c >> 16) & 255, (c >> 8) & 255, c & 255) for c in cs]


# nine shades each, darkest first, for Create's drawing of ingots, nuggets and sheets: tin a bright grey with a touch
# of yellow, where aluminium is a little blue and titanium a little pink; lead a dull blue-grey that never shines
# bright; bronze a warm golden brown, browner than brass and darker than copper; solder a cool grey between tin and
# lead, nearer tin
SHADES = {
    'tin': hexes(0x4D4C42, 0x636257, 0x7B7A6E, 0x949387, 0xACAB9F, 0xC2C1B6, 0xD5D4CA, 0xE4E3DA, 0xF1F0E9),
    'lead': hexes(0x2E313B, 0x3A3E4A, 0x474B59, 0x555A69, 0x646979, 0x74798A, 0x868B9B, 0x9B9FAE, 0xB6B9C5),
    'bronze': hexes(0x40260F, 0x573418, 0x6F4421, 0x87562B, 0xA06A36, 0xB88044, 0xCC9756, 0xDEAE6E, 0xEEC78E),
    'solder': hexes(0x40454B, 0x545A60, 0x6A7076, 0x82888D, 0x9AA0A4, 0xB1B6B9, 0xC5C9CB, 0xD6D9DA, 0xE6E8E9),
}

# bronze for the tools' heads, lit from the top left: outline, dark, mid-dark, mid, light, the shine along an edge.
# The outline is the bronze's own darkest, not black
BRONZE = {'O': (0x5A, 0x38, 0x1C), 'D': (0x7E, 0x50, 0x28), 'd': (0x9A, 0x64, 0x32), 'M': (0xB8, 0x7C, 0x40),
          'L': (0xD6, 0x9C, 0x58), 'W': (0xF0, 0xC8, 0x86)}
PALETTE = dict(BRONZE, **gen_early.WOOD)

# Each tool is a head drawn over gen_early's stick handle, which runs from the bottom left corner up to the row given,
# as vanilla's tools do; '.' leaves what is under it. Cast bronze heads, smooth and broad where flint's are knapped.
SPRITES = {
    'bronze_pickaxe': (5, [
        '................',
        '................',
        '...OOOOO........',
        '..OWLLLMOO......',
        '..OLMMMMdDOO....',
        '...OODDDMdDDO...',
        '.......OOMdDO...',
        '..........OdDO..',
        '..........OMdO..',
        '...........OdDO.',
        '...........OMdO.',
        '...........OdDO.',
        '............OOO.']),
    'bronze_axe': (3, [
        '................',
        '....OOO.........',
        '...OWLLO........',
        '...OWLMMOOOO....',
        '...OLMMMddDDO...',
        '...OLMMddDOO....',
        '...OLMddDO......',
        '....OdDDO.......',
        '.....OOO........']),
    'bronze_shovel': (8, [
        '................',
        '...........OOOO.',
        '..........OWLLLO',
        '.........OWLLMMO',
        '........OWLLMdMO',
        '........OLLMdMdO',
        '........OLMdMddO',
        '.........OdMDDO.',
        '........ODOOOO..']),
    'bronze_hoe': (3, [
        '................',
        '.......OOOO.....',
        '......OWLLMOO...',
        '.......OMdDDDO..',
        '........OOOO....']),
    'bronze_sword': (None, [
        '................',
        '............OOO.',
        '...........OWLO.',
        '..........OWLMO.',
        '.........OWLMdO.',
        '........OWLMdO..',
        '.......OWLMdO...',
        '......OWLMdO....',
        '..OO.OWLMdO.....',
        '..OLOWLMdO......',
        '...OLLMdO.......',
        '....ODdO........',
        '...ohOODO.......',
        '..ohwo.OO.......',
        '.olho...........',
        '.oo.............']),
}


def sprite(name):
    top, rows = SPRITES[name]
    pixels = gen_early.handle(top) if top is not None else {}
    for y, row in enumerate(rows):
        if len(row) != 16:
            raise SystemExit(f'{name}: row {y} is {len(row)} wide')
        for x, ch in enumerate(row):
            if ch != '.':
                pixels[(x, y)] = ch
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (x, y), ch in pixels.items():
        img.putpixel((x, y), PALETTE[ch] + (255,))
    return img


def outline(img, shape, colour):
    for y in range(16):
        for x in range(16):
            if (x, y) not in shape and any((x + dx, y + dy) in shape for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), colour + (255,))


def solder_wire_texture():
    """
    Solder wire wound on a wooden reel: Power Grid's copper coil, as its other wire comes, with the wire in solder's
    grey and the reel as it is (0.52.2: Taran marked the old one, a flat front view).
    """
    import gen_colours as C
    coil = C.texture('powergrid:item/copper_coil')
    px = coil.load()
    copper = lambda x, y: px[x, y][3] and px[x, y][1] < 0.65 * px[x, y][0]
    return C.restyle(coil, SHADES['solder'][4], mask=copper, chroma=0.3)


# lead grey for Create's eight shades of copper (gen_assets.COPPER_RAMP), darkest first, one for one: the lead-acid
# battery's ribs where Power Grid's Battery has copper
RIBS = [(66, 70, 82), (78, 82, 96), (90, 95, 110), (104, 109, 124), (118, 123, 139), (134, 139, 154),
        (152, 157, 171), (176, 180, 193)]
# hard rubber, as old batteries' cases were: a dark, warm grey from its darkest corner to its lit edge
RUBBER = [(46, 42, 40), (56, 51, 48), (67, 61, 57), (79, 72, 67), (93, 85, 79), (110, 101, 94), (132, 122, 114)]
# how light Power Grid's grey frame is (its mean of red, green and blue) against a shade of rubber, 0 to 6: its darkest
# corner, its plain grey and its lit edge, as gen_powergrid has them for the sodium-sulfur battery's steel
FRAME_LIGHT = ((56, 0), (97, 3), (186, 6))


def rubber(i):
    i = max(0.0, min(6.0, i))
    lo = min(5, int(i))
    return G.mix(RUBBER[lo], RUBBER[lo + 1], i - lo)


def frame(colour):
    """A grey of Power Grid's frame in hard rubber, as much lighter or darker than its neighbours as it was."""
    light = sum(colour[:3]) / 3
    (l0, s0), (l1, s1), (l2, s2) = FRAME_LIGHT
    if light <= l1:
        return rubber(s0 + (s1 - s0) * (light - l0) / (l1 - l0))
    return rubber(s1 + (s2 - s1) * (light - l1) / (l2 - l1))


def recoloured(name):
    """One of Power Grid's battery textures as the lead-acid battery: its copper ribs lead, shade for shade, its grey
    frame hard rubber, and the pale panels either side of the ribs as they are."""
    t = G.POWERGRID_TEXTURES[name]
    palette = []
    for r, g, b, a in t['palette']:
        if a == 0:
            palette.append((0, 0, 0, 0))
        elif r - g > 40:
            near = min(range(len(G.COPPER_RAMP)),
                       key=lambda i: sum(abs(c - d) for c, d in zip(G.COPPER_RAMP[i], (r, g, b))))
            palette.append(RIBS[near] + (a,))
        elif g - b >= 12:
            palette.append((r, g, b, a))
        else:
            palette.append(frame((r, g, b)) + (a,))
    img = Image.new('RGBA', (len(t['rows'][0]), len(t['rows'])))
    for y, row in enumerate(t['rows']):
        for x, c in enumerate(row):
            img.putpixel((x, y), palette[G.INDEX_CHARS.index(c)])
    return img


def incomplete_battery_texture(seed):
    """A Conductive Casing on the assembly line, seen from above the front: its open top shows the grey lead plates
    standing in acid, and its front the lead-grey ribs the battery will have."""
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    shape = set()
    acid = (0xD6, 0xD8, 0xC8)
    for y in range(4, 15):
        for x in range(3, 13):
            if y < 7:
                colour = rubber(5 if y == 4 else 1.5)
                if 4 <= x <= 11 and y >= 5:
                    # plates edge-on, in rows, with acid between
                    colour = RIBS[5 + (y == 5)] if x % 2 == 0 else G.mix(acid, RIBS[2], 0.25 + 0.1 * (y - 5))
            elif 6 <= x <= 9 and 8 <= y <= 13:
                colour = RIBS[(6, 2)[y % 2] + (1 if x == 6 else -1 if x == 9 else 0)]
            else:
                colour = rubber(5 if x == 3 else 1.5 if x == 12 else 3.5 - (y == 14) + rng.uniform(-0.3, 0.3))
            img.putpixel((x, y), colour + (255,))
            shape.add((x, y))
    outline(img, shape, RUBBER[0])
    return img


def bronze_mix_texture():
    """Three copper ingots and one of tin, cut up and packed in clay: a tub of clay heaped with bits of both, a copper
    ingot and a tin one lying crossed on top (G.clay_pack_texture, as the cementation pack)."""
    import gen_colours
    copper = ((0x8A, 0x41, 0x29), (0xC1, 0x5A, 0x36), (0xE7, 0x7C, 0x56))  # vanilla's copper ingot's
    tin = tuple(SHADES['tin'][k] for k in (2, 6, 8))
    tins = {(3, 5), (3, 8), (9, 8), (11, 5), (8, 3), (12, 9)}
    return G.clay_pack_texture(copper[0], [(x, y, tin if (x, y) in tins else copper) for x, y in G.PACK_LUMPS],
                               [(G.create_item_texture('ingot', SHADES['tin']), 7, 5, 7, 3),
                                (gen_colours.texture('minecraft:item/copper_ingot'), 8, 5, 2, 5)])


def textures():
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for metal in METALS:
        for shape in ['ingot'] + FORMS[metal]:
            item_png(G.create_item_texture(shape, SHADES[metal]), f'{metal}_{shape}')
    item_png(G.create_item_texture('ingot', SHADES['solder']), 'solder_bar')
    item_png(solder_wire_texture(), 'solder_wire')
    item_png(bronze_mix_texture(), 'bronze_mix')
    for metal in METALS:
        D.png(G.metal_block_texture(metal), f'{metal}_block')
    for name in SPRITES:
        item_png(sprite(name), name)
    for face, theirs in FACES.items():
        D.png(recoloured(theirs), BATTERY + face)
    item_png(incomplete_battery_texture(4540), 'incomplete_' + BATTERY)


def items():
    """Every plain item this file adds."""
    out = [f'{metal}_{shape}' for metal in METALS for shape in ['ingot'] + FORMS[metal]]
    return out + ['solder_bar', 'solder_wire', 'bronze_mix', 'incomplete_' + BATTERY]


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for tool in TOOLS:
        D.item_model(f'bronze_{tool}', {'parent': 'minecraft:item/handheld',
                                        'textures': {'layer0': f'esoterra_core:item/bronze_{tool}'}})
    for metal in METALS:
        name = f'{metal}_block'
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    D.model(BATTERY, {'parent': 'minecraft:block/cube_column', 'textures': {
        'side': f'esoterra_core:block/{BATTERY}_side', 'end': f'esoterra_core:block/{BATTERY}_top',
        'particle': f'esoterra_core:block/{BATTERY}_side'}})
    D.states(BATTERY, {'variants': {'': {'model': f'esoterra_core:block/{BATTERY}'}}})
    D.item_model(BATTERY, {'parent': f'esoterra_core:block/{BATTERY}'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    # Power Grid's Battery adds what charge a broken one held to the item this drops
    for name in [f'{metal}_block' for metal in METALS] + [BATTERY]:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


def tags():
    for metal in METALS:
        D.add_tag('forge', 'items', f'ingots/{metal}', [f'esoterra_core:{metal}_ingot'])
        D.add_tag('forge', 'items', f'storage_blocks/{metal}', [f'esoterra_core:{metal}_block'])
        D.add_tag('forge', 'blocks', f'storage_blocks/{metal}', [f'esoterra_core:{metal}_block'])
        for shape in FORMS[metal]:
            D.add_tag('forge', 'items', {'nugget': 'nuggets', 'sheet': 'plates'}[shape] + f'/{metal}',
                      [f'esoterra_core:{metal}_{shape}'])
    D.add_tag('forge', 'items', 'ingots/solder', ['esoterra_core:solder_bar'])
    D.add_tag('forge', 'items', 'wires/solder', ['esoterra_core:solder_wire'])
    blocks = [f'esoterra_core:{metal}_block' for metal in METALS]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks + ['esoterra_core:' + BATTERY])
    # rough metal needs the pickaxe its metal's block needs; solder has no block, and any pickaxe mines it
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', blocks + [f'esoterra_core:rough_{m}' for m in METALS])
    # bronze tools are tools of their kind, and nothing needs bronze in particular (BronzeTools.BRONZE ranks after
    # flint, so it mines whatever flint did)
    for tool in TOOLS:
        D.add_tag('minecraft', 'items', KIND_TAGS[tool], [f'esoterra_core:bronze_{tool}'])
    D.add_tag('minecraft', 'items', 'cluster_max_harvestables', ['esoterra_core:bronze_pickaxe'])
    D.add_tag('esoterra_core', 'blocks', 'needs_bronze_tool', [])


def weapon_attributes():
    """Better Combat's moves for the sword, axe and pickaxe, where it is installed, as for the flint tools."""
    for tool in ('sword', 'axe', 'pickaxe'):
        G.write_json(G.data('esoterra_core', 'weapon_attributes', f'bronze_{tool}.json'), {'parent': 'bettercombat:' + tool})


def unlock(group, recipe, criterion, items_or_tag):
    gen_early.G = G
    gen_early.unlock(group, recipe, criterion, items_or_tag)


def recipes():
    item = G.item
    for metal in METALS:
        G.recipe(f'{metal}_block', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
            'key': {'I': {'tag': f'forge:ingots/{metal}'}}, 'result': item(f'esoterra_core:{metal}_block')})
        G.recipe(f'{metal}_ingot_from_block', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item(f'esoterra_core:{metal}_block')],
            'result': item(f'esoterra_core:{metal}_ingot', 9)})
        G.recipe(f'{metal}_nugget', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                     'ingredients': [item(f'esoterra_core:{metal}_ingot')],
                                     'result': item(f'esoterra_core:{metal}_nugget', 9)})
        G.recipe(f'{metal}_ingot_from_nuggets', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
            'key': {'N': item(f'esoterra_core:{metal}_nugget')}, 'result': item(f'esoterra_core:{metal}_ingot')})
    G.recipe('pressing/lead_sheet', {'type': 'create:pressing', 'ingredients': [{'tag': 'forge:ingots/lead'}],
                                     'results': [item('esoterra_core:lead_sheet')]})

    # ---- bronze: three copper to one tin, packed in clay and fired Hot (before iron), or alloyed in the crucible.
    # Since 0.92.0 the copper and tin are cast, melted in a crucible and poured, which a hand crank of stone does before
    # there is iron (gen_assets); the pack itself is the one firing into ingots left besides blister steel (Taran: "Turn
    # all ingot smelting recipes into crucible melting and casting recipes, except for blister steel and bronze"). No
    # heated mixer makes it any more (Taran: "Remove mixing recipes for brass and bronze")
    G.recipe('bronze_mix', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'tag': 'forge:ingots/copper'}] * 3 + [{'tag': 'forge:ingots/tin'}, item('minecraft:clay_ball')],
        'result': item('esoterra_core:bronze_mix')})
    G.firing('bronze_ingot_from_bronze_mix', item('esoterra_core:bronze_mix'), 'esoterra_core:bronze_ingot', 'hot', 400, count=4)
    alloying('bronze', [('copper', 270), ('tin', 90)], 'bronze', 360, 'searing', 80)
    # ---- solder: two parts tin to one of lead, Warm, drawn into wire on the Coil Winder, a bar into four
    alloying('solder', [('tin', 180), ('lead', 90)], 'solder', 270, 'warm', 40)
    G.recipe('coiling/solder_wire', {
        'type': 'esoterra_core:coiling', 'processingTime': 160, 'colour': '#c5c9cb',
        'ingredients': [{'tag': 'forge:ingots/solder'}], 'results': [item('esoterra_core:solder_wire', 4)]})

    # ---- bronze tools, in vanilla's shapes
    shapes = {'pickaxe': ['III', ' S ', ' S '], 'axe': ['II', 'IS', ' S'], 'shovel': ['I', 'S', 'S'],
              'hoe': ['II', ' S', ' S'], 'sword': ['I', 'I', 'S']}
    for tool, pattern in shapes.items():
        G.recipe('crafting/bronze_' + tool, {
            'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
            'key': {'I': {'tag': 'forge:ingots/bronze'}, 'S': {'tag': 'forge:rods/wooden'}},
            'result': item('esoterra_core:bronze_' + tool)})
        unlock('combat' if tool == 'sword' else 'tools', 'crafting/bronze_' + tool, 'has_bronze_ingot',
               {'tag': 'forge:ingots/bronze'})
        # the crucible melts a tool back into half its bronze, worn or not, as iron's
        G.melting(f'bronze_{tool}', item(f'esoterra_core:bronze_{tool}'), 'bronze', 45 * TOOL_INGOTS[tool])

    # ---- the lead-acid battery: on the line a Conductive Casing takes a lead sheet, litharge pasted on it, and
    # sulfuric acid, three cells' worth, as Power Grid's Battery takes copper, zinc and brine
    cell = item('esoterra_core:incomplete_' + BATTERY)
    G.recipe('sequenced_assembly/' + BATTERY, {
        'type': 'create:sequenced_assembly', 'ingredient': item('powergrid:conductive_casing'), 'loops': 3,
        'results': [item('esoterra_core:' + BATTERY)], 'transitionalItem': cell,
        'sequence': [{'type': 'create:deploying', 'ingredients': [cell, {'tag': 'forge:plates/lead'}],
                      'results': [cell]},
                     {'type': 'create:deploying', 'ingredients': [cell, item('esoterra_core:litharge')], 'results': [cell]},
                     {'type': 'create:filling',
                      'ingredients': [cell, {'fluid': 'esoterra_core:sulfuric_acid', 'amount': 250}], 'results': [cell]}]})


def alloying(name, fluids, result, amount, heat, time):
    """The crucible joins `fluids` into `result`, as gen_assets' alloying does for brass."""
    G.recipe('alloying/' + name, {
        'type': 'esoterra_core:alloying', 'fluids': [{'fluid': f'esoterra_core:molten_{m}', 'amount': a} for m, a in fluids],
        'items': [], 'result': {'fluid': f'esoterra_core:molten_{result}', 'amount': amount}, 'heat': heat, 'time': time})


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'item.esoterra_core.tin_ingot': 'Tin Ingot',
        'item.esoterra_core.tin_ingot.tooltip.summary': (
            'Soft and bright, and it _melts_ over a _campfire_. With _copper_ it makes _bronze_, with _lead_ '
            '_solder_.'),
        'item.esoterra_core.tin_nugget': 'Tin Nugget',
        'block.esoterra_core.tin_block': 'Block of Tin',
        'item.esoterra_core.lead_ingot': 'Lead Ingot',
        'item.esoterra_core.lead_ingot.tooltip.summary': (
            'Heavy and soft, and it _melts_ over a _campfire_. With _tin_ it makes _solder_; pressed into _sheets_ it '
            'makes the plates of a _Lead-Acid Battery_.'),
        'item.esoterra_core.lead_nugget': 'Lead Nugget',
        'item.esoterra_core.lead_sheet': 'Lead Sheet',
        'block.esoterra_core.lead_block': 'Block of Lead',
        'item.esoterra_core.bronze_mix': 'Bronze Mix',
        'item.esoterra_core.bronze_mix.tooltip.summary': (
            'Three _copper_ ingots and one of _tin_, cut up and packed in clay. Fired _Hot_, the tin melts and soaks '
            'into the copper: four _bronze ingots_, before there\'s any iron.'),
        'item.esoterra_core.bronze_ingot': 'Bronze Ingot',
        'item.esoterra_core.bronze_ingot.tooltip.summary': (
            'Copper hardened with tin. Its tools mine what _flint_ does, as fast, and last _three times_ as long. '
            '_Gold quartz_ and _diamonds_ still want _iron_.'),
        'item.esoterra_core.bronze_nugget': 'Bronze Nugget',
        'block.esoterra_core.bronze_block': 'Block of Bronze',
        'item.esoterra_core.solder_bar': 'Solder Bar',
        'item.esoterra_core.solder_bar.tooltip.summary': (
            'Two parts _tin_ to one of _lead_, alloyed _Warm_ in the _crucible_ and cast. The _Coil Winder_ draws it '
            'into _Solder Wire_.'),
        'item.esoterra_core.solder_wire': 'Solder Wire',
        'item.esoterra_core.solder_wire.tooltip.summary': (
            'What _Power Grid_\'s parts are soldered with: resistors, relays, gauges, diodes, transistors and chips.'),
        'block.esoterra_core.rough_solder.tooltip.summary': (
            'Molten solder that _set where it spilled_. Mine it for the solder back: a bar for every _90 mB_ in it; '
            'the rest is lost.'),
        'block.esoterra_core.' + BATTERY: 'Lead-Acid Battery',
        'block.esoterra_core.' + BATTERY + '.tooltip.summary': (
            'Power Grid\'s _Battery_ twice over, at any heat. It comes _empty_. Charged past _full_ it _gasses acid '
            'fog_, which stings and _rusts_ the metal round it, so cut the charge once it\'s full.'),
        'item.esoterra_core.incomplete_' + BATTERY: 'Incomplete Lead-Acid Battery',
        'esoterra_core.goggles.lead_acid_battery.charge': 'Charge: %s of %s Wh',
        'esoterra_core.goggles.lead_acid_battery.gassing': 'Gassing: charged past full',
    }
    for tool in TOOLS:
        text[f'item.esoterra_core.bronze_{tool}'] = 'Bronze ' + tool.capitalize()
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
