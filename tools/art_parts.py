"""
The pictures of Core's small parts and the items made on the way to them (hand_drawn.py), until then painted by
functions that picked every pixel's shade at random (VISUAL_STYLE.md, "What most needs redoing", #3): the saw blades and
drill bits a Mechanical Saw and Drill are fitted with, the polyethylene bushing, the beta-alumina tube before and after
firing, the carbon electrode before and after baking, the two batteries on the assembly line, and the bent length of
PVC pipe. (Titanium's, zirconium's and hafnium's sponges went to gen_chem_items' granules, with the other sponges.)

The blades and bits are one drawing each, recoloured for their four materials, as the guide's rule 8 has families:
  - a saw blade is a disc lit from the upper left round an iron flange, a pixel of glint on its lit side. Iron and
    gold have hooked teeth that lean the way it turns, gold a polished band inside them; stone is knapped to uneven
    teeth, scarred where flakes came off; diamond is a steel disc with diamond segments set in its rim and a slot
    between each. The block strips are the same blade as the top half of a disc on the texture's bottom edge (rows 8
    to 15, which Create's blade models show), turned a third of a tooth a frame for nine frames, so their three-tooth
    repeat loops.
  - drill bits are a cone pointing up and right like a tool, its flutes winding round it in shadow with a lit lip,
    on the iron shank it is set on.
The rest are drawn as grids: each lit along its upper left and outlined in its own colour darkened, lighter on the top
and left than on the bottom and right (VISUAL_STYLE.md, items).
"""
import math

from PIL import Image

import hand_drawn as H
from hand_drawn import rows_of, texture

NAMES = []


def part(name, fn):
    """Registers an item or block picture of this file (not tiling, as items are not)."""
    NAMES.append(name)
    texture(name, fn, wrap=False)


def outlined(rows, lit='p', shade='o'):
    """rows with every empty pixel beside the shape (4-neighbours) made outline: lit where the shape lies to its right
    or below (the top and left of the shape), shade where it lies only to its left or above."""
    h, w = len(rows), len(rows[0])

    def drawn(x, y):
        return 0 <= x < w and 0 <= y < h and rows[y][x] != '.'
    out = [list(r) for r in rows]
    for y in range(h):
        for x in range(w):
            if rows[y][x] != '.':
                continue
            if drawn(x + 1, y) or drawn(x, y + 1):
                out[y][x] = lit
            elif drawn(x - 1, y) or drawn(x, y - 1):
                out[y][x] = shade
    return [''.join(r) for r in out]


# ------------------------------------------------------------------------------------------------ the saw blades

# The strip's blade: its centre (the middle of the texture's bottom edge) and radii in pixels, its arbor hole (out of
# sight), the iron flange round it, the disc and the teeth's tips
STRIP = {'centre': (8.0, 16.0), 'hole': 0.0, 'hub': 2.6, 'body': 5.0, 'tip': 7.35}
BLADE_REPEAT, BLADE_FRAMES = 3, 9
BLADES = {
    'stone': {'teeth': 18, 'edge': 'chipped'},
    'iron': {'teeth': 16, 'edge': 'hooked'},
    'gold': {'teeth': 18, 'edge': 'hooked', 'band': True},
    'diamond': {'teeth': 15, 'edge': 'segmented'},
}


def blade_part(kind, size, x, y, turn, teeth):
    """What a blade is at a point: None outside it, else (part, how lit, where along the tooth)."""
    edge = BLADES[kind]['edge']
    cx, cy = size['centre']
    dx, dy = x - cx, y - cy
    r = math.hypot(dx, dy)
    if r > size['tip'] + .3:
        return None
    a = (math.atan2(-dy, dx) + turn) * teeth / (2 * math.pi)
    u, k = a % 1.0, int(math.floor(a)) % BLADE_REPEAT
    body, tip = size['body'], size['tip']
    if edge == 'hooked':
        reach = body - .2 + (tip - body + .2) * min(1.0, u * 1.25)
    elif edge == 'chipped':
        reach = body - .2 + (tip - body + .2) * (.55, 1.0, .78)[k] * (1 - abs(u - .5) * 2) ** .6
    else:
        reach = tip if u > .2 else body - .9
    if r > reach:
        return None
    lit = -(dx + dy) / (math.sqrt(2) * max(r, .01)) * min(1.0, r / 2)   # 1 on the upper left, -1 lower right
    if r < size['hole']:
        return 'hole', lit, u
    if r < size['hub']:
        return 'hub', lit, u
    if r > body - .3 and (edge != 'segmented' or u > .2):
        return 'tooth', lit, u
    return 'body', lit, u, r


