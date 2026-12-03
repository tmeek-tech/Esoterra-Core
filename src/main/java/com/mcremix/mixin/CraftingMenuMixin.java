package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.wood.WoodCraftingTableBlock;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Vanilla's crafting menu stays open only at vanilla's crafting table; at a wood's own it stays open just the same,
 * while the player is in reach of it. So the menu is vanilla's own, and JEI and the recipe book work in it as ever.
 */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin extends RecipeBookMenu<CraftingContainer> {
	@Shadow
	@Final
	private ContainerLevelAccess access;

	private CraftingMenuMixin(MenuType<?> type, int id) {
		super(type, id);
	}

	@Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$woodTables(Player player, CallbackInfoReturnable<Boolean> cir) {
		Block table = access.evaluate((level, pos) -> level.getBlockState(pos).getBlock(), Blocks.AIR);
		if (table instanceof WoodCraftingTableBlock)
			cir.setReturnValue(AbstractContainerMenu.stillValid(access, player, table));
	}
}
