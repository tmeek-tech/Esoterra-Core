package com.mcremix.ponder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.patryk3211.powergrid.collections.ModdedBlocks;
import org.patryk3211.powergrid.collections.ModdedItems;
import org.patryk3211.powergrid.ponder.PowerGridPonderTags;

import com.mcremix.McRemix;
import com.mcremix.electrolysis.VatMixerBlock;
import com.mcremix.flint.FlintTools;
import com.mcremix.fluids.Chemical;
import com.mcremix.kinetics.KineticFamilies;
import com.mcremix.kinetics.KineticMaterial;
import com.mcremix.kinetics.KineticPart;
import com.mcremix.kinetics.KineticVariant;
import com.mcremix.machines.MachineKind;
import com.mcremix.movers.MoverKind;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModHalogens;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModMachines;
import com.mcremix.registry.ModMovers;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModPlatinum;
import com.mcremix.registry.ModRefineryUses;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModPegmatites;
import com.mcremix.registry.ModRareEarthUses;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.registry.ModSilicon;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPileUses;
import com.mcremix.registry.ModUranium;
import com.mcremix.registry.ModUv;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.simibubi.create.infrastructure.ponder.scenes.ArmScenes;
import com.simibubi.create.infrastructure.ponder.scenes.BearingScenes;
import com.simibubi.create.infrastructure.ponder.scenes.ChainDriveScenes;
import com.simibubi.create.infrastructure.ponder.scenes.DeployerScenes;
import com.simibubi.create.infrastructure.ponder.scenes.FanScenes;
import com.simibubi.create.infrastructure.ponder.scenes.GantryScenes;
import com.simibubi.create.infrastructure.ponder.scenes.KineticsScenes;
import com.simibubi.create.infrastructure.ponder.scenes.MechanicalDrillScenes;
import com.simibubi.create.infrastructure.ponder.scenes.MechanicalSawScenes;
import com.simibubi.create.infrastructure.ponder.scenes.PistonScenes;
import com.simibubi.create.infrastructure.ponder.scenes.ProcessingScenes;
import com.simibubi.create.infrastructure.ponder.scenes.PulleyScenes;
import com.simibubi.create.infrastructure.ponder.scenes.SteamScenes;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;

public class ModPonderPlugin implements PonderPlugin {
	public static final ResourceLocation HEAT = McRemix.asResource("heat");
	public static final ResourceLocation MATERIALS = McRemix.asResource("kinetic_materials");

