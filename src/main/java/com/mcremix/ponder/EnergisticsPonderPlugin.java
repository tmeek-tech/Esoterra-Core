package com.mcremix.ponder;

import java.util.Arrays;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;

import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder scenes for Applied Energistics, added only in a game that has it. Since 0.166.0 they stand in for that mod's guide
 * book, which is gone: whatever the book had a page on, but for decoration, dusts and plain tools, has a scene here (a
 * GameTest holds them to it), and Ponder's index a page of its own for them, as the book had its contents. They run from a
 * meteorite to a finished network: {@link EnergisticsScenes}, {@link NetworkScenes}, {@link NetworkPartScenes}, {@link
 * NetworkStorageScenes}, {@link NetworkFarScenes} and {@link NetworkToolScenes}. Their schematics are
 * tools/gen_energistics_ponder.py's.
 */
public class EnergisticsPonderPlugin implements PonderPlugin {
	/** The index's page for them. Its words are in tools/gen_energistics.py. */
	public static final ResourceLocation NETWORKS = McRemix.asResource("me_networks");

	private static final String[] CELLS = { "item_storage_cell_1k", "item_storage_cell_4k", "item_storage_cell_16k",
		"item_storage_cell_64k", "item_storage_cell_256k" };
	private static final String[] MASKS = { "esoterra_core:logic_photomask", "esoterra_core:calculation_photomask",
		"esoterra_core:engineering_photomask" };
	private static final String[] PROCESSORS = { "logic_processor", "calculation_processor", "engineering_processor" };

