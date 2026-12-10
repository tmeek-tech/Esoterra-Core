package com.mcremix.silicon;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * The Crystal Puller's pull head: its shaft, which the furnace under it reads to draw its crystal
 * ({@link CrystalPullerBlockEntity}), and its stress, light as befits lifting a crystal a hair at a time. Pipes and funnels
 * on its sides reach the furnace, as on the furnace's own; goggles on it show the furnace's work under Create's stress.
 */
public class CrystalPullerHeadBlockEntity extends KineticBlockEntity {
	/** Stress for each RPM: 64 su at the 16 RPM a crystal is drawn at. */
	public static final double IMPACT = 4;

	public CrystalPullerHeadBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Nullable
	public CrystalPullerBlockEntity furnace() {
		return level != null && level.getBlockEntity(worldPosition.below()) instanceof CrystalPullerBlockEntity puller
			? puller : null;
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (side == null || side.getAxis().isHorizontal()) {
			CrystalPullerBlockEntity furnace = furnace();
			if (furnace != null) {
				LazyOptional<T> through = furnace.reach(cap);
				if (through.isPresent())
					return through;
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CrystalPullerBlockEntity furnace = furnace();
		if (furnace != null)
			furnace.addStatus(tooltip);
		return true;
	}
}
