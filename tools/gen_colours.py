"""
The mod's sixteen colours (design/new-colours.md), on everything vanilla and Create dye: the coal tar dyes' eight (plum,
lilac, indigo, periwinkle, malachite green, mint, maroon and orchid; plum and orchid were mauve and rose until 0.58.0)
and eight more from 0.58.0 (ochre, tan, sienna, coral, teal, aqua, forest green and sage). Run by gen_assets.py.

Vanilla's and Create's purple files are the templates: every blockstate, model, loot table, recipe, tag and name that
vanilla or Create has for purple is written again for each new colour (vanilla's in our namespace, Create's in its own,
as Create registers its dyed blocks for every colour there is). Textures are vanilla's and Create's own, recoloured from
the nearest vanilla colour in OKLab so they keep their shading, and only where the sixteen differ from one another, so
a bed's frame and pillow, a candle's wick and a postbox's metal stay as they are. The glazed terracotta patterns, after
Victorian encaustic tiles, and the dyes' crystals are drawn here, and the 0.58.0 base dyes' recipes written (the first
four's are in gen_dyes.py, with the dye works).

Reads the Minecraft client jar, Forge's universal jar and Create's jar from Gradle's caches, in the versions
gradle.properties names, so run ./gradlew compileJava once before it. gen_assets.py imports this before it wipes
anything, so a missing jar stops it there.
"""
import glob
import io
import json
import math
import os
import random
import re
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')

# in DyeColor's order after vanilla's sixteen (NewColour.java): name, display name, colour (textureDiffuseColor)
COLOURS = [
    ('plum', 'Plum', 0x5E2A55),
    ('lilac', 'Lilac', 0xC9A6D4),
    ('indigo', 'Indigo', 0x2B3F7E),
    ('periwinkle', 'Periwinkle', 0x8E9AE0),
    ('malachite_green', 'Malachite Green', 0x1E9E6A),
    ('mint', 'Mint', 0x8FDDB4),
    ('maroon', 'Maroon', 0x7E2033),
    ('orchid', 'Orchid', 0xD47CCB),
    ('ochre', 'Ochre', 0xC8952C),
    ('tan', 'Tan', 0xD8BC90),
    ('sienna', 'Sienna', 0xC0603F),
    ('coral', 'Coral', 0xF59A80),
    ('teal', 'Teal', 0x1F7A7A),
    ('aqua', 'Aqua', 0x5CC8C4),
    ('forest_green', 'Forest Green', 0x2E5E34),
    ('sage', 'Sage', 0xA3B88E),
]
NAMES = [c[0] for c in COLOURS]
DISPLAY = {c[0]: c[1] for c in COLOURS}
NEW = {c[0]: c[2] for c in COLOURS}
# the dyes made from something else, and the pale shade each mixes with white into (Taran: names of their own). Maroon
# has none since its rose became orchid (0.58.0)
BASE = ['plum', 'indigo', 'malachite_green', 'maroon', 'ochre', 'sienna', 'teal', 'forest_green']
PALE = {'lilac': 'plum', 'periwinkle': 'indigo', 'mint': 'malachite_green', 'tan': 'ochre', 'coral': 'sienna',
        'aqua': 'teal', 'sage': 'forest_green'}
# orchid is plum and pink, as vanilla's magenta is purple and pink
MIXED = {'orchid': ('plum', 'pink')}
# the earth colours are ground earth, heaped as vanilla's cocoa-brown dye is; the rest of the base dyes are crystals
EARTH = ['ochre', 'sienna']
# which vanilla colour's textures each is recoloured from
SOURCE = {'plum': 'purple', 'lilac': 'magenta', 'indigo': 'blue', 'periwinkle': 'light_blue',
          'malachite_green': 'cyan', 'mint': 'lime', 'maroon': 'red', 'orchid': 'magenta',
          'ochre': 'orange', 'tan': 'yellow', 'sienna': 'orange', 'coral': 'pink',
          'teal': 'cyan', 'aqua': 'light_blue', 'forest_green': 'green', 'sage': 'lime'}
# Terracotta is where vanilla strays furthest from its dyes (cyan's is grey, purple's half brown), so carrying the
# source's offset over made some 0.58.0 terracottas other colours' (plum's went brown, coral's was orange's, aqua's
# mint's). These are their mean colours instead: each at its dye's hue, with its source's drop in lightness and share of
# chroma, nudged in OKLab to at least 0.057 from every other terracotta (vanilla's own closest two are 0.047 apart).
TERRACOTTA = {'plum': 0x492746, 'orchid': 0x9D7998, 'ochre': 0x8E6B2E, 'tan': 0x927D5B, 'sienna': 0x6F3421,
              'coral': 0xB06752, 'teal': 0x2B4545, 'aqua': 0x5A7C7A, 'forest_green': 0x203A26, 'sage': 0x708A5B}
# the first four dyes' recipes are the distillation build's (tools/gen_dyes.py, stage 5's dye works); the 0.58.0 four
# are written here (gen_dye_recipes)

VANILLA = {
    'white': 0xF9FFFE, 'orange': 0xF9801D, 'magenta': 0xC74EBD, 'light_blue': 0x3AB3DA, 'yellow': 0xFED83D,
    'lime': 0x80C71F, 'pink': 0xF38BAA, 'gray': 0x474F52, 'light_gray': 0x9D9D97, 'cyan': 0x169C9C,
    'purple': 0x8932B8, 'blue': 0x3C44AA, 'brown': 0x835432, 'green': 0x5E7C16, 'red': 0xB02E26, 'black': 0x1D1D21,
}
VANILLA_NAMES = list(VANILLA)
ALL = VANILLA_NAMES + NAMES

