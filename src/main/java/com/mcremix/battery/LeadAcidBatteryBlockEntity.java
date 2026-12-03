package com.mcremix.battery;

import java.util.List;

import org.patryk3211.powergrid.electricity.battery.MultiBlockBatteryEntity;

import com.mcremix.fluids.SulfurTrioxideFog;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A lead-acid battery charged past full gasses (the card's pick): the current that has no more lead sulfate to turn
 * back splits the water in its acid, and the bubbles carry acid out with them. Every {@link #JOULES_PER_FOG} pushed in
 * past full lets {@link #FOG} mB of acid fog loose over its top ({@link SulfurTrioxideFog}), which stings what breathes
 * it and rusts or weathers the iron and copper round it a stage. Cutting the charge once it is full keeps it from
 * gassing: a Threshold Switch on it (stopping the generator through a clutch) or Power Grid's Redstone Converter facing
 * it, both of which read its charge.
 * <p>
 * Power Grid's own Battery counts charge by its voltage, and an empty one has none left, so it could never be charged
 * again. This one comes empty, so current pushed into it when empty still charges it ({@link #electricalTick}). Only the
 * battery's controller, its lowest corner, has a circuit, so only it gasses.
 */
public class LeadAcidBatteryBlockEntity extends MultiBlockBatteryEntity implements IHaveGoggleInformation {
	/** How much charge pushed in past full lets loose one lot of fog: about one hundredth of what a block holds. */
	public static final double JOULES_PER_FOG = 10_000;
	/** One lot of fog: a bucket's worth, which hangs a block and a half round for twenty seconds. */
	public static final int FOG = 1000;
	/** How long after it last gassed its goggles say so: five seconds. */
	public static final int GASSING_SHOWS = 100;
	/** Seconds a tick, as Power Grid counts a battery's charge. */
	private static final double TICK = .05;

	/** Charge pushed in past full that has not yet let any fog loose. */
	private double overcharge;
	/** The game time it last gassed, or -1 if it never has. */
	private long lastGassed = -1;

	public LeadAcidBatteryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void electricalTick() {
		if (sourceCoupling == null || level == null || level.isClientSide) {
			super.electricalTick();
			return;
		}
		double before = energy, current = sourceCoupling.getCurrent();
		float power = calculatePower();
		super.electricalTick();
		if (!isController())
			return;
		// emptied, it has no voltage for Power Grid to count charge by: current pushed in charges it from empty
		if (before <= 0 && current > 0 && capacity > 0) {
			energy = Math.min(capacity, current * spec.calculateVoltage(0f) * TICK);
			updateParameters();
			setChanged();
		}
		double past = before - power * TICK - capacity;
		if (past > 0)
			gas(past);
	}

	/**
	 * {@code joules} pushed in past full: once enough has built up, a lot of fog is let loose over the battery's top and
	 * it shows as gassing for a while.
	 */
	public void gas(double joules) {
		if (!(level instanceof ServerLevel server))
			return;
		lastGassed = server.getGameTime();
		overcharge += joules;
		while (overcharge >= JOULES_PER_FOG) {
			overcharge -= JOULES_PER_FOG;
			SulfurTrioxideFog.release(server, top(), FOG);
		}
		setChanged();
	}

	/** Just over the middle of the battery's top, where its vents are. */
	public Vec3 top() {
		int width = Math.max(1, getWidth()), height = Math.max(1, getHeight());
		return new Vec3(worldPosition.getX() + width / 2.0, worldPosition.getY() + height + .1,
			worldPosition.getZ() + width / 2.0);
	}

	/** Whether the battery this block is part of gassed in the last {@link #GASSING_SHOWS} ticks. */
	public boolean isGassing() {
		LeadAcidBatteryBlockEntity battery = controllerOrSelf();
		return level != null && battery.lastGassed >= 0 && level.getGameTime() - battery.lastGassed <= GASSING_SHOWS;
	}

	private LeadAcidBatteryBlockEntity controllerOrSelf() {
		return !isController() && getControllerBE() instanceof LeadAcidBatteryBlockEntity controller ? controller : this;
	}

	/**
	 * Power Grid's own, but it sets the resistance even when empty, as the sodium-sulfur battery does, so an emptied one
	 * takes charge again.
	 */
	@Override
	public void updateParameters() {
		if (sourceCoupling == null)
			return;
		float charge = capacity > 0 ? (float) Math.max(0, Math.min(1, energy / capacity)) : 0f;
		if (energy > 0)
			sourceCoupling.setVoltage(spec.calculateVoltage(charge));
		sourceCoupling.setResistance(spec.calculateResistance(charge) / Math.max(1, getSize()));
	}

	@Override
	public void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putDouble("Overcharge", overcharge);
		tag.putLong("LastGassed", lastGassed);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		overcharge = tag.getDouble("Overcharge");
		lastGassed = tag.contains("LastGassed") ? tag.getLong("LastGassed") : -1;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		LeadAcidBatteryBlockEntity battery = controllerOrSelf();
		tooltip.add(line(Component.translatable("block.esoterra_core.lead_acid_battery")));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.lead_acid_battery.charge",
			String.format("%,d", Math.round(battery.energy / 3600)), String.format("%,d", Math.round(battery.capacity / 3600)))
			.withStyle(ChatFormatting.GRAY)));
		if (isGassing())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.lead_acid_battery.gassing")
				.withStyle(ChatFormatting.GOLD)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
