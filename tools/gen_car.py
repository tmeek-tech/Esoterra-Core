"""
The off-roader (0.48.0, Taran's ask of 2026-11-29, "Can you add cars with realistic physics? They should look like
Jeeps and have big wheels and high suspension"). gen_assets.py calls run() last, passing itself; this file adds to
the lang and tag files written before it and owns the files of the car, its parts and the rubber its tyres are made of.

The car is built where it stands (OffRoader.java): a chassis set down, then four wheels, an engine, a body and up to
four of Create's seats fitted by hand. Since 0.52.0 the body comes in four looks, each its own item: the plain
Off-Roader Body, and the Racer, Expedition and Rover Bodies, each made from any body and a few extras. gen_car_model.py draws it; gen_car_sounds.py made its engine sounds, copied in
here. Its tyres are natural rubber: latex tapped from living jungle trees, set with vinegar, cured hot with sulfur
and pressed round a steel bead.
"""
import math
import os
import shutil

from PIL import Image

import gen_car_model
import gen_decor as D

G = None  # gen_assets, set by run()
SOUNDS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'offroader')
PARTS = ['offroader_chassis', 'offroader_engine', 'offroader_wheel', 'offroader_body']
# the other looks' bodies, as OffRoader.STYLES has them after the plain one
LOOKS = ['offroader_racer_body', 'offroader_expedition_body', 'offroader_rover_body']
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


def draw_body():
    """The body side on, in the yellow it comes in: the tub, the hood, the windscreen and the roll cage."""
    img = canvas()
    px = img.load()
    paint, tube, glass = (232, 176, 48), (76, 78, 82), (188, 210, 218)
    for y in range(8, 13):
        for x in range(1, 15):
            # the arches over the wheels
            if y >= 11 and (3 <= x <= 5 or 10 <= x <= 12):
                continue
            px[x, y] = shade(paint, 1.1 if y == 8 else 0.88 if y == 12 else 1.0)
    for y in range(3, 8):
        px[4, y] = shade(paint, 0.96)
        if y >= 4:
            px[3, y] = shade(glass, 1.0)
    for x in range(4, 14):
        px[x, 3] = shade(tube, 1.0)
    for y in range(4, 8):
        px[13, y] = shade(tube, 1.0)
        px[9, y] = shade(tube, 0.92)
    px[1, 9] = shade((240, 238, 224), 1.0)
    px[14, 9] = shade((206, 60, 50), 1.0)
    return img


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


TUBE, GLASS, LAMP, TAIL = (76, 78, 82), (188, 210, 218), (240, 238, 224), (206, 60, 50)


def draw_racer_body():
    """The racer side on, in the orange it comes in: a low nose, a raked windscreen, the cage under a roof with a light
    bar and a wing, and its number on the door."""
    orange = (238, 122, 32)
    return draw_grid([
        '................',
        '................',
        '................',
        '.......lll..WWWW',
        '.......RRRRRRt..',
        '......g..T..T...',
        '.....g...T..T...',
        '....g....T..T...',
        '..NNNNOOOOOOOOO.',
        'hNOOOOOOssOOOOOr',
        'OOOOOOOOsxOOOOOO',
        'OOO...OOOOOO...O',
        'ddd...dddddd...d',
    ], {'O': (orange, 1.0), 'N': (orange, 1.12), 'R': (orange, 1.1), 'W': (orange, 1.06), 'd': (orange, 0.84),
        'g': (GLASS, 1.0), 'T': (TUBE, 1.0), 't': (TUBE, 0.9), 'l': (LAMP, 0.96), 's': (LAMP, 1.0),
        'x': (LAMP, 0.8), 'h': (LAMP, 1.0), 'r': (TAIL, 1.0)})


def draw_expedition_body():
    """The expedition truck side on, in the green it comes in: a glass cab under a cream roof, a crate and a jerry
    can on its rack, a snorkel up the windscreen's side and a bull bar."""
    green, cream = (70, 160, 68), (236, 230, 214)
    return draw_grid([
        '................',
        '.......cc...kk..',
        '.....RRRRRRRRRRR',
        '....SCCCCCCCCCCC',
        '....SGggGgggGggG',
        '....SGggGgggGggG',
        '....SGGGGGGGGGGG',
        '....SGGGGGGGGGGG',
        'BNNNNGGGGGGGGGGG',
        'BhGGGGGGGGGGGGGr',
        'BGGGGGGGGGGGGGGG',
        'BGG...GGGGG...GG',
        '.dd...ddddd...dd',
    ], {'G': (green, 1.0), 'N': (green, 1.12), 'd': (green, 0.84), 'C': (cream, 1.0), 'R': (TUBE, 1.0),
        'g': (GLASS, 1.0), 'S': (TUBE, 0.9), 'B': (TUBE, 1.0), 'c': ((164, 124, 80), 1.0),
        'k': ((110, 124, 76), 1.0), 'h': (LAMP, 1.0), 'r': (TAIL, 1.0)})