	@Override
	public String getModId() {
		return McRemix.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		// before a network
		of(helper, MASKS, "sky_stone_block", "mysterious_cube", "meteorite_compass", "flawless_budding_quartz",
			"flawed_budding_quartz", "chipped_budding_quartz", "damaged_budding_quartz", "quartz_cluster")
			.addStoryBoard("energistics/meteorite", EnergisticsScenes::meteorite, NETWORKS);
		of(helper, "certus_quartz_crystal", "quartz_block")
			.addStoryBoard("energistics/growing", EnergisticsScenes::growing, NETWORKS);
		of(helper, "flawless_budding_quartz", "flawed_budding_quartz", "chipped_budding_quartz", "damaged_budding_quartz",
			"small_quartz_bud", "medium_quartz_bud", "large_quartz_bud", "quartz_cluster", "growth_accelerator",
			"certus_quartz_dust", "certus_quartz_crystal")
			.addStoryBoard("energistics/budding", EnergisticsScenes::budding, NETWORKS);
		of(helper, "charger", "crank", "charged_certus_quartz_crystal", "fluix_crystal", "fluix_dust", "certus_quartz_crystal",
			"charged_staff", "entropy_manipulator", "matter_cannon", "color_applicator")
			.addStoryBoard("energistics/charger", EnergisticsScenes::charger, NETWORKS);
		of(helper, PROCESSORS, "esoterra_core:gallium_arsenide_boule", "esoterra_core:sawn_gallium_arsenide_wafer",
			"esoterra_core:silicon_carbide_boule", "esoterra_core:sawn_silicon_carbide_wafer")
			.addStoryBoard("energistics/crystals", EnergisticsScenes::crystals, NETWORKS);
		of(helper, join(PROCESSORS, MASKS), "esoterra_core:logic_wafer", "esoterra_core:calculation_wafer",
			"esoterra_core:engineering_wafer", "esoterra_core:logic_die", "esoterra_core:calculation_die",
			"esoterra_core:engineering_die", "esoterra_core:gallium_arsenide_boule", "esoterra_core:sawn_gallium_arsenide_wafer",
			"esoterra_core:silicon_carbide_boule", "esoterra_core:sawn_silicon_carbide_wafer")
			.addStoryBoard("energistics/processors", EnergisticsScenes::processors, NETWORKS);

		// a network, and what runs through it
		of(helper, CELLS, "esoterra_core:energy_acceptor", "drive", "terminal", "crafting_terminal", "storage_monitor",
			"fluix_glass_cable")
			.addStoryBoard("energistics/network", NetworkScenes::first, NETWORKS);
		of(helper, "esoterra_core:energy_acceptor", "vibration_chamber", "energy_level_emitter")
			.addStoryBoard("energistics/power", NetworkScenes::power, NETWORKS);
		of(helper, named(name -> name.endsWith("smart_cable") || name.endsWith("dense_cable")), "controller",
			"fluix_covered_cable", "fluix_glass_cable")
			.addStoryBoard("energistics/channels", NetworkScenes::channels, NETWORKS);
		of(helper, named(name -> name.endsWith("_cable")), "cable_anchor", "toggle_bus", "inverted_toggle_bus", "quartz_fiber",
			"facade")
			.addStoryBoard("energistics/cables", NetworkPartScenes::cables, NETWORKS);
		of(helper, "import_bus", "export_bus", "storage_bus", "basic_card", "advanced_card", "speed_card", "capacity_card",
			"inverter_card", "redstone_card", "fuzzy_card")
			.addStoryBoard("energistics/buses", NetworkScenes::buses, NETWORKS);
		of(helper, "storage_bus", "import_bus", "interface", "cable_interface", "quartz_fiber")
			.addStoryBoard("energistics/interfaces", NetworkPartScenes::interfaces, NETWORKS);
		of(helper, "level_emitter", "energy_level_emitter", "crafting_card")
			.addStoryBoard("energistics/emitter", NetworkPartScenes::emitter, NETWORKS);
		of(helper, "annihilation_plane", "formation_plane", "annihilation_core", "formation_core")
			.addStoryBoard("energistics/planes", NetworkPartScenes::planes, NETWORKS);

		// crafting
		of(helper, named(name -> name.endsWith("_crafting_storage")), "pattern_provider", "cable_pattern_provider",
			"molecular_assembler", "pattern_encoding_terminal", "blank_pattern", "crafting_unit", "crafting_accelerator",
			"crafting_monitor", "crafting_card", "crafting_pattern", "smithing_table_pattern", "stonecutting_pattern")
			.addStoryBoard("energistics/autocrafting", NetworkScenes::autocrafting, NETWORKS);
		of(helper, "pattern_provider", "cable_pattern_provider", "pattern_encoding_terminal", "blank_pattern",
			"processing_pattern")
			.addStoryBoard("energistics/patterns", NetworkPartScenes::patterns, NETWORKS);

		// what it keeps, and what shows it
		of(helper, join(CELLS, named(name -> name.startsWith("cell_component_"))), "chest", "drive", "cell_workbench",
			"item_cell_housing", "equal_distribution_card", "void_card", "inverter_card")
			.addStoryBoard("energistics/cells", NetworkStorageScenes::cells, NETWORKS);
		of(helper, "io_port", "storage_bus", "drive", "chest")
			.addStoryBoard("energistics/sorting", NetworkStorageScenes::sorting, NETWORKS);
		of(helper, "terminal", "crafting_terminal", "pattern_access_terminal", "pattern_encoding_terminal", "storage_monitor",
			"conversion_monitor", "view_cell", "monitor", "semi_dark_monitor", "dark_monitor")
			.addStoryBoard("energistics/terminals", NetworkStorageScenes::terminals, NETWORKS);
		of(helper, named(name -> name.startsWith("portable_item_cell_")), "wireless_access_point", "wireless_booster",
			"wireless_receiver", "wireless_terminal", "wireless_crafting_terminal", "energy_card")
			.addStoryBoard("energistics/wireless", NetworkStorageScenes::wireless, NETWORKS);

		// what reaches further
		of(helper, named(name -> name.endsWith("_p2p_tunnel")), "memory_card")
			.addStoryBoard("energistics/tunnel", NetworkScenes::tunnel, NETWORKS);
		of(helper, "condenser", "matter_ball", "singularity")
			.addStoryBoard("energistics/condenser", NetworkFarScenes::condenser, NETWORKS);
		of(helper, "quantum_ring", "quantum_link", "singularity", "quantum_entangled_singularity", "tiny_tnt")
			.addStoryBoard("energistics/bridge", NetworkScenes::bridge, NETWORKS);
		of(helper, "spatial_anchor").addStoryBoard("energistics/anchor", NetworkFarScenes::anchor, NETWORKS);
		of(helper, named(name -> name.startsWith("spatial_storage_cell_") || name.startsWith("spatial_cell_component_")),
			"spatial_pylon", "spatial_io_port", "flawless_budding_quartz")
			.addStoryBoard("energistics/spatial", NetworkFarScenes::spatial, NETWORKS);

		// what a player holds
		of(helper, named(name -> name.endsWith("_paint_ball")), "color_applicator", "matter_cannon", "matter_ball")
			.addStoryBoard("energistics/painting", NetworkToolScenes::painting, NETWORKS);
		of(helper, "certus_quartz_wrench", "nether_quartz_wrench", "network_tool", "memory_card", "entropy_manipulator")
			.addStoryBoard("energistics/tools", NetworkToolScenes::tools, NETWORKS);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.registerTag(NETWORKS)
			.addToIndex()
			.item(Energistics.block("controller"), true, false)
			.title("Storage Networks")
			.description("Applied Energistics, from a meteorite on the moon to a network that stores, sorts and crafts")
			.register();
		var tag = helper.addToTag(NETWORKS);
		for (String item : new String[] { "sky_stone_block", "certus_quartz_crystal", "flawless_budding_quartz", "charger",
			"logic_processor", "esoterra_core:energy_acceptor", "drive", "terminal", "fluix_glass_cable", "controller",
			"vibration_chamber", "cable_anchor", "storage_bus", "level_emitter", "annihilation_plane", "interface",
			"pattern_provider", "molecular_assembler", "chest", "cell_workbench", "io_port", "wireless_access_point",
			"me_p2p_tunnel", "condenser", "quantum_link", "spatial_anchor", "spatial_io_port", "color_applicator",
			"network_tool" })
			tag.add(id(item));
	}

	/** Scenes for these items, that mod's unless they say whose they are. */
	private static MultiSceneBuilder of(PonderSceneRegistrationHelper<ResourceLocation> helper, String... items) {
		return helper.forComponents(Arrays.stream(items).map(EnergisticsPonderPlugin::id).toArray(ResourceLocation[]::new));
	}

	private static MultiSceneBuilder of(PonderSceneRegistrationHelper<ResourceLocation> helper, String[] some, String... more) {
		return of(helper, join(some, more));
	}

	private static String[] join(String[] some, String[] more) {
		return Stream.concat(Arrays.stream(some), Arrays.stream(more)).distinct().toArray(String[]::new);
	}

	private static ResourceLocation id(String item) {
		return item.indexOf(':') < 0 ? Energistics.id(item) : new ResourceLocation(item);
	}

	/** Every item of that mod's with a name like this: its cables and paint balls come in {@code CableColours}' too. */
	private static String[] named(Predicate<String> name) {
		return BuiltInRegistries.ITEM.keySet().stream()
			.filter(id -> id.getNamespace().equals(Energistics.ID) && name.test(id.getPath())).sorted()
			.map(ResourceLocation::getPath).toArray(String[]::new);
	}
}
