package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.function.Supplier;

import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.SectionCoreBlock;
import com.mcremix.assembly.SectionCoreItem;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registers a multiblock's core and the item that sets it down (0.63.0): the core is {@code <name>_core}, the item
 * keeps the multiblock's own name, {@code <name>}, which its whole used to be set down by. The core is a plain block,
 * as hard as the multiblock, that a pickaxe takes.
 */
public final class Cores {
	private Cores() {}

	public static BlockEntry<SectionCoreBlock> core(String name, Supplier<Blueprint> blueprint,
		NonNullSupplier<? extends Block> named, MapColor colour, SoundType sound) {
		return core(name, p -> new SectionCoreBlock(p, blueprint, named), colour, sound);
	}

	public static <B extends SectionCoreBlock> BlockEntry<B> core(String name,
		NonNullFunction<BlockBehaviour.Properties, B> factory, MapColor colour, SoundType sound) {
		return REGISTRATE.block(name + "_core", factory)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(colour).sound(sound).strength(5f, 6f).requiresCorrectToolForDrops())
			.register();
	}

	public static ItemEntry<SectionCoreItem> item(String name, NonNullSupplier<? extends SectionCoreBlock> core,
		NonNullSupplier<? extends Block> named) {
		return REGISTRATE.item(name, p -> new SectionCoreItem(core.get(), p, named)).register();
	}
}
