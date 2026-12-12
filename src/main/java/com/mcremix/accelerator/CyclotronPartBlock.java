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
 * Every block of a cyclotron but its core (0.134.0): each draws its share of the yoke, the coils and the machines in its
 * sides, has its share of the cyclotron's shape and passes on whatever is asked of it to the core
 * ({@link CyclotronPartBlockEntity}), so a funnel, pipe or hand on any of them reaches the cyclotron. Taking one away
 * turns the rest back into what they were built from, and it drops what was built into its place.
 */
public class CyclotronPartBlock extends Block implements IBE<CyclotronPartBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, CyclotronLayout.PARTS - 1);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty SUPERCONDUCTING = CyclotronBlock.SUPERCONDUCTING;
	public static final BooleanProperty LIT = CyclotronBlock.LIT;

	public CyclotronPartBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH)
			.setValue(SUPERCONDUCTING, false).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PART, FACING, SUPERCONDUCTING, LIT));
	}

	public static int part(BlockState state) {
		return state.getValue(PART);
	}

	/** The glow of a lit target chamber, ion source or viewport. */
	public static int light(BlockState state) {
		return state.getValue(LIT) ? 7 : 0;
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return CyclotronParts.use(level, pos, player, hand, hit);
	}

	/**
	 * Taking one away turns the rest of the cyclotron back into what it was built from. Not while moving, when Create
	 * lifts a contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		CyclotronLayout.blueprint(state).removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** What was built into its place: an industrial iron block, a coil, a machine, or nothing for an open cell. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return CyclotronLayout.blueprint(state).drops(state, params);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return CyclotronLayout.blueprint(state).pick(state);
	}

	/** Every block of a cyclotron holds on to the rest, so a contraption that takes one takes it all. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (!CyclotronParts.isCyclotron(state))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos next = pos.relative(direction);
			BlockState there = level.getBlockState(next);
			if (!CyclotronParts.isCyclotron(there))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos core = CyclotronParts.corePos(level, pos);
			return core != null && core.equals(CyclotronParts.corePos(level, next))
				? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS;
		});
	}

	/** Only the core ticks. */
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
		return CyclotronLayout.shape(part(state), state.getValue(FACING));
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
	public Class<CyclotronPartBlockEntity> getBlockEntityClass() {
		return CyclotronPartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CyclotronPartBlockEntity> getBlockEntityType() {
		return ModAccelerator.CYCLOTRON_PART_BE.get();
	}
}
