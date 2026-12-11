package com.mcremix.rareearths;

import java.util.EnumMap;
import java.util.Map;

import com.mcremix.registry.ModRareEarths;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidUtil;

/**
 * A separation cell (0.129.0, card 71's pick): an open steel trough a block long, its long sides walls and its ends
 * walls too until another cell joins it end to end, when the end between them is a low weir the liquor flows over. Set
 * in a row along their {@link #AXIS} the cells make a bank ({@link SeparationCellBlockEntity}); a cell placed against
 * another takes its axis, else the way its placer faces. A Mechanical Mixer over every cell stirs the bank. A bucket
 * pours solvent into any cell and liquor into an end cell, or takes out what a cell's outlet holds.
 */
public class SeparationCellBlock extends Block implements IBE<SeparationCellBlockEntity>, IWrenchable {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Whether a cell of the same axis is joined to it at its west or north end. */
	public static final BooleanProperty NEGATIVE = BooleanProperty.create("negative");
	/** Whether a cell of the same axis is joined to it at its east or south end. */
	public static final BooleanProperty POSITIVE = BooleanProperty.create("positive");

	private static final Map<Direction.Axis, VoxelShape[]> SHAPES = new EnumMap<>(Direction.Axis.class);

	static {
		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			VoxelShape[] shapes = new VoxelShape[4];
			for (int joins = 0; joins < 4; joins++)
				shapes[joins] = shape(axis, (joins & 1) != 0, (joins & 2) != 0);
			SHAPES.put(axis, shapes);
		}
	}

	/** The trough: its floor, its two long walls, and at each end a wall, or a low weir where a cell joins. */
	private static VoxelShape shape(Direction.Axis axis, boolean negative, boolean positive) {
		VoxelShape shape = Shapes.or(box(axis, 0, 0, 0, 16, 2, 16), box(axis, 0, 2, 0, 16, 16, 2),
			box(axis, 0, 2, 14, 16, 16, 16));
		shape = Shapes.or(shape, negative ? box(axis, 0, 2, 2, 1, 12, 14) : box(axis, 0, 2, 2, 2, 16, 14));
		return Shapes.or(shape, positive ? box(axis, 15, 2, 2, 16, 12, 14) : box(axis, 14, 2, 2, 16, 16, 14));
	}

	/** A box laid out for an X-axis cell, turned to run along {@code axis}. */
	private static VoxelShape box(Direction.Axis axis, double x0, double y0, double z0, double x1, double y1, double z1) {
		return axis == Direction.Axis.X ? Block.box(x0, y0, z0, x1, y1, z1) : Block.box(z0, y0, x0, z1, y1, x1);
	}

	public SeparationCellBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(NEGATIVE, false)
			.setValue(POSITIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(AXIS, NEGATIVE, POSITIVE));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int joins = (state.getValue(NEGATIVE) ? 1 : 0) | (state.getValue(POSITIVE) ? 2 : 0);
		return SHAPES.get(state.getValue(AXIS))[joins];
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState against = level.getBlockState(pos.relative(context.getClickedFace().getOpposite()));
		Direction.Axis axis = against.is(this) ? against.getValue(AXIS) : context.getHorizontalDirection().getAxis();
		return joined(defaultBlockState().setValue(AXIS, axis), level, pos);
	}

	/** {@code state} with its ends joined to whatever cells of its axis lie beyond them. */
	private BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
		Direction.Axis axis = state.getValue(AXIS);
		return state
			.setValue(NEGATIVE, joins(state, level.getBlockState(pos.relative(Direction.get(Direction.AxisDirection.NEGATIVE, axis)))))
			.setValue(POSITIVE, joins(state, level.getBlockState(pos.relative(Direction.get(Direction.AxisDirection.POSITIVE, axis)))));
	}

	/** Whether {@code other} is a cell running the same way as {@code state}, so the two join end to end. */
	private boolean joins(BlockState state, BlockState other) {
		return other.is(this) && other.getValue(AXIS) == state.getValue(AXIS);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (direction.getAxis() != state.getValue(AXIS))
			return state;
		BooleanProperty end = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? POSITIVE : NEGATIVE;
		return state.setValue(end, joins(state, neighbour));
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
		if (oldState.getBlock() == state.getBlock() || moved)
			return;
		withBlockEntityDo(level, pos, SeparationCellBlockEntity::updateConnectivity);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
		if (state.hasBlockEntity() && (state.getBlock() != newState.getBlock() || !newState.hasBlockEntity())) {
			BlockEntity be = level.getBlockEntity(pos);
			if (!(be instanceof SeparationCellBlockEntity cell))
				return;
			level.removeBlockEntity(pos);
			ConnectivityHandler.splitMulti(cell);
		}
	}

	/** A bucket or tank on a cell: solvent in, liquor in at an end, or the outlet's contents out. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty() || !FluidUtil.getFluidHandler(held).isPresent())
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
			? InteractionResult.CONSUME : InteractionResult.PASS;
	}

	/** Turning a cell would tear its bank apart: the wrench only takes it up. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return turned(state, rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS))));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return turned(state, mirror.mirror(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS))));
	}

	/** {@code state} turned so that its positive end faces {@code positive}: its two ends swap if that points back. */
	private static BlockState turned(BlockState state, Direction positive) {
		boolean swap = positive.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
		return state.setValue(AXIS, positive.getAxis())
			.setValue(NEGATIVE, swap ? state.getValue(POSITIVE) : state.getValue(NEGATIVE))
			.setValue(POSITIVE, swap ? state.getValue(NEGATIVE) : state.getValue(POSITIVE));
	}

	@Override
	public Class<SeparationCellBlockEntity> getBlockEntityClass() {
		return SeparationCellBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SeparationCellBlockEntity> getBlockEntityType() {
		return ModRareEarths.SEPARATION_CELL_BE.get();
	}
}
