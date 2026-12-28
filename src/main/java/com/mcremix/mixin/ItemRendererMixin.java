package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.client.uv.ItemGlow;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * An item that glows under a UV Lamp is drawn, and then its glow over it (0.158.0, {@link ItemGlow}): last thing before
 * the item's pose is let go of, when the model is the one it was drawn with.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V",
		ordinal = 1))
	private void esoterra_core$glowUnderUv(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack ms,
		MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
		ItemGlow.draw(stack, model, context, ms, buffers);
	}
}
