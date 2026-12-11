package com.mcremix.flow;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.battery.BatteryBlockEntity;

import com.mcremix.fluids.Chemical;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * A Flow Cell's workings (0.125.0, cards 41 and 42): it gives and takes power as Power Grid's Battery does, but what it
 * holds is the vanadium electrolyte's in the two tanks it touches, kept in {@link FlowCharges} for every cell on the
 * same two tanks to draw on. More cells on the same tanks give more power at once (they are in parallel, each with its
 * own resistance) and hold no more between them.
 * <ul>
 * <li>Every {@link #CHECK_EVERY} ticks it looks at its tanks: a tank of any kind that holds vanadium electrolyte, the
 * whole of a Create tank counting through any of its blocks. What the pair can hold is 120 Wh for each bucket on each
 * side, the smaller side counting ({@link #JOULES_PER_MB}). Drained, the charge drains with the electrolyte.</li>
 * <li>With no tank, or no electrolyte, on either side, or the same tank on both, it holds nothing and next to nothing
 * flows through it ({@link #OPEN}).</li>
 * <li>Its windows show how charged its electrolyte is ({@link FlowCellBlock#CHARGE}), and a comparator reads it.</li>
 * </ul>
 */
public class FlowCellBlockEntity extends BatteryBlockEntity implements IHaveGoggleInformation {
	public static final int CHECK_EVERY = 10;
	/** Joules a millibucket of electrolyte holds, on each side: 120 Wh a bucket (card 42's pick). */
	public static final double JOULES_PER_MB = 120 * 3600 / 1000d;
	/** Its resistance with nothing to work on: at 13 V, about a milliamp. */
	public static final float OPEN = 10000f;
	/** Seconds a tick, as Power Grid counts a battery's charge. */
	private static final double TICK = .05;
	/** What a side reads with no tank there at all, against 0 for a tank with no electrolyte in it. */
	public static final int NO_TANK = -1;

	private @Nullable FlowCharges.Pair pair;
	private @Nullable FlowCharges charges;
	private int checkIn, signal;
	/** Synced for goggles: millibuckets of electrolyte each side ({@link #NO_TANK} with none), cells on the pair. */
	private int negative = NO_TANK, positive = NO_TANK, cells;
	private boolean sameTank;

	public FlowCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		capacity = 0;
		energy = 0;
		updateParameters();
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level instanceof ServerLevel server) || --checkIn > 0)
			return;
		checkIn = CHECK_EVERY;
		check(server);
	}

	/**
	 * Looks at the tanks either side: which pair it belongs to, how much they hold between the pairs that share them,
	 * and so what it holds now. A side whose chunk is not loaded is looked at again later.
	 */
	public void check(ServerLevel level) {
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof FlowCellBlock))
			return;
		Side negativeSide = side(level, worldPosition, FlowCellBlock.negativeSide(state));
		Side positiveSide = side(level, worldPosition, FlowCellBlock.positiveSide(state));
		if (negativeSide == null || positiveSide == null)
			return;
		boolean was = sameTank;
		int wasNegative = negative, wasPositive = positive, wasCells = cells;
		negative = negativeSide.electrolyte();
		positive = positiveSide.electrolyte();
		sameTank = negativeSide.tank() != null && negativeSide.tank().equals(positiveSide.tank());
		if (negativeSide.tank() == null || positiveSide.tank() == null || sameTank) {
			pair = null;
			cells = 0;
			capacity = 0;
			energy = 0;
		} else {
			pair = new FlowCharges.Pair(negativeSide.tank(), positiveSide.tank());
			charges = FlowCharges.of(level);
			long now = level.getGameTime();
			int negativeShares = charges.shares(pair.negative(), pair, now);
			int positiveShares = charges.shares(pair.positive(), pair, now);
			cells = charges.cells(pair, worldPosition, now);
			FlowCharges.Charge charge = charges.charge(pair);
			double before = charge.energy();
			charge.cap(Math.min(Math.max(0, negative) / (double) negativeShares,
				Math.max(0, positive) / (double) positiveShares) * JOULES_PER_MB);
			if (charge.energy() != before)
				charges.setDirty();
			capacity = charge.capacity();
			energy = charge.energy();
		}
		updateParameters();
		show(level, state);
		if (was != sameTank || wasNegative != negative || wasPositive != positive || wasCells != cells)
			sendData();
	}

	/** Its windows a fifth of its charge at a time, and its comparator, kept up with its charge. */
	private void show(Level level, BlockState state) {
		int shown = capacity <= 0 ? 0 : 1 + Math.min(4, (int) (charge() * 5));
		if (state.getValue(FlowCellBlock.CHARGE) != shown)
			level.setBlock(worldPosition, state.setValue(FlowCellBlock.CHARGE, shown), Block.UPDATE_CLIENTS);
		int now = FlowCellBlock.signal(charge());
		if (now != signal) {
			signal = now;
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
	}

	/**
	 * Power Grid's own, but the charge is the pair's: what flows in at the cell's voltage charges the electrolyte, what
	 * flows out draws on it, for every cell on the same tanks alike. A cell drained to empty still charges, as the
	 * sodium-sulfur battery's does: its voltage is taken away once it is empty, and current pushed in then counts at
	 * its empty voltage.
	 */
	@Override
	public void electricalTick() {
		if (sourceCoupling == null)
			return;
		double current = sourceCoupling.getCurrent();
		if (thermalBehaviour != null && sourceCoupling.isConverged())
			thermalBehaviour.applyTickPower(current * current * sourceCoupling.getResistance());
		if (!(level instanceof ServerLevel) || pair == null || charges == null)
			return;
		FlowCharges.Charge charge = charges.charge(pair);
		if (charge.capacity() <= 0) {
			if (capacity != 0) {
				capacity = 0;
				energy = 0;
				updateParameters();
			}
			return;
		}
		double power = current * spec.calculateVoltage((float) charge.fill());
		if (Math.abs(power) > .05f)
			refreshLinks = true;
		if (power != 0) {
			charge.add(power * TICK);
			charges.setDirty();
		}
		capacity = charge.capacity();
		energy = charge.energy();
		updateParameters();
	}

	/**
	 * Power Grid's own, but it sets the resistance even when empty, so an empty cell charges, and with nothing to hold
	 * its charge in it opens: no voltage, and next to no current.
	 */
	@Override
	public void updateParameters() {
		if (sourceCoupling == null)
			return;
		if (capacity <= 0) {
			sourceCoupling.setVoltage(0);
			sourceCoupling.setResistance(OPEN);
			return;
		}
		float fill = (float) charge();
		sourceCoupling.setVoltage(energy > 0 ? spec.calculateVoltage(fill) : 0);
		sourceCoupling.setResistance(spec.calculateResistance(fill));
	}

	/** Sets the charge of the tanks it is between, as far as they hold it (for the creative menu's and tests' use). */
	@Override
	public void setEnergy(double joules) {
		if (charges != null && pair != null) {
			FlowCharges.Charge charge = charges.charge(pair);
			charge.set(joules);
			charges.setDirty();
			energy = charge.energy();
		} else
			energy = 0;
		updateParameters();
		if (level != null && !level.isClientSide)
			notifyUpdate();
	}

	/** How full its tanks' electrolyte is, 0 to 1. */
	public double charge() {
		return capacity > 0 ? Mth.clamp(energy / capacity, 0, 1) : 0;
	}

	/** The tanks it is between, or null without two. */
	public @Nullable FlowCharges.Pair pair() {
		return pair;
	}

	/** Cells on the same two tanks, this one among them, as it last looked. */
	public int cells() {
		return cells;
	}

	/** Its resistance now, for tests. */
	public float resistanceNow() {
		return sourceCoupling == null ? Float.NaN : sourceCoupling.getResistance();
	}

	/** Its voltage now, for tests. */
	public double voltageNow() {
		return sourceCoupling == null ? Double.NaN : sourceCoupling.getVoltage();
	}

	// ---------------------------------------------------------------------------------------------- tanks

	/** A side of a cell: the tank there, by its controller (null with none), and its electrolyte ({@link #NO_TANK} with no tank). */
	public record Side(@Nullable BlockPos tank, int electrolyte) {}

	/** What is on one side of a cell, or null if that side is not loaded. */
	public static @Nullable Side side(Level level, BlockPos cell, Direction toward) {
		BlockPos at = cell.relative(toward);
		if (!level.isLoaded(at))
			return null;
		BlockEntity be = level.getBlockEntity(at);
		IFluidHandler tanks = be == null ? null
			: be.getCapability(ForgeCapabilities.FLUID_HANDLER, toward.getOpposite()).orElse(null);
		if (tanks == null)
			return new Side(null, NO_TANK);
		int electrolyte = 0;
		for (int i = 0; i < tanks.getTanks(); i++) {
			FluidStack stack = tanks.getFluidInTank(i);
			if (isElectrolyte(stack))
				electrolyte += stack.getAmount();
		}
		BlockPos tank = be instanceof IMultiBlockEntityContainer multi && multi.getController() != null
			? multi.getController() : at;
		return new Side(tank.immutable(), electrolyte);
	}

	public static boolean isElectrolyte(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.VANADIUM_ELECTROLYTE.fluid());
	}

	// ---------------------------------------------------------------------------------------------- saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!clientPacket)
			return;
		tag.putDouble("Capacity", capacity);
		tag.putInt("Negative", negative);
		tag.putInt("Positive", positive);
		tag.putInt("Cells", cells);
		tag.putBoolean("SameTank", sameTank);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		if (clientPacket) {
			capacity = tag.getDouble("Capacity");
			negative = tag.getInt("Negative");
			positive = tag.getInt("Positive");
			cells = tag.getInt("Cells");
			sameTank = tag.getBoolean("SameTank");
		}
		super.read(tag, clientPacket);
	}

	// ---------------------------------------------------------------------------------------------- goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(Component.translatable("block.esoterra_core.flow_cell")));
		if (sameTank)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.flow_cell.same_tank")
				.withStyle(ChatFormatting.DARK_GRAY)));
		else {
			tooltip.add(line(side("negative", negative)));
			tooltip.add(line(side("positive", positive)));
		}
		if (capacity > 0) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.flow_cell.charge",
				String.format("%,d", Math.round(energy / 3600)), String.format("%,d", Math.round(capacity / 3600)),
				Math.round(charge() * 100)).withStyle(ChatFormatting.GRAY)));
			if (cells > 1)
				tooltip.add(line(Component.translatable("esoterra_core.goggles.flow_cell.shared", cells)
					.withStyle(ChatFormatting.GRAY)));
		}
		return true;
	}

	private static MutableComponent side(String which, int electrolyte) {
		String key = "esoterra_core.goggles.flow_cell." + which;
		return electrolyte == NO_TANK ? Component.translatable(key + ".none").withStyle(ChatFormatting.DARK_GRAY)
			: electrolyte == 0 ? Component.translatable(key + ".empty").withStyle(ChatFormatting.DARK_GRAY)
			: Component.translatable(key, String.format("%,d", electrolyte)).withStyle(ChatFormatting.GRAY);
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
