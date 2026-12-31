package com.mcremix.pockets;

import java.util.Arrays;

import com.mcremix.ores.Hash;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The open space of a crystal pocket (0.170.0), a pure function of its kind and its seed: every chunk it lies in works out
 * the same one, and so does whatever asks years later whether a miner has broken into it ({@link PocketFinds}). It is drawn
 * on a grid round the pocket's middle, in one of four shapes ({@link PocketKind.Form}) roughened by noise, and then only
 * what can be reached from the middle is kept, so a pocket is always one room. Every other block of the grid knows how many
 * blocks out from the room it is.
 */
final class Hollow {
	/** How far the grid reaches from the middle, sideways and up and down: the room and the rock round it. */
	static final int REACH = 13, RISE = 11;
	/** How thick the rock round the room is: always rock where it touches the room, ragged beyond that. */
	static final int SHELL = 3;
	private static final int WIDE = 2 * REACH + 1, TALL = 2 * RISE + 1, LAYER = WIDE * WIDE;
	/** Further out than the shell. */
	private static final byte FAR = SHELL + 1;
	/** The fewest open blocks a pocket has: a smaller one is drawn again. */
	private static final int LEAST = 150;

	private static final long WANDER = 0x3A9D1L, ROUGH = 0x3A9D2L, FLOOR = 0x3A9D3L, ROOF = 0x3A9D4L;

	final PocketKind kind;
	final long seed;
	/** The way its long axis runs, seen from above, in radians from east to south. */
	final double strike;
	private final double cos, sin;
	/** Each block's way out from the room: 0 in it, 1 to {@link #SHELL} in the rock round it, {@link #FAR} beyond. */
	private final byte[] out = new byte[LAYER * TALL];
	/** The room's blocks, by their index, lowest first. */
	final int[] open;

	Hollow(PocketKind kind, long seed, double strike) {
		this.kind = kind;
		this.seed = seed;
		this.strike = strike;
		cos = Math.cos(strike);
		sin = Math.sin(strike);
		int[] room;
		long roll = seed;
		do {
			Hash.Dice dice = new Hash.Dice(roll);
			// along its strike, up and down, and across
			double[] size = switch (kind.form) {
				case CLEFT -> new double[] { dice.range(5.6, 7.6), dice.range(4.6, 6.4), dice.range(1.7, 2.4) };
				case CHAMBER -> new double[] { dice.range(3.6, 4.4), dice.range(5.6, 7.0), dice.range(2.9, 3.6) };
				case LOW -> new double[] { dice.range(6.4, 8.2), dice.range(2.1, 2.7), dice.range(4.6, 6.0) };
				case PIPE -> new double[] { dice.range(2.9, 3.5), dice.range(5.2, 6.6), 0 };
			};
			room = dig(roll, size, dice.range(0, 2 * Math.PI), dice.range(0, 2 * Math.PI));
			roll = Hash.mix(roll);
		} while (room.length < LEAST);
		open = room;
		wrap();
	}

	private int[] dig(long seed, double[] size, double turn1, double turn2) {
		boolean[] shaped = new boolean[out.length];
		int start = -1;
		double nearest = Double.MAX_VALUE;
		for (int y = -(RISE - SHELL); y <= RISE - SHELL; y++)
			for (int z = -(REACH - SHELL); z <= REACH - SHELL; z++)
				for (int x = -(REACH - SHELL); x <= REACH - SHELL; x++)
					if (shaped(seed, size, turn1, turn2, x, y, z)) {
						int at = index(x, y, z);
						shaped[at] = true;
						double far = x * x + y * y + z * z;
						if (far < nearest) {
							nearest = far;
							start = at;
						}
					}
		if (start < 0)
			return new int[0];
		// what can be walked, climbed or flown to from the middle
		int[] room = new int[shaped.length];
		int count = 0;
		room[count++] = start;
		shaped[start] = false;
		for (int n = 0; n < count; n++)
			for (int step : STEPS)
				if (shaped[room[n] + step]) {
					shaped[room[n] + step] = false;
					room[count++] = room[n] + step;
				}
		room = Arrays.copyOf(room, count);
		Arrays.sort(room);
		return room;
	}

