"""
The salts and the air (0.123.0), the third stage of the goal of collecting every element (design/periodic-table.md,
stage 3), on the picks of cards 20, 21 and 31 to 34 (project memory, element-goal-stage-3): bromine, iodine, krypton
and xenon, four elements hiding in the sea's salts and in the air in shares too small for anyone to notice until the
1800s.

  bromine   bittern (gen_earths) with chlorine stirred through it in a vat turns orange as the chlorine takes the
            bromide's place and frees the bromine (Cl2 + 2 Br- -> 2 Cl- + Br2): bromine liquor, which the glass still or
            the steel column boils at Warm, the bromine coming over first at 59 C and spent bittern left behind (card
            31), still rich enough in magnesium for slaked lime (the esoterra_core:bittern fluid tag). Bromine is a
            heavy red-brown liquid that fumes away in a choking cloud wherever it's spilt (card 33) and burns through
            aluminium pipes, pumps and tanks; every other metal, and glass, holds it (card 32)
  iodine    kelp ash soaked in water gives kelp liquor; heated with sulfuric acid in a basin it frees its iodide as a
            violet vapour (2 I- + 2 H2SO4 -> I2 + SO2 + SO4 2- + 2 H2O), which sets into crystals only on a coil
            condenser fitted to the basin (card 20); with none, the batch's iodine drifts off and is lost (card 34)
  krypton   the air column gathers the air's krypton and xenon, which boil well above its oxygen, at its very bottom as
  xenon     crude krypton, a mB for every 81.5 buckets of liquid air split (ten times their real share, card 21), and a
            pipe on the bottom face of its bottom section draws it off (gen_air's recipe, Column); a second air column
            splits it into krypton (-153 C) and xenon (-108 C), 929 to 71, and each is sealed into ampoules as the other
            gases are (gen_elements)

This file writes their models, recipes, tags, Ponder structure and text; iodine's texture is gen_chem_items.py's, the
liquids' and gases' gen_fluids', the ampoules' art_elements'. gen_assets.py calls run() after gen_earths, passing
itself.
"""
import gen_chem_items
import gen_decor as D

G = None  # gen_assets, set by run()

# drawn as the chemicals' items are (gen_chem_items)
DRAWN = ['iodine']
# a batch of bromine liquor in the still, and what comes of it: the bromine over first, the spent bittern left
LIQUOR_BATCH, BROMINE_CUT = 1000, 50
# the air's krypton and xenon in crude krypton, by volume: 11.4 and 0.87 parts in a million (ten times real, card 21)
KRYPTON_CUT, XENON_CUT = 929, 71


def run(gen):
    global G
    G = gen
    textures()
    models()
    tags()
    recipes()
    lang()
    ponder_schematics()


# ------------------------------------------------------------------------------------------------ textures and models

def textures():
    for name in DRAWN:
        G.save_png(gen_chem_items.texture(name), G.asset('textures', 'item', name + '.png'))


def models():
    for name in DRAWN:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


# ------------------------------------------------------------------------------------------------ data

def tags():
    # what goes off as a vapour when a basin makes it, setting again only on a coil condenser (Sublimation)
    D.add_tag('esoterra_core', 'items', 'sublimes', ['esoterra_core:iodine'])
    # what burns through aluminium's pipes, pumps and tanks (FluidHeat.attacks; card 32)
    D.add_tag('esoterra_core', 'fluids', 'burns_aluminium', ['esoterra_core:bromine', 'esoterra_core:flowing_bromine'])
    # bittern, its bromine taken or not: either makes magnesium hydroxide (gen_earths)
    D.add_tag('esoterra_core', 'fluids', 'bittern', ['esoterra_core:bittern', 'esoterra_core:flowing_bittern',
                                                     'esoterra_core:spent_bittern', 'esoterra_core:flowing_spent_bittern'])
    # bromine fumes choking whoever is in them (BromineCloud), as chlorine does; armour does nothing for it
    G.write_json(G.data('esoterra_core', 'damage_type', 'bromine.json'),
                 {'message_id': 'esoterra_core.bromine', 'scaling': 'when_caused_by_living_non_player',
                  'exhaustion': 0.0})
    D.add_tag('minecraft', 'damage_type', 'bypasses_armor', ['esoterra_core:bromine'])


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}

    # ---- bromine: chlorine stirred through bittern in a vat frees its bromine, turning it orange (a gas, so only a
    # vat keeps it), and the still boils the bromine off at 59 C, leaving spent bittern
    G.recipe('vat_mixing/bromine_liquor', {
        'type': 'esoterra_core:vat_mixing', 'processingTime': 100,
        'ingredients': [fluid('bittern', 500), fluid('chlorine', 25)],
        'results': [fluid('bromine_liquor', 500)]})
    G.recipe('distilling/bromine_liquor', {
        'type': 'esoterra_core:distilling', 'heat': 'warm', 'processingTime': 600,
        'ingredients': [fluid('bromine_liquor', LIQUOR_BATCH)],
        'results': [fluid('bromine', BROMINE_CUT), fluid('spent_bittern', LIQUOR_BATCH - BROMINE_CUT)],
        'boiling_points': [59, 100], 'close': [False]})

    # ---- iodine: kelp ash soaked in water, and the liquor heated with sulfuric acid, which frees the iodine as a
    # violet vapour and is itself turned into sulfur dioxide; four kelp ash to an iodine
    G.recipe('mixing/kelp_liquor', {
        'type': 'create:mixing',
        'ingredients': [item('esoterra_core:kelp_ash'), item('esoterra_core:kelp_ash'),
                        {'fluid': 'minecraft:water', 'amount': 250}],
        'results': [fluid('kelp_liquor', 250)]})
    G.recipe('mixing/iodine', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [fluid('kelp_liquor', 500), fluid('sulfuric_acid', 50)],
        'results': [item('esoterra_core:iodine'), fluid('sulfur_dioxide', 25)]})

    # ---- krypton and xenon: the air column's heavy cut (gen_air) split in an air column of its own, krypton over
    # the top and xenon at the bottom; 45 degrees apart, so they need no extra sections
    G.recipe('distilling/crude_krypton', {
        'type': 'esoterra_core:distilling', 'heat': 'warm', 'processingTime': 200, 'still': 'air_column',
        'ingredients': [fluid('crude_krypton', 1000)],
        'results': [fluid('krypton', KRYPTON_CUT), fluid('xenon', XENON_CUT)],
        'boiling_points': [-153, -108], 'close': [False]})


