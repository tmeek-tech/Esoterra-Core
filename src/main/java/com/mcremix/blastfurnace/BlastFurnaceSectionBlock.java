package com.mcremix.blastfurnace;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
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
 * A blast furnace section's blocks (0.53.0): the parts of one section three blocks across, set down whole by its item
 * ({@link BlastFurnaceSectionItem}) and broken whole. The middle of each layer draws that layer (the hearth's front and
 * left too, for its runner and slag notch, which reach out past it); the rest draw nothing. Every part has the same
 * block entity, which hands on to the hearth's core whatever is asked of it ({@link BlastFurnaceBlockEntity}).
 * <p>
 * Flint and steel or a fire charge on any of it lights the furnace, a shovel puts it out; ore, coke and flux in the
 * hand go in at its top, and an empty hand takes slag from its hearth.
 */
public class BlastFurnaceSectionBlock extends Block implements IBE<BlastFurnaceBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, 17);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Set on the hearth's and bosh's blocks while the furnace burns, so its taphole and tuyeres glow. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** Set while a section takes its other parts away, so they don't each do the same. */
	private static final ThreadLocal<Boolean> REMOVING = ThreadLocal.withInitial(() -> false);
	private static final Map<Kind, BlastFurnaceSectionBlock> BY_KIND = new ConcurrentHashMap<>();

	public final Kind kind;

	public BlastFurnaceSectionBlock(Properties properties, Kind kind) {
		super(properties);
		this.kind = kind;
		BY_KIND.put(kind, this);
		registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH)
			.setValue(LIT, false));
	}

	public static BlastFurnaceSectionBlock hearth(Properties properties) {
		return new BlastFurnaceSectionBlock(properties, Kind.HEARTH);
	}

	public static BlastFurnaceSectionBlock bosh(Properties properties) {
		return new BlastFurnaceSectionBlock(properties, Kind.BOSH);
	}

	public static BlastFurnaceSectionBlock stack(Properties properties) {
		return new BlastFurnaceSectionBlock(properties, Kind.STACK);
	}

	public static BlastFurnaceSectionBlock top(Properties properties) {
		return new BlastFurnaceSectionBlock(properties, Kind.TOP);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PART, FACING, LIT));
	}

	/** How much light a part gives: the hearth and bosh glow a little while it burns. */
	public static int light(BlockState state) {
		return state.getValue(LIT) ? 7 : 0;
	}

	// ------------------------------------------------------------------------------------------------ parts

	public int part(BlockState state) {
		return Math.min(state.getValue(PART), kind.parts() - 1);
	}

	public Direction facing(BlockState state) {
		return state.getValue(FACING);
	}

	/** The section's lowest north-west corner, from one of its parts. */
	public BlockPos origin(BlockPos pos, BlockState state) {
		return BlastFurnaceSection.origin(pos, part(state), facing(state));
	}

	/** The part a broken section drops from, and a wrench picks it up from: the middle of its foot. */
	public BlockPos dropPos(BlockPos pos, BlockState state) {
		return origin(pos, state).offset(BlastFurnaceSection.offset(BlastFurnaceSection.DRAWN, facing(state)));
	}

	public boolean isDropPart(BlockState state) {
		return part(state) == BlastFurnaceSection.DRAWN;
	}

	/** Whether this is the hearth's core, which keeps everything the furnace holds and does its work. */
	public boolean isCore(BlockState state) {
		return kind == Kind.HEARTH && part(state) == BlastFurnaceSection.CORE;
	}

	/** A part of a section facing this way. */
	public BlockState partState(int part, Direction facing) {
		return defaultBlockState().setValue(PART, part).setValue(FACING, facing);
	}

	/** The block for a kind of section. */
	public static BlastFurnaceSectionBlock of(Kind kind) {
		return BY_KIND.get(kind);
	}

	@Nullable
	public static BlastFurnaceSectionBlock of(BlockState state) {
		return state.getBlock() instanceof BlastFurnaceSectionBlock block ? block : null;
	}

	/** Whether the block at {@code pos} is the part of the section at {@code origin} facing so that belongs there. */
	public boolean holds(BlockGetter level, BlockPos origin, Direction facing, int part, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(this) && part(state) == part && facing(state) == facing && origin(pos, state).equals(origin);
	}

	/** Sets a whole section down with no questions asked, as a structure or a test would. */
	public static void build(Level level, Kind kind, BlockPos origin, Direction facing) {
		BlastFurnaceSectionBlock block = of(kind);
		var parts = BlastFurnaceSection.parts(kind, origin, facing);
		for (int part = 0; part < parts.size(); part++)
			level.setBlock(parts.get(part), block.partState(part, facing), Block.UPDATE_ALL);
	}

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Whatever takes one part away takes the rest, which drop nothing: the section drops once, from the part that was
	 * broken (every part's loot is the section's item), so a drill or an explosion that takes any part leaves the item,
	 * or from the middle of its foot, broken by a player ({@link #playerWillDestroy}). Not while moving, when Create
	 * lifts a contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!moving && !newState.is(this) && !level.isClientSide && !REMOVING.get()) {
			BlockPos origin = origin(pos, state);
			Direction facing = facing(state);
			REMOVING.set(true);
			try {
				for (int part = 0; part < kind.parts(); part++) {
					BlockPos at = origin.offset(BlastFurnaceSection.offset(part, facing));
					if (!at.equals(pos) && holds(level, origin, facing, part, at))
						level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			} finally {
				REMOVING.set(false);
			}
		}
		IBE.onRemove(state, level, pos, newState);
	}

	/** Broken anywhere by a player, it drops from the middle of its foot, as if that were broken. */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && !isDropPart(state)) {
			BlockPos drop = dropPos(pos, state);
			BlockState dropState = level.getBlockState(drop);
			if (dropState.is(this))
				level.destroyBlock(drop, !player.isCreative() && player.hasCorrectToolForDrops(dropState), player);
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/** A wrench picks up the whole section from any part, as if from the middle of its foot. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		if (isDropPart(state))
			return IWrenchable.super.onSneakWrenched(state, context);
		BlockPos drop = dropPos(context.getClickedPos(), state);
		BlockState dropState = context.getLevel().getBlockState(drop);
		if (!dropState.is(this))
			return InteractionResult.PASS;
		return IWrenchable.super.onSneakWrenched(dropState, new UseOnContext(context.getLevel(), context.getPlayer(),
			context.getHand(), context.getItemInHand(),
			new BlockHitResult(context.getClickLocation(), context.getClickedFace(), drop, context.isInside())));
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

	/** Every part of a section holds on to the rest, so a contraption that takes one takes the section. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			BlastFurnaceSectionBlock block = of(state);
			if (block == null)
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos next = pos.relative(direction);
			BlockState there = level.getBlockState(next);
			if (!there.is(block) || !block.origin(next, there).equals(block.origin(pos, state))
				|| block.facing(there) != block.facing(state))
				return BlockMovementChecks.CheckResult.PASS;
			return BlockMovementChecks.CheckResult.SUCCESS;
		});
	}

	/**
	 * A section set on or taken off next to it, or a signal changing beside its hearth, has the furnace read itself over
	 * on its next tick rather than at its next look.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
		boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (level.isClientSide)
			return;
		BlastFurnaceBlockEntity core = BlastFurnaceBlockEntity.coreOf(level, pos);
		if (core != null)
			core.rescanSoon();
	}

	// ------------------------------------------------------------------------------------------------ hands

	/**
	 * Flint and steel or a fire charge lights the furnace, a shovel puts it out; at its top, what it smelts goes in from
	 * the hand; at its hearth, an empty hand takes slag out.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		BlastFurnaceBlockEntity core = BlastFurnaceBlockEntity.coreOf(level, pos);
		if (core == null) {
			// a lighter, or at a top what it would smelt, is told there is no furnace; anything else goes on to be used
			if (held.is(ModTags.Items.FURNACE_LIGHTERS) || kind == Kind.TOP && (BlastFurnaceBlockEntity.isOre(level, held)
				|| BlastFurnaceBlockEntity.isFuel(held) || BlastFurnaceBlockEntity.isFlux(held))) {
				if (!level.isClientSide)
					player.displayClientMessage(Component.translatable("mcremix.blast_furnace.no_hearth"), true);
				return InteractionResult.sidedSuccess(level.isClientSide);
			}
			return InteractionResult.PASS;
		}
		if (held.is(ModTags.Items.FURNACE_LIGHTERS)) {
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			boolean flint = held.isDamageableItem();
			level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE,
				SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.4f + 0.8f);
			if (core.isLit())
				return InteractionResult.SUCCESS;
			Component why = core.light();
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
		if (core.isLit() && held.canPerformAction(ToolActions.SHOVEL_DIG)) {
			if (!level.isClientSide) {
				core.douse();
				held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (kind == Kind.TOP && !held.isEmpty())
			return core.charge(player, held, pos);
		if (kind == Kind.HEARTH && held.isEmpty())
			return core.takeSlag(player);
		return InteractionResult.PASS;
	}

	// ------------------------------------------------------------------------------------------------ looks

	/** Only the hearth's core ticks, for the whole furnace. */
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
		return BlastFurnaceSection.shape(kind, part(state), facing(state));
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** A comparator against the hearth reads how full of iron it is. */
	@Override
	@SuppressWarnings("deprecation")
	public boolean hasAnalogOutputSignal(BlockState state) {
		return kind == Kind.HEARTH;
	}

	@Override
	@SuppressWarnings("deprecation")
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		BlastFurnaceBlockEntity core = BlastFurnaceBlockEntity.coreOf(level, pos);
		return core == null ? 0 : core.signal();
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	/**
	 * Mirrored, as a schematic or a structure can be, a section is the same section faced the mirrored way: each part
	 * takes the place of the one across its middle column from it, so its parts still make one whole.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE)
			return state;
		BlockPos local = BlastFurnaceSection.local(part(state));
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
			.setValue(PART, BlastFurnaceSection.part(2 - local.getX(), local.getY(), local.getZ()));
	}

	@Override
	public Class<BlastFurnaceBlockEntity> getBlockEntityClass() {
		return BlastFurnaceBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BlastFurnaceBlockEntity> getBlockEntityType() {
		return ModBlastFurnace.FURNACE_BE.get();
	}
}
