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

	/**
	 * The case and its handle, as tools/gen_uranium.py models them facing north, its face toward the player who set it
	 * down: twelve pixels across, eight high and six deep, the handle across its top.
	 */
	private static final double[][] NORTH = { { 2, 0, 5, 14, 8, 11 }, { 4, 8, 7.5, 12, 10.5, 8.5 } };
	private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

	static {
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			VoxelShape shape = Shapes.empty();
			for (double[] b : NORTH)
				shape = Shapes.or(shape, turned(b, facing));
			SHAPES.put(facing, shape);
		}
	}

	/** A box of the north-facing case turned to face {@code facing}, about the block's upright middle. */
	private static VoxelShape turned(double[] b, Direction facing) {
		double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
		return switch (facing) {
			case SOUTH -> box(16 - x1, b[1], 16 - z1, 16 - x0, b[4], 16 - z0);
			case EAST -> box(16 - z1, b[1], x0, 16 - z0, b[4], x1);
			case WEST -> box(z0, b[1], 16 - x1, z1, b[4], 16 - x0);
			default -> box(x0, b[1], z0, x1, b[4], z1);
		};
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