	@Override
	public String getModId() {
		return McRemix.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<ItemProviderEntry<?>> entries = helper.withKeyFunction(RegistryEntry::getId);

		entries.forComponents(ModBlocks.KILN)
			.addStoryBoard("kiln/intro", HeatScenes::kilnIntro, HEAT)
			.addStoryBoard("spark_plug/intro", SparkPlugScenes::intro, HEAT)
			.addStoryBoard("kiln/heat", HeatScenes::kilnHeat, HEAT)
			.addStoryBoard("bellows/intro", BellowsScenes::intro, HEAT)
			.addStoryBoard("kiln/bloom", HeatScenes::ironBloom, HEAT)
			.addStoryBoard("kiln/cementation", HeatScenes::cementation, HEAT)
			.addStoryBoard("kiln/boiler", BoilerScenes::kilnBoiler, HEAT)
			.addStoryBoard("beehive_oven/intro", OvenScenes::intro, HEAT);
		// the beehive oven (0.112.0): the heat above Hot, which a Furnace's own fire no longer reaches
		entries.forComponents(ModOven.OVEN_ITEM)
			.addStoryBoard("beehive_oven/intro", OvenScenes::intro, HEAT)
			.addStoryBoard("beehive_oven/coking", OvenScenes::coking, HEAT)
			.addStoryBoard("beehive_oven/basin", OvenScenes::basin, HEAT)
			.addStoryBoard("beehive_oven/hot_blast", OvenScenes::hotBlast, HEAT);
		// its Fire Bricks (0.113.0) show what they build
		entries.forComponents(ModOven.FIRE_BRICKS, ModOven.FIRE_BRICK)
			.addStoryBoard("beehive_oven/intro", OvenScenes::intro, HEAT);
		entries.forComponents(ModItems.COAL_COKE)
			.addStoryBoard("beehive_oven/coking", OvenScenes::coking, HEAT)
			.addStoryBoard("kiln/boiler", BoilerScenes::kilnBoiler, HEAT)
			.addStoryBoard("beehive_oven/basin", OvenScenes::basin, HEAT);
		// flint, knapped on stone into the tools that replace wood and stone (0.41.0)
		entries.forComponents(FlintTools.KNAPPED_FLINT, FlintTools.PICKAXE, FlintTools.HATCHET, FlintTools.SHOVEL,
				FlintTools.HOE, FlintTools.KNIFE)
			.addStoryBoard("flint/knapping", FlintScenes::knapping);
		helper.forComponents(BuiltInRegistries.ITEM.getKey(Items.FLINT))
			.addStoryBoard("flint/knapping", FlintScenes::knapping);
		// steam engines, tanks, basins and mixers lead to the kiln, an early heater that needs no blaze
		helper.forComponents(AllBlocks.STEAM_ENGINE.getId(), AllBlocks.FLUID_TANK.getId())
			.addStoryBoard("kiln/boiler", BoilerScenes::kilnBoiler, HEAT)
			.addStoryBoard("steam_engine/metals", SteamEngineScenes::metals);
		// every boiler metal has its own engine, set up as Create's is
		entries.forComponents(List.copyOf(ModFluidBlocks.engines()))
			.addStoryBoard("steam_engine/metals", SteamEngineScenes::metals, AllCreatePonderTags.KINETIC_SOURCES)
			.addStoryBoard(create("steam_engine"), SteamScenes::engine)
			.addStoryBoard("kiln/boiler", BoilerScenes::kilnBoiler, HEAT);
		entries.forComponents(List.copyOf(ModFluidBlocks.tanks()))
			.addStoryBoard("steam_engine/metals", SteamEngineScenes::metals);
		helper.forComponents(AllBlocks.BASIN.getId(), AllBlocks.MECHANICAL_MIXER.getId())
			.addStoryBoard("beehive_oven/basin", OvenScenes::basin, HEAT);
		entries.forComponents(ModBlocks.BELLOWS)
			.addStoryBoard("bellows/intro", BellowsScenes::intro, HEAT, AllCreatePonderTags.KINETIC_APPLIANCES);
		entries.forComponents(ModItems.IRON_BLOOM, ModItems.SLAG, ModItems.COAL_COKE)
			.addStoryBoard("kiln/bloom", HeatScenes::ironBloom, HEAT)
			.addStoryBoard("kiln/intro", HeatScenes::kilnIntro, HEAT)
			.addStoryBoard("beehive_oven/intro", OvenScenes::intro, HEAT);
		entries.forComponents(ModItems.CEMENTATION_PACK, ModItems.BLISTER_STEEL)
			.addStoryBoard("kiln/cementation", HeatScenes::cementation, HEAT);
		entries.forComponents(ModBlocks.STONE_ANVIL, ModBlocks.CHIPPED_STONE_ANVIL, ModBlocks.DAMAGED_STONE_ANVIL)
			.addStoryBoard("kiln/bloom", HeatScenes::ironBloom, HEAT);
		entries.forComponents(ModBlocks.CRUCIBLE, ModBlocks.SAND_INGOT_MOLD, ModBlocks.SAND_BLOCK_MOLD)
			.addStoryBoard("crucible/intro", CrucibleScenes::intro, HEAT, AllCreatePonderTags.KINETIC_APPLIANCES);
		// (0.121.0) the Cupel, for itself, the silver it leaves, its bone ash and what it is once spent
		entries.forComponents(ModOldMetals.CUPEL, ModOldMetals.SILVER_INGOT, ModOldMetals.SILVER_NUGGET,
				ModOldMetals.BONE_ASH, ModOldMetals.SPENT_CUPEL)
			.addStoryBoard("cupel/cupel", CupelScenes::cupel, HEAT);
		// (0.122.0) sacrificial anodes, magnesium and zinc, keeping the wet iron joined to them bright
		entries.forComponents(ModEarths.MAGNESIUM_ANODE, ModEarths.ZINC_ANODE)
			.addStoryBoard("anode/intro", AnodeScenes::intro);
		// (0.123.0) iodine, caught as it sublimes off a heated basin by a coil condenser on the basin's side
		entries.forComponents(ModHalogens.IODINE, ModFluids.chemical(Chemical.KELP_LIQUOR).bucket(),
				ModBlocks.COIL_CONDENSER)
			.addStoryBoard("iodine/intro", IodineScenes::intro);
		// (0.124.0) the Thermite Crucible, for itself, the thermite it burns, the ribbon that lights it and the button left
		entries.forComponents(ModRefinery.THERMITE_CRUCIBLE, ModRefinery.VANADIUM_THERMITE, ModRefinery.MAGNESIUM_RIBBON,
				ModRefinery.VANADIUM_BUTTON)
			.addStoryBoard("thermite/intro", ThermiteScenes::intro, HEAT);
		// (0.125.0) the vanadium flow battery: the Flow Cell, and the electrolyte its tanks hold
		ItemProviderEntry<?> electrolyte = ModFluids.chemical(Chemical.VANADIUM_ELECTROLYTE).bucket();
		entries.forComponents(ModRefineryUses.FLOW_CELL, electrolyte)
			.addStoryBoard("flow_battery/intro", FlowBatteryScenes::intro, PowerGridPonderTags.ELECTRIC_DEVICES);
		// (0.126.0) the platinum metals' uses: the thermocouple, for itself and its wires, and the palladium membrane,
		// for itself and the foil that makes and mends it
		entries.forComponents(ModPlatinum.THERMOCOUPLE, ModPlatinum.PLATINUM_WIRE, ModPlatinum.PLATINUM_RHODIUM_WIRE)
			.addStoryBoard("thermocouple/intro", ThermocoupleScenes::intro, HEAT, AllCreatePonderTags.REDSTONE);
		entries.forComponents(ModPlatinum.PALLADIUM_MEMBRANE, ModPlatinum.PALLADIUM_FOIL)
			.addStoryBoard("membrane/intro", MembraneScenes::intro, HEAT, AllCreatePonderTags.FLUIDS);
		// (0.127.0) the hard metals' uses: the heat ladder of electric heaters, shown on the nichrome and tungsten ones
		// and their elements, and on Power Grid's own heater, which this mod holds to Hot; and the Sintering Clamp, for
		// itself and the pressed bars it sinters
		entries.forComponents(ModHardMetals.NICHROME_HEATER, ModHardMetals.TUNGSTEN_HEATER, ModHardMetals.NICHROME_COIL,
				ModHardMetals.TUNGSTEN_FILAMENT, ModdedBlocks.BASIN_HEATER)
			.addStoryBoard("element_heater/intro", HeaterScenes::intro, HEAT, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModHardMetals.SINTERING_CLAMP, ModHardMetals.PRESSED_MOLYBDENUM_BAR,
				ModHardMetals.PRESSED_TUNGSTEN_BAR, ModRareEarths.PRESSED_TANTALUM_BAR)
			.addStoryBoard("sintering_clamp/intro", SinteringScenes::intro, PowerGridPonderTags.ELECTRIC_DEVICES);
		// (0.129.0) the separation bank, for its cell, its extractant and the two liquors that need the longest banks;
		// the thermite crucible for the charges that make the rare earths' buttons
		entries.forComponents(ModRareEarths.SEPARATION_CELL, ModFluids.chemical(Chemical.EXTRACTANT).bucket(),
				ModFluids.chemical(Chemical.LIGHT_RARE_EARTH_LIQUOR).bucket(),
				ModFluids.chemical(Chemical.HEAVY_RARE_EARTH_LIQUOR).bucket())
			.addStoryBoard("separation_cell/intro", SeparationScenes::intro, AllCreatePonderTags.FLUIDS,
				AllCreatePonderTags.KINETIC_APPLIANCES);
		entries.forComponents(ModRareEarths.NIOBIUM_THERMITE)
			.addStoryBoard("thermite/intro", ThermiteScenes::intro, HEAT);
		// (0.130.0) what the rare earths are for: field magnets round a generator's rotors, and the pressed magnets the
		// Sintering Clamp makes them of; superconducting cable and its terminations; the Gas Lamp and its mantle
		entries.forComponents(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET, ModRareEarthUses.NEODYMIUM_DYSPROSIUM_FIELD_MAGNET,
				ModRareEarthUses.SAMARIUM_COBALT_FIELD_MAGNET)
			.addStoryBoard("field_magnet/intro", FieldMagnetScenes::intro, PowerGridPonderTags.GENERATOR_ASSEMBLY);
		entries.forComponents(ModRareEarthUses.PRESSED_NEODYMIUM_MAGNET, ModRareEarthUses.PRESSED_NEODYMIUM_DYSPROSIUM_MAGNET,
				ModRareEarthUses.PRESSED_SAMARIUM_COBALT_MAGNET)
			.addStoryBoard("sintering_clamp/intro", SinteringScenes::intro, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModRareEarthUses.SUPERCONDUCTING_CABLE, ModRareEarthUses.CABLE_TERMINATION)
			.addStoryBoard("superconducting_cable/intro", SuperconductorScenes::intro,
				PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModRareEarthUses.GAS_LAMP, ModRareEarthUses.GAS_MANTLE)
			.addStoryBoard("gas_lamp/intro", GasLampScenes::intro, AllCreatePonderTags.DECORATION,
				AllCreatePonderTags.FLUIDS);
		for (String element : ModRareEarths.CALCIUM_REDUCED)
			helper.forComponents(McRemix.asResource(element + "_charge"))
				.addStoryBoard("thermite/intro", ThermiteScenes::intro, HEAT);
		// (0.131.0) radiation: the Radiation Counter reading it, lead stopping it, the Lead Pig holding it; and the
		// calcium-reduced buttons of protactinium and actinium, fired in the Thermite Crucible like the rare earths'
		entries.forComponents(ModUranium.RADIATION_COUNTER, ModUranium.LEAD_PIG)
			.addStoryBoard("radiation_counter/intro", RadiationScenes::intro, AllCreatePonderTags.REDSTONE);
		entries.forComponents(ModUranium.PROTACTINIUM_CHARGE, ModUranium.ACTINIUM_CHARGE)
			.addStoryBoard("thermite/intro", ThermiteScenes::intro, HEAT);
		// (0.158.0) the UV Lamp, and the minerals only it finds
		entries.forComponents(ModUv.UV_LAMP, ModUv.AUTUNITE_CRUST, ModUv.AUTUNITE, ModUv.SCHEELITE, ModUv.POWELLITE,
				ModUv.WILLEMITE)
			.addStoryBoard("uv_lamp/intro", UvScenes::intro, AllCreatePonderTags.REDSTONE);
		// (0.132.0) the graphite pile: built, fed, started, held back and boiling, and a fire put out (0.139.0: built five
		// a side, and a bigger one held back by its rods, a scene of its own); and the charges of
		// stage 10's metals, fired in the Thermite Crucible as the rare earths' are
		entries.forComponents(ModPile.FUEL_CHANNEL, ModPile.GRAPHITE_BLOCK, ModPile.FUEL_SLUG, ModPile.ZIRCONIUM_FUEL_SLUG,
				ModPile.RADIUM_BERYLLIUM_SOURCE, ModPile.AMERICIUM_BERYLLIUM_SOURCE, ModPile.CALIFORNIUM_SOURCE,
				ModPile.BORON_CARBIDE_CONTROL_ROD, ModPile.CADMIUM_CONTROL_ROD, ModPile.SILVER_INDIUM_CADMIUM_CONTROL_ROD,
				ModPile.HAFNIUM_CONTROL_ROD)
			.addStoryBoard("fuel_channel/intro", PileScenes::intro, HEAT)
			.addStoryBoard("fuel_channel/rods", PileScenes::rods, HEAT)
			.addStoryBoard("fuel_channel/fire", PileScenes::fire, HEAT);
		entries.forComponents(ModPile.BURNT_FUEL_SLUG)
			.addStoryBoard("fuel_channel/fire", PileScenes::fire, HEAT);
		entries.forComponents(ModPile.NEPTUNIUM_CHARGE, ModPile.PLUTONIUM_CHARGE, ModPile.AMERICIUM_CHARGE,
				ModPile.CURIUM_CHARGE, ModPile.PROMETHIUM_CHARGE, ModPile.BERKELIUM_CHARGE, ModPile.CALIFORNIUM_CHARGE)
			.addStoryBoard("thermite/intro", ThermiteScenes::intro, HEAT);
		// (0.133.0) the pile's use: the polonium heater (the Radioisotope Generator's scene went with it in 0.139.0)
		entries.forComponents(ModPileUses.POLONIUM_HEATER)
			.addStoryBoard("polonium_heater/intro", PoloniumHeaterScenes::heater, HEAT);
		// (0.134.0; its parts since 0.135.0) the accelerator: a cyclotron's parts built round its magnet, its beamline
		// to the target station, a superconducting one kept cold by liquid helium, and the Atom Trap
		entries.forComponents(ModAccelerator.CYCLOTRON_ITEM, ModAccelerator.RF_CAVITY_ITEM,
				ModAccelerator.ION_INJECTOR_ITEM, ModAccelerator.RF_AMPLIFIER, ModAccelerator.ION_SOURCE,
				ModAccelerator.DEE_CHAMBER, ModAccelerator.COPPER_MAGNET_COIL, ModAccelerator.TURBOMOLECULAR_PUMP)
			.addStoryBoard("cyclotron/intro", AcceleratorScenes::cyclotron, PowerGridPonderTags.ELECTRIC_DEVICES)
			.addStoryBoard("cyclotron/beamline", AcceleratorScenes::beamline)
			.addStoryBoard("cyclotron/helium", AcceleratorScenes::helium, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModAccelerator.TARGET_STATION_ITEM, ModAccelerator.TARGET_CHAMBER,
				ModAccelerator.BEAM_PIPE, ModAccelerator.QUADRUPOLE_MAGNET, ModAccelerator.BENDING_MAGNET,
				ModAccelerator.TARGET_WHEEL)
			.addStoryBoard("cyclotron/beamline", AcceleratorScenes::beamline)
			.addStoryBoard("cyclotron/intro", AcceleratorScenes::cyclotron, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModAccelerator.SUPERCONDUCTING_CYCLOTRON_ITEM, ModAccelerator.SUPERCONDUCTING_MAGNET_COIL,
				ModFluids.chemical(Chemical.LIQUID_HELIUM).bucket())
			.addStoryBoard("cyclotron/helium", AcceleratorScenes::helium, PowerGridPonderTags.ELECTRIC_DEVICES)
			.addStoryBoard("cyclotron/intro", AcceleratorScenes::cyclotron, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModAccelerator.ATOM_TRAP)
			.addStoryBoard("atom_trap/intro", AcceleratorScenes::trap);
		entries.forComponents(ModAccelerator.TRAPS.values().toArray(ItemProviderEntry[]::new))
			.addStoryBoard("atom_trap/intro", AcceleratorScenes::trap);
		ItemProviderEntry<?> tar = ModFluids.chemical(Chemical.COAL_TAR).bucket();
		ItemProviderEntry<?> spirit = ModFluids.chemical(Chemical.WOOD_SPIRIT).bucket();
		entries.forComponents(ModBlocks.KILN, tar, spirit)
			.addStoryBoard("kiln/byproducts", TarScenes::byproducts, HEAT);
		entries.forComponents(ModItems.BAKELITE, ModFluids.chemical(Chemical.PHENOL).bucket(),
				ModFluids.chemical(Chemical.FORMALDEHYDE).bucket())
			.addStoryBoard("kiln/bakelite", TarScenes::bakelite);
		// the glass lab
		entries.forComponents(ModBlocks.ROUND_FLASK, ModBlocks.GLASS_COLUMN, ModBlocks.STILL_HEAD,
			ModBlocks.COIL_CONDENSER, ModBlocks.COW_RECEIVER, tar, spirit)
			.addStoryBoard("lab/still", LabScenes::still, HEAT);
		entries.forComponents(ModBlocks.HOT_TUBE, ModBlocks.SETTLING_FLASK, ModBlocks.SEPARATING_FUNNEL,
			ModBlocks.ROUND_FLASK, ModBlocks.COIL_CONDENSER)
			.addStoryBoard("lab/bench", LabScenes::bench, HEAT);
		entries.forComponents(ModBlocks.LAB_BENCH, ModBlocks.ROUND_FLASK, ModItems.FLASK)
			.addStoryBoard("lab/benches", LabScenes::benches);
		entries.forComponents(ModBlocks.HEAT_SINK)
			.addStoryBoard("heat_sink/intro", HeatSinkScenes::intro, HEAT)
			.addStoryBoard("friction_heat/intro", FrictionHeatScenes::intro, HEAT);
		// water coolers and radiators, and what goes round them
		entries.forComponents(ModBlocks.WATER_COOLER)
			.addStoryBoard("water_cooling/intro", WaterCoolingScenes::intro, HEAT)
			.addStoryBoard("friction_heat/intro", FrictionHeatScenes::intro, HEAT);
		entries.forComponents(ModBlocks.RADIATOR)
			.addStoryBoard("water_cooling/intro", WaterCoolingScenes::intro, HEAT);
		entries.forComponents(ModFluids.chemical(Chemical.WARM_WATER).bucket(),
				ModFluids.chemical(Chemical.COLD_WATER).bucket(), ModFluids.chemical(Chemical.COOLANT).bucket(),
				ModFluids.chemical(Chemical.HOT_COOLANT).bucket(), ModFluids.chemical(Chemical.ETHYLENE_GLYCOL).bucket())
			.addStoryBoard("water_cooling/intro", WaterCoolingScenes::intro);
		// what heats up as it turns: aluminium and titanium casings and machines (the parts are in the loop below)
		List<ItemProviderEntry<?>> heating = new ArrayList<>();
		List<ItemProviderEntry<?>> titanium = new ArrayList<>();
		heating.add(ModBlocks.ALUMINIUM_CASING);
		titanium.add(ModBlocks.TITANIUM_CASING);
		for (MachineKind kind : MachineKind.values()) {
			if (!kind.tiered())
				continue;
			heating.add(ModMachines.get(kind, KineticMaterial.ALUMINIUM));
			titanium.add(ModMachines.get(kind, KineticMaterial.TITANIUM));
		}
		titanium.add(ModBlocks.TITANIUM_PRESSURIZER);
		heating.addAll(titanium);
		entries.forComponents(heating)
			.addStoryBoard("friction_heat/intro", FrictionHeatScenes::intro, HEAT);
		// titanium's colours, burning and cooling, and the plating that takes the same colours
		for (WeatherState tint : WeatherState.values())
			titanium.add(ModBlocks.titaniumPlating(tint));
		titanium.add(ModItems.TITANIUM_INGOT);
		titanium.add(ModItems.TITANIUM_DIOXIDE);
		entries.forComponents(titanium)
			.addStoryBoard("titanium/heat", TitaniumScenes::heat, HEAT, MATERIALS);
		entries.forComponents(ModBlocks.ARC_FURNACE_ITEM, ModItems.TITANIUM_SPONGE, ModItems.TITANIUM_INGOT)
			.addStoryBoard("arc_furnace/intro", TitaniumScenes::arcFurnace, HEAT, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModBlocks.ELECTROLYSER, ModItems.CARBON_ELECTRODE)
			.addStoryBoard("electrolysis/basin", ElectrolysisScenes::basin, PowerGridPonderTags.ELECTRIC_DEVICES)
			.addStoryBoard("electrolysis/vat", ElectrolysisScenes::vat, PowerGridPonderTags.ELECTRIC_DEVICES);
		entries.forComponents(ModPowerGrid.SODIUM_SULFUR_BATTERY, ModPowerGrid.BETA_ALUMINA_TUBE)
			.addStoryBoard("sodium_sulfur_battery/intro", BatteryScenes::sodiumSulfur, HEAT,
				PowerGridPonderTags.ELECTRIC_DEVICES);
		// the lithium battery (0.128.0): its overcharge and runaway
		entries.forComponents(ModPegmatites.LITHIUM_BATTERY)
			.addStoryBoard("lithium_battery/intro", BatteryScenes::lithium, HEAT, PowerGridPonderTags.ELECTRIC_DEVICES);
		ItemProviderEntry<?> saltWater = ModFluids.chemical(Chemical.SALT_WATER).bucket();
		ItemProviderEntry<?> liquor = ModFluids.chemical(Chemical.BAUXITE_LIQUOR).bucket();
		entries.forComponents(saltWater, ModItems.ALUMINA)
			.addStoryBoard("electrolysis/basin", ElectrolysisScenes::basin)
			.addStoryBoard("electrolysis/vat", ElectrolysisScenes::vat);
		entries.forComponents(liquor, ModItems.ALUMINIUM_HYDROXIDE)
			.addStoryBoard("electrolysis/vat", ElectrolysisScenes::vat);
		// the Steel Furnace is a Furnace cased in steel, burning piped fuel and working fluids
		ItemProviderEntry<?> ethanol = ModFluids.chemical(Chemical.ETHANOL).bucket();
		ItemProviderEntry<?> dichloride = ModFluids.chemical(Chemical.ETHYLENE_DICHLORIDE).bucket();
		// the blast furnace (0.53.0): its sections, the stoves that heat its blast and the converter that makes steel
		entries.forComponents(ModBlastFurnace.HEARTH_ITEM, ModBlastFurnace.BOSH_ITEM, ModBlastFurnace.STACK_ITEM,
				ModBlastFurnace.TOP_ITEM, ModItems.PIG_IRON)
			.addStoryBoard("blast_furnace/intro", BlastFurnaceScenes::intro, HEAT)
			.addStoryBoard("blast_furnace/stove", BlastFurnaceScenes::stove, HEAT)
			.addStoryBoard("blast_furnace/converter", BlastFurnaceScenes::converter, HEAT);
		// the stove's other trades (0.142.0): hot blast for a Beehive Oven, and cracking gas into carbon black
		entries.forComponents(ModBlastFurnace.STOVE_ITEM)
			.addStoryBoard("blast_furnace/stove", BlastFurnaceScenes::stove, HEAT)
			.addStoryBoard("beehive_oven/hot_blast", OvenScenes::hotBlast, HEAT)
			.addStoryBoard("blast_furnace/thermal_black", BlastFurnaceScenes::thermalBlack, HEAT);
		entries.forComponents(ModItems.CARBON_BLACK)
			.addStoryBoard("blast_furnace/thermal_black", BlastFurnaceScenes::thermalBlack, HEAT);
		entries.forComponents(ModBlastFurnace.CONVERTER)
			.addStoryBoard("blast_furnace/converter", BlastFurnaceScenes::converter, HEAT,
				AllCreatePonderTags.KINETIC_APPLIANCES);
		entries.forComponents(ModBlocks.STEEL_FURNACE)
			.addStoryBoard("steel_furnace/intro", SteelFurnaceScenes::intro, HEAT)
			.addStoryBoard("spark_plug/intro", SparkPlugScenes::intro, HEAT);
		entries.forComponents(ModBlocks.STEEL_CASING, ModItems.ALUMINA, tar, spirit, ethanol, dichloride)
			.addStoryBoard("steel_furnace/intro", SteelFurnaceScenes::intro, HEAT);
		entries.forComponents(ModBlocks.SPARK_PLUG)
			.addStoryBoard("spark_plug/intro", SparkPlugScenes::intro, HEAT, PowerGridPonderTags.ELECTRIC_DEVICES);
		// a mixer used on a vat's side goes on as its vat form, which has no item of its own
		ItemProviderEntry<?> ferric = ModFluids.chemical(Chemical.FERRIC_CHLORIDE).bucket();
		entries.forComponents(ferric, dichloride)
			.addStoryBoard("vat/mixer", VatMixerScenes::intro);
		helper.forComponents(AllBlocks.FLUID_TANK.getId())
			.addStoryBoard("vat/mixer", VatMixerScenes::intro);
		var vats = ModFluidBlocks.tanks().stream().filter(t -> VatMixerBlock.Kind.stirred(t.getDefaultState()));
		entries.forComponents(vats.toList())
			.addStoryBoard("vat/mixer", VatMixerScenes::intro);
		entries.forComponents(ModBlocks.PRESSURIZER, ModBlocks.TITANIUM_PRESSURIZER)
			.addStoryBoard("pressurizer/intro", PressurizerScenes::intro, AllCreatePonderTags.KINETIC_APPLIANCES);
		// the Crystal Puller (0.116.0), and what goes into it and comes out
		entries.forComponents(ModSilicon.CRYSTAL_PULLER)
			.addStoryBoard("silicon/crystal_puller", SiliconScenes::crystalPuller, HEAT,
				AllCreatePonderTags.KINETIC_APPLIANCES);
		entries.forComponents(ModSilicon.P_TYPE_BOULE, ModSilicon.N_TYPE_BOULE, ModSilicon.QUARTZ_CRUCIBLE,
			ModSilicon.BORON_OXIDE, ModSilicon.RED_PHOSPHORUS)
			.addStoryBoard("silicon/crystal_puller", SiliconScenes::crystalPuller);
		// germanium is pulled in the same machine (0.125.0), at Hot, out of a carbon crucible under hydrogen
		entries.forComponents(ModRefineryUses.P_TYPE_GERMANIUM_BOULE, ModRefineryUses.N_TYPE_GERMANIUM_BOULE,
			ModRefineryUses.CARBON_CRUCIBLE)
			.addStoryBoard("silicon/crystal_puller", SiliconScenes::crystalPuller);
		entries.forComponents(ModItems.POLYETHYLENE_PELLETS, ModItems.PVC_RESIN)
			.addStoryBoard("pressurizer/intro", PressurizerScenes::intro);
		// turned the other way it seals Power Grid's bulbs and tubes in a vacuum, on the same stage (0.37.0)
		entries.forComponents(ModBlocks.PRESSURIZER, ModBlocks.TITANIUM_PRESSURIZER, ModdedItems.LIGHT_BULB,
			ModdedItems.LV_LIGHT_BULB, ModdedItems.GROWTH_LAMP, ModdedItems.NEON_BULB, ModdedItems.TRIODE,
			ModdedItems.PENTODE, ModdedItems.THYRATRON, ModdedItems.BARRETTER_TUBE, ModdedItems.REGULATOR_TUBE,
			ModdedBlocks.CRT)
			.addStoryBoard("pressurizer/intro", PressurizerScenes::vacuum);
		// a vat is tanks on a layer of scaffolding, and a basin can take an Electrolyser
		helper.forComponents(AllBlocks.FLUID_TANK.getId(), AllBlocks.ANDESITE_SCAFFOLD.getId())
			.addStoryBoard("electrolysis/vat", ElectrolysisScenes::vat);
		helper.forComponents(AllBlocks.BASIN.getId())
			.addStoryBoard("electrolysis/basin", ElectrolysisScenes::basin);

		// every tier of a machine is Create's machine in another casing, so Create's scenes follow ours (registered by
		// us, they read their text from our lang file); Create's drill and saw take bits and blades as ours do. The
		// crafter comes in brass alone, so it keeps Create's scenes and nothing more
		for (MachineKind kind : MachineKind.values()) {
			if (!kind.tiered())
				continue;
			var tiers = entries.forComponents(List.of(ModMachines.of(kind)))
				.addStoryBoard("machines/tiers", MachineScenes::tiers, MATERIALS);
			createScenes(kind, machineScenes(kind, tiers));
			// Create's own machine is the andesite (or brass) one
			helper.forComponents(kind.createEntry().getId())
				.addStoryBoard("machines/tiers", MachineScenes::tiers, MATERIALS);
		}
		// and copper, iron, steel and aluminium mixers fit vats of their own metal
		var vatMixers = Arrays.stream(VatMixerBlock.Kind.values()).filter(kind -> kind.mixer != null)
			.map(kind -> ModMachines.get(MachineKind.MIXER, kind.mixer)).toList();
		entries.forComponents(vatMixers).addStoryBoard("vat/mixer", VatMixerScenes::intro);
		machineScenes(MachineKind.DRILL, helper.forComponents(AllBlocks.MECHANICAL_DRILL.getId()));
		machineScenes(MachineKind.SAW, helper.forComponents(AllBlocks.MECHANICAL_SAW.getId()));
		machineScenes(MachineKind.DRILL, entries.forComponents(ModItems.DRILL_BITS.values()));
		machineScenes(MachineKind.SAW, entries.forComponents(ModItems.SAW_BLADES.values()));
		// and every wood's movers are Create's in that wood, so Create's scenes follow them as Create registers its own
		var pistons = List.of(ModMovers.of(MoverKind.PISTON, MoverKind.STICKY_PISTON));
		entries.forComponents(pistons)
			.addStoryBoard(create("mechanical_piston/anchor"), PistonScenes::movement,
				AllCreatePonderTags.KINETIC_APPLIANCES, AllCreatePonderTags.MOVEMENT_ANCHOR);
		entries.forComponents(List.of(ModMovers.of(MoverKind.PISTON, MoverKind.STICKY_PISTON, MoverKind.POLE)))
			.addStoryBoard(create("mechanical_piston/piston_pole"), PistonScenes::poles);
		entries.forComponents(pistons)
			.addStoryBoard(create("mechanical_piston/modes"), PistonScenes::movementModes);
		entries.forComponents(List.of(ModMovers.of(MoverKind.ROPE_PULLEY)))
			.addStoryBoard(create("rope_pulley/anchor"), PulleyScenes::movement, AllCreatePonderTags.KINETIC_APPLIANCES,
				AllCreatePonderTags.MOVEMENT_ANCHOR)
			.addStoryBoard(create("rope_pulley/modes"), PulleyScenes::movementModes)
			.addStoryBoard(create("rope_pulley/multi_rope"), PulleyScenes::multiRope)
			.addStoryBoard(create("rope_pulley/attachment"), PulleyScenes::attachment);
		entries.forComponents(List.of(ModMovers.of(MoverKind.BEARING)))
			.addStoryBoard(create("mechanical_bearing/anchor"), BearingScenes::mechanicalBearing,
				AllCreatePonderTags.KINETIC_APPLIANCES, AllCreatePonderTags.MOVEMENT_ANCHOR)
			.addStoryBoard(create("mechanical_bearing/modes"), BearingScenes::bearingModes)
			.addStoryBoard(create("mechanical_bearing/stabilized"), BearingScenes::stabilizedBearings,
				AllCreatePonderTags.CONTRAPTION_ACTOR);
		entries.forComponents(List.of(ModMovers.of(MoverKind.GANTRY_SHAFT)))
			.addStoryBoard(create("gantry/intro"), GantryScenes::introForShaft, AllCreatePonderTags.KINETIC_APPLIANCES,
				AllCreatePonderTags.MOVEMENT_ANCHOR);
		entries.forComponents(List.of(ModMovers.of(MoverKind.GANTRY_CARRIAGE)))
			.addStoryBoard(create("gantry/intro"), GantryScenes::introForPinion, AllCreatePonderTags.KINETIC_APPLIANCES,
				AllCreatePonderTags.MOVEMENT_ANCHOR);
		entries.forComponents(List.of(ModMovers.of(MoverKind.GANTRY_SHAFT, MoverKind.GANTRY_CARRIAGE)))
			.addStoryBoard(create("gantry/redstone"), GantryScenes::redstone)
			.addStoryBoard(create("gantry/direction"), GantryScenes::direction)
			.addStoryBoard(create("gantry/subgantry"), GantryScenes::subgantry);

		for (KineticVariant v : KineticFamilies.variants()) {
			var components = helper.forComponents(KineticFamilies.get(v.name()).getId());
			// aluminium and titanium brackets, gearboxes, clutches, gearshifts and chain drives heat up as they turn
			boolean heats = v.material() == KineticMaterial.ALUMINIUM || v.material() == KineticMaterial.TITANIUM;
			if (heats && !v.part().bare())
				components.addStoryBoard("friction_heat/intro", FrictionHeatScenes::intro, HEAT);
			if (v.material() == KineticMaterial.TITANIUM)
				components.addStoryBoard("titanium/heat", TitaniumScenes::heat, HEAT);
			if (v.part() == KineticPart.BRACKET) {
				components.addStoryBoard("kinetics/brackets", FrictionPointScenes::brackets, MATERIALS)
					.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
				if (v.material() == KineticMaterial.WOOD)
					components.addStoryBoard("kinetics/woods", KineticScenes::woods, MATERIALS);
				continue;
			}
			if (v.part().bare())
				components.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
			if (v.part() == KineticPart.GEARBOX)
				components.addStoryBoard("kinetics/gearboxes", KineticScenes::gearboxes, MATERIALS);
			// Create's own scenes show what a clutch and a gearshift do; ours, what the materials change
			if (v.part() == KineticPart.CLUTCH)
				components.addStoryBoard("kinetics/clutches", KineticScenes::clutches, MATERIALS)
					.addStoryBoard(create("clutch"), KineticsScenes::clutch);
			if (v.part() == KineticPart.GEARSHIFT)
				components.addStoryBoard("kinetics/clutches", KineticScenes::clutches, MATERIALS)
					.addStoryBoard(create("gearshift"), KineticsScenes::gearshift);
			// and Create's scenes show how a row of chain drives works and what a chain gearshift does to it
			if (v.part() == KineticPart.CHAIN_DRIVE)
				components.addStoryBoard("kinetics/chain_drives", KineticScenes::chainDrives, MATERIALS)
					.addStoryBoard(create("chain_drive/relay"), ChainDriveScenes::chainDriveAsRelay)
					.addStoryBoard(create("chain_drive/gearshift"), ChainDriveScenes::adjustableChainGearshift);
			if (v.part() == KineticPart.CHAIN_GEARSHIFT)
				components.addStoryBoard("kinetics/chain_drives", KineticScenes::chainDrives, MATERIALS)
					.addStoryBoard(create("chain_drive/gearshift"), ChainDriveScenes::adjustableChainGearshift);
			if (v.material() == KineticMaterial.STEEL)
				components.addStoryBoard("kinetics/steel", KineticScenes::steel, MATERIALS);
			if (v.material() == KineticMaterial.WOOD)
				components.addStoryBoard("kinetics/woods", KineticScenes::woods, MATERIALS)
					.addStoryBoard("kinetics/wood_fuse", FrictionPointScenes::woodFuse, MATERIALS);
			components.addStoryBoard("kinetics/tiers", KineticScenes::tiers, MATERIALS);
			if (v.part().bare())
				components.addStoryBoard("kinetics/brackets", FrictionPointScenes::brackets, MATERIALS)
					.addStoryBoard("kinetics/encasing", FrictionPointScenes::encasing, MATERIALS);
			else
				components.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
		}
		// every casing a part can go in
		entries.forComponents(ModBlocks.IRON_CASING, ModBlocks.STEEL_CASING, ModBlocks.ALUMINIUM_CASING,
				ModBlocks.TITANIUM_CASING)
			.addStoryBoard("kinetics/encasing", FrictionPointScenes::encasing, MATERIALS);
		helper.forComponents(AllBlocks.ANDESITE_CASING.getId(), AllBlocks.BRASS_CASING.getId(),
				AllBlocks.COPPER_CASING.getId())
			.addStoryBoard("kinetics/encasing", FrictionPointScenes::encasing, MATERIALS);
		// Create's speed controller holds the cog on top of it
		helper.forComponents(AllBlocks.ROTATION_SPEED_CONTROLLER.getId())
			.addStoryBoard("kinetics/speed_controller", FrictionPointScenes::speedController, MATERIALS);
		// Create's brackets are andesite and wooden ones
		helper.forComponents(AllBlocks.METAL_BRACKET.getId(), AllBlocks.WOODEN_BRACKET.getId())
			.addStoryBoard("kinetics/brackets", FrictionPointScenes::brackets, MATERIALS)
			.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
		entries.forComponents(ModBlocks.STEEL_CASING, ModItems.STEEL_INGOT, ModItems.STEEL_SHEET)
			.addStoryBoard("kinetics/steel", KineticScenes::steel, MATERIALS);
		helper.forComponents(AllBlocks.SHAFT.getId(), AllBlocks.COGWHEEL.getId(), AllBlocks.LARGE_COGWHEEL.getId())
			.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS)
			.addStoryBoard("kinetics/tiers", KineticScenes::tiers, MATERIALS)
			.addStoryBoard("kinetics/brackets", FrictionPointScenes::brackets, MATERIALS)
			.addStoryBoard("kinetics/encasing", FrictionPointScenes::encasing, MATERIALS);
		// Create's gearbox is the andesite member of the gearbox family, and now has the andesite top speed
		helper.forComponents(AllBlocks.GEARBOX.getId(), AllItems.VERTICAL_GEARBOX.getId())
			.addStoryBoard("kinetics/gearboxes", KineticScenes::gearboxes, MATERIALS)
			.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
		// so are its clutch and gearshift
		helper.forComponents(AllBlocks.CLUTCH.getId(), AllBlocks.GEARSHIFT.getId())
			.addStoryBoard("kinetics/clutches", KineticScenes::clutches, MATERIALS)
			.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
		// and its chain drive and chain gearshift
		helper.forComponents(AllBlocks.ENCASED_CHAIN_DRIVE.getId(), AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT.getId())
			.addStoryBoard("kinetics/chain_drives", KineticScenes::chainDrives, MATERIALS)
			.addStoryBoard("kinetics/friction_points", FrictionPointScenes::frictionPoints, MATERIALS);
	}

	private static ResourceLocation create(String schematic) {
		return new ResourceLocation("create", schematic);
	}

	/** Our scenes for a kind of machine, whichever material it is made of. */
	private static MultiSceneBuilder machineScenes(MachineKind kind, MultiSceneBuilder scenes) {
		return switch (kind) {
			case DRILL -> scenes.addStoryBoard("drills/bits", DrillScenes::bits, AllCreatePonderTags.KINETIC_APPLIANCES);
			case SAW -> scenes.addStoryBoard("saws/blades", SawScenes::blades, AllCreatePonderTags.KINETIC_APPLIANCES);
			default -> scenes;
		};
	}

	/** Create's own scenes for a kind of machine, as Create registers them for its machine. */
	private static void createScenes(MachineKind kind, MultiSceneBuilder scenes) {
		switch (kind) {
			case PRESS -> scenes.addStoryBoard(create("mechanical_press/pressing"), ProcessingScenes::pressing)
				.addStoryBoard(create("mechanical_press/compacting"), ProcessingScenes::compacting);
			case MIXER -> scenes.addStoryBoard(create("mechanical_mixer/mixing"), ProcessingScenes::mixing);
			case MILLSTONE -> scenes.addStoryBoard(create("millstone"), ProcessingScenes::millstone);
			case FAN -> scenes.addStoryBoard(create("fan/direction"), FanScenes::direction)
				.addStoryBoard(create("fan/processing"), FanScenes::processing);
			case SAW -> scenes.addStoryBoard(create("mechanical_saw/processing"), MechanicalSawScenes::processing)
				.addStoryBoard(create("mechanical_saw/breaker"), MechanicalSawScenes::treeCutting)
				.addStoryBoard(create("mechanical_saw/contraption"), MechanicalSawScenes::contraption);
			case DRILL -> scenes.addStoryBoard(create("mechanical_drill/breaker"), MechanicalDrillScenes::breaker)
				.addStoryBoard(create("mechanical_drill/contraption"), MechanicalDrillScenes::contraption);
			case DEPLOYER -> scenes.addStoryBoard(create("deployer/filter"), DeployerScenes::filter)
				.addStoryBoard(create("deployer/modes"), DeployerScenes::modes)
				.addStoryBoard(create("deployer/processing"), DeployerScenes::processing)
				.addStoryBoard(create("deployer/redstone"), DeployerScenes::redstone)
				.addStoryBoard(create("deployer/contraption"), DeployerScenes::contraption);
			case ARM -> scenes.addStoryBoard(create("mechanical_arm/setup"), ArmScenes::setup)
				.addStoryBoard(create("mechanical_arm/filter"), ArmScenes::filtering)
				.addStoryBoard(create("mechanical_arm/modes"), ArmScenes::modes)
				.addStoryBoard(create("mechanical_arm/redstone"), ArmScenes::redstone);
		}
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		PonderTagRegistrationHelper<RegistryEntry<?>> entries = helper.withKeyFunction(RegistryEntry::getId);

		helper.registerTag(HEAT)
			.addToIndex()
			.item(ModBlocks.KILN.get(), true, false)
			.title("Heat")
			.description("Furnaces, bellows, crucibles, heat sinks, water cooling, fuels and heat sources")
			.register();
		helper.registerTag(MATERIALS)
			.addToIndex()
			.item(KineticFamilies.get("copper_cogwheel").get(), true, false)
			.title("Kinetic Materials")
			.description("Supports, and the shafts, cogs, brackets, casings, gearboxes, clutches, gearshifts and chain drives made of wood, brass, andesite, copper, iron, steel, aluminium and titanium")
			.register();

		entries.addToTag(HEAT)
			.add(ModBlocks.KILN)
			.add(ModOven.OVEN_ITEM)
			.add(ModBlocks.BELLOWS)
			.add(ModBlocks.STONE_ANVIL)
			.add(ModItems.IRON_BLOOM)
			.add(ModItems.COAL_COKE)
			.add(ModItems.SLAG)
			.add(ModItems.CEMENTATION_PACK)
			.add(ModItems.BLISTER_STEEL)
			.add(ModBlocks.CRUCIBLE)
			.add(ModBlocks.HEAT_SINK)
			.add(ModBlocks.WATER_COOLER)
			.add(ModBlocks.RADIATOR)
			.add(ModBlocks.STEEL_FURNACE)
			.add(ModBlocks.SPARK_PLUG)
			.add(ModBlocks.ARC_FURNACE_ITEM)
			.add(ModBlastFurnace.HEARTH_ITEM)
			.add(ModBlastFurnace.STOVE_ITEM)
			.add(ModBlastFurnace.CONVERTER)
			.add(ModSilicon.CRYSTAL_PULLER)
			.add(ModOldMetals.CUPEL)
			.add(ModRefinery.THERMITE_CRUCIBLE)
			.add(ModPlatinum.THERMOCOUPLE)
			.add(ModHardMetals.NICHROME_HEATER)
			.add(ModHardMetals.TUNGSTEN_HEATER)
			.add(ModPile.FUEL_CHANNEL);
		var materials = entries.addToTag(MATERIALS);
		for (var entry : KineticFamilies.byName().values())
			materials.add(entry);
		materials.add(ModBlocks.STEEL_CASING);
		materials.add(ModBlocks.ALUMINIUM_CASING);
		materials.add(ModBlocks.TITANIUM_CASING);
		helper.addToTag(MATERIALS)
			.add(AllBlocks.SHAFT.getId())
			.add(AllBlocks.COGWHEEL.getId())
			.add(AllBlocks.LARGE_COGWHEEL.getId())
			.add(AllBlocks.METAL_BRACKET.getId())
			.add(AllBlocks.WOODEN_BRACKET.getId())
			.add(AllBlocks.ANDESITE_CASING.getId())
			.add(AllBlocks.BRASS_CASING.getId())
			.add(AllBlocks.COPPER_CASING.getId())
			.add(AllBlocks.GEARBOX.getId())
			.add(AllBlocks.CLUTCH.getId())
			.add(AllBlocks.GEARSHIFT.getId())
			.add(AllBlocks.ENCASED_CHAIN_DRIVE.getId())
			.add(AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT.getId());
		entries.addToTag(PowerGridPonderTags.ELECTRIC_DEVICES)
			.add(ModBlocks.ELECTROLYSER)
			.add(ModBlocks.SPARK_PLUG)
			.add(ModRefineryUses.FLOW_CELL)
			.add(ModHardMetals.NICHROME_HEATER)
			.add(ModHardMetals.TUNGSTEN_HEATER)
			.add(ModHardMetals.SINTERING_CLAMP)
			.add(ModRareEarthUses.CABLE_TERMINATION)
			.add(ModRareEarthUses.SUPERCONDUCTING_CABLE);
		entries.addToTag(PowerGridPonderTags.GENERATOR_ASSEMBLY)
			.add(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET)
			.add(ModRareEarthUses.NEODYMIUM_DYSPROSIUM_FIELD_MAGNET)
			.add(ModRareEarthUses.SAMARIUM_COBALT_FIELD_MAGNET);
		entries.addToTag(AllCreatePonderTags.DECORATION)
			.add(ModRareEarthUses.GAS_LAMP);
		entries.addToTag(AllCreatePonderTags.REDSTONE)
			.add(ModUranium.RADIATION_COUNTER);
		entries.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(ModBlocks.BELLOWS)
			.add(ModBlocks.CRUCIBLE)
			.add(ModBlocks.PRESSURIZER)
			.add(ModBlocks.TITANIUM_PRESSURIZER);
		// every tier of a machine goes where Create puts its own
		var appliances = entries.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES);
		var actors = entries.addToTag(AllCreatePonderTags.CONTRAPTION_ACTOR);
		var armTargets = entries.addToTag(AllCreatePonderTags.ARM_TARGETS);
		var logistics = entries.addToTag(AllCreatePonderTags.LOGISTICS);
		for (MachineKind kind : MachineKind.values())
			for (var machine : ModMachines.of(kind)) {
				appliances.add(machine);
				if (kind == MachineKind.DRILL || kind == MachineKind.SAW || kind == MachineKind.DEPLOYER)
					actors.add(machine);
				if (kind == MachineKind.ARM || kind == MachineKind.MILLSTONE || kind == MachineKind.DEPLOYER
					|| kind == MachineKind.SAW)
					armTargets.add(machine);
				if (kind == MachineKind.ARM)
					logistics.add(machine);
			}
		// and every wood's movers where Create puts its own
		for (var mover : ModMovers.of(MoverKind.PISTON, MoverKind.ROPE_PULLEY, MoverKind.BEARING, MoverKind.GANTRY_SHAFT,
			MoverKind.GANTRY_CARRIAGE))
			appliances.add(mover);
		var anchors = entries.addToTag(AllCreatePonderTags.MOVEMENT_ANCHOR);
		for (var mover : ModMovers.of(MoverKind.PISTON, MoverKind.BEARING, MoverKind.ROPE_PULLEY,
			MoverKind.GANTRY_CARRIAGE))
			anchors.add(mover);
		for (var bearing : ModMovers.of(MoverKind.BEARING))
			actors.add(bearing);
		var thresholdTargets = entries.addToTag(AllCreatePonderTags.THRESHOLD_SWITCH_TARGETS);
		for (var pulley : ModMovers.of(MoverKind.ROPE_PULLEY))
			thresholdTargets.add(pulley);
		// every material's relays, fresh and unwaxed: shafts, gearboxes, clutches, gearshifts and chain drives
		var relays = helper.addToTag(AllCreatePonderTags.KINETIC_RELAYS);
		for (KineticVariant v : KineticFamilies.variants())
			if (v.stage() == WeatherState.UNAFFECTED && !v.waxed() && v.part() != KineticPart.COGWHEEL
				&& v.part() != KineticPart.LARGE_COGWHEEL && v.part() != KineticPart.BRACKET)
				relays.add(KineticFamilies.get(v.name()).getId());
	}
}
