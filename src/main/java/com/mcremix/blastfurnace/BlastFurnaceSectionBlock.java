package com.mcremix.blastfurnace;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModTags;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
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
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ToolActions;

/**
 * A blast furnace section's blocks (0.53.0): the parts of one section three blocks across, built block by block since
 * 0.63.0, from (stone) bricks, steel casing, steel pipes and the like since 0.70.0
 * ({@link BlastFurnaceSection#blueprint}); taking one away turns the rest back into what they were built from. The
 * middle of each layer draws that layer (the hearth's front and left too, for its runner and slag notch, which reach
 * out past it); the middle of each side of the top draws a duct out to a pipe that joins it ({@link #DUCT}); the rest
 * draw nothing. Every part has the same block entity, which hands on to the hearth's core whatever is asked of it
 * ({@link BlastFurnaceBlockEntity}).
 * <p>
 * Flint and steel or a fire charge on any of it lights the furnace, a shovel puts it out; ore, coke and flux in the
 * hand go in at its top, and an empty hand takes slag from its hearth.
 */
public class BlastFurnaceSectionBlock extends Block implements IBE<BlastFurnaceBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, 17);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Set on the hearth's and bosh's blocks while the furnace burns, so its taphole and tuyeres glow. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/**
	 * Set on the middle of a side of the top while a pipe joins it there (0.78.0): a square duct stands out of it to the
	 * pipe, where its top gas goes ({@link BlastFurnaceSection#ductSide}).
	 */
	public static final BooleanProperty DUCT = BooleanProperty.create("duct");
	/**
	 * How far up the stack a ring is, 0 for the ring on the bosh (0.105.0): the stack narrows ring by ring. The top takes
	 * the course of the ring it stands on, so its cone starts from that ring's width. Each part takes it from the part
	 * under it, so it runs up the stack as it is built ({@link #courseOn}).
	 */
	public static final IntegerProperty COURSE = IntegerProperty.create("course", 0, BlastFurnaceSection.MAX_RINGS - 1);

	private static final Map<Kind, BlastFurnaceSectionBlock> BY_KIND = new ConcurrentHashMap<>();

	public final Kind kind;

	public BlastFurnaceSectionBlock(Properties properties, Kind kind) {
		super(properties);
		this.kind = kind;
		BY_KIND.put(kind, this);
		registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH)
			.setValue(LIT, false).setValue(DUCT, false).setValue(COURSE, 0));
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
		super.createBlockStateDefinition(builder.add(PART, FACING, LIT, DUCT, COURSE));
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

	/** Sets a whole section down formed, with no questions asked, as a structure or a test would. */
	public static void build(Level level, Kind kind, BlockPos origin, Direction facing) {
		BlastFurnaceSection.blueprint(kind).build(level, origin, facing);
	}

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Taking one part away turns the rest of the section back into what it was built from, and the part taken drops
	 * what was built into its place. Not while moving, when Create lifts a contraption's blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		BlastFurnaceSection.blueprint(kind).removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** What was built into its place: a stone brick, a steel casing, a steel pipe, a crucible or a hopper. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return BlastFurnaceSection.blueprint(kind).drops(state, params);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return BlastFurnaceSection.blueprint(kind).pick(state);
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

	// ------------------------------------------------------------------------------------------------ ducts

	/** The way out of this part a duct stands out to, if a pipe joins it there; null for a part with no duct. */
	@Nullable
	public Direction ductSide(BlockState state) {
		return BlastFurnaceSection.ductSide(kind, part(state), facing(state));
	}

	/** Whether what is beside it on {@code side} is a pipe, pump or fitting open towards it. */
	private static boolean joins(BlockGetter level, BlockPos pos, Direction side) {
		BlockPos at = pos.relative(side);
		FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, at);
		return pipe != null && pipe.canHaveFlowToward(level.getBlockState(at), side.getOpposite());
	}

	/**
	 * The course a part of a ring or the top takes from what is under it: a ring on the bosh 0 and on a ring the course
	 * past that ring's; the top its ring's. Over anything else it keeps the one it has, so a stack being rebuilt under it
	 * doesn't change its look.
	 */
	private int courseOn(BlockState state, BlockState under) {
		BlastFurnaceSectionBlock below = of(under);
		if (below == null || kind != Kind.STACK && kind != Kind.TOP)
			return state.getValue(COURSE);
		if (below.kind != Kind.STACK)
			return 0;
		int course = under.getValue(COURSE) + (kind == Kind.STACK ? 1 : 0);
		return Math.min(BlastFurnaceSection.MAX_RINGS - 1, course);
	}

	/**
	 * A pipe joining the middle of a side of the top, or leaving it, puts up or takes away its duct; a ring or top takes
	 * its course from what is under it as that changes.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (direction == Direction.DOWN)
			state = state.setValue(COURSE, courseOn(state, neighbour));
		if (direction == ductSide(state))
			return state.setValue(DUCT, joins(level, pos, direction));
		return state;
	}

	/**
	 * Formed, a ring or top takes its course from what it stands on, and the middle of a side of the top beside a pipe
	 * already open towards it has its duct from the start.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
		super.onPlace(state, level, pos, oldState, moving);
		if (level.isClientSide || moving)
			return;
		BlockState now = state.setValue(COURSE, courseOn(state, level.getBlockState(pos.below())));
		Direction side = ductSide(state);
		if (side != null)
			now = now.setValue(DUCT, joins(level, pos, side));
		if (now != state)
			level.setBlock(pos, now, Block.UPDATE_ALL);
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
			// a lighter, or at a top what it would smelt, does nothing with no furnace, and says nothing (Taran asked
			// for no pop-up); anything else goes on to be used
			if (held.is(ModTags.Items.FURNACE_LIGHTERS) || kind == Kind.TOP && (BlastFurnaceBlockEntity.isOre(level, held)
				|| BlastFurnaceBlockEntity.isFuel(held) || BlastFurnaceBlockEntity.isFlux(held)))
				return InteractionResult.sidedSuccess(level.isClientSide);
			return InteractionResult.PASS;
		}
		if (held.is(ModTags.Items.FURNACE_LIGHTERS)) {
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			boolean flint = held.isDamageableItem();
			level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE,
				SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.4f + 0.8f);
			// with no air or no coke it doesn't catch, and says nothing of why (Taran asked for no pop-up)
			if (core.isLit() || core.light() != null)
				return InteractionResult.SUCCESS;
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
		VoxelShape shape = BlastFurnaceSection.shape(kind, part(state), facing(state), state.getValue(COURSE));
		return state.getValue(DUCT) ? Shapes.or(shape, BlastFurnaceSection.ductShape(kind, part(state), facing(state)))
			: shape;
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
