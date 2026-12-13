package com.mcremix.accelerator;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * An RF cavity at work (0.135.0): its amplifier draws what the cyclotron beside it asks, while its beam runs (card 148's
 * pick: 1 kW a cavity for a light beam, 3 kW for a heavy one), as a power supply does, up to {@link #MOST_AMPS}. The
 * cyclotron asks again every tick; asked nothing for a moment, it stops drawing.
 */
public class RfCavityBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation, FormedHeart {
	/** Watts a cavity draws for a light beam (helium to oxygen) and a heavy one (calcium to zinc). */
	public static final float LIGHT = 1000, HEAVY = 3000;
	public static final double MOST_AMPS = 25;
	/** Ticks a cyclotron's ask holds, and its claim on the cavity. */
	static final int ASK_HOLDS = 2, CLAIM_HOLDS = 40;

	private SwitchedWire load;
	private final PowerDraw draw = new PowerDraw();
	private float demand;
	private long demandUntil;
	/** The cyclotron magnet it drives a dee of, as it last said. */
	@Nullable
	private BlockPos cyclotron;
	private long claimedUntil;
	private int syncIn;
	private boolean wasLit;
	/** The magnet clients were last told of. */
	@Nullable
	private BlockPos sentCyclotron;

	public RfCavityBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		load = builder.connectSwitch((float) PowerDraw.START_OHMS, builder.terminalNode(0), builder.terminalNode(1),
			false);
	}

	public Direction facing() {
		return getBlockState().getValue(RfCavityBlock.HORIZONTAL_FACING);
	}

	/** A cyclotron at {@code from} claims it, and asks for {@code watts} for the next tick or two. */
	public void ask(BlockPos from, float watts) {
		if (level == null)
			return;
		cyclotron = from.immutable();
		claimedUntil = level.getGameTime() + CLAIM_HOLDS;
		demand = watts;
		demandUntil = level.getGameTime() + ASK_HOLDS;
	}

	/** Watts it is asked for, and draws. */
	public float demand() {
		return demand;
	}

	public float watts() {
		return draw.watts();
	}

	public float volts() {
		return draw.volts();
	}

	/** Whether it draws what it is asked, near enough to drive its dee. */
	public boolean enough() {
		return demand > 0 && draw.watts() >= demand * CyclotronBlockEntity.ENOUGH;
	}

	@Nullable
	public BlockPos cyclotron() {
		return cyclotron;
	}

	@Override
	public void electricalTick() {
		if (level == null || load == null || level.isClientSide)
			return;
		long now = level.getGameTime();
		if (now > demandUntil)
			demand = 0;
		if (cyclotron != null && now > claimedUntil)
			cyclotron = null;
		draw.set(load, demand, MOST_AMPS);
		applyPower(load);
		draw.measure(load, electricBehaviour.getTerminal(0), electricBehaviour.getTerminal(1));
		boolean lit = enough();
		if (getBlockState().getValue(RfCavityBlock.LIT) != lit)
			level.setBlock(worldPosition, getBlockState().setValue(RfCavityBlock.LIT, lit), Block.UPDATE_CLIENTS);
		if (lit != wasLit || !java.util.Objects.equals(cyclotron, sentCyclotron)
			|| (demand > 0 || draw.volts() != 0) && --syncIn <= 0) {
			wasLit = lit;
			sentCyclotron = cyclotron;
			syncIn = CyclotronBlockEntity.SYNC_EVERY;
			sendData();
		}
	}

	@Override
	public <T> LazyOptional<T> formedCapability(Capability<T> cap, @Nullable Direction side) {
		return LazyOptional.empty();
	}

	@Override
	public InteractionResult use(Player player, InteractionHand hand) {
		return InteractionResult.PASS;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.rf_cavity")));
		if (cyclotron == null) {
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.rf_cavity.alone")
				.withStyle(ChatFormatting.GOLD)));
			return true;
		}
		if (demand <= 0)
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.rf_cavity.idle")
				.withStyle(ChatFormatting.GRAY)));
		else
			tooltip.add(CyclotronBlockEntity.line(Component.translatable(enough()
					? "esoterra_core.goggles.rf_cavity.driving" : "esoterra_core.goggles.rf_cavity.short",
				CyclotronBlockEntity.kw(draw.watts()), CyclotronBlockEntity.kw(demand),
				String.format(Locale.ROOT, "%.0f", draw.volts()))
				.withStyle(enough() ? ChatFormatting.GREEN : ChatFormatting.GOLD)));
		if (level != null && level.getBlockEntity(cyclotron) instanceof CyclotronBlockEntity magnet)
			magnet.addStatusLine(tooltip);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		draw.write(tag);
		if (cyclotron != null)
			tag.put("Cyclotron", NbtUtils.writeBlockPos(cyclotron));
		if (clientPacket) {
			tag.putFloat("Demand", demand);
			tag.putFloat("Watts", draw.watts());
			tag.putFloat("Volts", draw.volts());
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		draw.read(tag);
		cyclotron = tag.contains("Cyclotron") ? NbtUtils.readBlockPos(tag.getCompound("Cyclotron")) : null;
		if (clientPacket) {
			demand = tag.getFloat("Demand");
			draw.shown(tag.getFloat("Watts"), tag.getFloat("Volts"));
		}
	}
}
