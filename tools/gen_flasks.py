"""
The flask (Taran's ask of 2026-11-30: hold flasks with what is in them, and take them to and from the lab's glass): a
stoppered glass flask carried by hand, for the part-bucket cuts a bucket can't lift. gen_assets.py calls run() after
gen_blast_furnace, passing itself; this file owns the flask's cork texture, its item model, its block models (the flask
standing in a lab bench) and its recipe. Its name and tooltip are in gen_assets' lab_lang, with the rest of the glass
lab's, and its blockstate and loot table in gen_glass_lab, with the other pieces'.

The flask is a small glass bottle, so what it holds shows through it: LabGlassItemRenderer draws the liquid in its
body, as deep as its share of a bucket, in the box INSIDE gives (its FLASK_INSIDE), which is the body's, a tenth of a
pixel in from the glass so the two never fight over a face. Its glass is the lab's, a little less clear, so an empty
one still reads as a bottle in a slot or the hand; its cork sits on the neck's mouth rather than down inside it, where
the glass in front was drawn over it out of order and cut it away.
"""
from PIL import Image

import gen_colours as C

G = None  # gen_assets, set by run()

# pixels, x0, y0, z0, x1, y1, z1
BODY = (4.5, 0, 4.5, 11.5, 7.5, 11.5)
SHOULDER = (5.5, 7.5, 5.5, 10.5, 9, 10.5)
NECK = (6.75, 9, 6.75, 9.25, 12, 9.25)
CORK = (6.75, 12, 6.75, 9.25, 14.25, 9.25)
INSIDE = tuple(v + (0.1 if k < 3 else -0.1) for k, v in enumerate(BODY))


def run(gen):
    global G
    G = gen
    textures()
    model()
    recipe()


def textures():
    """A cork: vanilla's packed mud, which has cork's fine grain, in cork's light tan, its marks let down a little. The
    glass: the lab's, each pixel a little less clear (alpha + 28), its white lines where they were."""
    mud = C.jar_png(C.MC, 'assets/minecraft/textures/block/packed_mud.png')
    G.save_png(C.restyle(mud, (0xB8, 0x8E, 0x62), contrast=0.7), G.asset('textures', 'item', 'flask_cork.png'))
    glass = Image.open(G.asset('textures', 'block', 'lab_glass.png')).convert('RGBA')
    px = glass.load()
    for x in range(glass.width):
        for y in range(glass.height):
            r, g, b, a = px[x, y]
            px[x, y] = (r, g, b, min(255, a + 28))
    G.save_png(glass, G.asset('textures', 'item', 'flask_glass.png'))


def elements(lift=0):
    """The flask, its foot `lift` pixels up."""
    def at(b, tex):
        return G.lab_box([b[0], b[1] + lift, b[2]], [b[3], b[4] + lift, b[5]], tex)
    neck = at(NECK, '#glass')
    del neck['faces']['up']  # under the cork, which would fight it for the same plane
    # white lines along the bottle's outer edges and glints in its faces' corners, as the lab's glass has (glass_frames)
    return G.glass_frames(G.drop_hidden_faces([at(BODY, '#glass'), at(SHOULDER, '#glass'), neck, at(CORK, '#cork')]))


def model():
    """The flask in hand, and standing in a lab bench (Taran, 2026-11-30: every piece of glassware right-clicks onto a
    bench), where it is a block, esoterra_core:flask: a pixel up, on the bench's base rather than down in it, so even a
    little in it shows above the base; in the lab's own glass, as the rest of the glass on benches is, cracking as it
    does. The bench's clamp rings its neck (gen_assets' bench_parts)."""
    lab = {'glass': 'esoterra_core:block/lab_glass', 'cork': 'esoterra_core:item/flask_cork', 'particle': 'esoterra_core:block/lab_glass'}
    G.write_json(G.asset('models', 'block', 'flask.json'),
                 {'parent': 'minecraft:block/block', 'textures': lab, 'elements': elements(1)})
    G.write_json(G.asset('models', 'block', 'flask_cracked.json'),
                 {'parent': 'esoterra_core:block/flask', 'textures': {'glass': 'esoterra_core:block/lab_glass_cracked',
                                                                'particle': 'esoterra_core:block/lab_glass_cracked'}})
    G.write_json(G.asset('models', 'item', 'flask.json'), {
        'textures': {'glass': 'esoterra_core:item/flask_glass', 'cork': 'esoterra_core:item/flask_cork',
                     'particle': 'esoterra_core:item/flask_glass'},
        'elements': elements(),
        # a small bottle, so drawn larger than a block is: it fills a slot, and sits in the hand like a potion
        'display': {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, 1, 0], 'scale': [0.85, 0.85, 0.85]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.55, 0.55, 0.55]},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.55, 0.55, 0.55]},
            # held up, so the whole bottle shows above the screen's foot, cork and all
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 6, 0], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 6, 0], 'scale': [0.5, 0.5, 0.5]},
        },
    })


def recipe():
    # a glass bottle, stoppered: any wooden button does for the cork
    G.recipe('crafting/flask', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                'ingredients': [G.item('minecraft:glass_bottle'), {'tag': 'minecraft:wooden_buttons'}],
                                'result': G.item('esoterra_core:flask')})
