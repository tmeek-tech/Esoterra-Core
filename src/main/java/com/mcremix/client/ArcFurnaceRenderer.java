package com.mcremix.client;

import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceBlock;
import com.mcremix.arcfurnace.ArcFurnaceBlockEntity;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.electrolysis.CarbonElectrodeItem;
import com.mcremix.fluids.Patina;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what moves on an Arc Furnace, from its core, in the furnace's own frame as drawn facing north
 * (ArcFurnaceLayout): the vessel in its cradle, with its spout, tipped forward on its rockers as it pours; the glow of
 * the arc while it burns; each electrode in its clamp, as long as it has left, lifted out of the vessel for a pour; and
 * the stream of molten metal from the spout. The deck, gantry, arms and transformer are block models. Drawn here even
 * with Flywheel on: the furnace has no visual.
 */
public class ArcFurnaceRenderer extends SafeBlockEntityRenderer<ArcFurnaceBlockEntity> {
	/** Where the stream from the spout ends, in pixels up from the ground in front of the furnace: on a depot. */
	public static final float STREAM_BOTTOM = 13;
	private static final ResourceLocation ELECTRODE = McRemix.asResource("block/arc_furnace/electrode");
	private static final ResourceLocation ELECTRODE_TOP = McRemix.asResource("block/arc_furnace/electrode_top");
	private static final ResourceLocation MELT = McRemix.asResource("block/arc_furnace/melt");

	public ArcFurnaceRenderer(BlockEntityRendererProvider.Context context) {}

	/** Its core is one corner of a big furnace, which shows while the core is off the screen. */
	@Override
	public boolean shouldRenderOffScreen(ArcFurnaceBlockEntity be) {
		return true;
	}

	@Override
	protected void renderSafe(ArcFurnaceBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		Level level = be.getLevel();
		BlockState state = be.getBlockState();
		BlockPos core = be.getBlockPos(), origin = be.origin();
		Direction facing = be.facing();
		int pour = be.pour();
		float t = pour < 0 ? -1 : Math.min(ArcFurnaceBlockEntity.POUR_TIME, pour + partialTicks);
		float tilt = ArcFurnaceBlockEntity.tilt(t), lift = ArcFurnaceBlockEntity.lift(t);
		int vesselLight = LevelRenderer.getLightColor(level, be.at(new BlockPos(1, 1, 1)));
		int gantryLight = LevelRenderer.getLightColor(level, be.at(new BlockPos(1, 3, 1)));
		VertexConsumer solid = buffer.getBuffer(RenderType.cutoutMipped());
		float turn = turn(facing);
		// catnip caches a partial's buffer by its model alone, with the light the state it was first built from gives
		// off baked in, so build each from the core unlit: from a lit one the vessel would glow in the dark for good
		BlockState unlit = state.hasProperty(ArcFurnaceBlock.LIT) ? state.setValue(ArcFurnaceBlock.LIT, false) : state;

		ms.pushPose();
		// the furnace's frame: from its lowest north-west corner, turned about its middle column as drawn facing north
		ms.translate(origin.getX() - core.getX() + 1.5, origin.getY() - core.getY(), origin.getZ() - core.getZ() + 1.5);
		ms.mulPose(Axis.YP.rotationDegrees(turn));
		ms.translate(-1.5, 0, -1.5);

		// the vessel, its spout and the glow of the arc, tipped forward about the rockers
		ms.pushPose();
		ms.translate(0, ArcFurnaceLayout.PIVOT_Y / 16, ArcFurnaceLayout.PIVOT_Z / 16);
		ms.mulPose(Axis.XP.rotationDegrees(-tilt));
		ms.translate(0, -ArcFurnaceLayout.PIVOT_Y / 16, -ArcFurnaceLayout.PIVOT_Z / 16);
		CachedBuffers.partial(ModPartialModels.arcFurnaceVessel(state.getValue(Patina.PROPERTY).stage()), unlit)
			.translate(1, 1, 1).light(vesselLight).renderInto(ms, solid);
		CachedBuffers.partial(ModPartialModels.ARC_FURNACE_SPOUT, unlit).translate(1, 1, 0).light(vesselLight)
			.renderInto(ms, solid);
		if (be.status() == ArcFurnaceBlockEntity.Status.WORKING)
			CachedBuffers.partial(ModPartialModels.ARC_FURNACE_GLOW, unlit).translate(1, 1, 1)
				.light(LightTexture.FULL_BRIGHT).disableDiffuse().renderInto(ms, solid);
		ms.popPose();

		// the electrodes, burnt down from the top as they wear, as the clamps let them slip down
		TextureAtlasSprite side = sprite(ELECTRODE), end = sprite(ELECTRODE_TOP);
		float h = ArcFurnaceLayout.ELECTRODE_SIZE / 2, z = ArcFurnaceLayout.ELECTRODE_Z;
		for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODES; i++) {
			ItemStack electrode = be.electrode(i);
			if (electrode.isEmpty())
				continue;
			float top = Mth.lerp(CarbonElectrodeItem.wear(electrode), ArcFurnaceLayout.ELECTRODE_TOP_NEW,
				ArcFurnaceLayout.ELECTRODE_TOP_SPENT) + lift;
			float x = ArcFurnaceLayout.ELECTRODE_X[i];
			box(ms, solid, side, end, x - h, ArcFurnaceLayout.ELECTRODE_TIP + lift, z - h, x + h, top, z + h,
				gantryLight, turn, true);
		}

