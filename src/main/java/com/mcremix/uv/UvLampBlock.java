package com.mcremix.uv;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A UV Lamp set down (0.158.0): an aluminium case with a tube of mercury vapour across its open front. On a floor it
 * stands on its feet and shines the way whoever set it down faces ({@link #STANDING}); on a wall or a ceiling its handle
 * folds back into a bracket and it shines straight out. A hand switches it, and so does redstone, as it switches a
 * trapdoor: a signal lights it and its end puts it out. A wrench turns it, or lays a standing one on its back to shine
 * up.
 */
public class UvLampBlock extends Block implements EntityBlock, IWrenchable {
	/** The way it shines. */
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	/** On its feet, shining to one side, rather than held by its back. */
	public static final BooleanProperty STANDING = BooleanProperty.create("standing");

	/** Its case and handle standing, and its case on its bracket, both shining north (tools/gen_uv.py models them). */
	private static final double[][] ON_FEET = { { 2, 0, 5, 14, 9, 11 }, { 4, 9, 7, 12, 12, 9 } },
		ON_BRACKET = { { 2, 4, 9, 14, 12, 15 }, { 4, 6, 15, 12, 10, 16 } };
	/** Filled as shapes are asked for, by the server and, in single player, the client at once. */
	private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

	public UvLampBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(STANDING, true)
			.setValue(LIT, false).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, STANDING, LIT, POWERED);
	}

	/** Where the light leaves a lamp at {@code pos}: the middle of its tube, just behind its open front. */
	public static Vec3 lens(BlockState state, BlockPos pos) {
		Vec3 out = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
		return state.getValue(STANDING)
			? new Vec3(pos.getX() + 0.5, pos.getY() + 5 / 16.0, pos.getZ() + 0.5).add(out.scale(2 / 16.0))
			: Vec3.atCenterOf(pos).subtract(out.scale(2 / 16.0));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
		return defaultBlockState().setValue(STANDING, face == Direction.UP)
			.setValue(FACING, face == Direction.UP ? context.getHorizontalDirection() : face)
			.setValue(POWERED, powered).setValue(LIT, powered);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		// one that can place more, or a wrench, does its own work
		if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			boolean on = !state.getValue(LIT);
			level.setBlock(pos, state.setValue(LIT, on), UPDATE_ALL);
			UvLampItem.click(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, on, SoundSource.BLOCKS);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		if (level.isClientSide)
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if (powered == state.getValue(POWERED))
			return;
		if (powered != state.getValue(LIT))
			UvLampItem.click(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, powered, SoundSource.BLOCKS);
		level.setBlock(pos, state.setValue(POWERED, powered).setValue(LIT, powered), UPDATE_ALL);
	}

	/** From above or below it turns; from a side a standing one is laid on its back, and one lying there stood up. */
	@Override
	public BlockState getRotatedBlockState(BlockState state, Direction targetedFace) {
		Direction facing = state.getValue(FACING);
		if (state.getValue(STANDING))
			return targetedFace.getAxis() == Direction.Axis.Y ? state.setValue(FACING, facing.getClockWise())
				: state.setValue(STANDING, false).setValue(FACING, Direction.UP);
		if (facing == Direction.UP && targetedFace.getAxis() != Direction.Axis.Y)
			return state.setValue(STANDING, true).setValue(FACING, targetedFace);
		return state;
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.computeIfAbsent(state, UvLampBlock::shape);
	}

	private static VoxelShape shape(BlockState state) {
		VoxelShape shape = Shapes.empty();
		for (double[] b : state.getValue(STANDING) ? ON_FEET : ON_BRACKET)
			shape = Shapes.or(shape, turned(b, state.getValue(FACING)));
		return shape.optimize();
	}

	/** A box of the lamp shining north, turned as its blockstate turns its model to shine {@code facing}. */
	private static VoxelShape turned(double[] b, Direction facing) {
		return switch (facing) {
			case SOUTH -> box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
			case EAST -> box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
			case WEST -> box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
			case DOWN -> box(b[0], b[2], 16 - b[4], b[3], b[5], 16 - b[1]);
			case UP -> box(b[0], 16 - b[5], b[1], b[3], 16 - b[2], b[4]);
			default -> box(b[0], b[1], b[2], b[3], b[4], b[5]);
		};
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new UvLampBlockEntity(pos, state);
	}
}
