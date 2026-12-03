"""
Art for the dye works and the sulfur works (registry/ModDyes.java): sulfur and its block, foul red mud, and the coal
tar dyes' crystals and powders. gen_dyes.py calls run() first, passing gen_assets. Only textures, block and item models
and blockstates are written here. The items' pictures are drawn in gen_chem_items, as every chemical's is: sulfur's
double pyramids, the white and yellow crystals, the needles, phenylglycine's heap, sodamide's lumps and the foul mud.
"""
import math
import random

from PIL import Image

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


def sulfur_block():
    """
    A block of sulfur: yellow crystal faces packed together, each its own shade, darker along the seams where they
    meet and with a bright glint now and then, tiling.
    """
    rng = random.Random(5120)
    dark, base, light, glint = (0xB8, 0x98, 0x10), (0xE4, 0xCC, 0x30), (0xFA, 0xEA, 0x70), (0xFF, 0xFA, 0xC8)
    seeds = [(rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(-0.6, 0.6)) for _ in range(11)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            near = sorted((math.hypot((x - sx + 8) % 16 - 8, (y - sy + 8) % 16 - 8), shade)
                          for sx, sy, shade in seeds)
            (d1, shade), (d2, _) = near[0], near[1]
            t = 0.5 + shade * 0.5 + rng.uniform(-0.05, 0.05)
            col = A.mix(dark, base, t * 2) if t < 0.5 else A.mix(base, light, t * 2 - 1)
            if d2 - d1 < 0.9:
                col = A.mix(col, dark, 0.55)
            elif rng.random() < 0.025:
                col = glint
            img.putpixel((x, y), col + (255,))
    A.png(img, 'sulfur_block')
    A.model('sulfur_block', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'esoterra_core:block/sulfur_block'}})
    A.states('sulfur_block', {'variants': {'': {'model': 'esoterra_core:block/sulfur_block'}}})
    A.item_model('sulfur_block', {'parent': 'esoterra_core:block/sulfur_block'})
