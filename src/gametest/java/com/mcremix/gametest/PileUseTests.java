package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.polonium.PoloniumHeaterBlock;
import com.mcremix.polonium.PoloniumHeaterBlockEntity;
import com.mcremix.radiation.Radiation;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPileUses;
import com.simibubi.create.AllBlocks;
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
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The pile's use (0.133.0, cards 125 to 127; the Radioisotope Generator's tests went with it in 0.139.0). The Polonium
 * Heater: over two beads' worth Searing, falling a step each 138 days as its polonium turns to lead, heating whatever
 * is set on it as a fire of its heat (but no fire a bellows can fan), up to four beads, and keeping its polonium when
 * broken.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PileUseTests {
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

	/** The road to the heater: steel round two windows. */
	@GameTest(template = GT.PLATFORM)
	public static void theRoadToAHeater(GameTestHelper h) {
		Item s = ModItems.STEEL_SHEET.get();
		ItemStack heater = GT.craft(h, s, s, s, Items.GLASS_PANE, null, Items.GLASS_PANE, s, s, s);
		h.assertTrue(heater.is(ModPileUses.POLONIUM_HEATER.asItem()), "steel round two windows should make a polonium "
			+ "heater, make " + heater);
		h.succeed();
	}

	static boolean near(double a, double b, double within) {
		return Math.abs(a - b) <= within;
	}
}
