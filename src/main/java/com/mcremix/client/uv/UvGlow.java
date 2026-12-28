package com.mcremix.client.uv;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.ores.HiddenOreBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Which textures glow under ultraviolet, and what of them does (0.158.0). A texture glows if it has a picture beside it
 * at {@code esoterra_core:block/uv/<its namespace>/<its path>}: the light it gives off, over the same pixels, clear where
 * it stays dark. So calcite's is {@code block/uv/minecraft/block/calcite}, and a resource pack can make any block or item
 * glow by adding one. An ore that looks like plain rock ({@link HiddenOreBlock}) shares the rock's own texture, so its
 * glow goes by its mineral instead: {@code block/uv/hidden/<mineral>_0} to {@code _3}.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class UvGlow {
	/** How many pictures of its glow each hidden ore's mineral has, one picked for each face of each block. */
	public static final int HIDDEN_LOOKS = 4;
	private static final String FOLDER = "block/uv/", HIDDEN = "hidden/";

	private static Map<TextureAtlasSprite, TextureAtlasSprite> glows = Map.of();
	private static Map<String, TextureAtlasSprite[]> hidden = Map.of();
	/** Whether each block has anything that glows, found out as each is first asked about. */
	private static final Map<BlockState, Boolean> GLOWS = new IdentityHashMap<>();

	private UvGlow() {}

	@SubscribeEvent
	public static void onStitched(TextureStitchEvent.Post event) {
		TextureAtlas atlas = event.getAtlas();
		if (!atlas.location().equals(TextureAtlas.LOCATION_BLOCKS))
			return;
		Map<TextureAtlasSprite, TextureAtlasSprite> found = new IdentityHashMap<>();
		Map<String, TextureAtlasSprite[]> ores = new HashMap<>();
		TextureAtlasSprite missing = atlas.getSprite(new ResourceLocation(McRemix.ID, "block/uv/no_such_texture"));
		for (ResourceLocation name : atlas.getTextureLocations()) {
			if (!name.getNamespace().equals(McRemix.ID) || !name.getPath().startsWith(FOLDER))
				continue;
			String path = name.getPath().substring(FOLDER.length());
			TextureAtlasSprite glow = atlas.getSprite(name);
			if (path.startsWith(HIDDEN)) {
				int look = path.lastIndexOf('_');
				ores.computeIfAbsent(path.substring(HIDDEN.length(), look), m -> new TextureAtlasSprite[HIDDEN_LOOKS])[
					Integer.parseInt(path.substring(look + 1))] = glow;
				continue;
			}
			int slash = path.indexOf('/');
			TextureAtlasSprite plain = atlas
				.getSprite(new ResourceLocation(path.substring(0, slash), path.substring(slash + 1)));
			// one for a texture of a mod that isn't there glows on nothing
			if (plain != missing)
				found.put(plain, glow);
		}
		glows = found;
		hidden = ores;
		GLOWS.clear();
	}

	/** What a texture gives off under the lamp, or null if it stays dark. */
	@Nullable
	public static TextureAtlasSprite of(TextureAtlasSprite plain) {
		return glows.get(plain);
	}

	/** What a hidden ore gives off on one of its faces: its look picked by where the block is, as a rock's is. */
	@Nullable
	static TextureAtlasSprite hidden(HiddenOreBlock ore, long seed, @Nullable Direction side) {
		TextureAtlasSprite[] looks = hidden.get(ore.mineral.id);
		if (looks == null)
			return null;
		long mixed = (seed + (side == null ? 6 : side.ordinal()) * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
		return looks[(int) (mixed >>> 61) & HIDDEN_LOOKS - 1];
	}

	/** Whether anything of a block glows, whichever of its looks it is shown in. */
	static boolean glows(BlockState state) {
		return GLOWS.computeIfAbsent(state, UvGlow::anyGlows);
	}

	private static boolean anyGlows(BlockState state) {
		if (state.getBlock() instanceof HiddenOreBlock)
			return true;
		if (glows.isEmpty() || state.getRenderShape() != RenderShape.MODEL)
			return false;
		BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
		RandomSource random = RandomSource.create();
		// a block picks its look by where it is: a few dozen places try them all
		for (int look = 0; look < 32; look++) {
			for (int side = 0; side <= 6; side++) {
				random.setSeed(look * 0x9E3779B97F4A7C15L);
				List<BakedQuad> quads = model.getQuads(state, side == 6 ? null : Direction.from3DDataValue(side), random,
					ModelData.EMPTY, null);
				for (BakedQuad quad : quads)
					if (glows.containsKey(quad.getSprite()))
						return true;
			}
		}
		return false;
	}
}
