package com.mcremix.gametest;

import static com.mcremix.gametest.EnergisticsChecks.add;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.SiliconTests.gas;
import static com.mcremix.gametest.SiliconTests.item;
import static com.mcremix.gametest.SiliconTests.melted;
import static com.mcremix.gametest.SiliconTests.ours;
import static com.mcremix.gametest.SiliconTests.puller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.mcremix.energistics.Energistics;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModEnergistics;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModRefineryUses;
import com.mcremix.registry.ModSilicon;
import com.mcremix.registry.ModTags;
import com.mcremix.sawing.SawBlades;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.mcremix.silicon.CrystalPullerBlockEntity.Status;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Applied Energistics' three processors, printed through photomasks onto a semiconductor each (0.166.0; Taran, 2026-12-29:
 * "Make the presses photo masks instead, remove the inscriber, and make the processors crafted using different
 * semiconductor materials"): silicon for logic, gallium arsenide for calculation and silicon carbide for engineering, each
 * worked as the real one is.
 */
final class ChipChecks {
	private static final List<String> KINDS = List.of("logic", "calculation", "engineering");

	private ChipChecks() {}

	static void addTo(List<TestFunction> tests) {
		add(tests, "galliumarsenidegrowsunderboronoxide", 500, ChipChecks::galliumArsenideGrowsUnderBoronOxide);
		add(tests, "siliconcarbideeatsitscrucible", 500, ChipChecks::siliconCarbideEatsItsCrucible);
		add(tests, "eachchipismadeastherealone", 40, ChipChecks::eachChipIsMadeAsTheRealOneIs);
		add(tests, "aphotomaskprintsanother", 40, ChipChecks::aPhotomaskPrintsAnother);
		add(tests, "mysteriouscubeholdsthephotomasks", 20, ChipChecks::aMysteriousCubeHoldsThePhotomasks);
	}

