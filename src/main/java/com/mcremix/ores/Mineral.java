package com.mcremix.ores;

import static com.mcremix.ores.Host.*;

import java.util.List;

/**
 * The real ore minerals, each a source of something the mod already uses (Taran's cards, 2026-11-27), and the rocks
 * each one occurs in. Every mineral has one ore block for each of its rocks ({@link Host}); where its ore body runs
 * through rock it does not occur in, that rock is left as it is.
 *
 * <p>Iron comes from bog iron (dug in swamps, the first iron, close to home), hematite (banded beds, the main ore) and
 * magnetite (black, magnetic, deep). Copper from malachite (green, near the surface over copper bodies and in arid
 * land), chalcopyrite (brassy, the deep part of a porphyry body, roasted first) and native copper (sheets in basalt
 * and andesite).
 * Zinc from sphalerite (roasted first, in limestone). Gold from gold quartz veins. Titanium from ilmenite (black, in
 * basalt and deepslate), only ever mined (Taran, 2026-11-30). Pyrite, fool's gold, roasts into hematite and sulfur dioxide.
 * Native sulfur crusts the rock round lava and vents. Bauxite and rock salt are rocks of their own ({@link OwnRock}).
 *
 * <p>Since 0.44.0 (Taran's answer on which minerals: coal, lapis and diamonds too) coal lies in flat seams through the
 * rock laid down as sediment, lapis lazuli in lenses of marble (vanilla's calcite, the mineral marble is made of), and
 * diamonds in pipes of kimberlite, which this mod adds as a rock of its own. They drop vanilla's coal, lapis and
 * diamonds, with vanilla's experience.
 *
 * <p>Since 0.45.0 (Taran's ask: tin and lead as their real ores) tin comes from cassiterite (dark brown, heavy, in steep
 * lodes in and round granite, and as stream tin, washed into the sand and gravel under rivers) and lead from galena
 * (lead-grey cubes, in pods with sphalerite through limestone, and in veins of its own). Cassiterite fires Hot into tin;
 * galena is a sulfide, roasted Hot into litharge first.
 *
 * <p>Since 0.54.0 (Taran's ask: a reason to go back to the moon) armalcolite, found only on the moon and named for
 * Apollo 11's crew: titanium ore richer than ilmenite, in the hearts of the ilmenite beds under the moon's dark plains
 * ({@link com.mcremix.moon.MoonTerrain#bed}), so in smooth basalt alone. It crushes straight into rutile.
 *
 * <p>Since 0.91.0 (Taran, 2026-12-03: "Can you move the nether quartz veins to the Progression Remix mod and add
 * crimsite nether quartz?") nether quartz in Create's crimsite: the ore of the Nether's quartz veins, which run as
 * crimsite through the netherrack ({@link NetherQuartzVeins}), so in crimsite alone. It drops vanilla's quartz, with
 * vanilla's experience, to any pickaxe, as vanilla's nether quartz ore does.
 *
 * <p>Since 0.121.0 (the old metals, the first stage of collecting every element) cinnabar, mercury's ore: vermilion
 * crystals in blocks among the sulfur crusts round deep lava ({@link OreBodies}), as at California's Sulphur Bank, dug
 * for its sulfur and then, from 1873, for its mercury. Roasted, it gives off mercury vapour.
 *
 * <p>Since 0.127.0 (the hard metals, the element goal's sixth stage) the deep layered rock ilmenite lies in holds two
 * more, as the Bushveld and Sudbury do: chromite, chromium's black ore, in thin seams, and pentlandite, nickel's bronze
 * sulfide, in pods at the rock's base with chalcopyrite through them, sunk there as heavy drops of molten sulfide.
 *
 * <p>Since 0.128.0 (the pegmatites, the element goal's seventh stage) three grow in pegmatite alone, the coarse pale
 * rock of the dikes the last of a granite's melt set in: spodumene, lithium's ore, in pale laths; lepidolite, the lilac
 * mica that holds lithium and rubidium; and in the heart of a dike, pollucite, white and glassy, the one ore of
 * caesium, as at Tanco in Manitoba and Bikita in Zimbabwe.
 *
 * <p>Since 0.131.0 (the uranium ores, the element goal's ninth stage) uraninite, pitchblende, in black veins with a
 * pitchy shine through deep granite and deepslate, as at Jáchymov, where the Curies' pitchblende came from, and in the
 * Blue Reaches with Esoterra: Depths; and carnotite, the canary-yellow crust of the Colorado Plateau, in beds through
 * the sandstone and terracotta under badlands. Both are radioactive, and bare in a cave they fill its still air with
 * radon ({@link com.mcremix.radiation.Radiation#SEEPS_RADON}).
 *
 * <p>Since 0.158.0 (the UV Lamp; Taran, 2026-12-28) three that glow under ultraviolet. Scheelite, calcium tungstate, and
 * powellite, calcium molybdate, are pale grains nobody notices by torchlight, so their ores are drawn as the plain rock
 * they are in ({@link #hidden}, {@link HiddenOreBlock}) and only a lamp finds them: scheelite glows blue-white and
 * powellite yellow, which is how prospectors have hunted them, at night, since the 1930s. Willemite, zinc's silicate,
 * grows in marble as at Franklin, New Jersey, and glows green beside the marble's red.
 *
 * <p>Since 0.169.0 (Taran, 2026-12-31: "make sphalerite the only mineral that comes out of sphalerite ore", and the same
 * of every other ore, with sources of their own for what used to come out beside it) an ore gives its own mineral and
 * nothing else, mined or crushed. Thirteen minerals that were the odd extra in another's ore got sources of their own.
 * Five lie in the ground where the real ones are dug ({@link Formation} says after which mines), as a player wants a mine
 * of each: fluorite in purple veins, heavy sand under beaches, columbite in pegmatite, borax in a dried-up lake's clay,
 * and sylvite in a red seam near the top of the rock salt. (Emerald, which a spodumene ore gave now and then as its beryl,
 * has vanilla's ore.)
 *
 * <p>Since 0.170.0 (Taran, 2026-12-31: "I didn't want to add ore that the player wouldn't care about", and "make the
 * useless ores like a treasure hunt") the other eight are in no ordinary ore body: barite, celestine, native bismuth,
 * wolframite, molybdenite, arsenopyrite, stibnite and calaverite each fill crystal pockets, found by following loose
 * crystals and stained rock to them ({@link com.mcremix.pockets.PocketStructure}). Their ores are what shows of one in
 * its outcrop, its thread and its walls, in vein quartz, or in the rock theirs grew in.
 */
