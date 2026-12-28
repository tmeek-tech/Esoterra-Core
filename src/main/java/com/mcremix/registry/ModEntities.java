package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.fluids.BlastFurnaceGasCloud;
import com.mcremix.fluids.AmmoniaCloud;
import com.mcremix.fluids.ArgonCloud;
import com.mcremix.fluids.BromineCloud;
import com.mcremix.fluids.ButadieneCloud;
import com.mcremix.fluids.CarbonDioxideCloud;
import com.mcremix.fluids.CarbonMonoxideCloud;
import com.mcremix.fluids.FluorineCloud;
import com.mcremix.fluids.EthyleneOxideCloud;
import com.mcremix.fluids.PhosphorusPentafluorideCloud;
import com.mcremix.fluids.NickelCarbonylCloud;
import com.mcremix.fluids.ChlorineCloud;
import com.mcremix.fluids.EthyleneCloud;
import com.mcremix.fluids.FuelGasCloud;
import com.mcremix.fluids.GasCloud;
import com.mcremix.fluids.HydrogenChlorideMist;
import com.mcremix.fluids.HydrogenSulfideCloud;
import com.mcremix.fluids.NitrogenCloud;
import com.mcremix.fluids.NitrogenDioxideCloud;
import com.mcremix.fluids.OxygenCloud;
import com.mcremix.fluids.OsmiumTetroxideCloud;
import com.mcremix.fluids.RutheniumTetroxideCloud;
import com.mcremix.fluids.SeleniumDioxideCloud;
import com.mcremix.fluids.SolventVapourCloud;
import com.mcremix.fluids.SourGasCloud;
import com.mcremix.fluids.SulfurDioxideCloud;
import com.mcremix.fluids.MercuryVapourCloud;
import com.mcremix.fluids.RadonCloud;
import com.mcremix.fluids.ArsenicFumeCloud;
import com.mcremix.fluids.SulfurTrioxideFog;
import com.mcremix.fluids.VinylChlorideHaze;
import com.mcremix.pile.FalloutCloud;
import com.tterrag.registrate.util.entry.EntityEntry;

