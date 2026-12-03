package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.config.RemixConfig;

import net.minecraft.world.entity.npc.Villager;

/**
 * With breeding off, a villager is never ready to breed, so a pair never start: they keep their food, and no spare bed
 * is taken for a baby that is never let into the world (0.46.1: vanilla gives that bed back only when the baby is
 * born, so each try used one up for good). Blocking the baby's spawn ({@code VillageEvents}) stays, for anything else
 * that makes one.
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {

	@Inject(method = "canBreed", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$noBreeding(CallbackInfoReturnable<Boolean> cir) {
		if (RemixConfig.get(RemixConfig.DISABLE_VILLAGER_BREEDING))
			cir.setReturnValue(false);
	}
}
