package com.mcremix.oil;

import com.mcremix.registry.ModOil;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The diesel engine (the distillation design, stage 3; Taran: an old stationary engine, cranked to start). Its
 * cylinder points out of its front, and its shaft, with the flywheel on it, runs across it and out of both sides. Fuel
 * goes into its back or bottom, or by bucket. See {@link DieselEngineBlockEntity}.
 */
public class DieselEngineBlock extends FuelEngineBlock<DieselEngineBlockEntity> {
	public DieselEngineBlock(Properties properties) {
		super(properties, box(1, 0, 1, 15, 16, 15));
	}

	@Override
	public Class<DieselEngineBlockEntity> getBlockEntityClass() {
		return DieselEngineBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DieselEngineBlockEntity> getBlockEntityType() {
		return ModOil.DIESEL_ENGINE_BE.get();
	}
}
