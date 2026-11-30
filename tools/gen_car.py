"""
The off-roader (0.48.0, Taran's ask of 2026-11-29, "Can you add cars with realistic physics? They should look like
Jeeps and have big wheels and high suspension"). gen_assets.py calls run() last, passing itself; this file adds to
the lang and tag files written before it and owns the files of the car, its parts and the rubber its tyres are made of.

The car is built where it stands (OffRoader.java): a chassis set down, then four wheels, an engine, a body and up to
four of Create's seats fitted by hand. Since 0.52.1 the body is a rover as Create would build one (Taran's pick of the
three looks 0.52.0 offered), under an awning that dye paints and a banner can cover. gen_car_model.py draws it;
gen_car_sounds.py made its engine sounds, copied in here. Its tyres are natural rubber: latex tapped from living
jungle trees, set with vinegar, cured hot with sulfur and pressed round a steel bead.
"""
import math
import os
import shutil

from PIL import Image

import gen_car_model
import gen_decor as D

G = None  # gen_assets, set by run()
SOUNDS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'offroader')
PARTS = ['offroader_chassis', 'offroader_engine', 'offroader_gasoline_engine', 'offroader_wheel', 'offroader_body']
RUBBER = ['raw_rubber', 'rubber', 'tyre']


def run(gen):
    global G
    G = gen
    gen_car_model.run(gen)
    item_textures()
    tree_tap()
    ponder()
    sounds()
    data()
    recipes()
    tags()
    lang()


def fluid(name, amount):
    return {'fluid': name if ':' in name else f'mcremix:{name}', 'amount': amount}


def item(name, count=1):
    return G.item(name if ':' in name else f'mcremix:{name}', count)


# ------------------------------------------------------------------------------------------------ item pictures

def shade(rgb, k):
    return tuple(max(0, min(255, round(c * k))) for c in rgb[:3]) + (255,)


def canvas():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def draw_wheel(img, rim=True):
    """A big tyre seen side on, its tread blocks round the edge and, on a wheel, a cream rim with five holes and the
    bolted ring that clamps the tyre's bead."""
    px = img.load()
    rubber = (74, 74, 76)
    cream = (230, 228, 218)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            t = math.atan2(dy, dx)
            if r > 7.6:
                continue
            if r > 6.6:
                # the tread blocks stand proud round the edge, with gaps between
                px[x, y] = shade(rubber, 1.0 if int((t + math.pi) / (2 * math.pi) * 16) % 2 == 0 else 0.84)
            elif r > 4.3:
                px[x, y] = shade(rubber, 1.08 if dy < 0 else 0.96)
            elif not rim:
                continue
            elif r > 3.6:
                px[x, y] = shade(cream, 0.9)
            elif r > 1.2:
                hole = any(math.hypot(dx - 2.3 * math.cos(k * 2 * math.pi / 5 - math.pi / 2),
                                      dy - 2.3 * math.sin(k * 2 * math.pi / 5 - math.pi / 2)) < 0.7 for k in range(5))
                px[x, y] = shade(cream, 0.72 if hole else (1.0 if dy < 0 else 0.94))
            else:
                px[x, y] = shade((176, 178, 182), 1.0)
    return img


def draw_rubber(raw):
    """A sheet of rubber, folded over: raw rubber pale and creamy, cured rubber dark."""
    img = canvas()
    px = img.load()
    base = (226, 218, 194) if raw else (76, 76, 80)
    for y in range(4, 13):
        for x in range(2, 14):
            # the sheet leans, its top edge lit and its fold in shadow
            if x + (12 - y) // 3 > 15:
                continue
            k = 1.0
            if y == 4:
                k = 1.1
            elif y == 12:
                k = 0.82
            elif x == 2:
                k = 0.9
            elif raw and (x * 7 + y * 3) % 11 == 0:
                k = 0.92
            elif not raw and y == 8:
                k = 0.88
            px[x, y] = shade(base, k)
    return img


