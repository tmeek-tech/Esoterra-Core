package com.mcremix.gametest;

import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceRecipe;
import com.mcremix.electrolysis.BoilingRecipe;
import com.mcremix.electrolysis.ElectrolysisRecipe;
import com.mcremix.fluids.Chemical;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceRecipe;
import com.mcremix.pile.ControlRodBlock;
import com.mcremix.pile.FalloutCloud;
import com.mcremix.pile.FuelChannelBlock;
import com.mcremix.pile.FuelChannelBlock.Push;
import com.mcremix.pile.FuelChannelBlockEntity;
import com.mcremix.pile.FuelSlugItem;
import com.mcremix.pile.GraphiteBlock;
import com.mcremix.pile.IrradiatingRecipe;
import com.mcremix.pile.Pile;
import com.mcremix.pile.PileCore;
import com.mcremix.pile.PileLoads;
import com.mcremix.pile.PileModel;
import com.mcremix.pile.Piles;
import com.mcremix.pile.TargetItem;
import com.mcremix.pressurizer.VacuumSealingRecipe;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.rareearths.SeparatingRecipe;
import com.mcremix.registry.ModEntities;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModPile;
import com.mcremix.thermite.ThermiteRecipe;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The graphite pile (0.132.0), the tenth stage of collecting every element, on the picks of cards 103 to 117: graphite
 * blocks with fuel channels bored through them, slugs pushed through each line until spent, control rods and
 * gadolinium solution in its shafts, Create's boilers on top, cans failing into a fire that water puts out, and what
 * the neutrons make: the spent fuel the bank parts into plutonium, neptunium, technetium and promethium, and targets
 * built up into polonium, americium and curium, and from curium into berkelium, californium, einsteinium and fermium.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PileTests {

	// ---------------------------------------------------------------- the model

	/**
	 * The numbers the pile was worked out with (card 104's pick, changed in 0.139.0 for a pile more fun to run): a cube
	 * five blocks a side with four lines through it, a block in from its faces, runs, k 1.04, where four a side with its
	 * one line inside falls short, and eight a side with a line every other row has power to spare; it doubles every ten
	 * seconds; a source under a pile that falls short holds it at a steady power; hot graphite and hot slugs take k down;
	 * Create's boilers get 0, 1 and 2 from 100, 200 and 400 C, and stay a little under each line on the way down.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theModelGivesTheWorkedOutNumbers(GameTestHelper h) {
		// four lines of five, each with graphite all round
		double five = PileModel.kInfinity(4 * 5 / 125.0) * PileModel.nonLeakage(5, 5, 5);
		h.assertTrue(near(five, 1.042, 0.002), "five a side with four lines should run at k 1.042, not " + five);
		double four = PileModel.kInfinity(4 / 64.0) * PileModel.nonLeakage(4, 4, 4);
		h.assertTrue(near(four, 0.855, 0.002), "four a side with its one line should fall short, k " + four);
		// sixteen lines of eight: nine inside with graphite all round, six on a face with three sides, one on an edge
		double eight = PileModel.kInfinity((9 * 8 + 6 * 8 * 0.75 + 8 * 0.5) / 512) * PileModel.nonLeakage(8, 8, 8);
		h.assertTrue(near(eight, 1.114, 0.002), "eight a side, a line every other row, should have power to spare, k "
			+ "1.114, not " + eight);
		h.assertTrue(near(PileModel.doubling(1.04), 10.4, 0.1) && PileModel.doubling(1) == Double.POSITIVE_INFINITY,
			"at k 1.04 it should double every 10.4 s, not " + PileModel.doubling(1.04));
		h.assertTrue(near(PileModel.step(1, 1.04, 0, PileModel.doubling(1.04)), 2, 1e-6),
			"a doubling time on, a kilowatt should be two");
		h.assertTrue(near(PileModel.step(0, 0.95, 0.01, 1000), 0.2, 1e-6),
			"a 10 W source under k 0.95 should hold it at 0.2 kW, ten times what it gives twenty times over");
		h.assertTrue(PileModel.step(PileModel.MOST_POWER, 1.1, 0, 60) == PileModel.MOST_POWER, "power should top out");
		h.assertTrue(near(PileModel.hot(five, 20, 0), five, 1e-9) && PileModel.hot(five, 450, 0) < 1
			&& near(PileModel.hot(1, 20, 40), 0.96, 1e-9), "cold graphite should take nothing off; at 450 C the "
				+ "five-block pile should fall short on its graphite alone; slugs 40 C over it should take 4 percent off");
		int[][] heats = { { 99, -1, -1 }, { 100, -1, 0 }, { 250, 0, 1 }, { 450, 1, 2 }, { 397, 2, 2 }, { 394, 2, 1 },
			{ 196, 1, 1 }, { 194, 1, 0 }, { 50, 2, -1 } };
		for (int[] c : heats)
			h.assertTrue(PileModel.boilerHeat(c[0], c[1]) == c[2], "at " + c[0] + " C, having been " + c[1]
				+ ", the boilers should get " + c[2] + ", not " + PileModel.boilerHeat(c[0], c[1]));
		h.assertTrue(ModPile.FUEL_SLUG.get().can() == FuelSlugItem.Can.ALUMINIUM && FuelSlugItem.Can.ALUMINIUM.fails == 400
			&& ModPile.ZIRCONIUM_FUEL_SLUG.get().can() == FuelSlugItem.Can.ZIRCONIUM
			&& FuelSlugItem.Can.ZIRCONIUM.fails == 1200, "aluminium cans should fail at 400 C, zirconium at 1200");
		BlockState rod = ModPile.CADMIUM_CONTROL_ROD.getDefaultState();
		ControlRodBlock cadmium = ModPile.CADMIUM_CONTROL_ROD.get();
		h.assertTrue(cadmium.worth(rod) == 1 && cadmium.worth(rod.setValue(ControlRodBlock.WEAR, 8)) == 0.5
			&& ModPile.HAFNIUM_CONTROL_ROD.get().worth(ModPile.HAFNIUM_CONTROL_ROD.getDefaultState()) == 0.85,
			"a cadmium rod should be worth a block fresh and half worn halfway; hafnium 0.85");
		h.assertTrue(ControlRodBlock.Kind.HAFNIUM.wearsEvery > ControlRodBlock.Kind.SILVER_INDIUM_CADMIUM.wearsEvery
			&& ControlRodBlock.Kind.SILVER_INDIUM_CADMIUM.wearsEvery > ControlRodBlock.Kind.BORON_CARBIDE.wearsEvery
			&& ControlRodBlock.Kind.BORON_CARBIDE.wearsEvery > ControlRodBlock.Kind.CADMIUM.wearsEvery,
			"rods should last hafnium, then silver-indium-cadmium, then boron carbide, then cadmium (card 109)");
		h.succeed();
	}

	// ---------------------------------------------------------------- tracing

	/**
	 * A pile is every block of graphite and channel joined face to face: a cube five a side, two lines along z one above
	 * the other and a shaft down through it, has ten channels, 110 graphite and five holes; each channel is moderated
	 * three quarters, the other line on one side; the lowest, then northmost channel leads; the flux is 1 in the middle.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aPileIsTracedWithItsChannelsGraphiteAndHoles(GameTestHelper h) {
		for (int x = 2; x <= 6; x++)
			for (int y = 2; y <= 6; y++)
				for (int z = 2; z <= 6; z++) {
					if (x == 3 && (y == 3 || y == 4))
						h.setBlock(p(x, y, z), channelAlongZ());
					else if (!(x == 5 && z == 5))
						h.setBlock(p(x, y, z), ModPile.GRAPHITE_BLOCK.getDefaultState());
				}
		Pile pile = Pile.trace(h.getLevel(), h.absolutePos(p(3, 4, 4)));
		h.assertTrue(pile.channels.size() == 10 && pile.graphite == 110 && pile.holes.size() == 5,
			"the pile should have 10 channels, 110 graphite and 5 holes, has " + pile.channels.size() + ", "
				+ pile.graphite + " and " + pile.holes.size());
		h.assertTrue(pile.sizeX() == 5 && pile.sizeY() == 5 && pile.sizeZ() == 5 && pile.loaded && !pile.tooBig,
			"its box should be five a side");
		h.assertTrue(pile.leader().equals(h.absolutePos(p(3, 3, 2))), "the lowest, northmost channel should lead, not "
			+ pile.leader());
		for (int i = 0; i < pile.moderation.length; i++)
			h.assertTrue(pile.moderation[i] == 0.75, "a channel with the other line beside it should be moderated 0.75, "
				+ pile.channels.get(i) + " is " + pile.moderation[i]);
		h.assertTrue(near(pile.fluxAt(h.absolutePos(p(4, 4, 4))), 1, 1e-9) && pile.fluxAt(h.absolutePos(p(7, 4, 4))) == 0,
			"the flux should be 1 in the middle and nothing outside");
		h.assertTrue(pile.top.size() == 24, "its top should be the 24 blocks round the shaft, is " + pile.top.size());
		BlockPos lone = p(10, 2, 10);
		h.setBlock(lone, ModPile.GRAPHITE_BLOCK.getDefaultState());
		h.assertTrue(BoilerHeater.findHeat(h.getLevel(), h.absolutePos(lone), h.getBlockState(lone)) == BoilerHeater.NO_HEAT
			&& Float.isNaN(Piles.celsius(h.getLevel(), h.absolutePos(lone))), "graphite in no pile should heat nothing");
		h.succeed();
	}

	// ---------------------------------------------------------------- pushing

	/**
	 * Slugs go in at a line's end and shove the rest along (card 103's pick); a full line of fresh ones takes no more
	 * unless forced, and once something in it is done, the far one goes out into what stands beyond, or onto the ground.
	 * Nothing but slugs, targets and sources fits; a middle channel is no end; a line on fire takes nothing.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void slugsArePushedThroughALineAndTheSpentOneOut(GameTestHelper h) {
		for (int z = 3; z <= 5; z++)
			h.setBlock(p(4, 3, z), channelAlongZ());
		h.setBlock(p(4, 3, 6), Blocks.CHEST);
		BlockPos end = h.absolutePos(p(4, 3, 3));
		for (int i = 0; i < 3; i++)
			h.assertTrue(push(h, end, ModPile.FUEL_SLUG.asStack(), false) == Push.DONE, "an empty line should take slugs");
		h.assertTrue(push(h, end, ModPile.FUEL_SLUG.asStack(), false) == Push.FULL, "a full line of fresh slugs should "
			+ "take no more");
		h.assertTrue(FuelChannelBlock.push(h.getLevel(), h.absolutePos(p(4, 3, 4)), Direction.NORTH,
			ModPile.FUEL_SLUG.asStack(), false, false) == Push.NOT_AN_END, "a channel in the middle is no end");
		h.assertTrue(push(h, end, new ItemStack(Items.STONE), false) == Push.WONT_FIT, "stone should not fit a channel");
		channel(h, p(4, 3, 5)).put(ModPile.SPENT_FUEL_SLUG.asStack());
		h.assertTrue(push(h, end, ModPile.BISMUTH_TARGET.asStack(), false) == Push.DONE, "a spent slug in the line should "
			+ "let a push through");
		h.assertTrue(chest(h, p(4, 3, 6)).getStackInSlot(0).is(ModPile.SPENT_FUEL_SLUG.get()),
			"the spent slug should be shoved out into the chest");
		h.assertTrue(channel(h, p(4, 3, 3)).load().is(ModPile.BISMUTH_TARGET.get())
			&& channel(h, p(4, 3, 5)).load().is(ModPile.FUEL_SLUG.get()), "the line should have moved along one");
		h.assertTrue(push(h, end, ModPile.FUEL_SLUG.asStack(), true) == Push.DONE
			&& chest(h, p(4, 3, 6)).getStackInSlot(1).is(ModPile.FUEL_SLUG.get()),
			"a forced push should shove the far fresh slug out");
		h.setBlock(p(4, 3, 6), Blocks.STONE);
		channel(h, p(4, 3, 5)).put(ModPile.SPENT_FUEL_SLUG.asStack());
		h.assertTrue(push(h, end, ModPile.FUEL_SLUG.asStack(), false) == Push.BLOCKED, "stone beyond the far end "
			+ "should block it");
		h.setBlock(p(4, 3, 6), Blocks.AIR);
		BlockState middle = h.getBlockState(p(4, 3, 4));
		h.setBlock(p(4, 3, 4), middle.setValue(FuelChannelBlock.BURNING, true));
		h.assertTrue(push(h, end, ModPile.FUEL_SLUG.asStack(), false) == Push.BURNING, "a line on fire takes nothing");
		h.setBlock(p(4, 3, 4), middle);
		// an end face takes what a hopper or funnel puts in, pushing it the same way
		IItemHandler face = h.getBlockEntity(p(4, 3, 3)).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH)
			.orElseThrow(IllegalStateException::new);
		ItemStack left = face.insertItem(0, new ItemStack(ModPile.RADIUM_BERYLLIUM_SOURCE.get(), 2), false);
		h.assertTrue(left.getCount() == 1 && channel(h, p(4, 3, 3)).load().is(ModPile.RADIUM_BERYLLIUM_SOURCE.get()),
			"a source put into the end face should go in one at a time");
		h.assertItemEntityPresent(ModPile.SPENT_FUEL_SLUG.get(), p(4, 3, 6), 1.5);
		h.assertTrue(h.getBlockEntity(p(4, 3, 4)).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST)
			.resolve().isEmpty(), "a channel's side should take nothing");
		h.succeed();
	}

	/**
	 * By hand: a slug held to a line's end goes in; sneaking with a slug shoves one through a full line (Forge skips a
	 * block's own use when sneaking with something in hand, so the channel asks for it back); sneaking with an empty hand
	 * pulls out the one at that end.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void slugsArePushedInAndPulledOutByHand(GameTestHelper h) {
		for (int z = 3; z <= 4; z++)
			h.setBlock(p(4, 3, z), channelAlongZ());
		TestPlayer player = GT.player(h, p(4, 2, 1));
		ItemStack held = new ItemStack(ModPile.FUEL_SLUG.get(), 4);
		GT.click(h, player, p(4, 3, 3), Direction.NORTH, 0.5, held);
		GT.click(h, player, p(4, 3, 3), Direction.NORTH, 0.5, held);
		h.assertTrue(held.getCount() == 2 && channel(h, p(4, 3, 4)).load().is(ModPile.FUEL_SLUG.get()),
			"two slugs pushed by hand should fill the line, " + held.getCount() + " left");
		GT.click(h, player, p(4, 3, 3), Direction.NORTH, 0.5, held);
		h.assertTrue(held.getCount() == 2 && !player.actionBar.isEmpty(), "a full line should refuse a third and say so");
		player.setShiftKeyDown(true);
		GT.click(h, player, p(4, 3, 3), Direction.NORTH, 0.5, held);
		h.assertTrue(held.getCount() == 1, "sneaking should shove a third through the full line");
		h.assertItemEntityPresent(ModPile.FUEL_SLUG.get(), p(4, 3, 5), 1.5);
		GT.click(h, player, p(4, 3, 3), Direction.NORTH, 0.5, ItemStack.EMPTY);
		player.setShiftKeyDown(false);
		h.assertTrue(player.getMainHandItem().is(ModPile.FUEL_SLUG.get()) && channel(h, p(4, 3, 3)).load().isEmpty(),
			"sneaking with an empty hand should pull out the slug at that end");
		h.succeed();
	}

	// ---------------------------------------------------------------- going critical

	static final BlockPos LEADER = p(3, 3, 2), SOURCE = p(5, 5, 6), TARGET = p(5, 7, 6), BOILED = p(4, 9, 4);

	/**
	 * A cube of graphite eight a side, a line along z every other row each way and a shaft down its middle: 126 slugs, a
	 * radium-beryllium source and a bismuth target in it, it runs up past a kilowatt, k 1.106 (1.025 before 0.139.0), the
	 * target taking the neutrons. Hot, it boils a boiler on top at 2 a block, its slugs canned in zirconium so as not to
	 * catch fire; seven cadmium rods down the shaft take it to k 0.974, and gadolinium solution there instead to 0.826
	 * (cards 104, 105, 106, 115).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 1600)
	public static void aPileGoesCriticalBoilsAndRodsOrGadoliniumShutItDown(GameTestHelper h) {
		List<BlockPos> channels = new ArrayList<>(), shaft = new ArrayList<>();
		for (int x = 0; x < 8; x++)
			for (int y = 0; y < 8; y++)
				for (int z = 0; z < 8; z++) {
					BlockPos at = p(2 + x, 2 + y, 2 + z);
					if (x == 4 && z == 4 && y >= 1)
						shaft.add(at);
					else if (x % 2 == 1 && y % 2 == 1) {
						h.setBlock(at, channelAlongZ());
						channels.add(at);
					} else
						h.setBlock(at, ModPile.GRAPHITE_BLOCK.getDefaultState());
				}
		for (BlockPos at : channels)
			channel(h, at).put(at.equals(SOURCE) ? ModPile.RADIUM_BERYLLIUM_SOURCE.asStack()
				: at.equals(TARGET) ? ModPile.BISMUTH_TARGET.asStack() : ModPile.ZIRCONIUM_FUEL_SLUG.asStack());
		h.startSequence()
			.thenWaitUntil(() -> {
				PileCore core = core(h);
				h.assertTrue(core != null && core.power >= PileCore.CRITICAL_POWER, "the pile should run up past a "
					+ "kilowatt: " + (core == null ? "no pile yet" : core.power + " kW at k " + core.kCold));
			})
			.thenExecute(() -> {
				PileCore core = core(h);
				Pile pile = core.pile();
				h.assertTrue(pile.channels.size() == 128 && pile.holes.size() == 7 && pile.volume() == 512
					&& core.slugs == 126, "the pile should be 128 channels round a 7-block shaft, 126 slugs");
				h.assertTrue(near(core.kCold, 1.1062, 0.002), "k cold should be 1.106, is " + core.kCold);
				h.assertTrue(near(core.source, PileLoads.RADIUM_BERYLLIUM + 126 * PileModel.SPONTANEOUS, 1e-9),
					"the source should give 10 W");
				h.assertTrue(channel(h, TARGET).exposure() > 0, "the target should be taking the neutrons");
				h.assertTrue(h.getLevel().getServer().getAdvancements().getAdvancement(PileCore.CRITICAL) != null,
					"the advancement The Pile's milestone waits on should load");
				BoilerTests.boilerOn(h, BOILED, true);
				core.graphite = 450;
			})
			.thenWaitUntil(() -> h.assertTrue(BoilerTests.tank(h, BOILED.above()).boiler.activeHeat == 2,
				"graphite at 450 C should heat the boiler on top 2 a block, heats it "
					+ BoilerTests.boilerHeat(BoilerTests.tank(h, BOILED.above()))))
			.thenExecute(() -> {
				h.assertTrue(Piles.celsius(h.getLevel(), h.absolutePos(BOILED)) >= 400, "a thermocouple on the pile should "
					+ "read its graphite, " + Piles.celsius(h.getLevel(), h.absolutePos(BOILED)));
				for (BlockPos at : shaft)
					h.setBlock(at, ModPile.CADMIUM_CONTROL_ROD.getDefaultState());
			})
			.thenWaitUntil(() -> h.assertTrue(core(h).kCold < 1, "rods down the shaft should take k under 1"))
			.thenExecute(() -> {
				h.assertTrue(near(core(h).kCold, 0.9742, 0.002), "seven cadmium rods should take k to 0.974, not "
					+ core(h).kCold);
				BlockState gadolinium = ModFluids.chemical(Chemical.GADOLINIUM_LIQUOR).block().get().defaultBlockState();
				for (BlockPos at : shaft)
					h.setBlock(at, gadolinium);
			})
			.thenWaitUntil(() -> h.assertTrue(core(h).kCold < 0.95, "gadolinium solution should take k down further"))
			.thenExecute(() -> {
				h.assertTrue(near(core(h).kCold, 0.8263, 0.002), "the shaft full of gadolinium solution should take k "
					+ "to 0.826, not " + core(h).kCold);
				// nothing left hot or radiating for the tests round about
				for (BlockPos at : shaft)
					h.setBlock(at, Blocks.AIR);
				for (BlockPos at : channels)
					channel(h, at).put(ItemStack.EMPTY);
			})
			.thenSucceed();
	}

	/**
	 * A running channel's bore glows by the flux in it and its can by its heat (0.139.0): a level up as each step is
	 * reached, held a little below it so it doesn't flicker, and the channel lit by the brighter of the two, or on fire by
	 * its fire.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aChannelGlowsByItsFluxAndItsCanByItsHeat(GameTestHelper h) {
		h.assertTrue(FuelChannelBlock.glow(0.5, 0) == 0 && FuelChannelBlock.glow(1, 0) == 1
			&& FuelChannelBlock.glow(12, 0) == 2 && FuelChannelBlock.glow(40, 0) == 3,
			"the glow should step up at 1, 10 and 40 kW");
		h.assertTrue(FuelChannelBlock.glow(30, 3) == 3 && FuelChannelBlock.glow(27, 3) == 2
			&& FuelChannelBlock.glow(0.6, 1) == 0, "falling, a glow should hold to 70 % of where it starts");
		h.assertTrue(FuelChannelBlock.heat(500, 0) == 0 && FuelChannelBlock.heat(525, 0) == 1
			&& FuelChannelBlock.heat(800, 0) == 2 && FuelChannelBlock.heat(950, 0) == 3,
			"a can should glow from 525 C, cherry from 700 and orange from 900");
		h.assertTrue(FuelChannelBlock.heat(880, 3) == 3 && FuelChannelBlock.heat(870, 3) == 2,
			"cooling, a can should hold its glow to 25 C under where it starts");
		BlockState state = channelAlongZ();
		h.assertTrue(state.getLightEmission() == 0, "a cold channel should give no light");
		h.assertTrue(state.setValue(FuelChannelBlock.GLOW, 3).getLightEmission() == 13
			&& state.setValue(FuelChannelBlock.GLOW, 1).setValue(FuelChannelBlock.HEAT, 2).getLightEmission() == 8
			&& state.setValue(FuelChannelBlock.GLOW, 3).setValue(FuelChannelBlock.BURNING, true).getLightEmission() == 12,
			"a channel should light by the brighter of its glow and its can's heat, or by its fire");
		h.succeed();
	}

	/**
	 * A line's open ends wear nozzles and its closed ones don't, and a block set against an end takes its nozzle off; hot,
	 * a pile's graphite glows on its outside from the middle of each face out, and cools back when the pile does
	 * (0.139.0, for Taran's "the pile is still just a big grey box").
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void openEndsWearNozzlesAndHotGraphiteGlows(GameTestHelper h) {
		for (int x = 3; x <= 5; x++)
			for (int y = 2; y <= 4; y++)
				for (int z = 3; z <= 5; z++)
					h.setBlock(p(x, y, z), x == 4 && y == 3 ? channelAlongZ() : ModPile.GRAPHITE_BLOCK.getDefaultState());
		BlockPos front = p(4, 3, 3), middle = p(4, 3, 4), back = p(4, 3, 5), top = p(4, 4, 4), corner = p(3, 2, 3);
		for (BlockPos at : List.of(front, middle, back))
			channel(h, at).put(ModPile.ZIRCONIUM_FUEL_SLUG.asStack());
		// set rather than placed, the channels put their nozzles right once their pile measures them
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(core(h, front) != null && nozzle(h, front, Direction.NORTH),
				"the line should be traced as a pile, and its north end wear a nozzle"))
			.thenExecute(() -> {
				h.assertTrue(!nozzle(h, front, Direction.SOUTH) && !nozzle(h, middle, Direction.NORTH)
					&& !nozzle(h, middle, Direction.SOUTH) && nozzle(h, back, Direction.SOUTH)
					&& !nozzle(h, back, Direction.NORTH), "the line's two open ends should wear nozzles, and nothing "
						+ "between them");
				h.setBlock(p(4, 3, 2), Blocks.STONE);
				h.assertTrue(!nozzle(h, front, Direction.NORTH), "stone against the open end should take its nozzle off");
				h.setBlock(p(4, 3, 2), Blocks.AIR);
				h.assertTrue(nozzle(h, front, Direction.NORTH), "cleared, the open end should wear its nozzle again");
				core(h, front).graphite = 750;
			})
			.thenWaitUntil(() -> h.assertTrue(heat(h, top) == 2, "at 750 C the middle of the top should glow cherry, "
				+ "glows " + heat(h, top)))
			.thenExecute(() -> {
				h.assertTrue(heat(h, corner) == 1, "a corner should glow a step less, glows " + heat(h, corner));
				h.assertTrue(h.getBlockState(top).getLightEmission() == 6, "glowing cherry, graphite should give light 6");
				core(h, front).graphite = 20;
			})
			.thenWaitUntil(() -> h.assertTrue(heat(h, top) == 0 && heat(h, corner) == 0,
				"cooled, the graphite should stop glowing"))
			.thenExecute(() -> {
				for (BlockPos at : List.of(front, middle, back))
					channel(h, at).put(ItemStack.EMPTY);
			})
			.thenSucceed();
	}

	static boolean nozzle(GameTestHelper h, BlockPos rel, Direction side) {
		return h.getBlockState(rel).getValue(FuelChannelBlock.nozzle(side));
	}

	static int heat(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).getValue(GraphiteBlock.HEAT);
	}

	// ---------------------------------------------------------------- fire

	/**
	 * Graphite at 500 C: the aluminium cans fail ten seconds on (two before 0.139.0) and their slugs burn, the zirconium
	 * one holding; the line smokes out of both ends; water at one end puts the whole line out, the burnt slugs pushing out
	 * like spent ones (card 107's pick). 500 C, as the slab cools while the cans hold on, still past 400 C at ten seconds.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 800)
	public static void hotCansFailAndWaterPutsTheFireOut(GameTestHelper h) {
		for (int x = 3; x <= 5; x++)
			for (int y = 2; y <= 4; y++)
				for (int z = 3; z <= 5; z++)
					h.setBlock(p(x, y, z), x == 4 && y == 3 ? channelAlongZ() : ModPile.GRAPHITE_BLOCK.getDefaultState());
		BlockPos front = p(4, 3, 3), middle = p(4, 3, 4), back = p(4, 3, 5);
		channel(h, front).put(ModPile.FUEL_SLUG.asStack());
		channel(h, middle).put(ModPile.ZIRCONIUM_FUEL_SLUG.asStack());
		channel(h, back).put(ModPile.FUEL_SLUG.asStack());
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(core(h, front) != null, "the line should be traced as a pile"))
			.thenExecute(() -> core(h, front).graphite = 500)
			.thenWaitUntil(() -> h.assertTrue(burning(h, front) && burning(h, back), "the aluminium cans should fail"))
			.thenExecute(() -> {
				h.assertTrue(!burning(h, middle) && channel(h, middle).load().is(ModPile.ZIRCONIUM_FUEL_SLUG.get()),
					"the zirconium can should hold at 500 C");
				h.assertTrue(channel(h, front).load().is(ModPile.BURNT_FUEL_SLUG.get())
					&& channel(h, back).load().is(ModPile.BURNT_FUEL_SLUG.get()), "the failed slugs should be burnt");
				h.assertTrue(channel(h, front).radioactivity() >= PileCore.BURNING_DOSE, "a channel on fire should "
					+ "give off its fission products");
			})
			.thenWaitUntil(() -> h.assertTrue(clouds(h).size() == 2, "the fire should smoke out of both ends, "
				+ clouds(h).size() + " clouds"))
			.thenExecute(() -> {
				h.assertTrue(clouds(h).stream().allMatch(c -> c.getY() >= h.absolutePos(front).getY()),
					"the smoke should rise");
				h.setBlock(p(4, 3, 2), Blocks.WATER);
			})
			.thenWaitUntil(() -> h.assertTrue(!burning(h, front) && !burning(h, back), "water should put the line out"))
			.thenExecute(() -> {
				h.setBlock(p(4, 3, 2), Blocks.AIR);
				h.assertTrue(push(h, h.absolutePos(front), ModPile.BISMUTH_TARGET.asStack(), false) == Push.DONE,
					"a burnt slug is done, so the line should take a push once out");
				h.assertItemEntityPresent(ModPile.BURNT_FUEL_SLUG.get(), p(4, 3, 6), 1.5);
				for (BlockPos at : List.of(front, middle, back))
					channel(h, at).put(ItemStack.EMPTY);
				clouds(h).forEach(Entity::discard);
				h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h)).forEach(Entity::discard);
			})
			.thenSucceed();
	}

	/**
	 * Fallout smoke drifting into a wall turns along it rather than through it: in a dev client a pile's smoke first
	 * drifted into the pile itself and hung there.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void falloutSmokeTurnsAlongAWallInsteadOfThroughIt(GameTestHelper h) {
		for (int y = 2; y <= 7; y++)
			for (int z = 1; z <= 14; z++)
				h.setBlock(p(9, y, z), Blocks.STONE);
		ServerLevel level = h.getLevel();
		FalloutCloud cloud = ModEntities.FALLOUT_CLOUD.get().create(level);
		Vec3 at = h.absoluteVec(new Vec3(8.7, 2, 8.5));
		cloud.setPos(at);
		// the wind blowing it straight at the wall
		CompoundTag tag = cloud.saveWithoutId(new CompoundTag());
		tag.putFloat("WindX", 1);
		tag.putFloat("WindZ", 0);
		cloud.load(tag);
		level.addFreshEntity(cloud);
		cloud.feed(1000);
		double wall = h.absolutePos(p(9, 2, 8)).getX();
		h.runAfterDelay(80, () -> {
			h.assertTrue(cloud.isAlive(), "the cloud should last");
			h.assertTrue(cloud.getX() < wall, "the smoke should stay out of the wall: at x " + cloud.getX()
				+ ", the wall from " + wall);
			h.assertTrue(Math.abs(cloud.getZ() - at.z) > 0.3, "it should turn along the wall: z " + cloud.getZ()
				+ " from " + at.z);
			cloud.discard();
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- loads

	/**
	 * What fits a channel and what it does: slugs, spent and burnt ones, targets and what they become, and the sources;
	 * the targets' recipes take 40, 150 and 200 MJ of the flux, curium only where it runs at 100 kW; a slug or target
	 * keeps how far it got when it leaves.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void slugsTargetsAndSourcesAreWhatTheyShouldBe(GameTestHelper h) {
		var level = h.getLevel();
		Map<ItemLike, PileLoads.Kind> kinds = Map.of(ModPile.FUEL_SLUG.get(), PileLoads.Kind.SLUG,
			ModPile.ZIRCONIUM_FUEL_SLUG.get(), PileLoads.Kind.SLUG, ModPile.SPENT_FUEL_SLUG.get(), PileLoads.Kind.SPENT,
			ModPile.BURNT_FUEL_SLUG.get(), PileLoads.Kind.SPENT, ModPile.BISMUTH_TARGET.get(), PileLoads.Kind.TARGET,
			ModPile.IRRADIATED_CURIUM_TARGET.get(), PileLoads.Kind.TARGET, ModPile.CALIFORNIUM_SOURCE.get(),
			PileLoads.Kind.SOURCE, Items.COAL, PileLoads.Kind.NONE);
		kinds.forEach((item, kind) -> h.assertTrue(PileLoads.kind(level, new ItemStack(item)) == kind,
			item + " should be a " + kind + " in a channel"));
		h.assertTrue(PileLoads.finished(level, ModPile.SPENT_FUEL_SLUG.asStack())
			&& PileLoads.finished(level, ModPile.IRRADIATED_PLUTONIUM_TARGET.asStack())
			&& !PileLoads.finished(level, ModPile.PLUTONIUM_TARGET.asStack())
			&& !PileLoads.finished(level, ModPile.FUEL_SLUG.asStack()), "spent slugs and irradiated targets are done");
		h.assertTrue(PileLoads.source(ModPile.RADIUM_BERYLLIUM_SOURCE.asStack()) == 0.01
			&& PileLoads.source(ModPile.AMERICIUM_BERYLLIUM_SOURCE.asStack()) == 0.02
			&& PileLoads.source(ModPile.CALIFORNIUM_SOURCE.asStack()) == 0.05, "sources should give 10, 20 and 50 W");
		Object[][] targets = { { ModPile.BISMUTH_TARGET.get(), ModPile.IRRADIATED_BISMUTH_TARGET.get(), 40.0, 0.0 },
			{ ModPile.PLUTONIUM_TARGET.get(), ModPile.IRRADIATED_PLUTONIUM_TARGET.get(), 150.0, 0.0 },
			{ ModPile.CURIUM_TARGET.get(), ModPile.IRRADIATED_CURIUM_TARGET.get(), 200.0, 100.0 } };
		for (Object[] t : targets) {
			IrradiatingRecipe recipe = IrradiatingRecipe.of(level, new ItemStack((Item) t[0])).orElse(null);
			h.assertTrue(recipe != null && recipe.result().is((Item) t[1]) && recipe.fluence() == (double) t[2]
				&& recipe.minFlux() == (double) t[3], t[0] + " should take " + t[2] + " MJ into " + t[1]
					+ " where the flux is at least " + t[3]);
		}
		ItemStack half = FuelSlugItem.withBurnup(ModPile.FUEL_SLUG.asStack(), 0.5);
		h.assertTrue(FuelSlugItem.burnup(half) == 0.5 && !ItemStack.isSameItemSameTags(half, ModPile.FUEL_SLUG.asStack())
			&& FuelSlugItem.withBurnup(half, 0).hasTag() == false, "a part-burnt slug should carry its burnup, a fresh one "
				+ "nothing, so they stack");
		h.setBlock(p(4, 3, 4), channelAlongZ());
		FuelChannelBlockEntity channel = channel(h, p(4, 3, 4));
		channel.put(half);
		h.assertTrue(near(channel.burnup(), 0.5, 1e-9) && near(FuelSlugItem.burnup(channel.out()), 0.5, 1e-9),
			"a slug should keep its burnup in a channel and out of it");
		channel.put(TargetItem.withIrradiated(ModPile.CURIUM_TARGET.asStack(), 0.25));
		h.assertTrue(near(TargetItem.irradiated(channel.out()), 0.25, 1e-9) && near(channel.exposure(), 50_000, 1e-6),
			"a curium target a quarter done should come back a quarter done, 50 MJ in");
		channel.put(ItemStack.EMPTY);
		h.succeed();
	}

	/**
	 * What radiates (card 113's pick): a spent slug fills its carrier in a quarter of a minute, a slug half burnt by
	 * half of that, an irradiated target as its recipe says; the waste liquor, calcine and glass, glass least.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void spentFuelAndWhatComesOfItRadiate(GameTestHelper h) {
		h.assertTrue(Radioactivity.of(ModPile.SPENT_FUEL_SLUG.asStack()) == 8.0
			&& Radioactivity.of(ModPile.BURNT_FUEL_SLUG.asStack()) == 6.0, "spent slugs should give 8, burnt 6");
		double half = Radioactivity.of(FuelSlugItem.withBurnup(ModPile.FUEL_SLUG.asStack(), 0.5));
		h.assertTrue(near(half, 0.0008 + 0.5 * FuelSlugItem.SPENT_ACTIVITY, 1e-9), "a half-burnt slug should give 3, "
			+ "gives " + half);
		h.assertTrue(near(Radioactivity.of(TargetItem.withIrradiated(ModPile.BISMUTH_TARGET.asStack(), 1)), 3.0, 1e-6),
			"a bismuth target all but done should give what an irradiated one does");
		h.assertTrue(Radioactivity.of(Chemical.SPENT_FUEL_LIQUOR.stack(1000)) == 30
			&& Radioactivity.of(Chemical.FISSION_WASTE_LIQUOR.stack(1000)) == 40
			&& Radioactivity.of(ModPile.CALCINED_WASTE.asStack()) == 6
			&& Radioactivity.of(ModPile.VITRIFIED_WASTE.asStack()) == 1
			&& Radioactivity.block(ModPile.VITRIFIED_WASTE.getDefaultState()) == 1, "the waste should give 40 a bucket "
				+ "as liquor, 6 calcined and 1 in glass");
		h.assertTrue(Radioactivity.of(ModPile.POLONIUM_BEAD.asStack()) == 4
			&& Radioactivity.of(ModPile.CALIFORNIUM_BUTTON.asStack()) == 6
			&& near(Radioactivity.of(ModPile.TECHNETIUM_BAR.asStack()), 0.002, 1e-6), "polonium should give 4, californium "
				+ "6, technetium hardly anything");
		h.succeed();
	}

	// ---------------------------------------------------------------- making it

	/**
	 * Graphite: petroleum coke kneaded hot with pitch, baked Hot and graphitised in the Arc Furnace, a channel bored
	 * through with an aluminium sheet; slugs canned in aluminium two an ingot, or in zirconium sealed with helium; rods
	 * of each absorber in steel; sources of radium or americium with beryllium, californium alone; targets.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void graphiteSlugsRodsSourcesAndTargetsAreMade(GameTestHelper h) {
		BasinRecipe green = mixing(h, "green_carbon_blank");
		h.assertTrue(takes(green, item("petroleum_coke")) && takes(green, Chemical.PITCH.stack(100))
			&& gives(green, ModPile.GREEN_CARBON_BLANK.get()) && green.getRequiredHeat() == HeatCondition.HEATED,
			"coke should knead hot with pitch into green blanks");
		KilnProcessing baked = KilnProcessing.find(h.getLevel(), ModPile.GREEN_CARBON_BLANK.asStack()).orElseThrow();
		h.assertTrue(baked.result().is(ModPile.BAKED_CARBON_BLANK.get()) && baked.minHeat() == HeatLevel.HOT,
			"a green blank should bake Hot");
		ArcFurnaceRecipe arc = (ArcFurnaceRecipe) ours(h, "arc_furnace/graphite_block");
		h.assertTrue(takes(arc, ModPile.BAKED_CARBON_BLANK.get()) && gives(arc, ModPile.GRAPHITE_BLOCK.get().asItem()),
			"the Arc Furnace should graphitise a baked blank");
		Item aluminium = ModItems.ALUMINIUM_SHEET.get(), steel = item("steel_sheet");
		h.assertTrue(GT.craft(h, ModPile.GRAPHITE_BLOCK.get(), aluminium).is(ModPile.FUEL_CHANNEL.get().asItem()),
			"graphite and an aluminium sheet should make a channel");
		ItemStack slugs = GT.craft(h, item("uranium_ingot"), aluminium);
		h.assertTrue(slugs.is(ModPile.FUEL_SLUG.get()) && slugs.getCount() == 2, "an ingot canned should make two slugs");
		VacuumSealingRecipe sealed = (VacuumSealingRecipe) ours(h, "vacuum_sealing/zirconium_fuel_slug");
		h.assertTrue(takes(sealed, Chemical.HELIUM.stack(10)) && gives(sealed, ModPile.ZIRCONIUM_FUEL_SLUG.get()),
			"zirconium slugs should be sealed in helium");
		Object[][] rods = { { ModPile.BORON_CARBIDE.get(), ModPile.BORON_CARBIDE_CONTROL_ROD.get() },
			{ item("cadmium_ingot"), ModPile.CADMIUM_CONTROL_ROD.get() },
			{ ModPile.SILVER_INDIUM_CADMIUM_INGOT.get(), ModPile.SILVER_INDIUM_CADMIUM_CONTROL_ROD.get() },
			{ item("hafnium_ingot"), ModPile.HAFNIUM_CONTROL_ROD.get() } };
		for (Object[] rod : rods) {
			ItemStack made = GT.craft(h, null, steel, null, null, (ItemLike) rod[0], null, null, steel, null);
			h.assertTrue(made.is(((ItemLike) rod[1]).asItem()) && made.getCount() == 2, rod[0] + " between steel sheets "
				+ "should make two rods, made " + made);
		}
		h.assertTrue(GT.craft(h, item("radium_bead"), item("beryllium_pebbles"), item("beryllium_pebbles"), steel)
			.is(ModPile.RADIUM_BERYLLIUM_SOURCE.get()) && GT.craft(h, ModPile.CALIFORNIUM_BUTTON.get(), steel)
				.is(ModPile.CALIFORNIUM_SOURCE.get()), "radium with beryllium, and californium, should seal into sources");
		ItemStack targets = GT.craft(h, item("bismuth_ingot"), aluminium);
		h.assertTrue(targets.is(ModPile.BISMUTH_TARGET.get()) && targets.getCount() == 2
			&& GT.craft(h, ModPile.CURIUM_BUTTON.get(), aluminium).is(ModPile.CURIUM_TARGET.get()),
			"bismuth and curium should can into targets");
		h.succeed();
	}

	/**
	 * Spent fuel in hot nitric acid, giving off its xenon, and the bank parting the liquor: uranium first, then
	 * plutonium, neptunium, technetium, promethium and the waste; the targets' liquors likewise, a curium target's
	 * giving berkelium, californium, einsteinium and fermium (cards 110 and 111).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theBankPartsSpentFuelAndTheTargets(GameTestHelper h) {
		BasinRecipe dissolved = mixing(h, "spent_fuel_liquor");
		h.assertTrue(takes(dissolved, ModPile.SPENT_FUEL_SLUG.get()) && takes(dissolved, Chemical.NITRIC_ACID.stack(250))
			&& gives(dissolved, Chemical.SPENT_FUEL_LIQUOR, 250) && gives(dissolved, Chemical.XENON, 8)
			&& dissolved.getRequiredHeat() == HeatCondition.HEATED, "a spent slug should dissolve hot, giving off xenon");
		h.assertTrue(gives(mixing(h, "spent_fuel_liquor_from_burnt"), Chemical.SPENT_FUEL_LIQUOR, 125),
			"a burnt slug should give half as much");
		bank(h, Chemical.SPENT_FUEL_LIQUOR, new Object[][] { { Chemical.URANIUM_LIQUOR, 150, 1 },
			{ Chemical.PLUTONIUM_LIQUOR, 8, 3 }, { Chemical.NEPTUNIUM_LIQUOR, 4, 5 }, { Chemical.TECHNETIUM_LIQUOR, 6, 6 },
			{ Chemical.PROMETHIUM_LIQUOR, 4, 9 }, { Chemical.FISSION_WASTE_LIQUOR, 50, 10 } });
		bank(h, Chemical.PLUTONIUM_TARGET_LIQUOR, new Object[][] { { Chemical.PLUTONIUM_LIQUOR, 50, 1 },
			{ Chemical.AMERICIUM_LIQUOR, 30, 3 }, { Chemical.CURIUM_LIQUOR, 20, 5 },
			{ Chemical.FISSION_WASTE_LIQUOR, 25, 6 } });
		bank(h, Chemical.CURIUM_TARGET_LIQUOR, new Object[][] { { Chemical.BERKELIUM_LIQUOR, 15, 1 },
			{ Chemical.CALIFORNIUM_LIQUOR, 15, 3 }, { Chemical.EINSTEINIUM_LIQUOR, 6, 5 },
			{ Chemical.FERMIUM_LIQUOR, 4, 7 }, { Chemical.CURIUM_LIQUOR, 60, 9 }, { Chemical.FISSION_WASTE_LIQUOR, 25, 10 } });
		for (String target : List.of("plutonium", "curium")) {
			BasinRecipe taken = mixing(h, target + "_target_liquor");
			h.assertTrue(takes(taken, item("irradiated_" + target + "_target")) && taken.getRequiredHeat()
				== HeatCondition.HEATED, "an irradiated " + target + " target should dissolve in hot nitric acid");
		}
		h.succeed();
	}

	/**
	 * Each metal's liquor brought down by hydrofluoric acid, a charge of the fluoride with what takes its fluorine lit
	 * into a button (card 112): calcium for neptunium and plutonium, barium for americium and curium, lithium for
	 * promethium, berkelium and californium. Einsteinium and fermium plate onto platinum discs.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theMetalsComeOutAsButtonsAndFilms(GameTestHelper h) {
		Map<String, String> reducers = Map.of("neptunium", "calcium", "plutonium", "calcium", "americium", "barium",
			"curium", "barium", "promethium", "lithium", "berkelium", "lithium", "californium", "lithium");
		reducers.forEach((metal, reducer) -> {
			BasinRecipe fluoride = mixing(h, metal + "_fluoride");
			h.assertTrue(takes(fluoride, Chemical.HYDROFLUORIC_ACID.stack(50)) && gives(fluoride, item(metal + "_fluoride")),
				"hydrofluoric acid should bring " + metal + "'s fluoride down");
			Item nugget = item(reducer + "_nugget");
			ItemStack charge = GT.craft(h, item(metal + "_fluoride"), nugget, nugget, nugget);
			h.assertTrue(charge.is(item(metal + "_charge")), metal + "'s fluoride with three " + reducer + " nuggets "
				+ "should make a charge, made " + charge);
			ThermiteRecipe lit = ThermiteRecipe.of(h.getLevel(), charge).orElse(null);
			h.assertTrue(lit != null && lit.leaves().stream().anyMatch(s -> s.is(item(metal + "_button"))),
				metal + "'s charge should light into a button");
		});
		for (String metal : List.of("einsteinium", "fermium")) {
			ElectrolysisRecipe plated = (ElectrolysisRecipe) ours(h, "electrolysis/" + metal + "_film");
			h.assertTrue(takes(plated, ModPile.PLATINUM_DISC.get()) && takes(plated, Chemical.valueOf(
				metal.toUpperCase() + "_LIQUOR").stack(100)) && gives(plated, item(metal + "_film")),
				metal + " should plate onto a platinum disc");
		}
		h.succeed();
	}

	/**
	 * Technetium's acid with ammonia gives ammonium pertechnetate, hydrogen at Searing the powder, pressed and sintered
	 * into a bar; polonium taken up in hot hydrochloric acid plates onto silver, the bismuth coming back, and argon over
	 * it at Hot carries it off into a bead; the waste liquor boils dry to calcine, fired Searing with boron oxide and
	 * sand into glass (card 114).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void technetiumPoloniumAndTheWasteGlass(GameTestHelper h) {
		BasinRecipe salt = mixing(h, "ammonium_pertechnetate");
		h.assertTrue(takes(salt, Chemical.TECHNETIUM_LIQUOR.stack(100)) && takes(salt, Chemical.AMMONIA.stack(25))
			&& gives(salt, ModPile.AMMONIUM_PERTECHNETATE.get()), "ammonia should bring the salt down");
		SteelFurnaceRecipe powder = (SteelFurnaceRecipe) ours(h, "steel_furnace/technetium_powder");
		h.assertTrue(powder.heat() == HeatLevel.SEARING && powder.feed().test(Chemical.HYDROGEN.stack(100))
			&& powder.catalyst().test(ModPile.AMMONIUM_PERTECHNETATE.asStack())
			&& powder.deposit().is(ModPile.TECHNETIUM_POWDER.get()) && powder.catalystLasts() == 100,
			"hydrogen at Searing should take a salt a batch to powder");
		SinteringRecipe bar = SinteringRecipe.of(h.getLevel(), ModPile.PRESSED_TECHNETIUM_BAR.asStack()).orElseThrow();
		h.assertTrue(gives(bar, ModPile.TECHNETIUM_BAR.get()), "a pressed bar should sinter into a bar");
		BasinRecipe polonium = mixing(h, "polonium_liquor");
		h.assertTrue(takes(polonium, ModPile.IRRADIATED_BISMUTH_TARGET.get())
			&& takes(polonium, Chemical.HYDROCHLORIC_ACID.stack(250)) && polonium.getRequiredHeat() == HeatCondition.HEATED,
			"an irradiated bismuth target should dissolve in hot hydrochloric acid");
		BasinRecipe plated = mixing(h, "polonium_plated_silver");
		h.assertTrue(takes(plated, item("silver_nugget")) && gives(plated, ModPile.POLONIUM_PLATED_SILVER.get())
			&& plated.getRollableResults().stream().anyMatch(r -> r.getStack().is(item("bismuth_nugget"))
				&& r.getStack().getCount() == 4), "a silver nugget should take the polonium, four bismuth nuggets back");
		SteelFurnaceRecipe bead = (SteelFurnaceRecipe) ours(h, "steel_furnace/polonium_bead");
		h.assertTrue(bead.heat() == HeatLevel.HOT && bead.feed().test(Chemical.ARGON.stack(10))
			&& bead.catalyst().test(ModPile.POLONIUM_PLATED_SILVER.asStack())
			&& bead.deposit().is(ModPile.POLONIUM_BEAD.get()) && bead.catalystLasts() == 10
			&& bead.products().stream().anyMatch(f -> f.isFluidEqual(Chemical.ARGON.stack(1)) && f.getAmount() == 10),
			"argon over plated silver at Hot should carry a bead's worth off a nugget a batch, and come out again");
		h.assertTrue(SteelFurnaceRecipe.find(h.getLevel(), Chemical.ARGON.stack(10)).filter(r -> r == bead).isPresent(),
			"the bead's recipe should be the one argon fed into a Steel Furnace finds");
		BoilingRecipe calcine = (BoilingRecipe) ours(h, "boiling/calcined_waste");
		h.assertTrue(takes(calcine, Chemical.FISSION_WASTE_LIQUOR.stack(250)) && gives(calcine, ModPile.CALCINED_WASTE.get())
			&& calcine.getRequiredHeat() == HeatCondition.HEATED, "the waste liquor should boil dry to calcine");
		ItemStack batch = GT.craft(h, ModPile.CALCINED_WASTE.get(), item("boron_oxide"), Items.SAND, Items.SAND);
		h.assertTrue(batch.is(ModPile.WASTE_GLASS_BATCH.get()), "calcine, boron oxide and sand should make a batch");
		KilnProcessing glass = KilnProcessing.find(h.getLevel(), batch).orElseThrow();
		h.assertTrue(glass.result().is(ModPile.VITRIFIED_WASTE.get().asItem()) && glass.minHeat() == HeatLevel.SEARING,
			"the batch should fire Searing into glass");
		h.succeed();
	}

	// ---------------------------------------------------------------- helpers

	static BlockState channelAlongZ() {
		return ModPile.FUEL_CHANNEL.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
	}

	static FuelChannelBlockEntity channel(GameTestHelper h, BlockPos rel) {
		if (h.getBlockEntity(rel) instanceof FuelChannelBlockEntity channel)
			return channel;
		h.fail("no fuel channel", rel);
		return null;
	}

	static boolean burning(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).getValue(FuelChannelBlock.BURNING);
	}

	static Push push(GameTestHelper h, BlockPos end, ItemStack stack, boolean force) {
		return FuelChannelBlock.push(h.getLevel(), end, Direction.NORTH, stack, force, false);
	}

	static IItemHandler chest(GameTestHelper h, BlockPos rel) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH)
			.orElseThrow(IllegalStateException::new);
	}

	static PileCore core(GameTestHelper h) {
		return core(h, LEADER);
	}

	static PileCore core(GameTestHelper h, BlockPos rel) {
		return Piles.at(h.getLevel(), h.absolutePos(rel));
	}

	static AABB area(GameTestHelper h) {
		return new AABB(h.absolutePos(p(0, 0, 0))).minmax(new AABB(h.absolutePos(p(15, 24, 15))));
	}

	static List<FalloutCloud> clouds(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(FalloutCloud.class, area(h), FalloutCloud::isAlive);
	}

	/** The bank's recipe for {@code liquor}: each result, its amount a pass and the cell it leaves by. */
	static void bank(GameTestHelper h, Chemical liquor, Object[][] results) {
		SeparatingRecipe bank = SeparatingRecipe.of(h.getLevel(), liquor.stack(1)).orElse(null);
		h.assertTrue(bank != null && bank.amount() == 250 && bank.results() == results.length, "the bank should part "
			+ liquor + " into " + results.length);
		for (int i = 0; i < results.length; i++) {
			FluidStack result = bank.result(i);
			Chemical chemical = (Chemical) results[i][0];
			h.assertTrue(result.isFluidEqual(chemical.stack(1)) && result.getAmount() == (int) results[i][1]
				&& bank.outlet(i) == (int) results[i][2], liquor + "'s result " + i + " should be " + results[i][1] + " mB "
					+ chemical + " at cell " + results[i][2] + ", is " + result.getAmount() + " mB "
					+ result.getDisplayName().getString() + " at " + bank.outlet(i));
		}
	}

	static Item item(String name) {
		Item item = ForgeRegistries.ITEMS.getValue(McRemix.asResource(name));
		if (item == null || item == Items.AIR)
			throw new IllegalStateException("no item " + name);
		return item;
	}

	static boolean near(double a, double b, double within) {
		return Math.abs(a - b) <= within;
	}
}