# vanilla's dyed blocks and items; each new colour gets its own in our namespace
KINDS = ['wool', 'carpet', 'concrete', 'concrete_powder', 'terracotta', 'glazed_terracotta', 'stained_glass',
         'stained_glass_pane', 'candle', 'candle_cake', 'bed', 'banner', 'wall_banner', 'shulker_box', 'dye']
# vanilla's files for these that are not about a purple thing of ours
SKIP_RECIPES = ('purple_dye.json', 'magenta_dye_from_purple_and_pink.json')
# translucent and cutout blocks: vanilla's own are listed in code, so ours say it in their models, item models too
# (a pane's item model is flat, with no block model above it to take the render type from)
RENDER_TYPES = {'stained_glass': 'minecraft:translucent', 'stained_glass_pane': 'minecraft:translucent',
                'candle': 'minecraft:cutout', 'candle_cake': 'minecraft:cutout'}


def gradle_properties():
    props = {}
    for line in open(os.path.join(ROOT, 'gradle.properties')):
        line = line.strip()
        if line and not line.startswith('#') and '=' in line:
            key, value = line.split('=', 1)
            props[key.strip()] = value.strip()
    return props


PROPS = gradle_properties()
MC_VERSION, FORGE_VERSION = PROPS['minecraft_version'], PROPS['forge_version']
CREATE_VERSION = PROPS['create_version'].rstrip('+')  # '6.0.8-+' is any 6.0.8 build, '6.0.7-281' just that one


def build_number(path):
    """A cached jar's version as numbers, from its file name, so the newest of several builds is the one taken."""
    return [int(n) for n in re.findall(r'\d+', os.path.basename(path))]


def gradle_jar(what, *patterns):
    home = os.path.expanduser('~/.gradle/caches')
    for p in patterns:
        found = glob.glob(os.path.join(home, p), recursive=True)
        if found:
            return zipfile.ZipFile(max(found, key=build_number))
    raise SystemExit(f'gen_colours: no {what} jar in the Gradle cache (looked for {patterns[0]}); '
                     'run ./gradlew compileJava first')


MC = gradle_jar(f'Minecraft {MC_VERSION} client', f'neoformruntime/artifacts/minecraft_{MC_VERSION}_client.jar',
                f'**/client-{MC_VERSION}*.jar')
FORGE = gradle_jar(f'Forge {FORGE_VERSION}', f'modules-2/files-2.1/net.minecraftforge/forge/{MC_VERSION}-{FORGE_VERSION}/'
                   f'**/forge-{MC_VERSION}-{FORGE_VERSION}-universal.jar')
CREATE = gradle_jar(f'Create {CREATE_VERSION}', f'modules-2/files-2.1/com.simibubi.create/create-{MC_VERSION}/'
                    f'{CREATE_VERSION}*/**/create-{MC_VERSION}-{CREATE_VERSION}*-slim.jar')
# Power Grid, which the mod needs, so its jar is always there once the mod has compiled
POWERGRID = gradle_jar('Power Grid', 'modules-2/files-2.1/maven.modrinth/power-grid/**/power-grid-*.jar')


def jar_names(jar, prefix):
    return [n for n in jar.namelist() if n.startswith(prefix) and not n.endswith('/')]


def jar_json(jar, name):
    return json.loads(jar.read(name))


def jar_png(jar, name):
    return Image.open(io.BytesIO(jar.read(name))).convert('RGBA')


def pixels(img):
    """An image's pixels in order: get_flattened_data from Pillow 12.1 on, getdata before it."""
    return list(getattr(img, 'get_flattened_data', img.getdata)())


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def save_png(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)


def res(*parts):
    return os.path.join(RES, *parts)


def merge_tag(path, values):
    """Adds to a tag file written earlier, or starts one; never replaces vanilla's or another mod's."""
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        tag = json.load(open(path))
    have = {v if isinstance(v, str) else v['id'] for v in tag['values']}
    for v in values:
        key = v if isinstance(v, str) else v['id']
        if key not in have:
            tag['values'].append(v)
            have.add(key)
    write_json(path, tag)


# ------------------------------------------------------------------------------------------------ colour

def s2l(c):
    c /= 255
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def l2s(c):
    c = 12.92 * c if c <= 0.0031308 else 1.055 * (max(c, 0) ** (1 / 2.4)) - 0.055
    return max(0, min(255, round(c * 255)))


def oklab(rgb):
    r, g, b = (s2l(v) for v in rgb[:3])
    l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
    m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
    s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b
    l, m, s = (math.copysign(abs(v) ** (1 / 3), v) for v in (l, m, s))
    return (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)


def from_oklab(lab):
    L, a, b = lab
    l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3
    m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3
    s = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3
    return (l2s(4.0767416621 * l - 3.3077085119 * m + 0.2309699292 * s),
            l2s(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s),
            l2s(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s))


def hexrgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


def shade(c, dl, k=1.0):
    L, a, b = oklab(c)
    return from_oklab((L + dl, a * k, b * k))


def dyed_mask(variants):
    """The pixels that differ between vanilla's (or Create's) colours of one texture: the dyed part of it."""
    w, h = variants[0].size
    data = [pixels(v) for v in variants if v.size == (w, h)]
    mask = []
    for i in range(w * h):
        px = [d[i] for d in data]
        if any(p[3] != px[0][3] for p in px):
            mask.append(True)
            continue
        spread = max(max(p[k] for p in px) - min(p[k] for p in px) for k in range(3))
        mask.append(px[0][3] > 0 and spread > 10)
    return mask


