"""
Applied Energistics' three processors, each made out of a semiconductor of its own (0.166.0; Taran, 2026-12-29: "Make the
presses photo masks instead, remove the inscriber, and make the processors crafted using different semiconductor
materials"), worked as the real ones are, on this mod's own silicon line (gen_silicon) and with what its elements left
lying about:

  masks        three photomasks, chromium on quartz glass, fall out of the meteorites where that mod's presses did (its tag
               for them is ours now, and its Mysterious Cube drops one of each). A Deployer holding one prints another on a
               plain photomask
  logic        silicon. Its chip is this mod's etched wafer, rows of transistors with nothing joining them, as gate arrays
               were made and kept until somebody wanted a chip; aluminium, photoresist, the mask and caustic soda, which
               washes the resist and eats the aluminium under it, wire them up
  calculation  gallium arsenide, electrons in which move six times as freely as in silicon. Arsenic boils out of a melt of
               it, so it is grown under a lid of molten boron oxide; and hardly anything etches gold, so its gates are left
               behind by lift-off: resist first, then the gold, then acetone takes the resist away and the gold on it
  engineering  silicon carbide, which stands heat, volts and current that kill the rest. Nothing melts it: it is grown out
               of molten silicon in a carbon crucible, which it eats for its carbon, with a little chromium in the melt to
               help the carbon in. Only diamond or boron carbide polishes it, and only fluorine etches it
  processors   a die, gold wires, a crystal of certus quartz to keep its time, and a Bakelite case pressed shut

gen_energistics calls run(), passing gen_assets and itself. The pictures are art_energistics', the items registry/
ModEnergistics'.
"""
import gen_decor as D

G = E = None  # gen_assets and gen_energistics, set by run()

KINDS = ('logic', 'calculation', 'engineering')
CRYSTALS = {'calculation': 'gallium_arsenide', 'engineering': 'silicon_carbide'}
WAFERS_PER_BOULE = 16


def run(gen, energistics):
    global G, E
    G, E = gen, energistics
    items()
    tags()
    masks()
    crystals()
    wafers()
    processors()
    lang()


# ------------------------------------------------------------------------------------------------ items

def items():
    names = [f'{kind}_{part}' for kind in KINDS for part in ('photomask', 'wafer', 'die')]
    names += [f'incomplete_{kind}_{part}' for kind in KINDS for part in ('wafer', 'processor')]
    names += [name for crystal in CRYSTALS.values() for name in (f'{crystal}_boule', f'sawn_{crystal}_wafer')]
    for name in names:
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    # the light runs over a finished wafer and its dies as over an etched one
    import gen_silicon
    for kind in KINDS:
        for part in ('wafer', 'die'):
            G.write_json(G.asset('textures', 'item', f'{kind}_{part}.png.mcmeta'),
                         {'animation': {'frametime': gen_silicon.ETCHED_FRAMETIME, 'interpolate': True}})


def there(*names):
    return [E.there(f'esoterra_core:{name}') for name in names]


def tags():
    finished = [f'{kind}_wafer' for kind in KINDS]
    boules = [f'{crystal}_boule' for crystal in CRYSTALS.values()]
    D.add_tag('esoterra_core', 'items', 'wafers', there(*finished))
    D.add_tag('esoterra_core', 'items', 'dies', there(*(f'{kind}_die' for kind in KINDS)))
    # both crystals are as hard on a gold blade as silicon is
    D.add_tag('esoterra_core', 'items', 'sawn_as_stone', there(*boules, *finished))


# ------------------------------------------------------------------------------------------------ recipes

def fluid(name, amount):
    return {'fluid': f'esoterra_core:{name}', 'amount': amount}


def masks():
    # one of each in every Mysterious Cube: its loot is this tag
    G.write_json(G.data('ae2', 'tags', 'items', 'inscriber_presses.json'),
                 {'replace': True, 'values': there(*(f'{kind}_photomask' for kind in KINDS))})
    E.shaped('shaped/not_so_mysterious_cube', ['SlS', 'cCe', 'SSS'],
             {'S': E.ae('smooth_sky_stone_block'), 'C': E.ae('controller'), 'l': E.mr('logic_photomask'),
              'c': E.mr('calculation_photomask'), 'e': E.mr('engineering_photomask')}, E.ae('not_so_mysterious_cube', 4))
    # another is printed off one held against a plain plate, as masks were copied: the one held keeps
    for kind in KINDS:
        mask = E.mr(f'{kind}_photomask')
        E.ours(f'deploying/{kind}_photomask', {
            'type': 'create:deploying', 'ingredients': [E.mr('photomask'), mask], 'results': [mask], 'keepHeldItem': True})
    # and its advancement for them
    G.write_json(G.data('ae2', 'advancements', 'main', 'presses.json'), {
        'conditions': [E.HERE], 'parent': 'ae2:main/root',
        'criteria': {kind: {'trigger': 'minecraft:inventory_changed',
                            'conditions': {'items': [{'items': [f'esoterra_core:{kind}_photomask']}]}} for kind in KINDS},
        'display': {'announce_to_chat': True, 'description': {'translate': 'esoterra_core.advancement.photomasks.desc'},
                    'frame': 'task', 'hidden': False, 'icon': {'item': 'esoterra_core:logic_photomask'},
                    'show_toast': True, 'title': {'translate': 'achievement.ae2.Presses'}},
        'requirements': [[kind] for kind in KINDS], 'sends_telemetry_event': False})


