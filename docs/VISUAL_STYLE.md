# Visual style

How Esoterra: Core's textures and models should look, so that each new or redrawn one fits the rest of the mod, fits
Create, and looks like the real thing it is. Taran asked for it on 14 Dec 2026: "I want machines to look cool, be
technically accurate enough, and for everything to fit with Create. My favorite textures so far are the ores,
especially the items." [DEVELOPING.md](DEVELOPING.md#hand-drawn-textures) says how a texture is typed (letters, a
palette, `tools/hand_drawn.py`'s rules); this file says what to draw. The choices behind it were put to Taran on eight
cards, logged under [Decisions](#decisions) at the end.

## The theme

**Create's workshop grown into heavy industry.** A machine is the real machine an engineer would know, drawn in
Create's language: framed faces lit from the upper left, a dark gap inside the frame, a sunken panel, and on the panel
the one working part the machine is for (a fire behind glass, a coil, a stack of cells, a wheel) with the fittings
that part needs (the flange that holds the glass, the bolts through the flange, the pipe that feeds it). Colour comes
from what things are made of and from the working part, never from paint. Wear goes only where something caused it.
Items are specimens: the thing itself as it would sit in the hand, every mineral its own drawing, every family of made
things one drawing in each of its materials.

Six things every texture is held to:

1. **It is the real thing.** Its shape, parts and materials are the real ones, simplified; nothing is invented to
   decorate.
2. **It speaks Create.** Frames, bevels, a dark gap, sunken panels, fasteners with shadows, light from the upper left.
3. **It is clean.** Few colours and few marks, no noise, nothing near-black; detail goes where it says something.
4. **It has depth.** Clean is not flat: a panel in bands of light, a frame standing up from it, a working part that
   casts a shadow.
5. **It has one thing to look at.** One working part a face, with its fittings; the rest stays quiet.
6. **It fits Minecraft.** Block-sized steps, eight-sided rather than round, no domes, spheres or big plain faces.

## What the ore items get right

![The ore items](visual-style/ore-items.png)

Taran's favourites, drawn in `tools/gen_ore_items.py`. What they do, every item should:

- **The mineral's real habit.** A slab of banded iron, steel-grey hematite between bands of red jasper; a brassy
  pyrite cube in a crumb of marl; galena's lead-grey cubes grown together; cassiterite's stubby pointed crystals;
  sphalerite's resinous tetrahedra; magnetite's two octahedra. The outline alone says what it is.
- **Lit like a block.** Every crystal face is a plane in the light: its top lit, its left in the middle, its right in
  shadow. Each patch of one colour is shaded in three tones `STEP` 0.10 OKLab lightness apart, its lit 30% and its far
  30% along the light (`SPLIT`); a pixel on a lit edge steps a tone up, one on a shadowed edge a tone down. Flat
  crystal faces (pyrite's, galena's) keep one tone and only the edge steps.
- **A tinted outline.** The outline is the colour beside it darkened: 0.45 of its luma on the top and left, 0.36 on
  the bottom and right (`OUTLINE`), 0.5 in a crevice, never below OKLab L 0.20, about luma 22 (`FLOOR`). It is never
  black and never one grey all round.
- **A glint.** One to three near-white pixels on the lit corner, and only on what shines.
- **A story colour.** A second material that says where it came from: the marl under the pyrite, the jasper in the
  hematite, chalcopyrite's peacock tarnish, the copper red under the matte's beads.

They are punchier than vanilla's items, and that is part of why they read so well (measured on twelve of each):

| | sd/mean of luma | darkest 2% / mean | colours |
|---|---|---|---|
| The ore items | 0.46 to 0.88 | 0.13 to 0.39 | 9 to 32 |
| Vanilla's items | 0.26 to 0.61 | 0.24 to 0.55 | 7 to 16 |
| Create's items | 0.35 to 0.56 | 0.34 to 0.55 | 8 to 16 |

Items may be this strong. Block faces may not (see [Numbers to check](#numbers-to-check)).

## Items

**Minerals, ores and raw stuff: specimens.** Every mineral is its own drawing of its real habit, shaded as the ore
items are (rows in `gen_ore_items.ART`, its shading in `SHADE`). Draw a specimen, not a heap: one to three crystals,
one broken lump or, for what comes out of sand, a few big grains, filling the slot, with the host rock or the tarnish
as the story colour. For the minerals still drawn as recoloured heaps ([below](#what-most-needs-redoing)):

| Mineral | Draw | Story colour |
|---|---|---|
| Barite | heavy white tabular blades stacked edge to edge, a cockscomb | a honey cast on some blades |
| Celestine | pale sky-blue tabular blades | the grey of the vein beside them |
| Sylvite | cubes, salmon-red to clear | white halite |
| Calaverite | brassy blades, striated along their length | milky vein quartz |
| Arsenopyrite | silver-white prisms, rhombic in section, striated | milky vein quartz |
| Cinnabar | vermilion rhombohedra | a white crust of dolomite or quartz |
| Native bismuth | a silver-pink grain, blocky | blue and gold tarnish on its shaded side |
| Spodumene | one long flattened prism, pale sage, deeply striated | white feldspar |
| Lepidolite | a book of lilac mica sheets, edge-on | a pearly glint on the top sheet |
| Pollucite | a glassy white lump with a curved break | a faint pink cast |
| Molybdenite | a soft hexagonal book of lead-grey flakes, faintly blue | white quartz |
| Wolframite | black-brown blades with a metallic face | white quartz |
| Chromite | black grains with a brown cast and a metallic shine | green serpentine |
| Pentlandite | a bronze-yellow lump | darker bronze pyrrhotite through it |
| Monazite | a few heavy-sand grains, honey to red-brown, resinous | a pale quartz grain |
| Xenotime | heavy-sand grains, pointed prisms, a duller yellow-brown | a pale quartz grain |
| Columbite | stubby prisms, dark grey (not black) with a bluish tarnish | a pale quartz grain |
| Iodine | violet-black plates with a metallic shine | the coil condenser's glass they set on |

![Two minerals redrawn as specimens](visual-style/specimen-drafts.png)

*Two drafts (not in the mod) made for the cards: molybdenite and cinnabar as specimens beside how they are drawn now.*

**Made things: one drawing a family.** Ingots, nuggets, sheets, plates, rods, wires and parts that come in several
metals are one drawing recoloured letter by letter (`hand_drawn` rule 8), as vanilla's ingots share one silhouette.
That is not the recoloured copy Taran turned down for the ores: a family is one object in different materials, and
each metal brings its own palette and shine from its block (steel dark and cool, aluminium bright, titanium a warm
grey, lead blue-grey, copper and brass in Create's colours). A one-off part is drawn as itself.

**Chemicals and powders** keep `tools/gen_chem_items.py`'s rules: vanilla's heap for powders, every white its own,
crystals as the crystals each forms, tones 0.075 apart, shadows a little cooler and lights a little warmer.

**Parts and tools** are the real part in its material, with the same tinted outline: a saw blade is a steel disc with
set teeth and a bore, a drill bit a fluted twist, a bushing a turned collar.

## Block faces

### Surfaces: quiet

Stone, bricks, wood, ore blocks, metal blocks and whatever else a wall is built of stay as quiet as vanilla's: marks
darkened as a share of the surface's own lightness (never a fixed dark grey), soft fades, few marks, nothing
near-black. Anything that covers big areas has four looks so it doesn't read as a grid (the ores, weathered metal).
The Fire Bricks show the recipe: vanilla's brick relief, a lit top a little uneven, faces mottled in soft 2 to 4 px
shadows a step darker, no two bricks alike.

### Framed faces: Create's depth

![A machine face taken apart](visual-style/face-anatomy.png)

Casings, machines and anything Create would frame are drawn as Create's casings are, from the outside in:

1. an **outer line** in a mid tone of the metal, not black;
2. a **bevel** that catches the light, brightest along the top and left (Create's andesite frame is 1.85 times as
   light as its panel at the top, 1.4 times at the bottom);
3. a **dark gap** inside it, 0.6 to 0.78 of the panel's lightness, so the frame stands up;
4. a **sunken panel** in three bands along the light, with grain or relief;
5. the **working part** and its **fittings** on the panel, each lit from the upper left, each casting its shadow down
   and to the right.

Fasteners are domed 2 x 2 heads (a bright pixel, two mid, a dark one) with a cast shadow; a lone bright pixel reads as
a dot, except on a look drawn in flat bands, where 1 px rivets belong (the steel column). Where shadows overlap they
stop at luma 26 (`art_metals.DARKEST`); a hole may go to about 22 (`art_metals.HOLE`).

`hand_drawn`'s limits still hold (at most 16 colours on a face, most 5 to 10; at most a quarter of the pixels alone),
but they are a ceiling, not the look. The machines drawn for the element goal kept them and came out flat: 2 to 12
colours, up to nine tenths of a face one colour, parts drawn as icons. Clean is not flat.

### Round things

Pipes, tanks, columns and drums are shaded in three to five flat bands across their width, the lit band left of the
middle and the far edge darkest; never a gradient, never dithered. A tall body is broken by hoops, flanges or courses
at its joints (a hoop on every block reads as a stack of barrels). Prefer eight sides to round: see
[Multiblocks and shapes](#multiblocks-and-shapes).

### Crystals: built, not crossed

Crystals growing on a block (the crystal pockets' since 0.170.0: `tools/shape_pockets.py`, `tools/art_pockets.py`) are solid
boxes, not two crossed pictures: each a prism with the point, the edge or the flat end its mineral has, upright or leaning by
22.5 or 45 degrees, so that a silhouette alone tells swords from roses from leaves.

- **At the game's own grain.** A pixel of the sheet is a pixel of the model, however long the crystal is.
- **Seven tones a mineral**, darkest first, the last its glint. A face is lit down its left edge and shaded down its right, one
  turned from the light starts two tones darker, and all of them darken a tone toward the rock.
- **Three sizes**: a crust, a cluster, and big ones that reach out of their block. Few and big reads better than many and thin.
- **A second mineral beside it**, as a specimen has: clear quartz, or the purple fluorite under calaverite's gold.
- **A stain is a film**, thick in few places: its own colour there, and more and more of the rock's as it thins.

## Machines

### The working part on show

Every machine's main face shows what it does, drawn as the real part: a furnace its fire through a sight glass or a
door, a pump its volute, a motor its fins and terminal box, a coil its copper windings, a battery its cells and
terminals, an electrolyser its electrodes, a magnet its yoke and windings, an accelerator its beam pipe and the
magnets round it. Create does the same: the press shows its head, the mixer its whisk, the fan its propeller behind a
grate. Pick the one part that says it, put it on the face a player sees first, and keep the other faces quieter: a side
shows what goes in or comes out, the top what is serviced from above.

Gauges and lamps are not decoration: a gauge sits where a pressure or a level is worth reading, one a machine at most,
and a lamp where something is switched on. Pipes run where something flows, not over the outside for show.

### Fittings, each with a job

- **Flange and bolts**: where two things join or a cover is held on. Bolts in even numbers (4, 6 or 8), evenly round.
  Vacuum flanges have many small bolts close together (a cyclotron's, a turbo pump's).
- **Sight glass**: a thick rim bolted through a flange, the glass with one small glint, onto something worth seeing.
- **Handwheel**: on a valve, on a pipe; its rim worn bright where hands go.
- **Louvres and grilles**: where air goes in or out (fans, coolers, transformers).
- **Fins**: where heat leaves (radiators, heat sinks, motors), in aluminium or copper.
- **Hatches and manways**: rounded, hinged and dogged, on vessels a person would climb into.
- **Insulators**: white porcelain or black Bakelite, ribbed, wherever a live conductor passes through metal; the higher
  the voltage, the bigger.
- **Terminals**: copper or brass studs with a nut; cables come in through a gland.
- **Pipe stubs**: flanged, the size of the pipe that joins them.

### Technically accurate enough

- A block is a metre, so a pixel is about 6 cm. Fittings smaller than that are drawn a pixel or two big, as Create
  draws them, but their number and spacing stay believable: one flange's bolts, not a field of rivets.
- Materials do their real jobs: conductors and windings copper, insulation porcelain or Bakelite, furnace linings fire
  brick, hot shells lined or lagged, vacuum and chemical vessels steel or glass, seals copper or rubber.
- Hot parts glow in the real colours of heat ([Heat and light](#heat-and-light)); cold parts frost.
- Moving parts show how they move, in Create's way: shafts run into the casing, cogs mesh, a crank or piston is seen to
  turn or stroke.
- When in doubt, find a photograph or a cutaway of the real machine and draw what is there, simplified.

### Multiblocks and shapes

A formed multiblock looks like the blocks it is built of, each face painted as the block built there, with good
shading and details (Taran on the blast furnace and the Arc Furnace). Its outline is the real thing's in block-sized
steps: eight-sided rather than round, tapering ring by ring, a cone where the real thing has one, otherwise a flat top.
No domes, no spheres, no large flat-textured surfaces (Taran, 9 Dec 2026): break a big face into courses, panels,
seams and bands. Look at it from a corner in a dev client.

## Heat and light

The glow is inside: a fire, embers, a melt, a filament. It shows through openings (a sight glass, a door, a grate, a
vent) and lights the casing just round and below each opening, on the lit texture only, so it shows while the machine
burns; the shell stays its metal (real furnaces are insulated). Firelight on the casing is the casing's own tones
lifted toward orange (the steel a tone lighter, blended a third of the way to #FF963C), not a brown patch, which
reads as a stain. Fire takes the workshop's ember ramp (`art_workshop.EMBERS`, #4A180C to #FDE69A), hottest at the
bed and rising from it, never in rings round a centre.

Hot metal glows only from about 525 °C, in the real colours of heat. On the mod's heat levels (Power Grid's
thresholds):

| Heat | Temperature | Glow |
|---|---|---|
| Warm | 200 to 400 °C | none |
| Hot | 400 to 600 °C | none, or the faintest dull red at its top, seen only in shade |
| Searing | 600 to 1,200 °C | dull red at first, then cherry, orange and yellow as it climbs |
| Blazing | 1,200 °C and up | yellow to white: a silicon melt (1,414 °C), molten iron and steel (about 1,500 °C) |

Flames at Blazing are blue, as Create's superheated blaze burner's are. Titanium is the one shell that takes a colour
from heat, and keeps it: gold at Hot, purple at Searing, blue at Blazing, its temper colours.

Radiation glows blue, the one light here that isn't heat: the air round the polonium heater's rays, and a running
pile's open channels (0.139.0), each lit by the flux in it, brightest at the pile's middle. A channel's can past
525 °C takes heat's colours over the blue, and both light the graphite just round the bore, as firelight does a
casing. Each open end wears a flanged nozzle six pixels proud (steel flange bolted at its corners, an aluminium tube, a
steel ring at its mouth), so a pile's face reads as machinery and not a wall.

A pile run past 525 °C glows on its outside too, the one place heat shows on a surface rather than through an opening,
because a pile's graphite is the hot thing itself. It glows as embers: one shade of bar toward heat's bright colour,
the joints toward its dull one, the other bars barely, so the glow is patchy. And it glows from the middle of each face
out, a whole block a step dimmer toward the edges and two at the corners, as the flux inside does: steps of blocks
across a face, not rings drawn inside a texture.

## Wear with a cause

Wear goes only where something caused it:

- soot above a fire's opening and up a flue, burning off where the brick glows (the Beehive Oven's lining);
- rust and drips below a leaking joint, or on iron left in the rain; in game the weathering stages add rust, so a
  texture that weathers doesn't paint its own;
- heat tint and scale on hot plate;
- frost on cold parts that aren't lagged;
- bright, worn metal where hands or feet go: a handwheel's rim, a lever, a step;
- grime along top edges and in corners, where dust settles.

Never all over, never at random, never on glassware.

## Colour

- **Material colours only.** A machine is the colour of what it is made of. Colour comes from the working part (a fire,
  a copper coil, a coloured liquid behind glass, a lamp) and from materials that have a colour (copper, brass, fire
  brick); never from safety paint, painted bodies or stripes (Taran: no red valve handle, no green on the diesel
  engine, its brass replaced by dark steel).
- **One accent a machine**, from its working part.
- **Shadows a little cooler, lights a little warmer.** Each tone down a ramp leans OKLab b by -0.012, each tone up by
  +0.008 (and a by +0.002), as `gen_chem_items`' `COOL` and `WARM` do: about -0.03 at a ramp's darkest, +0.02 at its
  lightest. Not purple. This is for new textures: the ore items keep their own shading.
- **Steps.** Tones 0.075 to 0.10 OKLab lightness apart along a ramp; light from the upper left, more from above
  (`gen_ore_items.LIGHT`, (-0.6, -0.8)).
- **Nothing near-black.** Outlines and crevices stop at OKLab lightness 0.20 (about luma 22 in a grey; a deep red or
  brown sits lower in luma at the same lightness), casing shadows at luma 26, holes at about 22. Black materials
  (Bakelite, coal, magnetite) are dark greys with lit edges and a glint.
- **Palettes start from vanilla or Create**: the texture nearest the material
  (`python3 tools/hand_drawn.py vanilla block/furnace_side create:block/andesite_casing`), shaded in its steps.
  Nothing new in cyan, and no warm accent a material does not have.

## Materials

![The mod's metals as casings](visual-style/materials.png)

| Material | Palette (mid, dark, light) | How it reads | Notes |
|---|---|---|---|
| Andesite alloy | Create's | wood panel in an andesite frame | Create's own casing, left as it is |
| Brass | #D9A94C, #9C6B26, #F6D87C | warm gold, fine clockwork | a tier just above wood: delicate parts, not heavy machines |
| Copper | #E07952, #A44C2F, #F4A680 | Create's copper | weathers to patina (`art_kinetic`'s EARLY and LATE masks) |
| Iron | #C4C4C4, #868686, #E6E6E6 | light grey, riveted plate | rusts only while wet, the rust running down |
| Steel | #525357, #333338, #7C7A7B | dark and cool, like Create's girder; bolted plate | rusts to its first stage and stops |
| Aluminium | #CCD3DA, #929BA6, #EEF2F6 | bright and shiny; ribbed extrusion | no bolts or seams; polished faces shaded round in bands |
| Titanium | #8E8A87, #4A4746, #E2DED9 | warm grey; socket-head screws | temper colours with heat; never rusts |
| Lead | #6E7384, #4C505E, #969AAC | soft blue-grey | |
| Fire brick | the Fire Bricks' own | vanilla's brick relief, mottled | soot burns off as it glows |
| Lab glass | clear, alpha 18 | a 1 px white outline, alpha 150 on the top and left and 115 on the bottom and right | outer edges only, one glint by the top-left corner (`gen_assets.glass_frames`) |
| Bakelite | black | a dark grey with lit edges | black, not brown (Taran, 30 Nov 2026) |
| PVC | plain white | never weathers | thin pipes laid flat on a face |

Palettes are `art_metals.SOURCES` and `gen_assets.PALETTES`.

## What Rain World gives

Taran pointed at Rain World's industrial pixel art (14 Dec 2026). What carries over: banded shading on round forms
(pipes and tanks in a few flat bands), heavy simple hardware (flanged rings, clamps, lattice bracing) big enough to read
at 16 px, grime where it collects (top edges, below drips), and muted metal with one bright accent. What doesn't: its
near-black, nearly colourless palette (against nothing near-black and vanilla's colour), its fog and depth (a scene's,
not a texture's) and its dense debris (noise at 16 px).

## Drafts that failed

What read wrong at 16 px, found the hard way:

- laths or rods standing free: sticks, bones, fingers, pencils;
- a centred bullseye: a face; an even ring of bubbles: a cog; a glow in rings: an egg;
- stripes across a ball: a beach ball or a cabbage;
- hammered iron: rock; a lap seam with two rivets: a face; diamond plate: faces or rings of dots;
- glints on aluminium: vanilla's glass; titanium isogrid: lace;
- bright 2 x 2 rivets every 4 px on dark steel: dice;
- a hoop on every block of a column: stacked barrels; staggered seams and welds on aluminium: brickwork;
- dark patches: stains; lone dark specks: holes; lumpy bricks: bread;
- crossed needles: a cancel X; a grid of prills: a waffle;
- an edge line on a tapered OBJ flat: a staircase;
- a white crust on top: snow; firelight painted brown: a stain;
- every joint of a hot graphite face glowing alike: a waffle, or red brick (0.139.0).

## How to draw one

1. **Find the real thing.** Photographs, a cutaway, a mineral's habit. List its parts and materials, and pick the one
   working part to show.
2. **Start the palette** from the nearest vanilla or Create texture (`tools/hand_drawn.py vanilla ...`).
3. **Draw it in letters** in the right file: a block face in a drawing file (`tools/art_*.py`, through `hand_drawn`),
   a mineral in `gen_ore_items`, a chemical in `gen_chem_items`, a crafting ingredient in `gen_ingredient_items`.
4. **Look at it**: `tools/sheet.py` draws it large and tiled three by three (`--before dev` puts the old beside it),
   `tools/look_preview.py` on its block in 3D, then the dev client from a corner at playing distance, shaders off.
5. **Measure it** against the numbers below; `hand_drawn.check()` checks the colours and lone pixels by itself.
6. **Ask Taran with pictures**: options on cards with the pick marked, the old beside the new.

### Numbers to check

Measured with luma (0.2126 R + 0.7152 G + 0.0722 B) over a texture's drawn pixels:

| Kind | sd/mean | darkest 2% / mean | colours | measured on |
|---|---|---|---|---|
| Surfaces | 0.08 to 0.21 | 0.62 to 0.80 | 7 to 15 | vanilla's stone bricks, bricks, oak planks, iron block; the Fire Bricks |
| Framed faces | 0.23 to 0.71 | 0.26 to 0.67 | 7 to 19 | Create's andesite, copper, brass and railway casings; the mod's four |
| Machine fronts with an opening | 0.37 to 0.58 | 0.13 to 0.33 | 13 to 19 | vanilla's furnace, blast furnace, smoker and dispenser fronts |
| Items | 0.26 to 0.88 | 0.13 to 0.55 | 7 to 32 | vanilla's, Create's and the ore items |

A machine face under 0.2 reads flat; a face with more than 24 colours and three in ten of its pixels alone reads as
static. Vanilla's furnace mouth goes down to luma 17; this mod's greys stop at 22.

## What most needs redoing

Measured on 0.135.0 (14 Dec 2026). Number 1 is redone in 0.137.0, and numbers 2 to 4 in 0.146.0 (BUILD_NOTES section
186), but for the few left as they were, named under each.

**1. The element goal's minerals.** Seventeen of them are heaps of four sprites (leaf, flake, chunk and rhomb, in
`gen_chem_items.CRYSTALS`) in nine layouts, four minerals sharing one (calaverite, celestine, spodumene, wolframite),
and native bismuth is a heap of grains: the recoloured copies Taran turned down for the ores. Redraw each as a
specimen, per the table under [Items](#items).

![The element goal's minerals](visual-style/redo-minerals.png)

Done in 0.137.0: each is now one specimen of its habit, drawn in `gen_ore_items` (before on the left, after on the
right).

![The element goal's minerals as specimens](visual-style/minerals-specimens.png)

**2. Machines since the element goal.** Clean, but flat: 2 to 12 colours, up to nine tenths of a face one colour,
most under 0.2 sd/mean, and parts drawn as icons (a diagonal for glass, a target for a window, dots for bolts). Redraw
each with a frame, a dark gap, a panel in bands and its working part: the Crystal Puller, the Polonium Heater, the
Separation Cell, the Lead Pig, the Radiation Counter, the Flow Cell, the Gas Lamp, the Sintering Clamp, the Thermite
Crucible, the field magnets and the gasoline engine's block.

![Machines with big flat faces](visual-style/redo-flat-machines.png)

Done in 0.146.0 (before on the left, after on the right). Left as they were: the Crystal Puller's front, inside,
glass, melt and boule, and the Radiation Counter's items.

![The flat machines redrawn](visual-style/machines-redrawn.png)

**3. Still procedural.** 51 to 133 colours, a third to nine tenths of the pixels alone: the Electrolyser's plate,
poles and terminals, the radiator, the water cooler, the Pressurizer's vessel, the heat sinks, titanium plating, the
carbon electrodes, the frosted aluminium column; and among the items the saw blades, drill bits, the polyethylene
bushing and the beta-alumina tube. Of the 2,175 textures scanned, 155 are still like this.

![Textures still drawn by noise](visual-style/redo-noisy.png)

Done in 0.146.0 for all of these but the water cooler, the heat sinks, the radiator and titanium plating, which Taran
asked to keep (15 Dec 2026). Over the 144 textures drawn by hand, the median colours fell from 13 to 8 and the median
share of pixels alone from 0.13 to 0.02. Two are still over a quarter alone: the frosted column's top (frost) and the
Sintering Clamp's terminal.

![The items once drawn by noise](visual-style/noisy-items-redrawn.png)

**4. The light metals' blocks.** Barium, calcium, magnesium and strontium share one flat streaked design; each needs
its own, as Taran asked of the metal blocks.

Done in 0.146.0 for magnesium, calcium and strontium; barium keeps the shared design, as Taran asked. The worked
metals' blocks (steel, now a cast block, aluminium, bronze and the brass clockwork) and the sulfur block were redrawn
with them, as they were still painted a pixel at a time; the titanium block stays as it was.

**5. The metal tiers' machines** (added in 0.146.0, when Taran asked for them). Iron's, steel's, aluminium's and
titanium's presses, mixers, fans, saws, drills, deployers and arms took every shade of their casing, so the grain in
Create's panels came out as grey speckle. They now take a few of the casing's letters, as copper's machines always
have, and their panels read as the casing's plate.

![The metal machines' faces before and after](visual-style/metal-machines-redrawn.png)

![The metal blocks redrawn](visual-style/metal-blocks-redrawn.png)

Left alone on purpose: the 152 textures more than a fifth near-black are almost all dark materials that are right to be
dark (blackstone and deepslate ores, dark oak, flint).

## Decisions

The eight cards put to Taran on 14 Dec 2026, each option drawn on the same example furnace (pictures in the project's
`design/visual-style/cards`). The rules above follow each answer; until a card is answered they follow Claude's pick,
marked *.

| # | Question | Options | Answer |
|---|---|---|---|
| 1 | Which direction should the mod's machines take? | Create's workshop; *Heavy industry; Rain World | waiting |
| 2 | How much colour should machines have? | *Material colours only; Safety paint where real; Painted machine bodies | waiting |
| 3 | What colour should shadows be in new textures? | Same colour, darker; *A little cooler and warmer; Purple shadows | waiting |
| 4 | How much should one machine face hold? | One feature; *One feature and its fittings; Busy | waiting |
| 5 | What should tell you what a machine does? | *The working part on show; Gauges and lamps; Outside plumbing | waiting |
| 6 | How worn should machines look? | Clean; *Wear with a cause; Grime everywhere | waiting |
| 7 | How should hot machines show their heat? | Only through openings; The shell glows too; *Openings light the casing | waiting |
| 8 | How should items be drawn from now on? | *Specimens, families share; Every item its own drawing; Shared shapes are fine | waiting |

Gathered from Taran's earlier word on looks: textures clean, not busy, with nothing near-black (rotted wood, 0.43.1);
never a recoloured copy (the ore items and metal blocks, 0.61.1); Create's depth for framed blocks ("I think all of
them are too flat", the casings, 0.101.0) and the casing picks (iron riveted, steel bolted, aluminium ribbed, titanium
socket-head screws); aluminium shiny with no bolts or seams (0.36.3); steel dark like Create's girder (0.22.0); the
stylised column's rounded shading (0.105.0); no domes, spheres or large flat-textured surfaces (9 Dec 2026); Bakelite
black (30 Nov 2026); titanium's heat colours (0.68.0); glassware outlined in white (0.68.1); no red valve handle and no
green on the diesel engine (0.36.0).
