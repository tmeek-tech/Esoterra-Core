package com.mcremix.accelerator;

import java.util.List;

import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Every block of one of the cyclotron's formed multiblocks but its heart (0.135.0): each draws its share of the whole,
 * has its share of its shape and hands on whatever is asked of it to the heart ({@link FormedPartBlockEntity}). Taking
 * one away turns the rest back into what they were built from, and it drops what was built into its place. Each kind
 * names its own {@code part} property, sized to its parts.
 */
public abstract class FormedPartBlock extends Block implements FormedBlock, IBE<FormedPartBlockEntity>, IWrenchable {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Set on the parts that glow while the beam runs. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	protected FormedPartBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(partProperty(), 0).setValue(FACING, Direction.NORTH)
			.setValue(LIT, false));
	}

	/** Its kind's {@code part} property: a static field, as this is asked before the block is made. */
	protected abstract IntegerProperty partProperty();

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(partProperty(), FACING, LIT));
	}

	@Override
	public int part(BlockState state) {
		return state.getValue(partProperty());
	}

	@Override
	public Direction facing(BlockState state) {
		return state.getValue(FACING);
	}

	/** The glow of a lit part. */
	public static int light(BlockState state) {
		return state.getValue(LIT) ? 7 : 0;
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		FormedHeart heart = FormedBlock.heartOf(level, pos);
		return heart == null ? InteractionResult.PASS : heart.use(player, hand);
	}

	/**
	 * Taking one away turns the rest back into what they were built from. Not while moving, when Create lifts a
	 * contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		blueprint(state).removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** What was built into its place, or nothing for a cell left open. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return blueprint(state).drops(state, params);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return blueprint(state).pick(state);
	}

	/** Every block of a formed multiblock holds on to the rest, so a contraption that takes one takes it all. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (!(state.getBlock() instanceof FormedBlock))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos next = pos.relative(direction);
			BlockPos heart = FormedBlock.heartPosOf(level, pos);
			return heart != null && heart.equals(FormedBlock.heartPosOf(level, next))
				? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS;
		});
	}

	/** Only the heart ticks. */
	@Override
	public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return null;
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return footprint().shape(part(state), state.getValue(FACING));
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public Class<FormedPartBlockEntity> getBlockEntityClass() {
		return FormedPartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FormedPartBlockEntity> getBlockEntityType() {
		return ModAccelerator.FORMED_PART_BE.get();
	}
}
