package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.GlassLabTests.amount;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.electrolysis.ElectrolyserBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.SeleniumDioxideCloud;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.lab.DistillingRecipe;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModRefinery;
import com.mcremix.thermite.ThermiteCrucibleBlock;
import com.mcremix.thermite.ThermiteCrucibleBlock.Fill;
import com.mcremix.thermite.ThermiteCrucibleBlockEntity;
import com.mcremix.thermite.ThermiteCrucibleBlockEntity.Phase;
import com.mcremix.thermite.ThermiteRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * Refinery leftovers (0.124.0), the fourth stage of collecting every element, on the picks of cards 35 to 39: the
 * Bessemer converter tips out a vanadium slag for every 9 ingots it blows, after its steel; thermite lights only from a
 * burning magnesium ribbon, burns five seconds in sparks that set what burns alight, and leaves a button of vanadium and
 * an alumina a charge; the Bayer process's spent liquor still dissolves bauxite and gives gallium to an Electrolyser,
 * and liquid gallium crumbles aluminium and nothing else; zinc won wet gives cadmium, germanium and indium, the sludge
 * of a sulfuric acid vat selenium, as a poisonous gas, and thallium, and gold quartz calaverite, for tellurium.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RefineryTests {

	/**
	 * The recipes, as the stage's routes need them: the slag roasted and leached, ammonium chloride out of its two gases,
	 * and the vanadate it brings down fired into the oxide, giving ammonia back; thermite of the oxide and milled
	 * aluminium, burning five seconds into a button and an alumina; settling now leaving spent liquor, which dissolves
	 * bauxite as caustic soda does and splits into gallium and caustic soda; zinc liquor and its residue, cadmium brought
	 * down by zinc dust, the purified liquor split into zinc and its acid back, germanium chloride first out of the still
	 * at 86 C, and indium brought down by aluminium; the sulfuric acid vats' sludge, a batch in four, fired into selenium
	 * dioxide, a gas, which sulfur dioxide brings down red; calaverite fused, leached and aired into tellurium.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theRefineryRoutesAreInPlace(GameTestHelper h) {
		// vanadium
		BasinRecipe roasted = mixing(h, "roasted_vanadium_slag");
		h.assertTrue(takes(roasted, ModRefinery.VANADIUM_SLAG.get()) && takes(roasted, ModItems.SODA_ASH.get())
			&& gives(roasted, ModRefinery.ROASTED_VANADIUM_SLAG.get()) && roasted.getRequiredHeat() == HeatCondition.HEATED,
			"vanadium slag should roast with soda ash in a heated basin");
		BasinRecipe leached = mixing(h, "vanadate_liquor");
		h.assertTrue(takes(leached, new FluidStack(Fluids.WATER, 250)) && gives(leached, Chemical.VANADATE_LIQUOR, 250),
			"water should leach vanadate liquor out of the roasted slag");
		var salammoniac = (ProcessingRecipe<?>) ours(h, "vat_mixing/ammonium_chloride");
		h.assertTrue(takes(salammoniac, Chemical.AMMONIA.stack(100))
			&& takes(salammoniac, Chemical.HYDROGEN_CHLORIDE.stack(100))
			&& gives(salammoniac, ModRefinery.AMMONIUM_CHLORIDE.get()), "ammonia and hydrogen chloride should meet in a "
				+ "vat as ammonium chloride");
		BasinRecipe vanadate = mixing(h, "ammonium_vanadate");
		h.assertTrue(takes(vanadate, ModRefinery.AMMONIUM_CHLORIDE.get()) && takes(vanadate,
			Chemical.VANADATE_LIQUOR.stack(250)) && gives(vanadate, ModRefinery.AMMONIUM_VANADATE.get()),
			"ammonium chloride should bring ammonium vanadate down out of the liquor");
		KilnProcessing oxide = KilnProcessing.find(h.getLevel(), ModRefinery.AMMONIUM_VANADATE.asStack()).orElseThrow();
		h.assertTrue(oxide.result().is(ModRefinery.VANADIUM_OXIDE.get()) && oxide.minHeat() == HeatLevel.HOT
			&& holds(oxide.byproduct(), Chemical.AMMONIA, 25), "ammonium vanadate should fire Hot into vanadium oxide, "
				+ "giving 25 mB of ammonia back");
		ItemStack thermite = GT.craft(h, ModRefinery.VANADIUM_OXIDE.get(), ModRefinery.VANADIUM_OXIDE.get(),
			ModRefinery.ALUMINIUM_POWDER.get());
		h.assertTrue(thermite.is(ModRefinery.VANADIUM_THERMITE.get()) && thermite.getCount() == 1,
			"two vanadium oxide and an aluminium powder should make a vanadium thermite, made " + thermite);
		ThermiteRecipe burns = ThermiteRecipe.of(h.getLevel(), ModRefinery.VANADIUM_THERMITE.asStack()).orElseThrow();
		List<ItemStack> left = burns.leavesAtMost();
		h.assertTrue(burns.getProcessingDuration() == 100 && left.size() == 2
			&& left.get(0).is(ModRefinery.VANADIUM_BUTTON.get()) && left.get(1).is(ModItems.ALUMINA.get()),
			"vanadium thermite should burn five seconds into a vanadium button and an alumina, leaves " + left);
		h.assertTrue(ThermiteRecipe.of(h.getLevel(), ModRefinery.VANADIUM_OXIDE.asStack()).isEmpty(),
			"the oxide alone is no thermite");
		var milled = (ProcessingRecipe<?>) ours(h, "milling/aluminium_powder");
		h.assertTrue(takes(milled, ModItems.ALUMINIUM_INGOT.get()) && milled.getRollableResults().size() == 1
			&& milled.getRollableResults().get(0).getStack().getCount() == 1,
			"an aluminium ingot should mill into an aluminium powder, no more, so thermite gives back what it takes");
		// gallium
		var settling = (ProcessingRecipe<?>) ours(h, "settling/aluminium_hydroxide");
		h.assertTrue(gives(settling, Chemical.SPENT_LIQUOR, 100) && !gives(settling, Chemical.CAUSTIC_SODA, 100),
			"settling should leave spent liquor, not caustic soda");
		BasinRecipe bayer = mixing(h, "bauxite_liquor");
		h.assertTrue(takes(bayer, Chemical.CAUSTIC_SODA.stack(250)) && takes(bayer, Chemical.SPENT_LIQUOR.stack(250)),
			"spent liquor should dissolve bauxite as caustic soda does");
		var gallium = (ProcessingRecipe<?>) ours(h, "electrolysis/spent_liquor");
		h.assertTrue(takes(gallium, Chemical.SPENT_LIQUOR.stack(250)) && gives(gallium, Chemical.CAUSTIC_SODA, 250)
			&& gallium.getFluidResults().stream().anyMatch(f -> f.isFluidEqual(MoltenMetal.GALLIUM.stack(1))
				&& f.getAmount() == 15), "spent liquor should split into 15 mB of gallium and its caustic soda back");
		// cadmium, germanium and indium
		BasinRecipe wet = mixing(h, "zinc_liquor");
		h.assertTrue(takes(wet, ModOres.ZINC_CALCINE.get()) && takes(wet, Chemical.SULFURIC_ACID.stack(250))
			&& gives(wet, Chemical.ZINC_LIQUOR, 250) && chance(wet, ModRefinery.ZINC_LEACH_RESIDUE.get()) == .25f,
			"zinc calcine in sulfuric acid should give zinc liquor, and a leach residue one batch in four");
		BasinRecipe cementing = mixing(h, "purified_zinc_liquor");
		h.assertTrue(takes(cementing, ModRefinery.ZINC_DUST.get()) && takes(cementing, Chemical.ZINC_LIQUOR.stack(1000))
			&& gives(cementing, Chemical.PURIFIED_ZINC_LIQUOR, 1000) && gives(cementing,
				ModRefinery.CADMIUM_SPONGE.get()), "zinc dust should bring cadmium down out of a bucket of zinc liquor");
		var zinc = (ProcessingRecipe<?>) ours(h, "electrolysis/purified_zinc_liquor");
		h.assertTrue(takes(zinc, Chemical.PURIFIED_ZINC_LIQUOR.stack(250)) && gives(zinc, Chemical.SULFURIC_ACID, 250)
			&& zinc.getRollableResults().stream().anyMatch(r -> r.getStack().is(com.simibubi.create.AllItems.ZINC_INGOT.get())),
			"the purified liquor should split into zinc and its acid back");
		DistillingRecipe residue = DistillingRecipe.find(h.getLevel(), Chemical.RESIDUE_LIQUOR.stack(1000)).orElseThrow();
		h.assertTrue(residue.heat() == HeatLevel.WARM && residue.cuts().size() == 1
			&& holds(residue.cuts().get(0), Chemical.GERMANIUM_CHLORIDE, 50)
			&& holds(residue.residue(), Chemical.INDIUM_LIQUOR, 950) && residue.boilingPoint(0) == 86,
			"germanium chloride should come over first out of the residue's liquor, at 86 C, leaving indium liquor");
		BasinRecipe germanium = mixing(h, "germanium");
		h.assertTrue(takes(germanium, ModRefinery.GERMANIUM_OXIDE.get()) && takes(germanium, Items.CHARCOAL)
			&& gives(germanium, ModRefinery.GERMANIUM.get()) && germanium.getRequiredHeat() == HeatCondition.HEATED,
			"charcoal should take germanium oxide's oxygen in a heated basin");
		BasinRecipe indium = mixing(h, "indium_sponge");
		h.assertTrue(takes(indium, Chemical.INDIUM_LIQUOR.stack(500)) && gives(indium, ModRefinery.INDIUM_SPONGE.get()),
			"aluminium should bring indium down out of its liquor");
		// selenium and thallium
		var acid = (ProcessingRecipe<?>) ours(h, "vat_mixing/sulfuric_acid");
		h.assertTrue(chance(acid, ModRefinery.ACID_SLUDGE.get()) == .25f, "a sulfuric acid vat should settle out sludge "
			+ "one batch in four");
		KilnProcessing roast = KilnProcessing.find(h.getLevel(), ModRefinery.ACID_SLUDGE.asStack()).orElseThrow();
		h.assertTrue(roast.result().is(ModRefinery.ROASTED_ACID_SLUDGE.get()) && roast.minHeat() == HeatLevel.HOT
			&& holds(roast.byproduct(), Chemical.SELENIUM_DIOXIDE, 100), "acid sludge should fire Hot, giving off 100 mB "
				+ "of selenium dioxide");
		h.assertTrue(Chemical.isGas(Chemical.SELENIUM_DIOXIDE.stack(1)), "selenium dioxide is a gas");
		var red = (ProcessingRecipe<?>) ours(h, "vat_mixing/red_selenium");
		h.assertTrue(takes(red, Chemical.SELENIUM_DIOXIDE.stack(100)) && takes(red, Chemical.SULFUR_DIOXIDE.stack(100))
			&& gives(red, ModRefinery.RED_SELENIUM.get()) && gives(red, Chemical.SULFURIC_ACID, 250),
			"sulfur dioxide should bring red selenium down out of selenium dioxide and water");
		KilnProcessing grey = KilnProcessing.find(h.getLevel(), ModRefinery.RED_SELENIUM.asStack()).orElseThrow();
		h.assertTrue(grey.result().is(ModRefinery.GREY_SELENIUM.get()) && grey.minHeat() == HeatLevel.WARM,
			"red selenium should turn grey warmed");
		BasinRecipe thallium = mixing(h, "thallium_sponge");
		h.assertTrue(takes(thallium, ModRefinery.ROASTED_ACID_SLUDGE.get()) && takes(thallium, ModRefinery.ZINC_DUST.get())
			&& gives(thallium, ModRefinery.THALLIUM_SPONGE.get()) && gives(thallium, Chemical.ZINC_LIQUOR, 250),
			"zinc dust and sulfuric acid should bring thallium down out of the roasted sludge");
		// tellurium
		BasinRecipe frit = mixing(h, "telluride_frit");
		h.assertTrue(takes(frit, ModRefinery.CALAVERITE.get()) && takes(frit, ModItems.SODA_ASH.get())
			&& frit.getRequiredHeat() == HeatCondition.HEATED, "calaverite should fuse with soda ash in a heated basin");
		BasinRecipe leach = mixing(h, "telluride_liquor");
		h.assertTrue(gives(leach, Chemical.TELLURIDE_LIQUOR, 250) && gives(leach, Items.GOLD_NUGGET),
			"water should leach the frit's tellurium and leave its gold");
		var aired = (ProcessingRecipe<?>) ours(h, "airing/telluride_liquor");
		h.assertTrue(takes(aired, Chemical.TELLURIDE_LIQUOR.stack(250)) && gives(aired, ModRefinery.TELLURIUM.get())
			&& gives(aired, Chemical.CAUSTIC_SODA, 250), "aired, the liquor should give up tellurium and caustic soda");
		// the four metals melt down from their sponges, a third of an ingot each, and cast back
		for (var sponge : List.of(ModRefinery.CADMIUM_SPONGE, ModRefinery.INDIUM_SPONGE, ModRefinery.THALLIUM_SPONGE))
			h.assertTrue(((MeltingRecipe) ours(h, "melting/" + sponge.getId().getPath())).getResult().getAmount() == 30,
				sponge.getId() + " should melt into 30 mB");
		h.succeed();
	}

	/** The chance a result of {@code item} rolls, 0 if there's none. */
	static float chance(ProcessingRecipe<?> recipe, net.minecraft.world.item.Item item) {
		return (float) recipe.getRollableResults().stream().filter(r -> r.getStack().is(item))
			.mapToDouble(ProcessingOutput::getChance).sum();
	}

	// ---------------------------------------------------------------- vanadium

	/**
	 * Blowing 9 ingots of pig iron on oxygen leaves a vanadium slag in the converter (card 35's pick); tipped by its
	 * shaft, it pours its steel into the crucible under its mouth and then tips the slag out, onto the crucible rather
	 * than into it. Another converter blowing 5 ingots, and 5 more after, keeps count across its charges: none after the
	 * first, one after the second.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aConverterTipsOutVanadiumSlagAfterItsSteel(GameTestHelper h) {
		BlockPos at = p(4, 3, 6), counted = p(11, 3, 6);
		h.setBlock(at.below(), Blocks.STONE);
		h.setBlock(counted.below(), Blocks.STONE);
		BessemerConverterBlockEntity converter = BlastFurnaceTests.converter(h, at, Direction.NORTH);
		BessemerConverterBlockEntity two = BlastFurnaceTests.converter(h, counted, Direction.NORTH);
		CrucibleBlockEntity crucible = CrucibleTests.crucible(h, at.north().below(), Direction.NORTH);
		h.assertTrue(converter.fill(MoltenMetal.PIG_IRON.stack(BessemerConverterBlockEntity.SLAG_EVERY),
			FluidAction.EXECUTE) == BessemerConverterBlockEntity.SLAG_EVERY, "it should take 9 ingots of pig iron");
		windBox(converter).fill(Chemical.OXYGEN.stack(500), FluidAction.EXECUTE);
		two.fill(MoltenMetal.PIG_IRON.stack(5 * MoltenMetal.INGOT), FluidAction.EXECUTE);
		windBox(two).fill(Chemical.OXYGEN.stack(600), FluidAction.EXECUTE);
		BlockPos motor = at.west();
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(converter.pig() == 0 && two.pig() == 0, "waiting for both to blow"))
			.thenExecute(() -> {
				h.assertTrue(converter.slag() == 1, "9 ingots blown should leave a slag, there are " + converter.slag());
				h.assertTrue(two.slag() == 0, "5 ingots blown should leave none yet");
				two.fill(MoltenMetal.PIG_IRON.stack(5 * MoltenMetal.INGOT), FluidAction.EXECUTE);
				GT.motor(h, motor, Direction.EAST, -32);
			})
			.thenWaitUntil(() -> h.assertTrue(CrucibleTests.metal(crucible, MoltenMetal.STEEL)
				== BessemerConverterBlockEntity.SLAG_EVERY, "waiting for it to pour its steel into the crucible: "
					+ CrucibleTests.metal(crucible, MoltenMetal.STEEL) + " mB"))
			.thenWaitUntil(() -> h.assertTrue(converter.slag() == 0, "waiting for it to tip the slag out"))
			.thenExecute(() -> {
				List<ItemEntity> tipped = h.getLevel().getEntitiesOfClass(ItemEntity.class,
					new AABB(h.absolutePos(at.north())).inflate(2), e -> e.getItem().is(ModRefinery.VANADIUM_SLAG.get()));
				h.assertTrue(tipped.size() == 1 && tipped.get(0).getItem().getCount() == 1,
					"one vanadium slag should lie by its mouth, there are " + tipped.size());
				IItemHandler pot = crucible.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null);
				if (pot != null)
					for (int slot = 0; slot < pot.getSlots(); slot++)
						h.assertFalse(pot.getStackInSlot(slot).is(ModRefinery.VANADIUM_SLAG.get()),
							"the slag shouldn't go into the crucible with the steel");
			})
			.thenWaitUntil(() -> h.assertTrue(two.pig() == 0, "waiting for the second charge to blow"))
			.thenExecute(() -> h.assertTrue(two.slag() == 1, "10 ingots blown over two charges should leave a slag, "
				+ "there are " + two.slag()))
			.thenSucceed();
	}

	static IFluidHandler windBox(BessemerConverterBlockEntity converter) {
		return converter.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST)
			.orElseThrow(IllegalStateException::new);
	}

	/**
	 * A crucible takes four charges of thermite by hand, and no fifth. A spark on them does nothing but fizzle (card
	 * 36's pick), and a second ribbon has nowhere to go; with a ribbon in, flint and steel lights it, it burns down in a
	 * second, and the charges burn for five with a white light, then glow red for three, too hot to touch. Cooled, an
	 * empty hand takes out four vanadium buttons and four alumina and the crucible is ready again. A second crucible is
	 * charged and fused as a hopper would, and gives what its charges left to a hopper below once they have cooled, and
	 * not before.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void thermiteLightsOnlyFromARibbonAndLeavesButtonsAndAlumina(GameTestHelper h) {
		BlockPos at = p(4, 2, 4), fed = p(10, 2, 4);
		h.setBlock(at, ModRefinery.THERMITE_CRUCIBLE.get());
		h.setBlock(fed, ModRefinery.THERMITE_CRUCIBLE.get());
		ThermiteCrucibleBlockEntity crucible = crucible(h, at), hopped = crucible(h, fed);
		TestPlayer player = GT.player(h, p(4, 2, 1));
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		GT.click(h, player, at, Direction.UP, 0, flint);
		h.assertTrue(said(player, "esoterra_core.thermite_crucible.empty"),
			"lighting an empty crucible should say there is nothing to light");
		ItemStack charges = ModRefinery.VANADIUM_THERMITE.asStack(5);
		for (int i = 0; i < 5; i++)
			GT.click(h, player, at, Direction.UP, 0, charges);
		h.assertTrue(crucible.charge().getCount() == 4 && charges.getCount() == 1, "it should take four charges and no "
			+ "fifth: holds " + crucible.charge() + ", left in hand " + charges.getCount());
		h.assertTrue(h.getBlockState(at).getValue(ThermiteCrucibleBlock.FILL) == Fill.CHARGE
			&& h.getBlockState(at).getValue(ThermiteCrucibleBlock.LEVEL) == 4, "it should show four charges");
		GT.click(h, player, at, Direction.UP, 0, flint);
		h.assertTrue(crucible.phase() == Phase.CHARGED && flint.getDamageValue() == 0,
			"a spark alone shouldn't light thermite");
		h.assertTrue(said(player, "esoterra_core.thermite_crucible.no_fuse"),
			"it should say a spark won't do");
		ItemStack ribbons = ModRefinery.MAGNESIUM_RIBBON.asStack(2);
		GT.click(h, player, at, Direction.UP, 0, ribbons);
		GT.click(h, player, at, Direction.UP, 0, ribbons);
		h.assertTrue(crucible.fused() && ribbons.getCount() == 1, "one ribbon should go in, and no second");
		h.assertTrue(h.getBlockState(at).getValue(ThermiteCrucibleBlock.FUSED), "it should show its ribbon");

		// the second, as hoppers and funnels see it
		IItemHandler hatch = hatch(hopped);
		h.assertTrue(hatch.insertItem(1, ModRefinery.MAGNESIUM_RIBBON.asStack(), false).getCount() == 1,
			"a ribbon shouldn't go into an empty crucible");
		h.assertTrue(hatch.insertItem(0, ModRefinery.VANADIUM_OXIDE.asStack(4), false).getCount() == 4,
			"only thermite should go in as a charge");
		h.assertTrue(hatch.insertItem(0, ModRefinery.VANADIUM_THERMITE.asStack(6), false).getCount() == 2,
			"four charges should go in, and two be left");
		h.assertTrue(hatch.insertItem(1, ModRefinery.MAGNESIUM_RIBBON.asStack(3), false).getCount() == 2,
			"one ribbon should go in");

		int[] lit = new int[1];
		h.startSequence()
			.thenExecute(() -> {
				GT.click(h, player, at, Direction.UP, 0, flint);
				GT.click(h, player, fed, Direction.UP, 0, flint);
				lit[0] = (int) h.getTick();
				h.assertTrue(crucible.phase() == Phase.LIGHTING && hopped.phase() == Phase.LIGHTING
					&& flint.getDamageValue() == 2, "flint and steel should light both ribbons");
			})
			.thenWaitUntil(() -> h.assertTrue(crucible.phase() == Phase.BURNING, "waiting for the ribbon to burn down"))
			.thenExecute(() -> {
				int took = (int) h.getTick() - lit[0];
				h.assertTrue(Math.abs(took - ThermiteCrucibleBlockEntity.FUSE_TICKS) <= 2,
					"the ribbon should burn down in a second, took " + took + " ticks");
				h.assertTrue(h.getBlockState(at).getLightEmission() == 15,
					"burning, it should give a white light");
				h.assertTrue(crucible.burning() > 90, "it should burn about five seconds, " + crucible.burning()
					+ " ticks to go");
			})
			.thenWaitUntil(() -> h.assertTrue(crucible.phase() == Phase.GLOWING, "waiting for it to burn out"))
			.thenExecute(() -> {
				GT.click(h, player, at, Direction.UP, 0, ItemStack.EMPTY);
				h.assertTrue(GT.count(player, ModRefinery.VANADIUM_BUTTON.get()) == 0, "it should be too hot to take");
				h.assertTrue(extract(hatch(hopped)).isEmpty(), "a hopper shouldn't take it out hot either");
				h.assertTrue(h.getBlockState(at).getLightEmission() > 0,
					"it should still glow");
			})
			.thenWaitUntil(() -> h.assertTrue(crucible.phase() == Phase.COOLED, "waiting for it to cool"))
			.thenExecute(() -> {
				GT.click(h, player, at, Direction.UP, 0, ItemStack.EMPTY);
				h.assertTrue(GT.count(player, ModRefinery.VANADIUM_BUTTON.get()) == 4
					&& GT.count(player, ModItems.ALUMINA.get()) == 4, "four charges should leave four buttons and four "
						+ "alumina, took " + GT.count(player, ModRefinery.VANADIUM_BUTTON.get()) + " and "
						+ GT.count(player, ModItems.ALUMINA.get()));
				h.assertTrue(crucible.phase() == Phase.EMPTY
					&& h.getBlockState(at).getValue(ThermiteCrucibleBlock.FILL) == Fill.EMPTY,
					"emptied, it should be ready again");
				List<ItemStack> out = extract(hatch(hopped));
				int buttons = out.stream().filter(s -> s.is(ModRefinery.VANADIUM_BUTTON.get())).mapToInt(ItemStack::getCount)
					.sum();
				int alumina = out.stream().filter(s -> s.is(ModItems.ALUMINA.get())).mapToInt(ItemStack::getCount).sum();
				h.assertTrue(buttons == 4 && alumina == 4, "a hopper should take out what the second's charges left, took "
					+ out);
				h.assertTrue(hopped.phase() == Phase.EMPTY, "and leave it empty");
			})
			.thenSucceed();
	}

	/** Whether {@code player} has been told {@code key} over the hotbar. */
	static boolean said(TestPlayer player, String key) {
		return BlastFurnaceTests.said(player).stream().anyMatch(line -> line.contains("[" + key + "]"));
	}

	static ThermiteCrucibleBlockEntity crucible(GameTestHelper h, BlockPos at) {
		return (ThermiteCrucibleBlockEntity) h.getBlockEntity(at);
	}

	static IItemHandler hatch(ThermiteCrucibleBlockEntity crucible) {
		return crucible.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(IllegalStateException::new);
	}

	/** Everything a hopper under it could pull out, as it would, a stack at a time. */
	static List<ItemStack> extract(IItemHandler hatch) {
		List<ItemStack> out = new java.util.ArrayList<>();
		for (int slot = 0; slot < hatch.getSlots(); slot++) {
			ItemStack taken = hatch.extractItem(slot, 64, false);
			if (!taken.isEmpty())
				out.add(taken);
		}
		return out;
	}

	/**
	 * Burning thermite throws sparks three blocks: hay bales round the crucible catch, and a pig standing beside it is
	 * set alight. Nothing round a crucible that holds unlit charges catches.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void burningThermiteSetsWhatBurnsAlight(GameTestHelper h) {
		BlockPos at = p(4, 2, 4), cold = p(12, 2, 12);
		List<BlockPos> hay = List.of(at.offset(2, 0, 0), at.offset(-2, 0, 1), at.offset(0, 0, 2), at.offset(1, 0, -2));
		for (BlockPos bale : hay) {
			h.setBlock(bale, Blocks.HAY_BLOCK);
			h.setBlock(cold.offset(bale.subtract(at)), Blocks.HAY_BLOCK);
		}
		h.setBlock(at, ModRefinery.THERMITE_CRUCIBLE.get());
		h.setBlock(cold, ModRefinery.THERMITE_CRUCIBLE.get());
		for (BlockPos pos : new BlockPos[] { at, cold }) {
			IItemHandler hatch = hatch(crucible(h, pos));
			hatch.insertItem(0, ModRefinery.VANADIUM_THERMITE.asStack(4), false);
			hatch.insertItem(1, ModRefinery.MAGNESIUM_RIBBON.asStack(), false);
		}
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, at.east());
		Mob far = h.spawnWithNoFreeWill(EntityType.PIG, cold.east());
		h.assertTrue(crucible(h, at).light(), "the ribbon should light");
		boolean[] pigCaught = new boolean[1], hayCaught = new boolean[1];
		h.onEachTick(() -> {
			pigCaught[0] |= pig.isOnFire();
			for (BlockPos bale : hay)
				for (Direction side : Direction.values())
					hayCaught[0] |= h.getBlockState(bale.relative(side)).is(Blocks.FIRE)
						|| !h.getBlockState(bale).is(Blocks.HAY_BLOCK);
		});
		h.runAtTickTime(ThermiteCrucibleBlockEntity.FUSE_TICKS + 110, () -> {
			h.assertTrue(pigCaught[0], "the pig beside it should catch fire");
			h.assertTrue(hayCaught[0], "the sparks should set the hay alight");
			h.assertFalse(far.isOnFire(), "nothing should catch round unlit thermite");
			for (BlockPos bale : hay)
				for (Direction side : Direction.values())
					h.assertFalse(h.getBlockState(cold.offset(bale.subtract(at)).relative(side)).is(Blocks.FIRE),
						"no spark should fly from unlit thermite");
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- gallium

	/**
	 * Liquid gallium crumbles aluminium (card 38's pick): an aluminium tank of it sheds crumbs for about five seconds
	 * and falls to pieces, setting no rough aluminium as heat would, and its gallium spills where it stood; steel and
	 * copper tanks hold it. Aluminium pipes and pumps crumble too, and no other metal's; nothing else crumbles them.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void liquidGalliumCrumblesAluminiumAndNothingElse(GameTestHelper h) {
		Block aluminium = FluidPartTests.tank(FluidPartMaterial.ALUMINIUM), steel = FluidPartTests.tank(
			FluidPartMaterial.STEEL), copper = AllBlocks.FLUID_TANK.get();
		var gallium = MoltenMetal.GALLIUM.fluid();
		BlockPos[] at = FluidPartTests.twoTanks(h, aluminium, gallium, steel, gallium);
		BlockPos copperAt = p(11, 2, 3);
		h.setBlock(copperAt, copper);
		FluidPartTests.fill(h, copperAt, gallium, 4000);
		h.assertTrue(FluidHeat.crumbles(FluidPartTests.pipe(FluidPartMaterial.ALUMINIUM).defaultBlockState(), gallium)
			&& FluidHeat.crumbles(FluidPartTests.pump(FluidPartMaterial.ALUMINIUM).defaultBlockState(), gallium)
			&& FluidHeat.crumbles(aluminium.defaultBlockState(), ModFluids.molten(MoltenMetal.GALLIUM).flowing().get()),
			"gallium should crumble aluminium pipes, pumps and tanks, flowing or still");
		for (FluidPartMaterial metal : new FluidPartMaterial[] { FluidPartMaterial.IRON, FluidPartMaterial.STEEL })
			h.assertFalse(FluidHeat.crumbles(FluidPartTests.pipe(metal).defaultBlockState(), gallium)
				|| FluidHeat.crumbles(FluidPartTests.pump(metal).defaultBlockState(), gallium),
				metal + " pipes and pumps should hold gallium");
		h.assertFalse(FluidHeat.crumbles(AllBlocks.FLUID_PIPE.getDefaultState(), gallium)
			|| FluidHeat.crumbles(copper.defaultBlockState(), gallium), "copper should hold gallium");
		h.assertFalse(FluidHeat.crumbles(aluminium.defaultBlockState(), Chemical.SPENT_LIQUOR.fluid())
			|| FluidHeat.crumbles(aluminium.defaultBlockState(), MoltenMetal.INDIUM.fluid()),
			"the liquor gallium comes out of, and the other soft metals, should crumble nothing");
		h.assertTrue(FluidHeat.ceiling(aluminium.defaultBlockState()).ordinal() >= MoltenMetal.GALLIUM.heat.ordinal(),
			"aluminium takes gallium's heat: it's the gallium itself that crumbles it");
		h.runAtTickTime(80, () -> GT.assertIs(h, at[0], aluminium));
		h.runAtTickTime(220, () -> {
			GT.assertNotIs(h, at[0], aluminium);
			h.assertFalse(FluidPartTests.roughAluminiumNear(h, at[0]), "it should crumble, not melt into rough aluminium");
			var there = h.getBlockState(at[0]);
			h.assertTrue(there.getFluidState().getType().isSame(gallium)
				|| there.is(ModFluids.molten(MoltenMetal.GALLIUM).rough().get()),
				"its gallium should spill where the tank stood, there is " + there);
			GT.assertIs(h, at[1], steel);
			GT.assertIs(h, copperAt, copper);
			h.assertTrue(FluidPartTests.tankAt(h, at[1]).getTankInventory().getFluidAmount() == 4000
				&& FluidPartTests.tankAt(h, copperAt).getTankInventory().getFluidAmount() == 4000,
				"the steel and copper tanks should keep their gallium");
			h.succeed();
		});
	}

	/**
	 * An Electrolyser on a basin of spent liquor draws gallium out of it, 15 mB a batch, and gives the caustic soda
	 * back; the oxygen escapes.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void spentLiquorGivesGalliumToAnElectrolyser(GameTestHelper h) {
		BlockPos basinAt = p(4, 2, 4), at = p(3, 2, 4), sourceAt = p(8, 2, 4);
		BasinBlockEntity basin = ElectrolysisTests.basin(h, basinAt, Chemical.SPENT_LIQUOR.stack(500));
		ElectrolyserBlockEntity cell = ElectrolysisTests.electrolyser(h, at, Direction.EAST);
		ElectrolysisTests.feed(h, at, ElectrolysisTests.electrode(), ElectrolysisTests.electrode());
		ElectrolysisTests.source(h, sourceAt, ElectrolysisTests.VOLTS);
		ElectrolysisTests.wireUp(h, sourceAt, at);
		IFluidHandler tanks = ElectrolysisTests.fluids(basin);
		h.succeedWhen(() -> {
			int galliumMade = ElectrolysisTests.amount(tanks, MoltenMetal.GALLIUM.stack(1));
			h.assertTrue(galliumMade == 30, "two batches should draw 30 mB of gallium, there is " + galliumMade + " ("
				+ cell.amps() + " A, " + cell.status() + ")");
			h.assertTrue(amount(tanks, Chemical.CAUSTIC_SODA) == 500 && amount(tanks, Chemical.SPENT_LIQUOR) == 0,
				"the spent liquor should all go back to caustic soda");
			h.assertTrue(amount(tanks, Chemical.OXYGEN) == 0, "the oxygen should escape");
		});
	}

	// ---------------------------------------------------------------- selenium and thallium

	/** Selenium dioxide let loose poisons and dizzies a pig, and leaves plants be. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void seleniumDioxidePoisonsAndDizzies(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at.below().east(), Blocks.GRASS_BLOCK);
		h.setBlock(at.east(), Blocks.POPPY);
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, at.west());
		SeleniumDioxideCloud.release((ServerLevel) h.getLevel(), h.absoluteVec(Vec3.atBottomCenterOf(at)), 2000);
		h.runAtTickTime(60, () -> {
			h.assertTrue(pig.hasEffect(MobEffects.POISON) && pig.hasEffect(MobEffects.CONFUSION),
				"selenium dioxide should poison and dizzy the pig");
			h.assertBlockPresent(Blocks.POPPY, at.east());
			h.succeed();
		});
	}

	/** Mined, gold quartz now and then gives calaverite, never with Silk Touch; crushing it turns up more. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void goldQuartzGivesCalaverite(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE), silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		Block gold = ModOres.ore(Mineral.GOLD_QUARTZ, Host.STONE);
		int calaverite = 0, silky = 0;
		// 300 at 3%: none at all would be a chance in ten thousand
		for (int i = 0; i < 300; i++) {
			h.setBlock(at, gold);
			calaverite += count(GT.breakWith(h, at, pickaxe.copy()), ModRefinery.CALAVERITE.get());
		}
		for (int i = 0; i < 50; i++) {
			h.setBlock(at, gold);
			silky += count(GT.breakWith(h, at, silk.copy()), ModRefinery.CALAVERITE.get());
		}
		h.assertTrue(calaverite > 0, "gold quartz should now and then give calaverite");
		h.assertTrue(silky == 0, "Silk Touch should leave the calaverite in the block, it gave " + silky);
		float crushed = chance((ProcessingRecipe<?>) ours(h, "crushing/gold_quartz"), ModRefinery.CALAVERITE.get());
		h.assertTrue(crushed >= .05f, "crushing gold quartz should turn up calaverite, at " + crushed);
		h.succeed();
	}

	static int count(List<ItemStack> drops, net.minecraft.world.item.Item item) {
		return drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** Bits of the stage that only matter together: the four metals' molten forms, as the casting molds know them. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theFourMetalsMeltAndCast(GameTestHelper h) {
		for (MoltenMetal metal : List.of(MoltenMetal.GALLIUM, MoltenMetal.CADMIUM, MoltenMetal.INDIUM,
			MoltenMetal.THALLIUM)) {
			h.assertTrue(metal.heat == HeatLevel.WARM, metal + " should melt Warm");
			h.assertTrue(metal.ingot() != null && metal.nugget() != null && metal.block() != null,
				metal + " should cast into ingots, nuggets and blocks");
			FluidStack melts = ((MeltingRecipe) ours(h, "melting/" + metal.id + "_ingot")).getResult();
			h.assertTrue(melts.isFluidEqual(metal.stack(1)) && melts.getAmount() == MoltenMetal.INGOT,
				"an ingot of " + metal + " should melt into " + MoltenMetal.INGOT + " mB, melts into " + of(melts));
		}
		h.succeed();
	}
}
