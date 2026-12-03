package com.mcremix.rocket;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Every part of a rocket section has one (0.47.0). The core's holds what its section holds; the others hand on what
 * is asked of them, so a pipe on any part of a tank fills that tank, and goggles on any part of a rocket show the
 * whole rocket's sums, kept by its nose.
 */
public class RocketPartBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public RocketPartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Nullable
	public RocketSectionBlock<?> section() {
		return RocketSectionBlock.of(getBlockState());
	}

	public boolean isCore() {
		RocketSectionBlock<?> section = section();
		return section != null && section.isCore(getBlockState());
	}

	public BlockPos corePos() {
		RocketSectionBlock<?> section = section();
		return section == null ? worldPosition : section.corePos(worldPosition, getBlockState());
	}

	/** Its section's core, which is itself if it is the core. */
	@Nullable
	@SuppressWarnings("unchecked")
	public <B extends RocketPartBlockEntity> B core(Class<B> type) {
		if (level == null)
			return null;
		BlockEntity be = isCore() ? this : level.getBlockEntity(corePos());
		return type.isInstance(be) ? (B) be : null;
	}

	/**
	 * The rocket's sums from its nose, or, on a stack with no nose yet, what this section is and holds.
	 */
	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (level == null)
			return false;
		RocketStack stack = RocketStack.of(level, worldPosition);
		RocketNoseBlockEntity nose = stack.noseEntity(level);
		if (nose != null) {
			boolean shown = nose.addToGoggleTooltip(tooltip, isPlayerSneaking);
			addPartNotes(tooltip);
			return shown;
		}
		tooltip.add(RocketSurvey.line(getBlockState().getBlock().getName()));
		addSectionTooltip(tooltip);
		addPartNotes(tooltip);
		tooltip.add(RocketSurvey.line(Component.translatable("esoterra_core.goggles.rocket.no_nose")
			.withStyle(ChatFormatting.GRAY)));
		return true;
	}

	/** What the section holds, for goggles on a rocket with no nose yet. */
	protected void addSectionTooltip(List<Component> tooltip) {}

	/** What goggles say of this section alone, under the rocket's sums or its contents: a hydrogen tank's boil-off. */
	protected void addPartNotes(List<Component> tooltip) {}
}
