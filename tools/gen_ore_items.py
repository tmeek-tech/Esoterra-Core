"""The ores' items (0.61.1), each drawn pixel by pixel as the mineral looks in the hand, rather than a vanilla item in
the mineral's colours (Taran, on 0.52.2's: "technically better but they're just recolored copies of existing items").
Each is sixteen rows of letters, one per pixel ('.' empty), and its palette; the outline round it is added as vanilla's
items have it. Light comes from the top left.

0.65.0 shades all but bog iron (Taran: "improve the shading for the new ore textures except bog iron and gold
quartz"): each patch of one letter is lit in three tones along the light, a pixel on the body's lit edge steps a tone
up and one on its shadowed edge a tone down, flat crystal faces (pyrite's and galena's cubes) keep one tone and only
the edge steps, and the outline and the crevices ('O' inside a drawing) take a darkened tone of the colours beside
them, as vanilla's raw ores do, never near-black.

0.93.0 draws three more that were still lumps from gen_ores (Taran: "make new textures for armalcolite, malachite, and
magnetite that have good shading and are recognizable as what they are"): magnetite as two black octahedra grown
together, malachite as a broken piece of its bubbly crust, banded inside along the bubbles, and armalcolite as a chip of
the moon's smooth basalt with its laths in it, dark with a bronze edge and tan where their ends catch the light, as on
its ore.

0.137.0 draws the element goal's eighteen minerals the same way (docs/VISUAL_STYLE.md: "every mineral its own drawing
of its real habit"). Until then gen_chem_items drew seventeen of them as heaps of four shared sprites and native bismuth
as a heap of grains: the recoloured copies Taran had turned down for the ores. Each is now one specimen of its real
habit (blades, prisms, cubes, a mica book, grains of heavy sand) with the host rock or tarnish beside it, in
SPECIMENS.

0.158.0 draws the four minerals the UV Lamp brings, whose letters gen_uv.py also goes by for which of their pixels
glow: scheelite as a tall cream dipyramid out of dark skarn, powellite as flat straw-yellow ones on the lead-grey
molybdenite they grow from, willemite as Franklin's green and black grains in white marble, and autunite as a fan of
square yellow-green plates.

0.160.0 draws the metal of the moon's meteorites, meteoritic iron, as what an impact leaves of one: a piece torn off
along its crystals, a broad lit face over a dark one with a bright line where they meet, points and notches all round,
and at its broken edge the bronze of troilite, the iron sulfide such irons carry in nodules."""
import math

from PIL import Image

import gen_colours

N4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
LIGHT = (-0.6, -0.8)      # where the light comes from: the top left, more from above
STEP = 0.10               # OKLab lightness between a patch's three tones
SPLIT = 0.3               # the share of a patch, along the light, in its lit tone and in its far tone
RIM, UNDER = 0.07, 0.05   # a lit-edge pixel already in the lit tone goes RIM brighter; a shadowed one UNDER darker
OUTLINE = (0.45, 0.36)    # the outline's luma as a share of the colours it borders: top/left, bottom/right
CREVICE = 0.5             # the same for an 'O' inside a drawing
FLOOR = 0.20              # OKLab L no outline goes below (luma ~22; vanilla's darkest, flint and coal, sit at 14 to 21)
INNER = 0.45              # no inner pixel is shaded below this share of the item's mean luma (vanilla's ~0.5)
NEAR = 0.045              # colours whose OKLab a/b lie this close share outline tones

# how each item is shaded (bog iron is drawn shaded and keeps its own outline): 'flat' letters are flat crystal faces,
# one tone with only the edge steps; 'keep' letters are drawn as given; 'family' outlines a letter as another
SHADE = {
    'hematite': {},
    'pyrite': {'flat': 'WLlMmDd'},
    'galena': {'flat': 'WTEFfRr'},
    'cassiterite': {},
    'ilmenite': {},
    'sphalerite': {},
    'copper_matte': {'family': {'B': 'M', 'W': 'M'}},
    'chalcopyrite': {'keep': 'ogvbt'},
    'magnetite': {'flat': 'WBCDbcd'},
    'malachite': {'flat': 'Wabcdefghi'},
    'armalcolite': {'flat': 'TDG'},
    'meteoritic_iron': {'flat': 'TLMR', 'keep': 'nN'},
    # the element goal's minerals (0.137.0)
    'barite': {'flat': 'Tt'},
    'celestine': {'flat': 'Tt'},
    'sylvite': {'flat': 'TLRtlr'},
    'calaverite': {'flat': 'T'},
    'arsenopyrite': {'flat': 'TLR'},
    'cinnabar': {'flat': 'TLR'},
    'native_bismuth': {'flat': 'TLR', 'keep': 'bgv'},
    'spodumene': {'flat': 'T'},
    'lepidolite': {'flat': 'Tabcd'},
    'pollucite': {'flat': 'TLRcs'},
    'molybdenite': {'flat': 'T'},
    'wolframite': {'flat': 'LR'},
    'chromite': {'flat': 'TLR'},
    'pentlandite': {'flat': 'TLRtlr'},
    'monazite': {},
    'xenotime': {'flat': 'TLR'},
    'columbite': {'flat': 'TLR'},
    'iodine': {'flat': 'TU'},
    # the UV Lamp's minerals (0.158.0)
    'scheelite': {'flat': 'TLRD'},
    'powellite': {'flat': 'TLRDtlrd'},
    'willemite': {},
    'autunite': {'flat': 'Tab'},
}

