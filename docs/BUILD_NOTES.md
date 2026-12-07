# Build notes: first compile

**Since 0.95.0 (section 133) the mod is Esoterra: Core, mod id `esoterra_core`.** Read `mcremix` in the sections before it as `esoterra_core` wherever it is an id, a tag, a lang key, a path under `assets/` or `data/`, the mixins file or the quest book folder, and `mcremix-1.20.1-<version>.jar` as `esoterra-core-1.20.1-<version>.jar`. The Java code stays in the package `com.mcremix`.

The 0.1.0 code was written without a compiler: the session that wrote it could not reach the Forge, Mojang or Create
mavens. Every Create, Ponder, Flywheel, Forge and vanilla API it calls was checked by hand against their sources
(Create 6.0.8, Ponder 1.0, Flywheel 1.0, Forge 47 / 1.20.1 with Parchment names), but nothing has been built or run.

**Status (2026-10-14):** 0.1.0 compiled cleanly against Create 6.0.8-291, Ponder 1.0.91, Flywheel 1.0.5 and
Forge 47.4.6. One load-time crash was fixed: `CStress.setNoImpact()` throws for blocks outside Create's own
namespace, so `KineticFamilies` no longer calls it (unregistered blocks already default to no impact; friction comes
from `TieredKineticBlockEntity.calculateStressApplied`). The jar then loaded on a plain Forge server with Create's
release jar, and a dev client rendered the parts and played the Ponder scenes. Sections 5 and 6 cover 0.2.0 (the
Bellows and Power Grid heat) and 0.3.0 (gearbox tiers, the Stone Anvil and JEI tabs), and section 7 covers 0.4.0
(drill bits); none of those has been built yet.

**Status (2026-10-14, gameplay):** every check in section 4 passes; [TEST_REPORT.md](TEST_REPORT.md) says how each
was checked. Two bugs were fixed on the way: the mod refused to load with Immersive Weathering installed (its
`mods.toml` version range), and a dry iron part stopped nearby copper from ever weathering (iron parts are now
`RustingShaftBlock` and `RustingCogWheelBlock`, and the 0.3.0 iron gearboxes `RustingGearboxBlock`). `./gradlew runGameTestServer` runs the 33 GameTests in `src/gametest`;
`-Pcompanions -Ppowergrid` loads the mods this one is played alongside.

**Status (2026-10-15, 0.4.0):** 0.2.0 to 0.4.0 compiled with no errors, and every check in sections 5 to 7 passes;
[TEST_REPORT.md](TEST_REPORT.md) says how each was checked. Two bugs were fixed: tiered drills on a piston pushed the
block in front of them instead of cutting it (Create only treats its own drill as not holding that block up, so
`TieredDrillBlock.registerMovementChecks` adds the same rule for ours), and JEI kept its "Furnaces have gone cold"
pages with `coldFurnaces = false`. `flywheel_version` is now 1.0.6-beta-266, the Flywheel that Create 6.0.8 is built
with: 1.0.5 crashed the dev client whenever a contraption moved. Drill speeds land near the table in section 7 rather
than on it (at 32 RPM on stone a golden drill cuts 1.6 times as fast as Create's), because Create counts break
progress in whole ticks. Not checked: sounds (no audio device), Power Grid in the dev client, and a client without JEI.
`./gradlew runGameTestServer` now runs 62 GameTests, 64 with `-Pcompanions -Ppowergrid`.

**0.5.0** (section 8) adds slag roads and kilns that heat Create steam boilers, **0.6.0** (section 9) makes villages
generate as ruins, **0.7.0** (section 11) gives Create's saw stone, gold and diamond siblings, and **0.8.0** (section
12) adds wooden, copper and iron clutches and gearshifts. XP is now held back along with enchanting:
`xp/ExperienceEvents` (halved mob XP, discovery XP), its two `experience` config entries and its lang lines are
gone, and `XpTests` instead checks that mobs and new items give vanilla XP.

**Status (2026-10-15, 0.8.0):** 0.5.0 to 0.8.0 compiled with no errors, and the checks in sections 8, 9, 11 and 12
pass apart from four still open below; [TEST_REPORT.md](TEST_REPORT.md) says how each was checked. One bug was fixed:
ruined villages hung cobwebs outside, under eaves, on porches and under well roofs, so `RuinProcessor` now hangs them
only in corners closed in on all four sides. Taran chose "Fires only" for bellows on Power Grid heaters: a kiln
warmed only by a heater is not fanned, while fuel burning in it still is (`KilnBlockEntity`, `BellowsBlockEntity` and
one sentence in DESIGN.md). Still open: monsters in villages at night, WWOO villages, and a belt or a Mechanical Arm
feeding a new saw. Not checked: sounds (no audio device), a steam engine's speed on a kiln-heated boiler (the test
boiler had no water supply), and Power Grid in the dev client. `./gradlew runGameTestServer` now runs 87 GameTests, 92
with `-Pcompanions -Ppowergrid`.

**Status (2026-10-20, 0.8.1):** 0.8.1 (section 12a) is 0.8.0 with copper and iron weathering within a day, each
block by itself and each to a stage of its own. It is numbered after 0.8.0 because 0.9.0 to 0.11.0 (kilns under
basins, chain drive tiers, the kiln as a Furnace) are written in the writer's copy and still wait for a build round;
that round has to merge these changes, which are listed under "Files changed" in [TEST_REPORT.md](TEST_REPORT.md).
0.8.1 compiled with no errors and every weathering GameTest passes; the report says how each check in section 12a was
made. The older `slagWashesIntoNuggets` sometimes fails in a fresh test world, when gravel from the roof of the space
the tests are cut into falls into it; the report has the details. Two older tests expected copper beside dry iron to
weather past exposed and wet iron to rust all the way, which a spot that stops earlier now never does, so they check
for each block's own final stage instead. The jar loads on a Forge server with Create and IW. Not checked: a played
world, so the look of a weathered build is only previewed from the same formula.
`./gradlew runGameTestServer` now runs 93 GameTests, 100 with `-Pcompanions -Ppowergrid`.

**Status (2026-10-20, 0.8.2):** Taran chose to have all iron rust only while wet, so 0.8.2 is 0.8.1 with Immersive
Weathering's iron rusting only in rain or water too, as this mod's iron parts always have. `dryIronRusts` (default
true) became `ironRustsWhenDry` (default false); with the new name, a world that ran 0.8.1 gets the new default
instead of keeping the old value in its server config. 0.8.2 was built from a separate copy of 0.8.1; the same change
is in this source (0.11.0), so the next build carries it. [TEST_REPORT.md](TEST_REPORT.md) has the 0.8.2 report.

**Status (2026-10-20, 0.11.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):** **0.9.0** (section 13) lets a kiln heat a Create basin, **0.10.0**
(section 14) adds copper and iron chain drives, and **0.11.0** (section 15) names the kiln the Furnace in game, with
vanilla's furnace textures and recipe; the sections before it still call it the kiln, as the code does. They were
written while 0.5.0 to 0.8.1 were being built, and now carry every fix from those rounds and 0.8.1's weathering, so
copper and iron chain drives weather by section 12a's rules like every other part. Where the two met:
`KilnBlockEntity.tick` keeps "Fires only" and counts a basin holding ingredients, like a working boiler, as a reason
for a bellows to burn fuel twice as fast; `ChainDriveTests.chainDrivesAgeAndKeepTheirRow` now expects its copper
chain gearshift and wet iron chain drive at their own final stages, as `KineticTests` does for shafts. Sections 13 to
15 are what to check. `./gradlew runGameTestServer` should run 102 GameTests, 109 with
`-Pcompanions -Ppowergrid`.

**Status (2026-10-20, 0.11.1, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
Taran asked for iron to rust when it has rusted iron above it, so 0.11.1 (section 15a) is 0.11.0 with rust running
down onto dry iron. It compiled with no errors, and `./gradlew runGameTestServer` passes all 103 GameTests, all 111
with `-Pcompanions -Ppowergrid`.

**Status (2026-10-20, 0.12.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.12.0 (section 16) is stage one of building the idea bank: steel, made from a cementation pack, with steel parts to
512 RPM; the Steel Spring; and wooden parts in all eleven woods. It compiled with no errors, and
`./gradlew runGameTestServer` passes all 121 GameTests, all 129 with `-Pcompanions -Ppowergrid`. Run them in a fresh
test world (delete `run/gametest/world` first): entities saved in an old test world load after a test has cleared its
space, so cooked beef, XP orbs and logs from earlier runs pile up in the same tests and fail them.

**Status (2026-10-21, 0.13.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.13.0 (section 17) is stage two of the idea bank: pipes, pumps and tanks rated for heat in wood, glass and steel,
Create's copper ones weathering for looks, steel pressure boilers, molten metal, and the crucible with sand molds.
It compiled with no errors, and `./gradlew runGameTestServer` runs 148 GameTests, 156 with
`-Pcompanions -Ppowergrid`.

**Status (2026-10-22, 0.15.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.15.0 (section 19) is part one of Taran's friction points: bare shafts and cogs must be held by a friction point,
brackets and casings come in every material, brass is a tier, and parts under too much load wobble loose and break.
It also fixes a crash in 0.14.0 that stopped every client at start-up. It compiled with no errors,
`./gradlew runGameTestServer` passes all 196 GameTests, all 202 with `-Pcompanions` (Power Grid is always loaded now,
so `-Ppowergrid` is gone), and a dev client went through section 19's "In game" list. The dev client runs with Power
Grid now; section 19 says how, and how to run it with no screen.

**Status (2026-10-22, 0.15.1, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.15.1 (section 19a) lets a bracket go down on its own, with a shaft or cog placed into it, and keeps Create's own rule
for cogs that clash. It compiled with no errors, `./gradlew runGameTestServer` passes all 199 GameTests, all 205 with
`-Pcompanions`, and a dev client went through section 19a's "In game" list.

**Status (2026-10-22, 0.16.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.16.0 (section 20) is stage four of the idea bank: furnaces that must be lit, the Steel Furnace on piped fuel, the
Spark Plug, fermenting, vats of layered fluids with mixers on their sides, the Pressurizer and pressurised steam,
polyethylene, PVC face pipes and hydrochloric acid, and fixes a vat losing all but its tank's own fluid on reload. It
compiled with no errors, `./gradlew runGameTestServer` passes all 232 GameTests, all 238 with `-Pcompanions`, and a dev
client went through the part of section 20's "In game" list that only a client shows (the GameTests cover the rest).

**Status (2026-10-22, 0.17.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.17.0 (section 21) is part two of Taran's friction points: machines in copper, iron, steel and aluminium that a casing
swaps in place, drill bits and saw blades fitted to any drill or saw, copper and steel vat mixers, and wooden movers. It
compiled with no errors, `./gradlew runGameTestServer` passes all 262 GameTests, all 268 with `-Pcompanions`, and a dev
client went through section 21's "In game" list.

**Status (2026-10-22, 0.18.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.18.0 (section 22) is part three of Taran's friction points: aluminium friction points heat up as they turn and melt
when too hot, and heat sinks, fans, water coolers and radiator panels cool them, with cold water from snowy biomes and
coolant made from glycol. It also fixes aluminium casings and machines melting (in 0.17.0 they left no rough aluminium
and took the part inside with them). It compiled with no errors, `./gradlew runGameTestServer` passes all 273
GameTests, all 279 with `-Pcompanions`, and a dev client played both new Ponder scenes through.

**Status (2026-10-26, 0.20.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.20.0 (section 25) is Taran's pipe and tank rework: wooden pipes, pumps and tanks, Create's mixer's vat form, the
Steel Spring and slag roads are taken out, and brass (thin, half the flow), iron (rusts, and leaks rusted through) and
aluminium (Warm, melts beside heat) pipes, pumps and tanks come in, with recipes for every pipe, pump and tank. It
compiled with no errors, `./gradlew runGameTestServer` passes all 291 GameTests, all 297 with `-Pcompanions`, and a
dev client drew every new part and played the changed vat mixer scene. The jar was not started on a real Forge server:
running the downloaded Forge installer was not allowed in the environment that built it.

**Status (2026-10-26, 0.21.0, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.21.0 (section 26) is Taran's fermenter look: a standing vat is drawn like a brewery's conical fermenter in its tanks'
own metal, its scaffolding as a cone on braced legs and a manway door on each side of its lowest layer where nothing is
fitted, and its windows shut, so goggles say what it holds. It compiled with no errors, `./gradlew runGameTestServer`
passes all 292 GameTests, all 298 with `-Pcompanions`, and a dev client drew vats of every width, metal, patina and
rust stage and played both vat Ponder scenes. The jar was not started on a real Forge server, for the same reason as
0.20.0's.

**Status (2026-10-26, 0.22.1, compiled and tested the same day; [TEST_REPORT.md](TEST_REPORT.md) has the report):**
0.22.1 (section 28) makes rusted iron leaking a server config option, `rustedIronLeaks`, off by default (it only drips
then), and draws a vat's outlet only toward inventories it empties into. `./gradlew runGameTestServer` passes all 293
GameTests, all 299 with `-Pcompanions`, and a dev client drew the outlets.

This is the list of things to check, roughly in the order they will come up.

## 1. Dependencies resolve

`./gradlew build`. If a dependency is missing, check its coordinates on the maven before changing code:

| Property | Value | Fallback / where to look |
|---|---|---|
| `create_version` | `6.0.8-+` | `6.0.7-281`. Artifact `com.simibubi.create:create-1.20.1:<v>:slim` on maven.createmod.net |
| `ponder_version` | `1.0.91` | `net.createmod.ponder:Ponder-Forge-1.20.1`, use the version Create's own `gradle.properties` names |
| `flywheel_version` | `1.0.6-beta-266` | `dev.engine-room.flywheel:flywheel-forge-api-1.20.1` / `flywheel-forge-1.20.1`, same rule |
| `registrate_version` | `MC1.20-1.3.3` | `com.tterrag.registrate:Registrate` on maven.ithundxr.dev/mirror |
| `jei_version` | `15.20.0.106` | runtime only; any 15.x for 1.20.1 is fine |

PNG textures copied out of the shared project folder carry an extra `caBX` metadata chunk that the storage adds.
The pixels are unchanged and Minecraft skips the chunk; `python3 tools/gen_assets.py` rewrites clean copies anyway.

## 2. Compile errors most likely to show up

- **`ModBlockEntities.TIERED_KINETIC`**: `.visual(() -> TieredKineticVisual::create, false)` must match
  `SimpleBlockEntityVisualizer.Factory<TieredKineticBlockEntity>`, and `.validBlocks(KineticFamilies.allEntries())`
  passes a `BlockEntry<? extends Block>[]` as varargs. Create registers its own shaft and cogs the same way. If
  generics still complain, make `allEntries()` return `NonNullSupplier<? extends Block>[]`.
- **`TieredKineticVisual.LargeCog`** copies Create's `BracketedKineticBlockVisual.LargeCogVisual`; if a method was
  renamed between Create 6.0.7 and 6.0.8 (`rotationAxis()`, `relight`, `_delete`), mirror whatever Create's class does.
- **`KineticFamilies`** cogwheel item: `.item(CogwheelBlockItem::new)` needs the block type to be a `CogWheelBlock`
  (`TieredCogWheelBlock` extends it).
- **`McRemix.REGISTRATE`**: `setTooltipModifierFactory`, `ItemDescription.Modifier`, `KineticStats.create`,
  `FontHelper.Palette.STANDARD_CREATE` as in Create 6's own `Create.REGISTRATE`.
- **Ponder scenes** (`ponder/*Scenes.java`): `CreateSceneBuilder` wraps the plain `SceneBuilder`; method names follow
  Ponder 1.0 (`scene.world()`, `scene.overlay()`, `scene.effects()`).

## 3. Mixins

`mcremix.mixins.json` has two:

- `KineticBlockEntityMixin` (Create class, `remap = false`): injects at the tail of `tick` and shadows the `stress` field.
- `AbstractFurnaceBlockEntityMixin` (vanilla, remapped): static `serverTick` at HEAD.

The vanilla one needs `mcremix.refmap.json` in the jar. If the game logs "No refMap loaded" or an
injection fails in production but not in dev, check the `mixin { add sourceSets.main, ... }` block in `build.gradle`.

## 4. In game (dev client, a new creative world)

- [x] JEI shows every `mcremix` item; the 49 shafts and cogs render (not purple/black) in hand and placed, and spin.
- [x] Copper shafts oxidize (`/gamerule randomTickSpeed 1000`), honeycomb waxes them, an axe scrapes them back.
      Iron only rusts in rain or next to water. Goggles show friction and limits.
- [x] A creative motor at 96 RPM grinds a wooden shaft until it breaks; at 192 RPM Create's andesite shaft breaks;
      copper and iron hold to 256.
- [x] An overstressed network snaps its wooden shaft first and the source side starts turning again.
- [x] Kiln: click logs into the chamber and planks into the firebox, get charcoal. Hoppers in from the top and sides,
      out from the bottom. Comparator reads the heat (0 to 4). Goggles show heat, fuel and slot states.
- [x] Kiln on a lit blaze burner fires raw iron into a bloom; four anvil strikes give an ingot, the Mechanical Press
      does it in one. Slag works as bone meal; washing it gives nuggets.
- [x] Furnace, smoker and blast furnace: right-click shows the action-bar message and a puff of ash; a hopper-fed
      furnace does not smelt.
- [x] `/locate structure minecraft:village_plains` (and `village_desert`, a zombie village): no villagers, zombie
      villagers or golems, no diamonds or iron gear in chests. Villagers cannot breed; curing a zombie villager from a
      night spawn works. With WWOO installed, check zombie villagers still spawn at night in its biomes: they are now
      the only source of villagers.
- [x] Vanilla enchanting is untouched.
- [x] Ponder (hold W) on the kiln, iron bloom, any copper shaft, the wooden shaft: all five scenes play, text shows
      as sentences (not `mcremix.ponder...` keys), the kiln faces the camera.
- [x] With Immersive Weathering installed, a wood-fired kiln slowly lays soot on walls above it.

## 5. Phase 2: the Bellows and Power Grid heat (0.2.0)

Written after the first compile, so also not built yet. New files: `bellows/BellowsBlock.java`,
`bellows/BellowsBlockEntity.java`, `client/BellowsRenderer.java`, `client/BellowsEffects.java`,
`ponder/BellowsScenes.java`, `compat/PowerGridCompat.java`; the kiln now implements `heat/BellowsTarget`.

Most likely compile snags:

- **`ModBlocks.BELLOWS`** registers its stress with `BlockStressValues.IMPACTS.register(block, DoubleSupplier)` in
  `.onRegister`, because `CStress.setImpact` throws for blocks outside Create (the 0.1.0 crash).
- **`BellowsRenderer`** chains `SuperByteBuffer.translate(float, float, float)`, `.scale(float, float, float)` and
  `.light(int)` (Flywheel's `TransformStack`), and calls the static `getAngleForBe` and `kineticRotationTransform`.
- **`ModPartialModels`** now has three static `PartialModel.of(...)` fields; they load when `init()` first touches the
  class, before models bake.

In game:

- [x] The bellows renders in hand and placed (base, andesite casing with a copper nozzle, leather bag, plank lid,
      crank and yoke at the back). Clicking the side of a kiln or campfire points the nozzle into it; on the ground it
      points where you look; sneaking turns it round. A shaft only connects at the back.
- [x] Turning, the lid pumps once per revolution and the crank pin stays inside the yoke slot. Each downstroke puffs
      air from the nozzle with a soft breath; a fire in front flares. The Ponder scene plays (hold W on the bellows).
- [x] A kiln on a lit campfire with raw copper: Warm and "needs Hot" without the bellows, Hot with it (goggles on the
      kiln show "Fanned by bellows", goggles on the bellows show "Fanning the kiln"). Stop the shaft: back to Warm.
- [x] Blowing straight into a kiln burning charcoal: Searing, and the fuel counter on the goggles drops twice as fast.
      A kiln burning coke stays Searing (never Blazing) and its fuel burns at the normal rate. A cold kiln stays cold.
- [x] Raw beef on a fanned campfire cooks in about 15 seconds instead of 30.
- [x] Goggles and the item tooltip show 2 su per RPM (`bellowsStressImpact` in the server config).
- [x] With Create: Power Grid: a kiln on a heating coil or basin heater follows the heater's temperature (Warm from
      200 °C, Hot 400, Searing 600, Blazing 1200; the heater's goggles show °C). A bellows facing a heater says
      "No fire to fan". `compat/PowerGridCompat` finds the temperature by reflection; if Power Grid renames
      `ThermalBehaviour.getTemperature()` or its "thermal" behaviour type, heaters fall back to the blaze heat property.

## 6. Gearbox tiers and the Stone Anvil (0.3.0)

Also not built yet. New files: `kinetics/TieredGearboxBlock.java`, `kinetics/WeatheringGearboxBlock.java` (copper),
`kinetics/RustingGearboxBlock.java` (iron, following the tester's fix for shafts and cogs: it is not a
`WeatheringCopper`, so a dry iron gearbox does not hold back copper near it), `kinetics/TieredGearboxBlockEntity.java`,
`client/TieredGearboxRenderer.java`, `client/TieredGearboxVisual.java`; the gearbox scene is `KineticScenes.gearboxes`. `KineticPart.GEARBOX` makes `KineticFamilies` register a wooden gearbox
and 16 copper and iron ones (66 kinetic variants in all).

Most likely compile snags:

- **`TieredGearboxBlock`** extends Create's `GearboxBlock` (so Create's propagation treats it as a gearbox and it plays
  the cog ambience) and overrides `getBlockEntityType()` with `BlockEntityType<? extends GearboxBlockEntity>`.
  `getDrops` passes an upright state to `super` so a gearbox on its side drops itself rather than Create's vertical
  gearbox item.
- **`TieredGearboxVisual` / `TieredGearboxRenderer`** are Create's `GearboxVisual` / `GearboxRenderer` with the shaft
  half swapped for `ModPartialModels.shaftHalfOf(variant)`; the nine `*_shaft_half` partials are registered in
  `init()`.
- **`ModBlockEntities`**: `TIERED_KINETIC` now takes `KineticFamilies.entries(v -> v.part() != KineticPart.GEARBOX)`
  (it used to take every entry) and `TIERED_GEARBOX` takes the gearboxes. A gearbox on the wrong type would crash on
  placement with a block entity type mismatch.

In game:

- [x] All 17 gearboxes render placed and in hand (frame, sunken panel, bushings with material shaft halves turning in
      them). Copper ones show patina specks by stage, iron ones rust; waxed ones look like their stage.
- [x] Placed on open ground a gearbox stands upright (shafts on the four sides). Placed under or on top of a vertical
      shaft it lies on its side and connects to it, turning so it also meets a shaft beside it. Sneaking lays it down
      anywhere. A wrench rotates it; broken while lying down it drops itself, not Create's vertical gearbox.
- [x] Driven from one side, the outputs turn like Create's gearbox (straight through reversed, corners mirrored),
      both with Flywheel's instanced rendering and with its backend switched off (the renderer fallback).
- [x] Create's gearbox spun at 192 RPM grinds and breaks; a copper or iron gearbox at 192 RPM does not. A wooden
      gearbox snaps first when the network is overstressed.
- [x] Goggles on a tiered gearbox show material, top speed, load limit and stage like the shafts. A weathered copper
      gearbox adds 0.5 su per RPM to its network.
- [x] Copper gearboxes oxidize over time; iron ones rust only in the rain or next to water. Honeycomb waxes, an axe
      scrapes, exactly like the shafts. Crafting a gearbox with honeycomb gives the waxed one.
- [x] Recipes: four wooden shafts around a stripped log, four copper cogwheels around copper casing, four iron
      cogwheels around an industrial iron block (Create's, stonecut from iron).
- [x] The "Gearbox materials" Ponder scene plays from any tiered gearbox and from Create's gearbox (hold W).

### Stone Anvil

Bloom iron had a gap: a bloom needs an anvil (31 iron) or a Mechanical Press (an iron block), and villages no longer
hand out iron. New file `smithing/StoneAnvilBlock.java` (three blocks in `ModBlocks`: stone, chipped and damaged
stone anvil); `item/BloomHammering.java` now accepts any block in `#mcremix:bloom_anvils` (vanilla's `#minecraft:anvil`
plus the stone anvils) instead of `#minecraft:anvil`, so tests that strike blooms on a vanilla anvil still apply.

Most likely compile snags: `ModBlocks` refers to `ModBlocks.CHIPPED_STONE_ANVIL` inside a lambda before it is declared
(qualified on purpose; a bare name is an illegal forward reference); `BloomHammering` reads the anvil's height with
`state.getShape(level, pos).max(Direction.Axis.Y)`.

- [x] Recipe: three smooth stone over one stone over three cobblestone. It places with its long top across your view,
      like a vanilla anvil, and its outline matches the model (cobblestone foot, stone waist, smooth scorched top).
- [x] Striking a bloom on it throws sparks, a lava pop and stone grit with a dull thud; four strikes give an ingot.
      Particles sit on its top, which is two pixels lower than a vanilla anvil's.
- [x] About one finished bloom in five cracks it: chipped (a corner knocked off, a crack across the face), damaged (a
      second corner, more cracks), then it breaks with stone debris and drops three cobblestone. Mined with a pickaxe
      it drops itself at its current stage.
- [x] Right-clicking it with anything but a bloom does nothing (no menu). Vanilla anvils still strike blooms and still
      wear only rarely.
- [x] The bloom Ponder scene strikes on a stone anvil, cracks it twice, crumbles it, then drops an iron anvil in its
      place. It also opens from the stone anvils (hold W).

### JEI tabs

New package `compat/jei/`: `RemixJeiPlugin` (`@JeiPlugin`), `KilnCategory`, `KilnHeatCategory`, `BloomCategory`,
`JeiText`. `build.gradle` gains `modCompileOnly` on `jei-1.20.1-common-api` and `jei-1.20.1-forge-api` at the pinned
`jei_version` (15.20.0.106); the runtime jar was already there. Written against JEI's API at tag v15.20.0.

Most likely compile snags: the categories extend JEI's `AbstractRecipeCategory` (width and height in the constructor,
because `getBackground()` is deprecated for removal in 15.20); text and the arrow go through `createRecipeExtras`
(`addText`, `addAnimatedRecipeArrow`, `addRecipeArrow`); slot notes use `addRichTooltipCallback`. Recipes are read
from `Minecraft.getInstance().getConnection()`, which JEI only calls after login, tags and recipes have arrived.

- [x] A Kiln tab, catalyst Kiln: firing recipes (iron bloom at Searing with "Blazing: twice as many" for crushed
      iron, coke at Hot, charcoal and bricks at Warm, netherite scrap at Blazing) and non-food smelting at Hot (glass,
      copper, gold, smooth stone). No food, and no smelting recipe whose input a firing recipe already takes (logs
      show charcoal at Warm only). Times divide by the `kilnSpeed` config. Hovering the heat line explains that each
      level hotter halves the time.
- [x] A Kiln Heat tab, catalysts Kiln and Bellows: four pages (Warm to Blazing). Fuel cycles wood items, then coal and
      charcoal, then coke and blaze rods; Blazing has no fuel slot. Below cycles campfire and magma, lava bucket and
      flint and steel, soul campfire and soul soil, and the blaze burner (and blaze cake) with a note on how it is fed;
      Power Grid's heaters appear with their temperature when Power Grid is installed. Hot and Searing show the Bellows.
- [x] A Striking Blooms tab, catalysts Stone Anvil and Anvil: bloom to ingot, plus slag marked 50% chance.
- [x] The furnace, smoker, blast furnace and fuel tabs are gone; with `coldFurnaces = false` they come back. The
      furnace, smoker and blast furnace have info pages, and so does slag.
- [x] Without JEI installed, nothing in `compat/jei` loads (the game starts and the mod works).

## 7. Drill bits (0.4.0)

Create's Mechanical Drill becomes the iron member of a family of four. New package `drilling/`: `DrillBits` (the four
tiers: Forge tier, speed, stress; the grinding effect and the goggle and hover lines), `TieredDrillBlock` (extends
Create's `DrillBlock`), `TieredDrillBlockEntity` (extends `DrillBlockEntity`, scales `getBreakSpeed`),
`TieredDrillMovementBehaviour` (extends `DrillMovementBehaviour`). Client: `TieredDrillRenderer` (extends
`DrillRenderer`), `TieredDrillVisual` (the block entity visual, the contraption renderer and actor visual, copied from
Create's drill with the head as a parameter), `ClientEvents` (item tooltip line), three heads in `ModPartialModels`.
Mixins: `BlockBreakingKineticBlockEntityMixin` and `DrillMovementBehaviourMixin` (both `remap = false`) apply the tier
to fixed and moving drills, and `KineticBlockEntityMixin` gains two injections for the drill goggle and hover lines.
The tier test is `TierSortingRegistry.isCorrectTierForDrops(Tier, BlockState)` (Forge 1.20.1).

| Drill | Bits texture | Cuts like | Speed | Stress (su/RPM) | Recipe |
|---|---|---|---|---|---|
| Stone Drill | cobblestone | stone pickaxe | ×2/3 | 2 | cobblestone around andesite alloy, andesite casing below |
| Mechanical Drill (Create) | anvil (Create's own) | iron pickaxe | ×1 | 4 | unchanged |
| Golden Drill | gold block | golden pickaxe | ×2 | 2 | gold ingots around an iron ingot, andesite casing below |
| Diamond Drill | diamond block | diamond pickaxe | ×4/3 | 8 | diamonds around an iron ingot, andesite casing below |

Most likely compile snags:

- **`TieredDrillBlock`** overrides `getBlockEntityType()` with `BlockEntityType<? extends DrillBlockEntity>` and `use`
  with its own catnip placement helper, because Create's drill helper only matches Create's drill item.
- **`TieredDrillVisual.create`** returns `BlockEntityVisual<? super TieredDrillBlockEntity>` built from Create's
  `OrientedRotatingVisual` constructor (from `Direction.SOUTH` to the drill's facing), as Create's
  `OrientedRotatingVisual.of` does; `TieredDrillVisual.Actor` is Create's `DrillActorVisual` with the head passed in.
- **`ModBlocks.drill`** registers the movement behaviour with Create's `MovementBehaviour.movementBehaviour(...)` and
  the stress impact straight into `BlockStressValues.IMPACTS` (Create's `CStress` helpers only accept Create's blocks).
- **Mixins**: the canBreak injections check `getReturnValueZ()` and only ever turn true into false. The contraption
  one only acts when the behaviour's class is exactly `DrillMovementBehaviour`, so other mods' drill subclasses keep
  their own rules (as do their blocks: `DrillBits.of` returns null for any drill that is neither ours nor Create's).

In game:

- [x] The three drills render placed and in hand: Create's drill with cobblestone, gold or diamond bits on the head.
      The heads spin with Flywheel's instanced rendering and with its backend off, placed and on a contraption.
- [x] The item tooltip of every drill, Create's included, has a grey line under the name ("Iron bits: cut like an
      iron pickaxe"). Shift shows the summaries of ours; stress impact shows Low for stone and gold, High for diamond.
- [x] Recipes: three cobblestone around andesite alloy on andesite casing (no iron), three gold ingots or three
      diamonds around an iron ingot on andesite casing, the shape of Create's drill. Create's drill recipe is unchanged.
- [x] At 32 RPM on stone, a golden drill cuts about twice as fast as Create's, a diamond drill a third faster, a stone
      drill a third slower. Goggles show the bits, the speed line and the stress: 64, 64, 128 and 256 su at 32 RPM
      for stone, gold, iron and diamond.
- [x] A golden drill facing iron, copper or lapis ore does not cut it: every half second it throws sparks, crits and
      grit off the face with a high grinding squeal. Looking at it (no goggles needed) shows "Too hard for gold bits"
      and "Iron Ore needs stone, iron or diamond bits". A stone drill does the same on gold, diamond, emerald and
      redstone ore; Create's drill on obsidian, crying obsidian and ancient debris ("needs diamond bits"). Swapping
      the block for one it can cut starts it again within half a second.
- [x] The diamond drill cuts obsidian. With `ironDrillBits = false` in the server config, Create's drill cuts
      obsidian again and loses its bits line; the other three keep their tiers.
- [x] On a mechanical piston, a drill that meets a block its bits cannot cut stops the piston as bedrock would, with
      one burst of sparks. On a bearing, the drills skip such blocks.
- [x] Contraption Controls switch the new drills on and off (they are in `#create:contraption_controlled`). A cobble
      generator under a golden drill feeds a belt or hopper below as it does under Create's drill.
- [x] Clicking a placed tiered drill with any drill item places it alongside, like Create's drill helper.
- [x] The "Drill bits" Ponder scene (four drills on stone, then iron ore, diamond ore and obsidian) opens from all
      four drills, Create's included, under Kinetic Appliances; the three new drills are also under Contraption
      Actors.

## 8. Slag roads and kiln-heated boilers (0.5.0)

New package `road/`: `SlagRoadBlock` (extends vanilla's `DirtPathBlock`) and `RoadEvents` (a Forge-bus
`LivingTickEvent` handler that adds a transient `MOVEMENT_SPEED` modifier, +25% `MULTIPLY_BASE`, to players and to
anything a player rides while it stands on a road, and takes it off when it steps off). `SlagItem.useOn` metals a dirt
path into a road. The kiln is registered in Create's `BoilerHeater.REGISTRY`, which reads
`KilnBlockEntity.boilerHeat()`; the kiln tells the tank above to re-read its heaters whenever that value changes,
because a boiler only re-reads them when a block under it changes. Ponder: `RoadScenes` (`roads/slag_road`) and
`BoilerScenes` (`kiln/boiler`).

| Kiln's own fire (fuel, plus Bellows) | Boiler heat | The same as |
|---|---|---|
| none | what the block under the kiln would give the boiler | (passes through) |
| Warm or Hot | passive | a campfire under the boiler |
| Searing | 1 | a fed blaze burner |

The boiler gets the higher of the kiln's fire and the heat from underneath, so a superheated blaze burner under a kiln
still gives 2 and a soul campfire under one still gives passive. The kiln burns fuel when the chamber needs the heat
(as before) or when the boiler on top is active (an engine or whistle) and the fuel, fanned if a Bellows is blowing,
would give it more than the heat coming up from below.

Most likely compile snags:

- **`SlagRoadBlock`**: `DirtPathBlock`'s constructor is protected in 1.20.1, so the subclass has a public one that
  calls it. Registrate copies `Blocks.DIRT_PATH`'s properties, and a copy leaves out view blocking and suffocation, so
  `ModBlocks.SLAG_ROAD` sets both again.
- **`ModBlocks.KILN`** registers the heater in `.onRegister` with `BoilerHeater.REGISTRY.register(block,
  KilnBlock::boilerHeat)`, the way Power Grid registers its heaters. `KilnBlock.boilerHeat(Level, BlockPos,
  BlockState)` matches `BoilerHeater.getHeat`.
- **`KilnBlock.CHIMNEY`** (`chimney=true|false` in the blockstate, 40 variants) is set on placement and in
  `updateShape` from the shape of the block above (`Shapes.joinIsNotEmpty` against the chimney's 4×4×4 box), so a
  kiln placed under a block, or a block placed on a kiln, updates it. `ponder/kiln/boiler.nbt` stores the kiln with
  `chimney=false`.
- **`KilnBlockEntity`** uses `FluidTankBlockEntity.getControllerBE()`, its public `boiler` field
  (`BoilerData.isActive()`), `updateBoilerTemperature()`, and `BoilerHeater.findHeat`, `NO_HEAT` and `PASSIVE_HEAT`.
- **`RoadScenes`** moves the two horses with the seven-argument `Entity.lerpTo(x, y, z, yRot, xRot, steps,
  teleport)` of 1.20.1 and sets `Entity`'s public `xo`, `yo`, `zo`, `yRotO` and `LivingEntity`'s public `yBodyRot`,
  `yHeadRot` (and their `O` fields) directly.
- **`BoilerScenes`** edits the tank's `Boiler` tag (`PassiveHeat`, `ActiveHeat`, `Supply`) and the powered shaft's
  `EnginePower` with `modifyBlockEntityNBT`, then sets the shaft to 16 or 64 RPM, as Create's own steam engine scene
  does. The schematic `ponder/kiln/boiler.nbt` holds a 2×2 tank with its controller tag (`Size`, `Height`,
  `Window: 0`, a `Boiler` tag with `Engines: 1`), a steam engine on the tank's north wall and its powered shaft (with
  `EnginePos`). If the gauge or engine looks wrong in the scene, compare with Create's `steam_engine` schematic.

In game:

- [x] Slag used on a dirt path turns it into a Slag Road with a gravel crunch, grit and a little ash, and is used up
      (not in creative). On grass, crops and saplings slag still works as bone meal. A Deployer holding slag lays
      roads too.
- [x] The road looks right at path height: a dark cinder top with glassy chips and rust specks; the sides show dirt
      under a slag rim; it is not see-through and you cannot suffocate in it (the same as a path).
- [x] Walking on it is a quarter faster, and a walking player's view widens slightly, as with Soul Speed. A horse
      ridden onto it speeds up the same way. The boost lasts through jumps and stops as soon as you step off; a
      riderless horse or a zombie gets nothing.
- [x] A solid block put on the road turns it into dirt, like a path. Hoes do not till it. Mobs do not spawn on it.
- [x] Breaking it with a shovel drops dirt and one slag; Silk Touch drops the road, and the road placed under a
      solid block becomes dirt.
- [x] JEI has an info page for the Slag Road, and the slag page mentions roads.
- [x] A kiln under a 2×2 fluid tank holding water, with a steam engine on the tank: charcoal in the firebox gives
      passive heat (the engine turns at 16 RPM, an eighth of its power); goggles on the kiln say "Keeps the boiler
      above simmering, as a campfire would" and the hint below it. Coal Coke, or charcoal with a Bellows blowing into
      the kiln, gives heat 1: 64 RPM at full power, and "Boils the boiler above like a fed Blaze Burner". The fanned
      charcoal burns twice as fast.
- [x] A soul campfire under the kiln (Searing with no fuel) only simmers the boiler; a superheated blaze burner under
      the kiln gives it 2 ("like a superheated Blaze Burner").
- [x] Without an engine or whistle on the tank, an empty kiln keeps its coke. With one, the coke burns while the
      chamber is empty, and anything put in the chamber fires meanwhile. When the coke runs out the engine drops back
      within a second.
- [x] Under a tank, the kiln's chimney stub disappears and its smoke leaves from its back, just under the tank,
      instead of rising from the top. The same happens under any block that covers the chimney (a bottom slab, a
      solid block); a torch or hopper on top leaves it standing. Breaking the block above brings the chimney back.
- [x] Ponder: "Slag roads" opens from the slag road and from slag (the road is metalled block by block, then two
      horses race: the one on the road ends a quarter ahead, legs moving at their pace and still once they stop).
      "Heating a steam boiler with a Kiln" opens from the kiln, Coal Coke, and Create's steam engine and fluid tank;
      the gauge rises one notch on charcoal and fills on coke, and the engine speeds up.

GameTests worth adding: slag used on a path makes a road; a player on a road gets the speed modifier and loses it a
block away; a kiln burning coke under a tank with an engine gives boiler heat 1 and uses fuel with an empty chamber,
one on a soul campfire gives passive, and without an engine the coke stays in the firebox.

## 9. Ruined villages (0.6.0)

Village buildings generate as ruins. `village/RuinProcessor` is a structure processor (registered as `mcremix:ruin` in
`registry/ModStructureProcessors`); `mixin/SinglePoolElementMixin` adds it to the place settings of every jigsaw piece
whose template path starts with `village/`, after the piece's own processors (`RuinProcessor.HOUSE` for templates under
a `houses/` folder, `RuinProcessor.OTHER` for the rest). Per block it removes torches, half the lanterns and four glass
panes in ten (placing cave air, see below), turns lit campfires cold, jack o'lanterns into carved pumpkins, crops into a
random age (a quarter of them into grass), half the potted flowers into potted dead bushes, and cobblestone and stone
bricks (with their stairs, slabs and walls) mossy or cracked. Its `finalizeProcessing` then hangs cobwebs in the top
corners of rooms, only where the corner is closed in on all four sides (a wall, door or window of the piece within 16
blocks each way), so none hang under eaves, on porches or under a well's roof. Every roll is seeded by the block's
position, so a piece spanning two chunks decays the same in both.
`ruinedVillages` in the server config switches it off. Since 0.38.0 (section 51) houses also fall in by their
village's age, rubble lies where it fell, the ruins grow over by biome and about half the doors, beds, chests and
workstations are gone.

With Immersive Weathering installed, one house in six (seeded by the piece's position) burned down instead: logs,
planks and wooden stairs, slabs, fences and gates become IW's charred blocks (looked up by id, properties copied with
`withPropertiesOf`), glass, hay, wool, carpets and flowers go, and seven in ten of the topmost charred blocks of each
column (the roof) are removed. Burnt houses get no cobwebs.

Also in 0.6.0, both data only: IW's charred log, planks, slab, stairs, fence and fence gate are in
`#mcremix:kiln_fuel/hot` (optional entries), and with Power Grid, `recipes/magnetization/slag.json` (guarded by
`forge:mod_loaded`) turns slag under an electromagnet into one iron nugget plus a second half the time.

Most likely compile snags:

- **`SinglePoolElementMixin`** shadows `SinglePoolElement.template` (`Either<ResourceLocation, StructureTemplate>`)
  and injects at the return of `getSettings(Rotation, BoundingBox, boolean)`. `LegacySinglePoolElement` (most of
  vanilla's village pieces) overrides `getSettings` and calls super, then adds its air-skipping processor, so it is
  covered and the ruin processor runs first. The air-skipping processor drops plain air, which would leave whatever
  stood there before in place of a removed pane or torch, so removed blocks are placed as `Blocks.CAVE_AIR`
  (`RuinProcessor.GONE`), which it keeps.
- **`RuinProcessor`** overrides Forge's `process(LevelReader, BlockPos, BlockPos, StructureBlockInfo,
  StructureBlockInfo, StructurePlaceSettings, StructureTemplate)` (the form Create's `SchematicProcessor` uses) and
  vanilla's `finalizeProcessing(ServerLevelAccessor, BlockPos, BlockPos, List, List, StructurePlaceSettings)`. It uses
  `StructurePlaceSettings.getRandom(BlockPos)` and `getBoundingBox()`, `CropBlock.getStateForAge` and `getMaxAge`,
  `FlowerPotBlock.getContent`, `Block.withPropertiesOf`, `Blocks.GRASS` (the 1.20.1 name of short grass) and
  `Tags.Blocks.GLASS_PANES`.
- **`ModStructureProcessors`** registers the type with a `DeferredRegister` on `Registries.STRUCTURE_PROCESSOR`, as
  Create's `AllStructureProcessorTypes` does. The codec is `Codec.BOOL.fieldOf("houses").xmap(...).codec()`; it is
  never used, since the processor is only ever added in code.
- The burnt-house roll uses `Mth.getSeed(BlockPos)` and `RandomSource.create(long)`, the roof pass
  `BlockPos.asLong(int, int, int)`, and the IW lookup `ForgeRegistries.BLOCKS.getValue`, which returns air for an id
  that is not registered.

In game (new worlds; `/place structure minecraft:village_plains` and the desert, savanna, snowy and taiga ones build a
whole village where you stand):

- [x] Plains and taiga villages: about a third of the cobblestone (walls, stairs, slabs) is mossy; stone bricks are
      mossy or cracked. Desert and savanna villages, built of sandstone, terracotta and acacia, change less.
- [x] Glass panes: some windows are empty (open to the air, even in a house dug into a hillside), and a pane next to
      a missing one keeps an arm into the hole, like a shard.
- [x] No torches anywhere, lamp posts are bare, campfires are unlit (break one: two charcoal), jack o'lanterns are
      carved pumpkins, about half the lanterns and potted flowers are gone or dead.
- [x] Inside houses, cobwebs in some top corners of rooms (about one per room), never outside, in walls, under floors
      or in mid-air.
- [x] Fields: crops at mixed ages, about a quarter replaced by grass. Bone meal still grows the rest.
- [x] Beds, bells, doors, workstations, chests and hay are all intact. Still no villagers, zombie villagers or golems.
- [x] A house cut by a chunk border decays the same on both sides (no seams of mossy against clean blocks along the
      border).
- [ ] At night, monsters spawn in the dark streets.
- [x] With `ruinedVillages = false`, newly generated villages are intact (torches lit, no cobwebs).
- [ ] With WWOO, villages in its biomes are ruined the same way.
- [x] With Immersive Weathering: in a few villages, about one house in six is a black shell of charred logs and
      planks with most of its roof gone, no glass, hay or wool, and no cobwebs. Breaking a charred block under an
      unsupported one can bring it down (IW's own rule). Without IW, no house burns.
- [x] A charred log in the firebox burns Hot (goggles show "Hot"); the JEI Kiln Heat tab lists IW's charred blocks
      under Hot.
- [x] With Power Grid: slag under an electromagnet gives iron nuggets (JEI shows the recipe in Power Grid's
      magnetizing tab). Without Power Grid the recipe is skipped without errors in the log.

A GameTest can call `RuinProcessor.OTHER.process(...)` on block infos (torch to cave air, cobblestone sometimes
mossy, lit campfire cold) without generating a village.

## 10. Things that are design calls, not bugs

Netherite needs a Blazing furnace; smokers and blast furnaces are crafted around a Furnace (or a salvaged Cold
Furnace) and only serve as villager workstations; vanilla's furnace is called the Cold Furnace even on a server with
`coldFurnaces = false`, since names are the client's; Create's gearbox, clutch, gearshift, chain drive and chain
gearshift are limited to 128 RPM like its andesite shafts (its belts, speedometer and stressometer are not, so a fast
line can still be belted and measured); the stone anvil has no repair menu; Create's drill no longer cuts obsidian,
crying obsidian or ancient debris (it has iron bits); a golden saw does no stonecutting; a furnace boils a steam
boiler at most one heat level by itself, and heat under a furnace reaches its boiler unchanged; slag roads speed up
players and ridden mounts only, and a block put on a road turns it to dirt; villages generate as ruins with no light,
so they are dangerous at night. All of it is in `serverconfig/mcremix-server.toml` or data.

## 11. Saw blades (0.7.0)

Create's Mechanical Saw becomes the iron member of a family of four, like the drill in section 7. New package
`sawing/`: `SawBlades` (the four blades: Forge tier, speed, stress, whether it does stonecutting; the goggle line),
`TieredSawBlock` (extends Create's `SawBlock`), `TieredSawBlockEntity` (extends `SawBlockEntity`: scales
`getBreakSpeed` and the processing time, and holds and sparks an item its blade cannot cut), `TieredSawMovementBehaviour`
(extends `SawMovementBehaviour`) and `TieredSawArmPointType` (registered in `registry/ModArmPoints`). Client:
`TieredSawRenderer` (extends `SawRenderer` and draws our blade; the shaft is Create's `SawVisual`) and six blade
partials per saw in `ModPartialModels`. Mixins: `SawBlockEntityMixin` (`remap = false`), and `KineticBlockEntityMixin`
gains the saw goggle line. Ponder: `SawScenes.blades`; the new drills and saws also get Create's own drill and saw
scenes.

| Saw | Blade texture | Speed | Stress (su/RPM) | Stonecutting | Recipe (andesite casing below each) |
|---|---|---|---|---|---|
| Stone Saw | chipped grey stone | ×2/3 | 2 | yes | three cobblestone, stone or smooth stone slabs around andesite alloy |
| Mechanical Saw (Create) | Create's own | ×1 | 4 | yes | unchanged (iron sheets around an iron ingot) |
| Golden Saw | gold, hooked teeth | ×2 | 2 | no | three golden sheets around an iron ingot |
| Diamond Saw | steel set with diamond segments | ×4/3 | 8 | yes | three diamonds around an iron sheet |

Most likely compile snags:

- **`SawBlockEntityMixin`** injects at the return of Create's private `getRecipes()` (a `List<? extends Recipe<?>>`)
  and at the head of the private `applyRecipe()`, and shadows the private `playEvent` field. For a golden saw it drops
  `RecipeType.STONECUTTING` recipes; when that leaves none it calls `TieredSawBlockEntity.skate()`, and the skated item
  gets no cut event when it leaves (no chips or cutting sound).
- **`TieredSawBlockEntity.start(ItemStack)`** overrides Create's public `start` (the processing inventory's callback is
  `this::start`, so it reaches ours). It runs Create's, then divides `inventory.remainingTime` by the blade's speed and
  copies it into `recipeDuration` (both floats), on the logical side only (`!level.isClientSide || isVirtual()`, so
  Ponder runs at the blade's speed too). Create's `sendData` only marks the block changed and the packet is written at
  the end of the tick, so the client gets the scaled time.
- **`ModArmPoints`** uses `DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, McRemix.ID)`. Create's
  registry is a vanilla `MappedRegistry` in `BuiltInRegistries`, so Forge fires `RegisterEvent` for it, and Create
  sorts the types when it freezes. Create's own `SawType` only matches `AllBlocks.MECHANICAL_SAW`, hence our type; it
  reuses Create's public `DepotPoint`.
- **`TieredSawBlock.registerMovementChecks`** adds a `BlockMovementChecks.registerNotSupportiveCheck` for our saws,
  because Create's fallback only names its own saw and drill: without it a piston drags the block in front of a saw
  along instead of cutting it. It runs at common setup beside the drills' check from the 0.4.0 fixes, on the main
  thread: calling it from the mod constructor loaded `TieredSawBlock` and Create's `SawBlock` while other mods were
  being built in parallel, and both register a placement helper with catnip's `PlacementHelpers.register`, which is not
  synchronised (Create's own movement check registration is).
- **`ModBlockEntities.TIERED_SAW`** uses Create's `SawVisual` (`.visual(() -> SawVisual::new)`, the shaft only) and
  `TieredSawRenderer`, which overrides `renderBlade` and has its own static `renderInContraption`, Create's with the
  blade passed in. `TieredSawMovementBehaviour.renderInContraption` is `@OnlyIn(Dist.CLIENT)`, like Create's.
- **Ponder text**: story boards our plugin registers read their text under our namespace, Create's own scenes
  included, so `gen_assets.py` copies the texts of Create's drill and saw scenes (`mcremix.ponder.mechanical_saw_*`,
  `mcremix.ponder.mechanical_drill*`, `mcremix.ponder.shared.*`) into our lang file, checked against Create's English.
- **JEI**: `RemixJeiPlugin.registerRecipeCatalysts` finds Create's categories by uid (`create:sawing`,
  `create:block_cutting`) through `getJeiHelpers().getAllRecipeTypes()`, so nothing of Create's JEI code is needed.

In game:

- [x] The three saws render placed (every facing) and in hand: Create's saw with a stone, gold or diamond blade. The
      blade turns both ways with the shaft and stops with it, with Flywheel's backend on and off, and on a
      contraption it turns while cutting and stands still while trailing.
- [x] Every saw's item tooltip, Create's included, has a grey blade line ("Gold blade: cuts wood, too soft for
      stone"). Goggles show the blade's speed and the stress: 64, 64, 128 and 256 su at 32 RPM for stone, gold, iron
      and diamond.
- [x] Recipes: three slabs (cobblestone, stone or smooth stone) around andesite alloy, three golden sheets around an
      iron ingot, three diamonds around an iron sheet, andesite casing below each. Create's saw recipe is unchanged.
- [x] At 32 RPM, a log on an upward golden saw is stripped about twice as fast as on Create's, on a diamond saw a
      third faster, on a stone saw a third slower. The log slides across at the matching pace, with no jump or pause
      at the end.
- [x] Smooth stone (or anything with only stonecutting recipes) on a golden saw: one high grinding squeal, sparks,
      crits and grit off the blade for about half a second, then the stone moves off uncut with no cutting sound or
      chips. The next log on the same saw is cut normally. The stone, iron and diamond saws stonecut as Create's
      does, the filter slot choosing the output.
- [ ] A belt carrying logs and stone through a golden saw: the logs come out stripped, the stone passes along.
- [x] Horizontal saws fell trees at their blade's speed, fixed and on a bearing or piston; every blade fells vanilla
      trees. On a mechanical piston, each of the four saws cuts the log it is pushed into instead of dragging it along.
- [ ] A Mechanical Arm accepts an upward new saw as a point (click it while placing the arm), feeds it and takes its
      results, as with Create's saw.
- [x] Clicking a placed new saw with any saw item places the new one alongside, facing the same way.
- [x] Contraption Controls switch the new saws (they are in `#create:contraption_controlled`); they break with a
      pickaxe or an axe and drop themselves.
- [x] JEI: the three new saws are catalysts on Create's Sawing tab; the stone and diamond saws (not the golden one)
      also on Block Cutting.
- [x] Ponder: "Saw blades" opens from all four saws under Kinetic Appliances (the new ones are also under Contraption
      Actors); in it the golden saw's smooth stone sparks and comes off uncut. The new saws' Ponder also has Create's
      processing, tree cutting and contraption scenes, and the new drills Create's drill scenes, all with their text
      rather than raw keys.

A GameTest can put smooth stone on a golden saw (`insertItem` or its item handler) at speed and check it comes off
uncut, and the same with a log that comes off stripped.

## 12. Clutch and gearshift tiers (0.8.0)

Create's clutch and gearshift join the andesite tier (`max_speed/128` now lists `create:clutch` and
`create:gearshift`), and wooden, copper and iron ones join the shaft, cog and gearbox families. `KineticPart` gains
`CLUTCH` and `GEARSHIFT` and a `cased` flag (gearboxes, clutches and gearshifts turn shaft halves of their own, so they
are kept off `TIERED_KINETIC`); `KineticFamilies` registers a wooden clutch and gearshift and 16 copper and iron ones
of each, 100 kinetic variants in all. New files in `kinetics/`: `TieredClutchBlock` and `TieredGearshiftBlock` (extend
Create's `ClutchBlock` and `GearshiftBlock`), `WeatheringClutchBlock` and `WeatheringGearshiftBlock` (copper),
`RustingClutchBlock` and `RustingGearshiftBlock` (iron), `TieredClutchBlockEntity` and `TieredGearshiftBlockEntity`
(extend `ClutchBlockEntity` and `GearshiftBlockEntity`, with the gearbox's friction and goggle lines). In `client/`:
`TieredSplitShaftVisual` and `TieredSplitShaftRenderer`, Create's `SplitShaftVisual` and `SplitShaftRenderer` with the
material's shaft half. Ponder: `KineticScenes.clutches`, and the new blocks also get Create's own clutch and gearshift
scenes.

| Part | Recipe (shapeless, each with redstone dust) |
|---|---|
| Wooden Clutch | stripped log, wooden shaft |
| Wooden Gearshift | wooden gearbox (wood has no cogwheels) |
| Copper Clutch / Gearshift | copper casing, and a copper shaft / copper cogwheel |
| Iron Clutch / Gearshift | industrial iron block, and an iron shaft / iron cogwheel |
| Create's Clutch / Gearshift | unchanged (andesite casing) |

Most likely compile snags:

- **`TieredClutchBlock` / `TieredGearshiftBlock`** override `getBlockEntityType()` with
  `BlockEntityType<? extends SplitShaftBlockEntity>`, as Create's do. `getBlockEntityClass()` stays Create's
  `SplitShaftBlockEntity.class`, which our block entities extend.
- **`ModBlockEntities.TIERED_CLUTCH` / `TIERED_GEARSHIFT`** register `TieredSplitShaftVisual::new` (a
  `KineticBlockEntityVisual<SplitShaftBlockEntity>`, so the factory accepts our subclasses) and
  `TieredSplitShaftRenderer::new`. `TIERED_KINETIC` now filters on `!v.part().cased`. A clutch on the wrong type would
  crash on placement with a block entity type mismatch.
- **Render layer**: the end frames are see-through around the shaft, so the new blocks call
  `.addLayer(() -> RenderType::cutoutMipped)`, as Create's clutch does.
- **Ponder text**: `gen_assets.py` copies the texts of Create's clutch and gearshift scenes into our lang, as for the
  drill and saw scenes, checked against Create's English.

In game:

- [x] All 34 render placed (on each axis) and in hand: the gearbox's casing in the material, a red band across a
      clutch's sides or two red strips along a gearshift's, bright while powered, and an open frame on each end around
      a turning shaft half of the material.
- [x] Powered, a tiered clutch stops its far side and a tiered gearshift reverses it, driven from either end, with
      Flywheel's backend on and off: the far shaft half stands still or turns backwards.
- [x] Create's clutch and gearshift spun at 192 RPM grind and break; copper and iron ones at 192 RPM do not. A wooden
      clutch snaps first when its network is overstressed.
- [x] Goggles on one show material, top speed, load limit and stage, as on the gearboxes.
- [x] Copper ones oxidize, iron ones rust only when wet, honeycomb waxes and an axe scrapes, like the shafts. A
      powered clutch that weathers stays powered.
- [x] Recipes as in the table; crafting one with honeycomb gives the waxed one. Wooden ones burn and break fastest
      with an axe, the rest with a pickaxe.
- [x] Ponder: "Clutch and gearshift materials" plays from every tiered clutch and gearshift and from Create's two
      (under Kinetic Materials; the tiered ones are also under Kinetic Relays). The tiered ones also have Create's
      clutch and gearshift scenes, with their text rather than raw keys.

## 12a. Fast, varied weathering (0.8.1, iron only while wet in 0.8.2)

Copper and iron weather within a day, each block by itself, and each stops at a stage of its own (DESIGN.md,
Weathering). `kinetics/Weathering` now covers every mod's blocks, and `mixin/BlockStateBaseMixin` sends every
block's random tick through `Weathering.randomTick` first. A block counts if its stage is vanilla's
`WeatheringCopper.WeatherState` (vanilla's copper, and Create's shingles and tiles, which Create adds to vanilla's stage
maps), Immersive Weathering's `Rustable.RustLevel` (matched by class name, so there is still no compile dependency on
IW), or if it is one of this mod's parts (anything `TieredKinetic`, so new copper or iron parts are covered without
changes). Waxed blocks have no stage and are left alone. The `Weathering*Block` and `Rusting*Block` classes are
unchanged: their own random ticks are what `fastWeathering = false` falls back to.

| Server config (`weathering`) | Default | Effect |
|---|---|---|
| `fastWeathering` | true | Every copper and iron block weathers by these rules. Off: each block's own mod's rules, as in 0.8.0 |
| `weatheringDays` | 0.5 (0.2 to 20) | Average days from fresh to the last stage: a chance of 3 / (days x 17.58) on each random tick, 0.341 by default, so a stage every 2.9 random ticks (about 3.3 minutes) |
| `variedWeathering` | true | Each spot's final stage is `1 + RandomSource.create(Mth.getSeed(pos) ^ worldSeed).nextInt(3)`: exposed, weathered or oxidized/rusted, a third each, fixed for the spot. Off: all the way |
| `ironRustsWhenDry` | false | Immersive Weathering's iron also rusts when dry, as copper oxidizes. Off: only while wet, as this mod's iron parts always do. Named `dryIronRusts` (default true) in 0.8.1; renamed in 0.8.2 so worlds that ran 0.8.1 get the new default instead of keeping the old value |

"Wet" is unchanged from 0.1.0: waterlogged, rain on the block or the block above it, or water beside it. A door weathers
by its lower half, which is wet if either half is; the upper half's own random tick does nothing, and IW's doors copy
the lower half's block to the upper half when it changes.

Most likely snags:

- **The mixin** injects at the head of `BlockBehaviour.BlockStateBase#randomTick` (`m_222972_` in the refmap) and
  cancels it for copper and iron. A mod that replaces random ticking without calling that method (some performance
  mods batch random ticks) would bypass it, and those blocks would keep their own rules.
- **Immersive Weathering renaming `Rustable$RustLevel`** would leave its iron on IW's own rules, silently.
  `CompanionTests.immersiveWeatheringIronRustsOnlyWhileWet` fails if that happens.
- **Cost**: every random tick of every block now costs one `instanceof` check, and copper and IW iron one class-name
  comparison more.

In game (by GameTest; see TEST_REPORT.md):

- [x] A packed floor of 196 copper blocks: nine in ten at their final stage after a day's worth of random ticks
      (18), one stage at a time, at the configured pace, about a third stopping at each stage.
- [x] Vanilla's cut copper, stairs and a waterlogged slab, Create's shingles, tile stairs and a double shingle slab,
      and a copper cogwheel and gearbox each weather to their final stage and keep their shape, facing and
      waterlogging. Waxed copper, Create's waxed tiles and a waxed shaft stay as they are.
- [x] Final stages: a third of spots each, none fresh, neighbours alike a third of the time (no patches or stripes);
      a block at its final stage goes no further, and scraped back with an axe it weathers to the same stage again.
- [x] This mod's iron parts rust only while wet, to their final stage; dry ones stay clean, and copper beside them
      is not held back.
- [x] The world's own random ticks (a chunk ticked at random tick speed 4096) weather copper the same way.
- [x] With IW: its plate iron, cut iron slab, iron bars, trapdoor and doors rust to their final stage while wet, a
      door's upper half with its lower half, waterlogging kept; dry ones stay clean. With `ironRustsWhenDry` on, dry
      ones rust too, and a dry iron shaft still does not.
- [x] `variedWeathering` off: copper goes all the way. `fastWeathering` off: vanilla's neighbour rule is back, dry
      iron parts still do not count as fresher copper, and wet iron parts rust all the way at the old pace.
- [ ] A build in a played world over a day, in rain and in the dry (not done this round).

## 13. Kiln-heated basins (0.9.0)

A Create basin standing on a kiln is heated by the kiln's own fire, as a blaze burner would heat it (DESIGN.md,
"Basins"). `KilnBlockEntity` gains `basinHeat`, a `BlazeBurnerBlock.HeatLevel` saved as `BasinHeat`: `basinHeatOf`
maps the fire (Cold to `NONE`, Warm and Hot to `SMOULDERING`, Searing to `KINDLED`, Blazing to `SEETHING`), and the
basin gets the higher of that and what `BasinBlockEntity.getHeatLevelOf` reads from the block under the kiln. The kiln
burns fuel for a basin only when the basin's input inventory or tank holds something and the fuel (fanned, if blown)
would give at least `FADING`, more than the heat from below. New files: `mixin/BasinBlockEntityMixin`,
`ponder/BasinScenes` (scene "kiln/basin") and the GameTests in `KilnBasinTests`.

Most likely compile snags:

- **`BasinBlockEntityMixin`** injects at the head of `BasinBlockEntity.getHeatLevel()`, which is package-private and
  `@NotNull`, with `remap = false` (Create is not obfuscated) and a
  `CallbackInfoReturnable<BlazeBurnerBlock.HeatLevel>`. With a kiln underneath it returns
  `KilnBlockEntity.basinHeat()` and skips Create's per-tick `cachedHeatLevel`; otherwise Create's lookup runs
  untouched, so a blaze burner or Power Grid basin heater under a basin works as before. The kiln's block state
  cannot be used instead: it shows the chamber's heat, which counts heat from below that the basin would then get
  twice. If the injection does not apply, loading stops with a mixin error naming it.
- **Create calls in `KilnBlockEntity`**: `BasinBlockEntity.getHeatLevelOf(BlockState)` (public static), the public
  fields `inputInventory` and `inputTank` and their `isEmpty()`, `notifyChangeOfContents()` (a mixer or press only
  looks for a recipe again when its basin's contents change, so the kiln calls it when the heat changes, as Create's
  blaze burner does when placed), and `BlazeBurnerBlock.HeatLevel.isAtLeast` and `byIndex`.
- **`HeatScenes.setKiln`** now leaves `BurnTime` at 0 when the kiln is Cold, so fuel waiting in a cold kiln is not
  drawn glowing. Only the new scene does that.
- **Ponder**: Ponder 1.0.91 applies `modifyBlockEntityNBT` through `load` (not as a client packet), which reads the
  basin's `InputItems` and `OutputItems` and the kiln's `BasinHeat`. The scene does not use the basin's
  `VisualizedItems` (only read from client packets, and not drawn for a basin without a spout anyway).

In game:

- [ ] A basin on a kiln holding copper and zinc, a mixer over it: charcoal in the firebox stays unburnt and nothing
      mixes. Goggles on the kiln say "Too cold to heat the basin above" and "A Searing fire would heat it: Coal Coke,
      or charcoal with a Bellows". Coal Coke lights it, small flames lick up around the basin's foot, the mixer
      starts on its own and makes brass, and the goggles say "Heats the basin above like a fed Blaze Burner".
- [ ] Charcoal also mixes brass with a running Bellows blowing into the kiln, and burns twice as fast.
- [ ] Once the ingredients are used up, the kiln finishes the fuel item it is burning and lights no more; new
      ingredients light it again. An empty basin never lights it. With raw copper in the chamber as well, it fires
      both.
- [ ] Heat from below passes up as it is: on a fed blaze burner the kiln mixes brass with an empty firebox; on a soul
      campfire (a Searing chamber) it only warms the basin ("Only warms the basin above, as a campfire would"); on a
      blaze burner fed Blaze Cake it superheats the basin (goggles: "like a superheated Blaze Burner"). Power Grid's
      basin heater under a kiln passes its heat up the same way.
- [ ] A Mechanical Press compacting a heated recipe over a kiln-heated basin works too.
- [ ] The basin caps the kiln's chimney: the smoke vents out of the back and no soot builds up.
- [ ] A basin straight on a blaze burner behaves exactly as before.
- [ ] Ponder: "Heating a basin with a Kiln" plays from the kiln, Coal Coke, Create's basin and Create's mixer (under
      Heat). The charcoal stays dark; the coke lights the kiln and flames appear around the basin's foot; the mixer's
      head comes down once, and as it rises the copper and zinc have become two brass ingots.

GameTests: `KilnBasinTests.kilnHeatsTheBasinOnTop` builds seven kilns with basins (coke, charcoal, an empty basin,
charcoal fanned by a Bellows, and a fed blaze burner, a soul campfire and a superheated burner underneath) and checks
after 60 ticks which burn fuel, the heat each gives its basin, whether Create's brass recipe matches
(`BasinRecipe.match`, which goes through the mixin) and the goggle lines. `kilnHeatedBasinMixesBrass` runs a real mixer
on a creative motor over a coke-fired kiln and waits for two brass ingots in the basin.

## 14. Chain drive tiers (0.10.0)

Create's encased chain drive and adjustable chain gearshift join the andesite tier (`max_speed/128` now lists
`create:encased_chain_drive` and `create:adjustable_chain_gearshift`), so a powered chain gearshift can no longer turn
128 RPM into 256 out of andesite parts. Copper and iron ones join the families (DESIGN.md, "Chain drives"): `KineticPart`
gains `CHAIN_DRIVE` and `CHAIN_GEARSHIFT` (both `cased`, so they stay off `TIERED_KINETIC`), and `KineticFamilies`
registers 16 of each, 132 kinetic variants in all. There is no wooden chain drive. New files in `kinetics/`:
`TieredChainDriveBlock` and `TieredChainGearshiftBlock` (extend Create's `ChainDriveBlock` and `ChainGearshiftBlock`),
`WeatheringChainDriveBlock` and `WeatheringChainGearshiftBlock` (copper), `RustingChainDriveBlock` and
`RustingChainGearshiftBlock` (iron), `TieredChainDriveBlockEntity` (extends `KineticBlockEntity`) and
`TieredChainGearshiftBlockEntity` (extends `ChainGearshiftBlockEntity`), both with the gearbox's friction and goggle
lines; a powered chain gearshift's goggles add how much faster the rest of its row turns. In `client/`:
`TieredKineticVisual.shaft` and `TieredShaftRenderer`, Create's shaft visual and renderer with the material's shaft.
Ponder: `KineticScenes.chainDrives`, and the new blocks also get Create's own chain drive and chain gearshift scenes.

| Part | Recipe (shapeless, like Create's) |
|---|---|
| Copper Chain Drive | copper casing, three copper nuggets |
| Iron Chain Drive | industrial iron block, three iron nuggets |
| Copper / Iron Chain Gearshift | a copper / iron chain drive, an electron tube |
| Create's Chain Drive / Chain Gearshift | unchanged (andesite casing) |

Most likely compile snags:

- **`TieredChainDriveBlock` / `TieredChainGearshiftBlock`** override `getBlockEntityType()` with
  `BlockEntityType<? extends KineticBlockEntity>`, as Create's do. `getBlockEntityClass()` stays Create's
  `KineticBlockEntity.class`. Create casts the chain gearshift's block entity to `ChainGearshiftBlockEntity` (in
  `ChainGearshiftBlock.neighborChanged` and `ChainDriveBlock.getRotationSpeedModifier`), which ours extends.
- **`ModBlockEntities.TIERED_CHAIN_DRIVE` / `TIERED_CHAIN_GEARSHIFT`** register `TieredKineticVisual::shaft` (a generic
  static method like Create's `SingleAxisRotatingVisual::shaft`) and `TieredShaftRenderer::new` (generic in its block
  entity, like Create's `ShaftRenderer`). The renderer uses catnip's `CachedBuffers.partialFacingVertical` with
  `ModPartialModels.shaftOf`.
- **Block properties**: `ChainDriveBlock.PART` ("part": start, middle, end, none),
  `ChainDriveBlock.CONNECTED_ALONG_FIRST_COORDINATE` ("axis_along_first") and `ChainGearshiftBlock.POWERED`.
  `gen_assets.py` ports Create's `ChainDriveGenerator`, and its blockstates match Create's generated ones variant for
  variant. The models are parented on Create's `block/encased_chain_drive/*` models, with our textures.
- **Ponder text**: `gen_assets.py` copies the texts of Create's chain drive and chain gearshift scenes and the shared
  RPM labels they use into our lang, checked against Create's English.

In game:

- [ ] All 32 render placed (on each axis) and in hand: the gearbox's casing in the material with a chain of its own
      links round the middle. In a row, the chain runs out of the shaft faces from behind the bushing to the next
      drive. A chain gearshift has a redstone window over its chain, bright while powered. The shaft through it turns
      in the material, with Flywheel's backend on and off.
- [ ] A row relays rotation between drives of any material, Create's included; a drive placed against a row joins it
      the way Create's does, and a wrench turns it as usual.
- [ ] Create's chain drives spun at 192 RPM grind and break; copper and iron ones at 192 and 256 RPM do not. A
      powered chain gearshift of any material at 128 RPM breaks Create's chain drives past it, but not copper or iron
      ones.
- [ ] Goggles on one show material, top speed, load limit and stage, as on the gearboxes. A powered chain gearshift
      adds "The rest of its row turns 2× as fast" (1.5× at signal strength 7); an unpowered one says nothing about it.
- [ ] Copper ones oxidize, and iron ones rust only when wet, each to its spot's own final stage as in section 12a;
      honeycomb waxes and an axe scrapes, like the shafts. A drive that weathers stays in its row, and a powered
      chain gearshift stays powered.
- [ ] Recipes as in the table; crafting one with honeycomb gives the waxed one. A pickaxe breaks them fastest.
- [ ] Ponder: "Chain drive materials" plays from every tiered chain drive and chain gearshift and from Create's two
      (under Kinetic Materials; the tiered ones are also under Kinetic Relays). The tiered ones also have Create's
      chain drive and chain gearshift scenes, with their text rather than raw keys.

GameTests in `ChainDriveTests`: `thirtyTwoChainDrivesWithTheirOwnBlockEntities` (each has its own block entity type,
item, and weathers or rusts as its name says); `chainDrivesBreakAboveTheirSpeedLimit` (rows of two on motors: Create's
break at 192 RPM and behind a powered chain gearshift at 128, copper and iron carry 192 and 256, and a row can mix
Create's with copper); `chainDriveFrictionFollowsMaterialAndWeathering`; `chainDrivesAgeAndKeepTheirRow` (a powered
copper chain gearshift oxidizes to its final stage, is waxed and scraped and keeps its row and power; wet iron
rusts to its final stage, dry does not);
`poweredChainGearshiftGogglesShowTheRatio`; `chainDriveRecipes`.

## 15. The kiln becomes the Furnace (0.11.0)

The kiln is called the Furnace in game and looks like vanilla's furnace with its front cut open; it works exactly as
before. Its id stays `mcremix:kiln`, so saved worlds keep their kilns, and so do the code names (`KilnBlock`,
`KilnBlockEntity`, the `kiln/*` Ponder schematics, the `kiln_fuel/*` tags, the `kilnSpeed` config entry).
`KilnBlockEntity` is untouched. What changed:

- **Names**: `block.mcremix.kiln` is "Furnace", and `assets/minecraft/lang/en_us.json` in our jar overrides
  `block.minecraft.furnace` so vanilla's furnace, which stays cold, is the "Cold Furnace". It has to be in the
  minecraft namespace: the game reads each namespace's lang files in turn, in no fixed order, so the key in our own
  file could lose to vanilla's, while within one namespace a mod's file is read after vanilla's and wins. Every
  text a player reads now says furnace: tooltips, goggle lines, the JEI tabs ("Furnace" and "Furnace Heat") and
  their notes, the cold furnace hints, and the Ponder titles and texts (in `HeatScenes`, `BoilerScenes`,
  `BasinScenes`, `BellowsScenes` and the Heat tag in `ModPonderPlugin`). No English text says kiln any more.
- **Model**: the same shape, with `minecraft:block/furnace_side` on the walls and the frame round the two openings and
  `minecraft:block/furnace_top` on top and bottom, so a resource pack that retextures the furnace retextures ours too.
  The lining (`kiln_inside`, `kiln_inside_lit`) is now sooty stone instead of brick. The chimney stub's sides have
  UVs of their own: worked out from its position they ran above the texture, which could show a strip of a
  neighbouring texture in the atlas on 0.1.0 to 0.10.0.
- **Block**: cobblestone's properties and a stone map colour instead of bricks' (same strength, tool and light).
- **Recipe**: vanilla's own, eight `#minecraft:stone_crafting_materials` (cobblestone, blackstone, cobbled
  deepslate) in a ring. `data/minecraft/recipes/furnace.json`, which used to be switched off, now makes
  `mcremix:kiln`; keeping vanilla's recipe id means vanilla's recipe book advancement offers the Furnace as soon as a
  player picks up cobblestone. The kiln's clay recipe (`mcremix:kiln`) is gone, and nothing makes a Cold Furnace.
  Smokers and blast furnaces still take ours or a Cold Furnace.

In game:

- [ ] Placed and in hand, the Furnace has vanilla's furnace walls and top, a front with a chamber opening over a grate
      and a firebox opening below, a dark stone lining that glows from the bottom when lit, and a stone chimney stub
      with the furnace's rim on its sides, not a stray texture. A basin or boiler on top still hides the chimney.
- [ ] It is "Furnace" in hand, in JEI and in Ponder; vanilla's is "Cold Furnace". Clicking a Cold Furnace says "This
      furnace is cracked and cold for good. Build a new Furnace to fire things in, and cook food on a Campfire."
- [ ] Eight cobblestone (or blackstone or cobbled deepslate) make a Furnace, and a new world's recipe book shows it
      once you pick up cobblestone; clay balls over a campfire make nothing. Logs round a Furnace make a smoker.
- [ ] Every Furnace Ponder scene, and the bellows one, says furnace throughout.
- [ ] A world saved with 0.10.0 keeps its kilns, as Furnaces, with what was in them.

GameTests: `FurnaceTests.theFurnaceIsCraftedLikeVanillas` checks that vanilla's recipe id makes it, crafts it from
cobblestone and from mixed stones, and checks that the old clay recipe makes nothing and that a smoker takes ours.
`KilnTests` no longer expects vanilla's furnace recipe to be gone.

## 15a. Rust runs down (0.11.1)

Taran asked on 2026-10-20 for iron to rust when it has rusted iron above it (DESIGN.md, Weathering). Iron that only
rusts while wet now also rusts while the iron on top of it is rustier than it is, even when dry, and only until it
has caught up: `Weathering.rustierAbove` compares the stage of the block above with its own. So rust rained on at the
top of a column or wall works its way down as far as the blocks above it got, each block still stopping at its own
final stage, and the rust fades downward wherever a block stopped early. "Iron" is what section 12a weathers as iron:
this mod's iron parts and Immersive Weathering's iron (`Weathering.isIron`). Waxed iron above counts for nothing (it
has no stage), nor does copper. A door goes by the block on its upper half, as it is wet if either half is.

The rule is in `Weathering.randomTick`, so it reaches Immersive Weathering's iron with `fastWeathering` on, and in
`Weathering.rust`, so this mod's iron parts follow it with `fastWeathering` off too; Immersive Weathering's iron then
keeps its own rules. With `ironRustsWhenDry` on, Immersive Weathering's iron rusts anyway, so the rule only changes
this mod's parts.

In game (by GameTest):

- [x] Under a rusted iron gearbox, a dry column of an iron gearbox, an upright shaft, an upright cogwheel and another
      gearbox rusts down, each block to its own final stage or the stage of the block above it, whichever comes
      first, and never past the block above at any point. A gearbox on a spot that would rust all the way stops at
      weathered under a weathered gearbox. Dry iron under fresh iron, waxed rusted iron or oxidized copper stays
      clean (`WeatheringTests.rustRunsDownOntoDryIron`).
- [x] `fastWeathering` off: a dry iron gearbox under a rusted one rusts all the way at the old pace
      (`WeatheringTests.weatheringCanBeSwitchedBack`).
- [x] With IW: dry plate iron under rusted plate iron, and a dry iron door with rusted plate iron on top of it, rust
      to their final stage, the door's upper half with it; dry plate iron under fresh plate iron stays clean
      (`CompanionTests.immersiveWeatheringRustRunsDown`).
- [ ] A rusty iron wall in a played world streaks down over a day (not done this round).

## 16. Idea bank stage one: steel, the Steel Spring and every wood (0.12.0)

Taran asked on 2026-10-20 for everything in the idea bank to be built, asking about each design fork rather than
picking defaults. DESIGN.md (Build phases, item 4) has the five stages and what is decided for the later ones; this is
the first. The design is in DESIGN.md under Materials ("Every wood", "Steel", "Steel Spring").

**Steel parts.** `KineticMaterial.STEEL`: 512 RPM, no load limit, 0.25 su per RPM of friction when clean, and it rusts
like iron (`rusts()` now stands for "only weathers when wet", and `Weathering.isIron` and the goggles' rust lines use
it, so steel rusts, runs rust down and is reported like iron). Every part comes in steel, in four stages and waxed,
on Steel Casing (`ModBlocks.STEEL_CASING`, a connected casing like Create's). `SpeedCap` raises Create's
`maxRotationSpeed` to 512 as a world loads (`raiseCreateSpeedCap`, on by default), and Create's shaft and cogs in
brass casing or a metal girder join the 128 RPM tag, since they are andesite parts too and would otherwise have been
free to run at 512. Items: coal coke as before, `cementation_pack`, `blister_steel`, `steel_ingot`, `steel_nugget`,
`steel_sheet`, with the steel ones under `forge:ingots/steel`, `forge:nuggets/steel` and `forge:plates/steel`.
Recipes: the pack is shapeless (four iron ingots, four coal coke, a clay ball), `firing/blister_steel` fires it at
Searing for 800 ticks into four blister steel, `pressing/steel_ingot` and `pressing/steel_sheet`, and
`item_application/steel_casing_from_log` and `_from_wood`.

**Every wood.** `WoodSpecies` names the eleven woods with their stripped log and whether they are fireproof, and
`KineticVariant` carries the wood of a wooden part, so the wooden shaft, gearbox, clutch and gearshift are registered
once per wood (`oak_shaft`, `crimson_gearbox` and so on) with the stripped log's sound and map colour; the tiered
blocks ask `KineticVariant.flammable()` whether they burn. `OldWoodenParts` remaps the old `wooden_*` blocks and items
to oak on load. `gen_assets.py` draws each wood's parts in colours taken from its planks (`PALETTES`), keeps oak's
textures pixel for pixel the old wooden ones, and keeps every older texture as it was (a texture's place in
`TEXTURE_STAGES` seeds its noise, so the new woods go at the end). The `mcremix:wooden_shafts` item tag lets the
bellows take any wood's shaft.

**Steel Spring.** `SteelSpringBlock` is an encased shaft with `WOUND` (0 to 4, the windows) and `POWERED` (let go);
`SteelSpringBlockEntity` is a `GeneratingKineticBlockEntity`:

- It counts its turns (`springTurns`, 64, fills it). Held, it winds while its shaft turns the way it was wound (or
  either way when slack), taking 8 su per RPM through `calculateStressApplied` and telling the network when that
  starts or stops; full or turned the other way it slips, with a click every four ticks, and takes nothing.
- Let go, it generates `-windDirection × releaseSpeed`, where `releaseSpeed` follows Hooke's law, the dial's value
  times how full it is, never below 1 RPM. It is worked out again every 10 ticks rather than every tick, so a big
  network is not redone each tick. Capacity is 8 su per RPM. Overstressed, it does not use up turns. While something
  else drives its shaft (`hasSource()`), it generates nothing, and it takes over once that stops.
- The dial is a Create value box on the four sides round its shaft (`SpringConstantBehaviour`, 1 to 512 RPM, default
  32). Comparators read 0 slack, 15 full, 1 to 14 between; the blockstate's `WOUND` steps at thirds.
- Rendering: a steel shaft through it (`SteelSpringRenderer`, and a Flywheel visual in `TieredKineticVisual`), in
  Create's gearshift model with the spring's side textures (`steel_spring_<0-4>_<off|on>`).

**Ponder.** `KineticScenes.steelSpring` (`kinetics/steel_spring`) and `HeatScenes.cementation` (`kiln/cementation`),
alongside `KineticScenes.steel` and `KineticScenes.woods` from earlier in this round. The spring's scene is under
Create's Kinetic Sources tag; the pack and blister steel are under Heat.

In game:

- [ ] Wooden parts in each wood look like that wood's planks, and cherry looks pink, not grey. Crimson and warped
      parts do not catch fire.
- [ ] A world from 0.11.1 with wooden parts in it loads them as oak parts, in place and in chests.
- [ ] A Steel Spring's windows show the coil moving in from the wall as it winds, and the redstone corners glow when
      it is let go. The dial shows on the sides round its shaft; the goggles show turns, state, constant, speed and
      time left.
- [ ] Wound by a hand crank, it clicks when full and the crank keeps turning. Let go with a lever it spins its shaft
      back, slowing; a stiff spring visibly drives a press faster than a soft one.
- [ ] The Ponder scenes for the spring, blister steel, steel parts and every wood play through with their text.

GameTests: `SteelTests` (6), `WoodTests` (4) and `SpringTests` (8) are new; the old count tests are now
`everyGearboxHasItsOwnBlockEntity` (35), `everyClutchAndGearshift` (35 and 35) and
`everyChainDriveHasItsOwnBlockEntity` (24 and 24), and the tests that used the wooden parts use a different wood each.

## 17. Idea bank stage two: heat-rated pipes, pressure boilers and the crucible (0.13.0)

Taran answered seventeen questions before this stage (project memory `idea-bank-stage2.md`); DESIGN.md has the design
under "Fluids, heat and the crucible".

**Heat ratings.** `FluidHeat` reads a fluid's heat from the `mcremix:heat/*` fluid tags (lava and the molten metals),
else from its temperature (up to 350 K Cold, 700 Warm, 1300 Hot, 1600 Searing, then Blazing), and a block's ceiling
from the `mcremix:fluid_ceiling/{cold,hot,searing}` block tags; an untagged block holds anything. `Overheating`
counts up while a part holds something hotter than its ceiling, shows glowing dust and smoke (flames for wood, cracks
for glass), and after 60 ticks breaks it as its `FluidPartMaterial.Failure` says: wood burns (crimson and warped char
and split), glass shatters, steel drops whole. `Spills` lets the contents out: a source per 1000 mB that has room, and
molten metal short of that as rough metal. The hooks are mixins on Create's `FluidTransportBehaviour.tick` (pipes,
pumps, valves), `SmartFluidTankBehaviour.tick` (spouts, drains) and `FluidTankBlockEntity.tick` (tanks, from the
controller; a bursting tank breaks every block).

**Pipes, pumps and tanks.** `ModFluidBlocks` registers per `FluidPartMaterial` (eleven woods, glass, steel)
`RatedPipeBlock` (Create's `FluidPipeBlock`), `RatedPumpBlock` (its `PumpBlock`) and `RatedTankBlock` (its
`FluidTankBlock`; each kind has its own block entity type so kinds never join: `VatBlockEntity` is never a boiler,
`SteelTankBlockEntity` boils as a `PressureBoilerData`). Glass pipes move a quarter as much (`FluidNetworkMixin`)
and creep a quarter as fast (`PipeConnectionMixin`), and `GlassPipeRenderer` shows the fluid on every open side.
`FluidPropagatorMixin` makes Create look for any `PumpBlock`, not only its own. Pump speeds are the usual
`mcremix:max_speed/*` tags (wooden pumps 64 with shear pins, `create:mechanical_pump` 256). Models are Create's:
blockstates point at Create's models and `FluidPartModels` wraps them in a `SpriteSwapModel` that moves each quad from
Create's copper sprite to the same spot on this mod's (`<material>_pipes`, `_pipes_connected`, `_pump`, and the eight
tank sprites per tank). `gen_assets.py` makes those by recolouring Create's textures, which it keeps as palettes in
`tools/create_fluid_textures.json` (Create is MIT licensed): each shade of Create's copper moves to the same place on
the material's palette, and glass pipes are clear between pale edges.

**Copper patina.** `CopperFluidBlockMixin` adds a `patina` property to exactly Create's `FluidPipeBlock`,
`GlassFluidPipeBlock`, `PumpBlock` and `FluidTankBlock`; `BlockMixin` gives them random ticks while they have further
to weather, and they weather by `Weathering`'s copper rules. Honeycomb waxes them (`HoneycombItemMixin`), an axe
scrapes (`PatinaEvents`), they drop as they were (`KeepPatinaModifier`), and a wrench swapping a pipe for a glass pipe
keeps the patina (`FluidPipeBlockMixin`, `GlassFluidPipeBlockMixin`). `FluidPartModels.weatheredCopper` swaps their
models onto `exposed_`, `weathered_` and `oxidized_` copies of Create's twelve copper sprites.

**Pressure boilers.** `PressureBoilerData` is Create's `BoilerData` at a level for every two tanks. Spare levels
(what heat, water and size allow beyond what the engines use) build pressure; a whistle vents it
(`WhistleBlockEntityMixin` makes it scream while venting), and without one the boiler warns and bursts at 1800 (one
spare level in 90 s): its tanks drop, the water goes, and `mcremix:scalding` damage hits everyone within four blocks.
`SteamEngineBlockEntityMixin` lets engines run on steel boilers.

**Molten metal.** `MoltenMetal` (seven metals, their heat, tint, ingot, nugget and block), `MoltenMetalType`,
`MoltenMetalFluid` (lava's pace outside the Nether) and `MoltenMetalBlock` (sets about fifteen seconds after it
lands), buckets, and `RoughMetalBlock` (`LAYERS` 1 to 8, its block entity holding the mB, dropping ingots and
nuggets). Water sets molten metal at once (`ModFluids.registerInteractions`). One grey animated texture is tinted per
metal. `steel_block` is new, with crafting both ways.

**Crucible.** `CrucibleBlock` (a `KineticBlock`, `FACING` towards the placer, `FORMED` for a 3x3x3) and
`CrucibleBlockEntity`; recipes `mcremix:melting` (`MeltingRecipe`: ingredient, fluid, heat defaulting to the fluid's,
time defaulting to 10 ticks per 9 mB) and `mcremix:alloying` (`AlloyingRecipe`: fluids and counted solids in, a fluid
out), cached per item in `CrucibleRecipes`. Every heat level above a recipe's halves its time; a big crucible works
every column at once. Tilt follows the shaft (a full turn is 90°, up to 105°), and it keeps
`retained(tilt)` of its capacity, pouring the rest at 15 mB a tick per column onto what is under the lip: another
crucible, a sand mold on a depot or belt (held there while it fills and sets), a fluid handler, or the ground through
`Spills`. `SandMoldItem` holds one metal; full, it sets for 40 ticks and breaks out (on a depot, a belt, in an
inventory or on the ground). `CrucibleRenderer` draws the tipping pot, the metals in layers, unmelted items and the
stream; its constants match the pot `gen_assets.py` models (`pot_elements`). `CrucibleArmPointType` lets the Mechanical
Arm drop things in. JEI: `MeltingCategory` and `AlloyingCategory`. Ponder: `CrucibleScenes.intro` (`crucible/intro`).

In game:

- [ ] Wooden, glass and steel pipes, pumps and tanks look like Create's in their material, join and rim as Create's
      do, and a vat or steel tank shows its connected texture when it grows. Glass pipes show the fluid inside.
- [ ] Lava in a wooden pipe glows, smokes and burns it out after about three seconds, spilling the lava; molten gold
      does the same to a glass or copper pipe but runs in steel. Crimson and warped pipes char without flames.
- [ ] Create's copper pipes, pumps and tanks weather to green over a day, take wax and lose it to an axe, and keep it
      when broken and placed again.
- [ ] A steel boiler with a whistle screams while it has spare steam; without one it hisses and then bursts.
- [ ] A crucible over a fed blaze burner melts copper and zinc into brass; a shaft turned a little pours an ingot's
      worth into a mold on a depot, which hisses and gives an ingot and sand. Spilt metal runs, burns and sets.
- [ ] 27 crucibles placed as a cube draw as one big pot and tip on the shafts at two side middles.
- [ ] JEI's Melting and Alloying tabs list the recipes; the crucible's Ponder scene plays through.

GameTests: `FluidPartTests` (9), `PatinaTests` (6), `PressureBoilerTests` (4) and `CrucibleTests` (8) are new.


## 18. Idea bank stage three: Power Grid, chemistry and aluminium (0.14.0)

Taran answered eighteen questions before this stage, then redesigned the electrolysis cell as an Electrolyser on a
basin or a vat (project memory `idea-bank-stage3.md` and `electrolysis-and-vats.md`); DESIGN.md has the design under
"Power Grid, chemistry and aluminium". Question 17, which aluminium parts arrive now, moved to another thread, so
0.14.0 keeps every kind.

**Power Grid is required.** `build.gradle` takes Create: Power Grid 0.6.2 and Architectury 9.2.14 from Modrinth as
`modImplementation` (no more `-Ppowergrid`), and `mods.toml` lists `powergrid` as mandatory. Power Grid's own recipes
are replaced under `data/powergrid/recipes`: steel in the motor (mechanical crafting) and the transformer core
(sequenced assembly), Bakelite in the blank circuit boards (cutting), the switches, button and socket, and ferric
chloride in place of its acid for etching. Its classes are compiled against directly now; the older heater lookup in
`PowerGridCompat` still reads temperatures at runtime.

**Chemicals.** `Chemical` registers coal tar, wood spirit, ferric chloride, caustic soda, bauxite liquor and salt water
as liquids (block, bucket, still and running textures) and chlorine and hydrogen as gases (no bucket; `GasBlock`
turns a placed gas into `Gases.escape` a tick later). `ChlorineCloud` is the entity let-out chlorine becomes (heavier
than air, two damage a second to anything that breathes, kills plants, `mcremix:chlorine` damage type). `SeaWater`
makes a bucket dipped in a biome tagged `mcremix:salt_water` (oceans and beaches) come up salt, and the
`OpenEndedPipeMixin` and `FluidDrainingBehaviourMixin` do the same for a pump through an open pipe end and a hose
pulley. Escaped gas from an open pipe end goes through `Gases` too.

**Furnace byproducts and hydrogen.** `FiringRecipe` takes an optional `byproduct` fluid (coking coal 50 mB of tar,
charring logs 50 mB of wood spirit), which goes into a 1,000 mB tank in `KilnBlockEntity`; what does not fit, or is the
other fluid, burns off with black smoke. Pipes take it from any side. The same pipe handler fills a 1,000 mB hydrogen
tank, burnt 100 mB per 160 ticks at Searing before any item fuel. `KilnCategory` shows the byproduct, `KilnHeatCategory`
lists hydrogen as Searing fuel.

**Aluminium.** `KineticMaterial.ALUMINIUM` (512 RPM, 8,192 su, no friction, never weathers) gives `KineticFamilies` one
of each part, with Aluminium Casing. `MoltenMetal.ALUMINIUM` melts Hot at 933 K. `AluminiumMelting` runs from the
`KineticBlockEntityMixin` tick beside `KineticLimits`: a part next to anything Hot (lava, fire, a lit Furnace, a Blaze
Burner, molten metal) counts up for 100 ticks, glowing and dripping, then melts and its metal runs down to set as rough
aluminium. The settling, firing and splitting chain is data: `splashing/red_sand` (bauxite 25%), `mixing/bauxite_liquor`
(heated), `settling/aluminium_hydroxide`, `firing/alumina` (Searing), `electrolysis/alumina` and
`electrolysis/salt_water`, and red mud bricks with stairs, slab and wall.

**Heat sinks.** `HeatSinkBlock` faces its base onto the block clicked; `HeatSinkBlockEntity` keeps its own
temperature (2 J per degree) and each tick moves 20 W per degree between itself and the device under its base,
through Power Grid's thermal behaviour (`ThermalBehaviourAccessor`), and sheds 2 W per degree above the air, more with
a fan blowing through it.

**Electrolysis.** `ElectrolyserBlock` (Power Grid's `DirectionalElectricBlock`, facing the vessel, its model drawn
facing down and turned by `DownModelShapes`) and `ElectrolyserBlockEntity`, a Power Grid electric block entity with two terminals (0 is +,
1 is -). `buildCircuit` puts a `Cell` between them: Power Grid's `PNJunctionWire` (saturation 1e-7 A, ideality 8.5,
so about 4 V to start) with 0.02 Ω of melt, and a contact resistance. `Cell` overrides `pnLim` with SPICE's junction
step limit; Power Grid's own holds the junction at its critical voltage whenever a Newton step crosses it, and two
cells in series then never settled (2 A, 37 A, 0.2 A, round every six ticks). The circuit closes only while both
electrodes are in and there is something to split with room for the results. Each tick its current goes as charge to
the recipe (`ElectrolysisRecipe`, a set charge a batch), and its power burns the electrodes (`ANODE_LIFE` 12 kJ, the
cathode a tenth as fast); `CarbonElectrodeItem` keeps its wear as a bar. Past `RATED_POWER` (600 W) it heats as Power
Grid devices do. On a basin, `BasinElectrolysis` runs the recipe and lets its gases go over the rim (`Gases`); on a
vat's side it asks the vat for work.

**Settling and vats.** `SettlingRecipe` (`mcremix:settling`) runs in a basin with no heat under it and no mixer or press
over it (`BasinSettling`, from `BasinBlockEntityMixin` at every return of the basin's tick, since the tick returns early
whenever its contents are unchanged). `Vat`, held by the controller of Create's tank through `FluidTankBlockEntityMixin`
(`VatHolder`), checks for a 1-3 wide, 1-5 high tank on a full layer of andesite scaffolding, keeps three product tanks
of 2,000 mB per tank block and nine item slots, runs up to 16 batches at once, hands gases out first, and pushes items
into inventories beside or under the scaffolding. `FluidTankBlockMixin` breaks the vat up before Create splits the
tank. Wooden tanks keep their `*_vat` ids but are named Oak Tank and so on (`WoodenTankBlockEntity`).

**JEI and Ponder.** `SettlingCategory` and `ElectrolysisCategory` lay basin recipes out with `BasinSlots`. Ponder:
`TarScenes.byproducts` and `.bakelite`, `HeatSinkScenes.intro`, `ElectrolysisScenes.basin` and `.vat` (Power Grid's
`PowerGridSceneBuilder` draws the wires). Nothing in the electrolysis scenes is simulated.

**Tools and armour in the crucible**, from the crucible thread's patch: `gen_assets.py` writes 40 melting recipes
(`gear_melting()`, 45 mB a crafted ingot), and the crucible's tooltip says so.

In game:

- [ ] Coking coal fills the Furnace's tank with tar; a pipe draws it off; a full tank smokes black at the chimney.
- [ ] A press over a heated basin with tar and wood spirit makes Bakelite; Power Grid's recipes in JEI show steel,
      Bakelite and ferric chloride.
- [ ] A bucket dipped in the sea comes up salt water, and inland plain water.
- [ ] An Electrolyser on a basin of salt water, wired through a transformer, fizzes, and a green cloud forms over the
      basin that hurts and kills grass; goggles show volts, amps, temperature and electrodes.
- [ ] Wired straight across a generator, an Electrolyser heats up and overheats.
- [ ] A 2x2 vat on scaffolding with two Electrolysers in series fills with chlorine and hydrogen for pipes, and settles
      liquor into aluminium hydroxide that comes out into a chest by the scaffolding.
- [ ] Hydrogen piped into a Furnace burns it Searing; hydrogen let out of an open pipe just hisses.
- [ ] Aluminium parts beside lava glow, drip and melt into rough aluminium; a heat sink on a hot Power Grid device
      cools it, more with a fan.
- [ ] The tar, Bakelite, heat sink and both electrolysis Ponder scenes play through; JEI shows the Settling and
      Electrolysis tabs.

GameTests: `CoalTarTests` (4), `PowerGridRecipeTests` (3), `ChlorineTests` (3), `SeaWaterTests` (5), `AluminaTests` (3),
`HeatSinkTests` (1) and `ElectrolysisTests` (13) are new, with `aluminiumCarries512WithNoDrag` and
`aluminiumBreaksUnderHeavyLoad` in `SteelTests` and `gearMeltsIntoHalfItsMetal` in `CrucibleTests`.

## 19. Friction points, part 1 (0.15.0)

Taran's redesign of Create's kinetics (project memory `friction-points.md`, `machine-tiers.md` and
`friction-cooling.md`), built in three parts: this one (friction points, brackets, casings, brass and load limits),
then machine tiers with fitted drill bits and saw blades, then heat and cooling. DESIGN.md has it under "Friction
points (0.15.0)".

**What holds what.** `FrictionPoints` decides. A bare shaft or cog (anything extending Create's
`AbstractSimpleShaftBlock`, from any mod) needs a friction point within its material's span along its axis
(`KineticMaterial.span`: wood and brass 1, andesite, copper and iron 2, steel and aluminium 3), counted through the bare
parts between. A friction point is anything that `hasShaftTowards` the part and is not bare itself: machines,
gearboxes, clutches, gearshifts, chain drives, encased parts, blocks in `mcremix:friction_points` (the Steel Spring),
and a bare part with a bracket bolted to a solid face. Power sources hold nothing (`GeneratingKineticBlockEntity`,
apart from mechanical bearings that are not windmills), and nor do belts, gauges and `mcremix:holds_no_shafts` (the
flywheel). The edge of the loaded world counts as held. `ShaftSupport` refuses a placement (`BlockItemMixin.canPlace`,
and `onPlace` for Create's placement helper), checks again whenever something beside a part changes
(`BlockStateBaseMixin`), and drops parts that lose what held them. `frictionPoints` in the server config turns it off.

**Brackets.** `TieredBracketBlock` is Create's bracket in every wood, brass, copper, iron, steel and aluminium; copper,
iron and steel come in every weathering stage, waxed or not. `Brackets` fits one only where its plate can bolt to a
solid face (`BracketBlockItemMixin`, and from the offhand as a part is placed), drops it when that block goes, and
weathers it on its part. `BracketedBlockEntityBehaviourMixin` tells the network whenever a bracket changes, and
`PartSwaps` (with `BlockStateBaseMixin` and `LevelMixin`) keeps a bracket on a part whose block only weathers or is
waxed or scraped.

**Casings.** For each `EncasingCasing` (andesite, brass, copper, Industrial Iron, steel, aluminium), `EncasedParts`
registers an encased shaft, cog and large cog (`TieredEncasedShaftBlock`, `TieredEncasedCogwheelBlock`) whose
`EncasedPartBlockEntity` keeps the part inside as `InnerPart`; Create's own andesite parts keep Create's encased blocks
in andesite and brass casing. The casing is never used up, breaking an encased part drops the part inside, and a
sneaking wrench takes the casing off. `EncasedPartRenderer` and `EncasedPartVisual` draw the inner part in its own
material, `EncasedPartTextures` joins casings up.

**Limits.** `KineticMaterials` gives every kinetic block a material: this mod's from the block, Create's and other
mods' from the `mcremix:kinetic_material/*` block tags (Create's andesite machines are andesite, its brass-cased blocks
brass, its pump copper). Top speed applies only at friction points (`FrictionPoints.limitsFor`: the lower of part and
bracket or casing, or a machine's own); load limits apply to every part, against its network's stress.
`KineticLimits.tick`, from `KineticBlockEntityMixin`, grinds a friction point past its top speed for
`overloadGraceTicks` (60) and wobbles a part past its load for `loadGraceTicks` (20), then breaks it (`snap`, or
`snapHolder` for a bracket or casing, leaving the part to stand or drop). The wobble is sent to clients
(`McRemixWobble`) and drawn as a tilted spin by `RotatingInstanceMixin` (Flywheel) and `KineticBlockEntityRendererMixin`
(Create's renderers, used with Flywheel off and in Ponder), both through `client/Wobble`. Weathered friction points draw
0.0625, 0.125 and 0.25 su per RPM by stage on top of their material's own friction.

**Brass** (96 RPM, 3,072 su, never tarnishes) has a shaft, cog, large cog, bracket, gearbox, clutch, gearshift and chain
drives. **Aluminium** friction points need `mcremix:polyethylene`, empty until stage 4: the bracket and Aluminium
Casing take it, and its gearbox, clutch, gearshift and chain drives are built on the casing.

**Goggles.** `FrictionGoggles` adds lines to every kinetic block with a material: material and weathering, what holds
it or what it holds, friction, top speed, load limit, and what is giving way.

**Ponder.** `FrictionPointScenes` (friction points, brackets, casings in every material, wood as a fuse), with
`PonderParts` showing brackets, casings, wobbles and drops through block entity data, since Ponder worlds run no game
rules. `KineticScenes` reworks the materials, steel, woods, gearbox, clutch and chain drive scenes; the shear pin scene
is gone; the Furnace basin and byproducts scenes hold their cogs with an encased cog and a bracket.

**0.14.0 crash.** `ChemicalFluidType.initializeClient` read its chemical before its constructor had set it (Forge calls
it from `FluidType`'s constructor), so every client crashed at start-up; it reads it only when asked now.

**Dev client.** Power Grid's `LevelEntitiesAccessor` mixin clashes with the official name of `Level.getEntities()` in a
dev environment only, so `runClient` crashed on joining a world with an `IllegalAccessError`. `dev/accesstransformer.cfg`
(dev only, nothing in the jar) makes both methods public. With no screen, run it under Xvfb:
`Xvfb :99 -screen 0 1280x720x24 &` and `DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe ./gradlew runClient`,
driven by xdotool (`apt-get update && apt-get install -y xdotool`) and screenshotted with ImageMagick's
`import -window root`. On that software renderer, Flywheel's default `indirect` backend sometimes leaves turning shafts
undrawn from some camera spots, Create's own shafts included; `/flywheel backend flywheel:instancing` draws everything.

In game:

- [x] A bare shaft out of reach of any friction point is refused with a message above the hotbar. With a bracket in the
      offhand it goes on with the bracket bolted to the floor; where that bracket has nothing to bolt to, the message
      says so.
- [x] Shafts in every material run in brackets of their own material, and copper and iron brackets show every
      weathering stage.
- [x] Casings in every material show the part inside; goggles name the casing, the part held, its friction, top speed
      and load limit.
- [x] Brass shafts and cogs look like clockwork, three small cogs meshing with a large one.
- [x] Five presses on oak shafts at 64 RPM (2,560 su against oak's 2,048): the oak shafts wobble, goggles say they are
      wobbling loose, and one breaks off as an item, which takes the load off the rest.
- [x] An oak bracket at 96 RPM grinds and smokes, cracks, then gives way, and the shaft it held drops; a copper one
      beside it at 96 RPM runs on.
- [x] The friction points, brackets, casings, wood fuse, materials, steel, Furnace basin and byproducts Ponder scenes
      play through.

GameTests: `FrictionPointTests` (11) is new. Tests that expected wood to snap when a network was overstressed now
expect it to give way under load (`woodIsTheFuseUnderLoad`, `woodenGearboxIsTheFuseUnderLoad`,
`woodenClutchAndGearshiftAreFusesUnderLoad`), speed limits to hold at friction points
(`frictionPointsGrindAboveTheirSpeedLimit`, `everyWoodenFrictionPointGrindsAbove64Rpm`), and Create's brass encased
shaft to be brass (`brassEncasedShaftsTakeTheBrassLimit`). Test lines are built with brackets (`GT.bracket`,
`GT.bracketedX`).

## 19a. Brackets on their own (0.15.1)

Taran asked on 2026-10-22 for brackets that go down on their own, with a shaft placed into one, instead of only
clipping onto a placed shaft. Clipping on still works, and so does a bracket in the offhand.

**Standing brackets.** Create never places its brackets as blocks: `BracketBlockItem.useOn` fails on anything without a
bracket behaviour. `BracketBlockItemMixin` now places the bracket as a block there (`Brackets.placeStanding`), and
`BlockItemMixin` gives it its state at `getPlacementState` (`Brackets.placementState`): the foot against the face
clicked, or the first solid side in the order the player looks; the shaft lined up with a part pointing at it
(Create's `RotatedPillarKineticBlock.getPreferredAxis`) or else the way the player looks. With nothing solid to bolt
to it is refused with the 0.15.0 message. `Brackets.shaftAxis` reads the shaft's axis back from Create's
`FACING` and `AXIS_ALONG_FIRST_COORDINATE`, and `Brackets.standing` makes a state from a foot and an axis.

`BlockStateBaseMixin` gives a standing bracket what a block needs and Create's bracket never had: `canSurvive` (bolted
to a sturdy centre face at its foot), `updateShape` (air once its foot's block goes, so it drops through its loot
table), `getShape` (its plate and upright, two of each for a cog bracket, built from Create's model in `Brackets`),
and `canBeReplaced` with a shaft or cog in hand. Create's brackets can occlude, so without the shape they would have
culled the faces of the blocks around them. `WrenchableDirectionalBlockMixin` makes a wrench turn a standing bracket a
quarter turn on its plate (Create's turn would swing its foot off the block). `Brackets.registerMovementChecks` makes
a standing bracket attached to its foot's block and brittle, like a torch, for contraptions.

**Parts into brackets.** A shaft or cog used on a standing bracket, or on the floor in front of one, replaces it.
`BlockItemMixin` lays the part along the bracket whatever way the player looks; `FrictionPoints.isHeld` counts a
bolted standing bracket at the spot as holding a part along its axis (`Brackets.holdsPlaced`), so the placement is
allowed; and `ShaftSupport.onPlace` sees the bracket in the replaced block and fits it to the new part
(`Brackets.fitFromStanding`, Create's `getSuitableBracket`, so a cog gets a cog's bracket). Anything else that ends
up replacing one drops it. Breaking a part in a bracket drops both, as in 0.15.0 (Taran's call on a card).

**Fixed from 0.15.0.** A held cog skipped Create's own rule against cogs that clash (no large cog beside another cog
in its plane): `canSurvive` for a bare part returned only whether it was held. Now an unheld part is refused and a
held one still asks its block, and the offhand-bracket allowance in `BlockItemMixin.canPlace` applies only where the
block itself would stand (`heldCogsKeepCreatesRules`).

**Ponder.** The brackets scene now puts two brackets down on the floor, places copper shafts into them, then shows the
rest of the line; clipping onto a placed part is shown on the post.

In game:

- [x] A copper bracket used on the floor stands on it, its shaft the way the player looks, with an outline that fits
      it; Create's metal bracket used on a wall stands against it, and the wall's face is still drawn around the plate.
- [x] A copper shaft and a copper cog placed into floor brackets lie along them, the cog in a cog's bracket.
- [x] A wrench turns the wall bracket on its plate, and a shaft placed into it stands upright.
- [x] The brackets Ponder scene plays through.

GameTests: `bracketsGoDownOnTheirOwn`, `aPartPlacedIntoABracketTakesIt` and `heldCogsKeepCreatesRules` are new in
`FrictionPointTests`.

## 20. Idea bank stage four: plastics, the Steel Furnace and PVC pipes (0.16.0)

Taran answered seventeen questions before this stage, then redesigned its chemistry in words and answered 27 more
cards on that, on mixers fitted to vats, on fluid fuel and on lighting furnaces (project memory `idea-bank-stage4.md`,
`stage4-redesign.md`, `vat-mixers-and-steel-furnace-fuel.md` and `furnace-lighting.md`; the numbers picked without a
card are in `stage4-build-choices.md`). DESIGN.md has the design under "Plastics, the Steel Furnace and PVC pipes".
Built in a copy of 0.15.0, then rebased onto the friction thread's 0.15.1; the one conflict was in `BlockItemMixin`,
where 0.15.1's bracket placement and this stage's vat form both hook block placement, and both are kept.

**Chemicals.** `Chemical` adds ethanol, ethylene dichloride, vinyl chloride and hydrochloric acid as liquids and
ethylene, hydrogen chloride and pressurised steam as gases (steam has no bucket). Escaped gas goes through `Gases`
to a `GasCloud`: the 0.14.0 `ChlorineCloud` now shares that base with `EthyleneCloud` (ripens each crop under it a
stage, once per cloud), `VinylChlorideHaze` (nausea for ten seconds after the last breath) and `HydrogenChlorideMist`
(weathers the iron and copper blocks under it a stage, once per mist, through `Weathering`). A cloud of the same gas
let loose within 3 blocks joins it.

**Lighting.** `KilnBlockEntity` keeps a `lit` flag (and the block state `lit`). `tickFire` burns the firebox only while
it is lit, whatever there is to fire and however hot the block below is, and `goOut` when the fuel is gone; the old
"burn only when it is worth it" checks for boilers, basins and bellows are gone. `KilnBlock.use` lights it with
anything in `mcremix:furnace_lighters` (flint and steel, fire charge) and puts it out with anything that can
`SHOVEL_DIG`, through `light()` and `douse()`, so Deployers do both. Its block state now changes through
`updateState`, with `UPDATE_CLIENTS` only: Create's pipes take a neighbour update to mean their pipework changed and
start their flows over, so every heat change used to cut off a pump feeding the furnace.

**The Steel Furnace.** `SteelFurnaceBlock` extends the Furnace's block; `SteelFurnaceBlock.upgrade` swaps a Furnace for
one when Steel Casing is used on it, keeping the block entity's data, then `cased()` throws the solid fuel out and puts
the fire out. `SteelFurnaceBlockEntity` extends `KilnBlockEntity` and turns off solid fuel, heat from below
(`sealed()`) and bellows. Fuel comes in through a fluid handler on its bottom face only: it counts what came over the
last `FLOW_WINDOW` (20) ticks, and `SteelFurnaceFuels` turns that flow into a heat (each fuel's `heatPerMb` and
ceiling; a level needs 1, 2, 4 or 8 heat a tick). Lit, it takes everything and loses what is past the ceiling; unlit,
gases are let go through `Gases` and liquids gather in a 1,000 mB pool that `Spills` pours out of the front as a
fluid block, and the pool refuses more (so the pipe backs up) when there is nowhere to pour. Its front, sides and top
take fluids for `SteelFurnaceRecipe` (`mcremix:steel_furnace`: an ingredient fluid, an optional catalyst item lying in
the chamber that wears by `catalyst_lasts` mB, a heat, and up to two fluid results) into a 4,000 mB feed tank, and
give its results from two 4,000 mB tanks. The client draws fuel escaping from the front and black smoke when it is
fed too fast, from the synced `Escaping` and `Flow`.

**The Spark Plug.** `SparkPlugBlock` is a Power Grid `DirectionalElectricBlock` that only stands against a Furnace's
side or back (`canSurvive`), drawn screwed into the block under it and turned by `DownModelShapes` as the Electrolyser
is. `SparkPlugBlockEntity` puts a switched 100 kΩ resistor across its two terminals: it closes at 900 V and opens below
800, and while closed it lights the furnace whenever `canLight()`. `client/SparkPlugEffects` plays Power Grid's spark
sound and throws sparks at the gap while it conducts.

**Basins and vats.** `BasinVent` (from `BasinBlockEntityMixin`) lets gas in a basin go into the air once a second,
and the basin's fluid handler takes gas only to let it go. `FermentingRecipe` (`mcremix:fermenting`) runs in
`BasinSettling` beside settling, and in a vat a batch for every bucket. `Vat` holds up to `LAYERS` (4) fluids: the
tank's own plus three more in its `Layers` list, sorted by density for the renderer (`VatLayersRenderer`, through
`FluidTankRendererMixin`, only for two or more). `Vat.mixing` runs `VatMixingRecipe` (`mcremix:vat_mixing`) and
Create's mixing recipes that are wet and need no heat while a fitted mixer turns, and nothing settles or ferments then.
The 0.14.0 basin recipe for ferric chloride is a vat mixing recipe now.

**Mixers on vats.** `VatMixerBlock` is a mixer's vat form, one block per mixer (`ModFluidBlocks.registerVatMixer`;
only Create's andesite mixer has one so far, fitting wooden tanks). `BlockItemMixin.mcremix$vatForm` places it when a
mixer is used on a vat's side and the vat is of the mixer's material, and tells the player which vats it fits when
not; sneaking skips it. It drops its mixer, takes the mixer's stress and minimum speed, and draws as a half slab with
a shaft (`VatMixerRenderer` draws the back half of the shaft). `VatMixerBlockEntity` stirs `BATCHES` (4) at a time,
each stir taking as long as Create's mixer over a basin at that speed, less its head's travel.

**The Pressurizer.** `PressurizerBlock` (a Create kinetic block, shaft on one horizontal axis) and
`PressurizerBlockEntity` (stress `IMPACT` 32 su per RPM, a 1,000 mB feed tank and a 1,000 mB output tank, items in an
output slot). `PressurizingRecipe` (`mcremix:pressurizing`) has a `min_speed`, a `heat` and a time at that speed,
halved for each doubling; pressurised steam runs every tick, as much as the speed allows. `heatUnder` reads the block
below through `HeatSources`, and a Furnace or Steel Furnace there by its chamber's heat. `PressureBoilerData` takes
steam piped into a steel boiler, samples it as Create samples water (every 5 ticks, the most of the last ten samples)
and turns every `STEAM_PER_LEVEL` (10) mB a tick into a level of both heat and water, up to 18.
`client/PressurizerRenderer` draws its shaft when Flywheel is off and in Ponder.

**PVC pipes.** `PvcPipeBlock` (with `PvcPipeBlockEntity` and its Create `FluidTransportBehaviour`) lies on one face of the
block it rests on; `PvcPipes` works out its joints (along the face, inside corners, outside corners through a
`PvcCornerBlock` placed in the air by the edge, into the block below if it holds fluid, and risers to pumps, tanks,
basins and Create's pipes) and wrench cuts. `PvcGeometry` builds the shapes, and `client/PvcPipeModel` the baked
model from the same boxes. `PumpBlockEntityMixin` and `FluidPropagatorMixin` count a pump's reach in half-blocks, a PVC
pipe one and any other pipe two, so pumps reach twice as far through PVC and exactly as far as before through
Create's. PVC is in `mcremix:fluid_ceiling/cold`, and past it `Overheating` makes it sag (`Failure.SAGS`).

**Acid.** `AcidBlock` is hydrochloric acid in the world: every weathered block it touches goes back to bare metal
(`Weathering.bare`: vanilla's, Create's and this mod's copper and iron, and Immersive Weathering's iron, waxed blocks
excepted), and it soaks away after `SOAK` (40) ticks. `gen_assets.py` writes a `create:filling` recipe for each
weathered item, 100 mB of acid back to its bare form.

**Items and recipes.** Polyethylene Pellets, Polyethylene Bushing (in `mcremix:polyethylene`), PVC Resin, PVC Sheet
(pressed from resin) and PVC Pipe (three sheets make eight); the Steel Furnace (a Furnace and Steel Casing), the Spark
Plug (copper ingot, Bakelite, iron ingot), the Pressurizer (steel shaft, two steel plates, a steel tank, steel casing),
`electrolysis/hydrogen_chloride`, and Power Grid's integrated circuit (`data/powergrid/recipes/mechanical_crafting`)
taking pellets. `PressurizingRecipe` and `SteelFurnaceRecipe` say they take a time (`canSpecifyDuration`) and
`VatMixingRecipe` up to `Vat.LAYERS` fluids, or Create warns about each of those recipes at start-up.

**JEI.** `StandingCategory` is the shared layout of `SettlingCategory` and the new `FermentingCategory`;
`SteelFurnaceCategory`, `SteelFurnaceFuelCategory` (mB a tick for each heat), `VatMixingCategory` and
`PressurizingCategory` are new, and `KilnHeatCategory` no longer lists hydrogen. A dev client found the fuel rates and
the steam line cut short, so the Steel Furnace Fuel and Pressurizing tabs are 140 wide, and the Vat Mixing note is
"Stirred in a vat", its tooltip saying the rest.

**Ponder.** `SparkPlugScenes`, `SteelFurnaceScenes`, `VatMixerScenes` and `PressurizerScenes` are new, with their
schematics written by `gen_stage4_ponder()` in `gen_assets.py`. The Furnace, boiler and basin scenes light their fuel
with flint and steel, and `HeatScenes.setKiln` draws a Ponder furnace burning its own fuel as lit. Nothing in the new
scenes is simulated: the furnaces, vat and Pressurizer are set through their saved data, and the spark plug's sparks
are particles, since its sound would loop in Ponder.

**Two older bugs, found in game.** Create's connected textures move a quad's corners onto the connected sprite but
leave the quad naming the plain one, so `SpriteSwapModel` (0.13.0) drew a wooden or steel tank joined into a bigger
one, and weathered copper ones, from whatever lay beside its sprite in the atlas: dark, or see-through. It goes by
where a quad's corners lie now. And `FluidTankBlockEntityMixin` (0.14.0) saved and loaded a vat at the tail of Create's
tank `write` and `read`, which return early unless they are writing for or reading from a client, so a vat's data only
ever went to players: a reload lost everything but the tank's own fluid (its other layers, what it had made, the items
waiting in it, its charge), and Ponder, which loads a block entity the same way, never showed a vat's layers. Both
hooks run at every return now.

In game, checked in a dev client (2026-10-22):

- [x] The Steel Furnace and its chimney, the Spark Plug, the Pressurizer and Create's mixer in its vat form look right
      placed in a world, and PVC pipes lie along a floor, up a wall round an inside corner and over a step's outside
      corner.
- [x] An Oak Tank vat joined from eight tanks draws its windows properly, and filled with ferric chloride, chlorine and
      ethylene (by `/data`) it shows them in layers through its windows, still there after the world is saved and
      loaded again.
- [x] The Furnace's lighting scene and the Spark Plug, Steel Furnace, vat mixer and Pressurizer scenes play through.
- [x] JEI shows the Fermenting, Steel Furnace, Steel Furnace Fuel (every fuel's rates in full), Vat Mixing and
      Pressurizing tabs.

Covered by GameTests, not played by hand:

- [ ] Fuel in a Furnace waits; flint and steel lights it; it burns with nothing to fire until the fuel is gone; a
      shovel puts it out and leaves the fuel; a Deployer with flint and steel lights it.
- [ ] Steel Casing used on a lit Furnace makes a Steel Furnace, its fuel popping out.
- [ ] Coal tar pumped into an unlit Steel Furnace pours out of the front; lit, the pump's speed sets its heat, and
      faster than Searing it smokes black.
- [ ] A Spark Plug on a Furnace's side, wired through a transformer to about 1,000 V, sparks and lights it.
- [ ] Sugar in water ferments in a basin; ethanol over alumina in a Steel Furnace gives ethylene; a Pressurizer at 512
      RPM over a blaze burner makes pellets; a press over a heated basin makes a bushing.
- [ ] Create's mixer used on a wooden vat stirs chlorine and ethylene into ethylene dichloride.
- [ ] PVC pipes rise to a pump and carry water further than Create's pipes; lava in them makes them sag and burst.
- [ ] Acid poured on rusted iron strips it; hydrogen chloride let loose rusts the iron under it.

GameTests: `SteelFurnaceTests` (7), `VatTests` (8, one of them `aVatKeepsItsLayersThroughASave` for the save bug), `PlasticsTests` (5), `PressurizerTests` (5), `PvcPipeTests` (3),
`SparkPlugTests` (3) and `AcidTests` (2) are new, with `aFurnaceBurnsOnlyOnceLit` in `KilnTests`.
`aluminiumFrictionPointsWaitForPolyethylene` became `aluminiumFrictionPointsTakePolyethylene`, crafting the casing
and bracket with a bushing, and `hydrogenIsFurnaceFuel` is gone. Tests that fuel a Furnace light it first
(`KilnTests.lit`), and the boiler and basin tests expect a lit furnace to burn whether or not there is work.

## 21. Friction points, part 2: machine tiers (0.17.0)

Part 2 of Taran's friction redesign (project memory `machine-tiers.md`, cards in `machine-tiers-cards.md`): machines
in copper, iron, steel and aluminium, fitted drill bits and saw blades, copper and steel vat mixers, and wooden movers.
DESIGN.md has it under "Machine tiers (0.17.0)", "Drill bits and saw blades" and "Wooden movers". Built on 0.16.0,
which the stage four thread wrote back first; part 3 (heat and cooling) is next.

**Machine tiers.** `MachineKind` names the nine machines with Create's id, base material (andesite, brass for the
crafter and arm) and Create's entry. `ModMachines` registers each kind in `MachineTiers.TIERS` (copper, iron, steel,
aluminium) as a subclass of Create's block (`TieredPressBlock`, `TieredMixerBlock`, `TieredMillstoneBlock`,
`TieredFanBlock`, `TieredSawBlock`, `TieredDrillBlock`, `TieredDeployerBlock`, `TieredCrafterBlock`, `TieredArmBlock`),
each adding `Patina.PROPERTY` and using one block entity type per kind with Create's block entity classes, renderers and
visuals. `MachineTiers` maps kind and material to a block (Create's for the base material) and back. A tier is a
`TieredMachine`, which is a `MachineBody` (material, friction, weathering) and a `CreateStandIn`.

**Create takes them for its own.** Create asks its registry entries whether a block or item is one of its machines
(`AllBlocks.X.has(state)`, `isIn(stack)`, `is(item)`) all over: chutes about fans, arms about what they reach,
crafter grids, covers and unpacking, deployers, placement helpers, contraptions and schematics. `BlockEntryMixin` and
`ItemProviderEntryMixin` answer yes for anything whose block is a `CreateStandIn` for that entry. That replaced this
mod's own saw arm point, drill and saw placement helpers and movement checks; `ModArmPoints` keeps only what Create
cannot know.

**Limits and weathering.** `KineticMaterials.of` reads a `MachineBody`'s material; Create's machines are andesite or
brass by tag. `FrictionPoints.limitsFor` caps a machine at its own material's top speed, and
`MachineTiers.isCrushingWheel` makes Create's crushing wheel no friction point (`mcremix:holds_no_shafts`) with no load
limit but still capped at andesite's 128 RPM. `FrictionPoints.friction` adds the material's friction and the weathering
stage's; `Weathering` and `Patina` weather, wax, scrape and drop machines as they do parts (iron and steel only when
wet).

**Casing swaps.** `CasingSwaps` takes a casing used on a placed machine (`PlayerInteractEvent.RightClickBlock`, which
Create's deployer fires too) and calls `swap`: the block entity's data minus its network keys is saved, the block entity
removed so nothing drops, the new tier set with the old state's properties (patina reset) and the data loaded back.
The old casing pops out of the clicked face. A deployer's front and a crafter's front are left to Create.

**Bits and blades.** `DrillBits` and `SawBlades` are items; `DrillBlockEntityMixin` and `SawBlockEntityMixin` give every
drill and saw, Create's included, a fitted one (`FittedBits`, `FittedBlade`, saved and synced through
`BlockBreakingKineticBlockEntityMixin`, iron by default and not written then). `Fittings` fits them on use (players and
deployers) and pops the old ones out. `KeepFittingsModifier`, a global loot modifier, puts non-iron bits or blades in the
dropped item's `BlockEntityTag`, and the tooltip names them. On contraptions, `BlockBreakingMovementBehaviourMixin`
cuts with the bits in the block's data and `ContraptionColliderMixin` stops a piston or gantry at a block they cannot
cut. `TieredDrillVisual`, `TieredDrillRenderer` and `TieredSawRenderer` (Create's, MIT, drawing the fitted head or
blade) stand in for Create's on every drill and saw; `Revisualize` rebuilds a Flywheel visual when only data changed.
The stone, golden and diamond drills and saws are gone, with no conversion (Taran starts a new world).

**Looks.** `tools/create_machine_textures.json` stores Create's andesite and brass machine textures as palettes; the
generator recolours them into each tier's casing and weathering stage, and writes Create's models with those textures,
Create's blockstates with a model per patina, names, loot and Create's recipes with the tier's casing. Partials that
move are tiered through `ModPartialModels.machinePart`: the arm (`ArmVisualMixin`, `ArmRendererMixin`), the crafter's
lid, arrow and belt (`MechanicalCrafterRendererMixin`), and the drill head's collar. `TieredCrafterCTBehaviour` joins a
row of tiered crafters as Create's join.

**Vat mixers.** Stage four's `VatMixerBlock` is a `MachineBody` of its mixer's material; `ModFluidBlocks.registerVatMixer`
adds copper and steel forms, which fit only copper and steel vats.

**Wooden movers.** `MoverKind` names the bearing, piston, sticky piston, pole, head, gantry carriage, gantry shaft and
rope pulley with Create's entries; `ModMovers` registers each in every `WoodSpecies` as a subclass of Create's block
(`WoodenBearingBlock` and so on), each a `WoodenMover` (a `MachineBody` of wood and a `CreateStandIn`), so Create's
`has` checks take them too. Those that turn take Create's stress impact and are wooden friction points. Create builds
some of their states itself, so `PistonContraptionMixin` swaps the head and pole a piston pushes out for its wood's,
`MechanicalPistonBlockMixin` makes slime give its wood's sticky piston, `WoodenPistonHeadBlock` picks its wood's pole,
and `WoodenGantryShaftBlock.onPlace` checks its own block where Create checks for its gantry shaft. Rendering swaps
Create's shaft, half shaft, bearing top, gantry cogs and gantry shaft models for the wood's
(`ModPartialModels.moverModel`): with Flywheel in `SingleAxisRotatingVisualMixin`, `OrientedRotatingVisualMixin`,
`BearingVisualMixin`, `GantryCarriageVisualMixin` and `StabilizedBearingVisualMixin`; without it in
`KineticBlockEntityRendererMixin`, `BearingRendererMixin`, `GantryCarriageRendererMixin` and
`StabilizedBearingMovementBehaviourMixin`. Two known gaps: a wooden piston's hidden pole (the one inside the piston
while extended) comes back in the piston's wood after a cycle, and picking Create's rope or magnet in creative gives
Create's rope pulley.

**Ponder and JEI.** `MachineScenes.tiers` (a press of each material: top speeds, the andesite one breaking, a casing
swap, weathering and wax) is on every machine of every material, Create's included; every tier also gets Create's own
scenes for its machine, and drills and saws the bits and blades scenes. Wooden movers get Create's mover scenes. JEI lists
every tier as a catalyst for its machine's tabs.

In game (dev client under Xvfb, section 19):

- [x] Wooden movers draw in their wood with Flywheel's instancing backend and with Flywheel off: an oak piston on
      spruce poles pushing a birch bearing (the bearing's top drawn in birch on the move), an oak carriage riding spruce
      and Create's gantry shafts with wooden cogs, a jungle rope pulley letting down Create's rope, and an oak bearing
      turning a plank once assembled. Placed with commands and kept through a save and reload.
- [x] Ponder opens for a wooden piston and gantry carriage with Create's scenes, the machine materials scene plays
      through for a copper press, and Create's press lists it after its own scenes.

Covered by GameTests, not played by hand:

- [ ] Tiered fans blow through chutes, crafters of any tier work together, arms reach every tier, tiered deployers reach
      and place alongside Create's.
- [ ] Machines weather by their material, wax and scrape, top out at their material and draw its friction; an andesite
      press breaks past 128 RPM.
- [ ] A casing used on a placed machine swaps it, keeping a drill's bits; a deployer holding a casing does it too.
- [ ] Bits and blades are fitted by using them on a drill or saw or from a deployer, and a broken drill or saw keeps
      them; gold bits feed a hopper from a cobblestone generator.
- [ ] Copper and steel mixers fit copper and steel vats, stir them, top out at their material and weather.
- [ ] Wooden pistons push their own head on any poles, slime makes them sticky, carriages ride any gantry shafts,
      pulleys let down Create's rope, and wooden movers break past 64 RPM.

GameTests: `MachineTierTests` (12) and `MoverTests` (8) are new, with three fitting tests in `DrillTests`, two in
`SawTests` and five vat mixer tests in `VatTests`. The stone, golden and diamond drill and saw tests became bits and
blades tests (`goldBitsFeedAHopperFromACobbleGenerator`, `sawStressFollowsTheirBlades`, `drillBitsRecipes`,
`sawBladeRecipes`).

## 22. Friction points, part 3: heat and cooling (0.18.0)

Part 3 of Taran's friction redesign (project memory `friction-cooling.md`, cards in `friction-heat-cards.md`): friction
heat in aluminium, heat sinks and fans on friction points, water coolers, radiator panels, cold water and coolant.
DESIGN.md has it under "Heat and cooling (0.18.0)". Built on 0.17.0. Titanium's heat waits for titanium in stage 5
(`KineticMaterial.heatsUp`).

**Friction heat.** `FrictionHeat.attach` gives every `KineticBlockEntity` a `FrictionHeatBehaviour`, a Power Grid
`ThermalBehaviour` (unless the block already keeps one), so Power Grid's thermometer, its fans and this mod's heat sinks
and water coolers find it as they find a Power Grid device. Only a friction point whose holder is aluminium heats
(`FrictionHeat.heatingMaterial`: the bracket or casing, else the block itself), at `WATTS_PER_RPM` (8.27 W per RPM),
shedding `DISSIPATION` (3.64 W per °C) with `THERMAL_MASS` 272 J per °C. `FrictionHeat.settlesAt`, `sinkCooling` and
`fanCooling` are the balance the GameTests check. Anything that does not heat sits at the air's temperature and keeps
nothing in its save. `FrictionGoggles` adds a temperature line, gold from 520 °C and red from 620. The server config's
`frictionHeat` turns it all off.

**Melting.** From 520 °C it glows and smokes, from 620 it drips (`AluminiumMelting.glow`), and at 660 `FrictionHeat.melt`
takes the aluminium off: a bracket off its part, a casing off the part inside (switched back to the bare part, which
then needs holding), a gearbox, clutch, gearshift or chain drive whole, and a machine whole, dropping what it held.
`AluminiumMelting.metalIn` counts a casing's or machine's body as a sheet, and `AluminiumMelting.melt` runs the metal off
to one side when the part it held still stands over the spot. Melting next to lava (0.14.0) goes the same way now: in
0.17.0 an aluminium casing or machine left no rough aluminium and took the part inside with it.

**Fans.** Power Grid's fans cool the thermal behaviours their air passes through. A friction point that is a whole block
stops the air instead, so `AirCurrentMixin` adds the fan's cooling to the friction point it runs into, weaker the
further off the fan is, and `FrictionHeatBehaviour` caps a fan blowing straight on it at one still heat sink
(`FrictionHeat.fanCooling`, full at 128 RPM right beside it). A fan through a heat sink's fins works as in 0.14.0.

**Heat sinks.** `HeatSinkBlockEntity.deviceAt` is what a heat sink or water cooler bolted to a block cools: a Power Grid
device, a friction point that heats (or is still warm), or another sink, never a radiator.

**Water coolers.** `WaterCoolerBlock` faces the block its base is bolted to; pipes join any other face.
`WaterCoolerBlockEntity` cools through Power Grid's model each tick: `Coolants.cooling` says, for what is in its feed tank,
the watts per degree it takes (water 15, cold water 30, coolant 45), the joules a millibucket takes up (134, 188, 188)
and what it comes out as (warm water, or hot coolant). It takes the lower of that rate times how far above the air the
device is and what the room in its output tank allows, so it spends fluid only as it cools, and stops when there is no
feed or the output is full. `CoolantTanks` is the pair of one-bucket tanks it works between, also used by radiators: one
pipe can fill and another drain, or one do both.

**Radiator panels.** `RadiatorBlock` is a pillar whose axis runs from its front plate to its back. `RadiatorBlockEntity.panel`
joins radiators reached side by side in the plane across that axis with the same axis (up to `MAX_PANEL`, 256), and
`PanelTanks` fills the emptiest block first and drains the fullest first, so the panel shares its fluid like a tank.
`Coolants.chilled` says what it gives out: any water (plain, warm or cold) becomes cold water and hot coolant coolant;
cold water and coolant pass through unchanged; salt water is refused. Each block chills `STILL_RATE` (0.5 mB a tick)
times its own Power Grid cooling multiplier, which fans blowing through it raise; radiators are
`create:fan_transparent`, so a fan's air goes on up a column.

**Cold water and pouring out.** `SeaWater` is now `WildWater`: water taken from the world by bucket, by an open pipe end
a pump draws through (`OpenEndedPipeMixin`) or by a hose pulley (`FluidDrainingBehaviourMixin`) is salt water in the
sea (`mcremix:salt_water`) and cold water wherever the biome is cold enough to snow at that height or is in
`mcremix:cold_water`. `Chemical.poursAs` makes warm and cold water and hot coolant `AmbientLiquidBlock`s, which become
plain water or coolant, as deep as they were, a tick after they are poured.

**Coolant.** `Chemical` gains ethylene glycol, coolant and hot coolant. Two mixing recipes: ethylene dichloride and
caustic soda, heated, make glycol and salt water (250 mB of each); glycol and water, unheated, make 500 mB of coolant.

**Ponder and JEI.** `FrictionHeatScenes.intro` (an aluminium gearbox warming, glowing, dripping and melting, then cooled
by a heat sink, a fan straight on it, a fan through the sink and a water cooler) is on the heat sink, the water cooler,
the aluminium casing and every aluminium part and machine; `WaterCoolingScenes.intro` (a water cooler on an aluminium
gearbox, a radiator panel with a fan under each column, the loop closed, then coolant) is on the water cooler, the
radiator and the buckets of the cooling fluids and glycol. The water cooler and radiator are under the Heat tag. JEI has
information pages for the water cooler, the radiator and the buckets of warm water, cold water, coolant and hot coolant.

In game (dev client under Xvfb, section 19):

- [x] Both Ponder scenes play through: friction heat in aluminium (opened from the heat sink) and cooling with water and
      coolant (from the water cooler), every text in turn, the fans, pumps and gearboxes turning and the radiators
      giving off cold mist.

Covered by GameTests, not played by hand:

- [ ] Only aluminium holders heat; uncooled aluminium settles whole up to about 256 RPM, a sink or a fan straight on it
      carries it to about 384, and a fan through the sink to 512; at 512 it melts about a minute from cold.
- [ ] Overheated aluminium melts into rough aluminium: a gearbox whole, a casing and a bracket off their steel shafts,
      which turn on, held by the gearbox beyond, at the air's temperature.
- [ ] Water coolers cool far faster than sinks, giving back as much warm water as the water they took; cold water and
      coolant cool faster; a full output or no water stops them; one cools a Power Grid resistor, and one on a steel
      gearbox has nothing to do.
- [ ] Pipes join a cooler on any face but its base and a radiator only at its front and back; each takes only what it
      works with.
- [ ] Radiators chill warm water slowly, faster with a fan; panels share their water and chill fast with a fan under
      each column; plain water turns cold, hot coolant turns back into coolant, and cold water passes through.
- [ ] A bucket dipped where it snows comes up cold and in a frozen ocean salt; a pump draws cold water from a frozen
      river; warm and cold water poured out become water, and hot coolant coolant.
- [ ] Glycol is mixed from ethylene dichloride and caustic soda over a blaze burner, and coolant from glycol and water.

GameTests: `FrictionHeatTests` (4) and `CoolingTests` (7) are new; `SeaWaterTests` calls `WildWater`.

## 23. Idea bank stage five: titanium (0.19.0)

Taran's ask of 2026-10-23 (titanium as the highest tier, faster than anything, needing more cooling than aluminium),
which is also idea bank stage 5. Cards in project memory `titanium-cards.md` and `titanium-chain-cards.md`, Claude's own
calls in `titanium-build-choices.md`; DESIGN.md has it under "Titanium (0.19.0)". Built on 0.18.0.

**The tier.** `KineticMaterial.TITANIUM`: 2,048 RPM, any load, reach 3, no drag, never weathers. `SpeedCap` raises
Create's `maxRotationSpeed` to it as a world loads. Every part, casing (`EncasingCasing.TITANIUM`) and machine
(`ModMachines`) comes in it; the casing is a titanium sheet, a stripped log and the `mcremix:polyethylene` tag, as
aluminium's is. `heatsUp()` is true for it, and `tints()` (only for it) says what holds its parts keeps temper colours.

**Temper colours.** `Tints` keeps them in the stage slot weathering metals use (`WeatherState`: unaffected, gold,
purple, blue, the `gold_tinted_` and so on prefixes), so brackets, gearboxes, clutches, gearshifts and chain drives
come as a block for each tint (`KineticFamilies`; bare shafts and cogs never heat, so they come plain), encased parts
as an encased block for each (`EncasedParts`, `TieredEncased.tint`) and machines in their `Patina`, which on titanium
never weathers. `Tints.heat`, called from `FrictionHeatBehaviour` each tick, swaps what holds the part for a deeper tint
past 400, 550 and 700 °C and never back. `KineticBlockMixin` keeps the block entity through a swap (cancelling
`KineticBlock.onRemove`) and, since a swap is a change of block, sets `preventSpeedUpdate` as Create does for a change
of state, or the kept block entity would read 0 RPM for a tick while it found its network again
(`aTintNeverStopsTheLine`; `titaniumCarries1024WhereSteelBreaks` failed on it once). `Weathering.bare`
strips a tint first, so acid (`AcidBlock`, which now also strips the bracket on a bare shaft or cog) takes it off.

**Heat and burning.** `FrictionHeat.wattsPerRpm` is 25.33 W per RPM for titanium (from twice aluminium's cooling need
scaled to its 1,000 °C), `limit` 1,000 °C and `glowsFrom` 800. `FrictionHeatBehaviour` burns titanium as it melts
aluminium, once it has gone on rising past its limit for a few ticks: `TitaniumBurning` flares 60 ticks (white sparks,
smoke, and `lightAround` setting fire in air beside it that touches something flammable, as lava does), then removes the
holder as `FrictionHeat.melt` does for aluminium and drops `powderFrom(metal)` titanium dioxide, one for each 90 mB.
Goggles give the temperature with its burning point. A heat sink now has an overheat callback: past 660 °C it melts into
rough aluminium (`HeatSinkBlockEntity.METAL`, 630 mB), so on titanium it holds only to about 150 RPM, or 225 with a fan
through it; water coolers have no such limit (`titaniumNeedsTwiceTheCooling` checks every rung against aluminium's).

**Ore and chemistry.** Black sand (`ModBlocks.BLACK_SAND`, a falling block) is crushed or milled from basalt, and Power
Grid's magnetization recipe turns it into rutile and iron nuggets. `Chemical` gains molten salt (1100 K, Hot, glowing),
molten sodium (400 K) and titanium tetrachloride (a gas): appended after hot coolant, since texture seeds follow the
enum's order, and `Chemical.light()` lights any Hot fluid. A new recipe type, `mcremix:boiling` (`BoilingRecipe`, a
basin recipe), is what `BasinSettling` looks for in a heated basin with nothing working it, where a cool one settles;
JEI shows it in a Boiling tab. Molten salt melts from salt in the crucible and an Electrolyser splits it into sodium and
chlorine. `SodiumBlock` is molten sodium's fluid block: a tick after it touches water on any side it goes off with a
strength-2 explosion that lights fires and breaks nothing (`ExplosionInteraction.NONE`); sodium and water in one vat do
nothing yet. `Gases` fumes escaped titanium tetrachloride into white smoke and hydrogen chloride mist. Rutile Briquettes
(rutile or titanium dioxide, coal coke and 50 mB coal tar, pressed) are the Steel Furnace's catalyst for chlorine to
titanium tetrachloride at Blazing, one per 200 mB, which spared the furnace a second catalyst slot. A steel vat with a
mixer stirs 100 mB of titanium tetrachloride and 200 mB of molten sodium into a sponge and four salt.

**The Arc Furnace.** `ArcFurnaceBlock` is a `HorizontalElectricBlock` with two connector terminals on its beam
(`horizontalNorthTerminals` turns them with its facing) and blockstate flags for each electrode, a charge and the arc.
`ArcFurnaceBlockEntity` builds its circuit as one switched 0.25 Ω wire across the terminals, closed while it has both
electrodes and room for what it makes, and heats by Power Grid's thermal model (`forMaxPower`, 150 W, overheating at
175 °C). An arc of 400 W or more adds its power to the energy for the recipe in hand (`ArcFurnaceRecipe`,
`mcremix:arc_furnace`, 16 kJ for a sponge); both electrodes wear by the joules through them (160 kJ each, the Carbon
Electrode's wear). Its item handler: two electrode holders and the charge take items, only the made slot gives them,
and a hand puts in one electrode a click. Goggles show the electrodes, volts, amps, watts, the hearth's temperature,
progress and why it is idle. JEI has an Arc Furnace tab.

**Plating.** `TitaniumPlatingBlock` holds its tint; `Tints.of` and `withTint` know it, so acid strips it. Each colour
fires from every lighter one (`mcremix:firing`, six recipes), and `KilnProcessing.find` now chains every firing recipe
an item matches by heat (`hotter`), the Furnace doing the hottest its heat reaches (`at`); no earlier item had two.

**Ponder.** `TitaniumScenes.heat` (a titanium gearbox tinting, stripped by acid, burning with fire across the gap,
water-cooled, then plating in each colour) is on every titanium part, the casing, every titanium machine, the plating,
ingots and dioxide; `TitaniumScenes.arcFurnace` is on the Arc Furnace, sponge and ingots, under Heat and Power Grid's
Electric Devices. `BasinScenes.kilnBasin` ends with salt water boiling down, and the tier, machine, friction point,
encasing and friction heat scenes name titanium.

**Cold water.** `mcremix:cold_water` now holds `#forge:is_snowy` as well as frozen rivers. WWOO gives snowy plains,
taigas and beaches the frozen ocean's temperature quirk, so it rains on patches of them, and makes ice spikes, groves
and frozen rivers too warm to snow; a bucket there came up plain, and the companion run failed whenever
`aBucketDippedWhereItSnowsComesUpCold` landed on such a patch. Now every snowy biome gives cold water, and the test
also checks height: windswept gravelly hills give plain water at y 90 and cold at y 250, where it snows. In 1.20.1
`GameTestHelper.relativePos` turns an unrotated test's positions half round, so build positions from `p(...)` and
never pass them through it.

Covered by GameTests, not played by hand:

- [ ] A titanium gearbox carries 1,024 RPM where a steel one grinds apart, tinting as it heats without stopping.
- [ ] Every cooling rung holds titanium at the speed twice aluminium's cooling gives, heat sinks melting past 660 °C.
- [ ] Heat tints a gearbox, a bracket, an encased shaft and a press for good; acid strips them, and plating.
- [ ] Overheated titanium flares, lights planks across a gap, and crumbles into titanium dioxide: a gearbox whole, a
      bracket and a casing off their steel shafts, which turn on, held by the gearbox beyond.
- [ ] The chain end to end: salt boiled in a fed-burner basin and not in a cool or stirred one; salt melted and rutile
      pressed; molten salt split; chlorine over briquettes in the Steel Furnace; sponge stirred in a steel vat; sponge
      melted in a cooled Arc Furnace (about 1 kW from 16 V), too weak at 8 V and hotter uncooled; electrodes wearing
      alike and burning out; sodium going off in water without breaking glass; titanium tetrachloride fuming.
- [ ] Plain plating fires gold, purple or blue in Hot, Searing and Blazing Furnaces; deeper colours wait for more heat.
- [ ] Water from any snowy biome is cold, WWOO's rainy patches too; elsewhere only as high as it snows.

GameTests: `TitaniumTests` (8) and `TitaniumChainTests` (9) are new; the gearbox, clutch and chain drive counts include
titanium's four tints.

## 24. The titanium Pressurizer (0.19.1)

Taran's stage 4 answer was a Pressurizer in steel now and titanium later; 0.19.0 left it steel, and a card after it
asked whether to build the titanium one. DESIGN.md has it under "Titanium (0.19.0)" and with the Pressurizer.

**The block.** `TitaniumPressurizerBlock` is the `PressurizerBlock` with a `Patina` property, and a `MachineBody` of
titanium, so `FrictionPoints` caps it at 2,048 RPM, `FrictionHeatBehaviour` heats it, `Tints` keeps its temper colour in
its patina and `TitaniumBurning` crumbles it, as for every titanium machine. The steel one is unchanged (its material
still comes from the `kinetic_material/steel` tag). Both share the `pressurizer` block entity type, whose jobs already
went faster with speed, so nothing in `PressurizerBlockEntity` changed: at 2,048 RPM every job runs four times as fast as
at 512 and steam comes at 320 mB a tick. `PressurizerRenderer.shaft(state)` picks the shaft drawn through it, which
`TieredKineticVisual.pressurizerShaft` uses too, so the titanium one shows a titanium shaft.

**Assets and recipe.** `gen_titanium_pressurizer()` draws the steel one's shapes in titanium, in each tint (the
`gold_tinted_` and so on prefixes), with a blockstate for each axis and patina. The recipe is the steel one's in titanium
round the same steel fluid tank: a titanium shaft, titanium plates either side of the tank, titanium casing under it.
The Pressurizer's Ponder scene and JEI's Pressurizing tab show both, and it is with the titanium machines in Ponder.

**Starting a test server.** One plain run stopped before any test with Create's own Registrate reporting "Found unused
register callbacks" and no entry named in the log; the same code started normally next time. 0.16.0 and 0.8.1 saw it
once each (TEST_REPORT). It only throws in a dev run, and since Registrate named no entry before throwing, its
callback map seems to have lost count rather than held a real unused callback: start the run again.

Covered by GameTests, not played by hand:

- [ ] A titanium Pressurizer at 1,024 RPM sets ethylene into pellets twice as fast as the steel one at 512, warming as
      it turns and carrying on through a change of temper colour.
- [ ] A titanium shaft, two titanium plates, a steel fluid tank and titanium casing craft one.

GameTests: `PressurizerTests.aTitaniumPressurizerWorksTwiceAsFastAt1024` is new, and `pressurizerAndCircuitRecipes`
crafts the titanium one too.

## 25. Pipe and tank metals (0.20.0)

Taran's ask of 2026-10-26: take out wooden pipes and tanks, the Steel Spring and slag roads, and add iron, brass and
aluminium pipes and tanks, the brass ones thinner and the iron ones rusting. Fourteen cards in project memory
`pipe-tank-rework-cards.md`; DESIGN.md has it under "Pipe and tank metals (0.20.0)". Built on 0.19.1.

**Taken out.** Wooden pipes, pumps and tanks in all eleven woods, Create's mixer's vat form (`andesite_vat_mixer`), the
Steel Spring (block, block entity, renderer, the `springTurns` setting, its Ponder scene) and slag roads (the `road/`
package, its Ponder scene and JEI page; slag still fertilises and washes into nuggets, but does nothing on a path).
`RemovedBlocks` answers Forge's `MissingMappingsEvent`: a slag road block or item becomes a dirt path, and the rest are
ignored, so a world from 0.19.1 opens without Forge's missing-blocks screen and simply loses them, what they held
included.

**The materials.** `FluidPartMaterial` is now `BRASS`, `IRON`, `GLASS`, `STEEL` and `ALUMINIUM`, and says how each gives
way (`Failure.MELTS` is new, for aluminium), whether it rusts, how much it slows a line (`slowdown`: brass 2, glass 4)
and whether it is thin. `RatedPipeBlock.create`, `RatedPumpBlock.create` and `RatedTankBlock.create` pick the class:
iron's are `Rusting` subclasses, which add `Patina.PROPERTY` (the states are made before the material is known, so the
property has to come with the class) and rust through `Weathering` as iron parts do, only while wet; the brass pipe is
`RatedPipeBlock.Thin`, with vanilla-style pipe shapes 6 px across. The aluminium tank's block entity,
`AluminiumTankBlockEntity` (renamed from `WoodenTankBlockEntity`), never updates a boiler, and
`SteamEngineBlockEntityMixin` lets an engine run on brass, iron or steel tanks. Heat ceilings stay data: the new
`fluid_ceiling/warm` tag (read by `FluidHeat`) holds the aluminium parts, `hot` brass, iron and glass with Create's,
`searing` steel. The pumps join `kinetic_material/brass`, `iron` and `aluminium`, so `FrictionPoints` caps them at 96,
256 and 512 RPM, and the aluminium one heats and melts as every aluminium friction point does.

**Thin brass pipes.** `ThinPipeModel` wraps the brass pipe's baked models: every vertex on the pipe's own sprites moves
toward the middle of the block, to 0.75 of its distance within 4 px of it and to 3 + 1.25 (d - 4) px beyond, so Create's
4 px wall lands at 3 px while the pipe still reaches its block's faces and its rims shrink with it. A bracket is left
as it is. The item model is three elements of `gen_assets.py`'s own.

**Half the flow.** `FluidNetworkMixin` divides Create's `transferSpeed` by the slowest pipe on the line, looked over
again whenever the line grows and once a second, and `PipeConnectionMixin` slows the flow drawn in each pipe the same
way, so what is seen matches what moves. Glass went the same way (it was a separate rule before).

**Rust and leaks.** `Leaks`: an unwaxed iron pipe, pump or tank block at its last stage (`Patina.OXIDIZED`) loses
`PER_TICK` (1) mB a tick. A line (`FluidNetworkMixin`) loses its rusted pipes' and pumps' share from where it draws,
while it moves fluid; a tank (`FluidTankBlockEntityMixin`) its rusted blocks' share while it holds anything, a vat its
heaviest liquid first (`Vat.leak`). Both look for rust once a second and drop a block from the count as soon as it is
scraped, cleaned or waxed. A liquid is simply lost, dripping on the client (`Leaks.drip`, from
`FluidTransportBehaviourMixin` and the tank mixin); a gas is held back and let go a second's worth at a time through
`Gases.escape`, from an open block beside the leak (from inside the tank it would come out in the tank). The acid
cleaning recipes (`gen_assets.py`, partial NBT on the item's patina) take rusted iron items back to bare iron.

**Aluminium.** With a Hot fluid inside, or beside anything Hot (lava, fire, a lit Furnace, a Blaze Burner, molten
metal), an aluminium pipe (`FluidTransportBehaviourMixin`) or tank (`FluidTankBlockEntityMixin`, any outer block of it,
`AluminiumMelting.besideHeat`) waits `AluminiumMelting.MELTS_AFTER` and melts. `AluminiumMelting.metalIn` gives what
it sets as: 60 mB a pipe, a pump that and a cog, 180 mB a tank block. A whole tank gives way at once
(`Overheating.giveWay`): what it held spills first and its metal sets after, on the spill or beside it; before this
fix the metal took the spot and the fluid had nowhere to go. A pipe's 60 mB is one layer of rough metal, which a
flowing fluid washes away like a snow layer: lava beside a melted pipe runs into the gap and takes it.

**Vat mixers.** `VatMixerBlock.Kind` is `COPPER`, `IRON`, `STEEL`, `ALUMINIUM` and `BRASS`, the last with no mixer.
`VatMixerBlock.formOf(Create's mixer)` is null, so Create's mixer used on a vat goes on as an ordinary mixer, and a
mixer used on a vat of another metal is refused ("mcremix.vat_mixer.fits"). Ponder's vat scene and JEI's Vat Mixing
tab show the copper one, with every mixer and tank that fits as catalysts.

**Recipes.** `gen_fluid_part_recipes` makes them as Create makes its copper ones, in each metal: a sheet either side of
an ingot makes four pipes, across or upright (`*_fluid_pipe_vertical`), a pipe and the metal's cog a pump (aluminium's
with the `mcremix:polyethylene` tag too), and a sheet above and below a barrel a tank. Glass pipes are panes either side
of a block of glass. Create's chute is iron sheet, ingot and sheet upright and its item vault iron sheet, barrel and
sheet upright, so iron pipes are made across only and an iron tank has its sheets either side of the barrel; the
first GameTest run caught the chute. Before 0.20.0 no recipe made any of this mod's pipes, pumps or tanks (since
0.13.0), so the Pressurizer, which takes a steel tank, could not be made in survival.

**Textures.** The brass, iron and aluminium pipes, pumps and tanks are Create's copper ones recoloured
(`tools/create_fluid_textures.json`), and the iron ones come in Immersive Weathering's rust stages (exposed, weathered,
rusted) as well. The project folder adds a C2PA `caBX` chunk to every PNG written into it (project memory
`build-routing.md`), about 1.6 kB each once zipped; a working copy taken from it built a 6.2 MB jar
where 0.19.1's was 4.6 MB. The chunks were stripped from the working copy before the 0.20.0 jar was built (the pixels
are untouched); strip them again whenever a jar is built from a copy of the project folder.

**Tests.** `SpringTests` held the cementation pack's two tests as well as the spring's; they are in `SteelTests` now.
A creative motor turns no faster than 256 RPM (`maxMotorSpeed`), so the vat mixer break test drives its copper mixer
at 512 through a steel large cog, as `SteelTests.doublingLane` does.

Covered by GameTests, not played by hand:

- [ ] Iron parts rust only while wet, each to a final stage of its own; rusted tanks leak 1 mB a tick a block, waxed
      and scraped ones nothing; chlorine leaking out of a tank hangs beside it as a cloud; a rusted line leaks where
      a waxed one does not.
- [ ] Aluminium tanks and pipes melt with lava inside, and beside lava, into rough aluminium; iron holds lava.
- [ ] Brass pumps pump and snap past 96 RPM; a line with a brass pipe carries half as much; iron pumps find new pipes.
- [ ] Iron and brass tanks make Create's boilers and aluminium never; steel boilers are compact.
- [ ] Each mixer fits a vat of its own metal, Create's mixer goes on as an ordinary mixer, no mixer fits a brass vat,
      and a copper vat mixer breaks at 512 RPM.
- [ ] Every pipe, pump and tank crafts; iron's upright grids still make Create's chute and item vault.
- [ ] Old worlds: slag roads become dirt paths and the rest are known as taken out.

In game (dev client): brass pipes draw thin, straight, bent and joined to Create's, iron parts in each stage of rust,
aluminium parts, the three new pumps turning, and a rusted tank dripping.

GameTests: `IronRustTests` (5) is new; `FluidPartTests`, `VatTests` and `PressureBoilerTests` trade their wood tests
for brass, iron and aluminium ones; `SpringTests` (8) and `RoadTests` (4) are gone, and `SteelTests` has the cementation
pack's checks from them as two tests of its own.

## 26. The fermenter look (0.21.0)

Taran's ask of 2026-10-26, with a photo of conical brewery fermenters: make vats look more like them. Five cards in
project memory `vat-fermenter-look.md`: the whole standing vat takes the look, its scaffolding becoming a cone on legs
(loose tanks and scaffolding are unchanged); each vat is in its own tanks' metal, so copper weathers and iron rusts;
square, Create's tank body with the cone and no dome; no window, goggles say what it holds; and a door on each side
(Taran's change from one door a wrench moves). DESIGN.md has it under "The fermenter look (0.21.0)". Built on 0.20.0.

**Drawn into the chunk.** Nothing about the look is a block or a block state: it is drawn as the vat's blocks are built
into their chunk. `FluidPartModels` wraps every tank model in `VatShellModel` inside its sprite swaps (Create's copper
tank under its patina swap, this mod's metals under theirs), so what it adds comes out in the tank's metal, patina or
rust, and Create's andesite scaffolding in `VatStandModel`. Their `getModelData` asks `VatLook`, which reads the level
being built (for a chunk, Minecraft's copy of the chunks round it, block entities included): a tank block in the same
layer as its controller, whose vat is formed (`standingOver`), gets `DOORS`, and a scaffolding block under one gets
`STAND` (the tank's state above it, the vat's width and where in it the block is). Scaffolding with `STAND` is drawn in
the tanks' layer (cutout mipped) and asks the tank model above it for its part of the stand, so the cone and legs take
the tank's metal too, as do its breaking particles.

**The parts.** `VatParts` lays them out in pixels across the whole vat and cuts each to the block that draws it, and
`VatShellModel` caches them by part, width and place. Under the vat: a cone of the tank's own `fluid_tank_inner` from
a pixel in from its edge down to an outlet in the middle (`CONE_END`, 10 px down the scaffolding), with a valve lever
pointing north, and four legs at its corners, braced together and standing on feet. In the middle of each side of the
lowest tank layer (`doorBlock`; on a vat two across the door spans two blocks): a manway door, a dark gasket ring with a
plate on it, a bright cross handle on a hub, and two hinges. A door is left off when the block in front of it (on a vat
two across, either block) is not air (`VatLook.clear`), so a vat mixer, a pipe or an Electrolyser goes on with no door
behind it. Vanilla's `setBlockDirty` builds the neighbouring sections again too, so a door goes and comes back as
things are placed in front of it and taken away.

**Drawing it again.** A chunk is only built again when told, so `Vat.redraw` (on a client) has every block the vat
could take up, its scaffolding too, built again whenever its look changes: when it forms, breaks up or changes size
(`drawn` holds the look last drawn). `FluidTankBlockEntityMixin` hooks Create's `invalidate`, which `setRemoved` always
calls (`remove()` only when the chunk is not unloading), so a controller going on a client calls `Vat.forget` and its
blocks are drawn without the look.

**Windows.** Each time the controller evaluates a standing vat, `Vat.closeWindows` shuts its tanks' windows (Create's
`setWindows(false)`) and remembers that they were open (`HadWindows`, saved); `openWindows` opens them again when it is
taken apart, unless the tanks are a boiler by then (Create's boiler shuts them itself). `FluidTankBlockMixin` returns
`PASS` from `onWrenched` on a standing vat, so a wrench does nothing to it. `VatLayersRenderer` and
`FluidTankRendererMixin`, which drew a vat's layers through its windows, are gone; goggles list the layers as before.

**Textures.** Everything but the cone is on a new sheet, `fluid_tank_vat`, drawn in Create's copper by `gen_assets.py`
(`vat_sheet`, in `OWN_COPPER_TEXTURES`): the door's plate, a disc ten pixels across lit from the top left with four
bolts; the legs' strip; the hub; and single colours, two pixels high, down the right. `TANK_SPRITES` gains `_vat`, so
the recolouring that makes each metal's tanks, Create's copper patina and iron's rust makes a sheet for each of them
as well, eleven in all (`*fluid_tank_vat.png`). The 1.20.1 block atlas takes in everything under `textures/block/`, so
no model has to name the sheets. F3+S writes the atlases, with where each sprite lies, to `run/screenshots/debug`;
that is how the bug below was found.

**Bug: stray textures under wider vats.** At first a vat two or three across drew a box of other sprites (gold-tinted
titanium, the dropper's front: the vat sheet's neighbours in the atlas) under its tanks. `AABB`'s constructor puts each
pair of corners in order, so `intersect` of two boxes that do not meet gives the gap between them, not nothing: a part
outside a block was cut to that gap and drawn there, its UVs running off its sprite. `VatParts.box` checks `intersects`
first now.

**Ponder.** A vat in a Ponder scene never evaluates, so the vat scene (`ElectrolysisScenes`) and the vat mixer scene
(`VatMixerScenes.setVat`) form it by setting `Vat.Formed` in its controller's NBT and drawing its sections again; their
schematics (`gen_assets.py`) have plain tanks with no windows. Both scenes point at the vat with Engineer's Goggles, and
the vat scene says its windows shut while it stands and open again once it is taken apart.

DESIGN.md also loses a stale clause calling dirt paths beds for slag roads, which 0.20.0 took out.

Covered by GameTests, not played by hand:

- [ ] A standing vat's windows shut as it forms and a wrench does nothing to them; taken off its scaffolding, they
      open again and a wrench works as on any tank.

In game (dev client): vats one, two and three across with their cones, legs and doors and nothing stray; copper vats in
each stage of patina, iron vats in each stage of rust, and brass, steel and aluminium vats; a vat mixer with no door
behind it; a block of scaffolding taken out (the vat breaks up, its windows open and the scaffolding is drawn as
itself) and put back (it forms again and shuts them); and both vat Ponder scenes.

GameTests: `VatTests` gains `aStandingVatKeepsItsWindowsShut`.

## 27. Texture changes (0.22.0)

Taran's ask of 2026-10-26: red mud bricks as vanilla's mud bricks with a red tint, steel darker (like Create's metal
girder or industrial iron block), titanium's tinting more subtle, heat sinks smaller, and more detailed heat sink,
radiator, water cooler and arc furnace textures. Built on 0.21.0. Looks only: no recipe, tag, config or behaviour
changed, and no block or item was added or taken out.

**Red mud bricks are vanilla's, tinted.** `RED_MUD_BRICK_COLOURS` and `brick_texture` are gone, and so is
`red_mud_bricks.png`. The four blocks' models now draw `minecraft:block/mud_bricks` with `tintindex: 0` on every face,
and `McRemixClient.onBlockColors`/`onItemColors` multiply that by `RED_MUD_TINT` (`0xE18778`), the way grass is
coloured. Vanilla's own models could not be used as parents: a child's `elements` replace a parent's, and vanilla's
have no tint index, so `tinted_templates()` in `gen_assets.py` keeps a copy of vanilla's elements with the index added,
for `cube_all`, `cube_north_west_mirrored_all`, the three stairs shapes, both slabs, the three wall pieces and
`wall_inventory`. The blockstate uses the mirrored model as vanilla's mud bricks do, so the brick courses still break
up across a wall. Two things fall out of this: the red follows any resource pack that retextures mud bricks, and the
jar carries no copy of a vanilla texture.

**Steel.** The `steel` palette went from a mid grey to a dark gunmetal, `#525357` over `#333338` with a `#7C7A7B`
highlight, read off Create's girder and industrial iron. `exposed_steel` and `weathered_steel` were warmed to match so
the rust stages still run from it, and `STEEL_ITEM` was redrawn around the new base. Blister steel was left alone: its
pitting reads against the darker ingot, and the two are still told apart at a glance.

**Titanium tints.** The gold, purple and blue tempers are now mixed two fifths of the way from titanium's own grey to
their old colours, picked from a 100/50/40/30% strip rendered side by side. Every tinted part regenerates from the
palette, so the casings, brackets, chain drives, gearboxes, platings and the rest all moved together.

**The heat sink.** `heat_sink.png` is gone, replaced by `heat_sink_base` and `heat_sink_fin`. The model is a 12x12x2
plate with six 1-px fins 6 px tall and 8 deep (`HEAT_SINK_FINS`), where it used to be a full-face block, and
`HeatSinkBlock`'s `VoxelShape` is built from the same numbers through `DownModelShapes.box` so the outline matches what
is drawn. The fin texture is ribbed down its length and the base has bolted ledges, a lit chamfer and a thermal pad;
the Ponder pointers that used to aim at the middle of the block would now float above it, so `HeatSinkScenes.side` and
`.top` give the two spots a sink is pointed at, and `FrictionHeatScenes` and `ElectrolysisScenes` use them too.

**More textures.** The Water Cooler's one texture became `water_cooler_base`, `_top` and `_side` (rim, screws, a
recessed serpentine channel, a lid edge, a seam and a round water port); the Arc Furnace's hearth became
`arc_furnace_shell`, `_lining`, `_rim` and `_post` (hammered copper dented and lit on the upper left, a water pipe
round the wall, seams and rivets, refractory brick sooted towards the middle); the Radiator gained
`radiator_fin` (louvres and a rippled edge) and its panel gained tube-end rings. Each new texture has a seed of its
own; 1300 and 1301 were already taken, so the arc rim and post use 1360 and 1361.

**Checked in a dev client.** A datapack sets out the cooling blocks, the steel parts beside `create:industrial_iron_block`,
the titanium parts beside untinted titanium, and red mud bricks beside vanilla's; screenshots are in
`/mnt/project-files/builds/screenshots/0.22.0`.

## 28. Rusted iron leaks as an option, and vat outlets (0.22.1)

Two asks from Taran on 2026-10-26: "Can you actually have rusted iron pipes and tanks not leak by default but have it as a
config option? Keep the drip animations though either way.", and "make it so that the small pipe at the bottom of vats
attaches to adjacent inventories instead of always being there". Built on 0.22.0.

**Leaks.** `RemixConfig.RUSTED_IRON_LEAKS` (`rustedIronLeaks`, under `weathering`, default false) gates the loss through
`Leaks.losesFluid`: `FluidTankBlockEntityMixin.mcremix$leak` and `FluidNetworkMixin.mcremix$leak` return early with it
off. The drips (`Leaks.drip`, on the client) only ask whether a block is rusted through, so they show either way, and
a waxed or scraped block still stops dripping.

**Outlets.** `VatLook.outlets` gives the stand a bitmask (`Stand.outlets`, one bit per `Direction.get3DDataValue`) of
the ways to inventories: an item handler under the middle block or blocks of the scaffolding (one on a vat one or three
across, the four round the middle on two), or beside the middle of a side. `VatParts.standBoxes` draws the outlet only
when there is one: down, it reaches the bottom of the scaffolding with a flange there and no mouth; sideways, a 4 px
pipe runs from it to the edge of the scaffolding with a rim against the inventory, one per way; the valve lever goes on
the first side, clockwise from north, with no pipe. With none, a plate closes the cone's bottom. `VatShellModel` caches
stand quads under a negative key with the mask in it, so they never meet the doors' keys. Placing or breaking an
inventory beside the scaffolding builds its section again (vanilla's `setBlockDirty` takes in the neighbours), so the
pipe comes and goes with it. Where the vat empties to is unchanged (`Vat.pushOutputs`: every inventory under or beside
its scaffolding).

**Tests.** `IronRustTests`' three leak tests run in a batch of their own, `rustedIronLeaks`, whose `@BeforeBatch` turns
the option on and `@AfterBatch` puts it back; `rustedIronOnlyDripsByDefault` is new. In game (dev client): the outlet
down into a chest and into a hopper, sideways to chests and a barrel on vats one, two and three across, none on a vat
with nothing round it, and a chest placed beside one and broken again.

## 29. Taran's list (0.23.0)

Taran's ask of 2026-10-26 17:53, a list of nineteen things, built in three jars: this one (looks, removals, supports,
tooltips, pipes, weathering, the Electrolyser and the vat mixer), 0.24.0 (the two-block Pressurizer, steam engines and
electric pumps in more metals) and 0.25.0 (structural formulas on tooltips and the JEI pages). Built on 0.22.1. The five
cards Taran answered and Claude's own readings are in project memory, `supports-list-cards.md`.

**Supports.** Friction points are called supports wherever a player reads it: lang, goggles, Ponder, tooltips, config
comments and docs. The code keeps its names (`FrictionPoints`, `FrictionPointTests`, the `friction_point` lang keys and
the `frictionPoints` config key), so nothing in a world or a config changes. The block tag is now `mcremix:supports`,
and it takes in the old `mcremix:friction_points`, so a pack that filled that still works.

**The speed controller's top slot.** `FrictionPoints.inSpeedControllerSlot`: a bare large cog right above a rotational
speed controller, turning across the controller's shaft (the one Create has it drive), is held there as by a bolted
bracket and holds the parts along its axis within their span. It stays a bare part with no top speed of its own, so the
controller can still drive it faster than the controller's own brass turns. Ponder: `kinetics/speed_controller`.

**Stability and Max Speed tooltips.** `KineticRatings` and `client/KineticTooltips`: every kinetic block made of a
material, Create's included, gets two lines under Create's stress lines, drawn as Create draws them, a bar and a word
(card A): Stability is the load it carries (Flimsy 2,048 su, Delicate 3,072, Light-duty 4,096, Sturdy 8,192,
Unbreakable for any load) and Max Speed its top speed at a support (Sluggish 64, Slow 96, Moderate 128, Fast 256, Very
Fast 512, Ludicrous 2,048). With goggles on they show the su and RPM instead. What holds no shafts has no Max Speed line,
but for the crushing wheel, which keeps andesite's.

**Brass.** No clutch, gearshift or chain gearshift any more (`KineticMaterial.comesAs`), and only brass makes the
mechanical crafter: `MachineKind.CRAFTER` is a kind with no tiers, and the copper, iron, steel, aluminium and titanium
crafters are gone with `TieredCrafterBlock`, its renderer mixin and its connected textures. `RemovedBlocks`: placed ones
go quietly from old worlds, and in inventories they become Create's clutch, gearshift, adjustable chain gearshift and
mechanical crafter. Brass's gearbox, chain drive and bracket textures are drawn afresh in `BRASS_SHINE`, seven shades
of polished brass from near-black amber to a pale glint (`brass_casing_texture`, `brass_chain_drive_texture`,
`brass_bracket_texture`): a bright bevel round a plate engraved with Geneva stripes and a fine inner line, under a
sheen, a rosette over each framed corner, a ruby jewel where a shaft comes out (`jewel`, as a clock's pivots run in),
and a fine fusee chain. `brass_clockwork_texture` takes the same shades, with a ruby at each hub's heart, and the large
brass cog gains a hoop across its spokes (`clockwork_wheel(hoop=6)`). Seeds are unchanged, so every other material's
textures come out as before.

**Titanium, shinier.** Its palette is brighter and wider (`#8E8A87` over `#4A4746` to `#E2DED9`), and each temper
colour stays two fifths of the way from it to the same full temper colour as 0.22.0's. `casing_texture` and
`material_texture` treat every titanium look as polished: brighter catch-lights and streaks, and a sheen across a
casing's panel; the titanium block and plating have a sheen across each plate.

**Iron Casing.** `ModBlocks.IRON_CASING`, a Create casing block with a connected texture drawn from iron's gearbox
casing: an iron sheet applied to a stripped log or wood. It takes over everything Create's Block of Industrial Iron did
for the iron tier: the iron gearbox, clutch, gearshift and chain drives are built on it, it encases shafts and cogs as
iron (`EncasingCasing.IRON`) and swaps a machine to iron (`CasingSwaps`). Parts encased in Industrial Iron before keep
working, and give back an Iron Casing when a wrench takes it off. It never rusts.

**Weathering stops late.** `Weathering.finalStage` now picks the second-to-last or the last stage, so copper and iron
always get at least to weathered (rusty), still into a mix.

**Pipes join only their own metal (cards B).** `PipeMetal` sorts a block into copper (Create's pipe, glass pipe and
encased pipe), brass, iron, glass, steel, aluminium or PVC, or none for everything else: pumps, valves, smart pipes,
tanks and machines join any metal. Two pipes of different metals never connect, at four levels:
`FluidPipeBlockMixin` (`canConnectTo` in `updateBlockState` and `shouldDrawRim`), so no arm is drawn between them;
`PipeTransportMixin` on Create's two pipe transport behaviours (`canHaveFlowToward` and `getRenderedRimAttachment`), so
no flow is offered across, which matters because Create re-opens a straight pipe's ends whatever its neighbours are, and
the end gets a rim (a partial rim on glass); `FluidPropagatorMixin.isOpenEnd`, so such an end does not spill; and
`FluidTransportBehaviourMixin.initialize`, which unjoins pipes of two metals in worlds from before (`PipeMetal.rejoin`).
PVC joins only PVC and fittings (`PvcPipes.port`).

**Copper weathers on coolers, radiators and arc furnaces.** `WaterCoolerBlock`, `RadiatorBlock` and `ArcFurnaceBlock`
have `Patina.PROPERTY`, so they weather, wax and scrape as any copper block does, for looks only. Their copper is drawn
at each stage (`copper_look`, with specks from `speckle`): `water_cooler_{top,side}`, `radiator_{panel,tube}`,
`arc_furnace_{shell,rim,post,terminals}`, each with a stage suffix and a model per stage.

**Electrolysers go on the side of a basin.** `ElectrolyserBlock.getStateForPlacement` faces the block clicked when it is
beside it, and the way the player looks when placed on top of something or under it. `ElectrolyserBlockEntity.vessel`
takes only a horizontal facing, into a basin or a vat. One from an older world sitting on a basin faces down, and is
fixed to nothing now (goggles: "Not on the side of a basin or a vat"); a wrench or a pickaxe takes it off to put back on
a side. The electrodes stand four pixels out of copper clamps on the terminals, so what is fitted shows. A test player
is a fake player, which Create's basin takes as a deployer setting its filter wherever its side is clicked, so
`basinsTakeElectrolysersOnTheirSide` places its side Electrolyser straight from the item.

**Vat mixers.** A vat mixer is a plate of its vat's own tank, six pixels thick (`vat_mixer_tank`: Create's tank for
copper, this mod's for the rest, at the mixer's own weathering stage; a steel one rusts though steel tanks do not, so
`{exposed,weathered,rusted}_steel_fluid_tank.png` exist for it alone), with a cog on its face in its mixer's metal
(`ModPartialModels.shaftlessCog`, drawn by `VatMixerRenderer` and its Flywheel visual). It is an `ICogWheel` with no
shaft, as Create's mixer is: it turns with the small cogs beside it and the large cogs diagonal to it, in the plane
across its facing. It is still a support of its mixer's material, holding nothing.

**Tests.** 300 GameTests; new: `speedControllersHoldTheCogOnTop`, `tooltipsRateEveryMaterial`,
`pipesJoinOnlyTheirOwnMetal`, `pvcJoinsOnlyPvcAndFittings`, `coolersRadiatorsAndArcFurnacesWeather`,
`basinsTakeElectrolysersOnTheirSide` and `aVatMixerTurnsByItsCogNotAShaft`. The machine tier, gearbox, clutch, chain
drive, weathering, Electrolyser and vat tests were changed to suit: Iron Casing for Industrial Iron, no brass clutch,
the later final stages, Electrolysers on basin sides, mixed pipe lanes made one metal, and vat mixers turned by a cog.

## 30. Taran's list, part two (0.24.0)

The second of the three jars for Taran's list of 2026-10-26: the Pressurizer in two blocks, steam engines in brass,
iron and steel, and electric pumps in every metal that has a pump. Built on 0.23.0. Taran's cards C and D settled the
engines; the rest are Claude's readings of the list, in project memory (`supports-list-cards.md`).

**The Pressurizer is two blocks.** `PressurizerBlock` is a `HorizontalKineticBlock` now: a riveted steel body with a
pressure dial on its front and a shaft coming out of its back only (`hasShaftTowards`), under a pressure vessel,
`PressurizerVesselBlock`, a riveted drum twelve pixels across with a safety valve on its crown. Placing a Pressurizer
needs room above and puts the vessel there (`VESSEL`, set in `setPlacedBy`); its back meets a shaft beside it if one is
there to drive it, as Create lines machines up, and otherwise its dial faces the player (sneaking, it always does). The
two go together as a door's halves do: breaking the vessel breaks the Pressurizer, which drops itself, and the vessel
picks as the Pressurizer and drops nothing of its own. A contraption carries them together
(`PressurizerVesselBlock.registerMovementChecks`). The titanium one's vessel shows its temper colours
(`PressurizerVesselBlock.Tinted`, `matching`). Items and fluids go in and out at its sides and its bottom, not its
front, back or top (`PressurizerBlockEntity.opensTo`). The dial reads the pressure, which is speed: `pressure()` is the
speed as a share of the top speed of its metal (512 for steel, 2,048 for titanium), and the needle sweeps 270 degrees
from nothing to 1.15 of top speed, into the red past 1, swinging after it and trembling while a job runs
(`moveNeedle`). `PressurizerVisual` (Flywheel) and `PressurizerRenderer` draw the half shaft at its back and the needle
(`block/pressurizer/needle`). One from before 0.24.0, saved without `TwoBlock`, turns on its first tick so its back
meets its drive, and gets its vessel if there is room above; with no room it does without, and its top still takes
pipes as it used to (`upgrade`). New textures: `pressurizer_front` (the dial), `pressurizer_needle`,
`pressurizer_valve`, `pressurizer_vessel_{side,top}`, and the titanium ones in each temper colour. The Ponder scene
shows the vessel and the dial.

**Steam engines in brass, iron and steel (cards C and D).** `MetalSteamEngineBlock` extends Create's
`SteamEngineBlock` and is a `CreateStandIn` for `AllBlocks.STEAM_ENGINE`, so Create's engine code, its renderer and
visual, its boiler and its powered shaft take it for Create's engine and it runs exactly as Create's does: the same
speed and capacity from each boiler level (card C). There is no aluminium engine, since aluminium tanks make no
boiler (card D); copper's is Create's own. Each goes only against a tank of its own metal: `canSurvive` on the metal
engines, `SteamEngineBlockMixin` keeping Create's engine to Create's copper tanks, and both refusing on placement with
"Brass Steam Engine goes only on Brass Fluid Tank boilers" over the hotbar (`SteamEngines.refuse`). An engine runs only
on its own metal's boiler (`SteamEngineBlockEntityMixin.isValid`), and a boiler counts only the engines that run on it
(`BoilerDataMixin`), so one left on another metal's tank by a command or a schematic takes no steam. Worlds from
before have Create's engine on brass, iron and steel boilers: on its first server tick it becomes that metal's engine,
keeping its facing and its scroll setting (`SteamEngines.match`). Each is made as Create's is, with its metal's block in
place of the copper block, and drawn from Create's engine texture in its metal. They do not weather. Ponder:
`steam_engine/metals`, on every engine, Create's engine and every tank.

**Electric pumps in every pump metal.** `MetalElectricPumpBlock` and `MetalElectricPumpBlockEntity` extend Power Grid's
electric pump, which is the copper one, in brass, iron, steel and aluminium. They draw as Power Grid's does (its
resistance, through a `ResistanceValues` provider registered at common setup) and go faster the more power they take,
as it does, but top out at their metal's mechanical pump speed instead of copper's: 96 RPM in brass, 256 in iron, 512
in steel and aluminium, scaled with Power Grid's `electricPumpMaxSpeed`. Power Grid rates its pump for a fifth more power
than its top speed needs, and it overheats on much more; each metal's rating is scaled with its top speed the same way,
so a steel pump runs on volts that would burn Power Grid's. They are fluid parts of their metal (`FluidPartMaterial.Part`): rated
for heat as its pipes are (brass and iron Hot, steel Searing, aluminium Warm), an aluminium one melts beside anything
Hot into a pipe's worth of rough aluminium, and an iron one rusts while wet, drips rusted through, leaks with
`rustedIronLeaks` on and is cleaned by a Spout of hydrochloric acid. Like every pump they join pipes of any metal. Each is
a Power Grid electric motor on a pipe of its metal, as Power Grid's is a motor on Create's copper pipe; the aluminium one
needs no polyethylene bushing, having no shaft. Power Grid's own pump is tagged Hot, as Create's copper pipe is. The
textures are Power Grid's pump in each metal with its grey motor kept (`tools/powergrid_textures.json`, Power Grid being
Apache-2.0), the iron one at each rust stage.

**Fixed:** iron pipe, pump and tank tooltips said rusted iron leaks; since 0.22.1 it only drips unless
`rustedIronLeaks` is on, and they say so.

**Tests.** 315 GameTests; new: `placingOnePutsItsVesselOnTop`, `itsTwoHalvesGoTogether`,
`onlyItsSidesAndUndersideTakePipes`, `itsShaftIsAtItsBackOnly`, `theDialReadsSpeedAsAShareOfTopSpeed`,
`oneFromBefore024TurnsToItsDrive`, `eachEngineRunsOnItsOwnMetalsBoilerAlone`,
`createsEngineOnAnotherMetalsBoilerBecomesThatMetals`, `everyMetalsEngineGivesWhatCreatesGives`,
`anEngineGoesOnlyAgainstItsOwnMetalsTank`, `enginesAreMadeAsCreatesIsOnTheirMetalsBlock`,
`eachMetalsElectricPumpTopsOutAtItsMetalsSpeed`, `anElectricPumpPumpsThroughPipesOfAnyMetal`,
`electricPumpsAreAMotorOnAPipe` and `electricPumpsHoldWhatTheirMetalHolds`. The electric pump tests wire a creative
voltage source to a device connector on the pump, as a player wires Power Grid's. The Pressurizer and steel boiler
tests place the vessel and each boiler's own engine, and `ironPartsRustOnlyWhileWet` takes the iron electric pump too.

## 31. Taran's list, part three (0.25.0)

The last of the three jars for Taran's list of 2026-10-26: structural formulas on the tooltips of compounds, and the
JEI pages for this mod's recipe types laid out and drawn as Create's own. Built on 0.24.0. Taran's card E settled when
formulas show; the rest are Claude's readings of the list, in project memory (`supports-list-build-choices.md`).

**Structural formulas (card E).** Every compound this mod makes, and those from Create and Minecraft, draws its
structural formula on its tooltip, under its name and lines, all the time rather than only with Shift (card E): its
atoms written in their element's colour as chemists colour them (carbon grey, hydrogen white, oxygen red, chlorine
green, sodium violet, iron orange, titanium silver, aluminium pink, silicon tan, calcium pale green, phosphorus
orange, lightened where they would vanish on a tooltip's dark ground), its bonds as lines, double bonds as two, faint
lines between neighbouring ions, and the formula written out underneath. Polymers show their repeat unit in brackets
with an n (polyethylene, PVC, Bakelite); ionic solids show their ions (salt as a patch of its lattice, bone meal as
calcium phosphate); sugars and rings are drawn skeletal, their carbons as corners; solutions show both parts ("NaCl in
H2O"). There are thirty: this mod's chemicals, as items, fluids and every bucket of those fluids; Create's limestone;
and Minecraft's water (with ice, packed and blue ice and snow), sugar, quartz, clay, calcite, dripstone and bone meal.
JEI's fluid tooltips show them too, the fluid known by its name.

`tools/gen_assets.py` lays each one out in bond lengths into `assets/mcremix/formulas/<name>.json`
(`StructuralFormula`): its atoms (label, place, charge, hydrogens, whether it is a hidden skeletal carbon, a count
before it and its share of an atom shared with the next unit on), its bonds (order, and the side a double bond's second
line goes), brackets and loose signs, and the items and fluids that show it. `FormulaTooltips` loads them as a client
resource reload listener, so a resource pack can change or add them, and `Formulas.Index` maps items, fluid types and
every bucket of those fluids to their formula. `RenderTooltipEvent.GatherComponents` adds a `FormulaTooltip` to the
tooltip, which `FormulaTooltipRenderer` draws: labels in Minecraft's font, subscripts, charges and counts in a font of
3 by 5 pixel digits and signs (`font/formula_small`) that stays crisp at every GUI scale, and bonds as one-pixel lines
stopped short of the labels. A drawing too wide for a tooltip has its bonds shortened to fit, down to 12 pixels.

**A start-up crash, and what it was.** The first client built with formulas crashed at start-up: "Found unused
register callbacks" from Create's Registrate, then "Registry Object not present: minecraft:item.bucket.fill_milk".
Bisecting found two listeners added to the mod bus as lambdas,
`modBus.addListener((RegisterClientTooltipComponentFactoriesEvent event) -> ...)`, in a `FormulaTooltips.register`.
Written as static methods and added by method reference from `McRemixClient`, as the mod's other client listeners
are, the client starts. Keep mod-bus listeners as method references.

**JEI pages as Create's.** All fourteen of this mod's tabs (Furnace, Furnace Heat, Striking Blooms, Melting, Alloying,
Settling, Fermenting, Boiling, Electrolysis, Steel Furnace, Steel Furnace Fuel, Vat Mixing, Pressurizing and Arc
Furnace) are laid out and drawn as Create lays out its basin pages, so they sit beside Create's tabs as one set
(`Page`): 177 by 103, what goes in along the bottom on the left in Create's slot frames (each item once, with how many
of it, as Create condenses them), what comes out on the right under Create's down arrow (a chance output in Create's
dotted frame with Create's chance tooltip), the machine in the middle (`Scene`) drawn from Create's angle, lit and
moving as Create draws its own and standing on Create's shadow or on the glow of what heats it, and a bar along the
bottom, Create's heat bar or plain bar, giving the heat, time, speed, charge or energy. A slot on the bar's end cycles
through what heats the machine that hot from below, each with a note on how. Hovering the bar says more: hotter is
faster, a big crucible is faster, the heat the Furnace's bonus starts at, the least speed a Pressurizer needs, what
charge is, the power the Arc Furnace needs to melt at all.

What is drawn: the lit Furnace and Steel Furnace, facing us; the crucible, its pot holding the recipe's molten metal and
its shaft turning, over the heat (a campfire for Warm, lava for Hot, Create's blaze burner, fed for Searing and
superheated for Blazing); a bloom jumping on the Stone Anvil; Create's basin filled nearly to its brim with the
recipe's fluid and its items floating on it, so they show over the rim, over a blaze burner for Boiling and with an
Electrolyser on its side, both electrodes in, for Electrolysis; a steel vat on its cone and legs with a door on its
side and a steel mixer's cog turning on its front; the Pressurizer under its vessel, its needle trembling at the
recipe's least speed; and the Arc Furnace melting, both electrodes in. Three blocks tall with its heat, a heated
Pressurizer stands a block higher than the rest so its fire sits on the bar rather than across the words on it, and
`Page.besideFire` keeps the words on other heated bars clear of the fire (Boiling's "Superheated" leaves its time to
the tooltip). A vat's doors and stand come from model data, which Create's GUI blocks do not pass, so
`Scene.block(state, ModelData, ...)` renders through `BlockRenderDispatcher.getModelRenderer().renderModel` with
`VatLook.doors` and `VatLook.stand`. `BasinSlots` is gone.

Some words changed with them: the Arc Furnace's bar reads "16 kJ: 10s at 1.6 kW", the time on its arc's 20 V, as
Electrolysis reads "100 C: 10s at 10 A", with the 400 W under which the arc only warms the hearth in its tooltip;
Vat Mixing reads "3.3s a batch at 64 RPM"; the Furnace Heat tab's notes say lava, fire and soul fire go "under it";
the Steel Furnace Fuel tab sets each fuel out as a table of heats against mB a tick beside the furnace, with the pump
speed that moves each in the line's tooltip.

**Tests.** 318 GameTests; new: `everyDrawingHoldsWhatItsFormulaSays`, `writtenFormulasCountTheirAtoms` and
`compoundsShowTheirFormulas`. No GameTest reaches JEI's screens, so the pages were checked in a dev client, every tab
in turn.

## 32. Taran's nine changes (0.26.0)

Taran's list of 2026-10-27 (13:01), nine changes, and a tenth at 13:08: a cog right-clicked into a casing goes in.
Built on 0.25.0. Taran answered three cards: the brass bracket stays the clock bridge already drawn (card A), the Brass
Mechanical Pump gets a handwheel valve (card B), and steel boilers run on piped steam only (card C). The rest are
Claude's readings of the list, in project memory (`nine-changes-build-choices.md`).

**Element symbols.** A material of one element shows just its symbol on its tooltip, in its element's colour, with
nothing written out under it (`StructuralFormula.isElement`; `FormulaTooltipRenderer` draws the symbol alone). Iron,
copper, gold, zinc, aluminium and titanium on their ingots, nuggets, sheets and blocks (titanium's sponge too) and on
their melts and every bucket of those; molten sodium; and carbon on diamond, the diamond block and the Carbon
Electrode. `tools/gen_assets.py` writes them as one-atom formulas. Copper is drawn copper, gold gold and zinc lavender.

**Brass, cleaner (Taran: no red, thicker shafts, no rings, a new bracket).** The brass clockwork texture, casing and
chain drive are smooth polished brass: a bright bevel round a plain plate with one fine inset line, plain bushings
where shafts come out, and no rubies, rosettes or other red. The arbor is 3 pixels across where it was 2
(`clockwork_arbor`), with no collars on it. The bracket is a clock bridge (`clock_bridge_model`, card A): a thin pierced
plate standing over the part on two legs, a bearing ring round the shaft at its heart, its feet screwed down by a
strip; a cog's has two bridges either side of the wheel. The old bracket textures are gone.

**The Electrolyser (Taran: fewer red, blue and brown pixels).** A moulded black Bakelite head on its steel plate, its
terminals Bakelite collars each marked by a single thin red or blue band, with tinned steel clamps
(`electrolyser_poles_texture`, `electrolyser_plate_texture`), where the copper clamps and coloured collars were.

**Ingots and sheets in Create's style.** This mod's ingots, nuggets and sheets (steel, aluminium, titanium, blister
steel, the PVC sheet and Bakelite) are drawn as Create draws its own (`create_item_texture`): Create's brass ingot,
nugget and sheet, each pixel numbered by the shade of brass it is in, repainted in the material's nine shades, cooler
or warmer in the shadows as Create's zinc is; blister steel has bumps raised over its lit faces.

**The Brass Mechanical Pump's handwheel (card B), and no Brass Electric Pump.** The Brass Electric Pump is gone
(`RemovedBlocks` turns placed ones, and those in inventories, into Power Grid's electric pump; one left standing keeps
its block entity, `MetalElectricPumpBlockEntity`, which is also valid on Power Grid's block so it still ticks there,
going as Power Grid's at most 256 RPM). The Brass Mechanical Pump (`RatedPumpBlock.Throttled`, its block entity
`RatedPumpBlockEntity`) has a handwheel on a stem rising out of its body, with Create's flanges and a shallower
impeller under it (`brass_pump_models`, from Create's pump models kept in `tools/create_pump_models.json`). Holding
right-click on the wheel opens Create's value board, a slider from 1 to 24 mB a tick: 24 is all a brass pump moves at
its 96 RPM top speed, since Create's pump moves half its speed in mB a tick and a line through brass goes at half pace
(`RatedPumpBlockEntity.topFlow`). `FluidNetworkMixin` caps a line's transfer each tick at the lowest setting of the
brass pumps in it. A pump placed before 0.26.0 lets all through until it is turned down. The value box sits on the
wheel's face whichever way the pump faces (`HandwheelBox`), and the pump's shape takes in the wheel.

**Steam engines and boilers.** An engine drives a shaft of any material where Create's engine turns its own: this
mod's shafts and cogs are built on Create's powered shaft block entity (`TieredKineticBlockEntity`), so Create's engine
drives them as they are, and Create's own andesite shaft is swapped for Create's powered shaft as before. An engine
holds nothing (Taran), so the shaft it turns needs a bracket or support within its span like any bare part
(`FrictionPoints.mustBeHeld`, which counts Create's powered shaft as bare, and `PartSwaps` keeps a held shaft held across
the swap). `ContraptionMixin` carries this mod's shafts on contraptions as themselves, where Create carries its powered
shaft as an andesite one. The boiler's gauge is drawn in its tanks' metal (`FluidTankRendererMixin`,
`ModPartialModels.boilerGauge`): brass, iron at each stage of rust, steel, and Create's copper weathered with its tank.
A steel boiler (card C) boils no water and takes no heat from below: pressurised steam piped in is all that runs it,
every 10 mB a tick a level, and its goggles show Size and Steam in place of Water and Heat (`PressureBoilerData`). The
steam engine Ponder scene says so, its steel boiler running on steam.

**Cogs into casings (13:08).** A cog or large cog used on a placed casing goes into it (`CogsIntoCasings`): the casing
becomes that casing's encased cog, turning across the clicked face, as the cog would placed against that face, and the
casing pops back out of that face, since Create never uses a casing up when it encases a part and an encased cog gives
back only the cog. Sneaking places the cog beside the casing as before; a deployer holding a cog does it too.

**The Pressurizer.** Taran: rotation into the bottom half's left or right side; fluids and items in and out at the top
half's sides but not its top, where the valve is; the model reaching out to pipes it joins; square, with no staggered
corners; and the bottom half recessed round its shaft faces as the chain drive is, so shafts do not z-fight.
- *The shaft.* Its axis runs across it, left to right of the dial (`getRotationAxis` is the facing turned clockwise),
  and it has a shaft on both those sides (`hasShaftTowards`). Placed, its dial faces the player; a shaft ahead or
  behind it turns it a quarter so a side meets that shaft (`getStateForPlacement`). `PressurizerRenderer` and
  `PressurizerVisual` draw a whole shaft through it.
- *The vessel takes everything.* The body takes no pipes or funnels at all (`PressurizerBlockEntity.opensTo`), but one
  from before 0.24.0 with no room for a vessel still takes them at its top. The vessel has a block entity of its own,
  `PressurizerVesselBlockEntity`, which hands pipes and funnels on its four sides the Pressurizer's feed and output and
  what it has made (`throughVessel`); its top takes nothing. An empty hand on either block takes out what it made.
- *Nozzles.* The vessel has a north, east, south and west property, true where a pipe beside it is open towards it
  (`PressurizerVesselBlock.piped`, kept up in `updateShape`); each draws an 8 pixel square nozzle from the tank out to
  the block's edge, where Create's pipe clamps its drain flange over its end, and its shape grows to match. The vessel's
  blockstates are multipart, the titanium one per patina.
- *The model.* The body is framed as Create's chain drive is (`pressurizer_body_elements`): slabs round the edge, and
  the two shaft faces sunk 0.95 pixels inside the frame, so the shaft's end does not flicker against them; the back is
  plain casing and the underside sooted casing, with no ports. The vessel is a square tank 12 pixels across
  (`vessel_elements`), its top texture drawn square to match.
- *Old ones.* `PressurizerBlockEntity` saves `SideShaft`; one without it (from 0.24.0 or 0.25.0, shaft at its back, or
  before 0.24.0) turns a quarter on its first tick so a side meets what drives it, keeping its vessel or putting one up
  if there is room, its vessel's nozzles set from the pipes beside it. Pipes and funnels on an old one's body are left
  with nothing to join and have to move up to its vessel.
- *Ponder, JEI and words.* The Ponder scene drives it from its west side through a small cog, a large cog behind and a
  gearbox, and shows a pipe coming in at the vessel's side as its nozzle comes out. JEI draws its shaft turning through
  its sides. The tooltip and Ponder words say where the shaft and pipes go.

**A test that went by where it stood.** `lavaMeltsAluminiumPipesButNotIron` expected the first of its two aluminium
pipes to melt. Which of two aluminium parts gives way first goes by their positions (each takes up to a second more,
`Overheating.check`), and once one melts the line stops and the other, with nothing running through it, cools; with the
new tests the test stood where the second went first. It now takes whichever melted.

**Found in game.** Two things a dev client showed that no test reaches, both fixed and looked at again:
- *Black shaft ends in the Pressurizer's sides.* The shaft drawn through it ends in the recesses inside the block, and
  an opaque block keeps no light inside it, so the shaft there was drawn unlit. Both Pressurizers now let light in
  (`noOcclusion`), as Create's chain drive and encased blocks do. One placed before 0.26.0 keeps the dark light saved
  in its chunk until something works it out again, so `PressurizerBlockEntity.upgrade`, which turns an old one, relights
  its block (`checkBlock`).
- *Every metal's gauge kept copper fittings.* Recolouring Create's boiler gauge moved its copper casing along the
  metal's palette, but the post holding its needle and the bands round its sides are brighter than any copper shade it
  maps, so they stayed copper on brass, iron and steel. They are moved along the light end of the metal's palette too
  (`GAUGE_FITTINGS` in `tools/gen_assets.py`), so only the glass and the dial face keep their own colours.

**Tests.** 324 GameTests; new: `cogsGoIntoPlacedCasings` (from the top, a side and the front, a large cog, Create's
cog into Create's casing, in creative, sneaking, and a deployer), `enginesDriveAnyShaftButHoldNone` (a brass shaft in
its bracket and a steel one a gearbox holds turn at Create's speed and stay themselves; Create's helper is refused
where only an engine is, and an engine's shaft drops when its gearbox goes), `brassPumpHandwheelsSetTheMostTheyLetThrough`,
`theBrassElectricPumpIsPowerGridsNow`, `steelBoilersRunOnPipedSteamAlone`, `itsShaftGoesInAtEitherSide` (in place of
`itsShaftIsAtItsBackOnly`), `onlyItsVesselsFourSidesTakePipes` (in place of `onlyItsSidesAndUndersideTakePipes`) and
`oneFrom025TurnsASideToItsShaft`; `compoundsShowTheirFormulas` also checks the symbols of one-element materials.
Textures, models, the gauge, the value board and the Ponder scenes were checked in a dev client.

## 33. Stability for supports, Strength for shafts and cogs (0.27.0)

Taran's ask of 2026-10-29 (19:45): only supports have a Stability, their top speed; shafts and cogs have a Strength,
their load; a shaft or cog in a support turns as fast as the support allows, not the lower of the two; and parts reach
further without a support. Built on 0.26.0. Taran answered three cards: parts reach twice as far (card A), only shafts
and cogs break from load (card B), and Stability is named in steadiness words (card C). The rest are Claude's readings,
in project memory (`stability-strength-cards.md`).

**The limits.** `FrictionPoints.Limits` says what each block's limits come from. `Limits.ofPart` is a shaft or cog:
its top speed is its bracket's or casing's alone where it has one (`speed()` takes the holder before the part), and its
load its own material's wherever it is, bare, bracketed or encased (`load()`). `Limits.ofBlock` is everything else of a
material, a gearbox, clutch, gearshift, chain drive, machine, pump, mover or Create's crushing wheel: a top speed of its
own where it is a support (and the crushing wheel), and no load limit at all (`load()` is null). `KineticMaterial`'s
`slower` and `weaker`, which picked the lower of part and holder, are gone. So `KineticLimits.exceeded` finds a load
breach only on a shaft or cog, which breaks itself, and a speed breach on a support, which grinds: a held part's bracket
comes off or its casing is lost (`snapHolder`), and anything else breaks and drops. A wooden shaft is still the fuse;
a wooden gearbox, clutch or gearshift no longer is. The speed controller's top-slot cog keeps no top speed of its own,
as before, so the controller still drives it past brass's 96 RPM, but it keeps its Strength. The goggle lines for a
bracket or casing wobbling loose are gone, since load no longer breaks one; goggles read "Stability: up to 256 RPM"
on a support or a part in a bracket or casing, and "Strength: up to 4,096 su" (or "takes any load") on a shaft or cog.

**Reach (card A).** `KineticMaterial.span` is doubled: wood and brass 2, andesite, copper and iron 4, steel, aluminium
and titanium 6, and `MAX_SPAN` is 6. `ShaftSupport.neighbourChanged` re-checks that far down a line, and the shaft
tooltips (`SPANS` in `tools/gen_assets.py`) and the action bar line say so.

**Tooltips (card C).** `KineticRatings.of` says what an item's tooltip rates, in common code so tests can reach it: a
shaft or cog its Strength; a support (gearbox, clutch, gearshift, chain drive, bracket, machine), Create's crushing
wheel and a casing (`EncasingCasing.of`, the Stability it gives what it encases) its Stability; anything else nothing.
`KineticTooltips` draws one line where it drew two. `Stability` runs Wobbly (wood's 64 RPM, red), Shaky (brass's 96,
gold), Steady (andesite's 128, yellow), Stable (copper's and iron's 256, green), Very Stable (steel's and aluminium's
512, aqua), Rock-solid (titanium's 2,048, light purple). `Strength` takes the old Stability words for loads, Flimsy to
Unbreakable. With goggles on they give the RPM or su. The lang keys are `mcremix.tooltip.stability.*` and
`mcremix.tooltip.strength.*`; `mcremix.tooltip.max_speed.*` is gone. Item summaries are split
(`part_summaries` and `support_summaries` in `tools/gen_assets.py`), so a shaft's speaks of its load and reach and a
gearbox's or bracket's of its top speed, and the ingots and the brass pump say which is which.

**Ponder.** The supports scene is on a 9 by 9 plate: a copper gearbox holds four copper shafts west, two oak shafts east
(the spot past them too far) and six steel shafts north, and they drop nearest first when it goes. In the brackets
scene the shafts stay when the oak bracket grinds off, since the copper bracket still holds the line within copper's
four; in the material tiers scene the oak shafts drop only where no oak bracket is left in reach. The texts of the
supports, brackets, casings, wood fuse and tiers scenes say what sets the top speed and what carries the load.

**Tests.** 324 GameTests, plain and 330 with `-Pcompanions`. Changed: `barePartsGoOnlyWhereSomethingHoldsThem` (copper
four out, birch and brass two, steel six; Create's helper runs Create's shaft on from a gearbox to the end of andesite's
reach and no further), `tooltipsRateEveryMaterial` (each level's words in the lang file; supports, casings and the crushing
wheel rated for Stability alone, shafts and cogs for Strength alone), `encasedPartsTakeTheirCasingsTopSpeed` (in place
of `encasedPartsTakeTheSlowerOfPartAndCasing`), `onlyShaftsAndCogsGiveWayUnderLoad` (in place of
`bracketsAndCasingsGiveWayUnderLoad`: a copper bracket or casing on an iron shaft carries a load past copper's, and
copper inside an iron casing breaks), `woodenGearboxesTakeAnyLoad` and `woodenClutchesAndGearshiftsTakeAnyLoad` (in
place of the fuse tests: they turn on under a load past wood's, and a birch shaft after the gearbox gives way), and
`frictionPointsGrindAboveTheirSpeedLimit` (Create's andesite shaft in a copper bracket carries 192 RPM). The machine,
mover and vat mixer tests check that those supports take any load.

## 34. Taran's six changes (0.28.0)

Taran's ask of 2026-11-02 (13:23), on top of 0.27.0: steel rusts, but only to the first level; vats connecting to
inventories is bugged, and they should connect to funnels; titanium Pressurizers turn random colours without heat;
Pressurizers have the wrong texture in the hand; metal casting recipes should be in JEI; and Ponder scenes need a pause
button. Taran answered two cards: steel rusts wherever iron does (parts, machines, pipes, pumps and tanks, and so their
vats and boilers, wet only, never past the first stage), and a funnel goes on the vat's bottom layer, its scaffolding.
What was wrong with vats and inventories was not answered, so Claude reproduced it and chose a reading (below). Both are
in project memory (`six-fixes-cards.md`); Claude's own calls are in `six-fixes-build-choices.md`.

**Steel to its first stage.** `KineticMaterial.lastStage()` and `FluidPartMaterial.lastStage()` are EXPOSED for steel and
OXIDIZED for everything else, and `FluidPartMaterial.STEEL` now weathers, so steel pipes, pumps, electric pumps and
tanks rust as iron's do, by `Patina` (their vats and boilers with them). `Weathering.lastStage(block)` says how far any
block goes; `Weathering.randomTick`, `next`, `KineticVariant.canWeather`, `Patina.ages` and the rusting parts all stop
there, so a steel block stops taking random ticks once rusted. `Weathering.pastLastStage` and `backToLastStage` find steel
that rusted further before 0.28.0 (its weathered and rusted part blocks, waxed or not, and pipes, pumps and tanks at
WEATHERED or OXIDIZED patina): `BlockMixin` and the `Rusting*Block`s keep it randomly ticking until its next random
tick turns it back to its first stage, keeping its facing, axis and waxing, and `Brackets.weather` does the same for a
steel bracket on a shaft. Those blocks stay registered so old worlds load, but `ModCreativeTab.shown` leaves them out of
the creative tab, which is also where JEI's list comes from. `tools/gen_assets.py` (`past_last_stage`) writes no waxing
recipes for them (the eighteen `waxing/waxed_{weathered,rusted}_steel_*` files are gone) and acid recipes for the exposed
stage only, steel pipes, pumps, electric pumps and tanks included; it draws exposed steel pipes, pumps, tanks (and vat
sides), the steel electric pump and the steel boiler gauge and dial with steel's rust spots. `Leaks.leaks` only lets a
part leak at its material's last stage when that is OXIDIZED, so steel never leaks or drips.

**The titanium Pressurizer's colours.** Its vessel, `PressurizerVesselBlock.Tinted`, carries `Patina.PROPERTY` for its
temper colour but is no `MachineBody`, so `Patina.has` counted it and `Weathering` aged it as copper: it went gold,
purple and blue with no heat. `Patina.has` now leaves it out, and `PressurizerBlockEntity.matchVessel` sets the vessel
back to its Pressurizer's colour the first time the Pressurizer ticks after loading, which mends vessels in worlds from
0.19.1 to 0.27.0.

**Pressurizers in the hand.** The item models (`pressurizer.json`, `titanium_pressurizer.json`) lift the vessel over the
base, above y 16, with no face UVs, so Minecraft worked them out from where the faces lay and reached off the sprites into
other textures on the atlas. `vessel_elements` now builds the vessel where the block has it and `lifted`
raises each element with the UV it had there (`auto_uv`).

**The vat bug, and Claude's reading.** On the server items came out as they should (a chest, a barrel and a depot beside
or under the scaffolding all filled), so the bug read as the look: the outlet pipe from 0.22.1 ran to one inventory
only, was drawn from the middle of one block of the scaffolding rather than under the middle of the cone on 2- and
3-wide vats, never ran to an inventory beside a corner block, and was partly stale after a block beside the scaffolding
changed, since Minecraft only rebuilds the sections next to a change. `Vat.ports(floor, width)` now lists every place an
item can come out, under each block of the scaffolding and beside each block on its outer sides (21 on a 3-wide vat),
each with a bit of its own; the server pushes into them in that order (`pushOutputs`, as before). `VatLook` works out
which connect on the client (an inventory with an item handler on that side, a belt that carries items, a funnel facing
away and extracting) and keys the stand's model by them (`VatShellModel`), and `VatParts.standBoxes` draws a pipe 4 px
across from the outlet to each, along the vat and then out to the side, or down into an inventory under a block, with a
rim against what it meets; the pipes are cut into boxes that do not overlap (`pipes`) so no faces fight. The valve's
lever went on a side of the outlet no pipe leaves from (gone since 0.28.1, section 35). `ClientLevelMixin` (client) redraws the whole vat when a block
beside or under its scaffolding changes (`VatLook.blockChanged`).

**Funnels on the scaffolding (Taran's card).** A funnel on a vat's scaffolding finds no block entity there, so
`CapManipulationBehaviourBaseMixin` (on Create's `findNewCapability`, at every return) gives a funnel's inventory
behaviour the vat's outlet when it found nothing (`Vat.standingOn`, `Vat.outletCapability`, `OutletHandler`): what the
vat made, which can only be taken out. It listens to each outlet once and finds it again when the vat re-forms. An
extracting funnel facing out pulls the items out one at a time, as one on a basin does; nothing goes into a vat that
way. The client pipes the outlet to it. The goggles line for waiting items mentions funnels.

**Casting in JEI.** `CastingCategory` is a JEI tab with no recipe data: every `MoltenMetal` into the Sand Ingot Mold and
the Sand Block Mold (90 and 810 mB). The page, laid out as the other tabs since 0.25.0, takes the mold and the metal and
gives the casting and the sand back, draws the crucible tipped 75° over a depot with the mold on it and the stream between,
and says the mold sets in two seconds. The crucible, the depot and the belt are its catalysts.

**Ponder pause.** `PonderUIMixin` (client) adds a button 28 px left of Replay, with the forward key (W unless it was moved)
as its shortcut, since Ponder's other buttons take the other movement keys. Paused, the scene is held as Identify holds
it, by the same checks: no ticks (`tick`), and the scene, its text and anything that asks Ponder for its frame time (Create's
turning shafts) drawn at the frame it stopped at (`renderWindow`, `renderOverlay`'s second check, `getPartialTicks`),
but its text stays up. Replay and moving to another scene play again. The button shows a pause sign while the scene plays and a
play sign, lit, while it is paused (`textures/gui/ponder_pause.png`, from `gen_ponder_pause`), and its name under it when hovered
(`mcremix.ponder.ui.pause` and `.play`).

**Ponder.** The vat scene's text says the outlet is piped to inventories, and a funnel on the scaffolding (on the
schematic since 0.28.0) pulls out an aluminium hydroxide.

**Tests.** 329 GameTests, plain, and 335 with `-Pcompanions`. New: `SteelTests.steelRustsOnlyToItsFirstStage` (a steel
shaft, gearbox, large cog, pipe, pump, tank, electric pump and press each beside water stop at their first stage after
600 random ticks and stop ticking, and old rusted and weathered steel, waxed or not, comes back to it in one random
tick), `PressurizerTests.aTitaniumVesselOnlyTakesItsPressurizersColour`, `VatTests.aFunnelOnAVatsScaffoldingPullsOutWhatItMakes`
(an andesite funnel facing out pulls out the four aluminium hydroxide settled from four buckets of liquor, into a hopper,
and nothing goes in by the outlet), `VatTests.aWideVatFillsAnInventoryBesideAnyBlockOfItsScaffolding` and
`VatTests.everyPlaceAVatPutsItemsHasItsOwnBit`. Changed: `PatinaTests` (steel is no longer among the metals with no
patina) and `MachineTierTests` (a wet steel fan stops at its first stage).

## 35. Ponder starts playing, and no valve lever (0.28.1)

Taran's follow-up of 2026-11-04 (16:12), on top of 0.28.0: the pause button works, but Ponder scenes now start out
paused, and they should start out playing; the vat reading of 0.28.0 (the outlet's pipes) was the right bug; and the
tiny pipe under the vat's cone, left from the original model, should come off (Taran's screenshot of a copper vat on a
chest showed the valve lever opposite the outlet's pipe).

**Why scenes started paused.** Ponder opens from an item's tooltip by holding W, and W is also the pause button's key
(section 34). Ponder's `PonderButton.keyPressed` runs its callback whenever its key matches, and Minecraft hands a
screen the key's repeats as well as its press, so the held W went on toggling the pause after the scene opened, and
Ponder came up paused (or flickering) until W was let go. `PonderPause.Button` now takes the key only when it is
pressed afresh: built while the key is down (as it is when Ponder opens on W, and again on a resize), it is unarmed and
swallows the key's presses until `PonderUIMixin`'s `tick` hook (`tickKey`) sees the key up; after each press that
toggles, it waits for the key to come up again, so holding W pauses once and no longer flickers. The button with the
mouse is unchanged, and a Ponder opened another way (JEI, `/ponder`) takes W at once.

**The valve lever.** `VatParts.standBoxes` no longer draws the lever on the outlet, and `route` no longer notes the side
each pipe leaves from, which only the lever used (nor the `LIGHT` skin). The outlet, its flanges and the pipes to each
inventory are unchanged; with nothing to empty into, the cone is still closed at the bottom.

**Tests.** No new GameTests: both are client-only, checked in a dev client (the test report).

## 36. The new dye colours (0.29.0)

Taran's colours of 2026-11-14 (design/new-colours.md in the shared folder, from the distillation design's cards): the
coal tar dyes add colours vanilla lacks, **mauve, indigo, malachite green and maroon**, and a pale shade of each mixed
with white, **lilac, periwinkle, mint and rose**, on everything vanilla and Create dye, with glazed terracotta after
Victorian encaustic tiles. The four dyes' own recipes (aniline and the rest) belong to the distillation build's stage 5;
until it adds them they have **no way to be made** and are in creative only (Taran's card, 2026-11-15). The pale shades
mix from them with white dye, two at a time, as pink does from red.

**Eight more DyeColors.** Minecraft's sixteen colours are an enum, and vanilla and Create build their tables from it, so
the eight are added to it: `DyeColorMixin`, at the end of DyeColor's static initialiser, makes eight more constants
through its constructor (`DyeColorAccessor`, an invoker on `<init>`), with ids 16 to 23, puts them into the enum's own
array of values (found by type, as its name differs between mappings, and set through `Unsafe`, as it is final), and
makes `BY_ID`, `BY_FIREWORK_COLOR` and `CODEC` again from all 24. Each constant is named as its colour is
(`MALACHITE_GREEN`, serialised `malachite_green`), since Create names some models by the constant. Their values are in
`colour/NewColour.java`: the dye colour (what fleece, leather, banners, beacons and fireworks take), a map colour, a
firework colour, a sign text colour, and the vanilla colour each is nearest.

Because everything made from DyeColor after it starts has them, most of vanilla and Create needs nothing more: beds'
textures (`Sheets.BED_TEXTURES`), item-rendered shulker boxes, fleece colours, collars (wolves and cats), leather dyeing,
firework stars, sign text, banner patterns and the loom, the beacon, and Create's `DyedBlockList`s. Create registers its
seats, sails, valve handles, toolboxes, postboxes, table cloths and nixie tubes for every colour there is, so
`create:mauve_seat` and the rest exist with no code here; their files (below) are in Create's namespace.

**The places that hard-code sixteen**, each patched:
- `SheepMixin`: a sheep keeps its colour in the low four bits of a byte beside its sheared bit (16); a new colour also
  sets bit 32. Its loot table is `mcremix:entities/sheep/<colour>`. `SheepAccessor` adds each wool to the table of what a
  sheep is sheared for (`Colours.setup`). Sheep never spawn in the new colours.
- `ShulkerBoxBlockMixin`: `getBlockByColor`, for dyeing a shulker box. Vanilla asks it for every colour while it starts,
  before mods register blocks (dispenser behaviours), so then it gives the plain box, and `Colours.setup` registers the
  dispenser behaviour for ours.
- `BlockEntityTypeMixin`: beds, banners and shulker boxes in the new colours may hold vanilla's block entities.
- `SheetsMixin` (client): shulker boxes' textures are listed by name for sixteen; the list is made again from DyeColor.
- `LlamaDecorLayerMixin` (client): a llama's carpet texture, by colour id.
- `MapBannerMixin`: a banner on a map shows as the flag of its nearest vanilla colour.
- `TropicalFishMixin`: the one fish in ten that spawns in random colours picks from vanilla's sixteen, so nothing
  living has the new colours unless dyed.
- `FireBlockAccessor`: wool and carpets burn as vanilla's do. `DyeHelper.addDye` gives Create a light and dark of each.

**Blocks and items** (`colour/ColourBlocks.java`), for each colour, from vanilla's own classes and with properties
copied from vanilla's purple ones: dye (`DyeItem`), wool, carpet, concrete, concrete powder, terracotta, glazed
terracotta, stained glass and pane, candle and candle cake, bed, banner and wall banner, shulker box. They are in this
mod's tab and in vanilla's Colored Blocks, Functional Blocks and Ingredients tabs after pink's (`Colours.fillTabs`).

**Files** (`tools/gen_colours.py`, run last by `gen_assets.py`). It reads the Minecraft client jar, Forge's universal jar
and Create's jar from Gradle's caches, so `./gradlew compileJava` must have run first. Vanilla's and Create's purple
files are the templates: every blockstate, model, loot table, recipe, tag and name either has for purple is written
again for each colour, vanilla's in our namespace and Create's in its own. Glass, panes, candles and candle cakes say
their render type in their models. Wool, carpet and bed dyeing take any colour, so vanilla's 16 recipes for each are
written again (over vanilla's, in its namespace) to take ours too. Bed and shulker textures go in vanilla's namespace,
where `Sheets` looks them up by colour name.

Textures are vanilla's and Create's own, recoloured: each colour has a source (mauve and lilac from magenta, indigo from
blue, periwinkle from light blue, malachite green from cyan, mint from lime, maroon from red, rose from pink); the
pixels that differ between the vanilla colours of a texture (white left out, as its bed's pillow differs) are the dyed
ones, and each is moved in OKLab by the new colour's offset from the source's, keeping vanilla's shading, so a bed's
frame, a candle's wick and a postbox's metal stay as they are. Drawn here instead:
- the four coal tar dyes, as a heap of crystals with a lustre (aniline dyes crystallise), and the pale shades in
  vanilla's mixed-dye shape (pink's, lime's);
- the glazed terracotta, after Victorian encaustic tiles: each is a 32x32 figure symmetric under quarter turns, and the
  tile is its top left quarter, so four tiles turned as vanilla's (facing north, east / west, south) make the figure, and
  four figures' corners meet in a smaller one. Mauve a quatrefoil, lilac fleurs-de-lis, indigo an eight-pointed star,
  periwinkle interlaced rings, malachite green a Greek key, mint a four-petalled flower, maroon nested lozenges, rose a
  roundel; the ground is the colour, the inlays cream and a dark of the colour.

**Tests.** 337 GameTests, plain, and 343 with `-Pcompanions`. New, in `ColourTests`: the eight join DyeColor and are
found by id, name, firework colour, codec and `valueOf`, and each dye is its colour's `DyeItem`; Create has its seven
dyed blocks in each and dyes a white seat mauve; pale shades mix from their dye and white, and no recipe makes the four
dyes; wool, carpets, glass, candles, banners, beds and shulker boxes are made and dyed as vanilla's (mauve wool dyes red
and mint, red wool mauve); beds, banners and shulker boxes keep their block entities; concrete powder sets and wool
burns; a sheep keeps each colour through dyeing, saving, loading and shearing, is sheared for its wool and goes back to
red cleanly; an indigo collar loads, rose leather is rose, mint sign text comes back mint and a mauve banner shows on
maps as magenta. (This says more than 0.29.0's tests checked; section 38 has what they did, and what they check now.)

## 37. Catwalks, railings and decor blocks (0.30.0)

Stage 6 of the distillation build (`design/distillation.md`, "How the build splits", Taran, 2026-11-15): catwalks,
railings, caged ladders, creosote timber and argon tubes, decorative blocks that should feel real the way Immersive
Weathering's do. Taran answered three cards: catwalks, railings and caged ladders are steel only; a Spout pours creosote
on timber (250 mB a stripped log, 100 mB a plank); and creosote timber and argon tubes are built now with no recipes,
creative only, until creosote (stage 1) and argon (stage 4) exist. They are in project memory (`decor-blocks-build.md`).

**Where it lives.** Everything is apart from the files the other stages edit, so the build threads can work at once:
`registry/ModDecor.java` (registered from `McRemix` after `ModBlocks`), the `decor` package, `ponder/DecorPonderPlugin`
and `DecorScenes` (added in `McRemixClient`), `tools/gen_decor.py` and the `DecorTests` GameTests. `gen_assets.py` calls
`gen_decor.run` last, after `gen_colours` (section 36), passing itself; `gen_decor` uses its helpers and adds its lines
to the lang file and tags `gen_assets` wrote rather than owning them. Thin faces have their UVs kept half a pixel inside
the sprite (`inset`), since a face whose UVs sit on a sprite's edge picked up the next sprite on the atlas (orange
specks from Create's seat).

**Steel catwalks.** `CatwalkBlock`: bar grating 2 px deep in the top of the block, so it lies flush with a floor beside
it, banded by a 4 px flat bar along each side that does not run on into another catwalk, or into catwalk stairs
climbing along that side. Waterloggable, and the sky shows through it, but rain does not: its collision is just big
enough for the game to count it solid, so rain stops on it and what is under it stays dry, which its tooltip says
rather than claiming water passes through. Its side flags turn and mirror with a structure, as worldgen places one
without updating its shape. 3 from 3 steel sheets and 2 steel nuggets.

**Catwalk stairs.** `CatwalkStairsBlock`: two grating treads on sloped flat-bar stringers, climbing the way you face.
Each side with no flight beside it gets a handrail (`LEFT`, `RIGHT`: posts, a sloped rail and a knee rail), so stairs
side by side make one wide flight railed only outside. To collide with, both halves of a rail stand 2.75 blocks above
the stairs' foot (`RAIL_COLLISION`), for where one stairs meets the next up: there the lower one's rail has to stand
higher than a step up (0.6 of a block) from the upper one's lower tread, which is half a block above the lower one's top
tread. When it stood two blocks up, half a block above that tread, a player walking down at a slant stepped onto it and
off the side. 2 from 3 catwalks.

**Keeping them inside the rails.** The game looks for a block's collision only for what stands less than two blocks
above that block's foot, so a rail above that line stops a step but not a player who rises past it: one who jumps on the
stairs, or runs off a tread over the stairs below, leaves where the game looks for that stairs' rail, and it would carry
them into it and out through it (in a model of vanilla's movement, with the jump already held low, 12,866 of 102,960
runs down a flight of seven, all jumping or hopping). A step up cut short by a catwalk overhead does it too: the game
then tries the move again from the raised box, which looks for nothing one block under the feet, or, for one that steps
up a whole block as a mount or a player with step-up gear does, in the block the feet come back down into. Once a box is
in a shape the game lets it go on through. So `CatwalkStairsMovement` moves anything that lives back out of a rail it
has got into, across the rail to the side its middle is on, and stops it moving on into it (`keepOutOfRails`, looking at
the stairs in the feet's block and the two under it, and ignoring overlaps under a millionth of a block, as a box set
against a rail can be in it by rounding): a player on their own client as soon as they have moved (Forge's player
tick, ending, which comes before the client sends the server where they are, so the server never sees them in a rail),
and a mob, or a mount on its rider's client, before it moves again. Out of a rail of the stairs in the feet's block it
moves them only back into the flight: one standing across the join of a wide flight when the stairs beside goes, and
the other gains a rail round them, still stands on its treads, and moving them out over the gap would drop them. If one
so jumps, it first moves them through that rail into the flight (`intoFlight`, on Forge's jump event): from the upper
tread their feet rise into the block above, where the rail is one of the stairs under them. In the model that
leaves no run down a single-width flight going out through a rail, from those 12,866 and 1,091 of 65,520 down a flight
of three, and none walking down under a catwalk; on a single-width flight a push is 0.14 of a block at most, and comes
almost only while airborne.
Down a two-wide flight 12 of 140,400 runs still leave, every one a sprinting hop from its landing or its top stairs over
the top of a rail lower down, as they did before. And a jump from catwalk stairs, or from a tread's edge with the feet
already over the stairs below, starts at 0.23 a tick at most and rises 0.44 of a block, short of a rail's top beside it
(Forge's jump event). A block's jump factor would not do, as the game takes it from the block under the jumper's middle,
which at a joint is the air over the lower stairs. A jump from anywhere else, such as a landing, is not held.

**Railings.** `RailingBlock`: a railing for each side of the block (posts, handrail, knee rail, toe board), placed on
the edge nearest where you aim (within 0.3 of a block of it, else the side you face); another used on it adds a side,
and broken it drops one for each side, as many as a schematicannon spends printing it (`SpecialBlockItemRequirement`).
A placement asks `canBeReplaced` of the railing aimed at and, if that says no, of a railing in front of the face aimed
at, which takes the side against that face. The method tells which it is asked about by the context's clicked position,
which is the block aimed at the first time and the block in front of the face the second, not by the railing's state,
as two railings side by side can be in the same one. All the sides of a railing share their rust and wax, and a
railing in hand that has rusted or been waxed would give the one it joins its own, so it adds a side only to a railing
rusted and waxed as it is; a bare one, as railings are made, adds one to any, which keeps its own rust or wax. Refused,
a railing aimed at through its open side (at the floor in front of it) takes nothing, and nothing is placed. Set by a
command it is railed on the north, as a railing with no side draws nothing, and a railing placed fresh takes only the
side aimed at. Its collision is a block and a half high. Shapes for railings and stairs are worked out once, at class
load, as the client and server threads both ask for them. 2 from 5 steel nuggets.

**Caged ladders.** `CagedLadderBlock`, a ladder: steel stiles and rungs, and a cage of hoops and bars that starts two
blocks up, above a player's head, as a real one starts above head height (`LADDERS_BELOW`, the ladders of the same
flight under it counted to two, each from the one under it, so a change at the foot runs up). A cage on the second
ladder stood in the way of a player's head at the foot, so nobody could walk in. A ladder also counts again when it is
placed (`onPlace`), as a contraption sets its blocks down without their neighbours updating them, which left a moved
flight with its cages where they were. A climber off to one side of the second ladder would catch the bottom of the
cage's side bars with their head, so there they are steered across into it (`entityInside`): one rising against the
ladder, or whose head the bars have just stopped, as when they climb by jumping (the stop has already taken their upward
speed when the block is told), with their feet in the flight's own column, so one on a ladder or vines beside it is not
pulled across, and narrow enough to fit. Each tick their speed across is set to how far they are under the bar and 0.03
of a block more (`CLEARANCE`), up to 0.15, before drag takes some of it: a strafe key held toward that bar takes back
0.02 a tick in the air, and with less clearance they hung under it; now one far under the bar can be left just short of
it by the first steer, and the next takes them in. One whose keys push toward the side they are off to more than twice
as hard as into the ladder is left alone: steering them against their keys made them bob in and out, and one strafing
into a wall beside the foot is lifted by the wall, so moving them off it dropped them. That is unless the ladder has
stopped them this tick (a key into it, and no speed into it left), as it lifts them wherever they are across it. One who
holds jump and a strafe key toward the side they are off, and no key into the ladder, hangs under the side bar until
they press forward, as the jump key cannot be read there. 3 from 2 steel sheets and 5 steel nuggets.

**Steel's rust.** All four are `FluidPartMaterial.Part`s of steel with `Patina`: they rust only while wet, to the
exposed stage and no further, and wax and scrape as steel parts do. Their properties are set in `ModDecor.steel`, not
copied from iron bars: Immersive Weathering swaps vanilla's iron bars for a block that always takes random ticks, and a
copy carried that over, so rusted or waxed steel kept ticking with nothing left to do.

**Creosote timber.** `CreosoteBlocks`: a log (debarked, by axis), planks, stairs, slab, fence, fence gate and post, dark
and oily like railway sleepers, with the log's sawn end soaked black outside and brown in the heart. They burn as wood:
`CreosoteBlocks.setup` gives fire itself vanilla's odds for them (planks' for the sawn pieces, logs' for the log and
post), so none burns waterlogged. In a hot biome (base temperature over 1.0), by day (from the level's clock: a client's
`isDay` is worked out once, when it joins), under open sky and over air, each of them now and then drips a speck of
creosote from its underside (`weep`, at a spot from `dripSpot` under the timber's occlusion shape: a fence's or gate's
outline reaches the ground under its rails, so drips started in the air below them). Tags: planks, wooden stairs, slabs
and fences, fence gates, `mineable/axe` and `mcremix:creosote_timber`; the log's item is in `logs_that_burn`, for fuel
and charcoal (not the block, or Create's saw would fell a pile of logs as a tree), and the post's item burns as a log
does. `forge:stripped_logs` gets the vanilla stripped logs, which the Spout will creosote. The crafting from creosote
logs is there (4 planks a log; 4 posts from 2 logs; stairs, slabs, fence and gate from planks).

**Posts.** `CreosoteBlocks.Post`: a 6 px pole, standing or lying along either way like a log, waterloggable, for jetty
piles, telegraph poles and fence posts. Posts join where one points at another's side (`SIDES`): the one pointed at
grows a stub of the same pole out to it, so a crossarm meets its pole and a beam sits on a pole's top. A lantern hangs
under a standing post, and under a lying one on a short length of chain (`CHAIN`, set when a hanging lantern, hanging
sign, ceiling bell, spore blossom or chain is below; `getBlockSupportShape` gives a lying post a centre hold
underneath). A torch stands on a standing post only, as on a lying one it would float, and `Post.hookOnly` keeps
brackets and PVC face pipes off the hold for the same reason. Mobs path round posts, as round fences. Rendered cutout
for the chain. Other mods' things that hang from a centre hold, such as Create's blueprints and Immersive Weathering's
icicles, hang from a lying post too, but with no chain, 5 px under it: the chain is drawn only for the vanilla blocks
listed, and keeping the rest off would take a mixin into each mod for a rare look.

**Argon tubes.** `ArgonTubeBlock`, a Power Grid device: a glass tube lying along the face it is set against, with a
nickel cap and terminal at each end (- at the low end, + at the high end). Tubes end to end join, thin collars taking
the place of their caps, but each keeps its own two terminals, since Power Grid cannot link nodes across blocks, so a
line is wired in series with short jumpers. `ArgonTubeBlockEntity` puts a 40 kOhm switch between the terminals that
closes at 800 V and opens below 600 V; lit (`LIT`), the tube glows violet with light 10, and the goggles show its volts
and, lit, its milliamps. Whether it is lit is saved. A loaded tube is left as saved until its circuit has volts across
it again and for 5 ticks after, while it settles, and does so again whenever Power Grid takes it back into its circuit
(`unpaused`) and all the while its chunk or one beside it does not tick its block entities
(`ServerChunkCache.isPositionTicking`): its first ticks come before it has rejoined, and a supply that has not ticked
since its chunk loaded is out of the circuit, so the tube reads no volts. A chunk's block entities tick only while its
tickets make it block ticking, which for a player is within their view distance and a chunk beyond, and while it is
within their simulation distance and a chunk beyond, so within the nearer of the two; and round a force-loaded chunk and
the spawn, where both hold: a tube in a force-loaded chunk, or in the spawn chunks within nine chunks of the spawn's own,
never holds, while one in the spawn's outer ring, ten chunks out, holds as it was until a player comes near. Power Grid
takes a chunk's devices out of their circuits as its tickets stop it block ticking (Forge's ticket level event), so a
supply in the tube's chunk or one beside it is in the circuit whenever the tube is not holding; one two chunks away or
more need not be, and if it stops while the tube's
chunks still tick, as when a server restarts with the tube in the spawn chunks and its supply outside them, the tube has
no volts and goes dark once it has waited. It waits 30 seconds at most, so one saved lit with no supply goes dark in the
end. So a tube held lit between 600 and 800 V stays lit across a reload, and a lit one does not blink off as its chunk
loads. Once it changes it stays lit or dark for half a second (`DWELL_TICKS`), so one on a supply too weak to hold it,
which sags under 600 V as it strikes, blinks rather than flickering every tick. The empty Glass Tube is an item.

**Recipes to come.** `gen_decor.CREOSOTE_FLUID` and `ARGON_FLUID` are `None`. When stage 1 adds creosote it sets the
first to the fluid's id and regenerates: the Spout recipes for stripped logs (250 mB) and planks (100 mB) appear, for
any not already creosote timber. When stage 4 adds argon it sets the second: the Glass Tube's crafting (a glass pane
between 2 iron nuggets, 2 tubes) and the Spout's 50 mB of argon into a tube appear.

**Ponder.** `catwalk/intro` (a ring of catwalks round a steel column six high, railings, a flight of stairs onto the
ring, and a caged ladder from the ring to the column's top, rusting when wet) on the four steel blocks;
`argon_tube/intro` (one tube struck from a voltage source, then three joined and wired in series) on the tube and the
Glass Tube. The tube is also under Power Grid's electric devices tag (`DecorPonderPlugin.registerTags`). Loading a
scene's schematic updates every block's shape from its neighbours, which joined the three tubes before the first was
shown, so the scene unjoins them first.

**Tests.** 345 GameTests, plain, and 351 with `-Pcompanions`. New, in `DecorTests`: `railingsGoOnTheEdgeYouAimAt` (a
railing aimed at through the wall's face, two side by side, a fresh one railed only where aimed, a rusted one taking a
side from a bare one while a waxed one adds nothing, aimed at the floor as a player aims, and a schematicannon's cost),
`catwalksAndStairsJoinTheirNeighbours` (a flight climbing east; a player walking down a flight of two at a slant over
the joint, through `Entity.move`, stepping neither onto the rail nor past it; a jump from the stairs, and from a tread's
edge, held to 0.23, one from the floor not; one in a rail moved back out to the side they came from, either way, and one
clear of it left; and, moved as the game moves a player and then kept out of the rails as their client does, a jump down
a flight of three, a sprint down it with jump held, and walks down it at a slant under a catwalk over its foot, stepping
up 0.6 and a whole block, each kept inside the rail and each needing it; and one standing across the join of a two-wide
flight when one side is broken, left on the other), `aCagedLaddersCageStartsTwoBlocksUp` (a player's height of room to
walk in at the foot; through `Entity.move`, a climber jumping up off to one side stopped by the cage and steered more
than 0.085, one in the middle keeping its speed across, one standing at the foot and one on a vanilla ladder beside the
flight left alone; moved as the game moves a player, one holding forward and a strafe key toward the near bar reaching
the cage, one strafing into a wall beside the foot not moved off it, on a flight facing south and one facing east, and
one strafing so while looking a little toward the ladder, which stops them, steered in and reaching the cage; a ladder
set with a wrong count putting it right), `wetSteelWalkwaysRustOnlyToTheirFirstStage` (all four, through random ticks),
`aCrossarmJoinsItsPoleAndHoldsALantern` (a pole beside it unjoined, the chain going with the lantern, a bell, no bracket
on the hold), `creosoteBurnsAsWoodDoes`, `creosoteDripsFromUnderTheWood` (a fence's drips start under its post or its
rails, a gate's under its posts, lower in a wall) and `anArgonTubeStrikesAt800VoltsAndHoldsTo600` (25 mA at 1,000 V, as
clients are told; held lit at 700 V and saved lit, dark at 500 V; dark at 700 V from the start; one loaded lit with no
supply still lit 40 ticks on, then lit by its supply at 700 V, drawing 17.5 mA, once wired up).

Five reviews went over the change, area by area, each finding checked by a second reviewer. The first found the caged
ladder's cage, the railing's schematic cost and side-face placement, creosote's fire odds the wrong way round and the
argon scene's joins. The second found a tube loaded lit going dark before its supply's chunk ticked, a tube flickering
every tick on a weak supply, railings of different rust or wax merging, a moved flight keeping its old cages, the
off-centre climb, the stairs' jumpable rail, fence and gate drips from the air and the catwalk's tooltip saying water
passes through. The third ran vanilla's movement in a model and found that a climber who jumps still caught the cage,
that one on a ladder beside a flight was pulled into it, that walking down a flight at a slant stepped over the rail
where two stairs meet (the two-block rail had always allowed it), that a bare railing could no longer join a rusted one,
that a tube went dark when its supply's chunk stopped before its own, and two tests that did not check what they said.
The fourth and fifth ran the code itself in those models: jumps and hops still carried a player through a rail where the
game does not look for it, even with the jump held low, and so did a step up cut short by a catwalk overhead, through
the rail one block lower; a climber holding a strafe key toward the near bar hung under it, one steered against their
keys bobbed, one strafing into a wall beside the foot was dropped, and one pushing into the ladder at a slant was then
left hanging; the argon tube's notes had the spawn chunks wrong; and the notes and the Build row were out of date. The
GameTests then showed, through the server's own copy of a player, which steps up a whole block, that such a step under a
catwalk misses the rail of the stairs the feet come down into. Looks were checked in a dev client (the test report).

## 38. Fixes to the new colours (0.30.1)

A review of 0.29.0 (section 36) read Forge's, vanilla's and Create's code for every place a dyed thing is handled, and a
second reviewer checked each finding. Thirteen things the new colours did differently from vanilla's purple were
confirmed; all are fixed, on top of 0.30.0 (section 37), whose files they do not touch.

**Copied properties.** Forge 1.20.1's `Properties.copy` copies neither `isValidSpawn`, `isRedstoneConductor`,
`isSuffocating` nor `isViewBlocking`, and keeps the source's map colour function. So the new stained glass let mobs
spawn on it, carried redstone (and so stopped a chest under it opening), suffocated and blocked the view, and every new
bed showed purple on maps. `ColourBlocks.glass` sets the four again, as vanilla sets them for its own glass, and a bed's
foot shows its colour and its head wool, as vanilla's. Of the other blocks copied, only shulker boxes set any of the
four in vanilla, and the default (a full, solid shape) gives the same answer while closed and open.

**Lists vanilla keeps for its sixteen**, each now given the new colours' things:
- Villagers' homes: the home point of interest lists vanilla's beds' states, made before any mod's blocks exist.
  `PoiTypesMixin` answers `PoiTypes.forState` and `hasPoi` for the head of a new bed, which is where the world asks
  (placing and breaking blocks, loading chunks). Widening the list in place does not work: a point of interest type is
  a record, so changing its states changes its hash, and Forge's registry then loses it when it saves the world.
- Water cauldrons wash the last pattern off a banner and the colour off a shulker box from a table by item;
  `Colours.setup` adds the new banners and shulker boxes to it.
- Dispensers put carpets on llamas from behaviours vanilla registers for its sixteen carpets; the new ones get the same
  behaviour (`DispenserBlockAccessor`, an invoker on `getDispenseMethod`, finds purple's).

**Generated files** (`tools/gen_colours.py`):
- Where Create's tags list vanilla's purple shulker box, the new ones are now listed too, so they are in
  `create:simple_mounted_storage` and `create:single_block_inventories` and work as storage on contraptions and
  trains. Create's recipe-unlock advancements for its dyed blocks are written for the new colours (64 files).
- Vanilla's recipe-unlock advancements for its purple recipes are written for the new colours, and one for each pale
  dye like pink's from red and white (108 files), so the recipe book offers the recipes when you pick up their
  ingredients, as it does vanilla's.
- Carpet and bed dyeing (vanilla's 16 recipes for each, written again to take the new colours, and ours) had the
  category "decorations", which crafting does not have, so they sat in the recipe book's misc tab; they are "building",
  as vanilla's.
- Item models of glass, panes and candles say their render type too: a pane's item is flat, with no block model to take
  it from, and showed opaque.
- The Minecraft, Forge and Create jars are found from the versions `gradle.properties` names, taking the newest build
  when several are cached; before, they were named in the script and the first match taken. It works on Pillow before
  12.1 (`getdata` where `get_flattened_data` is missing), and `gen_assets.py` imports it before wiping the generated
  files, so a missing jar stops the run before anything is deleted.

**Tests.** 349 GameTests plain and 355 with `-Pcompanions`, four of them new. `bedsBannersAndShulkerBoxesKeepTheirBlockEntities` passed with `BlockEntityTypeMixin` removed; it now asks
each block entity type whether it takes each new bed, banner, wall banner and shulker box. Section 36 and the 0.29.0 test
report said more was tested than was: the tests mixed only lilac and rose, saved and sheared only malachite green, and
dyed white wool mauve. Now all four pale dyes are mixed (two each), every colour goes through dyeing, saving, loading,
shearing and loading shorn, and red wool is dyed mauve. New in `ColourTests`: `theNewStainedGlassIsGlass`,
`villagersTakeTheNewBedsAsHomes` (a placed bed's head becomes a home in the world's point of interest records),
`cauldronsAndDispensersTakeTheNewColours` and `theRecipeBookHasTheNewColoursAsItHasVanillas`; and Create's mounted storage
tag is checked with its dyed blocks.

## 39. Fixes to the decor blocks (0.30.2)

A last check of 0.30.0 (section 37), each finding checked by a second reviewer, found two things the blocks did wrong and
a note that said less than the code does, and a check of the two fixes found each one short; they are fixed on top of
0.30.1 (section 38), sharing no code with it, but for one rare case below. Section 37 describes the blocks as they now
are.

**Stair rails in a broken wide flight.** One standing across the join of a two-wide flight stands on both stairs. Break
one, and the other gains a rail on that side, round them; `CatwalkStairsMovement.keepOutOfRails` then moved them out
through it, over the gap, and they fell. Out of a rail of the stairs in the feet's own block it now moves them only back
toward that stairs' middle, where its treads still hold them up. The rails of stairs one and two blocks under the feet's
block push either way, as before: one in those has come down onto them from above. But one standing so on the upper
tread who jumped had their feet in the block above at once, and that rail then counted as a lower one's and moved them
out over the gap all the same; so on a jump `intoFlight` first moves one in such a rail through it into the flight, by
under two thirds of a block, and the jump goes on from there (on the side that moves them: a real player's copy on the
server jumps again as it takes their move, which already has it). Not fixed, as a rare case for decor: when two stairs
of the broken half, one above the other, are gone, the rail the stairs one lower in the remaining half gains can still
move one standing across the join out over the gap, as it is one of the stairs under their feet (in a model, about 8% of
such starts).

**Argon tubes hold by both distances.** A loaded tube held as it was while its chunk was out of every player's view
(below entity ticking), which goes by the view distance. Block entities, and so the supplies Power Grid ticks into
their circuits, also go by the simulation distance, which can be less. So a supply in the chunk next to a tube that a
player could see, past the simulation distance, loaded without ticking and stayed out of its circuit, and the tube went
dark. Holding while a chunk round the tube is past the simulation distance alone (`Level.shouldTickBlocksAt`) was not
enough either: with a simulation distance above the view distance, a tube a chunk past the view, next to a supply's
chunk that Power Grid had paused, went dark. It now holds while its chunk or any beside it does not tick its block
entities by both its tickets and the simulation distance (`ServerChunkCache.isPositionTicking`).

**The caged ladder's steer.** Its notes and `CLEARANCE`'s left out that the steer sets the climber's speed across, which
drag then takes some of: one far under the bar can be left just short of it by the first steer, and the next takes them
in. Only the notes changed.

**Two flaky tests.** `onlyShaftsAndCogsGiveWayUnderLoad` (section 33) failed in 4 of about 20 runs: the copper bracket it
checks weathers as it turns, at a random tick's odds (section 19), and the test wanted it bare. It now takes copper at
any stage. `bracketsStayOnThroughWaxAxeAndWeather` then failed once with companions the same way, its copper bracket
weathered in the three ticks before it is waxed, and takes copper at any stage too. Any test that wants an exact copper
block for more than a few ticks can fail so.

**Tests.** 349 GameTests plain and 355 with `-Pcompanions`, as 0.30.1. `catwalksAndStairsJoinTheirNeighbours` now ends
by standing a player across the join of a two-wide flight, breaking the stairs on one side and checking the other has
railed round them and leaves them where they are, and then by standing them so on its upper tread and jumping, moved as
the game moves a player, and checking they land on it again. The argon change is reasoned from how chunk tickets spread
and from Power Grid's code, not tested: every GameTest chunk is force-loaded, so it and the chunks beside it always tick.

## 40. The glass lab and the first chemistry (0.31.0)

Stage 1 of Taran's distillation design (design/distillation.md in the shared folder, 2026-11-10 to 14; the numbers it
left to the build are in design/glass-lab-build-numbers.md): the glass lab still and bench, wash, wood spirit and coal
tar split into their cuts, and Bakelite's new path from phenol and formaldehyde, all playable a bucket at a time.
Taran's cards of 2026-11-15: just the glassware, no bench block; the thermometer gives a pulse when a cut ends; CO2
sinks and smothers; rutile briquettes are bound with pitch, as electrodes are; about 5 Bakelite to a bucket of coal tar;
the same ethanol per sugar as before. The steel column and crude oil are later stages; creosote timber came with stage 6
(0.30.0) and now takes the still's creosote.

**Lab glass** (`lab/LabGlass`, `LabGlassBlock`). Eight blocks, each glass on an iron retort stand: round flask, glass
column, still head, coil condenser, cow receiver, hot tube, settling flask and separating funnel. Each takes its heat
from what is under it, as a basin does (`LabGlass.heatUnder`), but nothing past Hot: over Searing or hotter it cracks. A
hot piece (over Warm or hotter, or a column or head over a boiling flask) cracks when rain falls on it or water stands
beside it, so a lab needs a roof. Rain falls as vanilla's does (`Level.isRainingAt`), on the top of the stack of
glassware a piece is in: under open sky, through nothing that stops it, so a roof of glass, panes or iron bars keeps it
off as well as stone. The round flask, the bench pieces, the condenser and the cow receiver check themselves every
`CHECK_EVERY` (10) ticks; a glass column or still head stands on its flask, which checks them for water while it boils,
so set straight on heat neither works nor cracks. A cracked piece (`cracked` block state, its own cracked texture)
hisses, and `SHATTERS_AFTER` (100 ticks) later breaks, dropping nothing, and what it held spills as a broken tank's does
(gases escape): a bucket's worth or more makes a source block, so the receiver's flasks and the condenser's water spill
too. A cracked piece set down somewhere else, as a piston or contraption does, has its shatter scheduled again
(`LabGlassBlock.onPlace`), and the still head's pulse is timed by its block entity, so the block's one scheduled tick is
only ever its shatter. Every piece is solid to fluids (`forceSolidOn`), so running water or lava flows round it rather
than washing it away. Cool glass is safe, and glass pipes never crack. Each piece's crafting recipe takes an iron nugget
for its stand; its block model has `minecraft:block/block` as parent, for the display every block item has in hand, in
frames and in slots, and its collision box takes in its stand's rod, turned with the piece.

**The still** (`RoundFlaskBlockEntity`, `StillHeadBlockEntity`, `GlassColumnBlock`, `CoilCondenserBlockEntity`,
`CowReceiverBlockEntity`). A round flask over heat, up to three glass column pieces on it, a still head with its
thermometer on top, a coil condenser on the head's side arm sloping down, and a cow receiver under the condenser's low
end. A bucket of a mixture with a `mcremix:distilling` recipe (`DistillingRecipe`), over at least its heat, comes over a
cut at a time, lightest first, into the receiver's flask under the drip; the next cut waits until that flask will take
it (empty, or holding that cut with room), so two cuts never mix. A batch starts on a full bucket (`batch()`, the
recipe's mixture amount), or on what there is once nothing has come in for `SETTLE` (20) ticks, so a pipe filling the
flask a little at a time gives whole batches; the goggles say Filling meanwhile. A flask just placed or loaded waits
`SETTLE` ticks too (`initialize`), for its pipes to start again. A smaller batch's cuts are whole mB, and what each
falls short is carried to the next batch of that mixture (`owed`, saved with the flask), so lots of any size give a
bucket's cuts in the end. A mixture poured in after something else, so in the flask's second tank, moves to the first
once that is empty, and distils. As each cut ends the thermometer's reading climbs, the still turns the receiver to its
next flask itself, and then the head gives a redstone pulse (`StillHeadBlock.POWERED`, 4 ticks, timed by
`StillHeadBlockEntity`). The receiver takes no notice of a pulse within `STILL_TURN_HOLDS` (20) ticks of the still's own
turn, so a thermometer wired to it by redstone still turns it once a cut. What is left stays in the round flask. The
batch takes the recipe's time (600 ticks) at its own heat, half for each level hotter, half again with cold water in the
condenser and a third with coolant. Cuts marked `close` (acetone and methanol) come over at a quarter of the pace in a
bare still, half with one column piece and full pace with two; a third fits but adds nothing, as the design's numbers
say. The condenser warms a mB of water (or cold water) into warm water, or of coolant into hot coolant, for every 4 mB
of vapour; dry, or with nowhere for that to go, the still waits. The goggles show the thermometer only while something
boils, and an incomplete still names what it lacks: a head, a condenser, a receiver, or fewer column pieces when four
are stacked, which the head's goggles say too. The receiver turns by hand (empty hand) or a redstone pulse; a bucket on
a side takes from the flask on that side, sneaking with an empty hand tips that flask out, and pipes on any side draw
from every flask and the vent, so smart pipes can sort the cuts. Pipes never draw a flask's input back out, only what it
made. A bucket (`LabGlass.useContainer`) takes a whole bucket from the first tank that has one, what it made first, then
what went in while nothing is distilling or cooking it; a bucket of water fills the coil condenser, and an empty one
takes its warm water, then its water; sneaking with an empty hand (`tipOut`) pours out everything a bucket could take,
part-buckets and all, and marks the piece changed, so it is saved and every client sees it. So a still runs by hand
alone. A distilling recipe without exactly one fluid ingredient with an amount, without a result, or whose cuts come to
more than that amount is turned down as it loads (`DistillingRecipe.valid`, a `JsonSyntaxException` the recipe manager
logs), so a broken data pack never reaches a still, and a cut never pours more than the flask gave up.

| A bucket of | At | Cuts, lightest first (°C) | Left in the flask |
|---|---|---|---|
| Wash | Warm | 250 ethanol (78) | 750 warm water |
| Wood spirit | Warm | 100 acetone (56), 300 methanol (65) | 600 vinegar |
| Coal tar | Hot | 150 light oil (120), 250 carbolic oil (200), 250 creosote (250) | 350 pitch |

**The reflux flask.** A round flask with a coil condenser standing on it (the condenser's `upright` shape) cooks what
Create mixes in a heated basin from fluids alone (one or two in, one or two out, no items), a bucket at a time over Hot
heat, 100 ticks a batch, losing nothing: ethylene glycol, from ethylene dichloride and caustic soda, is one. Each result
goes into a tank already holding it with room for it, or into an empty one; with no room for a batch's results the flask
waits and its goggles say Full, rather than cooking and pouring them away. Taking the condenser off ends the batch it
was cooking, so a bucket can take what went in back out.

**Basin reflux** (`BasinReflux`, `BasinRecipeMixin` on `BasinRecipe.apply`). A heated basin recipe that takes ethanol,
methanol or ethylene dichloride loses a quarter as much again of it as vapour (at least 1 mB), in a puff of vapour, so
the same result costs more, unless a coil condenser is fitted to the basin's side (its `basin` shape) with water through
it, which condenses the vapour back for the condenser's usual warm water.

**The bench** (`BenchGlassBlockEntity`, `BenchGlassBlock`). Glassware that does one recipe a batch at a time, filled
and emptied by bucket or pipe (pipes draw only what it made; a bucket takes a whole bucket of what it made first, then
of what went in), and tipped out by sneaking with an empty hand:
- **Hot tube** (`HotTubeBlockEntity`), lying along its axis over a fire with a catalyst inside: it runs the Steel
  Furnace's catalyst jobs that need Hot or less, at the Steel Furnace's pace, and the catalyst wears by the fluid run
  over it. Methanol over **copper mesh** (four copper nuggets, by hand only: its recipe is
  `crafting/copper_mesh_manual_only`, so Create's presses never pack loose nuggets into it; lasts 16,000 mB) gives
  formaldehyde, 250 to 250, at Hot;
  ethanol over alumina gives ethylene, as in the Steel Furnace. The catalyst goes in by hand or funnel and comes out with
  an empty hand.
- **Settling flask** (`SettlingFlaskBlockEntity`): settling recipes with one fluid in and no items, cool (it stops while
  warm). Carbolic oil gives 2 naphthalene per 250 mB and leaves strained carbolic oil. What settles is taken by hand or
  by funnel or chute.
- **Separating funnel** (`SeparatingFunnelBlockEntity`): vat mixing recipes of liquids alone (one or two in, one or
  two out, no gases or items), 100 ticks, no heat. The layers sort by density: the heavier leaves by the tap at its
  foot (a pipe under it), the lighter from its neck (a pipe on its top or sides), and a bucket takes the heavier first.
  Strained carbolic oil and caustic soda, 250 each, give 250 sodium phenolate under 250 creosote.

**Phenol, lime and soda.** Sodium phenolate and CO2, 250 each, stirred in a vat give 250 phenol and a soda ash. CO2
(`mcremix:carbon_dioxide`, a gas) comes from fermenting (50 mB a batch, kept in a vat, lost from a basin) and from
lime: limestone or chalk fired at Searing gives quicklime and 50 mB of CO2 into the Furnace's tank, drawn off by pipe (a
gas has no bucket). What has no room goes up its chimney, and CO2 waiting there gives way to anything else the Furnace
gives off (`KilnBlockEntity.giveOff`): it goes up the chimney and the tar or spirit is kept. Quicklime washed by a fan
through water is slaked lime; soda ash, slaked lime and
250 water mixed in a basin give 250 caustic soda and a chalk. Soda ash also comes from kelp: fired at Warm it is kelp
ash, and washed, half of it gives soda ash.

**Bakelite** is pressed from 50 phenol and 50 formaldehyde over a heated basin, about 5 to a bucket of coal tar
(against 10 before). Coal tar itself no longer makes Bakelite, nor binds Carbon Electrodes or Rutile Briquettes: pitch
does (100 and 50 mB).

**Fermenting** now gives **wash**: 2 sugar and 1,000 water ferment into 1,000 wash and 50 CO2 (the old
`fermenting/ethanol` recipe is gone), and the still turns the wash into 250 ethanol, as much as before.

**CO2 let loose** (`CarbonDioxideCloud`, a `GasCloud`): an all but invisible haze, heavier than air, that sinks, pools in
low places and lingers, a bucket's worth for a minute (`TICKS_PER_BUCKET`). Anything inside that breathes (not the
undead or golems) runs out of air as under water, then smothers, 2 damage a second, with its own damage type
(`mcremix:carbon_dioxide`, bypasses armour) and death message.

**Vinegar** (`VinegarBlock`), poured in the world, takes the patina off every unwaxed copper block it runs onto or
against, and off a copper bracket on a shaft or cog, as hydrochloric acid takes off rust; it doesn't touch rust or
titanium's colours, and soaks away after two seconds. A Spout's 100 mB cleans a weathered copper part, Create's copper
pipes, pumps and tanks, and vanilla's and Create's copper blocks (`filling/vinegar`).

**Steel Furnace fuels.** Light oil (2 heat a mB), acetone (1) and creosote (2), each up to Searing.

**Creosote timber** (section 37) is no longer creative only: `CREOSOTE_FLUID` in `tools/gen_decor.py` is now
`mcremix:creosote`, so a Spout soaks a stripped log (250 mB) or planks (100 mB) into creosote timber
(`filling/creosote_log`, `filling/creosote_planks`). Argon tubes wait for argon (stage 4).

**Fluids and items.** New chemicals, each with a JEI entry, a bucket (all but carbon dioxide, a gas) and a structural
formula (all but pitch): wash, carbon dioxide, acetone, methanol, vinegar, formaldehyde, light oil, carbolic oil,
strained carbolic oil, creosote, pitch, sodium phenolate and phenol. The carbon dioxide cloud has its own name.
Solutions show their water ("CH3OH in H2O" for wood spirit), and oils that are mixtures show
what matters in them (phenol and naphthalene in carbolic oil). New items: copper mesh, naphthalene, kelp ash, soda ash,
quicklime, slaked lime and chalk.

**JEI and Ponder.** A Distilling tab (`DistillingCategory`) shows each mixture's cuts with their boiling points, the
close pair and the residue, over its heat. The hot tube joins the Steel Furnace tab, the settling flask the Settling tab
and the separating funnel the Vat Mixing tab. Ponder scenes `lab/still` (the still, cut by cut) and `lab/bench` (the
hot tube, reflux flask, settling flask and separating funnel). The Bakelite scene (`kiln/bakelite`) now presses phenol
and formaldehyde and shows on their buckets, and the Steel Furnace's lists the new fuels.

**Tests.** 30 GameTests in `GlassLabTests`, 16 of them added for what two reviews of the stage found, and one new in
`CoalTarTests`. The still: wood spirit distils into its cuts, the still turning the receiver between them and warming
the condenser's water; a pipe-fed still waits for a whole batch, and splits a half batch in the same proportions; two
25 mB lots give what 50 mB at once would, what the first lot's cuts fell short by carried to the second; a flask loaded
holding part of a batch waits for its pipes; a thermometer wired to the receiver doesn't turn it twice a cut; a dry
condenser waits; a still that loses its condenser, or has four column pieces, says what it lacks, on its head too; a
mixture poured in after water still distils; buckets take whole buckets, the receiver's from the flask on the side
clicked and the condenser's too, and sneaking with an empty hand tips glass out and marks it to be saved; wash stills
into a quarter ethanol; a distilling recipe without its one mixture, or cutting more than it holds, is turned down as it
loads; a cow receiver turns by hand or pulse. Lab glass: it cracks past Hot and when wet while hot, leaving a source of
what it held; the condenser and receiver crack too; a cracked piece set down as a piston sets one down still shatters,
and a cracked still head's pulse doesn't put that off; rain cracks hot glass unless it is roofed, with glass as well as
stone (in a batch of its own, `labGlassRain`, which turns the rain on and off); running water doesn't wash lab glass
away; cool glass takes water. The bench: the hot tube makes formaldehyde; carbolic oil settles naphthalene; the funnel
splits the phenol wash; a reflux flask cooks what a heated basin mixes, keeping the dichloride the batch didn't take,
puts each result in a tank that takes it all, and waits when none does; a heated basin loses what boils off unless
condensed. CO2 sinks into a pit and hurts a pig there as drowning does; vinegar takes the patina off copper; Spouts of
vinegar and of the still's creosote do their work on depots; every piece has its recipe, copper mesh by hand only; the
still's creosote soaks timber. `carbonDioxideWaitingGivesWayToTar` (`CoalTarTests`): CO2 a Furnace holds gives way to a
coal's tar, none of it burnt off.
Changed: the vat and basin fermenting tests (wash; a two-tank vat holds 4,000 mB of what it makes, so four buckets and
ten sugar ferment as four batches at once and leave two sugar, which a funnel can't take out), Bakelite from phenol and
formaldehyde, and electrodes and briquettes bound with pitch, each now checking the amounts too, since a fluid
ingredient's test ignores them.

## 41. The steel column (0.32.0)

Stage 2 of Taran's distillation design (design/distillation.md in the shared folder; the numbers it left to the build
are in design/steel-column-build-numbers.md): a steel fractionating column that splits stage 1's wash, wood spirit and
coal tar nonstop, every cut at once, with a steel condenser at its foot that also works inline on any pipe. Six cards
went to Taran on 2026-11-15, and on 2026-11-16 Taran chose every one as it was built: each heater under a column adds to
its pace (more heaters only add pace, none is required under every block), any pipe on a section draws that section's
cut, a close pair needs two more sections or reflux, one condenser serves a column and colder coolant makes it faster,
warm cuts cool only in a condenser, and what escapes is a flammable haze.
Crude oil (stage 3) and the liquid air column (stage 4) come later.

**The column** (`column/ColumnSectionBlock`, `ColumnSectionBlockEntity`, `Column`). Steel Column Sections join as
Create's fluid tanks do (`ConnectivityHandler`): one to three across, a square, and up to 16 high, each block layer a
section. The controller, the bottom north-west block, keeps the column, and a pipe on any block's side works with the
section that block is in; a flanged nozzle grows on each side a pipe joins (`NOZZLES`, the four side properties). When
the controller passes to another block, as when a column grows to the north or west or its controller is broken, what
it held goes with it (`absorb`, `bequeath`), each section's cut moving up or down with the column's new bottom. Create
tells a controller its column changed part way through forming it, before the new size is set, so `Column.resize` only
ever grows and sets capacities, and the next tick trims what no longer fits (`settle`). A bucket works on the section
it is used on: feed into the bottom, reflux into the top, or out with the cut a section holds. Sections and the
condenser are steel: Searing-rated (`fluid_ceiling/searing`), mined with a pickaxe, rusting where wet to the first
stage only, waxed with honeycomb. Four steel plates round a steel fluid tank make two sections; a steel fluid tank, two
steel pipes and four copper plates make a condenser.

**Running it.** Feed is piped into the bottom section (2,000 mB for each block of its floor): any mixture with a
`mcremix:distilling` recipe, one at a time, and the goggles say when a fluid won't split. Each block under the bottom
section at the mixture's least heat or hotter, read as a basin reads it, is a heater, adding 5 mB of feed a tick at
that heat (`PACE_PER_HEATER`, a bucket every ten seconds) and twice as much for each level hotter, as Create's boilers
count heaters. Every cut comes out at once, nonstop, each in its own section (`ColumnLayout`): the residue in the bottom
section and each cut above it in boiling order, the lightest in the top section, from which it goes over the vapour
line to the condenser and out of its ends, cold. A pipe on a section's side draws the cut that condenses there. A
section holds 1,000 mB of its cut for each block of its floor; a cut nobody draws fills its section and then holds the
whole column up until it is drawn, as a full condenser does. Without a condenser the column does not start, and too
cold it says what heat it needs. What each cut's share of the feed comes to past whole mB is carried, as the still
carries it (`owed`), so a column gives a bucket's cuts in the end; a new mixture, or the same recipe with other results
after a data pack reload or from an old save, starts that afresh.

**Sections.** Every cut needs a section of its own, the residue too: the wash needs two, coal tar four. A column too
short lets the cuts it has no room for escape over the top, lightest first. Acetone and methanol boil close together
(`close`), so between them they need two more sections that draw nothing (`EXTRA_FOR_CLOSE`), five in all for wood
spirit; a pair still short lets part of its lighter cut escape, half when one section short and two thirds when two
short, and the rest still comes over, so there is reflux to start with. Sections beyond what a mixture needs sit just
under the top and draw nothing, and a separating section reads the temperature between its neighbours. The goggles say
how many sections a column is short, and whether reflux could stand in for them.

**Reflux.** The top cut piped back into the top section's side is reflux; the top section takes no other fluid back,
up to 1,000 mB for each block of its floor. The column keeps its ratio over the last 200 ticks (`REFLUX_WINDOW`), what
came back for every mB of fresh top cut condensed. A ratio of 1 stands in for both of a close pair's sections and 1/2
for one (`ColumnLayout.credit`), so wood spirit splits clean in three sections at a ratio of 1. Reflux costs pace: at a
ratio r the column boils feed at 1/(1 + r) of its pace, half at 1, and more than 1 buys nothing. Reflux boils again on
the pace the feed leaves, only as fast as the condenser can still take it after the fresh top cut, and goes over to
the condenser again. Two pumps drawing from the condenser, one into the top section and one away, set the ratio by
their speeds.

**Cuts leave as hot as their section** (`fluids/WarmCuts`). Above 77 °C, Warm on the mod's fluid scale, a cut drawn from
a section or the bottom leaves as a warm form of itself, which no PVC pipe carries: hot carbolic oil (200 °C), hot
creosote (250 °C) and hot vinegar (100 °C). Pitch (360 °C) is always kept warm and has no plain form; methanol (65 °C)
and the wash's warm water are cool enough as they are, and the top cut comes through the condenser cold. Hot creosote
soaks timber in a Spout and burns in the Steel Furnace as creosote does, and hot vinegar cleans patina as vinegar does
(the Spout recipes now take the fluid tags `mcremix:creosote` and `mcremix:vinegar`, which hold both forms); carbolic
oil has to be cooled before it settles out its naphthalene. Poured out into the world, a warm form turns straight into
its plain one. Each has a bucket, a JEI entry and its plain form's structural formula.

**The steel condenser** (`SteelCondenserBlock`, `SteelCondenserBlockEntity`, `client/SteelCondenserRenderer`). A
riveted steel shell of copper tubes lying on its side, along the face it is placed against: its two ends are the process
side, and its top, bottom and other two sides the water jacket, which takes water, cold water or coolant and gives back
warm water or hot coolant, a mB for every 4 mB it condenses or cools, as the coil condenser does. It condenses or cools
10 mB a tick with water, 20 with cold water and 30 with coolant (`RATE`, scaled by the coolant's conductance,
`rateWith`), and holds 1,000 mB of what it made, which pipes on its ends draw. Beside a steel column's bottom section it
is that column's condenser, and its renderer draws the vapour line from it up the column's side and over into its top;
vapour past what it can take, or with nothing to cool it, escapes there. Anywhere else it is inline: a warm cut piped
into either end comes out of either end as its plain form, so a cut drawn hot can go on in PVC. It takes nothing else,
pitch least of all, which would set solid in its tubes, and while it serves a column it takes nothing piped in.

**Solvent vapour** (`fluids/SolventVapourCloud`, a `GasCloud`). What escapes over the top of a short column, or past a
condenser, hangs low as a faint haze, heavier than air, sinking, about 10 seconds a bucket (`TICKS_PER_BUCKET`). It does
nothing to what breathes it. If it reaches a flame (fire, a torch, a lantern, a lit campfire, furnace, smoker or
candle), lava, or a blaze burner or anything else Warm or hotter, it flashes into flame and is gone, setting alight
everything standing in it for 5 seconds and lighting fires on what burns under it. A lit redstone torch, lamp or ore,
or an argon tube's cold glow, is no flame. The column lets what escaped loose once a second (`VENT_EVERY`), and its
goggles say how much; so does the condenser's.

**Goggles.** A column's goggles give its size, what it is doing (idle, won't split, needs a condenser, too cold, held
up and by which section, or splitting), its heaters and pace, its reflux ratio, how many sections short it is and what
escapes, then each section from the top: its cut and temperature (the top's going over to the condenser, separating
sections between), what it holds, the feed and the reflux. A condenser's say which job it has, its rate with what cools
it, whether it is dry or its warm water has nowhere to go, whether it is full, and what escapes.

**JEI and Ponder.** The Distilling tab now gives the sections each mixture needs in a steel column, and how many with a
reflux ratio of 1 at half the pace, and on a close pair's cuts the two more sections they need between them
(`ColumnLayout.paired`). A new Cooling Hot Cuts tab (`CoolingCategory`) shows what the inline condenser cools, at its
rates with water, cold water and coolant. Ponder scenes `steel_column/intro` (a column on a blaze burner splitting coal
tar: heaters, the condenser, feed, cuts, warm cuts, a held-up column and venting), `steel_column/reflux` (wood spirit
at a ratio of 1) and `steel_condenser/inline`.

**Models and textures** (`tools/gen_column.py`, called from `gen_assets.py`): riveted steel sections with flange rings,
a nozzle model, the condenser's shell and heads, the vapour line and its elbow as partial models, each with an exposed
(rusted) form, and the three warm fluids. The nozzle is a bolted flange 14 pixels across and 2 deep: the rim Create draws
where its pipe joins a block is 10 across and 2 deep, and hid the first, smaller nozzle entirely.

**Review.** A review of the stage found ten things, all fixed but one: a too-short column's goggles counted too few
sections missing when a close pair's lighter cut had no section either; reflux boiled faster than the condenser could
take it, so much of it was vented; a data pack reload that changed a recipe's results could crash a column (`owed`
sized for the old ones); an argon tube set off vapour; JEI gave a close pair's extra sections on each of its cuts, and
on a cut flagged close alone; a column sent itself to clients every second, changed or not; the top section worked out
a whole layout for each mB of reflux it was offered; the cooling tab worked out the rate its own way; and dead state was
saved. Left: the condenser's jacket accounting repeats the glass coil condenser's rather than sharing it. A test also
found a column losing what it held when Create reported it changed part way through forming (fixed as above).

**Tests.** 16 GameTests in `ColumnTests`. A column one across and two high on a campfire splits wash into 250 ethanol
out of the condenser's end and 750 warm water from the bottom, warming 62 mB of the condenser's water; four high on a
fire it splits coal tar into light oil over the top, hot carbolic oil, hot creosote and pitch; three high, wood spirit
loses two thirds of its acetone over the top as a vapour, the goggles saying two sections short or reflux, and with
the top cut sent back at a ratio of 1 nothing escapes and it boils at half its pace. A cut nobody draws, or a full
condenser, holds a column up, and drawn off it runs again; a column waits for its condenser and finds one placed
beside it, and a condenser beside an idle column serves it; a column two across counts four heaters at a pace of 6
for wash over two campfires and two fires, and only the two fires for coal tar. Vapour a dry condenser can't take
escapes beside it; a condenser on its own cools hot cuts for PVC at 10, 20 and 30 mB a tick and refuses pitch, cold
creosote and water, and beside a column takes nothing in; solvent vapour flashes at a flame, setting an armour stand
alight and the planks under it, and hangs harmless with no flame; reflux re-boils only what the condenser can take; a
column saved with other results starts afresh; what a column holds stays as it grows, loses its bottom or gains a new
one; close cuts need two more sections or reflux; parts are steel and grow nozzles where pipes join; and every part
is crafted, and the hot cuts work as their plain forms.

## 42. Crude oil (0.33.0)

Stage 3 of Taran's distillation design (design/distillation.md in the shared folder; the numbers it left to the build
are in design/crude-oil-build-numbers.md): crude oil found only by digging, drawn slowly by a hose pulley that never
runs it dry, split into six cuts in the glass still and the steel column, and what those cuts become: ethylene and fuel
gas from naphtha cracked with steam, paraffin wax and fuel oil from heavy oil, petroleum coke from bitumen, three new
Steel Furnace fuels, and a diesel engine. Six cards went to Taran on 2026-11-16, and Taran chose every one as it was
built: medium pockets, one in about every 6 by 6 chunks; a hose pulley drawing a bucket every 10 seconds; an engine
worth a whole steam engine; an engine that stalls dry or overloaded and must be cranked again; sour gas that poisons
and flashes at a flame; and bitumen boiled down to coke in a basin over Searing heat. Cleaning sour gas is stage 5;
the liquid air column (stage 4) comes later.

**Oil pockets** (`oil/OilPocketFeature`, `registry/ModFeatures`, worldgen data). A rough blob 10 to 16 blocks across
and 6 to 9 tall, three ellipsoids run together, filled with crude oil where it was rock (stone, deepslate, tuff, and
ores in them). It is sealed: a block of oil goes in only where everything beside it is solid rock or more oil, so
where the blob would open onto a cave, water or anything else, the stone is left as a skin round it and there is no
sign of it until you dig in. Placed in the `underground_decoration` step under every Overworld biome (a Forge biome
modifier), one chunk in 36 (`rarity_filter`), between y -40 and -16.

**Crude oil in the world** (`fluids/CrudeOilBlock`). It creeps out as slowly as lava does outside the Nether. Standing
or wading in it slows you and mobs as a cobweb does (`makeStuckInBlock`), and it can't be swum in. It burns: it counts
as a burning block to fire, so fire beside it eats into it a block at a time and a lit spill burns itself out; lava
touching it sets it alight (`ModFluids.registerInteractions`), and so does anything on fire wading into it. It never
puts out what is alight in it.

**The hose pulley** (`fluids/OilWells`, `mixin/FluidDrainingBehaviourMixin`, `mixin/HosePulleyFluidHandlerMixin`). To
a hose pulley a pocket is endless however small it is, as a sea is, so drawing never takes a block away and several
pulleys can share one. Create decides a pool is endless in two places, the search and the check it makes again every
8 seconds (`continueSearch` and `continueValidation`, each testing the pool's size and `canDrainInfinitely`), and the
mixin answers yes for crude oil in both. The oil comes up 5 mB a tick however fast the pump turns
(`DRAW_PER_TICK`), a bucket every 10 seconds, one heater's worth for a steel column; what it could draw saves up while
nothing pulls on it, up to a second's worth (`SAVED_UP_TO`, 100 mB). Every other fluid comes as fast as before.

**The six cuts** (`fluids/Chemical`, `recipes/distilling/crude_oil.json`). A bucket of crude oil, Hot as coal tar is,
gives 50 sour gas (boiling at 20 °C), 250 naphtha (100), 150 kerosene (210), 200 diesel (300), 200 heavy oil (375) and
150 bitumen, the residue (400). In the glass still it takes 30 seconds; the sour gas leaves by the cow receiver's vent
and the bitumen stays in the flask. A steel column needs five sections for it, four cuts and the residue: sour gas
never condenses, so it takes no section and goes over the top with the naphtha (`ColumnLayout.gases`); there is no
close pair, so no reflux. Drawn from a section, kerosene, diesel and heavy oil leave hot (`WarmCuts`): hot kerosene
(210 °C), hot diesel (300 °C) and hot heavy oil (375 °C), which no PVC pipe carries until a steel condenser inline cools
them. Hot kerosene and hot diesel run the engine as they are (the fluid tags `mcremix:kerosene` and `mcremix:diesel`
hold both forms); hot heavy oil must be cooled before its wax settles out. Bitumen is always warm, as pitch is, and
goes into neither PVC nor a condenser. Crude oil, heavy oil, fuel oil and bitumen are mixtures and have no structural
formula; the rest do (sour gas as hydrogen sulfide, fuel gas as methane, naphtha as octane, kerosene as dodecane,
diesel as cetane), with sulfur drawn yellow.

**The condenser's gas outlet** (`column/SteelCondenserBlockEntity`). Beside a column, the condenser holds up to
1,000 mB of gas as well as what it condensed, and pipes on its ends draw both: a pipe that names no fluid gets the
condensed cut first and the gas once that is drawn off, and smart pipes can sort them. Gas with nowhere to go escapes
beside the condenser as a cloud rather than holding the column up, as the still's vent lets it go, and the goggles say
how much gas is escaping, apart from any vapour.

**Naphtha cracking** (`kiln/SteelFurnaceBlockEntity`, `SteelFurnaceRecipe`, `recipes/steel_furnace/naphtha_cracking.json`).
The Steel Furnace gains a second feed tank, so any of its recipes can now take a second fluid (`coFeed`). 250 naphtha
and 100 pressurised steam at Searing give 150 ethylene and 100 fuel gas in 5 seconds. Without its second fluid the
furnace waits and its goggles say for what. A second fluid that no longer fits the recipe its feed is for (steam left
in after the feed changed) can be pumped back out, so it never blocks the furnace.

**Paraffin wax and fuel oil** (`item/ParaffinWaxItem`, `recipes/settling/paraffin_wax.json`). 250 heavy oil left to
stand cool (a basin, vat or settling flask) drops 1 paraffin wax in 10 seconds and leaves 225 fuel oil. Paraffin wax
does what honeycomb does: used on a block it waxes whatever honeycomb waxes (vanilla's copper, Create's copper parts,
the mod's copper, iron and steel parts), it takes honeycomb's place in every waxing recipe (they now take the item tag
`mcremix:waxes`, which holds both, and vanilla's waxed copper recipes get paraffin wax twins), and string on paraffin
wax makes a candle.

**Petroleum coke** (`recipes/boiling/petroleum_coke.json`). 250 bitumen boiled down in a basin over Searing heat gives
2 petroleum coke in 10 seconds, as a coker drum works. It works wherever Coal Coke does: the item tag `mcremix:coke`
holds both, and steel alloying, cementation packs, Rutile Briquettes and Carbon Electrodes take the tag; it burns as
long as Coal Coke and is Searing furnace fuel.

**Steel Furnace fuels** (`kiln/SteelFurnaceFuels`). Fuel gas burns 2 heat a mB up to Blazing, as ethylene does; fuel oil
3 up to Searing, the thriftiest liquid fuel; sour gas 1 up to Searing, and it burns dirty, puffing out 1 mB of sulfur
dioxide from the chimney for every 2 mB burnt (`SULFUR_PER_SOUR_GAS`). Diesel and kerosene burn only in the engine, and
naphtha, heavy oil and bitumen aren't fuels.

**Gases let loose** (`fluids/FlammableGasCloud`, `SourGasCloud`, `FuelGasCloud`, `SulfurDioxideCloud`). Solvent vapour,
sour gas and fuel gas now share a base: at a flame, lava or anything Warm or hotter they flash into flame, setting alight
what stands in them and lighting fires on what burns under them. Sour gas is a faint yellowish haze as heavy as air,
about 20 seconds a bucket, whose hydrogen sulfide poisons what breathes it, 1 damage a second and nausea, with its own
death message. Fuel gas is lighter than air and hangs where it was let go, about 10 seconds a bucket, harmless to
breathe. Sulfur dioxide is a grey haze heavier than air, about 30 seconds a bucket, that never burns: plants under it
die as they do under chlorine (grass, mycelium, podzol and moss to dirt; leaves, flowers, crops, saplings, vines, cacti
and cane gone), and what breathes it chokes, 1 damage every 2 seconds and slowness. Both poisons go through armour
(`damage_type/sour_gas`, `sulfur_dioxide`).

**The diesel engine** (`oil/DieselEngineBlock`, `DieselEngineBlockEntity`, `DieselFuels`, `client/DieselEngineRenderer`).
An old stationary engine in one block: a horizontal cylinder out of its front, the crankcase at the back, an exhaust
stack that puffs smoke as it runs, and a heavy spoked flywheel on its right-hand side, on a shaft that comes out of both
sides. It holds 1,000 mB of one fuel, diesel or kerosene, hot or cold, piped into its back or bottom or poured in by
bucket. With fuel in it, its shaft turned at 8 RPM or more for 2 seconds, by a hand crank or any turning shaft, makes it
catch, and it runs the way it was cranked, so it never fights the crank. Running, it burns 1 mB a tick (a bucket every
50 seconds) and turns at 32 RPM with 512 su a RPM, 16,384 su, a whole steam engine's worth; on kerosene three quarters
of that, 12,288 su (`KEROSENE_POWER`), worked out from each mB it burns, so a tank changed from one fuel to the other
changes the power. It stalls when it runs dry, or when what it drives is too much for it for a second (`STALL_TICKS`),
and must be cranked again. Create's flywheel, a mechanical piston, a steel fluid tank and four steel plates make one.

**Goggles.** The engine's say whether it is running, stalled dry or overloaded, or waiting on fuel or a crank and how
far through the crank it is, its fuel and how long it lasts, its speed and power, and when kerosene runs it weaker. The
Steel Furnace's name the second fluid it waits for; the condenser's, the gas escaping.

**JEI and Ponder.** The Distilling tab has crude oil, its sour gas marked as leaving by the vent or the condenser's gas
outlet. The Steel Furnace tab shows a recipe's second fluid, the Steel Furnace Fuel tab the three new fuels (sour gas
with a line on its sulfur dioxide), and a new Diesel Engine tab (`DieselEngineCategory`) each fuel with its speed,
power, how long a bucket lasts and how it starts; the Settling and Boiling tabs show the wax and the coke. Ponder scenes
`oil/pocket` (finding a pocket, the hose pulley, the sticky spill and setting it alight), `diesel_engine/intro` (fuel,
cranking, running, kerosene and stalling) and `steel_furnace/cracking`.

**Models and textures** (`tools/gen_oil.py`, called last from `gen_assets.py`): the engine's body, cylinder, stack,
tank and flywheel (a partial model, `ModPartialModels`, turned by its renderer and Flywheel visual), the eleven new
fluids, paraffin wax and petroleum coke, and the five structural formulas.

**Review.** A review of the stage found ten things; five are fixed, each with a test that fails without it: Create's
check of a pool every 8 seconds took the endless flag off a small pocket, so a hose pulley's draw stalled and started
over (fixed by answering for crude in the check too); a pipe on the condenser locked onto the sour gas and never drew
the naphtha, holding the column up; an engine whose tank went from diesel to kerosene without running dry kept the old
power; steam left in the Steel Furnace's second tank after its feed changed blocked it for good; and the condenser's
goggles called escaping sour gas vapour. In a dev client, the flywheel sat on the left of the engine for some facings
(now always on its right) and the pocket's Ponder scene was cut off at the edges (now drawn at three quarters). Known
gaps: features placed after the pockets (a lava spring, or a dungeon or geode from a neighbouring chunk decorated later)
can rarely open one, as can a lush cave's clay pools; each fill of a Steel Furnace scans its recipes more than once; the
hose pulley mixin looks up the pool's fluid once more than Create does; the column works out a recipe's gases several
times a tick; the gas clouds each build their damage source the same way; and the Steel Furnace's first feed tank still
can't be pumped back out.

**Tests.** 14 GameTests in `CrudeOilTests`. A pocket placed in a stone box with a tunnel, water and planks in it fills
more than 60 blocks, every one sealed. A hose pulley draws crude oil at 5 mB a tick for 260 ticks, the pool untouched
and still endless after Create checks it again, saves up 100 mB while idle, and water still comes a bucket at once.
Crude oil slows an armour stand that stone doesn't, lava sets it alight, and a burning stand lights it. A bucket in the
glass still on a fire gives 250 naphtha, 150 kerosene, 200 diesel and 200 heavy oil in its flasks, 50 sour gas at the
vent and 150 bitumen left; the column's layout needs five sections, three for a too-short column, one for gas alone; a
column five high gives the cuts in its sections and 250 naphtha with 50 gas in the condenser, a plain drain taking the
naphtha first, and a full gas outlet lets sour gas loose with the goggles saying so. Naphtha and steam crack into 300
ethylene and 200 fuel gas, the furnace waits for steam without it, and stale steam drains back out. Heavy oil settles
into wax and 225 fuel oil, and bitumen over a fed blaze burner into 2 petroleum coke. Paraffin wax waxes copper and
makes waxed parts and candles, petroleum coke stands in for Coal Coke, and the engine is crafted. Sour gas puffs sulfur
dioxide from a burning Steel Furnace, which kills grass and leaves; sour gas poisons and flashes, fuel gas only
flashes. An engine catches after 2 seconds of cranking at 32 RPM and 16,384 su, runs about 100 ticks on 100 mB, stalls
dry, stays stalled, and catches again once refuelled; on kerosene it gives 12,288 su and says so, a 4 RPM crank never
starts it, one with no fuel says so, and a tank switched to diesel gives full power again; and overloaded, it stalls.

## 43. The liquid air plant (0.34.0)

Stage 4 of Taran's distillation design (design/distillation.md in the shared folder; the numbers it left to the build
are in design/liquid-air-build-numbers.md): a liquefier built from a fan, the Pressurizer, a steel condenser and a new
aluminium expansion valve; an aluminium air column that splits liquid air with no heat; cold lines that crack steel,
iron and PVC; and what the gases are for: oxygen for hotter fires, ammonia and urea, nitric acid over platinum, and
argon for the arc furnace and argon tubes. Nine cards went to Taran on 2026-11-16, and Taran chose seven as they were
built: a fifth liquefied a pass; four extra sections between argon and oxygen, seven in all; frost, then crack and
burst; a mB of oxygen for every 2 of fuel; iron catalyst pellets that wear; half again from argon; and oxygen that flares
fire while the rest smother. The other two changed a number: a bucket of liquid air splits as real air does, 780
nitrogen, 10 argon and 210 oxygen (the pick was 750, 50 and 200), and platinum turns up 1 time in 100 red sand washed
(the pick was 1 in 50). Stage 5 (sour gas cleaning, sulfuric acid and the coal tar dyes) comes next.

**Air in** (`pressurizer/PressurizerBlockEntity`). An encased fan of any metal against a Pressurizer's vessel, blowing
into it, feeds it air, 1 mB a tick for every 16 RPM, into its feed tank. A fan pulling, or set further off, does
nothing. Create's own encased fan is the andesite tier and breaks above 128 RPM, so a fast feed takes a steel fan.

**The liquefier** (`recipes/pressurizing/hot_compressed_air.json`, `hot_compressed_nitrogen.json`, `fluids/WarmCuts`). From 256 RPM the Pressurizer
squeezes 100 mB of air (or nitrogen) a batch into hot compressed air (or nitrogen), which leaves Warm, so no PVC carries
it. A steel condenser inline chills it into compressed air, but only on coolant: on water its jacket stays too warm,
and the Cooling Hot Cuts tab marks those two cuts coolant only (`WarmCuts.coolantOnly`). The **expansion valve**
(`air/ExpansionValveBlock`, `ExpansionValveBlockEntity`, `Liquefying`), a new aluminium block, takes the compressed gas
into any side, up to 100 mB a tick, and a fifth turns liquid (`LIQUID_SHARE`): liquid air out of its bottom, the rest
out of its top as air again, cold, to pipe back into the Pressurizer for another pass. With nothing drawing from its
top, that gas is let go; with nowhere for the liquid to go, it holds 1,000 mB and then stops taking more. It frosts
over while it works (`FROSTED`). Fed nitrogen, the same chain makes liquid nitrogen.

**The air column** (`air/AirColumnSectionBlock`, `AirColumnSectionBlockEntity`, `column/Column`, `ColumnLayout`).
Aluminium column sections join as steel ones do, one to three across and up to sixteen high, but never with steel. The
column runs in an air mode: it has no heater and no condenser, and liquid air piped into its bottom section boils in
the world's warmth at 5 mB a tick for every block of floor (`pace` = width²). A bucket gives 780 nitrogen from the top
section, 10 argon from the one below it and 210 oxygen from the bottom, all three gases, drawn by pipes on their
sections; the top cut gets its own section rather than a condenser. Argon and oxygen boil 3 °C apart, so the layout
gives them four extra sections between them (`ColumnLayout.credit`), seven in all; a column short of them lets part of
the argon go over the top, as the steel column's close pair does. Liquid nitrogen piped into the top section is reflux:
each half of the reflux ratio stands in for one extra section (`mostReflux` = extra / 2), so a ratio of 2 runs liquid air
on three sections; it boils back into nitrogen in the top section (`reboilAir`) and slows the column as reflux always
does. Cuts with no room, and gas the pipes don't draw, are let go beside the column every second (`Gases.escape`). Running,
it frosts after 10 seconds and grows icicles from its flange rings after 30 (`FROST`, looks only); it never rusts, and
melts beside anything Hot as an aluminium tank does. The glass still and the steel column don't take liquid air.

**Cold lines** (`fluids/FluidHeat`, `Overheating`, tags `mcremix:cryogenic` and `mcremix:cracks_in_cold`). Liquid air and
liquid nitrogen are cryogenic: below 150 K, or tagged. In a part tagged to crack in the cold, steel and iron pipes,
pumps, electric pumps and tanks and PVC pipe, they frost it white for about three seconds (60 ticks and up to 19 more)
with a creak of ice, and then it gives way as an overheated part does: steel and iron burst and drop as items, PVC
shatters. Copper, brass, aluminium and glass take the cold, as do Create's spouts, basins and drains, the column and the
valve. Tooltips on pipes, pumps and tanks say when a part cracks in the cold (`client/ClientEvents`).

**Spilt** (`fluids/CryogenicLiquidBlock`). Poured out, either boils away in about two seconds, smoking white, into its
gas. As soon as it lands it freezes water beside it to ice and puts out fire, and anything standing in it freezes as in
powder snow.

**Liquid nitrogen as a coolant** (`cooling/Coolants`). In a water cooler it cools six times as fast as water, and boils
off into nitrogen where warm water would come out, ready to pipe on. The glass coil condenser takes it too; the steel
condenser's jacket and the radiator never do.

**Oxygen** (`kiln/SteelFurnaceBlockEntity`). Piped into a lit Steel Furnace's front, sides or top, oxygen goes to the
fire. With a mB of oxygen for every 2 mB of fuel over the last second (`FUEL_PER_OXYGEN`), its fuel burns twice as hot
and its ceiling goes up a level: coal tar fed 2 mB a tick with 1 of oxygen burns Blazing. The furnace draws only what
its fuel needs, and unlit, the oxygen escapes out of its front. Oxygen a recipe takes as its second fluid goes to the
job first.

**Ammonia and urea** (`pressurizer/PressurizingRecipe`, `recipes/pressurizing/ammonia.json`, `urea.json`,
`item/UreaItem`). The Pressurizer gains a second feed tank and a catalyst slot, so its recipes can take a second fluid
and something to squeeze over. Four iron nuggets pressed with alumina over a basin make two iron catalyst pellets (`recipes/compacting/iron_catalyst.json`), dropped into the
vessel by hand or funnel. 100 nitrogen and 300 hydrogen squeezed Hot at 256 RPM over a pellet give 200 ammonia; a
pellet lasts 16 buckets of ammonia and then crumbles (`catalystLasts`). 100 ammonia and 50 CO2 squeezed Hot give 4 urea
and 50 water. Urea is bulk bone meal: on a crop it grows one stage every time; on anything else bone meal works on it
does what one bone meal does, and dispensers use it. The Pressurizer's second tank takes only a fluid some recipe wants
second, and once its feed is in, only one that goes with that feed (`takesSecond`).

**Nitric acid and sodium nitrite** (`recipes/steel_furnace/nitrogen_dioxide.json`, `recipes/vat_mixing/nitric_acid.json`,
`sodium_nitrite.json`). 100 ammonia and 175 oxygen burnt in a Steel Furnace at Searing over a platinum gauze give 100
nitrogen dioxide and 150 water in 5 seconds; the gauze lies in the chamber as copper mesh does and lasts 64 buckets.
Nitrogen dioxide stirred with water in a vat gives nitric acid, and with caustic soda, sodium nitrite crystals and water.

**Platinum** (Create's `recipes/splashing/red_sand.json`). Washing red sand turns up a platinum nugget 1 time in 100, beside its
gold and bauxite; four nuggets in a square make a gauze.

**Argon** (`arcfurnace/ArcFurnaceBlockEntity`). Piped into an Arc Furnace's sides, argon waits in a 1,000 mB tank. Each
sponge melted with 25 mB of argon there (`ARGON_PER_MELT`) gives half an ingot more, carried to the next, so two
sponges give three ingots. A Spout fills a glass tube with 50 mB of argon for stage 6's argon tube (`tools/gen_decor.py`
now names the argon fluid).

**Gases let loose** (`fluids/OxygenCloud`, `SmotheringGasCloud`, `NitrogenCloud`, `ArgonCloud`, `AmmoniaCloud`,
`NitrogenDioxideCloud`, `electrolysis/Gases`). Oxygen is an all but invisible haze as heavy as air, about 20 seconds a
bucket: what burns in it burns twice as long, and a fire under it spreads to what burns beside it. Nitrogen and argon
smother as CO2 does (CO2's cloud now shares their base): nitrogen thins in about 10 seconds a bucket, while argon sinks
and pools for about a minute. Ammonia is a sharp haze lighter than air, about 15 seconds a bucket, that stings, 1
damage every 2 seconds with blindness and slowness. Nitrogen dioxide is a brown haze heavier than air, about 30 seconds
a bucket, that poisons through armour, 1 damage a second and nausea. Both have their own death messages. Air,
compressed air and compressed nitrogen just hiss away.

**Goggles.** The valve's say whether it is liquefying, what it holds, and how much gas a second it lets go and why;
the air column's are the steel column's, with how fast it boils in the air's warmth in place of its heat; the
Pressurizer's name the second fluid it waits for, and its catalyst and how worn it is, or the catalyst it needs; the
Steel Furnace's say when oxygen burns it hotter and up to what; the Arc Furnace's its argon.

**JEI and Ponder.** A new Liquefying tab (`compat/jei/LiquefyingCategory`) shows each compressed gas through the valve,
a fifth liquid and the rest gas. The Distilling tab has liquid air in the air column, with no heat, its argon and
oxygen marked as needing seven sections bare or three at a reflux of 2. The Pressurizing tab shows a recipe's second
fluid and its catalyst with how long it lasts; Cooling Hot Cuts marks the coolant-only cuts; the Steel Furnace Fuel tab
says how oxygen helps; the Arc Furnace tab says what argon gives; and liquid nitrogen and liquid air have info pages.
Ponder scenes `liquefier/intro` (fan, Pressurizer, condenser, valve and the loop back), `air_column/intro` (the split,
reflux and frost) and `cold_lines/intro` (what cracks and what takes the cold), in their own plugin
(`ponder/AirPonderPlugin`, `AirScenes`).

**Models and textures** (`tools/gen_air.py` and `gen_air_art.py`, called from `gen_assets.py`): the valve and the
aluminium column section with their frost and icicle stages, the thirteen new fluids, iron catalyst, platinum nugget and
gauze, urea and sodium nitrite, the structural formulas (nitrogen drawn blue, argon pale cyan, platinum grey) and the
three Ponder schematics.

**Review.** A review of the stage found six things, all fixed; the four that change play each have a test, and with
them undone the oxygen, ammonia and arc furnace tests fail. Oxygen piped in before the fuel in a tick (whichever pipe ticks first, which can change on a reload) never
made the fire hotter, because the furnace counted the fuel it was owed over a window a tick behind the one it judged
by: until a tick's fuel is in, the tick before the window now stands in for it, and a fire a twentieth short of oxygen
still counts as fed. A Pressurizer with nitrogen in and its hydrogen run out squeezed the nitrogen on its own, sending
hot compressed nitrogen down the ammonia line: over an iron catalyst it now waits for hydrogen (`PressurizingRecipe.find`
ranks a recipe waiting over the catalyst in the vessel before one that takes nothing second). Taking a catalyst out and
putting it back made it new; its wear stays with the vessel now, as the Steel Furnace's does. An Arc Furnace with room
for one more ingot but not the half more argon owed stopped as full; it now melts that one without argon. Two only
touched goggles: argon piped into an idle Arc Furnace wasn't sent to clients, and an air column's venting figure counted
a joined column's pending gas twice. Two older tests were made sturdier, since the new tests shifted when each batch
starts: the rusted chlorine tank's cloud, let go a second's leak at a time and lasting 12 ticks of every 20, is looked
for every tick rather than at one, and the fan test sets its second fan turning only once it knows which way is in. In a
dev client the air column's Ponder scene was cut off at the top (now drawn at 0.6 and a block lower). Known gaps: gas an
air column or a valve is about to let go isn't saved, so up to a second of it is lost on unload; the valve's goggles
count any pipe above it as drawing its gas, joined or not; and a click that a full catalyst slot refuses still swings
the hand on the client.

**Tests.** 16 GameTests in `LiquidAirTests`. A fan at 128 RPM blowing into a Pressurizer's vessel at 256 RPM feeds it
air that it squeezes into 700 to 1,000 mB of hot compressed air by tick 120, and one blowing out feeds nothing. A steel
condenser chills hot compressed air only on coolant and never takes liquid nitrogen. The valve turns compressed air a
fifth liquid air out of its bottom and the rest air out of its top, frosting over, lets the air go with nothing on top,
and does the same for nitrogen. A column seven high splits a bucket into 780, 10 and 210, nothing lost, and steel and
aluminium sections don't join; three high it loses four fifths of its argon over the top as a cloud, and liquid
nitrogen reflux past a ratio of 2 stops that, boils back into nitrogen and slows it to a third, frosting it over; over
lava it melts. Liquid nitrogen bursts steel and iron tanks and cracks steel, iron and PVC pipes, but not copper,
aluminium or glass; spilt, it freezes water, puts out fire, freezes a pig and boils away into nitrogen; in a water
cooler it cools faster than coolant and boils off into nitrogen. Oxygen makes hydrogen burn Searing and wood spirit past
its ceiling, coming before the fuel or after it. Let loose, oxygen keeps a burning stand alight longer, nitrogen and
argon smother (argon sinking into a pit), ammonia stings and nitrogen dioxide poisons. Nitrogen and hydrogen over iron
give 600 ammonia, wearing the catalyst 600 whether it is taken out and put back or not; without a catalyst it waits, and
over iron without hydrogen too, while nitrogen alone is squeezed. Ammonia and CO2 give 8 urea and 100 water, and urea
grows wheat a stage. Ammonia and oxygen over platinum gauze give nitrogen dioxide and water. Argon gives an arc furnace
half again, and one nearly full melts without it. Red sand washes out platinum 1 time in 100, and four nuggets make a
gauze. `FormulaTests` covers the ten new formulas.

## 44. The sulfur works and the dye works (0.35.0)

Stage 5 of Taran's distillation design, its last stage (design/distillation.md in the shared folder; the numbers it left
to the build are in design/dyes-sulfur-build-numbers.md): sour gas cleaned two ways, molten sulfur, sulfuric acid over
the platinum gauze, nitrating and the amines, the diazo salts, gunpowder, and the coal tar dyes, which give mauve,
indigo, malachite green and maroon their first recipes. Nine cards went to Taran on 2026-11-16, and Taran chose the
pick on all nine: a sulfur for every 250 mB of sour gas; red mud that cleans 250 mB and airs back in 20 seconds;
hydrogen sulfide deadly, sinking and unseen when thick; sulfur trioxide fogging half off water but none off acid; diazo
salts kept on ice; sodamide tripling the indigo; ferric chloride for malachite green; 8 dyes for every 250 mB of
aniline; and 4 gunpowder a batch.

**Red mud** (`recipes/settling/red_mud_cleaning.json`, `electrolysis/Vat`). A vat of red mud, standing with no mixer,
cleans sour gas piped into it: each lump takes 250 mB in 5 seconds, leaves 150 mB of fuel gas and turns black, into
foul red mud, a batch for every bucket the vat holds. A vat keeps a gas only while it holds the items a recipe works it
with (`Vat.wants`), so once the mud has all gone foul, sour gas passes on to a pipe as anything it has no use for does.

**Airing** (`electrolysis/AiringRecipe`, `BasinSettling`, `registry/ModRecipes`, `recipes/airing/`). A new recipe type:
what an open basin turns in the air. A basin with air above it, no mixer or press over it and no heat under it airs a
batch at a time; a vat airs as it settles, with 50 mB of oxygen piped in for each batch (`AiringRecipe.inVat`, built
from the basin recipe with the oxygen added). Foul red mud airs into red mud and a sulfur in 20 seconds; indigo melt
into 8 indigo dye and its 250 mB of caustic soda in 10.

**The Claus works** (`recipes/vat_mixing/claus_wash.json`, `distilling/foul_soda.json`, `steel_furnace/claus.json`).
Soda ash mixed with water is soda ash solution; 250 sour gas and 150 of it stirred in a vat give 150 fuel gas and 250
foul soda. Foul soda boils Warm in the glass still or the steel column into 400 mB of hydrogen sulfide and 600 of soda
ash solution a bucket. Hydrogen sulfide run over alumina in a Steel Furnace, Hot, gives molten sulfur and water, 100 of
each for every 100 mB; the alumina lasts 16 buckets.

**Hydrogen sulfide as fuel** (`kiln/SteelFurnaceFuels`, `SteelFurnaceBlockEntity`). Piped into a Steel Furnace's bottom
it burns as sour gas does, a heat a mB up to Searing, but puffs out a mB of sulfur dioxide for every mB where sour gas
puffs one for every 2 (`Fuel.sulfurUnits`; the furnace now counts half-mB of sulfur dioxide).

**Molten sulfur** (`fluids/MoltenSulfurBlock`, `recipes/settling/molten_sulfur.json`, `registry/ModDyes`). Warm, so no PVC
carries it. In a basin or vat with no heat under it, 100 mB sets into a sulfur in a second. Poured out, a source sets
into a block of sulfur in 1.5 to 4.5 seconds and what ran from it into nothing, smoking; standing in it scalds. Nine
sulfur craft into a block and back.

**Sulfuric acid** (`kiln/FiringRecipe`, `KilnBlockEntity`, `recipes/firing/sulfur.json`, `steel_furnace/sulfur_trioxide.json`,
`electrolysis/VatMixingRecipe`, `vat_mixing/sulfuric_acid.json`, `sulfuric_acid_soaked.json`). A firing recipe may now
have no result: sulfur burns away in a Furnace, Warm, into 100 mB of sulfur dioxide kept in its tank, and what has no
room goes up the chimney as its choking cloud. Sulfur dioxide over the platinum gauze in a Steel Furnace, Hot, gives
sulfur trioxide, the gauze lasting 64 buckets. A vat mixing recipe can now let fumes go (`fumes`): 250 sulfur trioxide
and 250 water stirred in a vat give 250 sulfuric acid and let 125 mB of the trioxide go as an acid fog over the vat.
With 250 sulfuric acid piped in too they give 750 and nothing fogs, since a vat tries the recipe that takes the most
first (`Vat.mixing` now counts fluids as well as items). What the vat makes waits apart from what it was filled with, so
a plant pipes some acid back in. 250 nitric and 250 sulfuric acid mixed are 500 mixed acid; sulfuric and mixed acid
poured out strip rust and patina as the other acids do (`fluids/Chemical.acid`).

**Nitrating and the amines** (`recipes/mixing/`). Light oil and nitric acid give nitrobenzene slowly, in 400 ticks, or
with mixed acid in a quarter of the time and the sulfuric acid back; nitrobenzene, vinegar and iron nuggets, heated,
give aniline (Béchamp). Aniline and hydrochloric acid give aniline salt; aniline and vinegar, heated, acetanilide, which
mixed acid nitrates and hydrochloric acid frees into nitroaniline. Naphthalene nitrates into nitronaphthalene and
reduces into naphthylamine; with sulfuric acid, heated, it is naphthalenesulfonic acid, which caustic soda melts into
naphthol.

**The diazo salts** (`fluids/DiazoSalts`, `mixin/FluidTankBlockEntityMixin`, `BasinBlockEntityMixin`, `Vat`). Aniline,
hydrochloric acid, sodium nitrite and a block of ice (or packed ice) mixed in an unheated basin give 250 diazo salt; in
a vat, 250 cold water does the ice's job and comes out as water. Nitroaniline and naphthylamine make the nitro and
naphthyl salts the same way. A salt in a tank, basin or vat that no block tagged `mcremix:keeps_cold` (ice, packed ice,
blue ice, snow blocks, powder snow) touches, outside a snowy biome, loses a tenth every 10 seconds (`EVERY`, spread by
position), fizzing; in a heated basin it all goes within a second, plain diazo salt into half as much phenol. A basin
checks its output as well as its input. Goggles on a warming tank or vat say so.

**The dyes** (`recipes/mixing/*_dye.json`). 250 aniline and 250 bleach (chlorine stirred into caustic soda in a vat) give
8 mauve; aniline salt with iron and nitrobenzene, heated, 8 magenta; aniline salt with ferric chloride, 8 black. Diazo
salt with more aniline gives 16 yellow, and with sodium phenolate 8 orange; the nitro salt with 2 naphthol and caustic
soda gives 8 red, the naphthyl salt 8 maroon. Indigo: chloroacetic acid (vinegar and chlorine in a vat) and aniline,
heated, give phenylglycine; 12 phenylglycine, 3 sodamide (molten sodium and ammonia in a vat) and 750 caustic soda,
heated, give 750 indigo melt, and without sodamide 12 give only 250. The sodamide batch is three times the card's so
that Create, which tries the recipe with the most items first, takes it over the plain one. Aired, 250 mB of melt is 8
indigo dye. Malachite green: benzal chloride (light oil and chlorine in a vat) and water, heated, give benzaldehyde;
aniline and methanol over alumina in a Steel Furnace give dimethylaniline (a second fluid, as steam is for naphtha);
benzaldehyde, dimethylaniline and a little hydrochloric acid stirred in a vat give 4 leuco base, which 250 ferric
chloride turns into 8 malachite green.

**Gunpowder** (`recipes/mixing/saltpetre.json`, `gunpowder.json`). Soda ash and nitric acid give 2 saltpetre, water and
CO2; a sulfur, 2 saltpetre and a charcoal mixed give 4 gunpowder.

**Gases let loose** (`fluids/HydrogenSulfideCloud`, `SulfurTrioxideFog`, `GasCloud.shows`, `electrolysis/Gases`).
Hydrogen sulfide sinks and pools, about 30 seconds a bucket, and poisons through armour, 2 damage a second with nausea;
a cloud under about half a bucket shows a faint yellow haze and a bigger one nothing, as strong hydrogen sulfide numbs
the nose. At a flame it flashes as sour gas does and leaves sulfur dioxide. The acid fog is white, sinks, lasts about 20
seconds a bucket, hurts 1 a second through armour, and rusts or weathers the metal under it a stage, as hydrogen
chloride mist does. Both have death messages. Sulfur dioxide, hydrogen sulfide and sulfur trioxide escaping a vat,
basin or column now leave as their clouds.

**Goggles, tooltips, JEI and Ponder.** Vats say when they are airing, and tanks and vats when a diazo salt in them is
warming. Buckets of molten sulfur, indigo melt, the diazo salts, sulfuric and mixed acid say what they are for. JEI gets
an Airing tab (`compat/jei/AiringCategory`) with the basin, the tank and the scaffolding as its places; the Vat Mixing
tab shows fumes; the Furnace tab shows a firing with no result; the Steel Furnace Fuel tab marks hydrogen sulfide; and
the diazo salts, hydrogen sulfide and sulfur trioxide have info pages. Ponder scenes `sour_gas_cleaning/intro`,
`sulfuric_acid/intro` and `dye_works/intro`, in their own plugin (`ponder/DyePonderPlugin`, `DyeScenes`).

**Models and textures** (`tools/gen_dyes.py` and `gen_dyes_art.py`, called from `gen_assets.py`): sulfur and its block,
foul red mud, the twelve crystal, needle, granule and powder items, the twenty new fluids, the structural formulas
(sulfur drawn yellow) and the three Ponder schematics.

**Review.** A review of the stage found ten things; four are fixed, and the one that changes play has a test, which
fails with the fix undone. Oxygen piped into any formed vat stayed in it for good, taking its room, since airing indigo
melt in a vat takes no items and a gas waited wherever the vat held a recipe's items: a gas now waits only where the vat
holds the rest of what its recipe takes, fluids as well as items (`Vat.holdsTheRest`), so a pipe draws oxygen out of a
vat with nothing to air. The acid fog over a vat and the fizz of a warming diazo salt came out over the controller's
corner, about a block and a half off on a vat 3 wide, and now come out over its middle (`DiazoSalts.topOf`). A diazo
salt in a creative tank fizzed every ten seconds without ever running down; creative tanks are now left alone, goggles
too. And the tenth that breaks down was worked out apart for basins and for tanks, and is now one sum
(`DiazoSalts.part`). Six are left as they are: whether ice touches a tank checks every block of it, inside ones too, at
most 288 for Create's tanks, every ten seconds and on each look through goggles; a stirred vat sorts its mixing recipes
each time a pipe asks it, as it did before; a mix of many batches lets its fumes go a batch at a time, each looking for
a cloud to join; the acid fog's rusting repeats the hydrogen chloride mist's; `Chemical.light` names molten sulfur and
indigo melt rather than lighting a fluid by its heat; and molten sulfur burns with vanilla's hot floor damage, as molten
metal burns with lava's, since the mod's own scalding reads as a bursting boiler. In a dev client the sulfur block and
the new items draw, poured molten sulfur sets into a block of sulfur with what ran from it gone, and the three Ponder
scenes play to their last step. Known gaps: acid a vat has made doesn't soak up the fog, only acid piped in, since what
a vat makes is kept apart from what it was filled with; death in molten sulfur reads as the floor being lava; and no
GameTest runs the basin recipes from nitrating to the dyes, saltpetre and gunpowder, the vat recipes for the Claus wash,
bleach, chloroacetic acid, sodamide, benzal chloride and the leuco base, or dimethylaniline in the Steel Furnace, which
all load with no errors and use the basin, vat and furnace as the earlier recipes do.

**Tests.** 14 GameTests in `DyesSulfurTests`. All 53 new recipes load; nine sulfur craft a block and back; a batch makes
4 gunpowder; and foul soda boils Warm into 400 hydrogen sulfide and 600 soda ash solution. Two lumps of red mud in a vat
clean 500 mB of a bucket of sour gas into 300 of fuel gas and go foul; a pipe can't draw the sour gas off while red mud
is in, and can once it has all gone foul. Foul red mud airs into red mud and a sulfur in 20 seconds in an open basin but
not under a block, and in a vat on 50 mB of oxygen a lump; oxygen waits in a vat of indigo melt or foul red mud but not
in an empty one; and 250 mB of indigo melt airs into 8 indigo dye and gives its caustic soda back. Poured molten sulfur
sets, its source into a block of sulfur and what ran from it into nothing, and 300 mB in a basin sets into 3 sulfur. Two
sulfur in a Furnace on lava burn into 200 mB of sulfur dioxide, leaving nothing in the tray. In a Steel Furnace 300
hydrogen sulfide over alumina gives 300 molten sulfur and 300 water, and 300 sulfur dioxide over the gauze 300 sulfur
trioxide. Sulfur trioxide stirred with water gives 250 acid and a fog over the vat, and with acid piped in 750 and no
fog. A diazo salt loses a tenth in ten seconds in a warm tank but nothing in one touching packed ice, and goggles warn
of the first only; in a heated basin 500 mB of plain salt in the input breaks down into 250 phenol, and 500 of the nitro
salt in the output into nothing. Hydrogen sulfide burns as hot as sour gas, Searing at most, with twice its sulfur, and
a Steel Furnace on 4 mB a tick burns Searing and puffs sulfur dioxide; let loose it poisons a pig with nausea, it and
the acid fog hurt through armour, a cloud of it flashes at a campfire into sulfur dioxide, and 250 mB of it shows where
2 buckets don't. `ColourTests` now checks that mauve, indigo, malachite green and maroon each come from their dye works
recipe and only from it, and `FormulaTests` covers the 34 new formulas.

## 45. A new look for the engine, the valve, the condenser and the columns, and the steel flywheel (0.36.0)

Taran's ask of 2026-11-16, after 0.35.0: no stair-stepped edges on the expansion valve and the steel condenser, no red
handle on the valve, no green on the diesel engine, a steel flywheel in the engine's recipe, an engine that shows where
its pipe goes in, connected textures on the steel and aluminium columns that show when one forms, and a clean, shiny
aluminium for the aluminium column and the valve. Five cards went to Taran the same evening: the condenser's shell and
the valve's drum are square boxes shaded to look round, as Create draws its pipes and tanks; the valve is all polished
aluminium; the engine is bare dark steel with a brass tank and fittings; the steel flywheel is a block of its own, set
on a shaft line as Create's is; and a formed column has a flange at every section. Clean, shiny aluminium was read as
the mod's aluminium tanks and pipes are: smooth bright panels, a soft sheen, crisp seams, no mottle and no rivets. Frost
and icicles stay.

**The steel condenser** (`tools/gen_column.py`). One square shell, 12 pixels across, shaded round with a seam each side,
where the old one was stepped boxes; a flanged nozzle stands out of each of its four pipe faces. The rusted look is the
same shell in rusted steel.

**The expansion valve** (`tools/gen_air_art.py`). All polished aluminium: a square drum shaded round, a flat head with a
flange under it, the pipe stubs and port, and the handwheel, which was red. Frosted and frozen looks are drawn on the
new art as before.

**The diesel engine** (`tools/gen_oil.py`). Bare dark steel where it was painted green, its fins, stack, flywheel and
shaft in the same steel; the fuel tank is brass. Its fuel inlet now shows: a brass flange on its back with a bolt at
each corner and a dark bore in its middle, where a pipe joins, a brass line from it up to the tank, and a brass ring
round a bore under its base plate, where a pipe from below joins.

**The steel flywheel** (`kinetics/SteelFlywheelBlock`, `SteelFlywheelBlockEntity`, `client/SteelFlywheelRenderer`,
`SteelFlywheelVisual`, `registry/ModOil`, `client/ModPartialModels`). Create's flywheel in steel: eight steel ingots
round a steel shaft craft one, and it is set on a shaft line, turns with it and eases its speed up and down as Create's
does. It is drawn with Create's flywheel model and a steel texture drawn from Create's, shade for shade
(`tools/create_flywheel_texture.json`), with a steel shaft through it. Create keeps its flywheel's block entity,
renderer and visual to its own package and draws its own wheel, so these are the mod's own copies. Like the rest of the
mod's steel it rusts where it gets wet, only to its first stage, and honeycomb or paraffin wax keep it as it is; like
Create's it holds no shafts (`mcremix:holds_no_shafts`), takes no stress and is given no Stability or Strength. The
diesel engine's recipe takes it where it took Create's brass flywheel.

**Connected columns** (`client/ColumnCTBehaviour`, `client/ModSpriteShifts`, `registry/ModColumn`, `registry/ModAir`,
`column/ColumnSectionBlockEntity`). The sections of a formed steel or aluminium column join: their side plates run on
across the column's width, a flange band runs round it at every section, a cap rings its top and a skirt its foot, and
the plates on its top join into one. Only sections of the same formed column join (Create's
`ConnectivityHandler.isConnected`, as its tanks do), so two columns side by side keep their own edges, and a lone
section looks as it did. A section's mesh is drawn again on the client when its column forms, grows or splits, since
that changes nothing in its block state. Each look has its own sheet: fresh and rusted steel; plain, frosted and frozen
aluminium.

**Aluminium** (`tools/gen_air_art.py`). The aluminium column's plates, top, flanges and nozzles and the valve are drawn
in a new polished palette, bright and cool, with soft streaks and a rare glint on the top in place of the mottle and
rivets; the lips at a section's ends are slimmer.

**Review.** One review of the change found ten things; six are fixed. A rivet ring on a column's top doubled up at the
corners where the column ends, two rivets side by side, and now turns the corner on one, two pixels in from each end
(`gen_column.ring`). The diesel engine's shaft was still Create's andesite axis on an engine now all steel and built
round a steel flywheel, and is now steel. The generator's third copy of the patina list is gone (it reads
`gen_assets.PATINAS`), Create's flywheel texture is read when it is needed with the file closed after, and
`ModSpriteShifts.column` takes its metal first; and the docs had no word of 0.36.0 until this section, the report and
DESIGN.md. Four are left as they are: the steel flywheel takes its rust from the fluid part hook
(`FluidPartMaterial.Part`), as the decor blocks do, and every fluid check that reads it looks only at blocks in a fluid
network or at the tank under a steam engine, which a flywheel never is; a section's joined texture depends only on the
sections beside it, and any change between two of them either places or breaks a block, which redraws the blocks round
it, or changes one of their controllers, which redraws round that section, so a column that grows round the same
controller still redraws where it must; every section of a formed column marks its blocks for redrawing when a chunk
loads, which is cheap and idempotent, and skipping the first read would leave a newly placed section drawn unjoined; and
frost on a frosted column repeats from block to block as it did before, since each block was always one texture. In a
dev client the five old blocks and the steel flywheel draw as meant: formed steel and aluminium columns join with a band
at every section, the condenser is square, the valve polished with an aluminium handwheel, the engine dark steel with
its brass inlet in plain sight once the pipe behind it is taken away, and fresh and rusted flywheels turn on creative
motors. Known gaps: frosted and frozen columns were seen only in the generator's previews, since a column's frost
follows what it holds and setting it by hand does not last; and no GameTest covers the client side of a column redrawing
as it forms.

**Tests.** `aSteelFlywheelIsSteelAndTurnsOnItsShaftLine` in `CrudeOilTests`: eight steel ingots round a steel shaft
craft a steel flywheel; it rusts as steel does, only to its first stage; honeycomb waxes it; it holds no shafts and is
given no rating; and a creative motor at 32 RPM turns it at 32. `paraffinWaxAndPetroleumCokeStandInForHoneycombAndCoke`
now crafts the diesel engine from a steel flywheel. The rest is art and a client-side texture rule, checked in a dev
client.

## 46. A bigger engine, stacked columns, detailed aluminium and an upright condenser (0.36.1)

Taran's asks of 2026-11-16, after 0.36.0: the diesel engine still looked too small and weak, perhaps with a bigger
flywheel, and its yellow had to go; the aluminium column needed more detail; a steel or aluminium column section placed
on another should lose its bottom flange, so a stack looks joined up the column without losing the flange at each
section; the steel condenser should stand upright rather than on its side; and the part under its flange was
see-through. Three cards went to Taran that evening: one flywheel bigger than the block (it reaches into the ground
unless the engine stands a block up), dark steel all over where the brass was, and welds and bolted flanges on
aluminium. On the condenser Taran asked for it to stand upright only when placed against a column, with no gap between
the two.

**The diesel engine** (`tools/gen_oil.py`, `oil/DieselEngineBlockEntity`). A chunkier body that fills the block but for
its flywheel's side: a crankcase 10 pixels wide and 11 high, a bearing housing each side where the shaft comes out, a
bigger cylinder with three fins on the shaft's line and its head, the stack on the cylinder, the tank on the crankcase,
and a base plate bolted down at its corners. One heavy flywheel, 24 pixels across, turns on its right: a rim of sixteen
bars, each set at its angle by Minecraft's 22.5 degree turns and every other one a little thinner along the shaft, so
that where two overlap their faces never meet in one plane and flicker; eight spokes; and a hub. The wheel reaches a
quarter block past the engine on every side but the shaft's, so the engine's render box is that much bigger, and its
parts take the texture as if they stood in the block's middle, since a face's place on the texture, taken from where
it lies, would run off the texture past the block. The tank, the fittings, the inlet flange, the line up to the tank and
the ring under the base are dark steel, not brass; the inlet is now in the middle of the back face, where a pipe meets
it, and the exhaust smoke comes out of the stack where it now stands. The item is drawn smaller in the inventory and in
item frames to fit its wheel.

**Stacked sections** (`column/ColumnSectionBlock`, `ColumnSectionBlockEntity`, `tools/gen_column.py`,
`tools/gen_air_art.py`, `tools/gen_air.py`). A steel or aluminium column section on another of its own kind leaves its
bottom flange off (`down` in its block state, set as it is placed and kept as the block under it changes); on anything
else it keeps it, formed or not. A section from an older world checks the block under it once after it loads. The
Ponder structures carry the new state.

**Aluminium** (`tools/gen_air_art.py`). Each section's side has a girth weld round its middle and seams up its plates,
and each flange a ring of bolts. A frozen column's icicles now hang from the flanges, between the bolts, so they stay
inside the block and show at every joint.

**The steel condenser** (`column/SteelCondenserBlock`, `SteelCondenserBlockEntity`, `tools/gen_column.py`,
`ponder/ColumnScenes`). Its axis can now be vertical, and its block state says which side of it a steel column stands
on (`against`). Placed beside a steel column section it stands upright, flush against the first one of north, east,
south and west, with no water nozzle on that side; placed anywhere else it lies along the face it is placed against,
or along the way its placer faces when placed on top, as before. A wrench stands it up or lays it down, and an upright
one keeps flush with a column beside it as blocks round it change. Its ends are its top and bottom when upright, so the
column's vapour line comes down into its top and the cut leaves from its bottom, and water goes in and out of its other
sides. Each head's inner face, round the shell, was missing, which is what showed through under its flanges, and is
now drawn. The column scenes stand it upright against the column, its product pipe under the floor, and the tooltip
says how it stands. Condensers in an older world keep lying as they were until a wrench stands them up.

**Review.** One review of the change found nothing that needed fixing. Left as known gaps: the flywheel reaches four
pixels into whatever block is under the engine, as Taran chose, so it shows whole only with the engine on a post, a
wall or a slab, and in the engine's Ponder scene it dips into the floor; an upright condenser sits flush against the
first steel column section north, east, south or west of it, which with two columns beside it may not be the column it
serves; condensers placed before 0.36.1 keep lying until a wrench stands them up; the vapour line still rises from the
middle of the block, a pixel and a half from the middle of a flush condenser's top; and frosted and frozen aluminium,
with its new welds, bolts and icicles, was seen only in the generator's previews.

**Tests.** In `ColumnTests`: `aCondenserStandsUprightAgainstAColumnAndLiesElsewhere` (placed against a column it stands
upright against it; placed alone on top of something it lies the way its placer faces, and against a wall along that
face; upright, its top and bottom are its ends and its sides its jacket, which takes water through a side and not its
top; a wrench on a side lays it down and on the side again stands it up; with the column gone it stands on its own) and
`aSectionOnItsKindHidesItsBottomFlange` (steel on steel hides it, the bottom one shows it, aluminium on steel shows it,
and taking away the section under one shows it again). `aColumnSplitsWashIntoEthanolAndWarmWater` now stands its
condenser upright and draws the ethanol from its bottom. 443 of 443 GameTests pass plain and 449 of 449 with
`-Pcompanions`. In a dev client the engine, the columns and the condensers draw as meant; an older world's sections
took up their stacked look as they loaded.

## 47. The upright condenser kept centred (0.36.2)

Taran's ask of 2026-11-16, after 0.36.1: keep the condenser centred when it stands against a column, and just draw it
out towards the column. In 0.36.1 the whole condenser slid two pixels over to meet the column, so it sat off the middle
of its block.

**The condenser** (`tools/gen_column.py`, `column/SteelCondenserBlock`). Standing against a column it now keeps the
lone upright condenser's place, centred in its block, with its shell and both heads drawn out on the column's side to
the block's face, so it touches the column with no gap and no water nozzle that side. The water nozzles on its other
three sides are back in the middle of each face, and the vapour line comes down within half a pixel of the middle of
its top. Its outline and collision box reach the column's face and stop a pixel short of the other three.

**Tests.** No test reads the model; the condenser tests of 0.36.1 still cover where it stands. 443 of 443 GameTests
pass plain and 449 of 449 with `-Pcompanions`. In a dev client the condenser stands centred against its column.

## 48. Shiny aluminium and a condenser that runs into its column (0.36.3)

Taran's asks of 2026-11-17, after 0.36.2: take the 3D rivets off the aluminium column and make it read shiny rather
than as bricks; and have the steel condenser extrude into the steel column instead of its side just being drawn out to
it.

**Aluminium** (`tools/gen_air_art.py`, `tools/gen_air.py`). The bolt heads that stood out of each flange in 0.36.1 are
gone, and so are the girth weld round each section's middle and the staggered seams up its plates, which together read
as brickwork. The side is now one polished plate shaded round (`SHINE`): a crisp highlight a quarter of the way in from
its left, falling off to a broad, soft reflection near its right, with a little light at its edge. On a formed column
the connected texture's left end, middle and right end tiles carry that shading across the whole face, so a wide
column is shaded round as one, as Create shades its tanks. The seam under each flange, the lit cap band at the top and
the skirt at the foot follow the shading round, so they wrap the column as bands of polished metal. The top keeps its
groove and its ring of bolt heads, drawn flat in its texture; frost and icicles are as before. The tooltip calls the
section polished rather than riveted.

**The condenser** (`tools/gen_column.py`, `column/SteelCondenserBlock`). Standing against a column it now keeps the lone
upright condenser's shape, centred, with its flanged heads stopping a pixel short of the column as they do alone, and
only its shell carries on the last two pixels into the column, the shell's own shading running on to the column's face.
There is still no water nozzle on that side, and its outline and collision box are the lone upright one's with the
shell's run into the column added. A neck eight pixels square was tried first: with only two pixels between the
condenser and the column it showed in the game as a thin gap, which Taran had asked to avoid in 0.36.1, so the whole
shell runs in instead. Both were put to Taran on a card, with a picture of each
(`builds/screenshots/0.36.3/condenser_choices.png`).

**Review.** One review of the change. The lone upright and lying condenser models are unchanged byte for byte; the
shape added for the column side matches the model's; `UPRIGHT` is declared before the map that uses it; the stacked
aluminium models lost their bolt heads too; nothing else used the plate painters taken out. Left as known gaps: the
heads' pixel-wide gap to the column lets a sliver of light through when looking straight along the column's face, and
frosted and frozen aluminium was seen only in the generator's previews.

**Tests.** No test reads models or textures. 443 of 443 GameTests pass plain and 449 of 449 with `-Pcompanions`. In a
dev client the aluminium columns and the condenser draw as meant, with no errors from the mod in the log.


## 49. A neck into the column (0.36.4)

Taran's answer of 2026-11-17 to the card left in 0.36.3: the upright condenser should run into its column through a
neck, the first of the two tried, rather than with its whole shell.

**The condenser** (`tools/gen_column.py`, `column/SteelCondenserBlock`). Standing against a column it keeps the lone
upright condenser's shape whole, centred in its block, with its shell's face to the column drawn again and its flanged
heads a pixel short of the column as they are alone. Out of the middle of that face a neck of its shell, eight pixels
square, runs the last two pixels into the column. Its top and bottom take the shell's shading across them and its
sides the same shading turned to run down them, so it reads as the shell's own plate drawn out; its end is inside the
column and not drawn. There is still no water nozzle on that side. The outline and collision box are the lone upright
one's with the neck's last pixel added, turned for each side the column can be on. The tooltip says a neck of its
shell runs into the column.

**Review.** One review of the change. The flush model is the lone upright model with its column side's nozzle taken
off and the neck put on, nothing else; the lone upright and lying models are unchanged byte for byte; the neck is
centred on both of its axes, so the shape for each side needs no turning beyond its position; no face of the neck lies
in the plane of another face, so nothing flickers. Left as known gaps: with two pixels between the shell and the
column, the gap round the neck shows from most angles as a thin dark slit, and looking straight along the column's
face light shows through it, as the card's picture showed; Taran chose this over the shell running in.

**Tests.** No test reads models or the condenser's shape. 443 of 443 GameTests pass plain and 449 of 449 with
`-Pcompanions`. The neck was seen in a dev client when it was first tried for 0.36.3, against a column and cloned away
from one to see it whole; the model shipped is that one.


## 50. Coiling and vacuum sealing (0.37.0)

Taran's ask of 2026-11-17, "Can you add coiling and vacuum sealing as crafting processes?", with five cards answered
on 2026-11-18, all as Claude picked them: coiling makes Power Grid's coils, on a coil winder in every metal; vacuum
sealing makes Power Grid's tubes and bulbs, on the Pressurizer run backwards; and a deeper vacuum needs more speed and
Hot heat.

**The coil winder** (`registry/ModCoiling`, `coiling/`, `client/CoilWinderRenderer` and `CoilWinderVisual`,
`tools/gen_coiling.py`). Six blocks, `coil_winder` (andesite, unnamed by its andesite as Create's machines are) and
`copper_`, `iron_`, `steel_`, `aluminium_` and `titanium_coil_winder`, each a shaft over its casing over a cogwheel
of its metal. It is a machine of its metal (`MachineBody`): capped at its metal's top speed, weathering by its patina,
and a casing used on it makes it that metal (`CasingSwaps`), keeping what it holds. It loads its network 4 su per RPM,
as Create's millstone. Its front is open: a wooden bobbin on its shaft, drawn as octagons so it reads round as it
turns, fills in seven steps with the wire's colour (a tinted wire model, the colour given by the recipe), and a brass
guide runs along a rod over it as it winds. Its shaft goes in at either side; placed, its front faces the player, and
a shaft ahead or behind turns it a quarter, as the Pressurizer is placed. Its recipes (`mcremix:coiling`,
`coiling/CoilingRecipe`) take one item for each ingredient out of four slots that hold a kind of thing each
(`machines/KindSlots`, shared with the Pressurizer's vessel); a hand, funnel, chute or hopper puts in only what some
recipe winds, and only the coils come out. A Copper Coil (four copper wire, a stick, two cardboard) has a processing
time of 400 and a Resistive Coil (four iron wire and a stick) 300, counted down by a sixteenth of its speed a tick as
Create's millstone counts, so 2.5 and under 2 seconds at 128 RPM and half that at 256. Power Grid's two hand recipes
for them are switched off. JEI has a Coiling page (`CoilingCategory`) with every winder as its
catalyst, and Ponder a scene on every winder (`ponder/CoilingScenes`, registered by `CoilingPonderPlugin`).

**Vacuum sealing** (`pressurizer/VacuumSealingRecipe`, `PressurizerBlockEntity`, `tools/gen_vacuum.py`). The
Pressurizer now cares which way it turns: it squeezes when its shaft's top rolls away from its dial
(`PressurizerBlockEntity.squeezesAt`), and turned the other way its pump pulls the air out of its vessel. Then it seals
what lies in four new slots in its vessel, a kind of thing to each, over the heat each seal wants: Power Grid's four
bulbs from 128 RPM, its five tubes from 256 and the cathode ray tube from 512, all over Hot heat, in 100 ticks at that
speed (the CRT 200), twice as fast at twice the speed. Each takes its hand recipe's ingredients, with a glass pane for
the triode, thyratron, barretter and regulator tubes, whose hand recipes had none; the pentode is sealed from a triode.
Power Grid's hand recipes for all ten are switched off. With parts for more than one seal it seals the one that takes
the most; a hand or a funnel at the vessel's sides lays parts in, and an empty hand takes out what it has made, then
the last kind of part laid in, then its catalyst. The dial's needle drops below zero, up to 45 degrees at its metal's
top speed, into a new blue zone on the dial. New jobs for the goggles: sealing, pulling a vacuum on nothing, still
wanting parts (naming what the nearest seal lacks), and turned the wrong way for what it holds either way.

**Old Pressurizers.** One saved before 0.37.0 has no `Sense` tag. Until it turns it counts as squeezing; the first way
it turns becomes its squeezing way (saved as `Reversed`), so a build that already ran keeps running. A Pressurizer
placed new follows the rule above.

**Ponder and JEI.** The Pressurizer's intro scene now turns it forwards (its drive's signs flipped), and a second scene
on the same stage shows vacuum sealing; it is on both Pressurizers and on every bulb and tube it seals. JEI has a
Vacuum Sealing page (`VacuumSealingCategory`), drawn as the pressurizing page with the needle below zero and the shaft
turning back, the two Pressurizers its catalysts.

**Review.** One review round found the winder starting a part-wound coil over whenever its chunk loaded or its casing
was swapped, as the recipe it was winding was kept only in memory; it now saves the recipe's name (`Working`) beside
its progress, as the Pressurizer does. Three smaller changes came with it: what a winder winds past one coil goes on the
next rather than being lost, a winder tells clients what changed once a tick at most rather than at every slot it
changes, and the Pressurizer looks for what its vessel seals only when what the vessel holds has changed. The rest were
left: parts of different seals jamming four slots (a known gap below), a matching that takes the first slot an
ingredient fits with no second try (no recipe here has two ingredients one item fits), a recipe kept until the slots
change after `/reload`, and fan air still filling the feed tank while it pulls a vacuum.

**Tests.** `CoilingTests` (six) and `VacuumSealingTests` (five). `PressurizerTests.turned` now takes a signed speed and
gears up past 256 RPM with the motor turned back, so the Pressurizer still turns forwards.

## 51. Ruins that look ruined (0.38.0)

Taran's ask of 2026-11-18, "Can you make ruined villages look more ruined?", with five cards answered the same day:
each village its own age (a few nearly whole, a few mostly fallen, most in between, and its houses ranging from a
holed roof to wall stubs), rubble lying where it fell, moderate overgrowth by biome, vanilla blocks only, and less left
to salvage (half the doors gone and the rest hanging open, about half the beds, chests and workstations gone). Only
chunks generated from 0.38.0 on change; `ruinedVillages` still switches all of it off.

**Kinds and styles.** `RuinProcessor` now knows what a piece is (`Kind`: `HOUSE` under a `houses/` folder, farms and
animal pens included as villages file them; `STREET` under `streets/` or `terminators/`; `OTHER` for wells, meeting
points, lamp posts and decorations) and what grows back over it (`village/RuinStyle`: plains, taiga, savanna, desert,
snowy), both from the template's path `village/<style>/...`. A mod's village is matched by whole words of its folder's
name (`snowy_taiga` is snowy, `desert_oasis` desert, `rice_paddy` plains); where words disagree, dry beats cold beats
forest, and anything not recognised grows back as the plains. There is one processor for each kind and style
(`RuinProcessor.of`); its codec is `{kind, style}`, both optional, still never used since the processor is only added
in code. `RuinProcessor.HOUSE` and `OTHER` are the plains house and other.

**Age.** `RuinProcessor.villageAge(pivot)` is the mean of two rolls seeded by the pivot every piece of a village shares
(its first piece's), so a village's age runs 0 to 1, most villages near the middle. A house's decay
(`RuinProcessor.decay`) is its village's age give or take up to 0.35, seeded by the house's own position. Of 4,800
houses in 400 villages, a sixth came out nearly whole (decay under 0.2) and a sixth nearly gone (over 0.8).

**The collapse** (`village/Collapse`, run on houses in `finalizeProcessing`). It works on `village/PieceView`, the
piece's processed blocks by world position, which answers as a `BlockGetter` with each block turned the way the piece
is, and lets blocks be set, moved and removed (as cave air) before they are placed. A column is a room's when the run of
blocks at its top has two empty blocks under it and then a floor. A share of the house's columns, 0.1 + 0.9 x decay,
in patches about three blocks across (smooth noise over the world's x and z, seeded by the house), loses its roof over
rooms. Above decay 0.4 the tops of the walls go too, in those same patches: a column keeps less of its height as
((decay - 0.4) / 0.6)^1.5 grows, cut unevenly in two-block patches, and corners (walls meeting on both axes) are cut
0.7 as deep, so they stand longest. Then whatever was left hanging comes down: frame blocks (walls, floors, roofs,
posts, panes) must still reach the ground through other frame blocks, and anything that leans (ladders, signs, banners,
lanterns, torches, beds, carpets, plants) must still have what it leans on, a door or a tall plant both its halves.
Beds, chests, workstations and bells on a floor that gave way fall whole to the floor below, both halves of a bed or
double chest together, or are lost if there is no whole floor under them.

**Rubble.** Some of what fell lies where it landed: a third of the planks, wooden stairs and slabs as slabs or stairs
of the same wood, three logs in ten lying on their side (half of those a beam two or three blocks long), four stone
blocks in ten as cobblestone, mossy cobblestone, gravel or slabs of their family (stone bricks also cracked stone
bricks; sandstone sand and sandstone slabs; diorite, smooth stone and bricks their own slabs), a few terracotta blocks,
half the snow blocks as one to three snow layers, and wooden trapdoors lying flat. Off a roof over a room a block lands
on the floor under the hole; off a wall, an eave or a gable it tumbles one block to a side rolled for it, onto the floor
inside or the ground outside (up to a block outside the house), but never up on what is left of the wall beside it.
Rubble never lands on salvage, never fills a doorway or the way into one (a two-high gap between walls, or the spot in
front of a door), never puts snow on ice, and piles at most two deep.

**Salvage, doors and windows.** The new block tag `#mcremix:ruin_salvage` (beds, chests, trapped chests, barrels,
every workstation but the bell, cauldrons, brewing stands, furnaces, smokers and blast furnaces): 0.25 + 0.5 x decay of
them are gone from a house, so about half overall, a bed's or double chest's halves going together. Bells stay. Half
the doors are gone, both halves together (rolled by the lower half's position); the rest hang open. A house's windows
break 0.4 + 0.4 x decay of the time, the rest of a village's 0.4 as before. Doorways are found from the template's own
blocks (`originalInfos`, placed by `StructureTemplate.calculateRelativePosition`), so a doorway whose door was taken is
still kept clear.

**Overgrowth** (`village/Overgrowth`), more of it the more a house has decayed (growth 0.5 + 0.5 x decay). The floors
of rooms that lost their roofs grow over by style: in the plains moss blocks, moss carpets and mossy cobblestone, then
grass, tall grass, flowers, ferns and oak or birch saplings; in the taiga moss, podzol, ferns, large ferns, sweet berry
bushes and spruce saplings; in the savanna coarse and rooted dirt, grass, tall grass, dead bushes and acacia saplings;
in the desert sand over the floor and drifted two high against walls half the time, with dead bushes; in a snowy
village one to three snow layers (more against walls) on everything open to the sky, roofs and wall tops included,
never on ice or packed ice. Vines climb two to five blocks up walls from the bottom course (plains most, savanna
fewest, none in deserts or snow), and moss creeps over the lowest two courses of stone and over stone left open to the
sky. Fields run to weeds: 0.25 + 0.35 x decay of the farmland is back to grass or coarse dirt (sand in a desert, snowy
grass in the snow) with grass, ferns, flowers, dead bushes or snow where the crop was, and the rest grows its crop at
mixed ages. Saplings and berry bushes never grow in a doorway or the way into one. The old quarter of crops turned to
grass is gone; fields do that now.

**Streets** (`Kind.STREET`): a quarter of the dirt path is back to grass and a tenth more coarse dirt (not in the
snow), a desert street's smooth sandstone a fifth sand. Green villages grow weeds on a third of a street's grass, and a
snowy village's grass is snowy, with a snow layer on it.

**Same in every chunk.** A village piece is placed chunk by chunk, each chunk running the processors over the whole
piece. Every roll is seeded by a world position, and the world is only read inside the chunk being placed, which the
piece has not touched yet: `PieceView.free` and `worldAt` answer from the world there and, beyond it, take a spot
within the piece's extent for air the template left out and anything outside it as unknown. So a choice that needs the
world is made in the one chunk that places that block, and a house across a chunk border falls in the same way on
both sides.

**Burnt houses** (with Immersive Weathering) keep 0.6.0's look, and are stripped of salvage like the rest.

**Review.** One review round. Fixed, each with a test: ground or another piece reaching into a house where its
template has air was taken for air, so moss, plants, cobwebs or rubble could replace it (it is read from the world now,
inside the chunk being placed); a doorway whose door was taken was found by pairing the template's blocks with the
processed ones by index, which another processor's `finalizeProcessing` could upset (it is placed by position now); a
mod's village folder was matched by letters inside its name, so `rice_paddy` was icy (whole words now). Also tidied:
every position-seeded roll goes through `Collapse.roll`, the burnt-house salt named. The run with companions then
caught a tall grass in a savanna house left without its top half when the wall round it crumbled (vanilla's savanna
and plains houses keep tall grass, the taiga's large ferns): what kept a door's halves together now keeps anything in
two halves together, and `tallPlantsFallWhole` checks it. Left: rubble tumbling out of a
house can land in a neighbouring piece's space and stay there if that piece has air there (a known gap); burnt houses'
fallen roofs still leave what hung from them, as in 0.6.0; working out each house's decay once per pane and each
column's top again where it is needed, which costs little next to placing the piece. A vine said to be overwritten at
an inside corner is not: a spot holding a vine is not free.

**Tests.** `RuinTests` has nine new tests: `villagesAgeTogether`, `housesFallInWithDecay` (two plains houses, nearly
whole at the least decayed spot on the platform and stubs at the most), `ruinsAreTheSameAcrossChunks` (the plains
library placed whole and in four parts), `ruinsGrowOverByBiome`, `aboutHalfTheSalvageIsGone`,
`streetsGoBackToTheLand`, and from the review `ruinsLeaveTheGroundInThem`, `villageStylesComeFromFolderNames` and
`tallPlantsFallWhole`. A house is checked by placing it as built, then as a ruin on the same spot, and listing what is
wrong with the ruin that was not with the house: blocks that cannot survive where they are, sand or gravel with
nothing under it, solid blocks with nothing holding them, beds and doors missing a half, a doorway blocked. Of the four
it had, `ruinProcessorDecaysBlocks` now also counts doors gone whole or left open, and `ruinedVillagesCanBeSwitchedOff`
checks a door is left alone. Shares that hang on rolls are counted over spots far off, the same every run: one street
placed on the platform turned only one block of its 45 to sand in one layout, so `streetsGoBackToTheLand` checks its
street keeps its blocks and counts grass, coarse dirt and sand over a thousand spots.
`CompanionTests.someVillageHousesBurnedDown` now expects a burnt house's door and bed gone whole or left whole, the
door open.

In game (new worlds; `/place structure minecraft:village_plains` and the desert, savanna, snowy and taiga ones build a
whole village where you stand): shots in `builds/screenshots/0.38.0`.

## 52. The quest book (0.39.0)

Taran's ask of 2026-11-18, "Can you write a quest book that walks you through the progression but leaves room for
specific solutions to be determined by the player? Use FTB Quests.", with four cards answered the same day: nothing
but progress (no rewards, and no XP while enchanting is redesigned), show the whole road (every quest in a chapter
visible from the start, locked until the ones before it are done), inside the mod jar, and the idea, not the recipe
(each quest names a goal, why it matters and the rule behind it, and points to JEI and Ponder; never a layout or a
recipe).

**The book.** `tools/gen_quests.py` holds the whole book as data and writes it in FTB Quests' own SNBT (FTB Quests
2001.4.x for 1.20.1: file version 13, quest text inline, no lang files) into `src/main/resources/mcremix_questbook/`:
`data.snbt`, `chapter_groups.snbt`, one file per chapter under `chapters/`, and `index.txt`, which names the book's
version (16 hex digits of a SHA-1 over every file) and its files. It lives outside `assets` and `data`, so
`gen_assets.py` never wipes it. Run the script from the project root after any change. It refuses a dependency on a
quest not in the book, two quests on one spot, or a clash of ids, and warns of dependency lines that cross or run
through another quest. Ids are hashed from each chapter's and quest's key (`make_id`), so they never change between
versions and players keep their progress when the book updates; renaming a key loses that quest's progress.
`{Warm}`, `{Hot}`, `{Searing}`, `{Blazing}` and `{Cold}` in text become the heat words in colour (`&e`, `&6`, `&c`,
`&b`, `&3`), and a paragraph starting with `@` is a grey pointer to JEI or Ponder.

**Chapters.** Fifteen in order (The Hearth, Turning, Bloom Iron, Steel, Molten Metal, Tar Spirit and Glass,
Electricity, Aluminium, The Steel Furnace, Heat and Cooling, Titanium, The Steel Column, Crude Oil, Liquid Air, Sulfur
and Dyes) and a Side Roads group (Ruins, Decor): 130 quests, each chapter's turning points drawn as big hexagons.
A task is an item in the inventory (FTB Quests ticks it on any inventory change), a block seen working (an observation
task on a block state: a lit Furnace, a Searing Furnace, a Searing and a Blazing Steel Furnace, an Electrolyser with
both electrodes, a formed big crucible, an air column grown icicles; or on the new block tag `#mcremix:wooden_shafts`,
which `gen_assets.py` writes beside the item tag), the village structure tag for the ruins, or a checkmark where
there is nothing to hold (a gas, a column drawing every cut). Substitutes and side lines (slag, weathering, wood, the
big crucible, petroleum coke, paraffin wax, gunpowder, the pale shades and the like) are optional, so a chapter
completes without them. A quest that needs another chapter's step first waits on that quest: the first review found
eleven that opened before what their recipes take could be made. Seven wanted a pressed sheet, so they now wait on the
Mechanical Press: the goggles, Create's steam engine, the mechanical pump (fluid pipes), brass and the vat's copper
mixer (a whisk), caustic soda (a mixer and a fan) and iron casing. The press and the drill wanted andesite casing,
Power Grid's generator parts a brass Mechanical Crafter, and its heating coil a coil from the coil winder. The goggles
left the shafts quest for one of their own after the press.

**Second review** (the last round). Every quest's claims were checked against the code, and each finding was checked
again by a second reader before anything changed: 73 held up (many of them the same point found twice) and 12 did not.
What changed, in about forty quests:
- Recipe details out, since JEI has them: the furnace's eight cobblestone, two logs to six shafts, the iron anvil's 31
  iron, the stone anvil's stones, the cementation pack's clay, four blister steel, the casings as sheet on stripped
  log, the coil winder's stick and cardboard, two pellets to a bushing, four platinum nuggets to a gauze, the
  gunpowder ratio and the briquette's pitch.
- Claims the code contradicts: a Furnace heats a basin or boiler above it by the fuel burning in it, and heat from
  under it passes up as it is (a soul campfire beneath only warms or simmers); a part's own material sets how far it
  reaches from a support; raw iron, iron ore and ancient debris aren't fired at Hot ("Raw Iron Won't Smelt", since a
  crucible does melt it); the crucible melts iron, steel and netherite at any Blazing heat, Power Grid's basin heater
  included; lab glass cracks at Searing itself; the sea gives salt water even where it snows; only the Steel
  Condenser's jacket refuses liquid nitrogen (the still's coil condenser takes it); titanium needs twice aluminium's
  cooling (it makes about three times the heat); the air column draws argon from a section of its own between
  nitrogen and oxygen, spare sections sitting under the top; reflux stands in for the empty sections between close
  cuts but makes no room for a missing cut; titanium sponge needs no steel vat; a diazo salt keeps where it is cold
  enough to snow; wax waxes what honeycomb waxes. DESIGN.md said the same as the old text about titanium's heat, the
  crucible and the steel vat, so those three lines now follow the code too.
- Unlock order: charcoal opens straight off the Furnace (a campfire under it is Warm with nothing to light) and Hot
  waits on both charcoal and lighting. No dependency can gate the first lighter, since flint and steel takes iron and
  iron comes later, so the light quest says where one turns up: ruined portal chests hold flint and steel and fire
  charges, and mineshafts, dungeons and shipwrecks iron (only village chests lose theirs). Coal tar, wood spirit and
  salt water now wait on iron (a bucket or a pipe), weathering on iron (shears, for honeycomb), the golden apple on Hot
  (gold), salt on the heated basin, Blazing on chlorine (hydrogen), PVC on polyethylene (ethylene), naphtha cracking on
  the Steel Furnace's fuel quest, and sulfur on bauxite liquor (red mud).

**Installing it** (`compat/QuestBook`, called at common setup). Without FTB Quests loaded it does nothing. With it,
it reads the book from the jar and looks in `config/ftbquests/quests`. With no `chapters/*.snbt` there (FTB Quests'
own empty book has none) it writes the book and `mcremix_book.txt`, which holds the version and a SHA-1 of each file
written. With the marker there and the same version, nothing. With an earlier version, it replaces the book only if
every file it wrote still matches its hash and no chapter was added, deleting only the files it wrote; otherwise, and
with chapters but no marker, it leaves the book alone and logs that deleting the folder brings the mod's book back. A
marker naming a path outside the folder is refused. FTB Quests saves its book only when it is edited: in the dev
client, playing, completing quests, and saving and quitting left every file matching, and quest progress lives in the
world (`saves/<world>/ftbquests`). A restart with a newer book logged "Updated the Minecraft Remix quest book", and
the world's three completed quests were still complete.

**Seeing it.** `./gradlew runClient -Pquests` (or `runGameTestServer -Pquests`) also loads FTB Quests 2001.4.22, FTB
Library 2001.2.13 and FTB Teams 2001.3.2 from `maven.ftb.dev`; Architectury is already there for Power Grid. In game,
`/ftbquests open_book` opens the book.

**Tests.** `QuestBookTests.questBookNamesThingsThatExist` reads the book from the jar and checks that every item and
icon it names is registered, every block state it looks for parses against its block, every block tag it looks for
has blocks, the structure tag exists, no id repeats and every dependency is in the book.
`questBookInstallsOnlyOverItsOwnUnchangedBook` runs the installer in a temporary folder through each case above:
installing into an empty folder and into FTB Quests' empty book, leaving the same version be, updating an unchanged
earlier version (and deleting a chapter the new book drops), keeping a changed book, a book with a chapter added and
someone else's book, and refusing a marker that points out of the folder. FTB Quests' own detection was checked by
hand for one quest of each kind (a checkmark, an item, a look-at), not for every quest.

**Known gaps** (left, per the one-review rule): a crash partway through replacing the book leaves files that no
longer match the marker, so the next start keeps them as a changed book until the folder is deleted; a later FTB
Quests that rewrites older books on load would make every book look changed, so updates would stop until the folder
is deleted; the text is English only.

## 53. Shorter, livelier Ponder and quest text (0.39.1)

Taran's ask of 2026-11-22, "For ponders and quest descriptions, can you make explanation more consise, state the
obvious less, and make them sound fun without being cringe?", with one card answered the same day after samples:
more playful (more personality in the quests and a few more asides in Ponder, still no jokes for their own sake).
Nothing but text changed.

**Ponder.** 335 of the 373 text boxes in this mod's 54 scenes are reworded, 14% fewer words in all, and no box is
over 30 words now (41 were). Out went what the scene already shows, what JEI lists (recipe amounts, every fuel) and
lines that repeat the scene's title; in came a short aside here and there. Every scene keeps its boxes, timings and
keyframes, so the lang keys (`mcremix.ponder.<scene>.text_N`) are the same: only the strings in the `*Scenes.java`
classes and their values in `en_us.json` changed, and `ponder_lang()` in `gen_assets.py` gives the same values from
the Java. Create's own scenes copied into this mod are untouched. Two scenes were also put right: the Steel Furnace
scene now gives the fuel ladder as the code has it (fuel oil goes furthest, then coal tar, light oil, creosote,
ethylene and fuel gas; hydrogen, ethylene and fuel gas burn Blazing) and leaves the full list to JEI, and naphtha
cracking's pressurised steam comes from a Pressurizer, not a boiler.

**Quests.** 124 of the 130 quests' descriptions and three chapter subtitles (The Hearth, Turning, Electricity) are
reworded in the same voice, 5% fewer words. The quest text was already lean, so most of the change is voice, with
lines that repeat another quest or the chapter's subtitle taken out (Bakelite's list of Power Grid parts, the
transformer's steel core, steel as iron that soaked up carbon). Keys, titles, quest subtitles, tasks, dependencies and
layout are unchanged, so ids and progress carry over, and every number, heat word and JEI or Ponder pointer is kept.
The voice is written down at the top of `tools/gen_quests.py` for later edits. The book's version is now
`5646b40b394c4a29`, so `compat/QuestBook` replaces an installed 0.39.0 book that nobody has edited and leaves an
edited one alone.

**Known gaps:** the text is still English only, and none of it was read in game; the strings are the same keys and
the same SNBT fields as 0.39.0's, which were.

## 54. Power Grid's parts made as real ones are (0.40.0)

Taran's ask of 2026-11-25, "Can you make the recipes more realistic for Create: Power Grid?". Claude surveyed all 116
of Power Grid 0.6.2's recipes (21 already changed by 0.14.0, 0.16.0 and 0.37.0) and proposed about 40 more, row by
row, in the design folder's `power-grid-recipes.md`, then asked seven cards. Taran answered all seven the same day:
every part made as real ones are, with the fantasy gadgets left alone (the pick); silicon purified the real way (not
the pick, which was arc-furnace silicon alone); real gases in tubes, neon from the air column (the pick); wire drawn on
the Coil Winder (the pick); PVC insulation (the pick); capacitors of aluminium and waxed paper on the Coil Winder (the
pick); and the battery as Volta's pile in salt water (the pick), answered in words with a new ask: "also add a high
capacity battery that uses the sodium and sulfur recipe". That battery had four cards of its own, which Taran answered the same day:
heat, capacity and recipe as Claude picked them, and the look as Power Grid's Battery in dark steel, not the grey
painted cabinet Claude picked (below).

**Recipes** (`tools/gen_powergrid.py`, run last by `gen_assets.py`, and the motor and integrated circuit in
`gen_assets.py`). Power Grid's recipes are replaced by files of the same name under `data/powergrid/recipes`, and
switched off with a `forge:false` condition where this mod makes the part another way:

| Part | Now |
|---|---|
| Copper, iron and gold wire | drawn on the Coil Winder, an ingot into four (`coiling/*_wire`); the saw recipes are off |
| Insulated copper wire, copper cord | four wire and a PVC sheet make four; a cord is two in a PVC jacket |
| Magnet | a steel ingot magnetised (`magnetization/magnet`); andesite alloy's is off |
| Generator rotors, housing | steel plate laminations round copper coils; steel plate housing |
| Electric motor, commutator | coke brushes |
| Resistor, potentiometer, varistor | coke on Bakelite with copper leads, four at a time; a carbon track under a copper wiper; zinc oxide between two copper wire |
| Capacitor | two aluminium sheets, two paper and a wax rolled on the Coil Winder into four (`coiling/capacitor`) |
| Battery | three layers of copper and zinc plate wet with 250 mB of salt water; `mixing/acid` is off |
| Unetched circuit board | a wax resist (honeycomb or paraffin), deployed, in place of dough |
| Relays, gauges, multimeter, device and wire connectors, factory light | iron, Bakelite, brass, glass, the magnet and a vacuum-sealed light bulb; the multimeter needs no Gizmo |
| Diode, VFET, BJTs, integrated circuit, solar panel | made on a silicon wafer, the BJTs with gold wire, the IC with gold, copper and polyethylene, the panel in polyethylene and aluminium under glass |
| Tubes and bulbs | iron plate anodes, iron wire grids, quicklime cathodes, phosphor for the CRT, and a gas for five of them (below) |

The FE Inverter, Electrical Gizmo, Electro-Baton, Electro-Zapper and Nether Transformer keep Power Grid's own recipes
(card). A Resistive Coil is now wound on a Brick in place of a Stick.

**New things** (`registry/ModPowerGrid`, `fluids/Chemical`). Seven items: zinc oxide (zinc nuggets fired at Searing),
phosphor (two zinc oxide and quartz mixed superheated into willemite), the quartz briquette (quartz, coke and 50 mB of
pitch pressed), crude silicon, polysilicon, the silicon ingot and the silicon wafer. Three fluids: crude
trichlorosilane, trichlorosilane and neon (a gas). Each has a structural formula: ZnO, Zn2SiO4, SiHCl3, and Si and Ne
alone (`StructuralFormula` colours neon a paler blue than argon).

**The silicon chain.** The Arc Furnace reduces a briquette to crude silicon for 32 kJ and melts polysilicon into an
ingot for 16 kJ. Crude silicon is a catalyst in the Steel Furnace at Hot: 300 mB of hydrogen chloride over it gives
100 mB of crude trichlorosilane and 100 of hydrogen, and it wears away an item a batch (`catalyst_lasts` 300). The hot
tube runs it too: it now takes any Steel Furnace job with a catalyst at Hot or below that takes one fluid and lays
nothing down (`HotTubeBlockEntity.runs`). Crude trichlorosilane distils at Warm into 950 mB of trichlorosilane and 50
of ferric chloride. **Steel Furnace jobs may now lay a solid down** (`SteelFurnaceRecipe.deposit`, its one item
result): trichlorosilane with hydrogen piped in as its second feed lays a polysilicon in the tray at Blazing, a hopper
or hand taking it out as fired things are, and gives back 300 mB of hydrogen chloride; a full tray stops the job as a
full tank does. A saw cuts an ingot into eight wafers. One crude silicon makes about 0.95 polysilicon, so a briquette
is about seven and a half wafers, and the hydrogen chloride and hydrogen go round.

**Gas-filled tubes** (`PressurizerBlockEntity`, `VacuumSealingRecipe.gas`). The vessel has a gas tank of 100 mB. A
seal may take one fluid ingredient, its gas: the barretter and thyratron 10 mB of hydrogen, the neon bulb and regulator
tube 1 mB of neon, the growth lamp 5 mB of argon. Piped in, neon and argon go to the gas tank; hydrogen, which ammonia
takes as its second feed, goes there only while the vessel holds parts of a hydrogen-filled seal. Of the seals what it
holds is enough for, gas included, it seals the one that uses every kind it holds, then a gas-filled one, then the one
with the most ingredients. With nothing in the vessel that is sealed in the gas it holds, a pipe can draw the gas
off. Goggles show the gas held and, short of it, "Still wants 10 mB of Hydrogen to seal". A Steel Furnace whose tray
is full says to take out or draw off what it made.

**Neon from the air** (`Column`, `DistillingRecipe.trace`). A distilling recipe may carry a trace too little for a cut,
`"trace": {"fluid": ..., "every": ...}`: liquid air's is a mB of neon for every 55,000 mB split. The column counts what
it splits (`TraceOwed`, saved) and gathers the trace in a 100 mB tank at its very top; in the air column what has no
room there escapes over the top. Only a pipe on the top face of the top section draws it off
(`ColumnSectionBlockEntity`'s `UP` capability), and nothing goes in that way. Goggles show it, and JEI's liquid air
page shows it at the end of its bar with how many buckets make a mB.

**The Coil Winder** draws wire (an ingot, 160 ticks of work) and rolls capacitors (320). Of the recipes what it holds
is enough for, it winds the one that uses everything it holds (`KindSlots.usesEvery`), then the one with the most
ingredients, so the parts of a coil and an ingot wind the coil first. JEI hides Power Grid's Blazing Acid and its
bucket.

**Ponder and quests.** The coil winder scene gains wire drawing and capacitors and winds the Resistive Coil on a
Brick; the vacuum sealing scene gains a line on gas-filled tubes. The quest book gains four quests (crude silicon,
polysilicon and wafers in the titanium chapter, neon in the liquid air chapter), the Power Grid quest asks for the
Coil Winder and drawn wire, and the coils, salt water, vacuum and argon quests say what changed.

**The sodium-sulfur battery** (`battery/SodiumSulfurBatteryBlock`, `SodiumSulfurBatteryBlockEntity`, registered in
`ModPowerGrid`). It subclasses Power Grid's `BatteryBlock` and `MultiBlockBatteryEntity` with its own block entity
type and `SimpleBatterySpec`, so it is Power Grid's Battery in every other way (joining up to 3 by 3 by 5, the Device
Connector, its charge kept on the item, Display Links) and joins only its own kind. Its spec: four times Power Grid's
`acidBatteryCapacity` a block, and it comes full (the sodium is the charge); 12.45 to 12.6 V from full to 40%, then
down to 10.8 V empty; 0.05 Ω plus a term that only matters in the last tenth (Power Grid's is 0.1 Ω full and over
100 Ω at a fifth). Its heat settings (150 W, mass 3) come from a `ThermalValues.Provider` it registers, since Power
Grid's `CThermal` only knows Power Grid's blocks. The controller checks every 10 ticks that every block under its
bottom layer has Warm heat or hotter (`LabGlass.heatUnder`, so a Furnace below counts); `updateParameters` sets the
spec's voltage and resistance (divided by the battery's size) while hot and 10 kΩ, Power Grid's own highest, while
cold, even when empty, so a drained battery warmed again still charges. Goggles show its charge in Wh and whether it
is hot. The beta-alumina tube is two alumina and a soda ash compacted into an unfired tube, fired at Blazing for 400
ticks; the battery is a Steel Casing going round the assembly line twice: deploy a tube, fill 100 mB of molten sodium,
fill 250 mB of molten sulfur, press. The crucible melts a sulfur into 100 mB of molten sulfur (Warm, the heat of what it
melts into), the settling recipe backwards. It looks like Power Grid's Battery (Taran's look card): Power Grid's side and
top and their connected sheets, kept as palettes in `tools/powergrid_textures.json` (Power Grid is Apache-2.0), with
the copper ribs sulfur yellow shade for shade, the grey frame dark steel (`gen_decor.STEEL`) and the pale panels
beside the ribs as they are. They join across the battery with Create's RECTANGLE connected textures as Power Grid's
do (`ModSpriteShifts.SODIUM_SULFUR_BATTERY` through `ColumnCTBehaviour`). A Ponder
scene (`BatteryScenes`, a two-high battery on a magma block) and an optional quest in the sulfur chapter (135 in all)
go with it.

**A ruins test made sturdier.** With this version's tests added, `ruinsGrowOverByBiome` (0.38.0) sat, in a run with
companions, where its worst-off taiga house fell in almost entirely (a sixth left standing) and grew nothing of the
taiga kind, so it failed every such run.
Each kind of house is now placed at the two spots on the platform where it would be worst off, and what grew in both
is counted together (`RuinTests.worstOff`).

**Known gaps:** the sodium-sulfur battery's temperature, as Power Grid's thermometer reads it, is the heat of its own
current, not the heat under it; hydrogen left in the gas tank seals light bulb parts as barretters until it runs out (a pipe can draw
it off once no hydrogen tube's parts lie in the vessel); argon's half again in the Arc Furnace applies to silicon
melts as it does to sponge; and the Arc Furnace's charge is drawn as titanium sponge whatever it holds.

## 55. Flint tools and bread from the mill (0.41.0)

Taran's ask of 2026-11-26, "Can you add bread from the mill and flint tools to replace wood and stone?", two ideas
from the idea bank's third round. Claude checked Create's bread chain first (milling a wheat gives 1.5 flour on
average; dough is flour and a water bucket, a mixer's 1000 mB or a fan's splashing, all of which need iron; dough
bakes into bread on a campfire, smoking or smelting; Create's cake takes dough; the millstone is a cogwheel, andesite
casing and stone, so it comes with andesite alloy) and asked eight cards. This version was built on Claude's pick for
each while Taran's answers were pending, and Taran then chose seven as picked: bread, cake and cookies need flour; no
hand quern; a water bottle makes dough; flint is knapped on stone; a knife in place of the sword; sharp but brittle;
wooden and stone tools gone everywhere. The eighth went the other way (2026-11-27): rather than punching trees, logs
need a flint hatchet, so the version was changed before it merged (Logs need an axe, below).

**Knapping** (`flint/Knapping`, a `PlayerInteractEvent.RightClickBlock` handler). Flint used on a block in
`#mcremix:knapping_stones` (the overworld's and the nether's base stone, `#forge:cobblestone`, `#forge:stone`, smooth
stone and the three stone anvils) is struck on it: the click is taken on both sides, and the server counts strikes by
striker and block, starting again when the striker moves to another block. The fourth strike in a row
(`STRIKES_NEEDED`) uses up a flint and gives Knapped Flint (into the inventory, or dropped). Each strike throws flint
and block particles and plays stone and pot clicks that rise in pitch; the last breaks with a pot's crack and crits.
The event is cancelled and its use-block and use-item results are both denied, because Create's Deployer fires the
event but reads those results rather than the cancelling; so a Deployer holding flint strikes once a push and leaves
the flake in its overflow. JEI has a Knapping page (`KnappingCategory`, laid out as `BloomCategory`: flint jumping on
a stone block, "4 strikes on stone"), with the common stones as catalysts, and Ponder a scene (`FlintScenes.knapping`:
gravel dug for flint, four strikes, the flake) on flint, Knapped Flint and every flint tool.

**Flint tools** (`flint/FlintTools`). A tier registered with `TierSortingRegistry` after stone and before iron, so it
mines whatever stone did (iron ore needs only stone) and nothing more; its own tag, `mcremix:needs_flint_tool`, is
empty. Level 1, 65 uses (stone has 131), speed 6 (iron's), stone's attack bonus and enchantability, mended with
Knapped Flint. The pickaxe, hatchet (an `AxeItem`), shovel and hoe take stone's attack numbers; the knife is a
`SwordItem` of 2 and -2 (4 damage at 2 attacks a second, against the stone sword's 5 at 1.6) that cannot sweep
(`FlintKnifeItem` refuses `SWORD_SWEEP`). Recipes are vanilla's shapes in Knapped Flint and `#forge:rods/wooden`, but
the hatchet is 2x2 (`KK`, `KS`: three flakes and a stick) so that it crafts in the inventory, and the knife is a flake
on a stick; each has a recipe advancement that unlocks it with the first flake. They are in
`#minecraft:pickaxes`, `axes`, `shovels`, `hoes` and `swords` (so `#minecraft:tools` and decorated pots), the pickaxe
in `#minecraft:cluster_max_harvestables`, and `#mcremix:flint_tools`. Better Combat, where installed, gives the knife
its dagger preset, the hatchet its axe and the pickaxe its pickaxe (`data/mcremix/weapon_attributes`). Textures are
drawn in `tools/gen_early.py` from ASCII sprites: a dark glassy flint head lashed with cord to a stick.

**Wooden and stone tools gone** (`flint/OldTools`). Their ten recipes are off (`forge:false`) and the creative tabs
leave them out (`OldTools.fillTabs` puts the flint tools where the stone ones were in the tools and combat tabs), so
JEI, which builds its list from the tabs, does too; removing them from JEI as well only logged an error for each. `FlintTools.replace` gives the flint tool for one of them, keeping count, tag (name, enchantments) and
wear as the same share of its uses; it is used by a global loot modifier (`mcremix:swap_old_tools`,
`SwapItemsModifier`, last in the list) on every loot table, by `EntityJoinLevelEvent` on a mob's hands (a wither
skeleton's stone sword), and by `VillagerTradesEvent`, which wraps every trade so a toolsmith's stone tools come out
flint. Vanilla's `story/mine_stone` and `story/upgrade_tools` advancements show and ask for the flint pickaxe, and
`husbandry/wax_off` counts the flint hatchet.

**Logs need an axe** (Taran's card, `flint/LogsNeedAnAxe`). A `PlayerEvent.BreakSpeed` handler sets the dig speed to 0
on a block in `#mcremix:needs_an_axe` (which holds `#minecraft:logs`: logs, wood, stripped logs and wood, stems and
hyphae) unless the main hand can `AXE_DIG` or is the correct tool for the block, so hands and other tools make no
headway, on the client (no cracks) as on the server. Creative breaks as ever, never asking the dig speed. A Deployer's
player digs at the same speed, so it needs an axe in hand too, while a Mechanical Saw and explosions break logs with
none. Starting on such a block without an axe (`LeftClickBlock`, action START, on the server, a player in survival)
puts "That log needs an axe. A flint hatchet will do" on the action bar, once a click. Leaves give the hatchet its
stick: a global loot modifier (`mcremix:leaf_sticks`, `LeafSticksModifier`, `chance` 0.1, with `survives_explosion`)
adds a stick a tenth of the time to any `#minecraft:leaves` loot that holds no leaves block (shears and silk touch take
the block, and no sticks with it, as in vanilla), on top of vanilla's 1 in 50: about one leaf in eight. Vanilla's first
tutorial hint ("Punch it to collect wood") says "Its logs need a flint hatchet". Known gaps: a spawn far from gravel
means a walk before the first hatchet (a ruin's planks and the bonus chest are the other ways in), and logs placed as
decoration need an axe to take down too.

**Bread** (`tools/gen_early.py`, `food/KeepBottleRecipe`). Vanilla's `bread` and `cake` recipes are off and `cookie`
takes `#forge:flour/wheat` in place of wheat. Everything else is Create's: milling or crushing wheat, dough from a
water bucket, mixing or splashing, and dough baked on a campfire, smoked or smelted, and its cake made with dough.
A new recipe type, `mcremix:crafting_shapeless_keep_bottle`, is vanilla's shapeless crafting that hands back a glass
bottle for each potion it uses; flour and a water bottle (`forge:partial_nbt`, Potion `minecraft:water`) make dough
with it, so the first bread needs only glass.

**Quests.** The Hearth chapter opens with Flint Tools (a flint pickaxe, the hatchet first), which the campfire and Furnace quests now
follow, the rest of the chapter moved a column right; Turning gains Bread from the Mill (flour and bread) after
Andesite Alloy, and says a millstone grinds gravel into flint every time. 137 quests.

**Known gaps:** wooden and stone tools already in inventories, in chests opened before 0.41.0 or in item frames stay
as they are (they still work); a player holding flint over stone cannot place a torch from the offhand onto it with
that click; knapping progress never runs out, so three strikes now and one an hour later still make a flake.

## 56. Realistic ores (0.42.0)

Taran's ask of 2026-11-27, "Can you add realistic ores and coordinate it with my other mod Exploration Remix so that
they look good in each biome?", with nine cards (design/realistic-ores.md): replace vanilla's ores, process each
mineral its own way, a few big ore bodies, no hints at the surface (not Claude's pick: no gossan, no pan), both mods,
deeper is richer. Three cards (which minerals, their looks, the old sources) were still open when this was built, so
it follows Claude's pick for each.

**Minerals and their rocks** (`ores/Mineral`, `ores/Host`, `registry/ModOres`). Eleven minerals (bog iron, hematite,
magnetite, malachite, chalcopyrite, native copper, sphalerite, gold quartz, ilmenite, pyrite, native sulfur), each
with the list of rocks it occurs in. Every pair is an ore block, `<rock>_<mineral>_ore` (plain stone's is
`<mineral>_ore`), 111 in all over 31 rocks: vanilla's stones, both sandstones, seven terracottas, the soft ground bog
iron lies in, and Create's limestone, asurine, crimsite, ochrum, veridium, scorchia and scoria, which Exploration
Remix builds its layers from. An ore copies its rock's block (`Host.like`: for Create's stones the vanilla block
Create builds them on, with the stone's map colour), 1.5 harder (0.5 for soft ground), and needs the right tool;
basalt's ores are pillars and keep the basalt's axis. Bauxite, rock salt and ilmenite sand are rocks of their own
(`OwnRock`). `ModOres.ore(mineral, host)` gives the block or null. Everything else about them (textures drawn on each
rock's own texture in the mineral's habit, models, loot, tags, recipes, the biome tags and lang) is written by
`tools/gen_ores.py`, which reads the two Java enums so the lists live in one place; `gen_assets.py` runs it.

**Ore bodies** (`ores/Formation`, `ores/Body`, `ores/OreBodies`, `ores/OreBodiesFeature`). Each formation has a grid
(`cell`), and each cell holds one body or none (`chance`, by the biome on the ground over the cell's centre where the
formation asks for one, through `SurfaceClimate`, the overworld's climate read at depth 0, so a body under a mountain
belongs to the mountain whether or not that column is generated). A body's place, size, shape and twist are hashed
from the seed and its cell (`Hash`), so the feature, placed once per chunk at `underground_ores` with no placement
(`forge:add_features` on `#minecraft:is_overworld`), draws only the chunk's own blocks of every body that reaches it,
and a body comes out whole in any order of chunk generation. Plans are cached in a small lock-free table keyed by
dimension, seed and cell. `Body.at` says what a block is (nothing, the mineral, its accessory, the halo, the weathered
cap) and `Body.place` makes it the ore of the rock the block is, through `Rocks`, a block-to-rock table built the first
time it is asked; rock the mineral does not occur in is left alone. Shapes: lens, bed (wide, thin, waving), vein
(steep, pinching and swelling), stock (porphyry's tall web of veinlets in a pyrite halo, malachite within 18 blocks of
the ground, its last 3 leached bare), pods on a string, sheets, seams and blanket (bauxite, under the soil, never the
grass). A body set by depth comes up no higher than one block under the ground (`OreBodies.shallowest`), so a shallow
lens never lies open on flat ground (the no hints card); ilmenite sand, which lies on black beaches, is the one that
reaches the top block. Formations are kept out of chunks they cannot reach (`Mode.HEIGHT` bounds), and the deep ones
(`*_DEEP`, at the depths of Exploration Remix's layers) out of worlds that do not reach those depths. After the bodies: pyrite's few
small clusters of cubes in every chunk's rock, native sulfur crusting about a third of the rock round lava and magma
below y 0, and any vanilla iron, copper or gold ore (or raw iron or copper block, or Create's zinc ore) still in a
section, found cheaply with `PalettedContainer.maybeHas`, turned into the real mineral in the rock most of its
neighbours are (`OreBodies.realOre`).

**Vanilla's ores out.** `forge:remove_features` takes vanilla's iron, copper and gold ore features and Create's zinc
ore out of the overworld; the conversion pass catches the rest (vanilla's big noise veins, other mods' and Exploration
Remix's own veins). Coal, lapis, redstone, emeralds, diamonds and the nether's gold stay.

**Processing** (`tools/gen_ores.py` recipes and tags). Bog iron, hematite and magnetite are
`forge:raw_materials/iron` and fire Searing into a bloom; malachite and native copper are raw copper (malachite gives
off carbon dioxide); chalcopyrite, sphalerite and pyrite are roasted Hot first, into copper matte, zinc calcine and
hematite, giving off sulfur dioxide (which the Furnace's tank takes, or vents as the 0.35.0 cloud), and are kept out of
the raw-material tags so Create's crushing and the crucible cannot skip the roast. The iron, copper and gold minerals'
ore blocks are in vanilla's `minecraft:iron_ores`, `copper_ores` and `gold_ores` block tags (piglins guard gold by
them, and other mods key on them), but not the item tags, which would hand them to vanilla's and Create's raw ore
recipes. Gold quartz is raw gold and needs an
iron pickaxe; ilmenite crushes into black sand and ilmenite sand washes into it. Create crushes every ore block into
its mineral and three quarters of another. Create's zinc ore smelting is off. Washing red sand no longer gives bauxite
(the old sources card, Claude's pick); rutile from basalt and platinum from red sand stay.

**Exploration Remix.** Its deep layers (y -784 at the bottom) hold the deep formations: magnetite and porphyry in the
Blue Reaches, hematite and zinc in the Deep Gardens, gold veins through the Wasteland, native copper and ilmenite in
the Wasteland and the Galleries. Their rocks are hosts, scoria included (`Host.SCORIA`, added for the Wasteland), so a
deep body runs on through asurine, blackstone, scoria and scorchia. ER's own veins (vanilla ores in its palette) are
turned by the conversion pass; its pull request (0.23.3) has them write the real ores directly, each in the rock round
it: gold quartz in Lantern Lake, the Ember Gardens, the Wasteland and the Galleries, chalcopyrite in the Silver Fern
Rift, hematite (in limestone and calcite, which is why calcite takes hematite) in the Ivory Root Cavern, with vanilla's
ores in their place when Minecraft Remix is missing. Its `basalt_rock` and `cave_rock` tags take `#forge:ores`, so the
ores in its rock count as that rock. To see them in a dev
client, `-PexplorationRemix=<jar>` loads a jar zipped from ER's `build/classes/java/main` and `build/resources/main`
with its refmap (`build/tmp/compileJava`) and manifest, through a flat-dir repository as a plain runtime dependency: its
release jar's mixin shadows keep their SRG names when moddev remaps it, and its `rune.*` mixins trip Registrate's
unused-callback check at start-up in a dev client (only there: outside dev it is a log line), so the dev jar leaves
those out of `explorationremix.mixins.json`.

**Quests.** The Hearth gains Real Ores after Flint Tools, and the copper, iron, zinc, bauxite, black sand and sulfur
quests say where their ores come from now (`tools/gen_quests.py`): 138 quests.

**Tests** (`src/gametest/java/com/mcremix/ores/OreTests`, eight): every mineral has an ore in each of its rocks and
leaves other blocks be; each ore takes its tool (flint for most, iron for gold quartz, a shovel for bog iron, Silk
Touch keeps the block); every formation plans the same body every time and keeps it inside its bounds and its reach;
bodies set by depth stay at least a block under the ground, except ilmenite sand; vanilla's ores and Create's zinc
turn into the real minerals in the rock round them (iron ore in calcite as calcite's hematite, in diorite, which
hematite is not found in, as plain hematite); drawing a chunk far from the tests
turns only rock into ore (a magnetite lens takes its stone, glass through it stays glass, copper ore in granite becomes
granite's chalcopyrite); the bodies are in every overworld biome's features and vanilla's iron, copper, gold and
Create's zinc are not; and each mineral goes its own way to its metal, the sulfides giving off sulfur dioxide and
never melting or crushing straight into metal. `PowerGridRecipeTests` now checks that washing red sand turns up gold and
platinum but no bauxite.

**Known gaps:** worlds made before 0.42.0 keep their vanilla ores in chunks already generated; a body crossing rock
its mineral is not in (crimsite and ochrum take only hematite) leaves that rock bare; Exploration Remix's gilded
blackstone and redstone stay as they are; the conversion pass sees each chunk once, when its own features are placed,
so a vanilla ore that a neighbour's feature writes into it afterwards (a vein near a chunk edge, or another mod's ore
feature that runs after this one) stays vanilla.

## 57. Rotted wood and zombie villagers in ruins (0.43.0)

Taran's ask of 2026-11-27, "Can you add rotted wood for ruined villages and have ruined villages always spawn zombie
villagers at night?", with seven cards: every overworld wood (not Claude's pick, which was oak, spruce and acacia),
doors and trapdoors with boards missing, a stick now and then (not Claude's pick, which was the block itself, for
building only), floors that give way if you land on them, more rot the older and damper, a ruin's zombies are zombie
villagers, anywhere in the ruin. Said in the thread without a card: only ruins have rotted wood, mushrooms grow on it
as on podzol, burnt houses stay charred, and Silk Touch keeps the block whole, as it does glass.

**Blocks** (`village/RottedWood`, `registry/ModRottedWood`). `RottedWood.Wood` lists the eight overworld woods and
`Kind` the eleven blocks of each (log, wood, stripped log, stripped wood, planks, stairs, slab, fence, fence gate, door,
trapdoor), named `rotted_<vanilla id>`: 88 blocks. They are vanilla's blocks (`FenceBlock`, `DoorBlock` with the wood's
`BlockSetType`, and so on) with rotted wood's properties: a duller map colour than the wood's, hardness 0.6 (0.8 for doors and
trapdoors), wood's sounds quieter and lower. Logs and wood strip with an axe into the rotted stripped ones
(`RottedWood.Pillar`); planks, stairs and slabs give way (`Planks`, `Stairs`, `Slab`, through `RottedWood.giveWay`).
A door broken by its upper half (`RottedWood.Door`) drops what its lower half would with the same tool and takes that
half away quietly, so Silk Touch keeps it whichever half is hit: vanilla drops a door from its lower half's loot, and
breaks that half with no tool once the upper one is gone.
`RottedWood.rotted(state)` gives what a sound block becomes with its properties kept, from a table built the first time
it is asked, and `RottedWood.setup` sets fire's odds (vanilla's for the sound wood: doors and trapdoors do not burn) and
composting (one in two). Textures, models, loot, tags and names come from `tools/gen_rot.py`, which reads the two enums
from the Java: each texture is drawn from vanilla's for the sound wood (in 0.43.0 darkened, desaturated toward
grey-brown, mottled, seams opened, boards checked across the grain and split along it, soft spots, mycelium; bark fallen
away in patches on logs with a small bracket fungus; a log end's heart gone soft and cracked; doors and trapdoors with a
board missing and a rotted foot, their iron rusted; 0.43.1 drew them again more quietly, section 58), and the
blockstates and models are vanilla's own pointed at them. Loot
is a stick a third of the time, the block with Silk Touch (both halves of a double slab; a door from its lower half
only). Block tags: `mineable/axe`; `wooden_fences`, `fence_gates`, `wooden_doors` and `wooden_trapdoors`, so fences
join sound ones and villagers and zombies treat the doors as wooden; `mushroom_grow_block` for the whole blocks; and
`mcremix:rotted_wood` (blocks and items). No item tags, so nothing crafts from it and it is not fuel.

**Giving way.** `giveWay` is farmland's trampling rule at half the odds: something living of more than 0.512 cubic
blocks (a zombie, a player, not a chicken), a mob only if `mobGriefing` lets it, never a player in creative,
spectator or adventure mode, with a chance of (fall distance - 0.5) / 2. The block is destroyed with its drops; the `fallOn` that broke it
does not pass the fall on, so the landing does no harm and whatever landed keeps falling.

**Rot** (`village/Rot`, run by `RuinProcessor.finalizeProcessing` on every piece but burnt houses: a house after it has
collapsed, a street or anything else on its own). A piece's share is (0.18 + 0.3 x decay) x `RuinStyle.rot` (plains 1,
taiga 1.1, snowy 0.9, savanna 0.6, desert 0.3), decay being a house's own and the village's age for the rest. Each
block's odds are the share times its wetness (1.6 open to the sky, 1.4 on the ground, the piece's lowest two courses,
2.24 both, 0.55 under a roof) plus a patch of value noise, three blocks across in layers three high, worth up to a
quarter either way, so rot comes in patches along wet timber. A door goes by its lower half, so it rots whole. Rolls are
seeded by position (`Collapse.roll`) and the patch by the piece, so every chunk a piece crosses rots it the same.
Mushrooms then come up on one in twenty rotted logs or planks still under a roof, where there is room and not in a
doorway, a red one in four. `Overgrowth` counts rotted planks as boards, so a floor open to the sky still grows moss or
podzol after it has rotted.

**Zombie villagers** (`village/RuinSpawns`). On Forge's `LevelEvent.PotentialSpawns` for monsters, when the list has a
zombie or husk entry and the position is in a ruin, each such entry is replaced by a zombie villager entry of the same
weight and group size. The natural spawner asks for the list twice (to pick a spawn, then to check it is still allowed,
by identity), so the replacement for given numbers is always the same object. In a ruin is inside the box round all the
pieces of a structure that has a piece from a template under `village/` (read through the new
`SinglePoolElementAccessor`), found with the structure manager's references for the position's chunk. The spawner
asks at every try, so a structure is judged a village or not from the first of its starts looked at, and one that is
not (a mineshaft, a stronghold) is never loaded again to ask, as vanilla loads only structures with spawns of their own;
each village's box is worked out once per start. Both are held weakly. `zombieVillagersInRuins` (server config, on)
switches it off. `VillageEvents` still cancels the zombie villagers a
village places as it generates; these are natural spawns.

**Quests.** A Ruined Village says timber rots, rotted floors give way and the old locals turn up again as zombie
villagers after dark, and Bringing People Back that a ruin has plenty after dark (`tools/gen_quests.py`, keys and titles
unchanged).

**Tests** (`src/gametest/java/com/mcremix/gametest/RottedWoodTests`, five): a plank room with a door and a stair-edged
roof, run through the processor in young and old villages, rots more in the old, more on its roof and on the ground than
in walls under the roof, less in a savanna and more in a taiga, keeps every rotted block's shape, rots a door whole, the
same every time, and grows mushrooms only on rotted wood under the roof; real plains and taiga houses rot as they
generate with nothing left hanging; rotted floors give way as above (a zombie dropped onto rotted planks falls through;
only planks, stairs and slabs give way); rotted wood leaves a stick about a third of the time and nothing else, itself
with Silk Touch (a door from either half, once), is in no item tag recipes read and crafts nothing, joins sound fences,
grows mushrooms in full light, burns as the sound wood does, composts and strips; and inside a village's pieces the
monster list has zombie villagers in place of zombies and husks, as likely, and the same entries when asked again, while
outside it and for animals the list is as it was. `RuinTests.housesFallInWithDecay` counts rotted slabs, stairs and
logs as rubble, since rubble on the ground is the likeliest wood to rot.

**Known gaps:** villages generated before 0.43.0 keep their sound wood (rot happens as a village generates), though
their zombies come as zombie villagers like any village's; wood of other mods' kinds never rots; a structure is judged a
village from the first of its starts looked at, so a mod's structure that only sometimes holds a village piece may be
judged by one without; a village placed with `/place structure` or `/place jigsaw` rots but gets no zombie villagers,
as those commands leave no structure start in the world's chunks.

## 58. Quieter rotted wood textures (0.43.1)

Taran on 0.43.0, 2026-11-27: "Could you make the textures look better? It looks messy and the black lines have too much
contrast." Only the drawing in `tools/gen_rot.py` and the 72 textures it writes (64 block, 8 item) changed: no Java,
model, loot, tag or name.

**Why 0.43.0 looked messy.** Its cracks, checks and bracket fungus were painted in one flat colour, 0.45 of the
texture's average lightness, so on every wood they were near-black lines; and each texture carried a dozen small marks
(boards checked into cubes, soft spots, pale mycelium specks, a bracket fungus, ragged oval bark patches) that read as
noise from a few blocks away.

**How 0.43.1 draws rot.** Every mark darkens the pixels under it by a share of their own lightness (`Tex.scale`) and
never paints a colour, so it keeps the wood's grain and hue: a split 0.74 (0.87 at its ends), about as dark as vanilla's
own seams between boards; a joint opened 0.88; the rim of a hole 0.82. Few marks, each where the wood's shape puts it:

- `dull` as before (0.84 of the lightness plus 0.02, half the colour, pale wood over 0.7 pressed down) with a softer
  mottle, 0.05 where it was 0.08, mostly from the larger of its two noise scales.
- Damp patches (`stain`): ellipses that fade out as (1 - d²)², up to 0.2 of the lightness darker on planks and 0.12 to
  0.14 elsewhere, going greyer and a touch green toward their middles.
- Planks: two damp patches, each on one of the texture's four darkest rows (its joints) with that joint opened over five
  pixels, and one or two splits of 3 to 5 pixels along the grain two rows below a joint.
- Stripped logs and wood: two splits of 3 to 5 pixels up the grain, still never side by side at one height (0.43.0's
  lamp post faces), and a long damp streak.
- Logs and wood: one strip of bark peeled away along the grain, 5 to 7 pixels long and 2 wide (1 at its ends), its
  sides wandering a pixel now and then; under it the stripped wood, dulled and held to at most 0.14 above the bark's
  average lightness, with its broken sides 0.88. Round patches were tried first and looked stuck on, cherry's pink
  worst.
- Log ends: the heart darkened to 0.8 at its middle, easing out over 3.5 pixels, and two checks 4 to 5.5 pixels long
  running out from it at 0.76.
- Doors and trapdoors: as 0.43.0 (a board gone, the foot rotted away, the iron rusted, a softer rust now) with a damp
  patch over the rotted foot and lighter rims; the cracks down their boards are gone, and their marks no longer wrap from
  one edge to the other (`Tex(tiles=False)`), as a door does not tile.
- Gone: the flat crack colour, mycelium, bracket fungus, checking into cubes and soft spots.

**Measured** over the 64 block textures, against vanilla's for the same woods: the darkest 2% of each texture's pixels
sat at 0.52 of its average lightness in 0.43.0 and sit at 0.72 now (vanilla 0.78); its single darkest pixel averaged
0.42 and went as low as 0.20, now 0.62 and 0.35 (vanilla 0.74 and 0.34, both lows the dark bark round a cherry log's
end); the spread of lightness, standard deviation over the mean, was 0.20 and is 0.13 (vanilla 0.12). Before and after
sheets of every wood and dev client shots from 0.43.0's camera spots are in `builds/screenshots/0.43.1`.

## 59. Logs need a flint hatchet, on top of 0.43.1 (0.43.2)

Taran answered the eight flint and bread cards of section 55 on 2026-11-27: seven as built, and the fourth the other
way, so rather than punching trees, logs need a flint hatchet. The change was made on 0.41.0's branch before it merged
(PR #15, commit 82b21a9) and merged here onto 0.43.1, so this version is 0.43.1 with it; section 55's "Logs need an
axe" says how it works. In short: bare hands, and any tool but an axe, make no headway on a log
(`#mcremix:needs_an_axe`, which holds `#minecraft:logs`), and starting on one says so on the action bar; the flint
hatchet crafts in the inventory's 2x2 grid; leaves drop a stick about one time in eight. Rotted logs (section 57) are
not in `#minecraft:logs`, so they still break by hand in a moment, and the Real Ores quest (section 56) still follows
Flint Tools. In the merge only the generated quest book index conflicted (its book hash); every generated file came out
of `gen_assets.py` and `gen_quests.py` identical to the merge. 138 quests, book `4b24d6040403c8b9`.

## 60. Coal, lapis and diamonds as real ores (0.44.0)

Taran answered the minerals card of section 56 on 2026-11-27 (16:31 UTC) the other way from Claude's pick: "coal,
lapis and diamonds too", so coal lies in flat seams, lapis in marble and diamonds in kimberlite pipes, in both mods.
The same minute the old sources card came back as Claude picked it (nothing changes). A new card asks whether deep
coal should be anthracite, a fuel that burns Searing without coking; this is built on Claude's pick, one coal
everywhere. The looks card is still open, so these are drawn as real minerals too.

**Minerals and rocks** (`ores/Mineral`, `ores/Host`, `ores/OwnRock`, `registry/ModOres`). Three minerals appended to
the enum (`COAL`, `LAPIS`, `DIAMOND`), so the old ones keep their order: coal in stone, deepslate, tuff, both
sandstones, the seven terracottas, limestone and ochrum (any pickaxe); lapis in calcite only (a flint pickaxe, four to
nine lapis as vanilla); diamonds in kimberlite only (an iron pickaxe). They drop vanilla's coal, lapis and diamond, and
their ores are `DropExperienceBlock`s with vanilla's experience (`Mineral.xpMin`/`xpMax`). Kimberlite is a new rock
(`mcremix:kimberlite`, stone's properties, a cyan-grey map colour) and a new `Host`, so `Rocks` knows it. Two new
`OwnRock`s: `MARBLE`, which makes calcite, and `KIMBERLITE`. Every own rock now takes only hard rock that is not
kimberlite, so nothing drawn after a pipe eats into it, nor calcite or smooth basalt, a geode's shell (the overworld's
only smooth basalt), so a pipe, lens or bed through a geode leaves it whole rather than its amethyst bare in the new rock
(from the review). 127 ore blocks over 32 rocks.

**Bodies** (`ores/Formation`, `ores/Body`, `ores/OreBodies`). Six formations appended at the end of the enum, so the
others keep their ordinals and every body planned before is planned the same: `COAL` (seams, solid, y 0 to 112, two
slices, by the `ore_bodies/coal` biome tag: forests, taiga, jungles, rivers, plains, swamps), `COAL_DEEP` (the Deep
Gardens, thicker), `LAPIS` (a lens of marble with lapis in specks, y -48 to 40, by `ore_bodies/lapis`: mountains,
hills, meadows, cherry groves), `LAPIS_DEEP` (the Deep Gardens), `KIMBERLITE` (pipes, y centre -40 to -10, 34 to 46
blocks either side of it) and `KIMBERLITE_DEEP` (the Blue Reaches, tops at y -100 or below, so none reaches a world
without Exploration Remix). New in `Formation.Spec`: `in(OwnRock)`, a body that is a rock of its own with its mineral
in it, whose blocks without ore are `Body.ROCK`; `below(n)`, a body set by height that stops `n` blocks under the
ground (`OreBodies.highest`: pipes 4, seams and lenses 1; the formations from 0.42.0 are 0, as before); `taper`, a
pipe's root width as a share of its top. New shape `PIPE`: an upright cone, its width growing in a straight line from
root to top, leaning up to 8 degrees along its strike and wandering 1.5 blocks as it rises, rough-edged, with blocks of
the rock it broke through left where a noise is high (about one in seven). New pattern `SCATTER`: single crystals,
`fill` of the body scaled from 0.6 at the top to 1.4 at the root (deeper is richer). `Formation.DRAW_ORDER` draws the
pipes first, then the marble lenses, then the rest: a body only takes rock its mineral occurs in, so the pipes cut every
other body, and a mineral found in calcite runs on into a marble lens.

**Vanilla's out.** `remove_replaced_ores` also takes `ore_coal_upper`, `ore_coal_lower`, `ore_lapis`,
`ore_lapis_buried`, `ore_diamond`, `ore_diamond_large` and `ore_diamond_buried` out of the overworld (1.20.1 has no
`ore_diamond_medium`), and the conversion pass turns vanilla's coal, lapis and diamond ores into the real ones: coal in
the rock round it, lapis into calcite's lapis and diamonds into kimberlite's whatever is round them (`drawnOn` falls
back to the mineral's first rock), which is what a fossil's coal and diamonds become too. Redstone and emeralds stay.

**Files** (`tools/gen_ores.py`). A coal seam's block in a rock of one texture is a `cube_column`: on its sides a layer of
dull coal fills most of its height, its top and bottom edges waving a pixel either way, one wave a block so a seam runs
on along a wall as one layer, the rock showing only as a thin parting at its top and bottom, and two faint laminae of
vitrain run through it; on its top and bottom, the bedding plane, coal in patches. (It was drawn at first as two thin
black bands a block, which in a dev client read as a stack of black lines rather than a seam.) In dark rock (mean
lightness under 100: deepslate, tuff, terracotta's darker ones) the coal is darkened to vanilla's black there, or the
seam would not show. Lapis: three patches of lazurite, mottled, two of them with a pyrite fleck. Diamonds: three small
pale octahedra lit from the top left. Kimberlite: tuff's grain recoloured dark blue-grey with four olivine grains
(spread 0.14, mean lightness 77, deepslate's 80); the three pale bits of other rock it had at first made a grid of dots
across a pipe's face in a dev client, so they went. Names: coal's are "Coal Seam"
("Sandstone Coal Seam"), so none is called "Coal Ore" beside vanilla's; "Calcite Lapis Lazuli Ore"; "Kimberlite
Diamond Ore". Tags: `forge:ores/coal`, `lapis` and `diamond`; vanilla's `minecraft:coal_ores`, `lapis_ores` and
`diamond_ores`, blocks and items (their drops are their own items, so no raw-ore recipe can catch them); lapis is
`forge:ore_rates/dense`; kimberlite is `minecraft:base_stone_overworld`, so moss, sculk and dripstone treat it as
stone. Create crushes each ore block into its mineral as before (coal, lapis and diamond as Create's own ores do), and
kimberlite into gravel and, one time in 50, a diamond.

**Quests.** Real Ores says where coal, lapis and diamonds lie (`tools/gen_quests.py`): 138 quests, book
`6af6ced8174a197f`.

**Exploration Remix 0.23.5** (its own pull request). `Rock.KIMBERLITE_DIAMOND` appended (ordinals stay), resolved by
`DeepMaterials.remix("kimberlite_diamond_ore", DEEPSLATE_DIAMOND_ORE)`, and the Deep Blue Rift's diamond specks are
that rock: Minecraft Remix's diamond in kimberlite, vanilla's deepslate diamond ore without it, in the same places as
before. Its fingerprint test is pinned again and its vein test now finds no vanilla diamond ore chosen.

**Tests** (`OreTests`, eleven now). `eachOreTakesItsTool` digs coal (flint, one coal), lapis (flint, four to nine),
diamonds (nothing with flint, a diamond with iron) and kimberlite (itself), and checks that only coal, lapis and diamond
ores give experience, and that mining one drops some. `oreBodiesStayInsideTheirPlans` lets a marble lens or a pipe have
bare rock and asks every formation for some of its mineral. New: `bodiesThatStopUnderTheGroundDo` (pipes 4 blocks
under, seams and lenses 1, some clipped, the rest drawn to their top), `pipesAreKimberliteWithMoreDiamondsDeeper` (four
pipes: kimberlite top to bottom, more than twice as wide at the top as near the root, more diamonds in the lower half,
under 5% diamonds) and `drawingAPipeTurnsRockIntoKimberlite` (a pipe drawn into a chunk far from the tests: stone
turned to kimberlite, few diamonds, glass and cave air left as they are, and calcite and smooth basalt in its way never
kimberlite). `vanillaOresTurnIntoTheRealMinerals` adds
coal in sandstone and deepslate, lapis in stone (calcite's lapis) and diamonds in deepslate and in kimberlite
(kimberlite's diamond). `theOreBodiesReplaceVanillasOresInWorldgen` now wants vanilla's coal, lapis and diamonds gone
and its redstone kept. `eachMineralGoesItsOwnWayToItsMetal` checks crushed kimberlite gives gravel and the odd diamond.
`RuinTests.housesFallInWithDecay` (0.38.0) failed once with the new tests in: wheat in `plains_small_house_8`'s planters
under its eaves "cannot stand". It stood on its farmland; `CropBlock.canSurvive` also asks for light, and the light a
test reads lags behind blocks it placed that tick (the light engine catches up in batches on its own thread), so it read
dark where the house placed before it had stood. The ruin tests' fault check now judges a crop by its soil alone, and
logs it when the light check alone would have failed; in the four runs since, the same layout, it never did, so the
wheat's soil was never the trouble.

**Known gaps:** worlds made before 0.44.0 keep their vanilla coal, lapis and diamonds where chunks were generated; a
coal seam is cut off by granite, diorite, andesite and the volcanic rocks; Exploration Remix's Deep Blue Rift keeps its
diamonds as single specks (now of kimberlite) rather than pipes.

## 61. Four looks for each ore (0.44.1)

Taran, 2026-11-27 (22:55 UTC): "Can you make a few texture variations for each ore to make them look less repetitive?"
A card asks whether the looks should differ only in where the mineral lies or in how much as well (some richer, some
poorer); this is built on Claude's pick, as much mineral in each look, moved about, which Taran chose (2026-11-28).
Only `tools/gen_ores.py` and the files it writes changed: no Java, loot, tag, name or recipe.

**Looks.** Each of the 127 ore blocks and the four rocks of the mod's own (bauxite ore, rock salt, ilmenite sand,
kimberlite) has four looks. Its blockstate lists their four models and Minecraft picks one for each block from its
position, as it does for vanilla's stone; a basalt ore lists them for each axis. The first look keeps the block's name
and its 0.44.0 texture, and the item shows it; the others are `<block>_1` to `_3`, models and textures (a face's
texture is `ore/<block>_1_side.png`).

**How the looks differ.** Each look's mineral is drawn by the same function from another seed: the same mineral in the
same habit in other places, and still the same pattern in every rock. The drawings pick how many grains and how big,
and some find no room for one, so of up to 16 seeds the first whose mineral covers within an eighth as many pixels as
the first look's is kept, else the nearest: over all 127 blocks each look's changed pixels are 0.83 to 1.18 of its
first's. The rock under the mineral is the rock as it shows round the block: stone and deepslate mirrored on the
second and fourth looks, as vanilla mirrors them on half their blocks, and Create's asurine, crimsite, ochrum and
veridium on their own four textures; the other rocks have one texture in vanilla and Create too. Bauxite, rock salt and
kimberlite are mirrored on the second and fourth looks with their grains placed from other seeds, and ilmenite sand's
streaks lie elsewhere in each look.

**Coal.** A seam's layer edges were waves one block long with a random phase, which met only their own block; each edge
is now half a wave or a whole one, nought at both sides of the block, so any look joins any other into one layer. That
redrew coal's first look too (its 14 side textures).

**Files.** 492 new textures (480 ore faces, 12 own rocks), 393 new models, 131 blockstates rewritten and 14 coal side
textures redrawn; the jar grows from 8.09 to 8.63 MB.

## 62. Create's stone crushing recipes off (0.44.2)

Taran, 2026-11-28 (01:00 UTC): "Can you remove the recipes that Create adds for its stone types, tuff, diorite,
andesite, granite, and calcite?", and a minute later: "I meant the crushing recipes that those stones are used in." A
card then asked whether Create's four ore stones (asurine, crimsite, ochrum, veridium) should stop crushing into ore
too, Claude's pick being to keep them as the ask named only five stones; Taran chose "Remove theirs too" (01:10). So
Create's crushing wheels and millstone take nothing from those nine stones, or from Create's cut, polished, brick,
layered and pillar forms of them. The stones themselves, Create's decorative blocks made from them and the stonecutter
recipes between them stay.

**What is off.** Fifteen of Create's recipes, turned off as the mod turns off others (`forge:false`, written by
`gen_recipes` in `tools/gen_assets.py`). Each `_recycling` one is its stone's other forms, by Create's tag
`#create:stone_types/<stone>`:

| Recipe | Took | Gave |
| --- | --- | --- |
| `create:crushing/tuff`, `tuff_recycling` | tuff and its forms | a quarter flint, a tenth each gold, copper, zinc and iron nuggets |
| `create:crushing/diorite`, `diorite_recycling` | diorite and its forms | a quarter quartz |
| `create:milling/andesite` | andesite | cobblestone |
| `create:milling/granite` | granite | red sand |
| `create:milling/calcite` | calcite | bone meal, three times in four |
| `create:crushing/asurine`, `asurine_recycling` | asurine and its forms | crushed raw zinc and a zinc nugget, each 30% |
| `create:crushing/crimsite`, `crimsite_recycling` | crimsite and its forms | crushed raw iron and an iron nugget, each 40% |
| `create:crushing/ochrum`, `ochrum_recycling` | ochrum and its forms | crushed raw gold and a gold nugget, each 20% |
| `create:crushing/veridium`, `veridium_recycling` | veridium and its forms | crushed raw copper and a copper nugget, each 80% |

Crushing wheels run milling recipes too, and JEI lists those under Crushing as well as Milling, which is why the three
milling ones count as crushing here. Nothing else in Create, Power Grid or this mod crushes or mills the nine; Create's
Ex Nihilo Sequentia recipes for andesite, diorite and granite load only with that mod and are left alone. The four ore
stones were the bigger leak: Create lays them down in big layered deposits, and Exploration Remix's Blue Reaches are
made of asurine, so crushing them gave zinc, iron, gold and copper without finding a real ore body (section 56).

**What stays.** Red sand still mills from terracotta and is dug in badlands, so washing it for platinum is unchanged;
quartz comes from the nether, bone meal from bones and flint from gravel. Real ore bodies still run through all nine
rocks, and their ores crush as before.

**Test.** `StoneCrushingTests.createCrushesAndMillsNoneOfTheNineStones`: the fifteen recipes are gone; no crushing or
milling recipe, from any mod, takes one of the nine or anything in Create's tag of its forms; a millstone refuses
andesite, granite, calcite, tuff and diorite and still takes wheat, cobblestone and terracotta; and gravel's crushing,
cobblestone's and terracotta's milling and the stonecutter recipes to and from Create's forms are still there.

## 63. No vanilla ores from other mods' worldgen (0.44.3)

Taran, 2026-11-28 (00:52 UTC): "Vanilla ores still generate in some places, possibly because of WWOO. Can you keep
vanilla ore from generating except for redstone and emerald?"

**Where they came from.** The biome modifier takes vanilla's own ore features out of every overworld biome (0.42.0,
0.44.0), and the ore bodies' pass turns any of those ores left in the chunk it draws into the real mineral. WWOO's
biomes place the same ores with features of their own: `wythers:ores/ore_iron_windswept` and `ore_coal_windswept`
(vanilla's iron and coal veins, a hundred of each a chunk at y 64 to 256 in the windswept hills, forest and gravelly
hills), `ore_diamond_volcanic` (deepslate diamond ore in basalt, fifty a chunk in the windswept hills), the smooth
basalt and blackstone cave disks round deep lava under flower forests, mangrove swamps, rivers and swamps
(`terrain/local/cave_disk_basalt` and `cave_disk_blackstone`, with deepslate iron, gold, redstone and diamond ore among
the basalt), gold among the volcanic forests' gilded blackstone (`terrain/extended/volcanic_extinction`,
`terrain/local/replace_volcanics_flower_forest`) and raw iron in the warm ocean's vents
(`terrain/feature/thermal_vents_iron`). The pass turned what landed in its own chunk into real minerals: the windswept
veins into hematite and coal specks high in the mountains, where the ore bodies put none (1,857 blocks in 25 chunks of
windswept hills on seed 20261127), and the cave disks' diamonds and a fossil's into kimberlite specks. What spilled into
a chunk already drawn stayed vanilla (381 blocks in those 25 chunks), and so did what came in a later step, the
volcanic gold and the vents' raw iron.

**What changed.** Nothing in the overworld's generation places those ores now (`ores/VanillaOres`).
`WorldGenRegionMixin` checks `WorldGenRegion.setBlock`, which every feature, fossil, template and structure piece sets
its blocks through while a chunk generates, and `OreFeatureMixin` the `LevelChunkSection.setBlockState` call in
`OreFeature.doPlace`, since an ore feature writes into the sections straight. Where the ore would have taken a solid
block, that block stays; where it would have filled air or water (a cave disk laid over a pool, an ore block in a mod's
building), the rock the ore is drawn on goes there (stone, deepslate for a deepslate ore, tuff for raw iron, granite
for raw copper), so the feature keeps its shape. The ores are the ones the real minerals replace
(`OreBodies.vanillaOres`): iron, copper, gold, coal, lapis and diamond ore in stone and deepslate, raw iron and raw
copper blocks, and Create's zinc. Redstone, emerald, the Nether's gold and quartz and ancient debris are placed as
before, and only the overworld is checked, so another mod's mining dimension keeps its ores. Vanilla's big copper and
iron veins are laid with the terrain, before any feature, so the pass still turns them into chalcopyrite in their
granite and magnetite in their tuff. Nothing names a WWOO feature: the mod needs no WWOO, and any other mod's ores are
stopped the same way.

**What it looks like.** In new chunks the windswept hills hold only the ore bodies, as everywhere else; WWOO's cave
disks are smooth basalt and blackstone with their redstone; the volcanic forests show gilded blackstone without gold
ore; the warm ocean's vents are dripstone; and fossils are bone without coal or diamonds. Chunks generated before
0.44.3 keep what they have.

**Known gaps.** A mod placing ore with code of its own that writes into the sections straight, not with vanilla's ore
feature, gets past this: its ore becomes the real mineral where the ore bodies' pass sees it (in its own chunk, before
the bodies are drawn) and stays vanilla elsewhere. A mod's building with one of these ores in it as decoration shows
plain rock there.

**Tests.** `OreTests.generationLeavesOutTheOresTheMineralsReplace` sets every replaced ore through a `WorldGenRegion`
(left out of stone, its rock in air), lays a disk of diamond ore over deepslate and a pool (none placed, the pool
filled with deepslate) and one of redstone ore (all 29 blocks), and checks that redstone, emerald, the Nether's ores and
real ores are still placed and that the Nether keeps every ore. `oreVeinsOfTheReplacedOresPlaceNothing` runs ore
features of iron, coal, gold and diamond ore through a block of stone (none changes) and one of redstone ore (placed).

## 64. Tin and lead (0.45.0)

Taran, 2026-11-28 (18:04 UTC): "Can you add tin and lead as their real ores and also some uses for them?" The ores
follow the realistic ores' answers (section 56: real minerals in a few big bodies, an ore block for each rock it is
found in, four looks, no hints), so they took no card. Six cards on the uses went up at 18:21; Taran has not answered
them yet, so this is built on Claude's picks and each is noted where it applies: stream tin under rivers (yes),
galena with zinc and in veins of its own, bronze tools before iron, solder in every soldered part, a lead-acid battery
that gasses acid fog when overcharged, and no lead building blocks for now.

**Minerals** (`ores/Mineral`, `ores/Host`, `registry/ModOres`). `CASSITERITE` and `GALENA` appended to the enum (the
others keep their order), both mined by a flint (stone-tier) pickaxe into one of themselves: cassiterite in stone,
deepslate, granite, tuff, diorite, andesite, asurine, gravel and sand; galena in stone, deepslate, tuff, granite,
diorite, andesite, limestone, calcite, dripstone, asurine and ochrum. Sand is a new soft `Host` (dug with a shovel, as
mud, clay, dirt and gravel are), appended after kimberlite. 20 new ore blocks, 147 in all, each with four looks
(`tools/gen_ores.py`: cassiterite as squat dark brown crystals with an adamantine glint, galena as bright lead-grey
cubes, stream tin as rounded brown pebbles in the sand or gravel). Litharge, roasted galena, is a third new item.

**Bodies** (`ores/Formation`). Six formations appended at the end of the enum, so every body planned before is planned
the same (a formation's ordinal seeds its bodies):

| Formation | Shape | Where |
| --- | --- | --- |
| `TIN_LODES` | steep veins (dip 65 to 90°) of cassiterite specks | y -48 to 48, a 208-block grid, a body in 65% of cells under the `ore_bodies/tin` biomes (hills, mountains, taiga, birch forests: granite country) and 25% elsewhere; they stop a block under the ground |
| `TIN_LODES_DEEP` | longer, richer veins, stacked three high | the Blue Reaches, y -264 to -96, through its deepslate, tuff and asurine |
| `STREAM_TIN` | a blanket of pebbles 1 to 2 blocks down | the sand and gravel under rivers (`ore_bodies/stream_tin`: `#minecraft:is_river`); planned anywhere, a body in 75% of a 64-block grid's cells as bog iron's, and drawn only in river columns, as black beach sand is drawn only on beach sand (`Spec.columns()`), since a river is too narrow to hold a body's centre; only sand and gravel take it (`Spec.soft()`, new: `Body.place` leaves hard rock be), so the rock under a river bed stays bare (the dev server first showed twice as many cassiterite blocks in that rock as in the sand) |
| `LEAD_ZINC` | strings of 3 to 5 galena pods with sphalerite through them (a third of the specks) | y -40 to 64, half of a 192-block grid's cells, through stone and the carbonate rocks, stopping a block under the ground (from the review) |
| `LEAD_ZINC_DEEP` | bigger pods, stacked | the Deep Gardens, y -470 to -300, through its limestone, ochrum and deepslate |
| `GALENA_VEINS` | steep thin veins of galena | y -56 to 40, 45% of a 208-block grid's cells, stopping a block under the ground |

Without Exploration Remix the two deep formations are under the world and draw nothing. Exploration Remix needs no
change: its layers' rock is rock these ores are found in, and the bodies are drawn by this mod's own pass.

**Smelting** (`tools/gen_ores.py`). Cassiterite fires Hot into a tin ingot (an oxide, as malachite: the fire's carbon
takes its oxygen); galena roasts Hot into litharge giving off 100 mB of sulfur dioxide, as chalcopyrite does, and
litharge fires Hot into a lead ingot. Neither is raw ore (`forge:raw_materials`), so neither melts in the crucible or
crushes into metal; Create's crushing wheels crush their ore blocks into the mineral (and three quarters of another),
as every ore. The ore blocks are `forge:ores/tin` and `forge:ores/lead`, and Create's own `crushing/tin_ore` and
`crushing/lead_ore` crushed anything in those tags into crushed raw tin and lead, which only other mods wash: both are
taken over (same ids, written by `gen_ores.py`) to crush any tin or lead ore, another mod's too, into cassiterite or
galena, and serve as this mod's crushing of its own two (from the review: turned off, another mod's tin ore would not
crush at all). Nothing makes raw tin or lead, so Create's `crushing/raw_tin` and `raw_lead` stay dead.

**Metals** (`registry/ModMetals`, `fluids/MoltenMetal`, `tools/gen_metals.py`). Tin, lead and bronze ingots, nuggets
and blocks (`forge:ingots/…`, `nuggets/…`, `storage_blocks/…`), lead sheets pressed from an ingot
(`forge:plates/lead`), solder bars (`forge:ingots/solder`) and solder wire (`forge:wires/solder`). Four molten metals
appended to `MoltenMetal` (its "new metals go at the end"): tin (Warm, 550 K), lead (Warm, 650 K), bronze (Searing,
1,400 K) and solder (Warm, 500 K), each with its fluid, bucket, rough metal and melting recipes from
`gen_assets.py`'s `MOLTEN`, `ROUGH_METAL` and `METAL_FORMS`. Solder has no nugget or block: `MoltenMetal.block()` is
null for it, `SandMoldItem.breakOut` breaks a full block mold of it out as nine bars, and JEI's casting page shows nine
bars. Their textures are drawn as every metal's, from palettes in `PALETTES` (tin a faintly warm white so it does not
read as aluminium, lead a dull blue-grey, bronze a deep orange-brown).

**Bronze** (the bronze card's pick). Three `forge:ingots/copper`, one `forge:ingots/tin` and a clay ball make a Bronze
Mix (shapeless), fired Hot (400 ticks) into four bronze ingots; a heated Mechanical Mixer makes four from the same
ingots, as it makes brass; the crucible alloys 270 mB of copper and 90 of tin into 360 of bronze at Searing. Bronze
tools (`metals/BronzeTools`): a pickaxe, axe, shovel, hoe and sword in vanilla's shapes on `forge:rods/wooden`, on a
tier registered after `FlintTools.FLINT` and before `Tiers.IRON` (mining level 1, 200 uses, speed 6, attack bonus 1.5,
enchantability 12, mended with bronze ingots), with iron's attack numbers: the sword hits 5.5 and the axe 8.5. The
tier's tag, `mcremix:needs_bronze_tool`, is empty. They melt back for half their bronze, and Better Combat gives the
sword, axe and pickaxe their kind's moves (`weapon_attributes/bronze_*.json`).

**Solder** (the solder card's pick). The crucible alloys 180 mB of tin and 90 of lead into 270 of solder at Warm, and
the Coil Winder draws a bar into four solder wire (a processing time of 160, as copper wire's). `tools/gen_powergrid.py` puts
solder wire in Power Grid's resistor (four for one wire), both relays, the voltage gauge (and so the current gauge,
converted from it), the multimeter, the diode and the static induction transistor; on the BJTs' lines a deployer
solders the die into its can between the wafer and the gold bond wire; and `gen_assets.py`'s integrated circuit takes
two at the ends of its four copper leads (`[' PGP ', 'CCWCC', 'SPGPS']`; the review caught a first pattern that put
them in place of two leads).

**The lead-acid battery** (the lead-acid card's pick; `battery/LeadAcidBatteryBlock`, `LeadAcidBatteryBlockEntity`,
`registry/ModPowerGrid`). A `BatteryBlock` of this mod's own with its own spec, as the sodium-sulfur battery is, so it
is Power Grid's Battery in every other way: multiblock, Device Connector, `BatteryItem`, Display Link, Threshold Switch
and Redstone Converter. A block holds twice `acidBatteryCapacity` (240 Wh by default) and comes empty. Its voltage is
11.9 + 0.8 (c - 0.2) / 0.8 V above a fifth of its charge c, and 10.5 + 1.4 c / 0.2 V below; its resistance is
0.06 + e^(-30 c) Ω, divided by its blocks: 0.06 full, 0.11 at a tenth, 1.06 empty. Power Grid's own spec counts a
battery's charge by the power through its voltage source, and when empty sets that voltage to 0, so an empty battery
never charges again; `electricalTick` charges an empty one from the current pushed into it at its empty voltage, and
`updateParameters` sets its resistance even when empty. It heats as Power Grid models it (`registerThermals`: 100 W,
thermal mass 4). On the line a Conductive Casing takes a lead sheet (deployed), litharge (deployed) and 250 mB of
sulfuric acid (spouted), three times round; the incomplete battery shows the casing with its plates.

**Gassing.** Each tick the battery's controller works out how much of the charge pushed into it would have gone past
full (its charge before the tick, plus what the tick put in, less its capacity) and adds it up; every 10 kJ lets 1,000 mB
of sulfur trioxide fog loose just over the middle of its top (0.35.0's cloud: 20 seconds, a block and a half round, half a
heart of damage a second to what breathes it, and a stage of rust or weathering for the iron and copper it touches).
The total and the last time it gassed are saved with it. Goggles show its charge in Wh, and "Gassing: charged past full"
in gold for five seconds after it last gassed. Its tooltip says to cut the charge once it is full.

**Looks.** The battery is Power Grid's Battery's four faces recoloured (`tools/powergrid_textures.json`): its copper
ribs lead grey and its frame hard rubber, connected as Power Grid's are (`ModSpriteShifts.LEAD_ACID_BATTERY`). The
bronze tools are drawn in `gen_metals.py` on the flint tools' handles; solder wire is a wooden reel with the wire wound
on it; the bronze mix is the cementation pack's look with copper and tin seams.

**Quests** (`tools/gen_quests.py`, 142 quests). The Hearth gains Tin and Lead (4, 1) after Hot and Bronze (5, 1)
after it; Electricity gains Solder (1, 1) after Create: Power Grid, Pouring and Tin and Lead; Sulfur and Dyes gains the
Lead-Acid Battery (2, -1), optional, after Sulfuric Acid and Tin and Lead. Real Ores names tin and lead and where stream
tin lies, and the crucible's quest their heat and the new alloys.

**Tests** (`TinLeadTests`, eight). `cassiteriteAndGalenaGoTheirOwnWaysToTinAndLead` mines cassiterite in granite with
a flint pickaxe and stream tin in gravel and sand with a flint shovel, galena in limestone and deepslate, each into one
of itself; checks the three firings, their heat and the sulfur dioxide; that neither mineral is raw ore or melts; that
Create's tin and lead ore crushing takes the forge tags and gives the minerals, with no second recipe of this mod's;
and that cassiterite ore is `forge:ores/tin`.
`tinAndLeadMeltOverACampfireAndJoinIntoSolder`: over a lit campfire a crucible melts a tin and a lead ingot into 90 mB
each but not a bronze ingot, and joins 180 tin and 90 lead into 270 solder; bronze alloys Searing.
`aBlockMoldOfSolderBreaksOutAsNineBars` (and tin's into a block). `bronzeIsFiredHotIntoToolsBetweenFlintAndIron`: the
mix, its firing, the tier order, the uses, a bronze pickaxe mining galena and not gold quartz, and each tool's recipe
and melting. `solderedPartsTakeSolderWire`: the eight recipes, the BJT lines and the Coil Winder.
It also checks that the integrated circuit keeps four copper leads.
`theLeadAcidBatteryHoldsTwicePowerGrids`: capacity, empty, voltage, resistance and the assembly line.
`chargedPastFullItGassesAcidFog`: half a lot past full lets no fog but shows as gassing, the rest lets one fog loose
over its top. `onALiveCircuitItChargesFromEmptyAndGassesOnlyPastFull`, on real circuits (a creative voltage source
wired across each battery): an empty one on 14 V charges from empty, a full one on 14 V gasses and stays full, and a
full one on 12 V gives charge back and does not. `CompanionTests.betterCombatKnowsFlintTools` also checks the bronze
sword, axe and pickaxe. `OreTests.streamTinLiesOnlyInSandAndGravel`: a stream tin body takes gravel and sand and
leaves stone, granite, deepslate, clay and water, while a tin lode takes granite;
`OreTests.bodiesThatStopUnderTheGroundDo` also checks that tin lodes, lead-zinc pods and galena veins stop a block
under the ground.

**Known gaps.** Galena carries no silver (a follow-up, if silver is wanted). Chunks generated before 0.45.0 have no
tin or lead. Another mod's own tin and lead ores still generate where that mod puts them, and machines from mods that
process `forge:ores/tin` or `forge:ores/lead` take these ores too. The battery gasses by the charge pushed into it
past full, not by its temperature or voltage.

## 65. A rocket to the moon (0.46.0)

Taran, 2026-11-28 (18:06 UTC): "Can you add a rocket that lets you fly to the moon?" The design is in the shared
design folder (`rocket-moon.md`, with `rocket-moon-build-numbers.md`), and nine cards went to Taran: what the rocket is,
its fuel, how real its sums are, who flies it, what happens when it can't make it, breathing, what else the vacuum
does, what makes the moon worth the trip, and coming home. None was answered when this was built, so it is built on
Claude's pick for each, and an answer that differs changes the build. Built on 0.45.0 (tin and lead), merged in before
its pull request was.

**The rocket** (`rocket/`, card 1: built from blocks as a Create contraption). Everything glued to a **Flight
Computer** is its rocket, found with Create's own contraption search (`RocketContraption`), so super glue, chassis,
seats and tanks work as on any contraption; the computer rides along. A rocket needs at least one **Rocket Engine**
(two blocks, a copper chamber and turbopump over a steel bell, placed and broken as one like a door, each half able
to stand alone so a rocket setting down block by block never loses one), tanks of kerosene and liquid oxygen anywhere
in it (card 2: kerosene and liquid oxygen), a seat with a player in it, and open sky over every column.

**The sums** (`RocketPlan`, card 3: real). Each engine gives 600 kN, burns 2.56 parts liquid oxygen to one of
kerosene by mass (72.6 mB of kerosene and 130.4 of liquid oxygen a second) and 2,900 m/s of exhaust speed. Blocks
weigh what `data/mcremix/rocket_mass` says, by block or tag, and anything else is guessed from its sound and shape
(`RocketMass`): steel and iron tanks 140 kg, aluminium ones 50, an engine half 500, a block of iron 7,870; fluids weigh
their density, items 10 kg and riders 100. A trip climbs straight up on full power to the edge of space (y 1,000 over
Earth, 500 over the moon), crosses out of sight, and arrives 400 blocks over the far ground falling at 40 m/s; the
crossing spends whatever the trip's delta-v (6,000 m/s out, 1,500 home) leaves after the climb and an allowance for
the landing. The Flight Computer flies the whole trip in advance with the same code the flight runs (`forecast`), so a
rocket it passes makes it. One engine lifts up to 55 t on Earth (thrust to weight 1.1); a one-engine rocket of about
2.2 t dry needs about 15 buckets of fuel to reach the moon and 26 to come back too.

**What the computer says** (card 5: it won't launch, and says why). Goggles on the computer show "Ready for the moon"
or "Ready to fly home", or "Not ready to launch:" and each reason: no engine, nobody aboard, an engine firing into
the rocket, aluminium touching an engine (it melts beside one), a block over the rocket, too heavy to lift (thrust to
weight under 1.1), not enough fuel (its delta-v against the trip's), a landing too hard to survive, or a rocket that
can't be put together. Below that: its mass full and empty, engines and thrust, thrust to weight on Earth and on the
moon, delta-v against the trip, kerosene and liquid oxygen on board and seats taken; sneaking adds the flight plan
(climb, crossing and landing times and speeds) and the blocks it is made of. Two warnings don't stop a launch: fuel of
one kind with too little of the other to burn it (1,000 mB or more left over), and, on the way out, not enough left for
the trip home. Using the computer when it isn't ready shows the first reason over the hotbar.

**Launching** (card 4: it flies itself). Using the computer from a seat in the rocket, or a redstone signal, starts a
ten second count (`FlightComputerBlockEntity`), shown on the goggles; the computer checks the rocket again twice a
second and stops at the first thing wrong, and using it again, from the seat or from beside it, holds the count (anyone
at a pad can call a hold). At three the engines
light (Blazing hot, light 13, flame and smoke), and at zero the rocket is assembled and lets go (`RocketEntity`).

**The flight.** It climbs on full power, burning from its tanks every tick; riders can't get off. Above y 350 over
Earth the sky darkens toward black and the stars come out (`HighSky`, through `ClientLevelMixin`). Near the edge of
space the screen fades to black, the rocket burns the crossing at once, out of sight, and is saved and built again over
the same x and z in the other world, 400 blocks above the highest ground under any of its columns, its riders
teleported across and seated again as Create takes trains through portals (one aboard with no seat of its own, as only
a command or another mod can put there, is set down on the ground beside it); the screen fades in after a second and a
half. The crossing burns all it needs or nothing (`burnAll`): a rocket short of it, which the Flight Computer never
passes, falls back where it came from with all it has. Riders follow the rocket in the level's own passenger tick, not
as it moves, so a rider's camera stays in its seat; moved with the rocket, it ran a tick ahead, blocks at its speed. It falls, then brakes on its engines to touch down at 1.5 m/s, lights out, and turns back into blocks, its riders
still seated as Create leaves them. A rocket that runs dry on the way up falls back and lands as well as it can.
Under a burning engine (`RocketExhaust`, eight blocks down) grass and paths scorch to dirt, plants burn away, snow and
ice melt, wood and anything else that burns catches fire (where there is air), footprints in regolith blow away and
anything standing in it burns; stone, concrete and steel take it, so a pad of them is the floor to launch from. The
rocket keeps its own chunk loaded and the world it flies in ticking, so it lands with its riders gone too.

**Liquid oxygen** (`Chemical.LIQUID_OXYGEN`, card 2). Oxygen goes through the liquefier as air and nitrogen do:
squeezed in the Pressurizer from 256 RPM into hot compressed oxygen, chilled on coolant in a steel condenser, and let
through the expansion valve, where a fifth comes out liquid (90 K, 1.141 kg a litre, a clear pale blue). It is
cryogenic, so it cracks steel, iron and PVC as liquid air does, and poured out it boils away into oxygen, freezing water
beside it but leaving fire alight. JEI has an information page for it.

**The moon** (`moon/`, the dimension `mcremix:moon`, reached only by rocket). A world of its own from y 0 to 256:
regolith a block or three deep over **anorthosite** in the bright highlands, **dark regolith** over smooth basalt in
the plains with beds of ilmenite a few blocks down, bright regolith round the plains' young craters, boulders round
crater rims, packed and blue ice under the deepest crater floors (card 8: its real rock and what's in it), and bedrock
at the bottom (`MoonTerrain`, `MoonChunkGenerator`). Craters come in three sizes from a grid each, as the ore bodies
do: a few huge basins, many middling ones with flat floors and central peaks, a great many small bowls; the plains,
younger, have fewer, and rays round their fresh ones. Two biomes, Lunar Highlands and Lunar Mare. No caves,
structures, water or life. Regolith keeps footprints pointing the way you walked (`RegolithBlock`). Anorthosite mines
into cobbled anorthosite, which fires back into it, with polished, brick, stair, slab and wall forms; both regoliths
fire into glass.

- **Sky** (`MoonSky`). Black day and night with the stars always out; the sun a hard white disc; Earth hanging still
  over the southern horizon, full at the moon's midnight and dark at its noon, lit on the side the sun is on. No
  clouds, rain or thunder (`LevelMixin`), and no colour at sunrise or sunset.
- **Gravity.** A sixth of Earth's: you fall six times slower and jump about three times as high, and a fall hurts as
  one a sixth as high (`MoonRules`); items, arrows and tridents, thrown snowballs, eggs, pearls and potions, falling
  blocks, lit TNT and experience orbs fall slower too (their mixins; thrown things where each tick reads their gravity,
since potions and bottles o' enchanting have their own).
- **No air** (card 6: Create's diving helmet and backtank). Without a helmet and a backtank with air in it you run out
  of breath as if drowning, with no bubbles, and the vacuum hurts (`death.attack.mcremix.vacuum`). The backtank's air
  shows beside the hunger bar (`MoonAirOverlay`). A spun backtank charges nothing there (`BacktankBlockEntityMixin`),
  so a Spout fills one with oxygen or air on a depot or belt (`BacktankFilling`): a bucket is a plain backtank's whole
  load, 900 seconds of breath.
- **Nothing burns** (card 7: no fire without oxygen, and water boils away). Torches, lanterns, candles and lit jack
  o'lanterns won't place, a campfire goes down unlit, flint and steel and fire charges strike nothing, fire goes out as
  it is set (`BlockStateBaseMixin`), anything burning stops, a Furnace won't light and vanilla's furnaces don't burn. A
  Steel Furnace lights on fuel and burns on the oxygen piped in, going out two seconds after it stops; TNT carries its
  own. Water poured out boils away (the dimension is ultrawarm, as the Nether is); ice stays ice.
- **Beds work**, so the moon can be your spawn; dying there sends you to it as anywhere else.
- **Not experimental** (`WorldDimensionsMixin`). Vanilla calls a world with any dimension past its own three
  experimental, and warns as it is made and the first time it is opened; the moon is left out of that count, so a world
  with it and nothing stranger gets no warning. Another mod's dimension still warns.
- **Biomes** come from the world's own terrain wherever they are looked up: the biome source learns the seed as the
  moon loads (`MoonRules.load`), not when its first chunk is made, so `/locate biome` is right from the start.

**Coming home** (card 9: the same rocket, on fuel you bring). The rocket lands as blocks, so going home is the same
again: refuel or bring enough, sit in and count down. Leaving the moon takes a quarter of the delta-v, and the rocket
comes down at the same x and z on Earth, back on its pad if nothing has been built there since.

**Ponder, JEI and quests.** A Ponder scene on the Rocket Engine and the Flight Computer ("Flying to the moon",
`RocketScenes`) builds a rocket and launches it. JEI shows the engine's Mechanical Crafting recipe (a spark plug, a
mechanical pump, copper, titanium and steel plates) and the computer's (Power Grid's CRT and integrated circuit, Bakelite
and an aluminium casing). The quest book gains a chapter, The Moon: Liquid Oxygen, Rocket Engine, Flight Computer,
Bring Air, To the Moon (done the moment you arrive), Moon Rock and The Way Home (done back on Earth); 149 quests in 16
chapters and 2 side roads, with 0.45.0's.

**Known gaps.** One stage only: nothing drops away when empty. The rocket flies straight up and down, and the crossing
is out of sight, so nothing is simulated between Earth and the moon. Nothing on the moon makes fuel (moon industry,
oxygen from regolith and water from the ice, is left for later). A rocket landing where blocks were built since it left
sets down on top of them. Its sounds are vanilla's: a beep each second of the count, a fire charge at ignition, a
blast at lift-off and the elytra's rush in flight. A mob in a seat isn't crew. Leaving the game in flight is untested.

**Review.** One round, seven findings, each fixed with a test: the crossing's burn drained both fuels in full when one
ran short (now all or nothing); the computer passed a rocket whose exhaust plays on a block of itself further down than
the block under the nozzle (it now checks the exhaust's whole reach); the moon's biome source used a seed of 0 until its
first chunk was made; thrown potions and bottles o' enchanting fell at Earth's gravity on the moon; a rider with no
seat was left behind at the edge of space; the sums climbed from the rocket's lowest block while the flight climbs from
the computer's; and anyone can hold the count, which is now what the notes say.

**Tests.** `RocketTests` (9): the sums (the rocket equation, burn rates, a forecast that lifts and lands, 60 t on one
engine grounded on Earth but not on the moon), what the computer reports (no engine, no crew, short of fuel, the dry
mass), a full rocket ready with a player aboard and warned it won't get home, a blocked and a too-heavy rocket, an
engine firing into the rocket, the countdown from a seat lighting the engines Blazing at three and lifting off at zero
with the player aboard, a whole flight to the moon with a husk seated (it lands on solid ground on the moon, unlit, with
the husk alive in its seat, having burnt what the trip takes, and nothing left in the overworld), and the engine's
halves breaking together into one drop; also the burn that is all or nothing, a leg under the nozzle two blocks down
stopping a launch, sums that climb from the computer, and a husk with no seat set down beside the rocket on the moon.
`MoonTests` (3): the moon isn't experimental, an item and a thrown potion fall at a sixth of Earth's gravity there, and
its biomes far out, looked up before any ground there is asked for, are the ground's. `QuestBookTests` also checks that
every dimension a quest sends you to exists.

## 66. Review fixes (0.46.1)

Taran's ask of 2026-11-28, "Can you go through the whole mod to look for ways to improve it? Also fix any bugs you
find." One review pass over the whole mod, on top of 0.46.0. Each bug it found is fixed with a test; the ways to improve
it went to Taran on two cards (project memory, `mod-review-cards.md`). Taran answered both on 2026-11-29: the moon's
vacuum should also stop diesel engines and copper weathering ("Yes, both", built below), and old chunks keep the ores
they were made with ("Leave old chunks as they are"; Taran's worlds so far are all test worlds).

**On the moon a diesel engine needs piped oxygen, and nothing weathers** (Taran's card). The engine
(`DieselEngineBlockEntity`) gets a second tank, for oxygen, that its inlet fills only where the level is airless; on
Earth the inlet takes no oxygen. There it burns a mB of oxygen for every `SteelFurnaceBlockEntity.FUEL_PER_OXYGEN` (2)
mB of fuel, as the Steel Furnace does: with fuel and no oxygen it won't catch however long it is cranked, and when the
oxygen runs out it stalls ("Stalled: it ran out of oxygen") and must be cranked again once there is more. The goggles
show the oxygen and how many seconds it lasts, its tooltip and Ponder scene say so, and it keeps its oxygen in NBT.
`Weathering.randomTick` returns early on the moon for every block, so neither the mod's tiered parts nor vanilla's or
Create's copper ages there, in either weathering mode; a bracket (`Brackets.weather`) doesn't either. Blaze burners keep
burning, as the card said.

**A Furnace lost its empty bucket when its tray was full** (`KilnBlockEntity.takeFuel`). A lava bucket burnt as fuel
leaves its bucket in the output tray; with the tray full, the bucket was gone. It now comes out of the firebox door.

**Tin, lead and the ores' minerals show their formulas** (`tools/gen_assets.py`). 0.45.0's tin and lead had no symbol,
though Taran's 0.26.0 rule gives one to every material of one element, and 0.42.0's native copper had none either: tin's
ingot, nugget and block and molten tin now show Sn, lead's ingot, nugget, sheet and block and molten lead Pb, and native
copper Cu. Tin is drawn grey-green and lead slate (`StructuralFormula.COLOURS`). The ores' minerals had no formula,
though card E draws one on every mineral and rutile always had its own: hematite Fe2O3, magnetite Fe3O4 (one ferrous
iron to two ferric), pyrite FeS2 (its sulfur in pairs, as disulfide), chalcopyrite CuFeS2, malachite Cu2CO3(OH)2,
sphalerite ZnS, ilmenite FeTiO3, cassiterite SnO2, galena PbS and litharge PbO, each drawn as its ions. Ore blocks,
bauxite and ilmenite sand are rock with the mineral in it, and show none.

**The argon tube's shapes** (`ArgonTubeBlock`) were kept in a plain map, filled the first time each was asked for, which
in single player the server and the client can do at once. It is now a concurrent map. No test: it is a race.

**Goggles follow the work.** A Furnace sent its state once a second only while it fired, so one lit with nothing to fire
kept showing its fuel's full time until it took the next (`KilnBlockEntity`); bench glass sent nothing while it worked
(`BenchGlassBlockEntity`), and an incomplete still nothing as its pieces went on and off (`RoundFlaskBlockEntity`). They
now send it once a second while lit or working, and the still whenever what it lacks changes. A Furnace that goes out on
the moon with fuel part-burnt keeps that fuel's heat for when it is lit again, as one put out with a shovel always did
(`goOut`).

**A wrench never turns a coil condenser to face up** (`CoilCondenserBlock.getRotatedBlockState`): facing up it serves
nothing but looks just as it does standing on a flask, so a turn that would face it up faces it down, as placing does.

**Vats.** Create takes a growing tank apart and puts it together again bigger, and that split broke the vat up, so a vat
that grew dropped its items, let out its gases and lost its other liquids, keeping only its tank's own fluid. Now only a
tank broken breaks a vat up, any of its tanks (`FluidTankBlockMixin`), and a vat whose controller joins another's tanks
as it grows hands what it held to that one (`FluidTankBlockEntityMixin`, `Vat.absorb`). A vat that gives way to heat or
cold spills its other liquids beside its tank's own instead of losing them (`Vat.drainLiquids`, `Overheating.giveWay`),
and liquid nitrogen in a layer over water now cracks a steel vat: only the tank's own fluid was looked at
(`Vat.tooCold`). A vat, a Vat Mixer and an Electrolyser on a basin keep the id of what they were working on ("Working",
"Stirring", "Splitting") and find the recipe again after a load, so a batch part-way through carries on.

**The Steel Furnace takes methanol for dimethylaniline** (`SteelFurnaceBlockEntity.takesCoFeed`). Its second feed tank
refused any fluid some recipe takes first, and methanol is formaldehyde's feed, so dimethylaniline could not be made.
While the feed tank holds something it now takes whatever that job takes second; while it is empty, a fluid some recipe
takes second and none first, as before, or one a recipe takes second whose catalyst lies in the chamber when the
catalyst of the recipe that takes it first does not (methanol with alumina there and no copper mesh).

**Brackets.** Honeycomb waxes a bracket with its part, and an axe scrapes it or takes its wax off with it
(`PartSwaps.followed`); the bracket was put back as it was, and went on weathering on a waxed part. A bracket taken off
on the server alone (ground off, burnt, melted away) came off on clients too late or never, still drawn and counted in
their goggles: a client told of a part with no bracket now takes it off (`BracketedBlockEntityBehaviourMixin`). A
titanium bracket wrenched off as it flares leaves nothing to burn, and no powder (`FrictionHeatBehaviour`,
`TitaniumBurning`).

**Fittings outlive their machine.** Bits or a blade fitted to a drill or saw that melts (aluminium) or burns (titanium)
drop as items with the frame's metal (`Fittings.dropFitted`, from `AluminiumMelting`, `FrictionHeat.melt` and
`TitaniumBurning`); they went with it. An expansion valve melts into the rough aluminium of its tank and two sheets
(`AluminiumMelting.metalIn`). A saw keeps its blade through a save: Create's `write` returns early for a save and for a
sync with no cutting sound, so the mixin's tail never ran for a save (`SawBlockEntityMixin`, at every return now). The
same kept the golden saw's sparks from showing: clients were never told a stone skated on it, and Create's `tick`
returns early while one does (at every return too).

**Fans, pipes and pumps.** A fan blowing to the edge of the loaded world loaded the chunk past it to see what it cooled;
it now stops there (`AirCurrentMixin`). A PVC pipe on a contraption turns its cut joints with it (`PvcPipeBlockEntity`
is a `TransformableBlockEntity`), and an electric pump, Power Grid's and this mod's, reaches twice its own range through
PVC, as Create's pump does (`ElectricPumpBlockEntityMixin`, counted in half-blocks as `PumpBlockEntityMixin` counts).

**Spills.** A gas cloud saves where it has already acted, so one loaded again with its chunk acts on each block once, as
before (`GasCloud.putPlaces`: ethylene's ripened crops, hydrogen chloride's and sulfur trioxide's eaten blocks). Molten
metal over a lone block of water sets on it, and crude oil on lava or beside molten metal goes up: Forge asks a fluid
about its sides and the block above, never the one below (`ModFluids.registerInteractions`, `CrudeOilBlock.meetsLava`).
Warm and cold water boil off on the moon and in the Nether as plain water does (`AmbientLiquidBlock`; set to air, since
removing a liquid's block only puts the liquid back).

**Water, wax and bottles.** Urea grows seagrass and coral under water as bone meal does, by hand on the floor of a pool
or from a dispenser facing the water (`UreaItem`). A dispenser's empty bucket dipped in the sea comes up with salt
water, and where it snows with cold water, as a player's does: vanilla's dispensers fire no `FillBucketEvent`
(`WildWater.setup`). Mechanical Crafters kneading flour and a water bottle give the bottle back with the dough, as a
crafting table does: Create's crafter gives back only what an item leaves of itself
(`MechanicalCrafterBlockEntityMixin`, `KeepBottleRecipe.givesBack`). Paraffin wax waxes Create's copper shingles and
tiles, as honeycomb does (24 recipes, `tools/gen_oil.py`). Wax Off counts any axe in `minecraft:axes`, so the bronze axe
as well as the flint hatchet (`tools/gen_early.py`).

**A hot sodium-sulfur battery drained to empty charges again** (`SodiumSulfurBatteryBlockEntity.electricalTick`). Power
Grid counts charge by the battery's voltage and takes it away at empty, so current pushed in never charged it; it now
charges from empty, as the lead-acid battery does.

**Crucibles.** A comparator by any block of a big crucible reads it, not only one by the block that holds it (the
crucible tells its other blocks' comparators). A bucket of molten metal a crucible has no room for stays full: passed
on, it emptied itself on top. A big crucible printed from a schematic goes down as plain crucibles that join again as
the last lands (`CrucibleBlock.filterStates`); each printed block was a big crucible of its own that never tipped.

**A Pressurizer printed from a schematic still pulls a vacuum** (`PressurizerBlockEntity.writeSafe`). A schematic keeps
only what a block writes safely, so the copy read as one saved before 0.37.0, lost the way it was turned and squeezed
whichever way its shaft turned.

**The rocket.** Engines lit by the countdown go out when the count stops, whether its Flight Computer is broken or an
engine cut off stops it (`FlightComputerBlockEntity` remembers what it lit); one stayed lit for good, free Blazing heat.
A rider set down beside an arriving rocket finds the ground in a chunk nothing has loaded yet (`RocketEntity.groundAt`
loads it): its height read as the bottom of the world. On clients a stopped roar is let go as the next one starts, and
every one as the world unloads (they were never let go); a roar carries 64 blocks, and on the pad it grows as the
engines spool up, from a third at ignition to full at lift-off (it stayed as loud as it started; `RocketClient`). JEI's
Furnace heat page notes that the rocket engine heats from below only while it burns, from three seconds before lift-off
(`KilnHeatCategory`).

**Nothing set down burning stays lit on the moon** (`MoonRules.placed`, from `BlockStateBaseMixin`). Fire itself always
went out there, but only a torch, lantern or campfire placed by hand, or a campfire or candle lit by hand, was stopped:
a campfire or candle that a dispenser's flint and steel or a burning arrow lit, and anything burning that a rocket
landed or a schematic printed, kept burning. Whatever is set down burning there now goes out or drops at the end of the
tick: campfires, soul campfires and candles go out, and torches, lanterns and jack o'lanterns drop (redstone torches
stay).

**Villages.** With breeding off, a fed villager was still "ready to breed" and took a spare bed for a child that never
came, holding it for good; it is now never ready (`VillagerMixin`, `Villager.canBreed`). A ruined house's bed with one
half still resting on its floor stays; both halves were lost, as if they had nowhere to land (`Collapse.drop`).

**Distillation columns keep their cuts as they shrink** (`Column.settle`). A column broken in the middle, widened, or
whose wide controller is broken re-forms smaller, and the sections above where it ends now pour their cuts, reflux and
trace into the column that takes those blocks; they were lost.

**Ponder text.** Titanium heats three times as much as aluminium, as `FrictionHeat` has it; chain drives come in
aluminium and titanium too; the rocket's liquid oxygen goes in copper, brass or aluminium (not glass), and aluminium
melts beside a burning engine.

**Read and left as they were.** The lead-acid battery, a basin's settling (`BasinSettling`), the Pressurizer's and Coil
Winder's inserting (each checks what fits before it inserts), the flint tools and the logs that need a hatchet, the
shaft supports, the config and JEI's plugin (`RemixJeiPlugin`; of JEI's pages only the Furnace heat page changed,
above). The "invalid dist" line in a GameTest log comes from a test calling the goggles on the server, not from the mod.

**Known gaps.** A dispenser on one of Create's contraptions still comes up with plain water. Honeycomb on a part already
waxed can't wax a bracket fitted to it after. A Flight Computer saved mid-count forgets the count and which engines it
lit: its rocket's engines burn on until a player comes near and it looks the rocket over, and one cut off from the
rocket first, or all of them if the computer is broken first, stay lit. So does an engine cut off from a rocket that
still lifts off without it. Merging two full vats can lose the leftover liquids when the layers run out. A casing in
hand clicked on a deployer's filter slot swaps its casing rather than setting the filter. A part a contraption sets down
as it is taken apart comes down unheld, as one machinery places does (Create's `read` returns early for moved blocks).
On a contraption turning about a level axis a PVC pipe's cuts stay as they were, as its block state's arms do. The gold
saw's sparks, the rockets' roars and JEI's rocket engine note are on clients only and untested, and rocket-landing
flames are tested by setting the blocks down, not by a flight.

**Tests.** 570 in the plain set, 45 of them new:
- `KilnTests`: `aFullTrayDoesNotLoseTheEmptyBucket` (a lava bucket burnt with nine full stacks in the tray lies by the
  door, the tray as it was), `theEmptyBucketGoesInTheTray` and `aLitFurnaceTellsPlayersHowMuchFuelIsLeft`.
- `FormulaTests.compoundsShowTheirFormulas` checks tin, lead, their melts' buckets, native copper and the ten minerals.
- `MoonTests`: `aDieselEngineOnTheMoonBurnsOnPipedOxygen` (on Earth the engine refuses oxygen and runs on air; on the
  moon it won't catch on diesel alone, catches on 100 mB of oxygen, burns 200 mB of diesel on it and stalls, and stays
  stalled under the crank), `nothingWeathersOnTheMoon` (copper, exposed copper, Create's copper shingles and a fluid
  pipe stay as they are through 300 random ticks, while copper on Earth weathers),
  `aFurnaceGoingOutOnTheMoonKeepsItsFuelsHeat`, `warmAndColdWaterBoilOffOnTheMoon` and
  `nothingSetDownBurningOnTheMoonStaysLit` (a campfire a dispenser lights, a lit candle, a soul campfire, a torch and a
  jack o'lantern).
- `GlassLabTests`: `anIncompleteStillTellsPlayersWhatItLacksNow`, `aWrenchNeverTurnsACondenserToFaceUp`,
  `labGlassTellsPlayersHowFarOnItIs`.
- `VatTests`: `aVatThatGivesWaySpillsAllItHeld`, `aLayerOfLiquidNitrogenCracksASteelVat`,
  `aVatKeepsWhatItHoldsAsItGrows`, `aSmallVatJoinedIntoAWiderOneKeepsWhatItHolds`, `aVatMixerGoesOnStirringAfterALoad`,
  `aVatGoesOnWithItsBatchAfterALoad`; `ElectrolysisTests.anElectrolyserKeepsItsBatchThroughALoad`;
  `DyesSulfurTests.theSteelFurnaceTakesMethanolForDimethylaniline`.
- `FrictionPointTests`: `honeycombAndAnAxeWorkOnABracketWithItsPart`, `aBracketThatComesOffComesOffOnClientsToo`;
  `TitaniumTests.aTitaniumBracketWrenchedOffAsItFlaresLeavesNothingToBurn`.
- `DrillTests.fittingsOutliveADrillOrSawThatMeltsOrBurns` (an aluminium drill melted, an aluminium saw by searing heat,
  a titanium drill burnt: none left, and their diamond and gold fittings lie there); `LiquidAirTests`:
  `anExpansionValveMeltsIntoRoughAluminium`, `ureaGrowsSeagrassAsBoneMealDoes`;
  `SawTests.aSawKeepsItsBladeThroughASave`.
- `FrictionHeatTests.aFanBlowingToTheEdgeOfTheWorldLoadsNothingPastIt`; `PvcPipeTests`:
  `cutJointsTurnWithAPipeOnAContraption`, `electricPumpsReachTwiceAsFarThroughPvc`.
- `PlasticsTests`' ethylene and hydrogen chloride tests reload their clouds part-way (`PlasticsTests.reload`);
  `CrudeOilTests`: `crudeOilOnLavaOrBesideMoltenMetalGoesUp`; `CrucibleTests`: `metalOverALoneBlockOfWaterSetsOnIt`,
  `comparatorsReadABigCrucibleFromAnyOfItsBlocks`, `aBucketACrucibleHasNoRoomForStaysFull`,
  `aBigCruciblePrintedFromASchematicJoinsAgain`.
- `SeaWaterTests.aDispenserDipsItsBucketInTheSeaForSaltWater`; `BreadTests.mechanicalCraftersGiveTheBottleBackToo`;
  `TinLeadTests.theBronzeAxeScrapesWaxOffForWaxOff` (a fake player earns no advancements, so it asks Wax Off's criterion
  itself); `SodiumSulfurBatteryTests.aDrainedHotBatteryChargesAgain`.
- `VacuumSealingTests.aPressurizerPrintedFromASchematicStillPullsAVacuum`; `RocketTests`:
  `theEnginesGoOutWithTheComputerBrokenInTheCount`, `anEngineCutOffInTheCountGoesOut`,
  `theGroundBesideAnArrivingRocketIsFoundUnloaded`.
- `VillageTests.aFedVillagerIsNeverReadyToBreed`; `RuinTests.aBedWithAHalfStillOnItsFloorStays` (eight young houses with
  five beds each on the edge of a loft, their heads out over the room: none broken, and a third or more kept);
  `ColumnTests.cutsStayWithTheBlocksAColumnShrinksFrom` (a column broken in the middle, one widened at the bottom, a
  wide one whose controller is broken).

Changed: `MoonTests.thingsFallSlowlyOnTheMoon` now sets everything falling once the moon's chunk ticks (in a full run
that could take long enough for the item on Earth to land first); `SawTests.goldenSawSkatesStoneAndStripsLogs` checks
that clients are told the stone skates, and `sawsOnAPistonCutWhatTheyArePushedInto` that each saw keeps its blade
through the contraption; `CrudeOilTests.paraffinWaxAndPetroleumCokeStandInForHoneycombAndCoke` waxes Create's copper
shingles and tiles at every stage with paraffin and honeycomb.

## 67. A rocket of stacked sections (0.47.0)

Taran's answers, 2026-11-29: card 1, "Sections stacked as a multiblock" (11:07 UTC, against Claude's pick of a glued
contraption); on the cards that followed, three wide with a cabin inside the nose and a cargo section holding a double
chest (the picks), and separate kerosene and liquid oxygen tank sections (not the pick); and "Can you make the rocket
look cool when assembled in a way that fits Create's aesthetic?" (11:11 UTC). Pictures of the look went to Taran at
12:40 UTC (`design/rocket-0.47.0-looks/` in the shared folder). This replaces 0.46.0's glued rocket and its Flight
Computer; the sums, the flight and the moon stay, and cards 2 to 9 stand. Built on 0.46.1.

**The sections** (`rocket/`: `RocketSection`, `RocketSectionBlock`, `RocketSectionItem`). Six blocks, each a section
three blocks across that its item places whole: set on top of another section it sits square on it, so a rocket
stacks straight wherever on its top it is clicked; anywhere else its middle goes where it was put; and with anything in
the way it isn't placed and says what is ("No room for it: x y z is in the way"). Each block has a `part` property
(`x + 3z + 9y` from the section's lowest north-west corner). Only the core, the middle of the bottom layer (the middle
of the nose's second), draws the section, ticks and holds what it holds; every other part passes on what is asked of
it (`RocketPartBlockEntity`), so a pipe or a funnel on any part reaches the core. Breaking any part breaks the whole
section, which drops once: from its core for a player with an iron pickaxe or better (nothing by hand), or from the
part broken when anything else breaks it, as a drill or an explosion does (every part's loot is the section's item, and
the parts that go with it drop nothing). A wrench picks up the whole section from any part. The sections let light
through, never smother anyone inside and can't be pushed.

- **Launch Pad** (one block tall): a steel deck over fuel lines (`LaunchPadBlockEntity`). Pipes into any side of any part
  fill the rocket standing on it, kerosene into its kerosene tanks and liquid oxygen into its oxygen tanks, the lowest
  of each first, and a bucket used on it pours into them the same way; it holds nothing itself and gives nothing back,
  and there is no line through its top. A redstone signal coming on into any part starts the count.
- **Rocket Engine** (two tall, 1.2 t): one big engine in a body standing on four fins, which are its legs, so it lands
  where there is no pad. 1,500 kN of thrust (0.46.0's engines gave 600 kN each), burning 182 mB of kerosene and 326 of
  liquid oxygen a second. Lit, every part is Blazing hot and its bell glows (light 15).
- **Rocket Kerosene Tank** and **Rocket Oxygen Tank** (two tall, 350 kg empty, 12,000 mB each; `RocketTankBlockEntity`):
  one fuel each, taken at any part, from a pipe or a bucket.
- **Rocket Cargo Hold** (two tall, 500 kg; `RocketCargoBlockEntity`): a double chest's 54 slots, opened from any part
  and reached by funnels and chutes from any side. What it holds weighs 10 kg an item, flies with it, and spills where
  it stood if it is broken.
- **Rocket Nose** (five tall, 1 t; `RocketNoseBlockEntity`, `RocketSeat`): a cabin with three seats side by side under a
  copper cone, its hatch facing the way it was placed. It does 0.46.0's Flight Computer's work.

**The stack** (`RocketStack`, `RocketSurvey`). A rocket is the sections stacked square on one another, found from any
part: bottom up, the engine, its tanks in any order, any holds and the nose, standing on a pad on Earth (on the moon
there is none to build, and none is needed). Goggles on any part show the rocket's sums from its nose, or, on a stack
with no nose yet, what that section holds. The nose sizes up its rocket every two seconds while anyone is within 32
blocks of it. What stops a launch: no engine at the bottom, no nose on top, a section out of place (the first one out
of order, named, with where it is; one missing has its own reason, so a nose straight on an engine is short of tanks,
not out of place), no kerosene or no oxygen tank, no pad under it on Earth, nobody aboard (a player has to sit in the
nose), something overhead, too heavy to lift, short of fuel for the trip, or a landing too hard. Two warnings don't
stop it: 1,000 mB or more of one fuel left unburnt for want of the other, and, going out, too little left to come home.
0.46.0's "an engine firing into the rocket" and "aluminium beside an engine" are gone: the engine is always at the
bottom, over the pad, and the sections aren't Create parts that melt.

**The sums** (`RocketPlan`). Sections weigh what they are made of, empty: the engine 1,200 kg, a tank 350, a hold 500
and the nose 1,000; fuel weighs its density (0.800 and 1.141 kg a litre), an item in a hold 10 kg and a rider 100.
0.46.0's block-by-block weights (`RocketMass` and `data/mcremix/rocket_mass`) are gone. A tank holds 12,000 mB, about
what one three blocks across and two tall really would, so the trip is scaled down again to let a rocket of five tanks
go there and back: 4,500 m/s to the moon (0.46.0: 6,000) and 1,200 home (1,500). The engine burns 2.56 parts of oxygen
to one of kerosene by mass, 1.8 to one by volume, so about two oxygen tanks burn with each kerosene tank (Taran's card).
The default rocket in the Ponder scene and the tests, an engine, two kerosene tanks, three of oxygen, a hold and the
nose (64.7 t full with one aboard), reaches the moon with about 6,000 mB of kerosene and 3,800 of oxygen left, which
takes it home; it carries about 3,900 mB of kerosene it can't burn. One engine lifts up to 139 t off Earth.

**Launching.** Using any part of the rocket from outside takes you aboard, to the first free seat (or "Every seat is
taken"), unless it is a bucket or another fluid container used on a tank or the pad, which pours in or fills up there;
from a seat, using it starts the ten second count; during the count anyone using any part of it, the pad included,
holds it. A redstone signal into the pad starts the count too, if someone sits in the nose. The nose checks the rocket
again twice a second and stops at the first thing wrong, lights the engine at three, and at zero lifts the whole stack
but its pad as one contraption (`RocketContraption`), its crew taken from their seats in the nose to the same seats
aloft. An engine lit by a count that stops goes out, the nose broken or the engine cut off from it.

**The flight** (`RocketEntity`) flies as 0.46.0's did, but for its fuel: what the tanks hold goes up as two sums,
kerosene and oxygen, burnt as it flies, and what is left is put back in the tanks as it lands, the lowest of each kept
fullest. It comes down standing on its fins, whole, its hold's goods with it and its crew seated again in the nose,
since Create seats nobody outside its own seats when a contraption comes apart. Riders sit 5/16 of a block lower than
Create seats them, on the ground and in flight, so their eyes are under the cabin's ceiling.

**The look** (`tools/gen_rocket_looks.py`, Taran's ask). Octagonal bodies 46 px across, each drawn by its core, with a
riveted brass band at its foot: copper kerosene tanks, aluminium oxygen tanks, a navy cargo hold, and a dark iron engine
bay over a stepped steel bell that glows when lit. Four swept copper fins edged in brass stand round the engine, each
drawn by the middle part of its side (one model turned four ways). A copper fuel line clamped in brass runs up the
north-east flat of the engine and the tanks. The nose is a cabin with portholes and a brass-wheeled hatch under a cone
of copper shingles in 4 px steps with a brass tip; part 31 draws the cone's top, since a model reaches only a block
past the one it is drawn for. The pad is a riveted steel deck. Each item is its section scaled to fit, and each part's
shape is its share of the octagon, the fins' feet, the bell or the cone's steps.

**Recipes**, all on Mechanical Crafters: the pad from steel plates, fluid pipes and andesite casing; the engine from a
spark plug, two mechanical pumps and copper, titanium and steel plates; the kerosene tank from brass and copper plates
round a fluid tank; the oxygen tank from brass and aluminium plates round an aluminium fluid tank; the hold from steel
and brass plates round two chests; the nose from Power Grid's CRT and integrated circuit, two glass panes, three
Create seats and brass and copper plates.

**Ponder and quests.** The Ponder scene, "Flying to the moon" (`RocketScenes`, on every section), stacks a rocket on its
pad section by section, pipes in its fuel, reads its goggles, boards it and launches it. The Moon chapter gains Fuel
Tanks and Launch Pad, and the Flight Computer's quest is now the Rocket Nose's: Liquid Oxygen, Rocket Engine, Fuel
Tanks, Rocket Nose, Launch Pad, Bring Air, To the Moon, Moon Rock and The Way Home, 151 quests in all (book
`23b1b1aecee28fe8`).

**Old worlds.** A 0.46.0 rocket's Rocket Engines and Flight Computer load as nothing. Every world so far is a test world
(Taran, 2026-11-28), so nothing carries them over.

**Known gaps.** One engine and one stage: a second engine anywhere in the stack is out of place. The rocket flies
straight up and down, and nothing between Earth and the moon is simulated. A rocket landing where something was built
since it left sets down on top of it. Nothing on the moon makes fuel.

**Review.** One round over the new code, three finds, each fixed with a test. The hold's chest screen took nothing:
Forge's `RecipeWrapper`, which it was shown through, has a stack limit of 0, so a slot took no item and a shift-click
into it went round for ever, and it marked nothing changed; the hold now shows its items with a limit of 64 and marks
itself changed when one is taken. A bucket, or any fluid container, used on a tank or the pad boarded the rocket; now
it pours in or fills up there, and boards no one. And the room check for placing a section tested every block it
fills with the shape of its first part; it tests each part's own now, so only a mob inside the section's shape keeps
it out. In a dev client the Ponder scene played through, but the rocket's top and the notes on the nose sat off the top
of the screen, so it is drawn smaller and lower (`scaleSceneView(0.35f)`, `setSceneOffsetY(-4)`).

**Tests** (`RocketTests`, 18, replacing 0.46.0's 12): the sums both ways, the forecast and the lift limits; a rocket
found from a pad part, a tank's corner and the nose's tip, sized up the same as its forecast; what stops it, with the
section out of place named; too heavy and blocked; sections placed whole and square, kept out by a block in the way
or a mob in their shape and not by one in the air beside the cone; any part broken dropping the section once, by
pickaxe, by anything else and not by hand, a hold spilling; the hold's chest screen; the pad filling the lowest tank
of each fuel first, refusing water and giving nothing back; a bucket pouring in at a tank or the pad; fuel carried up
and burnt all or nothing; the count from a seat, a fourth player told every seat is taken, a hold, the engine lit at
three and the stack lifted off its pad with its pilot aboard; redstone into the pad, held by a click on the pad; the
engine put out by the nose broken or the engine cut off in the count; a whole flight to the moon, landing at y 86, 24 s
after lift-off, with 6,058 mB of kerosene and 3,796 of liquid oxygen left in its tanks, the lowest kept fullest, its
husk crew seated, its diamonds in the hold and a stowaway with no seat set down beside it; a rocket on the moon needing no pad; and
the ground beside an arriving rocket found unloaded.

## 68. A titanium rocket, painted as Create paints (0.47.1)

Taran, 2026-11-29 14:13 UTC, after 0.47.0: "Can you make it use titanium? Get rid of the copper and give it textures
that match Create's quality." Pictures went to Taran at 14:50 UTC (`design/rocket-0.47.1-looks/` in the shared folder).
Built on 0.47.0; nothing but the look, three recipes and some text changes.

**Titanium for copper.** Wherever the rocket was copper it is titanium: the kerosene tanks, the cabin and its hatch, the
cone, the fins and the fuel line. The oxygen tanks stay aluminium, which keeps the two kinds of tank apart at a glance,
and the bands, the fuel line's clamps and the tip stay brass. The fins' edges are lit titanium now, since brass along
their stepped edges read as a saw. The recipes follow: the engine, the kerosene tank and the nose take titanium plates
where they took copper (the engine took two titanium plates already). The Ponder scene and the quests say titanium (book
`f98073172b93468d`, still 151 quests).

**Painted as Create paints** (`tools/gen_rocket_looks.py`). 0.47.0's textures were smooth noise in each metal's colours;
Create's are a few shades of each metal, picked pixel by pixel. Every rocket texture is painted that way now, with no
noise:
- each flat of a body is shaded as Create shades a face of its fluid tank (`STAVE`): a shade down at its edges and light
  across its middle, a stave or two a shade less, so the octagon reads as a barrel's staves;
- the kerosene tank is three titanium plates welded at two seams, each a dark groove over a lit row as the fluid
  tank's bands are, with a rivet by each end;
- the oxygen tank is polished aluminium with a bright streak and a ragged edge of frost at its foot, and no seams (as
  Taran asked of aluminium in 0.36.3: "shiny, not bricks");
- the hold is the item vault's navy with its iron bolts, its door framed in the vault's iron with a brass handle;
- the engine bay is Create's industrial iron with three louvres and a rivet in each corner;
- the bands are brass, lit along the top and in shadow along the foot, riveted every five pixels;
- the cone is rings of titanium, each lit along its top, in place of staggered shingles, which read as bricks;
- the portholes are dark glass with a glint in a raised brass rim; 0.47.0's were open, and the red seat behind one
  showed as a red square. Seen from inside, the glass's face is turned away and not drawn, so the crew still see out.
  The hatch is a door with a brass wheel and no porthole;
- the bell's rings are lit along their tops and tinted by heat toward the throat: straw, bronze, purple, then blue;
- the pad's plates are framed as Create frames its andesite casing and bolted at their corners, round an iron grate,
  with a brass-rimmed fuel inlet in each side;
- the seats are Create's own red seats (`create:block/seat/top_red` and `side_red`), backed on both sides.

Titanium is the mod's warm grey in eight shades, about as far apart as the eight of Create's copper fluid tank, and
darker than the aluminium. Measured over what is drawn, the titanium's spread (standard deviation over mean lightness)
is 0.145 and its darkest 2% sit at 0.72 of its mean, against 0.161 and 0.74 for Create's fluid tank; the hold's spread
is 0.20 (the vault's 0.35), the engine bay's 0.21 (industrial iron's 0.25) and the pad's 0.20 (andesite casing's 0.29).

**Slanted faces shaded by hand.** A face of an element turned 45 degrees lies halfway between two of the directions
Minecraft shades by (0.8 for north and south, 0.6 for east and west), and `FaceBakery.calculateFacing` picks one by
rounding, so in 0.47.0 one ring of the cone came out darker than the others. Such elements now have `shade: false`
and a Forge face colour of `FFB3B3B3` (0.7), the same on every one. Item models take it off again (`untinted`), since an
item in a slot is lit by its faces' own directions.

**Tests.** No test changed for the look: 576 of 576 plain, 583 of 583 with companions and 576 of 576 with FTB Quests.
One run with companions failed `aFurnaceGoingOutOnTheMoonKeepsItsFuelsHeat` (0.46.1), which checked a furnace on the
moon after a fixed 10 ticks while the moon chunk it had just forced was not ticking yet; it now waits for the furnace to
go out (`succeedWhen`, up to 100 ticks), as the moon's water test does.

## 69. Sand molds as blocks (0.47.2)

Taran, 2026-11-29 15:43 UTC: "Can you make the sand block mold and the sand ingot mold 3d blocks instead of items?"
Built on 0.47.1. The two molds are blocks now, with their items the blocks' own; everything a mold did as an item it
still does.

**The blocks** (`SandMoldBlock`, `SandMoldBlockEntity`). A mold is rammed sand with its pattern's hollow sunk in the
top and a runner cut through its front wall from the edge to the hollow, as a foundry's molds have, for the crucible's
stream to fall in. The ingot mold is 12 by 16 pixels and 6 high, its hollow 6 by 9 and 3 deep; the block mold is a full
block 14 high, its hollow 10 by 10 and 10 deep. Their shapes are the sand alone, hollow and runner cut out, and a wrench
turns them. They are mined with a shovel and come away whole with the metal in them (the loot table copies `Metal`,
`Amount` and `Cooling` from the block entity), so an empty one still stacks with new ones. Set down, a mold holding
metal keeps it, setting or not.

**Under the stream.** The stream leaves the lip just in front of the crucible, so it lands at the edge of the block in
front. A mold set there, or below it as far as a stream falls (`CrucibleBlockEntity.MAX_FALL`), turns its runner to
the crucible, whichever way its setter faced; with no crucible about, its runner faces where the setter looked. The
stream falls onto the runner's floor rather than the mold's top (onto its rim if it was wrenched round), and the mold
takes the metal through its top as a tank would: one metal, until full, and nothing from its sides. Full, it steams for two seconds as the metal sets, then
the sand falls away with a hiss and leaves the casting and the sand it was rammed from (an ingot and one sand, or a
block and four) lying where it stood. On a depot or belt, in the hand and as a dropped item it works as before.

**What is drawn.** `SandMoldRenderer` draws the metal, molten and glowing, up the hollow as it fills; while metal is
coming in (for half a second after the last of it) a skin of it runs along the runner, and once the hollow is full to
the runner's floor the runner fills too. As an item the mold is its block, at half a block on a depot or belt (Create
draws items there at half their fixed size); a filled one shows a glowing face of metal in its hollow and runner, in the
metal's colour, as the flat item's metal did.

**Textures** (`tools/gen_molds.py`, called by `gen_assets.py` after the rocket). Vanilla's sand, packed: each pixel's
lightness drawn toward the mean (to 0.75 of its distance from it, or 0.45 inside), then darkened to 0.92 of itself (0.84
inside, where the pattern pressed the sand and the light reaches less). Darkened as it is, sand goes olive, so its yellow
is let down a little and it is warmed toward brown, as damp sand is. The four item textures of the flat molds are gone.

**Elsewhere.** JEI's casting page draws the mold set down under a tipped crucible, full, with the stream falling into
its runner. The crucible's Ponder scene (still listed under both molds), the molds' tooltips, JEI's how-to and the
casting quest say a mold can be set down (book `32d74132a62ef4f6`, still 151 quests). The molds now sit after the
crucible in the creative tab. Their names and tooltips moved to `block.mcremix.*` keys, as a block's item has them.

**Tests** (`SandMoldTests`, 2 new). A mold set down in front of a crucible by a player looking across it turns its
runner to the crucible; tipped, the crucible pours 90 mB of copper into the runner, the mold fills and sets, and an
ingot and a sand are left where it stood. A block mold takes 405 mB of tin from above, refuses water, lead and anything
from its side, keeps the tin through a reload and being mined, and set down again by a player looking south (no crucible
about) faces south; topped up, it sets and leaves a block of tin and four sand. The crucible's and tin's tests now take
the molds from `ModBlocks`. With two tests more, every test's place moved, and in the run with companions
`nothingSetDownBurningOnTheMoonStaysLit` (0.46.1) failed: its jack o'lantern, set down near the edge of the moon chunk
the test had loaded, looked about it for a golem's iron into the next chunk, not loaded yet, and vanilla's check threw
(`CarvedPumpkinBlock`'s pattern takes a block in an unloaded chunk as null). The moon tests now load the chunks round
their own at once (`MoonTests.above`). 578 of 578 plain, 585 of 585 with companions and 578 of 578 with FTB Quests.

## 70. The off-roader (0.48.0)

Taran, 2026-11-29 14:07 UTC: "Can you add cars with realistic physics? They should look like Jeeps and have big wheels
and high suspension." Six cards went to Taran with it (fuel, how it's built, its tier, its tyres, seats and storage,
crashes); none is answered yet, so this is built on Claude's pick for each (`offroader-cards.md` in project memory).
Built on 0.47.0, with 0.47.1 and 0.47.2 merged in.

**The car** (`car/OffRoader`, an entity). An open-topped, lifted four-by-four of our own, with no maker's grille, name
or badge: a boxy steel tub with flared arches, a raked windscreen, a roll cage, round headlamps and a spare on the
tailgate, on 0.9 m wheels with solid axles and coil springs. `tools/gen_car_model.py` draws it as one entity model and
texture of named parts, which `OffRoaderRenderer` draws as the car stands: the body turned by its quaternion, each axle
tilted to its two wheels, springs and dampers stretched between frame and axle, driveshafts following the axles, the
front wheels steered and every wheel rolled. The body takes any dye (`OffRoaderPaint`), primer grey bare. Its bounding
box is the body's turned box; it is pickable but not collidable, so players stand on blocks, not on it.

**Built where it stands** (card 2). `ChassisItem` sets a bare chassis down on the clicked ground facing where the
player looks, only where the whole car fits (else it says why on the action bar). Each click fits a part where it lands:
a wheel at the nearest empty hub, the engine (only while no body covers it), the body, and Create's seats, in their own
colours, at the nearest empty seat. A wrench takes off the part nearest the click of those nothing covers (seats first,
the body only once the seats are off, spilling the boot; the engine only with the body off) and gives it back;
sneaking, it picks up a bare chassis. The car never drops as an item and never breaks; a creative player's blow takes it
away, spilling its boot. Diesel or kerosene goes in by the bucket or anything holding it (`FluidUtil`), up to 2,000 mB.

**Physics** (`car/physics`, with no Minecraft classes in it, so a bench of its own ran it off the game while it was
tuned). A rigid body of 1,850 kg with real inertia, stepped ten times a tick. Each wheel hangs on a spring (30 and 26
kN/m), a damper with a knee, a progressive rubber bump stop, a hard stop past that and an anti-roll bar, with 0.30 m of
travel. A ground probe under each wheel finds the block tops it rolls over, rising onto a step at a tyre's pace, so it
climbs a block a wheel at a time. The tyres have slip and cornering stiffness, a tread that deflects and relaxes as it
rolls, and slide past their peak to 85% grip. A 460 Nm turbo diesel drives through a torque converter, five gears that
change themselves by speed and throttle, a 4.1 final drive and limited-slip four-wheel drive, with traction control and
anti-lock brakes; drag holds it to 105 km/h. What it rolls on has its own grip, rolling resistance and sink, from stone
and planks to dirt, sand, mud, snow and three kinds of ice (`CarSurfaces`); water drags it and floods its intake, and the
moon's gravity is its own. The body's boxes collide with blocks and with
other cars as boxes, with split impulses so it is pushed out of what it hits without being thrown. Set down partly in
the ground (by `/summon`, say), a wheel squashed past its hard stop pushes the body up only by its position, never its
speed, so it climbs out without being launched or turned. With nobody at the wheel it is parked, in gear with its
brakes on, and goes to sleep once still.

**Driving and the network** (`CarNetwork`, `client/car/CarClient`). The driver's own game steps the physics each tick
from their keys, so the car answers at once, and sends the server where it went (`DriveState`): its pose and velocity,
its wheels, engine and gear, the fuel it burnt and the hardest jolt it felt. The server takes its word within reason: no
further than the car could have got since (4 m a tick on average, at most 64 m after a lag), no faster than 50 m/s or
20 rad/s, burning at least what the engine idles on, and jolted no harder than its velocity really changed. Asked for
more, or moved by the server itself (a `/tp`), it sends the driver's game a `Correction` to drive on from, and counts
them in the car's synced data; a state sent before the driver's game was put right carries the old count and is
dropped. Everyone else sees the car the server has, eased between updates. With no driver, or none heard from for half a
second, the server runs the physics; a parked car asleep looks at the blocks round it every half second and wakes when
they change, so it falls when dug out from under.

**Riding.** The front left seat drives: a player getting in takes the wheel if it's free, and a mob takes a back seat
first. Riders face forward, look round to 120° either side, and lean with the car; the driver's view rolls with it, and a
dial over the hotbar shows speed, gear and fuel. Sneaking and clicking opens the 18-slot boot, or the inventory key
from a seat. Getting out puts a rider beside their seat, else on the other side, else off the front or back. A rider
forced in with no seat of its own (by `/ride`) is put out again.

**Crashes** (card 6). A jolt over 8 m/s in a tick hurts everyone aboard 1.2 for each m/s past it
(`mcremix:car_crash`); a mob the car drives into at over 3.5 m/s is hurt 1.5 for each m/s past that and thrown
(`mcremix:run_over`, credited to the driver), and slows the car by what it weighs.

**Sounds** (`tools/gen_car_sounds.py`). Low and high engine loops, crossfaded and pitched by the engine's speed, and a
starter's turn as it fires; made by the script as OGG files.

**Rubber** (card 4). A **Tree Tap** (a copper plate and an iron nugget make two) goes on the side of a jungle log, its
spout away from the trunk. While its trunk is living, logs up to leaves that grew there rather than ones placed, it
drips **latex** at 1 mB a second into whatever holds fluid under it. Latex mixed with vinegar (250 and 25 mB) sets
into **Raw Rubber**; four, mixed heated with sulfur, cure into four **Rubber**; six, compacted heated round two steel
nuggets, make a **Tyre**. The parts are made on Mechanical Crafters: a wheel is a tyre in four steel plates; the chassis
steel ingots round two shafts and a gearbox; the engine a diesel engine, a steel flywheel and a lead-acid battery in
copper and steel plates; the body steel ingots and plates, a glass pane and two redstone lamps. Latex, raw rubber,
rubber and tyres show polyisoprene's formula.

**Ponder, quests and text.** Two scenes (`CarScenes`): building an Off-Roader, listed under its four parts (the chassis
set down, wheels, engine, body and seats clicked on, fuel poured in, a short drive, paint and the wrench), and tapping
jungle trees, under the tap, latex and raw rubber (the tap on a trunk, the basin filling, and why a placed tree gives
nothing). A side chapter of the quest book, Off-Road, holds seven quests: the tap, rubber, wheels, the chassis, the
engine, the body, and the Off-Roader milestone, which asks for 100 m driven, counted by a new stat
(`mcremix:offroader_one_cm`, "Distance by Off-Roader" in the statistics screen) as vanilla counts a boat's (book
`d6129cc80f4655a2`, 158 quests). Tooltips for each part, the tap and the rubber, and JEI's how-to for latex.

**Review** (one round, medium). It found the server not following a driven car at all (the server reset its physics to
where the entity stood before taking the driver's word, so it never moved), the server trusting the driver's game with
speed, fuel and jolts, no way to put a driver's game right, a parked car hanging in the air when its ground was dug out,
a creative blow losing the boot, and stale wheel state when the server took over. All fixed as above. In a dev client
afterwards a `/tp` of a driven car was pulled straight back by the driver's game, which the correction count fixed.

**Tests** (`CarTests`, 16). A chassis goes down only where the car fits; parts go on in their order and where clicked,
and a wrench takes them all off and picks up the chassis; diesel goes in by the bucket and water doesn't, and sneaking
opens the boot; driven by the server it goes straight, burns fuel and brakes to a stop; it runs down a pig in its way;
set down 0.7 m into the floor it climbs out without being thrown or turned; the server follows where its driver's game
takes it (and counts the driver's distance), but not 100 m in a tick; a crash claimed at a steady speed hurts nobody, and
a real stop from 10 m/s does; a parked car falls when its ground is dug out; a creative blow leaves the boot's things;
a rider forced in with no seat gets out; a tap on a living jungle tree drips latex into a basin, gets nothing from placed
logs and leaves, and goes only on a jungle trunk's side; and the recipes load. The quest book test now checks every stat
a quest counts is one the game keeps. 594 of 594 plain, 601 of 601 with companions and 594 of 594 with FTB Quests.

Known gaps: cars bump each other as boxes, and a parked car isn't pushed by one driving into it; there's no horn,
lights switch or radio; a car the driver's game stops talking about for half a second is taken over by the server from
where it last was; the server checks only how far and fast the driver's game says the car went, not what it went
through, so a modified game could still drive it through a wall or burn no more than idling.

## 71. The Arc Furnace as a multiblock (0.49.0)

Taran, 2026-11-29 15:45 UTC: "Can you make the arc furnace a cool, industrial-looking multiblock?" Six cards went to
Taran with it (how it's built, its size, its electrodes, how it gives up what it makes, its cooling, its look); none is
answered yet, so this is built on Claude's pick for each (`arc-furnace-multiblock-cards.md` in project memory). Begun on
0.47.1 and rebased onto 0.48.0. What it melts (sponge, quartz briquettes and the rest of `ArcFurnaceRecipe`), its
circuit and argon's half again are as they were.

**The blocks** (`ArcFurnaceLayout`, `ArcFurnaceBlock`, `ArcFurnacePartBlock`). The furnace is three blocks across,
three deep and four tall, drawn facing north with its spout to the north: a steel deck with two rails, the vessel in a
cradle on rockers on the rails, a gantry of Create's girders on four corner posts with a crossbeam behind the vessel,
three copper arms reaching forward from the bus bars in the crossbeam to the clamps the electrodes hang in, and the
transformer where the crossbeam meets the east beam, with the furnace's two terminals on top. Its blocks are its parts,
numbered `x + 3z + 9y` from the lowest north-west corner as drawn facing north; faced another way the whole turns about
its middle column. Part 35, the transformer's block, is the core: still `mcremix:arc_furnace`, the Power Grid device,
holding everything the furnace holds. The other 35 are `mcremix:arc_furnace_part` (`part`, `facing`, `lit`, `patina`),
each with its share of the furnace's shape, and a `ArcFurnacePartBlockEntity` that passes on to the core whatever is
asked of it: item and fluid capabilities, goggles, clicks, and the temperature a Heat Sink or Water Cooler bolted to it
reads (`HeatSinkBlockEntity.deviceAt`). Pipes reach its fluids from the sides only. All 36 let light through, never
smother, can't be pushed by pistons, need a pickaxe, and light up while the arc burns.

**Placing and breaking** (`ArcFurnaceItem`, `ArcFurnaceParts`). The item sets the whole furnace down, its middle column
where it is put and its spout towards whoever places it, if every block it fills is free; if one isn't, it names it on
the action bar and nothing is used up. Taking any block away takes the rest quietly, so whatever broke it drops the
furnace once: a player's pickaxe on any block breaks the core, which drops it; a drill or an explosion drops it from
the block it hit; a sneaking wrench on any block picks it up whole into the hand, as if from the core. What it held
(electrodes, charge and what it made) spills. A Create contraption that takes one block takes them all, each holding
on to the rest (`BlockMovementChecks`). It is made on Mechanical Crafters: two of Create's girders over a row of girder,
Bakelite, transformer core, Bakelite and girder, then steel, copper plate, red mud bricks, copper plate and steel, on a
row of five steel plates, where until now it was crafted from copper and steel.

**The arc and the electrodes.** Its circuit is as before, a quarter of an ohm switched across the transformer's two
terminals, closed only while all three clamps hold an electrode and there is something to melt with room for what it
makes, and open while it pours. The three electrodes burn away alike by the energy through them, 240 kJ each, so it
burns as much carbon an ingot as the one-block furnace's two of 160 kJ. Funnels, chutes and arms put electrodes into an
empty clamp, the west one first, and what it melts into the vessel (16 at most); hoppers, funnels and arms take out only
what it has made; an empty hand takes out what it made, then what is left to melt, then an electrode.

**Pouring.** It holds 16 made. Once it has made 16, or has nothing left to melt, and something with slots stands under
its spout (the block in front of its middle, on the ground: a depot, a belt, a chest), it pours, in 90 ticks: the
electrodes rise 30 pixels out of the roof, the vessel tips forward 12° on its rockers, what it made runs out of the
spout and lands 38 ticks in, with a hiss and smoke, and it tips back and lowers its electrodes. What doesn't fit stays,
and with nothing under the spout it keeps it all. A pour carries on through a reload. Clients count a pour along from
when the server says it starts.

**The water jacket.** The vessel sheds 150 W by itself and overheats at Power Grid's 175 °C as before; water, cold water
or coolant piped into any side now cools it as one Water Cooler does (`CoolantTanks`, about 2.5 kW on water), turning
it warm for pipes to draw off, and a bucket fills or empties it. Once its warm side is full it cools no more. Argon goes
in the same way, into its own tank of 1,000 mB.

**What is drawn.** The deck, gantry, arms and bus bars are block models, drawn by the middle block of the bottom layer
and of the third (each model reaches a block either side of the block that draws it), and the transformer by the core.
`ArcFurnaceRenderer` draws what moves: the vessel and spout as partial models in their weathering stage, tipping as it
pours; the glow of the arc in the slag door and round the electrode ports; each electrode as long as it has left (from
72 pixels up, new, to 58, spent), lifted for a pour; and the stream of molten metal from the spout onto a depot.
`ArcFurnaceEffects` adds Power Grid's arc crackle and the transformer's hum, sparks and smoke at the roof while the arc
burns, and sparks and smoke where a pour lands. The item is the whole furnace at half size. Catnip caches a partial's
buffer by its model alone, with the light the state it was first built from gives off baked in, so the partials are
built from the core's state unlit: built first from a lit furnace, the vessel glowed in the dark for good.

**Textures** (`tools/gen_arc_furnace.py`, called last by `gen_assets.py`, which also writes the furnace's models,
blockstates, loot, recipe and Ponder schematic). Painted as Create paints its own, as the rocket's are, from a few shades
of each metal picked by hand: Create's industrial iron for the deck, a darker blue-grey steel for the vessel's bands and
the transformer, the mod's copper at each weathering stage for the panels, roof, bus bars, arms and clamps, pale
refractory for the lining and the roof's strip, and graphite, a mid grey, for the electrodes. The girders are Create's
own. The clamps are plain water-cooled copper lit along the top with the seam between their halves; at first they had
bolts, which in the game read as faces. The one-block furnace's 18 textures are gone.

**Weathering.** The copper weathers for looks only, as since 0.23.0, but as one: only the core takes random ticks and
every block takes its patina, so the whole weathers as fast as one block, and honeycomb or an axe on any block waxes or
scrapes them all.

**Elsewhere.** JEI's Arc Furnace tab draws the furnace as its item. The Ponder scene is rebuilt on the multiblock: set
down whole, three electrodes fitted, the transformer wired across a source, the red warning about running dry, water
piped into the jacket, sponge loaded and melting, a pour onto a depot, and an electrode burnt out. The Arc Furnace and
Titanium quests say what changed (book `0efcd89665f8cb01`, still 158 quests).

**Review** (one round). It found the item setting a furnace down without counting as placing a block for advancements,
fixed; and the two gaps below, left as known. In a dev client the clamps' bolts and the vessel glowing in the dark were
found and fixed as above.

**Tests** (`ArcFurnaceTests`, 7 new, in place of the two in `TitaniumChainTests`). Its item sets it down whole facing
whoever sets it down (tried north and east), and a block in the way keeps it out and is named; any block broken breaks it
all and it drops once, from the core for a pickaxe, from the block for a drill or an explosion, into the hand for a
wrench and not at all by hand, spilling what it held; funnels, hoppers, pipes, a hand, goggles, a Heat Sink and a Water
Cooler reach it from any of its blocks (pipes from the sides only); wired across 16 V with water in its jacket it melts
sponge lit white, held well under overheating, its water coming back warm and its electrodes wearing alike, and pours
the ingot onto a depot, while 8 V is too weak and a dry jacket heats far faster; a full furnace waits for something under
its spout and pours into a chest set there; it stops when an electrode burns out until a new one goes in; and it
weathers as one, waxed and scraped from any block. The argon test (`LiquidAirTests`) builds the multiblock, and the
weathering test in `PatinaTests` no longer takes the furnace. 599 of 599 plain, 606 of 606 with companions and 599 of
599 with FTB Quests.

Known gaps: a schematic mirrored left to right puts the furnace's blocks back wrongly (turned, it is right); new
electrodes reach half a block above the furnace's top, and over two blocks above it while it pours, where nothing
collides with them and they are drawn through any block in the way.

## 72. Pipe streams (0.50.0)

Taran, 2026-11-29 18:16 UTC: "Can you make fluid flowing out of an open pipe splash dramatically in an arc or a fountain
and place the fluid source block where the stream lands? If it lands in water then have it change the water color to the
fluid's color." Three cards went to Taran with it (how far a stream is thrown, how the colour behaves in water, what it
does to mobs in it); none is answered yet, so this is built on Claude's pick for each (`pipe-spray-cards.md` in project
memory). Glass pipes are being taken out in another thread, so nothing here is made for them.

**The stream** (`PipeStreams`, `OpenEndStream`, `OpenEndedPipeMixin`, `OpenEndFluidHandlerMixin`). Create's open pipe
end keeps a 1,000 mB tank and lets a bucket out into the block in front each time it fills. A liquid with a block now
leaves as a stream instead, when the block in front could be filled (air, grass, running fluid; a waterloggable block
stays Create's): the end's `provideFluidToSpace` is answered by `OpenEndStream.provide`, which lands the bucket where
the stream does. How hard it is thrown is how hard Create's network pushes it: the amount it offers the end each tick,
read from the network's asking pass, since right after each bucket the end takes a single mB, and a potion only ever
one. The flow sets the height a fountain would reach, 8 blocks at 128 mB a tick (`HEIGHT_PER_FLOW`), up to 32, and the
speed is what reaching that height takes at real gravity, 9.81 m/s² at 20 ticks a second. The path is followed in
quarter-block steps from just outside the middle of the end (for PVC, the middle of its end against its face) with
`Level.clip`, colliders and any fluid, until it meets something or flies 240 ticks; out of loaded ground it backs up.
Sideways and down it is one path; up it is eight, round the compass from north, falling back 1 block from the pipe for a
low fountain and up to 3 for the highest, and each bucket goes the next way round. The paths are kept 10 ticks, and
worked out again after each landing. The end works its paths out at the rate it last told the players near, so the
stream they see lands where its fluid does; it tells them at once when the flow starts or stops, and when it changes by
more than a twelfth at most every half second, in the pipe's own sync (`McRemixStream` in the open end's NBT).

**Landing** (`PipeStreams.land`). Into a liquid of its own, it fills the pool: a breadth-first look through the pool's
sources, down before sideways, puts a source in the first running fluid or open edge it finds, so holes fill first and
the pool grows outward, a small pool with no room rises (into the layer above, if it has risen already), and past 64
sources (a lake or the sea) it is taken in. Onto a block it runs down from the face it hit to rest on what is under it
(on top, if it grazed a corner), washing away grass and the like, which drop. Into another liquid, Create's
`PipeCollisionEvent.Spill` decides what it makes, as Create's spills do: lava into water makes stone, into running water
cobblestone, and into Create's honey or chocolate limestone or scoria. With nothing made it lies on top. Into water:
molten metal (`MoltenMetal`) sinks to the bottom and sets as rough metal; liquid air and nitrogen freeze the block they
land in to ice; anything else colours the water. Water boils away in the Nether and Create's
`pipesPlaceFluidSourceBlocks` off lets nothing be placed, as with Create's own ends. A simulated landing is checked at
most every 10 ticks; with nowhere to go the end backs up.

**Coloured water** (`WaterTints`, `TintNetwork`, `StreamEvents`). Kept for each dimension with the world
(`mcremix_water_tints`): for each block of coloured water, up to two liquids and how many buckets of each. A bucket
landing adds itself to the block it lands in, and every half second each block still changing passes 12% of the
difference to each watery neighbour, of each liquid, every pair worked out once from how things stood, so nothing is
made or lost; plain water next to coloured is looked at and taken in. A closed pond ends up evenly coloured and stays
so; in a lake or the sea it thins until under a thousandth of a bucket, and is gone. A block settles once it changes by
less than a ten-thousandth, until something near changes or the next look over everything every 30 s, which also drops
the colour of blocks no longer water. At most 16,384 blocks are kept for each dimension. Players are told a chunk at a
time, all its coloured water at once, when they start to see it and each second something they would see changed:
strength as `1 - e^(-18.7 x)` for x buckets (a bucket in 27 blocks shows half), to a 64th, and the second liquid's share
to a 32nd.

**Drawn** (`client.fluids`). `PipeConnectionStreamMixin` keeps Create's drops at the end and its splash on the rim away
from an end throwing a stream, and has `PipeStreamsClient` draw it instead: along each path, in the liquid's own flowing
texture running down it as fast as it goes, as wide as the pipe's bore (3 px each side, 2 for brass, 1.25 for PVC,
thinner at low flow, a fountain's eight half as wide), thinning to 0.6 as it falls faster, a lighter glossy core down
the middle on its near side, and spreading where it lands. Drops break off its far two thirds, more the harder it is
thrown, and where it lands it throws drops of itself back, white water into a liquid, sparks from lava, and is heard.
`TintedWater` wraps Forge's client extension for water (`FluidTypeAccessor` sets it): water the server says is coloured
is drawn in that colour, mixed into the biome's water colour by its strength, and the fog under it follows. The colour
is worked out on the client (`FluidColours`): the average of the liquid's still texture as tinted, brightened by as much
as water's own grey texture darkens what it is drawn in. Ponder scenes and schematics are left alone. `pipeStreams` and
`waterTints` in the server config's `fluids` section turn each off.

**In a dev client** the first fountain looked like four wire loops and the jets faint; it was given eight ways, a
thicker, more opaque stream with the glossy core, and the drops and splashes. A fountain also flickered to a dribble:
the end measured what went in each tick, and in the tick after each bucket Create pours a single mB, which the end told
the players as the flow. It now reads the push from Create's asking pass.

**Review** (one round). It found a fountain shoving a mob standing over it once for each of its eight ways, enough to
lift it, fixed to once; a stream grazing a corner finding the block beside the face it hit filled and backing up, fixed
to land on top; and colour shared into a block of water gone that step, from a neighbour worked out first, and kept
there, fixed by dropping what is no longer water before any is shared. The test written for the fountain's flicker found
a stream stalling once its pond had filled a layer: a bucket landing in the full first layer, with the pond already
risen over that spot, found no room and the pipe backed up for half a second at a time. It goes into the layer above
now, and an end with nowhere to land looks again every 4 ticks rather than 10.

**Tests** (`PipeStreamTests`, 12 new). At 64 RPM a stream from 2.5 blocks up lands 4.5 blocks out and at 128 RPM 6.3,
with nothing poured just in front of the end; at 128 RPM it is thrown at 64 mB a tick through every bucket for 240
ticks; a fountain falls back north, east, south and west of its pipe with nothing on top; a bucket landing in a full
first layer under a risen pond goes into the layer above, one grazing a corner lands on top of what it hit, and a lake
takes in what lands in it while the pipe keeps pouring; honey colours a pond, two buckets of it spread through twelve
blocks or more and no honey set down; lava makes stone in water; molten zinc sinks and sets on the bottom; a burning pig
in a stream is put out and shoved, and a pig over a fountain is shoved up once, not lifted; colour spreads up and out
through a closed pond, water gone loses its colour, 300 steps keep it all within 0.005 bucket and even within 10%, none
gets into glass or air, and it is kept with the world. 611 of 611 plain, 618 of 618 with companions and 611 of 611 with
FTB Quests.

Known gaps: a stream passes through mobs and players, which it shoves but doesn't stop; colour in water that goes is
dropped within half a minute rather than at once; past 16,384 coloured blocks in a dimension, colour spreading into more
water is lost; three liquids in one block keep the two strongest; shaders and Embeddium may draw water their own way and
not show its colour; Ponder scenes draw Create's own drops, not the stream.

## 73. A bigger, brighter off-roader (0.50.1)

Taran, 2026-11-29 18:19 UTC: "Can you make it look more fun, make the wheels bigger, and make the front pixel art?"; and
at 18:34: "The wheels should be big enough that it doesn't look jaring for cars to roll up blocky hills." Pictures of
the new look went to Taran first (`design/offroader-v2/`), with a card on how wide the car should be on wheels that big
(pick: three blocks, to stay up on slopes); this is built on the pick while it waits. Built on 0.49.0, with 0.50.0
(pipe streams) merged in.

**Wheels two blocks tall, set wide.** The tyres are 2 m across on cream steel rims (0.9 m before), so a block-high step
comes up to the axle, and a tyre rolling up a staircase looks like a tyre rolling over a kerb: the ground probe's ramp
lifts a front tyre with its tread 0.76 m short of a step, where the old tyre floated up 1.18 m short of it over nothing.
On the old 1.56 m track tyres that tall would roll it over on a gentle slope, so they stand 2.34 m apart and the car is
three blocks wide (2.94 m over the tyres, 3.12 m over the flares), 4.56 m long and 2.83 m tall. Its centre of mass
stands 1.40 m over the ground (`CarSpec.restHeight`, which its bounding box, mob strikes, the Ponder scene and the tests
now read).

**The physics for the bigger car** (`CarSpec`). 2,400 kg with inertia to match; springs of 39 and 34 kN/m over 0.40 m of
travel, with dampers and stops scaled to the weight; 40 kg·m² a wheel; 620 Nm from the engine through a 9.1 final drive,
which turns tyres twice as tall at the same road speeds; a stronger limited slip and brakes; and the tyres' forces
raised to 0.50 m, so it leans in a corner as much as before on its taller stance. 0 to 60 km/h in 4.7 s, 100 to 0 in 48
m.

**Climbing blocky hills.** In the dev client the new car bucked up a short steep bit the old one had climbed and flipped
over backwards, and the bench found why: a wheel that left the ground with its suspension bottomed kept pushing the body
up on its stop (`CarSim.suspension` reset the push only for a wheel on the ground), so the front, in the air, went on
lifting. That was in 0.48.0 too, and flipped the old car on 5 of 40 random blocky hills from a standstill. With it
fixed, four more changes make a tall car climb well: traction control lifts off while the nose rears up with the front
wheels off the ground, as a driver would; at a crawl (under 3 m/s) it no longer eases the throttle for a spinning wheel
(the drive still goes to the wheels that grip), since easing off stalled every climb; a tyre on a block's edge or a
staircase grips 1.3 times as well as on the block's top (`edgeGrip`: its lugs bite the edges); and the hard stop past
full travel soaks up the speed of a hit rather than kicking it back (the tall sidewall), so bottoming at speed lifts the
car instead of throwing it. On 40 random hills of one-block steps, one to four blocks long, the new car tops 38 from a
standstill and goes over on none (the old car 21 and 5); from 15 m back, 38 and 2 (old 22 and 9); from 40 m back, at
about 45 km/h, 37 and 3 (old 34 and 2). It climbs a hill one up per two along for 20 blocks, and holds parked on one.

**The pixel-art front.** `tools/gen_car_model.py` draws pictures in relief: a picture is rows of characters, each a
pixel of a kind (paint, chrome, lamp, grille slot), drawn one texel to a sixteenth of a block and standing out from its
surface by its kind's depth, with its sides drawn where it stands proud of its neighbours. The face is 24 by 10 pixels:
two round lamps in chrome rings standing out half a pixel, a slotted grille between them and amber indicators under
them. The bumper is a picture too, with a winch, its rope and hook in the middle and tow hooks at its ends; and a bar of
four lamps sits on the windscreen.

**Brighter.** The paints are as bright as a toy truck's, and a bare car comes in sunny yellow rather than primer grey
(`OffRoaderPaint`; since 0.52.0 each look comes in its own colour, section 77); lamps when off are pale rather than
grey; the fenders are painted shelves over the tyres with a thin rubber edge, sweeping down at their ends (taken off in
0.51.1, section 75); and the spare is gone from the tailgate. The wheel's tooltip says how big it is.

**Tests.** `itClimbsABlockyHillWithoutRearingOver` drives a car from a standstill up a hill of one block per two along,
a steep block of one along and a top three blocks up: it must get to the top, never pitch past 65° and stand level there
(0.48.0's car, its stop pushing on a wheel in the air, went over). `partsGoOnInTheirOrder` clicks each wheel on where
`CarSpec` hangs it. The climbing test and `itRunsDownAMobInItsWay` now put the handbrake on once they pass, so a car
driven at full throttle doesn't drive on into the tests round it. On the code with 0.50.0 merged in, 612 of 612 plain,
619 of 619 with companions and 612 of 612 with FTB Quests (before the merge, 600, 607 and 600, the plain run before that
change). In the dev client the car climbed the hill the new car had flipped on, from a standstill, and came down its far
side at 41 km/h; filmed side on, by running that GameTest on the dev server (game tests switched on for the dev server
alone, and off again before committing), it rolls up a hill of one block per two along in about two seconds, its tyres
riding the blocks' edges, and it holds parked nose down on one (`builds/screenshots/0.50.1/`). Its Ponder scene still
fits its plate.

**Known gaps.** On the steepest short climbs, three blocks up in three along, it rears to about 50° and spins its wheels
for a few seconds before it gets over. Driven at a steep hill of blocks at 40 km/h or more it can be thrown over the top
(3 of 40 test hills; the old car 2). It can't climb a long run of blocks one up per one along, only a few with a run-up.
How wide it should be on these wheels is still on Taran's card.

## 74. Ponder scenes as builds, no glass pipes, clearer lab glass (0.51.0)

Taran, 2026-11-29 18:28 UTC: "Can you make ponder scenes aestheticly pleasing builds? Use materials other than copper
for pipes when it makes sense. Also get rid of glass pipes and make glassware more transparent." An early look (the
Furnace, the lab still and the steel column) went to Taran at 19:14 UTC with a card recommending to keep going in that
style; it is not answered yet, and the rest follows it. Begun on 0.49.0 and merged with 0.50.0 and 0.50.1. What each scene shows
and says is as it was, and every scene keeps its text keys.

**Floors** (`plate(blocks, size, style)` and `FLOORS` in `tools/gen_assets.py`). Every schematic lays its floor at y 0
in one of six styles: `hearth`, mud bricks edged with packed mud, for the Furnace, bellows, bloom, cementation, boiler,
basin, crucible, coal tar and spark plug scenes; `lab`, dark oak planks edged with stripped dark oak on end, for the
still and the bench; `plant`, light grey concrete edged with polished andesite, for the Steel Furnace, the column, crude
oil, liquid air, the acid and dye works, Power Grid's devices, the arc furnace, catwalks, argon tubes, the coil winder,
the Pressurizer, vats, electrolysis, the heat sink, water cooling and the rocket; `create`, Create's own white concrete
and snow checker, for the kinetics, machine, drill, saw, steam engine, Bakelite, friction heat and titanium scenes, which
stay plain demonstrations as Create's are; `field`, grass edged with coarse dirt, for knapping, the tree tap and the
off-roader; and `cave`, deepslate edged with cobbled deepslate, for the oil pocket.

**Props** (`prop()`, `woodpile()`, `lamp_post()`, `plant()`). The few blocks that dress a scene stand along its two back
edges (high x is the left back as Ponder looks, high z the right back) or in a side corner, never in front of the build
or where the text points: woodpiles, a barrel of charcoal with a lantern, a water cauldron by the bloom, bookcases with a
lantern and a brewing stand in the lab, a lamp post (a creosote post with a lantern) on each plant floor, drums of coal
tar and wood spirit by the column, ferns, grass and a dandelion in the field. A generator sets each with `prop()`, and
`save_structure` lists those that made it into the schematic in `assets/mcremix/ponder/props.json`, keyed by the
schematic's name. `Scenery.showPlate(scene, util, schematic)` takes the place of `scene.showBasePlate()` in all 59
scenes: it shows the plate, then that schematic's props settling onto it, before anything else. Ponder shows only what a
scene shows, so without the list a prop would never appear; with it, a generator can move a prop without touching Java.

**Supports.** Parts that stood on nothing stand on something now: mud brick piers under the boiler scene's tanks and the
basin scene's drive, a block of mud bricks under the crucible's motor, andesite casings under the heat sink's devices,
and a pillar of three under the Bakelite press's motor.

**Pipes and pumps by what they carry.** Steel pipes, pumps and drums (`steel_tank()`) in the column, the oil and gas
works, the Steel Furnace's fuel line and the arc furnace's water; aluminium for liquid air in the liquefier and the air
column, the rocket's oxygen, and the water cooler's loop with its two pumps; PVC lying on the floor for the column's cold
water. Create's copper stays only in the early Furnace scenes (the coal tar pump, the boiler), in the vats, which are
Create's tanks, and as the copper engine's boiler. In the cold lines scene the line that takes liquid air is aluminium
now, from an aluminium tank, beside the steel one that cracks; its text names copper, brass and aluminium.

**Glass pipes removed** (Taran reverses the call of 2026-10-20). `FluidPartMaterial.GLASS` and its `SHATTERS` failure,
`PipeMetal.GLASS`, `hasPumpAndTank()`, the block, item, block entity type and `GlassPipeRenderer`, its blockstate, item
model, two textures, loot table and recipe, its line in `fluid_ceiling/hot`, its quest task and its lang are gone.
Worlds lose any they had. The glass column, still head, coil condenser, cow receiver, hot tube and separating funnel
each took a glass pipe in their recipes and take a colourless glass pane (`forge:glass_panes/colorless`) in its place;
a pane either side of glass makes nothing now. Create's own windowed copper pipe is untouched and still weathers.

**Clearer lab glass** (`lab_glass_texture`, `lab_models`). The body's alpha is 18 of 255 where it was 44, so it lets
through about 93% of the light where it let through 83%; the rim 104 (was 150), the edge shading 62 (105), the streak of
reflection 50 (92), and the coil's 150 and 92 (175 and 120). `drop_hidden_faces()` drops each face of a box that lies
wholly inside another box of the same piece, or inside the stand's iron, so looking through a piece shows its outer wall
once; the round flask and separating funnel are built of stacked boxes rather than overlapping ones for it. The coil and
the thermometer inside the glass keep their faces.

**Checked in game.** A dev client opened every scene and sought to its last keyframe (`ponder <item>` over RCON, a click
at the end of the progress bar); each was screenshotted and looked at, and the Bakelite press, the cold lines and the
plant's pumps were changed after. Pictures are in `builds/screenshots/0.51.0`, one per scene under `scenes`.

Known gaps: the kinetics and machine scenes keep their plain checker floors with no props, as Create's own do; the
bench scene's netherrack under its two fires shows in the floor's edge.

## 75. The off-roader without fenders (0.51.1)

Taran, 2026-11-29 21:41 UTC: "Maybe it would look better without the rims over the tires." Read as the yellow fenders
over the tyres; the steel rims inside the tyres stay. Pictures of it in the game went to Taran before the build, with a
line asking whether those rims were meant instead. Built on 0.51.0.

**Bare tyres** (`body()` in `tools/gen_car_model.py`). The fender over each tyre is gone, with its shelf, the wall under
it, its rubber edge, its swept ends and the rubber colour in the texture. The engine bay's side now runs flat from the
cowl to the face, flush with it and up to the hood, where the fender's inner wall and a narrower bay wall stood, and the
tyres stand bare outside the body. The car is widest over its tyres now, 2.94 m (3.12 m over the flares before); its
bounding box was already set by the tyres, so it and the physics are as they were. The body's item icon never showed
fenders and is unchanged.

**Checked in game.** In a dev client, four paints in a row and a car parked nose down on a staircase were shot from
where 0.50.1's pictures were taken, and put beside them, with a three-quarter front and a side view
(`builds/screenshots/0.51.1/`). From the side the seats show over the tub; from the front the tyres stand clear of the
body. Only the model and its texture changed, and every GameTest still passes: 612 of 612 plain, 619 of 619 with
companions and 612 of 612 with FTB Quests.

Known gaps: none new; how wide the car should be is still on Taran's card.

## 76. Pipe streams as falling drops (0.51.2)

Taran, 2026-11-29 21:40 UTC, of 0.50.0's streams: "Can you make it particles and fall more than like an arc?" Read as:
draw the stream as drops of the liquid rather than a solid ribbon, and have it pour out and fall away steeply rather
than arc far out. Begun on 0.51.0 and merged with 0.51.1. The three 0.50.0 cards are still open; this answers the reach
one in part.

**How it moves** (`PipeStreams.trace`, `GRAVITY`, `DRAG`). The stream moves as the game's own drops of liquid do, a tick
at a time in the order `Particle.tick` moves them: 0.04 blocks a tick faster down each tick, then it moves, then the air
leaves it 98% of its speed. The server's path is those same steps, a point each tick, with `Level.clip` between each
two, so the drops the client throws come down where the fluid lands. 0.50.0 fell at real gravity, 0.0245 blocks a tick
each tick, with nothing slowing it, along an exact parabola in quarter-block steps.

**How hard** (`speed`, `POUR`, `fountainOut`, `thrown`). A fountain rises as high as before, 8 blocks at 128 mB a tick
and half the flow half as high: the speed that takes is found by halving between two guesses along the same steps
(`rise`), 0.93 blocks a tick for 8 blocks where no air would take 0.80. Its sideways speed is what brings it back down 1
to 3 blocks from the pipe at the height it left (`fountainSpread`, now taking the height). Out of the side or the bottom
of a pipe it pours at a third of a fountain's speed (`POUR`): from 2.5 blocks above the ground 32 mB a tick (a pump at
64 RPM) lands 1.5 blocks out (it was 4.5), 64 mB a tick 2.15 (6.3) and 128 mB a tick 3.1 (8.9), and they come down at
75°, 68° and 60° from level. `thrown(side, flow, angle)` gives the speed and way out for the server's paths and the
client's drops alike.

**Drawn as drops** (`StreamDrop`, `PipeStreamsClient`). The ribbon, its glossy core and the drops breaking off it are
gone. Each tick a stream within 96 blocks of the camera throws one drop and one more for each 16 mB a tick, up to 8, and
a fountain twice as many, all round it; half as many with particles set to Decreased and a quarter at Minimal. Each
comes from somewhere across 70% of the bore and starts part way along its first tick, so they leave as a stream rather
than in puffs, and is thrown as `thrown` says with a little scatter: 0.006 blocks a tick and 4% of its speed for a pour,
so it spreads and breaks up as it falls, and 0.004 and 1.5% for a fountain, which rises as one jet and opens at the top.
A drop is a `TextureSheetParticle` the client adds to the particle engine itself, so no particle type is registered. It
shows a quarter of the liquid's still texture in its tint and glows as the liquid does; it is 0.55 of the bore across
(0.45 in a fountain), give or take a quarter, and thins to 0.6 of that as it falls faster. Its box is 0.04 across, so it
meets what it lands on where its middle does. It goes when it lands on something, meets a ceiling, stops, or falls below
the surface of a liquid. One in three landing in a liquid throw up white water, one in four throw a smaller drop of
themselves back up the way they came, and a hot one now and then throws a spark. The landing is heard as before.

**In a dev client** (a dev server driven over RCON, a client joined to it): a wall spout at 128 RPM into a pond, a
fountain at 256 RPM, honey into water and lava into water. The first look had the pour thin and the fountain a wide
cloud of drops; the pour was given more and bigger drops (from 0.6 and one for each 24 mB a tick, up to 5, at half the
bore) and the fountain less scatter (it had a pour's). Pictures and two short clips are in `builds/screenshots/0.51.2`.

**Tests** (`PipeStreamTests`, 13, one new). The pours land 1.5 and 2.15 blocks out and come down steeper than 56°; the
basins they land in start a block nearer the pipes, so the shorter pours land inside them; lava into a pond lands 1.2
out; the stream that shoves a burning pig is 128 mB a tick, so it clears the pig's pillar and lands beyond; and
`aFountainRisesAsHighAsItsFlowThrowsIt` checks a fountain rises 4 and 8 blocks at 64 and 128 mB a tick. 613 of 613
plain, 620 of 620 with companions and 613 of 613 with FTB Quests.

Known gaps: drops are thrown only within 96 blocks of the camera, so a stream further off is not seen; each drop is
scattered a little, and the fluid lands where the unscattered stream does, so a drop can come down a little to one side
of where its bucket lands; Ponder scenes still draw Create's own drops at an open end; lava lying on water spreads over
it, as the game lets it, after the first bucket has set the water it landed in to stone.

## 77. Three more looks for the off-roader (0.52.0)

Taran, 2026-11-30 01:34 UTC: "Can you try to improve its looks and give a few different options? Don't worry about
making it look like a Jeep." Three new bodies were drawn and shot in the game beside the open-top first
(`builds/screenshots/offroader-looks/`), with a card asking which to keep: the desert racer, the expedition truck, the
Create-style rover, or all three, chosen per car (pick: all three, so players choose and nothing is thrown away). This
is built on the pick while the card waits; an answer of one look makes that look the only body. Built on 0.51.2.

**Four looks, one car** (`OffRoader.STYLES`, synced and saved as `Style`). The body is one of four items, each fitted as
the body always was and giving the car its look: the Off-Roader Body (the open-top, as in 0.51.1) and the Racer,
Expedition and Rover Bodies. The wrench gives back the body that was fitted. The chassis, wheels, engine, seats, boot,
mass and physics are the same under each, and dye paints any of them; each comes in its own colour (`OffRoaderPaint`):
the open-top yellow, the racer orange, the truck green and the rover's awning red.

- **Desert racer** (`body_racer()` in `tools/gen_car_model.py`): a striped wedge nose, with the engine's radiator set
  lower to fit under it (`engine_racer`); a raked windscreen and a cage of thin tubes under a roof with a light bar; a
  wing on struts; white stripes over the nose, roof and deck; a number on each side; slit lamps in a mesh grille;
  mirrors and twin tailpipes.
- **Expedition truck** (`body_expedition()`): a cab glazed all round under a cream roof; a rack on top with a crate,
  jerry cans and a rolled tent; a snorkel up the right pillar; a bull bar with two lamps; round lamps in square bezels;
  a ladder up the back.
- **Create-style rover** (`body_rover()`): andesite casing round a plank deck under a brass rail; a hood cased in brass,
  with a cog on it and a face of brass-ringed lamps either side of a grille of andesite shafts; a striped awning on brass
  poles, which is what dye paints; a copper drum behind the back seats and a stack up the back. The casings are painted
  as Create paints its own: planks framed in their metal.

A look's own model parts carry its name (`body_racer`), and `CarModel.part()` gives a look's own part where it has one,
else the plain one; `OffRoaderRenderer` asks for the chassis, engine and body that way, so a look draws only the parts
it changes.

**Made from any body** (`tools/gen_car.py`). A Racer, Expedition or Rover Body is crafted in a crafting table from any
body (tag `mcremix:offroader_bodies`) in the middle and the extras its look shows: steel sheets, a redstone lamp, iron
bars, glass panes and white dye for the racer; iron bars, a chest, glass panes, a fluid pipe, a ladder and a steel ingot
for the truck; white wool, brass and andesite casing, a cogwheel, a fluid tank and a fluid pipe for the rover. So the
Off-Roader Body is still built first (the Body quest still asks for it), and it, or a body of another look, becomes any
of the three. Each has its own icon, side on in its colour, and a tooltip; the Off-Roader Body's tooltip and the Body
quest say the others exist. The build Ponder scene, now on all four bodies, shows the three looks in turn after the paint.

**Tests** (`CarTests`, two new). `eachBodyGivesItsLookAndComesOffAsItself` fits each of the four bodies, checks its look,
that a second body won't go on over it, that a seat goes in and comes out again, and that the wrench gives back the same
body; a rover's look survives being saved and loaded. `extrasTurnAnyBodyIntoAnother` crafts a racer from a rover's
body, a rover from a plain one and a truck from a racer's, and nothing from the extras alone; the recipe test checks the
three new recipes load. 615 of 615 plain, 622 of 622 with companions and 615 of 615 with FTB Quests.

**Checked in game.** In a dev client the four looks stood side by side in their own colours, the four body icons and
their tooltips showed in the inventory, and the build Ponder scene showed the racer and the rover in turn after the
paint.

Known gaps: the racer's engine has a lower radiator than the same engine under the other bodies, so with the body off
it shows the plain one; a body crafted from a body of the same look just uses up its extras. The width card, the rims
question and the looks card are still open.

Taran answered the looks card on 2026-11-30 with the rover alone, so 0.52.1 (section 78) makes it the only body and
drops the other three looks, their items and these gaps with them.

## 78. The rover as the only body, and banners on its awning (0.52.1)

Taran answered the looks card on 2026-11-30 at 02:21 UTC: "C. Create-style rover", the option whose answer makes the
rover the off-roader's only look and drops the other two. A minute later: "Can you make the roof customizable with
banner patterns?" Both are built here, on 0.52.0.

**One body.** The Off-Roader Body is the rover now: `body()` in `tools/gen_car_model.py` is 0.52.0's `body_rover()`
without its awning, which is a part of its own. The open-top, the racer and the expedition truck are gone, with their
model parts, the Racer, Expedition and Rover Body items, their recipes and icons, the `mcremix:offroader_bodies` tag,
`OffRoader.STYLES` (and the `Style` it saved) and `CarModel.part()`; the model packs into a 256 by 128 texture again.
The body is still made on Mechanical Crafters, now from what the rover shows: three wool for the awning, brass casing,
a glass pane, a cogwheel, a fluid tank, a fluid pipe, two redstone lamps and three andesite casings, and no steel, so
the Body quest now follows Brass (in Turning) rather than Steel. Its icon is the rover's, side on, and its tooltip and
the Body quest describe it. Dye paints the awning's stripes; bare, they're red (`OffRoaderPaint`).

**Banners on the awning.** The awning (`awning`) is seven stripes a quarter of a metre wide over the rover's poles,
every other one taking the paint, with a scalloped hem hanging round its edges. Used on a car with its body on, a
banner lies over the awning: one of the stack is kept on the car (synced as an item stack, saved as `Banner`), and
`OffRoaderRenderer` draws, in place of the stripes, the game's own banner cloth and its patterns
(`BannerRenderer.renderPatterns` on the banner model's flag), face up with the banner's top to the car's front, scaled
to fill the awning, inside `cloth_hem`: the same hem, all one colour, tinted as the game dyes a banner's cloth in the
banner's base colour (`OffRoaderPaint.cloth`). Seen from above with the front up, the pattern reads as it does on the
banner's face, not mirrored (checked beside a placed banner with a top-left square). Another banner swaps for it and
gives the first back; dye takes it down, gives it back and paints the awning; a wrench clicked near the roof takes it
off before any seat; taking the body off brings it with it; and a car killed outright drops it.

**Ponder.** In the build scene the dye step now points at the awning ("Any dye paints the awning"), and a new step
lays a light blue banner with a white flower and border over it ("Or lay a Banner over it, patterns and all"); the
looks step is gone, and the scene is on the four parts again.

**Tests** (`CarTests`). The two look tests are gone, and the recipe test is back to its 0.51.2 list.
`aBannerLiesOverTheAwningAndComesBackOff` checks a banner won't go on a car with no body, then lays a patterned one,
checks its patterns are read cloth first, swaps it for another (the first comes back), saves and loads it, takes it
down with dye (which paints), takes it off with a wrench at the roof before any seat, and brings it off with the body.
614 of 614 plain, 621 of 621 with companions and 614 of 614 with FTB Quests.

**Checked in game.** In a dev client: the bare rover in its red stripes; rovers under a light blue banner with a white
flower and border, a black one with a lime creeper and an orange one with a sunset, each with its hem in the banner's
colour; the creeper and a top-left square seen from above with the front up, both the right way round; the body's icon
in the hotbar; and the build Ponder scene painting the awning green, then laying the banner over it.

Known gaps: the awning stands above the car's hitbox (its top is 1.56 m over the car's middle, the hitbox 1.43 m), so
a click meant for the awning lands on the hitbox's top, still nearest the banner. The width card and the rims question
are still open.

## 79. Taran's marked textures redrawn (0.52.2)

Taran marked 168 textures on the texture picker page and asked: "Can you change the textures I marked and see if you
can make them look better?" No pick carried a note, so each was redrawn to sit with vanilla 1.20 and Create: 138 rust
stages, six metal blocks, the creosote wood, black sand, ilmenite sand's four looks and 16 items. Only `tools/` and
PNGs changed; no code.

**Rust in patches.** Exposed and weathered iron and exposed steel were drawn with rust scattered pixel by pixel, which
read as salt and pepper. They are now drawn clean and rusted afterwards by `rust_patches()` in `gen_assets.py`, with
each stage's look in `RUST_PATCHES`: value noise a few pixels across (cells of 4 and 2 pixels, wrapping so a tiling
texture joins up), nudged toward crevices and edges on exposed metal, where water sits, and away from them on weathered
iron, whose patches are the bare metal showing through; cut at a share of the metal (16% on exposed iron and steel, 28%
on weathered iron), strong in a patch's middle (0.8) and soft at its rim (0.45), with lone pixels dropped and one-pixel
gaps filled. Each pixel takes the patch colour at its own place along the stage's palette, scaled to its own lightness,
so the drawing under a patch stays. Across the 138 the share of lone pixels fell from 6.6% to 2.4%. The patches run on
the casings, gearboxes, clutches, gearshifts, chain drives, brackets, shafts, cogs, pipes, pumps, tanks and electric
pumps (`casing_texture`, `material_texture`, `bracket_texture`, `recolour`), on Create's machines recoloured in each
stage (`machine_texture` now recolours from the clean casing, then rusts only the parts it recoloured), and on the
exposed steel decor (`gen_decor.rusty`). Rusted iron keeps its specks, which Taran left unmarked, except its large
cogwheel, which Taran marked: it takes patches of brighter rust (`rusted_iron_large_cogwheel`). 30 textures Taran
didn't mark share these stages (the boiler gauges, chain drives and exposed steel catwalks, and the mechanical arm,
drill top, press bottom, millstone and piston insides in each machine stage), so they changed too and a block's faces
still match.

**Drawn from vanilla's own.** The rest start from a vanilla, Create or Power Grid texture of the same kind, moved to the
material's colour by `gen_colours.restyle`: in OKLab it shifts the texture's mean colour to the target and keeps each
pixel's offset from it, lightness scaled by a contrast and colour by a chroma factor (`gen_colours.texture` reads
`minecraft:`, `create:` and `powergrid:` textures from the Gradle cache).
- Metal blocks (`METAL_BLOCK_DRAWINGS`, `metal_block_texture`): steel from the iron block at 0.8 contrast, aluminium from
  the gold block, tin from the copper block, bronze from cut copper, lead from the netherite block with its colour cut to
  a fifth, titanium from Create's brass block at 0.85 contrast.
- Creosote (`gen_decor.creosote_textures`): the log, planks and log top are stripped spruce log, spruce planks and
  stripped spruce log top in creosote brown (`CREOSOTE`), the end's heart a little lighter (`HEART`).
- Black sand (`black_sand_texture`): sand at 1.3 contrast in near-black grey, with grains of magnetite (3%) and rutile
  (1.5%). Ilmenite sand (`gen_ores.ilmenite_sand_texture`): sand with dark grains laid in wavy bands, as placer sand
  is, each look's bands shifted.
- Items (`gen_ores.ITEM_DRAWINGS`, `drawn_item`): bog iron from raw iron, hematite from raw gold with its lower part
  red, pyrite from Create's raw zinc, galena from prismarine crystals (its cubes), cassiterite from flint, ilmenite from
  lapis lazuli, sphalerite from Create's rose quartz, gold quartz from quartz with gold flecks, copper matte from
  charcoal, chalcopyrite from raw copper with blue tarnish. The red mud brick, cementation pack and paraffin wax are the
  brick restyled, the pack with a seam of coke and iron (copper and tin for the bronze mix); solder wire is Power Grid's
  copper coil in solder grey; the PVC pipe is drawn as a diagonal length of white pipe with a socket and an open end.

Measured as Taran's texture rules ask, beside vanilla (the darkest 2% of pixels as a share of the mean lightness, then
the spread as sd over mean): creosote planks 0.61 and 0.21, dark oak planks 0.61 and 0.22; ilmenite sand 0.63 and 0.14
(was 0.22 and 0.35); black sand 0.67 and 0.20 (was 0.43 and 0.57); titanium 0.42 and 0.25, Create's brass block 0.39
and 0.26.

**Tests.** No code changed, so the tests are 0.52.1's: 614 of 614 plain, 621 of 621 with companions and 614 of 614 with
FTB Quests.

**Checked in game.** In a dev client: the six metal blocks beside the iron, gold, copper, cut copper, netherite and
Create brass blocks; creosote log, end and planks beside dark oak planks and stripped spruce; black sand and ilmenite
sand beside sand; gearboxes and mechanical presses in each rust stage of iron and steel; and the 16 items in item frames
beside raw iron, brick, raw gold, raw copper, Create's raw zinc and quartz.

Known gaps: rusted iron keeps its specks, but for the large cogwheel; the mineral items Taran didn't mark (magnetite,
malachite, native copper, zinc calcine and litharge) are still drawn the old way, so beside the redrawn ones they can
look flatter.

## 80. A blast furnace, hot blast stoves and a Bessemer converter (0.53.0)

Taran asked on 2026-11-30 at 01:28 UTC, "Should there be a blast furnace multiblock for making steel?", and said "Yes
please" to a tall furnace fed ore, coke and limestone at its top, hot air from stoves and pig iron poured at its foot.
Five cards went with it (pig iron to steel, how it is built, hot blast, unpiped top gas, the look), and this is built
on Claude's pick for each while they wait (`blast-furnace-cards.md` in project memory, `design/blast-furnace.md` in the
shared folder). It was built as 0.52.0, renumbered 0.53.0 when main's 0.52.0 and 0.52.1 were merged in, and has 0.52.2's redrawn
textures merged in too.

**Sections** (`BlastFurnaceSection`, `BlastFurnaceSectionBlock`, `BlastFurnaceSectionItem`, `BlastFurnaceStack`). Four
blocks, `blast_furnace_hearth`, `_bosh`, `_stack` and `_top`, each three across with `part` (0 to 17), `facing` and
`lit`. A part is numbered `x + 3z + 9y` from the section's lowest north-west corner as drawn facing north, the taphole
to the north, and faced another way the whole turns about its middle column (`turn`, for blocks and for points in
pixels). Each part's shape is its share of the section's rough boxes (eight-sided shells, the plinth, the taphole's
arch, the bustle pipe, the top's deck, hopper and uptakes), cut per block and turned by Create's `VoxelShaper`. The item
sets a whole section down: put on the top face of another section it sits square on it and takes its facing; anywhere
else its middle goes where it was put and its taphole faces the placer; any block in the way stops it and is named.
Breaking one block removes the rest (a thread-local guard keeps them from breaking each other again) and the section
drops once, from the block's own loot table, so a drill or an explosion still leaves the item; a sneaking wrench picks
it up whole. `BlastFurnaceStack.of` reads a furnace from its hearth up (bosh, one to four rings, top, all square and
facing the hearth's way) into a `Furnace` record and the first `Problem` found, which goggles say on any block.

**The furnace** (`BlastFurnaceBlockEntity`). Every block has one, and the hearth's core (the middle of its upper layer)
keeps everything: the burden (four ore slots, two of coke, two of flux), the pig iron (18 ingots), air and hot blast
piped in (1,000 mB each), top gas (1,000 mB) and slag (16). The others hand on what is asked of them by section: items
in at the top (`Charging`, which takes only ore, coke and flux), air and hot blast in at the bosh (`BlastIn`), top gas
out at the top (`GasOut`) and slag out at the hearth (`SlagOut`). Each tick the core smelts: the blast this tick is hot
blast first (each mB smelting as two), then piped air, then what encased fans blowing into the bosh give (a mB a tick
per 16 RPM), up to a tenth of an ore a tick; every mB of it burns an 800th of a coke and gives a mB of top gas, and an
ore takes 800 mB over the ores a coke smelts (`oresPerCoke`: 2, plus 0.5 a ring past the first). An ore is charged with
the flux it will need (one per two ores) and runs down as its recipe's pig iron, with half a slag. What stops it is a
`Status` (incomplete, unlit, nothing to smelt, no flux, no blast, hearth full, slag full, out of coke, no air) for
goggles. Lighting takes `mcremix:furnace_lighters` on any block once it holds coke; a shovel douses it; out of coke, or
on the moon (`Moon.isAirless`), it goes out. The taphole pours with `MetalPour` from the runner's lip down the column in
front of the hearth's middle, only onto something that takes molten metal and not while a redstone signal reaches the
hearth; the slag notch lets a slag out every 10 ticks onto what stands under its trough (`SLAG_TARGET`). Top gas the
tank can't take flares at the bleeders. Comparators read the hearth's pig iron.

**One stream for every pour** (`MetalPour`). The crucible's stream is now its own class: it falls from a lip down a
column onto the first thing in its way, which takes what it can (sand molds set down or on a depot or belt fill and
set there; a crucible, a converter, a tank or a basin take it in), and what nothing catches spills and sets as rough
metal. The crucible, the taphole and the converter are its `Spout`s, and a sand mold set under any of their streams
turns its runner to the lip as it did for a crucible's.

**Stoves** (`HotBlastStove`, `HotBlastStoveBlock`, `HotBlastStoveItem`, `HotBlastStoveBlockEntity`). One block,
`hot_blast_stove`, two across and seven tall, parts numbered `x + 2z + 4y`, its core the north-west block of the plinth;
the item puts its middle on the corner of the block it was used on nearest the click. The core holds 2,000 mB of air,
1,000 of gas and 2,000 of hot blast. Lit, it burns up to 8 mB of gas a tick (top gas heats the bricks 0.2 °C a mB,
hydrogen 0.4, fuel gas and ethylene 0.6) up to 1,300 °C; the bricks lose 0.02% of their heat over 20 °C a tick. Over
900 °C it blows air through them, up to 32 mB a tick, 0.05 °C a mB, into the hot blast tank; cooler, the air waits.
Gas coming back relights it off bricks over 600 °C. Comparators read the bricks' heat.

**The converter** (`BessemerConverterBlock`, `BessemerConverterBlockEntity`, `BessemerConverterRenderer`,
`BessemerConverterEffects`). A kinetic block: the shaft goes into the trunnion on its right as seen from in front and
tips it as a crucible's shaft does; its wind box is the trunnion on its left. It holds 1,620 mB, takes pig iron from
above only within 10° of upright and blows only within 30°: oxygen first, then air, then fans, up to 32 mB a tick,
250 mB of air or 50 of oxygen turning an ingot of pig iron into steel. Tipped, it pours what rises over its mouth,
steel first, at 15 mB a tick with `MetalPour`. Broken, what it held runs out and sets. The vessel is a partial model
(`BESSEMER_VESSEL`) drawn tipping in its cradle, the metal glowing in its mouth, with a flame and sparks out of the
mouth while it blows.

**Fluids, fuel and gas.** `Chemical.BLAST_FURNACE_GAS` (Warm, 450 K) and `HOT_BLAST` (Searing, 1,373 K, so steel pipes
and pumps); `MoltenMetal.PIG_IRON` (Searing, 1,423 K, an ingot and no nugget or block) and its rough metal, which mines
back into ingots. Top gas burns Hot in a Steel Furnace (`SteelFurnaceFuels`), and let loose (`Gases.escape`) it is a
`BlastFurnaceGasCloud`: a grey haze, 300 ticks a bucket, a damage a second (damage type
`mcremix:blast_furnace_gas`, through armour) and slowness, flashing at a flame as fuel gas does. The recipe type
`mcremix:blast_furnace` (`BlastFurnaceRecipe`) has seven recipes, raw iron and its block, iron ore (both), hematite,
magnetite, bog iron and crushed raw iron; an ingot's worth counts as an ore. New tags: `mcremix:coke` (Coal Coke,
petroleum coke) and `mcremix:blast_furnace_flux` (limestone, calcite, chalk, quicklime).

**Models and textures** (`tools/gen_blast_furnace.py`, run by `gen_assets.py` after the arc furnace). A section's layer
is drawn by its middle block, whose model reaches a block either side (the runner and notch by the hearth's front and
west middles), and lit models glow at the tuyeres' peepholes and the taphole. Textures are painted as Create paints, a
few shades each: pale fire brick, the arc furnace's blue-grey steel, red brick, sand, Create's industrial iron, girders
and deck plates. It also writes the recipes, loot, tags, lang and the Ponder schematics.

**JEI, Ponder and quests.** `BlastFurnaceCategory` (each ore: its blast, coke by rings, flux, slag and gas),
`HotBlastStoveCategory` (each gas) and `BessemerConverterCategory`. `BlastFurnaceScenes`: the furnace stacked, charged,
lit, blown and tapped; a stove on top gas; the converter filled, blown and tipped, each on the plant's floor with steel
pipes. Four quests in Steel: The Blast Furnace (after Steel and the Crucible), Pig Iron, Hot Blast and The Bessemer
Converter; 162 quests in all.

**Review.** One round found nine things; eight are fixed. Taking a ring or top away now lets go of what is piped or
funnelled to the furnace (the stack is read again every 10 ticks and at once when a block beside it changes, and if it
differs the old handles are invalidated and the blocks round the bosh and top told); a redstone signal plugs a running
taphole on the next tick; a furnace that went out says why (out of coke, or no air on the moon) until it is lit again;
a mirrored schematic sets sections and stoves down whole and facing right; a lone top no longer swallows clicks with
blocks it can't take; clients hear about the blast changing; a stove saves only when its bricks change; and the
converter's JEI line fits its bar. Left as it is: pipes, funnels and comparators find the hearth by reading the stack
each time they ask.

**Tests** (`BlastFurnaceTests`, 21). Sections set down whole and stacked square, broken whole and dropped once, and
printed mirrored; taken apart, the furnace lets go of its pipes; a broken hearth spills what it held; it works only
stacked in order and says what is wrong; it takes and gives at the right sections; lit, it smelts ore into pig iron,
slag and top gas; a fan blows it and it goes out when its coke is burnt; hot blast smelts twice the ore on the same
coke, and taller furnaces more; the taphole runs onto what takes it, and a signal plugs it at once; slag runs out of the
notch; comparators read the hearth, the stove and the converter; a stove sets down and breaks whole, heats on gas and
blows past 900 °C, and relights off hot bricks but not once doused; the converter blows pig iron into steel and pours
it; pig iron melts at Searing and every iron ore smelts; top gas burns in a Steel Furnace, but only Hot; and neither a
furnace nor a stove lights on the moon. 635 of 635 plain, 642 of 642 with companions and 635 of 635 with FTB Quests.

**Checked in game.** In a dev client: a two-ring furnace with a stove beside it, working by day and at night; the
taphole running into a converter at night; the converter tipped and pouring steel into molds; the three JEI pages; and
the three Ponder scenes.

Known gaps: printed from a schematic mirrored, a converter's shaft and wind box and a hearth's slag notch end up on the
other side from what the schematic placed beside them, and a stove loses what its core held. The five cards are still
open.

## 81. Bakelite brown on what is made with it (0.53.1)

Undone in 0.53.4 (section 84): Taran found it better before, and the Bakelite sheet is black now instead.

Taran on 2026-11-30 at 03:39 UTC: "Can you make items made with bakelite brown?" Built on 0.53.0.

**What is made with Bakelite.** Our recipes take Bakelite for the Electrolyser, the Spark Plug and the Arc Furnace, and
for Power Grid's two relays, potentiometer, resistor, multimeter, LV switch, LV button, MV switch, socket, device
connector, generator commutator and empty circuit boards. The Bakelite item, the Arc Furnace's bushings, the commutator
and the circuit boards were brown already and stay as they are (the boards' dark brown also keeps the brown parts on
them easy to make out). Everything else on that list was black or grey, and the resistor blue; it is brown now.

**The Electrolyser and the Spark Plug.** The Electrolyser's head and its terminals' collars were black from 0.26.0, when
Taran asked for fewer red, blue and brown pixels on it. They are brown now: `BAKELITE_MOULDED` is the Bakelite item's
own shades 3, 5 and 7 (`BAKELITE_SHADES`), one even brown with the faint mottling the black had, and `BLACK_BAKELITE` is
gone. The Spark Plug's insulator is the head's texture, so it is brown with it. The red and blue bands, the tinned
clamps and the hole each electrode stands in are as they were.

**Power Grid's parts.** `tools/gen_bakelite.py`, which `gen_assets.py` runs after the Arc Furnace, draws each from Power
Grid 0.6.2's own texture, kept as a palette and rows in `tools/powergrid_textures.json`, and turns only its Bakelite
brown: `PARTS` says which pixels are Bakelite (by colour, and for the parts on a board by where they are on the sheet)
and where each grey's lightness falls in the Bakelite item's shades, between anchors, so each pixel stays as much
lighter or darker than its neighbours as it was, with the commonest grey near shade 5, the bushings' brown. Every other
pixel is Power Grid's: copper pins and leads, steel shafts and casings, the meter's face and needle, the switch's lamps.
Browned: the relays' covers, the potentiometer's body (its shaft stays steel), the resistor's body, the multimeter's
case, the LV switch's base and lever and the LV button's cap (one texture), the MV switch's handle, the socket's
moulding and the device connector's body; and as they stand on a circuit board, the relay's cover, the resistor, the
potentiometer's body, the switch's body and the button's body.

**In place of Power Grid's.** Forge reads a texture from the first mod that has the file (`DelegatingPackResources`),
and `mods.toml` loads mcremix after Power Grid, so a file at Power Grid's own path in our jar would never be read. The
brown textures are ours, under `assets/mcremix/textures/powergrid/`, and `assets/minecraft/atlases/blocks.json` adds
each as a `single` source whose `sprite` is Power Grid's name (`powergrid:item/relay` and so on). An atlas's sources run
in pack order, vanilla's first (its directory sources list Power Grid's textures), and a later sprite of the same name
replaces an earlier one, so every model that names Power Grid's sprite, item, block or board component, draws ours, with
no model overridden. `gen_assets.py` writes the whole atlas file each run, outside the folders it wipes.

**Tests.** Textures only: no GameTest changed. 635 of 635 plain, 642 of 642 with companions and 635 of 635 with FTB
Quests.

**Checked in game.** In a dev client on 0.52.1, before and after (its look brought back by an empty atlas file and the old
Electrolyser textures, then a reload): every part in the hotbar and inventory; the relays, potentiometer, resistor,
multimeter and Spark Plug in invisible item frames beside the Bakelite item and the boards; placed, the Electrolyser, a
Spark Plug on bricks, the LV switch and button, the MV switch and the socket; and the resistor and the potentiometer on
a circuit board in Power Grid's Ponder scenes. The device connector was checked in the inventory only: set on its own
with `setblock` it pops off as an item.

Known gaps: a resource pack that redraws one of these Power Grid parts loses to ours unless it also redraws ours (the
atlas names our file). The drawings are Power Grid 0.6.2's, so if Power Grid redraws a part, read it into
`powergrid_textures.json` again.

## 82. Titanium only from mining (0.53.2)

Taran, 2026-11-30 (04:25 UTC): "Can you get rid of ilmenite sand and black sand from basalt recipes so you have to go to
mining for titanium?" Titanium had two ways round mining: basalt crushed or milled into black sand, where its chain
starts, and the streaks of black ilmenite sand on some beaches, washed into black sand by the stack. Both are gone, and
black sand now comes only from mined ilmenite. Ilmenite sand is taken out of the game rather than left on the beaches
with no use, since a block named for titanium that gives none would only mislead.

**What is gone.**

| Recipe | Took | Gave |
| --- | --- | --- |
| `mcremix:crushing/black_sand_from_basalt`, `_from_polished_basalt`, `_from_smooth_basalt` | basalt, polished basalt, smooth basalt | black sand, and a quarter more |
| `mcremix:milling/black_sand_from_basalt`, `_from_polished_basalt`, `_from_smooth_basalt` | the same | black sand |
| `mcremix:splashing/ilmenite_sand` | ilmenite sand | black sand, and half a sand |

With them go the block `mcremix:ilmenite_sand` (its item, four looks, models, loot, lang lines and its place in
`forge:sand` and `minecraft:mineable/shovel`), the formation that drew it (`Formation.ILMENITE_SAND`: streaks on the
sand of the biomes in `mcremix:ore_bodies/ilmenite_sand`, which was `#minecraft:is_beach`; the tag is gone too), its own
rock (`OwnRock.ILMENITE_SAND`) and the streak pattern only it used (`Pattern.STREAKS`). It was the one body that lay on
the ground's top block, so `OreBodies.shallowest` is now a block down for every body set by depth, and Taran's no-hints
card has no exception left. A formation seeds its bodies by its place in the list, so the 17 after it moved up one: in
a world made before this, chunks generated from now on have those bodies in other places, and a body crossing from old
chunks into new ones stops at the edge (Taran, 2026-11-28: old test worlds don't matter). In `tools/`, `gen_assets.py`
no longer writes the basalt recipes and `gen_ores.py` no longer writes anything of ilmenite sand.

**What stays.** Ilmenite's seams, stacked in the deepslate and tuff (and any basalt, smooth basalt, blackstone or
Create's scorchia and scoria they run through) between y -60 and -16, under every biome: a body in 45% of the cells of a
208-block grid, so about one in every 310 by 310 blocks. With Exploration Remix, thicker ones run through the Wasteland
and the Basalt Galleries (y -780 to -500), and the moon has beds of it under its plains. Any pickaxe from flint up mines
the ore into ilmenite, more with Fortune, and Silk Touch keeps the block; a crushing wheel turns the ore into one and
three quarters ilmenite and ilmenite into one and a half black sand, and Power Grid's electromagnet sorts black sand
into rutile and iron nuggets as before. Titanium dioxide from burnt titanium still does for rutile. Black sand's
tooltip says it is crushed ilmenite, and the Black Sand quest (subtitle "Crushed ilmenite"; its key, title and task are
unchanged, so it keeps its id) says titanium has to be dug for and where the seams lie.

**Tests.** `OreTests.titaniumComesOnlyFromMinedIlmenite`: no recipe of any mod takes basalt, polished or smooth basalt,
sand or red sand and gives black sand, ilmenite or rutile; the seven recipes are gone and nothing is registered as
`mcremix:ilmenite_sand`; ilmenite's formation lies in the deepslate between y -64 and 0 under every biome, with bodies
in at least a quarter of 100 cells for a fixed seed; a flint pickaxe mines deepslate ilmenite ore into ilmenite; and the
crushing of the ore, the crushing of ilmenite and the magnetising of black sand each take and give what they should.
`bodiesSetByDepthStayUnderTheGround` no longer makes an exception for ilmenite sand, and
`eachMineralGoesItsOwnWayToItsMetal` no longer looks for its washing. `drawingAPipeTurnsRockIntoKimberlite` failed in
the first run: with a test added, the tests sit elsewhere, its pipe came from another cell, and the first block of its
box was cave air set into a section of only air (the flat test world's), which Minecraft keeps as plain air. Its caves
now pass as either kind of air.

## 83. The off-roader faster, bouncier and bottom heavy (0.53.3)

Taran on 2026-11-30 at 04:12 UTC: "Can you make offroaders faster, fewer flat textures, make it more bouncy, and make it
bottom heavy so that it doesn't get stuck on it's side." The last part is read as: left on its side, or its roof, it
rolls back onto its wheels by itself. Built on 0.52.1, with main's 0.52.2, 0.53.0 and 0.53.1 merged in; 0.53.2 (titanium
only from mining, section 82) touches nothing here.

**Faster** (`CarSpec`). The engine is the same to 1,700 rpm, where it climbs and crawls, and above it peaks a third
higher, 820 Nm at 3,200 rpm (620 from 1,700 to 2,600 before), holding more of it towards the redline. The gearbox
shifts up later (at full throttle at 38, 64, 94 and 122 km/h, from 32, 55, 80 and 100), which keeps each gear near
3,300 rpm, its strongest, and the governor holds it at 40 m/s (29.2 before). On the bench: 0 to 60 km/h in 3.1 s (4.7
before), 0 to 100 in 7.6 s (12.0), and 140 km/h after 40 s on the flat (102). The server already took up to 50 m/s
from a driver's game, so nothing there changed.

**Bouncier.** Softer springs, 30 and 26 kN/m front and rear (39 and 34), and dampers cut to about a fifth of critical
(bump 1,500 and rebound 2,400 N·s/m below the knee, from 3,400 and 5,500). Dropped 5 m on the bench it comes back up
0.29 m over its resting height, sinks 0.20 under, comes back up 0.14 and settles (0.20, then 0.11 and still, before).
The bump stops and the hard stop give back no more than they did: making them springier too threw it over on landings.

**Bottom heavy.** `RigidBody` keeps its centre of mass apart from its body frame's origin (`massOffset`): `pos` stays
the origin, which the entity's position, seats, model, collision box and the server's checks all use, while it moves
and turns about the centre of mass, which `lever` measures every push from. `CarSpec.massY` puts the centre of mass
0.55 m under the origin (the car's middle, where the centre of mass was), 0.85 m over flat ground at rest, below the
frame rails, as if a heavy skid plate hung low between the wheels. It leans less: 1.4° at full lock at 15 m/s on the
bench (3.0° before).

**Rolling back onto its wheels** (`CarSim`). Lowering the centre of mass alone made a tipped car worse, not better: the
physics sees each tyre as a ball on a spring under its hub, and on its side the balls sank into the ground and the
springs threw it about. Four changes fix that and right it:

- Tipped past 63° from level, its springs and anti-roll bars give way, fading out to none at 72° (`hold`): springs lying
  that flat would only push it sideways.
- Past 63°, its tyres meet the ground as solid wheels: 12 points round each tyre's outer rim and 12 round its inner,
  staggered, join the body's box in `BodyCollision`, so it lies on its tyres' sides and doesn't sink into the ground.
- A tyre tilted against the ground reaches down only as far as a tilted cylinder would (`tyreReach`), not its full
  radius, so a car leaning on two wheels stands at the right height.
- The keel (`righting`, `CarSpec.keel`): tipped more than 49° from level (in full by 63°), against the ground, slower
  than 4 m/s and rolling over slower than 1.5 rad/s, it is turned back towards its wheels as hard as its own weight hung
  2 m under its centre of mass would turn it. It turns about the level line across its tilt, so it rolls down over its
  lower side; on its roof, over the side it leans to. A self-righting toy works so; no real car could carry the weight.
  Over 4 m/s, or already rolling, it is left to crash as it would.

On the bench, dropped from 1.6 m at any angle (on its side either way, at 60° to 150°, on its roof, on its nose or its
tail) it is back on its wheels in 1.05 to 3.2 s and still, having rolled up to 7 m sideways from its roof. In the dev
client, summoned 1.5 m up on its side and on its roof, it did the same. On every hill the bench climbs it still does as
well or better: it tops every run of steps the old one topped, sooner, and one the old one didn't; on 40 random hills of
one-block steps it tops all 40 from a standstill and from run-ups of 14.5 and 34.5 m, where 0.53.1's car topped 38, 38
and 37 and was thrown over the top of 5; up a staircase one up per two it rises 20.9 blocks (20.6 before); and parked
across staircases one up per two and one up per one it stays on its wheels.

**Less flat textures** (`tools/gen_car_model.py`). Every surface varies texel to texel by a share of its own lightness,
as vanilla's and Create's do, kept quiet (`surface`): brushed steel streaks along its length on the frame, axles,
engine and the like; rubber, polished brass and copper, chrome and the rims are finely mottled; cloth is a faint twill;
wood has its grain along the board. The tread's blocks are sunk between grooves with lit leading edges and a sipe cut
across the shoulders'; the sidewalls are lighter by the rim and darker toward the shoulder, with a raised rib round them
and two arcs of raised lettering; the frame rails and bumper carry rivets, and the copper drum and brass posts a ring of
them near each end. The awning's cloth catches the light over four brass bows, new across under it from pole to pole
and evenly between (also under a banner), and sags a little between them, its stripes' seams sewn along their edges.
Measured as `texstats.py` in the scratch tools measures them, the awning varies as much as vanilla's white wool (0.054 of
its lightness, from 0.037), the tread and the frame about half as much again as before, and nothing goes darker than
three quarters of its surface.

**Fixes found on the way.**
- The dial's fuel gauge started 46 pixels right of the speed, so "139 km/h" ran into "Fuel"; it now starts clear of the
  widest the speed shows (`CarClient.dial`).
- A car's turn wasn't in the data it first went out with, so for a tick a game saw it facing south, and one whose
  driver got in at once (a `/ride` right after a `/summon`, or a player loaded into a car) drove it from facing south.
  `readAdditionalSaveData` sets it now.
- Let go of every key slower than 0.6 m/s, it held itself still on its brakes; faster, it crept on in gear and sped up
  to 9 km/h. A brake held to a stop turns to reverse under 1 m/s, so letting go of it as the car stopped could leave it
  between the two and creeping off; the bench found the old car did the same. It holds below 1.5 m/s now (`HOLD_SPEED`).
  `itDrivesStraightAndBrakesToAStop` caught it, failing on the first run of these tests.

**Tests** (`CarTests`). `droppedOnItsSideItRollsBackOntoItsWheels` and `droppedOnItsRoofItRollsBackOntoItsWheels` lift
a car 1.6 m and turn it 90° or 180° about its length, and pass once it has lain over, then stands upright with all four
wheels on the ground and is still.

**Checked in game.** In a dev client: the look before and after, from the front and from above, and the awning's bows
from under it; cars summoned 1.5 m up on their side and on their roof rolling back onto their wheels, and one dropped
3.5 m bouncing; driven flat out on a straight, 40 km/h at 2 s, 99 at 8, 137 at 18 and 139 from 20 s on, with the dial
showing three figures clear of the fuel gauge; and a car summoned facing north and got into at once, which stays facing
north.

Known gaps: on its side against a wall two blocks high it can end propped at about 54° on two wheels, where the keel
can't lift it over the wall's top (it drives off); on a staircase too steep to climb (one up per one along) it can slew
across it and lean to 47° before it comes back down on its wheels; righting from its roof carries it up to 7 m
sideways, into whatever is there. The width card and the rims question are still open.

## 84. Bakelite black again, and a black Bakelite sheet (0.53.4)

Taran on 2026-11-30 at 05:10 UTC, after trying 0.53.1: "I'm sorry. It was better before. Can you make bakelite sheets
black instead?" Built on 0.53.3; 0.53.2 touches nothing here.

**0.53.1 undone.** Everything section 81 browned is as it was in 0.53.0. The Electrolyser's head and its terminals'
collars are black again (`BLACK_BAKELITE`; `BAKELITE_MOULDED` is its old brown again), their two textures byte for byte
0.53.0's, and so the Spark Plug's insulator is black too. Power Grid's relays, potentiometer, resistor, multimeter,
switches, socket and device connector, on their own and on a circuit board, are Power Grid's own drawings again:
`tools/gen_bakelite.py`, its 14 textures under `textures/powergrid`, their entries in `tools/powergrid_textures.json`
and `assets/minecraft/atlases/blocks.json` are gone.

**A black sheet.** The Bakelite item is Create's sheet drawn in `BLACK_BAKELITE_SHADES`, the warm black of the
Electrolyser's head: `#121010` along its shadowed edges, `#3A3431` on its face and a glossy `#7C736E` where the light
catches its rim. Its mean lightness is 44, between vanilla's coal (35) and netherite ingot (59), so it reads as black
without losing its shape in a slot. `BAKELITE_SHADES`, the old brown, now only draws the Arc Furnace's bushings, which
stay as they were.

**Tests.** Textures only: no GameTest changed. 637 of 637 plain, 644 of 644 with companions and 637 of 637 with FTB
Quests; with 0.53.2 merged in, as the shared source holds it, 638 of 638, 645 of 645 and 638 of 638.

**Checked in game.** In a dev client: the black sheet in the inventory beside the Electrolyser and the Spark Plug, black
as in 0.53.0, and Power Grid's parts and circuit boards in their own colours; and in an item frame beside the relay,
potentiometer, resistor, multimeter and two circuit boards. The client's log has no missing texture.

Known gaps: the Arc Furnace's Bakelite bushings are still brown.

## 85. The ore items and PVC pipe as they were, and packs you can read (0.53.5)

On 0.52.2's redrawn textures, Taran asked: "Can you revert the ore textures and pvc pipe texture? Also try again for
the bronze mix and cementation pack. Try and make it so you can tell what they are by looking at them." Only `tools/`
and PNGs changed; no code.

**Back as they were.** The ten ore items 0.52.2 drew from vanilla's and Create's items (bog iron, hematite, pyrite,
galena, cassiterite, ilmenite, sphalerite, gold quartz, copper matte and chalcopyrite) and the PVC pipe item are drawn
as 0.52.1 drew them again, pixel for pixel: `gen_ores.item_texture` and `inside()` are 0.52.1's, `ITEM_DRAWINGS` and
`drawn_item` are gone, and `pvc_pipe_item_texture` is the bent pipe again. "The ore textures" was read as these items:
black sand and ilmenite sand, listed under ore and rock on the picker page, keep 0.52.2's looks.

**Packs you can read.** 0.52.2 drew both packs as vanilla's brick in clay with their charge dotted along its seam,
which didn't say what was in them. Each is now a tub of unfired clay, coloured as vanilla's clay ball and seen from
above its front, heaped with what went into it (`gen_assets.clay_pack_texture`): the cementation pack with coal coke
and an iron ingot lying on it, the bronze mix with bits of copper and tin and a copper ingot and a tin ingot lying
crossed on top. The ingots are vanilla's iron and copper ingots and the mod's tin ingot drawn smaller (`shrunk`: each
new pixel takes the commonest colour of the pixels under it, the darker on a tie so the outline holds). Between their
ingredients and what they fire into, each reads as its recipe.

**Tests.** No code changed, so the tests are 0.53.4's: 637 of 637 plain, 644 of 644 with companions and 637 of 637
with FTB Quests; with 0.53.2 merged in, as the shared source and the jar in builds hold both, 638, 645 and 638.

**Checked in game.** In a dev client: the cementation pack in an item frame between an iron ingot, coal coke and a clay
ball and the blister steel it fires into, the bronze mix between a copper ingot, a tin ingot and a clay ball and a
bronze ingot, both again in the hotbar, and the ten ore items and the PVC pipe in item frames.

## 86. Smooth cones on the blast furnace and its stoves (0.53.6)

Of 0.53.0's furnace and the rocket's nose, Taran said: "I don't like the staggered roof on the rocket or the blast
furnace but what could it be instead?", then, of the ideas offered: "Can you make the cones on the rocket and blast
furnace?" The rocket's thread does its nose; this does the furnace. "The staggered roof" was read as both the top
section, a deck of plates over the throat stepping in to the hopper with Create's girders round it, and the stoves'
domes, which stepped in three times.

**How a cone is drawn.** Block model JSON draws boxes turned on one axis by at most 45 degrees, so a cone of boxes steps
in. Forge 1.20.1 loads OBJ meshes (`"loader": "forge:obj"`, as Create loads its flywheel), which can slope, with no
code of the mod's own. `tools/gen_obj.py`, written with the rocket's thread and committed by both byte for byte, turns
a profile, (y, r) pairs from the foot up, about an upright axis into an eight-sided mesh: its flats face north,
north-east and so on as the sections' octagons do, its shading is baked into its vertex colours with Forge's diffuse
formula (`shade_quads: false`, so the game doesn't shade it again), its normals are averaged across gentle bends so a
curve shades smoothly, and its texture is unrolled a flat at a time (FACET), one flat's drawing shown on every flat.
`gen_blast_furnace.write_obj` puts several shapes into one OBJ, each with its own material and texture, and can lay
one on its side (the ducts), turning its normals and baked shading with it. An item draws an OBJ copy without colours,
lit by its normals as items are; the stove's item is a `forge:composite` of its box models and that copy.

**Never turned.** A blockstate's y rotation turns an OBJ's faces and normals but not the shading baked into its
colours, so a model turned a quarter would shade its east and west flats as its north and south ones. So no smooth
model is turned: the top's shapes stand about the middle of the block that draws them and look the same whichever way
the furnace faces, so one model serves every facing (`UNTURNED`), and the stove's cone, whose axis is a corner of the
block that draws it, has a model for each facing with its axis at the corner that facing puts the stove's middle at
(`STOVE_TOP_BLOCK`).

**The top.** A cone from the stack ring's edge (19 pixels from the axis) up at 45 degrees to the charging hopper's neck
(7 at 12 pixels up), and the hopper flaring out over it to its rim (8) at 16, so a chute or funnel still sits on its
middle; looking in, its mouth shows the charging bell. Plated in three courses up its slant, each lit along its top and
shadowed along its foot, and each flat a shade darker at its edges, as the rings' flats are. Four uptakes, five pixels
across, rise out of the cone where its corners are to a flange and the bleeders' open mouths at 25 pixels, where
unpiped gas burns (`BlastFurnaceSection.BLEEDERS` moved there). A round duct comes out of the middle of each side at a
pipe's height, from inside the cone to a blind flange at the section's edge, where a pipe joins it: any side of the top
still gives top gas, as before, but a pipe on the middle of a side now meets something. The deck, its plates and the
girders are gone (the top's recipe keeps its girders). The rough shape follows: the cone in steps of two pixels, the
hopper, the uptakes and the ducts.

**The stoves.** A riveted band round the shell's top (14.75 pixels from the axis, 99 to 101 up), a cone from it at 45
degrees to 4 at 111, the flue (2.5) and a lip round its dark mouth at 114.5, where the smoke comes out as before
(`HotBlastStove.FLUE`). Plated in two courses. The rough shape follows in steps of two pixels.

**Ponder.** The stove scene's top gas pipe leaves by the duct on the middle of the top's west side, where 0.53.0's left
from its corner; the intro scene's last step points at a bleeder where it is now.

**Tests.** No test changed: the furnace and its stoves work as in 0.53.5, and only their drawings and rough shapes
moved. 637 of 637 plain, 644 of 644 with companions and 637 of 637 with FTB Quests (162 quests); with 0.53.2 merged in,
as the shared source and the jar in builds hold both, 638, 645 and 638. Two runs stopped at start-up on Registrate's
"Found unused register callbacks", the known dev-only flake, and passed when started again.

**Checked in game.** In a dev client: a furnace with a stove beside it, from above and from the front, after and
before (0.53.5's assets loaded into the same client); four stoves, one facing each way, their cones shaded alike; the
items in the hotbar; JEI's Blast Furnace and Hot Blast Stove drawings; the Ponder intro, its last step pointing at the
front uptake's bleeder with a chute on the hopper, and the stove scene, its gas pipe meeting the west duct. Not seen:
the bleeder flames, placed by the numbers at the uptakes' new mouths, since the furnace has to be blown with its gas
tank full for them.

## 87. Rocket stages, liquid hydrogen, a landing to fly, armalcolite, helium-3 and the fusion heater (0.54.0)

On 2026-11-30 at 03:54 UTC Taran said "Can you add all of those?" to five rocket ideas: staging, so a spent kerosene
section drops away and a taller rocket carries more; a launch to watch, with a countdown, smoke from the pad's flame
trench and an engine glowing hotter as it climbs; liquid hydrogen from the liquid air chain, more push but insulated
tanks that boil off; a reason to go back, moon-only ores like helium-3 or ilmenite-rich titanium ore; and a landing
that takes skill, a throttle on the way down and legs that crumple if it comes in too fast. Three cards went with them,
all answered by 04:21 UTC (`rocket-upgrades-cards.md` in project memory): a spent stage is lost, as most real stages
are; a landing over 3 m/s crumples the legs, and the rocket can't launch until they're mended with titanium sheets; and
helium-3 fuels a fusion heater under Create's boilers. At 06:11 UTC Taran asked for the nose's cone smooth ("Can you
make the cones on the rocket and blast furnace?"), and that is here too. Built on 0.52.1, then merged with main's 0.52.2
to 0.53.6.

**Stages** (`RocketPlan.Stage`, `RocketSurvey.StagePlan`, `RocketDecouplerBlock`). A **Rocket Decoupler** is a section
three blocks across and one tall (250 kg, a ring of bolts: brass and titanium plates, pistons and a precision mechanism
on Mechanical Crafters). Stacked on a stage's tanks with the next stage's engine standing on it, it splits the rocket:
each stage is an engine, the tanks over it and the decoupler that drops with it, bottom first, with the holds, the
nose and the crew riding on top. The survey sums each stage on its own: what it burns, its tanks, what it weighs
empty, and the delta-v of each burning out and dropping in turn (the rocket equation, stage by stage). Goggles list
each stage: what it burns and in how many tanks, its oxygen tanks, and when it drops (so many seconds up, or "drops in
the crossing") or that it lands. They warn of fuel a stage can't burn for want of the other, and stop a rocket with a
section out of place, a stage without a fuel or an oxygen tank, or both fuels in one stage. Only the bottom stage burns. When it runs dry its
blocks leave the contraption and fall away as a rocket of their own (`Phase.SPENT`): tumbling, dragged by the air to
no more than about 140 m/s, trailing what's left in its tanks as white vapour, and gone where they land, leaving
nothing (Taran's card). The engine over it lights cold. A booster big enough to outlast the climb drops in the
crossing, out of sight, and goggles say so.

**A launch to watch** (`RocketClient`, `RocketParticles`). The ten-second count shows large on screen, with
"Ignition" at three and "Lift-off!" at zero. The pad has a flame trench under its grate, out to vents in the side it
faces and the one opposite (the pad now faces the way it was placed): the exhaust driven down through the grate rolls
out of them in billows of smoke that grow as they slow and climb, with flame at their mouths at full power. As it
climbs the rocket lays a plume along its path, puffs that hang and spread up to where the sky goes black, and its flame
and smoke are added straight to the particle engine, so they show from as far as the rocket can be seen, where the
game's own smoke stops at 32 blocks. The bell glows red 2 seconds after ignition, orange at 5 and white at 9
(`RocketEngineBlock.HEAT`, 0 to 3, four lit textures and models), and cools when it goes out. On the moon there's no
air to billow: dust and flame only.

**Liquid hydrogen** (`RocketPlan.Fuel`, `RocketTankBlockEntity`, `Liquefying`, `ExpansionValveBlockEntity`). The
Pressurizer squeezes electrolysis hydrogen alone (cold, 256 RPM, 100 mB into 100 mB of hot compressed hydrogen), which
cools as compressed air does. The Expansion Valve liquefies it, a fifth a pass as it does air, but only chilled by
liquid nitrogen piped into a side, a mB of which boils off out of its top for each mB of liquid hydrogen made, as real
hydrogen liquefiers chill theirs; without it the hydrogen waits. JEI's liquefying page shows the chill. A **Rocket
Hydrogen Tank** (450 kg, wool and aluminium plates round an aluminium tank) holds 12,000 mB of it and nothing else, and
the pad fills it through its own line. A stage of hydrogen tanks and no kerosene ones burns hydrogen: 4,000 m/s of
exhaust speed against kerosene's 2,900, burnt in six times its weight of liquid oxygen (kerosene 2.56), and at 0.071 kg
a mB a tank of it weighs a fifteenth of a tank of kerosene, so it pays on upper stages. It boils off 4 mB a second from
each tank wherever it stands, on the pad or on the moon, venting white puffs from the valve at the top of its fuel
line; a full tank lasts 50 minutes, and goggles on each tank say how long its hydrogen has left. Hydrogen kept for the
way home boils off while the rocket waits on the moon, so goggles on a rocket carrying some warn, without grounding
it, to "fly back within" however many minutes the spare over what the way home burns will last.

**A reason to go back.** **Armalcolite** (`Mineral.ARMALCOLITE`, `MoonTerrain`), named for Apollo 11's crew, lies at
the hearts of the moon's ilmenite beds under the basalt plains, about a fifth of each bed, in its own ore in smooth
basalt (four looks, laths of it in the rock). Crushed, its ore gives armalcolite (one, and three quarters of another),
and armalcolite gives rutile directly (two, and half of another), with too little iron in it to want the black sand
and electromagnet that ilmenite needs. Its item is a dark lump of it, the edges of its laths catching the light, drawn
as the other ores' items are. **Helium-3**: regolith fired Blazing in the Furnace turns to glass and
gives off 10 mB of it, dark regolith 25. The **Fusion Heater** (`FusionHeaterBlock`, `FusionHeaterBlockEntity`;
titanium plates, Power Grid magnets, an aluminium fluid tank and an integrated circuit on Mechanical Crafters) takes
helium-3 piped into any side but its top, 1,000 mB. Under a boiler with an engine or whistle to drive, it burns a mB
a second and gives the boiler 4 heat, as much as two superheated blaze burners, so a bucket lasts nearly 17 minutes;
under nothing, or a boiler with nothing to drive, it waits and burns none. Goggles say how long its helium-3 will
last, and its plasma glows pink through its window while it burns.

**A landing to fly** (`RocketEntity`, `RocketPlan.PILOT_LIFT`). After the crossing the rocket arrives 400 blocks over
the ground falling at 40 m/s, and the first player aboard flies it down: W opens the throttle and S closes it, all the
way in a second and a quarter, full throttle being five times the rocket's weight there or the engine's whole thrust
if that's less. Instruments at the right of the screen show height, speed, the burning stage's fuel and the throttle
with a mark where it would hover; the sink rate turns gold, then red with a warning sound, when it's falling too fast
to stop. The crossing keeps back 250 m/s for a landing on the moon and 400 on Earth, several times what the flight
computer burns, so a crew has room to learn. With no player aboard the flight computer lands it as before, at 1.5 m/s.
Touching down faster than 3 m/s crumples the engine's legs (`RocketEngineBlock.CRUMPLED`: its fins drawn buckled), and
faster than 6 m/s hurts the crew too. A crumpled engine won't launch (goggles say so) until 4 Titanium Sheets used on
any part mend it, one each; broken and placed again, it stays crumpled. A rocket out of fuel comes down hard.

**The nose's cone, smooth.** Block models are boxes, turned on one axis at most 45 degrees, so the cone stepped in four
pixels at a time. It's now a mesh Forge's OBJ loader draws (`"loader": "forge:obj"`, as Create draws its flywheel),
written by `tools/gen_obj.py`: a profile turned about the section's axis with eight flats, as the body's, curving in on
the same bowed curve (`RocketSectionBlock.coneWidth` still steps it for the shape) from 46 pixels across to its brass
tip, a ring every two pixels and closer near the tip. Each flat's texture is one flat unrolled at a texel to the pixel
(`nose_cone.png`, 32 by 64): titanium shaded across as the body's flats are, three courses of plate with a rivet by each
end of a seam, brass from 74 pixels up on a lit collar. Minecraft shades a face by the nearest of six directions;
Forge's formula for any normal (`QuadLighter.calculateShade`) gives the same six and everything between, so it's baked
into each vertex's colour (Forge's `vc` OBJ extension) with `shade_quads` off, normals averaged up the curve and kept
per flat round it, and the cone shades smoothly and evenly with the boxes under it. The cone is drawn by the two blocks
up the nose's middle over its core (parts 22 and 31), split at 48 pixels; the cabin stays box-modelled. Those two are
never turned with the nose: a blockstate's turn moves an OBJ's corners and normals but not the colours its shading is
baked into (Forge's `ObjModel` copies them as they are), which would light the east and west flats of a nose facing
east as north and south, and the cone stands on its block's middle and looks the same a quarter turn round, so it needs
no turn (found on the blast furnace's stoves, section 86). The item is a
`forge:composite` of the cabin's boxes and a copy of the mesh with normals and no colours, as items are lit by their
normals. The blast furnace's cones (section 86) come from the same `gen_obj.py`, so both match.

**Fixes found on the way.** A rocket landing with an empty tank crashed the server ("Can't modify the empty stack" in
`RocketEntity.touchDown`), now skipped. Hydrogen becoming a Pressurizer feed of its own broke ammonia (hydrogen piped
in went to the feed, not beside the nitrogen) and the seal gases of gas-filled tubes: the Pressurizer now takes a seal
gas first, then a second feed beside a feed it goes with or over a catalyst it would wait on (`PressurizingRecipe
.waitsOver`), then a feed. Goggles on a hydrogen tank said "surveying" in place of its boil-off: each section now adds
its own notes under the rocket's sums (`RocketPartBlockEntity.addPartNotes`).

**Ponder and quests.** New scenes: "Rockets in stages" (the decoupler and the hydrogen tank: a two-stage rocket stacked,
lit, its booster dropping away), "Landing a rocket" (the engine and the nose, on a regolith floor: throttle, a soft
landing, crumpled legs and mending), and "Boiling with helium-3" (the fusion heater under a boiler with an engine,
piped in steel). The launch in "Flying to the moon" now smokes from the pad's vents and its bell heats. Five quests in
The Moon chapter: Staging, Liquid Hydrogen, Soft Landing (a checkmark), Armalcolite and Fusion Heater, 167 in all; the
trip home's text warns that hydrogen kept for it boils off.

**Tests.** 13 new GameTests: `stagingAndHydrogenSumsAddUp`, `aStagedRocketIsSurveyedStageByStage`,
`aSpentStageFallsAwayInTheClimb`, `aHydrogenTankTakesLiquidHydrogenAndBoilsOff`,
`aCrumpledEngineIsGroundedUntilMendedWithTitanium`, `aCrewFliesTheLandingByHand`, `aRocketOutOfFuelComesDownHard`,
`theFlightComputerLandsItSoftly`, `hydrogenLiquefiesOnlyChilledByLiquidNitrogen`,
`hydrogenIsSqueezedAloneButWaitsForNitrogenOverIron`, `armalcoliteLiesAtTheHeartsOfTheIlmeniteBeds`,
`aBlazingFireDrivesHeliumOutOfMoonDust` and `aFusionHeaterBoilsABoilerOnHelium3`; `FormulaTests` knows armalcolite's
formula. 650 of 650 plain; the companion and FTB Quests runs are in TEST_REPORT.

**Checked in game.** In a dev client joined to a dev server: the smooth nose up close and from afar, on the pad and as
an item, with no model errors in the log; two flights of a two-stage rocket from boarding, through the count, ignition
and lift-off, the booster spent and dropped ("Stage 1 spent and dropped. Stage 2 lit"), to the crossing and a landing
on the moon left at zero throttle, at 53 m/s, which crumpled its legs; the cone drawn in flight, where Create renders
the rocket as a contraption; four noses facing the four ways, whose cones, shot from the same place beside each,
measured the same on every flat; armalcolite's item in a frame beside rutile and ilmenite on a wall of its ore; and the
new Ponder scenes and the launch's vent smoke in Ponder.

Known gaps: the pad's smoke and the plume are the rider's and onlookers' only, as particles are; a spent stage can't be
recovered (Taran's card); a crew that doesn't touch the throttle comes down hard; the cabin still opens to the sky
from inside looking up, as it did.

## 88. Gasoline engines, and a V8 on the off-roader's hood (0.55.0)

Taran on 2026-11-30 at 05:47 UTC: "Can you add gasoline engines and have one visible on the hood of the off-roader?"
Read as: a gasoline engine block beside the diesel engine, and a gasoline engine for the off-roader whose top stands up
through the hood, the diesel staying under a closed one. Two cards went to Taran: how gasoline is made (answered 06:00
UTC, "Naphtha reformed in a Steel Furnace") and what the engine block is like (built on the pick while it waits: 64
RPM, 8,192 su, a redstone signal starts it). Built on 0.53.3, with main's 0.53.4 to 0.54.0 merged in.

**Gasoline** (`Chemical.GASOLINE`, a pale amber; `tools/gen_gasoline.py`). Made by reforming naphtha:
`steel_furnace/naphtha_reforming` takes 250 mB of naphtha over alumina lying in a Steel Furnace's chamber, at Hot or
hotter, for 100 ticks, and gives 225 mB of gasoline and 50 of hydrogen, the alumina wearing an item every 16,000 mB as
it does making ethylene. Naphtha's cracking recipe takes no catalyst, so the two share a feed fluid: of the recipes for
one fluid, `SteelFurnaceRecipe.pick` takes the one whose catalyst lies in the chamber, else one that needs none, else
the first, which waits for its catalyst. With alumina there naphtha reforms; without, it cracks with steam as before.
A hot tube runs any catalyst job at Hot or below with no second fluid, so it reforms naphtha too, 250 mB at a time;
its tooltip and the Steel Furnace's say so. Gasoline's formula is drawn as toluene, the commonest of the aromatics
reforming makes. Tags: `mcremix:gasoline`, `mcremix:naphtha` (the gasoline engine's lesser fuel) and `forge:gasoline`.

**The gasoline engine** (`GasolineEngineBlock`, `GasolineEngineBlockEntity`). The diesel engine's block and block
entity are split into `FuelEngineBlock` and `FuelEngineBlockEntity`, which both engines share: the tank, burning a mB a
tick, stalling dry or overloaded, the moon's oxygen, the goggles and the fuel intake. `EngineFuel` says what each runs
on: diesel, or kerosene at three quarters; gasoline, or naphtha at three quarters.
- 64 RPM with 128 su a RPM (8,192 su), twice the diesel's speed at half its strength, on a mB a tick.
- No crank: a redstone signal (`GasolineEngineBlock.neighborChanged`) is its key. Powered, with fuel and air, its
  starter turns it over for 10 ticks (`START_TICKS`) and it fires, turning the way its fan faces; it runs while the
  signal stays and stops at once when it goes. Stalled with the signal still on, dry, overloaded or out of oxygen, it
  waits 60 ticks (`RETRY_TICKS`), then starts again as soon as it has fuel and air; its goggles count the wait down
  while it has fuel, and say what it needs while it has none.
- Fuel goes in at its top and bottom (`takesFuelFrom`), by pipe or bucket.
- The look: a little air-cooled boxer twin facing its front, on the diesel engine's steel base: a cast aluminium
  crankcase the shaft runs through, a finned cylinder and finned head out of its front and its back, each with a spark
  plug and a red lead, a red tank on top with a brass filler, an air cleaner with a brass filter band and a muffler on
  its left. Its flywheel is a fan, a rim of sixteen bars turned to their places by 22.5° steps with eight vanes across
  it, drawn as the diesel's flywheel is (`FuelEngineRenderer`, which draws either engine's). Textures measured as
  section 83 measures them: each one's darkest 2% is at 0.68 of its mean lightness or lighter (the muffler; the diesel
  engine's body is at 0.65).
- Crafted from two mechanical pistons, a propeller, a fluid tank, redstone and three aluminium plates.
- JEI: `FuelEngineCategory` draws a tab for each engine (the diesel's as before), each fuel with its power.

**The V8** (`car/physics`). Each engine's numbers are an `EngineSpec`: idle, stall and redline, its torque curve,
inertia, final drive, shift points, top speed, thirst and drag. The gearbox, torque converter and tank stay in
`CarSpec`, and `Drivetrain` holds the fitted engine (`CarSim.fitEngine`).

| | Diesel | V8 |
| --- | --- | --- |
| Redline | 4,300 rpm | 6,400 rpm |
| Peak torque | 820 Nm at 3,200 rpm | 700 Nm at 4,300 rpm |
| Final drive | 9.1 | 12 |
| 0 to 60 / 0 to 100 km/h | 3.1 / 7.6 s | 2.8 / 6.0 s |
| After 40 s flat out | 140 km/h | 158 km/h |
| Fuel over those 40 s | 18.9 mB | 34.5 mB |

It weighs what the diesel does (300 kg): one 60 kg lighter went over in 9 of 90 runs at random blocky hills on the
bench, against 3 at the same weight. Those 3 (the diesel's 0) all came from a 30 m run-up into staircases one up per
one along at about 67 km/h, launched and landing on its nose, and the keel set it back on its wheels each time; from
50 and 80 m run-ups it never went over. Braking, cornering and climbing a step are the diesel's.
- Fitted as the diesel is, before the body; the part bit is `OffRoader.GASOLINE` beside `ENGINE`, and a wrench gives
  it back as itself. The item is the Off-Roader V8 (`offroader_gasoline_engine`), made on Mechanical Crafters from two
  gasoline engines, a lead-acid battery, an encased fan and aluminium plates; the diesel's item is now called the
  Off-Roader Diesel Engine.
- On the car (`gen_car_model.gasoline_engine`): two banks in a V under chrome rocker covers and four headers a side,
  all inside the hood, and on the intake a supercharger whose ribbed case stands 0.25 m up through the hood in a brass
  collar, its drive belt down through the hood in front, and a brass scoop on top with its mouth to the wind, 0.5 m
  over the hood in all: big enough to read at a glance from any side, and below the windscreen's top rail from the
  driver's seat, to the right of where the driver looks.
- Its sounds (`tools/gen_car_sounds.py`): a lumpy idle and a howl at the top, two banks of four firing in a V8's
  uneven order over a supercharger's whine, and a starter; the client swaps them in when the engine changes. Lifting
  off over 3,800 rpm, its exhaust pops now and then with a flame.
- One fuel family to a tank. The tank takes the fitted engine's fuels; with none fitted, the kind already in it, or
  either when it is empty (`FuelTank.takes`, `FuelKind` in its save). Poured the wrong kind, it says what it runs on.
  Fitting an engine of the other kind lets the old fuel out, with a splash and a word.

**Ponder and quests.** A scene for the gasoline engine (fuel piped in over its top, the lever, 64 RPM driving a fan,
the signal cut, the moon). The naphtha scene ends on reforming, retitled Cracking and Reforming Naphtha and also on
the gasoline bucket. The off-roader's build scene is on the V8 too, its text naming both engines. Three quests:
Reforming Naphtha and The Gasoline Engine in Crude Oil, and an optional Off-Roader V8 in Off-Road (165 in all).

**Tests.** New: `GasolineTests` (`naphthaOverAluminaIsReformedIntoGasolineAndHydrogen`, with a bare furnace making
nothing and a hot tube reforming too; `aGasolineEngineStartsOnRedstoneAndStopsWhenItGoes`;
`aGasolineEngineRunsWeakerOnNaphthaAndTriesAgainAfterAStall`; `theGasolineRecipesLoad`),
`CarTests.theV8TakesGasolineAndTheDieselLetsItOut` and `MoonTests.aGasolineEngineOnTheMoonStartsOnlyOnPipedOxygen`.
`compoundsShowTheirFormulas` failed on the first run for want of gasoline's formula, and the stall test expected a
countdown where the goggles rightly say it needs fuel; both fixed. With main's 0.53.6 and 0.54.0 merged in, 656 of 656
plain; with 0.53.2 merged in too, as the shared source and the jar in builds hold it, 657 of 657 plain, 664 of 664 with
companions and 657 of 657 with FTB Quests (170 quests). Before those merges: 643 of 643, 650 of 650 and 643 of 643 (165
quests), and with 0.53.2 644 of 644, 651 of 651 and 643 of 644, the one `partFrictionFollowsMaterialAndWeathering`,
whose copper shaft weathered a stage within its ten ticks, the random-tick flake known since 0.27.0.

**Checked in game.** In a dev client: the V8 and the diesel side by side, the V8's blower and scoop standing up through
its hood from the front, the side and above, and from the driver's seat the scoop below the windscreen's top rail and
right of the middle. The V8 driven flat out on the container's software-drawn client: 50 km/h at 2.4 s, 102 at 7.2 s
and 139 at 13.3 s, on 15 mB (the diesel in 0.53.3's check: 99 at 8 s, 137 at 18 s). A gasoline engine on a lever
driving a shaft and an encased fan: flipped on, it turned over and ran at 64 RPM with 8,192 su inside two seconds, the
fan turning at 64; its goggles said it was running on gasoline, then, run dry with the lever still on, that it had
stalled and needed gasoline or naphtha, and with a bucket poured in it ran again at once, its wait long over. Both
Ponder scenes played through, the reforming step with its alumina, and JEI showed the Gasoline Engine tab with both
fuels and the V8's Mechanical Crafting recipe. JEI's engine pages ran their last two lines past the page's edge (the
diesel's too, from before): they are now "1 mB/t: 50s a bucket" and "Redstone starts it".

Known gaps: the engine's fan moves no air; fuel let out of a car's tank for an engine of the other kind is gone, not
spilled. The engine-block card is still open, and so are the width card and the rims question.

## 89. The vapour line solid (0.55.1)

Taran asked "Can you make the pipe that comes off of the tops of distillation columns solid?", then "I meant solid so
you can't walk through it." That pipe is the steel condenser's vapour line, up the column's side from the condenser and
over into its top section. Since 0.32.0 the condenser's renderer drew it with nothing in the world there, so you walked
through it, and through its bend on the column's top. The aluminium air column has no vapour line, and the glass lab's
pieces were solid already.

**Laid as blocks.** The condenser now lays its line as blocks, `mcremix:vapour_line` (`column/VapourLineBlock`), in
every block of its run that is open: air, or anything a placed block would replace (snow, grass, vines) but a liquid.
Each is as solid as the pipe and flanges it draws and no more, so you bump into it and stand on it, and can't build
into it. A block of line draws itself with the models the renderer used (`steel_condenser/vapour_line` and
`vapour_elbow`; a bend turned by `facing` as the renderer turns it, fresh or `rusted` as its condenser); the renderer
now draws only the pieces where something else stands, as it drew the whole line before, or that are not laid yet.
Where the line runs is `VapourLine.run`, which both use: straight up through the block over the condenser for each
section above the bottom one, a bend over the condenser a block above the column's top, turning to the column, and a
bend over the column's top, turning back and down into it.

**Kept in step.** Every server tick a condenser works out its run (`SteelCondenserBlockEntity.lineRun`). When the run
has moved, or every 20 ticks, it lays what is open, sets each block of line to its piece and look, and takes up the
blocks of its last run that no condenser's run passes through any more (`VapourLine.lay`). A piece is never laid into
anyone standing where it goes (a player, a mob, an armor stand: `Level.isUnobstructed`); it goes in on a later go, once
they have moved. When a block of a column comes or goes, the column forms again, and for a tick each of its blocks
stands as a column a block high (`ColumnSectionBlockEntity.forming`); once formed, it has yet to look for its
condenser. Until it has, nothing is laid or taken up (`Run.sure`), and while it forms, every block of line over the
condenser counts as its (`Run.unknown`), so growing or shrinking a column never takes the line up to lay it again.
Taken away by any means, a condenser takes its
line up with it (`SteelCondenserBlock.onRemove`, `VapourLine.clear`). A block of line through which no condenser runs
goes by itself two ticks after it is placed or anything beside it changes, and on random ticks (`VapourLineBlock.tick`),
so none is left floating if its condenser goes some way nothing sees. The owner of a block of line is found from the
block itself (`VapourLine.owner`): a straight length or the bend over the condenser stands straight over it, the bend
over the column a block along its arm, so nothing about the line is saved.

**Using it.** It has no item. Mined, it mines its condenser as its miner would mine it (as the Arc Furnace's parts do,
and Create's large water wheel), through the player's own breaking (`ServerPlayerGameMode.destroyBlock`): the condenser
drops as it would for their tool, enchantments and all, and where they may not break it (a claim over it, adventure
mode) only the block mined goes, and the condenser lays it again. Picked, it gives the condenser; sneaking with a wrench
picks the condenser up from it. A section of the column placed on the bend over the column's top goes in its place, so
a column still grows upward, and the line moves up with the top; nothing else goes in place of any of it, an aluminium
section included. It mines as steel does, with a pickaxe,
lets light through, can't be pushed by a piston, and is left where it is by a contraption, which counts it as air: the
condenser lays it again wherever it lands. An explosion that takes a block of it takes nothing else, and the condenser
lays it again.

**Review.** One round (medium), seven finds; five fixed by four changes, each with a test, and the three tests failed
before the fixes. A condenser
ticking before its column took a column forming again for one a block high and laid its line that short for a tick,
taking the rest up under anyone standing on it, then laid it all again: the run is now unknown while the column forms
(`aVapourLineHoldsWhileItsColumnFormsAgain`). A piece could be laid into someone standing where it goes, a player on
the column's top when it grows: it now waits for them to move (in `aVapourLineGoesRoundWhatStandsInItsWay`, with an
armor stand). Mining the line broke the condenser with `Level.destroyBlock`, past a claim over the condenser and without
the tool's enchantments: it is now mined through the player's own breaking (in `miningAVapourLineMinesItsCondenser`,
with a claim cancelling the condenser's break). An aluminium section could go in place of the bend over a steel column,
since it is a column section too: only a section of the column's own kind goes there now (the same test). Left as they
are: a pipe no longer goes on a one-wide steel column's top while the bend is there, but a steel column gathers no
trace there for a pipe to draw (only liquid air has one, in the air column); and two condensers whose runs cross would
each set the block where they cross to their own piece every second, which takes a column built through another's
line.

**Tests.** Four GameTests in `ColumnTests`. `aCondenserLaysItsVapourLineAsSolidPipe`: a condenser serving a column
three high lays two straight lengths and the two bends, each solid where its pipe is and open beside it, turned the
right way; a section put on the column's top goes in the bend's place and the line moves up; taken off, the line comes
back down; with the condenser gone, so is the line. `aVapourLineGoesRoundWhatStandsInItsWay`: stone in its way stays
and an armor stand on the column's top keeps the bend out, both filled in once gone; a stray block of line goes by
itself. `aVapourLineHoldsWhileItsColumnFormsAgain`: with the condenser placed first, so that it ticks first, the line
stays as it was for the ten ticks after a section comes off, then comes down. `miningAVapourLineMinesItsCondenser`:
picking gives the condenser; stone, a condenser, a steel section and an aluminium section can't go in place of a bend
but where they may; a pickaxe mining the line drops the condenser once and the line goes; under a claim on the
condenser only the block mined goes and is laid again; a wrench puts the condenser in hand.

**Checked in game.** On a dev server with a client: three steel columns four high side by side, one with barriers where
its line runs so that the renderer draws it, one rusted. The laid line looks as the drawn one, fresh and rusted. A
player walking into the line from the side stopped against the flange at its foot (x 2.11, the flange's edge 13/16 of
the way across plus half a player); dropped onto either bend, they stood on it, 12/16 of the way up its block. Pictures
in `builds/screenshots/0.55.1`.

## 90. Lab glass carried with what it holds, and a flask (0.56.0)

Taran asked on 2026-11-30 at 07:22 UTC: "Can you add the ability to hold flasks with their contents in your inventory
and the ability to place and take them out of lab benches?" There is no bench block: Taran's card of 2026-11-15 kept
the glass lab to the glassware, and "the bench" in the design and Ponder is the hot tube, settling flask, separating
funnel and reflux flask. So this is built on Claude's reading (`flask-carry-cards.md` in project memory): every piece
of glassware keeps what it holds when it is picked up and carries on when it is set down, and a new hand flask carries
part-bucket cuts, which no bucket can lift. A card asks Taran whether a bench block is wanted as well. It was built on
0.53.5, merged with main up to 0.55.1 (the blast furnace's cones, the rocket's upgrades, the gasoline engine and the
vapour line) and numbered 0.56.0.

**Keeping what it holds** (`KeepsContents`, `LabGlassBlock.getDrops`, `LabGlassItem`). The round flask, cow receiver,
coil condenser, hot tube, settling flask and separating funnel each say what they hold as a part of their save
(`kept()`: the round flask's tanks, batch, reflux and what it owes; the receiver's four flasks and vent; the condenser's
water and warm water; bench glass's tanks and progress, the hot tube's catalyst and wear, the settling flask's
settled items), or nothing when empty. `getDrops` puts that under the item's `BlockEntityTag`, which vanilla loads
into the piece when it is set down, along with the receiver's turn under `BlockStateTag`; an empty piece drops a plain
item that stacks with new ones. Drops are worked out before the piece is removed on every path that keeps them (a
player's harvest, Create's drills and wrench, explosions), and a piece that goes whole is marked so that bench glass's
`onRemove` doesn't also drop its items loose; a player's break marks it in `onDestroyedByPlayer`, before the removal.
The mark is cleared each tick, so drops worked out for a piece that stays can't hold back its items later. A cracked
piece's loot table still drops nothing, and its items drop loose as before. `LabGlassItem` lists what an item keeps
(liquids, then items, then "Part-way through a batch") and stacks to 1 while it keeps anything.

**Drawn inside** (`LabGlassItemRenderer`, `LabGlassRenderer.draw` and `poolsOf`). Lab glass items and the flask are
drawn by Create's custom item renderer: what the item keeps is loaded into a block entity of its piece standing
nowhere (cached by the item's tag, 64 at most), whose pools are drawn exactly as the piece's renderer draws them set
down, then the glass model over them so the liquid shows through it.

**The flask** (`FlaskItem`, `tools/gen_flasks.py`). A glass bottle stoppered with any wooden button: a small bottle with
a cork, holding up to 1,000 mB of one liquid, any amount, under the item's `Fluid` tag (none when empty, so empties
stack to 16; a filled one stacks to 1 and is called "Flask of ..."). Its glass is the lab's a little less clear (each
pixel's alpha + 28, `flask_glass.png`), as an empty one in the lab's own glass was a cork floating over nothing in a
slot or the hand; its cork sits on the neck's mouth, where the neck's top face is left out, since a cork down inside
the neck was cut away by the neck's glass, drawn first. It takes what lab glass takes:
no gas and nothing past Hot. It is a Forge fluid container (`IFluidHandlerItem`) that changes only a stack of one, so
Create's spout fills one flask of a stack and its item drain empties one. Used on lab glass it pours in what fits first
(`LabGlass.useContainer`), so a part-full flask tops up the glass rather than itself; failing that it takes as a bucket
would, a whole cut from the cow receiver's flask on the side clicked. On anything else that holds fluids, a flask
holding something pours what fits before the block has its turn (`onItemUseFirst`), since Create's basins and tanks
take a container's whole fill or none. Nothing poured, the block handles it by its own rules: Create's fill it from
what they hold, and an item drain, which takes nothing in by pipe, empties it whole. Anything that doesn't handle it
is poured into or taken from through the side clicked, as a pipe there would. Sneaking, used on nothing that holds
fluids, it is tipped out. Its tooltip shows its liquid's structural formula, as a bucket's does.

**Text.** The round flask's and cow receiver's tooltips say pieces keep what they hold and a flask takes any amount;
the still's Ponder scene has two new boxes, a flask taking the 100 mB acetone cut and a piece keeping what it holds
when mined, and the glass lab chapter has an optional "Flasks" quest after "Splitting Wood Spirit" (171 quests with
main's).

**Review.** One round found one fault: the flask took from anything holding fluids before the block's turn, so on the
side of a Create item drain holding the same liquid it drank from the drain rather than being emptied into it, as a
bucket is. It now only pours first, leaving taking to the block's own rules; `aFlaskPoursWhatFitsBeforeItTakes` checks
it.

**Tests** (`LabCarryTests`, 7 new): a round flask mined whole keeps its wood spirit and vinegar and sets down holding
them, an empty one stacking with new ones; a still's round flask picked up mid-batch and set back carries on, the
bucket coming over whole; a hot tube keeps its catalyst and a settling flask what settled, mined, drilled or wrenched,
nothing dropped loose, and a cracked one leaves its naphthalene; a cow receiver keeps its cuts and turn, a condenser its
water; one flask of two takes a 300 mB cut whole from the side clicked and pours it into a round flask, named for it,
stacking to 1 and showing methanol's formula; a flask pours what fits into a basin before it takes, and an item drain
empties it; Create's spout fills one of a stack and its drain empties it, it holds no gas, nothing past Hot and no
second liquid, sneaking tips it out, and the recipe makes one. 667 of 667 plain, 674 of 674 with companions and 667 of
667 with FTB Quests (171 quests; one earlier quests run lost `moltenSodiumMeetingWaterGoesOffWithABangAndAFire`, its
explosion's fire a roll, untouched here); with 0.53.2 merged in, as the shared source holds it, 668 of 668 plain,
675 of 675 with companions and 668 of 668 with FTB Quests.

**Checked in game.** A dev server driven over RCON and a client joined to it. Filled flasks and kept pieces in the
hotbar, the hand, item frames and on the ground show what they hold; their tooltips list it (the flask of methanol with
its formula). In survival, an empty flask, one of 8, took the receiver's 100 mB acetone cut from the side clicked into
a new slot, a flask of 300 mB methanol poured it all into an empty round flask, and a kept round flask set down held
its wood spirit and vinegar, then mined came back whole into the inventory. The flask's first look, in the lab's own
glass with its cork down in the neck, read badly in the hand (see above), so it was redrawn and looked at again.
Pictures in `builds/screenshots/0.56.0`.

Known gaps: the flask doesn't scoop from or pour into the world, by design; a flask used on another mod's block that
handles fluid items in its own way follows that block's rules. The bench-block card is still open.

## 91. Eight more dye colours, plum and orchid, and the colours in vanilla's tabs (0.58.0)

Taran asked on 2026-11-30 at 14:34 UTC: "Can you add 8 more colors?", and at 14:36 UTC: "Put them in the colored
blocks creative tab instead of the mod's tab." A card offered two sets of eight, Claude's pick (ochre, tan, sienna,
coral, teal, aqua, forest green, sage) or gold, cream, scarlet, coral, cerulean, sky, plum and orchid, and Taran
answered at 14:51 UTC: "Can you build your pick and also replace mauve and rose with plum and orchid?" Claude's
readings (`more-colours-cards.md` in project memory): mauve's slot, recipe and tile become plum's, and rose's tile
orchid's; lilac stays plum and white, orchid is plum and pink as vanilla's magenta is purple and pink, and maroon has no
pale shade any more; every new-colour block, the first eight's too, goes in vanilla's tabs only. Built on main at
0.56.0 and numbered 0.58.0, as the gasoline engine's V6 thread holds 0.57.0.

**The colours** (`NewColour`, `tools/gen_colours.py`). Sixteen now, DyeColor ids 16 to 31: plum `5E2A55`, lilac,
indigo, periwinkle, malachite green, mint, maroon, orchid `D47CCB`, ochre `C8952C`, tan `D8BC90`, sienna `C0603F`,
coral `F59A80`, teal `1F7A7A`, aqua `5CC8C4`, forest green `2E5E34` and sage `A3B88E`. Every pair of the 32 is at least
0.076 apart in OKLab (cyan and malachite green, already that close; orchid was nudged from `D782C8`, 0.075 from pink).
Each one's firework, sign text and map colours are worked out from its own as the first eight's were (the firework
colour a step darker, all 32 different, as DyeColor looks colours up by it), and its map banner shows its nearest
vanilla colour's flag: plum's is purple's now, where mauve's was magenta's. 32 is the most there can be: a sheep keeps
its colour in four bits and `SheepMixin` adds a fifth, which ids 16 to 31 just fill.

**Recipes.** Plum keeps mauve's aniline and bleach (`mixing/plum_dye`, in `tools/gen_dyes.py`). The four new base dyes
each come from one thing the mod already makes (`gen_dye_recipes`): ochre is bog iron milled, two and a quarter dye a
piece (`milling/ochre_dye`; the crushing wheels take it too, as they take any milling recipe); sienna is ochre fired at
Hot for 10 seconds (`firing/sienna_dye`), as raw sienna is burnt; teal is verdigris, a copper ingot and 250 mB of
vinegar aired 20 seconds in an open basin into four (`airing/teal_dye`); forest green is naphthol green, two naphthol,
sodium nitrite and 250 mB of ferric chloride mixed into eight (`mixing/forest_green_dye`). Each pale shade is its base
and white dye, two from the pair, and orchid plum and pink dye (`MIXED`); vanilla's wool, carpet and bed dyeing recipes
are written again to take all 32.

**Looks.** As before, every texture is vanilla's or Create's own recoloured in OKLab from the nearest vanilla colour
(`SOURCE`: plum from purple now, orchid from magenta). That carried each source's offset from its dye over, and on
terracotta, where vanilla strays furthest from its dyes, it made five of the new ones others' (plum's brown, coral's
orange's at 0.016, aqua's mint's, tan's and sage's light grey's) and clipped ochre's. So the 0.58.0 colours'
terracottas have their own mean colours (`TERRACOTTA`, `recolour(mean=)`): each at its dye's hue, with its source's
drop in lightness and share of chroma, nudged to at least 0.057 from every other terracotta (vanilla's closest two,
magenta and pink, are 0.047 apart). Ochre and sienna dye are drawn as a heap of ground earth, from vanilla's brown dye;
teal and forest green as crystals, as the coal tar dyes are; the pale shades and orchid in vanilla's mixed-dye shape.
Eight new encaustic figures: ochre a Maltese cross in a ring, tan an octagon with a dot where four meet, sienna a
sunburst of sixteen rays, coral four tulips round a lozenge, teal ripples, aqua a four-pointed star, forest green a
pinwheel of leaves and sage a trellis; plum keeps mauve's quatrefoil and orchid rose's roundel. `gen_assets.py`'s
`clean` now empties `assets/create` and `assets/minecraft` too, where every file is a colour's (Create's dyed blocks,
beds' and shulker boxes' entity textures, and the furnace's name), so mauve's and rose's files don't linger.

**Creative tabs** (`Colours.fillTabs`, `TAB_ORDER`; `ModCreativeTab.shown`, `Colours.isColourItem`). The new colours'
things are in vanilla's tabs only, every kind laid out in `TAB_ORDER`: vanilla's order from white round to pink, with
each new colour after the one before it (tan, ochre and sienna after brown, maroon after red, coral after orange, sage
after lime, forest green, malachite green and mint after green, teal and aqua after cyan, periwinkle after light blue,
indigo after blue, plum and lilac after purple, orchid after magenta). Blocks go in Colored Blocks, beds, banners,
candles and shulker boxes in Functional Blocks as well, as vanilla's are, dyes in Ingredients, and all of them in the
search tab; this mod's tab leaves them out. Where another mod takes a vanilla colour out of a tab, ours follow the one
before it. Create's dyed blocks in the new colours stay in Create's tab, as Create lists them.

**Text.** The dye works' Ponder says plum. Quest book (174 quests): the dyes chapter's Mauve quest is Plum, its pale
shades quest names orchid, and a Forest Green quest follows sulfuric acid and the diazo salts; the decor chapter has
"Ochre and Sienna" (after the mill and bloom iron) and "Teal" (after the wood spirit cuts, for vinegar), and its
encaustic tiles quest asks for an ochre tile, after the earth quest. Three quests were moved so that no dependency lines
cross.

**Tests** (`ColourTests`, 1 new): `theNewColoursJoinVanillasList` counts 32; the pale shades test mixes all seven pale
shades from their base and white, orchid from plum and pink, finds no pale maroon, and checks each of the eight base
dyes comes from its one recipe; `theNewColoursAreInVanillasTabsAmongVanillasColours` builds Colored Blocks, Functional
Blocks and Ingredients as the game does and finds all 32 of every kind in `TAB_ORDER`'s order, the new ones in the
search tab, and none in this mod's tab, which still has its kiln. The rest now dye plum and orchid where they dyed
mauve and rose, the sheep test turns the last colour (sage, id 31, every packed bit set) back to red, and a plum banner
shows on maps as purple's flag.

**Old worlds.** Mauve and rose blocks in a world made before 0.58.0 are gone, and sheep of the new ids take the new
colours. Every world so far is a test world (Taran, 2026-11-28), so nothing carries them over.

## 92. White lines round lab glass (0.58.1)

Taran asked on 2026-11-30 at 14:41 UTC: "Can you add white lines around glassware to highlight its shape?" Since 0.51.0
lab glass has been nearly clear (its body lets through 93% of the light), which shows what is in it, but a piece's shape
hardly showed: a face that names no UV shows the part of the texture its place on the block covers, so the bright line
round the texture's edge reached only faces lying on the block's own edges, and most of a flask's faces showed none.

**The lines** (`lab_glass_texture`, `glass_frames` in `tools/gen_assets.py`). The texture is now clear glass inside a
white line a pixel wide round all four edges (alpha 150 along the top and left, 115 along the bottom and right; the
body as before, alpha 18), with no streaks. `glass_frames` runs on each piece's elements after `drop_hidden_faces`, and
on the hand flask's (`gen_flasks.model`). It takes the glass faces lying in each plane together, less what other boxes
cover there, cuts what is left into a grid at every edge, and runs the cells together into pieces, each a flat element
with one face. Each piece's UV is chosen edge by edge: an edge that is an edge of the glass takes the texture's line
there (its first column or row, or its last), an edge that runs on into more glass takes the texture's middle, and a
piece with a line at both ends, or too wide for the texture, is halved until each part fits (`frame_spans`). So every
edge of a piece's shape has one white line a pixel wide on the face beside it, however big the face, and the seams
between the boxes a piece is built from have none. A box standing on a face (the neck on a flask's shoulder, the cork
on the flask) has the face cut away under it with no line round the hole, as its own sides draw the crease; where glass
runs into glass (the cow receiver's arms into its hub, the glass column through its collars) the smaller box draws the
line where they meet, so the column reads as one tube; what is not glass (the stand's iron, the coil, the thermometer,
the stopper) covers glass without drawing round it. The one turned box, the condenser leaning off a still head, is
lined on its own. The pieces are unshaded (`shade: false`), so the lines are white on every side, as a highlight is,
rather than grey on the shaded sides. Cracked glass keeps its cracks where a face can show them: they run in from each
corner of the texture and out from its middle, since a face shows only those parts of it. The lab models went from 3
to 10 elements to between 28 (the hot tube) and 239 (the cow receiver), and the flask's from 4 to 65; every glass
element is now one flat face. No Java changed.

**Checked** with `tools/gen_assets.py` run twice (the second run changed nothing), the GameTests (669 of 669 plain, 676
of 676 with companions, 669 of 669 with FTB Quests, merged with 0.58.0), and in a dev client: each of the nine pieces
shot alone from the same camera with 0.56.0's assets and with these, the hotbar's icons, three cracked pieces, and the
still in Ponder's "Distilling in the glass lab" scene before and after. The lines land on the glass's edges in every
piece, necks, arms and collars included. Pictures in `builds/screenshots/0.58.1`.

## 93. Lab benches, glass lifted out by hand, and no glass without Silk Touch (0.59.0)

Taran answered 0.56.0's bench card on 2026-11-30 at 14:11 UTC with "No, the glassware is the bench", then asked at
14:43: "Can you make it so that you can pick up flasks by right clicking with an empty hand and the bench is left
behind?", at 14:44: "Also breaking glassware without silk touch should have it not drop the glass item." and at 14:47:
"Add a bench block that holds glassware. It should have a base that's textured like andesite casing unless it's placed
on top of another bench." Read together: the bench is the black retort rod every piece was drawn on, now a block of its
own that glass goes into and is lifted out of. Built on main at 0.56.0 with 0.53.2 (abc583d), then merged with 0.58.0
(83d7c005) and 0.58.1 (f5bd24eb), whose white lines the glass models keep.

**The lab bench** (`LabBenchBlock`). The rod up the back corner with a clamp, on a plate of Create's andesite casing
(`base`) unless a bench is under it. A bench is an empty lab bench or lab glass standing in one, so stacked benches,
empty or holding glass, make one rod with one base at the bottom. An empty bench is picked as a whole block
(`getShape`), so glass aimed anywhere at it goes in rather than past its thin rod onto what is behind, and collides as
the rod (2 px, a little thicker than drawn) and the plate (`getCollisionShape`); it is solid to fluids, never pathed
through, lets skylight down, and needs a pickaxe as iron bars do. Recipe: two iron nuggets over andesite alloy. A
sneaking wrench picks it up as it does Create's parts.

**Glass in a bench** (`LabGlassBlock.BENCH` and `BASE`). Every piece has two more states, `bench` and `base`, so glass
in a bench is one block, and a piece works in a bench exactly as alone: its heat comes from what is under the bench, and
rain falls past an empty bench on a stack of glass (`LabGlass.wet`) since a rod is no roof. A bench lets lab glass
replace it (`canBeReplaced` for lab glass items only), so a piece clicked onto a bench's side or top goes into it;
`getStateForPlacement` is `final` in `LabGlassBlock`, each piece's own facing coming from `placedState`, with `bench`
set when it replaces a bench and `base` from what is under it, kept up by `updateShape`. A coil condenser clicked onto a
bench stands up facing down, onto what is under it, as the bench's face is nothing to serve. Shapes: each piece's glass
(`glassShape`, the rods taken out of every one) and, in a bench, the bench's (`getShape` is `final`).

**Lifting out** (`LabGlassBlock.lift`). Right-clicked with an empty main hand, not sneaking, a piece that is not cracked
comes away whole into the hand, holding what it holds as Silk Touch or a wrench takes it (`whole`, the 0.56.0
`KeepsContents` save), and its bench, if it stood in one, stays (`emptied`); on its own it leaves nothing. It needs
building rights and posts Forge's break event first, so claims hold. Pieces with their own empty-hand use give that
first: the hot tube its catalyst and the settling flask what settled, a second click lifting them; sneaking still tips a
piece out. The cow receiver turned by hand: a wrench turns it now (`onWrenched`), and a redstone pulse as before. A
sneaking wrench takes any piece whole into the inventory and leaves its bench (`onSneakWrenched`).

**No glass without Silk Touch.** Each piece's loot table drops it only to Silk Touch, never cracked, and, in a bench,
drops the bench as well (`lab_glass_loot`). A player breaking a piece without Silk Touch spills what it held, items
dropping loose and liquids running out a source a bucket, as a cracked piece does; in a bench the glass alone breaks
(`breakGlass`: the breaking sound and shards, the bench put back in its place, and `onDestroyedByPlayer` returns false
so no loot is rolled), and what it held runs down beside the bench (`LabGlass.spillSpots`). With Silk Touch, in a bench,
the piece drops whole and the bench stays. A drill or an explosion breaking glass in a bench drops the bench's item and
no glass.

**Models** (`tools/gen_assets.py`: `retort_rod`, `bench_parts`, `bench_base`, `lab_glass_loot`). The rod and its clamp
came out of the glass models into `models/block/lab_bench/`, one part per piece with its clamp at the piece's height
(the separating funnel's ring with it), and the casing plate (`lab_bench/base`, Create's `andesite_casing`). Every
piece's blockstate is now multipart: its glass as before, its bench part when `bench`, and the plate when `bench` and
`base`; the coil condenser's part follows its shape. The rod has no underside, standing either on the plate, whose
underside would share its plane, or on the rod of the bench below. The bench item is the empty bench on its plate.

**Text.** The Lab Bench's name and tooltip; the round flask's lab glass line (an empty hand lifts a piece whole; mined
without Silk Touch it gives no glass) and the cow receiver's (a wrench turns it); a new Ponder scene, "Lab benches"
(`lab/benches`, on the Lab Bench and the round flask): a flask clicked into a bench, a bench stacked on it without a
base, the flask lifted out, and a red box on what mining without Silk Touch does. The still and the other lab scene
stand their glass in benches, the still's three pieces on one rod; the still scene says a wrench turns the receiver and
an empty hand lifts a piece, and the other lab scene is called "Beyond the still", as "The bench glassware" now reads as
the bench. The glass lab quests say glass stands in benches or alone, and that mining without Silk Touch shatters it.

**Tests** (`LabBenchTests`, 5 new). `benchesStackAndOnlyTheBottomOneKeepsItsBase`: a bench on the floor has its base and
one set on it none; a round flask clicked onto the upper bench's side and a settling flask onto the lower's go into
them, the upper keeping no base over glass in a bench; a bench set on the flask has no base, and a coil condenser
clicked onto its side stands in it facing down, onto the flask; the settling flask lifted out leaves its bench, which
mined with a pickaxe drops itself, and the bench above then has its base. `anEmptyHandLiftsGlassOutAndLeavesTheBench`: a
round flask holding a bucket of wood spirit comes out of its bench into the empty hand, keeping it, the bench left on
its base and nothing dropped or spilled; clicked back, it goes in holding its wood spirit; a flask on its own lifts out
leaving nothing; a cracked one does not lift; a sneaking wrench takes a cow receiver with its acetone cut into the
inventory and leaves its bench. `benchGlassGivesWhatItHoldsBeforeItLifts`: a hot tube's copper mesh and a settling
flask's 2 naphthalene come out first, a second click lifting each. `glassBrokenWithoutSilkTouchGivesNoGlass`: a flask
mined with a pickaxe drops nothing and spills its water where it stood; in a bench, broken by hand, it drops nothing,
leaves the bench and its water runs down beside it; Silk Touch takes a flask whole, holding its water, and leaves the
bench; a drill breaks a flask in a bench to just the bench's item; an empty glass column broken by hand drops nothing.
`aCrackedFlaskInABenchShattersAndLeavesTheBench`: five seconds after cracking, the flask shatters, leaving the bench,
its water beside it and no glass. Changed: `LabCarryTests` takes pieces whole with Silk Touch (the round flask, the hot
tube) or lifts them by hand (the still's flask mid-batch, the cow receiver, the coil condenser), and a drill now
shatters a settling flask, leaving its 2 naphthalene loose; `GlassLabTests` turns the cow receiver with a wrench
(`aCowReceiverTurnsByWrenchOrPulse`) and finds the bench's recipe. Before the merge, 673 of 673 plain, 680 of 680 with
companions and 673 of 673 with FTB Quests (171 quests); merged with 0.58.0 and 0.58.1, 674 of 674 plain, 681 of 681 with
companions and 674 of 674 with FTB Quests (174 quests).

**Review.** One round, over the whole change, found one fault: a coil condenser clicked onto a bench's side faced away
from the player, serving the block behind the bench, so standing one over a reflux flask in benches needed the rod's
2-pixel top clicked. Clicked onto a bench, it now stands up facing down. Found on the way and fixed before the first
run: liquids from glass breaking in a bench were lost, the bench leaving no room to spill into, and now run down beside
it; an empty bench on a stack of glass kept the rain off it.

**Checked in game.** A dev server driven over RCON and a client joined to it, in survival. Every piece stood in a bench
on its casing base, the still's three on one rod over a campfire, and benches stacked two high on one base. An empty
hand lifted a round flask out into the hand, the bench staying on its base, and clicked back it went in again; a flask
broken by hand left its bench and dropped nothing. A flask aimed at an empty bench's middle at first missed its thin rod
and plate and went down on the block behind, so an empty bench now picks as a whole block (above); after that, a flask
aimed at a bench's middle went into it, and a glass column into the upper of two stacked benches, without a base. The
Lab Benches Ponder scene plays through with its four lines. With 0.58.0 and 0.58.1 merged in, the row and the still were
looked at again: glass in benches shows 0.58.1's white lines, the rod and clamp beside it. Pictures in
`builds/screenshots/0.59.0`.

Known gaps: liquids in glass broken by a drill or an explosion are lost rather than spilled (a player's break and a
crack spill them); the glass recipes keep their iron nugget, though the rod is now the bench's; seen from below, a
bench's base shares the plane of the floor-level ends of glass in it (a column, a still head, the funnel's stem, a
condenser, the hot tube's leg), so they can flicker there, which shows only over a block that isn't full.

## 94. A V6 with moving parts, sunk into the off-roader's hood, and the diesel opened up (0.61.0)

Taran on 2026-11-30 at 13:50 UTC: "Can you make the gasoline engine a v6 in Create style and make it look similar
when it's in the off-roader with moving parts? Also put the engine in the off-roader deeper into the hood so it doesn't
block the front view." And at 13:52 UTC: "Can you make the diesel engine look cooler?", with a card on how, answered
at 14:09 UTC: "Open it up, parts moving". Read as: the gasoline engine block becomes a V6 whose parts move, the car's V8
becomes that same V6 sitting down in a well in the hood with its parts moving, and the diesel engine's crankcase comes
off so its crank, rod and piston work in the open, in its dark steel (no yellow or green, its flywheel as it was).
What the engines do is unchanged: their speed, strength and fuel, and the car's numbers (`EngineSpec.GASOLINE`). Built
as 0.57.0 on main at 0.56.0 with 0.53.2; 0.58.0, 0.58.1 and 0.59.0 landed first and 0.60.0 was claimed, so it was
merged with main at 0.59.0 and landed as 0.61.0.

**Moving parts** (`client/EngineParts`, `client/FuelEngineVisual`, `client/FuelEngineRenderer`). The shaft and
flywheel turn as any of Create's kinetic parts do; everything else that moves follows the shaft's angle each frame.
`EngineParts.place` gives each part's model and pose from the block's corner: with Flywheel on, `FuelEngineVisual`
keeps a turning instance for the shaft and flywheel and a transformed instance for each part, moved every frame;
without it (Ponder, or Flywheel off) the renderer draws them; JEI's engine pages draw them too (`Scene.part`). The
model's crank runs toward the engine's right, which for an engine facing south or west is its axis' negative end, so
there the angle turns the other way. Checked in game: cams and crank both clockwise, the cams at half the pace, on an
engine facing east and one facing south.

**The V6 block** (`tools/gen_gasoline.py`). A V6 as Create would build one: an andesite crankcase on the diesel's
steel base, two banks of three cylinders leaning out to its front and back in a 90 degree V (the back bank a pixel
along, as a real V6's is), the intake between them with its brass filler on top, copper headers down each side into a
muffler under its left end, a belt round the crank's pulley and the two cams' at its left end, and a brass flywheel at
its right. A brass piston pumps in and out of each cylinder's sleeve (a 1.1 px throw on a 3.5 px rod, so they linger
at the bottom and dart over the top), on three crankpins a third of a turn apart, each shared by a cylinder in each
bank, and the cam pulleys turn at half the crank's speed. The old twin's eight textures are gone; the new ones' darkest
2% is at 0.67 of their mean lightness or lighter (the muffler), the rest 0.80 to 0.89. Crafted from three mechanical
pistons, a belt connector, a fluid tank, redstone and three aluminium plates.

**The diesel opened up** (`tools/gen_oil.py`). The closed crankcase is gone: on the base a bed carries the finned
cylinder at the front, its back open where the piston slides out, and two narrow pedestals with the main bearings
either side of the crank, which turns in the open: two spoked discs with counterweights and a polished pin, a rod and
a piston (a 1.5 px throw on a 3 px rod; the first try, 2 and 4.25, put the piston's crown through the cylinder head at
the top of its stroke, seen on JEI's page). Behind the crank the fuel tank, the governor's gearbox on it and a fuel line
over to the injector. The governor's spindle turns with the crank and its two balls swing out from 15 degrees standing
to 50 at 32 RPM; the rain cap on the stack kicks up 50 degrees with each puff of smoke (every 7 ticks,
`DieselEngineBlockEntity.PUFF_TICKS`) and falls back, and lies still while the engine is only cranked. Dark and polished
steel (the new textures' darkest 2% at 0.68 and 0.76 of their mean); the flywheel is as it was.

**The car's V6** (`tools/gen_car_model.py`, `OffRoaderRenderer`). The V8, its blower and its scoop are gone: the
car's gasoline engine is the block's own model at 0.8 of its size, its crank along the car with the belt to the front,
its pictures copied from the block's a texel to a pixel. It sits in a well cut in the hood (`hood_open`, 0.8 m wide
and 0.86 m long, with a pan under it), its top at the hood's, so nothing stands up in the driver's view; the diesel's
hood stays closed (`hood`). Engine mounts down to the frame, the radiator with a fan on the crank's nose, and the
gearbox behind. Its pistons and cam pulleys move as the block's do, on a crank that, while the engine runs, turns at a
pace the eye can follow: 0.8 + rpm / 2,000 turns a second, not the engine's real speed (`OffRoader.crank`). The Off-
Roader V6 item is a 3D model of it, made on Mechanical Crafters from one gasoline engine (two before), an encased fan,
a lead-acid battery and aluminium plates. Its sounds (`tools/gen_car_sounds.py`) are a V6's: two banks of three
firing unevenly (at 0, 90, 240, 330, 480 and 570 degrees of the 720), a lope at idle, no supercharger whine.

**Ponder and quests.** The engines' scenes open on what they are now ("a V6, its six pistons out where you can watch
them"; "one cylinder, its crank in plain sight"), and the off-roader's scenes name the V6. The Off-Roader V6 quest
("Pistons in plain sight") replaces the V8's; 174 quests, as on main.

**Tests.** `CarTests.theV6TakesGasolineAndTheDieselLetsItOut` (renamed) and `GasolineTests.theGasolineRecipesLoad`,
which now checks the belt in the engine's recipe and the one gasoline engine in the V6's. `tools/gen_oil.py` checks,
each time it runs, that the diesel's piston crown stays in its bore all the way round (it fails on the first try's
numbers). Merged with main at 0.59.0, in fresh test worlds, 674 of 674 plain, 681 of 681 with companions and
674 of 674 with FTB Quests (174 quests), as 0.59.0 had them.

**Checked in game.** In a dev client joined to a dev server, on Flywheel's instancing backend: four V6s on levers,
one facing each way, and four diesels, one each way, cranked by creative motors taken away once they caught, all
running. Every V6's pistons stayed in their sleeves and its cam pulleys on its belt end; filmed at 30 frames a second,
the cams and the crank's pulley both turned clockwise, the cams at half the pace, on an engine facing east and on one
facing south, where the angle runs the other way. The diesels' crank, rod, piston, governor and rain cap moved in
place, and after the fix two seconds of a running diesel's front showed nothing come through its head. JEI's two
engine pages draw their engines running, and both Ponder scenes played through with their engines moving. The V6 off-
roader beside a diesel one and a V6 one with no body: the V6 sits in its well, its top at the hood's, and with a
driver in it its pistons pump; from the driver's seat the view ahead is clear over it, only the rover's cog standing
on the hood's front, as since 0.52.1. Pictures and three short films are in `builds/screenshots/0.61.0`. The sounds
were checked as files only, not by ear.

**No faces in one plane.** After the z-fighting thread's note, each new model was checked for two elements' faces
in one plane, facing the same way and overlapping, which flicker: in the V6 the banks' ends on the crankcase's ends,
the headers' elbows, the wheels' crossed spokes and the shaft's nose against the crank pulley's rim; in the diesel the
cylinder's foot and fins against the bed, the stack against a fin, the left bearing against its cap, a back bolt
against the tank and the counterweights against their discs. Each pair is now a tenth of a pixel apart (the back bolts
moved in from the plate's edge as far as the front ones are), and the generators' models check clean. Where moving
parts meet, the belt is a tenth of a pixel wider than the crank's pulley and proud of the rims, and the cam pulleys a
tenth narrower than the crank's, so where their rims cross their faces are 0.05 px apart. Seen again in game, every
part is in place. The diesel's flywheel, unchanged since 0.36.1, still has some, left to that thread.

Known gaps: the car's V6 turns at a pace the eye can follow, not its real speed; JEI's diesel page shows it from its
flywheel side and front, where little of its open works shows.

## 95. The ore items and metal blocks drawn new (0.61.1)

Taran wrote on 2026-11-30 at 15:31 UTC: "The improved ore textures were technically better but they're just recolored
copies of existing items. Can you try to remake them again but make them unique and recognizable as what they are?
Except for gold quartz use the 0.52.2 texture. Also, can you make the metal blocks unique?" "The improved ore textures"
was read as 0.52.2's ten ore items (section 79), which 0.53.5 had put back to 0.52.1's; the metal blocks are the six
0.52.2 restyled from vanilla's and Create's storage blocks. Only `tools/` and 16 PNGs changed; no code. Built as
0.58.2 on 0.58.1; 0.59.0 (the lab benches) and 0.61.0 (the V6) landed first, so it was merged onto them as 0.61.1.

**The ore items** (`tools/gen_ore_items.py`). Nine items are drawn pixel by pixel, each as sixteen rows of letters and
a palette, with the dark outline vanilla's items have added round the outside ('O'). Each is drawn as the mineral looks
in the hand, from what the mod already says of it, and no two share a shape:
- Bog iron: rusty nodules, a knobbly lump ochre where it is lit, pitted dark.
- Hematite: a slab of its banded beds, steel-grey bands between red jasper, the top a grey face.
- Pyrite: a brassy cube still sitting in a crumb of grey marl, "scattered through the rock".
- Galena: lead-grey cubes grown together, bright as fresh metal.
- Cassiterite: stubby dark brown crystals with pointed tops, a glint on the lit ones.
- Ilmenite: a black plate seen from above an edge, its top a metallic grey.
- Sphalerite: resinous brown tetrahedra, amber where light comes through their edges.
- Copper matte: granulated matte, gunmetal beads with a little copper red under them.
- Chalcopyrite: a brassy lump with the peacock tarnish (pink, purple, blue) on its shaded side.

Gold quartz is 0.52.2's again, pixel for pixel (`gen_ores.gold_quartz_texture`): vanilla's nether quartz in milky
quartz's colour, flecked with gold. `item_texture` lost the crystal drawings of pyrite, sphalerite, cassiterite and
galena, the lump palettes and marks of the other six, `inside()` and `PAL['copper_matte']`; magnetite, native copper,
malachite, zinc calcine, litharge and armalcolite are drawn as before.

**The metal blocks** (`tools/gen_metal_blocks.py`, called by `gen_assets.metal_block_texture`, which replaces
`METAL_BLOCK_DRAWINGS`). Each is drawn as that metal is worked, from its base, shade and light (`PALETTES[metal][:3]`):
- Steel: tread plate, short raised bars four to a block each way, each turned against its neighbours, lit on the upper
  side with a pixel of shadow below, so a floor of it runs on unbroken.
- Aluminium: polished, with no seams or bolts (as Taran wanted its columns): a soft sheen brightest at the top left, a
  bright top and left edge.
- Tin: rolled and beaded as a can's side is, two rounded ribs across each block.
- Bronze: beaten by hand, five broad shallow hammer marks, each lit on its far side, inside a bevelled edge.
- Lead: sheet lead dressed over a wooden roll down the middle of the block, dull, with a gentle sheen either side.
- Titanium: faced on a lathe, fine rings round the middle with the light catching them along one diagonal, inside a
  chamfered edge.

Measured as Taran's texture rules ask (the darkest 2% of pixels as a share of the mean, then sd over mean, both by
luma): steel 0.65 and 0.19, aluminium 0.76 and 0.11, tin 0.82 and 0.08, bronze 0.80 and 0.11, lead 0.82 and 0.09,
titanium 0.76 and 0.13. Vanilla's iron block is 0.80 and 0.08, gold 0.73 and 0.11, copper 0.70 and 0.14, netherite
0.50 and 0.24; Create's brass block 0.50 and 0.26.

**Checked** with `tools/gen_assets.py` run twice (the second run changed nothing; on main at 0.59.0 and at 0.61.0 it
changed only these 16 PNGs), the GameTests (674 of 674 plain, 681 of 681 with companions, 674 of 674 with FTB Quests,
merged with 0.61.0; 669, 676 and 669 as 0.58.2), and in a dev client: the blocks as 3x3 panels on a wall over a steel
floor, from 11 blocks and from 5, and the ore items in item frames over their own ores and in the hotbar. Pictures in
`builds/screenshots/0.61.1`.

## 96. Z-fighting found and fixed (0.62.0)

Taran asked on 2026-11-30 at 15:05 UTC: "Can you find and fix any z fighting issues?" Z-fighting is two faces drawn in
one plane, facing the same way and overlapping: the depth buffer can't tell which is nearer, so they flicker in stripes
as the camera moves. A 24-bit depth buffer with Minecraft's near plane (0.05 blocks) tells apart faces 0.01 px apart
only within about 16 blocks, 0.02 px within about 23, 0.05 px within about 36 and 0.1 px within about 50, so a "hair"
offset of 0.01 or 0.02 px fights from a few blocks off. Faces with exactly the same corners are different: both get
the same depth at every pixel, so the one drawn second always wins, as vanilla draws grass's tinted sides.

**The checker** (`tools/check_zfight.py`, run from the repository root after the mod has compiled). It reads every block
and item model of ours with everything it inherits (vanilla's, Create's and Power Grid's parents and textures, out of
Gradle's caches), element rotations (rescale too), Forge's OBJ meshes and composite models, and every multipart
blockstate, each part turned as the blockstate turns it (uvlock included), pairing parts whose `when`s can hold
together. For each two faces of different elements in one plane, or under 0.1 px apart, facing the same way and
overlapping, it samples the overlap: where a face's texel is cut out (alpha under 0.1), where both show the same colour,
or where the point is inside another element's closed box (five or six faces), nothing can be seen to fight. What is
left is a `fight` (one plane), `near` (under 0.02 px apart) or `far` (0.02 to 0.1 px apart, only far off). Pairs a
parent model of Create's draws itself are listed apart (`--all`), as are stacked overlays. `--json` writes every
finding. It exits 1 if any fight or near fight of ours is left. Quads made in code and the off-roader's own model are
not covered: those were checked by hand (below). Nor are two blocks side by side: a face can only share a plane with
its neighbour's if it reaches out of its block, so a part that does (the bench's underside, a peephole 0.1 proud) is
kept clear of the neighbour's faces by hand.

**What it found**: 490 fights and 36 near ones in 47 models and blockstates on main as it was (0.56.0 with 0.53.2),
and more as 0.58.1's glass lines, 0.59.0's benches and 0.61.0's engines came in (the last three bullets). Fixed, by
generator:
- Catwalks (`gen_decor.catwalk`): the edge band of each side lay in the grating's top and in its neighbour band's faces
  at the corners. The north and south bands now stand 0.1 px proud of the grating, up and out, and the east and west
  ones 0.05 px (`steel_catwalk_edge_side`), so at a corner no two of their faces share a plane. The inventory model's
  grating sits inside its frame (1 to 15) rather than under it.
- Catwalk stairs: the posts stand 0.1 px in from the block's side and the rails 0.1 px slimmer than the posts.
- Railings: each side drew its own posts at both ends, so two sides overlapped at a corner. The rails now run 2 to 14,
  and a square post (`steel_railing_post`) stands at each corner where either side meeting there has its railing,
  drawn once (a multipart `OR`); the item shows both posts.
- Creosote posts: the stubs' parts now say which axes they show for (only across the post), as the block sets them.
- Brass clockwork (`gen_assets.clockwork_wheel`, `clock_bridge_model`): round the wheel's ring every other bar is 0.05
  px thinner each side, the hoop's two turns 0.45 and 0.4 px either side of its middle, and the clock bridges' rings
  0.05 and 0.1 px slimmer than their plate, so where bars overlap at a corner they don't share a plane.
- The expansion valve's handwheel (`gen_air_art.handwheel`): the turned bars 0.05 px thinner top and bottom.
- The fusion heater's glow (`gen_rocket_looks.fusion_heater`): the same box as the casing, drawn after it (a stacked
  overlay, same cullfaces) instead of 0.01 px out.
- The blast furnace (`gen_blast_furnace`): the taphole's glow and the stove and tuyere peepholes 0.1 px proud (were
  0.02); the Bessemer converter's trunnions end 0.1 px inside the stands' faces (they were flush with the east stand's
  outer face at every tilt), the wind box's top is 10.9 (it was in the upright vessel's top), the intake 0.1 px proud
  and the mouth's floor 0.1 px over the shoulder.
- The arc furnace's glows (`gen_arc_furnace.glow_elements`) 0.1 px out (were 0.02).
- The rocket (`gen_rocket_looks`): the fuel line is drawn 0.1 px lower, so its ends never lie in a band's foot or a
  section's top and one section's still meets the next's (its texture is the same all along); each fin row starts at
  the band's flat (24) or the body's (23) above the engine bay (`fin_near`), where its top and its edge had lain in
  the band's top and the body's flats, and rows wholly inside the body are gone.
- Lab glass (`gen_assets.glass_frames`, from 0.58.1): a box that isn't glass with a face of its own flush in a glass
  face's plane, facing the same way (the separating funnel's ring round its stem, the coil's ends in the coil
  condenser's top and bottom, the turned still one too), now has the glass cut away under it like a box standing on it.
- The lab bench's base (`gen_assets.bench_base`, from 0.59.0): its underside lay in the plane of the undersides of the
  glass standing on it, 224 fights over five pieces' blockstates, seen from below when nothing solid is under the
  bench. Its underside is now a sheet 0.1 px below the block, the plate's sides still stopping at 0, so that none of
  them lies in a side of the block under the bench.
- The engines (`gen_oil`, `gen_gasoline`, from 0.61.0): the diesel's item drew its piston at the top of its stroke,
  its skirt in the plane of the cylinder's open back, so it now stands 0.1 px short of it; its right bearing cap ran
  0.25 px into the flywheel and shared its top, so it stops at the flywheel. The V6's cam pulleys are 0.1 px inside
  the crank's pulley's rim each side where they cross it (`CAM_X`, 0.05 before; separate moving parts, so out of the
  checker's sight).
- The metal large cogwheels (`gen_assets.large_cogwheel_base`): they took Create's large cogwheel model, whose turned
  inner case is 0.025 px inside the other, top and bottom, over 331 square px; it flickers from about 25 blocks
  (Create's own does too). They now take a copy of it (`tools/create_large_cogwheel_models.json`, with and without
  the shaft, the rotating part being the shaftless one) with the turned case 0.1 px inside.

**By hand**, the parts drawn in code. A machine whose item model shows it whole (the Bessemer converter, the arc
furnace, the bellows, the crucible, the pressurizer, the coil winder, the rocket's sections) has its moving parts
checked at rest by the scan, and all came out clean. The steel condenser's renderer skips the pieces of its line that
are laid as blocks (0.55.1), so they are not drawn twice. Fluids: `LabGlassRenderer` drew each pool's sides in the
glass's own faces (the round flask, the cow receiver's flasks) and some tops in the glass's top when full; now every
pool's sides are 0.1 px in (`INSET`) and its box tops out 0.1 px under the glass's top (the round flask's at 9.4,
where it had reached 10 and poked out round the neck when full). The crucible's melt and the sand molds' metal face the
other way from the walls round them, so they can't fight. The off-roader's model (`gen_car_model`) was scanned part by
part the same way: the cowl's side box lay over the side casing in both its faces (138 square px, both sides of the
car), so it now starts over the brass rail; the exhaust's underside is 0.1 px under the crossmembers' and the rear
bumper's and its front end 0.1 px inside the crossmember it starts in; the steering box stands 0.1 px proud of the
frame rail; the awning's hem tops out 0.1 px under the cloth.

**Left as they are**: 329 overlaps Create draws itself in models we inherit or copy (the gearbox, mechanical arm,
deployer, mixer, press and millstone items, the steam engine's gauge, the gantry carriage), which look the same in
Create; 1,786 pairs 0.05 to 0.1 px apart on purpose (271 at 0.05, 896 at 0.075, Create's large cogwheel teeth over
its case, kept in the copy, and 619 at 0.1, 224 of them the bench's base under its glass), which can only flicker
beyond about 35 to 50 blocks, where they are a pixel or less; and the off-roader's few overlaps that are inside other
boxes. The 0.6 square px overlap found on the old gasoline engine's hub went with it in 0.61.0.

## 97. The whole rocket in view from behind (0.62.1)

Taran asked on 2026-11-30 at 16:14 UTC: "Can you make the camera zoom out more for launches so you can see the whole
rocket in frame?" Minecraft puts the view from behind (F5) 4 blocks behind the eyes of whoever it follows, or nearer
where a block is in the way. Seated in a rocket's nose, the rider's eyes are inside the cabin's own blocks, so on the
pad the view hardly left their head, and in flight, when the rocket's blocks are a contraption the view doesn't stop
at, it hung 4 blocks off the nose's side with the rest of the rocket out of frame below. Built as 0.59.1 on main at
0.59.0, then merged with main at 0.62.0 to land as 0.62.1.

**The view** (`RocketView`, `RocketCamera`, `CameraMixin`). Once Minecraft has placed the camera, a rider of a rocket
looking from behind, either way round, has it moved out to swing round the rocket's middle instead, still looking the
way they look: the middle of the box round its blocks, from its engine's foot to its tip (in flight the contraption's
bounds, which lose each stage as it drops; standing, the stack found from the seat's nose, as `RocketStack` finds it).
It stands as far out as it takes for the ball round that box to fill 1/1.15 of the view the narrower way: the radius
times 1.15 over the sine of half the angle of view, with the player's own field of view and the window's shape. At
Minecraft's default 70 degrees on a 16:9 screen that's 19.5 blocks for the 19-block test rocket, and all of it is in
frame whichever way they look. As a stage drops away the middle (taken from where the rocket stands, so the view never
lags behind it) and the distance ease to the new size, two thirds of the way in 0.35 s and nearly all of it in a
second; out of a rocket's view for a second, it's framed afresh. It's client only: nothing is saved or sent.

**What's in the way.** The view passes through the rocket, and its pad when standing, and stops short of anything else
as Minecraft's own does: eight rays a tenth of a block round the line, from a quarter of a block out of the rocket's
box (with its pad) to where the view would be, and it stops where the first of them meets a block, measured along the
line, so it stands a tenth short of a wall. If something is within a quarter of a block of the rocket that way
(looking almost straight up from a rocket on the ground, which puts the view under its pad, or a gantry built hard
against it), Minecraft's own view is left.

**Tests.** Two new GameTests in `RocketViewTests`. `seatedInARocketTheViewTakesInAllOfIt`: seated in the test rocket on
its pad, the frame is the rocket from its engine to its tip and passes through the pad; someone beside it has none; at
70 degrees and 16:9 it's seen from between 15 and 25 blocks, and from every side, from 20 degrees under its middle to 80
over it, every corner is within 35 degrees of the middle of the view; looking straight down, the view goes all the way
out over its nose; a wall to the west stops it a tenth short of its face, though the rocket's own blocks didn't; and
looking straight up there's no room under the pad, so Minecraft's own view is left.
`inFlightTheViewComesInAsAStageDrops`: a two-stage rocket in flight is framed whole, 20 blocks from its engine up, from
where it stands; with its booster gone, what's left is framed, its middle 3.5 blocks higher and the view more than 3
blocks nearer. 676 of 676 plain, 683 of 683 with companions and 676 of 676 with FTB Quests (174 quests) on the tree
merged with 0.62.0; merged with 0.61.0, the same; on 0.59.0, 676 of 676 plain.

**Checked in game.** A dev server driven over RCON and a client joined to it, 1280x720 at the default 70 degrees, on
0.59.0 with this change. The two-stage rocket of section 87 (a part-filled kerosene booster under a full upper stage)
on its pad: seated in its nose and looking level or down at it from behind, all of it was in frame from its pad to its
tip; just after boarding from the hatch, looking up, the view went down to the ground behind and came in there, as
Minecraft's does against a wall. Filmed from the count through lift-off, the climb and the booster dropping away (it
tumbled away below as the view eased in and up to the upper stage), into the black sky, the crossing and the arrival
over the moon, the rocket stayed whole and in the middle of the frame. From in front (F5 again) the view takes in all
of it from the other side, and first person is as it was. Landed on the moon square on two upper stages earlier test
flights had left there, the view framed the three as one, as `RocketStack` finds them. Pictures and a film in
`builds/screenshots/0.62.1`.

Known gaps: looking almost straight up from a rocket standing on the ground gives Minecraft's own view, there being no
room under its pad; the mouse wheel doesn't zoom it.

## 98. Multiblocks built a block at a time (0.63.0)

Taran asked on 2026-11-30 at 15:04 UTC: "Can you make it so multiblocks are placed one block at a time and assemble into
the multiblock when they're complete?" Two cards went out, both answered at 15:26 UTC as picked: each is built from "its
item at the core, shell round it", and "yes, every section" of the rocket too. Built on main at 0.56.0 with 0.53.2
(abc583d) as 0.60.0, then merged with main up to 0.62.1 (577368c) and renumbered 0.63.0, since 0.61.0 to 0.62.1 reached
main first.

**Which multiblocks.** The fourteen that one item set down whole: the Arc Furnace, the blast furnace's hearth, bosh,
stack ring and top, the hot blast stove, and the rocket's pad, engine, kerosene, oxygen and hydrogen tanks, decoupler,
cargo hold and nose. Vats, steel columns and batteries already join a block at a time; the Pressurizer (two blocks set
down as a door is), the Bessemer converter (one block) and the off-roader (an entity) aren't multiblocks in this sense.

**Blueprints** (`assembly/Blueprint`). What a multiblock is built from, drawn a layer at a time from the bottom, as its
parts are numbered facing north: `@` its core, `.` a cell left open, any other letter a shell block from its legend. It
also knows where each part goes faced each way (the multiblock's own geometry), the formed state of each part and which
part a formed block is. The Arc Furnace (`ArcFurnaceLayout.BLUEPRINT`) is an industrial iron deck, girder posts at its
corners up to a girder gantry, and copper casing round the vessel, its middle and the space over it open, its
transformer at the gantry's corner. A hearth is a floor of bricks under a ring of steel casing; a bosh a ring of steel
pipes; a stack ring bricks bound at its corners in casing; a top casing with pipes at its corners for its uptakes; a hot
blast stove (`HotBlastStove.BLUEPRINT`) its burner at a corner of a brick plinth, five courses of steel casing and its
cone's layer left open. A rocket section is its item in the middle of a hull filling its three by three (steel casing
for the pad, engine and hold; titanium plating for the kerosene tank, decoupler and nose, whose cone steps in to a plate
at its tip; aluminium casing for liquid oxygen's tank; white wool for liquid hydrogen's).

**Cores** (`SectionCoreBlock`, `SectionCoreItem`, `registry/Cores`, `registry/ModAssembly`). Each multiblock's item
keeps its id, name, recipes, quests and Ponder scenes but now sets down a core, `<name>_core`, a plain cube in its
multiblock's own textures (`tools/gen_assembly.py`, cut 16 pixels square from the multiblock's bigger textures so the
pixels keep their size), facing towards whoever set it down, or the way the blast furnace section under it faces. Set on
top of a built section, anywhere on it, a section's core sits square on it (`Blueprint.snap`), as the item that set a
whole section down did; a nose's core, a layer up in its section, goes a block over the top. As onto a chest, a core
goes onto a cargo hold sneaking, since a hold used opens. Its item still draws the whole multiblock in miniature. A core
is as hard as its multiblock and takes the same tool (iron for a rocket's, stone for the rest); its loot table drops its
item, an engine's keeping crumpled legs. The formed blocks have no items and no loot tables any more; JEI's blazing heat
list shows the engine's item for the engine.

**Forming** (`Assembly`, `SectionCoreBlockEntity`). A block set down by a player or a deployer has every core within
reach of it look, at the end of that tick, whether its multiblock is now complete, so the last block in forms it at
once, in any order; each core also looks once a second, for blocks put in any other way (a schematicannon, a
contraption, a command). It is complete when every shell block is in and every open cell is clear of blocks and of
anyone standing where the formed multiblock would. It tries the way its section under it faces, then its own facing,
then, for the Arc Furnace and the stove, whose cores are off their middles, every way, so it forms facing whichever way
it was built. Forming sets every cell to its formed part, with a smithing-table clank and a puff from each block.

**Telling what's missing** (`AssemblyGhosts`, `SectionCoreBlock.use`). While its builder holds one of its blocks, looks
at its core or wears goggles, within 16 blocks, a core shows the blocks it still needs as see-through, breathing ghosts
where they go (drawn as Create draws its ghosts, but by `AssemblyGhosts.Ghost`; see Checked in game), and outlines in
red whatever stands in the way. Used with an empty hand it says what it needs ("Needs 6 Steel Casing, 2 Bricks", and how
many cells are in the way); with nothing missing it assembles, or says to clear the space if someone stands in it.
Goggles list the same. JEI gives each multiblock's item an info page with its bill of blocks.

**Coming apart** (`Blueprint.removed`, `Blueprint.drops`). Taking any block of a formed multiblock away, by hand,
pickaxe, drill, explosion or sneaking wrench, turns every other block of it back into what it was built from, its core
into the core it was set down as (a crumpled engine's still crumpled), and pipes and girders join up again with what
they stand beside. The block taken drops what was put into its place: its item from its core, a casing, brick, pipe or
girder from its shell, as an explosion lets it, nothing by hand where its tool is needed, and into a sneaking wrencher's
hands. Taken at a cell left open, where nothing was built (the Arc Furnace's vessel, a stove's cone, the nose's cone
round its tip), the core comes out with it as its item, or the rest, all there, would only assemble again. Contraptions
still carry a formed multiblock whole, and it is never taken apart while moving. What a multiblock held goes as it did
when it broke whole: a hold's cargo and an Arc Furnace's sponge and electrodes spill, a stove's gas goes off as a cloud,
and a broken hearth's burden, ore and slag drop out of the breach while its pig iron runs out there and sets, what
doesn't fit (a spot holds a bucket's worth) running out round the hearth's foot.

**Ponder and quests** (`ponder/Assembling`). The Arc Furnace, blast furnace intro, hot blast stove and rocket intro
scenes now build theirs a layer at a time round the item, from its core and shell, and put the formed multiblock back in
a puff once the last is in. The quests for the Arc Furnace, blast furnace and launch say it is built round its item.

**Review.** One round over the whole change found three faults, each fixed: the rocket engine had dropped out of JEI's
list of blazing heat sources, its formed block having no item now; a section's core went wherever it was clicked on the
section under it, losing the old items' snap, so a rocket or furnace could be built a block off true (the new
`aSectionsItemSetOnABuiltSectionSitsSquareOnIt` fails without the snap); and taking a multiblock apart skipped any part
in a chunk not loaded, which could leave a formed open cell behind to drop a second core (it now loads the chunk, as
breaking a whole one did). Left as they are: multiblocks set down whole in worlds from before (test worlds only, Taran's
rule), what shell pipes hold the moment they form (a pipe stores nothing to speak of), and one guard for every
multiblock while one comes apart (no formed block is taken by a neighbour's update). The first full run found two more,
fixed before the review: a hollow Arc Furnace broken at its empty vessel assembled again at once, and is now the
open-cell rule above; and a test wanted the dry furnace gone whole.

**Tests** (`AssemblyTests` 3 new, plus rewritten ones in `ArcFurnaceTests`, `BlastFurnaceTests` and `RocketTests`):
every one of the fourteen, laid block by block round its core, assembles at the end of that tick, and a block broken out
of it drops what was put there once while the rest turns back into its core and shell; a core says what it still needs
(two bricks, two casings, one cell in the way) on the action bar and through goggles, and once finished assembles when
used; a bosh's item on a hearth's corner, an engine's on a pad's and a nose's on a hold's sit square on them, the bosh
facing the hearth's way. An Arc Furnace assembles when its last block goes in, whichever it is and whichever way it was
built; waits for room over its vessel and assembles within a second of it clearing; and comes apart into its deck,
girders and casings, its electrodes and sponge spilling, broken at its vessel giving up its transformer. A blast furnace
is stacked from sections each built round its item, each facing as the hearth does whichever way its core was set down;
a section comes apart alone, dropping a casing for a pickaxe, its item from its core, nothing by hand and a casing into
a wrencher's hands, a ring taken apart leaving the furnace wanting one; a mirrored hearth still comes apart as one; a
broken hearth spills its iron, burden and slag out of the breach. A stove is built round its burner facing the way its
shell was built and comes apart, its gas going off. Rocket sections are built round their items and stack, stone in a
hull keeps one from assembling until a casing put in by anything but a hand lets its core find it whole; a mob where a
nose's cone goes keeps it from assembling but not one at a top corner; a section comes apart dropping its plate or
casing, and a hold's cargo spills; a crumpled engine taken apart keeps its crumpled core, which drops crumpled and
builds a crumpled engine again. On the final tree, merged with main up to 0.62.1: 680 of 680 plain, 687 of 687 with
`-Pcompanions` and 680 of 680 with `-Pquests` (174 quests); merged up to 0.62.0, 678, 685 and 678, all passing. On
abc583d, before either merge, 671, 678 and 671 before the review; after it, the stacking test first failed only for
clicking a cargo hold unsneaking, which opens it, as a chest does.

**Checked in game.** A dev server driven over RCON and a client joined to it, 1280x720, on the tree merged with main at
0.62.0. The fourteen cores stand as cubes in their multiblocks' own textures (the Arc Furnace's in its transformer's
plain grey). A hearth short three casings, looked at in goggles, listed "Still to build: 3 Steel Casing", and a stone in
a cell of an Arc Furnace was outlined in red. The ghosts of missing blocks weren't drawn at all: catnip's ghost renderer
multiplies its alpha by the fade of Create's placement helper (`PlacementClient.getCurrentAlpha()`), which is 0 unless
that helper's arrows are showing. `AssemblyGhosts` now draws them itself, through Create's buffers with Create's
breathing alpha, each a little smaller than a block; after that a hearth's missing casings and an Arc Furnace's whole
shell round its lone transformer showed where they go. The last casing put in by hand formed the hearth at once, and the
blast furnace's Ponder scene builds its hearth round the item a layer at a time before it forms. Pictures in
`builds/screenshots/0.63.0`.

Known gaps: a schematic of a formed multiblock prints nothing in its cells (formed blocks have no items), so save one of
the core and shell before it assembles; a shell takes only the plain block (heat-tinted titanium plating isn't taken)
and comes back plain; the ghosts draw steel pipes and girders unjoined, and an unformed girder in Ponder stands as a
plain pole; broken by hand, an open cell loses its core's item, as breaking the core by hand does.

## 99. The ore items shaded, weathered steel and titanium blocks, tin and lead blocks as before (0.65.0)

Taran wrote on 2026-11-30 at 17:01 UTC: "Can you improve the shading for the new ore textures except bog iron and gold
quartz, make chalcopyrite more colorful, and add weathered versions of steel and titanium blocks?", and at 17:03: "Can
you also make lead and tin blocks be the "until now" textures?" "The new ore textures" are 0.61.1's nine drawn items
(section 95); "until now" is how 0.61.1's comparison sheet labelled 0.52.2's tin and lead blocks. Built as 0.63.0 on
main at 0.62.0, then merged with 0.62.1 and with main's 0.63.0 (the multiblocks, section 98) to land as 0.65.0, since
0.63.1 and 0.64.0 are claimed by other threads.

**The ore items shaded** (`tools/gen_ore_items.py`, `SHADE`). The drawings keep their letters, and eight of them (all
but bog iron, which is drawn shaded and keeps its own dark outline) are shaded as they are rendered, in OKLab:
- Each patch of one letter is lit in three tones along the light from the top left (`STEP` 0.10 of lightness apart,
  the lit and far thirds of the patch), so a face turns rather than lying flat.
- A pixel on the body's lit edge (top or left open) steps a tone up, one on its shadowed edge a tone down; one already
  in the lit or far tone goes `RIM` (0.07) brighter or `UNDER` (0.05) darker. This is the light rim vanilla's raw ores
  have along their top left.
- Flat crystal faces keep one tone and only the edge steps: pyrite's cube and galena's cubes, as vanilla's emerald and
  amethyst keep their facets flat. Chalcopyrite's tarnish is left as drawn.
- The outline is no longer near-black: each outline pixel takes the colour family beside it (letters whose OKLab a/b
  lie within 0.045 share one; copper matte's tan highlights are outlined with its gunmetal), darkened to 0.45 of its
  luma on the top and left and 0.36 on the bottom and right, as vanilla's raw ores are, and never below OKLab L 0.20
  (luma about 22; vanilla's darkest outlines, flint and coal, are 14 to 21). Crevices inside a drawing ('O') take 0.5.
- No inner pixel is shaded below 0.45 of the item's mean luma (vanilla's raw ores sit at 0.48 to 0.59). The darkest
  palette tones of cassiterite, ilmenite, sphalerite and copper matte were lifted so their dark sides are brown and
  grey, not black.

**Chalcopyrite** is redrawn as a brassy lump whose shaded side carries a broad peacock tarnish running orange, magenta,
violet, blue and teal, as a soap film does, with a small blue and violet spot on its lit side; a third of the item is
tarnish, where 0.61.1 had a thin pink, purple and blue strip.

Measured by luma (outline median as a share of the inner mean; darkest inner pixel the same way; sd over mean;
colours), 0.65.0 against 0.61.1: hematite 0.37, 0.45, 0.39, 28 (0.15, 0.52, 0.30, 8); pyrite 0.34, 0.46, 0.36, 26
(0.25, 0.61, 0.31, 11); galena 0.32, 0.45, 0.40, 19 (0.20, 0.46, 0.37, 8); cassiterite 0.32, 0.43, 0.63, 27 (0.16,
0.38, 0.65, 8); ilmenite 0.36, 0.43, 0.58, 25 (0.16, 0.39, 0.57, 10); sphalerite 0.26, 0.43, 0.74, 25 (0.16, 0.38,
0.84, 9); copper matte 0.41, 0.42, 0.55, 22 (0.13, 0.33, 0.47, 8); chalcopyrite 0.42, 0.61, 0.29, 32. Vanilla: raw
iron 0.33, 0.48, 0.33, 8; raw copper 0.54, 0.54, 0.31, 16; raw gold 0.41, 0.59, 0.24, 7; emerald 0.35, 0.53, 0.29, 10.
Cassiterite, ilmenite, sphalerite and copper matte spread wider than vanilla's because they are drawn with a dark side.

**Tin and lead blocks** have 0.52.2's drawings back, pixel for pixel (checked against 83a6dbb's PNGs): vanilla copper's
riveted plate and netherite's frame in their colours (`gen_assets.RESTYLED_METAL_BLOCKS`). 0.61.1's rolled tin and
lead roll are gone from `gen_metal_blocks`. This is the one exception to drawing a block new: Taran asked for it.

**Weathered steel and titanium blocks** (`WeatheringMetalBlock`, `ModBlocks`). The Block of Steel and Block of Titanium
now weather, through vanilla's copper maps (Create's `CopperRegistries`, as the parts do), so random ticks, axes,
honeycomb and paraffin wax all work on them:
- Steel weathers to Exposed Steel, spotted with rust as exposed steel parts are, and no further: steel stops at its
  first stage (Taran, 0.28.0). Rust runs down onto it from rustier iron above, as onto steel parts.
- Titanium weathers to Weathered Titanium: its lathe face worn dull, the rings faint, with a few soft stains of its
  thickening oxide, straw where thin and a little blue where thickest. Titanium never rusts, so rust from iron above
  does not run onto it (`Weathering.randomTick` now runs rust down only onto iron).
- Each weathers only while wet (rain, waterlogged or touching water), at the configured pace, one stage, in both
  `fastWeathering` modes (`Weathering.weatherAlone` for the off mode).
- Each stage has a waxed twin, a plain block: Waxed Block of Steel, Waxed Exposed Steel, Waxed Block of Titanium,
  Waxed Weathered Titanium. An axe takes the wax off, then scrapes the weather back; acid strips it (`Weathering.bare`).
- The fresh blocks' tooltips say so. All six new blocks are pickaxe blocks needing an iron pickaxe and beacon bases,
  drop themselves, and are in the creative tab beside the fresh ones; only the fresh blocks are storage blocks, as
  only copper's block is.

Textures (`gen_assets.weathered_metal_block_texture`): Exposed Steel is the tread plate in exposed steel's colours with
`rust_patches` (exposed steel's, over a fifth of the plate), which gathers in the shadows under the bars; Weathered
Titanium is the lathe drawing with its light and shade drawn in toward the base, then two noise-placed stains taking
the stain's colour at each pixel's own lightness (`TITANIUM_STAINS`). Each comes in four looks, the same amount of rust
or stain moved about (`WEATHERED_LOOKS`, the seeds), picked at random per block from a blockstate list as the ores'
are (0.44.1), so a floor or wall of them doesn't repeat one block's spots as a grid; the waxed twins show the same
looks, and the items the first. Measured as for 0.61.1 (darkest 2% over the mean,
sd over mean): Exposed Steel 0.64 and 0.18 (steel 0.65 and 0.19), Weathered Titanium 0.81 and 0.09 (titanium 0.76 and
0.13); vanilla's exposed copper 0.78 and 0.11, weathered 0.74 and 0.11.

Taran was asked on a card whether titanium blocks should weather in the rain, though titanium parts never weather, or
only be made on purpose by a fan's washing; this is built on the first, Claude's pick. The card was unanswered when this
landed.

**Checked**: 683 of 683 GameTests plain, 690 of 690 with `-Pcompanions` and 683 of 683 with `-Pquests` (174 quests) on
the merged tree. Three new GameTests (`MetalBlockWeatheringTests`): a wet steel and titanium block each weather one
stage and stop, a dry one and a waxed one in the wet stay as they are; rust runs down onto a dry steel block under
rusted iron but not onto titanium; each stage waxes into its twin, an axe takes the wax off and scrapes the weather
back, and acid strips it. In a dev client joined to a dev server driven over RCON, the eight shaded items read as lumps
lit from the top left in item frames over their ores, in the hotbar and in hand, chalcopyrite's tarnish plain at a
glance; walls and a floor of the new blocks showed their four looks with no grid, and tin and lead 0.52.2's; and with
random ticks sped up, steel and titanium blocks beside water weathered one stage while their waxed twins and the dry
walls and floor stayed as they were. A lone spectator ticks nothing nearby, so the first try, made in spectator mode,
changed nothing; with a creative player there it worked at once.

## 100. Octagonal engine wheels, the off-roader on the Gasoline Engine, and its items drawn new (0.66.0)

Taran on 2026-11-30 at 17:11 UTC: "Can you make the round shapes on both engines into octogons?"; at 17:24 UTC: "Can
you make the off-roader take a gasoline engine rather than adding its own? It would take a gasoline engine and not
accept a diesel engine."; and at 17:28 UTC: "Can you make high quality textures for all the items related to
off-roaders?" Read as: every wheel on the V6 and the diesel is an octagon; the car's engine is the Gasoline Engine block
itself, clicked on as any part is, and a Diesel Engine is turned away with a message; and the car's chassis, wheel,
body, tyre, raw rubber, rubber and tree tap items are drawn again by hand. Built on main at 0.62.1 (first claimed as
0.62.2), merged with main at 0.63.0 and numbered 0.66.0, since other threads hold 0.64.0 and 0.65.0.

**Octagons** (`tools/gen_gasoline.py` `wheel()`, `tools/gen_oil.py`). A wheel's rim was sixteen bars at Minecraft's
22.5 degree steps; it is eight now, square to the axes or turned 45 degrees, each 2a·tan 22.5° long for an apothem a
(plus 0.05 px, so the corners close), every other one a tenth of a pixel thinner along the axle as before. On the V6 the
flywheel (5.95 px to its flats, so its corners pass over the base plate as it turns), the crank's pulley and both cam
pulleys; on the diesel its big flywheel and the crank's two spoked discs (3.2 px to their flats, so their corners, 3.47
px out, pass the cylinder's open back at 3.5). An octagon reaches 8% further at its corners than at its flats, so the
cam pulleys moved out along their banks from 4.5 px to 6.55 (`CAM`, and `EngineParts.V6_CAM`): each pulley's corners
reach 3.26 px, so the crank's and a cam's never meet as they turn (6.51 against 6.55). The belt stands 0.35 px proud of
the pulleys' flats, clear of their corners, and is a tenth of a pixel wider than them each side; the cams are the
crank pulley's width again (they no longer cross its rim, which made them a tenth narrower). The cams' tops stay inside
the block (15.89 px), and the car's V6, at 0.8 of the size, still fits its hood well (0.394 m to its side against the
well's 0.40).

**The car's engine** (`OffRoader`, `ModCar`, `EngineSpec`, `Drivetrain`, `CarClient`, `OffRoaderRenderer`). The
Off-Roader Diesel Engine and Off-Roader V6 items, their Mechanical Crafting recipes, the diesel's numbers
(`EngineSpec.DIESEL`), its three sounds and its soot are gone. A Gasoline Engine block item clicked on a chassis with no
body goes in as the car's engine (one from the stack), and the wrench gives the block back; a Diesel Engine clicked on
says "A diesel won't fit: it takes a Gasoline Engine" and stays in the hand. The car is always the V6
(`EngineSpec.GASOLINE`, 700 Nm, about 160 km/h), sat in its hood well, its pistons pumping, its exhaust popping off the
throttle high in the revs; its tank takes gasoline or naphtha, engine in or not, and turns diesel and kerosene away
("Its V6 runs on gasoline or naphtha"). A car with a body and no engine has the hood closed. The `GASOLINE` part bit and
the saved `FuelKind` are gone: a car saved with the diesel in loads with the V6 (test worlds only, so not worked round).

**Items drawn new** (`tools/gen_car_items.py`, called by `tools/gen_car.py`). Each item is sixteen rows of letters, one
a pixel, and a palette, as the ore items are, with the light from the top left. The
chassis side on: its steel ladder frame, the far rail behind the near one, red coil springs over the hubs, the andesite
transfer case between them and a red tow hook on its nose. The wheel a two-block tyre, its knobbly tread round the
edge, on a cream rim with four nuts round a steel hub; the tyre the same alone. The body the rover side on, nose left:
the brass hood with its lamp and the cog on top, andesite sides round plank panels, two seats, the striped awning on
brass poles and the copper stack. Raw rubber a pale slab of set latex ribbed where the rollers pressed it; rubber a
cured roll, its spiral end toward you; the tree tap a copper spile with a brass collar and a drop of latex at its lip.
The colours are the car's own and Create's (the frame's steel, cream rims, red springs, brass, andesite casing,
planks, copper and the awning's factory red). Each outline pixel takes the colour beside it, darkened as section 99's
ore items are: to 0.45 of its lightness on the top and left, 0.36 on the bottom and right, 0.5 in a crevice inside,
never below luma 22; so the body's outline is dark brass under the hood and dark red round the awning. Measured as
section 99 measures (the outline's median and the darkest inner pixel, each over the inner mean): wheel 0.31 and 0.48,
tyre 0.39 and 0.62, chassis 0.43 and 0.46, body 0.37 and 0.46, raw rubber 0.34 and 0.69, rubber 0.47 and 0.56, tree
tap 0.37 and 0.47 (its spout's dark inside lifted to keep it over 0.45); vanilla's raw iron is 0.33 and 0.48. The old
pictures, drawn in code with circles and fills, are gone from `tools/gen_car.py`; the tree tap's block texture is as
it was.

**Ponder, quests and text.** The off-roader's build scene shows a Gasoline Engine clicked in ("A Gasoline Engine drops
in next, while there's no body in the way. A diesel won't fit") and gasoline poured in; the Gasoline Engine is among
the car's Ponder components, and its tooltip gains "In an off-roader". The quests Off-Roader Engine and Off-Roader V6
become one, Under the Hood, asking for a Gasoline Engine ("Diesels need not apply"): 173 quests.

**Tests.** `CarTests.itTakesAGasolineEngineAndRunsOnGasoline` (in place of `theV6TakesGasolineAndTheDieselLetsItOut`):
the block goes in and the car runs on the V6's numbers; diesel and kerosene are refused with a message, engine in or
not; the wrench gives the block back and the gasoline stays, saved and loaded; and the two old recipes are gone.
`partsGoOnInTheirOrder` now clicks a diesel first (refused, with its message), then the Gasoline Engine, and
`itTakesGasolineByTheBucketAndOpensItsBoot` replaces the diesel bucket test. On the final tree, merged with main up to 0.65.0, in fresh test worlds: 683 of 683 plain, 690 of 690 with
`-Pcompanions` and 683 of 683 with `-Pquests` (173 quests), as 0.65.0 had them; merged up to 0.63.0, 680 of 680 plain.

**Checked in game.** A dev server driven over RCON and a client joined to it, 1280x720. Four V6s, one facing each way,
keyed by redstone, and four diesels cranked by creative motors taken away once they caught, all running: every
flywheel, pulley and crank disc an octagon, turning in place, the cam pulleys on the belt. A diesel clicked on a bare
chassis on its wheels stayed in the hand with "A diesel won't fit: it takes a Gasoline Engine" over the hotbar, and a
Gasoline Engine went in, the V6 standing in its place with its radiator before it; on the whole car it sits in its
hood well with the octagonal cam pulleys to the front. In the inventory the new items sit among Create's belt, alloy,
brass sheet, propeller and mechanism and vanilla's minecart, saddle, leather and chain without standing out.
`tools/check_zfight.py`: 0 fights. Pictures in `builds/screenshots/0.66.0`.

Known gaps: the latex bucket is Forge's tinted bucket, as every fluid's is; the car's engine sounds were checked as
files only, not by ear.

## 101. Chests and crafting tables in every wood (0.67.0)

Taran asked on 2026-11-30 at 17:09 UTC: "Can you add chests and crafting tables in every wood type?" None of the pack's
mods (Create, Power Grid, Immersive Weathering, WWOO, Better Combat, Exploration Remix and its Tectonic, Lithostitched,
Terrain Slabs, FTB Quests, JEI) adds woods or chests by wood, so "every wood" was read as vanilla's eleven, as the
wooden parts have them (`WoodSpecies`), with vanilla's chest, trapped chest and crafting table as the oak ones. A card
asked whether trapped chests and barrels should come in every wood too; Taran's answer (17:25 UTC): trapped chests too,
barrels stay vanilla's. So there are 30 new blocks: a chest, a trapped chest and a crafting table for each of spruce,
birch, jungle, acacia, dark oak, mangrove, cherry, bamboo, crimson and warped. Built as 0.64.0 on main at 0.62.1, merged
with main at 0.63.0 (b5cd5a63), 0.65.0 (b40396f5) and 0.66.0 (5b4f6efe), whose versions landed first, to land as 0.67.0.

**The blocks** (`ModWoodBlocks`, `wood/`). `WoodChestBlock` and `WoodTrappedChestBlock` are vanilla's `ChestBlock` and
`TrappedChestBlock` with their wood; `WoodCraftingTableBlock` is vanilla's `CraftingTableBlock`. Each is as hard as
vanilla's (2.5), sounds and shows on maps as its planks (`WoodSpecies.planks`, new), sits on a bass note block, is cut
with an axe, and is lit by lava and burns in a furnace for 15 seconds as vanilla's are, but crimson and warped ones,
like their planks, do neither. They are in vanilla's creative tabs beside vanilla's (`ModWoodBlocks.fillTabs`): tables
after the crafting table and chests after the chest in Functional Blocks, and in Redstone Blocks chests after the chest
and trapped chests after the trapped chest, as vanilla lists its own; not in this mod's tab.

**Vanilla's block entity.** A wood's chest keeps vanilla's chest block entity (`BlockEntityType.CHEST`, or
`TRAPPED_CHEST`), which `BlockEntityTypeMixin` lets stand in them, so everything that knows chests knows these: hoppers
and Create's funnels (Forge's item handler, a double chest's 54 slots), comparators, Create's contraptions (in
`create:chest_mounted_storage`), piglins (`guarded_by_piglins`), features (`features_cannot_replace`), other mods
(`forge:chests/wooden`, `forge:chests/trapped`). Two chests join into a double chest only when they are the same block,
as vanilla's code has it, so only with their own wood. A trapped chest gives a signal while it is open. Cats sit on a
shut chest of any wood (`CatSitOnBlockGoalMixin`; not on a trapped one, as vanilla's). Broken, a chest keeps the name an
anvil gave it. A wood's chest fits a tame donkey, mule or llama as vanilla's does: vanilla's animals and dispensers know
only `Items.CHEST`, so from the hand the item does it (`WoodBlockItem.interactLivingEntity`, which
`AbstractHorse.mobInteract` asks before it lets the player mount; vanilla's own `equipChest` through
`AbstractChestedHorseInvoker`, its sound and all), not for an untamed or ridden one, and a dispenser has a behaviour for
each wood's chest that fits it as vanilla's dispenser fits its own, or drops it with no animal in front
(`ModWoodBlocks.setup`). The animal keeps only that it has a chest, so it gives back vanilla's.

**Drawn as vanilla's.** Vanilla's chest renderer draws them (`ChestRendererMixin` hands it the wood's textures through
Forge's `getMaterial`; at Christmas every chest is a present, as vanilla's are), and in the hand, in slots and on the
ground `WoodChestItemRenderer` draws the chest's block entity as vanilla's item renderer draws its own (their item
models take vanilla's `item/chest`, whose parent is `builtin/entity`: 1.20.1 has no `item/template_chest`, which first
drew them as the magenta and black cube, so `gen_wood.py` now checks that every vanilla parent it names is in the game's
jar). Their textures sit in `textures/entity/chest/` in this mod's namespace, which vanilla's chest atlas takes in from
every namespace.

**Made from their own planks.** Eight of a wood's planks make its chest and four its table (in the inventory's grid
too), and its chest with a tripwire hook its trapped chest. Vanilla's `minecraft:chest` and `minecraft:crafting_table`
recipes are written again as `mcremix:crafting_shaped_mixed_planks` (`MixedPlanksRecipe`): any planks, but not all of
one wood that has its own (`mcremix:planks_with_own_chests`), so oak planks, planks of two woods or another mod's planks
make vanilla's, and a grid never has two answers. Their key, which JEI and the recipe book show and fill the grid from,
is the planks without a chest of their own (a `forge:difference`). The recipe book groups each kind (`chest`,
`trapped_chest`, `crafting_table`), and learns a wood's chest and table once the player holds its planks and its trapped
chest once they hold a tripwire hook. Whatever takes vanilla's chest takes any wood's (`mcremix:wooden_chests`: the
hopper, chest minecart, shulker box, eight chest boats and the bamboo chest raft, written again from vanilla's), and
whatever takes vanilla's crafting table any wood's table (`mcremix:crafting_tables`: Create's crafting blueprint and
mechanical crafter); the rocket's cargo hold already took `forge:chests/wooden`. Getting any wood's crafting table is
the game's first advancement (`story/root`, written again with the tag), and brings Create's crafting blueprint to the
recipe book (`create:recipes/misc/crafting/appliances/crafting_blueprint`, written again so). A crafting table opens
vanilla's crafting menu, which `CraftingMenuMixin` keeps open at a wood's table, in reach, as vanilla's does at its own,
so JEI's "+" fills it as ever; JEI lists every wood's table as a crafting table.

**The textures** (`tools/gen_wood.py`). Each is drawn from vanilla's own, in its wood:
- A chest's wood is vanilla's chest moved into the wood's palette in OKLab: its lightness scaled by the ratio of the two
  woods' planks' mean lightness, its chroma by the ratio of their chroma to the power 0.7 (orange acacia and yellow
  bamboo would glare at full strength), its hue turned so oak's planks' lands on the wood's, and no lighter than 0.20,
  eased in (`(L^6 + 0.2^6)^(1/6)`) so the darkest woods' bands keep their grain instead of going flat. The lock and the
  black inside are vanilla's. So a chest stays as much darker than its planks as vanilla's is than oak's: the darkest 2%
  of its pixels by luma are 0.43 to 0.61 of its mean (vanilla's 0.42), its spread 0.37 to 0.55 (vanilla's 0.39).
- A trapped chest is its wood's chest with vanilla's trapped marks laid on as far as they differ from the plain one.
- A crafting table's boards are the wood's own planks, pixel for pixel, wherever vanilla's are oak's; its frame, middle
  leg and cap are moved as a chest's wood is, from their own hue, and its top all over, the corner brackets from oak's
  hue and the disc from its own, redder one; the tools on it are vanilla's.
- Double chests are drawn from vanilla's left and right halves the same way, so each half lines up as vanilla's do.
  `gen_wood.py` reads the woods from `WoodSpecies.java` and writes the blockstates and models (a chest's are vanilla's,
  its particles its planks), loot, recipes, recipe advancements, tags and names ("Spruce Chest", "Trapped Spruce Chest",
  "Spruce Crafting Table").

**Tests.** Eleven new GameTests in `WoodChestTests`: every wood has its three, of the right class, item, sound, map
colour, hardness, fire, fuel, tool and tags, with vanilla's block entity; each wood's planks make its own and only its
own, mixed or oak planks vanilla's, and every recipe that takes vanilla's chest or table takes a wood's (JEI shows
vanilla's chest from oak planks, not spruce); two spruce chests join, a birch chest beside them and vanilla's beside
that stay single, and the double spruce chest holds 54 stacks; a hopper fills a jungle double chest; a mangrove trapped
chest opens and signals; a cherry crafting table opens vanilla's menu, crafts a cherry chest from eight cherry planks in
it, and closes from 28 blocks off or once the table is gone; a named jungle chest keeps what it holds through a reload
and its name when broken, and a crimson table leaves itself; cats sit on dark oak and vanilla chests and not on a dark
oak trapped chest or table; any wood's crafting table meets the first advancement's criterion and the blueprint's; a
spruce chest fits a tame donkey from the hand (one used, the player not mounted), not an untamed mule, a birch trapped
chest no llama, and a dispenser fits an acacia chest to the tame llama in front of it and drops one with nothing in
front; and the creative tabs list each wood's in its place after vanilla's, and the mod's own tab none.

**Review.** One round over the whole change found two things to fix: chest items drew as the missing model in the hand
(their parent, `item/template_chest`, is not in 1.20.1; also seen in the dev client and fixed first), and a wood's chest
could not go on a donkey, mule or llama, by hand or dispenser (fixed as above). Two small ones were fixed too: Create's
blueprint came to the recipe book only for vanilla's table, and the chests were missing from Redstone Blocks. Its check
of the mixins' refmap (every target maps to its SRG name), of client-only code on a dedicated server, of the recipe's
network sync and of every file's JSON found nothing.

**Results.** On the final tree, 694 of 694 GameTests plain, 701 of 701 with `-Pcompanions` and 694 of 694 with
`-Pquests` (173 quests); before the review fixes and merged with main at 0.65.0, 692, 699 and 692. `gen_assets.py` on
the merged tree changes nothing.

**Checked in game.** A dev server driven over RCON and a client joined to it, 1280x720, before the review fixes: a
stepped stand of every wood's crafting table, chest and trapped chest beside vanilla's, and double chests of each wood,
all drawn in their woods with vanilla's lock and trapped marks; the items in the hotbar and the hand drawn as their
chests (after the item model fix; before it, the missing model); a spruce chest opened its menu and its lid swung open
and shut. The client logged no model or texture error after the fix and no block entity "invalid for ticking". Pictures
in `builds/screenshots/0.67.0`.

**Known gaps.** A chest fitted to an animal comes back as vanilla's. With Flywheel's Vanillin add-on (not in the pack),
which draws vanilla's chests itself, a wood's chest would likely be drawn as oak's. The fitting to animals and the
Redstone tab were checked by GameTests, not in the dev client.

## 102. Titanium blocks tinted by heat, not rain (0.68.0)

Taran wrote on 2026-11-30 at 18:24 UTC, on 0.65.0's card asking whether titanium blocks should weather in the rain:
"Titanium should weather with heat instead and have three stages, each a different color." Built on main at 0.66.0
(5b4f6efe), then merged with main at 0.67.0 (7214098d, the wood chests, section 101) to land as 0.68.0.

**Heat, not rain** (`TitaniumBlock`, `Tints.fired`, `ModBlocks.titaniumBlock`). The Block of Titanium no longer
weathers in the rain: Weathered Titanium, Waxed Block of Titanium and Waxed Weathered Titanium are gone, and titanium is
out of vanilla's copper maps (Create's `CopperRegistries`). Its three stages are titanium's temper colours, the ones
its parts take from heat and its plating from a Furnace (section 23 onward):
- Gold-Tinted Titanium at Hot, Purple-Tinted Titanium at Searing and Blue-Tinted Titanium at Blazing (`Tints.fired`).
- Beside heat a block moves one stage on each random tick until it is as deep as the hottest thing touching it allows
  (`TitaniumBlock.heatAround`): a heat source on any of its six sides (`HeatSources.heatAt`), or a hot liquid there
  (`FluidHeat.of`). So fire and lava tint it gold, a soul fire or a kindled blaze burner purple, and a seething burner,
  a rocket engine or a Power Grid heater past 1,200 °C blue; molten metal by its own heat. A campfire or magma block
  (Warm) does nothing, and neither does water.
- A colour only goes deeper and stays when the heat is gone; Blue-Tinted Titanium no longer ticks. As with titanium
  parts there is no wax and no axe scraping (titanium-cards card 5): only hydrochloric acid strips it back to plain
  (`Weathering.bare`, `AcidBlock.strip`, through `Tints.of` and `Tints.withTint`).
- A Furnace fires one as it fires plating: six `mcremix:firing` recipes, 400 ticks, plain to gold at Hot, plain or gold
  to purple at Searing, and any of the three to blue at Blazing.
- The four blocks' tooltips say so. The three tinted blocks are pickaxe blocks needing an iron pickaxe and beacon
  bases, drop themselves and sit in the creative tab beside the plain block; only the plain block is a storage block.
- Steel blocks are unchanged: `WeatheringMetalBlock` is now steel's alone (Exposed Steel, wet only, rust running down,
  waxed twins).

Placed titanium plating still takes its colours only in a Furnace: plating is part of the rocket and other multiblocks,
whose structure checks look for exact plating blocks.

Textures (`gen_assets.tinted_titanium_block_texture`): each colour is the Block of Titanium's lathe drawing
(`gen_metal_blocks`) drawn in that colour's plating palette, two fifths of the way from titanium's grey to the full
colour, with soft patches of the next colour over a fifth of it (`soft_patches`, each pixel at its own lightness), as
real temper colours run into each other. Four looks each (`TINTED_TITANIUM_LOOKS`, the patches moved about), picked at
random per block from a blockstate list. Measured as for 0.65.0 (darkest 2% of pixels over the mean luma, sd over
mean): gold 0.80 and 0.11, purple 0.79 and 0.12, blue 0.78 and 0.12; plain titanium 0.76 and 0.13; vanilla's exposed
copper 0.78 and 0.11.

**Checked**: on the merged tree, 696 of 696 GameTests plain, 703 of 703 with `-Pcompanions` and 696 of 696 with
`-Pquests` (173 quests): 0.67.0's 694, with `MetalBlockWeatheringTests` at five where 0.65.0 had three. On main at
0.66.0, before the merge, 685 of 685, 692 of 692 and 685 of 685.
- `titaniumBlocksTintWithHeatNotRain`: titanium beside water and over a lit campfire feels Cold and Warm and stays
  plain through 600 random ticks; over lava it turns gold, over a coal-fed blaze burner purple, and over a blaze-cake
  one or beside spilled molten iron blue, a stage a tick and no deeper than its heat; blue no longer ticks, and a gold
  block on cold ground stays gold.
- `titaniumBlockTintsTakeNoWaxAndAcidStripsThem`: no colour waxes or scrapes, acid strips each to plain (in the
  world too), and a Furnace fires plain, gold and purple deeper at each heat and has nothing for blue.
- The steel tests keep 0.65.0's checks with titanium taken out (`steelBlocksRustOneStageOnlyWhileWet`,
  `steelBlocksWaxAndScrape`); `rustRunsDownOntoSteelBlocksButNotTitanium` is as it was.

In a dev client joined to a dev server driven over RCON, plain titanium blocks stood round water, a lit campfire, lava,
a soul campfire and spilled molten iron. With random ticks sped up and a creative player near, those by the water and
the campfire stayed plain, lava's turned gold, the soul campfire's purple and the molten iron's blue, and they kept
their colours after the iron set. A first try let the iron set (about fifteen seconds) before every block had reached
blue, leaving one blue, one purple and two gold: the heat goes when the spill sets. Walls of the four colours showed their looks
with no grid. Pictures in `builds/screenshots/0.68.0`.

Known gaps: heat doesn't travel through joined titanium, so only blocks touching the heat colour; titanium plating
placed in the world doesn't tint beside heat.

## 103. Lab glass outlined on its outer edges, with a glint in each face (0.68.1)

Taran asked on 2026-11-30 at 18:32 UTC, of 0.58.1's white lines (section 92): "Can you make it just enough white lines
to outline each piece's shape and put some pixels in some of the corners so it reads as Minecraft glass? Making it look
good is the goal." 0.58.1 lined every edge of every box a piece is built from, the creases included (the neck standing
on a flask's shoulder, the cow receiver's arms running into its hub, the collars round the glass column), so a piece
read as a stack of outlined boxes, and its faces had nothing of vanilla glass's look but the border. Built on main at
0.66.0 (5b4f6efe), then merged with 0.67.0 (7214098d, the wood chests) and 0.68.0 (7b28de34, titanium tinted by heat) to
land as 0.68.1.

**Lines on the outer edges only** (`glass_frames` in `tools/gen_assets.py`). An edge of a face takes the texture's line
only where nothing lies past it: no glass in the same plane, no glass running on through the plane, nothing covering
the face there. So the line runs where the shape turns outward, once on each of the two faces that meet there, which
keeps the outline showing from above, at eye level and from below with back faces culled; a crease where one box stands
on or runs into another has none, nor have the seams between boxes or the holes where the stand, the coil, the
thermometer or a cork covers the glass. 0.58.1's rule that the smaller of two glass boxes draws the line where they meet
is gone with the crease lines, and what a point in a plane can hold comes down to three things: glass, covered glass
(or glass running on through the plane), and nothing. The UVs, the halving of long stretches (`frame_spans`) and the
flat one-face pieces are as they were.

**Glints** (`glass_glints`). As vanilla's glass has, a short diagonal of white pixels a pixel in from a face's top-left
corner, as its texture runs: three long on a face eight or more pixels across, two on one five or more, and none on a
smaller face, which has no room for one clear of its lines. Each side and top face of a box takes one where both edges
at that corner are outer edges and the glint lies wholly on glass the face shows. A glint is a piece of its own, a
pixel square, taking the texture's top-left pixel (the line's white, alpha 150), and the glass round it is cut to fit,
so nothing lies over anything else. Vanilla's second glint at the bottom-right was tried and left off: on faces this
small (the separating funnel's are 8 by 8) it sat beside the first and the faces looked like dice. Undersides take
none. The hand flask (`gen_flasks.model`) takes both changes as the lab pieces do. The look was settled on offline
renders of every piece from above, at eye level and from below, then in a dev client. Elements: the glass column 112
to 88, the cow receiver 239 to 235, the round flask 90 as it was, the hot tube 28 to 58, the separating funnel 94 to
114, the flask 65 to 73. No Java changed, and the textures are as they were.

**Checked** with `tools/gen_assets.py` run twice on the merged tree (the second run changed nothing),
`tools/check_zfight.py` (no fights), the GameTests (696 of 696 plain, 703 of 703 with `-Pcompanions` and 696 of 696 with
`-Pquests`, 173 quests), one review round (a glint now needs its corner's two edges to be outer edges from the corner to
the glint's end, not just beside its middle, and each glint pixel is one element), and in a dev client joined to a dev
server driven over RCON, swapping between 0.67.0's models and these with F3+T: each of the nine pieces alone before a
dark-oak corner, from above, at eye level and from below, and the nine in a row on lab benches. Each piece keeps its
outline from all three, its creases and seams bare, and the glints show on the faces big enough for them. Pictures in
`builds/screenshots/0.68.1`.

## 104. Every piece of glassware onto a bench, flasks that scoop, a smaller base and clamps that grip (0.69.0)

Taran asked on 2026-11-30 at 18:51 UTC: "Can you make every piece of glassware something you can right click onto a
bench? Flasks should also be able to pick up fluids like a bucket. The base should be smaller than a block with a
smaller texture to fit. The stand should touch whatever it's holding." The eight lab pieces have clicked into benches
since 0.59.0 (section 93); the hand flask (0.56.0, section 90), an item, did not, so it now stands in a bench as a piece
of its own. Built on main at 0.68.0 (7b28de34), then merged with 0.68.1 (8605d3ec), whose outer-edge lines and glints
the bench flask's model keeps.

**The flask in a bench** (`FlaskBlock`, `FlaskBlockEntity`). The flask is now a block item for the block
`mcremix:flask`, which has no item of its own, and keeps its own name (`getDescriptionId` is the item's). Clicked onto
an empty bench, or onto the face of a block with an empty bench off it, it goes in (`FlaskItem.intoBench`, and
`FlaskBlock.placedState` only in a bench), taking one flask from the hand and holding what that flask held
(`updateCustomBlockEntityTag`); clicked anywhere else it does what it did, as it is a thing to carry, not to set down.
It is bench glass with one tank of a bucket: buckets, flasks and pipes on any side fill it and draw on it, and it takes
only what a flask holds (a new hook, `BenchGlassBlockEntity.accepts`, here `FlaskItem.takes`). It works nothing, so
goggles call it idle. An empty hand lifts it out, and Silk Touch mines it, as the flask holding what it held as a flask
holds it (a new hook, `LabGlassBlock.keepIn`, which `whole` and `getDrops` use, rather than the pieces' kept save);
broken without Silk Touch it shatters like any piece, its liquid running down beside the bench. It draws as the flask's
item model a pixel up, on the base (`gen_flasks.elements(1)` into `models/block/flask.json` and its cracked twin), its
liquid as the item's raised a pixel (`LabGlassRenderer.flask`), and its blockstate is the other pieces': the glass, its
bench part when `bench`, the base when `base`.

**Scooping** (`FlaskItem.scoop`). An empty flask used on nothing it can pour into or take from scoops up the source
block it is aimed at, a bucket of it, as a bucket does: the look ray for sources only, the block's own pickup (so a
waterlogged block gives up its water too), the pickup sound, the item-used stat and the game event, one flask off the
stack and the filled one into the inventory (`ItemUtils.createFilledResult`), with claims kept (`mayInteract`,
`mayUseItemAt`). It draws salt water at sea and cold water where it snows, as a bucket does (`WildWater.drawn`). It
takes only what a flask holds: lava, tagged Hot, yes; molten metal, Searing and past, no, left where it is; and a
liquid with no bucket of its own never, as its block would go with nothing to show for it. A flask holding anything
scoops nothing, and a flask still never pours into the world.

**A smaller base** (`bench_base`, `lab_bench_base_texture`). The base is a plate twelve pixels square (2 to 14), its
top and underside a texture of its own, `textures/block/lab_bench_base.png`: Create's andesite casing redrawn twelve
pixels square, the frame's two rings a pixel each and the boards a pixel in two, each pixel Create's nearest, so it is
the same casing smaller, three boards and all; its sides take the frame's outer row. The rod moved in to stand on the
plate's back corner (12.5 to 14, from 13.5 to 15), and the plate is two boxes in an L round it, so the rod runs down
past it with none of their sides in one plane. Collision follows (`LabBenchBlock.PLATE` 2 to 14, `ROD` 12 to 14). The
round flask's body and the settling flask's wide bottom have their four corners cut a pixel (`cut_corners`), rounder
and clear of the rod; the settling flask's bottom is 2.5 to 13.5 (from 2 to 14), so its sides never lie in the plate's,
with its shape and its liquid in step.

**Clamps that touch** (`ring_clamp`, `stub_clamp`, `still_condenser_clamp`). Each piece's clamp grips the glass: a
ring half a pixel thick and a pixel deep, hard against it, with an arm turned 45 degrees from the ring's back corner,
where its end lies hidden, into the rod's middle, three quarters of a pixel square so none of its faces lies in the
ring's. Rings sit round the round flask's neck (y 12), the settling flask's (12), the glass column (8), the still
head's neck (11), the cow receiver's (13), an upright coil condenser's jacket (9), the hand flask's neck (11) and the
separating funnel's bottom collar (4), which it now sits in rather than hanging in a ring at its middle. Glass that
runs past the rod takes a stub straight out to its side: the hot tube at 9, and a coil condenser lying off a still
head's arm, tilted 22.5 degrees, at the height its jacket's middle is where the stub meets it, one part for each way it
faces (`coil_condenser_still_<facing>`; the one `coil_condenser_still` part is gone, and `gen_glass_lab` now deletes
any bench part no piece takes). An empty bench shows the round flask's ring.

**Text.** The flask's tooltip says an empty one scoops a liquid like a bucket and that clicked onto a lab bench it
stands in it, worked as a little tank, an empty hand lifting it out; the Lab Bench's says any piece goes in, a flask
too, and its clamp holds it. The "Lab benches" Ponder scene, now on the flask too, ends with a flask of wood spirit
clicked into the emptied lower bench: "A flask goes in too, liquid and all". The flask quest says it scoops and stands
in a bench. `docs/DESIGN.md` has the rules.

**Tests** (`LabBenchTests`, 3 new). `everyPieceOfGlasswareClicksOntoABench`: each of the eight pieces, a flask from a
stack of three and a flask of 600 mB of ethanol, clicked onto a bench's side, goes into it on its base, not beside it,
one item from the hand; the flask from the stack holds nothing and the other its 600 mB; lifted out, that one is a flask
of 600 mB of ethanol with no kept save, leaving the bench, and set back it goes in again, the hand that set it, its last
flask gone, lifting it straight back out; a flask clicked onto the floor stays in the hand. `aFlaskInABenchIsLabGlass`:
a bucket of water fills it, a pipe draws 250 mB from it, emptied it refuses molten copper and carbon dioxide and fills
to a bucket of water; Silk Touch drops one flask holding its bucket and leaves the bench, spilling nothing; broken by
hand it drops nothing, the bench stays and the water runs beside it. `anEmptyFlaskScoopsUpALiquidLikeABucket`: from a
stack of two, a water source is scooped, gone, one empty flask left in the hand and a flask of a bucket of water in the
inventory; lava is scooped, a bucket of it; molten copper stays a source and the flask empty; a flask of 300 mB of water
scoops nothing. On the final tree, 699 of 699 GameTests plain, 706 of 706 with `-Pcompanions` and 699 of 699 with
`-Pquests` (173 quests); `tools/gen_assets.py` and `tools/gen_quests.py` run again changed nothing, and
`tools/check_zfight.py` found no fights.

**Review.** One round over the whole change found nothing more to fix. Found while building and fixed before the
release: the settling flask's sides lay in the smaller plate's (`tools/check_zfight.py` found 16 fights, now 0), so
its bottom came in half a pixel; the flask's name came from an id worked out once at registration, and now from
`getOrCreateDescriptionId`; and the first full run failed one of the new assertions, which had a flask in a bench
refuse lava, which a flask takes as Hot (now molten copper).

**Checked in game.** On the dev server over RCON, with a client joined in survival: each piece in its bench close up,
every clamp against its glass; the still on one rod, its condenser's stub meeting the jacket; the base from above, the
casing smaller, three boards and all; a water source scooped up, the flask set into a bench and lifted back out; and the
Ponder scene's flask step. The look found one bug: setting the last flask of a stack into a bench leaves the hand an
emptied stack, which the game counts as an empty hand but which still answers as a flask, so an empty hand on any piece
in a bench went on trying to pour from it rather than lift the piece until the hotbar slot changed. Bench glass, the
round flask and the coil condenser now ask whether the hand is empty first, and the test above lifts the flask straight
back out. Pictures in `builds/screenshots/0.69.0`.

Known gaps: a Create deployer holding an empty flask scoops along its view as a player does, so where the block in
front of it is not a source it can reach one a few blocks on (Create keeps its own buckets to the block in front);
goggles call a flask in a bench idle, as it works nothing.

## 105. No pop-up for a log without an axe or a part with no support (0.69.1)

Taran asked on 2026-11-30 at 20:09 UTC: "Can you get rid of the text that pops up on your screen when you try to break
logs without an axe or place a part without a support?" The rules are as they were; only the line above the hotbar
goes. Built on main at 0.68.1 (8605d3ec), then merged with 0.69.0 (39e964e7, the glassware bench) to land as
0.69.1. The rules came from sections 19 and 59.

**Logs** (`LogsNeedAnAxe`). The left-click handler that put "That log needs an axe. A flint hatchet will do" on the
action bar when a player started on a log without an axe is gone. A log still makes no headway without one
(`onBreakSpeed`, section 59). Vanilla's tutorial toast for a new world, reworded in 0.41.0 to "Its logs need a
flint hatchet", is left as it was.

**Shafts and cogs** (`ShaftSupport`, `BlockItemMixin`). `ShaftSupport.hint` is gone with both its calls: placing a
bare shaft or cog where nothing holds it said "Needs a support within N blocks along its axis, or a bracket..." (or
"right beside it" for a span of 1), and, with a bracket in the offhand that couldn't bolt, "Nothing for your bracket to
bolt to...". Item placement is still refused in `BlockItem.canPlace`, and Create's placement helper still in
`onPlace`; a bracket in the offhand is still fitted where it can bolt. A bracket used where it has nothing solid to bolt
to still says so ("Nothing solid beside it to bolt a bracket to"): Taran named only the part, so it was listed to them
and left.

The four lang keys (`mcremix.logs.need_an_axe`, `mcremix.friction_point.unheld`, `mcremix.friction_point.unheld.1`,
`mcremix.friction_point.offhand_unbolted`) are gone from `en_us.json`, `tools/gen_assets.py` and `tools/gen_early.py`.
The GameTests that wanted the text now want the action bar empty: `logsNeedAnAxe` (every refused log, and the axes and
planks that break), `barePartsGoOnlyWhereSomethingHoldsThem` (the fifth copper shaft), `heldCogsKeepCreatesRules` (a
large cog that would clash, with a bracket in the offhand), and the steam engine test whose shaft Create's helper would
lay with nothing to hold it (`FrictionPointTests.saidNothing`, in place of `toldUnheld`).

**Checked** with the GameTests on 0.68.1 (696 of 696 plain, 703 of 703 with `-Pcompanions`, 696 of 696 with
`-Pquests`) and again on the tree merged with 0.69.0 (699 of 699, 706 of 706 and 699 of 699, 173 quests), and with
`tools/gen_assets.py` and `tools/gen_quests.py` run on the merged tree, which changed nothing. The change only takes
text away, so it had no review round or dev client look of its own.

The other action-bar lines that say why something won't go, left as they are and listed to Taran: a bracket with
nothing to bolt to; a steam engine on the wrong boiler and a vat mixer on the wrong vat; the off-roader's chassis with
no room, and its no engine, missing wheel, empty tank, wrong fuel, diesel won't fit, body in the way, no seat and full
tank; a multiblock core's "Needs ..." and "clear the space"; vanilla's cracked furnaces; lighting a furnace, kiln or
Steel Furnace with nothing to burn, a blast furnace with no hearth, air or coke, a hot blast stove with no gas, and a
fire on the moon; a rocket's launch problems, full seats and legs short of sheets to mend them. Status lines (the
off-roader's fuel, a rocket staging and landing) are another kind.

## 106. No pop-up when placing or lighting is refused (0.69.2)

Section 105 listed the other action-bar lines that say why something won't go, and asked Taran whether any should go
too. Taran's answer on 2026-11-30 at 21:03 UTC was "All placing and lighting ones": every placing and lighting pop-up
on the list goes; the off-roader's and the rocket's lines stay. Built on 0.69.1 (main 64879001). As in section 105,
every rule stays as it was: only the text above the hotbar goes, with its lang keys.

**Placing.**
- A bracket with nothing solid to bolt to (`Brackets.placeStanding`, `Brackets.useOn`) goes on nowhere and fits
  nothing, without "Nothing solid beside it to bolt a bracket to".
- A steam engine against another metal's tank is refused, without "%s goes only on %s boilers": `SteamEngines.refuse`
  and `boilerFor` are gone, and so is the mixin method that called them (`SteamEngineBlockMixin.mcremix$sayWhichTank`).
- A vat mixer used on a vat of another metal (`VatMixerBlock`) goes on nowhere, without "%s only fits %s" and the four
  vat names it filled in.
- The off-roader's chassis (`ChassisItem`) goes down only where the whole car fits, without "Not enough room for the
  whole car here".
- A multiblock core used with an empty hand (`SectionCoreBlock.use`) forms its multiblock if nothing is missing and
  nothing stands in the way, and otherwise does nothing: no "Needs ..." list and no "clear the space". Goggles still
  list what it needs and how many cells are blocked (`SectionCoreBlockEntity`), and its ghosts still show where.
  `mcremix.assembly.count` and `.blocked` stay for goggles and JEI; `.needs` and `.clear`, now unused, stay for the
  multiblocks thread's 0.70.0, which uses them again.
- Vanilla's cracked furnace, smoker and blast furnace (`FurnaceLockout`) stay shut with their cold puff of ash, without
  "This furnace is cracked and cold for good..." or, for a villager's workstation, "It cannot cook any more...".

**Lighting.**
- Flint and steel or a fire charge on a Furnace, kiln or Steel Furnace with nothing to burn (`KilnBlock`) makes its
  sound and doesn't catch, without "There is no fuel in it to catch" or "pipe fuel in from underneath first".
- Solid fuel held to a Steel Furnace stays in hand, without "A Steel Furnace only burns fuel piped in from underneath".
  It wasn't on the list, but it is the same furnace's refusal, so it went with the rest.
- A blast furnace section with no furnace under it (`BlastFurnaceSectionBlock`) takes neither a lighter nor, at a top,
  ore, fuel or flux, without "This needs a hearth under it". A whole furnace that won't catch (a stack not built right,
  no air or no coke) and a hot blast stove with no air or no gas (`HotBlastStoveBlock`) stay out without saying why;
  `light()` on each still returns the reason, which the tests read, and the furnace's goggles still show a stack's
  problem (or, on a lone section, that it has no hearth), so those keys stay.
- On the moon (`MoonRules`) flint and steel and fire charges still do nothing and no flame can be set, without
  "Nothing burns without air".

Kept, as the card said: the off-roader's lines (no engine, a missing wheel, an empty tank, the wrong fuel, a diesel
that won't fit, a body in the way, no seat, a full tank, and its fuel gauge) and every rocket line (launch problems,
full seats, legs short of sheets to mend them, staging and landing), and vanilla's reworded tutorial toast.

Lang keys gone from `en_us.json` and the generators that write them (`tools/gen_assets.py`, `gen_car.py`,
`gen_blast_furnace.py`, `gen_rocket.py`): `mcremix.bracket.nothing_to_bolt_to`, `mcremix.steam_engine.fits`,
`mcremix.vat_mixer.fits` and `mcremix.vat_mixer.kind.copper`, `.iron`, `.steel` and `.aluminium`,
`mcremix.offroader.no_room`, `mcremix.furnace.cold`, `mcremix.furnace.workstation`, `mcremix.furnace.nothing_to_light`,
`mcremix.steel_furnace.nothing_to_light`, `mcremix.steel_furnace.piped_fuel_only`, `mcremix.blast_furnace.no_hearth`
and `mcremix.moon.no_fire`. Each GameTest that wanted one of these lines now wants the action bar empty, and still
checks the refusal itself: `bracketsBoltOnlyToSolidBlocks`, `bracketsGoDownOnTheirOwn`,
`anEngineGoesOnlyAgainstItsOwnMetalsTank`, `aChassisGoesDownOnlyWhereTheCarFits`, `furnaceMenusStayShut`,
`aFurnaceBurnsOnlyOnceLit`, `aSteelFurnaceBurnsOnlyPipedFuel`, `aBlastFurnaceTakesAndGivesAtTheRightSections` (which
also checks `light()` names the missing coke and gas, and that a lone section leaves flint and steel unused and ore in
hand), `aCoreSaysWhatItStillNeeds` (goggles), and the rocket tests `sectionsAreBuiltRoundTheirItemsAndStack` (an
oxygen tank's core: goggles name the casing wanted and the blocked cell) and
`onlyAMobWhereItsConeGoesKeepsANoseFromAssembling`. DESIGN.md says so where it described the steam engine, vat mixer
and cold furnace lines.

**Checked** with the GameTests (699 of 699 plain, 706 of 706 with `-Pcompanions` and 699 of 699 with `-Pquests`, 173
quests), again on the tree merged with main at 0.69.3 (fb0f980f, argon tubes coloured by spines), which landed first
(700 of 700, 707 of 707 and 700 of 700; the merged tree takes 0.69.3's number), and with `tools/gen_assets.py` and
`tools/gen_quests.py` run again, which changed nothing. Like section 105, the change only takes text away, so it had no
review round or dev client look of its own.

## 107. Chimney Spider Spines colour argon tubes (0.69.3)

Taran asked on 2026-11-30 at 19:33 UTC, in Exploration Remix's project: "Can you make it so that Chimney Spider Spines
could be used to color argon lamps in Progression Remix?" Their card answers there: a spine keeps its spider's colour
("Its spider's colour"), and the card on how much one spine colours was left open, so it colours a whole joined line,
that card's first option. Exploration Remix 0.29.1 gives each spine its spider's colour; this is the tube's half. Built
on main at 0.69.1 (64879001); 0.69.2 (#64) was open, so this takes 0.69.3.

**The spine.** Exploration Remix's Chimney Spider Spine is the item `explorationremix:chimney_lurker_fang`. Since its
0.29.1 a spine keeps the colour of the spider it came from, the neon of its vent, as the string tag
`"explorationremix:neon"`: `magenta`, `violet`, `lime` or `light_blue`. A spine from before has no tag. This mod does not
depend on Exploration Remix: `TubeColour.ofSpine` matches the item by its registry id and reads the tag, so without
Exploration Remix there are no spines and every tube glows violet as before.

**The colour** (`TubeColour`, `ArgonTubeBlock.COLOUR`). The tube's block state has a `colour`: `violet` (argon's own,
the default, so tubes already placed keep their look), `magenta`, `lime` or `light_blue`, each with the colour Exploration
Remix gives its spiders, its map colour (purple, magenta, light green, light blue) and its words.

- **Using a spine** (`ArgonTubeBlock.use`). A coloured spine used on a tube colours its whole line: the tube and each
  tube joined on along its axis either way (`line`, up to 256 each way, never into an unloaded chunk), each staying lit
  or dark as it was (`colour`, with a puff of dust in the colour at each tube that changes). One spine is used up, none
  in creative, with the dye sound. On a line already all that colour it does nothing and the spine is kept; a spine
  with no colour does nothing, and anything else in the hand does what it did.
- **Setting a tube on a line** (`getStateForPlacement`). A new tube that joins a line takes the colour of the tube it
  joins at its negative end, or else at its positive end, so a coloured line can be lengthened without another spine.
  One set between two lines of different colours takes the first's; a spine then colours the joined line whole.
- **Goggles.** A tube's goggle tooltip names its colour ("Colour: Magenta", in the colour), and "Glowing, 20 mA" is in
  the tube's colour, not light purple.
- **The look** (`tools/gen_decor.py`). The gas in the bore is drawn in each colour (`tube_glow`: its colour, a paler
  core, the same grain as violet's; violet's texture is unchanged), with a lit model for each
  (`argon_tube_lit_<colour>`, the violet one's child) chosen by `colour` in the multipart. Unlit, a tube looks the same
  in every colour, as only the electrode wires show. The item stays violet. The tube's tooltip summary now ends "A
  _Chimney Spider Spine_ from Exploration Remix, used on a tube, lights its _whole line_ in its spider's colour."

**Tests** (`DecorTests.aSpineColoursAnArgonTubesWholeLine`): each colour a spine can have is a tube's; a spine with no
colour, a stick and another item's id with a spine's tag give none; a line of three, one of them lit, turns magenta,
the lit one staying lit, while a tube lying across the line's end and one beyond a gap stay violet; a magenta tube is
magenta on maps; colouring a line already magenta changes nothing; a tube set by a player against the line's end, filling
the gap, is magenta, and the joined line of five then turns lime whole.

**Checked** with the GameTests (700 of 700) and `tools/gen_assets.py` run twice, the second run changing nothing, and
`tools/check_zfight.py` (no fights). Each of the tube's 96 states was checked offline to draw exactly one lit model when
lit, in its colour, and none when dark, with every model and texture present. Not checked: the coloured glows in a
client, and a real spine in hand, which needs Exploration Remix loaded (`-PexplorationRemix`).

## 108. Multiblocks formed from their blocks, rocket sections whole again, and the furnaces redrawn (0.70.0)

Taran asked on 2026-11-30 at 19:52 UTC: "Can you revert this change for rocket parts? For the rest of them, launch pad
included, make them form when you place the right blocks down, rather than being blocks of their own. Also have the
blast furnace look more like the blocks it's made of." Then at 20:00 UTC: "Make sure the blast furnace texture has good
shading and details", and in the project chat: "Can you draw some better shading on the arc furnace textures?" This
undoes most of section 98 (0.63.0). Built on main at 0.68.1 (8605d3ec), then merged with 0.69.0 (39e964e7), 0.69.1
(cdfc83c6), 0.69.2 (95cddff7) and 0.69.3 (510cbc05).

**Rocket sections whole again** (`RocketSectionItem`, `RocketSectionBlock`, `RocketEngineBlock`). The engine, the
kerosene, oxygen and hydrogen tanks, the decoupler, the cargo hold and the nose are as they were in 0.62.1: each item
sets its whole section down square on the one under it, any part broken breaks the section, which drops once (from its
core for a player with the right tool, from the part broken by a drill or an explosion), a sneaking wrench picks it up
from any part, and an engine with crumpled legs drops and goes down crumpled. Their Mechanical Crafter recipes, loot
tables, JEI pages, quests and Ponder steps are 0.62.1's. Their cores, hulls and blueprints are gone. One thing differs:
a section with no room to go down no longer says what is in the way on the action bar, as no placing refusal does since
Taran's card in the "Remove pop-up hint messages" thread (0.69.2); the item stays in the hand.

**Formed from ordinary blocks** (`assembly/Blueprint`, `assembly/Assembly`). The other seven multiblocks have no core
and no item that sets anything down: each forms when the last of its blocks goes in, in any order.

- **Arc Furnace** (`ArcFurnaceLayout.BLUEPRINT`): nine Industrial Iron Blocks for its deck; Create's Metal Girders for
  its four corner posts, three blocks tall, and its gantry; eight Copper Casing round where the vessel goes, two courses
  of four, the vessel's middle and the space over it left open; and a Power Grid Transformer Core at the gantry's back
  east corner, where its transformer stands. The gantry and transformer fit only one way round, so it faces whichever
  way it was built.
- **Blast furnace** (`BlastFurnaceSection.blueprint`): the hearth a floor of nine Bricks under a ring of eight Steel
  Casing round a Crucible, the crucible standing for the iron it holds; the bosh a ring of eight steel pipes; a stack
  ring four Bricks on its sides and four Steel Casing at its corners; the top Steel Casing on its sides round a Hopper,
  its charging hopper, with steel pipes at its corners for the uptakes. The bosh's and a ring's middles are left open.
  Each is the same all round, so the hearth faces whoever built it; a section on another forms only square on it
  (`Blueprint.footing`) and faces as it does, and a hearth rebuilt under its bosh faces as the bosh does
  (`Blueprint.prefers`).
- **Hot blast stove** (`HotBlastStove.BLUEPRINT`): a plinth of three Bricks with a steel pipe at its fourth corner, for
  its burner's gas, twenty Steel Casing in five courses on it, and the layer over them left clear for its cone. Its
  burner goes on a side the pipe is at, the pipe on its right as you face it, so it faces whichever way that puts it.
- **Launch pad** (`RocketSection.PAD`): eight Steel Casing round a block of Create's Andesite Bars, its grate. It faces
  whoever built it, its flame trench running towards them.

A block set down by a player or a deployer, or one broken out of a cell a multiblock leaves open, has every multiblock
it could finish looked at, at the end of that tick (`Assembly.onPlace`, `onBreak`, `tryAt`): every blueprint that uses
that block, every part it could be and every way the whole could face. It forms when every block is in, every open cell
is clear of blocks, and no one stands where the formed multiblock would; with someone in the way it looks again every
half second for 30 seconds (`Assembly.WAITING`). Forming sets every cell to its formed part with a clank, a puff from
each block that went in, and then looks at whatever was built on top of it waiting for something to stand on, so a
furnace built bottom up out of order forms section by section once its hearth does.

**Telling what's missing** (`Assembly.guess`, `AssemblyGhosts`). With no core to look at, a builder holding one of a
multiblock's blocks, and looking at a block of it, is shown the rest of the one it looks most like the start of: the one
with the most of its blocks in, at least half of them and at least three, of at least two kinds, or the next section
that goes on a formed one looked at. Its missing blocks show where they go as breathing ghosts and anything in the way
is outlined in red, as in 0.63.0. Goggles show any begun with three of its blocks in, and also say on the action bar
what it still needs: "Blast Furnace Hearth: Needs 6 Steel Casing", the goggle list the core's tooltip gave. The core's
"Needs ..." line on a click is gone with the core.

**Coming apart** (`Blueprint.removed`, `Blueprint.drops`). As in 0.63.0: taking any block of a formed multiblock away
turns every other block back into what it was built of, pipes, girders and bars joining up again with what they stand
beside, and the block taken drops what was built into its place (a brick, casing, pipe, girder, crucible, hopper, bars,
iron block or transformer core) as an explosion lets it, nothing by hand where its tool is needed; an open cell drops
nothing. What the multiblock held goes as it did.

**What they are shown as** (`BlueprintIcon`, `ModAssembly.icon`). The items `arc_furnace`, `blast_furnace_hearth`,
`_bosh`, `_stack`, `_top`, `hot_blast_stove` and `launch_pad` keep their ids for JEI, Ponder and the quests, but no
recipe makes them, no creative tab holds them and they set nothing down. Each is named after its formed block, its
tooltip says "Built of 9 Bricks, 8 Steel Casing, 1 Crucible", and JEI, given them at runtime, gives each an info page
with the same bill. The 0.63.0 cores (`SectionCoreBlock`, `SectionCoreBlockEntity`, `SectionCoreItem`,
`registry/Cores`), their models and textures, and the recipes of the blast furnace's sections, the stove, the Arc
Furnace and the pad are gone; `tools/gen_assembly.py` writes only the text. The Arc Furnace's quest looks at any block
in the new block tag `mcremix:arc_furnace` (its transformer and its parts), the pad's at the pad, and the blast
furnace's and the launch's text says each is built from its blocks. The Ponder scenes build each from its blocks a layer
at a time, the rocket's intro its pad, and form it once the last goes in.

**The blast furnace drawn in its blocks' looks** (`tools/gen_blast_furnace.py`). Every face is painted as the block
built into it, shaded as Create shades its own: the hearth's and stove's plinths and the taphole and slag notch arches
vanilla's Bricks (`bricks_at`: courses four pixels tall, bricks eight long, pale mortar, one brick in five a shade
lighter; the arches ringed with voussoirs on end), the hearth's jacket and the stove's shell Steel Casing panels
(`casing_at`: the casing's frame two pixels wide, lit along its top and left, shadowed along its bottom and right, a
bolt in each corner, the panel dark), the bosh standing Steel Pipes shaded round with a flange at top and foot, under a
bustle pipe shaded the same way with a flange at each block's joint, a stack ring Bricks on its side flats and casing on
its corner flats (as it is built), the top's cone three courses of casing plate up to the hopper's iron mouth, and the
uptakes and ducts Steel Pipe, lighter towards their flanges, rims lit. Each flat darkens a shade towards its edges so
the octagons read round. The fire brick of the old stack rings is gone (`fire_brick.png`).

**Better shading on the Arc Furnace** (`tools/gen_arc_furnace.py`). The vessel's steel takes a sheen across each face,
lit off-centre; its cooling panels are four-pixel tubes, each lit along its top; the roof's rings are lit on the side
towards the light and shadowed away from it; the refractory is mottled and darkens towards its edges; the delta ports
are bevelled; each electrode is shaded round, brightest a pixel in from its lit edge; the clamps are bevelled; the
copper bus bars are lit along their top and left and shadowed along their bottom and right, with brushed rows; the
transformer is shaded down the rows its model shows (2 to 7), its top bevelled and bolted; the insulators glint; and
each deck plate is a shade darker across its lower right half. The first pass, checked in game, read almost the same as
before, so the sheen and the electrodes' highlight were strengthened and the roof's rings lit one side.

**Review.** One round over the whole change. One of the new tests put three sections' last blocks where their first part
lies only when facing north, for a hearth built facing east and a ring and a top laid facing east and west, so none of
the three formed; it now puts each where that part is. The no-room line came out as above. The first full run (702 of
703) found the hearth's case, and the next, with companions (709 of 710), the ring's and top's; three runs stopped at
start-up on Registrate's "Found unused register callbacks", a known dev-only flake, and ran on a retry.

**Tests** (`AssemblyTests` 7, replacing 0.63.0's 3; `ArcFurnaceTests`, `BlastFurnaceTests` and `RocketTests` rewritten
where they built round a core). `eachMultiblockFormsWhenItsLastBlockGoesIn`: the Arc Furnace with its transformer core,
the stove with its steel pipe (faced east, as built), the pad with its bars, each facing as built or towards its
builder; a hearth's last brick, by someone looking west, forms it facing east, and the bosh, ring and top already built
on it form with it, one on another, facing as it does. `everyMultiblockComesApartIntoWhatItWasBuiltOf`: each, formed,
broken at a block, turns back into its blocks and drops that block once.
`aBlockInAnOpenCellKeepsItFromFormingUntilBroken`: dirt in a bosh's middle keeps it apart until a player breaks it out.
`someoneInTheWayHoldsItUntilTheyMove`: a chicken in a bosh's middle holds it until it is moved.
`aHalfBuiltMultiblockIsGuessedAndSaysWhatItNeeds`: a few bricks and casings in a hearth's pattern, a casing in hand,
show the hearth and what it needs; a lone row of bricks shows nothing; a formed hearth through goggles shows the bosh.
`aSectionFacesAsTheFurnaceItGoesInto`: a section faces as the one under it, whoever builds it; a hearth rebuilt under
its bosh faces as the bosh; a bosh on nothing, or a top on a bosh, never forms.
`whatAMultiblockIsShownAsSetsNothingDown`: the icons are in no tab, no recipe makes them, they set nothing down and say
what they are built of. `anArcFurnaceFormsWhenItsLastBlockGoesIn`: built in any order, transformer last facing north, a
deck block last facing east. `aBlastFurnaceIsStackedFromSectionsEachFormedFromItsBlocks` and
`aHotBlastStoveFormsFromItsBlocksAndComesApart` as their names say, the stove's gas going off as a cloud. The rocket's
tests are 0.62.1's, with `sectionsArePlacedWholeAndSquare` building its pad from its blocks and wanting no word on the
action bar where a tank has no room. On the final tree, merged with 0.69.3: 704 of 704 GameTests plain, 711 of 711 with
`-Pcompanions` and 704 of 704 with `-Pquests` (173 quests); `tools/gen_assets.py` and `tools/gen_quests.py` run again
changed nothing. Merged with 0.69.2 only, 703 of 703 plain, 710 of 710 with companions and 703 of 703 with quests.

**Checked in game.** A dev server driven over RCON and a client joined to it, 1280x720: two whole blast furnaces with
their stoves and a third built of its blocks beside them, unformed, to see each section against what it is built of; the
furnaces from the front and from above; and the Arc Furnace whole, and before and after its shading side by side.
Pictures in `builds/screenshots/0.70.0`. `tools/check_zfight.py`: 0 fights.

Known gaps: only a block set down by a player or a deployer, or broken out of an open cell by a player, sets a
multiblock forming, so blocks put in by a schematicannon, a contraption or a command need one more set by hand; an Arc
Furnace or stove built mirrored never forms (each fits one way round); a fifth stack ring still forms, though the
furnace works with four at most; a crucible, hopper or pipe built in keeps nothing it held; and the goggles' action-bar
line is the one multiblock pop-up left.

## 109. Synthetic rubber: ethanol over a zinc catalyst, squeezed with sodium (0.71.0)

Taran asked on 2026-11-30 at 19:54 UTC: "Can you add a way to get rubber synthetically without jungle trees?" Rubber
came only from latex tapped from living jungle trees (0.48.0, section 70). Built on main at 0.68.1 (8605d3ec), then
merged with 0.69.0 (39e964e7), with 0.69.1 (cdfc83c6, pull request #63), with 0.69.2 (95cddff7, pull request #64,
section 106), with 0.69.3 (510cbc05, pull request #65, section 107) and with 0.70.0 (20541d7f, pull request #67, section
108, the shared source then). Two cards went to Taran with it, built on Claude's picks at first; Taran kept one pick and
widened the other (below).

**The route** (`tools/gen_rubber.py`; card 2, Claude's pick: ethanol over a zinc catalyst). Lebedev's process of 1932
and the Buna rubber made from it, each step one the player already knows:

- **Zinc Catalyst** (`ModCar.ZINC_CATALYST`): four zinc oxide and an alumina pressed into two
  (`compacting/zinc_catalyst`), as the Iron Catalyst is iron nuggets and alumina.
- **Butadiene** (`Chemical.BUTADIENE`, a gas, so no bucket): ethanol over the zinc catalyst lying in a Steel Furnace's
  chamber at Hot gives 125 mB of butadiene and 125 of hydrogen for every 250, 100 ticks a batch, the catalyst wearing
  an item every 16 buckets (`steel_furnace/butadiene`; two ethanol give a butadiene, a hydrogen and two water, the
  water going up the chimney as ethylene's does). Over alumina ethanol still gives ethylene: the catalyst lying in the
  chamber picks the job (`SteelFurnaceRecipe.pick`), as for reforming and cracking naphtha. A hot tube does it too,
  250 mB at a time, and `HotTubeBlockEntity.find` now picks its job by its catalyst the same way. Before, it took the
  first job that took the fluid, so with two ethanol jobs a tube holding the zinc catalyst could have stood waiting for
  alumina.
- **Butadiene from cracking** (card 2, Taran's answer: both). Naphtha cracked with steam at Searing still gives 150 mB
  of ethylene and 100 of fuel gas a batch, and now gives off 25 of butadiene too, a sixth of the ethylene as a real
  cracker's C4 cut is (`steel_furnace/naphtha_cracking`). A Steel Furnace recipe may give a third fluid
  (`SteelFurnaceRecipe.givenOff`): it goes into the byproduct tank that firing fills (`KilnBlockEntity.giveOff`, now
  protected), for a pipe to draw off, and with no room there it burns off at the chimney, as coal's tar does, so a
  cracker that pays it no mind keeps running. Hot tubes take no job that gives off a third fluid. JEI shows it as a
  third result, its tooltip saying where it goes.
- **Polybutadiene** (`ModCar.POLYBUTADIENE`): butadiene squeezed in a Pressurizer at 256 RPM or faster, no heat wanted,
  with 5 mB of molten sodium piped in beside every 125 mB (a second fluid, in its own tank), 80 ticks a bale at 256
  (`pressurizing/polybutadiene`): sodium-made polybutadiene was the Soviet SK-B and the German Buna, BUtadiene and
  NAtrium.
- **Rubber**: four polybutadiene mixed hot with sulfur cure into four Rubber (`mixing/rubber_from_polybutadiene`), the
  item raw rubber cures into, so tyres, wheels and everything rubber goes into take either (card 1, Claude's pick: same
  rubber, same tyres).

A bale is worth a raw rubber, so a tyre's six rubber take 1,500 mB of ethanol this way, as many millibuckets as of
latex the tap way.

**Butadiene let loose** (`ButadieneCloud`, `ModEntities.BUTADIENE_CLOUD`, `Gases.escape`). Twice as heavy as air, it
sinks and pools as the faintest warm haze, a bucket's worth hanging fifteen seconds; it harms nothing that breathes
it, but flashes at a flame as fuel gas does (`FlammableGasCloud`).

**Pictures** (`tools/gen_rubber.py`). Polybutadiene is a bale of pale amber, three quarters on as synthetic rubber is
baled, with a gloss streak across its top and a glint on its front edge, drawn in `gen_car_items`' rows of letters
(`gen_car_items.texture` now takes art from another file). The Zinc Catalyst is a heap of six pressed tablets in zinc
oxide's cool white, each a short disc with its rim in shade, creased where one lies over another. Outlines take the
colours beside them by 0.65.0's rule (0.45 on the lit sides, 0.36 on the shaded, 0.5 in a gap the tablets close
round), never near-black. Butadiene's fluid is a colourless gas's (`gen_assets.CHEMICALS`, `GASES`).

**Formulas** (`gen_formulas`). Butadiene shows CH2=CH-CH=CH2 as a skeletal zigzag (C4H6), and polybutadiene its chain,
the double bond moved to the middle of each unit ((C4H6)n). Polyisoprene's drawing is now on raw rubber and latex
only: cured rubber and tyres may be either chain, so they show neither.

**Text.** Tooltips for the Zinc Catalyst and Polybutadiene; the Steel Furnace's fluid jobs and the hot tube's list
ethanol over the zinc catalyst (`gen_gasoline.lang`, which owns them). A Ponder scene, "Making rubber from ethanol"
(`CarScenes.synthetic`, `ponder/rubber/synthetic.nbt`: on a 5x5 plant floor, a Steel Furnace fed ethanol from a tank
behind it, its top piped over in steel to a Pressurizer turned by a motor between the two, and a tank of molten sodium
on its far side piped into the vessel's, all in a row the camera sees side on), six boxes, on the catalyst,
polybutadiene and Rubber; Rubber shows the tree tap's scene too. A quest, "Synthetic Rubber", in the off-road chapter
after Polyethylene and Molten Sodium, its task a polybutadiene. The Rubber quest now opens when either the Tree Tap or
Synthetic Rubber is done (FTB Quests' `dependency_requirement: "one_completed"`, written for a quest given `any_dep` in
`tools/gen_quests.py`), so its lines to the vinegar and sulfur quests went (the synthetic way needs no vinegar), and its
text says polybutadiene cures the same way. Its key, title and task are unchanged, so its progress stays. For cracking's
butadiene: the Steel Furnace's tooltip, the cracking Ponder scene's products box, a box in the synthetic rubber scene
("Cracking naphtha gives off a little butadiene too"), and a line each in the Synthetic Rubber and Cracking Naphtha
quests.

**Cards** (2026-11-30, about 20:20 UTC; the build is on the picks). (1) Synthetic tyres: the same rubber and the same
tyres (built), or tyres of their own that roll easier but grip worse in the rain; Taran chose the same rubber and the
same tyres at 21:09 UTC. (2) Butadiene's source: ethanol over a zinc catalyst (built first), naphtha cracking giving a
third gas off every ethylene plant, or both; Taran chose both at 21:09 UTC, and cracking's butadiene was added (above).

**Tests** (`RubberTests`, 6 new, and one more check in `CrudeOilTests`). `ethanolOverTheZincCatalystGivesButadiene`: two
Steel Furnaces burning wood spirit, each fed 500 mB of ethanol, one with the zinc catalyst in its chamber and one with
alumina, give 250 mB of butadiene and 250 of hydrogen, and 500 of ethylene; hot tubes over a fire, 250 mB each, give 125
and 125, and 250 of ethylene with no butadiene; a pipe draws the butadiene off the furnace.
`withNoCatalystEitherNamesBoth`: a furnace and a tube fed ethanol with neither catalyst there both name alumina and the
zinc catalyst in their goggles. `naphthaCracksWithSteamIntoEthyleneAndFuelGas` (`CrudeOilTests`) now also finds 50 mB of
butadiene given off into the byproduct tank by its two batches, which a pipe draws off;
`butadieneFromCrackingBurnsOffWithNoRoom`: a batch cracked with the byproduct tank already full of butadiene still goes,
its ethylene and fuel gas into their tanks, and the furnace burns the butadiene off, the tank still holding its bucket.
`butadieneWithSodiumSetsIntoPolybutadiene`: at 256 RPM, 250 mB of butadiene and 10 of molten sodium, piped in at the
vessel's sides, set into two bales, the tanks empty; with no sodium a Pressurizer waits, and at 128 RPM it is too slow.
`theCatalystPressesAndPolybutadieneCuresIntoRubber`: the four recipes load, the catalyst presses two to a batch and four
polybutadiene cure into four rubber. `butadieneLetLooseSinksAndFlashesAtAFlame`: a bucket let loose high up hangs as one
cloud and sinks, a pig in it unharmed, and one by a campfire flashes, setting an armour stand alight. On 0.71.0 alone
and once merged with 0.69.2, 705 of 705 GameTests plain, 712 of 712 with `-Pcompanions` and 705 of 705 with `-Pquests`
(174 quests); on the final tree, merged with 0.69.3 and 0.70.0 too, 710 of 710, 717 of 717 and 710 of 710;
`tools/gen_assets.py` and `tools/gen_quests.py` run again changed nothing, and `tools/check_zfight.py` found no fights.

**Review.** One round over the whole change. It found one thing to fix: with ethanol fed and neither catalyst there,
a Steel Furnace's or hot tube's goggles named whichever of alumina and the zinc catalyst the game happened to list
first, so a furnace whose alumina wore out could have asked for zinc. They now name every catalyst that would do,
"Needs Zinc Catalyst or Alumina in the chamber" (`SteelFurnaceRecipe.catalystNames`, `mcremix.goggles.either`), and
`withNoCatalystEitherNamesBoth` checks both machines. Two comments were tidied.

**Checked in game.** On the dev server over RCON, with a client joined: the Zinc Catalyst and Polybutadiene in the
inventory beside raw rubber and rubber, and their tooltips, polybutadiene's with its formula; JEI's Steel Furnace page
for the catalyst (it and ethanol in, butadiene and hydrogen out, Hot, 5 s) and Pressurizing page for polybutadiene
(butadiene and molten sodium in, 256 RPM, 4 s); after Taran's answer, JEI's cracking page with butadiene as a third
result and its tooltip; the Ponder scene through all six boxes, cracking's among them; and a Steel Furnace fed
ethanol with nothing in its chamber, its goggles reading "Needs Zinc Catalyst or Alumina in the chamber". The look found
one thing: the first layout hid the molten sodium tank behind the Pressurizer, so the build was laid out in a row the
camera sees side on (the motor between the furnace and the Pressurizer, the sodium tank on the Pressurizer's far
side), and the sodium step's box moved off the build. Pictures in `builds/screenshots/0.71.0`.

Known gaps: the Rubber quest opens on either way to rubber, so it no longer waits for the vinegar and sulfur quests
(FTB Quests can't say "either of these, and that one"); a Steel Furnace keeps one wear count for whatever catalyst
lies in it, so wear run up on alumina carries over to the zinc catalyst, as it did between naphtha's two jobs; with
both catalysts in its chamber, which job a furnace does depends on the order the game lists its recipes in; and a
cracker whose butadiene nobody draws off flares it at the chimney every batch once its byproduct tank is full, with
the black smoke and the whoosh coal's tar has, and its tar from firing has nowhere to go while butadiene fills the
tank (or the other way round).

## 110. Ilmenite only in the bottom two thirds of the Basalt Galleries (0.71.1)

Taran asked on 2026-11-30 at 21:09 UTC: "Can you keep Ilmenite from generating above the lower two thirds of the lower
Basalt Galleries with the Exploration Remix mod?" "The lower Galleries" is what Exploration Remix calls its bottom
layer, the Basalt Galleries (its old 288-row bottom layer was split in its 0.5 into the Wasteland over the Galleries):
y -641 down to the bedrock at -784, 144 rows. Their bottom two thirds are the 96 rows from -784 up to -689, so in a
world that reaches them ilmenite now lies at y -689 or lower and nowhere else in the overworld: the Galleries' floors,
the high ground over them and the walls between the halls, all of which the lava's flood covers every 20 minutes.
Built on 0.69.2 (95cddff7), then merged with 0.70.0 and main's 0.69.3 (main ca80fb72) and with 0.71.0 (main
1df4608d, which is the shared source), all of which landed first. Exploration Remix needs no change: it makes no
ilmenite of its own.

**Where ilmenite came from** (sections 56 and 82). Two formations of mcremix's ore bodies: seams in the deepslate and
tuff at y -60 to -16 under every biome (`Formation.ILMENITE`), and with Exploration Remix thicker seams through the
Wasteland and the Galleries (`ILMENITE_DEEP`, centred from y -780 to -500 in four stacked slices). Nothing else makes it
in the overworld: the conversion pass turns no vanilla ore into ilmenite, and Exploration Remix's own veins write only
gold, copper, iron and diamonds. The moon's beds are the moon's.

**What changed** (`ores/Formation.java`, `ores/OreBodies.java`).
- `ILMENITE_DEEP` is one body at most in each 176-block cell (in 70% of them, as before), centred from y -776 to -707:
  the bottom slice, where the lowest of the four sat. A seam body reaches at most 17 blocks over its centre (five seams
  six apart, a seam's half thickness and its 3-block wave), so the whole of it lies at y -689 or lower. A new
  `Spec.ceiling(y)` stops `OreBodies.highest` drawing anything of a body set by height over that line whatever its
  shape, in case the sizes change one day.
- `ILMENITE` takes a new `Spec.onlyWhereBottomAbove(-689)`: it is drawn only in a world whose bottom is above y -689,
  one without the deep layers. Such a world would otherwise have no titanium at all, and the rocket that reaches the
  moon, where the only other titanium ore is, is built of it, so the deepslate's seams stay there (Claude's reading;
  Taran's ask is about a world with Exploration Remix). `OreBodies.drawnIn` holds both of a formation's checks: its heights within the
  world's, and this.
- `Formation.Galleries` holds the Galleries' bounds, Exploration Remix's defaults as for every deep formation, and the
  top of their bottom two thirds (`ILMENITE_TOP`, -689).
- This leaves about a quarter of the deep seams there were: the Wasteland's and the Galleries' top third are gone, and
  the bottom slice is as rich as before.

**What says so.** Ilmenite's tooltip: "Black titanium ore, in seams low in the _Basalt Galleries_, from y -689 down
(deep in the _deepslate_ without them)". The Black Sand quest's text (its key, title and task unchanged, so it keeps
its id; book `ed39558ee035a4aa` with 0.71.0's quests), with a few words on the lava's tide. DESIGN.md's titanium chain, real ores list,
deeper-is-richer and Exploration Remix entries and a section of its own, and the README's titanium paragraph.
`tools/gen_ores.py` and `tools/gen_quests.py` carry the new text; both run on the tree changed nothing more.

**Tests.** New `OreTests.ilmeniteLiesOnlyInTheGalleriesBottomTwoThirds`: the Galleries are y -641 to -784 and the line
is -689; the deepslate's seams are drawn in the flat test world (bottom -64) and not in a world reaching -784, the
Galleries' seams the other way round, and magnetite, coal, the Wasteland's gold and the deep native copper are still
drawn in a deep world; no vanilla ore is turned into ilmenite; every formation that can make ilmenite and is drawn in a
deep world is `ILMENITE_DEEP`, with its ceiling at -689; over 256 cells its bodies are in at least a third, each lies
wholly at -689 or lower and is drawn no higher, and they hold ilmenite. `titaniumComesOnlyFromMinedIlmenite` keeps its
check of the deepslate's seams, now for a world without the deep layers. On the final tree, merged with 0.71.0: 711 of
711 GameTests plain, 718 of 718 with `-Pcompanions` and 711 of 711 with `-Pquests` (174 quests); merged with 0.69.3 and
0.70.0 only, 705, 712 and 705; on 0.69.2, 700, 707 and 700.

**Counted on a dev server.** `./gradlew runServer -Pcompanions -PexplorationRemix=<jar>`, with Exploration Remix 0.29.0
(its main, 695fbe61, as a dev jar zipped from its build as in section 56) and RCON on, a new world on seed 20261130:
the log said "Deep world installed: overworld now spans y -784 to 319". Two areas of 16 by 16 chunks were force-loaded,
x 0 to 255 by z 0 to 255 and x 192 to 447 by z -32 to 223, each holding a planned body of the Galleries' seams (found
from the seed with a copy of `Hash` and `Body.plan`'s first rolls), and every ilmenite ore in them was counted by
`fill <a chunk, 128 rows at most> minecraft:glass replace #mcremix:ores/ilmenite`, band by band, the reply giving how
many it filled:

| Rows | Ilmenite ore |
| --- | --- |
| y -784 to -700, the Galleries' bottom two thirds | 1,189 (780 and 409) |
| y -699 to -689, its top rows | 0 |
| y -688 to -641, the Galleries' top third | 0 |
| y -640 to -497, the Wasteland | 0 |
| y -496 to -65, the Deep Gardens, the Blue Reaches and the bands | 0 |
| y -64 to 0, the deepslate | 0 |
| y 1 to 319 | 0 |

The glass then showed where it lay: y -763 to -740 in the first area (a body centred at -751) and -719 to -704 in the
second (one centred at -710), the highest 15 rows under the line. The old code would have had seams there up through
the Wasteland too (bodies planned at y -700, -633 and -540 in the first area alone) and in the deepslate (two bodies,
at y -19 and -52).

Known gap: the bounds are Exploration Remix's defaults, as for every deep formation; a world whose Galleries were made
taller by an old settings file (Exploration Remix puts it back to 144 rows since its 0.24.2) would keep ilmenite at the
same heights, no longer its bottom two thirds.

## 111. Bigger Mechanical Crafter recipes for the rocket (0.71.2)

Taran asked on 2026-11-30 at 19:56 UTC: "Can you make bigger recipes for rocket parts using the mechanical crafter?" The
sections' recipes had been Create's smallest crafter grids: three by three for the tanks, the decoupler and the hold,
five by five for the engine and the nose. Built on main at 0.68.1 (8605d3ec), then merged with 0.69.0 (39e964e7, the lab
bench follow-ups), 0.69.1 (64879001), 0.70.0 (ca80fb72, section 108, which carries 0.69.2 and 0.69.3), 0.71.0 (1df4608d,
section 109) and 0.71.1 (06b78fbd, section 110) to land as 0.71.2. The launch pad has had no recipe since 0.70.0,
formed from its blocks, and keeps none.

**Side views** (`recipes()` in `tools/gen_rocket.py`). Each section's recipe is a picture of it from the side, seven
crafters wide and about three rows for each block it stands: the decoupler 7x3 (21 items), the kerosene, oxygen and
hydrogen tanks and the cargo hold 7x5 (31 each), the engine 7x7 (46) and the nose 7x9 (45). Each is drawn in the
section's own skin, the hull 0.63.0 had built round its item, between the brass bands its joints wear, round what works
inside it:
- The engine: a steel pipe and pump for the kerosene and an aluminium pump and pipe for the liquid oxygen, either side
  of the spark plug, over a titanium chamber; its steel bell flares out under that between fins of titanium plating in
  a steel-cased frame, with a gap in the middle of its mouth.
- The tanks: three fluid tanks in a skin, with a feed pipe out of the bottom band. Kerosene's is titanium plating round
  steel tanks and a steel pipe, liquid oxygen's aluminium casing round aluminium tanks and pipe, and liquid hydrogen's
  wool round aluminium sheets, aluminium tanks and pipe.
- The decoupler: two titanium flanges bolted in brass, with charges of gunpowder and precision mechanisms between
  pistons at its rim, as it parts with a bang.
- The hold: a steel-cased double chest with a bulkhead between its halves and brass funnels at its hatches, banded top
  and bottom.
- The nose: a titanium cone up to a brass tip over a brass band, and the cabin under it: the integrated circuit over the
  CRT, a glass pane porthole either side and three seats abreast.

Blanks fall only at the edges (the engine's bell mouth, the rounded corners of the tanks and the hold, the nose's cone),
as in Create's own crafter recipes, so no crafter in the middle of a wall needs covering. Steel on the kerosene side and
aluminium on the cold side follow the rule that steel and iron pipes, pumps and tanks crack carrying anything cryogenic
(`mcremix:cracks_in_cold`), so the recipe shows which metal takes which. Nothing else makes a section; the recipes
accept their mirror images, as Create's do. The Rocket Engine quest now names the two pumps; its tasks are as they
were.

**Checked**: `tools/gen_assets.py` and `tools/gen_quests.py` run on the merged tree changed nothing under
`src/main/resources`, and against main the change is the seven recipes, the engine quest's text and the book's hash;
GameTests 713 of 713 plain, 720 of 720 with `-Pcompanions` and 713 of 713 with `-Pquests` (174 quests), 0.71.1's 711,
718 and 711 and two new ones; merged with 0.70.0 only, 706, 713 and 706; on main at 0.68.1 before the merges, 698 of 698
plain. The new tests (`RocketRecipeTests`):
- `rocketSectionsAreDrawnBigOnTheMechanicalCrafter`: each section has a Mechanical Crafter recipe of the right size
  making it, and no other recipe makes it; the kerosene tank takes something that cracks in the cold and the oxygen and
  hydrogen tanks nothing that does; the engine takes a steel pump, an aluminium pump and a spark plug, the nose three
  seats, a circuit, a CRT and a glass pane, and the decoupler gunpowder.
- `everySectionComesOffAWallOfCrafters`: seven walls of real Mechanical Crafters side by side, each laid out as its
  recipe is drawn, gaps and all, every crafter passing its item along the shortest way to the bottom of the middle
  column; each filled with what its slots take and turned at 96 RPM by a creative motor through a cogwheel, and each
  puts its section into a chest under its last crafter. Without the chests it failed about one run in three: with
  nothing under it, the last crafter drops the section out of its face with a random push, which can carry it a block
  and a half, out of the box the test looked in or off the platform's edge. Twelve copies of the test, logging where
  each section went, found every wall had made its section and four of the twelve had one lie outside the box. It also
  first turned the walls at 256 RPM, past the 96 that is brass's Stability (the crafter is a brass machine; section
  33), where a crafter grinds for three or four seconds and breaks; at 96 nothing grinds.

In a dev client joined to a dev server driven over RCON, JEI's Mechanical Crafting tab showed all seven, the nose's
grid scaled down to fit. A wall of 45 crafters laid out as the nose's recipe, filled with what each slot takes and
turned at 96 RPM through a cogwheel, drew its items in to the middle column, slid the picture of the nose down it and
put out a Rocket Nose under the wall in about six seconds. Pictures and a film in `builds/screenshots/0.71.2`.

Known gaps: fired (tinted) titanium plating isn't taken where plating is.

## 112. Benches that hang off each other and come down like scaffolding (0.72.0)

Taran asked on 2026-11-30 at 21:14 UTC: "Can you make a bench placed on the side of another bench connect horizontally
and not have a base? The whole thing should come down like scaffolding if its support is broken." Read as: a bench with
nothing under it hangs from a bench beside it, with no base and a bar across to that bench's rod; one beside a bench
but standing on a floor keeps its base; and whatever nothing holds up comes down, a block a tick. A card asked whether
glass in a falling bench should smash or drop whole; Taran picked smash (21:48 UTC). Built on main at 0.69.1
(64879001), then merged with main through 0.71.2 (fd2095e7): 0.69.2, 0.69.3, 0.70.0, 0.71.0, 0.71.1 and 0.71.2.

**What holds a bench up** (`BenchSupport`). A bench, empty or holding glass, stands on whatever is under it but air, a
liquid or another bench (a campfire counts, as a still stands over one), and there it keeps its casing base. On a bench
it is stacked, with no base, its rod running on down into that one's. With air or a liquid under it, it hangs from a
bench beside it (`HANG`, a new state on the bench and on every piece of glass: none, north, east, south or west), with
no base. As scaffolding reaches, a bench hangs at most six out (`REACH`) from one held up from below: each bench out
sideways counts one, and benches stacked on one count as it does, so a stack hanging off a chain is held as its bottom
bench is. Which bench it hangs from is the first step of the shortest way down to something standing (a search that
goes down through stacked benches for nothing and out sideways for one), keeping to the one it hangs from now where
another would do as well, so a bar stays put when a second bench comes alongside or glass goes in. A bench in a chunk
not loaded counts as held, so nothing comes down at the loaded area's edge. A liquid never holds a bench up, so
liquid spilt by a falling bench can't catch the one above it. A bench is not set down where nothing would hold it
(`canSurvive`), so the seventh out, or one in mid air with no bench beside it, stays in the hand.

**Drawn** (`bench_hang` in `tools/gen_assets.py`, `models/block/lab_bench/hang_<side>.json`). A hanging bench has no
base; a bar a pixel square runs at the top of its rod (14.25 to 15.25) from the middle of its own rod across to the
middle of the rod of the bench it hangs from, its ends hidden in both, with a boss 2.5 pixels square round its own rod
where it starts and a cap closing the rod's foot. Every bench's rod stands on the same corner, so a bar always runs
straight along x or z. Only the hanging bench draws a boss, so two benches hanging from one rod never draw one in the
same place. The bar is in the bench's blockstate and each piece's (when `bench`), one part per side;
`tools/check_zfight.py` finds no fights. Turned or mirrored, as a contraption or a structure turns it, a bench turns
its bar with it (`Hang.rotate`, `Hang.mirror`), and the still head, coil condenser, cow receiver and hot tube turn
their own facing or axis on top of that.

**Coming down.** A bench whose neighbours change (from any side but above, as nothing above holds it up) is redrawn as
it is now held, and if nothing holds it, put on a list looked at once the level's tick is over
(`BenchSupport.onLevelTick`); any still not held then comes down. An empty bench drops as itself. Glass in a bench
breaks as it does without Silk Touch (`LabGlassBlock.comeDown`): no glass, what it held spilling where it stood, its
items dropping loose, and the bench dropping as a bench. As each goes, the benches beside and above it look again at
the next tick's end, so a stack and what hangs from it come down a block a tick, as scaffolding does. Not a scheduled
block tick, as those are one per block and place and a cracked piece's shatter already uses its own. A bench set down
where nothing holds it, as a piston or contraption may, comes down after that tick too (`onPlace`).

**Text.** The Lab Bench's tooltip says one set beside a bench in mid air hangs from it, and that taken away from what
holds them up benches come down, like scaffolding. The "Lab benches" Ponder scene ends with two benches clicked onto the
stack's side ("Click a bench onto another's side and it hangs off it, no base needed") and the bench they hang from
mined, the two coming down after it ("Knock out what holds them up and down they come, like scaffolding");
`ponder/lab/benches.nbt` holds them. `docs/DESIGN.md` has the rules.

**Tests** (`LabBenchTests`, 3 new, 1 changed). `aBenchBesideABenchHangsFromIt`: benches clicked out sideways from a
stacked bench hang from the one before, no base, out to six, and the seventh is not set down; one beside a bench on the
floor keeps its base; one on a hanging bench is stacked; a round flask clicked into a hanging bench goes in, the bench
still hanging; a bench in mid air beside a stone pillar is not set down; water under a bench holds nothing and a lit
campfire holds it on its base; a hanging bench and a still head in one, turned a quarter or mirrored, hang the turned
way. `benchesComeDownLikeScaffolding`: a stack with a round flask of water, a hand flask in a bench hanging from it, a
bench on that and one further out all come down once the bottom bench is mined, four bench items and no glass, the
water spilt, and a bench on the floor beside them stays. `aBenchHeldTwoWaysStaysWhenOneGoes`: a bench between two
stacks keeps to the first when the second comes and when a flask goes into it; with the first stack's bottom mined, it
hangs from the second and the first's upper bench from it, nothing falling; with the second's mined too, the three come
down, three bench items. `benchesStackAndOnlyTheBottomOneKeepsItsBase` now has the benches above a mined one come
down with their glass broken, rather than standing on a base of their own. On the final tree, 716 of 716 GameTests
plain, 723 of 723 with `-Pcompanions` and 716 of 716 with `-Pquests` (174 quests); `tools/gen_assets.py` and
`tools/gen_quests.py` run again changed nothing, and `tools/check_zfight.py` found no fights.

**Review.** One round over the change. It found that a bench's bar did not turn when a contraption or structure turned
it (glass and benches now turn `HANG`, the pieces that face a way calling it before turning their facing), and that
glass clicked into a bench hanging between two equally near benches could swap its bar to the other (it now keeps the
bench's); both have tests above.

**Checked in game.** On the dev server over RCON, with a client joined: a still over a campfire, its cow receiver's
bench hanging off the glass column's rod and its condenser stacked on that; a stack with a chain hanging off it, glass
in some, a bench stacked on a hanging one and another hanging north; each bar running straight from rod to rod at the
bench's top, its boss on the hanging bench's own rod and the hanging rods' feet in the air. A tower of nine benches,
a glass column in the top one, with six hanging off it (two holding glass) and two stacked on the last, a still head
at the top: its bottom bench broken, the tower came down from the bottom up, then the chain from the tower out, then
the stack on its end, the benches dropping and the glass smashing. A smaller rig with a round flask of water spilt its
bucket as it came down. And the Ponder scene's two new steps. The look found nothing to fix. Pictures and a GIF in
`builds/screenshots/0.72.0`.

Known gaps: a bench is checked when something beside or under it changes, and its hanging side is all it keeps, so a
bench left more than six out only by a longer way round, with nothing beside it changing (the stack a chain hangs from
mined while a bench on its other side still holds it), stays up until something next to it changes; a schematicannon
setting a hanging bench before the one it hangs from loses it.

## 113. A chest at the back of the off-roader, and brass casing (0.74.0)

Taran asked on 2026-11-30 at 21:52 UTC: "Can you make the round object in the back of the off-roader a chest instead?
Also change the andesite casing on the off-roader to brass casing." The round object was the copper boiler drum lying
across behind the back seats since 0.52.1 (section 78), banded in brass on two saddles, the stack up the back fed from
it; the andesite casing was the body's sides, the cowl's sides by the hood and the back panel between the tail lamps.
Built on main at 0.69.2 (9b7696fa), then merged with 0.71.0 (1df4608d, section 109), 0.71.2 (fd2095e7, section 111,
which carries 0.71.1, section 110) and 0.72.0 (8ad90ffa, section 112) to land as 0.74.0; 0.73.0 is claimed by a thread
still at work.

**The chest** (`OffRoader`, `OffRoaderRenderer.chest`). Where the drum lay stands vanilla's chest at half a block's
size, its latch to the back, on a plank shelf (`tools/gen_car_model.py`: from the deck up to the sides' tops, between
them and the back panel, its front at `CHEST_SHELF_FRONT` clear of the back seats' backs; the faces it shares with the
deck, the sides and the back are left out, as two faces in one plane flicker). It is drawn with the game's own chest
model and texture (`ModelLayers.CHEST`, `Sheets.CHEST_LOCATION`, a present from the 24th to the 26th of December as
vanilla's are), so it reads as a chest at a glance, and it tilts and bounces with the body. Half a block fits the 0.44 m
between the back seats' backs and the back of the body. Its lid lifts while anyone has it open, a tenth a tick and eased
as a chest's lid is (`lid` and `lidO`, from the synced `DATA_CHEST_OPEN`), with a chest's opening and closing sounds at
half volume; the server counts who has it open as a chest does, counting again every five ticks in case one went without
closing it.

It holds 27 stacks, a chest's three rows, in place of the 18-slot boot hidden in the body (saved in the same `Items`
list, so a boot's 18 stacks load into its first 18 slots). It opens three ways: a click on it, with an empty hand or
anything that does nothing else to the car (a bucket still fills the tank, dye still paints the awning, a seat still
goes on, a wrench still takes off the nearest part); a sneaking click anywhere on the car, as the boot opened; and the
inventory key from a seat. A click counts as on the chest when the line from the player's eyes through where it met
the car's box passes through the chest, drawn a little larger, before it passes through any fitted seat (`aimsAtChest`,
`enters`), so a click aimed at a back seat with the chest behind it sits there. A rider's clicks meet the car's box at
their own eyes, so from a seat it's the inventory key. Its menu is "Off-Roader Chest" (`mcremix.offroader.chest`; the
boot's key is gone). A wrench taking the body off, or a creative blow, drops what's in it, as before.

**Brass casing.** The sides, the cowl's sides and the back panel are brass casing, Create's brass frame round dark
planks, as the hood already was (`paint_region`; andesite casing's colour and branch are gone). The stack keeps its
corner, now the exhaust's own: it comes out through the back panel above the tail lamps in a short bend and rises to its
cap over the awning as before. The body's item picture (`tools/gen_car_items.py`) has brass sides round dark planks and
the chest, latch and all, behind the seats where the awning's back pole stood.

**The recipe** (`gen_car.recipes`). Still a 5x3 on Mechanical Crafters: wool along the top for the awning; brass
casing, a glass pane, a cogwheel, a chest and a fluid pipe across the middle; a redstone lamp at each end of three brass
casing along the bottom. The chest, any wood's (`mcremix:wooden_chests`: vanilla's and the ten of 0.67.0), takes the
fluid tank's place, and brass casing andesite casing's.

**Text.** The body's tooltip ("Brass casing round a plank deck under a striped awning, with a chest at the back"), the
chassis's driving line (use the chest at the back, or sneak and use the car anywhere, to open it), the Body quest's
subtitle and text (its key, title and task unchanged), README and DESIGN.md. The off-roader's Ponder scene has a step
for it: the camera turns round to the back, as the awning hides the chest from the front, the right click shows on the
chest and its lid lifts with "Luggage rides in the chest at the back. Click it, or sneak and click anywhere on the car",
then the camera turns back; the fuel box no longer mentions the boot. Its later boxes moved up a number in the lang.

**Checked**: `tools/gen_assets.py` and `tools/gen_quests.py` run on each merged tree changed nothing but the book's
hash; `tools/check_zfight.py` 0 fights (it doesn't read the car's entity model, so the shelf and the stack were checked
by hand: the shelf's shared faces are left out, the stack's bend runs inside the back panel and 1 cm clear of the
stack's foot and the tail lamps). GameTests on the final tree, merged with 0.72.0: 717 of 717 plain, 724 of
724 with `-Pcompanions` and 717 of 717 with `-Pquests` (174 quests; its first run stopped at start-up on Registrate's
"Found unused register callbacks", the known dev-only flake, and passed when started again); merged with 0.71.2, 714,
721 and 714; with 0.71.0 only, 711, 718 and 711. In `CarTests`:
- `aClickOnItsChestOpensIt` (new): from behind the car, standing on the ground, a click aimed at the chest opens its
  three rows on its own container and its lid is up, and shut again the lid is down; from over the front seats, a click
  through the back left seat at the chest behind it sits there; sat there, the inventory key opens the chest; a bare
  chassis opens nothing, sneaking or not; and its 27th slot is kept through saving and loading.
- `itTakesGasolineByTheBucketAndOpensItsChestSneaking` (was `...OpensItsBoot`): a sneaking click on its front, nowhere
  near the chest, opens its three rows.
- `aCreativeBlowLeavesWhatWasInItsChest` (renamed from `...ItsBoot`).

In a dev client joined to a dev server driven over RCON, 1280x720: the brass sides and the chest on its shelf from four
sides beside the same views of 0.71.0's drum; a plain right click on the chest opened "Off-Roader Chest" with three
rows; just after it shut, the lid stood up, the inside dark, from behind the car; the Ponder step turned round to the
back and showed the click and the lid up. The review's one fix was that turn: from the scene's own camera the awning
hid the chest. Pictures in `builds/screenshots/0.74.0`.

Known gaps: funnels, hoppers and Create's contraptions can't reach the chest, as they couldn't the boot.

## 114. A look of its own for every wood's chests, tables and barrels (0.75.0)

Taran asked on 2026-11-30 at 21:54 UTC, of 0.67.0's chests and tables: "Can you make a unique look for every chest and
crafting table and do barrels in every wood type with a unique look too? Make the textures high quality." Read (said in
the thread, kept unless Taran objects) as: each wood its own design, themed on where the tree grows, drawn new at
vanilla's sixteen pixels a block rather than recoloured from vanilla's; vanilla's oak chest, trapped chest and crafting
table stay as they are; vanilla's barrel is spruce-coloured, so it stays the spruce one, and the other ten woods, oak
among them, get barrels. Built on main at 0.70.0 (ca80fb72), merged with main at 0.71.0 (1df4608d), 0.71.2
(fd2095e7, with 0.71.1), 0.72.0 (8ad90ffa) and 0.74.0 (6291218b), whose versions landed first; claimed as 0.73.0, it
lands as 0.75.0.

**The looks** (`tools/gen_wood_looks.py`, new). Every face is drawn in code, pixel by pixel, in the wood's own colours
(fitted from its planks) with fittings in colours picked from vanilla's own (iron bars, gold, copper and oxidized
copper, leather, lead, string, blackstone, vine, leaves, cherry blossom):

| Wood | Chest | Crafting table (tools hung on it) | Barrel |
| --- | --- | --- | --- |
| Spruce | A northern sea chest: upright boards, two riveted wrought iron straps over the lid, an iron band where it shuts, a big iron hasp | Iron grid, corners and middle post; axe, bow saw, coil of rope | Vanilla's |
| Birch | Pale boards trimmed in their white bark: bark posts on every corner, a bark band, a small brass lock | Bark-edged top; mallet, chisel, plane | Bark hoops |
| Jungle | A temple chest: sunken panels in a frame, a gold lock, a vine grown over the lid and down a corner | Panelled, the vine over its corner; machete, rope, trowel | Hoops of twisted vine with leaves, a leaf on the head |
| Acacia | Orange boards between posts of the grey bark, bark lozenges set in the base, copper caps and lock | Bark rim and grid, copper corners; awl, knife, file | Leather straps with copper rivets, a copper bung |
| Dark oak | A manor chest: raised panels in a darker frame, silver caps, a silver escutcheon round the lock | Silver grid; square, handsaw, dividers | Three thin silver hoops, a silver ring on the head |
| Mangrove | A sailor's chest: boards laid clinker like a hull, a rope round it where it shuts, rope handles, sea-green copper caps and lock | Rope round the top; hook, rope, spike | Rope hoops, a cork bung |
| Cherry | A tansu: smooth pink boards, black iron brackets on the corners, a broad lock plate with a ring pull, a blossom on the lid | Black iron corners; shears, trowel, brush | Black iron hoops, a blossom on the head |
| Bamboo | A hamper: woven bamboo panels in a frame of green canes, cord lashings, a toggle and loop | Woven top in a cane frame; drawknife, knife, awl | Canes for staves, with their nodes, and cord hoops |
| Crimson | A bastion's treasure chest: a studded gold band, gold caps and lock | Gold grid and corners; tongs, hammer, file | Gold hoops, a gold bung |
| Warped | A heavy frame of polished blackstone studded with glowing warped wart, a blackstone lock with a glowing keyhole | Blackstone frame, glowing studs; pliers, dividers, hammer | Blackstone hoops with glowing rivets |
| Oak | Vanilla's | Vanilla's | A cask: four thin iron hoops in pairs near its ends, a head with a batten across it and a bung |

How a face is painted: a material is a run of tones, each STEP (0.95) of the OKLab lightness of the one above, with
hue and chroma following the material's own colours as they darken, so a shadow is a share of the surface's own
lightness (texture-style). Boards carry short streaks of grain and are lit on their top or left edge and parted by a
darker seam; raised fittings are lit top and left and shaded bottom and right; light comes from the top left, as
vanilla's. A chest is painted as its faces look from outside, 14 pixels wide for a single chest and 30 for a double
one, painted whole and cut into vanilla's left and right halves, so its straps, panels and lock meet in the middle; then
it is packed into vanilla's 64x64 chest layout (`Chest.textures`), the lid's five rows over the base's ten. A trapped
chest is its wood's plain chest with a tripwire-red ring round the lock, as vanilla's has (round the escutcheon on dark
oak). A table is its top (a three by three grid on a worktop), a front for its north and west faces and a side for its
east and south, each with legs, a post and the wood's tools; a barrel its staves and hoops, head, open top and bottom.

Measured against vanilla's (`luma` of every pixel but the chest's black inside): the darkest 2% of a wood's chest are
0.37 to 0.86 of its mean (vanilla's chest 0.41), of its table 0.35 to 0.70 (vanilla's 0.14) and of its barrel 0.34 to
0.76 (vanilla's 0.37), so no look is harsher in its darks than vanilla's; the spread runs higher only where bright metal
sits on dark wood (dark oak's silver, crimson's gold). Every table's grid reads: its lines are 0.62 to 0.89 of its
cells' lightness, the lighter ones in a colour of their own (spruce's iron, acacia's bark), or brighter metal on dark
oak and crimson (vanilla's 0.50). The first in-game look found jungle's grid too faint (0.88, in the panel's own
colour), now 0.71.

**Barrels** (`WoodBarrelBlock`, new). Vanilla's `BarrelBlock` with its wood: 2.5 hard, a bass note block under it, cut
with an axe, burning 15 seconds in a furnace, lit by lava, but crimson and warped ones neither, and sounding and showing
on maps as their planks. It keeps vanilla's barrel block entity (`BlockEntityType.BARREL`, which
`BlockEntityTypeMixin` lets stand in it), so it holds 27 stacks, opens and shuts with vanilla's sound and look, and
hoppers, funnels and comparators work with it; Create's contraptions carry what it holds (`create:simple_mounted_storage`)
and count it as one inventory (`forge:barrels/wooden`, which Forge's `forge:barrels` takes), copycats take its look
(`create:copycat_allow`), and piglins guard it. It is a fisherman's workplace: a point of interest type's list of blocks
cannot be widened in place (0.30.1's beds), so `PoiTypesMixin` answers `PoiTypes.forState` and `hasPoi` for it as for
vanilla's barrel. Broken, it keeps the name an anvil gave it. In Functional Blocks the ten come after vanilla's barrel
(`ModWoodBlocks.Kind` now knows each kind's vanilla wood: oak's chests and table, spruce's barrel).

**Made from their own planks and slabs.** Six of a wood's planks and two of its slabs make its barrel
(`WoodSpecies.slab`, new), as vanilla's recipe has it. Vanilla's `minecraft:barrel` is written again as
`mcremix:crafting_shaped_mixed_planks`, which now reads which tag each letter of its pattern takes when the grid is
matched (`takes`: planks for P, wooden slabs for S; planks for every letter unless it says otherwise) and whose planks
have their own (`own`: `mcremix:planks_with_own_barrels`, every wood but spruce; `planks_with_own_chests` unless it says
otherwise). A grid all of one wood's planks and slabs whose planks are in `own` makes that wood's, anything else
(spruce's, two woods, another mod's) vanilla's, so a grid still never has two answers; its key, which JEI and the
recipe book show, is the planks and slabs without a barrel of their own. The recipe book groups the barrels and learns
a wood's once the player holds its planks. Create's 32 postboxes (its own sixteen colours and the sixteen new ones)
take any wood's barrel (`mcremix:wooden_barrels`) and come to the recipe book with any.

**The generator.** `gen_wood.py` saves what `gen_wood_looks.py` draws, in place of 0.67.0's recolouring of vanilla's
textures, which is gone. A barrel's blockstate is vanilla's with the wood's two models (`cube_bottom_top`, shut and
open), and its item model its block's.

**Tests.** `WoodChestTests`, now twelve: the first checks every wood's barrel as it does the chests and tables (class,
item, sound, map colour, hardness, fire, fuel, tool, vanilla's block entity, the tags, a fisherman's point of interest
in every state; 40 blocks in all); the recipes test makes each wood's barrel from its planks and slabs, vanilla's from
spruce's, from oak planks with spruce slabs and from birch and spruce slabs together, and a red postbox from a cherry
barrel and the aqua one from an oak barrel, and checks JEI shows vanilla's barrel from spruce, not oak;
`aBarrelOfAnyWoodHoldsThingsAndOpens` (new): an oak barrel facing up is a fisherman's workplace in the world's points of
interest, opens a 27-slot menu and shows open until it is closed, a named warped barrel with five cod keeps both through
a reload and drops named, and a hopper fills one; the tabs test finds the barrels after vanilla's. On the final tree,
merged with 0.74.0, 718 of 718 GameTests plain, 725 of 725 with `-Pcompanions` and 718 of 718 with `-Pquests` (174
quests); `tools/gen_assets.py` run again changed nothing.

**Review.** One round over the whole change, which found no bug. It tidied `WoodBlockItem`'s comments (barrels burn
and are drawn as tables are), the recolouring code and constants 0.67.0 left in `gen_wood.py`, and a colour ramp no
look used. Checked sound: the mixed recipe's network form and its check that a pattern has no empty rows or columns
(so each letter's tag lines up with its place); a grid of one wood's planks with another's slabs making vanilla's; the
barrel's block entity, point of interest, mounted storage, fuel, loot and tags; and that among the pack's mods only
Create's postboxes take a barrel (Power Grid, Immersive Weathering, WWOO and FTB Quests have no recipe with one).

**Checked in game.** On the dev server over RCON, with a client joined: a stepped stand of every wood's crafting
table, chest, trapped chest and barrel beside vanilla's, all the right way round with their locks to the front and the
trapped chests' red rings; double chests of every wood, plain and trapped, their halves meeting; barrels standing shut
and open and lying on their side with their heads out; a cherry chest opened, its lid's underside and dark inside
showing as the lid swung shut; the items in the hand and hotbar; and the Functional Blocks tab, the barrels after
vanilla's. The look found one thing: jungle's table grid, in the panel's own colour, was too faint to read as a
crafting table, so it was darkened (0.88 of its cells' lightness to 0.71). Pictures in `builds/screenshots/0.75.0`.

Known gaps: every barrel's open top is the same shape, in its own wood's colours; a resource pack that redraws
vanilla's chest, crafting table or barrel redraws only vanilla's (oak's chests and table, spruce's barrel), not the
other woods'.

## 115. Chemicals and dyes shaded as vanilla shades its items (0.76.0)

Taran asked on 2026-11-30 at 23:02 UTC: "Can you improve the shading on textures for chemicals and dyes?" Measured
against vanilla's sugar, gunpowder, redstone, glowstone dust, bone meal and dyes, the chemicals fell short three ways.
The powders were flat mounds with no outline: a fifth to a third of vanilla's contrast (luma standard deviation over
mean 0.05 to 0.29, vanilla's 0.30 to 0.57), and most of their rims nearly as light as their middles (rim over inner
luma up to 0.95, vanilla's 0.40 to 0.61). The crystals, needles and granules were each outlined all round in one fixed
colour, so a heap of them read as a honeycomb. And the outlines of the six crystal dyes and of the iron catalyst were
all but black (plum's down to luma 3). The pale and mixed dyes, recoloured from vanilla's purple and brown dyes, kept
their lightness offsets but lost the contrast: their outlines sat at 0.63 to 0.72 of their bodies' luma, vanilla's at
0.44 to 0.54. Built on main at 0.71.2 (fd2095e7) and merged with 0.72.0 (8ad90ffa), 0.74.0 (main 6291218b) and the
wood looks' 0.75.0 (765bb26a), which is the shared source.

**One way of shading** (`tools/gen_chem_items.py`, new). Every chemical's item is drawn there in a few tones of its own
colour, stepped in OKLab lightness (0.075 a tone; 0.1 on a crystal's flat faces), the shadows leaning cool and the
lights warm, lit from the top left as vanilla's items are. A picture is built back to front from pieces, each shaded as
the solid it is: a heap of powder as a cone at the angle of repose (its left flank lit, its right in shade, speckled
with grains, now and then a glint or a clump), a crystal by its faces (its top lit, its left half lit, its right in
shade), a needle along its length (the side facing the light lit, its top end catching it), a bead or a lump as a
ball. A piece's lit edge steps a tone up and its shadowed edge a tone down, and where it lies over a piece behind it,
that piece's edge is creased darker, so a heap reads as pieces lying on each other rather than cells. The outline
round the whole takes the colour beside it, darkened as the ore items' are (section 99): to 0.45 of its lightness on the
top and left, 0.36 on the bottom and right and 0.5 in a gap the pieces close round, never below OKLab lightness 0.20, so
nothing goes near black; no inner pixel is shaded below 0.45 of the picture's mean.

**The chemicals**, 31 of them, each keeping its colour: 14 powders (alumina, aluminium hydroxide, titanium dioxide, zinc
oxide, soda ash, slaked lime, quicklime, chalk, salt, PVC resin, naphthalene, phenylglycine, kelp ash and phosphor; the
white ones each with their own white, heap and grain so no two read alike, vanilla's heap shape with its rounded foot),
six heaps of crystals (sulfur's double pyramids, aniline salt, saltpetre's rhombs, nitroaniline, now orange-yellow so it
isn't sulfur, leuco malachite green and sodium nitrite's white to pale yellow chunks), five piles of needles
(acetanilide, naphthol, nitroacetanilide, nitronaphthalene and naphthylamine, most lying one way with a few at a
shallower slant, as crystals fall from a filter), four heaps of beads and grains (urea's prills, polyethylene pellets,
sodamide and the iron catalyst, a dark steel grey now flecked with its alumina) and the two muds, red and foul. Their
old drawing code went: `powder_texture`, `mud_ball_texture` and `pellets_texture` in `gen_assets.py`, the heap,
outline, catalyst, urea and nitrite in `gen_air_art.py`, and the crystals, needles, granules and powder in
`gen_dyes_art.py`. The callers now save `gen_chem_items.texture(name)`.

**The dyes** (`gen_colours.dye_texture`). The six crystal dyes (plum, indigo, malachite green, maroon, teal and forest
green) keep their heap of shards, now shaded as the crystals are, outlined in their own colour and their darkest
bodies lifted to OKLab lightness 0.47, as vanilla draws its dark dyes lighter than the cloth. The earth dyes (ochre,
sienna) and the mixed ones (lilac, periwinkle, mint, orchid, tan, coral, aqua, sage) keep vanilla's brown and purple
dyes' drawings, as vanilla's mixed dyes share one; each pixel's lightness is now scaled from the drawing's mean
rather than offset from it, raised to a power found for each colour so its outline is as dark beside its body as on
vanilla's own (outlines at 0.48 to 0.54 of the body's luma).

Not changed: the ore family (litharge, zinc calcine, copper matte), paraffin wax, the platinum gauze and zinc catalyst,
rubber, polybutadiene, Bakelite, the PVC sheet, the fluids and buckets, and the coke, slag, rutile, bauxite, titanium
sponge, briquettes and silicon, which another thread is drawing again. No Java changed.

**Checked** with `tools/gen_assets.py` run twice (the second run changed nothing; against 0.71.2 it changes the 47
textures and nothing else), measured against vanilla's items and side by side in an inventory at GUI scale,
`tools/check_zfight.py` (no fights), the GameTests on the merged tree (718 of 718 plain, 725 of 725 with `-Pcompanions`
and 718 of 718 with `-Pquests`, 174 quests), one review round (it tidied the module: its docstring names its callers,
two unused arguments and a helper went) and in a dev client joined to a dev server driven over RCON: a double chest of
the 47 items above vanilla's powders and dyes, each item showing its new picture. Pictures in
`builds/screenshots/0.76.0`.

## 116. Coke, slag, silicon and eight more ingredients drawn as the real things (0.77.0)

Taran wrote on 2026-11-30 at 22:57 UTC, with a picture of eleven items: "Can you give all of these items unique, high
quality textures that have good shading and look like what they are?", and a minute later "Those are mostly crafting
ingredients." The eleven are coal coke, iron bloom, slag, petroleum coke, bauxite, titanium sponge, rutile briquette,
rutile, quartz briquette, polysilicon and crude silicon, and every one was the same rough lump in its own colours
(`gen_assets.lump_texture`). Only `tools/`, the README and 11 PNGs changed; no code.

**The drawings** (`tools/gen_ingredient_items.py`). Each is sixteen rows of letters and a palette, as the ore items'
(section 95) and the car's items are, lit from the top left and outlined by `gen_car_items.texture` (each outline pixel
0.45 of the lightness beside it on the top and left, 0.36 on the bottom and right, 0.5 in a crevice, never below a
luma of 22). Each is drawn as the thing looks in the hand, and no two share a shape:
- Coal coke: a hard grey lump, pored all over, notched where it split; lighter than vanilla's coal, as coke is.
- Iron bloom: knobs of spongy iron crusted with dark scale, glowing orange to yellow through every crack.
- Slag: a run of bloomery slag frozen to green-black glass, a bubble or two and a fleck of rust in it.
- Petroleum coke: a long dark chunk of needle coke, its grain running along it in silvery streaks.
- Bauxite: an iron-red rock, its round pisoliths standing out, dark ones and pale.
- Titanium sponge: grey metal granules sintered into a heap, as sodium leaves it.
- Rutile briquette: a pillow of coke and pitch flecked with rutile's red sand.
- Rutile: blood-red prisms grown together, a bright glint along their edges.
- Quartz briquette: an ovoid of coke and pitch flecked with white quartz sand.
- Polysilicon: a broken lump of a rod, one mirror-bright fracture face, the rest the rod's knobbly blue-grey skin.
- Crude silicon: dull grey lumps stained rusty by their iron, a glint of crystal here and there.

`lump_texture` is gone (nothing else used it). The coke, bloom, slag and bauxite in `gen_assets`, rutile and the
sponge in `gen_titanium`, the rutile briquette in `gen_titanium_chain`, petroleum coke in `gen_oil` and the quartz
briquette and both silicons in `gen_powergrid` call `gen_ingredient_items.texture`.

Measured as Taran's texture rules ask (inside the outline, the darkest 2% of pixels as a share of the mean luma, then
sd over mean): coal coke 0.48 and 0.29, iron bloom 0.45 and 0.50, slag 0.48 and 0.47, petroleum coke 0.45 and 0.50,
bauxite 0.50 and 0.35, titanium sponge 0.42 and 0.40, rutile briquette 0.53 and 0.34, rutile 0.38 and 0.43, quartz
briquette 0.43 and 0.53, polysilicon 0.52 and 0.39, crude silicon 0.39 and 0.26. Vanilla's raw iron is 0.48 and 0.33,
raw copper 0.56 and 0.30, flint 0.53 and 0.47, charcoal 0.63 and 0.46, coal 0.68 and 0.23, netherite scrap 0.32 and
0.35. The bloom's glow and the quartz briquette's white flecks are the highest contrast, on purpose.

**Checked** with `tools/gen_assets.py` run on main at 0.74.0 and on the tree merged with 0.76.0 (against each it
changed only these 11 PNGs, and a second run changed nothing), `tools/gen_quests.py` (174 quests, unchanged),
`tools/check_zfight.py` (0 fights), the GameTests (718 of 718 plain, 725 of 725 with companions,
718 of 718 with FTB Quests, merged with 0.76.0), and in a dev client: the eleven in a
survival inventory beside vanilla's raw iron, coal, charcoal, flint, raw copper, netherite scrap and quartz and the
mod's nine ore items, and in the hotbar. Pictures in `builds/screenshots/0.77.0`.

## 117. The blast furnace in stone bricks, with a plainer top (0.78.0)

Taran wrote on 2026-11-30 at 23:35 UTC: "Can you improve the look of the blast furnace? Make it with stone bricks
instead of normal bricks and have fewer round shapes on the top. The goal is to make it look good and also believable."
Read as: every brick the furnace and its stoves are built of and drawn as becomes a stone brick, and the top keeps its
smooth cone (Taran's own ask of 0.53.6) but loses the round things standing on and round it: the four gas uptakes with
their bleeders, the four round ducts with their eight-sided flanges and the cone's round flared mouth.

**Stone bricks.** The sections' blueprints and the stove's take `Blocks.STONE_BRICKS` for `B`: the hearth's floor, a
stack ring's flats and a stove's plinth. They are drawn by `stone_at` in `tools/gen_blast_furnace.py`, as vanilla draws
its own: courses eight pixels tall, bricks sixteen long, every other course offset by eight, a dark joint along each
course's foot and each brick's end, a lit top edge and left end, the face darkening a step a row towards its foot
(`STONE_ROWS`) and a fleck in about one pixel in nine, in seven greys taken from vanilla's stone bricks. Measured as
Taran's texture rules ask (sd over mean luma, and the darkest 2% of pixels as a share of the mean): 0.153 and 0.726,
against vanilla's `stone_bricks.png` at 0.153 and 0.732. `stone_brick.png` is the plinths' and the floor's; a ring's
`stack_side.png` lays the courses across its flats, a shade darker at their edges, and `ring_top.png`, the taphole's arch
(`taphole.png`, `taphole_lit.png`) and the slag notch (`notch.png`) are stone too, the arch in voussoirs. `red_brick.png`
is gone.

**The top.** Its blueprint is `SSS/SHS/SSS`, steel casing round a hopper; the steel pipes at its corners, which stood for
the uptakes, are casing now. It is drawn as its smooth steel cone, now from the ring's edge up to a flat top at ten
pixels (`TOP_CONE`, the OBJ `top.obj`, two courses of plate up its slant), carrying the bowl of a vanilla Hopper,
sixteen pixels across, in vanilla's own `hopper_top`, `hopper_outside` and `hopper_inside` (`top_hopper.json`, from
`HOPPER_BOWL`: its floor and four walls, as vanilla's hopper model has them, and no spout). The uptakes, the bleeders,
the round ducts (`uptake.png`, `duct.png`) and the hopper's own palette are gone, and the top's shape follows: the cone
in steps of two pixels and the bowl, open at its middle as a Hopper's is.

**A duct only where a pipe joins.** A blast furnace section's block has a new state, `duct`. On the top's four
side-middle blocks it is set while a pipe outside that side is open towards it (`FluidPropagator.getPipe` and
`canHaveFlowToward`, as Create's own pipes ask), from `updateShape` as the pipe comes and goes and from `onPlace` when the
top forms next to one; the blockstate then adds `top_duct.json`, a square steel duct eight pixels across from the cone
out to the block's edge with a flange at its mouth, and the block's shape takes it in (`BlastFurnaceSection.ductShape`).
Top gas now leaves only there: `furnaceCapability` gives the gas tank only on the outward side of a side-middle block
(`BlastFurnaceSection.ductSide`), where it was any side of any of the top's blocks, so a pipe never ends against a
corner or a blank face. It is offered on that side whether or not a duct is out yet, so a pipe set there connects as it
would to a tank.

**Where gas burns off.** With nothing drawing it, the flare is two flames a tick across the hopper's mouth
(`MOUTH_MIDDLE`, `MOUTH_REACH`, `MOUTH_Y`), a puff of large smoke one time in three and the fire's sound over it; it
was a flame on each of the four bleeders.

**Ponder and text.** The intro and stove scenes say stone brick; the top-gas line now reads "Pipe it off the middle of a
side, or it burns off at the hopper", pointing at the hopper's mouth, and the chute over it is taken away first so the
flames show; the stove scene's top has its duct out where the scene's pipe joins it. The top's tooltip says pipes draw
its gas at the middle of a side and the rest burns off at the hopper.

**Tests.** `BlastFurnaceTests` and `AssemblyTests` build with stone bricks and a casing top; the gas test draws from the
north side's middle. `aPipeJoiningTheMiddleOfTheTopsSideGetsADuct` (new) builds a furnace facing east with a pipe
already outside the top's east middle: the top forms with a duct there and nowhere else, its shape reaching the pipe;
the duct and its shape go with the pipe; a pipe at the north middle gets a duct and one at a corner none; gas comes out
only of a side-middle block's outward side.

**Checked** with `tools/gen_assets.py` on the tree merged with 0.77.0 (a second run changed nothing),
`tools/check_zfight.py` (0 fights), the GameTests (719 of 719 plain, 726 of 726 with companions, 719 of 719 with FTB Quests, on the tree merged with
0.77.0),
and in a dev client on a dev server: two furnaces with their stoves, lit, piped and flaring, from the
same three places as before the change, and close to the duct, the hopper, the hearth and a stove. Pictures in
`builds/screenshots/0.78.0`.

## 118. A double chest of any wood down in the off-roader's trunk, square tail lamps and stack (0.81.0)

Taran asked on 2026-11-30 at 23:49 UTC, of 0.74.0's chest (section 113): "Can you make it a double chest, have it be
lower into the trunk, and let it be any one of the new chests for different wood types? Also make the tail lights and
exhaust pipe squares instead of circles." Read as said in the thread: chests come out of the body's recipe and go onto
the car by hand, one making a single chest and a second of the same wood a double, each drawn in its wood. A chest lower
in the trunk leaves its lid no room to swing up in front of the back seats' backs, so a card asked how to make room:
lengthen the back a quarter block (Claude's pick, built), turn the chest to face the seats, or shorter backs on the back
seats; it was unanswered when this was built. Built on main at 0.75.0 (436307be), then merged with 0.77.0 (ac131c8e,
which carries 0.76.0) and 0.78.0 (c983b65e) to land as 0.81.0: built as 0.79.0, it moved up as 0.79.0 and 0.80.0 are
claimed by threads still at work.

**The trunk** (`tools/gen_car_model.py`). The body's back (`BACK`) is 26 cm further back, at -2.32 m where it was -2.06,
and everything hung on it moved with it: the back panel, the deck's and rails' ends, the last crossmember, the bumper,
the tow hooks and the exhaust's end; `CarSpec`'s box already reached -2.35. Where 0.74.0's shelf stood up to the sides'
tops there is a trunk floor of planks 21 cm over the deck (`TRUNK_FLOOR`, 0.3125 m), between the sides and the back
panel, its front (`TRUNK_FRONT`, -1.70) clear of the back seats' backs; the faces it shares with the deck, sides and
back are left out. The chests stand on it a tenth of a pixel up, so their lid's foot is level with the tops of the sides
and back, 29 cm lower than 0.74.0's chest stood. Their middle is at -2.005 m (`OffRoader.CHEST_Z`): open, the lid's back
reaches -1.63, 13 mm short of the back seats' backs at the lid's height, and the latch's tip is half a centimetre clear
of the back panel.

**Chests by hand** (`OffRoader`). The body's recipe no longer takes a chest: on Mechanical Crafters it is wool along the
top, brass casing, a glass pane, a cogwheel and a fluid pipe across the middle with the chest's place left empty, and
lamps either end of brass casing along the bottom. A chest of any wood (`mcremix:wooden_chests`: vanilla's and the ten
of 0.67.0; no trapped chest) clicked onto a car with its body on goes into the trunk with the sound of wood set down. A
second of the same wood makes it a double; another wood's while one is in, a third, or one with no body to hold it does
nothing, and the click goes on to whatever it would otherwise do, so a click at the chest still opens it. The chests are
saved as one stack (`Chests`, the item and how many) and synced (`DATA_CHESTS`); the container is 54 slots, the second
chest's being 28 to 54, saved in the same `Items` list. One chest opens three rows, two open six, both as "Off-Roader
Chest", by the same clicks as 0.74.0's (on the chest, a sneaking click anywhere, or the inventory key from a seat). With
no chest the car opens nothing, and a rider's inventory key opens their own inventory: the client asks the server for
the car's only while it has a chest (`MultiPlayerGameModeMixin.isServerControlledInventory`, new in the client mixins).

A wrench takes off the part nearest where it's clicked, the chests counted with the seats at the chest's middle: it
takes the last chest out, shutting its menu on whoever has it open, spills what was in that chest's 27 slots and gives
the chest back. A double's six rows are also no longer valid once one of its chests is out (`stillValid`), as a chest's
menu goes when the chest is broken. The body comes off only once the seats and chests are out, so it no longer spills a
chest's things itself; a creative blow still drops everything.

**Drawn in its wood** (`OffRoaderRenderer.chest`). One chest is vanilla's single chest model; two are its right and left
halves (`ModelLayers.DOUBLE_CHEST_RIGHT` and `DOUBLE_CHEST_LEFT`) a block apart, as two chests side by side are drawn,
at half size and turned to face back. The ten woods' are drawn with their own textures (`WoodChestMaterials`, 0.75.0's
looks, single, left and right), vanilla's with `Sheets`; every one is a present from the 24th to the 26th of December,
as 0.75.0's chests are. The lid lifts as 0.74.0's did, both halves together.

**Square lamps and stack.** The round tail lamps are square brass boxes now, lit on their backs: a red brake lamp three
pixels across near each corner and a white reversing lamp two across inboard of it, lit as before (`BRAKE`, `REVERSE`).
The exhaust's stack is a square copper post two pixels across, rising from the trunk's floor in its back right corner,
beside the chests and behind the awning, to a band of brass and a square cap over the awning; it no longer bends out
through the back panel. The body's item picture (`tools/gen_car_items.py`) has the back seat where 0.74.0 drew the
chest, the trunk behind it empty, as the body comes.

**Text.** The chassis's tooltip (up to four of Create's seats and two chests by hand), its driving line (use the chest
in the trunk) and the body's ("a trunk at the back for two chests of any one wood"); the Body quest's subtitle ("Brass,
a trunk and an awning") and text, and the Drive quest's ("a chest or two"), keys, titles and tasks unchanged. The Ponder
scene's chest step turns round to the back as before, then two clicks with a spruce chest put in a double ("Chests of
any wood go in the trunk. A second of the same wood makes it a double") and a click lifts its lid ("Click it to open it,
or sneak and click anywhere on the car"); the wrench's box says "seats and chests first". README and DESIGN.md.

**Checked**: `tools/gen_assets.py` and `tools/gen_quests.py` run on each merged tree changed nothing (19 chapters, 174
quests, book `5f6bc609e95270c4`); `tools/check_zfight.py` 0 fights (it doesn't read the car's entity model, so the
trunk's floor was checked by hand: its faces shared with the deck, sides and back are left out, and the stack stands 1
cm clear of the back panel with no face at its foot). GameTests on the final tree, merged with 0.78.0: 720 of 720 plain,
727 of 727 with `-Pcompanions` and 720 of 720 with `-Pquests` (174 quests); merged with 0.77.0, 719 of 719, 726 of 726
and 719 of 719. The first plain run, before merging, had two failures, both in the tests: the test's player kept a
double's six rows open after a chest came out, as it isn't in the world's list of players that the car shuts the menu
for (so `stillValid` now also turns down six rows on one chest, shutting them on a player's next tick), and the banner
test took the body off with the two chests `fitEverything` now puts in still there (it takes them out first). In
`CarTests`:
- `chestsOfAnyWoodGoInItsTrunk` (new): a chest doesn't go onto a bare chassis; a spruce chest goes in, one from a stack
  of three, and opens three rows; a birch one doesn't go in beside it; a second spruce makes a double that opens six
  rows, and a third doesn't go in; a wrench at the chest takes the second out, its diamonds spilling and the first's
  emeralds staying, and its six rows go; again, the first, its emeralds with it, the body staying with the seats in;
  then a sneaking click opens nothing, and sat in the car, neither does the inventory key.
- `aClickOnItsChestOpensIt`: the double of vanilla's that `fitEverything` puts in opens six rows, and its 54th slot is
  kept through saving and loading.
- `itTakesGasolineByTheBucketAndOpensItsChestSneaking`: six rows. `aWrenchTakesItApartAgain`: both chests come back
  before the body. `aCreativeBlowLeavesWhatWasInItsChest`: the 54th slot's things drop too.
  `aBannerLiesOverTheAwningAndComesBackOff`: the chests are out before the body comes off.

In a dev client joined to a dev server driven over RCON, 1280x720: from 0.74.0's two back views, the double of vanilla's
lower in the longer trunk beside 0.74.0's chest on its shelf, square lamps and stack and all; a spruce double, a
mangrove double and a cherry single side by side; two birch chests clicked onto an empty trunk by hand, a single and
then a double; a double's "Off-Roader Chest" with six rows; just after it shut, the lid up clear of the back seats, from
behind and from the side at the rail's height; the inventory key, riding, opening the player's own inventory in a car
with no chest and the six rows in one with two; and the Ponder scene's chest step, the double going in and opening.
Pictures in `builds/screenshots/0.81.0`.

Known gaps: funnels, hoppers and Create's contraptions still can't reach the chests; only the chests in
`mcremix:wooden_chests` go in, so another mod's chests would need adding to it.

## 119. Molten metals each drawn in their own colours (0.82.0)

Taran wrote on 2026-11-30 at 23:59 UTC: "Can you improve the textures for molten metals?" Read as: every molten metal's
still and flowing textures, and everything that shows them (buckets, tanks, crucibles, molds, lab glass), should look
like that metal molten, the hot ones glowing, each telling itself apart from the others at a glance, and clean as
Taran's texture rules ask.

**Before.** Every molten metal had the same textures, `molten_metal_still.png` and `molten_metal_flow.png`, a pale grey
swirl that `MoltenMetalType.getTintColor` multiplied by the metal's colour: the metals differed only in hue, none of
them glowed, and the silver ones were flat grey.

**Each its own textures.** `tools/gen_molten.py` (new) draws `molten_<metal>_still.png` (16 x 16, 32 frames of three
ticks, blended) and `molten_<metal>_flow.png` (32 x 32, 32 frames of two ticks, scrolling a pixel a frame) for every
metal. The surface is the same for all: small soft swells churning in place, as vanilla's lava's do, so a pool shows no
one shape repeating block after block; light on the swells from the upper left; and skins that gather where the metal
is coolest and drift across it. Every noise in it (`Noise`, `Fbm`, `Surface`) repeats across the texture and round the
loop, so the textures tile and loop. Each kind of metal draws that surface its own way (`LOOKS`, `colour`):

- **Glowing** (`glow`): a ramp from the colour of the metal's coolest skin to its hottest, after the colour hot metal
  glows at its heat with the metal's own colour in it, and a sheen along the swells facing the light. Steel nearly
  white; iron a pale yellow with thin redder skins; gold a deep yellow, the glossiest; brass a paler yellow, skinned
  white with zinc oxide as brass is when its zinc burns off; pig iron orange, flecked with grey kish; bronze amber
  under brown dross; copper a salmon red.
- **Netherite** (`seams`): dark, glowing orange only in winding seams.
- **Melting low** (`mirror`): tin, lead and solder (Warm), zinc and aluminium (Hot) barely glow. They shine like liquid
  silver, their broader swells catching the sky where they face the light, under dross of their own: tin's faintly
  straw, zinc's white, aluminium's grey (with a faint warm glow low in it, being Hot), solder's dull and the metal
  darker than tin's, and lead's oxide film coloured as oil on water is. Molten sodium, the electrolyser's (a chemical),
  is drawn this way too, bright, crusting white.

Measured as Taran's texture rules ask (sd over mean luma, and the darkest 2% of pixels as a share of the mean, over
every frame): from 0.027 and 0.947 (tin) to 0.162 and 0.667 (bronze), and netherite 0.224 and 0.752, against vanilla's
`lava_still.png` at 0.148 and 0.822.

`gen_assets.py` calls `save_molten` for each metal in `MOLTEN` and for `molten_sodium`, and gives each metal's block a
model of its own (`models/block/molten_<metal>.json`, its particle the metal's still texture). The shared textures,
`molten_frame`, `molten_textures` and `models/block/molten_metal.json` are gone.

**Not tinted.** `MoltenMetalType` names each metal's own still and flowing textures (read only when something is drawn,
as Forge calls `initializeClient` from `FluidType`'s constructor, before a subclass's fields are set) and no longer
tints them, so everything that draws a fluid from its type shows the metal as drawn: the fluid in the world and its
pipe streams, Forge's buckets, every tank, the crucible, the Bessemer converter, the blast furnace's hearth, lab glass,
Ponder and JEI. `MoltenMetal.tint` is now the colour each still texture averages: what is seen from inside it, and a
sand mold's bar as it fills.

**Molds.** A full sand mold was the one grey texture tinted by an item colour handler in `McRemixClient`. It now has a
model for each metal: `gen_molds.py` writes `<mold>_filled_<metal>.json`, the filled model with that metal's still
texture, and the mold's overrides pick one by a new item property, `mcremix:metal`, a 32nd for each metal by its place
in `MoltenMetal` (`McRemixClient`), in order, so that the last a stack meets is its own metal. The colour handler is
gone.

**Tests.** `aFullMoldShowsItsOwnMetal` (new, `SandMoldTests`): every metal has its own still and flowing textures and
their `.mcmeta`; its tint is the colour its still texture averages, to within 4 in each channel; and in both molds, the
override Minecraft picks for each metal is that metal's model, which shows its still texture.

**Checked** with `tools/gen_assets.py` on the tree merged with 0.81.0 (a second run changed nothing), `tools/check_zfight.py` (0 fights), the
GameTests (721 of 721 plain, 728 of 728 with companions, 721 of 721 with FTB Quests, on the tree merged with
0.81.0) and in a dev client on a dev server: a
pool of each metal and of sodium, windowed steel tanks of every metal one holds, a crucible of each, each in a bucket and
in both molds, and four poured off a ledge. Pictures in `builds/screenshots/molten-metals-*.png`.

## 120. Cuter cherry chests, tables and barrels (0.83.0)

Taran wrote on 2026-12-01 at 00:18 UTC, of 0.75.0's wood looks (section 114): "Can you make the cherry ones cuter?" Read
as: cherry's chest, trapped chest, crafting table and barrel, and only cherry's, keep their wood and boards but lose the
black iron of 0.75.0's tansu, which read as stern, for the cute vanilla's own cherry set has: soft colours, hearts and
blossoms. Only `Cherry` in `tools/gen_wood_looks.py` and the eleven textures it draws changed; no Java. Built on main at
0.76.0 (f251778b) and merged with 0.78.0 (c983b65e, which includes 0.77.0), the off-roader's 0.81.0 (71c943ac)
and molten metals' 0.82.0 (main 2d4d6f00), which is the shared source. Claimed as 0.80.0; 0.81.0 and 0.82.0 landed
first.

**The chest.** Its frame is a step softer than the other woods' (tones -3 and -5 round its sides, -3 and -4 round its
top and bottom), with cream nail heads near each side's corners, in the cream of vanilla's cherry trapdoor's nails
(`CREAM`). On the front hangs a gold heart, eight pixels wide and seven tall, its dip at the top where the latch drops
into it, drawn to read from across a room (`Cherry.outlined`): its rim a tone or two darker all round (less on its top
and left), lit just inside that rim, with a glint on its left lobe; the latch is gold too. A trapped chest's heart is rose
red (`ROSE_RED`) instead of the tripwire-red ring the other woods have. A heart is carved into each end (`Cherry.carve`:
smoothed wood three to five tones down, its top and left walls in shadow, its bottom and right lit). On the lid lie pink
petals' blossoms, drawn as vanilla's pink petals draws its flowers (seven, five and three pixels across, the petals lit
and their hearts deeper pink), each with a soft shadow below and to its right: a big and a small one and a petal on a
single chest; a big, a middle and a small one and a petal across a double.

**The table.** The same soft frame, cream nails at the top's corners and under the worktop, a middle blossom over the
top's back right corner and a small one at its front left, the grid a tone lighter than 0.75.0's, a small heart carved
where the post meets the worktop, and the shears, trowel and brush hung up with pink handles (`PINK_HANDLE`).

**The barrel.** Cream-painted hoops instead of black iron, a heart carved between them on each side, and a big blossom
on its head. Its open top and bottom are as they were.

**Measured** as texture-style asks (the darkest 2% of pixels over mean luma, and sd over mean luma; a single chest's
front, top and end, the table's three faces, the barrel's side and head): chest 0.59 and 0.19, table 0.70 and 0.20,
barrel 0.75 and 0.14, softer than vanilla's (0.41 and 0.35, 0.14 and 0.54, 0.37 and 0.25) and than 0.75.0's cherry
(0.37 and 0.33, 0.35 and 0.28, 0.34 and 0.26). `BLACK_IRON`, which only cherry used, is gone.

**Checked** with `tools/gen_assets.py` (against main it changes the eleven cherry textures and nothing else; a second
run changes nothing), the GameTests on the tree merged with 0.82.0 (721 of 721 plain, 728 of 728 with `-Pcompanions` and
721 of 721 with `-Pquests`, 174 quests; no test changed), one review round (it fixed a docstring) and in a dev client
joined to a dev server driven over RCON: the whole cherry set on grass with pink petals in front of a cherry hedge (a
chest, a trapped chest, a double chest, the table, and barrels standing shut, lying on their side and open), close up
and face on, and the items in the hotbar and the hand. In game the first heart, six rows tall with only a lit and shaded
edge, read as a gold bow tie under the latch from a few blocks away; it was made a row taller, moved a row down so the
latch hangs only into its dip, and given its darker rim, after which both hearts read as hearts. Pictures in
`builds/screenshots/0.83.0`.

**Known gaps** (not to fix unless asked): a barrel lying on its side turns its carved hearts with it, as vanilla turns a
barrel's side; the lid's underside and the inside are 0.75.0's but for their frame, a tone lighter, and were not looked
at again in game.

## 121. Every Ponder scene checked, and its bugs fixed (0.84.0)

Taran wrote on 2026-12-01 at 04:08 UTC: "Can you fix any bugs you find in ponders scenes?" Read as: play every Ponder
scene this mod registers, at the screen size most players have, and fix what is broken or out of date (wrong or missing
blocks, steps the camera hides, builds off the screen, text over the buttons or under the title, keys with no text,
crashes), keeping each scene's look and voice. Built on main at 0.83.0 (54e1f3ff), which is the shared source.

**The audit.** `PonderAudit` (src/gametest/.../client/PonderAudit.java, in the gametest source set, so never in the jar)
runs in a dev client once a world is joined, with `./gradlew runClient -PponderAudit=check,shots,quit` (build.gradle
passes the option and sets the window to 1280x720, which picks GUI scale 3, 427 by 240: what 720p, 1440p and 4K screens
get at their automatic GUI scale, and the shortest common one; 1080p gets 480 by 270). `check` reads every schematic's
palette against the registries (a block that no longer exists loads as air, a property its block lacks is dropped, both
silently), builds every scene and plays it to its end catching what throws, and compares every text box's key with the
lang file. `shots` opens each of the mod's own 68 scenes once in Ponder's own screen, hides the HUD and toasts, and at
each keyframe (once its text is in) and at the end saves a screenshot and works out where things land as Ponder places
them: each text box (its top follows its pointer's height, `TextWindowElement.render`), what it points at, each
showControls box (`InputWindowElement.render`, `PonderUI.renderSpeechBox`) and the build. A text box reaching the
buttons, a box or pointer off the screen, a pointer on the title's words (`PonderUI` wraps the title at 180), a controls
box off the screen and a build cut off at the top are reported. Results go to `run/ponder-audit` (report.txt,
scenes.json with each scene's keyframes and text, frames.txt with each scene's camera, shots/<scene id>/);
`tools/ponder_sheets.py` lays the shots out a sheet per scene. Two GameTests (`PonderSchematicTests`) keep the palette
check and props.json's props (each a block of its schematic) checked on every run.

The first run found no crash, no scene that never ends and no missing text key. 108 scenes play on mcremix's blocks (68
the mod's own, 40 Create's registered for its tiers); one lang text differs from the code's on purpose. One schematic
named a property its block lacks.

**Fixed.**
- **Builds off the top of the screen.** Twelve scenes reached past the top at 427 by 240, most for good: the catwalk's
  column and cage, the converter's lamp post, the vat-heating basin's mixer and motor, the jungle tree's crown, the
  steel column's ladder, the Bakelite press's motor, the rubber works' lamp, the oil pocket's cave roof; and the argon
  tube, hot blast stove, liquefier and water cooling touched it. Each is drawn smaller or lower, its build's top at
  least 8 GUI pixels down and its plate's front corner no lower than 214: catwalks 0.75 and half a block down, the
  converter 0.75 and half down, the furnace under a basin 0.85 and a block down, tree tap 0.75 and a block down, steel
  column 0.85, water cooling 0.85, liquefier 0.85, Bakelite 0.95 and half down, synthetic rubber 0.85 and a quarter
  down, argon tube 0.95 and half down, the oil pocket 0.6 (from 0.75; lowered instead, its spill's notes fell on the
  buttons), the hot blast stove half a block down.
- **Notes over the buttons, on the title, and controls off the top.** A text box's top follows the height of what it
  points at, so long notes pointing low ran onto the buttons: the support speeds (kinetics tiers), the hot tube (lab
  bench), hot blast (stove), the vat's outlet, the oil spill's two, the launch pad and its pipes, the zinc catalyst,
  sour gas, and the steam engines' first and fourth. Each now points a little higher at the same thing (the middle
  bracket, the glass's top, the pad's far side and far pipe, the tank's top, the engine's and its shaft's tops) or its
  scene is framed so it clears: the rocket 0.33 and three blocks down (from 0.35 and four), sour gas 0.8 and a quarter
  up. Pointers sat on the title's words in the blast furnace (the charge and the flare: 0.55 and a block and a half
  down, from 0.6), the vat (now its side pipe), the liquefier (the valve's and its pipe's left faces) and the
  Pressurizer, whose vessel sat behind the title's words: both its scenes are drawn 0.8 and a block down. Sour gas's
  alumina and the vacuum scene's loading were shown above the screen's top: sour gas is framed lower, and the vessel is
  now loaded from its side.
- **The arc furnace's wiring.** Its power source and both wires stood behind the furnace from the front. The camera now
  turns round for that step, as the off-roader's trunk step does, and back after.
- **Rocket staging.** As the spent stage dropped away the upper stage flew on out of the top of the screen with the text
  half off it, pointing at nothing. The upper stage now holds where it is while the lower one falls, its engine lights
  with a burst of flame, and the text points at that engine; it flies off at the end as before.
- **Electric heat under a furnace.** "Power Grid's electric heaters work too" pointed at a Blaze Burner. The burner is
  now swapped for a running Basin Heater for that step, which has its own keyframe.
- **Ores that no longer generate.** The drill bits scene cut vanilla iron and diamond ore, which no longer generate
  (0.42.0 to 0.44.3): it now cuts hematite in stone and kimberlite diamond ore, mined at the same tiers. The furnace,
  bellows, boiler, basin and blast furnace scenes loaded raw iron and raw copper: they load hematite and malachite,
  which fire the same ways, and two texts say iron ore for raw iron ("enough to fire iron ore into blooms"; "Iron ore
  won't melt into ingots any more").
- **The oil pocket's hose pulley** was saved waterlogged, a property Create's pulley doesn't have (`tools/gen_oil.py`);
  the schematic is regenerated with nothing else changed.

**Checked** with the audit's third full run, with every fix in: all 108 scenes play to their end with nothing thrown,
every schematic names only blocks and properties that exist, every text has its key, and none of the 68 scenes shot has
a note on the buttons, a note or pointer off the screen, a pointer on the title's words, a controls box off the screen
or a build cut off at the top. The scenes changed were looked over a sheet of shots at a time. GameTests: 723 of 723
plain, 730 of 730 with `-Pcompanions` and 723 of 723 with `-Pquests` (174 quests), `PonderSchematicTests`' two among
them (with the oil pocket's old schematic put back, the palette test fails as it should). One review round over the
change found no bug. Pictures in `builds/screenshots/0.84.0`.

**Known gaps** (not to fix unless asked): at 427 by 240 the tops of 18 tall builds sit partly behind the title's words,
which are drawn over them on its dark band; nothing a step points at is under them, and clearing them all would take
most down to 0.5 to 0.72. Create's 40 scenes registered on mcremix blocks were checked to compile and play but not shot
or framed. A narrower window (4:3) gives text boxes less room than the audit's 427 by 240.

## 122. Fire from sticks, a campfire of two sticks on two logs, and a sneaking click that empties the Furnace (0.85.0)

Taran wrote on 2026-12-01 at 17:02 UTC, in a list of nine that was split over three threads; this one took three:
"Let players light campfires and furnaces with sticks before flint and steel", "Change campfire recipe to two sticks on
top of two logs" and "Shift right click should take items out of the furnace even if you have something in your hand.
It should take the fuel items out if nothing is in the top slots." One card asked whether a new campfire goes down
unlit, so that sticks light it; Taran picked unlit (17:09). Built on main at 0.84.0 (28f929ce), which is the shared
source.

**Fire by friction** (`kiln/FireByFriction`). A player holding use with a stick (`#mcremix:fire_sticks`, which is
`#forge:rods/wooden`) on an unlit campfire or soul campfire, or on a Furnace or Steel Furnace with fuel in it to catch,
rubs it. A held use key clicks every 4 ticks, and each rub sends up smoke from just off the face rubbed, thicker as it
goes, with a small flame now and then past halfway, and a brushing sound that rises in pitch. After three seconds
(`RUB_TICKS`, 60 ticks) of rubbing without a break it catches, as flint and steel would light it, and one stick is used
up (not in creative). A gap of more than half a second (`GAP`, 10 ticks), or rubbing another block, starts it over, and
clicking faster doesn't hurry it. The rest of the hold that lit a Furnace does nothing, so the sticks left in hand don't
go on into its firebox. On an unlit Furnace with fuel in it a stick rubs rather than going in as fuel; on an empty or a
lit one it is fuel, as before. Sneaking doesn't rub, and nor does a Deployer (Create's `DeployerFakePlayer`): it only
pushes now and then, and flint and steel is what it lights with. A campfire doesn't catch on the moon; a Steel
Furnace fed oxygen there does, as it would for flint and steel.

**Campfires** go down unlit (`CampfireBlockMixin`, on `CampfireBlock.getStateForPlacement`), both kinds, whether a
player or a Deployer sets them down; campfires in structures and Ponder scenes are as they were saved, and ruins' stay
cold until rubbed. The campfire is two sticks (`#forge:rods/wooden`, as the flint tools' handles are) on two logs
(`#minecraft:logs`) under vanilla's own recipe id, so it crafts in the inventory grid with no coal and the recipe book
still offers it once a stick is picked up (`tools/gen_early.py`). The soul campfire keeps vanilla's recipe.

**The sneaking click** (`kiln/SneakTakesBack`, `KilnBlockEntity.takeBack`). The game gives a block a sneaking click
only when both hands are empty, so `SneakTakesBack` gives a Furnace or Steel Furnace the click always (Forge's
`useBlock` set to ALLOW). A sneaking click takes back what is finished first, then what waits on the grate, the last
slot first, then, once the chamber is empty, the fuel; a fire already burning keeps the piece it is burning. With
nothing in the Furnace the click goes on to what is in hand, so a block still goes down against an empty Furnace. An
empty hand without sneaking still takes what is finished.

**Text.** The Furnace's Ponder scene rubs a stick alight (smoke, then flame) and shows a sneaking click with clay in
hand, and its two texts say so; the Steel Furnace's lighting text lists the stick. The Furnace's tooltip, its goggles
line when unlit ("Not lit: rub a stick on it, or use flint and steel"), JEI's line on Furnace fuel, a JEI page on the
campfire, the soul campfire and the stick, the Hearth's "Food Goes on the Fire" and "Light It" quests (keys, titles and
tasks unchanged), DESIGN.md and the README.

**Checked** with GameTests in a fresh test world: 729 of 729 plain, 736 of 736 with `-Pcompanions` and 729 of 729 with
`-Pquests` (174 quests), six new among them. `FireByFrictionTests`: a campfire a player sets down is unlit, and a stick
held to it hasn't lit it a tick short of three seconds, lights it at three using one stick, and uses no more for the
rest of the hold; a pause of a second, or rubbing another campfire, starts it over; a stick lights a Furnace's planks,
or its sticks, without going in as fuel, and the rest of the hold puts none in, while sticks clicked into an empty
Furnace are fuel; a Deployer's stick lights neither a campfire nor a Furnace; the campfire crafts from two sticks on two
logs of any wood in the inventory grid or anywhere in a table, logs on sticks make nothing, vanilla's coal recipe makes
nothing and the soul campfire keeps its own. `KilnTests.sneakingTakesThingsBackWhateverIsInHand`: sneaking with
cobblestone in hand (which a plain click would load to fire) takes back the bricks, then the sand, then the clay, then
the planks, and once the Furnace is empty the cobblestone goes down on it. In a dev client joined to a dev server, by hand: a campfire set down was unlit;
holding right-click on it with three sticks sent up smoke, then a flame, and it caught, two sticks left; a Furnace with
six planks did the same and kept its planks (five, the sixth burning) with no stick in its firebox; three sneaking
clicks with cobblestone in hand took back four clay balls, then the five planks while the fire burnt on, then set the
cobblestone down. The Furnace's and the Steel Furnace's Ponder scenes played to their end in the audit (`only=` the
two) with no problem found, the Furnace's again after the fix below, and the changed steps were looked over in shots. The jar's refmap maps the
mixin's `getStateForPlacement` to `m_5573_`. One review round found no bug: it moved the sneaking click's controls box
over the chimney, where the note no longer covers its "Sneak +", and corrected a line that said nothing catches on the
moon (a Steel Furnace fed oxygen there does, as it does for flint and steel). Pictures in `builds/screenshots/0.85.0`.

**Known gaps** (not to fix unless asked): a sneaking click on a Furnace with anything in it takes something out, so a
block goes down against it sneaking only once it is empty. A stick can't be added as fuel to an unlit Furnace that
already has fuel, as it rubs instead: more sticks go in once it is lit, or through a hopper or funnel. Letting go for
more than half a second starts the rubbing over, and so would a connection that drops clicks for that long. In
adventure mode a stick still rubs a campfire alight, where vanilla's flint and steel can't light one. The rubbing's
sounds weren't heard (no audio in the cloud).

## 123. Fewer zombie villagers in ruins, and no panel beside the Bessemer converter (0.86.0)

Taran wrote on 2026-12-01 at 17:02 UTC, in a list of nine changes and fixes: "Abandoned villages spawn too many zombie
villagers." and "Remove the extra plane on the left side of the bessemer converter." This section covers those two;
the threads "Light fires with sticks before flint" (0.85.0) and "Clean up JEI and Jade leftovers" take the rest. Built
on main at 0.85.0 (5d4fa850), which is the shared source.

**Zombie villagers in ruins, a few at a time.** Since 0.43.0 (section 57) every zombie and husk entry the natural
spawner offered inside a village was swapped for a zombie villager entry as likely and in groups as big: four, as
zombies come. A ruin keeps none of its torches, so after sunset it is dark from end to end, and close to a quarter of
the monsters spawning in it were zombie villagers, four at a time, with nothing to stop them but the mob cap; those
under what is left of a roof lived through the day. Now (`RuinSpawns`):
- the swapped entry comes alone (1 to 1), as vanilla's own zombie villager entry does, still as likely as the zombie or
  husk entry it replaces;
- and only while the village has fewer than three zombie villagers about (`zombieVillagersPerRuin` in the server
  config, 1 to 64): living ones in the box round its pieces or within 16 blocks of it across and 8 up or down (`ROAM`,
  `ROAM_UP`), whatever brought them there. With three about, its zombies and husks come as plain zombies and husks, and
  no zombie villager spawns in it at all, not even the one in twenty the biome spawns anywhere, until one of the three
  is gone: burnt up at dawn, killed, cured, wandered off or despawned.
- A village is counted once a tick however often the spawner asks, and again within the tick only when a zombie
  villager joins or leaves a world (`EntityJoinLevelEvent`, `EntityLeaveLevelEvent`), so two chunks of one village
  spawning in the same tick can't take it past three. Counting stops at the limit.

So a ruin after dark soon has its three, and the rest of its zombies are plain ones. Three is enough to find and cure a
pair in a night without the streets filling up; the server config takes it anywhere from 1 to 64. `ruinAt` gives the
village a position is in (`inRuin` asks it), and `zombieVillagersAbout` its count, both public for the tests.

**The converter's intake panel.** The cradle drew the wind box's intake as a single 11 by 11 pixel panel 0.1 pixel
proud of the east stand, the converter's left seen from in front, though that stand is only 6 pixels wide: from the side
it hung out past the stand as a loose square, and from in front and behind it showed as a thin plane. It is gone from
the cradle's block model and the item model, and its texture (`blast_furnace/intake.png`) with it, as nothing else used
it. The stand, the wind box's steel box between the stand and the vessel, and the trunnion are as they were, and a fan
or a pipe still meets the stand's side.

**Files.** `village/RuinSpawns.java`, `config/RemixConfig.java` (`zombieVillagersPerRuin`), `RottedWoodTests`
(`zombiesInRuinsAreAFewZombieVillagers` in place of `zombiesInRuinsAreZombieVillagers`), `tools/gen_blast_furnace.py`,
the converter's cradle, vessel and item models (the vessel only lost the unused texture's name),
`textures/block/blast_furnace/intake.png` (deleted), `gradle.properties`, `README.md`, `docs/DESIGN.md`, this section
and `TEST_REPORT.md`.

**Checked.** `zombiesInRuinsAreAFewZombieVillagers` (in place of `zombiesInRuinsAreZombieVillagers`) sets a plains house
as a village's only piece, as before, and in one tick, so no other test's zombie villagers come or go meanwhile: below
the limit the zombie and husk entries are single zombie villager entries as likely, the biome's own zombie villager
entry stays, and the same entries come back when the spawner checks again; with three zombie villagers spawned in the
house the list is the biome's zombie, husk and skeleton entries alone; with one of them discarded the zombie villager
entries are back. With the old `onPotentialSpawns` put back it fails on its first check ("coming alone"). In a dev
client on a superflat world with villages, a plains ruin at midnight with the player perched 26 blocks over its middle
(so all of it is far enough off to spawn in) had 1 to 3 zombie villagers within 72 blocks of its middle in each of 16
counts over 8 minutes, never more, with 0 to 2 plain zombies, 2 to 12 skeletons, 2 to 7 creepers and 1 to 12 spiders
about. The converter was shot from in front on its left and from its left, with the old models and texture put back for
the before pictures. GameTests: 729 of 729 plain, 736 of 736 with `-Pcompanions` and 729 of 729 with `-Pquests` (174
quests), on main's 0.85.0 merged in; on 0.84.0 they had passed twice, before and after the last change (the biome's own
zombie villager entry dropped at the limit). The dev world checks ran before the merge, as 0.85.0 touches neither
spawning nor the converter. Pictures in `builds/screenshots/0.86.0`.

**Known gaps** (not to fix unless asked): zombie villagers a player brings into a ruin, or cures there, count towards
its three, so a curing pen in a ruin keeps new ones from rising until those are cured or taken away; two villages
within 32 blocks of each other count some of the same zombie villagers. The intake panel was the only mark of where the
blast goes in: the wind box's side is now plain industrial iron, as the other stand is.

## 124. Raw ores, crushed ores and cold furnaces out of JEI, and Jade's tools (0.87.0)

Taran wrote on 2026-12-01 at 17:02 UTC, in a list of nine changes (the others went to "Light fires with sticks before
flint", 0.85.0, and "Fix village zombies and Bessemer plane", 0.86.0): "Remove raw copper, raw zinc, and raw iron from
JEI.", "Replace or remove Create's crushed raw ores.", "Remove Minecraft's furnace, blast furnace, and smoker from JEI."
and "Jade still shows wooden tools." Read as: what the game still registers but nothing gives any more (raw iron, copper
and zinc, and raw gold and the four raw ore blocks with them, as nothing gives those either) leaves JEI, and the recipes
that only make or take it with it; Create's crushed ores are removed, as each real mineral goes its own way to its metal
(section 56, 0.42.0), and what they did that still makes sense goes on with the minerals; the Cold Furnace, smoker and
blast furnace leave JEI while furnaces are cold; and Jade's harvest tool icon shows this mod's tools. Built on main at
0.84.0 (28f929ce), with main's 0.85.0 (5d4fa850) and 0.86.0 (4439c4d2) merged in. Claimed as 0.86.0, a claim lost to
another thread's; built as 0.87.0.

**Left out of JEI.** `compat/Leftovers.java` names what the mod has left behind, with nothing of JEI's in it so the
GameTests can hold the recipes to it. Gone from the game: vanilla's raw iron, copper and gold, Create's raw zinc, their
four blocks and all thirteen of Create's crushed ores; these are out of every creative tab too (`Leftovers.fillTabs`, as
wooden and stone tools are), so out of JEI's list, which is built from the tabs. While furnaces are cold (the server
config can light them, and then they come back): the Cold Furnace, smoker and blast furnace, which stay in the creative
tabs. The JEI plugin takes those out of the list and hides every recipe, on any tab, that makes one, or has a slot that
only something gone from the game fills (`Leftovers.needsOrMakes`; JEI otherwise keeps such a recipe and shows the
hidden item in its slot): crafting raw ore into its block and back, melting raw ore blocks and raw zinc, the blast
furnace's raw iron, and the smoker's and blast furnace's own crafting. A recipe whose slot a mineral fills too stays and
shows only the mineral (melting by `forge:raw_materials/iron`), and so does one that only takes a Cold Furnace (the
furnace minecart). The Furnace tab, which the plugin builds itself, shows only what is left of a firing or smelting that
took raw ore. The furnaces' info pages ("This has gone cold for good", "Villagers still work at it, though") are gone
with them. Smokers and blast furnaces are still crafted round a Furnace for butchers and armorers; JEI just no longer
shows how while they are cold.

**Create's crushed ores, removed.** What they did goes on with the real minerals:
- **Ore blocks** Create crushed into crushed ore crush into the minerals that took their place in the world
  (`OreBodies.vanillaOres()`), a mineral and three quarters of another and experience, as the mod's own ores crush: iron
  ore into hematite, deepslate iron ore into magnetite, copper ores into chalcopyrite, gold ores into gold quartz,
  Create's zinc ores into sphalerite. Any mod's aluminium ore (`forge:ores/aluminum`, bauxite ore among them) crushes
  into bauxite, as the mod's own bauxite ore crushing did; both matched bauxite ore until now, and the mod's is gone.
- **Gold quartz**, which crushed as raw gold (its tag) into crushed gold that washed into nine nuggets and half the time
  a quartz, crushes straight into nine gold nuggets, a quartz half the time and three quarters of two experience
  nuggets.
- **Two blooms at Blazing**: bog iron, hematite, magnetite and vanilla's iron ore fire into two blooms at Blazing, as
  crushed raw iron did.
- **The electromagnet** pulls magnetite's iron out as nuggets, nine and three quarters of nine more, where it gave one
  crushed iron and three quarters of another (which its own magnet then pulled about nine nuggets apiece out of).
- **The precision mechanism**'s scraps have gold nuggets (5 in 150) where crushed gold (2) and gold nuggets (3) were.
Off (`forge:false`): Create's crushing of raw ore and raw ore blocks of all thirteen metals (the minerals in
`forge:raw_materials` crushed as those), of the six ores no mod here has (nickel, osmium, platinum, quicksilver, silver,
uranium), its washing of crushed ore, smelting and blasting of crushed copper, gold and zinc (iron's were off already),
and Power Grid's magnetizing of crushed iron: 43 recipes, and 10 of Create's taken over (the nine ore crushings and the
precision mechanism). The mod's own melting of crushed ore, firing of crushed iron into blooms and blast furnace charge
of crushed iron are gone. Recipes Create loads only with another mod (its compat ones) are left alone, and so are tin
and lead ore and Create's ore stones, already taken over or off. The items stay registered, as Create's, unobtainable.
`tools/gen_ores.py`'s `crushed_ores()` reads Create's and Power Grid's jars for every recipe that names a crushed ore
and writes all of this. The Ponder bloom step ("At Blazing, iron ore fires into two blooms instead of one"), the bloom
quest (now "Iron Ore Won't Smelt") and the Iron quest ("Fire ore at Blazing and it gives two blooms for one", where it
said Create's crushing and washing still work) say so.

**Jade.** Jade's harvest tool icon, beside a block's name, is the first tool on its lists that harvests the block:
wooden, stone, iron, diamond and netherite pickaxes, axes, shovels and hoes, and a wooden sword for cobwebs and bamboo,
so it showed tools the game no longer has. `compat/jade/RemixJadePlugin` (loaded by Jade only where it is installed;
build.gradle compiles against Jade 11.13.3 and puts it in `-Pcompanions` runs) puts this mod's lists in their place by
name (`JadeTools`): flint, bronze, iron, diamond and netherite, and the flint knife for the sword's blocks, keeping any
block Jade or another mod added to a list by hand. So stone and hematite show a flint pickaxe, logs a flint hatchet,
dirt a flint shovel, hay a flint hoe, gold quartz and kimberlite's diamonds an iron pickaxe (flint and bronze rank below
iron), obsidian a diamond one and cobwebs the flint knife. Shears are Jade's own, as they were. Jade shows no tool at
all for a block that what the player holds makes no headway on, as for bedrock, and bare hands make none on a log
(0.43.2), so a log showed no tool until an axe was in hand, when the hint is needed least. `NeededTool` shows it there,
beside the name as Jade does, under Jade's own harvest tool settings and with none of its own.

**Load order.** With Jade on the classpath, `-Pcompanions` runs sorted Forge after this mod, and in a dev run Forge's
jar carries all of vanilla's data, so its copies of vanilla's files sat above this mod's: vanilla's wooden tools and
trapped chest came back and three companion GameTests failed. `mods.toml` now loads this mod after Forge (`ordering =
"AFTER"`), as it was in practice; a real Forge jar holds none of vanilla's data, so outside dev runs nothing changes.

**Checked** with GameTests in a fresh test world, with 0.85.0 merged in and again with 0.86.0: 732 of 732 plain, 740 of
740 with `-Pcompanions` and 732 of 732 with `-Pquests` (174 quests), four new among them.
`LeftoversTests.jeiLeavesOutRawOresColdFurnacesAndWhatMakesThem`: what is gone is the eight raw ores and blocks and the
thirteen crushed ores, and nothing else; the three furnaces are left out only while furnaces are cold; hematite, gold
quartz, iron ingots, iron ore and the furnace minecart stay; the smoker's and blast furnace's crafting, raw iron's and
its block's, melting a raw iron block and raw zinc, firing raw iron and the blast furnace's raw iron charge are left
out, while the furnace recipe (which makes the Furnace), the furnace minecart, melting by `forge:raw_materials`, firing
hematite and the blast furnace's hematite charge stay; with furnaces lit the smoker's and blast furnace's crafting come
back. `LeftoversTests.whatIsGoneIsInNoCreativeTab`: no creative tab shows a raw or crushed ore or gives one to the
search tab, and the three furnaces and iron ingots are still in one.
`OreTests.crushedOresAreGoneAndTheMineralsDoTheirWork`: the thirteen crushed ores are registered and gone; no recipe
makes or takes one, a sequenced assembly's scraps included; every old ore block crushes into the mineral that replaced
it and only that; gold quartz crushes one way, into nine gold nuggets and now and then a quartz; the electromagnet pulls
more than nine iron nuggets out of magnetite; bauxite ore crushes one way, into bauxite; and the precision mechanism's
scraps give gold nuggets 5 in 150. `KilnTests.kilnBlazingDoublesIronMinerals` (hematite at Blazing gives two blooms,
where crushed iron did) and `OreTests`' melting and Blazing checks changed with them. With Jade (`-Pcompanions`),
`jadeShowsThisModsTools`: five lists by Jade's names, no wooden, stone or gold tool on them, the first tool each shows
for stone, hematite ore, gold quartz ore, kimberlite's diamond ore, obsidian, an oak log, dirt, hay and a cobweb; and
that Jade shows a log no tool bare-handed or with a pickaxe in hand, which `NeededTool` fills, while it shows planks'
tool, a log's with a hatchet in hand, and nothing for bedrock. The companion runs failed three tests until the load
order fix above (the ruins whole and in parts differed in their rotted logs and vines, and vanilla's wooden tools and
trapped chest crafted). In a dev client joined to a dev server (`-Pcompanions`), by hand: JEI's search found no raw ore
but food, no crushed ore, and of the furnaces only this mod's and the furnace minecart; iron ore's uses showed its
crushing into hematite and the Furnace tab's Searing firing with Blazing's two blooms; Jade, in survival, showed the
tools listed above, and an oak log the flint hatchet bare-handed or with a flint pickaxe in hand (with the hatchet in
hand, Jade's own icon and a tick). One review round, a read of the whole change: nothing more to fix. Pictures in
`builds/screenshots/0.87.0`.

**Known gaps** (not to fix unless asked): vanilla's old iron, copper and gold ore blocks and Create's zinc ore still
show in JEI and the creative tabs, as a player can still hold one (they crush into the minerals); a recipe that names a
crushed ore only through a tag would not be caught by `crushed_ores()` (none does in this pack); JEI's info pages and
other tabs that hold no recipe objects of the game's own (anvil repair, brewing) are not looked through, and none of
them shows a raw or crushed ore here; Jade's harvest tool lists are Jade's own code, not its API, so a Jade whose lists
differ from 11.13.3's logs an error at load and keeps its own icons.

## 125. Every fluid drawn as what it is (0.88.0)

Taran wrote on 2026-12-01 at 19:12 UTC: "Can you make all the fluids in this mod look good? Molten metals are already
done and the types of water should just get the water textures." Read as: every liquid and gas of the chemical works
but the molten metals (0.82.0) drawn to look like what it is, still and flowing, wherever a fluid shows (standing in
the world, running off a ledge, in buckets, basins, tanks and lab glass, as a pipe stream, in Ponder and JEI), clean as
Taran's texture rules ask; salt water, warm water and cold water drawn with vanilla's water textures. Built on main at
0.84.0 (28f929ce) and moved onto 0.85.0, 0.86.0 and 0.87.0 (5d0fe28d) as they landed; 0.87.0 is the shared source.

**Before.** Every chemical's textures but molten sodium's came from `gen_assets.liquid_textures`: the same crossing sine
waves in its colours, with a dotted line along every crest, so that a pool of anything read as a diagonal plaid
repeating block after block, and the three waters as three more plaids in blue.

**The waters.** `Chemical.waterTint` gives salt water, warm water and cold water a blue each: salt water #2F83B8, a
sea's blue-green; warm water #45ADF2, vanilla's lukewarm ocean; cold water #3D57D6, vanilla's cold ocean.
`ChemicalFluidType` draws them with vanilla's `water_still` and `water_flow`, its `water_overlay` on a side seen through
glass and its underwater overlay, tinted that blue, and their buckets take the blue through Forge's fluid container
colours: `McRemixClient` registers `DynamicFluidContainerModel.Colors` for every chemical's bucket, which leaves the
others as their textures are. Their own textures are gone, and their blocks' particle is vanilla's water. Seen from
inside, the fog is each one's colour, as before.

**Every other chemical** is drawn by `tools/gen_fluids.py` (new), in its own colours and not tinted, as vanilla draws a
liquid: a flat body in a few tones, set by how much of the surface each covers as vanilla's water is (42% a shade
lighter, 14%, 6% and 2.5% lighter still), with soft lights moving on it and no pattern to repeat. Its noise is
gen_molten's `Fbm`, which repeats across the texture and round the loop, so the textures tile and loop. Each liquid has
a kind (`LOOKS`, drawn by `STYLES`):

- **Clear** (25: the solvents and spirits, the thin acids, the solutions and salts, naphtha, kerosene and gasoline,
  coolant): see-through, short soft lights in long thin bands across the texture, so that tiled they join into long
  ripples as water's do.
- **Oily** (14: light oil and diesel, glycol and ethylene dichloride, the aromatic oils, sulfuric and mixed acid):
  broader, slower swells, a shade darker between them.
- **Tar** (13: coal tar, pitch, creosote and the carbolic oils, crude oil, heavy oil, fuel oil and bitumen, ferric
  chloride): dark, glossy and opaque, the sky caught softly on long swells. Crude oil, heavy oil and fuel oil have an
  oil's sheen across them, bronze to blue-green.
- **Milky** (4: wash, latex, bauxite liquor and foul soda): cloudy and opaque, soft long bands of lighter and darker.
- **Melt** (3: molten salt, molten sulfur and the indigo melt): glowing, its troughs a deeper colour, as a molten
  metal's are.
- **Boiling** (4: liquid air, nitrogen, oxygen and hydrogen): clear, with a few small bubbles rising and bursting.
- **Gas** (32): no surface, only a haze in four thicknesses that turns and drifts, thick enough to see in a tank's
  window.

The seven hot liquids (the hot cuts, hot vinegar and hot coolant) have faint steam drifting off them. A still texture is
16 x 16, 32 frames blended, two to five ticks a frame by kind (thin liquids quicker); a flowing one is 32 x 32, the same
surface drawn out down the fall and softened (`FLOW_SOFT`, so that a spreading pool's streaks don't hatch), scrolling a
pixel a frame, one to three ticks. A liquid that isn't `Chemical.clear` stands solid in the world, so it is drawn solid,
and a tank or JEI shows it as the world does. Molten sodium stays as 0.82.0 drew it (`gen_molten`).
`gen_assets.gen_chemicals` writes every chemical's textures from `gen_fluids`, and `liquid_frame` and
`liquid_textures` are gone.

**Measured** as Taran's texture rules ask (the darkest 2% of pixels over mean luma, and sd over mean, over every frame
of the still texture): clear liquids 0.95 to 0.99 and at most 0.09, oily 0.91 to 0.94 and 0.09, milky 0.89 to 0.96 and
0.12, melts 0.88 to 0.91 and 0.08, boiling 0.97 to 0.99 and 0.06, gases 0.94 to 1.00 and 0.06, and tars 0.81 to 0.90
and up to 0.28 (bitumen: a body nearly black, with the sky on its swells), against vanilla's water, tinted as in the
plains, at 0.93 and 0.10, and its lava at 0.79 and 0.18. The darkest pixel of any is bitumen's, luma 28.

**Tests.** `FluidLookTests.everyChemicalIsDrawnAsWhatItIs` (new): every chemical but the waters has its own still and
flowing textures and their `.mcmeta`, frames 16 and 32 pixels across, nothing darker than luma 22 and its darkest 2% at
least 0.7 of its mean, and its block's particle is its still texture; the waters have no texture of their own, their
particle is vanilla's water and their tint a blue. It shares `SandMoldTests.resource` and `json`.

**Checked** with `tools/gen_assets.py` and `tools/gen_quests.py` on the tree on 0.87.0 (only this change's files differ
from main, and a second run changed nothing), `tools/check_zfight.py` (0 fights), the GameTests in a fresh test world
(733 of 733 plain, 741 of 741 with `-Pcompanions` and 733 of 733 with `-Pquests`, 174 quests, on 0.87.0; 730, 737 and
730 on 0.85.0 and again on 0.86.0), and in a dev client joined to a dev server on 0.84.0, each view with the old
textures and the new: pools of the 46 liquids that stand in the world as they are, eight of them poured off a ledge, the
other 17 (the acids, the cryogenic and the hot ones, and molten sulfur, which change where they stand) and the three
waters in basins, windowed copper tanks of all 32 gases, and every bucket in JEI. One review pass found no bug; it made
the four liquids that stand solid in the world solid in their textures too, and dropped colours `LOOKS` gave that
nothing drew. The jar is 1.3 MB smaller than 0.87.0's: the fluids' textures are 0.54 MB where they were 1.89 MB.
Pictures in `builds/screenshots/0.88.0`.

**Known gaps** (not to fix unless asked): in a tank's window a gas is a haze, and the copper behind it shows through
faintly. Unlike vanilla's water, which takes its biome's colour, the three waters are each the same blue in every
biome. Seen from inside, a liquid's fog is still its `Chemical.color`, close to its new texture's average (within 15 in
each channel for most, 34 at most) but not drawn from it; pitch's and bitumen's are darker than their textures.

## 126. A launch's own flame and smoke in the rocket's Ponder scenes, and fire that moves in every scene (0.89.0)

Taran wrote on 2026-12-01 at 22:08 UTC: "Can you make ponders use the real particle effects for rockets and the real
animated fire and campfire textures for those blocks?" Read as: the rocket's three Ponder scenes show the very particles
a launch, a staging and a landing make in the world, made by the same code, and fire and campfires in Ponder scenes
flicker as they do in the world. Built on main at 0.85.0 (5d4fa850), which is the shared source, with 0.86.0, 0.87.0 and
0.88.0 merged in as they landed.

**Why fire stood still.** Ponder draws a scene's blocks once into a buffer and draws that each frame, as the game does
its chunks. The game moves every animated texture on each tick, so with no other mods Ponder's fire moves (seen in a dev
client). Embeddium, which Oculus needs and which Taran plays with (the shaders in their screenshots), moves only the
animated textures it saw drawn since the last tick, to save uploading the rest, and it sees only what the world draws.
So a campfire, fire, lava or water in a Ponder scene stood on whatever frame it was last on in the world. Filmed with
Embeddium 0.3.31 (`./gradlew runClient -Pembeddium`, dev only), the glass lab still's campfire was the same in every
frame.

**The fix** (`client/PonderTextures`). At the start of each client tick with a Ponder scene open, every animated texture
its blocks are drawn with (their models' quads, eight random picks of each so both of fire's models are found) and its
fluids' (still, flowing and overlay) is marked as in sight through Embeddium's own call for it
(`SpriteUtil.markSpriteActive`, the same in Rubidium), reached by reflection; the game then moves them on with the
world's. Each block state's animated textures are kept until its model changes (a resource reload) or Ponder closes; a
model that throws when read away from the world is left as it was. Without Embeddium or Rubidium nothing is done.
Campfires in Ponder scenes are set down lit, as before: 0.85.0's unlit campfires are only those a player or a Deployer
sets down.

**The rocket's particles.** Its scenes had flames and smoke of their own making, and none of the launch's billows.
- `RocketClient`'s launch effects are functions of their own on any level: the flame out of the bell (`exhaust`), what
  it hits (`hit`: a pad's vents up to 24 blocks down, else the ground washed up to 16), the vents (`vents`), the ground
  (`wash`), the two long tongues of flame seen from afar (`tongues`), the trail (`trail`), a spent stage's vapour
  (`vapour`) and a hydrogen tank's boil-off (`valve`). The world calls them as it did, the same particles in the same
  numbers.
- The rocket's smoke and flame (0.54.0) are particle types now (`mcremix:rocket_smoke`, `mcremix:rocket_flame`;
  `rocket/PlumeParticles`), so any level makes them with `addParticle`, Ponder's included, where before they went
  straight to the client's particle engine. They are made at any distance (the types' `overrideLimiter`), as before. A
  client joined to a server older than 0.89.0 loses both types and makes no plume rather than crash.
- `ponder/Plume` runs that code from a Ponder emitter each tick, from the bell of a section as Ponder moves it. Ponder
  moves a section by drawing it elsewhere, its blocks staying where they stood, so the scene says what is under the bell
  rather than the code looking down for it.
- **The launch** (Flying to the moon): the engine lights at a third of full power and spools up over three seconds, the
  pad's vents billowing north and south as in the world; at lift-off the flame comes out from under the rocket and the
  vents fade as it climbs, a trail of smoke left under it. The smoke hangs over the pad for the two notes after, as it
  does in the world.
- **Stages**: the hydrogen tanks let off puffs of boil-off during the hydrogen note; the first stage lights and lifts as
  above; at staging the server's puff of 30 clouds, vapour trailing from the falling stage, and the upper stage's flame
  hitting nothing, held in view; it lays its trail as it flies off.
- **Landing** (the moon): no smoke; the exhaust throws up the moon dust under it, burning through the hover (it went out
  10 ticks early before), the gentle descent and the hop; the crumpled legs and their mending throw block dust as the
  server does.

**Dev tools.** `-Pembeddium` (above), and `film=<from>-<to>` for `PonderAudit`'s `shots`: every tick of a scene from one
to the other, each a frame of its own (the scene moves on a tick only once a frame of it has been drawn), to
`shots/<scene id>/film_<tick>.png`.

**Checked** in a dev client joined to a dev server. The audit (`check`) plays all three rocket scenes to their end with
nothing thrown. Filmed tick by tick: the launch (ticks 952 to 1275), the stages (147 to 580) and the landing (21 to
610), the changed steps looked over frame by frame. With Embeddium, the glass lab still's campfire changed in no pixel
from frame to frame before the fix and in about 1,400 to 1,900 after, and the titanium scene's fire in 2,000 to 3,200 of
the 9,600 pixels measured each frame. With Embeddium, the audit (`check,shots,create`) played and shot all 108 scenes on
the mod's blocks with nothing thrown; its only notes are layout ones on Create's own scenes registered for the mod's
blocks, which 0.84.0 played but didn't shoot, and the lang text that differs on purpose. In the furnace heat scene, lava
and a campfire moved from frame to frame too. GameTests: 733 of 733 plain, 741 of 741 with `-Pcompanions` and 733 of 733
with `-Pquests` (174 quests), none new, with 0.88.0 merged in, and before it on 0.85.0 and with 0.86.0 and 0.87.0. One
review round found one bug: with Embeddium, a block whose model throws when read away from the world (wanting model data
only the world gives) would have crashed the game every tick a scene holding it was open; each block's textures are now
read under a guard. It also found the audit's films starting late when asked for a tick under 20, and a mistyped `film=`
stopping the audit; both fixed. Pictures in `builds/screenshots/0.89.0`.

**Known gaps** (not to fix unless asked): after the launch the smoke hides the pad the last two notes point at, as it
would in the world. Water was not filmed with Embeddium; it is marked as lava is. Ponder scenes have no sound, so the
hydrogen valve's hiss isn't heard. Another mod that skips animating unseen textures as Embeddium does (none known but
Rubidium, which is handled) would leave them still. A film's frames are drawn at whatever part of a tick the game is at,
so a moving section can sit a fraction of a tick off in one (dev only).

## 127. Crude oil's pools without lines (0.90.0)

Taran wrote on 2026-12-02 at 23:00 UTC: "Can you tweak the crude oil texture so that when it tiles it doesn't have a
bunch of lines through it? My other mod Exploration Remix uses it in its underground pools.", and at 23:10, of the rest
of 0.88.0's fluids: "Everything else looks good. Crude oil is the only one to redo because it generates in pools." Read
as: crude oil's still texture, the one a pool shows, redrawn so that tiled it draws no lines; every other fluid, and
crude oil's flowing texture, left as 0.88.0 drew them. Built on main at 0.89.0 (8e9709b9).

**Before.** 0.88.0 drew crude oil as a tar: its swells came from a field one cell across a block and five down (`long`),
so each ran the whole width of the texture, two or three pixels high, its crest lit towards the sky. Tiled, every
block's swells met its neighbours' and ran on across the pool as pale lines a few pixels apart; in the worst frame one
row of the texture was 57% lighter on average than the frame.

**Now.** Crude oil's `LOOKS` entry has `pool`, and `gen_fluids.still` draws such a liquid's still texture as `POOL` says
rather than as its kind: small short ripples, three across a block (`ripple`, a field of its own, 3 and 6 cells across
and twice as many down, warped a pixel), lit more softly than a tar (5%, 12% and 22% of the way to its light, over 30%,
10% and 3% of the surface, where a tar goes 7%, 16% and 34%), with its oil's sheen as before; and evened out (`_even`):
each frame's row and column means are taken out of the field before its tones are cut, so that no row or column is
lighter than another on average and no ripple joins into a line from block to block, across the pool or down it. Its
worst row or column is now 8% off its frame's mean, against 17% for vanilla's lava and 12% for its water. Its colours,
darkness and loop are as before (mean luma 38 where it was 39). `ripple` is added after the other fields, so their noise
is unchanged: gen_assets changes no file but `crude_oil_still.png`.

**Tests.** `FluidLookTests.crudeOilTilesWithoutLines` (new): no row or column of any frame of crude oil's still texture
is more than 12% off the frame's mean luma (0.88.0's was 57% off in its worst frame).

**Checked** on 2026-12-02. `./gradlew build`: `mcremix-1.20.1-0.90.0.jar`, 10,258,634 bytes, SHA-256
`29744440…66c96aa315`, in `builds` with its zip. GameTests: 734 of 734 plain, 742 of 742 with `-Pcompanions` and 734 of
734 with `-Pquests` (174 quests), one new. gen_assets run twice changed `crude_oil_still.png` and nothing else, the same
both times; `check_zfight` finds 0 fights. The new test's check, run outside the game, finds 148 rows and columns of
0.88.0's texture over 12% and none of the new one's. One review pass found no bug. In a dev client joined to a dev
server, a pool of crude oil 32 blocks by 24 in a stone shore, seen from the shore, from above and from a corner in
daylight, then roofed over as a cave lit by glowstone and lanterns, each with 0.88.0's texture and the new one, swapped
and reloaded with F3+T: 0.88.0's runs in pale lines across the whole pool, the new one in small ripples with no lines in
any view. Pictures in `builds/screenshots/0.90.0`.

**Known gaps** (not to fix unless asked): the other tars and the cloudy liquids still draw lines when tiled, as crude
oil did, but they stand in the world only where a player pours them; Taran asked for crude oil alone. Crude oil's
flowing texture, on falls and spreading edges, is still a tar's, streaked down the fall. Seen close, the ripples lean a
little to one side, which repeats from block to block as a faint slant, not as lines.

## 128. Nether quartz in crimsite veins, moved from Exploration Remix, and crimsite nether quartz ore (0.91.0)

Taran wrote on 2026-12-03 at 13:44 UTC: "Can you move the nether quartz veins to the Progression Remix mod and add
crimsite nether quartz?" Exploration Remix had drawn the Nether's quartz in long veins of Create's crimsite through the
netherrack since its 0.33.3, with vanilla's nether quartz ore as their ore. Read as: the veins move here, drawn as they
were and in the same places, with a new ore of this mod's, nether quartz set in crimsite, as their ore, and Exploration
Remix stops drawing them (its 0.36.2, a pull request of its own). Built on main at 0.90.0 (ea207440).

Three cards were posted on 2026-12-03 at 13:56 UTC, each built on its recommended pick meanwhile: the ore's look (A,
vanilla's quartz shards, built; B, druses of quartz prisms; C, thin seams of quartz), whether vanilla's quartz ore should
fringe the veins (Taran chose "A thin fringe of it" at 14:04, built), and whether the ore mines like crimsite or like
vanilla's quartz ore (like crimsite, a little harder, built). Two are still open.

**The ore.** `Mineral.NETHER_QUARTZ` in `Host.CRIMSITE` alone: `mcremix:crimsite_nether_quartz_ore`, "Crimsite Nether
Quartz Ore", four looks drawn at random like every ore of this mod's. Any pickaxe mines it (`Tier.NONE`) for one of
vanilla's quartz, more with Fortune (`ore_drops`), and 2 to 5 experience, as vanilla's nether quartz ore gives; Silk
Touch keeps the block; a bare hand gets nothing. It breaks like crimsite, a little harder, as every ore of this mod's
breaks like its rock: hardness 4.5 (deepslate's 3 and 1.5), half again vanilla's nether quartz ore's 3. Red on maps. It
is in `forge:ores/quartz`, `forge:ores`, `forge:ore_rates/singular`, `mineable/pickaxe` and `mcremix:ores/nether_quartz`,
blocks and items. Create's crushing (`crushing/nether_quartz_ore`, the tag) gives two quartz, a third one time in four and
an experience nugget three times in four over 350 ticks, as Create crushes vanilla's nether quartz ore, without its
netherrack.

**Its look** (`gen_ores.NETHER_QUARTZ_LOOK`, `'vanilla'`): vanilla's own nether quartz drawing lifted off netherrack onto
each of crimsite's four textures (`lifted_nether_quartz`), its crystals as vanilla draws them and the red rim round
them, which vanilla takes from netherrack, set to a red of crimsite's own (its pixels' 81st percentile of light, where
vanilla's rim sits in netherrack's); the second and fourth looks are the drawing turned over its diagonal, the third and
fourth with its shards moved. `'crystals'` (B) and `'seams'` (C) draw quartz prisms and veinlets as the other ores are
drawn (`draw_nether_quartz`), and either can be had by changing the one word.

**The veins** (`NetherQuartzVeins`, `NetherQuartzVeinsFeature`). Exploration Remix's code, moved: vanilla's ore vein
noises and numbers (OreVeinifier) redrawn for the Nether, whose noise settings turn ore veins off, on 4 by 8 by 4 cells
from the Nether's floor to its roof, 8 rows off each, ribbons half as thick again as vanilla's (0.12) and no raw blocks.
The noises are seeded from the names Exploration Remix gave them and hashed with its hash, so in a world begun with its
veins they run on into new ground in the same places. The feature runs once a chunk, with no placement, at
underground_ores in every Nether biome (`forge/biome_modifier/nether_quartz_veins.json`), a step before vanilla's Nether
ores, and sets the chunk's blocks straight into its sections, crimsite for a vein's rock and the new ore for its quartz,
in netherrack alone (`mcremix:nether_quartz_vein_host`), never basalt, blackstone, nylium, soul sand or soul soil.
`remove_scattered_quartz.json` takes vanilla's scattered quartz out of the Nether: `ore_quartz_nether` and
`ore_quartz_deltas` (Amplified Nether keeps both ids) from every step, as vanilla lays its Nether ores at
underground_decoration. A new `region` hands out the vein blocks of any run of columns; a chunk's are `region` over its
own, block for block and in the same order as before.

**The fringe** (Taran's card). Netherrack touching a vein block face to face is vanilla's nether quartz ore one time in
fifteen (`FRINGE_CHANCE`), by the world's seed and the block's place alone (a hash with a salt Exploration Remix never
used). A vein block counts once laid: in the chunk, where the vein took netherrack; just over its border, where the chunk
beside it holds netherrack there (it lays the vein in its turn) or the vein's rock or ore already, read through the
generation region, so a fringe comes out the same whichever of two chunks is drawn first. The netherrack in a vein's
gaps (three blocks in ten of a ribbon are no vein) is fringe too, so a few of vanilla's ore lie inside a vein as well as
round it. Over the noise alone, with every block netherrack, the fringe holds about three of vanilla's ore for every ten
of the new ore in the veins.

**Tests.** `NetherQuartzTests` (new, six): `crimsiteNetherQuartzOreIsTheNethersQuartzOre` (the block, its host, any
pickaxe, the tags, harder than crimsite, red on maps, one quartz and experience to a flint pickaxe, itself to Silk Touch,
nothing to a hand, two quartz crushed), `theNethersBiomesDrawTheVeinsInPlaceOfScatteredQuartz` (the five Nether biomes
draw the veins once at underground_ores and scatter no quartz in any step, their gold and ancient debris kept a step
later; plains and the deep dark draw none), `veinsKeepOffTheFloorAndRoofAndComeOutTheSameEveryTime` (the rows, a chunk's
blocks its own and the same each time, and `region` over a chunk, across chunks or inside one giving the chunk's blocks
in the same order), `veinsComeOutAsExplorationRemixDrewThem` (the 256 chunks round the world's middle, for 256 rows and
128, give Exploration Remix 0.36.1's counts and the hash of its blocks in order: 150,752 rock, 35,856 quartz and none of
256 rows), `aVeinIsAboutAPercentOfTheRowsAndATenthToAThirdQuartz` (and the fringe one in fifteen), and
`drawingAChunksVeinsCutsNetherrackAloneWithAFringe` (a chunk 20,000 blocks off filled with netherrack shot through with
basalt, blackstone, soul sand and glass, the row of columns round it in the chunks beside it too: every block comes out
exactly as worked out apart, rock and quartz where the noise puts a vein in netherrack, the rest left be, the fringe
exactly where it falls, some of it touching vein over the border alone, nothing over the border changed).
`OreTests`' experience check takes nether quartz with coal, lapis and diamond. The six run in a batch of their own
(`netherQuartzVeins`), which the game runs after the default batch: added to the default batch, they moved
`RuinTests.ruinsAreTheSameAcrossChunks` to a spot on the test grid where the plains library placed in parts lost a fallen
log and the vines over it (six blocks, where the test allows four), the chunk seam gap known since 0.38.0; in their own
batch every test of the default batch keeps its place, and that one its one block of difference.

**Checked** on 2026-12-03. `./gradlew build`: `mcremix-1.20.1-0.91.0.jar`, 10,279,415 bytes, SHA-256
`8bff2a2b…50d79876`, in `builds` with its zip. GameTests: 740 of 740 plain, 748 of 748 with `-Pcompanions` and 740 of
740 with `-Pquests` (174 quests), six new. gen_assets run twice: the first wrote the ore's 4 textures, 5 models, its
blockstate, loot table, recipe, tags, words and the veins' worldgen files, the second changed nothing; `check_zfight`
finds 0 fights. Exploration Remix's noise, run there for the same seed and chunks, gave the numbers the new test holds.
In a dev client joined to a dev server (seed 8675309, the vanilla Nether's 128 rows), 144 chunks of the Nether round
the middle held 47,676 crimsite, 13,144 crimsite nether quartz ore, 4,517 of vanilla's nether quartz ore (the fringe;
the scattered quartz would be thousands more) and no quartz block: 331, 91 and 31 a chunk. Seen in the caverns with
night vision: the veins' crimsite walls, floors and roofs with the ore in them, the fringe of vanilla's ore on the
netherrack beside them, and one spot with each of the three looks, swapped in and reloaded with F3+T. Pictures in
`builds/screenshots/0.91.0`.

**Known gaps** (not to fix unless asked): veins Exploration Remix drew keep vanilla's nether quartz ore in their crimsite
and have no fringe; only new chunks get the new ore and the fringe, and where old ground meets new a vein runs on with
the other ore. There is no switch for the veins: a data pack can take `mcremix:nether_quartz_veins` out with a biome
modifier, and put the scattered quartz back by overriding `remove_scattered_quartz.json`. The fringe falls in the gaps
inside a vein as well as round it.

## 129. Every ingot cast but bronze, a hand crank of stone, darker crucibles, coal seams that fray out, and rotted wood in shipwrecks, mineshafts and strongholds (0.92.0)

Taran wrote on 2026-12-03 at 13:22 UTC: "Can you coordinate these changes and fixes? - Make crucibles a darker brown -
Make thin coal seams so that the veins don't end ubruptly. - Use the rotted wood blocks for shipwrecks, in strongholds,
and in abandoned mineshafts. - Turn all ingot smelting recipes into crucible melting and casting recipes, except for
blister steel and bronze. - Remove mixing recipes for brass and bronze.", and at 13:54: "For the hand crank recipe, can
you have it take stone instead of andesite alloy?" Read as: no fire makes an ingot but the Bronze Mix's (blister steel
is pressed, not fired, into steel), every ore that fired or smelted into one melts in the crucible instead, and the
crucible is heated and tipped early enough that copper and tin are still cast before iron. Built on main at 0.90.0
(ea207440), the shared source, as 0.91.0 (#86, written back at 15:06 UTC); a thread of Taran's Exploration Remix
project merged its own 0.91.0 (section 128, the nether quartz veins, #87) into main at 15:08, so this merged main in
and became 0.92.0, with both.

**Casting** (project memory `crucible-casting-cards.md`).
- Off: vanilla's smelting and blasting of copper and gold ores (deepslate and the Nether's gold ore too) and of raw
  copper and gold into ingots, Create's of raw zinc, and the Furnace's firing of malachite, native copper, copper matte,
  gold quartz, zinc calcine, cassiterite and litharge into ingots (`firing/*_ingot_from_*`), and where Immersive
  Weathering is, its smelting and blasting of its iron blocks, doors and trapdoors, clean or rusted, back into an ingot
  (found by the companions' GameTests). Each melts in the crucible instead, 90 mB a piece, at its metal's heat or the
  heat it fired at, whichever is hotter: malachite, native copper and gold quartz as raw copper and gold, and the matte,
  vanilla's copper ore and the calcine Searing; cassiterite and litharge Hot (tin and lead melt Warm, but their ores
  give them up only Hot). Roasting chalcopyrite, sphalerite and galena stays in the Furnace; the matte's roasting gives
  off all its sulfur dioxide (150 mB), since nothing blows it now. Kept: iron's bloom, the blast furnace's pig iron, the
  Arc Furnace's titanium, blister steel, and vanilla's smelting of iron and gold tools down to nuggets (not ingots).
- **A Furnace heats a crucible standing on it** as hot as its chamber (`CrucibleBlockEntity.heatUnder`, the block's
  `heat` property), fanned or not, so a crucible on a Furnace of Coal Coke is Searing and melts copper with no trip to
  the Nether; on charcoal it is Hot.
- **Mixing gone**: Create's `mixing/brass_ingot` is off and the mod's `mixing/bronze_ingot` removed. Brass is alloyed
  only in the crucible (an ingot each of copper and zinc, Searing), bronze there too or from the Bronze Mix (three copper
  ingots, one tin and a clay ball, fired Hot into four), which stays.
- **The hand crank takes stone** (Taran): `create:crafting/kinetics/hand_crank` is three planks over a `forge:stone`
  (Create's millstone takes the same tag) where Create's takes andesite alloy. So before any iron or zinc: copper over
  Coal Coke and tin over charcoal melt in a crucible on a Furnace, a stone crank tips it, the metal poured on the ground
  sets as rough metal that a flint pickaxe mines back into ingots, and the ingots pack into the Bronze Mix. A card about
  how bronze should come before iron was withdrawn when Taran's ask settled it.
- Tooltips, Ponder text and quests follow. The basin scene and its tests melt a honey block where they mixed brass; the
  bellows scene fires a Bronze Mix where it fired malachite; the heat and crucible scenes name glass, bronze and Coal
  Coke at Hot and a Furnace of Coal Coke at Searing. In the quest book the Hearth's Hot quest is Glass and Roasting, Tin
  and Lead and Copper wait on a new Pouring quest in Molten Metal (a hand crank and a copper ingot, before Sand Molds),
  and Brass is melted together (175 quests, 174 before).

**Darker crucibles.** The fired clay's palette in `gen_assets` goes from terracotta's (0xB0, 0x6A, 0x48) to
(0x7C, 0x50, 0x38), its shadow and light likewise, with the same mottling and soot, for the small and big pots: mean
luma 108 to 81, the darkest pixel 59, nothing near black. Its map colour is terracotta brown. The inside, frame and
unfired crucible are as they were.

**Coal seams that fray out** (`ores/Body`, `Formation.Spec.fray`). A seam that frays (coal's and the Deep Gardens',
`fray(0.5)`) thins to a block at its edge, where before it stopped there two or three thick, and runs on past it a block
thick, out to half as far again as its size, in patches (a noise of its own, four blocks across) that thin out the
further out they are, until the last gives out. Other seams end at their edge as before. The body's reach and the
cells it is looked for in grow to match, so no fray is cut off at a cell's edge.

**Rotted wood in old structures** (`village/StructureRot`, `mixin/StructureStartMixin`). As each chunk of a structure is
placed (`StructureStart.placeInChunk`, which `/place structure` uses too), the wood its pieces set there rots by the
structure tags `mcremix:rots/most` (`#minecraft:shipwreck`, 0.7 of it), `rots/some` (`#minecraft:mineshaft`, 0.45) and
`rots/little` (`minecraft:stronghold`, 0.3), which a pack can add its own structures to; villages rot as ruins, as
before, and nothing else rots. Wood standing in water (waterlogged) is 1.3 times as likely to have rotted, and rot
comes in patches three blocks across, a layer of three high at a time, as a ruin's does. Every roll is seeded by the
world and the block's place, a door's by its lower half's, so a structure rots the same whichever chunk comes first; a
door rots whole whichever half is met first. Rotted blocks keep every property (facing, half, hinge, open, fence arms,
water) and are set without telling their neighbours, as world generation sets blocks, so under `/place` a door's sound
half doesn't fall from its rotted one. A mineshaft's corridors and crossings lay their floor planks a block under
their own boxes where they cross a cave, and a corridor props its floor on log pillars as much as 20 blocks further
down, to the cave's floor: that wood rots too (`StructureRot.below`, 21 blocks under a corridor's box, one under a
crossing's), which the first count of a real mineshaft found missing (0.39 of its wood rotted, not 0.45). The rotted
wood's tooltips say where it is found.

**Tests.** New: `CastingTests` (no fire's recipe makes an ingot but bronze from the Bronze Mix; three Furnaces, on
coke, charcoal and unlit, melt copper and tin, tin only, and nothing in the crucibles on them; the hand crank takes
planks and stone, not andesite alloy), `StructureRotTests` (each structure's share by its tag; every kind rots as it
stood; a door rots whole whichever half the rot reaches; each share rots near enough, more in the wet and never less;
a shipwreck placed far off a chunk at a time, last chunk first, in world generation's regions, rots most of its wood,
each block as its place says; a mineshaft corridor built over a cave 21 deep floors it and props it on four pillars of
20 logs, and that wood rots as its place says, the deepest logs in part, while the planks the pillars stand on stay
sound), `OreTests.coalSeamsThinOutPastTheirEdge`, `KilnBasinTests.brassIsNoLongerMixed`. Changed: the ore and tin and
lead tests expect meltings where they expected firings; the basin tests melt honey; the bellows test fires sand; the
kiln and Furnace tests use recipes still fired; `RuinTests.ruinsAreTheSameAcrossChunks` leaves out plants, vines, moss
carpet and snow, which grow or settle on a ruin after it is placed (the new tests moved its ruins onto ground where a
fallen log's vines differ from chunk to chunk; the ruin's blocks still have to match).

**Checked** on 2026-12-03. As 0.91.0, before the merge: GameTests 745 of 745 plain, 753 of 753 with `-Pcompanions`
and 745 of 745 with `-Pquests` (175 quests), 11 new; its jar (`3f745b0c…2434d8da60`) is out of `builds` again. Merged
with main's 0.91.0 as 0.92.0: `./gradlew build`: `mcremix-1.20.1-0.92.0.jar`, 10,294,418 bytes, SHA-256 `87c54eb1…bf41a7d5f8`, in
`builds` with its zip; GameTests 751 of 751 plain, 759 of 759 with `-Pcompanions` and 751 of
751 with `-Pquests`. gen_assets, gen_quests and gen_rot run again on the merged source change nothing;
`check_zfight` finds 0 fights. On a dev server (seed 20261203), driven over RCON, the wood of generated
structures counted by tag: a shipwreck's 0.80 rotted (475 of 595), a stronghold's 0.30 (86 of 287), a mineshaft's 0.39
(866 of 2,193) and, once the wood under its corridors rotted too, 0.46 (996 of 2,179) on a new world of the same seed.
One review round, the test runs and that count found four bugs, all fixed: a door's sound half fell from its rotted one
under `/place`, the crucible's tooltip said every ingot is cast, Immersive Weathering smelted its iron back into ingots,
and the wood under a mineshaft's corridors never rotted. The crucible's texture before and after is in
`builds/screenshots/0.92.0`.

**Known gaps** (not to fix unless asked): the darker crucibles and the rotted structures were not looked at in a dev
client, and a frayed coal seam was measured in a GameTest, not seen in a generated world. Structures from other mods
rot only if a pack adds them to the `rots` tags. Wood a structure's piece sets outside its own box rots only where
`StructureRot.below` knows of it (a mineshaft's corridors and crossings); none other was found. Read as outside the ask,
and kept: iron's ores fire into a bloom that is pressed into an ingot, the blast furnace taps pig iron and the Arc
Furnace makes titanium, none of them firing an ore straight into an ingot.

## 130. Armalcolite, malachite and magnetite drawn as the minerals they are (0.93.0)

Taran wrote on 2026-12-03 at 15:56 UTC: "Can you make new textures for armalcolite, malachite, and magnetite that have
good shading and are recognizable as what they are?" (magnetite and malachite were among the textures marked in the
texture picker on 2026-11-30). These three items were still gen_ores' generated lumps: magnetite one octahedron in
four flat tones, malachite a green lump ringed with dark specks, armalcolite a brown lump flecked with tan. Read as the
items only: the ore blocks keep their looks. Built on main at 0.92.0 (7ec35af5), the shared source.

Each is now drawn pixel by pixel in `tools/gen_ore_items.py` (`ART`) and shaded there (`SHADE`) as 0.65.0's ore items
are, its outline a darkened tone of the colours beside it, never near-black.
- **Magnetite**: two octahedra grown together, iron black with a blue-steel sheen, as on its ore. Each one's lit face
  (upper left) is shaded in three tones, its other three faces one tone apiece, with a glint at each top.
- **Malachite**: a piece broken off a bubbly (botryoidal) crust. Bubbles round its top and left, and inside, the bands
  follow them inward (a dark rind, then light, mid and dark again) to an eye, cut off on the lower right where it broke.
  It is lit as a dome from the top left, each band in three tones, with a glint on the lit side.
- **Armalcolite**: a chip of the moon's smooth basalt with laths of armalcolite in it, as its ore has them: each lath a
  bronze lit edge over a dark body, tan at the end that catches the light, the longest standing out of the chip's top.
  Drafts that drew the laths standing free, as crystals, read as sticks, bones or pencils at sixteen pixels.

Contrast (luma of the inner pixels; vanilla's flint 0.53 and 0.47, emerald 0.53 and 0.29, raw iron 0.48 and 0.33):

| Item | Mean | Darkest over mean | SD over mean | Darkest pixel |
| --- | --- | --- | --- | --- |
| Magnetite | 75 (was 71) | 0.43 (0.23) | 0.51 (0.70) | 22 (16) |
| Malachite | 136 (98) | 0.40 (0.51) | 0.36 (0.63) | 43 (22) |
| Armalcolite | 106 (82) | 0.45 (0.54) | 0.37 (0.37) | 29 (20) |

`gen_ores.item_texture` loses its drawing of the three and the `armalcolite_lump` palette. Native copper, zinc calcine
and litharge, not asked about, keep their generated looks.

**Checked** on 2026-12-03: `./gradlew build`: `mcremix-1.20.1-0.93.0.jar`, 10,294,928 bytes, SHA-256 `327371cd…a8e5c10a3a`, in
`builds` with its zip; GameTests 751 of 751 plain, 759 of 759 with `-Pcompanions` and 751 of 751 with `-Pquests`
(175 quests). The first plain run failed `partFrictionFollowsMaterialAndWeathering` once (its exposed copper shaft
weathered as it turned, a known flake), and passed on the rerun. `gen_assets` changes the three item PNGs and nothing
else. In a dev client joined to a dev server: the three in item frames over their ores, in the hotbar beside
ilmenite, galena, cassiterite, coal and emerald, and held in hand. Pictures, with the items before and after, in
`builds/screenshots/0.93.0`.

**Known gaps** (not to fix unless asked): native copper, zinc calcine and litharge are still generated lumps.

## 131. The quest book rearranged and trimmed, with real-world notes (0.94.0)

Taran wrote on 2026-12-03 at 16:19 UTC: "Can you improve the quests in the quest book? I've written down what I've
found so far but also please do some rearanging on your own." Their list: take out the ruins quests; put decor, dyes
and off-roaders in one chapter; put turning and heat and cooling in one chapter; move the molten metal quests to other
chapters; give brief descriptions of mechanics, since the in-depth explanations are in Ponder; lay the turning chapter
out as unrelated tips and take out "Clockwork Brass" and "Bread from the Mill"; and in some quests mention the real-world
inspirations and throw in some fun facts. Built on main at 0.93.0 (98c29344), the shared source. Only
`tools/gen_quests.py` and the book it writes change, with one comment in `QuestBookTests`.

The book goes from 19 chapters and 175 quests to 14 chapters and 168, with no side roads (`chapter_groups.snbt` is
written empty when no chapter is one; FTB Quests counts its default group, so it reports one group):
- **Gone**: the Ruins chapter (A Ruined Village, Bringing People Back, A Cold Furnace; the Hearth's campfire quest
  already says vanilla's furnaces are cold), Clockwork Brass, Bread from the Mill, and Heat and Cooling's Sinks and Fans
  and Cold Water, folded into Friction Heat and The Water Cooler. `structure()` went with the ruins quest, its only user.
- **Turning, Heat and Cooling**, the old Turning and Heat and Cooling in one: 18 tips in three rows (supports and the
  materials; goggles, machines, bits and weathering; heat and cooling), none waiting on another, each opened by the
  quest elsewhere that makes it worth knowing. Andesite Alloy and the Bellows wait on Searing (alloy needs iron or zinc
  nuggets), Copper Parts and Weathering on Pouring, Iron Parts, Goggles, Machines in Every Metal and the pipes on the
  Mechanical Press, 512 RPM on Steel Casing, and the cooling tips on Aluminium Casing (Coolant on PVC). Iron Parts and
  Bits and Blades came from Bloom Iron, 512 RPM from Steel, the pipes from Molten Metal; Brass went to the Hearth.
- **Molten Metal**, split up: the Crucible and Pouring to the Hearth, after Hot, so Tin and Lead, Bronze and Brass
  follow the pour; Sand Molds and the Big Crucible to Bloom Iron, after the press; Every Pipe Has a Ceiling to the tips.
- **Sulfur and Dyes**, split up: Sulfur to Crude Oil (it comes out of sour gas), Sulfuric Acid and Gunpowder to Liquid
  Air beside nitric acid and platinum, the Lead-Acid and Sodium-Sulfur Batteries to Electricity, and the dyes to
  **Decor, Dyes and Off-Roading**: decor along the top, the earth colours and the coal tar dyes on the left, and
  Off-Road's eight quests, from the Tree Tap to the car, on the right. It comes last, as Decor did.
- **Text**: each quest says what to make and why in a line or two, and leaves the detail to Ponder, with a grey
  `@Ponder:` pointer where a scene has it. Some 60 quests gain a line on the real thing behind them, each fact checked:
  Ötzi's flint dagger, the Vikings' bog iron, Darby's coke (1709), zinc boiling before copper melts, Huntsman's crucible
  steel, why pig iron is called that, Cowper's stoves, Bessemer, Lister's carbolic acid, Baekeland, Faraday naming the
  anode, Planté's battery, Les Baux, Hall and Héroult (born and died in the same years), ICI's polyethylene, the Hunter
  process, the SR-71's Soviet titanium, Czochralski's pen, Drake's well, Diesel's engine on peanut oil, the Aurelia's
  V6, the Claus process, Linde, Haber–Bosch, Ostwald, lazy argon, liquid oxygen on a magnet, Apollo's 382 kg, Perkin's
  mauve, Wickham's seeds, Buna and Goodyear among them.
- **Gates**: the Bellows and Andesite Alloy waited on Hot, which makes neither. A quest that waited on one that moved
  or went waits on the step that matters now: the Pressurizer on Steel Casing, Salt on Salt Water and Searing (not
  Brass), Ochre and Sienna on Andesite Alloy (a Millstone grinds it). Bakelite is "the first synthetic plastic".
- **Layouts** tidied where a dependency line squeezed between two quests or ran over an empty row: the Steel Furnace
  loses its empty row, Crude Oil's quests fan round Six Cuts, the moon's after-landing quests fan out at half steps,
  the car's four parts fan into it, and Electric Heat sits over Coils. `gen_quests.py` warns of no crossings.

Quest ids are hashed from chapter and key, so a moved quest gets a new id and its progress in an old world is lost;
every world so far is a test world (Taran, 2026-11-28).

**Checked** on 2026-12-03: `./gradlew build`: `mcremix-1.20.1-0.94.0.jar`, 10,290,164 bytes, SHA-256
`34046124…483f74bd63`, in `builds` with its zip; GameTests 751 of 751 plain and 751 of 751 with `-Pquests`, where
FTB Quests loaded "1 chapter groups, 14 chapters, 168 quests" (book 184df9df43044f3b; a first `-Pquests` run, before
two lines were reworded, passed too). `gen_quests.py` warns of nothing, and each chapter's layout was drawn and looked
over. Each real-world line was checked against a source, and four were tightened on checking: the Statue of
Liberty's green took two or three decades, Lister used carbolic acid from 1865, Bronze Age tin travelled thousands of
kilometres, and Perkin made mauve from aniline, not with bleach.

**Known gaps** (not to fix unless asked): the book wasn't opened in a dev client, so its look in FTB Quests' own screen
was judged from the layout and FTB Quests' load count only.

## 132. Esoterra: Depths' spine read under its new id (0.94.1)

Taran wrote on 2026-12-03, in the Exploration Remix project: "Can you also rename this mod to Esoterra: Depths?", and
"I don't have any existing worlds that aren't test worlds so don't worry about existing worlds loading." Exploration
Remix became Esoterra: Depths in its 0.36.6 (pull request #159 there), and its mod id changed from `explorationremix`
to `esoterra_depths`. This mod reads one thing of that mod's, the Chimney Spider Spine an argon tube takes its colour
from (0.69.3), so it reads it under the new id. Built on main at 0.94.0 (5fa82d4).

- `TubeColour.SPINE` is `esoterra_depths:chimney_lurker_fang` and `TubeColour.TAG` is `esoterra_depths:neon`. A spine
  from an Exploration Remix jar does nothing to a tube, as a spine with no colour never did.
- The argon tube's tooltip (`tools/gen_decor.py` and the lang line it writes) says "A Chimney Spider Spine from
  Esoterra: Depths". The README's "Plays alongside" row and its argon tube paragraph, and the javadocs of
  `TubeColour`, `ArgonTubeBlock` and `DecorTests`, name Esoterra: Depths.

Taran has also named this mod Esoterra: Core, with the mod id `esoterra_core` ("I also changed the mod id to
esoterra_core so can you replace every reference to it?"), and Esoterra: Depths 0.36.6 already looks for its ores,
crude oil and argon tubes under `esoterra_core`. This build is still Minecraft Remix, `mcremix`: the two connect once
this mod carries the new id.

**Checked** on 2026-12-03: `./gradlew build`: `mcremix-1.20.1-0.94.1.jar`, 10,290,177 bytes, SHA-256
`0a8f560a…d18835cb0f`, in project files `progression-remix-builds` with its zip; GameTests 751 of 751 plain,
among them `aSpineColoursAnArgonTubesWholeLine` with the new id and tag. The jar's `TubeColour` holds
`esoterra_depths:chimney_lurker_fang` and `esoterra_depths:neon`, and its lang file the new tooltip.

**Known gaps** (not to fix unless asked): `-Pquests` and `-Pcompanions` weren't run (nothing here touches them), and a
spine from a real Esoterra: Depths jar wasn't tried on a tube in game.

## 133. Esoterra: Core: the new name, the mod id esoterra_core and a README to publish (0.95.0)

Taran wrote on 2026-12-03 at 22:06 UTC: "Can you rename this mod to Esoterra: Core and get the readme ready to publish
this mod?" On the cards that followed, Taran chose to change the mod id too, to `esoterra_core` (the Java packages
stay), and to rename the GitHub repo to Esoterra-Core themselves once this merges. Built on main at 0.94.0 (5fa82d4c),
the shared source, with 0.94.1 merged in (#90, section 132: Esoterra: Depths' spine read under its new id, merged at
22:24 UTC by a thread of Taran's Esoterra: Depths project, without the share).

**The name.** `mod_name` is Esoterra: Core, so the mods list, JEI and Jade show it; so do the creative tab, the quest
book's title (its first quest is Welcome to Esoterra), the quest book's log lines and marker, and the dye colours'
start-up error. The jar is `esoterra-core-<minecraft>-<version>.jar` (`archives_name` in `gradle.properties`) and the
Gradle project `esoterra-core`. `mods.toml` gains a `displayURL` and an `issueTrackerURL` on
github.com/tmeek-tech/Esoterra-Core, its licence is MIT (Taran's `LICENSE.txt`; it said All Rights Reserved), and its
description is new.

**The id.** `mod_id` is `esoterra_core`. `assets/mcremix`, `data/mcremix` (main and GameTest), `mcremix_questbook` and
`mcremix.mixins.json` moved to `esoterra_core` names, and every lowercase `mcremix` token in the code, data and tools
became `esoterra_core` (ids, tags, lang keys, mixin `@Unique` prefixes, system properties, the refmap), except in
`com.mcremix` and `com/mcremix`. Kept as `mcremix`, each with a comment: the Java packages and class names (`McRemix`),
`mod_group`; the moon's terrain salt (`MoonChunkGenerator.SEED`), so the moon looks as it did; the GameTest world's
`level-seed`, so the tests stand on the same ground; the quest ids' salt in `gen_quests.make_id`, so quest progress
keeps its ids; and `QuestBook.OLD_MARKER`. Three generators (`gen_ores`, `gen_rot`, `gen_wood`) and `gen_assets`'
Ponder text reader build the Java package's path from separate strings (`'com', 'mcremix'`): those stay too. The
nether quartz veins' noises are hashed from `explorationremix:` names and never had the id in them.

**The quest book.** A book installed by an earlier version keeps its marker under the old name, `mcremix_book.txt`:
the installer renames it to `esoterra_core_book.txt` first, so an unchanged book still updates (a new case in
`QuestBookTests`). Without that, FTB Quests would keep a book naming items that no longer exist.

**What this does to worlds.** Every block, item, fluid, entity and recipe id changed, so a world from before loses the
mod's blocks and items, and its settings move to `serverconfig/esoterra_core-server.toml` (an old
`mcremix-server.toml` is ignored). Every world so far is a test world (Taran, 2026-11-28).

**Esoterra: Depths**, Taran's other mod (Exploration Remix, `explorationremix`, until its 0.36.6), looks up this
mod's deep ores, kimberlite diamonds and crude oil by id, and its 0.36.6 already looks for `esoterra_core`, so it
needs nothing more. Its nether quartz vein noises here keep their `explorationremix:` names, so the veins stay put.

**The README** is written for GitHub, CurseForge and Modrinth: what the mod is, its features, requirements, installing,
settings, compatibility, building, licence and credits, with links that work outside GitHub (on the repo's new name).
The full feature guide that was the README moved to `docs/FEATURES.md`, and building, the generators and the code's
layout to `docs/DEVELOPING.md`. A new feature goes in `docs/FEATURES.md`, and in the README's list if it is a headline.
`DESIGN.md` takes the new name and ids; the build notes and test reports before this keep the old ones as history.

**Checked** on 2026-12-03: `./gradlew build`: `esoterra-core-1.20.1-0.95.0.jar`, 10,482,312 bytes (192 KB more than
0.94.0, from the longer paths and ids), SHA-256 `3a2ec6e5…57fdf72d`, in `builds` with its zip; its `mods.toml` says
`esoterra_core`, Esoterra: Core, 0.95.0 and MIT, and no entry or string in it names `mcremix` but the package, the
old marker and the moon's salt. GameTests 751 of 751 plain, 759 of 759 with `-Pcompanions` and 751 of 751 with
`-Pquests` (FTB Quests loaded 14 chapters and 168 quests) before 0.94.1 was merged in, and 751 of 751 plain after.
`tools/gen_assets.py` writes exactly main's files with the id moved, but for the creative tab's title and the 67
Ponder schematics, each equal to main's once parsed with the id changed; `tools/gen_quests.py` changes only the two
titles, the index's header and the book's version (7bfc09ee439fa06c), with every quest id as it was. A dev client
reached the title screen with the block atlas built and no missing model, texture or blockstate in its log.

**Known gaps** (not to fix unless asked): no world was joined in the client, and the jar was not run on a real Forge
server. The README's links to the repo work once Taran renames it to Esoterra-Core.

## 134. The quest book's real-world notes woven in, and obvious steps left out (0.96.0)

Taran wrote on 2026-12-03 at 23:42 UTC: "Can you make all the fun facts in the quest book relevant and not thrown in
awkwardly. Also take out instructions for things that are obvious." Built on main at 0.95.0 (8b399950), the shared
source. Only `tools/gen_quests.py` and the book it writes change, with a line each in `docs/DESIGN.md` and
`docs/FEATURES.md`.

- **Woven in**: each real-world note now sits in the sentence about what it explains (a name, how a thing is made, or
  why the game works that way) instead of trailing as a line of its own: bloomeries in the bloom, Darby's coke beside
  the heat iron needs, zinc boiling before copper melts beside pouring brass, the Statue of Liberty beside how fast
  copper weathers, the cementation furnaces' week beside the slowest firing, pig iron's piglets beside the runner and
  Sand Molds, Cowper's stoves, Bessemer's converter needing no fire, the cow receiver's udder, the Hunter, Bayer, Claus
  and Haber–Bosch processes, Ostwald's platinum, vanadium taking over from platinum, the Saturn V's kerosene and
  oxygen, Buna, vulcanising, the diazo salts on ice, blue jeans' indigo and malachite green's missing malachite.
- **Made to fit** where the old line didn't: Ötzi carried an antler tool to resharpen his flint (flint is brittle);
  fanned charcoal melts copper, as a 3,500-year-old Egyptian tomb painting of smiths treading bellows to heat a
  crucible shows; glycol coolant is what's in a car's radiator; Bakelite unlocks Power Grid, and most of Baekeland's
  early batches went into electrical insulators; the lead-acid battery is the one that still starts cars; sodium-sulfur
  batteries like the real ones backing up power grids; the aluminium electrolyser eats anodes as real smelters do; the
  arc melts titanium sponge as real titanium works do; the diesel catches with no spark, squeezing its air hot enough
  to light the fuel; argon ("lazy") keeps the air off the arc's melt; Linde's cold gas went round again as the
  liquefier's does; paraffin's "little affinity" is why wax seals; aniline, first distilled out of indigo, now makes
  it; Apollo's 382 kg of moon rock is 38 items of cargo at the rocket's 10 kg an item; and the solar wind is where the
  regolith's helium-3 came from.
- **Cut**, as explaining nothing in their quest: lead's symbol, Les Baux, Hall and Héroult's shared birth and death
  years, Faraday naming the electrodes (William Whewell coined both words for him), Lister's antiseptic, the SR-71's
  Soviet titanium, Czochralski's pen, Drake's shallow well, a diesel on peanut oil, the Aurelia's V6, liquid oxygen on a
  magnet, the magnesium that replaced the Hunter process, maroon's chestnut, verdigris's Greece, sienna's city,
  Planté's date and Wickham's seeds.
- **Obvious steps** gone: clicking a task, digging for ore or bauxite, loading the arc by hand, placing four tiles,
  sitting in the rocket, a car taking four wheels (the task asks for four), and setting the chassis down and climbing
  in (the car's quest now lists its parts once).

65 of 168 quests are reworded, from 8,236 words to 8,086. Keys, titles, subtitles, tasks, icons, places and
dependencies are untouched (compared quest by quest), so every quest id is as it was. `gen_quests.py`'s docstring
gains the rule. Each new tie was checked against a source: Ötzi's retoucher (Wierer et al., PLOS ONE 2018), the
Rekhmire tomb's foot bellows and crucible, the Bessemer blow needing no fuel, Hall–Héroult cells kept molten by their
current while their carbon anodes burn, titanium sponge melted in vacuum arc furnaces under vacuum or argon,
Baekeland's shellac hunt and insulators, the Linde cycle's returned cold gas and diesel compression ignition. Each game
claim was checked against the code: a bellows lifts a Furnace's Hot fire to Searing and a crucible on it takes that
heat, the electrolyser's anode wears by the energy through it, argon is a shield gas over the arc's melt, and cargo
weighs 10 kg an item.

**Checked** on 2026-12-04: `./gradlew build`: `esoterra-core-1.20.1-0.96.0.jar`, 10,481,738 bytes, SHA-256
`9ab6ce64…4e06a0f363`, in `builds` with its zip, carrying book 1d1ef4cdd0a53f31; GameTests 751 of 751 plain and 751
of 751 with `-Pquests`, where FTB Quests loaded 14 chapters and 168 quests. `gen_quests.py` warns of nothing.

**Known gaps** (not to fix unless asked): the book wasn't opened in FTB Quests' own screen in a dev client, so its
look there is judged from the text and FTB Quests' load count.

## 135. Tin lodes of their own through Esoterra: Depths' Upper Caves (0.97.0)

Taran asked on 2026-12-04 at 00:07 UTC: "Can you make cassiterite generate in the Upper Caves with Depths installed?"
The Upper Caves are Esoterra: Depths' name for the pack's own caves, from the ground down to the old floor at y -64,
over its first band and the Blue Reaches. Built on 0.96.0 (5a53bc7b, #92's head, the shared source), which merged into
main as 95604522 while this was built. Esoterra: Depths needs no change: it makes no tin, and nothing of it touches
this mod's cassiterite.

**Where tin was** (section 64, 0.45.0). Three formations of cassiterite: the tin lodes (`TIN_LODES`), steep veins
centred y -48 to 48, a lode in one 208-block cell in four, about two in three under the `ore_bodies/tin` biomes
(hills, mountains, taiga and birch forest); the Blue Reaches' lodes (`TIN_LODES_DEEP`), y -264 to -96, three slices to
a 160-block cell, each holding a longer, thicker lode seven times in ten; and stream tin in river sand and gravel. So
the Upper Caves had tin, but little: about 6 lodes a square kilometre outside the tin biomes and 15 under them, where
the Blue Reaches have 82 bigger ones.

**What changed** (`ores/Formation.java`, `ores/OreBodies.java`).
- A new formation at the end of the list (a formation's place seeds its bodies, so none of the others move),
  `TIN_LODES_UPPER`: steep lodes the tin lodes' size (half sizes 14 to 26 blocks along, 12 to 22 down the dip, 0.8 to
  1.6 across), centred y -48 to 40, in half the 144-block cells and three in four under the tin biomes, stopping a
  block under the ground (no hints). With the tin lodes that is about 3.4 times the lodes there were under the tin
  biomes (51 a square kilometre) and 5.2 times elsewhere (30); the Blue Reaches stay richer.
- It is drawn only in a world whose bottom is below the old floor, as Depths' is (y -784): a new
  `Spec.onlyWhereBottomBelow(y)`, the other side of 0.71.1's `onlyWhereBottomAbove`, checked in `OreBodies.drawnIn`,
  with `Formation.UpperCaves.FLOOR` (-64). A world without the deep layers keeps only the tin lodes up there, as before.
- Kept: the tin lodes, the Blue Reaches' lodes and stream tin (Claude's reading: the ask adds tin to the Upper Caves
  rather than moving it there).

**What says so.** Cassiterite's tooltip ("in steep lodes through the _Upper Caves_, most round _granite_", in
`tools/gen_ores.py` and the lang file, checked equal), DESIGN.md (the tin bullet and a section of its own),
FEATURES.md and the README's Depths line.

**Tests.** New `OreTests.upperCavesHoldTinLodesWithDepths`: the old floor is -64; the new lodes are left out of the
flat test world (bottom -64) and drawn in one from -784 to 319, where the tin lodes, stream tin and the Blue Reaches'
lodes are still drawn; they are cassiterite, set by height, centred over the old floor under every biome and stopping a
block under the ground, and no bigger than the tin lodes (smaller than the Blue Reaches'); counted by plan over a square
4,320 blocks across, under the tin biomes and elsewhere, the Upper Caves have well over twice the lodes they had and
the Blue Reaches still more; and four of the lodes hold cassiterite over the old floor, none in the ground's top block.
The formation also runs through every check that covers all formations (bodies inside their plans, bodies that stop
under the ground).

**Counted on a dev server.** `./gradlew runServer -Pcompanions -PexplorationRemix=<jar>`, with Esoterra: Depths 0.37.4
(its main, c23b8233, as a dev jar zipped from its build as in section 56) and RCON on, a new world on seed 20261204 ("Deep
world installed: overworld now spans y -784 to 319"), then the same seed again with the new formation switched off.
Three areas, 912 chunks in all: the 20 by 20 chunks round spawn (x -176 to 143, z -144 to 175) and two of 16 by 16
(x 384 to 639, z 384 to 639; x -640 to -385, z 480 to 735). Every ore was counted by `fill <a chunk, 128 rows at
most> minecraft:glass replace #forge:ores/tin` (and `ores/lead`), the reply giving how many it filled:

| Rows | Cassiterite before | Cassiterite after | Galena, after |
| --- | --- | --- | --- |
| Upper Caves, y -64 and up | 1,148 (1,141, 7, 0) | 6,125 (3,642, 7, 2,476) | 6,474 |
| First band, y -80 to -65 | 5 | 5 | 0 |
| Blue Reaches, y -272 to -81 | 60,829 | 60,817 | 0 |

So the Upper Caves hold about five times the cassiterite they did here, about as much as galena, and the Blue Reaches
still ten times that. Nothing lay above y 63. The second area held 7 blocks either time, no lode reaching it (a lode lies in about
half the cells). The few blocks that differ in the Blue Reaches, and galena's few, differ between any two runs of the same seed
(features written across a chunk's edge come out in whichever order the chunks generate), not by this change.

**Checked** on 2026-12-04: `./gradlew build`: `esoterra-core-1.20.1-0.97.0.jar`, 10,482,385 bytes, SHA-256
`2b9a41da…3d519e03`, in `builds` with its zip; its `mods.toml` says 0.97.0, and its `Formation` draws the new lodes
only below y -64. GameTests on the final tree: 752 of 752 plain, 760 of 760 with `-Pcompanions` and 752 of 752 with
`-Pquests` (FTB Quests loaded 14 chapters and 168 quests). One review round of the change found nothing to fix.

**Known gaps** (not to fix unless asked): Depths' limestone, veridium, ochrum and terracotta blobs near the ground
(about a tenth of the rock above y 8) hold no cassiterite, so a lode crossing one leaves it bare; chunks generated
before 0.97.0 keep what they had; the lodes were counted, not seen in a client.

## 136. The quest book regrouped, with true dependencies, no JEI and no names players won't know (0.98.0)

Taran wrote on 2026-12-04, in this order (UTC): at 00:39, "I don't care about Otzi the Iceman. I don't know who that
is."; at 00:44, in the project chat, "Can you organize the quest book? Put everything in categories that make sense
and make sure dependent quests are true dependencies. If it's not obvious from JEI then give a brief explanation of
why the previous quest allows the current one."; at 00:51, "Knowing the history of when these processes were used is
interesting though. Especially if it's particularly unexpected."; and at 01:29, "Don't mention JEI in any of the
quests. Assume the player already knows how to use JEI." One release does all four. Built on main at 0.97.0 (185cfcd5,
whose tree is c0a807b6's), the shared source. Only `tools/gen_quests.py` and the book it writes change, with lines in
`docs/DESIGN.md`, `docs/FEATURES.md` and the README (the quest count).

**Chapters**: 16, from 14, and 169 quests, from 168. Each now holds what its name says:
- Two new chapters. **Electrolysis**: The Electrolyser, Salt Water and Chlorine (from Electricity), Salt and Molten
  Sodium (from Titanium). **Acids**: Hydrochloric Acid (from the Steel Furnace; its key `acid` is now `hydrochloric`),
  Sulfur (from Crude Oil), Platinum, Nitric Acid, Sulfuric Acid and Gunpowder (from Liquid Air).
- **Electricity** keeps Power Grid's circuits and gains what runs on them: Vacuum Sealing (from the Steel Furnace, as
  it makes Power Grid's bulbs and tubes) and Crude Silicon, Polysilicon and Silicon Wafers (from Titanium). Its
  subtitle is "Create: Power Grid, from wire to chips", its icon a copper coil, and A Generator its milestone now the
  Electrolyser has left.
- **The Hearth** gains Copper (a copper ingot, after Pouring and Searing; Pouring asks for the hand crank alone) and
  the casting from Bloom Iron: Sand Molds and The Big Crucible. **Aluminium** gains Aluminium Casing (from the Steel
  Furnace).
- Order: the Hearth, Turning, Heat and Cooling, Bloom Iron, Steel, Tar, Spirit and Glass, Electricity, Electrolysis,
  Aluminium, the Steel Furnace, the Steel Column, Crude Oil, Liquid Air, Acids, Titanium, the Moon, and Decor, Dyes
  and Off-Roading.
- The 18 quests that changed chapter have new ids (an id hashes chapter and key), so their progress starts over. Every
  world is a test world.

**True dependencies.** Every dependency was checked against the recipes (this mod's, Create's and Power Grid's), the
multiblock blueprints and the heat code. Each now gives its quest an ingredient, the machine that makes it, the heat
it takes or the thing that makes it work; 53 of the 168 quests changed, and Turning, Heat and Cooling still has no
quest waiting on another of its own.
- **False ones gone**: Create: Power Grid waited on Bakelite and steel, though its Coil Winder and wire take copper
  and andesite alloy (now those); Bauxite on the Electrolyser (now Flint Tools: it's dug); Oil Pockets on the Steel
  Condenser (now Iron, for the bucket); Platinum on Bauxite (now the press: an Encased Fan washes red sand); Sulfur on
  crude oil (now Flint Tools: native sulfur is dug); Black Sand on the water cooler (now Brass: crushing wheels are
  built on Mechanical Crafters); the Arc Furnace on the water cooler (now the Electrolyser, whose Carbon Electrodes it
  hangs, beside the transformer); Rock-solid on Coolant (now Polyethylene, for the bushing); Coolant on PVC (now
  Polyethylene and Chlorine, for ethylene dichloride); the Steel Furnace on Coal Tar (it's steel casing on a Furnace;
  Flow Is Heat waits on the tar now); Column Sections on the still; the Stone Anvil on the bloom (it's smooth stone,
  fired Hot); Flasks on Splitting Wood Spirit (now the still); Forest Green on the diazo salts (now nitric and
  sulfuric acid); Staging on the launch (now the Rocket Engine); Liquid Hydrogen on Staging (now Liquid Nitrogen and
  Chlorine, for the hydrogen); 512 RPM on Steel Casing (now Steel); the Launch Pad on Steel (now Steel Casing, which
  it's built of); the water cooler and radiators on Aluminium Casing (now the Heat Sink and aluminium sheet); copper
  parts, Machines in Every Metal, Weathering and pipes on Pouring or the press (now Copper); Synthetic Rubber on
  Polyethylene (now the Pressurizer, sodium, ethanol and alumina).
- **Missing ones added**: the diesel engine's steel; the gasoline engine's aluminium sheet; the fuel tanks' and the
  nose's titanium, and the nose's vacuum-sealed tube; the liquefier's aluminium valve; the generator's Bakelite and
  steel; Coils' press (cardboard); ethanol's andesite alloy (the basin); copper for formaldehyde's mesh, teal and the
  tree tap; brass for the wheels and chassis (Mechanical Crafters); polysilicon's hydrochloric acid; the blast
  furnace's crucible; Bronze's and Brass's copper; the rutile magnet's generator.
- **A word on why** where the recipes don't show it: Andesite Alloy (its iron or zinc needs a Searing fire first),
  Searing (a basin on a Searing Furnace counts as heated, as on a fed Blaze Burner, which salt, caustic soda and
  Bakelite need), Caustic Soda (fans do the washing and mixers the mixing, both built with iron sheet off the press),
  A Vat (copper casing on a mixer makes the copper mixer), The Blast Furnace (its hearth is a crucible ringed in steel
  casing), Coolant (where ethylene dichloride comes from), Blazing, Ammonia and Liquid Hydrogen (the hydrogen comes
  off salt water split in a vat), The Liquefier (water leaves the air too warm, so coolant), Black Sand (crushing
  wheels, built on Mechanical Crafters), Rutile (the electromagnet needs a generator behind it), Platinum (an Encased
  Fan does the washing), The Arc Furnace (a transformer core on its gantry), Bakelite (the generator, the Electrolyser
  and the Spark Plug take it, not Power Grid as a whole) and Hydrochloric Acid (chlorine stirred into vinegar or light
  oil gives off hydrogen chloride, long before ethylene dichloride does). The Welcome quest says a quest opens once
  the ones it needs are done.
- **Layouts**: Tar, Spirit and Glass is laid out round the still (coal tar above it, wood spirit below, their cuts to
  the right); Electricity, Electrolysis, Acids, Bloom Iron and the Moon are new or tidied. `gen_quests.py` warns of no
  crossing lines.

**Names and history** (Taran, 00:39 and 00:51). Ötzi is cut: flint is just brittle now. Names players won't know went
and their dates stayed, with the surprising part kept where there was one: iron first smelted with coke in 1709;
crucible steel first made in Europe in the 1740s, by a clockmaker after better springs; the stoves beside blast
furnaces since 1860 (Cowper's was patented in 1857 but first built in 1859 or 1860, so the date moved); Bakelite first
made in 1907; alumina still made by a process worked out in the 1880s for cotton dyers; aluminium about as dear as
silver until 1886, when two chemists an ocean apart each found the process, and one of them built the first successful
arc furnace for steel in 1900; polyethylene stumbled on in 1933; the first pure titanium, in 1910; refineries' sulfur
by a process from 1883; air first liquefied nonstop in 1895; ammonia made this way since 1913, its fertiliser feeding
about half the world; nitric acid by a route patented in 1902; the rocket equation first worked out in 1810, nearly a
century before anyone flew a plane (Tsiolkovsky's 1903 paper came later, so the date moved); mauve in 1856, found by
an 18-year-old trying to make a malaria drug; and the first battery, copper and zinc in brine, in 1800. Kept, as names
everyone knows or that are on the thing: Bessemer ("Henry" dropped), Goodyear, Apollo and the Saturn V.

**No JEI** (Taran, 01:29). All 24 mentions are out: the Welcome quest's JEI line, the grey pointers (five dropped, 17
cut to their Ponder half) and Aniline's "JEI has each step". The hot tube's quest now says what its pointer said: it
handles the Steel Furnace's catalyst jobs up to Hot. `gen_quests.py`'s docstring gains the rules.

**Sources** for the new claims: William Moore's rocket equation of 1810, published in full in 1813 (his treatise;
Wikipedia), and Tsiolkovsky's paper of May 1903, months before the Wrights flew; the Hunter process's 99.9% titanium
of 1910, the first pure titanium; Cowper's patent of 19 May 1857 and his first stove (1859, Science Museum Group;
1860, Britannica); Hall and Héroult's process found independently in 1886, aluminium priced near silver before it
(Physics Today, ACS, Science History Institute); Héroult's furnace at La Praz in 1900, the first commercially
successful arc furnace for steel; Linde's continuous liquefaction of 1895; the Bayer process, patented 1887 and 1888
to supply alumina to the textile industry as a mordant, still making nearly all alumina; Volta's pile of 1800, zinc
and copper discs between brine-soaked cloth.

**Checked** on 2026-12-04: `./gradlew build`: `esoterra-core-1.20.1-0.98.0.jar`, 10,483,870 bytes, SHA-256
`f64ec353…4a32093d`, in `builds` with its zip, carrying book 5d2473ba5796fa36 in 16 chapter files; GameTests 752 of
752 plain and 752 of 752 with `-Pquests`, where FTB Quests loaded 16 chapters and 169 quests. `gen_quests.py` warns of
nothing, and run again it writes the same book.

**Known gaps** (not to fix unless asked): the book wasn't opened in FTB Quests' own screen in a dev client, so its
layout there is judged from the positions and the crossing check; quests that changed chapter start over (test worlds
only).

## 137. Crude oil black, not brown (0.99.0)

Taran wrote on 2026-12-04 at 00:46 UTC: "Can you make crude oil more black and less brown?" Read as: crude oil's still
and flowing textures, and its fog, turned from a warm brown to black, keeping 0.90.0's even ripples so that its pools
still tile without lines; no other fluid changes, heavy oil and fuel oil included. Built on main at 0.98.0 (a7379d54),
the shared source.

**Before.** 0.90.0 drew crude oil on a brown body, #2C2318, with lights of a warm grey, #90887A: #2D251A on average, a
dark brown of saturation 0.43, its red 19 levels over its blue. Its fog, the colour you see with your head in it, was
#241C12.

**Now.** Crude oil's `LOOKS` entry has a body of #1E1D1C, a black a hair warm of neutral, and lights of #8C8C90, a cool
grey, so that its ripples catch the sky as a black oil's do: #1F1E1D on average, saturation 0.06, mean luma 31 where it
was 38. On a body this dark the same lights would stand out more than before (sd 0.19 of the mean, its worst row 11%
off its frame's mean, close to the test's 12%), so `gloss` 0.75 takes them a quarter of the way back: sd 0.146 of the
mean (was 0.149), the worst row or column 7.9% off as before, the darkest pixel 27 (the test's floor is 22) and the
darkest 2% 0.89 of the mean. Its oil's sheen, bronze and blue-green in its highlights, stays. `Chemical.CRUDE_OIL`'s
colour, which only colours the fog, goes from #241C12 to #1A1918. Its bucket, tanks and JEI read the texture, so they
turn black with it. gen_assets changes `crude_oil_still.png` and `crude_oil_flow.png` and nothing else.

**Tests.** None new: `FluidLookTests.crudeOilTilesWithoutLines` and `everyChemicalIsDrawnAsWhatItIs` hold the new
textures to the limits they held the old ones to (no row or column over 12% off its frame's mean, no pixel under luma
22, the darkest 2% at least 0.7 of the mean).

**Checked** on 2026-12-04. `./gradlew build`: `esoterra-core-1.20.1-0.99.0.jar`, 10,483,693 bytes, SHA-256
`bab59078…910ecee051`, in `builds` with its zip. GameTests: 752 of 752 plain, 760 of 760 with `-Pcompanions` and 752 of
752 with `-Pquests`, where FTB Quests loaded 16 chapters and 169 quests. gen_assets run twice changed crude oil's two
textures and nothing else the first time, and nothing the second, nor once more after 0.97.0 and 0.98.0 were merged in.
In a dev client joined to a dev server (on the build before those two were merged in; neither touches a fluid), 0.90.0's
pool of crude oil (32 blocks by 24 in a stone shore, with oil falling down a pillar behind it), seen from the shore,
from above, from a corner and at the fall, with 0.96.0's textures and the new ones, swapped and reloaded with F3+T:
brown before, black now, with no lines in any view; the bucket in the hotbar is black. Pictures in
`builds/screenshots/0.99.0`.

**Known gaps** (not to fix unless asked): heavy oil and fuel oil, crude oil's cuts, stay the browns 0.88.0 drew them.
Esoterra: Depths' Seep Beds weren't looked at in that mod itself; they tile the same texture.

## 138. No copper or tin ore in Esoterra: Depths' Blue Reaches (0.100.0)

Taran asked on 2026-12-04 at 11:32 UTC: "Can you take chalcopyrite and cassiterite out of the blue reaches?" The Blue
Reaches are Esoterra: Depths' first layer, y -81 to -272, under its Upper Caves (the pack's own caves, down to the old
floor at y -64) and the band of band stone between them. Built on main at 0.99.0 (13a8efbf), the shared source.
Esoterra: Depths needs no change: its deep biomes carry no ore features, and its only copper ore, the chalcopyrite
veins in the Silver Fern Rift's walls, lies in the Upper Caves and the band (its den rifts stop four rows above the
band's bottom), not in the Blue Reaches.

**Where the two ores came from there.** Two formations, the only ones whose bodies reached the Blue Reaches' rows:
the Blue Reaches' porphyry stocks (`PORPHYRY_DEEP`: chalcopyrite in a web of veinlets ringed by pyrite, centred y -250
to -110, two slices to a 224-block cell, each holding a stock six times in ten, half sizes 16 to 26 by 26 to 40 by 16
to 26) and their tin lodes (`TIN_LODES_DEEP`: steep veins of cassiterite centred y -264 to -96, three slices to a
160-block cell, seven times in ten). Their bodies' bounds reached up through the band to y -60. Vanilla's copper
ore, which the ore bodies' pass turns into chalcopyrite, is never made there: vanilla's copper ore features and noise
veins lie above y -16 (and 0.44.3's mixins stop the features), and Depths writes none.

**What changed** (`ores/Formation.java`).
- Both formations are gone, and with the stocks their pyrite rings. A formation's place in the list seeds its bodies,
  so the bodies of the 24 formations after `PORPHYRY_DEEP` move in new chunks (as 0.53.2's ilmenite sand did; every
  world so far is a test world). The enum's note on adding formations at the end says so.
- A new `Formation.BlueReaches` holds the layer's bounds (-81 and -272), beside `UpperCaves` and `Galleries`, with the
  ask in its Javadoc; the class Javadoc, the copper and tin headings and `TIN_LODES_UPPER`'s Javadoc say the Blue
  Reaches have no copper or tin.
- Nothing else reaches those rows. By the bounds `Body` plans, the lowest any other copper or tin body can come is
  y -79 (the tin lodes and the Upper Caves' lodes, centred no lower than -48 and reaching at most 31 rows below their
  centre), which is band stone, where no ore is drawn, or the wall of a den rift through the band. Porphyry comes to
  -54, native copper to -57, and the Wasteland's native copper no higher than -478; malachite pods and stream tin are
  set by depth, at most 30 blocks under the ground.

**Where copper and tin come from now.** Copper: the porphyry stocks capped with malachite, y -16 to 56, under hills
and mountains most and anywhere now and then; malachite pods near the ground of deserts, badlands and savannas; native
copper sheets wherever there is basalt, y -40 to 100, and thicker ones through the Wasteland and the Basalt Galleries;
vanilla's copper veins in granite, turned into chalcopyrite; and with Depths, the Silver Fern Rift's veins. Tin: the
tin lodes (y -48 to 48), the Upper Caves' own lodes (0.97.0, only with Depths) and stream tin. What the Blue Reaches
held was most of a Depths world's copper and tin ore: 0.97.0's count (section 135) found 60,817 cassiterite blocks in
the Blue Reaches against 6,125 in the Upper Caves, so such a world now has about a tenth of the tin it had, as much as
the Upper Caves' galena; by plan the Blue Reaches had about 24 porphyry stocks a square kilometre, each about twice the
size of the 5 to 11 up near the ground. Every world finds its first copper and tin above the band, as before.

**Tests.** New `OreTests.noCopperOrTinOreInTheBlueReaches`: the Blue Reaches are y -81 to -272; in a world from -784 to
319, every formation drawn there that carries chalcopyrite, malachite, native copper or cassiterite (as its mineral,
its accessory, its halo or its cap) is planned in 576 cells and every slice, in its biomes and out of them, and none of
its bodies reaches into those rows, and those set by depth lie within 40 blocks of the ground; all four minerals still
lie somewhere in such a world; and the Blue Reaches' magnetite, zinc and kimberlite formations are still drawn there.
`OreTests.upperCavesHoldTinLodesWithDepths` no longer looks for the Blue Reaches' lodes (it held the Upper Caves' lodes
smaller than theirs and fewer).

**Checked** on 2026-12-04: `./gradlew build`: `esoterra-core-1.20.1-0.100.0.jar`, 10,484,112 bytes, SHA-256
`3422dbcb…393ad46f`, in `builds` with its zip; its `mods.toml` says 0.100.0, and its `Formation` holds 31 formations,
neither of the two. GameTests in a fresh test world: 753 of 753 plain and 761 of 761 with `-Pcompanions` (the first
companions run lost one, `cassiteriteAndGalenaGoTheirOwnWaysToTinAndLead`, whose granite cassiterite ore broke with no
drop; it touches nothing changed here, and the rerun passed). `-Pquests` not run: nothing here touches the quest book.
One review round of the change, Claude's own, found nothing to fix.

**Known gaps** (not to fix unless asked): Blue Reaches chunks generated before 0.100.0 keep their copper and tin; in
new chunks of an old world a moved body that runs into chunks made before is cut off there; the change was not counted
on a dev server with Depths, as 0.97.0's was (the formations' bounds are what the test checks).

## 139. The Iron, Steel, Aluminium and Titanium Casings drawn anew (0.101.0)

Taran wrote on 2026-12-04 at 21:30 UTC: "Can you draw better textures for casing blocks? Give three options for each."
Read as (and said so to Taran): the mod's own Iron, Steel, Aluminium and Titanium Casings, with everything drawn on a
casing's face following its casing; Create's andesite, brass and copper casings stay Create's. Built on main at 0.100.0
(6c005967), the shared source.

**Before.** `casing_texture` in gen_assets drew every metal's casing alike: a frame two pixels wide, lit along its top
and left edges, round a darker plate streaked down its length, with a dark rivet in each corner; titanium's plate had a
sheen across it.

**What follows a casing's look.** Everything drawn on a casing's face, 449 textures in the four metals' 13 looks (iron's
and steel's stages of rust, titanium's gold, purple and blue temper colours, and aluminium): the casings' faces and
connected sheets, the slotted sides of encased cogs, the faces of gearboxes, clutches, gearshifts, chain drives and
chain gearshifts, the Pressurizers' faces, and the 19 textures of each tier's machines, whose colours `casing_shades`
reads from their casing.

**How they are drawn.** The new `tools/gen_casings.py` draws a casing as Create draws its own, a frame round a panel,
from a metal's palette (base, dark, light, speck), so every look of a metal draws the same design in its own colours;
gen_assets lays rust and temper colours on in patches over it, as on every part, and a gearbox's bushing on top. A
`Layout` says for each pixel whether it is frame, a notch of frame at an inner corner or panel, for each face Create's
omnidirectional connected textures make, so a wall of casing has its frame only round its outside and the panel's
drawing runs on from block to block, while rivets and bolts go on once a block. `CASING_DESIGNS` in gen_assets names the
design each metal is drawn in, and the same names in the environment (`CASING_DESIGNS=iron=log,steel=bolted`) draw
others, for comparing them; casing_texture still draws copper's gearboxes and the like, brass's and the woods'.

**Depth.** Twelve drafts went to Taran on four cards at about 22:25 UTC, and Taran answered at 01:08 UTC on 2026-12-05:
"I think all of them are too flat." Measured against Create's casings, which have a frame brighter than the panel on
every side (andesite's top 1.85 times its panel, its bottom 1.4), a dark gap just inside it (0.6 to 0.78 of the panel)
and a panel with grain of its own (sd 0.16 of its mean), the drafts' frames stood barely above their panels on the sides
away from the light, with no gap and plain panels (aluminium's spread was 0.11 of its mean). So every design now has a
frame with a dark outer edge and a bright inner face (`frame_t`), a dark gap inside it with a second band of the frame's
cast shadow on the lit sides (`ring`, `ring2`), a panel with grain or relief, and domed rivets, bolts and screws lit on
the top left that cast a shadow. The frame's brightest row is 1.07 to 2.9 times the panel on each side (but for the
polished bevel's bottom, 1.03, its chamfer turning from the light), the spread 0.22 to 0.53 of the mean (Create's
casings' 0.24 to 0.7), and nothing goes under luma 26 (where shadows overlapped on rusted iron and steel they had gone
to 14).

**The twelve designs**, all kept in `gen_casings.DESIGNS` under these keys, as Taran saw them in game a second time on
four new cards at 01:25 UTC (pictures in `builds/screenshots/0.101.0`, the first drafts' in its `first-round`):
- Iron: `log`, Iron-bound log, an iron frame round stripped spruce boards with dark gaps between them, like Create's
  andesite casing; `riveted`, Riveted plate, a pale plate sunk in a bright frame with a domed rivet near each corner;
  `panelled`, Cast panel, cast iron like a stove door, a frame four pixels wide with a deep groove and a round bead
  round a sunken, sand-cast panel.
- Steel: `bolted`, Bolted plate, a dark plate mottled with mill scale in a thick frame, with a hex bolt in each corner;
  `louvred`, Louvred, deep slats across the face, each lit along its top over a dark gap; `riveted`, Riveted hatch, a
  dark plate riveted all round inside its frame, a rivet every four pixels, so that on a wall the rivets follow its
  outline.
- Aluminium: `brushed`, Brushed, rounded, brushed aluminium in a bright rim with rounded corners; `ribbed`, Ribbed
  extrusion, upright ribs like the heat sink's, each bright on top and shaded into the groove beside it; `polished`,
  Mirror-polished, a face reflecting a band of sky and a darker band of ground on the diagonal, running on across a
  wall.
- Titanium: `bevel`, Polished bevel, a chamfer three pixels wide, bright where it faces the light and dark where it
  turns away, round a brushed face; `waffle`, Waffle grid, square pockets milled between lit ribs like a rocket tank's
  skin; `socket`, Socket-head screws, a slim polished frame round a bead-blasted face with a screw in each corner.

**Taran's picks** (2026-12-05, 02:45 to 02:47 UTC, on the cards): iron the riveted plate, steel the riveted hatch,
aluminium the ribbed extrusion and titanium the socket-head screws, so `CASING_DESIGNS` is `riveted`, `riveted`,
`ribbed` and `socket`. Their clean looks' spread is 0.30, 0.46, 0.23 and 0.44 of their means, their darkest 2% 0.43,
0.41, 0.56 and 0.42 of it, and their darkest pixels luma 37, 26, 78 and 27.

**Tests.** New `CasingLookTests.everyMetalCasingIsDrawnCleanly`: each of the 13 looks' casings (16 by 16) and the 7
connected sheets (128 by 128, each tile wholly drawn or clear, 47 drawn) is opaque, has no pixel under luma 22, and its
darkest 2% is at least a quarter of its mean (Create's railway casing's is 0.26 and its andesite casing's 0.65; the
iron-bound log's 0.28 is the lowest of the twelve). `FluidLookTests`' `luma` and `read` are shared with it.

**Checked** on 2026-12-05. `./gradlew build`: `esoterra-core-1.20.1-0.101.0.jar`, 10,485,690 bytes, SHA-256
`2130a973…5052a911`, in `builds` with its zip; its `mods.toml` says 0.101.0 and its textures are the repository's.
GameTests in a fresh test world: 754 of 754 plain and 762 of 762 with `-Pcompanions` on the picked designs, as on
Claude's recommendations before them. `-Pquests` not run: nothing here touches the quest book. gen_assets run twice drew
the picked designs the first time and changed nothing the second. In a dev client joined to a dev server, all twelve
designs and today's casings were seen in game before Taran picked, each swapped in and reloaded with F3+T: walls of
casing, a lone casing, a gearbox, an encased shaft, gearboxes in every look of their metal and a row of the tiers'
machines (pictures in `builds/screenshots/0.101.0`). One review round, Claude's own, found nothing to fix.

**Known gaps** (not to fix unless asked): Create's own casings, and copper's, brass's and the woods' gearboxes and the
like, keep their drawing. The designs not picked stay in gen_casings, unused.

## 140. The tips quests in their chapters, and the Bellows and water wheels before andesite alloy (0.102.0)

Taran wrote on 2026-12-05 at 17:41 UTC: "Can you put all the quests about the new Create mechanics into other chapters
where they fit naturally? Also go ahead and tweak the mechanics if it fits the modpack's progression better." Read as:
the 18 quests of Turning, Heat and Cooling, the chapter of tips since 0.94.0, each go to the chapter where a player first
meets what it is about, with true dependencies like every other quest's; and where a mechanic comes at the wrong point
of the progression, it changes. Built on main at 0.101.0 (4894a5c0), the shared source.

**Where the quests went.** The book is 15 chapters and still 169 quests (book `5f31ce66880cb00f`, no crossing lines).
`chapters/turning.snbt` is gone, and a book installed by an earlier version and left unchanged loses it when the mod
updates it. A quest's id comes from its chapter and key, so the 18 have new ids: every world is a test world.
- The Hearth (25 quests): the Bellows between Hot and Searing, which now opens on Coal Coke or the Bellows, whichever
  comes first; Andesite Alloy after Searing, since the iron or zinc it takes both come out of a Searing fire (iron from
  the bloom, zinc from its calcine); the supports along the top row, Shafts Need Holding opening on the Bellows or
  Andesite Alloy, then Stability and Strength and Wood Is the Fuse; Copper Parts (key `copper_parts`, as the Hearth has
  a Copper quest) and Weathering under Copper.
- Bloom Iron (11): Bits and Blades by Iron (a drill takes iron and andesite alloy); round the Mechanical Press Iron
  Parts, Machines in Every Metal, Engineer's Goggles (a gold sheet) and Every Pipe Has a Ceiling, which waited only on
  Copper before, though a pipe takes copper sheet; Steam from Fire after the pipes (a steam engine takes a gold sheet,
  and a boiler wants water pumped in).
- Steel (9): 512 RPM beside Steel Casing.
- Aluminium (13): Friction Heat after Aluminium Casing (an aluminium gearbox is built on it), the Water Cooler after
  the Heat Sink, Radiators after Light and Soft, Coolant on polyethylene and chlorine; Aluminium Casing's paragraph
  pointing to the tips is gone.
- Elsewhere a quest that waited on a tips quest waits on it in its new place (ethanol, Power Grid and the earth
  pigments on Andesite Alloy, the Expansion Valve on Coolant), and the vat now waits on Machines in Every Metal alone,
  which comes after the press. The Welcome quest no longer points to the tips.

**The Bellows takes a brick where it took andesite alloy** (planks, leather round a brick, planks round a wooden or
andesite shaft). Its job is one heat level, Hot to Searing, but andesite alloy's iron or zinc nuggets both come out of
a Searing fire, so until now a Bellows came only after Searing, the heat it is there to reach, and Coal Coke was the
one first road there. Now charcoal fanned by a Bellows is a second, the one the first copper smiths took: the 15th
century BC painting in Rekhmire's tomb at Thebes shows them treading foot bellows, whose air ran through a pottery
nozzle, to melt copper in crucibles. Nothing about fanning changed: fanned fuel still burns twice as fast, so coke
stays the cheaper way to keep a Furnace Searing, and a Bellows still stops at Searing. The Bellows is drawn as it is
made: spruce casing round the nozzle and under the shaft (andesite casing before), a fired clay nozzle sooted at its
lip with its hole the clay's own tone darkened (copper before), a pale stripped oak yoke and crank against the leather
(andesite before) and a spruce shaft (andesite before). It was registered as spruce-planks wood already (an axe, wood
sounds).

**Create's water wheel takes any wooden shaft** as well as its own, still eight planks round it, and the large water
wheel is made from it. Before andesite alloy the only turning was the hand crank (of stone since 0.92.0), which turns
only while held. Now a stream turns a Bellows, or a crucible, all day on wooden shafts in wooden brackets and gearboxes,
the wood tier's first real job, and why the supports open with the Bellows. The wheels' speed and stress are Create's,
as before.

**Tests.** New `BellowsTests.theBellowsAndAWaterWheelComeBeforeAndesiteAlloy`: the Bellows' recipe takes spruce
planks, leather, a brick and an oak shaft, and no andesite alloy; Create's water wheel recipe takes an oak shaft, still
takes Create's shaft, and takes birch planks.

**Checked** on 2026-12-05. `./gradlew build`: `esoterra-core-1.20.1-0.102.0.jar`, 10,485,229 bytes, SHA-256
`b08751db…3283679b`, in `builds` with its zip; its `mods.toml` says 0.102.0, its assets, data and quest book are byte
for byte the repository's, and it holds no `turning.snbt`. GameTests in a fresh test world: 755 of 755 plain, 763 of 763
with `-Pcompanions` and 755 of 755 with `-Pquests`, whose run installed the 15 chapters. The first plain run failed
three: `woodenPartsAreMadeOfOneWood`, which still crafted a Bellows round andesite alloy (a brick now), and two known
rolls, `frictionPointsGrindAboveTheirSpeedLimit` (the ground-off Metal Bracket pushed past 3 blocks along its shaft, as
in 0.27.0's runs) and `slagFertilisesLikeBoneMeal` (a sapling not grown in 20 tries); the rerun passed all 755.
gen_quests: 15 chapters, 169 quests, no crossing lines. gen_assets changed only the Bellows' models, nozzle and recipe,
and added the water wheel's recipe. The Bellows' look was checked in a render of its model from two sides
(`builds/screenshots/0.102.0/bellows-before-after.png`), not in game: only its texture names changed, to textures the
game already draws, and its nozzle. One review round, Claude's own: each moved quest waits only on quests that give it
something it needs; it found the pipes' false dependency and the wood test's old Bellows recipe, both fixed.

## 141. The Steel Casing's bolted plate, and the steel column and blast furnace drawn in its family (0.103.0)

Taran wrote on 2026-12-05 at 23:06 UTC: "Can you actually use the bolted plate texture for steel casings and also draw
new textures for the steel column and the blast furnace that look like part of the same family? Make sure the textures
keep up with Create's quality." Read as: the Steel Casing drawn in 0.101.0's bolted plate, one of the three steel
designs (Taran had picked the riveted hatch), with everything drawn on its face following; and the steel fractionating
column, its condenser, nozzles and vapour line, fresh and rusted, and the blast furnace's parts built of Steel Casing,
drawn from that design with Create's depth. Built on main at 0.102.0 (42009157), the shared source.

**The Steel Casing.** `CASING_DESIGNS['steel']` is `bolted`: a dark plate mottled with mill scale in a thick frame, a
hex bolt in each corner. 109 textures follow it, in steel's four looks: the casing's face and connected sheet, the faces
of steel gearboxes, clutches, gearshifts, chain drives and chain gearshifts, the encased cog's slotted side, the
Pressurizer's five faces and the 56 textures of the steel tier's machines.

**A face of any size.** gen_casings draws a face of any size (`Design.face(size=...)`, a `Layout` that size), with its
bolts or without (`details`); a head that would crowd its neighbour across a narrow face goes in the middle
(`corner_head`), and the panels' grain repeats every 16 pixels. Every 16-pixel face is drawn byte for byte as before:
the 47 sets of edges and notches a face is drawn with, for each of the twelve designs in each look of its metal, 1,833
faces, were compared with 0.102.0's drawing. `off_black` lifts the darkest pixels to luma 26 as the faces always did,
and the column calls it again after drawing its own bolts.

**The column** (`tools/gen_column.py`, both looks; exposed steel in its own palette with rust in patches, as the
casing's exposed look):
- A section's side is the casing's plate: its frame along the top under the section's flange, which stands over it, so
  what shows is the flange, then the dark gap under it; down the sides where the column ends; and along the bottom where
  it stands on the ground, the panel sunk between. A row of hex nuts hangs under each flange, every eight pixels so it
  runs on evenly round a column two or three wide, and the bottom section's foot is bolted down.
- A lone section's top (and bottom) is the Steel Casing's own face; across a formed column its frame runs only round the
  column's edge, with a bolt where it turns a corner.
- The flange stock is bright machined steel, its strip lit along its top, so every joint of a column shows a bright
  flange over a dark gap. A nozzle's narrow faces now show that strip, turned (they showed the stock's rows of bolts
  before).
- A nozzle end on: a bright flange, its rim lit along its top and left as the casing's frame is, a bolt in each corner
  half under the rim of a pipe joined to it, and a raised neck round a dark bore. A condenser's heads the same flange
  round a dished head, domed and lit on its upper left round the outlet. The condenser's shell is shaded round in the
  casing's tones with faint mill scale and a girth seam a quarter of the way from each end; the vapour line is shaded
  round in two-pixel steps, its end a bright wall round a dark bore inside its flange.

**The blast furnace** (`tools/gen_blast_furnace.py`): every part of it built of Steel Casing is that casing's face,
drawn by gen_casings at the size of the flat it is on. A stack ring's corners are the casing's own face. The hearth's
jacket is one face its full 24 pixels tall on each flat (a face with half of one over it before), framed round and
bolted at its corners as a wall of casing joins up. A stove's shell is one face 94 pixels tall up each flat, from its
plinth to the band round its top, framed round and bolted only at its top and foot (a 12 by 16 face to each block, with
two bolts, before): three textures now, `stove_shell` for its middle courses, `stove_shell_head` for its top layer and
the four pixels under its band, and `stove_shell_foot` for the ten on the plinth's block, with a `stove_shell_head`
model for the top layer. The cones, the rings' tops and the jacket's and stoves' caps take the casing's shades
(`CASING_TONES` on its palette, in place of ten hand-picked shades). The stone bricks, the bosh's and bustle's steel
pipes, the hopper, the ducts and the Bessemer converter are as they were.

**Tests.** New `CasingLookTests.theSteelColumnAndBlastFurnaceAreDrawnAsTheSteelCasing`: a lone section's top and a stack
ring's corner are the Steel Casing's face pixel for pixel, and every block's worth of every texture of the column, its
condenser and vapour line, fresh and rusted, and of the furnace's casing parts is opaque, nothing under luma 22, its
darkest 2% at least a quarter of its mean (measured 0.37 to 0.94; its darkest pixel luma 26).

**Checked** on 2026-12-05. `./gradlew build`: `esoterra-core-1.20.1-0.103.0.jar`, 10,490,596 bytes, SHA-256
`5a62f81b…16c10db0`, in `builds` with its zip; its `mods.toml` says 0.103.0, its assets are byte for byte the
repository's (10,073 files) and no PNG carries `caBX`. GameTests in a fresh test world: 756 of 756 plain and 764 of 764
with `-Pcompanions`. gen_assets run twice: the second run changed nothing. In a dev client on a flat world, with
Ponder's builds of the column and the furnace and its stove placed as structures, a column two wide, a rusted one and
0.101.0's row of casings, each photographed from the same place with 0.102.0's assets and with these
(`builds/screenshots/0.103.0`: `steel-casing`, `blast-furnace`, `steel-column` and `steel-column-close`, each
`-before-after.png`). Drafts that failed there: two bolts stacked down the middle of each block of a stove read as a
wall of dominoes, so its shell joined up; the vapour line's shading in eight tones read as fluted. One review round,
Claude's own, of the code and the measured textures: it found the column's bolt shadows under luma 22, now lifted, and
two docstrings out of date (gen_air_art's still said it drew with gen_column's plate painter); fixed.

## 142. The steel column as it was, in the Steel Casing's shading, the aluminium column touched up, and new steel for the blast furnace (0.104.0)

0.103.0 merged on 2026-12-06 at 00:50 UTC, and Taran wrote at 00:52: "That didn't work at all. Was there something
wrong with my request?", then "It's technically a texture that's related, it just looks really bad." The request was
fine; the miss was cutting the column and furnace from the casing's face, so a column read as stacked casings and a
stove as a row of panels. Of the column, Taran wrote at 00:56: "I liked the column already, maybe just a smaller tweak
so that it doesn't look like a completely different style", and at 00:59: "I meant maybe just a smaller tweak because
the original steel column's style was different than Create's or the steel casing's style even though I liked it." Of
the furnace, asked whether it should also keep its old look with a small tweak, Taran chose "New furnace look, done
better" (00:57). At 01:01: "Can you also do the aluminum column?" Read as: the steel column drawn as 0.102.0 drew it,
rivet for rivet and seam for seam, but in the Steel Casing's palette and with Create's shading; the aluminium column
given the same light touch in the Aluminium Casing's palette; and the blast furnace's steel drawn new, in three looks
shown in game for Taran to pick from, built on Claude's pick while Taran chooses. The Steel Casing stays the bolted
plate, and everything else 0.103.0 changed is kept. Built on main at 0.103.0 (87e38571), the shared source.

**The steel column** (`tools/gen_column.py`, fresh and rusted): back to 0.102.0's drawing, each of its seven shades now
a tone of the Steel Casing's palette (`TONES`), so it is the casing's steel shaded as the casing is:
- The plate is mottled with the casing's mill scale (its bolted plate's own noise) where it was speckled.
- Where an edge faces the light it is lit bright, over a dark gap where it turns away: the seams under each joint, the
  cap round a column's top and the skirt round its foot, the sides where the column ends.
- The rivets stay where 0.102.0 put them, four down each side and a ring round the top, each now a head two pixels
  across, lit on its upper left, casting a shadow below and right of it as the casing's bolts do (they were single
  bright pixels).
- The flange keeps its four bands, each lit along its top, with bolts. The nozzle, the condenser's shell and head and
  the vapour line keep their layouts in the same tones, the shell and the vapour line shaded round. The nozzle's models
  are 0.102.0's again (0.103.0 had turned their narrow faces).
- Rusted (exposed) steel draws the same in its own palette, with rust in patches as on the exposed casing.

**The aluminium column** (`tools/gen_air_art.py`, plain, frosted and frozen): the same shine across its face, a crisp
highlight a quarter of the way in, now in tones of the Aluminium Casing's palette, its shadow side running as deep as
Create's and the casing's do; its corners outlined where the column ends; the bolts round its top and at its nozzle's
corners domed and casting their shadows; the flange's bands in the same tones.

**The blast furnace** (`tools/gen_blast_furnace.py`): its steel, the stack rings' corners, the hearth's jacket and the
stoves' shells from foot to head, is drawn as plate in the Steel Casing's palette, mottled with its mill scale, with a
joint wherever one block of the casing it formed from meets the next (`shell_face`; at the top of each ring's corner,
under the jacket's band and where its two blocks meet, and between each layer of a stove), each flat a shade darker
where it meets the next. Three looks (`FURNACE_LOOKS`; `FURNACE_LOOK` in the environment draws another, to compare):
- `riveted`, Riveted courses: each course laps over the one below, its edge lit over the shadow under it, with a row of
  rivets through both, as a riveted shell is built.
- `banded`, Steel bands: smooth plate under a raised hoop at each joint, lit along its top, clamped by one hex bolt on
  each flat.
- `flanged`, Bolted flanges: a flange ring at each joint, as the column's, a small bolt every four pixels along it.

The cones' courses are joined in the same look, and the band round a stove's top is fastened as its joints are. Built on
`riveted` (Claude's pick: it reads most like a real stove and furnace shell, and its rivets match the column's) while
Taran picks. The stone bricks, the bosh's and bustle's pipes, the hopper, the ducts and the Bessemer converter are as
they were.

**Tests.** `CasingLookTests.theSteelColumnAndBlastFurnaceAreDrawnAsTheSteelCasing`, which held a section's top and a
stack ring's corner to the casing's face, is replaced by `theSteelColumnKeepsItsRivetsInTheSteelCasingsShading`: a
section's side has its four rivets and its top its ring of twelve where 0.102.0 put them, each head at least a third
brighter than the face's mean and its shadow two pixels below and right no more than two thirds of the head (0.102.0's
single-pixel rivets fail it, and 0.103.0's casing faces); every texture of the column and of the furnace's steel is lit
as Create's blocks are, its brightest 2% at least half again as bright as its mean (measured 1.59 to 2.14; Create's
copper casing 1.52, its andesite casing 1.70, the Steel Casing 2.23, 0.102.0's column flange 1.33); and every block's
worth of those 25 textures and of the aluminium column's 18 is opaque and clean as the casings are, nothing under luma
22 and its darkest 2% at least a quarter of its mean.

**Checked** on 2026-12-06. `./gradlew build`: `esoterra-core-1.20.1-0.104.0.jar`, 10,491,738 bytes, SHA-256
`215e1304…97ec88d1`, in `builds` with its zip; its `mods.toml` says 0.104.0, its assets are byte for byte the
repository's (10,073 files) and no PNG carries `caBX`. GameTests in a fresh test world: 756 of 756 plain and 764 of 764
with `-Pcompanions`. gen_assets run twice: the second run changed nothing. In a dev client on a flat world, with
Ponder's builds of the steel column, the aluminium air column and the furnace and its stove placed as structures, a
steel column two wide and a rusted one, each photographed from the same place with the old assets and with these
(`builds/screenshots/0.104.0`: `steel-column-before-after.png` beside 0.102.0's column,
`aluminium-column-before-after.png` beside the old aluminium column, and `blast-furnace-options-overview.png`,
`-stove.png` and `-hearth.png`, 0.103.0's furnace beside each of the three looks). Drafts that failed there: single
bright pixels for rivets read as dots, so they became two-pixel domed heads; ribbed collars on the aluminium column, to
match the ribbed casing, read as dashed lines, so its bands stay plain. One review round, Claude's own, of the code and
the measured textures: the rusted column had its rust laid on after its darkest pixels were lifted, which could leave
rust under luma 26 (none was), now the other way round, with every texture the same; gen_column's docstring still said
it drew in gen_decor's palettes; fixed.

## 143. The steel column stylized and shaded round, its vapour line in Steel Pipe, and the blast furnace in a real furnace's shape with domed stoves (0.105.0)

Of 0.104.0, Taran wrote on 2026-12-06 at 01:46 UTC: "I can't figure out why I still don't like the blast furnace or how
it could be improved." Claude's read of it in game: all one grey; straight sides under a flat square shelf for the
bustle, with no taper; a band at every block, so it read as stacked barrels; the stove taller than the furnace; nothing
to draw the eye. Three directions went to Taran as pictures (`design/blast-furnace-look/` in the project folder): A, a
tapered steel shell with a round bustle and a shorter domed stove; B, the old stone furnace; C, the same build
recoloured. Taran asked at 01:58 "What would it look like with A's shape but with blocks?" and, shown A1 (A's taper, the
stack's stone bricks bound in casing, the bosh's standing pipes, a round bustle with tuyere stocks) and A2 (stepped),
wrote at 02:05 "A1 might look good". Of the stove and column, at 02:09: "The domed stove looks better but I don't like it
conceptually because the column and the domed stove are both cylinders in real life. Also the new steel column texture
doesn't look good"; at 02:16 "make the old texture more stylized instead of realistic"; at 02:17 "I also like how the
domed stove sits on top of the stone bricks". Shown two stylized columns, flat and shaded round, square on and from a
corner, Taran wrote at 02:55: "Can you change the steel column texture to the stylized one with rounded shading? Use the
steel pipe texture for its pipe. For the blast furnace, just build your recommended picks." Claude's picks: A1, and the
domed stove with a body that is round as a model, not a square block painted round, on its stone brick plinth. Built on
0.104.0 (2e535fe1, PR #100, unmerged), keeping its aluminium column.

**The steel column** (`tools/gen_column.py`, fresh and rusted): 0.102.0's drawing again, rivet for rivet and seam for
seam, in 0.102.0's own shades, stylized: the speckle on every pixel gave way to a few clean patches half a shade either
side of the plate's, with no lone pixels (`patches`: smooth noise that tiles, cut into three levels and cleaned of any
pixel unlike all four of its neighbours), and a column's sides are shaded round in flat bands, lit a little in from
where its face starts and darker towards where it ends (`LIT`, `DARK`; narrower on a lone block's face). The rivets are
0.102.0's, a lit head with a half-lit pixel right of it and its shadow under it. The flanges, nozzles and the
condenser's shell and heads follow. The vapour line and its elbows are drawn with the Steel Pipe's texture (the exposed
Steel Pipe's when rusted), so its four textures of its own are gone.

**The blast furnace** (`tools/gen_blast_furnace.py`, `BlastFurnaceSection`): a real furnace's shape, eight-sided all the
way up, in pixels across its flats:
- The hearth's jacket stays straight, 40 across, its plate drawn new (below) in 0.104.0's riveted courses.
- The bosh swells from 36 at its foot to the belly, 44, on a flange as wide as the jacket (which hides the stepped edge
  of the hearth's cap), its flats standing Steel Pipes in the pipe's own shades. The bustle pipe, a pipe's eight pixels,
  rings its middle (4 to 12 up), shaded as a round pipe, lit along its upper outside, with a flange at each run's end;
  it reaches the section's edge, as far out as a model can draw, so it hugs the bosh rather than standing free as in the
  concept. Eight tuyere stocks come down from it, four turned to the corners, each with its peephole glowing while the
  furnace burns (`BlastFurnaceSection.TUYERES` follow them).
- The stack narrows from the belly, each ring three pixels narrower at its top than at its foot, so ring by ring it
  tapers 44, 41, 38, 35 at their feet. A ring is stone bricks on its four side flats and riveted casing on its four
  corners, its rivets down both edges where it binds the stone, and every other ring has a band round its top. How far
  up the stack a ring is is the new block state `COURSE` (0 to 3), taken from the section under it as it forms and kept
  up to date as the stack changes; each course has its own model (`stack_0` to `stack_3`) and its own collision.
- The top's cone rises from its ring's width to a flat top round the hopper's bowl, two courses of plate lapped and
  riveted up its slant, with a band at its foot where its ring has none (`top_0` to `top_3`, by the ring's course).
- Its steel is plate in the Steel Casing's palette in the steel column's clean patches (`plate`), at 0.55 of the
  palette where 0.104.0's was 0.4, which read near black on the smooth parts' diagonal flats (Minecraft shades a face
  turned 45 degrees at about 0.7).

**The hot blast stove** (`HotBlastStove`): on its stone brick plinth, now 8 pixels tall, a round steel body 28 across,
sixteen flats round, its texture going once round it (gen_obj's new `WRAP`), in the same plate with a few lighter
patches; a riveted band round it at 52 and at 99 pixels up, a dome 11 tall on top, and a vent out of the dome with a lip
round its mouth, where it smokes. Each layer of its body is drawn, unturned, by the block at that layer's north-west
corner as it stands, since an OBJ's shading is baked in and would be wrong turned; its plinth and burner turn with it.
Its collision follows.

**Code.** `gen_obj.Revolved` takes `flats` (only those flats are written, so a ring's stone and casing are two shapes in
one model) and a default `mode`, FACET or WRAP. The furnace's write_obj cuts a tall shape a block at a time. The four
furnace looks of 0.104.0 are down to the riveted one, used only on the hearth's jacket, and its unused mill scale is gone
(no texture changed). JEI draws the rings at their courses. The stove's Ponder scene shows the room left clear over its
casing after it forms, where its dome draws; it had been cut off at the top. Models `bosh_smooth`, `stack_0` to `3`,
`top_0` to `3` and `stove_smooth_0` to `6` replace `stack`, `top`, the stove's shells, dome and four turned smooth
models; ten old furnace textures went and fifteen came.

**Tests.** `CasingLookTests.theSteelColumnIsStylizedAndShadedRound` replaces 0.104.0's domed-rivet test: a section's
four side rivets and its top's twelve are where 0.102.0 put them, each head at least 1.25 times the face's mean with its
shadow under it at most two thirds of the head; each stylized face has at most ten colours (measured 5 to 9); a lone
section is lit down its left, 1.2 times its right (measured 1.39), and a wall two wide darkens across both blocks
(1.44); the vapour line's and elbow's models, fresh and rusted, take the Steel Pipe's texture; and every block's worth of
the column's 16 textures, the furnace's 13 steel ones and the aluminium column's 18 is clean as the casings are.
`BlastFurnaceTests.eachRingOfTheStackIsANarrowerCourseThanTheOneUnderIt`: in a furnace four rings tall every part of
each ring is its course and the top its ring's, and the middle of each ring's north side stands further in than the
one under it; on a furnace one ring tall the top is course 0.

**Checked** on 2026-12-06. `./gradlew build`: `esoterra-core-1.20.1-0.105.0.jar`, 10,526,922 bytes, SHA-256
`67e8ea8d…fcb7f11e`, in `builds` with its zip; its `mods.toml` says 0.105.0, its assets are byte for byte the
repository's (10,107 files) and no PNG carries `caBX`. GameTests in a fresh test world: 757 of 757 plain and 765 of 765
with `-Pcompanions`. gen_assets run twice: the second run changed nothing. In a dev client on a flat world: furnaces one
to four rings tall facing each way, two of them lit, four stoves (one lit) and a steel column two wide, from above, at eye
level, close up and from a corner; the furnace's JEI page; the stove's Ponder scene through to its end
(`builds/screenshots/0.105.0`). Drafts that failed there: casing corners at 0.4 read near black; lines painted along
each flat's edges stair-stepped up a tapered flat, so the mesh's own shading parts them; a bustle drawn flat read as a
belt; the stove's darker patches read as stains, so it has lighter ones only. One review round, Claude's own, of the code
and the pictures: the two unused furnace looks and the mill scale removed, and gen_blast_furnace's docstring, which
still described the old furnace and stove, rewritten.

## 144. Windowed pipes in brass, iron, steel and aluminium, made with a wrench (0.106.0)

Taran asked on 2026-12-07 at 10:30 UTC: "Can you make it so that you can right click pipes with a wrench to make them
windowed and straight, like Create's own pipes?" Create's wrench already does it to Create's copper pipe; this mod's
brass, iron, steel and aluminium pipes only lost a bracket to it (`RatedPipeBlock.onWrenched`). Read as those four
metals. PVC pipes keep their own wrench, which cuts a joint, and stay plain white (Claude's reading, said to Taran with
an offer of windows there too). Built on 0.105.0 (d1697054, main).

**The block.** `WindowedPipeBlock` is Create's `GlassFluidPipeBlock` in each metal, `<metal>_windowed_fluid_pipe`,
with no item, as Create's glass pipe has none: iron and steel ones carry a `Patina` (`Rusting`), and brass is as thin
as its pipe (`Thin`, 6 px shapes). `RatedPipeBlock` no longer overrides `onWrenched`, so Create's `FluidPipeBlock`
does the work: a bracket comes off first; else the pipe straightens along the way it ran, or for a bend or a lone pipe
across the face clicked, and becomes Create's glass pipe, which `FluidPipeBlockMixin` (where the copper pipe's patina
was already copied) swaps for the metal's windowed pipe the same way round (`WindowedPipeBlock.windowFor`), water and
rust kept. Back again, Create's `GlassFluidPipeBlock.onWrenched` asks `toRegularPipe`, which the windowed pipe answers
with its own metal's pipe, joined up to what is round it, as Create's `AxisPipeBlock` does with copper, and
`GlassFluidPipeBlockMixin` keeps the rust. Create caches and reloads the flows round the swap, so a running line keeps
running.

It is the pipe in all but looks, through what already went by material: `PipeMetal.of` (it joins only its own metal,
with a rim against another), `FluidPartMaterial.Part` (brass's half flow, rust, leaks and drips, bursting past its
heat), `AluminiumMelting.metalIn` (a pipe's worth of metal), and the heat-ceiling and pickaxe tags (gen_assets
`rated_fluid_blocks`). Create's copper casing goes on a copper windowed pipe only: on Create's glass pipe it makes a
copper encased pipe, so `use` passes. Pick-block gives the pipe and a schematic asks for the pipe. Broken, it drops the
plain pipe (its loot table), which the keep-patina modifier marks with its rust.

**Drawing.** Two block entity types, both Create's `StraightPipeBlockEntity`: `windowed_fluid_pipe` with Create's
`GlassPipeVisual` and `TransparentStraightPipeRenderer`, as Create registers its glass pipe, and
`thin_windowed_fluid_pipe` for brass, whose stream Create would draw three pixels from the middle, on a brass pipe's
wall: `ThinWindowedPipeRenderer` draws it squeezed as the pipe is (`ThinPipeModel.squeeze`), with no Flywheel visual.
The model is Create's glass pipe (`create:block/fluid_pipe/window`) with its rims, sprite-swapped onto the metal's
window and pipe textures (`FluidPartModels.windowedPipe`), thinned for brass and rusting as the pipe does. The window
textures are Create's `glass_fluid_pipe` recoloured into each metal as its pipe textures are, the glass kept
(gen_assets `gen_windowed_pipe_textures`), with iron's exposed, weathered and rusted stages and steel's exposed one
rusted in patches: eight textures.

**An old test.** `RottedWoodTests.zombiesInRuinsAreAFewZombieVillagers` failed with `-Pcompanions` ("the test spot is
off the house"): the five new tests moved it so the house's corner sat on a chunk's last column and the spot inside it
fell in the next chunk. The corner now moves a block on when it lands there.

**Tests.** `WindowedPipeTests`: `wrenchMakesPipesWindowedAndBack` (a wrench on top of a straight pipe of each metal
makes its windowed pipe along the pipe, weathered iron staying weathered, a bend becomes a straight windowed pipe,
copper casing leaves a windowed steel pipe as it is, and a wrench again gives back each pipe straight, rust kept);
`windowedPipesAreTheirPipes` (the same metal and joins, the same heat ceiling, rust and leaks, brass as thin, aluminium
as much metal, no item); `windowedPipesCarryAsTheirPipesDo` (water through a windowed iron pipe as through copper,
through a windowed brass one at half the pace, and not from an iron pipe into Create's windowed copper one);
`windowedAluminiumMeltsBesideLava` (as its pipe does, while a windowed iron one holds);
`brokenWindowedPipesGiveBackTheirPipe` (its own pipe, a rusty iron one's just as rusty). `FluidPartTests.line` lays windowed pipes as well as plain ones.

**Checked** on 2026-12-07. `./gradlew build`: `esoterra-core-1.20.1-0.106.0.jar`, 10,542,156 bytes, SHA-256
`05bb889d…9a4782b2`, in `builds` with its zip; its `mods.toml` says 0.106.0, its assets are byte for byte the
repository's (10,119 files) and no PNG carries `caBX`. GameTests in a fresh test world: 762 of 762 plain and 770 of 770
with `-Pcompanions`. gen_assets run twice: the second run changed nothing. In a dev client on a flat world: a row of
each metal, plain and windowed pipes in turn from a pump to a tank, carrying water or lava, beside Create's copper,
with what flows showing in every window and brass's stream inside its thin window; upright and crosswise windowed
pipes, and iron's at each rust stage; and a right-click with a wrench turning a plain iron pipe windowed and back, with
Create's partial rims either side (`builds/screenshots/0.106.0`). One review round, Claude's own, of the diff against
Create's glass pipe code: every check Create makes for its glass pipe is by `instanceof`, so it takes these as its own,
and the copper patina mixin goes by exact class, so they never weather as copper.

## 145. The quest book's real-world notes expanded (0.107.0)

Taran asked on 2026-12-07 at 16:36 UTC: "Can you expand on the real world references in the quest book to make them
sound interesting and well researched?" Read as: every real-world note the book already had gains the detail that
makes it worth reading, a number, a date or what actually happened, still inside the sentence about what it explains
(0.96.0's rule), with no names players won't know (0.98.0's), and quests with no note get none. Built on main at
0.106.0 (167b475b), the shared source. Only `tools/gen_quests.py` and the book it writes change, with a line each in
`docs/DESIGN.md` and `docs/FEATURES.md`.

- **The Hearth**: bog iron kept the Vikings in iron, smelted in Newfoundland a thousand years ago at North America's
  first known ironworks; before coke (1709) a charcoal furnace could clear a square kilometre of woodland a year; the
  Egyptian tomb painting's bellows workers rock from bag to bag and pull the empty one up by a string; 3,000-year-old
  wrecks off Israel held tin mined in Britain; Rome made its brass coins from zinc vapour soaked into copper; a
  snowblower's shear pin; Congress voted in 1906 to paint the Statue of Liberty until the public protested and
  engineers found the green was protecting the copper.
- **Bloom Iron and Steel**: bloomeries at about 1,200 °C, short of iron's 1,538; over two million tonnes of slag a
  year sold to farmers by 1906; the cutlers who refused crucible steel as too hard to work, then, alarmed by French
  knives made of it, tried to have its export banned; the first hot blast (1828) cutting the coal for a ton of iron by
  over a third; Bessemer's converter, patented 1856, blowing a charge in about twenty minutes.
- **Tar Spirit and Glass, Electricity, Electrolysis**: aspirin and saccharin found in coal tar; wood alcohol from
  charring wood until 1923; twenty tonnes of kelp to a tonne of ash; Bakelite made in 1907 to stand in for shellac, an
  insect resin; the lead-acid battery from 1859; sodium-sulfur cells at about 300 °C, first built by Ford for electric
  cars; nine nines as one stray atom in a billion; the first battery (1800), copper and zinc in brine, by the man the
  volt is named after; chlorine's Greek name and its weight against air.
- **Aluminium**: the Bayer process made for cotton dyers' mordant; the Washington Monument capped in aluminium (1884)
  when it cost as much as silver, two years before the process; over a tonne of red mud a tonne of alumina; glycol
  sold in the 1920s as permanent antifreeze because it didn't boil away.
- **Steel Furnace, Crude Oil, Liquid Air, Acids**: the first full-size polyethylene plant opening the day the Second
  World War began, squeezing harder than the sea's deepest; a diesel squeezing its air into a twentieth; Linde's three
  litres an hour in 1895; aluminium liquid oxygen tanks; guano from Peru, then Chilean saltpetre, before 1913; argon's
  "lazy" and its 1% of the air unnoticed until 1894; neon tubes from an air plant's leftovers, Paris 1910; most sulfur
  now from cleaning oil and gas, by a process of 1883; a thousandth of a second on the platinum gauze; the alchemists'
  book warning that gunpowder burnt hands, faces and the house down.
- **Titanium and the Moon**: titanium found in 1791 in black sand from a Cornish valley and first made pure in 1910;
  the first successful arc furnace for steel (1900), arcs now making over a quarter of the world's steel and most of
  America's; the Saturn V's first stage burning over 2,000 tonnes in two and a half minutes; the rocket equation of
  1810, nearly a century before anyone flew a plane; shadowed craters colder than Pluto; hydrogen boiling at -253 °C;
  armalcolite's ARM-AL-COL and its being found on Earth only later; Earth's air and magnetic field turning away the
  solar wind that brings helium-3.
- **Decor, Dyes and Off-Roading**: creosoted sleepers lasting thirty years or more; a 100,000-year-old ochre workshop
  in a South African cave; about a thousand tile patterns down the US Capitol's corridors; painters' verdigris from
  copper hung over soured wine since Roman times; aniline named from the Sanskrit for dark blue; "the mauve measles";
  India's indigo fields shrinking by more than four-fifths within 17 years of synthetic indigo; tappers working a few
  hundred trees a day; Goodyear dying in debt, 38 years before the tyre company that only took his name.

53 of 169 quests are reworded, from 7,864 words to 8,548. Keys, titles, subtitles, tasks, icons, places and
dependencies are untouched (compared quest by quest), so every quest id is as it was. `gen_quests.py`'s docstring
gains the rule. Each fact was checked against a source before it went in, among them Parks Canada on L'Anse aux
Meadows, the Metropolitan Museum on the Rekhmire tomb's bellows, Berger et al. (PLOS ONE 2019) on the Haifa tin
ingots, the National Park Service on the Washington Monument's cap and Hopewell Furnace's woodland, the Architect of
the Capitol on the Minton tiles, Henshilwood et al. (Science 2011) on Blombos Cave, NASA's Lunar Reconnaissance
Orbiter on the cold craters, the USGS on recovered sulfur and the FAO on rubber tapping. Left out as not sure enough:
Queen Victoria wearing mauve, the polyethylene plant's pressure as a figure (sources disagree, so it is set against
the deepest sea instead) and a count of lac insects to a pound of shellac.

One review round, Claude's own, re-reading every note against its source, found one fix: the ammonia quest named only
Peru's guano as what farms used before 1913, when Chilean saltpetre had taken over from it; both are named now.

**Checked** on 2026-12-07: `./gradlew build`: `esoterra-core-1.20.1-0.107.0.jar`, 10,544,069 bytes, SHA-256
`33045120…dd7152f9`, in `builds` with its zip, carrying book f825774df596143d; GameTests 762 of 762 plain and 762 of
762 with `-Pquests`, where FTB Quests loaded 15 chapters and 169 quests. `gen_quests.py` warns of nothing, and a
second run changed nothing. No quest mentions JEI or names any of the people 0.98.0 took out.

**Known gaps** (not to fix unless asked): the book wasn't opened in FTB Quests' own screen in a dev client, so its
look there is judged from the text and FTB Quests' load count. While building, maven.ithundxr.dev/mirror answered 502
for everything but Registrate; a local Gradle init script (not committed) limited it to Registrate for this build.

## 146. Placeable flint, and flint lying loose in shallow caves (0.108.0)

Taran asked on 2026-12-07 at 17:38 UTC: "Can you make flint placeable and have it generate in caves close to the
surface?" Read as: flint set down as a small block of its own that breaks back into flint, and the same block lying on
cave floors near the surface, so the first flint can come from the first cave as well as from gravel. Five cards went
to Taran at 17:43 UTC (look, depth, density, gravel, placing against knapping), and this is built on Claude's picks
while they wait. Built on main at 0.107.0 (1daca66b), the shared source.

- **The block**, `esoterra_core:loose_flint` (`flint/LooseFlintBlock`, registered in `FlintTools` with no item):
  `pieces` 1 to 4, `facing` (horizontal) and `waterlogged`; strength 0, stone sounds, no collision or occlusion,
  offset up to two pixels by where it lies, destroyed by pistons. It needs a sturdy top under it and drops when that
  goes (`updateShape` gives air, so `Level.destroyBlock` drops it and keeps any water). Its loot table gives a flint per
  lump (`set_count` by `pieces`, then `explosion_decay`); `asItem` and pick-block give flint. The outline is each
  count's boxes from the model, turned by `facing` as the blockstate turns the model (`SHAPES`, built in a static
  block); a schematicannon takes a flint per lump (Create's `SpecialBlockItemRequirement`).
- **Setting it down** (`flint/LooseFlint`, `mixin/ItemMixin`): a HEAD inject on `Item.useOn` sends vanilla flint to
  `LooseFlint.place`, which places as `BlockItem.place` does (a `BlockPlaceContext`, `canPlace`, `canSurvive`,
  `setBlock` with 11, the placed-block trigger, the place sound and game event, the stack shrunk unless creative).
  `ItemStack.useOn` runs it inside Forge's `onPlaceItemIntoWorld`, so block snapshots and `EntityPlaceEvent` apply as
  to any block item. `canBeReplaced` lets flint add a lump to loose flint under four. It faces the player setting it
  down, and keeps that facing as lumps are added. `Knapping` now steps aside for a sneaking player, so a sneaking click
  on stone falls through to vanilla, which skips the block's own use for a sneaking player holding something, and the
  flint goes down. A Deployer never sneaks: it knaps on stone and sets flint down anywhere else.
- **In caves** (`flint/LooseFlintFeature`, feature `esoterra_core:loose_flint`; its configured and placed feature, and
  a `forge:add_features` biome modifier on `#minecraft:is_overworld` at `underground_decoration`, from
  `tools/gen_early.py`): placed 16 times a chunk (`count`, `in_square`, `heightmap` `OCEAN_FLOOR_WG`, `biome`), so
  each origin is the first open block over the ground, before trees. The column under it is looked down from 4
  (`SHALLOWEST`) to 32 (`DEEPEST`) blocks for floors: air or a still water source over a block in
  `esoterra_core:loose_flint_ground` with a sturdy top. Each floor is kept by `share(depth)`: all of them to 16
  (`FULL_DEPTH`), then (33 - depth) / 17. One kept floor is picked for a lump, two a third of the time, and up to two
  more within two blocks (`SPREAD`), at the same height or one up or down, two lumps a quarter of the time; each turned
  at random, and waterlogged in water. The ground tag: `#minecraft:base_stone_overworld`, `#minecraft:dirt`,
  `#minecraft:sand`, `#minecraft:terracotta`, `#forge:gravel`, `#forge:ores`, sandstone, red sandstone, calcite,
  dripstone, clay, basalt, smooth basalt, blackstone, Create's asurine, crimsite, limestone, ochrum, scoria, scorchia
  and veridium, kimberlite, rock salt and `#esoterra_depths:cave_rock` (not required). Esoterra: Depths lists its Upper
  Caves biomes in `#minecraft:is_overworld` (checked in its 0.38.5 source), so they take the feature too.
- **How common** (card waiting; Claude's pick: enough for a first set in a short walk into most caves): counted on a
  dev server with `-Pcompanions`, seed 20261207, over the 225 chunks round spawn, by the dev-only `/flintcount
  <chunks>` (`src/gametest/.../FlintCount`, never in the jar). Eight tries a chunk gave 2.0 flint a chunk, about five to
  a hundred floor blocks near the top; sixteen give about ten to a hundred, roughly ten flint along thirty blocks of a
  three-wide passage. The final build, in a fresh world: 900 flint in 690 blocks, 4.0 a chunk, in 121 of the 225
  chunks; to every hundred cave floor blocks, 10.1 flint 4 to 8 blocks down (75 on 745), 10.7 at 9 to 16 (292 on
  2,729), 8.8 at 17 to 24 (376 on 4,285) and 2.7 at 25 to 32 (152 on 5,531). 410 of the 900 lie under water, in caves
  the aquifers flooded. 5 lie outside 4 to 32 by the ground as it ended up (lakes and the like came after).
- **The look**, in `gen_early.py`'s loose flint section: one 16x16 texture of dark glassy flint (darkest (62, 62, 70),
  about half the texture's mean) with a lighter ripple, and the pale chalky crust (206, 200, 186) a nodule wears, on
  corners only: crust down the middle of a side read as white stripes in the dev client. Four models, one per count;
  a lump is a body two pixels high with a smaller box on it off its middle and sometimes a small lump off one side,
  two of the four turned 22.5 degrees. Seen in a dev client on stone and grass and in two generated shallow caves
  (pictures in `builds/screenshots/0.108.0`).
- **Ponder**: the knapping scene (`FlintScenes.knapping`) shows two lumps lying loose after the gravel ("It also lies
  loose on cave floors a little way under the ground") and ends with two lumps set down on its stone by sneaking
  clicks ("Sneak to set flint down on stone instead. Anywhere else a click sets it down, up to four together"). Its
  schematic gains an air block over the stone: a scene sets blocks only within its schematic's blocks, and without it
  the flint on the stone never showed, which the Ponder audit's shots caught.
- **Quests**: Flint Tools now says "Flint turns up in gravel and lies loose in caves just under the ground. Knap it on
  any stone, ..." (book ce8d47092c9786e8).
- **Tests**: `LooseFlintTests`, seven new: flint goes down and stacks to four; it turns with its outline; flint knaps
  on stone unless sneaking; blocks still take their click (a crafting table, and a side click with nothing under);
  loose flint breaks into its flint and drops with its floor; the feature finds floors 4 to 32 under a built column,
  never on planks, and lays flint there; and overworld biomes carry the placed feature once, the nether none.
  `FlintTests.knappingStartsAgainOnAnotherBlock` now expects flint on dirt, planks, sand and gravel to be laid down,
  never struck.
- **Docs**: DESIGN.md (a section of its own), FEATURES.md (Flint tools, and a Loose flint paragraph) and README.md.

One review round, Claude's own, reading the whole diff: the first build turned each count's model at random by where it
lay (four models in the blockstate), which left the outline facing north for three in four; `facing` was added so the
outline turns with the lumps, with a GameTest. A schematicannon also took one flint whatever the count; now one per
lump.

**Checked** on 2026-12-07: `./gradlew build`: `esoterra-core-1.20.1-0.108.0.jar`, 10,563,362 bytes, SHA-256
`eeb12fac…fdcf2ad2b`, in `builds` with its zip; its refmap maps `ItemMixin`'s `useOn` to `m_6225_`. GameTests 769
of 769 plain, 777 of 777 with `-Pcompanions` and 769 of 769 with `-Pquests`, where FTB Quests loaded 15 chapters and
169 quests. The Ponder audit (`only=knapping`) played the scene to its end with no findings.

**Known gaps** (not to fix unless asked): Esoterra: Depths wasn't loaded in a dev run, so flint in its Upper Caves is
checked from its tags, not seen. The jar wasn't run on a real Forge server (the environment refuses the installer).
Chunks generated before 0.108.0 have no loose flint. On stone, adding to a pile takes a click on its lumps, or
sneaking, since a click on the stone beside them knaps.

## 147. Loose flint as one flat flake a block (0.108.1)

Taran answered the look card on 2026-12-07 at 20:27 UTC (the four others are still waiting): "One flat flake", "a
single flint flake lying flat on the ground, one per block", not Claude's pick of one to four lumps stacking like sea
pickles, which 0.108.0 built. Built on 0.108.0 (b26becb5, section 146), on its pull request.

- **The flake**, in `gen_early.py`'s loose flint section: one 16x16 texture drawn from a character map (`FLAKE`), a
  flake struck off a nodule seen from above, its ridge running from the butt (bottom left) to the tip and lit, with a
  glint on it, mid flint before the ridge and dark after it, its edge lit to the north and west and shaded to the south
  and east, and a little of the nodule's pale crust (182, 176, 162) left on the butt. The darkest flint is (52, 52, 59),
  about half the flake's mean. Where the map has no flake the texture is mid flint, which only its particles show. The
  model (`loose_flint.json`) is a box a pixel high for each of the flake's ten rows, so its edge is the flake's own and
  each side shows the edge pixels over it; a side the next row covers whole is left out. Rounder drafts (a pear, a
  kite and a fan) read as a bag or a rounded square; an angular chip read as flint.
- **The block**: `pieces` is gone, and with it adding a lump with flint (`canBeReplaced`), the schematicannon's flint
  per lump (Create's own requirement, `asItem`, now gives the one flint) and the loot table's counts (one flint, if it
  survives an explosion). `facing` stays: the blockstate turns the one model y 0, 90, 180 and 270 for north, east,
  south and west, and the outline is the flake's box, `FLAKE` = 4, 3 to 13, 13 facing north, a pixel high, turned with
  it. Flint used on a flake now passes: the place above has no sturdy floor.
- **In caves**: the feature lays a flake where it laid one or two lumps, and `LOOSE_FLINT_TRIES` goes from 16 to 21 to
  keep the flint a chunk about where it was. Counted as in section 146, in a fresh world (seed 20261207, `-Pcompanions`,
  the 225 chunks round spawn): 980 flakes, 4.36 a chunk (0.108.0: 4.0), in 133 chunks (121); to every hundred cave
  floor blocks 11.5 flint 4 to 8 down (113 on 985), 11.2 at 9 to 16 (359 on 3,206), 8.7 at 17 to 24 (334 on 3,820)
  and 3.0 at 25 to 32 (156 on 5,181); 480 under water; 18 outside 4 to 32 by the ground as it ended up.
- **The look**, seen in a dev client on stone and grass, from straight above in each facing (the drawing turned as the
  facing says), with its outline, and in two generated shallow caves (pictures in `builds/screenshots/0.108.1`). Its
  pixel-high stepped edge reads as a dropped flint item's does.
- **Ponder**: the knapping scene shows one flake on the cave floor and one set down on the stone by a sneaking click,
  and its last text ends "a flake a block" in place of "up to four together". The Ponder audit (`only=knapping`)
  played the scene to its end with no problems; its shots show both flakes.
- **Tests**: `LooseFlintTests.flintGoesDownAsOneFlake` (in place of stacking to four): a click lays a flake, a click
  on it passes and changes nothing. `looseFlintTurnsWithItsOutline` now reads the model's box from the jar and checks
  the outline is that box facing north and that box turned in the other three. The breaking test gives one flint and
  drops one with the floor; `FlintTests.knappingStartsAgainOnAnotherBlock` expects one flake and one flint used on each
  soft block. The dev-only `/flintcount` counts a flake a block.
- **Docs**: DESIGN.md (the look card answered, the numbers), FEATURES.md and README.md.

Review, Claude's own, over the diff: nothing found to fix. No `pieces`, `MAX_PIECES` or lump model is left (the
generator removed the four old models). Read through, not tested: a click on a flake under water passes as a dry one
does, since the flake under the spot above it is no floor; and 0.108.0's piles of lumps load as a single flake, since
the game skips a saved property a block no longer has. Main was still 1daca66b.

**Checked** on 2026-12-07: `./gradlew build`: `esoterra-core-1.20.1-0.108.1.jar`, 10,559,210 bytes, SHA-256
`068093d7…0868b39`, in `builds` with its zip.
GameTests 769 of 769 plain, 777 of 777 with `-Pcompanions` and 769 of 769 with `-Pquests`, where FTB Quests loaded 15
chapters and 169 quests.

**Known gaps** (not to fix unless asked): the four other cards (depth, how common, gravel, setting down against
knapping) are still built on Claude's picks. As in 0.108.0: Esoterra: Depths not loaded in a dev run, the jar not run on a real Forge server, and chunks
generated before 0.108.0 have no loose flint.
