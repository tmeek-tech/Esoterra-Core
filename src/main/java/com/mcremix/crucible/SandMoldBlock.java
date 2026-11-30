package com.mcremix.crucible;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.registry.ModBlockEntities;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sand mold set down (Taran, 0.47.2: the molds as blocks): rammed sand with its pattern's hollow in the top, and a
 * runner cut from one edge to the hollow for the stream to fall in, as a foundry's molds have. Set down where a
 * crucible's, a taphole's or a converter's stream falls, it turns its runner to the lip; anywhere else, away from
 * whoever set it down, and a wrench turns it. It takes molten metal from above, the stream or a pipe, and sets and
 * breaks out as a mold in the hand does ({@link SandMoldItem}, {@link SandMoldBlockEntity}). Mined, it comes away
 * whole, with what metal it holds.
 */
public class SandMoldBlock extends HorizontalDirectionalBlock implements IBE<SandMoldBlockEntity>, IWrenchable {
	/** Whether it casts a block, not an ingot. */
	public final boolean castsBlock;
	/**
	 * The sand, the hollow and the runner as tools/gen_molds.py models them, facing north (the runner at the north
	 * edge), in pixels: x0, y0, z0, x1, y1, z1.
	 */
	public final float[] body, hollow, runner;
	private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

	public SandMoldBlock(Properties properties, boolean castsBlock) {
		super(properties);
		this.castsBlock = castsBlock;
		if (castsBlock) {
			body = new float[] { 0, 0, 0, 16, 14, 16 };
			hollow = new float[] { 3, 4, 3, 13, 14, 13 };
			runner = new float[] { 6.5f, 12, 0, 9.5f, 14, 3 };
		} else {
			body = new float[] { 2, 0, 0, 14, 6, 16 };
			hollow = new float[] { 5, 3, 4, 11, 6, 13 };
			runner = new float[] { 6.5f, 4, 0, 9.5f, 6, 4 };
		}
		VoxelShape north = Shapes.join(box(body), Shapes.or(box(hollow), box(runner)), BooleanOp.ONLY_FIRST);
		for (Direction facing : Direction.Plane.HORIZONTAL)
			shapes.put(facing, turn(north, facing));
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	private static VoxelShape box(float[] b) {
		return Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
	}

	/** A shape drawn facing north turned to face {@code facing}, as the blockstate turns the model. */
	private static VoxelShape turn(VoxelShape north, Direction facing) {
		VoxelShape[] out = { Shapes.empty() };
		north.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
			double ax = x0, az = z0, bx = x1, bz = z1;
			for (Direction d = Direction.NORTH; d != facing; d = d.getClockWise()) {
				// a quarter turn clockwise, seen from above: north goes to east
				double nx0 = 1 - bz, nx1 = 1 - az, nz0 = ax, nz1 = bx;
				ax = nx0;
				bx = nx1;
				az = nz0;
				bz = nz1;
			}
			out[0] = Shapes.or(out[0], Shapes.box(ax, y0, az, bx, y1, bz));
		});
		return out[0].optimize();
	}

	/** The height the stream lands at, in blocks: the runner's floor, below the rim. */
	public float runnerFloor() {
		return runner[1] / 16;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction crucible = crucibleSide(context.getLevel(), context.getClickedPos());
		return defaultBlockState().setValue(FACING, crucible != null ? crucible : context.getHorizontalDirection());
	}

	/**
	 * The side of {@code pos} something stands on whose stream falls down its column, or null if none does: a crucible,
	 * a blast furnace's taphole or a Bessemer converter ({@link MetalPour.Spout}).
	 */
	@Nullable
	public static Direction crucibleSide(LevelReader level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL)
			for (int up = 0; up <= MetalPour.MAX_FALL; up++) {
				if (!(level.getBlockEntity(pos.relative(side).above(up)) instanceof MetalPour.Spout spout)
					|| spout.pourFacing() != side.getOpposite())
					continue;
				BlockPos lip = spout.pourColumn();
				if (lip != null && lip.getX() == pos.getX() && lip.getZ() == pos.getZ() && lip.getY() >= pos.getY())
					return side;
			}
		return null;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state.getValue(FACING));
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** The mold as an item: what the press makes, and what this comes away as. */
	public SandMoldItem item() {
		return (SandMoldItem) asItem();
	}

	@Override
	public Class<SandMoldBlockEntity> getBlockEntityClass() {
		return SandMoldBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SandMoldBlockEntity> getBlockEntityType() {
		return ModBlockEntities.SAND_MOLD.get();
	}
}
