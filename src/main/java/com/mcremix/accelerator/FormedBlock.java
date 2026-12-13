package com.mcremix.accelerator;

import javax.annotation.Nullable;

import com.mcremix.assembly.Blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block of one of the cyclotron's formed multiblocks (0.135.0): the magnet, an RF cavity, the ion injector or the
 * target station. Each is a {@link Footprint} of parts, one of them its heart, which holds what it holds and does its
 * sums ({@link FormedHeart}); the rest hand on to the heart whatever is asked of them.
 */
public interface FormedBlock {
	Footprint footprint();

	/** The part that holds what the multiblock holds. */
	int heart();

	/** Which part a block of it is. */
	int part(BlockState state);

	Direction facing(BlockState state);

	/** What a block of it was built from, and comes apart into. */
	Blueprint blueprint(BlockState state);

	/** The multiblock's lowest north-west corner, from one of its blocks. */
	default BlockPos origin(BlockPos pos, BlockState state) {
		return footprint().origin(pos, part(state), facing(state));
	}

	/** Its heart's place, from one of its blocks. */
	default BlockPos heartPos(BlockPos pos, BlockState state) {
		Direction facing = facing(state);
		return origin(pos, state).offset(footprint().offset(heart(), facing));
	}

	/** The heart of the formed multiblock a block at {@code pos} belongs to, or null if it is none's, or its heart is
	 * gone. */
	@Nullable
	static FormedHeart heartOf(BlockGetter level, BlockPos pos) {
		BlockPos heart = heartPosOf(level, pos);
		return heart != null && level.getBlockEntity(heart) instanceof FormedHeart found ? found : null;
	}

	/** Where the heart of the formed multiblock a block at {@code pos} belongs to is, or null if it is none's. */
	@Nullable
	static BlockPos heartPosOf(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof FormedBlock formed ? formed.heartPos(pos, state) : null;
	}
}
