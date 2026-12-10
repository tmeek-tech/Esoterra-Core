package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.element.HoldsElementTrigger;

import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Whatever lands in a player's inventory is told to {@link HoldsElementTrigger} as it is to vanilla's
 * {@code inventory_changed} criterion (0.120.0): the game calls this for every slot of the inventory that changes,
 * however it changed, and for every filled slot when the player joins.
 */
@Mixin(InventoryChangeTrigger.class)
public class InventoryChangeTriggerMixin {
	@Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V",
		at = @At("HEAD"))
	private void esoterra_core$holdsElement(ServerPlayer player, Inventory inventory, ItemStack stack, CallbackInfo ci) {
		HoldsElementTrigger.INSTANCE.trigger(player, stack);
	}
}
