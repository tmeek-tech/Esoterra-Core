package com.mcremix.accelerator;

import java.util.List;

import com.mcremix.moon.Moon;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A Turbomolecular Pump turning (0.135.0): it pumps while it turns fast enough. */
public class TurbomolecularPumpBlockEntity extends KineticBlockEntity {
	public TurbomolecularPumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Whether it turns fast enough to pump a high vacuum. */
	public boolean atSpeed() {
		return Math.abs(getSpeed()) >= CyclotronBlockEntity.PUMP_SPEED;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		if (!added)
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.turbomolecular_pump")));
		String key = level != null && Moon.isAirless(level) ? "esoterra_core.goggles.turbomolecular_pump.airless"
			: atSpeed() ? "esoterra_core.goggles.turbomolecular_pump.pumping"
			: "esoterra_core.goggles.turbomolecular_pump.slow";
		tooltip.add(CyclotronBlockEntity.line(Component.translatable(key, (int) CyclotronBlockEntity.PUMP_SPEED)
			.withStyle(atSpeed() ? ChatFormatting.GREEN : ChatFormatting.GOLD)));
		return true;
	}
}
