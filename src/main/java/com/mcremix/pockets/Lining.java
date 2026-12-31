package com.mcremix.pockets;

import com.mcremix.ores.Hash;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.ores.Rocks;
import com.mcremix.registry.ModPockets;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What a crystal pocket is lined with (0.170.0), worked out for the whole of it at once from its {@link Hollow}: crystals
 * in patches over the floor, the walls and the roof, the biggest where there is most room for them, its one showpiece on
 * the floor where it can be seen from all round, a clear way to that from where the thread comes in, and a few crystals
 * fallen to the floor. Behind them is the rock the pocket grew in, veined with its ore.
 */
final class Lining {
	private static final long PICK = 0x11A1L, PATCH = 0x11A2L, SIZE = 0x11A3L, OTHER = 0x11A4L, FALLEN = 0x11A5L, WALL = 0x11A6L,
		VEINED = 0x11A7L, OUTER = 0x11A8L;
	/** How many crystals lie on the floor. */
	private static final int LOOSE = 6;
	/** Fewer places to stand than this are only a nook of the room. */
	private static final int NOOK = 10;

	private final Hollow hollow;
	private final long seed;
	/** What stands in each open block of the grid, null for nothing. */
	private final BlockState[] inside = new BlockState[Hollow.blocks()];
	/** Where the showpiece stands. */
	final int showpiece;

	Lining(Hollow hollow, Hollow.Entry entry) {
		this.hollow = hollow;
		seed = hollow.seed;
		int[] walk = search(entry.inside(), -1, 2);
		showpiece = stand(entry, walk);
		boolean[] clear = way(entry.inside(), walk);
		for (int at = showpiece, up = 0; up < 3; up++, at += Hollow.step(Direction.UP))
			clear[at] = true;
		inside[showpiece] = ModPockets.showpiece(hollow.kind).defaultBlockState()
			.setValue(ShowpieceBlock.FACING, facing(showpiece, entry.inside()));
		crystals(clear);
		fallen();
	}

	/**
	 * Where the showpiece goes: on the floor, where it has most room over it and round it, away from the way in, and where
	 * {@code walk} says somebody can walk to, unless that is no more than a nook.
	 */
	private int stand(Hollow.Entry entry, int[] walk) {
		int best = hollow.open[0], reached = 0;
		for (int at : hollow.open)
			reached += walk[at] != 0 && hollow.floor(at) ? 1 : 0;
		double most = Double.NEGATIVE_INFINITY;
		for (int at : hollow.open) {
			if (!hollow.floor(at) || at == entry.inside() || reached >= NOOK && walk[at] == 0)
				continue;
			double score = 1.6 * Math.min(4, hollow.room(at, Direction.UP));
			for (Direction side : Direction.Plane.HORIZONTAL) {
				score += Math.min(3, hollow.room(at, side) - 1);
				// and level ground round it
				if (hollow.floor(at + Hollow.step(side)))
					score += 0.7;
			}
			score += 0.12 * Math.sqrt(apart(at, entry.inside())) + 0.5 * chance(PICK, at);
			if (score > most) {
				most = score;
				best = at;
			}
		}
		return best;
	}

	/**
	 * The blocks to leave clear so that somebody can walk from the way in to the showpiece: the shortest way through the
	 * room that keeps to its floor with headroom all along, climbing or dropping a block at a time, and the block over each
	 * of its own. Where a ledge leaves none, the way is the shortest one with headroom, and failing that the shortest one
	 * there is.
	 */
	private boolean[] way(int from, int[] walk) {
		boolean[] clear = new boolean[inside.length];
		int[] back = walk;
		for (int care = 1; care >= 0 && back[showpiece] == 0; care--)
			back = search(from, showpiece, care);
		for (int at = showpiece; at != from && back[at] > 0; at = back[at] - 1)
			clear[at] = clear[at + Hollow.step(Direction.UP)] = true;
		clear[from] = clear[from + Hollow.step(Direction.UP)] = true;
		return clear;
	}

	/** The block each block of the room is first reached from, plus one, or 0 for one that is not, as far as {@code to}. */
	private int[] search(int from, int to, int care) {
		int[] back = new int[inside.length], queue = new int[hollow.open.length];
		int count = 0;
		queue[count++] = from;
		for (int n = 0; n < count && queue[n] != to; n++)
			for (Direction side : Direction.values()) {
				int next = queue[n] + Hollow.step(side);
				if (next != from && back[next] == 0 && passes(next, care)) {
					back[next] = queue[n] + 1;
					queue[count++] = next;
				}
			}
		return back;
	}

	private boolean passes(int at, int care) {
		int under = at + Hollow.step(Direction.DOWN);
		return hollow.out(at) == 0 && (care < 1 || hollow.out(at + Hollow.step(Direction.UP)) == 0)
			&& (care < 2 || hollow.out(under) != 0 || hollow.out(under + Hollow.step(Direction.DOWN)) != 0);
	}

