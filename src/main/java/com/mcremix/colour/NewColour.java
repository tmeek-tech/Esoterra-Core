package com.mcremix.colour;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.MapColor;

/**
 * The sixteen colours this mod adds (design/new-colours.md): first the coal tar dyes' (0.29.0), plum, indigo,
 * malachite green and maroon, with lilac, periwinkle and mint mixed from the first three and white, as vanilla mixes
 * pink and light blue, and orchid from plum and pink, as vanilla's magenta is mixed from purple and pink (plum and orchid
 * were mauve and rose until 0.58.0, Taran's swap); then eight more (0.58.0), the earth colours ochre and sienna, teal
 * from verdigris and forest green from naphthol green, with tan, coral, aqua and sage mixed from them and white.
 * {@code DyeColorMixin} adds them to vanilla's DyeColor, in this order, after its sixteen; a sheep has room for no more
 * ({@code SheepMixin}). Kept apart from DyeColor so that it can be read while DyeColor is still being made.
 */
public enum NewColour {
	PLUM("plum", 0x5E2A55, MapColor.WARPED_HYPHAE, 0x5B2752, 0x9C4F8E, "purple"),
	LILAC("lilac", 0xC9A6D4, MapColor.CLAY, 0xC8A2D2, 0xE8CCF2, "magenta"),
	INDIGO("indigo", 0x2B3F7E, MapColor.TERRACOTTA_BLUE, 0x2A3D7A, 0x4B6BD0, "blue"),
	PERIWINKLE("periwinkle", 0x8E9AE0, MapColor.COLOR_LIGHT_BLUE, 0x8C98DC, 0xB8C2FF, "light_blue"),
	MALACHITE_GREEN("malachite_green", 0x1E9E6A, MapColor.WARPED_WART_BLOCK, 0x1C9A66, 0x2EE89C, "cyan"),
	MINT("mint", 0x8FDDB4, MapColor.DIAMOND, 0x8CD9B0, 0xB8FFD8, "lime"),
	MAROON("maroon", 0x7E2033, MapColor.NETHER, 0x7A1E30, 0xC0304E, "red"),
	ORCHID("orchid", 0xD47CCB, MapColor.COLOR_PINK, 0xD179C8, 0xFFA5F6, "magenta"),
	OCHRE("ochre", 0xC8952C, MapColor.TERRACOTTA_YELLOW, 0xC59228, 0xFFC61A, "orange"),
	TAN("tan", 0xD8BC90, MapColor.TERRACOTTA_WHITE, 0xD5B98D, 0xF9E0BA, "yellow"),
	SIENNA("sienna", 0xC0603F, MapColor.TERRACOTTA_ORANGE, 0xBD5D3C, 0xFF8555, "orange"),
	CORAL("coral", 0xF59A80, MapColor.RAW_IRON, 0xF2977D, 0xFFC2AB, "pink"),
	TEAL("teal", 0x1F7A7A, MapColor.WARPED_NYLIUM, 0x1A7777, 0x2CB3B3, "cyan"),
	AQUA("aqua", 0x5CC8C4, MapColor.DIAMOND, 0x58C5C1, 0x92E9E5, "light_blue"),
	FOREST_GREEN("forest_green", 0x2E5E34, MapColor.TERRACOTTA_GREEN, 0x2B5B31, 0x4F9457, "green"),
	SAGE("sage", 0xA3B88E, MapColor.GLOW_LICHEN, 0xA0B58B, 0xC8DAB6, "lime");

	public final String id;
	/** DyeColor's textureDiffuseColor: what wool, fleece, leather, banners and beacons take from it. */
	public final int diffuse;
	public final MapColor mapColor;
	public final int firework;
	/** The colour of sign text written in it. */
	public final int text;
	/** The vanilla colour it is nearest, whose textures it is recoloured from (tools/gen_colours.py). */
	private final String nearest;

	NewColour(String id, int diffuse, MapColor mapColor, int firework, int text, String nearest) {
		this.id = id;
		this.diffuse = diffuse;
		this.mapColor = mapColor;
		this.firework = firework;
		this.text = text;
		this.nearest = nearest;
	}

	public DyeColor nearestVanilla() {
		return DyeColor.byName(nearest, DyeColor.BLACK);
	}

	/** Vanilla's sixteen come first. */
	public static final int FIRST_ID = 16;

	public DyeColor dye() {
		return DyeColor.byId(FIRST_ID + ordinal());
	}

	public static boolean isNew(DyeColor colour) {
		return colour.getId() >= FIRST_ID;
	}

	public static NewColour of(DyeColor colour) {
		return isNew(colour) ? values()[colour.getId() - FIRST_ID] : null;
	}
}
