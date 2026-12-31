# Esoterra: Core in detail

Everything the mod changes, with its numbers, as of the version in `gradle.properties`. The [README](../README.md) has the overview, and the design plan is in [DESIGN.md](DESIGN.md).

**Flint tools.** Wooden and stone tools are gone, and a log needs an axe, so the first thing made is a flint hatchet. Dig flint out of gravel, or pick it up off cave floors 4 to 32 blocks under the ground, and strike it on stone: four strikes in a
row on any natural stone or cobblestone chip off a sharp flake, **Knapped Flint** (a Deployer holding flint knaps
too, a strike each push). Three flakes and a stick make the hatchet right in the inventory grid (leaves drop sticks more often for it); flakes and sticks make a pickaxe, shovel and hoe in vanilla's shapes, and a
**knife** in place of the sword that stabs rather than sweeps (a dagger with Better Combat). Flint mines whatever stone
did, iron ore included (every real ore but gold quartz), as fast as iron, but lasts 65 uses, half of stone's. Chests, mobs and toolsmiths that would
hand out a wooden or stone tool hand out the flint one, and Jade shows the flint tool a block wants where it showed a
wooden one, the hatchet on a log even bare-handed.

**Loose flint.** Flint sets down: used on the top of a block it lies there as a little dark grey cube, and a second
used on it adds another, which break back into their flint at once. On stone a click knaps, so sneak to set it down
there. In the overworld it lies loose on stone and gravel cave floors 4 to 32 blocks under the ground, thinning out
below 16: four or five a chunk, one to every eight floor blocks near the top, often under water where the caves are
flooded. With Esoterra: Depths, it also lies on the ground in badlands and on shingle beaches, and never in deserts.

**Fire from sticks.** A campfire is two sticks on two logs, made right in the inventory grid with no coal, and it goes
down unlit. Hold use on it with a stick: it smokes, and after three seconds of rubbing it catches and the stick is used
up. A stick lights a Furnace's fuel the same way, so the first fires need no flint and steel, which takes iron.

**Bread from the mill.** Bread and cake no longer craft from wheat, and cookies take flour. Wheat goes through
Create's Millstone into flour, flour and water make dough (a water bottle does, and is given back, so the first
bread needs no iron), and dough bakes on a campfire or in fan smoke. Create's cake takes dough.

**Real ores.** Vanilla's iron, copper, gold, coal, lapis and diamond ores and Create's zinc are gone, whichever mod's
worldgen would place them. In their place
are real minerals in a few big ore bodies: banded hematite beds, black magnetite lenses, bog iron in swamp mud,
porphyry copper capped with green malachite, native copper sheets in basalt, strings of sphalerite pods, steep gold
quartz veins, ilmenite seams, bauxite under jungles and savannas, rock salt under deserts, coal in flat seams that
thin and fray out at their edges, on a bed of fire clay, lapis
in lenses of white marble, diamonds in pipes of dark kimberlite, steep lodes of dark cassiterite (tin) and its pebbles
in the sand and gravel under some rivers, galena (lead) in pods with sphalerite and in veins of its own, pyrite
everywhere and sulfur and vermilion cinnabar round deep lava. Each
ore comes in every rock it is found in, drawn on that rock, so a body running from stone into granite, tuff or
Create's stones changes with it, and each block shows one of four layouts, so a body's face does not repeat. Where a
cliff, a river's bank or a cave's mouth cuts one open its ore lies in patches that fade into the rock, and a coal
seam runs round the hill in one thin dark line; nothing under flat ground gives a body away: find them in caves and
cliffs, or dig. Each mineral goes its own way to its metal: iron's
fire into a bloom, the rest melt in the crucible and are cast, and sulfides roast first and give off sulfur dioxide. With Esoterra: Depths the deep
layers hold the biggest bodies, but no copper or tin ore in the first of them, the Blue Reaches, and the caves above
them, its Upper Caves, more tin lodes.

**One ore, one mineral.** An ore block gives the mineral it shows and nothing else, mined or crushed, and the minerals that
used to turn up in other minerals' ores each lie where the real one is dug. **Fluorite** runs in steep purple veins under any
land. **Borax** is white crystals in beds of clay 4 to 14 blocks under deserts and badlands, and red
**sylvite** a seam near the top of the rock salt. **Heavy sand** is dark bands in the sand a block or two under beaches,
and lies with the tin under rivers, where a Radiation Counter clicks a few times faster over it; and black **columbite** is
scattered through the pegmatite dikes. Emeralds come from vanilla's own emerald ore alone.

**Crystal pockets.** Eight minerals with few uses are in no ordinary ore: each keeps to sealed rooms of its own, grown over with
crystals, and finding one is a hunt.

- **Loose crystals** lie on the ground downhill of a pocket, in lines that thicken the nearer you come. They are the mineral itself: pick them
  up, and put your own down the same way.
- **An outcrop** stands where the lines meet: a fin of white vein quartz, a neck of tuff, or ledges of limestone or red sandstone, with ore in
  it, a few crystals, and the **stain** that ore rusts to. Straw yellow **antimony ochre** means stibnite, greenish yellow **bismuth ochre**
  bismuth, bright yellow **tungstic ochre** wolframite, canary yellow **molybdic ochre** molybdenite, sea green **scorodite** arsenopyrite, and dull brown
  **mustard gold** calaverite. A stain crafts into a dye, mustard gold into a gold nugget.
- **A thread** of the same rock leads down from the outcrop, with more ore in it the further it goes, and comes out in the pocket some 25 to 40 blocks below.
- **The rock rings** when you break it within nine blocks of the room, higher and louder the closer you are.
- **The pocket** opens with a chime, and a glint that runs through every crystal in it. It is lined with **clusters** of crystals in three sizes, from
  one mineral to seven (more with Fortune), a hundred to four hundred in all. Silk Touch takes a cluster whole, and one used on another makes it bigger.
- **The showpiece** stands on the floor, one to a pocket, and comes away whole whatever breaks it. Struck, used or powered by redstone, it
  rings a note: the heavier the mineral, the lower. From C up to the next C: **Bismuth Plumes, Calaverite Blades, Wolframite Fangs, Arsenopyrite
  Crown, Molybdenite Book, Stibnite Swords, Barite Rose** and **Celestine Spires**. They glow, too.

Caves show pockets too: within twenty blocks of one their floors have loose crystals on them and their walls the stain.

| Mineral | Under | Its room |
| --- | --- | --- |
| Stibnite | forests, taiga, jungle, plains, swamps | a tall crack in vein quartz, full of grey swords |
| Celestine | forests, plains, meadows, deserts, swamps | a low hollow in limestone, sky blue all over |
| Barite | deserts, badlands, savannas, plains | a low room in red sandstone, floored with roses |
| Arsenopyrite | mountains, hills, jungle, savanna, dark forest | a tall crack, silver-white wedges |
| Wolframite | hills, mountains, taiga, birch forest | a low room, black fangs among clear quartz |
| Molybdenite | mountains, hills, snowy plains | a winding pipe with ledges, grey leaves in quartz |
| Native bismuth | taiga, hills, mountains, snowy plains | the same, feathers of rainbow metal |
| Calaverite | mountains, hills, badlands; with Esoterra: Depths only its Wasteland | a tall chamber in tuff, gold blades on purple fluorite |

There is about one pocket to every 256 by 256 blocks of dry land, and none under the sea. `/locate structure esoterra_core:stibnite_pocket`, and
likewise for the others, finds one for anyone with commands. Each kind opened is an advancement, all eight are one more, and the quest book
has the hunt in its first chapter.

**Tin, lead and bronze.** Cassiterite melts Hot in a crucible into tin; galena roasts Hot into litharge, giving off
sulfur dioxide, and the litharge melts Hot into lead. Both come as ingots, nuggets and blocks, lead as pressed sheets too, and both melt
Warm, so a campfire under a crucible melts them. Three copper and one tin packed in clay are a **Bronze Mix**, fired
Hot into four bronze ingots (the crucible makes bronze too), so bronze comes before iron:
bronze tools and a sword mine what flint does, as fast, and last three times as long, while gold quartz and diamonds
still want iron.

**The old metals.** A **Cupel**, four bone ash (bones fired Hot) pressed into a dish, parts silver from lead: on anything
Searing it takes molten lead, poured or piped in, four ingots' worth at a time, and soaks it away as litharge, an
ingot's worth in ten seconds (five Blazing), leaving a silver nugget for every ingot in a bead that flashes as the last
of the lead goes. An empty hand or a funnel takes the bead; after sixteen ingots the cupel is spent, and a spent one
crushes into two bone ash. **Cinnabar**, about a tenth of the crust round deep lava, roasts Hot into mercury vapour,
and **arsenopyrite** roasts Hot into hematite and arsenic fumes; a Steel Condenser cools the vapour
into **mercury** and settles the fumes on its tubes as **white arsenic**, a powder for every 100 mB, which fired Hot
leaves grey **arsenic**. Escaped vapour sinks as a cloud of Poison and Nausea, and escaped fumes are Poison II and kill
plants. **Stibnite** melts Hot in a crucible with three iron nuggets into **antimony**, and
**native bismuth** melts Warm into **bismuth**, whose 360 mB left in a basin with no heat or work sets in
half a minute into a placeable **Bismuth Crystal**. Silver, antimony and bismuth come as ingots, nuggets and blocks.

**The light metals.** Salt water boiled down in a heated basin leaves 25 mB of **bittern** beside each salt, which runs
off when the basin has no room for it. Slaked lime stirred into bittern brings down magnesium hydroxide, and
hydrochloric acid turns it into magnesium chloride; limestone, calcite or chalk in hydrochloric acid gives calcium
chloride; **barite** and **celestine** fire Searing into
sulfides that hydrochloric acid turns into barium and strontium chloride, giving off hydrogen sulfide. Each chloride
melts Hot in a crucible and an Electrolyser splits it as it does molten salt, into its molten metal and chlorine:
**magnesium**, **calcium**, **strontium** and **barium**, as ingots, nuggets and blocks. **Sylvite** lies in a Steel Furnace at Searing while molten sodium runs over it, and the potassium boils off into the
Furnace's tank as vapour, which a Steel Condenser cools into **molten potassium**; in water it goes off harder than
sodium, in a lilac flame, and breaks nothing. Boron oxide burnt with magnesium over Searing heat and washed in
hydrochloric acid leaves **boron**, a brown powder; emerald fused with soda ash at Blazing, leached with water, turned
to a fluoride by hydrofluoric acid and stirred into molten magnesium leaves **beryllium** pebbles.

**Sacrificial anodes.** Three magnesium or zinc ingots over two iron nuggets make an anode, which bolts to any face of
iron or steel, pipes and shafts included, and works underwater. The iron and steel joined to it, out to 16 blocks
along for magnesium and 8 for zinc, stops rusting: where it would have rusted, the anode is eaten a little instead,
over four looks, until it fizzes away. Magnesium wears twice as fast as zinc; dry iron costs neither anything.
Goggles show how much it covers and how worn it is.

