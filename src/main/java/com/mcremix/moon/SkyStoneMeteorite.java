package com.mcremix.moon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.moon.MoonTerrain.Crater;
import com.mcremix.ores.Hash;

/**
 * A sky stone meteorite in the crater it dug (0.165.0; Taran, 2026-12-29: "add Applied Energistics to the modpack ...
 * Meteorites should be on the moon only"): Applied Energistics' own meteorites, which hold its first crystals and the
 * presses its circuits are made with, lying where Esoterra's iron ones do instead of in the Overworld. Only in a game
 * that has that mod ({@link com.mcremix.energistics.Energistics}).
 *
 * <p>A black boulder that struck, split down the middle and fell open: two halves leaning apart, sunk in the floor of one
 * of the big craters, with the hollow it had inside open between them. The hollow's walls and floor are certus quartz,
 * grown with crystals, and in the middle of it stands what the rock was wrapped round, the Mysterious Cube. Pieces of the
 * rock lie about the bowl, and round it dust the blow melted, frozen to dark glass, as round an iron one. Worked out from
 * its crater alone, so that every chunk it reaches draws the same one.
 */
public final class SkyStoneMeteorite {
	/** The craters that hold one: the big ones, and how many of them. */
	private static final double FROM = 20, TO = 48, CHANCE = 0.3;
	/** The furthest from its crater's middle that one lies, and from its own that a piece of it does, in crater radii. */
	private static final double OUT = 0.33, THROWN = 1.15;
	/** How far over the floor the hollow's middle is, and how far its crystals reach along the split and up. */
	private static final double HOLLOW_UP = 1.2, HOLLOW_ALONG = 3.0, HOLLOW_HIGH = 2.6;

	/** What a block of it is. */
	public enum Part {
		/** The rock, cut to half blocks where it stands in the open. */
		ROCK,
		/** Certus quartz, plain and budding, the worst first: the last grows crystals for ever. */
		QUARTZ, DAMAGED, CHIPPED, FLAWED, FLAWLESS,
		/** Its crystals, the smallest first. */
		SMALL_BUD, MEDIUM_BUD, LARGE_BUD, CLUSTER,
		/** What the rock was wrapped round. */
		CUBE,
		/** Nothing: the split, where the ground would have filled it. */
		OPEN;

		/** Whether it is a crystal growing out of the block behind it. */
		public boolean grows() {
			return this == SMALL_BUD || this == MEDIUM_BUD || this == LARGE_BUD || this == CLUSTER;
		}
	}

	/**
	 * A block of it: where, what, and for the rock which of its eight corners are there (a bit each, as in {@link
	 * Meteorite#corners}), for a crystal which way it points (x, y, z).
	 */
	public record Placed(int x, int y, int z, Part part, int corners, int dx, int dy, int dz) {}

	/** Its middle, where the cube stands; y is the first block over the floor there. */
	public final double x, y, z;
	/** How far out from its middle its rock, glass and pieces reach, in blocks. */
	public final double reach;
	private final Crater crater;
	private final double melt;
	private final long glass;
	private final Map<Long, Placed> blocks = new LinkedHashMap<>();

	/** The sky stone meteorite in this crater, or null. */
	@Nullable
	public static SkyStoneMeteorite in(MoonTerrain terrain, Crater crater) {
		return holdsOne(crater) ? new SkyStoneMeteorite(terrain, crater) : null;
	}

	/** Whether this crater holds one: then it holds no iron one. */
	public static boolean holdsOne(Crater crater) {
		return crater.radius() >= FROM && crater.radius() <= TO && new Hash.Dice(crater.id() ^ 0xAE2L).unit() < CHANCE;
	}

	/** How far from its crater's middle anything of one can lie, in blocks: its furthest pieces lie past the rim. */
	static double mostReach(Crater crater) {
		return (OUT + THROWN) * crater.radius() + 4;
	}

