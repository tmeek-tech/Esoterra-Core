"""
The old metals (0.121.0), the first stage of the goal of collecting every element (design/periodic-table.md, stage 1;
Taran's go of 2026-12-10, "Start build 1"), on the picks of cards 17 to 23 (project memory, element-goal-stages-1-3):
silver, mercury, antimony, arsenic and bismuth, each known since antiquity or the Middle Ages and each won from
something the world already holds.

  silver      the lead galena gives carries silver, as real galena does: molten lead poured or piped into a Cupel
              (bone ash, from bones fired Hot, four pressed together) on anything Searing soaks away into it as
              litharge and leaves a bead of silver, a nugget an ingot, which flashes as the last lead goes (card 17).
              Spent after sixteen ingots, a cupel crushes back into two bone ash, never the lead
  mercury     cinnabar, vermilion crystals among the sulfur crusts round deep lava (OreBodies.cinnabar), roasted Hot,
              burns away into mercury vapour in the Furnace's tank; a steel condenser cools it into mercury, and what
              escapes is a poison cloud (card 18)
  arsenic     arsenopyrite, out of crystal pockets (gen_pockets), roasted Hot into hematite, gives off arsenic fumes,
              which settle out on a steel condenser's tubes as white arsenic; white arsenic fired Hot leaves grey
              arsenic. Fumes that escape poison and kill plants (card 18)
  antimony    stibnite, out of crystal pockets, melted Hot in a crucible with three iron nuggets: the iron takes its
              sulfur, as in the old precipitation process, and the antimony is cast
  bismuth     native bismuth, in thin veins under tin's hills, melts Warm and casts; 360 mB of it left in an
              unheated basin sets slowly into a Bismuth Crystal, a stair-stepped hopper crystal under a rainbow film of
              oxide, which sets down as a block and melts back into its bismuth (card 19)

Silver, antimony and bismuth come as ingots, nuggets and blocks (card 23); arsenic as its crystals; mercury as a liquid.
This file writes their models, recipes, tags, loot, Ponder structure and text; the textures of the Cupel, the spent
cupel, antimony's block and the bismuth crystal are art_old_metals.py's, the minerals' and powders' gen_chem_items.py's,
the molten metals gen_molten's (gen_assets' MOLTEN), the ore gen_ores.py's (cinnabar), and the fluids gen_fluids'.
gen_assets.py calls run() after gen_silicon, passing itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

METALS = ['silver', 'antimony', 'bismuth']
# nine shades each, darkest first, for Create's drawing of ingots and nuggets: silver a bright warm white, brighter than
# tin; antimony a bluish silver, bluer than zinc; bismuth a pinkish silver
SHADES = {
    'silver': [(0x55, 0x54, 0x50), (0x6F, 0x6E, 0x69), (0x8B, 0x8A, 0x85), (0xA6, 0xA5, 0xA0), (0xBF, 0xBE, 0xB9),
               (0xD5, 0xD4, 0xCF), (0xE6, 0xE5, 0xE1), (0xF2, 0xF1, 0xEE), (0xFC, 0xFC, 0xFA)],
    'antimony': [(0x40, 0x45, 0x50), (0x54, 0x5A, 0x67), (0x6A, 0x71, 0x7F), (0x81, 0x89, 0x97), (0x99, 0xA1, 0xAF),
                 (0xB1, 0xB8, 0xC5), (0xC6, 0xCC, 0xD7), (0xD8, 0xDD, 0xE6), (0xE8, 0xEC, 0xF2)],
    'bismuth': [(0x4C, 0x40, 0x46), (0x62, 0x55, 0x5B), (0x7A, 0x6B, 0x72), (0x93, 0x83, 0x8A), (0xAC, 0x9C, 0xA2),
                (0xC2, 0xB3, 0xB8), (0xD5, 0xC8, 0xCC), (0xE4, 0xDA, 0xDD), (0xF1, 0xEA, 0xEC)],
}
# the blocks of silver and bismuth as vanilla's iron and gold blocks are drawn, in their colours (gen_colours.restyle),
# as tin's and lead's are vanilla's copper and netherite blocks; antimony's is drawn by hand (art_old_metals)
RESTYLED = {'silver': ('minecraft:block/iron_block', 1.0), 'bismuth': ('minecraft:block/gold_block', 0.9)}
# the minerals, powders and crystals, drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['cinnabar', 'arsenopyrite', 'stibnite', 'native_bismuth', 'white_arsenic', 'arsenic', 'bone_ash']
# the soak states of a cupel (CupelBlock.SOAK): fresh, two stains, spent
SOAKS = range(4)
CUPEL_LIFE_INGOTS = 16


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    ponder_schematics()
    lang()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    import gen_colours
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for name in DRAWN:
        item_png(gen_chem_items.texture(name), name)
    for metal in METALS:
        for shape in ('ingot', 'nugget'):
            item_png(G.create_item_texture(shape, SHADES[metal]), f'{metal}_{shape}')
    for metal, (drawing, contrast) in RESTYLED.items():
        D.png(gen_colours.restyle(gen_colours.texture(drawing), G.PALETTES[metal][0], contrast), f'{metal}_block')


def items():
    """Every plain item this file adds."""
    return DRAWN + ['spent_cupel'] + [f'{metal}_{shape}' for metal in METALS for shape in ('ingot', 'nugget')]


# ------------------------------------------------------------------------------------------------ models

def face(tex, cull=None, uv=None):
    f = {'texture': tex}
    if cull:
        f['cullface'] = cull
    if uv:
        f['uv'] = uv
    return f


def box(frm, to, faces):
    return {'from': frm, 'to': to, 'faces': faces}


SIDES = ('north', 'south', 'east', 'west')


def cupel_elements():
    """
    The dish, 10 x 10 and 4 high (CupelBlock.DISH): a slab two high, and a rim two high round a 6 x 6 hollow
    (CupelBlock.HOLLOW). The rim's north and south runs are its full width; its west and east ones sit between them, so
    no faces of the rim lie on each other.
    """
    slab = box([3, 0, 3], [13, 2, 13], dict({s: face('#side') for s in SIDES}, up=face('#top'),
                                            down=face('#side', 'down')))
    rims = []
    for frm, to, inner in (([3, 2, 3], [13, 4, 5], 'south'), ([3, 2, 11], [13, 4, 13], 'north')):
        faces = {s: face('#side') for s in SIDES}
        faces['up'] = face('#top')
        rims.append(box(frm, to, faces))
    for frm, to in (([3, 2, 5], [5, 4, 11]), ([11, 2, 5], [13, 4, 11])):
        rims.append(box(frm, to, {'east': face('#side'), 'west': face('#side'), 'up': face('#top')}))
    return [slab] + rims


# a small block drawn larger in the hand and the inventory, as vanilla's candles and flower pots are
SMALL_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 2.5, 0], 'scale': [1.0, 1.0, 1.0]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.9, 0.9, 0.9]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 3, 0], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 3, 0], 'scale': [0.6, 0.6, 0.6]},
}


def crystal_elements():
    """The bismuth crystal's boxes, as BismuthCrystalBlock.BOXES has them: a slab two high, 12 across, then three square
    rings, each two higher, round a hollow that narrows as it goes down (walls 5, 4 and 2 px thick from the bottom).
    A ring's west and east runs sit between its north and south ones, and nothing has a bottom but the slab, so no two
    faces lie on each other."""
    o = 2
    out = [box([o, 0, o], [16 - o, 2, 16 - o], dict({s: face('#crystal') for s in SIDES}, up=face('#crystal'),
                                                     down=face('#crystal', 'down')))]
    for y0, y1, i in ((2, 4, 7), (4, 6, 6), (6, 8, 4)):
        full = {s: face('#crystal') for s in SIDES}
        full['up'] = face('#crystal')
        out.append(box([o, y0, o], [16 - o, y1, i], dict(full)))
        out.append(box([o, y0, 16 - i], [16 - o, y1, 16 - o], dict(full)))
        ends = {'east': face('#crystal'), 'west': face('#crystal'), 'up': face('#crystal')}
        out.append(box([o, y0, i], [i, y1, 16 - i], dict(ends)))
        out.append(box([16 - i, y0, i], [16 - o, y1, 16 - i], dict(ends)))
    return out


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for metal in METALS:
        name = f'{metal}_block'
        D.model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        D.states(name, {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    # the cupel, in each of its stains
    for soak in SOAKS:
        D.model(f'cupel_{soak}', {
            'parent': 'minecraft:block/block', 'display': SMALL_DISPLAY,
            'textures': {'top': f'esoterra_core:block/cupel_top_{soak}', 'side': f'esoterra_core:block/cupel_side_{soak}',
                         'particle': f'esoterra_core:block/cupel_side_{soak}'},
            'elements': cupel_elements()})
    D.states('cupel', {'variants': {f'soak={soak}': {'model': f'esoterra_core:block/cupel_{soak}'} for soak in SOAKS}})
    D.item_model('cupel', {'parent': 'esoterra_core:block/cupel_0'})
    # the bismuth crystal
    D.model('bismuth_crystal', {
        'parent': 'minecraft:block/block',
        'display': dict(SMALL_DISPLAY, gui={'rotation': [30, 225, 0], 'translation': [0, 1, 0],
                                            'scale': [0.8, 0.8, 0.8]}),
        'textures': {'crystal': 'esoterra_core:block/bismuth_crystal', 'particle': 'esoterra_core:block/bismuth_crystal'},
        'elements': crystal_elements()})
    D.states('bismuth_crystal', {'variants': {'': {'model': 'esoterra_core:block/bismuth_crystal'}}})
    D.item_model('bismuth_crystal', {'parent': 'esoterra_core:block/bismuth_crystal'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    # the cupel works out its own drops (CupelBlock.getDrops: a spent cupel once any lead has soaked in, and the bead);
    # its table is what a fresh one drops, for anything that reads tables
    for name in [f'{metal}_block' for metal in METALS] + ['cupel', 'bismuth_crystal']:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    for metal in METALS:
        D.add_tag('forge', 'items', f'ingots/{metal}', m([f'{metal}_ingot']))
        D.add_tag('forge', 'items', f'nuggets/{metal}', m([f'{metal}_nugget']))
        for kind in ('items', 'blocks'):
            D.add_tag('forge', kind, f'storage_blocks/{metal}', m([f'{metal}_block']))
            D.add_tag('forge', kind, 'storage_blocks', m([f'{metal}_block']))
    D.add_tag('forge', 'items', 'ingots', m([f'{metal}_ingot' for metal in METALS]))
    D.add_tag('forge', 'items', 'nuggets', m([f'{metal}_nugget' for metal in METALS]))
    blocks = m([f'{metal}_block' for metal in METALS])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks + m(['cupel', 'bismuth_crystal']))
    # rough metal needs the pickaxe its metal's block needs, as tin's and lead's
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', blocks + m([f'rough_{metal}' for metal in METALS]))
    D.add_tag('minecraft', 'items', 'beacon_payment_items', m(['silver_ingot']))
    D.add_tag('forge', 'items', 'gems/cinnabar', m(['cinnabar']))
    D.add_tag('forge', 'items', 'gems', m(['cinnabar']))
    D.add_tag('forge', 'items', 'dusts/bone_ash', m(['bone_ash']))
    D.add_tag('forge', 'items', 'dusts', m(['bone_ash']))


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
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

    # ---- silver: bones fired Hot into bone ash, four pressed into a cupel; a spent one crushes back into half its ash
    G.firing('bone_ash', item('minecraft:bone'), 'esoterra_core:bone_ash', 'hot', 100)
    G.recipe('crafting/cupel', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['AA', 'AA'],
        'key': {'A': item('esoterra_core:bone_ash')}, 'result': item('esoterra_core:cupel')})
    G.recipe('crushing/spent_cupel', {
        'type': 'create:crushing', 'ingredients': [item('esoterra_core:spent_cupel')], 'processingTime': 100,
        'results': [item('esoterra_core:bone_ash', 2)]})

    # ---- mercury: cinnabar roasted Hot burns away, its mercury going off as vapour into the Furnace's tank
    G.write_json(G.data('esoterra_core', 'recipes', 'firing', 'cinnabar.json'), {
        'type': 'esoterra_core:firing', 'ingredient': item('esoterra_core:cinnabar'), 'heat': 'hot', 'time': 200,
        'byproduct': fluid('mercury_vapour', 100)})

    # ---- arsenic: arsenopyrite roasted Hot into hematite, giving off its arsenic as fumes; the white arsenic a steel
    # condenser settles out of them fired Hot leaves grey arsenic, the fire's carbon taking its oxygen
    G.firing('hematite_from_arsenopyrite', item('esoterra_core:arsenopyrite'), 'esoterra_core:hematite', 'hot', 200,
             byproduct=('esoterra_core:arsenic_fumes', 100))
    G.firing('arsenic', item('esoterra_core:white_arsenic'), 'esoterra_core:arsenic', 'hot', 200)

    # ---- antimony: stibnite melted Hot with three iron nuggets, the iron taking its sulfur (Sb2S3 + 3 Fe -> 2 Sb +
    # 3 FeS), as antimony was won by precipitation from the Middle Ages on
    G.recipe('alloying/antimony', {
        'type': 'esoterra_core:alloying', 'fluids': [],
        'items': [{'ingredient': item('esoterra_core:stibnite'), 'count': 1},
                  {'ingredient': item('minecraft:iron_nugget'), 'count': 3}],
        'result': fluid('molten_antimony', 90), 'heat': 'hot', 'time': 80})

    # ---- bismuth: native bismuth melts Warm; set slowly, 360 mB of it grows a crystal, which melts back
    G.melting('native_bismuth', item('esoterra_core:native_bismuth'), 'bismuth', 90)
    G.melting('bismuth_crystal', item('esoterra_core:bismuth_crystal'), 'bismuth', 360)
    G.recipe('settling/bismuth_crystal', {
        'type': 'esoterra_core:settling', 'processingTime': 600, 'ingredients': [fluid('molten_bismuth', 360)],
        'results': [item('esoterra_core:bismuth_crystal')]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    cupel/cupel, looked at from the north-west: on the Hearth's floor a fed Blaze Burner at (2,1,2) with a Cupel on it,
    and east of it a crucible on a campfire, its lip to the west over the cupel, tipped by a hand crank through a shaft
    on its south side, the shaft on mud brick; a block of bone and a barrel with a lantern on it to the south-west. The
    scene pours an ingot's worth of lead into the cupel and soaks it away a step at a time (CupelScenes).
    """
    b = {}
    G.plate(b, 5, 'hearth')
    b[(2, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
    b[(2, 2, 2)] = ('esoterra_core:cupel', {'soak': '0'})
    b[(3, 1, 2)] = ('minecraft:campfire', {'facing': 'west', 'lit': 'true', 'signal_fire': 'false',
                                           'waterlogged': 'false'})
    b[(3, 2, 2)] = ('esoterra_core:crucible', {'facing': 'west', 'formed': 'false'})
    b[(3, 2, 3)] = ('create:shaft', {'axis': 'z', 'waterlogged': 'false'})
    b[(3, 2, 4)] = ('create:hand_crank', {'facing': 'south', 'waterlogged': 'false'})
    G.prop(b, (3, 1, 3), ('minecraft:mud_bricks', {}))
    G.prop(b, (0, 1, 4), ('minecraft:bone_block', {'axis': 'y'}))
    G.prop(b, (1, 1, 4), G.barrel())
    G.prop(b, (1, 2, 4), G.lantern())
    G.save_structure('cupel/cupel', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        # the minerals
        'item.esoterra_core.cinnabar': 'Cinnabar',
        'item.esoterra_core.cinnabar.tooltip.summary': (
            "_Mercury's_ ore, vermilion: among the _sulfur_ crusts round lava deep underground. _Roasted Hot_, it "
            'burns away into _mercury vapour_, which a _steel condenser_ cools into mercury.'),
        'item.esoterra_core.arsenopyrite': 'Arsenopyrite',
        'item.esoterra_core.arsenopyrite.tooltip.summary': (
            'Silver-white prisms from _crystal pockets_ under _mountains_, _hills_, _savannas_ and _jungles_: follow loose '
            'ones _uphill_. _Roasted Hot_ into _hematite_, it gives off _arsenic fumes_.'),
        'item.esoterra_core.stibnite': 'Stibnite',
        'item.esoterra_core.stibnite.tooltip.summary': (
            'Long steel-grey blades from _crystal pockets_ under _forests_, _taiga_, _plains_ and _swamps_: follow loose '
            'ones _uphill_. Melted _Hot_ in a _crucible_ with _three iron nuggets_, the iron takes its sulfur and leaves '
            '_antimony_.'),
        'item.esoterra_core.native_bismuth': 'Native Bismuth',
        'item.esoterra_core.native_bismuth.tooltip.summary': (
            'Bismuth as the ground made it, silver-pink feathers tarnished in every colour, from _crystal pockets_ under '
            '_hills_, _mountains_ and _taiga_: follow loose ones _uphill_. It _melts Warm_.'),
        # arsenic
        'item.esoterra_core.white_arsenic': 'White Arsenic',
        'item.esoterra_core.white_arsenic.tooltip.summary': (
            "Arsenic's oxide, settled out of _arsenic fumes_ on a _steel condenser_'s cold tubes. _Fired Hot_, the "
            "fire's carbon takes its oxygen and leaves _arsenic_."),
        'item.esoterra_core.arsenic': 'Arsenic',
        'item.esoterra_core.arsenic.tooltip.summary': (
            'Grey arsenic: brittle crystals with a metal shine, what _white arsenic_ leaves _fired Hot_.'),
        # the cupel
        'item.esoterra_core.bone_ash': 'Bone Ash',
        'item.esoterra_core.bone_ash.tooltip.summary': (
            'Bones _fired Hot_, white and chalky. Four pressed together make a _Cupel_, as assayers\' cupels always '
            'were.'),
        'block.esoterra_core.cupel': 'Cupel',
        'block.esoterra_core.cupel.tooltip.summary': (
            'A little dish of _bone ash_ for parting _silver_ from _lead_. Set it on anything _Searing_ and pour or pipe '
            '_molten lead_ in: the lead soaks away and leaves a _bead_ of silver, a nugget an ingot.'),
        'block.esoterra_core.cupel.tooltip.condition1': 'Heat',
        'block.esoterra_core.cupel.tooltip.behaviour1': (
            'Anything _Searing_ under it: a fed _Blaze Burner_, a _soul campfire_ or a _Beehive Oven_ burning coke. '
            'Searing soaks an ingot\'s worth of lead away in _ten seconds_, _Blazing_ in five.'),
        'block.esoterra_core.cupel.tooltip.condition2': 'Life',
        'block.esoterra_core.cupel.tooltip.behaviour2': (
            f'It soaks up _{CUPEL_LIFE_INGOTS} ingots_ of lead, staining orange as it goes, then it\'s _spent_. An '
            '_empty hand_ or a _funnel_ takes the bead once the last of the lead is gone.'),
        'item.esoterra_core.spent_cupel': 'Spent Cupel',
        'item.esoterra_core.spent_cupel.tooltip.summary': (
            'A cupel stained with litharge: one that has taken any lead is this once mined. _Crushed_, it gives back '
            'some of its _bone ash_, but not the lead.'),
        'esoterra_core.goggles.cupel.lead': 'Lead: %s of %s mB',
        'esoterra_core.goggles.cupel.soaked': 'Soaked up %s of %s mB of lead',
        'esoterra_core.goggles.cupel.bead_under': 'A bead of %s silver nuggets under the lead',
        'esoterra_core.goggles.cupel.bead': 'A bead of %s silver nuggets: take it',
        'esoterra_core.goggles.cupel.spent': 'Spent: it takes no more lead',
        'esoterra_core.jei.cupellation': 'Cupellation',
        'esoterra_core.jei.cupellation.spent': 'What a cupel is left as once %s ingots of lead have soaked into it',
        # the metals
        'item.esoterra_core.silver_ingot': 'Silver Ingot',
        'item.esoterra_core.silver_ingot.tooltip.summary': (
            'Bright white, and softer than copper. A _Cupel_ wins it from _lead_, a nugget for every ingot.'),
        'item.esoterra_core.silver_nugget': 'Silver Nugget',
        'block.esoterra_core.silver_block': 'Block of Silver',
        'item.esoterra_core.antimony_ingot': 'Antimony Ingot',
        'item.esoterra_core.antimony_ingot.tooltip.summary': (
            'Bluish silver, and so brittle it shatters under a hammer. Its cast face shows a fern of crystals.'),
        'item.esoterra_core.antimony_nugget': 'Antimony Nugget',
        'block.esoterra_core.antimony_block': 'Block of Antimony',
        'item.esoterra_core.bismuth_ingot': 'Bismuth Ingot',
        'item.esoterra_core.bismuth_ingot.tooltip.summary': (
            'Pinkish silver and brittle. It _melts Warm_; left to set slowly in an _unheated basin_, it grows a '
            '_crystal_.'),
        'item.esoterra_core.bismuth_nugget': 'Bismuth Nugget',
        'block.esoterra_core.bismuth_block': 'Block of Bismuth',
        'block.esoterra_core.bismuth_crystal': 'Bismuth Crystal',
        'block.esoterra_core.bismuth_crystal.tooltip.summary': (
            '_360 mB_ of _molten bismuth_ left to set slowly in an _unheated basin_: its edges grow faster than its '
            'faces, in steps, under a film of oxide thin enough to show every colour. It _melts_ back into its '
            'bismuth.'),
        # the fumes
        'entity.esoterra_core.mercury_vapour_cloud': 'Mercury Vapour',
        'entity.esoterra_core.arsenic_fume_cloud': 'Arsenic Fumes',
        'esoterra_core.goggles.steel_condenser.settled': 'Settled out: %s %s',
    }
    for metal in METALS:
        text[f'block.esoterra_core.rough_{metal}.tooltip.summary'] = (
            f'Molten {metal} that _set where it spilled_. Mine it for the {metal} back: an ingot for every _90 mB_ in '
            'it, the rest as nuggets.')
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
