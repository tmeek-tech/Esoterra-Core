package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The decoupler (0.54.0, staging): a ring three blocks across and one tall, set on top of a stage's tanks with the
 * next stage's engine standing on it. When the stage under it burns dry its bolts let go, and the stage drops away
 * with it, lost, as most real stages are (Taran's card); the engine over it lights.
 */
public class RocketDecouplerBlock extends RocketSectionBlock<RocketPartBlockEntity> {
	public RocketDecouplerBlock(Properties properties) {
		super(properties, RocketSection.Kind.DECOUPLER);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_9;
	}

	@Override
	public Class<RocketPartBlockEntity> getBlockEntityClass() {
		return RocketPartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RocketPartBlockEntity> getBlockEntityType() {
		return ModRocket.DECOUPLER_BE.get();
	}
}
