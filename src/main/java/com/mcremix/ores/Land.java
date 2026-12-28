package com.mcremix.ores;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The lie of the land over a chunk and a little way round it (0.163.0): the ground's top block in each column, and from
 * those, how far in from the open air a block lies, so an ore body can be drawn with care where a hillside, a cliff or a
 * cave's mouth cuts it open ({@link Body#at}). Read once a chunk.
 */
final class Land {
	/** How far to its sides a block's way out is looked for. */
	static final int MARGIN = 3;
	/** The cover of a block further in than that. */
	static final int DEEP = Integer.MAX_VALUE;
	/** Ground this much higher at its top than at its foot, within {@link #MARGIN} steps, is a hillside. */
	private static final int HILLSIDE = 4;
	/** How far under the lowest ground nearby ({@link #foot}) a cave is still a cave's mouth, in the light of day. */
	static final int MOUTH = 16;
	/** The ground further round a chunk, for its caves' mouths, is looked at every this many blocks. */
	private static final int GRID = 8;

	private static final int WIDE = 16 + 2 * MARGIN, GRID_WIDE = 16 / GRID + 3;
	/** The columns round one within {@link #MARGIN} steps, nearest first: how many steps, x and z. */
	private static final int[][] ROUND = round();

	/** What a land is read from. */
	interface Ground {
		/** The height of the ground's top block in a column. */
		int top(int x, int z);

		/** Whether a block hides the sides of those beside it. */
		default boolean solid(int x, int y, int z) {
			return y <= top(x, z);
		}
	}

	private final Ground ground;
	private final int x0, z0;
	private int[] tops, grid;
	private int floor;

	/** The land over the chunk whose first column is ({@code x0}, {@code z0}). */
	Land(Ground ground, int x0, int z0) {
		this.ground = ground;
		this.x0 = x0;
		this.z0 = z0;
	}

	static Land of(WorldGenLevel level, int x0, int z0) {
		return new Land(new Placed(level), x0, z0);
	}

	/** The height of the ground's top block in a column of the chunk, or of the {@link #MARGIN} blocks round it. */
	int top(int x, int z) {
		read();
		return tops[x - x0 + MARGIN + (z - z0 + MARGIN) * WIDE];
	}

	/** The height under which nothing in the chunk shows in the open or in a cave's mouth. */
	int floor() {
		read();
		return floor;
	}

	/**
	 * How many blocks lie between a block and the open air, the shortest way out to a side: 0 where one of its sides
	 * shows, {@link #DEEP} where there are {@link #MARGIN} or more, as everywhere under flat ground. The ground's top
	 * block and the walls of a cave's mouth show as well.
	 */
	int cover(int x, int y, int z) {
		if (y >= top(x, z))
			return 0;
		for (int[] at : ROUND)
			if (top(x + at[1], z + at[2]) < y)
				return at[0] - 1;
		return mouth(x, y, z) ? 0 : DEEP;
	}

	/** Whether a block shows in the open, or lies within a few blocks of one that does. */
	boolean open(int x, int y, int z) {
		return y >= floor() && cover(x, y, z) != DEEP;
	}

	/** Whether a column stands on a hillside or a cliff, open at a side, so that its top block is part of the slope. */
	boolean face(int x, int z) {
		int top = top(x, z), low = top, high = top;
		boolean open = false;
		for (int[] at : ROUND) {
			int other = top(x + at[1], z + at[2]);
			low = Math.min(low, other);
			high = Math.max(high, other);
			open |= at[0] == 1 && other < top;
		}
		return open && high - low >= HILLSIDE;
	}

	/** Whether a block is in the wall, the floor or the roof of a cave's mouth. */
	private boolean mouth(int x, int y, int z) {
		return y >= foot(x, z) - MOUTH && !(ground.solid(x + 1, y, z) && ground.solid(x - 1, y, z)
			&& ground.solid(x, y, z + 1) && ground.solid(x, y, z - 1) && ground.solid(x, y + 1, z)
			&& ground.solid(x, y - 1, z));
	}

	/** The lowest ground within about a dozen blocks of a column: at the foot of a hill, the level its caves open at. */
	private int foot(int x, int z) {
		int i = (x - x0) / GRID, k = (z - z0) / GRID, foot = top(x, z);
		for (int di = 0; di < 4; di++)
			for (int dk = 0; dk < 4; dk++)
				foot = Math.min(foot, grid[i + di + (k + dk) * GRID_WIDE]);
		return foot;
	}

	private void read() {
		if (tops != null)
			return;
		int lowest = Integer.MAX_VALUE;
		int[] all = new int[WIDE * WIDE], far = new int[GRID_WIDE * GRID_WIDE];
		for (int k = 0; k < WIDE; k++)
			for (int i = 0; i < WIDE; i++)
				lowest = Math.min(lowest, all[i + k * WIDE] = ground.top(x0 - MARGIN + i, z0 - MARGIN + k));
		for (int k = 0; k < GRID_WIDE; k++)
			for (int i = 0; i < GRID_WIDE; i++)
				lowest = Math.min(lowest, far[i + k * GRID_WIDE] = ground.top(x0 + (i - 1) * GRID, z0 + (k - 1) * GRID));
		tops = all;
		grid = far;
		floor = lowest - MOUTH;
	}

	private static int[][] round() {
		List<int[]> all = new ArrayList<>();
		for (int steps = 1; steps <= MARGIN; steps++)
			for (int dx = -steps; dx <= steps; dx++)
				for (int dz = -steps; dz <= steps; dz++)
					if (Math.abs(dx) + Math.abs(dz) == steps)
						all.add(new int[] { steps, dx, dz });
		return all.toArray(int[][]::new);
	}

	/** The ground of a world being made. */
	private static final class Placed implements Ground {
		private final WorldGenLevel level;
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		Placed(WorldGenLevel level) {
			this.level = level;
		}

		/**
		 * The heightmap is the bare ground's, from before anything grew on it; but for a chunk that was saved half made and
		 * read back it is taken again from what stands there by now, a tree or a slab over the grass. So down through those:
		 * how a world was explored must not change an ore body.
		 */
		@Override
		public int top(int x, int z) {
			int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, bottom = level.getMinBuildHeight();
			while (y > bottom && !ground(level.getBlockState(pos.set(x, y, z))))
				y--;
			return y;
		}

		private boolean ground(BlockState state) {
			return state.isSolidRender(level, pos) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)
				&& !state.is(Blocks.MUSHROOM_STEM) && !state.is(Blocks.BROWN_MUSHROOM_BLOCK)
				&& !state.is(Blocks.RED_MUSHROOM_BLOCK) && !state.is(Blocks.BEE_NEST);
		}

		@Override
		public boolean solid(int x, int y, int z) {
			return level.getBlockState(pos.set(x, y, z)).isSolidRender(level, pos);
		}
	}
}