**The salts and the air.** Chlorine stirred through bittern in a vat turns it orange: **bromine liquor**, which the
glass still or the Steel Column boils at Warm, the **bromine** coming over first at 59 °C, 50 mB from each bucket, and
spent bittern left behind that still makes magnesium hydroxide. Bromine is a heavy red-brown liquid that burns through
aluminium pipes, pumps and tanks, which glow, melt and spill it; every other pipe and tank holds it. Spilt, it fumes
away within 16 seconds into one heavy red-brown cloud that rolls low and chokes whatever breathes in it, as chlorine
does. Two kelp ash stirred into 250 mB of water under a mixer make **kelp liquor**; heated with sulfuric acid under the
mixer it gives off **iodine** as a violet vapour, which sets into crystals in the basin only on a watered coil condenser
fitted to the basin's side, and otherwise drifts off and is lost. The air column gathers **crude krypton** at its very
bottom, a mB for every 81.5 buckets of liquid air (ten times the air's real share), drawn off only by a pipe on the
bottom face of its bottom section; a second air column splits it into **krypton** and **xenon**, 929 to 71, each sealed
into ampoules.

**The refinery leftovers.** Eight elements nobody mines for, out of what the big works throw away. Every 810 mB of pig
iron the Bessemer converter blows leaves a **vanadium slag**, which floats on the steel and is tipped out after it, over
the lip into a chest, hopper or belt below, or onto the ground (an empty hand also takes it out). Roasted with soda ash
in a heated basin and soaked in water, it gives a yellow **vanadate liquor**; **ammonium chloride** (ammonia and
hydrogen chloride meeting in a vat) brings **ammonium vanadate** down out of it, which fired Hot leaves orange
**vanadium oxide** and gives its ammonia back. Two vanadium oxide and an **aluminium powder** (milled from an ingot)
make **vanadium thermite**. A **Thermite Crucible**, a pot of seven fire bricks, takes up to four charges of one
thermite and a **magnesium ribbon** (coiled four from a magnesium ingot) stuck in them for a fuse; flint and steel or a
fire charge lights the ribbon (thermite with none only fizzles), which burns down in a second, and the charges burn for
five seconds in a shower of white-hot sparks that set alight anything that burns within three blocks, and anyone
standing over the crucible. They glow three seconds, then leave a **vanadium button** and an alumina each, taken out by
hand, hopper or funnel; the crucible is used again. Bayer liquor that has settled out its aluminium hydroxide is now
**spent liquor**, which still dissolves bauxite as caustic soda does and gives an Electrolyser 15 mB of **molten
gallium** a 250 mB batch, and the caustic soda back. Liquid gallium crumbles aluminium: an aluminium pipe, pump or tank
holding it sheds grey crumbs for about five seconds and falls to pieces, spilling what it held. Zinc calcine dissolved
in sulfuric acid gives **zinc liquor** and now and then a **leach residue**; **zinc dust** stirred through a bucket of
the liquor brings down a **cadmium sponge**, and the purified liquor splits in an Electrolyser into zinc ingots and the
sulfuric acid back. The residue in hydrochloric acid, boiled in a still at Warm, gives off **germanium chloride** first
(86 °C), which water turns to **germanium oxide** and charcoal in a heated basin to **germanium**, and leaves **indium
liquor**, out of which an aluminium nugget brings down an **indium sponge**. A sulfuric acid vat settles out an **acid
sludge** a quarter of its batches, which fired Hot gives off **selenium dioxide** (a sinking yellow-green vapour that
poisons and sickens whatever breathes it, where the Furnace can't hold it) and leaves a calcine out of which zinc dust
and sulfuric acid bring down a **thallium sponge**; selenium dioxide, sulfur dioxide and water in a vat bring down **red
selenium**, which turns **grey** fired Warm. **Calaverite**, a gold telluride, fused with soda ash and charcoal in a heated basin gives a **telluride frit** that water leaches, leaving
three gold nuggets, and air blown through the liquor brings down **tellurium**. Sponges melt in a crucible a third of an
ingot each; gallium, cadmium, indium and thallium cast as ingots, nuggets and blocks.

**The platinum metals.** The platinum nugget washed out of red sand is now a **Crude Platinum Nugget**: platinum with a
little of three others in it, which **aqua regia** (250 mB of nitric acid stirred with 750 of hydrochloric) parts from
one another. A nugget stirred into a quarter bucket of aqua regia in a heated basin gives **platinum liquor**, and one
nugget in four a **black residue** besides. **Ammonium chloride** stirred into the liquor brings down a yellow
**platinum salt** and leaves **palladium liquor**; fired Hot, with a pipe on the Furnace for its chlorine, the salt
leaves a **platinum sponge**. A bucket of palladium liquor and 100 mB of ammonia in a vat bring down a **palladium
salt**, which fired Hot leaves a **palladium sponge** and gives 25 mB of its ammonia back, and leave **rhodium liquor**,
which boiled down in a heated basin gives a dark red **rhodium salt**. The residue fused with soda ash and saltpetre in
a heated basin is a **fused residue**; stirred in a vat with 250 mB of water and 50 of chlorine it gives off 25 mB of
**ruthenium tetroxide**, which the vat keeps. In a Steel Furnace at Hot, 100 mB of hydrogen run over a rhodium salt in
its chamber leaves a **rhodium sponge** (and hydrogen chloride), and run with the tetroxide it leaves **ruthenium
powder**: hydrogen piped in goes to work on a salt or oxide lying in the chamber, and otherwise waits for trichlorosilane
or a tetroxide. Nine platinum or palladium sponges hot-pressed in a heated basin weld into an ingot; both come as ingots
and blocks, and a palladium sponge pressed flat is a **palladium foil**. Let loose, ruthenium tetroxide weakens and
sickens: pipe the vat's gases off. The last two platinum metals, **osmium** and **iridium**, come only from meteorites on
the moon (below).

**The hard metals.** **Pentlandite**, a bronze nickel ore, lies in pods at the base of the deep layered rock (y -62 to
-44), and **chromite** in thin black seams over it (y -60 to -24); with Esoterra: Depths they come from its Nickel Falls
and its Chromite Reefs instead (below). Pentlandite fired Hot is **nickel calcine**, which hydrogen in a Steel Furnace at Hot takes down to
**crude nickel**. **Carbon monoxide** is carbon dioxide run over coke in a Steel Furnace at Searing, and crude nickel
stirred in a vat with 400 mB of it gives 100 mB of **nickel carbonyl** (and one time in four a **cobalt residue**),
leaving the iron and copper behind. Piped into a Steel Furnace at Warm over a **nickel pellet** in its chamber (an iron
nugget seeds the first), the carbonyl lays its nickel down as another pellet and gives its carbon monoxide back.
Pellets melt Blazing and cast as **nickel** ingots, nuggets, sheets and blocks; 360 mB of molten nickel and a chromium
button alloy Blazing into 450 mB of **nichrome**. **Manganese nodules** lie loose on the floors of deep oceans, under
twelve blocks of water or more, one to three to a block and picked up by hand. A nodule in a quarter bucket of sulfuric
acid in a heated basin gives **manganese liquor** (and one time in four a cobalt residue); soda ash brings down
**manganese carbonate**, fired Hot to **manganese oxide**, and the cobalt residue goes the same way to **cobalt oxide**,
which hydrogen at Hot takes down to **cobalt powder**. Chromite roasted with soda ash is **sodium chromate**, and heated
with sulfur, **chromium oxide**. Two chromium or manganese oxides and an aluminium powder are a **thermite** the
Thermite Crucible burns into a **chromium** or **manganese button**. **Molybdenite** fired Hot leaves **molybdenum oxide** and gives off **molybdenite
fumes**, which a vat scrubs with water into **rhenium liquor**, and ammonium chloride brings down **ammonium
perrhenate**; wolframite fused with soda ash is **sodium tungstate**, and hydrochloric acid brings down **tungsten
oxide**. Hydrogen in a Steel Furnace takes the two oxides down to **molybdenum** and **tungsten powder** at Blazing and
the perrhenate to **rhenium powder** at Searing. Molten potassium stirred into hydrofluoric acid leaves **potassium
fluoride**, and in a vat with more acid it is the **potassium bifluoride** melt; an Electrolyser on a vat of nickel tanks
splits the acid in it into **fluorine** and hydrogen, 50 mB of each for 100 of acid, the melt wearing slowly, and a
Pressurizer seals 100 mB of fluorine into a **Nickel Cylinder**. Fluorine eats every pipe, pump and tank but nickel's.
Let loose, nickel carbonyl only tires whatever breathes it, but a long Wither follows twenty seconds later; carbon
monoxide shows nothing and slows, weakens and poisons; fluorine burns whatever breathes it and sets fire to anything
that burns under it.

**The pegmatites.** **Pegmatite**, the coarsest pale granite, cuts the rock in steep dikes two to five blocks thick
from y -32 up to 64, most under hills, mountains and cold uplands, and stops a block under the ground. It polishes and
cuts as granite does (stairs, slab and wall; polished, stairs and slab). **Spodumene**, pale green laths, grows all
through a dike, lilac **lepidolite** with it and the odd black **columbite**, and white **pollucite** only along its heart. Spodumene fired Searing is
**roasted spodumene**, which leaches in sulfuric acid in a heated basin into **lithium liquor**; soda ash, heated,
brings down **lithium carbonate**, and hydrochloric acid turns that into two **lithium chloride** (giving off carbon
dioxide), which melts Hot into **molten lithium chloride**. An Electrolyser splits it, 100 mB into 45 of **molten
lithium** and 50 of chlorine, cast into **lithium** ingots, nuggets and blocks. Lithium floats in water and fizzes away,
a piece of a stack a second; a block of it with water against it is eaten away, and molten lithium meeting water fizzes
away rather than setting. Lepidolite leached heated in sulfuric acid gives **lepidolite liquor**, which left still in a
basin or vat settles a **mixed alum** and gives back 100 mB of lithium liquor; the mixed alum in hot water is **alum
liquor**, which settles **rubidium alum** and **potash alum** (fired Searing into alumina, giving off sulfur trioxide).
Pollucite leached the same way gives **pollucite liquor**, which settles **caesium alum** at once. Each alum stirred
with slaked lime and water is **rubidium** or **caesium hydroxide** (leaving aluminium hydroxide), and with hydrochloric
acid, heated, **rubidium** or **caesium chloride**. A chloride in a Steel Furnace at Searing with 50 mB of molten
calcium pumped in boils off 50 mB of **rubidium** or **caesium vapour**, leaving molten calcium chloride, and a steel
condenser cools the vapour into **molten rubidium** or **molten caesium**. A Pressurizer seals 10 mB of either in a
glass bottle at Hot as a **rubidium** or **caesium ampoule**. Poured out, both catch fire in the air and burn away in a
few seconds, setting alight what stands in them; in water rubidium goes off harder than potassium, breaking nothing,
and caesium as hard as TNT, breaking blocks as TNT does. Let loose, their vapours burn off in their flames' colours.

**The UV Lamp.** A pillar of quartz melts in the Arc Furnace into two **Quartz Tubes**, and a Pressurizer seals one Hot,
with two iron wires and 10 mB of mercury, into a **Mercury Vapour Tube**. Its light is ultraviolet, which fused quartz
lets out and window glass stops. Four aluminium sheets, a copper coil, Bakelite and a lever round the tube make the
**UV Lamp**. Using it switches it on or off, and it shines wherever its holder looks, from either hand; sneak to set it
down on a floor, a wall or a ceiling, where a bare hand or redstone switches it and a wrench turns it or lays it on its
back. It needs no power. What shows of the light itself is a faint violet, out to twelve blocks, and what glows in it
does so out to sixteen: autunite the brightest green, scheelite blue-white, powellite yellow, willemite green and the
calcite round it red (Create's cut calcite too), zircon orange (in heavy sand's ore too), fluorite and its ore violet, half of all spodumene ore orange-pink and
one diamond ore in four blue. The ores of iron, copper, tin, lead, chromium, nickel and gold stay dark. Minerals glow in
the rock, dropped, in item frames, on belts and depots, and in the other hand, and willemite goes on glowing for a second
or two once the lamp has moved. Daylight and torches drown a glow, down to a tenth of it at noon, and anything solid stops
the light, glass too, though water, plants and torches let it by.

**Ores that hide.** **Scheelite** (tungsten) and **powellite** (molybdenum) look exactly like the rock they are in, dig as
fast and sound the same, and Jade calls them by the rock's name: only a UV Lamp shows them. They lie scattered through
many big, thin pods of stone, deepslate and most other rock from y 56 (powellite 40) down to -56, 14 and 11 ore blocks a
chunk, so a few hundred blocks of dark cave walked with the lamp on turns some up. Any pickaxe mines them, and one mined
unawares still drops its mineral. Hydrochloric acid in a heated basin takes either straight to **tungsten** or
**molybdenum oxide**, leaving calcium chloride. **Willemite**, a zinc ore, lies in lenses of white calcite under hills and
mountains, melts Searing into an ingot's worth of zinc, and mills into phosphor. **Autunite** crusts the walls of caves
within six blocks of a uraninite vein in yellow-green scales, which come off by hand, one autunite a side, and 250 mB of
cold sulfuric acid takes one to 125 mB of uranium liquor, as it does carnotite. Each of these is a second source: whatever
gave the metal before still does.

**The caves of the elements, with Esoterra: Depths.** Its 0.47.0 has caves made of what rare elements really come in, and
in a game with them those elements come from there and no longer from this mod's own ores: lithium from the great pink,
green and white crystals of the Kunzite Halls, rubidium from the lilac mica and caesium from the glassy pollucite of the
Lepidolite Grottoes, uranium, radium and the rest of that family from the black ore of the Pitchblende Hollows, chromium
from the Chromite Reefs, nickel from the Nickel Falls and cobalt from the Cobalt Gardens. Every block of them goes into the
furnace, basin or vat its ore did, as it is. The **Platinum Reef**, a seam through each Chromite Reef, goes into aqua regia
in the crude platinum nugget's place, for platinum, palladium, rhodium and ruthenium; a nugget from a river then gives
platinum alone. **Cobaltite ore** fired Hot gives cobalt oxide and, as fumes a steel condenser catches, arsenic; manganese
nodules and crude nickel leave no cobalt behind. Carnotite still lies under the badlands, a lean source of uranium with no
radium in it. In the hollows' pools lies a natural reactor, awake for fifty seconds in every five minutes and deadly to
bathe in then, though water stops most of what it gives off. Autunite crusts the hollows' walls too. Each of those blocks
has a tooltip, and the quest book has pages of its own for the caves. Without that mod, or with one from before them,
everything is where it was.

**Blacklight Caps**, violet mushrooms of its Deep Gardens, give off ultraviolet all round them: what glows in the UV Lamp
glows within seven blocks of one, set down or held in the hand, and under two groves in three there is hidden scheelite
or powellite to show.

**No ore from plain stone.** Create's crushing wheels and millstone get nothing out of tuff, diorite, andesite, granite
or calcite, nor out of Create's ore stones (asurine, crimsite, ochrum and veridium) or the cut and polished blocks made
from them: no nuggets, crushed ore, quartz, red sand or bone meal.

**Nether quartz in crimsite veins.** The Nether's quartz comes in long winding veins of Create's crimsite through the
netherrack, as vanilla's ore veins run copper ore through granite. About a fifth of a vein is **Crimsite Nether Quartz
Ore**, nether quartz set in crimsite (a tenth at a stretch's edge, up to three tenths deep in it), and about one block in
fifteen of the netherrack touching a vein is vanilla's nether quartz ore, a thin fringe round it. The veins run from the
Nether's floor to its roof, Amplified Nether's too, and cut netherrack alone, never basalt, blackstone, nylium, soul sand
or soul soil; vanilla's scattered quartz is gone. The ore gives one quartz and some experience to any pickaxe, more with
Fortune and itself with Silk Touch, as vanilla's does; it breaks like crimsite, a little harder, and crushes into two
quartz and now and then a third. The veins came from Esoterra: Depths, which drew them from its 0.33.3 to 0.36.1 with
vanilla's ore in them, and fall in the same places, so a Nether begun with those goes on with the same veins.

**Heat and the Furnace.** Vanilla's furnace (now the **Cold Furnace**), smoker and blast furnace have gone cold. The
**Furnace** takes their place: crafted exactly like vanilla's, from eight cobblestone, and in vanilla's furnace
textures, but its front is cut open and it has no menu. Click things into its upper chamber and fuel into its
low firebox, watch them glow on the grate, take them out by hand or with a hopper underneath. A sneaking click takes
things back out whatever is in hand: what is finished, then what waits on the grate, then the fuel. Everything that heats
shares one scale: Cold, Warm, Hot, Searing, Blazing. Wood burns Warm, charcoal and coal Hot (so does Immersive
Weathering's charred wood), Coal Coke and blaze rods Searing, though a Furnace's own fire goes no hotter than Hot
whatever burns in it: Searing takes a **Beehive Oven**, or heat from below. A furnace also takes heat from the block
under it:
campfires and magma (Warm), fire and lava (Hot), soul fire and fed blaze burners (Searing), superheated blaze burners
(Blazing). Every level above what a recipe needs halves its time. Fuel in the firebox waits until the furnace is lit,
with a stick rubbed on it, with flint and steel or a fire charge, by hand or from a deployer, or by a Spark Plug; lit, it burns whether or not
there is anything to fire, until the fuel runs out and the fire dies. A shovel puts it out and leaves the fuel in. Heat
from underneath needs no lighting.

**The Beehive Oven.** Thirty-two **Fire Bricks**, a 3 by 3 footing and three rings round a hollow middle with a gap in the front
of the lowest ring for its door, form a **Beehive Oven** as the last one is laid. Fuel goes in its firebox, low in the
front, lit and put out as a Furnace's is (a stick held to any part of it rubs it alight; by hand a stick never goes in
as fuel), and burns twice as fast. Its brickwork warms toward what burns, about a level
every half minute (wood Warm, coal and charcoal Hot, Coal Coke Searing), and holds its heat long after the fire is out,
firing on as it cools; goggles show how hot it is and how long till the next level. Sixteen pieces fire side by side
on its floor, put in at its door, its walls or down its chimney, by hand, hopper, chute or funnel; what is done waits
inside, for an empty hand or a hopper or chest under its footing. Coal charged into a Hot oven cokes on its own gas,
which keeps the oven Hot with no fuel at all; its tar burns away, and nothing it gives off is kept. A crucible on its
top is as hot as its chamber, and a boiler or basin on its chimney mouth boils or heats at Searing. Heat under its
hearth passes up through it, so a superheated blaze burner there makes it Blazing. So does **hot blast** from a Hot
Blast Stove piped into its footing, 16 mB a tick (256 RPM of fans blowing into the stove: a copper or iron fan at
full speed, or two of Create's own): it fans the fire a level hotter, Coal Coke to Blazing, on no more
fuel, and the brickwork warms twice as fast (a Bellows, which stops at Searing, burns the fuel twice as fast). Inside, its brick is sooted
by the smoke of what it fires, thickest up the chimney, and glows through the soot as it heats, the soot burning off.

**Fire Bricks.** **Fire Clay** lies a block thick under every coal seam above y -64 (none under the Deep Gardens' coal): the soil the coal swamps grew in, which fires into brick that takes the heat. Dug with a shovel it breaks into four **Fire Clay Balls** (Silk Touch keeps the block), and a ball fired Hot is a **Fire Brick**. Four make a block of **Fire Bricks**, pale buff, with stairs, a slab and a wall.

**Steam and mixing.** A Furnace or a Beehive Oven heats a Create steam boiler or basin standing on it. A Warm or Hot
fire only keeps a boiler simmering, as a campfire would, and is too cool for heated recipes, and a Furnace's own fire
goes no hotter; a Searing oven (Coal Coke, or charcoal fanned by a Bellows) heats either like a fed blaze burner, so
steam engines and heated recipes no longer wait for blazes. Heat from under a furnace passes up unchanged, and a lit furnace burns its fuel whether or not the boiler or basin has
work, firing its chamber at the same time. Superheating takes a blaze burner, a Steel Furnace burning hydrogen or
ethylene at Blazing, or a Tungsten Heater fed argon. Power Grid's Basin Heater and heating coil are wound of iron wire
and stop at Hot, however hard they are driven, so a basin over one is heated but never superheated.

**Bellows.** A Create-powered Bellows blows into the block its nozzle faces. A furnace there, or a furnace standing on
a fire there, burns one heat level hotter (a Furnace's fire up to Hot, a Beehive Oven's, blown into its footing, up to
Searing), and fuel it fans burns twice as fast; a campfire it blows into cooks twice as fast. So a campfire-heated
Furnace reaches Hot with no fuel. It works at any speed (2 su per RPM); a crank at the back pumps the lid once per turn. It is made of planks,
leather and a brick round a wooden shaft, with no andesite alloy, so charcoal it fans in a Beehive Oven is a way to
Searing before there is any Coal Coke.

**Bloom iron.** Iron ore no longer smelts. A Searing Beehive Oven (or a Furnace over a fed Blaze Burner) fires bog iron, hematite, magnetite or raw iron into a glowing **Iron Bloom**; four strikes on
an anvil (or one Mechanical Press) beat out an ingot and often **Slag**, which fertilises like bone meal and washes
back into iron nuggets.
Before there is iron for an anvil, a **Stone Anvil** (smooth stone, stone and cobblestone in the anvil's pattern) does
the striking: it has no menu, cracks as you work it, and crumbles after about fifteen blooms. Iron ore of any kind fired at
Blazing gives two blooms. Ancient debris needs a Blazing furnace.

**Steel.** Four iron ingots, four Coal Coke and a clay ball to seal them make a **Cementation Pack**. Fired at Searing,
in a Beehive Oven or over a fed Blaze Burner, the iron soaks up carbon and comes out as four **Blister Steel**, the slowest firing there is.
Blister steel is brittle, and only a Mechanical Press beats it into a **steel ingot**. Ingots press into **steel
sheets**, and a sheet applied to a stripped log makes **Steel Casing**, the way Create makes its casings.

**The blast furnace.** For steel in bulk, a **Blast Furnace** is stacked from sections, each formed from ordinary blocks
the moment the last goes in: a **Hearth** (stone bricks under a ring of steel casing round a crucible), a **Bosh** (a
ring of steel pipes), one to four **Stack Rings** (stone bricks bound in steel casing) and a **Top** (steel casing round
a hopper, drawn as a smooth steel cone with a hopper's bowl on it). Charge iron ore, coke and limestone (or calcite,
chalk or quicklime) at the top, blow air into the bosh with an Encased Fan (1 mB a tick for every 16 RPM) and light it
with flint and steel. Each ore runs down into the hearth as an ingot's worth of molten **Pig Iron**, every two give a
Slag out of the notch, and the taphole pours into whatever stands under its runner: Sand Molds, a crucible or a
converter. Each ring past the first gets half an ore more out of a coke. Its top gas, piped off the middle of any side
of the top (a square duct stands out to meet the pipe), feeds **Hot Blast Stoves**, two across and seven tall (a stone
brick plinth with a steel pipe at one corner and five courses of steel casing), which burn it to heat their checker
bricks and blow air through them as Searing hot blast: piped into the bosh through steel, it smelts twice as fast on the
same coke. The same hot blast fans a Beehive Oven to Blazing and lifts a Steel Furnace's fuel a level. Shut by a
redstone signal, a stove's burner and air stop, and **fuel gas** or **methane** piped in cracks on bricks over 900 °C
(the **thermal black** process, 8 mB a tick, cooling them 0.1 °C a mB) into 2 mB of hydrogen a mB, drawn off only from
under the plinth so a hot blast pipe never fills with it, and a **Carbon Black** for every 250 mB, which a hopper or
chute under the plinth or an empty hand takes; with the signal gone, bricks still over 600 °C light the gas again, and
a comparator reading the bricks can run the round. Carbon black stands in for two of a tyre's rubber and makes black
dye. Top gas nothing draws burns off at the hopper. A **Bessemer Converter** on a shaft takes the pig iron and
blows air through it, or oxygen five times as fast; the carbon burning keeps it molten, and tipped, it pours steel.

**Supports.** Shafts and cogs no longer hang in the air. Each is held by a **support**: a machine,
gearbox, clutch, gearshift, chain drive, encased shaft or cog, or a shaft or cog with a **bracket** bolted to a solid
block (a floor, wall, ceiling or the top of a post). A support holds the parts in line with it as far along as
their material reaches: wood and brass two blocks, andesite, copper and iron four, steel, aluminium and titanium six. A part out
of reach of every support will not go on. A bracket goes down on its own against a solid face, and a shaft or
cog placed into it lies along it and is held by it; a bracket also clips onto a part already placed, and with brackets
in your offhand one is fitted to each part as you place it. Take a support away and the parts only it held drop
off; break the block a bracket is bolted to and the bracket falls off. Brackets come in every wood, brass, copper, iron, steel, aluminium and titanium besides Create's own, and
any shaft or cog goes into any material's casing (andesite, brass, copper, iron, steel, aluminium or titanium; iron's is the
**Iron Casing**, an iron sheet on a stripped log), which is never used up. A cog used on a placed casing goes into it
the other way round, as an encased cog across the face you clicked, and the casing pops back out (sneak to put the cog
beside it instead). A rotation speed controller holds the large cog in its top slot. Goggles show what holds a part, how far it reaches, its top speed and its load limit. A
support's tooltip (a gearbox's, clutch's, gearshift's, chain drive's, bracket's, casing's or machine's) rates its
**Stability**, the top speed it turns at (Wobbly to Rock-solid), and a shaft's or cog's its **Strength**, the load it
carries (Flimsy to Unbreakable), with a bar, as Create rates stress; with goggles on it gives the RPM or su.

**Shaft and cog materials.** Only supports have a top speed, their Stability: a part in a bracket or casing turns
as fast as the bracket or casing allows, whatever the part is made of, and a gearbox or machine as fast as its own
material allows. Wood turns to 64 RPM, brass 96, Create's andesite parts 128, copper and iron 256, steel
and aluminium 512, titanium 2,048; past it a support grinds, smoking or sparking, then breaks, and what only it held drops. The
bare parts in between take any speed. Shafts and cogs have a Strength instead, the load they carry: wooden, brass,
copper and aluminium ones carry 2048, 3072, 4096 and 8192 su, and put more stress through a network than one carries
and it wobbles for about a second, then breaks off and drops, bare, bracketed or encased. Andesite, iron, steel and
titanium ones carry any load, and supports never break from load, so a wooden shaft is a fuse between an engine
and a risky machine. **Brass** shafts and cogs are delicate polished clockwork that never tarnishes, only a little stronger than
wood (brass already makes some strong devices): a slender plain arbor and thin spoked wheels, with brackets drawn as
a watch's clock bridges. Brass has gearboxes and chain drives but no clutch, gearshift or chain gearshift. Copper oxidizes; iron is slightly heavier to turn and rusts only when
wet or under rustier iron; steel is the heaviest and rusts like iron, but only to its first stage; aluminium has no drag at all and never weathers,
but melts beside anything Hot, and its brackets and casing (and so its gearboxes, clutches and chain drives) need
a Polyethylene Bushing (see Plastics below); titanium is the fastest of all (see Titanium below). Steel, aluminium and
titanium are the only materials past 256 RPM, so Create's speed cap is raised to 2,048 when a world loads
(`raiseCreateSpeedCap` in the server config). Copper, iron and steel
parts, brackets and casings weather through four stages like copper blocks, each stage adding friction at a
support; honeycomb waxes them and axes scrape them.

**Every wood.** Wooden shafts, brackets, gearboxes, clutches and gearshifts come in all eleven woods, oak to bamboo, so they can
match what they are built into. Only the look changes: every wooden support tops out at 64 RPM and every wooden shaft gives way first under load. Crimson and warped
parts are cut from stems and do not burn. Each part is made of one wood: its logs make its shafts, and its stripped log
or wood cases its gearbox and clutch. Create's water wheel takes any wooden shaft as well as its own, so a stream
turns a Bellows long before there is andesite alloy. The one wooden part of earlier versions loads as oak.

**Wooden movers.** Mechanical bearings, pistons (sticky too) with their poles, gantry carriages and gantry shafts, and
rope pulleys also come in every wood, for drawbridges and gates. They work exactly like Create's: a wooden piston
pushes out its own wood's head on any wood's poles, slime makes it sticky, and a wooden carriage rides any gantry
shaft, Create's included. The ones that turn top out at 64 RPM like other wood, and Create's own count as andesite
(128 RPM). Crafted like Create's from one wood: its stripped log as the casing and its shaft as the shaft, its slab in
a rope pulley, its gearbox in a gantry carriage, and planks round a stick (poles) or redstone (gantry shafts), so no
andesite alloy is needed.

**Gearboxes.** Wooden, copper, iron and steel gearboxes join Create's, which is the andesite one and now shares the andesite
top speed (128 RPM). Each relays rotation like Create's gearbox with its material's top speed and weathering, so fast
lines need copper, iron or steel gearboxes and a wooden one is the cheapest. Crafted like Create's: four shafts or
cogs of the material around a stripped log, copper casing, Iron Casing or steel casing. A gearbox stands upright, but lies on
its side to meet a shaft above or below it (or when placed sneaking), so there is no separate vertical item.

**Clutches and gearshifts.** Create's clutch and gearshift are andesite too, so they also stop at 128 RPM. Wooden,
copper, iron and steel ones cut off or reverse the far side when powered, just like Create's, with their material's top speed
and weathering. Crafted like Create's, from the material's casing, a shaft (clutch) or cog (gearshift) and redstone;
wood has no cogs, so a wooden gearshift is a wooden gearbox and redstone. A wooden clutch is the cheapest switch.

**Chain drives.** Create's encased chain drive and adjustable chain gearshift are andesite as well, so they stop at
128 RPM, and a powered chain gearshift doubling 128 RPM now breaks the andesite drives past it. Copper, iron and steel
chain drives and chain gearshifts relay rotation along a row just like Create's, with their material's top speed and
weathering, and one row can mix materials. Crafted like Create's, from the material's casing and three of its
nuggets; a chain drive and an electron tube make a chain gearshift. Goggles on a powered chain gearshift say how much
faster the rest of its row turns.

**Machines in every metal.** Presses, mixers, millstones, encased fans, saws, drills, deployers and mechanical arms
come in copper, iron, steel, aluminium and titanium as well as Create's own, which count as andesite (the arm as
brass). Mechanical crafters are Create's brass ones only. Each works exactly like Create's and with Create's other machines (chutes, arms, crafter
grids, contraptions, schematics), in its casing's colours. A machine is a support held to its material's top
speed (brass 96 RPM, andesite 128, copper and iron 256, steel and aluminium 512, titanium 2,048) and breaks past it; it takes any
load (only the shafts and cogs driving it break from load), draws its friction, and copper, iron and steel ones weather like parts. Use a casing on a placed
machine to make it that material, a step down as well as up: it keeps its facing and contents and the casing it had
pops out. Crafted with Create's recipe and the tier's casing. Crushing wheels stay Create's andesite only: they are
no support and carry any load, but still turn no faster than 128 RPM. A copper, iron, steel or aluminium mixer
fits a vat of its own metal as its vat form.

**Drill bits and saw blades.** Every drill and saw, Create's and each metal's, comes with iron bits or an iron blade
and takes stone, gold or diamond ones: use them on a placed drill or saw to fit them (a deployer can too), and the old
ones pop out. They never wear, and a broken drill or saw keeps what it had fitted. Bits cut what a pickaxe of their
material could mine at that pickaxe's speed, so obsidian, crying obsidian and ancient debris need diamond bits (a third
faster than iron, twice the stress). Stone bits need no iron and half the stress but cut a third slower and stop at
gold, diamond and redstone ore; gold bits cut twice as fast for half the stress but only what a golden pickaxe can, so
they stop at iron, copper and lapis ore. A drill stuck on a block too hard for its bits throws sparks, and looking at it
says which bits would cut it. Blades work the same way on a saw, and every blade cuts wood: a gold blade strips and
planks logs twice as fast for half the stress, but gold is too soft for stone, which skates across it uncut in a shower
of sparks and moves on; diamond is the fastest stonecutter. Three of the material over an iron ingot make bits, over an
iron sheet a blade. The stone, golden and diamond drills and saws of earlier versions are gone.

**Weathering.** Copper and iron weather within a day: vanilla's copper blocks, stairs and slabs, Create's copper
shingles and tiles, this mod's parts and, with Immersive Weathering, its cut and plate iron and iron doors, trapdoors
and bars. Each block weathers by itself rather than waiting for the blocks around it, and stops at a stage of its own,
the second-to-last or the last (weathered, or fully oxidized or rusted), picked for its spot; so a build weathers into
a mix, not one flat green. The copper on Water Coolers, Radiators and the Arc Furnace weathers too, for looks only. An
axe scrapes a block back and it weathers to the same stage again; honeycomb keeps it as it is. Iron only rusts while
wet, in rain or water, so indoor machines stay free of friction and iron under a roof stays clean; but rust runs
down, so dry iron under rustier iron rusts too, never past the block above it. A Block of Steel rusts too, only while
wet and one stage, to Exposed Steel, spotted with rust; it has a waxed twin. **Plate Steel** (Create's Block of
Industrial Iron, renamed since 0.154.0) rusts the same way into **Weathered Plate Steel** (Create's Block of Weathered
Iron), as do its slabs and stairs; four Blocks of Steel craft eight, a stonecutter cuts a Block of Steel into two and
plate steel into slabs and stairs, and every form has a waxed twin. Create's iron windows made from it go by its name
too. A Block of Titanium never weathers in the rain; heat colours it instead (see Titanium below). The pace and the
mix are in the server config, which can also switch all of this off.

**Fluids and heat.** Every fluid has a heat on the furnace's scale, and every pipe, pump and tank a limit.
Aluminium pipes, pumps and tanks hold only Warm fluids; brass and iron ones and Create's copper parts hold up to
Hot, like lava; steel ones hold up to Searing, like molten copper, gold and brass. Nothing carries Blazing iron, steel
or netherite: those are poured. A part holding something too hot glows and smokes for about three seconds, then bursts
and spills what it held; aluminium melts into rough aluminium, and beside anything Hot it melts too.
**Brass** pipes are thin and fine, 6 px
across, and a line with one in it carries half as much. **Iron** pipes, pumps and tanks rust in the weather, never from
what runs inside, and rusted through they drip until scraped, cleaned with acid or waxed. With `rustedIronLeaks` on in
the server config (off by default) they also leak: every rusted block loses 1 mB a tick, liquids dripping away and gases
getting out as clouds. **Steel** pipes, pumps and tanks rust as iron does, but only to their first stage, and never
leak. **Aluminium** ones never weather. **Nickel** ones never weather either, hold up to Searing, and are the only
ones fluorine leaves alone: it bursts, melts or sags every other pipe, pump and tank as heat past its limit does.
Pumps run to
96 RPM in brass, 256 in iron, nickel (its works are iron) and Create's copper, and 512 in steel and aluminium (aluminium's heating with friction, as
its supports do). The **Brass Mechanical Pump** has a handwheel: hold right-click on it to set the most it lets
through, from 1 to 24 mB a tick, which is all it moves at 96 RPM. Every pipe, pump and tank is crafted as Create's copper ones are, in its own metal, but
iron's upright grids are Create's chute and item vault, so iron pipes are made across only and an iron tank has its
sheets either side of the barrel. Create's copper pipes, pumps and tanks weather like copper blocks, for looks only. A pipe joins only pipes of its
own metal (copper, brass, iron, steel, aluminium, nickel or PVC), while pumps, valves and smart pipes join any, so one
of them goes between two metals. As on Create's copper pipes, a wrench on a brass, iron, steel, aluminium or nickel pipe makes
it a straight, windowed length of the same metal, showing what flows through, and a wrench turns it back; it is still
that pipe in every way, rust and heat included, and breaks back into a plain pipe. Iron and brass tanks make Create's ordinary
boilers, aluminium and nickel ones none. A boiler of **steel tanks** is compact, a level for every two tanks, and runs only on
pressurised steam piped in from a Pressurizer, not on water and fire (its goggles show its size and steam). Steam its
engines do not use builds pressure: a steam whistle vents it, screaming, and without one the boiler bursts and scalds
whoever is near.