def draw_engine():
    """The engine block from the front: its brass rocker cover on top, the fan and pulley, the sump below."""
    img = canvas()
    px = img.load()
    iron, brass, dark = (118, 120, 124), (206, 170, 98), (86, 88, 92)
    for y in range(3, 14):
        for x in range(2, 14):
            if y <= 5 and 3 <= x <= 12:
                px[x, y] = shade(brass, 1.1 if y == 3 else 1.0)
            elif y > 5 and y <= 11:
                px[x, y] = shade(iron, 1.06 if x == 2 else 0.9 if x == 13 else 1.0)
            elif y > 11 and 4 <= x <= 11:
                px[x, y] = shade(dark, 1.0)
    for y in range(6, 11):
        for x in range(5, 11):
            if math.hypot(x - 7.5, y - 8) < 2.6:
                px[x, y] = shade(dark, 1.0 if (x + y) % 2 else 1.25)
    px[7, 8] = shade((176, 178, 182), 1.0)
    return img


def draw_v8():
    """The gasoline V8 from the front (0.54.0): its brass scoop on the blower's ribbed case, the chrome rocker covers of
    its two banks either side of the intake, the block, and the pulleys and belt down its front."""
    brass, alloy, chrome, iron = (206, 170, 98), (204, 208, 214), (196, 198, 202), (118, 120, 124)
    return draw_grid([
        '................',
        '.....bBBBBb.....',
        '.....BmMmMB.....',
        '.....BMmMmB.....',
        '...cCCCCCCCCc...',
        '...rRrRrRrRrr...',
        '...rRrRrRrRrr...',
        '...rRrRpRrRrr...',
        '.hHHhrRrRrRrhHHh',
        '.hHHhddkddddhHHh',
        '..iIIIdkddddIIi.',
        '..IIIIIkIIIIIII.',
        '..IIIIkPkIIIIII.',
        '..iIIIIkIIIIIIi.',
        '....sssssssss...',
        '................',
    ], {'B': (brass, 1.0), 'b': (brass, 1.12), 'M': ((96, 92, 84), 1.1), 'm': ((96, 92, 84), 0.72),
        'C': (chrome, 1.06), 'c': (chrome, 0.9), 'R': (alloy, 1.06), 'r': (alloy, 0.86), 'p': ((86, 88, 92), 1.0),
        'H': (chrome, 1.08), 'h': (chrome, 0.88), 'd': ((94, 96, 100), 1.0), 'k': ((72, 72, 74), 1.0),
        'I': (iron, 1.0), 'i': (iron, 0.86), 'P': ((172, 174, 178), 1.0), 's': ((86, 88, 92), 1.0)})


def draw_grid(rows, palette):
    """A picture from rows of letters, each a pixel of the colour and shade its letter stands for; '.' is clear."""
    img = canvas()
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                rgb, k = palette[ch]
                px[x, y] = shade(rgb, k)
    return img


TUBE, LAMP, TAIL = (76, 78, 82), (240, 238, 224), (206, 60, 50)


def draw_body():
    """The body side on, a rover's: a brass hood with a cog on it, andesite casing round a plank deck, a copper tank
    behind the seats, its stack, and the striped awning on brass poles, red as it comes."""
    brass, andesite, wood, copper = (226, 184, 92), (168, 172, 162), (156, 116, 74), (198, 118, 82)
    return draw_grid([
        '...............x',
        '...............c',
        '....RRWWRRWWRRWc',
        '....R.W.R.W.R.Wc',
        '....P........P.c',
        '....P........P.c',
        '.k..P...CCCC.P.c',
        'kak.P...cCCc.P.c',
        'BBBBbbbbbbbbbbbc',
        'hBBBAwwwAwwwwwAr',
        'BBBBAwwwAwwwwwAA',
        'BBB...wwAwww...A',
        'aaa...aaaaaa...a',
    ], {'B': (brass, 1.0), 'b': (brass, 1.1), 'P': (brass, 0.92), 'A': (andesite, 1.0), 'a': (andesite, 0.84),
        'w': (wood, 1.0), 'R': ((200, 50, 44), 1.0), 'W': ((238, 234, 224), 1.0), 'C': (copper, 1.0),
        'c': (copper, 0.86), 'x': (TUBE, 1.0), 'k': (wood, 0.9), 'h': (LAMP, 1.0), 'r': (TAIL, 1.0)})


