# Developing Esoterra: Core

The mod's id is `esoterra_core` (`mcremix` before 0.95.0); its Java code stays in the package `com.mcremix`.

## Building

Needs JDK 17 (Gradle downloads one through the foojay toolchain resolver if none is installed) and network access to:

- `services.gradle.org` and `plugins.gradle.org` (Gradle and its plugins)
- `maven.neoforged.net`, `maven.minecraftforge.net` (ModDevGradle and Forge)
- `piston-meta.mojang.com`, `piston-data.mojang.com`, `libraries.minecraft.net`, `resources.download.minecraft.net`
  (Minecraft itself)
- `maven.parchmentmc.org` (parameter names)
- `maven.createmod.net` (Create, Ponder, Flywheel), `maven.ithundxr.dev` (Registrate), `maven.blamejared.com` (JEI)
- `repo.maven.apache.org` (Maven Central), `api.foojay.io` (JDK download, only if no JDK 17 is installed)
- `api.modrinth.com` (Create: Power Grid, Architectury API and Applied Energistics 2, which the mod compiles against, and the
  companion mods with `-Pcompanions`)
- `maven.ftb.dev` (FTB Quests, FTB Library and FTB Teams, only with `-Pquests`)

```
./gradlew build          # the jar, build/libs/esoterra-core-1.20.1-<version>.jar
./gradlew runClient      # dev client with Create, Ponder, Flywheel, Power Grid and JEI
./gradlew runServer
./gradlew runGameTestServer   # the GameTests in src/gametest; -Pcompanions also loads IW, Better Combat
                              # and Jade (runClient takes -Pcompanions too)
./gradlew runClient -Pquests  # also loads FTB Quests, to see the quest book (/ftbquests open_book)
./gradlew runClient -Pae2     # also loads Applied Energistics 2, and GuideME, which it won't load without;
                              # runServer and runGameTestServer take -Pae2 and -Pquests too, in any mix
./gradlew runClient -PjoinServer=localhost -PponderAudit=check,shots,quit
                              # with runServer up: plays every Ponder scene, checks its blocks and text keys,
                              # and shoots it at 1280x720 into run/ponder-audit (tools/ponder_sheets.py lays
                              # the shots out); only=<scene id> for one scene; with shots, film=<from>-<to>
                              # shoots every tick from one to the other instead of the keyframes
./gradlew runClient -Pembeddium   # also loads Embeddium, as Oculus players have it
```

If `create_version=6.0.8-+` in `gradle.properties` does not resolve, set it to `6.0.7-281`.

## Branches and releases

`main` is the version players have: it moves only on a release, and each release is tagged `v<version>`. Work lands
on `dev` first.

- New work branches from `dev`, and its pull request merges into `dev`. A build takes the version above the last
  build's (`mod_version` in `gradle.properties`), with a section in `docs/BUILD_NOTES.md` and `docs/TEST_REPORT.md`; a
  change to only tools, GameTests or docs takes none.
- A release moves `main` forward to the `dev` commit the published jar was built from, and tags it.
  `python3 tools/release.py 0.116.0` shows what releasing 0.116.0 would do and lists the pull requests since the last
  release, for the release notes; `--go` does it. It takes the newest `dev` commit at that version (docs merged after
  the build go with it), only ever fast-forwards `main`, and stops, changing nothing, when the version is already
  tagged or not above the last release's.
- A fix that can't wait for the next release branches from `main` and merges into `main`, with a fourth number on the
  version it fixes (0.116.0 fixed is 0.116.0.1). `python3 tools/release.py 0.116.0.1 --go` tags it; then `main` is
  merged into `dev`, keeping `dev`'s own `mod_version`, so `dev` has the fix and the next release fast-forwards again.
- `tools/quicktest.py` and `tools/look_preview.py` count a branch's changes from where it left `dev`, or `main` for a
  fix.

## Testing only what a change touches

Every GameTest takes about three and a half minutes in the cloud (four cores). A change to one system needs only that
system's tests, and a texture or model change often needs no game at all:

```
python3 tools/quicktest.py                 # the GameTests this branch's changes touch, run, with why each was picked
python3 tools/quicktest.py --plan          # only the pick
python3 tools/quicktest.py --tests 'Kiln*' FlintTests.flintKnaps   # these tests
./gradlew runGameTestServer -Pgametests=KilnTests,Crucible*        # the same filter, by hand
python3 tools/look_preview.py              # the textures, models and block states this branch changed, on their
                                           # blocks and items, drawn in 3D into build/look-preview/
python3 tools/look_preview.py kiln arc_furnace --textures 'block/kiln_*'
```

