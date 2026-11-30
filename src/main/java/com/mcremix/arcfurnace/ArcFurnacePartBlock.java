package com.mcremix.arcfurnace;

import java.util.List;

import com.mcremix.fluids.Patina;
import com.mcremix.registry.ModBlockEntities;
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
 * Every block of an Arc Furnace but its core (0.49.0): each draws its share of the deck, the gantry and the bus bars,
 * has its share of the furnace's shape and passes on whatever is asked of it to the core
 * ({@link ArcFurnacePartBlockEntity}), so a funnel, pipe or hand on any of them reaches the furnace. Taking one away
 * (since 0.63.0) turns the rest back into what they were built from, and it drops what was built into its place.
 */
public class ArcFurnacePartBlock extends Block implements IBE<ArcFurnacePartBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, ArcFurnaceLayout.PARTS - 1);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Set on the vessel's blocks while the arc burns, so the glow lights round it. */
	public static final BooleanProperty LIT = ArcFurnaceBlock.LIT;

	public ArcFurnacePartBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH)
			.setValue(LIT, false).setValue(Patina.PROPERTY, Patina.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PART, FACING, LIT, Patina.PROPERTY));
	}

	public static int part(BlockState state) {
		return state.getValue(PART);
	}

	/** The furnace's square's lowest north-west corner. */
	public static BlockPos origin(BlockPos pos, BlockState state) {
		return ArcFurnaceLayout.origin(pos, part(state), state.getValue(FACING));
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return ArcFurnaceParts.use(level, pos, player, hand, hit);
	}

	/**
	 * Taking one away turns the rest of the furnace back into what it was built from. Not while moving, when Create
	 * lifts a contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		ArcFurnaceLayout.BLUEPRINT.removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** What was built into its place: a girder, a casing, an industrial iron block, or nothing for an open cell. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return ArcFurnaceLayout.BLUEPRINT.drops(state, params);
	}

	/** Weathered, waxed or scraped, the whole furnace follows. */
	@Override
	@SuppressWarnings("deprecation")
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (old.is(this) && old.getValue(Patina.PROPERTY) != state.getValue(Patina.PROPERTY))
			ArcFurnaceParts.patinaChanged(level, origin(pos, state), state.getValue(FACING),
				state.getValue(Patina.PROPERTY));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return ArcFurnaceLayout.BLUEPRINT.pick(state);
	}

	/** Every block of a furnace holds on to the rest, so a contraption that takes one takes it all. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (!ArcFurnaceParts.isFurnace(state))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos next = pos.relative(direction);
			BlockState there = level.getBlockState(next);
			if (!ArcFurnaceParts.isFurnace(there))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos core = ArcFurnaceParts.corePos(level, pos);
			return core != null && core.equals(ArcFurnaceParts.corePos(level, next))
				? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS;
		});
	}

	// ------------------------------------------------------------------------------------------------ looks

	/** Only the core weathers, for the whole furnace. */
	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return false;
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
		return ArcFurnaceLayout.shape(part(state), state.getValue(FACING));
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
	public Class<ArcFurnacePartBlockEntity> getBlockEntityClass() {
		return ArcFurnacePartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ArcFurnacePartBlockEntity> getBlockEntityType() {
		return ModBlockEntities.ARC_FURNACE_PART.get();
	}
}
