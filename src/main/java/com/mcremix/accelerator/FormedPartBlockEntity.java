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
 * A block of one of the cyclotron's formed multiblocks other than its heart (0.135.0): it holds nothing, and hands on
 * to the heart whatever is asked of it, so funnels, chutes, arms, hoppers and pipes reach it from any side of any of
 * its blocks, and goggles read it from any of them. Its radiation is none: the heart gives off what it holds, once,
 * where it is, and a part that let radiation count the heart's slots through it would count them twice.
 */
public class FormedPartBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, Radiating {
	public FormedPartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Nullable
	public FormedHeart heart() {
		return level == null ? null : FormedBlock.heartOf(level, worldPosition);
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		FormedHeart heart = heart();
		if (heart != null && !((net.minecraft.world.level.block.entity.BlockEntity) heart).isRemoved()) {
			LazyOptional<T> found = heart.formedCapability(cap, side);
			if (found.isPresent())
				return found;
		}
		return super.getCapability(cap, side);
	}

	@Override
	public double radioactivity() {
		return 0;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		FormedHeart heart = heart();
		return heart != null && heart.addToGoggleTooltip(tooltip, isPlayerSneaking);
	}
}
