"""
Eleven crafting ingredients' items (Taran, 2026-11-30: "Can you give all of these items unique, high quality textures
that have good shading and look like what they are?"), each drawn pixel by pixel as the ore and car items are
(gen_ore_items.py, gen_car_items.py). Until then all eleven were one rough lump in different colours (gen_assets'
lump_texture, gone with them). They are coal and petroleum coke, the iron bloom and its slag, bauxite, rutile, the two
briquettes pressed for the Steel Furnace and the Arc Furnace, titanium sponge, and crude and poly silicon, each drawn
as the real thing looks in the hand: coke grey and pored, petroleum coke black with its needles in streaks, the bloom
glowing through the cracks in its scale, slag as green-black glass, bauxite red with its pisoliths, rutile as red
prisms, the briquettes a pillow and an ovoid of coke flecked with their sand, the sponge a heap of sintered granules,
crude silicon dull rusty lumps and polysilicon a lump of rod with one mirror face. Titanium sponge has since gone to
gen_chem_items, drawn in granules as the other metals' sponges are.

Each is sixteen rows of letters, one per pixel ('.' empty), and its palette, 'O' its outline; light comes from the top
left. Each outline pixel takes the colour beside it, darkened as the car items' and ore items' are
(gen_car_items.texture: 0.45 of its lightness on the top and left, 0.36 on the bottom and right and 0.5 in a crevice
inside, never near-black). The palettes' own 'O' is only a fallback for an outline pixel with nothing drawn beside it.
"""
import gen_car_items

