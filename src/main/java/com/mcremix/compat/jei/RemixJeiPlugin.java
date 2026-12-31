package com.mcremix.compat.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.air.Liquefying;
import com.mcremix.compat.Leftovers;
import com.mcremix.config.RemixConfig;
import com.mcremix.decor.TubeColour;
import com.mcremix.electrolysis.VatMixerBlock;
import com.mcremix.fluids.DiazoSalts;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.RatedTankBlock;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.SteelFurnaceFuels;
import com.mcremix.kiln.FiringRecipe;
import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.machines.MachineKind;
import com.mcremix.ores.ElementCaves;
import com.mcremix.ores.HiddenOreBlock;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModAir;
import com.mcremix.registry.ModAssembly;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModCoiling;
import com.mcremix.registry.ModColumn;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModMachines;
import com.mcremix.registry.ModMoon;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.platinum.PalladiumMembrane;
import com.mcremix.pockets.PocketKind;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModPegmatites;
import com.mcremix.registry.ModPlatinum;
import com.mcremix.registry.ModPockets;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPileUses;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.registry.ModRecipes;
import com.mcremix.registry.ModSilicon;
import com.mcremix.registry.ModUranium;
import com.mcremix.registry.ModUv;
import com.mcremix.registry.ModWoodBlocks;
import com.mcremix.sawing.SawBlades;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.tterrag.registrate.util.entry.BlockEntry;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * JEI shows what kilns fire and at what heat, what makes a kiln hot, how blooms become iron, what a crucible
 * melts, alloys and casts, and what settles, what ferments and what an Electrolyser splits in basins and vats. With cold
 * furnaces on, the furnace, smoker, blast furnace and fuel tabs are hidden, since nothing cooks in them any more, and
 * since 0.87.0 the furnaces themselves, as raw ores and Create's crushed ores are, with every recipe that makes them
 * ({@link Leftovers}). Every tier of a machine joins Create's own on its tabs, and saw blades join the saws (all but gold
 * on block cutting). Since stage 4 it shows what the expansion valve liquefies, too.
 */
@JeiPlugin
public class RemixJeiPlugin implements IModPlugin {
	/** Create's tabs, by id, and the kind of machine that works each (the crafter's are brass's alone). */
	private static final Map<String, MachineKind> CREATE_TABS = Map.ofEntries(
		Map.entry("milling", MachineKind.MILLSTONE),
		Map.entry("pressing", MachineKind.PRESS),
		Map.entry("packing", MachineKind.PRESS),
		Map.entry("automatic_packing", MachineKind.PRESS),
		Map.entry("fan_washing", MachineKind.FAN),
		Map.entry("fan_smoking", MachineKind.FAN),
		Map.entry("fan_blasting", MachineKind.FAN),
		Map.entry("fan_haunting", MachineKind.FAN),
		Map.entry("mixing", MachineKind.MIXER),
		Map.entry("automatic_shapeless", MachineKind.MIXER),
		Map.entry("automatic_brewing", MachineKind.MIXER),
		Map.entry("sawing", MachineKind.SAW),
		Map.entry("block_cutting", MachineKind.SAW),
		Map.entry("deploying", MachineKind.DEPLOYER));

	/** The property of Esoterra: Depths' plants that says their colour. */
	private static final String NEON = "neon";

	@Override
	public ResourceLocation getPluginUid() {
		return McRemix.asResource("jei");
	}

