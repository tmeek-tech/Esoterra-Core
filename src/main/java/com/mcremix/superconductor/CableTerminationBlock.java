package com.mcremix.superconductor;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.patryk3211.powergrid.electricity.base.ElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.terminals.BlockStateTerminalCollection;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import com.mcremix.registry.ModRareEarthUses;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Cable Termination (0.130.0, card 82's pick): where a superconducting cable comes up out of the cold into the warm
 * world, as the real ones do, an aluminium cryostat with two porcelain bushings on its top, a terminal on each for Power
 * Grid's wires. Cable joins it on its sides and foot, and liquid nitrogen is piped into it on any side.
 * <p>
 * While its cable is cold, every termination on the cable is one: their terminals are linked into the same two points
 * of the circuit, with next to no resistance between them and no limit to the current
 * ({@link CableTerminationBlockEntity}). With no nitrogen the cable quenches and they part. {@link #COLD} shows frost on it while it is cold, and {@link #PORTS} a port
 * on each side a cable joins.
 */
public class CableTerminationBlock extends ElectricBlock implements IBE<CableTerminationBlockEntity> {
	public static final BooleanProperty COLD = BooleanProperty.create("cold");
	/** The sides a cable joins it by, each drawn as a port from the block's edge to the cryostat's wall; its foot needs none. */
	public static final Map<Direction, BooleanProperty> PORTS = new EnumMap<>(Direction.class);

	static {
		for (Direction side : Direction.Plane.HORIZONTAL)
			PORTS.put(side, PipeBlock.PROPERTY_BY_DIRECTION.get(side));
	}

	/**
	 * The bushings' tops: the positive terminal west, the negative east (tools/gen_rare_earth_uses.py draws the same).
	 * Every termination on a cold cable joins positive to positive and negative to negative.
	 */
	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.POSITIVE, 2, 14, 6, 6, 16, 10),
		new TerminalBoundingBox(IDecoratedTerminal.NEGATIVE, 10, 14, 6, 14, 16, 10) };
	/** The cryostat and its two bushings. */
	private static final VoxelShape BODY = Shapes.or(box(1, 0, 1, 15, 12, 15), box(2, 12, 6, 6, 16, 10),
		box(10, 12, 6, 14, 16, 10));
	/** Each state's shape, worked out once. */
	private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

	public CableTerminationBlock(Properties properties) {
		super(properties);
		BlockState state = defaultBlockState().setValue(COLD, false);
		for (BooleanProperty port : PORTS.values())
			state = state.setValue(port, false);
		registerDefaultState(state);
		for (BlockState each : getStateDefinition().getPossibleStates())
			shapes.put(each, shapeOf(each));
		setTerminalCollection(BlockStateTerminalCollection.builder(this).forAllStates(s -> TERMINALS)
			.withShapeMapper(shapes::get).build());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(COLD);
		PORTS.values().forEach(builder::add);
		super.createBlockStateDefinition(builder);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState();
		for (Map.Entry<Direction, BooleanProperty> port : PORTS.entrySet())
			state = state.setValue(port.getValue(), context.getLevel().getBlockState(
				context.getClickedPos().relative(port.getKey())).getBlock() instanceof SuperconductingCableBlock);
		return state;
	}

	@Override
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		BooleanProperty port = PORTS.get(side);
		return port == null ? state : state.setValue(port, neighbour.getBlock() instanceof SuperconductingCableBlock);
	}

	/** Its cryostat and bushings, and a port toward each side a cable joins. */
	private static VoxelShape shapeOf(BlockState state) {
		VoxelShape shape = BODY;
		for (Map.Entry<Direction, BooleanProperty> port : PORTS.entrySet()) {
			if (!state.getValue(port.getValue()))
				continue;
			shape = Shapes.or(shape, switch (port.getKey()) {
				case NORTH -> box(4, 4, 0, 12, 12, 1);
				case SOUTH -> box(4, 4, 15, 12, 12, 16);
				case WEST -> box(0, 4, 4, 1, 12, 12);
				default -> box(15, 4, 4, 16, 12, 12);
			});
		}
		return shape.optimize();
	}

	/** It carries what any of Power Grid's wires bring it, light or heavy. */
	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state);
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<CableTerminationBlockEntity> getBlockEntityClass() {
		return CableTerminationBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CableTerminationBlockEntity> getBlockEntityType() {
		return ModRareEarthUses.CABLE_TERMINATION_BE.get();
	}
}
