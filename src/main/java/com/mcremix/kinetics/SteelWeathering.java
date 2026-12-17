package com.mcremix.kinetics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block of steel that rusts as a Block of Steel does ({@link WeatheringMetalBlock}): only while wet or under rustier
 * iron, and only to its first stage, spotted with rust ({@link Weathering#lastStage}). Blocks of Steel, and plate
 * steel's slabs and stairs ({@link WeatheringMetalSlab}, {@link WeatheringMetalStairs}); Create's two blocks of plate
 * steel are plain blocks, which {@link PlateSteel} answers for.
 */
public interface SteelWeathering extends WeatheringCopper {

	/**
	 * One random tick with fast weathering off: while wet, or under rustier iron, it moves on at the pace of a lone
	 * copper block.
	 */
	static void rustTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, WeatherState stage) {
		if (Weathering.isWet(state, level, pos) || Weathering.rustierAbove(level, pos, stage))
			Weathering.weatherAlone(state, level, pos, random);
	}
}
