package com.mcremix.platinum;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;

import net.minecraftforge.fluids.FluidStack;

/**
 * The palladium membrane's rules (0.126.0, card 49's pick; {@link PalladiumMembraneBlockEntity}): hot palladium lets
 * hydrogen through it and nothing else, as the hydrogen dissolves into the metal on one side and comes out of the other,
 * so fuel gas fed in at an end leaves its hydrogen at the top and its methane at the ends. Below Hot it splits nothing,
 * and hydrogen in it cold turns the palladium to a brittle hydride that cracks (pure palladium does so below about
 * 300 C, which is why real membranes are palladium and silver). Cracked, it parts nothing and takes nothing in until a
 * palladium foil mends it.
 */
public final class PalladiumMembrane {
	/** What each of its tanks holds: what goes in, what comes through the top, and what's left at the ends. */
	public static final int CAPACITY = 1000;
	/** Ticks hydrogen can sit in it below Hot before it cracks: five seconds. */
	public static final int CRACK_TICKS = 100;

	/**
	 * One page of JEI's: what a membrane takes, and what it parts it into, at least as hot as {@code heat}. Fuel gas is
	 * methane and hydrogen, a part of each, so it parts half and half.
	 */
	public record Split(FluidStack feed, FluidStack through, FluidStack left, HeatLevel heat) {}

	private PalladiumMembrane() {}

	public static List<Split> splits() {
		return List.of(new Split(Chemical.FUEL_GAS.stack(100), Chemical.HYDROGEN.stack(50), Chemical.METHANE.stack(50),
			HeatLevel.HOT));
	}

	/** The split of {@code feed}, or null if it parts nothing of it. */
	@Nullable
	public static Split splitOf(FluidStack feed) {
		for (Split split : splits())
			if (split.feed().isFluidEqual(feed))
				return split;
		return null;
	}

	/** Whether it is hot enough to part anything, and to hold hydrogen without cracking: Hot or hotter. */
	public static boolean hot(HeatLevel heat) {
		return heat.isAtLeast(HeatLevel.HOT);
	}

	/** Whether it takes {@code stack} in at an end: fuel gas. */
	public static boolean takes(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.FUEL_GAS.fluid());
	}

	/** mB a tick it splits at {@code heat}: none below Hot, then 4, doubling with each heat hotter. */
	public static int rate(HeatLevel heat) {
		return switch (heat) {
			case COLD, WARM -> 0;
			case HOT -> 4;
			case SEARING -> 8;
			case BLAZING -> 16;
		};
	}

	/** Whether {@code stack} carries hydrogen, which cracks it cold: hydrogen itself, or fuel gas. */
	public static boolean hydrogenIn(FluidStack stack) {
		return !stack.isEmpty() && (stack.getFluid().isSame(Chemical.HYDROGEN.fluid()) || takes(stack));
	}
}