	/** Counts each block's way out from the room. */
	private void wrap() {
		Arrays.fill(out, FAR);
		int[] ring = open;
		for (int at : ring)
			out[at] = 0;
		for (byte far = 1; far <= SHELL; far++) {
			int[] next = new int[ring.length * STEPS.length];
			int count = 0;
			for (int at : ring)
				for (int step : STEPS)
					if (out[at + step] == FAR) {
						out[at + step] = far;
						next[count++] = at + step;
					}
			ring = Arrays.copyOf(next, count);
		}
	}

	/** Whether a block belongs to the pocket's shape, before what is cut off from its middle is left out. */
	private boolean shaped(long seed, double[] size, double turn1, double turn2, int x, int y, int z) {
		double u = x * cos + z * sin, w = z * cos - x * sin;
		return switch (kind.form) {
			case CLEFT -> cleft(seed, size, u, y, w);
			case CHAMBER -> chamber(seed, size, u, y, w);
			case LOW -> low(seed, size, turn1, turn2, u, y, w);
			case PIPE -> pipe(seed, size, turn1, turn2, u, y, w);
		};
	}

	/** A crack that wanders, drawn in toward its ends and its top, with an uneven floor. */
	private static boolean cleft(long seed, double[] size, double u, double v, double w) {
		double end = Math.abs(u) / size[0], top = Math.max(0, v) / size[1];
		if (end >= 1 || top >= 1 || v < -size[1] + 0.9 * Hash.noise(seed ^ FLOOR, u, w, 3))
			return false;
		double middle = 1.2 * Hash.noise(seed ^ WANDER, u, v * 0.7, 6);
		double half = size[2] * (1 - Math.pow(end, 2.4)) * (1 - 0.85 * Math.pow(top, 2.2))
			+ 0.5 * Hash.noise(seed ^ ROUGH, u, v, w, 2.3);
		return Math.abs(w - middle) < half;
	}

	/** A tall room, widest near its foot. */
	private static boolean chamber(long seed, double[] size, double u, double v, double w) {
		double up = (v + size[1]) / (2 * size[1]);
		if (up > 1 || v < -size[1] + 0.9 * Hash.noise(seed ^ FLOOR, u, w, 3))
			return false;
		double wide = up < 0.2 ? 0.86 + 0.7 * up : 1 - 0.7 * Math.pow((up - 0.2) / 0.8, 1.6);
		wide *= 1 + 0.3 * Hash.noise(seed ^ ROUGH, u, v * 0.8, w, 3.2);
		u -= 1.1 * Hash.noise(seed ^ WANDER, v, 0, 7);
		w -= 1.1 * Hash.noise(seed ^ WANDER, v, 40, 7);
		return Math.pow(u / size[0], 2) + Math.pow(w / size[2], 2) < wide * wide;
	}

	/** A wide low room, its outline in lobes, its floor in steps and its roof coming down to them round the rim. */
	private static boolean low(long seed, double[] size, double turn1, double turn2, double u, double v, double w) {
		double round = Math.hypot(u / size[0], w / size[2]), angle = Math.atan2(w / size[2], u / size[0]);
		double rim = round / (1 + 0.15 * Math.sin(2 * angle + turn1) + 0.13 * Math.sin(3 * angle + turn2));
		if (rim >= 1)
			return false;
		double floor = -size[1] + 1.1 * Hash.noise(seed ^ FLOOR, u, w, 4) + 0.7 * size[1] * Math.pow(rim, 5);
		double roof = size[1] * (1 - Math.pow(rim, 3)) + 1.1 * Hash.noise(seed ^ ROOF, u, w, 2.6);
		return v >= floor && v <= roof;
	}

