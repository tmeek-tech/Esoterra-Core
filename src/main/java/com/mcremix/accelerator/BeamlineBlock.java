package com.mcremix.accelerator;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A straight block of beamline (0.135.0, card 144's pick: any length, a quadrupole at least every four blocks): a Beam
 * Pipe, a steel tube under vacuum, or a Quadrupole Magnet round one, four poles that squeeze the beam back into a thin
 * line. Laid level, along either way; a wrench turns it the other.
 */
public class BeamlineBlock extends Block implements IWrenchable {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

	private static final VoxelShape PIPE_X = Shapes.or(box(0, 5, 5, 16, 11, 11), box(0, 4, 4, 2, 12, 12),
		box(14, 4, 4, 16, 12, 12));
	private static final VoxelShape PIPE_Z = Shapes.or(box(5, 5, 0, 11, 11, 16), box(4, 4, 0, 12, 12, 2),
		box(4, 4, 14, 12, 12, 16));
	private static final VoxelShape QUAD_X = Shapes.or(PIPE_X, box(3, 1, 1, 13, 15, 15));
	private static final VoxelShape QUAD_Z = Shapes.or(PIPE_Z, box(1, 1, 3, 15, 15, 13));

	private final boolean focuses;

	public BeamlineBlock(Properties properties, boolean focuses) {
		super(properties);
		this.focuses = focuses;
		registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
	}

	/** Whether it is a quadrupole, focusing the beam. */
	public boolean focuses() {
		return focuses;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(AXIS));
	}

	/** Along the way it was clicked on from the side, or else the way its placer looks. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		Direction.Axis axis = clicked.getAxis().isHorizontal() ? clicked.getAxis()
			: context.getHorizontalDirection().getAxis();
		return defaultBlockState().setValue(AXIS, axis);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, net.minecraft.core.BlockPos pos,
		CollisionContext context) {
		boolean x = state.getValue(AXIS) == Direction.Axis.X;
		return focuses ? x ? QUAD_X : QUAD_Z : x ? PIPE_X : PIPE_Z;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90)
			return state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
		return state;
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		if (!level.isClientSide) {
			level.setBlock(context.getClickedPos(), rotate(state, Rotation.CLOCKWISE_90), Block.UPDATE_ALL);
			IWrenchable.playRotateSound(level, context.getClickedPos());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, net.minecraft.core.BlockPos pos,
		PathComputationType type) {
		return false;
	}
}