def recolour(img, src, colour, mask=None, mean=None):
    """Moves the dyed pixels of vanilla's texture in src's colour to the new colour, in OKLab: the texture's own
    offset from its dye colour (wool is lighter than its dye, terracotta duller) is carried over, or its mean set to
    `mean` (an RGB int), and its shading kept, its chroma scaled to the new colour's."""
    data = pixels(img)
    pts = [i for i, p in enumerate(data) if p[3] > 0 and (mask is None or mask[i])]
    if not pts:
        return img.copy()
    labs = {i: oklab(data[i]) for i in pts}
    sm = tuple(sum(v[k] for v in labs.values()) / len(labs) for k in range(3))
    sd = oklab(hexrgb(VANILLA[src]))
    td = oklab(hexrgb(NEW[colour]))
    tm = (td[0] + (sm[0] - sd[0]), td[1] + (sm[1] - sd[1]) * 0.5, td[2] + (sm[2] - sd[2]) * 0.5)
    if mean is not None:
        tm = oklab(hexrgb(mean))
    k = min(math.hypot(tm[1], tm[2]) / (math.hypot(sm[1], sm[2]) or 1e-6), 1.5)
    out = img.copy()
    w = img.size[0]
    pix = out.load()
    for i in pts:
        o = labs[i]
        lab = (tm[0] + (o[0] - sm[0]), tm[1] + (o[1] - sm[1]) * k, tm[2] + (o[2] - sm[2]) * k)
        pix[i % w, i // w] = from_oklab(lab) + (data[i][3],)
    return out


def texture(name):
    """A texture of vanilla's, Create's or Power Grid's, by its id: 'minecraft:block/sand' and so on."""
    ns, path = name.split(':')
    jar = {'minecraft': MC, 'create': CREATE, 'powergrid': POWERGRID}[ns]
    return jar_png(jar, f'assets/{ns}/textures/{path}.png')


def restyle(img, colour, contrast=1.0, chroma=None, mask=None, floor=0.0):
    """img's drawing in another colour, in OKLab: the mean of its pixels (those mask(x, y) takes, if given) moves to
    `colour`, and each pixel keeps its offset from that mean, its lightness times `contrast` and its hue scaled to the
    new colour's chroma (or by `chroma`), so the drawing and its shading stay as they were. No pixel goes darker than
    lightness `floor`."""
    out = img.copy()
    px = out.load()
    w, h = out.size
    pts = [(x, y) for y in range(h) for x in range(w) if px[x, y][3] and (mask is None or mask(x, y))]
    if not pts:
        return out
    labs = {p: oklab(px[p]) for p in pts}
    sm = tuple(sum(v[k] for v in labs.values()) / len(labs) for k in range(3))
    td = oklab(colour)
    k = chroma if chroma is not None else min(math.hypot(td[1], td[2]) / (math.hypot(sm[1], sm[2]) or 1e-6), 1.5)
    for p in pts:
        o = labs[p]
        lab = (max(floor, td[0] + (o[0] - sm[0]) * contrast), td[1] + (o[1] - sm[1]) * k, td[2] + (o[2] - sm[2]) * k)
        px[p] = from_oklab(lab) + (px[p][3],)
    return out


def recolour_from(jar, template, colour):
    """template: a texture's path in the jar with {c} for the colour."""
    src = SOURCE[colour]
    # white is left out: its bed has a whiter pillow than the rest, which would read as dyed
    variants = [jar_png(jar, template.format(c=v)) for v in VANILLA_NAMES
                if v != 'white' and template.format(c=v) in JAR_INDEX[jar]]
    mask = dyed_mask(variants) if len(variants) > 1 else None
    mean = TERRACOTTA.get(colour) if template.endswith('/block/{c}_terracotta.png') else None
    return recolour(jar_png(jar, template.format(c=src)), src, colour, mask, mean)


JAR_INDEX = {MC: set(MC.namelist()), CREATE: set(CREATE.namelist()), FORGE: set(FORGE.namelist())}


# ------------------------------------------------------------------------------------------------ drawn textures

# the four coal tar dyes are crystals, not vanilla's petals and powders: a little heap of shards with a lustre
# (aniline dyes crystallise with a metallic sheen). o outline, d dark, m mid, l light, h highlight
CRYSTALS = [
    '................',
    '................',
    '.......o........',
    '......olo.......',
    '......ohmo......',
    '.....ohlmmo..o..',
    '..o..olmmdo.olo.',
    '.olo.olmmdooohmo',
    'ohlmooolmddolmmo',
    'ohmmdolhmmdolmdo',
    'olmmdolmmmddlmdo',
    '.ommdoommdddmddo',
    '.oodddmmmdddddoo',
    '..oddddddddddoo.',
    '...oooooooooo...',
    '................',
]


def crystal_dye(colour):
    base = hexrgb(NEW[colour])
    pal = {'o': shade(base, -0.30, 1.1), 'd': shade(base, -0.12), 'm': base, 'l': shade(base, 0.10),
           'h': shade(base, 0.24, 0.6)}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(CRYSTALS):
        for x, ch in enumerate(row):
            if ch in pal:
                img.putpixel((x, y), pal[ch] + (255,))
    return img


def glazed_figure(colour):
    """Glazed terracotta after Victorian encaustic tiles (Taran). Each design is a 32x32 figure, symmetric under
    quarter turns about its centre; the tile is its top left quarter, so four tiles turned as vanilla's turn (the
    pinwheel) make the whole figure, and four figures' corners meet in a smaller one, as on an encaustic floor."""
    f = GLAZED[colour]
    base = hexrgb(NEW[colour])
    cream = (233, 220, 190)
    if oklab(base)[0] > 0.75:  # the pale shades: a deeper inlay and a darker ground figure
        pal = {0: base, 1: shade(cream, 0.02), 2: shade(base, -0.28, 1.4), 3: shade(base, -0.10, 1.2)}
    else:
        pal = {0: base, 1: cream, 2: shade(base, -0.16, 1.1), 3: shade(base, 0.08)}
    rnd = random.Random(colour)
    img = Image.new('RGBA', (32, 32))
    ss = 4
    for py in range(32):
        for px in range(32):
            votes = {}
            for sy in range(ss):
                for sx in range(ss):
                    reg = f(px + (sx + 0.5) / ss, py + (sy + 0.5) / ss)
                    votes[reg] = votes.get(reg, 0) + 1
            reg = max(votes, key=votes.get)
            img.putpixel((px, py), shade(pal[reg], rnd.choice((-0.025, 0, 0, 0.02))) + (255,))
    return img


def _fold(x, y):
    a, b = abs(x - 16), abs(y - 16)
    return (a, b) if a >= b else (b, a)


def _corner(x, y):
    a, b = 16 - abs(x - 16), 16 - abs(y - 16)
    return (a, b) if a >= b else (b, a)


# each design gives a point of the figure a region: 0 the ground, 1 cream inlay, 2 dark inlay, 3 a second ground

def _quatrefoil(x, y):  # plum: a quatrefoil in a frame
    a, b = _fold(x, y)
    r = math.hypot(a, b)
    lobe = math.hypot(a - 6.5, b)
    ca, cb = _corner(x, y)
    cr = math.hypot(ca, cb)
    if r < 2.2:
        return 2
    if lobe < 4.6:
        return 1 if lobe < 3.4 else 2
    if r < 7.5 and abs(a - b) < 1.2:
        return 2
    if cr < 4.5:
        return 1 if cr < 3.2 else 2
    if ca + cb < 8.5 and abs(ca - cb) < 1.1:
        return 1
    if max(abs(x - 16), abs(y - 16)) > 14.6:
        return 2
    return 0


def _fleur(x, y):  # lilac: four fleurs-de-lis about a lozenge
    dx, dy = x - 16, y - 16
    k = round(math.atan2(dy, dx) / (math.pi / 2))
    t = -k * math.pi / 2
    u = dx * math.cos(t) - dy * math.sin(t)
    v = dx * math.sin(t) + dy * math.cos(t)
    if abs(dx) + abs(dy) < 3.6:
        return 2 if abs(dx) + abs(dy) < 2.2 else 1
    if 4 < u < 13 and abs(v) < 1.6 * math.sin(math.pi * (u - 4) / 9) + 0.3:
        return 1
    for s in (-1, 1):
        d = math.hypot(u - 8.5, v - s * 3.6)
        if 1.7 < d < 3.0 and (v * s > 3.0 or u > 8.5):
            return 1
    if 6.2 < u < 7.4 and abs(v) < 3.2:
        return 2
    ca, cb = _corner(x, y)
    if ca + cb < 3.5:
        return 2
    if abs(ca - cb) < 0.9 and ca + cb < 9:
        return 3
    return 0


def _star(x, y):  # indigo: an eight-pointed star of two squares, in a border
    dx, dy = x - 16, y - 16
    s1 = max(abs(dx), abs(dy))
    s2 = max(abs(dx + dy), abs(dx - dy)) / math.sqrt(2)
    if max(s1, s2) < 3.4:
        return 2
    if min(s1, s2) < 7.6:
        return 1 if min(s1, s2) < 6.6 else 2
    ca, cb = _corner(x, y)
    if ca + cb < 5:
        return 1 if ca + cb < 3 else 2
    if max(abs(dx), abs(dy)) > 14.6:
        return 1
    return 0


def _rings(x, y):  # periwinkle: four interlaced rings
    dx, dy = x - 16, y - 16
    on = any(5.6 < math.hypot(dx - cx, dy - cy) < 7.0 for cx, cy in ((7, 0), (-7, 0), (0, 7), (0, -7)))
    r = math.hypot(dx, dy)
    if r < 2.5:
        return 2
    ca, cb = _corner(x, y)
    if math.hypot(ca, cb) < 2.6:
        return 2
    if on:
        return 1
    if r < 6 and min(abs(dx), abs(dy)) < 1.0:
        return 3
    return 0


_KEY = ['1111111', '1000001', '1011101', '1010101', '1010001', '1011111', '1000000', '1111111']


def _meander(x, y):  # malachite green: a Greek key round a plain square
    px, py = int(x), int(y)
    tx, ty = min(px, 31 - px), min(py, 31 - py)
    a, b = (tx, ty) if tx <= ty else (ty, tx)
    if a == 0:
        return 2
    if 1 <= a <= 7:
        return 1 if _KEY[b % 8][a - 1] == '1' else 0
    if a == 8:
        return 2
    d = max(abs(x - 16), abs(y - 16))
    if d < 2.5:
        return 1
    if abs(abs(x - 16) - abs(y - 16)) < 0.8 and d < 7:
        return 3
    return 0


def _rosette(x, y):  # mint: a four-petalled flower, leaves on the diagonals
    dx, dy = x - 16, y - 16
    r = math.hypot(dx, dy)
    ang = math.atan2(dy, dx)
    petal = abs(math.cos(2 * ang))
    if r < 2.4:
        return 2
    if r < 3.4 + 7.5 * petal ** 3:
        return 1 if r < 2.6 + 7.0 * petal ** 3 else 2
    if 4 < r < 2 + 10 * abs(math.sin(2 * ang)) ** 6:
        return 3
    ca, cb = _corner(x, y)
    cr = math.hypot(ca, cb)
    if cr < 5:
        return 1 if cr < 3.2 or cr > 4.2 else 0
    return 0


def _lozenge(x, y):  # maroon: nested lozenges, a chequer where four meet
    dx, dy = abs(x - 16), abs(y - 16)
    d = dx + dy
    if d < 3:
        return 1
    if d < 5:
        return 2
    if d < 9:
        return 1 if d < 8 else 0
    if 10 < d < 12:
        return 2
    ca, cb = _corner(x, y)
    if ca < 4 and cb < 4:
        return 1 if (int(ca) // 2 + int(cb) // 2) % 2 == 0 else 2
    if 15 <= d < 16.5:
        return 3
    return 0


def _roundel(x, y):  # orchid: an eight-petalled roundel in a ring
    dx, dy = x - 16, y - 16
    r = math.hypot(dx, dy)
    pet = abs(math.cos(4 * math.atan2(dy, dx)))
    if r < 2.6:
        return 2
    if r < 3.2 + 5.2 * pet ** 2:
        return 1
    if 10.2 < r < 12:
        return 2
    if 9 < r < 10.2:
        return 1
    ca, cb = _corner(x, y)
    if math.hypot(ca, cb) < 3.6:
        return 1
    return 0


def _turned(x, y):
    """A point's coordinates about the figure's centre, turned by quarter turns onto the arm along +x: u along it, v
    across it."""
    dx, dy = x - 16, y - 16
    k = round(math.atan2(dy, dx) / (math.pi / 2))
    t = -k * math.pi / 2
    return dx * math.cos(t) - dy * math.sin(t), dx * math.sin(t) + dy * math.cos(t)


def _maltese(x, y):  # ochre: a Maltese cross in a ring
    u, v = _turned(x, y)
    r = math.hypot(x - 16, y - 16)
    if r < 1.8:
        return 1
    # each arm widens outward, its end notched in a V
    if 1.0 < u and abs(v) < 0.4 + 0.5 * u and u < 8.6 + 0.6 * abs(v) and r < 11.0:
        return 2
    if r < 11.6:
        return 3
    if r < 12.9:
        return 1
    ca, cb = _corner(x, y)
    cr = math.hypot(ca, cb)
    if cr < 3.6:
        return 1 if cr < 1.8 else 2
    return 0


def _octagon(x, y):  # tan: an octagon, and a dot where four meet
    a, b = abs(x - 16), abs(y - 16)
    o = max(a, b, (a + b) / 1.38)
    if o >= 14.4:
        ca, cb = _corner(x, y)
        return 1 if ca + cb < 2.4 else 2
    if o > 13.2:
        return 1
    if 10.2 < o < 11.4:
        return 2
    ast = (a ** (2 / 3) + b ** (2 / 3)) ** 1.5
    if ast < 6.2:
        return 2 if ast > 2.2 else 1
    return 0


def _sunburst(x, y):  # sienna: a sun of sixteen rays, long and short
    dx, dy = x - 16, y - 16
    r = math.hypot(dx, dy)
    ang = math.atan2(dy, dx)
    if r < 2.4:
        return 1
    if r < 4.0:
        return 2
    step = math.pi / 8
    k = round(ang / step)
    off = abs(ang - k * step) * r  # distance across the nearest ray
    long_ = k % 2 == 0
    reach = 15.5 if long_ else 10.5
    if r < reach and off < 1.9 * (1 - (r - 4.0) / (reach - 4.0)) + 0.3:
        return 1 if long_ else 2
    ca, cb = _corner(x, y)
    if ca + cb < 4.4 and min(ca, cb) < 1.1:
        return 3
    return 0


# a tulip, its cup up (row 0 is furthest from the figure's middle), for _tulips to stand on each arm
_TULIP = [
    '....1....',
    '.1..1..1.',
    '.11.1.11.',
    '.1111111.',
    '.1111111.',
    '.1111111.',
    '..11111..',
    '...111...',
    '....2....',
    '.33.2.33.',
    '..33233..',
    '....2....',
]


def _tulips(x, y):  # coral: four tulips round a lozenge
    u, v = _turned(x, y)
    row = int(math.floor(14.0 - u))
    col = int(math.floor(v + 4.5))
    if 0 <= row < len(_TULIP) and 0 <= col < 9:
        ch = _TULIP[row][col]
        if ch != '.':
            return int(ch)
    d = abs(x - 16) + abs(y - 16)
    if d < 2.6:
        return 2 if d > 1.2 else 1
    ca, cb = _corner(x, y)
    if ca + cb < 2.6:
        return 2
    return 0


def _ripples(x, y):  # teal: ripples spreading from where four tiles meet
    ca, cb = _corner(x, y)
    cr = math.hypot(ca, cb)
    for ring, reg in ((3.4, 1), (6.9, 2), (10.4, 1)):
        if abs(cr - ring) < 0.65:
            return reg
    if cr < 1.6:
        return 2
    r = math.hypot(x - 16, y - 16)
    if r < 2.2:
        return 1
    if r < 3.4:
        return 2
    a, b = _fold(x, y)
    if b < 0.7 and 3.4 <= a < 5.8:
        return 3
    return 0


def _astroid(x, y):  # aqua: a four-pointed star of arcs, a ring in each crook
    a, b = abs(x - 16), abs(y - 16)
    ast = (a ** (2 / 3) + b ** (2 / 3)) ** 1.5
    if ast < 2.4:
        return 1
    if ast < 6.0:
        return 3
    if ast < 7.0:
        return 2
    if ast < 14.8:
        return 1
    d = math.hypot(a - 9.0, b - 9.0)
    if d < 2.9:
        return 2 if d > 1.6 else 3
    ca, cb = _corner(x, y)
    if ca + cb < 2.6:
        return 2
    return 0


def _pinwheel(x, y):  # forest green: four leaves swirling round
    dx, dy = x - 16, y - 16
    r = math.hypot(dx, dy)
    ang = math.atan2(dy, dx)
    if r < 2.6:
        return 2
    if r < 14.6:
        best = 9.0
        for k in range(4):
            mid = k * math.pi / 2 + 0.065 * r  # the leaf's midrib, curling as it goes out
            d = (ang - mid + math.pi) % (2 * math.pi) - math.pi
            best = min(best, abs(d) * r)
        t = (r - 2.6) / 12.0
        width = 3.8 * math.sin(math.pi * t ** 0.9)
        if best < width:
            return 2 if best < 0.5 and 0.12 < t < 0.85 else 1
    ca, cb = _corner(x, y)
    if math.hypot(ca, cb) < 3.4:
        return 3
    return 0


def _trellis(x, y):  # sage: a trellis, a flower in every opening
    u, v = x - 16, y - 16
    p, q = (u + v) % 16, (u - v) % 16
    if abs(p - 8) < 0.8 or abs(q - 8) < 0.8:
        return 2
    pp, qq = min(p, 16 - p), min(q, 16 - q)
    d = math.hypot(pp, qq) / math.sqrt(2)  # from the middle of the opening
    if d < 0.9:
        return 2
    if d < 2.6:
        return 1
    if max(pp, qq) > 6.0:
        return 3
    return 0


GLAZED = {'plum': _quatrefoil, 'lilac': _fleur, 'indigo': _star, 'periwinkle': _rings,
          'malachite_green': _meander, 'mint': _rosette, 'maroon': _lozenge, 'orchid': _roundel,
          'ochre': _maltese, 'tan': _octagon, 'sienna': _sunburst, 'coral': _tulips,
          'teal': _ripples, 'aqua': _astroid, 'forest_green': _pinwheel, 'sage': _trellis}


# ------------------------------------------------------------------------------------------------ vanilla

def ours(text, colour):
    """A vanilla purple file, made the new colour's: purple things become ours, everything else stays vanilla's."""
    text = re.sub(r'minecraft:(block/|item/)?purple_', lambda m: f'mcremix:{m.group(1) or ""}{colour}_', text)
    text = text.replace('forge:dyes/purple', f'forge:dyes/{colour}')
    return text


def kind_of(name):
    """'purple_stained_glass_pane_noside' -> 'stained_glass_pane'."""
    rest = name[len('purple_'):]
    return max((k for k in KINDS if rest.startswith(k)), key=len, default=None)


def gen_vanilla_assets():
    for name in jar_names(MC, 'assets/minecraft/blockstates/purple_'):
        for c in NAMES:
            write_json(res('assets', 'mcremix', 'blockstates', os.path.basename(name).replace('purple', c, 1)),
                       json.loads(ours(MC.read(name).decode(), c)))
    textures = set()
    for folder in ('block', 'item'):
        for name in jar_names(MC, f'assets/minecraft/models/{folder}/purple_'):
            base = os.path.basename(name)
            for c in NAMES:
                model = json.loads(ours(MC.read(name).decode(), c))
                kind = kind_of(base[:-5])
                if kind in RENDER_TYPES:
                    model['render_type'] = RENDER_TYPES[kind]
                for t in model.get('textures', {}).values():
                    if t.startswith('mcremix:'):
                        textures.add(t[len('mcremix:'):].replace(c, '{c}', 1))
                write_json(res('assets', 'mcremix', 'models', folder, base.replace('purple', c, 1)), model)
    for t in sorted(textures):
        for c in NAMES:
            out = res('assets', 'mcremix', 'textures', t.format(c=c) + '.png')
            if t == 'block/{c}_glazed_terracotta':
                save_png(glazed_figure(c).crop((0, 0, 16, 16)), out)
            elif t == 'item/{c}_dye':
                if c in EARTH:  # ground earth, heaped as vanilla's cocoa-brown dye
                    save_png(recolour(jar_png(MC, 'assets/minecraft/textures/item/brown_dye.png'), 'brown', c), out)
                elif c in BASE:
                    save_png(crystal_dye(c), out)
                else:  # the pale shades are mixed dyes, so they look like vanilla's mixed dyes (pink, lime...)
                    save_png(recolour(jar_png(MC, 'assets/minecraft/textures/item/purple_dye.png'), 'purple', c), out)
            else:
                save_png(recolour_from(MC, f'assets/minecraft/textures/{t}.png', c), out)
    for c in NAMES:
        # beds' and shulker boxes' textures are looked up in vanilla's namespace by colour name (Sheets)
        save_png(recolour_from(MC, 'assets/minecraft/textures/entity/bed/{c}.png', c),
                 res('assets', 'minecraft', 'textures', 'entity', 'bed', c + '.png'))
        save_png(recolour_from(MC, 'assets/minecraft/textures/entity/shulker/shulker_{c}.png', c),
                 res('assets', 'minecraft', 'textures', 'entity', 'shulker', f'shulker_{c}.png'))
        # a llama's carpet (LlamaDecorLayerMixin)
        save_png(recolour_from(MC, 'assets/minecraft/textures/entity/llama/decor/{c}.png', c),
                 res('assets', 'mcremix', 'textures', 'entity', 'llama', 'decor', c + '.png'))


def mixes():
    """Each mixed dye's two dyes: a pale shade's base and white, orchid's plum and pink."""
    return {**{pale: (base, 'white') for pale, base in PALE.items()}, **MIXED}


def gen_dye_recipes():
    """The 0.58.0 base dyes, each from something the mod already makes, so a player can guess the way: ochre is ground
    bog iron (limonite, the yellow earth painters dug), fired into sienna as raw sienna is burnt; teal is verdigris,
    the crust copper grows in vinegar in the air; forest green is naphthol green, naphthol nitrosated and taken up by
    iron, as wool was dyed dark green."""
    write_json(res('data', 'mcremix', 'recipes', 'milling', 'ochre_dye.json'), {
        'type': 'create:milling', 'processingTime': 150,
        'ingredients': [{'item': 'mcremix:bog_iron'}],
        'results': [{'item': 'mcremix:ochre_dye', 'count': 2}, {'item': 'mcremix:ochre_dye', 'chance': 0.25}]})
    write_json(res('data', 'mcremix', 'recipes', 'firing', 'sienna_dye.json'), {
        'type': 'mcremix:firing', 'ingredient': {'item': 'mcremix:ochre_dye'},
        'result': {'item': 'mcremix:sienna_dye'}, 'heat': 'hot', 'time': 200})
    write_json(res('data', 'mcremix', 'recipes', 'airing', 'teal_dye.json'), {
        'type': 'mcremix:airing', 'processingTime': 400,
        'ingredients': [{'tag': 'forge:ingots/copper'}, {'fluid': 'mcremix:vinegar', 'amount': 250}],
        'results': [{'item': 'mcremix:teal_dye', 'count': 4}]})
    write_json(res('data', 'mcremix', 'recipes', 'mixing', 'forest_green_dye.json'), {
        'type': 'create:mixing',
        'ingredients': [{'item': 'mcremix:naphthol'}, {'item': 'mcremix:naphthol'}, {'item': 'mcremix:sodium_nitrite'},
                        {'fluid': 'mcremix:ferric_chloride', 'amount': 250}],
        'results': [{'item': 'mcremix:forest_green_dye', 'count': 8}]})


def wool_like(kind, colour):
    return f'mcremix:{colour}_{kind}' if colour in NAMES else f'minecraft:{colour}_{kind}'


def dye_item(colour):
    return wool_like('dye', colour)


def gen_vanilla_data():
    for name in jar_names(MC, 'data/minecraft/loot_tables/blocks/purple_'):
        for c in NAMES:
            write_json(res('data', 'mcremix', 'loot_tables', 'blocks', os.path.basename(name).replace('purple', c, 1)),
                       json.loads(ours(MC.read(name).decode(), c)))
    for c in NAMES:
        write_json(res('data', 'mcremix', 'loot_tables', 'entities', 'sheep', c + '.json'),
                   json.loads(ours(MC.read('data/minecraft/loot_tables/entities/sheep/purple.json').decode(), c)))
    for name in jar_names(MC, 'data/minecraft/recipes/'):
        base = os.path.basename(name)
        if 'purple' not in base or base in SKIP_RECIPES or base.startswith('dye_purple_'):
            continue
        for c in NAMES:
            write_json(res('data', 'mcremix', 'recipes', base.replace('purple', c, 1)),
                       json.loads(ours(MC.read(name).decode(), c)))
    # dyeing wool, carpets and beds: each colour's recipe takes any other colour's, so vanilla's are written again
    # (in vanilla's namespace, over its own) to take ours as well
    for kind, category, group in (('wool', 'building', 'wool'), ('carpet', 'building', 'carpet'),
                                  ('bed', 'building', 'bed')):
        for c in ALL:
            recipe = {'type': 'minecraft:crafting_shapeless', 'category': category, 'group': group,
                      'ingredients': [{'item': dye_item(c)},
                                      [{'item': wool_like(kind, o)} for o in ALL if o != c]],
                      'result': {'item': wool_like(kind, c)}}
            ns = 'mcremix' if c in NAMES else 'minecraft'
            write_json(res('data', ns, 'recipes', f'dye_{c}_{kind}.json'), recipe)
    for shade, (base, other) in mixes().items():
        write_json(res('data', 'mcremix', 'recipes', f'{shade}_dye.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': f'{shade}_dye',
            'ingredients': [{'item': dye_item(base)}, {'item': dye_item(other)}],
            'result': {'item': dye_item(shade), 'count': 2}})
    # what unlocks each recipe in the recipe book: vanilla's advancements for its purple recipes, made ours, and one
    # for each pale shade like vanilla's for pink from red and white
    for name in jar_names(MC, 'data/minecraft/advancements/recipes/'):
        base = os.path.basename(name)
        if 'purple' not in base or base in SKIP_RECIPES:
            continue
        rel = name[len('data/minecraft/advancements/'):]
        for c in NAMES:
            text = MC.read(name).decode().replace('minecraft:dye_purple_', f'mcremix:dye_{c}_')
            text = ours(text, c).replace('has_purple_', f'has_{c}_')
            write_json(res('data', 'mcremix', 'advancements', *rel.replace('purple', c).split('/')), json.loads(text))
    template = MC.read('data/minecraft/advancements/recipes/misc/pink_dye_from_red_white_dye.json').decode()
    for shade, (base, _) in mixes().items():
        text = (template.replace('minecraft:pink_dye_from_red_white_dye', f'mcremix:{shade}_dye')
                .replace('minecraft:red_dye', dye_item(base)).replace('has_red_dye', f'has_{base}_dye'))
        write_json(res('data', 'mcremix', 'advancements', 'recipes', 'misc', f'{shade}_dye.json'), json.loads(text))
    # tags: wherever vanilla or Forge lists a purple thing, ours go too
    for jar, ns_prefix in ((MC, 'data/minecraft/tags/'), (FORGE, 'data/forge/tags/')):
        for name in jar_names(jar, ns_prefix):
            text = jar.read(name).decode()
            ns = ns_prefix.split('/')[1]
            rel = name[len(f'data/{ns}/tags/'):]
            if 'purple' in rel:  # a tag of its own per colour (forge:dyes/purple)
                for c in NAMES:
                    vals = [ours(v, c) for v in jar_json(jar, name)['values']]
                    merge_tag(res('data', ns, 'tags', rel.replace('purple', c)), vals)
                continue
            if 'purple' not in text:
                continue
            vals = []
            for v in jar_json(jar, name)['values']:
                if isinstance(v, str) and 'purple' in v:
                    vals += [ours(v, c) for c in NAMES]
            if vals:
                merge_tag(res('data', ns, 'tags', rel), vals)


def vanilla_lang():
    en = jar_json(MC, 'assets/minecraft/lang/en_us.json')
    lang = {}
    for key, value in en.items():
        for c in NAMES:
            m = re.match(r'(block|item)\.minecraft\.purple_(.*)$', key)
            if m and kind_of('purple_' + m.group(2)):
                lang[f'{m.group(1)}.mcremix.{c}_{m.group(2)}'] = value.replace('Purple', DISPLAY[c])
            elif key.endswith('.purple'):  # banner patterns, firework stars, shields, colour names
                lang[key[:-len('purple')] + c] = value.replace('Purple', DISPLAY[c])
    return lang


# ------------------------------------------------------------------------------------------------ Create

def create_ours(text, colour):
    """A Create purple file, made the new colour's: vanilla's purple things become ours, Create's stay Create's."""
    return re.sub(r'purple', colour, ours(text, colour))


def gen_create():
    """Create registers its seats, sails, valve handles, toolboxes, postboxes, table cloths and nixie tubes for every
    colour DyeColor has, so it has sixteen more of each: their files go in Create's namespace, from its purple ones."""
    for name in CREATE.namelist():
        if 'purple' not in os.path.basename(name) and '/purple.' not in name and '/purple/' not in name:
            continue
        if name.startswith('assets/create/textures/'):
            for c in NAMES:
                out = res(*name.replace('purple', c).split('/'))
                if name.endswith('.png'):
                    save_png(recolour_from(CREATE, name.replace('purple', '{c}'), c), out)
                else:
                    os.makedirs(os.path.dirname(out), exist_ok=True)
                    open(out, 'wb').write(CREATE.read(name))
        elif name.endswith('.json') and (name.startswith('assets/create/') or
                                         name.startswith('data/create/loot_tables/') or
                                         name.startswith('data/create/recipes/crafting/') or
                                         name.startswith('data/create/advancements/recipes/')):
            if 'compat' in name:
                continue
            for c in NAMES:
                write_json(res(*name.replace('purple', c).split('/')),
                           json.loads(create_ours(CREATE.read(name).decode(), c)))
    for name in CREATE.namelist():
        if '/tags/' not in name or not name.endswith('.json'):
            continue
        data = jar_json(CREATE, name)
        vals = []
        for v in data['values']:
            if isinstance(v, str) and v.startswith('create:purple_'):  # Create's own dyed blocks
                vals += [v.replace('purple', c) for c in NAMES]
            elif isinstance(v, str) and v.startswith('minecraft:purple_'):  # vanilla's, listed by Create (shulker boxes)
                vals += [ours(v, c) for c in NAMES]
        if vals:
            merge_tag(res(*name.split('/')), vals)


def create_lang():
    en = jar_json(CREATE, 'assets/create/lang/en_us.json')
    lang = {}
    for key, value in en.items():
        if key.startswith('block.create.purple_') or key.startswith('item.create.purple_'):
            for c in NAMES:
                lang[key.replace('purple', c)] = value.replace('Purple', DISPLAY[c])
    return lang


# ------------------------------------------------------------------------------------------------

def gen_colours():
    gen_vanilla_assets()
    gen_vanilla_data()
    gen_dye_recipes()
    gen_create()
    path = res('assets', 'mcremix', 'lang', 'en_us.json')
    lang = json.load(open(path)) if os.path.exists(path) else {}
    lang.update(vanilla_lang())
    lang.update(create_lang())
    write_json(path, lang)


if __name__ == '__main__':
    gen_colours()