**Pipe streams.** A liquid pushed out of an open pipe end leaves as a stream of drops of itself: poured out of an end
facing sideways and falling away steeply, thrown up as a fountain from one facing up that falls back all round the pipe,
and straight down from one facing down. The harder it is pushed the further it goes: 128 mB a tick, a pump at 256 RPM,
throws a fountain 8 blocks up, and pours 3 blocks out from the side of a pipe 2.5 blocks up. Each bucket's worth is a source block where the stream lands, run down to rest on what is under it, and a lake or
the sea takes it in. A liquid landing in water colours it, and the colour clouds out through the water: a closed pond
ends up evenly coloured, while in a lake or the sea it thins away. Lava landing in water makes stone, molten metal
sinks and sets on the bottom, and liquid air freezes it. Whatever stands in a stream is shoved along it and splashed:
water puts out fire, lava starts it. `pipeStreams` and `waterTints` in the server config turn them off.

**Steam engines and electric pumps.** Brass, iron and steel have **steam engines** of their own, made as Create's is
with their metal's block in place of the copper block. Each goes only on tanks of its own metal, and Create's only on
copper ones; whatever its metal, an engine runs as Create's does, so the metal changes the boiler, not the engine.
An engine turns a shaft of any material, which needs a bracket or support like any bare shaft, and a boiler's gauge is
drawn in its tanks' metal. Aluminium tanks make no boiler, so there is no aluminium engine. Power Grid's **electric
pump** is the copper one, and iron, steel and aluminium have their own, each a Power Grid electric motor on a pipe of
its metal. They go faster the more power they take, up to their metal's pump speed (256 RPM in iron, 512 in steel and
aluminium), draw what Power Grid's draws, and hold, rust or melt as their metal's pipes do. There is no brass one: the
Brass Mechanical Pump's handwheel does its job, and one from an older world is Power Grid's pump. There is no nickel
one either: a fluorine line is pumped mechanically.

