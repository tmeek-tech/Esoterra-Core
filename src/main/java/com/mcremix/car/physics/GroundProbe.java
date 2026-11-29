package com.mcremix.car.physics;

import java.util.Arrays;

/**
 * Where the ground holds a wheel up (0.48.0).
 * <p>
 * A real wheel can't roll up a step taller than its radius, and Minecraft's ground is steps a metre tall. So a wheel
 * meets the ground as if each block top it could climb had sides sloping away from it: it is held at the height where a
 * ball its size touches the nearest such slope or top, rolling round the block's edge on the way. At a crawl a slope is
 * 45 degrees ({@link #SLOPE}), so a one-block step takes grip and a push to climb; a wheel coming at a step faster meets
 * a longer, gentler slope, down to {@link #GENTLEST} (momentum, big tyres and springs carrying it over, where at 45
 * degrees it would stop dead). Going down, a wheel rolls off each edge at 45 degrees.
 * <p>
 * A staircase of steps a block or two long is one slope, edge to edge, as big tyres bridge it: each step's slope runs
 * down to the edge of the step below, so a hill made of blocks drives as the hill it is.
 * <p>
 * A block top more than {@link #STEP} above the wheel's bottom is a wall to it: the car's body meets that instead.
 * Boxes above the band the wheel could climb are left alone (an overhang the body may meet).
 */
public final class GroundProbe {
	/** How far above a wheel's bottom a block top can be and still be climbed. */
	public static final double STEP = 1.05;
	/** A step's slope, rise over run, met at a crawl, and the gentlest it gets coming fast. */
	public static final double SLOPE = 1.0, GENTLEST = 0.35;
	/** The approach speed (m/s) at which a step's slope is half as steep. */
	public static final double EASING_SPEED = 5;
	/** A staircase this steep or steeper is one slope; one gentler than {@link #GENTLEST} keeps its steps. */
	private static final double STAIRS = 0.5;
	/** How far off a slope can start: as far as the gentlest one from the highest step reaches. */
	private static final double REACH = 3.2, NEAR = 1.3;
	/** The columns looked at, around the wheel's own. */
	private static final int GRID = 11, MID = GRID / 2;
	private static final int WALL = Integer.MAX_VALUE, NOTHING = Integer.MIN_VALUE;

	/** The height the wheel's middle is held at, and the ground's normal where it touches. */
	public double height;
	public double nx, ny, nz;
	/** The block whose box held it. */
	public int blockX, blockY, blockZ;
	public boolean hit;

	private CarWorld world;
	private double x, z, vx, vz, radius, limit;
	private int yTop, yBottom, cx0, cz0;
	/** Each column's boxes that could hold the wheel, the block they are in and their top, once looked at. */
	private final boolean[] known = new boolean[GRID * GRID];
	private final Box[][] columnBoxes = new Box[GRID * GRID][];
	private final int[] columnY = new int[GRID * GRID];
	private final double[] columnTop = new double[GRID * GRID];

	/**
	 * Finds the highest place the ground holds a wheel of {@code radius} whose middle is at {@code x, y, z}, moving at
	 * {@code vx, vz} over the ground, looking no further down than {@code depth} below its bottom.
	 */
	public boolean probe(CarWorld world, double x, double y, double z, double radius, double depth, double vx,
		double vz) {
		this.world = world;
		this.x = x;
		this.z = z;
		this.vx = vx;
		this.vz = vz;
		this.radius = radius;
		hit = false;
		height = Double.NEGATIVE_INFINITY;
		double speed = Math.sqrt(vx * vx + vz * vz);
		double bottom = y - radius;
		limit = bottom + STEP;
		yTop = floor(limit);
		yBottom = floor(bottom - depth);
		cx0 = floor(x) - MID;
		cz0 = floor(z) - MID;
		Arrays.fill(known, false);
		double reach = speed > 0.5 ? REACH : NEAR;
		int x0 = floor(x - reach), x1 = floor(x + reach), z0 = floor(z - reach), z1 = floor(z + reach);
		for (int bx = x0; bx <= x1; bx++)
			for (int bz = z0; bz <= z1; bz++) {
				// how far the column is, and whether it is ahead
				double cx = Math.max(bx, Math.min(x, bx + 1)) - x, cz = Math.max(bz, Math.min(z, bz + 1)) - z;
				double d = Math.sqrt(cx * cx + cz * cz);
				if (d > NEAR && (d > REACH || cx * vx + cz * vz <= 0))
					continue;
				int i = column(bx, bz);
				if (i < 0 || columnBoxes[i] == null)
					continue;
				for (Box b : columnBoxes[i])
					if (b.minY() < limit)
						candidate(b, bx, columnY[i], bz);
			}
		return hit;
	}

	/** Looks at a column once: its index in the grid, or -1 off it. */
	private int column(int bx, int bz) {
		int i = bx - cx0, k = bz - cz0;
		if (i < 0 || k < 0 || i >= GRID || k >= GRID)
			return -1;
		int index = i * GRID + k;
		if (!known[index]) {
			known[index] = true;
			int by = scan(bx, bz, index);
			columnY[index] = by;
			double top = Double.NEGATIVE_INFINITY;
			if (by == WALL)
				top = Double.POSITIVE_INFINITY;
			else if (by != NOTHING)
				for (Box b : columnBoxes[index])
					if (b.minY() < limit)
						top = Math.max(top, b.maxY());
			columnTop[index] = top;
		}
		return index;
	}

