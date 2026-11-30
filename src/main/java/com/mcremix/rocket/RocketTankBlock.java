package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A kerosene, liquid oxygen or (0.54.0) liquid hydrogen tank section (0.47.0, Taran's card: separate tanks, as real
 * rockets have): three blocks across and two tall, holding {@link RocketPlan#TANK_CAPACITY} mB of the one fuel. Pipes fill it from any side, or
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

	/** Liquid hydrogen's tank (0.54.0), wrapped in blankets, venting what boils off. */
	public static RocketTankBlock hydrogen(Properties properties) {
		return new RocketTankBlock(properties, RocketSection.Kind.HYDROGEN_TANK);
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
		return switch (kind) {
			case KEROSENE_TANK -> ModRocket.KEROSENE_TANK_BE.get();
			case HYDROGEN_TANK -> ModRocket.HYDROGEN_TANK_BE.get();
			default -> ModRocket.OXYGEN_TANK_BE.get();
		};
	}
}
