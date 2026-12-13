package com.mcremix.client;

import org.joml.Matrix4f;

import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.Footprint;
import com.mcremix.element.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Draws what glows on a cyclotron's magnet (0.135.0), from its heart, in the magnet's own frame as drawn facing north:
 * while the beam runs, the dee chamber's two viewports, in the beam's colour (card 153's pick). The yoke, coils and
 * chamber are block models.
 */
public class CyclotronRenderer extends SafeBlockEntityRenderer<CyclotronBlockEntity> {
	public CyclotronRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public boolean shouldRenderOffScreen(CyclotronBlockEntity be) {
		return true;
	}

	@Override
	protected void renderSafe(CyclotronBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		Element beam = be.beam();
		if (!be.running() || beam == null)
			return;
		ms.pushPose();
		frame(ms, CyclotronLayout.MAGNET, be.getBlockPos(), be.origin(), be.facing());
		VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
		Matrix4f pose = ms.last().pose();
		float pulse = pulse(be.getLevel().getGameTime(), partialTicks);
		int c = beam.colour();
		float h = CyclotronLayout.VIEWPORT_HALF / 16, y = CyclotronLayout.VIEWPORT_Y / 16,
			z = CyclotronLayout.VIEWPORT_Z / 16 - 0.003f;
		for (float px : CyclotronLayout.VIEWPORT_X) {
			float x = px / 16;
			// a viewport's glass, on the chamber's front rim, looking north
			quad(glow, pose, c, 0.85f * pulse, x - h, y - h, z, x - h, y + h, z, x + h, y + h, z, x + h, y - h, z);
		}
		ms.popPose();
	}

	/** The whole's frame: from its lowest north-west corner, turned about its middle column as drawn facing north. */
	static void frame(PoseStack ms, Footprint footprint, BlockPos at, BlockPos origin, Direction facing) {
		double half = footprint.size() / 2.0;
		ms.translate(origin.getX() - at.getX() + half, origin.getY() - at.getY(), origin.getZ() - at.getZ() + half);
		ms.mulPose(Axis.YP.rotationDegrees(turn(facing)));
		ms.translate(-half, 0, -half);
	}

	/** How far a frame turns from facing north, as its blocks' models turn. */
	static float turn(Direction facing) {
		return switch (facing) {
			case EAST -> -90;
			case SOUTH -> 180;
			case WEST -> 90;
			default -> 0;
		};
	}

	static float pulse(long time, float partialTicks) {
		double t = (time + partialTicks) / 20.0;
		return 0.75f + 0.25f * (float) Math.sin(t * 7);
	}

	static void quad(VertexConsumer vc, Matrix4f pose, int colour, float a, float... c) {
		float r = (colour >> 16 & 255) / 255f, g = (colour >> 8 & 255) / 255f, b = (colour & 255) / 255f;
		for (int i = 0; i < 4; i++)
			vc.vertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).color(r, g, b, a).endVertex();
	}
}
