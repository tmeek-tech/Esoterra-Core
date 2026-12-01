package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.kiln.FireByFriction;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Lighting campfires and Furnaces with a stick before flint and steel (0.85.0, Taran's ask of 2026-12-01): campfires go
 * down unlit, holding use with a stick on one, or on a Furnace with fuel in it, lights it after three seconds of
 * rubbing and uses up the stick, and the campfire is two sticks on two logs.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class FireByFrictionTests {

	/**
	 * Holds use with whatever is in {@code player}'s hand on {@code rel}'s north face, from {@code from} ticks to
	 * {@code to}, test time: a click every 4 ticks, as the game repeats a held use key. Each click uses the hand's own
	 * stack, as a real one does.
	 */
	static void hold(GameTestHelper h, TestPlayer player, BlockPos rel, int from, int to) {
		for (int t = from; t <= to; t += 4)
			h.runAtTickTime(t, () -> GT.click(h, player, rel, Direction.NORTH, 0.3, player.getMainHandItem()));
	}

	static boolean lit(GameTestHelper h, BlockPos rel) {
		BlockState state = h.getBlockState(rel);
		return state.hasProperty(CampfireBlock.LIT) && state.getValue(CampfireBlock.LIT);
	}

	/**
	 * A campfire a player sets down is unlit. A stick held to it smokes but doesn't light it for just short of three
	 * seconds; at three it catches and one stick is used up, and the rest of the hold does nothing more.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aCampfireGoesDownUnlitAndAStickRubsItAlight(GameTestHelper h) {
		BlockPos fire = p(4, 2, 4);
		TestPlayer player = GT.player(h, p(4, 2, 2));
		GT.click(h, player, fire.below(), Direction.UP, 0, new ItemStack(Items.CAMPFIRE));
		BlockState placed = h.getBlockState(fire);
		h.assertTrue(placed.is(Blocks.CAMPFIRE) && !placed.getValue(CampfireBlock.LIT),
			"a campfire should go down unlit, it is " + placed);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 3));

		int start = 5, end = start + FireByFriction.RUB_TICKS;
		hold(h, player, fire, start, end + 8);
		h.runAtTickTime(end - 1, () -> {
			h.assertFalse(lit(h, fire), "rubbed for just short of three seconds, it shouldn't have caught yet");
			h.assertTrue(player.getMainHandItem().getCount() == 3, "no stick should be used up while rubbing, held "
				+ player.getMainHandItem());
		});
		h.runAtTickTime(end + 1, () -> {
			h.assertTrue(lit(h, fire), "three seconds of rubbing should light it");
			h.assertTrue(player.getMainHandItem().getCount() == 2, "lighting it should use up one stick, held "
				+ player.getMainHandItem());
		});
		h.runAtTickTime(end + 10, () -> {
			h.assertTrue(player.getMainHandItem().getCount() == 2, "the rest of the hold should use up no more sticks");
			h.succeed();
		});
	}

	/**
	 * Letting go for longer than a moment starts the rubbing over, and so does rubbing another campfire: neither
	 * campfire catches three seconds after it was first rubbed, only three seconds after its rubbing last began.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void rubbingStartsOverAfterAPauseOrOnAnotherFire(GameTestHelper h) {
		BlockPos paused = p(3, 2, 4), other = p(6, 2, 4), first = p(8, 2, 4);
		for (BlockPos fire : new BlockPos[] { paused, other, first })
			h.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		TestPlayer pauser = GT.player(h, p(3, 2, 2)), switcher = GT.player(h, p(6, 2, 2));
		pauser.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
		switcher.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
		int rub = FireByFriction.RUB_TICKS;

		// two seconds, a second's pause, then rubbing again
		hold(h, pauser, paused, 5, 45);
		hold(h, pauser, paused, 65, 65 + rub + 4);
		// a second on one campfire, two on another, then back to the first
		hold(h, switcher, other, 5, 25);
		hold(h, switcher, first, 29, 69);
		hold(h, switcher, other, 73, 73 + rub + 4);

		h.runAtTickTime(65 + rub - 1, () -> h.assertFalse(lit(h, paused),
			"a pause should start the rubbing over: it shouldn't catch within three seconds of starting again"));
		h.runAtTickTime(65 + rub + 1, () -> h.assertTrue(lit(h, paused), "three seconds after starting again it should catch"));
		h.runAtTickTime(73 + rub - 1, () -> h.assertFalse(lit(h, other),
			"rubbing something else should start it over too"));
		h.runAtTickTime(73 + rub + 1, () -> {
			h.assertTrue(lit(h, other), "three seconds after coming back to it, it should catch");
			h.assertFalse(lit(h, first), "two seconds on the other shouldn't have lit it");
			h.succeed();
		});
	}

	/**
	 * A stick rubbed on a Furnace with fuel in it lights the fuel, and doesn't go in as fuel itself; with sticks for its
	 * fuel, the sticks left in hand don't follow them in when the hold that lit it goes on. A stick clicked into an
	 * empty Furnace is fuel, as before.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aStickRubbedOnAFurnaceLightsItsFuel(GameTestHelper h) {
		BlockPos planks = p(3, 2, 4), sticks = p(6, 2, 4), empty = p(9, 2, 4);
		for (BlockPos pos : new BlockPos[] { planks, sticks, empty })
			h.setBlock(pos, ModBlocks.KILN.getDefaultState());
		KilnTests.kiln(h, planks).insertFuel(new ItemStack(Items.OAK_PLANKS, 4));
		KilnTests.kiln(h, sticks).insertFuel(new ItemStack(Items.STICK, 4));
		TestPlayer onPlanks = GT.player(h, p(3, 2, 2)), onSticks = GT.player(h, p(6, 2, 2)), filler = GT.player(h, p(9, 2, 2));
		onPlanks.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 5));
		onSticks.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 5));

		GT.click(h, filler, empty, Direction.NORTH, 0.2, new ItemStack(Items.STICK, 6));
		KilnBlockEntity fuelled = KilnTests.kiln(h, empty);
		h.assertTrue(fuelled.getFuelItem().is(Items.STICK) && fuelled.getFuelItem().getCount() == 6 && !fuelled.isLit(),
			"sticks clicked into an empty Furnace should go in as fuel, unlit, the firebox holds " + fuelled.getFuelItem());

		int start = 5, end = start + FireByFriction.RUB_TICKS;
		hold(h, onPlanks, planks, start, end);
		hold(h, onSticks, sticks, start, end + 12);
		h.runAtTickTime(end - 1, () -> {
			for (BlockPos pos : new BlockPos[] { planks, sticks })
				h.assertFalse(KilnTests.kiln(h, pos).isLit(), "rubbed for just short of three seconds, " + pos
					+ " shouldn't be lit yet");
			h.assertTrue(KilnTests.kiln(h, planks).getFuelItem().is(Items.OAK_PLANKS)
				&& onPlanks.getMainHandItem().getCount() == 5, "a stick rubbed on it shouldn't go in as fuel, held "
				+ onPlanks.getMainHandItem() + ", firebox " + KilnTests.kiln(h, planks).getFuelItem());
			h.assertTrue(KilnTests.kiln(h, sticks).getFuelItem().getCount() == 4,
				"nor beside sticks already there, firebox " + KilnTests.kiln(h, sticks).getFuelItem());
		});
		h.runAtTickTime(end + 1, () -> {
			KilnBlockEntity kiln = KilnTests.kiln(h, planks);
			h.assertTrue(kiln.isLit() && kiln.getFuelItem().is(Items.OAK_PLANKS),
				"three seconds of rubbing should light the planks, firebox " + kiln.getFuelItem());
			h.assertTrue(onPlanks.getMainHandItem().getCount() == 4, "and use up one stick, held " + onPlanks.getMainHandItem());
			h.assertTrue(KilnTests.kiln(h, sticks).isLit(), "a stick should light sticks too");
		});
		h.runAtTickTime(end + 14, () -> {
			KilnBlockEntity kiln = KilnTests.kiln(h, sticks);
			h.assertTrue(onSticks.getMainHandItem().getCount() == 4, "the rest of the hold should put no sticks in, held "
				+ onSticks.getMainHandItem());
			h.assertTrue(kiln.getFuelItem().getCount() <= 3, "the firebox should only have burnt its own, it holds "
				+ kiln.getFuelItem());
			h.succeed();
		});
	}

	/**
	 * A Deployer only pushes now and then, so it never rubs: one holding a stick over an unlit campfire, or over a
	 * Furnace with fuel in it, lights neither. Flint and steel is what a Deployer lights with.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void aDeployerWithAStickLightsNothing(GameTestHelper h) {
		BlockPos fire = p(3, 2, 4), furnace = p(8, 2, 4);
		h.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		h.setBlock(furnace, ModBlocks.KILN.getDefaultState());
		KilnTests.kiln(h, furnace).insertFuel(new ItemStack(Items.OAK_PLANKS, 4));
		KilnTests.deployer(h, fire.above(2), new ItemStack(Items.STICK, 8));
		KilnTests.deployer(h, furnace.above(2), new ItemStack(Items.STICK, 8));
		h.runAtTickTime(240, () -> {
			h.assertFalse(lit(h, fire), "a Deployer's stick shouldn't light a campfire");
			h.assertFalse(KilnTests.kiln(h, furnace).isLit(), "nor a Furnace");
			h.succeed();
		});
	}

	/**
	 * A campfire is two sticks on two logs of any wood, so it crafts in the inventory's grid with no coal, and only
	 * that way: vanilla's coal recipe makes nothing now. The soul campfire keeps vanilla's.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theCampfireIsTwoSticksOnTwoLogs(GameTestHelper h) {
		Item s = Items.STICK, oak = Items.OAK_LOG, spruce = Items.STRIPPED_SPRUCE_LOG;
		h.assertTrue(GT.craftInInventory(h, s, s, oak, oak).is(Items.CAMPFIRE),
			"two sticks on two logs should make a campfire in the inventory grid");
		h.assertTrue(GT.craftInInventory(h, s, s, oak, spruce).is(Items.CAMPFIRE), "of any wood");
		List<ItemStack> made = GT.craftAll(h, 3, null, null, null, null, s, s, null, oak, oak);
		h.assertTrue(made.size() == 1 && made.get(0).is(Items.CAMPFIRE), "and only a campfire, anywhere in a table: " + made);
		h.assertTrue(GT.craftInInventory(h, oak, oak, s, s).isEmpty(), "logs on sticks should make nothing");
		ItemStack old = GT.craft(h, null, s, null, s, Items.COAL, s, oak, oak, oak);
		h.assertTrue(old.isEmpty(), "vanilla's coal recipe should be gone, it makes " + old);
		h.assertTrue(GT.craft(h, null, s, null, s, Items.SOUL_SAND, s, oak, oak, oak).is(Items.SOUL_CAMPFIRE),
			"the soul campfire should keep vanilla's recipe");
		h.succeed();
	}
}
