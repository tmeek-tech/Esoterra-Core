package com.mcremix.client.fluids;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

/**
 * The colour a liquid gives water it is poured into ({@link TintedWater}): the average of its still texture, as it is
 * tinted, brightened by as much as water's own grey texture darkens what it is drawn in, so honey poured into water
 * looks the colour of honey, not of honey in shadow.
 */
public final class FluidColours {
	private record Key(Fluid fluid, CompoundTag tag) {}

	private static final Map<Key, Integer> CACHE = new HashMap<>();
	private static float waterShade = -1;

	private FluidColours() {}

	/** Forgets what it worked out, when the textures may have changed. */
	public static void forget() {
		CACHE.clear();
		waterShade = -1;
	}

	/** {@code liquid}'s colour in water, as {@code 0xRRGGBB}. Only on the client's main thread. */
	public static int inWater(FluidStack liquid) {
		Key key = new Key(liquid.getFluid(), liquid.getTag() == null ? null : liquid.getTag().copy());
		Integer known = CACHE.get(key);
		if (known != null)
			return known;
		int average = average(liquid);
		float shade = waterShade();
		int r = Math.min(255, Math.round((average >> 16 & 255) / shade)),
			g = Math.min(255, Math.round((average >> 8 & 255) / shade)),
			b = Math.min(255, Math.round((average & 255) / shade));
		int colour = r << 16 | g << 8 | b;
		CACHE.put(key, colour);
		return colour;
	}

	/** How dark water's still texture is drawn, from 0 to 1: what any colour water is given is multiplied by. */
	private static float waterShade() {
		if (waterShade < 0) {
			int average = average(new FluidStack(Fluids.WATER, 1), false);
			float lightness = Math.max(average >> 16 & 255, Math.max(average >> 8 & 255, average & 255)) / 255f;
			waterShade = Math.max(.4f, Math.min(1, lightness));
		}
		return waterShade;
	}

	/** The average colour of {@code liquid}'s still texture, as it is tinted, as {@code 0xRRGGBB}. */
	public static int average(FluidStack liquid) {
		return average(liquid, true);
	}

	private static int average(FluidStack liquid, boolean tinted) {
		IClientFluidTypeExtensions client = IClientFluidTypeExtensions.of(liquid.getFluid());
		int tint = tinted ? client.getTintColor(liquid) : 0xFFFFFFFF;
		ResourceLocation still = client.getStillTexture(liquid);
		int r = 255, g = 255, b = 255;
		if (still != null) {
			TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
			SpriteContents contents = sprite.contents();
			NativeImage image = contents.getOriginalImage();
			// the first frame of an animated texture: the image holds them one under another
			int w = Math.min(contents.width(), image.getWidth()), h = Math.min(contents.height(), image.getHeight());
			long sr = 0, sg = 0, sb = 0, weight = 0;
			for (int y = 0; y < h; y++)
				for (int x = 0; x < w; x++) {
					int abgr = image.getPixelRGBA(x, y);
					int a = abgr >>> 24;
					if (a == 0)
						continue;
					sr += (long) (abgr & 255) * a;
					sg += (long) (abgr >> 8 & 255) * a;
					sb += (long) (abgr >> 16 & 255) * a;
					weight += a;
				}
			if (weight > 0) {
				r = (int) (sr / weight);
				g = (int) (sg / weight);
				b = (int) (sb / weight);
			}
		}
		r = r * (tint >> 16 & 255) / 255;
		g = g * (tint >> 8 & 255) / 255;
		b = b * (tint & 255) / 255;
		return r << 16 | g << 8 | b;
	}
}
