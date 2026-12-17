package com.mcremix.kinetics;

import javax.annotation.Nullable;

import com.mcremix.mixin.BlockAccessor;
import com.mcremix.registry.ModPlateSteel;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;

/**
 * Plate steel (0.153.0, Taran: "Can you rename block of industrial iron to plate steel, change its recipe so four
 * blocks of steel crafts 8 plate steel, and make slab and stair variations of it? Make plate steel weather into block
 * of weathered iron but rename it to weathered plate steel."): Create's Block of Industrial Iron and Block of Weathered
 * Iron, renamed, made from steel and rusting one into the other as a Block of Steel rusts, only while wet or under
 * rustier iron. Create's two are plain blocks with no stage of their own, so they are answered for here; the slabs,
 * stairs and waxed twins are this mod's ({@link ModPlateSteel}).
 */
public final class PlateSteel {
	/**
	 * Create's two blocks and this mod's waxed twins of them, kept once the game is set up ({@link #setup}). Until then
	 * nothing is plate steel: these are asked about every block from vanilla's own start-up on, while its block states
	 * are cached, long before Create's blocks exist.
	 */
	@Nullable
	private static Block bright, weathered, waxed, waxedWeathered;

	private PlateSteel() {}

	/** Create's bright or weathered plate steel. */
	public static boolean isCreates(Block block) {
		return block == bright || block == weathered;
	}

	/** Bright plate steel, Create's industrial iron, which rusts while wet. */
	public static boolean rusts(Block block) {
		return block == bright;
	}

	/** The rust stage of Create's plate steel, or null for anything else. */
	@Nullable
	public static WeatherState stage(Block block) {
		if (block == bright)
			return WeatherState.UNAFFECTED;
		if (block == weathered)
			return WeatherState.EXPOSED;
		return null;
	}

	/**
	 * A whole block of plate steel in any form, bright or weathered, waxed or not: what a multiblock built of plate steel
	 * takes, so a yoke left out in the rain still forms.
	 */
	public static boolean isBlock(Block block) {
		return isCreates(block) || block == waxed || block == waxedWeathered;
	}

	/** Bright plate steel, as a multiblock gives it back. */
	public static Block bright() {
		return AllBlocks.INDUSTRIAL_IRON_BLOCK.get();
	}

	/** Once every block is registered: keeps plate steel's blocks, and names Create's. */
	public static void setup() {
		bright = AllBlocks.INDUSTRIAL_IRON_BLOCK.get();
		weathered = AllBlocks.WEATHERED_IRON_BLOCK.get();
		waxed = ModPlateSteel.WAXED_PLATE_STEEL.get();
		waxedWeathered = ModPlateSteel.WAXED_WEATHERED_PLATE_STEEL.get();
		rename();
	}

	/**
	 * Gives Create's blocks plate steel's names. Another mod's names can't be put over Create's in a lang file: Forge
	 * reads one mod's file for each namespace, whichever comes first, so the blocks are given keys of this mod's
	 * instead. Their windows, made from plate steel, go by it too.
	 */
	private static void rename() {
		name(AllBlocks.INDUSTRIAL_IRON_BLOCK.get(), "plate_steel");
		name(AllBlocks.WEATHERED_IRON_BLOCK.get(), "weathered_plate_steel");
		name(AllPaletteBlocks.INDUSTRIAL_IRON_WINDOW.get(), "plate_steel_window");
		name(AllPaletteBlocks.INDUSTRIAL_IRON_WINDOW_PANE.get(), "plate_steel_window_pane");
		name(AllPaletteBlocks.WEATHERED_IRON_WINDOW.get(), "weathered_plate_steel_window");
		name(AllPaletteBlocks.WEATHERED_IRON_WINDOW_PANE.get(), "weathered_plate_steel_window_pane");
	}

	private static void name(Block block, String name) {
		((BlockAccessor) block).esoterra_core$setDescriptionId("block.esoterra_core." + name);
	}
}
