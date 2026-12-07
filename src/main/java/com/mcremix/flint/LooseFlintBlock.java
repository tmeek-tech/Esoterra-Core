package com.mcremix.flint;

import javax.annotation.Nullable;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flint set down on the ground, or lying loose on a cave floor near the surface (0.108.0, Taran's ask): since 0.108.1
 * one flat flake a block, as Taran picked. It has no item of its own: flint places it ({@link LooseFlint#place}),
 * picking it shows flint, and breaking it, by hand and at once, gives the flint back. It needs a solid floor under it,
 * lies a little off the middle of its block, and is never in the way of anyone walking. Which way it lies is part of its
 * state, so its outline turns with the flake (a model picked at random per spot would leave the outline behind).
 */
public class LooseFlintBlock extends Block implements SimpleWaterloggedBlock {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/** The flake's box facing north, in pixels, as tools/gen_early.py draws it (flake_bounds): x0, z0, x1, z1. */
	public static final int[] FLAKE = { 4, 3, 13, 13 };
	/** A pixel high, as the flake lies. */
	public static final int HEIGHT = 1;
	/** By quarter turns clockwise from north, as the blockstate turns the model (y 0, 90, 180, 270). */
	private static final VoxelShape[] SHAPES = new VoxelShape[4];
	static {
		int x0 = FLAKE[0], z0 = FLAKE[1], x1 = FLAKE[2], z1 = FLAKE[3];
		for (int turns = 0; turns < 4; turns++) {
			SHAPES[turns] = box(x0, 0, z0, x1, HEIGHT, z1);
			// a quarter turn clockwise seen from above: (x, z) to (16 - z, x)
			int nx0 = 16 - z1, nx1 = 16 - z0;
			z0 = x0;
			z1 = x1;
			x0 = nx0;
			x1 = nx1;
		}
	}

	public LooseFlintBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, WATERLOGGED);
	}

	/** It goes down turned to the one setting it down, and in water if there is water. */
	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(WATERLOGGED, water);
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
		return SHAPES[turns(state.getValue(FACING))].move(offset.x, offset.y, offset.z);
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

	/** Two pixels at most, so the flake stays inside its block whichever way it lies. */
	@Override
	public float getMaxHorizontalOffset() {
		return 0.125f;
	}

	/** Flint is its item: what picking it gives, and what a schematicannon lays it with. */
	@Override
	public Item asItem() {
		return Items.FLINT;
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
		return new ItemStack(Items.FLINT);
	}
}
