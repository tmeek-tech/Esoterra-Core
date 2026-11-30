"""
Multiblocks built a block at a time (0.63.0, Taran: "Can you make it so multiblocks are placed one block at a time and
assemble into the multiblock when they're complete?"): each multiblock's item now sets down a core, a plain block the
rest is built round (com.mcremix.assembly). This writes the cores' blockstates, models and the few face textures they
need of their own, their loot (the multiblock's item; an engine's keeps crumpled legs), their tags and the text the
building shows. The formed blocks drop what was built into their place in code, so they have no loot tables.

Each core is a cube in its multiblock's own textures, its front, where it has one that shows which way the multiblock
will face (the hearth's taphole, the pad's flame trench vent, the hold's door, the nose's hatch), turned with its
facing.
"""
import os

from PIL import Image

G = None

# the face textures of each core: its sides, its front if it has one, its top and its bottom. A face given with a
# corner is cut from its multiblock's texture, sixteen pixels square from that corner (most of them are drawn two or
# three blocks across, a pixel to each sixteenth of a block, so a core keeps the size of their pixels); 'assembly/...'
# faces are put together in textures() below
CORES = {
    'arc_furnace': {'side': 'arc_furnace/transformer', 'up': 'arc_furnace/transformer_top',
                    'down': 'arc_furnace/steel'},
    'blast_furnace_hearth': {'side': ('blast_furnace/hearth_side', (8, 8)), 'front': 'assembly/hearth_front',
                             'up': 'blast_furnace/lining', 'down': 'blast_furnace/red_brick'},
    'blast_furnace_bosh': {'side': ('blast_furnace/bosh_side', (8, 8)), 'up': 'blast_furnace/lining',
                           'down': 'blast_furnace/lining'},
    'blast_furnace_stack': {'side': ('blast_furnace/stack_side', (8, 8)), 'up': 'blast_furnace/lining',
                            'down': 'blast_furnace/lining'},
    'blast_furnace_top': {'side': ('blast_furnace/top_cone', (8, 8)), 'up': 'assembly/top_mouth',
                          'down': 'blast_furnace/lining'},
    'hot_blast_stove': {'side': ('blast_furnace/stove_shell', (8, 8)), 'up': 'blast_furnace/steel',
                        'down': 'blast_furnace/red_brick'},
    # the pad's middle plate on each face: the flame trench's grate on top, a fuel port on the sides, a vent in front
    'launch_pad': {'side': ('rocket/pad_side', (24, 0)), 'front': ('rocket/pad_vent', (24, 0)),
                   'up': ('rocket/pad_top', (24, 24)), 'down': 'rocket/pad_bottom'},
    # a rocket section's top and bottom: the manway in the middle of its bulkhead
    'rocket_engine': {'side': ('rocket/iron', (8, 2)), 'up': ('rocket/bulkhead', (24, 24)),
                      'down': 'assembly/engine_bell'},
    'rocket_kerosene_tank': {'side': ('rocket/titanium', (8, 4)), 'up': ('rocket/bulkhead', (24, 24)),
                             'down': ('rocket/bulkhead', (24, 24))},
    'rocket_oxygen_tank': {'side': ('rocket/aluminium', (8, 8)), 'up': ('rocket/bulkhead', (24, 24)),
                           'down': ('rocket/bulkhead', (24, 24))},
    'rocket_hydrogen_tank': {'side': ('rocket/insulation', (8, 8)), 'up': ('rocket/bulkhead', (24, 24)),
                             'down': ('rocket/bulkhead', (24, 24))},
    'rocket_decoupler': {'side': ('rocket/decoupler', (8, 2)), 'up': ('rocket/bulkhead', (24, 24)),
                         'down': ('rocket/bulkhead', (24, 24))},
    'rocket_cargo_hold': {'side': ('rocket/navy', (8, 8)), 'front': 'assembly/hold_door',
                          'up': ('rocket/bulkhead', (24, 24)), 'down': ('rocket/bulkhead', (24, 24))},
    'rocket_nose': {'side': ('rocket/cabin_window', (8, 4)), 'front': ('rocket/cabin_hatch', (8, 4)),
                    'up': ('rocket/bulkhead', (24, 24)), 'down': ('rocket/bulkhead', (24, 24))},
}
# the formed multiblocks' blocks, whose loot tables go: they drop what was built into their place in code
FORMED = ['arc_furnace', 'arc_furnace_part', 'blast_furnace_hearth', 'blast_furnace_bosh', 'blast_furnace_stack',
          'blast_furnace_top', 'hot_blast_stove', 'launch_pad', 'rocket_engine', 'rocket_kerosene_tank',
          'rocket_oxygen_tank', 'rocket_hydrogen_tank', 'rocket_decoupler', 'rocket_cargo_hold', 'rocket_nose']


def run(gen):
    global G
    G = gen
    textures()
    models()
    data()
    tags()
    lang()


def tex_path(name):
    return G.asset('textures', 'block', *name.split('/')) + '.png'


