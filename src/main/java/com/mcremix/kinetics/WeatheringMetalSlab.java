package com.mcremix.kinetics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;

/** A slab of plate steel that rusts as its block does ({@link SteelWeathering}); waxed, it is a plain slab. */
public class WeatheringMetalSlab extends SlabBlock implements SteelWeathering {
	private final WeatherState stage;

	public WeatheringMetalSlab(Properties properties, WeatherState stage) {
		super(properties);
		this.stage = stage;
	}

	@Override
	public WeatherState getAge() {
		return stage;
	}

	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return WeatheringCopper.getNext(state.getBlock()).isPresent();
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		SteelWeathering.rustTick(state, level, pos, random, stage);
	}
}