**The Crucible.** A fired clay pot hung on a shaft, its clay a dark fired brown. It melts ingots, nuggets, sheets,
blocks and ore (90 mB an ingot) with the heat under it, a lit Furnace or a Beehive Oven's top it stands on as hot as that burns: tin, lead and solder at Warm; zinc and aluminium at Hot; copper, gold, brass
and bronze at Searing; iron, steel and netherite over a superheated Blaze Burner or a Tungsten Heater fed argon. Metal tools and armour, Create's
diving gear among them, melt into half the metal they were made of. Metals that meet in it join as brass, bronze
(copper and tin), solder (tin and lead), steel (iron and a Coal Coke) or netherite (gold and netherite scrap). Turning its shaft tips it over to pour whatever rises over its lip into what is in front: a **Sand
Mold** set down in front of it or on a depot or belt (pressed from sand round an ingot or a block; set down, it turns
its runner to the stream), which sets and breaks out as an ingot or a block; a tank; another crucible; or the ground, where molten metal runs like slow lava, starts fires and sets into
rough metal that mines back into ingots. Twenty-seven crucibles placed as a cube join into one big crucible that works
nine times as fast. **Metal is cast:** nothing fires or smelts into a metal ingot but the Bronze Mix, so every ore that did
melts in the crucible instead (iron still comes from the bloom, and blister steel is pressed into steel), and Create's
mixer makes no brass or bronze. Create's hand crank takes stone instead of andesite alloy, so a crucible on a Furnace
of Coal Coke is tipped and poured before there is iron.

**Power Grid and Bakelite.** Create: Power Grid is required now: its motor and transformer core take steel, and its
circuit boards, switches, buttons and sockets take **Bakelite**. Coking coal in the Furnace gives off **coal tar**, and
charring logs gives off **wood spirit**; pipes draw them off the Furnace, and what nothing takes burns away at the
chimney. The glass lab (below) distils them into, among other things, phenol and formaldehyde, and a press over a
heated basin sets 50 mB of each hard into Bakelite, about five to a bucket of coal tar. Bakelite comes as black
sheets, the black of the Electrolyser's head.

**Power Grid's parts, made as real ones are.** A **Coil Winder**, in andesite and every machine metal, winds Power
Grid's coils, draws an ingot of copper, iron or gold into four wire and rolls capacitors of aluminium foil and waxed
paper. A Pressurizer turned the other way pulls a vacuum and seals Power Grid's bulbs and tubes over Hot heat, some
filled with hydrogen, neon or argon piped into its vessel; neon is a trace that gathers at the top of the air column,
a mB for every 55 buckets of liquid air. Insulation is PVC, resistors and brushes carbon, magnets steel, varistors zinc
oxide and insulators glass, and the battery is copper and zinc in salt water. Resistors, relays, gauges, the
multimeter, diodes, transistors and chips are soldered: two parts tin to one of lead, alloyed in the crucible, cast
into bars and drawn into **Solder Wire** on the Coil Winder. Chips, transistors, diodes and solar
panels are made on **silicon wafers**: quartz reduced with coke in the Arc Furnace, worked into trichlorosilane with
hydrogen chloride in a Steel Furnace, distilled and laid down as polysilicon by hydrogen at Blazing. A **Crystal
Puller** melts polysilicon with a dopant in a quartz crucible over Blazing heat and, under argon, draws one crystal up
out of the melt as its shaft turns, at 16 RPM at most (faster, the crystal melts back): boron oxide, from borax, grows **P-type** silicon, and red phosphorus, from bone meal in the Arc Furnace, **N-type**. Sawn, lapped,
etched and polished on the belt, the wafers are diced by a saw into the four whole **dies** inside each one's rim, and
Power Grid's parts are built of dies by junction: a diode is a P die and an N die, transistors N-P-N or P-N-P; a solar
panel takes whole wafers, N on P, as real cells do. Fired with an oxide and taken three times through photoresist, a
photomask, caustic developer and **hydrofluoric acid** (fluorite in sulfuric acid), a wafer
becomes an **Etched Wafer**, drawn in a drifting rainbow sheen, which a saw dices into the **etched dies** chips and
static induction transistors are built on. A gold saw blade, too soft for stone, is too soft for silicon.
Hydrofluoric acid eats glass: it etches through windowed pipes and cracks lab glass. The **Sodium-Sulfur Battery** holds four times what Power Grid's Battery does at a steadier voltage, and comes
full, but works only hot: it needs Warm heat or hotter under every block of its bottom, and cold it keeps its charge but
gives and takes none. It is built on the assembly line from a Steel Casing, beta-alumina tubes (alumina and soda ash
fired at Blazing) and spouted molten sodium and molten sulfur; the crucible melts sulfur. The **Lead-Acid Battery**,
lead sheet pasted with litharge in sulfuric acid on a Conductive Casing, holds twice what Power Grid's Battery does at
any heat and comes empty, but charged past full it gasses acid fog over its top that stings and rusts what is near, so
cut the charge once it is full.

