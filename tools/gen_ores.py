"""
Realistic ores (0.42.0, Taran's ask of 2026-11-27, design/realistic-ores.md): real minerals for the metals the mod
uses, each with an ore block for every rock it occurs in, drawn on that rock's own texture, so a deposit matches the
stone round it wherever it runs (vanilla's, Create's, and Exploration Remix's layers, which are built of them).
gen_assets.py calls run() after gen_early, passing itself; this file adds to the lang and tag files written before it
and owns the files of its own blocks and items.

Which minerals occur in which rocks is read from Mineral.java and Host.java, so the Java stays the one list. Each
mineral is drawn in its real habit: bog iron as rusty nodules, hematite in steel-grey and red bands (earthy red specks
in sandstone and terracotta), magnetite as black octahedra, malachite in green banded crusts, chalcopyrite as brassy
grains with a blue-purple tarnish, native copper branching, sphalerite as resinous brown crystals, gold in a vein of
milky quartz, ilmenite as black plates, pyrite as brassy cubes, sulfur as yellow crusts.

Processing (Taran's card: each its own way): the oxides fire Searing into a bloom as raw iron does; malachite and
native copper are copper as raw copper is; the sulfides are roasted Hot first, giving off sulfur dioxide (chalcopyrite
into copper matte, sphalerite into zinc calcine, pyrite into hematite); gold quartz is gold as raw gold is; ilmenite
crushes into black sand. Tags give the crucible's melting to the minerals that are raw ore as vanilla's are (and
until 0.87.0 Create's crushing, into its crushed ores), and leave the sulfides out of them so they must be roasted.

The world generation is OreBodies.java's: this writes its feature, the biome tags that say where each kind of body
goes, and takes vanilla's iron, copper and gold ores and Create's zinc ore out of the overworld (Taran's card: replace
them). Washing red sand no longer turns up bauxite (the card on old sources): bauxite is mined now.

0.44.0 (Taran's answer on which minerals: coal, lapis and diamonds too): coal in flat seams through the rock laid down
as sediment, drawn as black bands along the seam (a seam's block shows its bedding on top); lapis lazuli as blue
patches flecked with pyrite in white marble (calcite); diamonds as pale crystals in kimberlite, a dark blue-grey rock
of its own, which crushes into gravel and now and then a diamond. They drop vanilla's coal, lapis and diamonds, and
vanilla's coal, lapis and diamond ores leave the overworld as the metals' did.

0.44.1 (Taran's ask: a few texture variations for each ore, so they look less repetitive): every ore block, and the
four rocks of the mod's own, has four looks, and its blockstate picks one at random for each block, as vanilla's stone
does. Each look is drawn with as much mineral as the first, in other places, on the rock as it shows next to it: stone
and deepslate mirrored on two of the four as vanilla mirrors them, and Create's natural stones on their own four
textures. The first look is each block's 0.44.0 texture, except coal's, whose seam now meets every block's sides at the
same rows so that any look joins any other into one layer.

0.45.0 (Taran's ask: tin and lead as their real ores, and uses for them): cassiterite, tin's ore, as squat dark brown
crystals in steep lodes in and round granite, and as stream tin's rounded pebbles in the sand and gravel under some
rivers (sand is a rock an ore sits in now); galena, lead's ore, as lead-grey cubes in pods with sphalerite through
limestone and in veins of its own. Cassiterite fires Hot into tin. Galena is a sulfide, so it is roasted Hot into
litharge, giving off sulfur dioxide, and the litharge fires Hot into lead. Neither is raw ore: cassiterite does not melt
into tin unless the fire's carbon takes its oxygen, so the crucible does not melt it, and Create's own crushing of tin
and lead ores (keyed on forge:ores/tin and forge:ores/lead, which these are) is off for this mod's crushing of them.

0.54.0 (Taran's ask: a reason to go back to the moon): armalcolite, the moon's own titanium ore, richer than ilmenite,
in the hearts of the ilmenite beds under its dark plains (MoonTerrain.bed), so in smooth basalt alone: slender
grey-brown laths with a bronze shine along one side. It crushes straight into rutile.

0.61.1 (Taran: the ores' items "just recolored copies of existing items", to be "unique and recognizable as what they
are"): bog iron, hematite, pyrite, galena, cassiterite, ilmenite, sphalerite, copper matte and chalcopyrite are drawn
pixel by pixel in gen_ore_items.py; gold quartz keeps 0.52.2's drawing, as Taran asked. 0.93.0 draws magnetite,
malachite and armalcolite there too (Taran: "recognizable as what they are").

0.87.0 (Taran: "Replace or remove Create's crushed raw ores"): they are gone (crushed_ores), and JEI leaves them out
with the raw ores (compat/Leftovers.java). What they did goes on: vanilla's and Create's old ore blocks crush into the
minerals that replaced them, gold quartz crushes straight into gold nuggets and quartz, the iron minerals fire into two
blooms at Blazing, and Power Grid's electromagnet pulls magnetite's iron out as nuggets. Washing crushed ore into
nuggets, iron's way round the bloom, goes with them.

0.91.0 (Taran: "Can you move the nether quartz veins to the Progression Remix mod and add crimsite nether quartz?"):
nether quartz in Create's crimsite, the ore of the Nether's quartz veins, which run as crimsite through the netherrack
(NetherQuartzVeins.java, moved here from Exploration Remix 0.33.3 to 0.36.1): drawn as NETHER_QUARTZ_LOOK says (vanilla's
own shards on the crimsite by default), dropping vanilla's quartz with vanilla's experience, and crushed as Create
crushes vanilla's nether quartz ore. This writes the veins' feature, the tag of what they cut (netherrack alone) and
takes vanilla's scattered nether quartz out of the Nether (Taran's card: the veins alone).

0.92.0 (Taran: "Turn all ingot smelting recipes into crucible melting and casting recipes, except for blister steel and
bronze"): no mineral fires into an ingot. Each melts in the crucible at its metal's heat, or at the heat it fired at if
that was hotter (cassiterite and litharge Hot, copper matte and zinc calcine Searing), and the metal is poured; what was
roasted first (chalcopyrite, sphalerite, galena) still roasts in the Furnace. A hand crank of stone tips a crucible, so
copper and tin are poured, and bronze packed from them, before there is iron.

0.158.0 (the UV Lamp; Taran, 2026-12-28: "it would be fun to add a UV light to the game if any of the minerals
fluoresce"): scheelite and powellite, tungsten's and molybdenum's calcium salts, in ores drawn as the plain rock they are
in (HIDDEN): their blockstates are the rock's own, so each block of ore picks the same look its rock would there, and
what a lamp shows on them is a picture of the glow alone (gen_uv.py). In a slot an ore is drawn as the lamp shows it, or
it could not be told from a stone there either. And willemite, green zinc ore in marble with black franklinite, as at
Franklin, New Jersey.

0.159.0 (Esoterra: Depths' painted caves): the ores of dry rock (hematite, malachite, coal, carnotite, and gold quartz) in
five more rocks, smooth sandstone, smooth red sandstone and pink, magenta and light blue terracotta. Depths 0.46.3 lays
the rock round its caves under deserts and badlands in coloured layers, half of them of these, and a coal seam or a red
bed stopped at each.

0.163.0 (Taran, 2026-12-28: "refine ... the way Core's ores look when exposed to the surface"): the ores a hillside or a
cliff can cut open (Mineral.outcrops()) have a second, lean look, the state lean=true, which world generation lays round
the edges of a patch in the open so that it fades into its rock (Body.outcrop): the same drawing with more than half its
grains left out. Coal's is its seam pinched to a third of its height, and bauxite's is earth, reddened in places, with a
few of its round grains.

0.169.0 (Taran, 2026-12-31: "make sphalerite the only mineral that comes out of sphalerite ore ... Likewise for any other
ores with secondary minerals", and "give them sources. I'm not sure if all of them have an ore in real life"): an ore block
gives its own mineral, mined or crushed, and nothing else. From 0.116.0 to 0.168.0 thirteen minerals had no source but the
odd one that came up with another's ore, as real veins hold them together (fluorite, barite and celestine with zinc and
lead, bismuth and wolframite with tin, heavy sand and columbite with stream tin, molybdenite with copper, arsenopyrite,
stibnite and calaverite with gold quartz, borax and sylvite with rock salt). Each has an ore of its own now, in the rock
the real one is dug from, and a kind of body of its own in Formation.java. Their items are drawn and named where they are
used (gen_silicon, gen_old_metals, gen_earths, gen_refinery, gen_hard_metals, gen_rare_earths). Emeralds, which spodumene's
ore gave now and then, have vanilla's own ore.

0.170.0 (Taran, 2026-12-31: "I didn't want to add ore that the player wouldn't care about ... Are you able to make the
useless ores like a treasure hunt?"): the eight of the thirteen that a player has little use for (native bismuth,
calaverite, wolframite, arsenopyrite, molybdenite, stibnite, barite and celestine) lie in no body of ore any more. Their ore
blocks are still written here, and are found only round their crystal pockets (gen_pockets.py, pockets/PocketStructure.java).
"""
import json
import math
import os
import random
import re

from PIL import Image, ImageOps

import gen_colours as C
import gen_decor as D

G = None  # gen_assets, set by run()

JAVA = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'java', 'com',
                    'mcremix', 'ores')


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    crushed_ores()
    worldgen()
    lang()


# ------------------------------------------------------------------------------------------------ the Java's lists

def read_hosts():
    """Host.java's rocks in order: id -> (block id, look, soft)."""
    src = open(os.path.join(JAVA, 'Host.java')).read()
    hosts = {}
    for m in re.finditer(r'^\t([A-Z_]+)\("(\w+)", "([\w:]+)", \(\) -> Blocks\.\w+,\s*Look\.(\w+)(, true)?', src,
                         re.M):
        hosts[m.group(2)] = (m.group(3), m.group(4), bool(m.group(5)))
    return hosts


def read_minerals():
    """Mineral.java's minerals in order: id -> (tier, drop, min, max, [host ids])."""
    src = open(os.path.join(JAVA, 'Mineral.java')).read()
    body = src[src.index('public enum Mineral {'):src.index(';', src.index('public enum Mineral {'))]
    minerals = {}
    for m in re.finditer(r'([A-Z_]+)\("(\w+)", Tier\.(\w+), "([\w:]+)", (\d+), (\d+),([^)]*)\)', body):
        hosts = [h.strip().lower() for h in m.group(7).split(',') if h.strip()]
        minerals[m.group(2)] = (m.group(3), m.group(4), int(m.group(5)), int(m.group(6)), hosts)
    return minerals


def read_hidden():
    """The minerals whose ores are drawn as their rock (Mineral.hidden())."""
    src = open(os.path.join(JAVA, 'Mineral.java')).read()
    body = src[src.index('public boolean hidden()'):]
    return [name.lower() for name in re.findall(r'this == ([A-Z_]+)', body[:body.index('}')])]


def read_outcrops():
    """The minerals whose ores have a lean look, for the edges of what shows in the open (Mineral.outcrops())."""
    src = open(os.path.join(JAVA, 'Mineral.java')).read()
    body = src[src.index('public boolean outcrops()'):]
    never = [name.lower() for name in re.findall(r'this == ([A-Z_]+)', body[:body.index('}')])]
    assert 'hidden()' in body[:body.index('}')] and set(never) <= set(MINERALS), never
    return [m for m in MINERALS if m not in never and m not in HIDDEN]


HOSTS = read_hosts()
MINERALS = read_minerals()
HIDDEN = read_hidden()
OUTCROPS = read_outcrops()
assert len(HOSTS) == 41 and len(MINERALS) == 42, (len(HOSTS), len(MINERALS))
assert len(HIDDEN) == 2 and set(HIDDEN) <= set(MINERALS), HIDDEN
assert len(OUTCROPS) == 31, OUTCROPS


def block_id(mineral, host):
    return f'{mineral}_ore' if host == 'stone' else f'{host}_{mineral}_ore'


def ore_blocks(mineral=None):
    return [block_id(m, h) for m, (_, _, _, _, hosts) in MINERALS.items() if mineral in (None, m) for h in hosts]


# the minerals that are items of their own (sulfur's is the sulfur works' item)
ITEMS = ['bog_iron', 'hematite', 'magnetite', 'malachite', 'chalcopyrite', 'copper_matte', 'native_copper',
         'sphalerite', 'zinc_calcine', 'gold_quartz', 'ilmenite', 'pyrite', 'cassiterite', 'galena', 'litharge',
         'armalcolite', 'scheelite', 'powellite', 'willemite']
OWN_ROCKS = ['bauxite_ore', 'rock_salt', 'kimberlite', 'pegmatite', 'vein_quartz']
# how many looks each ore block and own rock has, one picked at random for each block
VARIANTS = 4
# rocks whose vanilla blockstate shows them mirrored on half their blocks
MIRRORED = {'stone', 'deepslate'}


def variant(name, k, lean=False):
    """The k-th look's model or texture name: the first look keeps the block's own name."""
    if lean:
        name += '_lean'
    return name if k == 0 else f'{name}_{k}'


# each rock's own textures: one for every face, side and end, or sandstone's top, side and bottom
VANILLA_TEX = {'dripstone': 'dripstone_block', 'smooth_sandstone': 'sandstone_top',
               'smooth_red_sandstone': 'red_sandstone_top'}
CREATE_TEX = {'limestone': 'palettes/stone_types/limestone', 'asurine': 'palettes/stone_types/natural/asurine_0',
              'crimsite': 'palettes/stone_types/natural/crimsite_0', 'ochrum': 'palettes/stone_types/natural/ochrum_0',
              'veridium': 'palettes/stone_types/natural/veridium_0', 'scorchia': 'palettes/stone_types/scorchia',
              'scoria': 'palettes/stone_types/scoria'}
# rocks laid down as sediment, where hematite is the red of the rock rather than steel-grey bands through it
SEDIMENT = {'sandstone', 'red_sandstone', 'terracotta', 'white_terracotta', 'orange_terracotta', 'yellow_terracotta',
            'red_terracotta', 'brown_terracotta', 'light_gray_terracotta', 'limestone', 'ochrum', 'calcite',
            'dripstone', 'smooth_sandstone', 'smooth_red_sandstone', 'pink_terracotta', 'magenta_terracotta',
            'light_blue_terracotta'}


def host_faces(host, k=0):
    """face -> texture image for a rock's k-th look: 'all', or 'side' and 'end', or 'top', 'side' and 'bottom'. The
    rock as it shows on the blocks round an ore: Create's natural stones in their four textures, stone and deepslate
    mirrored on every other look as vanilla mirrors them, the rest as they are."""
    look = HOSTS[host][1]
    if host == 'kimberlite':
        return {'all': kimberlite_texture(k)}
    if host == 'pegmatite':
        return {'all': pegmatite_texture(k)}
    if host == 'rock_salt':
        return {'all': rock_salt_texture(k)}
    if host == 'vein_quartz':
        return {'all': vein_quartz_texture(k)}
    if host in CREATE_TEX:
        path = CREATE_TEX[host]
        if path.endswith('_0'):
            path = path[:-1] + str(k % 4)
        return {'all': C.jar_png(C.CREATE, f'assets/create/textures/block/{path}.png')}
    name = VANILLA_TEX.get(host, host)
    tex = lambda n: C.jar_png(C.MC, f'assets/minecraft/textures/block/{n}.png')
    if look in ('COLUMN', 'PILLAR'):
        return {'side': tex(name if look == 'COLUMN' else name + '_side'), 'end': tex(name + '_top')}
    if look == 'SANDSTONE':
        return {'top': tex(name + '_top'), 'side': tex(name), 'bottom': tex(name + '_bottom')}
    img = tex(name)
    return {'all': ImageOps.mirror(img) if host in MIRRORED and k % 2 else img}


# ------------------------------------------------------------------------------------------------ drawing

