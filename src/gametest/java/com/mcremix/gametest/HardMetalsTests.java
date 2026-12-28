package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;
import static com.mcremix.gametest.RefineryTests.chance;

import java.util.List;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.collections.ModdedBlocks;
import org.patryk3211.powergrid.config.ResistanceValues;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlock;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlockEntity;

import com.mcremix.McRemix;
import com.mcremix.crucible.AlloyingRecipe;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.electrolysis.ElectrolyserBlockEntity;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.CarbonMonoxideCloud;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.Etching;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.fluids.FluorineCloud;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.NickelCarbonylCloud;
import com.mcremix.hardmetals.ElementHeaterBlock;
import com.mcremix.hardmetals.ElementHeaterBlockEntity;
import com.mcremix.hardmetals.HeaterWire;
import com.mcremix.hardmetals.ManganeseNoduleBlock;
import com.mcremix.hardmetals.ManganeseNoduleFeature;
import com.mcremix.hardmetals.SinteringClampBlock;
import com.mcremix.hardmetals.SinteringClampBlockEntity;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.kiln.SteelFurnaceRecipe;
import com.mcremix.ores.ElementCaves;
import com.mcremix.pressurizer.VacuumSealingRecipe;
import com.mcremix.thermite.ThermiteRecipe;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModDyes;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModRefinery;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * The hard metals (0.127.0), the sixth stage of collecting every element, on the picks of cards 52 to 59: chromium and
 * manganese freed by thermite, cobalt out of what nodules and crude nickel leave, nickel by the Mond process, molybdenum,
 * its rhenium and tungsten reduced by hydrogen and sintered by a current, fluorine split in nickel. Their uses: the heat
 * ladder of heating elements (Power Grid's iron wire stops at Hot, nichrome at Searing, tungsten in argon goes on to
 * Blazing and burns out without it), the Sintering Clamp, and nickel's pipes, pumps and tanks, the only ones fluorine
 * doesn't eat. And the gases: fluorine burns, carbon monoxide smothers, nickel carbonyl withers, later.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class HardMetalsTests {

	/**
	 * The recipes, as the stage's routes need them: chromite roasted with soda ash, its chromate taken down by sulfur
	 * and the oxide burnt with aluminium; nodules leached heated in sulfuric acid, a cobalt residue one in four, soda ash
	 * bringing down the carbonates, fired Hot into the oxides; pentlandite roasted to its calcine, which hydrogen takes to
	 * crude nickel at Hot; carbon monoxide off carbon dioxide over coke at Searing, carrying crude nickel's nickel off in a
	 * vat as its carbonyl, which lays pellets down at Warm over an iron nugget or a pellet and gives its carbon monoxide
	 * back; nichrome of four nickel to a chromium, wire and coils; molybdenite roasted Hot, its fumes scrubbed for
	 * rhenium; the oxides and the perrhenate reduced by hydrogen at Blazing, Blazing and Searing; four powders pressed
	 * into a bar and sintered; fluorine split out of the bifluoride melt and sealed in nickel; molybdenite in crushed
	 * copper ore and wolframite in crushed tin ore.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theHardMetalRoutesAreInPlace(GameTestHelper h) {
		// chromium
		BasinRecipe chromate = mixing(h, "sodium_chromate");
		h.assertTrue(takes(chromate, ModHardMetals.CHROMITE.get()) && takes(chromate, ModItems.SODA_ASH.get())
			&& gives(chromate, ModHardMetals.SODIUM_CHROMATE.get()) && chromate.getRequiredHeat() == HeatCondition.HEATED,
			"chromite should roast with soda ash in a heated basin into sodium chromate");
		BasinRecipe green = mixing(h, "chromium_oxide");
		h.assertTrue(takes(green, ModHardMetals.SODIUM_CHROMATE.get()) && takes(green, ModDyes.SULFUR.get())
			&& gives(green, ModHardMetals.CHROMIUM_OXIDE.get()) && green.getRequiredHeat() == HeatCondition.HEATED,
			"sulfur should take sodium chromate down to chromium oxide in a heated basin");
		thermite(h, ModHardMetals.CHROMIUM_OXIDE.get(), ModHardMetals.CHROMIUM_THERMITE.get(),
			ModHardMetals.CHROMIUM_BUTTON.get());
		// manganese and cobalt, which comes out of Esoterra: Depths' cobaltite instead where its element caves are
		// (ElementCavesTests)
		boolean caves = ElementCaves.there();
		BasinRecipe nodules = mixing(h, caves ? "manganese_liquor_without_cobalt" : "manganese_liquor");
		h.assertTrue(takes(nodules, ModHardMetals.MANGANESE_NODULE.asItem())
			&& takes(nodules, Chemical.SULFURIC_ACID.stack(250)) && gives(nodules, Chemical.MANGANESE_LIQUOR, 250)
			&& (caves ? nodules.getRollableResults().isEmpty() : chance(nodules, ModHardMetals.COBALT_RESIDUE.get()) == .25f)
			&& nodules.getRequiredHeat() == HeatCondition.HEATED, "a nodule should leach heated in a quarter bucket of "
				+ "sulfuric acid, leaving a cobalt residue one time in four");
		carbonate(h, "manganese", Chemical.MANGANESE_LIQUOR, ModHardMetals.MANGANESE_CARBONATE.get(),
			ModHardMetals.MANGANESE_OXIDE.get());
		thermite(h, ModHardMetals.MANGANESE_OXIDE.get(), ModHardMetals.MANGANESE_THERMITE.get(),
			ModHardMetals.MANGANESE_BUTTON.get());
		if (!caves) {
			BasinRecipe residue = mixing(h, "cobalt_liquor");
			h.assertTrue(takes(residue, ModHardMetals.COBALT_RESIDUE.get()) && gives(residue, Chemical.COBALT_LIQUOR, 250)
				&& residue.getRequiredHeat() == HeatCondition.HEATED, "the cobalt residue should leach heated");
			carbonate(h, "cobalt", Chemical.COBALT_LIQUOR, ModHardMetals.COBALT_CARBONATE.get(),
				ModHardMetals.COBALT_OXIDE.get());
		}
		reduced(h, "cobalt_powder", ModHardMetals.COBALT_OXIDE.get(), HeatLevel.HOT, ModHardMetals.COBALT_POWDER.get());
		// nickel
		KilnProcessing calcine = KilnProcessing.find(h.getLevel(), ModHardMetals.PENTLANDITE.asStack()).orElseThrow();
		h.assertTrue(calcine.result().is(ModHardMetals.NICKEL_CALCINE.get()) && calcine.minHeat() == HeatLevel.HOT
			&& holds(calcine.byproduct(), Chemical.SULFUR_DIOXIDE, 100), "pentlandite should roast Hot into nickel "
				+ "calcine, giving off 100 mB of sulfur dioxide");
		reduced(h, "crude_nickel", ModHardMetals.NICKEL_CALCINE.get(), HeatLevel.HOT, ModHardMetals.CRUDE_NICKEL.get());
		SteelFurnaceRecipe monoxide = steelFurnace(h, "carbon_monoxide");
		h.assertTrue(monoxide.heat() == HeatLevel.SEARING && monoxide.catalyst() != null
			&& monoxide.catalyst().test(new ItemStack(item("esoterra_core:coal_coke")))
			&& takes(monoxide, Chemical.CARBON_DIOXIDE.stack(100)) && gives(monoxide, Chemical.CARBON_MONOXIDE, 200),
			"carbon dioxide over coke at Searing should come out as twice its volume of carbon monoxide");
		var mond = (ProcessingRecipe<?>) ours(h, "vat_mixing/nickel_carbonyl" + (caves ? "_without_cobalt" : ""));
		h.assertTrue(takes(mond, ModHardMetals.CRUDE_NICKEL.get()) && takes(mond, Chemical.CARBON_MONOXIDE.stack(400))
			&& gives(mond, Chemical.NICKEL_CARBONYL, 100)
			&& (caves ? mond.getRollableResults().isEmpty() : chance(mond, ModHardMetals.COBALT_RESIDUE.get()) == .25f),
			"carbon monoxide in a vat should carry crude nickel's nickel off as its carbonyl, a cobalt residue one time "
				+ "in four");
		SteelFurnaceRecipe pellet = steelFurnace(h, "nickel_pellet");
		h.assertTrue(pellet.heat() == HeatLevel.WARM && pellet.catalyst().test(ModHardMetals.NICKEL_PELLET.asStack())
			&& pellet.catalyst().test(new ItemStack(Items.IRON_NUGGET))
			&& takes(pellet, Chemical.NICKEL_CARBONYL.stack(100)) && gives(pellet, Chemical.CARBON_MONOXIDE, 400)
			&& pellet.deposit().is(ModHardMetals.NICKEL_PELLET.get()), "the carbonyl should lay a pellet down at Warm "
				+ "over a pellet or an iron nugget, giving its carbon monoxide back");
		h.assertTrue(((MeltingRecipe) ours(h, "melting/nickel_pellet")).getResult().isFluidEqual(MoltenMetal.NICKEL
			.stack(1)) && ((MeltingRecipe) ours(h, "melting/nickel_pellet")).getResult().getAmount() == 90,
			"a pellet should melt into an ingot's worth of nickel");
		AlloyingRecipe nichrome = (AlloyingRecipe) ours(h, "alloying/nichrome");
		h.assertTrue(nichrome.getHeat() == HeatLevel.BLAZING && nichrome.getFluids().size() == 1
			&& nichrome.getFluids().get(0).isFluidEqual(MoltenMetal.NICKEL.stack(1))
			&& nichrome.getFluids().get(0).getAmount() == 360 && nichrome.getItems().size() == 1
			&& nichrome.getItems().get(0).ingredient().test(ModHardMetals.CHROMIUM_BUTTON.asStack())
			&& nichrome.getResult().isFluidEqual(MoltenMetal.NICHROME.stack(1)) && nichrome.getResult().getAmount() == 450,
			"four ingots of nickel and a chromium button should melt together Blazing into five of nichrome");
		var wire = (ProcessingRecipe<?>) ours(h, "coiling/nichrome_wire");
		h.assertTrue(gives(wire, ModHardMetals.NICHROME_WIRE.get())
			&& wire.getRollableResults().get(0).getStack().getCount() == 4, "an ingot of nichrome should draw into 4 wire");
		var coil = (ProcessingRecipe<?>) ours(h, "coiling/nichrome_coil");
		h.assertTrue(takes(coil, ModOven.FIRE_BRICK.get()) && coil.getIngredients().size() == 5
			&& gives(coil, ModHardMetals.NICHROME_COIL.get()), "four nichrome wire wound on a fire brick should make a coil");
		for (var heater : List.of(ModHardMetals.NICHROME_HEATER, ModHardMetals.TUNGSTEN_HEATER)) {
			Recipe<?> made = ours(h, "mechanical_crafting/" + heater.getId().getPath());
			h.assertTrue(made.getResultItem(h.getLevel().registryAccess()).is(heater.asItem()), heater.getId()
				+ " should be put together on Mechanical Crafters");
		}
		// molybdenum, rhenium and tungsten
		KilnProcessing roasted = KilnProcessing.find(h.getLevel(), ModHardMetals.MOLYBDENITE.asStack()).orElseThrow();
		h.assertTrue(roasted.result().is(ModHardMetals.MOLYBDENUM_OXIDE.get()) && roasted.minHeat() == HeatLevel.HOT
			&& holds(roasted.byproduct(), Chemical.MOLYBDENITE_FUMES, 100), "molybdenite should roast Hot, its fumes "
				+ "carrying its rhenium off");
		var scrubbed = (ProcessingRecipe<?>) ours(h, "vat_mixing/rhenium_liquor");
		h.assertTrue(takes(scrubbed, Chemical.MOLYBDENITE_FUMES.stack(1000))
			&& gives(scrubbed, Chemical.RHENIUM_LIQUOR, 250) && gives(scrubbed, Chemical.SULFUR_DIOXIDE, 1000),
			"water in a vat should scrub a bucket of the fumes into rhenium liquor, letting the sulfur dioxide by");
		BasinRecipe perrhenate = mixing(h, "ammonium_perrhenate");
		h.assertTrue(takes(perrhenate, ModRefinery.AMMONIUM_CHLORIDE.get()) && takes(perrhenate,
			Chemical.RHENIUM_LIQUOR.stack(250)) && gives(perrhenate, ModHardMetals.AMMONIUM_PERRHENATE.get()),
			"ammonium chloride should bring ammonium perrhenate down out of the liquor");
		reduced(h, "molybdenum_powder", ModHardMetals.MOLYBDENUM_OXIDE.get(), HeatLevel.BLAZING,
			ModHardMetals.MOLYBDENUM_POWDER.get());
		reduced(h, "rhenium_powder", ModHardMetals.AMMONIUM_PERRHENATE.get(), HeatLevel.SEARING,
			ModHardMetals.RHENIUM_POWDER.get());
		BasinRecipe tungstate = mixing(h, "sodium_tungstate");
		h.assertTrue(takes(tungstate, ModHardMetals.WOLFRAMITE.get()) && takes(tungstate, ModItems.SODA_ASH.get())
			&& tungstate.getRequiredHeat() == HeatCondition.HEATED, "wolframite should fuse with soda ash heated");
		BasinRecipe yellow = mixing(h, "tungsten_oxide");
		h.assertTrue(takes(yellow, ModHardMetals.SODIUM_TUNGSTATE.get()) && takes(yellow,
			Chemical.HYDROCHLORIC_ACID.stack(250)) && gives(yellow, ModHardMetals.TUNGSTEN_OXIDE.get()),
			"hydrochloric acid should bring tungsten oxide down out of the tungstate");
		reduced(h, "tungsten_powder", ModHardMetals.TUNGSTEN_OXIDE.get(), HeatLevel.BLAZING,
			ModHardMetals.TUNGSTEN_POWDER.get());
		// the bars
		for (var bar : List.of(List.of(ModHardMetals.MOLYBDENUM_POWDER.get(), ModHardMetals.PRESSED_MOLYBDENUM_BAR.get(),
			ModHardMetals.MOLYBDENUM_BAR.get()), List.of(ModHardMetals.TUNGSTEN_POWDER.get(),
				ModHardMetals.PRESSED_TUNGSTEN_BAR.get(), ModHardMetals.TUNGSTEN_BAR.get()))) {
			var pressed = (ProcessingRecipe<?>) ours(h, "compacting/" + BuiltInRegistries.ITEM.getKey(bar.get(1))
				.getPath());
			h.assertTrue(pressed.getIngredients().size() == 4 && takes(pressed, bar.get(0)) && gives(pressed, bar.get(1)),
				"four powders should press into " + bar.get(1));
			SinteringRecipe sintered = SinteringRecipe.of(h.getLevel(), new ItemStack(bar.get(1))).orElseThrow();
			h.assertTrue(sintered.result().is(bar.get(2)), bar.get(1) + " should sinter into " + bar.get(2));
			h.assertTrue(SinteringRecipe.of(h.getLevel(), new ItemStack(bar.get(2))).isEmpty(), "a sintered bar is done");
		}
		SinteringRecipe tungsten = SinteringRecipe.of(h.getLevel(), ModHardMetals.PRESSED_TUNGSTEN_BAR.asStack())
			.orElseThrow(), molybdenum = SinteringRecipe.of(h.getLevel(), ModHardMetals.PRESSED_MOLYBDENUM_BAR.asStack())
				.orElseThrow();
		h.assertTrue(tungsten.energy() == 120000 && tungsten.minPower() == 2000 && molybdenum.energy() == 60000
			&& molybdenum.minPower() == 1000, "tungsten should take 120 kJ at 2 kW or more, molybdenum half that at 1 kW");
		var filament = (ProcessingRecipe<?>) ours(h, "coiling/tungsten_filament");
		h.assertTrue(takes(filament, ModHardMetals.TUNGSTEN_BAR.get())
			&& filament.getRollableResults().get(0).getStack().is(ModHardMetals.TUNGSTEN_FILAMENT.get())
			&& filament.getRollableResults().get(0).getStack().getCount() == 4, "a tungsten bar should draw into 4 "
				+ "filaments");
		// fluorine
		BasinRecipe fluoride = mixing(h, "potassium_fluoride");
		h.assertTrue(takes(fluoride, Chemical.HYDROFLUORIC_ACID.stack(250))
			&& gives(fluoride, ModHardMetals.POTASSIUM_FLUORIDE.get()), "molten potassium in hydrofluoric acid should "
				+ "give potassium fluoride");
		var melt = (ProcessingRecipe<?>) ours(h, "vat_mixing/potassium_bifluoride");
		h.assertTrue(takes(melt, ModHardMetals.POTASSIUM_FLUORIDE.get())
			&& takes(melt, Chemical.HYDROFLUORIC_ACID.stack(500)) && gives(melt, Chemical.POTASSIUM_BIFLUORIDE, 500),
			"potassium fluoride stirred into more acid in a vat should make the bifluoride melt");
		var split = (ProcessingRecipe<?>) ours(h, "electrolysis/fluorine");
		h.assertTrue(takes(split, Chemical.POTASSIUM_BIFLUORIDE.stack(5))
			&& takes(split, Chemical.HYDROFLUORIC_ACID.stack(100)) && gives(split, Chemical.FLUORINE, 50)
			&& gives(split, Chemical.HYDROGEN, 50) && split.getFluidResults().size() == 2,
			"a current should split the melt's acid into fluorine and hydrogen, wearing a little of the melt away");
		var sealed = (VacuumSealingRecipe) ours(h, "vacuum_sealing/fluorine_cylinder");
		h.assertTrue(sealed.sealed().is(ModHardMetals.FLUORINE_CYLINDER.get())
			&& sealed.gas().test(Chemical.FLUORINE.stack(100)) && sealed.gas().getRequiredAmount() == 100
			&& takes(sealed, ModHardMetals.NICKEL_CYLINDER.get()), "a Pressurizer should seal 100 mB of fluorine in a "
				+ "nickel cylinder");
		h.assertTrue(GT.craft(h, null, ModHardMetals.NICKEL_NUGGET.get(), null, null, ModHardMetals.NICKEL_SHEET.get(),
			null, null, ModHardMetals.NICKEL_SHEET.get(), null).is(ModHardMetals.NICKEL_CYLINDER.get()),
			"a nickel nugget over two sheets should make a nickel cylinder");
		// the gases
		for (Chemical gas : List.of(Chemical.CARBON_MONOXIDE, Chemical.NICKEL_CARBONYL, Chemical.FLUORINE,
			Chemical.MOLYBDENITE_FUMES))
			h.assertTrue(Chemical.isGas(gas.stack(1)), gas + " is a gas");
		// the ores
		h.assertTrue(chance((ProcessingRecipe<?>) ours(h, "crushing/chalcopyrite_ore"), ModHardMetals.MOLYBDENITE.get())
			== .15f, "crushed copper ore should turn up molybdenite now and then");
		Recipe<?> tin = h.getLevel().getRecipeManager().byKey(new ResourceLocation("create", "crushing/tin_ore"))
			.orElseThrow();
		h.assertTrue(chance((ProcessingRecipe<?>) tin, ModHardMetals.WOLFRAMITE.get()) == .15f
			&& chance((ProcessingRecipe<?>) tin, item("esoterra_core:native_bismuth")) == .15f,
			"crushed tin ore should turn up wolframite as it does native bismuth");
		h.succeed();
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.get(new ResourceLocation(id));
	}

	private static SteelFurnaceRecipe steelFurnace(GameTestHelper h, String name) {
		if (ours(h, "steel_furnace/" + name) instanceof SteelFurnaceRecipe recipe)
			return recipe;
		throw new IllegalStateException("steel_furnace/" + name + " should be a Steel Furnace recipe");
	}

	/** Hydrogen over {@code ore} lying in a Steel Furnace at {@code heat}, leaving {@code result} and water. */
	private static void reduced(GameTestHelper h, String name, Item ore, HeatLevel heat, Item result) {
		SteelFurnaceRecipe r = steelFurnace(h, name);
		h.assertTrue(r.heat() == heat && r.catalyst() != null && r.catalyst().test(new ItemStack(ore))
			&& takes(r, Chemical.HYDROGEN.stack(100)) && r.deposit().is(result), "hydrogen over " + ore + " at " + heat
				+ " should leave " + result);
	}

	/** Two oxides and an aluminium powder make a charge that burns into a button and an alumina. */
	private static void thermite(GameTestHelper h, Item oxide, Item charge, Item button) {
		ItemStack made = GT.craft(h, oxide, oxide, ModRefinery.ALUMINIUM_POWDER.get());
		h.assertTrue(made.is(charge), "two " + oxide + " and an aluminium powder should make " + charge + ", made "
			+ made);
		List<ItemStack> left = ThermiteRecipe.of(h.getLevel(), new ItemStack(charge)).orElseThrow().leavesAtMost();
		h.assertTrue(left.size() == 2 && left.get(0).is(button) && left.get(1).is(ModItems.ALUMINA.get()),
			charge + " should burn into " + button + " and an alumina, leaves " + left);
	}

	/** Soda ash brings a metal's carbonate down out of its liquor, and the carbonate fires Hot into its oxide. */
	private static void carbonate(GameTestHelper h, String metal, Chemical liquor, Item carbonate, Item oxide) {
		BasinRecipe down = mixing(h, metal + "_carbonate");
		h.assertTrue(takes(down, liquor.stack(250)) && takes(down, ModItems.SODA_ASH.get()) && gives(down, carbonate),
			"soda ash should bring " + carbonate + " down out of " + liquor);
		KilnProcessing fired = KilnProcessing.find(h.getLevel(), new ItemStack(carbonate)).orElseThrow();
		h.assertTrue(fired.result().is(oxide) && fired.minHeat() == HeatLevel.HOT
			&& holds(fired.byproduct(), Chemical.CARBON_DIOXIDE, 50), carbonate + " should fire Hot into " + oxide
				+ ", giving off its carbon dioxide");
	}

	// ---------------------------------------------------------------- the heat ladder

	/**
	 * Card 52's pick, the heat ladder of real heating elements. Held at about 1,400 °C, Power Grid's basin heater, wound
	 * of iron, gives a Furnace on it no more than Hot and shows a basin no more than kindled (heated); a Nichrome Heater
	 * at 1,300 °C gives Searing and kindled; a Tungsten Heater in argon gives Blazing and seething (superheated). At
	 * 700 °C all three show kindled, and the iron one is still Hot where the others are Searing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void eachElementHoldsOutAtItsOwnHeat(GameTestHelper h) {
		Block[] heaters = { ModdedBlocks.BASIN_HEATER.get(), ModHardMetals.NICHROME_HEATER.get(),
			ModHardMetals.TUNGSTEN_HEATER.get() };
		float[] hot = { 1400, 1300, 1400 };
		HeatLevel[] most = { HeatLevel.HOT, HeatLevel.SEARING, HeatLevel.BLAZING };
		HeatLevel[] atSevenHundred = { HeatLevel.HOT, HeatLevel.SEARING, HeatLevel.SEARING };
		BlazeBurnerBlock.HeatLevel[] shown = { BlazeBurnerBlock.HeatLevel.KINDLED, BlazeBurnerBlock.HeatLevel.KINDLED,
			BlazeBurnerBlock.HeatLevel.SEETHING };
		BlockPos[] kilns = new BlockPos[3], warm = new BlockPos[3];
		Object[] hotThermals = new Object[3], warmThermals = new Object[3];
		for (int i = 0; i < 3; i++) {
			kilns[i] = p(2 + 5 * i, 3, 3);
			warm[i] = p(2 + 5 * i, 3, 10);
			for (BlockPos kiln : new BlockPos[] { kilns[i], warm[i] }) {
				h.setBlock(kiln.below(), heaters[i]);
				h.setBlock(kiln, ModBlocks.KILN.getDefaultState());
				if (heaters[i] == ModHardMetals.TUNGSTEN_HEATER.get())
					argon(h, kiln.below()).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE);
			}
			hotThermals[i] = CompanionTests.thermal(h, kilns[i].below());
			warmThermals[i] = CompanionTests.thermal(h, warm[i].below());
		}
		h.onEachTick(() -> {
			for (int i = 0; i < 3; i++) {
				CompanionTests.setTemperature(hotThermals[i], hot[i]);
				CompanionTests.setTemperature(warmThermals[i], 700);
			}
		});
		h.runAtTickTime(40, () -> {
			for (int i = 0; i < 3; i++) {
				String name = heaters[i].getDescriptionId();
				BlockPos heater = kilns[i].below();
				h.assertTrue(HeatSources.heatAt(h.getLevel(), h.absolutePos(heater)) == most[i]
					&& KilnTests.kiln(h, kilns[i]).getHeat() == most[i], name + " at " + hot[i] + " C should give "
						+ most[i] + ", gives " + HeatSources.heatAt(h.getLevel(), h.absolutePos(heater)) + ", the Furnace "
						+ KilnTests.kiln(h, kilns[i]).getHeat());
				h.assertTrue(h.getBlockState(heater).getValue(BasinHeaterBlock.HEAT_LEVEL) == shown[i], name
					+ " should show a basin " + shown[i] + ", shows " + h.getBlockState(heater).getValue(
						BasinHeaterBlock.HEAT_LEVEL));
				h.assertTrue(KilnTests.kiln(h, warm[i]).getHeat() == atSevenHundred[i]
					&& h.getBlockState(warm[i].below()).getValue(BasinHeaterBlock.HEAT_LEVEL)
						== BlazeBurnerBlock.HeatLevel.KINDLED, name + " at 700 C should give " + atSevenHundred[i]
							+ " and show kindled, gives " + KilnTests.kiln(h, warm[i]).getHeat());
			}
			h.assertTrue(HeaterWire.of(heaters[0].defaultBlockState()) == HeaterWire.IRON
				&& HeaterWire.of(ModHardMetals.NICHROME_HEATER.getDefaultState()) == HeaterWire.NICHROME,
				"Power Grid's heater is iron-wound, the Nichrome Heater nichrome");
			h.assertFalse(((ElementHeaterBlockEntity) h.getBlockEntity(kilns[2].below())).burnt(),
				"in argon the tungsten heater should hold out");
			h.succeed();
		});
	}

	/** What a pipe on a heater's {@code side} reaches: its argon, on a tungsten heater; else nothing. */
	@Nullable
	private static IFluidHandler argon(GameTestHelper h, BlockPos heater, Direction side) {
		return h.getBlockEntity(heater).getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
	}

	private static IFluidHandler argon(GameTestHelper h, BlockPos heater) {
		IFluidHandler tank = argon(h, heater, Direction.NORTH);
		if (tank == null)
			throw new IllegalStateException("a tungsten heater should take argon at its side");
		return tank;
	}

	/**
	 * Hot and dry, a Tungsten Heater smokes for two seconds and burns out: it gives no heat and shows a basin none. One
	 * in argon breathes a mB of it a second and holds out; a cold one breathes none. It takes argon at its sides and
	 * underneath, never at its top, and only argon; a Nichrome Heater takes none. A Tungsten Filament mends a burnt-out
	 * one and is used up; on one not burnt out, it does nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aDryTungstenHeaterBurnsOutAndAFilamentMendsIt(GameTestHelper h) {
		BlockPos dry = p(3, 2, 4), wet = p(9, 2, 4), cold = p(3, 2, 10), nichrome = p(9, 2, 10);
		for (BlockPos at : new BlockPos[] { dry, wet, cold })
			h.setBlock(at, ModHardMetals.TUNGSTEN_HEATER.get());
		h.setBlock(nichrome, ModHardMetals.NICHROME_HEATER.get());
		h.assertTrue(argon(h, wet, Direction.UP) == null, "its top should take no argon: the basin stands there");
		h.assertTrue(argon(h, wet, Direction.DOWN) != null && argon(h, wet, Direction.EAST) != null,
			"it should take argon underneath and at its sides");
		h.assertTrue(argon(h, wet).fill(Chemical.NITROGEN.stack(100), FluidAction.SIMULATE) == 0,
			"it should take only argon");
		argon(h, wet).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE);
		argon(h, cold).fill(Chemical.ARGON.stack(500), FluidAction.EXECUTE);
		h.assertTrue(argon(h, nichrome, Direction.NORTH) == null, "a Nichrome Heater needs no argon and takes none");
		Object dryThermal = CompanionTests.thermal(h, dry), wetThermal = CompanionTests.thermal(h, wet);
		h.onEachTick(() -> {
			CompanionTests.setTemperature(dryThermal, 1400);
			CompanionTests.setTemperature(wetThermal, 1400);
		});
		ElementHeaterBlockEntity wetHeater = (ElementHeaterBlockEntity) h.getBlockEntity(wet);
		ElementHeaterBlockEntity coldHeater = (ElementHeaterBlockEntity) h.getBlockEntity(cold);
		h.runAtTickTime(ElementHeaterBlockEntity.BURN_TICKS - 10, () -> h.assertFalse(burnt(h, dry),
			"it should smoke a while before it burns out"));
		h.runAtTickTime(ElementHeaterBlockEntity.BURN_TICKS + 40, () -> {
			h.assertTrue(burnt(h, dry), "hot and dry, it should have burnt out");
			h.assertTrue(HeatSources.heatAt(h.getLevel(), h.absolutePos(dry)) == HeatLevel.COLD
				&& h.getBlockState(dry).getValue(BasinHeaterBlock.HEAT_LEVEL) == BlazeBurnerBlock.HeatLevel.NONE,
				"burnt out, it should give no heat, however hot it still is");
			h.assertFalse(burnt(h, wet), "in argon it should hold out");
			int left = wetHeater.argon().getFluidAmount();
			h.assertTrue(left < 1000 && left >= 990, "hot, it should breathe a mB of argon a second, has " + left);
			h.assertTrue(coldHeater.argon().getFluidAmount() == 500, "cold, it should breathe none");
			// broken, a burnt-out one comes away burnt out and says so, so a new one can't be had for nothing
			List<ItemStack> drops = Block.getDrops(h.getBlockState(dry), h.getLevel(), h.absolutePos(dry),
				h.getBlockEntity(dry));
			h.assertTrue(drops.size() == 1 && drops.get(0).is(ModHardMetals.TUNGSTEN_HEATER.get().asItem())
				&& "true".equals(drops.get(0).getOrCreateTagElement("BlockStateTag").getString("burnt")),
				"broken, a burnt-out heater should come away burnt out: " + drops);
			h.assertTrue(drops.get(0).getTooltipLines(null, net.minecraft.world.item.TooltipFlag.NORMAL).stream()
				.anyMatch(line -> line.getString().startsWith("Burnt out")), "a burnt-out heater should say so");
			TestPlayer player = GT.player(h, dry.west(2));
			GT.click(h, player, wet, Direction.WEST, .5, ModHardMetals.TUNGSTEN_FILAMENT.asStack(2));
			h.assertTrue(player.getMainHandItem().getCount() == 2, "on one not burnt out, a filament should do nothing");
			GT.click(h, player, dry, Direction.WEST, .5, player.getMainHandItem());
			h.assertFalse(burnt(h, dry), "a Tungsten Filament should mend it");
			h.assertTrue(player.getMainHandItem().getCount() == 1, "mending it should use a filament");
			h.succeed();
		});
	}

	private static boolean burnt(GameTestHelper h, BlockPos at) {
		return h.getBlockState(at).getValue(ElementHeaterBlock.BURNT);
	}

	/**
	 * On a real circuit: a creative voltage source driving a Tungsten Heater with about two and a half times a basin
	 * heater's rated power runs it past 1,200 °C, and in argon it superheats the basin on it. A second, with no argon,
	 * burns out; its element gone, no current passes and it cools.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aPoweredTungstenHeaterSuperheatsABasinInArgon(GameTestHelper h) {
		BlockPos heater = p(3, 2, 3), basin = heater.above(), source = p(8, 2, 3);
		BlockPos dry = p(3, 2, 10), drySource = p(8, 2, 10);
		h.setBlock(heater, ModHardMetals.TUNGSTEN_HEATER.get());
		h.setBlock(basin, AllBlocks.BASIN.getDefaultState());
		h.setBlock(dry, ModHardMetals.TUNGSTEN_HEATER.get());
		argon(h, heater).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE);
		float volts = volts(BasinHeaterBlockEntity.power() * 1450 / 578f);
		for (BlockPos[] pair : new BlockPos[][] { { source, heater }, { drySource, dry } }) {
			ElectrolysisTests.source(h, pair[0], volts);
			ElectrolysisTests.wire(h, pair[0], 0, pair[1], 0);
			ElectrolysisTests.wire(h, pair[0], 1, pair[1], 1);
		}
		ElementHeaterBlockEntity lit = (ElementHeaterBlockEntity) h.getBlockEntity(heater);
		ElementHeaterBlockEntity burning = (ElementHeaterBlockEntity) h.getBlockEntity(dry);
		float[] hottest = { 0 };
		h.onEachTick(() -> hottest[0] = Math.max(hottest[0], burning.celsius()));
		h.succeedWhen(() -> {
			h.assertTrue(lit.celsius() >= 1200 && h.getBlockState(heater).getValue(BasinHeaterBlock.HEAT_LEVEL)
				== BlazeBurnerBlock.HeatLevel.SEETHING, "waiting for the heater in argon to pass 1200 C and seethe: "
					+ Math.round(lit.celsius()) + " C at " + volts + " V");
			h.assertTrue(BasinBlockEntity.getHeatLevelOf(h.getBlockState(heater)) == BlazeBurnerBlock.HeatLevel.SEETHING
				&& HeatSources.heatAt(h.getLevel(), h.absolutePos(heater)) == HeatLevel.BLAZING,
				"a basin on it should be superheated, and it should read Blazing");
			h.assertTrue(burnt(h, dry) && hottest[0] >= ElementHeaterBlockEntity.BREATHES_AT, "waiting for the dry one "
				+ "to burn out, at " + Math.round(burning.celsius()) + " C");
			h.assertTrue(burning.celsius() < 100, "burnt out, it should pass no current and cool, at "
				+ Math.round(burning.celsius()) + " C");
		});
	}

	/** The volts that put {@code watts} through a basin heater, or a heater or clamp of the same resistance. */
	static float volts(float watts) {
		return (float) Math.sqrt(watts * ResistanceValues.get(ModdedBlocks.BASIN_HEATER.get()));
	}

	// ---------------------------------------------------------------- the Sintering Clamp

	/**
	 * Card 56's pick. A pressed molybdenum bar fed in as a funnel feeds it, with 4 kW through it, sinters in 15 seconds,
	 * glowing as it goes; it can't be taken out pressed, and a second bar can't go in beside it. Sintered, a funnel takes
	 * it out. A pressed tungsten bar with 1.5 kW through it, short of the 2 kW it needs, only glows: it takes no energy.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 500)
	public static void aClampSintersABarWithEnoughPowerThroughIt(GameTestHelper h) {
		BlockPos clamp = p(3, 2, 3), source = p(8, 2, 3), weak = p(3, 2, 10), weakSource = p(8, 2, 10);
		h.setBlock(clamp, ModHardMetals.SINTERING_CLAMP.get());
		h.setBlock(weak, ModHardMetals.SINTERING_CLAMP.get());
		IItemHandler jaws = jaws(h, clamp), weakJaws = jaws(h, weak);
		h.assertTrue(jaws.insertItem(0, ModHardMetals.MOLYBDENUM_POWDER.asStack(), false).getCount() == 1,
			"only a pressed bar should go into the jaws");
		h.assertTrue(jaws.insertItem(0, ModHardMetals.PRESSED_MOLYBDENUM_BAR.asStack(2), false).getCount() == 1,
			"one pressed bar should go in, and no second beside it");
		h.assertTrue(jaws.extractItem(0, 1, false).isEmpty(), "a pressed bar shouldn't come out on its own");
		weakJaws.insertItem(0, ModHardMetals.PRESSED_TUNGSTEN_BAR.asStack(), false);
		ElectrolysisTests.source(h, source, volts(4000));
		ElectrolysisTests.source(h, weakSource, volts(1500));
		for (BlockPos[] pair : new BlockPos[][] { { source, clamp }, { weakSource, weak } }) {
			ElectrolysisTests.wire(h, pair[0], 0, pair[1], 0);
			ElectrolysisTests.wire(h, pair[0], 1, pair[1], 1);
		}
		SinteringClampBlockEntity sintering = (SinteringClampBlockEntity) h.getBlockEntity(clamp);
		SinteringClampBlockEntity glowing = (SinteringClampBlockEntity) h.getBlockEntity(weak);
		boolean[] litWhilePressed = { false };
		h.onEachTick(() -> {
			if (sintering.recipe().isPresent() && h.getBlockState(clamp).getValue(SinteringClampBlock.LIT))
				litWhilePressed[0] = true;
		});
		h.runAtTickTime(200, () -> h.assertTrue(sintering.bar().is(ModHardMetals.PRESSED_MOLYBDENUM_BAR.get()),
			"at about 4 kW, 60 kJ should take 15 seconds, not ten: " + sintering.energy() + " J at " + sintering.watts()
				+ " W"));
		h.succeedWhen(() -> {
			h.assertTrue(sintering.bar().is(ModHardMetals.MOLYBDENUM_BAR.get()), "waiting for the bar to sinter: "
				+ Math.round(sintering.energy()) + " J at " + Math.round(sintering.watts()) + " W");
			h.assertTrue(litWhilePressed[0], "it should have glowed while it sintered");
			h.assertTrue(h.getBlockState(clamp).getValue(SinteringClampBlock.BAR) == SinteringClampBlock.Bar.SINTERED,
				"the clamp should show a sintered bar");
			h.assertTrue(glowing.bar().is(ModHardMetals.PRESSED_TUNGSTEN_BAR.get()) && glowing.energy() == 0
				&& glowing.watts() > SinteringClampBlockEntity.GLOW_POWER && glowing.watts() < 2000
				&& h.getBlockState(weak).getValue(SinteringClampBlock.LIT), "short of 2 kW a tungsten bar should only "
					+ "glow, at " + Math.round(glowing.watts()) + " W with " + glowing.energy() + " J");
			ItemStack out = jaws.extractItem(0, 1, false);
			h.assertTrue(out.is(ModHardMetals.MOLYBDENUM_BAR.get()) && sintering.bar().isEmpty(),
				"a funnel should take the sintered bar out, took " + out);
		});
	}

	private static IItemHandler jaws(GameTestHelper h, BlockPos at) {
		return h.getBlockEntity(at).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
			.orElseThrow(IllegalStateException::new);
	}

	/** By hand: a pressed bar clamps, an empty hand takes it out, and a bar taken out part done starts over. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBarIsClampedAndTakenOutByHand(GameTestHelper h) {
		BlockPos clamp = p(4, 2, 4);
		h.setBlock(clamp, ModHardMetals.SINTERING_CLAMP.get());
		SinteringClampBlockEntity jaws = (SinteringClampBlockEntity) h.getBlockEntity(clamp);
		TestPlayer player = GT.player(h, clamp.west(2));
		GT.click(h, player, clamp, Direction.UP, .5, ModHardMetals.PRESSED_TUNGSTEN_BAR.asStack(2));
		h.assertTrue(jaws.bar().is(ModHardMetals.PRESSED_TUNGSTEN_BAR.get())
			&& player.getMainHandItem().getCount() == 1, "a pressed bar in hand should clamp, one of the two");
		h.assertTrue(h.getBlockState(clamp).getValue(SinteringClampBlock.BAR) == SinteringClampBlock.Bar.PRESSED,
			"the clamp should show a pressed bar");
		// the hand emptied for the click: the bar left over in it is put aside
		GT.click(h, player, clamp, Direction.UP, .5, ItemStack.EMPTY);
		h.assertTrue(jaws.bar().isEmpty() && GT.count(player, ModHardMetals.PRESSED_TUNGSTEN_BAR.get()) == 1,
			"an empty hand should take the bar back out");
		h.assertTrue(jaws.energy() == 0 && h.getBlockState(clamp).getValue(SinteringClampBlock.BAR)
			== SinteringClampBlock.Bar.NONE, "emptied, it should hold nothing and show nothing");
		h.succeed();
	}

	// ---------------------------------------------------------------- nickel and fluorine

	/**
	 * Card 55's pick: fluorine eats every pipe, pump and tank but nickel's, Create's copper ones, its spout and drain,
	 * and PVC as well; it etches glass. A copper tank of it gives way in a few seconds where a nickel tank keeps its own.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void fluorineEatsEveryPartButNickels(GameTestHelper h) {
		Fluid fluorine = Chemical.FLUORINE.fluid();
		for (var part : List.of(ModFluidBlocks.pipes(), ModFluidBlocks.pumps(), ModFluidBlocks.tanks()))
			for (var entry : part) {
				BlockState state = entry.get().defaultBlockState();
				boolean nickel = FluidPartMaterial.of(state) == FluidPartMaterial.NICKEL;
				h.assertTrue(FluidHeat.attacks(state, fluorine) != nickel, entry.getId() + (nickel
					? " should hold fluorine" : " should be eaten by fluorine"));
			}
		for (Block create : List.of(AllBlocks.FLUID_PIPE.get(), AllBlocks.MECHANICAL_PUMP.get(),
			AllBlocks.FLUID_TANK.get(), AllBlocks.SPOUT.get(), AllBlocks.ITEM_DRAIN.get(), ModFluidBlocks.PVC_PIPE.get()))
			h.assertTrue(FluidHeat.attacks(create.defaultBlockState(), fluorine), create.getDescriptionId()
				+ " should be eaten by fluorine");
		h.assertFalse(FluidHeat.attacks(FluidPartTests.tank(FluidPartMaterial.NICKEL).defaultBlockState(),
			Chemical.HYDROFLUORIC_ACID.fluid()) || FluidHeat.attacks(AllBlocks.FLUID_TANK.getDefaultState(),
				Chemical.HYDROFLUORIC_ACID.fluid()), "hydrofluoric acid eats glass, not metal");
		h.assertTrue(Etching.etchesGlass(new FluidStack(fluorine, 1)), "fluorine should etch glass");
		BlockPos copper = p(3, 2, 3), nickel = p(11, 2, 11);
		h.setBlock(copper, AllBlocks.FLUID_TANK.getDefaultState());
		h.setBlock(nickel, FluidPartTests.tank(FluidPartMaterial.NICKEL));
		FluidPartTests.fill(h, copper, fluorine, 250);
		FluidPartTests.fill(h, nickel, fluorine, 250);
		h.runAtTickTime(20, () -> GT.assertIs(h, copper, AllBlocks.FLUID_TANK.get()));
		h.runAtTickTime(180, () -> {
			GT.assertNotIs(h, copper, AllBlocks.FLUID_TANK.get());
			GT.assertIs(h, nickel, FluidPartTests.tank(FluidPartMaterial.NICKEL));
			h.assertTrue(FluidPartTests.tankAt(h, nickel).getTankInventory().getFluidAmount() == 250,
				"the nickel tank should keep its fluorine");
			h.succeed();
		});
	}

	/**
	 * The fluorine cell: an Electrolyser on the side of a vat of nickel tanks, wired across a source, splits the acid in
	 * the bifluoride melt into fluorine and hydrogen, which the vat keeps. The melt stays for the next batch but for a
	 * little worn away each time, so topping it up with acid keeps it going, and the nickel tank stands with fluorine in
	 * it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 700)
	public static void anElectrolyserOnANickelVatFreesFluorine(GameTestHelper h) {
		BlockPos tank = p(4, 3, 4), at = p(3, 3, 4), sourceAt = p(1, 2, 4);
		Block nickel = FluidPartTests.tank(FluidPartMaterial.NICKEL);
		h.setBlock(tank.below(), AllBlocks.ANDESITE_SCAFFOLD.getDefaultState());
		h.setBlock(tank, nickel);
		ElectrolyserBlockEntity cell = ElectrolysisTests.electrolyser(h, at, Direction.EAST);
		ElectrolysisTests.feed(h, at, ElectrolysisTests.electrode(), ElectrolysisTests.electrode());
		ElectrolysisTests.source(h, sourceAt, ElectrolysisTests.VOLTS);
		ElectrolysisTests.wireUp(h, sourceAt, at);
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(ElectrolysisTests.vat(h, tank) != null, "the nickel tank should make a vat"))
			.thenExecute(() -> {
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				h.assertTrue(pipes.fill(Chemical.POTASSIUM_BIFLUORIDE.stack(500), FluidAction.EXECUTE) == 500
					&& pipes.fill(Chemical.HYDROFLUORIC_ACID.stack(1000), FluidAction.EXECUTE) == 1000,
					"the melt and the acid should go in");
			})
			.thenWaitUntil(() -> {
				int fluorine = ElectrolysisTests.amount(ElectrolysisTests.fluids(h.getBlockEntity(tank)), Chemical.FLUORINE);
				h.assertTrue(fluorine >= 250, "waiting for fluorine: " + fluorine + " mB, " + cell.status());
			})
			.thenExecute(() -> {
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				int fluorine = ElectrolysisTests.amount(pipes, Chemical.FLUORINE), batches = fluorine / 50;
				h.assertTrue(fluorine % 50 == 0 && ElectrolysisTests.amount(pipes, Chemical.HYDROGEN) == fluorine,
					"each batch should give 50 mB of fluorine and 50 of hydrogen, gave " + fluorine + " and "
						+ ElectrolysisTests.amount(pipes, Chemical.HYDROGEN));
				int melt = ElectrolysisTests.amount(pipes, Chemical.POTASSIUM_BIFLUORIDE);
				int acid = ElectrolysisTests.amount(pipes, Chemical.HYDROFLUORIC_ACID);
				h.assertTrue(melt == 500 - 5 * batches && acid == 1000 - 100 * batches, batches + " batches should "
					+ "leave " + (500 - 5 * batches) + " mB of melt and " + (1000 - 100 * batches) + " of acid, left "
					+ melt + " and " + acid);
				GT.assertIs(h, tank, nickel);
				h.assertTrue(h.getLevel().getEntitiesOfClass(FluorineCloud.class,
					new net.minecraft.world.phys.AABB(h.absolutePos(p(0, 0, 0)), h.absolutePos(p(16, 16, 16))))
					.isEmpty(), "a vat should keep its fluorine");
			})
			.thenSucceed();
	}

	/**
	 * Carbon dioxide piped into a Searing Steel Furnace over coke in its chamber comes out as twice as much carbon
	 * monoxide (CO2 + C -> 2 CO), for the Mond process; the coke stays to work the next.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void carbonDioxideOverCokeGivesCarbonMonoxide(GameTestHelper h) {
		// fuel gas at 2 mB a tick burns Searing (EarthsTests)
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.fed(h, p(4, 2, 4), Chemical.FUEL_GAS.stack(2),
			Chemical.CARBON_DIOXIDE.stack(100));
		furnace.insertIntoChamber(new ItemStack(ModItems.COAL_COKE.get()));
		h.succeedWhen(() -> {
			h.assertTrue(holds(furnace.product(0), Chemical.CARBON_MONOXIDE, 200), "waiting for 200 mB of carbon "
				+ "monoxide: " + furnace.job() + " at " + furnace.getHeat() + ", " + of(furnace.product(0)));
			h.assertTrue(furnace.getChamberItem(0).is(ModItems.COAL_COKE.get()), "the coke should stay");
		});
	}

	/**
	 * Carbonyl piped into a Steel Furnace over an iron nugget, Warm or hotter, lays a nickel pellet down in its tray and
	 * gives its carbon monoxide back into its product tank; the nugget stays, to seed the next.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void carbonylLaysNickelDownOverANugget(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModBlocks.STEEL_FURNACE.getDefaultState());
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.furnace(h, at);
		furnace.insertIntoChamber(new ItemStack(Items.IRON_NUGGET));
		h.assertTrue(SteelFurnaceTests.pipes(furnace).fill(Chemical.NICKEL_CARBONYL.stack(100), FluidAction.EXECUTE)
			== 100, "the carbonyl should go in");
		h.onEachTick(() -> {
			SteelFurnaceTests.burner(furnace).fill(Chemical.WOOD_SPIRIT.stack(2), FluidAction.EXECUTE);
			SteelFurnaceTests.keepLit(furnace);
		});
		h.succeedWhen(() -> {
			IItemHandler tray = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST)
				.orElseThrow(IllegalStateException::new);
			int pellets = 0;
			for (int slot = 0; slot < tray.getSlots(); slot++)
				if (tray.getStackInSlot(slot).is(ModHardMetals.NICKEL_PELLET.get()))
					pellets += tray.getStackInSlot(slot).getCount();
			h.assertTrue(pellets == 1 && holds(furnace.product(0), Chemical.CARBON_MONOXIDE, 400), "waiting for a "
				+ "pellet and 400 mB of carbon monoxide: " + furnace.job() + " at " + furnace.getHeat() + ", "
				+ of(furnace.product(0)));
			h.assertTrue(furnace.getChamberItem(0).is(Items.IRON_NUGGET), "the nugget should stay, to seed the next");
		});
	}

	// ---------------------------------------------------------------- the gases

	/**
	 * Fluorine let loose burns what breathes it and sets fire to what burns under it; carbon monoxide slows, weakens and
	 * poisons a little. Nickel carbonyl only tires at first (card 54's pick): a long Wither sets in twenty seconds after
	 * the last breath of it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 560)
	public static void fluorineBurnsCarbonMonoxideSmothersAndCarbonylWithersLater(GameTestHelper h) {
		BlockPos burnt = p(3, 2, 3), smothered = p(12, 2, 3), withered = p(8, 2, 12);
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				h.setBlock(burnt.offset(dx, -1, dz), Blocks.OAK_PLANKS);
		Mob a = h.spawnWithNoFreeWill(EntityType.PIG, burnt);
		Mob b = h.spawnWithNoFreeWill(EntityType.PIG, smothered);
		Mob c = h.spawnWithNoFreeWill(EntityType.PIG, withered);
		ServerLevel level = h.getLevel();
		Gases.escape(level, h.absoluteVec(Vec3.atBottomCenterOf(burnt)), List.of(Chemical.FLUORINE.stack(1000)));
		h.assertTrue(!level.getEntitiesOfClass(FluorineCloud.class, new net.minecraft.world.phys.AABB(h.absolutePos(
			burnt)).inflate(2)).isEmpty(), "fluorine let loose should hang as a cloud");
		CarbonMonoxideCloud.release(level, h.absoluteVec(Vec3.atBottomCenterOf(smothered)), 250);
		NickelCarbonylCloud.release(level, h.absoluteVec(Vec3.atBottomCenterOf(withered)), 50);
		h.runAtTickTime(110, () -> {
			h.assertTrue(!a.isAlive() || a.getHealth() < a.getMaxHealth(), "fluorine should burn the pig");
			boolean fire = false;
			for (int dx = -2; dx <= 2; dx++)
				for (int dz = -2; dz <= 2; dz++)
					fire |= h.getBlockState(burnt.offset(dx, 0, dz)).is(Blocks.FIRE);
			h.assertTrue(fire, "fluorine should set the planks under it alight");
			h.assertTrue(b.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && b.hasEffect(MobEffects.WEAKNESS),
				"carbon monoxide should slow and weaken the pig");
			h.assertTrue(c.hasEffect(MobEffects.WEAKNESS) && !c.hasEffect(MobEffects.WITHER)
				&& NickelCarbonylCloud.dose(c) > 0, "nickel carbonyl should only tire the pig at first, with Wither "
					+ "to come");
		});
		h.runAtTickTime(300, () -> h.assertFalse(c.hasEffect(MobEffects.WITHER), "the Wither should wait"));
		h.runAtTickTime(540, () -> {
			h.assertTrue(c.hasEffect(MobEffects.WITHER) && NickelCarbonylCloud.dose(c) == 0,
				"twenty seconds after its last breath, the Wither should have set in");
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- manganese nodules

	/**
	 * Card 58's pick: nodules lie on the floor of the deep ocean only, under at least twelve blocks of still water, as
	 * the feature reads a column of it; not under eleven, not under kelp or running water. In the world, a nodule set
	 * down goes in water if there is water there; one used on a block of them adds one, up to three; broken by hand, the
	 * block gives back every nodule in it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void nodulesLieOnlyUnderDeepStillWater(GameTestHelper h) {
		BlockPos floor = new BlockPos(0, 1, 0);
		h.assertTrue(ManganeseNoduleFeature.liesOn(column(12, null), floor)
			&& ManganeseNoduleFeature.deepEnough(column(12, null), floor), "under twelve blocks of still water a "
				+ "nodule should lie");
		h.assertFalse(ManganeseNoduleFeature.deepEnough(column(11, null), floor), "not under eleven");
		h.assertFalse(ManganeseNoduleFeature.liesOn(column(12, Blocks.KELP.defaultBlockState()), floor),
			"not where kelp grows");
		h.assertFalse(ManganeseNoduleFeature.liesOn(column(12, Blocks.WATER.defaultBlockState()
			.setValue(LiquidBlock.LEVEL, 3)), floor), "not in running water");
		BlockPos at = p(4, 2, 4);
		TestPlayer player = GT.player(h, at.west(2));
		GT.click(h, player, at.below(), Direction.UP, .5, ModHardMetals.MANGANESE_NODULE.asStack(3));
		h.assertTrue(h.getBlockState(at).is(ModHardMetals.MANGANESE_NODULE.get())
			&& !h.getBlockState(at).getValue(ManganeseNoduleBlock.WATERLOGGED), "a nodule should go down on dry ground");
		GT.click(h, player, at, Direction.UP, .5, player.getMainHandItem());
		GT.click(h, player, at, Direction.UP, .5, player.getMainHandItem());
		h.assertTrue(h.getBlockState(at).getValue(ManganeseNoduleBlock.PIECES) == 3, "two more on it should make three");
		List<ItemStack> drops = GT.breakWith(h, at, ItemStack.EMPTY);
		h.assertTrue(drops.stream().filter(s -> s.is(ModHardMetals.MANGANESE_NODULE.asItem()))
			.mapToInt(ItemStack::getCount).sum() == 3, "broken, it should give back all three, gave " + drops);
		h.succeed();
	}

	/** A column at x 0, z 0: stone up to y 0, then {@code atFloor} at y 1 if given, water up to y {@code depth}. */
	private static BlockGetter column(int depth, @Nullable BlockState atFloor) {
		return new BlockGetter() {
			@Override
			@Nullable
			public BlockEntity getBlockEntity(BlockPos pos) {
				return null;
			}

			@Override
			public BlockState getBlockState(BlockPos pos) {
				if (pos.getX() != 0 || pos.getZ() != 0 || pos.getY() <= 0)
					return Blocks.STONE.defaultBlockState();
				if (pos.getY() == 1 && atFloor != null)
					return atFloor;
				return pos.getY() <= depth ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
			}

			@Override
			public FluidState getFluidState(BlockPos pos) {
				return getBlockState(pos).getFluidState();
			}

			@Override
			public int getHeight() {
				return 384;
			}

			@Override
			public int getMinBuildHeight() {
				return -64;
			}
		};
	}
}
