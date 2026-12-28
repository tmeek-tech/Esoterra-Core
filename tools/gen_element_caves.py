"""
Esoterra: Depths' caves of single elements, as this mod takes them up (0.161.0; Taran, 2026-12-28: "add the new cave biomes
to Depths based around elements ... I don't want to make it required but assume depths will be played alongside this
mod"). The caves are that mod's (its 0.47.0): kunzite and lilac mica in its Blue Reaches, pitchblende in its Deep Gardens (since its 0.48.0), reefs of chromite,
nickel and cobalt in its Basalt Galleries. In a game that has them these elements come from them alone, or nobody would
need the trip; in any other game everything is as it was.

  minerals     what this mod's recipes take a mineral by: the tag minerals/<name>, with its own item in it. That mod
               puts the rocks and crystals of its caves in the same tags (its tools/gen_data.py), so a crystal goes into
               a furnace or a basin as it is, and is still a block to build with
  ores         this mod's own of these minerals stay out of the ground (ores/ElementCaves, asked by ores/OreBodies)
  cobalt       from cobaltite alone, roasted Hot to its oxide while its arsenic goes off as fumes: what nodules and crude
               nickel leave behind goes with the rest, as their recipes' twins here have it
  platinum     from the reef, as platinum's own ore: it is the reef that aqua regia parts into platinum, palladium and
               rhodium, with ruthenium in what it leaves. A nugget washed out of a river is nearly all platinum, and gives
               that alone
  carnotite    keeps its place under badlands, a lean source of uranium with none of the radium and the rest in it
  tooltips     that mod's own blocks have none, as it may be without Create: here is what each of them is and what this
               mod does with it (client/CaveTooltips shows them)

gen_assets.py calls run() after every module whose recipes it changes, passing itself. The quest book's pages for the
caves are gen_quests.py's.
"""
import json

import gen_decor as D
import gen_uranium as U

G = None  # gen_assets, set by run()

DEPTHS = 'esoterra_depths'
# whether the game has the caves: the block ores/ElementCaves asks for too
CAVES = {'type': 'forge:item_exists', 'item': f'{DEPTHS}:pitchblende'}
NO_CAVES = {'type': 'forge:not', 'value': CAVES}

MINERALS = ('spodumene', 'lepidolite', 'pollucite', 'uraninite', 'chromite', 'pentlandite')
# what a batch of aqua regia takes, as gen_platinum has it: a nugget, or a block of the reef
LIQUOR, RESIDUE_CHANCE = 250, 0.25


def run(gen):
    global G
    G = gen
    for mineral in MINERALS:
        D.add_tag('esoterra_core', 'items', f'minerals/{mineral}', [f'esoterra_core:{mineral}'])
    recipes()
    lang()


# ------------------------------------------------------------------------------------------------ recipes

def path_of(name):
    return G.data('esoterra_core', 'recipes', *name.split('/')) + '.json'


def without_caves(name):
    """Keeps a recipe another module wrote to games without the caves, and returns it as it was."""
    with open(path_of(name)) as f:
        recipe = json.load(f)
    G.recipe(name, {'conditions': [NO_CAVES], **recipe})
    return recipe


def with_caves(name, recipe):
    G.recipe(name, {'conditions': [CAVES], **recipe})


