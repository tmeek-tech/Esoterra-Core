package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.core.AppEngClient;

/**
 * Applied Energistics' guide is never made (0.166.0, Taran: "remove the guide so that ponder replaces it"): GuideME reads
 * none of its pages, and nothing's tooltip offers one. What else asks for it is the help button on its screens
 * ({@link AEBaseScreenMixin}). GuideME itself has to stay, as that mod won't load without it.
 */
@Pseudo
@Mixin(value = AppEngClient.class, remap = false)
public abstract class AppEngClientMixin {
	@Inject(method = "createGuide", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private void esoterra_core$noGuide(CallbackInfoReturnable<Object> cir) {
		cir.setReturnValue(null);
	}
}
