"""
Multiblocks built a block at a time (0.63.0, Taran: "Can you make it so multiblocks are placed one block at a time and
assemble into the multiblock when they're complete?"), of ordinary blocks only since 0.70.0 (Taran: "make them form
when you place the right blocks down, rather than being blocks of their own"): the Arc Furnace, the blast furnace's
sections, the hot blast stove and the launch pad form when the last of their blocks goes in (com.mcremix.assembly).
This writes the text the building shows. The formed blocks drop what was built into their place in code, so they have
no loot tables, and what each is shown as in JEI, Ponder and the quests takes the formed multiblock's item model.
"""
G = None


def run(gen):
    global G
    G = gen
    lang()


def lang():
    import gen_decor as D
    text = {
        'mcremix.assembly.count': '%s %s',
        # what the action bar says of a multiblock half built: "Blast Furnace Hearth: Needs 6 Steel Casing"
        'mcremix.assembly.of': '%s: %s',
        'mcremix.assembly.needs': 'Needs %s',
        'mcremix.assembly.clear': 'Nothing missing: just clear the space it fills',
        'mcremix.assembly.blocked': '(%s in the way)',
        'mcremix.assembly.built_from': 'Built of %s',
        'mcremix.jei.info.assembly': (
            'Built of %s, anywhere there is room. The last block in forms it. Once a few are down, hold one of them, or '
            'wear goggles, to see where the rest go.'),
    }

    def update(obj):
        # 0.63.0's, for the cores it had
        for key in ('mcremix.goggles.assembly.needs', 'mcremix.goggles.assembly.ready'):
            obj.pop(key, None)
        obj.update(text)
    D.merge_json(G.asset('lang', 'en_us.json'), update)
