package com.mcremix.flint;

import javax.annotation.Nullable;

import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flint set down on the ground, or lying loose on a cave floor near the surface (0.108.0, Taran's ask): one to four
 * knobbly lumps, each click with flint adding one as sea pickles do. It has no item of its own: flint places it
 * ({@link LooseFlint#place}), picking it shows flint, and breaking it, by hand and at once, gives the flint back. It
 * needs a solid floor under it, lies a little off the middle of its block, and is never in the way of anyone walking.
 * Which way it lies is part of its state, so its outline turns with its lumps (a model picked at random per spot would
 * leave the outline behind).
 */
public class LooseFlintBlock extends Block implements SimpleWaterloggedBlock, SpecialBlockItemRequirement {
	public static final int MAX_PIECES = 4;
	public static final IntegerProperty PIECES = IntegerProperty.create("pieces", 1, MAX_PIECES);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/**
	 * Each count's lumps facing north, as tools/gen_early.py models them (a turned lump by its unturned box), in pixels:
	 * x0, y0, z0, x1, y1, z1.
	 */
	private static final int[][] LONE = { { 6, 0, 6, 10, 2, 10 }, { 7, 2, 6, 10, 3, 9 }, { 10, 0, 7, 11, 1, 9 } };
	private static final int[][] A = { { 3, 0, 3, 7, 2, 7 }, { 4, 2, 3, 7, 3, 6 }, { 2, 0, 4, 3, 1, 6 } };
	private static final int[][] B = { { 8, 0, 8, 13, 2, 11 }, { 8, 2, 9, 11, 3, 11 } };
	private static final int[][] C = { { 4, 0, 10, 7, 2, 13 }, { 5, 2, 10, 7, 3, 12 } };
	private static final int[][] D = { { 10, 0, 3, 13, 2, 6 }, { 10, 2, 4, 12, 3, 6 }, { 9, 0, 4, 10, 1, 5 } };
	/** By count, then by quarter turns clockwise from north, as the blockstate turns the model (y 0, 90, 180, 270). */
	private static final VoxelShape[][] SHAPES = new VoxelShape[MAX_PIECES][4];
	static {
		int[][][][] counts = { { LONE }, { A, B }, { A, B, C }, { A, B, C, D } };
		for (int n = 0; n < MAX_PIECES; n++)
			for (int turns = 0; turns < 4; turns++) {
				VoxelShape shape = Shapes.empty();
				for (int[][] lump : counts[n])
					for (int[] b : lump) {
						int x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
						for (int t = 0; t < turns; t++) { // a quarter turn clockwise seen from above: (x, z) to (16 - z, x)
							int nx0 = 16 - z1, nx1 = 16 - z0;
							z0 = x0;
							z1 = x1;
							x0 = nx0;
							x1 = nx1;
						}
						shape = Shapes.or(shape, box(x0, b[1], z0, x1, b[4], z1));
					}
				SHAPES[n][turns] = shape.optimize();
			}
	}

	public LooseFlintBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PIECES, 1).setValue(FACING, Direction.NORTH)
			.setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PIECES, FACING, WATERLOGGED);
	}

	/**
	 * Flint used on loose flint adds a lump to it; anywhere else it goes down as one, turned to the one setting it down
	 * and in water if there is water.
	 */
	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState here = context.getLevel().getBlockState(context.getClickedPos());
		if (here.is(this))
			return here.setValue(PIECES, Math.min(MAX_PIECES, here.getValue(PIECES) + 1));
		boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(WATERLOGGED, water);
	}

	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		if (context.getItemInHand().is(Items.FLINT) && state.getValue(PIECES) < MAX_PIECES)
			return true;
		return super.canBeReplaced(state, context);
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockPos below = pos.below();
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		// gone with its floor: the flint drops, and any water it lay in stays (Level.destroyBlock)
		if (!state.canSurvive(level, pos))
			return Blocks.AIR.defaultBlockState();
		if (state.getValue(WATERLOGGED))
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		Vec3 offset = state.getOffset(level, pos);
		return SHAPES[state.getValue(PIECES) - 1][turns(state.getValue(FACING))].move(offset.x, offset.y, offset.z);
	}

	/** Quarter turns clockwise from north. */
	public static int turns(Direction facing) {
		return switch (facing) {
			case EAST -> 1;
			case SOUTH -> 2;
			case WEST -> 3;
			default -> 0;
		};
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** A schematicannon lays a flint for each lump. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, new ItemStack(Items.FLINT, state.getValue(PIECES)));
	}

	/** Two pixels at most, so four lumps stay inside their block. */
	@Override
	public float getMaxHorizontalOffset() {
		return 0.125f;
	}

	/** Flint is its item: what picking it gives, and what flint used on it adds to. */
	@Override
	public Item asItem() {
		return Items.FLINT;
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
		return new ItemStack(Items.FLINT);
	}
}