ART = {
    # rusty nodules, as bog iron grows in a bog: a knobbly lump, ochre where it is lit, pitted dark
    'bog_iron': ((
        '................',
        '.......OOO......',
        '......OYLmO.....',
        '...OOOYYLmMO....',
        '..OLLOddddMOOO..',
        '.OYYDYYLLdDYLmO.',
        'OLYdYYYLLmDYLmMO',
        'OLLDYYLLmPDdmMdO',
        'OmdLLLLmmrMDMMDO',
        '.ODLLLmmmMMDDDO.',
        '.OdmmPmmMMdDmMO.',
        '.OddmrMMMdDPmdO.',
        '.OmdDMMdddDrMdO.',
        '.OMMDdddDDMddDO.',
        '..OOOOOOOOOOOO..',
        '................',
    ), {'Y': '#D3A050', 'L': '#AC6A30', 'm': '#8A4E26', 'M': '#6E3C1E', 'd': '#552E17', 'D': '#3E2111',
        'P': '#160A04', 'r': '#B0662E', 'O': '#1E0E06'}),
    # a slab of its banded beds: steel-grey hematite between bands of red jasper, the top a grey face
    'hematite': ((
        '................',
        '................',
        '................',
        '................',
        '....TTTTTTTTTT..',
        '...TWWTTTTTTTTg.',
        '..TTTTTTTTTTTgg.',
        '.EEEEEEEEEEEEgr.',
        '.GGGGGGGGGGGGrr.',
        '.RRRGGGGRRRRRrg.',
        '.RRRRRRRRRRRRgg.',
        '.GGGRRRRGGGGGgr.',
        '.GGWGGGGGGWGGr..',
        '..RRRGGGRRRRR...',
        '................',
        '................',
    ), {'T': '#A8A6B2', 'W': '#EEECF4', 'E': '#9E9CA8', 'G': '#77757F', 'g': '#55535C', 'R': '#A44A36',
        'r': '#7A3426'}),
    # a brassy cube scattered through the rock, still sitting in a crumb of grey marl
    'pyrite': ((
        '................',
        '................',
        '......LLLLLL....',
        '.....WLLLLLLD...',
        '....WWLLLLLDD...',
        '...lllllldDdD...',
        '...lMMMMMDdDD...',
        '...lMMMMMDdD....',
        '...lmmmmmDdD....',
        '..klMMMMMDDkk...',
        '.kjlMMMMMDjjjk..',
        '.jjkkkkkkkjjjjk.',
        '.jjjjjijjjjjjji.',
        '..iijjjjjkjjji..',
        '....iiiiiiii....',
        '................',
    ), {'W': '#FFF7CC', 'L': '#EEDE98', 'l': '#DBC679', 'M': '#C4AC56', 'm': '#AC9442', 'D': '#8E7832',
        'd': '#6E5C24', 'k': '#8B867C', 'j': '#736E66', 'i': '#5D5953'}),
    # lead-grey cubes grown together, bright as fresh metal, as galena cleaves
    'galena': ((
        '................',
        '................',
        '..........TTTT..',
        '.........TWTTTR.',
        '........rrEEERR.',
        '....TTTTTTrFFRR.',
        '...WWTTTTRrFFRR.',
        '..TTTTTTRRrffRR.',
        '.EEEEEERRRrfrr..',
        '.FFFFFFRRR.OTTT.',
        '.FFFFFFRRROTTTR.',
        '.FFFFFFRRRrEERR.',
        '.ffffffRROfffRR.',
        '.ffffffROOfffR..',
        '................',
        '................',
    ), {'W': '#FAFCFF', 'T': '#D3D9E4', 'E': '#A9B1C1', 'F': '#8890A2', 'f': '#747C8E', 'R': '#545A6A',
        'r': '#3E4250'}),
    # dark and heavy: stubby brown crystals with pointed tops, a glint on the lit ones
    'cassiterite': ((
        '................',
        '................',
        '......Wp........',
        '.....PPpp.......',
        '....PWPppp......',
        '....LLEDDD......',
        '....LLEDDD......',
        '..P.LLEDDD..p...',
        '.PPOLLEDDD.Wp...',
        '.LLOLLLDDOPPpp..',
        '.LLORRLDOLLED...',
        '.LLORRLOLLED....',
        '.LLORROLLED.....',
        '......LLED......',
        '................',
        '................',
    ), {'W': '#FBF2E6', 'P': '#8E5C40', 'p': '#563626', 'E': '#6E4632', 'L': '#5A3626', 'R': '#7E3E24',
        'D': '#3A2519'}),
    # a black plate of it, seen from above an edge: its top a metallic grey, its sides black
    'ilmenite': ((
        '................',
        '................',
        '................',
        '................',
        '.....WWLLLL.....',
        '....WLLLMMMM....',
        '...LLLMMMMMMd...',
        '..LLMMSSSMMddd..',
        '..aEMMMMMSdddc..',
        '..aaEEEMddddcc..',
        '..aaabbbbbbccc..',
        '..aaabbbbbbccc..',
        '...aabbbbbbcc...',
        '....abbbbbbc....',
        '................',
        '................',
    ), {'W': '#CDD1DB', 'L': '#6E7482', 'M': '#4A4E58', 'd': '#35383F', 'S': '#7A8090', 'E': '#8A90A0',
        'a': '#463F3A', 'b': '#36302C', 'c': '#2A2522'}),
    # resinous brown tetrahedra, amber where the light comes through their edges
    'sphalerite': ((
        '................',
        '................',
        '......D.........',
        '......H.........',
        '.....HWD........',
        '.....WYDD..H....',
        '....AAYDDD.AD...',
        '....AAYDDD.YDD..',
        '...AAAHDDDDADD..',
        '..AAAAHDDDDDDDD.',
        '..MMMMADDDDDDDD.',
        '.MMMMMADDDRDDD..',
        '..MMMMAddRd.d...',
        '.....MAdd.......',
        '.......d........',
        '................',
    ), {'W': '#FFF2C6', 'Y': '#F0BE5A', 'H': '#C98226', 'A': '#9A5516', 'M': '#5E300F', 'R': '#8E3418',
        'd': '#4A250F', 'D': '#3A1D0C'}),
    # granulated matte, poured into water to cool: gunmetal beads, a little copper red on their undersides
    'copper_matte': ((
        '................',
        '................',
        '......BBLM......',
        '......WBLM......',
        '.....LLLMdD.....',
        '.......Md.......',
        '....BBL..WBLM...',
        '...BWLMMBBLMd...',
        '....LLMdLLMM....',
        '...L.M......BL..',
        '.BWLL.WBLM.WBLM.',
        '.BBLM.BLLM.LLMd.',
        '.LLMd.LLMd.LMdD.',
        '.MMcc.MMdD.cccc.',
        '...c...cc.......',
        '................',
    ), {'W': '#FFF0D0', 'B': '#C8A46E', 'L': '#6E6862', 'M': '#4C4744', 'd': '#423C38', 'D': '#322D2B',
        'c': '#8E4A2C'}),
    # a brassy lump, the peacock tarnish chalcopyrite takes on its shaded side running orange, magenta, violet, blue
    # and teal, as a soap film does (0.65.0, Taran: "make chalcopyrite more colorful"); the tarnish is left unshaded
    'chalcopyrite': ((
        '................',
        '................',
        '................',
        '.....LLLLLL.....',
        '...LWWLLLLLog...',
        '...LWLLLLLogv...',
        '..MLLLLLLogvbb..',
        '..MMEEEEEgvbtb..',
        '.MMMmmmmovbttbv.',
        '.MMvmmmmogvbbv..',
        '.Mbvmmmmmogvv...',
        '..MMmmmmoggo....',
        '....MmmmooO.....',
        '................',
        '................',
        '................',
    ), {'W': '#FFF6C0', 'L': '#E8CE5C', 'E': '#F4DE7A', 'M': '#C9A63E', 'm': '#AE8E30', 'o': '#E0983A',
        'g': '#D0507E', 'v': '#9A4CC0', 'b': '#3F74D8', 't': '#2AA6B0'}),
    # two octahedra grown together, iron black with a blue-steel sheen (0.93.0): the lit face of each (A, a) shaded,
    # the others one tone apiece, a glint at each top; the second octahedron its own letters so it shades apart
    'magnetite': ((
        '................',
        '......W.........',
        '.....WAB........',
        '....AAABB.......',
        '...AAAABBB......',
        '..AAAAABBBB.....',
        '.AAAAAABBBBB....',
        '..CCAAABBDDW....',
        '...CCCADDDaab...',
        '....CCCDDaaabb..',
        '.....CCDaaaabbb.',
        '......C..ccadd..',
        '..........ccd...',
        '...........c....',
        '................',
        '................',
    ), {'W': '#C8D2E6', 'A': '#525A6C', 'B': '#373B47', 'C': '#2D3039', 'D': '#24262D',
        'a': '#525A6C', 'b': '#373B47', 'c': '#2D3039', 'd': '#24262D'}),
    # a piece broken off a bubbly crust of malachite (0.93.0): the bubbles round its top and left, its bands following
    # them inward (dark rind, light, mid, dark again) to an eye, cut off where it broke on the lower right; lit as a
    # dome from the top left, each band in three tones (a-c light, d-f mid, g-i dark), a glint on the lit side
    'malachite': ((
        '................',
        '......ggg.hhi...',
        '.....ggagghbh...',
        '....ggaaaabbh...',
        '..gggaWddaebhii.',
        '.ggaaWdgghebbci.',
        '.gaaddgabbhefci.',
        '.ggadgabebbhcci.',
        '..gaahbehebifci.',
        '..hbbhbeeecifc..',
        '..hbbehbcccif...',
        '..hhbeiiiiiic...',
        '...iccccfff.....',
        '...iccccc.......',
        '...iiiii........',
        '................',
    ), {'W': '#DDF7E8', 'a': '#86EAB3', 'b': '#72D6A0', 'c': '#5EC28E', 'd': '#43B279', 'e': '#2B9F67',
        'f': '#058C56', 'g': '#2E8056', 'h': '#176E45', 'i': '#005D35'}),
    # a chip of the moon's smooth basalt with laths of armalcolite in it as on its ore (0.93.0): each lath a bronze
    # lit edge (T) over a dark body (D), tan (G) at the end that catches the light, the longest standing out of the top
    'armalcolite': ((
        '................',
        '................',
        '................',
        '....RRRRRR.GD...',
        '...RGDRRRRRTD...',
        '..RTDRRRRRTD....',
        '..RTDRRRTTDRR...',
        '..RRRRTTDDRRRR..',
        '..RRTTDDRRRRRR..',
        '..RRDDRRRRRRRR..',
        '..RRRRRRRRRRRR..',
        '..RGDRRRTTTGRR..',
        '...RTDRRDDDDR...',
        '....TDRRRRRR....',
        '......RRRR......',
        '................',
    ), {'R': '#6A6B72', 'T': '#A08868', 'D': '#3A3330', 'G': '#E2CA9C'}),
    # a shard of an iron meteorite (0.160.0), torn along its crystals: flat faces lit (T), half lit (L), turned away (M)
    # and in shade (R), a bright line (W) where the first two meet, and a nodule of troilite (n, N) at its broken edge
    'meteoritic_iron': ((
        '................',
        '..........WL....',
        '........TTTLR...',
        '......TTTTWLR...',
        '....TTTTTWLLRR..',
        '..WTTTTTWLLLRR..',
        '...TTTTWLLLRR...',
        '....TTLLLLMR....',
        '...LLLLLLMMRR...',
        '..LLLLLLMMMMRR..',
        '.LLLMMMMMMMnnNR.',
        '...MMMMMMRnnN...',
        '..MMMRRMRRRN....',
        '...MR..RRR......',
        '........R.......',
        '................',
    ), {'W': '#ECEAE2', 'T': '#B2B4B2', 'L': '#868B8F', 'M': '#61666D', 'R': '#444951', 'n': '#A08C68',
        'N': '#7A6644'}),
    # The element goal's minerals (0.137.0), each its own specimen as docs/VISUAL_STYLE.md's table under Items
    # draws it; gen_chem_items.texture() hands these names here.
    # a cockscomb of barite: heavy white tabular blades fanned edge to edge, a honey cast on some
    'barite': ((
        '................',
        '................',
        '.......t........',
        '......tHe..t....',
        '..T...HHe.tHe...',
        '.TAE..HHetHHe...',
        '.AAE.TAEHHHe....',
        '.AAETAAEHHe..T..',
        '..AEAAAEHe..TAE.',
        '..AEAAEHHe.TAAE.',
        '...EAAEHeTAAAE..',
        '...AAAEHTAAAE...',
        '....AAEAAAAE....',
        '.....AEAAAE.....',
        '................',
        '................',
    ), {'T': '#FBF8F0', 'A': '#E4E0D4', 'E': '#AEA898', 't': '#F2E2BE', 'H': '#D8C08E', 'e': '#A08458'}),
    # pale sky-blue tabular crystals, wedge-ended, grown up from the grey of the vein they lined
    'celestine': ((
        '................',
        '................',
        '..........T.....',
        '.........TAE....',
        '....T...TAAE....',
        '...TAE..AAAE....',
        '..TAAE..AAAE....',
        '..AAAE..AAAE.T..',
        '..AAAE..AAAETAE.',
        '..AAAE.AAAAEAAE.',
        '..AAAEgAAAAEAAE.',
        '.ggAAEgggAAEAAgg',
        '.ggggggggggggggg',
        '..GGGGGGGGGGGGG.',
        '....GGGGGGGGG...',
        '................',
    ), {'T': '#E6F2FC', 'A': '#B2CCE6', 'E': '#7E98B6', 'g': '#9A9890', 'G': '#76746C'}),
    # salmon-red cubes of sylvite grown together, one clear, on white halite
    'sylvite': ((
        '................',
        '..........tt....',
        '.........ttttr..',
        '.........llltr..',
        '..TTTTTT.lllrr..',
        '.TTTTTTTRlllrr..',
        '.LLLLLLRRlllr...',
        '.LLLLLLRRTTTTT..',
        '.LLLLLLRTTTTTTR.',
        '.LLLLLLRLLLLLRR.',
        '.LLLLLLRLLLLLRR.',
        '.HHHHHHHLLLLLRH.',
        '.HHHHHHHHHHHHHH.',
        '..hhhhhhhhhhhh..',
        '................',
        '................',
    ), {'T': '#F2A68A', 'L': '#D8785A', 'R': '#A8503A', 't': '#F8ECE4', 'l': '#E2D2CA', 'r': '#B8A8A2',
        'H': '#F0EEEA', 'h': '#C8C6C0'}),
    # brassy blades of calaverite, striated along their length, lying across a lump of milky vein quartz
    'calaverite': ((
        '................',
        '................',
        '..........TT....',
        '.........TBBD...',
        '.....TT.TBSBD...',
        '....TBBDTBSBD...',
        '...TBSBDBSBD....',
        '...BSBDBSBDq....',
        '..qBSBDSBDqqq...',
        '.qqBSBDBDqqqqq..',
        '.qqqBDqqqqqqqQ..',
        '.qqqqqqqqqqqQQ..',
        '..qqqqqqqqqQQQ..',
        '...QQQQQQQQQ....',
        '................',
        '................',
    ), {'T': '#F4EAB4', 'B': '#D2C27E', 'S': '#B0A060', 'D': '#8A7A46', 'q': '#E4E2DC', 'Q': '#B4B2AC'}),
    # silver-white prisms of arsenopyrite, rhombic in section and wedge-ended, striated, out of milky quartz
    'arsenopyrite': ((
        '................',
        '................',
        '.......W........',
        '......TTR.......',
        '.....TTTRR..W...',
        '....LLTRRR.TTR..',
        '....LLLRRR.LTRR.',
        '....LsLRsR.LLRR.',
        '....LLLRRR.LsRR.',
        '....LsLRsR.LLRR.',
        '...qLLLRRRqLLRq.',
        '..qqLLLRRRqqqqqq',
        '.qqqqqqqqqqqqqQ.',
        '..qqqqqqqqqQQQ..',
        '...QQQQQQQQQ....',
        '................',
    ), {'W': '#FFFFFF', 'T': '#E2E4E6', 'L': '#B8BCC0', 'R': '#8A8E94', 's': '#9EA2A8', 'q': '#E4E2DC',
        'Q': '#B4B2AC'}),
    # vermilion rhombohedra of cinnabar on a white crust of dolomite
    'cinnabar': ((
        '................',
        '................',
        '................',
        '.....W.....W....',
        '....TTR...TTR...',
        '...TTTRR.TTTRR..',
        '..LLLTRR.LLTRR..',
        '..LLLLRRRLLLRR..',
        '..LLLLRRTTRLRR..',
        '.cLLLLRLLTRRRcc.',
        '.ccLLLRLLLRRccc.',
        '.cccccccccccccc.',
        '.ccccccccccccCC.',
        '..CCCCCCCCCCCC..',
        '................',
        '................',
    ), {'W': '#FFE2D2', 'T': '#F2603A', 'L': '#CC3A22', 'R': '#94241A', 'c': '#ECEAE4', 'C': '#BEBCB4'}),
    # a blocky grain of native bismuth, stepped as its crystals grow, silver-pink, its shaded side tarnished gold,
    # blue and violet (left unshaded)
    'native_bismuth': ((
        '................',
        '................',
        '................',
        '....TTTTT.......',
        '...WTTTTTR......',
        '...LLLLLRRTTT...',
        '...LLLLLRTTTTR..',
        '..TTTLLLRLLLRRb.',
        '.TTTTTLLRLLLRbv.',
        '.LLLLRRRRLLLRgb.',
        '.LLLLRRRRLLRgbv.',
        '.LLLLRRggggggbv.',
        '..LLLRggbbvvv...',
        '...LLgbbv.......',
        '................',
        '................',
    ), {'W': '#FFF0F4', 'T': '#E2D4D8', 'L': '#BAA8AE', 'R': '#8E7C84', 'g': '#D4AC4A', 'b': '#4A7CD0',
        'v': '#8A5CC0'}),
    # one long flattened prism of spodumene, pale sage and deeply striated, set in white feldspar
    'spodumene': ((
        '................',
        '..........TTT...',
        '.........TTTTe..',
        '........TTTTsse.',
        '.......TTTTssLe.',
        '......LTTTssLLe.',
        '.....LsLTssLLe..',
        '....LsLLssLLe...',
        '...fLsLLsLLeff..',
        '..ffLsLsLLeffff.',
        '..fffsLsLefffff.',
        '.ffffLsLefffFF..',
        '.fffffffffFFFF..',
        '..ffffffffFFF...',
        '....FFFFFFF.....',
        '................',
    ), {'T': '#D4E0C6', 'L': '#B4C4A4', 's': '#90A282', 'e': '#728266', 'f': '#EEEAE2', 'F': '#C2BEB4'}),
    # a book of lilac lepidolite, its pearly top sheet lit, its sides in fine layers
    'lepidolite': ((
        '................',
        '................',
        '................',
        '.....TTTTTT.....',
        '...TTTWWTTTTT...',
        '..TTTTTWTTTTTT..',
        '..aaTTTTTTTTcc..',
        '..bbaaaaccccdd..',
        '..aabbbbddddcc..',
        '..bbaaaaccccdd..',
        '..aabbbbddddcc..',
        '...baaaaccccd...',
        '....bbbbdddd....',
        '................',
        '................',
        '................',
    ), {'T': '#D8BCE4', 'W': '#F8F0FC', 'a': '#B08CC4', 'b': '#9070A6', 'c': '#8C6AA0', 'd': '#6E5084'}),
    # a glassy white lump of pollucite with a faint pink cast, the curved scoop of its break on its right
    'pollucite': ((
        '................',
        '................',
        '................',
        '.....TTTTT......',
        '...TTWTTTTTT....',
        '..TTTTTTTTcccR..',
        '..LTTTTTTcsssR..',
        '..LLLTTTcsssssR.',
        '.LLLLLLLcsssssR.',
        '.LLLLLLLcsssssR.',
        '.LLLLLLLLcsssRR.',
        '.LLLLLLLLLRRRR..',
        '..LLLLLLLRRR....',
        '...LLLLRR.......',
        '................',
        '................',
    ), {'W': '#FFFFFF', 'T': '#FAF4F6', 'L': '#E4D8DC', 'R': '#BEAEB4', 'c': '#C8B0B8', 's': '#F4E2E8'}),
    # a hexagonal book of molybdenite's lead-grey flakes, faintly blue, sitting in white quartz
    'molybdenite': ((
        '................',
        '................',
        '................',
        '.....TTTTT......',
        '...TTTWWTTTT....',
        '..TTTTTWTTTTTT..',
        '.TTTTTTTTTTTTTT.',
        '.aTTTTTTTTTTTTb.',
        '.aaTTTTTTTTTTbb.',
        '.aaaaaaabbbbbbb.',
        '..aaaaaabbbbbb..',
        '..qqqaaabbbbqq..',
        '.qqqqqqqqqqqqQQ.',
        '..qqqqqqqqqQQQ..',
        '...QQQQQQQQQ....',
        '................',
    ), {'T': '#A4AAB8', 'W': '#DEE4F0', 'a': '#7C8290', 'b': '#5E6470', 'q': '#E4E2DC', 'Q': '#B4B2AC'}),
    # thick black-brown blades of wolframite with a metallic face, out of white quartz
    'wolframite': ((
        '................',
        '................',
        '....W...........',
        '...LLR...W......',
        '...LLRR.LLR.....',
        '...LLRR.LLRR....',
        '...LLRR.LLRR.W..',
        '...LLRR.LLRRLLR.',
        '...LLRR.LLRRLLR.',
        '..qLLRRqLLRRLLR.',
        '.qqLLRRqLLRRLLRq',
        '.qqqqqqqqqqqqqqq',
        '..qqqqqqqqqqqQQ.',
        '...QQQQQQQQQQ...',
        '................',
        '................',
    ), {'W': '#E8DED0', 'L': '#6E5C50', 'R': '#433630', 'q': '#E4E2DC', 'Q': '#B4B2AC'}),
    # a heavy lump of chromite, black with a brown cast and a metallic shine, green serpentine round its foot
    'chromite': ((
        '................',
        '................',
        '................',
        '.....TTTT.......',
        '...TTWTTTTT.....',
        '..TTTTTTTTRR....',
        '..LLLTTTTRRRR...',
        '..LLLLLTRRRRRSS.',
        '.LLLLLLLRRRRSSS.',
        '.LLLLLLLRRRSSSS.',
        '.SSLLLLLRRSSSSs.',
        '.SSSSLLLRSSSSss.',
        '..SSSSSSSSSsss..',
        '...ssssssssss...',
        '................',
        '................',
    ), {'W': '#C8BCB0', 'T': '#6E6460', 'L': '#4E4644', 'R': '#3A3434', 'S': '#6E9468', 's': '#4E6E4A'}),
    # a broken lump of bronze-yellow pentlandite, darker bronze pyrrhotite on its shaded side
    'pentlandite': ((
        '................',
        '................',
        '................',
        '......TTTTT.....',
        '....TWTTTTtt....',
        '..TTTTTTTttttt..',
        '..LLTTTTTtttrr..',
        '..LLLLLTttrrrr..',
        '..LLLLLLlrrrrr..',
        '.LLLLLLllrrrrr..',
        '.LLLLLLLlrrrrr..',
        '.LLLLLLlLrrrr...',
        '..LLLLLLlrrr....',
        '....LLLLLr......',
        '................',
        '................',
    ), {'W': '#FFF0C0', 'T': '#E2C680', 'L': '#C6A662', 't': '#BE9C6A', 'l': '#9E7E50', 'r': '#7E6040'}),
    # heavy-sand grains of monazite, honey to red-brown and resinous, beside a pale quartz grain
    'monazite': ((
        '................',
        '................',
        '................',
        '......HHH.......',
        '....HHWHHH......',
        '...HHHHHHHH.....',
        '...HHHHHHHH.qq..',
        '...HHHHHHHHqqqq.',
        '....HHHHHH.qqqq.',
        '.RRR....rr..qq..',
        'RWRRR..rrrr.....',
        'RRRRR.rrWrrr....',
        'RRRRR.rrrrrr....',
        '.RRR...rrrr.....',
        '................',
        '................',
    ), {'W': '#FCEED6', 'H': '#C8864C', 'R': '#9C5232', 'r': '#B46A3C', 'q': '#E6E2D8'}),
    # heavy-sand grains of xenotime, dull yellow-brown pointed prisms, with a pale quartz grain tucked against them
    'xenotime': ((
        '................',
        '................',
        '.....T..........',
        '....TTR.........',
        '...LTTRR........',
        '...LLTRR...T....',
        '...LLLRR..TTR...',
        '...LLLRR.LTTRR..',
        '...LLLRR.LLLRR..',
        '....LLR..LLLRR..',
        '.....L....LLR...',
        '......qqq..L....',
        '.....qqqqq......',
        '.....qqqqq......',
        '......qqq.......',
        '................',
    ), {'T': '#C8AC7C', 'L': '#A68A5E', 'R': '#76603E', 'q': '#E6E2D8'}),
    # stubby prisms of columbite, dark grey (not black) with a bluish tarnish, with a pale quartz grain tucked under them
    'columbite': ((
        '................',
        '................',
        '................',
        '...TTTTT........',
        '..TTTTTTR.......',
        '..LLLLLRR.......',
        '..LLLLLRR.TTTT..',
        '..LLLLLRRTTTTRR.',
        '..LLLLLRRLLLLRR.',
        '..LLLLLRRLLLLRR.',
        '...LLLLRRLLLLRR.',
        '.....qqq..LLLR..',
        '....qqqqq.......',
        '.....qqq........',
        '................',
        '................',
    ), {'T': '#7C88A4', 'L': '#5A6070', 'R': '#40444E', 'q': '#E6E2D8'}),
    # flat violet-black plates of iodine with a metallic shine, set on the coil condenser's glass
    'iodine': ((
        '................',
        '................',
        '................',
        '......UUUU......',
        '...TTUWUUUU.....',
        '..TTTTUUUUUU....',
        '..TWTTTUUUUVV...',
        '.TTTTTTVVVVVTT..',
        '.VVVVVVVVTTTTTT.',
        '..VVVVV.TTWTTTTV',
        '...gggggVVVVVVV.',
        '.gggggggggggggg.',
        '.GGGGGGGGGGGGGG.',
        '..GGGGGGGGGGGG..',
        '................',
        '................',
    ), {'W': '#D8D0EC', 'U': '#62587A', 'T': '#5A5266', 'V': '#3A3446', 'g': '#DCE8EC', 'G': '#B0C4CC'}),
    # a fat dipyramid of scheelite, cream with a greasy glint, out of a lump of dark skarn with garnet in it (0.158.0)
    'scheelite': ((
        '................',
        '.........W......',
        '........WTR.....',
        '.......TTTRR....',
        '......TTTTRRR...',
        '.....TTTTTRRRR..',
        '....TTTTTTRRRRR.',
        '....LLLLLLDDDDD.',
        '.sssLLLLLLDDDD..',
        'ssgssLLLLLDDDss.',
        'sssssssLLLDDssS.',
        '.ssSssgssLDsssS.',
        '.SsssssssssgSS..',
        '..SSSSsSSSSSS...',
        '................',
        '................',
    ), {'W': '#FFFFFF', 'T': '#F4EBD2', 'L': '#D6C8A4', 'R': '#C4B48E', 'D': '#9E8E6C', 's': '#686A5C',
        'S': '#4C4E44', 'g': '#A05A48'}),
    # two flat straw-yellow dipyramids of powellite, on the lead-grey flakes of the molybdenite they grew from (0.158.0)
    'powellite': ((
        '................',
        '................',
        '.....W..........',
        '....WTR.........',
        '...TTTRR........',
        '..TTTTRRR.......',
        '.TTTTTRRRR......',
        '.LLLLLDDDD.w....',
        '..LLLLDDD.ttr...',
        '...LLLDD.tttrr..',
        '.mmmLLDmmllldd..',
        '.mMMmmmmmmldmmm.',
        '..mmmmMMMmmmmnn.',
        '..nnnnnnnnnnnn..',
        '................',
        '................',
    ), {'W': '#FFFCE4', 'T': '#F0D878', 'L': '#D0B050', 'R': '#C4A248', 'D': '#98782E', 'w': '#FFF6C8',
        't': '#EACC66', 'r': '#BC9A40', 'l': '#C6A448', 'd': '#947430', 'm': '#8E94A2', 'M': '#B4BAC8',
        'n': '#666C7A'}),
    # a broken lump of Franklin's ore: honey-green willemite, black franklinite and a grain of red zincite, grown tight
    # together in white marble (0.158.0)
    'willemite': ((
        '................',
        '................',
        '......GGGGG.....',
        '....GGGGGGGCC...',
        '...GGGGGKKGCCc..',
        '..GGGGGKKKKCCc..',
        '.GGGGGGKKkkGGGg.',
        '.CGGGGGGkkGGGGg.',
        '.CCGGGCCCGGGGgg.',
        '.CCKKCCCGGGGggg.',
        '..KKKkCzzGGKKg..',
        '..KKkkCzzgKKkk..',
        '...kkcggggkkk...',
        '....cggggcc.....',
        '................',
        '................',
    ), {'C': '#EDEAE4', 'c': '#C2BEB6', 'G': '#BCC46E', 'g': '#98A24A', 'K': '#66646E', 'k': '#46444C',
        'z': '#A8402C'}),
    # square tablets of autunite, yellow-green, their sheets showing along their edges, on a crumb of granite (0.158.0)
    'autunite': ((
        '................',
        '................',
        '...TTTTTT.......',
        '...TttttaTTTTT..',
        '...TttttbTttta..',
        '...TttttaTtttb..',
        '...TttttbTttta..',
        '..qabababTtttb..',
        '.qqqTTTTTTTbab..',
        '.qpqTtttttaqqqq.',
        '.qqqTtttttbqpqQ.',
        '.qqqTtttttaqqqQ.',
        '..QqTtttttbqqQ..',
        '...QababababQ...',
        '................',
        '................',
    ), {'T': '#F2F48E', 't': '#D2DC54', 'a': '#A4B03A', 'b': '#7C8A28', 'q': '#C4B2A6', 'p': '#A07A6C',
        'Q': '#94847A'}),
}

