package com.mcremix.oven;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.config.RemixConfig;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.OsmiumTetroxideCloud;
import com.mcremix.fluids.SulfurDioxideCloud;
import com.mcremix.heat.BellowsTarget;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.kiln.KilnFuels;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.moon.Moon;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A beehive oven (0.112.0), kept by the block entity of its chamber's lower block, the heart; every other part's block
 * entity holds nothing and hands on to the heart whatever is asked of it, so funnels, chutes, hoppers, arms and goggles
 * reach the oven from any of its blocks: fuel goes in at the firebox, anything to fire anywhere above the footing, and
 * what is done comes out of the rest of the footing.
 * <p>
 * Its fire burns in the firebox once lit, as a Furnace's does: coal and charcoal Hot, Coal Coke Searing, and a Bellows
 * blowing into its footing fans it a level hotter, up to Searing, and makes it heat twice as fast on twice the fuel. Hot
 * blast piped into its footing (0.142.0, Taran: "Could the hot blast stove be reused somewhere else so it's not just a
 * single purpose machine?") fans it a level hotter on up to Blazing, heating twice as fast on no more fuel than it
 * burns unfanned, as Neilson's hot blast saved a furnace's fuel: {@link #HOT_BLAST_TAKES} mB a tick, reckoned over the
 * last second. Its brickwork takes its heat slowly, about a level every half minute ({@link #RISE}), and gives it up
 * slowly once the fire is out ({@link #LOSS}), firing on as it cools (Taran's seventh card). Without hot blast its own
 * heat never passes Searing; a superheated blaze burner or a hot electric heater under its hearth makes it Blazing (the
 * second card), as heat from underneath passes up through a Furnace.
 * <p>
 * Sixteen places on its chamber floor take four pieces each, sixty-four in all (the fifth card), and every place fires
 * its piece alongside the rest, as they come (the eighth): pieces put in spread out over the floor before they stack.
 * Coal and wood fired in it give off a gas that burns inside, keeping it as hot as they need with no fuel at all, as a
 * beehive oven coked its coal (the ninth card); what is given off is never kept, as a Furnace keeps it, but burns or goes
 * up the chimney.
 * <p>
 * Whatever stands on its chimney mouth is heated as its chamber is: a crucible or lab glass as hot as the chamber, and a
 * boiler or basin by the oven's own heat or what is under it, whichever is more, so heat from below is never turned up
 * (the first card).
 */
public class BeehiveOvenBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, BellowsTarget {
	public static final int CHAMBER_SLOTS = 16, PER_SLOT = 4, TRAY_SLOTS = 9;
	/** °C: the air about it. */
	public static final float ROOM = 20;
	/**
	 * °C its brickwork is drawn to by a fire this hot: each short of the next level, so a level's fire keeps that level.
	 * Only hot blast makes its own fire Blazing (0.142.0).
	 */
	public static final float WARM_FIRE = 350, HOT_FIRE = 560, SEARING_FIRE = 1000, BLAZING_FIRE = 1400;
	/** °C a tick its brickwork warms while its fire is hotter than it: 200 °C, a level, in about half a minute. */
	public static final float RISE = 0.35f;
	/**
	 * The share of its heat over its fire's that the brickwork loses a tick: out of a fire at its hottest it stays Searing
	 * about a minute, Hot about another, and Warm about a minute and a half more.
	 */
	public static final float LOSS = 0.0004f;
	/** How much faster than a Furnace a big oven's fire eats its fuel. */
	public static final int BURN_RATE = 2;
	/**
	 * mB of hot blast a tick its fire takes through its footing (0.142.0), reckoned over the last {@link #HOT_BLAST_WINDOW}
	 * ticks: what one hot blast stove makes of an encased fan at 256 RPM.
	 */
	public static final int HOT_BLAST_TAKES = 16, HOT_BLAST_WINDOW = 20;

	public enum SlotState {
		IDLE, FIRING, TOO_COLD, BLOCKED
	}

	protected final ItemStackHandler chamber = new ItemStackHandler(CHAMBER_SLOTS) {
		@Override
		public int getSlotLimit(int slot) {
			return PER_SLOT;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return canFire(stack);
		}

		@Override
		protected void onContentsChanged(int slot) {
			ItemStack stack = getStackInSlot(slot);
			if (stack.isEmpty() || stack.getItem() != cachedFor[slot]) {
				cached[slot] = null;
				cachedFor[slot] = null;
				progress[slot] = 0;
			}
			contentsChanged();
		}
	};

	protected final ItemStackHandler firebox = new ItemStackHandler(1) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return KilnFuels.isFuel(stack);
		}

		@Override
		protected void onContentsChanged(int slot) {
			contentsChanged();
		}
	};

	protected final ItemStackHandler tray = new ItemStackHandler(TRAY_SLOTS) {
		@Override
		protected void onContentsChanged(int slot) {
			contentsChanged();
		}
	};

	private final LazyOptional<IItemHandler> chamberCap = LazyOptional.of(Charging::new);
	private final LazyOptional<IItemHandler> fuelCap = LazyOptional.of(() -> new Restricted(firebox, true, false));
	private final LazyOptional<IItemHandler> trayCap = LazyOptional.of(() -> new Restricted(tray, false, true));
	private final LazyOptional<IFluidHandler> tuyereCap = LazyOptional.of(Tuyeres::new);

	private final KilnProcessing[] cached = new KilnProcessing[CHAMBER_SLOTS];
	private final Item[] cachedFor = new Item[CHAMBER_SLOTS];
	protected final int[] progress = new int[CHAMBER_SLOTS];
	protected final int[] required = new int[CHAMBER_SLOTS];
	protected final SlotState[] slotStates = new SlotState[CHAMBER_SLOTS];
	protected final HeatLevel[] neededHeat = new HeatLevel[CHAMBER_SLOTS];

	/** Its own fire is burning ({@link BeehiveOvenBlock#LIT} on its firebox). */
	protected boolean lit;
	protected int burnTime;
	protected int burnTimeTotal;
	protected HeatLevel fuelHeat = HeatLevel.COLD;
	/** How hot its chamber is: its brickwork's heat or the heat under its hearth, whichever is more. */
	protected HeatLevel heat = HeatLevel.COLD;
	/** How hot its brickwork is, in °C, and how hot what burns in it now would draw it. */
	protected float bricks = ROOM, target = ROOM;
	/** How hot the gas its charge gives off keeps it, burning inside: Cold when nothing gives off a gas that burns. */
	protected HeatLevel gas = HeatLevel.COLD;
	/** A bellows is blowing into its burning fire, and no hot blast. */
	protected boolean boosted;
	/** Hot blast is blowing into its burning fire (0.142.0): a level hotter, on up to Blazing. */
	protected boolean hotBlasted;
	/** mB of hot blast piped into its footing each of the last ticks, this one included, by game time. */
	private final int[] hotBlastArrived = new int[HOT_BLAST_WINDOW + 1];
	private long hotBlastTo = Long.MIN_VALUE / 2;
	/** What a boiler on its chimney mouth gets, in Create's boiler heat; NaN until the first server tick works it out. */
	protected float boilerHeat = Float.NaN;
	/** What a basin on its chimney mouth gets, as a blaze burner's heat. */
	protected BlazeBurnerBlock.HeatLevel basinHeat = BlazeBurnerBlock.HeatLevel.NONE;
	/** When what its charge gave off last flared at its chimney mouth. */
	private long lastFlared = Long.MIN_VALUE / 2;
	private long lastBlown = Long.MIN_VALUE / 2;
	private float syncedBricks = ROOM;
	private boolean syncQueued;

	public BeehiveOvenBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		for (int i = 0; i < CHAMBER_SLOTS; i++) {
			slotStates[i] = SlotState.IDLE;
			neededHeat[i] = HeatLevel.COLD;
		}
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	// ------------------------------------------------------------------------------------------------ the whole

	/** Whether this is the heart, which keeps the oven. */
	public boolean isCore() {
		BlockState state = getBlockState();
		return state.getBlock() instanceof BeehiveOvenBlock && BeehiveOvenBlock.isCore(state);
	}

	/** The oven's heart: this, or the one this part belongs to; null if it is gone. */
	@Nullable
	public BeehiveOvenBlockEntity core() {
		if (isCore())
			return this;
		return level == null ? null : BeehiveOvenBlock.ovenAt(level, worldPosition);
	}

	/** Which part of its oven this is, or -1 if it is not one. */
	public int part() {
		BlockState state = getBlockState();
		return state.getBlock() instanceof BeehiveOvenBlock ? BeehiveOvenBlock.part(state) : -1;
	}

	public Direction facing() {
		return BeehiveOvenBlock.facing(getBlockState());
	}

	/** The oven's lowest north-west corner. */
	public BlockPos origin() {
		return BeehiveOvenBlock.origin(worldPosition, getBlockState());
	}

	/** Where one of its parts is. */
	public BlockPos partPos(int part) {
		return BeehiveOvenBlock.partPos(worldPosition, getBlockState(), part);
	}

	// ------------------------------------------------------------------------------------------------ work

	public boolean canFire(ItemStack stack) {
		return KilnProcessing.find(level, stack).isPresent();
	}

	@Nullable
	private KilnProcessing processingFor(int slot) {
		ItemStack stack = chamber.getStackInSlot(slot);
		if (stack.isEmpty())
			return null;
		if (cachedFor[slot] != stack.getItem()) {
			cachedFor[slot] = stack.getItem();
			cached[slot] = KilnProcessing.find(level, stack).orElse(null);
		}
		return cached[slot];
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || !isCore())
			return;
		if (level.isClientSide) {
			tickEffects();
			return;
		}

		tickFire();
		HeatLevel own = HeatSources.fromCelsius(bricks);
		HeatLevel now = HeatLevel.max(own, belowHeat());
		updateBoilerHeat(own);
		updateBasinHeat(own);
		if (now != heat) {
			heat = now;
			syncQueued = true;
			showHeat();
		}

		double speed = RemixConfig.get(RemixConfig.KILN_SPEED);
		HeatLevel gasNow = HeatLevel.COLD;
		for (int i = 0; i < CHAMBER_SLOTS; i++)
			gasNow = HeatLevel.max(gasNow, tickSlot(i, speed));
		if (gasNow != gas) {
			gas = gasNow;
			syncQueued = true;
		}

		long time = level.getGameTime();
		if (time % 10 == 0) {
			takeInThrown();
			pushOutputDown();
		}

		// once a second while it fires, burns or its brickwork warms or cools, so goggles follow it
		if (syncQueued || time % 20 == 0 && (isWorking() || lit || Math.abs(bricks - syncedBricks) >= 1)) {
			syncQueued = false;
			syncedBricks = bricks;
			sendData();
			setChanged();
		}
	}

	/**
	 * Burns the fuel in the firebox while it is lit, whatever there is to fire, and warms or cools the brickwork toward
	 * what burns in it: the fire, fanned or not, or the gas its charge gives off, whichever is hotter. Once the last of
	 * its fuel has burnt the fire goes out, and the brickwork cools. Hot blast fans it in place of a bellows: the two
	 * never add up.
	 */
	private void tickFire() {
		boolean hot = hotBlastFull();
		boolean blown = !hot && level.getGameTime() - lastBlown <= 2;
		if (lit && !hasAir())
			goOut();
		if (lit) {
			if (burnTime > 0)
				burnTime -= BURN_RATE * (blown ? 2 : 1);
			if (burnTime <= 0 && !takeFuel())
				goOut();
		}
		boolean burning = isBurningFuel();
		HeatLevel fire = !burning ? HeatLevel.COLD
			: hot ? fuelHeat.boostedByHotBlast() : blown ? fuelHeat.boostedByBellows() : fuelHeat;
		// only hot blast takes its own fire past Searing
		if (!hot && fire.isAtLeast(HeatLevel.BLAZING))
			fire = HeatLevel.SEARING;
		boolean nowBoosted = burning && blown, nowHot = burning && hot;
		if (nowBoosted != boosted || nowHot != hotBlasted) {
			boosted = nowBoosted;
			hotBlasted = nowHot;
			syncQueued = true;
		}
		float newTarget = targetOf(HeatLevel.max(fire, gas));
		if (newTarget != target) {
			target = newTarget;
			syncQueued = true;
		}
		if (bricks < target)
			bricks = Math.min(target, bricks + RISE * (nowBoosted || nowHot ? 2 : 1));
		else
			bricks = target + (bricks - target) * (1 - LOSS);
	}

	/** The °C a fire this hot draws its brickwork to. */
	public static float targetOf(HeatLevel fire) {
		return switch (fire) {
			case COLD -> ROOM;
			case WARM -> WARM_FIRE;
			case HOT -> HOT_FIRE;
			case SEARING -> SEARING_FIRE;
			case BLAZING -> BLAZING_FIRE;
		};
	}

	// ------------------------------------------------------------------------------------------------ hot blast

	private static int hotBlastSlot(long tick) {
		return (int) Math.floorMod(tick, HOT_BLAST_WINDOW + 1);
	}

	/** Brings the record of hot blast piped in up to this tick: every tick since the last one starts with none. */
	private void catchUpHotBlast() {
		long now = level == null ? 0 : level.getGameTime();
		if (now <= hotBlastTo)
			return;
		for (long t = Math.max(hotBlastTo + 1, now - HOT_BLAST_WINDOW); t <= now; t++)
			hotBlastArrived[hotBlastSlot(t)] = 0;
		hotBlastTo = now;
	}

	/**
	 * Whether the last whole second brought its fire all the hot blast it takes; a twentieth short still counts, so a pump
	 * pushing it a tick late never cools it.
	 */
	private boolean hotBlastFull() {
		catchUpHotBlast();
		long mb = 0;
		for (int t = 1; t <= HOT_BLAST_WINDOW; t++)
			mb += hotBlastArrived[hotBlastSlot(hotBlastTo - t)];
		return mb >= (long) HOT_BLAST_TAKES * (HOT_BLAST_WINDOW - 1);
	}

	/**
	 * Hot blast piped into its footing: only while its fire burns fuel, and only as much as its fire takes, so a stove's
	 * pipe backs up rather than blowing its hot blast through a cold oven.
	 */
	private int takeHotBlast(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || !resource.getFluid().isSame(Chemical.HOT_BLAST.fluid()) || level == null
			|| !isBurningFuel())
			return 0;
		catchUpHotBlast();
		long mb = 0;
		for (int t = 0; t < HOT_BLAST_WINDOW; t++)
			mb += hotBlastArrived[hotBlastSlot(hotBlastTo - t)];
		int wanted = (int) Math.max(0, Math.min(resource.getAmount(), (long) HOT_BLAST_TAKES * HOT_BLAST_WINDOW - mb));
		if (wanted > 0 && action.execute())
			hotBlastArrived[hotBlastSlot(hotBlastTo)] += wanted;
		return wanted;
	}

	/** Whether hot blast fans its burning fire. */
	public boolean isHotBlasted() {
		return hotBlasted;
	}

	/** The heat under its hearth, which passes up through it as through a Furnace. */
	private HeatLevel belowHeat() {
		return HeatSources.heatAt(level, partPos(BeehiveOven.HEARTH).below());
	}

	/** Feeds the next fuel in the firebox to the fire; false if there is none. */
	private boolean takeFuel() {
		ItemStack fuel = firebox.getStackInSlot(0);
		if (!KilnFuels.isFuel(fuel))
			return false;
		burnTime = burnTimeTotal = KilnFuels.burnTime(fuel);
		fuelHeat = KilnFuels.heatOf(fuel);
		ItemStack remainder = fuel.getCraftingRemainingItem();
		fuel.shrink(1);
		firebox.setStackInSlot(0, fuel.isEmpty() ? ItemStack.EMPTY : fuel);
		if (!remainder.isEmpty()) {
			// a lava bucket's empty bucket goes in the tray, or out of the firebox's mouth when the tray is full
			ItemStack left = ItemHandlerHelper.insertItemStacked(tray, remainder, false);
			if (!left.isEmpty())
				Block.popResourceFromFace(level, partPos(BeehiveOven.FIREBOX), facing(), left);
		}
		level.playSound(null, partPos(BeehiveOven.FIREBOX), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 1.4f);
		syncQueued = true;
		return true;
	}

	/**
	 * Works one place on the chamber floor, as a Furnace works a slot; returns how hot the gas its piece gives off as it
	 * fires keeps the oven, burning inside it: as hot as the piece needs, for coal and wood (Cold for anything else).
	 */
	private HeatLevel tickSlot(int slot, double speed) {
		KilnProcessing p = processingFor(slot);
		SlotState previous = slotStates[slot];
		HeatLevel gives = HeatLevel.COLD;
		if (p == null) {
			slotStates[slot] = SlotState.IDLE;
			progress[slot] = 0;
		} else if (!heat.isAtLeast(p.minHeat())) {
			slotStates[slot] = SlotState.TOO_COLD;
			neededHeat[slot] = p.minHeat();
			progress[slot] = Math.max(0, progress[slot] - 2);
		} else {
			KilnProcessing job = p.at(heat);
			required[slot] = job.timeAt(heat, speed);
			ItemStack result = job.resultAt(heat);
			if (!ItemHandlerHelper.insertItemStacked(tray, result, true).isEmpty()) {
				slotStates[slot] = SlotState.BLOCKED;
			} else {
				slotStates[slot] = SlotState.FIRING;
				if (burns(job.byproduct()))
					gives = job.minHeat();
				if (++progress[slot] >= required[slot]) {
					ItemHandlerHelper.insertItemStacked(tray, result, false);
					ItemStack input = chamber.getStackInSlot(slot).copy();
					input.shrink(1);
					chamber.setStackInSlot(slot, input);
					progress[slot] = 0;
					if (level.random.nextInt(4) == 0)
						level.playSound(null, partPos(BeehiveOven.DOOR), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4f,
							0.8f + level.random.nextFloat() * 0.4f);
					vent(job.byproduct());
				}
			}
		}
		if (previous != slotStates[slot])
			syncQueued = true;
		return gives;
	}

	/** Whether what a piece gives off as it fires burns, as coal's tar and wood's spirit do: gases do not. */
	private static boolean burns(FluidStack given) {
		return !given.isEmpty() && !Chemical.isGas(given);
	}

	/**
	 * What a piece gave off as it fired: nothing is kept, as a Furnace keeps it. What burns has burnt inside, flaring at
	 * the chimney mouth; sulfur dioxide goes up the chimney and sinks round the oven as its choking cloud, and a
	 * meteorite's osmium tetroxide as the one that blinds (0.160.0); any other gas, lime's CO2 among them, goes up unseen.
	 */
	private void vent(FluidStack given) {
		if (given.isEmpty() || !(level instanceof ServerLevel server))
			return;
		Vec3 top = chimneyTop();
		Chemical gas = Chemical.of(given.getFluid());
		if (gas == Chemical.SULFUR_DIOXIDE)
			SulfurDioxideCloud.release(server, top, given.getAmount());
		else if (gas == Chemical.OSMIUM_TETROXIDE)
			OsmiumTetroxideCloud.release(server, top, given.getAmount());
		if (!burns(given))
			return;
		lastFlared = level.getGameTime();
		syncQueued = true;
		server.sendParticles(ParticleTypes.FLAME, top.x, top.y + 0.1, top.z, 4, 0.1, 0.08, 0.1, 0.01);
		server.sendParticles(ParticleTypes.LARGE_SMOKE, top.x, top.y + 0.2, top.z, 2, 0.1, 0.05, 0.1, 0.01);
	}

	/** Takes in what is thrown or tipped into its chamber, through its door or down its chimney, and fuel into its firebox. */
	private void takeInThrown() {
		BlockPos origin = origin();
		Direction facing = facing();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, BeehiveOven.chamber(origin, facing))) {
			if (!item.isAlive() || !canFire(item.getItem()))
				continue;
			take(item, spread(item.getItem(), false));
		}
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, BeehiveOven.fireboxRoom(origin, facing))) {
			if (!item.isAlive() || !KilnFuels.isFuel(item.getItem()))
				continue;
			take(item, firebox.insertItem(0, item.getItem().copy(), false));
		}
	}

	private static void take(ItemEntity item, ItemStack rest) {
		if (rest.getCount() == item.getItem().getCount())
			return;
		if (rest.isEmpty())
			item.discard();
		else
			item.setItem(rest);
	}

	/**
	 * Hands what is done down into whatever holds items under its footing, every block of it but the hearth, where
	 * the heat goes, as a Furnace hands it to what is under it.
	 */
	private void pushOutputDown() {
		if (!hasOutput())
			return;
		for (int part = 0; part < 9; part++) {
			if (part == BeehiveOven.HEARTH)
				continue;
			BlockEntity below = level.getBlockEntity(partPos(part).below());
			if (below == null || below instanceof BeehiveOvenBlockEntity)
				continue;
			Optional<IItemHandler> target = below.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve();
			if (target.isEmpty())
				continue;
			for (int i = 0; i < tray.getSlots(); i++) {
				ItemStack stack = tray.getStackInSlot(i);
				if (!stack.isEmpty())
					tray.setStackInSlot(i, ItemHandlerHelper.insertItemStacked(target.get(), stack.copy(), false));
			}
			if (!hasOutput())
				return;
		}
	}

	protected void contentsChanged() {
		syncQueued = true;
		setChanged();
	}

	public boolean isWorking() {
		for (SlotState s : slotStates)
			if (s == SlotState.FIRING)
				return true;
		return false;
	}

	// ------------------------------------------------------------------------------------------------ the chamber

	/**
	 * Puts a stack into the chamber a piece at a time, each where fewest lie, so pieces spread over the floor to fire
	 * side by side before any stack up; returns what is left. Only what it can fire goes in.
	 */
	public ItemStack insertIntoChamber(ItemStack stack) {
		return spread(stack, false);
	}

	private ItemStack spread(ItemStack stack, boolean simulate) {
		if (stack.isEmpty() || !canFire(stack))
			return stack;
		int limit = Math.min(PER_SLOT, stack.getMaxStackSize());
		int[] counts = new int[CHAMBER_SLOTS];
		int[] added = new int[CHAMBER_SLOTS];
		for (int i = 0; i < CHAMBER_SLOTS; i++) {
			ItemStack in = chamber.getStackInSlot(i);
			counts[i] = in.isEmpty() ? 0 : ItemHandlerHelper.canItemStacksStack(in, stack) ? in.getCount() : -1;
		}
		int left = stack.getCount();
		while (left > 0) {
			int best = -1;
			for (int i = 0; i < CHAMBER_SLOTS; i++)
				if (counts[i] >= 0 && counts[i] < limit && (best < 0 || counts[i] < counts[best]))
					best = i;
			if (best < 0)
				break;
			counts[best]++;
			added[best]++;
			left--;
		}
		if (!simulate)
			for (int i = 0; i < CHAMBER_SLOTS; i++)
				if (added[i] > 0)
					chamber.setStackInSlot(i, stack.copyWithCount(counts[i]));
		return left == stack.getCount() ? stack : stack.copyWithCount(left);
	}

	public ItemStack insertFuel(ItemStack stack) {
		return firebox.insertItem(0, stack, false);
	}

	public boolean hasOutput() {
		for (int i = 0; i < tray.getSlots(); i++)
			if (!tray.getStackInSlot(i).isEmpty())
				return true;
		return false;
	}

	public ItemStack takeOutput() {
		for (int i = 0; i < tray.getSlots(); i++) {
			ItemStack stack = tray.getStackInSlot(i);
			if (!stack.isEmpty()) {
				tray.setStackInSlot(i, ItemStack.EMPTY);
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/** The last place on the floor holding anything, whole: what a sneaking click takes back once nothing is done. */
	private ItemStack takeInput() {
		for (int i = CHAMBER_SLOTS - 1; i >= 0; i--) {
			ItemStack stack = chamber.getStackInSlot(i);
			if (!stack.isEmpty()) {
				chamber.setStackInSlot(i, ItemStack.EMPTY);
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/**
	 * What a sneaking click takes back out, whatever is in hand, as at a Furnace: finished things first, then what waits
	 * in the chamber, a place at a time, and once the chamber is empty the fuel in the firebox. A fire already burning
	 * keeps the piece it burns.
	 */
	public ItemStack takeBack() {
		ItemStack taken = takeOutput();
		if (taken.isEmpty())
			taken = takeInput();
		if (taken.isEmpty()) {
			taken = firebox.getStackInSlot(0);
			if (!taken.isEmpty())
				firebox.setStackInSlot(0, ItemStack.EMPTY);
		}
		return taken;
	}

	public boolean hasAnythingToTakeBack() {
		if (hasOutput() || !firebox.getStackInSlot(0).isEmpty())
			return true;
		for (int i = 0; i < CHAMBER_SLOTS; i++)
			if (!chamber.getStackInSlot(i).isEmpty())
				return true;
		return false;
	}

	public void dropContents() {
		if (level == null)
			return;
		Vec3 at = Vec3.atCenterOf(worldPosition);
		for (ItemStackHandler handler : new ItemStackHandler[] { chamber, firebox, tray })
			for (int i = 0; i < handler.getSlots(); i++)
				Containers.dropItemStack(level, at.x, at.y, at.z, handler.getStackInSlot(i));
	}

	public ItemStack getChamberItem(int slot) {
		return chamber.getStackInSlot(slot);
	}

	public ItemStack getFuelItem() {
		return firebox.getStackInSlot(0);
	}

	public SlotState getSlotState(int slot) {
		return slotStates[slot];
	}

	public float getProgress(int slot) {
		return required[slot] <= 0 ? 0 : Math.min(1, progress[slot] / (float) required[slot]);
	}

	// ------------------------------------------------------------------------------------------------ fire

	public boolean isLit() {
		return lit;
	}

	/** Its own fire is burning fuel. */
	public boolean isBurningFuel() {
		return lit && burnTime > 0;
	}

	private boolean hasFuelToLight() {
		return burnTime > 0 || KilnFuels.isFuel(firebox.getStackInSlot(0));
	}

	/** Whether a flame put to it now would light it. */
	public boolean canLight() {
		return !lit && hasFuelToLight() && hasAir();
	}

	/** Its fire needs air to burn in: not on the moon, where it will not light. */
	private boolean hasAir() {
		return !Moon.isAirless(level);
	}

	/** Lights its fire, as flint and steel, a fire charge or a stick rubbed on it does; false if it can't be lit. */
	public boolean light() {
		if (level == null || level.isClientSide || !canLight())
			return false;
		setLit(true);
		level.playSound(null, partPos(BeehiveOven.FIREBOX), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 0.8f);
		return true;
	}

	/** A shovel puts its fire out, leaving its fuel in, part-burnt or not; its brickwork cools from as hot as it was. */
	public boolean douse() {
		if (level == null || level.isClientSide || !lit)
			return false;
		setLit(false);
		level.playSound(null, partPos(BeehiveOven.FIREBOX), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1, 1);
		if (level instanceof ServerLevel server) {
			Vec3 mouth = BeehiveOven.world(origin(), facing(), BeehiveOven.FIREBOX_MOUTH);
			server.sendParticles(ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, 8, 0.12, 0.05, 0.12, 0.02);
		}
		return true;
	}

	/** Its fuel is gone, or on the moon its air: it has to be lit again. Fuel left part-burnt keeps its heat. */
	private void goOut() {
		if (burnTime <= 0)
			fuelHeat = HeatLevel.COLD;
		setLit(false);
		level.playSound(null, partPos(BeehiveOven.FIREBOX), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.6f);
	}

	private void setLit(boolean value) {
		if (lit == value)
			return;
		lit = value;
		syncQueued = true;
		setChanged();
		BlockPos at = partPos(BeehiveOven.FIREBOX);
		BlockState state = level.getBlockState(at);
		if (state.getBlock() instanceof BeehiveOvenBlock && state.getValue(BeehiveOvenBlock.LIT) != value)
			level.setBlock(at, state.setValue(BeehiveOvenBlock.LIT, value), Block.UPDATE_CLIENTS);
	}

	/**
	 * Shows its heat on every one of its blocks (the parts its glow is seen at draw it; the rest carry it so that
	 * whichever brick is looked at says how hot the oven is, to a quest or a tooltip), and tells comparators against any
	 * of its blocks. Only the clients are told: Create's pipes and pumps take a neighbour's block update to mean their
	 * pipework changed. A level changes about every half minute at most, so this is rare.
	 */
	private void showHeat() {
		BlockPos origin = origin();
		Direction facing = facing();
		for (int part = 0; part < BeehiveOven.PARTS; part++) {
			BlockPos at = origin.offset(BeehiveOven.offset(part, facing));
			BlockState state = level.getBlockState(at);
			if (!(state.getBlock() instanceof BeehiveOvenBlock))
				continue;
			if (state.getValue(BeehiveOvenBlock.HEAT) != heat.ordinal()) {
				state = state.setValue(BeehiveOvenBlock.HEAT, heat.ordinal());
				level.setBlock(at, state, Block.UPDATE_CLIENTS);
			}
			if (BeehiveOven.outside(part))
				level.updateNeighbourForOutputSignal(at, state.getBlock());
		}
	}

	// ------------------------------------------------------------------------------------------------ on its top

	@Override
	public HeatLevel getHeat() {
		BeehiveOvenBlockEntity core = core();
		return core == null ? HeatLevel.COLD : core.heat;
	}

	/** How hot its brickwork is, in °C. */
	public float bricks() {
		return bricks;
	}

	/** How hot the gas off its charge keeps it, burning inside; Cold when nothing gives one off. */
	public HeatLevel gas() {
		return gas;
	}

	/**
	 * What a boiler on its chimney mouth gets: its brickwork's own heat, or whatever the block under its hearth would give
	 * a boiler directly, whichever is more. Heat from below is not turned up, as through a Furnace.
	 */
	public float boilerHeat() {
		return Float.isNaN(boilerHeat) ? BoilerHeater.NO_HEAT : boilerHeat;
	}

	private void updateBoilerHeat(HeatLevel own) {
		BlockPos below = partPos(BeehiveOven.HEARTH).below();
		float newHeat = Math.max(KilnBlockEntity.boilerHeatOf(own), BoilerHeater.findHeat(level, below,
			level.getBlockState(below)));
		if (newHeat == boilerHeat)
			return;
		boilerHeat = newHeat;
		syncQueued = true;
		// a boiler looks at its heaters again only when the block under it changes, so it is told
		if (level.getBlockEntity(partPos(BeehiveOven.CROWN).above()) instanceof FluidTankBlockEntity tank)
			tank.updateBoilerTemperature();
	}

	/** The boiler on its chimney mouth, if it has an engine or whistle to drive. */
	@Nullable
	public FluidTankBlockEntity activeBoilerAbove() {
		if (level == null
			|| !(level.getBlockEntity(partPos(BeehiveOven.CROWN).above()) instanceof FluidTankBlockEntity tank))
			return null;
		FluidTankBlockEntity controller = tank.getControllerBE();
		return controller != null && controller.boiler.isActive() ? controller : null;
	}

	/** What a basin on its chimney mouth gets, as a boiler does; read by Create's basin through its mixin. */
	public BlazeBurnerBlock.HeatLevel basinHeat() {
		return basinHeat;
	}

	private void updateBasinHeat(HeatLevel own) {
		BlazeBurnerBlock.HeatLevel fromFire = KilnBlockEntity.basinHeatOf(own);
		BlazeBurnerBlock.HeatLevel fromBelow = BasinBlockEntity
			.getHeatLevelOf(level.getBlockState(partPos(BeehiveOven.HEARTH).below()));
		BlazeBurnerBlock.HeatLevel newHeat = fromFire.ordinal() >= fromBelow.ordinal() ? fromFire : fromBelow;
		if (newHeat == basinHeat)
			return;
		basinHeat = newHeat;
		syncQueued = true;
		// a mixer or press looks for a recipe again only when its basin's contents change, so the basin is told
		if (level.getBlockEntity(partPos(BeehiveOven.CROWN).above()) instanceof BasinBlockEntity basin)
			basin.notifyChangeOfContents();
	}

	// ------------------------------------------------------------------------------------------------ bellows

	/** Air blown into its footing fans its fire; blown anywhere higher, it does nothing. */
	@Override
	public void blow(long gameTime) {
		BeehiveOvenBlockEntity core = core();
		if (core != null && takesAir())
			core.lastBlown = gameTime;
	}

	@Override
	public boolean takesAir() {
		int part = part();
		return part >= 0 && BeehiveOven.course(part) == 0;
	}

	@Override
	public String noAirKey() {
		return "oven_wall";
	}

	@Override
	public boolean isBoostedByBellows() {
		BeehiveOvenBlockEntity core = core();
		return core != null && core.boosted;
	}

	/** Its own fire burning: its brickwork cooling, or its charge's gas, is none for a bellows to fan. */
	@Override
	public boolean hasFire() {
		BeehiveOvenBlockEntity core = core();
		return core != null && core.isBurningFuel();
	}

	/** A bellows just blew into its footing: the firebox roars and the chimney coughs. */
	@Override
	public void puff() {
		BeehiveOvenBlockEntity core = core();
		if (core == null || level == null || !core.isBurningFuel())
			return;
		RandomSource r = level.random;
		BlockPos origin = core.origin();
		Direction facing = core.facing();
		Vec3 out = Vec3.atLowerCornerOf(facing.getNormal());
		Vec3 mouth = BeehiveOven.world(origin, facing, BeehiveOven.FIREBOX_MOUTH);
		Vec3 side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
		for (int i = 0; i < 3; i++) {
			Vec3 at = mouth.add(side.scale((r.nextDouble() - .5) * .4));
			level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, out.x * 0.04, 0.015, out.z * 0.04);
		}
		Vec3 top = core.chimneyTop();
		level.addParticle(ParticleTypes.LARGE_SMOKE, top.x, top.y, top.z, 0, 0.06, 0);
	}

	// ------------------------------------------------------------------------------------------------ effects

	/** The middle of its chimney mouth, at its top. */
	public Vec3 chimneyTop() {
		return BeehiveOven.world(origin(), facing(), BeehiveOven.CHIMNEY);
	}

	/** Something stands on its chimney mouth, a crucible or a boiler, so its smoke comes out round it. */
	private boolean capped() {
		BlockPos above = partPos(BeehiveOven.CROWN).above();
		return !level.getBlockState(above).getCollisionShape(level, above).isEmpty();
	}

	/** Flared at its chimney mouth in the last two seconds. */
	public boolean isFlaring() {
		return level != null && level.getGameTime() - lastFlared < 40;
	}

	private void tickEffects() {
		RandomSource r = level.random;
		BlockPos origin = origin();
		Direction facing = facing();
		Vec3 out = Vec3.atLowerCornerOf(facing.getNormal());
		Vec3 side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
		int h = heat.ordinal();
		boolean burning = lit || gas != HeatLevel.COLD;
		boolean capped = capped();
		Vec3 top = chimneyTop();

		// smoke from the chimney, thicker the hotter it burns; round what stands on its mouth if anything does
		if (burning && r.nextInt(5 - Math.min(3, h)) == 0) {
			ParticleOptions smoke = r.nextInt(6) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.SMOKE;
			Vec3 at = top;
			Vec3 drift = new Vec3(0, 0.04 + 0.01 * h, 0);
			if (capped) {
				double angle = r.nextDouble() * Math.PI * 2;
				Vec3 round = new Vec3(Math.cos(angle), 0, Math.sin(angle));
				at = top.add(round.scale(0.5)).add(0, 0.05, 0);
				drift = round.scale(0.02).add(0, 0.03, 0);
			}
			level.addParticle(smoke, at.x + (r.nextDouble() - .5) * .25, at.y, at.z + (r.nextDouble() - .5) * .25,
				drift.x, drift.y, drift.z);
		} else if (!burning && bricks > 200 && r.nextInt(14) == 0) {
			// out, and still hot: a wisp now and then
			level.addParticle(ParticleTypes.SMOKE, top.x + (r.nextDouble() - .5) * .2, top.y,
				top.z + (r.nextDouble() - .5) * .2, 0, 0.02, 0);
		}

		// its charge's gas burning: flames at the chimney mouth, as a beehive oven's top flared while it coked
		if ((gas != HeatLevel.COLD || isFlaring()) && !capped && r.nextInt(3) == 0)
			level.addParticle(ParticleTypes.FLAME, top.x + (r.nextDouble() - .5) * .3, top.y + 0.02,
				top.z + (r.nextDouble() - .5) * .3, 0, 0.03 + r.nextDouble() * 0.03, 0);

		// flames licking out of the firebox
		if (lit && r.nextInt(4 - Math.min(2, h)) == 0) {
			Vec3 mouth = BeehiveOven.world(origin, facing, BeehiveOven.FIREBOX_MOUTH)
				.add(side.scale((r.nextDouble() - .5) * .35));
			ParticleOptions flame = h >= HeatLevel.HOT.ordinal() ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME;
			level.addParticle(flame, mouth.x, mouth.y, mouth.z, out.x * 0.008, 0.01, out.z * 0.008);
		}

		// at Searing and above, embers pop out of the door
		if (h >= HeatLevel.SEARING.ordinal() && r.nextInt(18) == 0) {
			Vec3 door = BeehiveOven.world(origin, facing, BeehiveOven.DOOR_MOUTH);
			level.addParticle(ParticleTypes.LAVA, door.x, door.y - 0.2, door.z, 0, 0, 0);
		}

		// each piece shows its state: smoke off what fires, ash over what waits for more heat
		for (int i = 0; i < CHAMBER_SLOTS; i++) {
			if (slotStates[i] == SlotState.IDLE || r.nextInt(40) != 0)
				continue;
			Vec3 at = BeehiveOven.world(origin, facing, BeehiveOven.slotPoint(i));
			if (slotStates[i] == SlotState.FIRING)
				level.addParticle(ParticleTypes.SMOKE, at.x, at.y + 0.1, at.z, 0, 0.02, 0);
			else if (slotStates[i] == SlotState.TOO_COLD)
				level.addParticle(ParticleTypes.WHITE_ASH, at.x, at.y + 0.1, at.z, 0, 0.01, 0);
		}

		if (!isVirtual() && burning && r.nextInt(70) == 0) {
			Vec3 mouth = BeehiveOven.world(origin, facing, BeehiveOven.FIREBOX_MOUTH);
			level.playLocalSound(mouth.x, mouth.y, mouth.z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1,
				0.8f, false);
		}
	}

	@Override
	protected AABB createRenderBoundingBox() {
		BlockPos origin = origin();
		return new AABB(origin, origin.offset(BeehiveOven.WIDTH, BeehiveOven.HEIGHT, BeehiveOven.WIDTH));
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		BeehiveOvenBlockEntity core = core();
		if (core == null)
			return false;
		core.describe(tooltip);
		return true;
	}

	private void describe(List<Component> tooltip) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.heat").withStyle(ChatFormatting.GRAY)
			.append(heat.displayName())));
		tooltip.add(line(brickwork().withStyle(ChatFormatting.GRAY)));
		HeatLevel own = HeatSources.fromCelsius(bricks);
		if (heat != own)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.beehive_oven.below", heat.displayName())
				.withStyle(ChatFormatting.GRAY)));
		if (hotBlasted)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.beehive_oven.hot_blast",
				fuelHeat.boostedByHotBlast().displayName()).withStyle(ChatFormatting.GOLD)));
		else if (boosted)
			tooltip.add(line(Component.translatable(fuelHeat.boostedByBellows() != fuelHeat
				? "esoterra_core.goggles.beehive_oven.fanned_hotter" : "esoterra_core.goggles.beehive_oven.fanned")
				.withStyle(ChatFormatting.GOLD)));
		if (isBurningFuel())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.fuel",
				burnTime / (BURN_RATE * (boosted ? 2 : 1)) / 20, fuelHeat.displayName()).withStyle(ChatFormatting.GRAY)));
		else if (canLight())
			tooltip.add(line(
				Component.translatable("esoterra_core.goggles.beehive_oven.unlit").withStyle(ChatFormatting.GOLD)));
		if (gas != HeatLevel.COLD)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.beehive_oven.gas", gas.displayName())
				.withStyle(ChatFormatting.GOLD)));

		if (activeBoilerAbove() != null) {
			float boiling = boilerHeat();
			String key = boiling >= 2 ? "superheated" : boiling >= 1 ? "kindled" : boiling == 0 ? "passive" : "none";
			tooltip.add(line(Component.translatable("esoterra_core.goggles.boiler." + key)
				.withStyle(boiling >= 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
			if (boiling < 1)
				tooltip.add(line(Component.translatable("esoterra_core.goggles.boiler.hint_oven")
					.withStyle(ChatFormatting.DARK_GRAY)));
		}
		if (level != null && level.getBlockEntity(partPos(BeehiveOven.CROWN).above()) instanceof BasinBlockEntity) {
			boolean heating = basinHeat.isAtLeast(BlazeBurnerBlock.HeatLevel.FADING);
			String key = switch (basinHeat) {
				case NONE -> "none";
				case SMOULDERING -> "warm";
				case FADING, KINDLED -> "heated";
				case SEETHING -> "superheated";
			};
			tooltip.add(line(Component.translatable("esoterra_core.goggles.basin." + key)
				.withStyle(heating ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
			if (!heating)
				tooltip.add(line(Component.translatable("esoterra_core.goggles.basin.hint_oven")
					.withStyle(ChatFormatting.DARK_GRAY)));
		}

		// what is in the chamber, each kind once: how many, and how the pieces of it are getting on
		Map<Item, List<Integer>> kinds = new LinkedHashMap<>();
		for (int i = 0; i < CHAMBER_SLOTS; i++)
			if (!chamber.getStackInSlot(i).isEmpty())
				kinds.computeIfAbsent(chamber.getStackInSlot(i).getItem(), k -> new ArrayList<>()).add(i);
		for (List<Integer> slots : kinds.values()) {
			ItemStack first = chamber.getStackInSlot(slots.get(0));
			int count = 0;
			for (int slot : slots)
				count += chamber.getStackInSlot(slot).getCount();
			tooltip.add(Component.literal("     ").append(first.getHoverName().copy().withStyle(ChatFormatting.WHITE))
				.append(Component.literal(" x" + count + "  ").withStyle(ChatFormatting.GRAY)).append(status(slots)));
		}
		if (hasOutput()) {
			int done = 0;
			for (int i = 0; i < tray.getSlots(); i++)
				done += tray.getStackInSlot(i).getCount();
			tooltip.add(line(Component.translatable("esoterra_core.goggles.beehive_oven.done", done)
				.withStyle(ChatFormatting.GRAY)));
		}
	}

	/**
	 * Its brickwork's heat, and where it is going: how soon it will reach its next level as it warms, or how long it will
	 * keep its level as it cools.
	 */
	private MutableComponent brickwork() {
		int celsius = Math.round(bricks);
		HeatLevel own = HeatSources.fromCelsius(bricks);
		if (bricks < target - 1) {
			float next = HeatLevel.byId(own.ordinal() + 1) == own ? Float.NaN : threshold(own.hotter());
			if (!Float.isNaN(next) && next <= target) {
				int seconds = Math.max(1, Math.round((next - bricks) / (RISE * (boosted || hotBlasted ? 2 : 1)) / 20));
				return Component.translatable("esoterra_core.goggles.beehive_oven.heating", celsius,
					own.hotter().displayName(), seconds);
			}
		} else if (bricks > target + 1 && own != HeatLevel.COLD) {
			float floor = threshold(own);
			if (floor > target) {
				int seconds = Math.max(1, Math.round((float) Math.log((bricks - target) / (floor - target)) / LOSS / 20));
				return Component.translatable("esoterra_core.goggles.beehive_oven.cooling", celsius, own.displayName(),
					seconds);
			}
		}
		return Component.translatable("esoterra_core.goggles.beehive_oven.bricks", celsius);
	}

	/** The least °C its brickwork is this hot at, Power Grid's thresholds ({@link HeatSources#fromCelsius}). */
	private static float threshold(HeatLevel level) {
		return switch (level) {
			case COLD -> 0;
			case WARM -> 200;
			case HOT -> 400;
			case SEARING -> 600;
			case BLAZING -> 1200;
		};
	}

	/** How the pieces of one kind in the chamber are getting on: the furthest along of those firing, or why none is. */
	private Component status(List<Integer> slots) {
		float best = -1;
		for (int slot : slots)
			if (slotStates[slot] == SlotState.FIRING)
				best = Math.max(best, getProgress(slot));
		if (best >= 0)
			return Component.literal((int) (best * 100) + "%").withStyle(ChatFormatting.GREEN);
		int slot = slots.get(0);
		return switch (slotStates[slot]) {
			case TOO_COLD -> Component.translatable("esoterra_core.goggles.needs_heat", neededHeat[slot].displayName())
				.withStyle(ChatFormatting.RED);
			case BLOCKED -> Component.translatable("esoterra_core.goggles.tray_full").withStyle(ChatFormatting.GOLD);
			default -> Component.translatable("esoterra_core.goggles.cannot_fire").withStyle(ChatFormatting.DARK_GRAY);
		};
	}

	private static MutableComponent line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!isCore())
			return;
		tag.put("Chamber", chamber.serializeNBT());
		tag.put("Firebox", firebox.serializeNBT());
		tag.put("Tray", tray.serializeNBT());
		tag.putIntArray("Progress", progress);
		tag.putIntArray("Required", required);
		int[] states = new int[CHAMBER_SLOTS];
		int[] needed = new int[CHAMBER_SLOTS];
		for (int i = 0; i < CHAMBER_SLOTS; i++) {
			states[i] = slotStates[i].ordinal();
			needed[i] = neededHeat[i].ordinal();
		}
		tag.putIntArray("States", states);
		tag.putIntArray("Needed", needed);
		tag.putBoolean("Lit", lit);
		tag.putInt("BurnTime", burnTime);
		tag.putInt("BurnTimeTotal", burnTimeTotal);
		tag.putInt("FuelHeat", fuelHeat.ordinal());
		tag.putInt("Heat", heat.ordinal());
		tag.putFloat("Bricks", bricks);
		tag.putFloat("Target", target);
		tag.putInt("Gas", gas.ordinal());
		tag.putBoolean("Boosted", boosted);
		tag.putBoolean("HotBlasted", hotBlasted);
		if (!Float.isNaN(boilerHeat))
			tag.putFloat("BoilerHeat", boilerHeat);
		tag.putInt("BasinHeat", basinHeat.ordinal());
		tag.putLong("Flared", lastFlared);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (!tag.contains("Chamber"))
			return;
		chamber.deserializeNBT(tag.getCompound("Chamber"));
		firebox.deserializeNBT(tag.getCompound("Firebox"));
		tray.deserializeNBT(tag.getCompound("Tray"));
		copyInto(tag.getIntArray("Progress"), progress);
		copyInto(tag.getIntArray("Required"), required);
		int[] states = tag.getIntArray("States");
		int[] needed = tag.getIntArray("Needed");
		for (int i = 0; i < CHAMBER_SLOTS; i++) {
			slotStates[i] = i < states.length ? SlotState.values()[Math.min(states[i], SlotState.values().length - 1)]
				: SlotState.IDLE;
			neededHeat[i] = i < needed.length ? HeatLevel.byId(needed[i]) : HeatLevel.COLD;
			cachedFor[i] = null;
		}
		lit = tag.getBoolean("Lit");
		burnTime = tag.getInt("BurnTime");
		burnTimeTotal = tag.getInt("BurnTimeTotal");
		fuelHeat = HeatLevel.byId(tag.getInt("FuelHeat"));
		heat = HeatLevel.byId(tag.getInt("Heat"));
		bricks = tag.contains("Bricks") ? tag.getFloat("Bricks") : ROOM;
		target = tag.contains("Target") ? tag.getFloat("Target") : ROOM;
		gas = HeatLevel.byId(tag.getInt("Gas"));
		boosted = tag.getBoolean("Boosted");
		hotBlasted = tag.getBoolean("HotBlasted");
		boilerHeat = tag.contains("BoilerHeat") ? tag.getFloat("BoilerHeat") : Float.NaN;
		basinHeat = BlazeBurnerBlock.HeatLevel.byIndex(
			Math.min(tag.getInt("BasinHeat"), BlazeBurnerBlock.HeatLevel.values().length - 1));
		lastFlared = tag.contains("Flared") ? tag.getLong("Flared") : Long.MIN_VALUE / 2;
	}

	private static void copyInto(int[] from, int[] to) {
		System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	/**
	 * What a funnel, chute, hopper or arm at one of its parts reaches: fuel at the firebox, what is done at the rest of
	 * the footing, and the chamber everywhere above the footing, the door and the chimney mouth among it. A pipe reaches
	 * its fire at any of its footing (0.142.0), for hot blast.
	 */
	public <T> LazyOptional<T> partCapability(Capability<T> cap, int part) {
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return part >= 0 && BeehiveOven.course(part) == 0 ? tuyereCap.cast() : LazyOptional.empty();
		if (cap != ForgeCapabilities.ITEM_HANDLER || part < 0)
			return LazyOptional.empty();
		if (part == BeehiveOven.FIREBOX)
			return fuelCap.cast();
		if (BeehiveOven.course(part) == 0)
			return trayCap.cast();
		return chamberCap.cast();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER
			|| cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side.getAxis().isHorizontal())) {
			BeehiveOvenBlockEntity core = core();
			if (core != null && !core.isRemoved()) {
				LazyOptional<T> found = core.partCapability(cap, part());
				if (found.isPresent())
					return found;
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		chamberCap.invalidate();
		fuelCap.invalidate();
		trayCap.invalidate();
		tuyereCap.invalidate();
	}

	/** Its footing as pipes see it: hot blast goes in to its fire ({@link #takeHotBlast}); it keeps none, and gives none. */
	private class Tuyeres implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return FluidStack.EMPTY;
		}

		@Override
		public int getTankCapacity(int tank) {
			return HOT_BLAST_TAKES * HOT_BLAST_WINDOW;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return stack.getFluid().isSame(Chemical.HOT_BLAST.fluid());
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return takeHotBlast(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}

	/** The chamber as automation sees it: pieces put in spread over the floor ({@link #spread}); nothing comes out. */
	private class Charging implements IItemHandler {
		@Override
		public int getSlots() {
			return CHAMBER_SLOTS;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return chamber.getStackInSlot(slot);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return spread(stack, simulate);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return PER_SLOT;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return canFire(stack);
		}
	}

	/** Lets automation only put in, or only take out. */
	private record Restricted(ItemStackHandler inner, boolean canInsert, boolean canExtract) implements IItemHandler {
		@Override
		public int getSlots() {
			return inner.getSlots();
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return inner.getStackInSlot(slot);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return canInsert ? inner.insertItem(slot, stack, simulate) : stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return canExtract ? inner.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return inner.getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return canInsert && inner.isItemValid(slot, stack);
		}
	}
}
