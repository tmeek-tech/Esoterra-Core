package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import appeng.api.util.AEColor;
import appeng.block.networking.CableBusBlock;
import net.minecraft.world.item.DyeColor;

/**
 * Applied Energistics finds the cable colour for a dye by its place in the list. Past the sixteenth the two lists part ways,
 * as its own has one for no colour there ({@link AEColorMixin}), so a cable dyed lilac would come out plum.
 */
@Pseudo
@Mixin(value = CableBusBlock.class, remap = false)
public abstract class CableBusBlockMixin {
	@Redirect(method = "recolorBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeColor;ordinal()I"),
		remap = false)
	private int esoterra_core$byDye(DyeColor dye) {
		return AEColor.fromDye(dye).ordinal();
	}
}