# the element goal's minerals, drawn here rather than as gen_chem_items' heaps
SPECIMENS = ('barite', 'celestine', 'sylvite', 'calaverite', 'arsenopyrite', 'cinnabar', 'native_bismuth',
             'spodumene', 'lepidolite', 'pollucite', 'molybdenite', 'wolframite', 'chromite', 'pentlandite',
             'monazite', 'xenotime', 'columbite', 'iodine')


def texture(name):
    """The item's 16x16 texture from its rows in ART, shaded and outlined."""
    if name in SHADE:
        return _shaded(name, **SHADE[name])
    rows, palette = ART[name]
    colour = {k: _rgb(v) + (255,) for k, v in palette.items()}
    cells = {(x, y): ch for y, row in enumerate(rows) for x, ch in enumerate(row) if ch != '.'}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for (x, y), ch in cells.items():
        px[x, y] = colour[ch]
    for y in range(16):
        for x in range(16):
            if (x, y) not in cells and any(cells.get((x + dx, y + dy), 'O') != 'O' for dx, dy in N4):
                px[x, y] = colour['O']
    return img


def _rgb(v):
    return tuple(int(v[i:i + 2], 16) for i in (1, 3, 5))


def _luma(rgb):
    return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]


def _patches(body):
    """Each 4-connected patch of one letter, as (letter, its pixels)."""
    seen, out = set(), []
    for p, ch in body.items():
        if p in seen:
            continue
        seen.add(p)
        stack, patch = [p], []
        while stack:
            q = stack.pop()
            patch.append(q)
            for dx, dy in N4:
                n = (q[0] + dx, q[1] + dy)
                if n not in seen and body.get(n) == ch:
                    seen.add(n)
                    stack.append(n)
        out.append((ch, patch))
    return out


