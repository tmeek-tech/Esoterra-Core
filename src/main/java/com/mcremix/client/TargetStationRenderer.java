package com.mcremix.client;

import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.accelerator.TargetStationBlockEntity;
import com.mcremix.accelerator.TargetStationLayout;
import com.mcremix.accelerator.TargetWheelItem;
import com.mcremix.element.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what moves in a target station (0.135.0), in its own frame as drawn facing north: the target wheel lying flat
 * under the target chamber's window, its rim the colour of what it is coated with, turning while the beam runs; and
 * while it runs, the beam's spot on the rim and the trap port's window, glowing in the beam's colour.
 */
public class TargetStationRenderer extends SafeBlockEntityRenderer<TargetStationBlockEntity> {
	private static final ResourceLocation RIM = McRemix.asResource("block/cyclotron/wheel_rim");
	private static final ResourceLocation HUB = McRemix.asResource("block/cyclotron/wheel_hub");

	public TargetStationRenderer(BlockEntityRendererProvider.Context context) {}

	/** Its port window is two blocks in front of the target chamber, so it is drawn with the chamber out of sight. */
	@Override
	public boolean shouldRenderOffScreen(TargetStationBlockEntity be) {
		return true;
	}

	@Override
	protected void renderSafe(TargetStationBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		ms.pushPose();
		CyclotronRenderer.frame(ms, TargetStationLayout.STATION, be.getBlockPos(), be.origin(), be.facing());
		ItemStack wheel = be.wheel();
		if (!wheel.isEmpty()) {
			Element coat = TargetWheelItem.element(wheel);
			int colour = coat == null ? 0xC8CCD0 : coat.colour();
			float spin = Mth.lerp(partialTicks, be.lastSpin, be.spin);
			ms.pushPose();
			ms.translate(TargetStationLayout.WHEEL_X / 16, TargetStationLayout.WHEEL_Y / 16,
				TargetStationLayout.WHEEL_Z / 16);
			ms.mulPose(Axis.YP.rotationDegrees(spin));
			VertexConsumer vc = buffer.getBuffer(RenderType.cutout());
			float r = TargetStationLayout.WHEEL_RADIUS / 16;
			disc(ms.last().pose(), vc, sprite(RIM), r, 0, colour, light);
			disc(ms.last().pose(), vc, sprite(HUB), r, 0.001f, 0xFFFFFF, light);
			ms.popPose();
		}
		int glow = be.glow();
		if (glow != 0) {
			VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
			Matrix4f pose = ms.last().pose();
			float pulse = CyclotronRenderer.pulse(be.getLevel().getGameTime(), partialTicks);
			// the beam's spot, on the rim where the beam comes in from the back
			float s = 1f / 16, x = TargetStationLayout.WHEEL_X / 16, y = TargetStationLayout.WHEEL_Y / 16 + 0.004f,
				z = (TargetStationLayout.WHEEL_Z + TargetStationLayout.WHEEL_RADIUS - 1) / 16;
			CyclotronRenderer.quad(vc, pose, glow, 0.9f * pulse, x - s, y, z - s, x - s, y, z + s, x + s, y, z + s, x + s,
				y, z - s);
			// the trap port's window, on its front, looking north
			float h = TargetStationLayout.PORT_HALF / 16, px = TargetStationLayout.PORT_X / 16,
				py = TargetStationLayout.PORT_Y / 16, pz = TargetStationLayout.PORT_Z / 16 - 0.003f;
			CyclotronRenderer.quad(vc, pose, glow, 0.55f * pulse, px - h, py - h, pz, px - h, py + h, pz, px + h, py + h,
				pz, px + h, py - h, pz);
		}
		ms.popPose();
	}

	private static TextureAtlasSprite sprite(ResourceLocation name) {
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(name);
	}

	/** A square of the sprite {@code 2r} across about the pose's middle, lying flat facing up, tinted. */
	private static void disc(Matrix4f pose, VertexConsumer vc, TextureAtlasSprite sprite, float r, float y, int tint,
		int light) {
		float cr = (tint >> 16 & 255) / 255f, cg = (tint >> 8 & 255) / 255f, cb = (tint & 255) / 255f;
		float[][] corners = { { -r, -r, 0, 0 }, { -r, r, 0, 16 }, { r, r, 16, 16 }, { r, -r, 16, 0 } };
		for (float[] p : corners)
			vc.vertex(pose, p[0], y, p[1]).color(cr, cg, cb, 1).uv(sprite.getU(p[2]), sprite.getV(p[3])).uv2(light)
				.normal(0, 1, 0).endVertex();
	}
}
