package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.Optional;

import com.mcremix.McRemix;
import com.mcremix.config.RemixConfig;
import com.mcremix.fluids.AcidBlock;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kinetics.TitaniumBlock;
import com.mcremix.kinetics.Weathering;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the steel and titanium blocks: BUILD_NOTES sections 99 and 102.
 * <ul>
 * <li>Steel blocks (0.65.0): wet, a block of steel rusts one stage and no more. Honeycomb seals either stage in its
 * waxed twin. An axe takes the wax off, then scrapes the rust off. Acid takes the rust off too.</li>
 * <li>Titanium blocks (0.68.0, Taran: "Titanium should weather with heat instead and have three stages, each a different
 * color"): a block of titanium never weathers in the wet. Beside heat it takes titanium's temper colours, gold, purple
 * and blue, and only acid strips them.</li>
 * </ul>
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class MetalBlockWeatheringTests {

	/** fresh, exposed, waxed fresh, waxed exposed */
	static Block[] steel() {
		return new Block[] { ModBlocks.STEEL_BLOCK.get(), ModBlocks.EXPOSED_STEEL_BLOCK.get(), ModBlocks.WAXED_STEEL_BLOCK.get(),
			ModBlocks.WAXED_EXPOSED_STEEL_BLOCK.get() };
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
	 * Kept wet, a steel block gets spotted with rust and stops there: it takes no more random ticks. A dry one, and a
	 * waxed one in the wet, stay as they are.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void steelBlocksRustOneStageOnlyWhileWet(GameTestHelper h) {
		h.assertTrue(RemixConfig.get(RemixConfig.FAST_WEATHERING), "these run with the default fastWeathering on");
		Block[] f = steel();
		RandomSource random = RandomSource.create(17);
		BlockPos dry = p(1, 2, 2), wet = p(5, 2, 2), waxed = p(9, 2, 2);
		h.setBlock(dry, f[0]);
		besideWater(h, wet, f[0]);
		besideWater(h, waxed, f[2]);
		h.assertTrue(f[0].defaultBlockState().isRandomlyTicking(), f[0] + " should take random ticks to rust");
		h.assertFalse(f[2].defaultBlockState().isRandomlyTicking(), f[2] + " is waxed and should never rust");
		for (BlockPos pos : new BlockPos[] { dry, wet, waxed })
			KineticTests.randomTicks(h, pos, random, 600);
		GT.assertIs(h, dry, f[0]);
		GT.assertIs(h, wet, f[1]);
		GT.assertIs(h, waxed, f[2]);
		h.assertFalse(h.getBlockState(wet).isRandomlyTicking(), f[1] + " is as rusty as steel gets");
		h.assertTrue(Weathering.lastStage(f[0]) == WeatherState.EXPOSED, f[0] + " should rust one stage only");
		h.succeed();
	}

	/**
	 * Rust runs down a dry stack of steel blocks under rusty iron, as it does onto iron and steel parts. Titanium does
	 * not rust, so a dry titanium block under the same iron stays bright.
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
	 * Honeycomb, and paraffin wax, which is a honeycomb, seals either stage of steel in its waxed twin. An axe takes the
	 * wax off, then scrapes the rust back to bare steel. Acid strips the rust too.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void steelBlocksWaxAndScrape(GameTestHelper h) {
		Block[] f = steel();
		BlockState fresh = f[0].defaultBlockState(), rusted = f[1].defaultBlockState();
		h.assertTrue(HoneycombItem.getWaxed(fresh).map(BlockState::getBlock).orElse(null) == f[2],
			f[0] + " should wax into " + f[2]);
		h.assertTrue(HoneycombItem.getWaxed(rusted).map(BlockState::getBlock).orElse(null) == f[3],
			f[1] + " should wax into " + f[3]);
		h.assertTrue(HoneycombItem.WAX_OFF_BY_BLOCK.get().get(f[3]) == f[1], "an axe should take the wax off " + f[3]);
		h.assertTrue(HoneycombItem.WAX_OFF_BY_BLOCK.get().get(f[2]) == f[0], "an axe should take the wax off " + f[2]);
		h.assertTrue(WeatheringCopper.getPrevious(rusted).map(BlockState::getBlock).orElse(null) == f[0],
			"an axe should scrape " + f[1] + " back to " + f[0]);
		Optional<BlockState> bare = Weathering.bare(rusted);
		h.assertTrue(bare.isPresent() && bare.get().getBlock() == f[0], "acid should strip " + f[1] + " back to " + f[0]);
		h.assertTrue(Weathering.bare(fresh).isEmpty(), "acid has nothing to strip off " + f[0]);
		h.succeed();
	}

	/**
	 * A titanium block never weathers in the wet. Beside heat it takes titanium's temper colours as plating does in a
	 * Furnace:
	 * <ul>
	 * <li>gold over lava (Hot);</li>
	 * <li>purple over a kindled blaze burner (Searing);</li>
	 * <li>blue over a seething one, or beside spilled molten iron (Blazing).</li>
	 * </ul>
	 * It moves a stage a tick, gold, then purple, then blue, and goes no deeper than its heat allows. A lit campfire's
	 * Warm heat does nothing, and a tint never goes back on cold ground.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void titaniumBlocksTintWithHeatNotRain(GameTestHelper h) {
		BlockPos wet = p(1, 2, 2), warm = p(5, 3, 2), hot = p(8, 3, 2), searing = p(11, 3, 2), blazing = p(14, 3, 2);
		BlockPos molten = p(1, 2, 8), cold = p(5, 2, 8);
		besideWater(h, wet, ModBlocks.TITANIUM_BLOCK.get());
		h.setBlock(warm.below(), Blocks.CAMPFIRE);
		KilnTests.walledLava(h, hot.below());
		KilnTests.fedBurner(h, searing.below(), new ItemStack(Items.COAL));
		KilnTests.fedBurner(h, blazing.below(), new ItemStack(AllItems.BLAZE_CAKE.get()));
		h.setBlock(molten.east(), ModFluids.molten(MoltenMetal.IRON).block().getDefaultState());
		BlockPos[] at = { wet, warm, hot, searing, blazing, molten };
		HeatLevel[] heats = { HeatLevel.COLD, HeatLevel.WARM, HeatLevel.HOT, HeatLevel.SEARING, HeatLevel.BLAZING,
			HeatLevel.BLAZING };
		WeatherState[] tints = { WeatherState.UNAFFECTED, WeatherState.UNAFFECTED, WeatherState.EXPOSED,
			WeatherState.WEATHERED, WeatherState.OXIDIZED, WeatherState.OXIDIZED };
		for (int i = 0; i < at.length; i++) {
			if (i > 0)
				h.setBlock(at[i], ModBlocks.TITANIUM_BLOCK.get());
			HeatLevel heat = TitaniumBlock.heatAround(h.getLevel(), h.absolutePos(at[i]));
			h.assertTrue(heat == heats[i], "the titanium block at " + at[i] + " should feel " + heats[i] + ", not " + heat);
		}
		RandomSource random = RandomSource.create(41);
		// one random tick a stage, through each colour in turn
		for (WeatherState stage : new WeatherState[] { WeatherState.EXPOSED, WeatherState.WEATHERED, WeatherState.OXIDIZED }) {
			KineticTests.randomTicks(h, blazing, random, 1);
			GT.assertIs(h, blazing, ModBlocks.titaniumBlock(stage).get());
		}
		for (BlockPos pos : at)
			KineticTests.randomTicks(h, pos, random, 600);
		for (int i = 0; i < at.length; i++)
			GT.assertIs(h, at[i], ModBlocks.titaniumBlock(tints[i]).get());
		h.assertFalse(h.getBlockState(blazing).isRandomlyTicking(), "blue is as deep as titanium's colours go");
		// once cold, a tint stays
		h.setBlock(cold, ModBlocks.GOLD_TINTED_TITANIUM_BLOCK.get());
		KineticTests.randomTicks(h, cold, random, 600);
		GT.assertIs(h, cold, ModBlocks.GOLD_TINTED_TITANIUM_BLOCK.get());
		h.succeed();
	}

	/**
	 * Titanium's temper colour is like a titanium part's:
	 * <ul>
	 * <li>no wax holds it;</li>
	 * <li>no axe scrapes it;</li>
	 * <li>acid beside a tinted block strips it back to plain titanium.</li>
	 * </ul>
	 * A Furnace fires a block as it fires plating: plain to gold at Hot, purple at Searing and blue at Blazing, a tinted
	 * one only deeper, and a blue one not at all.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void titaniumBlockTintsTakeNoWaxAndAcidStripsThem(GameTestHelper h) {
		for (WeatherState tint : WeatherState.values()) {
			BlockState state = ModBlocks.titaniumBlock(tint).getDefaultState();
			h.assertTrue(HoneycombItem.getWaxed(state).isEmpty(), state + " should take no wax");
			h.assertTrue(WeatheringCopper.getPrevious(state).isEmpty(), "an axe should not scrape " + state);
			Optional<BlockState> bare = Weathering.bare(state);
			if (tint == WeatherState.UNAFFECTED)
				h.assertTrue(bare.isEmpty(), "acid has nothing to strip off plain titanium");
			else
				h.assertTrue(bare.isPresent() && bare.get().is(ModBlocks.TITANIUM_BLOCK.get()),
					"acid should strip " + state + " back to plain titanium");
		}
		BlockPos acid = p(3, 2, 3), block = acid.east();
		h.setBlock(block, ModBlocks.PURPLE_TINTED_TITANIUM_BLOCK.get());
		h.assertTrue(AcidBlock.strip(h.getLevel(), h.absolutePos(acid)), "acid should have stripped the purple block");
		GT.assertIs(h, block, ModBlocks.TITANIUM_BLOCK.get());

		HeatLevel[] heats = { HeatLevel.HOT, HeatLevel.SEARING, HeatLevel.BLAZING };
		for (WeatherState from : new WeatherState[] { WeatherState.UNAFFECTED, WeatherState.EXPOSED, WeatherState.WEATHERED }) {
			Optional<KilnProcessing> firing = KilnProcessing.find(h.getLevel(), ModBlocks.titaniumBlock(from).asStack());
			h.assertTrue(firing.isPresent(), "a Furnace should fire a " + from + " titanium block");
			for (int i = from.ordinal(); i < heats.length; i++) {
				ItemStack made = firing.get().at(heats[i]).result();
				Block expected = ModBlocks.titaniumBlock(WeatherState.values()[i + 1]).get();
				h.assertTrue(made.is(expected.asItem()), "a " + heats[i] + " Furnace should fire a " + from
					+ " titanium block into " + expected + ", not " + made);
			}
		}
		h.assertTrue(KilnProcessing.find(h.getLevel(), ModBlocks.BLUE_TINTED_TITANIUM_BLOCK.asStack()).isEmpty(),
			"blue titanium can go no deeper, so no Furnace should fire it");
		h.succeed();
	}
}