	/**
	 * Esoterra: Depths' neon plants and its lurkers' spines come in four colours that only a stack's tag tells apart. JEI
	 * passes over tags unless asked, and listed the first colour of each alone (0.161.0). Recipes still take any of them.
	 */
	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		for (Item item : ForgeRegistries.ITEMS) {
			ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
			boolean plant = id.getNamespace().equals(ElementCaves.DEPTHS) && item instanceof BlockItem block
				&& block.getBlock().getStateDefinition().getProperty(NEON) != null;
			if (plant || id.equals(TubeColour.SPINE))
				registration.registerSubtypeInterpreter(item, (stack, context) -> context == UidContext.Recipe ? IIngredientSubtypeInterpreter.NONE
					: colour(stack));
		}
	}

	private static String colour(ItemStack stack) {
		TubeColour spine = TubeColour.ofSpine(stack);
		CompoundTag placed = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
		return spine != null ? spine.getSerializedName() : placed == null ? IIngredientSubtypeInterpreter.NONE : placed.getString(NEON);
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(new KilnCategory(gui), new KilnHeatCategory(gui), new BloomCategory(gui),
			new MeltingCategory(gui), new AlloyingCategory(gui), new SettlingCategory(gui), new FermentingCategory(gui), new AiringCategory(gui),
			new BoilingCategory(gui), new ElectrolysisCategory(gui), new SteelFurnaceCategory(gui), new SteelFurnaceFuelCategory(gui),
			new PressurizingCategory(gui), new VatMixingCategory(gui), new ArcFurnaceCategory(gui), new CastingCategory(gui),
			new DistillingCategory(gui), new CoolingCategory(gui), FuelEngineCategory.diesel(gui), FuelEngineCategory.gasoline(gui), new LiquefyingCategory(gui),
			new CoilingCategory(gui), new VacuumSealingCategory(gui), new KnappingCategory(gui),
			new BlastFurnaceCategory(gui), new HotBlastStoveCategory(gui), new ThermalBlackCategory(gui),
			new BessemerConverterCategory(gui),
			new CrystalPullingCategory(gui), new CupellationCategory(gui), new ThermiteCategory(gui),
			new PalladiumMembraneCategory(gui), new SinteringCategory(gui), new SeparatingCategory(gui),
			new IrradiatingCategory(gui), new AcceleratingCategory(gui));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection != null) {
			RecipeManager recipes = connection.getRecipeManager();
			registration.addRecipes(KilnCategory.TYPE, kilnRecipes(recipes, connection.registryAccess()));
			registration.addRecipes(MeltingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.MELTING_TYPE.get()));
			registration.addRecipes(AlloyingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.ALLOYING_TYPE.get()));
			registration.addRecipes(SettlingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.SETTLING_TYPE.get()));
			registration.addRecipes(FermentingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.FERMENTING_TYPE.get()));
			registration.addRecipes(AiringCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.AIRING_TYPE.get()));
			registration.addRecipes(BoilingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.BOILING_TYPE.get()));
			registration.addRecipes(SteelFurnaceCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()));
			registration.addRecipes(ElectrolysisCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.ELECTROLYSIS_TYPE.get()));
			registration.addRecipes(PressurizingCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.PRESSURIZING_TYPE.get()));
			registration.addRecipes(VatMixingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.VAT_MIXING_TYPE.get()));
			registration.addRecipes(ArcFurnaceCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.ARC_FURNACE_TYPE.get()));
			registration.addRecipes(DistillingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.DISTILLING_TYPE.get()));
			registration.addRecipes(CoilingCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.COILING_TYPE.get()));
			registration.addRecipes(VacuumSealingCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.VACUUM_SEALING_TYPE.get()));
			registration.addRecipes(BlastFurnaceCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.BLAST_FURNACE_TYPE.get()));
			registration.addRecipes(CrystalPullingCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.CRYSTAL_PULLING_TYPE.get()));
			registration.addRecipes(ThermiteCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.THERMITE_TYPE.get()));
			registration.addRecipes(SinteringCategory.TYPE, recipes.getAllRecipesFor(ModRecipes.SINTERING_TYPE.get()));
			registration.addRecipes(SeparatingCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.SEPARATING_TYPE.get()));
			registration.addRecipes(IrradiatingCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.IRRADIATING_TYPE.get()));
			registration.addRecipes(AcceleratingCategory.TYPE,
				recipes.getAllRecipesFor(ModRecipes.ACCELERATING_TYPE.get()));
		}
		// the blast furnace (0.53.0): its stoves and converter have no recipes in data
		registration.addRecipes(HotBlastStoveCategory.TYPE, HotBlastStoveCategory.all());
		// what a shut stove cracks (0.142.0)
		registration.addRecipes(ThermalBlackCategory.TYPE, ThermalBlackCategory.all());
		// the palladium membrane (0.126.0): what it parts is its own, not data
		registration.addRecipes(PalladiumMembraneCategory.TYPE, PalladiumMembrane.splits());
		registration.addRecipes(BessemerConverterCategory.TYPE, BessemerConverterCategory.Display.all());
		List<KilnHeatCategory.Display> heat = new ArrayList<>();
		for (HeatLevel h : HeatLevel.VALUES)
			if (h != HeatLevel.COLD)
				heat.add(KilnHeatCategory.Display.of(h));
		// the beehive oven's own (0.112.0), after the Furnace's: its fire goes a level hotter
		for (HeatLevel h : HeatLevel.VALUES)
			if (h != HeatLevel.COLD)
				heat.add(KilnHeatCategory.Display.oven(h));
		registration.addRecipes(KilnHeatCategory.TYPE, heat);
		registration.addRecipes(SteelFurnaceFuelCategory.TYPE, SteelFurnaceFuels.FUELS);
		registration.addRecipes(FuelEngineCategory.DIESEL, FuelEngineCategory.Fuel.all(com.mcremix.oil.EngineFuel.DIESEL));
		registration.addRecipes(FuelEngineCategory.GASOLINE,
			FuelEngineCategory.Fuel.all(com.mcremix.oil.EngineFuel.GASOLINE));
		registration.addRecipes(CoolingCategory.TYPE, CoolingCategory.Cooling.all());
		registration.addRecipes(CupellationCategory.TYPE, CupellationCategory.Cupellation.all());
		registration.addRecipes(LiquefyingCategory.TYPE, Liquefying.ALL);
		registration.addRecipes(BloomCategory.TYPE, List.of(BloomCategory.Display.INSTANCE));
		registration.addRecipes(KnappingCategory.TYPE, List.of(KnappingCategory.Display.INSTANCE));
		registration.addRecipes(CastingCategory.TYPE, CastingCategory.Display.all());

		// campfires go down unlit, and a stick rubbed on one or on a Furnace lights it (0.85.0, kiln/FireByFriction)
		registration.addItemStackInfo(List.of(new ItemStack(Items.CAMPFIRE), new ItemStack(Items.SOUL_CAMPFIRE),
			new ItemStack(Items.STICK)), Component.translatable("esoterra_core.jei.info.fire_by_friction"));
		registration.addItemStackInfo(List.of(ModItems.SLAG.asStack()), Component.translatable("esoterra_core.jei.info.slag"));
		// what water coolers and radiators do with what goes through them, which no recipe shows
		registration.addItemStackInfo(List.of(ModBlocks.WATER_COOLER.asStack()),
			Component.translatable("esoterra_core.jei.info.water_cooler"));
		registration.addItemStackInfo(List.of(ModBlocks.RADIATOR.asStack()),
			Component.translatable("esoterra_core.jei.info.radiator"));
		for (Chemical chemical : new Chemical[] { Chemical.WARM_WATER, Chemical.COLD_WATER, Chemical.COOLANT,
			Chemical.HOT_COOLANT, Chemical.LIQUID_NITROGEN, Chemical.LIQUID_AIR, Chemical.LIQUID_OXYGEN,
			Chemical.LIQUID_HYDROGEN, Chemical.LIQUID_HELIUM })
			registration.addItemStackInfo(List.of(ModFluids.chemical(chemical).bucket().asStack()),
				Component.translatable("esoterra_core.jei.info." + chemical.id));
		// the sulfur works and dye works (stage 5): the diazo salts keep only cold, and two gases that no recipe shows
		// the harm of
		for (Chemical chemical : DiazoSalts.SALTS) {
			registration.addItemStackInfo(List.of(ModFluids.chemical(chemical).bucket().asStack()),
				Component.translatable("esoterra_core.jei.info.diazo_salt"));
			registration.addIngredientInfo(List.of(chemical.stack(1000)), ForgeTypes.FLUID_STACK,
				Component.translatable("esoterra_core.jei.info.diazo_salt"));
		}
		for (Chemical chemical : new Chemical[] { Chemical.HYDROGEN_SULFIDE, Chemical.SULFUR_TRIOXIDE })
			registration.addIngredientInfo(List.of(chemical.stack(1000)), ForgeTypes.FLUID_STACK,
				Component.translatable("esoterra_core.jei.info." + chemical.id));
		// the off-roader (0.48.0): latex comes from a tree tap, which no recipe shows
		registration.addIngredientInfo(List.of(Chemical.LATEX.stack(1000)), ForgeTypes.FLUID_STACK,
			Component.translatable("esoterra_core.jei.info.latex"));
		registration.addItemStackInfo(List.of(ModFluids.chemical(Chemical.LATEX).bucket().asStack(),
			ModCar.TREE_TAP.asStack()), Component.translatable("esoterra_core.jei.info.latex"));
		// radiation (0.131.0): how it builds up and what stops it, the radon in the caves round uranium ore, and the
		// emanation radium solution fills a vat's top with, none of which a recipe shows
		registration.addItemStackInfo(List.of(ModUranium.RADIATION_COUNTER.asStack(), ModUranium.LEAD_PIG.asStack(),
			ModUranium.RADIUM_BEAD.asStack()), Component.translatable("esoterra_core.jei.info.radiation"));
		List<ItemStack> uraniumOres = new ArrayList<>(List.of(ModUranium.URANINITE.asStack(),
			ModUranium.CARNOTITE.asStack()));
		for (Mineral mineral : new Mineral[] { Mineral.URANINITE, Mineral.CARNOTITE })
			for (Host host : mineral.hosts) {
				Item ore = ForgeRegistries.ITEMS.getValue(McRemix.asResource(mineral.blockId(host)));
				if (ore != null && ore != Items.AIR)
					uraniumOres.add(new ItemStack(ore));
			}
		registration.addItemStackInfo(uraniumOres, Component.translatable("esoterra_core.jei.info.cave_radon"));
		// the UV Lamp (0.158.0): what glows under it, and which ores show only by it
		registration.addItemStackInfo(List.of(ModUv.UV_LAMP.asStack(), ModUv.AUTUNITE_CRUST.asStack(),
			ModUv.AUTUNITE.asStack(), ModUv.SCHEELITE.asStack(), ModUv.POWELLITE.asStack(), ModUv.WILLEMITE.asStack(),
			ModPegmatites.SPODUMENE.asStack(), ModRareEarths.ZIRCON.asStack(), ModSilicon.FLUORITE.asStack(),
			ModPowerGrid.PHOSPHOR.asStack(), new ItemStack(Items.DIAMOND), new ItemStack(Items.CALCITE)),
			Component.translatable("esoterra_core.jei.info.uv_glow"));
		List<ItemStack> hiddenOres = new ArrayList<>(List.of(ModUv.SCHEELITE.asStack(), ModUv.POWELLITE.asStack()));
		for (Block block : ForgeRegistries.BLOCKS)
			if (block instanceof HiddenOreBlock)
				hiddenOres.add(new ItemStack(block));
		registration.addItemStackInfo(hiddenOres, Component.translatable("esoterra_core.jei.info.hidden_ores"));
		// the crystal pockets (0.170.0): the trail of clues to one, which no recipe shows
		List<ItemStack> pockets = new ArrayList<>();
		for (PocketKind kind : PocketKind.values()) {
			pockets.add(new ItemStack(ModPockets.loose(kind)));
			pockets.add(new ItemStack(ModPockets.showpiece(kind)));
			for (Host host : kind.mineral.hosts)
				pockets.add(new ItemStack(ForgeRegistries.ITEMS.getValue(McRemix.asResource(kind.mineral.blockId(host)))));
		}
		ModPockets.clusters().values().forEach(cluster -> pockets.add(cluster.asStack()));
		ModPockets.ochres().values().forEach(ochre -> pockets.add(ochre.asStack()));
		registration.addItemStackInfo(pockets, Component.translatable("esoterra_core.jei.info.crystal_pockets"));
		// the moon's meteorites (0.160.0): where they lie, which no recipe shows
		registration.addItemStackInfo(List.of(ModMoon.METEORITIC_IRON.asStack(), ModMoon.IRON_METEORITE.asStack(),
			ModMoon.IMPACT_GLASS.asStack()), Component.translatable("esoterra_core.jei.info.meteorite"));
		registration.addItemStackInfo(List.of(ModFluids.chemical(Chemical.RADIUM_SOLUTION).bucket().asStack()),
			Component.translatable("esoterra_core.jei.info.radium_solution"));
		registration.addIngredientInfo(List.of(Chemical.RADIUM_SOLUTION.stack(1000)), ForgeTypes.FLUID_STACK,
			Component.translatable("esoterra_core.jei.info.radium_solution"));
		// the graphite pile (0.132.0): how one is built and run, what holds and stops it, and its fire, none of which a
		// recipe shows
		registration.addItemStackInfo(List.of(ModPile.GRAPHITE_BLOCK.asStack(), ModPile.FUEL_CHANNEL.asStack(),
			ModPile.FUEL_SLUG.asStack(), ModPile.ZIRCONIUM_FUEL_SLUG.asStack(), ModPile.RADIUM_BERYLLIUM_SOURCE.asStack(),
			ModPile.AMERICIUM_BERYLLIUM_SOURCE.asStack(), ModPile.CALIFORNIUM_SOURCE.asStack()),
			Component.translatable("esoterra_core.jei.info.pile"));
		registration.addItemStackInfo(List.of(ModPile.BORON_CARBIDE_CONTROL_ROD.asStack(),
			ModPile.CADMIUM_CONTROL_ROD.asStack(), ModPile.SILVER_INDIUM_CADMIUM_CONTROL_ROD.asStack(),
			ModPile.HAFNIUM_CONTROL_ROD.asStack(), ModFluids.chemical(Chemical.GADOLINIUM_LIQUOR).bucket().asStack()),
			Component.translatable("esoterra_core.jei.info.control_rods"));
		registration.addItemStackInfo(List.of(ModPile.BURNT_FUEL_SLUG.asStack()),
			Component.translatable("esoterra_core.jei.info.pile_fire"));
		// the pile's use (0.133.0): what the heater does, which no recipe shows
		registration.addItemStackInfo(List.of(ModPileUses.POLONIUM_HEATER.asStack()),
			Component.translatable("esoterra_core.jei.info.polonium_heater"));
		// the accelerator (0.134.0; built of separate parts since 0.135.0): how a cyclotron is built and runs, its
		// beamline, and what an Atom Trap is, which no recipe shows
		registration.addItemStackInfo(List.of(ModAccelerator.CYCLOTRON_ITEM.asStack(),
			ModAccelerator.SUPERCONDUCTING_CYCLOTRON_ITEM.asStack(), ModAccelerator.RF_CAVITY_ITEM.asStack(),
			ModAccelerator.ION_INJECTOR_ITEM.asStack(), ModAccelerator.TARGET_STATION_ITEM.asStack(),
			ModAccelerator.RF_AMPLIFIER.asStack(), ModAccelerator.ION_SOURCE.asStack(),
			ModAccelerator.DEE_CHAMBER.asStack(), ModAccelerator.TARGET_CHAMBER.asStack(),
			ModAccelerator.COPPER_MAGNET_COIL.asStack(), ModAccelerator.SUPERCONDUCTING_MAGNET_COIL.asStack(),
			ModAccelerator.TURBOMOLECULAR_PUMP.asStack()),
			Component.translatable("esoterra_core.jei.info.cyclotron"));
		registration.addItemStackInfo(List.of(ModAccelerator.BEAM_PIPE.asStack(),
			ModAccelerator.QUADRUPOLE_MAGNET.asStack(), ModAccelerator.BENDING_MAGNET.asStack()),
			Component.translatable("esoterra_core.jei.info.beamline"));
		List<ItemStack> traps = new ArrayList<>(List.of(ModAccelerator.ATOM_TRAP.asStack()));
		ModAccelerator.TRAPS.values().forEach(trap -> traps.add(trap.asStack()));
		registration.addItemStackInfo(traps, Component.translatable("esoterra_core.jei.info.atom_trap"));
		// multiblocks built a block at a time (0.63.0), of ordinary blocks (0.70.0): what each is built from
		for (Blueprint blueprint : ModAssembly.blueprints())
			registration.addItemStackInfo(List.of(blueprint.icon()),
				Component.translatable("esoterra_core.jei.info.assembly", BlueprintIcon.bill(blueprint)));
	}

	/** Mirrors {@link com.mcremix.kiln.KilnProcessing#find}: firing recipes first, then smelting that is not food. */
	private static List<KilnCategory.Display> kilnRecipes(RecipeManager recipes, RegistryAccess registries) {
		List<FiringRecipe> firing = recipes.getAllRecipesFor(ModRecipes.FIRING_TYPE.get());
		List<KilnCategory.Display> out = new ArrayList<>();
		for (FiringRecipe r : firing) {
			// raw ore is gone from the game (0.87.0): what still fires it shows only what is left
			List<ItemStack> inputs = Arrays.stream(r.getIngredient().getItems()).filter(i -> !Leftovers.isGone(i)).toList();
			if (!inputs.isEmpty() && !Leftovers.isGone(r.getResult()))
				out.add(new KilnCategory.Display(inputs, r.getResult(), r.getMinHeat(), r.getBonusHeat(), r.getTime(),
					r.getByproduct()));
		}
		for (SmeltingRecipe r : recipes.getAllRecipesFor(RecipeType.SMELTING)) {
			ItemStack result = r.getResultItem(registries);
			if (result.isEmpty() || result.isEdible() || r.getIngredients().isEmpty() || Leftovers.isGone(result))
				continue;
			List<ItemStack> inputs = new ArrayList<>();
			for (ItemStack stack : r.getIngredients().get(0).getItems())
				if (!stack.isEdible() && !Leftovers.isGone(stack) && firing.stream().noneMatch(f -> f.getIngredient().test(stack)))
					inputs.add(stack);
			if (!inputs.isEmpty())
				out.add(new KilnCategory.Display(inputs, result, HeatLevel.HOT, null, r.getCookingTime(), FluidStack.EMPTY));
		}
		return out;
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.KILN.get()), KilnCategory.TYPE, KilnHeatCategory.TYPE);
		registration.addRecipeCatalyst(ModOven.OVEN_ITEM.asStack(), KilnCategory.TYPE, KilnHeatCategory.TYPE,
			BoilingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.STEEL_FURNACE.get()), SteelFurnaceCategory.TYPE,
			SteelFurnaceFuelCategory.TYPE, KilnCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.BELLOWS.get()), KilnHeatCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(com.mcremix.registry.ModOil.DIESEL_ENGINE.get()),
			FuelEngineCategory.DIESEL);
		registration.addRecipeCatalyst(new ItemStack(com.mcremix.registry.ModOil.GASOLINE_ENGINE.get()),
			FuelEngineCategory.GASOLINE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.STONE_ANVIL.get()), BloomCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(Items.ANVIL), BloomCategory.TYPE);
		// every wood's crafting table is vanilla's
		for (WoodSpecies wood : ModWoodBlocks.WOODS)
			registration.addRecipeCatalyst(new ItemStack(ModWoodBlocks.get(ModWoodBlocks.Kind.CRAFTING_TABLE, wood)),
				RecipeTypes.CRAFTING);
		for (ItemStack stone : KnappingCategory.stones())
			registration.addRecipeCatalyst(stone, KnappingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRUCIBLE.get()), MeltingCategory.TYPE,
			AlloyingCategory.TYPE, CastingCategory.TYPE);
		// molds fill under the stream on a depot or a belt
		registration.addRecipeCatalyst(AllBlocks.DEPOT.asStack(), CastingCategory.TYPE);
		registration.addRecipeCatalyst(AllItems.BELT_CONNECTOR.asStack(), CastingCategory.TYPE);
		// a vat is tanks over andesite scaffolding
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.ELECTROLYSER.get()), ElectrolysisCategory.TYPE);
		registration.addRecipeCatalyst(ModBlocks.ARC_FURNACE_ITEM.asStack(), ArcFurnaceCategory.TYPE);
		for (var section : List.of(ModBlastFurnace.HEARTH_ITEM, ModBlastFurnace.BOSH_ITEM, ModBlastFurnace.STACK_ITEM,
			ModBlastFurnace.TOP_ITEM))
			registration.addRecipeCatalyst(section.asStack(), BlastFurnaceCategory.TYPE);
		registration.addRecipeCatalyst(ModBlastFurnace.STOVE_ITEM.asStack(), HotBlastStoveCategory.TYPE,
			ThermalBlackCategory.TYPE);
		registration.addRecipeCatalyst(ModBlastFurnace.CONVERTER.asStack(),
			BessemerConverterCategory.TYPE);
		registration.addRecipeCatalyst(AllBlocks.BASIN.asStack(), SettlingCategory.TYPE, FermentingCategory.TYPE,
			AiringCategory.TYPE, BoilingCategory.TYPE, ElectrolysisCategory.TYPE);
		registration.addRecipeCatalyst(AllBlocks.BLAZE_BURNER.asStack(), BoilingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.KILN.get()), BoilingCategory.TYPE);
		registration.addRecipeCatalyst(AllBlocks.FLUID_TANK.asStack(), SettlingCategory.TYPE, FermentingCategory.TYPE,
			AiringCategory.TYPE, ElectrolysisCategory.TYPE);
		registration.addRecipeCatalyst(AllBlocks.ANDESITE_SCAFFOLD.asStack(), SettlingCategory.TYPE,
			FermentingCategory.TYPE, AiringCategory.TYPE, ElectrolysisCategory.TYPE, VatMixingCategory.TYPE);
		// the Crystal Puller grows silicon crystals (0.116.0)
		registration.addRecipeCatalyst(ModSilicon.CRYSTAL_PULLER.asStack(), CrystalPullingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModOldMetals.CUPEL.get()), CupellationCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModRefinery.THERMITE_CRUCIBLE.get()), ThermiteCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModPile.FUEL_CHANNEL.get()), IrradiatingCategory.TYPE);
		// the cyclotron (0.134.0), either kind of magnet, and the target station where its beam does its work
		registration.addRecipeCatalyst(ModAccelerator.CYCLOTRON_ITEM.asStack(), AcceleratingCategory.TYPE);
		registration.addRecipeCatalyst(ModAccelerator.SUPERCONDUCTING_CYCLOTRON_ITEM.asStack(),
			AcceleratingCategory.TYPE);
		registration.addRecipeCatalyst(ModAccelerator.TARGET_STATION_ITEM.asStack(), AcceleratingCategory.TYPE);
		registration.addRecipeCatalyst(ModAccelerator.TARGET_CHAMBER.asStack(), AcceleratingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModPlatinum.PALLADIUM_MEMBRANE.get()),
			PalladiumMembraneCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModHardMetals.SINTERING_CLAMP.get()), SinteringCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModRareEarths.SEPARATION_CELL.get()), SeparatingCategory.TYPE);
		// a Pressurizer squeezes one way and, turned the other, seals in a vacuum
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.PRESSURIZER.get()), PressurizingCategory.TYPE,
			VacuumSealingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.TITANIUM_PRESSURIZER.get()), PressurizingCategory.TYPE,
			VacuumSealingCategory.TYPE);
		// the coil winder in every metal winds the same coils, the faster metals sooner
		for (var winder : ModCoiling.all())
			registration.addRecipeCatalyst(winder.asStack(), CoilingCategory.TYPE);
		// the mixers that have a vat form, and the tanks of the vats they stir: Create's copper one and this mod's
		for (BlockEntry<VatMixerBlock> form : ModFluidBlocks.vatMixers())
			registration.addRecipeCatalyst(new ItemStack(form.get().mixer()), VatMixingCategory.TYPE);
		registration.addRecipeCatalyst(AllBlocks.FLUID_TANK.asStack(), VatMixingCategory.TYPE);
		for (BlockEntry<RatedTankBlock> tank : ModFluidBlocks.tanks())
			if (VatMixerBlock.Kind.stirred(tank.getDefaultState()))
				registration.addRecipeCatalyst(tank.asStack(), VatMixingCategory.TYPE);

		// the glass lab: the still's pieces split mixtures, and the bench does small batches of other machines' work
		for (ItemStack piece : List.of(new ItemStack(ModBlocks.ROUND_FLASK.get()), new ItemStack(ModBlocks.GLASS_COLUMN.get()),
			new ItemStack(ModBlocks.STILL_HEAD.get()), new ItemStack(ModBlocks.COIL_CONDENSER.get()),
			new ItemStack(ModBlocks.COW_RECEIVER.get())))
			registration.addRecipeCatalyst(piece, DistillingCategory.TYPE);
		// the steel column splits the same mixtures, every cut at once; its condenser also cools warm cuts inline
		registration.addRecipeCatalyst(new ItemStack(ModColumn.COLUMN_SECTION.get()), DistillingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModColumn.STEEL_CONDENSER.get()), DistillingCategory.TYPE,
			CoolingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.HOT_TUBE.get()), SteelFurnaceCategory.TYPE);
		// the liquid air plant: the valve liquefies what the Pressurizer squeezes, and the aluminium column splits it
		registration.addRecipeCatalyst(new ItemStack(ModAir.EXPANSION_VALVE.get()), LiquefyingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModAir.AIR_COLUMN_SECTION.get()), DistillingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.SETTLING_FLASK.get()), SettlingCategory.TYPE);
		registration.addRecipeCatalyst(new ItemStack(ModBlocks.SEPARATING_FUNNEL.get()), VatMixingCategory.TYPE);

		// Create's categories are registered by now, by type id: every tier of a machine works its machine's tabs, and
		// blades go on sawing, and on block cutting unless they are too soft for stone
		registration.getJeiHelpers().getAllRecipeTypes().forEach(type -> {
			ResourceLocation uid = type.getUid();
			MachineKind kind = uid.getNamespace().equals("create") ? CREATE_TABS.get(uid.getPath()) : null;
			if (kind == null)
				return;
			for (BlockEntry<? extends Block> machine : ModMachines.of(kind))
				registration.addRecipeCatalyst(new ItemStack(machine.get()), type);
			if (kind == MachineKind.SAW)
				for (SawBlades blades : SawBlades.values())
					if (blades.cutsStone || !uid.getPath().equals("block_cutting"))
						registration.addRecipeCatalyst(new ItemStack(blades.item()), type);
		});
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime runtime) {
		// JEI's tag pages (Block Tags, Item Tags, Fluid Tags) list every block as made by its mineable tag, and sort
		// first, so a block's recipes opened on them rather than on what makes it: they are hidden (0.149.0). A tag's
		// members still show in the tooltip of anything that takes it
		for (String kind : List.of("block", "item", "fluid"))
			runtime.getRecipeManager().getRecipeType(new ResourceLocation("minecraft", "tag_recipes/" + kind))
				.ifPresent(runtime.getRecipeManager()::hideRecipeCategory);
		// clicking an item task in the quest book opens its recipes here (0.149.0)
		if (net.minecraftforge.fml.ModList.get().isLoaded("ftbquests"))
			QuestRecipes.install(runtime);
		// the items multiblocks are shown as are in no creative tab, which is where JEI's list comes from (0.70.0)
		runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
			ModAssembly.blueprints().stream().map(Blueprint::icon).toList());
		// Create's wooden bracket is no longer made: each wood has its own. (Steel rusted past its first stage is left
		// out of the creative tab, which is where JEI's list comes from, so it is never in it: ModCreativeTab.shown)
		runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
			List.of(AllBlocks.WOODEN_BRACKET.asStack()));
		// Power Grid's Blazing Acid is no longer made (0.40.0): the Battery takes salt water, and boards are etched in
		// ferric chloride
		Fluid acid = ForgeRegistries.FLUIDS.getValue(new ResourceLocation("powergrid", "acid"));
		if (acid != null && acid != Fluids.EMPTY) {
			runtime.getIngredientManager().removeIngredientsAtRuntime(ForgeTypes.FLUID_STACK,
				List.of(new FluidStack(acid, 1000)));
			ItemStack bucket = new ItemStack(acid.getBucket());
			if (!bucket.isEmpty())
				runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(bucket));
		}
		hideLeftovers(runtime);
		if (!RemixConfig.get(RemixConfig.COLD_FURNACES))
			return;
		var manager = runtime.getRecipeManager();
		manager.hideRecipeCategory(RecipeTypes.SMELTING);
		manager.hideRecipeCategory(RecipeTypes.BLASTING);
		manager.hideRecipeCategory(RecipeTypes.SMOKING);
		manager.hideRecipeCategory(RecipeTypes.FUELING);
	}

	/**
	 * What this mod has left behind (0.87.0, {@link Leftovers}) goes from the list: raw ores and Create's crushed ores,
	 * gone from the game, and vanilla's furnace, smoker and blast furnace while they are cold. So does every recipe on any
	 * tab that makes one of them, or has a slot that only something gone from the game fills (JEI keeps those otherwise,
	 * showing the hidden item in the slot). A salvaged Cold Furnace still makes a furnace minecart, so that stays.
	 */
	private static void hideLeftovers(IJeiRuntime runtime) {
		Set<Item> hidden = Leftovers.hidden(RemixConfig.get(RemixConfig.COLD_FURNACES));
		IIngredientManager ingredients = runtime.getIngredientManager();
		// only what JEI lists (Create already keeps the crushed ores of metals no mod here has out of it)
		List<ItemStack> listed = ingredients.getAllItemStacks().stream().filter(s -> hidden.contains(s.getItem())).toList();
		if (!listed.isEmpty())
			ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, listed);
		// a liquid goes with its bucket
		List<FluidStack> poured = ingredients.getAllIngredients(ForgeTypes.FLUID_STACK).stream()
			.filter(f -> Leftovers.isGone(new ItemStack(f.getFluid().getBucket()))).toList();
		if (!poured.isEmpty())
			ingredients.removeIngredientsAtRuntime(ForgeTypes.FLUID_STACK, poured);

		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null)
			return;
		RegistryAccess registries = connection.registryAccess();
		IRecipeManager recipes = runtime.getRecipeManager();
		recipes.createRecipeCategoryLookup().includeHidden().get()
			.forEach(category -> hideLeftoverRecipes(recipes, category.getRecipeType(), hidden, registries));
	}

	private static <T> void hideLeftoverRecipes(IRecipeManager recipes, mezz.jei.api.recipe.RecipeType<T> type,
		Set<Item> hidden, RegistryAccess registries) {
		List<T> leftover = recipes.createRecipeLookup(type).get()
			.filter(recipe -> recipe instanceof Recipe<?> r && Leftovers.needsOrMakes(r, hidden, registries))
			.toList();
		if (!leftover.isEmpty())
			recipes.hideRecipes(type, leftover);
	}
}
