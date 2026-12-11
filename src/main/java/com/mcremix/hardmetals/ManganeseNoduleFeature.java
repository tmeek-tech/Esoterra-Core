package com.mcremix.hardmetals;

import com.mcremix.registry.ModHardMetals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Manganese nodules on the floors of the deep oceans (0.127.0, card 58's pick: deep ocean floors only). The placed
 * feature, for the {@code #minecraft:is_deep_ocean} biomes alone, puts the origin on the sea floor (the heightmap under
 * the water) a few times a chunk; each lays a patch of nodules round it, as they lie in fields on the abyssal plains.
 * A floor counts with at least {@link #MIN_WATER} blocks of still water over it, so none lie up the slopes of an island
 * or in a ravine's mouth where a deep ocean meets the shore.
 */
public class ManganeseNoduleFeature extends Feature<NoneFeatureConfiguration> {
	/** Blocks of water a floor needs over it. */
	public static final int MIN_WATER = 12;
	/** How far round the first nodule the rest of a patch may lie. */
	public static final int SPREAD = 3;

	public ManganeseNoduleFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		RandomSource random = context.random();
		BlockPos origin = context.origin();
		if (!liesOn(level, origin) || !deepEnough(level, origin))
			return false;
		lay(level, origin, 1 + random.nextInt(3), random);
		int more = 2 + random.nextInt(4);
		for (int i = 0; i < more; i++) {
			BlockPos near = origin.offset(random.nextInt(2 * SPREAD + 1) - SPREAD, 0,
				random.nextInt(2 * SPREAD + 1) - SPREAD);
			for (int dy = 2; dy >= -2; dy--) {
				BlockPos at = near.above(dy);
				if (liesOn(level, at)) {
					lay(level, at, random.nextInt(3) == 0 ? 2 : 1, random);
					break;
				}
			}
		}
		return true;
	}

	/** Whether a nodule can lie at {@code pos}: still water over a solid floor. */
	public static boolean liesOn(BlockGetter level, BlockPos pos) {
		BlockState here = level.getBlockState(pos);
		if (!here.is(Blocks.WATER) || !here.getFluidState().isSource())
			return false;
		BlockPos below = pos.below();
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	/** Whether there are {@link #MIN_WATER} blocks of water over {@code pos}, it included. */
	public static boolean deepEnough(BlockGetter level, BlockPos pos) {
		for (int dy = 0; dy < MIN_WATER; dy++)
			if (!level.getBlockState(pos.above(dy)).is(Blocks.WATER))
				return false;
		return true;
	}

	private static void lay(WorldGenLevel level, BlockPos pos, int pieces, RandomSource random) {
		BlockState nodules = ModHardMetals.MANGANESE_NODULE.get().defaultBlockState()
			.setValue(ManganeseNoduleBlock.PIECES, pieces)
			.setValue(ManganeseNoduleBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
			.setValue(ManganeseNoduleBlock.WATERLOGGED, true);
		level.setBlock(pos, nodules, Block.UPDATE_CLIENTS);
	}
}