def crystals():
    pull = {'type': 'esoterra_core:crystal_pulling', 'max_speed': 16, 'processingTime': 1200}
    # gallium and arsenic run together as they melt; the boron oxide floats on them, and the arsenic can't boil out
    # through it. It melts cooler than silicon does, so Searing will do
    E.ours('crystal_pulling/gallium_arsenide_boule', {
        **pull, 'heat': 'searing',
        'ingredients': [E.tag('forge:ingots/gallium'), E.mr('arsenic'), E.mr('boron_oxide'), E.mr('quartz_crucible'),
                        fluid('argon', 250)],
        'results': [E.mr('gallium_arsenide_boule')]})
    # silicon carbide has no melt of its own: it comes out of silicon that carbon has gone into off the crucible's walls,
    # which is why the crucible doesn't come back; chromium lets the melt hold more of it
    E.ours('crystal_pulling/silicon_carbide_boule', {
        **pull, 'heat': 'blazing',
        'ingredients': [E.mr('polysilicon'), E.mr('polysilicon'), E.mr('chromium_button'), E.mr('carbon_crucible'),
                        fluid('argon', 250)],
        'results': [E.mr('silicon_carbide_boule')]})
    for crystal in CRYSTALS.values():
        E.ours(f'cutting/{crystal}_boule', {
            'type': 'create:cutting', 'ingredients': [E.mr(f'{crystal}_boule')], 'processingTime': 400,
            'results': [E.mr(f'sawn_{crystal}_wafer', WAFERS_PER_BOULE)]})


# what a Deployer holds over a wafer and doesn't put down on it
KEPT = [{'item': f'esoterra_core:{kind}_photomask'} for kind in KINDS]


def assembly(result, start, part, steps):
    """A Create assembly line of one round: each step a thing deployed or held over it, a spout of a fluid, or a press."""
    sequence = []
    for kind, what in steps:
        step = {'type': f'create:{kind}', 'ingredients': [part] + ([what] if what else []), 'results': [part]}
        if what in KEPT:
            step['keepHeldItem'] = True
        sequence.append(step)
    E.ours(f'sequenced_assembly/{result["item"].split(":")[1]}', {
        'type': 'create:sequenced_assembly', 'ingredient': start, 'transitionalItem': part, 'loops': 1,
        'results': [dict(result, chance=1.0)], 'sequence': sequence})


def wafers():
    resist, develop = ('filling', fluid('photoresist', 25)), ('filling', fluid('caustic_soda', 25))
    expose = {kind: ('deploying', E.mr(f'{kind}_photomask')) for kind in KINDS}
    line = {
        # the aluminium goes on all over, and what develops the resist takes the bare aluminium with it: both are eaten by
        # caustic soda, which is why it was once done in one bath
        'logic': (E.mr('etched_wafer'), [
            ('deploying', E.tag('forge:nuggets/aluminium')), resist, expose['logic'], develop]),
        # polished; then the resist is opened where the gates go, gold laid over all of it, and the resist lifted off
        'calculation': (E.mr('sawn_gallium_arsenide_wafer'), [
            ('deploying', E.tag('create:sandpaper')), resist, expose['calculation'], develop,
            ('deploying', E.tag('forge:nuggets/gold')), ('filling', fluid('acetone', 25))]),
        # polished by something harder than itself, and there is little: then fluorine out of its cylinder, as a Spout of it
        # would be eaten itself
        'engineering': (E.mr('sawn_silicon_carbide_wafer'), [
            ('deploying', [E.mr('boron_carbide'), E.tag('forge:gems/diamond')]), resist, expose['engineering'], develop,
            ('deploying', E.mr('fluorine_cylinder'))])}
    import gen_silicon
    for kind, (start, steps) in line.items():
        part = E.mr(f'incomplete_{kind}_wafer')
        assembly(E.mr(f'{kind}_wafer'), start, part, steps)
        E.ours(f'cutting/{kind}_wafer', {
            'type': 'create:cutting', 'ingredients': [E.mr(f'{kind}_wafer')], 'processingTime': 200,
            'results': [E.mr(f'{kind}_die', gen_silicon.DIES_PER_WAFER)]})


