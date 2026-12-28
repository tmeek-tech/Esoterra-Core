package com.mcremix.ores;

import com.mcremix.registry.ModTags;
import com.mcremix.registry.ModUv;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Autunite (0.158.0): water seeping past a uranium vein carries some of it off and leaves it on the rock as yellow-green
 * scales, so the walls of a cave that passes near one wear a thin crust of it, in patches. Easy to miss by torchlight, it
 * is the brightest thing in a cave under a UV Lamp, and it says there is pitchblende within a few blocks. (Taran's card,
 * 2026-12-28, open: a crust rather than an ore.) Since 0.161.0 it grows in Esoterra: Depths' hollows of pitchblende too,
 * which are no vein of this mod's: on {@code #esoterra_core:autunite_grows_on} and the rock beside it.
 */
final class AutuniteCrusts {
	/** How far from a vein it grows, in blocks. */
	static final int REACH = 6;
	/** The veins it grows round. */
	private static final Formation[] VEINS = { Formation.URANINITE, Formation.URANINITE_DEEP };
	private static final long PATCH = 0xA07E1L, SCALE = 0xA07E2L;
	/** How much of a wall near a vein is left bare, and of a hollow's, which other minerals want too: a noise's height. */
	private static final double BARE = 0.03, HOLLOW_BARE = 0.24;

	private AutuniteCrusts() {}

	static void draw(WorldGenLevel level, ChunkAccess chunk, long seed, int x0, int z0) {
		for (Formation vein : VEINS)
			OreBodies.bodies(vein, level, seed, x0, z0, REACH, body -> draw(level, chunk, seed, body, x0, z0));
		if (ElementCaves.there())
			hollows(level, chunk, seed, x0, z0);
	}

	/** In the sections that hold a hollow's rock: wherever the cave is open beside some of it. */
	private static void hollows(WorldGenLevel level, ChunkAccess chunk, long seed, int x0, int z0) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), rock = new BlockPos.MutableBlockPos();
		LevelChunkSection[] sections = chunk.getSections();
		for (int index = 0; index < sections.length; index++) {
			if (sections[index].hasOnlyAir() || !sections[index].maybeHas(AutuniteCrusts::feeds))
				continue;
			int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
			for (int y = y0; y < y0 + 16; y++)
				for (int z = z0; z < z0 + 16; z++)
					for (int x = x0; x < x0 + 16; x++) {
						if (!chunk.getBlockState(pos.set(x, y, z)).isAir() || !grows(seed, x, y, z, HOLLOW_BARE))
							continue;
						for (Direction side : Direction.values())
							if (feeds(level.getBlockState(rock.setWithOffset(pos, side)))) {
								crust(level, seed, pos, rock);
								break;
							}
					}
		}
	}

	private static boolean feeds(BlockState state) {
		return state.is(ModTags.Blocks.AUTUNITE_GROWS_ON);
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
					if (chunk.getBlockState(pos.set(x, y, z)).isAir() && grows(seed, x, y, z, BARE)
						&& vein.near(x, y, z, REACH))
						crust(level, seed, pos, rock);
				}
		}
	}

	/** Lays the crust in an empty block, over most of the sides that have rock. */
	private static void crust(WorldGenLevel level, long seed, BlockPos pos, BlockPos.MutableBlockPos rock) {
		BlockState crust = null;
		for (Direction side : Direction.values())
			if (Hash.unit(Hash.mix(seed ^ SCALE, pos.getX(), pos.getY(), pos.getZ(), side.ordinal())) < 0.7
				&& takes(level.getBlockState(rock.setWithOffset(pos, side)))) {
				BlockState more = ModUv.AUTUNITE_CRUST.get().on(level, pos, crust == null ? level.getBlockState(pos) : crust, side);
				crust = more != null ? more : crust;
			}
		if (crust != null)
			level.setBlock(pos, crust, Block.UPDATE_CLIENTS);
	}

	/** Whether it grows about here at all: in patches a few blocks across, over nearly half the walls near a vein. */
	static boolean grows(long seed, int x, int y, int z, double bare) {
		return Hash.noise(seed ^ PATCH, x, y, z, 4) > bare;
	}

	/** Whether it grows on a block: on rock, and on the pitchblende itself. */
	static boolean takes(BlockState rock) {
		Host host = Rocks.host(rock);
		return host != null ? !host.soft : Rocks.isOre(Mineral.URANINITE, rock) || feeds(rock);
	}
}
