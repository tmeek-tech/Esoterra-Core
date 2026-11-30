package com.mcremix.assembly;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

/**
 * A multiblock's item (0.63.0): it sets down the multiblock's core ({@link SectionCoreBlock}), which the rest is built
 * round. It keeps the name and id the whole multiblock's item had, so its recipes, quests and tooltips are the same.
 */
public class SectionCoreItem extends BlockItem {
	/** The formed multiblock's block it is named after. */
	private final Supplier<? extends Block> named;

	public SectionCoreItem(Block core, Properties properties, Supplier<? extends Block> named) {
		super(core, properties);
		this.named = named;
	}

	@Override
	public String getDescriptionId() {
		return named.get().getDescriptionId();
	}

	public SectionCoreBlock core() {
		return (SectionCoreBlock) getBlock();
	}

	/** Set on top of a built section, a section's core goes square on it ({@link Blueprint#snap}), if there's room. */
	@Nullable
	@Override
	public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
		BlockPos at = context.getClickedPos();
		BlockPos core = core().blueprint().snap(context.getLevel(), at);
		if (core.equals(at) || !context.getLevel().isInWorldBounds(core)
			|| !context.getLevel().getBlockState(core).canBeReplaced(context))
			return context;
		return BlockPlaceContext.at(context, core, context.getClickedFace());
	}
}
