package com.mcremix.superconductor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One superconducting cable as its terminations find it (0.130.0): every block of cable joined to a termination, and
 * every termination on them, traced out from one termination. The termination lowest in the world (then furthest
 * north, then west) leads it: it keeps the cable cold and links the others to itself.
 * <p>
 * Liquid nitrogen boils off it all the time (card 84's pick): {@link #CABLE_BOIL} mB a second for each block of
 * cable, as the little heat that leaks through its vacuum jacket boils its share, and {@link #END_BOIL} mB a second
 * at each termination, where the current comes in from the warm world.
 */
public final class CableNetwork {
	/** The most blocks of cable and terminations one trace follows. */
	public static final int MOST = 1024;
	/** Liquid nitrogen a block of cable boils off a second: a mB each half minute. */
	public static final float CABLE_BOIL = 1f / 30f;
	/** Liquid nitrogen a termination boils off a second. */
	public static final float END_BOIL = 1f;

	public final List<BlockPos> terminations;
	public final int cables;

	private CableNetwork(List<BlockPos> terminations, int cables) {
		this.terminations = terminations;
		this.cables = cables;
	}

	/** The termination that leads it: the lowest, then furthest north, then furthest west. */
	public BlockPos leader() {
		BlockPos best = null;
		for (BlockPos pos : terminations)
			if (best == null || pos.compareTo(best) < 0)
				best = pos;
		return best;
	}

	/** The liquid nitrogen it boils off a second, in mB. */
	public float boilOff() {
		return cables * CABLE_BOIL + terminations.size() * END_BOIL;
	}

	/** Traces the cable out from the termination at {@code start}. */
	public static CableNetwork trace(Level level, BlockPos start) {
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		List<BlockPos> terminations = new ArrayList<>();
		int cables = 0;
		seen.add(start);
		open.add(start);
		while (!open.isEmpty() && seen.size() < MOST) {
			BlockPos pos = open.poll();
			BlockState state = level.getBlockState(pos);
			boolean termination = state.getBlock() instanceof CableTerminationBlock;
			if (termination)
				terminations.add(pos);
			else if (state.getBlock() instanceof SuperconductingCableBlock)
				cables++;
			else
				continue;
			for (Direction side : Direction.values()) {
				if (termination && side == Direction.UP)
					continue;
				if (!termination && !state.getValue(SuperconductingCableBlock.SIDES.get(side)))
					continue;
				BlockPos next = pos.relative(side);
				if (seen.contains(next) || !level.isLoaded(next))
					continue;
				BlockState there = level.getBlockState(next);
				boolean joined = there.getBlock() instanceof SuperconductingCableBlock
					? SuperconductingCableBlock.joins(level, next, side.getOpposite())
					: there.getBlock() instanceof CableTerminationBlock && !termination && side != Direction.DOWN;
				if (!joined)
					continue;
				seen.add(next);
				open.add(next);
			}
		}
		return new CableNetwork(terminations, cables);
	}
}
