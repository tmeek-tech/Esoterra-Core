package com.mcremix.kinetics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block of steel that weathers. 0.65.0 added it after Taran asked to "add weathered versions of steel and titanium
 * blocks".
 * <ul>
 * <li>It rusts to its first spots of rust, as steel parts do, and no further than that one stage
 * ({@link Weathering#lastStage}).</li>
 * <li>It rusts only while wet, or under rustier iron that rust runs down from.</li>
 * <li>It hooks into vanilla's copper maps ({@code ModBlocks.register}). An axe scrapes it back, and honeycomb or
 * paraffin wax seals it in a waxed twin, which is a plain block.</li>
 * </ul>
 * Since 0.68.0 titanium blocks tint with heat instead ({@link TitaniumBlock}).
 */
public class WeatheringMetalBlock extends Block implements WeatheringCopper {
	private final WeatherState stage;

	public WeatheringMetalBlock(Properties properties, WeatherState stage) {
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

	/**
	 * With fast weathering off, it moves on at the pace of a lone copper block. It does so only while wet, or under
	 * rustier iron.
	 */
	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (Weathering.isWet(state, level, pos) || Weathering.rustierAbove(level, pos, stage))
			Weathering.weatherAlone(state, level, pos, random);
	}
}