public enum Mineral {
	BOG_IRON("bog_iron", Tier.SHOVEL, "esoterra_core:bog_iron", 1, 1, MUD, CLAY, DIRT, GRAVEL),
	HEMATITE("hematite", Tier.STONE, "esoterra_core:hematite", 1, 1, STONE, DEEPSLATE, GRANITE, TUFF, RED_SANDSTONE,
		TERRACOTTA, WHITE_TERRACOTTA, ORANGE_TERRACOTTA, YELLOW_TERRACOTTA, RED_TERRACOTTA, BROWN_TERRACOTTA,
		LIGHT_GRAY_TERRACOTTA, LIMESTONE, CALCITE, CRIMSITE, OCHRUM, BLACKSTONE, SMOOTH_SANDSTONE, SMOOTH_RED_SANDSTONE,
		PINK_TERRACOTTA, MAGENTA_TERRACOTTA, LIGHT_BLUE_TERRACOTTA),
	MAGNETITE("magnetite", Tier.STONE, "esoterra_core:magnetite", 1, 1, STONE, DEEPSLATE, TUFF, BASALT, SMOOTH_BASALT,
		BLACKSTONE, ANDESITE, DIORITE, ASURINE),
	MALACHITE("malachite", Tier.STONE, "esoterra_core:malachite", 1, 1, STONE, GRANITE, DIORITE, ANDESITE, TUFF, LIMESTONE,
		CALCITE, SANDSTONE, RED_SANDSTONE, TERRACOTTA, WHITE_TERRACOTTA, ORANGE_TERRACOTTA, YELLOW_TERRACOTTA,
		RED_TERRACOTTA, BROWN_TERRACOTTA, LIGHT_GRAY_TERRACOTTA, VERIDIUM, SMOOTH_SANDSTONE, SMOOTH_RED_SANDSTONE,
		PINK_TERRACOTTA, MAGENTA_TERRACOTTA, LIGHT_BLUE_TERRACOTTA),
	CHALCOPYRITE("chalcopyrite", Tier.STONE, "esoterra_core:chalcopyrite", 1, 1, STONE, DEEPSLATE, ANDESITE, DIORITE,
		GRANITE, TUFF, LIMESTONE, VERIDIUM, ASURINE),
	NATIVE_COPPER("native_copper", Tier.STONE, "esoterra_core:native_copper", 1, 1, BASALT, SMOOTH_BASALT, BLACKSTONE,
		SCORCHIA, SCORIA, ANDESITE),
	SPHALERITE("sphalerite", Tier.STONE, "esoterra_core:sphalerite", 1, 1, STONE, DEEPSLATE, LIMESTONE, CALCITE, DRIPSTONE,
		ASURINE),
	GOLD_QUARTZ("gold_quartz", Tier.IRON, "esoterra_core:gold_quartz", 1, 1, STONE, DEEPSLATE, GRANITE, DIORITE, ANDESITE,
		TUFF, BLACKSTONE, BASALT, SMOOTH_BASALT, TERRACOTTA, WHITE_TERRACOTTA, ORANGE_TERRACOTTA, YELLOW_TERRACOTTA,
		RED_TERRACOTTA, BROWN_TERRACOTTA, LIGHT_GRAY_TERRACOTTA, LIMESTONE, SCORCHIA, SCORIA, SMOOTH_SANDSTONE,
		SMOOTH_RED_SANDSTONE, PINK_TERRACOTTA, MAGENTA_TERRACOTTA, LIGHT_BLUE_TERRACOTTA),
	ILMENITE("ilmenite", Tier.STONE, "esoterra_core:ilmenite", 1, 1, DEEPSLATE, TUFF, BASALT, SMOOTH_BASALT, BLACKSTONE,
		SCORCHIA, SCORIA),
	PYRITE("pyrite", Tier.STONE, "esoterra_core:pyrite", 1, 1, STONE, DEEPSLATE, TUFF, GRANITE, DIORITE, ANDESITE, CALCITE,
		DRIPSTONE, LIMESTONE),
	SULFUR("sulfur", Tier.NONE, "esoterra_core:sulfur", 1, 2, STONE, DEEPSLATE, TUFF, BASALT, SMOOTH_BASALT, BLACKSTONE,
		SCORCHIA, SCORIA),
	COAL("coal", Tier.NONE, "minecraft:coal", 1, 1, STONE, DEEPSLATE, TUFF, SANDSTONE, RED_SANDSTONE, TERRACOTTA,
		WHITE_TERRACOTTA, ORANGE_TERRACOTTA, YELLOW_TERRACOTTA, RED_TERRACOTTA, BROWN_TERRACOTTA, LIGHT_GRAY_TERRACOTTA,
		LIMESTONE, OCHRUM, SMOOTH_SANDSTONE, SMOOTH_RED_SANDSTONE, PINK_TERRACOTTA, MAGENTA_TERRACOTTA,
		LIGHT_BLUE_TERRACOTTA),
	LAPIS("lapis", Tier.STONE, "minecraft:lapis_lazuli", 4, 9, CALCITE),
	DIAMOND("diamond", Tier.IRON, "minecraft:diamond", 1, 1, KIMBERLITE),
	CASSITERITE("cassiterite", Tier.STONE, "esoterra_core:cassiterite", 1, 1, STONE, DEEPSLATE, GRANITE, TUFF, DIORITE,
		ANDESITE, ASURINE, GRAVEL, SAND),
	GALENA("galena", Tier.STONE, "esoterra_core:galena", 1, 1, STONE, DEEPSLATE, TUFF, GRANITE, DIORITE, ANDESITE, LIMESTONE,
		CALCITE, DRIPSTONE, ASURINE, OCHRUM),
	ARMALCOLITE("armalcolite", Tier.IRON, "esoterra_core:armalcolite", 1, 1, SMOOTH_BASALT),
	NETHER_QUARTZ("nether_quartz", Tier.NONE, "minecraft:quartz", 1, 1, CRIMSITE),
	CINNABAR("cinnabar", Tier.NONE, "esoterra_core:cinnabar", 1, 2, STONE, DEEPSLATE, TUFF, BASALT, SMOOTH_BASALT,
		BLACKSTONE, SCORCHIA, SCORIA),
	CHROMITE("chromite", Tier.STONE, "esoterra_core:chromite", 1, 1, DEEPSLATE, TUFF, BASALT, SMOOTH_BASALT, BLACKSTONE,
		SCORCHIA, SCORIA),
	PENTLANDITE("pentlandite", Tier.STONE, "esoterra_core:pentlandite", 1, 1, DEEPSLATE, TUFF, BASALT, SMOOTH_BASALT,
		BLACKSTONE, SCORCHIA, SCORIA),
	SPODUMENE("spodumene", Tier.STONE, "esoterra_core:spodumene", 1, 1, PEGMATITE),
	LEPIDOLITE("lepidolite", Tier.STONE, "esoterra_core:lepidolite", 1, 1, PEGMATITE),
	POLLUCITE("pollucite", Tier.IRON, "esoterra_core:pollucite", 1, 1, PEGMATITE),
	URANINITE("uraninite", Tier.IRON, "esoterra_core:uraninite", 1, 1, STONE, DEEPSLATE, TUFF, GRANITE, ASURINE),
	CARNOTITE("carnotite", Tier.STONE, "esoterra_core:carnotite", 1, 2, SANDSTONE, RED_SANDSTONE, TERRACOTTA,
		WHITE_TERRACOTTA, ORANGE_TERRACOTTA, YELLOW_TERRACOTTA, RED_TERRACOTTA, BROWN_TERRACOTTA, LIGHT_GRAY_TERRACOTTA,
		SMOOTH_SANDSTONE, SMOOTH_RED_SANDSTONE, PINK_TERRACOTTA, MAGENTA_TERRACOTTA, LIGHT_BLUE_TERRACOTTA),
	SCHEELITE("scheelite", Tier.NONE, "esoterra_core:scheelite", 1, 1, STONE, DEEPSLATE, TUFF, GRANITE, DIORITE, ANDESITE,
		LIMESTONE, CALCITE, ASURINE),
	POWELLITE("powellite", Tier.NONE, "esoterra_core:powellite", 1, 1, STONE, DEEPSLATE, TUFF, GRANITE, DIORITE, ANDESITE,
		LIMESTONE, VERIDIUM, ASURINE),
	WILLEMITE("willemite", Tier.STONE, "esoterra_core:willemite", 1, 1, CALCITE),
	FLUORITE("fluorite", Tier.STONE, "esoterra_core:fluorite", 1, 1, STONE, DEEPSLATE, TUFF, GRANITE, DIORITE, ANDESITE,
		LIMESTONE, CALCITE, DRIPSTONE),
	BARITE("barite", Tier.STONE, "esoterra_core:barite", 1, 1, RED_SANDSTONE),
	CELESTINE("celestine", Tier.STONE, "esoterra_core:celestine", 1, 1, LIMESTONE),
	NATIVE_BISMUTH("native_bismuth", Tier.STONE, "esoterra_core:native_bismuth", 1, 1, VEIN_QUARTZ),
	WOLFRAMITE("wolframite", Tier.STONE, "esoterra_core:wolframite", 1, 1, VEIN_QUARTZ),
	HEAVY_SAND("heavy_sand", Tier.SHOVEL, "esoterra_core:heavy_sand", 1, 1, SAND),
	COLUMBITE("columbite", Tier.STONE, "esoterra_core:columbite", 1, 1, PEGMATITE),
	MOLYBDENITE("molybdenite", Tier.STONE, "esoterra_core:molybdenite", 1, 1, VEIN_QUARTZ),
	ARSENOPYRITE("arsenopyrite", Tier.STONE, "esoterra_core:arsenopyrite", 1, 1, VEIN_QUARTZ),
	STIBNITE("stibnite", Tier.STONE, "esoterra_core:stibnite", 1, 1, VEIN_QUARTZ),
	CALAVERITE("calaverite", Tier.IRON, "esoterra_core:calaverite", 1, 1, TUFF),
	BORAX("borax", Tier.SHOVEL, "esoterra_core:borax", 1, 2, CLAY),
	SYLVITE("sylvite", Tier.NONE, "esoterra_core:sylvite", 1, 2, ROCK_SALT);

