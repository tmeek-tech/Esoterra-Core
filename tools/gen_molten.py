"""
Molten metals, each in its own colours (0.82.0, Taran's ask of 2026-11-30: "Can you improve the textures for molten
metals?"). Until then every metal was one pale grey texture multiplied by its colour, so they all looked alike and none
of them glowed. Now each metal has its own still and flowing texture, drawn as it looks molten, and its fluid is not
tinted (MoltenMetalType). gen_assets.py calls still() and flow() for every metal in its MOLTEN list, and for molten
sodium, a chemical that is a metal too; the sand molds (gen_molds.py) show each metal's own still texture.

Two kinds of metal:

- Metals that melt hot glow. Each is a ramp from the colour of its coolest skin to its hottest, after the colour hot
  metal glows at its heat, with the metal's own colour in it: steel, hottest, nearly white; iron a pale yellow with thin
  redder skins; gold a deep yellow, the glossiest; brass a paler yellow skinned white with zinc oxide, as brass is when
  its zinc burns off; pig iron orange, flecked with kish (flakes of graphite that float up out of it); bronze amber
  under brown dross; copper a salmon red. Netherite stays dark, glowing in its seams.
- Metals that melt low (tin, lead and solder Warm; zinc and aluminium Hot) barely glow: they shine like liquid silver,
  lit along their swell, with dross of their own drifting on them: tin's faintly straw, zinc's white, aluminium's grey,
  solder's dull (solder, tin and lead, is darker than tin), and lead's oxide film coloured as oil on water is, gold to
  purple to blue.

The surface is the same for every metal: small soft swells churning in place, as vanilla's lava's do, so a pool of it
does not show one shape repeating block after block, and skins drifting across it. Every noise here repeats across the
texture and round the loop, so the textures tile and loop. The still texture loops in 32 frames, blended; the flowing
one is the same surface drawn out along its fall, scrolling a pixel a frame.
"""
import math
import random

from PIL import Image

STILL_FRAMES = 32
STILL_FRAMETIME = 3
FLOW_FRAMES = 32
FLOW_FRAMETIME = 2


# ------------------------------------------------------------------------------------------------ noise

def _fade(t):
    return t * t * t * (t * (t * 6 - 15) + 10)


class Noise:
    """Gradient noise that repeats every px cells across, py down and pt round the loop."""

    def __init__(self, seed, px, py, pt=1):
        rnd = random.Random(seed)
        self.p = (px, py, pt)
        self.g = {}
        for i in range(px):
            for j in range(py):
                for k in range(pt):
                    z = rnd.uniform(-1, 1)
                    a = rnd.uniform(0, 2 * math.pi)
                    r = math.sqrt(1 - z * z)
                    self.g[i, j, k] = (r * math.cos(a), r * math.sin(a), z)

    def __call__(self, x, y, t=0.0):
        px, py, pt = self.p
        x0, y0, t0 = math.floor(x), math.floor(y), math.floor(t)
        fx, fy, ft = x - x0, y - y0, t - t0
        u, v, w = _fade(fx), _fade(fy), _fade(ft)
        total = 0.0
        for di in (0, 1):
            wu = u if di else 1 - u
            for dj in (0, 1):
                wv = v if dj else 1 - v
                for dk in (0, 1):
                    gx, gy, gz = self.g[(x0 + di) % px, (y0 + dj) % py, (t0 + dk) % pt]
                    total += (gx * (fx - di) + gy * (fy - dj) + gz * (ft - dk)) * wu * wv * (w if dk else 1 - w)
        return total * 1.6


class Fbm:
    """Octaves of noise over a texture w x h px, `cells` across 16 px for each octave (fewer down a flowing texture,
    whose shapes are drawn out by 1 / sy), turning over `turns` times a loop, the whole warped by up to `warp` px."""

    def __init__(self, seed, w, h, cells, weights, turns, sy=1.0, warp=0.0):
        self.w, self.h = w, h
        self.octaves = [(Noise(seed + i, max(1, round(w / 16 * c)), max(1, round(h / 16 * c * sy)), t), weight)
                        for i, (c, weight, t) in enumerate(zip(cells, weights, turns))]
        self.total = sum(weights)
        self.warp = warp
        if warp:
            k = max(1, round(w / 8)), max(1, round(h / 8 * sy))
            self.wx, self.wy = Noise(seed + 10, k[0], k[1]), Noise(seed + 11, k[0], k[1])

    def __call__(self, x, y, tau, drift=(0, 0)):
        fx, fy = x / self.w, y / self.h
        if self.warp:
            px, py, _ = self.wx.p
            fx, fy = (fx + self.warp / self.w * self.wx(fx * px, fy * py),
                      fy + self.warp / self.h * self.wy(fx * px, fy * py))
        fx += drift[0] * tau
        fy += drift[1] * tau
        return sum(weight * n(fx * n.p[0], fy * n.p[1], tau * n.p[2]) for n, weight in self.octaves) / self.total


