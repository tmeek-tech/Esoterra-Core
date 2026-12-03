package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mcremix.moon.Moon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;

/**
 * Snowballs, eggs, pearls, thrown potions and bottles o' enchanting drop at a sixth of Earth's gravity on the moon.
 * Potions and bottles have a gravity of their own, so it is scaled where each tick reads it, not where it is given.
 */
@Mixin(ThrowableProjectile.class)
public abstract class ThrowableProjectileMixin {
	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/projectile/ThrowableProjectile;getGravity()F"))
	private float esoterra_core$moonGravity(float gravity) {
		return Moon.is(((Entity) (Object) this).level()) ? (float) (gravity * Moon.GRAVITY) : gravity;
	}
}
