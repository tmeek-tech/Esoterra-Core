"""
The graphite pile (0.132.0), the tenth stage of the goal of collecting every element (design/periodic-table.md, stage
10), on the picks of cards 103 to 117 (project memory, element-goal-stage-10): the pile itself, and technetium,
promethium, polonium, neptunium, plutonium, americium, curium, berkelium, californium, einsteinium and fermium, which no
ore holds and a pile makes.

  graphite     petroleum coke, low in the boron that would eat a pile's neutrons, kneaded hot with pitch into blanks,
               baked Hot, and turned to graphite in the Arc Furnace. A fuel channel is a block of it bored through and
               lined with an aluminium tube (card 103), as Hanford's process tubes were
  fuel         a uranium ingot and an aluminium sheet make two slugs; zirconium, which lets neutrons by and holds to
               1,200 C, cans the later ones, sealed in helium by the Pressurizer. Pushed in at one end of a line, a slug
               shoves the rest along, and a full line takes a push only when something in it is done (card 103)
  control      boron carbide (boron oxide and coke in the Arc Furnace), cadmium, silver-indium-cadmium (mixed hot) and
               hafnium in a steel sheath, two rods a craft (cards 105, 109); gadolinium solution in a shaft stops a pile
               dead (card 115)
  start        a neutron source in a channel: radium and beryllium in steel, americium's, or a speck of californium
               (card 108)
  spent fuel   (card 110) a spent slug in hot nitric acid gives spent fuel liquor and xenon; the separation bank parts
               the liquor into uranium, plutonium, neptunium, technetium, promethium and fission waste. Hydrofluoric acid
               brings each element down as its fluoride, and calcium, barium or lithium takes it to a button in the
               Thermite Crucible (card 112); technetium's acid with ammonia gives ammonium pertechnetate, which hydrogen
               takes to a powder in a Steel Furnace, pressed and sintered into a bar
  targets      (card 111) bismuth, plutonium or curium sealed in an aluminium can and pushed through in place of a slug:
               bismuth becomes polonium, which plates itself onto silver out of hydrochloric acid, and argon carries
               it off the silver in a Steel Furnace at Hot, to come down as a bead; plutonium becomes americium and
               curium; curium, only where the flux is thickest, the elements past it, einsteinium and fermium so
               scarce that the Electrolyser plates them onto a platinum disc as a film
  waste        (card 114) fission waste liquor roasted dry, mixed with boron oxide and sand and fired Searing into a
               block of glass
  radiation    every slug, target and source in the pile's channels, and a running pile's own neutrons by its power
               (card 113, FuelChannelBlockEntity.radioactivity), written to data/esoterra_core/radioactivity/pile.json

art_pile.py draws the pictures (the graphite, the channel's faces, the rods, the slugs, targets and sources, the
buttons, films and bars, the vitrified waste); gen_chem_items.py the fluorides, charges, salts and powders; this file
writes the models, recipes, tags, loot, radioactivity, Ponder structures and text. gen_assets.py calls run() after
gen_uranium, passing itself.
"""
import gen_chem_items
import gen_decor as D
import gen_rare_earths as RE
import gen_uranium as U

G = None  # gen_assets, set by run()

# what the separation bank finds, and in what (card 110): each element by the liquor that holds it
# reduced by calcium, as uranium and plutonium are at Los Alamos (card 112), by barium, as americium and curium were
# first, in 1951, and by lithium, as promethium, berkelium and californium were
CALCIUM = ['neptunium', 'plutonium']
BARIUM = ['americium', 'curium']
LITHIUM = ['promethium', 'berkelium', 'californium']
REDUCED = CALCIUM + BARIUM + LITHIUM
FILMED = ['einsteinium', 'fermium']

# drawn as the chemicals' items are (gen_chem_items)
DRAWN = ([f'{e}_fluoride' for e in REDUCED] + [f'{e}_charge' for e in REDUCED]
         + ['ammonium_pertechnetate', 'technetium_powder', 'boron_carbide', 'calcined_waste', 'waste_glass_batch'])
# drawn by hand (art_pile)
HAND = (['green_carbon_blank', 'baked_carbon_blank', 'fuel_slug', 'zirconium_fuel_slug', 'spent_fuel_slug',
         'burnt_fuel_slug', 'bismuth_target', 'plutonium_target', 'curium_target', 'irradiated_bismuth_target',
         'irradiated_plutonium_target', 'irradiated_curium_target', 'radium_beryllium_source',
         'americium_beryllium_source', 'californium_source', 'pressed_technetium_bar', 'technetium_bar',
         'polonium_bead', 'platinum_disc', 'einsteinium_film', 'fermium_film']
        + [f'{e}_button' for e in REDUCED])
# Create's own drawing: zirconium's sheet in zirconium's shades, silver-indium-cadmium a silver a shade warmer
_AIC = [(0x5E, 0x5C, 0x58), (0x76, 0x74, 0x70), (0x8E, 0x8C, 0x87), (0xA5, 0xA3, 0x9E), (0xB8, 0xB6, 0xB0),
        (0xC8, 0xC6, 0xC0), (0xD6, 0xD4, 0xCE), (0xE4, 0xE2, 0xDC), (0xF4, 0xF2, 0xEC)]
# a silver nugget plated with polonium: silver dulled and cooled by the film (gen_old_metals' silver)
_PLATED = [(round(r * 0.86), round(g * 0.88), round(b * 0.94)) for r, g, b in
           [(0x55, 0x54, 0x50), (0x6F, 0x6E, 0x69), (0x8B, 0x8A, 0x85), (0xA6, 0xA5, 0xA0), (0xBF, 0xBE, 0xB9),
            (0xD5, 0xD4, 0xCF), (0xE6, 0xE5, 0xE1), (0xF2, 0xF1, 0xEE), (0xFC, 0xFC, 0xFA)]]
CREATE_SHAPED = [('zirconium_sheet', 'sheet', RE.SHADES['zirconium']), ('silver_indium_cadmium_ingot', 'ingot', _AIC),
                 ('polonium_plated_silver', 'nugget', _PLATED)]
# boron carbide's briquette: rutile's (gen_ingredient_items), flecked with boron oxide's glassy white
_BRIQUETTE_ROWS, _BRIQUETTE = RE._BRIQUETTE_ROWS, RE._BRIQUETTE
ART = {'boron_carbide_briquette': (_BRIQUETTE_ROWS, dict(_BRIQUETTE, G='#EEF0EE', g='#C8CCCA', q='#9A9E9C'))}

LOADS = ['empty', 'slug', 'spent', 'target', 'source']
RODS = {'boron_carbide': 'esoterra_core:boron_carbide', 'cadmium': '#forge:ingots/cadmium',
        'silver_indium_cadmium': 'esoterra_core:silver_indium_cadmium_ingot', 'hafnium': '#forge:ingots/hafnium'}

# ---- the chemistry, in mB
PASS = 250
# an element liquor's worth of a fluoride, film or salt, and the hydrofluoric acid that brings a fluoride down
PER_ITEM, HF = 100, 50
# what the bank finds in a pass of each liquor, in the order it leaves the bank, and the cells between outlets
SPENT_FUEL = [('uranium_liquor', 150, 0), ('plutonium_liquor', 8, 1), ('neptunium_liquor', 4, 1),
              ('technetium_liquor', 6, 0), ('promethium_liquor', 4, 2), ('fission_waste_liquor', 50, 0)]
PLUTONIUM_TARGET = [('plutonium_liquor', 50, 0), ('americium_liquor', 30, 1), ('curium_liquor', 20, 1),
                    ('fission_waste_liquor', 25, 0)]
CURIUM_TARGET = [('berkelium_liquor', 15, 0), ('californium_liquor', 15, 1), ('einsteinium_liquor', 6, 1),
                 ('fermium_liquor', 4, 1), ('curium_liquor', 60, 1), ('fission_waste_liquor', 25, 0)]
# the xenon a spent slug gives off as it dissolves (krypton too, a tenth as much, too little to keep)
XENON = 8
# what each target takes of the pile's neutrons, MJ, and the least flux it takes any at, kW (IrradiatingRecipe)
TARGETS = {'bismuth': (40, 0), 'plutonium': (150, 0), 'curium': (200, 100)}

