package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.flint.LooseFlint;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

/** Flint used on a block is set down as loose flint (0.108.0), as a block item would be: see {@link LooseFlint}. */
@Mixin(Item.class)
public abstract class ItemMixin {

	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$placeFlint(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if ((Object) this == Items.FLINT)
			cir.setReturnValue(LooseFlint.place(context));
	}
}
