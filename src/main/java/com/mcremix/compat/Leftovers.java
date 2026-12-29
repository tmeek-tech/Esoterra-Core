package com.mcremix.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.mcremix.energistics.Energistics;
import com.mcremix.energistics.Retired;
import com.mcremix.fluids.Chemical;
import com.mcremix.ores.ElementCaves;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModOres;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What the game still registers but this mod has left behind, so JEI leaves it out (0.87.0, Taran: "Remove raw copper,
 * raw zinc, and raw iron from JEI", "Replace or remove Create's crushed raw ores", "Remove Minecraft's furnace, blast
 * furnace, and smoker from JEI"). Nothing here touches JEI itself, so the GameTests can check the recipes against it.
 */
public final class Leftovers {
	private Leftovers() {}

	/**
	 * Gone from the game: vanilla's raw iron, copper and gold and Create's raw zinc, and their blocks, which no ore drops
	 * since the real minerals took the ores' place, and every one of Create's crushed ores, which nothing makes since
	 * 0.87.0. Where Esoterra: Depths' caves of single elements hold some of this mod's own minerals (0.161.0), so are
	 * those; and with Applied Energistics (0.165.0) what of its this mod does without ({@link Retired}), or without it the
	 * water glass that only grows its crystals. A recipe that makes one, or has a slot only one of them fills, is left out
	 * of JEI with them.
	 */
	public static List<Item> gone() {
		return GONE.get();
	}

	public static boolean isGone(ItemStack stack) {
		return !stack.isEmpty() && GONE_SET.get().contains(stack.getItem());
	}

	/**
	 * What is gone is out of every creative tab as well, so out of JEI's list, which is built from them, as wooden and
	 * stone tools are ({@link com.mcremix.flint.OldTools}). The items stay registered, so a world that has them loads.
	 */
	public static void fillTabs(BuildCreativeModeTabContentsEvent event) {
		// one may be listed with more to it, as a full Energy Cell is
		for (var entries = event.getEntries().iterator(); entries.hasNext();)
			if (isGone(entries.next().getKey()))
				entries.remove();
	}

	/**
	 * Still in the world but left out of JEI while they are cold (the server config can light them again): vanilla's
	 * furnace (the Cold Furnace, salvaged from ruined villages), smoker and blast furnace. Salvaged ones still go into
	 * what they always went into, and smokers and blast furnaces are still crafted for villagers' jobs, but only what
	 * makes them is left out of JEI with them.
	 */
	public static List<Item> coldFurnaces() {
		return List.of(Items.FURNACE, Items.SMOKER, Items.BLAST_FURNACE);
	}

	/** Everything JEI leaves out: what is {@link #gone}, and the {@link #coldFurnaces} while they are cold. */
	public static Set<Item> hidden(boolean coldFurnaces) {
		Set<Item> hidden = new HashSet<>(gone());
		if (coldFurnaces)
			hidden.addAll(coldFurnaces());
		return hidden;
	}

	/**
	 * True for a recipe JEI leaves out with them: one that makes something in {@code hidden} (any result a Create recipe
	 * can roll), or has a slot only what is gone from the game fills. JEI keeps such a recipe otherwise, showing the
	 * hidden item in its slot. One that only takes a Cold Furnace, as the furnace minecart does, stays.
	 */
	public static boolean needsOrMakes(Recipe<?> recipe, Set<Item> hidden, RegistryAccess registries) {
		try {
			for (Ingredient ingredient : recipe.getIngredients()) {
				ItemStack[] items = ingredient.getItems();
				if (items.length > 0 && Arrays.stream(items).allMatch(Leftovers::isGone))
					return true;
			}
			if (recipe instanceof ProcessingRecipe<?> processing
				&& processing.getRollableResults().stream().anyMatch(o -> hidden.contains(o.getStack().getItem())))
				return true;
			ItemStack result = recipe.getResultItem(registries);
			return result != null && !result.isEmpty() && hidden.contains(result.getItem());
		} catch (RuntimeException e) {
			// a special recipe that only knows what it makes from what is put in it
			return false;
		}
	}

	private static final Supplier<List<Item>> GONE = Suppliers.memoize(() -> {
		List<Item> items = new ArrayList<>(List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD, AllItems.RAW_ZINC.get(),
			Items.RAW_IRON_BLOCK, Items.RAW_COPPER_BLOCK, Items.RAW_GOLD_BLOCK, AllBlocks.RAW_ZINC_BLOCK.get().asItem()));
		// crushed iron, gold, copper and zinc, and the nine Create keeps for other mods' metals
		ForgeRegistries.ITEMS.getEntries().forEach(entry -> {
			var id = entry.getKey().location();
			if (id.getNamespace().equals("create") && id.getPath().startsWith("crushed_raw_"))
				items.add(entry.getValue());
		});
		if (ElementCaves.there())
			items.addAll(inElementCaves());
		if (Energistics.there())
			items.addAll(Retired.items());
		else
			items.add(ModFluids.chemical(Chemical.WATER_GLASS).bucket().get());
		return List.copyOf(items);
	});

	/**
	 * What of this mod's has no source where there are element caves ({@link ElementCaves}): its own ores of what they hold
	 * and the minerals those drop, and the cobalt residue nodules and crude nickel leave otherwise, with what it leads to.
	 */
	private static List<Item> inElementCaves() {
		List<Item> items = new ArrayList<>(List.of(ModHardMetals.COBALT_RESIDUE.get(), ModHardMetals.COBALT_CARBONATE.get(),
			ModFluids.chemical(Chemical.COBALT_LIQUOR).bucket().get()));
		for (Mineral mineral : ElementCaves.MINERALS) {
			items.add(ForgeRegistries.ITEMS.getValue(new ResourceLocation(mineral.drop)));
			for (Host host : mineral.hosts)
				items.add(ModOres.ore(mineral, host).asItem());
		}
		return items;
	}

	private static final Supplier<Set<Item>> GONE_SET =
		Suppliers.memoize(() -> GONE.get().stream().collect(Collectors.toUnmodifiableSet()));
}
