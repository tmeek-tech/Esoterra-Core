package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.Etching;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kinetics.KineticFamilies;
import com.mcremix.lab.FlaskItem;
import com.mcremix.lab.LabGlass;
import com.mcremix.lab.RoundFlaskBlockEntity;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModRecipes;
import com.mcremix.registry.ModSilicon;
import com.mcremix.sawing.SawBlades;
import com.mcremix.silicon.CrystalPullerBlock;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.mcremix.silicon.CrystalPullerBlockEntity.Status;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Silicon wafers as they are really made (0.116.0, Taran: "a more realistic recipe chain for silicon wafers and add p
 * and n type doping"): a Crystal Puller melts polysilicon with boron oxide or red phosphorus in a quartz crucible over
 * Blazing heat and, under argon, draws a P-type or N-type crystal up out of the melt as its shaft turns, melting it back
 * past 16 RPM; the crystal is sawn into wafers lapped, etched and polished on one line, and etched wafers go through
 * three loops of photoresist, photomask, developer and hydrofluoric acid. The dopants and the acid's fluorite come out
 * of the rock salt and the lead and zinc veins, and the acid eats glass. Since 0.119.0 (Taran: "make components crafted
 * with dies cut from wafers instead of using the whole wafer") a saw dices a polished or etched wafer into four dies.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class SiliconTests {
	private static final String P_TYPE = "crystal_pulling/p_type_boule", N_TYPE = "crystal_pulling/n_type_boule";

	/**
	 * A Crystal Puller at {@code at} with its viewport to the north: over a superheated Blaze Burner if {@code blazing},
	 * else over one fed plain fuel (Searing), its pull head turned at {@code rpm} by a motor on top, if any.
	 */
	static CrystalPullerBlockEntity puller(GameTestHelper h, BlockPos at, boolean blazing, int rpm) {
		KilnTests.fedBurner(h, at.below(), new ItemStack(blazing ? AllItems.BLAZE_CAKE.get() : Items.COAL));
		BlockState furnace = ModSilicon.CRYSTAL_PULLER.getDefaultState().setValue(CrystalPullerBlock.FACING,
			Direction.NORTH);
		h.setBlock(at, furnace);
		h.setBlock(at.above(), CrystalPullerBlock.head(furnace));
		if (rpm != 0)
			GT.motor(h, at.above(2), Direction.DOWN, rpm);
		if (h.getBlockEntity(at) instanceof CrystalPullerBlockEntity puller)
			return puller;
		h.fail("no crystal puller", at);
		return null;
	}

	/** What a pipe on the furnace's west side reaches: its gas. */
	static IFluidHandler gas(CrystalPullerBlockEntity puller) {
		return puller.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST)
			.orElseThrow(IllegalStateException::new);
	}

	/** A charge already melted, as if it had been put in and melted, part drawn: {@code pull} of the crystal. */
	static void melted(CrystalPullerBlockEntity puller, String recipe, float pull) {
		CompoundTag tag = puller.saveWithoutMetadata();
		tag.putString("Loaded", McRemix.asResource(recipe).toString());
		tag.putFloat("Melt", 1);
		tag.putFloat("Pull", pull);
		puller.load(tag);
	}

	/** Its own goggle lines; Create's stress lines want a client. */
	static String goggles(CrystalPullerBlockEntity puller) {
		List<Component> lines = new ArrayList<>();
		puller.addStatus(lines);
		return Keys.of(lines);
	}

	static Recipe<?> ours(GameTestHelper h, String path) {
		return recipe(h, McRemix.asResource(path));
	}

	static Recipe<?> recipe(GameTestHelper h, ResourceLocation id) {
		var recipe = h.getLevel().getRecipeManager().byKey(id);
		h.assertTrue(recipe.isPresent(), "the " + id + " recipe should load");
		return recipe.get();
	}

	/**
	 * A charge put in by hand (two polysilicon, boron oxide and a quartz crucible) goes into the crucible whole, melts over
	 * Blazing heat and, with argon piped in and the shaft at 16 RPM, the crystal is drawn, using its gas as it goes; the
	 * finished P-type boule waits in the pull chamber for an empty hand, and the crucible is spent.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aChargeIsMeltedAndDrawnIntoAPTypeBoule(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = puller(h, at, true, 16);
		TestPlayer player = GT.player(h, p(4, 3, 2));
		GT.click(h, player, at, Direction.NORTH, .5, new ItemStack(ModPowerGrid.POLYSILICON.get(), 2));
		h.assertTrue(puller.loadedRecipe() == null, "two polysilicon alone are no charge");
		GT.click(h, player, at, Direction.NORTH, .5, ModSilicon.BORON_OXIDE.asStack());
		GT.click(h, player, at, Direction.NORTH, .5, ModSilicon.QUARTZ_CRUCIBLE.asStack());
		h.assertTrue(gas(puller).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE) == 1000,
			"a pipe at its side should fill it with argon");
		h.assertTrue(gas(puller).fill(Chemical.NITROGEN.stack(100), FluidAction.SIMULATE) == 0,
			"it should take no gas it doesn't pull under");
		h.runAtTickTime(20, () -> {
			h.assertTrue(puller.loadedRecipe() != null && puller.loadedRecipe().boule().is(ModSilicon.P_TYPE_BOULE.get()),
				"boron oxide's charge should go in whole, for a P-type boule");
			h.assertTrue(puller.status() == Status.MELTING, "over Blazing heat it should be melting, is " + puller.status());
			h.assertTrue(h.getBlockState(at).getValue(CrystalPullerBlock.LIT), "it should glow while its charge melts");
		});
		h.runAtTickTime(CrystalPullerBlockEntity.MELT_TICKS + 60, () -> {
			h.assertTrue(puller.status() == Status.PULLING, "melted, at 16 RPM, it should pull, is " + puller.status());
			h.assertTrue(puller.pull(1) > 0 && puller.pull(1) < .1f, "a few seconds in, the crystal should be a little "
				+ "drawn, is " + puller.pull(1));
			h.assertTrue(puller.gas().getAmount() < 1000, "pulling should use argon");
			h.assertTrue(goggles(puller).contains("[esoterra_core.goggles.crystal_puller.pulling]"), goggles(puller));
			// the rest of a minute's pull, done at once
			melted(puller, P_TYPE, .999f);
		});
		h.runAtTickTime(CrystalPullerBlockEntity.MELT_TICKS + 80, () -> {
			h.assertTrue(puller.made().is(ModSilicon.P_TYPE_BOULE.get()), "the boule should be done, made " + puller.made());
			h.assertTrue(puller.loadedRecipe() == null, "the crucible should be spent with the pull");
			h.assertFalse(h.getBlockState(at).getValue(CrystalPullerBlock.LIT), "empty, it stops glowing");
			h.assertTrue(goggles(puller).contains("[esoterra_core.goggles.crystal_puller.made]"), goggles(puller));
			GT.click(h, player, at, Direction.NORTH, .5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModSilicon.P_TYPE_BOULE.get()) == 1 && puller.made().isEmpty(),
				"an empty hand should take the boule out");
			h.succeed();
		});
	}

	/** Red phosphorus's charge grows an N-type boule, and the head's sides reach the furnace as its own do. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void redPhosphorusGrowsAnNTypeBoule(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = puller(h, at, true, 0);
		var funnel = h.getBlockEntity(at.above()).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.EAST)
			.orElseThrow(IllegalStateException::new);
		for (ItemStack stack : List.of(new ItemStack(ModPowerGrid.POLYSILICON.get(), 2), ModSilicon.RED_PHOSPHORUS.asStack(),
			ModSilicon.QUARTZ_CRUCIBLE.asStack()))
			h.assertTrue(ItemHandlerHelper.insertItem(funnel, stack, false).isEmpty(), "a funnel on the pull chamber should put "
				+ stack + " in");
		h.runAtTickTime(20, () -> {
			h.assertTrue(puller.loadedRecipe() != null && puller.loadedRecipe().boule().is(ModSilicon.N_TYPE_BOULE.get()),
				"red phosphorus's charge should be for an N-type boule");
			h.succeed();
		});
	}

	/** Turned past 16 RPM, a crystal part drawn loses its structure and is melted back to start again. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void pastSixteenRpmTheCrystalMeltsBack(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = puller(h, at, true, 32);
		gas(puller).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE);
		melted(puller, P_TYPE, .5f);
		h.runAtTickTime(10, () -> {
			h.assertTrue(puller.status() == Status.TOO_FAST, "at 32 RPM it should be too fast, is " + puller.status());
			h.assertTrue(puller.pull(1) == 0, "the crystal should be melted back, is " + puller.pull(1) + " drawn");
			h.assertTrue(puller.loadedRecipe() != null, "the charge should stay in, to start again");
			h.assertTrue(goggles(puller).contains("[esoterra_core.goggles.crystal_puller.too_fast]"), goggles(puller));
			h.succeed();
		});
	}

	/**
	 * It waits for what it lacks, saying so: Searing heat is too cold to melt the charge, with no argon the melted charge
	 * waits, and with its shaft still it waits to be turned.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void itWaitsForBlazingHeatArgonAndATurningShaft(GameTestHelper h) {
		CrystalPullerBlockEntity cold = puller(h, p(2, 3, 4), false, 16);
		CrystalPullerBlockEntity noGas = puller(h, p(6, 3, 4), true, 16);
		CrystalPullerBlockEntity still = puller(h, p(10, 3, 4), true, 0);
		gas(cold).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE);
		gas(still).fill(Chemical.ARGON.stack(1000), FluidAction.EXECUTE);
		melted(cold, P_TYPE, 0);
		melted(noGas, P_TYPE, 0);
		melted(still, P_TYPE, 0);
		h.runAtTickTime(10, () -> {
			h.assertTrue(cold.status() == Status.TOO_COLD, "over Searing heat it should be too cold, is " + cold.status());
			h.assertTrue(cold.melt(1) < 1, "too cold, the melt should start to freeze");
			h.assertTrue(goggles(cold).contains("[esoterra_core.goggles.crystal_puller.too_cold]"), goggles(cold));
			h.assertTrue(noGas.status() == Status.NO_GAS, "with no argon it should wait, is " + noGas.status());
			h.assertTrue(noGas.pull(1) == 0, "with no argon nothing should be drawn");
			h.assertTrue(goggles(noGas).contains("[esoterra_core.goggles.crystal_puller.no_gas]"), goggles(noGas));
			h.assertTrue(still.status() == Status.STILL, "with its shaft still it should wait, is " + still.status());
			h.assertTrue(goggles(still).contains("[esoterra_core.goggles.crystal_puller.still]"), goggles(still));
			h.succeed();
		});
	}

	/** Broken before its charge melts, it gives the charge back but the crucible, which went into the fire. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void brokenUnmeltedItGivesTheChargeBack(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = puller(h, at, false, 0);
		CompoundTag tag = puller.saveWithoutMetadata();
		tag.putString("Loaded", McRemix.asResource(P_TYPE).toString());
		puller.load(tag);
		h.setBlock(at.below(), Blocks.STONE);
		List<ItemStack> drops = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.stream().anyMatch(s -> s.is(ModSilicon.CRYSTAL_PULLER.get().asItem())),
			"the puller should drop itself: " + drops);
		h.assertTrue(drops.stream().anyMatch(s -> s.is(ModPowerGrid.POLYSILICON.get())), "and its polysilicon: " + drops);
		h.assertTrue(drops.stream().anyMatch(s -> s.is(ModSilicon.BORON_OXIDE.get())), "and its dopant: " + drops);
		h.assertFalse(drops.stream().anyMatch(s -> s.is(ModSilicon.QUARTZ_CRUCIBLE.get())), "but not the crucible: "
			+ drops);
		h.assertTrue(h.getBlockState(at.above()).isAir(), "its pull chamber should go with it");
		h.succeed();
	}

	/**
	 * The chain's recipes: each dopant's charge pulled over Blazing heat, under 250 mB of argon, at 16 RPM at most; a boule
	 * sawn into 16 wafers, lapped with alumina, etched in caustic soda and polished with sandpaper on one line; the oxide
	 * fired Searing; three loops of photoresist, photomask (kept), developer and hydrofluoric acid for an etched wafer;
	 * the dopants, crucible and acids made as the real ones are; and the old cast ingot and its wafers gone.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theWaferChainIsTheRealProcess(GameTestHelper h) {
		for (String path : List.of(P_TYPE, N_TYPE)) {
			h.assertTrue(ours(h, path) instanceof CrystalPullingRecipe pulling && pulling.heat() == HeatLevel.BLAZING
				&& pulling.maxSpeed() == 16 && pulling.gas() != null && pulling.gas().test(Chemical.ARGON.stack(250))
				&& pulling.gasAmount() == 250, path + " should pull over Blazing heat, under 250 mB of argon, at 16 RPM");
			CrystalPullingRecipe pulling = (CrystalPullingRecipe) ours(h, path);
			long poly = pulling.getIngredients().stream().filter(i -> i.test(new ItemStack(ModPowerGrid.POLYSILICON.get())))
				.count();
			boolean crucible = pulling.getIngredients().stream().anyMatch(i -> i.test(ModSilicon.QUARTZ_CRUCIBLE.asStack()));
			ItemStack dopant = path.equals(P_TYPE) ? ModSilicon.BORON_OXIDE.asStack() : ModSilicon.RED_PHOSPHORUS.asStack();
			h.assertTrue(poly == 2 && crucible && pulling.getIngredients().stream().anyMatch(i -> i.test(dopant)),
				path + " should take two polysilicon, its dopant and a crucible");
		}
		for (String kind : List.of("p", "n")) {
			ProcessingRecipe<?> saw = (ProcessingRecipe<?>) ours(h, "cutting/" + kind + "_type_boule");
			h.assertTrue(saw.getResultItem(h.getLevel().registryAccess()).getCount() == 16,
				"a " + kind + "-type boule should saw into 16 wafers");
			SequencedAssemblyRecipe line = (SequencedAssemblyRecipe) ours(h, "sequenced_assembly/" + kind + "_type_wafer");
			List<SequencedRecipe<?>> steps = line.getSequence();
			h.assertTrue(steps.size() == 3 && steps.get(0).getRecipe().getIngredients().stream()
					.anyMatch(i -> i.test(ModItems.ALUMINA.asStack()))
					&& steps.get(1).getRecipe().getFluidIngredients().get(0).test(Chemical.CAUSTIC_SODA.stack(25))
					&& steps.get(2).getRecipe().getIngredients().stream()
						.anyMatch(i -> i.test(AllItems.SAND_PAPER.asStack())),
				"the " + kind + "-type line should lap with alumina, etch in caustic soda and polish with sandpaper");
		}
		// dies: the four whole ones inside each wafer's rim
		for (String[] cut : new String[][] { { "p_type_wafer", "p_type_die" }, { "n_type_wafer", "n_type_die" },
			{ "etched_wafer", "etched_die" } }) {
			ProcessingRecipe<?> dicing = (ProcessingRecipe<?>) ours(h, "cutting/" + cut[0]);
			ItemStack dies = dicing.getResultItem(h.getLevel().registryAccess());
			h.assertTrue(dies.getCount() == 4 && dies.getItem() == item(cut[1]) && dicing.getRollableResults().size() == 1,
				"a saw should dice the " + cut[0] + " into 4 " + cut[1] + "s and nothing else, gives " + dies);
		}
		ours(h, "firing/oxidized_wafer");
		SequencedAssemblyRecipe etching = (SequencedAssemblyRecipe) ours(h, "sequenced_assembly/etched_wafer");
		h.assertTrue(etching.getLoops() == 3, "etching should take three loops, takes " + etching.getLoops());
		List<SequencedRecipe<?>> steps = etching.getSequence();
		h.assertTrue(steps.size() == 4
				&& steps.get(0).getRecipe().getFluidIngredients().get(0).test(Chemical.PHOTORESIST.stack(25))
				&& steps.get(1).getRecipe() instanceof DeployerApplicationRecipe mask && mask.shouldKeepHeldItem()
				&& mask.getIngredients().get(1).test(ModSilicon.PHOTOMASK.asStack())
				&& steps.get(2).getRecipe().getFluidIngredients().get(0).test(Chemical.CAUSTIC_SODA.stack(25))
				&& steps.get(3).getRecipe().getFluidIngredients().get(0).test(Chemical.HYDROFLUORIC_ACID.stack(25)),
			"each loop should coat, expose through a kept photomask, develop and etch");
		for (String path : List.of("mixing/boric_acid", "firing/boron_oxide", "compacting/phosphate_briquette",
			"arc_furnace/red_phosphorus", "arc_furnace/quartz_crucible", "mixing/hydrofluoric_acid", "mixing/photoresist",
			"crafting/photomask", "crystal_puller"))
			ours(h, path);
		h.assertTrue(h.getLevel().getRecipeManager().byKey(McRemix.asResource("arc_furnace/silicon_ingot")).isEmpty()
			&& h.getLevel().getRecipeManager().byKey(McRemix.asResource("cutting/silicon_wafer")).isEmpty(),
			"the cast ingot and its wafers should be gone");
		h.succeed();
	}

	static Item item(String id) {
		return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(McRemix.asResource(id));
	}

	/**
	 * A saw dices a polished or etched wafer into the four whole dies inside its rim (0.119.0), and a gold blade, too soft
	 * for stone, is too soft for silicon: a wafer skates across it and comes off whole, as a boule does.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aSawDicesWafersButAGoldBladeIsTooSoft(GameTestHelper h) {
		BlockPos polished = p(3, 2, 3), etched = p(12, 2, 3), golden = p(3, 2, 12);
		SawTests.upwardSaw(h, polished, SawBlades.IRON, 64);
		SawTests.upwardSaw(h, etched, SawBlades.DIAMOND, 64);
		SawTests.upwardSaw(h, golden, SawBlades.GOLD, 64);
		boolean[] skated = { false };
		h.onEachTick(() -> {
			if (SawTests.skating(h, golden))
				skated[0] = true;
		});
		Recipe<?> slicing = ours(h, "cutting/p_type_boule");
		h.assertTrue(!SawBlades.GOLD.canUse(slicing, ModSilicon.P_TYPE_BOULE.asStack())
			&& SawBlades.IRON.canUse(slicing, ModSilicon.P_TYPE_BOULE.asStack()),
			"a gold blade should leave a boule uncut, an iron one slice it");
		h.startSequence()
			.thenExecuteAfter(5, () -> {
				h.assertTrue(SawTests.feed(h, polished, ModSilicon.P_TYPE_WAFER.asStack()).isEmpty(),
					"the iron saw should take the P-type wafer");
				h.assertTrue(SawTests.feed(h, etched, ModSilicon.ETCHED_WAFER.asStack()).isEmpty(),
					"the diamond saw should take the etched wafer");
				h.assertTrue(SawTests.feed(h, golden, ModSilicon.N_TYPE_WAFER.asStack()).isEmpty(),
					"the golden saw should take the N-type wafer");
			})
			.thenWaitUntil(() -> {
				h.assertTrue(SawTests.itemsAround(h, polished, ModSilicon.P_TYPE_DIE.get()) == 4,
					"the P-type wafer should come off as 4 dies");
				h.assertTrue(SawTests.itemsAround(h, etched, ModSilicon.ETCHED_DIE.get()) == 4,
					"the etched wafer should come off as 4 dies");
				h.assertTrue(SawTests.sawAt(h, golden).inventory.isEmpty(), "the N-type wafer should leave the golden saw");
			})
			.thenExecute(() -> {
				h.assertTrue(skated[0], "the wafer should skate across the golden blade");
				h.assertTrue(SawTests.itemsAround(h, golden, ModSilicon.N_TYPE_WAFER.get()) == 1
					&& SawTests.itemsAround(h, golden, ModSilicon.N_TYPE_DIE.get()) == 0,
					"the N-type wafer should come off the golden saw whole");
				h.assertTrue(SawTests.itemsAround(h, polished, ModSilicon.P_TYPE_WAFER.get()) == 0,
					"nothing should be left of the P-type wafer");
			})
			.thenSucceed();
	}

	/**
	 * Mined, galena and sphalerite now and then give the fluorite of their veins and rock salt the borax of its dried-up
	 * sea, never with Silk Touch; crushing their blocks turns them up more often.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void veinsGiveFluoriteAndRockSaltBorax(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE), silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		int fluorite = 0, borax = 0, silky = 0;
		Block galena = ModOres.ore(Mineral.GALENA, Host.STONE), sphalerite = ModOres.ore(Mineral.SPHALERITE, Host.STONE);
		// 200 of each: at 6% and 8%, none at all would be a chance in a million
		for (int i = 0; i < 200; i++) {
			for (Block ore : List.of(galena, sphalerite)) {
				h.setBlock(at, ore);
				fluorite += count(GT.breakWith(h, at, pickaxe.copy()), ModSilicon.FLUORITE.get().asItem());
			}
			h.setBlock(at, ModOres.ROCK_SALT.get());
			borax += count(GT.breakWith(h, at, pickaxe.copy()), ModSilicon.BORAX.get().asItem());
		}
		for (int i = 0; i < 50; i++)
			for (Block block : List.of(galena, sphalerite, ModOres.ROCK_SALT.get())) {
				h.setBlock(at, block);
				List<ItemStack> drops = GT.breakWith(h, at, silk.copy());
				silky += count(drops, ModSilicon.FLUORITE.get().asItem()) + count(drops, ModSilicon.BORAX.get().asItem());
			}
		h.assertTrue(fluorite > 0, "galena and sphalerite should now and then give fluorite");
		h.assertTrue(borax > 0, "rock salt should now and then give borax");
		h.assertTrue(silky == 0, "Silk Touch should leave the gangue in the block, it gave " + silky);
		// galena's crushing is Create's lead ore recipe, taken over (0.45.0); sphalerite's is the mod's own
		for (Recipe<?> crushing : List.of(recipe(h, new ResourceLocation("create", "crushing/lead_ore")),
			ours(h, "crushing/sphalerite_ore")))
			h.assertTrue(((ProcessingRecipe<?>) crushing).getRollableResults().stream()
				.anyMatch(r -> r.getStack().is(ModSilicon.FLUORITE.get()) && r.getChance() > .1f),
				"crushing " + crushing.getId() + " should give fluorite more often");
		h.assertTrue(((ProcessingRecipe<?>) ours(h, "crushing/rock_salt")).getRollableResults().stream()
			.anyMatch(r -> r.getStack().is(ModSilicon.BORAX.get()) && r.getChance() > .1f),
			"crushing rock salt should give borax more often");
		h.succeed();
	}

	/**
	 * A drill or an explosion taking the pull chamber, with no hand to break the furnace first, brings the furnace down
	 * a tick later, dropping the Crystal Puller once.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void losingItsChamberDropsThePullerOnce(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		BlockState furnace = ModSilicon.CRYSTAL_PULLER.getDefaultState();
		h.setBlock(at, furnace);
		h.setBlock(at.above(), CrystalPullerBlock.head(furnace));
		h.getLevel().destroyBlock(h.absolutePos(at.above()), true); // as a drill breaks a block
		h.succeedWhen(() -> {
			h.assertBlockNotPresent(ModSilicon.CRYSTAL_PULLER.get(), at);
			AABB box = new AABB(h.absolutePos(at)).inflate(3);
			int dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, box,
				e -> e.getItem().is(ModSilicon.CRYSTAL_PULLER.get().asItem())).stream()
				.mapToInt(e -> e.getItem().getCount()).sum();
			h.assertTrue(dropped == 1, "the furnace should drop one Crystal Puller, it dropped " + dropped);
		});
	}

	/** A pack's recipe that gives no top speed worth the name is read as 1 RPM, so it can still be pulled. */
	@GameTest(template = GT.PLATFORM)
	public static void aTopSpeedOfNothingIsReadAsOneRpm(GameTestHelper h) {
		JsonObject json = JsonParser.parseString("{\"type\": \"esoterra_core:crystal_pulling\", \"max_speed\": 0, "
			+ "\"processingTime\": 100, \"ingredients\": [{\"item\": \"esoterra_core:polysilicon\"}], "
			+ "\"results\": [{\"item\": \"esoterra_core:p_type_boule\"}]}").getAsJsonObject();
		CrystalPullingRecipe recipe = ModRecipes.CRYSTAL_PULLING_SERIALIZER.get().fromJson(McRemix.asResource("slow"), json);
		float step = recipe.progressAt(16);
		h.assertTrue(recipe.maxSpeed() == 1 && Float.isFinite(step) && step > 0,
			"a top speed of 0 should be read as 1 RPM, not " + recipe.maxSpeed() + " (a step of " + step + ")");
		h.succeed();
	}

	private static int count(List<ItemStack> drops, Item item) {
		return drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * Hydrofluoric acid pumped through windowed pipes, Create's copper one and a steel one, eats their windows through: a
	 * pipe gives way, dropping the pipe it was made from; plain steel pipes carry it to the end of their line.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 220)
	public static void hydrofluoricAcidEatsWindowedPipes(GameTestHelper h) {
		Fluid acid = Chemical.HYDROFLUORIC_ACID.fluid();
		Block copperPump = AllBlocks.MECHANICAL_PUMP.get(), cog = AllBlocks.COGWHEEL.get();
		Block steelPump = FluidPartTests.pump(FluidPartMaterial.STEEL);
		Block steelCog = KineticFamilies.get("steel_cogwheel").get();
		Block glass = AllBlocks.GLASS_FLUID_PIPE.get();
		Block steelWindow = ModFluidBlocks.windowedPipe(FluidPartMaterial.STEEL).get();
		Block steel = FluidPartTests.pipe(FluidPartMaterial.STEEL), steelTank = FluidPartTests.tank(FluidPartMaterial.STEEL);
		BlockPos copperLane = p(2, 2, 3), windowLane = p(2, 2, 8), plainLane = p(2, 2, 13);
		FluidPartTests.line(h, copperLane, acid, copperPump, cog, 32, AllBlocks.FLUID_TANK.get(), glass, glass);
		FluidPartTests.line(h, windowLane, acid, steelPump, steelCog, 32, steelTank, steelWindow, steelWindow);
		BlockPos plainEnd = FluidPartTests.line(h, plainLane, acid, steelPump, steelCog, 32, steelTank, steel, steel);
		// the acid running out of the broken line washes what a pipe dropped along with it, so look for it as it falls
		boolean[] gaveBack = new boolean[2];
		h.onEachTick(() -> {
			gaveBack[0] |= FluidPartTests.dropped(h, copperLane.east(2), AllBlocks.FLUID_PIPE.get().asItem()) > 0;
			gaveBack[1] |= FluidPartTests.dropped(h, windowLane.east(2), steel.asItem()) > 0;
		});
		h.runAtTickTime(200, () -> {
			for (BlockPos lane : List.of(copperLane, windowLane)) {
				Block window = lane == copperLane ? glass : steelWindow;
				h.assertTrue(!h.getBlockState(lane.east(2)).is(window) || !h.getBlockState(lane.east(3)).is(window),
					"acid should eat a window in the lane at " + lane);
			}
			h.assertTrue(gaveBack[0], "Create's glass pipe should give back its copper pipe; there are "
				+ around(h, copperLane));
			h.assertTrue(gaveBack[1], "the steel windowed pipe should give back its steel pipe; there are "
				+ around(h, windowLane));
			GT.assertIs(h, plainLane.east(2), steel);
			GT.assertIs(h, plainLane.east(3), steel);
			h.assertTrue(FluidPartTests.tankAt(h, plainEnd).getTankInventory().getFluid().getFluid().isSame(acid),
				"plain steel pipes should carry the acid to the end");
			h.succeed();
		});
	}

	/** What stands where a lane's windows were, and what lies about: for a failure's message. */
	private static String around(GameTestHelper h, BlockPos lane) {
		AABB box = new AABB(h.absolutePos(lane.east(2))).inflate(3);
		return h.getBlockState(lane.east(2)).getBlock() + " and " + h.getBlockState(lane.east(3)).getBlock()
			+ " where the windows were, and " + h.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
				.map(e -> e.getItem().toString()).toList() + " about";
	}

	/**
	 * Lab glass holding hydrofluoric acid cracks at once, cold or not, and shatters, spilling it; a hand flask won't take
	 * it at all.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void hydrofluoricAcidCracksLabGlass(GameTestHelper h) {
		BlockPos flask = p(4, 2, 4);
		h.setBlock(flask, ModBlocks.ROUND_FLASK.getDefaultState());
		((RoundFlaskBlockEntity) h.getBlockEntity(flask)).handler().fill(Chemical.HYDROFLUORIC_ACID.stack(1000),
			FluidAction.EXECUTE);
		FluidStack acid = Chemical.HYDROFLUORIC_ACID.stack(250);
		h.assertTrue(Etching.etchesGlass(acid) && !Etching.etchesGlass(Chemical.SULFURIC_ACID.stack(250)),
			"hydrofluoric acid, and only it, should eat glass");
		h.assertFalse(FlaskItem.takes(acid), "a hand flask should not take hydrofluoric acid");
		h.runAtTickTime(20, () -> h.assertTrue(LabGlass.cracked(h.getBlockState(flask)),
			"a cold flask holding hydrofluoric acid should crack"));
		h.runAtTickTime(20 + LabGlass.SHATTERS_AFTER + 10, () -> {
			h.assertBlockNotPresent(ModBlocks.ROUND_FLASK.get(), flask);
			h.assertTrue(h.getBlockState(flask).getFluidState().getType().isSame(Chemical.HYDROFLUORIC_ACID.fluid()),
				"the acid should spill where the flask stood");
			h.succeed();
		});
	}
}