# ------------------------------------------------------------------------------------------------ Ponder

def ponder_schematics():
    """
    iodine/intro, looked at from the north-west, on the glass lab's bench: a basin on a lit Blaze Burner at (2,1,2)
    under a mechanical mixer, a creative motor on top driving it; a coil condenser on the basin's east side at (3,2,2),
    behind it from the camera so the basin stays in view, facing it, with a copper pipe bringing water up into its foot
    and another taking it from its top, east and back down into the floor; a barrel with a lantern on it and a dried
    kelp block for props (IodineScenes). The scene runs a batch with the condenser hidden, then shows it.
    """
    b = {}
    G.plate(b, 5, 'lab')
    b[(2, 1, 2)] = ('create:blaze_burner', {'blaze': 'kindled', 'facing': 'north'})
    b[(2, 2, 2)] = ('create:basin', {'facing': 'down'})
    b[(2, 4, 2)] = ('create:mechanical_mixer', {})
    b[(2, 5, 2)] = ('create:creative_motor', {'facing': 'down'})
    b[(3, 2, 2)] = ('esoterra_core:coil_condenser', {'cracked': 'false', 'facing': 'west', 'shape': 'basin'})
    pipe = lambda *sides: G.axis_pipe('create:fluid_pipe', *sides)
    b[(3, 1, 2)] = pipe('up', 'down')
    b[(3, 3, 2)] = pipe('down', 'east')
    b[(4, 3, 2)] = pipe('west', 'down')
    b[(4, 2, 2)] = pipe('up', 'down')
    b[(4, 1, 2)] = pipe('up', 'down')
    G.prop(b, (4, 1, 4), G.barrel())
    G.prop(b, (4, 2, 4), G.lantern())
    G.prop(b, (0, 1, 4), ('minecraft:dried_kelp_block', {}))
    G.save_structure('iodine/intro', (5, 6, 5), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        # iodine
        'item.esoterra_core.iodine': 'Iodine',
        'item.esoterra_core.iodine.tooltip.summary': (
            'Grey-violet crystals with a metallic shine, set from a _violet vapour_. Gently warmed, they go straight back to '
            'vapour without melting.'),
        # the liquids
        'item.esoterra_core.kelp_liquor_bucket.tooltip.summary': (
            '_Kelp ash_ soaked in _water_: the salts the kelp gathered from the sea, _iodide_ among them. Heat it with '
            '_sulfuric acid_ in a basin and the iodine comes off as a _violet vapour_, which only a _coil condenser_ on '
            'the basin catches.'),
        'item.esoterra_core.bromine_liquor_bucket.tooltip.summary': (
            '_Bittern_ with _chlorine_ stirred through it in a vat: the chlorine has freed its bromine, turning it '
            'orange. Boil it in a still at _Warm_ and the _bromine_ comes over first.'),
        'item.esoterra_core.bromine_bucket.tooltip.summary': (
            'One of only two elements that are liquid at room temperature. Spilt, it fumes away in a _choking '
            'red-brown cloud_. It _burns through aluminium_ pipes, pumps and tanks; glass and every other metal hold '
            'it.'),
        'item.esoterra_core.spent_bittern_bucket.tooltip.summary': (
            'Bromine liquor once the still has taken its bromine: bittern again, still rich in magnesium. Stir '
            '_slaked lime_ into it for _magnesium hydroxide_.'),
        'item.esoterra_core.crude_krypton_bucket.tooltip.summary': (
            "The air's _krypton_ and _xenon_, gathered at the bottom of an _air column_ splitting liquid air: a "
            'pipe on the bottom face of its bottom section draws it off. An air column of its own splits it.'),
        # the bromine cloud
        'entity.esoterra_core.bromine_cloud': 'Bromine Fumes',
        'death.attack.esoterra_core.bromine': '%1$s choked on bromine fumes',
        'death.attack.esoterra_core.bromine.player': '%1$s choked on bromine fumes while fighting %2$s',
        # the air column's heavy cut (Column, DistillingCategory)
        'esoterra_core.goggles.steel_column.heavy': 'Gathered at the bottom: %s, %s mB',
        'esoterra_core.jei.distilling.heavy': (
            'A heavy trace, too little for a cut: 1 mB gathers at the very bottom for every %s buckets split. A pipe '
            'on the bottom face of the bottom section draws it off'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
