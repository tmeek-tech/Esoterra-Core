package com.mcremix.platinum;

import com.mcremix.compat.PowerGridCompat;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnBlock;
import com.mcremix.oven.BeehiveOvenBlock;
import com.mcremix.pile.Piles;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * What a {@link ThermocoupleBlock thermocouple} reads of the block it is bolted to (0.126.0, card 50's pick): the
 * hottest of what it holds or burns. A tank or pipe by the fluids in it, at their own temperature; Power Grid's heaters
 * and anything with a thermal behaviour (its circuit parts, this mod's friction points) by theirs; a fire, a Furnace's
 * chamber or anything else that heats a basin by its heat, each heat read as a temperature in its middle. Nothing hot
 * reads as the air does, 20 C.
 */
public final class Thermocouples {
	/** What it reads with nothing hot there: the air. */
	public static final float AMBIENT = 20;
	/** The signal: one for every so many degrees, up to redstone's 15 (card 50: 15 at 1500 C). */
	public static final float DEGREES_PER_SIGNAL = 100;

	private Thermocouples() {}

	/** Its redstone signal at {@code celsius}: 1 for every 100 C, 15 at 1500 C and over. */
	public static int signal(float celsius) {
		return Math.max(0, Math.min(15, (int) Math.floor(celsius / DEGREES_PER_SIGNAL)));
	}

	/**
	 * A heat as a temperature, for what only says how hot it is, not its degrees: each in the middle of the heat's
	 * span as fluids are rated ({@link FluidHeat#fromKelvin}), so a Warm fire reads 250 C, a Hot one 700, a Searing
	 * one 1200 and a Blazing one 1500.
	 */
	public static float celsius(HeatLevel heat) {
		return switch (heat) {
			case COLD -> AMBIENT;
			case WARM -> 250;
			case HOT -> 700;
			case SEARING -> 1200;
			case BLAZING -> 1500;
		};
	}

	/**
	 * A fluid's temperature: its own, in kelvin, unless a heat tag rates it hotter than that, as some of other mods'
	 * fluids are, when it reads as that heat does.
	 */
	public static float celsius(FluidStack stack) {
		if (stack.isEmpty())
			return AMBIENT;
		int kelvin = stack.getFluid().getFluidType().getTemperature(stack);
		float own = kelvin - 273.15f;
		HeatLevel rated = FluidHeat.of(stack);
		return rated.ordinal() > FluidHeat.fromKelvin(kelvin).ordinal() ? Math.max(own, celsius(rated)) : own;
	}

	/** What a thermocouple bolted to {@code pos}, on its face toward {@code face}, reads, in degrees Celsius. */
	public static float read(Level level, BlockPos pos, Direction face) {
		float best = AMBIENT;
		BlockState state = level.getBlockState(pos);
		BlockEntity be = level.getBlockEntity(pos);

		// Power Grid's heaters and parts, and this mod's friction points, by their own temperature
		float thermal = PowerGridCompat.temperature(be);
		if (!Float.isNaN(thermal))
			best = Math.max(best, thermal);

		// a graphite pile by its graphite, a fuel channel by its slug if that is hotter (0.132.0)
		float pile = Piles.celsius(level, pos);
		if (!Float.isNaN(pile))
			best = Math.max(best, pile);

		// a pipe by what flows through it
		FluidTransportBehaviour pipe = BlockEntityBehaviour.get(level, pos, FluidTransportBehaviour.TYPE);
		if (pipe != null)
			for (Direction side : Direction.values()) {
				PipeConnection.Flow flow = pipe.getFlow(side);
				if (flow != null && !flow.fluid.isEmpty())
					best = Math.max(best, celsius(flow.fluid));
			}

		// anything that holds fluid by what it holds: a tank, a basin, a furnace's tanks
		if (be != null) {
			IFluidHandler handler = be.getCapability(ForgeCapabilities.FLUID_HANDLER, face).orElse(null);
			if (handler == null)
				handler = be.getCapability(ForgeCapabilities.FLUID_HANDLER, null).orElse(null);
			if (handler != null)
				for (int tank = 0; tank < handler.getTanks(); tank++)
					best = Math.max(best, celsius(handler.getFluidInTank(tank)));
		}

		// a fire by its heat: a Furnace by its chamber, a beehive oven by its glow, anything else by what it gives a basin
		HeatLevel heat = HeatSources.heatAt(level, pos);
		if (state.getBlock() instanceof KilnBlock)
			heat = HeatLevel.max(heat, HeatLevel.byId(state.getValue(KilnBlock.HEAT)));
		if (state.getBlock() instanceof BeehiveOvenBlock)
			heat = HeatLevel.max(heat, HeatLevel.byId(state.getValue(BeehiveOvenBlock.HEAT)));
		if (heat != HeatLevel.COLD)
			best = Math.max(best, celsius(heat));
		return best;
	}
}
