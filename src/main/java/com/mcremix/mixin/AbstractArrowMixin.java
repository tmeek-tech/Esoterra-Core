package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.mcremix.moon.Moon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;

/** Arrows and tridents drop at a sixth of Earth's gravity on the moon, so they carry six times as far. */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
	// vanilla's (double) 0.05F, folded by the compiler
	@ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.05000000074505806D))
	private double esoterra_core$moonGravity(double gravity) {
		return Moon.is(((Entity) (Object) this).level()) ? gravity * Moon.GRAVITY : gravity;
	}
}
