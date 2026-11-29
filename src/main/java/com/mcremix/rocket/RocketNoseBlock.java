package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The nose (0.47.0): the top of a rocket, three blocks across and five tall, a cone over the crew's cabin with
 * portholes round it and a hatch facing the way it was placed. Three sit inside. Used, it takes whoever used it
 * aboard; used from a seat inside, it starts the count, and used again by anyone, holds it
 * ({@link RocketNoseBlockEntity}).
 */
public class RocketNoseBlock extends RocketSectionBlock<RocketNoseBlockEntity> {
	public RocketNoseBlock(Properties properties) {
		super(properties, RocketSection.Kind.NOSE);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_45;
	}

	@Override
	protected boolean faces() {
		return true;
	}

	@Override
	public Class<RocketNoseBlockEntity> getBlockEntityClass() {
		return RocketNoseBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RocketNoseBlockEntity> getBlockEntityType() {
		return ModRocket.NOSE_BE.get();
	}
}
