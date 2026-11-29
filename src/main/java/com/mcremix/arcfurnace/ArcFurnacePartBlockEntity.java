package com.mcremix.arcfurnace;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * A block of an Arc Furnace other than its core (0.49.0): it holds nothing, and hands on to the core whatever is asked
 * of it, so funnels, chutes, arms, hoppers and pipes reach the furnace from any side of any of its blocks, and goggles
 * read it from any of them.
 */
public class ArcFurnacePartBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public ArcFurnacePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Nullable
	public ArcFurnaceBlockEntity core() {
		return level == null ? null : ArcFurnaceParts.core(level, worldPosition);
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		ArcFurnaceBlockEntity core = core();
		if (core != null && !core.isRemoved()) {
			LazyOptional<T> found = core.furnaceCapability(cap, side);
			if (found.isPresent())
				return found;
		}
		return super.getCapability(cap, side);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		ArcFurnaceBlockEntity core = core();
		return core != null && core.addToGoggleTooltip(tooltip, isPlayerSneaking);
	}
}
