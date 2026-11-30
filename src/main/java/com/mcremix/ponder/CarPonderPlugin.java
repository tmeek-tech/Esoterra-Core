package com.mcremix.ponder;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModOil;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Ponder scenes for the off-roader and the rubber its tyres are made of, tapped or made ({@link CarScenes}). */
public class CarPonderPlugin implements PonderPlugin {
	@Override
	public String getModId() {
		return McRemix.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<ItemProviderEntry<?>> entries = helper.withKeyFunction(RegistryEntry::getId);
		// the Gasoline Engine too: it is the car's engine (0.66.0), as well as one that turns shafts
		entries.forComponents(ModCar.CHASSIS, ModCar.WHEEL, ModOil.GASOLINE_ENGINE, ModCar.BODY)
			.addStoryBoard("offroader/build", CarScenes::build);
		entries.forComponents(ModCar.TREE_TAP, ModFluids.chemical(Chemical.LATEX).bucket(), ModCar.RAW_RUBBER)
			.addStoryBoard("tree_tap/intro", CarScenes::treeTap);
		// synthetic rubber (0.71.0); rubber itself shows both ways to it
		entries.forComponents(ModCar.ZINC_CATALYST, ModCar.POLYBUTADIENE)
			.addStoryBoard("rubber/synthetic", CarScenes::synthetic);
		entries.forComponents(ModCar.RUBBER)
			.addStoryBoard("tree_tap/intro", CarScenes::treeTap)
			.addStoryBoard("rubber/synthetic", CarScenes::synthetic);
	}
}
