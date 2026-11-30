package com.mcremix.blastfurnace;

import com.mcremix.registry.ModBlastFurnace;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bessemer converter (0.53.0, built on Claude's pick for the card, "a tipping converter on a shaft"): a pear-shaped
 * steel vessel lined with fire brick, hung on two trunnions in a cradle, its mouth towards whoever placed it. A shaft
 * into the trunnion on its right (seen from in front) tips it forwards, as a crucible tips; the trunnion on its left is
 * its wind box, where a fan blows in or air or oxygen is piped in. See {@link BessemerConverterBlockEntity}.
 */
public class BessemerConverterBlock extends KineticBlock implements IBE<BessemerConverterBlockEntity> {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 11, 16), box(1.5, 11, 1.5, 14.5, 16, 14.5));

	public BessemerConverterBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** The trunnions run across its mouth, so it tips towards the way its mouth faces. */
	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(FACING).getClockWise().getAxis();
	}

	/** The side the drive shaft goes in: its right, seen from in front. */
	public static Direction shaftSide(BlockState state) {
		return state.getValue(FACING).getCounterClockWise();
	}

	/** The side its wind box is on, where the blast goes in: its left, seen from in front. */
	public static Direction windSide(BlockState state) {
		return state.getValue(FACING).getClockWise();
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == shaftSide(state);
	}

	@Override
	protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
		return super.areStatesKineticallyEquivalent(oldState, newState)
			&& oldState.getValue(FACING) == newState.getValue(FACING);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!level.isClientSide && !isMoving && !state.is(newState.getBlock()))
			withBlockEntityDo(level, pos, BessemerConverterBlockEntity::broken);
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return onBlockEntityUse(level, pos, be -> be.use(player, hand));
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** How full it is, as a tank reads. */
	@Override
	@SuppressWarnings("deprecation")
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(BessemerConverterBlockEntity::signal).orElse(0);
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public Class<BessemerConverterBlockEntity> getBlockEntityClass() {
		return BessemerConverterBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BessemerConverterBlockEntity> getBlockEntityType() {
		return ModBlastFurnace.CONVERTER_BE.get();
	}
}