class Surface:
    """What a metal's surface is drawn from at each pixel and moment: `v` small soft swells (the body), `slow` broad
    warmer and cooler reaches, `skin` where skins and dross gather, drifting a texture's width a loop, `seam` thin lines
    for netherite's glowing seams, and `lit` how far the swells slope towards the light at the upper left."""

    def __init__(self, seed, w, h, sy=1.0, swell=(3, 6)):
        warp = 2.0
        self.body = Fbm(seed, w, h, (4, 8), (1, 0.5), (2, 3), sy, warp)
        self.slow = Fbm(seed + 20, w, h, (2, 4), (1, 0.5), (1, 2), sy)
        self.skin = Fbm(seed + 30, w, h, (3, 6), (1, 0.4), (1, 2), sy, warp)
        self.seam = Fbm(seed + 40, w, h, (2, 4), (1, 0.3), (1, 1), sy, 2.5)
        self.swell = Fbm(seed + 50, w, h, swell, (1, 0.3), (1, 2), sy, warp)

    def at(self, x, y, tau, drift):
        x, y = x + 0.5, y + 0.5
        e = 0.5
        sw = self.swell
        lit = (sw(x + e, y, tau) - sw(x - e, y, tau) + sw(x, y + e, tau) - sw(x, y - e, tau)) * 3
        return {'v': self.body(x, y, tau), 'slow': self.slow(x, y, tau), 'skin': self.skin(x, y, tau, drift),
                'seam': self.seam(x, y, tau, drift), 'lit': lit, 'x': x, 'y': y}


# ------------------------------------------------------------------------------------------------ colour

def _rgb(h):
    return (h >> 16) & 255, (h >> 8) & 255, h & 255


def _mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def _clamp(v):
    return 0.0 if v < 0 else 1.0 if v > 1 else v


def _smooth(e0, e1, v):
    t = _clamp((v - e0) / (e1 - e0))
    return t * t * (3 - 2 * t)


def _ramp(stops, t):
    """The colour t of the way along evenly spaced stops."""
    t = _clamp(t) * (len(stops) - 1)
    i = min(len(stops) - 2, int(t))
    return _mix(_rgb(stops[i]), _rgb(stops[i + 1]), t - i)


# ------------------------------------------------------------------------------------------------ the metals

