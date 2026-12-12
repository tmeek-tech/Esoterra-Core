"""
The periodic table as the mod's tools see it (0.118.0): every element's number, symbol and name, where it sits on the
table, and what in the game is that element on its own. gen_elements.py writes the element tags and names from it, and
gen_quests.py can lay out a chapter by it. The physics (shells, colours, families) is Java's,
com.mcremix.element.PeriodicTable, whose numbers, symbols and names gen_elements checks against these.
"""

# (number, symbol, name): IUPAC's names, as this mod spells them (aluminium, sulfur, caesium); their names in game are
# these, capitalised
ELEMENTS = [
    (1, 'H', 'hydrogen'), (2, 'He', 'helium'), (3, 'Li', 'lithium'), (4, 'Be', 'beryllium'), (5, 'B', 'boron'),
    (6, 'C', 'carbon'), (7, 'N', 'nitrogen'), (8, 'O', 'oxygen'), (9, 'F', 'fluorine'), (10, 'Ne', 'neon'),
    (11, 'Na', 'sodium'), (12, 'Mg', 'magnesium'), (13, 'Al', 'aluminium'), (14, 'Si', 'silicon'),
    (15, 'P', 'phosphorus'), (16, 'S', 'sulfur'), (17, 'Cl', 'chlorine'), (18, 'Ar', 'argon'), (19, 'K', 'potassium'),
    (20, 'Ca', 'calcium'), (21, 'Sc', 'scandium'), (22, 'Ti', 'titanium'), (23, 'V', 'vanadium'),
    (24, 'Cr', 'chromium'), (25, 'Mn', 'manganese'), (26, 'Fe', 'iron'), (27, 'Co', 'cobalt'), (28, 'Ni', 'nickel'),
    (29, 'Cu', 'copper'), (30, 'Zn', 'zinc'), (31, 'Ga', 'gallium'), (32, 'Ge', 'germanium'), (33, 'As', 'arsenic'),
    (34, 'Se', 'selenium'), (35, 'Br', 'bromine'), (36, 'Kr', 'krypton'), (37, 'Rb', 'rubidium'),
    (38, 'Sr', 'strontium'), (39, 'Y', 'yttrium'), (40, 'Zr', 'zirconium'), (41, 'Nb', 'niobium'),
    (42, 'Mo', 'molybdenum'), (43, 'Tc', 'technetium'), (44, 'Ru', 'ruthenium'), (45, 'Rh', 'rhodium'),
    (46, 'Pd', 'palladium'), (47, 'Ag', 'silver'), (48, 'Cd', 'cadmium'), (49, 'In', 'indium'), (50, 'Sn', 'tin'),
    (51, 'Sb', 'antimony'), (52, 'Te', 'tellurium'), (53, 'I', 'iodine'), (54, 'Xe', 'xenon'), (55, 'Cs', 'caesium'),
    (56, 'Ba', 'barium'), (57, 'La', 'lanthanum'), (58, 'Ce', 'cerium'), (59, 'Pr', 'praseodymium'),
    (60, 'Nd', 'neodymium'), (61, 'Pm', 'promethium'), (62, 'Sm', 'samarium'), (63, 'Eu', 'europium'),
    (64, 'Gd', 'gadolinium'), (65, 'Tb', 'terbium'), (66, 'Dy', 'dysprosium'), (67, 'Ho', 'holmium'),
    (68, 'Er', 'erbium'), (69, 'Tm', 'thulium'), (70, 'Yb', 'ytterbium'), (71, 'Lu', 'lutetium'),
    (72, 'Hf', 'hafnium'), (73, 'Ta', 'tantalum'), (74, 'W', 'tungsten'), (75, 'Re', 'rhenium'), (76, 'Os', 'osmium'),
    (77, 'Ir', 'iridium'), (78, 'Pt', 'platinum'), (79, 'Au', 'gold'), (80, 'Hg', 'mercury'), (81, 'Tl', 'thallium'),
    (82, 'Pb', 'lead'), (83, 'Bi', 'bismuth'), (84, 'Po', 'polonium'), (85, 'At', 'astatine'), (86, 'Rn', 'radon'),
    (87, 'Fr', 'francium'), (88, 'Ra', 'radium'), (89, 'Ac', 'actinium'), (90, 'Th', 'thorium'),
    (91, 'Pa', 'protactinium'), (92, 'U', 'uranium'), (93, 'Np', 'neptunium'), (94, 'Pu', 'plutonium'),
    (95, 'Am', 'americium'), (96, 'Cm', 'curium'), (97, 'Bk', 'berkelium'), (98, 'Cf', 'californium'),
    (99, 'Es', 'einsteinium'), (100, 'Fm', 'fermium'), (101, 'Md', 'mendelevium'), (102, 'No', 'nobelium'),
    (103, 'Lr', 'lawrencium'), (104, 'Rf', 'rutherfordium'), (105, 'Db', 'dubnium'), (106, 'Sg', 'seaborgium'),
    (107, 'Bh', 'bohrium'), (108, 'Hs', 'hassium'), (109, 'Mt', 'meitnerium'), (110, 'Ds', 'darmstadtium'),
    (111, 'Rg', 'roentgenium'), (112, 'Cn', 'copernicium'), (113, 'Nh', 'nihonium'), (114, 'Fl', 'flerovium'),
    (115, 'Mc', 'moscovium'), (116, 'Lv', 'livermorium'), (117, 'Ts', 'tennessine'), (118, 'Og', 'oganesson'),
]
BY_NAME = {name: (number, symbol) for number, symbol, name in ELEMENTS}
PERIOD_ENDS = (2, 10, 18, 36, 54, 86, 118)


