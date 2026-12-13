package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A target station's heart, its target chamber (0.135.0): it holds the wheel and the traps,
 * {@link TargetStationBlockEntity}.
 */
public class TargetStationBlock extends FormedHeartBlock<TargetStationBlockEntity> {
	public TargetStationBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Footprint footprint() {
		return TargetStationLayout.STATION;
	}

	@Override
	public int heart() {
		return TargetStationLayout.HEART;
	}

	@Override
	public Blueprint blueprint(BlockState state) {
		return TargetStationLayout.BLUEPRINT;
	}

	@Override
	public Class<TargetStationBlockEntity> getBlockEntityClass() {
		return TargetStationBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TargetStationBlockEntity> getBlockEntityType() {
		return ModAccelerator.TARGET_STATION_BE.get();
	}
}
