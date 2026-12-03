package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mcremix.moon.Moon;
import com.mojang.serialization.Lifecycle;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;

/**
 * Vanilla calls a world experimental when it has a dimension past its own three, and warns as the world is made and
 * again the first time it's opened. The moon (0.46.0) is as much a part of the mod as its blocks, so it doesn't count:
 * a world with it and nothing stranger is made and opened without the warning. Another mod's dimension still warns.
 */
@Mixin(WorldDimensions.class)
public abstract class WorldDimensionsMixin {
	@Inject(method = "checkStability", at = @At("HEAD"), cancellable = true)
	private static void esoterra_core$moonIsNoExperiment(ResourceKey<LevelStem> key, LevelStem stem,
		CallbackInfoReturnable<Lifecycle> cir) {
		if (key == Moon.STEM)
			cir.setReturnValue(Lifecycle.stable());
	}

	/** The count of dimensions vanilla holds against its own three, leaving the moon out. */
	@ModifyExpressionValue(method = "bake", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
	private int esoterra_core$leaveOutTheMoon(int dimensions, @Local(argsOnly = true) Registry<LevelStem> stems) {
		boolean moon = stems.containsKey(Moon.STEM) || ((WorldDimensions) (Object) this).dimensions().containsKey(Moon.STEM);
		return moon ? dimensions - 1 : dimensions;
	}
}
