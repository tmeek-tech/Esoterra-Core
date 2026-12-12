package com.mcremix.uranium;

import com.mcremix.fluids.Chemical;

import net.minecraftforge.fluids.FluidStack;

/**
 * Radium's emanation (0.131.0, card 98's pick): radium solution in a vat fills the vat's top with radon-laden gas, the
 * hydrogen and oxygen its rays split from the water carrying the radon its radium decays into, a third of a millibucket
 * a second for each bucket of solution. Pipes draw it off as they draw off anything a vat has made; left there, it
 * stops building at a tenth of a bucket for each bucket of solution, the radon in it decaying as fast as more comes.
 * The vat keeps the solution: nothing draws it out. Liquid nitrogen in a second vat freezes the radon out of the gas.
 */
public final class Emanation {
	/** mB of emanation a second for each bucket of radium solution: twenty a minute. */
	public static final double PER_BUCKET_SECOND = 1 / 3.0;
	/** The most emanation a vat holds for each bucket of solution in it. */
	public static final int MOST_PER_BUCKET = 100;

	private Emanation() {}

	public static boolean isSolution(FluidStack fluid) {
		return !fluid.isEmpty() && Chemical.of(fluid.getFluid()) == Chemical.RADIUM_SOLUTION;
	}

	public static boolean isEmanation(FluidStack fluid) {
		return !fluid.isEmpty() && Chemical.of(fluid.getFluid()) == Chemical.RADIUM_EMANATION;
	}

	/** mB a second from {@code solution} mB of radium solution. */
	public static double perSecond(int solution) {
		return solution / 1000.0 * PER_BUCKET_SECOND;
	}

	/** The most emanation a vat holds over {@code solution} mB of radium solution. */
	public static int most(int solution) {
		return Math.max(1, solution * MOST_PER_BUCKET / 1000);
	}

	public static FluidStack stack(int amount) {
		return Chemical.RADIUM_EMANATION.stack(amount);
	}
}
