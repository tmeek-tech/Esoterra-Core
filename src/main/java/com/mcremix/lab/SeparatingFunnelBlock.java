package com.mcremix.lab;

import com.mcremix.registry.ModBlockEntities;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * A separating funnel, its tap pointing down to whatever is under it; in a lab bench, it hangs in a ring on the
 * bench's rod. See {@link SeparatingFunnelBlockEntity}.
 */
public class SeparatingFunnelBlock extends BenchGlassBlock<SeparatingFunnelBlockEntity> {
	public SeparatingFunnelBlock(Properties properties) {
		super(properties, Shapes.or(Block.box(4, 4, 4, 12, 14, 12), Block.box(7, 0, 7, 9, 4, 9),
			Block.box(6.5, 14, 6.5, 9.5, 16, 9.5)));
	}

	@Override
	public Class<SeparatingFunnelBlockEntity> getBlockEntityClass() {
		return SeparatingFunnelBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SeparatingFunnelBlockEntity> getBlockEntityType() {
		return ModBlockEntities.SEPARATING_FUNNEL.get();
	}
}
