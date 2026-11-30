"""The ores' items (0.61.1), each drawn pixel by pixel as the mineral looks in the hand, rather than a vanilla item in
the mineral's colours (Taran, on 0.52.2's: "technically better but they're just recolored copies of existing items").
Each is sixteen rows of letters, one per pixel ('.' empty), and its palette; the outline round it, 'O', is added as
vanilla's items have it. Light comes from the top left."""
from PIL import Image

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
        'r': '#7A3426', 'O': '#1C1012'}),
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
        'd': '#6E5C24', 'k': '#8B867C', 'j': '#736E66', 'i': '#5D5953', 'O': '#2C2416'}),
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
        'r': '#3E4250', 'O': '#1B1D25'}),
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
    ), {'W': '#FBF2E6', 'P': '#8E5C40', 'p': '#3E271C', 'E': '#6E4632', 'L': '#5A3626', 'R': '#7E3E24',
        'D': '#24160F', 'O': '#110906'}),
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
        'a': '#3C3632', 'b': '#2C2724', 'c': '#1F1B19', 'O': '#0C0B0D'}),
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
        'd': '#3C1C0A', 'D': '#2A1408', 'O': '#140803'}),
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
    ), {'W': '#FFF0D0', 'B': '#C8A46E', 'L': '#6E6862', 'M': '#4C4744', 'd': '#36322F', 'D': '#262322',
        'c': '#8E4A2C', 'O': '#110D0C'}),
    # a brassy lump with the peacock tarnish chalcopyrite takes on its shaded side
    'chalcopyrite': ((
        '................',
        '................',
        '................',
        '.....LLLLLL.....',
        '...LWWLLLLLLD...',
        '...LWLLLLLLDD...',
        '..MLLLLLLLEDDD..',
        '..MMEEEEEEmDDb..',
        '.MMMmmmmmmmDDbb.',
        '.MMMmmmmmmgpbb..',
        '.MMMmmmmmgppb...',
        '..MMmmmmgppb....',
        '....MmmgppO.....',
        '................',
        '................',
        '................',
    ), {'W': '#FFF6B8', 'L': '#E0C452', 'E': '#F2D872', 'M': '#BE9E38', 'm': '#A3852C', 'D': '#836822',
        'g': '#B24E72', 'p': '#6E4AA8', 'b': '#3F6CC2', 'O': '#2C2306'}),
}


def texture(name):
    """The item's 16x16 texture from its rows in ART, outlined."""
    rows, palette = ART[name]
    colour = {k: tuple(int(v[i:i + 2], 16) for i in (1, 3, 5)) + (255,) for k, v in palette.items()}
    cells = {(x, y): ch for y, row in enumerate(rows) for x, ch in enumerate(row) if ch != '.'}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for (x, y), ch in cells.items():
        px[x, y] = colour[ch]
    for y in range(16):
        for x in range(16):
            if (x, y) not in cells and any(cells.get((x + dx, y + dy), 'O') != 'O'
                                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = colour['O']
    return img