	private SkyStoneMeteorite(MoonTerrain terrain, Crater crater) {
		this.crater = crater;
		Hash.Dice dice = new Hash.Dice(crater.id() ^ 0x5CEL);
		double r = crater.radius();
		// beside the peak in a crater that has one, near the middle of any other: on the flat of its floor
		double out = crater.peak() ? dice.range(0.27, OUT) : dice.range(0, 0.08), way = dice.range(-Math.PI, Math.PI);
		int mx = (int) Math.floor(crater.x() + Math.cos(way) * out * r), mz = (int) Math.floor(crater.z() + Math.sin(way) * out * r);
		x = mx + 0.5;
		z = mz + 0.5;
		int floor = (int) Math.floor(terrain.height(x, z)) + 1;
		y = floor;
		melt = dice.range(6.5, 8.5);
		glass = Hash.mix(crater.id() ^ 0x61A55L);
		// the split runs along the grid, or near it: half blocks draw such a face in a few broad steps
		int quarter = dice.range(0, 3);
		double faces = quarter * Math.PI / 2 + dice.range(-0.22, 0.22);
		double gap = dice.range(3.3, 3.9);
		Meteorite.Slab[] halves = { half(dice, faces, gap, floor), half(dice, faces + Math.PI, gap, floor) };
		build(terrain, dice, halves, faces, mx, floor, mz);
		pieces(terrain, dice, mx, mz);
		double far = 0;
		for (Placed block : blocks.values())
			far = Math.max(far, Math.hypot(block.x + 0.5 - x, block.z + 0.5 - z));
		reach = Math.max(far, melt * 3) + 1;
	}

	/**
	 * One half of the rock, on the side of the split that {@code faces} points to: its flat face to the split, leaning
	 * back from it, its top highest there and falling away behind, and its shoulders and corners broken off, all in flat
	 * faces. A third or so of it is in the ground.
	 */
	private Meteorite.Slab half(Hash.Dice dice, double faces, double gap, int floor) {
		double lean = dice.range(0.16, 0.32);
		double cos = Math.cos(faces), sin = Math.sin(faces), up = Math.cos(lean), back = Math.sin(lean);
		// along the split, up the half (leaning back) and through it, away from the split
		double[][] axes = { { -sin, 0, cos }, { cos * back, up, sin * back }, { cos * up, -back, sin * up } };
		double[] half = { dice.range(3.5, 4.4), dice.range(3.2, 4.1), dice.range(1.9, 2.5) };
		double high = half[1] * up * dice.range(0.35, 0.5);
		double off = gap / 2 + half[2] * up, slid = dice.range(-0.7, 0.7);
		int side = dice.unit() < 0.5 ? -1 : 1;
		double[][] cuts = {
			{ 0, 0, -1, 1 }, { dice.range(-0.15, 0.15), dice.range(0.1, 0.3), 1, 1 },
			{ 1, dice.range(0.1, 0.25), dice.range(-0.1, 0.2), 1 }, { -1, dice.range(0.1, 0.25), dice.range(-0.1, 0.2), 1 },
			{ side * dice.range(0.05, 0.25), 1, dice.range(0.15, 0.35), dice.range(0.8, 0.95) },
			{ side * dice.range(0.5, 0.8), 0.8, dice.range(0.0, 0.3), dice.range(0.95, 1.1) },
			{ dice.range(-0.2, 0.2), dice.range(0.5, 0.7), 0.8, dice.range(0.85, 1.0) },
			{ -side * dice.range(0.7, 1.0), dice.range(0.0, 0.3), 0.7, dice.range(1.1, 1.3) }, { 0, -1, 0, 1 } };
		double[][] notches = { { -side, dice.range(0.0, 0.3), dice.range(0.0, 0.3), dice.range(0.45, 0.65),
			side * dice.range(0.0, 0.3), 1, dice.range(0.0, 0.3), dice.range(0.1, 0.4) } };
		return new Meteorite.Slab(x + cos * off - sin * slid, floor + high, z + sin * off + cos * slid, axes, half, cuts, notches);
	}

