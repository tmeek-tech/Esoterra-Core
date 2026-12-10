package com.mcremix.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mcremix.lab.BasinReflux;
import com.mcremix.lab.Sublimation;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

/**
 * A heated basin loses what boils easily, unless a coil condenser runs it back ({@link BasinReflux}), and what sublimes
 * drifts off unless a coil condenser sets it into crystals (0.123.0, {@link Sublimation}).
 */
@Mixin(value = BasinRecipe.class, remap = false)
public class BasinRecipeMixin {
	@Inject(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;)Z",
		at = @At("RETURN"))
	private static void esoterra_core$boilOff(BasinBlockEntity basin, Recipe<?> recipe, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ())
			BasinReflux.after(basin, recipe);
	}

	@ModifyExpressionValue(
		method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
		at = @At(value = "INVOKE",
			target = "Lcom/simibubi/create/content/processing/basin/BasinRecipe;rollResults()Ljava/util/List;"))
	private static List<ItemStack> esoterra_core$sublime(List<ItemStack> rolled,
		@Local(argsOnly = true) BasinBlockEntity basin, @Local(argsOnly = true) boolean test) {
		return Sublimation.rolled(basin, rolled, test);
	}
}
