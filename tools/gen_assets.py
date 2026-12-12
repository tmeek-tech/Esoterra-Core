#!/usr/bin/env python3
"""
Generates Esoterra: Core's resource files: textures, block/item models, blockstates, lang, loot tables,
tags, recipes, ponder schematics and ponder text. Run from the repository root:

    python3 tools/gen_assets.py

Everything it writes is plain data and is committed, so the mod builds without running this script.
It owns src/main/resources/assets/esoterra_core and src/main/resources/data outright and wipes them first: edit this
script, not the files it writes.
Ponder text is read straight out of the scene classes so the English stays next to the scene code.
Needs Pillow (python3 -m pip install pillow).
"""
import colorsys
import glob
import gzip
import io
import json
import math
import os
import random
import re
import struct
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'esoterra_core')
DATA = os.path.join(RES, 'data')
MASKS = json.load(open(os.path.join(ROOT, 'tools', 'uv_masks.json')))


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def asset(*parts):
    return os.path.join(ASSETS, *parts)


def data(ns, *parts):
    return os.path.join(DATA, ns, *parts)


# ------------------------------------------------------------------------------------------------ variants

STAGES = ['unaffected', 'exposed', 'weathered', 'oxidized']
PARTS = ['shaft', 'cogwheel', 'large_cogwheel', 'gearbox', 'clutch', 'gearshift', 'chain_drive', 'chain_gearshift',
         'bracket']
# parts in a casing, with a model of their own for the item
CASED = ('gearbox', 'clutch', 'gearshift', 'chain_drive', 'chain_gearshift')
CHAINS = ('chain_drive', 'chain_gearshift')
# shafts and cogs, which turn in the open and need a friction point to hold them (FrictionPoints)
BARE = ('shaft', 'cogwheel', 'large_cogwheel')
# brass comes as every part but these (Taran, 0.23.0): its shafts, cogs, gearbox, chain drive and bracket are clockwork
# to look at, and Create's brass-cased blocks do the switching
NO_BRASS = ('clutch', 'gearshift', 'chain_gearshift')
# how far a bare part of each material may reach from the friction point holding it (KineticMaterial.span)
# how far a bare shaft or cog reaches from a support: twice the 0.15.0 spans since 0.27.0 (Taran asked for longer)
SPANS = {'wooden': 2, 'brass': 2, 'copper': 4, 'iron': 4, 'steel': 6, 'aluminium': 6, 'titanium': 6}


# metals that rust, and only where they get wet; copper oxidizes anywhere
RUSTING = ('iron', 'steel')

# the woods wooden parts are cut from, as in WoodSpecies. Each part looks like its wood and nothing else changes,
# except that crimson and warped, being stems, do not burn
WOODS = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'bamboo', 'crimson', 'warped']
FIREPROOF_WOODS = ('crimson', 'warped')
WOOD_PARTS = ['shaft', 'gearbox', 'clutch', 'gearshift', 'bracket']


def wood_logs(wood):
    """The tag of a wood's logs, the bark-covered and stripped ones alike."""
    return {'bamboo': 'minecraft:bamboo_blocks', 'crimson': 'minecraft:crimson_stems',
            'warped': 'minecraft:warped_stems'}.get(wood, f'minecraft:{wood}_logs')


def stripped_wood(wood):
    """A wood's stripped log and stripped wood, the casing its gearbox and clutch are built in."""
    if wood == 'bamboo':
        return [item('minecraft:stripped_bamboo_block')]
    if wood in FIREPROOF_WOODS:
        return [item(f'minecraft:stripped_{wood}_stem'), item(f'minecraft:stripped_{wood}_hyphae')]
    return [item(f'minecraft:stripped_{wood}_log'), item(f'minecraft:stripped_{wood}_wood')]


# titanium's temper colours (Tints), kept in the stage slot weathering metals use: grey, then gold, purple and blue
TINT_PREFIXES = {'unaffected': '', 'exposed': 'gold_tinted_', 'weathered': 'purple_tinted_', 'oxidized': 'blue_tinted_'}
TINTED = [prefix + 'titanium' for prefix in TINT_PREFIXES.values()]


def stage_prefix(material, stage):
    if material == 'titanium':
        return TINT_PREFIXES[stage]
    return {'unaffected': '', 'exposed': 'exposed_', 'weathered': 'weathered_',
            'oxidized': 'rusted_' if material in RUSTING else 'oxidized_'}[stage]


def past_last_stage(material, stage):
    """Steel rusts no further than its first stage (Taran, 0.28.0); its later parts stay only for worlds that have them."""
    return material == 'steel' and stage in STAGES[2:]


def holds_only(look):
    """A tint of titanium, which only what holds a part takes: its shafts and cogs never heat, so they stay plain."""
    return look in TINTED[1:]


def variants():
    """(name, material, part, stage, waxed, texture_stage_name) in registration order."""
    out = [(f'{wood}_{part}', 'wooden', part, 'unaffected', False, wood) for wood in WOODS for part in WOOD_PARTS]
    # brass never tarnishes, so there is one of each part it comes as and nothing to wax
    out += [(f'brass_{part}', 'brass', part, 'unaffected', False, 'brass') for part in PARTS if part not in NO_BRASS]
    for material in ['copper', 'iron', 'steel']:
        for part in PARTS:
            for waxed in [False, True]:
                for stage in STAGES:
                    tex = stage_prefix(material, stage) + material
                    name = ('waxed_' if waxed else '') + tex + '_' + part
                    out.append((name, material, part, stage, waxed, tex))
    # aluminium never weathers, so there is one of each part and nothing to wax
    out += [(f'aluminium_{part}', 'aluminium', part, 'unaffected', False, 'aluminium') for part in PARTS]
    # nor does titanium, but what holds a part keeps the temper colour heat gives it, so each holder comes in four
    # tints; its bare shafts and cogs come plain
    out += [(stage_prefix('titanium', stage) + 'titanium_' + part, 'titanium', part, stage, False,
             stage_prefix('titanium', stage) + 'titanium')
            for part in PARTS for stage in (STAGES[:1] if part in BARE else STAGES)]
    return out


VARIANTS = variants()
# a texture's place in this list seeds its noise, so oak (the one wood there once was) comes first, then the other
# woods, aluminium, brass and titanium's tints in the order they came, which keeps every texture made before them as
# it was
TEXTURE_STAGES = ['oak', 'copper', 'exposed_copper', 'weathered_copper', 'oxidized_copper',
                  'iron', 'exposed_iron', 'weathered_iron', 'rusted_iron',
                  'steel', 'exposed_steel', 'weathered_steel', 'rusted_steel'] + WOODS[1:] + ['aluminium', 'brass'] \
    + TINTED

# ------------------------------------------------------------------------------------------------ textures

PALETTES = {
    # base, dark, light, speck (None = no specks). Each wood's colours come from its planks, at oak's contrast
    'oak': ((0xB8, 0x94, 0x5F), (0x8A, 0x68, 0x3C), (0xCF, 0xAE, 0x7A), None),
    'spruce': ((0x80, 0x5E, 0x36), (0x5B, 0x43, 0x27), (0x95, 0x6E, 0x3F), None),
    'birch': ((0xD1, 0xC0, 0x80), (0x96, 0x89, 0x5C), (0xF4, 0xDF, 0x95), None),
    'jungle': ((0xB2, 0x7F, 0x58), (0x7F, 0x5B, 0x3F), (0xD0, 0x94, 0x66), None),
    'acacia': ((0xB6, 0x62, 0x35), (0x82, 0x46, 0x26), (0xD4, 0x72, 0x3D), None),
    'dark_oak': ((0x4C, 0x31, 0x18), (0x36, 0x23, 0x11), (0x58, 0x39, 0x1C), None),
    'mangrove': ((0x7E, 0x3C, 0x37), (0x5A, 0x2B, 0x27), (0x92, 0x46, 0x40), None),
    # cherry planks are pale and low in contrast; at oak's contrast its shadows went grey, so they stay pink
    'cherry': ((0xE6, 0xAE, 0xAA), (0xC0, 0x7E, 0x7E), (0xF6, 0xCE, 0xC8), None),
    'bamboo': ((0xD3, 0xBB, 0x51), (0x97, 0x86, 0x3A), (0xF6, 0xDA, 0x5F), None),
    'crimson': ((0x6E, 0x36, 0x4E), (0x4F, 0x27, 0x38), (0x80, 0x3F, 0x5B), None),
    'warped': ((0x2B, 0x74, 0x6A), (0x1F, 0x53, 0x4C), (0x32, 0x87, 0x7C), None),
    'copper': ((0xE0, 0x79, 0x52), (0xA4, 0x4C, 0x2F), (0xF4, 0xA6, 0x80), None),
    'exposed_copper': ((0xAE, 0x86, 0x6C), (0x7E, 0x60, 0x50), (0xC9, 0xA4, 0x88), (0x7F, 0xA8, 0x8A)),
    'weathered_copper': ((0x6B, 0xA0, 0x7E), (0x4B, 0x76, 0x5D), (0x8D, 0xBE, 0x9C), (0xA4, 0x7A, 0x5E)),
    'oxidized_copper': ((0x52, 0xA3, 0x8B), (0x37, 0x78, 0x66), (0x76, 0xC4, 0xAB), (0x3F, 0x8E, 0x77)),
    'iron': ((0xC4, 0xC4, 0xC4), (0x86, 0x86, 0x86), (0xE6, 0xE6, 0xE6), None),
    # exposed and weathered iron, and exposed steel, are drawn clean and rusted in patches (RUST_PATCHES)
    'exposed_iron': ((0xB5, 0xA9, 0x9E), (0x80, 0x76, 0x6E), (0xD6, 0xCD, 0xC4), None),
    'weathered_iron': ((0xA3, 0x6E, 0x4C), (0x72, 0x48, 0x2E), (0xC4, 0x8E, 0x66), None),
    'rusted_iron': ((0x8C, 0x4B, 0x27), (0x5C, 0x2D, 0x15), (0xB2, 0x68, 0x3A), (0xC2, 0x6A, 0x2C)),
    # steel is a dark gunmetal grey, as Create's girders and industrial iron are, and rusts a deeper brown
    'steel': ((0x52, 0x53, 0x57), (0x33, 0x33, 0x38), (0x7C, 0x7A, 0x7B), None),
    'exposed_steel': ((0x5E, 0x56, 0x52), (0x3A, 0x34, 0x32), (0x84, 0x7A, 0x74), None),
    'weathered_steel': ((0x7A, 0x4E, 0x36), (0x50, 0x32, 0x22), (0x9A, 0x6A, 0x4A), (0x52, 0x53, 0x57)),
    'rusted_steel': ((0x76, 0x3E, 0x22), (0x4A, 0x24, 0x12), (0x9A, 0x58, 0x32), (0xB0, 0x60, 0x2A)),
    # aluminium is paler than iron and a little blue, and never weathers
    'aluminium': ((0xCC, 0xD3, 0xDA), (0x92, 0x9B, 0xA6), (0xEE, 0xF2, 0xF6), None),
    # nickel (0.127.0) a warm silver, a touch yellower than iron's grey, and never weathers: the metal fluorine's
    # pipes, pumps, tanks and vats are made of
    'nickel': ((0xC9, 0xC3, 0xB5), (0x8E, 0x88, 0x7C), (0xEB, 0xE7, 0xDC), None),
    # brass, polished like a clock's works, never tarnishes
    'brass': ((0xD9, 0xA9, 0x4C), (0x9C, 0x6B, 0x26), (0xF6, 0xD8, 0x7C), None),
    # titanium is a paler, warmer grey than steel, polished bright (Taran, 0.23.0: shinier), and heat tints what holds
    # its parts gold, then purple, then blue, each flecked with the next as real temper colours run into each other.
    # The tints are faint, the metal's own grey showing through: each colour is two fifths of the way from titanium's
    # grey to the full temper colour
    'titanium': ((0x8E, 0x8A, 0x87), (0x4A, 0x47, 0x46), (0xE2, 0xDE, 0xD9), None),
    # tin (0.45.0) a bright grey with a touch of yellow, where aluminium is a little blue; lead a dull blue-grey;
    # bronze a warm golden brown, browner than brass and darker than copper (gen_metals)
    'tin': ((0xB8, 0xB7, 0xAC), (0x80, 0x7F, 0x75), (0xDE, 0xDD, 0xD3), None),
    'lead': ((0x6E, 0x73, 0x84), (0x4C, 0x50, 0x5E), (0x96, 0x9A, 0xAC), None),
    'bronze': ((0xB4, 0x7A, 0x40), (0x7E, 0x50, 0x28), (0xDA, 0xA4, 0x62), None),
    # the old metals (0.121.0, gen_old_metals): silver a bright warm white, brighter than tin and aluminium; antimony a
    # bluish silver, bluer than zinc; bismuth a pinkish silver
    'silver': ((0xD4, 0xD2, 0xCC), (0x92, 0x90, 0x8A), (0xF6, 0xF5, 0xF0), None),
    'antimony': ((0xA8, 0xAE, 0xBA), (0x6C, 0x72, 0x80), (0xD2, 0xD8, 0xE2), None),
    'bismuth': ((0xC4, 0xB4, 0xB8), (0x84, 0x74, 0x7A), (0xE6, 0xDA, 0xDE), None),
    'gold_tinted_titanium': ((0xA3, 0x91, 0x6F), (0x62, 0x52, 0x3A), (0xE4, 0xD5, 0xB3), (0x93, 0x7E, 0x8A)),
    'purple_tinted_titanium': ((0x8D, 0x77, 0x90), (0x51, 0x41, 0x54), (0xD0, 0xBB, 0xD0), (0x7A, 0x82, 0x9E)),
    'blue_tinted_titanium': ((0x74, 0x7E, 0x98), (0x3E, 0x45, 0x5A), (0xBA, 0xC4, 0xD9), (0x87, 0x9B, 0xA8)),
}


def clamp(v):
    return max(0, min(255, int(v)))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


# ------------------------------------------------------------------------------------------------ rust

# How rust lies on iron and steel since 0.52.2. Taran marked every exposed iron, weathered iron and exposed steel
# texture, and the rusted iron large cogwheel, as not fitting modern Minecraft: their rust was single pixels strewn at
# random, salt and pepper. Those looks are now drawn clean, and rust_patches lays their rust on afterwards in patches a
# few pixels across, as vanilla's copper weathers, gathered where water sits: in crevices and seams, round rivets and
# along a part's edges. A patch keeps the lightness of what it covers, so the drawing under it stays. Each look gives
# the colours of its patches (base, dark, light, as a palette), the share of the metal they cover, how strongly they
# seek crevices (on weathered iron the patches are the bare iron left in the rust, which crevices hold least) and how
# light a patch is against what it covers. Rusted iron keeps its specks, but on the large cogwheel, which Taran marked:
# its brighter flakes of rust lie in patches too, as 'rusted_iron_large_cogwheel'.
RUST_PATCHES = {
    'exposed_iron': {'colours': ((0xC0, 0x7C, 0x50), (0x96, 0x5C, 0x3C), (0xDC, 0xA0, 0x74)), 'cover': 0.16,
                     'seek': 1.0, 'light': 0.86},
    'weathered_iron': {'colours': ((0xB5, 0xA9, 0x9E), (0x80, 0x76, 0x6E), (0xD6, 0xCD, 0xC4)), 'cover': 0.28,
                       'seek': -0.5, 'light': 1.04},
    'exposed_steel': {'colours': ((0x7A, 0x4E, 0x36), (0x50, 0x32, 0x22), (0x9A, 0x6A, 0x4A)), 'cover': 0.16,
                      'seek': 1.0, 'light': 1.08},
    'rusted_iron_large_cogwheel': {'colours': ((0xC2, 0x6A, 0x2C), (0x8E, 0x48, 0x1E), (0xD8, 0x86, 0x44)),
                                   'cover': 0.2, 'seek': 1.0, 'light': 1.08, 'body': 'rusted_iron'},
}


def luma(c):
    return .299 * c[0] + .587 * c[1] + .114 * c[2]


def periodic_noise(w, h, rnd, cells):
    """Smooth value noise over a w by h texture, the same at opposite edges so a texture that tiles joins up: one
    octave for each (pixels across a cell, weight) in cells."""
    out = [[0.0] * w for _ in range(h)]
    for cell, weight in cells:
        nx, ny = max(1, round(w / cell)), max(1, round(h / cell))
        grid = [[rnd.random() for _ in range(nx)] for _ in range(ny)]
        for y in range(h):
            gy = (y + .5) * ny / h - .5
            y0 = math.floor(gy)
            fy = (gy - y0) ** 2 * (3 - 2 * (gy - y0))
            for x in range(w):
                gx = (x + .5) * nx / w - .5
                x0 = math.floor(gx)
                fx = (gx - x0) ** 2 * (3 - 2 * (gx - x0))
                row0, row1 = grid[y0 % ny], grid[(y0 + 1) % ny]
                top = row0[x0 % nx] * (1 - fx) + row0[(x0 + 1) % nx] * fx
                bottom = row1[x0 % nx] * (1 - fx) + row1[(x0 + 1) % nx] * fx
                out[y][x] += weight * (top * (1 - fy) + bottom * fy)
    return out


def palette_place(palette, c):
    """How far along a palette, from its dark (0) through its base to its light (1), colour c's lightness is."""
    base, dark, light = palette[:3]
    lc, ld, lb, ll = luma(c), luma(dark), luma(base), luma(light)
    if lc <= ld:
        return 0.0
    if lc <= lb:
        return 0.5 * (lc - ld) / (lb - ld)
    return min(1.0, 0.5 + 0.5 * (lc - lb) / (ll - lb))


def rust_patches(img, look, seed, metal=None, cover=None):
    """img with its look's rust laid on in patches (RUST_PATCHES), over the pixels `metal` says are metal (all it
    draws, if None), and returned; a look that does not rust comes back as it was. Noise a few pixels across, nudged
    toward crevices and edges (pixels darker than those round them, and those beside what is not metal), is cut at the
    share of the metal the look covers (or `cover`). A patch is strong in its middle and faint at its rim, takes the
    patch colour at the place along the look's palette of the pixel it covers, at that pixel's own lightness, and has
    no lone pixels: one with no patch beside it goes, and a gap with patch on three sides fills."""
    if look not in RUST_PATCHES:
        return img
    spec = RUST_PATCHES[look]
    body = PALETTES[spec.get('body', look)]
    px = img.load()
    w, h = img.size
    cells = {(x, y) for y in range(h) for x in range(w) if px[x, y][3] and (metal is None or metal(x, y))}
    if not cells:
        return img
    rnd = random.Random(seed * 7919 + 4513)
    noise = periodic_noise(w, h, rnd, ((4, 0.7), (2, 0.3)))
    sides = ((1, 0), (-1, 0), (0, 1), (0, -1))
    value = {}
    for (x, y) in cells:
        own = luma(px[x, y])
        around = [luma(px[x + dx, y + dy]) for dx in (-1, 0, 1) for dy in (-1, 0, 1)
                  if (dx or dy) and (x + dx, y + dy) in cells]
        crevice = 0.0
        if around:
            m = sum(around) / len(around)
            crevice = max(-1.0, min(1.0, (m - own) / max(20.0, m) * 4))
        edge = sum(1 for dx, dy in sides if 0 <= x + dx < w and 0 <= y + dy < h and (x + dx, y + dy) not in cells)
        value[(x, y)] = noise[y][x] + spec['seek'] * (0.12 * crevice + 0.05 * min(edge, 2))
    ordered = sorted(value.values())
    cut = ordered[min(len(ordered) - 1, int(len(ordered) * (1 - (cover if cover is not None else spec['cover']))))]
    span = (ordered[-1] - cut) or 1.0
    strength = {c: (0.8 if v - cut > 0.25 * span else 0.45) for c, v in value.items() if v > cut}
    for (x, y) in list(strength):
        if not any((x + dx, y + dy) in strength for dx, dy in sides):
            del strength[(x, y)]
    for (x, y) in cells - set(strength):
        if sum((x + dx, y + dy) in strength for dx, dy in sides) >= 3:
            strength[(x, y)] = 0.45
    for (x, y), s in strength.items():
        col = px[x, y]
        target = ramp(spec['colours'], palette_place(body, col[:3]))
        k = luma(col) * spec['light'] / max(1.0, luma(target))
        target = tuple(clamp(v * k + .5) for v in target)
        px[x, y] = mix(col[:3], target, s) + (col[3],)
    return img


def material_texture(stage, mask_name, seed):
    """Paints a texture over the opaque area of a UV mask: grain for wood, brushed streaks for metal,
    darker rims at region edges, specks of the next weathering stage, or for iron and steel patches of rust
    (rust_patches). Polished titanium's streaks and catch-lights are brighter."""
    rows = MASKS[mask_name]
    h, w = len(rows), len(rows[0])
    base, dark, light, speck = PALETTES[stage]
    look = 'rusted_iron_large_cogwheel' if (stage, mask_name) == ('rusted_iron', 'large_cogwheel') else stage
    if look in RUST_PATCHES:
        speck = None
    rnd = random.Random(seed)
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    wood = stage in WOODS
    polished = stage in TINTED
    streak = [rnd.uniform(-0.12, 0.12) * (1.4 if polished else 1) for _ in range(max(w, h))]

    def inside(x, y):
        return 0 <= x < w and 0 <= y < h and rows[y][x] == '#'

    for y in range(h):
        for x in range(w):
            if not inside(x, y):
                continue
            t = 0.5 + streak[y if not wood else x] + rnd.uniform(-0.08, 0.08)
            if wood and (x + (y // 4)) % 5 == 0:
                t -= 0.25  # grain line
            col = mix(dark, light, max(0.0, min(1.0, t)))
            edge = not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                col = mix(col, dark, 0.55)
            elif not inside(x - 1, y - 1):
                col = mix(col, light, 0.6 if polished else 0.35)  # catch-light on upper-left
            if speck and rnd.random() < 0.13:
                col = mix(col, speck, 0.7)
            img.putpixel((x, y), col + (255,))
    return rust_patches(img, look, seed, inside)


# Iron, Steel, Aluminium and Titanium Casing are drawn by gen_casings (Taran, 2026-12-04: "Can you draw better textures
# for casing blocks? Give three options for each."), each metal in the one of its three designs Taran picked, and every
# look of the metal (iron's and steel's rust, titanium's temper colours) in the same design. What is built on a casing's
# face follows it: gearboxes, clutches, gearshifts, chain drives, encased parts' slotted sides, Pressurizers, and the
# tiers' machines, whose colours casing_shades reads from it. CASING_DESIGNS in the environment (iron=log,steel=...)
# draws other designs, for comparing them.
CASING_DESIGNS = {'iron': 'riveted', 'steel': 'bolted', 'aluminium': 'ribbed', 'titanium': 'socket'}
CASING_DESIGNS.update(dict(kv.split('=') for kv in os.environ.get('CASING_DESIGNS', '').split(',') if kv))


def casing_design(stage):
    """The gen_casings design a look's casing is drawn in, or None for one drawn by casing_texture itself (copper,
    brass's polished one aside, and the woods)."""
    import gen_casings
    for metal, key in CASING_DESIGNS.items():
        if stage in [stage_prefix(metal, s) + metal for s in STAGES]:
            return gen_casings.design(metal, key)
    return None


def drawn_casing(stage, seed, hole, edges, notches, rust):
    """A casing face drawn by gen_casings in this look's colours: rust laid on its metal in patches as on every
    rusting part (rust_patches), a temper colour's next colour in soft patches as on a block of titanium
    (tinted_titanium_block_texture), and the bushing a gearbox's shaft comes out of on top."""
    design = casing_design(stage)
    img, layout = design.face(PALETTES[stage], edges, notches or ())
    speck = PALETTES[stage][3]
    if speck and stage in TINTED:
        soft_patches(img, speck, seed * 31 + 7, 0.2, 0.4, 0.2)
    if rust:
        rust_patches(img, stage, seed, lambda x, y: design.metal(layout, x, y))
    if hole:
        bushing(img, stage)
    return img


def upright_look(tex):
    """Whether a look's chain drives, clutches and gearshifts take the upright models (gen_models_and_states): the looks
    drawn by hand, lit from the upper left, whose faces Create's models would show on their sides."""
    import art_kinetic
    import art_metals
    return tex in art_kinetic.LOOKS or tex in art_metals.LOOKS or tex == 'brass'


def casing_texture(stage, seed, hole=False, edges='tblr', notches=None, rust=True):
    """Gearbox casing: a bevelled frame of the material around a sunken panel. Metal frames are riveted at the
    corners around a darker plate; wood is a dark board frame around upright planks. The side texture (hole=True)
    adds the bushing a shaft comes out of. edges names the sides that have a frame (top, bottom, left, right): a
    chain drive's faces leave the frame off where they run on into the next face or the next drive. notches, for a
    connected texture, names the inner corners ('tl', 'tr', 'bl', 'br') that get a corner of frame where the panel runs
    on past both sides but not across the diagonal; a connected texture also only rivets corners that have frame.
    Iron and steel rust in patches over frame and panel (rust_patches) unless rust is off, and the bushing goes on
    over them. Iron, steel, aluminium and titanium are drawn by hand in the designs gen_casings drew them in
    (art_metals.py, 0.111.0); CASING_DESIGNS in the environment still draws gen_casings' others, for comparing them."""
    import art_metals
    if stage in art_metals.LOOKS and not os.environ.get('CASING_DESIGNS'):
        # every face built on these casings asks here: connected sheets, encased parts' openings, Pressurizers and the
        # machines' shades (casing_shades). Without rust, titanium's tints keep their temper colours, as drawn_casing
        # kept them
        return art_metals.casing(stage, hole, edges, notches or (), patches=rust or stage in TINTED)
    if casing_design(stage):
        return drawn_casing(stage, seed, hole, edges, notches, rust)
    import art_kinetic
    if stage in art_kinetic.LOOKS:
        # copper's casing is drawn by hand (art_kinetic.py); what is built on it is drawn there too, so only a whole
        # face is asked for here: the casing's colours for its machines (casing_shades)
        assert edges == 'tblr' and not notches, (stage, edges, notches)
        return art_kinetic.gearbox(stage) if hole else art_kinetic.casing(stage)
    base, dark, light, speck = PALETTES[stage]
    rnd = random.Random(seed)
    wood = stage in WOODS
    # polished titanium's frame catches more light, and a sheen runs across its panel
    polished = stage in TINTED
    deep = mix(dark, (0, 0, 0), 0.45)
    streak = [rnd.uniform(-0.1, 0.1) for _ in range(16)]
    img = Image.new('RGBA', (16, 16))
    top, bottom, left, right = ('t' in edges), ('b' in edges), ('l' in edges), ('r' in edges)
    corner_px = set()
    for n in (notches or ()):
        xs = range(0, 2) if n[1] == 'l' else range(14, 16)
        ys = range(0, 2) if n[0] == 't' else range(14, 16)
        corner_px |= {(x, y) for x in xs for y in ys}
    for y in range(16):
        for x in range(16):
            if (left and x < 2) or (right and x > 13) or (top and y < 2) or (bottom and y > 13) or (x, y) in corner_px:
                # frame, lit on its top-left outer edge and shadowed on the bottom-right
                t = 0.55 + rnd.uniform(-0.07, 0.07)
                if x == 0 or y == 0:
                    t += 0.4 if polished else 0.25
                if x == 15 or y == 15:
                    t -= 0.4
                col = mix(dark, light, max(0.0, min(1.0, t)))
                if wood:
                    col = mix(col, deep, 0.4)
                    if (x * 3 + y) % 7 == 0:
                        col = mix(col, deep, 0.3)
                if speck and rnd.random() < 0.12:
                    col = mix(col, speck, 0.65)
            else:
                if wood:
                    # upright boards three pixels wide, grain running along them
                    board = (x - 2) // 3
                    t = 0.5 + streak[board] + rnd.uniform(-0.05, 0.05)
                    if (y + board * 3) % 6 == 0:
                        t -= 0.15
                    col = mix(dark, light, max(0.0, min(1.0, t)))
                    if (x - 2) % 3 == 2 and x < 13:
                        col = mix(col, deep, 0.6)
                else:
                    t = 0.45 + streak[x] * 1.2 + rnd.uniform(-0.05, 0.05)
                    if polished:
                        t += 0.9 * math.exp(-((x + y - 15) / 2.6) ** 2)
                    col = mix(mix(deep, dark, 0.7), mix(dark, base, 0.4), max(0.0, min(1.0, t)))
                    if speck and rnd.random() < 0.08:
                        col = mix(col, speck, 0.5)
                # the panel sits below the frame: shadow under the top and left lip, light on the far edges
                if (left and x == 2) or (top and y == 2):
                    col = mix(col, (0, 0, 0), 0.35)
                elif (right and x == 13) or (bottom and y == 13):
                    col = mix(col, light, 0.2)
            if not wood and (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
                framed = ((top if y < 8 else bottom) and (left if x < 8 else right)) or (x, y) in corner_px
                if notches is None or framed:
                    col = mix(dark, (0, 0, 0), 0.3)  # rivets
            img.putpixel((x, y), col + (255,))
    if rust:
        rust_patches(img, stage, seed)
    if hole:
        bushing(img, stage)
    return img


def omni_ct_index(up, down, left, right, tl, tr, bl, br):
    """Which tile of an omnidirectional connected-texture sheet a face shows: a port of Create's
    AllCTTypes.OMNIDIRECTIONAL.getTextureIndex. A side is True where the next block is the same casing; a corner is
    True where the diagonal one is too (and both sides beside it)."""
    tx = ty = 0
    borders = (not up) + (not down) + (not left) + (not right)
    tx += (1 if up else 0) + (2 if down else 0)
    ty += (1 if left else 0) + (2 if right else 0)
    if borders == 0:
        tx += (1 if tr else 0) + (2 if tl else 0)
        ty += (2 if br else 0) + (1 if bl else 0)
    if borders == 1:
        if not right and (tl or bl):
            ty, tx = 4, -1 + (1 if bl else 0) + (2 if tl else 0)
        if not left and (tr or br):
            ty, tx = 5, -1 + (1 if br else 0) + (2 if tr else 0)
        if not down and (tl or tr):
            ty, tx = 6, -1 + (1 if tl else 0) + (2 if tr else 0)
        if not up and (bl or br):
            ty, tx = 7, -1 + (1 if bl else 0) + (2 if br else 0)
    if borders == 2 and ((up and left and tl) or (down and left and bl) or (up and right and tr)
                         or (down and right and br)):
        tx += 3
    return tx + 8 * ty


def connected_casing_texture(stage, seed):
    """A casing's 8 by 8 connected-texture sheet, as Create's casings have: the frame only round the outside of a
    wall of casing, with a corner of frame where the wall turns in."""
    sheet = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    for bits in range(256):
        up, down, left, right, tl, tr, bl, br = [(bits >> i) & 1 == 1 for i in range(8)]
        tl, tr, bl, br = tl and up and left, tr and up and right, bl and down and left, br and down and right
        index = omni_ct_index(up, down, left, right, tl, tr, bl, br)
        edges = ('' if up else 't') + ('' if down else 'b') + ('' if left else 'l') + ('' if right else 'r')
        notches = [n for n, a, b, d in (('tl', up, left, tl), ('tr', up, right, tr), ('bl', down, left, bl),
                                        ('br', down, right, br)) if a and b and not d]
        sheet.paste(casing_texture(stage, seed, edges=edges, notches=notches), (index % 8 * 16, index // 8 * 16))
    return sheet


def bushing(img, stage):
    """The bushing in the middle of a casing face that a shaft comes out of: a dark hole in a bright ring."""
    base, dark, light, speck = PALETTES[stage]
    deep = mix(dark, (0, 0, 0), 0.45)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 3.1:
                col = mix((0x16, 0x12, 0x10), (0x30, 0x2A, 0x26), max(0.0, min(1.0, (r - 1.5) / 2)))
            elif r < 4.3:
                t = 0.55 - (x - 7.5) * 0.06 - (y - 7.5) * 0.06
                col = mix(dark, light, max(0.0, min(1.0, t)))
                if stage in WOODS:
                    col = mix(col, deep, 0.25)
            else:
                continue
            img.putpixel((x, y), col + (255,))


def redstone(lit, t):
    """A redstone indicator's colour, shaded by t (0 to 1): dull when unpowered, glowing when powered."""
    if lit:
        return mix((0xB4, 0x16, 0x0E), (0xFF, 0x70, 0x4E), t)
    return mix((0x3C, 0x0B, 0x0A), (0x70, 0x18, 0x14), t)


def clutch_texture(stage, seed, lit):
    """A casing side with the split between the two shaft halves drawn as a redstone line across the middle, glowing
    while the clutch is powered and the far half stands still."""
    img = casing_texture(stage, seed)
    for x in range(1, 15):
        img.putpixel((x, 6), mix(img.getpixel((x, 6))[:3], (0, 0, 0), 0.45) + (255,))
        img.putpixel((x, 9), mix(img.getpixel((x, 9))[:3], (0, 0, 0), 0.25) + (255,))
        glow = lit and 5 <= x <= 10
        img.putpixel((x, 7), redstone(lit, 0.85 if glow else 0.6) + (255,))
        img.putpixel((x, 8), redstone(lit, 0.55 if glow else 0.3) + (255,))
    return img


def gearshift_texture(stage, seed, lit):
    """A casing side with redstone strips down both sides of the panel, glowing while the gearshift is powered and
    the far half turns backwards."""
    img = casing_texture(stage, seed)
    for y in range(2, 14):
        glow = lit and 6 <= y <= 9
        for x, t in ((3, 0.75), (4, 0.4), (11, 0.75), (12, 0.4)):
            img.putpixel((x, y), redstone(lit, min(1.0, t + (0.2 if glow else 0))) + (255,))
        for x in (5, 10):
            img.putpixel((x, y), mix(img.getpixel((x, y))[:3], (0, 0, 0), 0.4) + (255,))
    return img


def frame_texture(stage, seed):
    """The casing's frame alone, for the ends a shaft comes out of: the inset plate behind shows through."""
    img = casing_texture(stage, seed)
    for y in range(2, 14):
        for x in range(2, 14):
            img.putpixel((x, y), (0, 0, 0, 0))
    return img


def save_png(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def grate_texture():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if x % 4 in (0, 1):
                shade = 0x5A if x % 4 == 0 else 0x3E
                img.putpixel((x, y), (shade, shade - 4, shade - 8, 255))
            elif y in (0, 15):
                img.putpixel((x, y), (0x46, 0x42, 0x3E, 255))
    return img


def metal_item_texture(shape, seed, outline, light, top, front, shadow, blisters=None):
    """An ingot (a bar seen from the front and above, its top face narrower), a nugget or a sheet (a plate lying
    tilted, with its front edge showing), shaded from a light upper left. blisters = (light, dark): bumps raised all
    over the bar, each a lit pixel over a shadowed one, the way carbon blisters the skin of cemented steel."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    rows = {}  # y: (x0, x1, face) with the outline drawn round the whole shape
    if shape == 'ingot':
        rows = {6: (4, 12, 't'), 7: (3, 13, 't'), 8: (2, 13, 'f'), 9: (2, 13, 'f'), 10: (2, 13, 's')}
        top_y, bottom_y = 5, 11
    elif shape == 'nugget':
        rows = {7: (6, 8, 't'), 8: (5, 9, 't'), 9: (5, 9, 'f')}
        top_y, bottom_y = 6, 10
    else:  # sheet: a slanted plate, two pixels of edge along the front
        for y in range(4, 11):
            x0 = 6 - (y - 4) // 2
            rows[y] = (x0, x0 + 8, 't')
        rows[11] = (3, 11, 'f')
        top_y, bottom_y = 3, 12
    shade = {'t': top, 'f': front, 's': shadow}
    for y, (x0, x1, kind) in rows.items():
        for x in range(x0, x1 + 1):
            t = rnd.uniform(-0.06, 0.06)
            col = mix(shade[kind], light, max(0.0, t)) if t > 0 else mix(shade[kind], shadow, -t)
            # a catch-light along the upper left edge, a darker lower right
            if kind == 't' and (x == x0 or y == min(rows)):
                col = mix(col, light, 0.6)
            if kind != 't' and x == x1:
                col = mix(col, shadow, 0.5)
            img.putpixel((x, y), col + (255,))
    if blisters:
        bl, bd = blisters
        spots = [(x, y) for y, (x0, x1, kind) in rows.items() for x in range(x0 + 1, x1) if kind != 's']
        rnd.shuffle(spots)
        for x, y in spots[:len(spots) // 5]:
            if img.getpixel((x, y))[3] and (x, y + 1) in [(sx, sy) for sx, sy in spots] + [(xx, max(rows)) for xx in range(16)]:
                img.putpixel((x, y), bl + (255,))
                img.putpixel((x, y + 1), bd + (255,))
    # outline: every empty pixel touching the shape
    shape_px = {(x, y) for y, (x0, x1, kind) in rows.items() for x in range(x0, x1 + 1)}
    for y in range(top_y, bottom_y + 1):
        for x in range(16):
            if (x, y) in shape_px:
                continue
            if any((x + dx, y + dy) in shape_px for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), outline + (255,))
    return img


# Ingots, nuggets and sheets drawn as Create draws its own (Taran, 0.26.0): Create's brass ingot, nugget and sheet, each
# pixel numbered by the shade of brass it is in, darkest 0 to brightest 8, and repainted in another material's nine
# shades, cooler or warmer in the shadows as Create's zinc is
CREATE_ITEM_SHAPES = {
    'ingot': ['................', '................', '..........22....', '.......222551...', '....2225566551..',
              '..2255666666551.', '.27666666776530.', '.25866777522230.', '.25587522111230.', '.24563111111230.',
              '.2446211112300..', '.02452123000....', '..0222000.......', '...000..........', '................',
              '................'],
    'nugget': ['................', '................', '................', '................', '......222.......',
               '.....25552......', '....2666560.....', '....2866720.....', '....2488320.....', '.....24530......',
               '......2520......', '.......00.......', '................', '................', '................',
               '................'],
    'sheet': ['................', '................', '................', '................', '........22......',
              '.....222551.....', '..2225656551....', '.277666656551...', '.0487766656551..', '..0487766666660.',
              '...058776677320.', '....05877322000.', '.....0522000....', '......000.......', '................',
              '................'],
}
hexes = lambda *cs: [((c >> 16) & 255, (c >> 8) & 255, c & 255) for c in cs]
# nine shades each, darkest first: steel dark and cool, aluminium near white, titanium a paler, warmer grey polished
# bright, PVC a soft matt white, Bakelite a glossy red-brown, blister steel a greyer steel
STEEL_SHADES = hexes(0x1A1B21, 0x25262D, 0x33343B, 0x44454C, 0x57585F, 0x6D6E74, 0x89898E, 0xADACAF, 0xD6D4D4)
ALUMINIUM_SHADES = hexes(0x4C5560, 0x66707C, 0x8792A0, 0xA3AEBA, 0xBCC5CF, 0xD3DAE2, 0xE6EBF0, 0xF4F7FA, 0xFFFFFF)
TITANIUM_SHADES = hexes(0x3A3538, 0x4E494B, 0x645F60, 0x7C7776, 0x96918F, 0xB0ACA9, 0xCAC6C2, 0xE2DED9, 0xF6F4F1)
PVC_SHADES = hexes(0x80848A, 0x9EA2A8, 0xB8BCC0, 0xCCCFD2, 0xDCDEE0, 0xE8EAEB, 0xF2F3F3, 0xF7F7F8, 0xFCFCFC)
# brown Bakelite, as the Arc Furnace's bushings are drawn (gen_arc_furnace)
BAKELITE_SHADES = hexes(0x1E0C06, 0x2C1209, 0x401A0C, 0x562410, 0x6C2E14, 0x823A1A, 0x9C4C24, 0xC07848, 0xE8B488)
# the Bakelite sheet is black (Taran, 2026-11-30: "Can you make bakelite sheets black instead?"), the warm black of the
# Electrolyser's head (BLACK_BAKELITE) with a glossy light along its edge, about as dark as vanilla's coal and netherite
BLACK_BAKELITE_SHADES = hexes(0x121010, 0x181514, 0x1E1A19, 0x241F1E, 0x2A2523, 0x312B29, 0x3A3431, 0x4E4744, 0x7C736E)
BLISTER_STEEL_SHADES = hexes(0x222226, 0x2E2E33, 0x3E3E43, 0x505055, 0x646469, 0x7A7A7F, 0x929297, 0xB0B0B4, 0xD0D0D2)


def create_item_texture(shape, shades, seed=None, blisters=False):
    """An ingot, nugget or sheet in Create's own drawing, in `shades`. A blistered one (blister steel) has bumps raised
    over its lit faces, each a bright pixel over a dark one, the way carbon blisters the skin of cemented steel."""
    rows = CREATE_ITEM_SHAPES[shape]
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), shades[int(c)] + (255,))
    if blisters:
        rnd = random.Random(seed)
        spots = [(x, y) for y, row in enumerate(rows) for x, c in enumerate(row)
                 if c in '56' and y + 1 < 16 and rows[y + 1][x] in '5678']
        rnd.shuffle(spots)
        for x, y in spots[:len(spots) // 4]:
            img.putpixel((x, y), shades[8] + (255,))
            img.putpixel((x, y + 1), shades[3] + (255,))
    return img


# steel, as the Carbon Electrode's stub is drawn: outline, light, top, front, shadow
STEEL_ITEM = ((0x18, 0x19, 0x1C), (0xAE, 0xAC, 0xAE), (0x7A, 0x79, 0x7C), (0x5A, 0x5A, 0x5E), (0x3E, 0x3E, 0x43))
# unfired clay, coloured as vanilla's clay ball: outline, shade, body, lit face, highlight
CLAY_BALL = ((0x40, 0x44, 0x5A), (0x75, 0x7D, 0x90), (0x94, 0x99, 0xA4), (0xA1, 0xA7, 0xB1), (0xAF, 0xB9, 0xD6))
# the heap a clay pack's charge makes in its tub, and the lumps of it that catch the light
PACK_HEAP = ({(x, y) for y in range(5, 10) for x in range(3, 13)} | {(x, 4) for x in range(4, 12)}
             | {(x, 3) for x in range(6, 10)})
PACK_LUMPS = ((3, 5), (5, 4), (3, 8), (6, 8), (9, 8), (11, 7), (11, 5), (8, 3), (12, 9), (4, 6))


def shrunk(img, w, h):
    """An item's drawing made smaller, w by h, in its own colours: each new pixel takes the commonest colour of the
    pixels under it (the darker on a tie, so outlines hold), and stays clear where more than half of them are."""
    src = img.crop(img.getbbox())
    sw, sh = src.size
    out = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            x0, y0 = int(x * sw / w), int(y * sh / h)
            x1, y1 = max(x0 + 1, int((x + 1) * sw / w)), max(y0 + 1, int((y + 1) * sh / h))
            votes = {}
            for yy in range(y0, y1):
                for xx in range(x0, x1):
                    c = src.getpixel((xx, yy))
                    votes[c] = votes.get(c, 0) + 1
            if 2 * sum(n for c, n in votes.items() if c[3] == 0) > sum(votes.values()):
                continue
            out.putpixel((x, y), max((c for c in votes if c[3]), key=lambda c: (votes[c], -sum(c[:3]))))
    return out


def clay_pack_texture(base, lumps, ingots):
    """A charge packed in unfired clay, drawn so you can see what went into it: a tub of clay coloured as vanilla's
    clay ball, seen from above its front and lit from the left, heaped with the charge (`base`, with `lumps` of it,
    (x, y, (shade, body, light)), two pixels across), and the ingots that went in lying on top (`ingots`, (drawing, w,
    h, x, y)), drawn smaller than vanilla draws them, their lower ends inside the tub."""
    edge, shade, body, lit, shine = CLAY_BALL
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for x in range(2, 14):  # the back rim, mostly under the heap
        px[x, 5] = edge + (255,)
        px[x, 6] = (shine if x < 7 else lit) + (255,)
    for y in range(6, 14):
        px[1, y], px[14, y] = edge + (255,), edge + (255,)
    for y in range(7, 10):
        px[2, y], px[13, y] = lit + (255,), shade + (255,)
    for (x, y) in PACK_HEAP:
        px[x, y] = base + (255,)
    for x, y, (dark, mid, light) in lumps:
        for dx, dy, c in ((0, 0, light), (1, 0, mid), (0, 1, mid), (1, 1, dark)):
            if (x + dx, y + dy) in PACK_HEAP:
                px[x + dx, y + dy] = c + (255,)
    for drawing, w, h, x, y in ingots:
        img.alpha_composite(shrunk(drawing, w, h), (x, y))
    for x in range(2, 14):  # the front: its lit rim, its face, a thumbed dent or two
        px[x, 10] = (shine if x < 6 else lit) + (255,)
        for y in (11, 12):
            px[x, y] = (lit if x < 5 else body if x < 11 else shade) + (255,)
        px[x, 13] = (body if x < 4 else shade) + (255,)
        px[x, 14] = edge + (255,)
    for (x, y) in ((6, 12), (10, 11)):
        px[x, y] = shade + (255,)
    return img


def cementation_pack_texture():
    """Iron ingots packed in coal coke and sealed in clay: a tub of clay heaped with coke, an iron ingot on it (Taran
    asked for a pack you can tell by looking at it, after 0.52.2's clay brick with coke and iron dotted along its
    seam). The bronze mix (gen_metals) is drawn the same way."""
    import gen_colours
    coke = ((0x26, 0x26, 0x2A), (0x3A, 0x3A, 0x40), (0x55, 0x56, 0x5C))
    return clay_pack_texture(coke[0], [(x, y, coke) for x, y in PACK_LUMPS],
                             [(gen_colours.texture('minecraft:item/iron_ingot'), 9, 6, 5, 3)])


# saw blades, drawn like vanilla's stonecutter blade: the top half of a disc centred on the bottom edge of the
# texture, which Create's blade models show (rows 8-16). Each material has its own edge, and the pattern repeats
# every three teeth so the animation, which turns the blade three teeth, loops.
BLADE_CENTRE, BLADE_BODY, BLADE_TIP = (8.0, 16.0), 5.9, 7.7
BLADE_REPEAT, BLADE_FRAMES = 3, 9
BLADES = {
    # chipped stone: uneven teeth, grit that turns with the disc
    'stone': {'teeth': 18, 'edge': 'chipped', 'hub': (0x4E, 0x4C, 0x49),
              'body': ((0x5A, 0x58, 0x55), (0xA6, 0xA3, 0x9E)), 'tooth': ((0x74, 0x72, 0x6E), (0xCE, 0xCB, 0xC4))},
    # gold: hooked teeth and a polished band
    'gold': {'teeth': 18, 'edge': 'hooked', 'hub': (0x8E, 0x62, 0x14),
             'body': ((0xB8, 0x86, 0x1A), (0xFF, 0xE6, 0x6E)), 'tooth': ((0xC8, 0x92, 0x16), (0xFF, 0xF6, 0xB0))},
    # diamond: a steel disc with diamond segments set into its rim, slots between them
    'diamond': {'teeth': 15, 'edge': 'segmented', 'hub': (0x4A, 0x50, 0x58),
                'body': ((0x5E, 0x64, 0x6C), (0xC2, 0xC9, 0xD0)), 'tooth': ((0x1E, 0x9C, 0x92), (0xB8, 0xFF, 0xF6))},
}


def blade_point(blade, x, y, turn):
    """What the blade is at a point: None outside it, else (part, shade, place within the tooth, which tooth)."""
    dx, dy = x - BLADE_CENTRE[0], BLADE_CENTRE[1] - y
    r = math.hypot(dx, dy)
    if r > BLADE_TIP + .3:
        return None
    a = (math.atan2(dy, dx) + turn) * blade['teeth'] / (2 * math.pi)
    u, tooth = a % 1.0, int(math.floor(a)) % BLADE_REPEAT
    edge = blade['edge']
    if edge == 'hooked':
        tip = BLADE_BODY - .3 + (BLADE_TIP - BLADE_BODY + .3) * u
    elif edge == 'chipped':
        tip = BLADE_BODY - .2 + (BLADE_TIP - BLADE_BODY + .2) * (.6, 1.0, .8)[tooth] * (1 - abs(u - .5) * 2) ** .7
    else:
        tip = BLADE_TIP - .25 if u > .22 else BLADE_BODY - 1.2
    if r > tip:
        return None
    if r < 2.4:
        return 'hub', 0, u, tooth
    if r > BLADE_BODY - .35 and (edge != 'segmented' or u > .22):
        return 'tooth', min(1.0, max(0.0, (r - BLADE_BODY) / (BLADE_TIP - BLADE_BODY))), u, tooth
    return 'body', r / BLADE_BODY, u, tooth


def saw_blade_frame(material, turn, ss=4):
    """One frame of a blade, supersampled: a pixel is blade if most of it is, coloured by the part most of it is."""
    blade = BLADES[material]
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for py in range(7, 16):
        for px in range(16):
            hits = [p for sy in range(ss) for sx in range(ss)
                    if (p := blade_point(blade, px + (sx + .5) / ss, py + (sy + .5) / ss, turn)) is not None]
            if len(hits) * 2 < ss * ss:
                continue
            parts = {}
            for p in hits:
                parts.setdefault(p[0], []).append(p)
            part = max(parts, key=lambda k: len(parts[k]))
            ps = parts[part]
            t = sum(p[1] for p in ps) / len(ps)
            u, tooth = ps[len(ps) // 2][2], ps[len(ps) // 2][3]
            if part == 'hub':
                col = blade['hub']
            elif part == 'tooth':
                col = mix(blade['tooth'][0], blade['tooth'][1], .35 + .65 * t)
            else:
                s = .35 + .45 * t
                if blade['edge'] == 'chipped':
                    s += (random.Random(f'grit/{tooth}/{int(u * 2)}/{int(t * 4)}').random() - .5) * .5
                elif blade['edge'] == 'hooked':
                    s += .35 if .62 < t < .8 else 0
                else:
                    s -= .2 if .55 < t < .7 else 0
                col = mix(blade['body'][0], blade['body'][1], max(0.0, min(1.0, s)))
            img.putpixel((px, py), col + (255,))
    # outline: the upper left rim catches the light, every other outer edge is darker
    src = img.load()
    out = img.copy()
    dst = out.load()
    for py in range(7, 16):
        for px in range(16):
            if src[px, py][3] == 0:
                continue
            up = src[px, py - 1][3] == 0
            side = any(not 0 <= px + d < 16 or src[px + d, py][3] == 0 for d in (-1, 1))
            col = src[px, py][:3]
            if up and px < 8:
                col = mix(col, (255, 255, 255), .25)
            elif up or side:
                col = mix(col, (0, 0, 0), .3)
            dst[px, py] = col + (255,)
    return out


def saw_blade_strip(material):
    """The turning blade: BLADE_FRAMES frames, a third of a tooth apart, stacked for a .mcmeta animation."""
    teeth = BLADES[material]['teeth']
    img = Image.new('RGBA', (16, 16 * BLADE_FRAMES), (0, 0, 0, 0))
    for k in range(BLADE_FRAMES):
        img.paste(saw_blade_frame(material, -k / BLADE_FRAMES * BLADE_REPEAT * 2 * math.pi / teeth), (0, 16 * k))
    return img


# item icons for drill bits and saw blades (DrillBits, SawBlades). Bits are a fluted cone pointing up and right like a
# tool, on the iron shank they are set on; a blade is the whole disc, on the iron sheet at its middle
BIT_COLOURS = {
    'stone': ((0x4E, 0x4C, 0x49), (0xB4, 0xB1, 0xAB)),
    'iron': ((0x6A, 0x6A, 0x6A), (0xF0, 0xF0, 0xF0)),
    'gold': ((0x9A, 0x6A, 0x10), (0xFF, 0xF0, 0x8A)),
    'diamond': ((0x16, 0x80, 0x78), (0xC8, 0xFF, 0xF8)),
}
ICON_IRON = ((0x50, 0x50, 0x54), (0xB8, 0xB8, 0xBC))
# Create's iron blade is vanilla's stonecutter blade; its icon gets hooked teeth like gold's
ICON_BLADES = dict(BLADES, iron={'teeth': 16, 'edge': 'hooked', 'hub': (0x5C, 0x5C, 0x5C),
                                 'body': ((0x80, 0x80, 0x80), (0xE2, 0xE2, 0xE2)),
                                 'tooth': ((0x9A, 0x9A, 0x9A), (0xFF, 0xFF, 0xFF))})


def icon_outline(img):
    """An item's rim: dark on the lower right edges, a little dark on the upper left."""
    src = img.load()
    out = img.copy()
    dst = out.load()

    def clear(x, y):
        return not (0 <= x < 16 and 0 <= y < 16) or src[x, y][3] == 0

    for py in range(16):
        for px in range(16):
            if src[px, py][3] == 0:
                continue
            col = src[px, py][:3]
            if clear(px + 1, py) or clear(px, py + 1):
                col = mix(col, (0, 0, 0), .45)
            elif clear(px - 1, py) or clear(px, py - 1):
                col = mix(col, (0, 0, 0), .2)
            dst[px, py] = col + (255,)
    return out


def drill_bits_icon(material, ss=4):
    dark, light = BIT_COLOURS[material]
    base, tip, radius, flutes, band = (5.2, 10.8), (14.4, 1.6), 5.0, 2.2, .45
    length = math.hypot(tip[0] - base[0], tip[1] - base[1])
    ux, uy = (tip[0] - base[0]) / length, (tip[1] - base[1]) / length
    rnd = random.Random('bits/' + material)

    def where(x, y):
        dx, dy = x - base[0], y - base[1]
        u, v = (dx * ux + dy * uy) / length, dx * -uy + dy * ux
        if 0 <= u <= 1 and abs(v) <= radius * (1 - u):
            return 'bit', u, v / max(radius * (1 - u), .01)
        r = 1.5 * (1.4 if u > -.08 else 1)  # a collar where the shank meets the cone
        if -.36 <= u < 0 and abs(v) <= r:
            return 'shank', u, v / r
        return None

    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for py in range(16):
        for px in range(16):
            hits = [h for sy in range(ss) for sx in range(ss) if (h := where(px + (sx + .5) / ss, py + (sy + .5) / ss))]
            if len(hits) * 2 < ss * ss:
                continue
            kinds = [h[0] for h in hits]
            kind = max(set(kinds), key=kinds.count)
            hs = [h for h in hits if h[0] == kind]
            u, across = sum(h[1] for h in hs) / len(hs), sum(h[2] for h in hs) / len(hs)
            if kind == 'shank':
                col = mix(*ICON_IRON, max(0, min(1, .62 - across * .4)))
            else:
                # a flute winding round the cone, in shadow, and the lip of its cutting edge catching the light
                phase = (u * length / flutes - across * .5) % 1.0
                t = .7 - across * .3 + (-.45 if phase < band else .2 if phase < band + .12 else 0)
                if material == 'stone':
                    t += rnd.uniform(-.18, .18)
                col = mix(dark, light, max(0, min(1, t)))
            img.putpixel((px, py), col + (255,))
    return icon_outline(img)


def saw_blade_icon(material, ss=4):
    global BLADE_CENTRE
    blade = ICON_BLADES[material]
    saved, BLADE_CENTRE = BLADE_CENTRE, (8.0, 8.0)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    try:
        for py in range(16):
            for px in range(16):
                hits = [p for sy in range(ss) for sx in range(ss)
                        if (p := blade_point(blade, px + (sx + .5) / ss, py + (sy + .5) / ss, .3)) is not None]
                if len(hits) * 2 < ss * ss:
                    continue
                parts = {}
                for p in hits:
                    parts.setdefault(p[0], []).append(p)
                part = max(parts, key=lambda k: len(parts[k]))
                ps = parts[part]
                t = sum(p[1] for p in ps) / len(ps)
                u, tooth = ps[len(ps) // 2][2], ps[len(ps) // 2][3]
                light = -(px + py - 15) / 40  # from the upper left, across the disc
                if part == 'hub':
                    r = math.hypot(px + .5 - 8, py + .5 - 8)
                    col = (0x30, 0x30, 0x32) if r < 1.0 else mix(*ICON_IRON, .7 + light * 3)
                elif part == 'tooth':
                    col = mix(blade['tooth'][0], blade['tooth'][1], .35 + .65 * t)
                else:
                    s = .35 + .45 * t + light
                    if blade['edge'] == 'chipped':
                        s += (random.Random(f'grit/{tooth}/{int(u * 2)}/{int(t * 4)}').random() - .5) * .5
                    elif blade['edge'] == 'hooked':
                        s += .35 if .62 < t < .8 else 0
                    else:
                        s -= .2 if .55 < t < .7 else 0
                    col = mix(blade['body'][0], blade['body'][1], max(0.0, min(1.0, s)))
                img.putpixel((px, py), col + (255,))
    finally:
        BLADE_CENTRE = saved
    return icon_outline(img)


def gen_textures():
    import art_kinetic  # noqa: F401  (its drawings register themselves)
    import art_metals  # noqa: F401
    import art_workshop  # noqa: F401
    import art_silicon  # noqa: F401  (the silicon wafers' items and the Crystal Puller, 0.116.0)
    import art_elements  # noqa: F401  (the gas ampoules and the Periodic Table chapter's squares, 0.120.0)
    import art_old_metals  # noqa: F401  (the Cupel, the old metals' blocks and the bismuth crystal, 0.121.0)
    import art_earths  # noqa: F401  (the light metals' blocks and the sacrificial anodes, 0.122.0)
    import art_refinery  # noqa: F401  (the refinery metals' blocks, the vanadium button, the ribbon and the crucible, 0.124.0)
    import art_refinery_uses  # noqa: F401  (the Flow Cell and the germanium transistor, 0.125.0)
    import art_platinum  # noqa: F401  (the platinum metals' blocks, wires and foil, the thermocouple and the membrane, 0.126.0)
    import art_hard_metals  # noqa: F401  (the hard metals' buttons, pellets, bars and cylinders, the heaters and the clamp, 0.127.0)
    import art_pegmatites  # noqa: F401  (polished pegmatite, the block of lithium, the metal ampoules and the cell's parts, 0.128.0)
    import art_rare_earths  # noqa: F401  (the separation cell, the rare earth metals' blocks, buttons, crystals and tantalum's bars, 0.129.0)
    import art_rare_earth_uses  # noqa: F401  (the field magnets, the superconducting cable and its terminations, the Gas Lamp, 0.130.0)
    import art_uranium  # noqa: F401  (uranium's block and derby, radium's bead, the buttons, the Radiation Counter and the Lead Pig, 0.131.0)
    import art_pile  # noqa: F401  (graphite, the fuel channel's bores, the control rods, the slugs, targets and sources, stage 10's metals, 0.132.0)
    import art_pile_uses  # noqa: F401  (the neptunium target, plutonium-238's pellets and heat source, the thermocouples, the RTG and the polonium heater, 0.133.0)
    import hand_drawn
    # the woods' shafts, casings, gearboxes, clutches, gearshifts and brackets are still painted (Taran, 9 Dec 2026, of
    # redrawing them: "I think they already look good"). Every metal's kinetic parts are drawn by hand: copper's since
    # 0.110.0 (art_kinetic.py), iron's, steel's, aluminium's, titanium's and brass's since 0.111.0 (art_metals.py),
    # saved with the other drawings below
    for stage in WOODS:
        i = TEXTURE_STAGES.index(stage)
        save_png(material_texture(stage, 'axis', 100 + i), asset('textures', 'block', stage + '_axis.png'))
        save_png(material_texture(stage, 'axis_top', 200 + i), asset('textures', 'block', stage + '_axis_top.png'))
        save_png(casing_texture(stage, 600 + i), asset('textures', 'block', stage + '_casing.png'))
        save_png(casing_texture(stage, 600 + i, hole=True), asset('textures', 'block', stage + '_gearbox.png'))
        save_png(frame_texture(stage, 600 + i), asset('textures', 'block', stage + '_frame.png'))
        for lit, state in ((False, 'off'), (True, 'on')):
            save_png(clutch_texture(stage, 600 + i, lit), asset('textures', 'block', f'{stage}_clutch_{state}.png'))
            save_png(gearshift_texture(stage, 600 + i, lit), asset('textures', 'block', f'{stage}_gearshift_{state}.png'))
        # every wood's bracket, Create's in its colours
        for k, kind in enumerate(('bracket', 'bracket_plate')):
            save_png(bracket_texture(kind, stage, 700 + 100 * k + i), asset('textures', 'block', f'{stage}_{kind}.png'))

    save_png(brass_clockwork_texture(1301), asset('textures', 'block', 'brass_clockwork.png'))

    save_png(grate_texture(), asset('textures', 'block', 'kiln_grate.png'))
    # the Furnace's lining and fire bed, the Bellows' leather and nozzle, the stone anvils, the crucibles and their
    # frame, and the rough metals (art_workshop.py, 0.109.0), copper's kinetic parts (art_kinetic.py, 0.110.0) and the
    # other metals' (art_metals.py, 0.111.0): drawn by hand as grids, written by hand_drawn.py
    hand_drawn.save(sys.modules[__name__])

    for blade in SAWS:
        save_png(saw_blade_strip(blade), asset('textures', 'block', blade_name(blade) + '.png'))
        write_json(asset('textures', 'block', blade_name(blade) + '.png.mcmeta'), {'animation': {'frametime': 1}})
        save_png(saw_blade_frame(blade, 0), asset('textures', 'block', blade_name(blade) + '_static.png'))
    for material in FITTINGS:
        save_png(drill_bits_icon(material), asset('textures', 'item', bits_name(material) + '.png'))
        save_png(saw_blade_icon(material), asset('textures', 'item', blade_name(material) + '.png'))

    # Steel Casing is the steel gearbox's casing texture as a block, connected like Create's casings, and Iron Casing
    # and Aluminium Casing are their gearboxes' the same way (an Iron Casing never rusts, as Create's Copper Casing
    # never weathers)
    for metal in ('iron', 'steel', 'aluminium'):
        save_png(connected_casing_texture(metal, 600 + TEXTURE_STAGES.index(metal)),
                 asset('textures', 'block', f'{metal}_casing_connected.png'))

    # coke, the bloom, its slag and bauxite are drawn pixel by pixel (gen_ingredient_items)
    import gen_ingredient_items
    for name in ('coal_coke', 'iron_bloom', 'slag'):
        save_png(gen_ingredient_items.texture(name), asset('textures', 'item', name + '.png'))
    for shape in ('ingot', 'nugget', 'sheet'):
        save_png(create_item_texture(shape, STEEL_SHADES), asset('textures', 'item', f'steel_{shape}.png'))
        save_png(create_item_texture(shape, ALUMINIUM_SHADES), asset('textures', 'item', f'aluminium_{shape}.png'))
    save_png(create_item_texture('sheet', BLACK_BAKELITE_SHADES), asset('textures', 'item', 'bakelite.png'))
    save_png(gen_ingredient_items.texture('bauxite'), asset('textures', 'item', 'bauxite.png'))
    import gen_chem_items  # the powders, crystals and grains, shaded as vanilla's items are
    for name in ('aluminium_hydroxide', 'alumina'):
        save_png(gen_chem_items.texture(name), asset('textures', 'item', name + '.png'))
    save_png(create_item_texture('ingot', BLISTER_STEEL_SHADES, 27, blisters=True),
             asset('textures', 'item', 'blister_steel.png'))
    save_png(cementation_pack_texture(), asset('textures', 'item', 'cementation_pack.png'))


# ------------------------------------------------------------------------------------------------ models

def face(tex, cull=None):
    f = {'texture': tex}
    if cull:
        f['cullface'] = cull
    return f


def box(frm, to, faces):
    return {'from': frm, 'to': to, 'faces': faces}


def all_faces(tex, skip=()):
    return {d: face(tex) for d in ['north', 'south', 'east', 'west', 'up', 'down'] if d not in skip}


def kiln_model(chimney=True):
    """The Furnace (esoterra_core:kiln; the kiln in code), in vanilla's furnace textures so it reads as a furnace at a
    glance. Its front (north) is cut open: a low firebox opening (y 2-5) and a chamber opening (y 7-12) above a grate,
    with the side texture running on round them, so the stonework matches the other faces. The chimney stub on top
    is left out when something rests on it (KilnBlock.CHIMNEY)."""
    S, T, I, E, G = '#side', '#top', '#inside', '#embers', '#grate'
    elements = [
        box([0, 0, 0], [16, 2, 16], {'north': face(S, 'north'), 'south': face(S, 'south'), 'east': face(S, 'east'),
                                    'west': face(S, 'west'), 'down': face(T, 'down'), 'up': face(I)}),
        box([0, 2, 0], [2, 14, 16], {'north': face(S, 'north'), 'south': face(S, 'south'), 'west': face(S, 'west'),
                                    'east': face(I)}),
        box([14, 2, 0], [16, 14, 16], {'north': face(S, 'north'), 'south': face(S, 'south'), 'east': face(S, 'east'),
                                      'west': face(I)}),
        box([2, 2, 14], [14, 14, 16], {'south': face(S, 'south'), 'north': face(I)}),
        box([0, 14, 0], [16, 16, 16], {'north': face(S, 'north'), 'south': face(S, 'south'), 'east': face(S, 'east'),
                                      'west': face(S, 'west'), 'up': face(T, 'up'), 'down': face(I)}),
        box([2, 5, 0], [14, 6, 2], {'north': face(S, 'north'), 'up': face(T), 'down': face(I), 'south': face(I)}),
        box([2, 12, 0], [14, 14, 2], {'north': face(S, 'north'), 'down': face(I), 'south': face(I)}),
        box([2, 6, 2], [14, 7, 14], {'up': face(G), 'down': face(G), 'north': face(G)}),
        box([2, 2, 1], [14, 2.5, 14], {'up': face(E), 'north': face(E)}),
    ]
    if chimney:
        # a stone flue, its sides cut from the top rows of the side texture where vanilla's furnace has its rim. The
        # stub stands above the block, so its UVs are given: worked out from its position they would run off the
        # texture and pick up whatever lies next to it in the atlas.
        def rim():
            return {'texture': S, 'uv': [6, 0, 10, 4]}
        elements.append(box([6, 16, 10], [10, 20, 14], {'north': rim(), 'south': rim(), 'east': rim(), 'west': rim(),
                                                       'up': face(I)}))
    return {
        'parent': 'block/block',
        'textures': {'particle': 'minecraft:block/furnace_side', 'side': 'minecraft:block/furnace_side',
                     'top': 'minecraft:block/furnace_top', 'inside': 'esoterra_core:block/kiln_inside',
                     'embers': 'esoterra_core:block/kiln_ash', 'grate': 'esoterra_core:block/kiln_grate'},
        'elements': elements,
    }


def bellows_parts():
    """The bellows, nozzle to the north. The static block model holds the base, the casing the air leaves through,
    the clay nozzle and the bearing under the shaft. Three partials move: the lid with the yoke hanging off its back,
    the leather bag (squashed from y 2), and the crank (shaft stub, arm and the pin that rides in the yoke slot). The crank pin sits 2.5 px from the shaft, so the lid travels 5 px; BellowsBlockEntity.STROKE."""
    P, C, N, L, M = '#planks', '#casing', '#nozzle', '#leather', '#metal'

    def boxed(frm, to, tex, faces=('north', 'south', 'east', 'west', 'up', 'down'), cull=()):
        return box(frm, to, {d: face(tex, d if d in cull else None) for d in faces})

    static = [
        boxed([0, 0, 0], [16, 2, 16], P, cull=('north', 'south', 'east', 'west', 'down')),
        boxed([3, 2, 1], [13, 8, 4], C, faces=('north', 'east', 'west', 'up')),
        box([6, 3, 0], [10, 7, 1], {'north': {'texture': N, 'uv': [6, 6, 10, 10], 'cullface': 'north'},
                                    'east': {'texture': N, 'uv': [0, 0, 1, 4]},
                                    'west': {'texture': N, 'uv': [0, 0, 1, 4]},
                                    'up': {'texture': N, 'uv': [0, 0, 4, 1]},
                                    'down': {'texture': N, 'uv': [0, 0, 4, 1]}}),
        boxed([5, 2, 14], [11, 6, 16], C, faces=('north', 'south', 'east', 'west', 'up'), cull=('south',)),
    ]
    lid = [
        boxed([1, 13, 3], [15, 15, 13], P),
        boxed([4, 11, 12], [12, 13, 13], M, faces=('south', 'north', 'east', 'west', 'down')),
        boxed([4, 10, 12], [5, 11, 13], M, faces=('south', 'north', 'west', 'east')),
        boxed([11, 10, 12], [12, 11, 13], M, faces=('south', 'north', 'west', 'east')),
        boxed([4, 9, 12], [12, 10, 13], M, faces=('south', 'north', 'east', 'west', 'up', 'down')),
    ]
    bag = [boxed([2, 2, 4], [14, 13, 12], L, faces=('north', 'south', 'east', 'west'))]
    crank = [
        {'from': [6, 6, 14], 'to': [10, 10, 16], 'faces': {
            'north': {'uv': [6, 6, 10, 10], 'rotation': 180, 'texture': '#axis_top'},
            'east': {'uv': [6, 0, 10, 2], 'rotation': 270, 'texture': '#axis'},
            'south': {'uv': [6, 6, 10, 10], 'texture': '#axis_top'},
            'west': {'uv': [6, 0, 10, 2], 'rotation': 90, 'texture': '#axis'},
            'up': {'uv': [6, 0, 10, 2], 'rotation': 180, 'texture': '#axis'},
            'down': {'uv': [6, 0, 10, 2], 'texture': '#axis'}}},
        boxed([7, 7, 13], [9, 12, 14], M),
        boxed([7.5, 10, 12], [8.5, 11, 13], M, faces=('north', 'east', 'west', 'up', 'down')),
    ]
    # wood, leather and clay since 0.102.0, as it's made: the casing round the nozzle and the bearing are spruce
    # casing, the yoke and crank pale oak against the leather, the shaft a spruce one (andesite casing, andesite and a
    # copper nozzle before)
    textures = {'particle': 'minecraft:block/spruce_planks', 'planks': 'minecraft:block/spruce_planks',
                'casing': 'esoterra_core:block/spruce_casing', 'nozzle': 'esoterra_core:block/bellows_nozzle',
                'leather': 'esoterra_core:block/bellows_leather', 'metal': 'minecraft:block/stripped_oak_log',
                'axis': 'esoterra_core:block/spruce_axis', 'axis_top': 'esoterra_core:block/spruce_axis_top'}

    def model(elements):
        used = {'particle'} | {f['texture'][1:] for e in elements for f in e['faces'].values()}
        return {'parent': 'block/block', 'textures': {k: v for k, v in textures.items() if k in used},
                'elements': elements}

    return {'bellows': model(static), 'bellows/lid': model(lid), 'bellows/bag': model(bag),
            'bellows/crank': model(crank), 'item': model(static + bag + lid + crank)}


STONE_ANVILS = ['stone_anvil', 'chipped_stone_anvil', 'damaged_stone_anvil']
# drill bits (DrillBits) and saw blades (SawBlades), items fitted to any drill or saw, Create's included: the texture
# fitted bits give Create's drill head (iron bits keep Create's own head), and the blades with their own texture
# (an iron blade is Create's own)
FITTINGS = ('stone', 'iron', 'gold', 'diamond')
BITS = {'stone': 'minecraft:block/cobblestone', 'gold': 'minecraft:block/gold_block',
        'diamond': 'minecraft:block/diamond_block'}
SAWS = ('stone', 'gold', 'diamond')


# machines that make things (MachineKind): Create's id, and the material Create's own counts as. All but the crafter
# come in every tier below as well, a tier being Create's machine in that material's casing; the mechanical crafter
# comes in Create's brass alone (Taran, 0.23.0)
MACHINES = {'mechanical_press': 'andesite', 'mechanical_mixer': 'andesite', 'millstone': 'andesite',
            'encased_fan': 'andesite', 'mechanical_saw': 'andesite', 'mechanical_drill': 'andesite',
            'deployer': 'andesite', 'mechanical_crafter': 'brass', 'mechanical_arm': 'brass'}
TIERED_MACHINES = [kind for kind in MACHINES if kind != 'mechanical_crafter']
MACHINE_TIERS = ('copper', 'iron', 'steel', 'aluminium', 'titanium')


def machines(*kinds):
    """Every tier of these machines (all of them when none are named), as block ids."""
    return [f'esoterra_core:{tier}_{kind}' for kind in TIERED_MACHINES if not kinds or kind in kinds
            for tier in MACHINE_TIERS]


def bits_name(material):
    return ('golden' if material == 'gold' else material) + '_drill_bits'


def blade_name(material):
    return ('golden' if material == 'gold' else material) + '_saw_blade'


# each tier's casing (EncasingCasing), which its machines are crafted with and swapped to
TIER_CASINGS = {'copper': 'create:copper_casing', 'iron': 'esoterra_core:iron_casing',
                'steel': 'esoterra_core:steel_casing', 'aluminium': 'esoterra_core:aluminium_casing',
                'titanium': 'esoterra_core:titanium_casing'}
# the textures of Create's models for each machine that a tier changes, the block's, the item's and those of the arm's
# moving parts (ModPartialModels): a texture of tools/create_machine_textures.json in the tier's colours, or the tier's
# own casing, gearbox face or chain drive. The rest (heads, blades, axles, the arm's cog) stay Create's
MACHINE_MODELS = {
    'mechanical_press': {
        'block': {'4': 'mechanical_press_side', 'particle': 'mechanical_press_side', 'gearbox_top': 'casing',
                  'gearbox': 'gearbox', 'mechanical_press_top': 'mechanical_press_top',
                  'mechanical_press_bottom': 'mechanical_press_bottom'},
        'item': {'8': 'mechanical_press_side', 'particle': 'mechanical_press_side', 'gearbox_top': 'casing',
                 'gearbox': 'gearbox', 'mechanical_press_top': 'mechanical_press_top',
                 'mechanical_press_bottom': 'mechanical_press_bottom'}},
    'mechanical_mixer': {
        'block': {'2': 'casing', '4': 'mixer_base_side', '11': 'mechanical_press_top', 'particle': 'mixer_base_side'},
        'item': {'2': 'casing', '4': 'mixer_base_side', '11': 'mechanical_press_top', 'particle': 'mixer_base_side'}},
    'millstone': {
        'block': {'0': 'gearbox', '5': 'millstone', 'particle': 'casing'},
        'item': {'0': 'gearbox', '5': 'millstone', 'particle': 'casing'}},
    'encased_fan': {
        'block': {'3': 'andesite_funnel_frame', 'back': 'gearbox', 'fan_casing': 'fan_casing', 'particle': 'fan_side',
                  'fan_side': 'fan_side'},
        'item': {'2': 'gearbox', 'fan_casing': 'fan_casing', 'particle': 'fan_side', 'fan_side': 'fan_side'}},
    'mechanical_saw': {
        'horizontal': {'slit': 'mechanical_saw_top_no_slot', 'particle': 'casing', 'gearbox_top': 'casing',
                       'encased_belt': 'chain_drive', 'gearbox': 'gearbox', 'andesite_casing_short': 'andesite_casing_short'},
        'vertical': {'gearbox_top': 'casing', 'gearbox': 'gearbox', 'andesite_casing_short': 'andesite_casing_short',
                     'particle': 'mechanical_saw_top', 'mechanical_saw_top': 'mechanical_saw_top'},
        'item': {'slit': 'mechanical_saw_top_no_slot', 'particle': 'casing', 'gearbox_top': 'casing',
                 'encased_belt': 'chain_drive', 'gearbox': 'gearbox', 'andesite_casing_short': 'andesite_casing_short'}},
    'mechanical_drill': {
        'block': {'4': 'mechanical_drill_top', '10': 'andesite_casing_very_short', 'gearbox_top': 'casing',
                  'particle': 'gearbox', 'gearbox': 'gearbox'},
        'item': {'8': 'mechanical_drill_top', '10': 'andesite_casing_very_short', 'gearbox': 'gearbox'}},
    'deployer': {
        'horizontal': {'5': 'andesite_casing_piston', '6': 'piston_bottom', '7': 'piston_inner', 'particle': 'casing',
                       'gearbox_top': 'casing', 'gearbox': 'gearbox', 'andesite_casing_short': 'andesite_casing_short'},
        'vertical': {'5': 'andesite_casing_piston', '6': 'piston_bottom', '7': 'piston_inner', 'particle': 'casing',
                     'gearbox_top': 'casing', 'gearbox': 'gearbox', 'andesite_casing_short': 'andesite_casing_short'},
        'item': {'10': 'andesite_casing_piston', '6': 'piston_bottom', '7': 'piston_inner', 'gearbox_top': 'casing',
                 'gearbox': 'gearbox', 'andesite_casing_short': 'andesite_casing_short'}},
    'mechanical_arm': {
        'block': {'3': 'mechanical_arm', '7': 'brass_block', 'particle': 'casing'},
        'item': {'5': 'mechanical_arm', '7': 'brass_block', '8': 'casing', 'particle': 'casing'},
        'base': {'3': 'brass_block', '5': 'mechanical_arm'}, 'lower_body': {'5': 'mechanical_arm'},
        'upper_body': {'5': 'mechanical_arm'}, 'claw_base': {'5': 'mechanical_arm'},
        'claw_base_goggles': {'5': 'mechanical_arm'}, 'lower_claw_grip': {'5': 'mechanical_arm'},
        'upper_claw_grip': {'5': 'mechanical_arm'}},
}
# Create's recipe for each machine (its data/create/recipes/crafting/kinetics), with C where its casing goes: a tier's
# takes the tier's casing instead (Taran). Pattern, the other keys, and how many it makes
MACHINE_RECIPES = {
    'mechanical_press': (['S', 'C', 'I'], {'S': {'item': 'create:shaft'},
                                           'I': {'tag': 'forge:storage_blocks/iron'}}, 1),
    'mechanical_mixer': (['S', 'C', 'I'], {'S': {'item': 'create:cogwheel'}, 'I': {'item': 'create:whisk'}}, 1),
    'millstone': (['G', 'C', 'I'], {'G': {'item': 'create:cogwheel'}, 'I': {'tag': 'forge:stone'}}, 1),
    'encased_fan': (['S', 'C', 'P'], {'S': {'item': 'create:shaft'}, 'P': {'item': 'create:propeller'}}, 1),
    'mechanical_saw': ([' A ', 'AIA', ' C '], {'A': {'tag': 'forge:plates/iron'}, 'I': {'tag': 'forge:ingots/iron'}}, 1),
    'mechanical_drill': ([' A ', 'AIA', ' C '], {'A': {'item': 'create:andesite_alloy'},
                                                 'I': {'tag': 'forge:ingots/iron'}}, 1),
    'deployer': (['B', 'C', 'I'], {'B': {'item': 'create:electron_tube'}, 'I': {'item': 'create:brass_hand'}}, 1),
    'mechanical_arm': (['LLA', 'L  ', 'IC '], {'L': {'tag': 'forge:plates/brass'}, 'A': {'item': 'create:andesite_alloy'},
                                               'I': {'item': 'create:precision_mechanism'}}, 1),
}


def machine_states(kind):
    """Create's blockstates for a machine, as the model and its x and y turn for each of Create's variants."""
    facing = {'up': (0, 0), 'down': (180, 0), 'north': (90, 0), 'east': (90, 90), 'south': (90, 180),
              'west': (90, 270)}
    horizontal = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    if kind == 'mechanical_press':
        return {f'facing={f}': ('block', 0, y) for f, y in horizontal.items()}
    if kind in ('encased_fan', 'mechanical_drill'):
        return {f'facing={f}': ('block', x, y) for f, (x, y) in facing.items()}
    if kind == 'mechanical_arm':
        return {'ceiling=false': ('block', 0, 0), 'ceiling=true': ('block', 180, 0)}
    if kind == 'mechanical_saw':
        # SawGenerator: the upright model turned along its axis, the lying one to face
        states = {}
        for along in ('false', 'true'):
            for f in facing:
                for flipped in ('false', 'true'):
                    if f in ('up', 'down'):
                        x, y = (180 if f == 'down' else 0), ((270 if along == 'true' else 0)
                                                             + (180 if flipped == 'true' else 0)) % 360
                        states[f'axis_along_first={along},facing={f},flipped={flipped}'] = ('vertical', x, y)
                    else:
                        y = {'south': 0, 'west': 90, 'north': 180, 'east': 270}[f]
                        states[f'axis_along_first={along},facing={f},flipped={flipped}'] = ('horizontal', 0, y)
        return states
    if kind == 'deployer':
        # DirectionalAxisBlockStateGen: upright when its shaft runs across the face it points out of
        states = {}
        for along in ('false', 'true'):
            for f in facing:
                if f in ('up', 'down'):
                    states[f'axis_along_first={along},facing={f}'] = (
                        'horizontal', 270 if f == 'down' else 90, 0 if along == 'true' else 90)
                else:
                    upright = (along == 'true') == (f in ('east', 'west'))
                    states[f'axis_along_first={along},facing={f}'] = (
                        'vertical' if upright else 'horizontal', 0, {'south': 0, 'west': 90, 'north': 180, 'east': 270}[f])
        return states
    return {'': ('block', 0, 0)}


# corners knocked off the top as a stone anvil wears: (x0, x1, z0, z1), each cut down to y 11
STONE_ANVIL_CHIPS = [[], [(13, 16, 2, 6)], [(13, 16, 2, 6), (0, 4, 10, 14)]]


def stone_anvil_model(wear):
    """A stone anvil with its top along x (facing east): cobblestone foot, stone waist and a smooth stone top, the
    recipe's three rows from the bottom up. StoneAnvilBlock's shapes match. Worn anvils have chips out of the top,
    built as a grid of columns so the chipped corners sit lower and show broken stone."""
    chips = STONE_ANVIL_CHIPS[wear]
    xs = sorted({0, 16} | {c[0] for c in chips} | {c[1] for c in chips})
    zs = sorted({2, 14} | {c[2] for c in chips} | {c[3] for c in chips})

    def height(x0, x1, z0, z1):
        return 11 if any(c[0] <= x0 and x1 <= c[1] and c[2] <= z0 and z1 <= c[3] for c in chips) else 14

    cells = {(i, j): height(xs[i], xs[i + 1], zs[j], zs[j + 1])
             for i in range(len(xs) - 1) for j in range(len(zs) - 1)}
    elements = [
        box([2, 0, 2], [14, 3, 14], dict(all_faces('#foot', skip=('down',)), down=face('#foot', 'down'))),
        box([4, 3, 5], [12, 9, 11], all_faces('#waist', skip=('up', 'down'))),
    ]
    for (i, j), top in cells.items():
        faces = {'up': face('#top' if top == 14 else '#broken'), 'down': face('#side')}
        for d, (di, dj) in {'west': (-1, 0), 'east': (1, 0), 'north': (0, -1), 'south': (0, 1)}.items():
            neighbour = cells.get((i + di, j + dj))
            if neighbour is None:
                faces[d] = face('#side')
            elif neighbour < top:
                faces[d] = face('#broken')  # the wall of a chip
        elements.append(box([xs[i], 9, zs[j]], [xs[i + 1], top, zs[j + 1]], faces))
    name = STONE_ANVILS[wear]
    return {
        'parent': 'block/block',
        'textures': {'particle': f'esoterra_core:block/{name}_side', 'foot': 'minecraft:block/cobblestone',
                     'waist': 'minecraft:block/stone', 'top': f'esoterra_core:block/{name}_top',
                     'side': f'esoterra_core:block/{name}_side', 'broken': 'esoterra_core:block/stone_anvil_broken'},
        'elements': elements,
    }


# Create's chain drive and gearshift models' elements (tools/create_chain_drive_models.json), which the copper looks'
# models are built from, turned so every face stands upright (baked_model)
CREATE_CHAIN_MODELS = json.load(open(os.path.join(ROOT, 'tools', 'create_chain_drive_models.json')))
FACE_DIRS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0),
             'down': (0, -1, 0)}
# each of Create's chain drive models: its shaft's axis, and the way its chain runs on to the next drive (an end's, out
# of its open side) or the axis it runs along (a middle's)
CHAIN_MODEL_AXES = {'single': ((0, 0, 1), None), 'end_horizontal': ((1, 0, 0), (0, 0, -1)),
                    'end_vertical': ((0, 1, 0), (0, 0, 1)), 'middle_horizontal': ((1, 0, 0), (0, 0, 1)),
                    'middle_vertical': ((0, 1, 0), (0, 0, 1))}
# how a clutch or gearshift lies on each axis, as Create's blockstates turn its model (its shaft upright)
GEARSHIFT_TURNS = {'x': {'x': 90, 'y': 90}, 'y': {}, 'z': {'x': 90, 'y': 180}}


def turn_vector(v, x=0, y=0):
    """v, a direction, as a blockstate's x and y turn a model: about x first (x: 90 takes north to down), then about y
    (y: 90 takes north to east)."""
    vx, vy, vz = v
    for _ in range(x // 90 % 4):
        vy, vz = vz, -vy
    for _ in range(y // 90 % 4):
        vx, vz = -vz, vx
    return vx, vy, vz


def face_frame(face):
    """Where a face's texture's top and right point when Minecraft maps the face by itself (no uv, no rotation), seen
    from outside it: up on every side, north on top, south underneath."""
    top = {'up': 'north', 'down': 'south'}.get(face, 'up')
    right = {'north': 'west', 'south': 'east', 'east': 'north', 'west': 'south'}.get(face, 'east')
    return FACE_DIRS[top], FACE_DIRS[right]


def parallel(a, b):
    return abs(sum(p * q for p, q in zip(a, b))) == 1


def baked_model(elements, x, y, texture_of):
    """Create's elements as a blockstate's x and y would turn them, with the turn made in the model and every face
    mapped by Minecraft from where it lies (no uv, no rotation), so its texture stands upright. texture_of(i, face,
    lo, hi) names the texture variable element i's face (turned) shows, or gives (variable, uv) for a strip of one.

    Create's models show some faces' textures on their sides or upside down (a chain drive at the far end of a row, a
    clutch on an upright shaft), which its own evenly lit textures bear; a texture lit from the upper left shows it as
    light from below or the side, so the copper looks' models are built this way (0.110.0). Minecraft puts a face at
    from or to as its side says (an up face at to's y), and a from past its to turns the faces between it inside out:
    Create's gearshift sets its plates in that way. Turning keeps that, each axis's ends taken from the axis it was."""
    names = {v: k for k, v in FACE_DIRS.items()}
    goes = [turn_vector(tuple(int(i == j) for j in range(3)), x, y) for i in range(3)]
    out = []
    for i, e in enumerate(elements):
        lo, hi = [0] * 3, [0] * 3
        for axis, v in enumerate(goes):
            j = next(k for k in range(3) if v[k])
            if v[j] > 0:
                lo[j], hi[j] = e['from'][axis], e['to'][axis]
            else:
                lo[j], hi[j] = 16 - e['to'][axis], 16 - e['from'][axis]
        lo, hi = [round(c, 4) for c in lo], [round(c, 4) for c in hi]
        faces = {}
        for face in e['faces']:
            world = names[turn_vector(FACE_DIRS[face], x, y)]
            got = texture_of(i, world, lo, hi)
            variable, uv = got if isinstance(got, tuple) else (got, None)
            faces[world] = dict({'texture': '#' + variable}, **({'uv': uv} if uv else {}))
        out.append({'from': lo, 'to': hi, 'faces': faces})
    return {'parent': 'block/block', 'elements': out}


def upright_chain_drive(model, x, y):
    """One of Create's chain drive models, turned x and y as chain_drive_states turns it, built upright (baked_model):
    on the faces the shaft comes out of, a lone drive shows its gearbox; one in a row, the chain running out from the
    bushing to the next drive to the face's right, left, top or bottom (end_right, end_left, end_up, end_down) or
    through it across or up and down (middle, middle_turned); on the rest the chain runs round the drive, across or
    up and down (run, run_turned), as it does round Create's."""
    shaft, on = (turn_vector(v, x, y) if v else None for v in CHAIN_MODEL_AXES[model])

    def texture_of(i, face, lo, hi):
        n = FACE_DIRS[face]
        top, right = face_frame(face)
        if parallel(n, shaft):
            if on is None:
                return 'gearbox'
            if model.startswith('middle'):
                return 'middle' if parallel(on, right) else 'middle_turned'
            if parallel(on, right):
                return 'end_right' if on == right else 'end_left'
            return 'end_up' if on == top else 'end_down'
        across = (n[1] * shaft[2] - n[2] * shaft[1], n[2] * shaft[0] - n[0] * shaft[2],
                  n[0] * shaft[1] - n[1] * shaft[0])
        return 'run' if parallel(across, right) else 'run_turned'
    return baked_model(CREATE_CHAIN_MODELS[model], x, y, texture_of)


def upright_gearshift(axis):
    """Create's gearshift model (a clutch's too), lying on axis, built upright (baked_model): its sides show the
    indicator drawn as it is where the shaft runs across them (face) and turned where it runs up and down
    (face_turned), its ends the frame, the gearbox's plate set in behind, and the plate's sunk edges a strip of the
    gearbox's own: in the frame's shadow along the top and left, lit along the bottom and right."""
    turns = GEARSHIFT_TURNS[axis]
    x, y = turns.get('x', 0), turns.get('y', 0)
    shaft = turn_vector((0, 1, 0), x, y)
    names = {v: k for k, v in FACE_DIRS.items()}
    ends = {1: turn_vector((0, 1, 0), x, y), 2: turn_vector((0, -1, 0), x, y)}

    def texture_of(i, face, lo, hi):
        n = FACE_DIRS[face]
        if i == 0:
            if parallel(n, shaft):
                return 'frame'
            return 'face' if parallel(shaft, face_frame(face)[1]) else 'face_turned'
        if parallel(n, shaft):
            return 'gearbox'
        # an edge of a plate's hollow, on the side its name says: in shadow under the frame's top and left lip
        top, right = face_frame(names[ends[i]])
        shade = n in (top, tuple(-c for c in right))
        span = [abs(b - a) for a, b in zip(lo, hi)]
        across = span[0] if face in ('north', 'south', 'up', 'down') else span[2]
        upward = span[1] if face not in ('up', 'down') else span[2]
        wide = across >= upward
        return 'gearbox', ([2, 15, 14, 16] if wide else [15, 2, 16, 14]) if shade else \
            ([2, 14, 14, 15] if wide else [14, 2, 15, 14])
    return baked_model(CREATE_CHAIN_MODELS['gearshift'], x, y, texture_of)


def chain_drive_turns():
    """Create's ChainDriveGenerator (MIT) in Python: which of the chain drive models each state of a chain drive
    shows (by axis, axis_along_first and part), turned how. A lone drive shows 'single'; one in a row shows an end or
    a middle, lying or upright."""
    turns = {}
    for axis in 'xyz':
        for along_first in (False, True):
            for part in ('start', 'middle', 'end', 'none'):
                if part == 'none':
                    suffix = 'single'
                    x = 90 if axis == 'y' else 0
                    y = 90 if axis == 'x' else 0
                else:
                    suffix = ('middle' if part == 'middle' else 'end') + '_' + (
                        'vertical' if axis == 'y' else 'horizontal')
                    if axis == 'x':
                        x = (90 if along_first else 0) + (180 if part == 'start' else 0)
                    elif axis == 'z':
                        x = 0 if along_first else (270 if part == 'start' else 90)
                    else:
                        x = 0
                    if axis == 'z':
                        y = 270 if along_first and part == 'end' else 90
                    elif axis == 'y':
                        flip = (part == 'end' and not along_first) or (part == 'start' and along_first)
                        y = (90 if along_first else 0) + (180 if flip else 0)
                    else:
                        y = 0
                key = f'axis={axis},axis_along_first={str(along_first).lower()},part={part}'
                turns[key] = (suffix, x % 360, y % 360)
    return turns


def chain_drive_states(model, powered=False, upright=False):
    """The model each state of a chain drive (or a chain gearshift, powered or not) shows: Create's, turned as
    chain_drive_turns says, or (upright, the copper looks') one built for that state already turned
    (upright_chain_drive), named upright_chain_name."""
    states = {}
    for key, (suffix, x, y) in chain_drive_turns().items():
        rot = {} if upright else {k: v for k, v in (('x', x), ('y', y)) if v}
        shown = f'{model}/upright/{upright_chain_name(key)}' if upright else f'{model}/{suffix}'
        for on in (('false', 'true') if powered else (None,)):
            full = key + (f',powered={on}' if on else '')
            states[full] = dict({'model': shown + ('_powered' if on == 'true' else '')}, **rot)
    return states


def upright_chain_name(key):
    """The upright model a chain drive's state shows, named by its shaft's axis and the axis its chain runs along (in
    a row: start, middle or end), or its shaft's alone."""
    props = dict(kv.split('=') for kv in key.split(','))
    axis, part = props['axis'], props['part']
    if part == 'none':
        return f'shaft_{axis}_single'
    others = [a for a in 'xyz' if a != axis]
    run = others[0] if props['axis_along_first'] == 'true' else others[1]
    return f'shaft_{axis}_run_{run}_{part}'


# Create's BracketGenerator: for each way a bracket faces, which of its models (lying on the ground or against a wall)
# it shows, turned how (x, y). The same for shaft, cog and pipe brackets
BRACKET_TURNS = {('false', 'down'): (180, 0, 'ground'), ('false', 'east'): (0, 0, 'wall'),
                 ('false', 'north'): (90, 270, 'wall'), ('false', 'south'): (90, 90, 'wall'),
                 ('false', 'up'): (0, 0, 'ground'), ('false', 'west'): (0, 180, 'wall'),
                 ('true', 'down'): (180, 90, 'ground'), ('true', 'east'): (90, 0, 'wall'),
                 ('true', 'north'): (0, 270, 'wall'), ('true', 'south'): (0, 90, 'wall'),
                 ('true', 'up'): (0, 90, 'ground'), ('true', 'west'): (90, 180, 'wall')}


def bracket_states(tex):
    return {f'axis_along_first={first},facing={facing},type={kind}': dict(
                {'model': f'esoterra_core:block/bracket/{tex}/{kind}_{lie}'}, **({'x': x} if x else {}), **({'y': y} if y else {}))
            for (first, facing), (x, y, lie) in BRACKET_TURNS.items() for kind in ('cog', 'pipe', 'shaft')}


def clockwork_box(frm, to, side=(8, 0), end=None, turn=None, axis='y'):
    """A box of polished brass (brass_clockwork.png). Each face takes a patch of the texture its own size, from the
    corner `side`, or `end` for its top and bottom, so thin parts show the brass at their own scale. `turn` turns it about
    the block's middle round `axis`: round the arbor for a wheel, round the shaft for a bracket's bridge."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
    end = end or side

    def uv(corner, w, h):
        return [corner[0], corner[1], min(16, corner[0] + w), min(16, corner[1] + h)]
    faces = {'north': uv(side, dx, dy), 'south': uv(side, dx, dy), 'east': uv(side, dz, dy), 'west': uv(side, dz, dy),
             'up': uv(end, dx, dz), 'down': uv(end, dx, dz)}
    element = {'from': list(frm), 'to': list(to), 'faces': {d: {'uv': f, 'texture': '#0'} for d, f in faces.items()}}
    if turn:
        element['rotation'] = {'angle': turn, 'axis': axis, 'origin': [8, 8, 8]}
    return element


def clockwork_arbor():
    """The slender rod brass parts turn on, end to end of the block: three pixels across where Create's shafts are four
    (Taran, 0.26.0: a little thicker than the two it was), with no collars on it."""
    side = {'uv': [0, 0, 3, 16], 'texture': '#0'}
    return {'from': [6.5, 0, 6.5], 'to': [9.5, 16, 9.5],
            'faces': dict({d: dict(side) for d in ('north', 'east', 'south', 'west')},
                          up={'uv': [0, 0, 3, 3], 'texture': '#0'}, down={'uv': [0, 0, 3, 3], 'texture': '#0'})}


def clockwork_wheel(rim, teeth_out, ring_sides, tooth_turns, spoke_width, hoop=None):
    """A thin brass wheel in the XZ plane, two pixels thick: a ring of `ring_sides` flat bars whose outside is `rim`
    pixels from the middle, a tooth two pixels wide reaching out to `teeth_out` at every angle in `tooth_turns` (the
    same places as the teeth on Create's cog of that size, so they mesh), four spokes and a hub on the arbor. A
    `hoop`, for decoration (Taran, 0.23.0), is a slender eight-sided ring across the spokes that far out."""
    inner = rim - 1.5
    half_side = rim * math.tan(math.pi / ring_sides)
    lo, hi = 8 - half_side, 8 + half_side

    def ring_bars(y0, y1):
        return [((lo, y0, 8 + inner), (hi, y1, 8 + rim)), ((lo, y0, 8 - rim), (hi, y1, 8 - inner)),
                ((8 - rim, y0, lo), (8 - inner, y1, hi)), ((8 + inner, y0, lo), (8 + rim, y1, hi))]
    ring_turns = [0, 45] if ring_sides == 8 else [0, 22.5, 45, -22.5]
    # round the ring every other bar is a twentieth of a pixel thinner each side, so where two overlap at a corner
    # their faces never lie in one plane and flicker (as gen_oil's flywheel rim)
    elements = [clockwork_box([round(c, 3) for c in a], [round(c, 3) for c in b], turn=t)
                for i, t in enumerate(ring_turns) for a, b in ring_bars(*((7, 9) if i % 2 == 0 else (7.05, 8.95)))]
    out = 8 + teeth_out
    teeth = [((8 + rim, 7, 7), (out, 9, 9)), ((16 - out, 7, 7), (8 - rim, 9, 9)),
             ((7, 7, 8 + rim), (9, 9, out)), ((7, 7, 16 - out), (9, 9, 8 - rim))]
    elements += [clockwork_box(a, b, turn=t) for t in tooth_turns for a, b in teeth]
    w0, w1 = 8 - spoke_width / 2, 8 + spoke_width / 2
    elements += [clockwork_box((8 - inner, 7.5, w0), (8 + inner, 8.5, w1), turn=22.5),
                 clockwork_box((w0, 7.5, 8 - inner), (w1, 8.5, 8 + inner), turn=22.5)]
    if hoop:
        # inside the spokes where it crosses them, and its own corners apart, as the ring's
        half = hoop * math.tan(math.pi / 8)
        lo, hi = round(8 - half, 3), round(8 + half, 3)
        for t, (y0, y1) in ((0, (7.55, 8.45)), (45, (7.6, 8.4))):
            bars = [((lo, y0, 8 + hoop - 1), (hi, y1, 8 + hoop)), ((lo, y0, 8 - hoop), (hi, y1, 9 - hoop)),
                    ((8 - hoop, y0, lo), (9 - hoop, y1, hi)), ((7 + hoop, y0, lo), (8 + hoop, y1, hi))]
            elements += [clockwork_box(a, b, turn=t) for a, b in bars]
    elements.append(clockwork_box((6, 6, 6), (10, 10, 10), side=(3, 4), end=(3, 0)))
    return elements


def large_cogwheel_base(name):
    """Create's large cogwheel (name: large_cogwheel or large_cogwheel_shaftless) for the metal ones, its turned inner
    case 0.1 px inside the other top and bottom, where Create has it 0.025 px: the two cases' faces show different
    pixels, and 0.025 px apart they flicker from 25 blocks or so (Create's own wheel does too)."""
    model = json.loads(json.dumps(CREATE_LARGE_COGWHEELS[name]))
    for e in model['elements']:
        if e.get('name') == 'GearCaseInnerRotated':
            e['from'][1], e['to'][1] = 6.7, 9.3
    return model


def clockwork_models():
    """Brass shafts and cogs look fine and delicate, like a clock's works (Taran): a slender plain arbor, and thin
    spoked wheels with slender teeth, the large one with a hoop across its spokes."""
    textures = {'0': 'esoterra_core:block/brass_clockwork', 'particle': 'esoterra_core:block/brass_clockwork'}
    small = clockwork_wheel(6, 9, 8, [0, 45], 1)
    large = clockwork_wheel(11.5, 15, 16, [0, 22.5, 45, -22.5], 1.5, hoop=6)
    half_side = {'uv': [0, 8, 3, 16], 'rotation': 90, 'texture': '#0'}
    return {
        'brass_shaft': {'parent': 'block/block', 'textures': textures, 'elements': [clockwork_arbor()]},
        # the half an arbor that turns in each open side of a gearbox, pointing south as Create's half shaft does
        'brass_shaft_half': {'parent': 'block/block', 'textures': textures, 'elements': [{
            'from': [6.5, 6.5, 8], 'to': [9.5, 9.5, 16],
            'faces': dict({d: dict(half_side) for d in ('east', 'west', 'up', 'down')},
                          north={'uv': [0, 0, 3, 3], 'texture': '#0'}, south={'uv': [0, 0, 3, 3], 'texture': '#0'})}]},
        'brass_cogwheel': {'parent': 'create:block/large_wheels', 'textures': textures,
                           'elements': [clockwork_arbor()] + small},
        'brass_large_cogwheel': {'parent': 'create:block/large_wheels', 'textures': textures,
                                 'elements': [clockwork_arbor()] + large},
        'brass_large_cogwheel_shaftless': {'parent': 'create:block/large_wheels', 'textures': textures,
                                           'elements': large},
        'brass_cogwheel_shaftless': {'parent': 'create:block/large_wheels', 'textures': textures, 'elements': small},
    }


def clock_bridge_model(kind, lie):
    """A brass bracket as a clock bridge (Taran, 0.26.0): a thin pierced brass plate standing over the part, as the
    bridges over a watch's wheels do, a round bearing ring round the shaft at its heart, its two legs screwed down to
    the block by a foot strip. Laid out lying on the ground with the shaft running north to south through the middle,
    as Create's bracket models are; against a wall it is the same turned onto its side. A cog's has two bridges either
    side of the wheel, and a pipe's a wider ring on a single post."""
    boxes = []  # (from, to, turn about the shaft)

    def ring(z0, z1, inner, outer):
        # a twentieth of a pixel slimmer than the plate it is set in, and its turned bars a tenth, so no two of their
        # faces lie in one plane where they overlap and flicker
        half = outer * math.tan(math.pi / 8)
        lo, hi = 8 - half, 8 + half
        for t, inset in ((0, 0.05), (45, 0.1)):
            a0, a1 = z0 + inset, z1 - inset
            bars = [((lo, 8 + inner, a0), (hi, 8 + outer, a1)), ((lo, 8 - outer, a0), (hi, 8 - inner, a1)),
                    ((8 - outer, lo, a0), (8 - inner, hi, a1)), ((8 + inner, lo, a0), (8 + outer, hi, a1))]
            boxes.extend((a, b, t) for a, b in bars)

    def bridge(z0, z1):
        ring(z0, z1, 2.1, 3.6)  # round any shaft, Create's four pixels as well as brass's three
        boxes.append(((3.2, 1, z0), (4.7, 8, z1), 0))  # the legs
        boxes.append(((11.3, 1, z0), (12.8, 8, z1), 0))
        boxes.append(((4.7, 2.5, z0 + 0.25), (11.3, 3.5, z1 - 0.25), 0))  # the arch between them, under the ring
        foot(z0 - 0.5, z1 + 0.5, 1.5, 14.5)

    def foot(z0, z1, x0, x1):
        boxes.append(((x0, 0, z0), (x1, 1, z1), 0))
        zc = (z0 + z1) / 2
        for x in (x0 + 0.5, x1 - 1.5):  # a screw head at each end
            boxes.append(((x, 1, zc - 0.5), (x + 1, 1.5, zc + 0.5), 0))

    if kind == 'shaft':
        bridge(7, 9)
    elif kind == 'cog':
        bridge(3, 5)
        bridge(11, 13)
    else:
        ring(7, 9, 4.1, 5.6)
        boxes.append(((7, 1, 7), (9, 2.6, 9), 0))
        foot(6.5, 9.5, 2, 14)

    def turned(frm, to):
        # onto a wall: (x, y, z) to (y, 16 - x, z), the foot against the west face
        (x0, y0, z0), (x1, y1, z1) = frm, to
        return (y0, 16 - x1, z0), (y1, 16 - x0, z1)
    elements = []
    for frm, to, turn in boxes:
        if lie == 'wall':
            frm, to = turned(frm, to)
        elements.append(clockwork_box([round(c, 3) for c in frm], [round(c, 3) for c in to], turn=turn, axis='z'))
    return {'parent': 'block/block',
            'textures': {'0': 'esoterra_core:block/brass_clockwork', 'particle': 'esoterra_core:block/brass_clockwork'},
            'elements': elements}


def gen_models_and_states():
    for capped in ('', '_capped'):
        write_json(asset('models', 'block', f'kiln{capped}.json'), kiln_model(chimney=not capped))
        write_json(asset('models', 'block', f'kiln_lit{capped}.json'), {
            'parent': f'esoterra_core:block/kiln{capped}',
            'textures': {'inside': 'esoterra_core:block/kiln_inside_lit', 'embers': 'esoterra_core:block/kiln_embers'}})
        # heated from underneath with its own fire out: the inside glows over cold ash
        write_json(asset('models', 'block', f'kiln_hot{capped}.json'), {
            'parent': f'esoterra_core:block/kiln{capped}', 'textures': {'inside': 'esoterra_core:block/kiln_inside_lit'}})
    variants_kiln = {}
    for facing, y in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        for heat in range(5):
            for chimney in ('false', 'true'):
                for lit in ('false', 'true'):
                    look = '_lit' if lit == 'true' else '_hot' if heat > 0 else ''
                    v = {'model': f'esoterra_core:block/kiln{look}' + ('' if chimney == 'true' else '_capped')}
                    if y:
                        v['y'] = y
                    variants_kiln[f'chimney={chimney},facing={facing},heat={heat},lit={lit}'] = v
    write_json(asset('blockstates', 'kiln.json'), {'variants': variants_kiln})
    write_json(asset('models', 'item', 'kiln.json'), {'parent': 'esoterra_core:block/kiln'})
    # the Steel Furnace: the Furnace's shape, cased in steel
    steel = 'esoterra_core:block/steel_casing'
    for capped in ('', '_capped'):
        write_json(asset('models', 'block', f'steel_furnace{capped}.json'), {
            'parent': f'esoterra_core:block/kiln{capped}', 'textures': {'particle': steel, 'side': steel, 'top': steel}})
        write_json(asset('models', 'block', f'steel_furnace_lit{capped}.json'), {
            'parent': f'esoterra_core:block/steel_furnace{capped}',
            'textures': {'inside': 'esoterra_core:block/kiln_inside_lit', 'embers': 'esoterra_core:block/kiln_embers'}})
        write_json(asset('models', 'block', f'steel_furnace_hot{capped}.json'), {
            'parent': f'esoterra_core:block/steel_furnace{capped}', 'textures': {'inside': 'esoterra_core:block/kiln_inside_lit'}})
    write_json(asset('blockstates', 'steel_furnace.json'), {'variants': {
        k: dict(v, model=v['model'].replace('block/kiln', 'block/steel_furnace')) for k, v in variants_kiln.items()}})
    write_json(asset('models', 'item', 'steel_furnace.json'), {'parent': 'esoterra_core:block/steel_furnace'})

    for name in ('large_cogwheel', 'large_cogwheel_shaftless'):
        write_json(asset('models', 'block', name + '_base.json'), large_cogwheel_base(name))
    # the hand-drawn looks' chain drives, clutches and gearshifts (copper's since 0.110.0, the other metals' and brass's
    # since 0.111.0) show every face upright: Create's models built already turned, one for each way they lie
    # (upright_chain_drive, upright_gearshift), each look's own naming its textures
    upright_chains = {}
    for key, (suffix, x, y) in chain_drive_turns().items():
        upright_chains[upright_chain_name(key)] = (suffix, x, y)
    for name, (suffix, x, y) in upright_chains.items():
        write_json(asset('models', 'block', 'upright', 'chain_drive', name + '.json'), upright_chain_drive(suffix, x, y))
    for axis in 'xyz':
        write_json(asset('models', 'block', 'upright', 'gearshift', axis + '.json'), upright_gearshift(axis))
    for tex in TEXTURE_STAGES:
        t = lambda n: f'esoterra_core:block/{tex}_{n}'
        # what turns in a holder: its own material's shafts, plain titanium in a tinted titanium one
        a = lambda n: f'esoterra_core:block/{"titanium" if holds_only(tex) else tex}_{n}'
        if not holds_only(tex):
            write_json(asset('models', 'block', f'{tex}_shaft.json'), {
                'parent': 'create:block/shaft',
                'textures': {'0': t('axis'), '1': t('axis_top'), 'particle': t('axis')}})
            # the half shafts a gearbox turns, one per open side
            write_json(asset('models', 'block', f'{tex}_shaft_half.json'), {
                'parent': 'create:block/shaft_half',
                'textures': {'0': t('axis'), '1': t('axis_top'), 'particle': t('axis')}})
        write_json(asset('models', 'block', f'{tex}_gearbox.json'), {
            'parent': 'create:block/gearbox/block',
            'textures': {'0': t('casing'), '1': t('gearbox'), 'particle': t('casing')}})
        write_json(asset('models', 'block', f'{tex}_gearbox_item.json'), {
            'parent': 'create:block/gearbox/item',
            'textures': {'0': t('casing'), '1': t('gearbox'), 'particle': t('casing'), '1_0': a('axis'),
                         '1_1': a('axis_top')}})
        # clutches and gearshifts share Create's gearshift model: indicator sides, framed ends with the plate inset.
        # Brass has neither (NO_BRASS)
        if tex != 'brass':
            for part in ('clutch', 'gearshift'):
                for powered, state in (('', 'off'), ('_powered', 'on')):
                    if upright_look(tex):
                        for axis in 'xyz':
                            write_json(asset('models', 'block', f'{tex}_{part}', 'upright', f'{axis}{powered}.json'), {
                                'parent': f'esoterra_core:block/upright/gearshift/{axis}',
                                'textures': {'face': t(f'{part}_{state}'), 'face_turned': t(f'{part}_{state}_turned'),
                                             'gearbox': t('gearbox'), 'frame': t('frame'),
                                             'particle': t(f'{part}_{state}')}})
                        continue
                    write_json(asset('models', 'block', f'{tex}_{part}{powered}.json'), {
                        'parent': 'create:block/gearshift/block',
                        'textures': {'0': t(f'{part}_{state}'), '1': t('gearbox'), '2': t('frame'),
                                     'particle': t(f'{part}_{state}')}})
            write_json(asset('models', 'block', f'{tex}_clutch_item.json'), {
                'parent': 'create:block/clutch/item',
                'textures': {'0': t('clutch_off'), '1': t('gearbox'), '4': t('frame'), 'particle': a('axis'),
                             '1_0': a('axis'), '1_1': a('axis_top')}})
            write_json(asset('models', 'block', f'{tex}_gearshift_item.json'), {
                'parent': 'create:block/gearshift/item',
                'textures': {'0': t('gearshift_off'), '1': t('gearbox'), 'particle': a('axis'), '1_0': a('axis'),
                             '1_1': a('axis_top')}})
        # Create's bracket models, lying on the ground or against a wall, for shafts, cogs and pipes, in this material;
        # brass's is a clock bridge of its own
        for kind in ('shaft', 'cog', 'pipe'):
            for lie in ('ground', 'wall'):
                write_json(asset('models', 'block', 'bracket', tex, f'{kind}_{lie}.json'),
                           clock_bridge_model(kind, lie) if tex == 'brass' else {
                    'parent': f'create:block/bracket/{kind}/{lie}',
                    'textures': {'bracket': t('bracket'), 'plate': t('bracket_plate'), 'particle': t('bracket_plate')}})
        if tex in WOODS:
            continue
        if not holds_only(tex):
            write_json(asset('models', 'block', f'{tex}_cogwheel.json'), {
                'parent': 'create:block/cogwheel',
                'textures': {'0': t('cogwheel_axis'), '3': t('axis_top'), '1_2': t('cogwheel'),
                             'particle': t('cogwheel')}})
            write_json(asset('models', 'block', f'{tex}_large_cogwheel.json'), {
                'parent': 'esoterra_core:block/large_cogwheel_base',
                'textures': {'0': t('cogwheel_axis'), '3': t('axis_top'), '4': t('large_cogwheel'),
                             'particle': t('large_cogwheel')}})
            write_json(asset('models', 'block', f'{tex}_large_cogwheel_shaftless.json'), {
                'parent': 'esoterra_core:block/large_cogwheel_shaftless_base',
                'textures': {'4': t('large_cogwheel'), 'particle': t('large_cogwheel')}})
            # an encased cog turns without its shaft, which comes out of the casing in halves where a shaft meets it
            write_json(asset('models', 'block', f'{tex}_cogwheel_shaftless.json'), {
                'parent': 'create:block/cogwheel_shaftless',
                'textures': {'1_2': t('cogwheel'), 'particle': t('cogwheel')}})
        if tex == 'brass':
            for name, model in clockwork_models().items():
                write_json(asset('models', 'block', name + '.json'), model)
        # chain drives and chain gearshifts take Create's chain drive models: a lone drive shows the gearbox's
        # bushing on its ends, a drive in a row shows the chain running on to its neighbours
        for part, sides in (('chain_drive', {'': t('chain_drive')}),
                            ('chain_gearshift', {'': t('chain_gearshift_off'), '_powered': t('chain_gearshift_on')})):
            if tex == 'brass' and part in NO_BRASS:
                continue
            for powered, side in sides.items():
                if upright_look(tex):
                    state = '_' + side.rsplit('_', 1)[1] if part == 'chain_gearshift' else ''
                    roles = {'gearbox': t('gearbox'), 'end_right': t('chain_drive_end'),
                             'end_left': t('chain_drive_end_left'), 'end_up': t('chain_drive_end_up'),
                             'end_down': t('chain_drive_end_down'), 'middle': t('chain_drive_middle'),
                             'middle_turned': t('chain_drive_middle_turned'), 'run': side,
                             'run_turned': t(f'{part}{state}_turned'), 'particle': t('casing')}
                    for name in upright_chains:
                        write_json(asset('models', 'block', f'{tex}_{part}', 'upright', f'{name}{powered}.json'), {
                            'parent': f'esoterra_core:block/upright/chain_drive/{name}', 'textures': roles})
                    continue
                for suffix, own in [('single', {'1': t('gearbox')})] + [
                        (f'{section}_{lie}', {'2': t('chain_drive_end')} if section == 'end'
                         else {'1': t('chain_drive_middle')})
                        for section in ('end', 'middle') for lie in ('horizontal', 'vertical')]:
                    write_json(asset('models', 'block', f'{tex}_{part}', f'{suffix}{powered}.json'), {
                        'parent': f'create:block/encased_chain_drive/{suffix}',
                        'textures': dict({'side': side, 'particle': t('casing')}, **own)})
            write_json(asset('models', 'block', f'{tex}_{part}', 'item.json'), {
                'parent': 'create:block/encased_chain_drive/item',
                'textures': {'side': sides[''], '1': t('gearbox'), 'particle': t('casing'), '1_0': a('axis'),
                             '1_1': a('axis_top')}})

    for name, material, part, stage, waxed, tex in VARIANTS:
        if part == 'bracket':
            write_json(asset('blockstates', name + '.json'), {'variants': bracket_states(tex)})
            write_json(asset('models', 'item', name + '.json'), {'parent': 'esoterra_core:block/bracket/brass/shaft_ground'}
                       if tex == 'brass' else {
                'parent': 'create:block/bracket/item',
                'textures': {'bracket': f'esoterra_core:block/{tex}_bracket', 'plate': f'esoterra_core:block/{tex}_bracket_plate'}})
            continue
        model = f'esoterra_core:block/{tex}_{part}'
        # gearboxes keep their casing texture upright whichever way they lie, as Create's does
        lock = {'uvlock': True} if part == 'gearbox' else {}
        turns = {'x': {'x': 90, 'y': 90}, 'y': {}, 'z': {'x': 90, 'y': 180}}
        upright = upright_look(tex)
        if part in ('clutch', 'gearshift'):
            states = {f'axis={axis},powered={powered}': dict(
                          {'model': model + ('_powered' if powered == 'true' else '')}, **rot)
                      for axis, rot in turns.items() for powered in ('false', 'true')}
            if upright:
                states = {f'axis={axis},powered={powered}': {
                              'model': f'{model}/upright/{axis}' + ('_powered' if powered == 'true' else '')}
                          for axis in 'xyz' for powered in ('false', 'true')}
        elif part in CHAINS:
            states = chain_drive_states(model, powered=part == 'chain_gearshift', upright=upright)
        else:
            states = {f'axis={axis}': dict({'model': model}, **rot, **lock) for axis, rot in turns.items()}
        write_json(asset('blockstates', name + '.json'), {'variants': states})
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': model + '/item' if part in CHAINS else model + '_item' if part in CASED else model})

    parts = bellows_parts()
    for name in ['bellows', 'bellows/lid', 'bellows/bag', 'bellows/crank']:
        write_json(asset('models', 'block', name + '.json'), parts[name])
    write_json(asset('models', 'item', 'bellows.json'), parts['item'])
    write_json(asset('blockstates', 'bellows.json'), {'variants': {
        f'facing={facing}': dict({'model': 'esoterra_core:block/bellows'}, **({'y': y} if y else {}))
        for facing, y in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]}})

    for wear, name in enumerate(STONE_ANVILS):
        write_json(asset('models', 'block', name + '.json'), stone_anvil_model(wear))
        write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{name}'})
        # the model's top runs along x; StoneAnvilBlock faces across the placer's view, as vanilla anvils do
        write_json(asset('blockstates', name + '.json'), {'variants': {
            f'facing={facing}': dict({'model': f'esoterra_core:block/{name}'}, **({'y': y} if y else {}))
            for facing, y in [('east', 0), ('south', 90), ('west', 180), ('north', 270)]}})

    # fitted bits are Create's drill head with their own texture (texture "2", the vanilla anvil on Create's own),
    # which TieredDrillRenderer and TieredDrillVisual draw in place of Create's head
    for material, tex in BITS.items():
        write_json(asset('models', 'block', bits_name(material), 'head.json'), {
            'parent': 'create:block/mechanical_drill/head', 'textures': {'2': tex, 'particle': tex}})
    # fitted blades are Create's blade with their own texture, which TieredSawRenderer draws in place of Create's.
    # Like Create's, a still blade is the turning blade's model with a still texture
    for material in SAWS:
        turning = f'esoterra_core:block/{blade_name(material)}'
        still = turning + '_static'
        for lie in ('horizontal', 'vertical'):
            for spin, parent, tex in (('active', 'active', turning), ('reversed', 'reversed', turning),
                                      ('inactive', 'active', still)):
                write_json(asset('models', 'block', blade_name(material), f'blade_{lie}_{spin}.json'), {
                    'parent': f'create:block/mechanical_saw/blade_{lie}_{parent}',
                    'textures': {'stonecutter_saw': tex}})
    for material in FITTINGS:
        for name in (bits_name(material), blade_name(material)):
            write_json(asset('models', 'item', name + '.json'),
                       {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})

    for metal in ('iron', 'steel', 'aluminium', 'titanium'):
        write_json(asset('models', 'block', f'{metal}_casing.json'),
                   {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{metal}_casing'}})
        write_json(asset('models', 'item', f'{metal}_casing.json'), {'parent': f'esoterra_core:block/{metal}_casing'})
        write_json(asset('blockstates', f'{metal}_casing.json'),
                   {'variants': {'': {'model': f'esoterra_core:block/{metal}_casing'}}})

    for item in ['coal_coke', 'iron_bloom', 'slag', 'cementation_pack', 'blister_steel', 'steel_ingot', 'steel_nugget',
                 'steel_sheet', 'aluminium_ingot', 'aluminium_nugget', 'aluminium_sheet', 'bakelite', 'bauxite',
                 'aluminium_hydroxide', 'alumina']:
        write_json(asset('models', 'item', item + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{item}'}})


# ------------------------------------------------------------------------------------------------ lang

def title_case(name):
    return ' '.join(w.capitalize() for w in name.split('_'))


def tinted_title(name):
    """A name in title case, a titanium tint hyphenated: Gold-Tinted Titanium."""
    return title_case(name).replace(' Tinted ', '-Tinted ')


# Create's machine, clutch, gearshift, chain drive and mover scenes, shown for ours too (ModPonderPlugin): registered by
# us, they read their text from our namespace, so it is copied here from Create's en_us.json (Create is MIT licensed)
CREATE_PONDER_TEXT = {
    'mechanical_press': ['Processing Items with the Mechanical Press',
                         'The Mechanical Press can process items provided beneath it',
                         'The Input items can be dropped or placed on a Depot under the Press',
                         'When items are provided on a belt...',
                         'The Press will hold and process them automatically'],
    'mechanical_press_compacting': ['Compacting items with the Mechanical Press',
                                    'Pressing items held in a Basin will cause them to be Compacted',
                                    'Compacting includes any filled 2x2 or 3x3 Crafting Recipe, plus a couple extra '
                                    'ones',
                                    'Some of those recipes may require the heat of a Blaze Burner',
                                    'The filter slot can be used in case two recipes are conflicting.'],
    'mechanical_mixer': ['Processing Items with the Mechanical Mixer',
                         'With a Mixer and Basin, some Crafting Recipes can be automated',
                         'Available recipes include any Shapeless Crafting Recipe, plus a couple extra ones',
                         'Some of those recipes may require the heat of a Blaze Burner',
                         'The filter slot can be used in case two recipes are conflicting.'],
    'millstone': ['Processing Items in the Millstone',
                  'Millstones process items by grinding them',
                  'They can be powered from the side using cogwheels',
                  'Throw or Insert items at the top',
                  'After some time, the result can be obtained via Right-click',
                  'The outputs can also be extracted by automation'],
    'fan_direction': ['Air flow of Encased Fans',
                      'Encased Fans use Rotational Force to create an Air Current',
                      'Strength and Direction of Flow depends on the Rotational Input'],
    'fan_processing': ['Processing Items using Encased Fans',
                       'When passing through lava, the Air Flow becomes Heated',
                       'Items caught in the area will be smelted',
                       'Food items thrown here would be incinerated',
                       'Instead, a setup for Smoking using Fire should be used for them',
                       'Air Flows passing through water create a Washing Setup',
                       'Some interesting new processing can be done with it',
                       'The Speed of the Fan does NOT affect the processing speed, only its range',
                       'Fan Processing can also be applied to Items on Depots and Belts'],
    'mechanical_saw_processing': ['Processing Items on the Mechanical Saw',
                                  'Upward facing Mechanical Saws can process a variety of items',
                                  'The processed item always moves against the rotational input to the saw',
                                  'Saws can work in-line with Mechanical Belts',
                                  'When an ingredient has multiple possible outcomes, the filter slot can specify it',
                                  'Without filter, the Saw would cycle through all outcomes instead'],
    'mechanical_saw_breaker': ['Cutting Trees with the Mechanical Saw',
                               'When given Rotational Force, a Mechanical Saw will cut trees directly in front of it',
                               'In order to cut the tree fully, the Saw has to break the last block connecting it to '
                               'the ground'],
    'mechanical_saw_contraption': ['Using Mechanical Saws on Contraptions',
                                   'Whenever Saws are moved as part of an animated Contraption...',
                                   '...they will cut any trees the contraption runs them into'],
    'mechanical_drill': ['Breaking Blocks with the Mechanical Drill',
                         'When given Rotational Force, a Mechanical Drill will break blocks directly in front of it',
                         'Its mining speed depends on the Rotational Input'],
    'mechanical_drill_contraption': ['Using Mechanical Drills on Contraptions',
                                     'Whenever Drills are moved as part of an animated Contraption...',
                                     '...they will break blocks the contraption runs them into'],
    'deployer': ['Using the Deployer',
                 'Given Rotational Force, a Deployer can imitate player interactions',
                 'It will always interact with the position 2 blocks in front of itself',
                 'Blocks directly in front will not obstruct it',
                 'Deployers can:',
                 'Place Blocks,',
                 'Use Items,',
                 'Activate Blocks,',
                 'Harvest blocks',
                 'and Attack Mobs',
                 'Right-click the front to give it an Item to use',
                 'Items can also be inserted automatically',
                 'Deployers carry a filter slot',
                 'When a filter is set, it activates only while holding a matching item',
                 'Only items matching the filter can now be inserted...',
                 '...and only non-matching items will be extracted'],
    'deployer_modes': ['Modes of the Deployer',
                       'By default, a Deployer imitates a Right-click interaction',
                       'Using a Wrench, it can be set to imitate a Left-click instead'],
    'deployer_processing': ['Processing Items using Deployers',
                            'With a fitting held item, Deployers can process items provided beneath them',
                            'The Input items can be dropped or placed on a Depot under the Deployer',
                            'When items are provided on a belt...',
                            'The Deployer will hold and process them automatically'],
    'deployer_redstone': ['Controlling Deployers with Redstone',
                          'When powered by Redstone, Deployers will not activate',
                          'Before stopping, the Deployer will finish any started cycles',
                          'Thus, a negative pulse can be used to trigger exactly one activation cycle'],
    'deployer_contraption': ['Using Deployers on Contraptions',
                             'Whenever Deployers are moved as part of an animated Contraption...',
                             'They activate at each visited location, using items from inventories anywhere on the '
                             'contraption',
                             'The Filter slot can be used to specify which items to pull'],
    'mechanical_crafter': ['Setting up Mechanical Crafters',
                           'An array of Mechanical Crafters can be used to automate any Crafting Recipe',
                           "Using a Wrench, the Crafters' paths can be arranged",
                           'For a valid setup, all paths have to converge into one exit at any side',
                           'The outputs will be placed into the inventory at the exit',
                           'Mechanical Crafters require Rotational Force to operate',
                           'Right-Click the front to insert Items manually',
                           'Once every slot of a path contains an Item, the crafting process will begin',
                           'For recipes not fully occupying the crafter setup, the start can be forced using a '
                           'Redstone Pulse'],
    'mechanical_crafter_connect': ['Connecting Inventories of Crafters',
                                   'Items can be inserted to Crafters automatically',
                                   'Using the Wrench at their backs, Mechanical Crafter inputs can be combined',
                                   'All connected Crafters can now be accessed by the same input location'],
    'mechanical_crafter_covers': ['Covering slots of Mechanical Crafters',
                                  'Some recipes will require additional Crafters to bridge gaps in the path',
                                  'Using Slot Covers, Crafters can be set to act as an Empty Slot in the arrangement',
                                  'Shared Inputs created with the Wrench at the back can also reach across covered '
                                  'Crafters'],
    'mechanical_arm': ['Setting up Mechanical Arms',
                       'Mechanical Arms have to be assigned their in- and outputs before they are placed',
                       'Right-Click inventories while holding the Arm to assign them as Targets',
                       'Right-Click again to toggle between Input (Blue) and Output (Yellow)',
                       'Left-Click components to remove their Selection',
                       'Once placed, the Mechanical Arm will target the blocks selected previously',
                       'They can have any amount of in- and outputs within their range',
                       'However, not every type of Inventory can be interacted with directly',
                       'Funnels and Depots can help to Bridge that gap'],
    'mechanical_arm_filtering': ['Filtering Outputs of the Mechanical Arm',
                                 'Inputs',
                                 'Outputs',
                                 'Sometimes it is desirable to restrict targets of the Arm by matching a filter',
                                 'Mechanical Arms by themselves do not provide any options for filtering',
                                 'Brass Funnels as Targets do however communicate their own filter to the Arm',
                                 "The Arm is smart enough not to pick up items it couldn't distribute"],
    'mechanical_arm_modes': ['Distribution modes of the Mechanical Arm',
                             'Input',
                             'Outputs',
                             'Whenever an Arm has to choose between multiple valid outputs...',
                             '...it will act according to its setting',
                             'The value panel will allow you to configure it',
                             'Round Robin mode simply cycles through all outputs that are available',
                             'If an output is unable to take more items, it will be skipped',
                             'Forced Round Robin mode will never skip outputs, and instead wait until they are free',
                             'Prefer First prioritizes the outputs selected earliest when configuring this Arm'],
    'mechanical_arm_redstone': ['Controlling Mechanical Arms with Redstone',
                                'When powered by Redstone, Mechanical Arms will not activate',
                                'Before stopping, it will finish any started cycles',
                                'Thus, a negative pulse can be used to trigger exactly one activation cycle'],
    'clutch': ['Controlling rotational force using a Clutch',
               'Clutches will relay rotation in a straight line',
               'When powered by Redstone, it breaks the connection'],
    'gearshift': ['Controlling rotational force using a Gearshift',
                  'Gearshifts will relay rotation in a straight line',
                  'When powered by Redstone, it reverses the transmission'],
    'chain_drive': ['Relaying rotational force with Chain Drives',
                    'Chain Drives relay rotation to each other in a row',
                    'All shafts connected like this will rotate in the same direction',
                    'Any part of the row can be rotated by 90 degrees'],
    'chain_gearshift': ['Controlling rotational speed with Chain Gearshifts',
                        'Unpowered Chain Gearshifts behave exactly like Chain Drives',
                        'When Powered, the speed transmitted to other Chain Drives in the row is doubled',
                        'Whenever the Powered Gearshift is not at the source, its speed will be halved instead',
                        'In both cases, Chain Drives in the row always run at 2x the speed of the Powered Gearshift',
                        'Using analog signals, the ratio can be adjusted more precisely between 1 and 2',
                        '12 RPM'],
    'mechanical_piston': ['Moving Structures using Mechanical Pistons',
                          'Mechanical Pistons can move blocks in front of them',
                          'Speed and direction of movement depend on the Rotational Input',
                          'Sticky Mechanical Pistons can pull the attached blocks back'],
    'piston_pole': ['Piston Extension Poles',
                    'Without attached Poles, a Mechanical Piston cannot move',
                    'The Length of pole added at its back determines the Extension Range'],
    'mechanical_piston_modes': ['Movement Modes of the Mechanical Piston',
                                'Whenever Pistons stop moving, the moved structure reverts to blocks',
                                'It can be configured never to revert to solid blocks, or only at the location it '
                                'started at'],
    'rope_pulley': ['Moving Structures using Rope Pulleys',
                    'Rope Pulleys can move blocks vertically when given Rotational Force',
                    'Direction and Speed of movement depend on the Rotational Input'],
    'rope_pulley_modes': ['Movement Modes of the Rope Pulley',
                          'Whenever Pulleys stop moving, the moved structure reverts to blocks',
                          'It can be configured never to revert to solid blocks, or only at the location it started '
                          'at'],
    'rope_pulley_attachment': ['Moving Pulleys as part of a Contraption',
                               'Whenever Pulleys are themselves being moved by a Contraption...',
                               '...its attached structure will be dragged with it',
                               'Mind that pulleys are only movable while stopped'],
    'rope_pulley_multi_rope': ['Synchronised Pulley Movement',
                               'Whenever a pulley assembles a contraption...',
                               '...other pulleys on the same layer will connect to the structure',
                               'They do not require to be powered, the effect is purely cosmetic'],
    'mechanical_bearing': ['Moving Structures using the Mechanical Bearing',
                           'Mechanical Bearings attach to the block in front of them',
                           'Upon receiving Rotational Force, it will assemble it into a Rotating Contraption'],
    'bearing_modes': ['Movement Modes of the Mechanical Bearing',
                      'When Stopped, the Bearing will place the structure at the nearest grid-aligned Angle',
                      'It can be configured never to revert to solid blocks, or only near the angle it started at'],
    'stabilized_bearings': ['Stabilized Contraptions',
                            'Whenever Mechanical Bearings are themselves part of a moving Structure..',
                            '..they will attempt to keep themselves upright',
                            'Once again, the bearing will attach to the block in front of it',
                            'As a result, the entire sub-Contraption will stay upright'],
    'gantry_shaft': ['Using Gantry Shafts',
                     'Gantry Shafts form the basis of a gantry setup. Attached Carriages will move along them.',
                     'Gantry setups can move attached Blocks.'],
    'gantry_carriage': ['Using Gantry Carriages',
                        'Gantry Carriages can mount to and slide along a Gantry Shaft.',
                        'Gantry setups can move attached Blocks.'],
    'gantry_redstone': ['Gantry Power Propagation',
                        'Redstone-powered gantry shafts stop moving their carriages',
                        "Instead, its rotational force is relayed to the carriages' output shaft"],
    'gantry_direction': ['Gantry Movement Direction',
                         'Gantry Shafts can have opposite orientations',
                         "The movement direction of carriages depend on their shafts' orientation",
                         '...as well as the rotation direction of the shaft',
                         'Same rules apply for the propagated rotation'],
    'gantry_cascaded': ['Cascaded Gantries',
                        'Gantry shafts attach to a carriage without the need of super glue',
                        'Same applies for carriages on moved Gantry Shafts',
                        'Thus, a gantry system can be cascaded to cover multiple axes of movement'],
}
CREATE_PONDER_TEXT['steam_engine'] = [
    'Setting up Steam Engines',
    'Steam Engines can be placed on a Fluid Tank of their own metal',
    'Clicking the engine with a Shaft creates the Kinetic Output',
    'With sufficient Heat, Water and Boiler space...',
    '...they will generate Rotational Force',
    'The minimal setup requires 4 Fluid Tanks',
    'With the help of Blaze Burners, the power output can be increased',
    'Higher power levels require more Water, Size and Heat',
    'The boiler\'s current power level can be inspected with Engineer\'s Goggles',
    'With each added power level, an additional Engine can output at full capacity',
    'Lvl 4',
    '4 Engines',
    'Lvl 8',
    '8 Engines']
CREATE_PONDER_SHARED = {
    'behaviour_modify_value_panel': 'This behaviour can be modified using the value panel',
    'movement_anchors': 'With the help of Super Glue, larger structures can be moved.',
    'rpm16': '16 RPM',
    'rpm16_source': 'Source: 16 RPM',
    'rpm32': '32 RPM',
    'rpm8': '8 RPM',
    'storage_on_contraption': 'Inventories attached to the Contraption will pick up their drops automatically',
}


def create_ponder_lang():
    lang = {}
    for scene_id, (header, *texts) in CREATE_PONDER_TEXT.items():
        lang[f'esoterra_core.ponder.{scene_id}.header'] = header
        for i, text in enumerate(texts, 1):
            lang[f'esoterra_core.ponder.{scene_id}.text_{i}'] = text
    for key, text in CREATE_PONDER_SHARED.items():
        lang[f'esoterra_core.ponder.shared.{key}'] = text
    return lang


def ponder_lang():
    """Pulls scene titles and texts out of the scene classes, in order, into ponder lang keys."""
    lang = {}
    ponder_dir = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'mcremix', 'ponder')
    for fn in sorted(os.listdir(ponder_dir)):
        if not fn.endswith('Scenes.java'):
            continue
        src = open(os.path.join(ponder_dir, fn)).read()
        for method in re.split(r'\n\tpublic static void ', src)[1:]:
            m = re.search(r'scene\.title\("([^"]+)",\s*"([^"]+)"\)', method)
            if not m:
                continue
            scene_id = m.group(1)
            lang[f'esoterra_core.ponder.{scene_id}.header'] = m.group(2)
            texts = re.findall(r'\.text\("((?:[^"\\]|\\.)*)"\)', method)
            for i, text in enumerate(texts, 1):
                lang[f'esoterra_core.ponder.{scene_id}.text_{i}'] = text
    return lang


def gen_lang():
    lang = {
        'itemGroup.esoterra_core.main': 'Esoterra: Core',
        # the kiln is the Furnace in game (vanilla's furnace is renamed in its own namespace, below)
        'block.esoterra_core.kiln': 'Furnace',
        'block.esoterra_core.kiln.tooltip.summary': 'Fires, smelts and bakes without a menu. Load the _upper chamber_ with things to fire and the _low firebox_ with fuel and _light_ it, or put it on a _heat source_. _Sneak_ to take things back out, the fuel last.',
        'block.esoterra_core.kiln.tooltip.condition1': 'Heat',
        # its own fire goes no hotter than Hot since 0.112.0 (Taran's first card for the beehive oven)
        'block.esoterra_core.kiln.tooltip.behaviour1': 'Wood burns _Warm_; charcoal, coal and coke _Hot_, as hot as a Furnace\'s own fire goes, fanned or not: _Searing_ work takes a _Beehive Oven_. Heat from below counts too, as hot as it is, and needs no lighting.',
        'block.esoterra_core.kiln.tooltip.condition2': 'Lighting',
        'block.esoterra_core.kiln.tooltip.behaviour2': 'Rub a _stick_ on it, holding use, till it catches; or use _flint and steel_ or a _fire charge_ on it, or fit a _spark plug_. Once lit it burns its fuel whether or not it has work, and goes out when the fuel is gone. A _shovel_ puts it out and leaves the fuel in.',
        'block.esoterra_core.kiln.tooltip.condition3': 'Under a boiler or basin',
        'block.esoterra_core.kiln.tooltip.behaviour3': 'Its own fire only keeps a _steam boiler_ simmering and a basin _warm_; a _Blaze Burner_ under it heats them through it as it would. Boiling and _heated_ mixing and compacting take a _Beehive Oven_.',
        'block.esoterra_core.kiln.tooltip.condition4': 'Coking coal, charring logs',
        'block.esoterra_core.kiln.tooltip.behaviour4': 'Coal gives off _coal tar_ as it cokes, logs _wood spirit_ as they char, and limestone _carbon dioxide_ as it burns to lime. Draw it off with a _pump_ and pipe, or a _bucket_ (the gas only by pipe); once a bucket\'s worth waits in the Furnace, the rest goes up the chimney, the tar and spirit _burning off_. Carbon dioxide waiting in it goes up the chimney when tar or spirit comes.',
        'block.esoterra_core.bellows': 'Bellows',
        'block.esoterra_core.bellows.tooltip.summary': 'Blows air into the block its _nozzle_ faces while its shaft turns. Feeds fires _one heat level hotter_: a Furnace\'s up to _Hot_, a _Beehive Oven\'s_ up to _Searing_.',
        'block.esoterra_core.bellows.tooltip.condition1': 'Facing a furnace, or a fire with a furnace on it',
        'block.esoterra_core.bellows.tooltip.behaviour1': 'The fire burns _one level hotter_, as hot as it can go, and its fuel _twice as fast_. Air reaches a Beehive Oven\'s fire through its _footing_, and warms its brickwork twice as fast. It cannot light a furnace with no fire.',
        'block.esoterra_core.bellows.tooltip.condition2': 'Facing a lit campfire',
        'block.esoterra_core.bellows.tooltip.behaviour2': 'Food on it cooks _twice as fast_.',
        'block.esoterra_core.stone_anvil': 'Stone Anvil',
        'block.esoterra_core.chipped_stone_anvil': 'Chipped Stone Anvil',
        'block.esoterra_core.damaged_stone_anvil': 'Damaged Stone Anvil',
        'item.esoterra_core.stone_drill_bits': 'Stone Drill Bits',
        'item.esoterra_core.stone_drill_bits.tooltip.summary': 'Cut what a _stone pickaxe_ can, a little _slower_ than iron bits, for _half the stress_.',
        'item.esoterra_core.iron_drill_bits': 'Iron Drill Bits',
        'item.esoterra_core.iron_drill_bits.tooltip.summary': 'The bits every _Mechanical Drill_ comes with. Cut what an _iron pickaxe_ can.',
        'item.esoterra_core.golden_drill_bits': 'Golden Drill Bits',
        'item.esoterra_core.golden_drill_bits.tooltip.summary': 'Cut _twice as fast_ as iron bits for _half the stress_, but only what a _golden pickaxe_ can: no iron, copper or lapis ore.',
        'item.esoterra_core.diamond_drill_bits': 'Diamond Drill Bits',
        'item.esoterra_core.diamond_drill_bits.tooltip.summary': 'The only bits that cut _obsidian_ and _ancient debris_. A little faster than iron bits, for _twice the stress_.',
        'item.esoterra_core.stone_saw_blade': 'Stone Saw Blade',
        'item.esoterra_core.stone_saw_blade.tooltip.summary': 'Cuts wood and _stone_ a little _slower_ than an iron blade, for _half the stress_.',
        'item.esoterra_core.iron_saw_blade': 'Iron Saw Blade',
        'item.esoterra_core.iron_saw_blade.tooltip.summary': 'The blade every _Mechanical Saw_ comes with. Cuts wood and stone.',
        'item.esoterra_core.golden_saw_blade': 'Golden Saw Blade',
        'item.esoterra_core.golden_saw_blade.tooltip.summary': 'Cuts wood _twice as fast_ as an iron blade for _half the stress_, but gold is _too soft for stone_ or _silicon_: they skate across it uncut.',
        'item.esoterra_core.diamond_saw_blade': 'Diamond Saw Blade',
        'item.esoterra_core.diamond_saw_blade.tooltip.summary': 'Cuts wood and stone _a third faster_ than an iron blade, for _twice the stress_.',
        'item.esoterra_core.coal_coke': 'Coal Coke',
        'item.esoterra_core.coal_coke.tooltip.summary': 'Coal baked Hot in a Furnace or Beehive Oven. Burns twice as long as coal, and _Searing_ in a _Beehive Oven_, hot enough for iron; a Furnace\'s own fire goes no hotter than _Hot_.',
        'item.esoterra_core.iron_bloom': 'Iron Bloom',
        'item.esoterra_core.iron_bloom.tooltip.summary': 'Spongy iron full of slag. Strike it on an _anvil_ (a _Stone Anvil_ will do) or put it under a _Mechanical Press_.',
        'item.esoterra_core.iron_bloom.worked': 'Worked %s / %s',
        'item.esoterra_core.slag': 'Slag',
        'item.esoterra_core.slag.tooltip.summary': 'Bloomery waste. Works as _fertiliser_ like bone meal, and washing it in front of an _Encased Fan_ recovers _iron nuggets_.',
        'item.esoterra_core.blister_steel': 'Blister Steel',
        'item.esoterra_core.blister_steel.tooltip.summary': 'Iron that has soaked up carbon from _coal coke_, its skin _blistered_ and brittle. Only a _Mechanical Press_ can beat it into a _steel ingot_.',
        'item.esoterra_core.steel_ingot': 'Steel Ingot',
        'item.esoterra_core.steel_ingot.tooltip.summary': 'Iron hardened with carbon. Its supports turn up to _512 RPM_, and its shafts and cogs take _any load_.',
        'item.esoterra_core.steel_nugget': 'Steel Nugget',
        'item.esoterra_core.steel_sheet': 'Steel Sheet',
        'block.esoterra_core.iron_casing': 'Iron Casing',
        'block.esoterra_core.iron_casing.tooltip.summary': 'Made like Create\'s casings: apply an _iron sheet_ to a stripped log. Iron gearboxes, clutches, gearshifts, chain drives, encased shafts and cogs and iron machines are built on it. Never rusts.',
        'block.esoterra_core.steel_casing': 'Steel Casing',
        'block.esoterra_core.steel_casing.tooltip.summary': 'Made like Create\'s casings: apply a _steel sheet_ to a stripped log. Steel gearboxes, clutches, gearshifts and chain drives are built on it.',
        'item.esoterra_core.bakelite': 'Bakelite',
        'item.esoterra_core.bakelite.tooltip.summary': 'The first plastic: _coal tar_ set hard with _wood spirit_ by a _press_ over a _heated_ basin.',
        'item.esoterra_core.bauxite': 'Bauxite',
        'item.esoterra_core.bauxite.tooltip.summary': "Aluminium's ore. _Washing red sand_ with a fan turns some up beside the gold.",
        'item.esoterra_core.aluminium_hydroxide': 'Aluminium Hydroxide',
        'item.esoterra_core.aluminium_hydroxide.tooltip.summary': 'Settles out of _bauxite liquor_ as it cools. _Fire_ it at _Searing_ into _alumina_.',
        'item.esoterra_core.alumina': 'Alumina',
        'item.esoterra_core.alumina.tooltip.summary': 'The white powder _electrolysis_ turns into _aluminium_.',
        'entity.esoterra_core.chlorine_cloud': 'Chlorine Cloud',
        'entity.esoterra_core.ethylene_cloud': 'Ethylene Cloud',
        'entity.esoterra_core.vinyl_chloride_haze': 'Vinyl Chloride Haze',
        'entity.esoterra_core.hydrogen_chloride_mist': 'Hydrogen Chloride Mist',
        'death.attack.esoterra_core.chlorine': '%1$s choked on chlorine',
        'death.attack.esoterra_core.chlorine.player': '%1$s choked on chlorine while fighting %2$s',
        'item.esoterra_core.aluminium_ingot': 'Aluminium Ingot',
        'item.esoterra_core.aluminium_ingot.tooltip.summary': 'Light and soft. Its supports turn up to _512 RPM_ with _no drag_ and nothing of it _weathers_, but its shafts and cogs take only _light loads_, and it _melts_ beside anything _Hot_.',
        'item.esoterra_core.aluminium_nugget': 'Aluminium Nugget',
        'item.esoterra_core.aluminium_sheet': 'Aluminium Sheet',
        'block.esoterra_core.aluminium_casing': 'Aluminium Casing',
        'block.esoterra_core.aluminium_casing.tooltip.summary': 'Crafted from an _aluminium sheet_, a stripped log and _polyethylene_, since every aluminium support needs polyethylene. Aluminium gearboxes, clutches, gearshifts and chain drives are built on it.',
        'item.esoterra_core.cementation_pack': 'Cementation Pack',
        'item.esoterra_core.cementation_pack.tooltip.summary': 'Iron ingots packed in _coal coke_ and sealed in clay, the way steel was made in cementation chests. Fired at _Searing_ heat, the iron soaks up carbon and comes out as four _blister steel_.',
        'esoterra_core.heat.cold': 'Cold',
        'esoterra_core.heat.warm': 'Warm',
        'esoterra_core.heat.hot': 'Hot',
        'esoterra_core.heat.searing': 'Searing',
        'esoterra_core.heat.blazing': 'Blazing',
        'esoterra_core.goggles.heat': 'Heat: ',
        'esoterra_core.goggles.fuel': 'Fuel: %ss left (%s)',
        'esoterra_core.goggles.needs_heat': 'needs %s',
        'esoterra_core.goggles.tray_full': 'output full',
        'esoterra_core.goggles.byproduct': '%s: %s / %s mB',
        'esoterra_core.goggles.burning_off': 'Full: what it gives off is burning away',
        'esoterra_core.goggles.burning_off.hint': 'Draw it off with a pump and pipe, or a bucket',
        'esoterra_core.goggles.cannot_fire': 'cannot be fired',
        'esoterra_core.goggles.kiln_bellows': 'Fanned by bellows: one level hotter',
        'esoterra_core.goggles.boiler.none': 'Too cold to heat the boiler above',
        'esoterra_core.goggles.boiler.passive': 'Keeps the boiler above simmering, as a campfire would',
        'esoterra_core.goggles.boiler.kindled': 'Boils the boiler above like a fed Blaze Burner',
        'esoterra_core.goggles.boiler.superheated': 'Boils the boiler above like a superheated Blaze Burner',
        # what would boil it, by what it stands on (0.112.0): a Steel Furnace, a Furnace, or a Beehive Oven (gen_oven)
        'esoterra_core.goggles.boiler.hint': 'A Searing fire would boil it: pump its fuel in faster, or one that burns hotter',
        'esoterra_core.goggles.boiler.hint_furnace': 'A Furnace\'s own fire goes no hotter than Hot: a Beehive Oven would boil it, or a fed Blaze Burner under this Furnace',
        'esoterra_core.goggles.basin.none': 'Too cold to heat the basin above',
        'esoterra_core.goggles.basin.warm': 'Only warms the basin above, as a campfire would: not enough for heated recipes',
        'esoterra_core.goggles.basin.heated': 'Heats the basin above like a fed Blaze Burner',
        'esoterra_core.goggles.basin.superheated': 'Heats the basin above like a superheated Blaze Burner',
        'esoterra_core.goggles.basin.hint': 'A Searing fire would heat it: pump its fuel in faster, or one that burns hotter',
        'esoterra_core.goggles.basin.hint_furnace': 'A Furnace\'s own fire goes no hotter than Hot: a Beehive Oven would heat it, or a fed Blaze Burner under this Furnace',
        'esoterra_core.goggles.bellows.fanning': 'Fanning the furnace: one level hotter',
        'esoterra_core.goggles.bellows.no_fire': 'No fire to fan',
        'esoterra_core.goggles.bellows.max_heat': 'The furnace cannot burn any hotter',
        'esoterra_core.goggles.bellows.campfire': 'The campfire cooks twice as fast',
        'esoterra_core.goggles.bellows.nothing_above': 'No furnace above this fire to heat',
        'esoterra_core.goggles.bellows.nothing': 'Nothing to blow into',
        'esoterra_core.goggles.bellows.still': 'Not turning',
        'esoterra_core.goggles.material.wooden': 'Wooden',
        'esoterra_core.goggles.material.andesite': 'Andesite',
        'esoterra_core.goggles.material.brass': 'Brass',
        'esoterra_core.goggles.material.copper': 'Copper',
        'esoterra_core.goggles.material.iron': 'Iron',
        'esoterra_core.goggles.material.steel': 'Steel',
        'esoterra_core.goggles.material.aluminium': 'Aluminium',
        'esoterra_core.goggles.material.titanium': 'Titanium',
        'esoterra_core.goggles.max_speed': 'Stability: up to %s RPM',
        'esoterra_core.goggles.no_top_speed': 'Turns as fast as the supports holding it allow',
        'esoterra_core.goggles.max_load': 'Strength: up to %s su',
        'esoterra_core.goggles.max_load_unlimited': 'Strength: takes any load',
        'esoterra_core.goggles.friction_point': 'Support',
        'esoterra_core.goggles.bracket': 'Support: %s bracket',
        'esoterra_core.goggles.bracket_weathering': 'Bracket: %s',
        'esoterra_core.goggles.held.1': 'Held by the support beside it',
        'esoterra_core.goggles.held': 'Held by a support %s blocks along',
        'esoterra_core.goggles.held.speed_controller': 'Held by the speed controller below',
        'esoterra_core.goggles.span.1': 'Reaches 1 block from a support',
        'esoterra_core.goggles.span': 'Reaches %s blocks from a support',
        'esoterra_core.goggles.wobbling': 'Overloaded: wobbling loose!',
        'esoterra_core.goggles.grinding': 'Too fast: grinding itself apart!',
        'esoterra_core.goggles.grinding.bracket': 'Too fast: its bracket is grinding itself apart!',
        'esoterra_core.goggles.grinding.casing': 'Too fast: its casing is grinding itself apart!',
        'esoterra_core.goggles.casing': 'Support: %s casing',
        'esoterra_core.goggles.inside': 'Holds: %s',
        'esoterra_core.goggles.temperature': 'Temperature: %s °C (melts at %s °C)',
        'esoterra_core.goggles.patina.unaffected': 'Bright',
        'esoterra_core.goggles.patina.exposed': 'Tarnished',
        'esoterra_core.goggles.patina.weathered': 'Weathered',
        'esoterra_core.goggles.patina.oxidized': 'Oxidized',
        'esoterra_core.goggles.rust.unaffected': 'Clean',
        'esoterra_core.goggles.rust.exposed': 'Spotted with rust',
        'esoterra_core.goggles.rust.weathered': 'Rusty',
        'esoterra_core.goggles.rust.oxidized': 'Rusted through',
        'esoterra_core.goggles.friction': 'Friction: %s su per RPM',
        'esoterra_core.goggles.waxed': 'Waxed',
        'esoterra_core.goggles.chain_gearshift': 'The rest of its row turns %s\u00d7 as fast',
        'esoterra_core.drill_bits.stone': 'Stone bits: cut like a stone pickaxe',
        'esoterra_core.drill_bits.iron': 'Iron bits: cut like an iron pickaxe',
        'esoterra_core.drill_bits.gold': 'Gold bits: cut like a golden pickaxe',
        'esoterra_core.drill_bits.diamond': 'Diamond bits: cut like a diamond pickaxe',
        'esoterra_core.drill_bits.speed.stone': 'at two thirds the speed of iron',
        'esoterra_core.drill_bits.speed.iron': 'at the usual speed',
        'esoterra_core.drill_bits.speed.gold': 'twice as fast as iron',
        'esoterra_core.drill_bits.speed.diamond': 'a third faster than iron',
        'esoterra_core.drill_bits.material.stone': 'stone',
        'esoterra_core.drill_bits.material.iron': 'iron',
        'esoterra_core.drill_bits.material.gold': 'gold',
        'esoterra_core.drill_bits.material.diamond': 'diamond',
        'esoterra_core.drill_bits.list.1': '%s bits',
        'esoterra_core.drill_bits.list.2': '%s or %s bits',
        'esoterra_core.drill_bits.list.3': '%s, %s or %s bits',
        'esoterra_core.drill_bits.list.4': '%s, %s, %s or %s bits',
        'esoterra_core.goggles.drill_bits.speed': 'Cuts %s',
        'esoterra_core.tooltip.drill.too_hard': 'Too hard for %s bits',
        'esoterra_core.tooltip.drill.needs': '%s needs %s',
        'esoterra_core.tooltip.drill.none_cut': 'No drill bits cut %s',
        # a shaft or cog's Strength, the load it carries, and a support's Stability, its top speed (Taran, 0.27.0)
        'esoterra_core.tooltip.strength': 'Strength:',
        'esoterra_core.tooltip.strength.flimsy': 'Flimsy',
        'esoterra_core.tooltip.strength.delicate': 'Delicate',
        'esoterra_core.tooltip.strength.light_duty': 'Light-duty',
        'esoterra_core.tooltip.strength.sturdy': 'Sturdy',
        'esoterra_core.tooltip.strength.unbreakable': 'Unbreakable',
        'esoterra_core.tooltip.stability': 'Stability:',
        'esoterra_core.tooltip.stability.wobbly': 'Wobbly',
        'esoterra_core.tooltip.stability.shaky': 'Shaky',
        'esoterra_core.tooltip.stability.steady': 'Steady',
        'esoterra_core.tooltip.stability.stable': 'Stable',
        'esoterra_core.tooltip.stability.very_stable': 'Very Stable',
        'esoterra_core.tooltip.stability.rock_solid': 'Rock-solid',
        'esoterra_core.saw_blade.stone': 'Stone blade: cuts wood and stone',
        'esoterra_core.saw_blade.iron': 'Iron blade: cuts wood and stone',
        'esoterra_core.saw_blade.gold': 'Gold blade: cuts wood, too soft for stone and silicon',
        'esoterra_core.saw_blade.diamond': 'Diamond blade: cuts wood and stone',
        'esoterra_core.jei.kiln': 'Furnace',
        # its pages for a beehive oven too since 0.112.0 (gen_oven)
        'esoterra_core.jei.kiln_heat': 'Furnace and Oven Heat',
        'esoterra_core.jei.bloom_striking': 'Striking Blooms',
        'esoterra_core.jei.heat_and_time': '%s \u00b7 %ss',
        'esoterra_core.jei.time': '%ss a batch',
        'esoterra_core.jei.bonus': '%s: twice as many',
        'esoterra_core.jei.bonus.short': '%s: \u00d72',
        'esoterra_core.jei.bonus.note': 'At %s or hotter, twice as many come out',
        'esoterra_core.jei.byproduct': 'Given off as each one fires. Draw it off the Furnace with a pipe or a bucket; once a bucket\'s worth waits there, the rest burns off.',
        'esoterra_core.jei.hotter_is_faster': 'Each heat level above this halves the time',
        'esoterra_core.jei.big_crucible': 'A big crucible works nine times as fast',
        'esoterra_core.jei.melting': 'Melting',
        'esoterra_core.jei.alloying': 'Alloying',
        'esoterra_core.jei.casting': 'Casting',
        'esoterra_core.jei.casting.sets': 'Sets in %ss',
        'esoterra_core.jei.casting.how': 'Tip a Crucible to pour over a Sand Mold, set down in front of it or on a depot or belt. Full, the mold sets, then the casting breaks out and the sand falls away',
        'esoterra_core.jei.settling': 'Settling',
        'esoterra_core.jei.settling.time': 'Left to stand %ss',
        'esoterra_core.jei.settling.basin': 'In a basin with no heat under it and no mixer or press over it, or in a vat',
        'esoterra_core.jei.settling.vat': 'A vat settles a batch for each bucket it holds, up to 16 at once',
        'esoterra_core.jei.electrolysis': 'Electrolysis',
        'esoterra_core.jei.electrolysis.charge': '%s C: %ss at %s A',
        'esoterra_core.jei.electrolysis.charge.note': 'Charge is amps times seconds: the more current through the Electrolyser, the faster it splits',
        'esoterra_core.jei.electrolysis.anode': 'Its anode burns away with the power through it, whatever it splits',
        'esoterra_core.jei.electrolysis.gas': 'A gas: it escapes from a basin, and only a vat keeps it',
        'esoterra_core.jei.fuel': 'Fuel',
        'esoterra_core.jei.fuel.lit': 'Burns once the Furnace is lit: a stick rubbed on it, flint and steel, a fire charge or a spark plug',
        'esoterra_core.jei.below': 'Below',
        'esoterra_core.jei.fanned': 'Fanned',
        'esoterra_core.jei.fanned.note': 'A Bellows fanning a %s fire',
        'esoterra_core.jei.below.lava': 'Lava under it',
        'esoterra_core.jei.below.fire': 'Fire under it',
        'esoterra_core.jei.below.soul_fire': 'Soul fire under it (light soul soil or soul sand)',
        'esoterra_core.jei.below.furnace': 'A Furnace burning %s or hotter under it',
        'esoterra_core.jei.below.hungry_burner': 'A blaze burner with nothing to burn',
        'esoterra_core.jei.below.fed_burner': 'A blaze burner fed with fuel',
        'esoterra_core.jei.below.superheated_burner': 'A blaze burner superheated with a Blaze Cake',
        'esoterra_core.jei.below.electric': 'At %s\u00b0C or hotter',
        'esoterra_core.jei.strikes': '%s strikes on an anvil',
        'esoterra_core.jei.info.slag': 'Use it on crops and saplings like bone meal. Washing it in front of an Encased Fan recovers iron nuggets.',
        'esoterra_core.jei.info.fire_by_friction': 'Campfires go down unlit. Hold use with a stick on one, or on a Furnace with fuel in it, and after a few seconds of rubbing it catches, using up the stick. Flint and steel does it in one strike.',
        'esoterra_core.ponder.ui.pause': 'Pause',
        'esoterra_core.ponder.ui.play': 'Play',
        'esoterra_core.ponder.tag.heat': 'Heat',
        'esoterra_core.ponder.tag.heat.description': 'Furnaces, the Beehive Oven, bellows, crucibles, heat sinks, fuels and heat '
                                                     'sources',
        'esoterra_core.ponder.tag.kinetic_materials': 'Kinetic Materials',
        'esoterra_core.ponder.tag.kinetic_materials.description': 'Shafts, cogs, gearboxes, clutches, gearshifts, chain drives and brackets made of wood, andesite, brass, copper, iron, steel, aluminium and titanium, and the supports that hold them',
    }
    part_names = {'shaft': 'Shaft', 'cogwheel': 'Cogwheel', 'large_cogwheel': 'Large Cogwheel', 'gearbox': 'Gearbox',
                  'clutch': 'Clutch', 'gearshift': 'Gearshift', 'chain_drive': 'Chain Drive',
                  'chain_gearshift': 'Chain Gearshift', 'bracket': 'Bracket'}
    switched = {'clutch': "_Disconnects_ the far side, like Create's Clutch.",
                'gearshift': "_Reverses_ the far side, like Create's Gearshift.",
                'chain_gearshift': "The rest of its row turns _up to twice as fast_, by signal strength, like Create's "
                                   "Adjustable Chain Gearshift. Its own shaft keeps its speed."}
    # since 0.27.0 (Taran) a shaft or cog has a Strength, the load it carries, and turns as fast as its supports allow;
    # a support has a Stability, its top speed, and takes any load
    part_summaries = {
        'wooden': ('Cheap and weak: it carries the least, _2048 su_, so wood is the first thing to _give way_ when a '
                   'network is overloaded.'),
        'brass': ('Fine and delicate, like clockwork: it carries only _3072 su_, kept low because brass has some '
                  'powerful devices. _Never tarnishes_.'),
        'copper': 'Light-duty: it carries _4096 su_. It _oxidizes_ like copper blocks. Wax with honeycomb.',
        'iron': 'Takes _any load_, but _rusts_ where it gets wet. Wax with honeycomb.',
        'steel': ('Takes _any load_ and reaches far from a support. Where it gets wet it gets _spotted with rust_, but '
                  'never worse. Wax with honeycomb.'),
        'aluminium': ('Light-duty (_8192 su_), but it _never weathers_ and reaches far from a support. _Melts_ beside '
                      'anything _Hot_: lava, fire, a lit Furnace, a Blaze Burner or molten metal.'),
        'titanium': 'Takes _any load_, reaches far from a support and _never weathers_.',
    }
    support_summaries = {
        'wooden': 'Cheap and slow: it turns at _64 RPM_ at most, the slowest support.',
        'brass': ('Fine and delicate, like clockwork: _96 RPM_ at most, kept low because brass has some powerful '
                  'devices. _Never tarnishes_.'),
        'copper': 'Fast: up to _256 RPM_. It _oxidizes_, adding friction. Wax with honeycomb.',
        'iron': ('Fast: up to _256 RPM_, but a little heavy to turn, and it _rusts_ where it gets wet, adding '
                 'friction. Wax with honeycomb.'),
        'steel': ('Faster: up to _512 RPM_, but the _heaviest_ to turn. Where it gets wet it gets _spotted with rust_, '
                  'never worse, adding a little friction. Wax with honeycomb.'),
        'aluminium': ('Fast (_512 RPM_) with _no drag_, and _never weathers_. _Melts_ beside anything _Hot_: lava, '
                      'fire, a lit Furnace, a Blaze Burner or molten metal.'),
        'titanium': ('The fastest of all (_2048 RPM_), with _no drag_, and it _never weathers_. It needs _twice the '
                     'cooling_ aluminium does, keeps the _temper colour_ heat gives it, and _burns_ past _1000 °C_.'),
    }
    holders = 'a gearbox, clutch, gearshift, chain drive, machine, casing or bolted bracket'
    for name, material, part, stage, waxed, tex in VARIANTS:
        lang[f'block.esoterra_core.{name}'] = tinted_title(name.replace('_' + part, '')) + ' ' + part_names[part]
        lang[f'block.esoterra_core.{name}.tooltip.summary'] = (
            (part_summaries if part in BARE else support_summaries)[material]
            + (' Cut from a stem, it _does not burn_.' if tex in FIREPROOF_WOODS else ''))
        if part in BARE:
            span = SPANS[material]
            lang[f'block.esoterra_core.{name}.tooltip.condition1'] = 'Needs holding'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour1'] = (
                f'Goes only within _{span} block{"s" if span > 1 else ""}_ of a _support_ along its axis '
                f'({holders}), counting through the shafts and cogs between, and _drops off_ when that goes. It turns '
                'as fast as its supports allow. Place it into a _bracket_ standing on its own, or hold one in your '
                'offhand to fit it as you place it.')
            lang[f'block.esoterra_core.{name}.tooltip.condition2'] = 'When encased'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour2'] = (
                'Use a _casing_ of any material on it: the casing is a _support_ that sets its _top speed_, whatever '
                'the part is made of, and keeps it out of the weather. A _wrench_ while sneaking takes the casing off '
                'again.')
        if part == 'bracket':
            lang[f'block.esoterra_core.{name}.tooltip.condition1'] = 'Used on a shaft or cog'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour1'] = (
                'Bolts to the _solid block_ beside the part and makes it a _support_: it holds itself up, other '
                'shafts and cogs can reach out from it, and it turns as fast as the _bracket_ allows, whatever the '
                'part is made of. It falls off if that block goes. Hold it in your _offhand_ to fit it as you place a '
                'part.')
            lang[f'block.esoterra_core.{name}.tooltip.condition2'] = 'Placed on its own'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour2'] = (
                'Goes down against a _solid face_, and a shaft or cog placed into it lies along it and is held by it. '
                'A _wrench_ turns it to take a shaft the other way.')
        if part == 'gearbox':
            lang[f'block.esoterra_core.{name}.tooltip.condition1'] = 'When placed'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour1'] = (
                'Stands upright, or _lies on its side_ to meet a shaft above or below it. _Sneak_ to lay it down anywhere.')
        if part == 'chain_drive':
            lang[f'block.esoterra_core.{name}.tooltip.condition1'] = 'In a row'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour1'] = (
                "_Relays rotation_ to the chain drives beside it, of any material, like Create's Encased Chain Drive.")
        if part in switched:
            lang[f'block.esoterra_core.{name}.tooltip.condition1'] = 'When powered by redstone'
            lang[f'block.esoterra_core.{name}.tooltip.behaviour1'] = switched[part]
    for name in STONE_ANVILS:
        lang[f'block.esoterra_core.{name}.tooltip.summary'] = (
            'A rough anvil for beating out _iron blooms_ before you have iron. No menu. _Cracks_ as you work it, '
            'and crumbles to _cobblestone_ after about _fifteen_ blooms.')
    for material in FITTINGS:
        lang[f'item.esoterra_core.{bits_name(material)}.tooltip.condition1'] = 'When used on a Mechanical Drill'
        lang[f'item.esoterra_core.{bits_name(material)}.tooltip.behaviour1'] = (
            'Fits them to it, and its old bits _pop out_. A _Deployer_ holding them fits them too. A broken drill '
            '_keeps_ its bits.')
        lang[f'item.esoterra_core.{blade_name(material)}.tooltip.condition1'] = 'When used on a Mechanical Saw'
        lang[f'item.esoterra_core.{blade_name(material)}.tooltip.behaviour1'] = (
            'Fits it to the saw, and its old blade _pops out_. A _Deployer_ holding it fits it too. A broken saw '
            '_keeps_ its blade.')
    lang.update(ponder_lang())
    lang.update(create_ponder_lang())
    lang.update(fluid_lang())
    lang.update(steam_engine_lang())
    lang.update(electric_pump_lang())
    lang.update(heat_sink_lang())
    lang.update(chemical_lang())
    lang.update(red_mud_lang())
    lang.update(electrolysis_lang())
    lang.update(encased_lang())
    lang.update(plastics_lang())
    lang.update(vat_mixer_lang())
    lang.update(spark_plug_lang())
    lang.update(pressurizer_lang())
    lang.update(machine_lang())
    lang.update(mover_lang())
    lang.update(cooling_lang())
    lang.update(titanium_lang())
    lang.update(titanium_plating_lang())
    lang.update(titanium_block_lang())
    lang.update(titanium_chain_lang())
    lang.update(lab_lang())
    write_json(asset('lang', 'en_us.json'), lang)
    # Vanilla's furnace no longer works, so it is the Cold Furnace. This has to go in the minecraft namespace's file:
    # the game reads each namespace's lang files in turn, in no fixed order, so a vanilla key in ours could lose to
    # vanilla's own, while within one namespace mod files are read after vanilla's and win.
    write_json(os.path.join(RES, 'assets', 'minecraft', 'lang', 'en_us.json'), {'block.minecraft.furnace': 'Cold Furnace'})


# ------------------------------------------------------------------------------------------------ data

def loot_self(name):
    return {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'esoterra_core:{name}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
    }


def tag(values, required=True):
    return {'replace': False, 'values': values if required else [{'id': v, 'required': False} for v in values]}


def gen_data():
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'kiln.json'), loot_self('kiln'))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'steel_furnace.json'), loot_self('steel_furnace'))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'bellows.json'), loot_self('bellows'))
    for name, *_ in VARIANTS:
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    for name in STONE_ANVILS:
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'iron_casing.json'), loot_self('iron_casing'))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'steel_casing.json'), loot_self('steel_casing'))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'aluminium_casing.json'), loot_self('aluminium_casing'))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'titanium_casing.json'), loot_self('titanium_casing'))
    # every tier of the machines that make things drops itself; a drill or saw keeps its bits or blade (keep_fittings)
    for block in machines():
        name = block.split(':')[1]
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    write_json(data('minecraft', 'tags', 'blocks', 'mineable', 'shovel.json'), tag(['esoterra_core:black_sand']))
    # what a ruined village keeps only some of (0.38.0, ruins): beds, chests, barrels, workstations and cauldrons
    write_json(data('esoterra_core', 'tags', 'blocks', 'ruin_salvage.json'), tag(
        ['#minecraft:beds'] + ['minecraft:' + b for b in (
            'chest', 'trapped_chest', 'barrel', 'crafting_table', 'smithing_table', 'fletching_table',
            'cartography_table', 'loom', 'stonecutter', 'grindstone', 'lectern', 'composter', 'cauldron',
            'water_cauldron', 'lava_cauldron', 'powder_snow_cauldron', 'brewing_stand', 'furnace', 'smoker',
            'blast_furnace')]))
    # as Create's own: Contraption Controls switch drills, saws and deployers, and every machine but the millstone
    # (a pickaxe's) takes either tool
    write_json(data('create', 'tags', 'items', 'contraption_controlled.json'),
               tag(machines('mechanical_saw', 'mechanical_drill', 'deployer')))

    metal_parts = [f'esoterra_core:{v[0]}' for v in VARIANTS if v[1] != 'wooden']
    write_json(data('minecraft', 'tags', 'blocks', 'mineable', 'pickaxe.json'),
               tag(['esoterra_core:kiln', 'esoterra_core:steel_furnace'] + metal_parts + [f'esoterra_core:{n}' for n in STONE_ANVILS]
                   + machines()
                   + ['esoterra_core:iron_casing', 'esoterra_core:steel_casing', 'esoterra_core:aluminium_casing',
                      'esoterra_core:titanium_casing', 'esoterra_core:heat_sink',
                      'esoterra_core:electrolyser', 'esoterra_core:spark_plug', 'esoterra_core:pressurizer', 'esoterra_core:pressurizer_vessel',
                      'esoterra_core:water_cooler',
                      'esoterra_core:radiator', 'esoterra_core:arc_furnace', 'esoterra_core:lab_bench']
                   + ['esoterra_core:red_mud_bricks', 'esoterra_core:red_mud_brick_stairs', 'esoterra_core:red_mud_brick_slab',
                      'esoterra_core:red_mud_brick_wall']
                   + fluid_pickaxe_blocks() + encased_blocks() + vat_mixers_mined_with('pickaxe')
                   + titanium_pickaxe_blocks()))
    wooden_parts = [f'esoterra_core:{v[0]}' for v in VARIANTS if v[1] == 'wooden']
    write_json(data('minecraft', 'tags', 'blocks', 'mineable', 'axe.json'),
               tag(wooden_parts + ['esoterra_core:bellows'] + [m for m in machines() if not m.endswith('_millstone')]
                   + ['esoterra_core:iron_casing', 'esoterra_core:steel_casing', 'esoterra_core:aluminium_casing',
                      'esoterra_core:titanium_casing']
                   + encased_blocks() + vat_mixers_mined_with('axe') + movers()))
    # any wood's shaft does where a recipe wants a wooden one; the block tag is what the quest book's wooden shaft
    # quest looks for (tools/gen_quests.py)
    write_json(data('esoterra_core', 'tags', 'items', 'wooden_shafts.json'),
               tag([f'esoterra_core:{wood}_shaft' for wood in WOODS]))
    write_json(data('esoterra_core', 'tags', 'blocks', 'wooden_shafts.json'),
               tag([f'esoterra_core:{wood}_shaft' for wood in WOODS]))
    # Iron, Steel, Aluminium and Titanium Casing are Create's casings: windows, encasing and the rest look for this tag
    casings = ['esoterra_core:iron_casing', 'esoterra_core:steel_casing', 'esoterra_core:aluminium_casing', 'esoterra_core:titanium_casing']
    write_json(data('create', 'tags', 'blocks', 'casing.json'), tag(casings))
    write_json(data('create', 'tags', 'items', 'casing.json'), tag(casings))
    # a schematicannon places these with what they hold, as it does Create's own
    write_json(data('create', 'tags', 'blocks', 'safe_nbt.json'),
               tag(movers('mechanical_piston', 'sticky_mechanical_piston', 'mechanical_bearing', 'rope_pulley')))
    # steel under the common names, so other mods' recipes take it
    for kind, name in (('ingots', 'steel_ingot'), ('nuggets', 'steel_nugget'), ('plates', 'steel_sheet')):
        write_json(data('forge', 'tags', 'items', kind, 'steel.json'), tag([f'esoterra_core:{name}']))
    # aluminium too, under both spellings: other mods' recipes ask for "aluminum", and this mod's own (the crucible's
    # melting among them) take other mods' aluminum as well
    for kind, name in (('ingots', 'aluminium_ingot'), ('nuggets', 'aluminium_nugget'), ('plates', 'aluminium_sheet')):
        write_json(data('forge', 'tags', 'items', kind, 'aluminum.json'), tag([f'esoterra_core:{name}']))
        write_json(data('forge', 'tags', 'items', kind, 'aluminium.json'),
                   tag([f'esoterra_core:{name}', {'id': f'#forge:{kind}/aluminum', 'required': False}]))
    for kind, name in (('ingots', 'titanium_ingot'), ('nuggets', 'titanium_nugget'), ('plates', 'titanium_sheet')):
        write_json(data('forge', 'tags', 'items', kind, 'titanium.json'), tag([f'esoterra_core:{name}']))

    # heat sources: anything beneath a kiln
    write_json(data('esoterra_core', 'tags', 'blocks', 'heat_sources', 'warm.json'),
               tag(['minecraft:campfire', 'minecraft:magma_block']))
    write_json(data('esoterra_core', 'tags', 'blocks', 'heat_sources', 'hot.json'), tag(['minecraft:fire', 'minecraft:lava']))
    write_json(data('esoterra_core', 'tags', 'blocks', 'heat_sources', 'searing.json'),
               tag(['minecraft:soul_campfire', 'minecraft:soul_fire']))
    write_json(data('esoterra_core', 'tags', 'blocks', 'heat_sources', 'blazing.json'), tag([]))
    # read by temperature instead (HeatSources.fromCelsius); bellows cannot fan these
    write_json(data('esoterra_core', 'tags', 'blocks', 'heat_sources', 'electric.json'),
               tag(['powergrid:basin_heater', 'powergrid:heating_coil'], required=False))

    # what Create's blocks and the fluid parts are made of (KineticMaterials; this mod's parts know their own). Create's
    # shaft, cogs, gearbox, clutch, gearshift, chain drives, andesite casing and metal bracket are the andesite tier; its
    # brass-cased shafts, cogs, speed controller and sequenced gearshift are brass; its pump is copper. Its own machines
    # are the andesite tier of each (MACHINES), the crafter and arm brass, and its crushing wheel, which comes in
    # andesite alone, andesite too, as are its movers, whose wooden ones are wood. The machine tiers and wooden movers
    # know their own material
    andesite = ['create:shaft', 'create:cogwheel', 'create:large_cogwheel', 'create:andesite_encased_shaft',
                'create:andesite_encased_cogwheel', 'create:andesite_encased_large_cogwheel', 'create:gearbox',
                'create:clutch', 'create:gearshift', 'create:encased_chain_drive', 'create:adjustable_chain_gearshift',
                'create:metal_girder_encased_shaft', 'create:metal_bracket']
    andesite += [f'create:{block}' for block in CREATE_MOVERS['blockstates'] if block in MOVER_FRICTION_POINTS]
    brass = ['create:brass_encased_shaft', 'create:brass_encased_cogwheel', 'create:brass_encased_large_cogwheel',
             'create:rotation_speed_controller', 'create:sequenced_gearshift']
    andesite += [f'create:{m}' for m, base in MACHINES.items() if base == 'andesite'] + ['create:crushing_wheel']
    brass += [f'create:{m}' for m, base in MACHINES.items() if base == 'brass']
    pump = lambda m: [f'esoterra_core:{pump_name(m)}']
    materials = {'wooden': ['create:wooden_bracket'], 'andesite': andesite, 'brass': brass + pump('brass'),
                 'copper': ['create:mechanical_pump'], 'iron': pump('iron'),
                 'steel': pump('steel') + ['esoterra_core:pressurizer'], 'aluminium': pump('aluminium'), 'titanium': []}
    for material, blocks in materials.items():
        write_json(data('esoterra_core', 'tags', 'blocks', 'kinetic_material', material + '.json'),
                   tag(blocks, required=False))
    # friction points beyond the machines, gearboxes and the rest FrictionPoints knows: none of this mod's own now the
    # Steel Spring is gone, but packs can add them. And what turns but holds nothing: Create's flywheel and this mod's
    # steel one, and Create's crushing wheel (Taran), which carries any load but turns no faster than andesite's top
    # speed (supports, as players know them since 0.23.0; the tag's old name is kept inside it for packs that used it)
    write_json(data('esoterra_core', 'tags', 'blocks', 'supports.json'),
               tag([{'id': '#esoterra_core:friction_points', 'required': False}]))
    write_json(data('esoterra_core', 'tags', 'blocks', 'friction_points.json'), tag([]))
    holds_nothing = tag(['create:flywheel', 'create:crushing_wheel'], required=False)
    holds_nothing['values'].append('esoterra_core:steel_flywheel')
    write_json(data('esoterra_core', 'tags', 'blocks', 'holds_no_shafts.json'), holds_nothing)
    # what an iron bloom can be struck on (BloomHammering)
    write_json(data('esoterra_core', 'tags', 'blocks', 'bloom_anvils.json'),
               tag(['#minecraft:anvil'] + [f'esoterra_core:{n}' for n in STONE_ANVILS]))
    write_json(data('esoterra_core', 'tags', 'blocks', 'cold_furnaces.json'),
               tag(['minecraft:furnace', 'minecraft:smoker', 'minecraft:blast_furnace']))

    # kiln fuels
    write_json(data('esoterra_core', 'tags', 'items', 'kiln_fuel', 'warm.json'),
               tag(['#minecraft:logs_that_burn', '#minecraft:planks', 'minecraft:stick']))
    # Immersive Weathering chars wood that fire passes over; charred wood is half way to charcoal, so it burns Hot
    charred = [{'id': f'immersive_weathering:charred_{n}', 'required': False}
               for n in ['log', 'planks', 'slab', 'stairs', 'fence', 'fence_gate']]
    write_json(data('esoterra_core', 'tags', 'items', 'kiln_fuel', 'hot.json'),
               {'replace': False, 'values': ['minecraft:charcoal', 'minecraft:coal', 'minecraft:coal_block',
                                             'minecraft:lava_bucket'] + charred})
    write_json(data('esoterra_core', 'tags', 'items', 'kiln_fuel', 'searing.json'),
               tag(['esoterra_core:coal_coke', 'esoterra_core:petroleum_coke', 'minecraft:blaze_rod']))
    # what lights a Furnace or Steel Furnace by hand or from a deployer, as they light a campfire
    write_json(data('esoterra_core', 'tags', 'items', 'furnace_lighters.json'),
               tag(['minecraft:flint_and_steel', 'minecraft:fire_charge']))
    # what a player rubs on a campfire or Furnace to light it, slowly, before flint and steel (kiln/FireByFriction)
    write_json(data('esoterra_core', 'tags', 'items', 'fire_sticks.json'), tag(['#forge:rods/wooden']))

    contraband = ['minecraft:diamond', 'minecraft:emerald', 'minecraft:iron_ingot', 'minecraft:gold_ingot',
                  'minecraft:iron_sword', 'minecraft:iron_pickaxe', 'minecraft:iron_shovel', 'minecraft:iron_axe',
                  'minecraft:iron_helmet', 'minecraft:iron_chestplate', 'minecraft:iron_leggings',
                  'minecraft:iron_boots', 'minecraft:chainmail_helmet', 'minecraft:chainmail_chestplate',
                  'minecraft:chainmail_leggings', 'minecraft:chainmail_boots', 'minecraft:diamond_sword',
                  'minecraft:diamond_pickaxe', 'minecraft:diamond_shovel', 'minecraft:diamond_axe',
                  'minecraft:diamond_helmet', 'minecraft:diamond_chestplate', 'minecraft:diamond_leggings',
                  'minecraft:diamond_boots', 'minecraft:saddle', 'minecraft:iron_horse_armor',
                  'minecraft:golden_horse_armor', 'minecraft:diamond_horse_armor', 'minecraft:obsidian',
                  'minecraft:enchanted_book']
    write_json(data('esoterra_core', 'tags', 'items', 'village_contraband.json'), tag(contraband))
    write_json(data('esoterra_core', 'loot_modifiers', 'village_contraband.json'), {
        'type': 'esoterra_core:remove_items', 'conditions': [], 'table_prefix': 'minecraft:chests/village/',
        'items': 'esoterra_core:village_contraband'})
    # Create's copper pipes, pumps and tanks drop with their patina, so they go back down as they were
    write_json(data('esoterra_core', 'loot_modifiers', 'keep_patina.json'), {'type': 'esoterra_core:keep_patina', 'conditions': []})
    # a drill or saw broken with other bits or another blade keeps them in the item (KeepFittingsModifier)
    write_json(data('esoterra_core', 'loot_modifiers', 'keep_fittings.json'),
               {'type': 'esoterra_core:keep_fittings', 'conditions': []})
    write_json(data('forge', 'loot_modifiers', 'global_loot_modifiers.json'),
               {'replace': False, 'entries': ['esoterra_core:village_contraband', 'esoterra_core:keep_patina',
                                              'esoterra_core:keep_fittings']})

    gen_fluid_data()
    gen_recipes()
    gen_power_grid_recipes()


def recipe(path, obj):
    write_json(data('esoterra_core', 'recipes', path + '.json'), obj)


def disabled(ns, path):
    write_json(data(ns, 'recipes', path + '.json'), {'conditions': [{'type': 'forge:false'}]})


def item(i, count=1):
    r = {'item': i}
    if count != 1:
        r['count'] = count
    return r


def firing(path, ingredient, result, heat, time, count=1, bonus=None, byproduct=None):
    obj = {'type': 'esoterra_core:firing', 'ingredient': ingredient, 'result': item(result, count), 'heat': heat,
           'time': time}
    if bonus:
        obj['bonus_heat'] = bonus
    if byproduct:
        obj['byproduct'] = {'fluid': byproduct[0], 'amount': byproduct[1]}
    recipe('firing/' + path, obj)


def gen_recipes():
    # iron goes through the bloom
    for p in ['iron_ingot_from_smelting_raw_iron',
              'iron_ingot_from_blasting_raw_iron', 'iron_ingot_from_smelting_iron_ore',
              'iron_ingot_from_blasting_iron_ore', 'iron_ingot_from_smelting_deepslate_iron_ore',
              'iron_ingot_from_blasting_deepslate_iron_ore']:
        disabled('minecraft', p)
    # (Create's crushed raw iron, and every recipe that made or took it, is gone since 0.87.0: gen_ores.crushed_ores)
    # Create's crushing wheels and millstones take nothing from tuff, diorite, andesite, granite or calcite (Taran,
    # 2026-11-28): no nuggets and flint from tuff, quartz from diorite, cobblestone from andesite, red sand from granite
    # or bone meal from calcite. JEI lists the milling ones under Crushing too, as crushing wheels run them. Nor from
    # Create's ore stones (Taran's card, the same night): asurine, crimsite, ochrum and veridium no longer crush into
    # crushed zinc, iron, gold and copper, so their layers are no way round the real ores. Each _recycling one takes
    # Create's cut, polished and brick forms of its stone (#create:stone_types/...)
    for path in ['crushing/tuff', 'crushing/tuff_recycling', 'crushing/diorite', 'crushing/diorite_recycling',
                 'milling/andesite', 'milling/granite', 'milling/calcite']:
        disabled('create', path)
    for stone in ['asurine', 'crimsite', 'ochrum', 'veridium']:
        disabled('create', f'crushing/{stone}')
        disabled('create', f'crushing/{stone}_recycling')
    # ancient debris needs a Blazing kiln (see firing/netherite_scrap), not a lava fan
    disabled('minecraft', 'netherite_scrap')
    disabled('minecraft', 'netherite_scrap_from_blasting')
    # every ingot is cast now (Taran, 0.92.0: "Turn all ingot smelting recipes into crucible melting and casting
    # recipes, except for blister steel and bronze"): vanilla's copper and gold ores and raw ores no longer smelt or
    # blast into ingots, nor Create's raw zinc. They melt in the crucible instead (gen_crucible_data), and the metal is
    # poured into sand molds or onto the ground, where it sets as rough metal that mines back into ingots
    for metal, sources in (('copper', ('copper_ore', 'deepslate_copper_ore', 'raw_copper')),
                           ('gold', ('gold_ore', 'deepslate_gold_ore', 'nether_gold_ore', 'raw_gold'))):
        for source in sources:
            for how in ('smelting', 'blasting'):
                disabled('minecraft', f'{metal}_ingot_from_{how}_{source}')
    disabled('create', 'smelting/zinc_ingot_from_raw_ore')
    disabled('create', 'blasting/zinc_ingot_from_raw_ore')
    # nor, where Immersive Weathering is, its iron blocks, doors and trapdoors, clean or rusted, back into an ingot:
    # they melt in the crucible as that ingot's worth (gen_crucible_data)
    for stage in IW_IRON_STAGES:
        for how in ('', '_blasting'):
            disabled('immersive_weathering', f'iron_ingot_from_{stage}_block{how}')
    # brass and bronze are alloyed in the crucible, not stirred in a heated basin (Taran, 0.92.0: "Remove mixing
    # recipes for brass and bronze"); bronze's own mixing recipe is gone from gen_metals
    disabled('create', 'mixing/brass_ingot')
    # the hand crank takes stone where Create's takes andesite alloy (Taran, 0.92.0), so a crucible is tipped and
    # poured before there is iron or zinc for the alloy: copper and tin are cast, and bronze packed from them, first
    write_json(data('create', 'recipes', 'crafting', 'kinetics', 'hand_crank.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CCC', '  A'],
        'key': {'A': {'tag': 'forge:stone'}, 'C': {'tag': 'minecraft:planks'}},
        'result': item('create:hand_crank'), 'show_notification': True})
    # and a water wheel takes any wood's shaft as well as Create's (0.102.0, beside the Bellows of wood and clay), so
    # the first power that isn't an arm comes before andesite alloy: wooden shafts carry it to a Bellows or a crucible
    write_json(data('create', 'recipes', 'crafting', 'kinetics', 'water_wheel.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'SCS', 'SSS'],
        'key': {'C': [item('create:shaft'), {'tag': 'esoterra_core:wooden_shafts'}], 'S': {'tag': 'minecraft:planks'}},
        'result': item('create:water_wheel'), 'show_notification': True})

    # smokers and blast furnaces are villager workstations only; build them around a kiln or a salvaged furnace
    core = [item('esoterra_core:kiln'), item('minecraft:furnace')]
    write_json(data('minecraft', 'recipes', 'smoker.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' L ', 'LKL', ' L '],
        'key': {'L': {'tag': 'minecraft:logs'}, 'K': core}, 'result': item('minecraft:smoker')})
    write_json(data('minecraft', 'recipes', 'blast_furnace.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['III', 'IKI', 'SSS'],
        'key': {'I': {'tag': 'forge:ingots/iron'}, 'K': core, 'S': item('minecraft:smooth_stone')},
        'result': item('minecraft:blast_furnace')})

    # the Furnace is crafted exactly as vanilla's furnace is: vanilla's own recipe makes ours now, and keeps its id so
    # the recipe book offers it as soon as a player picks up cobblestone (vanilla's furnace is no longer made)
    write_json(data('minecraft', 'recipes', 'furnace.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###', '# #', '###'],
        'key': {'#': {'tag': 'minecraft:stone_crafting_materials'}}, 'result': item('esoterra_core:kiln')})

    # the vanilla anvil's shape in stone: smooth stone face, a stone waist, a cobblestone foot
    recipe('stone_anvil', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['SSS', ' T ', 'CCC'],
        'key': {'S': item('minecraft:smooth_stone'), 'T': {'tag': 'forge:stone'}, 'C': {'tag': 'forge:cobblestone'}},
        'result': item('esoterra_core:stone_anvil')})

    # drill bits and saw blades, fitted to any drill or saw: three of the material around an iron ingot make bits, and
    # around an iron sheet a blade (Taran's card). Iron ones are what every drill and saw comes with
    fitting_materials = {'stone': {'tag': 'forge:cobblestone'}, 'iron': {'tag': 'forge:ingots/iron'},
                         'gold': {'tag': 'forge:ingots/gold'}, 'diamond': {'tag': 'forge:gems/diamond'}}
    for material, ingredient in fitting_materials.items():
        for name, core in ((bits_name(material), {'tag': 'forge:ingots/iron'}),
                           (blade_name(material), {'tag': 'forge:plates/iron'})):
            recipe(name, {
                'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' B ', 'BIB'],
                'key': {'B': ingredient, 'I': core}, 'result': item(f'esoterra_core:{name}')})

    # lid of planks, leather bag around a fired clay nozzle (a brick), base with the drive shaft. Since 0.102.0 no
    # andesite alloy (Taran: tweak the mechanics where it fits the progression better): the Bellows is wood, leather
    # and clay, made at Warm, so fanned charcoal is a second road to Searing beside Coal Coke (in a Beehive Oven since
    # 0.112.0, a Furnace's own fire stopping at Hot), as it was for the first copper smiths, and the first thing worth
    # turning from a water wheel
    recipe('bellows', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['PPP', 'LBL', 'PSP'],
        'key': {'P': {'tag': 'minecraft:planks'}, 'L': {'tag': 'forge:leather'}, 'B': item('minecraft:brick'),
                'S': [{'tag': 'esoterra_core:wooden_shafts'}, item('create:shaft')]},
        'result': item('esoterra_core:bellows')})

    # Warm: ceramics and charcoal, the things wood fire can do
    # logs give off wood spirit as they char, for pipes to draw off the Furnace
    firing('charcoal', {'tag': 'minecraft:logs_that_burn'}, 'minecraft:charcoal', 'warm', 300,
           byproduct=('esoterra_core:wood_spirit', 50))
    firing('brick', item('minecraft:clay_ball'), 'minecraft:brick', 'warm', 160)
    firing('terracotta', item('minecraft:clay'), 'minecraft:terracotta', 'warm', 300)
    firing('sponge', item('minecraft:wet_sponge'), 'minecraft:sponge', 'warm', 200)
    firing('green_dye', item('minecraft:cactus'), 'minecraft:green_dye', 'warm', 200)
    firing('lime_dye', item('minecraft:sea_pickle'), 'minecraft:lime_dye', 'warm', 200)
    # Hot
    # coal gives off its tar as it cokes, for pipes to draw off the Furnace
    firing('coal_coke', item('minecraft:coal'), 'esoterra_core:coal_coke', 'hot', 400, byproduct=('esoterra_core:coal_tar', 50))
    # Bakelite: the phenol in coal tar set hard with the formaldehyde wood spirit makes, under heat and pressure
    # iron dissolved in chlorine water: the circuit board etchant. It takes a gas, so only a vat can mix it
    recipe('vat_mixing/ferric_chloride', {
        'type': 'esoterra_core:vat_mixing',
        'ingredients': [{'tag': 'forge:nuggets/iron'}, {'fluid': 'esoterra_core:chlorine', 'amount': 250},
                        {'fluid': 'minecraft:water', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:ferric_chloride', 'amount': 250}]})
    # the Bayer process: bauxite dissolved in hot caustic soda, leaving red mud; the liquor settles out aluminium
    # hydroxide as it cools, which is fired into alumina. Since 0.124.0 the spent liquor the hydroxide leaves dissolves
    # bauxite as caustic soda does (gen_refinery's esoterra_core:bayer_caustic), as the real process runs it round
    recipe('mixing/bauxite_liquor', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:bauxite'), item('esoterra_core:bauxite'),
                        {'fluidTag': 'esoterra_core:bayer_caustic', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:bauxite_liquor', 'amount': 250}, item('esoterra_core:red_mud')]})
    # Create's red sand washing, with bauxite beside its gold nuggets and dead bushes
    write_json(data('create', 'recipes', 'splashing', 'red_sand.json'), {
        'type': 'create:splashing', 'ingredients': [item('minecraft:red_sand')],
        'results': [{'item': 'minecraft:gold_nugget', 'count': 3, 'chance': 0.125},
                    {'item': 'esoterra_core:bauxite', 'chance': 0.25},
                    {'item': 'minecraft:dead_bush', 'chance': 0.05}]})
    recipe('compacting/bakelite', {
        'type': 'create:compacting', 'heatRequirement': 'heated',
        'ingredients': [{'fluid': 'esoterra_core:phenol', 'amount': 50}, {'fluid': 'esoterra_core:formaldehyde', 'amount': 50}],
        'results': [item('esoterra_core:bakelite')]})
    firing('popped_chorus_fruit', item('minecraft:chorus_fruit'), 'minecraft:popped_chorus_fruit', 'hot', 200)
    # Searing: iron blooms
    firing('iron_bloom_from_raw_iron', item('minecraft:raw_iron'), 'esoterra_core:iron_bloom', 'searing', 300)
    # since 0.87.0 every iron ore fires into two blooms at Blazing, as Create's crushed raw iron did before it went
    firing('iron_bloom_from_iron_ore', [item('minecraft:iron_ore'), item('minecraft:deepslate_iron_ore')],
           'esoterra_core:iron_bloom', 'searing', 400, bonus='blazing')
    # Searing: iron packed in coke and sealed in clay soaks up carbon, the slowest firing there is
    firing('blister_steel', item('esoterra_core:cementation_pack'), 'esoterra_core:blister_steel', 'searing', 800, count=4)
    firing('alumina', item('esoterra_core:aluminium_hydroxide'), 'esoterra_core:alumina', 'searing', 300)
    # Blazing
    firing('netherite_scrap', item('minecraft:ancient_debris'), 'minecraft:netherite_scrap', 'blazing', 400)

    # Create processing
    recipe('pressing/iron_bloom', {
        'type': 'create:pressing', 'ingredients': [item('esoterra_core:iron_bloom')],
        'results': [item('minecraft:iron_ingot'), {'item': 'esoterra_core:slag', 'chance': 0.5}]})
    recipe('splashing/slag', {
        'type': 'create:splashing', 'ingredients': [item('esoterra_core:slag')],
        'results': [{'item': 'minecraft:iron_nugget', 'chance': 0.5}, {'item': 'minecraft:iron_nugget', 'chance': 0.25},
                    {'item': 'minecraft:gravel', 'chance': 0.3}]})
    # Power Grid's electromagnet pulls twice the iron out of slag that washing does, but leaves no gravel
    recipe('magnetization/slag', {
        'type': 'powergrid:magnetization', 'ingredients': [item('esoterra_core:slag')],
        'results': [item('minecraft:iron_nugget'), {'item': 'minecraft:iron_nugget', 'chance': 0.5}]})

    # a cementation pack: four iron ingots in four coal coke, sealed with a clay ball, in any order
    recipe('cementation_pack', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('minecraft:iron_ingot')] * 4 + [{'tag': 'esoterra_core:coke'}] * 4 + [item('minecraft:clay_ball')],
        'result': item('esoterra_core:cementation_pack')})
    # steel: blister steel only a Mechanical Press can beat into ingots; ingots press into sheets, and a sheet applied to
    # a stripped log makes Steel Casing, as Create makes its casings
    recipe('pressing/steel_ingot', {'type': 'create:pressing', 'ingredients': [item('esoterra_core:blister_steel')],
                                    'results': [item('esoterra_core:steel_ingot')]})
    recipe('pressing/steel_sheet', {'type': 'create:pressing', 'ingredients': [item('esoterra_core:steel_ingot')],
                                    'results': [item('esoterra_core:steel_sheet')]})
    recipe('steel_nugget', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                            'ingredients': [item('esoterra_core:steel_ingot')], 'result': item('esoterra_core:steel_nugget', 9)})
    recipe('steel_ingot_from_nuggets', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
        'key': {'N': item('esoterra_core:steel_nugget')}, 'result': item('esoterra_core:steel_ingot')})
    for base, under in (('log', 'forge:stripped_logs'), ('wood', 'forge:stripped_wood')):
        recipe(f'item_application/steel_casing_from_{base}', {
            'type': 'create:item_application', 'ingredients': [{'tag': under}, item('esoterra_core:steel_sheet')],
            'results': [item('esoterra_core:steel_casing')]})
        # Iron Casing the same way, from Create's iron sheet: what iron's gearboxes, encased parts and machines are
        # built on (Taran, 0.23.0), in place of Create's Block of Industrial Iron
        recipe(f'item_application/iron_casing_from_{base}', {
            'type': 'create:item_application', 'ingredients': [{'tag': under}, {'tag': 'forge:plates/iron'}],
            'results': [item('esoterra_core:iron_casing')]})

    # aluminium is made into sheets, nuggets and casing as steel is
    recipe('pressing/aluminium_sheet', {'type': 'create:pressing', 'ingredients': [{'tag': 'forge:ingots/aluminium'}],
                                        'results': [item('esoterra_core:aluminium_sheet')]})
    recipe('aluminium_nugget', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                'ingredients': [item('esoterra_core:aluminium_ingot')],
                                'result': item('esoterra_core:aluminium_nugget', 9)})
    recipe('aluminium_ingot_from_nuggets', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
        'key': {'N': item('esoterra_core:aluminium_nugget')}, 'result': item('esoterra_core:aluminium_ingot')})
    # Aluminium Casing takes polyethylene, which locks every aluminium friction point built on it until stage 4 (Taran:
    # aluminium and titanium friction points all use polyethylene), so it is crafted rather than applied to a log
    recipe('aluminium_casing', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('esoterra_core:aluminium_sheet'), [{'tag': 'forge:stripped_logs'}, {'tag': 'forge:stripped_wood'}],
                        {'tag': 'esoterra_core:polyethylene'}],
        'result': item('esoterra_core:aluminium_casing')})

    # titanium the same, its casing taking polyethylene as aluminium's does
    recipe('pressing/titanium_sheet', {'type': 'create:pressing', 'ingredients': [{'tag': 'forge:ingots/titanium'}],
                                       'results': [item('esoterra_core:titanium_sheet')]})
    recipe('titanium_nugget', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                               'ingredients': [item('esoterra_core:titanium_ingot')],
                               'result': item('esoterra_core:titanium_nugget', 9)})
    recipe('titanium_ingot_from_nuggets', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN', 'NNN', 'NNN'],
        'key': {'N': item('esoterra_core:titanium_nugget')}, 'result': item('esoterra_core:titanium_ingot')})
    recipe('titanium_casing', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('esoterra_core:titanium_sheet'), [{'tag': 'forge:stripped_logs'}, {'tag': 'forge:stripped_wood'}],
                        {'tag': 'esoterra_core:polyethylene'}],
        'result': item('esoterra_core:titanium_casing')})

    # kinetic parts. Wooden ones are made of a single wood each: its logs make its shafts, and its stripped log or
    # stripped wood is the casing of its gearbox and clutch
    redstone_dust = {'tag': 'forge:dusts/redstone'}
    for wood in WOODS:
        shaft, casing = item(f'esoterra_core:{wood}_shaft'), stripped_wood(wood)
        recipe(f'{wood}_shaft', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['L', 'L'],
            'key': {'L': {'tag': wood_logs(wood)}}, 'result': item(f'esoterra_core:{wood}_shaft', 6)})
        recipe(f'{wood}_gearbox', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' C ', 'CBC', ' C '],
            'key': {'C': shaft, 'B': casing}, 'result': item(f'esoterra_core:{wood}_gearbox')})
        # wood has no cogs, so its gearshift is its gearbox with redstone
        recipe(f'{wood}_clutch', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                  'ingredients': [casing, shaft, redstone_dust],
                                  'result': item(f'esoterra_core:{wood}_clutch')})
        recipe(f'{wood}_gearshift', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                     'ingredients': [item(f'esoterra_core:{wood}_gearbox'), redstone_dust],
                                     'result': item(f'esoterra_core:{wood}_gearshift')})
    for metal, ingot in [('brass', 'create:brass_ingot'), ('copper', 'minecraft:copper_ingot'),
                         ('iron', 'minecraft:iron_ingot'), ('steel', 'esoterra_core:steel_ingot'),
                         ('aluminium', 'esoterra_core:aluminium_ingot'), ('titanium', 'esoterra_core:titanium_ingot')]:
        recipe(f'{metal}_shaft', {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['I', 'I'],
            'key': {'I': item(ingot)}, 'result': item(f'esoterra_core:{metal}_shaft', 6)})
        recipe(f'{metal}_cogwheel', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_shaft'), item(ingot)], 'result': item(f'esoterra_core:{metal}_cogwheel')})
        recipe(f'{metal}_large_cogwheel', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_shaft'), item(ingot), item(ingot)],
            'result': item(f'esoterra_core:{metal}_large_cogwheel')})
        recipe(f'{metal}_large_cogwheel_from_little', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{metal}_cogwheel'), item(ingot)],
            'result': item(f'esoterra_core:{metal}_large_cogwheel')})
    # gearboxes: four parts around a casing, the same plus as Create's gearbox
    for name, rim, core in [
            ('brass_gearbox', item('esoterra_core:brass_cogwheel'), item('create:brass_casing')),
            ('copper_gearbox', item('esoterra_core:copper_cogwheel'), item('create:copper_casing')),
            ('iron_gearbox', item('esoterra_core:iron_cogwheel'), item('esoterra_core:iron_casing')),
            ('steel_gearbox', item('esoterra_core:steel_cogwheel'), item('esoterra_core:steel_casing')),
            ('aluminium_gearbox', item('esoterra_core:aluminium_cogwheel'), item('esoterra_core:aluminium_casing')),
            ('titanium_gearbox', item('esoterra_core:titanium_cogwheel'), item('esoterra_core:titanium_casing'))]:
        recipe(name, {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' C ', 'CBC', ' C '],
            'key': {'C': rim, 'B': core}, 'result': item(f'esoterra_core:{name}')})
    # clutches and gearshifts: Create's recipes, a casing, a part and redstone, in each metal
    for name, ingredients in [
            ('copper_clutch', [item('create:copper_casing'), item('esoterra_core:copper_shaft')]),
            ('copper_gearshift', [item('create:copper_casing'), item('esoterra_core:copper_cogwheel')]),
            ('iron_clutch', [item('esoterra_core:iron_casing'), item('esoterra_core:iron_shaft')]),
            ('iron_gearshift', [item('esoterra_core:iron_casing'), item('esoterra_core:iron_cogwheel')]),
            ('steel_clutch', [item('esoterra_core:steel_casing'), item('esoterra_core:steel_shaft')]),
            ('steel_gearshift', [item('esoterra_core:steel_casing'), item('esoterra_core:steel_cogwheel')]),
            ('aluminium_clutch', [item('esoterra_core:aluminium_casing'), item('esoterra_core:aluminium_shaft')]),
            ('aluminium_gearshift', [item('esoterra_core:aluminium_casing'), item('esoterra_core:aluminium_cogwheel')]),
            ('titanium_clutch', [item('esoterra_core:titanium_casing'), item('esoterra_core:titanium_shaft')]),
            ('titanium_gearshift', [item('esoterra_core:titanium_casing'), item('esoterra_core:titanium_cogwheel')])]:
        recipe(name, {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                      'ingredients': ingredients + [redstone_dust], 'result': item(f'esoterra_core:{name}')})
    # chain drives: Create's, a casing and three nuggets for the chain, in each metal; a chain gearshift is a chain
    # drive with an electron tube
    for metal, casing in [('brass', item('create:brass_casing')), ('copper', item('create:copper_casing')),
                          ('iron', item('esoterra_core:iron_casing')), ('steel', item('esoterra_core:steel_casing')),
                          ('aluminium', item('esoterra_core:aluminium_casing')), ('titanium', item('esoterra_core:titanium_casing'))]:
        nugget = {'tag': f'forge:nuggets/{metal}'}
        recipe(f'{metal}_chain_drive', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                        'ingredients': [casing, nugget, nugget, nugget],
                                        'result': item(f'esoterra_core:{metal}_chain_drive')})
        if metal != 'brass':
            recipe(f'{metal}_chain_gearshift', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                                'ingredients': [item(f'esoterra_core:{metal}_chain_drive'),
                                                                item('create:electron_tube')],
                                                'result': item(f'esoterra_core:{metal}_chain_gearshift')})
    # brackets in Create's shape, four at a time: a row of nuggets (sticks for wood) over a plate of ingots (planks) either
    # side of a sheet (stripped log); aluminium's and titanium's sheet is polyethylene, as their other friction points
    # take
    def bracket(name, nugget, plate, core):
        recipe(name, {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'PCP'],
                      'key': {'S': nugget, 'P': plate, 'C': core}, 'result': item(f'esoterra_core:{name}', 4)})
    for wood in WOODS:
        bracket(f'{wood}_bracket', {'tag': 'forge:rods/wooden'}, item(f'minecraft:{wood}_planks'), stripped_wood(wood))
    for metal in ('brass', 'copper', 'iron', 'steel', 'aluminium', 'titanium'):
        core = {'tag': 'esoterra_core:polyethylene'} if metal in ('aluminium', 'titanium') else {'tag': f'forge:plates/{metal}'}
        bracket(f'{metal}_bracket', {'tag': f'forge:nuggets/{metal}'}, {'tag': f'forge:ingots/{metal}'}, core)
    # Create's metal bracket is the andesite one now that iron has its own: andesite alloy either side, zinc nuggets on
    # top. Its wooden bracket gives way to the eleven woods' own
    write_json(data('create', 'recipes', 'crafting', 'kinetics', 'metal_bracket.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS', 'PCP'],
        'key': {'S': {'tag': 'forge:nuggets/zinc'}, 'P': item('create:andesite_alloy'), 'C': item('create:andesite_alloy')},
        'result': item('create:metal_bracket', 4), 'show_notification': True})
    disabled('create', 'crafting/kinetics/wooden_bracket')

    for name, material, part, stage, waxed, tex in VARIANTS:
        # wood, brass, aluminium and titanium never weather, so there is nothing to wax; nor does steel past its first
        # stage of rust (0.28.0), so its later parts, kept for worlds that have them, are not waxed either
        if waxed or material in ('wooden', 'brass', 'aluminium', 'titanium') or past_last_stage(material, stage):
            continue
        recipe(f'waxing/waxed_{name}', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': [item(f'esoterra_core:{name}'), {'tag': 'esoterra_core:waxes'}],
            'result': item(f'esoterra_core:waxed_{name}')})


# ------------------------------------------------------------------------------------------------ ponder schematics

class NBT:
    """Just enough of the NBT format to write structure files."""

    @staticmethod
    def _str(s):
        b = s.encode('utf-8')
        return struct.pack('>H', len(b)) + b

    @classmethod
    def payload(cls, kind, value):
        if kind == 'int':
            return struct.pack('>i', value)
        if kind == 'string':
            return cls._str(value)
        if kind == 'byte':
            return struct.pack('>b', value)
        if kind == 'float':
            return struct.pack('>f', value)
        if kind == 'compound':
            out = b''
            for name, (k, v) in value.items():
                out += bytes([TAG[k]]) + cls._str(name) + cls.payload(k, v)
            return out + b'\x00'
        if kind == 'list':
            elem_kind, items = value
            out = bytes([TAG[elem_kind] if items else 0]) + struct.pack('>i', len(items))
            for it in items:
                out += cls.payload(elem_kind, it)
            return out
        raise ValueError(kind)

    @classmethod
    def file(cls, root):
        return bytes([TAG['compound']]) + cls._str('') + cls.payload('compound', root)


TAG = {'byte': 1, 'int': 3, 'float': 5, 'string': 8, 'list': 9, 'compound': 10}


def structure(size, blocks):
    """blocks: {(x, y, z): (name, {prop: value})}, or (name, {prop: value}, {block entity tag: (kind, value)})"""
    palette, index, entries = [], {}, []
    for pos, (name, props, *nbt) in sorted(blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            entry = {'Name': ('string', name)}
            if props:
                entry['Properties'] = ('compound', {k: ('string', str(v)) for k, v in props.items()})
            palette.append(entry)
        block = {'pos': ('list', ('int', list(pos))), 'state': ('int', index[key])}
        if nbt:
            block['nbt'] = ('compound', nbt[0])
        entries.append(block)
    root = {
        'DataVersion': ('int', 3465),
        'size': ('list', ('int', list(size))),
        'palette': ('list', ('compound', palette)),
        'blocks': ('list', ('compound', entries)),
        'entities': ('list', ('compound', [])),
    }
    return NBT.file(root)


# ------------------------------------------------------------------------------------------------ ponder set dressing
# Taran, 0.51.0: every Ponder scene a tidy little build. Each stands on a floor that suits where it would be built,
# edged so it reads as a plinth, with a few props at its back, away from the camera and from what the text points at:
# Ponder looks from the north-west, so the back is the east (high x) and south (high z) edges. Props are set with
# prop(), which lists them in ponder/props.json so the scene shows them with its plate (Scenery.showPlate).

FLOORS = {
    # Create's own scenes stand on this checker, so its parts and machines do too
    'create': ('minecraft:white_concrete', 'minecraft:snow_block', 'checker'),
    # the Furnace, the bellows, the anvil and the crucible: a mud brick hearth
    'hearth': ('minecraft:mud_bricks', 'minecraft:packed_mud', 'edged'),
    # the glass lab: a dark wooden bench, which the glass shows up against
    'lab': ('minecraft:dark_oak_planks', 'minecraft:stripped_dark_oak_wood', 'edged'),
    # the plant (steel, oil, air, acids and power): a concrete pad with a stone kerb
    'plant': ('minecraft:light_gray_concrete', 'minecraft:polished_andesite', 'edged'),
    # out of doors: grass, worn to coarse dirt round its edge
    'field': ('minecraft:grass_block', 'minecraft:coarse_dirt', 'edged'),
    # deep underground, under the oil pocket
    'cave': ('minecraft:deepslate', 'minecraft:cobbled_deepslate', 'edged'),
    # the moon: its grey highland dust, the darker dust of the plains round it (0.54.0)
    'moon': ('esoterra_core:regolith', 'esoterra_core:dark_regolith', 'edged'),
}
FLOOR_STATES = {'minecraft:grass_block': {'snowy': 'false'}, 'minecraft:stripped_dark_oak_wood': {'axis': 'y'},
                'minecraft:deepslate': {'axis': 'y'}, 'esoterra_core:regolith': {'footprints': 'none'},
                'esoterra_core:dark_regolith': {'footprints': 'none'}}


def plate(blocks, size=5, style='plant'):
    """The scene's floor at y 0, {@code size} square, in one of FLOORS."""
    field, edge, kind = FLOORS[style]
    for x in range(size):
        for z in range(size):
            if kind == 'checker':
                name = field if (x + z) % 2 == 0 else edge
            else:
                name = edge if x in (0, size - 1) or z in (0, size - 1) else field
            blocks[(x, 0, z)] = (name, dict(FLOOR_STATES.get(name, {})))


# each schematic's props, as save_structure meets them (written to ponder/props.json for Scenery.showPlate)
PROPS = {}
_props_since_save = []


def prop(blocks, pos, state):
    """Sets a prop: a block of set dressing, which its scene shows with the plate rather than as part of the build."""
    blocks[pos] = state
    _props_since_save.append(tuple(pos))


def props(blocks, placed):
    """Sets several props, {pos: state}."""
    for pos, state in placed.items():
        prop(blocks, pos, state)


def write_props():
    write_json(asset('ponder', 'props.json'), {k: [list(p) for p in v] for k, v in sorted(PROPS.items())})


def lamp_post(blocks, x, z, height=2):
    """A creosote post {@code height} high with a lantern on top: the plant's lighting."""
    for y in range(1, height + 1):
        prop(blocks, (x, y, z), ('esoterra_core:creosote_post', dict({d: 'false' for d in
                                                                ('north', 'east', 'south', 'west', 'up', 'down')},
                                                               axis='y', chain='false', waterlogged='false')))
    prop(blocks, (x, height + 1, z), lantern())


def railing(blocks, pos, *sides):
    """A steel railing along {@code sides} of {@code pos}."""
    prop(blocks, pos, ('esoterra_core:steel_railing', dict({s: 'true' if s in sides else 'false'
                                                      for s in ('north', 'east', 'south', 'west')},
                                                     patina='none', waterlogged='false')))


def back_railing(blocks, size, skip=()):
    """Railings along the plate's two back edges (east and south), a block up, but where something stands."""
    for i in range(size):
        for pos, side in (((size - 1, 1, i), 'east'), ((i, 1, size - 1), 'south')):
            if pos in skip or (pos in blocks and pos not in _props_since_save):
                continue
            sides = {side}
            if pos == (size - 1, 1, size - 1):
                sides = {'east', 'south'}
            railing(blocks, pos, *sides)


def plant(blocks, pos, name):
    """A plant for a field: grass, a fern or a flower."""
    prop(blocks, pos, (name, {}))


def axis_pipe(block, *sides, **props):
    """A plain pipe of {@code block} open toward {@code sides} (Create's and this mod's metal pipes share states)."""
    return (block, dict({d: 'true' if d in sides else 'false' for d in ('north', 'south', 'east', 'west', 'up', 'down')},
                        waterlogged='false', **props))


def lantern(hanging=False):
    return ('minecraft:lantern', {'hanging': 'true' if hanging else 'false', 'waterlogged': 'false'})


def barrel(facing='up'):
    return ('minecraft:barrel', {'facing': facing, 'open': 'false'})


def log(name='minecraft:oak_log', axis='x'):
    return (name, {'axis': axis})


def bracketed(part, bracket, axis='x', facing='up'):
    """A shaft or cog with a bracket fitted, which its block entity keeps (Create's BracketedBlockEntityBehaviour). The
    bracket's plate is on the side away from {@code facing}, the face it was fitted on; the axis flag is Create's
    BracketBlock.getSuitableBracket."""
    face_axis = {'up': 'y', 'down': 'y', 'north': 'z', 'south': 'z', 'east': 'x', 'west': 'x'}[facing]
    along_first = axis == 'z' if face_axis != 'z' else axis == 'y'
    kind = 'cog' if 'cogwheel' in part else 'shaft'
    state = {'facing': ('string', facing), 'type': ('string', kind),
             'axis_along_first': ('string', 'false' if along_first else 'true')}
    be = 'create:simple_kinetic' if part.startswith('create:') else 'esoterra_core:tiered_kinetic'
    return (part, {'axis': axis}, {'id': ('string', be),
                                   'Bracket': ('compound', {'Name': ('string', bracket),
                                                            'Properties': ('compound', state)})})


def save_structure(path, size, blocks):
    placed = sorted({p for p in _props_since_save if p in blocks})
    _props_since_save.clear()
    if placed:
        PROPS[path] = placed
    full = asset('ponder', path + '.nbt')
    os.makedirs(os.path.dirname(full), exist_ok=True)
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode='wb', mtime=0) as gz:
        gz.write(structure(size, blocks))
    with open(full, 'wb') as f:
        f.write(buf.getvalue())


def kiln_state(facing='west', chimney=True):
    return ('esoterra_core:kiln', {'chimney': 'true' if chimney else 'false', 'facing': facing, 'heat': 0, 'lit': 'false'})


def power_grid_recipe(path, obj):
    """One of Power Grid's recipes, replaced: this mod loads after Power Grid (mods.toml), so its file wins."""
    write_json(data('powergrid', 'recipes', path + '.json'), obj)


def gen_power_grid_recipes():
    # an electric motor's frame and a transformer's core are steel sheet, where Power Grid has iron, and since 0.40.0
    # the motor's current reaches its armature through carbon brushes, coke either side of its casing
    power_grid_recipe('mechanical_crafting/electric_motor', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True,
        'key': {'C': {'tag': 'forge:copper_coils'}, 'E': item('powergrid:conductive_casing'),
                'I': {'tag': 'forge:plates/steel'}, 'K': {'tag': 'esoterra_core:coke'}, 'M': item('powergrid:magnet'),
                'S': item('create:shaft')},
        'pattern': [' ICI ', 'CMSMC', ' ICI ', ' KEK '], 'result': item('powergrid:electric_motor')})
    core = item('powergrid:incomplete_transformer_core')
    power_grid_recipe('sequenced_assembly/transformer_core', {
        'type': 'create:sequenced_assembly', 'ingredient': {'tag': 'forge:plates/steel'}, 'loops': 3,
        'results': [{'item': 'powergrid:transformer_core', 'chance': 100.0},
                    {'item': 'esoterra_core:steel_sheet', 'chance': 5.0}, {'item': 'esoterra_core:steel_nugget', 'chance': 3.0}],
        'sequence': [{'type': 'create:deploying', 'ingredients': [core, {'tag': 'forge:plates/steel'}],
                      'results': [core]},
                     {'type': 'create:pressing', 'ingredients': [core], 'results': [core]}],
        'transitionalItem': core})
    # blank boards are sawn from Bakelite, not wooden slabs, and the small switches, the button and the socket
    # get a Bakelite body
    power_grid_recipe('cutting/empty_circuit_slabs', {
        'type': 'create:cutting', 'ingredients': [item('esoterra_core:bakelite')], 'processingTime': 50,
        'results': [item('powergrid:empty_circuit', 2)]})
    # circuit boards are etched in ferric chloride, not Blazing Acid (which nothing takes since 0.40.0)
    power_grid_recipe('mixing/etched_circuit_board', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('powergrid:unetched_circuit'), {'fluid': 'esoterra_core:ferric_chloride', 'amount': 250}],
        'results': [item('powergrid:incomplete_circuit')]})
    # an integrated circuit is a silicon die (0.40.0, gen_powergrid) on copper leads, gold bond wires above and below
    # it, cased in polyethylene; since 0.45.0 its leads are soldered to it (the solder card), two solder wire on top of
    # the four leads; since 0.116.0 the die is etched (gen_silicon), and since 0.119.0 it is one die sawn from an
    # etched wafer, four to a wafer, not the whole wafer
    power_grid_recipe('mechanical_crafting/integrated_circuit', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True,
        'key': {'C': {'tag': 'forge:wires/copper'}, 'G': item('minecraft:gold_nugget'),
                'P': item('esoterra_core:polyethylene_pellets'), 'S': {'tag': 'forge:wires/solder'},
                'W': item('esoterra_core:etched_die')},
        'pattern': [' PGP ', 'CCWCC', 'SPGPS'], 'result': item('powergrid:integrated_circuit')})
    casing, bakelite = item('powergrid:conductive_casing'), item('esoterra_core:bakelite')
    for name, parts in (('lv_switch', [item('minecraft:lever'), item('powergrid:pins')]),
                        ('mv_switch', [item('minecraft:lever'), {'tag': 'forge:plates/copper'}]),
                        ('lv_button', [item('minecraft:stone_button'), item('powergrid:pins')]),
                        ('socket', [{'tag': 'forge:plates/copper'}, {'tag': 'forge:plates/brass'}])):
        power_grid_recipe(f'crafting/{name}', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc',
            'ingredients': parts + [casing, bakelite], 'result': item(f'powergrid:{name}')})


def woodpile(b, cells, axis, name='minecraft:oak_log'):
    """Logs a block up at each (x, z) of {@code cells}, lying along {@code axis}, one more laid on the middle of them.
    Laid along the edge they stand on, they show the camera their bark and the front one its rings."""
    for x, z in cells:
        prop(b, (x, 1, z), log(name, axis))
    x, z = cells[len(cells) // 2]
    prop(b, (x, 2, z), log(name, axis))


def gen_ponder():
    # the Furnace in a corner of a workshop: logs stacked behind it, and a barrel of charcoal with a lantern on it
    b = {}
    plate(b, style='hearth')
    b[(2, 1, 2)] = kiln_state()
    woodpile(b, [(4, 1), (4, 2), (4, 3)], 'z')
    prop(b, (4, 1, 4), barrel())
    prop(b, (4, 2, 4), lantern())
    save_structure('kiln/intro', (5, 3, 5), b)

    b = {}
    plate(b, 5, 'hearth')
    b[(2, 1, 0)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'west'})
    b[(2, 1, 2)] = ('minecraft:lava', {'level': 0})
    b[(2, 1, 4)] = ('create:blaze_burner', {'blaze': 'smouldering', 'facing': 'west'})
    for z in (0, 2, 4):
        b[(2, 2, z)] = kiln_state()
    woodpile(b, [(4, 0), (4, 1)], 'z')
    prop(b, (4, 1, 3), barrel())
    prop(b, (4, 2, 3), lantern())
    save_structure('kiln/heat', (5, 4, 5), b)

    b = {}
    plate(b, 5, 'hearth')
    b[(1, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'west'})
    b[(1, 2, 2)] = kiln_state()
    b[(3, 1, 2)] = ('esoterra_core:stone_anvil', {'facing': 'west'})
    # a quench tub behind the anvil, and a barrel with a lantern on it
    prop(b, (4, 1, 3), ('minecraft:water_cauldron', {'level': '3'}))
    prop(b, (4, 1, 4), barrel())
    prop(b, (4, 2, 4), lantern())
    save_structure('kiln/bloom', (5, 4, 5), b)

    # since 0.112.0 a Furnace's own fire goes no hotter than Hot: it fires its packs Searing over a fed Blaze Burner
    b = {}
    plate(b, 5, 'hearth')
    b[(2, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'west'})
    b[(2, 2, 2)] = kiln_state()
    woodpile(b, [(1, 4), (2, 4), (3, 4)], 'x')
    prop(b, (4, 1, 4), barrel())
    prop(b, (4, 2, 4), lantern())
    save_structure('kiln/cementation', (5, 4, 5), b)

    b = {}
    plate(b, 5, 'hearth')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(1, 1, 2)] = ('esoterra_core:bellows', {'facing': 'east'})
    b[(2, 1, 2)] = ('minecraft:campfire', {'lit': 'true', 'facing': 'west'})
    b[(2, 2, 2)] = kiln_state()
    woodpile(b, [(4, 1), (4, 2), (4, 3)], 'z')
    save_structure('bellows/intro', (5, 3, 5), b)

    # a line of each material, slowest at the front, held by brackets of its own material bolted to the floor under
    # every other part
    b = {}
    plate(b, 5, 'create')
    rows = {0: ('esoterra_core:oak_shaft', 'esoterra_core:oak_bracket'), 1: ('esoterra_core:brass_shaft', 'esoterra_core:brass_bracket'),
            2: ('create:shaft', 'create:metal_bracket'), 3: ('esoterra_core:copper_shaft', 'esoterra_core:copper_bracket'),
            4: ('esoterra_core:iron_shaft', 'esoterra_core:iron_bracket')}
    for z, (name, bracket) in rows.items():
        for x in range(5):
            b[(x, 1, z)] = bracketed(name, bracket) if x % 2 == 0 else (name, {'axis': 'x'})
    save_structure('kinetics/tiers', (5, 3, 5), b)

    # an iron line in front of a steel one, in brackets of their own; the scene casts a stripped log into Steel
    # Casing at the back
    b = {}
    plate(b, 5, 'create')
    for x in range(5):
        b[(x, 1, 1)] = bracketed('esoterra_core:iron_shaft', 'esoterra_core:iron_bracket') if x % 2 == 0 \
            else ('esoterra_core:iron_shaft', {'axis': 'x'})
        b[(x, 1, 2)] = bracketed('esoterra_core:steel_shaft', 'esoterra_core:steel_bracket') if x % 2 == 0 \
            else ('esoterra_core:steel_shaft', {'axis': 'x'})
    b[(2, 1, 4)] = ('minecraft:stripped_spruce_log', {'axis': 'y'})
    save_structure('kinetics/steel', (5, 3, 5), b)

    # a copper gearbox holding copper shafts to the west, oak ones to the east and steel ones to the north, each as far
    # as its material reaches (4, 2 and 6 since 0.27.0), and the shaft of a motor to the south
    b = {}
    plate(b, 9, 'create')
    b[(4, 1, 6)] = ('esoterra_core:copper_gearbox', {'axis': 'y'})
    for x in range(4):
        b[(x, 1, 6)] = ('esoterra_core:copper_shaft', {'axis': 'x'})
    for x in (5, 6):
        b[(x, 1, 6)] = ('esoterra_core:oak_shaft', {'axis': 'x'})
    for z in range(6):
        b[(4, 1, z)] = ('esoterra_core:steel_shaft', {'axis': 'z'})
    b[(4, 1, 7)] = ('esoterra_core:copper_shaft', {'axis': 'z'})
    b[(4, 1, 8)] = ('create:creative_motor', {'facing': 'north'})
    save_structure('kinetics/friction_points', (9, 3, 9), b)

    # a copper line on the floor, and an iron one up on a post at the back; the scene fits the brackets
    b = {}
    plate(b, 5, 'create')
    for x in range(5):
        b[(x, 1, 2)] = ('esoterra_core:copper_shaft', {'axis': 'x'})
    b[(2, 1, 0)] = ('minecraft:stone_bricks', {})
    for x in (1, 2, 3):
        b[(x, 2, 0)] = ('esoterra_core:iron_shaft', {'axis': 'x'})
    save_structure('kinetics/brackets', (5, 4, 5), b)

    # a motor turning an andesite shaft into Create's speed controller, a steel large cog in its top slot and steel
    # shafts along the cog's axis (FrictionPointScenes.speedController)
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(1, 1, 2)] = ('create:shaft', {'axis': 'x'})
    b[(2, 1, 2)] = ('create:rotation_speed_controller', {'axis': 'x'})
    b[(2, 2, 2)] = ('esoterra_core:steel_large_cogwheel', {'axis': 'z'})
    for z in (3, 4):
        b[(2, 2, z)] = ('esoterra_core:steel_shaft', {'axis': 'z'})
    save_structure('kinetics/speed_controller', (5, 3, 5), b)

    # a motor turning copper shafts either side of a copper gearbox; the scene encases them
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(1, 1, 2)] = ('esoterra_core:copper_shaft', {'axis': 'x'})
    b[(2, 1, 2)] = ('esoterra_core:copper_gearbox', {'axis': 'y'})
    for x in (3, 4):
        b[(x, 1, 2)] = ('esoterra_core:copper_shaft', {'axis': 'x'})
    save_structure('kinetics/encasing', (5, 3, 5), b)

    # a wooden shaft between a bracketed copper one on the motor's side and a bracketed andesite one on the fan's
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(1, 1, 2)] = bracketed('esoterra_core:copper_shaft', 'esoterra_core:copper_bracket')
    b[(2, 1, 2)] = ('esoterra_core:oak_shaft', {'axis': 'x'})
    b[(3, 1, 2)] = bracketed('create:shaft', 'create:metal_bracket')
    b[(4, 1, 2)] = ('create:encased_fan', {'facing': 'east'})
    save_structure('kinetics/wood_fuse', (5, 3, 5), b)

    # oak parts fed from the west: a shaft into a gearbox, a clutch to the east and a gearshift to the south, each
    # shaft a block from what holds it, as far as wood reaches. The scene cuts them from each wood in turn
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(1, 1, 2)] = ('esoterra_core:oak_shaft', {'axis': 'x'})
    b[(2, 1, 2)] = ('esoterra_core:oak_gearbox', {'axis': 'y'})
    b[(3, 1, 2)] = ('esoterra_core:oak_clutch', {'axis': 'x', 'powered': 'false'})
    b[(4, 1, 2)] = ('esoterra_core:oak_shaft', {'axis': 'x'})
    b[(2, 1, 1)] = ('esoterra_core:oak_shaft', {'axis': 'z'})
    b[(2, 1, 3)] = ('esoterra_core:oak_gearshift', {'axis': 'z', 'powered': 'false'})
    b[(2, 1, 4)] = ('esoterra_core:oak_shaft', {'axis': 'z'})
    save_structure('kinetics/woods', (5, 3, 5), b)

    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(2, 1, 2)] = ('create:gearbox', {'axis': 'y'})
    for x in (1, 3, 4):
        b[(x, 1, 2)] = ('esoterra_core:copper_shaft', {'axis': 'x'})
    for z in (0, 1, 3, 4):
        b[(2, 1, z)] = ('esoterra_core:copper_shaft', {'axis': 'z'})
    for y in (2, 3):
        b[(2, y, 2)] = ('esoterra_core:copper_shaft', {'axis': 'y'})
    save_structure('kinetics/gearboxes', (5, 4, 5), b)

    # the scene swaps Create's clutch for ours; the lever beside it is shown later
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(2, 1, 2)] = ('create:clutch', {'axis': 'x', 'powered': 'false'})
    for x in (1, 3, 4):
        b[(x, 1, 2)] = ('esoterra_core:copper_shaft', {'axis': 'x'})
    b[(2, 1, 1)] = ('minecraft:lever', {'face': 'floor', 'facing': 'east', 'powered': 'false'})
    save_structure('kinetics/clutches', (5, 3, 5), b)

    # a row of Create's chain drives running east, fed from the north at its west end, driving a shaft south from its
    # east end; the scene swaps in ours, and the lever is shown later
    b = {}
    plate(b, 5, 'create')
    b[(1, 1, 0)] = ('create:creative_motor', {'facing': 'south'})
    b[(1, 1, 1)] = ('esoterra_core:copper_shaft', {'axis': 'z'})
    for x, part in ((1, 'start'), (2, 'middle'), (3, 'end')):
        b[(x, 1, 2)] = ('create:encased_chain_drive', {'axis': 'z', 'axis_along_first': 'true', 'part': part})
    for z in (3, 4):
        b[(3, 1, z)] = ('esoterra_core:copper_shaft', {'axis': 'z'})
    b[(1, 1, 3)] = ('minecraft:lever', {'face': 'floor', 'facing': 'south', 'powered': 'false'})
    save_structure('kinetics/chain_drives', (5, 3, 5), b)


def gen_drill_ponder():
    """Four of Create's drills facing down onto a block each, a creative motor on top, all with the iron bits a drill
    comes with: the scene fits the others (DrillScenes). They stand on a line of equal depth so none hides another."""
    b = {}
    plate(b, 5, 'create')
    for x, z in [(3, 1), (2, 2), (1, 3), (0, 4)]:
        b[(x, 1, z)] = ('minecraft:stone', {})
        b[(x, 2, z)] = ('create:mechanical_drill', {'facing': 'down', 'waterlogged': 'false'})
        b[(x, 3, z)] = ('create:creative_motor', {'facing': 'down'})
    save_structure('drills/bits', (5, 4, 5), b)


def gen_saw_ponder():
    """Four of Create's saws facing up in a row on one shaft (rotation axis x), the motor on the left of the screen,
    all with the iron blade a saw comes with: the scene fits the others (SawScenes). Items cross them towards the
    front (north)."""
    b = {}
    plate(b, 5, 'create')
    b[(4, 1, 2)] = ('create:creative_motor', {'facing': 'west'})
    for x in (3, 2, 1, 0):
        b[(x, 1, 2)] = ('create:mechanical_saw', {'axis_along_first': 'true', 'facing': 'up', 'flipped': 'false'})
    save_structure('saws/blades', (5, 3, 5), b)


def gen_machine_ponder():
    """A press of each material in a line along x, Create's andesite one on the left of the screen, then copper, iron,
    steel and aluminium: the scene breaks the andesite one, makes the iron one steel and weathers the copper one
    (MachineScenes)."""
    b = {}
    plate(b, 5, 'create')
    b[(4, 1, 2)] = ('create:mechanical_press', {'facing': 'west'})
    for x, material in ((3, 'copper'), (2, 'iron'), (1, 'steel'), (0, 'aluminium')):
        b[(x, 1, 2)] = (f'esoterra_core:{material}_mechanical_press', {'facing': 'west', 'patina': 'none'})
    save_structure('machines/tiers', (5, 3, 5), b)


def block_pos_nbt(pos):
    return ('compound', {'X': ('int', pos[0]), 'Y': ('int', pos[1]), 'Z': ('int', pos[2])})


def gen_boiler_ponder():
    """A kiln under one corner of a 2x2 boiler, a steam engine on the boiler's north side and its shaft. The block
    entity data joins the four tanks into one boiler with the engine attached, as Create's own steam engine scene
    does, so the boiler's gauge shows and the engine's shaft knows its engine."""
    b = {}
    plate(b, 5, 'hearth')
    b[(3, 1, 3)] = kiln_state(chimney=False)
    controller = (3, 2, 3)
    for x in (3, 4):
        for z in (3, 4):
            pos = (x, 2, z)
            nbt = {'id': ('string', 'create:fluid_tank'), 'LastKnownPos': block_pos_nbt(pos), 'Luminosity': ('int', 0),
                   'Boiler': ('compound', {'Supply': ('float', 0.0), 'ActiveHeat': ('int', 0), 'PassiveHeat': ('byte', 0),
                                           'Engines': ('int', 1 if pos == controller else 0), 'Whistles': ('int', 0),
                                           'Update': ('byte', 0)})}
            if pos == controller:
                nbt.update({'Size': ('int', 2), 'Height': ('int', 1), 'Window': ('byte', 0),
                            'TankContent': ('compound', {'FluidName': ('string', 'minecraft:water'),
                                                         'Amount': ('int', 16000)})})
            else:
                nbt['Controller'] = block_pos_nbt(controller)
            b[pos] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'plain'}, nbt)
    # an engine on a wall faces away from its tank, with its shaft two blocks out (Create's SteamEngineBlock)
    b[(3, 2, 2)] = ('create:steam_engine', {'face': 'wall', 'facing': 'north', 'waterlogged': 'false'},
                    {'id': ('string', 'create:steam_engine'), 'ScrollValue': ('int', 0)})
    b[(3, 2, 0)] = ('create:powered_shaft', {'axis': 'x', 'waterlogged': 'false'},
                    {'id': ('string', 'create:powered_shaft'), 'Direction': ('int', 1),
                     'EnginePos': block_pos_nbt((0, 0, -2)), 'EnginePower': ('float', 0.0),
                     'EngineType': ('string', 'create:steam_engine')})
    # mud brick piers under the boiler's other corners, and logs for the Furnace
    for pier in ((4, 1, 3), (3, 1, 4), (4, 1, 4)):
        prop(b, pier, ('minecraft:mud_bricks', {}))
    woodpile(b, [(0, 4), (1, 4), (2, 4)], 'x')
    save_structure('kiln/boiler', (5, 4, 5), b)


def gen_crucible_ponder():
    """A crucible over a fed Blaze Burner, its lip to the west, turned by a creative motor through a shaft on its south
    side; a depot under the lip, and rough brass spilt beside it."""
    b = {}
    plate(b, 5, 'hearth')
    b[(2, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
    b[(2, 2, 2)] = ('esoterra_core:crucible', {'facing': 'west', 'formed': 'false'})
    b[(2, 2, 3)] = ('create:shaft', {'axis': 'z', 'waterlogged': 'false'})
    b[(2, 2, 4)] = ('create:creative_motor', {'facing': 'north'})
    b[(1, 1, 2)] = ('create:depot', {})
    b[(1, 1, 1)] = ('esoterra_core:rough_brass', {'layers': 3})
    # the motor on a block of mud brick, and a barrel with a lantern on it
    prop(b, (2, 1, 4), ('minecraft:mud_bricks', {}))
    prop(b, (4, 1, 3), barrel())
    prop(b, (4, 2, 3), lantern())
    save_structure('crucible/intro', (5, 4, 5), b)


def steel_tank(pos, fluid=None, amount=0, material='steel', window=True):
    """A one-block tank of this mod's {@code material}, its own controller, holding {@code amount} of {@code fluid}."""
    return (f'esoterra_core:{material}_fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window' if window else 'plain'},
            tank_nbt(pos, pos, 1, 1, fluid, amount, be=f'esoterra_core:{material}_fluid_tank', window=window))


def lone_tank_nbt(pos):
    """An empty one-block fluid tank, its own controller."""
    return {'id': ('string', 'create:fluid_tank'), 'LastKnownPos': block_pos_nbt(pos), 'Luminosity': ('int', 0),
            'Size': ('int', 1), 'Height': ('int', 1), 'Window': ('byte', 1),
            'TankContent': ('compound', {'FluidName': ('string', 'minecraft:empty'), 'Amount': ('int', 0)}),
            'Boiler': ('compound', {'Supply': ('float', 0.0), 'ActiveHeat': ('int', 0), 'PassiveHeat': ('byte', 0),
                                    'Engines': ('int', 0), 'Whistles': ('int', 0), 'Update': ('byte', 0)})}


def gen_tar_ponder():
    """A Furnace with a mechanical pump drawing off its back into a fluid tank, the pump turned by a cogwheel behind it
    (north), held by a bracket bolted to the floor, on a creative motor. Then a basin on a fed Blaze Burner, under a
    mechanical press turned by a creative motor behind it (east)."""
    b = {}
    plate(b, 5, 'hearth')
    b[(1, 1, 2)] = kiln_state()
    b[(2, 1, 2)] = ('create:mechanical_pump', {'facing': 'east', 'waterlogged': 'false'})
    b[(2, 1, 1)] = bracketed('create:cogwheel', 'create:metal_bracket')
    b[(3, 1, 1)] = ('create:creative_motor', {'facing': 'west'})
    b[(3, 1, 2)] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'}, lone_tank_nbt((3, 1, 2)))
    woodpile(b, [(0, 4), (1, 4), (2, 4)], 'x')
    prop(b, (4, 1, 4), barrel())
    prop(b, (4, 2, 4), lantern())
    save_structure('kiln/byproducts', (5, 3, 5), b)

    b = {}
    plate(b, 5, 'create')
    b[(2, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
    b[(2, 2, 2)] = ('create:basin', {'facing': 'down'})
    b[(2, 4, 2)] = ('create:mechanical_press', {'facing': 'east'})
    b[(3, 4, 2)] = ('create:creative_motor', {'facing': 'west'})
    for y in range(1, 4):  # a pillar holds the motor, and the press with it
        prop(b, (3, y, 2), ('create:andesite_casing', {}))
    save_structure('kiln/bakelite', (5, 5, 5), b)


def gen_heat_sink_ponder():
    """A Power Grid electric motor with a heat sink on top, and a fan behind the sink (north) blowing through its fins
    toward the camera, on a creative motor."""
    b = {}
    plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('powergrid:electric_motor', {'facing': 'east'})
    b[(2, 2, 2)] = ('esoterra_core:heat_sink', {'facing': 'down'})
    b[(2, 2, 1)] = ('create:encased_fan', {'facing': 'south'})
    b[(2, 2, 0)] = ('create:creative_motor', {'facing': 'south'})
    # casings under the fan and its motor, and a lamp
    prop(b, (2, 1, 1), ('create:andesite_casing', {}))
    prop(b, (2, 1, 0), ('create:andesite_casing', {}))
    lamp_post(b, 0, 4)
    save_structure('heat_sink/intro', (5, 4, 5), b)


def gen_cooling_ponder():
    """Friction heat: a creative motor turning an aluminium gearbox through aluminium shafts, a heat sink on the
    gearbox, and behind it (north) two fans blowing toward the camera, one at the gearbox and one through the sink, each
    on a creative motor. Water cooling: an aluminium gearbox on a creative motor with a water cooler on top; a pump
    draws its warm water east into a panel of six radiators, three columns two high standing across x with a fan under
    each column on a creative motor set in the floor, and a second pump brings the cold water back over the top into
    the cooler. Each pump is turned by a cogwheel beside it on a creative motor."""
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    for x in (1, 3, 4):
        b[(x, 1, 2)] = ('esoterra_core:aluminium_shaft', {'axis': 'x'})
    b[(2, 1, 2)] = ('esoterra_core:aluminium_gearbox', {'axis': 'y'})
    b[(2, 2, 2)] = ('esoterra_core:heat_sink', {'facing': 'down'})
    for y in (1, 2):
        b[(2, y, 1)] = ('create:encased_fan', {'facing': 'south'})
        b[(2, y, 0)] = ('create:creative_motor', {'facing': 'south'})
    save_structure('friction_heat/intro', (5, 4, 5), b)

    # the loop in aluminium, which holds warm water and goes with the cooler and the radiators
    def pipe(*sides):
        return axis_pipe('esoterra_core:aluminium_fluid_pipe', *sides)
    b = {}
    plate(b, 7, 'plant')
    b[(0, 1, 3)] = ('create:creative_motor', {'facing': 'east'})
    b[(1, 1, 3)] = ('esoterra_core:aluminium_gearbox', {'axis': 'y'})
    b[(1, 2, 3)] = ('esoterra_core:water_cooler', {'facing': 'down'})
    # warm water out of the cooler's side and east into the panel
    b[(2, 2, 3)] = pipe('east', 'west')
    b[(3, 2, 3)] = ('esoterra_core:aluminium_mechanical_pump', {'facing': 'east', 'waterlogged': 'false'})
    b[(3, 2, 2)] = ('create:cogwheel', {'axis': 'x'})
    b[(2, 2, 2)] = ('create:creative_motor', {'facing': 'east'})
    b[(4, 2, 3)] = pipe('east', 'west')
    for y in (2, 3):
        for z in (2, 3, 4):
            b[(5, y, z)] = ('esoterra_core:radiator', {'axis': 'x'})
    for z in (2, 3, 4):
        b[(5, 1, z)] = ('create:encased_fan', {'facing': 'up'})
        b[(5, 0, z)] = ('create:creative_motor', {'facing': 'up'})
    # cold water back out of the panel's top row and over into the top of the cooler
    b[(4, 3, 3)] = ('esoterra_core:aluminium_mechanical_pump', {'facing': 'west', 'waterlogged': 'false'})
    b[(4, 3, 4)] = ('create:cogwheel', {'axis': 'x'})
    b[(3, 3, 4)] = ('create:creative_motor', {'facing': 'east'})
    b[(3, 3, 3)] = pipe('east', 'west')
    b[(2, 3, 3)] = pipe('east', 'west')
    b[(1, 3, 3)] = pipe('east', 'down')
    lamp_post(b, 0, 6)
    save_structure('water_cooling/intro', (7, 5, 7), b)


# ------------------------------------------------------------------------------------------------ fluids (stage 2)

# pipes, pumps and tanks come in brass, iron, steel and aluminium, and since 0.127.0 nickel, the only metal fluorine
# leaves be (FluidHeat.attacks). Copper ones are Create's own. Brass pipes are thin, and iron rusts
# (FluidPartMaterial). Glass pipes went in 0.51.0 (Taran)
FLUID_MATERIALS = ['brass', 'iron', 'steel', 'aluminium', 'nickel']
PUMP_MATERIALS = ['brass', 'iron', 'steel', 'aluminium', 'nickel']
# Power Grid's electric pump in each metal with a pump but brass, whose went in 0.26.0: the Brass Mechanical Pump sets its
# own flow instead (Taran); nor nickel, whose pump is turned by an iron cog
ELECTRIC_PUMP_MATERIALS = [m for m in PUMP_MATERIALS if m not in ('brass', 'nickel')]
TANK_MATERIALS = ['brass', 'iron', 'steel', 'aluminium', 'nickel']
# the cog that turns each metal's pump: its own, but nickel's, which has none (FluidPartMaterial.kinetic)
PUMP_COGS = {'nickel': 'iron'}
# iron's rust, a stage at a time, as its pipes, pumps and tanks are drawn (FluidPartModels.rust)
RUST_STAGES = ['exposed', 'weathered', 'rusted']
# the molten metals and how hot each is (FluidHeat), in MoltenMetal's order: a sand mold's item model picks each metal's
# look by its place (gen_molds); MoltenMetal.java holds the rest
MOLTEN = [('iron', 'blazing'), ('gold', 'searing'), ('copper', 'searing'), ('zinc', 'hot'), ('brass', 'searing'),
          ('steel', 'blazing'), ('netherite', 'blazing'), ('aluminium', 'hot'),
          # tin and lead (0.45.0, gen_metals), what they make, and their alloy solder
          ('tin', 'warm'), ('lead', 'warm'), ('bronze', 'searing'), ('solder', 'warm'),
          # the blast furnace's pig iron (0.53.0, gen_blast_furnace): it melts well under iron
          ('pig_iron', 'searing'),
          # the old metals (0.121.0, gen_old_metals): silver, won from lead in a cupel; antimony, freed from stibnite
          # by iron; bismuth, native in the tin lodes
          ('silver', 'searing'), ('antimony', 'hot'), ('bismuth', 'warm'),
          # the light metals (0.122.0, gen_earths): split out of their molten chlorides by the Electrolyser
          ('magnesium', 'hot'), ('calcium', 'hot'), ('strontium', 'hot'), ('barium', 'hot'),
          # the refinery leftovers (0.124.0, gen_refinery): gallium melts in the hand, and cadmium, indium and thallium
          # well under lead
          ('gallium', 'warm'), ('cadmium', 'warm'), ('indium', 'warm'), ('thallium', 'warm'),
          # the hard metals (0.127.0, gen_hard_metals): nickel, laid down as pellets out of its carbonyl, and nichrome,
          # nickel with a quarter of chromium, both melting Blazing
          ('nickel', 'blazing'), ('nichrome', 'blazing'),
          # the pegmatites (0.128.0, gen_pegmatites): lithium, split out of its molten chloride, melting at 180 C
          ('lithium', 'warm'),
          # the rare earths (0.129.0, gen_rare_earths): the four cast out of the Electrolyser's melt of their oxides,
          # melting between 795 and 1,024 C
          ('lanthanum', 'hot'), ('cerium', 'hot'), ('praseodymium', 'hot'), ('neodymium', 'hot'),
          # the uranium ores (0.131.0, gen_uranium): uranium, cast from the derby the reduction can leaves, melting at
          # 1,132 C
          ('uranium', 'searing')]
# Create's blocks that hold or carry fluid: copper, so rated Hot
CREATE_FLUID_BLOCKS = ['create:fluid_pipe', 'create:encased_fluid_pipe', 'create:glass_fluid_pipe',
                       'create:mechanical_pump', 'create:smart_fluid_pipe', 'create:fluid_valve', 'create:fluid_tank',
                       'create:spout', 'create:item_drain', 'powergrid:electric_pump']


def tank_nbt(pos, controller, width, height, fluid=None, amount=0, be='create:fluid_tank', window=True):
    """One block of a fluid tank, Create's or (by its block entity id {@code be}) one of this mod's: the controller
    holds the size, contents and whether it has windows, the others point to it."""
    nbt = {'id': ('string', be), 'LastKnownPos': block_pos_nbt(pos), 'Luminosity': ('int', 0)}
    if pos != controller:
        nbt['Controller'] = block_pos_nbt(controller)
        return nbt
    nbt.update({'Size': ('int', width), 'Height': ('int', height), 'Window': ('byte', 1 if window else 0),
                'TankContent': ('compound', {'FluidName': ('string', fluid or 'minecraft:empty'),
                                             'Amount': ('int', amount)}),
                'Boiler': ('compound', {'Supply': ('float', 0.0), 'ActiveHeat': ('int', 0), 'PassiveHeat': ('byte', 0),
                                        'Engines': ('int', 0), 'Whistles': ('int', 0), 'Update': ('byte', 0)})})
    return nbt


def gen_electrolysis_ponder():
    """An Electrolyser on the west side of a basin (toward the camera), still without its electrodes, a creative
    voltage source north of it to wire it to and a heat sink on top of it. Then a vat: a 2x2 tank two high on a layer of andesite scaffolding, its windows shut as a
    standing vat's are, two Electrolysers on its west side (toward the camera) with a creative voltage source below
    them, a chest beside the scaffolding and two pipes on top."""
    b = {}
    plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('create:basin', {'facing': 'down'})
    b[(1, 1, 2)] = ('esoterra_core:electrolyser', {'facing': 'east', 'anode': 'false', 'cathode': 'false'})
    b[(1, 1, 0)] = ('powergrid:creative_voltage_source', {'facing': 'west'})
    b[(1, 2, 2)] = ('esoterra_core:heat_sink', {'facing': 'down'})
    lamp_post(b, 0, 4)
    save_structure('electrolysis/basin', (5, 4, 5), b)

    b = {}
    plate(b, 5, 'plant')
    controller = (1, 2, 1)
    for x in (1, 2):
        for z in (1, 2):
            b[(x, 1, z)] = ('create:andesite_scaffolding', {'distance': 0, 'bottom': 'false', 'waterlogged': 'false'})
            for y in (2, 3):
                b[(x, y, z)] = ('create:fluid_tank', {'top': 'true' if y == 3 else 'false',
                                                      'bottom': 'true' if y == 2 else 'false', 'shape': 'plain'},
                                tank_nbt((x, y, z), controller, 2, 2, window=False))
    # facing east: their electrodes reach east into the tank
    for z in (1, 2):
        b[(0, 3, z)] = ('esoterra_core:electrolyser', {'facing': 'east', 'anode': 'true', 'cathode': 'true'})
    b[(0, 1, 0)] = ('powergrid:creative_voltage_source', {'facing': 'west'})
    b[(0, 1, 2)] = ('minecraft:chest', {'facing': 'west', 'type': 'single', 'waterlogged': 'false'})
    # pulling out what the vat makes (0.28.0)
    b[(0, 1, 1)] = ('create:andesite_funnel', {'facing': 'west', 'extracting': 'true', 'powered': 'false',
                                               'waterlogged': 'false'})
    b[(1, 4, 1)] = axis_pipe('esoterra_core:steel_fluid_pipe', 'up', 'down')
    b[(2, 4, 2)] = axis_pipe('esoterra_core:steel_fluid_pipe', 'up', 'down')
    lamp_post(b, 0, 4)
    save_structure('electrolysis/vat', (5, 5, 5), b)


def gen_stage4_ponder():
    """A Furnace with planks in it, a spark plug on its north side (toward the camera) and a creative voltage source to
    wire it to. A Furnace (cased in steel in the scene) on a pipe that turns up into it from a pump behind it, which
    draws from a tank; the pump turned by a bracketed cogwheel on its south side, on a creative motor. A vat of four
    copper tanks two high on andesite scaffolding, its windows shut as a standing vat's are, a copper mixer in its vat
    form on its north side, turned through its cog by a bracketed cogwheel beside it on a creative motor. A Pressurizer over a Blaze Burner on a stand, geared up from a creative motor through a
    steel gearbox and a steel large cogwheel to the small steel cogwheel on its shaft at its west side, the gearbox and
    motor on stands of their own so the large cogwheel clears the floor, and a pipe to its vessel's west side."""
    b = {}
    plate(b, 5, 'hearth')
    b[(2, 1, 2)] = kiln_state()
    b[(2, 1, 1)] = ('esoterra_core:spark_plug', {'facing': 'south'})
    b[(4, 1, 1)] = ('powergrid:creative_voltage_source', {'facing': 'west'})
    woodpile(b, [(1, 4), (2, 4), (3, 4)], 'x')
    save_structure('spark_plug/intro', (5, 3, 5), b)

    b = {}
    plate(b, 5, 'plant')
    b[(2, 2, 2)] = kiln_state()
    b[(2, 1, 2)] = axis_pipe('esoterra_core:steel_fluid_pipe', 'east', 'up')
    b[(3, 1, 2)] = ('esoterra_core:steel_mechanical_pump', {'facing': 'west', 'waterlogged': 'false'})
    b[(3, 1, 3)] = bracketed('create:cogwheel', 'create:metal_bracket')
    b[(4, 1, 3)] = ('create:creative_motor', {'facing': 'west'})
    b[(4, 1, 2)] = steel_tank((4, 1, 2))
    lamp_post(b, 0, 4)
    save_structure('steel_furnace/intro', (5, 4, 5), b)

    b = {}
    plate(b, 5, 'plant')
    controller = (2, 2, 2)
    for x in (2, 3):
        for z in (2, 3):
            b[(x, 1, z)] = ('create:andesite_scaffolding', {'distance': 0, 'bottom': 'false', 'waterlogged': 'false'})
            for y in (2, 3):
                b[(x, y, z)] = ('create:fluid_tank', {'top': 'true' if y == 3 else 'false',
                                                      'bottom': 'true' if y == 2 else 'false', 'shape': 'plain'},
                                tank_nbt((x, y, z), controller, 2, 2, window=False))
    # the mixer faces the vat; a cog beside it turns its cog, bracketed to a casing under it and driven by a motor on
    # another
    b[(2, 2, 1)] = ('esoterra_core:copper_vat_mixer', {'facing': 'south', 'patina': 'none'})
    b[(1, 2, 1)] = bracketed('create:cogwheel', 'create:metal_bracket', axis='z')
    b[(1, 2, 0)] = ('create:creative_motor', {'facing': 'south'})
    b[(1, 1, 1)] = ('create:andesite_casing', {})
    b[(1, 1, 0)] = ('create:andesite_casing', {})
    lamp_post(b, 4, 0)
    save_structure('vat/mixer', (5, 4, 5), b)

    # the Pressurizer faces north, its dial to the camera, over a Blaze Burner; its shaft is driven from its west side
    # by a small cog, which a large cog behind it turns at twice a creative motor's speed through a gearbox; a pipe
    # comes in at its vessel's west side (the scene puts out the vessel's nozzle to it as it shows the pipe)
    b = {}
    plate(b, 5, 'plant')
    for stand in ((2, 1, 2), (0, 1, 3), (0, 1, 4)):
        b[stand] = ('create:industrial_iron_block', {})
    b[(2, 2, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
    b[(2, 3, 2)] = ('esoterra_core:pressurizer', {'facing': 'north', 'vessel': 'true'})
    b[(2, 4, 2)] = ('esoterra_core:pressurizer_vessel', {d: 'false' for d in ('north', 'east', 'south', 'west')})
    b[(1, 3, 2)] = ('esoterra_core:steel_cogwheel', {'axis': 'x'})
    b[(1, 2, 3)] = ('esoterra_core:steel_large_cogwheel', {'axis': 'x'})
    b[(0, 2, 3)] = ('esoterra_core:steel_gearbox', {'axis': 'y'})
    b[(0, 2, 4)] = ('create:creative_motor', {'facing': 'north'})
    for x in (0, 1):
        b[(x, 4, 2)] = axis_pipe('esoterra_core:steel_fluid_pipe', 'east', 'west')
    lamp_post(b, 4, 0)
    save_structure('pressurizer/intro', (5, 5, 5), b)


def pipe_name(m):
    return f'{m}_fluid_pipe'


def windowed_pipe_name(m):
    """A straight length of a metal's pipe with a window in it, which a wrench makes of the pipe and back, as Create's
    glass pipe of its copper one (Taran, 0.106.0). It has no item: it drops its pipe."""
    return f'{m}_windowed_fluid_pipe'


def pump_name(m):
    return f'{m}_mechanical_pump'


def electric_pump_name(m):
    return f'{m}_electric_pump'


def tank_name(m):
    return f'{m}_fluid_tank'


def fluid_blocks(material):
    """Every pipe, pump (mechanical and electric) and tank of one material."""
    names = [pipe_name(material)]
    if material in PUMP_MATERIALS:
        names.append(pump_name(material))
    if material in ELECTRIC_PUMP_MATERIALS:
        names.append(electric_pump_name(material))
    if material in TANK_MATERIALS:
        names.append(tank_name(material))
    return [f'esoterra_core:{n}' for n in names]


def rated_fluid_blocks(material):
    """Every pipe, windowed pipe, pump and tank of one material: what holds as hot a fluid as its metal does."""
    return fluid_blocks(material) + [f'esoterra_core:{windowed_pipe_name(material)}']


def fluid_pickaxe_blocks():
    """The metal pipes, windowed pipes, pumps and tanks and the rest of the fluid blocks a pickaxe mines."""
    metal = [b for m in FLUID_MATERIALS for b in rated_fluid_blocks(m)]
    metal += [f'esoterra_core:{engine_name(m)}' for m in ENGINE_MATERIALS]
    return (metal + ['esoterra_core:steel_block', 'esoterra_core:aluminium_block', 'esoterra_core:crucible']
            + [f'esoterra_core:{b}' for b in WEATHERED_METAL_BLOCKS['steel']]
            + [f'esoterra_core:rough_{m}' for m, _ in MOLTEN] + PVC_BLOCKS)


# PVC pipes and the corner pieces between them
PVC_BLOCKS = ['esoterra_core:pvc_pipe', 'esoterra_core:pvc_pipe_corner']



# Create's copper fluid textures, stored as palettes and rows of palette indices (tools/create_fluid_textures.json),
# so pipes, pumps and tanks in other materials are Create's own drawing in other colours
CREATE_FLUID_TEXTURES = json.load(open(os.path.join(ROOT, 'tools', 'create_fluid_textures.json')))
INDEX_CHARS = '0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ'
# Create's copper, darkest to lightest; the shadows inside its pipe ends, darkest last; and vanilla's glass, in the
# tank windows, also darkest to lightest
COPPER_RAMP = [(144, 73, 49), (154, 80, 56), (167, 90, 64), (178, 98, 71), (194, 107, 76), (200, 116, 86),
               (214, 123, 91), (227, 130, 108)]
COPPER_SHADOWS = [(121, 59, 43), (91, 41, 36), (61, 22, 30)]
GLASS = [(123, 174, 183), (139, 193, 205), (168, 208, 217), (208, 234, 233)]
# a tank's sprites; the last is the vat sheet (vat_sheet), drawn here in Create's copper and taken with the rest
TANK_SPRITES = ['', '_top', '_inner', '_window', '_window_single', '_connected', '_top_connected', '_inner_connected',
                '_vat']
# every copper texture of Create's pipes, glass pipe, pump and tank; each weathers (FluidPartModels.COPPER_SPRITES)
COPPER_SPRITES = ['pipes', 'pipes_connected', 'glass_fluid_pipe', 'pump'] + ['fluid_tank' + s for s in TANK_SPRITES]
# Create's andesite and brass machine textures, stored the same way (tools/create_machine_textures.json), which every
# machine tier takes in its own colours
CREATE_MACHINE_TEXTURES = json.load(open(os.path.join(ROOT, 'tools', 'create_machine_textures.json')))
# Power Grid's electric pump texture, stored the same way (tools/powergrid_textures.json), in Create's copper
POWERGRID_TEXTURES = json.load(open(os.path.join(ROOT, 'tools', 'powergrid_textures.json')))


def create_texture(name):
    if name in OWN_COPPER_TEXTURES:
        return OWN_COPPER_TEXTURES[name]()
    t = next(textures[name] for textures in (CREATE_FLUID_TEXTURES, CREATE_MACHINE_TEXTURES, POWERGRID_TEXTURES)
             if name in textures)
    return [[tuple(t['palette'][INDEX_CHARS.index(c)]) for c in row] for row in t['rows']]


def vat_sheet():
    """What a standing vat adds to its tanks, drawn in Create's copper so every tank metal, patina and rust takes it
    in its own colours (VatParts): the manway door's plate in the top left, a disc ten pixels across with its rows as
    wide as the model's, a raised rim lit from the top left and a bolt between each arm of the handle; the legs' strip
    beside it, light to dark across; the handle's hub, a round boss with a nut, under the plate; and down the right the
    single colours of the hinges and flange, the plate's edge, braces and outlet, the lever, the handle and hub, the
    outlet's mouth, the feet and the gasket round the door, each two pixels high so it holds at a distance. The rest
    is dark, which the plate's edge fades into."""
    r, s = COPPER_RAMP, COPPER_SHADOWS
    px = [[r[1]] * 16 for _ in range(16)]

    def inside(x, y):
        if not (0 <= y < 10):
            return False
        across = y + .5 - 5
        half = int(math.floor(math.sqrt(25 - across * across) + .5))  # VatParts.halfWidth, rounding halves up
        return 5 - half <= x < 5 + half
    for y in range(10):
        for x in range(10):
            if not inside(x, y):
                continue
            light = (x + .5 - 5) + (y + .5 - 5)
            if not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[y][x] = r[7] if light < 0 else r[1]
            else:
                px[y][x] = r[5] if light < -3 else r[3] if light > 3 else r[4]
    for x, y in ((2, 2), (7, 2), (2, 7), (7, 7)):
        px[y][x], px[y + 1][x] = r[7], s[0]
    hub = ((4, 7, 7, 4), (7, 6, 5, 5), (7, 5, 3, 3), (4, 4, 3, 2))
    for y, row in enumerate(hub):
        for x, i in enumerate(row):
            px[10 + y][x] = r[i]
    for y in range(16):
        px[y][10:13] = [r[6], r[4], r[2]]
        px[y][13:16] = [(r[1], r[3], r[5], r[7], s[2], r[0], s[1], r[0])[y // 2]] * 3
    return [[c + (255,) for c in row] for row in px]


# copper textures drawn here, which take other metals' colours as Create's own do
OWN_COPPER_TEXTURES = {'fluid_tank_vat': vat_sheet}


def ramp(palette, t):
    """A point along a palette from its dark through its base to its light."""
    base, dark, light = palette[:3]
    t = max(0.0, min(1.0, t))
    return mix(dark, base, t * 2) if t < 0.5 else mix(base, light, t * 2 - 1)


def recolour(name, material, seed, greys=True):
    """Create's copper texture `name` in another metal, a weathered copper or a rusting iron: each copper shade moves
    to the same place along the material's palette, and the shadows in the pipe ends darken its dark. Window glass,
    black and anything else stays as it is, and so does the pump's grey cog in weathered copper; in the other metals
    the cog is the metal's own, darker, unless `greys` is off (the electric pump's grey motor). A palette's specks
    (patina on copper) dot it; iron and steel rust in patches over the metal (rust_patches)."""
    rows = create_texture(name)
    rnd = random.Random(seed)
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    palette = PALETTES[material]
    metal = set()
    for y, row in enumerate(rows):
        for x, px in enumerate(row):
            rgb, a = px[:3], px[3]
            col = px
            if a and rgb in COPPER_RAMP:
                i = COPPER_RAMP.index(rgb)
                t = i / (len(COPPER_RAMP) - 1)
                c = ramp(palette, t)
                if palette[3] and rnd.random() < 0.1:
                    c = mix(c, palette[3], 0.6)
                col = c + (255,)
                metal.add((x, y))
            elif a and rgb in COPPER_SHADOWS:
                k = COPPER_SHADOWS.index(rgb)
                col = mix((0, 0, 0), palette[1], (0.82, 0.6, 0.4)[k]) + (255,)
            elif a and greys and rgb not in GLASS and max(rgb) - min(rgb) < 20 and max(rgb) > 40 \
                    and 'copper' not in material:
                t = (sum(rgb) / 3 - 90) / 90
                col = mix(mix((0, 0, 0), palette[1], 0.7), mix(palette[1], palette[0], 0.5), max(0.0, min(1.0, t))) \
                    + (255,)
                metal.add((x, y))
            img.putpixel((x, y), col)
    return rust_patches(img, material, seed, lambda x, y: (x, y) in metal)


def bracket_texture(kind, stage, seed):
    """Create's bracket ('bracket') or its plate ('bracket_plate') in a wood, a metal or a weathering stage: each shade of
    the wood in Create's wooden bracket, or of the metal in its metal one, moves to the same place along the material's
    palette; the bolts on wooden brackets, and the black of the hole, stay as they are. Wood gets a little grain,
    weathered copper its specks and iron and steel their patches of rust (rust_patches)."""
    wood = stage in WOODS
    rows = create_texture(f'{kind}_{"wooden" if wood else "metal"}')
    palette = PALETTES[stage]
    rnd = random.Random(seed)

    def is_material(rgb):
        return max(rgb) - min(rgb) > 20 if wood else max(rgb) > 40 and max(rgb) - min(rgb) < 20

    shades = [sum(px[:3]) for row in rows for px in row if px[3] and is_material(px[:3])]
    low, high = min(shades), max(shades)
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, px in enumerate(row):
            col = px
            if px[3] and is_material(px[:3]):
                t = 0.1 + 0.85 * (sum(px[:3]) - low) / max(1, high - low)
                if wood:
                    t += rnd.uniform(-0.05, 0.05) - (0.1 if (x + y // 3) % 7 == 0 else 0)
                c = ramp(palette, t)
                if palette[3] and rnd.random() < 0.12:
                    c = mix(c, palette[3], 0.6)
                col = c + (255,)
            img.putpixel((x, y), col)
    return rust_patches(img, stage, seed, lambda x, y: rows[y][x][3] and is_material(rows[y][x][:3]))


# polished brass, darkest to brightest, which brass shafts, cogs, gearboxes, chain drives and brackets are drawn in:
# shinier than the brass palette's three shades, as a clock's works are kept (Taran, 0.23.0). Drawn clean since 0.26.0
# (Taran): smooth bevels and plain polished plates, no engraving, rosettes or rubies
BRASS_SHINE = [(0x4A, 0x2A, 0x08), (0x7A, 0x4C, 0x12), (0xA6, 0x70, 0x22), (0xCC, 0x98, 0x38), (0xE6, 0xB8, 0x52),
               (0xF6, 0xD8, 0x7E), (0xFF, 0xF2, 0xC0)]


def along(colours, t):
    """A point along a list of colours, darkest first."""
    t = max(0.0, min(1.0, t)) * (len(colours) - 1)
    i = min(int(t), len(colours) - 2)
    return mix(colours[i], colours[i + 1], t - i)


def shine(t):
    return along(BRASS_SHINE, t)


def polish(x, y):
    """Polished brass's soft fall of light across a face, brighter toward its upper left."""
    return 0.06 * (1 - (x + y) / 15)


def brass_clockwork_texture(seed):
    """The polished brass of the clockwork shafts, cogs and brackets. Columns 0-2 are the arbor, lit on one side and
    shaded on the other so the slender rod reads as round; 3-6 by 0-3 is a hub's face, a polished boss round the
    arbor; 3-6 by 4-7 a hub's banded side; the rest is smooth polished brass for rims, spokes, teeth and bridges."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shine(0.6 + polish(x, y) + rnd.uniform(-0.015, 0.015)) + (255,))
    for y in range(16):
        for x, t in ((0, 0.92), (1, 0.64), (2, 0.32)):
            img.putpixel((x, y), shine(t + rnd.uniform(-0.01, 0.01)) + (255,))
    for y in range(4):
        for x in range(3, 7):
            img.putpixel((x, y), shine(0.34 if x in (3, 6) or y in (0, 3) else 0.78) + (255,))
    for y in range(4, 8):
        for x in range(3, 7):
            img.putpixel((x, y), shine((0.3, 0.88, 0.66, 0.32)[y - 4]) + (255,))
    return img


# rough metal: base, dark, light. Iron and steel set grey, zinc a little green as Create's is, netherite near black


# Each metal's block is drawn as that metal is worked (gen_metal_blocks): steel as tread plate, aluminium polished,
# bronze beaten by hand and titanium faced on a lathe. (0.52.2 had drawn them from vanilla's and Create's storage blocks
# in the metals' colours; Taran asked for them to be unique.) Tin and lead have 0.52.2's drawings back, vanilla copper's
# riveted plate and netherite's frame (its purple flecks left out) in their colours: Taran, on 0.61.1's rolled tin and
# lead, "make lead and tin blocks be the 'until now' textures". (drawing, how much of its hue varies with it, None for
# as much as the metal's own colour allows, and its contrast)
RESTYLED_METAL_BLOCKS = {'tin': ('minecraft:block/copper_block', None, 1.0),
                         'lead': ('minecraft:block/netherite_block', 0.2, 1.0)}


def metal_block_texture(metal):
    """Block of a metal: its own drawing (gen_metal_blocks) in the metal's colours, or for tin and lead 0.52.2's
    (RESTYLED_METAL_BLOCKS)."""
    import gen_colours
    import gen_metal_blocks
    if metal in RESTYLED_METAL_BLOCKS:
        drawing, hue, contrast = RESTYLED_METAL_BLOCKS[metal]
        return gen_colours.restyle(gen_colours.texture(drawing), PALETTES[metal][0], contrast, hue)
    base, dark, light = PALETTES[metal][:3]
    return gen_metal_blocks.texture(metal, base, dark, light)


# The steel block's weathered stage, and the waxed twins of both stages. 0.65.0 added them after Taran asked to "add
# weathered versions of steel and titanium blocks". Steel rusts only while wet, and only to this one stage, its first
# spots, as far as steel ever rusts (WeatheringMetalBlock). Titanium blocks tint with heat instead, since 0.68.0
# (gen_tinted_titanium_blocks).
WEATHERED_METAL_BLOCKS = {'steel': ('exposed_steel_block', 'waxed_steel_block', 'waxed_exposed_steel_block')}
# Each weathered block has four looks, picked at random per block as the ores' are (0.44.1). That way a floor or wall
# of them doesn't repeat one block's rust as a grid. Each look has the same amount of rust, moved about (each look's
# seed).
WEATHERED_LOOKS = {'steel': (11, 3, 83, 13)}


def weathered_metal_block_texture(metal, look=0):
    """The weathered stage of a steel block, in one of its looks. It is steel's tread plate in exposed steel's colours,
    spotted with rust as exposed steel parts are (rust_patches). The rust gathers in the shadows under its bars."""
    import gen_metal_blocks
    seed = WEATHERED_LOOKS[metal][look]
    base, dark, light = PALETTES['exposed_steel'][:3]
    return rust_patches(gen_metal_blocks.texture('steel', base, dark, light), 'exposed_steel', seed, cover=0.22)


def soft_patches(img, colour, seed, cover, strong, faint, cells=((5, 0.7), (2, 0.3))):
    """Soft noise-placed patches of colour over a texture, in place.

    Each patched pixel takes the patch colour at its own lightness. Nothing is painted darker than the face under it,
    so the drawing beneath still shows through."""
    px = img.load()
    noise = periodic_noise(16, 16, random.Random(seed), cells)
    ordered = sorted(v for row in noise for v in row)
    cut = ordered[int(len(ordered) * (1 - cover))]
    span = ordered[-1] - cut
    for y in range(16):
        for x in range(16):
            if noise[y][x] > cut:
                col = px[x, y][:3]
                k = luma(col) / max(1, luma(colour))
                target = tuple(clamp(c * k + .5) for c in colour)
                px[x, y] = mix(col, target, strong if noise[y][x] - cut > 0.4 * span else faint) + (255,)
    return img


def gen_weathered_metal_blocks():
    """The weathered steel block in its four looks, and the waxed twins. A waxed block shows its stage's models."""
    for metal, (weathered, waxed, waxed_weathered) in WEATHERED_METAL_BLOCKS.items():
        looks = [weathered + (f'_{n}' if n else '') for n in range(len(WEATHERED_LOOKS[metal]))]
        for n, look in enumerate(looks):
            save_png(weathered_metal_block_texture(metal, n), asset('textures', 'block', look + '.png'))
            write_json(asset('models', 'block', look + '.json'),
                       {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{look}'}})
        for name, models in ((weathered, looks), (waxed, [f'{metal}_block']), (waxed_weathered, looks)):
            write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{models[0]}'})
            variants = [{'model': f'esoterra_core:block/{m}'} for m in models]
            write_json(asset('blockstates', name + '.json'), {'variants': {'': variants if len(variants) > 1 else variants[0]}})
            write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))


# The titanium block's temper colours (0.68.0). Taran: "Titanium should weather with heat instead and have three
# stages, each a different color". Beside heat, or fired in a Furnace, a block of titanium turns gold at Hot, purple at
# Searing and blue at Blazing for good, as plating and parts do (TitaniumBlock, Tints). Each colour has four looks,
# picked at random per block as the ores' are (0.44.1). The next colour's soft patches are moved about by each look's
# seed.
TINTED_TITANIUM_LOOKS = (9, 4, 12, 20)


def tinted_titanium_blocks():
    return [f'esoterra_core:{prefix}titanium_block' for prefix in TINT_PREFIXES.values() if prefix]


def tinted_titanium_block_texture(prefix, look=0):
    """A block of titanium in a temper colour, in one of its looks.

    It is the lathe face drawn in that colour's palette, the one plating and parts take theirs from: two fifths of the
    way from titanium's grey to the full colour. Soft patches of the next colour lie over a fifth of it, as real temper
    colours run into each other."""
    import gen_metal_blocks
    base, dark, light, speck = PALETTES[prefix + 'titanium']
    img = gen_metal_blocks.texture('titanium', base, dark, light)
    return soft_patches(img, speck, TINTED_TITANIUM_LOOKS[look] * 31 + len(prefix), 0.22, 0.45, 0.22)


def gen_tinted_titanium_blocks():
    """The gold, purple and blue titanium blocks, each in its four looks, and a Furnace firing any titanium block to a
    deeper colour, as it fires plating: gold at Hot, purple at Searing and blue at Blazing."""
    for prefix in list(TINT_PREFIXES.values())[1:]:
        name = f'{prefix}titanium_block'
        looks = [name + (f'_{n}' if n else '') for n in range(len(TINTED_TITANIUM_LOOKS))]
        for n, look in enumerate(looks):
            save_png(tinted_titanium_block_texture(prefix, n), asset('textures', 'block', look + '.png'))
            write_json(asset('models', 'block', look + '.json'),
                       {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{look}'}})
        write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{looks[0]}'})
        write_json(asset('blockstates', name + '.json'),
                   {'variants': {'': [{'model': f'esoterra_core:block/{look}'} for look in looks]}})
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    tints = list(TINT_PREFIXES.values())
    heats = [None, 'hot', 'searing', 'blazing']
    for i, prefix in enumerate(tints):
        for j in range(i + 1, len(tints)):
            path = f'{tints[j]}titanium_block' + (f'_from_{prefix[:-1]}' if prefix else '')
            firing(path, item(f'esoterra_core:{prefix}titanium_block'), f'esoterra_core:{tints[j]}titanium_block', heats[j], 400)


# a model drawn facing down, turned to each facing: x 90 turns its base to the south, then y turns it round
# (DownModelShapes.turn)
DOWN_TURNS = {'down': {}, 'up': {'x': 180}, 'south': {'x': 90}, 'west': {'x': 90, 'y': 90},
              'north': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 270}}


def heat_sink_fin_texture(seed):
    """Extruded aluminium fins, ribbed along their length as extrusions are: rows 0 to 5 are a fin's side, lit along
    its rounded edge at the top, then two ribs, each lit over a groove, darkening down to the root where it meets the
    base; column 14 is a fin's sawn end and column 15 its edge, seen from above. The sides repeat on down for the
    particles."""
    palette = PALETTES['aluminium']
    rnd = random.Random(seed)
    depth = (0.96, 0.7, 0.46, 0.62, 0.36, 0.16)
    streak = [rnd.uniform(-0.04, 0.04) for _ in range(16)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.uniform(-0.03, 0.03)
            if x == 15:
                t = 0.88 + n
            elif x == 14:
                t = (0.98, 0.8, 0.72, 0.64, 0.52, 0.3)[y % 6] + n
            else:
                t = depth[y % 6] + streak[x] + n
            img.putpixel((x, y), ramp(palette, t) + (255,))
    return img


def heat_sink_base_texture(seed):
    """The Heat Sink's base plate, drawn as its top (columns 2 to 13, rows 2 to 13): a ledge two pixels deep in front
    of the fins and behind them, each with a pair of bolt heads, and between them the shadowed floor of the
    extrusion, seen only in the channels between the fins. Rows 14 and 15 are its edge: a lit chamfer over a grey
    thermal pad where it is bolted to what it cools."""
    palette = PALETTES['aluminium']
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.uniform(-0.03, 0.03)
            if y == 14:
                col = ramp(palette, 0.82 + n)
            elif y == 15:
                col = mix((0x4E, 0x54, 0x5E), (0x6A, 0x70, 0x7A), 0.5 + n * 4)
            elif y in (2, 3, 12, 13):
                col = ramp(palette, (0.74 if y in (2, 12) else 0.58) + n)
            else:
                col = ramp(palette, 0.26 + n)
            img.putpixel((x, y), col + (255,))
    # the bolts: steel heads, a glint on the upper left
    steel = PALETTES['steel']
    for bx, by in ((3, 2), (11, 2), (3, 12), (11, 12)):
        for (dx, dy), col in (((0, 0), palette[2]), ((1, 0), ramp(steel, 0.8)), ((0, 1), ramp(steel, 0.7)),
                              ((1, 1), ramp(steel, 0.25))):
            img.putpixel((bx + dx, by + dy), col + (255,))
    return img


# the Heat Sink's six fins, a pixel thick and a pixel apart across its base, half a pixel off the grid so it is centred
HEAT_SINK_FINS = [2.5 + 2 * i for i in range(6)]


def heat_sink_model():
    """Drawn bolted to the block below: a base plate twelve pixels square and two thick, and six fins standing six
    pixels out of it between a bolted ledge at the front and one at the back, each fin a pixel thick and a pixel from
    the next. HeatSinkBlock's shape is the same boxes."""
    b, f = '#base', '#fin'
    elements = [box([2, 0, 2], [14, 2, 14], dict(
        {'down': {'uv': [2, 2, 14, 14], 'texture': b, 'cullface': 'down'}, 'up': {'uv': [2, 2, 14, 14], 'texture': b}},
        **{side: {'uv': [2, 14, 14, 16], 'texture': b} for side in ('north', 'south', 'east', 'west')}))]
    for x in HEAT_SINK_FINS:
        elements.append(box([x, 2, 4], [x + 1, 8, 12], dict(
            {'up': {'uv': [15, 4, 16, 12], 'texture': f}},
            **{side: {'uv': [4, 0, 12, 6], 'texture': f} for side in ('east', 'west')},
            **{side: {'uv': [14, 0, 15, 6], 'texture': f} for side in ('north', 'south')})))
    return {'parent': 'minecraft:block/block',
            'textures': {'base': 'esoterra_core:block/heat_sink_base', 'fin': 'esoterra_core:block/heat_sink_fin',
                         'particle': 'esoterra_core:block/heat_sink_fin'},
            'elements': elements}


def gen_heat_sink():
    save_png(heat_sink_fin_texture(1250), asset('textures', 'block', 'heat_sink_fin.png'))
    save_png(heat_sink_base_texture(1251), asset('textures', 'block', 'heat_sink_base.png'))
    write_json(asset('models', 'block', 'heat_sink.json'), heat_sink_model())
    write_json(asset('models', 'item', 'heat_sink.json'), {'parent': 'esoterra_core:block/heat_sink'})
    write_json(asset('blockstates', 'heat_sink.json'), {'variants': {
        f'facing={facing}': dict({'model': 'esoterra_core:block/heat_sink'}, **rot) for facing, rot in DOWN_TURNS.items()}})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'heat_sink.json'), loot_self('heat_sink'))
    # four sheets for fins on a base of three ingots
    recipe('heat_sink', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['S S', 'S S', 'III'],
        'key': {'S': {'tag': 'forge:plates/aluminium'}, 'I': {'tag': 'forge:ingots/aluminium'}},
        'result': item('esoterra_core:heat_sink')})


def heat_sink_lang():
    return {
        'block.esoterra_core.heat_sink': 'Heat Sink',
        'block.esoterra_core.heat_sink.tooltip.summary': (
            'Finned aluminium. Bolted onto a _Power Grid_ device or an _aluminium_ or _titanium support_, it '
            'draws out the heat and sheds it, so the device takes _more power_ and the support turns _faster_ '
            'before either overheats. A _fan_ blowing through its fins makes it shed _far more_. Past _660 °C_ it '
            '_melts_, as aluminium does: titanium turning fast needs a _water cooler_.'),
        'block.esoterra_core.heat_sink.tooltip.condition1': 'When placed',
        'block.esoterra_core.heat_sink.tooltip.behaviour1': (
            'Its base goes against the block you place it on. Put _several_ on one block for more cooling.'),
        'esoterra_core.goggles.heat_sink.temperature': 'Temperature: %s °C',
        'esoterra_core.goggles.heat_sink.loose': 'Not bolted to anything that heats up',
    }


# ------------------------------------------------------------------------------------------------ red mud bricks

# red mud fired into bricks is vanilla's mud bricks tinted red: the models draw vanilla's own mud brick texture with a
# tint on every face, which McRemixClient.RED_MUD_TINT gives (multiplied in, as grass is coloured), so a resource
# pack's mud bricks come out red too. The brick item is vanilla's in the block's colour: vanilla's mud bricks under
# that tint, on average
RED_MUD_BRICK = (0x79, 0x36, 0x25)


def tint_face(f, uv=None, cull=None):
    """A face of vanilla's block model templates, tinted (tintindex 0)."""
    out = {'texture': f}
    if uv:
        out['uv'] = uv
    if cull:
        out['cullface'] = cull
    out['tintindex'] = 0
    return out


def tinted_templates():
    """Vanilla's cube, stairs, slab and wall templates (minecraft:block/...), every face tinted. A model with one of
    them as its parent and these elements of its own draws them in place of the parent's, keeping its display."""
    t = tint_face
    lower = box([0, 0, 0], [16, 8, 16], {
        'down': t('#bottom', [0, 0, 16, 16], 'down'), 'up': t('#top', [0, 0, 16, 16]),
        **{d: t('#side', [0, 8, 16, 16], d) for d in ('north', 'south', 'west', 'east')}})
    upper_east = box([8, 8, 0], [16, 16, 16], {
        'up': t('#top', [8, 0, 16, 16], 'up'), 'north': t('#side', [0, 0, 8, 8], 'north'),
        'south': t('#side', [8, 0, 16, 8], 'south'), 'west': t('#side', [0, 0, 16, 8]),
        'east': t('#side', [0, 0, 16, 8], 'east')})
    cube = lambda mirrored: [box([0, 0, 0], [16, 16, 16], {
        d: t('#' + d, [16, 0, 0, 16] if mirrored and d in ('north', 'west') else None, d)
        for d in ('down', 'up', 'north', 'south', 'west', 'east')})]
    return {
        'cube_all': cube(False),
        'cube_north_west_mirrored_all': cube(True),
        'stairs': [lower, upper_east],
        'inner_stairs': [lower, upper_east, box([0, 8, 8], [8, 16, 16], {
            'up': t('#top', [0, 8, 8, 16], 'up'), 'north': t('#side', [8, 0, 16, 8]),
            'south': t('#side', [0, 0, 8, 8], 'south'), 'west': t('#side', [8, 0, 16, 8], 'west')})],
        'outer_stairs': [lower, box([8, 8, 8], [16, 16, 16], {
            'up': t('#top', [8, 8, 16, 16], 'up'), 'north': t('#side', [0, 0, 8, 8]),
            'south': t('#side', [8, 0, 16, 8], 'south'), 'west': t('#side', [8, 0, 16, 8]),
            'east': t('#side', [0, 0, 8, 8], 'east')})],
        'slab': [lower],
        'slab_top': [box([0, 8, 0], [16, 16, 16], {
            'down': t('#bottom', [0, 0, 16, 16]), 'up': t('#top', [0, 0, 16, 16], 'up'),
            **{d: t('#side', [0, 0, 16, 8], d) for d in ('north', 'south', 'west', 'east')}})],
        'template_wall_post': [box([4, 0, 4], [12, 16, 12], {
            'down': t('#wall', cull='down'), 'up': t('#wall', cull='up'),
            **{d: t('#wall') for d in ('north', 'south', 'west', 'east')}})],
        'template_wall_side': [box([5, 0, 0], [11, 14, 8], {
            'down': t('#wall', cull='down'), 'up': t('#wall'), 'north': t('#wall', cull='north'),
            'west': t('#wall'), 'east': t('#wall')})],
        'template_wall_side_tall': [box([5, 0, 0], [11, 16, 8], {
            'down': t('#wall', cull='down'), 'up': t('#wall', cull='up'), 'north': t('#wall', cull='north'),
            'west': t('#wall'), 'east': t('#wall')})],
        'wall_inventory': [
            box([4, 0, 4], [12, 16, 12], {
                'down': t('#wall', [4, 4, 12, 12], 'down'), 'up': t('#wall', [4, 4, 12, 12]),
                **{d: t('#wall', [4, 0, 12, 16]) for d in ('north', 'south', 'west', 'east')}}),
            box([5, 0, 0], [11, 13, 16], {
                'down': t('#wall', [5, 0, 11, 16], 'down'), 'up': t('#wall', [5, 0, 11, 16]),
                'north': t('#wall', [5, 3, 11, 16], 'north'), 'south': t('#wall', [5, 3, 11, 16], 'south'),
                'west': t('#wall', [0, 3, 16, 16]), 'east': t('#wall', [0, 3, 16, 16])})],
    }


def stairs_states(model):
    """Vanilla's stairs blockstate, for the models `model`, `model`_inner and `model`_outer."""
    variants = {}
    for facing, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
        for half in ('bottom', 'top'):
            for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                # a left corner is the right one turned a quarter back; upside down, left and right swap
                if half == 'bottom':
                    turn = y - 90 if shape.endswith('left') else y
                else:
                    turn = y + 90 if shape.endswith('right') else y
                kind = shape.split('_')[0]
                v = {'model': model if kind == 'straight' else f'{model}_{kind}'}
                if half == 'top':
                    v['x'] = 180
                if turn % 360:
                    v['y'] = turn % 360
                if len(v) > 1:
                    v['uvlock'] = True
                variants[f'facing={facing},half={half},shape={shape}'] = v
    return {'variants': variants}


def wall_states(model):
    """Vanilla's wall blockstate, for the models `model`_post, `model`_side and `model`_side_tall."""
    parts = [{'when': {'up': 'true'}, 'apply': {'model': model + '_post'}}]
    for height, suffix in (('low', '_side'), ('tall', '_side_tall')):
        for side, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            apply = {'model': model + suffix, 'uvlock': True}
            if y:
                apply['y'] = y
            parts.append({'when': {side: height}, 'apply': apply})
    return {'multipart': parts}


def gen_red_mud_bricks():
    """Red mud, left over from dissolving bauxite, fired into bricks: a block of its own, with stairs, slab and wall
    made as vanilla's bricks' are, and drawn as vanilla's mud bricks in red."""
    import gen_chem_items
    save_png(gen_chem_items.texture('red_mud'), asset('textures', 'item', 'red_mud.png'))
    # the brick is vanilla's in the block's colour (0.52.2: Taran marked the old one, an ingot's shape)
    import gen_colours
    save_png(gen_colours.restyle(gen_colours.texture('minecraft:item/brick'), RED_MUD_BRICK),
             asset('textures', 'item', 'red_mud_brick.png'))
    for name in ('red_mud', 'red_mud_brick'):
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})

    tex = 'minecraft:block/mud_bricks'
    faces = {'bottom': tex, 'top': tex, 'side': tex}
    templates = tinted_templates()
    block = lambda name, parent, textures: write_json(asset('models', 'block', name + '.json'), {
        'parent': f'minecraft:block/{parent}', 'textures': textures, 'elements': templates[parent]})
    # placed, its north and west faces are mirrored, as vanilla's mud bricks' are; the item and a double slab are not
    block('red_mud_bricks', 'cube_all', {'all': tex})
    block('red_mud_bricks_north_west_mirrored', 'cube_north_west_mirrored_all', {'all': tex})
    block('red_mud_brick_stairs', 'stairs', faces)
    block('red_mud_brick_stairs_inner', 'inner_stairs', faces)
    block('red_mud_brick_stairs_outer', 'outer_stairs', faces)
    block('red_mud_brick_slab', 'slab', faces)
    block('red_mud_brick_slab_top', 'slab_top', faces)
    for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'),
                           ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
        block('red_mud_brick_wall' + suffix, parent, {'wall': tex})
    for name, model in (('red_mud_bricks', 'red_mud_bricks'), ('red_mud_brick_stairs', 'red_mud_brick_stairs'),
                        ('red_mud_brick_slab', 'red_mud_brick_slab'),
                        ('red_mud_brick_wall', 'red_mud_brick_wall_inventory')):
        write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{model}'})
    write_json(asset('blockstates', 'red_mud_bricks.json'),
               {'variants': {'': {'model': 'esoterra_core:block/red_mud_bricks_north_west_mirrored'}}})
    write_json(asset('blockstates', 'red_mud_brick_stairs.json'), stairs_states('esoterra_core:block/red_mud_brick_stairs'))
    write_json(asset('blockstates', 'red_mud_brick_slab.json'), {'variants': {
        'type=bottom': {'model': 'esoterra_core:block/red_mud_brick_slab'},
        'type=top': {'model': 'esoterra_core:block/red_mud_brick_slab_top'},
        'type=double': {'model': 'esoterra_core:block/red_mud_bricks'}}})
    write_json(asset('blockstates', 'red_mud_brick_wall.json'), wall_states('esoterra_core:block/red_mud_brick_wall'))

    for name in ('red_mud_bricks', 'red_mud_brick_stairs', 'red_mud_brick_wall'):
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    # a double slab drops both halves
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'red_mud_brick_slab.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:item', 'name': 'esoterra_core:red_mud_brick_slab',
            'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False,
                           'conditions': [{'condition': 'minecraft:block_state_property',
                                           'block': 'esoterra_core:red_mud_brick_slab', 'properties': {'type': 'double'}}]},
                          {'function': 'minecraft:explosion_decay'}]}]}]})
    for kind in ('blocks', 'items'):
        for name, family in (('stairs', 'stairs'), ('slab', 'slabs'), ('wall', 'walls')):
            write_json(data('minecraft', 'tags', kind, family + '.json'), tag([f'esoterra_core:red_mud_brick_{name}']))

    firing('red_mud_brick', item('esoterra_core:red_mud'), 'esoterra_core:red_mud_brick', 'warm', 160)
    bricks = item('esoterra_core:red_mud_bricks')
    shaped = lambda name, pattern, key, count=1: recipe(name, {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': key,
        'result': item(f'esoterra_core:{name}', count)})
    shaped('red_mud_bricks', ['##', '##'], {'#': item('esoterra_core:red_mud_brick')})
    shaped('red_mud_brick_stairs', ['#  ', '## ', '###'], {'#': bricks}, 4)
    shaped('red_mud_brick_slab', ['###'], {'#': bricks}, 6)
    shaped('red_mud_brick_wall', ['###', '###'], {'#': bricks}, 6)
    for name, count in (('red_mud_brick_stairs', 1), ('red_mud_brick_slab', 2), ('red_mud_brick_wall', 1)):
        recipe(f'stonecutting/{name}', {'type': 'minecraft:stonecutting', 'ingredient': bricks,
                                         'result': f'esoterra_core:{name}', 'count': count})


def red_mud_lang():
    return {
        'item.esoterra_core.red_mud': 'Red Mud',
        'item.esoterra_core.red_mud.tooltip.summary': (
            "What's left when _bauxite_ dissolves: iron-red sludge. _Fire_ it in the Furnace into _red mud bricks_."),
        'item.esoterra_core.red_mud_brick': 'Red Mud Brick',
        'block.esoterra_core.red_mud_bricks': 'Red Mud Bricks',
        'block.esoterra_core.red_mud_brick_stairs': 'Red Mud Brick Stairs',
        'block.esoterra_core.red_mud_brick_slab': 'Red Mud Brick Slab',
        'block.esoterra_core.red_mud_brick_wall': 'Red Mud Brick Wall',
    }


# the chemical works' liquids and gases (Chemical.java), each drawn by gen_fluids.py (its LOOKS) but for molten sodium,
# a metal drawn by gen_molten.py, and salt, warm and cold water, drawn with vanilla's water textures (0.88.0)
CHEMICALS = (
    'coal_tar', 'wood_spirit', 'ferric_chloride', 'chlorine', 'caustic_soda', 'bauxite_liquor', 'salt_water',
    'hydrogen', 'ethanol', 'ethylene', 'vinyl_chloride', 'hydrogen_chloride', 'hydrochloric_acid',
    'ethylene_dichloride', 'pressurized_steam', 'warm_water', 'cold_water', 'ethylene_glycol', 'coolant',
    'hot_coolant', 'molten_salt', 'molten_sodium', 'titanium_tetrachloride', 'wash', 'carbon_dioxide', 'acetone',
    'methanol', 'vinegar', 'formaldehyde', 'light_oil', 'carbolic_oil', 'strained_carbolic_oil', 'creosote', 'pitch',
    'sodium_phenolate', 'phenol', 'hot_carbolic_oil', 'hot_creosote', 'hot_vinegar', 'crude_oil', 'sour_gas',
    'naphtha', 'kerosene', 'diesel', 'heavy_oil', 'bitumen', 'fuel_gas', 'fuel_oil', 'hot_kerosene', 'hot_diesel',
    'hot_heavy_oil', 'air', 'hot_compressed_air', 'compressed_air', 'liquid_air', 'nitrogen',
    'hot_compressed_nitrogen', 'compressed_nitrogen', 'liquid_nitrogen', 'oxygen', 'argon', 'ammonia',
    'nitrogen_dioxide', 'nitric_acid', 'nitrobenzene', 'aniline', 'bleach', 'chloroacetic_acid', 'indigo_melt',
    'diazo_salt', 'nitro_diazo_salt', 'naphthyl_diazo_salt', 'benzal_chloride', 'benzaldehyde', 'dimethylaniline',
    'sulfuric_acid', 'sulfur_dioxide', 'sulfur_trioxide', 'hydrogen_sulfide', 'foul_soda', 'soda_ash_solution',
    'molten_sulfur', 'mixed_acid', 'naphthalenesulfonic_acid', 'crude_trichlorosilane', 'trichlorosilane', 'neon',
    'hot_compressed_oxygen', 'compressed_oxygen', 'liquid_oxygen', 'latex', 'blast_furnace_gas', 'hot_blast',
    'hot_compressed_hydrogen', 'compressed_hydrogen', 'liquid_hydrogen', 'helium_3', 'gasoline', 'butadiene',
    'hydrofluoric_acid', 'photoresist',
    # the old metals (0.121.0, gen_old_metals): mercury, a metal drawn as the molten metals are, and what roasting
    # cinnabar and arsenopyrite gives off
    'mercury', 'mercury_vapour', 'arsenic_fumes',
    # the light metals (0.122.0, gen_earths): what boiling salt water leaves, the chlorides melted for the
    # Electrolyser, and potassium, a metal drawn as the molten metals are, and its vapour
    'bittern', 'molten_magnesium_chloride', 'molten_calcium_chloride', 'molten_strontium_chloride',
    'molten_barium_chloride', 'potassium_vapour', 'molten_potassium',
    # the salts and the air (0.123.0, gen_halogens): bittern with its bromine freed, bromine, and bittern without it;
    # kelp ash soaked in water; the air column's heavy cut and the two gases it splits into
    'bromine_liquor', 'bromine', 'spent_bittern', 'kelp_liquor', 'crude_krypton', 'krypton', 'xenon',
    # the refinery leftovers (0.124.0, gen_refinery): the Bayer liquor once its hydroxide has settled; the converter
    # slag's vanadate; the wet zinc liquors and what the leach residue gives; selenium dioxide off roasting acid sludge;
    # and calaverite's telluride
    'spent_liquor', 'vanadate_liquor', 'zinc_liquor', 'purified_zinc_liquor', 'residue_liquor', 'germanium_chloride',
    'indium_liquor', 'selenium_dioxide', 'telluride_liquor',
    # what stage 4's elements are for (0.125.0, gen_refinery_uses): the flow battery's vanadium in sulfuric acid
    'vanadium_electrolyte',
    # the platinum metals (0.126.0, gen_platinum): aqua regia and the liquors crude platinum gives in it, the black
    # residue's two tetroxides, and the methane the palladium membrane parts from fuel gas
    'aqua_regia', 'platinum_liquor', 'palladium_liquor', 'rhodium_liquor', 'osmium_tetroxide', 'ruthenium_tetroxide',
    'methane',
    # the hard metals (0.127.0, gen_hard_metals): carbon monoxide and the nickel carbonyl it carries nickel off as,
    # fluorine, the fumes of roasting molybdenite, the liquors manganese, cobalt and rhenium come out of, and molten
    # potassium bifluoride, which the Electrolyser splits fluorine from
    'carbon_monoxide', 'nickel_carbonyl', 'fluorine', 'molybdenite_fumes', 'manganese_liquor', 'cobalt_liquor',
    'rhenium_liquor', 'potassium_bifluoride',
    # the pegmatites (0.128.0, gen_pegmatites): the liquors spodumene, lepidolite, pollucite and the mixed alum give in
    # acid or water, the hydroxides slaked lime turns the alums to, molten lithium chloride for the Electrolyser,
    # rubidium and caesium as vapour and metals drawn as the molten metals are, and the lithium cell's electrolyte with
    # what it is made of
    'lithium_liquor', 'lepidolite_liquor', 'pollucite_liquor', 'alum_liquor', 'rubidium_hydroxide', 'caesium_hydroxide',
    'molten_lithium_chloride', 'rubidium_vapour', 'caesium_vapour', 'molten_rubidium', 'molten_caesium',
    'phosphorus_pentafluoride', 'ethylene_oxide', 'ethylene_carbonate', 'lithium_electrolyte',
    # the rare earths (0.129.0, gen_rare_earths): the liquors monazite, xenotime, zircon's tetrachloride, columbite and
    # red mud give, the element liquors the separation bank parts them into, its solvent with what it is made of, and
    # the Kroll process's two tetrachlorides
    'monazite_liquor', 'light_rare_earth_liquor', 'heavy_rare_earth_liquor', 'zirconium_liquor', 'columbite_liquor',
    'red_mud_liquor', 'lanthanum_liquor', 'praseodymium_liquor', 'neodymium_liquor', 'samarium_liquor',
    'gadolinium_liquor', 'terbium_liquor', 'dysprosium_liquor', 'holmium_liquor', 'erbium_liquor', 'thulium_liquor',
    'ytterbium_liquor', 'lutetium_liquor', 'yttrium_liquor', 'scandium_liquor', 'hafnium_liquor', 'niobium_liquor',
    'tantalum_liquor', 'naphthenic_soap', 'naphthenic_acid', 'extractant', 'zirconium_tetrachloride',
    'hafnium_tetrachloride',
    # the uranium ores (0.131.0, gen_uranium): uraninite's and carnotite's liquor, what the leach residue gives once its
    # radium has gone, the two liquors the separation bank parts out of that, radium in water and in mercury, a metal
    # drawn as the molten metals are, the gas that gathers over radium in a vat, radon frozen out of it, and the helium
    # uraninite gives off in acid
    'uranium_liquor', 'tailings_liquor', 'protactinium_liquor', 'actinium_liquor', 'radium_solution',
    'radium_amalgam', 'radium_emanation', 'radon', 'helium',
    # the graphite pile (0.132.0, gen_pile): spent fuel and the irradiated targets in nitric acid, the element liquors
    # the separation bank parts out of them, the waste left, and an irradiated bismuth target in hydrochloric acid
    'spent_fuel_liquor', 'plutonium_liquor', 'neptunium_liquor', 'technetium_liquor', 'promethium_liquor',
    'fission_waste_liquor', 'plutonium_target_liquor', 'curium_target_liquor', 'americium_liquor', 'curium_liquor',
    'berkelium_liquor', 'californium_liquor', 'einsteinium_liquor', 'fermium_liquor', 'polonium_liquor',
    # the pile's uses (0.133.0, gen_pile_uses): an irradiated neptunium target in nitric acid, and the plutonium-238 the
    # separation bank parts out of it
    'neptunium_target_liquor', 'plutonium_238_liquor',
    # the accelerator (0.134.0, gen_accelerator): helium squeezed and chilled by liquid hydrogen through the expansion
    # valve into liquid helium, which keeps the superconducting cyclotron's coils cold
    'hot_compressed_helium', 'compressed_helium', 'liquid_helium',
)
# gases have no bucket (Chemical.gas)
GASES = {'chlorine', 'hydrogen', 'ethylene', 'vinyl_chloride', 'hydrogen_chloride', 'pressurized_steam',
         'titanium_tetrachloride', 'carbon_dioxide', 'sour_gas', 'fuel_gas', 'air', 'hot_compressed_air',
         'compressed_air', 'nitrogen', 'hot_compressed_nitrogen', 'compressed_nitrogen', 'oxygen', 'argon', 'ammonia',
         'nitrogen_dioxide', 'sulfur_dioxide', 'sulfur_trioxide', 'hydrogen_sulfide', 'neon', 'hot_compressed_oxygen',
         'compressed_oxygen', 'blast_furnace_gas', 'hot_blast', 'hot_compressed_hydrogen', 'compressed_hydrogen',
         'helium_3', 'butadiene', 'mercury_vapour', 'arsenic_fumes', 'potassium_vapour', 'krypton', 'xenon',
         'selenium_dioxide', 'osmium_tetroxide', 'ruthenium_tetroxide', 'methane', 'carbon_monoxide',
         'nickel_carbonyl', 'fluorine', 'molybdenite_fumes', 'rubidium_vapour', 'caesium_vapour',
         'phosphorus_pentafluoride', 'ethylene_oxide', 'zirconium_tetrachloride', 'hafnium_tetrachloride',
         'radium_emanation', 'radon', 'helium', 'hot_compressed_helium', 'compressed_helium'}
# the chemicals that are metals, drawn as the molten metals are (gen_molten's LOOKS), by their look
METAL_CHEMICALS = {'molten_sodium': 'sodium', 'mercury': 'mercury', 'molten_potassium': 'potassium',
                   'molten_rubidium': 'rubidium', 'molten_caesium': 'caesium', 'radium_amalgam': 'radium_amalgam'}


def gen_chemicals():
    import gen_fluids
    for name in CHEMICALS:
        particle = f'esoterra_core:block/{name}_still'
        if name in METAL_CHEMICALS:
            # a metal too, so drawn as the molten metals are (0.82.0; mercury since 0.121.0)
            save_molten(METAL_CHEMICALS[name], name)
        elif name in gen_fluids.WATERS:
            # drawn with vanilla's water textures, tinted (Chemical.waterTint, 0.88.0)
            particle = 'minecraft:block/water_still'
        else:
            # every other one in its own colours, as what it is (gen_fluids, 0.88.0)
            save_png(gen_fluids.still(name), asset('textures', 'block', f'{name}_still.png'))
            write_json(asset('textures', 'block', f'{name}_still.png.mcmeta'), gen_fluids.still_meta(name))
            save_png(gen_fluids.flow(name), asset('textures', 'block', f'{name}_flow.png'))
            write_json(asset('textures', 'block', f'{name}_flow.png.mcmeta'), gen_fluids.flow_meta(name))
        # drawn as a fluid; the block model only gives the particles
        write_json(asset('models', 'block', name + '.json'), {'textures': {'particle': particle}})
        write_json(asset('blockstates', name + '.json'), {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        if name not in GASES:
            write_json(asset('models', 'item', f'{name}_bucket.json'),
                       {'parent': 'forge:item/bucket_drip', 'loader': 'forge:fluid_container',
                        'fluid': f'esoterra_core:{name}'})


def chemical_lang():
    lang = {}
    for name in CHEMICALS:
        lang[f'fluid.esoterra_core.{name}'] = title_case(name)
        lang[f'block.esoterra_core.{name}'] = title_case(name)
        if name not in GASES:
            lang[f'item.esoterra_core.{name}_bucket'] = title_case(name) + ' Bucket'
    return lang


def save_molten(look, name):
    """A molten metal's still and flowing textures, drawn in its own colours by gen_molten (0.82.0: until then every
    metal was one grey texture tinted)."""
    import gen_molten
    save_png(gen_molten.still(look), asset('textures', 'block', name + '_still.png'))
    write_json(asset('textures', 'block', name + '_still.png.mcmeta'), gen_molten.still_meta())
    save_png(gen_molten.flow(look), asset('textures', 'block', name + '_flow.png'))
    write_json(asset('textures', 'block', name + '_flow.png.mcmeta'), gen_molten.flow_meta())


def gen_fluid_textures():
    """Pipes, pumps and tanks in brass, iron, steel and aluminium, iron's rusting, Create's copper ones
    weathered, and the molten metals and the steel and aluminium blocks."""
    for n, m in enumerate(FLUID_MATERIALS):
        seed = 900 + 10 * n
        save_png(recolour('pipes', m, seed), asset('textures', 'block', m + '_pipes.png'))
        save_png(recolour('pipes_connected', m, seed + 1), asset('textures', 'block', m + '_pipes_connected.png'))
        if m in PUMP_MATERIALS:
            save_png(recolour('pump', m, seed + 2), asset('textures', 'block', m + '_pump.png'))
        if m in TANK_MATERIALS:
            for k, suffix in enumerate(TANK_SPRITES):
                save_png(recolour('fluid_tank' + suffix, m, seed + 3 + k),
                         asset('textures', 'block', tank_name(m) + suffix + '.png'))
    # the vat sheet as drawn, for Create's own copper tank
    sheet = Image.new('RGBA', (16, 16))
    for y, row in enumerate(vat_sheet()):
        for x, col in enumerate(row):
            sheet.putpixel((x, y), col)
    save_png(sheet, asset('textures', 'block', 'fluid_tank_vat.png'))
    for n, stage in enumerate(('exposed', 'weathered', 'oxidized')):
        for k, sprite in enumerate(COPPER_SPRITES):
            save_png(recolour(sprite, stage + '_copper', 1100 + 20 * n + k),
                     asset('textures', 'block', f'{stage}_{sprite}.png'))
    # iron's pipes, pump and tank at each stage of rust; the rusted ones leak (Leaks)
    iron_sprites = [('pipes', 'iron_pipes'), ('pipes_connected', 'iron_pipes_connected'), ('pump', 'iron_pump')]
    iron_sprites += [('fluid_tank' + suffix, tank_name('iron') + suffix) for suffix in TANK_SPRITES]
    for n, stage in enumerate(RUST_STAGES):
        for k, (sprite, name) in enumerate(iron_sprites):
            save_png(recolour(sprite, stage + '_iron', 1150 + 20 * n + k),
                     asset('textures', 'block', f'{stage}_{name}.png'))
    # steel's tank side at each stage of rust, for steel vat mixers, which weather as their mixer does and are drawn as
    # their tank (vat_mixer_tank); its first stage is the steel tank's own as well
    for n, stage in enumerate(RUST_STAGES):
        save_png(recolour('fluid_tank', stage + '_steel', 1182 + n),
                 asset('textures', 'block', f'{stage}_{tank_name("steel")}.png'))
    # steel's pipes, pump and the rest of its tank spotted with rust, as far as steel rusts (Taran, 0.28.0)
    steel_sprites = [('pipes', 'steel_pipes'), ('pipes_connected', 'steel_pipes_connected'), ('pump', 'steel_pump')]
    steel_sprites += [('fluid_tank' + suffix, tank_name('steel') + suffix) for suffix in TANK_SPRITES if suffix]
    for k, (sprite, name) in enumerate(steel_sprites):
        save_png(recolour(sprite, 'exposed_steel', 1240 + k), asset('textures', 'block', f'exposed_{name}.png'))
    gen_windowed_pipe_textures()

    for m, _ in MOLTEN:
        save_molten(m, f'molten_{m}')
    save_png(metal_block_texture('steel'), asset('textures', 'block', 'steel_block.png'))
    save_png(metal_block_texture('aluminium'), asset('textures', 'block', 'aluminium_block.png'))

    # the crucibles' and rough metals' textures are hand-drawn (art_workshop.py), saved by gen_textures
    # the sand molds' textures are gen_molds.py's (0.47.2: the molds are blocks)


def gen_windowed_pipe_textures():
    """The windowed pipes' window (0.106.0): Create's glass pipe texture in each metal, as the pipes are Create's own
    drawing in its colours. Its bands and frame take the metal; the glass in the frame stays vanilla's glass and the
    window itself stays open, so what flows shows through. Iron's at each stage of rust and steel's spotted, as their
    pipes are (FluidPartModels.rust)."""
    for n, m in enumerate(FLUID_MATERIALS):
        save_png(recolour('glass_fluid_pipe', m, 1300 + n), asset('textures', 'block', f'{m}_windowed_pipe.png'))
    for n, stage in enumerate(RUST_STAGES):
        save_png(recolour('glass_fluid_pipe', stage + '_iron', 1310 + n),
                 asset('textures', 'block', f'{stage}_iron_windowed_pipe.png'))
    save_png(recolour('glass_fluid_pipe', 'exposed_steel', 1320), asset('textures', 'block', 'exposed_steel_windowed_pipe.png'))


# the sides of a pipe a multipart piece of Create's pipe model joins, per axis: left, right, up and down
PIPE_SIDES = {'x': ('south', 'north', 'up', 'down'), 'y': ('east', 'west', 'south', 'north'),
              'z': ('east', 'west', 'up', 'down')}
PIPE_SHAPES = ['lu', 'ru', 'ld', 'rd', 'ud', 'u', 'd', 'lr', 'l', 'r']
FACING_ROTATIONS = {'down': {'x': 180}, 'east': {'x': 90, 'y': 90}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180},
                    'up': {}, 'west': {'x': 90, 'y': 270}}
TANK_SHAPES = {'plain': '', 'window': '_window', 'window_ne': '_window_ne', 'window_nw': '_window_nw',
               'window_se': '_window_se', 'window_sw': '_window_sw'}


def fluid_particle(m):
    """What breaking one throws up: its metal's block (FluidPartModels.particle)."""
    return {'iron': 'minecraft:block/iron_block', 'brass': 'create:block/brass_block'}.get(m, f'esoterra_core:block/{m}_block')


def cell_box(frm, to, textures):
    """A box of any size, as elements no bigger than a block, each face mapping its texture pixel for pixel as vanilla
    maps a face inside one block; faces inside the box are left out. textures: {direction: texture}."""
    elements = []

    def cuts(a, b):
        points = [a] + [c for c in range(int(math.floor(a / 16)) * 16 + 16, int(math.ceil(b)), 16) if a < c < b] + [b]
        return list(zip(points, points[1:]))
    for x0, x1 in cuts(frm[0], to[0]):
        for y0, y1 in cuts(frm[1], to[1]):
            for z0, z1 in cuts(frm[2], to[2]):
                # the block cell this piece is in, and its corners within it
                cx, cy, cz = (math.floor(min(x0, x1 - 1e-6) / 16) * 16, math.floor(min(y0, y1 - 1e-6) / 16) * 16,
                              math.floor(min(z0, z1 - 1e-6) / 16) * 16)
                a, b, c, d, e, f = x0 - cx, x1 - cx, y0 - cy, y1 - cy, z0 - cz, z1 - cz
                uvs = {'north': [16 - b, 16 - d, 16 - a, 16 - c], 'south': [a, 16 - d, b, 16 - c],
                       'west': [e, 16 - d, f, 16 - c], 'east': [16 - f, 16 - d, 16 - e, 16 - c],
                       'up': [a, e, b, f], 'down': [a, 16 - f, b, 16 - e]}
                edge = {'north': z0 == frm[2], 'south': z1 == to[2], 'west': x0 == frm[0], 'east': x1 == to[0],
                        'down': y0 == frm[1], 'up': y1 == to[1]}
                faces = {side: {'uv': uvs[side], 'texture': tex} for side, tex in textures.items() if edge[side]}
                if faces:
                    elements.append({'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': faces})
    return elements


def span_box(frm, to, textures, origin=-16, size=48):
    """A box whose faces map one texture spread over `size` pixels from `origin` on every axis, so that the walls of a
    big pot are one surface. textures: {direction: texture}."""
    k = 16 / size
    a, b, c, d, e, f = [(v - origin) * k for v in (frm[0], to[0], frm[1], to[1], frm[2], to[2])]
    uvs = {'north': [16 - b, 16 - d, 16 - a, 16 - c], 'south': [a, 16 - d, b, 16 - c],
           'west': [e, 16 - d, f, 16 - c], 'east': [16 - f, 16 - d, 16 - e, 16 - c],
           'up': [a, e, b, f], 'down': [a, 16 - f, b, 16 - e]}
    return [{'from': frm, 'to': to, 'faces': {side: {'uv': uvs[side], 'texture': tex}
                                               for side, tex in textures.items()}}]


def pot_elements(big):
    """The crucible's pot, lip to the south, round the middle of its block (a big one's middle block): a floor, four
    walls with a notch in the south one, and a spout out from the notch. The fluid inside is drawn by
    CrucibleRenderer, between the walls and from the floor up to the notch, and the stream falls from the spout's
    end (CrucibleBlockEntity.lipPosition)."""
    if big:
        lo, hi, wall, floor, top, notch, spout, end = -12, 28, 2, -14, 28, (5, 11, 26), (4, 12, 25), 32
    else:
        lo, hi, wall, floor, top, notch, spout, end = 3, 13, 1, 1, 14, (7, 9, 13), (6, 10, 12), 15.5
    shaped = span_box if big else cell_box
    sides = ('north', 'south', 'east', 'west', 'up', 'down')

    def walled(frm, to, inward=None, skip=()):
        """Its face towards the inside of the pot in the inside texture, the rest in the pot's."""
        return shaped(frm, to, {d: '#inside' if d == inward else '#pot' for d in sides if d not in skip})
    inner_lo, inner_hi, base = lo + wall, hi - wall, floor + wall
    n0, n1, ny = notch
    s0, s1, sy = spout
    return (walled([lo, floor, lo], [hi, base, hi], 'up')
            + walled([lo, base, lo], [inner_lo, top, hi], 'east', skip=('down',))
            + walled([inner_hi, base, lo], [hi, top, hi], 'west', skip=('down',))
            + walled([inner_lo, base, lo], [inner_hi, top, inner_lo], 'south', skip=('down', 'east', 'west'))
            + walled([inner_lo, base, inner_hi], [inner_hi, ny, hi], 'north', skip=('down', 'east', 'west'))
            + walled([inner_lo, ny, inner_hi], [n0, top, hi], 'north', skip=('down', 'west'))
            + walled([n1, ny, inner_hi], [inner_hi, top, hi], 'north', skip=('down', 'east'))
            + walled([n0, sy, hi], [n1, ny, end], 'up', skip=('north',))
            + walled([s0, sy, hi], [n0, top, end], skip=('north',))
            + walled([n1, sy, hi], [s1, top, end], skip=('north',)))


def frame_elements(big):
    """The two posts the pot hangs between, on the shaft's sides (east and west for a pot facing south), each with a
    foot before and behind it. The drive shaft runs into them (CrucibleRenderer draws its end)."""
    sides = {d: '#frame' for d in ('north', 'south', 'east', 'west', 'up', 'down')}
    # the posts stand half a pixel in from the sides, so the shaft's end shows proud of them
    if big:
        posts, depth, height, feet, low = ((-15.5, -12.5), (28.5, 31.5)), (3, 13), 12, (-8, 24), -16
    else:
        posts, depth, height, feet, low = ((0.5, 2.5), (13.5, 15.5)), (5, 11), 11, (3, 13), 0
    els = []
    for x0, x1 in posts:
        els += cell_box([x0, low, depth[0]], [x1, height, depth[1]], sides)
        els += cell_box([x0, low, feet[0]], [x1, low + 1, depth[0]], sides)
        els += cell_box([x0, low, depth[1]], [x1, low + 1, feet[1]], sides)
    return els


# Create's pipe is 8 px across with 10 px rims; brass ones are 6 px across (Taran), drawn by squeezing Create's model
# (ThinPipeModel.squeeze), its ends still meeting the next block's
CREATE_PIPE_WALL, THIN_PIPE_WALL = 4, 3


def squeeze(c):
    """A coordinate of Create's pipe model, in pixels, where a thin pipe has it (ThinPipeModel.squeeze)."""
    d = abs(c - 8)
    if d <= CREATE_PIPE_WALL:
        to = d * THIN_PIPE_WALL / CREATE_PIPE_WALL
    elif d <= 8:
        to = THIN_PIPE_WALL + (d - CREATE_PIPE_WALL) * (8 - THIN_PIPE_WALL) / (8 - CREATE_PIPE_WALL)
    else:
        to = d
    return 8 + math.copysign(to, c - 8)


def thin_pipe_item_model(m):
    """Create's pipe item, a length of pipe with a rim at each end, squeezed as a thin pipe's blocks are."""
    rim = {'north': {'uv': [11, 11, 16, 16], 'texture': '#1'}, 'east': {'uv': [10.5, 16, 9.5, 11], 'texture': '#1'},
           'south': {'uv': [11, 11, 16, 16], 'texture': '#1'}, 'west': {'uv': [9.5, 16, 10.5, 11], 'texture': '#1'},
           'up': {'uv': [9.5, 11, 10.5, 16], 'rotation': 90, 'texture': '#1'},
           'down': {'uv': [10.5, 11, 9.5, 16], 'rotation': 90, 'texture': '#1'}}
    elements = [
        ([4, 4, 0], [12, 12, 16], {'east': {'uv': [4, 8, 8, 0], 'rotation': 90, 'texture': '#1'},
                                   'west': {'uv': [4, 0, 8, 8], 'rotation': 90, 'texture': '#1'},
                                   'up': {'uv': [4, 8, 8, 0], 'texture': '#1'},
                                   'down': {'uv': [4, 8, 8, 0], 'rotation': 180, 'texture': '#1'}}),
        ([3, 3, 0], [13, 13, 2], rim), ([3, 3, 14], [13, 13, 16], rim)]
    return {'parent': 'minecraft:block/block',
            'textures': {'1': f'esoterra_core:block/{m}_pipes', 'particle': fluid_particle(m)},
            'elements': [{'from': [squeeze(c) for c in frm], 'to': [squeeze(c) for c in to], 'faces': faces}
                         for frm, to, faces in elements],
            'display': {'fixed': {'rotation': [0, 90, 0], 'scale': [0.5, 0.5, 0.5]}}}


# Create's pump models (tools/create_pump_models.json): its block's two flanges, its cog, modelled facing south and ten
# pixels deep, and its item, lying along x
CREATE_PUMP_MODELS = json.load(open(os.path.join(ROOT, 'tools', 'create_pump_models.json')))
CREATE_LARGE_COGWHEELS = json.load(open(os.path.join(ROOT, 'tools', 'create_large_cogwheel_models.json')))
# the axes (0 x, 1 y, 2 z) a face's texture runs along, u then v, when the face is not turned
FACE_UV_AXES = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}
FACE_OF = {(0, 0, -1): 'north', (0, 0, 1): 'south', (-1, 0, 0): 'west', (1, 0, 0): 'east', (0, 1, 0): 'up',
           (0, -1, 0): 'down'}
# the Brass Mechanical Pump's impeller ends here where Create's cog ends at 13, leaving room for its valve's neck
BRASS_IMPELLER_END = 8


def shortened(elements, axis, end):
    """Create's pump cog, ending at `end` along `axis` where it ended at 13: each face that runs along that axis shows
    as much less of its texture as it is shorter."""
    out = []
    for element in elements:
        element = json.loads(json.dumps(element))
        start, stop = element['from'][axis], element['to'][axis]
        new_stop = end - (13 - stop)
        scale = (new_stop - start) / (stop - start)
        element['to'][axis] = new_stop
        for name, face in element['faces'].items():
            u_axis, v_axis = FACE_UV_AXES[name]
            if face.get('rotation', 0) in (90, 270):
                u_axis, v_axis = v_axis, u_axis
            if axis in (u_axis, v_axis):
                i = 0 if axis == u_axis else 1
                face['uv'][i + 2] = round(face['uv'][i] + (face['uv'][i + 2] - face['uv'][i]) * scale, 4)
        out.append(element)
    return out


def brass_valve(turn=lambda c: c):
    """The Brass Mechanical Pump's valve (Taran, 0.26.0: a handwheel on a stem, as on a throttle valve, since it sets its
    own flow), drawn for a pump facing up as Create's pump models are: a neck of the pump's own banded brass between its
    impeller and its front flange, and out of the neck's south side a stem with a handwheel flat across it, polished, a
    ring with its corners cut and two spokes crossing at its hub. RatedPumpBlock.Throttled has the handwheel's middle and
    outline. `turn` moves a corner, for drawing it some other way round."""
    band = {'uv': [10.5, 9, 14.5, 11.5], 'texture': '#4'}
    neck = {'from': list(turn((4, BRASS_IMPELLER_END, 4))), 'to': list(turn((12, 13, 12))), 'faces': {}}
    # the neck's sides, which way round they face once turned; its ends meet the impeller and the flange
    for side, normal in (('north', (0, 0, -1)), ('south', (0, 0, 1)), ('west', (-1, 0, 0)), ('east', (1, 0, 0))):
        neck['faces'][FACE_OF[turn(normal)]] = dict(band, rotation=0 if normal == turn(normal) else 90)
    boxes = [((7.5, 11.5, 12), (8.5, 12.5, 14.5)), ((7, 11, 14.5), (9, 13, 16)),        # stem and hub
             ((5, 15, 15), (11, 16, 16)), ((5, 8, 15), (11, 9, 16)),                    # the wheel's rim
             ((4, 9, 15), (5, 15, 16)), ((11, 9, 15), (12, 15, 16)),
             ((7.5, 9, 15.25), (8.5, 15, 15.75)), ((5, 11.5, 15.25), (11, 12.5, 15.75))]  # spokes
    return [neck] + [clockwork_box(turn(a), turn(b)) for a, b in boxes]


def brass_pump_models():
    """The Brass Mechanical Pump: Create's flanges, a shallower impeller and the valve, for its block, its cog and its
    item (which lies along x, the valve on top)."""
    textures = {'0': 'esoterra_core:block/brass_clockwork', '4': 'esoterra_core:block/brass_pump',
                'particle': fluid_particle('brass')}
    block = {'parent': 'block/block', 'textures': textures,
             'elements': CREATE_PUMP_MODELS['block'] + brass_valve()}
    cog = {'parent': 'block/block', 'texture_size': [32, 32], 'textures': {'2': 'esoterra_core:block/brass_pump'},
           'elements': shortened(CREATE_PUMP_MODELS['cog'], 2, BRASS_IMPELLER_END)}
    flanges = [e for e in CREATE_PUMP_MODELS['item'] if e['from'][0] in (0, 13)]
    impeller = [e for e in CREATE_PUMP_MODELS['item'] if e['from'][0] not in (0, 13)]
    item = {'parent': 'block/block', 'texture_size': [32, 32], 'textures': textures,
            'elements': flanges + shortened(impeller, 0, BRASS_IMPELLER_END)
            + brass_valve(lambda c: (c[1], c[2], c[0])),
            'display': CREATE_PUMP_MODELS['item_display']}
    return block, cog, item


def gen_fluid_models():
    for m in FLUID_MATERIALS:
        pipe = pipe_name(m)
        parts = []
        for axis, (left, right, up, down) in PIPE_SIDES.items():
            named = {'l': left, 'r': right, 'u': up, 'd': down}
            for shape in PIPE_SHAPES:
                parts.append({'apply': {'model': f'create:block/fluid_pipe/{shape}_{axis}'},
                              'when': {side: str(k in shape).lower() for k, side in named.items()}})
        write_json(asset('blockstates', pipe + '.json'), {'multipart': parts})
        write_json(asset('models', 'item', pipe + '.json'), thin_pipe_item_model(m) if m == 'brass' else {
            'parent': 'create:block/fluid_pipe/item',
            'textures': {'1': f'esoterra_core:block/{m}_pipes', 'particle': fluid_particle(m)}})
        # the windowed pipe is Create's glass pipe model, turned to its axis as Create's is; FluidPartModels draws it
        # in the metal's own window and pipe textures, and thins a brass one
        write_json(asset('blockstates', windowed_pipe_name(m) + '.json'), {'variants': {
            f'axis={axis}': dict({'model': 'create:block/fluid_pipe/window'}, **turn)
            for axis, turn in (('x', {'x': 90, 'y': 90}), ('y', {}), ('z', {'x': 90}))}})
        if m == 'brass':
            pump = pump_name(m)
            block, cog, item = brass_pump_models()
            write_json(asset('blockstates', pump + '.json'), {'variants': {
                f'facing={f}': dict({'model': f'esoterra_core:block/{pump}/block'}, **r)
                for f, r in FACING_ROTATIONS.items()}})
            write_json(asset('models', 'block', pump, 'block.json'), block)
            write_json(asset('models', 'block', pump, 'cog.json'), cog)
            write_json(asset('models', 'item', pump + '.json'), item)
        elif m in PUMP_MATERIALS:
            pump = pump_name(m)
            write_json(asset('blockstates', pump + '.json'), {'variants': {
                f'facing={f}': dict({'model': 'create:block/mechanical_pump/block'}, **r)
                for f, r in FACING_ROTATIONS.items()}})
            write_json(asset('models', 'item', pump + '.json'), {
                'parent': 'create:block/mechanical_pump/item',
                'textures': {'4': f'esoterra_core:block/{m}_pump', 'particle': fluid_particle(m)}})
            write_json(asset('models', 'block', pump, 'cog.json'), {
                'parent': 'create:block/mechanical_pump/cog', 'textures': {'2': f'esoterra_core:block/{m}_pump'}})
        if m in TANK_MATERIALS:
            tank = tank_name(m)
            ends = {('false', 'false'): 'middle', ('false', 'true'): 'top', ('true', 'false'): 'bottom',
                    ('true', 'true'): 'single'}
            write_json(asset('blockstates', tank + '.json'), {'variants': {
                f'bottom={bottom},shape={shape},top={top}': {'model': f'create:block/fluid_tank/block_{end}{suffix}'}
                for (bottom, top), end in ends.items() for shape, suffix in TANK_SHAPES.items()}})
            sprite = f'esoterra_core:block/{tank}'
            write_json(asset('models', 'item', tank + '.json'), {
                'parent': 'create:block/fluid_tank/block_single_window',
                'textures': {'0': sprite + '_top', '1': sprite, '4': sprite + '_inner', '5': sprite + '_window_single',
                             'particle': sprite}})

    for m, _ in MOLTEN:
        # molten metal is drawn as a fluid; its block model only gives the particles
        write_json(asset('models', 'block', f'molten_{m}.json'),
                   {'textures': {'particle': f'esoterra_core:block/molten_{m}_still'}})
        write_json(asset('blockstates', f'molten_{m}.json'), {'variants': {'': {'model': f'esoterra_core:block/molten_{m}'}}})
        write_json(asset('models', 'item', f'molten_{m}_bucket.json'),
                   {'parent': 'forge:item/bucket_drip', 'loader': 'forge:fluid_container',
                    'fluid': f'esoterra_core:molten_{m}'})
        # rough metal stands in layers, as snow does
        variants = {}
        for layers in range(1, 9):
            name = f'rough_{m}' if layers == 8 else f'rough_{m}_height{2 * layers}'
            tex = f'esoterra_core:block/rough_{m}'
            if layers == 8:
                model = {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}}
            else:
                h = 2 * layers
                model = {'parent': 'minecraft:block/block', 'textures': {'particle': tex, 'texture': tex},
                         'elements': [{'from': [0, 0, 0], 'to': [16, h, 16], 'faces': {
                             'down': {'uv': [0, 0, 16, 16], 'texture': '#texture', 'cullface': 'down'},
                             'up': {'uv': [0, 0, 16, 16], 'texture': '#texture'},
                             **{side: {'uv': [0, 16 - h, 16, 16], 'texture': '#texture', 'cullface': side}
                                for side in ('north', 'south', 'east', 'west')}}}]}
            write_json(asset('models', 'block', name + '.json'), model)
            variants[f'layers={layers}'] = {'model': f'esoterra_core:block/{name}'}
        write_json(asset('blockstates', f'rough_{m}.json'), {'variants': variants})

    for metal in ('steel', 'aluminium'):
        write_json(asset('models', 'block', f'{metal}_block.json'),
                   {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{metal}_block'}})
        write_json(asset('models', 'item', f'{metal}_block.json'), {'parent': f'esoterra_core:block/{metal}_block'})
        write_json(asset('blockstates', f'{metal}_block.json'),
                   {'variants': {'': {'model': f'esoterra_core:block/{metal}_block'}}})

    # the crucible: its frame stands as the block, its pot (which tips) and the shaft's end are partial models drawn by
    # CrucibleRenderer, which also draws all of a big crucible, so a formed block shows nothing of its own
    textures = {'pot': 'esoterra_core:block/crucible', 'inside': 'esoterra_core:block/crucible_inside',
                'frame': 'esoterra_core:block/crucible_frame', 'particle': 'esoterra_core:block/crucible'}
    big = dict(textures, pot='esoterra_core:block/crucible_large', inside='esoterra_core:block/crucible_large_inside')
    write_json(asset('models', 'block', 'crucible', 'frame.json'),
               {'parent': 'minecraft:block/block', 'textures': textures, 'elements': frame_elements(False)})
    write_json(asset('models', 'block', 'crucible', 'frame_large.json'),
               {'textures': big, 'elements': frame_elements(True)})
    write_json(asset('models', 'block', 'crucible', 'pot.json'),
               {'parent': 'minecraft:block/block', 'textures': textures, 'elements': pot_elements(False)})
    write_json(asset('models', 'block', 'crucible', 'pot_large.json'),
               {'textures': big, 'elements': pot_elements(True)})
    write_json(asset('models', 'block', 'crucible', 'formed.json'), {'textures': {'particle': 'esoterra_core:block/crucible'}})
    write_json(asset('models', 'block', 'crucible', 'shaft.json'), {
        'parent': 'minecraft:block/block',
        'textures': {'0': 'create:block/axis', '1': 'create:block/axis_top', 'particle': 'create:block/axis'},
        'elements': [{'from': [6, 6, 13], 'to': [10, 10, 16], 'faces': {
            'north': {'uv': [6, 6, 10, 10], 'rotation': 180, 'texture': '#1'},
            'east': {'uv': [6, 0, 10, 3], 'rotation': 270, 'texture': '#0'},
            'south': {'uv': [6, 6, 10, 10], 'texture': '#1'},
            'west': {'uv': [6, 0, 10, 3], 'rotation': 90, 'texture': '#0'},
            'up': {'uv': [6, 0, 10, 3], 'rotation': 180, 'texture': '#0'},
            'down': {'uv': [6, 0, 10, 3], 'texture': '#0'}}}]})
    write_json(asset('models', 'item', 'crucible.json'), {
        'parent': 'minecraft:block/block', 'textures': textures,
        'elements': frame_elements(False) + pot_elements(False)})
    write_json(asset('blockstates', 'crucible.json'), {'variants': {
        f'facing={f},formed={formed}': (
            {'model': 'esoterra_core:block/crucible/formed'} if formed == 'true'
            else dict({'model': 'esoterra_core:block/crucible/frame'}, **({'y': 90} if f in ('east', 'west') else {})))
        for f in ('north', 'east', 'south', 'west') for formed in ('false', 'true')}})
    write_json(asset('models', 'item', 'unfired_crucible.json'), {
        'parent': 'esoterra_core:block/crucible/pot',
        'textures': {'pot': 'esoterra_core:block/unfired_crucible', 'inside': 'esoterra_core:block/unfired_crucible',
                     'particle': 'esoterra_core:block/unfired_crucible'}})
    # the sand molds' models are gen_molds.py's (0.47.2: the molds are blocks)

# what each metal's ingot, nugget, block, sheet, raw ore and crushed ore are called, as tags or items; None where
# there is none. The crucible melts them all, an ingot's worth (90 mB) apiece, a block's nine
METAL_FORMS = {
    'iron': {'nugget': True, 'sheet': True, 'raw': True},
    'gold': {'nugget': True, 'sheet': True, 'raw': True},
    'copper': {'nugget': True, 'sheet': True, 'raw': True},
    'zinc': {'nugget': True, 'sheet': False, 'raw': True},
    'brass': {'nugget': True, 'sheet': True, 'raw': False},
    'steel': {'nugget': True, 'sheet': True, 'raw': False},
    'netherite': {'nugget': False, 'sheet': False, 'raw': False},
    'aluminium': {'nugget': True, 'sheet': True, 'raw': False},
    # tin and lead (0.45.0, gen_metals): cassiterite and galena are no raw ore, so the crucible doesn't melt them
    'tin': {'nugget': True, 'sheet': False, 'raw': False},
    'lead': {'nugget': True, 'sheet': True, 'raw': False},
    'bronze': {'nugget': True, 'sheet': False, 'raw': False},
    # solder is cast into bars, and has no nugget or block
    'solder': {'nugget': False, 'sheet': False, 'raw': False, 'block': False},
    # pig iron is cast into pigs, and has no nugget or block
    'pig_iron': {'nugget': False, 'sheet': False, 'raw': False, 'block': False},
    # the old metals (0.121.0, gen_old_metals): their ores are roasted, cupelled or alloyed, never raw
    'silver': {'nugget': True, 'sheet': False, 'raw': False},
    'antimony': {'nugget': True, 'sheet': False, 'raw': False},
    'bismuth': {'nugget': True, 'sheet': False, 'raw': False},
    # the light metals (0.122.0, gen_earths): won from their chlorides by a current, never mined
    'magnesium': {'nugget': True, 'sheet': False, 'raw': False},
    'calcium': {'nugget': True, 'sheet': False, 'raw': False},
    'strontium': {'nugget': True, 'sheet': False, 'raw': False},
    'barium': {'nugget': True, 'sheet': False, 'raw': False},
    # the refinery leftovers (0.124.0, gen_refinery): plated, cemented or electrolysed out of liquors, never mined
    'gallium': {'nugget': True, 'sheet': False, 'raw': False},
    'cadmium': {'nugget': True, 'sheet': False, 'raw': False},
    'indium': {'nugget': True, 'sheet': False, 'raw': False},
    'thallium': {'nugget': True, 'sheet': False, 'raw': False},
    # the hard metals (0.127.0, gen_hard_metals): nickel is cast from carbonyl pellets, never mined; nichrome is an
    # alloy, cast into ingots for the coil winder
    'nickel': {'nugget': True, 'sheet': True, 'raw': False},
    'nichrome': {'nugget': False, 'sheet': False, 'raw': False, 'block': False},
    # the pegmatites (0.128.0, gen_pegmatites): lithium is split out of its molten chloride, never mined
    'lithium': {'nugget': True, 'sheet': False, 'raw': False},
    # the rare earths (0.129.0, gen_rare_earths): the four cast out of the Electrolyser's melt of their oxides, never
    # mined
    'lanthanum': {'nugget': True, 'sheet': False, 'raw': False},
    'cerium': {'nugget': True, 'sheet': False, 'raw': False},
    'praseodymium': {'nugget': True, 'sheet': False, 'raw': False},
    'neodymium': {'nugget': True, 'sheet': False, 'raw': False},
    # the uranium ores (0.131.0, gen_uranium): uranium is reduced out of its fluoride in a sealed can, never mined
    'uranium': {'nugget': True, 'sheet': False, 'raw': False},
}
# patterns pressed into sand for a mold: anything ingot-shaped, brick included, or block-shaped
INGOT_PATTERNS = ['minecraft:iron_ingot', 'minecraft:gold_ingot', 'minecraft:copper_ingot', 'create:zinc_ingot',
                  'create:brass_ingot', 'esoterra_core:steel_ingot', 'minecraft:netherite_ingot', 'minecraft:brick',
                  'esoterra_core:aluminium_ingot', 'esoterra_core:tin_ingot', 'esoterra_core:lead_ingot', 'esoterra_core:bronze_ingot',
                  'esoterra_core:solder_bar', 'esoterra_core:pig_iron', 'esoterra_core:silver_ingot',
                  'esoterra_core:antimony_ingot', 'esoterra_core:bismuth_ingot', 'esoterra_core:magnesium_ingot',
                  'esoterra_core:calcium_ingot', 'esoterra_core:strontium_ingot', 'esoterra_core:barium_ingot',
                  'esoterra_core:gallium_ingot', 'esoterra_core:cadmium_ingot', 'esoterra_core:indium_ingot',
                  'esoterra_core:thallium_ingot']
BLOCK_PATTERNS = ['minecraft:iron_block', 'minecraft:gold_block', 'minecraft:copper_block', 'create:zinc_block',
                  'create:brass_block', 'esoterra_core:steel_block', 'minecraft:netherite_block', 'minecraft:bricks',
                  'esoterra_core:aluminium_block', 'esoterra_core:tin_block', 'esoterra_core:lead_block', 'esoterra_core:bronze_block',
                  'esoterra_core:silver_block', 'esoterra_core:antimony_block', 'esoterra_core:bismuth_block',
                  'esoterra_core:magnesium_block', 'esoterra_core:calcium_block', 'esoterra_core:strontium_block',
                  'esoterra_core:barium_block', 'esoterra_core:gallium_block', 'esoterra_core:cadmium_block',
                  'esoterra_core:indium_block', 'esoterra_core:thallium_block']


# Immersive Weathering's stages of iron, each with an item tag of what it smelted back into an ingot until 0.92.0
IW_IRON_STAGES = ('clean', 'exposed', 'weathered', 'rusted')


def melting(path, ingredient, metal, amount, heat=None):
    """What the crucible melts `ingredient` into. With no `heat` it melts at its metal's own heat (MeltingRecipe)."""
    obj = {'type': 'esoterra_core:melting', 'ingredient': ingredient,
           'result': {'fluid': f'esoterra_core:molten_{metal}', 'amount': amount}}
    if heat:
        obj['heat'] = heat
    recipe('melting/' + path, obj)


# the ingots in each piece of gear, as crafted
GEAR_INGOTS = {'helmet': 5, 'chestplate': 8, 'leggings': 7, 'boots': 4,
               'sword': 2, 'pickaxe': 3, 'axe': 3, 'shovel': 1, 'hoe': 2}
# Create's copper diving gear as crafted (the backtank is a block and three ingots)
CREATE_DIVING_GEAR = {'diving_helmet': 5, 'diving_boots': 4, 'backtank': 12}


def gear_melting():
    """Tools and armour melt back into half the metal they were made of (45 mB an ingot), worn or not."""
    def gear(path, ingredient, metal, ingots):
        melting(path, ingredient, metal, 45 * ingots)

    for metal, prefix in (('iron', 'iron'), ('gold', 'golden')):
        for piece, ingots in GEAR_INGOTS.items():
            gear(f'{prefix}_{piece}', item(f'minecraft:{prefix}_{piece}'), metal, ingots)
        # horse armour has no recipe; it holds a chestplate's worth
        gear(f'{prefix}_horse_armor', item(f'minecraft:{prefix}_horse_armor'), metal, GEAR_INGOTS['chestplate'])
    gear('shears', item('minecraft:shears'), 'iron', 2)
    # chainmail has no recipe either, and is as much iron as iron armour
    for piece in ('helmet', 'chestplate', 'leggings', 'boots'):
        gear(f'chainmail_{piece}', item(f'minecraft:chainmail_{piece}'), 'iron', GEAR_INGOTS[piece])
    for piece, ingots in CREATE_DIVING_GEAR.items():
        gear(f'copper_{piece}', item(f'create:copper_{piece}'), 'copper', ingots)
    # netherite gear is made of one netherite ingot; the diamonds or copper under it are lost
    for piece in GEAR_INGOTS:
        gear(f'netherite_{piece}', item(f'minecraft:netherite_{piece}'), 'netherite', 1)
    for piece in CREATE_DIVING_GEAR:
        gear(f'netherite_{piece}', item(f'create:netherite_{piece}'), 'netherite', 1)


def gen_crucible_data():
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'crucible.json'), loot_self('crucible'))
    for metal, forms in METAL_FORMS.items():
        melting(f'{metal}_ingot', {'tag': f'forge:ingots/{metal}'}, metal, 90)
        if forms.get('block', True):
            melting(f'{metal}_block', {'tag': f'forge:storage_blocks/{metal}'}, metal, 810)
        if forms['nugget']:
            melting(f'{metal}_nugget', {'tag': f'forge:nuggets/{metal}'}, metal, 10)
        if forms['sheet']:
            melting(f'{metal}_sheet', {'tag': f'forge:plates/{metal}'}, metal, 90)
        if forms['raw']:
            melting(f'raw_{metal}', {'tag': f'forge:raw_materials/{metal}'}, metal, 90)
            melting(f'raw_{metal}_block', {'tag': f'forge:storage_blocks/raw_{metal}'}, metal, 810)
    # blister steel only needs the press to beat it into ingots, but melts as well as any steel
    melting('blister_steel', item('esoterra_core:blister_steel'), 'steel', 90)
    # vanilla's own copper and gold ore blocks, wherever one still turns up, melt for the ingot they smelted into until
    # 0.92.0 (the nether's gold ore too: mined, it gives nuggets as ever)
    melting('copper_ore', [item('minecraft:copper_ore'), item('minecraft:deepslate_copper_ore')], 'copper', 90)
    melting('gold_ore', [item('minecraft:gold_ore'), item('minecraft:deepslate_gold_ore'),
                         item('minecraft:nether_gold_ore')], 'gold', 90)
    # Immersive Weathering's iron blocks, doors and trapdoors, which it smelted back into an ingot until 0.92.0, when
    # it is there
    for stage in IW_IRON_STAGES:
        write_json(data('esoterra_core', 'recipes', 'melting', f'immersive_weathering_{stage}_iron.json'), {
            'conditions': [{'type': 'forge:mod_loaded', 'modid': 'immersive_weathering'}],
            'type': 'esoterra_core:melting', 'ingredient': {'tag': f'immersive_weathering:{stage}_iron_smelting'},
            'result': {'fluid': 'esoterra_core:molten_iron', 'amount': 90}})
    gear_melting()

    def alloying(name, fluids, result, amount, heat, time, items=()):
        recipe('alloying/' + name, {
            'type': 'esoterra_core:alloying',
            'fluids': [{'fluid': f'esoterra_core:molten_{m}', 'amount': a} for m, a in fluids],
            'items': [{'ingredient': i, 'count': c} for i, c in items],
            'result': {'fluid': f'esoterra_core:molten_{result}', 'amount': amount}, 'heat': heat, 'time': time})
    # brass as Create's heated mixer made it until 0.92.0: an ingot each of copper and zinc
    alloying('brass', [('copper', 90), ('zinc', 90)], 'brass', 180, 'searing', 40)
    # crucible steel: four ingots of iron and a coke, in a quarter of the time a cementation pack takes
    alloying('steel', [('iron', 360)], 'steel', 360, 'blazing', 200, items=[({'tag': 'esoterra_core:coke'}, 1)])
    # netherite as vanilla makes it: four gold ingots and four scrap for an ingot
    alloying('netherite', [('gold', 360)], 'netherite', 90, 'blazing', 200,
             items=[(item('minecraft:netherite_scrap'), 4)])

    # nine steel ingots make a block of steel, as any metal's do, and it breaks back down; aluminium the same
    for metal in ('steel', 'aluminium'):
        recipe(f'{metal}_block', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
            'key': {'I': {'tag': f'forge:ingots/{metal}'}}, 'result': item(f'esoterra_core:{metal}_block')})
        recipe(f'{metal}_ingot_from_block', {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item(f'esoterra_core:{metal}_block')],
            'result': item(f'esoterra_core:{metal}_ingot', 9)})

    # a crucible is shaped from clay like a pot and fired Hot
    recipe('unfired_crucible', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['C C', 'C C', 'CCC'],
        'key': {'C': item('minecraft:clay_ball')}, 'result': item('esoterra_core:unfired_crucible')})
    firing('crucible', item('esoterra_core:unfired_crucible'), 'esoterra_core:crucible', 'hot', 400)

    # sand molds: a Mechanical Press rams sand round a pattern in a basin, and the pattern comes back out
    for pattern in INGOT_PATTERNS:
        recipe(f'compacting/sand_ingot_mold_from_{pattern.split(":")[1]}', {
            'type': 'create:compacting', 'ingredients': [item('minecraft:sand'), item(pattern)],
            'results': [item('esoterra_core:sand_ingot_mold'), item(pattern)]})
    for pattern in BLOCK_PATTERNS:
        recipe(f'compacting/sand_block_mold_from_{pattern.split(":")[1]}', {
            'type': 'create:compacting', 'ingredients': [item('minecraft:sand')] * 4 + [item(pattern)],
            'results': [item('esoterra_core:sand_block_mold'), item(pattern)]})


# what rust does to this mod's iron pipes, pumps and tanks (Leaks): rusted through, they drip, and leak only with the
# server config's rustedIronLeaks on (0.22.1)
# what rain does to steel ones (Taran, 0.28.0: steel rusts, but only to the first stage)
STEEL_RUST = 'Left wet it gets _spotted with rust_, but never worse, so it never leaks. _Wax_ it to keep it bright.'
IRON_RUST = ('Left wet it _rusts_, and rusted through it _drips_; with the _rustedIronLeaks_ setting on it _leaks_ too, '
             '_1 mB a tick_ for every rusted block{}. Scrape it with an _axe_, clean it with _acid_ or _wax_ it to stop '
             'that.')
# what heat does to aluminium ones (Overheating)
ALUMINIUM_MELTS = ('Never weathers, but holds fluids only up to _Warm_: with anything _Hot_ inside or beside it (lava, '
                   'fire, a lit Furnace, a Blaze Burner, molten metal) it _melts_ into rough aluminium.')


def fluid_lang():
    lang = {
        'esoterra_core.tooltip.fluid_ceiling': 'Holds fluids up to %s',
        'esoterra_core.boiler.pressure': 'Pressure',
        'esoterra_core.boiler.venting': 'Venting spare steam through its whistle',
        'esoterra_core.boiler.building': 'Steam for %s more engines is building pressure',
        'death.attack.esoterra_core.scalding': '%1$s was scalded by a bursting boiler',
        'death.attack.esoterra_core.scalding.player': '%1$s was scalded by a bursting boiler while fighting %2$s',
    }
    for m, _ in MOLTEN:
        name = title_case(m)
        lang[f'fluid.esoterra_core.molten_{m}'] = f'Molten {name}'
        lang[f'block.esoterra_core.molten_{m}'] = f'Molten {name}'
        lang[f'item.esoterra_core.molten_{m}_bucket'] = f'Molten {name} Bucket'
        lang[f'block.esoterra_core.rough_{m}'] = f'Rough {name}'
        lang[f'block.esoterra_core.rough_{m}.tooltip.summary'] = (
            f'Molten {m} that _set where it spilled_. Mine it for the {m} back: an ingot for every _90 mB_ in it, '
            'the rest as nuggets.')
    lang['block.esoterra_core.steel_block'] = 'Block of Steel'
    lang['block.esoterra_core.steel_block.tooltip.summary'] = (
        'Left _wet_, it gets _spotted with rust_, as steel parts do, and no rustier. _Wax_ keeps it as it is; an _axe_ '
        'scrapes it back.')
    lang['block.esoterra_core.exposed_steel_block'] = 'Exposed Steel'
    lang['block.esoterra_core.waxed_steel_block'] = 'Waxed Block of Steel'
    lang['block.esoterra_core.waxed_exposed_steel_block'] = 'Waxed Exposed Steel'
    lang['block.esoterra_core.aluminium_block'] = 'Block of Aluminium'

    for m in FLUID_MATERIALS:
        lang[f'block.esoterra_core.{windowed_pipe_name(m)}'] = f'Windowed {title_case(m)} Fluid Pipe'
    for m in ('brass', 'iron', 'aluminium'):
        name = title_case(m)
        lang[f'block.esoterra_core.{pipe_name(m)}'] = f'{name} Fluid Pipe'
        lang[f'block.esoterra_core.{pump_name(m)}'] = f'{name} Mechanical Pump'
        lang[f'block.esoterra_core.{tank_name(m)}'] = f'{name} Fluid Tank'
    lang['block.esoterra_core.brass_fluid_pipe.tooltip.summary'] = (
        'Thin and fine, like brass clockwork, and holds fluids up to _Hot_, like lava. A line with a brass pipe in it '
        'carries only _half_ as much.')
    lang['block.esoterra_core.brass_mechanical_pump.tooltip.summary'] = (
        'Turns no faster than _96 RPM_, like every brass support. Holds fluids up to _Hot_.')
    lang['block.esoterra_core.brass_mechanical_pump.tooltip.condition1'] = 'Its handwheel'
    lang['block.esoterra_core.brass_mechanical_pump.tooltip.behaviour1'] = (
        'Sets the _most it lets through_, from _1 to 24 mB a tick_, all it moves at 96 RPM. _Hold right-click_ on the '
        'handwheel to set it.')
    lang['esoterra_core.pump.max_flow'] = 'Max Flow (mB/t)'
    lang['esoterra_core.pump.max_flow.row'] = 'mB/t'
    lang['esoterra_core.pump.max_flow.value'] = '%s mB/t'
    lang['block.esoterra_core.brass_fluid_tank.tooltip.summary'] = (
        'Holds fluids up to _Hot_ and makes a _boiler_ as Create\'s tanks do, for _Brass Steam Engines_. Brass tanks '
        'make a vat like any other, but _no mixer_ fits one.')
    rust = IRON_RUST
    lang['block.esoterra_core.iron_fluid_pipe.tooltip.summary'] = (
        'Holds fluids up to _Hot_, like copper. ' + rust.format(' while fluid goes through'))
    lang['block.esoterra_core.iron_mechanical_pump.tooltip.summary'] = (
        'Turns up to _256 RPM_ like Create\'s, and holds fluids up to _Hot_. ' + rust.format(' while fluid goes through'))
    lang['block.esoterra_core.iron_fluid_tank.tooltip.summary'] = (
        'Holds fluids up to _Hot_ and makes a _boiler_ as Create\'s tanks do, for _Iron Steam Engines_. '
        + rust.format(' while it holds anything'))
    melts = ALUMINIUM_MELTS
    lang['block.esoterra_core.aluminium_fluid_pipe.tooltip.summary'] = 'Light and soft. ' + melts
    lang['block.esoterra_core.aluminium_mechanical_pump.tooltip.summary'] = (
        'Turns up to _512 RPM_ on a _polyethylene bushing_, and _heats up_ turning fast, as aluminium supports '
        'do. ' + melts)
    lang['block.esoterra_core.aluminium_fluid_tank.tooltip.summary'] = (
        'Makes _no boiler_, so no steam engine goes on it, and a vat of aluminium tanks takes only an _aluminium '
        'mixer_. ' + melts)
    lang['block.esoterra_core.steel_fluid_pipe'] = 'Steel Fluid Pipe'
    lang['block.esoterra_core.steel_fluid_pipe.tooltip.summary'] = (
        'Holds fluids up to _Searing_: molten copper, gold and brass. Iron, steel and netherite are too hot for any '
        'pipe: _pour_ them from a crucible. ' + STEEL_RUST)
    lang['block.esoterra_core.steel_mechanical_pump'] = 'Steel Mechanical Pump'
    lang['block.esoterra_core.steel_mechanical_pump.tooltip.summary'] = (
        'Turns up to _512 RPM_, twice what Create\'s pump takes, and holds fluids up to _Searing_. ' + STEEL_RUST)
    lang['block.esoterra_core.steel_fluid_tank'] = 'Steel Fluid Tank'
    lang['block.esoterra_core.steel_fluid_tank.tooltip.summary'] = (
        'Holds fluids up to _Searing_. As a boiler for _Steel Steam Engines_ it boils no water and wants no fire: it '
        'runs only on _pressurised steam_ piped in, every _10 mB a tick_ a level. It is _compact_, a level for every '
        '_two_ tanks, but steam its engines do not use builds _pressure_. ' + STEEL_RUST)
    lang['block.esoterra_core.steel_fluid_tank.tooltip.condition1'] = 'With a steam whistle'
    lang['block.esoterra_core.steel_fluid_tank.tooltip.behaviour1'] = 'The whistle _vents_ the spare steam, screaming.'
    lang['block.esoterra_core.steel_fluid_tank.tooltip.condition2'] = 'Without one'
    lang['block.esoterra_core.steel_fluid_tank.tooltip.behaviour2'] = (
        'It hisses and groans, then _bursts_: its tanks fall, what they held is lost and the steam _scalds_ whoever '
        'is near.')

    lang.update({
        'block.esoterra_core.crucible': 'Crucible',
        'block.esoterra_core.crucible.tooltip.summary': (
            'Melts metal, ore, and metal _tools and armour_ (into half their metal) with the heat _underneath_ it, '
            'and _tips over_ as its shaft turns to pour. Copper, tin, lead, zinc and gold are all _cast_ from one. '
            '_27 placed as a cube_ join into one big crucible.'),
        'block.esoterra_core.crucible.tooltip.condition1': 'Heat',
        'block.esoterra_core.crucible.tooltip.behaviour1': (
            'Tin and lead melt _Warm_; zinc and aluminium _Hot_; copper, gold and brass _Searing_; iron, steel and '
            'netherite _Blazing_. A _Furnace_ under it heats it as hot as the Furnace is, a _Beehive Oven_ as hot as '
            'its chamber. A big crucible needs heat under _every column_, and melts nine times as fast.'),
        'block.esoterra_core.crucible.tooltip.condition2': 'Turning its shaft',
        'block.esoterra_core.crucible.tooltip.behaviour2': (
            '_A full turn_ lays it on its side, and turning back stands it up. It pours whatever rises _over the lip_ '
            'onto what is in front: a _sand mold_ on a depot or belt, a tank, another crucible, or the ground.'),
        'block.esoterra_core.crucible.tooltip.condition3': 'Alloys',
        'block.esoterra_core.crucible.tooltip.behaviour3': (
            '_Copper and zinc_ join as brass; _iron and coal coke_ as steel; _gold and netherite scrap_ as '
            'netherite.'),
        'item.esoterra_core.unfired_crucible': 'Unfired Crucible',
        'item.esoterra_core.unfired_crucible.tooltip.summary': 'Clay shaped into a pot. Fire it _Hot_ in a furnace for a '
                                                         '_Crucible_.',
        'block.esoterra_core.sand_ingot_mold': 'Sand Ingot Mold',
        'block.esoterra_core.sand_ingot_mold.tooltip.summary': (
            'Sand rammed round an ingot, or a brick, by a _Mechanical Press_ in a basin. Set it down, or on a depot '
            'or belt, under a crucible\'s stream: it takes _90 mB_ of metal; full, it _sets_, and an _ingot_ breaks '
            'out of the sand.'),
        'block.esoterra_core.sand_block_mold': 'Sand Block Mold',
        'block.esoterra_core.sand_block_mold.tooltip.summary': (
            'Sand rammed round a block by a _Mechanical Press_ in a basin. Set it down, or on a depot or belt, under '
            'a crucible\'s stream: it takes _810 mB_ of metal; full, it _sets_, and a _block_ breaks out of the '
            'sand.'),
        'esoterra_core.mold.empty': 'Empty: takes %s mB',
        'esoterra_core.mold.holds': 'Holds %s of %s mB of %s',
        'esoterra_core.mold.setting': 'Full of %s, setting',
        'esoterra_core.goggles.crucible.big': 'Big Crucible',
        'esoterra_core.goggles.crucible.every_column': 'Every column needs heat beneath it',
        'esoterra_core.goggles.crucible.holds': 'Holds %s of %s mB',
        'esoterra_core.goggles.crucible.alloying': 'Making %s: %s%%',
        'esoterra_core.goggles.crucible.tipped': 'Tipped %s\u00b0',
        'esoterra_core.goggles.crucible.pouring': 'Tipped %s\u00b0, pouring',
    })

    # Create's copper pipes, pumps and tanks, dropped weathered or waxed, say so under their name; iron ones and iron
    # and steel machines say how rusted they are
    for waxed in ('', 'waxed_'):
        for stage in ([''] if waxed else []) + ['exposed', 'weathered', 'oxidized']:
            key = (waxed + stage).rstrip('_')
            if key:
                lang[f'esoterra_core.patina.{key}'] = title_case(key)
                lang[f'esoterra_core.rust.{key}'] = title_case(key.replace('oxidized', 'rusted'))
    return lang


def gen_fluid_part_recipes():
    """Pipes, pumps and tanks made as Create makes its copper ones, in their own metal: a sheet either side of an ingot
    makes four pipes, a pipe and the metal's cog a pump, and a sheet above and below a barrel a tank. The aluminium pump
    takes a polyethylene bushing too, as every aluminium support does. Create's chute is iron's sheet, ingot and
    sheet upright and its item vault iron's sheet, barrel and sheet, so iron pipes are made only across and an iron
    tank has its sheets either side of the barrel."""
    for m in FLUID_MATERIALS:
        pipe = f'esoterra_core:{pipe_name(m)}'
        keys = {'S': {'tag': f'forge:plates/{m}'}, 'C': {'tag': f'forge:ingots/{m}'}}
        patterns = [(pipe_name(m), ['SCS'])]
        if m != 'iron':
            patterns.append((pipe_name(m) + '_vertical', ['S', 'C', 'S']))
        for name, pattern in patterns:
            recipe(name, {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': keys,
                          'result': item(pipe, 4)})
        if m in PUMP_MATERIALS:
            ingredients = [item(f'esoterra_core:{PUMP_COGS.get(m, m)}_cogwheel'), item(pipe)]
            if m == 'aluminium':
                ingredients.append({'tag': 'esoterra_core:polyethylene'})
            recipe(pump_name(m), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                  'ingredients': ingredients, 'result': item(f'esoterra_core:{pump_name(m)}')})
        if m in ELECTRIC_PUMP_MATERIALS:
            recipe(electric_pump_name(m), {
                'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                'ingredients': [item('powergrid:electric_motor'), item(pipe)],
                'result': item(f'esoterra_core:{electric_pump_name(m)}')})
        if m in TANK_MATERIALS:
            pattern = ['SBS'] if m == 'iron' else ['S', 'B', 'S']
            recipe(tank_name(m), {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
                                  'key': {'S': {'tag': f'forge:plates/{m}'}, 'B': {'tag': 'forge:barrels/wooden'}},
                                  'result': item(f'esoterra_core:{tank_name(m)}')})


def gen_fluid_data():
    for m in FLUID_MATERIALS:
        for block in fluid_blocks(m):
            name = block.split(':')[1]
            write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
        # a windowed pipe gives back its pipe, as Create's glass pipe its copper one; keep_patina keeps its rust
        loot = loot_self(pipe_name(m))
        write_json(data('esoterra_core', 'loot_tables', 'blocks', windowed_pipe_name(m) + '.json'), loot)
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'steel_block.json'), loot_self('steel_block'))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'aluminium_block.json'), loot_self('aluminium_block'))
    gen_crucible_data()

    # how hot a fluid each part holds (FluidHeat.ceiling); untagged blocks hold anything
    write_json(data('esoterra_core', 'tags', 'blocks', 'fluid_ceiling', 'cold.json'), tag(PVC_BLOCKS))
    write_json(data('esoterra_core', 'tags', 'blocks', 'fluid_ceiling', 'warm.json'),
               tag(rated_fluid_blocks('aluminium')))
    write_json(data('esoterra_core', 'tags', 'blocks', 'fluid_ceiling', 'hot.json'),
               tag(CREATE_FLUID_BLOCKS + rated_fluid_blocks('brass') + rated_fluid_blocks('iron')))
    write_json(data('esoterra_core', 'tags', 'blocks', 'fluid_ceiling', 'searing.json'),
               tag(rated_fluid_blocks('steel') + rated_fluid_blocks('nickel')))
    gen_fluid_part_recipes()
    # how hot each fluid is (FluidHeat.of); fluids with no tag go by their temperature
    for heat in ('warm', 'hot', 'searing', 'blazing'):
        fluids = [f'esoterra_core:{flow}molten_{m}' for m, h in MOLTEN if h == heat for flow in ('', 'flowing_')]
        if heat == 'hot':
            fluids = ['minecraft:lava', 'minecraft:flowing_lava'] + fluids
        write_json(data('esoterra_core', 'tags', 'fluids', 'heat', heat + '.json'), tag(fluids))

    # rough metal needs the pickaxe its metal's block needs
    write_json(data('minecraft', 'tags', 'blocks', 'needs_stone_tool.json'),
               tag([f'esoterra_core:rough_{m}' for m in ('iron', 'copper', 'zinc', 'brass', 'steel', 'aluminium')]
                   + ['esoterra_core:aluminium_block']))
    write_json(data('minecraft', 'tags', 'blocks', 'needs_iron_tool.json'),
               tag(['esoterra_core:rough_gold', 'esoterra_core:steel_block', 'esoterra_core:titanium_block']
                   + [f'esoterra_core:{b}' for bs in WEATHERED_METAL_BLOCKS.values() for b in bs] + tinted_titanium_blocks()
                   + titanium_plating_blocks()))
    write_json(data('minecraft', 'tags', 'blocks', 'needs_diamond_tool.json'), tag(['esoterra_core:rough_netherite']))
    write_json(data('forge', 'tags', 'blocks', 'storage_blocks', 'steel.json'), tag(['esoterra_core:steel_block']))
    write_json(data('forge', 'tags', 'items', 'storage_blocks', 'steel.json'), tag(['esoterra_core:steel_block']))
    for kind in ('blocks', 'items'):
        write_json(data('forge', 'tags', kind, 'storage_blocks', 'aluminum.json'), tag(['esoterra_core:aluminium_block']))
        write_json(data('forge', 'tags', kind, 'storage_blocks', 'aluminium.json'),
                   tag(['esoterra_core:aluminium_block', {'id': '#forge:storage_blocks/aluminum', 'required': False}]))
    write_json(data('minecraft', 'tags', 'blocks', 'beacon_base_blocks.json'),
               tag(['esoterra_core:steel_block', 'esoterra_core:aluminium_block', 'esoterra_core:titanium_block']
                   + [f'esoterra_core:{b}' for bs in WEATHERED_METAL_BLOCKS.values() for b in bs] + tinted_titanium_blocks()))
    # what a bursting steel boiler does to whoever is near (PressureBoilerData)
    write_json(data('esoterra_core', 'damage_type', 'scalding.json'),
               {'message_id': 'esoterra_core.scalding', 'scaling': 'when_caused_by_living_non_player', 'exhaustion': 0.1,
                'effects': 'burning'})
    # chlorine choking whoever is in its cloud (ChlorineCloud); armour does nothing for it
    write_json(data('esoterra_core', 'damage_type', 'chlorine.json'),
               {'message_id': 'esoterra_core.chlorine', 'scaling': 'when_caused_by_living_non_player', 'exhaustion': 0.0})
    write_json(data('minecraft', 'tags', 'damage_type', 'bypasses_armor.json'),
               tag(['esoterra_core:chlorine', 'esoterra_core:carbon_dioxide', 'esoterra_core:sour_gas', 'esoterra_core:sulfur_dioxide']))
    # running out of air in a pool of CO2 (CarbonDioxideCloud), as drowning does
    write_json(data('esoterra_core', 'damage_type', 'carbon_dioxide.json'),
               {'message_id': 'esoterra_core.carbon_dioxide', 'scaling': 'when_caused_by_living_non_player', 'exhaustion': 0.0})
    # where water taken by bucket, pump or hose pulley is salt water, and where it is cold water (WildWater)
    write_json(data('esoterra_core', 'tags', 'worldgen', 'biome', 'salt_water.json'),
               tag(['#minecraft:is_ocean', '#minecraft:is_beach']))
    # every snowy biome, whatever its climate says: WWOO gives snowy plains, taigas and beaches patches where it rains,
    # and ice spikes, groves and frozen rivers rain all over
    write_json(data('esoterra_core', 'tags', 'worldgen', 'biome', 'cold_water.json'),
               tag(['#forge:is_snowy', 'minecraft:frozen_river']))

# ------------------------------------------------------------------------------------------------ steam engines

# every metal whose tanks make a boiler has a steam engine of its own (FluidPartMaterial.hasEngine); aluminium tanks
# make none
ENGINE_MATERIALS = ['brass', 'iron', 'steel']
# how Create turns its engine for each way it stands, on the floor, a wall or a ceiling, facing away from its tank:
# (x, y) degrees
ENGINE_TURNS = {'ceiling': {'east': (180, 270), 'north': (180, 180), 'south': (180, 0), 'west': (180, 90)},
                'floor': {'east': (0, 90), 'north': (0, 0), 'south': (0, 180), 'west': (0, 270)},
                'wall': {'east': (90, 90), 'north': (90, 0), 'south': (90, 180), 'west': (90, 270)}}


def engine_name(m):
    return f'{m}_steam_engine'


def gen_steam_engines():
    """Steam engines in brass, iron and steel (Taran, 0.24.0), each going on its own metal's tanks alone
    (MetalSteamEngineBlock): Create's engine with its body in the metal's colours. Its piston and linkage, which Create
    draws as it runs, stay as they are. Made as Create makes its own, on a block of the metal instead of copper."""
    for n, m in enumerate(ENGINE_MATERIALS):
        name = engine_name(m)
        sprite = f'esoterra_core:block/{name}'
        save_png(recolour('engine', m, 1500 + n), asset('textures', 'block', name + '.png'))
        write_json(asset('models', 'block', name + '.json'), {
            'parent': 'create:block/steam_engine/block', 'textures': {'1': sprite, 'particle': sprite}})
        write_json(asset('models', 'item', name + '.json'), {
            'parent': 'create:block/steam_engine/item',
            'textures': {'0': 'create:block/cam_linkage', '1': sprite, 'particle': sprite}})
        variants = {}
        for face, turns in ENGINE_TURNS.items():
            for facing, (x, y) in turns.items():
                variant = {'model': f'esoterra_core:block/{name}'}
                if x:
                    variant['x'] = x
                if y:
                    variant['y'] = y
                for waterlogged in ('false', 'true'):
                    variants[f'face={face},facing={facing},waterlogged={waterlogged}'] = variant
        write_json(asset('blockstates', name + '.json'), {'variants': variants})
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
        recipe(name, {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['P', 'A', 'B'],
                      'key': {'P': {'tag': 'forge:plates/gold'}, 'A': item('create:andesite_alloy'),
                              'B': {'tag': f'forge:storage_blocks/{m}'}},
                      'result': item(f'esoterra_core:{name}')})


# the boiler gauges drawn in other metals, by the prefix of their names: each engine metal's, iron's at each stage of
# rust, Create's copper weathered and steel's one stage of rust, each with the palette it is drawn in
BOILER_GAUGES = dict([(f'{m}_', m) for m in ENGINE_MATERIALS]
                     + [(f'{stage}_iron_', f'{stage}_iron') for stage in RUST_STAGES]
                     + [(f'{stage}_', f'{stage}_copper') for stage in ('exposed', 'weathered', 'oxidized')]
                     + [('exposed_steel_', 'exposed_steel')])


# the bright fittings on Create's boiler gauge, darkest first: the post holding its needle and the bands round its
# casing's sides (its dial face has warm shades of its own, which stay)
GAUGE_FITTINGS = [(175, 102, 79), (191, 121, 85), (206, 137, 90), (228, 157, 99), (247, 175, 108), (251, 195, 125),
                  (255, 212, 140)]


def boiler_gauge_texture(palette, seed):
    """Create's boiler gauge in a metal: its copper casing moved along the metal's palette (recolour), and its bright
    fittings, which recolour leaves, along the light end of it, so that only its glass and dial face are as they were."""
    img = recolour('boiler_gauge', palette, seed, greys=False)
    for y in range(img.height):
        for x in range(img.width):
            px = img.getpixel((x, y))
            if px[3] and px[:3] in GAUGE_FITTINGS and (x >= 16 or y < 16):
                t = 0.4 + 0.6 * GAUGE_FITTINGS.index(px[:3]) / (len(GAUGE_FITTINGS) - 1)
                img.putpixel((x, y), ramp(PALETTES[palette], t) + (255,))
    return img


def gen_boiler_gauges():
    """The gauge a boiler shows once an engine is on it, in the metal of its tanks (Taran, 0.26.0;
    ModPartialModels.boilerGauge): Create's copper casing and the bright fittings on it in the metal's colours, rusting
    with iron tanks and weathering with Create's copper ones, and its glass and dial face as they are."""
    for n, (prefix, palette) in enumerate(BOILER_GAUGES.items()):
        sprite = f'esoterra_core:block/{prefix}boiler_gauge'
        save_png(boiler_gauge_texture(palette, 1600 + n), asset('textures', 'block', f'{prefix}boiler_gauge.png'))
        for part in ('gauge', 'gauge_dial'):
            write_json(asset('models', 'block', 'steam_engine', f'{prefix}{part}.json'), {
                'parent': f'create:block/steam_engine/{part}', 'textures': {'0': sprite, 'particle': sprite}})


def steam_engine_lang():
    lang = {}
    for m in ENGINE_MATERIALS:
        name = title_case(m)
        lang[f'block.esoterra_core.{engine_name(m)}'] = f'{name} Steam Engine'
        lang[f'block.esoterra_core.{engine_name(m)}.tooltip.summary'] = (
            f'Create\'s steam engine in {m}. It runs as Create\'s does, as fast and as strong from each level of its '
            f'boiler, but goes only on _{name} Fluid Tanks_.')
    lang['block.esoterra_core.steel_steam_engine.tooltip.summary'] += (
        ' A steel boiler runs only on _pressurised steam_ piped in. It is _compact_, but _bursts_ unless a whistle '
        'vents the steam its engines do not use.')
    return lang


# Power Grid's electric pump turned to face each way, as its own blockstate turns it
ELECTRIC_PUMP_TURNS = {'down': {'x': 90}, 'east': {'y': 90}, 'north': {}, 'south': {'y': 180}, 'up': {'x': 270},
                       'west': {'y': 270}}
# the stage of rust an iron part's patina shows, by its patina (Patina): its texture's prefix
PATINA_RUST = {'none': '', 'exposed': 'exposed_', 'weathered': 'weathered_', 'oxidized': 'rusted_'}
# steel rusts only to its first stage (Taran, 0.28.0), and steel that went further before looks as rusty as that
STEEL_PATINA_RUST = {'none': '', 'exposed': 'exposed_', 'weathered': 'exposed_', 'oxidized': 'exposed_'}


def rust_looks(m):
    """How a metal's pipes and pumps look at each patina, by their textures' prefixes, or None if it never rusts."""
    return {'iron': PATINA_RUST, 'steel': STEEL_PATINA_RUST}.get(m)


def gen_electric_pumps():
    """Power Grid's electric pump in iron, steel and aluminium (Taran, 0.24.0; MetalElectricPumpBlock), and brass until
    0.26.0: its
    model, with its copper body in the metal's colours and its grey motor as it is. Iron ones rust a stage at a time,
    wax or not, as iron pumps do, and steel ones to their first stage."""
    for m in ELECTRIC_PUMP_MATERIALS:
        n = PUMP_MATERIALS.index(m)  # seeded as when there was a brass one
        name = electric_pump_name(m)
        looks = rust_looks(m)
        for k, prefix in enumerate(dict.fromkeys((looks or {'none': ''}).values())):
            palette = prefix + m if prefix else m
            save_png(recolour('electric_pump', palette, 1510 + 10 * n + k, greys=False),
                     asset('textures', 'block', prefix + name + '.png'))
            sprite = f'esoterra_core:block/{prefix}{name}'
            write_json(asset('models', 'block', prefix + name + '.json'), {
                'parent': 'powergrid:block/electric_pump', 'textures': {'0': sprite, 'particle': sprite}})
        write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{name}'})
        variants = {}
        for facing, turn in ELECTRIC_PUMP_TURNS.items():
            if not looks:
                variants[f'facing={facing}'] = dict({'model': f'esoterra_core:block/{name}'}, **turn)
                continue
            for waxed in ('', 'waxed_'):
                for patina, prefix in looks.items():
                    value = waxed + patina if patina != 'none' else waxed.rstrip('_') or 'none'
                    variants[f'facing={facing},patina={value}'] = dict({'model': f'esoterra_core:block/{prefix}{name}'},
                                                                        **turn)
        write_json(asset('blockstates', name + '.json'), {'variants': variants})


def electric_pump_lang():
    lang = {}
    ceilings = {'iron': 'Hot', 'steel': 'Searing', 'aluminium': 'Warm'}
    speeds = {'iron': 256, 'steel': 512, 'aluminium': 512}
    for m in ELECTRIC_PUMP_MATERIALS:
        name = title_case(m)
        lang[f'block.esoterra_core.{electric_pump_name(m)}'] = f'{name} Electric Pump'
        lang[f'block.esoterra_core.{electric_pump_name(m)}.tooltip.summary'] = (
            f'Power Grid\'s _Electric Pump_ in {m}. It pumps as Power Grid\'s does, faster the more _power_ it takes, '
            f'but only up to _{speeds[m]} RPM_, as fast as {m} mechanical pumps turn, and it _overheats_ on much '
            f'more power than that takes.' + ('' if m == 'aluminium' else f' Holds fluids up to _{ceilings[m]}_.'))
    lang['block.esoterra_core.iron_electric_pump.tooltip.summary'] += ' ' + IRON_RUST.format(' while fluid goes through')
    lang['block.esoterra_core.steel_electric_pump.tooltip.summary'] += ' ' + STEEL_RUST
    lang['block.esoterra_core.aluminium_electric_pump.tooltip.summary'] += ' ' + ALUMINIUM_MELTS
    return lang


def gen_steam_engine_ponder():
    """Copper, brass, iron and steel boilers in a row, each two tanks of water high with its own metal's engine on the
    north side (toward the camera) and the engine's shaft two blocks out, and an empty aluminium tank, which makes no
    boiler, at the end. The block entity data makes each tank a boiler with its engine attached, so its gauge shows,
    and tells each shaft its engine."""
    b = {}
    plate(b, 9, 'create')
    for x, m in zip((0, 2, 4, 6), ['copper'] + ENGINE_MATERIALS):
        tank = 'create:fluid_tank' if m == 'copper' else f'esoterra_core:{tank_name(m)}'
        engine = 'create:steam_engine' if m == 'copper' else f'esoterra_core:{engine_name(m)}'
        controller = (x, 1, 4)
        for y in (1, 2):
            nbt = tank_nbt((x, y, 4), controller, 1, 2, 'minecraft:water', 16000, be=tank, window=False)
            if y == 1:
                nbt['Boiler'][1]['Engines'] = ('int', 1)
            b[(x, y, 4)] = (tank, {'top': str(y == 2).lower(), 'bottom': str(y == 1).lower(), 'shape': 'plain'}, nbt)
        b[(x, 1, 3)] = (engine, {'face': 'wall', 'facing': 'north', 'waterlogged': 'false'},
                        {'id': ('string', 'create:steam_engine' if m == 'copper' else 'esoterra_core:metal_steam_engine'),
                         'ScrollValue': ('int', 0)})
        b[(x, 1, 1)] = ('create:powered_shaft', {'axis': 'x', 'waterlogged': 'false'},
                        {'id': ('string', 'create:powered_shaft'), 'Direction': ('int', 1),
                         'EnginePos': block_pos_nbt((0, 0, -2)), 'EnginePower': ('float', 0.0),
                         'EngineType': ('string', engine)})
    aluminium = f'esoterra_core:{tank_name("aluminium")}'
    for y in (1, 2):
        b[(8, y, 4)] = (aluminium, {'top': str(y == 2).lower(), 'bottom': str(y == 1).lower(), 'shape': 'window'},
                        tank_nbt((8, y, 4), (8, 1, 4), 1, 2, be=aluminium))
    save_structure('steam_engine/metals', (9, 3, 9), b)


# ------------------------------------------------------------------------------------------------ electrolysis

# moulded Bakelite, a deep glossy brown: dark, base, light. The Electrolyser's is black, as electrical Bakelite mostly
# was (Taran, 0.26.0: fewer brown pixels on it)
BAKELITE_MOULDED = ((0x3A, 0x1A, 0x0A), (0x62, 0x30, 0x14), (0xB8, 0x74, 0x40))
BLACK_BAKELITE = ((0x0E, 0x0C, 0x0B), (0x20, 0x1C, 0x1A), (0x50, 0x49, 0x44))
# tinned steel, for the clamps an Electrolyser's terminals sit in: dark, base, light
TINNED = ((0x5E, 0x60, 0x66), (0x9C, 0x9E, 0xA4), (0xD8, 0xDA, 0xDE))
# baked carbon, grey-black with a dull sheen; unbaked, browner and matt with the tar still soft in it
CARBON = ((0x1A, 0x1A, 0x1E), (0x38, 0x39, 0x3E), (0x84, 0x86, 0x8E))
GREEN_CARBON = ((0x1C, 0x16, 0x10), (0x36, 0x2D, 0x24), (0x5C, 0x50, 0x42))
# the Electrolyser's terminals: copper studs in the red and blue of Power Grid's + and -. dark, base, light
TERMINAL_COPPER = ((0xA4, 0x4C, 0x2F), (0xD6, 0x7B, 0x5B), (0xF4, 0xA6, 0x80))
TERMINAL_RED = ((0x8A, 0x16, 0x16), (0xC8, 0x2A, 0x2A), (0xF2, 0x64, 0x5A))
TERMINAL_BLUE = ((0x1A, 0x3A, 0x8A), (0x2C, 0x5E, 0xCC), (0x6E, 0xA0, 0xF4))


def shade(palette, t):
    """A colour from dark (0) through base (0.5) to light (1)."""
    dark, base, light = palette
    t = max(0.0, min(1.0, t))
    return mix(dark, base, t * 2) if t < 0.5 else mix(base, light, (t - 0.5) * 2)


def bakelite_texture(seed, palette=BAKELITE_MOULDED):
    """Moulded Bakelite for the Electrolyser's head, faintly mottled where the wood flour in it shows. Rows 0 to 7
    are its top, the moulded edge round it lit; rows 8 to 13 its sides, lit along the rounded top edge and shadowed
    at the foot."""
    rnd = random.Random(seed)
    blobs = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(1.5, 3.5), rnd.choice((-1, 1))) for _ in range(10)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            t = 0.5 + rnd.uniform(-0.03, 0.03)
            for bx, by, r, sign in blobs:
                d = math.hypot(x - bx, y - by)
                if d < r:
                    t += sign * 0.09 * (1 - d / r)
            if y < 8 and (x in (2, 13) or y in (0, 7)):
                t += 0.16
            if y == 8:
                t += 0.22
            if y == 13:
                t -= 0.18
            img.putpixel((x, y), shade(palette, t) + (255,))
    return img


def electrolyser_plate_texture(seed):
    """The steel plate the Electrolyser stands on: brushed along its length. Rows 0 to 11 are its faces, rows 12 and
    13 its edge, lit along the top."""
    base, dark, light, _ = PALETTES['steel']
    rnd = random.Random(seed)
    streak = [rnd.uniform(-0.1, 0.1) for _ in range(16)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            t = 0.5 + streak[y] + rnd.uniform(-0.04, 0.04)
            if y == 12:
                t += 0.25
            if y == 13:
                t -= 0.2
            img.putpixel((x, y), shade((dark, base, light), t) + (255,))
    return img


def terminals_texture(seed, copper=TERMINAL_COPPER):
    """The terminals: copper for the studs (rows 0 to 3, the top lit), then the red collar of the + (rows 4 to 7) and
    the blue of the - (rows 8 to 11), each with a lit rim round the top and a darker band for its sides at x 4 to 7.
    The collars' tops have a dark hole in the middle, where an Electrolyser's electrode stands. The studs' copper is
    dark, base and light, as shade() takes it."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.uniform(-0.04, 0.04)
            if y < 4:
                col = shade(copper, (0.78 if y < 2 else 0.42 - 0.1 * (y - 2)) + n)
            elif y < 12:
                palette = TERMINAL_RED if y < 8 else TERMINAL_BLUE
                row = (y - 4) % 4
                if x in (1, 2) and row in (1, 2):
                    col = (0x14, 0x12, 0x12)
                elif x < 4:
                    col = shade(palette, (0.68 if x in (0, 3) or row in (0, 3) else 0.55) + n)
                else:
                    col = shade(palette, 0.36 + n)
            else:
                col = shade(copper, 0.5 + n)
            img.putpixel((x, y), col + (255,))
    return img


def electrolyser_poles_texture(seed):
    """The Electrolyser's terminals, laid out as terminals_texture's (Taran, 0.26.0: fewer red, blue and brown
    pixels): tinned steel clamps (rows 0 to 3 and 12 to 15), and collars of black Bakelite, the + (rows 4 to 7) and
    the - (rows 8 to 11) each marked by a single band of red or blue round the top of its side. The collars' tops
    have a dark hole in the middle, where an electrode stands."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.uniform(-0.03, 0.03)
            if y < 4 or y >= 12:
                col = shade(TINNED, (0.72 if y < 2 else 0.45) + n)
            else:
                mark = TERMINAL_RED if y < 8 else TERMINAL_BLUE
                row = (y - 4) % 4
                if x in (1, 2) and row in (1, 2):
                    col = (0x08, 0x07, 0x07)
                elif x < 4:
                    col = shade(BLACK_BAKELITE, (0.66 if x in (0, 3) or row in (0, 3) else 0.5) + n)
                elif row == 0:
                    col = shade(mark, 0.5 + n)
                else:
                    col = shade(BLACK_BAKELITE, 0.42 + n)
            img.putpixel((x, y), col + (255,))
    return img


def carbon_rod_texture(seed):
    """A Carbon Electrode as it hangs: grey-black carbon in faint lengthwise grain, each even column lit and each odd
    one in shadow, so any two columns are a rod's lit and dark sides. Rows 0 and 1 are the cut end; the bottom rows,
    down in the liquid, are pitted where the carbon is burning away."""
    rnd = random.Random(seed)
    grain = [rnd.uniform(-0.06, 0.06) for _ in range(16)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if y < 2:
                t = 0.6 + rnd.uniform(-0.05, 0.05)
            else:
                t = (0.56 if x % 2 == 0 else 0.34) + grain[x] + rnd.uniform(-0.05, 0.05)
                if y >= 12 and rnd.random() < 0.3 + 0.1 * (y - 12):
                    t -= rnd.uniform(0.15, 0.3)
            img.putpixel((x, y), shade(CARBON, t) + (255,))
    return img


def electrode_item_texture(seed, palette, stub):
    """A Carbon Electrode as an item: a thick rod lying corner to corner, lit along its upper left side and outlined.
    A baked one has a steel stub at its upper end to hang it by; an unbaked one is grainy with coke."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    ax, ay, bx, by = 3.5, 12.5, 10.5, 5.5

    def capsule(px, py, x0, y0, x1, y1):
        dx, dy = x1 - x0, y1 - y0
        t = max(0.0, min(1.0, ((px - x0) * dx + (py - y0) * dy) / (dx * dx + dy * dy)))
        cross = (dx * (py - y0) - dy * (px - x0)) / math.hypot(dx, dy)
        return math.hypot(px - x0 - t * dx, py - y0 - t * dy), cross
    steel = (STEEL_ITEM[4], STEEL_ITEM[2], STEEL_ITEM[1])
    shape = set()
    for y in range(16):
        for x in range(16):
            d, cross = capsule(x + 0.5, y + 0.5, ax, ay, bx, by)
            if d < 2.1:
                t = 0.5 - 0.42 * cross / 2.1 + rnd.uniform(-0.06, 0.06)
                if not stub and rnd.random() < 0.15:
                    t += rnd.choice((-0.25, 0.3))
                img.putpixel((x, y), shade(palette, t) + (255,))
                shape.add((x, y))
            elif stub:
                d, cross = capsule(x + 0.5, y + 0.5, bx, by, bx + 2.5, by - 2.5)
                if d < 1.0:
                    img.putpixel((x, y), shade(steel, 0.5 - 0.4 * cross + rnd.uniform(-0.05, 0.05)) + (255,))
                    shape.add((x, y))
    outline = mix(palette[0], (0, 0, 0), 0.5)
    for y in range(16):
        for x in range(16):
            if (x, y) not in shape and any((x + dx, y + dy) in shape for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), outline + (255,))
    return img


def electrolyser_model():
    """Drawn fixed to the block under it, and turned onto the side of a basin or vat: a steel plate, a moulded black
    Bakelite head on it, and on the head the + and - terminals, Bakelite collars banded red and blue, each with a tinned
    clamp at its foot and a hole through it, where an electrode stands. ElectrolyserBlock's shape and terminals are the
    same boxes."""
    b, p, t = '#bakelite', '#plate', '#terminals'
    elements = [
        box([1, 0, 3], [15, 2, 13], {
            'down': {'uv': [1, 1, 15, 11], 'texture': p}, 'up': {'uv': [1, 1, 15, 11], 'texture': p},
            'north': {'uv': [1, 12, 15, 14], 'texture': p}, 'south': {'uv': [1, 12, 15, 14], 'texture': p},
            'east': {'uv': [3, 12, 13, 14], 'texture': p}, 'west': {'uv': [3, 12, 13, 14], 'texture': p}}),
        box([2, 2, 4], [14, 8, 12], {
            'up': {'uv': [2, 0, 14, 8], 'texture': b},
            'north': {'uv': [2, 8, 14, 14], 'texture': b}, 'south': {'uv': [2, 8, 14, 14], 'texture': b},
            'east': {'uv': [4, 8, 12, 14], 'texture': b}, 'west': {'uv': [4, 8, 12, 14], 'texture': b}}),
    ]
    sides = ('north', 'south', 'east', 'west')
    for x, row in ((3, 4), (9, 8)):  # the + in red, the - in blue
        # the copper clamp the collar sits in, then the collar, with the electrode's hole in its top
        elements.append(box([x, 8, 6], [x + 4, 9, 10], dict(
            {'up': {'uv': [0, 12, 4, 16], 'texture': t}},
            **{side: {'uv': [0, 3, 4, 4], 'texture': t} for side in sides})))
        elements.append(box([x, 9, 6], [x + 4, 11, 10], dict(
            {'up': {'uv': [0, row, 4, row + 4], 'texture': t}},
            **{side: {'uv': [4, row, 8, row + 2], 'texture': t} for side in sides})))
    return {'parent': 'minecraft:block/block',
            'textures': {'bakelite': 'esoterra_core:block/electrolyser_bakelite', 'plate': 'esoterra_core:block/electrolyser_plate',
                         'terminals': 'esoterra_core:block/electrolyser_poles',
                         'particle': 'esoterra_core:block/electrolyser_bakelite'},
            'elements': elements}


def electrode_rod_model(x):
    """A Carbon Electrode through the + (anode) or - (cathode) terminal: its cut end stands four pixels out of the
    collar, so what is fitted shows, and it runs on through the head and plate, twelve pixels into the basin or vat
    the Electrolyser is fixed to."""
    r = '#rod'
    return {'textures': {'rod': 'esoterra_core:block/carbon_electrode', 'particle': 'esoterra_core:block/carbon_electrode'},
            'elements': [box([x, -12, 7], [x + 2, 15, 9], dict(
                {'down': {'uv': [x, 0, x + 2, 2], 'texture': r}, 'up': {'uv': [x, 0, x + 2, 2], 'texture': r}},
                **{side: {'uv': [x, 2, x + 2, 16], 'texture': r} for side in ('north', 'south', 'east', 'west')}))]}


def gen_electrolysis():
    """The Electrolyser and its Carbon Electrodes, and the recipes that settle and split in basins and vats."""
    save_png(bakelite_texture(1290, BLACK_BAKELITE), asset('textures', 'block', 'electrolyser_bakelite.png'))
    save_png(electrolyser_plate_texture(1291), asset('textures', 'block', 'electrolyser_plate.png'))
    # the arc furnace's and spark plug's terminals; the Electrolyser has poles of its own
    save_png(terminals_texture(1292), asset('textures', 'block', 'electrolyser_terminals.png'))
    save_png(electrolyser_poles_texture(1292), asset('textures', 'block', 'electrolyser_poles.png'))
    save_png(carbon_rod_texture(1293), asset('textures', 'block', 'carbon_electrode.png'))
    save_png(electrode_item_texture(1294, CARBON, True), asset('textures', 'item', 'carbon_electrode.png'))
    save_png(electrode_item_texture(1295, GREEN_CARBON, False),
             asset('textures', 'item', 'unbaked_carbon_electrode.png'))
    write_json(asset('models', 'block', 'electrolyser.json'), electrolyser_model())
    for side, x in (('anode', 4), ('cathode', 10)):
        write_json(asset('models', 'block', f'electrolyser_{side}.json'), electrode_rod_model(x))
    write_json(asset('models', 'item', 'electrolyser.json'), {'parent': 'esoterra_core:block/electrolyser'})
    for name in ('carbon_electrode', 'unbaked_carbon_electrode'):
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    parts = []
    for facing, rot in DOWN_TURNS.items():
        parts.append({'when': {'facing': facing}, 'apply': dict({'model': 'esoterra_core:block/electrolyser'}, **rot)})
        for side in ('anode', 'cathode'):
            parts.append({'when': {'facing': facing, side: 'true'},
                          'apply': dict({'model': f'esoterra_core:block/electrolyser_{side}'}, **rot)})
    write_json(asset('blockstates', 'electrolyser.json'), {'multipart': parts})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'electrolyser.json'), loot_self('electrolyser'))

    # coke bound with pitch by a press, then baked hard in the Furnace
    recipe('compacting/unbaked_carbon_electrode', {
        'type': 'create:compacting',
        'ingredients': [{'tag': 'esoterra_core:coke'}, {'tag': 'esoterra_core:coke'},
                        {'fluid': 'esoterra_core:pitch', 'amount': 100}],
        'results': [item('esoterra_core:unbaked_carbon_electrode')]})
    firing('carbon_electrode', item('esoterra_core:unbaked_carbon_electrode'), 'esoterra_core:carbon_electrode', 'hot', 300)
    # copper terminals on a Bakelite head, on a steel plate
    recipe('electrolyser', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CBC', 'SSS'],
        'key': {'C': {'tag': 'forge:ingots/copper'}, 'B': item('esoterra_core:bakelite'),
                'S': {'tag': 'forge:plates/steel'}},
        'result': item('esoterra_core:electrolyser')})
    # bauxite liquor left to cool, in a basin nothing is working or in a vat, settles out aluminium hydroxide and
    # leaves spent liquor (since 0.124.0; caustic soda before), which goes round to dissolve more bauxite or through an
    # Electrolyser for its gallium (gen_refinery)
    recipe('settling/aluminium_hydroxide', {
        'type': 'esoterra_core:settling', 'processingTime': 200,
        'ingredients': [{'fluid': 'esoterra_core:bauxite_liquor', 'amount': 250}],
        'results': [item('esoterra_core:aluminium_hydroxide'), {'fluid': 'esoterra_core:spent_liquor', 'amount': 100}]})
    # salt water split by a current: chlorine at the anode, hydrogen at the cathode, caustic soda left in the water
    recipe('electrolysis/salt_water', {
        'type': 'esoterra_core:electrolysis', 'charge': 100,
        'ingredients': [{'fluid': 'esoterra_core:salt_water', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:chlorine', 'amount': 125}, {'fluid': 'esoterra_core:hydrogen', 'amount': 125},
                    {'fluid': 'esoterra_core:caustic_soda', 'amount': 125}]})
    # alumina split into molten aluminium, an ingot's worth; the current through it keeps it molten
    recipe('electrolysis/alumina', {
        'type': 'esoterra_core:electrolysis', 'charge': 500, 'ingredients': [item('esoterra_core:alumina')],
        'results': [{'fluid': 'esoterra_core:molten_aluminium', 'amount': 90}]})


def electrolysis_lang():
    return {
        'block.esoterra_core.electrolyser': 'Electrolyser',
        'block.esoterra_core.electrolyser.tooltip.summary': (
            'Splits what is in a _basin_ or a _vat_ with a heavy current, carried into it by two _Carbon Electrodes_. '
            'A _Power Grid_ device: wire its _+_ and _-_ terminals across a source.'),
        'block.esoterra_core.electrolyser.tooltip.condition1': 'When placed',
        'block.esoterra_core.electrolyser.tooltip.behaviour1': (
            'Its electrodes go into the block you place it against: the _side of a basin_ or the _side of a vat_. '
            'A basin lets the _gases_ it makes escape; a vat keeps them for its pipes.'),
        'block.esoterra_core.electrolyser.tooltip.condition2': 'When used',
        'block.esoterra_core.electrolyser.tooltip.behaviour2': (
            'With a _Carbon Electrode_ in hand, fits it, the _anode_ (+) first. With an empty hand, takes one out.'),
        'block.esoterra_core.electrolyser.tooltip.condition3': 'When powered',
        'block.esoterra_core.electrolyser.tooltip.behaviour3': (
            'Needs about _4 V_ to start. Past that the _current_, and how fast it splits, climb steeply, and so does '
            'its heat. The _anode burns away_ with the power through it, the _cathode_ a tenth as fast.'),
        'item.esoterra_core.carbon_electrode': 'Carbon Electrode',
        'item.esoterra_core.carbon_electrode.tooltip.summary': (
            'Coke and tar baked hard. Fitted in an _Electrolyser_, it carries the current into the liquid. It _burns '
            'away_ as it works, faster the _more power_ goes through it.'),
        'item.esoterra_core.carbon_electrode.left': '%s%% left',
        'item.esoterra_core.unbaked_carbon_electrode': 'Unbaked Carbon Electrode',
        'item.esoterra_core.unbaked_carbon_electrode.tooltip.summary': (
            '_Coal coke_ bound with _pitch_ by a _press_. _Fire_ it _Hot_ in the Furnace to bake it into a '
            '_Carbon Electrode_.'),
        'esoterra_core.goggles.electrolyser.anode': 'Anode (+): %s%% left',
        'esoterra_core.goggles.electrolyser.cathode': 'Cathode (-): %s%% left',
        'esoterra_core.goggles.electrolyser.no_anode': 'No anode (+)',
        'esoterra_core.goggles.electrolyser.no_cathode': 'No cathode (-)',
        'esoterra_core.goggles.electrolyser.reading': '%s V, %s A',
        'esoterra_core.goggles.electrolyser.temperature': 'Temperature: %s °C',
        'esoterra_core.goggles.electrolyser.no_electrodes': 'Fit two Carbon Electrodes to start',
        'esoterra_core.goggles.electrolyser.no_vessel': 'Not on the side of a basin or a vat',
        'esoterra_core.goggles.electrolyser.nothing_to_split': 'Nothing here it can split',
        'esoterra_core.goggles.electrolyser.no_current': 'No current: wire it across 4 V or more',
        'esoterra_core.goggles.vat': 'Vat, %s×%s×%s',
        'esoterra_core.goggles.vat.idle': 'Nothing to settle, ferment, split or mix',
        'esoterra_core.goggles.vat.splitting': 'Splitting: %s A',
        'esoterra_core.goggles.vat.no_current': 'Waiting for current from its Electrolysers',
        'esoterra_core.goggles.vat.settling': 'Settling',
        'esoterra_core.goggles.vat.waiting': '%s items waiting for an inventory beside or under its scaffolding, or a funnel on it',
    }


# ------------------------------------------------------------------------------------------------ plastics

# polyethylene: milky and waxy, a little see-through. outline, dark (shadow), base, light (the waxy sheen), how opaque
POLYETHYLENE = ((0x4E, 0x58, 0x56), (0x9C, 0xA8, 0xA4), (0xDC, 0xE4, 0xE0), (0xFF, 0xFF, 0xFF), 235)


def outline(img, colour):
    """A dark rim round everything drawn, as items are drawn."""
    shape = {(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3]}
    for y in range(16):
        for x in range(16):
            if (x, y) not in shape and any((x + dx, y + dy) in shape for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), colour + (255,))


def bushing_texture(seed):
    """A plastic bushing: a short thick sleeve seen from above and in front, its hole showing the shadowed inside, its
    rim lit with a waxy sheen and its side shading off to the right."""
    edge, dark, base, light, alpha = POLYETHYLENE
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cx, top, bottom = 8, 5.5, 10.5
    rx, ry, hx, hy = 5.6, 3.2, 3.0, 1.8

    def within(x, y, cy, ax, ay):
        dx, dy = (x + 0.5 - cx) / ax, (y + 0.5 - cy) / ay
        return dx * dx + dy * dy <= 1
    for y in range(16):
        for x in range(16):
            on_top = within(x, y, top, rx, ry)
            on_side = not on_top and (within(x, y, bottom, rx, ry)
                                      or (abs(x + 0.5 - cx) <= rx and top <= y + 0.5 <= bottom))
            if not (on_top or on_side):
                continue
            n = rnd.uniform(-0.04, 0.04)
            if within(x, y, top, hx, hy):
                # the inside of the sleeve, in shadow, its far wall a little lit
                col = mix(edge, dark, max(0.0, 0.7 - (y + 0.5 - (top - hy)) / (2 * hy) * 0.8 + n))
            elif on_top:
                t = 0.55 - (x + 0.5 - cx) / rx * 0.3 - (y + 0.5 - top) / ry * 0.25 + n
                col = mix(base, light, min(1.0, (t - 0.55) * 3)) if t > 0.55 else mix(dark, base, min(1.0, t / 0.55 + 0.3))
            else:
                # the side, below the rim's edge, shades off to the right and towards the bottom
                t = 0.65 - (x + 0.5 - cx) / rx * 0.4 - (y + 0.5 - top) / 14 + n
                col = mix(dark, base, max(0.0, min(1.0, t)))
                if within(x, y - 1, top, rx, ry):
                    col = mix(col, edge, 0.35)
            img.putpixel((x, y), col + (alpha,))
    outline(img, edge)
    return img


# PVC: hard, opaque, bright white, nothing like polyethylene's waxy grey: edge, dark, base, light
PVC = ((0x5E, 0x60, 0x64), (0xC4, 0xC6, 0xC8), (0xEE, 0xEF, 0xEE), (0xFF, 0xFF, 0xFF))


def pvc_block_texture(seed, fitting=False):
    """Plain white plastic, almost flat: the faintest mottling, and fittings a shade greyer than the pipe."""
    edge, dark, base, light = PVC
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            col = mix(base, dark, 0.22) if fitting else base
            n = rnd.uniform(-0.05, 0.05)
            col = mix(col, light, n * 3) if n > 0 else mix(col, dark, -n * 2)
            img.putpixel((x, y), col + (255,))
    return img


def pvc_pipe_item_texture(seed):
    """A length of white pipe bent through a right angle, a collar at each end, lit from the upper left."""
    edge, dark, base, light = PVC
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    parts = [
        # x0, y0, x1, y1, collar
        (3, 10, 10, 12, False), (9, 4, 11, 12, False),
        (1, 9, 2, 13, True), (8, 2, 12, 3, True),
    ]
    for x0, y0, x1, y1, collar in parts:
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                # across the pipe: lit on its upper or left side, shaded on the other
                across = (y - y0) / max(1, y1 - y0) if x1 - x0 > y1 - y0 else (x - x0) / max(1, x1 - x0)
                t = 1 - across + rnd.uniform(-0.06, 0.06)
                col = mix(dark, base, min(1.0, t * 1.8)) if t < 0.55 else mix(base, light, min(1.0, (t - 0.55) * 2))
                if collar:
                    col = mix(col, dark, 0.25)
                img.putpixel((x, y), col + (255,))
    outline(img, edge)
    return img


def gen_plastics():
    """Stage 4's chemistry, from sugar to polyethylene and PVC."""
    import gen_chem_items
    save_png(gen_chem_items.texture('polyethylene_pellets'), asset('textures', 'item', 'polyethylene_pellets.png'))
    save_png(bushing_texture(1301), asset('textures', 'item', 'polyethylene_bushing.png'))
    for name in ('polyethylene_pellets', 'polyethylene_bushing'):
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    # what aluminium and titanium friction points take: the aluminium casing and bracket, and all that is built on the
    # casing
    write_json(data('esoterra_core', 'tags', 'items', 'polyethylene.json'), tag(['esoterra_core:polyethylene_bushing']))
    # pellets pressed together over a heated basin, as Bakelite is
    recipe('compacting/polyethylene_bushing', {
        'type': 'create:compacting', 'heatRequirement': 'heated',
        'ingredients': [item('esoterra_core:polyethylene_pellets'), item('esoterra_core:polyethylene_pellets')],
        'results': [item('esoterra_core:polyethylene_bushing')]})
    # sugar in water, left to stand in a basin nothing is working or in a vat, ferments into a weak wash, giving off
    # CO2 (which a vat keeps); a still makes ethanol of the wash
    recipe('fermenting/wash', {
        'type': 'esoterra_core:fermenting', 'processingTime': 600,
        'ingredients': [item('minecraft:sugar'), item('minecraft:sugar'), {'fluid': 'minecraft:water', 'amount': 1000}],
        'results': [{'fluid': 'esoterra_core:wash', 'amount': 1000}, {'fluid': 'esoterra_core:carbon_dioxide', 'amount': 50}]})
    # PVC: resin pressed into sheets, sheets made into pipes that lie flat on block faces
    save_png(gen_chem_items.texture('pvc_resin'), asset('textures', 'item', 'pvc_resin.png'))
    save_png(create_item_texture('sheet', PVC_SHADES), asset('textures', 'item', 'pvc_sheet.png'))
    save_png(pvc_pipe_item_texture(1304), asset('textures', 'item', 'pvc_pipe.png'))
    save_png(pvc_block_texture(1305), asset('textures', 'block', 'pvc_pipe.png'))
    save_png(pvc_block_texture(1306, fitting=True), asset('textures', 'block', 'pvc_fitting.png'))
    for name in ('pvc_resin', 'pvc_sheet', 'pvc_pipe'):
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    # the pipe and its corner pieces are drawn by PvcPipeModel; the model file only names their textures
    write_json(asset('models', 'block', 'pvc_pipe.json'),
               {'parent': 'minecraft:block/block', 'textures': {'particle': 'esoterra_core:block/pvc_pipe',
                                                                  'pipe': 'esoterra_core:block/pvc_pipe',
                                                                  'fitting': 'esoterra_core:block/pvc_fitting'}})
    for name in ('pvc_pipe', 'pvc_pipe_corner'):
        write_json(asset('blockstates', name + '.json'), {'variants': {'': {'model': 'esoterra_core:block/pvc_pipe'}}})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'pvc_pipe.json'), loot_self('pvc_pipe'))
    recipe('pressing/pvc_sheet', {'type': 'create:pressing', 'ingredients': [item('esoterra_core:pvc_resin')],
                                  'results': [item('esoterra_core:pvc_sheet')]})
    # three sheets in a row roll into eight pipes: thin pipe, made for long runs
    recipe('crafting/pvc_pipe', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SSS'],
                                 'key': {'S': {'item': 'esoterra_core:pvc_sheet'}},
                                 'result': {'item': 'esoterra_core:pvc_pipe', 'count': 8}})
    # hydrogen chloride split back into chlorine and hydrogen: both gases, so only a vat keeps them
    recipe('electrolysis/hydrogen_chloride', {
        'type': 'esoterra_core:electrolysis', 'charge': 100,
        'ingredients': [{'fluid': 'esoterra_core:hydrogen_chloride', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:chlorine', 'amount': 125}, {'fluid': 'esoterra_core:hydrogen', 'amount': 125}]})
    # the Steel Furnace: a Furnace cased in steel, as using steel casing on one does in the world
    recipe('crafting/steel_furnace', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                      'ingredients': [item('esoterra_core:kiln'), item('esoterra_core:steel_casing')],
                                      'result': item('esoterra_core:steel_furnace')})
    # ethanol run over hot alumina loses its water and comes off as ethylene; the alumina wears slowly
    recipe('steel_furnace/ethylene', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 100, 'catalyst_lasts': 16000,
        'ingredients': [item('esoterra_core:alumina'), {'fluid': 'esoterra_core:ethanol', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:ethylene', 'amount': 250}]})
    # ethylene dichloride cracked: vinyl chloride, and hydrogen chloride given off with it
    recipe('steel_furnace/vinyl_chloride', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'searing', 'processingTime': 100,
        'ingredients': [{'fluid': 'esoterra_core:ethylene_dichloride', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:vinyl_chloride', 'amount': 250},
                    {'fluid': 'esoterra_core:hydrogen_chloride', 'amount': 250}]})
    # a Spout of hydrochloric acid scrubs weathered parts and blocks back to bare metal; waxed ones are sealed
    for bare, weathered, mod in acid_cleaning():
        obj = {'type': 'create:filling',
               'ingredients': [weathered, {'fluid': 'esoterra_core:hydrochloric_acid', 'amount': ACID_PER_ITEM}],
               'results': [item(bare)]}
        if mod:
            obj = {'conditions': [{'type': 'forge:mod_loaded', 'modid': mod}], **obj}
        ns, name = bare.split(':')
        recipe(f'filling/acid/{name if ns == "esoterra_core" else ns + "_" + name}', obj)


# what a Spout of acid uses to clean one item
ACID_PER_ITEM = 100


def acid_cleaning():
    """(bare item, its weathered forms as one ingredient, the mod it needs) for all a Spout of acid cleans."""
    out = []
    # this mod's shafts, cogs, gearboxes and the rest; steel only ever gets to its first stage
    for material in ('copper', 'iron', 'steel'):
        stages = [s for s in STAGES[1:] if not past_last_stage(material, s)]
        for part in PARTS:
            out.append((f'esoterra_core:{material}_{part}',
                        [item(f'esoterra_core:{stage_prefix(material, s)}{material}_{part}') for s in stages], None))
    # Create's copper pipes, pumps and tanks carry their patina on the item, and this mod's iron and steel ones their rust
    for part, material in ([(p, 'copper') for p in ('create:fluid_pipe', 'create:mechanical_pump', 'create:fluid_tank')]
                           + [(p, 'iron') for p in fluid_blocks('iron')] + [(p, 'steel') for p in fluid_blocks('steel')]):
        out.append((part, [{'type': 'forge:partial_nbt', 'item': part, 'nbt': {'BlockStateTag': {'patina': s}}}
                           for s in STAGES[1:] if not past_last_stage(material, s)], None))
    # copper blocks, vanilla's and Create's
    for bare, form in (('copper_block', 'copper'), ('cut_copper', 'cut_copper'),
                       ('cut_copper_stairs', 'cut_copper_stairs'), ('cut_copper_slab', 'cut_copper_slab')):
        out.append((f'minecraft:{bare}', [item(f'minecraft:{s}_{form}') for s in STAGES[1:]], None))
    for form in ('copper_shingles', 'copper_shingle_slab', 'copper_shingle_stairs',
                 'copper_tiles', 'copper_tile_slab', 'copper_tile_stairs'):
        out.append((f'create:{form}', [item(f'create:{s}_{form}') for s in STAGES[1:]], None))
    # Immersive Weathering's iron, when it is there
    rusts = ('exposed', 'weathered', 'rusted')
    for form in ('cut_iron', 'cut_iron_slab', 'cut_iron_stairs', 'plate_iron', 'plate_iron_slab', 'plate_iron_stairs'):
        out.append((f'immersive_weathering:{form}', [item(f'immersive_weathering:{s}_{form}') for s in rusts],
                    'immersive_weathering'))
    for form in ('iron_bars', 'iron_door', 'iron_trapdoor'):
        out.append((f'minecraft:{form}', [item(f'immersive_weathering:{s}_{form}') for s in rusts],
                    'immersive_weathering'))
    return out


def plastics_lang():
    return {
        'item.esoterra_core.polyethylene_pellets': 'Polyethylene Pellets',
        'item.esoterra_core.polyethylene_bushing': 'Polyethylene Bushing',
        'item.esoterra_core.polyethylene_bushing.tooltip.summary': 'A waxy plastic sleeve for a shaft to turn in, pressed from _polyethylene pellets_ by a _press_ over a _heated_ basin. _Aluminium_ and _titanium_ supports take one.',
        'esoterra_core.jei.fermenting': 'Fermenting',
        'esoterra_core.jei.fermenting.time': 'Left to stand %ss',
        'esoterra_core.jei.fermenting.basin': 'In a basin with no heat under it and no mixer or press over it, or in a vat',
        'esoterra_core.jei.fermenting.vat': 'A vat ferments a batch for each bucket it holds, up to 16 at once',
        'esoterra_core.goggles.vat.fermenting': 'Fermenting',
        'item.esoterra_core.pvc_resin': 'PVC Resin',
        'item.esoterra_core.pvc_sheet': 'PVC Sheet',
        'block.esoterra_core.pvc_pipe': 'PVC Pipe',
        'block.esoterra_core.pvc_pipe.tooltip.summary': 'A thin white pipe that lies flat on a block face, like red alloy, and runs round _inside and outside corners_. Pumps push _twice as far_ through it. It only carries _Cold_ fluids: anything hotter makes it _sag and burst_.',
        'block.esoterra_core.pvc_pipe.tooltip.condition1': 'Joining',
        'block.esoterra_core.pvc_pipe.tooltip.behaviour1': 'Runs on the same face join up, and it _rises to meet_ a pump, tank, basin or pipe beside it. Use a _wrench_ on a joint to cut it, and again to mend it.',
        'block.esoterra_core.pvc_pipe_corner': 'PVC Pipe Corner',
        'block.esoterra_core.steel_furnace': 'Steel Furnace',
        'block.esoterra_core.steel_furnace.tooltip.summary': 'A _Furnace_ cased in steel: it fires what a Furnace fires and works _fluids_ too, but burns only _fuel piped in from underneath_. Use _steel casing_ on a Furnace to make one.',
        'block.esoterra_core.steel_furnace.tooltip.condition1': 'Fluid jobs',
        'block.esoterra_core.steel_furnace.tooltip.behaviour1': 'Pipe or pour a fluid it works into its _front_, _sides_ or _top_ and it waits in the _feed tank_; what it gives waits there for a _pipe_ to draw it off. _Ethanol_ over _alumina_ in the chamber gives _ethylene_ at _Hot_; _ethylene dichloride_ cracks into _vinyl chloride_ and _hydrogen chloride_ at _Searing_.',
        'block.esoterra_core.steel_furnace.tooltip.condition2': 'Fuel',
        'block.esoterra_core.steel_furnace.tooltip.behaviour2': 'Pump _wood spirit_, _ethanol_, _acetone_, _light oil_, _creosote_, _coal tar_, _hydrogen_ or _ethylene_ in from _underneath_ and _light_ it: the faster the pump, the _hotter_ it burns, up to what that fuel can reach, and anything faster is _lost_. Only _hydrogen_ and _ethylene_ reach _Blazing_. Unlit, gas fuel _escapes_ out of the front and liquid fuel _spills_ out. It takes no solid fuel, no heat from below and no bellows.',
        'esoterra_core.goggles.steel_furnace.no_fuel': 'No fuel coming in from underneath',
        'esoterra_core.goggles.steel_furnace.burning': 'Burning %s, %s mB a tick: %s',
        'esoterra_core.goggles.steel_furnace.hotter': '%s mB a tick would burn %s',
        'esoterra_core.goggles.steel_furnace.ceiling': '%s burns no hotter',
        'esoterra_core.goggles.steel_furnace.rich': 'Fed faster than it burns: past %s mB a tick is lost',
        'esoterra_core.goggles.steel_furnace.venting': '%s escaping out of the front',
        'esoterra_core.goggles.steel_furnace.spilling': '%s spilling out of the front',
        'esoterra_core.goggles.steel_furnace.backing_up': '%s backing up: it has nowhere to spill',
        'esoterra_core.goggles.steel_furnace.pooled': '%s pooled inside, %s mB',
        'esoterra_core.goggles.furnace.unlit': 'Not lit: rub a stick on it, or use flint and steel',
        'esoterra_core.goggles.bellows.sealed': 'A Steel Furnace is sealed: air does nothing for it',
        'esoterra_core.jei.steel_furnace_fuel': 'Steel Furnace Fuel',
        'esoterra_core.jei.steel_furnace_fuel.piped': 'Piped into a lit Steel Furnace from underneath and burnt as it comes; what comes faster than it burns is lost',
        'esoterra_core.jei.steel_furnace_fuel.rate': '%s mB a tick',
        'esoterra_core.jei.steel_furnace_fuel.pump': 'A pump turning at %s RPM moves that much',
        'esoterra_core.goggles.steel_furnace.catalyst': 'Catalyst',
        'esoterra_core.goggles.steel_furnace.no_catalyst': 'Needs %s in the chamber',
        'esoterra_core.goggles.steel_furnace.full': 'Full: take out or draw off what it made',
        'esoterra_core.goggles.steel_furnace.waiting': 'Needs %s mB to start',
        'esoterra_core.goggles.steel_furnace.wear': '%s worn %s%%',
        'esoterra_core.jei.steel_furnace': 'Steel Furnace',
        'esoterra_core.jei.steel_furnace.catalyst': 'Lies in the chamber; one wears away every %s mB',
    }


# ------------------------------------------------------------------------------------------------ vat mixers

# The vat form of each mixer that fits a vat: its tier, the mixer it is a form of, and the tools that mine it, as they
# mine the mixer. Copper, iron, steel and aluminium mixers fit vats of their own metal (Taran); Create's own, the
# andesite one, works only over basins, and no mixer fits a brass vat (VatMixerBlock.Kind)
VAT_MIXERS = [(m, f'esoterra_core:{m}_mechanical_mixer', ('pickaxe', 'axe'))
              for m in ('copper', 'iron', 'steel', 'aluminium')]


def vat_mixer(tier):
    return f'{tier}_vat_mixer'


def vat_mixers_mined_with(tool):
    return [f'esoterra_core:{vat_mixer(tier)}' for tier, _, tools in VAT_MIXERS if tool in tools]


def vat_mixer_tank(tier, stage):
    """The tank side a vat mixer is drawn in (Taran, 0.23.0): its vat's, Create's own for copper, at the mixer's own
    stage of weathering."""
    if tier == 'copper':
        return 'create:block/fluid_tank' if stage == 'unaffected' else f'esoterra_core:block/{stage}_fluid_tank'
    return f'esoterra_core:block/{stage_prefix(tier, stage)}{tank_name(tier)}'


def vat_mixer_model():
    """Drawn facing north, the vat beyond it: a plate of its vat's tank standing against it, six pixels thick, the
    mixer's head out of sight inside. The cog on its face, which takes rotation from the cogs beside it as Create's
    mixer does, is drawn by VatMixerRenderer in the mixer's own metal."""
    return {'parent': 'minecraft:block/block', 'elements': [box([0, 0, 0], [16, 16, 6], {
        'north': {'uv': [0, 0, 16, 16], 'texture': '#tank', 'cullface': 'north'},
        'south': {'uv': [0, 0, 16, 16], 'texture': '#tank'},
        'east': {'uv': [10, 0, 16, 16], 'texture': '#tank', 'cullface': 'east'},
        'west': {'uv': [0, 0, 6, 16], 'texture': '#tank', 'cullface': 'west'},
        'up': {'uv': [0, 0, 16, 6], 'texture': '#tank', 'cullface': 'up'},
        'down': {'uv': [0, 10, 16, 16], 'texture': '#tank', 'cullface': 'down'}})]}


def gen_vat_mixers():
    """Each mixer's vat form, which breaks back into its mixer, and what only a vat can mix. A copper, iron or steel
    one weathers as its mixer does, with a model for each stage (waxed ones look as they did); aluminium never does."""
    write_json(asset('models', 'block', 'vat_mixer', 'block.json'), vat_mixer_model())
    for tier, mixer, _ in VAT_MIXERS:
        name = vat_mixer(tier)
        patinas = PATINAS if tier != 'aluminium' else {None: 'unaffected'}
        for stage in set(patinas.values()):
            texture = vat_mixer_tank(tier, stage)
            write_json(asset('models', 'block', stage_prefix(tier, stage) + name + '.json'), {
                'parent': 'esoterra_core:block/vat_mixer/block', 'textures': {'tank': texture, 'particle': texture}})
        variants = {}
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for patina, stage in patinas.items():
                key = f'facing={facing}' + (f',patina={patina}' if patina else '')
                model = f'esoterra_core:block/{stage_prefix(tier, stage)}{name}'
                variants[key] = dict({'model': model}, **({'y': y} if y else {}))
        write_json(asset('blockstates', name + '.json'), {'variants': variants})
        loot = loot_self(name)
        loot['pools'][0]['entries'][0]['name'] = mixer
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot)
    # chlorine and ethylene join into ethylene dichloride over ferric chloride, which is used up only slowly
    recipe('vat_mixing/ethylene_dichloride', {
        'type': 'esoterra_core:vat_mixing',
        'ingredients': [{'fluid': 'esoterra_core:chlorine', 'amount': 1000}, {'fluid': 'esoterra_core:ethylene', 'amount': 1000},
                        {'fluid': 'esoterra_core:ferric_chloride', 'amount': 25}],
        'results': [{'fluid': 'esoterra_core:ethylene_dichloride', 'amount': 1000}]})
    # hydrogen chloride dissolves in water as hydrochloric acid
    recipe('vat_mixing/hydrochloric_acid', {
        'type': 'esoterra_core:vat_mixing',
        'ingredients': [{'fluid': 'esoterra_core:hydrogen_chloride', 'amount': 250},
                        {'fluid': 'minecraft:water', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:hydrochloric_acid', 'amount': 500}]})


def vat_mixer_lang():
    # the vat forms are called after their mixers, so they need no names of their own
    return {
        'esoterra_core.goggles.vat.mixing': 'Mixing',
        'esoterra_core.goggles.vat_mixer.still': 'Not turning',
        'esoterra_core.goggles.vat_mixer.too_slow': 'Turning too slowly to stir',
        'esoterra_core.goggles.vat_mixer.no_vat': 'Not fixed to a vat',
        'esoterra_core.goggles.vat_mixer.other_material': 'Does not fit a vat of this material',
        'esoterra_core.goggles.vat_mixer.idle': 'Nothing in the vat to mix',
        'esoterra_core.goggles.vat_mixer.mixing': 'Mixing',
        'esoterra_core.jei.vat_mixing': 'Vat Mixing',
        'esoterra_core.jei.vat_mixing.time': '%ss a batch at %s RPM',
        'esoterra_core.jei.vat_mixing.vat': 'Only in a vat, which holds gases: a basin lets them go',
        'esoterra_core.jei.vat_mixing.mixer': 'A mixer used on a vat\'s side goes on as its vat form. Copper, iron, steel and aluminium mixers each stir vats of their own metal; Create\'s mixer works only over basins, and no mixer fits a brass vat',
        'esoterra_core.jei.vat_mixing.batches': 'Each mixer stirs four batches at a time; a big vat wants several',
    }


# ------------------------------------------------------------------------------------------------ spark plug

def spark_plug_shell_texture(seed):
    """The spark plug's iron shell. Rows 0 to 2 are the sides of its hex, two flats to a side, the left lit and the
    right in shadow; rows 4 to 9 its outer face round the insulator, under a lit rim."""
    base, dark, light, _ = PALETTES['iron']
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if y < 3:
                t = (0.62 if x % 6 < 3 else 0.4) + (0.08 if y == 0 else -0.08 if y == 2 else 0)
            elif 4 <= y < 10:
                t = 0.68 if x % 6 in (0, 5) or y in (4, 9) else 0.52
            else:
                t = 0.46
            img.putpixel((x, y), shade((dark, base, light), t + rnd.uniform(-0.04, 0.04)) + (255,))
    return img


def spark_plug_elements(dz=0):
    """Drawn screwed into the block under it, low on that block's side once SparkPlugBlock turns it (the model's z is
    then its height): an iron hex shell, a Bakelite insulator standing out of it, and the copper cap of its + terminal
    in a red collar; its - terminal is a lug on the shell in a blue one. SparkPlugBlock's shape and terminals are the
    same boxes. {@code dz} moves it along z, to stand it in the middle as an item."""
    s, b, t = '#shell', '#bakelite', '#terminals'
    sides = ('north', 'south', 'east', 'west')

    def at(frm, to, faces):
        return box([frm[0], frm[1], frm[2] + dz], [to[0], to[1], to[2] + dz], faces)
    return [
        at([5, 0, 1], [11, 3, 7], dict({'up': {'uv': [0, 4, 6, 10], 'texture': s}},
                                       **{side: {'uv': [0, 0, 6, 3], 'texture': s} for side in sides})),
        at([6, 3, 2], [10, 9, 6], dict({'up': {'uv': [6, 2, 10, 6], 'texture': b}},
                                       **{side: {'uv': [2, 8, 6, 14], 'texture': b} for side in sides})),
        at([6.5, 9, 2.5], [9.5, 10, 5.5], dict({'up': {'uv': [0, 4, 3, 7], 'texture': t}},
                                               **{side: {'uv': [4, 4, 7, 5], 'texture': t} for side in sides})),
        at([7, 10, 3], [9, 11, 5], dict({'up': {'uv': [0, 0, 2, 2], 'texture': t}},
                                        **{side: {'uv': [0, 2, 2, 3], 'texture': t} for side in sides})),
        at([11, 0, 3], [13, 2, 5], dict({'up': {'uv': [0, 8, 2, 10], 'texture': t}},
                                        **{side: {'uv': [4, 8, 6, 10], 'texture': t} for side in sides})),
    ]


def spark_plug_textures():
    return {'shell': 'esoterra_core:block/spark_plug_shell', 'bakelite': 'esoterra_core:block/electrolyser_bakelite',
            'terminals': 'esoterra_core:block/electrolyser_terminals', 'particle': 'esoterra_core:block/spark_plug_shell'}


def gen_spark_plug():
    """The spark plug: Bakelite, iron and copper, as Taran chose (2026-10-22)."""
    save_png(spark_plug_shell_texture(1310), asset('textures', 'block', 'spark_plug_shell.png'))
    write_json(asset('models', 'block', 'spark_plug.json'),
               {'parent': 'minecraft:block/block', 'textures': spark_plug_textures(), 'elements': spark_plug_elements()})
    write_json(asset('models', 'item', 'spark_plug.json'),
               {'parent': 'minecraft:block/block', 'textures': spark_plug_textures(),
                'elements': spark_plug_elements(dz=4),
                'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 2, 0], 'scale': [0.9, 0.9, 0.9]},
                            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
                            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.8, 0.8, 0.8]}}})
    write_json(asset('blockstates', 'spark_plug.json'), {'variants': {
        f'facing={facing}': dict({'model': 'esoterra_core:block/spark_plug'}, **rot) for facing, rot in DOWN_TURNS.items()}})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'spark_plug.json'), loot_self('spark_plug'))
    # a copper core in a Bakelite insulator, in an iron shell
    recipe('spark_plug', {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': ['C', 'B', 'I'],
        'key': {'C': {'tag': 'forge:ingots/copper'}, 'B': item('esoterra_core:bakelite'), 'I': {'tag': 'forge:ingots/iron'}},
        'result': item('esoterra_core:spark_plug')})


def spark_plug_lang():
    return {
        'block.esoterra_core.spark_plug': 'Spark Plug',
        'block.esoterra_core.spark_plug.tooltip.summary': 'Screws into the _side of a Furnace or Steel Furnace_ and _lights it_ with a spark. It sparks only with about _1,000 V_ across it, so it wants a _transformer_ stepping the voltage up.',
        'block.esoterra_core.spark_plug.tooltip.condition1': 'When placed',
        'block.esoterra_core.spark_plug.tooltip.behaviour1': 'Goes on any side of a furnace _but its front_, low by the firebox. Its _+_ is the copper cap, its _-_ the lug on the iron shell.',
        'block.esoterra_core.spark_plug.tooltip.condition2': 'When powered',
        'block.esoterra_core.spark_plug.tooltip.behaviour2': 'Sparks the whole time _900 V_ or more are across it, lit furnace or not, drawing only about _10 mA_, and _lights the furnace_ as soon as there is fuel in it to catch. Put a _switch_ or _relay_ in its circuit to decide when. It _never wears out_.',
        'esoterra_core.goggles.spark_plug.volts': '%s V across it',
        'esoterra_core.goggles.spark_plug.sparking': 'Sparking, %s mA',
        'esoterra_core.goggles.spark_plug.too_low': 'Not sparking: it wants %s V or more',
        'esoterra_core.goggles.spark_plug.furnace.lit': 'Furnace lit',
        'esoterra_core.goggles.spark_plug.furnace.out': 'Furnace out',
        'esoterra_core.goggles.spark_plug.furnace.none': 'Not screwed into a furnace',
    }


# where top speed falls on a Pressurizer's dial, in degrees clockwise from straight up: the needle sweeps from -135
# (nothing) to 135, 15 % past top speed (PressurizerBlockEntity.DIAL_END), and the dial is red past top speed
DIAL_TOP = -135 + 270 / 1.15


def pressurizer_dial_texture(seed, look='steel'):
    """The Pressurizer's front: a casing panel of its metal with its pressure dial let into it, an ivory face in a
    brass bezel, marked at nothing and at each quarter of its metal's top speed, and red past top speed; below nothing,
    where the needle drops as it pulls a vacuum (0.37.0), blue. Its needle and the boss it turns on are a model of their
    own (block/pressurizer/needle), turned as the pressure changes."""
    img = casing_texture(look, seed)
    _, dark, light, _ = PALETTES[look]
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            angle = math.degrees(math.atan2(dx, -dy))
            if r < 4.7:
                col = mix((0xC2, 0xBA, 0xA6), (0xE6, 0xE0, 0xCE), 0.6 - (dx + dy) * 0.06)
                if r > 2.6 and DIAL_TOP - 4 <= angle <= 140:
                    col = mix((0x9C, 0x20, 0x18), (0xD0, 0x36, 0x28), 0.6 - (dx + dy) * 0.06)
                # the vacuum, from just under the zero mark down to the needle's lowest, straight down
                if r > 2.6 and angle <= -139:
                    col = mix((0x1E, 0x4E, 0x9C), (0x3A, 0x6E, 0xC8), 0.6 - (dx + dy) * 0.06)
            elif r < 6.0:
                col = shade(BRASS_FITTING, 0.6 - (dx + dy) * 0.07)
            elif r < 6.7:
                col = mix(mix(dark, (0, 0, 0), 0.55), img.getpixel((x, y))[:3], 0.35)
            else:
                continue
            img.putpixel((x, y), col + (255,))
    for q in range(5):
        a = math.radians(-135 + (DIAL_TOP + 135) * q / 4)
        img.putpixel((round(7.5 + 3.6 * math.sin(a)), round(7.5 - 3.6 * math.cos(a))), (0x2A, 0x26, 0x22, 255))
    return img


def pressurizer_port_texture(seed, look='steel', sooted=False):
    """A flanged port on a casing panel of a Pressurizer's metal, four bolts round a dark opening: the top of one from
    before 0.24.0 with no room for its vessel, where pipes still go, and the end of a vessel's nozzle (its middle)."""
    img = casing_texture(look, seed)
    _, dark, light, _ = PALETTES[look]
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r < 2.3:
                col = mix((0x14, 0x11, 0x10), (0x2E, 0x28, 0x24), max(0.0, min(1.0, (r - 0.8) / 1.5)))
            elif r < 4.5:
                col = mix(dark, light, max(0.0, min(1.0, 0.55 - dx * 0.07 - dy * 0.07)))
                if abs(abs(dx) - 2.5) < 0.6 and abs(abs(dy) - 2.5) < 0.6:
                    col = mix(dark, (0, 0, 0), 0.35)
            elif r < 5.1:
                col = mix(mix(dark, (0, 0, 0), 0.4), img.getpixel((x, y))[:3], 0.3)
            else:
                continue
            img.putpixel((x, y), col + (255,))
    return sooted_texture(img, seed) if sooted else img


def sooted_texture(img, seed):
    """img blackened by the fire under it, unevenly, as a Pressurizer's underside is."""
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            col = img.getpixel((x, y))[:3]
            img.putpixel((x, y), mix(col, (0x1C, 0x19, 0x17), 0.45 + rnd.uniform(0, 0.2)) + (255,))
    return img


def pressurizer_vessel_side_texture(seed, look='steel'):
    """The vessel's drum, laid out as its model reads it (row 16 - y for height y): plates of its metal, brushed
    upright, with a riveted seam near its foot (y 1 to 2) and one under its shoulder (y 10 to 11), then the shoulder
    and crown above, lit as they turn to the sky."""
    base, dark, light, speck = PALETTES[look]
    rnd = random.Random(seed)
    polished = look in TINTED
    deep = mix(dark, (0, 0, 0), 0.4)
    streak = [rnd.uniform(-0.1, 0.1) * (1.4 if polished else 1) for _ in range(16)]
    img = Image.new('RGBA', (16, 16))
    for v in range(16):
        y = 15 - v
        for u in range(16):
            t = 0.5 + streak[u] + rnd.uniform(-0.05, 0.05)
            if polished:
                t += 0.6 * math.exp(-((u - 5) / 2.2) ** 2)
            if y >= 12:
                t += 0.15 * (y - 11)
            col = mix(dark, light, max(0.0, min(1.0, t)))
            if y in (1, 10):
                col = mix(col, light, 0.3) if u % 2 else mix(deep, dark, 0.5)
            elif y in (0, 9) or y == 11:
                col = mix(col, deep, 0.35)
            elif y == 12:
                col = mix(col, deep, 0.2)
            if speck and rnd.random() < 0.08:
                col = mix(col, speck, 0.5)
            img.putpixel((u, v), col + (255,))
    return img


def pressurizer_vessel_top_texture(seed, look='steel'):
    """The vessel's top from above, square as it is since 0.26.0: plate lit on its upper left, a darker line round the
    edge of the tank (pixels 2 and 13), its shoulder (3 and 12) and its crown (5 and 10), darker round the valve's
    foot."""
    base, dark, light, speck = PALETTES[look]
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = max(abs(dx), abs(dy))
            t = 0.55 - (dx + dy) * 0.035 + rnd.uniform(-0.05, 0.05)
            if d in (2.5, 4.5, 5.5):
                t -= 0.22
            col = mix(dark, light, max(0.0, min(1.0, t)))
            if d < 1.6:
                col = mix(col, (0, 0, 0), 0.4)
            if speck and rnd.random() < 0.08:
                col = mix(col, speck, 0.5)
            img.putpixel((x, y), col + (255,))
    return img


BRASS_FITTING = ((0x7A, 0x52, 0x22), (0xC8, 0x92, 0x3E), (0xF4, 0xD0, 0x7A))


def pressurizer_valve_texture():
    """The brass of the safety valve on a vessel's crown, and of the boss a dial's needle turns on."""
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(BRASS_FITTING, 0.75 - (x + y) * 0.025) + (255,))
    return img


def pressurizer_needle_texture():
    """A dial's needle: blackened steel, a little lighter along its length."""
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix((0x1A, 0x17, 0x16), (0x3A, 0x34, 0x30), 0.5 - (x - 7.5) * 0.08) + (255,))
    return img


def vessel_elements(side, top, valve, lift=0):
    """The vessel standing on a Pressurizer, narrower than a block and square since 0.26.0 (Taran: no staggered
    corners): a riveted tank 12 pixels across and 12 high, a shoulder and crown stepping in above it, and a brass
    safety valve on top. lift raises it, for the item, which shows the vessel on its Pressurizer: each face keeps the
    UV it has on the block (lifted)."""
    def tank(frm, to, down=False):
        faces = {d: face(side) for d in ('north', 'south', 'east', 'west')}
        faces['up'] = face(top)
        if down:
            faces['down'] = face(top, None if lift else 'down')
        return box(frm, to, faces)
    elements = [
        tank([2, 0, 2], [14, 12, 14], down=True),
        tank([3, 12, 3], [13, 13, 13]),
        tank([5, 13, 5], [11, 14, 11]),
        box([7, 14, 7], [9, 15.5, 9], all_faces(valve, skip=('down',))),
        box([6.5, 15.5, 7.5], [9.5, 16, 8.5], all_faces(valve)),
    ]
    return [lifted(e, lift) for e in elements] if lift else elements


def auto_uv(frm, to, direction):
    """The UV Minecraft gives a face that names none, from where its element lies in the block (BlockElement)."""
    (fx, fy, fz), (tx, ty, tz) = frm, to
    return {'down': [fx, 16 - tz, tx, 16 - fz], 'up': [fx, fz, tx, tz],
            'north': [16 - tx, 16 - ty, 16 - fx, 16 - fy], 'south': [fx, 16 - ty, tx, 16 - fy],
            'west': [fz, 16 - ty, tz, 16 - fy], 'east': [16 - tz, 16 - ty, 16 - fz, 16 - fy]}[direction]


def lifted(element, lift):
    """element raised lift pixels, each face keeping the UV it had where it was. Minecraft works out a face's UV from
    where it lies in its block, so one above the block's top would reach off its sprite into others on the atlas (the
    Pressurizer items' vessels showed scraps of other textures until 0.28.0)."""
    frm, to = element['from'], element['to']
    faces = {d: dict(f, uv=f.get('uv', auto_uv(frm, to, d))) for d, f in element['faces'].items()}
    return box([frm[0], frm[1] + lift, frm[2]], [to[0], to[1] + lift, to[2]], faces)


def vessel_nozzle_elements(side, port):
    """The nozzle a vessel puts out to a pipe joining one of its sides (Taran, 0.26.0: the model reaches the pipes it
    joins), drawn on its north side and turned by its blockstate: 8 pixels square, from the tank out to the edge of the
    block, where Create's pipe clamps its flange over its end. Its sides are the tank's plate between its seams, run
    along its length."""
    run = lambda d: {'texture': side, 'uv': [4, 8, 12, 10], 'rotation': 90 if d in ('east', 'west') else 0}
    return [box([4, 4, 0], [12, 12, 2], dict({d: run(d) for d in ('east', 'west', 'up', 'down')},
                                              north={'texture': port, 'uv': [4, 4, 12, 12]}))]


def pressurizer_body_elements(top='#top'):
    """A Pressurizer's lower block, drawn facing north: framed as Create's chain drive is, with the two sides its shaft
    goes in at (east and west, Taran, 0.26.0) sunk 0.95 pixels inside the frame round the shaft's hole, so a shaft
    there does not flicker against its face. The frame and the sunk face share one texture, laid on by where each part
    is. Its dial is on the front, its back is plain, its top is under the vessel (top names it: a port on one from
    before 0.24.0 with no room for a vessel) and its underside is sooted from the fire it stands on; the frame's inner
    faces, seen in the recesses, are plain."""
    F, B, A, D = '#front', '#back', '#axis', '#bottom'
    at = lambda tex, uv, cull=None: dict(face(tex, cull), uv=uv)
    return [
        box([0, 0, 0], [16, 2, 16], {'north': at(F, [0, 14, 16, 16], 'north'), 'south': at(B, [0, 14, 16, 16], 'south'),
                                     'east': at(A, [0, 14, 16, 16], 'east'), 'west': at(A, [0, 14, 16, 16], 'west'),
                                     'up': at(B, [0, 0, 16, 16]), 'down': at(D, [0, 0, 16, 16], 'down')}),
        box([0, 14, 0], [16, 16, 16], {'north': at(F, [0, 0, 16, 2], 'north'), 'south': at(B, [0, 0, 16, 2], 'south'),
                                       'east': at(A, [0, 0, 16, 2], 'east'), 'west': at(A, [0, 0, 16, 2], 'west'),
                                       'up': at(top, [0, 0, 16, 16], 'up'), 'down': at(B, [0, 0, 16, 16])}),
        box([0, 2, 0], [16, 14, 2], {'north': at(F, [0, 2, 16, 14], 'north'), 'east': at(A, [14, 2, 16, 14], 'east'),
                                     'west': at(A, [0, 2, 2, 14], 'west'), 'south': at(B, [0, 2, 16, 14])}),
        box([0, 2, 14], [16, 14, 16], {'south': at(B, [0, 2, 16, 14], 'south'), 'east': at(A, [0, 2, 2, 14], 'east'),
                                       'west': at(A, [14, 2, 16, 14], 'west'), 'north': at(B, [0, 2, 16, 14])}),
        box([0.95, 2, 2], [15.05, 14, 14], {'east': at(A, [2, 2, 14, 14]), 'west': at(A, [2, 2, 14, 14])}),
    ]


def needle_model():
    """A Pressurizer's dial needle, on a dial facing south, pointing straight up from the middle of the face; the
    renderer turns it to the Pressurizer's front and swings it with the pressure."""
    N, V = '#needle', '#valve'
    thin = lambda tex: {d: face(tex) for d in ('south', 'east', 'west', 'up', 'down')}
    return {
        'textures': {'needle': 'esoterra_core:block/pressurizer_needle', 'valve': 'esoterra_core:block/pressurizer_valve',
                     'particle': 'esoterra_core:block/pressurizer_needle'},
        'elements': [box([7.5, 8, 16.05], [8.5, 10, 16.25], thin(N)),
                     box([7.75, 10, 16.05], [8.25, 12.25, 16.25], thin(N)),
                     box([7.3, 7.3, 16.05], [8.7, 8.7, 16.45], thin(V))]}


def pressurizer_textures(name, look, seed, vessel_seed):
    """A Pressurizer's faces and its vessel's, in one metal: name_front (the dial), name_axis (its two sides, where its
    shaft goes in), name_top (its back and top), name_bottom (sooted), name_side (a port: the top of one with no
    vessel, and the end of a nozzle), name_vessel_side and name_vessel_top. The faces it had before 0.24.0 keep their
    seeds; the vessel's and the port's come from vessel_seed."""
    save_png(casing_texture(look, seed, hole=True), asset('textures', 'block', name + '_axis.png'))
    save_png(pressurizer_dial_texture(seed + 1, look), asset('textures', 'block', name + '_front.png'))
    save_png(casing_texture(look, seed + 2), asset('textures', 'block', name + '_top.png'))
    save_png(sooted_texture(casing_texture(look, seed + 3), seed + 3), asset('textures', 'block', name + '_bottom.png'))
    save_png(pressurizer_port_texture(vessel_seed, look), asset('textures', 'block', name + '_side.png'))
    save_png(pressurizer_vessel_side_texture(vessel_seed + 1, look),
             asset('textures', 'block', name + '_vessel_side.png'))
    save_png(pressurizer_vessel_top_texture(vessel_seed + 2, look), asset('textures', 'block', name + '_vessel_top.png'))


def pressurizer_models(name):
    """A Pressurizer's block models in one metal, drawn facing north (its dial) and turned by its blockstate: one with
    a vessel on it, and name_open for one from before 0.24.0 with no room for a vessel, whose top is a port that still
    takes pipes; its vessel's, and the nozzle its vessel puts out to a pipe."""
    tex = lambda face_name: f'esoterra_core:block/{name}_{face_name}'
    body = {'front': tex('front'), 'back': tex('top'), 'axis': tex('axis'), 'top': tex('top'), 'port': tex('side'),
            'bottom': tex('bottom'), 'particle': tex('axis')}
    write_json(asset('models', 'block', name + '.json'), {'textures': body, 'elements': pressurizer_body_elements()})
    write_json(asset('models', 'block', name + '_open.json'),
               {'textures': body, 'elements': pressurizer_body_elements('#port')})
    vessel = {'side': tex('vessel_side'), 'top': tex('vessel_top'), 'valve': 'esoterra_core:block/pressurizer_valve',
              'port': tex('side'), 'particle': tex('vessel_side')}
    write_json(asset('models', 'block', name + '_vessel.json'),
               {'textures': vessel, 'elements': vessel_elements('#side', '#top', '#valve')})
    write_json(asset('models', 'block', name + '_vessel_nozzle.json'),
               {'textures': vessel, 'elements': vessel_nozzle_elements('#side', '#port')})


def vessel_multipart(model, when=None):
    """A vessel's blockstate parts: its tank, and a nozzle out of each side a pipe joins (model_nozzle, turned from
    north). when, if given, is the rest of the condition each part shows on (a titanium one's patina)."""
    cond = lambda extra: dict(when or {}, **extra)
    parts = [dict({'when': when} if when else {}, apply={'model': model})]
    for side, turn in FACING_TURNS:
        apply = {'model': model + '_nozzle'}
        if turn:
            apply['y'] = turn
        parts.append({'when': cond({side: 'true'}), 'apply': apply})
    return parts


def pressurizer_item_model(name):
    """The item shows the Pressurizer with its vessel on it, two blocks tall, shrunk to fit a slot."""
    tex = lambda face_name: f'esoterra_core:block/{name}_{face_name}'
    write_json(asset('models', 'item', name + '.json'), {
        'parent': 'minecraft:block/block',
        'textures': {'front': tex('front'), 'back': tex('top'), 'axis': tex('axis'), 'top': tex('top'),
                     'bottom': tex('bottom'), 'vessel_side': tex('vessel_side'), 'vessel_top': tex('vessel_top'),
                     'valve': 'esoterra_core:block/pressurizer_valve', 'particle': tex('axis')},
        'elements': pressurizer_body_elements() + vessel_elements('#vessel_side', '#vessel_top', '#valve', lift=16),
        'display': {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, -3.2, 0], 'scale': [0.4, 0.4, 0.4]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.18, 0.18, 0.18]},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, -2.8, 0], 'scale': [0.35, 0.35, 0.35]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [0.25, 0.25, 0.25]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1.5, 0], 'scale': [0.28, 0.28, 0.28]},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1.5, 0], 'scale': [0.28, 0.28, 0.28]}}})


FACING_TURNS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def gen_pressurizer():
    """The Pressurizer (Taran, 2026-10-22; two blocks since 0.24.0): a steel body with its dial on the front (north,
    turned by facing) and its shaft through its two sides (since 0.26.0), under a square steel pressure vessel narrower
    than a block, which takes pipes and funnels on its four sides and puts a nozzle out to each pipe. Its recipes: ethylene into polyethylene pellets at 512 RPM over heat, vinyl chloride
    into PVC resin at 256, water into pressurised steam at 128 over a Hot fire."""
    pressurizer_textures('pressurizer', 'steel', 1320, 1400)
    save_png(pressurizer_valve_texture(), asset('textures', 'block', 'pressurizer_valve.png'))
    save_png(pressurizer_needle_texture(), asset('textures', 'block', 'pressurizer_needle.png'))
    write_json(asset('models', 'block', 'pressurizer', 'needle.json'), needle_model())
    pressurizer_models('pressurizer')
    pressurizer_item_model('pressurizer')
    variants = {}
    for facing, turn in FACING_TURNS:
        for vessel in ('true', 'false'):
            variant = {'model': 'esoterra_core:block/pressurizer' + ('' if vessel == 'true' else '_open')}
            if turn:
                variant['y'] = turn
            variants[f'facing={facing},vessel={vessel}'] = variant
    write_json(asset('blockstates', 'pressurizer.json'), {'variants': variants})
    write_json(asset('blockstates', 'pressurizer_vessel.json'),
               {'multipart': vessel_multipart('esoterra_core:block/pressurizer_vessel')})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'pressurizer.json'), loot_self('pressurizer'))
    # a steel tank to hold the pressure, a steel shaft to drive it, on a steel casing
    recipe('pressurizer', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'PTP', ' C '],
        'key': {'S': item('esoterra_core:steel_shaft'), 'P': {'tag': 'forge:plates/steel'},
                'T': item('esoterra_core:steel_fluid_tank'), 'C': item('esoterra_core:steel_casing')},
        'result': item('esoterra_core:pressurizer')})
    for name, feed, result, heat, speed, time in (
            ('polyethylene_pellets', {'fluid': 'esoterra_core:ethylene', 'amount': 100}, item('esoterra_core:polyethylene_pellets'),
             'warm', 512, 60),
            ('pvc_resin', {'fluid': 'esoterra_core:vinyl_chloride', 'amount': 100}, item('esoterra_core:pvc_resin'), 'cold', 256, 80),
            ('pressurized_steam', {'fluidTag': 'minecraft:water', 'amount': 20},
             {'fluid': 'esoterra_core:pressurized_steam', 'amount': 20}, 'hot', 128, 1)):
        recipe(f'pressurizing/{name}', {'type': 'esoterra_core:pressurizing', 'heat': heat, 'min_speed': speed,
                                        'processingTime': time, 'ingredients': [feed], 'results': [result]})


def tint_patinas():
    """(patina, texture prefix) for each value of a titanium machine's patina: its four temper colours, waxed or not."""
    out = []
    for waxed in ('', 'waxed_'):
        for stage, prefix in TINT_PREFIXES.items():
            out.append(((waxed + stage if stage != 'unaffected' else waxed.rstrip('_') or 'none'), prefix))
    return out


def gen_titanium_pressurizer():
    """The titanium Pressurizer (Taran, stage 4: steel now, titanium later): the steel one's body and vessel in
    titanium, in each temper colour it takes as it heats, kept in its patina as on every titanium machine; its vessel
    shows the colour of the body under it. Its recipe is the steel one's in titanium, round the same steel tank."""
    for n, (stage, prefix) in enumerate(TINT_PREFIXES.items()):
        name = prefix + 'titanium_pressurizer'
        pressurizer_textures(name, prefix + 'titanium', 1330 + 4 * n, 1403 + 3 * n)
        pressurizer_models(name)
    pressurizer_item_model('titanium_pressurizer')
    variants = {}
    for facing, turn in FACING_TURNS:
        for vessel in ('true', 'false'):
            for patina, prefix in tint_patinas():
                variant = {'model': f'esoterra_core:block/{prefix}titanium_pressurizer' + ('' if vessel == 'true' else '_open')}
                if turn:
                    variant['y'] = turn
                variants[f'facing={facing},patina={patina},vessel={vessel}'] = variant
    write_json(asset('blockstates', 'titanium_pressurizer.json'), {'variants': variants})
    patinas = {}
    for patina, prefix in tint_patinas():
        patinas.setdefault(prefix, []).append(patina)
    write_json(asset('blockstates', 'titanium_pressurizer_vessel.json'), {'multipart': [
        part for prefix, names in patinas.items()
        for part in vessel_multipart(f'esoterra_core:block/{prefix}titanium_pressurizer_vessel', {'patina': '|'.join(names)})]})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'titanium_pressurizer.json'), loot_self('titanium_pressurizer'))
    recipe('titanium_pressurizer', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' S ', 'PTP', ' C '],
        'key': {'S': item('esoterra_core:titanium_shaft'), 'P': {'tag': 'forge:plates/titanium'},
                'T': item('esoterra_core:steel_fluid_tank'), 'C': item('esoterra_core:titanium_casing')},
        'result': item('esoterra_core:titanium_pressurizer')})


def pressurizer_lang():
    return {
        'block.esoterra_core.pressurizer': 'Pressurizer',
        'block.esoterra_core.pressurizer.tooltip.summary': 'Squeezes the fluid piped into it, its _shaft_ working a pump into the _pressure vessel_ on top. _Speed is pressure_: each job needs a _least speed_, and faster than that is quicker. It needs _room above_ for its vessel.',
        'block.esoterra_core.pressurizer.tooltip.condition1': 'What it squeezes',
        'block.esoterra_core.pressurizer.tooltip.behaviour1': '_Ethylene_ into _polyethylene pellets_ at _512 RPM_, with _heat_ under it. _Vinyl chloride_ into _PVC resin_ at _256 RPM_, heated or not. _Water_ into _pressurised steam_ at _128 RPM_, over a _Hot_ fire.',
        'block.esoterra_core.pressurizer.tooltip.condition2': 'Pressurised steam',
        'block.esoterra_core.pressurizer.tooltip.behaviour2': 'It is all a _steel boiler_ runs on: every _10 mB a tick_ piped in is a boiler level. It makes _20 mB a tick at 128 RPM_, twice that at 256 and _80 at 512_.',
        'block.esoterra_core.pressurizer.tooltip.condition3': 'Pipes and funnels',
        'block.esoterra_core.pressurizer.tooltip.behaviour3': 'Fluid goes in at any of the _four sides_ of its _vessel_, which reaches out to meet each pipe, and what it makes is drawn off the same sides: fluid by _pumps_, items by _funnels_ or an _empty hand_. Its _shaft_ goes in at _either side_ of the lower block, left or right of the dial.',
        'block.esoterra_core.pressurizer.tooltip.condition4': 'The dial',
        'block.esoterra_core.pressurizer.tooltip.behaviour4': 'Reads the _pressure_, which is how fast it turns: from nothing to the _top speed_ of its metal, each mark a quarter of it. Past top speed the needle is in the _red_; turned the other way it drops _below zero_, into the _blue_, as it pulls a vacuum.',
        'block.esoterra_core.pressurizer_vessel': 'Pressurizer Vessel',
        'block.esoterra_core.titanium_pressurizer_vessel': 'Titanium Pressurizer Vessel',
        'block.esoterra_core.titanium_pressurizer': 'Titanium Pressurizer',
        'block.esoterra_core.titanium_pressurizer.tooltip.summary': 'The Pressurizer in _titanium_: it takes up to _2048 RPM_ where the steel one stops at _512_, so it squeezes up to _four times as fast_. Like all titanium it _heats as it turns_ and _burns_ if nothing cools it: past about _128 RPM_ give it a _Water Cooler_.',
        'block.esoterra_core.titanium_pressurizer.tooltip.condition1': 'What it squeezes',
        'block.esoterra_core.titanium_pressurizer.tooltip.behaviour1': 'The same as the steel one: _ethylene_ into _polyethylene pellets_ at _512 RPM_ over _heat_, _vinyl chloride_ into _PVC resin_ at _256 RPM_, _water_ into _pressurised steam_ at _128 RPM_ over a _Hot_ fire. Twice as fast is twice as quick, and steam comes at up to _320 mB a tick_ at 2048.',
        'block.esoterra_core.titanium_pressurizer.tooltip.condition2': 'Temper colours',
        'block.esoterra_core.titanium_pressurizer.tooltip.behaviour2': 'Heat turns it _gold_, _purple_ and _blue_ for good; _hydrochloric acid_ strips it back.',
        'esoterra_core.jei.pressurizing': 'Pressurizing',
        'esoterra_core.jei.pressurizing.heated': '%s RPM \u00b7 %s \u00b7 %s',
        'esoterra_core.jei.pressurizing.unheated': '%s RPM \u00b7 %s',
        'esoterra_core.jei.pressurizing.seconds': '%ss',
        'esoterra_core.jei.pressurizing.rate': '%s mB a tick',
        'esoterra_core.jei.pressurizing.speed': 'Its least speed, %s RPM: nothing happens slower, and twice as fast is twice as quick',
        'esoterra_core.jei.pressurizing.heat': 'The heat under the Pressurizer, at least; any hotter works the same',
        'esoterra_core.goggles.pressurizer.idle': 'Idle: pipe in what to squeeze',
        'esoterra_core.goggles.pressurizer.working': 'Squeezing',
        'esoterra_core.goggles.pressurizer.too_slow': 'Too slow: this needs %s RPM',
        'esoterra_core.goggles.pressurizer.too_cold': 'Too cold: this needs %s heat under it',
        'esoterra_core.goggles.pressurizer.waiting': 'Waiting for a full batch',
        'esoterra_core.goggles.pressurizer.full': 'Full: draw off what it made',
        'esoterra_core.goggles.pressurizer.feed': 'Holding %s, %s mB',
        'esoterra_core.goggles.pressurizer.output': 'Made %s, %s mB',
        'esoterra_core.goggles.pressurizer.made': 'Made %s %s',
        'esoterra_core.boiler.steam': 'Steam',
        # padded as Create pads Water, so its bar lines up with Size's
        'esoterra_core.boiler.steam_dots': '... ',
        'esoterra_core.boiler.steam_input_rate': 'Pressurised steam input rate',
    }


# ------------------------------------------------------------------------------------------------ cooling (0.18.0)

COPPER_STAGES = ('unaffected', 'exposed', 'weathered', 'oxidized')


def copper_look(stage):
    """The palette of copper at a weathering stage: 'copper', 'exposed_copper' and so on."""
    return stage_prefix('copper', stage) + 'copper'


def look_suffix(stage):
    """What a copper look's textures and models are named with: nothing when fresh, '_exposed' and so on."""
    return '' if stage == 'unaffected' else '_' + stage


def speckle(col, palette, rnd):
    """Now and then a dot of the next stage's colour on weathered copper, none on fresh. Its random numbers are its
    own, so the grain under the specks is the same at every stage."""
    if palette[3] and rnd.random() < 0.1:
        return mix(col, palette[3], 0.6)
    return col


def patina_keys(stage):
    """The patina values that look like a stage, as a multipart condition: 'none|waxed' and so on."""
    return '|'.join(patina for patina, look in PATINAS.items() if look == stage)


def water_cooler_top_texture(seed, stage='unaffected'):
    """The top of the Water Cooler's copper jacket (columns and rows 1 to 14): a lid with a bevelled rim, lit on its
    upper left, a steel screw in each corner, and in the middle a recessed plate with the serpentine channel the water
    runs through pressed into it. Its copper at a weathering stage, for the patina the jacket takes."""
    palette = PALETTES[copper_look(stage)]
    rnd, specks = random.Random(seed), random.Random(seed + 7919)
    # the channel: three runs across, joined at alternate ends
    channel = {(x, y) for y in (5, 7, 9) for x in range(5, 11)} | {(10, 6), (5, 8), (10, 10)} \
        | {(x, 10) for x in range(6, 11)}
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.uniform(-0.04, 0.04)
            edge = min(x, y, 15 - x, 15 - y)
            if edge <= 1:
                # the rim: lit along the top and left, shadowed along the bottom and right
                t = 0.82 if (x <= 1 or y <= 1) and x < 14 and y < 14 else 0.3
            elif edge == 2:
                t = 0.6
            elif edge == 3:
                # the plate is let into the lid: a shadow under its top and left lip, light on the far edges
                t = 0.28 if x == 3 or y == 3 else 0.7
            elif (x, y) in channel:
                t = 0.24
            else:
                t = 0.52
            img.putpixel((x, y), speckle(ramp(palette, t + n), palette, specks) + (255,))
    steel = PALETTES['iron']
    for sx, sy in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel((sx, sy), ramp(steel, 0.7) + (255,))
    return img


def water_cooler_side_texture(seed, stage='unaffected'):
    """The sides of the Water Cooler's jacket (columns 1 to 14, rows 4 to 11): the lid's lit edge and its seam over
    the body, the lid's screws, and a round pipe fitting in the middle, a dark bore in a lit ring, where water comes
    in or goes out. Its copper at a weathering stage, as the top's."""
    palette = PALETTES[copper_look(stage)]
    rnd, specks = random.Random(seed), random.Random(seed + 7919)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        streak = rnd.uniform(-0.05, 0.05)
        for x in range(16):
            t = {4: 0.85, 5: 0.6, 6: 0.22, 11: 0.3}.get(y, 0.5 + streak) + rnd.uniform(-0.04, 0.04)
            if y == 5 and x in (2, 13):
                t = 0.2  # a screw holding the lid down
            r = math.hypot(x - 7.5, y - 8.5)
            if r < 1.2:
                t = 0.08  # the fitting's bore
            elif r < 2:
                t = 0.88 if x + y < 16 else 0.4
            img.putpixel((x, y), speckle(ramp(palette, t), palette, specks) + (255,))
    return img


def water_cooler_base_texture(seed):
    """The Water Cooler's aluminium base plate, as the Heat Sink's: rows 0 and 1 are its edge, a lit chamfer over a
    grey thermal pad; drawn as its top, only a pixel shows round the jacket, lit on the upper left."""
    palette = PALETTES['aluminium']
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.uniform(-0.03, 0.03)
            if y == 1 and 0 < x < 15:
                col = mix((0x4E, 0x54, 0x5E), (0x6A, 0x70, 0x7A), 0.5 + n * 4)
            else:
                col = ramp(palette, (0.82 if y == 0 or x == 0 else 0.4 if y == 15 or x == 15 else 0.6) + n)
            img.putpixel((x, y), col + (255,))
    return img


def water_cooler_model():
    """Drawn bolted to the block below: a heat sink's base plate, two pixels thick, under a copper water jacket eight
    high. WaterCoolerBlock's shape is the same two boxes."""
    s, t, j = '#base', '#top', '#side'
    base = box([0, 0, 0], [16, 2, 16], dict(
        {'down': {'uv': [0, 0, 16, 16], 'texture': s, 'cullface': 'down'}, 'up': {'uv': [0, 0, 16, 16], 'texture': s}},
        **{side: {'uv': [0, 0, 16, 2], 'texture': s, 'cullface': side} for side in ('north', 'south', 'east', 'west')}))
    jacket = box([1, 2, 1], [15, 10, 15], dict(
        {'up': {'uv': [1, 1, 15, 15], 'texture': t}},
        **{side: {'uv': [1, 4, 15, 12], 'texture': j} for side in ('north', 'south', 'east', 'west')}))
    return {'parent': 'minecraft:block/block',
            'textures': {'base': 'esoterra_core:block/water_cooler_base', 'top': 'esoterra_core:block/water_cooler_top',
                         'side': 'esoterra_core:block/water_cooler_side', 'particle': 'esoterra_core:block/water_cooler_side'},
            'elements': [base, jacket]}


def radiator_header_texture(seed):
    """The inside and edges of a radiator's front and back plates, brushed aluminium with no rim, so the plates of
    radiators joined into a panel run on as one. Rows 0 and 1 and rows 14 and 15 are the edges: the tank crimped onto
    the plate, a lit lip on the outside and a row of crimped tabs inside it."""
    palette = PALETTES['aluminium']
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if y in (0, 15):
                t = 0.84
            elif y in (1, 14):
                t = 0.62 if x % 4 in (1, 2) else 0.3
            else:
                t = 0.42
            img.putpixel((x, y), ramp(palette, t + rnd.uniform(-0.04, 0.04)) + (255,))
    return img


def radiator_panel_texture(seed, stage='unaffected'):
    """The outside of a radiator's front and back plates: a pressed aluminium tank face with a rib across the middle
    each way, lit on one side and shaded on the other, and the ends of the four copper tubes brazed into it in rings,
    so radiators joined into a panel show an even grid of them. The copper at a weathering stage."""
    palette, copper = PALETTES['aluminium'], PALETTES[copper_look(stage)]
    rnd, specks = random.Random(seed), random.Random(seed + 7919)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            t = 0.55 + rnd.uniform(-0.03, 0.03)
            if x == 7 or y == 7:
                t = 0.8
            elif x == 8 or y == 8:
                t = 0.32
            col = ramp(palette, t)
            # the tube ends at the four corners of the core: a dark bore in a ring of braze, lit on its upper left
            dx, dy = x % 8 - 4, y % 8 - 4
            if -2 <= dx <= 1 and -2 <= dy <= 1 and not (dx in (-2, 1) and dy in (-2, 1)):
                if dx in (-1, 0) and dy in (-1, 0):
                    col = ramp(copper, 0.12 if (dx, dy) == (0, 0) else 0.3)
                else:
                    col = speckle(ramp(copper, 0.85 if dx + dy < -1 else 0.55 if dx + dy < 1 else 0.35), copper,
                                  specks)
            img.putpixel((x, y), col + (255,))
    return img


def radiator_fin_texture(seed):
    """A radiator's thin aluminium fins: rows 1 to 14 are a fin's face, pressed with louvres, slits lit on one lip and
    dark on the other, that turn the air through it; row 0 is its edge, seen side on, rippled where the louvres
    bend."""
    palette = PALETTES['aluminium']
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if y == 0:
                t = (0.86, 0.62, 0.34, 0.62)[x % 4]
            elif 2 <= x <= 13 and (y - 1) % 3 == 1:
                t = 0.78
            elif 2 <= x <= 13 and (y - 1) % 3 == 2:
                t = 0.3
            else:
                t = 0.55
            img.putpixel((x, y), ramp(palette, t + rnd.uniform(-0.03, 0.03)) + (255,))
    return img


def radiator_tube_texture(seed, stage='unaffected'):
    """Copper tube, as Create's fluid pipes are, lit down one side with a bright line where it catches the light:
    any two columns side by side are a tube's two faces. Its copper at a weathering stage."""
    palette = PALETTES[copper_look(stage)]
    rnd, specks = random.Random(seed), random.Random(seed + 7919)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            t = (0.9 if x % 4 == 0 else 0.62 if x % 4 == 1 else 0.38 if x % 4 == 2 else 0.22) + rnd.uniform(-0.04, 0.04)
            img.putpixel((x, y), speckle(ramp(palette, t), palette, specks) + (255,))
    return img


# fins half a pixel off the grid, so the gaps at both ends match; tubes at the four corners of the core
RADIATOR_FINS = [3.5, 5.5, 7.5, 9.5, 11.5]
RADIATOR_TUBES = [(3, 3), (11, 3), (3, 11), (11, 11)]


def radiator_model():
    """Drawn along y: a plate two pixels deep at each end, the panel's front and back where pipes join, five thin
    aluminium fins across it between them, and four copper tubes running through the fins from plate to plate. Air
    blows through the gaps; RadiatorBlock's shape is the plates and a core."""
    h, k, f, t = '#header', '#panel', '#fin', '#tube'
    elements = []
    for y0, y1, end in ((0, 2, 'down'), (14, 16, 'up')):
        faces = {end: {'uv': [0, 0, 16, 16], 'texture': k, 'cullface': end},
                 ('up' if end == 'down' else 'down'): {'uv': [0, 0, 16, 16], 'texture': h}}
        for side in ('north', 'south', 'east', 'west'):
            faces[side] = {'uv': [0, 16 - y1, 16, 16 - y0], 'texture': h, 'cullface': side}
        elements.append(box([0, y0, 0], [16, y1, 16], faces))
    for y in RADIATOR_FINS:
        faces = {'up': {'uv': [1, 1, 15, 15], 'texture': f}, 'down': {'uv': [1, 1, 15, 15], 'texture': f}}
        for side in ('north', 'south', 'east', 'west'):
            faces[side] = {'uv': [1, 0, 15, 1], 'texture': f}
        elements.append(box([1, y, 1], [15, y + 1, 15], faces))
    for x, z in RADIATOR_TUBES:
        elements.append(box([x, 2, z], [x + 2, 14, z + 2],
                            {side: {'uv': [0, 2, 2, 14], 'texture': t} for side in ('north', 'south', 'east', 'west')}))
    return {'parent': 'minecraft:block/block',
            'textures': {'header': 'esoterra_core:block/radiator_header', 'panel': 'esoterra_core:block/radiator_panel',
                         'fin': 'esoterra_core:block/radiator_fin', 'tube': 'esoterra_core:block/radiator_tube',
                         'particle': 'esoterra_core:block/radiator_header'},
            'elements': elements}


def gen_cooling():
    """The Water Cooler and the Radiator. The copper of each weathers by its patina, for looks only (Taran, 0.23.0):
    a model for each stage, which waxed ones keep."""
    for stage in COPPER_STAGES:
        sfx = look_suffix(stage)
        save_png(water_cooler_top_texture(1270, stage), asset('textures', 'block', f'water_cooler_top{sfx}.png'))
        save_png(water_cooler_side_texture(1274, stage), asset('textures', 'block', f'water_cooler_side{sfx}.png'))
        if sfx:
            write_json(asset('models', 'block', f'water_cooler{sfx}.json'), {
                'parent': 'esoterra_core:block/water_cooler',
                'textures': {'top': f'esoterra_core:block/water_cooler_top{sfx}', 'side': f'esoterra_core:block/water_cooler_side{sfx}',
                             'particle': f'esoterra_core:block/water_cooler_side{sfx}'}})
    save_png(water_cooler_base_texture(1275), asset('textures', 'block', 'water_cooler_base.png'))
    write_json(asset('models', 'block', 'water_cooler.json'), water_cooler_model())
    write_json(asset('models', 'item', 'water_cooler.json'), {'parent': 'esoterra_core:block/water_cooler'})
    write_json(asset('blockstates', 'water_cooler.json'), {'variants': {
        f'facing={facing},patina={patina}': dict({'model': f'esoterra_core:block/water_cooler{look_suffix(stage)}'}, **rot)
        for facing, rot in DOWN_TURNS.items() for patina, stage in PATINAS.items()}})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'water_cooler.json'), loot_self('water_cooler'))
    # a heat sink with a copper jacket and two pipe fittings on it
    recipe('water_cooler', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [item('esoterra_core:heat_sink'), item('create:fluid_pipe'), item('create:fluid_pipe'),
                        {'tag': 'forge:plates/copper'}, {'tag': 'forge:plates/copper'}],
        'result': item('esoterra_core:water_cooler')})

    save_png(radiator_header_texture(1271), asset('textures', 'block', 'radiator_header.png'))
    for stage in COPPER_STAGES:
        sfx = look_suffix(stage)
        save_png(radiator_panel_texture(1273, stage), asset('textures', 'block', f'radiator_panel{sfx}.png'))
        save_png(radiator_tube_texture(1272, stage), asset('textures', 'block', f'radiator_tube{sfx}.png'))
        if sfx:
            write_json(asset('models', 'block', f'radiator{sfx}.json'), {
                'parent': 'esoterra_core:block/radiator',
                'textures': {'panel': f'esoterra_core:block/radiator_panel{sfx}', 'tube': f'esoterra_core:block/radiator_tube{sfx}'}})
    save_png(radiator_fin_texture(1276), asset('textures', 'block', 'radiator_fin.png'))
    write_json(asset('models', 'block', 'radiator.json'), radiator_model())
    write_json(asset('models', 'item', 'radiator.json'), {'parent': 'esoterra_core:block/radiator'})
    turns = {'y': {}, 'z': {'x': 90}, 'x': {'x': 90, 'y': 90}}
    write_json(asset('blockstates', 'radiator.json'), {'variants': {
        f'axis={axis},patina={patina}': dict({'model': f'esoterra_core:block/radiator{look_suffix(stage)}'}, **rot)
        for axis, rot in turns.items() for patina, stage in PATINAS.items()}})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'radiator.json'), loot_self('radiator'))
    # thin fins on tubes: three pipes between two columns of sheets make two
    recipe('radiator', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SPS', 'SPS', 'SPS'],
        'key': {'S': {'tag': 'forge:plates/aluminium'}, 'P': item('create:fluid_pipe')},
        'result': item('esoterra_core:radiator', 2)})
    # a fan's air blows on through a radiator, so one fan under a panel cools the whole column above it
    write_json(data('create', 'tags', 'blocks', 'fan_transparent.json'), tag(['esoterra_core:radiator']))
    # ethylene dichloride boiled with caustic soda: the soda takes its chlorine as salt, leaving ethylene glycol, and
    # the salt water goes back to be electrolysed
    recipe('mixing/ethylene_glycol', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [{'fluid': 'esoterra_core:ethylene_dichloride', 'amount': 250},
                        {'fluid': 'esoterra_core:caustic_soda', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:ethylene_glycol', 'amount': 250},
                    {'fluid': 'esoterra_core:salt_water', 'amount': 250}]})
    # coolant is glycol and water, half and half
    recipe('mixing/coolant', {
        'type': 'create:mixing',
        'ingredients': [{'fluid': 'esoterra_core:ethylene_glycol', 'amount': 250},
                        {'fluid': 'minecraft:water', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:coolant', 'amount': 500}]})


def cooling_lang():
    return {
        'block.esoterra_core.water_cooler': 'Water Cooler',
        'block.esoterra_core.water_cooler.tooltip.summary': (
            'A heat sink with a _water jacket_. Bolted onto a _Power Grid_ device or an _aluminium_ or _titanium '
            'support_, it draws the heat into _water_ piped through it, faster than any heat sink, and gives it '
            'back as _warm water_. _Cold water_ cools twice as fast, and _coolant_ three times as fast, coming out '
            '_hot_.'),
        'block.esoterra_core.water_cooler.tooltip.condition1': 'When placed',
        'block.esoterra_core.water_cooler.tooltip.behaviour1': (
            'Its base goes against the block you place it on. Pipe water or coolant in on any other face, and pipe '
            'what comes out away, or it stops when it is full.'),
        'block.esoterra_core.radiator': 'Radiator',
        'block.esoterra_core.radiator.tooltip.summary': (
            'Thin aluminium fins on copper tubes. It chills any _water_ into _cold water_, and _hot coolant_ back into '
            '_coolant_: slowly on its own, _much faster_ with an encased fan blowing through it. Cold water and '
            'coolant pass straight through.'),
        'block.esoterra_core.radiator.tooltip.condition1': 'When placed',
        'block.esoterra_core.radiator.tooltip.behaviour1': (
            'It faces you, or the radiator you place it against. Radiators _side by side_ facing the same way _join_ '
            'into one panel that shares what it holds, with pipes on its front or back anywhere. Every block chills its '
            'share, so a bigger panel chills more, and a _fan under each column_ blowing up cools the whole column.'),
        'esoterra_core.goggles.water_cooler.device': 'Cooling something at %s °C',
        'esoterra_core.goggles.water_cooler.cooling': 'Cooling',
        'esoterra_core.goggles.water_cooler.idle': 'Nothing warm to cool',
        'esoterra_core.goggles.water_cooler.loose': 'Not bolted to anything that heats up',
        'esoterra_core.goggles.water_cooler.dry': 'Nothing to cool with',
        'esoterra_core.goggles.water_cooler.full': 'What it gives back has nowhere to go',
        'esoterra_core.goggles.radiator.chilling': 'Chilling %s mB a second',
        'esoterra_core.goggles.radiator.passing': 'Already cold: passing straight through',
        'esoterra_core.goggles.radiator.idle': 'Nothing to chill',
        'esoterra_core.goggles.radiator.full': 'Full: what it gives out has nowhere to go',
        'esoterra_core.goggles.radiator.panel': '%s panel of %s blocks',
        'esoterra_core.goggles.radiator.fans': 'Fans blowing through it: %sx as fast',
        'esoterra_core.goggles.radiator.fanned_blocks': 'Fans blowing through %s of its %s blocks',
        'esoterra_core.goggles.radiator.still': 'Still air: a fan blowing through it chills much faster',
        'esoterra_core.goggles.coolant': '%s: %s / %s mB',
        'esoterra_core.jei.info.water_cooler': (
            'Bolt it onto a Power Grid device or an aluminium or titanium support and pipe water, cold water or coolant '
            'through it. It takes heat in step with how far above the air that is: on water 15 W for each degree, on '
            'cold water twice that, on coolant three times. Water comes out warm, coolant hot.'),
        'esoterra_core.jei.info.radiator': (
            'Chills any water into cold water, and hot coolant back into coolant: half a millibucket a tick for each '
            'block in still air, and much faster with a fan blowing through it. Radiators side by side join into a '
            'panel. Cold water and coolant pass straight through.'),
        'esoterra_core.jei.info.warm_water': (
            'What a Water Cooler gives back for water. A Radiator chills it into cold water. Poured out, it is only '
            'water.'),
        'esoterra_core.jei.info.cold_water': (
            'Taken by bucket, pump or hose pulley in any snowy biome or wherever else it snows, or chilled by a '
            'Radiator. In a Water Cooler it '
            'takes heat twice as fast as water. Poured out, it is only water.'),
        'esoterra_core.jei.info.coolant': (
            'Glycol and water. In a Water Cooler it takes heat three times as fast as water and comes out as hot '
            'coolant, which a Radiator cools back. It never wears out, so keep it going round a loop of coolers and '
            'radiators.'),
        'esoterra_core.jei.info.hot_coolant': (
            'What a Water Cooler gives back for coolant. A Radiator cools it back into coolant. Poured out, it is only '
            'coolant.'),
    }


def clean():
    """Everything under assets/esoterra_core, data/ and the colours' files in Create's and vanilla's assets is generated;
    start from nothing so renamed files do not linger (mauve's and rose's did, 0.58.0)."""
    import shutil
    for d in (ASSETS, DATA, os.path.join(RES, 'assets', 'create'), os.path.join(RES, 'assets', 'minecraft')):
        if os.path.isdir(d):
            shutil.rmtree(d)


# ------------------------------------------------------------------------------------------------ encased parts

# every casing a shaft or cog can be encased in (EncasingCasing), each with an encased shaft, cog and large cog
ENCASING = ['andesite', 'brass', 'copper', 'iron', 'steel', 'aluminium', 'titanium']
ENCASED_KINDS = ['shaft', 'cogwheel', 'large_cogwheel']


def encasing_looks():
    """Each casing's encased blocks go by its name, and titanium's by each of its tints as well (Tints)."""
    return [look for casing in ENCASING for look in (TINTED if casing == 'titanium' else [casing])]


def encased_blocks():
    return [f'esoterra_core:{look}_encased_{kind}' for look in encasing_looks() for kind in ENCASED_KINDS]


def encasing_textures(casing):
    """The textures an encased block in this casing takes: the casing itself, the opening a shaft comes out of, the
    inside seen through a cog's slot, and the slotted side (a sheet that joins up, for large cogs). Andesite and brass
    are Create's own; copper is Create's casing with an opening and slot cut in; iron, steel, aluminium and titanium are
    this mod's casings and gearbox faces, with their own metal inside (art_metals.encased_inside), not Create's wood."""
    if casing in ('andesite', 'brass'):
        return {'casing': f'create:block/{casing}_casing',
                'opening': 'create:block/gearbox' if casing == 'andesite' else 'create:block/brass_gearbox',
                'inside': 'minecraft:block/stripped_' + ('spruce' if casing == 'andesite' else 'dark_oak') + '_log_top',
                'side': f'create:block/{casing}_encased_cogwheel_side'}
    own = {'copper': 'create:block/copper_casing'}
    return {'casing': own.get(casing, f'esoterra_core:block/{casing}_casing'),
            'opening': f'esoterra_core:block/{casing}_encased_opening' if casing in own else f'esoterra_core:block/{casing}_gearbox',
            'inside': 'minecraft:block/stripped_spruce_log_top' if casing in own else f'esoterra_core:block/{casing}_encased_inside',
            'side': f'esoterra_core:block/{casing}_encased_cogwheel_side'}


def encasing_base(casing):
    """The face of a casing Create has no encased blocks in, as a 16 by 16 image."""
    if casing == 'copper':
        rows = create_texture('copper_casing')
        img = Image.new('RGBA', (16, 16))
        for y, row in enumerate(rows):
            for x, px in enumerate(row):
                img.putpixel((x, y), px)
        return img
    return casing_texture(casing, 600 + TEXTURE_STAGES.index(casing))


def encased_cog_side(base, open_left=False, open_right=False):
    """A casing face with the slot a small cog's teeth show through, as on Create's encased cogs: four pixels high
    across the panel, a little shadow on its upper lip, and open through the frame on a side that joins the next cog."""
    img = base.copy()
    for x in range(2, 14):
        img.putpixel((x, 5), mix(img.getpixel((x, 5))[:3], (0, 0, 0), 0.3) + (255,))
        img.putpixel((x, 10), mix(img.getpixel((x, 10))[:3], (0, 0, 0), 0.15) + (255,))
    x0, x1 = (0 if open_left else 2), (16 if open_right else 14)
    for y in range(6, 10):
        for x in range(x0, x1):
            img.putpixel((x, y), (0, 0, 0, 0))
    return img


def encased_cog_side_connected(base):
    """The two by two sheet the slotted sides join up from, laid out as Create's: alone, joined on the left, joined on
    the right, joined on both. Large encased cogs take their sides from it too."""
    sheet = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    for tx, ty in ((0, 0), (1, 0), (0, 1), (1, 1)):
        sheet.paste(encased_cog_side(base, open_left=tx == 1, open_right=ty == 1), (tx * 16, ty * 16))
    return sheet


def gen_encased_parts():
    import art_metals
    for casing in encasing_looks():
        # andesite's and brass's are Create's; the metals' slotted sides are drawn by hand (art_metals.encased_side)
        if casing in ('andesite', 'brass') or casing in art_metals.ENCASED:
            continue
        base = encasing_base(casing)
        if casing == 'copper':
            import art_kinetic
            opening = art_kinetic.with_bushing(base, casing)
            save_png(opening, asset('textures', 'block', f'{casing}_encased_opening.png'))
        save_png(encased_cog_side(base), asset('textures', 'block', f'{casing}_encased_cogwheel_side.png'))
        save_png(encased_cog_side_connected(base), asset('textures', 'block', f'{casing}_encased_cogwheel_side_connected.png'))

    for casing in encasing_looks():
        t = encasing_textures(casing)
        create_own = casing in ('andesite', 'brass')
        shaft_model = f'create:block/encased_shaft/block_{casing}' if create_own else f'esoterra_core:block/{casing}_encased_shaft'
        if not create_own:
            write_json(asset('models', 'block', f'{casing}_encased_shaft.json'), {
                'parent': 'create:block/encased_shaft/block',
                'textures': {'casing': t['casing'], 'opening': t['opening']}})
        turns = {'x': {'x': 90, 'y': 90}, 'y': {}, 'z': {'x': 90, 'y': 180}}
        write_json(asset('blockstates', f'{casing}_encased_shaft.json'), {'variants': {
            f'axis={axis}': dict({'model': shaft_model, 'uvlock': True}, **turn) for axis, turn in turns.items()}})
        for kind in ('cogwheel', 'large_cogwheel'):
            name = f'{casing}_encased_{kind}'
            variants = {}
            for top in ('false', 'true'):
                for bottom in ('false', 'true'):
                    suffix = ('_top' if top == 'true' else '') + ('_bottom' if bottom == 'true' else '')
                    model = (f'create:block/{name}{suffix}' if create_own else f'esoterra_core:block/{name}{suffix}')
                    if not create_own:
                        write_json(asset('models', 'block', f'{name}{suffix}.json'), {
                            'parent': f'create:block/encased_{kind}/block{suffix}',
                            'textures': {'1': t['inside'], '4': t['opening'], 'casing': t['casing'],
                                         'particle': t['casing'],
                                         'side': t['side'] + ('_connected' if kind == 'large_cogwheel' else '')}})
                    for axis, turn in turns.items():
                        variants[f'axis={axis},bottom_shaft={bottom},top_shaft={top}'] = dict({'model': model}, **turn)
            write_json(asset('blockstates', f'{name}.json'), {'variants': variants})


def encased_lang():
    kinds = {'shaft': 'Encased Shaft', 'cogwheel': 'Encased Cogwheel', 'large_cogwheel': 'Encased Large Cogwheel'}
    return {f'block.esoterra_core.{look}_encased_{kind}': f'{tinted_title(look)} {kinds[kind]}'
            for look in encasing_looks() for kind in ENCASED_KINDS}


# ------------------------------------------------------------------------------------------------ machine tiers

# the arm's textures, whose brass is their frame and dark wood their panel; in the others andesite is the frame and
# spruce the panel
BRASS_MACHINE_TEXTURES = ('brass_block', 'mechanical_arm', 'mechanical_arm_side')
# Create's crafter's, which no tier has any use for now the crafter comes in brass alone
CRAFTER_TEXTURES = ('crafter_thingies', 'crafter_side', 'crafter_side_connected')
# the parts of a sheet that are the machine's body, where that is not all of it: the millstone's turning stone is drawn
# by Create's renderer in Create's own texture, so its item keeps that stone as well, and only the rim and lid change
MACHINE_TEXTURE_REGIONS = {'millstone': ((0, 26, 16, 32), (20, 4, 32, 20))}
# the values of a machine's patina (Patina), and the weathering stage each looks like
PATINAS = {'none': 'unaffected', 'exposed': 'exposed', 'weathered': 'weathered', 'oxidized': 'oxidized',
           'waxed': 'unaffected', 'waxed_exposed': 'exposed', 'waxed_weathered': 'weathered',
           'waxed_oxidized': 'oxidized'}


def machine_stages():
    """Every look a machine tier has (stage_prefix and material): copper, iron and steel weather, titanium tints and
    aluminium does neither."""
    return [stage_prefix(m, s) + m for m in MACHINE_TIERS for s in (STAGES if m != 'aluminium' else STAGES[:1])]


def machine_shade(c, brass, stone=False):
    """What a pixel of Create's machine is: 'frame' (its andesite, or a brass machine's brass), 'panel' (the spruce,
    or dark wood, set in it), or None for what stays as it is: black, glass, iron and stone. With stone, its grey
    stone and iron are frame too."""
    r, g, b, a = c
    if a == 0:
        return None
    if brass:
        h, s, _ = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if r >= g >= b and s > .3 and luma(c) > 90 and .06 < h < .17:
            return 'frame'
        return 'panel' if r - b >= 18 and r >= g >= b and luma(c) <= 95 else None
    if r - b >= 22 and r >= g >= b and max(r, g, b) > 40:
        return 'panel'
    return 'frame' if (0 if stone else 2) <= max(r, g, b) - min(r, g, b) <= 16 and 45 <= luma(c) <= 200 else None


def casing_shades(stage):
    """The colours of a tier's casing (casing_texture), darkest first: its frame's, then its panel's, without rust,
    which machine_texture lays on where it lies on each machine. Copper's are the hand-drawn casing's shades
    (art_kinetic.machine_shades)."""
    import art_kinetic
    if stage in art_kinetic.LOOKS:
        return art_kinetic.machine_shades(stage)
    img = casing_texture(stage, 600 + TEXTURE_STAGES.index(stage), rust=False)
    frame, panel = [], []
    for y in range(16):
        for x in range(16):
            (frame if x < 2 or x > 13 or y < 2 or y > 13 else panel).append(img.getpixel((x, y))[:3])
    return sorted(frame, key=luma), sorted(panel, key=luma)


def machine_texture(name, stage):
    """Create's machine texture `name` in a tier's casing: its frame and panel take the colours of the casing's, so
    its colours are those of the casing beside it, and rusting iron and steel rust over them in patches
    (rust_patches)."""
    brass, regions = name in BRASS_MACHINE_TEXTURES, MACHINE_TEXTURE_REGIONS.get(name)
    img = recoloured(name, dict(zip(('frame', 'panel'), casing_shades(stage))), brass, regions)
    rows = create_texture(name)
    return rust_patches(img, stage, 9000 + sum(map(ord, name)) + TEXTURE_STAGES.index(stage),
                        lambda x, y: machine_shade(rows[y][x], brass) is not None
                        and (regions is None or any(x0 <= x < x1 and y0 <= y < y1 for x0, y0, x1, y1 in regions)))


def recoloured(name, shades, brass=False, regions=None, stone=False):
    """Create's texture `name` with each frame and panel pixel (machine_shade) taking the colour at the same place
    along `shades` of its kind, by its brightness among the texture's own, so the drawing and its contrast stay
    Create's. Only the pixels inside `regions`, where given, change."""
    rows = create_texture(name)
    kinds = {(x, y): machine_shade(px, brass, stone) for y, row in enumerate(rows) for x, px in enumerate(row)
             if regions is None or any(x0 <= x < x1 and y0 <= y < y1 for x0, y0, x1, y1 in regions)}
    span = {}
    for kind in shades:
        values = [luma(rows[y][x]) for (x, y), k in kinds.items() if k == kind]
        span[kind] = (min(values + [60]), max(values + [170]))
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, px in enumerate(row):
            kind = kinds.get((x, y))
            if kind:
                lo, hi = span[kind]
                colours = shades[kind]
                i = int((luma(px) - lo) / (hi - lo) * (len(colours) - 1) + .5)
                px = colours[max(0, min(len(colours) - 1, i))] + (px[3],)
            img.putpixel((x, y), px)
    return img


def machine_textures(look):
    """Where a tier's machine models find each of their textures (MACHINE_MODELS)."""
    own = {'casing': f'esoterra_core:block/{look}_casing', 'gearbox': f'esoterra_core:block/{look}_gearbox',
           'chain_drive': f'esoterra_core:block/{look}_chain_drive'}
    return lambda name: own.get(name, f'esoterra_core:block/machine/{look}/{name}')


def gen_machine_tiers():
    """Every machine tier is Create's machine in its casing's colours: its textures recoloured, Create's models with
    them, and Create's blockstates with a model for each weathering stage (waxed ones look as they did), or for each of
    titanium's tints, kept in the same place. The item shows a fresh one. Crafted as Create's, with the tier's casing in
    place of Create's."""
    for look in machine_stages():
        for name in CREATE_MACHINE_TEXTURES:
            if not name.startswith('_') and name not in MOVER_ONLY_TEXTURES + CRAFTER_TEXTURES:
                save_png(machine_texture(name, look), asset('textures', 'block', 'machine', look, name + '.png'))
        # titanium's encased blocks join up into one wall of casing in each tint, as Create's do (ModSpriteShifts)
        if look.endswith('titanium'):
            save_png(connected_casing_texture(look, 600 + TEXTURE_STAGES.index(look)),
                     asset('textures', 'block', f'{look}_casing_connected.png'))
        texture = machine_textures(look)
        for kind, models in MACHINE_MODELS.items():
            for model, textures in models.items():
                if model != 'item':
                    write_json(asset('models', 'block', f'{look}_{kind}', model + '.json'), {
                        'parent': f'create:block/{kind}/{model}',
                        'textures': {var: texture(name) for var, name in textures.items()}})
        # the drill head with each kind of bits, its collar in the tier's colours
        for material in ('stone', 'iron', 'gold', 'diamond'):
            bits = {} if material == 'iron' else {'2': BITS[material], 'particle': BITS[material]}
            write_json(asset('models', 'block', f'{look}_mechanical_drill', bits_name(material) + '.json'), {
                'parent': 'create:block/mechanical_drill/head',
                'textures': dict({'10': texture('andesite_casing_very_short')}, **bits)})
    for kind, models in MACHINE_MODELS.items():
        for tier in MACHINE_TIERS:
            texture = machine_textures(tier)
            write_json(asset('models', 'item', f'{tier}_{kind}.json'), {
                'parent': f'create:block/{kind}/item',
                'textures': {var: texture(name) for var, name in models['item'].items()}})
            variants = {}
            for key, (model, x, y) in machine_states(kind).items():
                turn = dict(({'x': x} if x else {}), **({'y': y} if y else {}))
                if tier == 'aluminium':
                    variants[key] = dict({'model': f'esoterra_core:block/{tier}_{kind}/{model}'}, **turn)
                    continue
                for patina, stage in PATINAS.items():
                    look = stage_prefix(tier, stage) + tier
                    variants[(key + ',' if key else '') + f'patina={patina}'] = dict(
                        {'model': f'esoterra_core:block/{look}_{kind}/{model}'}, **turn)
            write_json(asset('blockstates', f'{tier}_{kind}.json'), {'variants': variants})
            pattern, keys, count = MACHINE_RECIPES[kind]
            recipe(f'{tier}_{kind}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
                                      'key': dict(keys, C=item(TIER_CASINGS[tier])),
                                      'result': item(f'esoterra_core:{tier}_{kind}', count)})


def machine_lang():
    return {f'block.esoterra_core.{tier}_{kind}': title_case(f'{tier}_{kind}') for kind in TIERED_MACHINES
            for tier in MACHINE_TIERS}


# ------------------------------------------------------------------------------------------------ wooden movers

# Create's movers in every wood, for drawbridges and gates (Taran, Part 2): its bearing, both pistons with their poles
# and head, gantry carriage and shaft, and rope pulley. Their blockstates are Create's, and their models Create's with
# each wood's textures in place of its own (tools/create_movers.json)
CREATE_MOVERS = json.load(open(os.path.join(ROOT, 'tools', 'create_movers.json')))
# models of theirs that Create's renderers draw, which no blockstate names: the bearing's top and the gantry's cogs
MOVER_PARTIALS = ('bearing/top', 'gantry_carriage/wheels')
# each wood's stripped log, stem or block of bamboo: the middle, darkest and lightest eighths of its texture
STRIPPED_LOGS = {
    'oak': ((181, 146, 87), (151, 121, 68), (193, 159, 100)),
    'spruce': ((117, 90, 54), (99, 83, 46), (132, 97, 56)),
    'birch': ((199, 177, 118), (180, 156, 101), (209, 193, 132)),
    'jungle': ((176, 130, 86), (151, 124, 69), (189, 143, 99)),
    'acacia': ((177, 92, 60), (154, 88, 55), (192, 98, 63)),
    'dark_oak': ((73, 57, 36), (60, 48, 32), (82, 63, 39)),
    'mangrove': ((122, 55, 49), (111, 45, 45), (123, 62, 48)),
    'cherry': ((217, 147, 152), (204, 132, 127), (220, 153, 159)),
    'bamboo': ((198, 178, 77), (145, 127, 59), (228, 206, 108)),
    'crimson': ((137, 57, 91), (123, 48, 78), (154, 64, 100)),
    'warped': ((59, 153, 151), (48, 136, 127), (65, 164, 162)),
}
# Create's textures that each wood's movers recolour: their andesite and stone become the wood's stripped log, which
# takes the andesite casing's place in their recipes, and their spruce its planks, while a powered gantry shaft lights
# up in the stripped log's colours. The rest is the wood's own (its shaft's axis, and its planks on a piston's head and
# poles) or stays Create's: the slime on a bearing's top, the end of a pole, the rope and the magnet
MOVER_TEXTURES = ('andesite_casing', 'gearbox', 'andesite_casing_piston', 'piston_bottom', 'piston_inner',
                  'mechanical_bearing_side', 'windmill_bearing_side', 'pinion', 'pinion_bottom', 'gantry_shaft',
                  'gantry_shaft_powered', 'gantry_shaft_flipped', 'gantry_shaft_powered_flipped', 'rope_pulley',
                  'cogwheel')
# the ones the machine tiers have no use for
MOVER_ONLY_TEXTURES = MOVER_TEXTURES[:2] + MOVER_TEXTURES[5:]
# the movers that turn, and so hold shafts as friction points: not a piston's poles and head
MOVER_FRICTION_POINTS = ('mechanical_bearing', 'mechanical_piston', 'sticky_mechanical_piston', 'gantry_carriage',
                         'gantry_shaft', 'rope_pulley')


def movers(*blocks):
    """Every wood's movers of these kinds (all of them when none are named), as block ids."""
    return [f'esoterra_core:{wood}_{block}' for block in CREATE_MOVERS['blockstates'] if not blocks or block in blocks
            for wood in WOODS]


def wood_shades(palette, deep):
    """32 colours of a wood, from deep in its shadow up through its dark, base and light."""
    shadow = mix(palette[1], (0, 0, 0), deep)
    return [mix(shadow, palette[1], t * 4) if t < .25 else ramp(palette, (t - .25) / .75)
            for t in (i / 31 for i in range(32))]


def mover_texture(name, wood):
    """Create's mover texture `name` in a wood (MOVER_TEXTURES)."""
    log, planks = wood_shades(STRIPPED_LOGS[wood], .35), wood_shades(PALETTES[wood], .45)
    lit = name.startswith('gantry_shaft_powered')
    return recoloured(name, {'frame': log, 'panel': log if lit else planks}, stone=True)


def mover_textures(wood):
    """What stands in for each of Create's textures in a wood's movers."""
    own = {f'create:block/{name}': f'esoterra_core:block/machine/{wood}/{name}' for name in MOVER_TEXTURES}
    own.update({'create:block/axis': f'esoterra_core:block/{wood}_axis',
                'create:block/axis_top': f'esoterra_core:block/{wood}_axis_top',
                'block/piston_side': f'minecraft:block/{wood}_planks',
                'block/piston_top': f'minecraft:block/{wood}_planks'})
    return lambda texture: own.get(texture, texture)


def create_model_textures(path):
    """The textures one of Create's mover models ends up with, its parents' included ('#' ones name another)."""
    model = CREATE_MOVERS['models'].get(path, {})
    parent = model.get('parent', '')
    inherited = create_model_textures(parent.removeprefix('create:block/')) if parent.startswith('create:') else {}
    return dict(inherited, **model.get('textures', {}))


def gen_wooden_movers():
    """Each wood's movers: Create's textures recoloured, Create's models and blockstates with them, and Create's
    recipes with that wood's parts. A piston's head drops the pole it is made of, as Create's does."""
    def own(model):
        return model.removeprefix('create:block/')
    paths = set(MOVER_PARTIALS) | {own(item['parent']) for item in CREATE_MOVERS['items'].values()}
    for variants in CREATE_MOVERS['blockstates'].values():
        paths |= {own(v['model']) for v in variants.values()}
    for wood in WOODS:
        for name in MOVER_TEXTURES:
            save_png(mover_texture(name, wood), asset('textures', 'block', 'machine', wood, name + '.png'))
        texture = mover_textures(wood)
        for path in sorted(paths):
            textures = {var: texture(t) for var, t in create_model_textures(path).items() if texture(t) != t}
            write_json(asset('models', 'block', f'{wood}_{path}.json'),
                       {'parent': f'create:block/{path}', 'textures': textures})
        for block, variants in CREATE_MOVERS['blockstates'].items():
            name = f'{wood}_{block}'
            write_json(asset('blockstates', name + '.json'), {'variants': {
                key: dict(v, model=f'esoterra_core:block/{wood}_{own(v["model"])}') for key, v in variants.items()}})
            loot = loot_self(name)
            if block == 'mechanical_piston_head':
                loot['pools'][0]['entries'][0]['name'] = f'esoterra_core:{wood}_piston_extension_pole'
            write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot)
        for block, model in CREATE_MOVERS['items'].items():
            write_json(asset('models', 'item', f'{wood}_{block}.json'), dict(
                {'parent': f'esoterra_core:block/{wood}_{own(model["parent"])}'},
                **({'textures': {var: texture(t) for var, t in model['textures'].items()}} if 'textures' in model
                   else {})))
        mover_recipes(wood)


def mover_recipes(wood):
    """Create's recipes in a wood (Taran): its stripped log in place of the andesite casing, its slab for slabs and for
    the rope pulley's iron sheet, its shaft for the bearing's shaft and its gearbox for the gantry carriage's cog (wood
    has no cogs, as with its gearshift), and its planks around a stick (poles) or redstone (gantry shafts) where Create
    puts andesite alloy between planks. Sticky pistons are its pistons with a slimeball, as Create's are."""
    slab, planks = item(f'minecraft:{wood}_slab'), item(f'minecraft:{wood}_planks')

    def shaped(block, pattern, keys, count=1):
        recipe(f'{wood}_{block}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
                                   'key': keys, 'result': item(f'esoterra_core:{wood}_{block}', count)})
    column = ['B', 'C', 'I']
    shaped('mechanical_bearing', column, {'B': slab, 'C': stripped_wood(wood), 'I': item(f'esoterra_core:{wood}_shaft')})
    shaped('mechanical_piston', column,
           {'B': slab, 'C': stripped_wood(wood), 'I': item(f'esoterra_core:{wood}_piston_extension_pole')})
    shaped('sticky_mechanical_piston', ['S', 'P'],
           {'S': {'tag': 'forge:slimeballs'}, 'P': item(f'esoterra_core:{wood}_mechanical_piston')})
    shaped('piston_extension_pole', ['P', 'S', 'P'], {'P': planks, 'S': {'tag': 'forge:rods/wooden'}}, 8)
    shaped('gantry_carriage', column, {'B': slab, 'C': stripped_wood(wood), 'I': item(f'esoterra_core:{wood}_gearbox')})
    shaped('gantry_shaft', ['P', 'R', 'P'], {'P': planks, 'R': {'tag': 'forge:dusts/redstone'}}, 8)
    shaped('rope_pulley', column, {'B': stripped_wood(wood), 'C': {'tag': 'minecraft:wool'}, 'I': slab})


def mover_lang():
    lang = {f'block.esoterra_core.{wood}_{block}': title_case(f'{wood}_{block}')
            for block in CREATE_MOVERS['blockstates'] for wood in WOODS}
    lang.update({f'block.esoterra_core.{wood}_sticky_mechanical_piston': 'Sticky ' + title_case(f'{wood}_mechanical_piston')
                 for wood in WOODS})
    return lang


# ------------------------------------------------------------------------------------------------ titanium



def black_sand_texture(seed):
    """Black sand: vanilla's sand in the dark grey of iron ore sand, its grains a little more marked, with now and then
    a glint of magnetite and the odd red grain of rutile, each half the sand's colour (0.52.2: Taran marked the old
    one, near-black and strewn with bright grains)."""
    import gen_colours
    img = gen_colours.restyle(gen_colours.texture('minecraft:block/sand'), (0x3E, 0x3C, 0x40), contrast=1.3)
    rnd = random.Random(seed)
    px = img.load()
    for y in range(16):
        for x in range(16):
            roll = rnd.random()
            glint = (0x8A, 0x8C, 0x96) if roll < 0.03 else (0x6E, 0x30, 0x1E) if roll < 0.045 else None
            if glint:
                px[x, y] = mix(px[x, y][:3], glint, 0.5) + (255,)
    return img


def titanium_pickaxe_blocks():
    return ['esoterra_core:titanium_block', 'esoterra_core:titanium_pressurizer', 'esoterra_core:titanium_pressurizer_vessel'] \
        + tinted_titanium_blocks() + titanium_plating_blocks()


def gen_titanium():
    """Stage 5: titanium's own items and blocks, and the black sand its ore comes out of."""
    for shape in ('ingot', 'nugget', 'sheet'):
        save_png(create_item_texture(shape, TITANIUM_SHADES), asset('textures', 'item', f'titanium_{shape}.png'))
    # rutile: red-black crystals, glinting; salt: a heap of clear grains; the sponge: grey and full of holes; burnt
    # titanium: the whitest powder there is
    import gen_ingredient_items
    save_png(gen_ingredient_items.texture('rutile'), asset('textures', 'item', 'rutile.png'))
    import gen_chem_items
    save_png(gen_chem_items.texture('salt'), asset('textures', 'item', 'salt.png'))
    save_png(gen_ingredient_items.texture('titanium_sponge'), asset('textures', 'item', 'titanium_sponge.png'))
    save_png(gen_chem_items.texture('titanium_dioxide'), asset('textures', 'item', 'titanium_dioxide.png'))
    for name in ('titanium_ingot', 'titanium_nugget', 'titanium_sheet', 'rutile', 'salt', 'titanium_sponge',
                 'titanium_dioxide'):
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})

    save_png(metal_block_texture('titanium'), asset('textures', 'block', 'titanium_block.png'))
    save_png(black_sand_texture(1289), asset('textures', 'block', 'black_sand.png'))
    for name in ('titanium_block', 'black_sand'):
        write_json(asset('models', 'block', name + '.json'),
                   {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{name}'})
        write_json(asset('blockstates', name + '.json'), {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    for kind in ('blocks', 'items'):
        write_json(data('forge', 'tags', kind, 'storage_blocks', 'titanium.json'), tag(['esoterra_core:titanium_block']))
    recipe('titanium_block', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['III', 'III', 'III'],
        'key': {'I': {'tag': 'forge:ingots/titanium'}}, 'result': item('esoterra_core:titanium_block')})
    recipe('titanium_ingot_from_block', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item('esoterra_core:titanium_block')],
        'result': item('esoterra_core:titanium_ingot', 9)})

    # mined ilmenite crushed fine is black sand (gen_ores.py), and Power Grid's electromagnet pulls its iron out, leaving
    # rutile. Basalt crushed or milled was black sand too until Taran's ask of 2026-11-30: titanium has to be mined
    recipe('magnetization/black_sand', {
        'type': 'powergrid:magnetization', 'ingredients': [item('esoterra_core:black_sand')],
        'results': [item('esoterra_core:rutile'), item('minecraft:iron_nugget', 2),
                    {'item': 'minecraft:iron_nugget', 'count': 2, 'chance': 0.5}]})
    # burnt titanium is titanium dioxide, which is what rutile is, and the whitest pigment there is
    write_json(data('esoterra_core', 'tags', 'items', 'rutile.json'), tag(['esoterra_core:rutile', 'esoterra_core:titanium_dioxide']))
    recipe('white_dye_from_titanium_dioxide', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'white_dye',
        'ingredients': [item('esoterra_core:titanium_dioxide')], 'result': item('minecraft:white_dye', 2)})


def titanium_plating_texture(look, seed):
    """Titanium plating: four polished plates, brushed alternately across and down so that each catches the light its
    own way, with a domed rivet where the corners of four meet. A tinted one has the next temper colour creeping in from each
    plate's edges, where the Furnace's heat reached first."""
    palette = PALETTES[look]
    _, dark, light, speck = palette
    rnd = random.Random(seed)
    streaks = [[rnd.uniform(-0.08, 0.08) for _ in range(8)] for _ in range(4)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            px, py = x % 8, y % 8
            plate = (y // 8) * 2 + x // 8
            # polished, a sheen runs across each plate
            gleam = 0.28 * math.exp(-((px + py - 6) / 1.8) ** 2)
            col = ramp(palette, 0.55 + streaks[plate][py if plate in (0, 3) else px] + rnd.uniform(-0.04, 0.04) + gleam)
            edge = min(px, py, 7 - px, 7 - py)
            if speck and rnd.random() < (0.5, 0.22, 0.06, 0.0)[edge]:
                col = mix(col, speck, 0.55)
            if px in (0, 7) and py in (0, 7):
                # the rivet over the corners, lit on its upper left: the corner pixels of the four plates round it
                col = ramp(palette, {(7, 7): 0.95, (0, 0): 0.15}.get((px, py), 0.6))
            elif px == 0 or py == 0:
                col = mix(col, light, 0.4)
            elif px == 7 or py == 7:
                col = mix(col, dark, 0.6)
            img.putpixel((x, y), col + (255,))
    return img


def titanium_plating_blocks():
    return [f'esoterra_core:{prefix}titanium_plating' for prefix in TINT_PREFIXES.values()]


def gen_titanium_plating():
    """Titanium plating for building with, plain and in each temper colour. Each fires in a Furnace to any deeper
    colour: gold at Hot, purple at Searing, blue at Blazing; the Furnace does the deepest its heat reaches."""
    tints = list(TINT_PREFIXES.values())
    for n, prefix in enumerate(tints):
        name = f'{prefix}titanium_plating'
        save_png(titanium_plating_texture(prefix + 'titanium', 1311 + n), asset('textures', 'block', name + '.png'))
        write_json(asset('models', 'block', name + '.json'),
                   {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'esoterra_core:block/{name}'}})
        write_json(asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{name}'})
        write_json(asset('blockstates', name + '.json'), {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), loot_self(name))
    recipe('titanium_plating', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['SS', 'SS'],
        'key': {'S': {'tag': 'forge:plates/titanium'}}, 'result': item('esoterra_core:titanium_plating', 4)})
    heats = [None, 'hot', 'searing', 'blazing']
    for i, prefix in enumerate(tints):
        for j in range(i + 1, len(tints)):
            path = f'{tints[j]}titanium_plating' + (f'_from_{prefix[:-1]}' if prefix else '')
            firing(path, item(f'esoterra_core:{prefix}titanium_plating'), f'esoterra_core:{tints[j]}titanium_plating',
                   heats[j], 200)


def titanium_plating_lang():
    summary = ('Titanium sheets riveted over a block, for building with. Fired, it takes on titanium\'s '
               '_temper colours_ for good: _gold_ at _Hot_, _purple_ at _Searing_, _blue_ at _Blazing_, never going '
               'back to a lighter one. _Hydrochloric acid_ strips the colour off.')
    lang = {}
    for prefix in TINT_PREFIXES.values():
        key = f'block.esoterra_core.{prefix}titanium_plating'
        lang[key] = tinted_title(prefix + 'titanium') + ' Plating'
        lang[key + '.tooltip.summary'] = summary
    return lang


def titanium_block_lang():
    """The block of titanium in each temper colour (0.68.0): Gold-Tinted Titanium and so on, named as vanilla names
    copper's stages, with plating's summary of how it gets there."""
    summary = ('Never weathers in the rain. Set beside _heat_, or fired, it takes on titanium\'s '
               '_temper colours_ for good: _gold_ at _Hot_, _purple_ at _Searing_, _blue_ at _Blazing_. _Hydrochloric '
               'acid_ strips the colour off.')
    lang = {}
    for prefix in TINT_PREFIXES.values():
        key = f'block.esoterra_core.{prefix}titanium_block'
        if prefix:
            lang[key] = tinted_title(prefix + 'titanium')
        lang[key + '.tooltip.summary'] = summary
    return lang


def titanium_lang():
    return {
        'item.esoterra_core.titanium_ingot': 'Titanium Ingot',
        'item.esoterra_core.titanium_ingot.tooltip.summary': (
            'Light, strong and slow to give up its heat. Its supports turn up to _2048 RPM_ with _no drag_, and its '
            'shafts and cogs take _any load_, but its supports need _twice the cooling_ aluminium\'s do, and _burn_ '
            'past _1000 °C_.'),
        'item.esoterra_core.titanium_nugget': 'Titanium Nugget',
        'item.esoterra_core.titanium_sheet': 'Titanium Sheet',
        'block.esoterra_core.titanium_casing': 'Titanium Casing',
        'block.esoterra_core.titanium_casing.tooltip.summary': (
            'Crafted from a _titanium sheet_, a stripped log and _polyethylene_, since every titanium support '
            'needs polyethylene. Titanium gearboxes, clutches, gearshifts and chain drives are built on it.'),
        'block.esoterra_core.titanium_block': 'Block of Titanium',
        'block.esoterra_core.black_sand': 'Black Sand',
        'block.esoterra_core.black_sand.tooltip.summary': (
            '_Ilmenite_ crushed fine: dark grains of iron ore with _rutile_ among them. Power Grid\'s _electromagnet_ '
            'pulls the iron out and leaves the rutile.'),
        'item.esoterra_core.rutile': 'Rutile',
        'item.esoterra_core.rutile.tooltip.summary': (
            "Titanium's ore, red-black crystals of _titanium dioxide_. Pressed with _coal coke_ and _pitch_ into "
            '_briquettes_, which _chlorine_ run over in a _Steel Furnace_ at _Blazing_ heat turns into _titanium '
            'tetrachloride_.'),
        'item.esoterra_core.salt': 'Salt',
        'item.esoterra_core.salt.tooltip.summary': (
            'Boiled out of _salt water_ in a _heated basin_ with nothing working it. Melted in a _crucible_, an '
            '_Electrolyser_ splits it into _sodium_ and _chlorine_.'),
        'item.esoterra_core.titanium_sponge': 'Titanium Sponge',
        'item.esoterra_core.titanium_sponge.tooltip.summary': (
            'Titanium as sodium leaves it, porous and full of salt. An _Arc Furnace_ melts it down into _ingots_.'),
        'item.esoterra_core.titanium_dioxide': 'Titanium Dioxide',
        'item.esoterra_core.titanium_dioxide.tooltip.summary': (
            'The white powder burnt titanium crumbles into. It does for _rutile_ again, and makes _white dye_.'),
        'esoterra_core.goggles.temperature.burns': 'Temperature: %s °C (burns at %s °C)',
        'esoterra_core.goggles.tint.exposed': 'Tinted gold by heat',
        'esoterra_core.goggles.tint.weathered': 'Tinted purple by heat',
        'esoterra_core.goggles.tint.oxidized': 'Tinted blue by heat',
        'esoterra_core.tint.exposed': 'Gold-tinted',
        'esoterra_core.tint.weathered': 'Purple-tinted',
        'esoterra_core.tint.oxidized': 'Blue-tinted',
    }


# ------------------------------------------------------------------------------------------------ titanium's chain

def gen_titanium_chain():
    """Stage 5's chain: salt boiled from salt water, melted and split into sodium and chlorine; rutile pressed into
    briquettes with coke, which chlorine turns into titanium tetrachloride in a Steel Furnace; sodium stirred into it in
    a vat, leaving titanium sponge and salt; and the Arc Furnace, which melts the sponge into ingots."""
    import gen_ingredient_items
    save_png(gen_ingredient_items.texture('rutile_briquette'), asset('textures', 'item', 'rutile_briquette.png'))
    write_json(asset('models', 'item', 'rutile_briquette.json'),
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/rutile_briquette'}})

    # salt water boiled down in a heated basin nothing works leaves its salt, and the bitter liquor the salt crystallised
    # out of, rich in magnesium (0.122.0); a basin whose bittern has nowhere to go goes on boiling salt and lets it run
    # off (BoilingRecipe.dry)
    recipe('boiling/salt', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [{'fluid': 'esoterra_core:salt_water', 'amount': 500}],
        'results': [item('esoterra_core:salt'), {'fluid': 'esoterra_core:bittern', 'amount': 25}]})
    # the crucible melts salt, Hot
    recipe('melting/salt', {'type': 'esoterra_core:melting', 'ingredient': item('esoterra_core:salt'),
                            'result': {'fluid': 'esoterra_core:molten_salt', 'amount': 100}})
    # molten salt split by a current: sodium at the cathode, chlorine at the anode
    recipe('electrolysis/molten_salt', {
        'type': 'esoterra_core:electrolysis', 'charge': 100,
        'ingredients': [{'fluid': 'esoterra_core:molten_salt', 'amount': 100}],
        'results': [{'fluid': 'esoterra_core:molten_sodium', 'amount': 50}, {'fluid': 'esoterra_core:chlorine', 'amount': 50}]})
    # rutile and coke bound with pitch by a press, as the Carbon Electrode's coke is
    recipe('compacting/rutile_briquette', {
        'type': 'create:compacting',
        'ingredients': [{'tag': 'esoterra_core:rutile'}, {'tag': 'esoterra_core:coke'}, {'fluid': 'esoterra_core:pitch', 'amount': 50}],
        'results': [item('esoterra_core:rutile_briquette')]})
    # chlorine over a briquette at Blazing: the coke takes the rutile's oxygen and the chlorine its titanium; one
    # briquette for each batch
    recipe('steel_furnace/titanium_tetrachloride', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'blazing', 'processingTime': 100, 'catalyst_lasts': 200,
        'ingredients': [item('esoterra_core:rutile_briquette'), {'fluid': 'esoterra_core:chlorine', 'amount': 200}],
        'results': [{'fluid': 'esoterra_core:titanium_tetrachloride', 'amount': 100}]})
    # the Kroll process: sodium takes the chlorine back as salt, leaving titanium as a sponge; the salt goes round again
    recipe('vat_mixing/titanium_sponge', {
        'type': 'esoterra_core:vat_mixing',
        'ingredients': [{'fluid': 'esoterra_core:titanium_tetrachloride', 'amount': 100},
                        {'fluid': 'esoterra_core:molten_sodium', 'amount': 200}],
        'results': [item('esoterra_core:titanium_sponge'), item('esoterra_core:salt', 4)]})
    # the sponge melted down in the water-cooled hearth, and frozen into an ingot
    recipe('arc_furnace/titanium_ingot', {
        'type': 'esoterra_core:arc_furnace', 'energy': 16000,
        'ingredients': [item('esoterra_core:titanium_sponge')], 'results': [item('esoterra_core:titanium_ingot')]})


def gen_titanium_ponder():
    """Titanium's heat: a creative motor turning a titanium gearbox through titanium shafts, oak planks two blocks in
    front of the gearbox (north, toward the camera) for its burning to light, a water cooler on the gearbox, and a row
    of titanium plating in each colour along the back. (The Arc Furnace's, a multiblock since 0.49.0, is
    gen_arc_furnace.py's.)"""
    b = {}
    plate(b, 5, 'create')
    b[(0, 1, 2)] = ('create:creative_motor', {'facing': 'east'})
    for x in (1, 3, 4):
        b[(x, 1, 2)] = ('esoterra_core:titanium_shaft', {'axis': 'x'})
    b[(2, 1, 2)] = ('esoterra_core:titanium_gearbox', {'axis': 'y'})
    b[(2, 2, 2)] = ('esoterra_core:water_cooler', {'facing': 'down'})
    b[(2, 1, 0)] = ('minecraft:oak_planks', {})
    for x, prefix in enumerate(TINT_PREFIXES.values(), 1):
        b[(x, 1, 4)] = (f'esoterra_core:{prefix}titanium_plating', {})
    save_structure('titanium/heat', (5, 3, 5), b)


def titanium_chain_lang():
    return {
        'item.esoterra_core.rutile_briquette': 'Rutile Briquette',
        'item.esoterra_core.rutile_briquette.tooltip.summary': (
            '_Rutile_ and _coal coke_ bound with _pitch_ by a press. _Chlorine_ run over it in a _Steel Furnace_ at '
            '_Blazing_ heat comes off as _titanium tetrachloride_, the coke taking the rutile\'s oxygen; one wears away '
            'for each batch.'),
        'esoterra_core.goggles.arc_furnace.reading': '%s V, %s A, %s W',
        'esoterra_core.goggles.arc_furnace.melting': 'Melting %s × %s: %s%%',
        'esoterra_core.goggles.arc_furnace.made': 'Made: %s × %s',
        'esoterra_core.goggles.arc_furnace.no_current': 'No current',
        'esoterra_core.goggles.arc_furnace.too_weak': 'Too weak an arc to melt anything: it takes %s W',
        'esoterra_core.jei.arc_furnace': 'Arc Furnace',
        'esoterra_core.jei.arc_furnace.energy': '%s kJ: %ss at %s kW',
        'esoterra_core.jei.arc_furnace.energy.note': 'Each takes that much energy, so the more power through the arc, the faster it melts',
        'esoterra_core.jei.arc_furnace.weak': 'Under %s W the arc only warms the hearth',
        'esoterra_core.jei.boiling': 'Boiling',
        'esoterra_core.jei.boiling.basin': 'In a basin over a fed Blaze Burner or a Searing Beehive Oven, with no mixer or press over it',
    }


# ------------------------------------------------------------------------------------------------ structural formulas

# Taran's list (0.25.0): compounds show their structural formula on their tooltip, every atom coloured by its element:
# this mod's chemicals and their buckets, and Create's and Minecraft's compounds. Ionic solids show their ions, polymers
# their repeat unit. Each drawing is laid out here in bond lengths, x east and y down, and written to
# formulas/<name>.json; the client draws it (FormulaTooltipRenderer) and a GameTest checks its atoms and charges against
# the formula written under it.

class Formula:
    """A drawing: atoms placed in bond lengths, the bonds between them, brackets round groups, and loose signs."""

    def __init__(self, formula, items=(), fluids=()):
        self.formula = formula
        self.items = list(items)
        self.fluids = list(fluids)
        self.atoms = []
        self.bonds = []
        self.brackets = []
        self.signs = []

    def atom(self, label, x, y, charge=None, h=0, hide=False, end=False, count=None, share=None):
        """
        An atom or group written as `label` at (x, y), centred on its first element (its last if `end`). A skeletal
        carbon is hidden and its `h` hydrogens go unwritten; `count` is written before it, and `share` is the part of it
        the drawing holds, half for an oxygen it shares with the next silicon on.
        """
        a = {'l': label, 'x': round(x, 3), 'y': round(y, 3)}
        if charge:
            a['q'] = charge
        if h:
            a['h'] = h
        if hide:
            a['hide'] = True
        if end:
            a['a'] = 'end'
        if count:
            a['n'] = count
        if share is not None:
            a['w'] = share
        self.atoms.append(a)
        return len(self.atoms) - 1

    def point(self, x, y):
        """Where a bond runs on out of the drawing, to the next unit of a chain or a network."""
        return self.atom('', x, y)

    def pos(self, i):
        return self.atoms[i]['x'], self.atoms[i]['y']

    def off(self, i, angle, r=1.0):
        """The point r bond lengths from atom i, at an angle in degrees counter-clockwise from east."""
        x, y = self.pos(i)
        return x + r * math.cos(math.radians(angle)), y - r * math.sin(math.radians(angle))

    def bond(self, a, b, order=1, toward=None):
        """
        A bond: order 0 is a faint line between neighbouring ions. A double bond is two lines either side of the
        bond's line, or the bond's line and a shorter one on the side toward a ring's centre.
        """
        bond = [a, b, order]
        if toward is not None:
            (ax, ay), (bx, by) = self.pos(a), self.pos(b)
            nx, ny = -(by - ay), bx - ax
            mx, my = (ax + bx) / 2, (ay + by) / 2
            bond.append(1 if (toward[0] - mx) * nx + (toward[1] - my) * ny > 0 else -1)
        self.bonds.append(bond)

    def branch(self, i, label, angle, r=1.0, order=1, **kw):
        """An atom placed at an angle from atom i and bonded to it."""
        x, y = self.off(i, angle, r)
        j = self.atom(label, x, y, **kw)
        self.bond(i, j, order)
        return j

    def stub(self, i, angle, r=0.8):
        """A bond from atom i running on out of the drawing."""
        x, y = self.off(i, angle, r)
        self.bond(i, self.point(x, y))

    def bracket(self, atoms=None, sub=None, sup=None, count=None, x0=None, x1=None):
        """
        Brackets round some atoms (all of them by default), as high as they reach: a polymer's crossing its bonds out
        at x0 and x1 with an n under, an ion's with its charge over, and a count before for several of them.
        """
        if atoms is None:
            atoms = [i for i, a in enumerate(self.atoms) if a['l']]
        b = {'atoms': atoms}
        if sub:
            b['sub'] = sub
        if sup:
            b['sup'] = sup
        if count:
            b['n'] = count
        if x0 is not None:
            b['x0'] = round(x0, 3)
        if x1 is not None:
            b['x1'] = round(x1, 3)
        self.brackets.append(b)

    def sign(self, text, x, y):
        self.signs.append({'s': text, 'x': round(x, 3), 'y': round(y, 3)})

    def json(self):
        out = {'formula': self.formula}
        if self.items:
            out['items'] = self.items
        if self.fluids:
            out['fluids'] = self.fluids
        out['atoms'] = self.atoms
        for key in ('bonds', 'brackets', 'signs'):
            if getattr(self, key):
                out[key] = getattr(self, key)
        return out


def water_molecule(f, x, y):
    """Water with its oxygen at (x, y) and its hydrogens below, 104.5 degrees apart."""
    o = f.atom('O', x, y)
    for angle in (270 - 52.25, 270 + 52.25):
        f.branch(o, 'H', angle)


def methane_molecule(f, x, y):
    """Methane written out in full, its carbon at (x, y) and a hydrogen each way."""
    c = f.atom('C', x, y)
    for angle in (0, 90, 180, 270):
        f.branch(c, 'H', angle)
    return c


def alkane_chain(f, carbons, x, y):
    """A straight-chain alkane `carbons` long, skeletal: a zigzag from (x, y) east, each corner a carbon."""
    chain = [f.atom('C', x + i * math.cos(math.radians(30)), y - (0.5 if i % 2 else 0), h=3 if i in (0, carbons - 1)
                    else 2, hide=True) for i in range(carbons)]
    for a, b in zip(chain, chain[1:]):
        f.bond(a, b)
    return chain


def methanol_molecule(f, x, y):
    """Methanol written out in full, its carbon at (x, y) and its OH east."""
    c = f.atom('C', x, y)
    for angle in (90, 180, 270):
        f.branch(c, 'H', angle)
    f.branch(f.branch(c, 'O', 0, 1.1), 'H', 0)


def ethanol_molecule(f, x, y):
    """Ethanol written out in full, its carbons from (x, y) east."""
    c1 = f.atom('C', x, y)
    for angle in (90, 180, 270):
        f.branch(c1, 'H', angle)
    c2 = f.branch(c1, 'C', 0, 1.2)
    for angle in (90, 270):
        f.branch(c2, 'H', angle)
    f.branch(f.branch(c2, 'O', 0, 1.1), 'H', 0)


def benzene_ring(f, cx, cy, substituted=()):
    """A benzene ring round (cx, cy), skeletal, its corners from the top clockwise; those in `substituted` bear
    something else in place of their hydrogen. Gives the corners."""
    ring = [f.atom('C', cx + math.cos(math.radians(a)), cy - math.sin(math.radians(a)), h=0 if i in substituted else 1,
                   hide=True) for i, a in enumerate((90, 30, -30, -90, -150, 150))]
    for i in range(6):
        f.bond(ring[i], ring[(i + 1) % 6], *((2, (cx, cy)) if i % 2 else (1,)))
    return ring


def naphthalene_rings(f, cx, cy, substituted=()):
    """Naphthalene: two benzene rings sharing a side, the first round (cx, cy) and the second east of it, skeletal.
    Gives its ten corners, the first ring's six from the top clockwise and then the second's other four the same way;
    those in `substituted` bear something else in place of their hydrogen."""
    r3 = math.sqrt(3)
    corners = [(cx, cy, a) for a in (90, 30, -30, -90, -150, 150)] + [(cx + r3, cy, a) for a in (90, 30, -30, -90)]
    atoms = [f.atom('C', x + math.cos(math.radians(a)), y - math.sin(math.radians(a)),
                    h=0 if i in substituted or i in (1, 2) else 1, hide=True) for i, (x, y, a) in enumerate(corners)]
    a, b = atoms[:6], atoms[6:]
    east = (cx + r3, cy)
    # one way of drawing its double bonds: each carbon has one
    for i, j, order, toward in ((0, 1, 1, None), (1, 2, 2, (cx, cy)), (2, 3, 1, None), (3, 4, 2, (cx, cy)),
                                (4, 5, 1, None), (5, 0, 2, (cx, cy))):
        f.bond(a[i], a[j], order, toward)
    for p, q, order in ((a[1], b[0], 1), (b[0], b[1], 2), (b[1], b[2], 1), (b[2], b[3], 2), (b[3], a[2], 1)):
        f.bond(p, q, order, east if order == 2 else None)
    return atoms


def glycol_molecule(f, x, y):
    """Ethylene glycol written out in full, its carbons from (x, y) east."""
    c1 = f.atom('C', x, y)
    c2 = f.branch(c1, 'C', 0, 1.2)
    for c, out in ((c1, 180), (c2, 0)):
        for angle in (90, 270):
            f.branch(c, 'H', angle)
        o = f.branch(c, 'O', out, 1.1)
        f.branch(o, 'H', out)


def create_palette(stone):
    """The blocks Create cuts from a stone: its pillar, layered, cut and polished cut, bricks and small bricks."""
    ids = [stone + '_pillar', 'layered_' + stone]
    for base in ('cut_' + stone, 'polished_cut_' + stone):
        ids += [base, base + '_slab', base + '_stairs', base + '_wall']
    for bricks in ('cut_' + stone + '_brick', 'small_' + stone + '_brick'):
        ids += [bricks + 's', bricks + '_slab', bricks + '_stairs', bricks + '_wall']
    return ids


def gen_formulas():
    formulas = {}

    def formula(name, text, items=(), fluids=()):
        formulas[name] = Formula(text, items, fluids)
        return formulas[name]

    def mc(*ids):
        return ['minecraft:' + i for i in ids]

    def cr(*ids):
        return ['create:' + i for i in ids]

    def mr(*ids):
        return ['esoterra_core:' + i for i in ids]

    # water, as liquid, ice and snow, and the mod's steam, warm water and cold water
    f = formula('water', 'H2O', mc('ice', 'packed_ice', 'blue_ice', 'snow', 'snow_block', 'snowball',
                                   'powder_snow_bucket'),
                mc('water') + mr('pressurized_steam', 'warm_water', 'cold_water'))
    water_molecule(f, 0, 0)

    # hydrogen and chlorine (H2 and Cl2 until 0.118.0) are elements on their own: their tooltips draw two atoms sharing
    # a pair of electrons (gen_elements, BohrTooltipRenderer), and so do nitrogen's and oxygen's

    f = formula('hydrogen_chloride', 'HCl', fluids=mr('hydrogen_chloride'))
    f.branch(f.atom('H', 0, 0), 'Cl', 0, 1.3)

    # in water, hydrogen chloride hands its hydrogen over: hydronium and chloride ions
    f = formula('hydrochloric_acid', 'HCl in H2O', fluids=mr('hydrochloric_acid'))
    o = f.atom('O', 0, 0, charge='+')
    for angle in (90, 210, 330):
        f.branch(o, 'H', angle)
    f.atom('Cl', 2.4, 0, charge='-')

    f = formula('ethylene', 'C2H4', fluids=mr('ethylene'))
    c1 = f.atom('C', 0, 0)
    c2 = f.branch(c1, 'C', 0, 1.2, order=2)
    for angle in (150, 210):
        f.branch(c1, 'H', angle)
    for angle in (30, 330):
        f.branch(c2, 'H', angle)

    f = formula('vinyl_chloride', 'C2H3Cl', fluids=mr('vinyl_chloride'))
    c1 = f.atom('C', 0, 0)
    c2 = f.branch(c1, 'C', 0, 1.2, order=2)
    for angle in (150, 210):
        f.branch(c1, 'H', angle)
    f.branch(c2, 'H', 30)
    f.branch(c2, 'Cl', 330, 1.3)

    f = formula('ethylene_dichloride', 'C2H4Cl2', fluids=mr('ethylene_dichloride'))
    c1 = f.atom('C', 0, 0)
    c2 = f.branch(c1, 'C', 0, 1.2)
    f.branch(c1, 'Cl', 180, 1.3)
    f.branch(c2, 'Cl', 0, 1.3)
    for c in (c1, c2):
        for angle in (90, 270):
            f.branch(c, 'H', angle)

    f = formula('methanol', 'CH3OH', fluids=mr('methanol'))
    c = f.atom('C', 0, 0)
    for angle in (90, 180, 270):
        f.branch(c, 'H', angle)
    f.branch(f.branch(c, 'O', 0, 1.1), 'H', 0)

    f = formula('ethanol', 'C2H5OH', fluids=mr('ethanol'))
    c1 = f.atom('C', 0, 0)
    for angle in (90, 180, 270):
        f.branch(c1, 'H', angle)
    c2 = f.branch(c1, 'C', 0, 1.2)
    for angle in (90, 270):
        f.branch(c2, 'H', angle)
    f.branch(f.branch(c2, 'O', 0, 1.1), 'H', 0)

    f = formula('ethylene_glycol', 'C2H6O2', fluids=mr('ethylene_glycol'))
    glycol_molecule(f, 0, 0)

    f = formula('coolant', 'C2H6O2 + H2O', fluids=mr('coolant', 'hot_coolant'))
    glycol_molecule(f, 0, 0)
    f.sign('+', 4.1, 0)
    water_molecule(f, 5.6, -0.3)

    f = formula('salt_water', 'NaCl in H2O', fluids=mr('salt_water'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('Cl', 1.6, 0, charge='-')
    f.sign('+', 2.7, 0)
    water_molecule(f, 4.2, -0.3)

    f = formula('molten_salt', 'NaCl', fluids=mr('molten_salt'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('Cl', 1.6, 0, charge='-')

    # salt as a crystal: a corner of its lattice
    f = formula('salt', 'NaCl', mr('salt'))
    grid = {}
    for row in range(2):
        for col in range(3):
            na = (row + col) % 2 == 0
            grid[row, col] = f.atom('Na' if na else 'Cl', col * 1.7, row * 1.5, charge='+' if na else '-')
    for (row, col), i in grid.items():
        for nxt in ((row, col + 1), (row + 1, col)):
            if nxt in grid:
                f.bond(i, grid[nxt], 0)

    # caustic soda is sodium hydroxide
    f = formula('sodium_hydroxide', 'NaOH', fluids=mr('caustic_soda'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('OH', 1.6, 0, charge='-')

    # bauxite liquor: aluminium taken into caustic soda as aluminate ions
    f = formula('sodium_aluminate', 'NaAl(OH)4', fluids=mr('bauxite_liquor'))
    f.atom('Na', 0, 0, charge='+')
    al = f.atom('Al', 3.3, 0)
    group = [al]
    for angle, label in ((90, 'OH'), (0, 'OH'), (270, 'OH'), (180, 'HO')):
        group.append(f.branch(al, label, angle, 1.1, end=label == 'HO'))
    f.bracket(group, sup='-')

    f = formula('ferric_chloride', 'FeCl3', fluids=mr('ferric_chloride'))
    fe = f.atom('Fe', 0, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('Cl', *f.off(fe, angle, 1.7), charge='-')

    f = formula('titanium_tetrachloride', 'TiCl4', fluids=mr('titanium_tetrachloride'))
    ti = f.atom('Ti', 0, 0)
    for angle in (0, 90, 180, 270):
        f.branch(ti, 'Cl', angle, 1.3)

    f = formula('titanium_dioxide', 'TiO2', mr('titanium_dioxide', 'rutile'))
    ti = f.atom('Ti', 0, 0, charge='4+')
    for x in (-1.7, 1.8):
        f.bond(ti, f.atom('O', x, 0, charge='2-'), 0)

    f = formula('alumina', 'Al2O3', mr('alumina'))
    al = [f.atom('Al', 0.85 + 1.7 * i, 0, charge='3+') for i in range(2)]
    o = [f.atom('O', 1.7 * i, 1.4, charge='2-') for i in range(3)]
    for i, a in enumerate(al):
        f.bond(a, o[i], 0)
        f.bond(a, o[i + 1], 0)

    f = formula('aluminium_hydroxide', 'Al(OH)3', mr('aluminium_hydroxide'))
    al = f.atom('Al', 0, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('OH', *f.off(al, angle, 1.8), charge='-')

    # the silicon wafers' chemicals (0.116.0): fluorite is calcium fluoride, and with sulfuric acid hydrogen fluoride,
    # which stays a molecule in water, as a weak acid does
    f = formula('calcium_fluoride', 'CaF2', mr('fluorite'))
    ca = f.atom('Ca', 0, 0, charge='2+')
    for x in (-1.7, 1.8):
        f.bond(ca, f.atom('F', x, 0, charge='-'), 0)

    f = formula('hydrogen_fluoride', 'HF', fluids=mr('hydrofluoric_acid'))
    f.branch(f.atom('H', 0, 0), 'F', 0)

    # photoresist: novolac, Bakelite's resin before it sets (phenol rings bridged by methylene, a unit of it as
    # Bakelite's is drawn), and the diazonaphthoquinone made from naphthol that holds it back from the caustic until
    # light turns it into an acid: its ring a quinone, the oxygen on the corner by the fused side, the N2 beside it
    f = formula('photoresist', '(C7H6O)n + C10H6N2O', fluids=mr('photoresist'))
    ring = benzene_ring(f, 0, 0, substituted=(0, 1, 5))
    f.branch(ring[0], 'OH', 90)
    bridge = f.branch(ring[1], 'C', 30, h=2, hide=True)
    f.stub(bridge, -30, 0.8)
    f.stub(ring[5], 150, 0.8)
    f.bracket(sub='n', x0=-1.25, x1=2.1)
    f.sign('+', 3.05, 0)
    benzo = benzene_ring(f, 4.75, 0, substituted=(1, 2))
    qx = 4.75 + math.sqrt(3)
    quinone = [f.atom('C', qx + math.cos(math.radians(a)), -math.sin(math.radians(a)), h=h, hide=True)
               for a, h in ((90, 0), (30, 0), (-30, 1), (-90, 1))]
    f.bond(benzo[1], quinone[0])
    f.bond(quinone[0], quinone[1])
    f.bond(quinone[1], quinone[2])
    f.bond(quinone[2], quinone[3], 2, (qx, 0))
    f.bond(quinone[3], benzo[2])
    f.branch(quinone[0], 'O', 90, order=2)
    f.branch(f.branch(quinone[1], 'N', 30, order=2, charge='+'), 'N', 30, order=2, charge='-')

    # borax: sodium ions and a tetraborate ion; boric acid a boron holding three hydroxides, and fired dry, boron oxide
    f = formula('borax', 'Na2B4O7', mr('borax'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('B4O7', 2.4, 0, charge='2-')
    f.atom('Na', 4.8, 0, charge='+')

    f = formula('boric_acid', 'H3BO3', mr('boric_acid'))
    b = f.atom('B', 0, 0)
    for angle, label in ((90, 'OH'), (330, 'OH'), (210, 'HO')):
        f.branch(b, label, angle, 1.1, end=label == 'HO')

    f = formula('boron_oxide', 'B2O3', mr('boron_oxide'))
    b1 = f.atom('B', 0, 0)
    b2 = f.branch(f.branch(b1, 'O', 330), 'B', 30)
    f.branch(b1, 'O', 150, order=2)
    f.branch(b2, 'O', 30, order=2)

    # calcite, dripstone and limestone are calcium carbonate
    f = formula('calcium_carbonate', 'CaCO3',
                mc('calcite', 'dripstone_block', 'pointed_dripstone')
                + cr('limestone', *create_palette('limestone'), *create_palette('calcite')) + mr('chalk'))
    f.atom('Ca', 0, 0, charge='2+')
    c = f.atom('C', 2.8, 0.2)
    f.branch(c, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(c, 'O', angle, charge='-')

    # quartz, amethyst, flint and rose quartz are silica: each silicon holds four oxygens, each shared with the next
    f = formula('silica', 'SiO2',
                mc('quartz', 'quartz_block', 'chiseled_quartz_block', 'quartz_pillar', 'quartz_bricks', 'smooth_quartz',
                   'quartz_slab', 'quartz_stairs', 'smooth_quartz_slab', 'smooth_quartz_stairs', 'amethyst_shard',
                   'amethyst_block', 'flint')
                + cr('rose_quartz', 'polished_rose_quartz', 'rose_quartz_block', 'rose_quartz_tiles',
                     'small_rose_quartz_tiles') + mr('quartz_crucible'))
    si = f.atom('Si', 0, 0)
    for angle in (0, 90, 180, 270):
        f.stub(f.branch(si, 'O', angle, share=0.5), angle, 0.7)

    # clay is kaolinite: a sheet of silicate, aluminium ions and hydroxide
    f = formula('kaolinite', 'Al2Si2O5(OH)4', mc('clay_ball', 'clay'))
    si = [f.atom('Si', 0, 0), f.atom('Si', 2.2, 0)]
    bridge = f.atom('O', 1.1, 0)
    for s, out in zip(si, (180, 0)):
        f.bond(s, bridge)
        f.branch(s, 'O', 90, charge='-')
        for angle in (out, 270):
            f.stub(f.branch(s, 'O', angle, share=0.5), angle, 0.7)
    f.atom('Al', 5.4, -0.55, charge='3+', count='2')
    f.atom('OH', 5.4, 0.75, charge='-', count='4')

    # bone meal is hydroxyapatite: calcium, phosphate and hydroxide ions; so is bone ash, burnt bones (0.121.0)
    f = formula('hydroxyapatite', 'Ca5(PO4)3OH', mc('bone_meal') + mr('bone_ash'))
    f.atom('Ca', 0, 0, charge='2+', count='5')
    p = f.atom('P', 3.3, 0)
    group = [p, f.branch(p, 'O', 90, order=2)]
    for angle in (0, 180, 270):
        group.append(f.branch(p, 'O', angle, charge='-'))
    f.bracket(group, count='3')
    f.atom('OH', 6.0, 0, charge='-')

    # sugar is sucrose: glucose's six-membered ring joined through an oxygen to fructose's five-membered one
    f = formula('sucrose', 'C12H22O11', mc('sugar'))
    glucose = {}
    for name, angle in (('O', 30), ('C1', 330), ('C2', 270), ('C3', 210), ('C4', 150), ('C5', 90)):
        x, y = math.cos(math.radians(angle)), -math.sin(math.radians(angle))
        glucose[name] = f.atom('O', x, y) if name == 'O' else f.atom('C', x, y, h=1, hide=True)
    ring = [glucose[n] for n in ('O', 'C1', 'C2', 'C3', 'C4', 'C5')]
    for a, b in zip(ring, ring[1:] + ring[:1]):
        f.bond(a, b)
    f.branch(glucose['C2'], 'OH', 270)
    f.branch(glucose['C3'], 'HO', 210, end=True)
    f.branch(glucose['C4'], 'HO', 150, end=True)
    f.branch(glucose['C5'], 'CH2OH', 90)
    c2 = f.branch(f.branch(glucose['C1'], 'O', 0), 'C', 0, hide=True)
    r = 0.5 / math.sin(math.radians(36))
    cx, cy = f.pos(c2)[0] + r, f.pos(c2)[1]
    fructose = {}
    for name, angle in (('O', 108), ('C5', 36), ('C4', -36), ('C3', -108)):
        x, y = cx + r * math.cos(math.radians(angle)), cy - r * math.sin(math.radians(angle))
        fructose[name] = f.atom('O', x, y) if name == 'O' else f.atom('C', x, y, h=1, hide=True)
    ring = [c2] + [fructose[n] for n in ('O', 'C5', 'C4', 'C3')]
    for a, b in zip(ring, ring[1:] + ring[:1]):
        f.bond(a, b)
    f.branch(c2, 'HOH2C', 245, end=True)
    f.branch(fructose['C3'], 'OH', 270)
    f.branch(fructose['C4'], 'OH', -30)
    f.branch(fructose['C5'], 'CH2OH', 30)

    f = formula('polyethylene', '(C2H4)n', mr('polyethylene_pellets'))
    c1 = f.atom('C', 0, 0)
    c2 = f.branch(c1, 'C', 0, 1.2)
    for c in (c1, c2):
        for angle in (90, 270):
            f.branch(c, 'H', angle)
    f.stub(c1, 180, 1.0)
    f.stub(c2, 0, 1.0)
    f.bracket(sub='n', x0=-0.6, x1=1.8)

    f = formula('pvc', '(C2H3Cl)n', mr('pvc_resin', 'pvc_sheet'))
    c1 = f.atom('C', 0, 0)
    c2 = f.branch(c1, 'C', 0, 1.2)
    for angle in (90, 270):
        f.branch(c1, 'H', angle)
    f.branch(c2, 'H', 90)
    f.branch(c2, 'Cl', 270, 1.1)
    f.stub(c1, 180, 1.0)
    f.stub(c2, 0, 1.0)
    f.bracket(sub='n', x0=-0.6, x1=1.8)

    # natural rubber (0.48.0): cis-polyisoprene, its chain kinked at each double bond, the methyl standing off it;
    # latex is its milk and raw rubber its curds. Rubber cured hot with sulfur, and the tyres made of it, may be this
    # chain or polybutadiene's since 0.71.0, so they show neither
    f = formula('polyisoprene', '(C5H8)n', mr('raw_rubber'), mr('latex'))
    dx = math.cos(math.radians(30))
    chain = [f.atom('C', i * dx, -0.5 if i % 2 else 0, h=h, hide=True) for i, h in enumerate((2, 0, 1, 2))]
    for i, (a, b) in enumerate(zip(chain, chain[1:])):
        f.bond(a, b, 2 if i == 1 else 1)
    f.branch(chain[1], 'CH3', 90)
    f.stub(chain[0], 210)
    f.stub(chain[3], 330)
    f.bracket(sub='n', x0=-0.45, x1=3 * dx + 0.45)

    # synthetic rubber (0.71.0): butadiene, two double bonds either end of a zigzag of four carbons, and the chain
    # sodium links it into, the double bond moved to its middle, as isoprene's is without the methyl
    f = formula('butadiene', 'C4H6', fluids=mr('butadiene'))
    chain = [f.atom('C', i * dx, -0.5 if i % 2 else 0, h=h, hide=True) for i, h in enumerate((2, 1, 1, 2))]
    for i, (a, b) in enumerate(zip(chain, chain[1:])):
        f.bond(a, b, 1 if i == 1 else 2)
    f = formula('polybutadiene', '(C4H6)n', mr('polybutadiene'))
    chain = [f.atom('C', i * dx, -0.5 if i % 2 else 0, h=h, hide=True) for i, h in enumerate((2, 1, 1, 2))]
    for i, (a, b) in enumerate(zip(chain, chain[1:])):
        f.bond(a, b, 2 if i == 1 else 1)
    f.stub(chain[0], 210)
    f.stub(chain[3], 330)
    f.bracket(sub='n', x0=-0.45, x1=3 * dx + 0.45)

    # Bakelite: phenol rings joined by methylene bridges, a ring and a bridge to each unit
    f = formula('bakelite', '(C7H6O)n', mr('bakelite'))
    ring = [f.atom('C', math.cos(math.radians(a)), -math.sin(math.radians(a)), h=h, hide=True)
            for a, h in ((90, 0), (30, 0), (-30, 1), (-90, 1), (-150, 1), (150, 0))]
    for i in range(6):
        f.bond(ring[i], ring[(i + 1) % 6], *((2, (0, 0)) if i % 2 else (1,)))
    f.branch(ring[0], 'OH', 90)
    bridge = f.branch(ring[1], 'C', 30, h=2, hide=True)
    f.stub(bridge, -30, 0.8)
    f.stub(ring[5], 150, 0.8)
    f.bracket(sub='n', x0=-1.25, x1=2.1)

    # the glass lab's chemistry (0.31.0). Solutions are written "X in H2O" and drawn with their water, as salt water is;
    # oils that are mixtures show what matters in them
    f = formula('wood_spirit', 'CH3OH in H2O', fluids=mr('wood_spirit'))
    methanol_molecule(f, 0, 0)
    f.sign('+', 3.1, 0)
    water_molecule(f, 4.6, -0.3)

    f = formula('wash', 'C2H5OH in H2O', fluids=mr('wash'))
    ethanol_molecule(f, 0, 0)
    f.sign('+', 4.3, 0)
    water_molecule(f, 5.8, -0.3)

    f = formula('carbon_dioxide', 'CO2', fluids=mr('carbon_dioxide'))
    c = f.atom('C', 0, 0)
    for angle in (0, 180):
        f.branch(c, 'O', angle, 1.2, order=2)

    f = formula('acetone', 'C3H6O', fluids=mr('acetone'))
    c = f.atom('C', 0, 0)
    f.branch(c, 'O', 90, order=2)
    f.branch(c, 'H3C', 210, 1.2, end=True)
    f.branch(c, 'CH3', 330, 1.2)

    f = formula('vinegar', 'CH3COOH in H2O', fluids=mr('vinegar', 'hot_vinegar'))
    c = f.branch(f.atom('H3C', 0, 0, end=True), 'C', 0, 1.3)
    f.branch(c, 'O', 60, order=2)
    f.branch(c, 'OH', 300)
    f.sign('+', 3.4, 0)
    water_molecule(f, 4.9, -0.3)

    f = formula('formaldehyde', 'CH2O in H2O', fluids=mr('formaldehyde'))
    c = f.atom('C', 0, 0)
    f.branch(c, 'O', 0, 1.2, order=2)
    for angle in (150, 210):
        f.branch(c, 'H', angle)
    f.sign('+', 2.6, 0)
    water_molecule(f, 4.1, -0.3)

    f = formula('benzene', 'C6H6', fluids=mr('light_oil'))
    benzene_ring(f, 0, 0)

    f = formula('phenol', 'C6H5OH', fluids=mr('phenol'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'OH', 90)

    f = formula('sodium_phenolate', 'C6H5ONa in H2O', fluids=mr('sodium_phenolate'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'O', 90, charge='-')
    f.atom('Na', 1.6, -2.0, charge='+')
    f.sign('+', 2.6, 0)
    water_molecule(f, 4.1, -0.3)

    f = formula('carbolic_oil', 'C6H5OH + C10H8', fluids=mr('carbolic_oil', 'hot_carbolic_oil'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'OH', 90)
    f.sign('+', 2.1, 0)
    naphthalene_rings(f, 3.4, 0)

    f = formula('strained_carbolic_oil', 'C6H5OH + C11H10', fluids=mr('strained_carbolic_oil'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'OH', 90)
    f.sign('+', 2.1, 0)
    f.branch(naphthalene_rings(f, 3.4, 0, substituted=(6,))[6], 'CH3', 90)

    # creosote's neutral oil is mostly methylnaphthalenes
    f = formula('methylnaphthalene', 'C11H10', fluids=mr('creosote', 'hot_creosote'))
    f.branch(naphthalene_rings(f, 0, 0, substituted=(6,))[6], 'CH3', 90)

    # crude oil's cuts, each drawn as the molecule that stands for it (crude oil itself, heavy oil, fuel oil and bitumen
    # are mixtures of too many things to draw, as coal tar and pitch are): sour gas is methane with hydrogen sulfide,
    # fuel gas methane with hydrogen, and the liquid cuts straight-chain alkanes, longer the heavier the cut
    f = formula('sour_gas', 'CH4 + H2S', fluids=mr('sour_gas'))
    methane_molecule(f, 0, 0)
    f.sign('+', 1.9, 0)
    s = f.atom('S', 3.6, 0)
    for angle in (270 - 46, 270 + 46):
        f.branch(s, 'H', angle)

    f = formula('fuel_gas', 'CH4 + H2', fluids=mr('fuel_gas'))
    methane_molecule(f, 0, 0)
    f.sign('+', 1.9, 0)
    f.branch(f.atom('H', 3.2, 0), 'H', 0)

    # naphtha's middle is octane, as petrol's is; diesel's is cetane, the fuel diesel is rated against
    for name, carbons, fluids in (('octane', 8, mr('naphtha')), ('dodecane', 12, mr('kerosene', 'hot_kerosene')),
                                  ('cetane', 16, mr('diesel', 'hot_diesel'))):
        alkane_chain(formula(name, 'C%dH%d' % (carbons, 2 * carbons + 2), fluids=fluids), carbons, 0, 0)

    # gasoline (0.55.0), naphtha reformed over alumina, which closes its chains into rings and gives off hydrogen:
    # drawn as toluene, the commonest of the aromatics that raise its octane
    f = formula('toluene', 'C7H8', fluids=mr('gasoline'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'CH3', 90)

    # the liquid air plant (stage 4): air is nitrogen and oxygen; ammonia, urea and the nitrogen oxides made from them
    f = formula('air', 'N2 + O2', fluids=mr('air', 'hot_compressed_air', 'compressed_air', 'liquid_air', 'hot_blast'))
    f.branch(f.atom('N', 0, 0), 'N', 0, 1.2, order=3)
    f.sign('+', 2.2, 0)
    f.branch(f.atom('O', 3.4, 0), 'O', 0, 1.2, order=2)

    # a blast furnace's top gas (0.53.0): the nitrogen of its blast, and the carbon monoxide its coke burns to
    f = formula('blast_furnace_gas', 'CO + N2', fluids=mr('blast_furnace_gas'))
    f.branch(f.atom('C', 0, 0), 'O', 0, 1.2, order=3)
    f.sign('+', 2.2, 0)
    f.branch(f.atom('N', 3.4, 0), 'N', 0, 1.2, order=3)

    f = formula('ammonia', 'NH3', fluids=mr('ammonia'))
    n = f.atom('N', 0, 0)
    for angle in (90, 210, 330):
        f.branch(n, 'H', angle)

    f = formula('nitrogen_dioxide', 'NO2', fluids=mr('nitrogen_dioxide'))
    n = f.atom('N', 0, 0)
    f.branch(n, 'O', 210, order=2)
    f.branch(n, 'O', 330)

    f = formula('nitric_acid', 'HNO3 in H2O', fluids=mr('nitric_acid'))
    n = f.atom('N', 0, 0, charge='+')
    f.branch(n, 'O', 90, order=2)
    f.branch(n, 'O', 330, charge='-')
    f.branch(f.branch(n, 'O', 210), 'H', 150)
    f.sign('+', 2.2, 0)
    water_molecule(f, 3.7, -0.3)

    f = formula('urea', 'CO(NH2)2', mr('urea'))
    c = f.atom('C', 0, 0)
    f.branch(c, 'O', 90, order=2)
    f.branch(c, 'H2N', 210, 1.2, end=True)
    f.branch(c, 'NH2', 330, 1.2)

    f = formula('sodium_nitrite', 'NaNO2', mr('sodium_nitrite'))
    f.atom('Na', 0, 0, charge='+')
    n = f.atom('N', 2.2, 0.2)
    f.branch(n, 'O', 150, order=2)
    f.branch(n, 'O', 30, charge='-')

    f = formula('naphthalene', 'C10H8', mr('naphthalene'))
    naphthalene_rings(f, 0, 0)

    f = formula('sodium_carbonate', 'Na2CO3', mr('soda_ash'))
    f.atom('Na', 0, 0, charge='+', count='2')
    c = f.atom('C', 2.8, 0.2)
    f.branch(c, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(c, 'O', angle, charge='-')

    # Power Grid's parts (0.40.0): a varistor's zinc oxide, the willemite of a screen's phosphor, and trichlorosilane,
    # crude or distilled
    f = formula('zinc_oxide', 'ZnO', mr('zinc_oxide'))
    f.bond(f.atom('Zn', 0, 0, charge='2+'), f.atom('O', 1.8, 0, charge='2-'), 0)

    f = formula('willemite', 'Zn2SiO4', mr('phosphor'))
    f.atom('Zn', 0, 0, charge='2+', count='2')
    si = f.atom('Si', 3.4, 0)
    f.bracket([si] + [f.branch(si, 'O', angle, 1.1) for angle in (0, 90, 180, 270)], sup='4-')

    f = formula('trichlorosilane', 'SiHCl3', fluids=mr('crude_trichlorosilane', 'trichlorosilane'))
    si = f.atom('Si', 0, 0)
    f.branch(si, 'H', 90)
    for angle in (0, 180, 270):
        f.branch(si, 'Cl', angle, 1.3)

    f = formula('calcium_oxide', 'CaO', mr('quicklime'))
    f.bond(f.atom('Ca', 0, 0, charge='2+'), f.atom('O', 1.8, 0, charge='2-'), 0)

    f = formula('calcium_hydroxide', 'Ca(OH)2', mr('slaked_lime'))
    f.atom('Ca', 0, 0, charge='2+')
    f.atom('HO', -1.8, 0, charge='-', end=True)
    f.atom('OH', 1.8, 0, charge='-')

    # the dye works and sulfur works (stage 5): the sulfur compounds, the nitro compounds and amines made from coal
    # tar's benzene and naphthalene, the diazo salts, the reagents, and the dyes that are one molecule each. A nitro
    # group is drawn as chemists draw it, a charged nitrogen with one oxygen double-bonded and one charged
    def nitro(i, angle):
        n = f.branch(i, 'N', angle, charge='+')
        f.branch(n, 'O', angle + 60, order=2)
        f.branch(n, 'O', angle - 60, charge='-')

    def diazonium(i, angle):
        f.branch(f.branch(i, 'N', angle, charge='+'), 'N', angle, order=3)

    def sulfuric(x, y):
        s = f.atom('S', x, y)
        f.branch(s, 'O', 90, order=2)
        f.branch(s, 'O', 270, order=2)
        f.branch(s, 'OH', 0)
        f.branch(s, 'HO', 180, end=True)

    f = formula('hydrogen_sulfide', 'H2S', fluids=mr('hydrogen_sulfide'))
    s = f.atom('S', 0, 0)
    for angle in (270 - 46, 270 + 46):
        f.branch(s, 'H', angle)

    f = formula('sulfur_dioxide', 'SO2', fluids=mr('sulfur_dioxide'))
    s = f.atom('S', 0, 0)
    for angle in (210, 330):
        f.branch(s, 'O', angle, order=2)

    f = formula('sulfur_trioxide', 'SO3', fluids=mr('sulfur_trioxide'))
    s = f.atom('S', 0, 0)
    for angle in (90, 210, 330):
        f.branch(s, 'O', angle, order=2)

    f = formula('sulfuric_acid', 'H2SO4', fluids=mr('sulfuric_acid'))
    sulfuric(0, 0)

    f = formula('mixed_acid', 'HNO3 + H2SO4', fluids=mr('mixed_acid'))
    n = f.atom('N', 0, 0, charge='+')
    f.branch(n, 'O', 90, order=2)
    f.branch(n, 'O', 330, charge='-')
    f.branch(f.branch(n, 'O', 210), 'H', 150)
    f.sign('+', 2.0, 0)
    sulfuric(4.3, 0)

    # foul soda holds the hydrogen sulfide as sodium hydrosulfide
    f = formula('sodium_hydrosulfide', 'NaHS in H2O', fluids=mr('foul_soda'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('SH', 1.7, 0, charge='-')
    f.sign('+', 2.9, 0)
    water_molecule(f, 4.4, -0.3)

    f = formula('soda_ash_solution', 'Na2CO3 in H2O', fluids=mr('soda_ash_solution'))
    f.atom('Na', 0, 0, charge='+', count='2')
    c = f.atom('C', 2.8, 0.2)
    f.branch(c, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(c, 'O', angle, charge='-')
    f.sign('+', 4.3, 0)
    water_molecule(f, 5.8, -0.3)

    # foul red mud: its iron oxide turned to iron sulfide
    f = formula('iron_sulfide', 'Fe2S3', mr('foul_red_mud'))
    fe = [f.atom('Fe', 0.85 + 1.7 * i, 0, charge='3+') for i in range(2)]
    sulfide = [f.atom('S', 1.7 * i, 1.4, charge='2-') for i in range(3)]
    for i, a in enumerate(fe):
        f.bond(a, sulfide[i], 0)
        f.bond(a, sulfide[i + 1], 0)

    f = formula('sodium_nitrate', 'NaNO3', mr('saltpetre'))
    f.atom('Na', 0, 0, charge='+')
    n = f.atom('N', 2.6, 0.2, charge='+')
    f.branch(n, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(n, 'O', angle, charge='-')

    f = formula('bleach', 'NaOCl in H2O', fluids=mr('bleach'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('OCl', 1.7, 0, charge='-')
    f.sign('+', 3.1, 0)
    water_molecule(f, 4.6, -0.3)

    f = formula('sodamide', 'NaNH2', mr('sodamide'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('NH2', 1.7, 0, charge='-')

    f = formula('chloroacetic_acid', 'ClCH2COOH', fluids=mr('chloroacetic_acid'))
    c = f.branch(f.atom('ClH2C', 0, 0, end=True), 'C', 0, 1.3)
    f.branch(c, 'O', 60, order=2)
    f.branch(c, 'OH', 300)

    f = formula('nitrobenzene', 'C6H5NO2', fluids=mr('nitrobenzene'))
    nitro(benzene_ring(f, 0, 0, substituted=(0,))[0], 90)

    f = formula('aniline', 'C6H5NH2', fluids=mr('aniline'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'NH2', 90)

    f = formula('anilinium_chloride', 'C6H5NH3Cl', mr('aniline_salt'))
    f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'NH3', 90, charge='+')
    f.atom('Cl', 1.9, -2.0, charge='-')

    f = formula('acetanilide', 'C8H9NO', mr('acetanilide'))
    nh = f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'NH', 90)
    c = f.branch(nh, 'C', 30, 1.1)
    f.branch(c, 'O', 90, order=2)
    f.branch(c, 'CH3', 330, 1.1)

    f = formula('nitroacetanilide', 'C8H8N2O3', mr('nitroacetanilide'))
    ring = benzene_ring(f, 0, 0, substituted=(0, 3))
    nh = f.branch(ring[0], 'NH', 90)
    c = f.branch(nh, 'C', 30, 1.1)
    f.branch(c, 'O', 90, order=2)
    f.branch(c, 'CH3', 330, 1.1)
    nitro(ring[3], 270)

    f = formula('nitroaniline', 'C6H6N2O2', mr('nitroaniline'))
    ring = benzene_ring(f, 0, 0, substituted=(0, 3))
    f.branch(ring[0], 'NH2', 90)
    nitro(ring[3], 270)

    f = formula('nitronaphthalene', 'C10H7NO2', mr('nitronaphthalene'))
    nitro(naphthalene_rings(f, 0, 0, substituted=(0,))[0], 90)

    f = formula('naphthylamine', 'C10H7NH2', mr('naphthylamine'))
    f.branch(naphthalene_rings(f, 0, 0, substituted=(0,))[0], 'NH2', 90)

    f = formula('naphthalenesulfonic_acid', 'C10H7SO3H', fluids=mr('naphthalenesulfonic_acid'))
    f.branch(naphthalene_rings(f, 0, 0, substituted=(7,))[7], 'SO3H', 30, 1.1)

    f = formula('naphthol', 'C10H7OH', mr('naphthol'))
    f.branch(naphthalene_rings(f, 0, 0, substituted=(7,))[7], 'OH', 30)

    # the diazo salts, each its diazonium ion and a chloride, in water
    f = formula('benzenediazonium_chloride', 'C6H5N2Cl in H2O', fluids=mr('diazo_salt'))
    diazonium(benzene_ring(f, 0, 0, substituted=(0,))[0], 90)
    f.atom('Cl', 1.6, -2.4, charge='-')
    f.sign('+', 2.6, 0)
    water_molecule(f, 4.1, -0.3)

    f = formula('nitrobenzenediazonium_chloride', 'C6H4N3O2Cl in H2O', fluids=mr('nitro_diazo_salt'))
    ring = benzene_ring(f, 0, 0, substituted=(0, 3))
    diazonium(ring[0], 90)
    nitro(ring[3], 270)
    f.atom('Cl', 1.6, -2.4, charge='-')
    f.sign('+', 2.6, 0)
    water_molecule(f, 4.1, -0.3)

    f = formula('naphthalenediazonium_chloride', 'C10H7N2Cl in H2O', fluids=mr('naphthyl_diazo_salt'))
    diazonium(naphthalene_rings(f, 0, 0, substituted=(0,))[0], 90)
    f.atom('Cl', 1.6, -2.4, charge='-')
    f.sign('+', 3.6, 0)
    water_molecule(f, 5.1, -0.3)

    f = formula('benzal_chloride', 'C6H5CHCl2', fluids=mr('benzal_chloride'))
    c = f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'C', 90)
    f.branch(c, 'H', 90)
    f.branch(c, 'Cl', 30, 1.3)
    f.branch(c, 'Cl', 150, 1.3)

    f = formula('benzaldehyde', 'C6H5CHO', fluids=mr('benzaldehyde'))
    c = f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'C', 90)
    f.branch(c, 'O', 30, order=2)
    f.branch(c, 'H', 150)

    f = formula('dimethylaniline', 'C6H5N(CH3)2', fluids=mr('dimethylaniline'))
    n = f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'N', 90)
    f.branch(n, 'CH3', 30, 1.1)
    f.branch(n, 'H3C', 150, 1.1, end=True)

    f = formula('phenylglycine', 'C8H9NO2', mr('phenylglycine'))
    nh = f.branch(benzene_ring(f, 0, 0, substituted=(0,))[0], 'NH', 90)
    c = f.branch(f.branch(nh, 'C', 30, 1.1, h=2, hide=True), 'C', 330, 1.0)
    f.branch(c, 'O', 270, order=2)
    f.branch(c, 'OH', 30)

    # indoxyl, the indigo melt's own: benzene and a five-membered ring holding the nitrogen, fused on the benzene's east
    # side. Its corners: the benzene's upper and lower east ones, then the ring's top, east tip and bottom
    def five_ring(cx, cy, flip=1):
        """The three corners of a five-membered ring fused on the east side of the benzene ring round (cx, cy), or on
        its west side turned half round if `flip` is -1: its top (or bottom), tip and bottom (or top)."""
        r = 0.85065
        ox = cx + flip * (math.sqrt(3) / 2 + 0.68819)
        return [(ox + flip * r * math.cos(math.radians(a)), cy - flip * r * math.sin(math.radians(a)))
                for a in (72, 0, -72)]

    f = formula('indoxyl', 'C8H7NO + NaOH', fluids=mr('indigo_melt'))
    ring = benzene_ring(f, 0, 0, substituted=(1, 2))
    (tx, ty), (ex, ey), (bx, by) = five_ring(0, 0)
    top = f.atom('C', tx, ty, hide=True)
    tip = f.atom('C', ex, ey, h=1, hide=True)
    nh = f.atom('NH', bx, by)
    f.bond(ring[1], top)
    f.bond(top, tip, 2, (ex - 0.6, ey))
    f.bond(tip, nh)
    f.bond(nh, ring[2])
    f.branch(top, 'OH', 72)
    f.atom('Na', 4.2, 0, charge='+')
    f.atom('OH', 5.6, 0, charge='-')

    # indigo: two halves joined tip to tip by a double bond, the second turned half round, so each ketone faces the
    # other half's NH
    f = formula('indigo', 'C16H10N2O2', mr('indigo_dye'))
    for cx, flip in ((0, 1), (2 * (math.sqrt(3) / 2 + 0.68819 + 0.85065) + 1, -1)):
        ring = benzene_ring(f, cx, 0, substituted=(1, 2) if flip == 1 else (4, 5))
        (tx, ty), (ex, ey), (bx, by) = five_ring(cx, 0, flip)
        top = f.atom('C', tx, ty, hide=True)
        tip = f.atom('C', ex, ey, hide=True)
        nh = f.atom('NH', bx, by)
        f.bond(ring[1] if flip == 1 else ring[4], top)
        f.bond(top, tip)
        f.bond(tip, nh)
        f.bond(nh, ring[2] if flip == 1 else ring[5])
        f.branch(top, 'O', 72 if flip == 1 else 252, order=2)
        if flip == 1:
            first_tip = tip
        else:
            f.bond(first_tip, tip, 2)

    # malachite green and its leuco base: a central carbon holding a phenyl ring and two rings with dimethylamino groups
    # opposite it. The rings are drawn with their own double bonds, as the dye's quinoid one needs
    def hexagon(cx, cy, substituted, doubles):
        corners = [f.atom('C', cx + math.cos(math.radians(a)), cy - math.sin(math.radians(a)),
                          h=0 if i in substituted else 1, hide=True)
                   for i, a in enumerate((90, 30, -30, -90, -150, 150))]
        for i in range(6):
            j = (i + 1) % 6
            f.bond(corners[i], corners[j], *((2, (cx, cy)) if (i, j) in doubles else (1,)))
        return corners

    def dimethylamino(i, angle, charge=None, order=1):
        n = f.branch(i, 'N', angle, charge=charge, order=order)
        f.branch(n, 'CH3' if math.cos(math.radians(angle + 60)) > 0 else 'H3C', angle + 60, 1.1,
                 end=math.cos(math.radians(angle + 60)) < 0)
        f.branch(n, 'CH3' if math.cos(math.radians(angle - 60)) > 0 else 'H3C', angle - 60, 1.1,
                 end=math.cos(math.radians(angle - 60)) < 0)

    benzenoid = {(1, 2), (3, 4), (5, 0)}
    for name, text, items_, dye in (('leucomalachite_green', 'C23H26N2', mr('leuco_malachite_green'), False),
                                    ('malachite_green', 'C23H25N2Cl', mr('malachite_green_dye'), True)):
        f = formula(name, text, items_)
        centre = f.atom('C', 0, 0, h=0 if dye else 1, hide=True)
        top = hexagon(0, -2, (3,), benzenoid)
        f.bond(centre, top[3])
        r3 = math.sqrt(3)
        left = hexagon(-r3, 1, (1, 4), benzenoid)
        f.bond(centre, left[1])
        dimethylamino(left[4], 210)
        # the dye's right ring is quinoid: double-bonded to the centre and to its charged nitrogen
        right = hexagon(r3, 1, (5, 2), {(0, 1), (3, 4)} if dye else benzenoid)
        f.bond(centre, right[5], 2 if dye else 1)
        dimethylamino(right[2], 330, charge='+' if dye else None, order=2 if dye else 1)
        if dye:
            f.atom('Cl', 4.6, -1.0, charge='-')

    # the ores' minerals (0.42.0, 0.45.0), drawn in 0.46.1 as card E has every mineral drawn: their ions, as rutile's
    f = formula('hematite', 'Fe2O3', mr('hematite'))
    fe = [f.atom('Fe', 0.85 + 1.7 * i, 0, charge='3+') for i in range(2)]
    o = [f.atom('O', 1.7 * i, 1.4, charge='2-') for i in range(3)]
    for i, a in enumerate(fe):
        f.bond(a, o[i], 0)
        f.bond(a, o[i + 1], 0)

    # magnetite holds iron of both charges, one ferrous to two ferric
    f = formula('magnetite', 'Fe3O4', mr('magnetite'))
    f.atom('Fe', 0, 0, charge='2+')
    f.atom('Fe', 2.2, 0, charge='3+', count='2')
    f.atom('O', 4.4, 0, charge='2-', count='4')

    # pyrite's sulfur comes in pairs, as disulfide ions
    f = formula('pyrite', 'FeS2', mr('pyrite'))
    f.atom('Fe', 0, 0, charge='2+')
    s = f.atom('S', 2.2, 0)
    f.bracket([s, f.branch(s, 'S', 0, 1.3)], sup='2-')

    # chalcopyrite: each sulfide between a copper and an iron
    f = formula('chalcopyrite', 'CuFeS2', mr('chalcopyrite'))
    cu = f.atom('Cu', 0, 0, charge='+')
    fe = f.atom('Fe', 2.6, 0, charge='3+')
    for y in (1.3, -1.3):
        sulfide = f.atom('S', 1.3, y, charge='2-')
        f.bond(cu, sulfide, 0)
        f.bond(fe, sulfide, 0)

    f = formula('malachite', 'Cu2CO3(OH)2', mr('malachite'))
    f.atom('Cu', 0, 0, charge='2+', count='2')
    c = f.atom('C', 2.8, 0.2)
    f.branch(c, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(c, 'O', angle, charge='-')
    f.atom('OH', 5.3, 0, charge='-', count='2')

    f = formula('sphalerite', 'ZnS', mr('sphalerite'))
    f.bond(f.atom('Zn', 0, 0, charge='2+'), f.atom('S', 1.8, 0, charge='2-'), 0)

    f = formula('ilmenite', 'FeTiO3', mr('ilmenite'))
    metals = [f.atom('Fe', 0.85, 0, charge='2+'), f.atom('Ti', 2.55, 0, charge='4+')]
    o = [f.atom('O', 1.7 * i, 1.4, charge='2-') for i in range(3)]
    for i, a in enumerate(metals):
        f.bond(a, o[i], 0)
        f.bond(a, o[i + 1], 0)

    # armalcolite (0.54.0), the moon's own: magnesium and iron in equal parts beside its titanium, written doubled so
    # its counts stay whole, as (Mg,Fe)Ti2O5 is
    f = formula('armalcolite', 'MgFeTi4O10', mr('armalcolite'))
    f.atom('Mg', 0, 0, charge='2+')
    f.atom('Fe', 1.8, 0, charge='2+')
    f.atom('Ti', 3.9, 0, charge='4+', count='4')
    f.atom('O', 6.4, 0, charge='2-', count='10')

    f = formula('cassiterite', 'SnO2', mr('cassiterite'))
    sn = f.atom('Sn', 0, 0, charge='4+')
    for x in (-1.7, 1.8):
        f.bond(sn, f.atom('O', x, 0, charge='2-'), 0)

    f = formula('galena', 'PbS', mr('galena'))
    f.bond(f.atom('Pb', 0, 0, charge='2+'), f.atom('S', 1.8, 0, charge='2-'), 0)

    # litharge, galena roasted: lead oxide
    f = formula('litharge', 'PbO', mr('litharge'))
    f.bond(f.atom('Pb', 0, 0, charge='2+'), f.atom('O', 1.8, 0, charge='2-'), 0)

    # the old metals' ores (0.121.0): cinnabar is mercury sulfide
    f = formula('cinnabar', 'HgS', mr('cinnabar'))
    f.bond(f.atom('Hg', 0, 0, charge='2+'), f.atom('S', 1.8, 0, charge='2-'), 0)

    # arsenopyrite is pyrite with an arsenic in place of one sulfur in each pair
    f = formula('arsenopyrite', 'FeAsS', mr('arsenopyrite'))
    f.atom('Fe', 0, 0, charge='2+')
    arsenic = f.atom('As', 2.3, 0)
    f.bracket([arsenic, f.branch(arsenic, 'S', 0, 1.3)], sup='2-')

    # stibnite: antimony sulfide, two antimony to three sulfur
    f = formula('stibnite', 'Sb2S3', mr('stibnite'))
    f.atom('Sb', 0, 0, charge='3+', count='2')
    f.atom('S', 2.6, 0, charge='2-', count='3')

    # white arsenic, as solid and fume: arsenic trioxide, each arsenic holding an oxygen and the two bridged by a third
    f = formula('arsenic_trioxide', 'As2O3', mr('white_arsenic'), mr('arsenic_fumes'))
    left = f.atom('As', 0, 0)
    bridge = f.branch(left, 'O', 330)
    right = f.branch(bridge, 'As', 30)
    f.branch(left, 'O', 150, order=2)
    f.branch(right, 'O', 30, order=2)

    # the light metals (0.122.0, gen_earths): sylvite is potassium chloride, as rock salt is sodium's
    f = formula('sylvite', 'KCl', mr('sylvite'))
    f.bond(f.atom('K', 0, 0, charge='+'), f.atom('Cl', 1.6, 0, charge='-'), 0)

    # bittern is mostly magnesium chloride in water, once the salt has crystallised out of it, and so is spent bittern,
    # once the still has taken its bromine (0.123.0)
    f = formula('bittern', 'MgCl2 in H2O', fluids=mr('bittern', 'spent_bittern'))
    f.atom('Mg', 0, 0, charge='2+')
    f.atom('Cl', 2.3, 0, charge='-', count='2')
    f.sign('+', 3.6, 0)
    water_molecule(f, 5.1, -0.3)

    # barite and celestine: barium and strontium sulfate, the sulfate drawn as sulfuric acid is, its two hydrogens gone
    for name, metal in (('barite', 'Ba'), ('celestine', 'Sr')):
        f = formula(name, metal + 'SO4', mr(name))
        f.atom(metal, 0, 0, charge='2+')
        s = f.atom('S', 3.3, 0)
        f.branch(s, 'O', 90, order=2)
        f.branch(s, 'O', 270, order=2)
        f.branch(s, 'O', 0, charge='-')
        f.branch(s, 'O', 180, charge='-')

    # barite and celestine fired with the fire's carbon: the sulfides
    for metal, symbol in (('barium', 'Ba'), ('strontium', 'Sr')):
        f = formula(metal + '_sulfide', symbol + 'S', mr(metal + '_sulfide'))
        f.bond(f.atom(symbol, 0, 0, charge='2+'), f.atom('S', 1.8, 0, charge='2-'), 0)

    # the chlorides, as crystals and melted for the Electrolyser: a metal ion between its two chloride ions
    for metal, symbol in (('magnesium', 'Mg'), ('calcium', 'Ca'), ('strontium', 'Sr'), ('barium', 'Ba')):
        f = formula(metal + '_chloride', symbol + 'Cl2', mr(metal + '_chloride'), mr('molten_' + metal + '_chloride'))
        ion = f.atom(symbol, 0, 0, charge='2+')
        for x in (-1.7, 1.8):
            f.bond(ion, f.atom('Cl', x, 0, charge='-'), 0)

    # magnesium hydroxide, settled out of bittern by slaked lime, and beryllium's, drawn as slaked lime is
    for metal, symbol in (('magnesium', 'Mg'), ('beryllium', 'Be')):
        f = formula(metal + '_hydroxide', symbol + '(OH)2', mr(metal + '_hydroxide'))
        f.atom(symbol, 0, 0, charge='2+')
        f.atom('HO', -1.8, 0, charge='-', end=True)
        f.atom('OH', 1.8, 0, charge='-')

    # the fluorides: beryllium's, which molten magnesium robs of its fluorine, and magnesium's, left over
    for metal, symbol in (('beryllium', 'Be'), ('magnesium', 'Mg')):
        f = formula(metal + '_fluoride', symbol + 'F2', mr(metal + '_fluoride'))
        ion = f.atom(symbol, 0, 0, charge='2+')
        for x in (-1.6, 1.7):
            f.bond(ion, f.atom('F', x, 0, charge='-'), 0)

    # the salts and the air (0.123.0, gen_halogens): bromine liquor is the bromine chlorine freed, still in the
    # bittern's water; kelp liquor the sea's iodide the kelp gathered, as sodium iodide, in water; crude krypton the two
    # gases, krypton and xenon, side by side
    f = formula('bromine_liquor', 'Br2 in H2O', fluids=mr('bromine_liquor'))
    f.bond(f.atom('Br', 0, 0), f.atom('Br', 1.5, 0))
    f.sign('+', 2.9, 0)
    water_molecule(f, 4.4, -0.3)
    f = formula('kelp_liquor', 'NaI in H2O', fluids=mr('kelp_liquor'))
    f.bond(f.atom('Na', 0, 0, charge='+'), f.atom('I', 1.6, 0, charge='-'), 0)
    f.sign('+', 2.9, 0)
    water_molecule(f, 4.4, -0.3)
    f = formula('crude_krypton', 'Kr + Xe', fluids=mr('crude_krypton'))
    f.atom('Kr', 0, 0)
    f.sign('+', 1.4, 0)
    f.atom('Xe', 2.8, 0)

    # the refinery leftovers (0.124.0, gen_refinery): the Bayer liquor once its hydroxide has settled is caustic soda
    # again, but for the aluminate and gallate still in it; the converter slag's vanadate leached into water, as
    # metavanadate ions; the zinc liquors zinc sulfate in water, before and after cadmium is cemented out of them; the
    # residue's liquor the two chlorides worth boiling and cementing out of its iron; indium chloride left in water;
    # selenium dioxide a bent molecule, as sulfur dioxide is; calaverite's tellurium as sodium telluride in water
    f = formula('spent_liquor', 'NaOH in H2O', fluids=mr('spent_liquor'))
    f.atom('Na', 0, 0, charge='+')
    f.atom('OH', 1.6, 0, charge='-')
    f.sign('+', 2.9, 0)
    water_molecule(f, 4.4, -0.3)
    f = formula('sodium_vanadate', 'NaVO3 in H2O', fluids=mr('vanadate_liquor'))
    f.atom('Na', 0, 0, charge='+')
    v = f.atom('V', 2.2, 0.2)
    f.branch(v, 'O', 90, order=2)
    f.branch(v, 'O', 210, order=2)
    f.branch(v, 'O', 330, charge='-')
    f.sign('+', 3.8, 0)
    water_molecule(f, 5.3, -0.3)
    f = formula('zinc_sulfate', 'ZnSO4 in H2O', fluids=mr('zinc_liquor', 'purified_zinc_liquor'))
    f.atom('Zn', 0, 0, charge='2+')
    s = f.atom('S', 3.3, 0)
    f.branch(s, 'O', 90, order=2)
    f.branch(s, 'O', 270, order=2)
    f.branch(s, 'O', 0, charge='-')
    f.branch(s, 'O', 180, charge='-')
    f.sign('+', 5.6, 0)
    water_molecule(f, 7.1, -0.3)
    f = formula('residue_liquor', 'GeCl4 + InCl3', fluids=mr('residue_liquor'))
    ge = f.atom('Ge', 0, 0)
    for angle in (0, 90, 180, 270):
        f.branch(ge, 'Cl', angle, 1.3)
    f.sign('+', 2.5, 0)
    ind = f.atom('In', 5.2, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('Cl', *f.off(ind, angle, 1.7), charge='-')
    f = formula('germanium_chloride', 'GeCl4', fluids=mr('germanium_chloride'))
    ge = f.atom('Ge', 0, 0)
    for angle in (0, 90, 180, 270):
        f.branch(ge, 'Cl', angle, 1.3)
    f = formula('indium_chloride', 'InCl3 in H2O', fluids=mr('indium_liquor'))
    ind = f.atom('In', 0, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('Cl', *f.off(ind, angle, 1.7), charge='-')
    f.sign('+', 2.6, 0)
    water_molecule(f, 4.1, -0.3)
    f = formula('selenium_dioxide', 'SeO2', fluids=mr('selenium_dioxide'))
    se = f.atom('Se', 0, 0)
    for angle in (210, 330):
        f.branch(se, 'O', angle, order=2)
    f = formula('sodium_telluride', 'Na2Te in H2O', fluids=mr('telluride_liquor'))
    f.atom('Na', 0, 0, charge='+', count='2')
    f.atom('Te', 2.4, 0, charge='2-')
    f.sign('+', 3.8, 0)
    water_molecule(f, 5.3, -0.3)
    # the flow battery's electrolyte (0.125.0, gen_refinery_uses): vanadyl sulfate, the vanadyl ion a vanadium held to
    # one oxygen by a double bond, beside a sulfate, in sulfuric acid
    f = formula('vanadyl_sulfate', 'VOSO4 in H2SO4', fluids=mr('vanadium_electrolyte'))
    v = f.atom('V', 0, 0, charge='2+')
    f.branch(v, 'O', 90, order=2)
    s = f.atom('S', 3.3, 0)
    f.branch(s, 'O', 90, order=2)
    f.branch(s, 'O', 270, order=2)
    f.branch(s, 'O', 0, charge='-')
    f.branch(s, 'O', 180, charge='-')
    f.sign('+', 5.6, 0)
    sulfuric(7.9, 0)
    # and their solids: sal ammoniac, the vanadate it brings down, the oxide that leaves fired, germanium's oxide, and
    # calaverite, gold with two telluriums
    f = formula('ammonium_chloride', 'NH4Cl', mr('ammonium_chloride'))
    n = f.atom('N', 0, 0, charge='+')
    for angle in (0, 90, 180, 270):
        f.branch(n, 'H', angle)
    f.atom('Cl', 2.4, 0, charge='-')
    f = formula('ammonium_vanadate', 'NH4VO3', mr('ammonium_vanadate'))
    n = f.atom('N', 0, 0, charge='+')
    for angle in (0, 90, 180, 270):
        f.branch(n, 'H', angle)
    v = f.atom('V', 3.0, 0.2)
    f.branch(v, 'O', 90, order=2)
    f.branch(v, 'O', 330, order=2)
    f.branch(v, 'O', 210, charge='-')
    f = formula('vanadium_pentoxide', 'V2O5', mr('vanadium_oxide'))
    f.atom('V', 0, 0, charge='5+', count='2')
    f.atom('O', 2.6, 0, charge='2-', count='5')
    f = formula('germanium_dioxide', 'GeO2', mr('germanium_oxide'))
    ge = f.atom('Ge', 0, 0, charge='4+')
    for x in (-1.7, 1.8):
        f.bond(ge, f.atom('O', x, 0, charge='2-'), 0)
    f = formula('calaverite', 'AuTe2', mr('calaverite'))
    au = f.atom('Au', 0, 0)
    f.branch(au, 'Te', 30, 1.4)
    f.branch(au, 'Te', 330, 1.4)

    # the platinum metals (0.126.0, gen_platinum): aqua regia is nitric acid with hydrochloric, a part to three;
    # platinum liquor chloroplatinic acid, platinum held in six chlorides, and palladium liquor palladium's acid, held in
    # four, both in water; what ammonia leaves of them, rhodium chloride in water; the tetroxides a metal at the middle
    # of four oxygens, each double bonded; methane written out in full
    f = formula('aqua_regia', 'HNO3 + HCl', fluids=mr('aqua_regia'))
    n = f.atom('N', 0, 0, charge='+')
    f.branch(n, 'O', 90, order=2)
    f.branch(n, 'O', 330, charge='-')
    f.branch(f.branch(n, 'O', 210), 'H', 150)
    f.sign('+', 2.0, 0)
    f.branch(f.atom('H', 3.3, 0), 'Cl', 0)
    f = formula('chloroplatinic_acid', 'H2PtCl6 in H2O', fluids=mr('platinum_liquor'))
    f.atom('H', 0, 0, charge='+', count='2')
    pt = f.atom('Pt', 3.4, 0, charge='2-')
    for angle in (0, 60, 120, 180, 240, 300):
        f.branch(pt, 'Cl', angle, 1.3)
    f.sign('+', 5.8, 0)
    water_molecule(f, 7.3, -0.3)
    f = formula('chloropalladic_acid', 'H2PdCl4 in H2O', fluids=mr('palladium_liquor'))
    f.atom('H', 0, 0, charge='+', count='2')
    pd = f.atom('Pd', 3.4, 0, charge='2-')
    for angle in (0, 90, 180, 270):
        f.branch(pd, 'Cl', angle, 1.3)
    f.sign('+', 5.8, 0)
    water_molecule(f, 7.3, -0.3)
    f = formula('rhodium_chloride', 'RhCl3 in H2O', fluids=mr('rhodium_liquor'))
    rh = f.atom('Rh', 0, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('Cl', *f.off(rh, angle, 1.7), charge='-')
    f.sign('+', 2.6, 0)
    water_molecule(f, 4.1, -0.3)
    for name, symbol in (('osmium_tetroxide', 'Os'), ('ruthenium_tetroxide', 'Ru')):
        f = formula(name, symbol + 'O4', fluids=mr(name))
        metal = f.atom(symbol, 0, 0)
        for angle in (45, 135, 225, 315):
            f.branch(metal, 'O', angle, order=2)
    f = formula('methane', 'CH4', fluids=mr('methane'))
    methane_molecule(f, 0, 0)
    # and their solids: the yellow salt ammonium chloride brings platinum down as, the pale one ammonia brings
    # palladium down as, rhodium chloride boiled dry, and iridium's oxide
    f = formula('ammonium_chloroplatinate', '(NH4)2PtCl6', mr('platinum_salt'))
    f.atom('NH4', 0, 0, charge='+', count='2')
    pt = f.atom('Pt', 3.4, 0, charge='2-')
    for angle in (0, 60, 120, 180, 240, 300):
        f.branch(pt, 'Cl', angle, 1.3)
    f = formula('palladium_diammine_chloride', 'Pd(NH3)2Cl2', mr('palladium_salt'))
    pd = f.atom('Pd', 0, 0)
    for angle in (90, 270):
        f.branch(pd, 'NH3', angle, 1.3)
    for angle in (0, 180):
        f.branch(pd, 'Cl', angle, 1.3)
    f = formula('rhodium_trichloride', 'RhCl3', mr('rhodium_salt'))
    rh = f.atom('Rh', 0, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('Cl', *f.off(rh, angle, 1.7), charge='-')
    f = formula('iridium_dioxide', 'IrO2', mr('iridium_oxide'))
    ir = f.atom('Ir', 0, 0, charge='4+')
    for x in (-1.7, 1.8):
        f.bond(ir, f.atom('O', x, 0, charge='2-'), 0)

    # the hard metals (0.127.0, gen_hard_metals): carbon monoxide's triple bond, and nickel carbonyl, a nickel held in
    # four of them; the fumes off roasting molybdenite, sulfur dioxide with rhenium's oxide in it; the two sulfate
    # liquors the nodules give, and perrhenic acid, each in water; the bifluoride melt, the hydrogen difluoride ion
    # beside a potassium, in hydrofluoric acid
    f = formula('carbon_monoxide', 'CO', fluids=mr('carbon_monoxide'))
    f.branch(f.atom('C', 0, 0), 'O', 0, 1.2, order=3)
    f = formula('nickel_carbonyl', 'Ni(CO)4', fluids=mr('nickel_carbonyl'))
    ni = f.atom('Ni', 0, 0)
    for angle in (45, 135, 225, 315):
        f.branch(ni, 'CO', angle, 1.3)
    f = formula('molybdenite_fumes', 'SO2 + Re2O7', fluids=mr('molybdenite_fumes'))
    s = f.atom('S', 0, 0)
    for angle in (210, 330):
        f.branch(s, 'O', angle, order=2)
    f.sign('+', 1.9, 0)
    f.atom('Re2O7', 3.6, 0)
    for name, symbol, fluid in (('manganese_sulfate', 'Mn', 'manganese_liquor'),
                                ('cobalt_sulfate', 'Co', 'cobalt_liquor')):
        f = formula(name, symbol + 'SO4 in H2O', fluids=mr(fluid))
        f.atom(symbol, 0, 0, charge='2+')
        s = f.atom('S', 3.3, 0)
        f.branch(s, 'O', 90, order=2)
        f.branch(s, 'O', 270, order=2)
        f.branch(s, 'O', 0, charge='-')
        f.branch(s, 'O', 180, charge='-')
        f.sign('+', 5.6, 0)
        water_molecule(f, 7.1, -0.3)
    f = formula('perrhenic_acid', 'HReO4 in H2O', fluids=mr('rhenium_liquor'))
    f.atom('H', 0, 0, charge='+')
    re = f.atom('Re', 3.3, 0)
    f.branch(re, 'O', 90, order=2)
    f.branch(re, 'O', 270, order=2)
    f.branch(re, 'O', 0, order=2)
    f.branch(re, 'O', 180, charge='-')
    f.sign('+', 5.6, 0)
    water_molecule(f, 7.1, -0.3)
    f = formula('potassium_bifluoride', 'KHF2 in HF', fluids=mr('potassium_bifluoride'))
    f.atom('K', 0, 0, charge='+')
    fl = f.atom('F', 1.9, 0)
    h = f.branch(fl, 'H', 0)
    f.bracket([fl, h, f.branch(h, 'F', 0)], sup='-')
    f.sign('+', 5.6, 0)
    f.branch(f.atom('H', 6.9, 0), 'F', 0)
    # and their solids: the ores, chromite a spinel as magnetite is, and wolframite and pentlandite each written
    # doubled so their counts stay whole, as armalcolite is, iron and manganese, or iron and nickel, in equal parts
    f = formula('chromite', 'FeCr2O4', mr('chromite'))
    f.atom('Fe', 0, 0, charge='2+')
    f.atom('Cr', 2.2, 0, charge='3+', count='2')
    f.atom('O', 4.4, 0, charge='2-', count='4')
    f = formula('pentlandite', 'Fe9Ni9S16', mr('pentlandite'))
    f.atom('Fe', 0, 0, count='9')
    f.atom('Ni', 2.4, 0, count='9')
    f.atom('S', 4.6, 0, count='16')
    f = formula('molybdenite', 'MoS2', mr('molybdenite'))
    mo = f.atom('Mo', 0, 0, charge='4+')
    for x in (-1.7, 1.8):
        f.bond(mo, f.atom('S', x, 0, charge='2-'), 0)
    f = formula('wolframite', 'FeMnW2O8', mr('wolframite'))
    f.atom('Fe', 0, 0, charge='2+')
    f.atom('Mn', 1.8, 0, charge='2+')
    f.atom('W', 3.9, 0, charge='6+', count='2')
    f.atom('O', 6.2, 0, charge='2-', count='8')
    # the salts the metals are won through: the chromate and tungstate, each a metal amid four oxygens, two of them
    # double bonded, as a sulfate's sulfur is; the carbonates; the oxides the fire leaves, manganese's and cobalt's
    # spinels as magnetite is; ammonium perrhenate, and the fluoride
    for name, symbol, item in (('sodium_chromate', 'Cr', 'sodium_chromate'),
                               ('sodium_tungstate', 'W', 'sodium_tungstate')):
        f = formula(name, f'Na2{symbol}O4', mr(item))
        f.atom('Na', 0, 0, charge='+', count='2')
        metal = f.atom(symbol, 3.3, 0)
        f.branch(metal, 'O', 90, order=2)
        f.branch(metal, 'O', 270, order=2)
        f.branch(metal, 'O', 0, charge='-')
        f.branch(metal, 'O', 180, charge='-')
    f = formula('chromium_oxide', 'Cr2O3', mr('chromium_oxide'))
    cr_ = [f.atom('Cr', 0.85 + 1.7 * i, 0, charge='3+') for i in range(2)]
    o = [f.atom('O', 1.7 * i, 1.4, charge='2-') for i in range(3)]
    for i, a in enumerate(cr_):
        f.bond(a, o[i], 0)
        f.bond(a, o[i + 1], 0)
    for name, symbol in (('manganese_carbonate', 'Mn'), ('cobalt_carbonate', 'Co')):
        f = formula(name, symbol + 'CO3', mr(name))
        f.atom(symbol, 0, 0, charge='2+')
        c = f.atom('C', 2.8, 0.2)
        f.branch(c, 'O', 90, order=2)
        for angle in (210, 330):
            f.branch(c, 'O', angle, charge='-')
    for name, symbol in (('manganese_oxide', 'Mn'), ('cobalt_oxide', 'Co')):
        f = formula(name, symbol + '3O4', mr(name))
        f.atom(symbol, 0, 0, charge='2+')
        f.atom(symbol, 2.2, 0, charge='3+', count='2')
        f.atom('O', 4.4, 0, charge='2-', count='4')
    f = formula('nickel_oxide', 'NiO', mr('nickel_calcine'))
    f.bond(f.atom('Ni', 0, 0, charge='2+'), f.atom('O', 1.8, 0, charge='2-'), 0)
    for name, symbol in (('molybdenum_trioxide', 'Mo'), ('tungsten_trioxide', 'W')):
        f = formula(name, symbol + 'O3', mr(name.split('_')[0] + '_oxide'))
        f.atom(symbol, 0, 0, charge='6+')
        f.atom('O', 2.4, 0, charge='2-', count='3')
    f = formula('ammonium_perrhenate', 'NH4ReO4', mr('ammonium_perrhenate'))
    n = f.atom('N', 0, 0, charge='+')
    for angle in (0, 90, 180, 270):
        f.branch(n, 'H', angle)
    re = f.atom('Re', 3.6, 0)
    f.branch(re, 'O', 90, order=2)
    f.branch(re, 'O', 270, order=2)
    f.branch(re, 'O', 0, order=2)
    f.branch(re, 'O', 180, charge='-')
    f = formula('potassium_fluoride', 'KF', mr('potassium_fluoride'))
    f.bond(f.atom('K', 0, 0, charge='+'), f.atom('F', 1.8, 0, charge='-'), 0)

    # the pegmatites (0.128.0, gen_pegmatites): spodumene and pollucite are one frame, lithium's and caesium's aluminium
    # silicate (fired spodumene is the same, its crystals only opened), and lepidolite a lithium mica, written as its
    # lithium-rich end member; lithium liquor lithium sulfate in water, and pollucite's liquor caesium alum's ions in it;
    # the hydroxides in water and the chlorides as salt's ions are, molten lithium chloride with the crystals; the
    # alums, written without the twelve waters they crystallise with; the carbonate and fluoride; the cathode's layered
    # oxide; and the electrolyte, its salt the hexafluorophosphate ion beside a lithium, its solvent ethylene carbonate,
    # which ethylene oxide's three-membered ring opens into with carbon dioxide
    for name, symbol, items in (('spodumene', 'Li', mr('spodumene', 'roasted_spodumene')),
                                ('pollucite', 'Cs', mr('pollucite'))):
        f = formula(name, symbol + 'AlSi2O6', items)
        f.atom(symbol, 0, 0, charge='+')
        f.atom('Al', 1.8, 0, charge='3+')
        f.atom('Si', 3.8, 0, charge='4+', count='2')
        f.atom('O', 6.0, 0, charge='2-', count='6')
    f = formula('lepidolite', 'KLi2AlSi4O10F2', mr('lepidolite'))
    f.atom('K', 0, 0, charge='+')
    f.atom('Li', 1.8, 0, charge='+', count='2')
    f.atom('Al', 3.8, 0, charge='3+')
    f.atom('Si', 5.8, 0, charge='4+', count='4')
    f.atom('O', 8.0, 0, charge='2-', count='10')
    f.atom('F', 10.2, 0, charge='-', count='2')
    f = formula('lithium_sulfate', 'Li2SO4 in H2O', fluids=mr('lithium_liquor'))
    f.atom('Li', 0, 0, charge='+', count='2')
    s = f.atom('S', 3.3, 0)
    f.branch(s, 'O', 90, order=2)
    f.branch(s, 'O', 270, order=2)
    f.branch(s, 'O', 0, charge='-')
    f.branch(s, 'O', 180, charge='-')
    f.sign('+', 5.6, 0)
    water_molecule(f, 7.1, -0.3)
    f = formula('caesium_alum_liquor', 'CsAl(SO4)2 in H2O', fluids=mr('pollucite_liquor'))
    f.atom('Cs', 0, 0, charge='+')
    f.atom('Al', 1.8, 0, charge='3+')
    f.atom('SO4', 4.0, 0, charge='2-', count='2')
    f.sign('+', 6.2, 0)
    water_molecule(f, 7.7, -0.3)
    for name, symbol in (('rubidium_hydroxide', 'Rb'), ('caesium_hydroxide', 'Cs')):
        f = formula(name, symbol + 'OH in H2O', fluids=mr(name))
        f.atom(symbol, 0, 0, charge='+')
        f.atom('OH', 1.8, 0, charge='-')
        f.sign('+', 3.2, 0)
        water_molecule(f, 4.7, -0.3)
    for name, symbol, fluids in (('lithium_chloride', 'Li', mr('molten_lithium_chloride')),
                                 ('rubidium_chloride', 'Rb', ()), ('caesium_chloride', 'Cs', ())):
        f = formula(name, symbol + 'Cl', mr(name), fluids)
        f.bond(f.atom(symbol, 0, 0, charge='+'), f.atom('Cl', 1.6, 0, charge='-'), 0)
    for name, symbol in (('potash_alum', 'K'), ('rubidium_alum', 'Rb'), ('caesium_alum', 'Cs')):
        f = formula(name, symbol + 'Al(SO4)2', mr(name))
        f.atom(symbol, 0, 0, charge='+')
        f.atom('Al', 1.8, 0, charge='3+')
        f.atom('SO4', 4.0, 0, charge='2-', count='2')
    f = formula('lithium_carbonate', 'Li2CO3', mr('lithium_carbonate'))
    f.atom('Li', 0, 0, charge='+', count='2')
    c = f.atom('C', 2.8, 0.2)
    f.branch(c, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(c, 'O', angle, charge='-')
    f = formula('lithium_fluoride', 'LiF', mr('lithium_fluoride'))
    f.bond(f.atom('Li', 0, 0, charge='+'), f.atom('F', 1.8, 0, charge='-'), 0)
    f = formula('lithium_cobalt_oxide', 'LiCoO2', mr('lithium_cobalt_oxide'))
    f.atom('Li', 0, 0, charge='+')
    f.atom('Co', 1.8, 0, charge='3+')
    f.atom('O', 3.8, 0, charge='2-', count='2')

    def hexafluorophosphate(f, x, y):
        """The PF6 ion, its phosphorus at (x, y) amid six fluorines, carrying the charge."""
        p = f.atom('P', x, y, charge='-')
        for angle in range(0, 360, 60):
            f.branch(p, 'F', angle)

    def ethylene_carbonate(f, cx, cy):
        """Ethylene carbonate's five-membered ring round (cx, cy): its carbonyl carbon on top, its oxygen double
        bonded over it, an oxygen either side, and the two CH2 of the ethylene below."""
        at = lambda a: (cx + 0.85 * math.cos(math.radians(a)), cy - 0.85 * math.sin(math.radians(a)))
        c = f.atom('C', *at(90))
        left, right = f.atom('O', *at(162)), f.atom('O', *at(18))
        c1, c2 = f.atom('C', *at(234)), f.atom('C', *at(306))
        for a, b in ((c, left), (c, right), (left, c1), (c1, c2), (c2, right)):
            f.bond(a, b)
        f.branch(c, 'O', 90, order=2)
        for angle in (200, 260):
            f.branch(c1, 'H', angle)
        for angle in (280, 340):
            f.branch(c2, 'H', angle)

    f = formula('lithium_hexafluorophosphate', 'LiPF6', mr('lithium_hexafluorophosphate'))
    f.atom('Li', 0, 0, charge='+')
    hexafluorophosphate(f, 2.6, 0)
    f = formula('phosphorus_pentafluoride', 'PF5', fluids=mr('phosphorus_pentafluoride'))
    p = f.atom('P', 0, 0)
    for angle in (90, 270, 0, 135, 225):
        f.branch(p, 'F', angle)
    f = formula('ethylene_oxide', 'C2H4O', fluids=mr('ethylene_oxide'))
    c1 = f.atom('C', 0, 0)
    c2 = f.branch(c1, 'C', 0, 1.2)
    o = f.atom('O', 0.6, -1.0)
    f.bond(c1, o)
    f.bond(c2, o)
    for angle in (200, 250):
        f.branch(c1, 'H', angle)
    for angle in (290, 340):
        f.branch(c2, 'H', angle)
    f = formula('ethylene_carbonate', 'C3H4O3', fluids=mr('ethylene_carbonate'))
    ethylene_carbonate(f, 0.6, 0)
    f = formula('lithium_electrolyte', 'LiPF6 in C3H4O3', fluids=mr('lithium_electrolyte'))
    f.atom('Li', 0, 0, charge='+')
    hexafluorophosphate(f, 2.6, 0)
    f.sign('+', 4.4, 0)
    ethylene_carbonate(f, 5.9, 0.1)

    # the rare earths (0.129.0, gen_rare_earths): the heavy sand's minerals, written as their commonest ends (monazite
    # as cerium's phosphate, xenotime as yttrium's, columbite as iron's niobate); what monazite and xenotime are
    # cracked and parted into: thorium's and cerium's hydroxides, europium's sulfate and the oxides boiled out of the
    # element liquors, praseodymium's the mixed-charge Pr6O11 it fires to; the element liquors the bank strips into
    # hydrochloric acid, so the chlorides in water, and zirconium's and hafnium's the zirconyl ion's; the fluorides
    # calcium takes to the metal; niobium and tantalum held in hydrofluoric acid as their fluoride acids, and tantalum
    # brought down as the potassium salt; the Kroll process's two tetrachlorides. Naphthenic acids are many rings
    # with an acid on, drawn as the simplest, cyclohexanecarboxylic acid; its soap the sodium salt in water, and the
    # extractant the acid in kerosene, drawn as dodecane
    def cyclohexane_ring(f, cx, cy, substituted=()):
        """A cyclohexane ring round (cx, cy), skeletal, its corners from the top clockwise; those in `substituted`
        bear something else in place of a hydrogen. Gives the corners."""
        ring = [f.atom('C', cx + math.cos(math.radians(a)), cy - math.sin(math.radians(a)),
                       h=1 if i in substituted else 2, hide=True) for i, a in enumerate((90, 30, -30, -90, -150, 150))]
        for i in range(6):
            f.bond(ring[i], ring[(i + 1) % 6])
        return ring

    def naphthenic(f, cx, cy, salt=False):
        """Cyclohexanecarboxylic acid, its ring round (cx, cy) and the acid on top; as the sodium salt's anion if
        `salt`. Gives the oxygen that would carry the charge."""
        c = f.branch(cyclohexane_ring(f, cx, cy, substituted=(0,))[0], 'C', 90)
        f.branch(c, 'O', 150, order=2)
        return f.branch(c, 'O', 30, charge='-') if salt else f.branch(c, 'OH', 30)

    for name, metal, anion, charge in (('zircon', 'Zr', 'SiO4', '4'), ('monazite', 'Ce', 'PO4', '3'),
                                       ('xenotime', 'Y', 'PO4', '3')):
        f = formula(name, metal + anion, mr(name))
        f.atom(metal, 0, 0, charge=charge + '+')
        f.atom(anion, 2.0, 0, charge=charge + '-')
    f = formula('columbite', 'FeNb2O6', mr('columbite'))
    f.atom('Fe', 0, 0, charge='2+')
    f.atom('Nb', 1.8, 0, charge='5+', count='2')
    f.atom('O', 3.9, 0, charge='2-', count='6')
    for name, symbol in (('thorium_hydroxide', 'Th'), ('ceric_hydroxide', 'Ce')):
        f = formula(name, symbol + '(OH)4', mr(name))
        m = f.atom(symbol, 0, 0, charge='4+')
        for angle in (0, 90, 180, 270):
            f.atom('OH', *f.off(m, angle, 1.8), charge='-')
    for name, symbol in (('ceria', 'Ce'), ('hafnia', 'Hf')):
        f = formula(name, symbol + 'O2', mr(name))
        m = f.atom(symbol, 0, 0, charge='4+')
        for x in (-1.7, 1.8):
            f.bond(m, f.atom('O', x, 0, charge='2-'), 0)
    f = formula('europium_sulfate', 'EuSO4', mr('europium_sulfate'))
    f.atom('Eu', 0, 0, charge='2+')
    f.atom('SO4', 2.0, 0, charge='2-')
    for metal, symbol in (('lanthanum', 'La'), ('neodymium', 'Nd'), ('samarium', 'Sm'), ('europium', 'Eu'),
                          ('thulium', 'Tm'), ('ytterbium', 'Yb')):
        f = formula(f'{metal}_oxide', symbol + '2O3', mr(f'{metal}_oxide'))
        ms = [f.atom(symbol, 0.85 + 1.7 * i, 0, charge='3+') for i in range(2)]
        o = [f.atom('O', 1.7 * i, 1.4, charge='2-') for i in range(3)]
        for i, m in enumerate(ms):
            f.bond(m, o[i], 0)
            f.bond(m, o[i + 1], 0)
    f = formula('praseodymium_oxide', 'Pr6O11', mr('praseodymium_oxide'))
    f.atom('Pr', 0, 0, charge='3+', count='2')
    f.atom('Pr', 2.1, 0, charge='4+', count='4')
    f.atom('O', 4.3, 0, charge='2-', count='11')
    f = formula('niobium_pentoxide', 'Nb2O5', mr('niobium_oxide'))
    f.atom('Nb', 0, 0, charge='5+', count='2')
    f.atom('O', 2.6, 0, charge='2-', count='5')
    for metal, symbol in (('lanthanum', 'La'), ('praseodymium', 'Pr'), ('neodymium', 'Nd'), ('samarium', 'Sm'),
                          ('gadolinium', 'Gd'), ('terbium', 'Tb'), ('dysprosium', 'Dy'), ('holmium', 'Ho'),
                          ('erbium', 'Er'), ('thulium', 'Tm'), ('ytterbium', 'Yb'), ('lutetium', 'Lu'),
                          ('yttrium', 'Y'), ('scandium', 'Sc')):
        f = formula(f'{metal}_chloride', symbol + 'Cl3 in H2O', fluids=mr(f'{metal}_liquor'))
        m = f.atom(symbol, 0, 0, charge='3+')
        for angle in (90, 210, 330):
            f.atom('Cl', *f.off(m, angle, 1.7), charge='-')
        f.sign('+', 2.6, 0)
        water_molecule(f, 4.1, -0.3)
    for metal, symbol in (('zirconium', 'Zr'), ('hafnium', 'Hf')):
        f = formula(f'{metal}yl_chloride', symbol + 'OCl2 in H2O', fluids=mr(f'{metal}_liquor'))
        m = f.atom(symbol, 0, 0, charge='2+')
        f.branch(m, 'O', 90, order=2)
        for angle in (210, 330):
            f.atom('Cl', *f.off(m, angle, 1.7), charge='-')
        f.sign('+', 2.6, 0)
        water_molecule(f, 4.1, -0.3)
        f = formula(f'{metal}_tetrachloride', symbol + 'Cl4', fluids=mr(f'{metal}_tetrachloride'))
        m = f.atom(symbol, 0, 0)
        for angle in (0, 90, 180, 270):
            f.branch(m, 'Cl', angle, 1.3)
    for metal, symbol in (('gadolinium', 'Gd'), ('terbium', 'Tb'), ('dysprosium', 'Dy'), ('holmium', 'Ho'),
                          ('erbium', 'Er'), ('lutetium', 'Lu'), ('yttrium', 'Y'), ('scandium', 'Sc')):
        f = formula(f'{metal}_fluoride', symbol + 'F3', mr(f'{metal}_fluoride'))
        m = f.atom(symbol, 0, 0, charge='3+')
        for angle in (90, 210, 330):
            f.atom('F', *f.off(m, angle, 1.7), charge='-')
    f = formula('thorium_fluoride', 'ThF4', mr('thorium_fluoride'))
    m = f.atom('Th', 0, 0, charge='4+')
    for angle in (0, 90, 180, 270):
        f.atom('F', *f.off(m, angle, 1.7), charge='-')
    f = formula('fluoroniobic_acid', 'H2NbOF5 in H2O', fluids=mr('niobium_liquor'))
    f.atom('H', 0, 0, charge='+', count='2')
    nb = f.atom('Nb', 3.0, 0, charge='2-')
    f.branch(nb, 'O', 90, order=2)
    for angle in (150, 210, 270, 330, 30):
        f.branch(nb, 'F', angle)
    f.sign('+', 4.9, 0)
    water_molecule(f, 6.4, -0.3)
    for name, cation, fluids, items in (('fluorotantalic_acid', 'H', mr('tantalum_liquor'), ()),
                                        ('potassium_heptafluorotantalate', 'K', (), mr('potassium_tantalum_fluoride'))):
        f = formula(name, cation + '2TaF7' + (' in H2O' if fluids else ''), items, fluids)
        f.atom(cation, 0, 0, charge='+', count='2')
        ta = f.atom('Ta', 3.2, 0, charge='2-')
        for i in range(7):
            f.branch(ta, 'F', 90 + i * 360 / 7, 1.2)
        if fluids:
            f.sign('+', 5.3, 0)
            water_molecule(f, 6.8, -0.3)
    f = formula('cyclohexanecarboxylic_acid', 'C6H11COOH', fluids=mr('naphthenic_acid'))
    naphthenic(f, 0, 0)
    f = formula('sodium_cyclohexanecarboxylate', 'C6H11COONa in H2O', fluids=mr('naphthenic_soap'))
    naphthenic(f, 0, 0, salt=True)
    f.atom('Na', 2.3, -2.5, charge='+')
    f.sign('+', 2.4, 0)
    water_molecule(f, 3.9, -0.3)
    f = formula('extractant', 'C6H11COOH in C12H26', fluids=mr('extractant'))
    naphthenic(f, 0, 0)
    f.sign('+', 2.0, 0)
    alkane_chain(f, 12, 3.0, 0.25)

    # what the rare earths are for (0.130.0, gen_rare_earth_uses): the magnets' alloys as their main phases, Nd2Fe14B
    # (its dysprosium grade is the same with some Dy in, so has none written) and Sm2Co17, the alloy, its powder and
    # the pressed magnet alike; yttria; witherite and tenorite; and YBCO, a third of whose copper is Cu3+, so its seven
    # oxygens balance
    for name, text, parts in (('neodymium_iron_boron', 'Nd2Fe14B', (('Nd', '2'), ('Fe', '14'), ('B', None))),
                              ('samarium_cobalt', 'Sm2Co17', (('Sm', '2'), ('Co', '17')))):
        kind = 'neodymium' if name.startswith('neodymium') else 'samarium_cobalt'
        f = formula(name, text, mr(f'{kind}_magnet_alloy', f'{kind}_magnet_powder', f'pressed_{kind}_magnet'))
        for i, (symbol, count) in enumerate(parts):
            f.atom(symbol, 2.2 * i, 0, count=count)
    f = formula('yttria', 'Y2O3', mr('yttria'))
    ys = [f.atom('Y', 0.85 + 1.7 * i, 0, charge='3+') for i in range(2)]
    o = [f.atom('O', 1.7 * i, 1.4, charge='2-') for i in range(3)]
    for i, y in enumerate(ys):
        f.bond(y, o[i], 0)
        f.bond(y, o[i + 1], 0)
    f = formula('barium_carbonate', 'BaCO3', mr('barium_carbonate'))
    f.atom('Ba', 0, 0, charge='2+')
    c = f.atom('C', 2.8, 0.2)
    f.branch(c, 'O', 90, order=2)
    for angle in (210, 330):
        f.branch(c, 'O', angle, charge='-')
    f = formula('copper_oxide', 'CuO', mr('copper_oxide'))
    f.bond(f.atom('Cu', 0, 0, charge='2+'), f.atom('O', 1.8, 0, charge='2-'), 0)
    f = formula('ybco', 'YBa2Cu3O7', mr('ybco'))
    f.atom('Y', 0, 0, charge='3+')
    f.atom('Ba', 1.9, 0, charge='2+', count='2')
    f.atom('Cu', 4.0, 0, charge='2+', count='2')
    f.atom('Cu', 6.1, 0, charge='3+')
    f.atom('O', 8.0, 0, charge='2-', count='7')

    # uranium and what decays out of it (0.131.0, gen_uranium): uraninite as the dioxide it is, which hydrogen takes
    # yellowcake to too; carnotite with its uranium as the uranyl ion; yellowcake as sodium diuranate; green salt; the
    # uranium liquor as uranyl sulfate in water, O=U=O drawn straight as the ion is; the radium-barium chlorides as the
    # two chlorides they hold, radium chloride, and in water; the liquors the bank finds as the chlorides in water, and
    # the fluorides calcium takes to the metal; sodium iodide, the scintillation crystal too (its thallium a trace)
    f = formula('uranium_dioxide', 'UO2', mr('uraninite', 'uranium_dioxide'))
    u = f.atom('U', 0, 0, charge='4+')
    for x in (-1.7, 1.8):
        f.bond(u, f.atom('O', x, 0, charge='2-'), 0)
    f = formula('carnotite', 'K2(UO2)2(VO4)2', mr('carnotite'))
    f.atom('K', 0, 0, charge='+', count='2')
    f.atom('UO2', 2.4, 0, charge='2+', count='2')
    f.atom('VO4', 5.4, 0, charge='3-', count='2')
    f = formula('sodium_diuranate', 'Na2U2O7', mr('yellowcake'))
    f.atom('Na', 0, 0, charge='+', count='2')
    f.atom('U2O7', 2.6, 0, charge='2-')
    for name, symbol, items in (('green_salt', 'U', mr('green_salt')),
                                ('protactinium_fluoride', 'Pa', mr('protactinium_fluoride'))):
        f = formula(name, symbol + 'F4', items)
        m = f.atom(symbol, 0, 0, charge='4+')
        for angle in (0, 90, 180, 270):
            f.atom('F', *f.off(m, angle, 1.7), charge='-')
    f = formula('actinium_fluoride', 'AcF3', mr('actinium_fluoride'))
    m = f.atom('Ac', 0, 0, charge='3+')
    for angle in (90, 210, 330):
        f.atom('F', *f.off(m, angle, 1.7), charge='-')
    f = formula('uranyl_sulfate', 'UO2SO4 in H2O', fluids=mr('uranium_liquor'))
    u = f.atom('U', 0, 0, charge='2+')
    for angle in (90, 270):
        f.branch(u, 'O', angle, order=2)
    f.atom('SO4', 1.9, 0, charge='2-')
    f.sign('+', 3.5, 0)
    water_molecule(f, 5.0, -0.3)
    f = formula('radium_barium_chloride', 'BaCl2 + RaCl2', mr(
        'radium_barium_chloride', 'enriched_radium_barium_chloride', 'concentrated_radium_barium_chloride'))
    for x, symbol in ((0, 'Ba'), (3.0, 'Ra')):
        m = f.atom(symbol, x, 0, charge='2+')
        for angle in (90, 270):
            f.atom('Cl', *f.off(m, angle, 1.7), charge='-')
    f.sign('+', 1.5, 0)
    f = formula('radium_chloride', 'RaCl2', mr('radium_chloride'))
    m = f.atom('Ra', 0, 0, charge='2+')
    for angle in (0, 180):
        f.atom('Cl', *f.off(m, angle, 1.7), charge='-')
    f = formula('radium_chloride_solution', 'RaCl2 in H2O', fluids=mr('radium_solution'))
    m = f.atom('Ra', 0, 0, charge='2+')
    for angle in (90, 270):
        f.atom('Cl', *f.off(m, angle, 1.7), charge='-')
    f.sign('+', 1.6, 0)
    water_molecule(f, 3.1, -0.3)
    for name, symbol, n in (('protactinium_chloride', 'Pa', 5), ('actinium_chloride', 'Ac', 3)):
        f = formula(name, f'{symbol}Cl{n} in H2O', fluids=mr(f'{name.split("_")[0]}_liquor'))
        m = f.atom(symbol, 0, 0, charge=f'{n}+')
        for i in range(n):
            f.atom('Cl', *f.off(m, 90 + i * 360 / n, 1.7), charge='-')
        f.sign('+', 2.6, 0)
        water_molecule(f, 4.1, -0.3)
    f = formula('sodium_iodide', 'NaI', mr('sodium_iodide', 'scintillation_crystal'))
    f.bond(f.atom('Na', 0, 0, charge='+'), f.atom('I', 1.8, 0, charge='-'), 0)

    # the graphite pile (0.132.0, gen_pile): boron carbide; the fluorides calcium, barium and lithium take to the
    # metals, neptunium's and plutonium's the tetrafluorides, the rest trifluorides; ammonium pertechnetate; the element
    # liquors the bank parts out, as nitrates in nitric acid (neptunium as the neptunyl ion), technetium as pertechnetic
    # acid
    f = formula('boron_carbide', 'B4C', mr('boron_carbide'))
    f.atom('B4C', 0, 0)
    for name, symbol in (('neptunium_fluoride', 'Np'), ('plutonium_fluoride', 'Pu')):
        f = formula(name, symbol + 'F4', mr(name))
        m = f.atom(symbol, 0, 0, charge='4+')
        for angle in (0, 90, 180, 270):
            f.atom('F', *f.off(m, angle, 1.7), charge='-')
    for name, symbol in (('americium_fluoride', 'Am'), ('curium_fluoride', 'Cm'), ('promethium_fluoride', 'Pm'),
                         ('berkelium_fluoride', 'Bk'), ('californium_fluoride', 'Cf')):
        f = formula(name, symbol + 'F3', mr(name))
        m = f.atom(symbol, 0, 0, charge='3+')
        for angle in (90, 210, 330):
            f.atom('F', *f.off(m, angle, 1.7), charge='-')
    f = formula('ammonium_pertechnetate', 'NH4TcO4', mr('ammonium_pertechnetate'))
    f.atom('NH4', 0, 0, charge='+')
    f.atom('TcO4', 2.4, 0, charge='-')
    f = formula('pertechnetic_acid', 'HTcO4 in H2O', fluids=mr('technetium_liquor'))
    f.atom('H', 0, 0, charge='+')
    f.atom('TcO4', 1.8, 0, charge='-')
    f.sign('+', 3.4, 0)
    water_molecule(f, 4.9, -0.3)
    # plutonium-238's liquor, parted from neptunium targets (0.133.0, gen_pile_uses), is the same nitrate
    f = formula('plutonium_nitrate', 'Pu(NO3)4 in H2O', fluids=mr('plutonium_liquor', 'plutonium_238_liquor'))
    f.atom('Pu', 0, 0, charge='4+')
    f.atom('NO3', 2.0, 0, charge='-', count='4')
    f.sign('+', 3.8, 0)
    water_molecule(f, 5.3, -0.3)
    f = formula('neptunyl_nitrate', 'NpO2NO3 in H2O', fluids=mr('neptunium_liquor'))
    f.atom('NpO2', 0, 0, charge='+')
    f.atom('NO3', 2.6, 0, charge='-')
    f.sign('+', 4.0, 0)
    water_molecule(f, 5.5, -0.3)
    for e, symbol in (('promethium', 'Pm'), ('americium', 'Am'), ('curium', 'Cm'), ('berkelium', 'Bk'),
                      ('californium', 'Cf'), ('einsteinium', 'Es'), ('fermium', 'Fm')):
        f = formula(f'{e}_nitrate', f'{symbol}(NO3)3 in H2O', fluids=mr(f'{e}_liquor'))
        f.atom(symbol, 0, 0, charge='3+')
        f.atom('NO3', 2.0, 0, charge='-', count='3')
        f.sign('+', 3.8, 0)
        water_molecule(f, 5.3, -0.3)

    # materials of one element showed the symbol alone, in its colour (Taran, 0.26.0), until 0.118.0 drew their Bohr
    # models instead: what is each element on its own is elements.WHAT now, written as tags by gen_elements

    for name, f in formulas.items():
        write_json(asset('formulas', name + '.json'), f.json())
    gen_formula_font()


# The small digits and signs written in subscripts, charges and counts: 3 by 5 pixels, so they stay crisp at every GUI
# scale where Minecraft's own font scaled down would not.
SMALL_GLYPHS = {
    '0': ['###', '#.#', '#.#', '#.#', '###'],
    '1': ['.#.', '##.', '.#.', '.#.', '###'],
    '2': ['###', '..#', '###', '#..', '###'],
    '3': ['###', '..#', '.##', '..#', '###'],
    '4': ['#.#', '#.#', '###', '..#', '..#'],
    '5': ['###', '#..', '###', '..#', '###'],
    '6': ['###', '#..', '###', '#.#', '###'],
    '7': ['###', '..#', '..#', '.#.', '.#.'],
    '8': ['###', '#.#', '###', '#.#', '###'],
    '9': ['###', '#.#', '###', '..#', '###'],
    '+': ['...', '.#.', '###', '.#.', '...'],
    '-': ['...', '...', '###', '...', '...'],
    'n': ['...', '##.', '#.#', '#.#', '#.#'],
}


def gen_formula_font():
    chars = ''.join(SMALL_GLYPHS)
    img = Image.new('RGBA', (4 * len(chars), 5), (0, 0, 0, 0))
    for i, ch in enumerate(chars):
        for y, row in enumerate(SMALL_GLYPHS[ch]):
            for x, px in enumerate(row):
                if px == '#':
                    img.putpixel((4 * i + x, y), (255, 255, 255, 255))
    save_png(img, asset('textures', 'font', 'formula_small.png'))
    write_json(asset('font', 'formula_small.json'), {'providers': [
        {'type': 'bitmap', 'file': 'esoterra_core:font/formula_small.png', 'height': 5, 'ascent': 5, 'chars': [chars]}]})


# ------------------------------------------------------------------------------------------------ ponder pause button
def gen_ponder_pause():
    """The pause button on Ponder's scenes (0.28.0): a pause sign while the scene plays and a play sign while it is
    paused, side by side, drawn the way Ponder draws its own buttons' icons: light grey, over a darker copy one pixel
    lower that shows under it."""
    glyph, shade = (226, 226, 226, 255), (142, 142, 142, 255)
    pause = {(x, y) for y in range(3, 12) for x in (*range(4, 7), *range(9, 12))}
    play = {(x, y) for y in range(3, 12) for x in range(6, 11 - abs(y - 7))}
    img = Image.new('RGBA', (32, 16), (0, 0, 0, 0))
    for u, pixels in ((0, pause), (16, play)):
        for x, y in pixels:
            img.putpixel((u + x, y + 1), shade)
        for x, y in pixels:
            img.putpixel((u + x, y), glyph)
    save_png(img, asset('textures', 'gui', 'ponder_pause.png'))


# ------------------------------------------------------------------------------------------------ the glass lab
# Stage 1 of the distillation design (/mnt/project-files/design/distillation.md): the glass lab still and bench, the
# wash, wood spirit and coal tar split by boiling point, and Bakelite from phenol and formaldehyde.

LAB_PIECES = ['round_flask', 'glass_column', 'still_head', 'coil_condenser', 'cow_receiver', 'hot_tube',
              'settling_flask', 'separating_funnel']
# the new powders and flakes, drawn in gen_chem_items
LAB_POWDERS = ('naphthalene', 'kelp_ash', 'soda_ash', 'quicklime', 'slaked_lime', 'chalk')


def lab_glass_texture(seed, cracked=False):
    """Clear lab glass: barely there, a cool tint, inside a white line round all four edges, a touch brighter along
    the top and left where it catches the light. Kept thin (Taran, 2026-11-29: more see-through) so a flask reads as
    glass with what is in it showing, not as a milky box; the lines (Taran, 2026-11-30: "white lines around glassware
    to highlight its shape") are what show its shape. glass_frames lays the lines along the shape's outer edges,
    taking the texture's corners, and its middle where a face runs on without one, so a face shows those parts only;
    the glint it puts in a face's top-left corner, as vanilla's glass has, is the top-left pixel's white. Cracked,
    white fractures run in from each corner and out from the middle, so any face shows some."""
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            col, a = (0xDC, 0xEC, 0xF4), 18
            if x == 0 or y == 0:
                col, a = (0xFF, 0xFF, 0xFF), 150
            elif x == 15 or y == 15:
                col, a = (0xFF, 0xFF, 0xFF), 115
            img.putpixel((x, y), col + (a,))
    if cracked:
        rnd = random.Random(seed)
        starts = [(1.5, 1.5, 45), (14.5, 1.5, 135), (1.5, 14.5, -45), (14.5, 14.5, -135)]
        starts += [(8 + rnd.uniform(-1, 1), 8 + rnd.uniform(-1, 1), a) for a in (20, 110, 200, 290)]
        for x, y, angle in starts:
            angle = math.radians(angle + rnd.uniform(-15, 15))
            for _ in range(rnd.randint(4, 6)):
                if 1 <= x < 15 and 1 <= y < 15:
                    img.putpixel((int(x), int(y)), (0xFF, 0xFF, 0xFF, 225))
                angle += rnd.uniform(-0.5, 0.5)
                x, y = x + math.cos(angle), y + math.sin(angle)
    return img


def retort_stand_texture(seed):
    """A retort stand's black-painted cast iron, a little worn."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            g = clamp(46 + rnd.uniform(-7, 7) - (x + y) * 0.6)
            if rnd.random() < 0.04:
                g = clamp(g + 30)
            img.putpixel((x, y), (g, g, clamp(g + 3), 255))
    return img


def lab_coil_texture():
    """The glass coil inside a condenser, seen through its water jacket: turns running round it."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if (y + x // 4) % 4 == 0:
                img.putpixel((x, y), (0xE6, 0xF2, 0xFA, 150))
            elif (y + x // 4) % 4 == 1:
                img.putpixel((x, y), (0xA8, 0xBC, 0xC8, 92))
    return img


def thermometer_texture():
    """A thermometer: a glass tube with its red column up the middle."""
    img = Image.new('RGBA', (16, 16), (0xEC, 0xF4, 0xF8, 120))
    for y in range(16):
        for x in (7, 8):
            img.putpixel((x, y), (0xC8, 0x1E, 0x1E, 255) if y >= 3 else (0xF4, 0xF8, 0xFA, 150))
    return img


def copper_mesh_texture():
    """Copper nuggets drawn into wire and woven into a small square of mesh."""
    base, dark, light = (0xC8, 0x6C, 0x44), (0x7C, 0x3C, 0x24), (0xF4, 0xB0, 0x88)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(2, 14):
        for x in range(2, 14):
            on_x, on_y = (x - 2) % 3 == 0, (y - 2) % 3 == 0
            if on_x or on_y:
                col = light if (on_x and on_y and (x + y) % 2 == 0) else base
                if x == 13 or y == 13:
                    col = dark
                img.putpixel((x, y), col + (255,))
    return img


def lab_box(frm, to, tex, skip=()):
    return box(frm, to, all_faces(tex, skip))


# a lab bench's rod, a pixel and a half square up the back (south-east) corner of its base, and the middle of it, where
# its clamps' arms run in
ROD = (12.5, 14)
ROD_MID = sum(ROD) / 2
# a coil condenser lying from a still head's arm is tilted this far about its middle, its high end toward where it faces
STILL_TILT = 22.5


def retort_rod():
    """A lab bench's rod up the back (south-east) corner of its base. It has no bottom: it stands either on the base,
    whose corner is left out round it, or on the rod of the bench below."""
    return [lab_box([ROD[0], 0, ROD[0]], [ROD[1], 16, ROD[1]], '#stand', skip=('down',))]


def ring_clamp(y, half):
    """A clamp gripping glass 8 +/- half pixels across all round (Taran, 2026-11-30: "The stand should touch whatever
    it's holding"): a ring half a pixel thick and a pixel deep from y, hard against the glass, and its arm out to the
    rod, turned 45 degrees, from the ring's back corner, where its end lies hidden, into the rod's middle. The arm is a
    little slimmer than the ring, so where it runs into the ring none of its faces lies in the ring's."""
    i0, i1 = 8 - half, 8 + half
    o0, o1 = i0 - 0.5, i1 + 0.5
    t, s = y + 1, '#stand'
    ring = [lab_box([o0, y, o0], [o1, t, i0], s), lab_box([o0, y, i1], [o1, t, o1], s),
            lab_box([o0, y, i0], [i0, t, i1], s), lab_box([i1, y, i0], [o1, t, i1], s)]
    mid, reach = tidy((i1 + ROD_MID) / 2), (ROD_MID - i1) * math.sqrt(2) / 2
    arm = lab_box([tidy(mid - reach), y + 0.125, mid - 0.375], [tidy(mid + reach), t - 0.125, mid + 0.375], s)
    arm['rotation'] = {'origin': [mid, y, mid], 'axis': 'y', 'angle': -45}
    return ring + [arm]


def stub_clamp(along, y, reach):
    """A clamp's arm straight out of the rod to glass whose side is `reach` in from the block's west (along x) or north
    (along z) edge, a pixel square with its bottom at y: for glass that runs past the rod, as a hot tube does."""
    lo, hi = ROD_MID - 0.5, ROD_MID + 0.5
    if along == 'x':
        return lab_box([reach, y, lo], [ROD[0], y + 1, hi], '#stand')
    return lab_box([lo, y, reach], [hi, y + 1, ROD[0]], '#stand')


def still_condenser_clamp(facing):
    """The clamp of a coil condenser lying from a still head's arm, which runs past the rod tilted: a stub out to its
    jacket's side (x 5 to 11, turned with it), at the height the jacket's middle is where the stub meets it, higher
    where the condenser's high end is."""
    rise = (ROD_MID - 8) * math.tan(math.radians(STILL_TILT))
    y = 7 + (rise if facing in ('south', 'east') else -rise)
    return stub_clamp('x' if facing in ('north', 'south') else 'z', tidy(y - 0.5), 11)


def bench_parts():
    """What a lab bench adds to each piece set in it (LabGlassBlock.BENCH; Taran, 2026-11-30): its rod, never turned
    whatever way the glass faces, so the rods of stacked benches run on into one, and a clamp gripping the glass at the
    piece's height: a ring round a neck, or round the body where the piece is no wider, its arm out to the rod; a stub
    out to the side of glass running past the rod. The separating funnel sits in its ring by its bottom collar."""
    parts = {
        'empty': ring_clamp(12, 1.5),
        'round_flask': ring_clamp(12, 1.5),
        'settling_flask': ring_clamp(12, 2),
        'glass_column': ring_clamp(8, 2),
        'still_head': ring_clamp(11, 1.5),
        'coil_condenser': ring_clamp(9, 3),
        'cow_receiver': ring_clamp(13, 1.5),
        # out to the tube's side, which runs along x or z
        'hot_tube_x': [stub_clamp('z', 9, 11)],
        'hot_tube_z': [stub_clamp('x', 9, 11)],
        'separating_funnel': ring_clamp(4, 3),
        # the hand flask (gen_flasks), a pixel up on its bench's base
        'flask': ring_clamp(11, 1.25),
    }
    for facing in ('north', 'east', 'south', 'west'):
        parts['coil_condenser_still_' + facing] = [still_condenser_clamp(facing)]
    return {name: retort_rod() + clamp for name, clamp in parts.items()}


def bench_base():
    """A lab bench's base: a plate of Create's andesite casing twelve pixels square under the glass, drawn as a whole
    casing that size (lab_bench_base_texture; Taran, 2026-11-30: "The base should be smaller than a block with a
    smaller texture to fit"). Only the lowest of stacked benches has one ("a base that's textured like andesite casing
    unless it's placed on top of another bench"). Its corner under the rod is left out, so the rod runs down past it
    with none of their sides in one plane; its underside is a sheet 0.1 below the block's, as the glass standing on it
    has its own undersides at 0, and two faces in one plane flicker."""
    c, lo, hi, r = '#casing', 2, 14, ROD[0]

    def faces(*names):
        return {d: face(c) for d in names}
    return [box([lo, 0, lo], [hi, 1, r], faces('north', 'east', 'west', 'up')),
            box([lo, 0, r], [r, 1, hi], faces('south', 'west', 'up')),
            box([lo, -0.1, lo], [hi, -0.1, hi], {'down': face(c, 'down')})]


# a bench hanging from the one beside it: the height of the bar across to that bench's rod, and of the boss head that
# clamps the bar to its own rod, above every clamp a piece has
HANG_BAR = (14.25, 15.25)
BOSS_HEAD = (13.75, 15.75)
HANG_SIDES = ('north', 'east', 'south', 'west')


def bench_hang(side):
    """A lab bench with nothing under it, hanging from the bench on its `side` (BenchSupport.HANG; Taran, 2026-11-30:
    "make a bench placed on the side of another bench connect horizontally and not have a base"): a bar a pixel square
    from the middle of its rod straight across to the middle of that bench's, the rods of every bench standing in one
    corner, so the bar runs on past its own block, and a boss head a pixel wider than the rod all round clamping the
    bar to it, as a lab lattice is clamped; a cap closes its rod's foot, which hangs over nothing. Both ends of the bar
    lie hidden in rods, so it has no ends drawn, and its long faces take a strip of the stand's texture, as it runs
    past the block's edge where the texture would run out."""
    s, lo, hi = '#stand', ROD_MID - 0.5, ROD_MID + 0.5
    far = ROD_MID + (16 if side in ('east', 'south') else -16)
    a, b = sorted((ROD_MID, far))
    along_x = {'texture': s, 'uv': [0, 4, 16, 5]}
    across = {'texture': s, 'uv': [4, 0, 5, 16]}
    if side in ('east', 'west'):
        bar = box([a, HANG_BAR[0], lo], [b, HANG_BAR[1], hi],
                  {d: dict(along_x) for d in ('north', 'south', 'up', 'down')})
    else:
        bar = box([lo, HANG_BAR[0], a], [hi, HANG_BAR[1], b],
                  {'east': dict(along_x), 'west': dict(along_x), 'up': dict(across), 'down': dict(across)})
    r0, r1 = ROD_MID - 1.25, ROD_MID + 1.25
    boss = lab_box([r0, BOSS_HEAD[0], r0], [r1, BOSS_HEAD[1], r1], s)
    cap = box([ROD[0], 0, ROD[0]], [ROD[1], 0, ROD[1]], {'down': face(s)})
    return [bar, boss, cap]


def lab_bench_base_texture():
    """Create's andesite casing redrawn twelve pixels square for the lab bench's base: its frame's two rings a pixel
    each, as Create's are, and its boards taken a pixel in two, each kept pixel Create's own nearest one, so it is the
    same casing smaller, three boards and all. It lies where the base's top and underside fall on the sheet (2 to 14);
    the base's sides, a pixel high, take the bottom row, the frame's outer edge. Round it, each pixel repeats the
    nearest edge, so nothing else creeps in as the sheet shrinks with distance."""
    import gen_colours
    src = gen_colours.texture('create:block/andesite_casing').load()
    pick = [0, 1, 2, 4, 5, 7, 8, 10, 11, 13, 14, 15]

    def at(n):
        return pick[min(11, max(0, n - 2))]
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = src[at(x), at(y) if y < 15 else 0]
    return img


def cut_corners(lo, y0, hi, y1, cut, tex):
    """A box lo to hi square from y0 to y1 with its four upright corners cut away `cut` pixels each way, as three boxes
    side by side: rounder, and clear of a lab bench's rod in its back corner."""
    a, b = lo + cut, hi - cut
    return [lab_box([lo, y0, a], [hi, y1, b], tex), lab_box([a, y0, lo], [b, y1, a], tex),
            lab_box([a, y0, b], [b, y1, hi], tex)]


def lab_models():
    """Each piece of lab glass as elements, in #glass (and #stand for its iron fittings), facing north where it faces.
    The rod and clamps it stands in are the lab bench's (bench_parts): the wide flasks have their corners cut, so the
    rod stands clear of them."""
    g = '#glass'
    m = {}
    # stacked rather than overlapped, so no wall stands inside another
    m['round_flask'] = [lab_box([4, 0.5, 4], [12, 2.5, 12], g)] + cut_corners(3, 2.5, 13, 7.5, 1, g) + [
        lab_box([4, 7.5, 4], [12, 9.5, 12], g), lab_box([6.5, 9.5, 6.5], [9.5, 16, 9.5], g)]
    m['glass_column'] = [lab_box([6, 0, 6], [10, 16, 10], g), lab_box([5.5, 4, 5.5], [10.5, 5, 10.5], g),
                         lab_box([5.5, 11, 5.5], [10.5, 12, 10.5], g)]
    m['still_head'] = [lab_box([5, 0, 5], [11, 10, 11], g), lab_box([6.5, 10, 6.5], [9.5, 13, 9.5], g),
                       lab_box([7.5, 10, 7.5], [8.5, 16, 8.5], '#thermometer'),
                       lab_box([6.5, 5, 0], [9.5, 8, 5], g)]
    jacket = [lab_box([5, 4, 0], [11, 10, 16], g), lab_box([6.5, 5.5, 0], [9.5, 8.5, 16], '#coil')]
    m['coil_condenser_still'] = (
        [dict(e, rotation={'origin': [8, 7, 8], 'axis': 'x', 'angle': 22.5}) for e in jacket]
        + [lab_box([7, 0, 12.5], [9, 4, 14.5], g), lab_box([7, 10, 2], [9, 13, 4], g),
           lab_box([7, 1, 9.5], [9, 3.5, 11.5], g)])
    upright = [lab_box([5, 0, 5], [11, 16, 11], g), lab_box([6.5, 0, 6.5], [9.5, 16, 9.5], '#coil'),
               lab_box([11, 2, 7], [13, 4, 9], g), lab_box([3, 12, 7], [5, 14, 9], g)]
    m['coil_condenser_upright'] = upright
    m['coil_condenser_basin'] = upright + [lab_box([6.5, 2, 0], [9.5, 5, 5], g)]
    flasks = []
    for dx, dz in ((0, -1), (1, 0), (0, 1), (-1, 0)):
        cx, cz = 8 + 4.5 * dx, 8 + 4.5 * dz
        flasks += [lab_box([cx - 2.5, 0.5, cz - 2.5], [cx + 2.5, 7, cz + 2.5], g),
                   lab_box([min(8, cx) - 1, 7, min(8, cz) - 1], [max(8, cx) + 1, 9, max(8, cz) + 1], g)]
    m['cow_receiver'] = flasks + [lab_box([5, 8, 5], [11, 11, 11], g), lab_box([6.5, 11, 6.5], [9.5, 16, 9.5], g),
                                  lab_box([7.25, 7, 7.25], [8.75, 8, 8.75], g)]
    m['hot_tube'] = [lab_box([0, 6, 5], [16, 12, 11], g), lab_box([7, 0, 7], [9, 6, 9], '#stand'),
                     lab_box([5, 5, 6], [11, 6, 10], '#stand')]
    # its wide bottom half a pixel in from a lab bench's base's edge, so their sides never lie in one plane
    m['settling_flask'] = cut_corners(2.5, 0.5, 13.5, 6.5, 1, g) + [lab_box([4, 6.5, 4], [12, 10, 12], g),
                                                                    lab_box([6, 10, 6], [10, 16, 10], g)]
    m['separating_funnel'] = [lab_box([4, 5, 4], [12, 13, 12], g), lab_box([5, 4, 5], [11, 5, 11], g),
                              lab_box([5, 13, 5], [11, 14, 11], g),
                              lab_box([7.5, 0, 7.5], [8.5, 4, 8.5], g), lab_box([6, 1.5, 7.5], [10, 2.5, 8.5], '#stand'),
                              lab_box([6.5, 14, 6.5], [9.5, 16, 9.5], '#stand')]
    return {name: glass_frames(drop_hidden_faces(elements)) for name, elements in m.items()}


def drop_hidden_faces(elements):
    """Drops every face of a box that lies wholly inside another box of the same stuff (glass in glass, iron in
    iron) or inside the stand's iron, so looking through a piece shows its outer wall once, not each box's wall
    stacked up. The coil and thermometer inside the glass keep theirs. Turned boxes are left as they are."""
    axes = {'west': 0, 'east': 0, 'down': 1, 'up': 1, 'north': 2, 'south': 2}

    def holds(other, lo, hi):
        return all(other['from'][k] <= lo[k] and hi[k] <= other['to'][k] for k in range(3))

    out = []
    for i, e in enumerate(elements):
        if 'rotation' in e:
            out.append(e)
            continue
        faces = {}
        for d, f in e['faces'].items():
            lo, hi = list(e['from']), list(e['to'])
            k = axes[d]
            if d in ('east', 'up', 'south'):
                lo[k] = hi[k]
            else:
                hi[k] = lo[k]
            hidden = any(j != i and 'rotation' not in o and holds(o, lo, hi)
                         and ({f['texture'], '#stand'} & {of['texture'] for of in o['faces'].values()})
                         for j, o in enumerate(elements))
            if not hidden:
                faces[d] = f
        if faces:
            out.append(dict(e, faces=faces))
    return out


# for each direction: the axis a face looks along, whether it is the box's far side on it, and the axes its texture's
# columns and rows run along, each with whether they run against the axis (as Minecraft works out a face's UV when the
# model names none: north faces read right to left in x, every side top to bottom in y, and so on)
FACE_AXES = {
    'down': (1, False, 0, False, 2, True),
    'up': (1, True, 0, False, 2, False),
    'north': (2, False, 0, True, 1, True),
    'south': (2, True, 0, False, 1, True),
    'west': (0, False, 2, False, 1, True),
    'east': (0, True, 2, True, 1, True),
}


def glass_frames(elements, glass=('#glass',)):
    """Lays lab glass's white lines along the outer edges of the glass's shape, and glints in its faces' corners, as
    vanilla's glass has (Taran, 2026-11-30: "white lines around glassware to highlight its shape", then "just enough
    white lines to outline each piece's shape and put some pixels in some of the corners so it reads as Minecraft
    glass"). A face that names no UV shows the part of the texture its place on the block covers, so a small box's faces
    seldom reach the lines round the texture's edge. Here the glass faces lying in each plane are taken together, less
    what other boxes cover, and cut into pieces whose UVs are chosen edge by edge: a piece whose edge is an outer edge
    of the shape, with no glass past it in the plane and none running on through the plane, takes the texture's line
    there, and every other edge takes none. So each outer edge is drawn once on each of the two faces that meet at it,
    one pixel wide however big its faces, and the seams between a piece's boxes, the creases where a box stands on or
    runs into another (the neck on a flask's shoulder, the receiver's arms into its hub) and the holes where something
    covers the glass have no lines.

    What isn't glass (the stand's iron, the coil, a cork) covers glass without lines round it, and so does a box that
    isn't glass with a face of its own flush in the plane (the coil's end, the stand's ring round a stem), as two faces
    in one plane flicker. Turned boxes are framed each on their own. A box's side and top faces take a glint
    (glass_glints) in their top-left corner, where both edges there are outer edges from the corner to the glint's
    end and the glint lies wholly on glass the face shows. Lines and glints are unshaded, as a highlight is; each piece
    is a flat element with one face."""

    out = []
    groups = {}
    for i, e in enumerate(elements):
        rest = {d: f for d, f in e['faces'].items() if f['texture'] not in glass}
        if rest:
            out.append(dict(e, faces=rest))
        for d, f in e['faces'].items():
            if f['texture'] in glass:
                k, far, ua, _, va, _ = FACE_AXES[d]
                plane = e['to'][k] if far else e['from'][k]
                groups.setdefault((d, plane, f['texture'], i if 'rotation' in e else None), []).append(
                    (e['from'][ua], e['from'][va], e['to'][ua], e['to'][va]))
    still = [e for e in elements if 'rotation' not in e]

    def inside(r, a, b):
        return r[0] < a < r[2] and r[1] < b < r[3]

    for (d, plane, tex, turned), rects in groups.items():
        k, far, ua, uflip, va, vflip = FACE_AXES[d]
        rests, cuts = [], []  # boxes covering the face, and glass running on through its plane
        # a turned box is framed on its own, but what isn't glass, turned with it, can still lie flush in its face
        flush_only = turned is not None
        near = still if not flush_only else [o for o in elements if o.get('rotation') == elements[turned]['rotation']]
        for o in near:
            lo, hi = o['from'][k], o['to'][k]
            r = (o['from'][ua], o['from'][va], o['to'][ua], o['to'][va])
            is_glass = any(f['texture'] in glass for f in o['faces'].values())
            if not flush_only and lo < plane < hi and is_glass:
                cuts.append(r)
            elif not flush_only and (lo < plane < hi or lo < hi and plane == (lo if far else hi)):
                rests.append(r)
            elif lo < hi and plane == (hi if far else lo) and not is_glass:
                # a box whose own face lies in the plane, facing the same way (the coil's end in the condenser's top,
                # the stand's ring round the funnel's stem): it shows there, and glass over it would flicker with it
                rests.append(r)

        def state(a, b):
            """What the plane holds at a point: 'glass' where a face shows, 'covered' where a box covers the face or
            glass runs on through the plane (an edge here is a crease), and 'none' where there's neither, past the
            shape's outer edge."""
            if any(inside(r, a, b) for r in cuts):
                return 'covered'
            if any(inside(r, a, b) for r in rects):
                return 'covered' if any(inside(r, a, b) for r in rests) else 'glass'
            return 'none'

        glints = []
        if d != 'down':
            for r in rects:
                w, h = r[2] - r[0], r[3] - r[1]
                for marks in glass_glints(w, h):
                    # each mark is a pixel counted from the texture's top-left, which lies at the high end of an axis
                    # it runs against
                    def low(u, v):
                        return r[2] - u - 1 if uflip else r[0] + u, r[3] - v - 1 if vflip else r[1] + v
                    cells = [low(u, v) for u, v in marks]
                    past_a = r[2] + EDGE if uflip else r[0] - EDGE
                    past_b = r[3] + EDGE if vflip else r[1] - EDGE
                    quarters = (0.25, 0.75)
                    # on glass the face shows, in a corner whose two edges are outer edges from the corner to the
                    # glint's end; kept a pixel in from the face's edges, a glint never takes a line's place
                    if (all(state(a + da, b + db) == 'glass' for a, b in cells for da in quarters for db in quarters)
                            and all(state(past_a, low(0, v)[1] + db) == 'none'
                                    for v in range(max(v for _, v in marks) + 1) for db in quarters)
                            and all(state(low(u, 0)[0] + da, past_b) == 'none'
                                    for u in range(max(u for u, _ in marks) + 1) for da in quarters)
                            and not any(abs(a - ga) < 1 and abs(b - gb) < 1 for a, b in cells for ga, gb in glints)):
                        glints += cells

        lo_a, lo_b = min(r[0] for r in rects), min(r[1] for r in rects)
        hi_a, hi_b = max(r[2] for r in rects), max(r[3] for r in rects)
        grid_a = sorted({round(v, 4) for r in rects + rests + cuts for v in (r[0], r[2]) if lo_a <= v <= hi_a}
                        | {round(a + n, 4) for a, _ in glints for n in (0, 1)})
        grid_b = sorted({round(v, 4) for r in rects + rests + cuts for v in (r[1], r[3]) if lo_b <= v <= hi_b}
                        | {round(b + n, 4) for _, b in glints for n in (0, 1)})

        def cell(i, j):
            """A cell of the grid: what the plane holds there, or 'glint' where a glint is."""
            a, b = (grid_a[i] + grid_a[i + 1]) / 2, (grid_b[j] + grid_b[j + 1]) / 2
            s = state(a, b)
            return 'glint' if s == 'glass' and any(ga < a < ga + 1 and gb < b < gb + 1 for ga, gb in glints) else s

        def lines(i, j):
            """Whether a cell's edges take a line, at its low and high ends along a, then along b: only where nothing
            lies past it."""
            a0, a1, b0, b1 = grid_a[i], grid_a[i + 1], grid_b[j], grid_b[j + 1]
            ma, mb = (a0 + a1) / 2, (b0 + b1) / 2
            return (state(a0 - EDGE, mb) == 'none', state(a1 + EDGE, mb) == 'none',
                    state(ma, b0 - EDGE) == 'none', state(ma, b1 + EDGE) == 'none')

        def piece(a0, a1, b0, b1, uv):
            frm, to = [0, 0, 0], [0, 0, 0]
            frm[k] = to[k] = plane
            frm[ua], to[ua], frm[va], to[va] = a0, a1, b0, b1
            p = {'from': [tidy(x) for x in frm], 'to': [tidy(x) for x in to], 'shade': False,
                 'faces': {d: {'texture': tex, 'uv': [tidy(x) for x in uv]}}}
            if turned is not None:
                p['rotation'] = elements[turned]['rotation']
            return p

        # a glint pixel is a piece of its own, the texture's top-left pixel, the white of its lines
        out += [piece(a, a + 1, b, b + 1, (0, 0, 1, 1)) for a, b in glints]
        # the glass cells, run together along a where their lines across b agree, then across b where runs match
        runs = []
        for j in range(len(grid_b) - 1):
            i = 0
            while i < len(grid_a) - 1:
                s = cell(i, j)
                if s != 'glass':
                    i += 1
                    continue
                first, edges = i, lines(i, j)
                while i + 2 < len(grid_a) and cell(i + 1, j) == 'glass' and lines(i + 1, j)[2:] == edges[2:]:
                    i += 1
                runs.append([grid_a[first], grid_b[j], grid_a[i + 1], grid_b[j + 1], edges[0], lines(i, j)[1],
                             *edges[2:]])
                i += 1
        merged = []
        for r in runs:
            below = next((m for m in merged if m[0] == r[0] and m[2] == r[2] and m[3] == r[1]
                          and m[4:6] == r[4:6] and not m[7] and not r[6]), None)
            if below:
                below[3], below[7] = r[3], r[7]
            else:
                merged.append(r)
        for a0, b0, a1, b1, line_a0, line_a1, line_b0, line_b1 in merged:
            for pa0, pa1, pla0, pla1 in frame_spans(a0, a1, line_a0, line_a1):
                for pb0, pb1, plb0, plb1 in frame_spans(b0, b1, line_b0, line_b1):
                    u0, u1 = frame_uv(pa1 - pa0, pla0, pla1, uflip)
                    v0, v1 = frame_uv(pb1 - pb0, plb0, plb1, vflip)
                    out.append(piece(pa0, pa1, pb0, pb1, (u0, v0, u1, v1)))
    return out


EDGE = 1e-3  # how far past the edge of a face, or of a cell of one, glass_frames looks to see what lies there


def glass_glints(w, h):
    """The glints on a face of lab glass `w` by `h` pixels: a short diagonal of white pixels a pixel in from its
    top-left corner, as vanilla's glass has, three long on a face eight or more across, two on one five or more (on a
    face just five across it meets the line on the far side), and none on a smaller face, which has no room for one;
    each pixel is counted from the face's top-left as its texture runs. Vanilla's second, at the bottom-right, is left
    off: on faces this small it crowds the first, and one a face is enough."""
    if min(w, h) >= 8:
        return [[(2, 4), (3, 3), (4, 2)]]
    if min(w, h) >= 5:
        return [[(2, 3), (3, 2)]]
    return []


def frame_spans(lo, hi, line_lo, line_hi):
    """Cuts a stretch of glass so that each part takes at most one of the texture's lines, at the end it is wanted:
    halves for a stretch with a line at both ends, and halves again until each part fits in the texture without
    reaching a line it shouldn't."""
    mid = (lo + hi) / 2
    if line_lo and line_hi or hi - lo > (15 if line_lo or line_hi else 14):
        return frame_spans(lo, mid, line_lo, False) + frame_spans(mid, hi, False, line_hi)
    return [(lo, hi, line_lo, line_hi)]


def frame_uv(width, line_lo, line_hi, against):
    """The texture's columns (or rows) for a part `width` wide: from its left edge for a line on the part's left,
    from its right edge for one on its right, from the middle for none. On an axis the texture runs against, the
    part's low end is the texture's right."""
    left, right = (line_hi, line_lo) if against else (line_lo, line_hi)
    if left:
        return 0, width
    if right:
        return 16 - width, 16
    return 8 - width / 2, 8 + width / 2


def tidy(x):
    x = round(x, 4)
    return int(x) if x == int(x) else x


def lab_glass_loot(name):
    """Lab glass drops itself only to Silk Touch, and never once cracked: broken otherwise it shatters to nothing (Taran,
    2026-11-30). A lab bench it stood in drops as a bench. A player breaking it in a bench leaves the bench standing
    instead, and an empty hand lifts it out whole (LabGlassBlock)."""
    def state(**props):
        return {'condition': 'minecraft:block_state_property', 'block': f'esoterra_core:{name}', 'properties': props}
    silk = {'condition': 'minecraft:match_tool',
            'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
    loot = loot_self(name)
    loot['pools'][0]['conditions'] += [state(cracked='false'), silk]
    loot['pools'].append({'rolls': 1, 'bonus_rolls': 0,
                          'entries': [{'type': 'minecraft:item', 'name': 'esoterra_core:lab_bench'}],
                          'conditions': [{'condition': 'minecraft:survives_explosion'}, state(bench='true')]})
    return loot


def gen_glass_lab():
    save_png(lab_glass_texture(1700), asset('textures', 'block', 'lab_glass.png'))
    save_png(lab_glass_texture(1700, cracked=True), asset('textures', 'block', 'lab_glass_cracked.png'))
    save_png(retort_stand_texture(1701), asset('textures', 'block', 'retort_stand.png'))
    save_png(lab_bench_base_texture(), asset('textures', 'block', 'lab_bench_base.png'))
    save_png(lab_coil_texture(), asset('textures', 'block', 'lab_coil.png'))
    save_png(thermometer_texture(), asset('textures', 'block', 'thermometer.png'))
    save_png(copper_mesh_texture(), asset('textures', 'item', 'copper_mesh.png'))
    import gen_chem_items
    for name in LAB_POWDERS:
        save_png(gen_chem_items.texture(name), asset('textures', 'item', name + '.png'))
    for name in ['copper_mesh'] + list(LAB_POWDERS):
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})

    textures = {'glass': 'esoterra_core:block/lab_glass', 'stand': 'esoterra_core:block/retort_stand',
                'coil': 'esoterra_core:block/lab_coil', 'thermometer': 'esoterra_core:block/thermometer',
                'particle': 'esoterra_core:block/lab_glass'}
    for name, elements in lab_models().items():
        used = {k: v for k, v in textures.items()
                if k == 'particle' or any(f'#{k}' in json.dumps(e) for e in elements)}
        # block/block gives the items held, dropped, framed and in slots the display every block item has
        write_json(asset('models', 'block', name + '.json'),
                   {'parent': 'minecraft:block/block', 'textures': used, 'elements': elements})
        write_json(asset('models', 'block', name + '_cracked.json'),
                   {'parent': f'esoterra_core:block/{name}', 'textures': {'glass': 'esoterra_core:block/lab_glass_cracked',
                                                                    'particle': 'esoterra_core:block/lab_glass_cracked'}})

    def model(name, cracked):
        return f'esoterra_core:block/{name}' + ('_cracked' if cracked else '')

    # the lab bench (Taran, 2026-11-30): its rod and clamp for each piece, and the casing base under the lowest
    bench_textures = {'stand': 'esoterra_core:block/retort_stand', 'particle': 'esoterra_core:block/retort_stand'}
    parts = bench_parts()
    for name, elements in parts.items():
        write_json(asset('models', 'block', 'lab_bench', name + '.json'),
                   {'parent': 'minecraft:block/block', 'textures': bench_textures,
                    'elements': drop_hidden_faces(elements)})
    # a bench hanging from the one beside it: its bar across, drawn without shading from the corners, as it runs past
    # its own block
    for side in HANG_SIDES:
        write_json(asset('models', 'block', 'lab_bench', 'hang_' + side + '.json'),
                   {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': bench_textures,
                    'elements': bench_hang(side)})
    # a part no piece takes any more (0.69.0: a still's condenser has a clamp for each way it faces)
    keep = set(parts) | {'base'} | {'hang_' + side for side in HANG_SIDES}
    for old in glob.glob(asset('models', 'block', 'lab_bench', '*.json')):
        if os.path.basename(old)[:-5] not in keep:
            os.remove(old)
    casing = {'casing': 'esoterra_core:block/lab_bench_base', 'particle': 'create:block/andesite_casing'}
    write_json(asset('models', 'block', 'lab_bench', 'base.json'),
               {'parent': 'minecraft:block/block', 'textures': casing, 'elements': bench_base()})
    write_json(asset('models', 'item', 'lab_bench.json'),
               {'parent': 'minecraft:block/block', 'textures': dict(bench_textures, **casing),
                'elements': drop_hidden_faces(bench_parts()['empty']) + bench_base()})
    base = {'when': {'bench': 'true', 'base': 'true'}, 'apply': {'model': 'esoterra_core:block/lab_bench/base'}}
    hangs = [{'when': {'bench': 'true', 'hang': side}, 'apply': {'model': f'esoterra_core:block/lab_bench/hang_{side}'}}
             for side in HANG_SIDES]
    write_json(asset('blockstates', 'lab_bench.json'), {'multipart': [
        {'apply': {'model': 'esoterra_core:block/lab_bench/empty'}},
        {'when': {'base': 'true'}, 'apply': {'model': 'esoterra_core:block/lab_bench/base'}}]
        + [{'when': {'hang': side}, 'apply': {'model': f'esoterra_core:block/lab_bench/hang_{side}'}} for side in HANG_SIDES]})
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'lab_bench.json'), loot_self('lab_bench'))

    def multipart(variants, benches):
        """A piece's blockstate: its glass as it was, then its bench's rod and clamp when it is in one
        (benches: when, part), the bench's base when that bench has one, and its bar when it hangs from a bench
        beside it."""
        cases = [{'when': dict(kv.split('=') for kv in key.split(',')), 'apply': v} for key, v in variants.items()]
        cases += [{'when': dict(when, bench='true'), 'apply': {'model': f'esoterra_core:block/lab_bench/{part}'}}
                  for when, part in benches]
        return {'multipart': cases + [base] + hangs}

    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    for name in ('round_flask', 'glass_column', 'settling_flask', 'separating_funnel'):
        write_json(asset('blockstates', name + '.json'), multipart({
            f'cracked={str(c).lower()}': {'model': model(name, c)} for c in (False, True)}, [({}, name)]))
    for name in ('still_head', 'cow_receiver'):
        write_json(asset('blockstates', name + '.json'), multipart({
            f'cracked={str(c).lower()},facing={f}': dict({'model': model(name, c)}, **({'y': y} if y else {}))
            for c in (False, True) for f, y in turns.items()}, [({}, name)]))
    write_json(asset('blockstates', 'hot_tube.json'), multipart({
        f'axis={a},cracked={str(c).lower()}': dict({'model': model('hot_tube', c)}, **({'y': 90} if a == 'z' else {}))
        for c in (False, True) for a in ('x', 'z')}, [({'axis': 'x'}, 'hot_tube_x'), ({'axis': 'z'}, 'hot_tube_z')]))
    variants = {}
    for c in (False, True):
        for f in ('down', 'up'):
            variants[f'cracked={str(c).lower()},facing={f}'] = {'model': model('coil_condenser_upright', c)}
        for f, y in turns.items():
            for shape in ('still', 'upright', 'basin'):
                v = {'model': model(f'coil_condenser_{shape}', c)}
                if y and shape != 'upright':
                    v['y'] = y
                variants[f'cracked={str(c).lower()},facing={f},shape={shape}'] = v
    condenser = multipart(variants, [({'shape': 'still', 'facing': f}, 'coil_condenser_still_' + f)
                                     for f in ('north', 'east', 'south', 'west')])
    # standing (facing down) or beside a basin it is clamped at its middle; facing down it may say any shape
    condenser['multipart'].insert(-1 - len(hangs), {'when': {'OR': [{'bench': 'true', 'facing': 'down|up'},
                                                       {'bench': 'true', 'shape': 'upright|basin'}]},
                                       'apply': {'model': 'esoterra_core:block/lab_bench/coil_condenser'}})
    write_json(asset('blockstates', 'coil_condenser.json'), condenser)
    for name in LAB_PIECES:
        write_json(asset('models', 'item', name + '.json'),
                   {'parent': f'esoterra_core:block/{name}_upright' if name == 'coil_condenser' else f'esoterra_core:block/{name}'})
        write_json(data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), lab_glass_loot(name))
    # the hand flask in a bench (FlaskBlock; its models are gen_flasks'), which stands nowhere else
    write_json(asset('blockstates', 'flask.json'), multipart({
        f'cracked={str(c).lower()}': {'model': model('flask', c)} for c in (False, True)}, [({}, 'flask')]))
    write_json(data('esoterra_core', 'loot_tables', 'blocks', 'flask.json'), lab_glass_loot('flask'))

    # each piece takes an iron nugget for its fittings and clamp; a pane goes where a glass tube does (the glass pipe
    # these took went in 0.51.0). The lab bench's rod is two nuggets, its base andesite alloy
    glass, pane = {'tag': 'forge:glass/colorless'}, {'tag': 'forge:glass_panes/colorless'}
    nugget, flask = {'tag': 'forge:nuggets/iron'}, item('esoterra_core:round_flask')

    def shaped(name, pattern, key, count=1, rid=None):
        recipe('crafting/' + (rid or name), {'type': 'minecraft:crafting_shaped', 'category': 'misc',
                                             'pattern': pattern, 'key': key,
                                             'result': {'item': f'esoterra_core:{name}', 'count': count}})

    def shapeless(name, ingredients):
        recipe('crafting/' + name, {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                    'ingredients': ingredients, 'result': item(f'esoterra_core:{name}')})
    shaped('round_flask', [' N ', 'G G', 'GGG'], {'N': nugget, 'G': glass})
    shapeless('glass_column', [pane, pane, pane, nugget])
    shapeless('still_head', [flask, pane, {'tag': 'forge:dusts/redstone'}])
    shaped('coil_condenser', ['PNP', 'PPP'], {'P': pane, 'N': nugget})
    shaped('cow_receiver', ['BNB', 'BPB'], {'B': item('minecraft:glass_bottle'), 'N': nugget, 'P': pane})
    shapeless('hot_tube', [pane, pane, nugget])
    shapeless('settling_flask', [glass, glass, glass, pane, nugget])
    shaped('separating_funnel', ['F', 'P'], {'F': flask, 'P': pane})
    shaped('lab_bench', ['N', 'N', 'A'], {'N': nugget, 'A': item('create:andesite_alloy')})
    # Create's presses pack any square recipe of one ingredient; an id ending _manual_only keeps them from pressing
    # loose copper nuggets into mesh
    shaped('copper_mesh', ['NN', 'NN'], {'N': {'tag': 'forge:nuggets/copper'}}, rid='copper_mesh_manual_only')

    # the still: each mixture a bucket at a time, its cuts lightest first and what is left last; 30 seconds at its own
    # heat, half that for each level hotter
    def distilling(name, heat, feed, cuts, residue, points, close=()):
        recipe('distilling/' + name, {
            'type': 'esoterra_core:distilling', 'heat': heat, 'processingTime': 600,
            'ingredients': [{'fluid': f'esoterra_core:{feed}', 'amount': 1000}],
            'results': [{'fluid': f, 'amount': a} for f, a in cuts + [residue]],
            'boiling_points': points, 'close': [c in close for c, _ in cuts]})
    distilling('wash', 'warm', 'wash', [('esoterra_core:ethanol', 250)], ('esoterra_core:warm_water', 750), [78, 100])
    distilling('wood_spirit', 'warm', 'wood_spirit', [('esoterra_core:acetone', 100), ('esoterra_core:methanol', 300)],
               ('esoterra_core:vinegar', 600), [56, 65, 100], close=('esoterra_core:acetone', 'esoterra_core:methanol'))
    distilling('coal_tar', 'hot', 'coal_tar', [('esoterra_core:light_oil', 150), ('esoterra_core:carbolic_oil', 250),
                                               ('esoterra_core:creosote', 250)], ('esoterra_core:pitch', 350), [120, 200, 250, 360])

    # methanol over hot copper loses hydrogen and comes off as formaldehyde, in a Steel Furnace or a hot tube
    recipe('steel_furnace/formaldehyde', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 100, 'catalyst_lasts': 16000,
        'ingredients': [item('esoterra_core:copper_mesh'), {'fluid': 'esoterra_core:methanol', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:formaldehyde', 'amount': 250}]})
    # carbolic oil left to stand cool grows naphthalene; the oil strained off it still has the phenol in it
    recipe('settling/naphthalene', {
        'type': 'esoterra_core:settling', 'processingTime': 200,
        'ingredients': [{'fluid': 'esoterra_core:carbolic_oil', 'amount': 250}],
        'results': [item('esoterra_core:naphthalene', 2), {'fluid': 'esoterra_core:strained_carbolic_oil', 'amount': 250}]})
    # washed with caustic soda, its phenol goes into the watery layer and the neutral oil floats off as creosote
    recipe('vat_mixing/sodium_phenolate', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [{'fluid': 'esoterra_core:strained_carbolic_oil', 'amount': 250},
                        {'fluid': 'esoterra_core:caustic_soda', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:sodium_phenolate', 'amount': 250}, {'fluid': 'esoterra_core:creosote', 'amount': 250}]})
    # CO2 bubbled through it springs the phenol, leaving soda ash; a gas, so only a vat does it
    recipe('vat_mixing/phenol', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [{'fluid': 'esoterra_core:sodium_phenolate', 'amount': 250},
                        {'fluid': 'esoterra_core:carbon_dioxide', 'amount': 250}],
        'results': [item('esoterra_core:soda_ash'), {'fluid': 'esoterra_core:phenol', 'amount': 250}]})
    # caustic soda the old way: kelp ash washed into soda ash, lime burnt and slaked, and the two mixed
    firing('kelp_ash', item('minecraft:kelp'), 'esoterra_core:kelp_ash', 'warm', 100)
    recipe('splashing/soda_ash', {'type': 'create:splashing', 'ingredients': [item('esoterra_core:kelp_ash')],
                                  'results': [{'item': 'esoterra_core:soda_ash', 'chance': 0.5}]})
    firing('quicklime', item('create:limestone'), 'esoterra_core:quicklime', 'searing', 200,
           byproduct=('esoterra_core:carbon_dioxide', 50))
    firing('quicklime_from_chalk', item('esoterra_core:chalk'), 'esoterra_core:quicklime', 'searing', 200,
           byproduct=('esoterra_core:carbon_dioxide', 50))
    recipe('splashing/slaked_lime', {'type': 'create:splashing', 'ingredients': [item('esoterra_core:quicklime')],
                                     'results': [item('esoterra_core:slaked_lime')]})
    recipe('mixing/caustic_soda_from_soda_ash', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:soda_ash'), item('esoterra_core:slaked_lime'), {'fluid': 'minecraft:water', 'amount': 250}],
        'results': [item('esoterra_core:chalk'), {'fluid': 'esoterra_core:caustic_soda', 'amount': 250}]})

    # a Spout of vinegar takes the patina off copper, as acid takes rust off iron; it leaves iron as it is
    for bare, weathered in vinegar_cleaning():
        ns, name = bare.split(':')
        recipe(f'filling/vinegar/{name if ns == "esoterra_core" else ns + "_" + name}', {
            'type': 'create:filling',
            # the tag: hot vinegar drawn from a steel column cleans as well (gen_column.py)
            'ingredients': [weathered, {'fluidTag': 'esoterra_core:vinegar', 'amount': ACID_PER_ITEM}],
            'results': [item(bare)]})


def vinegar_cleaning():
    """(bare copper item, its weathered forms as one ingredient) for all a Spout of vinegar cleans."""
    out = []
    stages = STAGES[1:]
    for part in PARTS:
        out.append((f'esoterra_core:copper_{part}', [item(f'esoterra_core:{stage_prefix("copper", s)}copper_{part}') for s in stages]))
    for part in ('create:fluid_pipe', 'create:mechanical_pump', 'create:fluid_tank'):
        out.append((part, [{'type': 'forge:partial_nbt', 'item': part, 'nbt': {'BlockStateTag': {'patina': s}}}
                           for s in stages]))
    for bare, form in (('copper_block', 'copper'), ('cut_copper', 'cut_copper'),
                       ('cut_copper_stairs', 'cut_copper_stairs'), ('cut_copper_slab', 'cut_copper_slab')):
        out.append((f'minecraft:{bare}', [item(f'minecraft:{s}_{form}') for s in stages]))
    for form in ('copper_shingles', 'copper_shingle_slab', 'copper_shingle_stairs',
                 'copper_tiles', 'copper_tile_slab', 'copper_tile_stairs'):
        out.append((f'create:{form}', [item(f'create:{s}_{form}') for s in stages]))
    return out


def gen_lab_ponder():
    """The lab still: a round flask on a campfire with a glass column piece and a still head on it, the three in lab
    benches stacked into one rod, the coil condenser on the head's arm (east) sloping down to a cow receiver, and the
    condenser's water piped from a tank behind it.
    The bench: a hot tube over a fire, a settling flask, a separating funnel over a tank, and a reflux flask over a
    fire with a coil condenser standing on it: both need Hot, which a campfire is not, so their fires burn on
    netherrack set into the plate. All but the hot tube stand in benches.
    The benches: two empty lab benches, one on the other, for the scene to set glass into and lift it out of."""
    def benched(name, state, base):
        return (name, dict(state, bench='true', base='true' if base else 'false'))

    b = {}
    plate(b, style='lab')
    b[(1, 1, 2)] = ('minecraft:campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false',
                                          'waterlogged': 'false'})
    b[(1, 2, 2)] = benched('esoterra_core:round_flask', {'cracked': 'false'}, True)
    b[(1, 3, 2)] = benched('esoterra_core:glass_column', {'cracked': 'false'}, False)
    b[(1, 4, 2)] = benched('esoterra_core:still_head', {'cracked': 'false', 'facing': 'east', 'powered': 'false'}, False)
    b[(2, 4, 2)] = ('esoterra_core:coil_condenser', {'cracked': 'false', 'facing': 'west', 'shape': 'still'})
    b[(2, 3, 2)] = ('esoterra_core:cow_receiver', {'cracked': 'false', 'facing': 'east', 'turn': '0', 'powered': 'false'})
    # the receiver on a wooden post
    for y in (1, 2):
        b[(2, y, 2)] = ('minecraft:dark_oak_fence', {'north': 'false', 'east': 'false', 'south': 'false',
                                                     'west': 'false', 'waterlogged': 'false'})
    # a lab's corner, off to the left where nothing shows through the glass: two bookcases with a lantern and a
    # brewing stand on them
    prop(b, (4, 1, 0), ('minecraft:bookshelf', {}))
    prop(b, (4, 1, 1), ('minecraft:bookshelf', {}))
    prop(b, (4, 2, 0), lantern())
    prop(b, (4, 2, 1), ('minecraft:brewing_stand', {'has_bottle_0': 'true', 'has_bottle_1': 'false',
                                                    'has_bottle_2': 'true'}))
    save_structure('lab/still', (5, 6, 5), b)

    b = {}
    plate(b, 5, 'lab')
    fire = ('minecraft:fire', {'age': '0', 'north': 'false', 'east': 'false', 'south': 'false', 'west': 'false',
                               'up': 'false'})
    b[(0, 0, 2)], b[(0, 1, 2)] = ('minecraft:netherrack', {}), fire
    b[(0, 2, 2)] = ('esoterra_core:hot_tube', {'cracked': 'false', 'axis': 'z'})
    b[(1, 1, 2)] = benched('esoterra_core:settling_flask', {'cracked': 'false'}, True)
    b[(2, 2, 2)] = benched('esoterra_core:separating_funnel', {'cracked': 'false'}, True)
    b[(2, 1, 2)] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'}, lone_tank_nbt((2, 1, 2)))
    b[(4, 0, 2)], b[(4, 1, 2)] = ('minecraft:netherrack', {}), fire
    b[(4, 2, 2)] = benched('esoterra_core:round_flask', {'cracked': 'false'}, True)
    b[(4, 3, 2)] = benched('esoterra_core:coil_condenser', {'cracked': 'false', 'facing': 'down', 'shape': 'upright'}, False)
    # bookcases in the right-hand corner, a lantern and a brewing stand on them
    prop(b, (0, 1, 4), ('minecraft:bookshelf', {}))
    prop(b, (1, 1, 4), ('minecraft:bookshelf', {}))
    prop(b, (0, 2, 4), lantern())
    prop(b, (1, 2, 4), ('minecraft:brewing_stand', {'has_bottle_0': 'false', 'has_bottle_1': 'true', 'has_bottle_2': 'true'}))
    save_structure('lab/bench', (5, 5, 5), b)

    b = {}
    plate(b, 5, 'lab')
    b[(2, 1, 2)] = ('esoterra_core:lab_bench', {'base': 'true'})
    b[(2, 2, 2)] = ('esoterra_core:lab_bench', {'base': 'false'})
    # hanging from the upper bench, a flask in one and another bench beyond it
    b[(3, 2, 2)] = ('esoterra_core:round_flask', {'cracked': 'false', 'bench': 'true', 'base': 'false', 'hang': 'west'})
    b[(4, 2, 2)] = ('esoterra_core:lab_bench', {'base': 'false', 'hang': 'west'})
    # the same corner as the bench's: bookcases with a lantern and a brewing stand on them
    prop(b, (0, 1, 4), ('minecraft:bookshelf', {}))
    prop(b, (1, 1, 4), ('minecraft:bookshelf', {}))
    prop(b, (0, 2, 4), lantern())
    prop(b, (1, 2, 4), ('minecraft:brewing_stand', {'has_bottle_0': 'true', 'has_bottle_1': 'true', 'has_bottle_2': 'false'}))
    save_structure('lab/benches', (5, 4, 5), b)


def lab_lang():
    lang = {
        'block.esoterra_core.lab_bench': 'Lab Bench',
        'block.esoterra_core.lab_bench.tooltip.summary': (
            'A retort stand for _lab glass_: click any piece onto it, a _flask_ too, and its clamp holds it. An _empty '
            'hand_ lifts the piece back out, _whole_ with what it holds, and leaves the bench. Benches _stack_, only '
            'the bottom one on its _casing base_, and one set beside a bench in mid air _hangs_ from it. Take away '
            'what holds them up and they _come down_, like scaffolding.'),
        'block.esoterra_core.round_flask': 'Round Flask',
        'block.esoterra_core.round_flask.tooltip.summary': (
            'The bottom of a _lab still_, standing on a _heat source_ like a basin: fill it with a _bucket_ or pipe. '
            'With a _coil condenser_ standing on it instead, it is a _reflux flask_.'),
        'block.esoterra_core.round_flask.tooltip.condition1': 'As a still',
        'block.esoterra_core.round_flask.tooltip.behaviour1': (
            'Put a _still head_ on it, up to three _glass column pieces_ between, a _coil condenser_ on the head\'s arm '
            'and a _cow receiver_ under the condenser. A bucket of _wash_, _wood spirit_ or _coal tar_ comes over a '
            '_cut_ at a time, lightest first; what is left stays in the flask, to be drained.'),
        'block.esoterra_core.round_flask.tooltip.condition2': 'As a reflux flask',
        'block.esoterra_core.round_flask.tooltip.behaviour2': (
            'Cooks what Create mixes in a _heated_ basin from _fluids_ alone, a bucket at a time over a _fire_, losing '
            'nothing: the condenser runs what boils back down.'),
        'block.esoterra_core.round_flask.tooltip.condition3': 'Lab glass',
        'block.esoterra_core.round_flask.tooltip.behaviour3': (
            'Nothing past _Hot_: over _Searing_ heat it _cracks_. Hot glass also cracks if _rain_ falls on it or '
            '_water_ stands beside it. A cracked piece _shatters_ five seconds later, spilling what it held. An '
            '_empty hand_ lifts a piece up _whole_, keeping what it holds, mid-batch and all, and it carries on where '
            'it is set down; mined without _Silk Touch_, it gives _no glass_ back.'),
        'block.esoterra_core.round_flask.tooltip.condition4': 'By hand',
        'block.esoterra_core.round_flask.tooltip.behaviour4': (
            'A _bucket_ takes back a bucket of what it made, or of what went in while nothing is working it, and a '
            '_flask_ any amount. _Sneak_ with an _empty hand_ to tip out what a bucket could take, part-buckets and '
            'all. Piped in a little at a time, it starts a second after the last of it comes.'),
        'block.esoterra_core.glass_column': 'Glass Column Piece',
        'block.esoterra_core.glass_column.tooltip.summary': (
            'Goes between a _round flask_ and its _still head_, up to three. Cuts that boil _close together_, as '
            'acetone and methanol do, come over at a quarter of the pace in a bare still, _half_ with one piece and '
            '_full pace_ with two; a third adds nothing.'),
        'block.esoterra_core.still_head': 'Still Head',
        'block.esoterra_core.still_head.tooltip.summary': (
            'Tops a _lab still_, its arm toward where it is placed facing. Its _thermometer_ shows the vapour\'s '
            'temperature through goggles, and gives a short _redstone pulse_ each time a cut ends. The still turns '
            'its _cow receiver_ itself.'),
        'block.esoterra_core.coil_condenser': 'Coil Condenser',
        'block.esoterra_core.coil_condenser.tooltip.summary': (
            'Turns vapour back into liquid. Place it against a _still head\'s arm_, on a _round flask_, or on a '
            '_basin\'s side_. Pipe or pour _water_ in: it comes out _warm_. _Cold water_ runs a still twice as fast, '
            '_coolant_ three times. With nothing to cool with, the still waits.'),
        'block.esoterra_core.coil_condenser.tooltip.condition1': 'On a heated basin',
        'block.esoterra_core.coil_condenser.tooltip.behaviour1': (
            'A heated basin recipe loses a _quarter as much again_ of the _ethanol_, _methanol_ or _ethylene '
            'dichloride_ it takes as vapour. A condenser on its side runs it back, and nothing is lost.'),
        'block.esoterra_core.coil_condenser.tooltip.condition2': 'By hand',
        'block.esoterra_core.coil_condenser.tooltip.behaviour2': (
            'A _bucket_ of water fills it, and takes back a bucket of its _warm water_ or of its water. _Sneak_ with '
            'an _empty hand_ to tip it out, part-buckets and all.'),
        'block.esoterra_core.cow_receiver': 'Cow Receiver',
        'block.esoterra_core.cow_receiver.tooltip.summary': (
            'Four flasks under a still\'s condenser, a bucket each. A cut waits until the flask under the drip is '
            'empty or holds the same, so two cuts never mix.'),
        'block.esoterra_core.cow_receiver.tooltip.condition1': 'Turning it',
        'block.esoterra_core.cow_receiver.tooltip.behaviour1': (
            'The still turns the next flask under the drip as each cut ends. Turn it yourself with a _wrench_ or a '
            '_redstone pulse_; a pulse just after the still\'s own turn, as the still head\'s is, counts as that '
            'same turn. A _bucket_ takes from the flask on the side you click, a hand '
            '_flask_ takes its whole cut, and _sneaking_ with an empty hand tips it out; _pipes_ draw from them all.'),
        'block.esoterra_core.hot_tube': 'Hot Tube',
        'block.esoterra_core.hot_tube.tooltip.summary': (
            'A glass tube over a _fire_ with a _catalyst_ inside: the _Steel Furnace\'s_ catalyst jobs that need no '
            'more than _Hot_, 250 mB at a time. _Methanol_ over _copper mesh_ gives _formaldehyde_, _ethanol_ over '
            '_alumina_ gives _ethylene_. Right-click with the catalyst to put it in, with an empty hand to take it '
            'out.'),
        'block.esoterra_core.hot_tube.tooltip.condition1': 'By hand',
        'block.esoterra_core.hot_tube.tooltip.behaviour1': (
            'A _bucket_ fills it, and takes back a bucket of what it made or of what went in. _Sneak_ with an _empty '
            'hand_ to tip it out, part-buckets and all.'),
        'block.esoterra_core.settling_flask': 'Settling Flask',
        'block.esoterra_core.settling_flask.tooltip.summary': (
            'What settles out of a fluid left to stand _cool_ settles here, a batch at a time, with no heat under it: '
            '_naphthalene_ out of _carbolic oil_. Take what settled with an _empty hand_, or a _funnel_ or _chute_.'),
        'block.esoterra_core.settling_flask.tooltip.condition1': 'By hand',
        'block.esoterra_core.settling_flask.tooltip.behaviour1': (
            'A _bucket_ fills it, and takes back a bucket of what it made or of what went in. _Sneak_ with an _empty '
            'hand_ to tip it out, part-buckets and all; what settled stays.'),
        'block.esoterra_core.separating_funnel': 'Separating Funnel',
        'block.esoterra_core.separating_funnel.tooltip.summary': (
            'Two liquids shaken together settle into two layers: what a _vat_ mixes from liquids alone, a batch at a '
            'time. The _heavier_ layer comes out of the _tap_ to a pipe _under_ it, the _lighter_ to a pipe on its '
            '_top_ or _sides_. _Strained carbolic oil_ and _caustic soda_ give _sodium phenolate_ under _creosote_.'),
        'block.esoterra_core.separating_funnel.tooltip.condition1': 'By hand',
        'block.esoterra_core.separating_funnel.tooltip.behaviour1': (
            'A _bucket_ fills it, and takes back a bucket of a layer or of what went in. _Sneak_ with an _empty hand_ '
            'to tip it out, part-buckets and all.'),
        'item.esoterra_core.flask': 'Flask',
        'item.esoterra_core.flask.filled': 'Flask of %s',
        # standing in a lab bench, as goggles name it
        'block.esoterra_core.flask': 'Flask',
        'item.esoterra_core.flask.tooltip.summary': (
            'Carries up to a bucket of one _liquid_, _any amount_ of it: a _cut_ out of a _cow receiver_, whole, to '
            'any lab glass, basin or tank. Empty, it _scoops up_ a liquid like a bucket.'),
        'item.esoterra_core.flask.tooltip.condition1': 'Used on what holds fluids',
        'item.esoterra_core.flask.tooltip.behaviour1': (
            '_Pours in_ what fits. If nothing does, it _takes_ up to its fill. _Spouts_ fill it and _item drains_ '
            'empty it.'),
        'item.esoterra_core.flask.tooltip.condition2': 'Sneaking, used on nothing',
        'item.esoterra_core.flask.tooltip.behaviour2': 'Tips it out.',
        'item.esoterra_core.flask.tooltip.condition3': 'Clicked onto a lab bench',
        'item.esoterra_core.flask.tooltip.behaviour3': (
            'It _stands in it_, holding what it holds, and pipes and buckets work it like a little tank. An _empty '
            'hand_ lifts it back out.'),
        'item.esoterra_core.flask.tooltip.condition4': 'Lab glass',
        'item.esoterra_core.flask.tooltip.behaviour4': 'No _gas_, and nothing past _Hot_.',
        'esoterra_core.flask.empty': 'Empty: holds up to %s mB',
        'esoterra_core.flask.holds': '%s: %s / %s mB',
        'esoterra_core.lab_glass.holds': '%s: %s mB',
        'esoterra_core.lab_glass.item': '%s × %s',
        'esoterra_core.lab_glass.batch': 'Part-way through a batch',
        'item.esoterra_core.copper_mesh': 'Copper Mesh',
        'item.esoterra_core.copper_mesh.tooltip.summary': (
            'The catalyst _methanol_ runs over to become _formaldehyde_, in a _hot tube_ or a _Steel Furnace\'s_ '
            'chamber, at _Hot_. Wears away slowly.'),
        'item.esoterra_core.naphthalene': 'Naphthalene',
        'item.esoterra_core.naphthalene.tooltip.summary': 'White flakes that grow in _carbolic oil_ left to stand cool.',
        'item.esoterra_core.kelp_ash': 'Kelp Ash',
        'item.esoterra_core.kelp_ash.tooltip.summary': (
            '_Kelp_ burnt _Warm_ in the Furnace. _Washed_ with a fan through water, it gives _soda ash_; stirred into '
            '_water_ under a mixer, _kelp liquor_, which holds the sea\'s iodine.'),
        'item.esoterra_core.soda_ash': 'Soda Ash',
        'item.esoterra_core.soda_ash.tooltip.summary': (
            'Mixed with _slaked lime_ and _water_ in a basin, it makes _caustic soda_, leaving _chalk_.'),
        'item.esoterra_core.quicklime': 'Quicklime',
        'item.esoterra_core.quicklime.tooltip.summary': (
            '_Limestone_ or _chalk_ burnt _Searing_: in a _Beehive Oven_, its _CO2_ going up the chimney, or in a '
            'Furnace heated from below, its CO2 going into the Furnace\'s tank. _Washed_ with a fan through water, it '
            'slakes.'),
        'item.esoterra_core.slaked_lime': 'Slaked Lime',
        'item.esoterra_core.slaked_lime.tooltip.summary': 'Quicklime washed with water. Makes _caustic soda_ of _soda ash_.',
        'item.esoterra_core.chalk': 'Chalk',
        'item.esoterra_core.chalk.tooltip.summary': 'Left when lime makes caustic soda. Burns back into _quicklime_.',
        'fluid.esoterra_core.light_oil': 'Light Oil',
        'item.esoterra_core.bakelite.tooltip.summary': (
            'The first plastic: _phenol_ set hard with _formaldehyde_ by a _press_ over a _heated_ basin.'),
        'entity.esoterra_core.carbon_dioxide_cloud': 'Carbon Dioxide Cloud',
        'death.attack.esoterra_core.carbon_dioxide': '%1$s suffocated in a pool of carbon dioxide',
        'death.attack.esoterra_core.carbon_dioxide.player': '%1$s suffocated in a pool of carbon dioxide whilst fighting %2$s',
        'esoterra_core.jei.distilling': 'Distilling',
        'esoterra_core.jei.distilling.cut': 'Cut %s: comes over at %s °C',
        'esoterra_core.jei.distilling.close': 'Boils close to its neighbour: a quarter of the pace in a bare still, half with '
                                        'one glass column piece, and full pace with two',
        'esoterra_core.jei.distilling.residue': 'Left in the flask, to be drained',
        'esoterra_core.jei.distilling.time': 'A bucket at a time. Each level hotter halves the time, cold water in the '
                                       'condenser halves it again, and coolant takes a third',
        'esoterra_core.goggles.still.idle': 'Idle',
        'esoterra_core.goggles.still.filling': 'Filling: it starts once nothing more comes',
        'esoterra_core.goggles.still.wont_distil': 'That does not distil',
        'esoterra_core.goggles.still.incomplete.head': 'Needs a still head on it',
        'esoterra_core.goggles.still.incomplete.columns': 'Too many glass column pieces: three at most',
        'esoterra_core.goggles.still.incomplete.condenser': 'Needs a coil condenser on the still head\'s arm',
        'esoterra_core.goggles.still.incomplete.receiver': 'Needs a cow receiver under the condenser',
        'esoterra_core.goggles.still.too_cold': 'Too cold to boil: %s',
        'esoterra_core.goggles.still.no_water': 'The condenser needs water',
        'esoterra_core.goggles.still.waiting_flask': 'Waiting for a flask: turn the cow receiver',
        'esoterra_core.goggles.still.distilling': 'Distilling',
        'esoterra_core.goggles.still.done': 'Done: drain what is left',
        'esoterra_core.goggles.still.refluxing': 'Refluxing',
        'esoterra_core.goggles.still.full': 'Full: drain what it made',
        'esoterra_core.goggles.still.cracked': 'Cracked!',
        'esoterra_core.goggles.still.vapour': 'Thermometer: %s °C, %s coming over',
        'esoterra_core.goggles.still.cut': 'Cut %s of %s',
        'esoterra_core.goggles.still.holds': '%s: %s mB',
        'esoterra_core.goggles.still.reflux_flask': 'Reflux Flask',
        'esoterra_core.goggles.still.no_flask': 'Needs a round flask under it',
        'esoterra_core.goggles.coil_condenser.dry': 'Needs water piped or poured in',
        'esoterra_core.goggles.coil_condenser.full': 'Its warm water has nowhere to go',
        'esoterra_core.goggles.coil_condenser.condensing': 'Condensing',
        'esoterra_core.goggles.coil_condenser.ready': 'Ready',
        'esoterra_core.goggles.cow_receiver.empty': 'empty',
        'esoterra_core.goggles.cow_receiver.holds': '%s, %s mB',
        'esoterra_core.goggles.cow_receiver.under_drip': 'Under the drip (%s): %s',
        'esoterra_core.goggles.cow_receiver.flask': '%s: %s',
        'esoterra_core.goggles.cow_receiver.vent': 'Venting %s: %s mB',
        'esoterra_core.goggles.bench.idle': 'Idle',
        'esoterra_core.goggles.bench.waiting': 'Waiting for enough to work',
        'esoterra_core.goggles.bench.working': 'Working: %s%%',
        'esoterra_core.goggles.bench.too_cold': 'Too cold: %s',
        'esoterra_core.goggles.bench.warm': 'Too warm to settle: take it off the heat',
        'esoterra_core.goggles.bench.no_catalyst': 'Needs its catalyst inside',
        'esoterra_core.goggles.bench.needs': 'Needs %s',
        'esoterra_core.goggles.bench.full': 'Full: drain what it made',
        'esoterra_core.goggles.bench.cracked': 'Cracked!',
        'esoterra_core.goggles.bench.item': '%s × %s',
    }
    for side in ('north', 'east', 'south', 'west'):
        lang[f'esoterra_core.goggles.cow_receiver.side.{side}'] = side
    return lang


if __name__ == '__main__':
    # the colour pass reads jars from Gradle's caches when imported, so a missing one stops it before anything is wiped
    import gen_colours
    clean()
    gen_textures()
    gen_fluid_textures()
    gen_models_and_states()
    gen_fluid_models()
    gen_steam_engines()
    gen_boiler_gauges()
    gen_electric_pumps()
    gen_lang()
    gen_data()
    gen_ponder()
    gen_drill_ponder()
    gen_saw_ponder()
    gen_machine_ponder()
    gen_boiler_ponder()
    gen_steam_engine_ponder()
    # the basin heated on a Furnace (kiln/basin) went in 0.112.0, its fire capped at Hot: a basin is heated on a Beehive
    # Oven's chimney mouth (gen_oven, beehive_oven/basin)
    gen_crucible_ponder()
    gen_tar_ponder()
    gen_heat_sink_ponder()
    gen_cooling_ponder()
    gen_electrolysis_ponder()
    gen_stage4_ponder()
    gen_heat_sink()
    gen_chemicals()
    gen_red_mud_bricks()
    gen_electrolysis()
    gen_encased_parts()
    gen_plastics()
    gen_vat_mixers()
    gen_spark_plug()
    gen_pressurizer()
    gen_titanium_pressurizer()
    gen_machine_tiers()
    gen_wooden_movers()
    gen_formulas()
    gen_cooling()
    gen_titanium()
    gen_weathered_metal_blocks()
    gen_tinted_titanium_blocks()
    gen_titanium_plating()
    gen_titanium_chain()
    gen_titanium_ponder()
    gen_glass_lab()
    gen_lab_ponder()
    gen_ponder_pause()
    # last, as it adds to the lang file and to tags written above
    gen_colours.gen_colours()
    # the distillation build's decorative blocks (stage 6) add to what is written above, so they go last
    import gen_decor
    gen_decor.run(sys.modules[__name__])
    # the steel column (stage 2) uses gen_decor's steel, so it goes after it
    import gen_column
    gen_column.run(sys.modules[__name__])
    # crude oil (stage 3) adds to the steel column's and the Steel Furnace's text and tags, so it goes after them
    import gen_oil
    gen_oil.run(sys.modules[__name__])
    # the liquid air plant (stage 4) adds to the Pressurizer's, the Steel Furnace's and the column's text and tags
    import gen_air
    gen_air.run(sys.modules[__name__])
    import gen_dyes
    gen_dyes.run(sys.modules[__name__])
    # coiling (0.37.0) adds to the tags and text written above
    import gen_coiling
    gen_coiling.run(sys.modules[__name__])
    # vacuum sealing (0.37.0) adds to the text written above
    import gen_vacuum
    gen_vacuum.run(sys.modules[__name__])
    # Power Grid's parts made as real ones are (0.40.0) add to the text and tags written above
    import gen_powergrid
    gen_powergrid.run(sys.modules[__name__])
    # bread from the mill and flint tools (0.41.0) add to the text, tags and loot modifiers written above
    import gen_early
    gen_early.run(sys.modules[__name__])
    # realistic ores (0.42.0) add to the text and tags written above, and take bauxite out of washed red sand
    import gen_ores
    gen_ores.run(sys.modules[__name__])
    # rotted wood in ruined villages (0.43.0) adds to the text and tags written above
    import gen_rot
    gen_rot.run(sys.modules[__name__])
    # tin and lead (0.45.0) add to the text and tags written above
    import gen_metals
    gen_metals.run(sys.modules[__name__])
    # the rocket and the moon (0.46.0) add to the text and tags written above
    import gen_rocket
    gen_rocket.run(sys.modules[__name__])

    import gen_molds
    gen_molds.run(sys.modules[__name__])
    # the off-roader (0.48.0) adds to the text and tags written above
    import gen_car
    gen_car.run(sys.modules[__name__])
    # the Arc Furnace as a multiblock (0.49.0) adds to the text, tags and schematics written above
    import gen_arc_furnace
    gen_arc_furnace.run(sys.modules[__name__])
    # the blast furnace, its hot blast stoves and the Bessemer converter (0.53.0)
    import gen_blast_furnace
    gen_blast_furnace.run(sys.modules[__name__])
    # the beehive oven (0.112.0), a brick multiblock for the heat above Hot; it borrows the blast furnace's helpers
    import gen_oven
    gen_oven.run(sys.modules[__name__])
    # the gasoline engine and naphtha reforming (0.55.0)
    import gen_gasoline
    gen_gasoline.run(sys.modules[__name__])
    # the hand flask (lab glass carried with what it holds, 0.56.0): its cork, model and recipe
    import gen_flasks
    gen_flasks.run(sys.modules[__name__])
    # multiblocks built a block at a time (0.63.0): their cores' models, loot, tags and text, after the multiblocks'
    # own generators, whose formed blocks' loot tables it takes away
    import gen_assembly
    gen_assembly.run(sys.modules[__name__])
    # a chest, a trapped chest and a crafting table in every wood (0.67.0)
    import gen_wood
    gen_wood.run(sys.modules[__name__])
    # synthetic rubber (0.71.0): the zinc catalyst, polybutadiene, their recipes and Ponder structure
    import gen_rubber
    gen_rubber.run(sys.modules[__name__])
    # silicon wafers grown and made as real ones are (0.116.0): the dopants, the Crystal Puller, the wafers and their
    # etching; after gen_powergrid, whose parts take them, and gen_ores, whose rock salt and lead-zinc veins give the
    # borax and the fluorite
    import gen_silicon
    gen_silicon.run(sys.modules[__name__])
    # the old metals (0.121.0), the element goal's first stage: silver by the cupel, mercury and arsenic roasted out,
    # antimony and bismuth; after gen_ores, whose gold quartz and tin lodes hold their ores, and before gen_elements,
    # whose tags take their items
    import gen_old_metals
    gen_old_metals.run(sys.modules[__name__])
    # the light metals (0.122.0), the element goal's second stage: potassium in the Steel Furnace, magnesium, calcium,
    # strontium and barium split from their molten chlorides, boron and beryllium freed by magnesium, and the
    # sacrificial anodes; after gen_ores, whose rock salt and lead-zinc veins hold sylvite, barite and celestine, and
    # before gen_elements, whose tags take their items
    import gen_earths
    gen_earths.run(sys.modules[__name__])
    # the salts and the air (0.123.0), the element goal's third stage: bromine freed from bittern by chlorine, iodine
    # from kelp ash, and krypton and xenon from the air column's heavy cut; after gen_earths, whose bittern it takes,
    # and before gen_elements, whose tags take its items
    import gen_halogens
    gen_halogens.run(sys.modules[__name__])
    # refinery leftovers (0.124.0), the element goal's fourth stage: the converter's vanadium slag and thermite, the
    # Bayer liquor's gallium, the zinc leach's cadmium, germanium and indium, the acid plant's selenium and thallium,
    # and gold quartz's tellurium; after gen_halogens, and before gen_elements, whose tags take its items
    import gen_refinery
    gen_refinery.run(sys.modules[__name__])
    # what stage 4's elements are for (0.125.0): the vanadium flow battery and the germanium transistor; after
    # gen_refinery, whose vanadium oxide, germanium and indium it takes, and gen_silicon, whose crucible it redraws
    import gen_refinery_uses
    gen_refinery_uses.run(sys.modules[__name__])
    # the platinum metals (0.126.0): aqua regia parting crude platinum into the six, the thermocouple and the palladium
    # membrane; after gen_refinery, whose ammonium chloride it takes, and before gen_elements, whose tags take its items
    import gen_platinum
    gen_platinum.run(sys.modules[__name__])
    # the hard metals (0.127.0): chromium and manganese by thermite, cobalt, molybdenum, tungsten and rhenium by
    # hydrogen, nickel by its carbonyl, fluorine by the Electrolyser in a nickel vat, and the Nichrome and Tungsten
    # Heaters and the Sintering Clamp; after gen_platinum and gen_ores, whose chalcopyrite and cassiterite give its
    # molybdenite and wolframite, and before gen_elements, whose tags take its items
    import gen_hard_metals
    gen_hard_metals.run(sys.modules[__name__])
    # the pegmatites (0.128.0): lithium from spodumene by the Electrolyser, rubidium and caesium crystallised as alums
    # and boiled out of their chlorides by calcium, and the lithium battery; after gen_hard_metals, whose cobalt oxide,
    # fluorine and nickel sheet it takes, and before gen_elements, whose tags take its items
    import gen_pegmatites
    gen_pegmatites.run(sys.modules[__name__])
    import gen_rare_earths
    gen_rare_earths.run(sys.modules[__name__])
    # what stage 8's rare earths are for (0.130.0): field magnets for Power Grid's generators, superconducting cable
    # and the Gas Lamp's mantle; after gen_rare_earths, whose metals, liquors and hydroxides it takes, and before
    # gen_elements, whose tags take its items
    import gen_rare_earth_uses
    gen_rare_earth_uses.run(sys.modules[__name__])
    # uranium ore and what decays out of it (0.131.0): uranium, radium, radon, actinium and protactinium, radiation, the
    # Radiation Counter and the Lead Pig; after gen_rare_earth_uses, whose thorium and gas mantle it says the
    # radioactivity of, and gen_pegmatites, whose caesium vapour seals its photomultiplier tube, and before
    # gen_elements, whose tags take its items
    import gen_uranium
    gen_uranium.run(sys.modules[__name__])
    # the graphite pile (0.132.0): graphite blocks, fuel channels pushed through with slugs, control rods, boilers on top,
    # spent fuel through the separation bank into neptunium, plutonium, technetium and promethium, targets climbing to
    # americium, curium, berkelium, californium, einsteinium and fermium, polonium from bismuth, waste fired into
    # glass; after gen_uranium, whose uranium, radium bead and radioactivity it takes, and before gen_elements,
    # whose tags take its items
    import gen_pile
    gen_pile.run(sys.modules[__name__])
    # the pile's uses (0.133.0): neptunium targets bred into plutonium-238 heat sources, lead telluride thermocouples,
    # the Radioisotope Generator and the polonium heater; after gen_pile, whose bank, liquors and polonium bead it takes,
    # and before gen_elements, whose tags take its items
    import gen_pile_uses
    gen_pile_uses.run(sys.modules[__name__])
    # the accelerator (0.134.0), the element goal's last stage: the cyclotron, copper or superconducting, firing beams
    # of light atoms into target wheels for astatine, francium and the elements past fermium, each caught in an Atom
    # Trap; liquid helium for its coils; after gen_pile_uses and gen_pile, whose targets' elements it coats wheels
    # with, and before gen_elements, whose tags take its traps
    import gen_accelerator
    gen_accelerator.run(sys.modules[__name__])
    # elements on their own (0.118.0): a tag for each element's items and fluids, whose tooltips draw its Bohr model,
    # and every element's name
    import gen_elements
    gen_elements.run(sys.modules[__name__])
    # last, once every schematic is written: which of their blocks are props (Scenery.showPlate)
    write_props()
    print('generated', len(VARIANTS), 'kinetic variants')
