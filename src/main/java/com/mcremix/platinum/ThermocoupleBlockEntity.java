package com.mcremix.platinum;

import java.util.List;

import com.mcremix.earths.SacrificialAnodeBlock;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A thermocouple's reading: every half second it reads the block it is bolted to ({@link Thermocouples#read}) and sets
 * its signal by it. Goggles show the temperature it reads and the signal it gives.
 */
public class ThermocoupleBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** Ticks between its readings. */
	public static final int READ_TICKS = 10;

	/** What it read last, in degrees Celsius, kept for the goggles. */
	private float celsius = Thermocouples.AMBIENT;
	private int readIn;

	public ThermocoupleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	@Override
	public void initialize() {
		super.initialize();
		// spread over the ticks by where it stands, so a row of them doesn't all read at once
		readIn = 1 + Math.floorMod(worldPosition.asLong(), READ_TICKS);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (--readIn > 0)
			return;
		readIn = READ_TICKS;
		read();
	}

	/** Reads the block it is bolted to now, and gives the signal that makes. */
	public void read() {
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof ThermocoupleBlock block))
			return;
		float now = Thermocouples.read(level, SacrificialAnodeBlock.mount(state, worldPosition),
			ThermocoupleBlock.readFace(state));
		if (Math.round(now) != Math.round(celsius)) {
			celsius = now;
			sendData();
		}
		block.setPower(level, worldPosition, state, Thermocouples.signal(now));
	}

	public float celsius() {
		return celsius;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putFloat("Celsius", celsius);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		celsius = tag.contains("Celsius") ? tag.getFloat("Celsius") : Thermocouples.AMBIENT;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		int signal = Thermocouples.signal(celsius);
		if (celsius <= Thermocouples.AMBIENT + 0.5f)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.thermocouple.nothing")
				.withStyle(ChatFormatting.GRAY)));
		else
			tooltip.add(line(Component.translatable("esoterra_core.goggles.thermocouple.reading", Math.round(celsius))
				.withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.thermocouple.signal", signal)
			.withStyle(signal > 0 ? ChatFormatting.RED : ChatFormatting.DARK_GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