def blade_rows(kind, size, turn, teeth, rows=range(16)):
    """A blade as letters: hole v; flange K (lit) k; disc h (lit) l m (shade), gold's band b; teeth T (lit) t;
    diamond segments G g; a glint H on the disc's lit side; then outlined p (lit) o."""
    spec = BLADES[kind]
    grid = [['.'] * 16 for _ in range(16)]
    ss = 4
    for py in rows:
        for px in range(16):
            hits = [p for sy in range(ss) for sx in range(ss)
                    if (p := blade_part(kind, size, px + (sx + .5) / ss, py + (sy + .5) / ss, turn, teeth))]
            if len(hits) * 2 < ss * ss:
                continue
            kinds = [h[0] for h in hits]
            what = max(('hole', 'hub', 'tooth', 'body'), key=kinds.count)
            ps = [h for h in hits if h[0] == what]
            lit = sum(h[1] for h in ps) / len(ps)
            if what == 'hole':
                ch = 'v'
            elif what == 'hub':
                ch = 'K' if lit > 0 else 'k'
            elif what == 'tooth':
                if spec['edge'] == 'segmented':
                    ch = 'G' if lit > .2 else 'g'
                else:
                    ch = 'T' if lit > -.2 else 't'
            else:
                r = sum(h[3] for h in ps) / len(ps)
                if spec.get('band') and size['body'] - 1.6 < r < size['body'] - .5:
                    ch = 'b' if lit > -.3 else 'h'
                else:
                    ch = 'h' if lit > .35 else 'm' if lit < -.4 else 'l'
            grid[py][px] = ch
    return outlined([''.join(r) for r in grid])


def _round(r, c=8.0):
    return {(x, y) for y in range(16) for x in range(16) if (x + .5 - c) ** 2 + (y + .5 - c) ** 2 <= r * r}


def _quarters(points):
    """points and their copies turned a quarter, a half and three quarters round the texture's middle."""
    out = set()
    for x, y in points:
        for _ in range(4):
            out.add((x, y))
            x, y = 15 - y, x
    return out


# The icon's teeth, three a quarter, each turned the way the blade runs (clockwise): a tooth's tip is at its leading
# end, as a rip saw's hooks are. Stone's are knapped to three sizes; diamond's rim is a ring of segments, a slot
# between each
HOOKED = _quarters([(9, 2), (10, 2), (10, 1), (12, 3), (12, 4), (13, 4), (13, 6), (13, 7), (14, 7)])
CHIPPED = _quarters([(9, 2), (10, 2), (10, 1), (12, 4), (13, 6), (13, 7)])


def _segments(n=8, inner=4.3, outer=6.4, slot=.4):
    """Diamond's rim: n segments in a ring, a slot cut down to the disc between each (a share slot of each)."""
    rim, cut = set(), set()
    for y in range(16):
        for x in range(16):
            dx, dy = x + .5 - 8, y + .5 - 8
            r = math.hypot(dx, dy)
            u = (math.atan2(-dy, dx) / (2 * math.pi) * n + .1) % 1.0
            if inner < r <= outer:
                (cut if u < slot and r > 4.7 else rim).add((x, y))
    return rim, cut


SEGMENTS, SLOTS = _segments()
DISC = _round(5.2)


def blade_icon(kind):
    """The whole blade, face on: hole v, the iron flange K k round it, the disc h l m lit from the upper left (gold's
    polished band b), teeth T t, a glint H; outlined p o."""
    edge = BLADES[kind]['edge']
    teeth = {'hooked': HOOKED - DISC, 'chipped': CHIPPED - DISC, 'segmented': SEGMENTS}[edge]
    grid = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            dx, dy = x + .5 - 8, y + .5 - 8
            r = math.hypot(dx, dy)
            lit = -(dx + dy) / (math.sqrt(2) * 5.2)
            if (x, y) in teeth:
                if edge == 'segmented':
                    grid[y][x] = 'G' if lit > .35 else 'q' if lit < -.45 else 'g'
                else:
                    grid[y][x] = 'T' if lit > -.3 else 't'
            elif (x, y) not in DISC or (edge == 'segmented' and (x, y) in SLOTS):
                continue
            elif r < 1.2:
                grid[y][x] = 'v'
            elif r < 2.3:
                grid[y][x] = 'K' if lit > 0 else 'k'
            elif BLADES[kind].get('band') and 3.4 < r < 4.4:
                grid[y][x] = 'b' if lit > -.45 else 'h'
            else:
                grid[y][x] = 'h' if lit > .3 else 'm' if lit < -.35 else 'l'
    grid[4][5] = 'H'
    if edge == 'chipped':
        # three scars where flakes came off, each lit along its lower right as a hollow is
        for x, y in ((10, 4), (3, 9), (8, 10)):
            grid[y][x], grid[y + 1][x + 1] = 'm', 'h'
    return outlined([''.join(r) for r in grid])


