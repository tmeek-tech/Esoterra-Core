package com.mcremix.pockets;

import com.mcremix.ores.Hash;

import it.unimi.dsi.fastutil.longs.Long2FloatLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * The blocks a thread of a crystal pocket's vein goes through (0.170.0), from one end to the other along a bent line that
 * wavers as it goes: never thinner than what keeps every block of it beside the next one, so whoever digs after it never
 * loses it. Worked out from the bends and a seed, so each chunk it crosses gets the same one.
 */
final class Vein {
	/** How far apart along the line its blocks are looked for, and the least it is thick: half a block's corner to corner, and that step. */
	private static final double STEP = 0.25, LEAST = 1;
	/** How far it wavers from the line, and over how many blocks. */
	private static final double WAVER = 1.4, WAVE = 5;

	/** Each block, and how far along the thread it is: 0 to 1. */
	final Long2FloatLinkedOpenHashMap blocks = new Long2FloatLinkedOpenHashMap();

	/**
	 * @param bends four points: where it starts, two it bends toward, and where it ends
	 * @param from  how thick it is where it starts, as a radius, and {@code to} where it ends
	 */
	Vein(long seed, Vec3[] bends, double from, double to) {
		blocks.defaultReturnValue(-1);
		double length = bends[0].distanceTo(bends[1]) + bends[1].distanceTo(bends[2]) + bends[2].distanceTo(bends[3]);
		int steps = (int) Math.ceil(length / STEP);
		for (int n = 0; n <= steps; n++) {
			double t = (double) n / steps, far = t * length, back = 1 - t, loose = WAVER * Math.min(1, 4 * Math.min(t, back));
			double x = curve(bends[0].x, bends[1].x, bends[2].x, bends[3].x, t) + loose * Hash.noise(seed, far, 0, 0, WAVE);
			double y = curve(bends[0].y, bends[1].y, bends[2].y, bends[3].y, t) + 0.6 * loose * Hash.noise(seed, far, 50, 0, WAVE);
			double z = curve(bends[0].z, bends[1].z, bends[2].z, bends[3].z, t) + loose * Hash.noise(seed, far, 100, 0, WAVE);
			double thick = Math.max(LEAST, from + (to - from) * t + 0.35 * Hash.noise(seed, far, 150, 0, 3));
			for (int by = (int) Math.floor(y - thick); by <= y + thick; by++)
				for (int bz = (int) Math.floor(z - thick); bz <= z + thick; bz++)
					for (int bx = (int) Math.floor(x - thick); bx <= x + thick; bx++) {
						double dx = bx + 0.5 - x, dy = by + 0.5 - y, dz = bz + 0.5 - z;
						if (dx * dx + dy * dy + dz * dz <= thick * thick)
							blocks.putIfAbsent(BlockPos.asLong(bx, by, bz), (float) t);
					}
		}
	}

	private static double curve(double a, double b, double c, double d, double t) {
		double s = 1 - t;
		return s * s * s * a + 3 * s * s * t * b + 3 * s * t * t * c + t * t * t * d;
	}

	boolean has(BlockPos pos) {
		return blocks.containsKey(pos.asLong());
	}
}
