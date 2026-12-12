package com.mcremix.superconductor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.GlobalElectricNetworks;
import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.sim.ElectricWire;
import org.patryk3211.powergrid.electricity.sim.node.IElectricNode;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;

import com.mcremix.fluids.Chemical;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A Cable Termination's state ({@link CableTerminationBlock}): the liquid nitrogen piped into it, and whether its cable
 * is cold.
 * <p>
 * Once a second each termination traces its cable ({@link CableNetwork}); the one that leads it boils the cable's
 * nitrogen off out of all its terminations' tanks, and while that holds out the cable is cold. Cold for
 * {@link #COOL_DOWN} seconds after a quench (the cable has to be brought down to 77 K again), the leader links each of
 * its terminals to the same terminal of every other termination on the cable, so they are all the same two points of
 * the circuit with no limit to the current. With too little nitrogen the cable quenches at once (card 83's pick) and the
 * leader takes its links away: each termination is two terminals of its own again, joined to nothing.
 * <p>
 * A link is one of Power Grid's plain wires of {@link #LINK_OHMS}, made, kept and taken away by the leader alone, and
 * never saved: the leader makes its links again after a restart, and takes them away when it or a termination it links
 * is broken or unloaded, before Power Grid takes that termination's terminals out of the circuit.
 */
public class CableTerminationBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation {
	/** Liquid nitrogen it holds. */
	public static final int CAPACITY = 1000;
	/** Seconds the nitrogen must hold out after a quench before the cable is cold again. */
	public static final int COOL_DOWN = 5;
	/** Ticks between its traces of its cable. */
	public static final int TRACE_TICKS = 20;
	/**
	 * A link's resistance. A superconductor has none, but Power Grid's wires must have some: this is a fifteenth of a
	 * single copper wire's, a hundredth of a volt lost at a hundred amps.
	 */
	public static final float LINK_OHMS = 1e-4f;
	/** Ticks without word from its leader after which it counts its cable warm. */
	private static final int LEADER_LOST = 70;

	private final FluidTank coolant = new FluidTank(CAPACITY,
		stack -> stack.getFluid().isSame(Chemical.LIQUID_NITROGEN.fluid())) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};
	private LazyOptional<IFluidHandler> port = LazyOptional.of(Port::new);

	/** The leader that links it while its cable is cold, or null. */
	@Nullable
	private BlockPos main;
	/** Whether its cable is cold, as its leader last said. */
	private boolean cold;
	/** As its leader: seconds the nitrogen has held out since the last quench, and the part mB not boiled off yet. */
	private int coldFor;
	private float boilDebt;
	/** Its cable as last traced, for the goggles: blocks of cable, terminations on it and its boil-off a second. */
	private int cables, ends;
	private float boilOff;
	private long lastLed;
	private int traceIn;
	/** As its cable's leader, while the cable is cold: its links to the other terminations' terminals. */
	private final List<Link> links = new ArrayList<>();

	/** A link from a leader's terminal to the same terminal of the termination at {@code other}. */
	private record Link(BlockPos other, int terminal, ElectricWire wire) {
	}

	public CableTerminationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
	}

	public FluidTank coolant() {
		return coolant;
	}

	public boolean cold() {
		return cold;
	}

	/** The leader that links it while its cable is cold, or null. */
	@Nullable
	public BlockPos main() {
		return main;
	}

	/** As its cable's leader, the terminations it links. */
	public Set<BlockPos> linked() {
		Set<BlockPos> linked = new HashSet<>();
		for (Link link : links)
			linked.add(link.other);
		return linked;
	}

	@Override
	public void initialize() {
		super.initialize();
		traceIn = 1 + Math.floorMod(worldPosition.asLong(), TRACE_TICKS);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (--traceIn > 0)
			return;
		traceIn = TRACE_TICKS;
		CableNetwork cable = CableNetwork.trace(level, worldPosition);
		if (worldPosition.equals(cable.leader())) {
			lead(cable);
			return;
		}
		// only its cable's leader links: links it made as leader of a cable it no longer leads go
		link(List.of());
		boolean lost = level.getGameTime() - lastLed > LEADER_LOST;
		if ((main != null && !main.equals(cable.leader())) || ((main != null || cold) && lost))
			join(null, false, cable);
	}

	/** As its cable's leader: boils its nitrogen off, and joins or parts its terminations by whether it holds out. */
	private void lead(CableNetwork cable) {
		List<CableTerminationBlockEntity> all = new ArrayList<>();
		for (BlockPos pos : cable.terminations)
			if (level.getBlockEntity(pos) instanceof CableTerminationBlockEntity end)
				all.add(end);
		boilDebt += cable.boilOff();
		int need = (int) boilDebt;
		boilDebt -= need;
		int have = 0;
		for (CableTerminationBlockEntity end : all)
			have += end.coolant.getFluidAmount();
		boolean held = have > 0 && have >= need;
		// the fullest first, so the tanks draw down together
		all.sort(Comparator.comparingInt((CableTerminationBlockEntity end) -> end.coolant.getFluidAmount()).reversed());
		int left = Math.min(need, have);
		for (CableTerminationBlockEntity end : all) {
			if (left <= 0)
				break;
			left -= end.coolant.drain(left, IFluidHandler.FluidAction.EXECUTE).getAmount();
		}
		coldFor = held ? Math.min(coldFor + 1, COOL_DOWN) : 0;
		boolean nowCold = coldFor >= COOL_DOWN;
		List<BlockPos> others = new ArrayList<>();
		for (CableTerminationBlockEntity end : all) {
			end.join(nowCold && end != this ? worldPosition : null, nowCold, cable);
			if (nowCold && end != this)
				others.add(end.worldPosition);
		}
		link(others);
		setChanged();
	}

	/**
	 * Links it to every termination at {@code others}, and to nothing else: none takes all its links away. Links that
	 * still hold are kept; one to a termination no longer on the cable goes, and so does one whose ends Power Grid has
	 * since given new nodes (a termination reloaded), to be made again.
	 */
	private void link(List<BlockPos> others) {
		Set<BlockPos> want = new HashSet<>(others);
		links.removeIf(link -> {
			if (want.contains(link.other) && holds(link))
				return false;
			link.wire.remove();
			return true;
		});
		for (BlockPos other : want)
			for (int terminal = 0; terminal < 2; terminal++)
				if (!linked(other, terminal)) {
					// null while either end has no node yet, such as a termination just loaded: tried again next second
					ElectricWire wire = GlobalElectricNetworks.makeSimpleConnection(level,
						new BlockWireEndpoint(worldPosition, terminal), new BlockWireEndpoint(other, terminal), LINK_OHMS);
					if (wire != null)
						links.add(new Link(other, terminal, wire));
				}
	}

	private boolean linked(BlockPos other, int terminal) {
		for (Link link : links)
			if (link.other.equals(other) && link.terminal == terminal)
				return true;
		return false;
	}

	/** Whether a link is still in the circuit between the two terminals it was made for. */
	private boolean holds(Link link) {
		if (link.wire.getNetwork() == null)
			return false;
		IElectricNode mine = new BlockWireEndpoint(worldPosition, link.terminal).getNode(level);
		IElectricNode theirs = new BlockWireEndpoint(link.other, link.terminal).getNode(level);
		IElectricNode a = link.wire.getNode1(), b = link.wire.getNode2();
		return mine != null && theirs != null && (a == mine && b == theirs || a == theirs && b == mine);
	}

	/** Takes word from its cable's leader: whether the cable is cold, and the leader that links it, if any. */
	public void join(@Nullable BlockPos leader, boolean cold, CableNetwork cable) {
		lastLed = level.getGameTime();
		boolean changed = this.cold != cold || !Objects.equals(main, leader) || cables != cable.cables
			|| ends != cable.terminations.size();
		this.cold = cold;
		main = leader;
		cables = cable.cables;
		ends = cable.terminations.size();
		boilOff = cable.boilOff();
		BlockState state = getBlockState();
		if (state.hasProperty(CableTerminationBlock.COLD) && state.getValue(CableTerminationBlock.COLD) != cold)
			level.setBlock(worldPosition, state.setValue(CableTerminationBlock.COLD, cold), 3);
		if (changed) {
			setChanged();
			sendData();
		}
	}

	/** Broken, it takes its links away and has its leader do the same, before Power Grid takes its terminals away. */
	@Override
	public void destroy() {
		unlinkAll();
		super.destroy();
	}

	/** Unloaded (or broken), likewise: links are never saved, and its leader makes those to the rest again. */
	@Override
	public void invalidate() {
		unlinkAll();
		super.invalidate();
	}

	private void unlinkAll() {
		if (level == null || level.isClientSide)
			return;
		link(List.of());
		if (main != null && !main.equals(worldPosition) && level.isLoaded(main)
			&& level.getBlockEntity(main) instanceof CableTerminationBlockEntity leader)
			leader.link(List.of());
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Coolant", coolant.writeToNBT(new CompoundTag()));
		tag.putBoolean("Cold", cold);
		tag.putInt("ColdFor", coldFor);
		tag.putFloat("BoilDebt", boilDebt);
		if (clientPacket) {
			tag.putInt("Cables", cables);
			tag.putInt("Ends", ends);
			tag.putFloat("BoilOff", boilOff);
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		coolant.readFromNBT(tag.getCompound("Coolant"));
		cold = tag.getBoolean("Cold");
		coldFor = tag.getInt("ColdFor");
		boilDebt = tag.getFloat("BoilDebt");
		if (clientPacket) {
			cables = tag.getInt("Cables");
			ends = tag.getInt("Ends");
			boilOff = tag.getFloat("BoilOff");
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		int others = Math.max(0, ends - 1);
		if (cold)
			tooltip.add(line(Component.translatable(others == 0 ? "esoterra_core.goggles.cable_termination.cold_alone"
				: "esoterra_core.goggles.cable_termination.cold", others, cables).withStyle(ChatFormatting.AQUA)));
		else
			tooltip.add(line(Component.translatable(coolant.isEmpty()
				? "esoterra_core.goggles.cable_termination.quenched"
				: "esoterra_core.goggles.cable_termination.cooling").withStyle(ChatFormatting.GOLD)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cable_termination.nitrogen",
			coolant.getFluidAmount(), CAPACITY, String.format("%.1f", boilOff)).withStyle(ChatFormatting.GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.UP) {
			if (!port.isPresent())
				port = LazyOptional.of(Port::new);
			return port.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		port.invalidate();
	}

	/** Pipes fill it with liquid nitrogen; nothing draws it back out. */
	private class Port implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return coolant.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return coolant.isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return coolant.fill(resource, action);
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
}
