package com.mcremix.column;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.mcremix.registry.ModColumn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Where a steel condenser's vapour line runs, and the blocks it is laid as (Taran, 0.54.1: "solid so you can't walk
 * through it"). From the condenser beside a column's bottom section it rises one block over the condenser for each
 * section above the bottom one, bends over towards the column a block above its top, and bends down into the top
 * section from the block over it ({@link #run}). The condenser lays a {@link VapourLineBlock} in every block of that
 * run that is open, air or anything a block placed there would replace short of a liquid, and takes its blocks up again
 * when the run moves or ends ({@link #lay}, {@link #clear}). What stands in its way it leaves, and the condenser draws
 * the line through it as it drew the whole line before (client/SteelCondenserRenderer). A block of line no condenser
 * runs through any more goes by itself ({@link VapourLineBlock#tick}).
 */
public final class VapourLine {
	/** How often a condenser lays its line again though its run has not moved: a spot freed in its way fills. */
	static final int RELAY_EVERY = 20;

	private VapourLine() {}

	/**
	 * One block of a run: where, and whether it is a bend, which comes up from below and turns out of its {@code facing}
	 * side; a straight length rises through its block, and its {@code facing} means nothing.
	 */
	public record Piece(BlockPos pos, boolean elbow, Direction facing) {}

	/**
	 * The run of the vapour line of a condenser at {@code condenser} serving a column {@code height} sections high on
	 * its {@code toward} side: straight up through the blocks beside the sections above the bottom one, a bend over
	 * the condenser a block above the column's top turning towards it, and a bend over the column's top turning back.
	 */
	public static List<Piece> run(BlockPos condenser, Direction toward, int height) {
		List<Piece> out = new ArrayList<>(height + 1);
		for (int y = 1; y < height; y++)
			out.add(new Piece(condenser.above(y), false, Direction.NORTH));
		BlockPos bend = condenser.above(height);
		out.add(new Piece(bend, true, toward));
		out.add(new Piece(bend.relative(toward), true, toward.getOpposite()));
		return out;
	}

	/** Whether {@code piece} of a run could be in {@code pos}. */
	static boolean passes(List<Piece> run, BlockPos pos) {
		for (Piece piece : run)
			if (piece.pos().equals(pos))
				return true;
		return false;
	}

	/** Whether a run may lay a block of line where {@code state} stands: air, or what a placed block would replace. */
	static boolean open(BlockState state) {
		return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
	}

	/**
	 * Lays {@code condenser}'s vapour line where its run is open, sets each of its blocks to the piece and look it
	 * should be, and takes up the blocks of its last run that no run passes through now. Run on the server every tick:
	 * it does nothing while the run stays as it was, but for every {@link #RELAY_EVERY} ticks, and nothing while the
	 * condenser can't tell where its line runs. It never lays a piece into anyone standing where it goes: that piece is
	 * laid on a later go, once they have moved.
	 */
	static void lay(SteelCondenserBlockEntity condenser, Level level) {
		SteelCondenserBlockEntity.Run run = condenser.lineRun();
		if (!run.sure())
			return;
		boolean rusted = SteelCondenserBlockEntity.rusted(condenser.getBlockState());
		boolean moved = !run.pieces().equals(condenser.laid) || rusted != condenser.laidRusted;
		if (!moved && Math.floorMod(level.getGameTime() + condenser.getBlockPos().asLong(), RELAY_EVERY) != 0)
			return;
		for (Piece piece : run.pieces()) {
			BlockPos pos = piece.pos();
			if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos))
				continue;
			BlockState there = level.getBlockState(pos);
			BlockState want = VapourLineBlock.state(piece, rusted);
			if (there == want || !there.is(ModColumn.VAPOUR_LINE.get()) && !open(there))
				continue;
			if (VapourLineBlock.lays(there, piece) || level.isUnobstructed(want, pos, CollisionContext.empty()))
				level.setBlock(pos, want, Block.UPDATE_ALL);
		}
		if (moved)
			for (Piece piece : condenser.laid)
				if (!passes(run.pieces(), piece.pos()))
					takeUpIfLoose(level, piece.pos(), null);
		condenser.laid = run.pieces();
		condenser.laidRusted = rusted;
	}

	/**
	 * Takes up {@code condenser}'s vapour line as it goes: every block of its run, as it was last laid and as it would
	 * be now, that no other condenser's run passes through.
	 */
	static void clear(SteelCondenserBlockEntity condenser, Level level) {
		Set<BlockPos> spots = new HashSet<>();
		for (Piece piece : condenser.laid)
			spots.add(piece.pos());
		for (Piece piece : condenser.lineRun().pieces())
			spots.add(piece.pos());
		for (BlockPos pos : spots)
			takeUpIfLoose(level, pos, condenser);
		condenser.laid = List.of();
	}

	/** Takes up the block of line at {@code pos}, if there is one, unless a condenser but {@code except} runs there. */
	static void takeUpIfLoose(Level level, BlockPos pos, @Nullable SteelCondenserBlockEntity except) {
		if (!level.isLoaded(pos))
			return;
		BlockState state = level.getBlockState(pos);
		if (state.is(ModColumn.VAPOUR_LINE.get()) && loose(level, pos, state, except))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
	}

	/**
	 * The condenser whose run passes through {@code pos}, a block of line in {@code state}, other than {@code except};
	 * null if there is none, or none can be found for the world not being loaded there. A straight length and the bend
	 * over the condenser stand straight over it, at most a column's height up; the bend over the column has it under
	 * the block its arm turns to. A condenser whose column is forming again can't tell where its line runs, and is
	 * taken to run it through every block of line over it until it can.
	 */
	@Nullable
	public static SteelCondenserBlockEntity owner(Level level, BlockPos pos, BlockState state,
		@Nullable SteelCondenserBlockEntity except) {
		for (BlockPos over : over(pos, state))
			for (int down = 1; down <= Column.MAX_HEIGHT; down++) {
				BlockPos at = over.below(down);
				if (!level.isLoaded(at))
					break;
				if (level.getBlockEntity(at) instanceof SteelCondenserBlockEntity c && c != except && !c.isRemoved()) {
					SteelCondenserBlockEntity.Run run = c.lineRun();
					if (run.unknown() || passes(run.pieces(), pos))
						return c;
				}
			}
		return null;
	}

	/**
	 * Whether no condenser but {@code except} runs its line through {@code pos}, a block of line in {@code state}, and
	 * so it should go: never where the world is not loaded enough to tell.
	 */
	static boolean loose(Level level, BlockPos pos, BlockState state, @Nullable SteelCondenserBlockEntity except) {
		for (BlockPos over : over(pos, state))
			if (!level.isLoaded(over))
				return false;
		return owner(level, pos, state, except) == null;
	}

	/** The blocks a condenser running its line through {@code pos} could stand under. */
	private static List<BlockPos> over(BlockPos pos, BlockState state) {
		if (!VapourLineBlock.isElbow(state))
			return List.of(pos);
		return List.of(pos, pos.relative(state.getValue(VapourLineBlock.FACING)));
	}
}