import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
	// gas clouds, drawn only by their own particles
	public static final EntityEntry<ChlorineCloud> CHLORINE_CLOUD = REGISTRATE
		.<ChlorineCloud>entity("chlorine_cloud", ChlorineCloud::new, MobCategory.MISC)
		.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
		.renderer(() -> NoopRenderer::new)
		.register();
	public static final EntityEntry<EthyleneCloud> ETHYLENE_CLOUD = REGISTRATE
		.<EthyleneCloud>entity("ethylene_cloud", EthyleneCloud::new, MobCategory.MISC)
		.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
		.renderer(() -> NoopRenderer::new)
		.register();
	/** Solvent vapour escaping a steel column or its condenser: it flashes into flame at a fire. */
	public static final EntityEntry<SolventVapourCloud> SOLVENT_VAPOUR = REGISTRATE
		.<SolventVapourCloud>entity("solvent_vapour", SolventVapourCloud::new, MobCategory.MISC)
		.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
		.renderer(() -> NoopRenderer::new)
		.register();
	public static final EntityEntry<VinylChlorideHaze> VINYL_CHLORIDE_HAZE = REGISTRATE
		.<VinylChlorideHaze>entity("vinyl_chloride_haze", VinylChlorideHaze::new, MobCategory.MISC)
		.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
		.renderer(() -> NoopRenderer::new)
		.register();
	public static final EntityEntry<HydrogenChlorideMist> HYDROGEN_CHLORIDE_MIST = REGISTRATE
		.<HydrogenChlorideMist>entity("hydrogen_chloride_mist", HydrogenChlorideMist::new, MobCategory.MISC)
		.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
		.renderer(() -> NoopRenderer::new)
		.register();

	public static final EntityEntry<CarbonDioxideCloud> CARBON_DIOXIDE_CLOUD = REGISTRATE
		.<CarbonDioxideCloud>entity("carbon_dioxide_cloud", CarbonDioxideCloud::new, MobCategory.MISC)
		.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
		.renderer(() -> NoopRenderer::new)
		.register();

	// crude oil's gases (stage 3): sour gas poisons and flashes, fuel gas only flashes, and the sulfur dioxide burning
	// sour gas gives off chokes and kills plants
	public static final EntityEntry<SourGasCloud> SOUR_GAS_CLOUD = cloud("sour_gas_cloud", SourGasCloud::new);
	public static final EntityEntry<FuelGasCloud> FUEL_GAS_CLOUD = cloud("fuel_gas_cloud", FuelGasCloud::new);
	public static final EntityEntry<SulfurDioxideCloud> SULFUR_DIOXIDE_CLOUD = cloud("sulfur_dioxide_cloud",
		SulfurDioxideCloud::new);

	// the air plant's gases (stage 4): oxygen makes fire flare, nitrogen and argon smother, ammonia stings and nitrogen
	// dioxide poisons
	public static final EntityEntry<OxygenCloud> OXYGEN_CLOUD = cloud("oxygen_cloud", OxygenCloud::new);
	public static final EntityEntry<NitrogenCloud> NITROGEN_CLOUD = cloud("nitrogen_cloud", NitrogenCloud::new);
	public static final EntityEntry<ArgonCloud> ARGON_CLOUD = cloud("argon_cloud", ArgonCloud::new);
	public static final EntityEntry<AmmoniaCloud> AMMONIA_CLOUD = cloud("ammonia_cloud", AmmoniaCloud::new);
	public static final EntityEntry<NitrogenDioxideCloud> NITROGEN_DIOXIDE_CLOUD = cloud("nitrogen_dioxide_cloud",
		NitrogenDioxideCloud::new);

	// the sulfur works' gases (stage 5): hydrogen sulfide poisons hard, unseen when thick, and flashes into sulfur
	// dioxide; sulfur trioxide is a stinging acid fog that eats into metal
	public static final EntityEntry<HydrogenSulfideCloud> HYDROGEN_SULFIDE_CLOUD = cloud("hydrogen_sulfide_cloud",
		HydrogenSulfideCloud::new);
	public static final EntityEntry<SulfurTrioxideFog> ACID_FOG = cloud("acid_fog", SulfurTrioxideFog::new);

	// the blast furnace's top gas (0.53.0): carbon monoxide that poisons, and flashes at a flame
	public static final EntityEntry<BlastFurnaceGasCloud> BLAST_FURNACE_GAS_CLOUD = cloud("blast_furnace_gas_cloud",
		BlastFurnaceGasCloud::new);

	// synthetic rubber's butadiene (0.71.0): it sinks, and flashes at a flame
	public static final EntityEntry<ButadieneCloud> BUTADIENE_CLOUD = cloud("butadiene_cloud", ButadieneCloud::new);

	// the old metals' fumes (0.121.0): roasting cinnabar's mercury vapour poisons and sickens, roasting arsenopyrite's
	// white arsenic poisons and kills plants
	public static final EntityEntry<MercuryVapourCloud> MERCURY_VAPOUR_CLOUD = cloud("mercury_vapour_cloud",
		MercuryVapourCloud::new);
	public static final EntityEntry<ArsenicFumeCloud> ARSENIC_FUME_CLOUD = cloud("arsenic_fume_cloud",
		ArsenicFumeCloud::new);

	// bromine's vapour (0.123.0): a heavy red-brown cloud off spilt bromine, choking as chlorine's
	public static final EntityEntry<BromineCloud> BROMINE_CLOUD = cloud("bromine_cloud", BromineCloud::new);

	// roasting acid sludge's selenium dioxide (0.124.0): a heavy yellow-green vapour that poisons and sickens
	public static final EntityEntry<SeleniumDioxideCloud> SELENIUM_DIOXIDE_CLOUD = cloud("selenium_dioxide_cloud",
		SeleniumDioxideCloud::new);

	// the platinum metals' tetroxides (0.126.0): osmium's a heavy reeking vapour that blinds, ruthenium's a golden one that
	// stings and breaks down into its black oxide
	public static final EntityEntry<OsmiumTetroxideCloud> OSMIUM_TETROXIDE_CLOUD = cloud("osmium_tetroxide_cloud",
		OsmiumTetroxideCloud::new);
	public static final EntityEntry<RutheniumTetroxideCloud> RUTHENIUM_TETROXIDE_CLOUD = cloud(
		"ruthenium_tetroxide_cloud", RutheniumTetroxideCloud::new);
	// the hard metals (0.127.0): carbon monoxide shows nothing, nickel carbonyl withers later, fluorine burns
	public static final EntityEntry<CarbonMonoxideCloud> CARBON_MONOXIDE_CLOUD = cloud("carbon_monoxide_cloud",
		CarbonMonoxideCloud::new);
	public static final EntityEntry<NickelCarbonylCloud> NICKEL_CARBONYL_CLOUD = cloud("nickel_carbonyl_cloud",
		NickelCarbonylCloud::new);
	public static final EntityEntry<FluorineCloud> FLUORINE_CLOUD = cloud("fluorine_cloud", FluorineCloud::new);
	// the pegmatites (0.128.0): the lithium cell's electrolyte's makings, ethylene oxide that sickens and flashes at a
	// flame, and phosphorus pentafluoride that fumes into hydrogen fluoride
	public static final EntityEntry<EthyleneOxideCloud> ETHYLENE_OXIDE_CLOUD = cloud("ethylene_oxide_cloud",
		EthyleneOxideCloud::new);
	public static final EntityEntry<PhosphorusPentafluorideCloud> PHOSPHORUS_PENTAFLUORIDE_CLOUD = cloud(
		"phosphorus_pentafluoride_cloud", PhosphorusPentafluorideCloud::new);

	// the uranium ores (0.131.0): radon, unseen, sinking into still cave air over uranium ore
	public static final EntityEntry<RadonCloud> RADON_CLOUD = cloud("radon_cloud", RadonCloud::new);

	// the graphite pile (0.132.0): a burning pile's radioactive smoke, rising and drifting downwind
	public static final EntityEntry<FalloutCloud> FALLOUT_CLOUD = cloud("fallout_cloud", FalloutCloud::new);

	private static <T extends GasCloud> EntityEntry<T> cloud(String name, EntityType.EntityFactory<T> factory) {
		return REGISTRATE.<T>entity(name, factory, MobCategory.MISC)
			.properties(b -> b.sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(5).fireImmune())
			.renderer(() -> NoopRenderer::new)
			.register();
	}

	public static void register() {}
}
