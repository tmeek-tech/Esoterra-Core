package com.mcremix.ponder;

import com.mcremix.McRemix;
import com.mcremix.registry.ModMoon;
import com.mcremix.registry.ModRocket;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder scenes for the rocket ({@link RocketScenes}), apart from the mod's others; since 0.54.0 its stages and landing,
 * and the fusion heater that burns the moon's helium-3 ({@link FusionScenes}).
 */
public class RocketPonderPlugin implements PonderPlugin {
	@Override
	public String getModId() {
		return McRemix.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<ItemProviderEntry<?>> entries = helper.withKeyFunction(RegistryEntry::getId);
		entries.forComponents(ModRocket.LAUNCH_PAD_ITEM, ModRocket.ENGINE_ITEM, ModRocket.KEROSENE_TANK_ITEM,
				ModRocket.OXYGEN_TANK_ITEM, ModRocket.CARGO_HOLD_ITEM, ModRocket.NOSE_ITEM)
			.addStoryBoard("rocket/intro", RocketScenes::intro);
		entries.forComponents(ModRocket.DECOUPLER_ITEM, ModRocket.HYDROGEN_TANK_ITEM)
			.addStoryBoard("rocket/stages", RocketScenes::stages);
		entries.forComponents(ModRocket.ENGINE_ITEM, ModRocket.NOSE_ITEM)
			.addStoryBoard("rocket/landing", RocketScenes::landing);
		entries.forComponents(ModMoon.FUSION_HEATER)
			.addStoryBoard("fusion_heater/intro", FusionScenes::intro);
	}
}
