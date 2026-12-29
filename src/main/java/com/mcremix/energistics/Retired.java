package com.mcremix.energistics;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What of Applied Energistics this mod does without (0.166.0; Taran, 2026-12-29: "remove the guide so that ponder replaces
 * it", "Make the presses photo masks instead, remove the inscriber", "Remove the crystal resonance generator, energy
 * cells, fluid cells, and sky stone tank"). Its own code names every one of them, so they stay registered; nothing makes
 * them (tools/gen_energistics.py), no tab or JEI page shows them ({@link com.mcremix.compat.Leftovers}), and no tooltip or
 * key of its speaks of them ({@code UpgradesMixin}, {@code HotkeysMixin}).
 */
public final class Retired {
	private static final Set<String> SIZES = Set.of("1k", "4k", "16k", "64k", "256k");

	private static final Set<String> NAMES = Stream.concat(Stream.of(
			// Ponder teaches what its guide did
			"guide",
			// photomasks and dies took the place of its presses and what they printed (tools/gen_energistics_chips.py), and
			// with no inscriber to put a name on anything, nor is there a press for names
			"inscriber", "silicon", "silicon_press", "logic_processor_press", "calculation_processor_press",
			"engineering_processor_press", "name_press", "printed_silicon", "printed_logic_processor",
			"printed_calculation_processor", "printed_engineering_processor",
			// this mod's Energy Acceptor, which takes Power Grid's wires, took the place of both of its
			"energy_acceptor", "cable_energy_acceptor",
			"energy_cell", "dense_energy_cell", "creative_energy_cell", "crystal_resonance_generator",
			"fluid_cell_housing", "creative_fluid_cell", "sky_stone_tank"),
		SIZES.stream().flatMap(size -> Stream.of("fluid_storage_cell_" + size, "portable_fluid_cell_" + size)))
		.collect(Collectors.toUnmodifiableSet());

	private Retired() {}

	/** Whether a thing of that mod's is one of these. */
	public static boolean is(ItemLike thing) {
		var id = ForgeRegistries.ITEMS.getKey(thing.asItem());
		return id != null && id.getNamespace().equals(Energistics.ID) && NAMES.contains(id.getPath());
	}

	/** Every one of them, in a game that has that mod. */
	public static List<Item> items() {
		List<Item> items = new ArrayList<>();
		for (String name : NAMES.stream().sorted().toList()) {
			if (!ForgeRegistries.ITEMS.containsKey(Energistics.id(name)))
				throw new IllegalStateException("Applied Energistics has no item " + name);
			items.add(ForgeRegistries.ITEMS.getValue(Energistics.id(name)));
		}
		return items;
	}
}
