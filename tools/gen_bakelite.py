"""
Bakelite brown on what is made with it (Taran, 2026-11-30: "Can you make items made with bakelite brown?"). The Bakelite
item, the Arc Furnace's bushings and Power Grid's circuit boards were brown already; the Electrolyser and the Spark Plug
are gen_assets' (BAKELITE_MOULDED). This file browns the parts of Power Grid's that our recipes make with Bakelite
(gen_assets.gen_power_grid_recipes and gen_powergrid): the relays, the potentiometer, the resistor, the multimeter, the
LV switch and button, the MV switch's handle, the socket and the device connector, and the relays, resistor,
potentiometer, switch and button as they stand on a circuit board.

Power Grid's own files win over ours (Forge looks a texture up in the first mod that has it, and mods.toml loads us
after Power Grid), so the brown ones are ours, under textures/powergrid, and the block atlas (assets/minecraft/atlases/
blocks.json) puts each in place of Power Grid's sprite of the same name: an atlas's later sources replace earlier ones,
and vanilla's, which list Power Grid's textures, come first. Power Grid's drawings are kept in tools/powergrid_textures.json
(Power Grid is Apache-2.0); only their Bakelite is redrawn, every other pixel is Power Grid's.
"""
import os

from PIL import Image

G = None  # gen_assets, set by run()


def light(c):
    return (c[0] + c[1] + c[2]) / 3


def neutral(c, x, y):
    """A plain grey: Power Grid draws plastic and lacquered cases neutral, metal with a green cast."""
    return c[0] == c[1] == c[2]


def copper(c):
    return c[0] - c[1] > 40


def dark_grey(c, x, y):
    """Power Grid's near-black plastic: a cool, dark grey (its metal greys lean green)."""
    return light(c) < 70 and c[2] >= c[1] >= c[0] - 1


def blue(c, x, y):
    return c[2] - c[0] > 20


def hexes(*cs):
    return {((c >> 16) & 255, (c >> 8) & 255, c & 255) for c in cs}


# the potentiometer's shaft, a teal-grey steel, and the meter's face, dials and needle, which stay as they are
SHAFT = hexes(0x4F5656, 0x5A5F5E, 0x666A69, 0x3A4043)
METER = hexes(0xFDFDFF, 0xDADEDF, 0xF8DD72, 0x9A080F, 0xB40A1A, 0x3E3E3E)
SLOTS = hexes(0x2E383A)
LAMPS = hexes(0x7C2220, 0x317730)

# Power Grid's texture, which of its pixels are Bakelite (by colour, and where it is on the sheet), and how light each
# is in the Bakelite item's brown (gen_assets.BAKELITE_SHADES, 0 darkest to 8): pairs of a grey's lightness (the mean
# of red, green and blue) and the shade it takes, darkest first, so each pixel stays as much lighter or darker than its
# neighbours as it was. The commonest grey of each takes about shade 5, the brown of the Arc Furnace's bushings.
PARTS = {
    # the cover over the coil; the green-grey base under it is the iron plate, and the pins copper
    'item/relay': (neutral, ((40, 3.2), (140, 4.8), (238, 6.8))),
    'item/relay_dpdt': (neutral, ((40, 3.2), (140, 4.8), (238, 6.8))),
    # the body round the track; its shaft stays steel
    'item/potentiometer': (lambda c, x, y: not copper(c) and c not in SHAFT, ((52, 3.2), (135, 5), (176, 6.2))),
    # carbon in a Bakelite binder, on copper leads
    'item/resistor': (blue, ((48, 3.2), (101, 5), (212, 7))),
    # the case, round its display, dials and needle
    'item/multimeter': (lambda c, x, y: c not in METER, ((96, 4.2), (149, 5.2), (195, 6.2))),
    # the base, the lever and the button's cap; the casing on them stays
    'block/switches/lv_switch': (dark_grey, ((44, 3.4), (54, 4.8), (63, 5.4))),
    # the handle
    'block/switches/mv_switch': (dark_grey, ((44, 3.4), (54, 4.8), (63, 5.4))),
    # the whole moulding, but its copper pins and the dark of its two slots
    'block/power_plug': (lambda c, x, y: not copper(c) and c not in SLOTS, ((58, 3.6), (107, 4.8), (184, 6.4))),
    # the body under its contact plate
    'block/device_connector': (lambda c, x, y: not copper(c) and light(c) < 100 and c[1] - c[0] <= 5,
                               ((66, 3.8), (82, 4.4), (96, 5))),
    # on a circuit board (Power Grid's component_items: the relays, resistor, potentiometer, LV switch and LV button):
    # the relay's cover, as the item's
    'block/component/relay': (neutral, ((166, 4.8), (238, 6.4))),
    # the resistor's body and its glints, on copper leads
    'block/component/resistor': (lambda c, x, y: not copper(c), ((62, 3.4), (117, 5), (200, 6.6), (255, 7.4))),
    # the potentiometer's body (the sheet's lower half); its knob stays steel
    'block/component/potentiometer': (lambda c, x, y: y >= 8, ((64, 3.6), (96, 4.8), (152, 6.2))),
    # the switch's body, round its lamps; the lever stays
    'block/component/switch': (lambda c, x, y: c not in LAMPS and (y < 2 or x < 3), ((64, 3.6), (96, 4.8), (154, 6.2))),
    # the button's body; its cap stays
    'block/component/button': (lambda c, x, y: x < 6, ((64, 3.6), (96, 4.8), (130, 5.6))),
}


def bakelite(p):
    """The Bakelite item's brown at shade p, between its own where it falls between."""
    shades = G.BAKELITE_SHADES
    p = max(0.0, min(len(shades) - 1.0, p))
    lo = min(len(shades) - 2, int(p))
    return G.mix(shades[lo], shades[lo + 1], p - lo)


def shade_of(lightness, anchors):
    """Where a grey of this lightness falls in the brown, between the anchors either side of it."""
    if lightness <= anchors[0][0]:
        return anchors[0][1]
    for (l0, p0), (l1, p1) in zip(anchors, anchors[1:]):
        if lightness <= l1:
            return p0 + (p1 - p0) * (lightness - l0) / (l1 - l0)
    return anchors[-1][1]


def browned(name):
    """One of Power Grid's textures with its Bakelite brown."""
    t = G.POWERGRID_TEXTURES[name]
    pick, anchors = PARTS[name]
    img = Image.new('RGBA', (len(t['rows'][0]), len(t['rows'])))
    for y, row in enumerate(t['rows']):
        for x, i in enumerate(row):
            r, g, b, a = t['palette'][G.INDEX_CHARS.index(i)]
            if a and pick((r, g, b), x, y):
                img.putpixel((x, y), bakelite(shade_of(light((r, g, b)), anchors)) + (a,))
            else:
                img.putpixel((x, y), (r, g, b, a))
    return img


def run(gen):
    global G
    G = gen
    sources = []
    for name in PARTS:
        G.save_png(browned(name), G.asset('textures', 'powergrid', name + '.png'))
        sources.append({'type': 'single', 'resource': f'mcremix:powergrid/{name}', 'sprite': f'powergrid:{name}'})
    G.write_json(os.path.join(G.RES, 'assets', 'minecraft', 'atlases', 'blocks.json'), {'sources': sources})