	/** The block in a column whose boxes could hold the wheel, scanning down the band; or a wall, or nothing. */
	private int scan(int bx, int bz, int index) {
		columnBoxes[index] = null;
		// a fence or wall's box reaches up into the block over it
		for (Box b : world.boxes(bx, yTop - 1, bz))
			if (b.maxY() > limit && b.minY() < limit)
				return WALL;
		for (int by = yTop; by >= yBottom; by--) {
			Box[] boxes = world.boxes(bx, by, bz);
			if (boxes.length == 0)
				continue;
			boolean any = false;
			for (Box b : boxes) {
				if (b.minY() >= limit)
					continue;
				if (b.maxY() > limit)
					return WALL; // nothing under it counts either
				any = true;
			}
			if (any) {
				columnBoxes[index] = boxes;
				return by;
			}
		}
		return NOTHING;
	}

	/** The height a box's top, with its sloping sides, holds the wheel's middle at. */
	private void candidate(Box b, int bx, int by, int bz) {
		double qx = Math.max(b.minX(), Math.min(x, b.maxX()));
		double qz = Math.max(b.minZ(), Math.min(z, b.maxZ()));
		double dx = x - qx, dz = z - qz;
		double d = Math.sqrt(dx * dx + dz * dz);
		double top = b.maxY();
		double h, nx, ny, nz;
		if (d <= 1e-9) {
			h = top + radius;
			nx = 0;
			ny = 1;
			nz = 0;
		} else {
			double ux = dx / d, uz = dz / d;
			// the slope, gentler the faster the wheel comes at it
			double toward = -(ux * vx + uz * vz);
			double slope = toward > 0 ? Math.max(GENTLEST, SLOPE / (1 + toward / EASING_SPEED)) : SLOPE;
			slope = stairs(top, qx, qz, ux, uz, bx, bz, slope);
			double cos = 1 / Math.sqrt(1 + slope * slope), sin = slope * cos;
			if (d < radius * sin) {
				// rolling over the edge
				double up = Math.sqrt(radius * radius - d * d);
				h = top + up;
				nx = dx / radius;
				ny = up / radius;
				nz = dz / radius;
			} else {
				h = top - slope * d + radius / cos;
				nx = sin * ux;
				ny = cos;
				nz = sin * uz;
			}
		}
		if (h > height) {
			height = h;
			this.nx = nx;
			this.ny = ny;
			this.nz = nz;
			blockX = bx;
			blockY = by;
			blockZ = bz;
			hit = true;
		}
	}

	/**
	 * A step's slope where it is one of a staircase: steep enough to reach the step below by that step's own edge, so
	 * the steps' slopes meet in one. Walks the columns from the box's edge out along the slope, toward the wheel.
	 */
	private double stairs(double top, double qx, double qz, double ux, double uz, int bx, int bz, double slope) {
		double px = qx + ux * 1e-7, pz = qz + uz * 1e-7;
		int cx = floor(px), cz = floor(pz);
		int stepX = ux > 0 ? 1 : -1, stepZ = uz > 0 ? 1 : -1;
		double ax = Math.abs(ux), az = Math.abs(uz);
		double nextX = ax > 1e-9 ? (ux > 0 ? cx + 1 - px : px - cx) / ax : Double.POSITIVE_INFINITY;
		double nextZ = az > 1e-9 ? (uz > 0 ? cz + 1 - pz : pz - cz) / az : Double.POSITIVE_INFINITY;
		double deltaX = ax > 1e-9 ? 1 / ax : Double.POSITIVE_INFINITY, deltaZ = az > 1e-9 ? 1 / az : Double.POSITIVE_INFINITY;
		double t = 0, walk = 1.5, front = Double.NaN;
		while (t <= walk) {
			if (cx != bx || cz != bz) {
				int i = column(cx, cz);
				if (i < 0)
					return slope;
				double h = columnTop[i];
				if (Double.isNaN(front)) {
					// what lies in front of the step
					if (!(h < top - 0.01) || h == Double.NEGATIVE_INFINITY)
						return slope;
					front = h;
					walk = Math.min(REACH, (top - front) / GENTLEST);
				} else if (h > front + 0.01)
					return slope; // it rises again: a ditch, not a staircase
				else if (h < front - 0.01) {
					// the step in front ends here, a step down again: a staircase
					double needed = Math.min(SLOPE, (top - front) / Math.max(t, 0.25));
					double share = Math.max(0, Math.min(1, (needed - GENTLEST) / (STAIRS - GENTLEST)));
					return needed + (1 - share) * Math.max(0, slope - needed);
				}
			}
			if (nextX < nextZ) {
				t = nextX;
				nextX += deltaX;
				cx += stepX;
			} else {
				t = nextZ;
				nextZ += deltaZ;
				cz += stepZ;
			}
		}
		return slope;
	}

	private static int floor(double v) {
		int i = (int) v;
		return v < i ? i - 1 : i;
	}
}
