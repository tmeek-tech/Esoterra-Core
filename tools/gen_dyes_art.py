"""
Art for the dye works and the sulfur works (registry/ModDyes.java): sulfur and its block (drawn by hand since
0.146.0), foul red mud, and the coal tar dyes' crystals and powders. gen_dyes.py calls run() first, passing
gen_assets. Only textures, block and item models and blockstates are written here. The items' pictures are drawn in
gen_chem_items, as every chemical's is: sulfur's double pyramids, the white and yellow crystals, the needles,
phenylglycine's heap, sodamide's lumps and the foul mud.
"""
import math

import gen_air_art as A

G = None  # gen_assets, set by run()


def run(gen):
    global G
    G = gen
    A.G = gen
    items()
    sulfur_block()


# the items gen_chem_items draws for the dye works and the sulfur works
ITEMS = ['sulfur', 'foul_red_mud', 'aniline_salt', 'acetanilide', 'nitroacetanilide', 'nitroaniline',
         'nitronaphthalene', 'naphthylamine', 'naphthol', 'phenylglycine', 'sodamide', 'leuco_malachite_green',
         'saltpetre']


def items():
    import gen_chem_items
    for name in ITEMS:
        G.save_png(gen_chem_items.texture(name), G.asset('textures', 'item', name + '.png'))
        A.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


# A block of sulfur's crystal faces (0.146.0, hand_drawn): where each face's middle lies, as it tiles, and which way it
# faces: l toward the light, b plain, d away from it
SULFUR_FACES = [(3.0, 3.0, 'l'), (9.5, 2.0, 'b'), (14.0, 6.0, 'd'), (5.0, 9.0, 'b'), (10.5, 9.5, 'l'),
                (1.0, 13.5, 'd'), (8.0, 14.5, 'l'), (14.0, 13.0, 'b'), (0.5, 7.0, 'd')]
# a glint where the light catches a face's upper edge
SULFUR_GLINTS = [(3, 1), (10, 7), (7, 12)]
SULFUR_COLOURS = {'s': '#B39414', 'd': '#CCB024', 'b': '#E2CA30', 'l': '#F0DC52', 'h': '#F8EC88', 'g': '#FFF8C8'}


def sulfur_rows():
    """Yellow crystal faces packed together, each one shade by which way it faces, a darker seam (s) where one meets
    the next below or to its right, its top edge lit (h, or a step up on a face turned away), and a glint now and then;
    tiling."""
    def face(x, y):
        return min(range(len(SULFUR_FACES)), key=lambda i: math.hypot(
            (x % 16 + .5 - SULFUR_FACES[i][0] + 8) % 16 - 8, (y % 16 + .5 - SULFUR_FACES[i][1] + 8) % 16 - 8))
    cells = [[face(x, y) for x in range(16)] for y in range(16)]
    seam = [[cells[y][x] != cells[y][(x + 1) % 16] or cells[y][x] != cells[(y + 1) % 16][x] for x in range(16)]
            for y in range(16)]
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            tone = SULFUR_FACES[cells[y][x]][2]
            if (x, y) in SULFUR_GLINTS:
                row += 'g'
            elif seam[y][x]:
                row += 's'
            elif seam[y - 1][x]:
                row += {'l': 'h', 'b': 'l', 'd': 'b'}[tone]
            else:
                row += tone
        rows.append(row)
    return rows


def sulfur_block():
    """A block of sulfur, drawn by hand (sulfur_rows) and checked against hand_drawn's rules."""
    import hand_drawn as H
    img = H.draw(sulfur_rows(), SULFUR_COLOURS)
    bad = H.problems(img)
    assert not bad, 'sulfur_block: ' + '; '.join(bad)
    A.png(img, 'sulfur_block')
    A.model('sulfur_block', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'esoterra_core:block/sulfur_block'}})
    A.states('sulfur_block', {'variants': {'': {'model': 'esoterra_core:block/sulfur_block'}}})
    A.item_model('sulfur_block', {'parent': 'esoterra_core:block/sulfur_block'})