def recipes():
    item = G.item
    fluid = lambda name, amount: {'fluid': f'esoterra_core:{name}', 'amount': amount}
    # ---- cobalt: the nodules and the crude nickel give what they gave, without it
    for name in ('mixing/manganese_liquor', 'vat_mixing/nickel_carbonyl'):
        recipe = without_caves(name)
        results = [r for r in recipe['results'] if r.get('item') != 'esoterra_core:cobalt_residue']
        assert len(results) == len(recipe['results']) - 1, name
        with_caves(name + '_without_cobalt', {**recipe, 'results': results})
    for name in ('mixing/cobalt_liquor', 'mixing/cobalt_carbonate', 'firing/cobalt_oxide'):
        without_caves(name)
    # cobaltite roasted (2 CoAsS + 5 O2 -> 2 CoO + As2O3 + 2 SO2): near half of it goes up the chimney as white arsenic,
    # which a steel condenser catches (gen_old_metals)
    with_caves('firing/cobalt_oxide_from_cobaltite', {
        'type': 'esoterra_core:firing', 'ingredient': item(f'{DEPTHS}:cobaltite_ore'),
        'result': item('esoterra_core:cobalt_oxide'), 'heat': 'hot', 'time': 200,
        'byproduct': fluid('arsenic_fumes', 100)})

    # ---- platinum: the reef takes the nugget's place in the aqua regia, and a nugget's liquor goes straight to its salt
    liquor = without_caves('mixing/platinum_liquor')
    reef = {**liquor, 'ingredients': [item(f'{DEPTHS}:platinum_reef'), fluid('aqua_regia', LIQUOR)]}
    assert liquor['ingredients'][1] == reef['ingredients'][1] and {
        'item': 'esoterra_core:black_residue', 'chance': RESIDUE_CHANCE} in reef['results'], 'platinum_liquor has changed'
    with_caves('mixing/platinum_liquor_from_reef', reef)
    with_caves('mixing/platinum_salt_from_nugget', {
        'type': 'create:mixing', 'ingredients': [item('esoterra_core:platinum_nugget'),
                                                 item('esoterra_core:ammonium_chloride'), fluid('aqua_regia', LIQUOR)],
        'results': [item('esoterra_core:platinum_salt')], 'heatRequirement': 'heated'})


# ------------------------------------------------------------------------------------------------ text

LEACH = '_Leach_ it in _sulfuric acid_ in a heated basin.'
SEARING = '_Fire_ it _Searing_ so acid can take it.'

