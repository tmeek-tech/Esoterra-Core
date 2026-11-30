package com.mcremix.kinetics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block of steel or titanium that weathers (0.65.0, Taran: "add weathered versions of steel and titanium blocks"):
 * steel to its first spots of rust, as steel parts do, and titanium to a dull face stained by its thickening oxide.
 * Each weathers only while wet, steel also under rustier iron that rust runs down from, and no further than that one
 * stage ({@link Weathering#lastStage}). It hooks into vanilla's copper maps ({@code ModBlocks.register}), so an axe
 * scrapes it back and honeycomb or paraffin wax seals it in a waxed twin, a plain block.
 */
public class WeatheringMetalBlock extends Block implements WeatheringCopper {
	public enum Metal {
		STEEL, TITANIUM;

		/** Steel's rust runs down onto the iron and steel below it ({@link Weathering#rustierAbove}); titanium's stain does not. */
		public boolean rusts() {
			return this == STEEL;
		}
	}

	private final Metal metal;
	private final WeatherState stage;

	public WeatheringMetalBlock(Properties properties, Metal metal, WeatherState stage) {
		super(properties);
		this.metal = metal;
		this.stage = stage;
	}

	public Metal metal() {
		return metal;
	}

	@Override
	public WeatherState getAge() {
		return stage;
	}

	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return WeatheringCopper.getNext(state.getBlock()).isPresent();
	}

	/** With fast weathering off: while wet, or for steel under rustier iron, it moves on at the pace of a lone copper block. */
	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (Weathering.isWet(state, level, pos) || metal.rusts() && Weathering.rustierAbove(level, pos, stage))
			Weathering.weatherAlone(state, level, pos, random);
	}
}
