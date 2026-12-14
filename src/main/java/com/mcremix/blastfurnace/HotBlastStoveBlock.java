package com.mcremix.blastfurnace;

import java.util.List;

import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModTags;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraftforge.common.ToolActions;

/**
 * A hot blast stove's blocks (0.53.0): the parts of one stove, built block by block since 0.63.0, from stone bricks,
 * steel casing and a steel pipe since 0.70.0 ({@link HotBlastStove#BLUEPRINT}); taking one away turns the rest back
 * into what they were built from, as a blast furnace's sections do. Each layer's north-west part draws it; every part
 * has the same block entity, which hands on to the core in the plinth whatever is asked of it
 * ({@link HotBlastStoveBlockEntity}). Flint and steel or a fire charge lights it, a shovel puts it out, an empty hand
 * takes out the carbon black it cracks, and a redstone signal into its plinth shuts its burner and its air (0.142.0).
 */
public class HotBlastStoveBlock extends Block implements IBE<HotBlastStoveBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, HotBlastStove.PARTS - 1);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Set on the plinth's blocks while it burns, so its burner glows. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public HotBlastStoveBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH)
			.setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PART, FACING, LIT));
	}

	/** How much light a part gives: the plinth glows a little while it burns. */
	public static int light(BlockState state) {
		return state.getValue(LIT) ? 7 : 0;
	}

	// ------------------------------------------------------------------------------------------------ parts

	public static int part(BlockState state) {
		return state.getValue(PART);
	}

	public static Direction facing(BlockState state) {
		return state.getValue(FACING);
	}

	/** The stove's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, BlockState state) {
		return HotBlastStove.origin(pos, part(state), facing(state));
	}

	/** The core, which keeps everything the stove holds and does its work. */
	public static BlockPos corePos(BlockPos pos, BlockState state) {
		return origin(pos, state).offset(HotBlastStove.offset(HotBlastStove.CORE, facing(state)));
	}

	public static boolean isCore(BlockState state) {
		return part(state) == HotBlastStove.CORE;
	}

	/** A part of a stove facing this way. */
	public BlockState partState(int part, Direction facing) {
		return defaultBlockState().setValue(PART, part).setValue(FACING, facing);
	}

	/** Whether the block at {@code pos} is the part of the stove at {@code origin} facing so that belongs there. */
	public boolean holds(BlockGetter level, BlockPos origin, Direction facing, int part, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(this) && part(state) == part && facing(state) == facing && origin(pos, state).equals(origin);
	}

	/** Sets a whole stove down formed, with no questions asked, as a structure or a test would; returns its core. */
	public BlockPos build(Level level, BlockPos origin, Direction facing) {
		return HotBlastStove.BLUEPRINT.build(level, origin, facing);
	}

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Taking one part away turns the rest of the stove back into what it was built from, and the part taken drops what
	 * was built into its place. Not while moving, when Create lifts a contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		HotBlastStove.BLUEPRINT.removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** What was built into its place: a steel pipe, a stone brick, a steel casing, or nothing for its cone. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return HotBlastStove.BLUEPRINT.drops(state, params);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return HotBlastStove.BLUEPRINT.pick(state);
	}

	/** Every part of a stove holds on to the rest, so a contraption that takes one takes the stove. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (!(state.getBlock() instanceof HotBlastStoveBlock block))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos next = pos.relative(direction);
			BlockState there = level.getBlockState(next);
			if (!there.is(block) || !origin(next, there).equals(origin(pos, state)) || facing(there) != facing(state))
				return BlockMovementChecks.CheckResult.PASS;
			return BlockMovementChecks.CheckResult.SUCCESS;
		});
	}

	// ------------------------------------------------------------------------------------------------ hands

	/** Flint and steel or a fire charge lights it, a shovel puts it out, an empty hand takes out its carbon black. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!(level.getBlockEntity(corePos(pos, state)) instanceof HotBlastStoveBlockEntity stove))
			return InteractionResult.PASS;
		if (held.isEmpty() && !stove.carbonBlack().isEmpty()) {
			if (!level.isClientSide) {
				player.getInventory().placeItemBackInInventory(stove.takeCarbonBlack());
				level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.4f, 1.4f);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (held.is(ModTags.Items.FURNACE_LIGHTERS)) {
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			boolean flint = held.isDamageableItem();
			level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE,
				SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.4f + 0.8f);
			// with no air or no gas it doesn't catch, and says nothing of why (Taran asked for no pop-up)
			if (stove.isLit() || stove.light() != null)
				return InteractionResult.SUCCESS;
			if (flint)
				held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
			else if (!player.isCreative())
				held.shrink(1);
			return InteractionResult.SUCCESS;
		}
		if (stove.isLit() && held.canPerformAction(ToolActions.SHOVEL_DIG)) {
			if (!level.isClientSide) {
				stove.douse();
				held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	/** A redstone signal coming or going at its plinth is looked for at once. */
	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (!level.isClientSide && HotBlastStove.base(part(state))
			&& level.getBlockEntity(corePos(pos, state)) instanceof HotBlastStoveBlockEntity stove)
			stove.rescanSoon();
	}

	// ------------------------------------------------------------------------------------------------ looks

	/** Only the core ticks, for the whole stove. */
	@Override
	public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return isCore(state) ? IBE.super.getTicker(level, state, type) : null;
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
		return HotBlastStove.shape(part(state), facing(state));
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** A comparator against it reads how hot its bricks are, 15 at their hottest. */
	@Override
	@SuppressWarnings("deprecation")
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(corePos(pos, state)) instanceof HotBlastStoveBlockEntity stove ? stove.signal() : 0;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	/**
	 * Mirrored, as a schematic or a structure can be, a stove is the same stove faced the mirrored way: each part takes
	 * the place of the one beside it across its middle, so its parts still make one whole.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE)
			return state;
		BlockPos local = HotBlastStove.local(part(state));
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
			.setValue(PART, HotBlastStove.part(1 - local.getX(), local.getY(), local.getZ()));
	}

	@Override
	public Class<HotBlastStoveBlockEntity> getBlockEntityClass() {
		return HotBlastStoveBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends HotBlastStoveBlockEntity> getBlockEntityType() {
		return ModBlastFurnace.STOVE_BE.get();
	}
}