# each mineral's colours, darkest first
PAL = {
    # vein quartz's grain, darkest first, and its facets: the crack, a facet's foot, its face and its lit edge
    'vein_quartz': [(208, 212, 219), (218, 221, 227), (226, 229, 234), (232, 235, 239)],
    'vein_quartz_facets': [(188, 193, 205), (206, 211, 221), (239, 242, 246), (252, 253, 255)],
    'bog_iron': [(54, 29, 13), (88, 49, 21), (122, 71, 31), (154, 97, 45), (184, 126, 66)],
    'hematite_grey': [(34, 34, 40), (58, 58, 66), (88, 88, 100), (138, 138, 152)],
    'hematite_red': [(78, 22, 16), (112, 34, 24), (146, 50, 34), (176, 72, 50)],
    'magnetite': [(16, 16, 19), (30, 30, 36), (54, 56, 64), (128, 134, 150)],
    'malachite': [(12, 62, 40), (24, 100, 63), (42, 140, 89), (84, 190, 132), (150, 226, 182)],
    'azurite': [(28, 50, 136), (54, 92, 196)],
    'chalcopyrite': [(92, 76, 24), (146, 124, 44), (190, 168, 72), (226, 210, 126)],
    'tarnish': [(94, 68, 158), (52, 104, 176), (150, 72, 136), (70, 140, 150)],
    'native_copper': [(98, 44, 18), (152, 74, 34), (198, 108, 58), (238, 156, 102)],
    'patina': [(66, 136, 106), (96, 168, 136)],
    'sphalerite': [(44, 22, 8), (82, 44, 16), (128, 76, 28), (180, 120, 50), (236, 186, 98)],
    'quartz': [(168, 162, 152), (200, 194, 184), (226, 222, 214), (246, 244, 238)],
    'gold': [(150, 102, 14), (214, 160, 32), (250, 212, 70), (255, 244, 160)],
    'ilmenite': [(14, 13, 16), (30, 29, 34), (104, 104, 118), (204, 206, 220)],
    'pyrite': [(108, 92, 40), (162, 146, 74), (202, 188, 112), (236, 228, 172)],
    'sulfur': [(140, 134, 18), (200, 194, 36), (234, 230, 72), (250, 250, 156)],
    'zinc_calcine': [(104, 102, 96), (146, 144, 138), (182, 180, 174), (212, 210, 204)],
    'coal': [(34, 34, 37), (46, 46, 50), (60, 60, 65), (92, 93, 100)],
    'lazurite': [(30, 58, 142), (40, 80, 182), (58, 106, 212), (96, 140, 230)],
    'diamond': [(120, 172, 178), (170, 218, 222), (214, 242, 244), (252, 255, 255)],
    'kimberlite': [(54, 64, 66), (66, 78, 79), (80, 93, 92), (96, 108, 104)],
    'olivine': [(82, 106, 74), (102, 128, 86)],
    # tin's ore is a dark brown with an adamantine shine; lead's a bright bluish lead-grey; litharge, roasted galena,
    # a yellow-orange
    'cassiterite': [(54, 40, 34), (76, 56, 46), (102, 76, 62), (140, 110, 92), (234, 226, 214)],
    'galena': [(62, 64, 74), (80, 83, 94), (112, 116, 128), (178, 182, 194), (238, 241, 248)],
    'litharge': [(150, 88, 30), (192, 124, 46), (222, 164, 72), (242, 200, 116)],
    # armalcolite (0.54.0): grey-brown, a little lighter than the basalt's shadows, with a bronze shine
    'armalcolite': [(58, 50, 46), (76, 66, 60), (98, 86, 76), (132, 116, 100), (178, 160, 134)],
    # nether quartz (0.91.0), as vanilla draws it on its nether quartz ore: the brown shade under a shard, its sides, its
    # lit faces and its glint
    'nether_quartz': [(111, 88, 67), (182, 164, 142), (212, 202, 186), (234, 229, 222)],
    # cinnabar (0.121.0): vermilion, from the deep red of its shadowed grains to the scarlet of its streak, with a
    # bright adamantine glint; warmer than redstone ore's pure red, which it was mistaken for in a dev client
    'cinnabar': [(112, 30, 16), (166, 48, 22), (214, 74, 34), (240, 116, 64), (252, 186, 138)],
    # chromite (0.127.0): black with a brown cast and a sub-metallic glint, in grains settled out of the cooling melt
    'chromite': [(32, 28, 28), (48, 42, 40), (70, 62, 58), (150, 140, 132)],
    # pentlandite (0.127.0): bronze-yellow, as bright as brass where fresh, grown through bronze-brown pyrrhotite
    'pentlandite': [(112, 90, 46), (160, 134, 72), (204, 178, 106), (236, 218, 156)],
    'pyrrhotite': [(98, 74, 48), (132, 102, 64)],
    # the pegmatites (0.128.0): the rock's cream feldspar, smoky grey quartz and silvery mica; spodumene in sage-green
    # laths, lepidolite in lilac flakes, pollucite in glassy white masses with a faint pink cast
    'pegmatite': [(178, 166, 152), (198, 188, 174), (216, 208, 196), (232, 226, 216)],
    'pegmatite_quartz': [(124, 124, 130), (146, 146, 152), (166, 166, 172), (198, 198, 204)],
    'pegmatite_mica': [(146, 142, 128), (182, 178, 162), (218, 216, 204), (244, 242, 234)],
    'spodumene': [(112, 134, 114), (142, 164, 142), (170, 190, 166), (212, 226, 204)],
    'lepidolite': [(118, 84, 130), (148, 110, 160), (178, 140, 188), (214, 186, 222)],
    'pollucite': [(162, 150, 164), (190, 182, 192), (216, 210, 218), (246, 244, 248)],
    # uranium's ores (0.131.0): uraninite, pitchblende, in grape-like lumps, black with a greasy shine (drawn a dark
    # grey, never black), rimmed in places with the orange-yellow gummite it weathers to; carnotite a canary-yellow
    # earthy crust filling the rock's pores
    'uraninite': [(50, 49, 54), (66, 65, 72), (88, 88, 96), (132, 132, 140)],
    'gummite': [(198, 140, 46), (228, 178, 66)],
    'carnotite': [(180, 150, 40), (214, 186, 54), (236, 214, 88), (248, 236, 150)],
    # willemite (0.158.0), the honey and apple green of Franklin's, and the black franklinite that grows with it (a dark
    # grey, lit on its upper left, never black)
    'willemite': [(108, 116, 52), (146, 156, 76), (182, 192, 104), (220, 226, 158)],
    'franklinite': [(40, 38, 42), (58, 56, 62), (88, 86, 96), (142, 142, 156)],
    # what used to come out of other minerals' ores (0.169.0), in the colours of their items (gen_ore_items, gen_silicon,
    # gen_chem_items), a little nearer to each other on a block: fluorspar's violet; barite's cream, with the pink of the
    # sand grown into it; celestine's pale blue; native bismuth's silver-pink, and the gold, blue and violet it tarnishes
    # to; wolframite's brown-black; the brown of a heavy sand's grains; columbite's grey with a blue tarnish; molybdenite's
    # lead-blue; arsenopyrite's silver-white, warmer than galena; stibnite's steel-grey; calaverite's pale brass; borax's
    # white; sylvite's salmon red
    'fluorite': [(98, 66, 142), (128, 90, 180), (160, 120, 210), (198, 164, 236), (232, 214, 250)],
    'barite': [(140, 88, 60), (180, 128, 94), (212, 170, 138), (234, 206, 182), (250, 236, 222)],
    'celestine': [(86, 114, 150), (112, 144, 182), (150, 184, 216), (190, 216, 240), (234, 245, 253)],
    'native_bismuth': [(114, 94, 104), (146, 126, 136), (186, 168, 174), (222, 208, 212), (246, 238, 240)],
    'bismuth_tarnish': [(212, 172, 74), (78, 126, 204), (138, 92, 188)],
    'wolframite': [(48, 39, 35), (64, 52, 46), (88, 74, 65), (150, 134, 121)],
    'heavy_sand': [(104, 82, 64), (124, 98, 74), (146, 116, 86), (172, 140, 104)],
    'heavy_grains': [(184, 124, 74), (206, 164, 98), (232, 218, 184)],
    'columbite': [(54, 58, 70), (74, 80, 96), (102, 110, 130), (156, 166, 188)],
    'molybdenite': [(68, 74, 88), (92, 99, 115), (126, 134, 152), (180, 188, 206)],
    'arsenopyrite': [(84, 84, 83), (120, 120, 117), (164, 164, 158), (210, 210, 203), (248, 248, 241)],
    'stibnite': [(62, 66, 76), (88, 94, 106), (128, 136, 150), (186, 194, 206), (232, 238, 244)],
    'calaverite': [(128, 110, 60), (166, 148, 84), (204, 188, 118), (238, 226, 168)],
    'borax': [(140, 146, 160), (172, 177, 188), (206, 209, 215), (230, 232, 235), (252, 252, 250)],
    'sylvite': [(172, 88, 66), (206, 114, 86), (230, 148, 118), (248, 192, 166)],
}


class Face:
    """A 16 by 16 texture being drawn on, and which of its pixels are mineral already."""

    def __init__(self, img):
        self.img = img.copy()
        self.px = self.img.load()
        self.taken = set()

    def put(self, x, y, rgb):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = tuple(rgb) + (255,)
            self.taken.add((x, y))

    def shade_rock(self, x, y, f):
        """Darkens the rock at (x, y), where no mineral is: the shadow a grain casts into it."""
        if 0 <= x < 16 and 0 <= y < 16 and (x, y) not in self.taken:
            r, g, b, a = self.px[x, y]
            self.px[x, y] = (int(r * f), int(g * f), int(b * f), a)

    def free(self, cells, margin=0):
        for (x, y) in cells:
            if not (margin <= x < 16 - margin and margin <= y < 16 - margin):
                return False
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    if (x + dx, y + dy) in self.taken:
                        return False
        return True

    def grain(self, cells, pal, base=1, glint=None, shadow=0.72):
        """A grain lit from the top left: lighter where nothing of it is up or left of a pixel, darker where nothing
        is down or right, its shadow cast into the rock below and right of it."""
        cells = set(cells)
        top = len(pal) - 1
        for (x, y) in cells:
            i = base
            if (x - 1, y) not in cells or (x, y - 1) not in cells:
                i += 1
            if (x + 1, y) not in cells or (x, y + 1) not in cells:
                i -= 1
            self.put(x, y, pal[max(0, min(top, i))])
        if glint:
            self.put(glint[0], glint[1], pal[top])
        for (x, y) in cells:
            for d in ((1, 0), (0, 1), (1, 1)):
                if (x + d[0], y + d[1]) not in cells:
                    self.shade_rock(x + d[0], y + d[1], shadow)


def disc(cx, cy, r):
    return {(x, y) for x in range(16) for y in range(16) if (x - cx) ** 2 + (y - cy) ** 2 <= r * r}


def diamond(cx, cy, r):
    return {(cx + dx, cy + dy) for dx in range(-r, r + 1) for dy in range(-r, r + 1) if abs(dx) + abs(dy) <= r}


def place(face, rng, make, tries=40, margin=1):
    """Cells from make(x, y) at a free spot, or None when there is no room left."""
    for _ in range(tries):
        cells = make(rng.randint(margin, 15 - margin), rng.randint(margin, 15 - margin))
        if cells and face.free(cells, margin):
            return cells
    return None


def draw_bog_iron(face, rng, host):
    pal = PAL['bog_iron']
    for _ in range(rng.randint(4, 6)):
        r = rng.choice((1.2, 1.6, 1.6, 2.1))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r))
        if not cells:
            continue
        cx = sum(c[0] for c in cells) / len(cells)
        cy = sum(c[1] for c in cells) / len(cells)
        # a nodule's rind is darkest, rusting inward, its middle the brightest
        for (x, y) in cells:
            d = math.hypot(x - cx, y - cy) / max(r, 1)
            face.put(x, y, pal[3 if d < 0.45 else 2 if d < 0.8 else 1])
        face.put(round(cx - 0.6), round(cy - 0.6), pal[4])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.7)


def draw_hematite(face, rng, host):
    if host in SEDIMENT:
        # red earthy hematite: the colour of red beds, in soft specks with no shine
        pal = PAL['hematite_red']
        for _ in range(rng.randint(8, 11)):
            cells = place(face, rng, lambda x, y: {c for c in disc(x + 0.5, y + 0.5, rng.choice((0.8, 1.2, 1.5)))
                                                   if rng.random() < 0.85} or {(x, y)})
            if cells:
                for (x, y) in cells:
                    face.put(x, y, pal[rng.randint(1, 3)])
                for (x, y) in cells:
                    face.shade_rock(x + 1, y + 1, 0.82)
        return
    # banded iron: steel-grey hematite in lenses with red jasper along them
    grey, red = PAL['hematite_grey'], PAL['hematite_red']
    for n in range(2):
        y0 = rng.randint(3, 6) + n * 6
        length = rng.randint(9, 12)
        x0 = rng.randint(1, 15 - length)
        phase = rng.uniform(0, 6.3)
        cells = set()
        for x in range(x0, x0 + length):
            y = y0 + round(0.8 * math.sin(x * 0.7 + phase))
            thick = 2 if x0 < x < x0 + length - 1 else 1
            for t in range(thick):
                cells.add((x, y + t))
        face.grain(cells, grey, base=1, glint=(x0 + length // 2, min(c[1] for c in cells if c[0] == x0 + length // 2)))
        for (x, y) in cells:
            if (x, y + 1) not in cells and rng.random() < 0.8:
                face.put(x, y + 1, red[rng.randint(1, 2)])


def draw_magnetite(face, rng, host):
    pal = PAL['magnetite']
    for _ in range(rng.randint(5, 6)):
        r = rng.choice((1, 1, 2))
        cells = place(face, rng, lambda x, y: diamond(x, y, r))
        if not cells:
            continue
        cx = sum(c[0] for c in cells) // len(cells)
        cy = sum(c[1] for c in cells) // len(cells)
        for (x, y) in cells:
            i = 1
            if x - cx + y - cy < 0:
                i = 2  # the faces turned to the light
            elif x - cx + y - cy > 0:
                i = 0
            face.put(x, y, pal[i])
        face.put(cx, cy - r, pal[3])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.75)


def draw_malachite(face, rng, host):
    pal, blue = PAL['malachite'], PAL['azurite']
    for _ in range(rng.randint(4, 5)):
        r = rng.choice((1.5, 1.9, 2.3, 2.6))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r), margin=0)
        if not cells:
            continue
        cx = sum(c[0] for c in cells) / len(cells)
        cy = sum(c[1] for c in cells) / len(cells)
        # botryoidal: a rounded crust banded light and dark green round its middle, lit from the top left
        for (x, y) in cells:
            d = math.hypot(x - cx, y - cy)
            ring = (3, 1, 2, 1)[int(d * 1.5) % 4]
            if x - cx + y - cy < -1:
                ring += 1
            elif x - cx + y - cy > 1.5:
                ring -= 1
            face.put(x, y, pal[max(0, min(4, ring))])
        if rng.random() < 0.6:
            x, y = rng.choice(sorted(cells))
            face.put(x, y, blue[rng.randint(0, 1)])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.68)
            face.shade_rock(x + 1, y, 0.85)


def walk(rng, x, y, steps, dx, dy):
    cells = [(x, y)]
    for _ in range(steps):
        if rng.random() < 0.35:
            if rng.random() < 0.5:
                x += dx
            else:
                y += dy
        else:
            x += dx
            y += dy
        cells.append((x, y))
    return cells


def draw_chalcopyrite(face, rng, host):
    pal, tarnish = PAL['chalcopyrite'], PAL['tarnish']
    dx, dy = rng.choice(((1, 1), (1, -1)))
    cells = place(face, rng, lambda x, y: set(walk(rng, x, y, rng.randint(3, 4), dx, dy)), margin=1)
    if cells:
        for (x, y) in cells:
            face.put(x, y, pal[rng.choice((1, 2, 2))])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.72)
    shapes = (((0, 0), (1, 0), (0, 1), (1, 1)), ((0, 0), (1, 0), (1, 1)), ((0, 0), (0, 1), (1, 1), (2, 1)),
              ((0, 0), (1, 0), (2, 0), (1, 1), (2, 1)), ((1, 0), (0, 1), (1, 1), (2, 1), (1, 2)))
    for _ in range(rng.randint(5, 6)):
        shape = rng.choice(shapes)
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a, b in shape})
        if cells:
            face.grain(cells, pal, base=2)
            # the peacock tarnish chalcopyrite takes in air, blue and purple on its edges
            for (x, y) in cells:
                if ((x + 1, y) not in cells or (x, y + 1) not in cells) and rng.random() < 0.5:
                    face.put(x, y, tarnish[rng.randint(0, 3)])


def draw_native_copper(face, rng, host):
    pal, patina = PAL['native_copper'], PAL['patina']
    for _ in range(2):
        for _ in range(30):
            x, y = rng.randint(2, 13), rng.randint(2, 13)
            dx, dy = rng.choice(((1, 1), (1, -1), (-1, 1), (-1, -1)))
            stem = walk(rng, x, y, rng.randint(5, 7), dx, dy)
            cells = set(stem)
            for (bx, by) in stem[1:-1]:
                if rng.random() < 0.4:
                    cells |= set(walk(rng, bx, by, rng.randint(1, 3), dx, -dy) if rng.random() < 0.5
                                 else walk(rng, bx, by, rng.randint(1, 3), -dx, dy))
            if face.free(cells, 1):
                break
        else:
            continue
        for (x, y) in cells:
            lit = (x - 1, y) not in cells or (x, y - 1) not in cells
            face.put(x, y, patina[rng.randint(0, 1)] if rng.random() < 0.1 else pal[3 if lit else rng.choice((1, 2))])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.7)


def draw_sphalerite(face, rng, host):
    pal = PAL['sphalerite']
    shapes = (((1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (3, 1), (1, 2), (2, 2)),
              ((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (1, 2)),
              ((1, 0), (0, 1), (1, 1), (2, 1), (0, 2), (1, 2), (2, 2), (1, 3)),
              ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1), (2, 2)))
    for _ in range(rng.randint(4, 5)):
        shape = rng.choice(shapes)
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a, b in shape})
        if cells:
            # resinous: dark brown through, amber where the light comes through its edges, one glossy point
            face.grain(cells, pal, base=1, shadow=0.7)
            top = min(cells, key=lambda c: (c[1], c[0]))
            face.put(top[0], top[1], pal[3])
            face.put(top[0] + 1, top[1] + 1, pal[4]) if (top[0] + 1, top[1] + 1) in cells else None


