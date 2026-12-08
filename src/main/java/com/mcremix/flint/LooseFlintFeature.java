package com.mcremix.flint;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.registry.ModTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Flint lying loose on cave floors near the surface (0.108.0, Taran's ask), so the first flint can come from the first
 * cave as well as from gravel. Its placed feature puts the origin on the ground (the heightmap under any water), a few
 * columns a chunk; each column is looked down for cave floors, which count in full down to {@link #FULL_DEPTH} blocks
 * under the ground and fewer and fewer below that, to none past {@link #DEEPEST}. One floor is picked and a cube or two
 * of flint laid on it, with up to two more round it. It is measured from the ground above, not from a height, so a cave
 * under a mountain and a cave under a beach are alike, and so are the pack's caves with and without Esoterra: Depths,
 * whose Upper Caves are those caves. A floor is stone or gravel ({@code #esoterra_core:loose_flint_ground}; since
 * 0.108.2, Taran: "only generate on top of stone or gravel", so no dirt, sand or ore) with a solid top and air or still
 * water above it, so nothing lands in a mineshaft's planks, a dungeon or a stronghold.
 */
public class LooseFlintFeature extends Feature<NoneFeatureConfiguration> {
	/** No closer to the ground than this: a floor with at least a few blocks of roof over it. */
	public static final int SHALLOWEST = 4;
	/** Floors down to here count in full. */
	public static final int FULL_DEPTH = 16;
	/** Below {@link #FULL_DEPTH} they count less and less, and below this not at all. */
	public static final int DEEPEST = 32;
	/** How far round the first floor the rest of a group may lie. */
	public static final int SPREAD = 2;

	public LooseFlintFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		RandomSource random = context.random();
		List<BlockPos> floors = new ArrayList<>();
		for (BlockPos floor : floors(level, context.origin()))
			if (random.nextFloat() < share(context.origin().getY() - floor.getY()))
				floors.add(floor);
		if (floors.isEmpty())
			return false;

		BlockPos first = floors.get(random.nextInt(floors.size()));
		lay(level, first, random.nextInt(3) == 0 ? 2 : 1, random);
		// a few more round it, as flint weathered out of one band of rock lies in groups
		int more = random.nextInt(3);
		for (int i = 0; i < more; i++) {
			BlockPos near = first.offset(random.nextInt(2 * SPREAD + 1) - SPREAD, 0,
				random.nextInt(2 * SPREAD + 1) - SPREAD);
			for (int dy = 1; dy >= -1; dy--) {
				BlockPos at = near.above(dy);
				if (liesOn(level, at)) {
					lay(level, at, random.nextInt(4) == 0 ? 2 : 1, random);
					break;
				}
			}
		}
		return true;
	}

	/**
	 * Every cave floor in the column under {@code ground} (the first open block above the ground) from
	 * {@link #SHALLOWEST} to {@link #DEEPEST} blocks down, highest first: the open block flint would lie in.
	 */
	public static List<BlockPos> floors(LevelReader level, BlockPos ground) {
		List<BlockPos> out = new ArrayList<>();
		BlockPos.MutableBlockPos pos = ground.mutable();
		for (int depth = SHALLOWEST; depth <= DEEPEST; depth++) {
			pos.setY(ground.getY() - depth);
			if (pos.getY() <= level.getMinBuildHeight())
				break;
			if (liesOn(level, pos))
				out.add(pos.immutable());
		}
		return out;
	}

	/** The share of the floors this far under the ground that get flint: all to {@link #FULL_DEPTH}, then fewer. */
	public static float share(int depth) {
		if (depth < SHALLOWEST || depth > DEEPEST)
			return 0;
		if (depth <= FULL_DEPTH)
			return 1;
		return (float) (DEEPEST + 1 - depth) / (DEEPEST + 1 - FULL_DEPTH);
	}

	/** Whether loose flint can lie at {@code pos}: open (air or still water) over stone or gravel with a solid top. */
	public static boolean liesOn(LevelReader level, BlockPos pos) {
		BlockState here = level.getBlockState(pos);
		if (!here.isAir() && !(here.is(Blocks.WATER) && here.getFluidState().isSource()))
			return false;
		BlockPos below = pos.below();
		BlockState ground = level.getBlockState(below);
		return ground.is(ModTags.Blocks.LOOSE_FLINT_GROUND) && ground.isFaceSturdy(level, below, Direction.UP);
	}

	private static void lay(WorldGenLevel level, BlockPos pos, int pieces, RandomSource random) {
		BlockState here = level.getBlockState(pos);
		BlockState flint = FlintTools.LOOSE_FLINT.get().defaultBlockState()
			.setValue(LooseFlintBlock.PIECES, pieces)
			.setValue(LooseFlintBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
			.setValue(LooseFlintBlock.WATERLOGGED, here.is(Blocks.WATER));
		level.setBlock(pos, flint, Block.UPDATE_CLIENTS);
	}
}
