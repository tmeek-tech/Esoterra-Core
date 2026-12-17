package com.mcremix.compat.jade;

import com.mcremix.McRemix;
import com.mcremix.kiln.CampfireBurnout;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * How long a lit campfire still burns (0.155.0, {@link CampfireBurnout}), in real minutes, and when it is burning low
 * (under a minute) that a log keeps it going. The server sends the ticks left; nothing else knows them.
 */
public enum CampfireBurnTime implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	INSTANCE;

	private static final ResourceLocation UID = new ResourceLocation(McRemix.ID, "campfire_burn_time");
	private static final String LEFT = "esoterra_core:burns_for";

	@Override
	public void appendServerData(CompoundTag data, BlockAccessor accessor) {
		if (accessor.getBlockEntity() instanceof CampfireBlockEntity campfire
			&& accessor.getBlockState().getValue(CampfireBlock.LIT)) {
			long left = CampfireBurnout.ticksLeft(accessor.getLevel(), campfire);
			if (left >= 0)
				data.putLong(LEFT, left);
		}
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		if (!accessor.getServerData().contains(LEFT) || !accessor.getBlockState().getValue(CampfireBlock.LIT))
			return;
		long left = accessor.getServerData().getLong(LEFT);
		if (left < 1200) {
			tooltip.add(Component.translatable("esoterra_core.jade.campfire.low").withStyle(ChatFormatting.GOLD));
			return;
		}
		long minutes = Math.round(left / 1200.0);
		Component time = Component.literal(minutes + " min");
		String key = left > CampfireBurnout.MOST_BANKED - CampfireBurnout.LOG_TICKS ? "esoterra_core.jade.campfire.full"
			: "esoterra_core.jade.campfire.burns";
		tooltip.add(Component.translatable(key, time).withStyle(ChatFormatting.GRAY));
	}

	@Override
	public ResourceLocation getUid() {
		return UID;
	}
}