def draw_gold_quartz(face, rng, host):
    quartz, gold = PAL['quartz'], PAL['gold']
    # two lenses of milky quartz, slanting across the face, gold flecked through them
    for n in range(2):
        for _ in range(40):
            length = rng.randint(8, 11)
            x0, y0 = rng.randint(0, 15 - length), rng.randint(2, 13)
            slope = rng.choice((-0.6, -0.4, 0.4, 0.6))
            cells = {}
            for i in range(length):
                x = x0 + i
                mid = y0 + slope * (i - length / 2)
                thick = 1 if i in (0, length - 1) else 2 if i in (1, length - 2) else 3
                for t in range(thick):
                    y = round(mid - (thick - 1) / 2) + t
                    cells[(x, y)] = t / max(1, thick - 1)
            if all(1 <= y <= 14 for (_, y) in cells) and face.free(cells):
                break
        else:
            continue
        for (x, y), t in cells.items():
            face.put(x, y, quartz[3 if t < 0.3 else 2 if t < 0.8 else 1])
        for (x, y) in cells:
            if (x, y + 1) not in cells:
                face.shade_rock(x, y + 1, 0.7)
            if (x + 1, y) not in cells:
                face.shade_rock(x + 1, y, 0.85)
        spots = sorted(cells)
        for _ in range(3):
            x, y = rng.choice(spots)
            face.put(x, y, gold[2])
            if (x + 1, y) in cells:
                face.put(x + 1, y, gold[1])
            if (x, y - 1) in cells and rng.random() < 0.5:
                face.put(x, y - 1, gold[3])


def draw_ilmenite(face, rng, host):
    pal = PAL['ilmenite']
    for _ in range(rng.randint(7, 9)):
        w, h = rng.choice(((3, 1), (4, 1), (3, 2), (4, 2), (5, 2)))
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a in range(w) for b in range(h)})
        if cells:
            # black plates with a sub-metallic shine along the edge facing the light
            for (x, y) in cells:
                face.put(x, y, pal[0] if (x, y - 1) in cells else pal[2])
            x, y = min(cells)
            face.put(x + rng.randint(0, w - 1), y, pal[3])
            for (x, y) in cells:
                face.shade_rock(x, y + 1, 0.65)
                face.shade_rock(x + 1, y + 1, 0.8)


def draw_pyrite(face, rng, host):
    pal = PAL['pyrite']
    for _ in range(rng.randint(3, 4)):
        s = rng.choice((2, 3, 3))
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a in range(s) for b in range(s)})
        if not cells:
            continue
        x0, y0 = min(cells)
        for (x, y) in cells:
            a, b = x - x0, y - y0
            i = 2
            if a == 0 or b == 0:
                i = 3
            if a == s - 1 or b == s - 1:
                i = 1
            if (a, b) in ((0, s - 1), (s - 1, 0)):
                i = 2
            if (a, b) == (s - 1, s - 1):
                i = 0
            face.put(x, y, pal[i])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.7)


def draw_sulfur(face, rng, host):
    pal = PAL['sulfur']
    for _ in range(rng.randint(3, 4)):
        def crust(x, y):
            # a crust along the rock, crystals pointing up out of it
            width = rng.randint(3, 5)
            cells = {(x + i, y) for i in range(width)} | {(x + i, y + 1) for i in range(1, width - 1)}
            for i in range(width):
                if rng.random() < 0.55:
                    cells.add((x + i, y - 1))
                    if rng.random() < 0.35:
                        cells.add((x + i, y - 2))
            return cells
        cells = place(face, rng, crust, margin=1)
        if cells:
            for (x, y) in cells:
                tip = (x, y - 1) not in cells
                face.put(x, y, pal[3] if tip else pal[2] if (x - 1, y) not in cells else pal[1])
            for (x, y) in cells:
                if (x, y + 1) not in cells:
                    face.put(x, y, pal[0]) if (x, y - 1) in cells else None
                face.shade_rock(x + 1, y + 1, 0.7)


# cinnabar's grains: rhombs leaning either way, and a square one
CINNABAR_GRAINS = (
    ((0, 0), (1, 0), (0, 1), (1, 1)),
    ((1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (0, 2), (1, 2)),
    ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1), (1, 2), (2, 2)),
    ((1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (3, 1), (1, 2), (2, 2)),
)


def draw_cinnabar(face, rng, host):
    """Cinnabar (0.121.0): vermilion grains crusted on the rock among the hot springs' sulfur, little rhombs lit from
    the top left with an adamantine glint at the top of each, and the rock just left of and under a grain stained red
    where the mercury sulfide has crept into its cracks. (Round grains with a stain hung under them, as first drawn,
    read as little red flags.)"""
    pal = PAL['cinnabar']
    for _ in range(rng.randint(3, 4)):
        shape = rng.choice(CINNABAR_GRAINS)
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a, b in shape})
        if not cells:
            continue
        face.grain(cells, pal, base=2, glint=min(cells, key=lambda c: (c[1], c[0])), shadow=0.74)
        left = min(cells, key=lambda c: (c[0], -c[1]))
        for (x, y) in ((left[0] - 1, left[1]), (left[0] - 1, left[1] + 1), (left[0], left[1] + 1)):
            if 0 <= x < 16 and 0 <= y < 16 and (x, y) not in face.taken:
                r, g, b, a = face.px[x, y]
                face.px[x, y] = (round(r * 0.5 + pal[1][0] * 0.5), round(g * 0.5 + pal[1][1] * 0.5),
                                 round(b * 0.5 + pal[1][2] * 0.5), a)


def coal_colours(face):
    """Coal's colours on a rock: in dark rock (deepslate, tuff) as black as vanilla's there, or the seam would not show."""
    px = face.img.load()
    if sum(sum(px[x, y][:3]) for x in range(16) for y in range(16)) / 768 >= 100:
        return PAL['coal']
    return [tuple(round(c * f) for c in rgb) for rgb, f in zip(PAL['coal'], (0.45, 0.5, 0.62, 0.85))]


# how often each look of a thin seam is picked: mostly the two that run right across, and seldom the lens on its own, for a
# few of those in a row look like a dashed line
THIN_SEAM_WEIGHTS = (4, 4, 2, 1)


def draw_thin_seam(face, k):
    """Coal's lean look on a block's side (0.163.0), a seam pinching out: a layer a third as thick, high in the block, for
    a slab laid on the step under it hides the lower half. All four meet the block's sides at the same rows, so they join
    into one waving line round a hillside; the third pinches out in the middle and the fourth is a lens on its own, so
    here and there the line gives out and comes in again."""
    rng, pal = random.Random(9100 + k), coal_colours(face)
    waves, height = ((1, 1.0), (2, -0.9), (1, -1.0), (2, 0.8))[k]
    for x in range(16):
        t = (x + 0.5) / 16
        full = (1, 1 - 0.3 * math.sin(math.pi * t), abs(2 * t - 1) * 1.9 - 0.55,
                max(0, 1 - ((t - 0.5) / 0.44) ** 2) ** 0.6)[k]
        half = 2.5 * min(1, full)
        if half < 0.45:
            continue
        middle = 5.4 + height * math.sin(math.pi * waves * t)
        top = round(middle - half)
        bottom = max(top, round(middle + half) - 1)
        for y in range(top, bottom + 1):
            face.put(x, y, pal[0] if rng.random() < 0.2 else pal[1])
        if bottom > top:
            face.put(x, top, pal[2])
        face.shade_rock(x, bottom + 1, 0.8)


def draw_coal(face, rng, host, face_name):
    """Coal in its seam. On a block's sides a layer of dull coal fills most of its height, its top and bottom edges
    waving a pixel up or down inside the block and meeting its sides at the same rows, so whichever of its looks stands
    next to which, a seam runs on along a wall as one dark layer; the block's rock shows only as a thin parting at its
    top and bottom, shaded under the coal, and two faint brighter laminae of vitrain run through it. (Two thin black
    bands a block, as drawn at first, read in a dev client as a stack of black lines rather than a seam.) On top and
    bottom, the bedding plane, coal in patches."""
    pal = coal_colours(face)
    if face_name in ('side', 'all'):
        def wave():
            # half a wave or a whole one across the block, nought at both its sides
            n, a = rng.choice((1, 2)), rng.choice((-1, 1)) * rng.uniform(0.75, 1.0)
            return [round(a * math.sin(math.pi * n * (x + 0.5) / 16)) for x in range(16)]
        up, down = wave(), wave()
        top = [2 + w for w in up]
        bottom = [13 + w for w in down]
        for x in range(16):
            for y in range(top[x], bottom[x] + 1):
                face.put(x, y, pal[0] if rng.random() < 0.2 else pal[1])
            face.put(x, top[x], pal[2])
        for x in range(16):
            face.shade_rock(x, bottom[x] + 1, 0.8)
        # vitrain: two faint brighter laminae along the bedding, a part of the way across
        for y0 in (rng.randint(5, 7), rng.randint(9, 11)):
            x0 = rng.randint(0, 8)
            for x in range(x0, x0 + rng.randint(4, 7)):
                y = y0 + up[x]
                if top[x] < y < bottom[x]:
                    face.put(x, y, pal[2])
        return
    # the bedding plane: coal in broad patches, lit from the top left
    for _ in range(rng.randint(4, 5)):
        r = rng.choice((1.6, 2.0, 2.4))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r) | disc(x + 1.5, y + 1.0, r * 0.8), margin=0)
        if cells:
            face.grain(cells, pal, base=1, shadow=0.8)


def draw_lapis(face, rng, host):
    """Lapis lazuli in marble: three patches of deep blue lazurite, mottled, flecked with brassy pyrite."""
    pal = PAL['lazurite']
    gold = PAL['pyrite']
    for n in range(3):
        for _ in range(60):
            r = rng.choice((1.9, 2.2, 2.6))
            x, y = rng.randint(3, 12), rng.randint(3, 12)
            cells = disc(x + 0.5, y + 0.5, r) | disc(x + rng.choice((-1.5, 1.5)) + 0.5, y + rng.choice((-1.0, 1.5)) + 0.5,
                                                     r * 0.75)
            if face.free(cells):
                break
        else:
            continue
        face.grain(cells, pal, base=1, shadow=0.86)
        for (x, y) in cells:
            if rng.random() < 0.18:
                face.put(x, y, pal[rng.choice((0, 2))])
        if n < 2:
            x, y = rng.choice(sorted(cells))
            face.put(x, y, gold[2])


def draw_diamond(face, rng, host):
    """Diamonds in kimberlite: a few small pale octahedra, their faces lit from the top left, one point glinting."""
    pal = PAL['diamond']
    for n in range(3):
        r = 2 if n == 0 else 1
        cells = place(face, rng, lambda x, y: diamond(x, y, r), margin=2)
        if not cells:
            continue
        cx = sum(c[0] for c in cells) // len(cells)
        cy = sum(c[1] for c in cells) // len(cells)
        for (x, y) in cells:
            k = x - cx + y - cy
            face.put(x, y, pal[2] if k < 0 else pal[0] if k > 0 else pal[1])
        face.put(cx, cy - r, pal[3])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.78)


def draw_cassiterite(face, rng, host):
    """Cassiterite: squat dark brown crystals, short prisms with pointed ends (one a kneed twin), lit on the facets turned
    to the light, an adamantine glint on each; in sand and gravel, stream tin's pebbles, worn round by the river."""
    pal = PAL['cassiterite']
    if HOSTS[host][2]:
        for _ in range(rng.randint(5, 6)):
            r = rng.choice((0.9, 1.2, 1.5))
            cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r) | disc(x + 1.0, y + 0.9, r * 0.8))
            if cells:
                face.grain(cells, pal, base=1, glint=min(cells, key=lambda c: (c[0] + c[1], c[1])), shadow=0.76)
        return
    shapes = (((1, 0), (0, 1), (1, 1), (2, 1), (0, 2), (1, 2), (2, 2), (1, 3)),
              ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1), (1, 2)),
              ((1, 0), (0, 1), (1, 1), (0, 2), (1, 2), (2, 2), (1, 3), (2, 3)),
              ((0, 0), (0, 1), (1, 1), (1, 2), (2, 2), (2, 3)))
    for _ in range(rng.randint(4, 5)):
        shape = rng.choice(shapes)
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a, b in shape})
        if cells:
            face.grain(cells, pal, base=1, glint=min(cells, key=lambda c: (c[1], c[0])), shadow=0.7)


def draw_galena(face, rng, host):
    """Galena: lead-grey cubes as bright as fresh-cut metal, lit along their top and left edges, their top left corner
    glinting; a big one broken in a step along its cleavage, the step's edge catching the light."""
    pal = PAL['galena']
    for _ in range(rng.randint(3, 4)):
        w, h = rng.choice(((2, 2), (3, 3), (3, 3), (4, 3), (3, 4), (4, 4)))
        cells = place(face, rng, lambda x, y: {(x + a, y + b) for a in range(w) for b in range(h)})
        if not cells:
            continue
        x0, y0 = min(cells)
        for (x, y) in cells:
            a, b = x - x0, y - y0
            i = 2
            if a == 0 or b == 0:
                i = 3
            if a == w - 1 or b == h - 1:
                i = 1
            if (a, b) in ((0, h - 1), (w - 1, 0)):
                i = 2
            if (a, b) == (w - 1, h - 1):
                i = 0
            face.put(x, y, pal[i])
        face.put(x0, y0, pal[4])
        if w >= 4:
            # a cleavage step across its face: a lit edge, shadowed under it
            for b in range(1, h - 1):
                face.put(x0 + 2, y0 + b, pal[3])
                face.put(x0 + 3, y0 + b, pal[1]) if x0 + 3 < x0 + w - 1 else None
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.72)


def draw_armalcolite(face, rng, host):
    """Slender laths lying every way through the basalt, as the moon's holds them: grey-brown, their faces alternating
    as a lath's do, the end turned to the light catching it, their shadows soft."""
    pal = PAL['armalcolite']
    for _ in range(rng.randint(6, 7)):
        length = rng.choice((3, 4, 4, 5))
        dx, dy = rng.choice(((1, 0), (1, 0), (0, 1), (1, 1), (1, -1)))
        cells = place(face, rng, lambda x, y: [(x + dx * i, y + dy * i) for i in range(length)])
        if not cells:
            continue
        lit = min(cells, key=lambda c: c[0] + c[1])
        for i, (x, y) in enumerate(cells):
            face.put(x, y, pal[4] if (x, y) == lit else pal[2] if i % 2 else pal[1])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.78)
            face.shade_rock(x, y + 1, 0.86)


# How nether quartz in crimsite is drawn (0.91.0, Taran's card): 'vanilla', vanilla's own shards of quartz lifted off its
# nether quartz ore onto the crimsite; 'crystals', drawn as this mod draws its minerals, as six-sided prisms of quartz
# lying every way; 'seams', thin veinlets of quartz through the crimsite, a crystal grown here and there along them.
NETHER_QUARTZ_LOOK = 'vanilla'


def vanilla_quartz_shards():
    """Vanilla's nether quartz ore taken apart: each shard of quartz on it (the pixels where it differs from netherrack,
    joined side to side or corner to corner) as {(x, y): colour}, largest first. A pixel vanilla draws in one of
    netherrack's own reds, the lit rim along a shard's top, is None: it is drawn in the rock the shard is set in."""
    ore = C.jar_png(C.MC, 'assets/minecraft/textures/block/nether_quartz_ore.png').convert('RGBA').load()
    rack = C.jar_png(C.MC, 'assets/minecraft/textures/block/netherrack.png').convert('RGBA').load()
    rack_reds = {rack[x, y][:3] for x in range(16) for y in range(16)}
    cells = {(x, y): ore[x, y][:3] for x in range(16) for y in range(16) if ore[x, y] != rack[x, y]}
    shards, seen = [], set()
    for start in sorted(cells):
        if start in seen:
            continue
        seen.add(start)
        todo, shard = [start], {}
        while todo:
            x, y = todo.pop()
            shard[(x, y)] = None if cells[(x, y)] in rack_reds else cells[(x, y)]
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    n = (x + dx, y + dy)
                    if n in cells and n not in seen:
                        seen.add(n)
                        todo.append(n)
        shards.append(shard)
    return sorted(shards, key=lambda shard: -len(shard))


def lifted_nether_quartz(img, k):
    """Vanilla's own quartz on the crimsite (NETHER_QUARTZ_LOOK 'vanilla'): its first look is vanilla's nether quartz
    ore with crimsite for the netherrack. The second turns the shards across the diagonal, which keeps their light from
    the top left; the third and fourth move each shard, turned or not, to another spot of the face, nearest first where
    it fits clear of the others. A shard's lit rim, which vanilla draws in netherrack's lighter red (the red of the
    lightest third of netherrack's pixels but the few lightest), is drawn in crimsite's red as light among the crimsite's
    pixels."""
    face = Face(img)
    px = face.img.load()
    reds = sorted((px[x, y][:3] for x in range(16) for y in range(16)), key=sum)
    rim = reds[int(len(reds) * 0.81)]
    shards = vanilla_quartz_shards()
    if k % 2:
        shards = [{(y, x): c for (x, y), c in shard.items()} for shard in shards]
    rng = random.Random(4205 + 101 * k)
    for shard in shards:
        moves = [(0, 0)]
        if k >= 2:
            xs, ys = [x for x, _ in shard], [y for _, y in shard]
            moves = [(dx, dy) for dx in range(1 - min(xs), 15 - max(xs)) for dy in range(1 - min(ys), 15 - max(ys))
                     if (dx, dy) != (0, 0)]
            rng.shuffle(moves)
            moves.sort(key=lambda m: -(abs(m[0]) + abs(m[1])) if len(shard) < 20 else abs(m[0]) + abs(m[1]))
            moves.append((0, 0))
        for dx, dy in moves:
            cells = {(x + dx, y + dy): c for (x, y), c in shard.items()}
            if face.free(cells, 0) or (dx, dy) == (0, 0):
                break
        for (x, y), colour in cells.items():
            face.put(x, y, rim if colour is None else colour)
    return face.img


