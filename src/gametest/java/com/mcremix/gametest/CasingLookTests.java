package com.mcremix.gametest;

import java.awt.image.BufferedImage;
import java.util.Arrays;

import com.mcremix.McRemix;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 0.101.0 (Taran: "Can you draw better textures for casing blocks? Give three options for each."): the Iron, Steel,
 * Aluminium and Titanium Casings are drawn in tools/gen_casings.py, in the looks Taran picked, and everything drawn on
 * a casing's face (gearboxes, clutches, encased parts, the tiers' machines) follows them.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class CasingLookTests {
	/** Every look a metal casing is drawn in: the four metals, iron's and steel's weathering, titanium's heat tints. */
	private static final String[] LOOKS = { "iron", "exposed_iron", "weathered_iron", "rusted_iron", "steel",
		"exposed_steel", "weathered_steel", "rusted_steel", "aluminium", "titanium", "gold_tinted_titanium",
		"purple_tinted_titanium", "blue_tinted_titanium" };
	/** The casings that join up across a wall as Create's do, from a sheet of 8 by 8 tiles. */
	private static final String[] CONNECTED = { "iron", "steel", "aluminium", "titanium", "gold_tinted_titanium",
		"purple_tinted_titanium", "blue_tinted_titanium" };
	/** The floor the mod's darkest outlines keep to: anything darker reads as black. */
	private static final double DARKEST = 22;

	/**
	 * Every metal casing's face is 16 pixels square and opaque, and each connected sheet draws Create's 47 tiles whole
	 * and leaves the rest clear. Every face and tile has depth as Create's casings do (Taran: "I think all of them are
	 * too flat"), a bright frame round a panel sunk in its shadow, but nothing near-black, and its darkest 2% no darker
	 * than a quarter of its mean (Create's railway casing's is 0.26 of it, its andesite casing's 0.65): shadows are a
	 * share of the metal's own lightness, never black.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyMetalCasingIsDrawnCleanly(GameTestHelper h) {
		for (String look : LOOKS) {
			String name = look + "_casing.png";
			BufferedImage image = FluidLookTests.read(SandMoldTests.resource("textures", "block", name));
			h.assertTrue(image.getWidth() == 16 && image.getHeight() == 16,
				name + " should be 16 x 16, not " + image.getWidth() + " x " + image.getHeight());
			clean(h, name, image, 0, 0);
		}
		for (String look : CONNECTED) {
			String name = look + "_casing_connected.png";
			BufferedImage image = FluidLookTests.read(SandMoldTests.resource("textures", "block", name));
			h.assertTrue(image.getWidth() == 128 && image.getHeight() == 128,
				name + " should be 128 x 128, not " + image.getWidth() + " x " + image.getHeight());
			int drawn = 0;
			for (int ty = 0; ty < 8; ty++)
				for (int tx = 0; tx < 8; tx++) {
					int opaque = 0;
					for (int i = 0; i < 256; i++)
						if (image.getRGB(tx * 16 + i % 16, ty * 16 + i / 16) >>> 24 == 255)
							opaque++;
					String tile = name + "'s tile " + tx + ", " + ty;
					h.assertTrue(opaque == 0 || opaque == 256, tile + " should be wholly drawn or wholly clear");
					if (opaque == 256) {
						drawn++;
						clean(h, tile, image, tx * 16, ty * 16);
					}
				}
			h.assertTrue(drawn == 47, name + " should draw Create's 47 connected tiles, not " + drawn);
		}
		h.succeed();
	}

	/** Every texture of the steel column and its condenser, fresh and rusted. */
	private static final String[] STEEL_COLUMN = { "steel_column_section", "steel_column_section_connected",
		"steel_column_section_top", "steel_column_section_top_connected", "steel_column_flange", "steel_column_nozzle",
		"steel_condenser_shell", "steel_condenser_head", "exposed_steel_column_section",
		"exposed_steel_column_section_connected", "exposed_steel_column_section_top",
		"exposed_steel_column_section_top_connected", "exposed_steel_column_flange", "exposed_steel_column_nozzle",
		"exposed_steel_condenser_shell", "exposed_steel_condenser_head" };
	/** The fresh column's faces, each drawn in a few clean shades. */
	private static final String[] STYLIZED = { "steel_column_section", "steel_column_section_top",
		"steel_column_flange", "steel_column_nozzle", "steel_condenser_shell", "steel_condenser_head" };
	/** The blast furnace's and the hot blast stove's steel: the hearth's jacket, the bosh, the bustle pipe, each ring's
	 * casing corners, the top's cone on each ring and the stove's eight-sided body. */
	private static final String[] FURNACE_STEEL = { "blast_furnace/hearth_side", "blast_furnace/bosh_side",
		"blast_furnace/bustle", "blast_furnace/stack_casing_0", "blast_furnace/stack_casing_1",
		"blast_furnace/stack_casing_2", "blast_furnace/stack_casing_3", "blast_furnace/top_cone_0",
		"blast_furnace/top_cone_1", "blast_furnace/top_cone_2", "blast_furnace/top_cone_3", "blast_furnace/stove_body" };
	/** The liquid air plant's aluminium column's looks and the textures each is drawn with. */
	private static final String[] ALUMINIUM_LOOKS = { "", "frosted_", "frozen_" };
	private static final String[] ALUMINIUM_PARTS = { "section", "section_connected", "section_top",
		"section_top_connected", "flange", "nozzle" };

	/**
	 * 0.105.0 (Taran: "make the old texture more stylized instead of realistic", then "Can you change the steel column
	 * texture to the stylized one with rounded shading? Use the steel pipe texture for its pipe."): the steel column is
	 * drawn as 0.102.0 drew it, its rivets where 0.102.0 put them, each a lit head over a dark pixel, but in a few clean
	 * shades rather than 0.102.0's speckle (at most ten to a face), and shaded round across each wall it makes, lit down
	 * its left and darker to its right, on a lone block as across a wall of two. Its vapour line is drawn with the Steel
	 * Pipe's own texture. Every texture of the column, of the blast furnace's and stove's steel and of the aluminium
	 * column (0.104.0, "Can you also do the aluminum column?") is drawn as cleanly as the casings: nothing near-black.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theSteelColumnIsStylizedAndShadedRound(GameTestHelper h) {
		rivets(h, "steel_column_section", 2, 6, 2, 9, 12, 6, 12, 9);
		rivets(h, "steel_column_section_top", 2, 2, 6, 2, 10, 2, 12, 2, 2, 6, 12, 6, 2, 10, 12, 10, 2, 12, 6, 12, 10,
			12, 12, 12);
		for (String name : STYLIZED) {
			BufferedImage image = texture(name);
			java.util.Set<Integer> shades = new java.util.HashSet<>();
			for (int i = 0; i < 256; i++)
				shades.add(image.getRGB(i % 16, i / 16));
			h.assertTrue(shades.size() <= 10, String.format(
				"%s should be drawn in a few clean shades, stylized, not %d", name, shades.size()));
		}
		// round: a lone block lit down its left and darker to its right; a wall of two the same across both blocks
		BufferedImage lone = texture("steel_column_section"), wall = texture("steel_column_section_connected");
		double lit = mean(lone, 0, 2, 5), dark = mean(lone, 0, 10, 14);
		h.assertTrue(lit >= 1.2 * dark, String.format(
			"a lone column block should be lit down its left, 1.2 times as bright as its right, not %.2f", lit / dark));
		double left = mean(wall, 16, 2, 7), right = mean(wall, 48, 7, 14);
		h.assertTrue(left >= 1.2 * right && mean(wall, 16, 7, 14) > right && mean(wall, 48, 2, 7) < left,
			String.format("a wall of two column blocks should be lit down its left and darken across it to its "
				+ "right, not %.0f to %.0f", left, right));
		for (String look : new String[] { "", "exposed_" }) {
			for (String model : new String[] { "vapour_line", "vapour_elbow" }) {
				String path = "steel_condenser/" + look + model;
				h.assertTrue(("esoterra_core:block/" + look + "steel_pipes").equals(modelTexture(path, "pipe")),
					path + " should be drawn with the Steel Pipe's own texture, not " + modelTexture(path, "pipe"));
			}
		}
		for (String name : STEEL_COLUMN)
			blocks(h, name);
		for (String name : FURNACE_STEEL)
			blocks(h, name);
		for (String look : ALUMINIUM_LOOKS)
			for (String part : ALUMINIUM_PARTS)
				blocks(h, look + "aluminium_column_" + part);
		h.succeed();
	}

	/** The mean luma of columns x0 to x1 (not including it) of a 16-pixel tile at x, down rows 4 to 11. */
	private static double mean(BufferedImage image, int x, int x0, int x1) {
		double sum = 0;
		for (int y = 20; y < 28; y++)
			for (int dx = x0; dx < x1; dx++)
				sum += FluidLookTests.luma(image.getRGB(x + dx, image.getHeight() > 16 ? y : y - 16));
		return sum / (8 * (x1 - x0));
	}

	/** The texture a block model in models/block gives a texture variable. */
	private static String modelTexture(String model, String variable) {
		try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(
			SandMoldTests.resource(("models/block/" + model + ".json").split("/")))) {
			return com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("textures")
				.get(variable).getAsString();
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** A block texture by its path under textures/block, without .png. */
	private static BufferedImage texture(String name) {
		String[] path = ("textures/block/" + name + ".png").split("/");
		return FluidLookTests.read(SandMoldTests.resource(path));
	}

	/** A block texture that is whole blocks' worth, each block's worth drawn cleanly. */
	private static BufferedImage blocks(GameTestHelper h, String name) {
		BufferedImage image = texture(name);
		h.assertTrue(image.getWidth() % 16 == 0 && image.getHeight() % 16 == 0,
			name + " should be whole blocks' worth, not " + image.getWidth() + " x " + image.getHeight());
		for (int ty = 0; ty < image.getHeight() / 16; ty++)
			for (int tx = 0; tx < image.getWidth() / 16; tx++)
				clean(h, name + " at " + tx * 16 + ", " + ty * 16, image, tx * 16, ty * 16);
		return image;
	}

	/**
	 * Whether {@code name} has a rivet at each (x, y) of {@code at}, as 0.102.0 drew them: a head lit brighter than the
	 * face's mean by a quarter, over a pixel no more than two thirds as bright as it.
	 */
	private static void rivets(GameTestHelper h, String name, int... at) {
		BufferedImage image = texture(name);
		double mean = 0;
		for (int i = 0; i < 256; i++)
			mean += FluidLookTests.luma(image.getRGB(i % 16, i / 16)) / 256;
		for (int i = 0; i < at.length; i += 2) {
			int x = at[i], y = at[i + 1];
			double head = FluidLookTests.luma(image.getRGB(x, y));
			double under = FluidLookTests.luma(image.getRGB(x, y + 1));
			h.assertTrue(head >= 1.25 * mean, String.format(
				"%s should have a rivet's lit head at %d, %d, as 0.102.0 had, not luma %.0f on a face of %.0f", name, x,
				y, head, mean));
			h.assertTrue(under <= 2 * head / 3, String.format(
				"%s's rivet at %d, %d should have its shadow under it, not luma %.0f under a head of %.0f", name, x, y,
				under, head));
		}
	}

	/** A face of 16 pixels at (x0, y0): opaque, nothing near-black, its darkest 2% at least a quarter of its mean. */
	private static void clean(GameTestHelper h, String name, BufferedImage image, int x0, int y0) {
		double[] luma = new double[256];
		for (int i = 0; i < 256; i++) {
			int argb = image.getRGB(x0 + i % 16, y0 + i / 16);
			h.assertTrue(argb >>> 24 == 255, name + " should be opaque at " + i % 16 + ", " + i / 16);
			luma[i] = FluidLookTests.luma(argb);
		}
		Arrays.sort(luma);
		double mean = Arrays.stream(luma).average().orElse(0);
		h.assertTrue(luma[0] >= DARKEST,
			String.format("%s should have nothing near-black, but its darkest pixel is luma %.0f", name, luma[0]));
		h.assertTrue(luma[5] >= 0.25 * mean, String.format(
			"%s's darkest 2%% should be at least a quarter of its mean, not %.2f", name, luma[5] / mean));
	}
}