# ---- radiation (card 113): what each thing gives at a block away, a dose a second (radiation/Radioactivity). A spent
# slug fills whoever carries it in a quarter of a minute; a running pile's own is the channels' (PileCore.DOSE_PER_KW)
ITEMS = {
    'esoterra_core:fuel_slug': 0.0008,
    'esoterra_core:zirconium_fuel_slug': 0.0008,
    'esoterra_core:spent_fuel_slug': 8.0,
    'esoterra_core:burnt_fuel_slug': 6.0,
    'esoterra_core:irradiated_bismuth_target': 3.0,
    'esoterra_core:plutonium_target': 0.05,
    'esoterra_core:irradiated_plutonium_target': 4.0,
    'esoterra_core:curium_target': 2.0,
    'esoterra_core:irradiated_curium_target': 8.0,
    'esoterra_core:radium_beryllium_source': 1.5,
    'esoterra_core:americium_beryllium_source': 0.8,
    'esoterra_core:californium_source': 3.0,
    'esoterra_core:ammonium_pertechnetate': 0.002,
    'esoterra_core:technetium_powder': 0.002,
    'esoterra_core:pressed_technetium_bar': 0.002,
    'esoterra_core:technetium_bar': 0.002,
    'esoterra_core:polonium_plated_silver': 4.0,
    'esoterra_core:polonium_bead': 4.0,
    'esoterra_core:einsteinium_film': 3.0,
    'esoterra_core:fermium_film': 3.0,
    'esoterra_core:calcined_waste': 6.0,
    'esoterra_core:waste_glass_batch': 4.0,
    'esoterra_core:vitrified_waste': 1.0,
}
# each metal's fluoride, charge and button alike: the button's activity
METALS = {'neptunium': 0.01, 'plutonium': 0.05, 'americium': 0.3, 'curium': 2.0, 'promethium': 0.2,
          'berkelium': 0.3, 'californium': 6.0}
for _e, _a in METALS.items():
    for _form in ('fluoride', 'charge', 'button'):
        ITEMS[f'esoterra_core:{_e}_{_form}'] = _a
BLOCKS = {'esoterra_core:vitrified_waste': 1.0}
FLUIDS = {
    'esoterra_core:spent_fuel_liquor': 30.0,
    'esoterra_core:fission_waste_liquor': 40.0,
    'esoterra_core:plutonium_liquor': 0.5,
    'esoterra_core:neptunium_liquor': 0.1,
    'esoterra_core:technetium_liquor': 0.02,
    'esoterra_core:promethium_liquor': 2.0,
    'esoterra_core:americium_liquor': 3.0,
    'esoterra_core:curium_liquor': 20.0,
    'esoterra_core:berkelium_liquor': 3.0,
    'esoterra_core:californium_liquor': 60.0,
    'esoterra_core:einsteinium_liquor': 30.0,
    'esoterra_core:fermium_liquor': 30.0,
    'esoterra_core:plutonium_target_liquor': 16.0,
    'esoterra_core:curium_target_liquor': 32.0,
    'esoterra_core:polonium_liquor': 16.0,
}


def run(gen):
    global G
    G = gen
    textures()
    models()
    loot()
    tags()
    recipes()
    data()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures

def textures():
    import gen_car_items
    item_png = lambda img, name: G.save_png(img, G.asset('textures', 'item', name + '.png'))
    for name in DRAWN:
        item_png(gen_chem_items.texture(name), name)
    for name, shape, shades in CREATE_SHAPED:
        item_png(G.create_item_texture(shape, shades), name)
    for name, art in ART.items():
        item_png(gen_car_items.texture(name, art), name)


def items():
    """Every plain item this file adds (the slugs, targets and sources are items too, with their own classes)."""
    return DRAWN + HAND + list(ART) + [name for name, _, _ in CREATE_SHAPED]


# ------------------------------------------------------------------------------------------------ models

# a pillar along each axis, as logs are turned
AXES = {'y': {}, 'z': {'x': 90}, 'x': {'x': 90, 'y': 90}}


def rod_model(kind):
    """A control rod along y: a column twelve pixels across, its absorber showing through the sheath's windows."""
    side, end = '#side', '#end'
    return {'parent': 'minecraft:block/block',
            'textures': {'side': f'esoterra_core:block/{kind}_control_rod_side',
                         'end': f'esoterra_core:block/{kind}_control_rod_end',
                         'particle': f'esoterra_core:block/{kind}_control_rod_side'},
            'elements': [{'from': [2, 0, 2], 'to': [14, 16, 14], 'faces': {
                'north': {'texture': side, 'uv': [2, 0, 14, 16]}, 'south': {'texture': side, 'uv': [2, 0, 14, 16]},
                'west': {'texture': side, 'uv': [2, 0, 14, 16]}, 'east': {'texture': side, 'uv': [2, 0, 14, 16]},
                'up': {'texture': end, 'uv': [2, 2, 14, 14], 'cullface': 'up'},
                'down': {'texture': end, 'uv': [2, 2, 14, 14], 'cullface': 'down'}}}]}


# A channel's glow (FuelChannelBlock.GLOW: the flux in it) and its can's heat (HEAT: dull red, cherry, orange), 0 to 3
GLOWS = HEATS = range(4)
# the block light hot graphite shines by at each heat, as bright as it looks (its light on the world is GraphiteBlock's)
GRAPHITE_SHINES = {1: 8, 2: 11, 3: 14}
# the bore's opening at each end, columns and rows 5 to 10 of the end (art_pile.BORE), and how deep it goes
BORE_FROM, BORE_TO, BORE_DEEP = 5, 11, 3


def channel_model(end, inside, lit):
    """
    A fuel channel along y (the block states turn it): a block of graphite whose ends are open in the middle (end, its
    bore see-through, so the model is cut out), and at each end the bore going three pixels in, its far end and its
    four walls drawn from inside (rows 5 to 10 and 0 to 2 of its columns). Each piece of the bore goes with its end's
    face when something solid stands against that end, as a line's channels do against each other. Lit (the line
    running or its can hot, or on fire), the bore shines by its own light, unshaded, as the glow is its own.
    """
    end, inside = f'esoterra_core:block/{end}', f'esoterra_core:block/{inside}'
    a, b, d = BORE_FROM, BORE_TO, BORE_DEEP
    side = {'texture': '#side', 'uv': [0, 0, 16, 16]}
    elements = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': dict(
        {face: dict(side, cullface=face) for face in ('north', 'south', 'east', 'west')},
        up={'texture': '#end', 'uv': [0, 0, 16, 16], 'cullface': 'up'},
        down={'texture': '#end', 'uv': [0, 0, 16, 16], 'cullface': 'down'})}]
    for top in (True, False):
        cull = 'up' if top else 'down'
        y0, y1 = (16 - d, 16) if top else (0, d)
        # the walls run from the lip (row 0) in: at the top end that is down the face, at the bottom end up it
        wall_uv = [a, 0, b, d] if top else [a, d, b, 0]
        pieces = [
            ([a, y0 - 1, a] if top else [a, y1, a], [b, y0, b] if top else [b, y1 + 1, b],
             'up' if top else 'down', [a, a, b, b]),
            ([a - 1, y0, a], [a, y1, b], 'east', wall_uv),
            ([b, y0, a], [b + 1, y1, b], 'west', wall_uv),
            ([a, y0, a - 1], [b, y1, a], 'south', wall_uv),
            ([a, y0, b], [b, y1, b + 1], 'north', wall_uv),
        ]
        for frm, to, face, uv in pieces:
            element = {'from': frm, 'to': to, 'faces': {face: {'texture': '#inside', 'uv': uv, 'cullface': cull}}}
            if lit:
                element['shade'] = False
                element['forge_data'] = {'block_light': 15, 'sky_light': 15}
            elements.append(element)
    # lit flat (0.139.0): a nozzle standing out of its end takes its light from the air in front of it (nozzle_model),
    # and a block's parts are lit one way
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
            'textures': {'particle': 'esoterra_core:block/graphite_block', 'side': 'esoterra_core:block/graphite_block',
                         'end': end, 'inside': inside},
            'elements': elements}


