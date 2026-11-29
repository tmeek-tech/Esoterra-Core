package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A kerosene or a liquid oxygen tank section (0.47.0, Taran's card: separate tanks, as real rockets have): three blocks
 * across and two tall, holding {@link RocketPlan#TANK_CAPACITY} mB of the one fuel. Pipes fill it from any side, or
 * the launch pad under its rocket fills every tank at once.
 */
public class RocketTankBlock extends RocketSectionBlock<RocketTankBlockEntity> {
	public RocketTankBlock(Properties properties, RocketSection.Kind kind) {
		super(properties, kind);
	}

	public static RocketTankBlock kerosene(Properties properties) {
		return new RocketTankBlock(properties, RocketSection.Kind.KEROSENE_TANK);
	}

	public static RocketTankBlock oxygen(Properties properties) {
		return new RocketTankBlock(properties, RocketSection.Kind.OXYGEN_TANK);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_18;
	}

	@Override
	public Class<RocketTankBlockEntity> getBlockEntityClass() {
		return RocketTankBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RocketTankBlockEntity> getBlockEntityType() {
		return kind == RocketSection.Kind.KEROSENE_TANK ? ModRocket.KEROSENE_TANK_BE.get()
			: ModRocket.OXYGEN_TANK_BE.get();
	}
}
