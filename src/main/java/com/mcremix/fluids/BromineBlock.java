package com.mcremix.fluids;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;

/**
 * Bromine standing in the world, poured from a bucket or a flask, or spilt from a pipe or tank that gave way (0.123.0;
 * card 33's pick). Bromine boils at 59 °C and evaporates fast even cold, so it doesn't stay: every second it fumes off
 * a share of itself as a heavy red-brown cloud ({@link BromineCloud}), and a source block is gone after
 * {@link #FUMES} of them, a bucket's worth of vapour in all. Bromine runs as thin as water, so a spill spreads wide, and
 * what ran off fumes too, a little a block, thickening the cloud over the spill (the wider it runs, the faster it
 * goes off) but starting none of its own: a spill makes one cloud, over where it was poured.
 */
public class BromineBlock extends LiquidBlock {
	/** Ticks between fumes. */
	public static final int FUME_EVERY = 20;
	/** Fumes before a source block has evaporated: about a quarter of a minute. */
	public static final int FUMES = 16;
	/** mB of vapour a source block fumes each time, a bucket over its {@link #FUMES}. */
	public static final int SOURCE_FUME = 1000 / FUMES;
	/** mB of vapour each block of bromine running off it adds to the cloud close by, each time. */
	public static final int FLOWING_FUME = 2;

	public BromineBlock(Supplier<? extends FlowingFluid> fluid, Properties properties) {
		super(fluid, properties);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		if (!level.isClientSide && !oldState.is(this))
			level.scheduleTick(pos, this, FUME_EVERY);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		boolean source = state.getFluidState().isSource();
		Vec3 at = Vec3.atBottomCenterOf(pos).add(0, 0.3, 0);
		if (!source)
			BromineCloud.thicken(level, at, FLOWING_FUME);
		else {
			BromineCloud.release(level, at, SOURCE_FUME);
			if (random.nextInt(3) == 0)
				level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.15f,
					1.6f + random.nextFloat() * 0.3f);
		}
		// a source counts its fumes; a block has no room for a count, so it is kept here, and starts again after a
		// reload, which only lets a spill fume a little longer
		int fumed = COUNTS.get(level, pos) + 1;
		if (source && fumed >= FUMES) {
			COUNTS.remove(level, pos);
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			return;
		}
		COUNTS.put(level, pos, fumed);
		level.scheduleTick(pos, this, FUME_EVERY);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!newState.is(this))
			COUNTS.remove(level, pos);
		super.onRemove(state, level, pos, newState, isMoving);
	}

	/** How many times each standing block of bromine has fumed, by level and place; forgotten when it goes. */
	private static final Counts COUNTS = new Counts();

	private static final class Counts {
		private final java.util.Map<Level, java.util.Map<BlockPos, Integer>> byLevel = new java.util.WeakHashMap<>();

		int get(Level level, BlockPos pos) {
			java.util.Map<BlockPos, Integer> counts = byLevel.get(level);
			return counts == null ? 0 : counts.getOrDefault(pos, 0);
		}

		void put(Level level, BlockPos pos, int count) {
			byLevel.computeIfAbsent(level, l -> new java.util.HashMap<>()).put(pos.immutable(), count);
		}

		void remove(Level level, BlockPos pos) {
			java.util.Map<BlockPos, Integer> counts = byLevel.get(level);
			if (counts != null)
				counts.remove(pos);
		}
	}
}
