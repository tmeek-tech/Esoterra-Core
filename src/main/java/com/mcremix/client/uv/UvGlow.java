package com.mcremix.client.uv;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.ores.HiddenOreBlock;

import com.mojang.blaze3d.platform.NativeImage;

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
 * glow by adding one. What of it goes on glowing a while once the light is gone has a second picture, at
 * {@code block/uv/lingers/<its namespace>/<its path>}. Another mod can keep them with its own textures instead, under the
 * texture's name with {@code _uvglow} and {@code _uvglow_lingers} after it (0.161.0; Esoterra: Depths does, whose crystals
 * are vanilla's recoloured as the game loads, their glows with them). An ore that looks like plain rock ({@link HiddenOreBlock}) shares
 * the rock's own texture, so its glow goes by its mineral instead: {@code block/uv/hidden/<mineral>_0} to {@code _3}, or,
 * in a rock that glows itself, {@code block/uv/hidden/<rock>_<mineral>_0} to {@code _3}.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class UvGlow {
	/** How many pictures of its glow each hidden ore's mineral has, one picked for each face of each block. */
	public static final int HIDDEN_LOOKS = 4;
	private static final String FOLDER = "block/uv/", HIDDEN = "hidden/", LINGERS = "lingers/";
	private static final String BESIDE = "_uvglow", BESIDE_LINGERS = "_uvglow_lingers";
	/** The least alpha of a pixel that counts as glowing, for how much of a texture does. */
	private static final int FAINT = 40;

	private static Map<TextureAtlasSprite, Glow> glows = Map.of();
	private static Map<String, Glow[]> hidden = Map.of();
	/** Whether each block has anything that glows, found out as each is first asked about. */
	private static final Map<BlockState, Boolean> GLOWS = new IdentityHashMap<>();

	/**
	 * The light a texture gives off.
	 *
	 * @param plain   the texture, or null for a hidden ore's, which is drawn in whichever its rock is
	 * @param picture the light, over the same pixels
	 * @param lingers what of it goes on for a while once the lamp has moved on, or null if it all goes out at once
	 * @param covers  how much of the texture gives any off, however faint, 0 to 1
	 */
	public record Glow(@Nullable TextureAtlasSprite plain, TextureAtlasSprite picture,
		@Nullable TextureAtlasSprite lingers, float covers) {
		private static Glow of(@Nullable TextureAtlasSprite plain, TextureAtlasSprite picture,
			@Nullable TextureAtlasSprite lingers) {
			NativeImage image = picture.contents().getOriginalImage();
			int glowing = 0;
			for (int y = 0; y < image.getHeight(); y++)
				for (int x = 0; x < image.getWidth(); x++)
					if (image.getPixelRGBA(x, y) >>> 24 >= FAINT)
						glowing++;
			return new Glow(plain, picture, lingers, glowing / (float) (image.getWidth() * image.getHeight()));
		}
	}

	/** Where in one picture a point at {@code u} across the sheet falls, from where it is in another. */
	static float u(TextureAtlasSprite from, TextureAtlasSprite to, float u) {
		return to.getU0() + (u - from.getU0()) / (from.getU1() - from.getU0()) * (to.getU1() - to.getU0());
	}

	static float v(TextureAtlasSprite from, TextureAtlasSprite to, float v) {
		return to.getV0() + (v - from.getV0()) / (from.getV1() - from.getV0()) * (to.getV1() - to.getV0());
	}

	private UvGlow() {}

	@SubscribeEvent
	public static void onStitched(TextureStitchEvent.Post event) {
		TextureAtlas atlas = event.getAtlas();
		if (!atlas.location().equals(TextureAtlas.LOCATION_BLOCKS))
			return;
		Map<TextureAtlasSprite, Glow> found = new IdentityHashMap<>();
		Map<String, Glow[]> ores = new HashMap<>();
		TextureAtlasSprite missing = atlas.getSprite(new ResourceLocation(McRemix.ID, "block/uv/no_such_texture"));
		for (ResourceLocation name : atlas.getTextureLocations()) {
			if (name.getPath().endsWith(BESIDE)) {
				String of = name.getPath().substring(0, name.getPath().length() - BESIDE.length());
				TextureAtlasSprite plain = atlas.getSprite(new ResourceLocation(name.getNamespace(), of));
				TextureAtlasSprite lingers = atlas.getSprite(new ResourceLocation(name.getNamespace(), of + BESIDE_LINGERS));
				if (plain != missing)
					found.put(plain, Glow.of(plain, atlas.getSprite(name), lingers == missing ? null : lingers));
				continue;
			}
			if (!name.getNamespace().equals(McRemix.ID) || !name.getPath().startsWith(FOLDER))
				continue;
			String path = name.getPath().substring(FOLDER.length());
			if (path.startsWith(LINGERS))
				continue;
			TextureAtlasSprite picture = atlas.getSprite(name);
			if (path.startsWith(HIDDEN)) {
				int look = path.lastIndexOf('_');
				ores.computeIfAbsent(path.substring(HIDDEN.length(), look), m -> new Glow[HIDDEN_LOOKS])[
					Integer.parseInt(path.substring(look + 1))] = Glow.of(null, picture, null);
				continue;
			}
			int slash = path.indexOf('/');
			TextureAtlasSprite plain = atlas
				.getSprite(new ResourceLocation(path.substring(0, slash), path.substring(slash + 1)));
			// one for a texture of a mod that isn't there glows on nothing
			if (plain == missing)
				continue;
			TextureAtlasSprite lingers = atlas.getSprite(new ResourceLocation(McRemix.ID, FOLDER + LINGERS + path));
			found.put(plain, Glow.of(plain, picture, lingers == missing ? null : lingers));
		}
		glows = found;
		hidden = ores;
		GLOWS.clear();
		ItemGlow.forget();
		UvBlooms.forget();
	}

	/** What a texture gives off under the lamp, or null if it stays dark. */
	@Nullable
	public static Glow of(TextureAtlasSprite plain) {
		return glows.get(plain);
	}

	/**
	 * What a face gives off, or null if it stays dark: by the texture its middle falls in, which is not always the one it
	 * names, as Create's connected textures are drawn from a sheet of their own.
	 */
	@Nullable
	static Glow of(BakedQuad quad) {
		if (glows.isEmpty())
			return null;
		TextureAtlasSprite named = quad.getSprite();
		int[] data = quad.getVertices();
		int size = data.length / 4;
		float u = 0, v = 0;
		for (int i = 0; i < 4; i++) {
			u += Float.intBitsToFloat(data[i * size + 4]) / 4;
			v += Float.intBitsToFloat(data[i * size + 5]) / 4;
		}
		if (within(named, u, v))
			return glows.get(named);
		for (Glow glow : glows.values())
			if (within(glow.plain, u, v))
				return glow;
		return null;
	}

	private static boolean within(TextureAtlasSprite sprite, float u, float v) {
		return u >= sprite.getU0() && u <= sprite.getU1() && v >= sprite.getV0() && v <= sprite.getV1();
	}

	/** What a hidden ore gives off on one of its faces: its look picked by where the block is, as a rock's is. */
	@Nullable
	static Glow hidden(HiddenOreBlock ore, long seed, @Nullable Direction side) {
		Glow[] looks = hidden.get(ore.host.id + "_" + ore.mineral.id);
		if (looks == null)
			looks = hidden.get(ore.mineral.id);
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
					if (of(quad) != null)
						return true;
			}
		}
		return false;
	}
}
