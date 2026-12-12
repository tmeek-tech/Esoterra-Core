package com.mcremix.mixin;

import java.util.Optional;

import org.patryk3211.powergrid.electricity.electromagnet.ElectromagnetBlockEntity;
import org.patryk3211.powergrid.electricity.electromagnet.recipe.MagnetizingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.magnets.StrongField;

import net.minecraft.world.item.ItemStack;

/**
 * Rare-earth magnets take a far stronger field to magnetize than steel does (0.130.0, card 81's pick): Power Grid's
 * Electromagnet takes them in hand only with {@link StrongField#CURRENT} amps or more through it, and leaves them be
 * below that, as it does anything with no recipe. It leaves a field magnet that has all its magnetization be too, as
 * there is nothing to do to it.
 */
@Mixin(value = ElectromagnetBlockEntity.class, remap = false)
public abstract class ElectromagnetBlockEntityMixin {
	@Inject(method = "getRecipe", at = @At("RETURN"), cancellable = true)
	private void esoterra_core$strongField(ItemStack item, CallbackInfoReturnable<Optional<MagnetizingRecipe>> cir) {
		Optional<MagnetizingRecipe> recipe = cir.getReturnValue();
		if (recipe == null || recipe.isEmpty() || !StrongField.needs(recipe.get()))
			return;
		if (StrongField.full(item)
			|| ((ElectromagnetBlockEntity) (Object) this).getFieldStrength() < StrongField.FIELD - 0.001f)
			cir.setReturnValue(Optional.empty());
	}
}
