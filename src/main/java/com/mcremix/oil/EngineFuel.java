package com.mcremix.oil;

import javax.annotation.Nullable;

import com.mcremix.McRemix;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

/**
 * What an engine runs on. A diesel engine runs on diesel at its full power, or kerosene, a bit weaker (Taran), three
 * quarters of it; since 0.54.0 a gasoline engine runs on gasoline, or on plain naphtha, which gasoline is mostly, at
 * three quarters too, as it knocks. Each is a fluid tag, holding the cut drawn hot from a steel column too, which runs
 * an engine as the cold one does. The off-roader's tank takes the fuels of the engine fitted in it.
 */
public enum EngineFuel {
	DIESEL("diesel", "kerosene"),
	GASOLINE("gasoline", "naphtha");

	/** The share of its full power an engine gives on its lesser fuel. */
	public static final float LESSER_POWER = 0.75f;
	/** Its own fuel, and the lesser one it runs on too. */
	public final TagKey<Fluid> fuel, lesser;

	EngineFuel(String fuel, String lesser) {
		this.fuel = TagKey.create(Registries.FLUID, McRemix.asResource(fuel));
		this.lesser = TagKey.create(Registries.FLUID, McRemix.asResource(lesser));
	}

	/** The share of its full power an engine of this kind gives on {@code stack}; 0 if it doesn't run on it. */
	public float power(FluidStack stack) {
		if (stack.isEmpty())
			return 0;
		if (stack.getFluid().is(fuel))
			return 1;
		if (stack.getFluid().is(lesser))
			return LESSER_POWER;
		return 0;
	}

	/** The kind of engine that runs on {@code stack}, or null if none does. */
	@Nullable
	public static EngineFuel of(FluidStack stack) {
		for (EngineFuel kind : values())
			if (kind.power(stack) > 0)
				return kind;
		return null;
	}
}
