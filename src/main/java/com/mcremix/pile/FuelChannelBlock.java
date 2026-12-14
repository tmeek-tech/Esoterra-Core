package com.mcremix.pile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModRefinery;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * A fuel channel (0.132.0, card 103's pick): a block of graphite bored through along its axis and lined with an
 * aluminium tube, as Hanford's piles were. Channels in a row along one axis make a line, and a line holds one slug,
 * target or source to a block. Whatever is pushed in at one end shoves the rest along: into the first gap if there is
 * one, or, a line full, out of its far end, into whatever stands there to take it (a chest, a belt, a chute, a Lead Pig)
 * or onto the ground. A full line takes a push only once something in it is done (a spent slug, a finished target), so
 * a funnel feeding fresh slugs in at one end refuels it by itself as they burn; sneaking with a slug in hand shoves one
 * through regardless, and sneaking with an empty hand draws out the one at that end. Nothing goes in or out of a line
 * on fire.
 * <p>
 * Every channel in a pile reports to the one that leads it ({@link FuelChannelBlockEntity}), which works the pile out.
 * <p>
 * Its bore is open at each end, three pixels deep (0.139.0, as Taran asked for a pile more fun to watch). Running, a
 * channel glows blue by the flux in it ({@link #GLOW}), the blue the polonium heater's rays light the air with, and
 * motes of it drift out of a line's open ends; its can glows red, then orange, past 525 C ({@link #HEAT}); both light
 * the face of the pile round its open ends.
 * <p>
 * A line's open end wears a flanged nozzle (0.139.0, for Taran's "the pile is still just a big grey box"): a steel
 * flange bolted to the face, an aluminium tube and a steel ring at its mouth, standing six pixels proud of the
 * pile, so a pile's face reads as rows of tube ends ({@link #NOZZLE_LOW}, {@link #NOZZLE_HIGH}). It is only for show:
 * the block is still a whole block to walk into and to push through.
 */
public class FuelChannelBlock extends RotatedPillarBlock implements IBE<FuelChannelBlockEntity> {
	public static final EnumProperty<Load> LOAD = EnumProperty.create("load", Load.class);
	public static final BooleanProperty BURNING = BooleanProperty.create("burning");
	/** How brightly its bore glows, 0 to 3: by the flux in it, what a fresh slug would make there (0.139.0). */
	public static final IntegerProperty GLOW = IntegerProperty.create("glow", 0, 3);
	/** How its can glows, 0 to 3: past 525 C dull red, past 700 cherry, past 900 orange (VISUAL_STYLE's heat). */
	public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 3);
	/**
	 * Whether a nozzle stands on its end at the lower coordinate along its axis, and at the higher: the end of a line,
	 * open to the air (0.139.0, {@link #open}).
	 */
	public static final BooleanProperty NOZZLE_LOW = BooleanProperty.create("nozzle_low"),
		NOZZLE_HIGH = BooleanProperty.create("nozzle_high");
	/**
	 * kW of flux each glow starts at: a pile the quest book's size glows faintly through at a megawatt and fills its
	 * middle at a few. Falling, a glow holds until the flux is under {@link #GLOW_FADES} of where it starts, so it
	 * doesn't flicker as the power wanders.
	 */
	public static final double[] GLOWS_FROM = { 1, 10, 40 };
	public static final double GLOW_FADES = 0.7;
	/** C each heat starts at, and how far under it the can has to cool to fall back. */
	public static final double[] HEATS_FROM = { 525, 700, 900 };
	public static final double HEAT_FADES = 25;
	/** The light a glow or a heat gives; a channel gives the brighter of its two. */
	private static final int[] GLOW_LIGHT = { 0, 6, 10, 13 }, HEAT_LIGHT = { 0, 5, 8, 11 };
	/** The longest line a push moves. */
	public static final int LONGEST = 64;

	/** What a channel shows at its ends. */
	public enum Load implements StringRepresentable {
		EMPTY, SLUG, SPENT, TARGET, SOURCE;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** How a push went, and what a player is told when it doesn't. */
	public enum Push {
		DONE(null), FULL("full"), BLOCKED("blocked"), BURNING("burning"), NOT_AN_END("not_an_end"), WONT_FIT("wont_fit");

		@Nullable
		public final String key;

		Push(@Nullable String key) {
			this.key = key;
		}

		public Component message() {
			return Component.translatable("esoterra_core.fuel_channel." + key);
		}
	}

	public FuelChannelBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LOAD, Load.EMPTY).setValue(BURNING, false).setValue(GLOW, 0)
			.setValue(HEAT, 0).setValue(NOZZLE_LOW, false).setValue(NOZZLE_HIGH, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LOAD, BURNING, GLOW, HEAT, NOZZLE_LOW, NOZZLE_HIGH));
	}

	// ------------------------------------------------------------------------------------------------ nozzles

	/** The property of the nozzle on a channel's {@code side}: its lower end's or its higher's. */
	public static BooleanProperty nozzle(Direction side) {
		return side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? NOZZLE_LOW : NOZZLE_HIGH;
	}

	/**
	 * Whether the end of a channel along {@code axis} at {@code pos} on its {@code side} is open: no channel along it
	 * beyond, and nothing there to stand in the way (air, water, a torch).
	 */
	public static boolean open(BlockGetter level, BlockPos pos, Direction.Axis axis, Direction side) {
		BlockPos beyond = pos.relative(side);
		BlockState there = level.getBlockState(beyond);
		return !along(there, axis) && there.getCollisionShape(level, beyond).isEmpty();
	}

	/** {@code state} at {@code pos} with a nozzle on each of its ends that is open, and none on the others. */
	public static BlockState nozzles(BlockState state, BlockGetter level, BlockPos pos) {
		Direction.Axis axis = state.getValue(AXIS);
		for (Direction.AxisDirection way : Direction.AxisDirection.values()) {
			Direction side = Direction.fromAxisAndDirection(axis, way);
			state = state.setValue(nozzle(side), open(level, pos, axis, side));
		}
		return state;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		return state == null ? null : nozzles(state, context.getLevel(), context.getClickedPos());
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction side, BlockState there, LevelAccessor level, BlockPos pos,
		BlockPos beyond) {
		if (side.getAxis() != state.getValue(AXIS))
			return state;
		return state.setValue(nozzle(side),
			!along(there, side.getAxis()) && there.getCollisionShape(level, beyond).isEmpty());
	}

	/** Turned, the axis turns with it, and its ends swap when the end that was lower comes out higher. */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		Direction low = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
		return swapped(super.rotate(state, rotation), rotation.rotate(low));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		Direction low = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
		return swapped(state, mirror.mirror(low));
	}

	/** {@code state} with its nozzles swapped if its lower end now faces {@code low}, the higher way. */
	private static BlockState swapped(BlockState state, Direction low) {
		if (low.getAxisDirection() == Direction.AxisDirection.NEGATIVE)
			return state;
		return state.setValue(NOZZLE_LOW, state.getValue(NOZZLE_HIGH)).setValue(NOZZLE_HIGH, state.getValue(NOZZLE_LOW));
	}

	public static int lightLevel(BlockState state) {
		if (state.getValue(BURNING))
			return 12;
		return Math.max(GLOW_LIGHT[state.getValue(GLOW)], HEAT_LIGHT[state.getValue(HEAT)]);
	}

	/** The glow of a channel with {@code flux} kW in it whose glow was {@code was}. */
	public static int glow(double flux, int was) {
		return level(flux, was, GLOWS_FROM, GLOW_FADES, 0);
	}

	/** The heat of a channel whose can is at {@code can} C and whose heat was {@code was}. */
	public static int heat(double can, int was) {
		return level(can, was, HEATS_FROM, 1, HEAT_FADES);
	}

	/**
	 * The level {@code value} is at on the steps {@code from}, rising as it reaches each; falling, a level holds until
	 * the value is under {@code share} of where it starts less {@code less}.
	 */
	private static int level(double value, int was, double[] from, double share, double less) {
		int now = 0;
		while (now < from.length && value >= from[now])
			now++;
		int held = Math.min(was, from.length);
		if (now >= held)
			return now;
		while (held > now && value < from[held - 1] * share - less)
			held--;
		return held;
	}

	// ------------------------------------------------------------------------------------------------ lines

	/** Whether {@code state} is a channel along {@code axis}. */
	public static boolean along(BlockState state, Direction.Axis axis) {
		return state.getBlock() instanceof FuelChannelBlock && state.getValue(AXIS) == axis;
	}

	/** Whether the channel at {@code pos} ends its line on its {@code side}: no channel along it beyond. */
	public static boolean endsAt(BlockGetter level, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof FuelChannelBlock) || side.getAxis() != state.getValue(AXIS))
			return false;
		return !along(level.getBlockState(pos.relative(side)), side.getAxis());
	}

	/**
	 * The line through {@code pos}, from its end on {@code from}'s side to its far end: every channel along the same
	 * axis joined to it, up to {@link #LONGEST}.
	 */
	public static List<BlockPos> line(BlockGetter level, BlockPos pos, Direction from) {
		BlockState state = level.getBlockState(pos);
		List<BlockPos> line = new ArrayList<>();
		if (!(state.getBlock() instanceof FuelChannelBlock))
			return line;
		Direction.Axis axis = state.getValue(AXIS);
		BlockPos start = pos;
		for (int i = 0; i < LONGEST && along(level.getBlockState(start.relative(from)), axis); i++)
			start = start.relative(from);
		BlockPos at = start;
		for (int i = 0; i < LONGEST && along(level.getBlockState(at), axis); i++) {
			line.add(at);
			at = at.relative(from.getOpposite());
		}
		return line;
	}

	/** The same, from its end at the lower coordinate. */
	public static List<BlockPos> line(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof FuelChannelBlock))
			return List.of();
		return line(level, pos, Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE));
	}

	/**
	 * Pushes one of {@code stack} into the line whose end is {@code end}, in through its {@code side} face: into the
	 * first gap, or, the line full, shoving the far one out, which only goes if something in the line is done or
	 * {@code force}, and only if what lies beyond the far end takes it or is open.
	 */
	public static Push push(Level level, BlockPos end, Direction side, ItemStack stack, boolean force, boolean simulate) {
		if (stack.isEmpty() || !PileLoads.fits(level, stack))
			return Push.WONT_FIT;
		if (!endsAt(level, end, side))
			return Push.NOT_AN_END;
		List<BlockPos> line = line(level, end, side);
		List<FuelChannelBlockEntity> channels = new ArrayList<>();
		for (BlockPos pos : line) {
			if (!(level.getBlockEntity(pos) instanceof FuelChannelBlockEntity channel))
				return Push.BLOCKED;
			if (channel.getBlockState().getValue(BURNING))
				return Push.BURNING;
			channels.add(channel);
		}
		int gap = -1;
		boolean done = force;
		for (int i = 0; i < channels.size(); i++) {
			FuelChannelBlockEntity channel = channels.get(i);
			if (channel.load().isEmpty()) {
				gap = i;
				break;
			}
			done |= PileLoads.finished(level, channel.load());
		}
		if (gap < 0) {
			if (!done)
				return Push.FULL;
			FuelChannelBlockEntity last = channels.get(channels.size() - 1);
			if (!eject(level, line.get(line.size() - 1), side.getOpposite(), last.out(), simulate))
				return Push.BLOCKED;
			gap = channels.size() - 1;
		}
		if (simulate)
			return Push.DONE;
		for (int i = gap; i > 0; i--)
			channels.get(i).takeFrom(channels.get(i - 1));
		channels.get(0).put(stack.copyWithCount(1));
		level.playSound(null, end, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.35f, 1.4f);
		return Push.DONE;
	}

	/**
	 * Puts what leaves a line at {@code last}, going {@code way}, into what stands beyond: its inventory on that face,
	 * or the open ground. False if neither takes it.
	 */
	static boolean eject(Level level, BlockPos last, Direction way, ItemStack out, boolean simulate) {
		if (out.isEmpty())
			return true;
		BlockPos beyond = last.relative(way);
		BlockEntity be = level.getBlockEntity(beyond);
		if (be != null) {
			IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, way.getOpposite()).orElse(null);
			if (handler != null)
				return ItemHandlerHelper.insertItemStacked(handler, out, simulate).isEmpty();
		}
		BlockState there = level.getBlockState(beyond);
		if (!there.getCollisionShape(level, beyond).isEmpty())
			return false;
		if (!simulate) {
			Vec3 at = Vec3.atCenterOf(last).add(Vec3.atLowerCornerOf(way.getNormal()).scale(MOUTH));
			ItemEntity item = new ItemEntity(level, at.x, at.y - 0.1, at.z, out);
			item.setDeltaMovement(Vec3.atLowerCornerOf(way.getNormal()).scale(0.12));
			level.addFreshEntity(item);
		}
		return true;
	}

	// ------------------------------------------------------------------------------------------------ by hand

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		Direction side = hit.getDirection();
		if (side.getAxis() != state.getValue(AXIS) || !endsAt(level, pos, side))
			return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (!held.isEmpty()) {
			if (!PileLoads.fits(level, held))
				return InteractionResult.PASS;
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			Push push = push(level, pos, side, held, player.isShiftKeyDown(), false);
			if (push == Push.DONE) {
				if (!player.getAbilities().instabuild)
					held.shrink(1);
			} else if (push.key != null)
				player.displayClientMessage(push.message(), true);
			return InteractionResult.CONSUME;
		}
		if (!player.isShiftKeyDown() || hand != InteractionHand.MAIN_HAND
			|| !(level.getBlockEntity(pos) instanceof FuelChannelBlockEntity channel) || channel.load().isEmpty())
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (state.getValue(BURNING)) {
			player.displayClientMessage(Push.BURNING.message(), true);
			return InteractionResult.CONSUME;
		}
		player.setItemInHand(hand, channel.out());
		channel.put(ItemStack.EMPTY);
		level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.35f, 1.4f);
		return InteractionResult.CONSUME;
	}

	// ------------------------------------------------------------------------------------------------ looks

	/**
	 * A line on fire smokes and flickers out of its open ends; a running one sends motes of its blue glow drifting out of
	 * them, more the brighter it glows (0.139.0).
	 */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		boolean burning = state.getValue(BURNING);
		int glow = state.getValue(GLOW);
		// joined to a server older than 0.139.0, the client has no motes to show
		if (!burning && (glow == 0 || !ModRefinery.PILE_GLOW.isPresent()))
			return;
		Direction.Axis axis = state.getValue(AXIS);
		for (Direction side : new Direction[] { Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE),
			Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE) }) {
			if (!state.getValue(nozzle(side)))
				continue;
			if (!burning) {
				motes(level, pos, side, glow, random);
				continue;
			}
			Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(MOUTH + 0.05));
			double jitter = 0.18;
			level.addParticle(ParticleTypes.FLAME, at.x + (random.nextDouble() - 0.5) * jitter,
				at.y + (random.nextDouble() - 0.5) * jitter, at.z + (random.nextDouble() - 0.5) * jitter, 0, 0.01, 0);
			if (random.nextInt(2) == 0)
				level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.2, at.z, 0, 0.04, 0);
			if (random.nextInt(8) == 0)
				level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.6f,
					0.8f + random.nextFloat() * 0.3f, false);
		}
	}

	/** How far out of a channel's middle its nozzle's mouth stands: half a block and the nozzle's six pixels. */
	static final double MOUTH = 0.875;

	/** Motes of a running line's glow, out of its open end on {@code side}: from across its bore, drifting out and up. */
	private static void motes(Level level, BlockPos pos, Direction side, int glow, RandomSource random) {
		int motes = glow == 3 ? 2 + random.nextInt(2) : glow == 2 ? 1 + random.nextInt(2) : random.nextInt(2);
		Vec3 normal = Vec3.atLowerCornerOf(side.getNormal());
		for (int i = 0; i < motes; i++) {
			// the bore is six pixels across
			double across = 0.3;
			Vec3 at = Vec3.atCenterOf(pos).add(normal.scale(MOUTH - 0.05)).add(
				side.getAxis() == Direction.Axis.X ? 0 : (random.nextDouble() - 0.5) * across,
				side.getAxis() == Direction.Axis.Y ? 0 : (random.nextDouble() - 0.5) * across,
				side.getAxis() == Direction.Axis.Z ? 0 : (random.nextDouble() - 0.5) * across);
			Vec3 drift = normal.scale(0.01 + random.nextDouble() * 0.02).add(0, 0.004 + random.nextDouble() * 0.006, 0);
			level.addParticle(ModRefinery.PILE_GLOW.get(), at.x, at.y, at.z, drift.x, drift.y, drift.z);
		}
	}

	// ------------------------------------------------------------------------------------------------ its block entity

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<FuelChannelBlockEntity> getBlockEntityClass() {
		return FuelChannelBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FuelChannelBlockEntity> getBlockEntityType() {
		return ModPile.FUEL_CHANNEL_BE.get();
	}

	/** The channels of a list, in its order, those that are. */
	static List<FuelChannelBlockEntity> entities(Level level, List<BlockPos> positions) {
		if (positions.isEmpty())
			return Collections.emptyList();
		List<FuelChannelBlockEntity> out = new ArrayList<>();
		for (BlockPos pos : positions)
			if (level.getBlockEntity(pos) instanceof FuelChannelBlockEntity channel)
				out.add(channel);
		return out;
	}
}
