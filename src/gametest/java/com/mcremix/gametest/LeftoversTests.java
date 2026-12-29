package com.mcremix.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.compat.Leftovers;
import com.mcremix.energistics.Energistics;
import com.mcremix.energistics.Retired;
import com.mcremix.fluids.Chemical;
import com.mcremix.ores.ElementCaves;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModOres;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Section 124 of BUILD_NOTES (0.87.0, Taran: "Remove raw copper, raw zinc, and raw iron from JEI", "Remove Minecraft's
 * furnace, blast furnace, and smoker from JEI"): what JEI leaves out, and which recipes go with it. JEI never loads in
 * a GameTest, so this holds the server's recipes to the rule its plugin hides them by ({@link Leftovers#needsOrMakes}).
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class LeftoversTests {

	@GameTest(template = GT.PLATFORM)
	public static void jeiLeavesOutRawOresColdFurnacesAndWhatMakesThem(GameTestHelper h) {
		Set<Item> cold = Leftovers.hidden(true), lit = Leftovers.hidden(false);
		List<Item> raw = List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD, AllItems.RAW_ZINC.get(),
			Items.RAW_IRON_BLOCK, Items.RAW_COPPER_BLOCK, Items.RAW_GOLD_BLOCK, AllBlocks.RAW_ZINC_BLOCK.get().asItem());
		// what Taran had taken out of Applied Energistics, or without that mod the water glass only it has a use for
		List<Item> other = Energistics.there() ? Retired.items()
			: List.of(ModFluids.chemical(Chemical.WATER_GLASS).bucket().get());
		// of this mod's own besides, only what Esoterra: Depths' element caves hold instead, where they are (ElementCavesTests)
		List<Item> own = Leftovers.gone().stream()
			.filter(i -> !other.contains(i) && BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(McRemix.ID)).toList();
		h.assertTrue(Leftovers.gone().containsAll(raw) && Leftovers.gone().contains(AllItems.CRUSHED_IRON.get())
			&& Leftovers.gone().containsAll(other)
			&& Leftovers.gone().size() == raw.size() + 13 + other.size() + own.size()
			&& own.isEmpty() != ElementCaves.there(),
			"raw ores and their blocks, Create's thirteen crushed ores and " + other + " should be gone, and nothing else: "
				+ Leftovers.gone());
		for (Item furnace : Leftovers.coldFurnaces())
			h.assertTrue(cold.contains(furnace) && !lit.contains(furnace),
				furnace + " should be left out of JEI while furnaces are cold, and only then");
		for (Item kept : List.of(ModOres.HEMATITE.get(), ModOres.GOLD_QUARTZ.get(), Items.IRON_INGOT, Items.IRON_ORE,
			Items.FURNACE_MINECART))
			h.assertFalse(cold.contains(kept), kept + " should stay in JEI");

		// what makes something left out goes with it, and so does what takes only what is gone from the game
		for (String id : List.of("minecraft:smoker", "minecraft:blast_furnace", "minecraft:raw_iron",
			"minecraft:raw_iron_block", "esoterra_core:melting/raw_iron_block", "esoterra_core:melting/raw_zinc",
			"esoterra_core:firing/iron_bloom_from_raw_iron", "esoterra_core:blast_furnace/raw_iron"))
			hides(h, id, cold, true);
		// what a Cold Furnace or a mineral still goes into stays, and so does the furnace recipe, which makes a kiln
		for (String id : List.of("minecraft:furnace", "minecraft:furnace_minecart", "esoterra_core:melting/raw_iron",
			"esoterra_core:melting/raw_copper", "esoterra_core:firing/iron_bloom_from_hematite", "esoterra_core:blast_furnace/hematite"))
			hides(h, id, cold, false);
		// with furnaces lit again (the server config), the smoker and blast furnace come back with their recipes
		hides(h, "minecraft:smoker", lit, false);
		hides(h, "minecraft:blast_furnace", lit, false);
		h.succeed();
	}

	/** What is gone is in no creative tab, nor the search tab (JEI's list is built from them); the cold furnaces stay. */
	@GameTest(template = GT.PLATFORM)
	public static void whatIsGoneIsInNoCreativeTab(GameTestHelper h) {
		var params = new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), true,
			h.getLevel().registryAccess());
		List<String> listed = new ArrayList<>();
		Set<Item> shown = new HashSet<>();
		for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
			if (tab.getType() != CreativeModeTab.Type.CATEGORY)
				continue;
			tab.buildContents(params);
			for (ItemStack stack : tab.getDisplayItems())
				shown.add(stack.getItem());
			for (ItemStack stack : tab.getSearchTabDisplayItems()) {
				shown.add(stack.getItem());
				if (Leftovers.isGone(stack))
					listed.add(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab) + " has " + stack.getItem());
			}
			for (ItemStack stack : tab.getDisplayItems())
				if (Leftovers.isGone(stack))
					listed.add(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab) + " shows " + stack.getItem());
		}
		h.assertTrue(listed.isEmpty(), "raw and crushed ores should be in no creative tab: " + listed);
		for (Item kept : List.of(Items.FURNACE, Items.SMOKER, Items.BLAST_FURNACE, Items.IRON_INGOT))
			h.assertTrue(shown.contains(kept), kept + " should still be in a creative tab");
		h.succeed();
	}

	private static void hides(GameTestHelper h, String id, Set<Item> hidden, boolean expected) {
		Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(new ResourceLocation(id)).orElse(null);
		h.assertTrue(recipe != null, id + " should be loaded");
		h.assertTrue(Leftovers.needsOrMakes(recipe, hidden, h.getLevel().registryAccess()) == expected,
			id + (expected ? " should" : " should not") + " be left out of JEI");
	}
}