**The lithium battery.** The pegmatites put to use, as the real cell is made. Lithium carbonate ground with cobalt oxide
is a **lithium cobalt blend**, fired Searing into **lithium cobalt oxide** (giving off carbon dioxide); a Deployer
spreads it on aluminium sheet for a **cathode sheet**, and petroleum coke on copper sheet for an **anode sheet**. A
press flattens polyethylene pellets into **separator film**, and a Coil Winder rolls a cathode, an anode and two films
into a **jelly roll**. Hydrofluoric acid takes lithium carbonate to two **lithium fluoride**; fluorine piped into a
Pressurizer over red phosphorus makes **phosphorus pentafluoride**, which lithium fluoride takes up in a vat as
**lithium hexafluorophosphate**. Ethylene and oxygen over a silver ingot in a Steel Furnace at Warm make **ethylene
oxide**, which takes up carbon dioxide in a vat as **ethylene carbonate**, and the salt mixed into that is **lithium
electrolyte**. On the assembly line a jelly roll is canned in aluminium sheet, filled with 50 mB of electrolyte and
pressed into a **Lithium Cell**, and an aluminium casing taking two cells and a nickel sheet three times over is a
**Lithium Battery**. A block holds eight times what Power Grid's Battery does at any heat, its voltage nearly flat from
a tenth to nine tenths full, and comes 30% charged, the most a lithium battery may hold to fly as cargo on its own. It
is Power Grid's battery in all else: blocks join up to three across and five high, and Display Links and the Threshold
Switch read it. Nothing in it stops a charge: whatever is pushed in past full turns to heat, so let a Threshold Switch
stop the generator through a clutch. Fire, lava, magma or a lit campfire against it heats it too (150 W a face). From
90 °C it hisses, and at 150 °C it runs away: it vents smoke for three seconds, then burns for ten, and up to thirty more
the fuller it was, setting fires round it, burning what stands close and pushing 400 W into each lithium battery
against it, which may run away in turn. Burnt out, every block of it is a **Burnt Lithium Battery**, and one broken
while it runs away drops one; crushed, a shell gives back some cobalt oxide, aluminium and copper. Goggles show its
charge, its temperature, and when it is charged past full, hot, venting or burning. Let loose, ethylene oxide sinks as a
faint haze that sickens and weakens whatever breathes it and flashes at a flame, and phosphorus pentafluoride fumes as
it sinks, poisoning and weakening.

**Germanium transistors and the vanadium flow battery.** The refinery leftovers put to use. Germanium is pulled in the
same Crystal Puller at only Hot, out of a **Carbon Crucible** (an unbaked carbon electrode pressed into a pot and fired
Hot) under 250 mB of hydrogen: two germanium and an antimony nugget grow an **N-type germanium crystal**, two germanium
and a gallium nugget a **P-type** one. Molten germanium neither wets carbon nor eats it, so four pulls in five the
crucible goes back in for the next charge (with no room, it is set down in front of the viewport), and the fifth it
crumbles. A saw cuts a crystal into 32 dies. Two indium nuggets on an N-type die, or two lead nuggets and an antimony
nugget on a P-type one, fired Hot, make a PNP or an NPN **junction**, which with a copper wire and an iron nugget for its
can makes a **Germanium Transistor**: a Power Grid circuit part with the legs of Power Grid's own BJT, so a schematic
drawn for one takes the other. It switches on at about 0.2 V for a milliamp and 0.33 V for a hundred, where silicon
wants about 0.5 and 0.6, but burns out at 90 °C, where Power Grid's parts last to 175: it sheds about 13 W in a
temperate place before it gets there, so a board of them wants a fan sooner. A **Flow Cell** (four steel sheets, a
copper wire, two PVC sheets, a carbon electrode and rubber) is a vanadium flow battery's stack, wired as Power Grid's
Battery is. Set between two tanks of **Vanadium Electrolyte** (vanadium oxide stirred into a bucket of sulfuric acid
with 100 mB of sulfur dioxide, in a vat), its negative side on the left as you face it, it holds 120 Wh for each bucket
of electrolyte on the smaller side: the electrolyte is the charge, kept with the tanks, so every cell on the same two
tanks draws on one charge (more cells, more power at once, no more stored), a cell broken and set back finds it there,
and draining a tank drains it. A tank two pairs of tanks share is split between them. A cell gives 11.4 V empty to 13.6
V full, its resistance rising toward either end; with no tank, no electrolyte or the same tank on both sides it holds
nothing and next to nothing flows through it. Its sight glasses show the vanadium's colour, green and blue empty to
violet and yellow full, a comparator reads the charge, and goggles show each side's electrolyte, the charge in Wh and how
many cells share it.

**The thermocouple and the palladium membrane.** The platinum metals put to use. A platinum ingot and a rhodium sponge
hot-pressed in a heated basin make a **platinum-rhodium ingot**, and a Coil Winder draws eight **platinum wire** or
**platinum-rhodium wire** from an ingot. The two wires, an alumina and a redstone dust make a **Thermocouple**, which goes
on a floor, wall or ceiling as a lever does (on a pipe or shaft it sits down onto it, as an anode does, and it bolts onto
anything with something in it to read, whatever its shape) and every half second reads what it is bolted to: a tank,
basin or pipe by the fluid in it, at that fluid's own temperature; a Power Grid heater or part, or a friction point, by
its own temperature; and a fire, a Furnace or anything else that heats a basin by its heat (Warm 250 °C, Hot 700,
Searing 1200, Blazing 1500). It gives a redstone signal of 1 for every 100 °C, 15 at 1500 °C, to every side but the
block it reads, and goggles show what it reads. A **Palladium Membrane** (a palladium foil between two steel fluid pipes
and two steel sheets) lies along the way it was placed, a wrench on its top turns it, and it is set over heat as
glassware is. Fed **fuel gas** at an end, Hot or hotter, it parts it into **hydrogen** and **methane**, half and half, 4
mB a tick at Hot, 8 at Searing and 16 at Blazing, and pushes the hydrogen up into whatever takes it on its top and the
methane out of its ends into whatever takes it there, so tanks set against it need no pumps; pumps can still draw
either off. Hydrogen in it below Hot, waiting in the fuel gas or not yet let out, cracks it within five seconds with a
snap: a cracked membrane shows a split in its shell, takes nothing in and parts nothing until a **palladium foil** used
on it mends it, and broken, it comes away cracked. **Methane** burns in a Steel Furnace as fuel gas does and in a Hot
Blast Stove a little richer, and let loose it flashes at a flame as fuel gas does.

**Hotter heaters and the Sintering Clamp.** The hard metals put to use. A heater is as hot as its wire lets it be:
Power Grid's Basin Heater and heating coil are wound of iron and stop at Hot. A Coil Winder draws four **nichrome
wire** from a nichrome ingot and winds four onto a fire brick as a **nichrome coil**; five coils, four copper sheets and
a conductive casing make a **Nichrome Heater**, which holds Searing in plain air. Five **tungsten filaments**, two
molybdenum bars and two nickel sheets round a conductive casing make a **Tungsten Heater**, which goes on to Blazing and
superheats a basin from 1,200 °C, but from 400 °C up its tungsten burns in air: argon piped into any side but its top
goes out at 1 mB a second while it is hot (it holds a bucket, about 17 minutes of heating), and hot and dry it smokes
for two seconds and burns out. Burnt out, it takes no current and gives no heat until a tungsten filament used on it
mends it, and broken, it comes away burnt out. In all else both are Power Grid's basin heater: its shape, its terminals,
its resistance, and the same heat for the same power. Tungsten melts far past any furnace, so four of its powders pressed
in a basin make a **pressed tungsten bar** (or a molybdenum one), and a **Sintering Clamp** (four copper ingots, a
copper wire and three steel sheets) welds its grains with a heavy current. It takes a bar by hand, funnel, chute or
hopper, and with a bar in it is a Power Grid device between its two terminals: at least 2 kW through a tungsten bar,
or 1 kW through a molybdenum one, sinters it once it has taken 120 kJ (60 kJ), a minute at 2 kW. Short of that it only
glows. An empty hand takes out whatever is clamped, funnels and hoppers only finished bars, and a bar taken out half
done starts again. A Coil Winder draws four tungsten filaments from a sintered bar.

**The glass lab.** Glassware on iron retort stands, early enough for a campfire: lab glass takes its heat from what is
under it, as a basin does, but cracks over Searing heat, and hot glass cracks in rain or beside water, so a lab needs a
roof (glass will do); cracked glass shatters five seconds later and spills what it held. A **still** is a **round
flask** over heat, up to three **glass column** pieces, a **still head** with a thermometer, a **coil condenser** on its
side arm with water through it (cold water twice as fast, coolant three times, coming out warm) and a **cow receiver**
under the drip. A bucket in the flask comes over cut by cut, lightest first, each into a fresh flask of the cow
receiver: wash at Warm gives 250 ethanol and leaves warm water; wood spirit at Warm gives 100 acetone and 300 methanol
and leaves 600 vinegar; coal tar at Hot gives 150 light oil, 250 carbolic oil and 250 creosote and leaves 350 **pitch**.
As each cut ends the thermometer gives a redstone pulse and the still turns the receiver to its next flask; acetone and
methanol boil close together, so they come over at a quarter of the pace in a bare still, half with one column piece and
full pace with two. A pipe filling the flask a little at a time still gives whole batches: it starts on a full bucket,
or a second after the last of a smaller one comes in, and a smaller batch's cuts come out in proportion over time. A
bucket takes back a whole bucket of anything, and pours water into the condenser, and sneaking with an empty hand tips
out what is left, so a still runs by hand alone. On the bench, a **hot tube** with **copper mesh** inside turns methanol
into **formaldehyde** over a fire (and ethanol into ethylene over alumina); a **settling flask** settles **naphthalene**
out of carbolic oil; a **separating funnel** shakes the strained oil with caustic soda into sodium phenolate under
creosote, the heavy layer out of its tap and the light out of its neck; and a coil condenser standing on a round flask
makes a **reflux flask**, which cooks what a heated basin mixes from fluids alone. Sodium phenolate stirred with CO2 in
a vat gives **phenol**. CO2 comes from fermenting and from limestone fired at Searing into **quicklime** (slaked in
water, it mixes with soda ash from kelp ash into caustic soda and chalk): a Furnace over a fed Blaze Burner keeps it, a
Beehive Oven lets it up its chimney. Let loose, it sinks into low places and smothers what breathes there. Vinegar takes the patina off copper, poured or from a Spout. A heated basin working
ethanol, methanol or ethylene dichloride loses a quarter as much again as vapour unless a coil condenser is fitted to
its side. Lab glass is nearly clear, with a thin white line along the outer edges of a piece so its shape shows,
and a glint in the corner of each face, as vanilla's glass has. Any piece clicked onto a **lab bench**, a rod on a small
andesite casing base, stands in it, the bench's clamp gripping it; an empty hand lifts it out whole with what it holds,
and mined, glass comes away only to Silk Touch. A hand **flask** carries up to a bucket of one liquid from glass to
glass, scoops a liquid up as a bucket does when empty, and stands in a bench too. Set beside a bench in mid air, a bench
hangs from it, with no base and a bar across to the other's rod, up to six out; take away what holds benches up and
they come down a block at a time, as scaffolding does, the glass in them smashing.

**The steel column.** **Steel Column Sections** join as fluid tanks do, one to three across and up to sixteen high,
each block layer a section, over heat as a basin takes it: every block under the column hot enough for its mixture adds
a bucket every ten seconds to its pace, twice that for each level hotter. A **Steel Condenser** beside the bottom
section, cooled by water, cold water or coolant (10, 20 or 30 mB a tick), takes the vapour line from the top, a solid
pipe you stand on and can't walk or build through: mining it mines the condenser, and a section set on the column's top
takes the place of its bend and moves it up. Feed
piped into the bottom section splits nonstop, every cut at once, each in its own section in boiling order: a pipe on a
section's side draws the cut that condenses there, the lightest goes over the top and comes out of the condenser's ends
cold, and the bottom gives what is left. The wash needs two sections and coal tar four; wood spirit's acetone and
methanol boil close together, so it needs five, or three with as much of the top cut piped back into the top section
as is kept (a reflux ratio of 1), which halves the pace. A cut nobody draws holds the column up. Cuts leave as hot as
their section, so carbolic oil, creosote and vinegar come out as **hot** forms that no PVC pipe carries until a steel
condenser set inline on a pipe cools them (hot creosote soaks timber and burns as it is, and hot vinegar cleans
copper). What a column too short for its mixture has no room for escapes over the top as **solvent vapour**, a low haze
that flashes into flame at a fire, a torch or anything else warm or hotter, and sets alight what stands in it.