- `-Pgametests=` takes simple class names, `Class.method` and globs, comma separated. `QuickTests` (src/gametest)
  registers only those, with their classes' `@BeforeBatch` and `@AfterBatch` methods, and logs how many it found;
  none found fails the run. The tests stand on other spots of the test grid than in a whole run, so one that depends
  on its spot (RuinTests across chunk seams) can differ: the whole runs still go before a build is handed over.
- `-PgametestDir=run/gametest2` keeps a run's world in another folder, so two runs with different mods can go side by side.
  Start the second once the first's server is up, as Gradle writes the start files of both to the same place.
- `quicktest.py` picks a GameTest class that changed, that names a changed helper of src/gametest, that names a
  changed class of the mod or another class of its package (read from the compiled classes, or from the sources
  before a compile), or that names a changed resource by path or id. It lists the changed files no GameTest names
  (client code, Ponder scenes, art), says when a picked class needs `--companions`, `--quests` or `--ae2`, and when
  `tools/gen_assets.py` or what it writes changed, runs the generator in a scratch copy beside the tests and lists
  every file it would write differently. The server's log is kept in `build/quicktest/last-run.log`. A class or two take
  a minute to a minute and a half, every test about 200 s; `--warm` keeps a Gradle daemon for about 15 s less a run.
- `look_preview.py` draws each block from the south-east and the north-west as the game bakes its model (its
  rotations, UVs, face shading and cutout), a glowing part in the dark as well, and every texture its faces draw large
  with its pixel grid, in a second or two. Create's, Forge's and Minecraft's models and textures come from their jars
  in Gradle's caches, and the metal pipes, pumps and tanks (Create's models, their sprites swapped in
  `FluidPartModels`) are drawn in their own textures. Not drawn: uvlock, connected textures, block entity renderers
  and Flywheel visuals; check those on display stands in a dev client.

## Generated resources

Textures, models, blockstates, lang, loot tables, tags, recipes and Ponder schematics are written by
`tools/gen_assets.py` (needs Python 3 and Pillow). The script owns `src/main/resources/assets/esoterra_core` and
`src/main/resources/data` and wipes them each run, so change the script rather than the files. Near the end it runs
`tools/gen_colours.py`, which writes the new colours' files from vanilla's and Create's purple ones (Create's dyed
blocks under `assets/create` and `data/create`, bed and shulker box textures under `assets/minecraft`); it reads the
Minecraft, Forge and Create jars `gradle.properties` names from Gradle's caches, so run `./gradlew compileJava` once
before it. Ponder text is read
straight from the `*Scenes.java` classes, so after editing scene text, rerun it:

```
python3 -m pip install pillow
python3 tools/gen_assets.py
```

Textures not yet redrawn by hand (below) are drawn procedurally. The shaft and cog textures only reuse the shape of Create's UV layout
(`tools/uv_masks.json`) so they fit Create's models, which are referenced as parents, and the gearbox, clutch and
gearshift casings are drawn from scratch to fit Create's models of them. The brass, iron, steel and aluminium
pipes (their windowed pipes from Create's glass pipe), pumps and tanks, and the weathered copper and rusted iron ones, are Create's own copper textures recoloured: they are kept as palettes in
`tools/create_fluid_textures.json` (Create is MIT licensed). The electric pumps and the sodium-sulfur and lead-acid
batteries are Power Grid's own pump and Battery recoloured, kept the same way in `tools/powergrid_textures.json` (Create: Power
Grid is Apache-2.0 licensed). Exposed and weathered iron and exposed steel are drawn clean, then rusted in patches
(`rust_patches` in `gen_assets.py`). The metal blocks are drawn by hand as each metal is worked
(`tools/art_metal_blocks.py`), most of the ores' items pixel by pixel (`tools/gen_ore_items.py`), as are the
cokes, the iron bloom, slag, bauxite, rutile, the briquettes, titanium sponge and silicon
(`tools/gen_ingredient_items.py`), and the chemicals' items and the new colours' dyes shaded as vanilla shades its
items (`tools/gen_chem_items.py`). The Iron, Steel, Aluminium and Titanium Casings, and so the faces of everything
built on them, are drawn as Create draws its casings, each metal in one of three designs (`tools/gen_casings.py`;
`CASING_DESIGNS` in gen_assets says which). The steel column and its condenser (`tools/gen_column.py`) are drawn as
0.102.0 drew them in clean patches, their sides shaded round, and the vapour line takes the Steel Pipe's texture; the
aluminium column (`tools/gen_air_art.py`) is shaded in its casing's palette (`gen_casings.tone`), and the blast
furnace's steel (`tools/gen_blast_furnace.py`) is the Steel Casing's palette in the column's clean patches. The blast
furnace's bosh, stack rings, top and stoves are smooth OBJ shapes from `tools/gen_obj.py`: a `Revolved` may write
only some of its flats (`flats`), so a shape in two materials is two of them (the rings' stone and casing), and either
shows one flat's drawing on every flat (`FACET`) or goes once round the shape (`WRAP`, the stove's body);
`write(above, below)` cuts a tall shape into a block's worth. Their shading is baked into the mesh, so a blockstate never turns them: the rings take a model for each
course of the stack (`BlastFurnaceSectionBlock.COURSE`), and each layer of a stove's body is drawn, unturned, by the
block at its north-west corner. Each molten metal's still and flowing textures are drawn in its own
colours (`tools/gen_molten.py`), the hot metals glowing and those that melt low shining like liquid silver. The
chemical works' other liquids and gases are drawn as what they are (`tools/gen_fluids.py`): thin ones clear, oils and
tars glossy, cloudy ones milky, the melts glowing, the cryogenic ones boiling and the gases a haze, and crude oil, which
generates in pools, black in small even ripples that tile without lines; salt, warm and cold water use vanilla's water
textures, tinted. The creosote
wood, black sand and gold quartz start from a vanilla, Create or Power Grid texture of the same kind, moved to the
material's colour by `gen_colours.restyle`. The cementation pack and bronze mix are tubs of clay heaped with what goes
into them (`clay_pack_texture`).

