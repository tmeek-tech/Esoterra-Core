package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.SectionCoreBlock;
import com.mcremix.assembly.SectionCoreBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

/**
 * Multiblocks built a block at a time (0.63.0): the block entity every multiblock's core shares, and the list of the
 * cores. The cores themselves are registered beside their multiblocks ({@link Cores}).
 */
public final class ModAssembly {
	public static final BlockEntityEntry<SectionCoreBlockEntity> CORE_BE = REGISTRATE
		.blockEntity("section_core", SectionCoreBlockEntity::new)
		.validBlocks(ModBlocks.ARC_FURNACE_CORE, ModBlastFurnace.HEARTH_CORE, ModBlastFurnace.BOSH_CORE,
			ModBlastFurnace.STACK_CORE, ModBlastFurnace.TOP_CORE, ModBlastFurnace.STOVE_CORE, ModRocket.LAUNCH_PAD_CORE,
			ModRocket.ENGINE_CORE, ModRocket.KEROSENE_TANK_CORE, ModRocket.OXYGEN_TANK_CORE,
			ModRocket.HYDROGEN_TANK_CORE, ModRocket.DECOUPLER_CORE, ModRocket.CARGO_HOLD_CORE, ModRocket.NOSE_CORE)
		.register();

	private ModAssembly() {}

	/** Every multiblock's core, in the order they were registered. */
	public static List<BlockEntry<? extends SectionCoreBlock>> cores() {
		return List.of(ModBlocks.ARC_FURNACE_CORE, ModBlastFurnace.HEARTH_CORE, ModBlastFurnace.BOSH_CORE,
			ModBlastFurnace.STACK_CORE, ModBlastFurnace.TOP_CORE, ModBlastFurnace.STOVE_CORE, ModRocket.LAUNCH_PAD_CORE,
			ModRocket.ENGINE_CORE, ModRocket.KEROSENE_TANK_CORE, ModRocket.OXYGEN_TANK_CORE,
			ModRocket.HYDROGEN_TANK_CORE, ModRocket.DECOUPLER_CORE, ModRocket.CARGO_HOLD_CORE, ModRocket.NOSE_CORE);
	}

	/** Every multiblock's blueprint. */
	public static List<Blueprint> blueprints() {
		List<Blueprint> list = new ArrayList<>();
		for (BlockEntry<? extends SectionCoreBlock> core : cores())
			list.add(core.get().blueprint());
		return list;
	}

	public static void register() {}
}
