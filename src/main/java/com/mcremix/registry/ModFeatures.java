package com.mcremix.registry;

import com.mcremix.McRemix;
import com.mcremix.flint.LooseFlintFeature;
import com.mcremix.hardmetals.ManganeseNoduleFeature;
import com.mcremix.oil.OilPocketFeature;
import com.mcremix.ores.NetherQuartzVeinsFeature;
import com.mcremix.ores.OreBodiesFeature;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The mod's world generation: pockets of crude oil in the deepslate, the realistic ores' ore bodies, since 0.91.0
 * the Nether's quartz veins, and since 0.108.0 flint lying loose in caves near the surface. Where and how often the oil
 * and the flint go is data; the ore bodies and the veins run once in every chunk and plan themselves
 * ({@link OreBodiesFeature}, {@link NetherQuartzVeinsFeature}).
 */
public class ModFeatures {
	private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES,
		McRemix.ID);

	public static final RegistryObject<Feature<NoneFeatureConfiguration>> OIL_POCKET = FEATURES.register("oil_pocket",
		OilPocketFeature::new);
	public static final RegistryObject<Feature<NoneFeatureConfiguration>> ORE_BODIES = FEATURES.register("ore_bodies",
		OreBodiesFeature::new);
	public static final RegistryObject<Feature<NoneFeatureConfiguration>> NETHER_QUARTZ_VEINS = FEATURES.register(
		"nether_quartz_veins", NetherQuartzVeinsFeature::new);

	public static final RegistryObject<Feature<NoneFeatureConfiguration>> LOOSE_FLINT = FEATURES.register("loose_flint",
		LooseFlintFeature::new);
	/** Manganese nodules on the deep ocean floors (0.127.0). */
	public static final RegistryObject<Feature<NoneFeatureConfiguration>> MANGANESE_NODULES = FEATURES.register(
		"manganese_nodules", ManganeseNoduleFeature::new);

	public static void register(IEventBus modBus) {
		FEATURES.register(modBus);
	}
}