def draw_rover_body():
    """The rover side on: a brass hood with a cog on it, andesite casing round a plank deck, a copper tank behind the
    seats, its stack, and the striped awning on brass poles, red as it comes."""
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
        'offroader_body': draw_body(),
        'offroader_racer_body': draw_racer_body(),
        'offroader_expedition_body': draw_expedition_body(),
        'offroader_rover_body': draw_rover_body(),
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
    for name in ('engine_low', 'engine_high', 'engine_start'):
        shutil.copyfile(os.path.join(SOUNDS, name + '.ogg'), os.path.join(out, name + '.ogg'))
    events = {
        'offroader.engine_low': {'sounds': [{'name': 'mcremix:offroader/engine_low'}],
                                 'subtitle': 'subtitles.mcremix.offroader.engine'},
        'offroader.engine_high': {'sounds': [{'name': 'mcremix:offroader/engine_high'}],
                                  'subtitle': 'subtitles.mcremix.offroader.engine'},
        'offroader.engine_start': {'sounds': [{'name': 'mcremix:offroader/engine_start'}],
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
    # steel panels, a windscreen, lamps and a roll cage
    crafted('offroader_body', ['I G I', 'SSSSS', 'LSSSL'],
            {'I': ingots('steel'), 'G': item('minecraft:glass_pane'), 'S': plates('steel'),
             'L': item('minecraft:redstone_lamp')})
    # the other looks: any body, in whatever look, and the extras that make the new one
    body = {'tag': 'mcremix:offroader_bodies'}
    kit = lambda name, pattern, key: G.recipe(f'crafting/{name}', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': {'O': body, **key},
        'result': item(name)})
    # a wing and a light bar on top, a cage, a raked windscreen and white stripes
    kit('offroader_racer_body', ['SLS', 'BOB', 'GWG'],
        {'S': plates('steel'), 'L': item('minecraft:redstone_lamp'), 'B': item('minecraft:iron_bars'),
         'G': item('minecraft:glass_pane'), 'W': {'tag': 'forge:dyes/white'}})
    # a roof rack with a chest of gear, glass all round, a snorkel, a ladder and a bull bar
    kit('offroader_expedition_body', ['BCB', 'GOG', 'PLI'],
        {'B': item('minecraft:iron_bars'), 'C': {'tag': 'forge:chests/wooden'}, 'G': item('minecraft:glass_pane'),
         'P': item('create:fluid_pipe'), 'L': item('minecraft:ladder'), 'I': ingots('steel')})
    # an awning, brass and andesite casing, a cog for the hood, a copper tank and its stack
    kit('offroader_rover_body', ['WWW', 'BOA', 'KTP'],
        {'W': item('minecraft:white_wool'), 'B': item('create:brass_casing'), 'A': item('create:andesite_casing'),
         'K': item('create:cogwheel'), 'T': item('create:fluid_tank'), 'P': item('create:fluid_pipe')})


def tags():
    D.add_tag('mcremix', 'blocks', 'latex_logs', ['minecraft:jungle_log', 'minecraft:jungle_wood'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['mcremix:tree_tap'])
    D.add_tag('forge', 'items', 'rubber', ['mcremix:rubber'])
    D.add_tag('mcremix', 'items', 'offroader_bodies', ['mcremix:offroader_body'] + [f'mcremix:{b}' for b in LOOKS])


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'entity.mcremix.offroader': 'Off-Roader',
        'item.mcremix.offroader_chassis': 'Off-Roader Chassis',
        'item.mcremix.offroader_chassis.tooltip.summary': (
            'The frame an _off-roader_ is built on. Set it down where there\'s room, then fit _four wheels_, an '
            '_engine_, a _body_ and up to _four of Create\'s seats_ by hand. A _wrench_ takes parts back off.'),
        'item.mcremix.offroader_chassis.tooltip.condition1': 'Driving',
        'item.mcremix.offroader_chassis.tooltip.behaviour1': (
            '_W_ and _S_ drive and brake, _A_ and _D_ steer, _Space_ is the handbrake. Sneak to get out, or sneak '
            'and use it to open the _boot_.'),
        'item.mcremix.offroader_engine': 'Off-Roader Engine',
        'item.mcremix.offroader_engine.tooltip.summary': (
            'Goes on a _chassis_ before its body does. Runs on _diesel_ or _kerosene_, poured into the car from a '
            'bucket or tank: _2,000 mB_ fills it.'),
        'item.mcremix.offroader_wheel': 'Off-Roader Wheel',
        'item.mcremix.offroader_wheel.tooltip.summary': (
            'A _tyre two blocks tall_ on a steel rim: big enough to roll up a block without a bump. A chassis takes '
            '_four_, each on its own spring.'),
        'item.mcremix.offroader_body': 'Off-Roader Body',
        'item.mcremix.offroader_body.tooltip.summary': (
            'Covers the engine and takes up to _four seats_. _Dye_ paints it, and it hides an _18-slot boot_. '
            'Crafted with a few extras, any body becomes a _Racer_, _Expedition_ or _Rover Body_.'),
        'item.mcremix.offroader_racer_body': 'Racer Body',
        'item.mcremix.offroader_racer_body.tooltip.summary': (
            'A striped nose, a _raked windscreen_, a roof with a _light bar_ and a _wing_. Fits like any body, '
            'seats, boot and all; it comes _orange_.'),
        'item.mcremix.offroader_expedition_body': 'Expedition Body',
        'item.mcremix.offroader_expedition_body.tooltip.summary': (
            'A _glass cab_ under a loaded _roof rack_, with a snorkel, a bull bar and a ladder. Fits like any body, '
            'seats, boot and all; it comes _green_.'),
        'item.mcremix.offroader_rover_body': 'Rover Body',
        'item.mcremix.offroader_rover_body.tooltip.summary': (
            '_Brass and andesite_ casing round a plank deck, under a striped _awning_. Fits like any body, seats, '
            'boot and all; _dye_ colours the awning.'),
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
