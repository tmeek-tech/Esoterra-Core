package com.mcremix.kinetics;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stairs of plate steel that rust as their block does ({@link SteelWeathering}); waxed, they are plain stairs. Stairs
 * hand their random ticks to the block they are cut from, which for Create's plate steel would do nothing, so these
 * keep their own.
 */
public class WeatheringMetalStairs extends StairBlock implements SteelWeathering {
	private final WeatherState stage;

	public WeatheringMetalStairs(Supplier<BlockState> base, Properties properties, WeatherState stage) {
		super(base, properties);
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