	/** What it takes to mine one for its drops: a shovel, a flint (stone-tier) pickaxe, an iron one, or any pickaxe. */
	public enum Tier { NONE, SHOVEL, STONE, IRON }

	public final String id;
	public final Tier tier;
	/** The item an ore block of it drops, and how many before Fortune. */
	public final String drop;
	public final int dropMin, dropMax;
	public final List<Host> hosts;

	Mineral(String id, Tier tier, String drop, int dropMin, int dropMax, Host... hosts) {
		this.id = id;
		this.tier = tier;
		this.drop = drop;
		this.dropMin = dropMin;
		this.dropMax = dropMax;
		this.hosts = List.of(hosts);
	}

	/** The ore block's id in a rock: {@code hematite_ore} in stone, {@code deepslate_hematite_ore} in deepslate. */
	public String blockId(Host host) {
		return host == Host.STONE ? id + "_ore" : host.id + "_" + id + "_ore";
	}

	public boolean occursIn(Host host) {
		return hosts.contains(host);
	}

	/** Whether its ores can't be told from the rock they are in but by ultraviolet ({@link HiddenOreBlock}). */
	public boolean hidden() {
		return this == SCHEELITE || this == POWELLITE;
	}

	/**
	 * Whether a hillside or a cliff can cut a body of it open, so that its ores have a lean look for the edges of what
	 * shows ({@link OreBlock#LEAN}, 0.163.0): not what lies only deep down, in the Nether or on the moon, nor a diamond's
	 * single crystals.
	 */
	public boolean outcrops() {
		return !(hidden() || this == ILMENITE || this == SULFUR || this == DIAMOND || this == ARMALCOLITE
			|| this == NETHER_QUARTZ || this == CINNABAR || this == CHROMITE || this == PENTLANDITE || this == URANINITE);
	}

	/**
	 * The experience an ore of it drops when mined for its mineral, as vanilla's coal, lapis, diamond and nether quartz
	 * ores do.
	 */
	public int xpMin() {
		return switch (this) {
			case LAPIS, NETHER_QUARTZ -> 2;
			case DIAMOND -> 3;
			default -> 0;
		};
	}

	public int xpMax() {
		return switch (this) {
			case COAL -> 2;
			case LAPIS, NETHER_QUARTZ -> 5;
			case DIAMOND -> 7;
			default -> 0;
		};
	}
}
