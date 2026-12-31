# Esoterra: Core

**A Create overhaul of Minecraft's progression, from the first fire to the moon.**

Esoterra: Core rebuilds vanilla's progression for Forge 1.20.1 on top of Create. You start with flint knapped on
stone and a fire rubbed from sticks, dig real ore bodies out of the rock they formed in, and work your way through
bronze, bloom iron and steel, chemistry and electricity, to titanium, a gasoline off-roader and a rocket that flies to
the moon. Every machine has a Ponder scene, JEI shows every recipe with the heat it needs, and with FTB Quests a
440-quest book walks the whole road, toward one goal: every element on the periodic table.

| | |
|---|---|
| Minecraft | 1.20.1 |
| Loader | Forge 47.1.3 or later (built on 47.4.6) |
| Required | [Create](https://modrinth.com/mod/create) 6.0.7 or a later 6.0.x (Ponder comes with it), [Create: Power Grid](https://modrinth.com/mod/power-grid) 0.6.2 or later, [Architectury API](https://modrinth.com/mod/architectury-api) (Power Grid needs it) |
| Optional | [JEI](https://modrinth.com/mod/jei), [Jade](https://modrinth.com/mod/jade), [FTB Quests](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge), [Immersive Weathering](https://modrinth.com/mod/immersive-weathering), [Applied Energistics 2](https://modrinth.com/mod/ae2) 15.4 with [GuideME](https://modrinth.com/mod/guideme) |
| Sides | Client and server: both need it |
| License | MIT, see [License](#license) |

> Esoterra: Core is in active development. Recipes, numbers and world generation still change between versions, so
> back up your worlds before you update.

## Features

The full guide, with every block, rule and number, is in
[docs/FEATURES.md](https://github.com/tmeek-tech/Esoterra-Core/blob/main/docs/FEATURES.md).

### The first days

- **Flint tools.** Wooden and stone tools are gone, and fists won't break logs. Pick up flint lying in caves just
  under the ground or dig it out of gravel, strike it on stone to knap sharp flakes, and make a hatchet right in your
  inventory, then a pickaxe, shovel, hoe and a knife that stabs rather than sweeps. Flint sets down too, one or two
  little dark grey cubes to a block.
- **Fire from sticks.** A campfire is two sticks on two logs, and it goes down unlit. Rub a stick on it, or on a
  Furnace's fuel, until it catches. Lanterns go down unlit too, and the world makes them unlit: light one with a stick,
  flint and steel or a fire charge, and put it out with a shovel.
- **Bread from the mill.** Wheat goes through Create's Millstone into flour, and dough bakes on a campfire or in fan
  smoke.
- **Bronze before iron.** Tin and copper packed in clay fire into bronze, for tools that last three times as long as
  flint.

### Ores and metals

- **Real ores.** Vanilla's and Create's scattered ores are gone. In their place are real minerals in a few big ore
  bodies: banded hematite, magnetite lenses, bog iron in swamp mud, porphyry copper capped with malachite, steep gold
  quartz veins, cassiterite, galena and sphalerite, bauxite, rock salt, coal seams that fray out at their edges, lapis
  in marble and diamonds in kimberlite pipes. Each ore is drawn in every rock it turns up in. Cliffs and river banks
  cut some of them open, in patches that fade into the rock; nothing on flat ground gives a body away.
- **One ore, one mineral.** An ore gives the mineral it shows and nothing else, and each lies where the real one is dug:
  borax whitens the clay of dried-up desert lakes, and heavy sand bands the beaches.
- **Crystal pockets.** The eight minerals you'd never go mining for are a treasure hunt instead. Loose crystals on a hillside
  point uphill to a stained outcrop, a thread of quartz leads down from that, the rock starts to ring hollow, and the last
  block opens on a sealed cave of crystals nobody has seen. Each has one showpiece in it, and each showpiece rings a note:
  collect all eight and you have a scale.
- **Ores that hide.** Scheelite and powellite, tungsten's and molybdenum's, look exactly like plain stone until a UV Lamp
  shines on them. Down a dark cave the lamp turns up blue-white, yellow and blazing green in the walls, and calcite glows
  red, each as the real mineral does.
- **Iron the old way.** Iron ore won't smelt. Fire it into a bloom and hammer it on a stone anvil, pack it with coke
  into blister steel, and later run a Blast Furnace, built section by section with Hot Blast Stoves and a Bessemer
  Converter, for steel in bulk.
- **The Crucible.** A clay pot hung on a shaft melts metal and pours it. Ingots are cast in sand molds, and alloys are
  mixed in the melt.
- **Titanium.** The top tier, won from deep ilmenite through chlorine, molten sodium and an Arc Furnace. It turns at
  2,048 RPM and never weathers, but its supports run hot.

### Heat

- **One heat scale.** Everything that heats shares five levels: Cold, Warm, Hot, Searing and Blazing. Vanilla's
  furnaces go cold, and the Furnace takes their place: an open hearth with no menu, loaded by hand or hopper, heated
  by its fuel and by whatever burns under it. The hotter it runs, the faster it works.
- **The Beehive Oven.** Thirty-two Fire Bricks, fired from the clay under coal seams, round a hollow middle make a
  brick oven for Searing work: its brickwork warms slowly and holds its heat, sixteen pieces fire at once, coal cokes
  on its own gas, and its top heats a crucible, basin or boiler. A Furnace's own fire stops at Hot.
- **Bellows and boilers.** Bellows blow a furnace one heat level hotter, and a Furnace or Beehive Oven heats a Create
  steam boiler or basin standing on it.
- **Electric heat as hot as its wire.** Power Grid's heaters are wound of iron wire and stop at Hot. A nichrome heater
  holds Searing in plain air, and a tungsten heater reaches Blazing, but only with argon piped in: run dry, it burns out.
- **Fluids have a temperature.** Every pipe, pump and tank is rated for heat by its metal, so molten metal and hot
  chemicals need the right plumbing. A wrench puts a window in a brass, iron, steel, aluminium or nickel pipe, as it does in
  Create's copper one. Fluorine eats every pipe, pump and tank but nickel's.

### Kinetics

- **Supports.** Shafts and cogs no longer hang in the air: each needs a bracket, gearbox, casing or machine within
  reach.
- **Materials with limits.** Shafts, cogs, gearboxes, clutches, gearshifts and chain drives come in a ladder of
  materials, from every kind of wood through brass, andesite, copper, iron and steel to aluminium and titanium, each
  with its own top speed and strength. Steel runs to 512 RPM.
- **Machines in every metal.** Presses, mixers, millstones, fans, saws, drills, deployers and arms in copper, iron,
  steel, aluminium and titanium, with drill bits and saw blades fitted by tool tier.
- **Friction heat and cooling.** Aluminium and titanium supports heat up as they spin. Heat sinks, water coolers,
  radiators and coolant keep them whole.
- **Weathering.** Copper and iron weather within a day, block by block, into a natural mix of stages.

### Chemistry and electricity

- **The glass lab and the steel column.** Distil coal tar, wood spirit and crude oil in lab glassware on a campfire,
  then in a steel fractionating column for whole cuts at once.
- **Crude oil and fuels.** Sealed pockets of crude oil lie deep in the deepslate, and they refine into diesel,
  kerosene, gasoline and more.
- **Electrolysis.** An Electrolyser on a Power Grid circuit splits salt water, molten salt and alumina into chlorine,
  hydrogen, sodium and aluminium.
- **Circuits for real.** Create: Power Grid's boards take Bakelite you make yourself, and you can build sodium-sulfur
  and lead-acid batteries.
- **Lithium batteries, as real ones are made.** Cobalt oxide on aluminium, coke on copper, wound with a plastic film and
  soaked in an electrolyte you make from fluorine, phosphorus and ethylene: eight Power Grid batteries in a block. Charge
  one past full or set it by a fire and it runs away and burns.
- **Plastics and rubber.** Bakelite, polyethylene, white PVC pipes for long fluid runs, and rubber tapped from jungle
  trees or made from ethanol.
- **Sixteen new dye colours.** Plum, indigo, malachite green, maroon, ochre, sienna, teal and more, from the dye works
  and earth pigments, in everything vanilla dyes.

### Engines, vehicles and space

- **Engines.** A stationary diesel engine you crank to start, and a V6 gasoline engine started by redstone.
- **The off-roader.** A lifted four-by-four built where it stands from a chassis, four wheels, the gasoline engine and
  a body, driven with real physics.
- **The rocket and the moon.** Stack a rocket from sections, fill it with kerosene and liquid oxygen, and fly to the
  moon: low gravity, no air to breathe, helium-3 in the regolith for a fusion heater, and torn iron meteorites in the
  craters, the only place to find osmium and iridium.
- **Network storage, brought home from the moon.** With Applied Energistics 2 installed, its sky stone meteorites lie in
  the moon's craters and nowhere else. One trip brings back three photomasks and enough certus quartz to grow more at home,
  and its parts are made as the real ones are: processors printed on silicon, gallium arsenide and silicon carbide, cables
  of drawn quartz fibre in thirty-two colours, storage cells of germanium, ruthenium and hafnium. It runs on Power Grid's
  wires, and a Quantum Bridge then ties the moon to your base.

### The world

- **Abandoned villages.** Villages are ruins: rotted timber, fallen roofs and weedy fields, cold Furnaces and dark
  lanterns, with no villagers to trade with, no cats, and a few zombie villagers about to cure.
- **Rot and ruin.** Shipwrecks, mineshafts and strongholds rot as well.
- **Nether quartz** runs in long veins of crimsite through the netherrack.
- **Decor.** Chests, crafting tables and barrels in every wood, each with a look of its own, steel catwalks and caged
  ladders, creosote timber and glowing argon tubes.

### Learning it

- **Ponder** scenes for every new machine and rule: hold W over an item.
- **JEI** tabs for every new kind of recipe, with the heat and time each needs.
- **A quest book.** With FTB Quests installed, the mod puts its own book in `config/ftbquests/quests`: 440 quests in
  18 chapters, each saying what to make and why it works, never how to build it, and thirty-one more where Applied Energistics
  is installed.
- **Every element.** The book's last chapter is the periodic table: hold any pure form of an element and its square
  ticks itself off. Gases are sealed in glass ampoules by a Pressurizer. Elements no road reaches yet are faint squares,
  filled in version by version.
- **Engineer's Goggles** show what a placed block is doing, and **Jade** shows which flint tool a block wants.

## Installing

1. Install [Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html) for Minecraft 1.20.1
   (47.1.3 or later).
2. Put Esoterra: Core, Create, Create: Power Grid and Architectury API in your `mods` folder.
3. Add JEI, Jade, FTB Quests (with FTB Library and FTB Teams), Immersive Weathering and Applied Energistics 2 (with GuideME)
   if you want them.
4. Start a new world. Ores and villages are made as chunks generate, so ground made without the mod keeps vanilla's.

On a server, install the mod on the server and on every player's client.

## Configuration

Gameplay settings are per world, in `saves/<world>/serverconfig/esoterra_core-server.toml` (on a server,
`world/serverconfig`). Every option is explained in the file. Among them:

- kinetic limits, supports and friction heat
- how fast copper and iron weather, and whether rusted-through iron pipes leak
- the Furnace's speed, and whether vanilla's furnaces go cold
- ruined and empty villages, villager breeding and how many zombie villagers a ruin has
- pipe streams and liquids tinting the water they land in

## Compatibility

- **[Esoterra: Depths](https://github.com/tmeek-tech/Esoterra-Depths)** (Exploration Remix until its 0.36.6), its
  companion mod, extends the underground to y -784 and gives the overworld biomes of its own. Its deep layers hold the
  biggest ore bodies, its Upper Caves more tin lodes, tin and pegmatite follow its granite lands, this mod's flint lies
  on its badlands and shingle beaches, its Seep Beds fill with this mod's crude oil, and a Chimney Spider Spine from it
  lights an argon tube's whole line in its colour. From its 0.47.0 lithium, rubidium, caesium, uranium, chromium, nickel,
  cobalt, platinum, palladium, rhodium and ruthenium come from caves made of them, down in its deep layers.
- **Applied Energistics 2** 15.4: its meteorites are on the moon only, over a hundred of its recipes are changed, its processors
  are made through this mod's silicon line, and its networks take Power Grid's current. Ponder scenes replace its guide. Its
  Inscriber and presses, energy cells, fluid cells, sky stone tank and Crystal Resonance Generator are left out.
- **Immersive Weathering**: its iron weathers too, and some ruined houses have burned down to charred shells.
- **Better Combat**: the flint knife fights as a dagger.
- **Embeddium and Oculus**: Ponder's fire and fluids still move.
- Vanilla's and Create's ores are taken out whichever mod's world generation would place them.
- Enchanting and experience are left as vanilla's for now.

## Building from source

The `main` branch is the version last released, and `dev` holds what comes next. Needs JDK 17 (Gradle
fetches one if none is installed):

```
./gradlew build   # the jar is in build/libs/esoterra-core-1.20.1-<version>.jar
```

How to run the dev client and the GameTests, regenerate the textures and data, and find your way round the code is
in [docs/DEVELOPING.md](https://github.com/tmeek-tech/Esoterra-Core/blob/main/docs/DEVELOPING.md).

## License

Esoterra: Core's code and its own art are under the [MIT License](LICENSE.txt). A few textures start from other
people's work and keep their licences: some pipe, pump and tank textures are recoloured from
[Create](https://github.com/Creators-of-Create/Create) (MIT), the electric pumps and batteries from Create: Power Grid
(Apache-2.0), and a few blocks and the new colours' beds and shulker boxes from Minecraft's own textures, which
belong to Mojang. None of [Applied Energistics 2](https://github.com/AppliedEnergistics/Applied-Energistics-2)'s art or code
is in this mod: its cables and paint in the new colours are drawn here.

## Credits

- Designed by Taran, built with Claude Code.
- Built on [Create](https://modrinth.com/mod/create) by simibubi and the Create team, with Ponder, Flywheel and
  Registrate.
- [Create: Power Grid](https://modrinth.com/mod/power-grid) for the electricity everything late-game runs on.
- [JEI](https://modrinth.com/mod/jei), [Jade](https://modrinth.com/mod/jade),
  [FTB Quests](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge),
  [Immersive Weathering](https://modrinth.com/mod/immersive-weathering) and
  [Applied Energistics 2](https://modrinth.com/mod/ae2), which it works with.
