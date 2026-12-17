package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import com.mcremix.McRemix;
import com.mcremix.kiln.CampfireBurnout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Campfires burning out (0.155.0, Taran's ask of 2026-12-17): half a day from being lit, a log adding a quarter day up
 * to a full day, a night slept through putting out every campfire lit before it, and a Bellows burning one twice as
 * fast.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class CampfireBurnoutTests {

	static boolean lit(GameTestHelper h, BlockPos rel) {
		BlockState state = h.getBlockState(rel);
		return state.hasProperty(CampfireBlock.LIT) && state.getValue(CampfireBlock.LIT);
	}

	static CampfireBurnout.Burning burning(GameTestHelper h, BlockPos rel) {
		return (CampfireBurnout.Burning) h.getBlockEntity(rel);
	}

	static long now(GameTestHelper h) {
		return h.getLevel().getGameTime();
	}

	static void litCampfire(GameTestHelper h, BlockPos rel, boolean soul) {
		h.setBlock(rel, (soul ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE).defaultBlockState().setValue(CampfireBlock.LIT,
			true));
	}

	/**
	 * A campfire lit now burns half a day; one about to burn out goes out by itself, soul or not, and the food on it
	 * stays there.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aCampfireBurnsHalfADayThenGoesOutKeepingItsFood(GameTestHelper h) {
		BlockPos fire = p(3, 2, 3), soul = p(5, 2, 3);
		litCampfire(h, fire, false);
		litCampfire(h, soul, true);
		h.runAtTickTime(3, () -> {
			for (BlockPos rel : new BlockPos[] { fire, soul }) {
				CampfireBurnout.Burning b = burning(h, rel);
				h.assertTrue(b.esoterra_core$litAt() != CampfireBurnout.UNSET,
					"a lit campfire's clock should start on its first tick");
				h.assertTrue(b.esoterra_core$burnsOutAt() - b.esoterra_core$litAt() == CampfireBurnout.BURN_TICKS,
					"a campfire should burn half a day, got " + (b.esoterra_core$burnsOutAt() - b.esoterra_core$litAt()));
				// as if lit nearly half a day ago
				b.esoterra_core$setBurning(now(h) - CampfireBurnout.BURN_TICKS + 20, now(h) + 20);
			}
			((CampfireBlockEntity) h.getBlockEntity(fire)).placeFood(null, new ItemStack(Items.BEEF), 600);
		});
		h.runAtTickTime(15, () -> h.assertTrue(lit(h, fire) && lit(h, soul), "should still burn before its time"));
		h.runAtTickTime(30, () -> {
			h.assertFalse(lit(h, fire), "a campfire should burn out after half a day");
			h.assertFalse(lit(h, soul), "a soul campfire should burn out the same");
			h.assertTrue(((CampfireBlockEntity) h.getBlockEntity(fire)).getItems().get(0).is(Items.BEEF),
				"the food should stay on a campfire that burns out");
			h.assertTrue(burning(h, fire).esoterra_core$litAt() == CampfireBurnout.UNSET,
				"an unlit campfire should forget its clock");
			h.setBlock(fire, h.getBlockState(fire).setValue(CampfireBlock.LIT, true));
		});
		h.runAtTickTime(35, () -> {
			h.assertTrue(lit(h, fire), "a relit campfire should burn again");
			CampfireBurnout.Burning b = burning(h, fire);
			h.assertTrue(b.esoterra_core$burnsOutAt() - now(h) > CampfireBurnout.BURN_TICKS - 10,
				"a relit campfire should have a fresh half day");
			h.succeed();
		});
	}

	/**
	 * A log used on a lit campfire adds a quarter day and is used up, up to a full day still to burn; past that it is
	 * kept. On an unlit campfire a log does nothing to it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aLogKeepsACampfireBurningUpToAFullDay(GameTestHelper h) {
		BlockPos fire = p(4, 2, 4), cold = p(2, 2, 4);
		litCampfire(h, fire, false);
		h.setBlock(cold, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		TestPlayer player = GT.player(h, p(4, 2, 2));
		h.runAtTickTime(3, () -> {
			long before = burning(h, fire).esoterra_core$burnsOutAt();
			ItemStack logs = new ItemStack(Items.OAK_LOG, 4);
			GT.click(h, player, fire, Direction.NORTH, 0.3, logs);
			h.assertTrue(burning(h, fire).esoterra_core$burnsOutAt() - before == CampfireBurnout.LOG_TICKS,
				"a log should add a quarter day");
			h.assertTrue(logs.getCount() == 3, "the log should be used up, " + logs.getCount() + " left");
			GT.click(h, player, fire, Direction.NORTH, 0.3, logs);
			GT.click(h, player, fire, Direction.NORTH, 0.3, logs);
			long left = burning(h, fire).esoterra_core$burnsOutAt() - now(h);
			h.assertTrue(left <= CampfireBurnout.MOST_BANKED, "no more than a full day banked, got " + left);
			h.assertTrue(logs.getCount() == 2, "a log past a full day should be kept, " + logs.getCount() + " left");
			ItemStack log = new ItemStack(Items.OAK_LOG);
			GT.click(h, player, cold, Direction.NORTH, 0.3, log);
			h.assertFalse(lit(h, cold), "a log shouldn't light a cold campfire");
			h.succeed();
		});
	}

	/** A night slept through puts out a campfire lit before it; one lit after burns on. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void sleepingPutsOutEveryCampfireLitBeforeIt(GameTestHelper h) {
		BlockPos before = p(3, 2, 3), after = p(5, 2, 3);
		litCampfire(h, before, false);
		// Other tests' campfires burn alongside, so the night is slept long before any of them was lit (game time starts
		// at 0), and this one as if lit before that.
		h.runAtTickTime(5, () -> {
			CampfireBurnout.Sleeps.of(h.getLevel()).slept(-1_000_000);
			CampfireBurnout.Burning b = burning(h, before);
			b.esoterra_core$setBurning(-2_000_000, now(h) + CampfireBurnout.BURN_TICKS);
		});
		h.runAtTickTime(8, () -> {
			h.assertFalse(lit(h, before), "a campfire lit before the night slept should be out");
			litCampfire(h, after, true);
		});
		h.runAtTickTime(20, () -> {
			h.assertTrue(lit(h, after), "a campfire lit after the night slept should still burn");
			h.succeed();
		});
	}
}
