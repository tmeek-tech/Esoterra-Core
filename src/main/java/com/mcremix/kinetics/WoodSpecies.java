package com.mcremix.kinetics;

import java.util.function.Supplier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The woods wooden parts are cut from. They share wood's limits and only look like their wood, so a spruce drawbridge
 * turns on spruce shafts; crimson and warped, like their planks, do not burn.
 */
public enum WoodSpecies {
	OAK("oak", () -> Blocks.STRIPPED_OAK_LOG, () -> Blocks.OAK_PLANKS, false),
	SPRUCE("spruce", () -> Blocks.STRIPPED_SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS, false),
	BIRCH("birch", () -> Blocks.STRIPPED_BIRCH_LOG, () -> Blocks.BIRCH_PLANKS, false),
	JUNGLE("jungle", () -> Blocks.STRIPPED_JUNGLE_LOG, () -> Blocks.JUNGLE_PLANKS, false),
	ACACIA("acacia", () -> Blocks.STRIPPED_ACACIA_LOG, () -> Blocks.ACACIA_PLANKS, false),
	DARK_OAK("dark_oak", () -> Blocks.STRIPPED_DARK_OAK_LOG, () -> Blocks.DARK_OAK_PLANKS, false),
	MANGROVE("mangrove", () -> Blocks.STRIPPED_MANGROVE_LOG, () -> Blocks.MANGROVE_PLANKS, false),
	CHERRY("cherry", () -> Blocks.STRIPPED_CHERRY_LOG, () -> Blocks.CHERRY_PLANKS, false),
	BAMBOO("bamboo", () -> Blocks.STRIPPED_BAMBOO_BLOCK, () -> Blocks.BAMBOO_PLANKS, false),
	CRIMSON("crimson", () -> Blocks.STRIPPED_CRIMSON_STEM, () -> Blocks.CRIMSON_PLANKS, true),
	WARPED("warped", () -> Blocks.STRIPPED_WARPED_STEM, () -> Blocks.WARPED_PLANKS, true);

	public final String id;
	/** The block a part takes its sound, map colour and hardness from: its wood's stripped log. */
	public final Supplier<Block> strippedLog;
	/** Its planks, which its chest and crafting table are made from and sound and look like (wood/). */
	public final Supplier<Block> planks;
	public final boolean fireproof;

	WoodSpecies(String id, Supplier<Block> strippedLog, Supplier<Block> planks, boolean fireproof) {
		this.id = id;
		this.strippedLog = strippedLog;
		this.planks = planks;
		this.fireproof = fireproof;
	}
}
