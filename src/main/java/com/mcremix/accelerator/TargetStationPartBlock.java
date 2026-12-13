package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Every block of a target station but its target chamber (0.135.0). */
public class TargetStationPartBlock extends FormedPartBlock {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, TargetStationLayout.PARTS - 1);

	public TargetStationPartBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART;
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
}
