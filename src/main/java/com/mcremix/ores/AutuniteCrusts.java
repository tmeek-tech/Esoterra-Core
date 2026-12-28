package com.mcremix.ores;

import com.mcremix.registry.ModUv;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Autunite (0.158.0): water seeping past a uranium vein carries some of it off and leaves it on the rock as yellow-green
 * scales, so the walls of a cave that passes near one wear a thin crust of it, in patches. Easy to miss by torchlight, it
 * is the brightest thing in a cave under a UV Lamp, and it says there is pitchblende within a few blocks. (Taran's card,
 * 2026-12-28, open: a crust rather than an ore.)
 */
final class AutuniteCrusts {
	/** How far from a vein it grows, in blocks. */
	static final int REACH = 6;
	/** The veins it grows round. */
	private static final Formation[] VEINS = { Formation.URANINITE, Formation.URANINITE_DEEP };
	private static final long PATCH = 0xA07E1L, SCALE = 0xA07E2L;

	private AutuniteCrusts() {}

	static void draw(WorldGenLevel level, ChunkAccess chunk, long seed, int x0, int z0) {
		for (Formation vein : VEINS)
			OreBodies.bodies(vein, level, seed, x0, z0, REACH, body -> draw(level, chunk, seed, body, x0, z0));
	}

	private static void draw(WorldGenLevel level, ChunkAccess chunk, long seed, Body vein, int x0, int z0) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), rock = new BlockPos.MutableBlockPos();
		int minY = Math.max(vein.minV - REACH, level.getMinBuildHeight() + 1);
		int maxY = Math.min(vein.maxV + REACH, level.getMaxBuildHeight() - 2);
		for (int y = minY; y <= maxY; y++) {
			if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir())
				continue;
			for (int z = Math.max(vein.minZ - REACH, z0); z <= Math.min(vein.maxZ + REACH, z0 + 15); z++)
				for (int x = Math.max(vein.minX - REACH, x0); x <= Math.min(vein.maxX + REACH, x0 + 15); x++) {
					if (!chunk.getBlockState(pos.set(x, y, z)).isAir() || !grows(seed, x, y, z)
						|| !vein.near(x, y, z, REACH))
						continue;
					BlockState crust = null;
					for (Direction side : Direction.values())
						if (Hash.unit(Hash.mix(seed ^ SCALE, x, y, z, side.ordinal())) < 0.7
							&& takes(level.getBlockState(rock.setWithOffset(pos, side)))) {
							BlockState more = ModUv.AUTUNITE_CRUST.get()
								.on(level, pos, crust == null ? level.getBlockState(pos) : crust, side);
							crust = more != null ? more : crust;
						}
					if (crust != null)
						level.setBlock(pos, crust, Block.UPDATE_CLIENTS);
				}
		}
	}

	/** Whether it grows about here at all: in patches a few blocks across, over nearly half the walls near a vein. */
	static boolean grows(long seed, int x, int y, int z) {
		return Hash.noise(seed ^ PATCH, x, y, z, 4) > 0.03;
	}

	/** Whether it grows on a block: on rock, and on the pitchblende itself. */
	static boolean takes(BlockState rock) {
		Host host = Rocks.host(rock);
		return host != null ? !host.soft : Rocks.isOre(Mineral.URANINITE, rock);
	}
}
