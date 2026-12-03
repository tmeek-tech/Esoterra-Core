package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.moon.Moon;
import com.simibubi.create.content.equipment.armor.BacktankBlockEntity;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A backtank charges by squeezing the air round it, so on the moon, where there is none, a spun backtank charges
 * nothing: bring it full, or fill it with oxygen ({@link com.mcremix.moon.BacktankFilling}).
 */
@Mixin(value = BacktankBlockEntity.class, remap = false)
public abstract class BacktankBlockEntityMixin {
	@Inject(method = "tick",
		at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;tick()V",
			shift = At.Shift.AFTER),
		cancellable = true)
	private void esoterra_core$noAirToSqueeze(CallbackInfo ci) {
		if (Moon.isAirless(((BlockEntity) (Object) this).getLevel()))
			ci.cancel();
	}
}
