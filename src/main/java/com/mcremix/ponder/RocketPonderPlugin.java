package com.mcremix.ponder;

import com.mcremix.McRemix;
import com.mcremix.registry.ModRocket;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Ponder scene for the rocket ({@link RocketScenes}), apart from the mod's others. */
public class RocketPonderPlugin implements PonderPlugin {
	@Override
	public String getModId() {
		return McRemix.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<ItemProviderEntry<?>> entries = helper.withKeyFunction(RegistryEntry::getId);
		entries.forComponents(ModRocket.LAUNCH_PAD, ModRocket.ROCKET_ENGINE, ModRocket.KEROSENE_TANK,
				ModRocket.OXYGEN_TANK, ModRocket.CARGO_HOLD, ModRocket.NOSE)
			.addStoryBoard("rocket/intro", RocketScenes::intro);
	}
}