def draw_chassis():
    """The ladder frame from above at a slant: two rails and their rungs, a wheel's hub at each corner."""
    img = canvas()
    px = img.load()
    steel = (86, 88, 92)
    for i in range(14):
        for rail in (0, 5):
            x, y = 1 + i, 9 - i // 2 + rail - 3
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = shade(steel, 1.14 if rail == 0 else 0.98)
                if y + 1 < 16:
                    px[x, y + 1] = shade(steel, 0.86)
    for i in (2, 6, 10, 13):
        for k in range(1, 5):
            x, y = 1 + i, 9 - i // 2 - 3 + k
            if 0 <= y < 16:
                px[x, y] = shade(steel, 0.94)
    for (x, y) in ((2, 13), (12, 8), (4, 4), (14, 1)):
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = shade((74, 74, 76), 1.0)
    return img


def draw_tap():
    """A copper spout with a bead of latex at its lip."""
    img = canvas()
    px = img.load()
    copper = (190, 112, 74)
    for i in range(9):
        x, y = 3 + i, 4 + i // 2
        for k in range(3):
            px[x, y + k] = shade(copper, 1.12 if k == 0 else 1.0 if k == 1 else 0.82)
    for y in range(3, 11):
        for x in range(1, 4):
            px[x, y] = shade(copper, 0.92 if x == 1 else 1.0)
    px[12, 9] = (240, 236, 224, 255)
    px[12, 10] = (230, 226, 214, 255)
    px[12, 12] = (240, 236, 224, 255)
    return img


def item_textures():
    pictures = {
        'offroader_wheel': draw_wheel(canvas()),
        'tyre': draw_wheel(canvas(), rim=False),
        'raw_rubber': draw_rubber(True),
        'rubber': draw_rubber(False),
        'offroader_engine': draw_engine(),
        'offroader_gasoline_engine': draw_v8(),
        'offroader_body': draw_body(),
        'offroader_chassis': draw_chassis(),
    }
    for name, img in pictures.items():
        G.save_png(img, G.asset('textures', 'item', name + '.png'))
        G.write_json(G.asset('models', 'item', name + '.json'),
                     {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'mcremix:item/{name}'}})


# ------------------------------------------------------------------------------------------------ the tree tap