def quartz_prism(x, y, d, length, pal):
    """The cells of a six-sided prism of quartz growing from (x, y) in the direction d, up or up and to a side, as
    {(x, y): colour}: its face to the light along its left or top, its shaded face along its right or bottom, darkest at
    its foot, its pointed end glinting."""
    side = (0, 1) if d == (1, -1) else (1, 0)
    cells = {}
    for i in range(length):
        cells[(x + d[0] * i, y + d[1] * i)] = pal[3] if i == length - 1 else pal[2]
        if i < length - 1:
            cells.setdefault((x + d[0] * i + side[0], y + d[1] * i + side[1]), pal[0] if i == 0 else pal[1])
    return cells


def draw_nether_quartz(face, rng, host):
    """Nether quartz in crimsite, drawn as NETHER_QUARTZ_LOOK says ('vanilla' is lifted_nether_quartz, not drawn here).
    'crystals': two druses of prisms fanning up from one foot each, and a lone prism or two, a shadow from each into the
    rock.
    'seams': two thin veinlets of quartz across the face, lit along their tops and shadowed under, a small crystal grown
    out of each."""
    pal = PAL['nether_quartz']
    if NETHER_QUARTZ_LOOK == 'seams':
        for n in range(2):
            for _ in range(60):
                length = rng.randint(8, 11)
                x0, y0 = rng.randint(1, 15 - length), rng.randint(3, 12)
                slope = rng.choice((-0.5, -0.35, 0.35, 0.5))
                cells, y = [], float(y0)
                for i in range(length):
                    cells.append((x0 + i, round(y)))
                    y += slope + rng.choice((-0.4, 0.0, 0.0, 0.4))
                if all(2 <= cy <= 13 for _, cy in cells) and face.free(cells, 1):
                    break
            else:
                continue
            for i, (x, y) in enumerate(cells):
                face.put(x, y, pal[2] if 0 < i < len(cells) - 1 else pal[1])
            for (x, y) in cells:
                face.shade_rock(x, y + 1, 0.7)
                face.shade_rock(x + 1, y + 1, 0.85)
            # a crystal grown out of the seam, pointing up off its middle, its tip glinting
            x, y = cells[len(cells) // 2 + rng.randint(-2, 2)]
            for t, colour in ((1, pal[1]), (2, pal[3])):
                if (x, y - t) not in face.taken:
                    face.put(x, y - t, colour)
            face.put(x + 1, y - 1, pal[0]) if (x + 1, y - 1) not in face.taken else None
            face.put(*rng.choice(cells[1:-1]), pal[3])
        return
    # two druses of two or three prisms fanning up from one foot, and a lone prism or two
    for n in range(rng.randint(3, 4)):
        for _ in range(60):
            x, y = rng.randint(3, 12), rng.randint(5, 13)
            cells = {}
            for d in (rng.sample(((-1, -1), (0, -1), (1, -1)), rng.choice((2, 3))) if n < 2
                      else [rng.choice(((-1, -1), (0, -1), (1, -1)))]):
                for at, colour in quartz_prism(x + d[0], y, d, rng.randint(3, 5) if n < 2 else 3, pal).items():
                    cells.setdefault(at, colour)
            if face.free(cells, 1):
                break
        else:
            continue
        for (x, y), colour in cells.items():
            face.put(x, y, colour)
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.72)


def draw_chromite(face, rng, host):
    """Chromite (0.127.0): small black grains, close-set in a band as they settled out of the melt, each a squat
    octahedron lit on the faces turned to the light, a sub-metallic glint on its top corner."""
    pal = PAL['chromite']
    band = rng.randint(4, 10)
    for _ in range(rng.randint(9, 12)):
        r = rng.choice((1, 1, 1, 0))
        cells = None
        for _ in range(30):
            x, y = rng.randint(1, 14), band + rng.randint(-4, 4)
            cand = diamond(x, y, r) if r else {(x, y), (x + 1, y)}
            if face.free(cand, 1):
                cells = cand
                break
        if not cells:
            continue
        cx = sum(c[0] for c in cells) / len(cells)
        cy = sum(c[1] for c in cells) / len(cells)
        for (x, y) in cells:
            d = x - cx + y - cy
            face.put(x, y, pal[2] if d < 0 else pal[0] if d > 0 else pal[1])
        top = min(cells, key=lambda c: (c[1], c[0]))
        face.put(top[0], top[1], pal[3])
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.74)


def draw_pentlandite(face, rng, host):
    """Pentlandite (0.127.0): blebs of bronze-yellow sulfide, lit where they turn to the light, each rimmed on its
    lower right by the duller bronze-brown pyrrhotite it grew through, as the Sudbury ores show it."""
    pal, rim = PAL['pentlandite'], PAL['pyrrhotite']
    for _ in range(rng.randint(3, 4)):
        r = rng.choice((1.3, 1.6, 1.9))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r) | disc(x + 1.2, y + 0.9, r * 0.75))
        if not cells:
            continue
        face.grain(cells, pal, base=1, glint=min(cells, key=lambda c: (c[0] + c[1], c[1])), shadow=0.74)
        for (x, y) in cells:
            for dx, dy in ((1, 0), (0, 1)):
                n = (x + dx, y + dy)
                if n not in cells and 0 <= n[0] < 16 and 0 <= n[1] < 16 and n not in face.taken:
                    face.put(n[0], n[1], rim[(n[0] + n[1]) % 2])


def draw_spodumene(face, rng, host):
    """Spodumene (0.128.0): pale sage-green laths, the long flat crystals it grows in through a dike, lying along the
    rock or across it, lit along their upper or left edge with a glint at one end, their shade cast into the rock."""
    pal = PAL['spodumene']
    for _ in range(rng.randint(2, 3)):
        length, upright = rng.randint(5, 7), rng.random() < 0.4
        cells = place(face, rng, lambda x, y: {(x + (i if not upright else j), y + (j if not upright else i))
                                               for i in range(length) for j in range(2)})
        if not cells:
            continue
        x0, y0 = min(c[0] for c in cells), min(c[1] for c in cells)
        for (x, y) in cells:
            edge = (y == y0) if not upright else (x == x0)
            face.put(x, y, pal[2] if edge else pal[1])
        end = (x0, y0)
        face.put(end[0], end[1], pal[3])
        far = max(cells, key=lambda c: (c[0] + c[1]))
        face.put(far[0], far[1], pal[0])
        for (x, y) in cells:
            for d in ((1, 0), (0, 1)):
                if (x + d[0], y + d[1]) not in cells:
                    face.shade_rock(x + d[0], y + d[1], 0.8)


def draw_lepidolite(face, rng, host):
    """Lepidolite (0.128.0): lilac mica in small scaly flakes, a few to a cluster as it grows along a dike's walls, each
    lit on its top edge with a pearly glint."""
    pal = PAL['lepidolite']
    cx, cy = rng.randint(4, 11), rng.randint(4, 11)
    for _ in range(rng.randint(4, 5)):
        w, h = rng.choice(((3, 2), (2, 2), (3, 2), (2, 3)))
        cells = None
        for _ in range(30):
            x, y = cx + rng.randint(-4, 3), cy + rng.randint(-4, 3)
            cand = {(x + i, y + j) for i in range(w) for j in range(h)}
            if face.free(cand, 1):
                cells = cand
                break
        if not cells:
            continue
        y0 = min(c[1] for c in cells)
        for (x, y) in cells:
            face.put(x, y, pal[2] if y == y0 else pal[1])
        face.put(min(cells)[0], y0, pal[3])
        for (x, y) in cells:
            if (x + 1, y + 1) not in cells:
                face.shade_rock(x + 1, y + 1, 0.8)


def draw_pollucite(face, rng, host):
    """Pollucite (0.128.0): glassy white masses with a faint pink cast, as a dike's heart holds them, cracked across by
    a curved fracture as quartz is, lit on the upper left with a glassy glint."""
    pal = PAL['pollucite']
    for _ in range(rng.randint(1, 2)):
        r = rng.choice((1.9, 2.3, 2.6))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r) | disc(x + 1.4, y + 1.1, r * 0.8))
        if not cells:
            continue
        face.grain(cells, pal, base=1, glint=min(cells, key=lambda c: (c[0] + c[1], c[1])), shadow=0.78)
        # a curved fracture across it, in the mass's own shade
        x0, x1 = min(c[0] for c in cells), max(c[0] for c in cells)
        ymid = sum(c[1] for c in cells) / len(cells)
        for x in range(x0 + 1, x1):
            y = round(ymid + 0.9 * math.sin((x - x0) / max(1, x1 - x0) * math.pi) - 0.5)
            if (x, y) in cells and (x, y - 1) in cells:
                face.put(x, y, pal[0])


def draw_uraninite(face, rng, host):
    """Uraninite (0.131.0): pitchblende in lumps of a few grapes run together, as it grows in its veins, dark grey with
    a soft greasy sheen along their upper left rather than a glint, and here and there along their lower edge the
    orange-yellow gummite it weathers to."""
    pal, rind = PAL['uraninite'], PAL['gummite']
    for _ in range(rng.randint(1, 2)):
        r = rng.choice((1.4, 1.7, 2.0))
        grapes = [(0.5, 0.5, r)] + [(0.5 + rng.choice((-1.6, 1.6)), 0.5 + rng.choice((-1.2, 1.3)), r * 0.75)
                                    for _ in range(rng.randint(1, 2))]
        cells = place(face, rng, lambda x, y: set().union(*(disc(x + dx, y + dy, rr) for dx, dy, rr in grapes)),
                      margin=2)
        if not cells:
            continue
        face.grain(cells, pal, base=1, shadow=0.74)
        # the sheen: a soft streak along the lump's upper left, lightest at its end
        lit = sorted(cells, key=lambda c: (c[0] + c[1], c[1]))[:max(2, len(cells) // 7)]
        for (x, y) in lit:
            face.put(x, y, pal[2])
        face.put(lit[0][0], lit[0][1], pal[3])
        # gummite along part of its lower edge
        rim = [(x, y + 1) for (x, y) in cells if (x, y + 1) not in cells and 0 <= y + 1 < 16]
        rim.sort(key=lambda c: c[0])
        if rim:
            start = rng.randrange(len(rim))
            for i, (x, y) in enumerate(rim[start:start + rng.randint(2, 3)]):
                face.put(x, y, rind[i % 2])


def draw_carnotite(face, rng, host):
    """Carnotite (0.131.0): a canary-yellow earthy crust soaked into the sandstone's pores, in soft patches with no shine
    at all, a little lighter where they face the light."""
    pal = PAL['carnotite']
    for _ in range(rng.randint(2, 3)):
        r = rng.choice((1.1, 1.4, 1.7))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r) | disc(x + 1.6, y + 0.4, r * 0.7)
                      | disc(x - 0.4, y + 1.4, r * 0.6))
        if not cells:
            continue
        face.grain(cells, pal, base=1, shadow=0.84)
        # earthy: a few pixels inside a tone lighter, never a glint
        inner = sorted(c for c in cells if all((c[0] + dx, c[1] + dy) in cells for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1))))
        for (x, y) in rng.sample(inner, min(len(inner), 2)):
            face.put(x, y, pal[2])


def draw_willemite(face, rng, host):
    """Willemite (0.158.0) in Franklin's marble: honey-green grains, rounded, a greasy glint on each, and between them
    small black octahedra of franklinite. face.dark keeps the franklinite's pixels, which stay dark under a UV Lamp."""
    pal, iron = PAL['willemite'], PAL['franklinite']
    for _ in range(rng.randint(3, 4)):
        r = rng.choice((1.2, 1.5, 1.8))
        lean = rng.choice((-0.9, 0.9))
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, r) | disc(x + 0.5 + lean, y + 1.3, r * 0.8))
        if cells:
            face.grain(cells, pal, base=2, glint=min(cells, key=lambda c: (c[0] + c[1], c[1])), shadow=0.84)
    face.dark = set()
    for _ in range(rng.randint(3, 4)):
        cells = place(face, rng, lambda x, y: diamond(x, y, 1) if rng.random() < 0.6 else {(x, y), (x + 1, y), (x, y + 1),
                                                                                           (x + 1, y + 1)})
        if not cells:
            continue
        cx = sum(c[0] for c in cells) / len(cells)
        cy = sum(c[1] for c in cells) / len(cells)
        for (x, y) in cells:
            d = x - cx + y - cy
            face.put(x, y, iron[2] if d < 0 else iron[0] if d > 0 else iron[1])
        top = min(cells, key=lambda c: (c[1], c[0]))
        face.put(top[0], top[1], iron[3])
        face.dark |= cells
        for (x, y) in cells:
            face.shade_rock(x + 1, y + 1, 0.8)


def typed(rows, x, y):
    """A shape typed as rows of digits, each a place in a palette ('.' is the rock), at (x, y): {(x, y): digit}."""
    return {(x + i, y + j): int(ch) for j, row in enumerate(rows) for i, ch in enumerate(row) if ch != '.'}


def turned(rows):
    """A typed shape turned over its falling diagonal, which keeps its light at the upper left."""
    return [''.join(row[i] for row in rows) for i in range(len(rows[0]))]


def set_shapes(face, rng, shapes, count, pal, shadow=0.76, margin=1, turn=True):
    """Sets up to so many typed shapes on a face, each picked at random and laid where it stands clear of the rest, each
    casting its shadow. Returns the cells of each."""
    laid = []
    for n in range(count):
        for _ in range(80):
            rows = rng.choice(shapes[n] if isinstance(shapes, list) else shapes)
            if turn and rng.random() < 0.5:
                rows = turned(rows)
            w, h = max(map(len, rows)), len(rows)
            if 16 - margin - w < margin or 16 - margin - h < margin:
                continue
            cells = typed(rows, rng.randint(margin, 16 - margin - w), rng.randint(margin, 16 - margin - h))
            if face.free(cells, margin):
                break
        else:
            continue
        for (x, y), i in cells.items():
            face.put(x, y, pal[i])
        shadowed(face, cells, shadow)
        laid.append(cells)
    return laid


def shadowed(face, cells, shadow):
    """The shadow a shape casts into the rock: full below and right of it, half beside and under it."""
    for (x, y) in cells:
        for d, f in (((1, 0), (1 + shadow) / 2), ((0, 1), (1 + shadow) / 2), ((1, 1), shadow)):
            if (x + d[0], y + d[1]) not in cells:
                face.shade_rock(x + d[0], y + d[1], f)


def set_drawn(face, rng, make, count, pal, shadow=0.76, margin=1):
    """As set_shapes, for shapes made(n, x, y) where they are to stand: {(x, y): a place in the palette}, or None."""
    laid = []
    for n in range(count):
        for _ in range(80):
            cells = make(n, rng.randint(0, 15), rng.randint(0, 15))
            if cells and face.free(cells, margin):
                break
        else:
            continue
        for (x, y), i in cells.items():
            face.put(x, y, pal[i])
        shadowed(face, cells, shadow)
        laid.append(cells)
    return laid


def block_of(w, h):
    """A typed crystal with square corners, w wide and h high: its front lit along its top and left, its top, turned to
    the light, over it, and its right side in shade."""
    return ['.' + '4' * w, '3' * w + '1'] + ['3' + '2' * (w - 1) + '1'] * (h - 2) + ['2' * w + '.']


# fluorite's cubes, two of them grown into each other, and smaller ones alone
FLUORITE_CUBES = [
    [('.4444...', '33331...', '32221...', '32244441', '22233331', '...32221', '...32220', '...2221.'),
     ('...4444.', '..33331.', '..32221.', '.4444221', '33331221', '3222121.', '32220...', '22221...')],
    [block_of(4, 4), block_of(3, 3)],
    [block_of(3, 3), block_of(2, 2)],
]


def draw_fluorite(face, rng, host):
    """Fluorite (0.169.0): violet cubes, two of them grown into each other, as the spar of Derbyshire and Illinois grows."""
    set_shapes(face, rng, FLUORITE_CUBES, 3, PAL['fluorite'], shadow=0.74, turn=False)


