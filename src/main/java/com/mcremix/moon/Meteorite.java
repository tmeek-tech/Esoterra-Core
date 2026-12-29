package com.mcremix.moon;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.moon.MoonTerrain.Crater;
import com.mcremix.ores.Hash;

/**
 * An iron meteorite in the crater it dug (0.160.0, Taran's ask of 2026-12-28: "add iridium and osmium to meteorites in
 * craters on the moon"), worked out from its crater alone, so that every chunk it reaches draws the same one.
 *
 * <p>What strikes the moon mostly goes up as vapour; the slowest, under 12 km/s, can leave pieces of itself in the
 * crater's floor, by its central peak if it has one. Those pieces are torn metal, since there was no air to melt and
 * smooth them on the way down. So: a lump, split into slabs that stand leaning out of the floor, each cut to flat faces
 * with a slanted, notched top; pieces of it flung out over the bowl and the rim; and round it dust the blow melted,
 * frozen to dark glass, which shows from the rim. A crater is ten to twenty times as wide as what dug it, and the lumps
 * are nearer a sixth, or the middling craters' would be a block or less. The smallest bowls hold no lump, only a piece
 * or two.
 */
public final class Meteorite {
	/** The least radius of a crater that holds a lump, and the most: basins melted whatever dug them. */
	private static final double LUMP_FROM = 6, LUMP_TO = 48;
	/** How many craters hold one: small bowls (a piece or two), the middling and the big ones with peaks. */
	private static final double IN_BOWLS = 0.08, IN_SMALL = 0.3, IN_BIG = 0.5;

	/** A piece lying loose on the ground: its column, how many lumps lie there, and which way they are turned. */
	public record Piece(int x, int z, int count, int turns) {}

	/**
	 * A slab of the lump, stuck in the floor at a lean: its middle, its three axes (along it, up it and through it) and
	 * half its size each way, the flat faces it is cut to and the notches broken out of it. A face is a direction and how
	 * far out it lies; a notch two of them, with everything past both broken away. Both are for a slab one across.
	 */
	record Slab(double x, double y, double z, double[][] axes, double[] half, double[][] faces, double[][] notches) {

		boolean holds(double px, double py, double pz) {
			double[] at = new double[3];
			for (int i = 0; i < 3; i++)
				at[i] = ((px - x) * axes[i][0] + (py - y) * axes[i][1] + (pz - z) * axes[i][2]) / half[i];
			for (double[] face : faces)
				if (past(at, face, 0))
					return false;
			for (double[] notch : notches)
				if (past(at, notch, 0) && past(at, notch, 4))
					return false;
			return true;
		}

		private static boolean past(double[] at, double[] face, int from) {
			return at[0] * face[from] + at[1] * face[from + 1] + at[2] * face[from + 2] > face[from + 3];
		}

		/** Which of a block's eight corners are in it, a bit each, as in {@link Meteorite#corners}. */
		int corners(int bx, int by, int bz) {
			int corners = 0;
			for (int i = 0; i < 8; i++)
				if (holds(bx + 0.25 + 0.5 * (i & 1), by + 0.25 + 0.5 * (i >> 2 & 1), bz + 0.25 + 0.5 * (i >> 1 & 1)))
					corners |= 1 << i;
			return corners;
		}

		/** How far it can reach from its middle. */
		double reach() {
			return 1.2 * Math.sqrt(half[0] * half[0] + half[1] * half[1] + half[2] * half[2]);
		}
	}

	/** Its middle; y is the ground there. */
	public final double x, y, z;
	/** How far out from its middle its metal, glass and pieces reach, in blocks. */
	public final double reach;
	private final Crater crater;
	/** The slabs its lump is split into, the biggest first; none in the smallest bowls. */
	private final List<Slab> slabs = new ArrayList<>();
	private final double melt;
	private final long glass;
	private final List<Piece> pieces;

	/** The meteorite in this crater, or null: most of them vaporised as they struck. */
	@Nullable
	public static Meteorite in(MoonTerrain terrain, Crater crater) {
		if (crater.radius() > LUMP_TO)
			return null;
		Hash.Dice dice = new Hash.Dice(crater.id() ^ 0x1207L);
		double chance = crater.radius() < LUMP_FROM ? IN_BOWLS : crater.complex() ? IN_BIG : IN_SMALL;
		return dice.unit() < chance ? new Meteorite(terrain, crater, dice) : null;
	}

	private Meteorite(MoonTerrain terrain, Crater crater, Hash.Dice dice) {
		this.crater = crater;
		double r = crater.radius();
		// at the foot of the peak in a big crater, near the middle of any other
		double out = crater.peak() ? dice.range(0.2, 0.3) : dice.range(0, 0.12), way = dice.range(-Math.PI, Math.PI);
		x = crater.x() + Math.cos(way) * out * r;
		z = crater.z() + Math.sin(way) * out * r;
		y = Math.floor(terrain.height(x, z)) + 1;
		double across = r < LUMP_FROM ? 0 : Math.max(2.4, Math.min(crater.complex() ? 5.8 : 3.8, 2 * r / dice.range(6.0, 8.0)));
		if (across > 0) {
			int quarter = dice.range(0, 3);
			slabs.add(slab(terrain, dice, x, z, quarter, across / 2, 0.75));
			// the rest of it, split off to either side, the next one crosswise
			int more = crater.complex() ? dice.range(2, 3) : dice.unit() < 0.7 ? 1 : 0;
			for (int i = 0; i < more; i++) {
				double off = (quarter + 1 + 2 * i) * Math.PI / 2 + dice.range(-0.6, 0.6), far = across / 2 * dice.range(0.9, 1.25);
				slabs.add(slab(terrain, dice, x + Math.cos(off) * far, z + Math.sin(off) * far, quarter + 1 + i,
					across / 2 * dice.range(0.45, 0.7), 0.6));
			}
		}
		melt = slabs.isEmpty() ? 0 : across / 2 + (crater.complex() ? dice.range(2.6, 3.8) : 0.2 * r);
		glass = Hash.mix(crater.id() ^ 0x61A55L);
		pieces = pieces(dice, across);
		reach = Math.max(melt * 1.5, 1.45 * r) + 2;
	}

