package com.mcremix.client.car;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.world.item.DyeColor;

/**
 * The off-roader's paints (0.48.0): each dye as a car would be painted in it, a little deeper and greyer than the dye
 * itself, as a car's enamel is, and its grey primer before any. Painted faces are drawn light grey ({@link #BASE}), so
 * each is the tint that turns that grey into the paint. Seats' cushions take their seat's colour the same way.
 */
public final class OffRoaderPaint {
	/** How light the painted faces are drawn, before the paint tints them. */
	public static final int BASE = 232;
	private static final int PRIMER = 0x8C8E88;
	private static final Map<DyeColor, Integer> PAINT = new EnumMap<>(DyeColor.class);

	static {
		PAINT.put(DyeColor.WHITE, 0xE6E6E0);
		PAINT.put(DyeColor.LIGHT_GRAY, 0xA8AAA8);
		PAINT.put(DyeColor.GRAY, 0x64686C);
		PAINT.put(DyeColor.BLACK, 0x3C3E42);
		PAINT.put(DyeColor.BROWN, 0x74543A);
		PAINT.put(DyeColor.RED, 0xA42A26);
		PAINT.put(DyeColor.ORANGE, 0xD26E22);
		PAINT.put(DyeColor.YELLOW, 0xDCB432);
		PAINT.put(DyeColor.LIME, 0x82A834);
		// green is the olive drab an off-roader is so often seen in
		PAINT.put(DyeColor.GREEN, 0x56643A);
		PAINT.put(DyeColor.CYAN, 0x28828C);
		PAINT.put(DyeColor.LIGHT_BLUE, 0x649ED0);
		PAINT.put(DyeColor.BLUE, 0x2C4A94);
		PAINT.put(DyeColor.PURPLE, 0x6A388C);
		PAINT.put(DyeColor.MAGENTA, 0xA84296);
		PAINT.put(DyeColor.PINK, 0xDC88A0);
	}

	private OffRoaderPaint() {}

	/** The tint for the body's paint; primer grey for none. */
	public static int body(@Nullable DyeColor colour) {
		return tint(colour == null ? PRIMER : PAINT.get(colour));
	}

	/** A seat cushion's tint: a cloth of its colour, a shade softer than paint. */
	public static int seat(DyeColor colour) {
		int c = PAINT.get(colour);
		return tint(mix(c, 0x808080, 0.12f));
	}

	/** The colour itself, as it looks painted: for the creative tab's and JEI's pictures. */
	public static int colour(@Nullable DyeColor colour) {
		return colour == null ? PRIMER : PAINT.get(colour);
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