def draw_barite(face, rng, host):
    """Barite (0.169.0) in red sandstone: the rose rocks' blades, set side by side in fans that open upward, white ones and
    ones the sand has given a honey cast by turns."""
    def fan(n, x, y):
        blades = ((3, 5, 6, 5, 3), (3, 5, 3), (3, 2))[n]
        half, first, cells = (len(blades) - 1) / 2, rng.randint(0, 1), {}
        for m, height in enumerate(blades):
            out, honey = (m > half) - (m < half) if len(blades) > 2 else 0, (m + first) % 2
            height -= rng.random() < 0.3
            for j in range(height):
                for w in (0, 1):
                    if j == height - 1 and w == (0 if out > 0 else 1):
                        continue
                    i = 4 if j == height - 1 else 3 if w == 0 else 2
                    cells[(x + 2 * m + w + out * (j // 2), y - j)] = max(0, i - honey - (j == 0))
        return cells
    set_drawn(face, rng, fan, 3, PAL['barite'], shadow=0.76)


def swapped(cells, x, y):
    """Cells turned over the falling diagonal through (x, y): what pointed up points left, its light still upper left."""
    return {(x + cy - y, y + cx - x): i for (cx, cy), i in cells.items()}


def draw_celestine(face, rng, host):
    """Celestine (0.169.0): clusters of pale blue blades on the limestone, side by side, no two as tall."""
    def cluster(n, x, y):
        blades = ([(rng.randint(3, 4), 2), (rng.randint(6, 7), 3), (rng.randint(4, 5), 2)], [(3, 2), (5, 2)],
                  [(rng.randint(3, 4), 2)])[n]
        if rng.random() < 0.5:
            blades.reverse()
        cells, at = {}, x
        for height, wide in blades:
            for j in range(height):
                for w in range(wide):
                    if j == height - 1 and w != wide // 3:
                        continue
                    i = 4 if j == height - 1 else 3 if w == 0 else 1 if w == wide - 1 else 2
                    cells[(at + w, y - j)] = max(0, i - 1) if j == 0 and w else i
            at += wide
        return cells
    set_drawn(face, rng, cluster, 3, PAL['celestine'], shadow=0.74)


BISMUTH_GRAINS = [
    [('.4433', '33322', '32221', '22110'), ('.443', '4332', '3322', '3221', '.210')],
    [('443.', '3322', '3221', '.110'), ('.443', '4322', '3221', '.210')],
    [('443', '322', '210'), ('4433', '3221', '.110')],
    [('443', '322', '210'), ('44', '32', '21')],
]


def draw_native_bismuth(face, rng, host):
    """Native bismuth (0.169.0): blocky grains of silver-pink metal, the biggest tarnished gold, blue and violet along its
    shaded edge."""
    pal, tarnish = PAL['native_bismuth'], PAL['bismuth_tarnish']
    grains = set_shapes(face, rng, BISMUTH_GRAINS, 4, pal)
    for cells, many in zip(grains, (4, 0, 2)):
        edge = sorted((c for c, i in cells.items() if i < 2), key=lambda c: (c[0] - c[1], c[0]))
        for i, c in enumerate(edge[:many]):
            face.put(*c, tarnish[(0, 1, 1, 2)[i] if many > 2 else i])


def draw_wolframite(face, rng, host, lean=False):
    """Wolframite (0.169.0): a flat vein of milky quartz that meets the block's sides at the same rows, so that it runs on
    from block to block, brown-black blades standing across it, as at Panasqueira, a dull metallic light down each. Lean,
    the vein is thin and broken, a blade or two in it."""
    pal, quartz = PAL['wolframite'], PAL['quartz']
    waves, height = rng.choice((1, 2)), rng.choice((-1, 1)) * rng.uniform(0.8, 1.6)
    middle = [8 + round(height * math.sin(math.pi * waves * (x + 0.5) / 16)) for x in range(16)]
    gap = rng.randint(4, 11)
    vein = set()
    for x, y in enumerate(middle):
        if lean and abs(x - gap) <= 1:
            continue
        vein |= {(x, y)} if lean else {(x, y), (x, y + 1)} | ({(x, y - 1)} if 2 <= x <= 13 and rng.random() < 0.7 else set())
    for (x, y) in vein:
        top, foot = (x, y - 1) not in vein, (x, y + 1) not in vein
        face.put(x, y, quartz[2 if top or lean else 0 if foot else 1])
    # the blades: two or three across the vein, in twos side by side, and a small one off by itself
    blades, x = {}, rng.randint(1, 3)
    while x < 13 and (not lean or len(blades) < 12):
        wide = rng.choice((2, 2, 1))
        for at in range(x, min(15, x + wide)):
            up, down = rng.randint(1, 4), rng.randint(1, 3)
            for y in range(middle[at] - up, middle[at] + down + 1):
                blades[(at, y)] = 3 if y == middle[at] - up else 2 if at == x and wide > 1 else 1 if y < middle[at] + down else 0
        x += wide + (rng.randint(2, 4) if not lean else rng.randint(5, 7))
    for c, i in blades.items():
        face.put(*c, pal[i])
    shadowed(face, vein | set(blades), 0.8)


def draw_heavy_sand(face, rng, host):
    """Heavy sand (0.169.0): dark layers through the beach's sand, where the waves left its heaviest grains together: brown
    grains with honey, orange and cream ones among them, each layer meeting the block's sides at the same rows, so that
    they run on from block to block."""
    dark, bright = PAL['heavy_sand'], PAL['heavy_grains']
    for row, thick in ((3, 2), (8, 3), (13, 2)):
        waves, height = rng.choice((1, 2)), rng.choice((-1, 1)) * rng.uniform(0.7, 1.3)
        gap, wide = (rng.randint(3, 12), rng.randint(2, 3)) if thick < 3 else (rng.randint(3, 12), 0)
        layer = []
        for x in range(16):
            near = abs(x - gap)
            if near < wide:
                continue
            y0 = row + round(height * math.sin(math.pi * waves * (x + 0.5) / 16))
            t = 1 if near == wide or thick == 2 and rng.random() < 0.3 else thick - (1 if rng.random() < 0.4 else 0)
            for y in range(y0, y0 + t):
                face.put(x, y, dark[rng.choice((0, 1, 1, 2, 2, 3))])
                layer.append((x, y))
            face.shade_rock(x, y0 + t, 0.92)
        for c in rng.sample(layer, 5 if thick == 3 else 3):
            face.put(*c, rng.choice(bright))


COLUMBITE_PRISMS = [
    [('.332..', '33222.', '222133', '121321', '121221', '010210'), ('..33.', '.3332', '33222', '22121', '12121', '01010')],
    [('.33', '332', '221', '121', '010'), ('.332', '3322', '2221', '1210')],
    [('33', '21', '10')],
]


def draw_columbite(face, rng, host):
    """Columbite (0.169.0) in pegmatite: stubby dark prisms ribbed along their length, blue-grey on top where they face
    the light."""
    set_shapes(face, rng, COLUMBITE_PRISMS, 3, PAL['columbite'], shadow=0.8, turn=False)


MOLYBDENITE_FLAKES = (('.33', '322', '21.'), ('.332', '3221', '.11.'), ('332', '.21'), ('33', '21'))


def draw_molybdenite(face, rng, host):
    """Molybdenite (0.169.0): soft lead-blue flakes strung along a thin veinlet of quartz through the granite, a flake or
    two beside it."""
    quartz, pal = PAL['quartz'], PAL['molybdenite']
    down = rng.random() < 0.5
    y, slope = rng.uniform(3, 5) if down else rng.uniform(10, 12), rng.uniform(0.35, 0.6) * (1 if down else -1)
    line = [(x, round(y + slope * x + 0.7 * math.sin(x * 0.7 + y))) for x in range(16)]
    line = [c for c in line if 0 <= c[1] < 16]
    for (x, row) in line:
        r, g, b, a = face.px[x, row]
        face.px[x, row] = tuple(round(0.2 * c + 0.8 * q) for c, q in zip((r, g, b), quartz[1])) + (255,)
    at = rng.randint(1, 2)
    while at < len(line) - 2:
        rows = rng.choice(MOLYBDENITE_FLAKES)
        x, row = line[at]
        cells = {c: i for c, i in typed(rows, x, row - 1).items() if 0 <= c[0] < 16 and 0 <= c[1] < 16}
        if face.free(cells):
            for c, i in cells.items():
                face.put(*c, pal[i])
            shadowed(face, cells, 0.8)
        at += len(rows[0]) + rng.randint(2, 3)
    set_shapes(face, rng, MOLYBDENITE_FLAKES, 2, pal, shadow=0.8)


# arsenopyrite's prisms, long rhombs with a ridge down the middle: the upper left edge bright, the far side in half shade
ARSENOPYRITE_PRISMS = [
    [('..4..', '.431.', '.431.', '44321', '43321', '43321', '.321.', '.210.', '..0..'),
     ('..4..', '.431.', '44321', '43321', '.321.', '.210.', '..0..')],
    [('..4..', '.431.', '44321', '.321.', '..0..'), ('.4.', '431', '432', '321', '210', '.0.')],
    [('.4.', '431', '432', '321', '.0.'), ('.4.', '431', '321', '.0.')],
    [('.4.', '431', '.0.'), ('4.', '42', '.1')],
]


def draw_arsenopyrite(face, rng, host):
    """Arsenopyrite (0.169.0): silver-white prisms, their ends rhombs, one side of each bright and the other in shade,
    whiter and a little warmer than galena's cubes."""
    set_shapes(face, rng, ARSENOPYRITE_PRISMS, 4, PAL['arsenopyrite'], shadow=0.72)


def draw_stibnite(face, rng, host):
    """Stibnite (0.169.0): bundles of long steel-grey needles lying side by side, slanting a little, their ends uneven,
    light and dark by turns."""
    def bundle(n, x, y):
        needles, long = ((4, 8), (3, 6), (2, 4))[n]
        lean, cells = rng.choice((-1, 1)), {}
        for m in range(needles):
            foot, head = rng.randint(0, 1), long - rng.randint(0, 2)
            for j in range(foot, head):
                lit = m % 2 == 0
                cells[(x + m + lean * (j // 3), y - j)] = (4 if lit else 2) if j == head - 1 else 3 if lit else 1 if j > foot else 0
        return swapped(cells, x, y) if rng.random() < 0.5 else cells
    set_drawn(face, rng, bundle, 3, PAL['stibnite'], shadow=0.76)


def draw_calaverite(face, rng, host):
    """Calaverite (0.169.0): pale brassy blades, ridged along their length, each lying in a little milky quartz."""
    pal, quartz = PAL['calaverite'], PAL['quartz']
    for n in range(3):
        for _ in range(80):
            length = (rng.randint(5, 6), rng.randint(4, 5), 3)[n]
            dx, dy = rng.choice(((1, 0), (1, -1), (1, 1)))
            x, y = rng.randint(1, 14), rng.randint(1, 14)
            blade = {}
            for i in range(length):
                blade[(x + dx * i, y + dy * i)] = 3 if i in (0, 1) else 2
                blade[(x + dx * i, y + dy * i + 1)] = 1 if i % 2 else 0
            bed = {(cx + a, cy + b) for (cx, cy) in blade for a, b in ((-1, 0), (0, 1), (1, 0), (0, -1))} - set(blade)
            bed = {c for c in bed if rng.random() < 0.55}
            if face.free(blade, 1) and face.free(bed, 0):
                break
        else:
            continue
        for (cx, cy) in bed:
            face.put(cx, cy, quartz[2 if cy <= y else 1])
        for (cx, cy), i in blade.items():
            face.put(cx, cy, pal[i])
        shadowed(face, set(blade) | bed, 0.8)


BORAX_PRISMS = [[block_of(3, 5), ['.444', '4332', '3321', '3321', '3321', '.21.']], [block_of(2, 4), block_of(3, 3)],
                [block_of(2, 3), block_of(2, 4)], [block_of(2, 2)]]


def draw_borax(face, rng, host):
    """Borax (0.169.0): stubby white crystals, square-cornered, grown in the clay of a dried-up lake."""
    set_shapes(face, rng, BORAX_PRISMS, 4, PAL['borax'], shadow=0.78)


SYLVITE_CUBES = [
    [('33332', '32221', '32221', '32221', '21110'), ('3333', '3221', '3221', '2110')],
    [('3333', '3221', '3221', '2110'), ('3332', '3221', '2110')],
    [('333', '321', '210'), ('33', '21')],
]


def draw_sylvite(face, rng, host):
    """Sylvite (0.169.0): red cubes in the pink-white of the salt they settled in, lit along their top and left edges."""
    set_shapes(face, rng, SYLVITE_CUBES, 3, PAL['sylvite'], shadow=0.86)


DRAW = {'bog_iron': draw_bog_iron, 'hematite': draw_hematite, 'magnetite': draw_magnetite,
        'malachite': draw_malachite, 'chalcopyrite': draw_chalcopyrite, 'native_copper': draw_native_copper,
        'sphalerite': draw_sphalerite, 'gold_quartz': draw_gold_quartz, 'ilmenite': draw_ilmenite,
        'pyrite': draw_pyrite, 'sulfur': draw_sulfur, 'lapis': draw_lapis, 'diamond': draw_diamond,
        'cassiterite': draw_cassiterite, 'galena': draw_galena, 'armalcolite': draw_armalcolite,
        'nether_quartz': draw_nether_quartz, 'cinnabar': draw_cinnabar, 'chromite': draw_chromite,
        'pentlandite': draw_pentlandite, 'spodumene': draw_spodumene, 'lepidolite': draw_lepidolite,
        'pollucite': draw_pollucite, 'uraninite': draw_uraninite, 'carnotite': draw_carnotite,
        'willemite': draw_willemite, 'fluorite': draw_fluorite, 'barite': draw_barite, 'celestine': draw_celestine,
        'native_bismuth': draw_native_bismuth, 'wolframite': draw_wolframite, 'heavy_sand': draw_heavy_sand,
        'columbite': draw_columbite, 'molybdenite': draw_molybdenite, 'arsenopyrite': draw_arsenopyrite,
        'stibnite': draw_stibnite, 'calaverite': draw_calaverite, 'borax': draw_borax, 'sylvite': draw_sylvite}


def ore_faces(mineral, host, k=0):
    """face -> the rock's texture an ore's face is drawn on, in its k-th look. A coal seam's block in a rock of one
    texture has sides, where its bedding shows, and a top and bottom."""
    faces = host_faces(host, k)
    if mineral == 'coal' and 'all' in faces:
        return {'side': faces['all'], 'end': faces['all']}
    return faces


def ore_face(mineral, host, face_name, img, k=0, lean=False):
    if mineral == 'nether_quartz' and NETHER_QUARTZ_LOOK == 'vanilla':
        return lifted_nether_quartz(img, k)
    return ore_drawing(mineral, host, face_name, img, k, lean).img


# how much of an ore's mineral its lean look keeps, about
LEAN_SHARE = 0.42


def grains_of(cells):
    """The grains a drawing is made of: its cells in the sets that touch, corners too."""
    left, grains = set(cells), []
    while left:
        todo = [min(left)]
        left.remove(todo[0])
        grain = set(todo)
        while todo:
            x, y = todo.pop()
            for near in ((x + dx, y + dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                if near in left:
                    left.remove(near)
                    grain.add(near)
                    todo.append(near)
        grains.append(grain)
    return grains


def lean_drawing(mineral, host, face_name, img, k):
    """An ore's face in its lean look (0.163.0): the rich one's drawing with more than half of its grains left out, each
    one that stays whole, with its shadow. Where the rich one is all one grain, of another drawing like it."""
    if mineral == 'coal' and face_name == 'side':
        face = Face(img)
        draw_thin_seam(face, k)
        return face
    if mineral == 'wolframite':
        face = Face(img)
        draw_wolframite(face, random.Random(f'{mineral}{face_name}{k}'), host, True)
        return face
    look = k
    rich = ore_drawing(mineral, host, face_name, img, look)
    while len(grains_of(rich.taken)) < 2 and look < 12:
        look += VARIANTS
        rich = ore_drawing(mineral, host, face_name, img, look)
    grains = grains_of(rich.taken)
    random.Random(f'{mineral}{face_name}{k}').shuffle(grains)
    face, most = Face(img), LEAN_SHARE * len(rich.taken)
    for grain in grains:
        if face.taken and len(face.taken) + len(grain) > 1.15 * most:
            continue
        for (x, y) in grain:
            face.put(x, y, rich.px[x, y][:3])
        if len(face.taken) >= most:
            break
    for (x, y) in face.taken:
        for shade in ((x + 1, y), (x, y + 1), (x + 1, y + 1)):
            if max(shade) < 16 and shade not in rich.taken:
                face.px[shade] = rich.px[shade]
    if hasattr(rich, 'dark'):
        face.dark = rich.dark & face.taken
    return face


def ore_drawing(mineral, host, face_name, img, k=0, lean=False):
    """An ore's face as it is drawn, with the pixels of it that are mineral (Face.taken), which gen_uv.py makes glow."""
    if lean:
        return lean_drawing(mineral, host, face_name, img, k)
    # the same pattern in every rock, as vanilla's stone and deepslate ores share theirs; each face of a block its own,
    # and each look its own
    seed = sum(ord(ch) * (i + 1) for i, ch in enumerate(mineral)) * 31 + {'all': 0, 'side': 1, 'end': 2, 'top': 2,
                                                                           'bottom': 3}[face_name]

    def draw(seed):
        face = Face(img)
        if mineral == 'coal':
            draw_coal(face, random.Random(seed), host, face_name)
        else:
            DRAW[mineral](face, random.Random(seed), host)
        return face
    first = draw(seed)
    if k == 0:
        return first
    # the other looks show as much mineral as the first, in other places: of a few patterns, the first within an
    # eighth of it, else the nearest (the drawings pick how many grains and how big, and some find no room for one)
    best = None
    for attempt in range(16):
        face = draw(seed + 7919 * k + 104729 * attempt)
        off = abs(len(face.taken) - len(first.taken)) / max(1, len(first.taken))
        if best is None or off < best[0]:
            best = (off, face)
        if off <= 0.125:
            break
    return best[1]


def recolour(img, pal, rng=None, jitter=0):
    """A texture's light and dark kept, its colours swapped for a palette's, darkest first."""
    out = img.copy()
    px = out.load()
    lum = sorted({sum(px[x, y][:3]) for x in range(16) for y in range(16)})
    lo, hi = lum[0], max(lum[-1], lum[0] + 1)
    for y in range(16):
        for x in range(16):
            t = (sum(px[x, y][:3]) - lo) / (hi - lo)
            if rng and jitter:
                t = max(0.0, min(1.0, t + rng.uniform(-jitter, jitter)))
            f = t * (len(pal) - 1)
            i = min(len(pal) - 2, int(f))
            px[x, y] = tuple(round(pal[i][k] + (pal[i + 1][k] - pal[i][k]) * (f - i)) for k in range(3)) + (255,)
    return out


def own_rock(name, k):
    """A vanilla texture an own rock is made from, mirrored on every other look."""
    img = C.jar_png(C.MC, f'assets/minecraft/textures/block/{name}.png')
    return ImageOps.mirror(img) if k % 2 else img


def bauxite_texture(k=0):
    """Laterite: terracotta's grain recoloured red-brown, full of round pea-sized grains (pisoliths)."""
    rng = random.Random(4201 + 101 * k)
    face = Face(recolour(own_rock('terracotta', k), [(86, 38, 21), (112, 52, 29), (134, 64, 35), (156, 78, 43)]))
    for _ in range(10):
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, rng.choice((0.9, 1.3, 1.3))), margin=0)
        if cells:
            face.grain(cells, [(74, 32, 16), (150, 82, 44), (194, 120, 70), (222, 152, 98)], base=2, shadow=0.7)
    return face.img


def lean_bauxite_texture(k=0):
    """Bauxite's lean look (0.163.0): the earth a blanket of it gives out into, a little red all over and laterite in soft
    patches, with half its grains."""
    rng = random.Random(5201 + 101 * k)
    img = host_faces('dirt', k)['all'].convert('RGBA')
    red = recolour(own_rock('terracotta', k), [(86, 38, 21), (112, 52, 29), (134, 64, 35), (156, 78, 43)]).load()
    patches = [(rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(3.5, 5.5)) for _ in range(4)]
    px = img.load()
    for x in range(16):
        for y in range(16):
            # the patches run on over the block's sides, as the earth does
            near = max(1 - math.hypot(min(abs(x - px0), 16 - abs(x - px0)), min(abs(y - py0), 16 - abs(y - py0))) / r
                       for px0, py0, r in patches)
            much = 0.75 if near > 0.32 + rng.uniform(-0.2, 0.2) else 0.18
            px[x, y] = tuple(round((1 - much) * a + much * b) for a, b in zip(px[x, y][:3], red[x, y][:3])) + (255,)
    face = Face(img)
    for _ in range(5):
        cells = place(face, rng, lambda x, y: disc(x + 0.5, y + 0.5, rng.choice((0.9, 1.3, 1.3))), margin=0)
        if cells:
            face.grain(cells, [(74, 32, 16), (150, 82, 44), (194, 120, 70), (222, 152, 98)], base=2, shadow=0.7)
    return face.img


def rock_salt_texture(k=0):
    """Halite: calcite's grain recoloured pink-white, cut by the straight edges of its cubic cleavage."""
    rng = random.Random(4202 + 101 * k)
    img = recolour(own_rock('calcite', k), [(186, 160, 154), (212, 190, 184), (232, 216, 210), (246, 238, 234)])
    face = Face(img)
    for _ in range(4):
        x0, y0, s = rng.randint(0, 11), rng.randint(0, 11), rng.randint(3, 5)
        for t in range(s):
            face.put(x0 + t, y0, (250, 246, 242))          # a lit top edge
            face.put(x0 + s, y0 + t, (176, 146, 140))      # a shaded side
        face.put(x0 + s, y0 + s, (168, 136, 130))
    return face.img


def kimberlite_texture(k=0):
    """Kimberlite: tuff's grain recoloured a dark blue-grey, with grains of green olivine; dull, and no darker than
    deepslate. No pale bits of other rock: the same few in every block made a grid of dots across a pipe's face, and the
    pipe has whole blocks of the rock it broke through caught up in it."""
    rng = random.Random(4204 + 101 * k)
    face = Face(recolour(own_rock('tuff', k), PAL['kimberlite']))
    for _ in range(4):
        cells = place(face, rng, lambda x, y: {(x, y)} if rng.random() < 0.5 else {(x, y), (x + 1, y)}, margin=0)
        if cells:
            for (x, y) in cells:
                face.put(x, y, PAL['olivine'][rng.randint(0, 1)])
    return face.img


def pegmatite_texture(k=0):
    """Pegmatite (0.128.0): the coarsest granite, its crystals a finger long and more. Calcite's grain recoloured the
    cream of its feldspar, broken by two big blocky patches of smoky grey quartz, each lit along its top edge and shaded
    along its foot, and a small silvery book of mica, striped and glinting. Few marks, as its crystals are few and
    big."""
    rng = random.Random(4205 + 101 * k)
    face = Face(recolour(own_rock('calcite', k), PAL['pegmatite']))
    quartz, mica = PAL['pegmatite_quartz'], PAL['pegmatite_mica']

    def patch(x, y):
        w, h, slant = rng.randint(3, 5), rng.randint(3, 4), rng.choice((0, 1))
        return {(x + i + (j * slant) // 2, y + j) for j in range(h) for i in range(w)}

    for _ in range(2):
        cells = place(face, rng, patch, margin=0)
        if not cells:
            continue
        for (x, y) in cells:
            i = 1
            if (x, y - 1) not in cells:
                i = 2
            elif (x + 1, y) not in cells or (x, y + 1) not in cells:
                i = 0
            face.put(x, y, quartz[i])
        top = min(cells, key=lambda c: (c[1], c[0]))
        face.put(top[0], top[1], quartz[3])
    cells = place(face, rng, lambda x, y: {(x + i, y + j) for i in range(3) for j in range(2)}, margin=1)
    if cells:
        for (x, y) in cells:
            face.put(x, y, mica[2] if (x + y) % 2 == 0 else mica[1])
        face.put(min(cells)[0], min(c[1] for c in cells), mica[3])
        for (x, y) in cells:
            if (x + 1, y + 1) not in cells:
                face.shade_rock(x + 1, y + 1, 0.85)
    return face.img


# the flat breaks in vein quartz, as corners round their middle: long wedges and slabs, as it splits
VEIN_QUARTZ_FACETS = [
    ((-5, -2), (3, -4), (5, 0), (-2, 4)), ((-4, 1), (0, -4), (4, -2), (2, 3)), ((-3, -4), (4, -1), (1, 4), (-4, 2)),
    ((-5, 1), (-1, -3), (5, -1), (1, 2)), ((-2, -4), (3, -2), (2, 3), (-3, 2)),
]


def vein_quartz_texture(k=0):
    """Vein quartz (0.170.0), the milky quartz a vein is filled with: cloudy white with a cool cast, broken into a few flat
    facets, each a tone clearer than the rest, lit along its upper left and shaded along its lower right, and a hairline
    crack or two. The facets run on over the block's sides."""
    rng = random.Random(4306 + 101 * k)
    img = recolour(own_rock('calcite', k), PAL['vein_quartz'])
    px = img.load()
    pal, taken = PAL['vein_quartz_facets'], set()

    def inside(corners, x, y):
        sign = 0
        for (x0, y0), (x1, y1) in zip(corners, corners[1:] + corners[:1]):
            cross = (x1 - x0) * (y - y0) - (y1 - y0) * (x - x0)
            if cross:
                if sign and (cross > 0) != (sign > 0):
                    return False
                sign = cross
        return True

    for corners in rng.sample(VEIN_QUARTZ_FACETS, 3):
        flip = rng.choice((-1, 1))
        corners = [(x * flip, y) for x, y in corners]
        for _ in range(80):
            cx, cy = rng.randint(0, 15), rng.randint(0, 15)
            cells = {(cx + x, cy + y) for x in range(-6, 7) for y in range(-6, 7) if inside(corners, x, y)}
            if not any(((x + dx) % 16, (y + dy) % 16) in taken for x, y in cells for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                break
        else:
            continue
        for x, y in cells:
            lit = (x, y - 1) not in cells or (x - 1, y) not in cells
            dim = (x, y + 1) not in cells or (x + 1, y) not in cells
            px[x % 16, y % 16] = pal[3 if lit and not dim else 1 if dim and not lit else 2] + (255,)
            taken.add((x % 16, y % 16))
        # a hairline crack runs on from one corner of it
        x, y = max(cells, key=lambda c: (c[0] + c[1], c[0]))
        for n in range(rng.randint(2, 4)):
            x, y = x + 1, y + rng.choice((0, 1))
            if (x % 16, y % 16) in taken:
                break
            px[x % 16, y % 16] = pal[0] + (255,)
    return img


# ------------------------------------------------------------------------------------------------ items

def lump_mask(rng, cx=7.5, cy=8.0, r=4.6, lobes=3):
    mask = set()
    for _ in range(lobes):
        ox, oy, rr = rng.uniform(-1.6, 1.6), rng.uniform(-1.3, 1.3), r * rng.uniform(0.7, 0.95)
        mask |= disc(cx + ox, cy + oy, rr)
    return {(x, y) for (x, y) in mask if 1 <= x <= 14 and 2 <= y <= 14}


def shade_lump(img, mask, pal, rng, cx=7.5, cy=8.0, jitter=0.2):
    px = img.load()
    for (x, y) in mask:
        t = 0.55 - (x - cx) / 11 - (y - cy) / 9 + rng.uniform(-jitter, jitter)
        i = max(0, min(len(pal) - 1, int(t * len(pal))))
        if any(n not in mask for n in ((x + 1, y), (x, y + 1))):
            i = max(0, i - 1)
        px[x, y] = pal[i] + (255,)
    # a dark outline round it, as vanilla's items have
    for (x, y) in mask:
        for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if n not in mask and 0 <= n[0] < 16 and 0 <= n[1] < 16:
                px[n] = tuple(int(c * 0.45) for c in pal[0]) + (255,)


# The ores' items are drawn pixel by pixel in gen_ore_items (0.61.1), all but gold quartz's, which keeps 0.52.2's:
# vanilla's nether quartz in milky quartz's colour, flecked with gold (Taran asked for it kept).
def gold_quartz_texture():
    img = C.restyle(C.texture('minecraft:item/quartz'), PAL['quartz'][2], 1.0, None, floor=0.2)
    px = img.load()
    rng = random.Random(sum(map(ord, 'gold_quartz')) * 17)
    opaque = {(x, y) for y in range(16) for x in range(16) if px[x, y][3]}
    inner = sorted(p for p in opaque if all((p[0] + dx, p[1] + dy) in opaque
                                            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))))
    for p in rng.sample(inner, 5):
        px[p] = PAL['gold'][rng.randint(1, 2)] + (255,)
    return img


def item_texture(name):
    import gen_ore_items
    if name in gen_ore_items.ART:
        return gen_ore_items.texture(name)
    if name == 'gold_quartz':
        return gold_quartz_texture()
    rng = random.Random(sum(map(ord, name)) * 17)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    if name == 'native_copper':
        # a branching nugget of copper
        pal = PAL['native_copper']
        cells = set()
        for (x, y) in walk(rng, 3, 12, 9, 1, -1):
            cells |= {(x, y), (x + 1, y)}
        for (bx, by) in ((6, 9), (8, 6), (5, 10)):
            for (x, y) in walk(rng, bx, by, 3, rng.choice((1, -1)), -1):
                cells.add((x, y))
        mask = {(x, y) for (x, y) in cells if 0 <= x < 16 and 0 <= y < 16}
        shade_lump(img, mask, [(120, 56, 24), (180, 96, 48), (222, 134, 78), (250, 182, 132)], rng, jitter=0.1)
        for (x, y) in list(mask)[:2]:
            px[x, y] = PAL['patina'][0] + (255,)
        return img
    pal = {'zinc_calcine': PAL['zinc_calcine'], 'litharge': PAL['litharge']}[name]
    mask = lump_mask(rng)
    shade_lump(img, mask, pal, rng)
    spots = sorted(mask)
    if name == 'zinc_calcine':
        for (x, y) in rng.sample(spots, 9):
            px[x, y] = PAL['zinc_calcine'][0] + (255,)
    elif name == 'litharge':
        # scaly, flecked with the red of minium where it roasted longest
        for (x, y) in rng.sample(spots, 6):
            px[x, y] = (186, 70, 40, 255)
    return img


# ------------------------------------------------------------------------------------------------ files

def textures():
    for k in range(VARIANTS):
        for mineral, (_, _, _, _, hosts) in MINERALS.items():
            if mineral in HIDDEN:
                continue
            for host in hosts:
                for face_name, img in ore_faces(mineral, host, k).items():
                    suffix = '' if face_name == 'all' else '_' + face_name
                    for lean in (False, True) if mineral in OUTCROPS else (False,):
                        G.save_png(ore_face(mineral, host, face_name, img, k, lean),
                                   G.asset('textures', 'block', 'ore',
                                           variant(block_id(mineral, host), k, lean) + suffix + '.png'))
        for name, draw in (('bauxite_ore', bauxite_texture), ('rock_salt', rock_salt_texture),
                           ('kimberlite', kimberlite_texture), ('pegmatite', pegmatite_texture),
                           ('vein_quartz', vein_quartz_texture)):
            G.save_png(draw(k), G.asset('textures', 'block', variant(name, k) + '.png'))
        G.save_png(lean_bauxite_texture(k), G.asset('textures', 'block', variant('bauxite_ore', k, True) + '.png'))
    for name in ITEMS:
        G.save_png(item_texture(name), G.asset('textures', 'item', name + '.png'))


def rock_looks(host):
    """The models a rock's own blockstate shows it in (a pillar's standing up), the one it picks at each place picked the
    same way by any block with the same list."""
    ns, name = HOSTS[host][0].split(':')
    jar = {'minecraft': C.MC, 'create': C.CREATE}[ns]
    variants = json.loads(jar.read(f'assets/{ns}/blockstates/{name}.json').decode('utf-8'))['variants']
    return variants[''] if '' in variants else variants['axis=y']


def models():
    """A model for each look of each ore block and own rock, and a blockstate that picks one of them at random for each
    block (the item shows the first), from the rich looks or the lean ones as its state says. A hidden ore's are its
    rock's own, and its item is drawn as a UV Lamp shows it (gen_uv.lit_ore)."""
    for mineral, (_, _, _, _, hosts) in MINERALS.items():
        for host in hosts:
            name = block_id(mineral, host)
            if mineral in HIDDEN:
                D.states(name, {'variants': {'': rock_looks(host)}})
                D.item_model(name, {'parent': 'minecraft:block/cube_all',
                                    'textures': {'all': f'esoterra_core:block/ore/{name}_lit'}})
                continue
            look = HOSTS[host][1]
            column = look in ('COLUMN', 'PILLAR') or 'end' in ore_faces(mineral, host)

            def looks(lean):
                models = []
                for k in range(VARIANTS):
                    tex = f'esoterra_core:block/ore/{variant(name, k, lean)}'
                    if column:
                        model = {'parent': 'minecraft:block/cube_column',
                                 'textures': {'side': tex + '_side', 'end': tex + '_end'}}
                    elif look == 'SANDSTONE':
                        model = {'parent': 'minecraft:block/cube_bottom_top',
                                 'textures': {'top': tex + '_top', 'side': tex + '_side', 'bottom': tex + '_bottom'}}
                    else:
                        model = {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}}
                    D.model(variant(name, k, lean), model)
                    weight = THIN_SEAM_WEIGHTS[k] if lean and mineral == 'coal' else 1
                    models.append(dict({'model': f'esoterra_core:block/{variant(name, k, lean)}'},
                                       **({'weight': weight} if weight > 1 else {})))
                return models
            turns = {'axis=x': {'x': 90, 'y': 90}, 'axis=y': {}, 'axis=z': {'x': 90}} if look == 'PILLAR' else {'': {}}
            states = {'lean=false': looks(False), 'lean=true': looks(True)} if mineral in OUTCROPS else {'': looks(False)}
            D.states(name, {'variants': {','.join(filter(None, (axis, state))): [dict(m, **turn) for m in models]
                                         for state, models in states.items() for axis, turn in turns.items()}})
            D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    for name in OWN_ROCKS:
        def looks(lean):
            for k in range(VARIANTS):
                D.model(variant(name, k, lean), {'parent': 'minecraft:block/cube_all',
                                                 'textures': {'all': f'esoterra_core:block/{variant(name, k, lean)}'}})
            return [{'model': f'esoterra_core:block/{variant(name, k, lean)}'} for k in range(VARIANTS)]
        D.states(name, {'variants': {'lean=false': looks(False), 'lean=true': looks(True)} if name == 'bauxite_ore'
                        else {'': looks(False)}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})
    for name in ITEMS:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


def ore_loot(name, drop, low, high):
    """An ore's loot as vanilla's: itself with Silk Touch, else its mineral, more with Fortune, and nothing beside it."""
    functions = []
    if (low, high) != (1, 1):
        functions.append({'function': 'minecraft:set_count', 'add': False,
                          'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}})
    functions += [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune',
                   'formula': 'minecraft:ore_drops'}, {'function': 'minecraft:explosion_decay'}]
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
        'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': f'esoterra_core:{name}', 'conditions': [{
                'condition': 'minecraft:match_tool',
                'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}]},
            {'type': 'minecraft:item', 'name': drop, 'functions': functions}]}]}],
        'random_sequence': f'esoterra_core:blocks/{name}'}


def loot():
    for mineral, (_, drop, low, high, hosts) in MINERALS.items():
        for host in hosts:
            name = block_id(mineral, host)
            G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), ore_loot(name, drop, low, high))
    for name, drop, low, high in (('bauxite_ore', 'bauxite', 1, 2), ('rock_salt', 'salt', 2, 4)):
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'),
                     ore_loot(name, f'esoterra_core:{drop}', low, high))
    for name in ('kimberlite', 'pegmatite', 'vein_quartz'):
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))


