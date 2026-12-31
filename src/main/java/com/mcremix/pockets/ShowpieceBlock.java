package com.mcremix.pockets;

import javax.annotation.Nullable;

import com.mcremix.registry.ModPockets;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The finest thing in a crystal pocket (0.170.0), one to each: its mineral's best crystals, whole, on a piece of the rock
 * they grew from. It always comes away in one piece, whatever breaks it. Struck, touched or powered by redstone it rings a
 * note of its own, the heavier its mineral the lower, and the eight together are a scale: bismuth's is the C at the
 * bottom of it and celestine's the C at the top.
 */
public class ShowpieceBlock extends Block implements SimpleWaterloggedBlock {
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	/** How much light one gives. */
	public static final int LIGHT = 12;

	private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

	public final PocketKind kind;

	public ShowpieceBlock(Properties properties, PocketKind kind) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false)
			.setValue(WATERLOGGED, false));
	}

	/** How much higher than the lowest one's this one's note is, as a sample's speed: 1 to 2, an octave. */
	public static float pitch(PocketKind kind) {
		return (float) Math.pow(2, kind.note() / 12.0);
	}

	/** Rings it once: heard as far as a note block, and seen. */
	public void ring(Level level, BlockPos pos, @Nullable Player player) {
		if (!(level instanceof ServerLevel server))
			return;
		server.playSound(null, pos, ModPockets.SHOWPIECE_NOTE.get(), SoundSource.RECORDS, 3, pitch(kind));
		server.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.9, pos.getZ() + 0.5, 0, kind.note() / 24.0,
			0, 0, 1);
		server.gameEvent(player, GameEvent.NOTE_BLOCK_PLAY, pos);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive())
			return InteractionResult.PASS;
		ring(level, pos, player);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void attack(BlockState state, Level level, BlockPos pos, Player player) {
		ring(level, pos, player);
	}

	/** Once each time redstone comes on, as a note block. */
	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved) {
		boolean powered = level.hasNeighborSignal(pos);
		if (powered == state.getValue(POWERED))
			return;
		if (powered)
			ring(level, pos, null);
		level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		for (int n = 0; n < 2; n++)
			Glints.on(level, SHAPE.bounds().expandTowards(0, 0.7, 0).move(pos), random, kind.glint);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, POWERED, WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()))
			.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos,
		BlockPos neighbourPos) {
		if (state.getValue(WATERLOGGED))
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