SUMMARIES = {
    # the Kunzite Halls
    'kunzite_crystal': "_Lithium's_ ore in its pink gem form, coloured by a trace of manganese. A _UV Lamp_ turns it orange, "
                       'and it glows on for a while in the dark. ' + SEARING,
    'hiddenite_crystal': "_Lithium's_ ore in its rarer gem form, green from a trace of _chromium_. " + SEARING,
    'spodumene_crystal': "_Lithium's_ ore, plain and white. Its crystals grow huge: one from a South Dakota mine was over "
                         'twelve metres long. ' + SEARING,
    'large_kunzite_bud': 'Young _kunzite_. ' + SEARING,
    'kunzite_cluster': 'A spray of _kunzite_. ' + SEARING,
    'hiddenite_cluster': 'A spray of _hiddenite_. ' + SEARING,
    'cleavelandite': 'Feldspar in thin white blades, the bed that gem crystals grow from.',
    'graphic_granite': 'Feldspar and quartz that set in the same moment, the one grown through the other in marks like '
                       'old writing.',
    # the Lepidolite Grottoes
    'lepidolite': 'Lilac mica, with lithium in it and a little _rubidium_ in place of its potassium. ' + LEACH,
    'lepidolite_books': 'Lilac mica in crystals. Miners call them _books_, as they peel into sheets thinner than paper. '
                        + LEACH,
    'pollucite': "_Caesium's_ ore, nearly a third caesium: glassy white, at the very heart of a lilac grotto. " + LEACH,
    # the Pitchblende Hollows
    'pitchblende': "_Uranium's_ ore, black and heavy, in lumps like boiling pitch: the rock the Curies found polonium and "
                   'radium in. Take it up in _sulfuric acid_ with a little _bleach_, in a vat to keep the _helium_ it '
                   'gives off.',
    'reactor_pitchblende': 'Pitchblende rich enough to run as a _reactor_ by itself. The water over it slows its neutrons '
                           'and sets it going, until the water boils off and stops it. Uranium in Gabon ran like this, on '
                           'and off, nearly two billion years ago.',
    'gummite': 'What water makes of _pitchblende_: a waxy crust of orange and yellow. It goes into _acid_ and _bleach_ as '
               'the black ore does.',
    'sklodowskite': 'Yellow needles of uranium, named for Marie Curie, who was born Skłodowska. They glow a faint green '
                    'under a _UV Lamp_.',
    'torbernite': "Emerald plates of uranium and copper. _Autunite_, the same with calcium for the copper, blazes under a "
                  '_UV Lamp_, but copper puts the glow out.',
    # the Chromite Reefs
    'chromitite': "_Chromium's_ ore, nearly pure: black grains that sank through molten rock and lay down in bands. "
                  '_Roast_ it with _soda ash_ in a heated basin.',
    'anorthosite': 'White feldspar and hardly anything else, as the moon\'s highlands are. It polishes and cuts as theirs '
                   'does.',
    'platinum_reef': "_Platinum's_ ore, with _palladium_, _rhodium_ and _ruthenium_ in it. Most of the world's comes out of "
                     'two layers like it in South Africa, neither much more than a metre thick. Stir it into _aqua '
                     'regia_ in a heated basin.',
    'uvarovite': 'A garnet turned green by _chromium_, in a crust of tiny crystals. Grinds into _green dye_.',
    'ruby_bud': 'A young _ruby_.',
    'ruby_cluster': 'The same mineral as sapphire, turned red by a trace of _chromium_, which makes it glow red under a '
                    '_UV Lamp_ too. The first laser, in 1960, was a rod of ruby.',
    # the Nickel Falls
    'pentlandite': "_Nickel's_ ore, a metal sulfide that ran down through the molten rock like oil through water and set "
                   'where it stood. _Fire_ it _Hot_, with a pipe on the Furnace for the _sulfur dioxide_.',
    'molten_pentlandite': 'Pentlandite the lava has kept from setting. It _burns_ whoever stands on it, and fires as the '
                          'cold ore does.',
    'nickel_bloom': 'The apple green crust _nickel_ leaves on a wall as its ore weathers, which led miners to the ore. '
                    'Grinds into _lime dye_.',
    # the Cobalt Gardens
    'cobaltite_ore': "_Cobalt's_ ore, nearly half of it _arsenic_. _Fire_ it _Hot_ for _cobalt oxide_, with a pipe on the "
                     'Furnace: the _fumes_ are what German miners blamed on _kobolds_, goblins of the mines, and the metal '
                     'is named for them.',
    'cobalt_bloom': 'Pink needles that _cobalt_ ore weathers to. As the lava under them climbs they dry out, and turn '
                    '_violet_, then _blue_. Grinds into _pink dye_, or fires _Hot_ into a _blue_ one.',
    'cobalt_crust': '_Cobalt bloom_ too thin for needles. It turns _violet_ and _blue_ with the heat just the same, and '
                    'makes the same dyes.',
    # the Deep Gardens
    'blacklight_cap': 'It gives off _ultraviolet_: whatever glows under a _UV Lamp_ glows round it too, set down or held, '
                      'though not as far off. _Bone meal_ brings up more beside it.',
}


def lang():
    tip = lambda name, part: f'block.{DEPTHS}.{name}.tooltip.{part}'
    text = {tip(name, 'summary'): line for name, line in SUMMARIES.items()}
    # how radioactive each is, in the words of this mod's own ores, by what that mod says of it (its
    # data/esoterra_depths/radioactivity/elements.json)
    for name, activity in {'pitchblende': 0.004, 'reactor_pitchblende': 0.004, 'gummite': 0.002, 'torbernite': 0.001,
                           'sklodowskite': 0.001}.items():
        text[tip(name, 'condition1')] = 'Radioactive'
        text[tip(name, 'behaviour1')] = U.how_radioactive(activity)
    text[tip('reactor_pitchblende', 'condition2')] = 'Under water'
    text[tip('reactor_pitchblende', 'behaviour2')] = (
        'Wakes for _50 seconds_ every _5 minutes_ and gives off a thousand times as much. Water stops most of it: stay out '
        'of the pool until the blue light goes.')
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