What glows under a UV Lamp is drawn by `tools/gen_uv.py` (`glows`): beside any block's or item's texture, a picture of
the light it gives off at `textures/block/uv/<namespace>/<path>.png`, clear where it stays dark. `save_glow` writes one,
and nothing in Java names them (`UvGlow` finds them as the textures are stitched), so to make another mineral glow, add
its picture there. An ore that hides in plain stone is a `Mineral` that `hidden()` names, with its glow under
`textures/block/uv/hidden`.

The decorative blocks (catwalks to argon tubes) are written by `tools/gen_decor.py`, which `gen_assets.py` runs last,
after `gen_colours.py`, adding its lines to the lang file and tags written before it.

The periodic table, as the tools see it, is `tools/elements.py`: each element's number, symbol and name, its place on
the table (`grid`, for the quest book) and `WHAT`, what in the game is that element on its own. `tools/gen_elements.py`
writes from it the element tags (`esoterra_core:elements/<name>`, items and fluids, buckets and flowing fluids
included, and `esoterra_core:elements` holding them all) and every element's name, and checks that Java's table
(`com.mcremix.element.PeriodicTable`: shells, colours, families) names the same 118 in the same places. An item shows
its element's Bohr model by joining its tag: add it to `WHAT` and rerun the generator.

The FTB Quests book is written by `tools/gen_quests.py` into `src/main/resources/esoterra_core_questbook` (outside what
`gen_assets.py` wipes), with the book as data in the script: change the script and run `python3 tools/gen_quests.py`.
Quest ids come from each quest's key, so keep keys as they are or players lose that quest's progress. What only some
games have goes in a folder of its own beside the book, which `compat/QuestBook` adds where it belongs: what a quest says
where Depths' element caves are (`caves()`, `with_element_caves`), and Applied Energistics' chapter (`energistics=True`,
`with_energistics`).

Applied Energistics is one of those mods. What it takes from this one is written by `tools/gen_energistics.py` (its recipes
changed under `data/ae2`, the ones added, each asking for the mod first, and the Energy Acceptor), which calls the rest:
`gen_energistics_chips.py` (the three processors, from crystal to case), `gen_energistics_colours.py` (its cables and paint in
the new colours) and `gen_energistics_ponder.py` (its Ponder schematics). `art_energistics.py` draws the pictures of all of it. Its
items and block are registered only beside that mod (`registry/ModEnergistics`), so a tag that is read in every game must name them
with `"required": false`: a tag with one missing thing in it is dropped whole.

`src/main/resources/resourcepacks/energistics` is written by hand and wiped by nothing: a few lines of that mod's words that would be
wrong here. They can't go under `assets/ae2`, because where two mods hold the same file or the same line of a language, Forge gives the
client the one from the mod loaded first, which is theirs, so `client/EnergisticsPack` lays that folder over both as a pack of its own.

What a recipe can't take out or change, a mixin does (`mixin/AEColorMixin`, `CableBusBlockMixin`, `SpatialIOPort...` and their like). Those
that only change what is shown or what a tool does are `require = 0`, so a later version of that mod that has moved something still
starts. Things done without are listed in `energistics/Retired`, and `EnergisticsTests` fails if anything still makes, asks for or
sells one of them, if a recipe is left with no source, or if a thing its guide had a page on is in no Ponder scene.

