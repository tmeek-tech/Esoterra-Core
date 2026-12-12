package com.mcremix.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * One atom held in a Penning trap, drawn as the periodic table page draws it (0.134.0, card 139's pick): a glowing dot in
 * its element's colour tracing the trap's three motions at once, a slow circle round the trap's axis (the magnetron
 * motion), a fast small one round that (the cyclotron motion) and a bounce up and down between the end caps (the axial
 * motion), with a trail fading behind it. Sizes are in pixels of the trap's block.
 */
public final class AtomGlow {
	/** The radii of the slow and fast circles and the height of the bounce, in pixels. */
	public static final float SLOW = 1.1f, FAST = 0.45f, BOUNCE = 1.5f;
	/** How fast each goes, in radians a second, as the page has them. */
	public static final double SLOW_RATE = 0.55, FAST_RATE = 11, BOUNCE_RATE = 3.3;
	/** How long a trail it leaves, in seconds, and in how many dots. */
	public static final double TRAIL = 1.7;
	public static final int DOTS = 28;

	private AtomGlow() {}

	/** Where the atom is {@code t} seconds in, from the trap's middle, in pixels. */
	public static float[] at(double t) {
		float x = (float) (SLOW * Math.cos(SLOW_RATE * t) + FAST * Math.cos(FAST_RATE * t));
		float z = (float) (SLOW * Math.sin(SLOW_RATE * t) + FAST * Math.sin(FAST_RATE * t));
		float y = (float) (BOUNCE * Math.cos(BOUNCE_RATE * t));
		return new float[] { x, y, z };
	}

	/**
	 * Draws the atom and its trail about {@code (cx, cy, cz)} pixels in the pose's block, {@code t} seconds into its
	 * motion, in {@code colour} (0xRRGGBB).
	 */
	public static void draw(PoseStack ms, MultiBufferSource buffer, int colour, double t, float cx, float cy,
		float cz) {
		VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
		Matrix4f pose = ms.last().pose();
		float r = (colour >> 16 & 255) / 255f, g = (colour >> 8 & 255) / 255f, b = (colour & 255) / 255f;
		// brighten dark colours a little so every atom reads as a light
		float most = Math.max(r, Math.max(g, b));
		if (most < 0.7f && most > 0) {
			float k = 0.7f / most;
			r *= k;
			g *= k;
			b *= k;
		}
		for (int i = DOTS; i >= 0; i--) {
			double when = t - TRAIL * i / DOTS;
			float[] p = at(when);
			float fade = 1 - i / (float) (DOTS + 1);
			float size = i == 0 ? 0.42f : 0.12f + 0.2f * fade;
			float alpha = i == 0 ? 1 : 0.55f * fade * fade;
			cube(vc, pose, (cx + p[0]) / 16, (cy + p[1]) / 16, (cz + p[2]) / 16, size / 16, r, g, b, alpha);
			if (i == 0) {
				// a soft halo round the atom itself
				cube(vc, pose, (cx + p[0]) / 16, (cy + p[1]) / 16, (cz + p[2]) / 16, 0.9f / 16, r, g, b, 0.18f);
			}
		}
	}

	/** A small cube about a middle, every face lit the same. */
	private static void cube(VertexConsumer vc, Matrix4f pose, float x, float y, float z, float h, float r, float g,
		float b, float a) {
		float x0 = x - h, x1 = x + h, y0 = y - h, y1 = y + h, z0 = z - h, z1 = z + h;
		quad(vc, pose, r, g, b, a, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
		quad(vc, pose, r, g, b, a, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
		quad(vc, pose, r, g, b, a, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
		quad(vc, pose, r, g, b, a, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
		quad(vc, pose, r, g, b, a, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
		quad(vc, pose, r, g, b, a, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
	}

	private static void quad(VertexConsumer vc, Matrix4f pose, float r, float g, float b, float a, float... c) {
		for (int i = 0; i < 4; i++)
			vc.vertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).color(r, g, b, a).endVertex();
	}
}