# the metal each mineral is an ore of, for forge:ores/<metal>
METAL = {'bog_iron': 'iron', 'hematite': 'iron', 'magnetite': 'iron', 'malachite': 'copper',
         'chalcopyrite': 'copper', 'native_copper': 'copper', 'sphalerite': 'zinc', 'gold_quartz': 'gold',
         'ilmenite': 'titanium', 'pyrite': 'sulfur', 'sulfur': 'sulfur', 'coal': 'coal', 'lapis': 'lapis',
         'diamond': 'diamond', 'cassiterite': 'tin', 'galena': 'lead', 'armalcolite': 'titanium',
         'nether_quartz': 'quartz', 'cinnabar': 'cinnabar', 'chromite': 'chromium', 'pentlandite': 'nickel',
         'spodumene': 'lithium', 'lepidolite': 'rubidium', 'pollucite': 'caesium', 'uraninite': 'uranium',
         'carnotite': 'uranium', 'scheelite': 'tungsten', 'powellite': 'molybdenum', 'willemite': 'zinc',
         'fluorite': 'fluorite', 'barite': 'barium', 'celestine': 'strontium', 'native_bismuth': 'bismuth',
         'wolframite': 'tungsten', 'heavy_sand': 'heavy_sand', 'columbite': 'niobium', 'molybdenite': 'molybdenum',
         'arsenopyrite': 'arsenic', 'stibnite': 'antimony',
         # tellurium's, though it holds gold: Esoterra: Depths takes forge:ores/gold out of its Upper Caves
         'calaverite': 'tellurium', 'borax': 'boron', 'sylvite': 'potassium'}
