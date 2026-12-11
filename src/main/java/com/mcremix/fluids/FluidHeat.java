package com.mcremix.fluids;

import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModTags;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

/**
 * How hot a fluid is, and how hot a fluid a pipe, pump or tank can hold, both on the Furnace's heat scale. Lava is Hot,
 * and molten metals go by their real melting points: zinc Hot; copper, gold and brass Searing; iron, steel and netherite
 * Blazing. PVC holds only cold fluids, aluminium up to Warm, brass, iron and copper (Create's own fluid blocks) up to
 * Hot, steel up to Searing, and nothing is piped at Blazing: the crucible pours those. Both are tags, so packs can
 * rate other mods' fluids and blocks.
 * <p>
 * The cold end (stage 4): liquid air and liquid nitrogen are cryogenic, colder than {@link #CRYOGENIC_BELOW} K or
 * tagged {@code esoterra_core:cryogenic}, and steel, iron and PVC parts (the {@code esoterra_core:cracks_in_cold} block tag) crack in
 * that cold; copper, brass, aluminium and glass take it.
 * <p>
 * Bromine (0.123.0; card 32's pick) sets aluminium alight, as the two really do: an aluminium pipe, pump or tank holding
 * a fluid tagged {@code esoterra_core:burns_aluminium} goes as it would holding something too hot for it, glowing,
 * smoking and running molten ({@link #attacks}). Every other metal holds it.
 * <p>
 * Liquid gallium (0.124.0; card 38's pick) crumbles aluminium, as it really does, getting in between its grains: an
 * aluminium pipe, pump or tank holding a fluid tagged {@code esoterra_core:crumbles_aluminium} sheds grey crumbs for
 * about five seconds and falls to pieces, with no glow and no metal to run ({@link #crumbles},
 * {@link Overheating#check(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, BlockState, int, int,
 * boolean, boolean, boolean, int, Runnable)}).
 */
public class FluidHeat {
	/** Kelvin below which a fluid is cryogenic, whatever its tags. */
	public static final int CRYOGENIC_BELOW = 150;

	/**
	 * A fluid's heat: its {@code esoterra_core:heat/*} tag, or failing that its temperature in kelvin, so other mods' fluids
	 * are rated without a tag (water and Create's fluids are 300 K, lava 1300 K).
	 */
	public static HeatLevel of(Fluid fluid) {
		if (fluid.is(ModTags.Fluids.HEAT_BLAZING))
			return HeatLevel.BLAZING;
		if (fluid.is(ModTags.Fluids.HEAT_SEARING))
			return HeatLevel.SEARING;
		if (fluid.is(ModTags.Fluids.HEAT_HOT))
			return HeatLevel.HOT;
		if (fluid.is(ModTags.Fluids.HEAT_WARM))
			return HeatLevel.WARM;
		return fromKelvin(fluid.getFluidType().getTemperature());
	}

	public static HeatLevel of(FluidStack stack) {
		return stack.isEmpty() ? HeatLevel.COLD : of(stack.getFluid());
	}

	public static HeatLevel fromKelvin(int kelvin) {
		if (kelvin > 1600)
			return HeatLevel.BLAZING;
		if (kelvin > 1300)
			return HeatLevel.SEARING;
		if (kelvin > 700)
			return HeatLevel.HOT;
		if (kelvin > 350)
			return HeatLevel.WARM;
		return HeatLevel.COLD;
	}

	/** The hottest fluid a block can hold, or null if it is not rated and holds anything. */
	@Nullable
	public static HeatLevel ceiling(BlockState state) {
		if (state.is(ModTags.Blocks.FLUID_CEILING_COLD))
			return HeatLevel.COLD;
		if (state.is(ModTags.Blocks.FLUID_CEILING_WARM))
			return HeatLevel.WARM;
		if (state.is(ModTags.Blocks.FLUID_CEILING_HOT))
			return HeatLevel.HOT;
		if (state.is(ModTags.Blocks.FLUID_CEILING_SEARING))
			return HeatLevel.SEARING;
		return null;
	}

	/** Whether a block holding this fluid overheats, or burns as aluminium does in bromine. */
	public static boolean tooHot(BlockState holder, FluidStack fluid) {
		if (fluid.isEmpty())
			return false;
		HeatLevel ceiling = ceiling(holder);
		return ceiling != null && !ceiling.isAtLeast(of(fluid)) || attacks(holder, fluid.getFluid());
	}

	/**
	 * Whether a fluid sets the part holding it alight: bromine, or anything tagged {@code esoterra_core:burns_aluminium},
	 * in a part that melts as aluminium does ({@link FluidPartMaterial.Failure#MELTS}); or fluorine, or anything tagged
	 * {@code esoterra_core:eats_metal}, in any pipe, pump or tank but a nickel one (0.127.0, card 55's pick), each giving
	 * way in its own way: copper, brass, iron and steel burst, aluminium melts and PVC sags.
	 */
	public static boolean attacks(BlockState holder, Fluid fluid) {
		if (fluid.is(ModTags.Fluids.EATS_METAL))
			return FluidPartMaterial.of(holder) != FluidPartMaterial.NICKEL;
		return fluid.is(ModTags.Fluids.BURNS_ALUMINIUM)
			&& FluidPartMaterial.failureOf(holder) == FluidPartMaterial.Failure.MELTS;
	}

	/**
	 * Whether a fluid crumbles the part holding it: liquid gallium, or anything tagged
	 * {@code esoterra_core:crumbles_aluminium}, in a part made of aluminium ({@link FluidPartMaterial.Failure#MELTS}).
	 */
	public static boolean crumbles(BlockState holder, Fluid fluid) {
		return fluid.is(ModTags.Fluids.CRUMBLES_ALUMINIUM)
			&& FluidPartMaterial.failureOf(holder) == FluidPartMaterial.Failure.MELTS;
	}

	public static boolean crumbles(BlockState holder, FluidStack fluid) {
		return !fluid.isEmpty() && crumbles(holder, fluid.getFluid());
	}

	/** Whether a fluid is so cold it cracks steel, iron and PVC: its {@code esoterra_core:cryogenic} tag, or its temperature. */
	public static boolean cryogenic(Fluid fluid) {
		return fluid.is(ModTags.Fluids.CRYOGENIC) || fluid.getFluidType().getTemperature() < CRYOGENIC_BELOW;
	}

	public static boolean cryogenic(FluidStack stack) {
		return !stack.isEmpty() && cryogenic(stack.getFluid());
	}

	/** Whether a block cracks holding a cryogenic fluid: steel, iron and PVC pipes, pumps and tanks. */
	public static boolean cracksInCold(BlockState state) {
		return state.is(ModTags.Blocks.CRACKS_IN_COLD);
	}

	/** Whether a block holding this fluid cracks with the cold. */
	public static boolean tooCold(BlockState holder, FluidStack fluid) {
		return cryogenic(fluid) && cracksInCold(holder);
	}
}
