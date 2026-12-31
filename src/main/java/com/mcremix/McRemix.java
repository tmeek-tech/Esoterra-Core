package com.mcremix;

import com.mcremix.arcfurnace.ArcFurnacePartBlock;
import com.mcremix.blastfurnace.BlastFurnaceSectionBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.element.HoldsElementTrigger;
import com.mcremix.energistics.Energistics;
import com.mcremix.oven.BeehiveOvenBlock;
import com.mcremix.client.McRemixClient;
import com.mcremix.colour.ColourBlocks;
import com.mcremix.colour.Colours;
import com.mcremix.column.VapourLineBlock;
import com.mcremix.compat.Leftovers;
import com.mcremix.compat.QuestBook;
import com.mcremix.config.RemixConfig;
import com.mcremix.decor.CreosoteBlocks;
import com.mcremix.flint.FlintTools;
import com.mcremix.metals.BronzeTools;
import com.mcremix.flint.OldTools;
import com.mcremix.fluids.MetalElectricPumpBlock;
import com.mcremix.fluids.WildWater;
import com.mcremix.kinetics.Brackets;
import com.mcremix.kinetics.EncasedParts;
import com.mcremix.kinetics.PlateSteel;
import com.mcremix.pockets.PocketFoundTrigger;
import com.mcremix.pressurizer.PressurizerVesselBlock;
import com.mcremix.silicon.CrystalPullerHeadBlock;
import com.mcremix.registry.ModArmPoints;
import com.mcremix.registry.ModBlockEntities;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModAir;
import com.mcremix.registry.ModCoiling;
import com.mcremix.registry.ModDyes;
import com.mcremix.registry.ModColumn;
import com.mcremix.registry.ModDecor;
import com.mcremix.registry.ModRottedWood;
import com.mcremix.village.RottedWood;
import com.mcremix.registry.ModElements;
import com.mcremix.registry.ModEnergistics;
import com.mcremix.registry.ModEntities;
import com.mcremix.registry.ModCreativeTab;
import com.mcremix.registry.ModFeatures;
import com.mcremix.registry.ModMetals;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModHalogens;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModRefineryUses;
import com.mcremix.registry.ModMoon;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModLootModifiers;
import com.mcremix.registry.ModOil;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModSilicon;
import com.mcremix.registry.ModRecipes;
import com.mcremix.registry.ModRocket;
import com.mcremix.registry.ModAssembly;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModPlateSteel;
import com.mcremix.registry.ModPlatinum;
import com.mcremix.registry.ModPockets;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModPegmatites;
import com.mcremix.registry.ModRareEarthUses;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPileUses;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModUranium;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.hardmetals.ElementHeaterBlock;
import com.mcremix.registry.ModCar;
import com.mcremix.car.CarNetwork;
import com.mcremix.element.FinaleNetwork;
import com.mcremix.fluids.TintNetwork;
import com.mcremix.radiation.RadiationNetwork;
import com.mcremix.rocket.RocketSectionBlock;
import com.mcremix.registry.ModStructureProcessors;
import com.mcremix.registry.ModUv;
import com.mcremix.registry.ModWoodBlocks;
import com.mojang.logging.LogUtils;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import org.patryk3211.powergrid.forge.ElectricProperties;
import org.slf4j.Logger;

@Mod(McRemix.ID)
public class McRemix {
	public static final String ID = "esoterra_core";
	public static final Logger LOGGER = LogUtils.getLogger();

	public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID)
		.defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
		.setTooltipModifierFactory(item -> new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
			.andThen(TooltipModifier.mapNull(KineticStats.create(item)))
			.andThen(TooltipModifier.mapNull(ElectricProperties.create(item))));

	public McRemix() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

		REGISTRATE.registerEventListeners(modBus);
		ModCreativeTab.register(modBus);
		ModFluids.register(modBus);
		ModBlocks.register();
		ModDecor.register();
		ModRottedWood.register();
		ModColumn.register();
		ModOil.register();
		ModAir.register();
		ModDyes.register();
		ModCoiling.register();
		ModPowerGrid.register();
		ModSilicon.register();
		ModElements.register();
		ModItems.register();
		FlintTools.register();
		ModOres.register();
		ModMetals.register();
		ModOldMetals.register();
		ModEarths.register();
		ModHalogens.register();
		ModRefinery.register(modBus);
		ModRefineryUses.register(modBus);
		ModPlatinum.register();
		ModHardMetals.register();
		ModPegmatites.register();
		ModRareEarths.register();
		ModRareEarthUses.register();
		ModUranium.register(modBus);
		ModPile.register();
		ModPileUses.register();
		ModAccelerator.register();
		ModUv.register();
		ModPockets.register(modBus);
		if (Energistics.there())
			ModEnergistics.register();
		BronzeTools.register();
		ModMoon.register(modBus);
		ModRocket.register(modBus);
		ModBlastFurnace.register();
		ModOven.register();
		ModPlateSteel.register();
		ModAssembly.register();
		ModCar.register(modBus);
		CarNetwork.register();
		TintNetwork.register();
		RadiationNetwork.register();
		FinaleNetwork.register();
		ColourBlocks.register();
		ModWoodBlocks.register();
		ModBlockEntities.register();
		ModEntities.register();
		ModRecipes.register(modBus);
		ModLootModifiers.register(modBus);
		ModFeatures.register(modBus);
		ModStructureProcessors.register(modBus);
		ModArmPoints.register(modBus);
		RemixConfig.register(ModLoadingContext.get());
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			EncasedParts.registerVariants();
			Brackets.registerMovementChecks();
			PressurizerVesselBlock.registerMovementChecks();
			CrystalPullerHeadBlock.registerMovementChecks();
			RocketSectionBlock.registerMovementChecks();
			ArcFurnacePartBlock.registerMovementChecks();
			com.mcremix.accelerator.FormedPartBlock.registerMovementChecks();
			BlastFurnaceSectionBlock.registerMovementChecks();
			HotBlastStoveBlock.registerMovementChecks();
			BeehiveOvenBlock.registerMovementChecks();
			VapourLineBlock.registerMovementChecks();
			MetalElectricPumpBlock.registerResistance();
			ElementHeaterBlock.registerResistance();
			ModFluids.registerInteractions();
			Colours.setup();
			ModWoodBlocks.setup();
			WildWater.setup();
			CreosoteBlocks.setup();
			RottedWood.setup();
			ModAir.setup();
			ModCar.setup();
			HoldsElementTrigger.register();
			PocketFoundTrigger.register();
			QuestBook.install();
			PlateSteel.setup();
		}));
		modBus.addListener(Colours::fillTabs);
		modBus.addListener(OldTools::fillTabs);
		modBus.addListener(Leftovers::fillTabs);
		modBus.addListener(ModWoodBlocks::fillTabs);

		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> McRemixClient.onCtorClient(modBus));
	}

	public static ResourceLocation asResource(String path) {
		return new ResourceLocation(ID, path);
	}
}