# the minerals that are raw ore as vanilla's raw iron, copper and gold are: Create crushes them, the crucible melts them.
# Not cassiterite: tin melts Warm, but its ore gives it up only Hot, so it has a melting of its own (recipes)
RAW = {'bog_iron': 'iron', 'hematite': 'iron', 'magnetite': 'iron', 'malachite': 'copper', 'native_copper': 'copper',
       'gold_quartz': 'gold'}


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    hard, soft = [], []
    for mineral, (tier, _, _, _, hosts) in MINERALS.items():
        names = ore_blocks(mineral)
        for host in hosts:
            (soft if HOSTS[host][2] else hard).append(block_id(mineral, host))
        if tier == 'STONE':
            D.add_tag('minecraft', 'blocks', 'needs_stone_tool', m(names))
        elif tier == 'IRON':
            D.add_tag('minecraft', 'blocks', 'needs_iron_tool', m(names))
        for kind in ('blocks', 'items'):
            D.add_tag('esoterra_core', kind, f'ores/{mineral}', m(names))
            D.add_tag('forge', kind, f'ores/{METAL[mineral]}', m(names))
            D.add_tag('forge', kind, 'ores', m(names))
            D.add_tag('forge', kind, 'ores_in_ground/stone', m([block_id(mineral, 'stone')] if 'stone' in hosts else []))
            D.add_tag('forge', kind, 'ores_in_ground/deepslate',
                      m([block_id(mineral, 'deepslate')] if 'deepslate' in hosts else []))
            D.add_tag('forge', kind, 'ore_rates/dense' if mineral == 'lapis' else 'ore_rates/singular', m(names))
            # vanilla's own tags for the ores whose drops are their own items, never raw ore (blocks and items alike)
            if mineral in ('coal', 'lapis', 'diamond'):
                D.add_tag('minecraft', kind, f'{mineral}_ores', m(names))
        # vanilla's own ore block tags, which other mods key on and piglins guard gold by (blocks only: the item tags
        # would hand the ores to vanilla's and Create's recipes for raw ore)
        if METAL[mineral] in ('iron', 'copper', 'gold'):
            D.add_tag('minecraft', 'blocks', f'{METAL[mineral]}_ores', m(names))
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', m(hard + ['bauxite_ore', 'rock_salt', 'kimberlite',
                                                                   'pegmatite', 'vein_quartz']))
    # kimberlite and pegmatite are the overworld's rock as stone and deepslate are: moss, sculk and dripstone grow
    # over them
    D.add_tag('minecraft', 'blocks', 'base_stone_overworld', m(['kimberlite', 'pegmatite']))
    D.add_tag('minecraft', 'blocks', 'mineable/shovel', m(soft))
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', m(['bauxite_ore']))
    for kind in ('blocks', 'items'):
        D.add_tag('forge', kind, 'ores/aluminum', m(['bauxite_ore']))
        D.add_tag('forge', kind, 'ores/aluminium', m(['bauxite_ore']))
        D.add_tag('forge', kind, 'ores/salt', m(['rock_salt']))
        D.add_tag('forge', kind, 'ores', m(['bauxite_ore', 'rock_salt']))
    for mineral, metal in RAW.items():
        D.add_tag('forge', 'items', f'raw_materials/{metal}', m([mineral]))
        D.add_tag('forge', 'items', 'raw_materials', m([mineral]))
    # Create's zinc ore smelts straight into zinc by forge:ores/zinc, which sphalerite's ores are now: that is off,
    # as sphalerite is roasted first (its old zinc ore still crushes)
    G.disabled('create', 'smelting/zinc_ingot_from_ore')
    G.disabled('create', 'blasting/zinc_ingot_from_ore')
    # Create crushes any tin or lead ore (forge:ores/tin, forge:ores/lead, which cassiterite's and galena's ores are)
    # into its crushed raw tin or lead, which only other mods wash: those two recipes are taken over, so any tin or lead
    # ore, another mod's too, crushes into cassiterite or galena as this mod's own do (recipes below)
    for metal, mineral in (('tin', 'cassiterite'), ('lead', 'galena')):
        G.write_json(G.data('create', 'recipes', 'crushing', f'{metal}_ore.json'), {
            'type': 'create:crushing', 'ingredients': [{'tag': f'forge:ores/{metal}'}], 'processingTime': 250,
            'results': [G.item(f'esoterra_core:{mineral}'), {'item': f'esoterra_core:{mineral}', 'chance': 0.75},
                        {'item': 'create:experience_nugget', 'chance': 0.75}]})


def firing(path, ingredient, result, heat, time, byproduct=None, bonus=None):
    G.firing(path, {'item': ingredient}, result, heat, time, bonus=bonus, byproduct=byproduct)


SO2 = 'esoterra_core:sulfur_dioxide'


def recipes():
    # iron: the oxides fire into a bloom as raw iron did, and since 0.87.0 into two at Blazing, as Create's crushed
    # raw iron did before it went
    for mineral in ('bog_iron', 'hematite', 'magnetite'):
        firing(f'iron_bloom_from_{mineral}', f'esoterra_core:{mineral}', 'esoterra_core:iron_bloom', 'searing', 300,
               bonus='blazing')
    firing('hematite_from_pyrite', 'esoterra_core:pyrite', 'esoterra_core:hematite', 'hot', 200, (SO2, 100))
    # Power Grid's electromagnet pulls magnetite clean of its rock: more iron than a bloom. Until 0.87.0 it gave
    # Create's crushed raw iron (one, and three quarters of another); now the iron in it as nuggets, as it pulls the
    # iron out of black sand and slag
    G.recipe('magnetization/magnetite', {
        'type': 'powergrid:magnetization', 'ingredients': [G.item('esoterra_core:magnetite')],
        'results': [G.item('minecraft:iron_nugget', 9), {'item': 'minecraft:iron_nugget', 'count': 9, 'chance': 0.75}]})
    # every metal is cast since 0.92.0 (Taran: "Turn all ingot smelting recipes into crucible melting and casting
    # recipes, except for blister steel and bronze"): what fired into an ingot in the Furnace melts in the crucible,
    # at its metal's heat or the heat it fired at, whichever is hotter, an ingot's worth (90 mB) a piece, and the metal
    # is poured. Malachite, native copper and gold quartz melt as raw copper and gold (gen_crucible_data's raw_*),
    # Searing as their metals do; what is roasted first still roasts in the Furnace
    # copper: chalcopyrite is roasted to matte, and the matte melts down Searing. Its sulfur all goes off in the
    # roasting now (the matte's blowing gave off the last 50 mB until 0.92.0)
    firing('copper_matte', 'esoterra_core:chalcopyrite', 'esoterra_core:copper_matte', 'hot', 200, (SO2, 150))
    G.melting('copper_matte', G.item('esoterra_core:copper_matte'), 'copper', 90)
    # zinc: sphalerite roasted to calcine, and the calcine melted Searing, as it fired until 0.92.0, though zinc
    # itself melts Hot
    firing('zinc_calcine', 'esoterra_core:sphalerite', 'esoterra_core:zinc_calcine', 'hot', 200, (SO2, 100))
    G.melting('zinc_calcine', G.item('esoterra_core:zinc_calcine'), 'zinc', 90, heat='searing')
    # gold: melted out of its quartz, or crushed out of it. Until 0.87.0 it crushed as raw gold into Create's crushed
    # gold, which washed into nine nuggets and half the time a quartz; now the crushing wheel frees both itself
    G.recipe('crushing/gold_quartz', {
        'type': 'create:crushing', 'ingredients': [G.item('esoterra_core:gold_quartz')], 'processingTime': 400,
        'results': [G.item('minecraft:gold_nugget', 9), {'item': 'minecraft:quartz', 'chance': 0.5},
                    {'item': 'create:experience_nugget', 'count': 2, 'chance': 0.75}]})
    # tin: cassiterite melted Hot, as it fired from 0.45.0 to 0.92.0, though tin itself melts Warm
    G.melting('cassiterite', G.item('esoterra_core:cassiterite'), 'tin', 90, heat='hot')
    # lead: galena roasted to litharge, giving off sulfur dioxide, and the litharge melted Hot into lead
    firing('litharge', 'esoterra_core:galena', 'esoterra_core:litharge', 'hot', 200, (SO2, 100))
    G.melting('litharge', G.item('esoterra_core:litharge'), 'lead', 90, heat='hot')
    # titanium: ilmenite crushed is black sand, which the electromagnet sorts into rutile. Since Taran's ask of
    # 2026-11-30 (titanium has to be mined) it is the only black sand: basalt no longer crushes or mills into it, and
    # the beaches' ilmenite sand, which washed into it, is gone
    G.recipe('crushing/black_sand_from_ilmenite', {
        'type': 'create:crushing', 'ingredients': [G.item('esoterra_core:ilmenite')], 'processingTime': 200,
        'results': [G.item('esoterra_core:black_sand'), {'item': 'esoterra_core:black_sand', 'chance': 0.5}]})
    # armalcolite (0.54.0), the moon's own: richer than ilmenite, and with too little iron in it to want sorting
    G.recipe('crushing/rutile_from_armalcolite', {
        'type': 'create:crushing', 'ingredients': [G.item('esoterra_core:armalcolite')], 'processingTime': 200,
        'results': [G.item('esoterra_core:rutile', 2), {'item': 'esoterra_core:rutile', 'chance': 0.5}]})
    # an ore block (as Silk Touch takes it) crushes into its mineral, more than mining gives, as Create's ores do;
    # cassiterite's and galena's are Create's own tin and lead ore crushing, taken over above
    for mineral, (_, drop, low, high, _) in MINERALS.items():
        if mineral in ('cassiterite', 'galena'):
            continue
        if mineral == 'nether_quartz':
            # as Create crushes vanilla's nether quartz ore (crushing/nether_quartz_ore), but with no netherrack back:
            # this mod's crushing gets nothing out of crimsite
            G.recipe('crushing/nether_quartz_ore', {
                'type': 'create:crushing', 'ingredients': [{'tag': 'esoterra_core:ores/nether_quartz'}], 'processingTime': 350,
                'results': [G.item(drop, 2), {'item': drop, 'chance': 0.25},
                            {'item': 'create:experience_nugget', 'chance': 0.75}]})
            continue
        G.recipe(f'crushing/{mineral}_ore', {
            'type': 'create:crushing', 'ingredients': [{'tag': f'esoterra_core:ores/{mineral}'}], 'processingTime': 250,
            'results': [G.item(drop, high), {'item': drop, 'chance': 0.75},
                        {'item': 'create:experience_nugget', 'chance': 0.75}]})
    # bauxite ore's crushing is Create's own aluminium ore crushing, taken over (crushed_ores below)
    # diamonds are won by crushing kimberlite: now and then one is in a block that shows none
    G.recipe('crushing/kimberlite', {
        'type': 'create:crushing', 'ingredients': [G.item('esoterra_core:kimberlite')], 'processingTime': 250,
        'results': [G.item('minecraft:gravel'), {'item': 'minecraft:diamond', 'chance': 0.02}]})
    # vein quartz (0.170.0) is quartz, too milky and cracked for more than a piece of it to be worth having
    G.recipe('crushing/vein_quartz', {
        'type': 'create:crushing', 'ingredients': [G.item('esoterra_core:vein_quartz')], 'processingTime': 200,
        'results': [G.item('minecraft:quartz'), {'item': 'minecraft:quartz', 'chance': 0.25}]})
    G.recipe('crushing/rock_salt', {
        'type': 'create:crushing', 'ingredients': [G.item('esoterra_core:rock_salt')], 'processingTime': 200,
        'results': [G.item('esoterra_core:salt', 4), {'item': 'esoterra_core:salt', 'count': 2, 'chance': 0.5}]})
    # the card on old sources: washed red sand keeps its gold and platinum (real placers), but bauxite is mined now
    G.write_json(G.data('create', 'recipes', 'splashing', 'red_sand.json'), {
        'type': 'create:splashing', 'ingredients': [G.item('minecraft:red_sand')],
        'results': [{'item': 'minecraft:gold_nugget', 'count': 3, 'chance': 0.125},
                    {'item': 'esoterra_core:platinum_nugget', 'chance': 0.01},
                    {'item': 'minecraft:dead_bush', 'chance': 0.05}]})


# Create's crushed ores are gone (0.87.0, Taran: "Replace or remove Create's crushed raw ores"), so nothing makes one.
# The ore blocks Create crushed into them crush into the minerals that took their place in the world (as
# OreBodies.vanillaOres() turns them into in the ground), any mod's aluminium ore into bauxite as any tin or lead ore
# into cassiterite or galena, and the precision mechanism's scraps have gold nuggets where crushed gold was. Every other
# recipe of Create's or Power Grid's that makes or takes one is off: crushing raw ore and its blocks (which the minerals
# in forge:raw_materials crushed as), washing, smelting and blasting crushed ore, and the electromagnet pulling crushed
# iron's nuggets out (magnetite's own does that now, recipes above). Those that load only with a mod this pack doesn't
# have are left alone, as they never load.
CRUSHED_INTO = {'iron_ore': 'hematite', 'deepslate_iron_ore': 'magnetite', 'copper_ore': 'chalcopyrite',
                'deepslate_copper_ore': 'chalcopyrite', 'gold_ore': 'gold_quartz', 'deepslate_gold_ore': 'gold_quartz',
                'zinc_ore': 'sphalerite', 'deepslate_zinc_ore': 'sphalerite'}
# Create's recipes owned elsewhere: tin and lead ore taken over (tags above), and the ore stones off since 0.44.2
# (gen_assets.gen_recipes, Taran's stone crushing ask)
OWNED = {'crushing/tin_ore', 'crushing/lead_ore'} | {
    f'crushing/{stone}{form}' for stone in ('asurine', 'crimsite', 'ochrum', 'veridium') for form in ('', '_recycling')}
HERE = {'minecraft', 'forge', 'create', 'esoterra_core', 'powergrid'}


def loads_only_with_another_mod(recipe):
    return any(c.get('type') == 'forge:mod_loaded' and c.get('modid') not in HERE
               for c in recipe.get('conditions', []))


def without_crushed_gold(results):
    """A sequenced assembly's scraps with crushed gold's weight given to its gold nuggets."""
    out, weight = [], 0.0
    for r in results:
        if r.get('item') == 'create:crushed_raw_gold':
            weight += r.get('chance', 1.0)
        else:
            out.append(dict(r))
    nugget = next((r for r in out if r.get('item') == 'minecraft:gold_nugget'), None)
    if nugget is None:
        out.append({'chance': weight, 'item': 'minecraft:gold_nugget'})
    else:
        nugget['chance'] = nugget.get('chance', 1.0) + weight
    return out


def crushed_ores():
    prefix = 'data/powergrid/recipes/'
    for name in sorted(C.jar_names(C.POWERGRID, prefix)):
        recipe = json.loads(C.POWERGRID.read(name).decode('utf-8')) if name.endswith('.json') else {}
        if 'create:crushed_raw_' in json.dumps(recipe) and not loads_only_with_another_mod(recipe):
            G.disabled('powergrid', name[len(prefix):-len('.json')])
    prefix = 'data/create/recipes/'
    for name in sorted(C.jar_names(C.CREATE, prefix)):
        if not name.endswith('.json'):
            continue
        text = C.CREATE.read(name).decode('utf-8')
        if 'create:crushed_raw_' not in text:
            continue
        path, recipe = name[len(prefix):-len('.json')], json.loads(text)
        if path in OWNED or loads_only_with_another_mod(recipe):
            continue
        ore = path.removeprefix('crushing/')
        if ore in CRUSHED_INTO:
            # as this mod's own ore blocks crush (recipes above): the mineral, more than mining gives
            _, drop, _, high, _ = MINERALS[CRUSHED_INTO[ore]]
            recipe = {'type': 'create:crushing', 'ingredients': recipe['ingredients'],
                      'processingTime': recipe['processingTime'],
                      'results': [G.item(drop, high), {'item': drop, 'chance': 0.75},
                                  {'item': 'create:experience_nugget', 'chance': 0.75}]}
        elif path == 'crushing/aluminum_ore':
            # bauxite is aluminium's ore; this was this mod's bauxite ore crushing until 0.87.0, and both matched it
            recipe = {'type': 'create:crushing', 'ingredients': recipe['ingredients'], 'processingTime': 250,
                      'results': [G.item('esoterra_core:bauxite', 2), {'item': 'esoterra_core:bauxite', 'chance': 0.5}]}
        elif path == 'sequenced_assembly/precision_mechanism':
            recipe = dict(recipe, results=without_crushed_gold(recipe['results']))
        else:
            G.disabled('create', path)
            continue
        G.write_json(G.data('create', 'recipes', path + '.json'), recipe)


