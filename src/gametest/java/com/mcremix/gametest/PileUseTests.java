package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;

import org.patryk3211.powergrid.electricity.creative.CreativeSourceBlockEntity;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.pile.IrradiatingRecipe;
import com.mcremix.pile.PileLoads;
import com.mcremix.radiation.Radiation;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.rareearths.SeparatingRecipe;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPileUses;
import com.mcremix.registry.ModPlatinum;
import com.mcremix.rtg.PoloniumHeaterBlock;
import com.mcremix.rtg.PoloniumHeaterBlockEntity;
import com.mcremix.rtg.RtgBlock;
import com.mcremix.rtg.RtgBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The pile's uses (0.133.0, cards 118 to 127). The Radioisotope Generator: a plutonium-238 heat source among lead
 * telluride couples, about 120 W at 28 V with no fuel and nothing turning, a quarter of that lost for each side against
 * a solid block, radiating as its heat source does, loaded by hand and emptied by a wrench. The Polonium Heater: over
 * two beads' worth Searing, falling a step each 138 days as its polonium turns to lead, heating whatever is set on it
 * as a fire of its heat (but no fire a bellows can fan), up to four beads, and keeping its polonium when broken.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PileUseTests {
	// ---------------------------------------------------------------- the generator

	static RtgBlockEntity rtg(GameTestHelper h, BlockPos at) {
		if (h.getBlockEntity(at) instanceof RtgBlockEntity rtg)
			return rtg;
		throw new GameTestAssertException("no generator at " + at);
	}

	static ItemStack heatSource() {
		return ModPileUses.PLUTONIUM_238_HEAT_SOURCE.asStack();
	}

	/**
	 * Loaded, and wired + to + and - to - to a source held at 28 V, half its 56 V, it gives the most it can: about
	 * 124 W, as Curiosity's generator gave at first. Two sides against stone, it can give half that, and gives it at
	 * 19.8 V. Its heat source taken out, it gives nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aGeneratorGivesAbout120WattsAt28Volts(GameTestHelper h) {
		BlockPos at = p(4, 2, 2), source = p(4, 2, 6);
		h.setBlock(at, ModPileUses.RADIOISOTOPE_GENERATOR.getDefaultState());
		rtg(h, at).setHeatSource(heatSource());
		ElectrolysisTests.source(h, source, 28);
		ElectrolysisTests.wireUp(h, source, at);
		h.startSequence()
			.thenIdle(60)
			.thenExecute(() -> {
				RtgBlockEntity rtg = rtg(h, at);
				h.assertTrue(rtg.openFins() == 4, "with nothing beside it all four fins should be open, " + rtg.openFins());
				h.assertTrue(near(RtgBlockEntity.MOST_WATTS, 124.4, 0.2), "at best it should give about 124 W, "
					+ RtgBlockEntity.MOST_WATTS);
				h.assertTrue(near(rtg.volts(), 28, 0.6) && near(rtg.watts(), RtgBlockEntity.MOST_WATTS, 4),
					"into 28 V it should give about " + RtgBlockEntity.watts(RtgBlockEntity.MOST_WATTS) + " at 28 V, gives "
						+ RtgBlockEntity.watts(rtg.watts()) + " at " + rtg.volts() + " V");
				h.setBlock(at.east(), Blocks.STONE);
				h.setBlock(at.west(), Blocks.STONE);
				((CreativeSourceBlockEntity) h.getBlockEntity(source)).setValue(19.8f);
			})
			.thenIdle(60)
			.thenExecute(() -> {
				RtgBlockEntity rtg = rtg(h, at);
				double half = RtgBlockEntity.MOST_WATTS / 2;
				h.assertTrue(rtg.openFins() == 2 && near(rtg.mostWatts(), half, 0.5), "two sides against stone, it "
					+ "should have two fins open and half its power, has " + rtg.openFins() + " and " + rtg.mostWatts());
				h.assertTrue(near(rtg.volts(), 19.8, 0.6) && near(rtg.watts(), half, 3), "into 19.8 V it should give "
					+ "about " + RtgBlockEntity.watts(half) + ", gives " + RtgBlockEntity.watts(rtg.watts()) + " at "
					+ rtg.volts() + " V");
				rtg.setHeatSource(ItemStack.EMPTY);
			})
			.thenIdle(30)
			.thenExecute(() -> {
				RtgBlockEntity rtg = rtg(h, at);
				h.assertTrue(rtg.watts() == 0 && !rtg.loaded() && !h.getBlockState(at).getValue(RtgBlock.LOADED),
					"empty, it should give nothing and its plug go dark, gives " + rtg.watts());
			})
			.thenSucceed();
	}

	/**
	 * A heat source in hand goes in, one only: the next stays in hand, and the player is told it is full. A wrench takes
	 * it out into the player's pockets, and the plug on top goes dark.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aGeneratorTakesOneHeatSourceAndAWrenchTakesItOut(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.RADIOISOTOPE_GENERATOR.getDefaultState());
		TestPlayer player = GT.player(h, p(4, 2, 6));
		ItemStack held = new ItemStack(ModPileUses.PLUTONIUM_238_HEAT_SOURCE.get(), 2);
		GT.click(h, player, at, Direction.SOUTH, 0.5, held);
		h.assertTrue(rtg(h, at).loaded() && h.getBlockState(at).getValue(RtgBlock.LOADED) && held.getCount() == 1,
			"a heat source in hand should go in and light its plug, " + held.getCount() + " left in hand");
		GT.click(h, player, at, Direction.SOUTH, 0.5, held);
		h.assertTrue(held.getCount() == 1 && Keys.of(player.actionBar).contains("[esoterra_core.rtg.full]"),
			"a second should stay in hand, the player told it is full: " + held.getCount() + " in hand, told "
				+ Keys.of(player.actionBar));
		player.getInventory().clearContent();
		GT.click(h, player, at, Direction.SOUTH, 0.5, AllItems.WRENCH.asStack());
		h.assertTrue(!rtg(h, at).loaded() && !h.getBlockState(at).getValue(RtgBlock.LOADED)
			&& GT.count(player, ModPileUses.PLUTONIUM_238_HEAT_SOURCE.get()) == 1,
			"a wrench should take the heat source out into the player's pockets, has "
				+ GT.count(player, ModPileUses.PLUTONIUM_238_HEAT_SOURCE.get()));
		h.assertTrue(h.getBlockState(at).is(ModPileUses.RADIOISOTOPE_GENERATOR.get()),
			"the wrench should leave the generator where it stands");
		h.succeed();
	}

	/** Broken, a loaded generator comes away as itself, and its heat source with it. */
	@GameTest(template = GT.PLATFORM)
	public static void aBrokenGeneratorGivesBackItsHeatSource(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.RADIOISOTOPE_GENERATOR.getDefaultState());
		rtg(h, at).setHeatSource(heatSource());
		List<ItemStack> drops = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.stream().anyMatch(s -> s.is(ModPileUses.RADIOISOTOPE_GENERATOR.asItem()))
			&& drops.stream().anyMatch(s -> s.is(ModPileUses.PLUTONIUM_238_HEAT_SOURCE.get())),
			"broken, it should drop itself and its heat source: " + drops);
		h.succeed();
	}

	/**
	 * Loaded, it gives off what its heat source does, 0.25 a block away: living beside one fills a third of the
	 * haze. Its iridium and graphite stop plutonium's alphas, as the real ones' do, so that is all it gives off.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aGeneratorRadiatesAsItsHeatSource(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.RADIOISOTOPE_GENERATOR.getDefaultState());
		Vec3 beside = h.absoluteVec(Vec3.atCenterOf(at.south()));
		double empty = Radiation.rateAt(h.getLevel(), beside, null);
		rtg(h, at).setHeatSource(heatSource());
		double loaded = Radiation.rateAt(h.getLevel(), beside, null);
		double one = Radioactivity.of(heatSource());
		h.assertTrue(near(one, 0.25, 1e-9) && near(loaded - empty, one, 1e-6), "a block off it should add its heat "
			+ "source's 0.25, adds " + (loaded - empty));
		double settles = one * Radiation.GAIN / (1 - Radiation.FADE) / Radiation.FULL;
		h.assertTrue(settles > 0.28 && settles < 0.4, "living beside one should fill about a third of the haze, fills "
			+ settles);
		h.succeed();
	}

	// ---------------------------------------------------------------- the heater

	static PoloniumHeaterBlockEntity heater(GameTestHelper h, BlockPos at) {
		if (h.getBlockEntity(at) instanceof PoloniumHeaterBlockEntity heater)
			return heater;
		throw new GameTestAssertException("no polonium heater at " + at);
	}

	/** What a basin reads as the heat under it, as its recipes do: Create keeps the method to itself. */
	static BlazeBurnerBlock.HeatLevel basinHeat(GameTestHelper h, BlockPos at) {
		try {
			Method heat = BasinBlockEntity.class.getDeclaredMethod("getHeatLevel");
			heat.setAccessible(true);
			return (BlazeBurnerBlock.HeatLevel) heat.invoke(h.getBlockEntity(at));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("can't read a basin's heat", e);
		}
	}

	/** The heater at {@code at} shows {@code heat}, and the basin on it and a boiler would take that heat. */
	static void expect(GameTestHelper h, BlockPos at, HeatLevel heat, String when) {
		HeatLevel shown = h.getBlockState(at).getValue(PoloniumHeaterBlock.HEAT);
		h.assertTrue(shown == heat, when + " it should be " + heat + ", is " + shown + " ("
			+ heater(h, at).worth() + " beads' worth)");
		h.assertTrue(HeatSources.heatBelow(h.getLevel(), h.absolutePos(at.above())) == heat,
			when + " whatever is set on it should take it as " + heat);
		h.assertTrue(basinHeat(h, at.above()) == KilnBlockEntity.basinHeatOf(heat), when + " the basin on it should be "
			+ KilnBlockEntity.basinHeatOf(heat) + ", is " + basinHeat(h, at.above()));
		float boiler = BoilerHeater.findHeat(h.getLevel(), h.absolutePos(at), h.getBlockState(at));
		h.assertTrue(boiler == KilnBlockEntity.boilerHeatOf(heat), when + " a boiler on it should get "
			+ KilnBlockEntity.boilerHeatOf(heat) + ", gets " + boiler);
	}

	/**
	 * Four fresh beads keep a heater Searing, a basin on it heated as on a fed blaze burner and a boiler on it boiling.
	 * After 138 days half its polonium is lead and it is Hot; after another, Warm; after a third, cold.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aHeaterOfFourBeadsFallsAStepEachHalfLife(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.POLONIUM_HEATER.getDefaultState());
		h.setBlock(at.above(), AllBlocks.BASIN.getDefaultState());
		PoloniumHeaterBlockEntity heater = heater(h, at);
		expect(h, at, HeatLevel.COLD, "empty,");
		heater.setWorth(4);
		expect(h, at, HeatLevel.SEARING, "on four fresh beads");
		h.assertTrue(basinHeat(h, at.above()) == BlazeBurnerBlock.HeatLevel.KINDLED, "Searing, it should heat a basin "
			+ "as a fed blaze burner does");
		long half = (long) PoloniumHeaterBlockEntity.HALF_LIFE;
		heater.age(half);
		expect(h, at, HeatLevel.HOT, "after 138 days");
		heater.age(half);
		expect(h, at, HeatLevel.WARM, "after 276 days");
		heater.age(half);
		expect(h, at, HeatLevel.COLD, "after 414 days");
		h.succeed();
	}

	/**
	 * Its days to the next step down count from what it holds: four beads are Searing for 138 days, three for 81.
	 * It fades with the world's clock: half a half-life on, four beads are worth 2.83.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aHeaterFadesByTheWorldsClock(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.POLONIUM_HEATER.getDefaultState());
		PoloniumHeaterBlockEntity heater = heater(h, at);
		heater.setWorth(4);
		h.assertTrue(near(heater.daysToNextStep(), 138, 1e-6), "four beads should be Searing for 138 days, "
			+ heater.daysToNextStep());
		heater.setWorth(3);
		h.assertTrue(near(heater.daysToNextStep(), 80.7, 0.1), "three should be Searing for 81 days, "
			+ heater.daysToNextStep());
		heater.setWorth(4);
		heater.age((long) PoloniumHeaterBlockEntity.HALF_LIFE / 2);
		h.assertTrue(near(heater.worth(), 4 / Math.sqrt(2), 1e-6), "half a half-life on, four beads should be worth "
			+ "2.83, are worth " + heater.worth());
		h.succeed();
	}

	/**
	 * Beads in hand go in one at a time, up to four beads' worth; the fifth stays in hand, the player told how long
	 * until there is room. A half-life on there is room for two more.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aHeaterTakesUpToFourBeads(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.POLONIUM_HEATER.getDefaultState());
		TestPlayer player = GT.player(h, p(4, 2, 6));
		ItemStack beads = new ItemStack(ModPile.POLONIUM_BEAD.get(), 7);
		for (int i = 0; i < 5; i++)
			GT.click(h, player, at, Direction.SOUTH, 0.5, beads);
		PoloniumHeaterBlockEntity heater = heater(h, at);
		h.assertTrue(near(heater.worth(), 4, 1e-9) && beads.getCount() == 3, "four beads should go in and the rest stay "
			+ "in hand: it holds " + heater.worth() + ", " + beads.getCount() + " in hand");
		h.assertTrue(Keys.of(player.actionBar).contains("[esoterra_core.polonium_heater.full]"),
			"the player should be told it is full, told " + Keys.of(player.actionBar));
		h.assertTrue(h.getBlockState(at).getValue(PoloniumHeaterBlock.HEAT) == HeatLevel.SEARING,
			"on four beads it should be Searing");
		heater.age((long) PoloniumHeaterBlockEntity.HALF_LIFE);
		for (int i = 0; i < 3; i++)
			GT.click(h, player, at, Direction.SOUTH, 0.5, beads);
		h.assertTrue(near(heater.worth(), 4, 1e-9) && beads.getCount() == 1, "a half-life on, two more should go in, "
			+ "not three: it holds " + heater.worth() + ", " + beads.getCount() + " in hand");
		h.succeed();
	}

	/**
	 * Broken, a heater comes away with its polonium as fed and when, so it holds as much as it would have had it
	 * stayed; set down again it holds that, Searing at once. A spent one comes away bare, and stacks with new ones.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aBrokenHeaterKeepsItsPolonium(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.POLONIUM_HEATER.getDefaultState());
		heater(h, at).setWorth(3);
		heater(h, at).age(1000);
		double before = heater(h, at).worth();
		List<ItemStack> drops = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ModPileUses.POLONIUM_HEATER.asItem()),
			"broken, it should drop itself, drops " + drops);
		ItemStack item = drops.get(0);
		long now = h.getLevel().getGameTime();
		h.assertTrue(near(PoloniumHeaterBlockEntity.worthOf(item, now), before, 1e-9),
			"the item should hold " + before + " beads' worth, holds " + PoloniumHeaterBlockEntity.worthOf(item, now));
		double rays = 3 * PoloniumHeaterBlockEntity.beadActivity() * PoloniumHeaterBlockEntity.CASING;
		h.assertTrue(near(Radioactivity.of(item), rays, 1e-9), "the item should give off what three beads in its "
			+ "casing do, " + rays + ", gives " + Radioactivity.of(item));
		TestPlayer player = GT.player(h, p(4, 2, 6));
		GT.click(h, player, at.below(), Direction.UP, 0.5, item);
		h.assertTrue(h.getBlockState(at).is(ModPileUses.POLONIUM_HEATER.get())
			&& near(heater(h, at).worth(), before, 1e-9), "set down again it should hold what it did, holds "
				+ (h.getBlockEntity(at) instanceof PoloniumHeaterBlockEntity again ? again.worth() : "nothing"));
		h.assertTrue(h.getBlockState(at).getValue(PoloniumHeaterBlock.HEAT) == HeatLevel.SEARING,
			"set down holding three beads' worth it should be Searing at once, is "
				+ h.getBlockState(at).getValue(PoloniumHeaterBlock.HEAT));
		heater(h, at).setWorth(0);
		List<ItemStack> spent = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(spent.size() == 1 && ItemStack.isSameItemSameTags(spent.get(0),
			ModPileUses.POLONIUM_HEATER.asStack()), "a spent heater should come away bare, stacking with new ones: "
				+ (spent.isEmpty() ? "nothing" : spent.get(0).getTag()));
		h.succeed();
	}

	/**
	 * Its casing lets out a hundredth of what its beads give off: 0.16 on four. And its heat is no fire: a bellows
	 * fans nothing on it, as air only cools it.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aHeaterLetsOutAHundredthAndIsNoFire(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPileUses.POLONIUM_HEATER.getDefaultState());
		PoloniumHeaterBlockEntity heater = heater(h, at);
		heater.setWorth(4);
		double out = Radiation.holds(heater, new HashSet<>());
		h.assertTrue(near(out, 0.16, 1e-9), "four beads in it should let out 0.16, let out " + out);
		h.assertTrue(HeatSources.heatAt(h.getLevel(), h.absolutePos(at)) == HeatLevel.SEARING
			&& HeatSources.fireAt(h.getLevel(), h.absolutePos(at)) == HeatLevel.COLD,
			"it should be Searing, but no fire a bellows could fan");
		h.setBlock(at.above(), ModBlocks.KILN.getDefaultState());
		h.runAfterDelay(10, () -> {
			KilnBlockEntity kiln = KilnTests.kiln(h, at.above());
			h.assertTrue(kiln.getHeat() == HeatLevel.SEARING && !kiln.hasFire(), "a Furnace on it should be Searing, "
				+ "with no fire of its own to fan: " + kiln.getHeat() + ", fire " + kiln.hasFire());
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- the roads to them

	/**
	 * The road to a heat source: a neptunium button sealed in aluminium goes into a pile as a target, comes out
	 * irradiated, dissolves in nitric acid, and parts in a bank of four cells into plutonium-238, neptunium to go round
	 * again, and waste; boiled to an oxide, pressed, sintered, it is set in iridium in graphite. And the couples: lead
	 * telluride sealed hot, a leg doped N by iodine and one P by sodium, under a copper strap; four of them round a
	 * steel sheet in aluminium make the generator, and steel round two windows the heater.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theRoadsToAHeatSourceAndItsCouples(GameTestHelper h) {
		Level level = h.getLevel();
		ItemStack target = ModPileUses.NEPTUNIUM_TARGET.asStack();
		h.assertTrue(PileLoads.kind(level, target) == PileLoads.Kind.TARGET, "a neptunium target should go in as a "
			+ "target, goes in as " + PileLoads.kind(level, target));
		IrradiatingRecipe irradiated = IrradiatingRecipe.of(level, target).orElse(null);
		h.assertTrue(irradiated != null && irradiated.result().is(ModPileUses.IRRADIATED_NEPTUNIUM_TARGET.get()),
			"a neptunium target should come out of a pile irradiated");
		SeparatingRecipe bank = SeparatingRecipe.of(level, Chemical.NEPTUNIUM_TARGET_LIQUOR.stack(1)).orElse(null);
		h.assertTrue(bank != null && bank.cells() == 4 && bank.results() == 3
			&& bank.result(0).getFluid().isSame(Chemical.PLUTONIUM_238_LIQUOR.fluid())
			&& bank.result(1).getFluid().isSame(Chemical.NEPTUNIUM_LIQUOR.fluid())
			&& bank.result(2).getFluid().isSame(Chemical.FISSION_WASTE_LIQUOR.fluid()),
			"target liquor should part into plutonium-238, neptunium and waste in a bank of four cells");
		SinteringRecipe sintered = SinteringRecipe.of(level, ModPileUses.PRESSED_PLUTONIUM_238_PELLET.asStack())
			.orElse(null);
		h.assertTrue(sintered != null && sintered.result().is(ModPileUses.PLUTONIUM_238_PELLET.get()),
			"a pressed pellet should sinter into a pellet");
		ItemStack source = GT.craftInInventory(h, ModPileUses.PLUTONIUM_238_PELLET.get(), ModPlatinum.IRIDIUM_SPONGE.get(),
			ModPile.GRAPHITE_BLOCK.get(), null);
		h.assertTrue(source.is(ModPileUses.PLUTONIUM_238_HEAT_SOURCE.get()), "a pellet, iridium and graphite should "
			+ "make a heat source, make " + source);
		ItemStack couple = GT.craftInInventory(h, ModPileUses.N_TYPE_LEAD_TELLURIDE_LEG.get(),
			ModPileUses.P_TYPE_LEAD_TELLURIDE_LEG.get(), AllItems.COPPER_SHEET.get(), null);
		h.assertTrue(couple.is(ModPileUses.THERMOELECTRIC_COUPLE.get()), "an N leg, a P leg and a copper sheet should "
			+ "make a couple, make " + couple);
		Item a = ModItems.ALUMINIUM_SHEET.get(), t = ModPileUses.THERMOELECTRIC_COUPLE.get(), s = ModItems.STEEL_SHEET.get();
		ItemStack generator = GT.craft(h, a, t, a, t, s, t, a, t, a);
		h.assertTrue(generator.is(ModPileUses.RADIOISOTOPE_GENERATOR.asItem()), "four couples round a steel sheet in "
			+ "aluminium should make a generator, make " + generator);
		ItemStack heater = GT.craft(h, s, s, s, Items.GLASS_PANE, null, Items.GLASS_PANE, s, s, s);
		h.assertTrue(heater.is(ModPileUses.POLONIUM_HEATER.asItem()), "steel round two windows should make a polonium "
			+ "heater, make " + heater);
		h.succeed();
	}

	static boolean near(double a, double b, double within) {
		return Math.abs(a - b) <= within;
	}
}
