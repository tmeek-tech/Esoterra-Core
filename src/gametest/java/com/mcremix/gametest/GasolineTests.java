package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.GlassLabTests.amount;
import static com.mcremix.gametest.GlassLabTests.fire;
import static com.mcremix.gametest.GlassLabTests.fluids;
import static com.mcremix.gametest.GlassLabTests.roof;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.lab.BenchGlassBlockEntity;
import com.mcremix.oil.EngineFuel;
import com.mcremix.oil.FuelEngineBlockEntity;
import com.mcremix.oil.GasolineEngineBlockEntity;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOil;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Gasoline and the gasoline engine (0.55.0, Taran: "Can you add gasoline engines and have one visible on the hood of the
 * off-roader?"): naphtha reformed over alumina, and the engine a redstone signal starts. The off-roader's V6 is in
 * {@link CarTests}, and the engine on the moon in {@link MoonTests}.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class GasolineTests {

	/** A gasoline engine at {@code rel} facing north, its shaft along x, given {@code fuel} at its top. */
	static GasolineEngineBlockEntity engine(GameTestHelper h, BlockPos rel, FluidStack fuel) {
		h.setBlock(rel, ModOil.GASOLINE_ENGINE.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING,
			Direction.NORTH));
		GasolineEngineBlockEntity engine = (GasolineEngineBlockEntity) h.getBlockEntity(rel);
		if (!fuel.isEmpty())
			h.assertTrue(fluids(engine, Direction.UP).fill(fuel, FluidAction.EXECUTE) == fuel.getAmount(),
				"the engine should take " + of(fuel) + " at its top");
		return engine;
	}

	/** Its own goggle lines (see {@link CrudeOilTests#goggles}). */
	static String goggles(FuelEngineBlockEntity engine) {
		List<Component> lines = new ArrayList<>();
		try {
			engine.addToGoggleTooltip(lines, false);
		} catch (RuntimeException | LinkageError clientOnly) {
			// the engine's own lines are in by now
		}
		return Keys.of(lines);
	}

	/**
	 * Naphtha in a Steel Furnace burning Hot, with alumina in its chamber, is reformed into gasoline, 225 mB and 50 of
	 * hydrogen for every 250; with no alumina it is left for cracking, which wants steam and Searing, and nothing is
	 * made. A hot tube over a fire with alumina in it reforms it too.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void naphthaOverAluminaIsReformedIntoGasolineAndHydrogen(GameTestHelper h) {
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.fed(h, p(3, 2, 4), Chemical.WOOD_SPIRIT.stack(2),
			Chemical.NAPHTHA.stack(500));
		SteelFurnaceBlockEntity bare = SteelFurnaceTests.fed(h, p(9, 2, 4), Chemical.WOOD_SPIRIT.stack(2),
			Chemical.NAPHTHA.stack(500));
		furnace.insertIntoChamber(new ItemStack(ModItems.ALUMINA.get(), 2));
		BlockPos tube = p(6, 3, 10);
		fire(h, tube.below());
		h.setBlock(tube, ModBlocks.HOT_TUBE.getDefaultState());
		roof(h, tube);
		fluids(h.getBlockEntity(tube), Direction.NORTH).fill(Chemical.NAPHTHA.stack(250), FluidAction.EXECUTE);
		h.getBlockEntity(tube).getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(
			slots -> slots.insertItem(0, ModItems.ALUMINA.asStack(), false));
		h.succeedWhen(() -> {
			h.assertTrue(furnace.feed().isEmpty(), "waiting for the naphtha to be reformed, " + furnace.feed().getAmount()
				+ " mB left; " + furnace.job() + " at " + furnace.getHeat());
			h.assertTrue(holds(furnace.product(0), Chemical.GASOLINE, 450), "450 mB of gasoline, have "
				+ of(furnace.product(0)));
			h.assertTrue(holds(furnace.product(1), Chemical.HYDROGEN, 100), "100 mB of hydrogen, have "
				+ of(furnace.product(1)));
			h.assertTrue(bare.feed().getAmount() == 500 && bare.product(0).isEmpty(),
				"with no alumina nothing should be made at Hot: " + bare.job() + ", " + of(bare.product(0)));
			IFluidHandler made = fluids(h.getBlockEntity(tube), Direction.DOWN);
			h.assertTrue(amount(made, Chemical.GASOLINE) == 225 && amount(made, Chemical.HYDROGEN) == 50,
				"the hot tube should reform 250 mB into 225 of gasoline and 50 of hydrogen, made "
					+ amount(made, Chemical.GASOLINE) + " and " + amount(made, Chemical.HYDROGEN) + ", "
					+ ((BenchGlassBlockEntity) h.getBlockEntity(tube)).job());
			FluidStack drawn = SteelFurnaceTests.pipes(furnace).drain(100, FluidAction.SIMULATE);
			h.assertTrue(holds(drawn, Chemical.GASOLINE, 100), "a pipe should draw the gasoline off, drew " + of(drawn));
		});
	}

	/**
	 * Fuelled with gasoline it waits, switched off, until a redstone signal comes; then its starter turns it over for
	 * half a second and it runs at 64 RPM with 128 su a RPM, burning a mB a tick. Take the signal away and it stops at
	 * once. Fuel goes in only at its top and bottom, only gasoline or naphtha.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aGasolineEngineStartsOnRedstoneAndStopsWhenItGoes(GameTestHelper h) {
		BlockPos at = p(4, 2, 4), key = at.north();
		GasolineEngineBlockEntity engine = engine(h, at, Chemical.GASOLINE.stack(1000));
		h.assertTrue(!engine.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).isPresent()
			&& !engine.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.SOUTH).isPresent()
			&& !engine.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).isPresent()
			&& fluids(engine, Direction.DOWN).fill(Chemical.DIESEL.stack(100), FluidAction.SIMULATE) == 0
			&& fluids(engine, Direction.DOWN).drain(100, FluidAction.SIMULATE).isEmpty(),
			"fuel should go in only at its top and bottom, only gasoline or naphtha, and none come out");
		h.assertTrue(engine.kind() == EngineFuel.GASOLINE, "it should run on gasoline");
		long[] keyed = { -1 }, fuel = { -1 };
		h.startSequence()
			.thenIdle(20)
			.thenExecute(() -> {
				h.assertTrue(!engine.running() && engine.starting() == 0, "with no signal it should not start");
				h.assertTrue(goggles(engine).contains("[mcremix.goggles.gasoline_engine.switched_off]"),
					"its goggles should say it is switched off: " + goggles(engine));
				h.setBlock(key, Blocks.REDSTONE_BLOCK);
				keyed[0] = h.getTick();
			})
			.thenExecuteAfter(2, () -> h.assertTrue(engine.powered() && engine.starting() > 0 && !engine.running(),
				"given a signal its starter should turn it over: powered " + engine.powered() + ", starting "
					+ engine.starting()))
			.thenWaitUntil(() -> h.assertTrue(engine.running(), "waiting for it to fire"))
			.thenExecute(() -> {
				long took = h.getTick() - keyed[0];
				h.assertTrue(took >= GasolineEngineBlockEntity.START_TICKS && took <= GasolineEngineBlockEntity.START_TICKS + 3,
					"it should fire after half a second on the starter, took " + took + " ticks");
				h.assertTrue(Math.abs(engine.getSpeed()) == GasolineEngineBlockEntity.SPEED
					&& engine.calculateAddedStressCapacity() == GasolineEngineBlockEntity.SU_PER_RPM,
					"it should run at 64 RPM with 128 su a RPM, runs at " + engine.getSpeed() + " with "
						+ engine.calculateAddedStressCapacity());
				h.assertTrue(goggles(engine).contains("[mcremix.goggles.gasoline_engine.running]"),
					"its goggles should say it runs: " + goggles(engine));
				fuel[0] = engine.tank().getFluidAmount();
			})
			.thenIdle(20)
			.thenExecute(() -> {
				long burnt = fuel[0] - engine.tank().getFluidAmount();
				h.assertTrue(burnt >= 19 && burnt <= 21, "it should burn a mB a tick, burnt " + burnt + " in 20");
				h.setBlock(key, Blocks.AIR);
			})
			.thenExecuteAfter(1, () -> {
				h.assertTrue(!engine.running() && !engine.powered() && engine.stall() == FuelEngineBlockEntity.Stall.NONE,
					"with the signal gone it should stop, not stall: " + engine.stall());
				h.assertTrue(goggles(engine).contains("[mcremix.goggles.gasoline_engine.switched_off]"),
					"its goggles should say it is switched off: " + goggles(engine));
			})
			.thenIdle(20)
			.thenExecute(() -> h.assertTrue(!engine.running() && engine.getSpeed() == 0,
				"switched off it should stay stopped"))
			.thenSucceed();
	}

	/**
	 * On naphtha it runs at three quarters of its power. Run dry with its signal still on it stalls, its goggles saying it
	 * needs fuel; given some, they say when it will try again, and it tries again 3 seconds after it stalled.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aGasolineEngineRunsWeakerOnNaphthaAndTriesAgainAfterAStall(GameTestHelper h) {
		GasolineEngineBlockEntity naphtha = engine(h, p(3, 2, 4), Chemical.NAPHTHA.stack(1000));
		GasolineEngineBlockEntity dry = engine(h, p(9, 2, 4), Chemical.GASOLINE.stack(20));
		h.setBlock(p(3, 2, 3), Blocks.REDSTONE_BLOCK);
		h.setBlock(p(9, 2, 3), Blocks.REDSTONE_BLOCK);
		long[] stalled = { -1 };
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(naphtha.running(), "waiting for the naphtha engine to fire"))
			.thenExecute(() -> {
				h.assertTrue(Math.abs(naphtha.calculateAddedStressCapacity()
					- GasolineEngineBlockEntity.SU_PER_RPM * EngineFuel.LESSER_POWER) < 1e-3,
					"on naphtha it should run at 3/4 power, " + naphtha.calculateAddedStressCapacity() + " su a RPM");
				h.assertTrue(goggles(naphtha).contains("[mcremix.goggles.gasoline_engine.running_weaker]"),
					"its goggles should say it runs weaker: " + goggles(naphtha));
			})
			.thenWaitUntil(() -> h.assertTrue(dry.stall() == FuelEngineBlockEntity.Stall.DRY,
				"waiting for the other to run dry: running " + dry.running() + ", " + dry.tank().getFluidAmount() + " mB"))
			.thenExecute(() -> {
				stalled[0] = h.getTick();
				h.assertTrue(!dry.running() && dry.powered(), "it should stall with its signal still on");
				String said = goggles(dry);
				h.assertTrue(said.contains("[mcremix.goggles.gasoline_engine.stalled_dry]")
					&& said.contains("[mcremix.goggles.gasoline_engine.no_fuel]"),
					"its goggles should say it ran dry and needs fuel: " + said);
				fluids(dry, Direction.DOWN).fill(Chemical.GASOLINE.stack(500), FluidAction.EXECUTE);
				said = goggles(dry);
				h.assertTrue(said.contains("[mcremix.goggles.gasoline_engine.retrying]"),
					"given fuel, its goggles should say when it will try again: " + said);
			})
			.thenExecuteAfter(GasolineEngineBlockEntity.RETRY_TICKS - 5, () -> h.assertTrue(!dry.running()
				&& dry.starting() == 0, "it should wait 3 seconds before trying again"))
			.thenWaitUntil(() -> h.assertTrue(dry.running(), "waiting for it to try again"))
			.thenExecute(() -> {
				long waited = h.getTick() - stalled[0];
				h.assertTrue(waited >= GasolineEngineBlockEntity.RETRY_TICKS + GasolineEngineBlockEntity.START_TICKS - 1,
					"it should try again after 3 seconds, then turn over, waited " + waited);
			})
			.thenSucceed();
	}

	/**
	 * The engine's, the reforming's and the car V6's recipes load, and gasoline is tagged as other mods know it. Since
	 * 0.57.0 the engine, a V6, takes a belt for its cams, and the car's V6 is one gasoline engine made to fit.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theGasolineRecipesLoad(GameTestHelper h) {
		var recipes = h.getLevel().getRecipeManager();
		for (String id : new String[] { "gasoline_engine", "steel_furnace/naphtha_reforming",
			"mechanical_crafting/offroader_gasoline_engine" })
			h.assertTrue(recipes.byKey(McRemix.asResource(id)).isPresent(), "no recipe " + id);
		h.assertTrue(recipes.byKey(McRemix.asResource("gasoline_engine")).get().getIngredients().stream()
			.anyMatch(i -> i.test(AllItems.BELT_CONNECTOR.asStack())), "the V6 should take a belt for its cams");
		long engines = recipes.byKey(McRemix.asResource("mechanical_crafting/offroader_gasoline_engine")).get()
			.getIngredients().stream().filter(i -> i.test(ModOil.GASOLINE_ENGINE.asStack())).count();
		h.assertTrue(engines == 1, "the car's V6 should take one gasoline engine, not " + engines);
		h.assertTrue(Chemical.GASOLINE.fluid().is(EngineFuel.GASOLINE.fuel)
			&& Chemical.NAPHTHA.fluid().is(EngineFuel.GASOLINE.lesser)
			&& Chemical.GASOLINE.fluid().is(TagKey.create(Registries.FLUID, new ResourceLocation("forge", "gasoline"))),
			"gasoline and naphtha should be tagged as the gasoline engine's fuels, and gasoline as forge's");
		h.succeed();
	}
}