		// molten metal running from the lip down onto what stands in front
		if (ArcFurnaceBlockEntity.flowing(t) && !be.pouring().isEmpty()) {
			Vec3 lip = ArcFurnaceLayout.tipped(ArcFurnaceLayout.LIP_X, ArcFurnaceLayout.LIP_Y, ArcFurnaceLayout.LIP_Z,
				tilt);
			TextureAtlasSprite melt = sprite(MELT);
			float r = 1.5f, x = (float) lip.x, zz = (float) lip.z - r + 0.5f;
			box(ms, solid, melt, melt, x - r, STREAM_BOTTOM, zz - r, x + r, (float) lip.y + 1, zz + r,
				LightTexture.FULL_BRIGHT, turn, false);
		}
		ms.popPose();
	}

	/** How far the furnace's frame turns from facing north, as its blocks' models turn. */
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

	/**
	 * A box between two corners, in pixels: its sides tiled with {@code side} a texel to the pixel down from its top, a
	 * fresh tile every 16 pixels, and its top with {@code top}; its bottom is never seen. Shaded as a block's faces
	 * are, by which way each faces once the frame is turned, unless {@code shade} is off.
	 */
	private static void box(PoseStack ms, VertexConsumer vc, TextureAtlasSprite side, TextureAtlasSprite top,
		float x0, float y0, float z0, float x1, float y1, float z1, int light, float turn, boolean shade) {
		Matrix4f pose = ms.last().pose();
		float s = 1 / 16f;
		x0 *= s;
		y0 *= s;
		z0 *= s;
		x1 *= s;
		y1 *= s;
		z1 *= s;
		float w = (x1 - x0) * 16, d = (z1 - z0) * 16;
		float u0 = 8 - w / 2, u1 = 8 + w / 2, v0 = 8 - d / 2, v1 = 8 + d / 2;
		face(vc, pose, top, light, shade(0, 1, 0, turn, shade), x0, y1, z1, u0, v1, x1, y1, z1, u1, v1, x1, y1, z0, u1,
			v0, x0, y1, z0, u0, v0);
		float uw0 = 8 - w / 2, uw1 = 8 + w / 2, ud0 = 8 - d / 2, ud1 = 8 + d / 2;
		for (float hi = y1; hi > y0 + 1e-4f; hi -= 1) {
			float lo = Math.max(y0, hi - 1), vb = (hi - lo) * 16;
			// north, south, west, east
			face(vc, pose, side, light, shade(0, 0, -1, turn, shade), x1, hi, z0, uw0, 0, x1, lo, z0, uw0, vb, x0, lo,
				z0, uw1, vb, x0, hi, z0, uw1, 0);
			face(vc, pose, side, light, shade(0, 0, 1, turn, shade), x0, hi, z1, uw0, 0, x0, lo, z1, uw0, vb, x1, lo,
				z1, uw1, vb, x1, hi, z1, uw1, 0);
			face(vc, pose, side, light, shade(-1, 0, 0, turn, shade), x0, hi, z0, ud0, 0, x0, lo, z0, ud0, vb, x0, lo,
				z1, ud1, vb, x0, hi, z1, ud1, 0);
			face(vc, pose, side, light, shade(1, 0, 0, turn, shade), x1, hi, z1, ud0, 0, x1, lo, z1, ud0, vb, x1, lo,
				z0, ud1, vb, x1, hi, z0, ud1, 0);
		}
	}

	/** How bright a face pointing (x, y, z) in the furnace's frame is shaded, as Minecraft shades a block's faces. */
	private static float shade(float x, float y, float z, float turn, boolean shade) {
		if (!shade)
			return 1;
		float r = (float) Math.toRadians(turn), wx = x * Mth.cos(r) + z * Mth.sin(r);
		float wz = -x * Mth.sin(r) + z * Mth.cos(r);
		return Math.min(1, wx * wx * 0.6f + y * y * ((3 + y) / 4) + wz * wz * 0.8f);
	}

	/** A quad of four corners, each a position and its texture coordinates on the sprite in sixteenths. */
	private static void face(VertexConsumer vc, Matrix4f pose, TextureAtlasSprite sprite, int light, float shade,
		float... corners) {
		for (int i = 0; i < 4; i++) {
			int k = i * 5;
			vc.vertex(pose, corners[k], corners[k + 1], corners[k + 2]).color(shade, shade, shade, 1)
				.uv(sprite.getU(corners[k + 3]), sprite.getV(corners[k + 4])).uv2(light).normal(0, 1, 0).endVertex();
		}
	}
}
