package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.car.OffRoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;

/**
 * Sat in an off-roader with no chest in its trunk (0.81.0, when chests became parts fitted by hand), the inventory key
 * opens the rider's own inventory, as it does anywhere else, rather than asking the car for a chest it hasn't got: a
 * vehicle with an inventory of its own otherwise takes the key over.
 */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$ownInventoryWithoutAChest(CallbackInfoReturnable<Boolean> cir) {
		if (minecraft.player != null && minecraft.player.getVehicle() instanceof OffRoader car && !car.hasChest())
			cir.setReturnValue(false);
	}
}
