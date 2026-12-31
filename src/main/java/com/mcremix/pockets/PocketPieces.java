package com.mcremix.pockets;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.ores.Hash;
import com.mcremix.ores.Mineral;
import com.mcremix.ores.OreBlock;
import com.mcremix.ores.Rocks;
import com.mcremix.registry.ModPockets;
import com.mcremix.registry.ModTags;
import com.mcremix.uv.MineralCrustBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

/**
 * What a crystal pocket is made of (0.170.0), from the first thing a player meets to the last: loose crystals downhill of
 * it ({@link Trail}), the rock and its ore where the vein comes to the surface, stained by what the ore rusts to
 * ({@link Outcrop}), a thread of the vein leading down from there ({@link Thread}), and the pocket itself, with more loose
 * crystals and stains in the caves round it ({@link Cavity}). Each works out all of itself from a seed and writes the part
 * that lies in the chunk being made, so it comes out whole whichever chunk is made first. {@link PocketStructure} says
 * where each goes.
 */
public final class PocketPieces {
	private PocketPieces() {}

	/** Set without a word to the neighbours, as everything is while a chunk is made. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS;

	private static final long ORE = 0x7A1L, STAIN = 0x7A2L, GROW = 0x7A3L, SCREE = 0x7A4L, SPILL = 0x7A5L, JAG = 0x7A6L, SHAPE = 0x7A7L;

	/** A piece of one mineral's pocket. */
	abstract static class Piece extends StructurePiece {
		final PocketKind kind;
		final long seed;

		Piece(StructurePieceType type, PocketKind kind, long seed, BoundingBox box) {
			super(type, 0, box);
			this.kind = kind;
			this.seed = seed;
		}

		Piece(StructurePieceType type, CompoundTag tag) {
			super(type, tag);
			PocketKind named = PocketKind.CODEC.byName(tag.getString("Mineral"));
			kind = named != null ? named : PocketKind.STIBNITE;
			seed = tag.getLong("Seed");
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
			tag.putString("Mineral", kind.id());
			tag.putLong("Seed", seed);
		}

		@Override
		public final void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
			RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos at) {
			lay(level, box);
		}

		/** Writes the part of it that lies in a box. */
		abstract void lay(WorldGenLevel level, BoundingBox box);

		double chance(long salt, int x, int y, int z) {
			return Hash.unit(Hash.mix(seed ^ salt, x, y, z));
		}

		/** The vein's rock at a block, or its ore, this much of it. */
		BlockState vein(int x, int y, int z, double ore, boolean lean) {
			double roll = chance(ORE, x, y, z);
			if (roll < ore) {
				BlockState state = Rocks.ore(kind.mineral, kind.rock);
				return lean ? OreBlock.lean(state) : state;
			}
			// calaverite's is known by the purple fluorite with it
			if (kind == PocketKind.CALAVERITE && roll > 0.86)
				return Rocks.ore(Mineral.FLUORITE, kind.rock);
			return Lining.rock(kind.rock);
		}

		/** Whether a block is this mineral's ore or the rock its vein is of. */
		boolean veined(BlockState state) {
			return Rocks.host(state) == kind.rock || Rocks.isOre(kind.mineral, state);
		}

		/** The stain its ore leaves on a face of the rock, over most of the faces round an empty block; nothing for some. */
		void stain(WorldGenLevel level, BlockPos pos, boolean onVeinAlone) {
			if (kind.ochre == null)
				return;
			MineralCrustBlock ochre = ModPockets.ochres().get(kind.ochre).get();
			BlockState crust = null;
			for (Direction side : Direction.values()) {
				if (chance(STAIN + 0x10 * side.ordinal(), pos.getX(), pos.getY(), pos.getZ()) > 0.7)
					continue;
				BlockState behind = level.getBlockState(pos.relative(side));
				if (!(onVeinAlone ? veined(behind) : ground(behind)))
					continue;
				BlockState more = ochre.on(level, pos, crust == null ? level.getBlockState(pos) : crust, side);
				crust = more != null ? more : crust;
			}
			if (crust != null)
				level.setBlock(pos, crust, QUIETLY);
		}

