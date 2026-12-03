"""
Synthetic rubber (0.71.0, Taran: "Can you add a way to get rubber synthetically without jungle trees?";
registry/ModCar.java): ethanol run over a Zinc Catalyst, zinc oxide pressed with alumina, at Hot in a Steel Furnace or
a hot tube comes off as butadiene and hydrogen, as Lebedev first made it in 1932; over plain alumina it still gives
ethylene, so the catalyst picks the job. A Pressurizer squeezes butadiene with a touch of molten sodium into
polybutadiene, as Buna (butadiene and natrium, sodium's Latin name) was made, and polybutadiene cured hot with sulfur
is the same Rubber latex makes, for the same tyres. This file writes the recipes, the two items' pictures and models,
the Ponder structure (CarScenes.synthetic) and the text. Butadiene's fluid is in gen_assets' CHEMICALS and GASES, its
formula and polybutadiene's in gen_formulas, and gen_gasoline's lang lists the Steel Furnace's and hot tube's jobs,
butadiene's among them. gen_assets.py calls run() last, passing itself.

Both pictures are drawn as gen_car_items draws the car's: polybutadiene a bale of pale amber, as synthetic rubber is
baled, and the catalyst a little heap of pressed white tablets, each a short disc seen from above, its rim in shade,
with a soft crease where one lies over another; outlines take the colours beside them, never near-black.
"""
from PIL import Image

import gen_car_items
import gen_decor as D

G = None  # gen_assets, set by run()

# polybutadiene: a bale three quarters on, its top lit, its front in light amber and its right side in shade, a gloss
# streak across its top and a glint on its front's top edge, where a bale's clear rubber catches the light
POLYBUTADIENE = ((
    '................',
    '................',
    '................',
    '.....OOOOOOOOOO.',
    '....OaaagaaaacO.',
    '...OaagaaaaaccO.',
    '..OagaaaaaacccO.',
    '.OGbbbbbbbccccO.',
    '.ODDDdddddccccO.',
    '.ODDddddddccccO.',
    '.ODdddddddcccfO.',
    '.OddddddddcffO..',
    '.OddddddddffO...',
    '.OeeeeeeeefO....',
    '.OOOOOOOOOO.....',
    '................',
), {'O': '#7A5A2C', 'a': '#F3D38C', 'g': '#FDEFC8', 'G': '#FAE6B0', 'b': '#ECC676', 'D': '#E5BC6A',
    'd': '#DAAD5C', 'e': '#C99B4C', 'c': '#BE8A42', 'f': '#AB7738'})

# a tablet of the zinc catalyst, zinc oxide's cool white: its top a lit disc, its rim below it in shade, darker to the
# right; and where each lies in the heap, back to front
TABLET = ('.wWww.',
          'wWwwww',
          'wwwwwl',
          'ssssSS',
          '.sssS.')
TABLET_COLOURS = {'W': (0xFD, 0xFD, 0xFF), 'w': (0xEC, 0xEC, 0xF3), 'l': (0xDA, 0xDA, 0xE5), 's': (0xBF, 0xBF, 0xCE),
                  'S': (0xA9, 0xA9, 0xBC)}
TABLETS = [(2, 3), (8, 2), (5, 6), (10, 7), (2, 10), (8, 10)]
CREASE = 0.6  # a tablet's edge over the one behind it, as a share of that one's colour
NEXT = ((1, 0), (-1, 0), (0, 1), (0, -1))


def run(gen):
    global G
    G = gen
    textures()
    recipes()
    ponder_schematics()
    lang()


# ------------------------------------------------------------------------------------------------ pictures

def zinc_catalyst():
    """The heap of tablets, back to front, each one's edge creasing the one it lies over, then outlined as the car's
    items are: 0.45 of the colours beside it on the lit top and left, 0.36 on the shaded bottom and right, and 0.5 in
    a gap the tablets close round."""
    colour, owner = {}, {}
    for k, (ox, oy) in enumerate(TABLETS):
        mine = {(ox + x, oy + y): TABLET_COLOURS[ch] for y, row in enumerate(TABLET) for x, ch in enumerate(row)
                if ch != '.'}
        for x, y in mine:
            for dx, dy in NEXT:
                n = (x + dx, y + dy)
                if n not in mine and owner.get(n, -1) not in (-1, k):
                    colour[n] = tuple(round(v * CREASE) for v in colour[n])
                    owner[n] = -1
        for p, rgb in mine.items():
            colour[p] = rgb
            owner[p] = k
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for p, rgb in colour.items():
        img.putpixel(p, rgb + (255,))
    # what lies outside the heap, reached from its edge; a gap the tablets close round is a crevice instead
    outside, todo = set(), [(x, y) for x in range(16) for y in (0, 15)] + [(x, y) for x in (0, 15) for y in range(16)]
    while todo:
        p = todo.pop()
        if p in outside or p in colour or not (0 <= p[0] < 16 and 0 <= p[1] < 16):
            continue
        outside.add(p)
        todo += [(p[0] + dx, p[1] + dy) for dx, dy in NEXT]
    for y in range(16):
        for x in range(16):
            if (x, y) in colour:
                continue
            beside = [colour[(x + dx, y + dy)] for dx, dy in NEXT if (x + dx, y + dy) in colour]
            if beside:
                k = (gen_car_items.OUTLINE_CREVICE if (x, y) not in outside
                     else gen_car_items.OUTLINE_LIT if (x + 1, y) in colour or (x, y + 1) in colour
                     else gen_car_items.OUTLINE_SHADOW)
                img.putpixel((x, y), tuple(round(sum(c[i] for c in beside) / len(beside) * k) for i in range(3))
                             + (255,))
    return img