# glow: a ramp from coolest skin to hottest; tone, where the body sits on it; skins, how much of it skins over and how
# much cooler a skin is; sheen, the gloss along swells facing the light and its colour. mirror: a ramp from what it
# reflects in its troughs to the bright sky in it; dross, its colour and how much of the surface it covers.
LOOKS = {
    'steel': {'kind': 'glow', 'ramp': [0xFFA850, 0xFFC97E, 0xFFE2B0, 0xFFF2D8, 0xFFFEF4], 'tone': 0.58, 'swing': 0.85,
              'skins': (0.6, 0.25), 'sheen': (0xFFFDF4, 0.35)},
    'iron': {'kind': 'glow', 'ramp': [0xEC8A30, 0xFFB048, 0xFFCE66, 0xFFE294, 0xFFF3CC], 'tone': 0.54, 'swing': 0.7,
             'skins': (0.8, 0.3), 'sheen': (0xFFF2CE, 0.3)},
    'pig_iron': {'kind': 'glow', 'ramp': [0xB8481C, 0xE6702A, 0xFF963C, 0xFFB65E, 0xFFD494], 'tone': 0.55,
                 'swing': 0.6, 'skins': (1.0, 0.3), 'sheen': (0xFFE6BA, 0.25), 'kish': 0xC4BCB8},
    'gold': {'kind': 'glow', 'ramp': [0xB85C0C, 0xE69014, 0xFFBA26, 0xFFD852, 0xFFF2A0], 'tone': 0.58, 'swing': 0.7,
             'skins': (0.6, 0.25), 'sheen': (0xFFFBD6, 0.45)},
    'copper': {'kind': 'glow', 'ramp': [0x962E22, 0xC8482C, 0xF06A40, 0xFF905E, 0xFFBC96], 'tone': 0.56,
               'swing': 0.6, 'skins': (0.8, 0.3), 'sheen': (0xFFD8B0, 0.3)},
    'brass': {'kind': 'glow', 'ramp': [0xC67C26, 0xE89E34, 0xFCBC4C, 0xFFD46E, 0xFFE8A6], 'tone': 0.52, 'swing': 0.8,
              'skins': (1.0, 0.05), 'sheen': (0xFFF8E2, 0.3), 'zinc_oxide': 0xF8F4EA},
    'bronze': {'kind': 'glow', 'ramp': [0x7A3418, 0xA24E20, 0xC86E2C, 0xEA9042, 0xFFB46C], 'tone': 0.52,
               'swing': 0.6, 'skins': (1.1, 0.32), 'sheen': (0xFFDFBA, 0.25)},
    'netherite': {'kind': 'seams', 'ramp': [0x3E3037, 0x4A3A43, 0x58454F, 0x6A4A55, 0xA8403C, 0xE8683A, 0xFFB070],
                  'tone': 0.22},
    'zinc': {'kind': 'mirror', 'ramp': [0x76829A, 0x92A0B6, 0xB0BCCE, 0xCCD6E4, 0xE8EEF6], 'tone': 0.55,
             'dross': (0xE4E4E0, 0.7, 0.06)},
    'aluminium': {'kind': 'mirror', 'ramp': [0x84888F, 0x9EA3AA, 0xB8BDC3, 0xD2D6DA, 0xEBEEF1], 'tone': 0.55,
                  'dross': (0xA6A29A, 0.9, 0.05), 'glow': 0xE0A070},
    'tin': {'kind': 'mirror', 'ramp': [0xA6ACB0, 0xC2C8CA, 0xDADEDF, 0xECEFEF, 0xFFFFFE], 'tone': 0.62,
            'dross': (0xE6D8A4, 0.75, 0.2)},
    'lead': {'kind': 'mirror', 'ramp': [0x585D6C, 0x6C7282, 0x848A9A, 0x9EA4B4, 0xC0C6D2], 'tone': 0.5,
             'film': [0xC8AC62, 0xAC70A0, 0x6886C2, 0x70B2A6]},
    'solder': {'kind': 'mirror', 'ramp': [0x747A84, 0x8C929B, 0xA4AAB1, 0xBCC1C6, 0xD8DCDF], 'tone': 0.5,
               'dross': (0xA09A88, 0.9, -0.05)},
    # molten sodium, the electrolyser's (a chemical: gen_assets' CHEMICALS), soft and bright, crusting white
    'sodium': {'kind': 'mirror', 'ramp': [0x8A9098, 0xA6ACB4, 0xC2C8CE, 0xDCE0E4, 0xF4F6F8], 'tone': 0.56,
               'dross': (0xECEAE4, 0.85, 0.15)},
    # the old metals (0.121.0): silver melts Searing and glows, a warm orange in its cooler skins but so bright and
    # glossy that it pours nearly white; antimony, Hot, is a bluish mirror with white flowers of antimony (its oxide)
    # drifting on it and a dull red glow in its troughs; bismuth, Warm, a pinkish mirror whose oxide film shows every
    # colour, as lead's does but brighter. Mercury (a chemical: gen_assets' CHEMICALS) is a mirror and nothing else:
    # no dross, no film, its reflections twice as strong as the others' (at their strength a pool of it read as white
    # marble in a dev client)
    'silver': {'kind': 'glow', 'ramp': [0xC07848, 0xE8A876, 0xFFD6B4, 0xFFF0E2, 0xFFFFFC], 'tone': 0.62, 'swing': 0.6,
               'skins': (0.45, 0.22), 'sheen': (0xFFFFFF, 0.55)},
    'antimony': {'kind': 'mirror', 'ramp': [0x646C7C, 0x7E8798, 0x9CA5B6, 0xBCC4D2, 0xDCE2EC], 'tone': 0.55,
                 'dross': (0xE8EAEC, 0.8, 0.12), 'glow': 0xD89068},
    'bismuth': {'kind': 'mirror', 'ramp': [0x74686E, 0x908288, 0xAEA0A6, 0xCCC0C4, 0xE8E0E2], 'tone': 0.55,
                'film': [0xD8B456, 0xC46AB4, 0x6C7AD6, 0x5CBCA6]},
    'mercury': {'kind': 'mirror', 'ramp': [0x7C8088, 0x9CA0A8, 0xBEC2C8, 0xDDE0E4, 0xFAFBFC], 'tone': 0.48,
                'contrast': 2.0},
    # the light metals (0.122.0): magnesium, calcium, strontium and barium are bright mirrors with reflections as strong
    # as mercury's, under thin drifts of white oxide, and no glow (they melt from 650 C to 842 C, too cool to glow in
    # daylight: with aluminium's dull red in their troughs, pools of them read as tan-flecked stone in a dev client);
    # magnesium the whitest, calcium a warm grey, strontium and barium with the pale straw cast their cut metal has.
    # Potassium (a chemical: gen_assets' CHEMICALS) melts below boiling water, a mirror like sodium's but tarnishing a
    # faint violet grey
    'magnesium': {'kind': 'mirror', 'ramp': [0x8A8E94, 0xA4A9AF, 0xBEC2C7, 0xD8DBDF, 0xF0F2F4], 'tone': 0.56,
                  'dross': (0xF2F0EA, 0.4, 0.06), 'contrast': 2.0},
    'calcium': {'kind': 'mirror', 'ramp': [0x8C8A86, 0xA6A49E, 0xC2C0BA, 0xDCDAD4, 0xF2F0EC], 'tone': 0.55,
                'dross': (0xEEEDE6, 0.4, 0.06), 'contrast': 2.0},
    'strontium': {'kind': 'mirror', 'ramp': [0x8E8A7C, 0xA8A496, 0xC4C0B0, 0xDEDACA, 0xF4F0E2], 'tone': 0.55,
                  'dross': (0xEAE6D8, 0.4, 0.06), 'contrast': 2.0},
    'barium': {'kind': 'mirror', 'ramp': [0x807C72, 0x9A968C, 0xB6B2A6, 0xD2CEC2, 0xECE8DE], 'tone': 0.53,
               'dross': (0xD8D4C8, 0.4, 0.05), 'contrast': 2.0},
    'potassium': {'kind': 'mirror', 'ramp': [0x888C98, 0xA4A8B4, 0xC0C4CE, 0xDADCE4, 0xF2F3F8], 'tone': 0.55,
                  'dross': (0xC8C0D8, 0.8, 0.1)},
    # the refinery leftovers (0.124.0): four metals that melt Warm, none of them near a glow. Gallium, liquid at 30 C,
    # a bright bluish mirror as clean as mercury's; cadmium a plainer bluish one under a little brown oxide; indium the
    # whitest, with a thin film that only just colours; thallium a dull grey one skinning over fast with its dark oxide
    'gallium': {'kind': 'mirror', 'ramp': [0x7E8692, 0x9CA4B0, 0xBCC4CE, 0xDAE0E8, 0xF6F8FB], 'tone': 0.52,
                'contrast': 2.0},
    'cadmium': {'kind': 'mirror', 'ramp': [0x7C8088, 0x969AA2, 0xB2B6BE, 0xCED2D8, 0xEAECF0], 'tone': 0.54,
                'dross': (0xA89A84, 0.85, 0.06)},
    'indium': {'kind': 'mirror', 'ramp': [0x8E929A, 0xAAAEB6, 0xC6CAD0, 0xE0E2E6, 0xF8F9FB], 'tone': 0.58,
               'film': [0xD8CCA2, 0xB8A6C4, 0xA4B4D2, 0xA8CCC4]},
    'thallium': {'kind': 'mirror', 'ramp': [0x5E626A, 0x787C84, 0x93979F, 0xAEB2B9, 0xCACDD3], 'tone': 0.5,
                 'dross': (0x4C4A4E, 0.9, 0.18)},
    # the hard metals (0.127.0): nickel melts at 1,455 C, a little under iron, so a white heat a shade paler and
    # cooler than steel's; nichrome at about 1,400 C, the same white with a touch more orange in its skins
    'nickel': {'kind': 'glow', 'ramp': [0xF09A4A, 0xFFBE70, 0xFFDAA2, 0xFFEED0, 0xFFFCF2], 'tone': 0.6, 'swing': 0.8,
               'skins': (0.7, 0.25), 'sheen': (0xFFF6E2, 0.35)},
    'nichrome': {'kind': 'glow', 'ramp': [0xE8863C, 0xFFAE5E, 0xFFCE8E, 0xFFE6BE, 0xFFF8EA], 'tone': 0.58,
                 'swing': 0.8, 'skins': (0.85, 0.3), 'sheen': (0xFFF0D6, 0.3)},
    # the pegmatites (0.128.0): three alkali metals, none near a glow. Lithium melts at 180 C, a soft silver mirror
    # skinning over with the dull mauve-grey of its nitride; rubidium (a chemical: gen_assets' CHEMICALS) at 39 C, a
    # mirror like potassium's tarnishing a faint rose; caesium at 28 C, the one pale gold mirror
    'lithium': {'kind': 'mirror', 'ramp': [0x86888C, 0xA2A4A8, 0xBEC0C4, 0xD8DADC, 0xF0F1F2], 'tone': 0.56,
                'dross': (0x8E8286, 0.85, 0.12)},
    'rubidium': {'kind': 'mirror', 'ramp': [0x8A8A94, 0xA6A6B0, 0xC2C2CA, 0xDCDCE2, 0xF2F2F6], 'tone': 0.55,
                 'dross': (0xD4B8C8, 0.8, 0.1)},
    'caesium': {'kind': 'mirror', 'ramp': [0x9A8250, 0xBAA068, 0xD6BC86, 0xECD6A6, 0xFAEECC], 'tone': 0.55,
                'contrast': 1.6},
    # the rare earths (0.129.0): four metals cast from the Electrolyser's melt between 795 C and 1,024 C, hot enough
    # that their troughs glow orange under a silver skin, as antimony's do: lanthanum a soft silver under a grey
    # dross; cerium duller, its dross the pale yellow of ceria; praseodymium with a greenish skin; neodymium a bright
    # silver with a violet-grey one
    'lanthanum': {'kind': 'mirror', 'ramp': [0x82848A, 0x9EA0A6, 0xBABCC0, 0xD6D8DA, 0xF0F1F2], 'tone': 0.55,
                  'dross': (0xC8C6BE, 0.8, 0.08), 'glow': 0xE8925A},
    'cerium': {'kind': 'mirror', 'ramp': [0x7E7C78, 0x9A9892, 0xB6B4AE, 0xD2D0CA, 0xEEECE6], 'tone': 0.54,
               'dross': (0xD8CC9E, 0.8, 0.1), 'glow': 0xE08A52},
    'praseodymium': {'kind': 'mirror', 'ramp': [0x80847C, 0x9CA096, 0xB8BCB2, 0xD4D8CE, 0xEEF0EA], 'tone': 0.55,
                     'dross': (0xA8B48A, 0.8, 0.1), 'glow': 0xE8945C},
    'neodymium': {'kind': 'mirror', 'ramp': [0x84828A, 0xA09EA6, 0xBCBAC2, 0xD8D6DC, 0xF0EFF2], 'tone': 0.55,
                  'dross': (0xB8B0C8, 0.8, 0.08), 'glow': 0xF09C62},
    # the uranium ores (0.131.0): uranium melts at 1,132 C, near copper's heat, so an orange glow without copper's own
    # red, skinning over thickly and darkly with the oxide it takes on so readily. Radium amalgam (a chemical: gen_assets'
    # CHEMICALS) is mercury with radium in it, as bright a mirror, with a few drifts of the dark film radium blackens to
    # in air
    'uranium': {'kind': 'glow', 'ramp': [0xA8481E, 0xD26C2C, 0xF2903E, 0xFFB262, 0xFFD39A], 'tone': 0.55,
                'swing': 0.65, 'skins': (1.1, 0.34), 'sheen': (0xFFE2BE, 0.28)},
    'radium_amalgam': {'kind': 'mirror', 'ramp': [0x7A7E86, 0x9A9EA6, 0xBCC0C6, 0xDBDEE2, 0xF6F7F9], 'tone': 0.48,
                       'contrast': 1.8, 'dross': (0x6C6E74, 0.45, -0.06)},
}


