package com.mcremix.lab;

import com.mcremix.registry.ModBlockEntities;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * A hand flask standing in a lab bench (Taran, 2026-11-30: "Can you make every piece of glassware something you can right
 * click onto a bench?"): a {@link FlaskItem} clicked onto an empty bench goes into it, holding what it held, and only
 * into a bench, as it is a thing to carry, not to set down anywhere. An empty hand lifts it back out, and Silk Touch
 * mines it whole, as the flask again with what it holds. See {@link FlaskBlockEntity}.
 */
public class FlaskBlock extends BenchGlassBlock<FlaskBlockEntity> {
	public FlaskBlock(Properties properties) {
		// as its model draws it: a pixel up, on its bench's base
		super(properties, Shapes.or(Block.box(4.5, 1, 4.5, 11.5, 8.5, 11.5), Block.box(5.5, 8.5, 5.5, 10.5, 10, 10.5),
			Block.box(6.75, 10, 6.75, 9.25, 15.25, 9.25)));
	}

	/** It goes only into a bench: clicked anywhere else, the flask stays in hand. */
	@Override
	protected BlockState placedState(BlockPlaceContext context) {
		return context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof LabBenchBlock
			? defaultBlockState() : null;
	}

	/** What it holds goes into the flask as a flask holds it, rather than as lab glass keeps its save. */
	@Override
	protected boolean keepIn(ItemStack item, BlockState state, KeepsContents piece) {
		if (!(piece instanceof FlaskBlockEntity flask) || flask.fluid().isEmpty())
			return false;
		FlaskItem.setContents(item, flask.fluid().copy());
		return true;
	}

	@Override
	public Class<FlaskBlockEntity> getBlockEntityClass() {
		return FlaskBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FlaskBlockEntity> getBlockEntityType() {
		return ModBlockEntities.FLASK.get();
	}
}
