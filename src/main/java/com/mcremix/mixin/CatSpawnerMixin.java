package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.config.RemixConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.CatSpawner;

/**
 * No stray cats move into villages (Taran, 2026-12-14; config {@code noVillageCats}): vanilla's cat spawner skips its
 * village spawn. Its swamp-hut black cat is left as it is. The cats a village generates with go in RuinProcessor.
 */
@Mixin(CatSpawner.class)
public abstract class CatSpawnerMixin {
	@Inject(method = "spawnInVillage", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$noVillageCats(ServerLevel level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		if (RemixConfig.get(RemixConfig.NO_VILLAGE_CATS))
			cir.setReturnValue(0);
	}
}