def processors():
    for kind in KINDS:
        part = E.mr(f'incomplete_{kind}_processor')
        assembly(E.ae(f'{kind}_processor'), E.mr(f'{kind}_die'), part, [
            ('deploying', E.GOLD_WIRE), ('deploying', E.CERTUS), ('deploying', E.mr('bakelite')), ('pressing', None)])


# ------------------------------------------------------------------------------------------------ text

def lang():
    item = 'item.esoterra_core.'
    copied = ' A _Deployer_ holds it over each coated wafer, and _keeps_ it; held over a plain _photomask_, it prints another.'
    text = {
        item + 'logic_photomask': 'Logic Photomask',
        item + 'logic_photomask.tooltip.summary': 'A _logic_ chip\'s wiring, in _chromium_ on quartz glass.' + copied,
        item + 'calculation_photomask': 'Calculation Photomask',
        item + 'calculation_photomask.tooltip.summary':
            'A _calculation_ chip\'s gates, in _chromium_ on quartz glass.' + copied,
        item + 'engineering_photomask': 'Engineering Photomask',
        item + 'engineering_photomask.tooltip.summary':
            'An _engineering_ chip\'s trenches, in _chromium_ on quartz glass.' + copied,
        # silicon
        item + 'incomplete_logic_wafer': 'Unfinished Logic Wafer',
        item + 'logic_wafer': 'Logic Wafer',
        item + 'logic_wafer.tooltip.summary': (
            'An _etched wafer_ with its transistors wired to one another in _aluminium_. A _saw_ cuts out its _4_ whole '
            'chips.'),
        item + 'logic_die': 'Logic Die',
        item + 'logic_die.tooltip.summary': 'A chip of _silicon_, wired for logic. A _Logic Processor_ is built on one.',
        # gallium arsenide
        item + 'gallium_arsenide_boule': 'Gallium Arsenide Boule',
        item + 'gallium_arsenide_boule.tooltip.summary': (
            'One crystal of _gallium_ and _arsenic_, drawn up through a lid of molten _boron oxide_ that kept the arsenic '
            'from boiling away. A _saw_ with any blade but soft _gold_ slices it into _16 wafers_.'),
        item + 'sawn_gallium_arsenide_wafer': 'Sawn Gallium Arsenide Wafer',
        item + 'incomplete_calculation_wafer': 'Unfinished Calculation Wafer',
        item + 'calculation_wafer': 'Calculation Wafer',
        item + 'calculation_wafer.tooltip.summary': (
            'Gates of _gold_ on _gallium arsenide_, left behind when _acetone_ lifted the rest off. A _saw_ cuts out its '
            '_4_ whole chips.'),
        item + 'calculation_die': 'Calculation Die',
        item + 'calculation_die.tooltip.summary': (
            'A chip of _gallium arsenide_, which electrons cross faster than silicon. A _Calculation Processor_ is built '
            'on one.'),
        # silicon carbide
        item + 'silicon_carbide_boule': 'Silicon Carbide Boule',
        item + 'silicon_carbide_boule.tooltip.summary': (
            'One crystal of _silicon_ and _carbon_. The carbon came out of the _crucible_, which is why there is none to '
            'take back. A _saw_ with any blade but soft _gold_ slices it into _16 wafers_.'),
        item + 'sawn_silicon_carbide_wafer': 'Sawn Silicon Carbide Wafer',
        item + 'incomplete_engineering_wafer': 'Unfinished Engineering Wafer',
        item + 'engineering_wafer': 'Engineering Wafer',
        item + 'engineering_wafer.tooltip.summary': (
            'Trenches cut in _silicon carbide_ by _fluorine_, which is about all that cuts it. A _saw_ cuts out its _4_ '
            'whole chips.'),
        item + 'engineering_die': 'Engineering Die',
        item + 'engineering_die.tooltip.summary': (
            'A chip of _silicon carbide_, which stands heat and voltage that would kill silicon. An _Engineering '
            'Processor_ is built on one.'),
        # the processors
        item + 'incomplete_logic_processor': 'Unfinished Logic Processor',
        item + 'incomplete_calculation_processor': 'Unfinished Calculation Processor',
        item + 'incomplete_engineering_processor': 'Unfinished Engineering Processor',
        'esoterra_core.advancement.photomasks.desc': 'Find all three photomasks',
        'esoterra_core.jei.crystal_pulling.crucible_eaten': 'Used up: the crystal takes its carbon',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