def period(number):
    return next(p for p, last in enumerate(PERIOD_ENDS, 1) if number <= last)


def f_block(number):
    """Lanthanum to lutetium and actinium to lawrencium: the two rows drawn under the table."""
    return 57 <= number <= 71 or 89 <= number <= 103


def group(number):
    """The column, 1 to 18, as Java's Element.group gives it; 0 for the two rows under the table."""
    if f_block(number):
        return 0
    if number == 1:
        return 1
    if number == 2:
        return 18
    p = period(number)
    i = number - (PERIOD_ENDS[p - 2] + 1)
    if p in (2, 3):
        return i + 1 if i < 2 else i + 11
    if p in (6, 7) and i >= 2:
        return i - 13  # past the fifteen in the rows under the table, and the third column they leave empty
    return i + 1


def grid(number):
    """
    Where an element sits on the table, as (column, row) from the top left: columns 0 to 17 and rows 0 to 6 for the
    main block, its third column empty in rows 5 and 6; lanthanum to lutetium in row 7 and actinium to lawrencium in row
    8, in columns 2 to 16.
    """
    if f_block(number):
        return number - (57 if number <= 71 else 89) + 2, 7 if number <= 71 else 8
    return group(number) - 1, period(number) - 1


def mc(*ids):
    return ['minecraft:' + i for i in ids]


def cr(*ids):
    return ['create:' + i for i in ids]


def pg(*ids):
    return ['powergrid:' + i for i in ids]


def mr(*ids):
    return ['esoterra_core:' + i for i in ids]


