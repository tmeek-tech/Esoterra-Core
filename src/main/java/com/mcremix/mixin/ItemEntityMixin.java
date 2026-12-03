package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.mcremix.moon.Moon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;

/** Items fall at a sixth of Earth's gravity on the moon. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	@ModifyConstant(method = "tick", constant = @Constant(doubleValue = -0.04D))
	private double esoterra_core$moonGravity(double gravity) {
		return Moon.is(((Entity) (Object) this).level()) ? gravity * Moon.GRAVITY : gravity;
	}
}
