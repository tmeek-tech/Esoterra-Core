package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.radiation.Radiating;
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
 * A block of a cyclotron other than its core (0.134.0): it holds nothing, and hands on to the core whatever is asked of
 * it, so funnels, chutes, arms, hoppers and pipes reach the cyclotron from any side of any of its blocks, and goggles
 * read it from any of them. The target chamber is where its radiation comes from: its wheel's, and while the beam runs,
 * the beam's own ({@link CyclotronBlockEntity#radiationAtTarget}); every other block says none, so what the core holds
 * is not counted again for each of them.
 */
public class CyclotronPartBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, Radiating {
	public CyclotronPartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Nullable
	public CyclotronBlockEntity core() {
		return level == null ? null : CyclotronParts.core(level, worldPosition);
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		CyclotronBlockEntity core = core();
		if (core != null && !core.isRemoved()) {
			LazyOptional<T> found = core.cyclotronCapability(cap, side);
			if (found.isPresent())
				return found;
		}
		return super.getCapability(cap, side);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CyclotronBlockEntity core = core();
		return core != null && core.addToGoggleTooltip(tooltip, isPlayerSneaking);
	}

	@Override
	public double radioactivity() {
		if (CyclotronPartBlock.part(getBlockState()) != CyclotronLayout.TARGET)
			return 0;
		CyclotronBlockEntity core = core();
		return core == null ? 0 : core.radiationAtTarget();
	}
}
