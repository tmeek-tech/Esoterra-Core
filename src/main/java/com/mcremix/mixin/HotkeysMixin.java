package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.client.Hotkeys;

/** Applied Energistics has a key to open each thing carried; one for the portable fluid cell would open nothing. */
@Pseudo
@Mixin(value = Hotkeys.class, remap = false)
public abstract class HotkeysMixin {
	@Inject(method = "registerHotkey(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void esoterra_core$notWhatIsGone(String id, CallbackInfo ci) {
		if (id.equals("portable_fluid_cell"))
			ci.cancel();
	}
}
