package com.mcremix.platinum;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.earths.SacrificialAnodeBlock;
import com.mcremix.registry.ModPlatinum;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A thermocouple (0.126.0, the element goal's fifth stage; design/periodic-table.md's uses table, card 50's pick): a
 * platinum wire and a platinum-rhodium one joined at the tip of an alumina sheath, which makes a voltage that grows with
 * the heat, as Le Chatelier's did in 1886 and Type S thermocouples still do. Bolted to a block as a lever is, on a floor,
 * a wall or a ceiling, it gives a redstone signal of 1 for every 100 C of what it touches, 15 at 1500 C and over
 * ({@link Thermocouples}), to every side as a lever does; it powers nothing through the block it reads. On a pipe or a
 * shaft, whose faces aren't whole, it sits down onto it, its sheath in the pipe, as an anode does.
 */
public class ThermocoupleBlock extends FaceAttachedHorizontalDirectionalBlock implements IBE<ThermocoupleBlockEntity> {
	public static final IntegerProperty POWER = BlockStateProperties.POWER;
	/** Whether it sits lower, on a pipe or shaft whose top is below its block's face (SacrificialAnodeBlock.SUNK). */
	public static final BooleanProperty SUNK = SacrificialAnodeBlock.SUNK;
	/** How much lower a sunk one sits, in pixels: a pipe's top is 4 below its block's face. */
	static final int SINK = 4;

	/**
	 * Its boxes lying on a floor, in pixels (x0, y0, z0, x1, y1, z1), as tools/gen_platinum.py models it: the sheath, the
	 * head, its lid, and the gland on its north side. The model's sheath also reaches down into what it reads; the shape
	 * keeps to its own block.
	 */
	static final double[][] BOXES = {
		{ 7, 0, 7, 9, 3, 9 }, { 5, 3, 5, 11, 7, 11 }, { 6, 7, 6, 10, 8, 10 }, { 7, 4, 3.5, 9, 6, 5 },
	};
	/** Its shapes by face, facing and sunk (1) or not (0). */
	private static final Map<AttachFace, Map<Direction, VoxelShape[]>> SHAPES = new EnumMap<>(AttachFace.class);

	static {
		for (AttachFace face : AttachFace.values()) {
			Map<Direction, VoxelShape[]> byFacing = new EnumMap<>(Direction.class);
			for (Direction facing : Direction.Plane.HORIZONTAL) {
				VoxelShape[] bySink = new VoxelShape[2];
				for (int sunk = 0; sunk < 2; sunk++) {
					VoxelShape shape = Shapes.empty();
					for (double[] box : BOXES) {
						double[] lowered = box.clone();
						lowered[1] = Math.max(0, box[1] - sunk * SINK);
						lowered[4] = box[4] - sunk * SINK;
						if (lowered[4] > lowered[1])
							shape = Shapes.or(shape, SacrificialAnodeBlock.turned(lowered, face, facing));
					}
					bySink[sunk] = shape.optimize();
				}
				byFacing.put(facing, bySink);
			}
			SHAPES.put(face, byFacing);
		}
	}

	public ThermocoupleBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH)
			.setValue(POWER, 0).setValue(SUNK, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACE, FACING, POWER, SUNK);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACE)).get(state.getValue(FACING))[state.getValue(SUNK) ? 1 : 0];
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		if (state == null)
			return null;
		return state.setValue(SUNK, SacrificialAnodeBlock.sunk(context.getLevel(), context.getClickedPos(), state));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		BlockState updated = super.updateShape(state, side, neighbour, level, pos, neighbourPos);
		// what it's bolted to changed shape (a pipe turned into a casing, say): sit on its new face
		if (updated.is(this) && neighbourPos.equals(SacrificialAnodeBlock.mount(updated, pos)))
			updated = updated.setValue(SUNK, SacrificialAnodeBlock.sunk(level, pos, updated));
		return updated;
	}

	/**
	 * It bolts onto anything a lever could go on, and onto anything with something in it to read besides, whatever its
	 * shape: a pipe, a heater, a machine.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return super.canSurvive(state, level, pos)
			|| level.getBlockEntity(SacrificialAnodeBlock.mount(state, pos)) != null;
	}

	/** The face of the block it reads that it is bolted to. */
	public static Direction readFace(BlockState state) {
		return getConnectedDirection(state);
	}

	// ------------------------------------------------------------------------------------------------ redstone

	@Override
	@SuppressWarnings("deprecation")
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	/** Weak power to every side, as a lever's; the block it reads it leaves alone. */
	@Override
	@SuppressWarnings("deprecation")
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return direction == getConnectedDirection(state) ? 0 : state.getValue(POWER);
	}

	@Override
	@SuppressWarnings("deprecation")
	public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return 0;
	}

	/** A new signal: the blocks round it hear it. */
	public void setPower(Level level, BlockPos pos, BlockState state, int power) {
		if (state.getValue(POWER) == power)
			return;
		level.setBlock(pos, state.setValue(POWER, power), Block.UPDATE_ALL);
		level.updateNeighborsAt(pos, this);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		boolean gone = !state.is(newState.getBlock());
		IBE.onRemove(state, level, pos, newState);
		if (gone && !moving && state.getValue(POWER) > 0)
			level.updateNeighborsAt(pos, this);
	}

	@Override
	public Class<ThermocoupleBlockEntity> getBlockEntityClass() {
		return ThermocoupleBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ThermocoupleBlockEntity> getBlockEntityType() {
		return ModPlatinum.THERMOCOUPLE_BE.get();
	}
}
