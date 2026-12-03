package com.mcremix.ores;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Nether's quartz veins (0.91.0), once in every chunk of every Nether biome at underground_ores, a step before
 * vanilla's Nether ores: its placed feature has no placement, and {@link NetherQuartzVeins} draws the chunk's part of
 * every vein and its fringe of vanilla's quartz ore, from the Nether's floor to its roof (Amplified Nether's too), in
 * that chunk alone, reading the chunks beside it for the veins over its border.
 */
public class NetherQuartzVeinsFeature extends Feature<NoneFeatureConfiguration> {
	public NetherQuartzVeinsFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		ChunkPos own = level instanceof WorldGenRegion region ? region.getCenter() : new ChunkPos(context.origin());
		ChunkGenerator generator = context.chunkGenerator();
		NetherQuartzVeins veins = NetherQuartzVeins.of(level.getSeed(), generator.getMinY(), generator.getGenDepth());
		return veins.draw(level.getChunk(own.x, own.z), level) > 0;
	}
}
