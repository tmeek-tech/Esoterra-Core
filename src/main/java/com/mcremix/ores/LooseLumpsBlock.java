package com.mcremix.ores;

import javax.annotation.Nullable;

import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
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
 * Lumps lying loose on the ground, one to three to a block, each its own item: picked up by hand at once, set back
 * down, and one used on a block of them adds one, as loose flint does. They need a solid floor, lie a little off the
 * middle of their block and are never in the way of anyone walking or swimming over them. The deep sea floor's
 * manganese nodules ({@link com.mcremix.hardmetals.ManganeseNoduleBlock}, 0.127.0) and the pieces of the moon's
 * meteorites ({@link com.mcremix.moon.MeteoriticIronBlock}, 0.160.0).
 */
public abstract class LooseLumpsBlock extends Block implements SimpleWaterloggedBlock, SpecialBlockItemRequirement {
	public static final int MAX_PIECES = 3;
	public static final IntegerProperty PIECES = IntegerProperty.create("pieces", 1, MAX_PIECES);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/** By count, then by quarter turns clockwise from north, as the blockstate turns the model (y 0, 90, 180, 270). */
	private final VoxelShape[][] shapes = new VoxelShape[MAX_PIECES][4];

	/**
	 * @param lumps each count's lumps facing north, as their models have them: the box round each, in pixels, from x and
	 *              z to x and z, and its height
	 */
	protected LooseLumpsBlock(Properties properties, int[][][] lumps) {
		super(properties);
		for (int n = 0; n < MAX_PIECES; n++)
			for (int turns = 0; turns < 4; turns++) {
				VoxelShape shape = Shapes.empty();
				for (int[] lump : lumps[n]) {
					int x0 = lump[0], z0 = lump[1], x1 = lump[2], z1 = lump[3];
					for (int t = 0; t < turns; t++) { // a quarter turn clockwise seen from above: (x, z) to (16 - z, x)
						int nx0 = 16 - z1, nx1 = 16 - z0;
						z0 = x0;
						z1 = x1;
						x0 = nx0;
						x1 = nx1;
					}
					shape = Shapes.or(shape, box(x0, 0, z0, x1, lump[4], z1));
				}
				shapes[n][turns] = shape.optimize();
			}
		registerDefaultState(stateDefinition.any().setValue(PIECES, 1).setValue(FACING, Direction.NORTH)
			.setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PIECES, FACING, WATERLOGGED);
	}

	/** A lump used on a block of them adds one; anywhere else it goes down alone, in water if there is water. */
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
		// gone with its floor: its lumps drop, and any water they lay in stays (Level.destroyBlock)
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
		return shapes[state.getValue(PIECES) - 1][turns(state.getValue(FACING))].move(offset.x, offset.y, offset.z);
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

	/** A schematicannon lays an item for each lump. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, new ItemStack(asItem(), state.getValue(PIECES)));
	}

	/** A pixel at most, so the lumps stay inside their block whichever way they lie. */
	@Override
	public float getMaxHorizontalOffset() {
		return 0.0625f;
	}
}