def blade_strip_frame(kind, k):
    teeth = BLADES[kind]['teeth']
    return blade_rows(kind, STRIP, -k / BLADE_FRAMES * BLADE_REPEAT * 2 * math.pi / teeth, teeth, range(7, 16))


# each material's colours: the disc, its teeth or segments, the iron flange and hole, the outline
IRON_HUB = {'K': '#9A9A9E', 'k': '#727276', 'v': '#3E3E42'}
BLADE_COLOURS = {
    'stone': dict(IRON_HUB, h='#A2A09C', l='#8A8885', m='#73716E', T='#BDBAB4', t='#9C9995', H='#D2CFC8',
                  p='#3C3B39', o='#2F2E2C'),
    'iron': dict(IRON_HUB, h='#D4D4D4', l='#B8B8B8', m='#9C9C9E', T='#EDEDED', t='#C8C8C8', H='#FAFAFA',
                 p='#4E4E4F', o='#3D3D3E'),
    'gold': dict(IRON_HUB, h='#F6D64A', l='#E3B52A', m='#C78E1C', b='#FFEF8A', T='#FFF0A0', t='#F2CE4A',
                 H='#FFFCD6', p='#6E4C08', o='#5A3A04'),
    'diamond': dict(IRON_HUB, h='#A6ACB4', l='#8A9098', m='#6E747C', G='#A6F8EE', g='#4ADBCB', q='#2BAFA2',
                    H='#D4D9DE', p='#3A3E44', o='#2C3036'),
}


def blade_strip(kind):
    """The turning blade, BLADE_FRAMES frames stacked for its .mcmeta animation."""
    img = Image.new('RGBA', (16, 16 * BLADE_FRAMES), (0, 0, 0, 0))
    for k in range(BLADE_FRAMES):
        img.paste(H.draw(blade_strip_frame(kind, k), BLADE_COLOURS[kind]), (0, 16 * k))
    return img


def blade_name(kind):
    return ('golden' if kind == 'gold' else kind) + '_saw_blade'


for _kind in ('stone', 'iron', 'gold', 'diamond'):
    part(f'item/{blade_name(_kind)}', lambda k=_kind: H.draw(blade_icon(k), BLADE_COLOURS[k]))
for _kind in ('stone', 'gold', 'diamond'):
    part(f'block/{blade_name(_kind)}', lambda k=_kind: blade_strip(k))
    part(f'block/{blade_name(_kind)}_static', lambda k=_kind: H.draw(blade_strip_frame(k, 0), BLADE_COLOURS[k]))


# ------------------------------------------------------------------------------------------------ the drill bits

def bits_rows():
    """Drill bits as letters: a cone pointing up and right like a tool, along the texture's diagonal, its flutes f
    winding round it with the lit lip T of each cutting edge, its lands lit h, plain l and turned away m; the iron
    shank K k j it is set on; outlined p o, a glint H near the tip. Along the diagonal a
    pixel is x - y from the middle, across it x + y - 15 (its upper left side negative)."""
    grid = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            along, across = x - y, x + y - 15
            if -5 <= along <= 13 and abs(across) <= (13 - along) * 6 / 18 + .3:
                # a flute every four pixels along, a step further on round the far side, as a helix runs
                spiral = (along - (across > 1) - (across > 3)) % 4
                if spiral == 0:
                    ch = 'f'
                elif spiral == 1:
                    ch = 'T' if across <= 0 else 'l'
                else:
                    ch = 'h' if across < -1 else 'm' if across > 1 else 'l'
            elif -11 <= along < -5 and abs(across) <= (1 if along < -6 else 2):
                ch = 'K' if across < 0 else 'j' if across > 0 else 'k'
            else:
                continue
            grid[y][x] = ch
    grid[4][10] = 'H'
    return outlined([''.join(r) for r in grid])