# how many swells across 16 px, in each octave: a mirror's are broad, so the sky in it is
SWELL = {'glow': (3, 6), 'seams': (3, 6), 'mirror': (2, 4)}


def colour(look, f):
    """A pixel of a metal's surface, from its fields f."""
    kind, ramp, tone = look['kind'], look['ramp'], look['tone']
    if kind == 'glow':
        cover, depth = look['skins']
        # skins gather where the metal is coolest and drift on it
        skin = _smooth(0.18, 0.5, f['skin'] - 0.35 * f['slow']) * min(1.0, cover)
        t = tone + look['swing'] * f['v'] + 0.15 * f['slow'] - depth * skin
        col = _ramp(ramp, t)
        sheen, gloss = look['sheen']
        col = _mix(col, _rgb(sheen), gloss * _smooth(0.25, 0.7, f['lit']) * (1 - skin))
        if 'zinc_oxide' in look:
            col = _mix(col, _rgb(look['zinc_oxide']), 0.55 * skin * (0.85 + 0.3 * f['v']))
        if 'kish' in look and skin > 0.5 and f['v'] > 0.22:
            col = _mix(col, _rgb(look['kish']), 0.7)
        return col
    if kind == 'seams':
        glow = _smooth(0.1, 0.0, abs(f['seam'])) * (0.55 + 0.45 * _smooth(-0.3, 0.3, f['slow']))
        return _ramp(ramp, tone + 0.2 * f['v'] + 0.12 * math.tanh(1.5 * f['lit']) + 0.66 * glow)
    # a liquid mirror: broad and smooth, the sky caught crisply along the swells that face the light, the shade along
    # those that face away
    t = 0.1 * f['v'] + 0.14 * f['slow']
    t += 0.2 * _smooth(0.25, 0.6, f['lit']) - 0.12 * _smooth(-0.25, -0.6, f['lit'])
    # a mirror with nothing on it shows its reflections more strongly (mercury's 'contrast')
    t = tone + look.get('contrast', 1.0) * t
    col = _ramp(ramp, t)
    skin = _smooth(0.05, 0.4, f['skin'])
    if 'dross' in look:
        dross, amount, lift = look['dross']
        # matte: none of the shine, only the body's lumps, a little lighter or darker than the metal
        dull = _ramp(ramp, tone + lift + 0.25 * f['v'])
        col = _mix(col, _mix(dull, _rgb(dross), 0.6), amount * skin)
    if 'film' in look:
        film = look['film']
        q = (f['skin'] * 5 + f['v'] * 0.5) % len(film)
        i = int(q)
        col = _mix(col, _mix(_rgb(film[i]), _rgb(film[(i + 1) % len(film)]), q - i), 0.5 * skin)
    if 'glow' in look:
        col = _mix(col, _rgb(look['glow']), 0.16 * _smooth(-0.15, -0.45, f['v'] + 0.5 * f['lit']) * (1 - skin))
    return col