def _shaded(name, flat='', keep='', family=None):
    rows, palette = ART[name]
    cells = {(x, y): ch for y, row in enumerate(rows) for x, ch in enumerate(row) if ch != '.'}
    body = {p: ch for p, ch in cells.items() if ch != 'O'}
    lab = {ch: gen_colours.oklab(_rgb(v)) for ch, v in palette.items()}
    low = INNER * sum(_luma(_rgb(palette[ch])) for ch in body.values()) / len(body)
    # each patch in three bands along the light: 1 lit, 0, -1 far
    band = {}
    for ch, patch in _patches(body):
        t = {p: -p[0] * LIGHT[0] - p[1] * LIGHT[1] for p in patch}
        lo, hi = min(t.values()), max(t.values())
        for p in patch:
            u = (t[p] - lo) / ((hi - lo) or 1)
            shaded = ch not in keep and ch not in flat and len(patch) >= 4
            band[p] = 0 if not shaded else 1 if u < SPLIT else -1 if u > 1 - SPLIT else 0
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for (x, y), ch in body.items():
        k, d = band[(x, y)], 0 if ch in flat else STEP
        if ch not in keep:   # the body's lit edge a tone up, its shadowed edge a tone down
            lit = (x, y - 1) not in body or (x - 1, y) not in body
            dim = (x, y + 1) not in body or (x + 1, y) not in body
            k += (lit and not dim) - (dim and not lit)
        L0, a, b = lab[ch]
        L = L0 + {2: d + RIM, 1: d or RIM, 0: 0, -1: -d or -UNDER, -2: -d - UNDER}[k]
        while L < L0 and _luma(gen_colours.from_oklab((L, a, b))) < low:   # darkened no further than the floor
            L = min(L0, L + 0.005)
        px[x, y] = gen_colours.from_oklab((L, a, b)) + (255,)
    # outline and crevices: a darkened tone of the colour family beside them, the commonest, else the darker
    fam, reps = {}, []
    for ch in sorted(set(body.values()), key=lambda c: (-list(body.values()).count(c), c)):
        a, b = lab[ch][1:]
        fam[ch] = next((i for i, (ra, rb) in enumerate(reps) if math.hypot(a - ra, b - rb) < NEAR), len(reps))
        if fam[ch] == len(reps):
            reps.append((a, b))
    for ch, other in (family or {}).items():
        fam[ch] = fam[other]
    tone = {}
    for f in set(fam.values()):
        chs = [ch for ch in body.values() if fam[ch] == f]
        tone[f] = tuple(sum(lab[ch][i] for ch in chs) / len(chs) for i in range(3))

    def dark(p, share):
        near = [fam[body[n]] for n in ((p[0] + dx, p[1] + dy) for dx, dy in N4) if n in body]
        L, a, b = tone[max(sorted(set(near)), key=lambda f: (near.count(f), -tone[f][0]))]
        return gen_colours.from_oklab((max(FLOOR, L * share ** 0.733), a * 0.85, b * 0.85)) + (255,)
    for y in range(16):
        for x in range(16):
            near = [(dx, dy) for dx, dy in N4 if (x + dx, y + dy) in body]
            if not near or (x, y) in body:
                continue
            if cells.get((x, y)) == 'O':
                px[x, y] = dark((x, y), CREVICE)
            elif (x, y) not in cells:
                px[x, y] = dark((x, y), OUTLINE[0] if (1, 0) in near or (0, 1) in near else OUTLINE[1])
    return img
