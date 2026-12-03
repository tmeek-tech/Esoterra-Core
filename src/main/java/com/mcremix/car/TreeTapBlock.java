package com.mcremix.car;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModTags;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tree tap (0.48.0): a copper spout set in a cut in a jungle log's bark (the {@code esoterra_core:latex_logs} tag). From a
 * living tree latex drips from it into whatever stands under it: see {@link TreeTapBlockEntity}. It faces the way its
 * spout points, away from the log.
 */
public class TreeTapBlock extends HorizontalDirectionalBlock implements IBE<TreeTapBlockEntity> {
	private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

	static {
		// modelled pointing south: against the north face of its cell, where the log is
		SHAPES.put(Direction.SOUTH, box(6, 6, 0, 10, 11, 6));
		SHAPES.put(Direction.NORTH, box(6, 6, 10, 10, 11, 16));
		SHAPES.put(Direction.EAST, box(0, 6, 6, 6, 11, 10));
		SHAPES.put(Direction.WEST, box(10, 6, 6, 16, 11, 10));
	}

	public TreeTapBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/** Set into the side of a log it is used on, pointing out of it. */
	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		if (!face.getAxis().isHorizontal())
			return null;
		BlockState state = defaultBlockState().setValue(FACING, face);
		return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return tappable(level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())));
	}

	/** Whether a tap can go into this block: a jungle log with its bark on. */
	public static boolean tappable(BlockState log) {
		return log.is(ModTags.Blocks.LATEX_LOGS);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (direction == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos))
			return Blocks.AIR.defaultBlockState();
		return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return true;
	}

	@Override
	public Class<TreeTapBlockEntity> getBlockEntityClass() {
		return TreeTapBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TreeTapBlockEntity> getBlockEntityType() {
		return ModCar.TREE_TAP_BE.get();
	}
}
