package com.mcremix.pockets;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.mcremix.ores.Hash;
import com.mcremix.registry.ModPockets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.phys.Vec3;

/**
 * Where a crystal pocket lies and what leads to it (0.170.0). Taran, 2026-12-31: "Are you able to make the useless ores
 * like a treasure hunt? Maybe give them things that indicate their presence and finding them should feel like a satisfying
 * discovery."
 * <p>
 * Each is found as prospectors find real ones. Crystals the weather broke off lie downhill of where the vein comes to the
 * surface; there its rock stands bare, stained by the ore; a thread of it leads down through the rock, richer as it goes,
 * to a room of crystals nobody has seen. The caves round it have their own share of clues, for whoever comes from below.
 * With Esoterra: Depths a world has a second kind of calaverite's pocket, {@code deep}, far down in its Wasteland, where
 * gold lies: nothing shows of that on the surface, so it lies near a cave there and has more threads for that to cut.
 * <p>
 * A structure, not an ore body, so {@code /locate} finds one, and so that a pocket knows it is one long after it was made,
 * which is what lets a miner's first way in be told ({@link PocketFinds}). The pieces are {@link PocketPieces}'.
 */
public class PocketStructure extends Structure {
	public static final Codec<PocketStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		settingsCodec(instance), PocketKind.CODEC.fieldOf("mineral").forGetter(pocket -> pocket.kind),
		Codec.BOOL.optionalFieldOf("deep", false).forGetter(pocket -> pocket.deep)).apply(instance, PocketStructure::new));

	private static final long PLACE = 0xC4A7L, TRAILS = 0xC4A8L;
	/** How far aside of its outcrop a pocket lies, and how much rock is over it, in blocks. */
	private static final double NEAR = 9, FAR = 15;
	private static final int SHALLOWEST = 15, DEEPEST = 26;
	/** The heights the deep ones lie at: inside the Wasteland, which is all there is from y -497 to -640. */
	static final int DEEP_MIN = -600, DEEP_MAX = -520;
	/** How far apart the blocks are that say what is rock down there, and how many of them out from a pocket's middle. */
	private static final int STEP = 4, STEPS = 4;
	/** How much of what is round a deep pocket has to be open, for a cave to show it. */
	private static final double OPEN = 0.05;
	/** The bottom of the vanilla overworld: a world that goes deeper has a Wasteland for the gold. */
	private static final int VANILLA_BOTTOM = -64;
	/** How much of the ground a pocket goes in has to be rock rather than cave, and how much is enough at a pinch. */
	private static final double SOLID = 0.82, ENOUGH = 0.6;

	/** How far down a line crystals lie, in blocks from the outcrop. */
	private static final double[] CRUMBS = { 6, 9, 13, 17, 22, 27, 33, 40, 47, 55, 63 };
	/** A line with fewer heaps than this before it comes to water tries other ways to go, and how many heaps a piece lays. */
	private static final int LONG_ENOUGH = 5, HEAPS = 4;

	public final PocketKind kind;
	public final boolean deep;

	public PocketStructure(StructureSettings settings, PocketKind kind, boolean deep) {
		super(settings);
		this.kind = kind;
		this.deep = deep;
	}

	@Override
	public StructureType<?> type() {
		return ModPockets.POCKET.get();
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		Hash.Dice dice = new Hash.Dice(Hash.mix(context.seed(), context.chunkPos().x, PLACE, context.chunkPos().z));
		int x = context.chunkPos().getMiddleBlockX() + dice.range(-4, 4);
		int z = context.chunkPos().getMiddleBlockZ() + dice.range(-4, 4);
		return deep ? inTheDeep(context, dice, x, z) : underLand(context, dice, x, z);
	}

	/** One with its outcrop on dry land at ({@code x}, {@code z}), and the pocket a little aside, under solid rock. */
	private Optional<GenerationStub> underLand(GenerationContext context, Hash.Dice dice, int x, int z) {
		if (kind == PocketKind.CALAVERITE && context.heightAccessor().getMinBuildHeight() < VANILLA_BOTTOM)
			return Optional.empty();
		int sea = context.chunkGenerator().getSeaLevel();
		Land land = new Land(context);
		int top = land.height(x, z);
		BlockPos outcrop = new BlockPos(x, top, z);
		if (top <= sea + 1 || !grows(context, outcrop))
			return Optional.empty();
		double aside = dice.range(NEAR, FAR), way = dice.range(0, 2 * Math.PI);
		int px = x + (int) Math.round(aside * Math.cos(way)), pz = z + (int) Math.round(aside * Math.sin(way));
		NoiseColumn[] columns = new NoiseColumn[5];
		int lowest = top;
		for (int n = 0; n < 5; n++) {
			int cx = px + (n == 1 ? 5 : n == 2 ? -5 : 0), cz = pz + (n == 3 ? 5 : n == 4 ? -5 : 0);
			columns[n] = context.chunkGenerator().getBaseColumn(cx, cz, context.heightAccessor(), context.randomState());
			int y = top + 24;
			while (y > sea - 30 && !solid(columns[n].getBlock(y)))
				y--;
			lowest = Math.min(lowest, y);
		}
		int rise = Hollow.RISE - Hollow.SHELL, high = lowest - dice.range(SHALLOWEST, DEEPEST) - rise;
		int floor = Math.max(context.heightAccessor().getMinBuildHeight(), VANILLA_BOTTOM) + Hollow.RISE + 8;
		int best = 0;
		double most = 0;
		for (int y = high; y > floor && y > high - 30 && most < SOLID; y -= 5) {
			int rock = 0, all = 0;
			for (NoiseColumn column : columns)
				for (int dy = -rise; dy <= rise; dy++) {
					all++;
					if (solid(column.getBlock(y + dy)))
						rock++;
				}
			if ((double) rock / all > most) {
				most = (double) rock / all;
				best = y;
			}
		}
		if (most < ENOUGH)
			return Optional.empty();
		BlockPos middle = new BlockPos(px, best, pz);
		return Optional.of(new GenerationStub(outcrop, pieces -> lay(pieces, context, middle, outcrop, dice)));
	}

	private static boolean solid(BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty();
	}

	/** One in Esoterra: Depths' Wasteland, a thread of it coming out in a cave. */
	private Optional<GenerationStub> inTheDeep(GenerationContext context, Hash.Dice dice, int x, int z) {
		if (context.heightAccessor().getMinBuildHeight() > DEEP_MIN - 40)
			return Optional.empty();
		Spot spot = spot(context.randomState().router().finalDensity(), dice, x, z);
		if (spot == null)
			return Optional.empty();
		// told as standing on the land, which is where Depths lets a structure start; its pieces are what lies deep
		BlockPos over = new BlockPos(x, context.chunkGenerator().getSeaLevel(), z);
		return Optional.of(new GenerationStub(over, pieces -> lay(pieces, context, spot.middle, spot.cave, dice)));
	}

	/** The middle of a deep pocket, and an open block of the cave nearest to it. */
	record Spot(BlockPos middle, BlockPos cave) {}

	/**
	 * Where under ({@code x}, {@code z}) a pocket can lie in solid rock with a cave near enough to show it, or null. The rock is
	 * asked for a block at a time, as Depths tells the generator's columns as air that far down.
	 */
	@Nullable
	static Spot spot(DensityFunction density, Hash.Dice dice, int x, int z) {
		int across = 2 * STEPS + 1, rows = (DEEP_MAX - DEEP_MIN) / STEP + across;
		boolean[][] rock = new boolean[across * across][rows];
		for (int column = 0; column < rock.length; column++)
			for (int row = 0; row < rows; row++)
				rock[column][row] = density.compute(new DensityFunction.SinglePointContext(x + STEP * (column % across - STEPS),
					DEEP_MIN + STEP * (row - STEPS), z + STEP * (column / across - STEPS))) > 0;
		Spot best = null;
		double most = 0;
		for (int middle = STEPS; middle < rows - STEPS; middle++) {
			int room = 0, round = 0, open = 0;
			double nearest = Double.MAX_VALUE;
			BlockPos cave = BlockPos.ZERO, at = new BlockPos(x, DEEP_MIN + STEP * (middle - STEPS), z);
			for (int column = 0; column < rock.length; column++) {
				int dx = STEP * (column % across - STEPS), dz = STEP * (column / across - STEPS);
				double aside = Math.hypot(dx, dz);
				for (int row = -STEPS; row <= STEPS; row++) {
					boolean hole = !rock[column][middle + row];
					if (aside < 7 && Math.abs(STEP * row) < 13) {
						room += hole ? 1 : 0;
						continue;
					}
					round++;
					if (!hole)
						continue;
					open++;
					double far = Math.hypot(aside, 1.5 * STEP * row);
					if (aside > 0 && far < nearest) {
						nearest = far;
						cave = at.offset(dx, STEP * row, dz);
					}
				}
			}
			double shown = (double) open / round, good = Math.min(shown, 0.3) + dice.range(0, 0.1);
			if (room == 0 && shown >= OPEN && good > most) {
				most = good;
				best = new Spot(at, cave);
			}
		}
		return best;
	}

	private static boolean grows(GenerationContext context, BlockPos at) {
		return context.validBiome().test(biome(context, at));
	}

	private static Holder<Biome> biome(GenerationContext context, BlockPos at) {
		return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(at.getY()),
			QuartPos.fromBlock(at.getZ()), context.randomState().sampler());
	}

	/**
	 * Every piece of one, in the order they are written: the pocket last, so that nothing breaks into it.
	 *
	 * @param shows where its vein comes out: the first block over the ground, or for a deep one an open block of a cave
	 */
	private void lay(StructurePiecesBuilder pieces, GenerationContext context, BlockPos middle, BlockPos shows, Hash.Dice dice) {
		long seed = Hash.mix(context.seed(), middle.getX(), middle.getY(), middle.getZ(), kind.ordinal());
		double dx = shows.getX() - middle.getX(), dz = shows.getZ() - middle.getZ(), aside = Math.hypot(dx, dz);
		double strike = dice.range(0, Math.PI), fromX = dx / aside, fromZ = dz / aside;
		PocketPieces.Cavity cavity = new PocketPieces.Cavity(kind, seed, middle, strike, fromX, fromZ,
			deep ? PocketPieces.Cavity.DEEP_CLUES : PocketPieces.Cavity.CLUES);
		if (!deep) {
			trails(pieces, new Land(context), seed, shows, context.chunkGenerator().getSeaLevel());
			pieces.addPiece(new PocketPieces.Outcrop(kind, Hash.mix(seed, 1, 0, 0), shows, strike));
		}
		Vec3 top = Vec3.atCenterOf(deep ? shows : shows.below(2));
		Vec3 wall = Vec3.atCenterOf(middle.offset(Hollow.offset(cavity.entry().wall())));
		double drop = top.y - wall.y, run = Math.min(6, 0.5 * aside), stray = Math.min(3, 0.25 * aside);
		pieces.addPiece(new PocketPieces.Thread(kind, Hash.mix(seed, 2, 0, 0), new Vec3[] { top,
			top.add(dice.range(-stray, stray), -0.5 * drop, dice.range(-stray, stray)),
			wall.add(run * fromX, 0.16 * drop, run * fromZ), wall }, 1.05, 1.6, 0.1, 0.42));
		// more of its threads, off round its other sides
		int threads = deep ? 4 : dice.range(2, 3);
		for (int n = 1; n <= threads; n++) {
			double turn = Math.atan2(fromZ, fromX) + 2 * Math.PI * n / (threads + 1) + dice.range(-0.35, 0.35);
			Vec3 out = new Vec3(Math.cos(turn), dice.range(-0.5, 0.6), Math.sin(turn)).normalize();
			Vec3 start = Vec3.atCenterOf(middle).add(0, dice.range(-3.0, 3.0), 0);
			while (cavity.out(BlockPos.containing(start)) < 2)
				start = start.add(out);
			double length = deep ? dice.range(10, 16) : dice.range(7, 12);
			Vec3 end = start.add(out.scale(length));
			pieces.addPiece(new PocketPieces.Thread(kind, Hash.mix(seed, 2, n, 0), new Vec3[] { start,
				start.add(out.scale(0.35 * length)).add(dice.range(-2, 2), dice.range(-2, 2), dice.range(-2, 2)),
				start.add(out.scale(0.7 * length)).add(dice.range(-2, 2), dice.range(-2, 2), dice.range(-2, 2)), end },
				1.45, 1, 0.36, 0.1));
		}
		pieces.addPiece(cavity);
	}

	/**
	 * Three lines of loose crystals from the outcrop, each going down the slope as rain would, thinner the further it gets,
	 * until it comes to water. One that comes to it at once sets off another way instead.
	 */
	private void trails(StructurePiecesBuilder pieces, Land land, long seed, BlockPos outcrop, int sea) {
		Hash.Dice dice = new Hash.Dice(Hash.mix(seed ^ TRAILS));
		double[] slope = land.slope(outcrop.getX(), outcrop.getZ());
		double steep = Math.hypot(slope[0], slope[1]);
		double down = steep > 0.03 ? Math.atan2(-slope[1], -slope[0]) : dice.range(0, 2 * Math.PI);
		double spread = steep > 0.12 ? 1.1 : 2.1;
		for (int line = 0; line < 3; line++) {
			double heading = down + (line == 0 ? 0 : line == 1 ? spread : -spread) + dice.range(-0.3, 0.3);
			int count = line == 0 ? CRUMBS.length : dice.range(6, 9);
			IntList heaps = follow(land, outcrop, heading, count, dice, sea);
			for (int turn = 1; turn < 4 && heaps.size() < 3 * LONG_ENOUGH; turn++) {
				IntList other = follow(land, outcrop, heading + turn * 1.6, count, dice, sea);
				heaps = other.size() > heaps.size() ? other : heaps;
			}
			for (int n = 0; n < heaps.size(); n += 3 * HEAPS)
				trail(pieces, land, Hash.mix(seed, 3, line, n), heaps.subList(n, Math.min(n + 3 * HEAPS, heaps.size())).toIntArray());
		}
	}

	/** One line of heaps from the outcrop: where each lies, and how many crystals are in it, three numbers to a heap. */
	private static IntList follow(Land land, BlockPos outcrop, double heading, int count, Hash.Dice dice, int sea) {
		double x = outcrop.getX() + 0.5, z = outcrop.getZ() + 0.5, gone = 0;
		IntList heaps = new IntArrayList();
		for (int n = 0; n < count; n++) {
			while (gone < CRUMBS[n]) {
				double[] slope = land.slope(x, z);
				double steep = Math.hypot(slope[0], slope[1]);
				if (steep > 0.03) {
					double turn = Math.atan2(-slope[1], -slope[0]) - heading;
					turn -= 2 * Math.PI * Math.round(turn / (2 * Math.PI));
					double most = Math.min(0.45, 0.1 + 1.4 * steep);
					heading += Math.max(-most, Math.min(most, turn));
				}
				heading += dice.range(-0.1, 0.1);
				x += Math.cos(heading);
				z += Math.sin(heading);
				gone++;
			}
			if (land.at(x, z) <= sea + 0.5)
				break;
			heaps.add((int) Math.floor(x + dice.range(-1.2, 1.2)));
			heaps.add((int) Math.floor(z + dice.range(-1.2, 1.2)));
			heaps.add(n < 3 ? dice.range(2, 3) : n < 7 ? dice.range(1, 2) : 1);
		}
		return heaps;
	}

	private void trail(StructurePiecesBuilder pieces, Land land, long seed, int[] heaps) {
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (int n = 0; n < heaps.length; n += 3) {
			int y = (int) Math.round(land.at(heaps[n], heaps[n + 1]));
			low = Math.min(low, y);
			high = Math.max(high, y);
		}
		pieces.addPiece(new PocketPieces.Trail(kind, seed, heaps, low - 6, high + 6));
	}

	/** The lie of the land before anything stands on it, read a corner at a time off a wide grid and smoothed between. */
	private static final class Land {
		private static final int STEP = 8;

		private final GenerationContext context;
		private final Map<Long, Integer> corners = new HashMap<>();

		Land(GenerationContext context) {
			this.context = context;
		}

		/** The first block over the ground, sea or no sea. */
		int height(int x, int z) {
			return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(),
				context.randomState());
		}

		private int corner(int i, int k) {
			return corners.computeIfAbsent((long) i << 32 | k & 0xFFFFFFFFL, key -> height(i * STEP, k * STEP));
		}

		double at(double x, double z) {
			int i = (int) Math.floor(x / STEP), k = (int) Math.floor(z / STEP);
			double fx = x / STEP - i, fz = z / STEP - k;
			return (corner(i, k) * (1 - fx) + corner(i + 1, k) * fx) * (1 - fz)
				+ (corner(i, k + 1) * (1 - fx) + corner(i + 1, k + 1) * fx) * fz;
		}

		/** How fast the ground rises to the east and to the south. */
		double[] slope(double x, double z) {
			int i = (int) Math.floor(x / STEP), k = (int) Math.floor(z / STEP);
			double fx = x / STEP - i, fz = z / STEP - k;
			double nw = corner(i, k), ne = corner(i + 1, k), sw = corner(i, k + 1), se = corner(i + 1, k + 1);
			return new double[] { ((ne - nw) * (1 - fz) + (se - sw) * fz) / STEP, ((sw - nw) * (1 - fx) + (se - ne) * fx) / STEP };
		}
	}
}
