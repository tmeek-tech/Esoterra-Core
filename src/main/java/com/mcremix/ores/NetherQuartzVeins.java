package com.mcremix.ores;

import com.mcremix.registry.ModTags;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Nether quartz in veins of Create's crimsite through the netherrack, as vanilla's ore veins have copper ore in granite
 * and iron ore in tuff. Taran asked for them in Exploration Remix on 2026-12-02 ("Can you have nether quartz generate in
 * veins in the nether with crimsite?", then "can you have them only replace netherack?"), which drew them from its
 * 0.33.3; on 2026-12-03 they moved here ("Can you move the nether quartz veins to the Progression Remix mod and add
 * crimsite nether quartz?"), and their ore is now nether quartz set in crimsite ({@link Mineral#NETHER_QUARTZ}), where
 * it was vanilla's nether quartz ore in netherrack.
 *
 * <p>Vanilla's veins come from three noises in the overworld's noise router (OreVeinifier): a broad one marks the
 * stretches of rock that hold veins (where it is far from zero), two finer ones cross in long winding ribbons through
 * them (where both are near zero; {@link #RIBBON} draws them thicker than vanilla's), and in a ribbon seven blocks in ten
 * are vein: crimsite mostly, ore one block in ten at a stretch's edge up to three in ten deep in it, where a fourth noise
 * leaves no gap. The Nether's noise settings turn ore veins off, so this redraws them with vanilla's own noises, numbers
 * and cell grid (4 by 8 by 4, as the Nether's noise cells), from the Nether's floor to its roof ({@link #MARGIN} rows off
 * each), quartz in either sign of the broad noise where vanilla splits copper from iron by its sign. Vanilla's raw ore
 * blocks have no stand-in ({@link #BLOCK_CHANCE}: Taran's card, no quartz blocks). Round each vein, about one block in
 * fifteen of the netherrack touching it is vanilla's nether quartz ore ({@link #FRINGE_CHANCE}; Taran's card on
 * 2026-12-03, "A thin fringe of it"), a light halo of the old ore along the new.
 *
 * <p>The noises are seeded and hashed exactly as Exploration Remix seeded and hashed them, under the names it gave them,
 * so in a world begun with its veins the veins run on into new ground in the same places, the old ground's ore vanilla's
 * and the new ground's this mod's. {@link NetherQuartzVeinsFeature} draws a chunk's part once, at underground_ores, in
 * every Nether biome; vanilla's scattered quartz is taken out of them (Taran's card: the veins alone).
 */
public final class NetherQuartzVeins {
	/** Vanilla's numbers (OreVeinifier, 1.20.1). */
	static final float THRESHOLD = 0.4F, MAX_ROUNDOFF = 0.2F, SOLIDNESS = 0.7F, MIN_RICH = 0.1F, MAX_RICH = 0.3F,
		RICH_AT = 0.6F, GAP_SKIP = -0.3F;
	static final int ROUNDOFF = 20;
	/**
	 * A ribbon: both ribbon noises within this of zero. Vanilla's 0.08 draws veins about three blocks thick, which read as
	 * thin streaks across the Nether's caverns (Amplified Nether's run a hundred blocks and more); 0.12 draws them about
	 * half as thick again (Taran's card), and about twice the vein and quartz, close to the scattered quartz they stand in
	 * for.
	 */
	static final double RIBBON = 0.12;
	/** Vanilla's raw ore block share is 0.02; quartz has no raw block, and Taran's card asked for no quartz blocks. */
	static final float BLOCK_CHANCE = 0.0F;
	/** The noise cells the broad and ribbon noises are drawn on and blended across, as the Nether's (4 across, 8 up). */
	static final int CELL_W = 4, CELL_H = 8;
	/** Rows kept off the Nether's floor and roof (its bedrock). */
	static final int MARGIN = 8;
	/**
	 * The share of the netherrack touching a vein, face to face, that is vanilla's nether quartz ore (Taran's card: "A
	 * thin fringe of it", about one block in fifteen).
	 */
	static final double FRINGE_CHANCE = 1.0 / 15.0;

	/** What a block of a vein is. */
	public enum Part { FILLER, ORE, BLOCK }

	/** Takes each block of a vein. */
	public interface Sink {
		void part(int x, int y, int z, Part part);
	}

	private final long seed;
	private final int floor, depth, lo, hi;
	private final Noise toggle, veinA, veinB, gap;
	private final long solid, rich, block, fringe;

	public NetherQuartzVeins(long seed, int floor, int depth) {
		this.seed = seed;
		this.floor = floor;
		this.depth = depth;
		this.lo = floor + MARGIN;
		this.hi = floor + depth - 1 - MARGIN;
		PositionalRandomFactory f = new XoroshiroRandomSource(seed).forkPositional();
		// vanilla's ore_veininess, ore_vein_a, ore_vein_b and ore_gap, under the names Exploration Remix gave them
		toggle = new Noise(f.fromHashOf("explorationremix:nether_quartz_veininess"), -8);
		veinA = new Noise(f.fromHashOf("explorationremix:nether_quartz_vein_a"), -7);
		veinB = new Noise(f.fromHashOf("explorationremix:nether_quartz_vein_b"), -7);
		gap = new Noise(f.fromHashOf("explorationremix:nether_quartz_gap"), -5);
		solid = mix(seed, 0x51756172L, 1, 0);
		rich = mix(seed, 0x51756172L, 2, 0);
		block = mix(seed, 0x51756172L, 3, 0);
		// new here: Exploration Remix's veins had no fringe
		fringe = mix(seed, 0x51756172L, 4, 0);
	}

	private static volatile NetherQuartzVeins last;

	/** The veins of a world (one kept: the Nether's generator asks for the same seed and rows every time). */
	public static NetherQuartzVeins of(long seed, int floor, int depth) {
		NetherQuartzVeins v = last;
		if (v == null || v.seed != seed || v.floor != floor || v.depth != depth)
			last = v = new NetherQuartzVeins(seed, floor, depth);
		return v;
	}

	/** The lowest and highest rows a vein reaches. */
	public int lowest() {
		return lo;
	}

	public int highest() {
		return hi;
	}

	/**
	 * Sets the chunk's part of the veins: Create's crimsite for the vein's rock and nether quartz in crimsite for its
	 * ore, in netherrack alone (the block tag {@code esoterra_core:nether_quartz_vein_host}; Taran: "can you have them only
	 * replace netherack?"), so a vein never cuts the basalt deltas' basalt and blackstone, nylium, soul sand or soul soil.
	 * Then the fringe: netherrack touching a vein block face to face is vanilla's nether quartz ore where
	 * {@link #inFringe} says so. A vein block just over the chunk's border counts where {@code around} holds netherrack
	 * there (the chunk beside it lays the vein there in its turn) or the vein's rock or ore (laid already), so a fringe
	 * comes out the same whichever of two chunks is drawn first. Written straight into the chunk's sections, as vanilla's
	 * ore features write. Returns how many blocks it set: rock, ore and fringe.
	 */
	public int draw(ChunkAccess chunk, BlockGetter around) {
		Block crimsite = ForgeRegistries.BLOCKS.getValue(Host.CRIMSITE.block);
		if (crimsite == null || crimsite == Blocks.AIR)
			return 0;
		BlockState filler = crimsite.defaultBlockState();
		BlockState ore = Rocks.ore(Mineral.NETHER_QUARTZ, Host.CRIMSITE);
		BlockState quartzBlock = Blocks.QUARTZ_BLOCK.defaultBlockState();
		BlockState fringeOre = Blocks.NETHER_QUARTZ_ORE.defaultBlockState();
		// the vein rows and one more below and above them, where a fringe can lie, within the chunk's height
		int bottom = Math.max(chunk.getMinBuildHeight(), lo - 1), top = Math.min(chunk.getMaxBuildHeight() - 1, hi + 1);
		if (top < bottom)
			return 0;
		int rows = top - bottom + 1, x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
		// the chunk's vein blocks (x, row, z), and those of them laid
		boolean[] vein = new boolean[16 * rows * 16], laid = new boolean[16 * rows * 16];
		int[] set = new int[1];
		chunk(chunk.getPos().x, chunk.getPos().z, (x, y, z, part) -> {
			if (y < bottom || y > top)
				return;
			int at = ((x & 15) * rows + y - bottom) * 16 + (z & 15);
			vein[at] = true;
			LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
			if (!section.getBlockState(x & 15, y & 15, z & 15).is(ModTags.Blocks.NETHER_QUARTZ_VEIN_HOST))
				return;
			BlockState to = switch (part) {
				case FILLER -> filler;
				case ORE -> ore;
				case BLOCK -> quartzBlock;
			};
			section.setBlockState(x & 15, y & 15, z & 15, to, false);
			laid[at] = true;
			set[0]++;
		});
		// the vein blocks laid, or to be laid, in the row of columns just over each side of the chunk's border: west
		// (x0 - 1), east (x0 + 16), north (z0 - 1) and south (z0 + 16), each by its place along the side, then row
		boolean[][] beyond = new boolean[4][16 * rows];
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int side = 0; side < 4; side++) {
			boolean[] into = beyond[side];
			boolean alongZ = side < 2;
			int x = side == 0 ? x0 - 1 : side == 1 ? x0 + 16 : x0, z = side == 2 ? z0 - 1 : side == 3 ? z0 + 16 : z0;
			region(x, z, alongZ ? x : x0 + 15, alongZ ? z0 + 15 : z, (bx, by, bz, part) -> {
				if (by < bottom || by > top)
					return;
				BlockState there = around.getBlockState(pos.set(bx, by, bz));
				if (there.is(ModTags.Blocks.NETHER_QUARTZ_VEIN_HOST) || there.is(filler.getBlock())
					|| there.is(ore.getBlock()) || there.is(quartzBlock.getBlock()))
					into[(alongZ ? bz - z0 : bx - x0) * rows + by - bottom] = true;
			});
		}
		for (int x = 0; x < 16; x++)
			for (int z = 0; z < 16; z++)
				for (int y = bottom; y <= top; y++) {
					int r = y - bottom;
					if (vein[(x * rows + r) * 16 + z] || !inFringe(x0 + x, y, z0 + z) || !touches(laid, beyond, rows, x, r, z))
						continue;
					LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
					if (!section.getBlockState(x, y & 15, z).is(ModTags.Blocks.NETHER_QUARTZ_VEIN_HOST))
						continue;
					section.setBlockState(x, y & 15, z, fringeOre, false);
					set[0]++;
				}
		return set[0];
	}

	/** Whether the chunk's block at (x, row, z) touches a laid vein block face to face, in the chunk or beyond it. */
	private static boolean touches(boolean[] laid, boolean[][] beyond, int rows, int x, int r, int z) {
		if ((r > 0 && laid[(x * rows + r - 1) * 16 + z]) || (r < rows - 1 && laid[(x * rows + r + 1) * 16 + z]))
			return true;
		if (x == 0 ? beyond[0][z * rows + r] : laid[((x - 1) * rows + r) * 16 + z])
			return true;
		if (x == 15 ? beyond[1][z * rows + r] : laid[((x + 1) * rows + r) * 16 + z])
			return true;
		if (z == 0 ? beyond[2][x * rows + r] : laid[(x * rows + r) * 16 + z - 1])
			return true;
		return z == 15 ? beyond[3][x * rows + r] : laid[(x * rows + r) * 16 + z + 1];
	}

	/**
	 * Whether netherrack at this block, touching a vein, is vanilla's nether quartz ore: about one block in fifteen
	 * ({@link #FRINGE_CHANCE}), by the world's seed and the block's place alone.
	 */
	public boolean inFringe(int x, int y, int z) {
		return unit(fringe, x, y, z) < FRINGE_CHANCE;
	}

	/** Vanilla's broad noise (veinToggle: ore_veininess at 1.5 times the block's coordinates). */
	double toggle(double x, double y, double z) {
		return toggle.getValue(x * 1.5, y * 1.5, z * 1.5);
	}

	/**
	 * Vanilla's two ribbon noises (ore_vein_a and ore_vein_b at 4 times the block's coordinates), each blended across the
	 * cell signed, as the game blends them; a block lies in a ribbon where both are within {@link #RIBBON} of zero
	 * (vanilla's veinRidged, -0.08 + the larger of the two sizes, below zero).
	 */
	double veinA(double x, double y, double z) {
		return veinA.getValue(x * 4.0, y * 4.0, z * 4.0);
	}

	double veinB(double x, double y, double z) {
		return veinB.getValue(x * 4.0, y * 4.0, z * 4.0);
	}

	/** Hands every vein block of the chunk to the sink, a row of noise cells at a time, bottom up. */
	public void chunk(int chunkX, int chunkZ, Sink sink) {
		region(chunkX << 4, chunkZ << 4, (chunkX << 4) + 15, (chunkZ << 4) + 15, sink);
	}

	/**
	 * Hands every vein block in the columns from (minX, minZ) to (maxX, maxZ) to the sink, a row of noise cells at a
	 * time, bottom up. A block is worked out from the corners of its own noise cell alone, which lie on one grid over the
	 * world, so it comes out the same whatever stretch it is asked for in.
	 */
	public void region(int minX, int minZ, int maxX, int maxZ, Sink sink) {
		if (hi < lo || maxX < minX || maxZ < minZ)
			return;
		int i0 = Math.floorDiv(minX, CELL_W), k0 = Math.floorDiv(minZ, CELL_W);
		int x0 = i0 * CELL_W, z0 = k0 * CELL_W;
		int nx = Math.floorDiv(maxX, CELL_W) - i0 + 2, nz = Math.floorDiv(maxZ, CELL_W) - k0 + 2;
		// the cell rows from the Nether's floor that touch the vein rows
		int j0 = Math.floorDiv(lo - floor, CELL_H), j1 = Math.floorDiv(hi - floor, CELL_H) + 1, ny = j1 - j0 + 1;
		double[] t = new double[nx * ny * nz], a = new double[nx * ny * nz], b = new double[nx * ny * nz];
		for (int i = 0; i < nx; i++)
			for (int j = 0; j < ny; j++)
				for (int k = 0; k < nz; k++) {
					double x = x0 + i * CELL_W, y = floor + (j0 + j) * CELL_H, z = z0 + k * CELL_W;
					int at = (i * ny + j) * nz + k;
					t[at] = toggle(x, y, z);
					a[at] = veinA(x, y, z);
					b[at] = veinB(x, y, z);
				}
		for (int j = 0; j < ny - 1; j++) {
			int cy = floor + (j0 + j) * CELL_H;
			for (int i = 0; i < nx - 1; i++)
				for (int k = 0; k < nz - 1; k++) {
					// a blend of the corners lies between the least and the most of them: a cell whose corners all fall
					// short of the threshold, or keep a ribbon noise all one side of its ribbon, holds no vein
					double tMax = 0, aLo = Double.MAX_VALUE, aHi = -Double.MAX_VALUE, bLo = Double.MAX_VALUE,
						bHi = -Double.MAX_VALUE;
					for (int c = 0; c < 8; c++) {
						int at = ((i + (c & 1)) * ny + j + ((c >> 1) & 1)) * nz + k + ((c >> 2) & 1);
						tMax = Math.max(tMax, Math.abs(t[at]));
						aLo = Math.min(aLo, a[at]);
						aHi = Math.max(aHi, a[at]);
						bLo = Math.min(bLo, b[at]);
						bHi = Math.max(bHi, b[at]);
					}
					if (tMax < THRESHOLD || aLo >= RIBBON || aHi <= -RIBBON || bLo >= RIBBON || bHi <= -RIBBON)
						continue;
					cell(t, a, b, i, j, k, ny, nz, x0 + i * CELL_W, cy, z0 + k * CELL_W, minX, minZ, maxX, maxZ, sink);
				}
		}
	}

	/** A corner value blended into the cell at (fx, fy, fz), as the game blends its noise cells. */
	private static double blend(double[] v, int a000, int a100, int a010, int a110, double fx, double fy, double fz) {
		return Mth.lerp3(fx, fy, fz, v[a000], v[a100], v[a010], v[a110], v[a000 + 1], v[a100 + 1], v[a010 + 1],
			v[a110 + 1]);
	}

	/**
	 * The blocks of one noise cell within the columns from (minX, minZ) to (maxX, maxZ), its corner values blended as the
	 * game blends its noise cells.
	 */
	private void cell(double[] t, double[] a, double[] b, int i, int j, int k, int ny, int nz, int bx, int by, int bz,
		int minX, int minZ, int maxX, int maxZ, Sink sink) {
		int a000 = (i * ny + j) * nz + k, a100 = ((i + 1) * ny + j) * nz + k, a010 = (i * ny + j + 1) * nz + k,
			a110 = ((i + 1) * ny + j + 1) * nz + k;
		for (int dy = 0; dy < CELL_H; dy++) {
			int y = by + dy;
			if (y < lo || y > hi)
				continue;
			double fy = dy / (double) CELL_H;
			double roundoff = Mth.clampedMap(Math.min(hi - y, y - lo), 0.0, ROUNDOFF, -MAX_ROUNDOFF, 0.0);
			for (int dx = 0; dx < CELL_W; dx++) {
				int x = bx + dx;
				if (x < minX || x > maxX)
					continue;
				double fx = dx / (double) CELL_W;
				for (int dz = 0; dz < CELL_W; dz++) {
					int z = bz + dz;
					if (z < minZ || z > maxZ)
						continue;
					double fz = dz / (double) CELL_W;
					double strength = Math.abs(blend(t, a000, a100, a010, a110, fx, fy, fz));
					if (strength + roundoff < THRESHOLD)
						continue;
					if (unit(solid, x, y, z) > SOLIDNESS)
						continue;
					double ridged = -RIBBON + Math.max(Math.abs(blend(a, a000, a100, a010, a110, fx, fy, fz)),
						Math.abs(blend(b, a000, a100, a010, a110, fx, fy, fz)));
					if (ridged >= 0)
						continue;
					double richness = Mth.clampedMap(strength, THRESHOLD, RICH_AT, MIN_RICH, MAX_RICH);
					Part p = unit(rich, x, y, z) < richness && gap.getValue(x, y, z) > GAP_SKIP
						? (unit(block, x, y, z) < BLOCK_CHANCE ? Part.BLOCK : Part.ORE) : Part.FILLER;
					sink.part(x, y, z, p);
				}
			}
		}
	}

	private static double unit(long salt, int x, int y, int z) {
		long h = mix(salt, x, y, z);
		return ((h >>> 11) & ((1L << 53) - 1)) * 0x1.0p-53;
	}

	/** Exploration Remix's hash (its Hashing.mix), so the veins fall where its did. */
	private static long mix(long seed, long a, long b, long c) {
		long h = seed ^ 0x9E3779B97F4A7C15L;
		h = (h ^ a) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 31) ^ b) * 0x94D049BB133111EBL;
		h = (h ^ (h >>> 29) ^ c) * 0xBF58476D1CE4E5B9L;
		return h ^ (h >>> 32);
	}

	/**
	 * Vanilla's NormalNoise with one octave of amplitude 1 (two Perlin noises, the second read a touch farther out, summed
	 * and scaled by a sixth over 0.2), built straight from its Perlin noises: NormalNoise's parameters record reaches
	 * the game's registries as its class loads.
	 */
	static final class Noise {
		private static final double INPUT_FACTOR = 1.0181268882175227, FACTOR = (1.0 / 6.0) / 0.2;
		private final PerlinNoise first, second;

		Noise(RandomSource random, int firstOctave) {
			first = PerlinNoise.create(random, firstOctave, 1.0);
			second = PerlinNoise.create(random, firstOctave, 1.0);
		}

		double getValue(double x, double y, double z) {
			return (first.getValue(x, y, z) + second.getValue(x * INPUT_FACTOR, y * INPUT_FACTOR, z * INPUT_FACTOR))
				* FACTOR;
		}
	}
}
