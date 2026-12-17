package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;
import java.util.Optional;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.assembly.Blueprint;
import com.mcremix.config.RemixConfig;
import com.mcremix.kinetics.PlateSteel;
import com.mcremix.kinetics.Weathering;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModPlateSteel;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plate steel (0.154.0, Taran: "Can you rename block of industrial iron to plate steel, change its recipe so four
 * blocks of steel crafts 8 plate steel, and make slab and stair variations of it? Make plate steel weather into block
 * of weathered iron but rename it to weathered plate steel."): BUILD_NOTES section 193.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PlateSteelTests {

	/** Each look's full block, stairs and slab: bright, weathered, waxed bright, waxed weathered. */
	static Block[][] family() {
		return new Block[][] {
			{ AllBlocks.INDUSTRIAL_IRON_BLOCK.get(), ModPlateSteel.PLATE_STEEL_STAIRS.get(), ModPlateSteel.PLATE_STEEL_SLAB.get() },
			{ AllBlocks.WEATHERED_IRON_BLOCK.get(), ModPlateSteel.WEATHERED_PLATE_STEEL_STAIRS.get(),
				ModPlateSteel.WEATHERED_PLATE_STEEL_SLAB.get() },
			{ ModPlateSteel.WAXED_PLATE_STEEL.get(), ModPlateSteel.WAXED_PLATE_STEEL_STAIRS.get(),
				ModPlateSteel.WAXED_PLATE_STEEL_SLAB.get() },
			{ ModPlateSteel.WAXED_WEATHERED_PLATE_STEEL.get(), ModPlateSteel.WAXED_WEATHERED_PLATE_STEEL_STAIRS.get(),
				ModPlateSteel.WAXED_WEATHERED_PLATE_STEEL_SLAB.get() } };
	}

	/**
	 * Create's industrial iron and weathered iron, and their windows, go by plate steel's names. Four Blocks of Steel
	 * craft eight plate steel, and a stonecutter cuts a Block of Steel into two; iron no longer cuts into either look.
	 * Every look crafts into four stairs or six slabs and cuts into one stairs or two slabs.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void plateSteelIsMadeFromSteel(GameTestHelper h) {
		String[][] names = { { "plate_steel", AllBlocks.INDUSTRIAL_IRON_BLOCK.get().getDescriptionId() },
			{ "weathered_plate_steel", AllBlocks.WEATHERED_IRON_BLOCK.get().asItem().getDescriptionId() },
			{ "plate_steel_window", AllPaletteBlocks.INDUSTRIAL_IRON_WINDOW.get().getDescriptionId() },
			{ "weathered_plate_steel_window_pane", AllPaletteBlocks.WEATHERED_IRON_WINDOW_PANE.get().getDescriptionId() } };
		for (String[] name : names)
			h.assertTrue(name[1].equals("block.esoterra_core." + name[0]), "it should be named by "
				+ "block.esoterra_core." + name[0] + ", not " + name[1]);

		Item steel = ModBlocks.STEEL_BLOCK.get().asItem();
		List<ItemStack> made = GT.craftAll(h, 2, steel, steel, steel, steel);
		h.assertTrue(made.size() == 1 && made.get(0).is(AllBlocks.INDUSTRIAL_IRON_BLOCK.get().asItem())
			&& made.get(0).getCount() == 8, "four Blocks of Steel should craft eight plate steel, make " + made);
		List<ItemStack> fromSteel = cuts(h, new ItemStack(steel));
		h.assertTrue(fromSteel.stream().anyMatch(s -> s.is(AllBlocks.INDUSTRIAL_IRON_BLOCK.get().asItem())
			&& s.getCount() == 2), "a stonecutter should cut a Block of Steel into two plate steel, cuts " + fromSteel);
		for (ItemStack cut : cuts(h, new ItemStack(Items.IRON_INGOT)))
			h.assertFalse(PlateSteel.isCreates(Block.byItem(cut.getItem())), "iron should no longer cut into " + cut);
		for (String gone : new String[] { "industrial_iron_block_from_ingots_iron_stonecutting",
			"weathered_iron_block_from_ingots_iron_stonecutting" })
			h.assertFalse(h.getLevel().getRecipeManager().byKey(new ResourceLocation("create", gone)).isPresent(),
				"Create's " + gone + " should be gone");

		for (Block[] look : family()) {
			Item b = look[0].asItem();
			ItemStack stairs = GT.craft(h, b, null, null, b, b, null, b, b, b), slab = GT.craft(h, b, b, b);
			h.assertTrue(stairs.is(look[1].asItem()) && stairs.getCount() == 4 && slab.is(look[2].asItem())
				&& slab.getCount() == 6, b + " should craft four stairs and six slabs, makes " + stairs + ", " + slab);
			List<ItemStack> cut = cuts(h, new ItemStack(b));
			h.assertTrue(cut.size() == 2 && cut.stream().anyMatch(s -> s.is(look[1].asItem()) && s.getCount() == 1)
				&& cut.stream().anyMatch(s -> s.is(look[2].asItem()) && s.getCount() == 2),
				b + " should cut into one stairs or two slabs, cuts " + cut);
			for (Block block : look)
				h.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), block + " wants a pickaxe");
			h.assertTrue(look[1].defaultBlockState().is(BlockTags.STAIRS) && look[2].defaultBlockState().is(BlockTags.SLABS),
				look[1] + " and " + look[2] + " should be stairs and slabs");
		}
		h.succeed();
	}

	private static List<ItemStack> cuts(GameTestHelper h, ItemStack stack) {
		return h.getLevel().getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, new SimpleContainer(stack),
			h.getLevel()).stream().map(recipe -> recipe.getResultItem(h.getLevel().registryAccess()).copy()).toList();
	}

	/**
	 * Kept wet, plate steel, its stairs and its slabs rust into weathered plate steel and stop: they take no more random
	 * ticks. Stairs keep their facing and slabs their half. A dry one, and a waxed one in the wet, stay as they are; and
	 * rust runs down onto dry plate steel under rusty iron, as onto a Block of Steel.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void plateSteelRustsOnlyWhileWet(GameTestHelper h) {
		h.assertTrue(RemixConfig.get(RemixConfig.FAST_WEATHERING), "these run with the default fastWeathering on");
		Block[][] f = family();
		RandomSource random = RandomSource.create(23);
		for (int shape = 0; shape < 3; shape++) {
			BlockState bright = f[0][shape].defaultBlockState();
			if (shape == 1)
				bright = bright.setValue(StairBlock.FACING, Direction.WEST);
			else if (shape == 2)
				bright = bright.setValue(SlabBlock.TYPE, SlabType.TOP);
			BlockPos dry = p(1, 2, 2 + shape * 4), wet = p(5, 2, 2 + shape * 4), waxed = p(9, 2, 2 + shape * 4),
				under = p(13, 2, 2 + shape * 4);
			h.setBlock(dry, bright);
			MetalBlockWeatheringTests.besideWater(h, wet, f[0][shape]);
			h.setBlock(wet, bright);
			MetalBlockWeatheringTests.besideWater(h, waxed, f[2][shape]);
			h.setBlock(under, bright);
			h.setBlock(under.above(), KineticTests.part("rusted_iron_gearbox"));
			h.assertTrue(bright.isRandomlyTicking(), f[0][shape] + " should take random ticks to rust");
			h.assertFalse(f[2][shape].defaultBlockState().isRandomlyTicking(), f[2][shape] + " is waxed, it never rusts");
			for (BlockPos pos : new BlockPos[] { dry, wet, waxed, under })
				KineticTests.randomTicks(h, pos, random, 600);
			GT.assertIs(h, dry, f[0][shape]);
			GT.assertIs(h, wet, f[1][shape]);
			GT.assertIs(h, waxed, f[2][shape]);
			GT.assertIs(h, under, f[1][shape]);
			BlockState rusted = h.getBlockState(wet);
			h.assertFalse(rusted.isRandomlyTicking(), f[1][shape] + " is as rusty as plate steel gets");
			if (shape == 1)
				h.assertTrue(rusted.getValue(StairBlock.FACING) == Direction.WEST, "rusted stairs should face as they did");
			else if (shape == 2)
				h.assertTrue(rusted.getValue(SlabBlock.TYPE) == SlabType.TOP, "a rusted slab should keep its half");
			h.assertTrue(Weathering.lastStage(f[0][shape]) == WeatherState.EXPOSED, f[0][shape] + " should rust once only");
		}
		h.succeed();
	}

	/**
	 * Honeycomb, and paraffin wax, seals either look of plate steel in its waxed twin; an axe takes the wax off, then
	 * scrapes the rust back to bright plate steel; acid strips the rust too.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void plateSteelWaxesAndScrapes(GameTestHelper h) {
		Block[][] f = family();
		for (int shape = 0; shape < 3; shape++) {
			BlockState bright = f[0][shape].defaultBlockState(), rusted = f[1][shape].defaultBlockState();
			h.assertTrue(HoneycombItem.getWaxed(bright).map(BlockState::getBlock).orElse(null) == f[2][shape],
				f[0][shape] + " should wax into " + f[2][shape]);
			h.assertTrue(HoneycombItem.getWaxed(rusted).map(BlockState::getBlock).orElse(null) == f[3][shape],
				f[1][shape] + " should wax into " + f[3][shape]);
			h.assertTrue(HoneycombItem.WAX_OFF_BY_BLOCK.get().get(f[3][shape]) == f[1][shape],
				"an axe should take the wax off " + f[3][shape]);
			h.assertTrue(WeatheringCopper.getPrevious(rusted).map(BlockState::getBlock).orElse(null) == f[0][shape],
				"an axe should scrape " + f[1][shape] + " back to " + f[0][shape]);
			Optional<BlockState> bare = Weathering.bare(rusted);
			h.assertTrue(bare.isPresent() && bare.get().getBlock() == f[0][shape],
				"acid should strip " + f[1][shape] + " back to " + f[0][shape]);
		}
		h.succeed();
	}

	/**
	 * An Arc Furnace whose deck is plate steel in any look, weathered and waxed, forms when its last block goes in, as
	 * the cyclotron's magnet does; taken apart, its deck comes back bright.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void multiblocksTakePlateSteelInAnyLook(GameTestHelper h) {
		Blueprint arc = ArcFurnaceLayout.BLUEPRINT;
		BlockPos origin = p(2, 2, 4);
		AssemblyTests.lay(h, arc, origin, Direction.NORTH, ArcFurnaceLayout.CORE);
		Block[] looks = { AllBlocks.WEATHERED_IRON_BLOCK.get(), ModPlateSteel.WAXED_PLATE_STEEL.get(),
			ModPlateSteel.WAXED_WEATHERED_PLATE_STEEL.get() };
		int[] deck = arc.partsOf(AllBlocks.INDUSTRIAL_IRON_BLOCK.get());
		h.assertTrue(deck.length == 9, "the furnace's deck should be nine plate steel, is " + deck.length);
		for (int i = 0; i < looks.length; i++)
			h.setBlock(AssemblyTests.at(arc, origin, deck[i], Direction.NORTH), looks[i]);
		for (Block look : looks)
			h.assertTrue(arc.partsOf(look).length == deck.length, look + " should stand for plate steel in the deck");
		TestPlayer player = GT.player(h, p(3, 2, 1));
		AssemblyTests.place(h, player, ArcFurnaceTests.core(origin), ArcFurnaceLayout.transformerCore());
		h.runAfterDelay(1, () -> {
			AssemblyTests.assertFormed(h, arc, origin, Direction.NORTH);
			h.assertTrue(arc.unformedState(deck[0]).is(AllBlocks.INDUSTRIAL_IRON_BLOCK.get()),
				"the deck should come apart as bright plate steel");
			h.succeed();
		});
	}
}
