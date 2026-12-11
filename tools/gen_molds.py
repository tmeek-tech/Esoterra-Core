"""
Sand molds as blocks (0.47.2, Taran's ask of 2026-11-29: the sand block mold and the sand ingot mold as 3D blocks
rather than items). gen_assets.py calls run() after gen_rocket, passing itself; this file owns the molds' textures,
block and item models, blockstates and loot tables, and adds them to the shovel's tag. Their names and tooltips are in
gen_assets' lang, with the rest of the crucible's.

A mold is rammed sand with its pattern's hollow sunk in the top and a runner cut from one edge to the hollow, as a
foundry's molds have, for the crucible's stream to fall in: the stream leaves the lip just in front of the crucible, so
it lands at the edge of the block in front, and a mold set there turns its runner to it (SandMoldBlock). The sizes here
are SandMoldBlock's, which the block's shape, the renderer drawing the metal and the JEI page read.

The sand is vanilla's, packed: a little darker and smoother than loose sand, and darker and smoother still where the
pattern was pressed into it. A mold with metal in it shows the metal in its hollow: drawn by SandMoldRenderer when set
down, and as a glowing face in the item's model, in that metal's own molten texture (0.82.0, gen_molten): the item's
"metal" property (McRemixClient) is the metal's place in MoltenMetal, a 64th for each (a 32nd until 0.129.0 brought
the metals to 31), as gen_assets' MOLTEN lists them.
"""
import gen_colours as C
import gen_decor as D

G = None  # gen_assets, set by run()

# pixels, as SandMoldBlock has them, facing north: x0, y0, z0, x1, y1, z1
MOLDS = {
    'sand_ingot_mold': {'body': (2, 0, 0, 14, 6, 16), 'hollow': (5, 3, 4, 11, 6, 13), 'runner': (6.5, 4, 0, 9.5, 6, 4)},
    'sand_block_mold': {'body': (0, 0, 0, 16, 14, 16), 'hollow': (3, 4, 3, 13, 14, 13),
                        'runner': (6.5, 12, 0, 9.5, 14, 3)},
}
SAND, INSIDE = 'esoterra_core:block/sand_mold', 'esoterra_core:block/sand_mold_inside'
# one 64th of the "metal" property for each molten metal, in MoltenMetal's order (a 32nd until 0.129.0 brought the
# metals to 31: a property past 1 is clamped, and every later metal would show the last one's)
METAL_STEP = 1 / 64


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()


# ------------------------------------------------------------------------------------------------ textures

def packed(darken, contrast):
    """Vanilla's sand, packed: each pixel's lightness drawn towards the mean by contrast, then all of it darkened by a
    share of its own lightness. Darkened as it is, sand goes olive, so its yellow is let down a little and it is
    warmed towards brown, as damp sand is."""
    img = C.jar_png(C.MC, 'assets/minecraft/textures/block/sand.png')
    px = img.load()
    labs = {(x, y): C.oklab(px[x, y][:3]) for y in range(img.height) for x in range(img.width)}
    mean = sum(L for L, _, _ in labs.values()) / len(labs)
    for (x, y), (L, a, b) in labs.items():
        px[x, y] = C.from_oklab(((mean + (L - mean) * contrast) * darken, a * 1.1 + 0.008, b * 0.92)) + (255,)
    return img


def textures():
    # rammed, it is a little darker and smoother than loose sand; where the pattern pressed it, smoother still, and
    # darker, being out of the light (the model's shading darkens its corners further)
    G.save_png(packed(0.92, 0.75), G.asset('textures', 'block', 'sand_mold.png'))
    G.save_png(packed(0.84, 0.45), G.asset('textures', 'block', 'sand_mold_inside.png'))


# ------------------------------------------------------------------------------------------------ models

UV = {'north': lambda a, b, c, d, e, f: [16 - b, 16 - d, 16 - a, 16 - c],
      'south': lambda a, b, c, d, e, f: [a, 16 - d, b, 16 - c],
      'west': lambda a, b, c, d, e, f: [e, 16 - d, f, 16 - c],
      'east': lambda a, b, c, d, e, f: [16 - f, 16 - d, 16 - e, 16 - c],
      'up': lambda a, b, c, d, e, f: [a, e, b, f],
      'down': lambda a, b, c, d, e, f: [a, 16 - f, b, 16 - e]}


def element(frm, to, faces, **extra):
    """A box, each of its faces in {side: texture} mapping its texture as vanilla maps a face inside one block, so the
    sand runs on from one box to the next; faces on the block's own sides are culled against what is next to it."""
    a, c, e = frm
    b, d, f = to
    on_edge = {'north': e == 0, 'south': f == 16, 'west': a == 0, 'east': b == 16, 'down': c == 0, 'up': d == 16}
    out = {}
    for side, tex in faces.items():
        out[side] = {'uv': UV[side](a, b, c, d, e, f), 'texture': tex}
        if on_edge[side]:
            out[side]['cullface'] = side
    return dict({'from': list(frm), 'to': list(to), 'faces': out}, **extra)


