package com.mcremix.client.car;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.world.item.DyeColor;

/**
 * The off-roader's paints (0.48.0; bright since 0.50.1, as a toy truck's are): each dye as the awning would be painted
 * in it, and the red it comes in before any (0.52.1, when the rover became its one body). Painted faces are drawn light
 * grey ({@link #BASE}), so each is the tint that turns that grey into the paint. Seats' cushions take their seat's
 * colour the same way, and the hem round a banner laid over the awning takes the banner's.
 */
public final class OffRoaderPaint {
	/** How light the painted faces are drawn, before the paint tints them. */
	public static final int BASE = 232;
	/** Unpainted, as it comes. */
	private static final int FACTORY = 0xC8322C;
	private static final Map<DyeColor, Integer> PAINT = new EnumMap<>(DyeColor.class);

	static {
		PAINT.put(DyeColor.WHITE, 0xEEEEE8);
		PAINT.put(DyeColor.LIGHT_GRAY, 0xB0B2B0);
		PAINT.put(DyeColor.GRAY, 0x6C7074);
		PAINT.put(DyeColor.BLACK, 0x46484C);
		PAINT.put(DyeColor.BROWN, 0x8A5C38);
		PAINT.put(DyeColor.RED, 0xC8322C);
		PAINT.put(DyeColor.ORANGE, 0xEE7A20);
		PAINT.put(DyeColor.YELLOW, 0xF2D23C);
		PAINT.put(DyeColor.LIME, 0x8CCC3C);
		PAINT.put(DyeColor.GREEN, 0x46A044);
		PAINT.put(DyeColor.CYAN, 0x24A8B0);
		PAINT.put(DyeColor.LIGHT_BLUE, 0x5CB8EE);
		PAINT.put(DyeColor.BLUE, 0x3A5ED0);
		PAINT.put(DyeColor.PURPLE, 0x8A46C4);
		PAINT.put(DyeColor.MAGENTA, 0xCC4CBC);
		PAINT.put(DyeColor.PINK, 0xF290B4);
	}

	private OffRoaderPaint() {}

	/** The tint for the awning's paint; the red it comes in for none. */
	public static int body(@Nullable DyeColor colour) {
		return tint(colour(colour));
	}

	/** A seat cushion's tint: a cloth of its colour, a shade softer than paint. */
	public static int seat(DyeColor colour) {
		int c = PAINT.get(colour);
		return tint(mix(c, 0x808080, 0.12f));
	}

	/** A banner's hem: the colour the game dyes a banner's cloth in {@code colour}. */
	public static int cloth(DyeColor colour) {
		float[] c = colour.getTextureDiffuseColors();
		return tint(Math.round(c[0] * 255) << 16 | Math.round(c[1] * 255) << 8 | Math.round(c[2] * 255));
	}

	/** The colour itself, as it looks painted. */
	public static int colour(@Nullable DyeColor colour) {
		return colour == null ? FACTORY : PAINT.get(colour);
	}

	private static int tint(int rgb) {
		int r = Math.min(255, (rgb >> 16 & 255) * 255 / BASE);
		int g = Math.min(255, (rgb >> 8 & 255) * 255 / BASE);
		int b = Math.min(255, (rgb & 255) * 255 / BASE);
		return r << 16 | g << 8 | b;
	}

	private static int mix(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | g << 8 | bl;
	}
}
