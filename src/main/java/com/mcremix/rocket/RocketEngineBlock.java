package com.mcremix.rocket;

import javax.annotation.Nullable;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Rocket Engine (0.46.0): two blocks tall, a copper combustion chamber and turbopump ({@link DoubleBlockHalf#UPPER})
 * over a steel bell nozzle pointing down ({@link DoubleBlockHalf#LOWER}). Placed and broken as one, like a door, but
 * neither half needs the other to stay put, so a rocket setting itself down block by block never loses one. The halves
 * always ride a contraption together. It burns while {@link #LIT}, Blazing hot: the rocket's Flight Computer lights it
 * three seconds before lift-off, and it goes out when the rocket lands.
 */
public class RocketEngineBlock extends Block implements IWrenchable {
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	private static final VoxelShape NOZZLE = Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(2, 4, 2, 14, 8, 14),
		Block.box(3.5, 8, 3.5, 12.5, 12, 12.5), Block.box(5, 12, 5, 11, 16, 11));
	private static final VoxelShape CHAMBER = Shapes.or(Block.box(4, 0, 4, 12, 3, 12), Block.box(3, 3, 3, 13, 13, 13),
		Block.box(1, 5, 5, 3, 11, 11), Block.box(5, 13, 5, 11, 16, 11));

	public RocketEngineBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(HALF, LIT));
	}

	public static boolean isEngine(BlockState state) {
		return state.getBlock() instanceof RocketEngineBlock;
	}

	/** The nozzle: one per engine, so counting these counts engines. */
	public static boolean isNozzle(BlockState state) {
		return isEngine(state) && state.getValue(HALF) == DoubleBlockHalf.LOWER;
	}

	public static boolean isLit(BlockState state) {
		return isEngine(state) && state.getValue(LIT);
	}

	/** Placed from its nozzle up, so there must be room for the chamber above. */
	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context))
			return null;
		return defaultBlockState();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
	}

	/**
	 * A creative player, or one without a pickaxe, takes the nozzle away with the chamber without it dropping, as a
	 * door's lower half goes.
	 */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		BlockPos below = pos.below();
		BlockState nozzle = level.getBlockState(below);
		if (!level.isClientSide && state.getValue(HALF) == DoubleBlockHalf.UPPER && isNozzle(nozzle)
			&& (player.isCreative() || !player.hasCorrectToolForDrops(nozzle))) {
			level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
			level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, below, Block.getId(nozzle));
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/**
	 * Whatever takes one half away takes the other: the chamber goes with the nozzle, and the nozzle, which drops the
	 * engine, breaks with the chamber. Not while moving, when Create lifts the halves one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!moving && !newState.is(this) && !level.isClientSide) {
			boolean upper = state.getValue(HALF) == DoubleBlockHalf.UPPER;
			BlockPos otherPos = upper ? pos.below() : pos.above();
			BlockState other = level.getBlockState(otherPos);
			if (isEngine(other) && other.getValue(HALF) != state.getValue(HALF)) {
				if (upper)
					level.destroyBlock(otherPos, true);
				else
					level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		super.onRemove(state, level, pos, newState, moving);
	}

	/** A wrench picks up the whole engine, from either half. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos below = context.getClickedPos().below();
			BlockState nozzle = context.getLevel().getBlockState(below);
			if (isNozzle(nozzle))
				return IWrenchable.super.onSneakWrenched(nozzle,
					new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(),
						new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
							below, context.isInside())));
		}
		return IWrenchable.super.onSneakWrenched(state, context);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? NOZZLE : CHAMBER;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** The chamber and its nozzle are one engine on any contraption. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (!isEngine(state))
				return CheckResult.PASS;
			Direction toOther = state.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
			return direction == toOther ? CheckResult.SUCCESS : CheckResult.PASS;
		});
	}
}
