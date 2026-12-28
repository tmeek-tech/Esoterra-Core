package com.mcremix.compat.jade;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import snownee.jade.addon.harvest.HarvestToolProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade, where it is installed (0.87.0, Taran: "Jade still shows wooden tools"): the tool Jade shows a block wants is
 * the first in its list for that kind of tool that harvests it, and its lists start at wood and stone, which are gone
 * since 0.41.0. {@link JadeTools} swaps each list for this mod's, and {@link NeededTool} shows the tool where Jade
 * shows none because what the player holds makes no headway (a log bare-handed). Jade finds and loads this itself;
 * without Jade nothing loads it. {@link CampfireBurnTime} shows how long a lit campfire still burns (0.155.0), and
 * {@link HiddenOreLooks} has it call a hidden ore by its rock's name (0.158.0).
 */
@WailaPlugin
public class RemixJadePlugin implements IWailaPlugin {
	@Override
	public void register(IWailaCommonRegistration registration) {
		registration.registerBlockDataProvider(CampfireBurnTime.INSTANCE, CampfireBlockEntity.class);
	}

	@Override
	public void registerClient(IWailaClientRegistration registration) {
		// by name, in Jade's order: each takes the place of Jade's own for that kind of tool
		JadeTools.handlers(HarvestToolProvider.TOOL_HANDLERS).forEach(HarvestToolProvider::registerHandler);
		HarvestToolProvider.resultCache.invalidateAll();
		registration.registerBlockComponent(NeededTool.INSTANCE, Block.class);
		registration.registerBlockComponent(CampfireBurnTime.INSTANCE, CampfireBlock.class);
		HiddenOreLooks.register(registration);
	}
}
