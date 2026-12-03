package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.client.RocketCamera;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Seated in a rocket and looking from behind (F5, either way round), the view takes in the whole rocket (0.62.1,
 * {@link RocketCamera}): once Minecraft has put the camera behind the rider, it's moved out to swing round the
 * rocket's middle, still looking the way the rider looks.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setPosition(Vec3 pos);

	@Inject(method = "setup", at = @At("TAIL"))
	private void esoterra_core$frameTheRocket(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
		float partialTick, CallbackInfo ci) {
		if (!detached || entity == null)
			return;
		Vec3 at = RocketCamera.place(level, entity, ((Camera) (Object) this).getLookVector(), partialTick);
		if (at != null)
			setPosition(at);
	}
}
