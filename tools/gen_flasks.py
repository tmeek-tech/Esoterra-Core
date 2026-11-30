"""
The flask (Taran's ask of 2026-11-30: hold flasks with what is in them, and take them to and from the lab's glass): a
stoppered glass flask carried by hand, for the part-bucket cuts a bucket can't lift. gen_assets.py calls run() after
gen_blast_furnace, passing itself; this file owns the flask's cork texture, its item model and its recipe. Its name and
tooltip are in gen_assets' lab_lang, with the rest of the glass lab's.

The flask is a small glass bottle in the lab's own glass, so what it holds shows through it: LabGlassItemRenderer
draws the liquid in its body, as deep as its share of a bucket, in the box INSIDE gives (its FLASK_INSIDE), which is
the body's, a tenth of a pixel in from the glass so the two never fight over a face.
"""
import gen_colours as C

G = None  # gen_assets, set by run()

# pixels, x0, y0, z0, x1, y1, z1
BODY = (4.5, 0, 4.5, 11.5, 7.5, 11.5)
SHOULDER = (5.5, 7.5, 5.5, 10.5, 9, 10.5)
NECK = (6.75, 9, 6.75, 9.25, 12, 9.25)
CORK = (7, 10.5, 7, 9, 13.5, 9)
INSIDE = tuple(v + (0.1 if k < 3 else -0.1) for k, v in enumerate(BODY))


def run(gen):
    global G
    G = gen
    textures()
    model()
    recipe()


def textures():
    """A cork: vanilla's packed mud, which has cork's fine grain, in cork's light tan, its marks let down a little."""
    mud = C.jar_png(C.MC, 'assets/minecraft/textures/block/packed_mud.png')
    G.save_png(C.restyle(mud, (0xB8, 0x8E, 0x62), contrast=0.7), G.asset('textures', 'item', 'flask_cork.png'))


def model():
    def at(b, tex):
        return G.lab_box(list(b[:3]), list(b[3:]), tex)
    elements = G.drop_hidden_faces([at(BODY, '#glass'), at(SHOULDER, '#glass'), at(NECK, '#glass'),
                                    at(CORK, '#cork')])
    G.write_json(G.asset('models', 'item', 'flask.json'), {
        'textures': {'glass': 'mcremix:block/lab_glass', 'cork': 'mcremix:item/flask_cork',
                     'particle': 'mcremix:block/lab_glass'},
        'elements': elements,
        # a small bottle, so drawn larger than a block is: it fills a slot, and sits in the hand like a potion
        'display': {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, 1, 0], 'scale': [0.85, 0.85, 0.85]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.55, 0.55, 0.55]},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.55, 0.55, 0.55]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
        },
    })


def recipe():
    # a glass bottle, stoppered: any wooden button does for the cork
    G.recipe('crafting/flask', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                'ingredients': [G.item('minecraft:glass_bottle'), {'tag': 'minecraft:wooden_buttons'}],
                                'result': G.item('mcremix:flask')})