	/**
	 * A slab {@code size} across from its middle to its side and {@code thick} of that through, facing this quarter of the
	 * compass or near it, with a third or so of it in the ground. Its sides close in towards the top, which slants, and a
	 * corner has come off one side and a step off the other. Every face keeps within some twenty degrees of level or
	 * plumb and of the blocks' own grid: half blocks draw such a face in a few broad steps, and one at forty-five as a
	 * staircase.
	 */
	private static Slab slab(MoonTerrain terrain, Hash.Dice dice, double sx, double sz, int quarter, double size, double thick) {
		double faces = quarter * Math.PI / 2 + dice.range(-0.3, 0.3), lean = dice.range(0.1, 0.32);
		double cos = Math.cos(faces), sin = Math.sin(faces), up = Math.cos(lean), back = Math.sin(lean);
		double[][] axes = { { -sin, 0, cos }, { -cos * back, up, -sin * back }, { cos * up, back, sin * up } };
		double[] half = { size * dice.range(0.95, 1.2), size * dice.range(1.15, 1.5),
			Math.max(0.55, size * thick * dice.range(0.8, 1.1)) };
		double high = half[1] * up * dice.range(0.3, 0.45); // its middle this far over the ground
		int side = dice.unit() < 0.5 ? -1 : 1;
		double[][] cuts = {
			{ dice.range(-0.1, 0.1), dice.range(0.0, 0.2), 1, 1 }, { dice.range(-0.1, 0.1), dice.range(0.0, 0.2), -1, 1 },
			{ 1, dice.range(0.0, 0.2), dice.range(-0.15, 0.15), 1 }, { -1, dice.range(0.0, 0.2), dice.range(-0.15, 0.15), 1 },
			{ -side * dice.range(0.1, 0.35), 1, dice.range(-0.25, 0.25), dice.range(0.85, 1.0) },
			{ side, dice.range(0.2, 0.4), dice.range(-0.2, 0.2), dice.range(0.5, 0.75) }, { 0, -1, 0, 1 } };
		double[][] notches = { { -side, dice.range(0.0, 0.3), dice.range(-0.2, 0.2), dice.range(0.2, 0.5), side * dice.range(0.0, 0.3), 1,
			dice.range(-0.3, 0.3), dice.range(0.05, 0.45) } };
		return new Slab(sx, Math.floor(terrain.height(sx, sz)) + 1 + high, sz, axes, half, cuts, notches);
	}

	/** Whether it left a lump: not in the smallest bowls. */
	public boolean hasLump() {
		return !slabs.isEmpty();
	}

	/** How far out and up from its middle the lump's metal can reach, in whole blocks. */
	public int lumpReach() {
		double far = 0;
		for (Slab slab : slabs)
			far = Math.max(far, Math.max(Math.hypot(slab.x - x, slab.z - z), Math.abs(slab.y - y)) + slab.reach());
		return (int) Math.ceil(far) + 1;
	}

	/** Which of a block's eight corners are its metal, a bit each: 1 for the east half, 2 the south, 4 the upper. */
	public int corners(int bx, int by, int bz) {
		int corners = 0;
		for (Slab slab : slabs)
			corners |= slab.corners(bx, by, bz);
		return corners;
	}

	/** How deep the blow melted the ground here, in blocks: a ragged pool round the lump, and splashes out to the rim. */
	public int melted(int bx, int bz) {
		return slabs.isEmpty() ? 0 : melted(crater, x, z, melt, glass, bx, bz);
	}

	/** The same for anything that struck at (x, z) in this crater and melted the ground {@code melt} blocks round it. */
	static int melted(Crater crater, double x, double z, double melt, long glass, int bx, int bz) {
		double dx = bx + 0.5 - x, dz = bz + 0.5 - z;
		double d = Math.sqrt(dx * dx + dz * dz);
		double edge = melt * (1 + 0.45 * Hash.noise(glass, bx, bz, 2.6));
		if (d < edge)
			return d < edge * 0.55 ? 2 : 1;
		double rim = Math.hypot(bx + 0.5 - crater.x(), bz + 0.5 - crater.z()) / crater.radius();
		return rim < 1.05 && d < melt * 3 && Hash.noise(glass ^ 0x59L, bx, bz, 2.1) > 0.62 ? 1 : 0;
	}

	/** The pieces lying loose round it, thickest near it and thinning out past the rim. */
	public List<Piece> pieces() {
		return pieces;
	}

	private List<Piece> pieces(Hash.Dice dice, double across) {
		List<Piece> found = new ArrayList<>();
		double r = crater.radius();
		int count = across > 0 ? (int) Math.round(dice.range(3.0, 5.0) + r / 4) : dice.range(1, 2);
		double from = across > 0 ? 0.6 * across + 0.6 : 0;
		for (int i = 0; i < count; i++) {
			double way = dice.range(-Math.PI, Math.PI);
			double out = from + (1.4 * r - from) * Math.pow(dice.unit(), 1.5);
			double px = x + Math.cos(way) * out, pz = z + Math.sin(way) * out;
			double many = dice.unit();
			found.add(new Piece((int) Math.floor(px), (int) Math.floor(pz), many < 0.6 ? 1 : many < 0.9 ? 2 : 3,
				dice.range(0, 3)));
		}
		return found;
	}
}
