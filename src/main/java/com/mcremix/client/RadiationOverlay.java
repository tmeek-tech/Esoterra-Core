package com.mcremix.client;

import com.mcremix.McRemix;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

/**
 * Radiation built up in a player, over their sight (Taran, 2026-12-12: "an effect over the screen like powdered snow,
 * but it would take longer to build up and settle back down"). A pale green haze creeps in from the edges as powder
 * snow's frost does, thicker the more has built up ({@link com.mcremix.radiation.Radiation}), and white specks flash in
 * it a tick or two at a time, as radiation struck the film of the cameras at Chernobyl: now and then by a vein of ore,
 * a steady flurry when full. Most flash toward the edges, few over the middle where you look.
 */
public final class RadiationOverlay {
	static final ResourceLocation HAZE = McRemix.asResource("textures/misc/radiation_haze.png");
	static final ResourceLocation SPECK = McRemix.asResource("textures/misc/radiation_speck.png");
	/** The speck's picture: a soft cross, three pixels across. */
	static final int SPECK_SIZE = 3;
	/** Specks a tick when full. */
	static final float SPECKS = 3;
	private static final int MOST = 64;

	// each speck: where, from 0 to 1 across and down; whether it is a whole cross or its middle; ticks left and had
	private static final float[] X = new float[MOST], Y = new float[MOST];
	private static final boolean[] CROSS = new boolean[MOST];
	private static final int[] LEFT = new int[MOST], LIFE = new int[MOST];
	private static int count;

	private RadiationOverlay() {}

	public static void register(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.FROSTBITE.id(), "radiation", RadiationOverlay::render);
	}

	/** A tick of the specks: the old fade, the spent go, and new ones flash, more the more has built up. */
	static void tick(RandomSource random, float built) {
		int kept = 0;
		for (int i = 0; i < count; i++)
			if (--LEFT[i] > 0) {
				X[kept] = X[i];
				Y[kept] = Y[i];
				CROSS[kept] = CROSS[i];
				LEFT[kept] = LEFT[i];
				LIFE[kept] = LIFE[i];
				kept++;
			}
		count = kept;
		float expected = SPECKS * built * Mth.sqrt(built);
		int fresh = (int) expected + (random.nextFloat() < expected - (int) expected ? 1 : 0);
		for (int k = 0; k < fresh && count < MOST; k++)
			flash(random);
	}

	private static void flash(RandomSource random) {
		float x = 0, y = 0;
		for (int tries = 0; tries < 4; tries++) {
			x = random.nextFloat();
			y = random.nextFloat();
			float edge = Math.max(Math.abs(2 * x - 1), Math.abs(2 * y - 1));
			if (random.nextFloat() < 0.15f + 0.85f * edge * edge)
				break;
		}
		X[count] = x;
		Y[count] = y;
		CROSS[count] = random.nextInt(3) == 0;
		LIFE[count] = LEFT[count] = 1 + random.nextInt(3);
		count++;
	}

	static void clear() {
		count = 0;
	}

	static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		float built = RadiationClient.shown(partialTick);
		if (built <= 0.002f && count == 0)
			return;
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		if (built > 0.002f) {
			// a little shows early: the haze's strength goes as the square root of how much has built up
			graphics.setColor(1, 1, 1, Mth.sqrt(built));
			graphics.blit(HAZE, 0, 0, -90, 0, 0, width, height, width, height);
		}
		for (int i = 0; i < count; i++) {
			float fade = Mth.clamp((LEFT[i] - partialTick + 1) / (LIFE[i] + 1), 0, 1);
			graphics.setColor(1, 1, 1, fade * (0.55f + 0.45f * built));
			int size = CROSS[i] ? SPECK_SIZE : 1;
			int x = (int) (X[i] * (width - size)), y = (int) (Y[i] * (height - size));
			// a cross is the whole picture; a single speck only its bright middle
			float u = CROSS[i] ? 0 : 1;
			graphics.blit(SPECK, x, y, -90, u, u, size, size, SPECK_SIZE, SPECK_SIZE);
		}
		graphics.setColor(1, 1, 1, 1);
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
	}
}
