"""
Applied Energistics' cables and paint balls in the mod's sixteen colours (0.166.0; Taran, 2026-12-29: "Also add cables and
paint balls in every new color"). That mod makes the items itself once its list of colours is longer
(mixin/AEColorMixin); what it reads about them out of files is written here: a name, a model, a recipe and a place in its
tags for each of five cables and two paint balls, and the cables' textures.

The textures are drawn here, none of them that mod's. Where a cable's strands, its seam and the gap its channel lights show
through go is set by the parts of a texture that mod puts on it, which are the same for every colour:

  glass         four pixels wide, a strand down each edge and nothing between them but the light, held by a clip at the
                middle of each block
  covered       six wide, round, a grey seam down the middle where the sheath closes
  smart         the same with the seam open, for the lights
  dense         eight wide, of a texture twice as fine, covered and smart alike
  core          where cables cross or turn: a glass one's clip, a covered one's box, a dense one's hub

gen_energistics.run() calls run().
"""
import json
import os

from PIL import Image

import gen_colours

G = None  # gen_assets, set by run()

# the seam of a covered cable, which is grey on all of them
SEAM = (164, 166, 171)
CLEAR = None

CABLES = {'glass_cable': 'glass', 'covered_cable': 'covered', 'smart_cable': 'smart',
          'covered_dense_cable': 'dense_covered', 'smart_dense_cable': 'dense_smart'}
NAMES = {'glass_cable': 'ME Glass Cable', 'covered_cable': 'ME Covered Cable', 'smart_cable': 'ME Smart Cable',
         'covered_dense_cable': 'ME Dense Covered Cable', 'smart_dense_cable': 'ME Dense Smart Cable',
         'paint_ball': 'Paint Ball', 'lumen_paint_ball': 'Lumen Paint Ball'}


def run(gen):
    global G
    G = gen
    textures()
    items()


def rgb(value):
    return tuple(value >> shift & 255 for shift in (16, 8, 0))


def mix(a, b, share):
    return tuple(round(p + (q - p) * share) for p, q in zip(a, b))


def shining():
    """How each dye shines, which is the colour of a sign written in it: colour/NewColour has it, and only that does."""
    import re
    java = open(os.path.join(G.ROOT, 'src', 'main', 'java', 'com', 'mcremix', 'colour', 'NewColour.java')).read()
    found = re.findall(r'^\t[A-Z_]+\("(\w+)", 0x(\w+), MapColor\.\w+, 0x\w+, 0x(\w+),', java, re.M)
    out = {name: (rgb(int(dye, 16)), rgb(int(text, 16))) for name, dye, text in found}
    if list(out) != gen_colours.NAMES or any(out[n][0] != rgb(gen_colours.NEW[n]) for n in out):
        raise SystemExit('gen_energistics_colours: NewColour.java and gen_colours.COLOURS differ')
    return out


def tones(dye, text):
    """As energistics/CableColours has them: the dye, a middle tone and a pale one, and two between for a round sheath."""
    dark, medium, pale = dye, mix(dye, text, 0.5), mix(text, (255, 255, 255), 0.7)
    return {'D': dark, 'd': mix(dark, medium, 0.5), 'm': medium, 'l': mix(medium, pale, 0.4), 'p': pale, 's': SEAM, ' ': CLEAR}


def cross(across, middle, outside, tone):
    """
    A texture with a cable on it both ways, crossing in the middle: {@code across} is its edge-to-edge tones, a letter a
    pixel, {@code middle} the square where they cross, and {@code outside} the tone of what is never seen but in crumbs.
    """
    wide = len(across)
    size = 32 if wide > 8 else 16
    first = (size - wide) // 2
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            i, j = x - first, y - first
            up, along = 0 <= i < wide, 0 <= j < wide
            letter = middle[j][i] if up and along else across[i] if up else across[j] if along else outside
            if tone[letter]:
                im.putpixel((x, y), tone[letter] + (255,))
    return im


GLASS = ('D  D', ['dDDd', 'Dm D', 'D mD', 'dDDd'])
BOX = ['lmDssDml', 'mDDDDDDm', 'DDmmmmDD', 'sDmllmDs', 'sDmllmDs', 'DDmmmmDD', 'mDDDDDDm', 'lmDssDml']
COVERED = (BOX[0], BOX)
SMART = (BOX[0].replace('s', ' '), [row.replace('s', ' ') for row in BOX])


