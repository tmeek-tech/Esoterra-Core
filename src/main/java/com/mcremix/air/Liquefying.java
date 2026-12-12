package com.mcremix.air;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;

import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

/**
 * What the expansion valve liquefies (the distillation design, stage 4: Taran's squeeze, chill, expand): a compressed
 * gas let through it expands and cools so hard that one part in {@link #LIQUID_SHARE} of it turns liquid, and the rest
 * comes out as the gas again, cold, to go round once more.
 */
public final class Liquefying {
	/** One part in this many of what goes through turns liquid. */
	public static final int LIQUID_SHARE = 5;

	/**
	 * A compressed gas, the liquid it partly turns into, and the gas the rest comes out as; and what has to chill it
	 * first, a mB of it boiling off for each mB of liquid made, or null.
	 */
	public record Liquefied(Chemical compressed, Chemical liquid, Chemical gas, @Nullable Chemical chill) {
		public Liquefied(Chemical compressed, Chemical liquid, Chemical gas) {
			this(compressed, liquid, gas, null);
		}
	}

	public static final List<Liquefied> ALL = List.of(
		new Liquefied(Chemical.COMPRESSED_AIR, Chemical.LIQUID_AIR, Chemical.AIR),
		new Liquefied(Chemical.COMPRESSED_NITROGEN, Chemical.LIQUID_NITROGEN, Chemical.NITROGEN),
		// the rocket's oxidiser (0.46.0)
		new Liquefied(Chemical.COMPRESSED_OXYGEN, Chemical.LIQUID_OXYGEN, Chemical.OXYGEN),
		// its second fuel (0.54.0): hydrogen only cools as it expands once it is colder than about 200 K, so liquid
		// nitrogen chills it first, as real hydrogen liquefiers do
		new Liquefied(Chemical.COMPRESSED_HYDROGEN, Chemical.LIQUID_HYDROGEN, Chemical.HYDROGEN,
			Chemical.LIQUID_NITROGEN),
		// the accelerator's coolant (0.134.0): helium only cools as it expands once it is colder than about 40 K, so liquid
		// hydrogen chills it first, as at Leiden in 1908
		new Liquefied(Chemical.COMPRESSED_HELIUM, Chemical.LIQUID_HELIUM, Chemical.HELIUM, Chemical.LIQUID_HYDROGEN));

	/** Whether the valve keeps this to chill what it liquefies: liquid nitrogen, or liquid hydrogen. */
	public static boolean chills(FluidStack stack) {
		if (stack.isEmpty())
			return false;
		Chemical chemical = Chemical.of(stack.getFluid());
		return chemical != null && ALL.stream().anyMatch(l -> l.chill() == chemical);
	}

	private Liquefying() {}

	/** The gas a chill boils into as it chills: the gas it was liquefied from. */
	public static Chemical boilsInto(Chemical chill) {
		for (Liquefied each : ALL)
			if (each.liquid() == chill)
				return each.gas();
		return Chemical.NITROGEN;
	}

	/** What {@code fluid} liquefies into, or null if the valve does not take it. */
	@Nullable
	public static Liquefied of(Fluid fluid) {
		Chemical chemical = Chemical.of(fluid);
		for (Liquefied each : ALL)
			if (each.compressed() == chemical)
				return each;
		return null;
	}

	public static boolean takes(FluidStack stack) {
		return !stack.isEmpty() && of(stack.getFluid()) != null;
	}
}
