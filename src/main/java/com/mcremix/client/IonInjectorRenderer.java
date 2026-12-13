package com.mcremix.client;

import org.joml.Matrix4f;

import com.mcremix.accelerator.FormedPartBlock;
import com.mcremix.accelerator.IonInjectorBlockEntity;
import com.mcremix.accelerator.IonInjectorLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Draws the ion source's window glowing in the beam's colour while the beam runs (0.135.0, card 153's pick). */
public class IonInjectorRenderer extends SafeBlockEntityRenderer<IonInjectorBlockEntity> {
	public IonInjectorRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(IonInjectorBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		int colour = be.glow();
		if (colour == 0)
			return;
		ms.pushPose();
		CyclotronRenderer.frame(ms, IonInjectorLayout.INJECTOR, be.getBlockPos(), be.getBlockPos().below(),
			be.getBlockState().getValue(FormedPartBlock.FACING));
		VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
		Matrix4f pose = ms.last().pose();
		float pulse = CyclotronRenderer.pulse(be.getLevel().getGameTime(), partialTicks);
		float h = IonInjectorLayout.WINDOW_HALF / 16, x = IonInjectorLayout.WINDOW_X / 16,
			y = IonInjectorLayout.WINDOW_Y / 16, z = IonInjectorLayout.WINDOW_Z / 16 - 0.003f;
		CyclotronRenderer.quad(glow, pose, colour, 0.9f * pulse, x - h, y - h, z, x - h, y + h, z, x + h, y + h, z,
			x + h, y - h, z);
		ms.popPose();
	}
}
