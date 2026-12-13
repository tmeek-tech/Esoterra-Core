package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Every block of an RF cavity but its heart, the amplifier (0.135.0). */
public class RfCavityPartBlock extends FormedPartBlock {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, RfCavityLayout.PARTS - 1);

	public RfCavityPartBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART;
	}

	@Override
	public Footprint footprint() {
		return RfCavityLayout.CAVITY;
	}

	@Override
	public int heart() {
		return RfCavityLayout.HEART;
	}

	@Override
	public Blueprint blueprint(BlockState state) {
		return RfCavityLayout.BLUEPRINT;
	}
}