ART = {
    # a lump of coke, grey and hard, full of pores, notched where it split
    'coal_coke': ((
        '................',
        '......OOO.......',
        '....OO776OOO.OO.',
        '...O77666666O65O',
        '..O776pq666pq55O',
        '.O7666665556654O',
        '.O66pq55pq55433O',
        'O65444444333322O',
        'O544pr443pr3222O',
        'O4444444333p221O',
        'O4pr44433332221O',
        '.O444pr333p221O.',
        '.O33333332211O..',
        '..OO3pr221OOO...',
        '....OOOOOO......',
        '................',
    ), {'O': '#36343A', '7': '#CFCECD', '6': '#AFADAD', '5': '#9A9898', '4': '#858383', '3': '#717070', '2': '#605E5E',
        '1': '#504E4E', 'p': '#403E3E', 'q': '#BDBBBA', 'r': '#8E8C8C'}),
    # a bloom fresh from the fire: knobs of spongy iron crusted with scale, glowing through every crack
    'iron_bloom': ((
        '................',
        '................',
        '...OOOO..OOOO...',
        '..O7764OO7653O..',
        '.O776541G6542O..',
        '.O55542gHe311O..',
        '.O33311765geggO.',
        '.Og11e66541e53O.',
        'Og76e554321542O.',
        'O6654g32111421O.',
        'O44421g111g111O.',
        '.O2111e22g3211O.',
        '..OO233221211O..',
        '....OOOOOOOOO...',
        '................',
        '................',
    ), {'O': '#241C1B', '1': '#2E2625', '2': '#3D3230', '3': '#4F403C', '4': '#64514C', '5': '#7B645D', '6': '#957A71',
        '7': '#B0948A', 'e': '#D2541E', 'g': '#FF8424', 'G': '#FFC24A', 'H': '#FFF2B8'}),
    # a run of bloomery slag frozen to dark green glass, a bubble or two and a fleck of rust in it
    'slag': ((
        '................',
        '................',
        '....OO..........',
        '..OO44OO........',
        '.O677643O.......',
        'O4776b431OOO....',
        'O455pq321653O...',
        'O343332176532O..',
        '.O222216544pq3O.',
        'O5511134433213O.',
        '.O444442222153O.',
        '.O3333xX315432O.',
        '..OO3333332221O.',
        '....OOOOOOOOOO..',
        '................',
        '................',
    ), {'O': '#1E2420', '1': '#2C322D', '2': '#363D37', '3': '#424A42', '4': '#4E584E', '5': '#62705F', '6': '#8A9C88',
        '7': '#D2E2D2', 'p': '#262B27', 'q': '#6E7E6C', 'x': '#7A4A30', 'X': '#9A6040', 'b': '#5E8C8A'}),
    # a chunk of needle coke, black, its grain running along it in silvery streaks
    'petroleum_coke': ((
        '................',
        '................',
        '.........OOOO...',
        '.......OO5677OO.',
        '.....OO56887665O',
        '...OO5687766743O',
        '..O56876675433O.',
        '.O5876665433432O',
        'O58766744334221O',
        'O4667443442221O.',
        'O3643334322211O.',
        'O233442232111O..',
        '.O23332111OOO...',
        '..OOOOOOOO......',
        '................',
        '................',
    ), {'O': '#1C1D21', '1': '#25272B', '2': '#2E3034', '3': '#383B40', '4': '#44474D', '5': '#53575E', '6': '#6A6F77',
        '7': '#8E949E', '8': '#C2C8D2'}),
    # a rock of iron-red bauxite, its round pisoliths standing out, dark ones and pale
    'bauxite': ((
        '................',
        '................',
        '.....OOOOOOOO...',
        '....O66776655O..',
        '...O6Nn66Pp655O.',
        '..O76nn6666543O.',
        '.O766666Nn54433O',
        '.O555554nn33Nn3O',
        '.O5Nn5544333nn2O',
        'O45nn5Pp4333222O',
        'O44544443Nn221O.',
        '.O4Pp4433nn21O..',
        '..O33332221OO...',
        '...OOOOOOOO.....',
        '................',
        '................',
    ), {'O': '#3A140C', '1': '#561F14', '2': '#6C2A1A', '3': '#843420', '4': '#9C4026', '5': '#B24E2E', '6': '#C66238',
        '7': '#D87C4C', 'N': '#B45440', 'n': '#5E2216', 'P': '#E4B88C', 'p': '#BE8C60'}),
    # a pillow briquette of coke and pitch flecked with rutile sand, the seam round its middle
    'rutile_briquette': ((
        '................',
        '...OOOOOOOOO....',
        '..O776666665O...',
        '.O776G666G553O..',
        '.O7665555554q1O.',
        'O56G555g544321O.',
        'O565554444g321O.',
        'O5555g44444321O.',
        'O5555444gq43q1O.',
        'O5g544g4443311O.',
        '.O44q33333q211O.',
        '.O22111q11111O..',
        '..O111111111O...',
        '...OOOOOOOOO....',
        '................',
        '................',
    ), {'O': '#221F1D', '7': '#9E978F', '6': '#7E7770', '5': '#66605A', '4': '#55504B', '3': '#47433F', '2': '#3A3633',
        '1': '#2E2B29', 'G': '#CC5E36', 'g': '#A04628', 'q': '#76321E'}),
    # blood-red rutile prisms with an adamantine glint
    'rutile': ((
        '................',
        '......OO........',
        '.....O85O.......',
        '....O885O.......',
        '....O864O.OO....',
        '....O764OO74O...',
        '.OOOO764OO63O...',
        'O733O764O763OOO.',
        'O633O864O663O74O',
        'O763O764O633653O',
        'O663O764O63O533O',
        '.O633664O63553O.',
        '.O533664O63552O.',
        '.O553664653522O.',
        '..OOOOOOOOOOOO..',
        '................',
    ), {'O': '#3A1009', '1': '#56190F', '2': '#661D11', '3': '#7A2314', '4': '#8C2916', '5': '#A8341B', '6': '#C24424',
        '7': '#DC6438', '8': '#FFB894'}),
    # an ovoid briquette of coke and pitch flecked with white quartz sand
    'quartz_briquette': ((
        '................',
        '................',
        '.......OOOOO....',
        '.....OO676G5O...',
        '....O77G66553O..',
        '...OG7766554q1O.',
        '..O77665g44q21O.',
        '.O6G66g5443211O.',
        '.O66g5443q211O..',
        '.O6g544q2211O...',
        '.O444q22111O....',
        '.O2q221111O.....',
        '..OO1111OO......',
        '....OOOO........',
        '................',
        '................',
    ), {'O': '#221F1D', '7': '#9C9896', '6': '#7C7876', '5': '#64605E', '4': '#53504E', '3': '#45423F', '2': '#383533',
        '1': '#2D2A28', 'G': '#F4F0E8', 'g': '#CEC8BE', 'q': '#8C8680'}),
    # a broken lump of a polysilicon rod: one mirror-bright fracture face, the rest the rod's knobbly skin
    'polysilicon': ((
        '................',
        '.......OOO......',
        '......O887OOO...',
        '....OO8877663O..',
        '...O8877766364O.',
        '..O877766653422O',
        '..O877665533364O',
        '..O776655436442O',
        '..O766554334233O',
        '..O544333333642O',
        '..O464333643422O',
        '..O34236442332O.',
        '..O3333423642O..',
        '...OOO233342O...',
        '......OOOOOO....',
        '................',
    ), {'O': '#232937', '1': '#2F3646', '2': '#3E4659', '3': '#525C72', '4': '#68748C', '5': '#8290A8', '6': '#A2AEC4',
        '7': '#C6D0E0', '8': '#EEF3FA'}),
    # crude silicon: dull grey lumps stained rusty by their iron, a glint of crystal here and there
    'crude_silicon': ((
        '................',
        '.....OOOOO......',
        '....O77666O.....',
        '....O6W6666O....',
        '...O6666665O....',
        '..O66xX65555O...',
        '..O566655533O...',
        '..O444455333OO..',
        '..O66664336W55O.',
        '.O66W6x4366553O.',
        'O666655524443xO.',
        '.O443322O4s322O.',
        '.O4x3222O43322O.',
        '..O3322O.OOOOO..',
        '...OOOO.........',
        '................',
    ), {'O': '#34363C', '1': '#4A4D55', '2': '#5A5E67', '3': '#6C7079', '4': '#80848D', '5': '#9599A2', '6': '#ADB1B9',
        '7': '#CBCFD6', 'W': '#F0F3F7', 'x': '#866448', 'X': '#A27E5C', 's': '#3C3A3B'}),
}


def texture(name):
    """The item's 16x16 texture."""
    return gen_car_items.texture(name, ART[name])
