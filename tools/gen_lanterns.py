"""
Unlit lanterns (0.144.0, Taran's ask of 2026-12-14): a lantern or soul lantern goes down unlit and the world generates
them unlit (lantern/Lanterns, lantern/UnlitLanternBlock); a stick, flint and steel or a fire charge lights one, turning
it into vanilla's lantern, and a shovel puts that out. gen_assets.py calls run() after gen_early, passing itself.

Each unlit lantern is vanilla's model on a texture drawn from vanilla's first frame: the frame round the glass in the
soul lantern's iron greys (the lantern's own is warmed by its flame), the glass dull and sooted at the top, a burnt wick
standing in it, and no animation. Written here: the two textures, four models, two blockstates, loot tables that give
back the vanilla lantern, the pickaxe tag and the names Jade shows.
"""
import gen_colours as C
import gen_decor as D

G = None  # gen_assets, set by run()

# block id, the vanilla lantern it is the unlit kind of, and its glass: soot at the top, the pane, its lit edge
LANTERNS = [
    ('unlit_lantern', 'lantern', {'soot': (70, 66, 62), 'glass': (88, 83, 77), 'edge': (104, 99, 92)}),
    ('unlit_soul_lantern', 'soul_lantern', {'soot': (62, 68, 71), 'glass': (76, 86, 90), 'edge': (92, 103, 107)}),
]
WICK = (66, 58, 50)
NAMES = {'unlit_lantern': 'Lantern', 'unlit_soul_lantern': 'Soul Lantern'}


def run(gen):
    global G
    G = gen
    soul = vanilla('soul_lantern')
    for name, lit, glass in LANTERNS:
        G.save_png(texture(soul, glass), G.asset('textures', 'block', name + '.png'))
        tex = f'esoterra_core:block/{name}'
        G.write_json(G.asset('models', 'block', name + '.json'),
                     {'parent': 'minecraft:block/template_lantern', 'textures': {'lantern': tex}})
        G.write_json(G.asset('models', 'block', name + '_hanging.json'),
                     {'parent': 'minecraft:block/template_hanging_lantern', 'textures': {'lantern': tex}})
        D.states(name, {'variants': {
            'hanging=false': {'model': f'esoterra_core:block/{name}'},
            'hanging=true': {'model': f'esoterra_core:block/{name}_hanging'}}})
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0,
                       'entries': [{'type': 'minecraft:item', 'name': f'minecraft:{lit}'}],
                       'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        })
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:' + n for n, _, _ in LANTERNS])
    D.merge_json(G.asset('lang', 'en_us.json'),
                 lambda obj: obj.update({f'block.esoterra_core.{n}': NAMES[n] for n, _, _ in LANTERNS}))


def vanilla(name):
    """The first frame of a vanilla lantern's animated texture."""
    return C.jar_png(C.MC, f'assets/minecraft/textures/block/{name}.png').convert('RGBA').crop((0, 0, 16, 16))


def texture(soul, glass):
    """The soul lantern's iron frame, with its flame put out: dull glass, soot along the top, a burnt wick."""
    img = soul.copy()
    # the glass is the window of the lantern's body on the sheet, x 1-4, y 3-7 (vanilla's flame lies in it)
    for y in range(3, 8):
        for x in range(1, 5):
            colour = glass['soot'] if y == 3 else glass['edge'] if x == 1 and y in (4, 5) else glass['glass']
            img.putpixel((x, y), colour + (255,))
    # a burnt wick standing up from the bottom of the glass, a little off centre so the faces don't all match
    img.putpixel((2, 7), WICK + (255,))
    img.putpixel((2, 6), WICK + (255,))
    return img
