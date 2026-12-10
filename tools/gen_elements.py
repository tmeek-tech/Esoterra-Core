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


def lang():
    text = {'element.esoterra_core.' + name: name.capitalize() for _, _, name in E.ELEMENTS}
    # under a Bohr model: the element's name in its colour, then its atomic number
    text['tooltip.esoterra_core.element'] = '%s · %s'
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