BITS_COLOURS = {
    'stone': {'h': '#A8A5A0', 'l': '#8E8B86', 'm': '#76736F', 'f': '#5A5855', 'T': '#C2BFB8', 'H': '#DAD7D0',
              'p': '#3E3D3B', 'o': '#312F2D'},
    'iron': {'h': '#D8D8D8', 'l': '#BCBCBC', 'm': '#A0A0A2', 'f': '#7A7A7E', 'T': '#F0F0F0', 'H': '#FCFCFC',
             'p': '#505051', 'o': '#3E3E3F'},
    'gold': {'h': '#F6D64A', 'l': '#E3B52A', 'm': '#C78E1C', 'f': '#A26C12', 'T': '#FFF0A0', 'H': '#FFFCD6',
             'p': '#6E4C08', 'o': '#5A3A04'},
    'diamond': {'h': '#7AF0E0', 'l': '#4ADBCB', 'm': '#2BAFA2', 'f': '#1E857E', 'T': '#B4FBF2', 'H': '#E6FFFB',
                'p': '#0F5550', 'o': '#0A4540'},
}
for _kind, _palette in BITS_COLOURS.items():
    part(f'item/{"golden" if _kind == "gold" else _kind}_drill_bits',
         lambda p=_palette: H.draw(bits_rows(), dict(p, K='#9A9A9E', k='#7C7C80', j='#626266')))


# ------------------------------------------------------------------------------------------------ tubes and electrodes

# A beta-alumina tube lying corner to corner: closed and rounded at its upper end, open at its lower one, where the
# lit rim b of its mouth rings the dark bore d. Lit along its upper left (H h), plain (l) and turned away (m), outlined
# p o; pressed and unfired it is chalky grey, a few coarser grains g in its face
TUBE = rows_of('''
    ................
    ...........ppp..
    ..........pHhho.
    .........phhllo.
    ........phhllmo.
    .......phhllmo..
    ......phhllmo...
    .....phhllmo....
    ....phhllmo.....
    ...phhllmo......
    ..pbhllmo.......
    .pbddlmo........
    .pbddmo.........
    .pbddo..........
    ..pbo...........
    ...o............
''')
UNFIRED_TUBE = H.swap(TUBE, {'H': 'h'})
for _x, _y in ((10, 4), (12, 4), (6, 7), (10, 7), (6, 9)):
    UNFIRED_TUBE[_y] = UNFIRED_TUBE[_y][:_x] + 'g' + UNFIRED_TUBE[_y][_x + 1:]
part('item/beta_alumina_tube', lambda: H.draw(TUBE, {
    'H': '#FFFDF4', 'h': '#F0E8D2', 'l': '#DDD3B8', 'm': '#C2B696', 'b': '#E8E0C8', 'd': '#7A705C', 'p': '#6A6352',
    'o': '#555040'}))
part('item/unfired_beta_alumina_tube', lambda: H.draw(UNFIRED_TUBE, {
    'h': '#D2D0C8', 'l': '#BCBAB2', 'm': '#A4A29A', 'g': '#8E8C84', 'b': '#C8C6BE', 'd': '#6A6862', 'p': '#5A5852',
    'o': '#4A4844'}))

# A Carbon Electrode: a thick rod of graphite lying corner to corner, its lower end e lit, a steel stub S s at its
# upper end to hang it by (c the shoulder it comes out of). Graphite is a dark grey with a soft sheen, never black.
# Unbaked, the green electrode is the brown-black paste of coke and pitch it is pressed from, coarse grains g in it,
# and has no stub yet
ELECTRODE = rows_of('''
    ..............p.
    .............pSo
    ............pSso
    ...........pSso.
    .........pppSo..
    ........pHhhcpo.
    .......phhllmmo.
    ......phhllmmo..
    .....phhllmmo...
    ....phhllmmo....
    ...phhllmmo.....
    ..phhllmmo......
    .phhllmmo.......
    .peellmo........
    .peeemo.........
    ..ooo...........
''')
UNBAKED_ELECTRODE = rows_of('''
    ................
    ................
    ................
    ................
    .........pppo...
    ........phhhcpo.
    .......phglmmo..
    ......phhllmmo..
    .....phhlgmmo...
    ....pghllmmo....
    ...phhllmgo.....
    ..phhglmmo......
    .phhllmmo.......
    .peellmo........
    .peeemo.........
    ..ooo...........
''')
part('item/carbon_electrode', lambda: H.draw(ELECTRODE, {
    'H': '#9A9CA4', 'h': '#6E7078', 'l': '#585A62', 'm': '#46484F', 'c': '#3C3E44', 'e': '#62646C', 'S': '#C8C8CC',
    's': '#8A8A90', 'p': '#2E2F34', 'o': '#26272B'}))
part('item/unbaked_carbon_electrode', lambda: H.draw(UNBAKED_ELECTRODE, {
    'h': '#584C3E', 'l': '#4A4034', 'm': '#3E362C', 'c': '#342E26', 'e': '#52473A', 'g': '#7A6A56', 'p': '#2C2620',
    'o': '#26211C'}))

# ------------------------------------------------------------------------------------------------ the plastics

