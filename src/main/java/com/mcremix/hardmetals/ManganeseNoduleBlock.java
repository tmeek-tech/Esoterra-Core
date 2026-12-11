package com.mcremix.hardmetals;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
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
 * Manganese nodules lying loose on a deep ocean floor (0.127.0, the element goal's sixth stage, card 58's pick): black,
 * knobbly lumps of manganese and iron oxides that grew round a shark's tooth or a shell over millions of years, a few
 * millimetres in a million years, with cobalt, nickel and copper in them. They lie by the billion on the abyssal plains,
 * half sunk in the ooze ({@link ManganeseNoduleFeature}). One to three to a block, each nodule its own item: picked up
 * by hand at once, set back down, and a nodule used on a block of them adds one, as loose flint does. Leached in
 * sulfuric acid, they give manganese, and now and then a cobalt residue.
 */
public class ManganeseNoduleBlock extends Block implements SimpleWaterloggedBlock {
	public static final int MAX_PIECES = 3;
	public static final IntegerProperty PIECES = IntegerProperty.create("pieces", 1, MAX_PIECES);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/**
	 * Each count's lumps facing north, as tools/gen_hard_metals.py models them (NODULES): x and z of the corner nearest
	 * north-west, the side across, and the height, in pixels.
	 */
	public static final int[][][] LUMPS = {
		{ { 5, 5, 6, 4 } },
		{ { 3, 4, 5, 4 }, { 9, 8, 4, 3 } },
		{ { 2, 3, 5, 4 }, { 9, 4, 4, 3 }, { 5, 10, 4, 3 } } };
	/** By count, then by quarter turns clockwise from north, as the blockstate turns the model (y 0, 90, 180, 270). */
	private static final VoxelShape[][] SHAPES = new VoxelShape[MAX_PIECES][4];
	static {
		for (int n = 0; n < MAX_PIECES; n++)
			for (int turns = 0; turns < 4; turns++) {
				VoxelShape shape = Shapes.empty();
				for (int[] lump : LUMPS[n]) {
					int x0 = lump[0], z0 = lump[1], x1 = x0 + lump[2], z1 = z0 + lump[2];
					for (int t = 0; t < turns; t++) { // a quarter turn clockwise seen from above: (x, z) to (16 - z, x)
						int nx0 = 16 - z1, nx1 = 16 - z0;
						z0 = x0;
						z1 = x1;
						x0 = nx0;
						x1 = nx1;
					}
					shape = Shapes.or(shape, box(x0, 0, z0, x1, lump[3], z1));
				}
				SHAPES[n][turns] = shape.optimize();
			}
	}

	public ManganeseNoduleBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PIECES, 1).setValue(FACING, Direction.NORTH)
			.setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PIECES, FACING, WATERLOGGED);
	}

	/** A nodule used on a block of them adds one; anywhere else it goes down alone, in water if there is water. */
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
		if (context.getItemInHand().is(asItem()) && state.getValue(PIECES) < MAX_PIECES)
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
		if (!state.canSurvive(level, pos))
			return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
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

	/** Never in the way of anyone walking or swimming over them. */
	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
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

	/** A pixel at most, so the lumps stay inside their block whichever way they lie. */
	@Override
	public float getMaxHorizontalOffset() {
		return 0.0625f;
	}
}
