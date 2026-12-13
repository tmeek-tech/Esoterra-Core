package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** The ion injector's foot, its solenoid (0.135.0). */
public class IonInjectorPartBlock extends FormedPartBlock {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, IonInjectorLayout.PARTS - 1);

	public IonInjectorPartBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART;
	}

	@Override
	public Footprint footprint() {
		return IonInjectorLayout.INJECTOR;
	}

	@Override
	public int heart() {
		return IonInjectorLayout.HEART;
	}

	@Override
	public Blueprint blueprint(BlockState state) {
		return IonInjectorLayout.BLUEPRINT;
	}
}
