package com.mcremix.oven;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.FireByFriction;
import com.mcremix.kiln.KilnFuels;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModTags;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
 * A beehive oven's blocks (0.112.0): the parts of one oven, laid a block at a time in Fire Bricks
 * ({@link BeehiveOven#BLUEPRINT}); taking one away turns the rest back into Fire Bricks, as the blast furnace's sections
 * do. Every part has the same block entity, which hands on to the heart in the chamber whatever is asked of it.
 * <p>
 * By hand, as the Furnace: fuel goes in at the firebox, anything to fire anywhere else, and an empty hand takes out what
 * is done; a sneaking click takes things back out whatever is in hand. Flint and steel or a fire charge lights its fire,
 * a stick rubbed on it lights it slowly, and a shovel puts it out.
 */
public class BeehiveOvenBlock extends Block implements IBE<BeehiveOvenBlockEntity>, IWrenchable {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, BeehiveOven.PARTS - 1);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** How hot its chamber is, on the parts the fire is seen at ({@link BeehiveOven#glows}); 0 on every other. */
	public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 4);
	/** Its own fire is burning, on the firebox's part; false on every other. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public BeehiveOvenBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH)
			.setValue(HEAT, 0).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PART, FACING, HEAT, LIT));
	}

	/** How much light a part gives: the openings glow as the chamber's heat does; the brick gives none. */
	public static int light(BlockState state) {
		int heat = state.getValue(HEAT);
		if (heat == 0 && !state.getValue(LIT))
			return 0;
		int part = part(state);
		if (part == BeehiveOven.FIREBOX)
			return Math.max(state.getValue(LIT) ? 10 : 0, HeatLevel.byId(heat).lightLevel() - 3);
		if (part == BeehiveOven.CHAMBER || part == BeehiveOven.DOOR)
			return HeatLevel.byId(heat).lightLevel();
		if (part == BeehiveOven.VAULT || part == BeehiveOven.CROWN)
			return Math.max(0, HeatLevel.byId(heat).lightLevel() - 4);
		return 0;
	}

	// ------------------------------------------------------------------------------------------------ parts

	public static int part(BlockState state) {
		return state.getValue(PART);
	}

	public static Direction facing(BlockState state) {
		return state.getValue(FACING);
	}

	/** The oven's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, BlockState state) {
		return BeehiveOven.origin(pos, part(state), facing(state));
	}

	/** Where one of its parts is, from another of them. */
	public static BlockPos partPos(BlockPos pos, BlockState state, int part) {
		return origin(pos, state).offset(BeehiveOven.offset(part, facing(state)));
	}

	/** The heart in the chamber, which keeps everything the oven holds and does its work. */
	public static BlockPos corePos(BlockPos pos, BlockState state) {
		return partPos(pos, state, BeehiveOven.CORE);
	}

	public static boolean isCore(BlockState state) {
		return part(state) == BeehiveOven.CORE;
	}

	/** A part of an oven facing this way. */
	public BlockState partState(int part, Direction facing) {
		return defaultBlockState().setValue(PART, part).setValue(FACING, facing);
	}

	/** Sets a whole oven down formed, with no questions asked, as a structure or a test would; returns its heart. */
	public BlockPos build(Level level, BlockPos origin, Direction facing) {
		return BeehiveOven.BLUEPRINT.build(level, origin, facing);
	}

	/** The oven whose part is at {@code pos}, if the block there is one of an oven's. */
	@Nullable
	public static BeehiveOvenBlockEntity ovenAt(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof BeehiveOvenBlock))
			return null;
		return level.getBlockEntity(corePos(pos, state)) instanceof BeehiveOvenBlockEntity oven && oven.isCore() ? oven
			: null;
	}

	/**
	 * How hot what stands on an oven's top is heated, if {@code state} at {@code pos} is one of its top course: as hot as
	 * its chamber, its fire's hot gas coming up out of its chimney mouth (Taran's first card: the oven heats a crucible,
	 * basin or boiler set on its top). A big crucible across its whole top is heated through every column. Null if the
	 * block is not one of its top course. Boilers and basins, which add up what is under them, take their heat from its
	 * chimney mouth alone ({@link #boilerHeat}).
	 */
	@Nullable
	public static HeatLevel topHeat(BlockGetter level, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof BeehiveOvenBlock) || BeehiveOven.course(part(state)) != BeehiveOven.HEIGHT - 1)
			return null;
		BeehiveOvenBlockEntity oven = ovenAt(level, pos);
		return oven == null ? HeatLevel.COLD : oven.getHeat();
	}

	/** Create's boilers read an oven's heat through this: only a boiler on its chimney mouth is heated. */
	public static float boilerHeat(Level level, BlockPos pos, BlockState state) {
		if (part(state) != BeehiveOven.CROWN)
			return BoilerHeater.NO_HEAT;
		BeehiveOvenBlockEntity oven = ovenAt(level, pos);
		return oven == null ? BoilerHeater.NO_HEAT : oven.boilerHeat();
	}

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Taking one part away turns the rest of the oven back into Fire Bricks, and the part taken drops its brick; the heart
	 * going (with the rest) drops what the oven held. Not while moving, when Create lifts a contraption's blocks one at
	 * a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!state.is(newState.getBlock()) && isCore(state) && !moving)
			withBlockEntityDo(level, pos, BeehiveOvenBlockEntity::dropContents);
		BeehiveOven.BLUEPRINT.removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** What was built into its place: a brick, or nothing for its door, chamber and chimney mouth. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return BeehiveOven.BLUEPRINT.drops(state, params);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return BeehiveOven.BLUEPRINT.pick(state);
	}

	/** Every part of an oven holds on to the rest, so a contraption that takes one takes the oven. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (!(state.getBlock() instanceof BeehiveOvenBlock block))
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos next = pos.relative(direction);
			BlockState there = level.getBlockState(next);
			if (!there.is(block) || !origin(next, there).equals(origin(pos, state)) || facing(there) != facing(state))
				return BlockMovementChecks.CheckResult.PASS;
			return BlockMovementChecks.CheckResult.SUCCESS;
		});
	}

	// ------------------------------------------------------------------------------------------------ hands

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!(level.getBlockEntity(corePos(pos, state)) instanceof BeehiveOvenBlockEntity oven) || !oven.isCore())
			return InteractionResult.PASS;
		boolean firebox = part(state) == BeehiveOven.FIREBOX;

		// sneaking takes things back out, whatever is in hand, as at a Furnace: what is done, then what waits, then fuel
		if (player.isSecondaryUseActive()) {
			if (level.isClientSide)
				return oven.hasAnythingToTakeBack() ? InteractionResult.SUCCESS : InteractionResult.PASS;
			ItemStack taken = oven.takeBack();
			if (taken.isEmpty())
				return InteractionResult.PASS;
			player.getInventory().placeItemBackInInventory(taken);
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 1.2f);
			return InteractionResult.SUCCESS;
		}

		// flint and steel or a fire charge lights it, if there is fuel in it to catch (with no pop-up if not)
		if (held.is(ModTags.Items.FURNACE_LIGHTERS)) {
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			if (oven.isLit())
				return InteractionResult.SUCCESS;
			boolean flint = held.isDamageableItem();
			level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE,
				SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.4f + 0.8f);
			if (!oven.light())
				return InteractionResult.SUCCESS;
			if (flint)
				held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
			else if (!player.isCreative())
				held.shrink(1);
			return InteractionResult.SUCCESS;
		}
		// a stick rubbed anywhere on an unlit oven lights it too, slowly, once there is fuel in its firebox to catch
		// (Taran 2026-12-15: "make it so that you can light a beehive oven with a stick"). By hand a stick is never
		// fuel here: rubbed on an oven with nothing to catch it only smokes, so a handful isn't lost into the firebox.
		// A Deployer, which never rubs, still feeds sticks in as fuel below.
		if (FireByFriction.isFireStick(held) && FireByFriction.canRub(player)) {
			// the rest of the hold that lit it does nothing more, so the sticks left in hand don't follow in as fuel
			// rubbed as one whole, at its heart, so working round from one face of it to another doesn't start over
			BlockPos heart = oven.getBlockPos();
			if (!level.isClientSide && FireByFriction.stillHeldAfterLighting(player, level, heart))
				return InteractionResult.SUCCESS;
			if (!oven.isLit()) {
				if (!level.isClientSide)
					FireByFriction.rub(player, hand, (ServerLevel) level, heart, hit.getLocation(), oven::light);
				return InteractionResult.SUCCESS;
			}
		}
		// a shovel puts its fire out, leaving its fuel in; the brick stays as hot as it was, and cools
		if (oven.isLit() && held.canPerformAction(ToolActions.SHOVEL_DIG)) {
			if (!level.isClientSide) {
				oven.douse();
				held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		if (held.isEmpty()) {
			if (level.isClientSide)
				return oven.hasOutput() ? InteractionResult.SUCCESS : InteractionResult.PASS;
			ItemStack taken = oven.takeOutput();
			if (taken.isEmpty())
				return InteractionResult.PASS;
			player.getInventory().placeItemBackInInventory(taken);
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 1.2f);
			return InteractionResult.SUCCESS;
		}

		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		// fuel goes in at the firebox; anything it can fire goes in the chamber, and fuel it can't fire anywhere else
		// goes in the firebox too, as at a Furnace (coal clicked on the walls is charged to coke, on the firebox burnt)
		boolean fireable = oven.canFire(held);
		boolean fuel = KilnFuels.isFuel(held);
		ItemStack rest = held;
		if ((firebox || !fireable) && fuel) {
			rest = oven.insertFuel(held.copy());
			if (rest.getCount() != held.getCount())
				level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.25f, 1.6f);
		} else if (fireable) {
			rest = oven.insertIntoChamber(held.copy());
			if (rest.getCount() != held.getCount())
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 0.8f);
		} else
			return InteractionResult.PASS;
		if (rest.getCount() == held.getCount())
			return InteractionResult.PASS;
		if (!player.isCreative())
			player.setItemInHand(hand, rest);
		return InteractionResult.SUCCESS;
	}

	/** Anything standing in its chamber at Hot or hotter is burnt, as on a Furnace. */
	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		int part = part(state);
		if ((part != BeehiveOven.CHAMBER && part != BeehiveOven.VAULT) || level.isClientSide
			|| !(entity instanceof LivingEntity))
			return;
		BeehiveOvenBlockEntity oven = ovenAt(level, pos);
		if (oven == null || !oven.getHeat().isAtLeast(HeatLevel.HOT))
			return;
		entity.hurt(level.damageSources().hotFloor(), oven.getHeat().isAtLeast(HeatLevel.SEARING) ? 2 : 1);
		if (oven.getHeat().isAtLeast(HeatLevel.SEARING))
			entity.setSecondsOnFire(4);
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		// the hearth under the chamber burns what stands on it as the chamber does
		if (part(state) == BeehiveOven.HEARTH && !level.isClientSide && entity instanceof LivingEntity
			&& !entity.isSteppingCarefully()) {
			BeehiveOvenBlockEntity oven = ovenAt(level, pos);
			if (oven != null && oven.getHeat().isAtLeast(HeatLevel.HOT))
				entity.hurt(level.damageSources().hotFloor(), 1);
		}
		super.stepOn(level, pos, state, entity);
	}

	// ------------------------------------------------------------------------------------------------ looks

	/** Only the heart ticks, for the whole oven. */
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
		return BeehiveOven.shape(part(state), facing(state));
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** A comparator against it reads how hot its chamber is, 0 to 4, as one against a Furnace does. */
	@Override
	@SuppressWarnings("deprecation")
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		BeehiveOvenBlockEntity oven = ovenAt(level, pos);
		return oven == null ? 0 : oven.getHeat().ordinal();
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	/**
	 * Mirrored, as a schematic or a structure can be, an oven is the same oven faced the mirrored way: each part takes
	 * the place of the one across its middle, so its parts still make one whole.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE)
			return state;
		BlockPos local = BeehiveOven.local(part(state));
		Direction facing = state.getValue(FACING);
		Direction mirrored = mirror.mirror(facing);
		// a mirror across the way it faces leaves its front where it was and swaps its left and right
		if (mirrored == facing)
			return state.setValue(PART, BeehiveOven.part(2 - local.getX(), local.getY(), local.getZ()));
		return state.setValue(FACING, mirrored)
			.setValue(PART, BeehiveOven.part(2 - local.getX(), local.getY(), local.getZ()));
	}

	@Override
	public Class<BeehiveOvenBlockEntity> getBlockEntityClass() {
		return BeehiveOvenBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BeehiveOvenBlockEntity> getBlockEntityType() {
		return ModOven.OVEN_BE.get();
	}
}
