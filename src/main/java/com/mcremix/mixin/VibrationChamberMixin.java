package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mcremix.moon.Moon;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;

/**
 * Applied Energistics' Vibration Chamber burns fuel for power (0.165.0), and on the moon nothing burns. Should a later
 * version of that mod do it another way, the chamber burns up there and the game still starts (require = 0).
 */
@Pseudo
@Mixin(targets = "appeng.blockentity.misc.VibrationChamberBlockEntity", remap = false)
public abstract class VibrationChamberMixin {
	@Redirect(method = "eatFuel", at = @At(value = "INVOKE",
		target = "Lappeng/blockentity/misc/VibrationChamberBlockEntity;getBurnTime(Lnet/minecraft/world/item/ItemStack;)I"), require = 0)
	private int esoterra_core$needsAir(ItemStack fuel) {
		return Moon.isAirless(((BlockEntity) (Object) this).getLevel()) ? 0 : ForgeHooks.getBurnTime(fuel, null);
	}
}
