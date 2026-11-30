package com.mcremix.lab;

import com.mcremix.registry.ModBlockEntities;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.Shapes;

/** A settling flask: a wide-bottomed flask left to stand cool. See {@link SettlingFlaskBlockEntity}. */
public class SettlingFlaskBlock extends BenchGlassBlock<SettlingFlaskBlockEntity> {
	public SettlingFlaskBlock(Properties properties) {
		super(properties, Shapes.or(Block.box(2.5, 0, 2.5, 13.5, 7, 13.5), Block.box(5, 7, 5, 11, 13, 11),
			Block.box(6, 13, 6, 10, 16, 10)));
	}

	@Override
	public Class<SettlingFlaskBlockEntity> getBlockEntityClass() {
		return SettlingFlaskBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SettlingFlaskBlockEntity> getBlockEntityType() {
		return ModBlockEntities.SETTLING_FLASK.get();
	}
}
