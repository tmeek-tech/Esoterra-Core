package com.mcremix.accelerator;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import com.mcremix.cooling.CoolantTanks;
import com.mcremix.cooling.Coolants;
import com.mcremix.element.Element;
import com.mcremix.element.Elements;
import com.mcremix.element.PeriodicTable;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.moon.Moon;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A cyclotron at work (0.134.0, the element goal's last stage; since 0.135.0 built of separate multiblocks round its
 * magnet, Taran: "make the cyclotron composed of several multiblock components instead of being one closed box"): the
 * magnet's heart, holding what the magnet holds and doing the whole machine's sums.
 * <p>
 * Every second it looks round its magnet for the rest ({@link CyclotronLayout}): the ion injector on its top, an RF
 * cavity against each side, a turbomolecular pump turning at {@link #PUMP_SPEED} RPM on each back port (none on the
 * moon, already a vacuum), and a beamline from its front port to a target station ({@link Beamline}). The ion injector
 * burns its feed into ions; the RF cavities speed them up round the dees, and the coils bend them round; the beam goes
 * down the beamline onto the target station's wheel, and a pair of the design's table ({@link AcceleratingRecipe})
 * makes an atom every so many minutes of beam, shown coming steadily in the goggles (cards 133 and 134), caught in an
 * empty Atom Trap in the station's port. The wheel wears a little each minute of beam, and spent after about six hours
 * it is bare again (card 136).
 * <p>
 * Its power (card 148's pick: each part wired on its own): each RF cavity draws 1 kW to drive a light beam and 3 kW a
 * heavy one; copper coils draw 6 kW through the magnet's own terminals, and heat up as they do: water, cold water or
 * coolant piped through them carries the heat away, coming back warm (card 149's pick), and with nothing to carry it
 * they trip at {@link #HOT_AT} °C until they cool. Superconducting coils draw nothing, but only while liquid helium keeps
 * them cold (card 131): the cryostat boils a millibucket every {@link #BOIL_EVERY} ticks whether the beam runs or not,
 * and gives back the helium it boiled.
 */
public class CyclotronBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation, FormedHeart {
	/** Watts copper coils draw while the beam runs, through the magnet's own terminals. */
	public static final float COPPER_COILS = 6000;
	/** Watts both RF cavities draw together, for a light beam and a heavy one. */
	public static final float RF_LIGHT = 2 * RfCavityBlockEntity.LIGHT, RF_HEAVY = 2 * RfCavityBlockEntity.HEAVY;
	/** The most current the magnet draws, so a weak supply leaves it short rather than melts its wires. */
	public static final double MOST_AMPS = 50;
	/** A part runs on this share of what it needs or more. */
	public static final double ENOUGH = 0.95;
	/** Ticks of beam a unit of feed makes: a nugget's worth, or a millibucket of gas. */
	public static final int BEAM_PER_UNIT = 2400;
	/** mB of liquid helium the cryostat holds, and how much keeps the coils cold. */
	public static final int CRYOSTAT = 1000, COLD_FROM = 100;
	/** Ticks between each mB of liquid helium boiling off. */
	public static final int BOIL_EVERY = 100;
	/** mB of boiled-off helium it keeps for a pump before it vents it. */
	public static final int BOIL_OFF_TANK = 1000;
	/** Ticks of beam that wear a wheel a point. */
	public static final int WEAR_EVERY = 1200;
	/** The speed its turbomolecular pumps have to turn at, RPM. */
	public static final float PUMP_SPEED = 256;
	/**
	 * Copper coils' heat: joules to warm them a degree, watts a degree they shed to the air, and how many times better
	 * than a Water Cooler's their jacket passes heat to what it cools with (the coils are wound of hollow conductor,
	 * the water running through the copper itself). They trip at {@link #HOT_AT} °C and run again under
	 * {@link #COOLED_AT} °C.
	 */
	public static final float COIL_MASS = 20_000, COIL_SHEDS = 10, JACKET = 10, HOT_AT = 120, COOLED_AT = 80;
	static final int SYNC_EVERY = 10, SCAN_EVERY = 20;
	/** Wire of any metal, worth two nuggets of beam. */
	private static final TagKey<Item> WIRES = ItemTags.create(new ResourceLocation("forge", "wires"));

	public enum Status {
		WORKING, NO_INJECTOR, NO_RF, NO_VACUUM, NO_BEAMLINE, BEAM_STOPPED, BEAM_UNFOCUSED, BEAM_TOO_LONG, NO_TARGET,
		NO_FEED, NO_PAIR, NO_TRAP, COILS_TOO_WEAK, COILS_WARM, COILS_HOT, PORT_FULL, NO_POWER, TOO_WEAK, RF_NO_POWER,
		RF_TOO_WEAK;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	// set while the circuit is built, during construction, so it has no initial value here
	private SwitchedWire load;
	private final PowerDraw draw = new PowerDraw();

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
	/** Copper coils' water jacket: what cools them piped in, and what it gives back warm. */
	private final CoolantTanks jacket = new CoolantTanks(s -> Coolants.cooling(s) != null && !superconducting(),
		this::changed);
	/** What the jacket cools with already warmed this far towards the next whole millibucket. */
	private float warmed;
	/** Copper coils' temperature, °C, NaN until first worked out; whether they have tripped, too hot. */
	private float coilTemperature = Float.NaN;
	private boolean coilsHot;
	private float ambient = Float.NaN;

	/** What it found round it, looked for again every {@link #SCAN_EVERY} ticks. */
	@Nullable
	private BlockPos injectorPos, stationPos;
	private final BlockPos[] cavityPos = new BlockPos[2];
	private int pumpsAtSpeed;
	private boolean airless;
	private Beamline.Walk beamline = new Beamline.Walk(Beamline.Problem.NOTHING, null, null, 0, 0);
	private int scanIn;

	/** Ticks of beam put into the next atom, and the pair they were for. */
	private int progress;
	@Nullable
	private ResourceLocation progressFor;
	/** Ticks of beam since the wheel last wore a point. */
	private int wear;
	private int boilIn = BOIL_EVERY;
	@Nullable
	private AcceleratingRecipe recipe;
	private Status status = Status.NO_INJECTOR;
	private float need;
	private int syncIn;
	private boolean contentsChanged;

	/** What a client is told, for goggles, Display Links and its glow. */
	private ItemStack shownResult = ItemStack.EMPTY, shownWheel = ItemStack.EMPTY;
	private float shownProgress;
	private int shownBeam, shownAtomTicks, shownTraps, shownWaiting, shownCavities;
	private long shownBeamTicks;
	private final float[] shownRf = new float[4];

	private final LazyOptional<IFluidHandler> fluids = LazyOptional.of(Fluids::new);

	public CyclotronBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		load = builder.connectSwitch((float) PowerDraw.START_OHMS, builder.terminalNode(0), builder.terminalNode(1),
			false);
	}

	// ------------------------------------------------------------------------------------------------ what it is

	public boolean superconducting() {
		return CyclotronLayout.superconducting(getBlockState());
	}

	public Direction facing() {
		return getBlockState().getValue(CyclotronBlock.HORIZONTAL_FACING);
	}

	/** The magnet's lowest north-west corner. */
	public BlockPos origin() {
		return CyclotronLayout.MAGNET.origin(worldPosition, CyclotronLayout.HEART, facing());
	}

	/** Where something a local offset from the magnet's lowest north-west corner (as drawn facing north) is. */
	public BlockPos at(BlockPos local) {
		return CyclotronLayout.MAGNET.at(origin(), local, facing());
	}

	/** Where a point {@code (x, y, z)} pixels across the magnet, as drawn facing north, is in the world. */
	public Vec3 world(double x, double y, double z) {
		return Vec3.atLowerCornerOf(origin()).add(CyclotronLayout.MAGNET.turn(x, y, z, facing()));
	}

	public FluidStack liquidHelium() {
		return cryostat.getFluid();
	}

	public FluidStack boiledOff() {
		return boilOff.getFluid();
	}

	public CoolantTanks jacket() {
		return jacket;
	}

	public Status status() {
		return status;
	}

	public boolean running() {
		return status == Status.WORKING;
	}

	/** Watts the magnet's own coils draw, and need. */
	public float watts() {
		return draw.watts();
	}

	public float need() {
		return need;
	}

	public float volts() {
		return draw.volts();
	}

	/** Whether superconducting coils are cold enough to carry their current. */
	public boolean cold() {
		return superconducting() && cryostat.getFluidAmount() >= COLD_FROM;
	}

	/** Copper coils' temperature, °C. */
	public float coilTemperature() {
		return Float.isNaN(coilTemperature) ? 20 : coilTemperature;
	}

	/** For tests: copper coils set to a temperature. */
	public void coilTemperature(float celsius) {
		coilTemperature = celsius;
		coilsHot = celsius >= HOT_AT || coilsHot && celsius > COOLED_AT;
	}

	public boolean coilsHot() {
		return coilsHot;
	}

	public Beamline.Walk beamline() {
		return beamline;
	}

	/** How many of its two turbomolecular pumps turn fast enough. */
	public int pumpsAtSpeed() {
		return pumpsAtSpeed;
	}

	@Nullable
	public IonInjectorBlockEntity injector() {
		return level != null && injectorPos != null
			&& level.getBlockEntity(injectorPos) instanceof IonInjectorBlockEntity be ? be : null;
	}

	@Nullable
	public TargetStationBlockEntity station() {
		return level != null && stationPos != null
			&& level.getBlockEntity(stationPos) instanceof TargetStationBlockEntity be ? be : null;
	}

	@Nullable
	public RfCavityBlockEntity cavity(int side) {
		return level != null && cavityPos[side] != null
			&& level.getBlockEntity(cavityPos[side]) instanceof RfCavityBlockEntity be ? be : null;
	}

	/** The element of the beam it would run now. */
	@Nullable
	public Element beam() {
		if (level != null && level.isClientSide)
			return shownBeam <= 0 ? null : PeriodicTable.get(shownBeam);
		IonInjectorBlockEntity injector = injector();
		return injector == null ? null : injector.beam();
	}

	/** How far through the next atom it is, from 0 to 1. */
	public float progress() {
		if (level != null && level.isClientSide)
			return shownProgress;
		return recipe == null || progressFor == null || !progressFor.equals(recipe.getId()) ? 0
			: Math.min(1, progress / (float) recipe.ticks());
	}

	/** The trap the next atom fills. */
	public ItemStack making() {
		if (level != null && level.isClientSide)
			return shownResult;
		return recipe == null ? ItemStack.EMPTY : recipe.result();
	}

	/** Ticks of beam an atom of what it makes takes, 0 if it makes nothing. */
	public int atomTicks() {
		if (level != null && level.isClientSide)
			return shownAtomTicks;
		return recipe == null ? 0 : recipe.ticks();
	}

	/** Watts it needs from its RF cavities, each, to run a pair. */
	public static float rfFor(AcceleratingRecipe recipe) {
		return recipe.superconducting() ? RfCavityBlockEntity.HEAVY : RfCavityBlockEntity.LIGHT;
	}

	// ------------------------------------------------------------------------------------------------ what it takes

	/**
	 * The element an item fed to the ion source is, if it is one on its own and not a bucket, flask or other container
	 * of one, which pours in as a fluid instead.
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

	// ------------------------------------------------------------------------------------------------ looking round

	/** Finds the rest of the cyclotron round the magnet, and claims what it finds. */
	private void scan() {
		Direction facing = facing();
		// the ion injector, standing on the middle of the top
		BlockPos foot = at(CyclotronLayout.INJECTOR);
		BlockState footState = level.getBlockState(foot);
		injectorPos = footState.is(com.mcremix.registry.ModAccelerator.ION_INJECTOR_PART.get())
			&& IonInjectorLayout.BLUEPRINT.part(footState) == 0 ? foot.above() : null;
		if (injector() == null)
			injectorPos = null;
		// an RF cavity against each side, its stem in the side's port
		for (int side = 0; side < 2; side++) {
			cavityPos[side] = null;
			BlockPos stem = at(CyclotronLayout.STEMS[side]);
			BlockState there = level.getBlockState(stem);
			Direction toward = side == 0 ? facing.getClockWise() : facing.getCounterClockWise();
			if (there.is(com.mcremix.registry.ModAccelerator.RF_CAVITY_PART.get())
				&& RfCavityLayout.BLUEPRINT.part(there) == RfCavityLayout.STEM
				&& there.getValue(FormedPartBlock.FACING) == toward)
				cavityPos[side] = RfCavityLayout.CAVITY.origin(stem, RfCavityLayout.STEM, toward)
					.offset(RfCavityLayout.CAVITY.offset(RfCavityLayout.HEART, toward));
			if (cavity(side) == null)
				cavityPos[side] = null;
		}
		// a pump turning fast enough on each back port, inlet first
		airless = Moon.isAirless(level);
		pumpsAtSpeed = 0;
		for (BlockPos local : CyclotronLayout.PUMPS) {
			BlockPos at = at(local);
			BlockState there = level.getBlockState(at);
			if (there.getBlock() instanceof TurbomolecularPumpBlock
				&& there.getValue(TurbomolecularPumpBlock.HORIZONTAL_FACING) == facing
				&& level.getBlockEntity(at) instanceof TurbomolecularPumpBlockEntity pump && pump.atSpeed())
				pumpsAtSpeed++;
		}
		// the beamline, out of the front port
		beamline = Beamline.walk(level, at(CyclotronLayout.EXTRACTION), facing);
		stationPos = beamline.station();
	}

	/** Tells what it found that it drives it, and the glow its beam gives them ({@code colour}; 0, none). */
	private void claim(int colour) {
		IonInjectorBlockEntity injector = injector();
		if (injector != null)
			injector.claim(worldPosition, colour);
		TargetStationBlockEntity station = station();
		if (station != null)
			station.claim(worldPosition, colour);
	}

	public boolean vacuum() {
		return airless || pumpsAtSpeed >= CyclotronLayout.PUMPS.length;
	}

	// ------------------------------------------------------------------------------------------------ working

	@Override
	public void electricalTick() {
		if (level == null || load == null || level.isClientSide)
			return;
		Status was = status;
		if (--scanIn <= 0) {
			scanIn = SCAN_EVERY;
			scan();
		}
		boilHelium();
		IonInjectorBlockEntity injector = injector();
		TargetStationBlockEntity station = station();
		RfCavityBlockEntity west = cavity(0), east = cavity(1);
		ItemStack wheel = station == null ? ItemStack.EMPTY : station.wheel();

		Element fed = injector == null ? null : injector.fedElement();
		Element burning = injector == null ? null : injector.burning();
		Element beam = burning != null ? burning : fed;
		Optional<AcceleratingRecipe> found = AcceleratingRecipe.of(level, beam, wheel);
		// what is burning pairs with nothing here, but what it is fed does: the rest of the old beam goes to waste
		if (found.isEmpty() && burning != null && fed != null && !fed.equals(burning)) {
			Optional<AcceleratingRecipe> fedPair = AcceleratingRecipe.of(level, fed, wheel);
			if (fedPair.isPresent()) {
				injector.quench();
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
		Status blocked = injector == null ? Status.NO_INJECTOR
			: west == null || east == null ? Status.NO_RF
			: !vacuum() ? Status.NO_VACUUM
			: switch (beamline.problem()) {
				case NOTHING -> Status.NO_BEAMLINE;
				case STOPPED -> Status.BEAM_STOPPED;
				case UNFOCUSED -> Status.BEAM_UNFOCUSED;
				case TOO_LONG -> Status.BEAM_TOO_LONG;
				default -> station == null ? Status.BEAM_STOPPED
					: wheel.isEmpty() || !AcceleratingRecipe.isTarget(level, wheel) ? Status.NO_TARGET
					: beam == null ? Status.NO_FEED
					: recipe == null ? Status.NO_PAIR
					: station.traps().isEmpty() ? Status.NO_TRAP
					: recipe.superconducting() && !superconducting() ? Status.COILS_TOO_WEAK
					: superconducting() && !cold() ? Status.COILS_WARM
					: !superconducting() && coilsHot ? Status.COILS_HOT
					: !station.fits(recipe.result()) ? Status.PORT_FULL
					: null;
			};
		boolean wanted = blocked == null;
		float rf = wanted ? rfFor(recipe) : 0;
		for (RfCavityBlockEntity cavity : new RfCavityBlockEntity[] { west, east })
			if (cavity != null)
				cavity.ask(worldPosition, rf);
		need = wanted && !superconducting() ? COPPER_COILS : 0;
		draw.set(load, need, MOST_AMPS);
		applyPower(load);
		draw.measure(load, electricBehaviour.getTerminal(0), electricBehaviour.getTerminal(1));
		status = blocked != null ? blocked
			: need > 0 && draw.watts() < 1 ? Status.NO_POWER
			: need > 0 && draw.watts() < need * ENOUGH ? Status.TOO_WEAK
			: west.watts() < 1 || east.watts() < 1 ? Status.RF_NO_POWER
			: !west.enough() || !east.enough() ? Status.RF_TOO_WEAK
			: Status.WORKING;
		if (status == Status.WORKING && !injector.burn(beam))
			status = Status.NO_FEED;
		if (status == Status.WORKING)
			run(injector, station);
		heatCoils(status == Status.WORKING);
		int colour = status == Status.WORKING && beam != null ? beam.colour() | 0xFF000000 : 0;
		claim(colour);
		showLit();
		remember(injector, station, west, east, beam);
		if (status != was || contentsChanged || (status == Status.WORKING || draw.volts() != 0) && --syncIn <= 0) {
			syncIn = SYNC_EVERY;
			contentsChanged = false;
			sendData();
		}
	}

	/** A tick of beam on the wheel. */
	private void run(IonInjectorBlockEntity injector, TargetStationBlockEntity station) {
		injector.spend();
		progressFor = recipe.getId();
		progress++;
		if (++wear >= WEAR_EVERY) {
			wear = 0;
			station.wearWheel();
		}
		if (progress >= recipe.ticks()) {
			progress = 0;
			progressFor = null;
			station.caught(recipe.result());
		}
		setChanged();
	}

	/**
	 * Copper coils warm by what they draw, shed a little to the air and the rest into their jacket's water, which comes
	 * back warm; past {@link #HOT_AT} °C they trip until they cool under {@link #COOLED_AT} °C.
	 */
	private void heatCoils(boolean working) {
		if (superconducting())
			return;
		if (Float.isNaN(ambient))
			ambient = ThermalBehaviour.getAmbientTemperature(level, worldPosition);
		if (Float.isNaN(coilTemperature))
			coilTemperature = ambient;
		double joules = working ? draw.watts() / 20.0 : 0;
		float over = coilTemperature - ambient;
		joules -= COIL_SHEDS * over / 20.0;
		Coolants.Cooling with = Coolants.cooling(jacket.feed.getFluid());
		if (with != null && over > 0) {
			FluidStack spent = with.spent().stack(1);
			float room = jacket.workable(spent) - warmed;
			if (room > 0) {
				double taken = Math.min(with.conductance() * JACKET * over / 20.0, room * with.joules());
				joules -= taken;
				warmed += (float) (taken / with.joules());
				int whole = (int) warmed;
				if (whole > 0) {
					jacket.turn(whole, spent);
					warmed -= whole;
				}
			}
		}
		float was = coilTemperature;
		coilTemperature = (float) Math.max(Math.min(ambient, coilTemperature), coilTemperature + joules / COIL_MASS);
		boolean hot = coilTemperature >= HOT_AT || coilsHot && coilTemperature > COOLED_AT;
		if (hot != coilsHot || Math.round(was) != Math.round(coilTemperature)) {
			coilsHot = hot;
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

	/** The dee chamber's viewports glow while the beam runs. */
	private void showLit() {
		boolean lit = status == Status.WORKING;
		if (getBlockState().getValue(CyclotronBlock.LIT) == lit)
			return;
		level.setBlock(worldPosition, getBlockState().setValue(CyclotronBlock.LIT, lit), Block.UPDATE_CLIENTS);
		for (int part = 0; part < CyclotronLayout.PARTS; part++) {
			if (!CyclotronLayout.glows(part))
				continue;
			BlockPos at = CyclotronLayout.MAGNET.at(origin(), CyclotronLayout.MAGNET.local(part), facing());
			BlockState there = level.getBlockState(at);
			if (there.is(com.mcremix.registry.ModAccelerator.CYCLOTRON_PART.get())
				&& CyclotronLayout.part(there) == part && there.getValue(FormedPartBlock.LIT) != lit)
				level.setBlock(at, there.setValue(FormedPartBlock.LIT, lit), Block.UPDATE_CLIENTS);
		}
	}

	/** What a client is told about the rest, kept for goggles and Display Links. */
	private void remember(@Nullable IonInjectorBlockEntity injector, @Nullable TargetStationBlockEntity station,
		@Nullable RfCavityBlockEntity west, @Nullable RfCavityBlockEntity east, @Nullable Element beam) {
		int cavities = (west != null ? 1 : 0) + (east != null ? 1 : 0);
		ItemStack wheel = station == null ? ItemStack.EMPTY : station.wheel();
		int traps = station == null ? 0 : station.traps().getCount();
		int waiting = station == null ? 0 : station.waiting().getCount();
		int beamNumber = beam == null ? 0 : beam.number();
		if (cavities != shownCavities || traps != shownTraps || waiting != shownWaiting || beamNumber != shownBeam
			|| !ItemStack.matches(wheel, shownWheel))
			contentsChanged = true;
		shownCavities = cavities;
		shownWheel = wheel.copy();
		shownTraps = traps;
		shownWaiting = waiting;
		shownBeam = beamNumber;
		shownBeamTicks = injector == null ? 0 : injector.beamTicks();
		RfCavityBlockEntity[] both = { west, east };
		for (int i = 0; i < 2; i++) {
			shownRf[2 * i] = both[i] == null ? 0 : both[i].watts();
			shownRf[2 * i + 1] = both[i] == null ? 0 : both[i].demand();
		}
	}

	private void changed() {
		setChanged();
		contentsChanged = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level != null && level.isClientSide)
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.CyclotronEffects.tick(this));
	}

	// ------------------------------------------------------------------------------------------------ hands

	/** A bucket or other container pours liquid helium into a superconducting magnet, or water into a copper one. */
	@Override
	public InteractionResult use(Player player, InteractionHand hand) {
		if (level == null)
			return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty() || !FluidUtil.getFluidHandler(held).isPresent())
			return InteractionResult.PASS;
		if (!level.isClientSide)
			FluidUtil.interactWithFluidHandler(player, hand, fluids());
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	// ------------------------------------------------------------------------------------------------ handlers

	public IFluidHandler fluids() {
		return fluids.orElseThrow(IllegalStateException::new);
	}

	@Override
	public <T> LazyOptional<T> formedCapability(Capability<T> cap, @Nullable Direction side) {
		return cap == ForgeCapabilities.FLUID_HANDLER ? fluids.cast() : LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		LazyOptional<T> found = formedCapability(cap, side);
		return found.isPresent() ? found : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		fluids.invalidate();
	}

	/**
	 * Its tanks: a superconducting magnet's cryostat takes liquid helium in and gives the helium boiled off out; a
	 * copper one's jacket takes water, cold water or coolant in and gives it back warm.
	 */
	private class Fluids implements IFluidHandler {
		@Override
		public int getTanks() {
			return 2;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			if (superconducting())
				return tank == 0 ? cryostat.getFluid() : boilOff.getFluid();
			return jacket.getFluidInTank(tank);
		}

		@Override
		public int getTankCapacity(int tank) {
			if (superconducting())
				return tank == 0 ? CRYOSTAT : BOIL_OFF_TANK;
			return jacket.getTankCapacity(tank);
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			if (superconducting())
				return tank == 0 && cryostat.isFluidValid(stack);
			return jacket.isFluidValid(tank, stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return superconducting() ? cryostat.fill(resource, action) : jacket.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return superconducting() ? boilOff.drain(resource, action) : jacket.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return superconducting() ? boilOff.drain(maxDrain, action) : jacket.drain(maxDrain, action);
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	/** The line every part of it shows: how the whole cyclotron stands. */
	public void addStatusLine(List<Component> tooltip) {
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.status." + status.key())
			.withStyle(status == Status.WORKING ? ChatFormatting.GREEN : ChatFormatting.GOLD)));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(Component.translatable(superconducting() ? "esoterra_core.goggles.cyclotron.superconducting"
			: "esoterra_core.goggles.cyclotron.copper")));
		ItemStack making = making();
		if (!making.isEmpty() && (status == Status.WORKING || shownProgress > 0)) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.making", making.getHoverName(),
				String.format(Locale.ROOT, "%.0f%%", progress() * 100)).withStyle(ChatFormatting.GRAY)));
			if (status == Status.WORKING && atomTicks() > 0)
				tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.next",
					time((long) Math.ceil(atomTicks() * (1 - progress())))).withStyle(ChatFormatting.DARK_GRAY)));
		}
		addStatusLine(tooltip);
		// the parts, a line each
		float rfDemand = shownRf[1] + shownRf[3];
		tooltip.add(line((rfDemand > 0 ? Component.translatable("esoterra_core.goggles.cyclotron.cavities",
			shownCavities, kw(shownRf[0] + shownRf[2]), kw(rfDemand))
			: Component.translatable("esoterra_core.goggles.cyclotron.cavities_idle", shownCavities))
			.withStyle(shownCavities < 2 ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
		Element beam = beam();
		if (beam != null)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.beam", beam.displayName(),
				time(shownBeamTicks)).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line((airless ? Component.translatable("esoterra_core.goggles.cyclotron.vacuum_airless")
			: Component.translatable("esoterra_core.goggles.cyclotron.vacuum", pumpsAtSpeed,
				CyclotronLayout.PUMPS.length, (int) PUMP_SPEED))
			.withStyle(vacuum() ? ChatFormatting.GRAY : ChatFormatting.GOLD)));
		tooltip.add(line((beamline.reaches()
			? Component.translatable("esoterra_core.goggles.cyclotron.beamline", count("block", beamline.length()),
				count("quadrupole", beamline.quadrupoles()))
			: Component.translatable("esoterra_core.goggles.cyclotron.beamline_broken",
				count("block", beamline.length())))
			.withStyle(beamline.reaches() ? ChatFormatting.GRAY : ChatFormatting.GOLD)));
		if (!shownWheel.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.wheel", shownWheel.getHoverName(),
				time((long) (shownWheel.getMaxDamage() - shownWheel.getDamageValue()) * WEAR_EVERY))
				.withStyle(ChatFormatting.GRAY)));
		if (superconducting())
			tooltip.add(line(Component.translatable(cold() ? "esoterra_core.goggles.cyclotron.cold"
				: "esoterra_core.goggles.cyclotron.warm", cryostat.getFluidAmount(), COLD_FROM)
				.withStyle(cold() ? ChatFormatting.AQUA : ChatFormatting.GOLD)));
		else {
			tooltip.add(line(Component.translatable(coilsHot ? "esoterra_core.goggles.cyclotron.coils_hot"
				: "esoterra_core.goggles.cyclotron.coils_temperature", Math.round(coilTemperature()),
				(int) (coilsHot ? COOLED_AT : HOT_AT))
				.withStyle(coilsHot ? ChatFormatting.RED : ChatFormatting.GRAY)));
			if (jacket.feed.isEmpty() && jacket.output.isEmpty())
				tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.jacket_dry")
					.withStyle(ChatFormatting.DARK_GRAY)));
			else
				jacket.addGoggleLines(tooltip);
			if (need > 0 || draw.watts() > 0)
				tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.power", kw(draw.watts()),
					kw(need), String.format(Locale.ROOT, "%.0f", draw.volts())).withStyle(ChatFormatting.GRAY)));
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cyclotron.traps", shownTraps, shownWaiting)
			.withStyle(ChatFormatting.DARK_GRAY)));
		return true;
	}

	/** For Display Links: what it makes and how far it is, or else how it stands. */
	public List<MutableComponent> displayLines() {
		ItemStack making = making();
		MutableComponent state = Component.translatable("esoterra_core.goggles.cyclotron.status." + status.key());
		if (making.isEmpty())
			return List.of(state);
		MutableComponent what = Component.translatable("esoterra_core.goggles.cyclotron.making",
			making.getHoverName(), String.format(Locale.ROOT, "%.0f%%", progress() * 100));
		if (status != Status.WORKING || atomTicks() <= 0)
			return List.of(what, state);
		return List.of(what, Component.translatable("esoterra_core.goggles.cyclotron.next",
			time((long) Math.ceil(atomTicks() * (1 - progress())))));
	}

	static String kw(double w) {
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

	/** A count of things, one or many: "1 block", "2 blocks". */
	private static MutableComponent count(String thing, int n) {
		return Component.translatable("esoterra_core.goggles.cyclotron." + thing + (n == 1 ? "" : "s"), n);
	}

	static MutableComponent line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Cryostat", cryostat.writeToNBT(new CompoundTag()));
		tag.put("BoilOff", boilOff.writeToNBT(new CompoundTag()));
		CompoundTag jacketTag = new CompoundTag();
		jacket.write(jacketTag);
		tag.put("Jacket", jacketTag);
		tag.putFloat("Warmed", warmed);
		if (!Float.isNaN(coilTemperature))
			tag.putFloat("CoilTemperature", coilTemperature);
		tag.putBoolean("CoilsHot", coilsHot);
		tag.putInt("Progress", progress);
		if (progressFor != null)
			tag.putString("ProgressFor", progressFor.toString());
		tag.putInt("Wear", wear);
		tag.putInt("BoilIn", boilIn);
		draw.write(tag);
		tag.putString("Status", status.name());
		if (clientPacket) {
			tag.putFloat("Watts", draw.watts());
			tag.putFloat("Need", need);
			tag.putFloat("Volts", draw.volts());
			tag.putFloat("ShownProgress", progress());
			tag.put("Making", making().save(new CompoundTag()));
			tag.putInt("Beam", shownBeam);
			tag.putInt("AtomTicks", atomTicks());
			tag.putLong("BeamTicks", shownBeamTicks);
			tag.put("Wheel", shownWheel.save(new CompoundTag()));
			tag.putInt("Traps", shownTraps);
			tag.putInt("Waiting", shownWaiting);
			tag.putInt("Cavities", shownCavities);
			for (int i = 0; i < 4; i++)
				tag.putFloat("Rf" + i, shownRf[i]);
			tag.putInt("Pumps", pumpsAtSpeed);
			tag.putBoolean("Airless", airless);
			tag.putString("Line", beamline.problem().name());
			tag.putInt("LineLength", beamline.length());
			tag.putInt("Quadrupoles", beamline.quadrupoles());
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		cryostat.readFromNBT(tag.getCompound("Cryostat"));
		boilOff.readFromNBT(tag.getCompound("BoilOff"));
		jacket.read(tag.getCompound("Jacket"));
		warmed = tag.getFloat("Warmed");
		coilTemperature = tag.contains("CoilTemperature") ? tag.getFloat("CoilTemperature") : Float.NaN;
		coilsHot = tag.getBoolean("CoilsHot");
		progress = tag.getInt("Progress");
		progressFor = tag.contains("ProgressFor") ? ResourceLocation.tryParse(tag.getString("ProgressFor")) : null;
		wear = tag.getInt("Wear");
		boilIn = tag.contains("BoilIn") ? tag.getInt("BoilIn") : BOIL_EVERY;
		draw.read(tag);
		try {
			status = Status.valueOf(tag.getString("Status"));
		} catch (IllegalArgumentException e) {
			status = Status.NO_INJECTOR;
		}
		// what a client is told, or a Ponder scene setting what it shows (its beam marks one)
		if (clientPacket || tag.contains("Beam")) {
			draw.shown(tag.getFloat("Watts"), tag.getFloat("Volts"));
			need = tag.getFloat("Need");
			shownProgress = tag.getFloat("ShownProgress");
			shownResult = ItemStack.of(tag.getCompound("Making"));
			shownBeam = tag.getInt("Beam");
			shownAtomTicks = tag.getInt("AtomTicks");
			shownBeamTicks = tag.getLong("BeamTicks");
			shownWheel = ItemStack.of(tag.getCompound("Wheel"));
			shownTraps = tag.getInt("Traps");
			shownWaiting = tag.getInt("Waiting");
			shownCavities = tag.getInt("Cavities");
			for (int i = 0; i < 4; i++)
				shownRf[i] = tag.getFloat("Rf" + i);
			pumpsAtSpeed = tag.getInt("Pumps");
			airless = tag.getBoolean("Airless");
			Beamline.Problem problem;
			try {
				problem = Beamline.Problem.valueOf(tag.getString("Line"));
			} catch (IllegalArgumentException e) {
				problem = Beamline.Problem.NOTHING;
			}
			beamline = new Beamline.Walk(problem, null, null, tag.getInt("LineLength"), tag.getInt("Quadrupoles"));
		}
	}
}
