package com.mcremix.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.mcremix.McRemix;

import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent;

/**
 * Fire, campfires, water and every other animated texture moving in Ponder scenes (0.89.0, Taran: "the real animated
 * fire and campfire textures"). Ponder draws a scene's blocks once into a buffer and draws that each frame, as the game
 * does its chunks, and the game moves animated textures for everything at once, a frame of each at a time. Embeddium
 * (which Oculus needs; Rubidium too) moves only the ones it saw drawn since the last tick, to save the uploads, and it
 * only sees what the world draws: so in Ponder they stood still on whatever frame they were on when last seen in the
 * world. Each tick a scene is open, this tells Embeddium the animated textures of its blocks and fluids are in sight,
 * through its own call for it, before the game moves them on. Without Embeddium nothing is done: everything moves.
 */
public final class PonderTextures {
	/** Embeddium's (and Rubidium's) way of saying a texture was drawn, or null without either. */
	@Nullable
	private static final MethodHandle MARK = markHandle();
	/** The animated textures each block state draws with, with the model they were read from, as models are reloaded. */
	private static final Map<BlockState, Found> FOUND = new HashMap<>();
	private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
		Direction.WEST, Direction.EAST};
	/** Random picks of a block's models tried, so every one a block may draw with is found (fire picks one of two). */
	private static final int PICKS = 8;

	private record Found(BakedModel model, TextureAtlasSprite[] sprites) {}

	private PonderTextures() {}

	public static void onClientTick(TickEvent.ClientTickEvent event) {
		// at the start of the tick: the game moves its textures on later in it
		if (event.phase != TickEvent.Phase.START || MARK == null)
			return;
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.screen instanceof PonderUI ui)) {
			FOUND.clear();
			return;
		}
		PonderScene scene = ui.getActiveScene();
		if (scene == null)
			return;
		Set<BlockState> states = new HashSet<>(scene.getWorld().getBlockMap().values());
		for (BlockState state : states)
			for (TextureAtlasSprite sprite : animated(mc, state))
				mark(sprite);
	}

	/** The animated textures {@code state} is drawn with, as a block and as the fluid in it. */
	static TextureAtlasSprite[] animated(Minecraft mc, BlockState state) {
		BakedModel model = mc.getBlockRenderer().getBlockModel(state);
		Found found = FOUND.get(state);
		if (found != null && found.model == model)
			return found.sprites;
		TextureAtlasSprite[] moving;
		try {
			moving = read(mc, state, model);
		} catch (RuntimeException e) {
			// a model that can't be read away from the world it is drawn in: whatever it animates is left as it was
			McRemix.LOGGER.debug("Could not read the textures of {} for Ponder", state, e);
			moving = new TextureAtlasSprite[0];
		}
		FOUND.put(state, new Found(model, moving));
		return moving;
	}

	private static TextureAtlasSprite[] read(Minecraft mc, BlockState state, BakedModel model) {
		Set<TextureAtlasSprite> sprites = new LinkedHashSet<>();
		if (state.getRenderShape() == RenderShape.MODEL) {
			RandomSource random = RandomSource.create();
			for (int pick = 0; pick < PICKS; pick++)
				for (Direction side : SIDES) {
					random.setSeed(pick);
					for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, null))
						sprites.add(quad.getSprite());
				}
		}
		FluidState fluid = state.getFluidState();
		if (!fluid.isEmpty()) {
			TextureAtlas atlas = mc.getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);
			IClientFluidTypeExtensions looks = IClientFluidTypeExtensions.of(fluid);
			for (ResourceLocation texture : new ResourceLocation[] {looks.getStillTexture(), looks.getFlowingTexture(),
				looks.getOverlayTexture()})
				if (texture != null)
					sprites.add(atlas.getSprite(texture));
		}
		return sprites.stream().filter(PonderTextures::moves).toArray(TextureAtlasSprite[]::new);
	}

	/** Whether {@code sprite} is animated: more than one frame of it. */
	static boolean moves(TextureAtlasSprite sprite) {
		return sprite.contents().getUniqueFrames().limit(2).count() > 1;
	}

	private static void mark(TextureAtlasSprite sprite) {
		try {
			MARK.invokeExact(sprite);
		} catch (Throwable t) {
			// never worth stopping a scene for
		}
	}

	@Nullable
	private static MethodHandle markHandle() {
		try {
			Class<?> util = Class.forName("me.jellysquid.mods.sodium.client.render.texture.SpriteUtil", false,
				PonderTextures.class.getClassLoader());
			return MethodHandles.publicLookup().findStatic(util, "markSpriteActive",
				MethodType.methodType(void.class, TextureAtlasSprite.class));
		} catch (ReflectiveOperationException | LinkageError e) {
			return null;
		} catch (RuntimeException e) {
			McRemix.LOGGER.warn("Could not reach Embeddium's sprite tracking; Ponder scenes may show still textures", e);
			return null;
		}
	}
}
