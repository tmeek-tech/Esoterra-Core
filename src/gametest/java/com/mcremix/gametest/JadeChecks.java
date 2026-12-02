package com.mcremix.gametest;

import java.util.List;
import java.util.Map;

import com.mcremix.compat.jade.JadeTools;
import com.mcremix.compat.jade.NeededTool;
import com.mcremix.flint.FlintTools;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModOres;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.addon.harvest.ToolHandler;

/**
 * Jade's harvest tool icons (0.87.0, Taran: "Jade still shows wooden tools"). It names Jade's classes, so it is loaded
 * only where Jade is ({@link CompanionTests#companionModTests}).
 */
final class JadeChecks {
	private JadeChecks() {}

	/**
	 * This mod's lists take the place of Jade's by name, show no wooden, stone or gold tool, and show the first of this
	 * mod's tools that harvests a block: flint where Jade had wood, iron where flint and bronze fall short. Jade makes its
	 * own lists only on a client, so this checks ours as a server makes them, without Jade's. And a log bare-handed, on
	 * which Jade shows no tool, gets one from {@link NeededTool}.
	 */
	static void jadeShowsThisModsTools(GameTestHelper h) {
		List<ToolHandler> handlers = JadeTools.handlers(Map.of());
		h.assertTrue(handlers.stream().map(ToolHandler::getName).toList()
			.equals(List.of("pickaxe", "axe", "shovel", "hoe", "sword")),
			"there should be a list for each of Jade's pickaxe, axe, shovel, hoe and sword, are " + handlers);
		for (ToolHandler handler : handlers)
			for (ItemStack tool : handler.getTools()) {
				String path = BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath();
				h.assertFalse(path.startsWith("wooden_") || path.startsWith("stone_") || path.startsWith("golden_"),
					"Jade's " + handler.getName() + " list should not show " + tool.getItem());
			}
		shows(h, handlers, "pickaxe", Blocks.STONE, FlintTools.PICKAXE.get());
		shows(h, handlers, "pickaxe", ModOres.ore(Mineral.HEMATITE, Host.STONE), FlintTools.PICKAXE.get());
		shows(h, handlers, "pickaxe", ModOres.ore(Mineral.GOLD_QUARTZ, Host.STONE), Items.IRON_PICKAXE);
		shows(h, handlers, "pickaxe", ModOres.ore(Mineral.DIAMOND, Host.KIMBERLITE), Items.IRON_PICKAXE);
		shows(h, handlers, "pickaxe", Blocks.OBSIDIAN, Items.DIAMOND_PICKAXE);
		shows(h, handlers, "axe", Blocks.OAK_LOG, FlintTools.HATCHET.get());
		shows(h, handlers, "shovel", Blocks.DIRT, FlintTools.SHOVEL.get());
		shows(h, handlers, "hoe", Blocks.HAY_BLOCK, FlintTools.HOE.get());
		shows(h, handlers, "sword", Blocks.COBWEB, FlintTools.KNIFE.get());
		// Jade shows no tool where what the player holds makes no headway, as for bedrock; NeededTool shows it there
		Player player = h.makeMockPlayer();
		BlockPos pos = h.absolutePos(BlockPos.ZERO);
		BlockState log = Blocks.OAK_LOG.defaultBlockState();
		h.assertTrue(NeededTool.jadeHidesIt(log, player, h.getLevel(), pos),
			"Jade should show no tool for a log bare-handed, so NeededTool shows the flint hatchet");
		h.assertFalse(NeededTool.jadeHidesIt(Blocks.OAK_PLANKS.defaultBlockState(), player, h.getLevel(), pos),
			"bare hands make headway on planks, so Jade shows their tool itself");
		h.assertFalse(NeededTool.jadeHidesIt(Blocks.BEDROCK.defaultBlockState(), player, h.getLevel(), pos),
			"nothing breaks bedrock, so it should show no tool at all");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FlintTools.HATCHET.get()));
		h.assertFalse(NeededTool.jadeHidesIt(log, player, h.getLevel(), pos),
			"with a flint hatchet in hand Jade shows the log's tool itself");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FlintTools.PICKAXE.get()));
		h.assertTrue(NeededTool.jadeHidesIt(log, player, h.getLevel(), pos),
			"a pickaxe makes no headway on a log, so NeededTool shows the hatchet");
		h.succeed();
	}

	private static void shows(GameTestHelper h, List<ToolHandler> handlers, String name, Block block, Item tool) {
		ToolHandler handler = handlers.stream().filter(t -> t.getName().equals(name)).findFirst().orElseThrow();
		ItemStack shown = handler.test(block.defaultBlockState(), h.getLevel(), BlockPos.ZERO);
		h.assertTrue(shown.is(tool), "Jade should show " + tool + " for " + block + ", shows " + shown);
	}
}
