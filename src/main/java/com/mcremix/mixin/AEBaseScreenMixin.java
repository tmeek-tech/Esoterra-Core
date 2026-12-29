package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.client.gui.AEBaseScreen;

/** With no guide ({@link AppEngClientMixin}) no screen has a page in it, and one with no page has no help button. */
@Pseudo
@Mixin(value = AEBaseScreen.class, remap = false)
public abstract class AEBaseScreenMixin {
	@Inject(method = "getHelpTopic", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private void esoterra_core$noPage(CallbackInfoReturnable<Object> cir) {
		cir.setReturnValue(null);
	}
}
