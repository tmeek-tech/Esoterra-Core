package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.function.Supplier;

import com.mcremix.kinetics.PlateSteel;
import com.mcremix.kinetics.WeatheringMetalSlab;
import com.mcremix.kinetics.WeatheringMetalStairs;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.block.CopperRegistries;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plate steel's slabs and stairs and its waxed twins (0.153.0, {@link PlateSteel}): the blocks themselves are Create's
 * Block of Industrial Iron and Block of Weathered Iron, renamed. Each bright one rusts into its weathered one only while
 * wet or under rustier iron, and goes no further, as a Block of Steel does; an axe scrapes it back, and honeycomb or
 * paraffin wax seals either in a waxed twin that never changes. Everything is as hard as Create's blocks and sounds as
 * they do. Models, recipes, loot and text come from tools/gen_plate_steel.py.
 */
public class ModPlateSteel {
	private static final Supplier<Block> BRIGHT = () -> AllBlocks.INDUSTRIAL_IRON_BLOCK.get();
	private static final Supplier<Block> WEATHERED = () -> AllBlocks.WEATHERED_IRON_BLOCK.get();

	public static final BlockEntry<WeatheringMetalStairs> PLATE_STEEL_STAIRS = REGISTRATE
		.block("plate_steel_stairs", p -> new WeatheringMetalStairs(() -> BRIGHT.get().defaultBlockState(), p,
			WeatherState.UNAFFECTED))
		.initialProperties(BRIGHT::get)
		.simpleItem()
		.register();
	public static final BlockEntry<WeatheringMetalSlab> PLATE_STEEL_SLAB = REGISTRATE
		.block("plate_steel_slab", p -> new WeatheringMetalSlab(p, WeatherState.UNAFFECTED))
		.initialProperties(BRIGHT::get)
		.simpleItem()
		.register();
	public static final BlockEntry<WeatheringMetalStairs> WEATHERED_PLATE_STEEL_STAIRS = REGISTRATE
		.block("weathered_plate_steel_stairs", p -> new WeatheringMetalStairs(() -> WEATHERED.get().defaultBlockState(),
			p, WeatherState.EXPOSED))
		.initialProperties(WEATHERED::get)
		.simpleItem()
		.register();
	public static final BlockEntry<WeatheringMetalSlab> WEATHERED_PLATE_STEEL_SLAB = REGISTRATE
		.block("weathered_plate_steel_slab", p -> new WeatheringMetalSlab(p, WeatherState.EXPOSED))
		.initialProperties(WEATHERED::get)
		.simpleItem()
		.register();

	public static final BlockEntry<Block> WAXED_PLATE_STEEL = waxed("waxed_plate_steel", BRIGHT);
	public static final BlockEntry<StairBlock> WAXED_PLATE_STEEL_STAIRS = waxedStairs("waxed_plate_steel_stairs",
		WAXED_PLATE_STEEL, BRIGHT);
	public static final BlockEntry<SlabBlock> WAXED_PLATE_STEEL_SLAB = waxedSlab("waxed_plate_steel_slab", BRIGHT);
	public static final BlockEntry<Block> WAXED_WEATHERED_PLATE_STEEL = waxed("waxed_weathered_plate_steel", WEATHERED);
	public static final BlockEntry<StairBlock> WAXED_WEATHERED_PLATE_STEEL_STAIRS = waxedStairs(
		"waxed_weathered_plate_steel_stairs", WAXED_WEATHERED_PLATE_STEEL, WEATHERED);
	public static final BlockEntry<SlabBlock> WAXED_WEATHERED_PLATE_STEEL_SLAB = waxedSlab(
		"waxed_weathered_plate_steel_slab", WEATHERED);

	private static BlockEntry<Block> waxed(String name, Supplier<Block> like) {
		return REGISTRATE.block(name, Block::new)
			.initialProperties(like::get)
			.simpleItem()
			.register();
	}

	private static BlockEntry<StairBlock> waxedStairs(String name, BlockEntry<Block> full, Supplier<Block> like) {
		return REGISTRATE.block(name, p -> new StairBlock(() -> full.getDefaultState(), p))
			.initialProperties(like::get)
			.simpleItem()
			.register();
	}

	private static BlockEntry<SlabBlock> waxedSlab(String name, Supplier<Block> like) {
		return REGISTRATE.block(name, SlabBlock::new)
			.initialProperties(like::get)
			.simpleItem()
			.register();
	}

	public static void register() {
		// through vanilla's copper maps, as Blocks of Steel (ModBlocks.register): random ticks, axes, honeycomb, paraffin
		// wax and acid all work on them
		CopperRegistries.addWeathering(BRIGHT, WEATHERED);
		CopperRegistries.addWeathering(PLATE_STEEL_STAIRS::get, WEATHERED_PLATE_STEEL_STAIRS::get);
		CopperRegistries.addWeathering(PLATE_STEEL_SLAB::get, WEATHERED_PLATE_STEEL_SLAB::get);
		CopperRegistries.addWaxable(BRIGHT, WAXED_PLATE_STEEL::get);
		CopperRegistries.addWaxable(WEATHERED, WAXED_WEATHERED_PLATE_STEEL::get);
		CopperRegistries.addWaxable(PLATE_STEEL_STAIRS::get, WAXED_PLATE_STEEL_STAIRS::get);
		CopperRegistries.addWaxable(PLATE_STEEL_SLAB::get, WAXED_PLATE_STEEL_SLAB::get);
		CopperRegistries.addWaxable(WEATHERED_PLATE_STEEL_STAIRS::get, WAXED_WEATHERED_PLATE_STEEL_STAIRS::get);
		CopperRegistries.addWaxable(WEATHERED_PLATE_STEEL_SLAB::get, WAXED_WEATHERED_PLATE_STEEL_SLAB::get);
	}
}
