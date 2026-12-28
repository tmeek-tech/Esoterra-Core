package com.mcremix.client.uv;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;

import com.mcremix.McRemix;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Minerals that are items glow as they do in the rock (0.158.0): dropped, in an item frame, on a belt or a depot where a
 * UV Lamp shines on them, and in one hand while the other holds a lit one. Vanilla's item renderer calls {@link #draw}
 * after each item it draws (mixin/ItemRendererMixin), and what glows of it ({@link UvGlow}) is drawn over it at full
 * brightness. Nothing in a menu does.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class ItemGlow {
	/** Models whose glowing faces are kept before all are forgotten, for a mod that makes a model for each stack. */
	private static final int MOST = 2048;
	private static final float FAINTEST = 0.02f;

	private static final Map<BakedModel, List<BakedQuad>> GLOWING = new IdentityHashMap<>();
	/** Whether the level is being drawn, so that where an item is drawn is where in the world it is. */
	private static boolean inLevel;

	private ItemGlow() {}

	/** The models and their textures are new. */
	static void forget() {
		GLOWING.clear();
	}

	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY)
			inLevel = true;
		else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL)
			inLevel = false;
	}

	/** Draws what glows of an item just drawn, if a lamp shines on it. The pose is the one its model was drawn at. */
	public static void draw(ItemStack stack, BakedModel model, ItemDisplayContext context, PoseStack ms,
		MultiBufferSource buffers) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || model.isCustomRenderer() || !UvLampClient.anyLit())
			return;
		boolean hand = context.firstPerson();
		if (!hand && (!inLevel || context == ItemDisplayContext.GUI))
			return;
		List<BakedQuad> glowing = GLOWING.get(model);
		if (glowing == null) {
			if (GLOWING.size() >= MOST)
				GLOWING.clear();
			GLOWING.put(model, glowing = glowing(stack, model));
		}
		if (glowing.isEmpty())
			return;
		float strength;
		if (hand)
			strength = Math.max(UvLampClient.inHand(mc.player), UvLampClient.strengthAt(mc.level, mc.player.getEyePosition()));
		else {
			// the middle of its model, turned back from the way the camera looks
			Vector3f at = ms.last().pose().transformPosition(new Vector3f(0.5f, 0.5f, 0.5f))
				.mul(RenderSystem.getInverseViewRotationMatrix());
			strength = UvLampClient.strengthAt(mc.level,
				mc.gameRenderer.getMainCamera().getPosition().add(new Vec3(at)));
		}
		if (strength < FAINTEST)
			return;
		VertexConsumer out = buffers.getBuffer(Sheets.translucentCullBlockSheet());
		for (BakedQuad quad : glowing)
			out.putBulkData(ms.last(), quad, 1, 1, 1, strength, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, true);
	}

	/** The faces of an item's model that glow, showing the light they give off. */
	private static List<BakedQuad> glowing(ItemStack stack, BakedModel model) {
		List<BakedQuad> glowing = new ArrayList<>();
		RandomSource random = RandomSource.create();
		for (BakedModel pass : model.getRenderPasses(stack, true))
			for (int side = 0; side <= 6; side++) {
				random.setSeed(42);
				for (BakedQuad quad : pass.getQuads(null, side == 6 ? null : Direction.from3DDataValue(side), random)) {
					UvGlow.Glow glow = UvGlow.of(quad);
					if (glow != null)
						glowing.add(lit(quad, glow));
				}
			}
		return glowing;
	}

	private static BakedQuad lit(BakedQuad quad, UvGlow.Glow glow) {
		int[] data = quad.getVertices().clone();
		int size = data.length / 4;
		TextureAtlasSprite plain = glow.plain() == null ? quad.getSprite() : glow.plain();
		for (int i = 0; i < 4; i++) {
			data[i * size + 4] = Float.floatToRawIntBits(UvGlow.u(plain, glow.picture(), Float.intBitsToFloat(data[i * size + 4])));
			data[i * size + 5] = Float.floatToRawIntBits(UvGlow.v(plain, glow.picture(), Float.intBitsToFloat(data[i * size + 5])));
		}
		return new BakedQuad(data, -1, quad.getDirection(), glow.picture(), quad.isShade());
	}
}