def textures():
    pictures = {'polybutadiene': gen_car_items.texture('polybutadiene', POLYBUTADIENE),
                'zinc_catalyst': zinc_catalyst()}
    for name, img in pictures.items():
        G.save_png(img, G.asset('textures', 'item', name + '.png'))
        G.write_json(G.asset('models', 'item', name + '.json'),
                     {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


# ------------------------------------------------------------------------------------------------ recipes

def recipes():
    item = G.item
    # zinc oxide pressed with alumina, as the iron catalyst is iron and alumina
    G.recipe('compacting/zinc_catalyst', {
        'type': 'create:compacting',
        'ingredients': [item('esoterra_core:zinc_oxide')] * 4 + [item('esoterra_core:alumina')],
        'results': [item('esoterra_core:zinc_catalyst', 2)]})
    # Lebedev's process: two ethanol give a butadiene, a hydrogen and two water, which goes up the chimney; the
    # catalyst lasts 16 buckets of ethanol, as alumina does making ethylene, and the Steel Furnace or hot tube picks
    # this job over ethylene's when the zinc catalyst is what lies in it (SteelFurnaceRecipe.pick)
    G.recipe('steel_furnace/butadiene', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 100, 'catalyst_lasts': 16000,
        'ingredients': [item('esoterra_core:zinc_catalyst'), {'fluid': 'esoterra_core:ethanol', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:butadiene', 'amount': 125}, {'fluid': 'esoterra_core:hydrogen', 'amount': 125}]})
    # Buna: butadiene squeezed with a touch of sodium, no heat wanted, at PVC resin's speed; a bale is worth a raw
    # rubber, so a tyre's rubber takes as much ethanol as it would latex
    G.recipe('pressurizing/polybutadiene', {
        'type': 'esoterra_core:pressurizing', 'heat': 'cold', 'min_speed': 256, 'processingTime': 80,
        'ingredients': [{'fluid': 'esoterra_core:butadiene', 'amount': 125}, {'fluid': 'esoterra_core:molten_sodium', 'amount': 5}],
        'results': [item('esoterra_core:polybutadiene')]})
    # cured as raw rubber is, into the same rubber
    G.recipe('mixing/rubber_from_polybutadiene', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:polybutadiene')] * 4 + [{'tag': 'forge:dusts/sulfur'}],
        'results': [item('esoterra_core:rubber', 4)]})


# ------------------------------------------------------------------------------------------------ structures

def pipe(*sides):
    return G.axis_pipe('esoterra_core:steel_fluid_pipe', *sides)


def ponder_schematics():
    """
    rubber/synthetic, looked at from the north-west: a 5x5 plate, a Steel Furnace facing north at (1,1,2) fed ethanol
    into its west side from a tank behind it, a pipe up out of its top and east into the west side of a Pressurizer's
    vessel at (3,2,2), the Pressurizer turned through its west side by a motor between it and the furnace, under the
    pipe, and a tank of molten sodium on its east side piped up and into the vessel's, all in a row the camera sees
    side on. The scene lights the furnace and turns the motor.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(0, 1, 3)] = G.steel_tank((0, 1, 3), 'esoterra_core:ethanol', 8000)
    b[(0, 1, 2)] = pipe('south', 'east')
    b[(1, 1, 2)] = ('esoterra_core:steel_furnace', {'chimney': 'true', 'facing': 'north', 'heat': 0, 'lit': 'false'})
    b[(1, 2, 2)] = pipe('down', 'east')
    b[(2, 2, 2)] = pipe('west', 'east')
    b[(2, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(3, 1, 2)] = ('esoterra_core:pressurizer', {'facing': 'north', 'vessel': 'true'})
    b[(3, 2, 2)] = ('esoterra_core:pressurizer_vessel', {'north': 'false', 'east': 'true', 'south': 'false', 'west': 'true'})
    b[(4, 1, 2)] = G.steel_tank((4, 1, 2), 'esoterra_core:molten_sodium', 4000)
    b[(4, 2, 2)] = pipe('down', 'west')
    G.lamp_post(b, 4, 4)
    G.save_structure('rubber/synthetic', (5, 4, 5), b)


# ------------------------------------------------------------------------------------------------ lang

def lang():
    text = {
        'item.esoterra_core.zinc_catalyst': 'Zinc Catalyst',
        'item.esoterra_core.zinc_catalyst.tooltip.summary': (
            'Zinc oxide _pressed_ with _alumina_. Laid in a _Steel Furnace\'s_ chamber or a _hot tube_, it turns '
            '_ethanol_ at _Hot_ into _butadiene_ and _hydrogen_, where alumina would give ethylene. A tablet lasts '
            '_16 buckets_ of ethanol.'),
        'item.esoterra_core.polybutadiene': 'Polybutadiene',
        'item.esoterra_core.polybutadiene.tooltip.summary': (
            'Synthetic rubber: _butadiene_ squeezed with a touch of _molten sodium_, as _Buna_ was. Cure it hot with '
            '_sulfur_, as raw rubber is, into the same _rubber_.'),
        'entity.esoterra_core.butadiene_cloud': 'Butadiene Cloud',
        # a Steel Furnace or hot tube with ethanol and neither catalyst names both
        'esoterra_core.goggles.either': '%s or %s',
        # cracking's butadiene, given off as a third fluid (Taran's card: butadiene both ways)
        'esoterra_core.jei.steel_furnace.given_off': (
            'Given off into the byproduct tank for a pipe to draw off. Once a bucket\'s worth waits there, the rest '
            'burns off at the chimney.'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
