package com.mcremix.kinetics;

import java.util.function.Supplier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The woods wooden parts are cut from. They share wood's limits and only look like their wood, so a spruce drawbridge
 * turns on spruce shafts; crimson and warped, like their planks, do not burn.
 */
public enum WoodSpecies {
	OAK("oak", () -> Blocks.STRIPPED_OAK_LOG, () -> Blocks.OAK_PLANKS, () -> Blocks.OAK_SLAB, false),
	SPRUCE("spruce", () -> Blocks.STRIPPED_SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_SLAB, false),
	BIRCH("birch", () -> Blocks.STRIPPED_BIRCH_LOG, () -> Blocks.BIRCH_PLANKS, () -> Blocks.BIRCH_SLAB, false),
	JUNGLE("jungle", () -> Blocks.STRIPPED_JUNGLE_LOG, () -> Blocks.JUNGLE_PLANKS, () -> Blocks.JUNGLE_SLAB, false),
	ACACIA("acacia", () -> Blocks.STRIPPED_ACACIA_LOG, () -> Blocks.ACACIA_PLANKS, () -> Blocks.ACACIA_SLAB, false),
	DARK_OAK("dark_oak", () -> Blocks.STRIPPED_DARK_OAK_LOG, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.DARK_OAK_SLAB, false),
	MANGROVE("mangrove", () -> Blocks.STRIPPED_MANGROVE_LOG, () -> Blocks.MANGROVE_PLANKS, () -> Blocks.MANGROVE_SLAB, false),
	CHERRY("cherry", () -> Blocks.STRIPPED_CHERRY_LOG, () -> Blocks.CHERRY_PLANKS, () -> Blocks.CHERRY_SLAB, false),
	BAMBOO("bamboo", () -> Blocks.STRIPPED_BAMBOO_BLOCK, () -> Blocks.BAMBOO_PLANKS, () -> Blocks.BAMBOO_SLAB, false),
	CRIMSON("crimson", () -> Blocks.STRIPPED_CRIMSON_STEM, () -> Blocks.CRIMSON_PLANKS, () -> Blocks.CRIMSON_SLAB, true),
	WARPED("warped", () -> Blocks.STRIPPED_WARPED_STEM, () -> Blocks.WARPED_PLANKS, () -> Blocks.WARPED_SLAB, true);

	public final String id;
	/** The block a part takes its sound, map colour and hardness from: its wood's stripped log. */
	public final Supplier<Block> strippedLog;
	/** Its planks, which its chest, crafting table and barrel are made from and sound and look like (wood/). */
	public final Supplier<Block> planks;
	/** Its slabs, which its barrel's head and foot are made from. */
	public final Supplier<Block> slab;
	public final boolean fireproof;

	WoodSpecies(String id, Supplier<Block> strippedLog, Supplier<Block> planks, Supplier<Block> slab, boolean fireproof) {
		this.id = id;
		this.strippedLog = strippedLog;
		this.planks = planks;
		this.slab = slab;
		this.fireproof = fireproof;
	}
}