# What is each element on its own, as (items, fluids): its ingots, nuggets, sheets, wires and storage blocks, its melt,
# its gas and its liquid, and pure forms of it (the Bohr models' scope card, its first choice: the element materials,
# everything that showed a lone symbol from 0.26.0, and the gases of hydrogen, nitrogen, oxygen and chlorine). Things
# built of one metal (shafts, bars, doors, cut copper) are not on their own, and compounds never are (salt is no
# sodium); an isotope is its element (helium-3 is helium). Buckets of the fluids join their element's item tag
# (gen_elements), and the periodic table's quests take any of these (Taran, 2026-12-10: "Any pure form counts").
WHAT = {
    # (0.120.0) every gas sealed in a glass ampoule, a millibucket in each (gen_elements), counts as its element
    'hydrogen': (mr('hydrogen_ampoule'),
                 mr('hydrogen', 'hot_compressed_hydrogen', 'compressed_hydrogen', 'liquid_hydrogen')),
    # helium-3 from the moon's dust (0.54.0): helium, a neutron short
    # (0.131.0) and helium itself, which uraninite gives off dissolving in acid (gen_uranium)
    # (0.134.0) and helium squeezed and liquefied to keep a superconducting cyclotron's coils cold (gen_accelerator)
    'helium': (mr('helium_3_ampoule', 'helium_ampoule'),
               mr('helium_3', 'helium', 'hot_compressed_helium', 'compressed_helium', 'liquid_helium')),
    # (0.128.0) the pegmatites, the goal's seventh stage (gen_pegmatites): lithium, the lightest metal, as ingots,
    # nuggets and blocks, and its melt
    'lithium': (mr('lithium_ingot', 'lithium_nugget', 'lithium_block'), mr('molten_lithium')),
    # (0.122.0) the light metals, the goal's second stage (gen_earths): beryllium as the pebbles molten magnesium frees
    # from its fluoride, boron as the brown powder acid washes out of crude boron (crude boron still holds magnesium)
    'beryllium': (mr('beryllium_pebbles'), []),
    'boron': (mr('boron'), []),
    # diamond, and the graphite a carbon electrode is baked to
    # (0.132.0) and the graphite a pile is built of
    'carbon': (mc('diamond', 'diamond_block') + mr('carbon_electrode', 'graphite_block'), []),
    'nitrogen': (mr('nitrogen_ampoule'),
                 mr('nitrogen', 'hot_compressed_nitrogen', 'compressed_nitrogen', 'liquid_nitrogen')),
    'oxygen': (mr('oxygen_ampoule'), mr('oxygen', 'hot_compressed_oxygen', 'compressed_oxygen', 'liquid_oxygen')),
    # (0.127.0) the hard metals, the goal's sixth stage (gen_hard_metals): fluorine sealed in a nickel cylinder, as the
    # gases are sealed in glass ampoules, since it eats glass
    'fluorine': (mr('fluorine_cylinder'), mr('fluorine')),
    'neon': (mr('neon_ampoule'), mr('neon')),
    'sodium': ([], mr('molten_sodium')),
    # (0.124.0) magnesium drawn thin into ribbon, and aluminium ground into powder, are still the metal
    'magnesium': (mr('magnesium_ingot', 'magnesium_nugget', 'magnesium_block', 'magnesium_ribbon'),
                  mr('molten_magnesium')),
    'aluminium': (mr('aluminium_ingot', 'aluminium_nugget', 'aluminium_sheet', 'aluminium_block', 'aluminium_powder'),
                  mr('molten_aluminium')),
    # (0.116.0) a boule and its wafers are silicon with a few parts per million of boron or phosphorus in it, and so
    # (0.119.0) are the P and N dies sawn from them; an etched wafer or die is not, under its oxide and layers
    'silicon': (mr('crude_silicon', 'polysilicon', 'p_type_boule', 'n_type_boule', 'sawn_p_type_wafer',
                   'sawn_n_type_wafer', 'p_type_wafer', 'n_type_wafer', 'p_type_die', 'n_type_die'), []),
    'phosphorus': (mr('red_phosphorus'), []),
    'sulfur': (mr('sulfur', 'sulfur_block'), mr('molten_sulfur')),
    'chlorine': (mr('chlorine_ampoule'), mr('chlorine')),
    'argon': (mr('argon_ampoule'), mr('argon')),
    # potassium is a liquid here, as sodium is, and its vapour is potassium too
    'potassium': ([], mr('molten_potassium', 'potassium_vapour')),
    'calcium': (mr('calcium_ingot', 'calcium_nugget', 'calcium_block'), mr('molten_calcium')),
    # a heat-tinted block is titanium under a film of its oxide a few hundred atoms thick
    'titanium': (mr('titanium_ingot', 'titanium_nugget', 'titanium_sheet', 'titanium_block', 'titanium_sponge',
                    'gold_tinted_titanium_block', 'purple_tinted_titanium_block', 'blue_tinted_titanium_block'), []),
    # (0.124.0) the refinery leftovers, the goal's fourth stage (gen_refinery): vanadium as the button thermite leaves
    'vanadium': (mr('vanadium_button'), []),
    # (0.127.0) chromium and manganese as the buttons thermite leaves, as vanadium's
    'chromium': (mr('chromium_button'), []),
    'manganese': (mr('manganese_button'), []),
    'iron': (mc('iron_ingot', 'iron_nugget', 'iron_block') + cr('iron_sheet') + pg('iron_wire'), mr('molten_iron')),
    # (0.127.0) cobalt as the powder hydrogen leaves of its oxide; nickel as the pellets its carbonyl lays down, and
    # all that is cast from them (nichrome is an alloy, and doesn't count)
    'cobalt': (mr('cobalt_powder'), []),
    'nickel': (mr('nickel_pellet', 'nickel_nugget', 'nickel_ingot', 'nickel_sheet', 'nickel_block'),
               mr('molten_nickel')),
    # a block of copper under any patina, waxed or not
    'copper': (mc('copper_ingot', 'copper_block', 'exposed_copper', 'weathered_copper', 'oxidized_copper',
                  'waxed_copper_block', 'waxed_exposed_copper', 'waxed_weathered_copper', 'waxed_oxidized_copper')
               + cr('copper_nugget', 'copper_sheet') + pg('wire') + mr('copper_mesh', 'native_copper'),
               mr('molten_copper')),
    'zinc': (cr('zinc_ingot', 'zinc_nugget', 'zinc_block') + pg('zinc_sheet') + mr('zinc_dust'), mr('molten_zinc')),
    # (0.124.0) gallium, a metal that melts in the hand, and germanium as the lumps charcoal frees from its oxide (the
    # sponges metals are cemented out of liquors as are not on their own until melted)
    'gallium': (mr('gallium_ingot', 'gallium_nugget', 'gallium_block'), mr('molten_gallium')),
    # (0.125.0) and its crystals and the dies sawn from them, a few parts per million of antimony or gallium in them,
    # as silicon's are silicon; a die alloyed with its dots is not
    'germanium': (mr('germanium', 'n_type_germanium_boule', 'p_type_germanium_boule', 'n_type_germanium_die',
                     'p_type_germanium_die'), []),
    # (0.121.0) the old metals, the goal's first stage (gen_old_metals): grey arsenic, fired out of white arsenic (the
    # white is its oxide and doesn't count)
    'arsenic': (mr('arsenic'), []),
    # (0.124.0) selenium red as sulfur dioxide brings it down, and grey once warmed: two forms of one element
    'selenium': (mr('red_selenium', 'grey_selenium'), []),
    # (0.123.0) the salts and the air, the goal's third stage (gen_halogens): bromine a liquid, krypton a gas (crude
    # krypton is krypton and xenon, so neither on its own)
    'bromine': ([], mr('bromine')),
    'krypton': (mr('krypton_ampoule'), mr('krypton')),
    # (0.128.0) rubidium sealed in glass, as it is sold, since air sets it alight; its melt and its vapour
    'rubidium': (mr('rubidium_ampoule'), mr('molten_rubidium', 'rubidium_vapour')),
    'strontium': (mr('strontium_ingot', 'strontium_nugget', 'strontium_block'), mr('molten_strontium')),
    # (0.127.0) molybdenum as its powder, the bar pressed of it and the bar that bar sinters into
    'molybdenum': (mr('molybdenum_powder', 'pressed_molybdenum_bar', 'molybdenum_bar'), []),
    # (0.126.0) ruthenium as the powder hydrogen leaves of its tetroxide, rhodium as sponge, palladium as sponge, ingot,
    # block and foil
    'ruthenium': (mr('ruthenium_powder'), []),
    'rhodium': (mr('rhodium_sponge'), []),
    'palladium': (mr('palladium_sponge', 'palladium_ingot', 'palladium_block', 'palladium_foil'), []),
    'silver': (mr('silver_ingot', 'silver_nugget', 'silver_block'), mr('molten_silver')),
    'cadmium': (mr('cadmium_ingot', 'cadmium_nugget', 'cadmium_block'), mr('molten_cadmium')),
    'indium': (mr('indium_ingot', 'indium_nugget', 'indium_block'), mr('molten_indium')),
    # tin and lead (0.45.0)
    'tin': (mr('tin_ingot', 'tin_nugget', 'tin_block'), mr('molten_tin')),
    'antimony': (mr('antimony_ingot', 'antimony_nugget', 'antimony_block'), mr('molten_antimony')),
    'tellurium': (mr('tellurium'), []),
    # iodine as the crystals its vapour sets into, and xenon, krypton's heavier neighbour
    'iodine': (mr('iodine'), []),
    'xenon': (mr('xenon_ampoule'), mr('xenon')),
    'caesium': (mr('caesium_ampoule'), mr('molten_caesium', 'caesium_vapour')),
    'barium': (mr('barium_ingot', 'barium_nugget', 'barium_block'), mr('molten_barium')),
    # (0.127.0) tungsten as molybdenum is, and the filament drawn from its bar; rhenium as its powder
    'tungsten': (mr('tungsten_powder', 'pressed_tungsten_bar', 'tungsten_bar', 'tungsten_filament'), []),
    'rhenium': (mr('rhenium_powder'), []),
    # (0.126.0) the platinum metals, the goal's fifth stage (gen_platinum): crude platinum counts as platinum, as it
    # did before stage 5 (mostly platinum; Taran, 2026-12-10: "Any pure form counts"), and so do the sponges the fire or
    # hydrogen leaves dry, as titanium's does, the ingots and blocks pressed from them, and the wire drawn from them
    'osmium': (mr('osmium_powder'), []),
    'iridium': (mr('iridium_sponge'), []),
    'platinum': (mr('platinum_nugget', 'platinum_gauze', 'platinum_sponge', 'platinum_ingot', 'platinum_block',
                    'platinum_wire', 'platinum_disc'), []),
    'gold': (mc('gold_ingot', 'gold_nugget', 'gold_block') + cr('golden_sheet') + pg('golden_wire'),
             mr('molten_gold')),
    # mercury is a liquid, and its vapour is mercury too
    'mercury': ([], mr('mercury', 'mercury_vapour')),
    'thallium': (mr('thallium_ingot', 'thallium_nugget', 'thallium_block'), mr('molten_thallium')),
    'lead': (mr('lead_ingot', 'lead_nugget', 'lead_sheet', 'lead_block'), mr('molten_lead')),
    # native bismuth is bismuth as the ground made it, and the crystal is bismuth under a film of its oxide, as a
    # heat-tinted titanium block is titanium
    'bismuth': (mr('bismuth_ingot', 'bismuth_nugget', 'bismuth_block', 'bismuth_crystal', 'native_bismuth'),
                mr('molten_bismuth')),
    # (0.129.0) the separation bank, the goal's eighth stage (gen_rare_earths): the four cast metals in every form;
    # the four distilled off lanthanum as their crystals; the nine calcium frees from their fluorides, and niobium, as
    # buttons; zirconium and hafnium as the Kroll process leaves them and as ingots; tantalum as molybdenum is
    'scandium': (mr('scandium_button'), []),
    'yttrium': (mr('yttrium_button'), []),
    'zirconium': (mr('zirconium_sponge', 'zirconium_ingot', 'zirconium_nugget', 'zirconium_block', 'zirconium_sheet'),
                  []),
    'niobium': (mr('niobium_button'), []),
    'lanthanum': (mr('lanthanum_ingot', 'lanthanum_nugget', 'lanthanum_block'), mr('molten_lanthanum')),
    'cerium': (mr('cerium_ingot', 'cerium_nugget', 'cerium_block'), mr('molten_cerium')),
    'praseodymium': (mr('praseodymium_ingot', 'praseodymium_nugget', 'praseodymium_block'),
                     mr('molten_praseodymium')),
    'neodymium': (mr('neodymium_ingot', 'neodymium_nugget', 'neodymium_block'), mr('molten_neodymium')),
    'samarium': (mr('samarium_crystal'), []),
    'europium': (mr('europium_crystal'), []),
    'gadolinium': (mr('gadolinium_button'), []),
    'terbium': (mr('terbium_button'), []),
    'dysprosium': (mr('dysprosium_button'), []),
    'holmium': (mr('holmium_button'), []),
    'erbium': (mr('erbium_button'), []),
    'thulium': (mr('thulium_crystal'), []),
    'ytterbium': (mr('ytterbium_crystal'), []),
    'lutetium': (mr('lutetium_button'), []),
    'hafnium': (mr('hafnium_sponge', 'hafnium_ingot', 'hafnium_nugget', 'hafnium_block'), []),
    'tantalum': (mr('tantalum_powder', 'pressed_tantalum_bar', 'tantalum_bar'), []),
    'thorium': (mr('thorium_button'), []),
    # (0.131.0) uranium ore, the goal's ninth stage (gen_uranium): uranium, cast from the derby a reduction can leaves,
    # as ingots, nuggets and blocks, and its melt; radium as the bead its amalgam leaves; radon frozen out of radium's
    # emanation, sealed in an ampoule; actinium and protactinium as the buttons calcium leaves of their fluorides
    'radon': (mr('radon_ampoule'), mr('radon')),
    'radium': (mr('radium_bead'), []),
    'actinium': (mr('actinium_button'), []),
    'protactinium': (mr('protactinium_button'), []),
    'uranium': (mr('uranium_derby', 'uranium_ingot', 'uranium_nugget', 'uranium_block'), mr('molten_uranium')),
    # (0.132.0) the graphite pile, the goal's tenth stage (gen_pile): technetium out of spent fuel as the powder
    # hydrogen leaves of its salt, pressed and sintered into a bar; polonium as the bead silver gives up hot; neptunium,
    # plutonium, americium, curium, promethium, berkelium and californium as the buttons calcium, barium or lithium leave
    # of their fluorides; einsteinium and fermium, too scarce for a button, as a film on a platinum disc
    'technetium': (mr('technetium_powder', 'pressed_technetium_bar', 'technetium_bar'), []),
    'polonium': (mr('polonium_bead'), []),
    'neptunium': (mr('neptunium_button'), []),
    'plutonium': (mr('plutonium_button'), []),
    'americium': (mr('americium_button'), []),
    'curium': (mr('curium_button'), []),
    'promethium': (mr('promethium_button'), []),
    'berkelium': (mr('berkelium_button'), []),
    'californium': (mr('californium_button'), []),
    'einsteinium': (mr('einsteinium_film'), []),
    'fermium': (mr('fermium_film'), []),
    # (0.134.0) the accelerator, the goal's last stage (gen_accelerator): astatine, francium and every element past
    # fermium, made an atom at a time where a cyclotron's beam strikes a target wheel, each kept in an Atom Trap
    **{name: (mr(name + '_atom_trap'), []) for name in (
        'astatine', 'francium', 'mendelevium', 'nobelium', 'lawrencium', 'rutherfordium', 'dubnium', 'seaborgium',
        'bohrium', 'hassium', 'meitnerium', 'darmstadtium', 'roentgenium', 'copernicium', 'nihonium', 'flerovium',
        'moscovium', 'livermorium', 'tennessine', 'oganesson')},
}