# The nozzle on a line's open end, drawn pointing up from the top of the block, from the face out to its mouth six
# pixels proud: (from, to, what it is, faces), each face 'front' (drawn where it lies, seen from in front), 'side'
# (from its strip, by how deep it is) or 'back' (the ring's, in its shadow). A steel flange 2 to 14 across bolted to
# the face, the hole through it the bore's (5 to 11); an aluminium tube round the bore, its corners cut; a steel ring
# round its mouth, its corners cut. Faces that only meet another piece or the face are left out
NOZZLE_PIECES = [
    # the flange
    ((2, 16, 2), (14, 17, 5), 'flange', {'up': 'front', 'north': 'side', 'west': 'side', 'east': 'side'}),
    ((2, 16, 11), (14, 17, 14), 'flange', {'up': 'front', 'south': 'side', 'west': 'side', 'east': 'side'}),
    ((2, 16, 5), (5, 17, 11), 'flange', {'up': 'front', 'west': 'side'}),
    ((11, 16, 5), (14, 17, 11), 'flange', {'up': 'front', 'east': 'side'}),
    # the tube
    ((5, 17, 4), (11, 21, 5), 'tube', {'north': 'side', 'west': 'side', 'east': 'side'}),
    ((5, 17, 11), (11, 21, 12), 'tube', {'south': 'side', 'west': 'side', 'east': 'side'}),
    ((4, 17, 5), (5, 21, 11), 'tube', {'west': 'side', 'north': 'side', 'south': 'side'}),
    ((11, 17, 5), (12, 21, 11), 'tube', {'east': 'side', 'north': 'side', 'south': 'side'}),
    # the ring
    ((4, 21, 3), (12, 22, 5), 'ring', {'up': 'front', 'down': 'back', 'north': 'side', 'west': 'side', 'east': 'side'}),
    ((4, 21, 11), (12, 22, 13), 'ring', {'up': 'front', 'down': 'back', 'south': 'side', 'west': 'side',
                                         'east': 'side'}),
    ((3, 21, 5), (5, 22, 11), 'ring', {'up': 'front', 'down': 'back', 'west': 'side', 'north': 'side',
                                       'south': 'side'}),
    ((11, 21, 5), (13, 22, 11), 'ring', {'up': 'front', 'down': 'back', 'east': 'side', 'north': 'side',
                                         'south': 'side'}),
    # the bore down it, from its mouth to the face: a plane on each side
    ((4, 16, 5), (5, 22, 11), 'lining', {'east': 'side'}),
    ((11, 16, 5), (12, 22, 11), 'lining', {'west': 'side'}),
    ((5, 16, 4), (11, 22, 5), 'lining', {'south': 'side'}),
    ((5, 16, 11), (11, 22, 12), 'lining', {'north': 'side'}),
]
# how far out its mouth stands, pixels
NOZZLE_OUT = 6
# each piece's texture, and where its strip lies: the row (or column) a depth from the mouth is drawn at, less the depth
NOZZLE_STRIPS = {'flange': ('#flange', -5, -5), 'tube': ('#tube', -1, -1), 'ring': ('#nozzle', 15, 0),
                 'lining': ('#lining', 0, 0)}
# the nozzle turned to point each way: a point drawn pointing up, and a face direction drawn pointing up, where they go
_TURNS = {
    'up': (lambda x, y, z: (x, y, z), lambda x, y, z: (x, y, z)),
    'down': (lambda x, y, z: (x, 16 - y, z), lambda x, y, z: (x, -y, z)),
    'north': (lambda x, y, z: (x, z, 16 - y), lambda x, y, z: (x, z, -y)),
    'south': (lambda x, y, z: (x, z, y), lambda x, y, z: (x, z, y)),
    'east': (lambda x, y, z: (y, z, x), lambda x, y, z: (y, z, x)),
    'west': (lambda x, y, z: (16 - y, z, x), lambda x, y, z: (-y, z, x)),
}
_NORMALS = {(0, 1, 0): 'up', (0, -1, 0): 'down', (0, 0, -1): 'north', (0, 0, 1): 'south', (1, 0, 0): 'east',
            (-1, 0, 0): 'west'}
_FACE_NORMALS = {name: n for n, name in _NORMALS.items()}
# The game's own way of taking a face's texture from its place, as seen from in front of it, upright: for each face, the
# axis and end its left edge (u0), right (u1), top (v0) and bottom (v1) lie at, and the value there
_UV = {'north': (('x', 1), ('x', 0), ('y', 1), ('y', 0)), 'south': (('x', 0), ('x', 1), ('y', 1), ('y', 0)),
       'west': (('z', 0), ('z', 1), ('y', 1), ('y', 0)), 'east': (('z', 1), ('z', 0), ('y', 1), ('y', 0)),
       'up': (('x', 0), ('x', 1), ('z', 0), ('z', 1)), 'down': (('x', 0), ('x', 1), ('z', 1), ('z', 0))}
_FLIP = {'north': {'x': True, 'y': True}, 'south': {'y': True}, 'west': {'y': True}, 'east': {'z': True, 'y': True},
         'up': {}, 'down': {'z': True}}


def _depth(point, at):
    """How deep under the mouth of a nozzle pointing {point} a place on its axis is, pixels."""
    up = {'up': at, 'down': 16 - at, 'north': 16 - at, 'south': at, 'east': at, 'west': 16 - at}[point]
    return 16 + NOZZLE_OUT - up


def nozzle_model(point, lining, lit):
    """
    The nozzle on an open end, pointing {point} (NOZZLE_PIECES, turned in place rather than by the block state, so its
    fronts are drawn upright and lit from the upper left whichever way it points), its bore lined with lining (by the
    line's glow, or the fire); lit, the lining shines by its own light. Every face goes with the end's face, so the
    nozzle is drawn only where nothing solid stands in front of it, and takes its light from the air there.
    """
    place, normal = _TURNS[point]
    axis_out = 'xyz'[[abs(v) for v in _FACE_NORMALS[point]].index(1)]
    elements = []
    for frm, to, what, faces in NOZZLE_PIECES:
        a, b = place(*frm), place(*to)
        lo, hi = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]
        box = {k: (lo[i], hi[i]) for i, k in enumerate('xyz')}
        tex, row_at, col_at = NOZZLE_STRIPS[what]
        out = {}
        for face, kind in faces.items():
            side = _NORMALS[normal(*_FACE_NORMALS[face])]
            edges = _UV[side]
            uv = []
            for i, (axis, end) in enumerate(edges):
                at = box[axis][end]
                along = axis == axis_out
                if kind == 'side' and along:
                    uv.append(_depth(point, at) + (col_at if i < 2 else row_at))
                elif kind == 'back' and i >= 2:
                    uv.append(14 if i == 2 else 15)
                else:
                    uv.append(16 - at if _FLIP[side].get(axis) else at)
            out[side] = {'texture': tex, 'uv': [uv[0], uv[2], uv[1], uv[3]], 'cullface': point}
        element = {'from': lo, 'to': hi, 'faces': out}
        if what == 'lining' and lit:
            element['shade'] = False
            element['forge_data'] = {'block_light': 15, 'sky_light': 15}
        elements.append(element)
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
            'textures': {'particle': 'esoterra_core:block/fuel_channel_flange',
                         'flange': 'esoterra_core:block/fuel_channel_flange',
                         'tube': 'esoterra_core:block/fuel_channel_tube',
                         'nozzle': 'esoterra_core:block/fuel_channel_nozzle',
                         'lining': f'esoterra_core:block/{lining}'},
            'elements': elements}


# the end of a channel along each axis a nozzle stands on: its lower, its higher
ENDS = {'y': ('down', 'up'), 'z': ('north', 'south'), 'x': ('west', 'east')}


