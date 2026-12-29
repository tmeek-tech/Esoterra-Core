package com.mcremix.ponder;

import java.util.Arrays;

import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;

import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder scenes for Applied Energistics ({@link EnergisticsScenes}, {@link NetworkScenes}), added only in a game that has
 * it. Their schematics are tools/gen_energistics_ponder.py's.
 */
public class EnergisticsPonderPlugin implements PonderPlugin {
	@Override
	public String getModId() {
		return McRemix.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		of(helper, "sky_stone_block", "mysterious_cube", "meteorite_compass", "flawless_budding_quartz",
			"flawed_budding_quartz", "chipped_budding_quartz", "damaged_budding_quartz", "quartz_cluster",
			"logic_processor_press", "calculation_processor_press", "engineering_processor_press", "silicon_press")
			.addStoryBoard("energistics/meteorite", EnergisticsScenes::meteorite);
		of(helper, "certus_quartz_crystal", "quartz_block").addStoryBoard("energistics/growing", EnergisticsScenes::growing);
		of(helper, "charger", "crank", "charged_certus_quartz_crystal", "fluix_crystal", "certus_quartz_crystal")
			.addStoryBoard("energistics/charger", EnergisticsScenes::charger);
		of(helper, "inscriber", "logic_processor", "calculation_processor", "engineering_processor", "printed_silicon",
			"printed_logic_processor", "printed_calculation_processor", "printed_engineering_processor",
			"logic_processor_press", "calculation_processor_press", "engineering_processor_press", "silicon_press")
			.addStoryBoard("energistics/inscriber", EnergisticsScenes::inscriber);

		of(helper, "energy_acceptor", "energy_cell", "dense_energy_cell", "drive", "chest", "terminal", "crafting_terminal",
			"storage_monitor", "fluix_glass_cable", "item_storage_cell_1k", "item_storage_cell_4k", "item_storage_cell_16k",
			"item_storage_cell_64k", "item_storage_cell_256k", "fluid_storage_cell_1k", "fluid_storage_cell_4k",
			"fluid_storage_cell_16k", "fluid_storage_cell_64k", "fluid_storage_cell_256k")
			.addStoryBoard("energistics/network", NetworkScenes::first);
		of(helper, "controller", "fluix_covered_cable", "fluix_smart_cable", "fluix_covered_dense_cable",
			"fluix_smart_dense_cable", "fluix_glass_cable")
			.addStoryBoard("energistics/channels", NetworkScenes::channels);
		of(helper, "import_bus", "export_bus", "storage_bus").addStoryBoard("energistics/buses", NetworkScenes::buses);
		of(helper, "pattern_provider", "molecular_assembler", "pattern_encoding_terminal", "blank_pattern", "crafting_unit",
			"crafting_accelerator", "crafting_monitor", "1k_crafting_storage", "4k_crafting_storage", "16k_crafting_storage",
			"64k_crafting_storage", "256k_crafting_storage")
			.addStoryBoard("energistics/autocrafting", NetworkScenes::autocrafting);
		of(helper, "quantum_ring", "quantum_link", "singularity", "quantum_entangled_singularity")
			.addStoryBoard("energistics/bridge", NetworkScenes::bridge);
		of(helper, "me_p2p_tunnel", "fluid_p2p_tunnel", "item_p2p_tunnel", "fe_p2p_tunnel", "redstone_p2p_tunnel",
			"light_p2p_tunnel", "memory_card")
			.addStoryBoard("energistics/tunnel", NetworkScenes::tunnel);
	}

	/** Scenes for these items of that mod's. */
	private static MultiSceneBuilder of(PonderSceneRegistrationHelper<ResourceLocation> helper, String... items) {
		return helper.forComponents(Arrays.stream(items).map(Energistics::id).toArray(ResourceLocation[]::new));
	}
}
