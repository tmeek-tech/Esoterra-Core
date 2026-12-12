package com.mcremix.superconductor;

import java.util.HashMap;
import java.util.Map;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Superconducting cable (0.130.0, card 82's pick): tapes of YBCO, the ceramic that carries current with no resistance
 * at all below 93 K (-180 °C), wound round a former inside a vacuum-jacketed aluminium pipe that liquid nitrogen runs
 * through at 77 K. It is laid like a pipe, joining whatever cable or {@link CableTerminationBlock} is beside it, and
 * has no block entity: the terminations on a cable trace it and keep it cold between them ({@link CableNetwork}).
 */
public class SuperconductingCableBlock extends Block implements IWrenchable {
	public static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
	/** Its jacket, half a block across, as Create's pipes are. */
	private static final double LOW = 4, HIGH = 12;
	/** Each state's shape, worked out once. */
	private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

	public SuperconductingCableBlock(Properties properties) {
		super(properties);
		BlockState state = stateDefinition.any();
		for (BooleanProperty side : SIDES.values())
			state = state.setValue(side, false);
		registerDefaultState(state);
		for (BlockState each : getStateDefinition().getPossibleStates())
			shapes.put(each, shape(each));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		SIDES.values().forEach(builder::add);
	}

	/** Whether a cable at {@code pos} joins what is toward {@code side}: more cable, or a termination's side or foot. */
	public static boolean joins(BlockGetter level, BlockPos pos, Direction side) {
		BlockState other = level.getBlockState(pos.relative(side));
		if (other.getBlock() instanceof SuperconductingCableBlock)
			return true;
		return other.getBlock() instanceof CableTerminationBlock && side != Direction.DOWN;
	}

	private BlockState joined(BlockGetter level, BlockPos pos) {
		BlockState state = defaultBlockState();
		for (Map.Entry<Direction, BooleanProperty> side : SIDES.entrySet())
			state = state.setValue(side.getValue(), joins(level, pos, side.getKey()));
		return state;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return joined(context.getLevel(), context.getClickedPos());
	}

	@Override
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		return state.setValue(SIDES.get(side), joins(level, pos, side));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state);
	}

	private static VoxelShape shape(BlockState state) {
		VoxelShape shape = box(LOW, LOW, LOW, HIGH, HIGH, HIGH);
		for (Map.Entry<Direction, BooleanProperty> side : SIDES.entrySet()) {
			if (!state.getValue(side.getValue()))
				continue;
			Direction d = side.getKey();
			double x0 = d == Direction.WEST ? 0 : LOW, x1 = d == Direction.EAST ? 16 : HIGH;
			double y0 = d == Direction.DOWN ? 0 : LOW, y1 = d == Direction.UP ? 16 : HIGH;
			double z0 = d == Direction.NORTH ? 0 : LOW, z1 = d == Direction.SOUTH ? 16 : HIGH;
			shape = Shapes.or(shape, box(x0, y0, z0, x1, y1, z1));
		}
		return shape.optimize();
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}
}