**Crude oil.** Pockets of **crude oil**, ten to sixteen blocks across, lie sealed in the deepslate between y -40 and
-16, about one in every six by six chunks, with no sign of them until you dig in. Spilt, it creeps out slowly, is as
sticky as a cobweb, and burns: fire, lava or anything alight wading in sets it going, and a lit spill burns itself out.
A hose pulley never runs a pocket dry, but the oil is thick and comes up a bucket every ten seconds, however fast the
pump turns. A still or a column five sections high splits it into **sour gas** (out of the still's vent or the
condenser's gas outlet), **naphtha**, **kerosene**, **diesel**, **heavy oil** and **bitumen**, the middle three drawn
hot from a column. Naphtha and pressurised steam in a Steel Furnace at Searing crack into **ethylene** and **fuel gas**
(the Steel Furnace now takes a second fluid); over alumina in its chamber instead, at Hot, naphtha is reformed into
**gasoline**, giving off hydrogen, no steam needed. Heavy oil left to settle drops **paraffin wax**, which does everything
honeycomb does and makes candles, and leaves **fuel oil**. Bitumen boiled down in a basin over Searing heat gives
**petroleum coke**, which works wherever Coal Coke does. Fuel gas (up to Blazing), fuel oil and sour gas (up to
Searing) burn in the Steel Furnace, but sour gas burns dirty: its **sulfur dioxide** sinks round the furnace, killing
plants and choking what breathes it. Let loose, sour gas poisons and fuel gas is harmless, and both flash at a flame.

**The diesel engine.** An old stationary engine in one block, opened up so its works show: the crank, rod and piston
turn and slide in the open, the governor's balls swing out as it comes up to speed, and the rain cap on its smoking
stack jumps with each puff, beside a spoked flywheel. Fill it with diesel or kerosene (piped in or by bucket), crank its shaft at 8 RPM or more for two seconds, and it
catches, turning the way it was cranked at 32 RPM with 16,384 su, a whole steam engine's worth, for a bucket every
fifty seconds; kerosene gives three quarters of that. It stalls when it runs dry or is overloaded, and must be cranked
again.

**The gasoline engine.** A V6 in one block, as Create would build one: six brass pistons pump in and out of their
sleeves in two banks, and a belt turns the cam pulleys at half the crank's speed. Pipe gasoline or naphtha into its top
or bottom and give it a redstone signal: its starter turns it over and it runs at 64 RPM with 8,192 su, twice
the diesel's speed at half its strength, for a bucket every fifty seconds (three quarters of that on naphtha). Cut the
signal and it stops; stalled with the signal still on, dry or overloaded, it tries again every three seconds.

**Salt water, chlorine and hydrogen.** Water taken from the sea, by bucket, pump or hose pulley, is **salt water**.
Split by an Electrolyser it gives **chlorine**, **hydrogen** and **caustic soda**. Chlorine let loose sinks into a low
green cloud that hurts whoever breathes it and kills the plants under it; mixed with water and an iron nugget it makes
**ferric chloride**, which etches Power Grid's circuit boards. Hydrogen pumped into a Steel Furnace burns hotter the
faster it comes, up to Blazing, and let loose it just hisses away.

**The Electrolyser.** A Power Grid device that sits on the side of a basin or a vat, a black Bakelite head with two
**Carbon Electrodes** (coke and pitch, pressed and baked) reaching into it from its + and - terminals, so you can see what
is fitted. Wire its + and - across a source: nothing flows until
about 4 V, then the current, and how fast it splits, climb steeply, so a generator straight across one cooks it. Step
the voltage down with a transformer, or wire several in series. The anode burns away by the power through it, the
cathode a tenth as fast. On a basin, the gases it makes escape: a basin holds no gas, and gas piped into one rises off
into the air. A **vat** is a stack of tanks, one to three wide and up to five high, on a whole layer of andesite
scaffolding: it holds up to four fluids at once in layers, heaviest at the bottom and gases at the top, keeps its gases
for its pipes, settles and ferments many batches at once, and sends what it makes as items out of an outlet under
its cone, piped to every inventory beside or under its scaffolding; a funnel on the scaffolding, facing out, pulls them
out too. Standing, it looks like a brewery's conical fermenter, all in its tanks' own metal: the scaffolding
becomes a cone on braced legs, each side of its bottom layer has a manway door unless something is fitted there, and
its windows shut, so goggles show what it holds.

**Aluminium.** **Bauxite** is dug from just under the ground of jungles and savannas. Heated with caustic soda in a basin it dissolves into **bauxite
liquor** and leaves **red mud**, which fires into red mud bricks. Left to stand cool, in a basin or a vat, the liquor
settles out **aluminium hydroxide** and gives back some caustic soda; fired at Searing, the hydroxide becomes
**alumina**, which an Electrolyser splits into **molten aluminium** for the crucible and sand molds. Aluminium makes
every kind of shaft, cog, gearbox, clutch, gearshift and chain drive, on **Aluminium Casing**, and the **Heat Sink**:
bolted onto a Power Grid device it draws the heat out, so the device takes more power before it overheats, and a fan
through its fins makes it shed far more. Aluminium supports run hot too (see Friction heat below).

**The Steel Furnace.** Steel casing used on a Furnace cases it in steel; it keeps what it held, but its solid fuel
pops out. A Steel Furnace fires what a Furnace fires and heats a boiler or basin on top the same way, but it burns
only fuel pumped up into it from underneath (wood spirit, ethanol, coal tar, light oil, acetone, creosote, hydrogen or ethylene): no solid fuel, no
heat from below, no bellows. Lit, it burns the fuel as it comes, hotter the faster it comes, so the pump's speed sets
its heat (a pump moves 1 mB a tick for every 2 RPM), up to each fuel's own ceiling: wood spirit Hot, ethanol, coal
tar, light oil, acetone and creosote Searing, hydrogen and ethylene Blazing. Fuel that comes faster than burns at the ceiling is lost up the chimney in
black smoke, and a second after the fuel stops the fire goes out. Oxygen piped in with the fuel, a mB for every 2 of
fuel, makes it burn twice as hot with a ceiling a level higher; hot blast, 4 mB for every mB of fuel, lifts the
ceiling a level without the extra heat (the two don't add up). Fuel pumped into it unlit escapes out of the front:
liquids pour out as puddles to clean up, gases vent. It works fluids too, piped or poured in at its front, sides or
top: ethanol run over alumina in its chamber at Hot becomes ethylene (an alumina lasts 16 buckets), and at Searing it
cracks ethylene dichloride into vinyl chloride and hydrogen chloride.

**The Spark Plug.** A copper core in Bakelite in an iron shell, screwed into the side or back of a Furnace or Steel
Furnace (never its front). On a Power Grid circuit it sparks at about 1,000 V (from 900 V, holding down to 800),
drawing about 10 mA, and lights the furnace whenever there is fuel in it to catch. It sparks the whole time it is
powered, so a switch or relay decides when, and it never wears out.

**Plastics.** Sugar left in water in a basin or vat ferments into **wash**, which the still distils into **ethanol**. The Steel Furnace turns ethanol into
**ethylene**, and the **Pressurizer**, a steel machine on a shaft, sets ethylene into **Polyethylene Pellets** at 512 RPM
over Warm heat or hotter. A press over a heated basin makes two pellets into a **Polyethylene Bushing**, which
aluminium brackets and casings need. Power Grid's integrated circuit takes pellets too. In a vat, chlorine and
ethylene stirred over a little ferric chloride make **ethylene dichloride**; the Steel Furnace cracks it into **vinyl
chloride**, giving off hydrogen chloride; and the Pressurizer squeezes vinyl chloride into **PVC Resin** at 256 RPM, heat
or no heat. A press makes resin into **PVC Sheets**, and three sheets make eight **PVC Pipes**. Let loose, ethylene
ripens the crops it drifts over a stage, and vinyl chloride makes whoever breathes it dizzy.

**The Pressurizer.** Its shaft is pressure: each job needs a speed (128 RPM for steam, 256 for PVC resin, 512 for
polyethylene) and goes faster above it, and it takes 32 su for every RPM. It is two blocks: a body with a pressure
dial on its front, whose needle reads the speed against its top speed and goes into the red past it, and its shaft
going in at either side, under a square pressure vessel narrower than a block. Pipes go on any of the vessel's four
sides, which puts out a nozzle to meet each one, and funnels there or an empty hand take what it makes. Over Hot heat at 128 RPM it turns water into **pressurised steam**,
20 mB a tick and more the faster it turns. Piped into a boiler of steel tanks, the steam drives its engines with no fire
under it: every 10 mB a tick is a level of heat and water both. The steel one stops at 512 RPM; the **Titanium
Pressurizer** (the same recipe in titanium, round the same steel tank) takes up to 2,048, up to four times as fast, but
like any titanium machine it heats as it turns, so past about 128 RPM it wants a Water Cooler, and its vessel takes
on the temper colours of its heat.

**PVC pipes.** Thin white pipes that lie flat on the faces of blocks, like red alloy wire, turning inside and outside
corners and joining side by side; a wrench cuts a joint. Where one meets a pump, tank or pipe it rises to meet it. They
run on Create's own pumps and network, a pump reaches twice as far through them (32 blocks), and they never weather,
but they hold only cold fluids: anything warmer makes them sag and burst.

**Vat mixing.** A Mechanical Mixer used on the side of a vat goes on as a plate of the vat's own tank with a cog on
its face, as though put inside, and like Create's mixer it turns by that cog, from the cogs beside it, not by a shaft. A mixer only fits a vat of its own material: copper, iron, steel and aluminium mixers each fit
vats of their own metal, Create's own works only over basins, and no mixer fits a brass vat. Sneaking puts down an
ordinary mixer instead. Turning, it stirs four batches at a time of wet, unheated mixing, Create's
and this mod's, and nothing settles or ferments in the vat meanwhile. Hydrogen chloride stirred into water makes
**hydrochloric acid**; an Electrolyser splits hydrogen chloride back into chlorine and hydrogen instead.

**Hydrochloric acid.** Poured from a bucket or an open pipe onto rusted iron or oxidized copper blocks, it strips them
back to bare metal and then soaks away; a Spout of it cleans a weathered part, bracket, pipe, pump or tank on a depot or belt, 100
mB each. Hydrogen chloride let loose is a pale mist that rusts the iron and copper it drifts over by a stage.

**Friction heat.** Aluminium supports (an aluminium bracket, casing, gearbox, clutch, gearshift, chain drive or
machine) warm up as they turn, the faster the hotter, and cool off on their own. Only what holds the part heats, so an
aluminium shaft in a steel bracket stays cool, and only titanium heats besides (see Titanium below). Goggles show how hot one is. Left
alone, aluminium runs whole up to about 256 RPM; faster, it glows and smokes from 520 °C, drips from 620 and melts at
660, about a minute from cold at 512 RPM. The aluminium runs down and sets as rough aluminium: a bracket melts off the
part it held and a casing off the part inside, which stay only if something else holds them, and a gearbox or machine
melts whole. A **Heat Sink** bolted on, base against it, carries it to about 384 RPM, and so does an encased fan
blowing straight onto it; a fan of 128 RPM or more blowing through the sink's fins carries it to aluminium's top speed
of 512. The server config's `frictionHeat` turns it off.

**Water cooling.** A **Water Cooler**, a heat sink with a copper water jacket (a heat sink, two fluid pipes and two
copper sheets), bolts on like a heat sink, onto an aluminium or titanium support or a Power Grid device, and cools faster
than anything else. Pipe water through it, in at any face but its base: it takes heat in step with how hot what it
cools is, using water only as it cools, and gives the water back as **warm water**, which has to be pumped away or it
stops. A **Radiator** (six aluminium sheets round three fluid pipes make two) chills any water into **cold water**,
slowly on its own and much faster with an encased fan blowing through it. Radiators side by side facing the same way
join into a panel that shares what it holds; pipes join it on its front or back, and a fan under each column cools that
whole column. Cold water takes heat twice as fast as water, and also comes from any snowy biome or anywhere else
cold enough to snow, by bucket, pump or hose pulley. Poured out, warm or cold water is plain water.

**Coolant.** Ethylene dichloride and caustic soda mixed over heat make **ethylene glycol** and salt water, and glycol
mixed with water makes bright green **Coolant**. In a water cooler it takes heat three times as fast as water and comes
out as **hot coolant**, which a radiator cools back. It never wears out, so it is worth keeping it going round a loop
of water coolers and radiators, where water is free to run through once and pour away.

**Titanium.** The top tier, in every part, as a casing and in every machine: it turns up to **2,048 RPM** under any
load, with no drag, and never weathers, but its supports make friction heat twice as fast as aluminium's, so
they need twice the cooling: left alone they hold about 128 RPM. A heat sink melts past 660 °C, so it helps titanium
only to about 225 RPM even with a fan; a Water Cooler holds it to about 700 RPM on water, 1,300 on cold water and 1,900
on coolant, and two coolers of coolant carry it to 2,048. Past **1,000 °C** it burns: it flares white for three
seconds, setting fire to anything that burns across the gap beside it, and crumbles into white **titanium dioxide**
powder (good for rutile again, or white dye). Heat leaves its colours on it, as on the real metal: past 400 °C what
holds a part turns **gold**, past 550 **purple** and past 700 **blue**, and keeps the deepest it reached; hydrochloric
acid strips it back to plain. **Titanium Plating** (four sheets make four) takes the same colours in a Furnace: gold at
Hot, purple at Searing, blue at Blazing. So does a **Block of Titanium**, in a Furnace or set beside heat (a fire, a
heater, a burner, lava or molten metal on any side): it turns **Gold-Tinted**, **Purple-Tinted** and **Blue-Tinted**
a stage at a time, as deep as the hottest thing touching it, and keeps it until acid strips it.

**Making titanium.** Titanium has to be mined: **ilmenite**, from seams low in Esoterra: Depths' Basalt Galleries
(y -689 and down; deep in the deepslate in a world without them), crushes into **black sand**, and Power Grid's
electromagnet pulls the iron out of it, leaving **rutile**. Salt water in a heated basin with nothing working it boils
down to **salt**; melted in a crucible, an Electrolyser splits it into **molten sodium** and
chlorine (sodium meeting water goes off with a bang and a burst of fire). Rutile and coal coke pressed with pitch make
**Rutile Briquettes**, and chlorine run over one in a Steel Furnace at Blazing gives **titanium tetrachloride**, which
fumes into white smoke and acid mist if it escapes. Stirred with molten sodium in a steel vat it leaves **titanium
sponge** and salt. The **Arc Furnace** melts it into **titanium ingots**. It's a Power Grid multiblock three blocks
across and four tall, formed from ordinary blocks when the last goes in: a plate steel deck, girder posts and
gantry, copper casing round where the vessel goes and a Power Grid transformer core at the gantry's back corner.
Formed, it is a vessel on rockers under a gantry of Create's girders, with three Carbon Electrodes hanging from copper
arms. Its arc is a quarter-ohm load, 20 V for 1.6 kW, melting only from 400 W. Water piped into its jacket keeps it
from overheating, and once it has made 16 it tips and pours them onto a depot, belt or chest under its spout.

**New colours.** Sixteen dye colours join vanilla's sixteen. The coal tar colours, from the dye works: **plum**,
**indigo**, **malachite green** and **maroon**, with **lilac**, **periwinkle** and **mint** mixed from the first three
and white dye as vanilla mixes pink, and **orchid** from plum and pink, as vanilla mixes magenta. And since 0.58.0 the
earth and copper colours: **ochre** milled from bog iron and **sienna** fired from it, **teal** grown on copper in
vinegar, and **forest green** mixed from naphthol, each with a pale shade from white dye: **tan**, **coral**, **aqua**
and **sage**. Each comes in everything vanilla dyes (wool, carpet, concrete and its powder, terracotta and glazed
terracotta, stained glass and panes, candles, beds, banners and their patterns from the loom, shulker boxes, sheep,
wolves' and cats' collars, llamas' carpets, leather armour, firework stars and sign text) and in Create's dyed blocks
(seats, sails, valve handles, toolboxes, postboxes, table cloths and nixie tubes), and sits in vanilla's creative tabs
beside the vanilla colour it is nearest, not in this mod's tab. Each glazed terracotta is drawn after a Victorian
encaustic tile, and four of them placed facing round, as vanilla's are, join into a bigger figure. Sheep never spawn
in the new colours, but take them from dye.

**Villages.** Villages are abandoned: no villagers, zombie villagers or iron golems, and no progression loot in their
chests. They generate as ruins, with mossy stone, broken windows, burnt-out torches, cold campfires, cobwebs and weedy
fields; with Immersive Weathering, some houses have burned down to charred shells. Their timber has **rotted**, more
the older the ruin and the more rain reached it: rotted logs, planks, stairs, slabs, fences, gates, and doors and
trapdoors with boards missing, in every overworld wood. Shipwrecks, abandoned mineshafts and strongholds have rotted
too: most of a wreck's timber, a good part of a mineshaft's, some of a stronghold's. Rotted wood breaks in a moment and leaves a stick now and then
(itself with Silk Touch), mushrooms grow on it in any light, and a rotted floor can give way if you jump or drop onto
it. After dark, the zombies that spawn in a ruin are zombie villagers, one at a time, until it has three about; past
that they are plain zombies until one of the three is gone. Villagers cannot breed; the only way to get one is to cure
a zombie villager.

**Walkways and decor.** Steel **catwalks** (bar grating in the top of the block, flush with a floor beside it, banded where
they end), **catwalk stairs** railed on their open sides, **railings** that go on the edge you aim at, and **caged
ladders** whose cage starts two blocks up, above your head, all rusting a little where they get wet. **Creosote timber**, dark and oily
like railway sleepers (logs, planks, stairs, slabs, fences, gates and **posts** that join into crossarms and hold
lanterns), weeps a little in hot sun. **Argon tubes** glow violet on a Power Grid circuit at 800 V and join end to
end; a Chimney Spider Spine from Esoterra: Depths (0.36.6 or later, with this mod's 0.94.1 or later), used on a tube, lights its whole line in its
spider's colour: magenta, violet, lime or light blue. A Spout soaks bare timber in creosote from the glass lab's still (250 mB a stripped log, 100 a plank) into
creosote timber; argon tubes are creative only until argon can be made.

**Chests, crafting tables and barrels in every wood.** Spruce, birch, jungle, acacia, dark oak, mangrove, cherry,
bamboo, crimson and warped each have their own **chest**, **trapped chest** and **crafting table**, vanilla's being the
oak ones, and every wood but spruce, whose is vanilla's, its own **barrel**. Eight of a wood's planks make its chest,
four its table, six with two of its slabs its barrel, and its chest with a tripwire hook its trapped chest; planks of
vanilla's wood, of two woods or of another mod make vanilla's. Each wood has a look of its own, drawn as it would be
built where it grows: a spruce sea chest strapped in iron, birch trimmed in its bark, vine-grown jungle, acacia with
grey bark posts and copper, dark oak with silver, mangrove laid clinker with rope, a cute cherry chest with a gold
heart lock and fallen blossoms, woven bamboo, gold-bound crimson and warped in blackstone with glowing studs, each
table hung with its wood's own tools. They
sound and show on maps as their planks do, and work as vanilla's do: chests join into a double chest only with their
own wood, hoppers, funnels and Create's contraptions use them, trapped ones give a signal while open, a donkey, mule or
llama wears a chest, cats sit on them, a barrel is a fisherman's workplace, and crimson and warped ones never burn.
Anything made with a chest, a crafting table or a barrel (a hopper, chest minecart, shulker box, chest boats, Create's
blueprint, mechanical crafter and postboxes) takes any wood's. They sit in vanilla's creative tabs beside vanilla's.

**The rocket and the moon.** A rocket is built of sections three blocks across, each placed and broken whole and
stacked square on the one under it: a **Launch Pad** (formed from steel casing round andesite bars), a **Rocket
Engine** standing on its fins, **Rocket Kerosene Tanks** and **Rocket Oxygen Tanks** (liquid oxygen is liquefied from
the air column's oxygen, as liquid air is), a **Rocket Cargo Hold** that holds a double chest, and a **Rocket Nose**
with three seats in its cabin under a smooth titanium cone. Each section but the pad comes off a wall of Mechanical
Crafters seven wide, laid out as a side view of it: the decoupler three rows tall, the tanks and the hold five, the
engine seven and the nose nine. Pipes into the pad fill the tanks, the lowest first, and about two oxygen tanks burn
with each kerosene tank. **Rocket Hydrogen Tanks** take liquid hydrogen instead
(electrolysis hydrogen squeezed, then liquefied with liquid nitrogen to chill it): light for its push but bulky, and
it boils off while it waits, 4 mB a second a tank. A **Rocket Decoupler** between one stage's tanks and the next
stage's engine splits the rocket into stages: the bottom one burns first and, run dry, drops away for good as the next
engine lights, so a taller rocket carries more. Use the rocket to climb aboard, then use it from your seat (or power
the pad) to start the count: ten seconds on screen, the engine lit at three, lift-off at zero, with smoke rolling out
of the pad's vents and the bell glowing hotter as it climbs. Seen from behind (F5), the view swings round the rocket's
middle, far enough out to take in all of it, and comes in as each stage drops away. Goggles on any part say whether it
can make the trip, stage by stage, and what's stopping it. It weighs each section and what it holds, gives the engine
1,500 kN of thrust and works out what the fuel aboard is worth against the 4,500 m/s the moon takes (1,200 home): an
engine, two kerosene tanks, three oxygen tanks, a hold and the nose go there and back. It climbs until the sky goes
black and crosses over, and the first player aboard flies it down over the same spot, opening and closing the throttle
with the forward and back keys by the instruments on screen. Coming in faster than 3 m/s crumples the engine's legs,
grounding it until four Titanium Sheets mend them, and faster than 6 hurts the crew; with nobody aboard it lands
itself. Landed, it turns back into blocks with what is left of its fuel in its tanks. Launch from stone, concrete or
steel: the exhaust scorches grass and sets wood alight. The **moon** is a world of its own, reached only by rocket:
bright anorthosite highlands and dark basalt plains, craters with ice in the oldest floors, footprints in the dust,
and Earth hanging in a black sky through its phases. Things fall at a sixth of Earth's gravity and you jump three
times as high. There's no air, so wear Create's diving helmet and a backtank, which a Spout fills from a bucket of
oxygen or air (900 seconds of breath); nothing burns but a Steel Furnace fed oxygen, and water boils away. Armalcolite
at the hearts of its ilmenite beds crushes straight to rutile, and its regolith fired Blazing gives off helium-3,
which a **Fusion Heater** under a boiler burns for as much heat as two superheated blaze burners. Going home is the
same again, on fuel brought out.

**The moon's meteorites.** About a third of the middling craters and half of the big ones still hold the **Iron Meteorite**
that dug them: slabs of torn metal up to 7 blocks tall, at the foot of the peak if there is one, in a patch of dark
**Impact Glass** that shows from the rim, with loose pieces all round. The lump takes an iron pickaxe and breaks into
**Meteoritic Iron**, up to four pieces a block, each an ingot's worth of iron melted; the loose pieces come up by hand and
can be set back down. Four pieces stirred in a vat with 100 mB of carbon monoxide give 33 iron nuggets, 25 mB of nickel
carbonyl and a **Meteorite Residue**. Fired Hot, that gives off 25 mB of **osmium tetroxide** and leaves **iridium oxide**,
and 100 mB of hydrogen in a Steel Furnace at Hot turns the one to **osmium powder** and the other to **iridium sponge**.
Neither metal comes from anywhere else. Pipe the Furnace's gas off: let loose, even one residue's worth of osmium tetroxide
blinds whoever stands within a couple of blocks for eight seconds and poisons them a little, and more spreads further.

**The off-roader.** A lifted four-by-four of the mod's own on tyres two blocks tall, built where it stands: set a
**Chassis** down on open ground, then click on four **Wheels**, a **Gasoline Engine** (the block itself, before the body covers it; its V6
sits down in a well in the hood with its pistons pumping in sight and its top at the hood's, so the view ahead stays clear; a diesel won't fit), a **Body**
and up to four of Create's seats; a wrench takes them off again. The body is a rover as Create would build one, in
brass casing under a striped awning: dye paints the awning, or a banner laid over it puts its own pattern
there. It runs on gasoline or naphtha, poured in by the bucket. A chest of any wood clicked onto it goes down in the
trunk behind the back seats, and a second of the same wood makes a double: 27 stacks or 54. Click it to open it, or
sneak and click anywhere on the car. The front left seat drives: the
movement keys drive and steer, jump is the handbrake, and five gears change themselves. It's simulated as a real car
is: 2,400 kg on four springs with 40 cm of travel that bounce it two or three times after a jump, tyres that grip and
slide, a 700 Nm V6 through a torque converter and four-wheel drive. It rolls up blocky hills a wheel at a time,
leans and can tip, slides on ice, and stalls in deep water; 0 to 60 km/h takes 2.8 seconds, and it tops out at about
160. It's bottom heavy: left on its side or its roof, it rolls back onto its wheels. A hard crash hurts its riders and
a mob it hits, but never breaks the car. Its tyres are rubber from jungle trees: a **Tree Tap** on a living jungle
trunk drips latex into a basin below, vinegar sets it into raw rubber, and sulfur and heat cure it. No jungle? Make it:
ethanol run over a **Zinc Catalyst** in a Hot Steel Furnace comes off as butadiene, a Pressurizer squeezes that with a
touch of molten sodium into **Polybutadiene**, and sulfur and heat cure it into the same rubber. Cracking naphtha gives
off a little butadiene too.

**Applied Energistics.** Network storage, for a base that has outgrown its chests, waits for the rocket. With
[Applied Energistics 2](https://modrinth.com/mod/ae2) 15.4 installed (it's optional, and needs
[GuideME](https://modrinth.com/mod/guideme) beside it), none of its meteorites fall on Earth. Three in ten of the moon's big
craters hold a **sky stone meteorite** instead of an iron one: a black boulder, split in two as it struck, with certus quartz
growing in the hollow and in the middle the Mysterious Cube, which breaks into three **photomasks**, the patterns its processors
are printed from. Its Meteorite Compass finds them up there and only spins on Earth, and its villager no longer sells what's in
them. One trip is enough, as the crystal is grown at home from then on the way real quartz is. Two nether quartz dissolved in
250 mB of hot caustic soda make **water glass**, and that run over a certus crystal in a Steel Furnace at Hot lays two more down
on it and gives 200 mB of the caustic soda back; a seed lasts eight batches. Budding quartz, its own way, still works.

Each of its three **processors** is cut from a semiconductor of its own, worked as the real one is. *Logic* is silicon: an Etched
Wafer's transistors are joined to nothing yet, so it is coated in aluminium, and photoresist, the photomask and caustic soda leave
wires between them. *Calculation* is **gallium arsenide**, which electrons cross six times as fast: gallium and arsenic melt together
in a Crystal Puller at Searing, under molten boron oxide that keeps the arsenic in, and as hardly anything etches gold, its gates go
on over the resist and acetone floats the rest off. *Engineering* is **silicon carbide**, which stands heat and voltage that kill
silicon: it grows Blazing out of silicon and a little chromium, in a Carbon Crucible it eats for its carbon; only diamond or boron
carbide polishes it, and it takes a Fluorine Cylinder to etch it. A saw cuts sixteen wafers from a boule and four dies from a wafer, and
a die with gold wire, certus quartz to keep time and a Bakelite case pressed shut is a processor. A Deployer holds the photomask
over each wafer and keeps it, and held over a plain Photomask it prints another, so one set from the moon does for good.

It runs on **Power Grid**. This mod's own **Energy Acceptor** has two posts on top for its wires, either way round, and joins a
network on every other side. It draws what the network uses, up to 1,000 W, turns each watt into 5 AE a tick, and shows all of
it to goggles. Its two capacitors hold 4,000 AE, enough to put a double chest of full stacks away at once, and no more: there are
no energy cells, so what carries a network through the night is a battery on the wires. A Spatial IO Port, which wanted a wall of
them, saves up the price of a room by itself, in a few seconds for a small one and two or three minutes for the biggest.

Its other parts are made as the real ones are, too. **Quartz glass** wants a crystal fired Blazing, or a Certus Quartz Block in the
Arc Furnace for four, and a Coil Winder draws it into **fibre**, twice as much with a little germanium oxide in its core. Machines
are steel, aluminium, copper coils and diodes. The elements come in at the top. A 16k cell takes germanium, antimony and
tellurium, a 64k ruthenium and a 256k hafnium, each what took real storage that far; a wireless receiver a wafer of gallium
arsenide, and a wireless terminal a lithium cell; a quantum bridge, which joins a base to the moon, titanium, niobium-titanium wire
and ytterbium; and the three sizes of spatial storage platinum and iridium, krypton, then caesium, which are what the metre and
the second have been measured by.

Its cables, paint balls and glowing paint balls come in the sixteen new colours as well, thirty-two in all, and no two join. Its
Color Applicator paints cable, wool, glass, carpet and the rest into the new colours and out of them. What this mod adds joins in,
too. The Matter Cannon fires thallium, hafnium and rare earth nuggets as well as its own list, each as hard as its atoms are
heavy. A P2P Tunnel touched with a pipe carries fluids, with a funnel or a chute items, and with a Device Connector or an Energy
Acceptor energy. Nothing burns on the moon, so a Vibration Chamber's fuel stays unburnt there.

Its guide book is gone, and Ponder does its work: twenty-seven scenes, from the meteorite to a bridge between worlds, with a page
of their own in Ponder's index, Storage Networks. The quest book has a chapter for it, thirty-one quests. Gone with the guide are
its Inscriber and presses, its energy cells and the generator that made power from nothing, its fluid cells (its buses and
tunnels still carry fluids) and its sky stone tank.

**Enchanting and XP** are left vanilla for now, while they are redesigned together.

**Ponder.** Every new interaction has a Ponder scene (hold W over the item): knapping flint, furnace basics, heating from below,
fanning fires with bellows, bloom iron and anvils, blister steel, furnace-heated steam boilers and basins,
supports, speed controllers as supports, brackets, casings in every material, wood as a fuse, kinetic materials, steel parts, wooden parts in
every wood, gearbox materials, clutch and gearshift materials, chain drive materials, machine materials, drill bits, saw blades, the crucible, drawing off tar and wood spirit, the glass lab still and bench, the steel column, reflux and the inline condenser, oil pockets, the diesel engine, the gasoline engine, cracking and reforming naphtha,
pressing Bakelite, the heat sink, the Electrolyser on a basin and on a vat, lighting a furnace with a Spark Plug, the
Steel Furnace, mixing in a vat, the Pressurizer, steam engines in every boiler metal, friction heat in aluminium, cooling with water and coolant, titanium's
heat, colours and burning, the Arc Furnace, flying to the moon, rockets in stages, landing a rocket, boiling with helium-3, building an off-roader, tapping jungle trees, making rubber from ethanol, heaters by their wire, sintering tungsten, and keeping a lithium battery cool. Every metal's machines and every wood's movers also get Create's
own scenes for them. Each scene is a small build on a floor that fits it (mud bricks by the Furnace, dark oak in the
lab, concrete in the plant, grass in the field), with a few props at its back and pipes in the metal that suits what
they carry. Any scene can be paused, with the button beside Replay or the forward key (W), and a scene
opened by holding W starts playing. The rocket's scenes show the very flame and smoke a launch makes, and fire,
campfires, lava and water move in every scene with Embeddium or Oculus too (0.89.0).

**JEI.** A Furnace tab lists everything a furnace fires with the heat and time it needs, a Furnace Heat tab shows
which fuels and which blocks underneath give each heat level, a Striking Blooms tab shows the anvil recipe, a Knapping tab flint struck on stone, and
Melting and Alloying tabs show what a crucible melts and makes. Settling and Electrolysis tabs show what settles out
and what an Electrolyser splits, with the charge each takes and its time at a given current. Distilling, Fermenting, Steel
Furnace, Steel Furnace Fuel, Diesel Engine, Gasoline Engine, Vat Mixing and Pressurizing tabs show what a still splits into which cuts (and how many sections a steel column needs for them), what ferments, what the Steel Furnace works and how
many mB a tick of each fuel give each heat, what the diesel and gasoline engines run on and how strongly, what stirs together in a vat, and what the Pressurizer squeezes at what
speed and heat. Boiling and Arc Furnace tabs show what a heated basin boils down and what the Arc Furnace melts,
with the energy it takes, a Casting tab every molten metal poured into a sand mold, a Cooling Hot Cuts tab what a steel condenser cools at what rate, and a Sintering tab what the Sintering Clamp sinters, with the energy and the least power each bar takes. Every one of these tabs is laid out like Create's basin pages, with the machine drawn at
work in the middle, over a campfire, lava or a blaze burner when it needs heat, and a bar giving the heat, time, speed,
charge or energy, with a slot on its end cycling through what heats it that hot. Every metal's machines join Create's tabs for their machine. Information pages explain the Water
Cooler, the Radiator and warm water, cold water, coolant, hot coolant and liquid oxygen. Vanilla's furnace, smoker, blast furnace and fuel tabs are hidden while they are
cold, and so are the three furnaces themselves. Raw iron, copper, gold and zinc, their blocks and Create's crushed
ores, all gone from the game, are left out too (and out of the creative tabs), with every recipe that makes one.

**Quest book.** With FTB Quests installed, the mod puts its own quest book in `config/ftbquests/quests` the first
time it starts, unless a book is already there: 440 quests in 18 chapters, each about one thing (the Hearth, Steel,
Electricity, Oil and Air, Acids, the Moon and so on), from the first fire to the moon, each mechanic in the chapter
where it first matters (the Bellows and supports in the Hearth, the goggles and pipes with the first press, friction
heat with aluminium), and each chapter one connected chain, every quest in it reached from another in it. Each quest names a goal, an item in hand or a block seen working,
and explains why it matters and the rule behind it in a line or two, pointing to Ponder for the rest; many tie in the
real thing behind them, when it happened and what surprised people at the time. It never gives a layout or a recipe,
so how each step is built is yours
to work out. Quests give no rewards, and every quest shows from the start, locked until the quests it truly needs are
done (an ingredient, the machine, the heat it takes or what makes it work), with a word on why where the recipes don't
show it. A later version of the mod updates the book only while nobody has changed it
(it keeps a note of what it wrote in `esoterra_core_book.txt` there); a changed book, or one a modpack brought, is left
alone. Delete the folder to get the mod's book back; quest progress is kept.

**Structural formulas.** Every compound's tooltip draws its structural formula, its atoms colour coded by element
(carbon grey, hydrogen white, oxygen red, chlorine green, sodium violet, and so on) and the formula written out
underneath: this mod's chemicals and their buckets, Create's limestone, and Minecraft's water, ice, snow, sugar,
quartz, clay, calcite, dripstone and bone meal. Polymers show their repeat unit, salts their ions, sugars their rings.
A resource pack can change them or add more under `assets/<namespace>/formulas`.

**Every element.** Holding any pure form of an element (anything in its tag `esoterra_core:elements/<name>`) earns its
hidden advancement, and the quest book's last chapter, the Periodic Table, ticks its square off. All 118 can be
reached, the last twenty only an atom at a time from a cyclotron. Holding every one earns **Every Element**, the book's
last quest, and the credits roll. Gases are held as glass ampoules a Pressurizer seals round a millibucket of
hydrogen, helium-3, nitrogen, oxygen, neon, chlorine, argon, krypton or xenon, and fluorine, which would eat the glass,
in a nickel cylinder. Rubidium and caesium, which catch fire in air, are sealed in glass ampoules too, 10 mB of the
molten metal in each.

**The accelerator.** Astatine, francium and mendelevium to oganesson are made in a **Cyclotron**, five multiblocks
that each form when their last block goes in and turn back into their blocks when one is broken. Its **Magnet**,
eight-sided, seven across and four tall, is 95 blocks of plate steel (weathered or waxed as well) round sixteen magnet coils and a Dee
Chamber, its coils and chamber open to view between its plates and red lamps on its top that light with its
viewports while the beam runs. Against each side lies an **RF Cavity**, thirteen copper casings with an RF Amplifier at its foot; on top
stands the **Ion Injector**, an Ion Source on a magnet coil; on each back port a **Turbomolecular Pump** turns at 256
RPM or faster (none is needed on the moon); and out of its front a **beamline** of Beam Pipes, red Quadrupole Magnets
at least every four blocks and blue Bending Magnets at its corners, level and up to 64 blocks long, takes the beam to
a **Target Station**, a Target Chamber between lead and two magnet coils on steel casings. Each part takes Power Grid
wire on its own: each RF cavity 1 kW for a light beam (helium to oxygen) and 3 kW for a heavy one (calcium to zinc),
and copper coils 6 kW through the magnet's two terminals, drawn as a power supply draws it. Copper coils bend only
light beams, and warm as they run: water, cold water or coolant piped through the magnet comes back warm, and left hot
they stop at 120 °C until they cool. **Superconducting coils** of niobium-titanium wire bend any beam and draw
nothing, but only cold, in liquid helium (squeezed and let through the Expansion Valve chilled by liquid hydrogen):
the cryostat boils a millibucket every five seconds and gives the helium back to be pumped away. The ion injector
burns any pure form of the beam's element, a nugget's worth or a millibucket of gas making two minutes of beam. The
target is a titanium **Target Wheel** coated on a Deployer with gold, lead, bismuth or one of the pile's actinides,
worn bare in about six hours of beam. Beam and target add up (helium's 2 protons and bismuth's 83 make astatine's 85),
an atom every one to sixty minutes of beam as the real odds were long, coming steadily as the goggles or a Display
Link show, each caught in an empty **Atom Trap** and pushed out of the station's front into a chest, funnel or belt.
While the beam runs the station gives off a strong radiation and the magnet's viewports, the injector's and the
station's windows glow in the beam's colour. An Atom Trap is a sealed glass cell
between two samarium-cobalt discs, with gold-plated ring electrodes round it and an etched die under it; it stands or
hangs like a lantern, a filled one glowing faintly with its atom tracing loops in its element's colour, in the hand
too, and broken it drops as it was.

**Bohr models.** An element on its own (a metal's ingots, nuggets, sheets, wires, blocks and melt, diamond, silicon,
sulfur, red phosphorus, molten sodium, and gases such as hydrogen, oxygen and argon) draws its Bohr model in the same
place: its nucleus in the element's colour with the symbol on it, its shells as rings, and its electrons going round,
the outer shell's brightest, with its name and atomic number under it. Hydrogen, nitrogen, oxygen and the halogens
are drawn as the pairs they go about in, two atoms sharing electrons between them. What counts as each element is the
item and fluid tag `esoterra_core:elements/<name>`, which a pack can add to; the table behind it holds all 118.

**Looks.** Brass parts are clean polished clockwork with no red: smooth bevelled plates with one fine inset line,
plain bushings where shafts come out, a slender 3 px arbor with no collars, a hoop across the large cog's spokes, a
fine chain, and brackets as clock bridges. The Brass Mechanical Pump has a shallower impeller under a handwheel on a
stem. This mod's ingots, nuggets and sheets are drawn in Create's own style, and the Electrolyser is a black Bakelite
head with tinned clamps and a thin red or blue band on each terminal. Titanium is brighter and polished, and keeps its shine under its temper colours. Steel is a dark gunmetal now, the weight of Create's metal girder and industrial iron rather than a grey
between iron and aluminium, and titanium's gold, purple and blue tempers are faint washes over its own pale grey
instead of full colours. Red mud bricks are vanilla's own mud bricks under a red tint, so they keep vanilla's brick
pattern and any resource pack that retextures mud bricks carries straight over to them. The Heat Sink is a small
finned plate, twelve pixels across and half a block tall, where it used to fill its face. Heat sinks, Water Coolers
and Radiators are drawn from several textures each, so their fins, bolted ledges, water ports, louvres and tube ends
all read close up. The Arc Furnace is painted as Create paints its own: dark steel, copper water panels and Create's
girders.

All balance numbers are in the server config (`serverconfig/esoterra_core-server.toml` in each world); speed and load limits
and heat sources are block tags so packs can retune them.