def _seed(metal):
    return 1700 + sum(ord(c) * (i + 1) for i, c in enumerate(metal))


def still(metal):
    """Metal's still texture: STILL_FRAMES frames of 16 x 16 one under another, churning and drifting round a loop."""
    look = LOOKS[metal]
    surface = Surface(_seed(metal), 16, 16, swell=SWELL[look['kind']])
    img = Image.new('RGBA', (16, 16 * STILL_FRAMES))
    for frame in range(STILL_FRAMES):
        tau = frame / STILL_FRAMES
        for y in range(16):
            for x in range(16):
                img.putpixel((x, 16 * frame + y), colour(look, surface.at(x, y, tau, (1, 0))) + (255,))
    return img


def flow(metal):
    """Metal's flowing texture: FLOW_FRAMES frames of 32 x 32, its surface drawn out down the fall and scrolling down a
    pixel a frame, so it loops."""
    look = LOOKS[metal]
    surface = Surface(_seed(metal) + 100, 32, 32, sy=0.45, swell=SWELL[look['kind']])
    base = [[colour(look, surface.at(x, y, 0.0, (0, 0))) for x in range(32)] for y in range(32)]
    img = Image.new('RGBA', (32, 32 * FLOW_FRAMES))
    for frame in range(FLOW_FRAMES):
        shift = frame * 32 // FLOW_FRAMES
        for y in range(32):
            for x in range(32):
                img.putpixel((x, 32 * frame + y), base[(y - shift) % 32][x] + (255,))
    return img


def still_meta():
    return {'animation': {'frametime': STILL_FRAMETIME, 'interpolate': True}}


def flow_meta():
    return {'animation': {'frametime': FLOW_FRAMETIME}}
