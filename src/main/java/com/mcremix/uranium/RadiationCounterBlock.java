package com.mcremix.uranium;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.registry.ModUranium;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Radiation Counter set down (0.131.0, card 94's pick): a small brass case with a dial on its face, its probe along
 * one side. Once a second it reads the radiation where it stands ({@link RadiationCounterBlockEntity}), its needle
 * moving to match ({@link CounterDial}), and gives that reading, 0 to 15, as redstone out of every side, so a door can
 * shut on a hot room or a lamp warn of radon. It clicks as it reads, to anyone near.
 */
public class RadiationCounterBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public static final IntegerProperty READING = IntegerProperty.create("reading", 0, CounterDial.READINGS - 1);

	/** The case, as it stands facing north: its face toward the player who set it down. */
	private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

	static {
		VoxelShape north = Shapes.or(box(3, 0, 5, 13, 7, 12), box(6, 7, 8, 10, 9, 9));
		SHAPES.put(Direction.NORTH, north);
		SHAPES.put(Direction.SOUTH, Shapes.or(box(3, 0, 4, 13, 7, 11), box(6, 7, 7, 10, 9, 8)));
		SHAPES.put(Direction.WEST, Shapes.or(box(5, 0, 3, 12, 7, 13), box(8, 7, 6, 9, 9, 10)));
		SHAPES.put(Direction.EAST, Shapes.or(box(4, 0, 3, 11, 7, 13), box(7, 7, 6, 8, 9, 10)));
	}

	public RadiationCounterBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(READING, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, READING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return state.getValue(READING);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return state.getValue(READING);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return ModUranium.RADIATION_COUNTER_BE.create(pos, state);
	}

	@Nullable
	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (type != ModUranium.RADIATION_COUNTER_BE.get())
			return null;
		return level.isClientSide
			? (l, p, s, be) -> ((RadiationCounterBlockEntity) be).clientTick()
			: (l, p, s, be) -> ((RadiationCounterBlockEntity) be).serverTick();
	}
}