def tree_tap():
    copper = (190, 112, 74)
    img = Image.new('RGBA', (16, 16), shade(copper, 1.0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            k = 1.0
            if y in (0, 15) or x in (0, 15):
                k = 0.86
            elif y == 1:
                k = 1.08
            px[x, y] = shade(copper, k)
    # the latex in the spout's channel, and a bead at its lip
    for x in range(6, 10):
        px[x, 7] = (236, 232, 220, 255)
    G.save_png(img, G.asset('textures', 'block', 'tree_tap.png'))
    tex = '#tap'
    G.write_json(G.asset('models', 'block', 'tree_tap.json'), {
        'parent': 'minecraft:block/block',
        'textures': {'tap': 'mcremix:block/tree_tap', 'particle': 'mcremix:block/tree_tap'},
        'elements': [
            # the plate nailed over the cut in the bark
            {'from': [5, 6, 0], 'to': [11, 11, 1],
             'faces': {d: {'texture': tex, 'uv': [0, 0, 6, 5]} for d in ('north', 'south', 'east', 'west', 'up',
                                                                       'down')}},
            # the spout, open on top, sloping out and down to its lip
            {'from': [7, 7, 1], 'to': [9, 9, 6], 'rotation': {'angle': -22.5, 'axis': 'x', 'origin': [8, 9, 1]},
             'faces': {'north': {'texture': tex, 'uv': [6, 6, 8, 8]}, 'south': {'texture': tex, 'uv': [6, 6, 8, 8]},
                       'east': {'texture': tex, 'uv': [1, 2, 6, 4]}, 'west': {'texture': tex, 'uv': [1, 2, 6, 4]},
                       'up': {'texture': tex, 'uv': [6, 2, 10, 7]}, 'down': {'texture': tex, 'uv': [6, 9, 8, 14]}}},
        ],
    })
    G.write_json(G.asset('blockstates', 'tree_tap.json'), {'variants': {
        f'facing={facing}': {'model': 'mcremix:block/tree_tap', **({'y': y} if y else {})}
        for facing, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270))}})
    G.write_json(G.asset('models', 'item', 'tree_tap.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'mcremix:item/tree_tap'}})
    G.save_png(draw_tap(), G.asset('textures', 'item', 'tree_tap.png'))


# ------------------------------------------------------------------------------------------------ ponder

def ponder():
    """
    offroader/build: a bare 7 by 7 plate, the car being an entity the scene makes (CarScenes.build).
    tree_tap/intro: a 5 by 5 plate with a jungle trunk five tall in its middle, topped with leaves that grew there, a
    tree tap on its west side, toward the viewer, already dripping, and a basin under it.
    """
    b = {}
    G.plate(b, 7, 'field')
    G.plant(b, (6, 1, 6), 'minecraft:fern')
    G.plant(b, (6, 1, 5), 'minecraft:grass')
    G.plant(b, (0, 1, 6), 'minecraft:grass')
    G.save_structure('offroader/build', (7, 4, 7), b)

    b = {}
    G.plate(b, 5, 'field')
    for y in range(1, 6):
        b[(2, y, 2)] = ('minecraft:jungle_log', {'axis': 'y'})
    leaves = lambda distance: ('minecraft:jungle_leaves', {'distance': str(distance), 'persistent': 'false',
                                                            'waterlogged': 'false'})
    for x in range(1, 4):
        for z in range(1, 4):
            if (x, z) != (2, 2):
                b[(x, 5, z)] = leaves(1 if x == 2 or z == 2 else 2)
            if x == 2 or z == 2:
                b[(x, 6, z)] = leaves(1 if (x, z) == (2, 2) else 2)
    b[(1, 2, 2)] = ('mcremix:tree_tap', {'facing': 'west'},
                    {'id': ('string', 'mcremix:tree_tap'), 'Living': ('byte', 1)})
    b[(1, 1, 2)] = ('create:basin', {'facing': 'down'})
    G.plant(b, (4, 1, 4), 'minecraft:fern')
    G.plant(b, (3, 1, 4), 'minecraft:grass')
    G.plant(b, (4, 1, 1), 'minecraft:grass')
    G.save_structure('tree_tap/intro', (5, 7, 5), b)


# ------------------------------------------------------------------------------------------------ sounds

def sounds():
    out = G.asset('sounds', 'offroader')
    os.makedirs(out, exist_ok=True)
    for name in ('engine_low', 'engine_high', 'engine_start', 'gasoline_low', 'gasoline_high', 'gasoline_start'):
        shutil.copyfile(os.path.join(SOUNDS, name + '.ogg'), os.path.join(out, name + '.ogg'))
    events = {
        'offroader.engine_low': {'sounds': [{'name': 'mcremix:offroader/engine_low'}],
                                 'subtitle': 'subtitles.mcremix.offroader.engine'},
        'offroader.engine_high': {'sounds': [{'name': 'mcremix:offroader/engine_high'}],
                                  'subtitle': 'subtitles.mcremix.offroader.engine'},
        'offroader.engine_start': {'sounds': [{'name': 'mcremix:offroader/engine_start'}],
                                   'subtitle': 'subtitles.mcremix.offroader.engine_start'},
        # the gasoline V8's (0.54.0)
        'offroader.gasoline_low': {'sounds': [{'name': 'mcremix:offroader/gasoline_low'}],
                                   'subtitle': 'subtitles.mcremix.offroader.engine'},
        'offroader.gasoline_high': {'sounds': [{'name': 'mcremix:offroader/gasoline_high'}],
                                    'subtitle': 'subtitles.mcremix.offroader.engine'},
        'offroader.gasoline_start': {'sounds': [{'name': 'mcremix:offroader/gasoline_start'}],
                                     'subtitle': 'subtitles.mcremix.offroader.engine_start'},
    }
    D.merge_json(G.asset('sounds.json'), lambda obj: obj.update(events))


# ------------------------------------------------------------------------------------------------ data

def data():
    for name in ('car_crash', 'run_over'):
        G.write_json(G.data('mcremix', 'damage_type', name + '.json'),
                     {'message_id': f'mcremix.{name}', 'scaling': 'never', 'exhaustion': 0.1})
    G.write_json(G.data('mcremix', 'loot_tables', 'blocks', 'tree_tap.json'), G.loot_self('tree_tap'))


def recipes():
    plates = lambda metal: {'tag': f'forge:plates/{metal}'}
    ingots = lambda metal: {'tag': f'forge:ingots/{metal}'}
    # a copper spout and the nail that holds it in the bark
    G.recipe('crafting/tree_tap', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [plates('copper'), item('minecraft:iron_nugget')], 'result': item('tree_tap', 2)})
    # latex set with a dash of vinegar, as acid sets it on a plantation
    G.recipe('mixing/raw_rubber', {
        'type': 'create:mixing',
        'ingredients': [fluid('latex', 250), {'fluidTag': 'mcremix:vinegar', 'amount': 25}],
        'results': [item('raw_rubber')]})
    # cured hot with sulfur, as Goodyear did
    G.recipe('mixing/rubber', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('raw_rubber'), item('raw_rubber'), item('raw_rubber'), item('raw_rubber'),
                        {'tag': 'forge:dusts/sulfur'}],
        'results': [item('rubber', 4)]})
    # pressed hot round a steel bead
    G.recipe('compacting/tyre', {
        'type': 'create:compacting', 'heatRequirement': 'heated',
        'ingredients': [item('rubber')] * 6 + [item('steel_nugget'), item('steel_nugget')],
        'results': [item('tyre')]})
    crafted = lambda name, pattern, key: G.recipe(f'mechanical_crafting/{name}', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True, 'key': key, 'pattern': pattern,
        'result': item(name)})
    # a tyre on a steel rim
    crafted('offroader_wheel', [' S ', 'STS', ' S '], {'S': plates('steel'), 'T': item('tyre')})
    # a ladder frame of steel, its axles and the transfer case between them
    crafted('offroader_chassis', ['IIIII', 'S G S', 'IIIII'],
            {'I': ingots('steel'), 'S': item('create:shaft'), 'G': item('create:gearbox')})
    # a diesel engine with a flywheel, a battery to start it and a copper radiator
    crafted('offroader_engine', ['CBC', 'SDS', 'CFC'],
            {'C': plates('copper'), 'B': item('lead_acid_battery'), 'S': plates('steel'), 'D': item('diesel_engine'),
             'F': item('steel_flywheel')})
    # the V8: two gasoline engines for its banks, Create's encased fan for the blower, a battery to start it, in
    # aluminium (0.54.0)
    crafted('offroader_gasoline_engine', ['AFA', 'GBG', 'AAA'],
            {'A': plates('aluminium'), 'F': item('create:encased_fan'), 'G': item('gasoline_engine'),
             'B': item('lead_acid_battery')})
    # the rover: an awning, brass casing for the hood, a windscreen, a cog for it, a copper tank and its stack, and
    # andesite casing between its lamps
    crafted('offroader_body', [' WWW ', 'BGKTP', 'LAAAL'],
            {'W': {'tag': 'minecraft:wool'}, 'B': item('create:brass_casing'), 'G': item('minecraft:glass_pane'),
             'K': item('create:cogwheel'), 'T': item('create:fluid_tank'), 'P': item('create:fluid_pipe'),
             'L': item('minecraft:redstone_lamp'), 'A': item('create:andesite_casing')})