# (0.120.0) the gases sealed in ampoules, by their fluids' names, each with its element: an ampoule is a millibucket of
# its gas sealed in glass by the Pressurizer (gen_elements, registry/ModElements), drawn in art_elements
AMPOULES = {'hydrogen': 'hydrogen', 'helium_3': 'helium', 'nitrogen': 'nitrogen', 'oxygen': 'oxygen', 'neon': 'neon',
            'chlorine': 'chlorine', 'argon': 'argon', 'krypton': 'krypton', 'xenon': 'xenon',
            # (0.131.0) helium out of uraninite, and radon frozen out of radium's emanation
            'helium': 'helium', 'radon': 'radon'}


# The families of the periodic table, as Java's PeriodicTable files each element (Element.Category), with the names the
# quest book's Periodic Table chapter gives them
FAMILY_NAMES = {
    'ALKALI_METAL': 'Alkali metal', 'ALKALINE_EARTH_METAL': 'Alkaline earth metal',
    'TRANSITION_METAL': 'Transition metal', 'POST_TRANSITION_METAL': 'Post-transition metal', 'METALLOID': 'Metalloid',
    'NONMETAL': 'Nonmetal', 'HALOGEN': 'Halogen', 'NOBLE_GAS': 'Noble gas', 'LANTHANIDE': 'Lanthanide',
    'ACTINIDE': 'Actinide',
}


def families():
    """Each element's family by its name, read from Java's PeriodicTable (the one table of the physics)."""
    import os
    import re
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    path = os.path.join(root, 'src', 'main', 'java', 'com', 'mcremix', 'element', 'PeriodicTable.java')
    with open(path) as f:
        found = re.findall(r'e\(\d+, "\w+", "(\w+)", 0x[0-9A-F]{6}, \w+, (\w+), ', f.read())
    assert len(found) == 118, f'PeriodicTable.java gives {len(found)} families, not 118'
    assert {f for _, f in found} == set(FAMILY_NAMES), 'a family has no name here'
    return dict(found)
