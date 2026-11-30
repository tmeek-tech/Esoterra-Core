package com.mcremix.kinetics;

import com.mcremix.fluids.FluidHeat;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * A block of titanium, plain or in one of titanium's temper colours ({@link Tints}). Taran asked for this in 0.68.0:
 * "Titanium should weather with heat instead and have three stages, each a different color".
 * <ul>
 * <li>It never weathers in the rain.</li>
 * <li>Beside heat it tints as plating does in a Furnace: gold at Hot, purple at Searing and blue at Blazing
 * ({@link Tints#fired}).</li>
 * <li>It moves one stage on each random tick until it is as deep as the hottest thing touching it allows. Heat comes
 * from a fire, a heater or a burner on any side, or from a hot liquid beside it, such as lava or spilled molten
 * metal.</li>
 * <li>A tint only goes deeper. Only hydrochloric acid strips it back to plain ({@link Weathering#bare}). There is no
 * wax, as with titanium parts.</li>
 * <li>A Furnace fires one as it fires plating.</li>
 * </ul>
 */
public class TitaniumBlock extends Block {
	private final WeatherState tint;

	public TitaniumBlock(WeatherState tint, Properties properties) {
		super(properties);
		this.tint = tint;
	}

	public WeatherState tint() {
		return tint;
	}

	/** Blue is as deep as titanium's colours go. */
	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return tint != WeatherState.OXIDIZED;
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (Tints.fired(heatAround(level, pos)).ordinal() > tint.ordinal())
			level.setBlockAndUpdate(pos,
				ModBlocks.titaniumBlock(WeatherState.values()[tint.ordinal() + 1]).getDefaultState());
	}

	/** The heat of the hottest thing touching {@code pos}: a source on any side, or a hot liquid there. */
	public static HeatLevel heatAround(BlockGetter level, BlockPos pos) {
		HeatLevel heat = HeatLevel.COLD;
		for (Direction d : Direction.values()) {
			BlockPos next = pos.relative(d);
			heat = HeatLevel.max(heat, HeatSources.heatAt(level, next));
			FluidState fluid = level.getFluidState(next);
			if (!fluid.isEmpty())
				heat = HeatLevel.max(heat, FluidHeat.of(fluid.getType()));
		}
		return heat;
	}
}
