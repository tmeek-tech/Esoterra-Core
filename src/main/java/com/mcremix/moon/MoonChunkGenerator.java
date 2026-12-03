package com.mcremix.moon;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import com.mcremix.registry.ModMoon;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.resources.ResourceLocation;

/**
 * The moon's ground ({@link MoonTerrain}'s shape) laid down in blocks: regolith a block or three deep over anorthosite
 * in the highlands, dark regolith over smooth basalt on the plains with beds of ilmenite a few blocks down (armalcolite
 * at their hearts since 0.54.0), bright
 * regolith in and round the plains' young craters, boulders round crater rims, ice under the deepest crater floors and
 * bedrock at the bottom. No caves, no structures, no water and nothing that lives.
 */
public class MoonChunkGenerator extends ChunkGenerator {
	public static final Codec<MoonChunkGenerator> CODEC = RecordCodecBuilder.create(i -> i
		.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource))
		.apply(i, i.stable(MoonChunkGenerator::new)));

	/** Salted with the mod's id before 0.95.0, mcremix, so the moon's terrain stays as it was. */
	private static final ResourceLocation SEED = new ResourceLocation("mcremix", "moon_terrain");
	/** One terrain per world, keyed by the world's random state, which carries its seed. */
	private final Map<RandomState, MoonTerrain> terrains = new WeakHashMap<>();

	public MoonChunkGenerator(BiomeSource biomeSource) {
		super(biomeSource);
	}

	@Override
	protected Codec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	/** The terrain for the world this random state belongs to; the biome source learns its seed here too. */
	public MoonTerrain terrain(RandomState random) {
		synchronized (terrains) {
			return terrains.computeIfAbsent(random, r -> {
				long seed = r.getOrCreateRandomFactory(SEED).at(0, 0, 0).nextLong();
				MoonTerrain terrain = new MoonTerrain(seed);
				if (biomeSource instanceof MoonBiomeSource moon)
					moon.setTerrain(terrain);
				return terrain;
			});
		}
	}

	@Override
	public CompletableFuture<ChunkAccess> createBiomes(Executor executor, RandomState random, Blender blender,
		StructureManager structures, ChunkAccess chunk) {
		MoonTerrain terrain = terrain(random);
		return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("init_biomes", () -> {
			if (biomeSource instanceof MoonBiomeSource moon)
				chunk.fillBiomesFromNoise((x, y, z, sampler) -> moon.biomeAt(terrain, x, z), random.sampler());
			else
				chunk.fillBiomesFromNoise(biomeSource, random.sampler());
			return chunk;
		}), Util.backgroundExecutor());
	}

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
		StructureManager structures, ChunkAccess chunk) {
		MoonTerrain terrain = terrain(random);
		return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("wgen_fill_noise", () -> {
			fill(terrain, chunk);
			return chunk;
		}), Util.backgroundExecutor());
	}

	/** The rock of a whole chunk, column by column, then the boulders on it. */
	void fill(MoonTerrain terrain, ChunkAccess chunk) {
		int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
		List<MoonTerrain.Crater> craters = terrain.craters(x0 - 4, z0 - 4, x0 + 19, z0 + 19);
		Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		int top = chunk.getMaxBuildHeight() - 1;
		BlockState[] column = new BlockState[chunk.getHeight()];
		int minY = chunk.getMinBuildHeight();
		for (int lx = 0; lx < 16; lx++)
			for (int lz = 0; lz < 16; lz++) {
				int x = x0 + lx, z = z0 + lz;
				int height = column(terrain, x, z, craters, column, minY);
				for (int y = minY; y <= Math.min(height, top); y++) {
					BlockState state = column[y - minY];
					if (state == null || state.isAir())
						continue;
					set(chunk, lx, y, lz, state);
				}
				BlockState topState = column[Math.min(height, top) - minY];
				ocean.update(lx, Math.min(height, top), lz, topState);
				surface.update(lx, Math.min(height, top), lz, topState);
			}
		for (MoonTerrain.Boulder boulder : terrain.boulders(craters, x0, z0, x0 + 15, z0 + 15))
			boulder(chunk, boulder, x0, z0, ocean, surface);
	}

	/**
	 * Fills {@code column} (indexed from the bottom of the world) with one column's blocks, and gives the height of its
	 * top block.
	 */
	int column(MoonTerrain terrain, int x, int z, List<MoonTerrain.Crater> craters, BlockState[] column, int minY) {
		MoonTerrain.Column c = terrain.column(x + 0.5, z + 0.5, craters);
		int height = (int) Math.floor(c.height());
		// the edge of a plain is ragged, not a ruled line
		double edge = Math.max(0, Math.min(1, (c.plains() - 0.35) / 0.3));
		boolean plains = terrain.scatter(x, 1, z, 2) < edge;
		int regolith = 1 + (int) (terrain.scatter(x, 0, z, 1) * 2.6);
		int basalt = 14 + (int) Math.round(4 * com.mcremix.ores.Hash.noise(terrain.seed() ^ 0xBA5AL, x, z, 40));
		BlockState dust = plains ? ModMoon.DARK_REGOLITH.getDefaultState() : ModMoon.REGOLITH.getDefaultState();
		boolean bright = plains && c.brightness() > 0 && terrain.scatter(x, 2, z, 3) < c.brightness();
		for (int y = minY; y < minY + column.length; y++) {
			BlockState state;
			int depth = height - y;
			if (y > height)
				state = null;
			else if (y == minY || (y <= minY + 2 && terrain.scatter(x, y, z, 4) < (y == minY + 1 ? 0.6 : 0.3)))
				state = Blocks.BEDROCK.defaultBlockState();
			else if (c.iceDepth() > 0 && depth >= 1 && depth <= c.iceDepth())
				state = c.blueIce() && depth >= 2 && depth < c.iceDepth() ? Blocks.BLUE_ICE.defaultBlockState()
					: Blocks.PACKED_ICE.defaultBlockState();
			else if (depth < regolith)
				state = depth == 0 && bright ? ModMoon.REGOLITH.getDefaultState() : dust;
			else if (plains && depth < basalt) {
				double bed = terrain.bed(x, y, z, depth);
				state = bed > MoonTerrain.ARMALCOLITE ? ModMoon.armalcoliteOre()
					: bed > MoonTerrain.ILMENITE ? ModMoon.ilmeniteOre() : Blocks.SMOOTH_BASALT.defaultBlockState();
			}
			else
				state = ModMoon.ANORTHOSITE.getDefaultState();
			column[y - minY] = state;
		}
		return height;
	}

	private void boulder(ChunkAccess chunk, MoonTerrain.Boulder b, int x0, int z0, Heightmap ocean, Heightmap surface) {
		BlockState rock = b.plains() ? Blocks.SMOOTH_BASALT.defaultBlockState() : ModMoon.ANORTHOSITE.getDefaultState();
		int r = (int) Math.ceil(b.radius());
		for (int x = (int) Math.floor(b.x()) - r; x <= (int) Math.floor(b.x()) + r; x++)
			for (int z = (int) Math.floor(b.z()) - r; z <= (int) Math.floor(b.z()) + r; z++) {
				if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15)
					continue;
				double dx = x + 0.5 - b.x(), dz = z + 0.5 - b.z();
				double across = b.radius() * b.radius() - dx * dx - dz * dz;
				if (across <= 0)
					continue;
				double half = Math.sqrt(across);
				int bottom = (int) Math.floor(b.y() - half * 0.8), topY = (int) Math.floor(b.y() + half * 0.8);
				for (int y = bottom; y <= topY; y++) {
					if (y < chunk.getMinBuildHeight() || y >= chunk.getMaxBuildHeight())
						continue;
					set(chunk, x - x0, y, z - z0, rock);
				}
				if (topY >= chunk.getMinBuildHeight() && topY < chunk.getMaxBuildHeight()) {
					ocean.update(x - x0, topY, z - z0, rock);
					surface.update(x - x0, topY, z - z0, rock);
				}
			}
	}

	private static void set(ChunkAccess chunk, int lx, int y, int lz, BlockState state) {
		LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
		section.acquire();
		try {
			section.setBlockState(lx, y & 15, lz, state, false);
		} finally {
			section.release();
		}
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
		return (int) Math.floor(terrain(random).height(x + 0.5, z + 0.5)) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		MoonTerrain terrain = terrain(random);
		BlockState[] states = new BlockState[level.getHeight()];
		List<MoonTerrain.Crater> craters = terrain.craters(x, z, x, z);
		column(terrain, x, z, craters, states, level.getMinBuildHeight());
		for (int i = 0; i < states.length; i++)
			if (states[i] == null)
				states[i] = Blocks.AIR.defaultBlockState();
		return new NoiseColumn(level.getMinBuildHeight(), states);
	}

	@Override
	public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
		MoonTerrain terrain = terrain(random);
		info.add(String.format("Moon: plains %.2f, ground %.1f", terrain.plains(pos.getX(), pos.getZ()),
			terrain.height(pos.getX() + 0.5, pos.getZ() + 0.5)));
	}

	@Override
	public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes,
		StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

	@Override
	public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {}

	@Override
	public void spawnOriginalMobs(WorldGenRegion level) {}

	@Override
	public int getGenDepth() {
		return 256;
	}

	@Override
	public int getSeaLevel() {
		return 0;
	}

	@Override
	public int getMinY() {
		return 0;
	}
}
