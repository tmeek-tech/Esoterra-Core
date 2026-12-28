package com.mcremix.moon;

import java.util.List;

import com.google.common.collect.ImmutableMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The metal of an iron meteorite (0.160.0). Where one lies on the moon ({@link Meteorite}) its lump is cut to half
 * blocks, so that it stands torn and lopsided rather than as a heap of cubes: a block of it has any of its eight
 * corners, each half a block across. Set down by a player it is a whole block. It breaks into its pieces, one for each
 * upright quarter with any metal in it, so a whole block gives back the four it is made of.
 */
public class IronMeteoriteBlock extends Block {
	/** Its corners, in the order of their bits in {@link Meteorite#corners}: 1 the east half, 2 the south, 4 the upper. */
	public static final List<BooleanProperty> CORNERS = List.of(corner("lower_north_west"), corner("lower_north_east"),
		corner("lower_south_west"), corner("lower_south_east"), corner("upper_north_west"), corner("upper_north_east"),
		corner("upper_south_west"), corner("upper_south_east"));
	/** All eight corners. */
	public static final int WHOLE = 0xFF;

	private final BlockState[] states = new BlockState[WHOLE + 1];
	private final ImmutableMap<BlockState, VoxelShape> shapes;

	private static BooleanProperty corner(String name) {
		return BooleanProperty.create(name);
	}

	public IronMeteoriteBlock(Properties properties) {
		super(properties);
		for (BlockState state : stateDefinition.getPossibleStates())
			states[corners(state)] = state;
		registerDefaultState(states[WHOLE]);
		shapes = getShapeForEachState(IronMeteoriteBlock::shapeOf);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		CORNERS.forEach(builder::add);
	}

	/** The block with these corners, a bit each. */
	public BlockState withCorners(int corners) {
		return states[corners & WHOLE];
	}

	/** Which corners a block of it has, a bit each. */
	public static int corners(BlockState state) {
		int corners = 0;
		for (int i = 0; i < 8; i++)
			if (state.getValue(CORNERS.get(i)))
				corners |= 1 << i;
		return corners;
	}

	private static VoxelShape shapeOf(BlockState state) {
		int corners = corners(state);
		VoxelShape shape = corners == WHOLE ? Shapes.block() : Shapes.empty();
		if (corners != WHOLE)
			for (int i = 0; i < 8; i++)
				if ((corners >> i & 1) != 0) {
					int x = 8 * (i & 1), y = 8 * (i >> 2 & 1), z = 8 * (i >> 1 & 1);
					shape = Shapes.or(shape, box(x, y, z, x + 8, y + 8, z + 8));
				}
		return shape.optimize();
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.get(state);
	}

	@Override
	public boolean useShapeForLightOcclusion(BlockState state) {
		return corners(state) != WHOLE;
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** Each corner carried round with the block: a quarter turn clockwise takes north-west to north-east. */
	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		int corners = corners(state);
		int turns = switch (rotation) {
			case CLOCKWISE_90 -> 1;
			case CLOCKWISE_180 -> 2;
			case COUNTERCLOCKWISE_90 -> 3;
			default -> 0;
		};
		for (int t = 0; t < turns; t++) {
			int turned = 0;
			for (int i = 0; i < 8; i++)
				if ((corners >> i & 1) != 0) {
					int east = i & 1, south = i >> 1 & 1;
					turned |= 1 << (1 - south | east << 1 | i & 4); // (x, z) to (1 - z, x)
				}
			corners = turned;
		}
		return withCorners(corners);
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE)
			return state;
		int flip = mirror == Mirror.FRONT_BACK ? 1 : 2, corners = corners(state), mirrored = 0; // east-west, north-south
		for (int i = 0; i < 8; i++)
			if ((corners >> i & 1) != 0)
				mirrored |= 1 << (i ^ flip);
		return withCorners(mirrored);
	}
}
