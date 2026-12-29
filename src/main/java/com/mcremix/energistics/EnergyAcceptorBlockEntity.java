package com.mcremix.energistics;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.collections.ModdedConfigs;
import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import com.mcremix.accelerator.PowerDraw;
import com.mcremix.registry.ModEnergistics;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnits;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.energy.IAEPowerStorage;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.events.GridPowerStorageStateChanged;
import appeng.api.util.AECableType;
import appeng.me.energy.StoredEnergyAmount;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An Energy Acceptor at work (0.166.0). On its top it is a load on Power Grid's circuit; on its other sides, a part of the
 * network it feeds. It draws what the network uses and a little over until the network is topped up, whatever the voltage
 * ({@link PowerDraw}), up to {@link #MOST_WATTS} and {@link #MOST_AMPS}: a full, idle network costs next to nothing, and on
 * a low voltage it can only draw so much.
 *
 * <p>A watt is worth as much here as through a Device Connector and that mod's own acceptor, by both mods' settings: 10
 * Forge Energy, so 5 AE. What it draws and finds no room for waits in it for the next tick, so nothing is lost when two of
 * them feed one network.
 *
 * <p>Behind its rectifier are two capacitors, {@link #STORE}, as a real one has to smooth what comes out of it. The network
 * draws on them as it did on an Energy Cell, and needs to: putting a thing into storage takes 1 AE at once, and a network has
 * 25 to each block or part of its own, so a small one went dark whenever a chest was emptied into it. They are no Energy
 * Cell for all that, as Taran had those taken out: what holds the night's power is on Power Grid's side, a battery.
 */
public class EnergyAcceptorBlockEntity extends ElectricBlockEntity
	implements IHaveGoggleInformation, IInWorldGridNodeHost, IAEPowerStorage {
	public static final double MOST_WATTS = 1000, MOST_AMPS = 25;
	/** AE its capacitors hold: half of what a controller does, and a double chest of full stacks goes in on 3,456. */
	public static final double STORE = 4000;
	/** Ticks it takes to fill what room its network has, on top of what the network uses meanwhile. */
	private static final double FILL_TICKS = 20;
	/** Ticks between telling clients, and ticks its coil glows on after it last fed the network. */
	private static final int SYNC_EVERY = 10, GLOW_HOLDS = 30;

	private SwitchedWire load;
	private final PowerDraw draw = new PowerDraw();
	private final IManagedGridNode node = GridHelper.createManagedNode(this, Listener.INSTANCE)
		.setVisualRepresentation(ModEnergistics.ENERGY_ACCEPTOR.get()).setInWorldNode(true).setTagName("proxy")
		.setIdlePowerUsage(0).setExposedOnSides(EnumSet.complementOf(EnumSet.of(Direction.UP)))
		.addService(IAEPowerStorage.class, this);
	private final StoredEnergyAmount store = new StoredEnergyAmount(0, STORE, this::tellNetwork);

	/** AE drawn that the network had no room for yet. */
	private double held;
	/** Watts it asks for, and the AE a tick its network has had from it of late. */
	private float need, fed;
	/** What its capacitors held when its server last said, for its goggles. */
	private double shownStore;
	/** Whether it is on a network of more than itself, for its goggles. */
	private boolean joined;
	private int glow, syncIn;

	/** Tells the block to save when its place in the network changes. */
	private enum Listener implements IGridNodeListener<EnergyAcceptorBlockEntity> {
		INSTANCE;

		@Override
		public void onSaveChanges(EnergyAcceptorBlockEntity acceptor, IGridNode node) {
			acceptor.setChanged();
		}
	}

	public EnergyAcceptorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	// ------------------------------------------------------------------------------------------------ the network's side

	@Override
	public void initialize() {
		super.initialize();
		if (level != null && !level.isClientSide)
			node.create(level, worldPosition);
	}

	/** Taken down, or out of the loaded world. */
	@Override
	public void invalidate() {
		super.invalidate();
		node.destroy();
	}

	public void ownedBy(Player player) {
		node.setOwningPlayer(player);
	}

	@Override
	@Nullable
	public IGridNode getGridNode(Direction side) {
		return side == Direction.UP ? null : node.getNode();
	}

	@Override
	public AECableType getCableConnectionType(Direction side) {
		return AECableType.COVERED;
	}

	/** The network asks a store for power only while it has some, and gives it some only while it has room. */
	private void tellNetwork(GridPowerStorageStateChanged.PowerEventType change) {
		IGrid grid = node.getGrid();
		if (grid != null)
			grid.postEvent(new GridPowerStorageStateChanged(this, change));
	}

	@Override
	public double injectAEPower(double amount, Actionable mode) {
		double in = store.insert(amount, mode == Actionable.MODULATE);
		if (mode == Actionable.MODULATE && in > 0)
			setChanged();
		return amount - in;
	}

	@Override
	public double extractAEPower(double amount, Actionable mode, PowerMultiplier multiplier) {
		double out = store.extract(multiplier.multiply(amount), mode == Actionable.MODULATE);
		if (mode == Actionable.MODULATE && out > 0)
			setChanged();
		return multiplier.divide(out);
	}

	@Override
	public double getAEMaxPower() {
		return store.getMaximum();
	}

	@Override
	public double getAECurrentPower() {
		return store.getAmount();
	}

	@Override
	public boolean isAEPublicPowerStorage() {
		return true;
	}

	@Override
	public AccessRestriction getPowerFlow() {
		return AccessRestriction.READ_WRITE;
	}

	/** AE a tick that a watt gives, by Power Grid's setting of a watt's worth and that mod's of Forge Energy's. */
	public static double perWatt() {
		return PowerUnits.FE.convertTo(PowerUnits.AE, ModdedConfigs.server().electricity.forgeEnergyPerWatt.getF());
	}

	// ------------------------------------------------------------------------------------------------ the circuit's side

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		load = builder.connectSwitch((float) PowerDraw.START_OHMS, builder.terminalNode(0), builder.terminalNode(1),
			false);
	}

	@Override
	public void electricalTick() {
		if (level == null || load == null || level.isClientSide)
			return;
		IGrid grid = node.getGrid();
		IEnergyService energy = grid == null ? null : grid.getEnergyService();
		double perWatt = perWatt();
		need = perWatt <= 0 ? 0 : (float) Math.min(MOST_WATTS, Math.max(0, asked(energy) - held) / perWatt);
		draw.set(load, need, MOST_AMPS);
		applyPower(load);
		draw.measure(load, electricBehaviour.getTerminal(0), electricBehaviour.getTerminal(1));

		held += draw.watts() * perWatt;
		double given = 0;
		if (energy != null && held > 0) {
			double left = energy.injectPower(held, Actionable.MODULATE);
			given = held - left;
			held = left;
		}
		fed += ((float) given - fed) * 0.1f;
		joined = grid != null && grid.size() > 1;

		glow = given > 0 ? GLOW_HOLDS : Math.max(0, glow - 1);
		boolean lit = glow > 0;
		if (getBlockState().getValue(EnergyAcceptorBlock.LIT) != lit)
			level.setBlock(worldPosition, getBlockState().setValue(EnergyAcceptorBlock.LIT, lit), Block.UPDATE_CLIENTS);
		if (--syncIn <= 0) {
			syncIn = SYNC_EVERY;
			sendData();
		}
	}

	/**
	 * The AE a tick a network should be given: what it uses, and enough over that to fill its room in a second. By its room
	 * alone it would swing between too much and too little, as a load takes a few ticks to settle.
	 */
	private static double asked(@Nullable IEnergyService energy) {
		if (energy == null)
			return 0;
		double room = energy.getEnergyDemand(MOST_WATTS * perWatt() * FILL_TICKS);
		return Math.max(energy.getAvgPowerUsage(), energy.getIdlePowerUsage()) + room / FILL_TICKS;
	}

	public float watts() {
		return draw.watts();
	}

	public float volts() {
		return draw.volts();
	}

	/** Watts its network would have it draw. */
	public float need() {
		return need;
	}

	/** AE a tick its network has had from it, over the last second or so. */
	public float fed() {
		return fed;
	}

	/** AE it holds until its network has room for them. */
	public double held() {
		return held;
	}

	// ------------------------------------------------------------------------------------------------ goggles, saving

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.energy_acceptor")));
		if (!joined)
			say(tooltip, ChatFormatting.GOLD, "alone");
		boolean enough = watts() >= need * 0.8f;
		if (volts() < 1)
			say(tooltip, ChatFormatting.GOLD, "dead");
		else if (need <= 0 && fed < 0.05f)
			say(tooltip, ChatFormatting.GRAY, "full", one(volts()));
		else
			say(tooltip, enough ? ChatFormatting.GREEN : ChatFormatting.GOLD, enough ? "taking" : "short", one(watts()),
				one(volts()), one(need));
		if (fed >= 0.05f)
			say(tooltip, ChatFormatting.GRAY, "feeding", one(fed));
		say(tooltip, ChatFormatting.GRAY, "holding", whole(shownStore), whole(STORE));
		return true;
	}

	private static String whole(double value) {
		return String.format(Locale.ROOT, "%,d", Math.round(value));
	}

	private static void say(List<Component> tooltip, ChatFormatting colour, String line, Object... args) {
		tooltip.add(Component.literal("    ")
			.append(Component.translatable("esoterra_core.goggles.energy_acceptor." + line, args).withStyle(colour)));
	}

	private static String one(float value) {
		return String.format(Locale.ROOT, value < 10 ? "%.1f" : "%.0f", value);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		draw.write(tag);
		tag.putDouble("Held", held);
		tag.putDouble("Store", store.getAmount());
		if (!clientPacket) {
			node.saveToNBT(tag);
			return;
		}
		tag.putFloat("Need", need);
		tag.putFloat("Fed", fed);
		tag.putFloat("Watts", draw.watts());
		tag.putFloat("Volts", draw.volts());
		tag.putBoolean("Joined", joined);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		draw.read(tag);
		held = tag.getDouble("Held");
		shownStore = tag.getDouble("Store");
		if (!clientPacket) {
			store.setStored(shownStore);
			node.loadFromNBT(tag);
			return;
		}
		need = tag.getFloat("Need");
		fed = tag.getFloat("Fed");
		draw.shown(tag.getFloat("Watts"), tag.getFloat("Volts"));
		joined = tag.getBoolean("Joined");
	}
}
