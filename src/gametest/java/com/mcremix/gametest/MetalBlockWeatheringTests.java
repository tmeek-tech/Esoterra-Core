package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.Optional;

import com.mcremix.McRemix;
import com.mcremix.config.RemixConfig;
import com.mcremix.kinetics.Weathering;
import com.mcremix.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * BUILD_NOTES section 98: the weathered steel and titanium blocks (0.63.0, Taran: "add weathered versions of steel and
 * titanium blocks"). Each block weathers only while wet, one stage and no more; honeycomb seals either stage in its
 * waxed twin, an axe scrapes the wax off and then the weather, and acid takes the weather off too.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class MetalBlockWeatheringTests {

	/** fresh, weathered, waxed fresh, waxed weathered */
	static Block[][] families() {
		return new Block[][] {
			{ ModBlocks.STEEL_BLOCK.get(), ModBlocks.EXPOSED_STEEL_BLOCK.get(), ModBlocks.WAXED_STEEL_BLOCK.get(),
				ModBlocks.WAXED_EXPOSED_STEEL_BLOCK.get() },
			{ ModBlocks.TITANIUM_BLOCK.get(), ModBlocks.WEATHERED_TITANIUM_BLOCK.get(), ModBlocks.WAXED_TITANIUM_BLOCK.get(),
				ModBlocks.WAXED_WEATHERED_TITANIUM_BLOCK.get() } };
	}

	/** A block beside water held in by glass, so it is wet and nothing else is. */
	static void besideWater(GameTestHelper h, BlockPos spot, Block block) {
		h.setBlock(spot, block);
		BlockPos water = spot.east();
		h.setBlock(water, Blocks.WATER);
		for (BlockPos glass : new BlockPos[] { water.east(), water.north(), water.south() })
			h.setBlock(glass, Blocks.GLASS);
	}

	/**
	 * Kept wet, a steel block gets spotted with rust and a titanium block stained, and each stops there: it takes no
	 * more random ticks. Dry ones, and waxed ones in the wet, stay as they are.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void steelAndTitaniumBlocksWeatherOneStageOnlyWhileWet(GameTestHelper h) {
		h.assertTrue(RemixConfig.get(RemixConfig.FAST_WEATHERING), "these run with the default fastWeathering on");
		Block[][] families = families();
		RandomSource random = RandomSource.create(17);
		for (int i = 0; i < families.length; i++) {
			Block[] f = families[i];
			BlockPos dry = p(1, 2, 2 + 6 * i), wet = p(5, 2, 2 + 6 * i), waxed = p(9, 2, 2 + 6 * i);
			h.setBlock(dry, f[0]);
			besideWater(h, wet, f[0]);
			besideWater(h, waxed, f[2]);
			h.assertTrue(f[0].defaultBlockState().isRandomlyTicking(), f[0] + " should take random ticks to weather");
			h.assertFalse(f[2].defaultBlockState().isRandomlyTicking(), f[2] + " is waxed and should never weather");
			for (BlockPos pos : new BlockPos[] { dry, wet, waxed })
				KineticTests.randomTicks(h, pos, random, 600);
			GT.assertIs(h, dry, f[0]);
			GT.assertIs(h, wet, f[1]);
			GT.assertIs(h, waxed, f[2]);
			h.assertFalse(h.getBlockState(wet).isRandomlyTicking(), f[1] + " is as weathered as it gets");
			h.assertTrue(Weathering.lastStage(f[0]) == WeatheringCopper.WeatherState.EXPOSED,
				f[0] + " should weather one stage only");
		}
		h.succeed();
	}

	/**
	 * Rust runs down a dry stack of steel blocks under rusty iron, as it does onto iron and steel parts, but titanium
	 * does not rust, so a dry titanium block under the same iron stays bright.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void rustRunsDownOntoSteelBlocksButNotTitanium(GameTestHelper h) {
		BlockPos steel = p(2, 2, 2), titanium = p(6, 2, 2);
		h.setBlock(steel, ModBlocks.STEEL_BLOCK.get());
		h.setBlock(titanium, ModBlocks.TITANIUM_BLOCK.get());
		h.setBlock(steel.above(), KineticTests.part("rusted_iron_gearbox"));
		h.setBlock(titanium.above(), KineticTests.part("rusted_iron_gearbox"));
		RandomSource random = RandomSource.create(29);
		KineticTests.randomTicks(h, steel, random, 600);
		KineticTests.randomTicks(h, titanium, random, 600);
		GT.assertIs(h, steel, ModBlocks.EXPOSED_STEEL_BLOCK.get());
		GT.assertIs(h, titanium, ModBlocks.TITANIUM_BLOCK.get());
		h.succeed();
	}

	/**
	 * Honeycomb (and paraffin wax, which is a honeycomb) seals either stage in its waxed twin; an axe takes the wax
	 * off, then scrapes the weather back to bare metal; acid strips the weather too.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void steelAndTitaniumBlocksWaxAndScrape(GameTestHelper h) {
		for (Block[] f : families()) {
			BlockState fresh = f[0].defaultBlockState(), weathered = f[1].defaultBlockState();
			h.assertTrue(HoneycombItem.getWaxed(fresh).map(BlockState::getBlock).orElse(null) == f[2],
				f[0] + " should wax into " + f[2]);
			h.assertTrue(HoneycombItem.getWaxed(weathered).map(BlockState::getBlock).orElse(null) == f[3],
				f[1] + " should wax into " + f[3]);
			h.assertTrue(HoneycombItem.WAX_OFF_BY_BLOCK.get().get(f[3]) == f[1], "an axe should take the wax off " + f[3]);
			h.assertTrue(HoneycombItem.WAX_OFF_BY_BLOCK.get().get(f[2]) == f[0], "an axe should take the wax off " + f[2]);
			h.assertTrue(WeatheringCopper.getPrevious(weathered).map(BlockState::getBlock).orElse(null) == f[0],
				"an axe should scrape " + f[1] + " back to " + f[0]);
			Optional<BlockState> bare = Weathering.bare(weathered);
			h.assertTrue(bare.isPresent() && bare.get().getBlock() == f[0], "acid should strip " + f[1] + " back to " + f[0]);
			h.assertTrue(Weathering.bare(fresh).isEmpty(), "acid has nothing to strip off " + f[0]);
		}
		h.succeed();
	}
}
