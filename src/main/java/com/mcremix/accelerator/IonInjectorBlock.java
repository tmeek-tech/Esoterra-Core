package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The ion injector's heart, its ion source (0.135.0): it holds the beam's feed, {@link IonInjectorBlockEntity}. */
public class IonInjectorBlock extends FormedHeartBlock<IonInjectorBlockEntity> {
	public IonInjectorBlock(Properties properties) {
		super(properties);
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

	@Override
	public Class<IonInjectorBlockEntity> getBlockEntityClass() {
		return IonInjectorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends IonInjectorBlockEntity> getBlockEntityType() {
		return ModAccelerator.ION_INJECTOR_BE.get();
	}
}
