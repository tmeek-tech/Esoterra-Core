"""
Elements on their own and their Bohr models (0.118.0, Taran, 2026-12-10: "Can you make the tooltips of elements on their
own show a stylized Bohr model?"). The table (each element's name, its place, what in the game is it) is elements.py;
the physics (shells, colours, families) is Java's com.mcremix.element.PeriodicTable. This file writes what the game
reads beside them:

  tags   data/esoterra_core/tags/items/elements/<name>.json and .../fluids/elements/<name>.json for each element the mod
         has on its own, from elements.WHAT, with the buckets and flowing forms of its fluids; and
         esoterra_core:elements, items and fluids, holding every element tag. An item joins an element by a line in
         WHAT, and its tooltip then draws the element's Bohr model (Elements, BohrTooltipRenderer).
  text   every element's name (element.esoterra_core.<name>) and the caption under a model, "Copper · 29".

Since 0.120.0 (Taran, 2026-12-10: the modpack's goal is to collect every element, ticked off in the quest book's
Periodic Table chapter by holding any pure form of each) it writes as well:

  advancements  data/esoterra_core/advancements/elements/<name>.json for all 118: hidden, earned by holding anything
                that is the element (the criterion esoterra_core:holds_element, element.HoldsElementTrigger), which the
                chapter's quests (gen_quests) wait on
  ampoules      a Sealed Ampoule for each gas in elements.AMPOULES: its model, its vacuum sealing recipe (a glass
                bottle drawn shut round a millibucket of the gas, as a neon bulb is filled) and its text; its picture
                is art_elements'

Until 0.118.0 these things showed their element's symbol alone (Taran, 0.26.0), from formula files gen_assets wrote;
gen_formulas no longer writes those. gen_assets.py calls run() near the end, passing itself.
"""
import json
import os
import re

import elements as E
import gen_decor as D

G = None  # gen_assets, set by run()


def run(gen):
    global G
    G = gen
    check_java()
    tags()
    advancements()
    ampoules()
    lang()


def check_java():
    """Java's table and this one name the same 118 elements, in the same places."""
    path = os.path.join(G.ROOT, 'src', 'main', 'java', 'com', 'mcremix', 'element', 'PeriodicTable.java')
    with open(path) as f:
        java = re.findall(r'e\((\d+), "(\w+)", "(\w+)", 0x[0-9A-F]{6}, \w+, \w+, (\d+), "([\d ]+)"\)', f.read())
    assert len(java) == 118, f'PeriodicTable.java has {len(java)} elements, not 118'
    for (number, symbol, name), (j_number, j_symbol, j_name, j_group, shells) in zip(E.ELEMENTS, java):
        assert (str(number), symbol, name) == (j_number, j_symbol, j_name), f'{symbol} differs from Java: {j_symbol}'
        assert int(j_group) == E.group(number), f'{symbol} is in group {j_group} in Java, {E.group(number)} here'
        assert sum(map(int, shells.split())) == number, f"{symbol}'s shells hold {shells}"
    unknown = set(E.WHAT) - set(E.BY_NAME)
    assert not unknown, f'no such element: {unknown}'


def flowing(fluids):
    """Each fluid with its flowing form, as the heat tags list them: this mod registers flowing_<name> for each."""
    return [f for fluid in fluids for f in ([fluid, fluid.replace(':', ':flowing_')]
                                            if fluid.startswith('esoterra_core:') else [fluid])]


def buckets(fluids):
    """The buckets of these fluids that exist: this mod names a fluid's bucket after it (gases have none)."""
    with open(G.asset('lang', 'en_us.json')) as f:
        names = json.load(f)
    return [f + '_bucket' for f in fluids if f.startswith('esoterra_core:')
            and 'item.esoterra_core.' + f.split(':')[1] + '_bucket' in names]


def tags():
    items_all, fluids_all = [], []
    for _, _, name in E.ELEMENTS:
        if name not in E.WHAT:
            continue
        items, fluids = E.WHAT[name]
        items = items + buckets(fluids)
        if items:
            G.write_json(G.data('esoterra_core', 'tags', 'items', 'elements', name + '.json'), G.tag(items))
            items_all.append('#esoterra_core:elements/' + name)
        if fluids:
            G.write_json(G.data('esoterra_core', 'tags', 'fluids', 'elements', name + '.json'), G.tag(flowing(fluids)))
            fluids_all.append('#esoterra_core:elements/' + name)
    G.write_json(G.data('esoterra_core', 'tags', 'items', 'elements.json'), G.tag(items_all))
    G.write_json(G.data('esoterra_core', 'tags', 'fluids', 'elements.json'), G.tag(fluids_all))


