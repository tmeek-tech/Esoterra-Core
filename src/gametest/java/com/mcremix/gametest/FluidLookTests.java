package com.mcremix.gametest;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.imageio.ImageIO;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 0.88.0 (Taran: "Can you make all the fluids in this mod look good? Molten metals are already done and the types of
 * water should just get the water textures."): the chemical works' liquids and gases are each drawn as what they are
 * (tools/gen_fluids.py), and salt, warm and cold water as water is.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class FluidLookTests {
	/** The floor the mod's darkest outlines keep to: anything darker reads as black. */
	private static final double DARKEST = 22;

	/**
	 * Every chemical but the waters ships its own still and flowing textures, animated (16 and 32 pixels across, frame
	 * under frame), with nothing in them near-black and its darkest 2% no darker than 0.7 of its mean, so that no mark
	 * stands out hard; its block's particle is its still texture. The waters ship none of their own: their blocks'
	 * particle is vanilla's water, and their tint is a blue.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyChemicalIsDrawnAsWhatItIs(GameTestHelper h) {
		for (Chemical chemical : Chemical.values()) {
			String id = chemical.id;
			String particle = SandMoldTests.json("models", "block", id + ".json").getAsJsonObject("textures")
				.get("particle").getAsString();
			int tint = chemical.waterTint();
			if (tint != 0) {
				h.assertTrue(particle.equals("minecraft:block/water_still"),
					id + " should be drawn as water, its particle vanilla's water_still, not " + particle);
				h.assertTrue(!Files.exists(SandMoldTests.resource("textures", "block", id + "_still.png")),
					id + " should have no still texture of its own left");
				h.assertTrue((tint & 255) > (tint >> 16 & 255) && (tint & 255) > (tint >> 8 & 255),
					String.format("%s's tint #%06X should be a blue", id, tint));
				continue;
			}
			h.assertTrue(particle.equals("esoterra_core:block/" + id + "_still"),
				id + "'s particle should be its own still texture, not " + particle);
			for (String kind : new String[] { "still", "flow" }) {
				String name = id + "_" + kind + ".png";
				Path png = SandMoldTests.resource("textures", "block", name),
					meta = SandMoldTests.resource("textures", "block", name + ".mcmeta");
				h.assertTrue(Files.exists(png) && Files.exists(meta),
					id + " should have its own " + name + " and its .mcmeta");
				BufferedImage image = read(png);
				int across = kind.equals("still") ? 16 : 32;
				int wide = image.getWidth(), high = image.getHeight();
				h.assertTrue(wide == across && high % across == 0 && high > across,
					name + " should be frames " + across + " across, one under another, not " + wide + " x " + high);
				double[] luma = luma(image);
				double mean = Arrays.stream(luma).average().orElse(0);
				h.assertTrue(luma[0] >= DARKEST, String.format(
					"%s should have nothing near-black, but its darkest pixel is luma %.0f", name, luma[0]));
				h.assertTrue(luma[luma.length / 50] >= 0.7 * mean,
					String.format("%s's darkest 2%% should be at least 0.7 of its mean, not %.2f", name,
						luma[luma.length / 50] / mean));
			}
		}
		h.succeed();
	}

	/**
	 * 0.90.0 (Taran: "Can you tweak the crude oil texture so that when it tiles it doesn't have a bunch of lines through
	 * it? My other mod Exploration Remix uses it in its underground pools."): crude oil generates in pools, where its
	 * still texture is tiled across many blocks, so no row or column of any frame of it is more than 12% lighter or
	 * darker on average than the frame, which tiled would run as a line across the pool or down it. (0.88.0's drew a
	 * row 57% lighter; vanilla's lava keeps within 17%.)
	 */
	@GameTest(template = GT.PLATFORM)
	public static void crudeOilTilesWithoutLines(GameTestHelper h) {
		String name = "crude_oil_still.png";
		BufferedImage image = read(SandMoldTests.resource("textures", "block", name));
		int across = image.getWidth();
		for (int frame = 0; frame < image.getHeight() / across; frame++) {
			double[] rows = new double[across], cols = new double[across];
			double mean = 0;
			for (int y = 0; y < across; y++)
				for (int x = 0; x < across; x++) {
					double luma = luma(image.getRGB(x, frame * across + y)) / across;
					rows[y] += luma;
					cols[x] += luma;
					mean += luma / across;
				}
			for (int i = 0; i < across; i++)
				for (String line : new String[] { "row", "column" }) {
					double off = Math.abs((line.equals("row") ? rows : cols)[i] - mean) / mean;
					h.assertTrue(off <= 0.12, String.format(
						"%s, frame %d: %s %d is %.0f%% off the frame's mean, which would tile into a line", name,
						frame, line, i, off * 100));
				}
		}
		h.succeed();
	}

	/** The luma of every pixel of every frame, darkest first. */
	private static double[] luma(BufferedImage image) {
		double[] luma = new double[image.getWidth() * image.getHeight()];
		int i = 0;
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
				luma[i++] = luma(image.getRGB(x, y));
		Arrays.sort(luma);
		return luma;
	}

	private static double luma(int argb) {
		return 0.2126 * (argb >> 16 & 255) + 0.7152 * (argb >> 8 & 255) + 0.0722 * (argb & 255);
	}

	private static BufferedImage read(Path png) {
		try (InputStream in = Files.newInputStream(png)) {
			return ImageIO.read(in);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