# the biome tags that say where each kind of ore body goes (Formation.java): over its centre, or every column of it
BODY_BIOMES = {
    'red_beds': ['#minecraft:is_badlands', 'minecraft:desert', {'id': '#forge:is_desert', 'required': False}],
    'bog_iron': ['minecraft:swamp', 'minecraft:mangrove_swamp', '#minecraft:is_river',
                 {'id': '#forge:is_swamp', 'required': False}],
    'porphyry': ['#minecraft:is_mountain', '#minecraft:is_hill', 'minecraft:meadow', 'minecraft:cherry_grove',
                 'minecraft:windswept_savanna', {'id': '#forge:is_mountain', 'required': False},
                 {'id': '#forge:is_peak', 'required': False}, {'id': '#forge:is_slope', 'required': False}],
    'copper_oxide': ['#minecraft:is_badlands', 'minecraft:desert', '#minecraft:is_savanna',
                     {'id': '#forge:is_desert', 'required': False}],
    'gold': ['#minecraft:is_badlands', '#minecraft:is_mountain', '#minecraft:is_hill',
             {'id': '#forge:is_mountain', 'required': False}],
    'gold_high': ['#minecraft:is_badlands'],
    'bauxite': ['#minecraft:is_jungle', '#minecraft:is_savanna', {'id': '#forge:is_jungle', 'required': False}],
    'rock_salt': ['#minecraft:is_badlands', 'minecraft:desert', {'id': '#forge:is_desert', 'required': False}],
    # where the old coal swamps were: forests, plains, swamps and river lowlands
    'coal': ['#minecraft:is_forest', '#minecraft:is_taiga', '#minecraft:is_jungle', '#minecraft:is_river',
             'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:swamp', 'minecraft:mangrove_swamp',
             {'id': '#forge:is_plains', 'required': False}, {'id': '#forge:is_swamp', 'required': False}],
    # marble, where mountains baked their limestone
    'lapis': ['#minecraft:is_mountain', '#minecraft:is_hill', 'minecraft:meadow', 'minecraft:cherry_grove',
              {'id': '#forge:is_mountain', 'required': False}, {'id': '#forge:is_peak', 'required': False},
              {'id': '#forge:is_slope', 'required': False}],
    # tin's granite: hills, mountains and the cold uplands, and the birch forests (0.45.0, as WWOO had them); from
    # 0.156.0 also every land Esoterra: Depths' biome overhaul gives granite near the ground (#esoterra_depths:rock/granite:
    # the birch forests and sunflower plains, their sub-biomes, and wherever the overhaul's families put granite later).
    # The birch forests stay by name for a game without Depths
    'tin': ['#minecraft:is_mountain', '#minecraft:is_hill', '#minecraft:is_taiga', 'minecraft:birch_forest',
            'minecraft:old_growth_birch_forest', {'id': '#esoterra_depths:rock/granite', 'required': False},
            {'id': '#forge:is_mountain', 'required': False}, {'id': '#forge:is_peak', 'required': False},
            {'id': '#forge:is_slope', 'required': False}],
    # stream tin: under rivers, every column of it
    'stream_tin': ['#minecraft:is_river'],
    # (0.128.0) pegmatite dikes, the last of a granite's melt, under the same uplands as tin's granite
    'pegmatite': ['#minecraft:is_mountain', '#minecraft:is_hill', '#minecraft:is_taiga', 'minecraft:birch_forest',
                  'minecraft:old_growth_birch_forest', {'id': '#esoterra_depths:rock/granite', 'required': False},
                  {'id': '#forge:is_mountain', 'required': False},
                  {'id': '#forge:is_peak', 'required': False}, {'id': '#forge:is_slope', 'required': False}],
    # (0.131.0) carnotite's beds, as on the Colorado Plateau's red canyon country: under badlands
    'carnotite': ['#minecraft:is_badlands'],
    # (0.158.0) willemite's marble, where lapis's is
    'willemite': ['#minecraft:is_mountain', '#minecraft:is_hill', 'minecraft:meadow', 'minecraft:cherry_grove',
                  {'id': '#forge:is_mountain', 'required': False}, {'id': '#forge:is_peak', 'required': False},
                  {'id': '#forge:is_slope', 'required': False}],
    # (0.169.0) heavy sand under beaches, every column of it
    'heavy_sand': ['#minecraft:is_beach'],
}
# (0.169.0) borax in the dry lakes of the lands over the salt
BODY_BIOMES['borax'] = BODY_BIOMES['rock_salt']

# vanilla's iron, copper and gold ores in the overworld, and Create's zinc: the real minerals replace them (Taran's card)
REPLACED = ['minecraft:ore_iron_upper', 'minecraft:ore_iron_middle', 'minecraft:ore_iron_small',
            'minecraft:ore_copper', 'minecraft:ore_copper_large', 'minecraft:ore_gold', 'minecraft:ore_gold_lower',
            'minecraft:ore_gold_extra', 'create:zinc_ore',
            # and since 0.44.0 (coal, lapis and diamonds too): vanilla's coal, lapis and diamonds
            'minecraft:ore_coal_upper', 'minecraft:ore_coal_lower', 'minecraft:ore_lapis', 'minecraft:ore_lapis_buried',
            'minecraft:ore_diamond', 'minecraft:ore_diamond_large', 'minecraft:ore_diamond_buried']


def worldgen():
    for name, values in BODY_BIOMES.items():
        G.write_json(G.data('esoterra_core', 'tags', 'worldgen', 'biome', 'ore_bodies', name + '.json'),
                     {'replace': False, 'values': values})
    G.write_json(G.data('esoterra_core', 'worldgen', 'configured_feature', 'ore_bodies.json'),
                 {'type': 'esoterra_core:ore_bodies', 'config': {}})
    # no placement: once a chunk, at its corner, and OreBodies draws the chunk's part of every body reaching it
    G.write_json(G.data('esoterra_core', 'worldgen', 'placed_feature', 'ore_bodies.json'),
                 {'feature': 'esoterra_core:ore_bodies', 'placement': []})
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'ore_bodies.json'), {
        'type': 'forge:add_features', 'biomes': '#minecraft:is_overworld', 'features': 'esoterra_core:ore_bodies',
        'step': 'underground_ores'})
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'remove_replaced_ores.json'), {
        'type': 'forge:remove_features', 'biomes': '#minecraft:is_overworld', 'features': REPLACED,
        'steps': ['underground_ores']})
    # the Nether's quartz veins (0.91.0, from Exploration Remix): no placement, once a chunk in every Nether biome, and
    # NetherQuartzVeins draws the chunk's part of every vein, crimsite and nether quartz in crimsite, in netherrack alone
    G.write_json(G.data('esoterra_core', 'worldgen', 'configured_feature', 'nether_quartz_veins.json'),
                 {'type': 'esoterra_core:nether_quartz_veins', 'config': {}})
    G.write_json(G.data('esoterra_core', 'worldgen', 'placed_feature', 'nether_quartz_veins.json'),
                 {'feature': 'esoterra_core:nether_quartz_veins', 'placement': []})
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'nether_quartz_veins.json'), {
        'type': 'forge:add_features', 'biomes': '#minecraft:is_nether', 'features': 'esoterra_core:nether_quartz_veins',
        'step': 'underground_ores'})
    D.add_tag('esoterra_core', 'blocks', 'nether_quartz_vein_host', ['minecraft:netherrack'])
    # and the veins alone (Taran's card): vanilla's scattered nether quartz out of the Nether, Amplified Nether's
    # doubled scatter too, which keeps vanilla's two ids. Vanilla lays the Nether's ores at underground_decoration, a
    # step after the veins; no steps named, Forge takes them out of every step
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'remove_scattered_quartz.json'), {
        'type': 'forge:remove_features', 'biomes': '#minecraft:is_nether',
        'features': ['minecraft:ore_quartz_nether', 'minecraft:ore_quartz_deltas']})


# ------------------------------------------------------------------------------------------------ text

MINERAL_NAMES = {'bog_iron': 'Bog Iron', 'hematite': 'Hematite', 'magnetite': 'Magnetite', 'malachite': 'Malachite',
                 'chalcopyrite': 'Chalcopyrite', 'native_copper': 'Native Copper', 'sphalerite': 'Sphalerite',
                 'gold_quartz': 'Gold Quartz', 'ilmenite': 'Ilmenite', 'pyrite': 'Pyrite', 'sulfur': 'Sulfur',
                 'coal': 'Coal', 'lapis': 'Lapis Lazuli', 'diamond': 'Diamond', 'cassiterite': 'Cassiterite',
                 'galena': 'Galena', 'armalcolite': 'Armalcolite', 'nether_quartz': 'Nether Quartz',
                 'cinnabar': 'Cinnabar', 'chromite': 'Chromite', 'pentlandite': 'Pentlandite',
                 'spodumene': 'Spodumene', 'lepidolite': 'Lepidolite', 'pollucite': 'Pollucite',
                 'uraninite': 'Uraninite', 'carnotite': 'Carnotite', 'scheelite': 'Scheelite',
                 'powellite': 'Powellite', 'willemite': 'Willemite', 'fluorite': 'Fluorite', 'barite': 'Barite',
                 'celestine': 'Celestine', 'native_bismuth': 'Native Bismuth', 'wolframite': 'Wolframite',
                 'heavy_sand': 'Heavy Sand', 'columbite': 'Columbite', 'molybdenite': 'Molybdenite',
                 'arsenopyrite': 'Arsenopyrite', 'stibnite': 'Stibnite', 'calaverite': 'Calaverite', 'borax': 'Borax',
                 'sylvite': 'Sylvite'}
# what an ore block of a mineral is called after the rock's name: a block of a coal seam is a coal seam
ORE_NOUN = {'coal': 'Coal Seam'}
# and a block with a name of its own: what a beach's black sand is called where it is mined
ORE_NAMES = {'sand_heavy_sand_ore': 'Heavy Mineral Sand'}

SUMMARIES = {
    'bog_iron': ('Rusty nodules a block or two under _swamps_, _mangroves_ and _river banks_: the first iron. '
                 '_Fire_ it _Searing_ into a bloom.'),
    'hematite': ("Iron's main ore: wide _banded beds_ under most land, red specks in _desert_ and _badlands_ rock. "
                 '_Fire_ it _Searing_ into a bloom.'),
    'magnetite': ('Black and _magnetic_, in lenses deep in the _deepslate_. Fires into a bloom, or Power Grid\'s '
                  '_electromagnet_ sorts it for more iron.'),
    'malachite': ('Green copper ore near the ground: on top of copper deposits, and under _deserts_, _badlands_ and '
                  '_savannas_. _Melt_ it _Searing_ in a crucible and cast the copper.'),
    'chalcopyrite': ('Brassy copper ore in big bodies under _hills_ and _mountains_. _Roast_ it _Hot_ into _copper '
                     'matte_ first, and mind the _sulfur dioxide_.'),
    'copper_matte': 'Roasted chalcopyrite. _Melt_ it _Searing_ in a crucible, and the copper runs out of it.',
    'native_copper': ('Copper as the ground made it, in sheets through _basalt_. It only needs _melting_, '
                      '_Searing_, in a crucible.'),
    'sphalerite': ('Zinc ore, in pods through _limestone_ and stone. _Roast_ it _Hot_ into _zinc calcine_, giving '
                   'off _sulfur dioxide_.'),
    'zinc_calcine': "Roasted sphalerite. _Melted Searing_ in a crucible, it gives up its oxygen and leaves _zinc_.",
    'gold_quartz': ('Milky quartz shot through with gold, in long thin veins, richest under _badlands_ and '
                    '_mountains_. _Crush_ it, or _melt_ it _Searing_ in a crucible.'),
    'ilmenite': ('Black titanium ore, in seams low in the _Basalt Galleries_, from y -689 down (deep in the '
                 '_deepslate_ without them). Crushed, it is _black sand_.'),
    'pyrite': ('_Fool\'s gold_, scattered through the rock. _Roasted Hot_ it turns to _hematite_, giving off '
               '_sulfur dioxide_.'),
    'cassiterite': ("Tin's ore, dark and heavy: in steep lodes through the _Upper Caves_, most round _granite_, and as "
                    'pebbles in the sand and gravel under some _rivers_. _Melt_ it _Hot_ in a crucible and cast the '
                    'tin.'),
    'galena': ("Lead's ore, in grey cubes: in pods with _zinc_ through _limestone_, and in veins. _Roast_ it _Hot_ into "
               '_litharge_, giving off _sulfur dioxide_.'),
    'litharge': 'Roasted galena. _Melted Hot_ in a crucible, it gives up its oxygen and leaves _lead_.',
    'armalcolite': ("Titanium ore found only on the _moon_, named for Apollo 11's crew: in the hearts of the _ilmenite_ "
                    'beds under its _dark plains_. _Crush_ it for _rutile_.'),
    'scheelite': ("Tungsten's other ore, so pale that miners walk past it: prospectors hunt it at night with a _UV Lamp_, "
                  'which turns it _blue-white_. _Hydrochloric acid_ in a heated basin leaves its _tungsten oxide_.'),
    'powellite': ("Molybdenum's hidden ore, _yellow_ under a _UV Lamp_, named for the one-armed major who led the first "
                  'boats known to run the Grand Canyon. _Hydrochloric acid_ in a heated basin leaves its _molybdenum '
                  'oxide_.'),
    'willemite': ("Zinc's ore from white _marble_ under _hills_ and _mountains_: under a _UV Lamp_ it glows _green_, and "
                  'the marble round it _red_. _Melt_ it _Searing_ in a crucible, or _mill_ it into _phosphor_.'),
}


def lang():
    def host_name(host):
        return ' '.join(w.capitalize() for w in host.split('_'))

    text = {}
    for mineral, (_, _, _, _, hosts) in MINERALS.items():
        for host in hosts:
            prefix = '' if host == 'stone' else host_name(host) + ' '
            noun = ORE_NOUN.get(mineral, MINERAL_NAMES[mineral] + ' Ore')
            name = block_id(mineral, host)
            text[f'block.esoterra_core.{name}'] = ORE_NAMES.get(name, f'{prefix}{noun}')
    for name in ITEMS:
        text[f'item.esoterra_core.{name}'] = MINERAL_NAMES.get(name, ' '.join(w.capitalize() for w in name.split('_')))
        text[f'item.esoterra_core.{name}.tooltip.summary'] = SUMMARIES[name]
    text.update({
        'block.esoterra_core.bauxite_ore': 'Bauxite Ore',
        'block.esoterra_core.bauxite_ore.tooltip.summary': (
            "_Aluminium's_ ore: red-brown laterite in a blanket just under the ground of _jungles_ and _savannas_."),
        'block.esoterra_core.rock_salt': 'Rock Salt',
        'block.esoterra_core.rock_salt.tooltip.summary': (
            'Halite in thick beds, left by seas that dried up long ago, deep under _deserts_ and _badlands_. It '
            'breaks into _salt_, and red _sylvite_ runs through the top of it.'),
        'block.esoterra_core.vein_quartz': 'Vein Quartz',
        'block.esoterra_core.vein_quartz.tooltip.summary': (
            'What hot water leaves in a crack as it cools. A _thread_ of it runs down to nearly every _crystal pocket_, so a '
            'white streak in the rock is worth following. _Crushed_, it gives a little _quartz_.'),
        'item.esoterra_core.bauxite.tooltip.summary': (
            "Aluminium's ore, mined from _bauxite_ just under the ground of _jungles_ and _savannas_."),
        'block.esoterra_core.crimsite_nether_quartz_ore.tooltip.summary': (
            "The Nether's _quartz_, set in Create's _crimsite_: in long winding _veins_ of crimsite through the "
            '_netherrack_, from the Nether\'s floor to its roof. Any pickaxe mines it.'),
        'block.esoterra_core.pegmatite': 'Pegmatite',
        'block.esoterra_core.pegmatite.tooltip.summary': (
            'The coarsest granite, its crystals a finger long: the last of a granite\'s melt, forced up through the rock '
            'in steep _dikes_ under _hills_, _mountains_ and _taiga_. _Lithium_, _rubidium_, _caesium_ and _niobium_ gather '
            'in it.'),
        'block.esoterra_core.kimberlite': 'Kimberlite',
        'block.esoterra_core.kimberlite.tooltip.summary': (
            'Dark rock risen from far down in carrot-shaped _pipes_, the only place _diamonds_ are found. _Crushed_, '
            'it gives up the odd one.'),
    })
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
