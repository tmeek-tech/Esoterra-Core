package com.mcremix.compat.jade;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.flint.LogsNeedAnAxe;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.addon.harvest.HarvestToolProvider;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.Identifiers;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;

/**
 * The tool a block wants, where what the player holds makes no headway on it (0.87.0). Jade shows no tool then, as for
 * a block nothing breaks, and a log taken bare-handed is just that ({@link LogsNeedAnAxe}): so logs showed no tool until
 * an axe was in hand, when the hint is needed least. This shows it there, beside the block's name as Jade does, and
 * follows Jade's own harvest tool settings; it has none of its own.
 */
public enum NeededTool implements IBlockComponentProvider {
	INSTANCE;

	private static final ResourceLocation UID = new ResourceLocation(McRemix.ID, "needed_tool");

	/** Whether Jade shows no tool for {@code state} only because what {@code player} holds makes no headway on it. */
	public static boolean jadeHidesIt(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		return state.getDestroySpeed(level, pos) >= 0 && state.getDestroyProgress(player, level, pos) <= 0;
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		Player player = accessor.getPlayer();
		if (!config.get(HarvestToolProvider.INSTANCE)
			|| (player.isCreative() || player.isSpectator()) && !config.get(Identifiers.MC_HARVEST_TOOL_CREATIVE)
			|| !jadeHidesIt(accessor.getBlockState(), player, accessor.getLevel(), accessor.getPosition()))
			return;
		// as Jade's own harvest tool line, which stops short of this
		List<IElement> elements = HarvestToolProvider.INSTANCE.getText(accessor, config);
		if (elements.isEmpty())
			return;
		elements.forEach(e -> e.message(null));
		if (config.get(Identifiers.MC_HARVEST_TOOL_NEW_LINE))
			tooltip.add(elements);
		else {
			elements.forEach(e -> e.align(IElement.Align.RIGHT));
			tooltip.append(0, elements);
		}
	}

	@Override
	public ResourceLocation getUid() {
		return UID;
	}

	@Override
	public int getDefaultPriority() {
		return HarvestToolProvider.INSTANCE.getDefaultPriority();
	}

	/** On whenever Jade's harvest tool is, so it takes no place in Jade's settings. */
	@Override
	public boolean isRequired() {
		return true;
	}
}