def tags():
    D.add_tag('mcremix', 'blocks', 'latex_logs', ['minecraft:jungle_log', 'minecraft:jungle_wood'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['mcremix:tree_tap'])
    D.add_tag('forge', 'items', 'rubber', ['mcremix:rubber'])


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'entity.mcremix.offroader': 'Off-Roader',
        'item.mcremix.offroader_chassis': 'Off-Roader Chassis',
        'item.mcremix.offroader_chassis.tooltip.summary': (
            'The frame an _off-roader_ is built on. Set it down where there\'s room, then fit _four wheels_, an '
            '_engine_ (diesel or V8), a _body_ and up to _four of Create\'s seats_ by hand. A _wrench_ takes parts '
            'back off.'),
        'item.mcremix.offroader_chassis.tooltip.condition1': 'Driving',
        'item.mcremix.offroader_chassis.tooltip.behaviour1': (
            '_W_ and _S_ drive and brake, _A_ and _D_ steer, _Space_ is the handbrake. Sneak to get out, or sneak '
            'and use it to open the _boot_.'),
        'item.mcremix.offroader_engine': 'Off-Roader Diesel Engine',
        'item.mcremix.offroader_engine.tooltip.summary': (
            'Goes on a _chassis_ before its body does. Runs on _diesel_ or _kerosene_, poured into the car from a '
            'bucket or tank: _2,000 mB_ fills it. Pulls hard and goes far on a tank.'),
        'item.mcremix.offroader_gasoline_engine': 'Off-Roader V8',
        'item.mcremix.offroader_gasoline_engine.tooltip.summary': (
            'A supercharged _gasoline_ V8: its _blower_ sticks up through the hood. Quicker than the diesel and '
            'faster flat out, about _160 km/h_, but _thirstier_. Runs on _gasoline_ or _naphtha_, which gives three '
            'quarters of its power.'),
        'item.mcremix.offroader_wheel': 'Off-Roader Wheel',
        'item.mcremix.offroader_wheel.tooltip.summary': (
            'A _tyre two blocks tall_ on a steel rim: big enough to roll up a block without a bump. A chassis takes '
            '_four_, each on its own spring.'),
        'item.mcremix.offroader_body': 'Off-Roader Body',
        'item.mcremix.offroader_body.tooltip.summary': (
            '_Andesite casing_ round a plank deck under a striped _awning_. Covers the engine, takes up to _four '
            'seats_ and hides an _18-slot boot_. _Dye_ colours the awning, or lay a _banner_ over it.'),
        'item.mcremix.raw_rubber': 'Raw Rubber',
        'item.mcremix.raw_rubber.tooltip.summary': (
            'Latex set with a dash of _vinegar_. Still soft and sticky: cure it hot with _sulfur_.'),
        'item.mcremix.rubber': 'Rubber',
        'item.mcremix.rubber.tooltip.summary': 'Cured with sulfur: tough, springy and fit for a _tyre_.',
        'item.mcremix.tyre': 'Tyre',
        'item.mcremix.tyre.tooltip.summary': 'Rubber pressed hot round a _steel bead_.',
        'block.mcremix.tree_tap': 'Tree Tap',
        'block.mcremix.tree_tap.tooltip.summary': (
            'Goes into the side of a _jungle log_. While its tree is _alive_, with its own leaves still on top, '
            '_latex_ drips out at _1 mB a second_ into a basin or tank under it.'),
        'mcremix.jei.info.latex': (
            'Drips from a Tree Tap in a living jungle tree, a mB a second, into a basin or tank under it. Vinegar '
            'sets it into raw rubber.'),
        'mcremix.offroader.no_seat': 'No free seat',
        'mcremix.offroader.no_body': 'Fit a body first',
        'mcremix.offroader.body_in_way': 'Take the body off to get at the engine',
        'mcremix.offroader.tank_full': 'The tank is full',
        'mcremix.offroader.fuel': 'Fuel: %s / %s mB',
        'mcremix.offroader.boot': 'Off-Roader Boot',
        'mcremix.offroader.no_room': 'Not enough room for the whole car here',
        'mcremix.offroader.no_engine': 'It has no engine',
        'mcremix.offroader.no_wheels': 'It\'s missing a wheel',
        'mcremix.offroader.no_fuel': 'The tank is empty: pour in diesel or kerosene',
        # the V8 (0.54.0): the tank holds one engine's fuels
        'mcremix.offroader.no_fuel_gasoline': 'The tank is empty: pour in gasoline or naphtha',
        'mcremix.offroader.wrong_fuel.diesel': 'Its diesel engine runs on diesel or kerosene',
        'mcremix.offroader.wrong_fuel.gasoline': 'Its V8 runs on gasoline or naphtha',
        'mcremix.offroader.fuel_let_out': 'Let %s mB of %s out of the tank: this engine doesn\'t run on it',
        'mcremix.offroader.fuel.diesel': 'diesel',
        'mcremix.offroader.fuel.gasoline': 'gasoline',
        'mcremix.offroader.dial.speed': '%s km/h',
        'mcremix.offroader.dial.gear': 'Gear %s',
        'mcremix.offroader.dial.fuel': 'Fuel',
        'mcremix.offroader.dial.empty': 'Out of fuel',
        'subtitles.mcremix.offroader.engine': 'Engine runs',
        'subtitles.mcremix.offroader.engine_start': 'Engine starts',
        'death.attack.mcremix.car_crash': '%1$s crashed',
        'death.attack.mcremix.car_crash.player': '%1$s crashed while fighting %2$s',
        'death.attack.mcremix.run_over': '%1$s was run over by %2$s',
        'death.attack.mcremix.run_over.item': '%1$s was run over by %2$s using %3$s',
        'stat.mcremix.offroader_one_cm': 'Distance by Off-Roader',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
