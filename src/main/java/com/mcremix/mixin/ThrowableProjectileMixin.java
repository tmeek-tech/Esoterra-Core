package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.moon.Moon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;

/** Snowballs, eggs, pearls and thrown potions drop at a sixth of Earth's gravity on the moon. */
@Mixin(ThrowableProjectile.class)
public abstract class ThrowableProjectileMixin {
	@Inject(method = "getGravity", at = @At("RETURN"), cancellable = true)
	private void mcremix$moonGravity(CallbackInfoReturnable<Float> cir) {
		if (Moon.is(((Entity) (Object) this).level()))
			cir.setReturnValue((float) (cir.getReturnValueF() * Moon.GRAVITY));
	}
}
