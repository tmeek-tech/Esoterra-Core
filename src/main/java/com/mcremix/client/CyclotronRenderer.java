package com.mcremix.client;

import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.TargetWheelItem;
import com.mcremix.element.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what moves on a cyclotron, from its core, in the cyclotron's own frame as drawn facing north (CyclotronLayout):
 * the target wheel behind the target chamber's window, its rim the colour of what it is coated with, turning while the
 * beam runs; and while it runs, the glow of the ion source's window and of the viewport, in the beam's colour. The
 * yoke, coils and machines are block models.
 */
public class CyclotronRenderer extends SafeBlockEntityRenderer<CyclotronBlockEntity> {
	private static final ResourceLocation RIM = McRemix.asResource("block/cyclotron/wheel_rim");
	private static final ResourceLocation HUB = McRemix.asResource("block/cyclotron/wheel_hub");

	public CyclotronRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public boolean shouldRenderOffScreen(CyclotronBlockEntity be) {
		return true;
	}

	@Override
	protected void renderSafe(CyclotronBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		BlockPos core = be.getBlockPos(), origin = be.origin();
		Direction facing = be.facing();
		ms.pushPose();
		// the cyclotron's frame: from its lowest north-west corner, turned about its middle column as drawn facing north
		ms.translate(origin.getX() - core.getX() + 2.5, origin.getY() - core.getY(), origin.getZ() - core.getZ() + 2.5);
		ms.mulPose(Axis.YP.rotationDegrees(turn(facing)));
		ms.translate(-2.5, 0, -2.5);

		ItemStack wheel = be.wheel();
		if (!wheel.isEmpty()) {
			int wheelLight = LevelRenderer.getLightColor(be.getLevel(), be.port());
			Element coat = TargetWheelItem.element(wheel);
			int colour = coat == null ? 0xC8CCD0 : coat.colour();
			float spin = Mth.lerp(partialTicks, be.lastSpin, be.spin);
			ms.pushPose();
			ms.translate(CyclotronLayout.WHEEL_X / 16, CyclotronLayout.WHEEL_Y / 16, CyclotronLayout.WHEEL_Z / 16);
			ms.mulPose(Axis.ZP.rotationDegrees(spin));
			VertexConsumer vc = buffer.getBuffer(RenderType.cutout());
			float r = CyclotronLayout.WHEEL_RADIUS / 16;
			disc(ms.last().pose(), vc, sprite(RIM), r, -0.001f, colour, wheelLight);
			disc(ms.last().pose(), vc, sprite(HUB), r, -0.002f, 0xFFFFFF, wheelLight);
			ms.popPose();
		}

		Element beam = be.beam();
		if (be.running() && beam != null) {
			VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
			Matrix4f pose = ms.last().pose();
			double t = (be.getLevel().getGameTime() + partialTicks) / 20.0;
			float pulse = 0.75f + 0.25f * (float) Math.sin(t * 7);
			int c = beam.colour();
			float cr = (c >> 16 & 255) / 255f, cg = (c >> 8 & 255) / 255f, cb = (c & 255) / 255f;
			float h = CyclotronLayout.SOURCE_HALF / 16, sx = CyclotronLayout.SOURCE_X / 16,
				sy = CyclotronLayout.SOURCE_Y / 16, sz = CyclotronLayout.SOURCE_Z / 16 + 0.004f;
			// the ion source's window, on its back face, looking south
			quad(glow, pose, cr, cg, cb, 0.85f * pulse, sx + h, sy - h, sz, sx + h, sy + h, sz, sx - h, sy + h, sz,
				sx - h, sy - h, sz);
			// the viewport's glass, on the east face, looking east
			float v = CyclotronLayout.VIEW_RADIUS / 16, vx = CyclotronLayout.VIEW_X / 16 + 0.004f,
				vy = CyclotronLayout.VIEW_Y / 16, vz = CyclotronLayout.VIEW_Z / 16;
			quad(glow, pose, cr, cg, cb, 0.6f * pulse, vx, vy - v, vz - v, vx, vy + v, vz - v, vx, vy + v, vz + v, vx,
				vy - v, vz + v);
		}
		ms.popPose();
	}

	/** How far the cyclotron's frame turns from facing north, as its blocks' models turn. */
	private static float turn(Direction facing) {
		return switch (facing) {
			case EAST -> -90;
			case SOUTH -> 180;
			case WEST -> 90;
			default -> 0;
		};
	}

	private static TextureAtlasSprite sprite(ResourceLocation name) {
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(name);
	}

	/** A square of the sprite {@code 2r} across about the pose's middle, facing north (toward -z), tinted. */
	private static void disc(Matrix4f pose, VertexConsumer vc, TextureAtlasSprite sprite, float r, float z, int tint,
		int light) {
		float cr = (tint >> 16 & 255) / 255f, cg = (tint >> 8 & 255) / 255f, cb = (tint & 255) / 255f;
		float[][] corners = { { r, r, 0, 0 }, { r, -r, 0, 16 }, { -r, -r, 16, 16 }, { -r, r, 16, 0 } };
		for (float[] p : corners)
			vc.vertex(pose, p[0], p[1], z).color(cr, cg, cb, 1).uv(sprite.getU(p[2]), sprite.getV(p[3])).uv2(light)
				.normal(0, 0, -1).endVertex();
	}

	private static void quad(VertexConsumer vc, Matrix4f pose, float r, float g, float b, float a, float... c) {
		for (int i = 0; i < 4; i++)
			vc.vertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).color(r, g, b, a).endVertex();
	}
}