	private void build(MoonTerrain terrain, Hash.Dice dice, Meteorite.Slab[] halves, double faces, int mx, int floor, int mz) {
		int reach = 11;
		List<Crater> craters = terrain.craters(mx - reach, mz - reach, mx + reach, mz + reach);
		double cos = Math.cos(faces), sin = Math.sin(faces);
		// the way across the split in whole blocks, to the side the first half is on
		int ax = Math.abs(cos) >= Math.abs(sin) ? (int) Math.signum(cos) : 0, az = ax == 0 ? (int) Math.signum(sin) : 0;
		// its rock
		int[][][] rock = new int[2 * reach + 1][][];
		for (int i = -reach; i <= reach; i++) {
			rock[i + reach] = new int[2 * reach + 1][];
			for (int k = -reach; k <= reach; k++) {
				int[] column = rock[i + reach][k + reach] = new int[2 * reach + 1];
				int ground = (int) Math.floor(terrain.height(mx + i + 0.5, mz + k + 0.5, craters));
				for (int j = -reach; j <= reach; j++) {
					int corners = 0;
					for (Meteorite.Slab half : halves)
						corners |= half.corners(mx + i, floor + j, mz + k);
					// in the ground a block is all rock or none, so that there are no gaps down there
					if (floor + j <= ground)
						corners = Integer.bitCount(corners) >= 3 ? 0xFF : 0;
					column[j + reach] = corners;
				}
			}
		}
		long seed = Hash.mix(crater.id() ^ 0xC27A1L);
		// the hollow: its walls, the blocks of either half that face the split, and its floor
		Map<Long, int[]> walls = new LinkedHashMap<>();
		for (int i = -reach; i <= reach; i++)
			for (int k = -reach; k <= reach; k++)
				for (int j = 0; j <= 5; j++) {
					double along = -i * sin + k * cos, across = i * cos + k * sin;
					double a = along / HOLLOW_ALONG, b = (j + 0.5 - HOLLOW_UP) / HOLLOW_HIGH;
					// thinning out at its edge
					if (a * a + b * b >= 1 - 0.75 * Hash.unit(Hash.mix(seed ^ 0xED6EL, mx + i, floor + j, mz + k)) || Math.abs(across) > 4)
						continue;
					int to = across > 0 ? -1 : 1; // back to the split
					int corners = rock[i + reach][k + reach][j + reach];
					int before = rock[i + to * ax + reach][k + to * az + reach][j + reach];
					if (Integer.bitCount(corners) >= 4 && Integer.bitCount(before) < 4)
						walls.put(key(mx + i, floor + j, mz + k), new int[] { mx + i, floor + j, mz + k, to * ax, 0, to * az });
				}
		for (int[] at : walls.values()) { // whole blocks, with nothing left in front of them
			rock[at[0] - mx + reach][at[2] - mz + reach][at[1] - floor + reach] = 0;
			rock[at[0] - mx + at[3] + reach][at[2] - mz + at[5] + reach][at[1] - floor + reach] = 0;
		}
		for (int i = -2; i <= 2; i++)
			for (int k = -2; k <= 2; k++) {
				double along = -i * sin + k * cos, across = i * cos + k * sin;
				if (Math.abs(along) < 2.2 && Math.abs(across) < 1.5 && Integer.bitCount(rock[i + reach][k + reach][reach]) < 4)
					walls.put(key(mx + i, floor - 1, mz + k), new int[] { mx + i, floor - 1, mz + k, 0, 1, 0 });
			}
		for (int i = -reach; i <= reach; i++)
			for (int k = -reach; k <= reach; k++)
				for (int j = -reach; j <= reach; j++)
					if (rock[i + reach][k + reach][j + reach] != 0)
						put(mx + i, floor + j, mz + k, Part.ROCK, rock[i + reach][k + reach][j + reach]);
		// the split, where the ground would stand in it
		for (int i = -reach; i <= reach; i++)
			for (int k = -reach; k <= reach; k++) {
				double along = -i * sin + k * cos, across = i * cos + k * sin;
				if (Math.abs(across) > 3 || Math.abs(along) > 4.2)
					continue;
				for (int j = 0; j <= 4; j++)
					if (rock[i + reach][k + reach][j + reach] == 0)
						put(mx + i, floor + j, mz + k, Part.OPEN, 0);
			}
		line(dice, walls, seed);
		put(mx, floor, mz, Part.CUBE, 0);
	}

