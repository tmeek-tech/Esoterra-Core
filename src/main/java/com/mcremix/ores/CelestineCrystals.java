package com.mcremix.ores;

import com.mcremix.registry.ModOres;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The pale blue crystals on the walls of a celestine geode (0.169.0; {@link Formation#CELESTINE}): on most of the ore that
 * lines its hollow, and on a little of the bare limestone between, wherever a wall faces it, floor and roof alike. They
 * are set last, on the walls as they are by then, so none hangs where a cave has cut the wall away. A crystal on a wall in
 * the next chunk is left out, as nothing says yet whether that wall will stand.
 */
final class CelestineCrystals {
	private static final long GROWN = 0xCE1E57L, SIDE = 0xCE1E58L;
	/** How much of the ore a hollow faces has a crystal on it, and how much of its bare rock. */
	private static final double ON_ORE = 0.6, ON_ROCK = 0.12;

	private CelestineCrystals() {}

	static void draw(WorldGenLevel level, ChunkAccess chunk, long seed, int x0, int z0) {
		OreBodies.bodies(Formation.CELESTINE, level, seed, x0, z0, 0, geode -> draw(level, chunk, seed, geode, x0, z0));
	}

	private static void draw(WorldGenLevel level, ChunkAccess chunk, long seed, Body geode, int x0, int z0) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), wall = new BlockPos.MutableBlockPos();
		int minY = Math.max(geode.minV, level.getMinBuildHeight() + 1);
		int maxY = Math.min(geode.maxV, level.getMaxBuildHeight() - 2);
		for (int x = Math.max(geode.minX, x0); x <= Math.min(geode.maxX, x0 + 15); x++)
			for (int z = Math.max(geode.minZ, z0); z <= Math.min(geode.maxZ, z0 + 15); z++)
				for (int y = minY; y <= maxY; y++) {
					if (geode.at(x, y, z, y, Body.NO_DEPTH) != Body.HOLLOW || !chunk.getBlockState(pos.set(x, y, z)).isAir())
						continue;
					int first = (int) (Hash.unit(Hash.mix(seed ^ SIDE, x, y, z)) * 6);
					for (int n = 0; n < 6; n++) {
						Direction side = Direction.from3DDataValue((first + n) % 6);
						wall.setWithOffset(pos, side);
						if (wall.getX() < x0 || wall.getX() > x0 + 15 || wall.getZ() < z0 || wall.getZ() > z0 + 15)
							continue;
						BlockState on = chunk.getBlockState(wall);
						double much = Rocks.isOre(Mineral.CELESTINE, on) ? ON_ORE : Rocks.host(on) == Host.LIMESTONE ? ON_ROCK : 0;
						if (Hash.unit(Hash.mix(seed ^ GROWN, x, y, z, side.ordinal())) >= much)
							continue;
						level.setBlock(pos, ModOres.CELESTINE_CLUSTER.getDefaultState()
							.setValue(AmethystClusterBlock.FACING, side.getOpposite()), Block.UPDATE_CLIENTS);
						break;
					}
				}
	}
}
