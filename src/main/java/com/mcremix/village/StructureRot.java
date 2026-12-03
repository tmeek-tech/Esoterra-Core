package com.mcremix.village;

import java.util.List;

import com.mcremix.McRemix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * Rot in the timber of structures left a long time in the damp (0.92.0, Taran: "Use the rotted wood blocks for
 * shipwrecks, in strongholds, and in abandoned mineshafts"). As each chunk of one is placed
 * ({@code StructureStartMixin}), some of the wood its pieces set there rots into {@link RottedWood}: most of a
 * shipwreck's, a good part of a mineshaft's props, planking and the pillars under it ({@link #below}), some of a
 * stronghold's doors, floors and library, by the structure tags {@code esoterra_core:rots/most}, {@code esoterra_core:rots/some}
 * and {@code esoterra_core:rots/little}, which a pack can add its own structures to. Wood standing in water (waterlogged) rots
 * more, and rot comes in patches, as in a ruin ({@link Rot}). Every roll is seeded by the world and the block's place
 * (a door's by its lower half's), so a structure rots the same whichever chunk is placed first.
 */
public final class StructureRot {
	public static final TagKey<Structure> MOST = tag("rots/most"), SOME = tag("rots/some"), LITTLE = tag("rots/little");
	/** The share of the wood that rots in each, before the wet and the patches. */
	public static final float MOST_SHARE = 0.7f, SOME_SHARE = 0.45f, LITTLE_SHARE = 0.3f;
	/** How much likelier wood standing in water (waterlogged) is to have rotted. */
	public static final float WET = 1.3f;
	/** How far a patch can move a block's odds either way. */
	private static final float PATCHES = 0.5f;
	private static final long ROT = 0x6A09E667F3BCC908L, PATCH = 0xBB67AE8584CAA73BL;
	/**
	 * Rotted wood is set as it stood, its neighbours left alone: a door's sound half would otherwise fall away from the
	 * rotted one (under {@code /place}; world generation updates no neighbours).
	 */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** How far under a mineshaft corridor's box the deepest log of a pillar propping its floor can stand. */
	public static final int CORRIDOR_PILLARS = 21;

	private StructureRot() {}

	private static TagKey<Structure> tag(String path) {
		return TagKey.create(Registries.STRUCTURE, McRemix.asResource(path));
	}

	/** The share of a structure's wood that rots, 0 for one that does not rot. */
	public static float share(Holder<Structure> structure) {
		return structure.is(MOST) ? MOST_SHARE : structure.is(SOME) ? SOME_SHARE : structure.is(LITTLE) ? LITTLE_SHARE : 0;
	}

	/** Rots the wood {@code structure}'s pieces have just set in {@code chunk}, if it is one that rots. */
	public static void apply(WorldGenLevel level, Structure structure, List<StructurePiece> pieces, BoundingBox chunk) {
		if (pieces.isEmpty())
			return;
		Registry<Structure> structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
		float share = structures.getResourceKey(structure).flatMap(structures::getHolder).map(StructureRot::share)
			.orElse(0f);
		if (share <= 0)
			return;
		for (StructurePiece piece : pieces) {
			BoundingBox box = piece.getBoundingBox();
			if (box.intersects(chunk))
				rot(level, new BoundingBox(Math.max(box.minX(), chunk.minX()),
					Math.max(box.minY() - below(piece), chunk.minY()), Math.max(box.minZ(), chunk.minZ()),
					Math.min(box.maxX(), chunk.maxX()), Math.min(box.maxY(), chunk.maxY()),
					Math.min(box.maxZ(), chunk.maxZ())), share);
		}
	}

	/**
	 * How far under its box a piece sets wood: mineshaft corridors and crossings lay floor planks a block under their
	 * boxes where they cross a cave, and a corridor props its floor on log pillars up to 20 blocks further down, to the
	 * cave's floor. Any other wood that deep under a mineshaft is as old and as damp.
	 */
	public static int below(StructurePiece piece) {
		StructurePieceType type = piece.getType();
		return type == StructurePieceType.MINE_SHAFT_CORRIDOR ? CORRIDOR_PILLARS
			: type == StructurePieceType.MINE_SHAFT_CROSSING ? 1 : 0;
	}

	/** Rots {@code share} of the wood in {@code area}, give or take the wet and the patches. */
	public static void rot(WorldGenLevel level, BoundingBox area, float share) {
		long seed = level.getSeed();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = area.minX(); x <= area.maxX(); x++)
			for (int z = area.minZ(); z <= area.maxZ(); z++)
				for (int y = area.minY(); y <= area.maxY(); y++) {
					BlockState state = level.getBlockState(pos.set(x, y, z));
					BlockState rotted = RottedWood.rotted(state);
					if (rotted == null)
						continue;
					if (!(state.getBlock() instanceof DoorBlock)) {
						if (rots(pos, !state.getFluidState().isEmpty(), share, seed))
							level.setBlock(pos, rotted, QUIET);
						continue;
					}
					// a door rots whole, as its lower half goes, whichever half is met first
					boolean upper = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
					BlockPos other = upper ? pos.below() : pos.above();
					if (!rots(upper ? other : pos, false, share, seed))
						continue;
					level.setBlock(pos, rotted, QUIET);
					BlockState half = level.getBlockState(other);
					if (half.is(state.getBlock()) && half.getValue(DoorBlock.HALF) != state.getValue(DoorBlock.HALF))
						level.setBlock(other, RottedWood.rotted(half), QUIET);
				}
	}

	/**
	 * Whether the wood at {@code pos} has rotted: {@code share} of it, likelier in the wet, in patches. A door goes by its
	 * lower half's place, and is never wet.
	 */
	public static boolean rots(BlockPos pos, boolean wet, float share, long seed) {
		long layer = Math.floorDiv(pos.getY(), 3) * 0x9E3779B97F4A7C15L;
		float patch = Collapse.noise(seed ^ PATCH ^ layer, pos.getX(), pos.getZ(), 3) - 0.5f;
		float odds = Mth.clamp(share * (wet ? WET : 1) + patch * PATCHES, 0, 1);
		return Collapse.roll(pos, ROT ^ seed).nextFloat() < odds;
	}
}