### Hand-drawn textures

Since 0.109.0 textures are redrawn by hand, a family at a time, starting with the noisiest (Taran, 9 Dec 2026: draw
Core's textures the way Esoterra: Depths draws its own). Each one is typed as a grid of letters, one letter a pixel,
with a palette for the letters, in a drawing file `tools/art_*.py` (`tools/art_workshop.py`: the Furnace's lining and
fire bed, the Bellows, the stone anvils, the crucibles and their frame, and the rough metals; `tools/art_kinetic.py`:
copper's shafts, cogs, gearboxes, clutches, gearshifts, chain drives and brackets; `tools/art_metals.py`: the same parts
in iron, steel, aluminium, titanium and brass).
`tools/hand_drawn.py` turns grids into images, holds the rules a drawing keeps (its docstring lists them) and checks
the first three on every texture it writes: no random shades or flecks, at most 16 colours on a 16 x 16 face, and at
most a quarter of its pixels standing alone. `gen_assets.py` imports the drawing files and calls `hand_drawn.save()`.
What to draw, and how it should look beside Create's and vanilla's (the theme, the machine faces, items as specimens,
heat, wear, colour and the numbers to measure a texture against), is in `docs/VISUAL_STYLE.md`.

- A palette starts from the vanilla or Create texture nearest the material:
  `python3 tools/hand_drawn.py vanilla block/furnace_side create:block/andesite_casing` prints one as a grid with its
  colours. Shapes are lit from the upper left; faces that tile wrap; a family is one grid in many palettes (the rough
  metals are one drawing in thirteen metals' colours).
- `python3 tools/look_preview.py` draws the textures this branch changed on every block and item that shows them, in
  3D, without starting the game (see "Testing only what a change touches").
- `python3 tools/sheet.py OUT.png block/kiln_embers ...` draws textures large and tiled three by three, so seams and
  repeats show; `--before dev OUT.png names` puts the old texture beside the new; `--options GROUP OUT.png` draws the
  looks still open on one of Taran's cards (a drawing file's `OPTIONS`), so the answer is a word away.
- Check a redrawn texture in game on its block, shaders off, before it ships.
- Copper's kinetic parts (`tools/art_kinetic.py`, 0.110.0) are one grid a part in four palettes. Letters a to h are
  the metal, A to H the same shades in a patch; two hand-typed masks a grid put the patches, EARLY (exposed copper's
  patina) and LATE (weathered copper's last copper), and `weather()` writes them in. Copper machines take their shades
  from the same palettes (`machine_shades`, read by `gen_assets.casing_shades`).
- The other metals' kinetic parts (`tools/art_metals.py`, 0.111.0) keep the casing designs of `gen_casings.py`: each
  design is typed in pieces (a panel grid that tiles, a corner head, its letters' places along the metal's palette)
  and laid out by `gen_casings.Layout` for every connected tile, so `gen_assets.casing_texture` asks `art_metals.casing`
  for every face of these casings, and their connected sheets, slotted sides, Pressurizer faces and machine shades
  follow. Copper's grids are laid in through `COPPER` (its a to h to these letters); patches go where copper's masks
  put its patina. A design draws in 8 letters and everything on it snaps to them, which keeps a face to 16 colours.
- Create's models show some faces' textures on their sides or upside down (its own textures are lit evenly), which a
  drawing lit from the upper left shows as light from below. A part whose casing stands still and whose model does
  this takes upright models instead: `gen_assets.baked_model` builds Create's elements already turned for each way the
  part lies, every face mapped upright, and names the texture each face shows by what runs across it
  (`upright_chain_drive`, `upright_gearshift`; Create's elements are kept in `tools/create_chain_drive_models.json`).
  A drawing turned over on its diagonal (`art_kinetic.turned`) keeps its light on the upper left, so one that runs
  up and down is its twin turned; anything else (a chain running out to the left) is drawn as its own grid. Every
  metal's chain drives, clutches and gearshifts are drawn so since 0.111.0 (`gen_assets.upright_look`: copper, the
  art_metals looks and brass); a look drawn by hand later goes in `upright_look` with its turned drawings. Gearboxes
  and encased shafts keep Create's models with `uvlock`, which keeps their faces upright already.

## Layout

```
src/main/java/com/mcremix/
  heat/         HeatLevel scale, HeatSources (what counts as hot underneath), BellowsTarget
  kiln/         The Furnace (the kiln in code): block, block entity, firing recipe type, fuels, furnace lockout
  bellows/      Bellows block and block entity (what it blows into and why)
  item/         Coal coke, iron bloom (and anvil hammering), slag
  smithing/     Stone anvil
  machines/     Machine tiers: the copper, iron, steel and aluminium machines, casing swaps, fitting bits and blades
  drilling/     Drill bits and the tiered drill
  sawing/       Saw blades and the tiered saw
  movers/       Wooden bearings, pistons, poles, gantries and rope pulleys
  fluids/       Fluid heat and part ratings, overheating, brass, iron, steel and aluminium pipes, pumps and
                tanks, copper patina and iron rust, rusted iron leaking, steel pressure boilers, molten metal, rough metal and spills, the chemicals (coal tar to
                hydrogen, glycol and coolant), salt water from the sea and cold water where it snows, the chlorine
                cloud, solvent vapour, sour gas, fuel gas and sulfur dioxide, crude oil and its cuts, the steel column's hot cuts, and warm water and hot coolant poured out
                turning to water and coolant
  crucible/     The crucible, its melting and alloying recipes, and sand molds
  lab/          The glass lab: lab glass, the still's pieces, the bench glassware and basin reflux
  column/       The steel fractionating column, where its cuts go, and the steel condenser and its vapour line
  oil/          Oil pockets and the diesel engine
  energistics/  Applied Energistics, where it is installed: whether it's there (every other place asks here), its sky
                stone, its Meteorite Compass and its villager's trades (its meteorites are moon/SkyStoneMeteorite), the
                Energy Acceptor on Power Grid's wires, its cables' new colours, how a Spatial IO Port saves up, and what of
                it is done without
  electrolysis/ The Electrolyser and Carbon Electrodes, vats, settling and electrolysis recipes, and gases let loose
  heatsink/     The aluminium heat sink and its share of Power Grid's heat model
  cooling/      Water coolers, radiator panels and what each works with
  decor/        Steel catwalks, catwalk stairs, railings and caged ladders, creosote timber and posts, argon tubes
  kinetics/     Shaft, cog, gearbox, clutch, gearshift and chain drive materials, supports, brackets and
                casings, speed/load limits, friction heat and melting aluminium, and how copper and iron weather,
                whichever mod adds them
  village/      Empty and ruined villages, no breeding, village loot filter
  colour/       The sixteen new colours, their blocks and items, and what joins them to vanilla's and Create's
  compat/       Immersive Weathering soot, Power Grid heater temperatures (looked up at runtime, no compile dependency),
                JEI tabs (compiled against JEI's API, loaded only when JEI is installed), and installing the quest
                book for FTB Quests (plain files, no compile dependency)
  ores/         The real minerals, their ore blocks in every rock, and the ore bodies laid out by geology
  uv/           The UV Lamp, how far and through what its light goes, and mineral crusts (client/uv draws the light)
  metals/       Bronze tools (tin, lead, bronze and solder themselves are in registry/ModMetals)
  battery/      The sodium-sulfur and lead-acid batteries
  rocket/       The rocket's sections and stack, its stages, sums, checks and flight, its landing, and its exhaust
  fusion/       The fusion heater, which boils a boiler on helium-3
  moon/         The moon: its terrain, regolith, gravity, air, fire and backtank filling
  ponder/       Ponder scenes and plugin
  client/       Renderers, Flywheel visuals, partial models, bellows particles and sounds, the moon's sky and air bar,
                and the rocket's count, landing instruments and smoke
  mixin/        Kinetic limits, cold furnaces, the heat basins read, fitted bits and blades, Create taking machine
                tiers and wooden movers for its own and drawing them, the drill and
                saw goggle lines, the random tick every block's weathering passes through, and the hooks into Create's
                pipes, tanks, boilers and whistles, and basins settling, tanks holding a vat, open pipe ends letting
                gas go, Power Grid's fans cooling the support they blow on, the new colours joining vanilla's
                dye colours (and the places vanilla counts sixteen), and Applied Energistics' cable colours, guide,
                Color Applicator and Spatial IO Port
src/gametest/   GameTests for the gameplay checklist (never packaged into the jar)
docs/           FEATURES.md (the full guide), DESIGN.md (the plan), BUILD_NOTES.md (what to check on the first
                compile, and each version's notes), TEST_REPORT.md, DEVELOPING.md (this file)
tools/          gen_assets.py, the UV masks it uses and Create's fluid textures it recolours, gen_colours.py and
                gen_decor.py, gen_energistics.py and its three helpers (Applied Energistics) and gen_quests.py (the
                quest book);
                hand_drawn.py, sheet.py and the art_*.py drawings;
                quicktest.py (the GameTests a change touches) and look_preview.py (models drawn without the game)
```
