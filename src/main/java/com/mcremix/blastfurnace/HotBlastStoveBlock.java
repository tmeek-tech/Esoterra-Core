package com.mcremix.blastfurnace;

import java.util.List;

import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModTags;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.Blocks;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ToolActions;

/**
 * A hot blast stove's blocks (0.53.0): the parts of one stove, set down whole by its item ({@link HotBlastStoveItem})
 * and broken whole, as a blast furnace's sections are. Each layer's north-west part draws it; every part has the same
 * block entity, which hands on to the core in the plinth whatever is asked of it ({@link HotBlastStoveBlockEntity}).
 * Flint and steel or a fire charge lights it, a shovel puts it out.
 */
public class HotBlastStoveBlock extends Block implements IBE<HotBlastStoveBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, HotBlastStove.PARTS - 1);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Set on the plinth's blocks while it burns, so its burner glows. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** Set while a stove takes its other parts away, so they don't each do the same. */
	private static final ThreadLocal<Boolean> REMOVING = ThreadLocal.withInitial(() -> false);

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

	/** The core, which a broken stove drops from and a wrench picks it up from. */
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

	/** Sets a whole stove down with no questions asked, as a structure or a test would; returns its core. */
	public BlockPos build(Level level, BlockPos origin, Direction facing) {
		List<BlockPos> parts = HotBlastStove.parts(origin, facing);
		for (int part = 0; part < parts.size(); part++)
			level.setBlock(parts.get(part), partState(part, facing), Block.UPDATE_ALL);
		return parts.get(HotBlastStove.CORE);
	}

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Whatever takes one part away takes the rest, which drop nothing: the stove drops once, from the part that was
	 * broken (every part's loot is the stove's item), or from its core, broken by a player ({@link #playerWillDestroy}).
	 * Not while moving, when Create lifts a contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!moving && !newState.is(this) && !level.isClientSide && !REMOVING.get()) {
			BlockPos origin = origin(pos, state);
			Direction facing = facing(state);
			REMOVING.set(true);
			try {
				for (int part = 0; part < HotBlastStove.PARTS; part++) {
					BlockPos at = origin.offset(HotBlastStove.offset(part, facing));
					if (!at.equals(pos) && holds(level, origin, facing, part, at))
						level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			} finally {
				REMOVING.set(false);
			}
		}
		IBE.onRemove(state, level, pos, newState);
	}

	/** Broken anywhere by a player, it drops from its core, as if that were broken. */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && !isCore(state)) {
			BlockPos core = corePos(pos, state);
			BlockState coreState = level.getBlockState(core);
			if (coreState.is(this))
				level.destroyBlock(core, !player.isCreative() && player.hasCorrectToolForDrops(coreState), player);
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/** A wrench picks up the whole stove from any part, as if from its core. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		if (isCore(state))
			return IWrenchable.super.onSneakWrenched(state, context);
		BlockPos core = corePos(context.getClickedPos(), state);
		BlockState coreState = context.getLevel().getBlockState(core);
		if (!coreState.is(this))
			return InteractionResult.PASS;
		return IWrenchable.super.onSneakWrenched(coreState, new UseOnContext(context.getLevel(), context.getPlayer(),
			context.getHand(), context.getItemInHand(),
			new BlockHitResult(context.getClickLocation(), context.getClickedFace(), core, context.isInside())));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return new ItemStack(this);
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

	/** Flint and steel or a fire charge lights it, a shovel puts it out. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!(level.getBlockEntity(corePos(pos, state)) instanceof HotBlastStoveBlockEntity stove))
			return InteractionResult.PASS;
		if (held.is(ModTags.Items.FURNACE_LIGHTERS)) {
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			boolean flint = held.isDamageableItem();
			level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE,
				SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.4f + 0.8f);
			if (stove.isLit())
				return InteractionResult.SUCCESS;
			Component why = stove.light();
			if (why != null) {
				player.displayClientMessage(why, true);
				return InteractionResult.SUCCESS;
			}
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