	/** Certus quartz for these blocks, some of it budding, and crystals growing out of it into the split. */
	private void line(Hash.Dice dice, Map<Long, int[]> walls, long seed) {
		List<int[]> all = new ArrayList<>(walls.values());
		int best = all.isEmpty() ? -1 : dice.range(0, all.size() - 1); // at least one of them never wears out
		for (int i = 0; i < all.size(); i++) {
			int[] at = all.get(i);
			double kind = Hash.unit(Hash.mix(seed, at[0], at[1], at[2]));
			Part part = i == best || kind > 0.98 ? Part.FLAWLESS : kind > 0.9 ? Part.FLAWED : kind > 0.77 ? Part.CHIPPED
				: kind > 0.58 ? Part.DAMAGED : Part.QUARTZ;
			put(at[0], at[1], at[2], part, 0);
		}
		for (int[] at : all) {
			int bx = at[0] + at[3], by = at[1] + at[4], bz = at[2] + at[5];
			Placed there = blocks.get(key(bx, by, bz));
			double grown = Hash.unit(Hash.mix(seed ^ 0x6E0L, at[0], at[1], at[2]));
			if (there != null && there.part != Part.OPEN || grown > 0.62)
				continue;
			Part part = grown > 0.5 ? Part.SMALL_BUD : grown > 0.38 ? Part.MEDIUM_BUD : grown > 0.24 ? Part.LARGE_BUD : Part.CLUSTER;
			blocks.put(key(bx, by, bz), new Placed(bx, by, bz, part, 0, at[3], at[4], at[5]));
		}
	}

	/** Pieces of the rock thrown out over the bowl, each sunk in the dust, a few with a crystal still on them. */
	private void pieces(MoonTerrain terrain, Hash.Dice dice, int mx, int mz) {
		int count = dice.range(6, 10);
		for (int i = 0; i < count; i++) {
			double way = dice.range(-Math.PI, Math.PI), out = 7.5 + (crater.radius() * THROWN - 7.5) * Math.pow(dice.unit(), 1.4);
			int px = (int) Math.floor(mx + 0.5 + Math.cos(way) * out), pz = (int) Math.floor(mz + 0.5 + Math.sin(way) * out);
			int ground = (int) Math.floor(terrain.height(px + 0.5, pz + 0.5));
			int shape = dice.range(0, 3), turn = dice.range(0, 3);
			boolean crystal = dice.unit() < 0.35;
			put(px, ground, pz, Part.ROCK, 0xFF);
			// a low step, a slope or a whole block, the slope's high side any way round
			int high = new int[] { 0b0011, 0b1010, 0b1100, 0b0101 }[turn];
			put(px, ground + 1, pz, Part.ROCK, shape == 0 ? 0x0F : shape == 1 ? 0x0F | high << 4 : 0xFF);
			if (shape == 3) { // a bigger one, two blocks across
				int qx = px + (turn == 1 ? 1 : turn == 3 ? -1 : 0), qz = pz + (turn == 2 ? 1 : turn == 0 ? -1 : 0);
				int beside = (int) Math.floor(terrain.height(qx + 0.5, qz + 0.5));
				put(qx, beside, qz, Part.ROCK, 0xFF);
				put(qx, beside + 1, qz, Part.ROCK, 0x0F);
			}
			if (crystal && shape >= 2)
				blocks.put(key(px, ground + 2, pz), new Placed(px, ground + 2, pz, dice.unit() < 0.5 ? Part.SMALL_BUD
					: Part.MEDIUM_BUD, 0, 0, 1, 0));
		}
	}

	private void put(int bx, int by, int bz, Part part, int corners) {
		blocks.put(key(bx, by, bz), new Placed(bx, by, bz, part, corners, 0, 0, 0));
	}

	private static long key(int bx, int by, int bz) {
		return (long) (bx & 0x3FFFFFF) << 38 | (long) (bz & 0x3FFFFFF) << 12 | by & 0xFFF;
	}

	/** Every block of it but the glass. */
	public Iterable<Placed> blocks() {
		return blocks.values();
	}

	/** How deep the blow melted the ground here, in blocks. */
	public int melted(int bx, int bz) {
		return Meteorite.melted(crater, x, z, melt, glass, bx, bz);
	}
}
