package com.mcremix.accelerator;

import javax.annotation.Nullable;

import com.mcremix.registry.ModAccelerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The beam's way from a cyclotron's magnet to its target station (0.135.0, card 144's pick): out of the magnet's front
 * port along Beam Pipes, Quadrupole Magnets and round Bending Magnets, level all the way, into a target station's back.
 * Any length up to {@link #LONGEST} blocks, but a beam left to itself spreads: more than {@link #MOST_UNFOCUSED} blocks
 * on end with no quadrupole between and it is lost against the pipe's walls.
 */
public final class Beamline {
	/** The most blocks of beamline there can be, and on end without a quadrupole. */
	public static final int LONGEST = 64, MOST_UNFOCUSED = 4;

	public enum Problem {
		/** It reaches a target station. */
		NONE,
		/** Nothing stands before the magnet's port. */
		NOTHING,
		/** It ends somewhere that is no target station's back, or goes into a block crosswise. */
		STOPPED,
		/** It runs too far without a quadrupole. */
		UNFOCUSED,
		/** It runs on past {@link #LONGEST} blocks. */
		TOO_LONG
	}

	/** Where the beam went: what stopped it, and where; the station it reached; its length and quadrupoles. */
	public record Walk(Problem problem, @Nullable BlockPos station, @Nullable BlockPos stoppedAt, int length,
		int quadrupoles) {
		public boolean reaches() {
			return problem == Problem.NONE;
		}
	}

	private Beamline() {}

	/** Follows the beam from {@code start}, the block before the magnet's port, going {@code way}. */
	public static Walk walk(Level level, BlockPos start, Direction way) {
		BlockPos pos = start;
		int length = 0, quadrupoles = 0, unfocused = 0;
		for (int i = 0; i <= LONGEST; i++) {
			if (!level.isLoaded(pos))
				return new Walk(Problem.STOPPED, null, pos, length, quadrupoles);
			BlockState state = level.getBlockState(pos);
			if (state.is(ModAccelerator.TARGET_STATION.get()) && state.getValue(FormedPartBlock.FACING) == way)
				return new Walk(Problem.NONE, pos, null, length, quadrupoles);
			if (i == LONGEST)
				break;
			Block block = state.getBlock();
			if (block instanceof BeamlineBlock line && state.getValue(BeamlineBlock.AXIS) == way.getAxis()) {
				if (line.focuses()) {
					quadrupoles++;
					unfocused = 0;
				} else
					unfocused++;
			} else if (block instanceof BendingMagnetBlock
				&& state.getValue(BendingMagnetBlock.CORNER).opens(way.getOpposite())) {
				way = state.getValue(BendingMagnetBlock.CORNER).other(way.getOpposite());
				unfocused++;
			} else
				return new Walk(length == 0 ? Problem.NOTHING : Problem.STOPPED, null, pos, length, quadrupoles);
			length++;
			if (unfocused > MOST_UNFOCUSED)
				return new Walk(Problem.UNFOCUSED, null, pos, length, quadrupoles);
			pos = pos.relative(way);
		}
		return new Walk(Problem.TOO_LONG, null, pos, length, quadrupoles);
	}

	/** Whether the block at {@code pos} opens to the beam on its {@code side}. */
	public static boolean opens(BlockGetter level, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos);
		Block block = state.getBlock();
		if (block instanceof BeamlineBlock)
			return state.getValue(BeamlineBlock.AXIS) == side.getAxis();
		if (block instanceof BendingMagnetBlock)
			return state.getValue(BendingMagnetBlock.CORNER).opens(side);
		if (state.is(ModAccelerator.TARGET_STATION.get()))
			return side == state.getValue(FormedPartBlock.FACING).getOpposite();
		if (state.is(ModAccelerator.CYCLOTRON_PART.get()))
			return CyclotronLayout.part(state) == CyclotronLayout.MAGNET.part(2, 1, 0)
				&& side == CyclotronLayout.facing(state);
		return false;
	}
}
