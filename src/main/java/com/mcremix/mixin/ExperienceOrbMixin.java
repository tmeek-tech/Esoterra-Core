package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.mcremix.moon.Moon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;

/** Experience orbs fall at a sixth of Earth's gravity on the moon. */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
	@ModifyConstant(method = "tick", constant = @Constant(doubleValue = -0.03D))
	private double esoterra_core$moonGravity(double gravity) {
		return Moon.is(((Entity) (Object) this).level()) ? gravity * Moon.GRAVITY : gravity;
	}
}
