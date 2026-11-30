package com.mcremix.assembly;

import java.util.List;
import java.util.Map;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * A multiblock core's block entity (0.63.0): once a second it looks whether the blocks round it are all in, and forms
 * the multiblock if they are (a block set down by hand forms it at once, {@link Assembly}); on the client it shows the
 * blocks still missing as ghosts to whoever holds one, looks at it or wears goggles ({@code AssemblyGhosts}). Goggles
 * list what is still needed.
 */
public class SectionCoreBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** What the client last worked out it still needs, and when, so the ghosts don't look every tick. */
	private Blueprint.Plan plan;
	private long planned = Long.MIN_VALUE;

	public SectionCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		setLazyTickRate(20);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	public Blueprint blueprint() {
		return ((SectionCoreBlock) getBlockState().getBlock()).blueprint();
	}

	@Override
	public void tick() {
		super.tick();
		if (level != null && level.isClientSide)
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AssemblyGhosts.tick(this));
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (level != null && !level.isClientSide && getBlockState().getBlock() instanceof SectionCoreBlock)
			blueprint().tryForm(level, worldPosition);
	}

	/** What it still needs, worked out at most every few ticks. */
	public Blueprint.Plan plan() {
		long now = level == null ? 0 : level.getGameTime();
		if (plan == null || now - planned >= 5 || now < planned) {
			plan = blueprint().plan(level, worldPosition, getBlockState());
			planned = now;
		}
		return plan;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (level == null || !(getBlockState().getBlock() instanceof SectionCoreBlock block))
			return false;
		Blueprint.Plan plan = plan();
		tooltip.add(line(block.getName()));
		if (plan.complete()) {
			tooltip.add(line(Component.translatable("mcremix.goggles.assembly.ready").withStyle(ChatFormatting.GREEN)));
			return true;
		}
		tooltip.add(line(Component.translatable("mcremix.goggles.assembly.needs").withStyle(ChatFormatting.GRAY)));
		for (Map.Entry<Block, Integer> entry : plan.missing().entrySet())
			tooltip.add(line(Component.literal(" ").append(Component.translatable("mcremix.assembly.count",
				entry.getValue(), entry.getKey().getName())).withStyle(ChatFormatting.GOLD)));
		if (plan.blocked() > 0)
			tooltip.add(line(Component.translatable("mcremix.assembly.blocked", plan.blocked())
				.withStyle(ChatFormatting.RED)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