def models():
    for name in items():
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    D.model('vitrified_waste', {'parent': 'minecraft:block/cube_all',
                                'textures': {'all': 'esoterra_core:block/vitrified_waste'}})
    D.states('vitrified_waste', {'variants': {'': {'model': 'esoterra_core:block/vitrified_waste'}}})
    D.item_model('vitrified_waste', {'parent': 'esoterra_core:block/vitrified_waste'})
    # graphite: machined bars, laid like logs, their ends showing at the block's ends; four looks the game picks among
    # block by block (0.139.0), so a pile's face doesn't read as a grid
    looks = ['graphite_block'] + [f'graphite_block_{n}' for n in (2, 3, 4)]
    for look in looks:
        D.model(look, {'parent': 'minecraft:block/cube_column', 'textures': {
            'end': 'esoterra_core:block/' + look.replace('graphite_block', 'graphite_block_end'),
            'side': 'esoterra_core:block/' + look}})
        # run hot, its outside glows (GraphiteBlock.HEAT), by its own light as well as the world's
        for heat in (1, 2, 3):
            end = 'esoterra_core:block/' + look.replace('graphite_block', 'graphite_block_end') + f'_heat{heat}'
            side = f'esoterra_core:block/{look}_heat{heat}'
            D.model(f'{look}_heat{heat}', {
                'parent': 'minecraft:block/block', 'textures': {'particle': side, 'end': end, 'side': side},
                'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16],
                              'forge_data': {'block_light': GRAPHITE_SHINES[heat], 'sky_light': 0},
                              'faces': {face: {'texture': '#end' if face in ('up', 'down') else '#side',
                                               'cullface': face}
                                        for face in ('north', 'south', 'east', 'west', 'up', 'down')}}]})
    D.states('graphite_block', {'variants': {
        f'axis={axis},heat={heat}': [dict(model='esoterra_core:block/' + look + (f'_heat{heat}' if heat else ''),
                                          **turn) for look in looks]
        for axis, turn in AXES.items() for heat in HEATS}})
    D.item_model('graphite_block', {'parent': 'esoterra_core:block/graphite_block'})

    # the channel: graphite along its sides, its bore open at each end (0.139.0), three pixels deep, its far end showing
    # what the line holds there, or the fire; running, it glows (channel_model)
    for load in LOADS:
        for glow in GLOWS:
            for heat in HEATS:
                D.model(f'fuel_channel_{load}_glow{glow}_heat{heat}', channel_model(
                    f'fuel_channel_end_glow{glow}_heat{heat}', f'fuel_channel_inside_{load}_glow{glow}_heat{heat}',
                    glow or heat))
    D.model('fuel_channel_burning', channel_model('fuel_channel_end_burning', 'fuel_channel_inside_burning', True))
    for point in _TURNS:
        for glow in GLOWS:
            D.model(f'fuel_channel_nozzle_{point}_glow{glow}',
                    nozzle_model(point, f'fuel_channel_nozzle_glow{glow}', glow))
        D.model(f'fuel_channel_nozzle_{point}_burning', nozzle_model(point, 'fuel_channel_nozzle_burning', True))
    # the block, then a nozzle on each open end (0.139.0), lit by the line's glow or its fire
    parts = []
    for axis, turn in AXES.items():
        parts.append({'when': {'axis': axis, 'burning': 'true'},
                      'apply': dict(model='esoterra_core:block/fuel_channel_burning', **turn)})
        for load in LOADS:
            for glow in GLOWS:
                for heat in HEATS:
                    parts.append({'when': {'axis': axis, 'burning': 'false', 'load': load, 'glow': str(glow),
                                           'heat': str(heat)},
                                  'apply': dict(model=f'esoterra_core:block/fuel_channel_{load}_glow{glow}_heat{heat}',
                                                **turn)})
    for axis, (low, high) in ENDS.items():
        for end, point in (('nozzle_low', low), ('nozzle_high', high)):
            parts.append({'when': {'axis': axis, end: 'true', 'burning': 'true'},
                          'apply': {'model': f'esoterra_core:block/fuel_channel_nozzle_{point}_burning'}})
            for glow in GLOWS:
                parts.append({'when': {'axis': axis, end: 'true', 'burning': 'false', 'glow': str(glow)},
                              'apply': {'model': f'esoterra_core:block/fuel_channel_nozzle_{point}_glow{glow}'}})
    D.states('fuel_channel', {'multipart': parts})
    D.item_model('fuel_channel', {'parent': 'esoterra_core:block/fuel_channel_empty_glow0_heat0'})

    for kind in RODS:
        name = f'{kind}_control_rod'
        D.model(name, rod_model(kind))
        D.states(name, {'variants': {f'axis={axis}': dict(model=f'esoterra_core:block/{name}', **turn)
                                     for axis, turn in AXES.items()}})
        D.item_model(name, {'parent': f'esoterra_core:block/{name}'})


# ------------------------------------------------------------------------------------------------ data

def loot():
    for name in ('graphite_block', 'fuel_channel', 'vitrified_waste'):
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))
    # a rod comes away with its wear (ControlRodBlock.wear reads it back)
    for kind in RODS:
        name = f'{kind}_control_rod'
        G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                       'entries': [{'type': 'minecraft:item', 'name': f'esoterra_core:{name}', 'functions': [{
                           'function': 'minecraft:copy_state', 'block': f'esoterra_core:{name}',
                           'properties': ['wear']}]}]}],
            'random_sequence': f'esoterra_core:blocks/{name}'})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    rods = [f'{kind}_control_rod' for kind in RODS]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', m(['graphite_block', 'fuel_channel', 'vitrified_waste'] + rods))
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', m(rods))
    D.add_tag('forge', 'items', 'plates/zirconium', m(['zirconium_sheet']))
    D.add_tag('forge', 'items', 'plates', m(['zirconium_sheet']))
    # the control rods, as one: the quest book asks for any of them
    D.add_tag('esoterra_core', 'items', 'control_rods', m(rods))
    D.add_tag('esoterra_core', 'items', 'fuel_slugs', m(['fuel_slug', 'zirconium_fuel_slug']))
    D.add_tag('esoterra_core', 'items', 'neutron_sources', m(['radium_beryllium_source', 'americium_beryllium_source',
                                                              'californium_source']))


def data():
    G.write_json(G.data('esoterra_core', 'radioactivity', 'pile.json'),
                 {'items': ITEMS, 'blocks': BLOCKS, 'fluids': FLUIDS})
    # hidden, with no display: PileCore gives it to whoever stands near a pile gone critical, for The Pile's milestone
    G.write_json(G.data('esoterra_core', 'advancements', 'pile', 'critical.json'),
                 {'criteria': {'critical': {'trigger': 'minecraft:impossible'}}, 'requirements': [['critical']]})


def bank(liquor, results):
    """The separation bank's recipe for {@code liquor}: its results in the order they leave, with their gaps."""
    G.recipe(f'separating/{liquor}', {
        'type': 'esoterra_core:separating', 'ingredients': [{'fluid': f'esoterra_core:{liquor}', 'amount': PASS}],
        'results': [{'fluid': f'esoterra_core:{name}', 'amount': amount} for name, amount, _ in results],
        'gaps': [gap for _, _, gap in results]})