		/** A crust of small crystals in an empty block, on whichever side has the rock for it. */
		boolean sprout(WorldGenLevel level, BlockPos pos, boolean onVeinAlone) {
			for (Direction side : Direction.values()) {
				BlockPos rock = pos.relative(side);
				BlockState behind = level.getBlockState(rock);
				if (!(onVeinAlone ? veined(behind) : ground(behind)) || !behind.isFaceSturdy(level, rock, side.getOpposite()))
					continue;
				level.setBlock(pos, ModPockets.cluster(kind).defaultBlockState()
					.setValue(CrystalClusterBlock.FACING, side.getOpposite()), QUIETLY);
				return true;
			}
			return false;
		}

		/** Loose crystals in an empty block, if there is natural ground under it to lie on. */
		boolean drop(WorldGenLevel level, BlockPos pos, int pieces) {
			BlockPos below = pos.below();
			BlockState floor = level.getBlockState(below);
			if (!level.isEmptyBlock(pos) || !ground(floor) || !floor.isFaceSturdy(level, below, Direction.UP))
				return false;
			level.setBlock(pos, ModPockets.loose(kind).defaultBlockState().setValue(LooseCrystalBlock.PIECES, pieces)
				.setValue(LooseCrystalBlock.FACING, Direction.from2DDataValue((int) (chance(SPILL, pos.getX(), pos.getY(), pos.getZ()) * 4))),
				QUIETLY);
			return true;
		}
	}

	/** Whether a block is the ground as it lay: rock, ore or soil, and nothing anybody built. */
	static boolean ground(BlockState state) {
		return Rocks.host(state) != null || state.is(BlockTags.DIRT) || state.is(Tags.Blocks.ORES)
			|| state.is(ModTags.Blocks.LOOSE_FLINT_GROUND) || state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES);
	}

	/** Whether the vein may take a block's place: the ground, and what fluid lies in it, but never the air of a cave. */
	private static boolean takes(BlockState state) {
		return ground(state) || state.liquid();
	}

	private static BoundingBox round(BlockPos middle, int sideways, int down, int up) {
		return new BoundingBox(middle.getX() - sideways, middle.getY() - down, middle.getZ() - sideways, middle.getX() + sideways,
			middle.getY() + up, middle.getZ() + sideways);
	}

	/**
	 * Crystals the weather broke off the outcrop and the rain carried downhill: a few of the {@link LooseCrystalBlock}s of
	 * one line of them, thicker toward the outcrop.
	 */
	public static class Trail extends Piece {
		/** Three numbers each: where one lies, and how many pieces are in it. */
		private final int[] crumbs;

		Trail(PocketKind kind, long seed, int[] crumbs, int low, int high) {
			super(ModPockets.TRAIL.get(), kind, seed, box(crumbs, low, high));
			this.crumbs = crumbs;
		}

		public Trail(CompoundTag tag) {
			super(ModPockets.TRAIL.get(), tag);
			crumbs = tag.getIntArray("Crumbs");
		}

		private static BoundingBox box(int[] crumbs, int low, int high) {
			int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
			for (int n = 0; n < crumbs.length; n += 3) {
				minX = Math.min(minX, crumbs[n]);
				maxX = Math.max(maxX, crumbs[n]);
				minZ = Math.min(minZ, crumbs[n + 1]);
				maxZ = Math.max(maxZ, crumbs[n + 1]);
			}
			return new BoundingBox(minX, low, minZ, maxX, high, maxZ);
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
			super.addAdditionalSaveData(context, tag);
			tag.putIntArray("Crumbs", crumbs);
		}

		int[] crumbs() {
			return crumbs;
		}

		@Override
		void lay(WorldGenLevel level, BoundingBox box) {
			for (int n = 0; n < crumbs.length; n += 3) {
				int x = crumbs[n], z = crumbs[n + 1];
				if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ())
					continue;
				drop(level, new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z), crumbs[n + 2]);
			}
		}
	}

	/**
	 * Where the vein comes to the surface, over its pocket's thread: a jagged fin of white quartz along the vein's strike,
	 * a craggy neck of tuff for calaverite, stepped ledges for barite's red sandstone and celestine's limestone, and round
	 * arsenopyrite's a patch of ground too full of arsenic for anything to grow on. It is veined with ore, stained by what
	 * that rusts to, and has crystals lying round its foot.
	 */
	public static class Outcrop extends Piece {
		/** How far from its middle anything of it lies, how deep its root goes and how tall it can stand. */
		private static final int REACH = 9, ROOT = 5, TALLEST = 9;

		private final BlockPos middle;
		private final double strike;
		/** A quartz fin's size: how far it runs each way, how tall it gets, and where its lower rib stands beside it. */
		private final double length, peak, beside, along;

		Outcrop(PocketKind kind, long seed, BlockPos middle, double strike) {
			super(ModPockets.OUTCROP.get(), kind, seed, round(middle, REACH, ROOT + 6, TALLEST + 6));
			this.middle = middle;
			this.strike = strike;
			double[] fin = fin(kind, seed);
			length = fin[0];
			peak = fin[1];
			beside = fin[2];
			along = fin[3];
		}

		public Outcrop(CompoundTag tag) {
			super(ModPockets.OUTCROP.get(), tag);
			middle = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
			strike = tag.getDouble("Strike");
			double[] fin = fin(kind, seed);
			length = fin[0];
			peak = fin[1];
			beside = fin[2];
			along = fin[3];
		}

		private static double[] fin(PocketKind kind, long seed) {
			Hash.Dice dice = new Hash.Dice(seed ^ SHAPE);
			boolean low = kind == PocketKind.ARSENOPYRITE;
			return new double[] { low ? 2.8 : dice.range(3.9, 5.0), low ? 1.9 : dice.range(3.2, 4.8),
				dice.range(2.4, 3.3) * (dice.unit() < 0.5 ? -1 : 1), dice.range(-1.8, 1.8) };
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
			super.addAdditionalSaveData(context, tag);
			tag.putInt("X", middle.getX());
			tag.putInt("Y", middle.getY());
			tag.putInt("Z", middle.getZ());
			tag.putDouble("Strike", strike);
		}

		BlockPos middle() {
			return middle;
		}

		@Override
		void lay(WorldGenLevel level, BoundingBox box) {
			int minX = Math.max(box.minX(), middle.getX() - REACH), maxX = Math.min(box.maxX(), middle.getX() + REACH);
			int minZ = Math.max(box.minZ(), middle.getZ() - REACH), maxZ = Math.min(box.maxZ(), middle.getZ() + REACH);
			for (int x = minX; x <= maxX; x++)
				for (int z = minZ; z <= maxZ; z++)
					column(level, x, z);
			for (int x = minX; x <= maxX; x++)
				for (int z = minZ; z <= maxZ; z++)
					faces(level, x, z);
		}

		/** The top of the ground as it was before anything grew or was built on it, as the first block over it. */
		private static int ground(WorldGenLevel level, int x, int z) {
			return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
		}

		private void column(WorldGenLevel level, int x, int z) {
			int ground = ground(level, x, z);
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, ground - 1, z);
			BlockState top = level.getBlockState(pos);
			if (Math.abs(ground - middle.getY()) > 7 || top.liquid() || level.getBlockState(pos.move(Direction.UP)).liquid())
				return;
			double dx = x - middle.getX(), dz = z - middle.getZ(), cos = Math.cos(strike), sin = Math.sin(strike);
			double u = dx * cos + dz * sin, w = dz * cos - dx * sin;
			boolean any = false;
			for (int up = TALLEST; up >= -ROOT; up--) {
				if (!stands(u, w, x, z, Math.max(0, up)))
					continue;
				any = true;
				pos.set(x, ground + up, z);
				BlockState old = level.getBlockState(pos);
				if (up < 0 ? takes(old) : level.isEmptyBlock(pos) || old.canBeReplaced())
					level.setBlock(pos, vein(x, ground + up, z, 0.3, chance(JAG, x, up, z) < 0.6), QUIETLY);
			}
			if (any)
				return;
			double far = Math.hypot(dx, dz) * (1 + 0.2 * Hash.noise(seed ^ SHAPE, x, z, 3));
			if (kind == PocketKind.ARSENOPYRITE && far < 6.4 && top.is(BlockTags.DIRT))
				level.setBlock(pos.set(x, ground - 1, z), chance(SCREE, x, 0, z) < 0.3 ? Blocks.GRAVEL.defaultBlockState()
					: Blocks.COARSE_DIRT.defaultBlockState(), QUIETLY);
			// blocks that came down off it, half sunk in the ground
			if (far > 2.6 && far < 7 && chance(SCREE, x, 1, z) < 0.045 && PocketPieces.ground(top)) {
				boolean on = chance(SCREE, x, 2, z) < 0.35;
				pos.set(x, on ? ground : ground - 1, z);
				if (!on || level.isEmptyBlock(pos))
					level.setBlock(pos, vein(x, pos.getY(), z, 0.25, true), QUIETLY);
			}
		}

		/** Whether a block of it stands so far along the strike, across it and over the ground. */
		private boolean stands(double u, double w, int x, int z, int up) {
			return switch (kind.rock) {
				case TUFF -> up < neck(u, w, x, z);
				case RED_SANDSTONE, LIMESTONE -> ledge(u, w, up);
				default -> up < fin(u, w, x, z, length, peak, 0)
					|| up < fin(u - along, w - beside, x, z, length * 0.62, peak * 0.5, 30);
			};
		}

		/** How tall a wall of the vein stands where it weathered slower than the rock round it: broken along its top. */
		private double fin(double u, double w, int x, int z, double length, double peak, int which) {
			double end = Math.abs(u) / length;
			if (end >= 1)
				return 0;
			double across = Math.abs(w - 0.9 * Hash.noise(seed ^ SHAPE, u, which, 0, 3.5)), thick = 0.65 + 0.6 * (1 - end);
			if (across > thick)
				return 0;
			return Math.max(1, (1 - Math.pow(end, 1.5)) * peak * (1 - 0.45 * across / thick) + 2.2 * chance(JAG, x, which, z) - 1.1);
		}

		/** How tall the neck of a small volcano's throat stands, in broken steps up to its middle. */
		private double neck(double u, double w, int x, int z) {
			double far = Math.hypot(u, w * 1.15) * (1 + 0.28 * Hash.noise(seed ^ SHAPE, x, z, 2.4));
			double tall = far < 1.2 ? 7.2 : far < 2.1 ? 5 : far < 3 ? 2.6 : far < 3.7 ? 1 : 0;
			return tall == 0 ? 0 : Math.max(1, tall + 2.4 * chance(JAG, x, 0, z) - 1.2);
		}

		/** Whether a bed of layered rock comes out at a height: each a little shorter than the one under it and set back. */
		private boolean ledge(double u, double w, int up) {
			if (up > 3)
				return false;
			double rough = Hash.noise(seed ^ SHAPE, u, 20 * up, w, 2.2);
			return Math.abs(u) < 5 - 1.05 * up + 1.3 * rough && Math.abs(w - 0.55 * up) < 2.5 - 0.5 * up + 0.9 * rough;
		}

		/** What is on the faces of a column of it and at its foot: stains, a few crystals still growing, and loose ones. */
		private void faces(WorldGenLevel level, int x, int z) {
			int ground = ground(level, x, z);
			if (Math.abs(ground - middle.getY()) > 7)
				return;
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int up = 0; up <= TALLEST; up++) {
				pos.set(x, ground + up, z);
				if (!level.isEmptyBlock(pos))
					continue;
				double grow = chance(GROW, x, up, z);
				if (grow < 0.09)
					sprout(level, pos.immutable(), true);
				else if (grow < 0.62)
					stain(level, pos.immutable(), true);
			}
			double far = Math.hypot(x - middle.getX(), z - middle.getZ());
			if (far < REACH && chance(SPILL, x, 9, z) < 0.2 * (1 - far / (REACH + 2))) {
				double many = chance(SPILL, x, 10, z);
				drop(level, new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z), many < 0.4 ? 1 : many < 0.75 ? 2 : 3);
			}
		}
	}

	/**
	 * A thread of the vein through the rock: from the outcrop down to the pocket, its ore richer the nearer the pocket is,
	 * or a short one off the pocket's side for a cave to cut. Where one meets a cave its rock is stained.
	 */
	public static class Thread extends Piece {
		private final Vec3[] bends;
		/** How thick it is at each end, as radii, and how much of it is ore there. */
		private final double from, to, poor, rich;
		private volatile Vein vein;

		Thread(PocketKind kind, long seed, Vec3[] bends, double from, double to, double poor, double rich) {
			super(ModPockets.THREAD.get(), kind, seed, new BoundingBox(BlockPos.containing(bends[0])));
			this.bends = bends;
			this.from = from;
			this.to = to;
			this.poor = poor;
			this.rich = rich;
			vein().blocks.keySet().forEach((long at) -> boundingBox.encapsulate(BlockPos.of(at)));
			boundingBox = boundingBox.inflatedBy(1);
		}

		public Thread(CompoundTag tag) {
			super(ModPockets.THREAD.get(), tag);
			ListTag numbers = tag.getList("Bends", Tag.TAG_DOUBLE);
			bends = new Vec3[4];
			for (int n = 0; n < 4; n++)
				bends[n] = new Vec3(numbers.getDouble(3 * n), numbers.getDouble(3 * n + 1), numbers.getDouble(3 * n + 2));
			from = tag.getDouble("From");
			to = tag.getDouble("To");
			poor = tag.getDouble("Poor");
			rich = tag.getDouble("Rich");
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
			super.addAdditionalSaveData(context, tag);
			ListTag numbers = new ListTag();
			for (Vec3 bend : bends) {
				numbers.add(DoubleTag.valueOf(bend.x));
				numbers.add(DoubleTag.valueOf(bend.y));
				numbers.add(DoubleTag.valueOf(bend.z));
			}
			tag.put("Bends", numbers);
			tag.putDouble("From", from);
			tag.putDouble("To", to);
			tag.putDouble("Poor", poor);
			tag.putDouble("Rich", rich);
		}

		Vein vein() {
			Vein worked = vein;
			if (worked == null)
				vein = worked = new Vein(seed, bends, from, to);
			return worked;
		}

		@Override
		void lay(WorldGenLevel level, BoundingBox box) {
			Vein vein = vein();
			List<BlockPos> open = new ArrayList<>();
			vein.blocks.long2FloatEntrySet().fastForEach(entry -> {
				BlockPos pos = BlockPos.of(entry.getLongKey());
				for (Direction side : Direction.values()) {
					BlockPos next = pos.relative(side);
					if (box.isInside(next) && !vein.has(next))
						open.add(next);
				}
				if (!box.isInside(pos) || !takes(level.getBlockState(pos)))
					return;
				double ore = poor + (rich - poor) * entry.getFloatValue();
				level.setBlock(pos, vein(pos.getX(), pos.getY(), pos.getZ(), ore, ore < 0.24), QUIETLY);
			});
			for (BlockPos pos : open)
				if (level.isEmptyBlock(pos)) {
					double grow = chance(GROW, pos.getX(), pos.getY(), pos.getZ());
					if (grow < 0.12)
						sprout(level, pos, true);
					else if (grow < 0.75)
						stain(level, pos, true);
				}
		}
	}

	/** The pocket, and what is to be seen of it in the caves about it. */
	public static class Cavity extends Piece {
		/** How far from its middle there are clues to it in caves, stains and loose crystals; further for one no trail leads to. */
		static final int CLUES = 20, DEEP_CLUES = 30;
		/** How near there are crusts of crystals too. */
		private static final int SPROUTS = 11;

		private final BlockPos middle;
		private final double strike;
		/** Which way its thread comes in from, along x and z. */
		private final double fromX, fromZ;
		private volatile Hollow hollow;
		private volatile Lining lining;

		Cavity(PocketKind kind, long seed, BlockPos middle, double strike, double fromX, double fromZ, int clues) {
			super(ModPockets.CAVITY.get(), kind, seed, round(middle, clues, clues - 4, clues));
			this.middle = middle;
			this.strike = strike;
			this.fromX = fromX;
			this.fromZ = fromZ;
		}

		public Cavity(CompoundTag tag) {
			super(ModPockets.CAVITY.get(), tag);
			middle = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
			strike = tag.getDouble("Strike");
			fromX = tag.getDouble("FromX");
			fromZ = tag.getDouble("FromZ");
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
			super.addAdditionalSaveData(context, tag);
			tag.putInt("X", middle.getX());
			tag.putInt("Y", middle.getY());
			tag.putInt("Z", middle.getZ());
			tag.putDouble("Strike", strike);
			tag.putDouble("FromX", fromX);
			tag.putDouble("FromZ", fromZ);
		}

		BlockPos middle() {
			return middle;
		}

		Hollow hollow() {
			Hollow worked = hollow;
			if (worked == null)
				hollow = worked = new Hollow(kind, seed, strike);
			return worked;
		}

		Hollow.Entry entry() {
			return hollow().entry(fromX, fromZ);
		}

		Lining lining() {
			Lining worked = lining;
			if (worked == null)
				lining = worked = new Lining(hollow(), entry());
			return worked;
		}

		/** How many blocks out from the pocket's room a block is ({@link Hollow#out(int, int, int)}). */
		int out(BlockPos pos) {
			return hollow().out(pos.getX() - middle.getX(), pos.getY() - middle.getY(), pos.getZ() - middle.getZ());
		}

		@Override
		void lay(WorldGenLevel level, BoundingBox box) {
			Hollow hollow = hollow();
			Lining lining = lining();
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int at = 0; at < Hollow.blocks(); at++) {
				if (hollow.out(at) > Hollow.SHELL)
					continue;
				pos.set(middle.getX() + Hollow.x(at), middle.getY() + Hollow.y(at), middle.getZ() + Hollow.z(at));
				if (!box.isInside(pos))
					continue;
				BlockState old = level.getBlockState(pos);
				if (old.is(BlockTags.FEATURES_CANNOT_REPLACE) || old.hasBlockEntity())
					continue;
				BlockState state = hollow.out(at) == 0 ? lining.inside(at) : lining.wall(at);
				// the ragged outside is rock in rock, and hangs in no cave
				if (state != null && (hollow.out(at) < 2 || takes(old)))
					level.setBlock(pos, state, QUIETLY);
			}
			clues(level, box);
		}

		private void clues(WorldGenLevel level, BoundingBox box) {
			int minX = Math.max(box.minX(), boundingBox.minX()), maxX = Math.min(box.maxX(), boundingBox.maxX());
			int minZ = Math.max(box.minZ(), boundingBox.minZ()), maxZ = Math.min(box.maxZ(), boundingBox.maxZ());
			int minY = Math.max(level.getMinBuildHeight() + 1, boundingBox.minY());
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int x = minX; x <= maxX; x++)
				for (int z = minZ; z <= maxZ; z++) {
					int maxY = Math.min(boundingBox.maxY(), level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 4);
					for (int y = minY; y <= maxY; y++)
						if (level.isEmptyBlock(pos.set(x, y, z)))
							clue(level, pos.immutable());
				}
		}

		/** What an empty block of a cave near by holds, if anything. */
		private void clue(WorldGenLevel level, BlockPos pos) {
			double far = Math.sqrt(pos.distSqr(middle)), reach = boundingBox.getXSpan() / 2;
			if (far > reach || out(pos) < 2)
				return;
			double grow = chance(GROW, pos.getX(), pos.getY(), pos.getZ());
			if (grow < 0.02 + 0.09 * (1 - far / reach) && drop(level, pos, grow < 0.03 ? 2 : 1))
				return;
			if (far < SPROUTS && grow > 0.96 && sprout(level, pos, false))
				return;
			if (Hash.noise(seed ^ STAIN, pos.getX(), pos.getY(), pos.getZ(), 4.5) > 0.22 + 0.4 * far / reach)
				stain(level, pos, false);
		}
	}
}
