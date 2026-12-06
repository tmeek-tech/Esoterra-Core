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

	/**
	 * Every texture of the steel column, its condenser and vapour line, fresh and rusted, and of the blast furnace's
	 * casing (its hearth's jacket, its stack rings' corners and its stoves' shells), drawn as the Steel Casing's family.
	 */
	private static final String[] STEEL_FAMILY = { "steel_column_section", "steel_column_section_connected",
		"steel_column_section_top", "steel_column_section_top_connected", "steel_column_flange", "steel_column_nozzle",
		"steel_condenser_shell", "steel_condenser_head", "steel_vapour_line", "steel_vapour_line_end",
		"exposed_steel_column_section", "exposed_steel_column_section_connected", "exposed_steel_column_section_top",
		"exposed_steel_column_section_top_connected", "exposed_steel_column_flange", "exposed_steel_column_nozzle",
		"exposed_steel_condenser_shell", "exposed_steel_condenser_head", "exposed_steel_vapour_line",
		"exposed_steel_vapour_line_end", "blast_furnace/hearth_side", "blast_furnace/stack_corner",
		"blast_furnace/stove_shell", "blast_furnace/stove_shell_head", "blast_furnace/stove_shell_foot" };

	/**
	 * 0.103.0 (Taran: "Can you actually use the bolted plate texture for steel casings and also draw new textures for the
	 * steel column and the blast furnace that look like part of the same family? Make sure the textures keep up with
	 * Create's quality."): a lone steel column section's top is the Steel Casing's own face, and so is each corner of a
	 * blast furnace's stack ring, built of Steel Casing there; and every block's worth of every texture of the family
	 * is drawn as cleanly as the casings, with their depth but nothing near-black.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theSteelColumnAndBlastFurnaceAreDrawnAsTheSteelCasing(GameTestHelper h) {
		BufferedImage casing = texture("steel_casing");
		same(h, "steel_column_section_top", texture("steel_column_section_top"), 0, 0, casing);
		same(h, "blast_furnace/stack_corner", texture("blast_furnace/stack_corner"), 8, 0, casing);
		for (String name : STEEL_FAMILY) {
			BufferedImage image = texture(name);
			h.assertTrue(image.getWidth() % 16 == 0 && image.getHeight() % 16 == 0,
				name + " should be whole blocks' worth, not " + image.getWidth() + " x " + image.getHeight());
			for (int ty = 0; ty < image.getHeight() / 16; ty++)
				for (int tx = 0; tx < image.getWidth() / 16; tx++)
					clean(h, name + " at " + tx * 16 + ", " + ty * 16, image, tx * 16, ty * 16);
		}
		h.succeed();
	}

	/** A block texture by its path under textures/block, without .png. */
	private static BufferedImage texture(String name) {
		String[] path = ("textures/block/" + name + ".png").split("/");
		return FluidLookTests.read(SandMoldTests.resource(path));
	}

	/** Whether the 16 pixels square of {@code image} at (x0, y0) are {@code face}'s, pixel for pixel. */
	private static void same(GameTestHelper h, String name, BufferedImage image, int x0, int y0, BufferedImage face) {
		for (int i = 0; i < 256; i++)
			h.assertTrue(image.getRGB(x0 + i % 16, y0 + i / 16) == face.getRGB(i % 16, i / 16), String.format(
				"%s should be the Steel Casing's face at %d, %d, as the block it is built of", name, i % 16, i / 16));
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