def dense(across):
    """A dense cable's tones, and rings of them where two cross."""
    ring = 'llmmddDDmmll'
    return across, [''.join(ring[min(i, j, 19 - i, 19 - j)] for i in range(20)) for j in range(20)]


DENSE_COVERED, DENSE_SMART = dense('llmmddDDssssDDddmmll'), dense('llmmDD        DDmmll')
HUB = ['DDDDDDDDDD', 'DDmmmmmmDD', 'DmdllllmmD', 'DmllppllmD', 'DmlpmmplmD', 'DmlpmmplmD', 'DmllppllmD', 'DmmllllmmD',
       'DDmmmmmmDD', 'DDDDDDDDDD']


def textures():
    folder = lambda *path: G.asset_of('ae2', 'textures', 'part', 'cable', *path)
    for name, (dye, text) in shining().items():
        tone = tones(dye, text)
        glass, covered = cross(*GLASS, 'l', tone), cross(*COVERED, 'l', tone)
        G.save_png(glass, folder('glass', name + '.png'))
        G.save_png(covered, folder('covered', name + '.png'))
        G.save_png(cross(*SMART, 'l', tone), folder('smart', name + '.png'))
        G.save_png(cross(*DENSE_COVERED, 'l', tone), folder('dense_covered', name + '.png'))
        G.save_png(cross(*DENSE_SMART, 'l', tone), folder('dense_smart', name + '.png'))
        G.save_png(glass, folder('core', 'glass', name + '.png'))
        G.save_png(covered, folder('core', 'covered', name + '.png'))
        hub = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(HUB):
            for x, letter in enumerate(row):
                hub.putpixel((x + 3, y + 3), tone[letter] + (255,))
        G.save_png(hub, folder('core', 'dense_smart', name + '.png'))


def items():
    import gen_decor as D
    import gen_energistics as E
    # that mod's own recipes: eight round a dye, and paint that glows by glowstone
    ring = ['aaa', 'aba', 'aaa']
    words = {}
    for name in gen_colours.NAMES:
        dye = E.tag(f'forge:dyes/{name}')
        for cable, kind in CABLES.items():
            G.write_json(G.asset_of('ae2', 'models', 'item', f'{name}_{cable}.json'), {
                'parent': f'ae2:item/{cable}_base', 'textures': {'base': f'ae2:part/cable/{kind}/{name}'}})
            E.shaped(f'energistics/{name}_{cable}', ring, {'a': E.ae(f'fluix_{cable}'), 'b': dye},
                     E.ae(f'{name}_{cable}', 8), write=E.ours)
        for ball, look in (('paint_ball', 'paint_ball'), ('lumen_paint_ball', 'paint_ball_shimmer')):
            G.write_json(G.asset_of('ae2', 'models', 'item', f'{name}_{ball}.json'), {
                'parent': 'minecraft:item/generated', 'textures': {'layer0': f'ae2:item/{look}'}})
        E.shaped(f'energistics/{name}_paint_ball', ring, {'a': E.ae('matter_ball'), 'b': dye},
                 E.ae(f'{name}_paint_ball', 8), write=E.ours)
        E.shaped(f'energistics/{name}_lumen_paint_ball', ring,
                 {'a': E.ae(f'{name}_paint_ball'), 'b': E.tag('forge:dusts/glowstone')},
                 E.ae(f'{name}_lumen_paint_ball', 8), write=E.ours)
        shown = gen_colours.DISPLAY[name]
        words['gui.ae2.' + shown.replace(' ', '')] = shown
        words.update({f'item.ae2.{name}_{thing}': f'{shown} {is_}' for thing, is_ in NAMES.items()})
    # washing a cable goes by these, and so does anything that asks for a cable of any colour. A game without that mod has
    # none of them
    for thing in list(CABLES) + ['paint_ball']:
        D.add_tag('ae2', 'items', thing + ('s' if thing == 'paint_ball' else ''),
                  [{'id': f'ae2:{name}_{thing}', 'required': False} for name in gen_colours.NAMES])
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(words))
