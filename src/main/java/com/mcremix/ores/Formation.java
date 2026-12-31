package com.mcremix.ores;

import com.mcremix.McRemix;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * The kinds of ore body (Taran's cards, 2026-11-27: few big ore bodies, placed as real geology places them, the
 * richest in Exploration Remix's deep layers): what each is made of, its shape, how big and how often, and where. One
 * body at most sits in each cell of a formation's grid, so bodies are far apart and each one is a mine.
 *
 * <p>Sizes are half sizes in blocks: {@code a} along the body's strike, {@code b} up and down (a vein's: down its dip),
 * {@code c} across. Where a formation needs a biome, it is the biome on the ground over the body's centre
 * ({@link SurfaceClimate}), from a biome tag {@code esoterra_core:ore_bodies/<formation>} that packs can change. The deep
 * formations sit at the depths of Exploration Remix's layers (its default bounds) and are left out of worlds that do not
 * go that deep; they find their rocks the same way as the rest, by what each block is. The Blue Reaches, the first of
 * those layers, hold no copper or tin ore ({@link BlueReaches}). Where those layers have caves of single elements
 * ({@link ElementCaves}), the formations whose elements are in them are left out ({@link Spec#orElementCaves}).
 */
enum Formation {
	// ------------------------------------------------------------------------------------------------- iron
	/** Banded iron: wide beds of hematite in thin layers with the rock between, gently waving. The main iron. */
	BANDED_IRON(new Spec(Shape.BED, Pattern.BANDS, Mineral.HEMATITE).cell(224).chance(0.55).y(-40, 40)
		.size(20, 36, 2.5, 4, 14, 26).undulate(3).dip(14).fill(0.85)),
	/** Red beds: specks of red earthy hematite through the sandstone and terracotta under deserts and badlands. */
	RED_BEDS(new Spec(Shape.BED, Pattern.SPECKS, Mineral.HEMATITE).cell(160).biomes("red_beds", 0.6, 0).depth(6, 30)
		.size(22, 38, 1, 2, 18, 30).undulate(2).dip(8).fill(0.4)),
	/** Lenses of black magnetite deep under everything. */
	MAGNETITE(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.MAGNETITE).cell(176).chance(0.5).y(-56, -4)
		.size(10, 18, 4, 7, 8, 14).fill(0.6)),
	/** The Blue Reaches' magnetite, bigger and more of it. */
	MAGNETITE_DEEP(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.MAGNETITE).cell(160).chance(0.7).y(-264, -96)
		.stack(3).size(14, 26, 6, 10, 10, 18).fill(0.65)),
	/** Ochre's own iron: hematite lenses in the Deep Gardens' ochrum and limestone. */
	HEMATITE_DEEP(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.HEMATITE).cell(176).chance(0.6).y(-470, -300)
		.stack(3).size(14, 24, 5, 9, 10, 18).fill(0.55)),
	/** Bog iron: thin flat beds of rusty nodules a block or two under swamps, mangroves and river banks. */
	BOG_IRON(new Spec(Shape.BLANKET, Pattern.SPECKS, Mineral.BOG_IRON).cell(64).biomes("bog_iron", 0.75, 0).columns()
		.depth(1, 3).size(8, 16, 1, 1.5, 6, 12).fill(0.5)),

	// ----------------------------------------------------------------------------------------------- copper
	// (the Blue Reaches' porphyry stocks, centred y -250 to -110, were taken out in 0.100.0: see BlueReaches)
	/**
	 * Porphyry copper: a tall stock of chalcopyrite in a web of veinlets, ringed by pyrite, its top (within about 18
	 * blocks of the ground) weathered to green malachite and its last few blocks leached bare. Under hills and mountains
	 * most, anywhere now and then.
	 */
	PORPHYRY(new Spec(Shape.STOCK, Pattern.STOCKWORK, Mineral.CHALCOPYRITE).halo(Mineral.PYRITE).cap(Mineral.MALACHITE, 18)
		.cell(256).biomes("porphyry", 0.75, 0.3).y(-16, 56).size(12, 20, 20, 32, 12, 20)),
	/** Copper oxide: pods of malachite near the ground of deserts, badlands and savannas. */
	COPPER_OXIDE(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.MALACHITE).cell(160).biomes("copper_oxide", 0.55, 0)
		.depth(5, 22).size(10, 18, 3, 6, 8, 14).fill(0.5)),
	/** Native copper: branching sheets of copper along the tops of old basalt flows, wherever there is basalt. */
	NATIVE_COPPER(new Spec(Shape.SEAMS, Pattern.DENDRITIC, Mineral.NATIVE_COPPER).cell(192).chance(0.5).y(-40, 100)
		.size(16, 28, 0.7, 1.2, 12, 22).seams(2, 4, 4, 8).undulate(2)),
	/** The Wasteland's and the Basalt Galleries' native copper, in thicker sheets. */
	NATIVE_COPPER_DEEP(new Spec(Shape.SEAMS, Pattern.DENDRITIC, Mineral.NATIVE_COPPER).cell(160).chance(0.7)
		.y(-780, -500).stack(4).size(20, 34, 0.8, 1.5, 16, 26).seams(3, 5, 4, 8).undulate(3)),

	// ------------------------------------------------------------------------------------------------- zinc
	/** Zinc blende in pods strung along a trend through carbonate rock (and stone), with pyrite through it. */
	SPHALERITE(new Spec(Shape.PODS, Pattern.SPECKS, Mineral.SPHALERITE).accessory(Mineral.PYRITE, 0.1).cell(176)
		.chance(0.55).y(-40, 72).size(10, 18, 0, 0, 0, 0).pods(3, 5, 4, 8).fill(0.55)),
	/** The Deep Gardens' limestone and the Blue Reaches' asurine hold the biggest zinc pods. */
	SPHALERITE_DEEP(new Spec(Shape.PODS, Pattern.SPECKS, Mineral.SPHALERITE).accessory(Mineral.PYRITE, 0.12).cell(160)
		.chance(0.65).y(-470, -90).stack(5).size(14, 24, 0, 0, 0, 0).pods(4, 6, 5, 10).fill(0.6)),

	// ------------------------------------------------------------------------------------------------- gold
	/** Gold quartz: long thin steep veins, under badlands and mountains most. */
	GOLD_VEINS(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.GOLD_QUARTZ).cell(192).biomes("gold", 0.7, 0.3).y(-56, 32)
		.size(16, 30, 12, 24, 0.8, 1.6).dip(60, 90).fill(0.75)),
	/** The badlands' gold, high in their hills as vanilla's was. */
	GOLD_VEINS_HIGH(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.GOLD_QUARTZ).cell(192).biomes("gold_high", 0.5, 0)
		.y(32, 100).size(14, 26, 10, 20, 0.8, 1.4).dip(60, 90).fill(0.75)),
	/** The Wasteland's gold, in long veins through its basalt and blackstone. */
	GOLD_VEINS_DEEP(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.GOLD_QUARTZ).cell(128).chance(0.8).y(-635, -500)
		.stack(3).size(22, 38, 16, 28, 1, 2).dip(55, 90).fill(0.8)),

	// ------------------------------------------------------------------------------------------------- titanium
	/**
	 * Ilmenite in stacked seams, as in a layered intrusion, deep in the deepslate, but only in a world without
	 * Exploration Remix's deep layers: where the world reaches down to the Basalt Galleries, ilmenite lies in their bottom
	 * two thirds alone ({@link #ILMENITE_DEEP}; Taran, 2026-11-30), and these seams are what titanium a shallower world
	 * has. Since Taran's ask of 2026-11-30 (titanium has to be mined) basalt no longer crushes into black sand, and the
	 * beaches' ilmenite sand is gone.
	 */
	ILMENITE(new Spec(Shape.SEAMS, Pattern.SPECKS, Mineral.ILMENITE).cell(208).chance(0.45).y(-60, -16)
		.onlyWhereBottomAbove(Galleries.ILMENITE_TOP).size(18, 32, 0.6, 1.2, 14, 24).seams(2, 4, 3, 6).undulate(2)
		.fill(0.7)),
	/**
	 * The Basalt Galleries' ilmenite seams, in their bottom two thirds only (Taran, 2026-11-30: "keep Ilmenite from
	 * generating above the lower two thirds of the lower Basalt Galleries"): centred low enough that a whole body lies at
	 * y -689 or lower, and drawn no higher than that whatever its shape. Until 0.71.1 they ran up through the Wasteland,
	 * centred from y -780 to -500, four bodies stacked in a cell.
	 */
	ILMENITE_DEEP(new Spec(Shape.SEAMS, Pattern.SPECKS, Mineral.ILMENITE).cell(176).chance(0.7).y(-776, -707)
		.ceiling(Galleries.ILMENITE_TOP).size(22, 38, 0.8, 1.5, 16, 28).seams(3, 5, 3, 6).undulate(3).fill(0.75)),

	// ------------------------------------------------------------------------------------------ aluminium and salt
	/** Bauxite: a blanket of laterite two to five blocks thick just under the ground of jungles and savannas. */
	BAUXITE(new Spec(Shape.BLANKET, Pattern.SOLID, OwnRock.BAUXITE).cell(144).biomes("bauxite", 0.65, 0).columns()
		.depth(1, 3).size(24, 44, 1.5, 3, 20, 36)),
	/**
	 * Rock salt: thick beds left by dried-up seas, deep under deserts and badlands. Since 0.169.0 red sylvite, potash, runs
	 * through them in a seam a block or two thick near their top, broken into patches: of the salts in a drying sea it is
	 * one of the last to settle, so it lies high in the salt, as in Saskatchewan's.
	 */
	ROCK_SALT(new Spec(Shape.BED, Pattern.CROWN, Mineral.SYLVITE).in(OwnRock.ROCK_SALT).cell(256)
		.biomes("rock_salt", 0.5, 0).depth(18, 48).size(28, 48, 2, 4, 22, 36).undulate(2).dip(6).fill(0.5)),

	// ------------------------------------------------------------------- coal, lapis and diamonds (0.44.0)
	/**
	 * Coal: flat seams a block to three thick, two to four one over another with the rock between, wide and gently
	 * waving, in the rock laid down as sediment (stone, sandstone, terracotta, limestone); most under the forests,
	 * plains and swamps where the old coal swamps were. Since 0.92.0 (Taran: "Make thin coal seams so that the veins
	 * don't end abruptly") a seam thins to a block at its edge and frays out past it, a block thick, in patches that
	 * thin out over another half of its size. Since 0.113.0 (Taran's card: Fire Bricks, a new block) each seam lies on a
	 * bed of fire clay a block thick, all along it and its patches: the soil its swamp grew in, as underclay lies under
	 * real coal.
	 */
	COAL(new Spec(Shape.SEAMS, Pattern.SOLID, Mineral.COAL).cell(160).biomes("coal", 0.7, 0.4).y(0, 112).stack(2).below(1)
		.size(24, 40, 0.6, 1.4, 18, 30).seams(2, 4, 5, 10).undulate(2).fray(0.5).underclay()),
	/**
	 * The Deep Gardens' coal, in thick seams through the limestone and deepslate under its oil, fraying as coal's do; with
	 * no fire clay under it since 0.136.0, as none lies under y -64 (Taran, 2026-12-14).
	 */
	COAL_DEEP(new Spec(Shape.SEAMS, Pattern.SOLID, Mineral.COAL).cell(160).chance(0.7).y(-470, -300).stack(3)
		.size(28, 44, 1, 2, 20, 34).seams(3, 5, 6, 10).undulate(3).fray(0.5)),
	/**
	 * Lapis lazuli in a lens of white marble, limestone the heat of the rock round it baked: blue patches through it,
	 * richest at its heart. Under mountains and hills most.
	 */
	LAPIS(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.LAPIS).in(OwnRock.MARBLE).cell(256).biomes("lapis", 0.5, 0.15)
		.y(-48, 40).below(1).size(10, 18, 5, 9, 8, 14).fill(0.32)),
	/** The Deep Gardens' marble, baked by its vents: bigger lenses, more lapis. */
	LAPIS_DEEP(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.LAPIS).in(OwnRock.MARBLE).cell(192).chance(0.6)
		.y(-470, -300).stack(2).size(14, 24, 6, 11, 10, 18).fill(0.36)),
	/**
	 * Kimberlite pipes: carrots of dark rock risen from the bottom of the world, narrow at their root and widening up to
	 * a top a few blocks under the ground, with blocks of the rock they broke through caught up in them and a few
	 * diamonds, more the deeper down. They are drawn before every other body, as the youngest rock cuts the rest.
	 */
	KIMBERLITE(new Spec(Shape.PIPE, Pattern.SCATTER, Mineral.DIAMOND).in(OwnRock.KIMBERLITE).cell(192).chance(0.55)
		.y(-40, -10).below(4).size(6, 10, 34, 46, 5, 9).taper(0.25).dip(8).fill(0.015)),
	/** The Blue Reaches' pipes, wider and richer (deeper is richer). */
	KIMBERLITE_DEEP(new Spec(Shape.PIPE, Pattern.SCATTER, Mineral.DIAMOND).in(OwnRock.KIMBERLITE).cell(192)
		.chance(0.6).y(-230, -170).size(9, 14, 55, 70, 8, 12).taper(0.22).dip(8).fill(0.022)),

	// ------------------------------------------------------------------------------------ tin and lead (0.45.0)
	// (new formations go at the end: a formation's place in this list seeds its bodies, so one put in between would
	// move every body after it in worlds already made; taking one out, as 0.100.0 took out the Blue Reaches' porphyry
	// stocks and tin lodes, moves them too)
	/**
	 * Tin lodes: steep veins of cassiterite in and round granite, under hills, mountains and the cold uplands most. They
	 * stop a block under the ground, as nothing shows from above (Taran's card: no hints).
	 */
	TIN_LODES(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.CASSITERITE).cell(208).biomes("tin", 0.65, 0.25).y(-48, 48)
		.below(1).size(14, 26, 12, 22, 0.8, 1.6).dip(65, 90).fill(0.7)),
	/**
	 * Stream tin: cassiterite pebbles worn out of the lodes and left in the sand and gravel a block or two under some
	 * rivers, the first tin. A river is too narrow for a body's centre to be likely in one, so a body is planned anywhere
	 * and drawn only under the river it reaches; as many as bog iron's, as it is dug as early.
	 * Only the sand and gravel take it: the rock under a river bed is left be. Since 0.169.0 some of its sand is heavy sand
	 * instead, blocks of its own among the tin's: the river leaves its heaviest grains together.
	 */
	STREAM_TIN(new Spec(Shape.BLANKET, Pattern.SPECKS, Mineral.CASSITERITE).accessory(Mineral.HEAVY_SAND, 0.2).cell(64)
		.biomes("stream_tin", 0.75, 0.75).columns().soft().depth(1, 2).size(12, 22, 0.6, 1.2, 8, 14).fill(0.56)),
	/**
	 * Lead and zinc: pods of galena with sphalerite through them, strung along a trend through limestone and stone, as
	 * the two lie together in real deposits. They stop a block under the ground (no hints).
	 */
	LEAD_ZINC(new Spec(Shape.PODS, Pattern.SPECKS, Mineral.GALENA).accessory(Mineral.SPHALERITE, 0.35).cell(192)
		.chance(0.5).y(-40, 64).below(1).size(10, 18, 0, 0, 0, 0).pods(3, 5, 4, 8).fill(0.55)),
	/** The Deep Gardens' lead and zinc, in bigger pods through its limestone and ochrum. */
	LEAD_ZINC_DEEP(new Spec(Shape.PODS, Pattern.SPECKS, Mineral.GALENA).accessory(Mineral.SPHALERITE, 0.35).cell(176)
		.chance(0.6).y(-470, -300).stack(3).size(14, 24, 0, 0, 0, 0).pods(4, 6, 5, 10).fill(0.6)),
	/** Galena in steep thin veins of its own, through stone and granite, stopping a block under the ground. */
	GALENA_VEINS(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.GALENA).cell(208).chance(0.45).y(-56, 40).below(1)
		.size(14, 26, 10, 20, 0.8, 1.5).dip(60, 90).fill(0.7)),

	// ------------------------------------------------------------------------------ Upper Caves tin (0.97.0)
	/**
	 * The Upper Caves' tin lodes (Taran, 2026-12-04: "Can you make cassiterite generate in the Upper Caves with Depths
	 * installed?"): in a world that goes below the old floor, as Esoterra: Depths' does, more steep lodes of cassiterite
	 * through the caves above it, under every biome and most under the hills, mountains, taiga and birch forest that
	 * hold {@link #TIN_LODES}, which stay as they are. They are as big as those and stop a block under the ground (no
	 * hints). A world without the deep layers keeps only {@link #TIN_LODES} up here. Since 0.100.0 these, with the tin
	 * lodes and stream tin, are all the tin there is: the Blue Reaches' bigger lodes are gone ({@link BlueReaches}).
	 */
	TIN_LODES_UPPER(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.CASSITERITE).cell(144).biomes("tin", 0.75, 0.5)
		.y(-48, 40).onlyWhereBottomBelow(UpperCaves.FLOOR).below(1).size(14, 26, 12, 22, 0.8, 1.6).dip(65, 90)
		.fill(0.7)),

	// ------------------------------------------- chromium and nickel (0.127.0, the element goal's sixth stage)
	/**
	 * Chromite in thin black seams one over another, as in a layered intrusion (the Bushveld's chromitite seams, under a
	 * metre thick, run for hundreds of kilometres), deep in the deepslate of a world without Esoterra: Depths' deep
	 * layers, where ilmenite's {@link #ILMENITE} seams are; in one with them, in the Basalt Galleries
	 * ({@link #CHROMITE_DEEP}).
	 */
	CHROMITE(new Spec(Shape.SEAMS, Pattern.SPECKS, Mineral.CHROMITE).cell(224).chance(0.4).y(-60, -24)
		.onlyWhereBottomAbove(Galleries.ILMENITE_TOP).size(16, 28, 0.5, 1, 12, 22).seams(2, 4, 2, 5).undulate(2)
		.fill(0.8)),
	/** The Basalt Galleries' chromite seams, in their bottom two thirds, where their ilmenite lies. */
	CHROMITE_DEEP(new Spec(Shape.SEAMS, Pattern.SPECKS, Mineral.CHROMITE).cell(192).chance(0.6).y(-776, -707)
		.ceiling(Galleries.ILMENITE_TOP).orElementCaves().size(20, 34, 0.6, 1.2, 14, 26).seams(3, 5, 2, 5).undulate(3)
		.fill(0.8)),
	/**
	 * Nickel sulfide: pods of bronze pentlandite with chalcopyrite through them, at the base of the layered rock, where
	 * the molten sulfide sank as heavy drops before the rock set, as at Sudbury and Norilsk: down by the bottom of a world
	 * without the deep layers, and at the very base of the Basalt Galleries in one with them ({@link #PENTLANDITE_DEEP}).
	 */
	PENTLANDITE(new Spec(Shape.PODS, Pattern.SPECKS, Mineral.PENTLANDITE).accessory(Mineral.CHALCOPYRITE, 0.2)
		.cell(208).chance(0.45).y(-62, -44).onlyWhereBottomAbove(Galleries.ILMENITE_TOP).size(10, 18, 0, 0, 0, 0)
		.pods(3, 5, 4, 8).fill(0.6)),
	/** The Basalt Galleries' nickel pods, at their very base. */
	PENTLANDITE_DEEP(new Spec(Shape.PODS, Pattern.SPECKS, Mineral.PENTLANDITE).accessory(Mineral.CHALCOPYRITE, 0.2)
		.cell(176).chance(0.65).y(-778, -752).orElementCaves().size(14, 24, 0, 0, 0, 0).pods(4, 6, 5, 10).fill(0.65)),

	// ---------------------------- lithium, rubidium and caesium (0.128.0, the element goal's seventh stage)
	/**
	 * Pegmatite dikes: steep sheets of the coarsest pale granite, two to five blocks thick, swelling and pinching,
	 * cutting the rock from y -32 to 64 under hills, mountains and the cold uplands most, as granite's tin lodes do, and
	 * stopping a block under the ground (no hints). Spodumene's pale laths grow through them, lilac lepidolite with
	 * it, and in the heart of the dike, along its middle where it is thickest, white pollucite, as the zoned dikes of
	 * Tanco and Bikita hold it. The dike is a rock of its own, so whatever it cuts through, it is pegmatite. Since 0.169.0
	 * it holds the odd black columbite too, niobium's and tantalum's ore, which Tanco was dug for: all there is in it where
	 * Esoterra: Depths' element caves hold the other crystals.
	 */
	PEGMATITE(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.SPODUMENE).in(OwnRock.PEGMATITE)
		.accessory(Mineral.LEPIDOLITE, 0.3).core(Mineral.POLLUCITE, 0.25).trace(Mineral.COLUMBITE, 0.18).cell(224)
		.biomes("pegmatite", 0.6, 0.25).y(-32, 64).below(1).orElementCaves().size(16, 28, 12, 22, 1.2, 2.4).dip(70, 90)
		.fill(0.32)),

	// -------------------------------------------------- uranium (0.131.0, the element goal's ninth stage)
	/**
	 * Pitchblende veins: steep thin sheets of black uraninite deep in the deepslate and granite, as the veins of
	 * Jáchymov and Shinkolobwe run, in a world without Esoterra: Depths' deep layers; in one with them, in the Blue
	 * Reaches ({@link #URANINITE_DEEP}). Mostly too deep to reach the Upper Caves.
	 */
	URANINITE(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.URANINITE).cell(240).chance(0.45).y(-60, -12)
		.onlyWhereBottomAbove(UpperCaves.FLOOR - 1).size(12, 22, 10, 18, 0.8, 1.4).dip(60, 90).fill(0.6)),
	/** The Blue Reaches' pitchblende, in longer veins, two to a cell, through their deepslate, tuff and asurine. */
	URANINITE_DEEP(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.URANINITE).cell(208).chance(0.6).y(-264, -96)
		.stack(2).orElementCaves().size(16, 28, 12, 24, 0.9, 1.6).dip(55, 90).fill(0.65)),
	/**
	 * Carnotite: canary-yellow crusts in a bed through the sandstone and terracotta a few blocks under badlands, as the
	 * Colorado Plateau's roll fronts lie, where America's radium was mined from 1910. Wide and thin, and never at the
	 * surface (no hints). A little uranium and vanadium close to home, with Esoterra: Depths' pitchblende or without: the
	 * radium and all that follows it want uraninite.
	 */
	CARNOTITE(new Spec(Shape.BED, Pattern.SPECKS, Mineral.CARNOTITE).cell(176).biomes("carnotite", 0.7, 0)
		.depth(4, 22).size(14, 24, 1, 2, 10, 18).undulate(2).dip(6).fill(0.45)),

	// ---------------------------------------------------------- the ores only a UV Lamp shows (0.158.0)
	/**
	 * Scheelite: a loose web of thin veinlets through a big pod of rock, as it lies in the tungsten skarns of Sangdong and
	 * King Island, a little powellite with it. Its ore is drawn as the rock it is in ({@link HiddenOreBlock}) and only shows
	 * where a lamp shines on a cave's wall, so there are many pods, wide and thin rather than small and rich: a wall through
	 * one shows a scatter of blue-white, thicker toward its heart. All through the Upper Caves, under any land.
	 */
	SCHEELITE(new Spec(Shape.LENS, Pattern.STOCKWORK, Mineral.SCHEELITE).accessory(Mineral.POWELLITE, 0.1).cell(72)
		.chance(0.8).y(-56, 56).stack(2).below(1).size(9, 15, 8, 13, 9, 15).fill(0.14)),
	/** Powellite the same way, a little rarer and no higher than the hills, with a little scheelite: the two mix freely. */
	POWELLITE(new Spec(Shape.LENS, Pattern.STOCKWORK, Mineral.POWELLITE).accessory(Mineral.SCHEELITE, 0.1).cell(80)
		.chance(0.75).y(-56, 40).stack(2).below(1).size(9, 15, 8, 13, 9, 15).fill(0.14)),
	/**
	 * Willemite: green zinc ore through a lens of white marble, as at Franklin, New Jersey, whose ore glows green under
	 * ultraviolet and whose marble glows red. Under the mountains and hills that hold lapis's marble.
	 */
	WILLEMITE(new Spec(Shape.LENS, Pattern.SPECKS, Mineral.WILLEMITE).in(OwnRock.MARBLE).cell(256)
		.biomes("willemite", 0.4, 0.15).y(-40, 48).below(1).size(10, 18, 5, 9, 8, 14).fill(0.36)),

	// ------------------------ what used to come out of other minerals' ores, each where the real one is dug (0.169.0)
	/**
	 * Fluorspar: steep veins of purple fluorite along faults, in limestone best of all, as those of Derbyshire, where Blue
	 * John is cut, and of southern Illinois and Kentucky.
	 */
	FLUORITE(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.FLUORITE).cell(208).chance(0.5).y(-48, 56).below(1)
		.size(12, 24, 10, 20, 0.9, 1.7).dip(70, 90).fill(0.7)),
	/**
	 * Barite roses: barite grown in the pores of a bed of red sandstone in rosettes of blades, sand and all, as
	 * central Oklahoma's rose rocks are. A few blocks under deserts, badlands, savannas and plains, and now and then elsewhere.
	 */
	BARITE(new Spec(Shape.BED, Pattern.SPECKS, Mineral.BARITE).in(OwnRock.RED_SANDSTONE).cell(192)
		.biomes("barite", 0.7, 0.25).depth(5, 24).size(14, 26, 1.5, 3, 12, 22).undulate(2).dip(8).fill(0.3)),
	/**
	 * Celestine geodes: low rough hollows that water dissolved out of the limestone, their walls set with pale blue
	 * crystals ({@link CelestineCrystals}), as Crystal Cave on an island in Lake Erie, the biggest geode known, dug for the
	 * strontium that makes fireworks red.
	 */
	CELESTINE(new Spec(Shape.GEODE, Pattern.SPECKS, Mineral.CELESTINE).in(OwnRock.LIMESTONE).cell(112).chance(0.55)
		.y(-44, 52).below(4).size(4.5, 7.5, 2.6, 4.2, 4, 6.5).rough(0.45).fill(0.47)),
	/**
	 * Native bismuth: thin steep veins in the rock round tin's granite, as at Tasna in Bolivia, a mine worked for its
	 * bismuth above all.
	 */
	NATIVE_BISMUTH(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.NATIVE_BISMUTH).cell(208).biomes("native_bismuth", 0.65, 0.4)
		.y(-56, 24).below(1).size(10, 20, 10, 18, 0.7, 1.3).dip(65, 90).fill(0.65)),
	/**
	 * Wolframite: flat veins of quartz one over another above a granite that never reached the surface, black blades of
	 * wolframite standing across them, as at Panasqueira in Portugal.
	 */
	WOLFRAMITE(new Spec(Shape.SEAMS, Pattern.SPECKS, Mineral.WOLFRAMITE).cell(208).biomes("wolframite", 0.6, 0.35)
		.y(-48, 32).below(1).size(12, 20, 0.5, 0.8, 9, 15).seams(2, 4, 3, 6).undulate(1.5).fill(0.56)),
	/**
	 * Heavy sand: the heaviest grains of a beach's sand, left in dark layers where the waves carry the light ones off, as
	 * along Kerala's coast. A block or two under the sand, planned anywhere and drawn only under the beach it reaches, as
	 * stream tin is under its rivers.
	 */
	HEAVY_SAND(new Spec(Shape.BLANKET, Pattern.SPECKS, Mineral.HEAVY_SAND).cell(64).biomes("heavy_sand", 0.6, 0.6)
		.columns().soft().depth(1, 2).size(12, 22, 0.6, 1.2, 8, 14).fill(0.5)),
	/**
	 * Molybdenite: a stock of granite shot through with veinlets of it, as at Climax in Colorado, a mountain dug away for
	 * its molybdenum. Under mountains and hills most.
	 */
	MOLYBDENITE(new Spec(Shape.STOCK, Pattern.STOCKWORK, Mineral.MOLYBDENITE).in(OwnRock.GRANITE).cell(224)
		.biomes("molybdenite", 0.65, 0.3).y(-48, 28).below(1).size(8, 13, 12, 19, 8, 13)),
	/**
	 * Arsenopyrite: thick steep lodes, as the one Devon Great Consols followed for miles, a copper mine that ended up the
	 * world's biggest maker of arsenic. Under mountains and hills most.
	 */
	ARSENOPYRITE(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.ARSENOPYRITE).cell(208).biomes("arsenopyrite", 0.55, 0.3)
		.y(-48, 40).below(1).size(12, 22, 10, 18, 0.9, 1.6).dip(60, 90).fill(0.6)),
	/** Stibnite: veins of grey needles, in limestone best of all, as at Xikuangshan in China, the biggest of them all. */
	STIBNITE(new Spec(Shape.VEIN, Pattern.SPECKS, Mineral.STIBNITE).cell(208).chance(0.45).y(-44, 56).below(1)
		.size(12, 22, 10, 18, 0.8, 1.5).dip(50, 90).fill(0.65)),
	/**
	 * Calaverite: an old volcano's throat, filled with the ash that fell back into it and set as tuff, threaded with gold's
	 * telluride, as at Cripple Creek in Colorado. This one is for a world without Esoterra: Depths' deep layers: with them
	 * no gold lies in the Upper Caves (Taran, 2026-11-30), and it is in the volcanic Wasteland
	 * ({@link #CALAVERITE_DEEP}).
	 */
	CALAVERITE(new Spec(Shape.PIPE, Pattern.STOCKWORK, Mineral.CALAVERITE).in(OwnRock.TUFF).cell(224)
		.biomes("calaverite", 0.6, 0.3).y(-30, 4).onlyWhereBottomAbove(UpperCaves.FLOOR - 1).below(4)
		.size(6, 10, 26, 38, 5, 9).taper(0.4).dip(10).fill(0.6)),
	/** The Wasteland's old volcanoes' throats, wider, with more calaverite: pale tuff through its basalt and scoria. */
	CALAVERITE_DEEP(new Spec(Shape.PIPE, Pattern.STOCKWORK, Mineral.CALAVERITE).in(OwnRock.TUFF).cell(176).chance(0.6)
		.y(-588, -549).size(8, 13, 36, 50, 7, 11).taper(0.45).dip(10).fill(0.8)),
	/**
	 * Borax: the bed of a desert lake that dried up, clay with white crystals grown all through it, as at Boron and Searles
	 * Lake in California. A few blocks under deserts and badlands.
	 */
	BORAX(new Spec(Shape.BED, Pattern.SPECKS, Mineral.BORAX).in(OwnRock.CLAY).cell(192).biomes("borax", 0.7, 0)
		.depth(4, 14).size(14, 24, 1.5, 2.5, 10, 18).undulate(1).dip(3).fill(0.4));

	/**
	 * The order bodies are drawn in: the kimberlite pipes first, then the others that are a rock of their own (marble,
	 * pegmatite, rock salt), then the rest. A body only takes rock its mineral occurs in, so whatever is drawn first keeps
	 * its blocks: the pipes cut every other body, and an ore found in calcite (zinc, iron, copper) runs on into a marble
	 * lens.
	 */
	static final Formation[] DRAW_ORDER = java.util.Arrays.stream(values())
		.sorted(java.util.Comparator.comparingInt(f -> f.spec.matrix == OwnRock.KIMBERLITE ? 0 : f.spec.matrix != null ? 1 : 2))
		.toArray(Formation[]::new);

	/** How a body is laid out. */
	enum Shape {
		/** A flattened ellipsoid. */
		LENS,
		/** A wide thin sheet lying flat, thinning to its edges, waving and gently tilted. */
		BED,
		/** A thin steep sheet, pinching and swelling, wandering a little. */
		VEIN,
		/** A tall ellipsoid, zoned from its core out and from the ground down. */
		STOCK,
		/** A string of small pods along a line. */
		PODS,
		/** A sheet under the ground that follows it, a set depth down. */
		BLANKET,
		/** Several thin flat sheets, one over another. */
		SEAMS,
		/** An upright carrot, narrow at its root and widening to its top, leaning a little and wandering. */
		PIPE,
		/** A low rough hollow, its walls lined with ore, in a shell of its own rock ({@link Body#SHELL}). */
		GEODE
	}

	/** How a body's ore fills it. */
	enum Pattern {
		/** Grains and clumps, {@link Spec#fill} of it, richest at the centre. */
		SPECKS,
		/** Layers of ore with layers of rock between, a block each. */
		BANDS,
		/** A web of veinlets with grains between them, thinning out to the edge; {@link Spec#fill} thins it all over. */
		STOCKWORK,
		/** Branching sheets, as native copper grows. */
		DENDRITIC,
		/** All of it. */
		SOLID,
		/** Single crystals here and there, {@link Spec#fill} of it, more of them the deeper in the body. */
		SCATTER,
		/** One seam in broad patches just under a bed's top, about {@link Spec#fill} of the bed's width. */
		CROWN
	}

	/** Where a body's vertical place is measured from: world height, or depth under the ground. */
	enum Mode { HEIGHT, DEPTH }

	/**
	 * Esoterra: Depths' Upper Caves, the pack's own caves: they go down to the old floor, y -64, where vanilla's world
	 * ends. A world that goes deeper has Depths' layers under them.
	 */
	static final class UpperCaves {
		static final int FLOOR = -64;

		private UpperCaves() {}
	}

	/**
	 * Esoterra: Depths' Blue Reaches, its first layer under the Upper Caves and the band below them, by its default
	 * bounds: y -81 down to -272. Since 0.100.0 (Taran, 2026-12-04: "Can you take chalcopyrite and cassiterite out of
	 * the blue reaches?") no copper or tin ore lies in them: their porphyry stocks (chalcopyrite ringed by pyrite,
	 * centred y -250 to -110) and their tin lodes (centred y -264 to -96) are gone, and no other body of chalcopyrite,
	 * malachite, native copper or cassiterite reaches their rows. Their magnetite, zinc and diamonds stay.
	 */
	static final class BlueReaches {
		static final int TOP = -81, BOTTOM = -272;

		private BlueReaches() {}
	}

	/**
	 * Exploration Remix's Basalt Galleries, its bottom layer, by its default bounds: 144 rows from y -641 down to the
	 * bedrock at -784.
	 */
	static final class Galleries {
		static final int TOP = -641, BOTTOM = -784;
		/** The top row of their bottom two thirds, y -689: ilmenite lies no higher in a world that reaches them. */
		static final int ILMENITE_TOP = BOTTOM + (TOP - BOTTOM + 1) * 2 / 3 - 1;

		private Galleries() {}
	}

	final Spec spec;
	/** How far a body's blocks can reach from its centre across, the most any body of this formation can. */
	final int reach;

	Formation(Spec spec) {
		this.spec = spec;
		this.reach = spec.reach();
	}

	/** Everything about a formation, set once by the chained calls above. */
	static final class Spec {
		final Shape shape;
		final Pattern pattern;
		final Mineral mineral;
		final OwnRock rock;
		/** The rock of its own a body is made of, its mineral in it (lapis in marble, diamonds in kimberlite), or null. */
		OwnRock matrix;
		Mineral accessory, halo, cap, core, trace;
		double accessoryShare, capDepth, coreShare, traceShare;
		int cell = 192;
		TagKey<Biome> biomes;
		double chanceIn, chanceOut;
		/** Whether every column of the body must also be in the biome, not only its centre (a blanket's edge follows it). */
		boolean columns;
		/** Whether it takes only soft ground (sand, gravel, mud, clay, dirt): pebbles left by water, not ore in rock. */
		boolean soft;
		Mode mode = Mode.HEIGHT;
		int vMin, vMax, stack = 1;
		/** How many blocks under the ground a body set by height stops (Taran's card: no hints), or 0 where it may not. */
		int below;
		/** The highest a body set by height is drawn, whatever its shape reaches. */
		int ceiling = Integer.MAX_VALUE;
		/** The formation is drawn only in a world whose bottom is above this height. */
		int bottomAbove = Integer.MIN_VALUE;
		/** The formation is drawn only in a world whose bottom is below this height. */
		int bottomBelow = Integer.MAX_VALUE;
		/** Whether {@link ElementCaves} hold what it is made of, where there are any. */
		boolean inElementCaves;
		/** A pipe's width at its root, as a share of its width at its top. */
		double taper = 1;
		double aMin, aMax, bMin, bMax, cMin, cMax;
		double dipMin, dipMax, undulate, rough = 0.3, fill = 1;
		/** How far seams run on past their edge, thinning out in patches, as a share of their size; 0 where they stop. */
		double fray;
		/** Whether each seam lies on a bed of fire clay a block thick (coal's, 0.113.0). */
		boolean underclay;
		int podsMin, podsMax, seamsMin, seamsMax;
		double podMin, podMax, spacingMin, spacingMax;

		Spec(Shape shape, Pattern pattern, Mineral mineral) {
			this.shape = shape;
			this.pattern = pattern;
			this.mineral = mineral;
			this.rock = null;
		}

		Spec(Shape shape, Pattern pattern, OwnRock rock) {
			this.shape = shape;
			this.pattern = pattern;
			this.mineral = null;
			this.rock = rock;
		}

		Spec cell(int blocks) {
			cell = blocks;
			return this;
		}

		/** The body is a rock of its own with its mineral in it: what is not ore is that rock. */
		Spec in(OwnRock rock) {
			matrix = rock;
			return this;
		}

		/** A body set by height stops this many blocks under the ground. */
		Spec below(int blocks) {
			below = blocks;
			return this;
		}

		/** Nothing of a body set by height is drawn above this height. */
		Spec ceiling(int y) {
			ceiling = y;
			return this;
		}

		/**
		 * Drawn only in a world whose bottom is above this height: one too shallow to hold a deeper formation of the same
		 * mineral, which the formation stands in for.
		 */
		Spec onlyWhereBottomAbove(int y) {
			bottomAbove = y;
			return this;
		}

		/**
		 * Drawn only in a world whose bottom is below this height: one that goes deeper than vanilla's, as Esoterra:
		 * Depths' does, whose caves the formation is for.
		 */
		Spec onlyWhereBottomBelow(int y) {
			bottomBelow = y;
			return this;
		}

		/**
		 * Its minerals come from Esoterra: Depths' caves of single elements where there are any ({@link ElementCaves}): it is
		 * not drawn then, or, a body with a rock of its own, drawn as that rock with only what the caves don't hold in it.
		 */
		Spec orElementCaves() {
			inElementCaves = true;
			return this;
		}

		Spec taper(double share) {
			taper = share;
			return this;
		}

		Spec chance(double chance) {
			chanceIn = chanceOut = chance;
			return this;
		}

		/** A body's chance in a cell whose centre is under a biome in {@code esoterra_core:ore_bodies/<tag>}, and elsewhere. */
		Spec biomes(String tag, double in, double out) {
			biomes = TagKey.create(Registries.BIOME, McRemix.asResource("ore_bodies/" + tag));
			chanceIn = in;
			chanceOut = out;
			return this;
		}

		Spec columns() {
			columns = true;
			return this;
		}

		Spec soft() {
			soft = true;
			return this;
		}

		/** Centres between these heights. */
		Spec y(int min, int max) {
			mode = Mode.HEIGHT;
			vMin = min;
			vMax = max;
			return this;
		}

		/** Centres (a blanket's top) this many blocks under the ground. */
		Spec depth(int min, int max) {
			mode = Mode.DEPTH;
			vMin = min;
			vMax = max;
			return this;
		}

		/** Bodies one over another in the height range: one in each of this many slices of it. */
		Spec stack(int slices) {
			stack = slices;
			return this;
		}

		Spec size(double aMin, double aMax, double bMin, double bMax, double cMin, double cMax) {
			this.aMin = aMin;
			this.aMax = aMax;
			this.bMin = bMin;
			this.bMax = bMax;
			this.cMin = cMin;
			this.cMax = cMax;
			return this;
		}

		Spec dip(double max) {
			return dip(0, max);
		}

		/** Degrees from flat. */
		Spec dip(double min, double max) {
			dipMin = min;
			dipMax = max;
			return this;
		}

		Spec undulate(double blocks) {
			undulate = blocks;
			return this;
		}

		/** How far a body's edge wanders in and out, as a share of its size. */
		Spec rough(double share) {
			rough = share;
			return this;
		}

		Spec fill(double share) {
			fill = share;
			return this;
		}

		Spec accessory(Mineral mineral, double share) {
			accessory = mineral;
			accessoryShare = share;
			return this;
		}

		/** A second mineral strewn through a body of its own rock, this share of its ore (0.169.0). */
		Spec trace(Mineral mineral, double share) {
			trace = mineral;
			traceShare = share;
			return this;
		}

		/**
		 * The mineral that takes the main one's place at a body's heart (0.128.0): pollucite along the middle of a
		 * pegmatite dike. Within {@code share} of the way from a vein's middle to its wall, and the inner half of its
		 * extent, half the ore is this.
		 */
		Spec core(Mineral mineral, double share) {
			core = mineral;
			coreShare = share;
			return this;
		}

		Spec halo(Mineral mineral) {
			halo = mineral;
			return this;
		}

		/** The mineral a body turns to within this many blocks of the ground, weathered. */
		Spec cap(Mineral mineral, double depth) {
			cap = mineral;
			capDepth = depth;
			return this;
		}

		Spec pods(int min, int max, double radiusMin, double radiusMax) {
			podsMin = min;
			podsMax = max;
			podMin = radiusMin;
			podMax = radiusMax;
			return this;
		}

		/** Seams that thin to a block at their edge and run on past it, breaking up, this share of their size further. */
		Spec fray(double share) {
			fray = share;
			return this;
		}

		/** Each seam lies on a bed of fire clay a block thick, under it and its patches alike. */
		Spec underclay() {
			underclay = true;
			return this;
		}

		Spec seams(int min, int max, double spacingMin, double spacingMax) {
			seamsMin = min;
			seamsMax = max;
			this.spacingMin = spacingMin;
			this.spacingMax = spacingMax;
			return this;
		}

		/** The farthest across any body of this spec can reach from its centre, rough edges included. */
		int reach() {
			double r = switch (shape) {
				case VEIN -> Math.hypot(aMax, bMax + cMax * 2 + 2);
				case PODS -> aMax + podMax;
				case PIPE -> Math.max(aMax, cMax) + Math.tan(Math.toRadians(dipMax)) * bMax + Body.PIPE_WANDER;
				case GEODE -> Math.max(aMax, cMax) + Body.SHELL;
				default -> Math.max(aMax, cMax) * (1 + fray);
			};
			return (int) Math.ceil(r * (1 + rough) + 1);
		}
	}
}