def advancements():
    """
    One advancement per element, earned the moment its player holds anything that is the element: what draws the
    element's Bohr model on a tooltip (Elements.index), so a flask of a liquid counts as its bucket does. It has no
    display, so earning it pops up nothing and it sits in no tab of the advancements screen (Taran wants no pop-ups):
    the quest book's Periodic Table chapter is where it shows. Every element has one, in reach or not yet, so a later
    version adds an element by adding its items to WHAT.
    """
    for _, _, name in E.ELEMENTS:
        G.write_json(G.data('esoterra_core', 'advancements', 'elements', name + '.json'), {
            'criteria': {'holds': {'trigger': 'esoterra_core:holds_element', 'conditions': {'element': name}}},
            'requirements': [['holds']],
        })
    # (0.134.0) the goal itself: given by element.EveryElement once every element's own is earned, when the credits
    # roll (card 141's pick); the quest book's Every Element reads it. No display either.
    G.write_json(G.data('esoterra_core', 'advancements', 'every_element.json'), {
        'criteria': {'every_element': {'trigger': 'minecraft:impossible'}},
        'requirements': [['every_element']],
    })


# what each gas's ampoule says beside its Bohr model: the colour of its tint, and why
AMPOULE_TEXT = {
    'hydrogen': 'tinted the _pink_ it glows in a discharge tube',
    'helium_3': 'tinted the _peach_ helium glows in a discharge tube',
    'nitrogen': 'tinted the _rose_ it glows in a discharge tube',
    'oxygen': 'tinted the _lilac_ it glows in a discharge tube',
    'neon': 'tinted the _red-orange_ it glows in a sign',
    'chlorine': 'needing no tint: its name is Greek for _pale green_',
    'argon': 'tinted the _lavender_ it glows in a discharge tube',
    'krypton': 'tinted the _smoky white_ it glows in a discharge tube',
    'xenon': 'tinted the _blue_ it glows in a discharge tube',
    # (0.131.0) radon, colourless as a gas, glows by itself once frozen, lit by its own radiation, blue to yellow to red
    # as it is cooled further
    'helium': 'tinted the _peach_ it glows in a discharge tube',
    'radon': 'tinted the _yellow_ it glows frozen solid, lit by its own radiation',
}


def ampoules():
    """
    Gases are the one thing nothing could hold, so each is sealed a millibucket at a time in a glass ampoule: a glass
    bottle in a Pressurizer turned to seal, over Hot heat, its neck drawn and melted shut round the gas piped into the
    vessel, as a neon bulb is filled (gen_vacuum). A bottle, which nothing else sealed takes: a glass pane would be
    sealed into an ampoule the moment one went into a vessel with a gas waiting, before the rest of a barretter or a
    growth lamp could join it. The ampoule is in its element's tag (elements.WHAT).
    """
    import gen_vacuum as V
    assert set(E.AMPOULES) == set(AMPOULE_TEXT), 'every ampoule needs its text'
    for gas, element in E.AMPOULES.items():
        name = gas + '_ampoule'
        assert 'esoterra_core:' + name in E.WHAT[element][0], f'{name} is not in {element}\'s tag'
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
        G.recipe('vacuum_sealing/' + name, {
            'type': 'esoterra_core:vacuum_sealing',
            'ingredients': [G.item('minecraft:glass_bottle'), {'fluid': 'esoterra_core:' + gas, 'amount': 1}],
            'results': [G.item('esoterra_core:' + name)], 'min_speed': V.BULB, 'heat': 'hot',
            'processingTime': V.SEAL_TICKS})


def ampoule_lang():
    text = {}
    for gas in E.AMPOULES:
        gas_name = 'Helium-3' if gas == 'helium_3' else gas.capitalize()
        key = f'item.esoterra_core.{gas}_ampoule'
        text[key] = gas_name + ' Ampoule'
        text[key + '.tooltip.summary'] = (
            f'A millibucket of _{gas_name.lower()}_ sealed in glass by a _Pressurizer_, {AMPOULE_TEXT[gas]}.')
    return text


def lang():
    text = {'element.esoterra_core.' + name: name.capitalize() for _, _, name in E.ELEMENTS}
    text.update(ampoule_lang())
    # under a Bohr model: the element's name in its colour, then its atomic number
    text['tooltip.esoterra_core.element'] = '%s · %s'
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
