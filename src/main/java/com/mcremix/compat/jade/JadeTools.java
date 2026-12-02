package com.mcremix.compat.jade;

import java.util.List;
import java.util.Map;

import com.mcremix.flint.FlintTools;
import com.mcremix.metals.BronzeTools;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import snownee.jade.addon.harvest.SimpleToolHandler;
import snownee.jade.addon.harvest.SpecialToolHandler;
import snownee.jade.addon.harvest.ToolHandler;

/**
 * The tools Jade shows a block wants (0.87.0): flint first where Jade has wood and stone, then bronze, then iron,
 * diamond and netherite as Jade has them. Jade shows the first in a list that harvests the block, so stone shows a flint
 * pickaxe, logs a flint hatchet and dirt a flint shovel, gold quartz and diamond ore an iron pickaxe (flint and bronze
 * rank below iron), and the cobweb and bamboo a sword cuts best a flint knife.
 */
public final class JadeTools {
	private JadeTools() {}

	/**
	 * This mod's handlers, named as Jade's so each takes the place of Jade's own. {@code jade} is Jade's map of them by
	 * name, so blocks Jade or another mod added by hand to one of its lists stay on ours (empty on a server, where Jade
	 * makes none).
	 */
	public static List<ToolHandler> handlers(Map<String, ToolHandler> jade) {
		SpecialToolHandler sword = new SpecialToolHandler("sword", new ItemStack(FlintTools.KNIFE.get()));
		if (jade.get("sword") instanceof SpecialToolHandler old)
			sword.blocks.addAll(old.blocks);
		else
			sword.blocks.addAll(List.of(Blocks.COBWEB, Blocks.BAMBOO, Blocks.BAMBOO_SAPLING));
		return List.of(
			simple(jade, "pickaxe", BlockTags.MINEABLE_WITH_PICKAXE, FlintTools.PICKAXE.get(), BronzeTools.PICKAXE.get(),
				Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE),
			simple(jade, "axe", BlockTags.MINEABLE_WITH_AXE, FlintTools.HATCHET.get(), BronzeTools.AXE.get(),
				Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE),
			simple(jade, "shovel", BlockTags.MINEABLE_WITH_SHOVEL, FlintTools.SHOVEL.get(), BronzeTools.SHOVEL.get(),
				Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL),
			simple(jade, "hoe", BlockTags.MINEABLE_WITH_HOE, FlintTools.HOE.get(), BronzeTools.HOE.get(),
				Items.IRON_HOE, Items.DIAMOND_HOE, Items.NETHERITE_HOE),
			sword);
	}

	private static SimpleToolHandler simple(Map<String, ToolHandler> jade, String name, TagKey<Block> tag,
		Item... tools) {
		SimpleToolHandler handler = new SimpleToolHandler(name, tag, tools);
		if (jade.get(name) instanceof SimpleToolHandler old)
			handler.blocks.addAll(old.blocks);
		return handler;
	}
}
