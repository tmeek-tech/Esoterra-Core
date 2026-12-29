package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.world.level.Level;

/**
 * Applied Energistics' cables, drives and terminals keep how they look when a Ponder scene saves and loads them, as
 * nothing in a scene runs that could work it out again. That mod knows a scene by its level's class, and looks for it
 * where Create kept it before 6.0; Ponder is a library of its own now, so its scenes ({@link
 * com.mcremix.ponder.NetworkScenes}) would come up dark, their cables joined to nothing. Only on a client, and only in a
 * game with that mod, and one that no longer has this method starts all the same (require = 0).
 */
@Pseudo
@Mixin(targets = "appeng.util.Platform", remap = false)
public class EnergisticsPonderMixin {
	@Inject(method = "isPonderLevel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void esoterra_core$knowPonder(Level level, CallbackInfoReturnable<Boolean> cir) {
		if (level instanceof PonderLevel)
			cir.setReturnValue(true);
	}
}
