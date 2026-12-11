package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.ArrayList;
import java.util.List;

import org.patryk3211.powergrid.electricity.battery.SimpleBatterySpec;
import org.patryk3211.powergrid.electricity.creative.CreativeSourceBlockEntity;

import com.mcremix.McRemix;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.fluids.AlkaliMetalBlock;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.EthyleneOxideCloud;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.PhosphorusPentafluorideCloud;
import com.mcremix.column.SteelCondenserBlockEntity;
import com.mcremix.electrolysis.Gases;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceRecipe;
import com.mcremix.pegmatites.LithiumBatteryBlock;
import com.mcremix.pegmatites.LithiumBatteryBlockEntity;
import com.mcremix.pegmatites.LithiumBlock;
import com.mcremix.pressurizer.PressurizingRecipe;
import com.mcremix.pressurizer.VacuumSealingRecipe;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModPegmatites;
import com.mcremix.registry.ModSilicon;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The pegmatites (0.128.0), the seventh stage of collecting every element, on the picks of cards 61 to 69: lithium out
 * of spodumene, roasted Searing, leached, brought down as its carbonate and split molten as its chloride; rubidium and
 * caesium crystallised as alums out of lepidolite and pollucite, taken to their chlorides and boiled out by molten
 * calcium. Lithium fizzes away in water, rubidium goes off harder than potassium and caesium as hard as TNT, and both
 * burn in air. Their use, the lithium battery: eight Batteries in one, the real cell's chemistry, a charge past full
 * turned to heat and a runaway that burns it to a shell and heats the battery beside it.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PegmatiteTests {

	/**
	 * Lithium's route: spodumene fired Searing (raw spodumene doesn't leach), leached heated in sulfuric acid, soda ash
	 * bringing the carbonate down, hydrochloric acid turning that to the chloride and carbon dioxide, the chloride melted
	 * and split into molten lithium and chlorine; ingots, nuggets and blocks crafted as any metal's.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void lithiumComesOutOfSpodumene(GameTestHelper h) {
		KilnProcessing roasted = KilnProcessing.find(h.getLevel(), ModPegmatites.SPODUMENE.asStack()).orElseThrow();
		h.assertTrue(roasted.result().is(ModPegmatites.ROASTED_SPODUMENE.get()) && roasted.minHeat() == HeatLevel.SEARING,
			"spodumene should fire Searing into roasted spodumene");
		BasinRecipe liquor = mixing(h, "lithium_liquor");
		h.assertTrue(takes(liquor, ModPegmatites.ROASTED_SPODUMENE.get()) && !takes(liquor, ModPegmatites.SPODUMENE.get())
			&& takes(liquor, Chemical.SULFURIC_ACID.stack(250)) && gives(liquor, Chemical.LITHIUM_LIQUOR, 250)
			&& liquor.getRequiredHeat() == HeatCondition.HEATED, "roasted spodumene, and only roasted, should leach "
				+ "heated in sulfuric acid into lithium liquor");
		BasinRecipe carbonate = mixing(h, "lithium_carbonate");
		h.assertTrue(takes(carbonate, Chemical.LITHIUM_LIQUOR.stack(250)) && takes(carbonate, ModItems.SODA_ASH.get())
			&& gives(carbonate, ModPegmatites.LITHIUM_CARBONATE.get())
			&& carbonate.getRequiredHeat() == HeatCondition.HEATED, "soda ash should bring lithium carbonate down");
		BasinRecipe chloride = mixing(h, "lithium_chloride");
		h.assertTrue(takes(chloride, ModPegmatites.LITHIUM_CARBONATE.get())
			&& takes(chloride, Chemical.HYDROCHLORIC_ACID.stack(250)) && gives(chloride, ModPegmatites.LITHIUM_CHLORIDE.get())
			&& gives(chloride, Chemical.CARBON_DIOXIDE, 50), "hydrochloric acid should turn the carbonate into the "
				+ "chloride, giving off carbon dioxide");
		MeltingRecipe melted = (MeltingRecipe) ours(h, "melting/lithium_chloride");
		h.assertTrue(melted.getResult().isFluidEqual(Chemical.MOLTEN_LITHIUM_CHLORIDE.stack(1))
			&& melted.getResult().getAmount() == 100, "the crucible should melt lithium chloride");
		var split = (ProcessingRecipe<?>) ours(h, "electrolysis/molten_lithium_chloride");
		h.assertTrue(takes(split, Chemical.MOLTEN_LITHIUM_CHLORIDE.stack(100)) && gives(split, Chemical.CHLORINE, 50)
			&& split.getFluidResults().stream().anyMatch(f -> f.isFluidEqual(MoltenMetal.LITHIUM.stack(1))
				&& f.getAmount() == 45), "a current should split the melt into molten lithium and chlorine");
		Item ingot = ModPegmatites.LITHIUM_INGOT.get();
		h.assertTrue(GT.craft(h, ingot, ingot, ingot, ingot, ingot, ingot, ingot, ingot, ingot)
			.is(ModPegmatites.LITHIUM_BLOCK.asItem()), "nine ingots should make a block of lithium");
		h.assertTrue(GT.craft(h, ingot).is(ModPegmatites.LITHIUM_NUGGET.get()) && GT.craft(h, ingot).getCount() == 9,
			"an ingot should break into nine nuggets");
		h.assertTrue(((MeltingRecipe) ours(h, "melting/lithium_ingot")).getResult().isFluidEqual(MoltenMetal.LITHIUM
			.stack(1)), "an ingot should melt back into molten lithium");
		h.assertTrue(GT.craft(h, ModOres.PEGMATITE.get(), ModOres.PEGMATITE.get(), null,
			ModOres.PEGMATITE.get(), ModOres.PEGMATITE.get()).is(ModPegmatites.POLISHED_PEGMATITE.asItem()),
			"four pegmatite should polish into polished pegmatite");
		h.assertTrue(ours(h, "stonecutting/pegmatite_wall_from_pegmatite") != null
			&& ours(h, "stonecutting/polished_pegmatite_slab_from_polished_pegmatite") != null,
			"pegmatite should cut as granite does");
		h.succeed();
	}

	/**
	 * Rubidium's and caesium's: lepidolite leached heated, its liquor settling out a mixed alum and giving back lithium
	 * liquor; the mixed alum dissolved in hot water settling rubidium alum and potash alum, which fires Searing into
	 * alumina; pollucite's liquor settling caesium alum at once. Slaked lime takes each alum to its hydroxide, leaving
	 * aluminium hydroxide; hydrochloric acid, heated, to its chloride; and molten calcium in a Searing Steel Furnace
	 * boils the metal off as vapour, leaving molten calcium chloride. A Pressurizer seals ten millibuckets of each in an
	 * ampoule.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void rubidiumAndCaesiumCrystalliseAsAlums(GameTestHelper h) {
		BasinRecipe lepidolite = mixing(h, "lepidolite_liquor");
		h.assertTrue(takes(lepidolite, ModPegmatites.LEPIDOLITE.get()) && takes(lepidolite, Chemical.SULFURIC_ACID.stack(250))
			&& gives(lepidolite, Chemical.LEPIDOLITE_LIQUOR, 250) && lepidolite.getRequiredHeat() == HeatCondition.HEATED,
			"lepidolite should leach heated in sulfuric acid");
		var mixed = (ProcessingRecipe<?>) ours(h, "settling/mixed_alum");
		h.assertTrue(takes(mixed, Chemical.LEPIDOLITE_LIQUOR.stack(250)) && gives(mixed, ModPegmatites.MIXED_ALUM.get())
			&& gives(mixed, Chemical.LITHIUM_LIQUOR, 100), "its liquor should settle a mixed alum, giving back lithium "
				+ "liquor");
		BasinRecipe dissolved = mixing(h, "alum_liquor");
		h.assertTrue(takes(dissolved, ModPegmatites.MIXED_ALUM.get()) && gives(dissolved, Chemical.ALUM_LIQUOR, 250)
			&& dissolved.getRequiredHeat() == HeatCondition.HEATED, "the mixed alum should dissolve in hot water");
		var parted = (ProcessingRecipe<?>) ours(h, "settling/rubidium_alum");
		h.assertTrue(takes(parted, Chemical.ALUM_LIQUOR.stack(250)) && gives(parted, ModPegmatites.RUBIDIUM_ALUM.get())
			&& gives(parted, ModPegmatites.POTASH_ALUM.get()), "the alum liquor should settle rubidium alum and potash alum");
		KilnProcessing burnt = KilnProcessing.find(h.getLevel(), ModPegmatites.POTASH_ALUM.asStack()).orElseThrow();
		h.assertTrue(burnt.result().is(ModItems.ALUMINA.get()) && burnt.minHeat() == HeatLevel.SEARING
			&& holds(burnt.byproduct(), Chemical.SULFUR_TRIOXIDE, 100), "potash alum should fire Searing into alumina, "
				+ "giving off sulfur trioxide");
		BasinRecipe pollucite = mixing(h, "pollucite_liquor");
		h.assertTrue(takes(pollucite, ModPegmatites.POLLUCITE.get()) && gives(pollucite, Chemical.POLLUCITE_LIQUOR, 250)
			&& pollucite.getRequiredHeat() == HeatCondition.HEATED, "pollucite should leach heated in sulfuric acid");
		var caesiumAlum = (ProcessingRecipe<?>) ours(h, "settling/caesium_alum");
		h.assertTrue(takes(caesiumAlum, Chemical.POLLUCITE_LIQUOR.stack(250))
			&& gives(caesiumAlum, ModPegmatites.CAESIUM_ALUM.get()), "pollucite's liquor should settle caesium alum");
		metal(h, "rubidium", ModPegmatites.RUBIDIUM_ALUM.get(), Chemical.RUBIDIUM_HYDROXIDE,
			ModPegmatites.RUBIDIUM_CHLORIDE.get(), Chemical.RUBIDIUM_VAPOUR, Chemical.MOLTEN_RUBIDIUM,
			ModPegmatites.RUBIDIUM_AMPOULE.get());
		metal(h, "caesium", ModPegmatites.CAESIUM_ALUM.get(), Chemical.CAESIUM_HYDROXIDE,
			ModPegmatites.CAESIUM_CHLORIDE.get(), Chemical.CAESIUM_VAPOUR, Chemical.MOLTEN_CAESIUM,
			ModPegmatites.CAESIUM_AMPOULE.get());
		h.succeed();
	}

	/** One heavy alkali's road from its alum to its ampoule. */
	private static void metal(GameTestHelper h, String name, Item alum, Chemical hydroxide, Item chloride, Chemical vapour,
		Chemical molten, Item ampoule) {
		BasinRecipe limed = mixing(h, name + "_hydroxide");
		h.assertTrue(takes(limed, alum) && takes(limed, ModItems.SLAKED_LIME.get()) && gives(limed, hydroxide, 250)
			&& gives(limed, ModItems.ALUMINIUM_HYDROXIDE.get()), "slaked lime should take " + alum + " to " + hydroxide
				+ ", leaving aluminium hydroxide");
		BasinRecipe salted = mixing(h, name + "_chloride");
		h.assertTrue(takes(salted, hydroxide.stack(250)) && takes(salted, Chemical.HYDROCHLORIC_ACID.stack(250))
			&& gives(salted, chloride) && salted.getRequiredHeat() == HeatCondition.HEATED,
			"hydrochloric acid, heated, should turn " + hydroxide + " into " + chloride);
		if (!(ours(h, "steel_furnace/" + name) instanceof SteelFurnaceRecipe boiled))
			throw new GameTestAssertException("steel_furnace/" + name + " should be a Steel Furnace recipe");
		h.assertTrue(boiled.heat() == HeatLevel.SEARING && boiled.catalyst() != null
			&& boiled.catalyst().test(new ItemStack(chloride)) && takes(boiled, MoltenMetal.CALCIUM.stack(50))
			&& gives(boiled, vapour, 50) && gives(boiled, Chemical.MOLTEN_CALCIUM_CHLORIDE, 50),
			"molten calcium over " + chloride + " in a Searing Steel Furnace should boil " + vapour + " off");
		var sealed = (VacuumSealingRecipe) ours(h, "vacuum_sealing/" + name + "_ampoule");
		h.assertTrue(sealed.sealed().is(ampoule) && sealed.gas().test(molten.stack(10))
			&& sealed.gas().getRequiredAmount() == 10 && takes(sealed, Items.GLASS_BOTTLE), "a Pressurizer should seal "
				+ "10 mB of " + molten + " in a glass bottle into " + ampoule);
	}

	/**
	 * The cell (card 67's pick): lithium carbonate and cobalt oxide ground and fired Searing into lithium cobalt oxide,
	 * spread on aluminium sheet; petroleum coke on copper sheet; polyethylene pellets pressed into film; the four wound
	 * by the Coil Winder. The electrolyte: hydrofluoric acid taking the carbonate to the fluoride; fluorine over red
	 * phosphorus in a Pressurizer for the pentafluoride, which the fluoride takes up in a vat; ethylene and oxygen over
	 * silver at Warm for ethylene oxide, which takes up carbon dioxide in a vat; the salt mixed into that. A roll goes
	 * round the line once into a cell, and an aluminium casing three times, two cells and a nickel sheet a time, into a
	 * lithium battery. A burnt shell crushes back into cobalt oxide.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theCellIsTheRealOne(GameTestHelper h) {
		var access = h.getLevel().registryAccess();
		BasinRecipe blend = mixing(h, "lithium_cobalt_blend");
		h.assertTrue(takes(blend, ModPegmatites.LITHIUM_CARBONATE.get()) && takes(blend, ModHardMetals.COBALT_OXIDE.get())
			&& gives(blend, ModPegmatites.LITHIUM_COBALT_BLEND.get()), "the carbonate and cobalt oxide should grind "
				+ "together");
		KilnProcessing fired = KilnProcessing.find(h.getLevel(), ModPegmatites.LITHIUM_COBALT_BLEND.asStack())
			.orElseThrow();
		h.assertTrue(fired.result().is(ModPegmatites.LITHIUM_COBALT_OXIDE.get()) && fired.minHeat() == HeatLevel.SEARING
			&& holds(fired.byproduct(), Chemical.CARBON_DIOXIDE, 50), "the blend should fire Searing into lithium "
				+ "cobalt oxide");
		h.assertTrue(PowerGridRecipeTests.takes(ours(h, "deploying/cathode_sheet"), item("aluminium_sheet"))
			&& PowerGridRecipeTests.takes(ours(h, "deploying/cathode_sheet"), ModPegmatites.LITHIUM_COBALT_OXIDE.asStack())
			&& ours(h, "deploying/cathode_sheet").getResultItem(access).is(ModPegmatites.CATHODE_SHEET.get()),
			"a Deployer should coat aluminium sheet with the oxide");
		h.assertTrue(PowerGridRecipeTests.takes(ours(h, "deploying/anode_sheet"), new ItemStack(BuiltInRegistries.ITEM.get(
			new ResourceLocation("create", "copper_sheet"))))
			&& PowerGridRecipeTests.takes(ours(h, "deploying/anode_sheet"), item("petroleum_coke"))
			&& ours(h, "deploying/anode_sheet").getResultItem(access).is(ModPegmatites.ANODE_SHEET.get()),
			"a Deployer should coat copper sheet with petroleum coke");
		h.assertTrue(PowerGridRecipeTests.takes(ours(h, "pressing/separator_film"), ModItems.POLYETHYLENE_PELLETS.asStack())
			&& ours(h, "pressing/separator_film").getResultItem(access).is(ModPegmatites.SEPARATOR_FILM.get()),
			"a press should flatten polyethylene pellets into separator film");
		var roll = (ProcessingRecipe<?>) ours(h, "coiling/jelly_roll");
		h.assertTrue(roll.getIngredients().size() == 4 && takes(roll, ModPegmatites.CATHODE_SHEET.get())
			&& takes(roll, ModPegmatites.ANODE_SHEET.get()) && takes(roll, ModPegmatites.SEPARATOR_FILM.get())
			&& gives(roll, ModPegmatites.JELLY_ROLL.get()), "the Coil Winder should roll two plates and two films up");
		BasinRecipe fluoride = mixing(h, "lithium_fluoride");
		h.assertTrue(takes(fluoride, ModPegmatites.LITHIUM_CARBONATE.get())
			&& takes(fluoride, Chemical.HYDROFLUORIC_ACID.stack(250)) && gives(fluoride, ModPegmatites.LITHIUM_FLUORIDE.get()),
			"hydrofluoric acid should take the carbonate to the fluoride");
		var burnt = (PressurizingRecipe) ours(h, "pressurizing/phosphorus_pentafluoride");
		h.assertTrue(burnt.catalyst().test(ModSilicon.RED_PHOSPHORUS.asStack()) && burnt.feed().test(Chemical.FLUORINE
			.stack(250)) && gives(burnt, Chemical.PHOSPHORUS_PENTAFLUORIDE, 100), "fluorine over red phosphorus in a "
				+ "Pressurizer should make phosphorus pentafluoride");
		var salt = (ProcessingRecipe<?>) ours(h, "vat_mixing/lithium_hexafluorophosphate");
		h.assertTrue(takes(salt, ModPegmatites.LITHIUM_FLUORIDE.get())
			&& takes(salt, Chemical.PHOSPHORUS_PENTAFLUORIDE.stack(100))
			&& gives(salt, ModPegmatites.LITHIUM_HEXAFLUOROPHOSPHATE.get()), "the fluoride should take the gas up in a vat");
		if (!(ours(h, "steel_furnace/ethylene_oxide") instanceof SteelFurnaceRecipe oxide))
			throw new GameTestAssertException("ethylene oxide should come out of a Steel Furnace");
		h.assertTrue(oxide.heat() == HeatLevel.WARM && oxide.catalyst().test(item("silver_ingot"))
			&& takes(oxide, Chemical.ETHYLENE.stack(250)) && takes(oxide, Chemical.OXYGEN.stack(125))
			&& gives(oxide, Chemical.ETHYLENE_OXIDE, 250), "ethylene and oxygen over silver at Warm should make "
				+ "ethylene oxide");
		var solvent = (ProcessingRecipe<?>) ours(h, "vat_mixing/ethylene_carbonate");
		h.assertTrue(takes(solvent, Chemical.ETHYLENE_OXIDE.stack(250)) && takes(solvent, Chemical.CARBON_DIOXIDE.stack(250))
			&& gives(solvent, Chemical.ETHYLENE_CARBONATE, 250), "ethylene oxide should take up carbon dioxide in a vat");
		BasinRecipe electrolyte = mixing(h, "lithium_electrolyte");
		h.assertTrue(takes(electrolyte, ModPegmatites.LITHIUM_HEXAFLUOROPHOSPHATE.get())
			&& takes(electrolyte, Chemical.ETHYLENE_CARBONATE.stack(250))
			&& gives(electrolyte, Chemical.LITHIUM_ELECTROLYTE, 250), "the salt should mix into ethylene carbonate");
		var cell = (SequencedAssemblyRecipe) ours(h, "sequenced_assembly/lithium_cell");
		List<SequencedRecipe<?>> canned = cell.getSequence();
		h.assertTrue(cell.getIngredient().test(ModPegmatites.JELLY_ROLL.asStack()) && cell.getLoops() == 1
			&& cell.getResultItem(access).is(ModPegmatites.LITHIUM_CELL.get()) && canned.size() == 3
			&& canned.get(0).getRecipe() instanceof DeployerApplicationRecipe
			&& PowerGridRecipeTests.takes(canned.get(0).getRecipe(), item("aluminium_sheet"))
			&& canned.get(1).getRecipe().getFluidIngredients().stream().anyMatch(f -> f.test(Chemical.LITHIUM_ELECTROLYTE
				.stack(50)) && f.getRequiredAmount() == 50) && canned.get(2).getRecipe() instanceof PressingRecipe,
			"a jelly roll should be canned in aluminium, filled with 50 mB of electrolyte and pressed shut");
		var pack = (SequencedAssemblyRecipe) ours(h, "sequenced_assembly/lithium_battery");
		List<SequencedRecipe<?>> packed = pack.getSequence();
		h.assertTrue(pack.getIngredient().test(item("aluminium_casing")) && pack.getLoops() == 3
			&& pack.getResultItem(access).is(ModPegmatites.LITHIUM_BATTERY.asItem()) && packed.size() == 3
			&& PowerGridRecipeTests.takes(packed.get(0).getRecipe(), ModPegmatites.LITHIUM_CELL.asStack())
			&& PowerGridRecipeTests.takes(packed.get(1).getRecipe(), ModPegmatites.LITHIUM_CELL.asStack())
			&& PowerGridRecipeTests.takes(packed.get(2).getRecipe(), ModHardMetals.NICKEL_SHEET.asStack()),
			"an aluminium casing should take six cells and three nickel sheets into a lithium battery");
		var crushed = (ProcessingRecipe<?>) ours(h, "crushing/burnt_lithium_battery");
		h.assertTrue(takes(crushed, ModPegmatites.BURNT_LITHIUM_BATTERY.asItem())
			&& gives(crushed, ModHardMetals.COBALT_OXIDE.get()), "a burnt shell should crush back into cobalt oxide");
		h.succeed();
	}

	private static ItemStack item(String path) {
		return new ItemStack(BuiltInRegistries.ITEM.get(McRemix.asResource(path)));
	}

	// ---------------------------------------------------------------- in water and in air

	/**
	 * Card 63's pick, the alkali ladder. Lithium fizzes: two ingots dropped in water fizz away a piece a second and leave
	 * nothing, one on dry ground keeps; molten lithium meeting water fizzes away rather than setting; a block of it by
	 * water is eaten away, and a dry one isn't.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void lithiumFizzesAwayInWater(GameTestHelper h) {
		BlockPos pool = p(3, 2, 3), dry = p(10, 2, 10), spill = p(3, 2, 10), wet = p(10, 2, 3), kept = p(12, 2, 6);
		for (int y = 2; y <= 3; y++) {
			for (Direction d : Direction.Plane.HORIZONTAL)
				h.setBlock(pool.above(y - 2).relative(d), Blocks.GLASS);
			h.setBlock(pool.above(y - 2), Blocks.WATER);
		}
		ItemEntity ingots = h.spawnItem(ModPegmatites.LITHIUM_INGOT.get(), 3.5f, 4.2f, 3.5f);
		ingots.setItem(new ItemStack(ModPegmatites.LITHIUM_INGOT.get(), 2));
		ItemEntity ingot = h.spawnItem(ModPegmatites.LITHIUM_INGOT.get(), 10.5f, 2.2f, 10.5f);
		// molten lithium poured beside water, walled in glass
		h.setBlock(spill.north(), Blocks.GLASS);
		h.setBlock(spill.south(), Blocks.GLASS);
		h.setBlock(spill.west(), Blocks.WATER);
		h.setBlock(spill, ModFluids.molten(MoltenMetal.LITHIUM).block().getDefaultState());
		// a block of it with water against it, and one without
		h.setBlock(wet, ModPegmatites.LITHIUM_BLOCK.get());
		h.setBlock(wet.east(), Blocks.WATER);
		h.setBlock(kept, ModPegmatites.LITHIUM_BLOCK.get());
		h.runAtTickTime(5, () -> {
			BlockState there = h.getBlockState(spill);
			h.assertTrue(!there.is(ModFluids.molten(MoltenMetal.LITHIUM).block().get())
				&& !there.is(BuiltInRegistries.BLOCK.get(McRemix.asResource("rough_lithium"))),
				"molten lithium meeting water should fizz away, not set: " + there);
			h.assertBlockPresent(Blocks.GLASS, spill.north());
			ServerLevel level = h.getLevel();
			RandomSource random = RandomSource.create(7);
			LithiumBlock block = ModPegmatites.LITHIUM_BLOCK.get();
			for (int i = 0; i < 40 && h.getBlockState(wet).is(block); i++)
				block.randomTick(h.getBlockState(wet), level, h.absolutePos(wet), random);
			for (int i = 0; i < 40; i++)
				block.randomTick(h.getBlockState(kept), level, h.absolutePos(kept), random);
			h.assertFalse(h.getBlockState(wet).is(block), "water against a block of lithium should eat it away");
			h.assertBlockPresent(block, kept);
		});
		h.succeedWhen(() -> {
			h.assertTrue(!ingots.isAlive(), "waiting for the two ingots in water to fizz away, "
				+ (ingots.isAlive() ? ingots.getItem().getCount() + " left" : "gone"));
			h.assertTrue(ingot.isAlive() && ingot.getItem().getCount() == 1, "an ingot on dry ground should keep");
		});
	}

	/**
	 * Rubidium meeting water goes off harder than potassium (a pig the same way from each is hurt more), breaking
	 * nothing. Poured out in the air, a pool of it burns away.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void rubidiumBangsHarderThanPotassium(GameTestHelper h) {
		BlockPos rubidiumAt = p(2, 2, 3), potassiumAt = p(2, 2, 12), burning = p(13, 2, 13);
		BlockPos[] at = { rubidiumAt, potassiumAt };
		Chemical[] metals = { Chemical.MOLTEN_RUBIDIUM, Chemical.MOLTEN_POTASSIUM };
		Mob[] pigs = new Mob[2];
		for (int i = 0; i < 2; i++) {
			h.setBlock(at[i].north(), Blocks.GLASS);
			h.setBlock(at[i].south(), Blocks.GLASS);
			// five blocks off: near the edge of potassium's reach, well inside rubidium's
			pigs[i] = h.spawnWithNoFreeWill(EntityType.PIG, at[i].east(5));
		}
		for (int i = 0; i < 2; i++) {
			h.setBlock(at[i].west(), Blocks.WATER);
			h.setBlock(at[i], ModFluids.chemical(metals[i]).block().getDefaultState());
		}
		h.setBlock(burning, ModFluids.chemical(Chemical.MOLTEN_RUBIDIUM).block().getDefaultState());
		h.runAtTickTime(10, () -> {
			for (int i = 0; i < 2; i++) {
				h.assertTrue(!h.getBlockState(at[i]).is(ModFluids.chemical(metals[i]).block().get()),
					metals[i].id + " should have gone off");
				h.assertBlockPresent(Blocks.GLASS, at[i].north());
				h.assertBlockPresent(Blocks.GLASS, at[i].south());
			}
			float rubidium = pigs[0].isAlive() ? pigs[0].getHealth() : 0,
				potassium = pigs[1].isAlive() ? pigs[1].getHealth() : 0;
			h.assertTrue(rubidium < potassium, "the rubidium should hurt its pig more than potassium: " + rubidium
				+ " health left to " + potassium);
		});
		h.succeedWhen(() -> h.assertTrue(!h.getBlockState(burning).is(ModFluids.chemical(Chemical.MOLTEN_RUBIDIUM).block()
			.get()), "waiting for the rubidium poured out in the air to burn away"));
	}

	/**
	 * Water reaching a pool of caesium already burning sets it off at once, not at its next flicker: the burning keeps a
	 * tick waiting half a second ahead, which would otherwise hold back the one the water asks for.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void waterSetsOffBurningCaesiumAtOnce(GameTestHelper h) {
		BlockPos at = p(8, 2, 8);
		BlockState caesium = ModFluids.chemical(Chemical.MOLTEN_CAESIUM).block().getDefaultState();
		h.setBlock(at.north(), Blocks.GLASS);
		h.setBlock(at, caesium);
		h.startSequence()
			.thenIdle(3)
			.thenExecute(() -> {
				// it flickered once at tick 1, and next at 11; one time in ten that first flicker burnt it away
				if (!h.getBlockState(at).is(caesium.getBlock()))
					h.setBlock(at, caesium);
				h.setBlock(at.west(), Blocks.WATER);
			})
			.thenIdle(3)
			.thenExecute(() -> {
				h.assertTrue(!h.getBlockState(at).is(caesium.getBlock()), "caesium should go off as water reaches it");
				h.assertTrue(!h.getBlockState(at.north()).is(Blocks.GLASS), "it should have gone off already, breaking "
					+ "the glass");
			})
			.thenSucceed();
	}

	/** Caesium meeting water goes off as hard as TNT, and breaks the glass beside it. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void caesiumBlastsLikeTnt(GameTestHelper h) {
		BlockPos at = p(8, 2, 8);
		h.setBlock(at.north(), Blocks.GLASS);
		h.setBlock(at.south(), Blocks.GLASS);
		h.setBlock(at.west(), Blocks.WATER);
		h.setBlock(at, ModFluids.chemical(Chemical.MOLTEN_CAESIUM).block().getDefaultState());
		h.runAtTickTime(10, () -> {
			h.assertTrue(!h.getBlockState(at).is(ModFluids.chemical(Chemical.MOLTEN_CAESIUM).block().get()),
				"caesium should have gone off");
			h.assertTrue(!h.getBlockState(at.north()).is(Blocks.GLASS) && !h.getBlockState(at.south()).is(Blocks.GLASS),
				"caesium should break the glass beside it");
			h.succeed();
		});
	}

	/**
	 * A steel condenser cools rubidium and caesium vapour into the molten metals, as it does potassium's; let loose, the
	 * vapours burn off, ethylene oxide hangs as a cloud that sickens and weakens, and phosphorus pentafluoride fumes
	 * into a cloud too.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void theVapoursCondenseAndTheGasesSicken(GameTestHelper h) {
		SteelCondenserBlockEntity rubidium = ColumnTests.condenser(h, p(4, 2, 4), Direction.Axis.X, ColumnTests.water());
		SteelCondenserBlockEntity caesium = ColumnTests.condenser(h, p(4, 2, 10), Direction.Axis.X, ColumnTests.water());
		h.assertTrue(GlassLabTests.fluids(rubidium, Direction.WEST).fill(Chemical.RUBIDIUM_VAPOUR.stack(250),
			FluidAction.EXECUTE) == 250 && GlassLabTests.fluids(caesium, Direction.WEST)
				.fill(Chemical.CAESIUM_VAPOUR.stack(250), FluidAction.EXECUTE) == 250, "a condenser should take the vapours");
		ServerLevel level = h.getLevel();
		BlockPos sick = p(12, 2, 4), fumed = p(12, 2, 12);
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, sick);
		Gases.escape(level, h.absoluteVec(Vec3.atBottomCenterOf(sick)), List.of(Chemical.ETHYLENE_OXIDE.stack(500)));
		Gases.escape(level, h.absoluteVec(Vec3.atBottomCenterOf(fumed)),
			List.of(Chemical.PHOSPHORUS_PENTAFLUORIDE.stack(500)));
		h.assertTrue(!level.getEntitiesOfClass(EthyleneOxideCloud.class, new AABB(h.absolutePos(sick)).inflate(2)).isEmpty()
			&& !level.getEntitiesOfClass(PhosphorusPentafluorideCloud.class, new AABB(h.absolutePos(fumed)).inflate(2))
				.isEmpty(), "both gases let loose should hang as clouds");
		h.succeedWhen(() -> {
			FluidStack a = GlassLabTests.fluids(rubidium, Direction.EAST).drain(1000, FluidAction.SIMULATE),
				b = GlassLabTests.fluids(caesium, Direction.EAST).drain(1000, FluidAction.SIMULATE);
			h.assertTrue(holds(a, Chemical.MOLTEN_RUBIDIUM, 250) && holds(b, Chemical.MOLTEN_CAESIUM, 250),
				"waiting for the vapours to cool into molten rubidium and caesium, have " + ColumnTests.of(a) + " and "
					+ ColumnTests.of(b));
			h.assertTrue(pig.hasEffect(MobEffects.WEAKNESS) && pig.hasEffect(MobEffects.CONFUSION),
				"ethylene oxide should sicken and weaken the pig");
		});
	}

	// ---------------------------------------------------------------- the battery

	/**
	 * Card 64's pick: a block holds eight times Power Grid's Battery and comes 30% charged, as lithium batteries ship. Its
	 * voltage holds nearly flat from a tenth to nine tenths, 12.6 V full and 9 V empty, and its resistance is a fiftieth
	 * of an ohm until the last few hundredths.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void itHoldsEightBatteriesAndShipsAtThirtyPercent(GameTestHelper h) {
		SimpleBatterySpec ours = LithiumBatteryBlock.SPEC, theirs = SimpleBatterySpec.ACID_BATTERY;
		h.assertTrue(Math.abs(ours.getMaxCharge() - 8 * theirs.getMaxCharge()) < 1,
			"a block should hold eight times Power Grid's Battery, not " + ours.getMaxCharge());
		h.assertTrue(Math.abs(ours.getInitialCharge() - .3f * ours.getMaxCharge()) < 1, "it should come 30% charged");
		h.assertTrue(Math.abs(ours.calculateVoltage(1f) - 12.6f) < .01f && Math.abs(ours.calculateVoltage(0f) - 9f) < .01f
			&& ours.calculateVoltage(.9f) - ours.calculateVoltage(.1f) < 1.01f, "its voltage should run 12.6 V full to 9 V "
				+ "empty, nearly flat between");
		h.assertTrue(ours.calculateResistance(.5f) < .03f && ours.calculateResistance(0f) > 2f,
			"its resistance should stay low until nearly empty");
		BlockPos at = p(3, 2, 3);
		h.setBlock(at, ModPegmatites.LITHIUM_BATTERY.get());
		h.runAtTickTime(5, () -> {
			LithiumBatteryBlockEntity battery = battery(h, at);
			h.assertTrue(Math.abs(battery.getEnergy() - .3 * battery.getCapacity()) < 2,
				"a battery set down should be 30% charged, is at " + battery.getEnergy() + " of " + battery.getCapacity());
			h.assertTrue(goggles(battery).contains("[esoterra_core.goggles.lithium_battery.charge]"), goggles(battery));
			h.succeed();
		});
	}

	/**
	 * Card 66's pick: nothing in it stops a charge. A full battery on a 13 V supply turns what the supply pushes in into
	 * heat, and its goggles say it is being charged past full, while one on its own, full too, stays as cool as it was.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aChargePastFullTurnsToHeat(GameTestHelper h) {
		BlockPos at = p(2, 2, 3), source = at.south(6), alone = p(10, 2, 3);
		h.setBlock(at, ModPegmatites.LITHIUM_BATTERY.get());
		h.setBlock(alone, ModPegmatites.LITHIUM_BATTERY.get());
		ElectrolysisTests.source(h, source, 13);
		ElectrolysisTests.wireUp(h, source, at);
		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> {
				for (BlockPos pos : List.of(at, alone))
					battery(h, pos).setEnergy(battery(h, pos).getCapacity());
			})
			.thenIdle(100)
			.thenExecute(() -> {
				LithiumBatteryBlockEntity charged = battery(h, at), cool = battery(h, alone);
				h.assertTrue(charged.temperature() > cool.temperature() + 2, "a full battery charged on should heat up: "
					+ charged.temperature() + " °C against " + cool.temperature());
				h.assertTrue(charged.isOvercharged() && !cool.isOvercharged(), "only the one on the supply is charged past "
					+ "full");
				h.assertTrue(charged.getEnergy() <= charged.getCapacity() + 1, "the charge past full goes into heat, not "
					+ "into the battery");
				h.assertTrue(goggles(charged).contains("[esoterra_core.goggles.lithium_battery.overcharged]"),
					goggles(charged));
				// what a client is sent says so too, a hundred ticks on, so the goggles still warn of it there
				h.assertTrue(charged.getUpdateTag().getBoolean("Overcharged"), "a client should be told it is still "
					+ "charged past full");
				((CreativeSourceBlockEntity) h.getBlockEntity(source)).setValue(0);
			})
			.thenIdle(LithiumBatteryBlockEntity.OVERCHARGE_SHOWS + 10)
			.thenExecute(() -> {
				LithiumBatteryBlockEntity charged = battery(h, at);
				h.assertTrue(!charged.isOvercharged() && !charged.getUpdateTag().getBoolean("Overcharged"),
					"with the supply off, the warning should come down");
			})
			.thenSucceed();
	}

	/**
	 * A battery that has run away burns on when it re-forms round a new controller: a lithium battery set under a
	 * burning one joins it, becomes its controller, and burns with it, and the three blocks end as burnt shells.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 420)
	public static void aRunawayBurnsOnWhenTheBatteryReforms(GameTestHelper h) {
		BlockPos below = p(5, 2, 5), lower = below.above(), upper = lower.above();
		h.setBlock(lower, ModPegmatites.LITHIUM_BATTERY.get());
		h.setBlock(upper, ModPegmatites.LITHIUM_BATTERY.get());
		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> {
				h.assertTrue(battery(h, lower).isController() && battery(h, lower).getHeight() == 2,
					"two stacked should be one battery, controlled from below");
				// empty, it burns ten seconds
				battery(h, lower).setEnergy(0);
				battery(h, lower).runAway();
			})
			.thenIdle(LithiumBatteryBlockEntity.VENT_TICKS + 5)
			.thenExecute(() -> {
				h.assertTrue(battery(h, lower).runawayState() == LithiumBatteryBlockEntity.State.BURNING,
					"it should be burning, is " + battery(h, lower).runawayState());
				h.setBlock(below, ModPegmatites.LITHIUM_BATTERY.get());
			})
			.thenIdle(5)
			.thenExecute(() -> {
				LithiumBatteryBlockEntity now = battery(h, below);
				h.assertTrue(now.isController() && now.getHeight() == 3, "the block set under it should join it as its "
					+ "controller: controller " + now.isController() + ", height " + now.getHeight());
				h.assertTrue(now.runawayState() == LithiumBatteryBlockEntity.State.BURNING, "re-formed, it should burn "
					+ "on, is " + now.runawayState());
			})
			.thenWaitUntil(() -> {
				for (BlockPos pos : List.of(below, lower, upper))
					h.assertBlockPresent(ModPegmatites.BURNT_LITHIUM_BATTERY.get(), pos);
			})
			.thenSucceed();
	}

	/**
	 * Card 65's pick: run away, a battery vents smoke for three seconds, then burns, empty, for ten, heating the lithium
	 * battery beside it, and is left a burnt shell. Broken while it runs away, it drops a burnt shell, not a battery.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 420)
	public static void aRunawayBurnsToAShellAndHeatsItsNeighbour(GameTestHelper h) {
		BlockPos at = p(5, 2, 5), beside = at.east(), broken = p(12, 2, 12);
		h.setBlock(at, ModPegmatites.LITHIUM_BATTERY.get());
		h.setBlock(beside, ModPegmatites.LITHIUM_BATTERY.get());
		h.setBlock(broken, ModPegmatites.LITHIUM_BATTERY.get());
		float[] before = new float[1];
		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> {
				h.assertTrue(battery(h, at).isController() && battery(h, beside).isController(),
					"two side by side should stay two batteries");
				battery(h, at).setEnergy(0);
				battery(h, at).runAway();
				battery(h, broken).runAway();
				h.assertTrue(battery(h, at).runawayState() == LithiumBatteryBlockEntity.State.VENTING,
					"run away, it should vent first");
				h.assertTrue(goggles(battery(h, at)).contains("[esoterra_core.goggles.lithium_battery.venting]"),
					goggles(battery(h, at)));
				h.getLevel().destroyBlock(h.absolutePos(broken), true);
			})
			.thenIdle(2)
			.thenExecute(() -> h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(h.absolutePos(broken)).inflate(2), e -> e.getItem().is(ModPegmatites.BURNT_LITHIUM_BATTERY.asItem()))
				.isEmpty(), "broken while it runs away, it should drop its burnt shell"))
			.thenIdle(LithiumBatteryBlockEntity.VENT_TICKS)
			.thenExecute(() -> {
				h.assertTrue(battery(h, at).runawayState() == LithiumBatteryBlockEntity.State.BURNING,
					"after venting it should catch, is " + battery(h, at).runawayState());
				before[0] = battery(h, beside).temperature();
			})
			.thenWaitUntil(() -> h.assertBlockPresent(ModPegmatites.BURNT_LITHIUM_BATTERY.get(), at))
			.thenExecute(() -> {
				float now = battery(h, beside).temperature();
				h.assertTrue(now > before[0] + 30, "burning, it should have heated the battery beside it, from " + before[0]
					+ " to " + now + " °C");
			})
			.thenSucceed();
	}

	/** Fire against it heats it: a lit campfire against one warms it well past one standing on its own. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void fireBesideItHeatsIt(GameTestHelper h) {
		BlockPos heated = p(3, 2, 3), alone = p(10, 2, 3);
		h.setBlock(heated, ModPegmatites.LITHIUM_BATTERY.get());
		h.setBlock(heated.east(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		h.setBlock(alone, ModPegmatites.LITHIUM_BATTERY.get());
		h.runAtTickTime(160, () -> {
			float hot = battery(h, heated).temperature(), cool = battery(h, alone).temperature();
			h.assertTrue(hot > cool + 5, "a campfire against it should heat it, " + hot + " °C against " + cool);
			h.assertTrue(battery(h, heated).runawayState() == LithiumBatteryBlockEntity.State.NORMAL,
				"not yet to running away");
			h.succeed();
		});
	}

	static LithiumBatteryBlockEntity battery(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof LithiumBatteryBlockEntity battery)
			return battery;
		throw new GameTestAssertException("no lithium battery at " + pos);
	}

	static String goggles(LithiumBatteryBlockEntity battery) {
		List<Component> lines = new ArrayList<>();
		battery.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}
}
