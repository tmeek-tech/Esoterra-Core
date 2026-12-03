package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Fitting a chest to a donkey, mule or llama as vanilla fits its own (its sound, and the chest used up unless the player
 * is in creative), so that a wood's chest fits one too (WoodBlockItem).
 */
@Mixin(AbstractChestedHorse.class)
public interface AbstractChestedHorseInvoker {
	@Invoker("equipChest")
	void esoterra_core$equipChest(Player player, ItemStack chest);
}