def sand_elements(body, hollow, runner):
    """The sand round the hollow and runner: a floor, walls on three sides, and the front wall in two with the runner
    cut between them, over a sill. Outside faces are packed sand, faces into the hollow or runner its inside."""
    bx0, by0, bz0, bx1, by1, bz1 = body
    hx0, hy0, hz0, hx1, hy1, hz1 = hollow
    rx0, ry0, rz0, rx1, ry1, rz1 = runner
    out, ins = '#sand', '#inside'
    sides = {'north': out, 'south': out, 'east': out, 'west': out}
    return [
        # the floor, its top the hollow's
        element((bx0, by0, bz0), (bx1, hy0, bz1), dict(sides, down=out, up=ins)),
        # the side walls
        element((bx0, hy0, bz0), (hx0, by1, bz1), {'west': out, 'north': out, 'south': out, 'up': out, 'east': ins}),
        element((hx1, hy0, bz0), (bx1, by1, bz1), {'east': out, 'north': out, 'south': out, 'up': out, 'west': ins}),
        # the back wall
        element((hx0, hy0, hz1), (hx1, by1, bz1), {'south': out, 'up': out, 'north': ins}),
        # the front wall either side of the runner, and the sill under it
        element((hx0, hy0, bz0), (rx0, by1, hz0), {'north': out, 'up': out, 'south': ins, 'east': ins}),
        element((rx1, hy0, bz0), (hx1, by1, hz0), {'north': out, 'up': out, 'south': ins, 'west': ins}),
        element((rx0, hy0, bz0), (rx1, ry0, hz0), {'north': out, 'up': ins, 'south': ins}),
    ]


def metal_elements(hollow, runner):
    """A full mold's metal, as the item shows it: half a pixel under the brim of the hollow and the runner, glowing."""
    hx0, hy0, hz0, hx1, hy1, hz1 = hollow
    rx0, ry0, rz0, rx1, ry1, rz1 = runner
    top = hy1 - 0.5
    face = {'up': '#metal'}
    glow = {'forge_data': {'block_light': 15, 'sky_light': 15}}
    elements = [element((hx0, top, hz0), (hx1, top, hz1), face, **glow),
                element((rx0, top, rz0), (rx1, top, hz0), face, **glow)]
    for e in elements:
        e['shade'] = False
    return elements


def models():
    for name, m in MOLDS.items():
        textures = {'sand': SAND, 'inside': INSIDE, 'particle': SAND}
        G.write_json(G.asset('models', 'block', name + '.json'), {
            'parent': 'minecraft:block/block', 'textures': textures, 'elements': sand_elements(**m)})
        # on a depot or belt Create draws an item at half its fixed size: a mold is drawn there at half a block, near
        # the size the flat mold was drawn
        display = {'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}
        # filled, it shows its metal: the last override that matches is the one drawn, so each metal's comes after
        # the plain filled one, in order
        metals = [metal for metal, _ in G.MOLTEN]
        overrides = [{'predicate': {'esoterra_core:filled': 1}, 'model': f'esoterra_core:item/{name}_filled'}]
        overrides += [{'predicate': {'esoterra_core:filled': 1, 'esoterra_core:metal': (k + 1) * METAL_STEP},
                       'model': f'esoterra_core:item/{name}_filled_{metal}'} for k, metal in enumerate(metals)]
        G.write_json(G.asset('models', 'item', name + '.json'), {
            'parent': f'esoterra_core:block/{name}', 'display': display, 'overrides': overrides})
        G.write_json(G.asset('models', 'item', name + '_filled.json'), {
            'parent': 'minecraft:block/block', 'display': display,
            'textures': dict(textures, metal=f'esoterra_core:block/molten_{metals[0]}_still'),
            'elements': sand_elements(**m) + metal_elements(m['hollow'], m['runner'])})
        for metal in metals:
            G.write_json(G.asset('models', 'item', f'{name}_filled_{metal}.json'), {
                'parent': f'esoterra_core:item/{name}_filled', 'textures': {'metal': f'esoterra_core:block/molten_{metal}_still'}})
        G.write_json(G.asset('blockstates', name + '.json'), {'variants': {
            f'facing={f}': dict({'model': f'esoterra_core:block/{name}'}, **({'y': y} if y else {}))
            for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})


# ------------------------------------------------------------------------------------------------ data

def loot():
    """Mined, a mold comes away whole, with what metal it holds, as SandMoldBlockEntity saves it."""
    for name in MOLDS:
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                       'entries': [{'type': 'minecraft:item', 'name': f'esoterra_core:{name}', 'functions': [{
                           'function': 'minecraft:copy_nbt', 'source': 'block_entity',
                           'ops': [{'source': key, 'target': key, 'op': 'replace'}
                                   for key in ('Metal', 'Amount', 'Cooling')]}]}]}],
            'random_sequence': f'esoterra_core:blocks/{name}'})


def tags():
    D.add_tag('minecraft', 'blocks', 'mineable/shovel', [f'esoterra_core:{name}' for name in MOLDS])