	/** The crystals, the big ones first, as nothing else grows in the block one reaches into. */
	private void crystals(boolean[] clear) {
		for (int size = CrystalClusterBlock.MAX_SIZE; size > 0; size--)
			for (int at : hollow.open) {
				if (clear[at] || inside[at] != null)
					continue;
				Direction facing = side(at);
				if (facing == null)
					continue;
				double patch = 0.5 + 0.85 * Hash.noise(seed ^ PATCH, Hollow.x(at), Hollow.y(at), Hollow.z(at), 3.4);
				if (chance(PICK, at) >= share(facing) * 1.5 * patch)
					continue;
				int grown = size(at, facing, patch);
				// a big one that has another before it already grows no further than its own block
				if (grown == CrystalClusterBlock.MAX_SIZE && inside[at + Hollow.step(facing)] != null)
					grown--;
				if (grown != size)
					continue;
				CrystalClusterBlock kind = chance(OTHER, at) < hollow.kind.companyShare ? ModPockets.company(hollow.kind)
					: ModPockets.cluster(hollow.kind);
				inside[at] = kind.defaultBlockState().setValue(CrystalClusterBlock.SIZE, size)
					.setValue(CrystalClusterBlock.FACING, facing);
				if (size == CrystalClusterBlock.MAX_SIZE)
					clear[at + Hollow.step(facing)] = true;
			}
	}

	/** The way crystals in an open block would stand: off its floor before its roof, and off its roof before its walls. */
	private Direction side(int at) {
		if (rock(at, Direction.DOWN))
			return Direction.UP;
		if (rock(at, Direction.UP))
			return Direction.DOWN;
		Direction best = null;
		double least = 2;
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (rock(at, side)) {
				double pick = chance(WALL + 0x10 * side.ordinal(), at);
				if (pick < least) {
					least = pick;
					best = side.getOpposite();
				}
			}
		return best;
	}

	private boolean rock(int at, Direction side) {
		return hollow.out(at + Hollow.step(side)) != 0;
	}

	/** How much of the pocket's floor, walls and roof its crystals cover. */
	private double share(Direction facing) {
		return switch (hollow.kind) {
			// roses lie in the sand they grew in
			case BARITE -> facing == Direction.UP ? 0.6 : facing == Direction.DOWN ? 0.12 : 0.35;
			// Crystal Cave's blades are all over it
			case CELESTINE -> facing == Direction.UP ? 0.62 : facing == Direction.DOWN ? 0.6 : 0.7;
			default -> facing == Direction.UP ? 0.46 : facing == Direction.DOWN ? 0.4 : 0.5;
		};
	}

	/** How big the crystals in a block grow: bigger in the middle of a patch, and never without the room for it. */
	private int size(int at, Direction facing, double patch) {
		int room = hollow.room(at, facing);
		double big = 0.6 * chance(SIZE, at) + 0.4 * patch;
		int size = big > 0.62 ? 3 : big > 0.4 ? 2 : 1;
		// off a wall a big one needs a way past it left
		int most = room < 2 ? 1 : room < (facing.getAxis().isVertical() ? 3 : 4) ? 2 : 3;
		return Math.min(size, most);
	}

	/** A few crystals lying on the floor, whole pieces that came down. */
	private void fallen() {
		int left = LOOSE;
		for (int n = 0; n < hollow.open.length && left > 0; n++) {
			int at = hollow.open[(int) (Hash.unit(Hash.mix(seed, FALLEN, n, 0)) * hollow.open.length)];
			if (inside[at] != null || !hollow.floor(at))
				continue;
			double what = chance(FALLEN, at);
			inside[at] = ModPockets.loose(hollow.kind).defaultBlockState()
				.setValue(LooseCrystalBlock.PIECES, what < 0.5 ? 1 : what < 0.85 ? 2 : 3)
				.setValue(LooseCrystalBlock.FACING, Direction.from2DDataValue((int) (what * 400)));
			left--;
		}
	}

	/** What an open block holds. */
	BlockState inside(int at) {
		return inside[at] != null ? inside[at] : Blocks.CAVE_AIR.defaultBlockState();
	}

	/**
	 * What a block of the rock round the room is, or null for whatever was there before: solid beside the room, so that
	 * neither water nor a cave's draught gets in, and ragged further out.
	 */
	BlockState wall(int at) {
		int out = hollow.out(at);
		if (out > Hollow.SHELL || out > 1 && chance(OUTER, at) >= (out == 2 ? 0.72 : 0.36))
			return null;
		Host rock = hollow.kind.rock;
		double patch = Hash.noise(seed ^ VEINED, Hollow.x(at), Hollow.y(at), Hollow.z(at), 3), ore = chance(VEINED, at);
		if (ore < (out == 1 ? 0.32 + 0.34 * patch : 0.12))
			return Rocks.ore(hollow.kind.mineral, rock);
		if (hollow.kind == PocketKind.CALAVERITE && ore > 0.86)
			return Rocks.ore(Mineral.FLUORITE, rock);
		return rock(rock);
	}

	/** A rock's own block. */
	static BlockState rock(Host rock) {
		return ForgeRegistries.BLOCKS.getValue(rock.block).defaultBlockState();
	}

	/** The way somebody at one block looks toward another, along the side of a block. */
	private static Direction facing(int from, int to) {
		int dx = Hollow.x(to) - Hollow.x(from), dz = Hollow.z(to) - Hollow.z(from);
		if (dx == 0 && dz == 0)
			return Direction.NORTH;
		return Direction.getNearest(dx, 0, dz);
	}

	private static double apart(int one, int other) {
		int dx = Hollow.x(one) - Hollow.x(other), dy = Hollow.y(one) - Hollow.y(other), dz = Hollow.z(one) - Hollow.z(other);
		return dx * dx + dy * dy + dz * dz;
	}

	private double chance(long salt, int at) {
		return Hash.unit(Hash.mix(seed ^ salt, at, 0, 0));
	}
}
