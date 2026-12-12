package com.mcremix.accelerator;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;
import org.patryk3211.powergrid.electricity.sim.node.OwnedFloatingNode;

import com.mcremix.element.Element;
import com.mcremix.element.Elements;
import com.mcremix.element.PeriodicTable;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.radiation.Radiating;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A cyclotron at work (0.134.0, the element goal's last stage): the core of the multiblock ({@link CyclotronLayout}),
 * holding everything the cyclotron holds and doing its sums.
 * <p>
 * Its ion source burns whatever is fed it of the beam's element, as a furnace burns fuel: any pure form of it, a nugget's
 * worth or a millibucket of its gas making {@link #BEAM_PER_UNIT} ticks of beam (card 135's pick). The beam, sped up
 * round the dees by the RF resonator and bent round by the coils, hits the target wheel in the target chamber, and a
 * pair of the design's table ({@link AcceleratingRecipe}) makes an atom every so many minutes of beam, shown coming
 * steadily in the goggles (cards 133 and 134). Each atom goes into an empty Atom Trap waiting in the port, and the filled
 * trap out into whatever stands in front of the target chamber, a chest, a funnel or a belt, or waits in the port until
 * a hand takes it. The wheel wears a little each minute of beam, and spent after about six hours it is bare again, to
 * be coated anew (card 136).
 * <p>
 * Its power (card 132): the resonator draws 2 kW to speed up a light beam and 6 kW a heavy one, and copper coils 6 kW
 * more; superconducting coils draw nothing, but only while liquid helium keeps them cold (card 131): its cryostat boils
 * a millibucket every {@link #BOIL_EVERY} ticks whether the beam runs or not, and gives back the helium it boiled, to be
 * pumped away, squeezed and liquefied again. It draws its power as a power supply does, taking what it needs whatever
 * the voltage, up to {@link #MOST_AMPS} amps.
 * <p>
 * While the beam runs the target chamber gives off a strong radiation, a dose of {@link #BEAM_DOSE} a second a block
 * away, on top of its wheel's own (card 137).
 */
public class CyclotronBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation, Radiating {
	/** Watts the resonator draws for a light beam (helium to oxygen) and a heavy one (calcium to zinc). */
	public static final float RF_LIGHT = 2000, RF_HEAVY = 6000;
	/** Watts copper coils draw on top. */
	public static final float COPPER_COILS = 6000;
	/** The most current it draws, so a weak supply leaves it short rather than melts its wires. */
	public static final double MOST_AMPS = 50;
	/** It runs on this share of what it needs or more. */
	public static final double ENOUGH = 0.95;
	/** Ohms it starts from, and the bounds it keeps to. */
	static final double START_OHMS = 20, LEAST_OHMS = 0.25, MOST_OHMS = 100_000;
	/** Ticks of beam a unit of feed makes: a nugget's worth, or a millibucket of gas. */
	public static final int BEAM_PER_UNIT = 2400;
	/** mB of a beam's fluid the ion source holds. */
	public static final int FEED_TANK = 1000;
	/** mB of liquid helium the cryostat holds, and how much keeps the coils cold. */
	public static final int CRYOSTAT = 1000, COLD_FROM = 100;
	/** Ticks between each mB of liquid helium boiling off. */
	public static final int BOIL_EVERY = 100;
	/** mB of boiled-off helium it keeps for a pump before it vents it. */
	public static final int BOIL_OFF_TANK = 1000;
	/** Empty traps it holds, and filled ones that can wait in the port. */
	public static final int TRAPS = 16, WAITING = 16;
	/** Ticks of beam that wear a wheel a point. */
	public static final int WEAR_EVERY = 1200;
	/** The beam's own radiation at a block from the target chamber, a dose a second. */
	public static final double BEAM_DOSE = 3;
	static final int SYNC_EVERY = 10;
	/** Wire of any metal, worth two nuggets of beam. */
	private static final TagKey<Item> WIRES = ItemTags.create(new ResourceLocation("forge", "wires"));

	public enum Status {
		WORKING, NO_TARGET, NO_FEED, NO_PAIR, NO_TRAP, COILS_TOO_WEAK, COILS_WARM, PORT_FULL, NO_POWER, TOO_WEAK;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	// set while the circuit is built, during construction, so it has no initial value here
	private SwitchedWire load;
	private double ohms = START_OHMS;

	private ItemStack wheel = ItemStack.EMPTY;
	private ItemStack feed = ItemStack.EMPTY;
	private ItemStack traps = ItemStack.EMPTY;
	private ItemStack waiting = ItemStack.EMPTY;
	private final FluidTank feedTank = new FluidTank(FEED_TANK, this::feeds) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	private final FluidTank cryostat = new FluidTank(CRYOSTAT, s -> isLiquidHelium(s) && superconducting()) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	private final FluidTank boilOff = new FluidTank(BOIL_OFF_TANK, s -> s.getFluid().isSame(Chemical.HELIUM.fluid())) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/** The element burning in the ion source, and ticks of beam left of it. */
	@Nullable
	private Element burning;
	private int beamLeft;
	/** Ticks of beam put into the next atom, and the pair they were for. */
	private int progress;
	@Nullable
	private ResourceLocation progressFor;
	/** Ticks of beam since the wheel last wore a point. */
	private int wear;
	private int boilIn = BOIL_EVERY;
	@Nullable
	private AcceleratingRecipe recipe;
	private Status status = Status.NO_TARGET;
	private float watts, need, volts;
	private int syncIn;
	private boolean contentsChanged;
	/** What a client shows: the pair's atom, how far it is, and the beam's element. */
	private ItemStack shownResult = ItemStack.EMPTY;
	private float shownProgress;
	private int shownBeam;
	private int shownAtomTicks;
	/** How far round the wheel has turned, on a client. */
	public float spin, lastSpin;

	private final LazyOptional<IItemHandler> items = LazyOptional.of(Slots::new);
	private final LazyOptional<IFluidHandler> fluids = LazyOptional.of(Fluids::new);

	public CyclotronBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		load = builder.connectSwitch((float) START_OHMS, builder.terminalNode(0), builder.terminalNode(1), false);
	}

	// ------------------------------------------------------------------------------------------------ what it is

	public boolean superconducting() {
		return CyclotronParts.superconducting(getBlockState());
	}

	public Direction facing() {
		return CyclotronBlock.facing(getBlockState());
	}

	/** The cyclotron's square's lowest north-west corner. */
	public BlockPos origin() {
		return CyclotronBlock.origin(worldPosition, getBlockState());
	}

	/** Where something a local offset from the lowest north-west corner (as drawn facing north) is. */
	public BlockPos at(BlockPos local) {
		return origin().offset(CyclotronLayout.turn(local, facing()));
	}

	/** Where a point {@code (x, y, z)} pixels across the cyclotron, as drawn facing north, is in the world. */
	public Vec3 world(double x, double y, double z) {
		return Vec3.atLowerCornerOf(origin()).add(CyclotronLayout.turn(x, y, z, facing()));
	}

	/** The block in front of the target chamber, which filled traps go out into. */
	public BlockPos port() {
		return at(CyclotronLayout.PORT);
	}

	public ItemStack wheel() {
		return wheel;
	}

	public ItemStack feed() {
		return feed;
	}

	public ItemStack traps() {
		return traps;
	}

	/** Filled traps waiting in the port. */
	public ItemStack waiting() {
		return waiting;
	}

	public FluidStack feedFluid() {
		return feedTank.getFluid();
	}

	public FluidStack liquidHelium() {
		return cryostat.getFluid();
	}

	public FluidStack boiledOff() {
		return boilOff.getFluid();
	}

	public Status status() {
		return status;
	}

	public boolean running() {
		return status == Status.WORKING;
	}

	public float watts() {
		return watts;
	}

	public float need() {
		return need;
	}

	public float volts() {
		return volts;
	}

	/** Whether superconducting coils are cold enough to carry their current. */
	public boolean cold() {
		return superconducting() && cryostat.getFluidAmount() >= COLD_FROM;
	}

	/** The element of the beam it would run now: what is burning, or else what it is fed. */
	@Nullable
	public Element beam() {
		if (level != null && level.isClientSide)
			return shownBeam <= 0 ? null : PeriodicTable.get(shownBeam);
		return beamLeft > 0 && burning != null ? burning : fedElement();
	}

	/** The element of what is in the ion source, its slot first, then its tank. */
	@Nullable
	public Element fedElement() {
		Element element = itemElement(feed);
		if (element != null)
			return element;
		return feedTank.isEmpty() ? null : Elements.index().of(feedTank.getFluid().getFluid());
	}

	/** How far through the next atom it is, from 0 to 1. */
	public float progress() {
		if (level != null && level.isClientSide)
			return shownProgress;
		return recipe == null || progressFor == null || !progressFor.equals(recipe.getId()) ? 0
			: Math.min(1, progress / (float) recipe.ticks());
	}

	/** The trap the next atom fills, as a client is told. */
	public ItemStack making() {
		if (level != null && level.isClientSide)
			return shownResult;
		return recipe == null ? ItemStack.EMPTY : recipe.result();
	}

	/** Watts it needs to run the pair it has: the resonator's, and copper coils' on top. */
	public float needFor(AcceleratingRecipe recipe) {
		float rf = recipe.superconducting() ? RF_HEAVY : RF_LIGHT;
		return superconducting() ? rf : rf + COPPER_COILS;
	}

	/** Ticks of beam its feed makes, what is burning with it. */
	public long beamTicks() {
		long ticks = beamLeft;
		Element fed = fedElement();
		if (fed != null && (burning == null || beamLeft <= 0 || fed.equals(burning))) {
			if (fed.equals(itemElement(feed)))
				ticks += (long) units(feed) * feed.getCount() * BEAM_PER_UNIT;
			// the tank only while it holds the same element: another waits until the slot's runs out, for its own pair
			if (!feedTank.isEmpty() && fed.equals(Elements.index().of(feedTank.getFluid().getFluid())))
				ticks += (long) (feedTank.getFluidAmount() / mbPerUnit(feedTank.getFluid())) * BEAM_PER_UNIT;
		}
		return ticks;
	}

	// ------------------------------------------------------------------------------------------------ what it takes

	/**
	 * The element an item fed to the ion source is, if it is one on its own and not a bucket, flask or other container
	 * of one, which pours in as a fluid instead (liquid helium into the cryostat).
	 */
	@Nullable
	public static Element itemElement(ItemStack stack) {
		if (stack.isEmpty() || stack.getItem() instanceof BucketItem
			|| stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent())
			return null;
		return Elements.index().of(stack);
	}

	/** Units of beam an item makes: a nugget one, a wire two, a block 81, an ampoule's gas one, anything else nine. */
	public static int units(ItemStack stack) {
		if (stack.isEmpty())
			return 0;
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
		if (stack.is(Tags.Items.NUGGETS) || id != null && id.getPath().endsWith("_ampoule"))
			return 1;
		if (stack.is(WIRES))
			return 2;
		if (stack.is(Tags.Items.STORAGE_BLOCKS))
			return 81;
		return 9;
	}

	/** mB of a fluid that make a unit of beam: one of a gas's, or ten of a melt's, a nugget's worth. */
	public static int mbPerUnit(FluidStack fluid) {
		Element element = fluid.isEmpty() ? null : Elements.index().of(fluid.getFluid());
		return element != null && element.state() == Element.State.GAS ? 1 : 10;
	}

	public static boolean isLiquidHelium(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.LIQUID_HELIUM.fluid());
	}

	/** Whether the ion source takes this fluid: any beam's element as a fluid, but liquid helium, which cools. */
	private boolean feeds(FluidStack stack) {
		if (stack.isEmpty() || isLiquidHelium(stack))
			return false;
		return AcceleratingRecipe.isBeam(level, Elements.index().of(stack.getFluid()));
	}

	/** Whether an item goes into it by hand or funnel: a target wheel, an empty trap, or a beam's element. */
	public boolean takesItem(ItemStack stack) {
		return isWheel(stack) || isEmptyTrap(stack) || isFeed(stack);
	}

	public boolean isWheel(ItemStack stack) {
		return stack.getItem() instanceof TargetWheelItem;
	}

	public static boolean isEmptyTrap(ItemStack stack) {
		return stack.is(ModAccelerator.ATOM_TRAP.get().asItem());
	}

	public boolean isFeed(ItemStack stack) {
		return AcceleratingRecipe.isBeam(level, itemElement(stack));
	}

	// ------------------------------------------------------------------------------------------------ working

	@Override
	public void electricalTick() {
		if (level == null || load == null)
			return;
		if (level.isClientSide)
			return;
		Status was = status;
		boilHelium();
		Element fed = fedElement();
		Element beam = beamLeft > 0 && burning != null ? burning : fed;
		Optional<AcceleratingRecipe> found = AcceleratingRecipe.of(level, beam, wheel);
		// what is burning pairs with nothing here, but what it is fed does: the rest of the old beam goes to waste
		if (found.isEmpty() && beamLeft > 0 && fed != null && !fed.equals(burning)) {
			Optional<AcceleratingRecipe> fedPair = AcceleratingRecipe.of(level, fed, wheel);
			if (fedPair.isPresent()) {
				beamLeft = 0;
				burning = null;
				beam = fed;
				found = fedPair;
			}
		}
		recipe = found.orElse(null);
		// a different pair starts its atom afresh; none at all keeps how far it had got, for the wheel put back
		if (recipe != null && progressFor != null && !progressFor.equals(recipe.getId())) {
			progress = 0;
			progressFor = null;
		}
		Status blocked = wheel.isEmpty() || !AcceleratingRecipe.isTarget(level, wheel) ? Status.NO_TARGET
			: beam == null ? Status.NO_FEED
			: recipe == null ? Status.NO_PAIR
			: traps.isEmpty() ? Status.NO_TRAP
			: recipe.superconducting() && !superconducting() ? Status.COILS_TOO_WEAK
			: superconducting() && !cold() ? Status.COILS_WARM
			: !fits(recipe.result()) ? Status.PORT_FULL
			: null;
		boolean wanted = blocked == null;
		need = wanted ? needFor(recipe) : 0;
		if (wanted) {
			// a power supply's way: whatever the voltage, take what it needs, up to its most current
			double v = Math.max(volts, 0);
			double target = v < 1 ? MOST_OHMS : Math.max(v * v / need, v / MOST_AMPS);
			ohms = Math.max(LEAST_OHMS, Math.min(MOST_OHMS, ohms + (target - ohms) * 0.5));
			load.setResistance(ohms);
		}
		if (load.getState() != wanted)
			load.setState(wanted);
		applyPower(load);
		double power = wanted ? load.power() : 0;
		watts = Double.isFinite(power) && power > 0 ? (float) power : 0;
		OwnedFloatingNode a = electricBehaviour.getTerminal(0), b = electricBehaviour.getTerminal(1);
		volts = a == null || b == null ? 0 : (float) Math.abs(a.getVoltage() - b.getVoltage());
		status = blocked != null ? blocked
			: watts < 1 ? Status.NO_POWER
			: watts < need * ENOUGH ? Status.TOO_WEAK
			: Status.WORKING;
		if (status == Status.WORKING && !burn(beam))
			status = Status.NO_FEED;
		if (status == Status.WORKING)
			run();
		pushOut();
		showLit();
		if (status != was || contentsChanged || (status == Status.WORKING || volts != 0) && --syncIn <= 0) {
			syncIn = SYNC_EVERY;
			contentsChanged = false;
			sendData();
		}
	}

	/** Takes a unit of feed when the beam has run out of the last; false if there is none. */
	private boolean burn(Element beam) {
		if (beamLeft > 0 && beam.equals(burning))
			return true;
		if (beam.equals(itemElement(feed))) {
			beamLeft = units(feed) * BEAM_PER_UNIT;
			feed.shrink(1);
			if (feed.isEmpty())
				feed = ItemStack.EMPTY;
		} else if (!feedTank.isEmpty() && beam.equals(Elements.index().of(feedTank.getFluid().getFluid()))) {
			int mb = mbPerUnit(feedTank.getFluid());
			if (feedTank.getFluidAmount() < mb)
				return false;
			feedTank.drain(mb, IFluidHandler.FluidAction.EXECUTE);
			beamLeft = BEAM_PER_UNIT;
		} else
			return false;
		burning = beam;
		changed();
		return true;
	}

	/** A tick of beam on the wheel. */
	private void run() {
		beamLeft--;
		progressFor = recipe.getId();
		progress++;
		if (++wear >= WEAR_EVERY) {
			wear = 0;
			wearWheel();
		}
		if (progress >= recipe.ticks()) {
			progress = 0;
			progressFor = null;
			caught(recipe.result());
		}
		setChanged();
	}

	/** The wheel wears a point; worn through, it is bare again. */
	private void wearWheel() {
		if (wheel.isEmpty() || !wheel.isDamageableItem())
			return;
		wheel.setDamageValue(wheel.getDamageValue() + 1);
		if (wheel.getDamageValue() >= wheel.getMaxDamage()) {
			wheel = new ItemStack(ModAccelerator.TARGET_WHEEL.get());
			level.playSound(null, world(40, 24, 4).x, world(40, 24, 4).y, world(40, 24, 4).z, SoundEvents.ITEM_BREAK,
				SoundSource.BLOCKS, 0.5f, 0.7f);
		}
		changed();
	}

	/** An atom is caught: an empty trap is filled, to wait in the port or go out of it. */
	private void caught(ItemStack trap) {
		traps.shrink(1);
		if (traps.isEmpty())
			traps = ItemStack.EMPTY;
		if (waiting.isEmpty())
			waiting = trap;
		else
			waiting.grow(trap.getCount());
		Vec3 at = world(40, 20, 1);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 0.6f);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.4f, 1.8f);
		changed();
	}

	/** Whether the port has room for another filled trap of this kind. */
	private boolean fits(ItemStack trap) {
		return waiting.isEmpty() || ItemStack.isSameItemSameTags(waiting, trap) && waiting.getCount() < WAITING;
	}

	/** Filled traps go out into whatever stands in front of the target chamber and takes them. */
	private void pushOut() {
		if (waiting.isEmpty() || level.getGameTime() % 10 != 0)
			return;
		BlockEntity be = level.getBlockEntity(port());
		if (be == null)
			return;
		IItemHandler into = be.getCapability(ForgeCapabilities.ITEM_HANDLER, facing().getOpposite()).resolve()
			.orElse(null);
		if (into == null)
			return;
		ItemStack rest = ItemHandlerHelper.insertItemStacked(into, waiting.copy(), false);
		if (rest.getCount() != waiting.getCount()) {
			waiting = rest;
			changed();
		}
	}

	/** The cryostat boils a millibucket now and then, and gives the helium back, venting what no pump takes. */
	private void boilHelium() {
		if (cryostat.isEmpty()) {
			boilIn = BOIL_EVERY;
			return;
		}
		if (--boilIn > 0)
			return;
		boilIn = BOIL_EVERY;
		cryostat.drain(1, IFluidHandler.FluidAction.EXECUTE);
		FluidStack boiled = Chemical.HELIUM.stack(1);
		if (boilOff.fill(boiled, IFluidHandler.FluidAction.EXECUTE) < boiled.getAmount()
			&& level instanceof ServerLevel server)
			Gases.escape(server, world(40, 48, 40), List.of(boiled));
	}

	/** The target chamber, ion source and viewport glow while the beam runs. */
	private void showLit() {
		boolean lit = status == Status.WORKING;
		if (getBlockState().getValue(CyclotronBlock.LIT) == lit)
			return;
		level.setBlock(worldPosition, getBlockState().setValue(CyclotronBlock.LIT, lit), Block.UPDATE_CLIENTS);
		for (int part : new int[] { CyclotronLayout.TARGET, CyclotronLayout.SOURCE, CyclotronLayout.VIEWPORT }) {
			BlockPos at = CyclotronLayout.parts(origin(), facing()).get(part);
			BlockState there = level.getBlockState(at);
			if (there.is(ModAccelerator.CYCLOTRON_PART.get()) && CyclotronPartBlock.part(there) == part
				&& there.getValue(CyclotronPartBlock.LIT) != lit)
				level.setBlock(at, there.setValue(CyclotronPartBlock.LIT, lit), Block.UPDATE_CLIENTS);
		}
	}

	private void changed() {
		setChanged();
		contentsChanged = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level != null && level.isClientSide) {
			lastSpin = spin;
			if (status == Status.WORKING)
				spin += 9;
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.CyclotronEffects.tick(this));
		}
	}

	// ------------------------------------------------------------------------------------------------ radiation

	/** Counted at the target chamber instead ({@link #radiationAtTarget}), so nothing it holds counts twice. */
	@Override
	public double radioactivity() {
		return 0;
	}

	/** What the target chamber gives off: its wheel's own, and while the beam runs, the beam's. */
	public double radiationAtTarget() {
		return Radioactivity.of(wheel) + (status == Status.WORKING ? BEAM_DOSE : 0);
	}

	// ------------------------------------------------------------------------------------------------ hands

	/** A hand puts in a target wheel (swapping the one there), empty traps, or the beam's feed. */
	public InteractionResult putIn(Player player, InteractionHand hand, ItemStack held) {
		if (level == null)
			return InteractionResult.PASS;
		if (isWheel(held)) {
			if (!level.isClientSide) {
				ItemStack old = wheel;
				wheel = held.split(1);
				if (!old.isEmpty())
					give(player, old);
				level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 0.8f);
				changed();
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (isEmptyTrap(held)) {
			int room = TRAPS - traps.getCount();
			if (room <= 0)
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				ItemStack moved = held.split(room);
				if (traps.isEmpty())
					traps = moved;
				else
					traps.grow(moved.getCount());
				level.playSound(null, worldPosition, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.7f, 1.2f);
				changed();
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (isFeed(held)) {
			if (!feed.isEmpty() && !ItemStack.isSameItemSameTags(feed, held))
				return InteractionResult.PASS;
			int room = Math.min(held.getMaxStackSize(), 64) - feed.getCount();
			if (room <= 0)
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				ItemStack moved = held.split(room);
				if (feed.isEmpty())
					feed = moved;
				else
					feed.grow(moved.getCount());
				level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 0.8f);
				changed();
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	/** An empty hand takes out the atoms caught, then the wheel, then the empty traps, then the feed. */
	public InteractionResult takeOut(Player player) {
		if (level == null)
			return InteractionResult.PASS;
		if (waiting.isEmpty() && wheel.isEmpty() && traps.isEmpty() && feed.isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			if (!waiting.isEmpty()) {
				give(player, waiting);
				waiting = ItemStack.EMPTY;
			} else if (!wheel.isEmpty()) {
				give(player, wheel);
				wheel = ItemStack.EMPTY;
			} else if (!traps.isEmpty()) {
				give(player, traps);
				traps = ItemStack.EMPTY;
			} else {
				give(player, feed);
				feed = ItemStack.EMPTY;
			}
			level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1f);
			changed();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private static void give(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack))
			player.drop(stack, false);
	}

	// ------------------------------------------------------------------------------------------------ handlers

	public IFluidHandler fluids() {
		return fluids.orElseThrow(IllegalStateException::new);
	}

	/** What its blocks hand on: its items and its fluids. */
	public <T> LazyOptional<T> cyclotronCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return items.cast();
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return fluids.cast();
		return LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		LazyOptional<T> found = cyclotronCapability(cap, side);
		return found.isPresent() ? found : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		items.invalidate();
		fluids.invalidate();
	}

	/**
	 * Its slots: the target wheel (a coated one in, a bare one out), the ion source's feed (in only), the empty traps (in
	 * only) and the filled traps waiting in the port (out only).
	 */
	private class Slots implements IItemHandler {
		@Override
		public int getSlots() {
			return 4;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return switch (slot) {
				case 0 -> wheel;
				case 1 -> feed;
				case 2 -> traps;
				case 3 -> waiting;
				default -> ItemStack.EMPTY;
			};
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (stack.isEmpty() || !isItemValid(slot, stack))
				return stack;
			ItemStack there = getStackInSlot(slot);
			if (!there.isEmpty() && !ItemStack.isSameItemSameTags(there, stack))
				return stack;
			int room = getSlotLimit(slot) - there.getCount();
			if (room <= 0)
				return stack;
			int moved = Math.min(room, stack.getCount());
			if (!simulate) {
				ItemStack now = there.isEmpty() ? stack.copyWithCount(moved) : there.copyWithCount(there.getCount() + moved);
				switch (slot) {
					case 0 -> wheel = now;
					case 1 -> feed = now;
					case 2 -> traps = now;
					default -> {
					}
				}
				changed();
			}
			return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			ItemStack there = getStackInSlot(slot);
			boolean out = slot == 3 || slot == 0 && !there.isEmpty() && !AcceleratingRecipe.isTarget(level, there);
			if (!out || there.isEmpty() || amount <= 0)
				return ItemStack.EMPTY;
			int moved = Math.min(amount, there.getCount());
			ItemStack taken = there.copyWithCount(moved);
			if (!simulate) {
				ItemStack rest = there.getCount() == moved ? ItemStack.EMPTY : there.copyWithCount(there.getCount() - moved);
				if (slot == 3)
					waiting = rest;
				else
					wheel = rest;
				changed();
			}
			return taken;
		}

		@Override
		public int getSlotLimit(int slot) {
			return switch (slot) {
				case 0 -> 1;
				case 2 -> TRAPS;
				case 3 -> WAITING;
				default -> 64;
			};
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return switch (slot) {
				case 0 -> AcceleratingRecipe.isTarget(level, stack);
				case 1 -> isFeed(stack);
				case 2 -> isEmptyTrap(stack);
				default -> false;
			};
		}
	}

	/** Its tanks: the cryostat and the ion source's take in, and the helium boiled off comes out. */
	private class Fluids implements IFluidHandler {
		@Override
		public int getTanks() {
			return 3;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			return switch (tank) {
				case 0 -> cryostat.getFluid();
				case 1 -> feedTank.getFluid();
				default -> boilOff.getFluid();
			};
		}

		@Override
		public int getTankCapacity(int tank) {
			return switch (tank) {
				case 0 -> CRYOSTAT;
				case 1 -> FEED_TANK;
				default -> BOIL_OFF_TANK;
			};
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return switch (tank) {
				case 0 -> cryostat.isFluidValid(stack);
				case 1 -> feedTank.isFluidValid(stack);
				default -> false;
			};
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (isLiquidHelium(resource))
				return cryostat.fill(resource, action);
			return feedTank.fill(resource, action);
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return boilOff.drain(resource, action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return boilOff.drain(maxDrain, action);
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(Component.translatable(superconducting() ? "esoterra_core.goggles.cyclotron.superconducting"
			: "esoterra_core.goggles.cyclotron.copper")));
		ChatFormatting colour = status == Status.WORKING ? ChatFormatting.GREEN : ChatFormatting.GOLD;
		ItemStack making = making();
		if (!making.isEmpty() && (status == Status.WORKING || shownProgress > 0)) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.making", making.getHoverName(),
				String.format(Locale.ROOT, "%.0f%%", progress() * 100)).withStyle(ChatFormatting.GRAY)));
			if (status == Status.WORKING && shownAtomTicks > 0)
				tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.next",
					time((long) Math.ceil(shownAtomTicks * (1 - progress())))).withStyle(ChatFormatting.DARK_GRAY)));
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.status." + status.key())
			.withStyle(colour)));
		Element beam = beam();
		if (beam != null)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.beam", beam.displayName(),
				time(beamTicks())).withStyle(ChatFormatting.GRAY)));
		if (!wheel.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.wheel", wheel.getHoverName(),
				time((long) (wheel.getMaxDamage() - wheel.getDamageValue()) * WEAR_EVERY))
				.withStyle(ChatFormatting.GRAY)));
		if (superconducting())
			tooltip.add(line(Component.translatable(cold() ? "esoterra_core.goggles.cyclotron.cold"
				: "esoterra_core.goggles.cyclotron.warm", cryostat.getFluidAmount(), COLD_FROM)
				.withStyle(cold() ? ChatFormatting.AQUA : ChatFormatting.GOLD)));
		if (need > 0 || watts > 0)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.power", kw(watts), kw(need),
				String.format(Locale.ROOT, "%.0f", volts)).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.traps", traps.getCount(),
			waiting.getCount()).withStyle(ChatFormatting.DARK_GRAY)));
		return true;
	}

	private static String kw(double w) {
		return String.format(Locale.ROOT, "%.1f kW", w / 1000);
	}

	/** Ticks as a person says them: "1 h 20 min", "12 min", "40 s". */
	public static String time(long ticks) {
		long seconds = Math.max(0, ticks / 20);
		if (seconds < 60)
			return seconds + " s";
		long minutes = seconds / 60;
		if (minutes < 60)
			return minutes + " min";
		return minutes / 60 + " h " + minutes % 60 + " min";
	}

	private static MutableComponent line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Wheel", wheel.save(new CompoundTag()));
		tag.put("Feed", feed.save(new CompoundTag()));
		tag.put("Traps", traps.save(new CompoundTag()));
		tag.put("Waiting", waiting.save(new CompoundTag()));
		tag.put("FeedTank", feedTank.writeToNBT(new CompoundTag()));
		tag.put("Cryostat", cryostat.writeToNBT(new CompoundTag()));
		tag.put("BoilOff", boilOff.writeToNBT(new CompoundTag()));
		tag.putInt("Burning", burning == null ? 0 : burning.number());
		tag.putInt("BeamLeft", beamLeft);
		tag.putInt("Progress", progress);
		if (progressFor != null)
			tag.putString("ProgressFor", progressFor.toString());
		tag.putInt("Wear", wear);
		tag.putInt("BoilIn", boilIn);
		tag.putDouble("Ohms", ohms);
		tag.putString("Status", status.name());
		if (clientPacket) {
			tag.putFloat("Watts", watts);
			tag.putFloat("Need", need);
			tag.putFloat("Volts", volts);
			tag.putFloat("ShownProgress", progress());
			ItemStack making = making();
			tag.put("Making", making.save(new CompoundTag()));
			Element beam = beam();
			tag.putInt("Beam", beam == null ? 0 : beam.number());
			tag.putInt("AtomTicks", recipe == null ? 0 : recipe.ticks());
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		wheel = ItemStack.of(tag.getCompound("Wheel"));
		feed = ItemStack.of(tag.getCompound("Feed"));
		traps = ItemStack.of(tag.getCompound("Traps"));
		waiting = ItemStack.of(tag.getCompound("Waiting"));
		feedTank.readFromNBT(tag.getCompound("FeedTank"));
		cryostat.readFromNBT(tag.getCompound("Cryostat"));
		boilOff.readFromNBT(tag.getCompound("BoilOff"));
		int number = tag.getInt("Burning");
		burning = number <= 0 ? null : PeriodicTable.get(number);
		beamLeft = tag.getInt("BeamLeft");
		progress = tag.getInt("Progress");
		progressFor = tag.contains("ProgressFor") ? ResourceLocation.tryParse(tag.getString("ProgressFor")) : null;
		wear = tag.getInt("Wear");
		boilIn = tag.contains("BoilIn") ? tag.getInt("BoilIn") : BOIL_EVERY;
		ohms = tag.contains("Ohms") ? tag.getDouble("Ohms") : START_OHMS;
		try {
			status = Status.valueOf(tag.getString("Status"));
		} catch (IllegalArgumentException e) {
			status = Status.NO_TARGET;
		}
		// what a client is told, or a Ponder scene setting what it shows (its beam marks one)
		if (clientPacket || tag.contains("Beam")) {
			watts = tag.getFloat("Watts");
			need = tag.getFloat("Need");
			volts = tag.getFloat("Volts");
			shownProgress = tag.getFloat("ShownProgress");
			shownResult = ItemStack.of(tag.getCompound("Making"));
			shownBeam = tag.getInt("Beam");
			shownAtomTicks = tag.getInt("AtomTicks");
		}
	}

	/** What it holds goes when it does: the wheel, the feed, the traps empty and filled. */
	@Override
	public void destroy() {
		super.destroy();
		if (level == null || level.isClientSide)
			return;
		for (ItemStack stack : new ItemStack[] { wheel, feed, traps, waiting })
			if (!stack.isEmpty())
				Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
					worldPosition.getZ() + 0.5, stack.copy());
		wheel = feed = traps = waiting = ItemStack.EMPTY;
	}
}