	/**
	 * Puts a charge in by hand, under argon, and draws its crystal: to begin with as it comes, then the rest of its minute at
	 * once. The boule comes out by hand.
	 */
	private static void draw(GameTestHelper h, boolean blazing, String recipe, Item boule, ItemStack... charge) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = puller(h, at, blazing, 16);
		TestPlayer player = GT.player(h, p(4, 3, 2));
		for (int i = 0; i < charge.length; i++) {
			h.assertTrue(puller.loadedRecipe() == null, "it should wait for " + charge[i]);
			GT.click(h, player, at, Direction.NORTH, .5, charge[i]);
			h.assertTrue(player.getMainHandItem().isEmpty(), "it should take " + charge[i]);
		}
		h.assertTrue(gas(puller).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE) == 1000, "argon should go in");
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(puller.loadedRecipe() != null && puller.loadedRecipe().boule().is(boule)
				&& puller.status() == Status.MELTING, "waiting for the charge to go in and start melting, is " + puller.status()))
			.thenWaitUntil(() -> h.assertTrue(puller.status() == Status.PULLING && puller.pull(1) > 0, "waiting for the pull, is "
				+ puller.status()))
			.thenExecute(() -> melted(puller, recipe, .999f))
			.thenWaitUntil(() -> h.assertTrue(puller.made().is(boule), "waiting for the boule, made " + puller.made()))
			.thenExecute(() -> {
				h.assertTrue(puller.loadedRecipe() == null, "the crucible should be spent with it");
				GT.click(h, player, at, Direction.NORTH, .5, ItemStack.EMPTY);
				h.assertTrue(GT.count(player, boule) == 1, "an empty hand should take the boule out");
			})
			.thenSucceed();
	}

	/** Gallium and arsenic melt together Searing, cooler than silicon does, under the boron oxide that keeps the arsenic in. */
	private static void galliumArsenideGrowsUnderBoronOxide(GameTestHelper h) {
		draw(h, false, "crystal_pulling/gallium_arsenide_boule", ModEnergistics.GALLIUM_ARSENIDE_BOULE.get(),
			ModRefinery.GALLIUM_INGOT.asStack(), ModOldMetals.ARSENIC.asStack(), ModSilicon.BORON_OXIDE.asStack(),
			ModSilicon.QUARTZ_CRUCIBLE.asStack());
	}

	/** Silicon carbide grows Blazing out of molten silicon with a little chromium in it, its carbon from the crucible. */
	private static void siliconCarbideEatsItsCrucible(GameTestHelper h) {
		draw(h, true, "crystal_pulling/silicon_carbide_boule", ModEnergistics.SILICON_CARBIDE_BOULE.get(),
			new ItemStack(ModPowerGrid.POLYSILICON.get(), 2), ModHardMetals.CHROMIUM_BUTTON.asStack(),
			ModRefineryUses.CARBON_CRUCIBLE.asStack());
	}

	/** One step of a line: what is put on or held over the part, the fluid poured on it, or null for a press. */
	private record Step(ItemStack item, boolean kept, Chemical fluid) {
		static Step on(ItemLike item) {
			return new Step(new ItemStack(item), false, null);
		}

		static Step through(ItemLike mask) {
			return new Step(new ItemStack(mask), true, null);
		}

		static Step under(Chemical fluid) {
			return new Step(ItemStack.EMPTY, false, fluid);
		}

		static final Step PRESSED = new Step(ItemStack.EMPTY, false, null);

		boolean is(ProcessingRecipe<?> recipe) {
			if (fluid != null)
				return recipe.getFluidIngredients().size() == 1 && recipe.getFluidIngredients().get(0).test(fluid.stack(25))
					&& recipe.getFluidIngredients().get(0).getRequiredAmount() == 25;
			if (item.isEmpty())
				return recipe instanceof PressingRecipe;
			return recipe instanceof DeployerApplicationRecipe held && held.shouldKeepHeldItem() == kept
				&& held.getIngredients().get(1).test(item);
		}
	}

	private static void line(GameTestHelper h, String makes, ItemLike of, Item made, Step... steps) {
		SequencedAssemblyRecipe line = (SequencedAssemblyRecipe) ours(h, "sequenced_assembly/" + makes);
		h.assertTrue(line.getIngredient().test(new ItemStack(of)) && line.getLoops() == 1, makes + " should start from " + of);
		ItemStack result = line.getResultItem(h.getLevel().registryAccess());
		h.assertTrue(result.is(made) && result.getCount() == 1 && line.resultPool.size() == 1, makes + " makes " + result);
		List<SequencedRecipe<?>> sequence = line.getSequence();
		h.assertTrue(sequence.size() == steps.length, makes + " should take " + steps.length + " steps, takes " + sequence.size());
		for (int i = 0; i < steps.length; i++)
			h.assertTrue(steps[i].is(sequence.get(i).getRecipe()), makes + "'s step " + (i + 1) + " should be " + steps[i]);
	}

	/**
	 * Each chip as its real one is made. Logic: aluminium over an etched wafer, resist, the mask, and caustic soda that
	 * develops the one and etches the other. Calculation: gold over a pattern of resist, lifted off with acetone.
	 * Engineering: polished by what is harder than itself, and etched with fluorine. A boule saws into 16 wafers, a wafer into
	 * 4 dies, and gold, too soft for silicon, is too soft for these; and each die with gold wires, certus quartz to keep time
	 * and a Bakelite case pressed shut is a processor.
	 */
	private static void eachChipIsMadeAsTheRealOneIs(GameTestHelper h) {
		CrystalPullingRecipe arsenide = (CrystalPullingRecipe) ours(h, "crystal_pulling/gallium_arsenide_boule"),
			carbide = (CrystalPullingRecipe) ours(h, "crystal_pulling/silicon_carbide_boule");
		h.assertTrue(arsenide.heat() == HeatLevel.SEARING && carbide.heat() == HeatLevel.BLAZING, "gallium arsenide should grow "
			+ "Searing and silicon carbide Blazing, grow " + arsenide.heat() + " and " + carbide.heat());
		Step resist = Step.under(Chemical.PHOTORESIST), developer = Step.under(Chemical.CAUSTIC_SODA);
		line(h, "logic_wafer", ModSilicon.ETCHED_WAFER, ModEnergistics.LOGIC_WAFER.get(),
			Step.on(ModItems.ALUMINIUM_NUGGET.get()), resist, Step.through(ModEnergistics.LOGIC_PHOTOMASK), developer);
		line(h, "calculation_wafer", ModEnergistics.SAWN_GALLIUM_ARSENIDE_WAFER, ModEnergistics.CALCULATION_WAFER.get(),
			Step.on(AllItems.SAND_PAPER.get()), resist, Step.through(ModEnergistics.CALCULATION_PHOTOMASK), developer,
			Step.on(Items.GOLD_NUGGET), Step.under(Chemical.ACETONE));
		for (ItemLike hard : List.of(ModPile.BORON_CARBIDE.get(), Items.DIAMOND))
			line(h, "engineering_wafer", ModEnergistics.SAWN_SILICON_CARBIDE_WAFER, ModEnergistics.ENGINEERING_WAFER.get(),
				Step.on(hard), resist, Step.through(ModEnergistics.ENGINEERING_PHOTOMASK), developer,
				Step.on(ModHardMetals.FLUORINE_CYLINDER));
		h.assertTrue(ModHardMetals.FLUORINE_CYLINDER.asStack().getCraftingRemainingItem().is(ModHardMetals.NICKEL_CYLINDER.get()),
			"the cylinder should come back empty from the Deployer that etched with it");
		Item wire = ForgeRegistries.ITEMS.getValue(new ResourceLocation("powergrid", "golden_wire")),
			certus = ForgeRegistries.ITEMS.getValue(Energistics.id("certus_quartz_crystal"));
		for (String kind : KINDS)
			line(h, kind + "_processor", item(kind + "_die"), ForgeRegistries.ITEMS.getValue(Energistics.id(kind + "_processor")),
				Step.on(wire), Step.on(certus), Step.on(item("bakelite")), Step.PRESSED);

		Map<String, Map.Entry<String, Integer>> cuts = new TreeMap<>(Map.of(
			"gallium_arsenide_boule", Map.entry("sawn_gallium_arsenide_wafer", 16),
			"silicon_carbide_boule", Map.entry("sawn_silicon_carbide_wafer", 16), "logic_wafer", Map.entry("logic_die", 4),
			"calculation_wafer", Map.entry("calculation_die", 4), "engineering_wafer", Map.entry("engineering_die", 4)));
		cuts.forEach((from, to) -> {
			ProcessingRecipe<?> cut = (ProcessingRecipe<?>) ours(h, "cutting/" + from);
			ItemStack made = cut.getResultItem(h.getLevel().registryAccess()), whole = new ItemStack(item(from));
			h.assertTrue(made.is(item(to.getKey())) && made.getCount() == to.getValue() && cut.getRollableResults().size() == 1,
				"a saw should cut a " + from + " into " + to + ", cuts " + made);
			h.assertTrue(!SawBlades.GOLD.canUse(cut, whole) && SawBlades.IRON.canUse(cut, whole),
				"a gold blade should leave a " + from + " uncut, an iron one cut it");
		});
		h.succeed();
	}

	/** Held over a plain photomask by a Deployer, each photomask prints another of itself, and is kept. */
	private static void aPhotomaskPrintsAnother(GameTestHelper h) {
		for (String kind : KINDS) {
			Item mask = item(kind + "_photomask");
			DeployerApplicationRecipe print = (DeployerApplicationRecipe) ours(h, "deploying/" + kind + "_photomask");
			ItemStack made = print.getResultItem(h.getLevel().registryAccess());
			h.assertTrue(print.shouldKeepHeldItem() && print.getProcessedItem().test(ModSilicon.PHOTOMASK.asStack())
				&& print.getRequiredHeldItem().test(new ItemStack(mask)) && made.is(mask) && made.getCount() == 1,
				"a " + kind + " photomask over a plain one should print itself and be kept, makes " + made);
		}
		h.succeed();
	}

	/** Broken open, a Mysterious Cube holds one of each photomask, where that mod's kept its presses. */
	private static void aMysteriousCubeHoldsThePhotomasks(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		h.setBlock(at, Energistics.block("mysterious_cube"));
		List<Item> held = new ArrayList<>(GT.breakWith(h, at, new ItemStack(Items.NETHERITE_PICKAXE)).stream()
			.peek(s -> h.assertTrue(s.getCount() == 1, "there should be one of each, are " + s)).map(ItemStack::getItem).toList());
		h.assertTrue(held.size() == 3 && Set.copyOf(held).equals(Set.of(ModEnergistics.LOGIC_PHOTOMASK.get(),
			ModEnergistics.CALCULATION_PHOTOMASK.get(), ModEnergistics.ENGINEERING_PHOTOMASK.get())), "it holds " + held);
		h.succeed();
	}
}