def recipes():
    item = G.item
    tag = lambda name: {'tag': name}
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    water = lambda amount: {'fluid': 'minecraft:water', 'amount': amount}
    mr = lambda name, count=1: item(f'esoterra_core:{name}', count)
    mixing = lambda name, ingredients, results, heat=None: G.recipe(f'mixing/{name}', dict(
        {'type': 'create:mixing', 'ingredients': ingredients, 'results': results},
        **({'heatRequirement': heat} if heat else {})))
    shapeless = lambda name, ingredients, result: G.recipe(f'crafting/{name}', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ingredients, 'result': result})
    aluminium = tag('forge:plates/aluminium')
    steel = tag('forge:plates/steel')

    # ---- graphite: petroleum coke, low in boron, kneaded hot with pitch, baked, and graphitised in the Arc Furnace,
    # as the Acheson furnaces did for the first piles; the channel bored through and lined with aluminium (card 103)
    mixing('green_carbon_blank', [mr('petroleum_coke'), mr('petroleum_coke'), fluid('pitch', 100)],
           [mr('green_carbon_blank', 2)], heat='heated')
    G.firing('baked_carbon_blank', mr('green_carbon_blank'), 'esoterra_core:baked_carbon_blank', 'hot', 300)
    G.recipe('arc_furnace/graphite_block', {
        'type': 'esoterra_core:arc_furnace', 'energy': 16000, 'ingredients': [mr('baked_carbon_blank')],
        'results': [mr('graphite_block')]})
    shapeless('fuel_channel', [mr('graphite_block'), aluminium], mr('fuel_channel'))

    # ---- fuel: an ingot canned in aluminium sheet makes two slugs; zirconium's sheet, pressed, cans them sealed in
    # helium, which carries their heat across to the can
    shapeless('fuel_slug', [tag('forge:ingots/uranium'), aluminium], mr('fuel_slug', 2))
    G.recipe('pressing/zirconium_sheet', {'type': 'create:pressing', 'ingredients': [tag('forge:ingots/zirconium')],
                                          'results': [mr('zirconium_sheet')]})
    import gen_vacuum as V
    G.recipe('vacuum_sealing/zirconium_fuel_slug', {
        'type': 'esoterra_core:vacuum_sealing',
        'ingredients': [tag('forge:ingots/uranium'), tag('forge:plates/zirconium'), fluid('helium', 10)],
        'results': [mr('zirconium_fuel_slug', 2)], 'min_speed': V.TUBE, 'heat': 'hot', 'processingTime': V.SEAL_TICKS})

    # ---- control rods (cards 105, 109): boron carbide from boron oxide and coke in the Arc Furnace
    # (2 B2O3 + 7 C -> B4C + 6 CO); silver-indium-cadmium mixed hot, four of silver to one of indium and a little
    # cadmium; each absorber in a steel sheath, two rods a craft
    G.recipe('compacting/boron_carbide_briquette', {
        'type': 'create:compacting', 'ingredients': [mr('boron_oxide'), mr('boron_oxide'), tag('esoterra_core:coke'),
                                                     fluid('pitch', 50)],
        'results': [mr('boron_carbide_briquette')]})
    G.recipe('arc_furnace/boron_carbide', {
        'type': 'esoterra_core:arc_furnace', 'energy': 24000, 'ingredients': [mr('boron_carbide_briquette')],
        'results': [mr('boron_carbide')]})
    mixing('silver_indium_cadmium_ingot', [tag('forge:ingots/silver')] * 4 + [tag('forge:ingots/indium')]
           + [tag('forge:nuggets/cadmium')] * 3, [mr('silver_indium_cadmium_ingot', 5)], heat='heated')
    for kind, absorber in RODS.items():
        key = tag(absorber[1:]) if absorber.startswith('#') else item(absorber)
        G.recipe(f'crafting/{kind}_control_rod', {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['S', 'X', 'S'],
            'key': {'S': steel, 'X': key}, 'result': mr(f'{kind}_control_rod', 2)})

    # ---- neutron sources (card 108): an alpha emitter mixed with beryllium, whose nuclei its alphas knock neutrons
    # out of, sealed in steel; californium splits by itself and needs none
    shapeless('radium_beryllium_source', [mr('radium_bead'), mr('beryllium_pebbles'), mr('beryllium_pebbles'), steel],
              mr('radium_beryllium_source'))
    shapeless('americium_beryllium_source', [mr('americium_button'), mr('beryllium_pebbles'),
                                             mr('beryllium_pebbles'), steel], mr('americium_beryllium_source', 2))
    shapeless('californium_source', [mr('californium_button'), steel], mr('californium_source', 2))

    # ---- targets (card 111): sealed in aluminium, and what the neutrons make of them
    shapeless('bismuth_target', [tag('forge:ingots/bismuth'), aluminium], mr('bismuth_target', 2))
    shapeless('plutonium_target', [mr('plutonium_button'), aluminium], mr('plutonium_target'))
    shapeless('curium_target', [mr('curium_button'), aluminium], mr('curium_target'))
    for target, (fluence, least) in TARGETS.items():
        G.recipe(f'irradiating/{target}_target', {
            'type': 'esoterra_core:irradiating', 'ingredients': [mr(f'{target}_target')],
            'results': [mr(f'irradiated_{target}_target')], 'fluence': fluence, 'min_flux': least})

    # ---- spent fuel (card 110): a spent slug in hot nitric acid, its xenon given off; a burnt one is half gone up
    # the chimney already. The bank parts the liquor; the targets' liquors likewise
    mixing('spent_fuel_liquor', [mr('spent_fuel_slug'), fluid('nitric_acid', PASS)],
           [fluid('spent_fuel_liquor', PASS), fluid('xenon', XENON)], heat='heated')
    mixing('spent_fuel_liquor_from_burnt', [mr('burnt_fuel_slug'), fluid('nitric_acid', PASS)],
           [fluid('spent_fuel_liquor', PASS // 2)], heat='heated')
    mixing('plutonium_target_liquor', [mr('irradiated_plutonium_target'), fluid('nitric_acid', PASS)],
           [fluid('plutonium_target_liquor', PASS)], heat='heated')
    mixing('curium_target_liquor', [mr('irradiated_curium_target'), fluid('nitric_acid', PASS)],
           [fluid('curium_target_liquor', PASS)], heat='heated')
    bank('spent_fuel_liquor', SPENT_FUEL)
    bank('plutonium_target_liquor', PLUTONIUM_TARGET)
    bank('curium_target_liquor', CURIUM_TARGET)

    # ---- the metals (card 112): each liquor's fluoride brought down by hydrofluoric acid, a charge of it with three
    # nuggets of what takes its fluorine, lit in the Thermite Crucible
    slag = {'calcium': mr('fluorite'), 'barium': None, 'lithium': mr('lithium_fluoride')}
    for metal, elements in (('calcium', CALCIUM), ('barium', BARIUM), ('lithium', LITHIUM)):
        for e in elements:
            mixing(f'{e}_fluoride', [fluid(f'{e}_liquor', PER_ITEM), fluid('hydrofluoric_acid', HF)],
                   [mr(f'{e}_fluoride')])
            shapeless(f'{e}_charge', [mr(f'{e}_fluoride')] + [tag(f'forge:nuggets/{metal}')] * 3, mr(f'{e}_charge'))
            G.recipe(f'thermite/{e}', {
                'type': 'esoterra_core:thermite', 'processingTime': 100, 'ingredients': [mr(f'{e}_charge')],
                'results': [mr(f'{e}_button')] + ([slag[metal]] if slag[metal] else [])})
    # einsteinium and fermium plated onto a platinum disc by the Electrolyser, the disc the cathode
    G.recipe('pressing/platinum_disc', {'type': 'create:pressing', 'ingredients': [tag('forge:nuggets/platinum')],
                                        'results': [mr('platinum_disc')]})
    for e in FILMED:
        G.recipe(f'electrolysis/{e}_film', {
            'type': 'esoterra_core:electrolysis', 'charge': 200,
            'ingredients': [fluid(f'{e}_liquor', PER_ITEM), mr('platinum_disc')],
            'results': [mr(f'{e}_film'), fluid('oxygen', 10)]})

    # ---- technetium: its acid with ammonia gives the salt, hydrogen at Searing the metal (as rhenium's is), pressed
    # and sintered into a bar as tantalum and molybdenum are
    mixing('ammonium_pertechnetate', [fluid('technetium_liquor', PER_ITEM), fluid('ammonia', 25)],
           [mr('ammonium_pertechnetate')])
    G.recipe('steel_furnace/technetium_powder', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'searing', 'processingTime': 100, 'catalyst_lasts': 100,
        'ingredients': [mr('ammonium_pertechnetate'), fluid('hydrogen', 100)],
        'results': [mr('technetium_powder'), water(100)]})
    G.recipe('compacting/pressed_technetium_bar', {'type': 'create:compacting', 'ingredients': [mr('technetium_powder')] * 4,
                                                   'results': [mr('pressed_technetium_bar')]})
    G.recipe('sintering/technetium_bar', {'type': 'esoterra_core:sintering', 'energy': 100000, 'min_power': 2000,
                                          'ingredients': [mr('pressed_technetium_bar')],
                                          'results': [mr('technetium_bar')]})

    # ---- polonium: an irradiated bismuth target in hot hydrochloric acid; a silver nugget in the liquor takes the
    # polonium onto itself, the bismuth coming back; a Steel Furnace at Hot boils the polonium off into a bead, the
    # silver spent
    mixing('polonium_liquor', [mr('irradiated_bismuth_target'), fluid('hydrochloric_acid', PASS)],
           [fluid('polonium_liquor', PASS)], heat='heated')
    mixing('polonium_plated_silver', [fluid('polonium_liquor', PASS), tag('forge:nuggets/silver')],
           [mr('polonium_plated_silver'), item('esoterra_core:bismuth_nugget', 4)])
    # argon sweeps the hot chamber, carrying the polonium off the silver to condense as a bead, and comes out again; a
    # Steel Furnace works from a fluid, so the plated nugget lies in the chamber as its one item, 10 mB a nugget
    G.recipe('steel_furnace/polonium_bead', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 200, 'catalyst_lasts': 10,
        'ingredients': [mr('polonium_plated_silver'), fluid('argon', 10)],
        'results': [mr('polonium_bead'), fluid('argon', 10)]})

    # ---- waste (card 114): the liquor roasted dry, with boron oxide and sand, fired Searing into glass
    G.recipe('boiling/calcined_waste', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [fluid('fission_waste_liquor', PASS)], 'results': [mr('calcined_waste')]})
    shapeless('waste_glass_batch', [mr('calcined_waste'), mr('boron_oxide'), item('minecraft:sand'),
                                    item('minecraft:sand')], mr('waste_glass_batch'))
    G.firing('vitrified_waste', mr('waste_glass_batch'), 'esoterra_core:vitrified_waste', 'searing', 400)


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    fuel_channel/intro (PileScenes.intro): the pile the quest book points to, five blocks a side from (1,1,1) to
    (5,5,5) in the middle of a plate seven across (0.139.0; eight a side before), its four lines running along z a block
    in from its faces (x and y 2 and 4), each holding a slug but the first of the line at x 2, y 4, empty for the
    scene's source, and the last of the line at x 4, y 4, spent, for its push to shove out; against that line's far end
    a chute, windowed but for its foot, down into a chest on the plate, to catch what's shoved out; and a boiler three
    across on its top at the back (x 1 to 3, z 3 to 5), a steam engine on its north side and the engine's shaft two
    blocks out. Each line's open ends wear their nozzles. The scene builds the pile up layer by layer and shows the
    boiler later.

    fuel_channel/rods (PileScenes.rods, 0.139.0): a bigger pile, eight blocks a side from (1,1,1) to (8,8,8) on a plate
    ten across, its sixteen lines along z two blocks apart (x and y even), every channel holding a slug; a shaft down
    through it at (5, y, 5) from the top to y 2, with four cadmium control rods standing over it (y 9 to 12) to be
    lowered in; and a thermocouple on the middle of its north face, at (5, 5, 0) on the graphite at (5, 5, 1).

    fuel_channel/fire (PileScenes.fire): one line of channels, five long, through a slab of graphite three high and
    three wide, open at both ends, and a lamp post.
    """
    def channel(load, n, z, open_low=True, open_high=True):
        return ('esoterra_core:fuel_channel', {'axis': 'z', 'burning': 'false', 'load': load,
                                               'nozzle_low': str(z == 1 and open_low).lower(),
                                               'nozzle_high': str(z == n and open_high).lower()},
                {'id': ('string', 'esoterra_core:fuel_channel')})

    b = {}
    G.plate(b, 7, 'plant')
    n = 5
    for x in range(1, n + 1):
        for y in range(1, n + 1):
            for z in range(1, n + 1):
                if x % 2 == 0 and y % 2 == 0:
                    # the source line's first channel empty, and the pushed line's last slug spent, to be shoved out
                    load = 'empty' if (x, y, z) == (2, 4, 1) else 'spent' if (x, y, z) == (4, 4, n) else 'slug'
                    # the pushed line's far end stands against the chute: no nozzle there
                    b[(x, y, z)] = channel(load, n, z, open_high=(x, y) != (4, 4))
                else:
                    b[(x, y, z)] = ('esoterra_core:graphite_block', {'axis': 'z', 'heat': '0'})
    # the catch at that line's far end: a chute from its bore down into a chest, windowed so the slug is seen falling,
    # but for its foot
    for y, shape in ((4, 'window'), (3, 'window'), (2, 'normal')):
        b[(4, y, 6)] = ('create:chute', {'facing': 'down', 'shape': shape, 'waterlogged': 'false'},
                        {'id': ('string', 'create:chute')})
    b[(4, 1, 6)] = ('minecraft:chest', {'facing': 'south', 'type': 'single', 'waterlogged': 'false'},
                    {'id': ('string', 'minecraft:chest')})
    # the boiler, joined as Create's own steam engine scene joins one (gen_assets.gen_boiler_ponder)
    controller = (1, 6, 3)
    for x in (1, 2, 3):
        for z in (3, 4, 5):
            pos = (x, 6, z)
            nbt = {'id': ('string', 'create:fluid_tank'), 'LastKnownPos': G.block_pos_nbt(pos), 'Luminosity': ('int', 0),
                   'Boiler': ('compound', {'Supply': ('float', 0.0), 'ActiveHeat': ('int', 0), 'PassiveHeat': ('byte', 0),
                                           'Engines': ('int', 1 if pos == controller else 0), 'Whistles': ('int', 0),
                                           'Update': ('byte', 0)})}
            if pos == controller:
                nbt.update({'Size': ('int', 3), 'Height': ('int', 1), 'Window': ('byte', 0),
                            'TankContent': ('compound', {'FluidName': ('string', 'minecraft:water'),
                                                         'Amount': ('int', 36000)})})
            else:
                nbt['Controller'] = G.block_pos_nbt(controller)
            b[pos] = ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'plain'}, nbt)
    b[(2, 6, 2)] = ('create:steam_engine', {'face': 'wall', 'facing': 'north', 'waterlogged': 'false'},
                    {'id': ('string', 'create:steam_engine'), 'ScrollValue': ('int', 0)})
    b[(2, 6, 0)] = ('create:powered_shaft', {'axis': 'x', 'waterlogged': 'false'},
                    {'id': ('string', 'create:powered_shaft'), 'Direction': ('int', 1),
                     'EnginePos': G.block_pos_nbt((0, 0, -2)), 'EnginePower': ('float', 0.0),
                     'EngineType': ('string', 'create:steam_engine')})
    G.save_structure('fuel_channel/intro', (7, 7, 7), b)

    b = {}
    G.plate(b, 10, 'plant')
    n = 8
    for x in range(1, n + 1):
        for y in range(1, n + 1):
            for z in range(1, n + 1):
                if x % 2 == 0 and y % 2 == 0:
                    b[(x, y, z)] = channel('slug', n, z)
                elif (x, z) == (5, 5) and y > 1:
                    continue  # the rods' shaft, from the top down
                else:
                    b[(x, y, z)] = ('esoterra_core:graphite_block', {'axis': 'z', 'heat': '0'})
    for y in (9, 10, 11, 12):
        b[(5, y, 5)] = ('esoterra_core:cadmium_control_rod', {'axis': 'y', 'wear': '0'})
    b[(5, 5, 0)] = ('esoterra_core:thermocouple', {'face': 'wall', 'facing': 'north', 'power': '0', 'sunk': 'false'},
                    {'id': ('string', 'esoterra_core:thermocouple')})
    G.save_structure('fuel_channel/rods', (10, 13, 10), b)

    b = {}
    G.plate(b, 7, 'plant')
    for x in range(2, 5):
        for y in range(1, 4):
            for z in range(1, 6):
                if (x, y) == (3, 2):
                    b[(x, y, z)] = channel('slug', 5, z)
                else:
                    b[(x, y, z)] = ('esoterra_core:graphite_block', {'axis': 'z', 'heat': '0'})
    # the lamp at the plate's south-west corner, off to the right of the view: at the far corner it stood above the top
    G.lamp_post(b, 0, 6)
    G.save_structure('fuel_channel/fire', (7, 5, 7), b)


# ------------------------------------------------------------------------------------------------ text

NAMES = {
    'green_carbon_blank': 'Green Carbon Blank', 'baked_carbon_blank': 'Baked Carbon Blank',
    'zirconium_sheet': 'Zirconium Sheet', 'fuel_slug': 'Fuel Slug', 'zirconium_fuel_slug': 'Zirconium Fuel Slug',
    'spent_fuel_slug': 'Spent Fuel Slug', 'burnt_fuel_slug': 'Burnt Fuel Slug',
    'boron_carbide_briquette': 'Boron Carbide Briquette', 'boron_carbide': 'Boron Carbide',
    'silver_indium_cadmium_ingot': 'Silver-Indium-Cadmium Ingot',
    'radium_beryllium_source': 'Radium-Beryllium Source', 'americium_beryllium_source': 'Americium-Beryllium Source',
    'californium_source': 'Californium Source', 'bismuth_target': 'Bismuth Target',
    'plutonium_target': 'Plutonium Target', 'curium_target': 'Curium Target',
    'irradiated_bismuth_target': 'Irradiated Bismuth Target',
    'irradiated_plutonium_target': 'Irradiated Plutonium Target',
    'irradiated_curium_target': 'Irradiated Curium Target', 'ammonium_pertechnetate': 'Ammonium Pertechnetate',
    'technetium_powder': 'Technetium Powder', 'pressed_technetium_bar': 'Pressed Technetium Bar',
    'technetium_bar': 'Technetium Bar', 'polonium_plated_silver': 'Polonium-Plated Silver',
    'polonium_bead': 'Polonium Bead', 'platinum_disc': 'Platinum Disc', 'einsteinium_film': 'Einsteinium Film',
    'fermium_film': 'Fermium Film', 'calcined_waste': 'Calcined Waste', 'waste_glass_batch': 'Waste Glass Batch',
}
for _e in REDUCED:
    for _form in ('fluoride', 'charge', 'button'):
        NAMES[f'{_e}_{_form}'] = f'{_e.title()} {_form.title()}'
BLOCK_NAMES = {'graphite_block': 'Block of Graphite', 'fuel_channel': 'Fuel Channel',
               'boron_carbide_control_rod': 'Boron Carbide Control Rod', 'cadmium_control_rod': 'Cadmium Control Rod',
               'silver_indium_cadmium_control_rod': 'Silver-Indium-Cadmium Control Rod',
               'hafnium_control_rod': 'Hafnium Control Rod', 'vitrified_waste': 'Vitrified Waste'}

# each metal's button: when it was found, and where, and what it is for
BUTTONS = {
    'neptunium': ('Named for Neptune, the planet past Uranus, as it is the element past uranium. McMillan and Abelson '
                  'found it at Berkeley in 1940, in uranium struck by neutrons.'),
    'plutonium': ('Named for Pluto, past Neptune. Seaborg\'s team made the first speck at Berkeley in 1941; by 1945 '
                  'Hanford\'s piles were making it by the kilogram, in slugs like yours.'),
    'americium': ('Named for the Americas, as europium, just above it, is for Europe. A smoke alarm holds a fraction '
                  'of a microgram of it.'),
    'curium': ('Named for Marie and Pierre Curie. It is so radioactive that a piece of it is warm to the touch, warmed '
               'by its own decay.'),
    'promethium': ('The last of the rare earths to be found, in 1945, in uranium\'s fission products: none of its '
                   'atoms last, so none were left in the Earth to find. Named for Prometheus, who stole fire.'),
    'berkelium': ('Named for Berkeley, where it was made in 1949: its first few atoms came of americium struck by '
                  'helium nuclei in a cyclotron.'),
    'californium': ('Named for California. One of its atoms in thirty splits all by itself, giving off neutrons: '
                    'a speck of it starts a reactor.'),
}


def lang():
    text = {f'block.esoterra_core.{name}': shown for name, shown in BLOCK_NAMES.items()}
    for name, shown in NAMES.items():
        text[f'item.esoterra_core.{name}'] = shown
    tip = lambda name, line, kind='item': text.__setitem__(f'{kind}.esoterra_core.{name}.tooltip.summary', line)

    # ---- graphite and the pile
    tip('green_carbon_blank', 'Petroleum coke and pitch, kneaded hot. Fire it _Hot_ to bake the pitch into carbon.')
    tip('baked_carbon_blank', (
        'Hard, but not graphite yet. An _Arc Furnace_ turns it to graphite, a block of it from each blank.'))
    tip('graphite_block', (
        'Graphite pure enough for a pile, made from _petroleum coke_: the least trace of boron in it would eat the '
        'neutrons. It slows them so uranium can catch them. Stack it with _fuel channels_ _5_ or more blocks a side.'),
        'block')
    text['block.esoterra_core.graphite_block.tooltip.condition1'] = 'Under a boiler'
    text['block.esoterra_core.graphite_block.tooltip.behaviour1'] = (
        'A running pile\'s graphite heats a _boiler_ on its top: _1_ a block once it is _200 C_, _2_ once it is '
        '_400 C_.')
    text['block.esoterra_core.graphite_block.tooltip.condition2'] = 'Run hot'
    text['block.esoterra_core.graphite_block.tooltip.behaviour2'] = (
        'Past _525 C_ a pile\'s graphite glows on its outside, brightest in the middle of its faces: dull red, then '
        'cherry past _700 C_, orange past _900 C_.')
    tip('fuel_channel', (
        'A block of graphite bored through and lined with aluminium, for a line of _slugs_. Channels end to end make a '
        'line; run them through the pile every other row.'), 'block')
    text['block.esoterra_core.fuel_channel.tooltip.condition1'] = 'Pushed into'
    text['block.esoterra_core.fuel_channel.tooltip.behaviour1'] = (
        'Something put in at an _end_ shoves the line along. A _full_ line only takes it once something in it is '
        '_done_, shoving that out of the far end. Funnels, chutes and arms push too.')
    text['block.esoterra_core.fuel_channel.tooltip.condition2'] = 'Sneaking'
    text['block.esoterra_core.fuel_channel.tooltip.behaviour2'] = (
        'With a slug in hand, shoves one through regardless. With an empty hand, pulls out the one at that end.')
    tip('zirconium_sheet', (
        'Zirconium holds to _1,200 C_ and lets neutrons pass, once its _hafnium_ is parted out: the two are always '
        'found together, and hafnium eats neutrons.'))
    tip('fuel_slug', (
        'Uranium canned in aluminium. Push it through a _fuel channel_. The can fails if the slug stays past _400 C_ '
        'for _10_ seconds, and then the slug burns.'))
    tip('zirconium_fuel_slug', (
        'Uranium canned in zirconium, sealed in helium. It holds to _1,200 C_, so a pile can run far hotter on it.'))
    tip('spent_fuel_slug', (
        'A slug that has given all it will: full of fission products, with a little _plutonium_ bred in it. Dissolve '
        'it in hot _nitric acid_, and never carry it for long.'))
    tip('burnt_fuel_slug', (
        'What is left of a slug whose can failed. Half of what was in it went up the chimney.'))
    tip('boron_carbide_briquette', 'Fire it in an _Arc Furnace_ for boron carbide.')
    tip('boron_carbide', 'Third hardest of all materials, after diamond and cubic boron nitride. Its boron eats neutrons.')
    tip('silver_indium_cadmium_ingot', (
        'Silver, indium and cadmium, each eating neutrons of different speeds. Many of the world\'s water reactors are '
        'held by rods of it.'))
    for kind in RODS:
        tip(f'{kind}_control_rod', {
            'boron_carbide': 'Eats neutrons hungrily, and lasts longer than cadmium.',
            'cadmium': 'Eats neutrons as hungrily as boron carbide, and wears out sooner. Chicago Pile-1 was held by cadmium.',
            'silver_indium_cadmium': 'Eats a little less, and lasts twice as long as boron carbide.',
            'hafnium': 'Eats a little less again, and lasts longest: each atom takes neutron after neutron. Navy reactors use hafnium.',
        }[kind], 'block')
        text[f'block.esoterra_core.{kind}_control_rod.tooltip.condition1'] = 'In a pile'
        text[f'block.esoterra_core.{kind}_control_rod.tooltip.behaviour1'] = (
            'Anywhere inside a pile\'s box, in a gap in its graphite, it eats neutrons, most in the middle. Moved by a '
            '_piston_, _gantry_ or _rope pulley_, it counts while it moves. It wears as it works, and keeps its wear '
            'when broken.')
    text['block.esoterra_core.control_rod.worn'] = 'Worn %s%%'
    tip('radium_beryllium_source', (
        'Radium\'s rays knock neutrons out of beryllium. Push it into a _fuel channel_ to start a pile, rather than '
        'waiting for the uranium\'s own few stray neutrons.'))
    tip('americium_beryllium_source', 'Twice as many neutrons as radium\'s, and far gentler to carry.')
    tip('californium_source', 'A speck of californium, which splits by itself: five times radium\'s neutrons.')

    # ---- targets
    tip('bismuth_target', (
        'Push it through a pile in place of a slug: each neutron it takes turns a bismuth atom into _polonium_.'))
    tip('plutonium_target', 'In a pile, its plutonium takes neutron after neutron: _americium_, then _curium_.')
    tip('curium_target', (
        'Only in the thickest flux, where a fresh slug would make _100 kW_, does curium take neutrons fast enough to '
        'climb past itself.'))
    tip('irradiated_bismuth_target', 'Dissolve it in hot _hydrochloric acid_.')
    tip('irradiated_plutonium_target', 'Dissolve it in hot _nitric acid_, and part it in a separation bank.')
    tip('irradiated_curium_target', (
        'Dissolve it in hot _nitric acid_. A bank of _10_ cells parts out all it holds, and your curium back.'))
    text['item.esoterra_core.fuel_slug.burnt'] = 'Burnt %s%%'
    text['item.esoterra_core.target.irradiated'] = 'Irradiated %s%%'

    # ---- the metals
    for e in REDUCED:
        how = {'calcium': 'calcium', 'barium': 'barium', 'lithium': 'lithium'}[
            'calcium' if e in CALCIUM else 'barium' if e in BARIUM else 'lithium']
        tip(f'{e}_fluoride', f'Shapeless craft it with three _{how} nuggets_ for a charge.')
        tip(f'{e}_charge', f'Light it in a _Thermite Crucible_: {how} takes the fluorine, and the metal sinks.')
        tip(f'{e}_button', BUTTONS[e])
    tip('ammonium_pertechnetate', (
        'The salt technetium is sold as. A _Steel Furnace_ takes it to the metal with _hydrogen_ at _Searing_.'))
    tip('technetium_powder', 'Press four into a bar, and sinter it.')
    tip('pressed_technetium_bar', 'Sinter it in a _Sintering Clamp_.')
    tip('technetium_bar', (
        'The first element ever made by people, in 1937, from molybdenum struck in a cyclotron. Its name is Greek for '
        'artificial: none of its atoms last, so the Earth has none.'))
    tip('polonium_plated_silver', 'A silver nugget coated with polonium. Lay it in a _Steel Furnace_ at _Hot_ and run _argon_ over it: the polonium boils off and comes down as a bead.')
    tip('polonium_bead', (
        'The Curies\' first find, in 1898, named for Marie\'s Poland. It glows blue in the dark, the air round it lit '
        'by its rays. With beryllium, it gave Chadwick the neutron in 1932.'))
    tip('platinum_disc', 'The Electrolyser plates _einsteinium_ or _fermium_ onto it, as their cathode.')
    tip('einsteinium_film', (
        'Found in 1952 in the fallout of the first hydrogen bomb, and named for Einstein. Too scarce to make a '
        'button of: a film this thin is all there is.'))
    tip('fermium_film', (
        'Found with einsteinium in the hydrogen bomb\'s fallout, and named for Fermi, who built the first pile. The '
        'heaviest element a reactor can make.'))
    tip('calcined_waste', 'Mix it with _boron oxide_ and _sand_, and fire it _Searing_ into glass.')
    tip('waste_glass_batch', 'Fire it _Searing_.')
    tip('vitrified_waste', (
        'Fission waste locked in glass. It will give off radiation for centuries, but nothing leaches out of it.'),
        'block')

    # ---- the channel's goggles and messages
    text.update({
        'esoterra_core.goggles.pile.title': 'Graphite Pile:',
        'esoterra_core.goggles.pile.size': '%s × %s × %s, %s slugs',
        'esoterra_core.goggles.pile.shut_down': 'Shut down',
        'esoterra_core.goggles.pile.starting': 'Starting up',
        'esoterra_core.goggles.pile.power': 'Making %s',
        'esoterra_core.goggles.pile.graphite': 'Graphite %s C: %s',
        'esoterra_core.goggles.pile.heat.0': 'too cold for a boiler',
        'esoterra_core.goggles.pile.heat.1': 'warms a boiler',
        'esoterra_core.goggles.pile.heat.2': 'heats a boiler 1 a block',
        'esoterra_core.goggles.pile.heat.3': 'heats a boiler 2 a block',
        'esoterra_core.goggles.pile.k': 'Multiplies neutrons by %s',
        'esoterra_core.goggles.pile.doubling': ', doubling every %s',
        'esoterra_core.goggles.pile.channel': 'This Channel:',
        'esoterra_core.goggles.pile.empty': 'Empty',
        'esoterra_core.goggles.pile.burnt': ', %s%% burnt',
        'esoterra_core.goggles.pile.slug': 'Making %s, at %s C (its can fails at %s C)',
        'esoterra_core.goggles.pile.irradiated': 'Irradiated %s%%',
        'esoterra_core.goggles.pile.too_little': 'The flux here makes %s: it needs %s',
        'esoterra_core.goggles.pile.burning': 'On fire: water on the line puts it out',
        'esoterra_core.fuel_channel.full': 'The line is full, and nothing in it is done yet. Sneak to shove one through',
        'esoterra_core.fuel_channel.blocked': 'Nothing beyond the far end takes what would come out',
        'esoterra_core.fuel_channel.burning': 'The line is on fire',
        'esoterra_core.fuel_channel.not_an_end': 'Push in at the end of a line',
        'esoterra_core.fuel_channel.wont_fit': 'Only slugs, targets and neutron sources fit a channel',
        'esoterra_core.jei.irradiating': 'Irradiating',
        'esoterra_core.jei.irradiating.fluence': '%s MJ of neutrons',
        'esoterra_core.jei.irradiating.min_flux': 'Flux: %s',
        'esoterra_core.jei.irradiating.how': (
            'Push it through a running pile\'s fuel channel. It is done once it has taken that many MJ of neutrons, '
            'counted as the power a fresh slug would make where it lies: a thick flux does it sooner'),
        'esoterra_core.jei.irradiating.thin': 'It takes none where a fresh slug would make less than %s',
        'esoterra_core.jei.info.pile': (
            'A graphite pile is blocks of graphite stacked with fuel channels, all touching, five or more blocks a '
            'side, a line of channels every other row and column with graphite on all four sides of each. Fuel slugs '
            'pushed through the channels give off neutrons, which the graphite slows so the uranium catches them and '
            'splits, giving more: a pile big enough, with enough slugs spread through it, makes more than it loses, '
            'and its power climbs until its own heat holds it steady. Five blocks a side with four lines runs itself '
            'at about 300 C; a bigger pile runs far hotter, past what aluminium cans stand, unless rods hold it back. '
            'A neutron source in a channel starts it. Create\'s boilers on its top draw its heat. A Thermocouple '
            'bolted to it reads its heat, and Engineer\'s goggles on any channel show how it stands. Run hot, its '
            'graphite glows red on the outside, brighter the hotter it gets.'),
        'esoterra_core.jei.info.control_rods': (
            'Anything in a gap inside a pile\'s box that eats neutrons holds it back, the more the nearer the middle: '
            'control rods, and gadolinium solution, worth two and a half rods a block. A rod carried by a piston, '
            'gantry or rope pulley counts while it moves, so a pile is run by sliding rods in and out of a shaft '
            'through it: in, it runs cooler; out, hotter. A shaft of rods down its middle stops a pile up to eight '
            'blocks a side. Flood a shaft with gadolinium solution to stop a pile dead.'),
        'esoterra_core.jei.info.pile_fire': (
            'A pile with a can within 50 C of its limit rings an alarm. A slug hotter than its can holds, aluminium '
            '400 C or zirconium 1,200 C, for more than ten seconds bursts its can and burns. The fire pours radioactive smoke out of the line\'s open ends, and once the graphite '
            'is 250 C it spreads along the line and to the lines beside it. Water touching any block of a burning '
            'line puts the whole line out, as water put out Windscale\'s pile in 1957.'),
        'entity.esoterra_core.fallout_cloud': 'Radioactive Smoke',
    })

    # ---- the liquors' buckets
    buckets = {f'item.esoterra_core.{name.split(":")[1]}_bucket': activity for name, activity in FLUIDS.items()}
    for liquor, line in (
            ('spent_fuel_liquor', 'A bank of _10_ separation cells parts out _uranium_, _plutonium_, _neptunium_, '
                                  '_technetium_, _promethium_ and the waste.'),
            ('fission_waste_liquor', 'Boil it dry in a basin over heat into calcined waste, for glass.'),
            ('plutonium_target_liquor', 'A bank of _5_ separation cells parts out _plutonium_, _americium_ and '
                                        '_curium_.'),
            ('curium_target_liquor', 'A bank of _10_ separation cells parts out _berkelium_, _californium_, '
                                     '_einsteinium_, _fermium_ and your _curium_ back.'),
            ('technetium_liquor', 'Stir in _ammonia_ to bring down _ammonium pertechnetate_.'),
            ('einsteinium_liquor', 'An _Electrolyser_ plates it onto a _platinum disc_.'),
            ('fermium_liquor', 'An _Electrolyser_ plates it onto a _platinum disc_.'),
            ('polonium_liquor', 'Drop in a _silver nugget_: the polonium plates itself onto it.')):
        text[f'item.esoterra_core.{liquor}_bucket.tooltip.summary'] = line
    for e in REDUCED:
        text[f'item.esoterra_core.{e}_liquor_bucket.tooltip.summary'] = (
            f'Stir in _hydrofluoric acid_ to bring down _{e} fluoride_.')

    radioactive = {}
    for name, activity in ITEMS.items():
        key = 'block.esoterra_core.vitrified_waste' if name == 'esoterra_core:vitrified_waste' else \
            f'item.{name.replace(":", ".")}'
        radioactive[key] = activity

    def merge(obj):
        obj.update(text)
        for table, stack in ((radioactive, 64), (buckets, 1)):
            for key, activity in table.items():
                n = 1
                while obj.get(f'{key}.tooltip.condition{n}') not in (None, 'Radioactive'):
                    n += 1
                obj[f'{key}.tooltip.condition{n}'] = 'Radioactive'
                obj[f'{key}.tooltip.behaviour{n}'] = U.how_radioactive(activity, stack)

    D.merge_json(G.asset('lang', 'en_us.json'), merge)