# A polyethylene bushing: a short thick sleeve seen from above and in front, its top T, the far wall i of its hole and
# the shadow d down it, its side lit h (a waxy sheen H along it), plain l and turned away m; outlined p o
BUSHING = rows_of('''
    ................
    ................
    .....pppppp.....
    ...ppTTTTTTpp...
    ..pTTTiiiiTTTo..
    .pTTTiddddiTTTo.
    .pTTTTddddTTTTo.
    .phTTTTTTTTTTmo.
    .phHhhlllllmmmo.
    .phHhhlllllmmmo.
    .phHhhlllllmmmo.
    .phHhhlllllmmmo.
    ..pHhhlllllmmo..
    ...ooooooooooo..
    ................
    ................
''')
part('item/polyethylene_bushing', lambda: H.draw(BUSHING, {
    'T': '#EEF4F0', 'H': '#F8FBF9', 'h': '#DCE4E0', 'l': '#C6D0CC', 'm': '#AEB9B5', 'i': '#9EA9A5', 'd': '#7A8582',
    'p': '#56605D', 'o': '#4A5350'}))

# A length of white PVC pipe bent through a right angle, a collar at each end (c C k, lit along the side the light
# falls on); the pipe lit h, plain l and turned away m
PVC_PIPE = rows_of('''
    ................
    ........ppppp...
    .......pcCCCko..
    .......pcCCCko..
    .......poooooo..
    ........phlmo...
    ........phlmo...
    ........phlmo...
    .pppp...phlmo...
    pccccpppphlmo...
    pCCCChhhhhlmo...
    pCCCClllllmmo...
    pkkkkmmmmmmo....
    pkkkkooooooo....
    .oooo...........
    ................
''')
part('item/pvc_pipe', lambda: H.draw(PVC_PIPE, {
    'c': '#F4F4F2', 'C': '#DCDDDC', 'k': '#BEC0C2', 'h': '#FAFAF8', 'l': '#E4E5E4', 'm': '#C6C8CA', 'p': '#5E6064',
    'o': '#4C4E52'}))

# ------------------------------------------------------------------------------------------------ the batteries

# A battery's casing on the assembly line, seen from above its front: the rim R of its open top, its inner walls r and
# what stands in it; its front lit c down its left edge, plain b, in shade k down its right and along its foot, the
# ribs the battery will have (lit L, the shadow under each l). The lead-acid battery's is hard rubber, lead plates P
# standing in acid a; the sodium-sulfur battery's dark steel, sulfur S s round the white beta-alumina tube h H standing
# up out of it (m its shadow), its ribs sulfur yellow Y y
LEAD_ACID = rows_of('''
    ................
    ................
    ................
    ..pppppppppppp..
    ..pRRRRRRRRRRo..
    ..prPaPaPaParo..
    ..prPaPaPaParo..
    ..pcbbbbbbbbko..
    ..pcbbLLLLbbko..
    ..pcbbllllbbko..
    ..pcbbLLLLbbko..
    ..pcbbllllbbko..
    ..pcbbLLLLbbko..
    ..pcbbllllbbko..
    ..pckkkkkkkkko..
    ...oooooooooo...
''')
SODIUM_SULFUR = rows_of('''
    ................
    ................
    .......pp.......
    ..ppppphHppppp..
    ..pRRRRhHRRRRo..
    ..prSSShHsSsro..
    ..prsSSmmsssro..
    ..pcbbbbbbbbko..
    ..pcbbYYYYbbko..
    ..pcbbyyyybbko..
    ..pcbbYYYYbbko..
    ..pcbbyyyybbko..
    ..pcbbYYYYbbko..
    ..pcbbyyyybbko..
    ..pckkkkkkkkko..
    ...oooooooooo...
''')
part('item/incomplete_lead_acid_battery', lambda: H.draw(LEAD_ACID, {
    'R': '#857A72', 'r': '#433D3A', 'c': '#6E655F', 'b': '#57504B', 'k': '#463F3B', 'P': '#9A9FAE', 'a': '#C4C8B6',
    'L': '#A8ACBC', 'l': '#6E7384', 'p': '#2E2A28', 'o': '#282422'}))
part('item/incomplete_sodium_sulfur_battery', lambda: H.draw(SODIUM_SULFUR, {
    'R': '#6E6D70', 'r': '#323236', 'c': '#5E5D60', 'b': '#4A4A4E', 'k': '#3C3C40', 'S': '#F0C42C', 's': '#C8961A',
    'h': '#FFF8E6', 'H': '#E8DCC0', 'm': '#9C9078', 'Y': '#F0D44E', 'y': '#B48E14', 'p': '#28282C', 'o': '#222226'}))