def load(name):
    return Image.open(tex_path(name)).convert('RGBA')


# ------------------------------------------------------------------------------------------------ textures

def textures():
    # the hearth's front: its jacket with the taphole's brick arch at its foot, the hole and the brick round it
    jacket = load('blast_furnace/hearth_side').crop((8, 8, 24, 24))
    arch = load('blast_furnace/taphole').crop((1, 0, 13, 11))
    jacket.alpha_composite(arch, ((16 - arch.width) // 2, 16 - arch.height))
    G.save_png(jacket, tex_path('assembly/hearth_front'))
    # the top's: steel round the charging mouth
    steel = load('blast_furnace/steel')
    steel.alpha_composite(load('blast_furnace/mouth'))
    G.save_png(steel, tex_path('assembly/top_mouth'))
    # the engine's foot: its bell, seen from under it, in the iron of its body
    body = load('rocket/iron').crop((8, 8, 24, 24))
    body.alpha_composite(load('rocket/bell_16'))
    G.save_png(body, tex_path('assembly/engine_bell'))
    # the hold's door, shortened to a block's height: its top, a hinge, the handle, the other hinge and its foot
    navy = load('rocket/navy').crop((8, 8, 24, 24))
    door = load('rocket/hold_door')
    rows = [4, 5, 6, 9, 10, 11, 15, 16, 17, 23, 24, 25, 26, 27, 28]
    for y, row in enumerate(rows, start=1):
        navy.paste(door.crop((8, row, 24, row + 1)), (0, y))
    G.save_png(navy, tex_path('assembly/hold_door'))
    # the faces cut from bigger textures
    for name, faces in CORES.items():
        for face, source in faces.items():
            if isinstance(source, tuple):
                G.save_png(cut(*source), tex_path(cut_name(*source)))


def cut(name, corner):
    x, y = corner
    return load(name).crop((x, y, x + 16, y + 16))


def cut_name(name, corner):
    return f'assembly/{name.split("/")[-1]}_{corner[0]}_{corner[1]}'


def face_texture(source):
    return 'mcremix:block/' + (cut_name(*source) if isinstance(source, tuple) else source)


# ------------------------------------------------------------------------------------------------ models

def models():
    for name, faces in CORES.items():
        core = name + '_core'
        side = face_texture(faces['side'])
        textures = {'particle': side, 'north': face_texture(faces.get('front', faces['side'])),
                    'south': side, 'east': side, 'west': side,
                    'up': face_texture(faces['up']), 'down': face_texture(faces['down'])}
        G.write_json(G.asset('models', 'block', 'assembly', core + '.json'),
                     {'parent': 'minecraft:block/cube', 'textures': textures})
        model = f'mcremix:block/assembly/{core}'
        variants = {}
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            variant = {'model': model}
            if y:
                variant['y'] = y
            if name == 'rocket_engine':
                for crumpled in ('false', 'true'):
                    variants[f'crumpled={crumpled},facing={facing}'] = variant
            else:
                variants[f'facing={facing}'] = variant
        G.write_json(G.asset('blockstates', core + '.json'), {'variants': variants})


# ------------------------------------------------------------------------------------------------ data

def data():
    loot = lambda name, obj: G.write_json(G.data('mcremix', 'loot_tables', 'blocks', name + '.json'), obj)
    for name in CORES:
        table = G.loot_self(name)
        if name == 'rocket_engine':
            # an engine whose legs crumpled stays crumpled as an item until it's mended; a whole one stacks with new
            table['pools'][0]['entries'][0]['functions'] = [{
                'function': 'minecraft:copy_state', 'block': 'mcremix:rocket_engine_core', 'properties': ['crumpled'],
                'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'mcremix:rocket_engine_core',
                                'properties': {'crumpled': 'true'}}]}]
        loot(name + '_core', table)
    for name in FORMED:
        path = G.data('mcremix', 'loot_tables', 'blocks', name + '.json')
        if os.path.exists(path):
            os.remove(path)


def tags():
    import gen_decor as D
    cores = [f'mcremix:{name}_core' for name in CORES]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', cores)
    # a core takes the tool its multiblock takes: iron for a rocket's, stone for the rest
    rocket = [core for core in cores if 'rocket' in core or 'launch_pad' in core]
    D.add_tag('minecraft', 'blocks', 'needs_iron_tool', rocket)
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', [core for core in cores if core not in rocket])


# ------------------------------------------------------------------------------------------------ text

def lang():
    import gen_decor as D
    text = {
        'mcremix.assembly.count': '%s %s',
        'mcremix.assembly.needs': 'Needs %s',
        'mcremix.assembly.clear': 'Nothing missing: just clear the space it fills',
        'mcremix.assembly.blocked': '(%s in the way)',
        'mcremix.goggles.assembly.needs': 'Still to build:',
        'mcremix.goggles.assembly.ready': 'All there: assembling',
        'mcremix.jei.info.assembly': (
            'Set it down, then build round it: %s. The last block in assembles the lot. Hold one of its blocks, or '
            'wear goggles, to see where each goes.'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
