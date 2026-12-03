package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraftforge.fluids.FluidType;

/** Lets the client draw water a liquid has been poured into in the liquid's colour ({@code client.fluids.TintedWater}). */
@Mixin(value = FluidType.class, remap = false)
public interface FluidTypeAccessor {
	@Accessor("renderProperties")
	void esoterra_core$setRenderProperties(Object properties);
}
