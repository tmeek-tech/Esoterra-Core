package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

import appeng.api.util.AEColor;
import net.minecraft.world.item.DyeColor;

/** The constructor of Applied Energistics' colours, for the sixteen {@link AEColorMixin} adds. */
@Pseudo
@Mixin(value = AEColor.class, remap = false)
public interface AEColorAccessor {
	@Invoker(value = "<init>", remap = false)
	static AEColor esoterra_core$create(String constant, int ordinal, String englishName, String translationKey,
		String registryPrefix, DyeColor dye, int blackVariant, int mediumVariant, int whiteVariant, int contrastTextColor) {
		throw new AssertionError();
	}
}