	/** An upright pipe that winds as it rises, with a ledge every third block, each a third of the way on round it. */
	private static boolean pipe(long seed, double[] size, double turn1, double turn2, double u, double v, double w) {
		if (v > size[1] || v < -size[1] + 0.9 * Hash.noise(seed ^ FLOOR, u, w, 3))
			return false;
		u -= 0.9 * Math.cos(0.3 * v + turn1);
		w -= 0.9 * Math.sin(0.3 * v + turn1);
		double round = Math.hypot(u, w);
		double wide = size[0] * (1 - 0.5 * Math.pow(Math.max(0, v / size[1]), 3)) * (1 + 0.22 * Hash.noise(seed ^ ROUGH, u, v, w, 2.6));
		if (round >= wide)
			return false;
		int storey = Math.floorDiv((int) v, 3);
		if (Math.floorMod((int) v, 3) != 0 || v < -size[1] + 1.5 || round < 0.45 * wide)
			return true;
		double at = Math.atan2(w, u) - turn2 - storey * 2.1;
		return at - 2 * Math.PI * Math.floor(at / (2 * Math.PI)) > 2.1;
	}

	/** How many blocks out from the room a block is: 0 in it, more than {@link #SHELL} past the rock round it. */
	int out(int x, int y, int z) {
		return Math.abs(x) > REACH || Math.abs(y) > RISE || Math.abs(z) > REACH ? FAR : out[index(x, y, z)];
	}

	int out(int at) {
		return out[at];
	}

	boolean open(int x, int y, int z) {
		return out(x, y, z) == 0;
	}

	private static int index(int x, int y, int z) {
		return (y + RISE) * LAYER + (z + REACH) * WIDE + x + REACH;
	}

	static int x(int at) {
		return at % WIDE - REACH;
	}

	static int y(int at) {
		return at / LAYER - RISE;
	}

	static int z(int at) {
		return at % LAYER / WIDE - REACH;
	}

	/** How many blocks the grid has. */
	static int blocks() {
		return LAYER * TALL;
	}

	/** From a block's index to its neighbour's on a side. */
	static int step(Direction side) {
		return side.getStepY() * LAYER + side.getStepZ() * WIDE + side.getStepX();
	}

	private static final int[] STEPS = Arrays.stream(Direction.values()).mapToInt(Hollow::step).toArray();

	/** How many open blocks lie in a row from an open one toward a side, it included. */
	int room(int at, Direction side) {
		int step = step(side), n = 0;
		while (out[at] == 0) {
			n++;
			at += step;
		}
		return n;
	}

	/** Whether somebody can stand in an open block: rock under it, and the next one up open too. */
	boolean floor(int at) {
		return out[at] == 0 && out[at + step(Direction.DOWN)] != 0 && out[at + step(Direction.UP)] == 0;
	}

	/**
	 * Where a thread of the vein comes in: the block of rock beside a spot on the floor somebody can stand on, as far as can
	 * be toward ({@code dx}, {@code dz}) and as low as can be, so that whoever follows the thread breaks through at eye
	 * level. Never null: every room has a floor.
	 */
	Entry entry(double dx, double dz) {
		double length = Math.max(1e-6, Math.hypot(dx, dz)), best = Double.NEGATIVE_INFINITY;
		Entry entry = null;
		for (int at : open) {
			if (!floor(at))
				continue;
			for (Direction side : Direction.Plane.HORIZONTAL) {
				int wall = at + step(side);
				if (out[wall] != 1)
					continue;
				double toward = (x(wall) * dx + z(wall) * dz) / length + 1.5 * (side.getStepX() * dx + side.getStepZ() * dz) / length;
				double score = toward - 0.7 * (y(at) + RISE);
				if (score > best) {
					best = score;
					entry = new Entry(wall, at);
				}
			}
		}
		return entry != null ? entry : new Entry(open[0] + step(Direction.DOWN), open[0]);
	}

	/** The block of rock a thread ends in, and the open one behind it. */
	record Entry(int wall, int inside) {}

	/** A block of the grid as an offset from the pocket's middle. */
	static BlockPos offset(int at) {
		return new BlockPos(x(at), y(at), z(at));
	}
}
