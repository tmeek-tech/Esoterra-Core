package com.mcremix.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.energistics.CableColours;

import appeng.api.ids.AEItemIds;
import appeng.api.util.AEColor;
import net.minecraft.resources.ResourceLocation;

/** Applied Energistics makes a paint ball, plain and glowing, for each colour on these two lists ({@link AEColorMixin}). */
@Pseudo
@Mixin(value = AEItemIds.class, remap = false)
public abstract class AEItemIdsMixin {
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> COLORED_PAINT_BALL;
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> COLORED_LUMEN_PAINT_BALL;

	@Inject(method = "<clinit>", at = @At("RETURN"), remap = false)
	private static void esoterra_core$addColours(CallbackInfo ci) {
		COLORED_PAINT_BALL = CableColours.with(COLORED_PAINT_BALL, "paint_ball");
		COLORED_LUMEN_PAINT_BALL = CableColours.with(COLORED_LUMEN_PAINT_BALL, "lumen_paint_ball");
	}
}
