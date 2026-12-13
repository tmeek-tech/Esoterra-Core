package com.mcremix.accelerator;

import java.util.Locale;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bending Magnet (0.135.0, card 144's pick: a bending magnet for each turn): a dipole whose field bends the beam round
 * a corner, in from one side and out of the side beside it. Set down at the end of a beamline it turns the beam off to
 * its placer's right (left while sneaking); a wrench turns it to the next corner.
 */
public class BendingMagnetBlock extends Block implements IWrenchable {
	/** The two sides the beam goes through, clockwise from north. */
	public enum Corner implements StringRepresentable {
		NORTH_EAST(Direction.NORTH, Direction.EAST), EAST_SOUTH(Direction.EAST, Direction.SOUTH),
		SOUTH_WEST(Direction.SOUTH, Direction.WEST), WEST_NORTH(Direction.WEST, Direction.NORTH);

		public final Direction a, b;

		Corner(Direction a, Direction b) {
			this.a = a;
			this.b = b;
		}

		public boolean opens(Direction side) {
			return side == a || side == b;
		}

		/** The side the beam goes out of, in at {@code in}. */
		public Direction other(Direction in) {
			return in == a ? b : a;
		}

		/** The corner a quarter turn clockwise. */
		public Corner next() {
			return values()[(ordinal() + 1) % 4];
		}

		public static Corner of(Direction one, Direction two) {
			for (Corner corner : values())
				if (corner.opens(one) && corner.opens(two))
					return corner;
			return NORTH_EAST;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Corner> CORNER = EnumProperty.create("corner", Corner.class);

	private static final VoxelShape SHAPE = Shapes.or(box(1, 1, 1, 15, 15, 15));

	public BendingMagnetBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(CORNER, Corner.NORTH_EAST));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(CORNER));
	}

	/**
	 * Joined to the beamline beside it: in from the side where it ends and out of the side to its placer's right (left
	 * while sneaking), or round the corner between two lines it joins.
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction looking = context.getHorizontalDirection();
		Player player = context.getPlayer();
		boolean left = player != null && player.isShiftKeyDown();
		Direction in = null;
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (Beamline.opens(level, pos.relative(side), side.getOpposite())) {
				if (in != null && in.getAxis() != side.getAxis())
					return defaultBlockState().setValue(CORNER, Corner.of(in, side));
				if (in == null)
					in = side;
			}
		if (in == null)
			in = looking.getOpposite();
		// going the way it came in, the beam turns off to the right: clockwise of its way
		Direction going = in.getOpposite();
		Direction out = left ? going.getCounterClockWise() : going.getClockWise();
		return defaultBlockState().setValue(CORNER, Corner.of(in, out));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		Corner corner = state.getValue(CORNER);
		return state.setValue(CORNER, Corner.of(rotation.rotate(corner.a), rotation.rotate(corner.b)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		Corner corner = state.getValue(CORNER);
		return state.setValue(CORNER, Corner.of(mirror.mirror(corner.a), mirror.mirror(corner.b)));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		if (!level.isClientSide) {
			level.setBlock(context.getClickedPos(), state.setValue(CORNER, state.getValue(CORNER).next()),
				Block.UPDATE_ALL);
			IWrenchable.playRotateSound(level, context.getClickedPos());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}
}
