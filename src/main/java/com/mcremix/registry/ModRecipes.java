package com.mcremix.registry;

import java.util.function.Supplier;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceRecipe;
import com.mcremix.blastfurnace.BlastFurnaceRecipe;
import com.mcremix.coiling.CoilingRecipe;
import com.mcremix.crucible.AlloyingRecipe;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.electrolysis.AiringRecipe;
import com.mcremix.electrolysis.BoilingRecipe;
import com.mcremix.electrolysis.ElectrolysisRecipe;
import com.mcremix.electrolysis.FermentingRecipe;
import com.mcremix.electrolysis.SettlingRecipe;
import com.mcremix.electrolysis.VatMixingRecipe;
import com.mcremix.food.KeepBottleRecipe;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.kiln.FiringRecipe;
import com.mcremix.kiln.SteelFurnaceRecipe;
import com.mcremix.lab.DistillingRecipe;
import com.mcremix.pressurizer.PressurizingRecipe;
import com.mcremix.pressurizer.VacuumSealingRecipe;
import com.mcremix.pile.IrradiatingRecipe;
import com.mcremix.rareearths.SeparatingRecipe;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.mcremix.thermite.ThermiteRecipe;
import com.mcremix.wood.MixedPlanksRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeSerializer;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModRecipes {
	private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, McRemix.ID);
	private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
		DeferredRegister.create(Registries.RECIPE_SERIALIZER, McRemix.ID);

	public static final RegistryObject<RecipeType<FiringRecipe>> FIRING_TYPE =
		TYPES.register("firing", () -> RecipeType.simple(McRemix.asResource("firing")));
	public static final RegistryObject<RecipeSerializer<FiringRecipe>> FIRING_SERIALIZER =
		SERIALIZERS.register("firing", FiringRecipe.Serializer::new);

	/** A shapeless crafting recipe that gives back the glass bottle a water bottle was poured from: dough (0.41.0). */
	public static final RegistryObject<RecipeSerializer<KeepBottleRecipe>> KEEP_BOTTLE_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_bottle", KeepBottleRecipe.Serializer::new);

	/**
	 * Vanilla's chest and crafting table from mixed planks, or planks of a wood without its own (wood/, 0.67.0): a
	 * shaped crafting recipe that leaves planks of one wood with its own chest and table to that wood's recipe.
	 */
	public static final RegistryObject<RecipeSerializer<MixedPlanksRecipe>> MIXED_PLANKS_SERIALIZER =
		SERIALIZERS.register("crafting_shaped_mixed_planks", MixedPlanksRecipe.Serializer::new);

	/** What the crucible melts: an item into molten metal. */
	public static final RegistryObject<RecipeType<MeltingRecipe>> MELTING_TYPE =
		TYPES.register("melting", () -> RecipeType.simple(McRemix.asResource("melting")));
	public static final RegistryObject<RecipeSerializer<MeltingRecipe>> MELTING_SERIALIZER =
		SERIALIZERS.register("melting", MeltingRecipe.Serializer::new);

	/** What the crucible joins: molten metals, and sometimes something stirred in, into an alloy. */
	public static final RegistryObject<RecipeType<AlloyingRecipe>> ALLOYING_TYPE =
		TYPES.register("alloying", () -> RecipeType.simple(McRemix.asResource("alloying")));
	public static final RegistryObject<RecipeSerializer<AlloyingRecipe>> ALLOYING_SERIALIZER =
		SERIALIZERS.register("alloying", AlloyingRecipe.Serializer::new);

	/** What settles out of a fluid left to stand in a basin or a vat. */
	public static final RegistryObject<RecipeType<SettlingRecipe>> SETTLING_TYPE =
		TYPES.register("settling", () -> RecipeType.simple(McRemix.asResource("settling")));
	public static final RegistryObject<ProcessingRecipeSerializer<SettlingRecipe>> SETTLING_SERIALIZER =
		SERIALIZERS.register("settling", () -> new ProcessingRecipeSerializer<>(SettlingRecipe::new));
	public static final IRecipeTypeInfo SETTLING = new TypeInfo("settling", SETTLING_TYPE, SETTLING_SERIALIZER);

	/** What turns in the air, in an open basin or a vat with oxygen piped in: foul red mud, indigo melt. */
	public static final RegistryObject<RecipeType<AiringRecipe>> AIRING_TYPE =
		TYPES.register("airing", () -> RecipeType.simple(McRemix.asResource("airing")));
	public static final RegistryObject<ProcessingRecipeSerializer<AiringRecipe>> AIRING_SERIALIZER =
		SERIALIZERS.register("airing", () -> new ProcessingRecipeSerializer<>(AiringRecipe::new));
	public static final IRecipeTypeInfo AIRING = new TypeInfo("airing", AIRING_TYPE, AIRING_SERIALIZER);

	/** What ferments in a basin or a vat left to stand, as sugar in water does into ethanol. */
	public static final RegistryObject<RecipeType<FermentingRecipe>> FERMENTING_TYPE =
		TYPES.register("fermenting", () -> RecipeType.simple(McRemix.asResource("fermenting")));
	public static final RegistryObject<ProcessingRecipeSerializer<FermentingRecipe>> FERMENTING_SERIALIZER =
		SERIALIZERS.register("fermenting", () -> new ProcessingRecipeSerializer<>(FermentingRecipe::new));
	public static final IRecipeTypeInfo FERMENTING = new TypeInfo("fermenting", FERMENTING_TYPE, FERMENTING_SERIALIZER);

	/** What a liquid leaves behind boiled away in a heated basin nothing works, as salt water leaves salt. */
	public static final RegistryObject<RecipeType<BoilingRecipe>> BOILING_TYPE =
		TYPES.register("boiling", () -> RecipeType.simple(McRemix.asResource("boiling")));
	public static final RegistryObject<ProcessingRecipeSerializer<BoilingRecipe>> BOILING_SERIALIZER =
		SERIALIZERS.register("boiling", () -> new ProcessingRecipeSerializer<>(BoilingRecipe::new));
	public static final IRecipeTypeInfo BOILING = new TypeInfo("boiling", BOILING_TYPE, BOILING_SERIALIZER);

	/** What a current splits, in a basin under an Electrolyser or a vat with Electrolysers on its sides. */
	public static final RegistryObject<RecipeType<ElectrolysisRecipe>> ELECTROLYSIS_TYPE =
		TYPES.register("electrolysis", () -> RecipeType.simple(McRemix.asResource("electrolysis")));
	public static final RegistryObject<ProcessingRecipeSerializer<ElectrolysisRecipe>> ELECTROLYSIS_SERIALIZER =
		SERIALIZERS.register("electrolysis", () -> new ProcessingRecipeSerializer<>(ElectrolysisRecipe::new));
	public static final IRecipeTypeInfo ELECTROLYSIS =
		new TypeInfo("electrolysis", ELECTROLYSIS_TYPE, ELECTROLYSIS_SERIALIZER);

	/** What a Vat Mixer stirs in a vat that a basin cannot hold, as hydrogen chloride into water. */
	public static final RegistryObject<RecipeType<VatMixingRecipe>> VAT_MIXING_TYPE =
		TYPES.register("vat_mixing", () -> RecipeType.simple(McRemix.asResource("vat_mixing")));
	public static final RegistryObject<ProcessingRecipeSerializer<VatMixingRecipe>> VAT_MIXING_SERIALIZER =
		SERIALIZERS.register("vat_mixing", () -> new ProcessingRecipeSerializer<>(VatMixingRecipe::new));
	public static final IRecipeTypeInfo VAT_MIXING = new TypeInfo("vat_mixing", VAT_MIXING_TYPE, VAT_MIXING_SERIALIZER);

	/** What the Steel Furnace works from a fluid, as ethanol over hot alumina into ethylene. */
	public static final RegistryObject<RecipeType<SteelFurnaceRecipe>> STEEL_FURNACE_TYPE =
		TYPES.register("steel_furnace", () -> RecipeType.simple(McRemix.asResource("steel_furnace")));
	public static final RegistryObject<ProcessingRecipeSerializer<SteelFurnaceRecipe>> STEEL_FURNACE_SERIALIZER =
		SERIALIZERS.register("steel_furnace", () -> new ProcessingRecipeSerializer<>(SteelFurnaceRecipe::new));
	public static final IRecipeTypeInfo STEEL_FURNACE =
		new TypeInfo("steel_furnace", STEEL_FURNACE_TYPE, STEEL_FURNACE_SERIALIZER);

	/** What a Pressurizer squeezes: ethylene into polyethylene, vinyl chloride into PVC resin, water into steam. */
	public static final RegistryObject<RecipeType<PressurizingRecipe>> PRESSURIZING_TYPE =
		TYPES.register("pressurizing", () -> RecipeType.simple(McRemix.asResource("pressurizing")));
	public static final RegistryObject<ProcessingRecipeSerializer<PressurizingRecipe>> PRESSURIZING_SERIALIZER =
		SERIALIZERS.register("pressurizing", () -> new ProcessingRecipeSerializer<>(PressurizingRecipe::new));
	public static final IRecipeTypeInfo PRESSURIZING =
		new TypeInfo("pressurizing", PRESSURIZING_TYPE, PRESSURIZING_SERIALIZER);

	/** What the Arc Furnace melts down in its water-cooled hearth: titanium sponge into ingots. */
	public static final RegistryObject<RecipeType<ArcFurnaceRecipe>> ARC_FURNACE_TYPE =
		TYPES.register("arc_furnace", () -> RecipeType.simple(McRemix.asResource("arc_furnace")));
	public static final RegistryObject<ProcessingRecipeSerializer<ArcFurnaceRecipe>> ARC_FURNACE_SERIALIZER =
		SERIALIZERS.register("arc_furnace", () -> new ProcessingRecipeSerializer<>(ArcFurnaceRecipe::new));
	public static final IRecipeTypeInfo ARC_FURNACE =
		new TypeInfo("arc_furnace", ARC_FURNACE_TYPE, ARC_FURNACE_SERIALIZER);

	/** What a still splits by boiling point, a cut at a time: wash, wood spirit and coal tar. */
	public static final RegistryObject<RecipeType<DistillingRecipe>> DISTILLING_TYPE =
		TYPES.register("distilling", () -> RecipeType.simple(McRemix.asResource("distilling")));
	public static final RegistryObject<ProcessingRecipeSerializer<DistillingRecipe>> DISTILLING_SERIALIZER =
		SERIALIZERS.register("distilling", () -> new ProcessingRecipeSerializer<>(DistillingRecipe::new));
	public static final IRecipeTypeInfo DISTILLING = new TypeInfo("distilling", DISTILLING_TYPE, DISTILLING_SERIALIZER);

	/** What a coil winder winds (0.37.0): wire round a stick into Power Grid's copper and resistive coils. */
	public static final RegistryObject<RecipeType<CoilingRecipe>> COILING_TYPE =
		TYPES.register("coiling", () -> RecipeType.simple(McRemix.asResource("coiling")));
	public static final RegistryObject<ProcessingRecipeSerializer<CoilingRecipe>> COILING_SERIALIZER =
		SERIALIZERS.register("coiling", () -> new ProcessingRecipeSerializer<>(CoilingRecipe::new));
	public static final IRecipeTypeInfo COILING = new TypeInfo("coiling", COILING_TYPE, COILING_SERIALIZER);

	/** What a Pressurizer turned the other way seals in a vacuum (0.37.0): Power Grid's tubes and bulbs. */
	public static final RegistryObject<RecipeType<VacuumSealingRecipe>> VACUUM_SEALING_TYPE =
		TYPES.register("vacuum_sealing", () -> RecipeType.simple(McRemix.asResource("vacuum_sealing")));
	public static final RegistryObject<ProcessingRecipeSerializer<VacuumSealingRecipe>> VACUUM_SEALING_SERIALIZER =
		SERIALIZERS.register("vacuum_sealing", () -> new ProcessingRecipeSerializer<>(VacuumSealingRecipe::new));
	public static final IRecipeTypeInfo VACUUM_SEALING =
		new TypeInfo("vacuum_sealing", VACUUM_SEALING_TYPE, VACUUM_SEALING_SERIALIZER);

	/** What a blast furnace smelts into molten pig iron (0.53.0): iron's ores, an ingot's worth each. */
	public static final RegistryObject<RecipeType<BlastFurnaceRecipe>> BLAST_FURNACE_TYPE =
		TYPES.register("blast_furnace", () -> RecipeType.simple(McRemix.asResource("blast_furnace")));
	public static final RegistryObject<ProcessingRecipeSerializer<BlastFurnaceRecipe>> BLAST_FURNACE_SERIALIZER =
		SERIALIZERS.register("blast_furnace", () -> new ProcessingRecipeSerializer<>(BlastFurnaceRecipe::new));
	public static final IRecipeTypeInfo BLAST_FURNACE =
		new TypeInfo("blast_furnace", BLAST_FURNACE_TYPE, BLAST_FURNACE_SERIALIZER);

	/**
	 * What a Crystal Puller grows (0.116.0): polysilicon and a dopant melted in a quartz crucible, under argon, drawn up
	 * into a single-crystal boule, P-type or N-type by its dopant.
	 */
	public static final RegistryObject<RecipeType<CrystalPullingRecipe>> CRYSTAL_PULLING_TYPE =
		TYPES.register("crystal_pulling", () -> RecipeType.simple(McRemix.asResource("crystal_pulling")));
	public static final RegistryObject<ProcessingRecipeSerializer<CrystalPullingRecipe>> CRYSTAL_PULLING_SERIALIZER =
		SERIALIZERS.register("crystal_pulling", () -> new ProcessingRecipeSerializer<>(CrystalPullingRecipe::new));
	public static final IRecipeTypeInfo CRYSTAL_PULLING =
		new TypeInfo("crystal_pulling", CRYSTAL_PULLING_TYPE, CRYSTAL_PULLING_SERIALIZER);

	/**
	 * What burns in a Thermite Crucible (0.124.0): a metal's oxide stirred with aluminium powder, lit by a magnesium
	 * ribbon, burning down into a button of the metal and a crust of alumina.
	 */
	public static final RegistryObject<RecipeType<ThermiteRecipe>> THERMITE_TYPE =
		TYPES.register("thermite", () -> RecipeType.simple(McRemix.asResource("thermite")));
	public static final RegistryObject<ProcessingRecipeSerializer<ThermiteRecipe>> THERMITE_SERIALIZER =
		SERIALIZERS.register("thermite", () -> new ProcessingRecipeSerializer<>(ThermiteRecipe::new));
	public static final IRecipeTypeInfo THERMITE = new TypeInfo("thermite", THERMITE_TYPE, THERMITE_SERIALIZER);

	/**
	 * What a Sintering Clamp makes of a bar of pressed metal powder (0.127.0): a heavy current through the bar heats it
	 * from within until its grains weld, given so many joules at so many watts at least.
	 */
	public static final RegistryObject<RecipeType<SinteringRecipe>> SINTERING_TYPE =
		TYPES.register("sintering", () -> RecipeType.simple(McRemix.asResource("sintering")));
	public static final RegistryObject<ProcessingRecipeSerializer<SinteringRecipe>> SINTERING_SERIALIZER =
		SERIALIZERS.register("sintering", () -> new ProcessingRecipeSerializer<>(SinteringRecipe::new));
	public static final IRecipeTypeInfo SINTERING = new TypeInfo("sintering", SINTERING_TYPE, SINTERING_SERIALIZER);

	/**
	 * What a bank of separation cells parts a liquor into (0.129.0): each result at its own cell, counted from the
	 * liquor end, a pass at a time while a mixer stirs every cell.
	 */
	public static final RegistryObject<RecipeType<SeparatingRecipe>> SEPARATING_TYPE =
		TYPES.register("separating", () -> RecipeType.simple(McRemix.asResource("separating")));
	public static final RegistryObject<ProcessingRecipeSerializer<SeparatingRecipe>> SEPARATING_SERIALIZER =
		SERIALIZERS.register("separating", () -> new ProcessingRecipeSerializer<>(SeparatingRecipe::new));
	public static final IRecipeTypeInfo SEPARATING = new TypeInfo("separating", SEPARATING_TYPE, SEPARATING_SERIALIZER);

	/**
	 * What a graphite pile's neutrons make of a target pushed through one of its channels (0.132.0): so many MJ of them,
	 * counted as a fresh slug's power where it lies, and none where that is under a least power.
	 */
	public static final RegistryObject<RecipeType<IrradiatingRecipe>> IRRADIATING_TYPE =
		TYPES.register("irradiating", () -> RecipeType.simple(McRemix.asResource("irradiating")));
	public static final RegistryObject<ProcessingRecipeSerializer<IrradiatingRecipe>> IRRADIATING_SERIALIZER =
		SERIALIZERS.register("irradiating", () -> new ProcessingRecipeSerializer<>(IrradiatingRecipe::new));
	public static final IRecipeTypeInfo IRRADIATING = new TypeInfo("irradiating", IRRADIATING_TYPE,
		IRRADIATING_SERIALIZER);

	/**
	 * What a cyclotron's beam makes of a target (0.134.0, the element goal's last stage): a beam element fired at a
	 * target wheel's element fuses into one atom of the element their numbers add up to, after so long a run of beam.
	 */
	public static final RegistryObject<RecipeType<com.mcremix.accelerator.AcceleratingRecipe>> ACCELERATING_TYPE =
		TYPES.register("accelerating", () -> RecipeType.simple(McRemix.asResource("accelerating")));
	public static final RegistryObject<ProcessingRecipeSerializer<com.mcremix.accelerator.AcceleratingRecipe>>
		ACCELERATING_SERIALIZER = SERIALIZERS.register("accelerating",
			() -> new ProcessingRecipeSerializer<>(com.mcremix.accelerator.AcceleratingRecipe::new));
	public static final IRecipeTypeInfo ACCELERATING = new TypeInfo("accelerating", ACCELERATING_TYPE,
		ACCELERATING_SERIALIZER);

	/** How Create's processing recipes find their type and serializer. */
	private record TypeInfo(String name, Supplier<? extends RecipeType<?>> type,
		Supplier<? extends RecipeSerializer<?>> serializer) implements IRecipeTypeInfo {
		@Override
		public ResourceLocation getId() {
			return McRemix.asResource(name);
		}

		@Override
		@SuppressWarnings("unchecked")
		public <T extends RecipeSerializer<?>> T getSerializer() {
			return (T) serializer.get();
		}

		@Override
		@SuppressWarnings("unchecked")
		public <T extends RecipeType<?>> T getType() {
			return (T) type.get();
		}
	}

	public static void register(IEventBus modBus) {
		TYPES.register(modBus);
		SERIALIZERS.register(modBus);
	}
}
