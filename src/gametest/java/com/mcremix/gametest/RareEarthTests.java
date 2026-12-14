package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.of;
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
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceRecipe;
import com.mcremix.lab.Sublimation;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.rareearths.SeparatingRecipe;
import com.mcremix.rareearths.SeparationCellBlock;
import com.mcremix.rareearths.SeparationCellBlockEntity;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModHalogens;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModSilicon;
import com.mcremix.thermite.ThermiteRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The rare earths (0.129.0), the eighth stage of collecting every element, on the picks of cards 70 to 78: heavy sand
 * and columbite dug with stream tin, the heavy sand parted by an Electromagnet into zircon, monazite and xenotime; a
 * bank of separation cells, a Mechanical Mixer over each, parting each liquor element by element, each at its own
 * cell counted from the end the liquor went in at, and losing what lies past a short bank's far end; the solvent
 * shared out over the bank as water finds its level and kept but for a millibucket a bucket of liquor; and every
 * element's road on from its liquor to its metal.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RareEarthTests {

	// ---------------------------------------------------------------- the bank

	/**
	 * Cells set end to end along their axis join into one bank, its controller the west end, the feed a bucket a cell,
	 * their ends weirs where they meet; a cell turned across the row stays a bank of its own. Breaking a cell in the
	 * middle splits the bank in two.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void cellsInARowJoinIntoABank(GameTestHelper h) {
		for (int x = 2; x <= 6; x++)
			placeCell(h, p(x, 2, 3), Direction.Axis.X);
		placeCell(h, p(4, 2, 4), Direction.Axis.Z);
		h.runAtTickTime(5, () -> {
			for (int x = 2; x <= 6; x++) {
				SeparationCellBlockEntity cell = cell(h, p(x, 2, 3));
				h.assertTrue(cell.length() == 5 && h.absolutePos(p(2, 2, 3)).equals(cell.getController()),
					"the five cells should be one bank of five run from its west end, the cell at x " + x + " is in one of "
						+ cell.length() + " run from " + cell.getController());
				BlockState state = h.getBlockState(p(x, 2, 3));
				h.assertTrue(state.getValue(SeparationCellBlock.NEGATIVE) == (x > 2)
					&& state.getValue(SeparationCellBlock.POSITIVE) == (x < 6), "the cell at x " + x
						+ " should be open to its neighbours in the row and walled at the bank's ends: " + state);
			}
			h.assertTrue(cell(h, p(2, 2, 3)).feedCapacity() == 5 * SeparationCellBlockEntity.FEED_PER_CELL,
				"a bank of five should hold five buckets of liquor, holds " + cell(h, p(2, 2, 3)).feedCapacity());
			SeparationCellBlockEntity across = cell(h, p(4, 2, 4));
			h.assertTrue(across.length() == 1 && across.isController(),
				"a cell turned across the row should not join it");
			h.destroyBlock(p(4, 2, 3));
		});
		h.runAtTickTime(10, () -> {
			for (int[] half : new int[][] { { 2, 3 }, { 5, 6 } })
				for (int x = half[0]; x <= half[1]; x++) {
					SeparationCellBlockEntity cell = cell(h, p(x, 2, 3));
					h.assertTrue(cell.length() == 2 && h.absolutePos(p(half[0], 2, 3)).equals(cell.getController()),
						"breaking the middle cell should split the bank into two of two, the cell at x " + x + " is in one of "
							+ cell.length() + " run from " + cell.getController());
				}
			h.assertFalse(h.getBlockState(p(3, 2, 3)).getValue(SeparationCellBlock.POSITIVE),
				"the cell left at the gap should be walled again");
			h.succeed();
		});
	}

	/**
	 * A bank of 12, monazite's, parts light rare earth liquor poured in at its east end at the cells counted from that
	 * end: gadolinium at 1, samarium at 3, neodymium at 5, praseodymium at 10 and lanthanum at 12, a pass of 250 mB at
	 * a time. Four passes, a bucket of liquor run, cost a millibucket of the solvent.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 700)
	public static void aBankPartsLightRareEarthsEachAtItsOwnCell(GameTestHelper h) {
		bank(h, 4, 12, 0);
		h.runAtTickTime(5, () -> {
			h.assertTrue(port(h, p(5, 2, 4)).fill(Chemical.EXTRACTANT.stack(3000), FluidAction.EXECUTE) == 3000,
				"a bank of 12 should take 3,000 mB of extractant in any cell");
			h.assertTrue(port(h, p(13, 2, 4)).fill(Chemical.LIGHT_RARE_EARTH_LIQUOR.stack(1000), FluidAction.EXECUTE) == 1000,
				"its east end should take a bucket of light rare earth liquor");
			h.assertTrue(cell(h, p(13, 2, 4)).fromLiquorEnd() == 1 && cell(h, p(2, 2, 4)).fromLiquorEnd() == 12,
				"the cells should be counted from the east end the liquor went in at");
		});
		// cell n from the east end is at x 14 - n
		Map<Integer, FluidStack> want = Map.of(13, Chemical.GADOLINIUM_LIQUOR.stack(80), 11,
			Chemical.SAMARIUM_LIQUOR.stack(120), 9, Chemical.NEODYMIUM_LIQUOR.stack(300), 4,
			Chemical.PRASEODYMIUM_LIQUOR.stack(140), 2, Chemical.LANTHANUM_LIQUOR.stack(360));
		h.succeedWhen(() -> {
			SeparationCellBlockEntity controller = cell(h, p(2, 2, 4));
			h.assertTrue(controller.feedFluid().isEmpty(), "the bank should run all its liquor through, still holds "
				+ of(controller.feedFluid()));
			int solvent = 0;
			for (int x = 2; x <= 13; x++) {
				SeparationCellBlockEntity cell = cell(h, p(x, 2, 4));
				FluidStack expected = want.getOrDefault(x, FluidStack.EMPTY), outlet = cell.outletFluid();
				h.assertTrue(expected.isEmpty() ? outlet.isEmpty()
					: outlet.isFluidEqual(expected) && outlet.getAmount() == expected.getAmount(), "cell "
						+ (14 - x) + " should give " + of(expected) + ", gives " + of(outlet));
				solvent += cell.solvent();
			}
			h.assertTrue(solvent == 2999, "a bucket of liquor should cost the bank a millibucket of its 3,000 of "
				+ "solvent, it holds " + solvent);
		});
	}

	/**
	 * A bank of five fed at its west end parts out what lies within it, gadolinium, samarium and neodymium, and loses
	 * the praseodymium and lanthanum past its far end, as its goggles say. While a pass runs, each cell shows the band
	 * of liquor it holds. Liquor goes in only at an end, and nothing a bank can't part goes in at all; an outlet is
	 * drained by a pipe.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aShortBankLosesWhatLiesPastItsEnd(GameTestHelper h) {
		bank(h, 3, 5, 0);
		h.runAtTickTime(5, () -> {
			port(h, p(4, 2, 3)).fill(Chemical.EXTRACTANT.stack(1250), FluidAction.EXECUTE);
			h.assertTrue(port(h, p(4, 2, 3)).fill(Chemical.LIGHT_RARE_EARTH_LIQUOR.stack(250), FluidAction.SIMULATE) == 0,
				"a cell in the middle of a bank should take no liquor");
			h.assertTrue(port(h, p(2, 2, 3)).fill(new FluidStack(Fluids.WATER, 1000), FluidAction.SIMULATE) == 0,
				"a bank should take nothing it can't part");
			h.assertTrue(port(h, p(2, 2, 3)).fill(Chemical.LIGHT_RARE_EARTH_LIQUOR.stack(250), FluidAction.EXECUTE) == 250,
				"the bank's west end should take the liquor");
		});
		Chemical[] bands = { Chemical.GADOLINIUM_LIQUOR, Chemical.SAMARIUM_LIQUOR, Chemical.SAMARIUM_LIQUOR,
			Chemical.NEODYMIUM_LIQUOR, Chemical.NEODYMIUM_LIQUOR };
		boolean[] sawBands = { false };
		h.onEachTick(() -> {
			if (sawBands[0] || !cell(h, p(2, 2, 3)).running())
				return;
			for (int n = 1; n <= 5; n++) {
				FluidStack band = cell(h, p(1 + n, 2, 3)).band();
				h.assertTrue(band.getFluid().isSame(bands[n - 1].fluid()), "while the bank runs, cell " + n
					+ " should hold a band of " + bands[n - 1] + ", holds " + of(band));
			}
			sawBands[0] = true;
		});
		h.succeedWhen(() -> {
			h.assertTrue(sawBands[0], "the bank should have run a pass");
			h.assertTrue(cell(h, p(2, 2, 3)).feedFluid().isEmpty(), "the bank should run its liquor through");
			h.assertTrue(cell(h, p(3, 2, 3)).band().isEmpty(), "the bands should go once the bank stops");
			FluidStack[] want = { Chemical.GADOLINIUM_LIQUOR.stack(20), FluidStack.EMPTY, Chemical.SAMARIUM_LIQUOR.stack(30),
				FluidStack.EMPTY, Chemical.NEODYMIUM_LIQUOR.stack(75) };
			for (int n = 1; n <= 5; n++) {
				FluidStack outlet = cell(h, p(1 + n, 2, 3)).outletFluid();
				h.assertTrue(want[n - 1].isEmpty() ? outlet.isEmpty() : outlet.isFluidEqual(want[n - 1])
					&& outlet.getAmount() == want[n - 1].getAmount(), "cell " + n + " should give " + of(want[n - 1])
						+ ", gives " + of(outlet));
			}
			FluidStack drawn = port(h, p(6, 2, 3)).drain(1000, FluidAction.SIMULATE);
			h.assertTrue(drawn.isFluidEqual(Chemical.NEODYMIUM_LIQUOR.stack(1)) && drawn.getAmount() == 75,
				"a pipe should draw the neodymium liquor off its cell, draws " + of(drawn));
			SeparatingRecipe light = SeparatingRecipe.of(h.getLevel(), Chemical.LIGHT_RARE_EARTH_LIQUOR.stack(1))
				.orElseThrow();
			List<FluidStack> lost = light.lost(5);
			h.assertTrue(lost.size() == 2 && lost.get(0).isFluidEqual(Chemical.PRASEODYMIUM_LIQUOR.stack(1))
				&& lost.get(1).isFluidEqual(Chemical.LANTHANUM_LIQUOR.stack(1)), "a bank of five should lose the "
					+ "praseodymium and lanthanum");
			// the goggles name the liquor's losses only while it is in the bank: pour a little more in and look
			port(h, p(2, 2, 3)).fill(Chemical.LIGHT_RARE_EARTH_LIQUOR.stack(100), FluidAction.EXECUTE);
			List<Component> tooltip = new ArrayList<>();
			cell(h, p(4, 2, 3)).addToGoggleTooltip(tooltip, false);
			h.assertTrue(tooltip.stream().anyMatch(line -> names(line, "esoterra_core.goggles.separation_cell.lost")),
				"goggles on a short bank should say what it loses, say " + tooltip);
			h.assertTrue(tooltip.stream().anyMatch(line -> names(line, "esoterra_core.goggles.separation_cell.outlet_for")),
				"goggles on cell 3 should say samarium comes out there");
		});
	}

	/**
	 * A bank that stops settles: its bands go, and each cell shows what its outlet holds. A mixer taken away while a pass
	 * runs lets that pass end, the scandium into its cell, and keeps the next from starting.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aStoppedBankSettles(GameTestHelper h) {
		bank(h, 3, 3, 0);
		h.runAtTickTime(5, () -> {
			port(h, p(2, 2, 3)).fill(Chemical.EXTRACTANT.stack(750), FluidAction.EXECUTE);
			port(h, p(2, 2, 3)).fill(Chemical.RED_MUD_LIQUOR.stack(1000), FluidAction.EXECUTE);
		});
		boolean[] tookMixer = { false };
		h.onEachTick(() -> {
			if (tookMixer[0] || !cell(h, p(2, 2, 3)).running())
				return;
			h.assertTrue(cell(h, p(3, 2, 3)).band().getFluid().isSame(Chemical.SCANDIUM_LIQUOR.fluid()),
				"while the bank runs, cell 2 should hold a band of scandium liquor, holds "
					+ of(cell(h, p(3, 2, 3)).band()));
			h.setBlock(p(4, 4, 3), Blocks.AIR);
			tookMixer[0] = true;
		});
		h.succeedWhen(() -> {
			SeparationCellBlockEntity controller = cell(h, p(2, 2, 3));
			h.assertTrue(tookMixer[0] && controller.status() == SeparationCellBlockEntity.Status.NO_MIXERS,
				"the bank should stop for want of a mixer, is " + controller.status());
			for (int n = 1; n <= 3; n++)
				h.assertTrue(cell(h, p(1 + n, 2, 3)).band().isEmpty(), "a stopped bank's cell " + n
					+ " should show no band, shows " + of(cell(h, p(1 + n, 2, 3)).band()));
			FluidStack scandium = cell(h, p(3, 2, 3)).outletFluid();
			h.assertTrue(scandium.isFluidEqual(Chemical.SCANDIUM_LIQUOR.stack(1)) && scandium.getAmount() == 25,
				"the pass under way should have ended with 25 mB of scandium liquor in cell 2, not " + of(scandium));
			h.assertTrue(controller.feedFluid().getAmount() == 750,
				"one pass should have run, leaving 750 mB of liquor, not " + controller.feedFluid().getAmount());
		});
	}

	/**
	 * A bank runs only with a turning mixer over every cell and solvent in every cell, and keeps its liquor till then;
	 * given what it lacks, it parts red mud's scandium out at its second cell.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aBankWaitsForEveryMixerAndItsSolvent(GameTestHelper h) {
		bank(h, 3, 3, 1);
		bank(h, 7, 3, 0);
		h.runAtTickTime(5, () -> {
			port(h, p(2, 2, 3)).fill(Chemical.EXTRACTANT.stack(750), FluidAction.EXECUTE);
			for (int z : new int[] { 3, 7 })
				h.assertTrue(port(h, p(2, 2, z)).fill(Chemical.RED_MUD_LIQUOR.stack(250), FluidAction.EXECUTE) == 250,
					"the bank should take red mud liquor");
		});
		h.runAtTickTime(80, () -> {
			SeparationCellBlockEntity unstirred = cell(h, p(2, 2, 3)), dry = cell(h, p(2, 2, 7));
			h.assertTrue(unstirred.status() == SeparationCellBlockEntity.Status.NO_MIXERS && unstirred.statusArg() == 1
				&& unstirred.feedFluid().getAmount() == 250, "a bank short of a mixer should wait for it with its "
					+ "liquor, is " + unstirred.status() + " " + unstirred.statusArg() + " with " + of(unstirred.feedFluid()));
			h.assertTrue(dry.status() == SeparationCellBlockEntity.Status.NO_SOLVENT && dry.statusArg() == 1
				&& dry.feedFluid().getAmount() == 250, "a bank with no solvent should wait for it with its liquor, is "
					+ dry.status() + " " + dry.statusArg() + " with " + of(dry.feedFluid()));
			h.setBlock(p(4, 4, 3), AllBlocks.MECHANICAL_MIXER.getDefaultState());
			port(h, p(3, 2, 7)).fill(Chemical.EXTRACTANT.stack(750), FluidAction.EXECUTE);
		});
		h.succeedWhen(() -> {
			h.assertTrue(h.getTick() > 80, "the banks should wait");
			for (int z : new int[] { 3, 7 }) {
				FluidStack scandium = cell(h, p(3, 2, z)).outletFluid();
				h.assertTrue(scandium.isFluidEqual(Chemical.SCANDIUM_LIQUOR.stack(1)) && scandium.getAmount() == 25,
					"given what it lacked, the bank should part 25 mB of scandium liquor out at its second cell, gives "
						+ of(scandium));
			}
		});
	}

	/**
	 * Solvent poured into any cell is shared out over the bank as water finds its level, the emptiest first; a full
	 * bank takes no more. A bucket of extractant fills a bank of four from any of its cells.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void solventFindsItsLevelAcrossTheBank(GameTestHelper h) {
		for (int x = 2; x <= 5; x++) {
			placeCell(h, p(x, 2, 3), Direction.Axis.X);
			placeCell(h, p(x, 2, 6), Direction.Axis.X);
		}
		h.runAtTickTime(5, () -> {
			IFluidHandler port = port(h, p(4, 2, 3));
			port.fill(Chemical.EXTRACTANT.stack(300), FluidAction.EXECUTE);
			solvents(h, 3, 75, 75, 75, 75);
			port.fill(Chemical.EXTRACTANT.stack(101), FluidAction.EXECUTE);
			solvents(h, 3, 101, 100, 100, 100);
			h.assertTrue(port.fill(Chemical.EXTRACTANT.stack(1000), FluidAction.EXECUTE) == 599,
				"the bank should take only what fills it");
			solvents(h, 3, 250, 250, 250, 250);

			TestPlayer player = GT.player(h, p(3, 2, 8));
			InteractionResult used = GT.click(h, player, p(3, 2, 6), Direction.UP, 0,
				new ItemStack(ModFluids.chemical(Chemical.EXTRACTANT).bucket().get()));
			h.assertTrue(used.consumesAction() && player.getMainHandItem().is(Items.BUCKET),
				"a bucket of extractant should pour into the bank, " + used + ", left " + player.getMainHandItem());
			solvents(h, 6, 250, 250, 250, 250);
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- the heavy sand

	/**
	 * Stream tin, in sand or gravel, turns up heavy sand a fifth of the time and columbite as often as its bismuth;
	 * cassiterite in rock never, nor stream tin kept whole by Silk Touch. Crushed, stream tin gives its heavy sand half
	 * the time, by a recipe of its own; the Electromagnet parts heavy sand into zircon, monazite and xenotime, no more
	 * results than its JEI page shows.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void heavySandAndColumbiteComeUpWithStreamTin(GameTestHelper h) {
		Item heavySand = ModRareEarths.HEAVY_SAND.get(), columbite = ModRareEarths.COLUMBITE.get();
		// a few ticks in: on a test's first tick its chunk's entities may not be loaded yet, and a search finds no drops
		h.runAtTickTime(10, () -> {
			BlockPos pos = p(4, 2, 4);
			record Dig(Block ore, ItemStack tool, int times, int sandMin, int sandMax, int columbiteMin, int columbiteMax) {}
			ItemStack silk = new ItemStack(Items.IRON_SHOVEL);
			silk.enchant(Enchantments.SILK_TOUCH, 1);
			for (Dig dig : List.of(
				new Dig(ModOres.ore(Mineral.CASSITERITE, Host.SAND), new ItemStack(Items.IRON_SHOVEL), 300, 30, 95, 5, 36),
				new Dig(ModOres.ore(Mineral.CASSITERITE, Host.GRAVEL), new ItemStack(Items.IRON_SHOVEL), 100, 6, 40, 0, 20),
				new Dig(ModOres.ore(Mineral.CASSITERITE, Host.GRANITE), new ItemStack(Items.IRON_PICKAXE), 200, 0, 0, 0, 0),
				new Dig(ModOres.ore(Mineral.CASSITERITE, Host.SAND), silk, 50, 0, 0, 0, 0))) {
				int sand = 0, found = 0;
				for (int i = 0; i < dig.times(); i++) {
					h.setBlock(pos, dig.ore());
					for (ItemStack drop : GT.breakWith(h, pos, dig.tool().copy())) {
						sand += drop.is(heavySand) ? drop.getCount() : 0;
						found += drop.is(columbite) ? drop.getCount() : 0;
					}
				}
				h.assertTrue(sand >= dig.sandMin() && sand <= dig.sandMax() && found >= dig.columbiteMin()
					&& found <= dig.columbiteMax(), dig.times() + " of " + dig.ore() + " mined with " + dig.tool()
						+ " should turn up " + dig.sandMin() + " to " + dig.sandMax() + " heavy sand and "
						+ dig.columbiteMin() + " to " + dig.columbiteMax() + " columbite, turned up " + sand + " and " + found);
			}

			RecipeType<?> crushing = AllRecipeTypes.CRUSHING.getType();
			ItemStack streamTin = new ItemStack(ModOres.ore(Mineral.CASSITERITE, Host.SAND));
			List<Recipe<?>> crushes = h.getLevel().getRecipeManager().getRecipes().stream()
				.filter(r -> r.getType() == crushing && r.getIngredients().stream().anyMatch(i -> i.test(streamTin))).toList();
			h.assertTrue(crushes.size() == 1 && crushes.get(0).getId().equals(McRemix.asResource("crushing/stream_tin"))
				&& crushes.get(0) instanceof ProcessingRecipe<?> crushed
				&& crushed.getRollableResults().stream().anyMatch(o -> o.getStack().is(heavySand) && o.getChance() == 0.5f)
				&& crushed.getRollableResults().stream().anyMatch(o -> o.getStack().is(columbite))
				&& crushed.getRollableResults().size() <= 7, "stream tin should crush by its own recipe alone, into its "
					+ "heavy sand half the time and its columbite now and then, by " + crushes.stream().map(Recipe::getId).toList());
			ItemStack lode = new ItemStack(ModOres.ore(Mineral.CASSITERITE, Host.GRANITE));
			h.assertTrue(h.getLevel().getRecipeManager().getRecipes().stream().noneMatch(r -> r.getType() == crushing
				&& r.getIngredients().stream().anyMatch(i -> i.test(lode)) && r instanceof ProcessingRecipe<?> p
				&& p.getRollableResults().stream().anyMatch(o -> o.getStack().is(heavySand))),
				"a tin lode in rock should crush into no heavy sand");

			var magnet = (ProcessingRecipe<?>) ours(h, "magnetization/heavy_sand");
			List<ProcessingOutput> grains = magnet.getRollableResults();
			h.assertTrue(takes(magnet, heavySand) && grains.size() <= 3 && grains.get(0).getStack().is(ModRareEarths.ZIRCON.get())
				&& grains.get(0).getChance() == 1 && gives(magnet, ModRareEarths.MONAZITE.get())
				&& gives(magnet, ModRareEarths.XENOTIME.get()), "an Electromagnet should part heavy sand into zircon, "
					+ "monazite and xenotime, three results at most, as Power Grid shows no more");
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- the liquors

	/**
	 * Each liquor's results come out at their cells: monazite's light ones at 1, 3, 5, 10 and 12, the hardest pair four
	 * cells apart; xenotime's heavy ones every third cell to yttrium at 24; columbite's tantalum at 1 and niobium at 3;
	 * red mud's scandium at 2; zirconium's hafnium at 5. Every bank fits within 32 cells, and every pass takes 250 mB.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void eachLiquorPartsAtItsOwnCells(GameTestHelper h) {
		outlets(h, Chemical.LIGHT_RARE_EARTH_LIQUOR, Map.of(Chemical.GADOLINIUM_LIQUOR, 1, Chemical.SAMARIUM_LIQUOR, 3,
			Chemical.NEODYMIUM_LIQUOR, 5, Chemical.PRASEODYMIUM_LIQUOR, 10, Chemical.LANTHANUM_LIQUOR, 12), 12);
		outlets(h, Chemical.HEAVY_RARE_EARTH_LIQUOR, Map.of(Chemical.LUTETIUM_LIQUOR, 1, Chemical.YTTERBIUM_LIQUOR, 4,
			Chemical.THULIUM_LIQUOR, 7, Chemical.ERBIUM_LIQUOR, 10, Chemical.HOLMIUM_LIQUOR, 13, Chemical.DYSPROSIUM_LIQUOR,
			16, Chemical.TERBIUM_LIQUOR, 19, Chemical.GADOLINIUM_LIQUOR, 22, Chemical.YTTRIUM_LIQUOR, 24), 24);
		outlets(h, Chemical.COLUMBITE_LIQUOR, Map.of(Chemical.TANTALUM_LIQUOR, 1, Chemical.NIOBIUM_LIQUOR, 3), 3);
		outlets(h, Chemical.RED_MUD_LIQUOR, Map.of(Chemical.SCANDIUM_LIQUOR, 2), 2);
		outlets(h, Chemical.ZIRCONIUM_LIQUOR, Map.of(Chemical.HAFNIUM_LIQUOR, 5), 5);
		for (SeparatingRecipe recipe : SeparatingRecipe.all(h.getLevel()))
			h.assertTrue(recipe.amount() == 250 && recipe.cells() <= SeparationCellBlockEntity.MAX_LENGTH,
				recipe.getId() + " should take 250 mB a pass and fit a bank of 32");
		// the five liquors of the rare earths, since 0.131.0 uranium's tailings liquor, and since 0.132.0 spent fuel's
		// and the two targets' liquors (0.133.0's neptunium target went with the Radioisotope Generator in 0.139.0)
		h.assertTrue(SeparatingRecipe.all(h.getLevel()).size() == 9, "nine liquors should go through a bank, not "
			+ SeparatingRecipe.all(h.getLevel()).size());
		h.succeed();
	}

	/**
	 * Every road on from the grains: the extractant out of warm kerosene; monazite cracked, leached, its cerium taken
	 * out by bleach; xenotime cracked Blazing and its europium brought down by zinc; zirconium and hafnium by the Kroll
	 * process; the element liquors boiled to oxides or brought down as fluorides; the cast metals split from their oxides
	 * by a current, the distilled four freed by lanthanum and boiled off as a metal's vapour, the rest from their
	 * fluorides by calcium in a Thermite Crucible; niobium by aluminium; tantalum by sodium, pressed and sintered.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theRareEarthRoutesAreInPlace(GameTestHelper h) {
		// the extractant
		BasinRecipe soap = mixing(h, "naphthenic_soap");
		h.assertTrue(takes(soap, Chemical.HOT_KEROSENE.stack(500)) && takes(soap, Chemical.CAUSTIC_SODA.stack(100))
			&& gives(soap, Chemical.NAPHTHENIC_SOAP, 100) && gives(soap, Chemical.KEROSENE, 450),
			"caustic soda should wash naphthenic soap out of warm kerosene");
		h.assertTrue(gives(mixing(h, "naphthenic_acid"), Chemical.NAPHTHENIC_ACID, 50)
			&& takes(mixing(h, "naphthenic_acid"), Chemical.SULFURIC_ACID.stack(50)), "sulfuric acid should free the acid");
		h.assertTrue(gives(mixing(h, "extractant"), Chemical.EXTRACTANT, 500), "kerosene should thin it into extractant");
		Item sheet = ModItems.STEEL_SHEET.get();
		ItemStack cells = GT.craft(h, sheet, null, sheet, sheet, null, sheet, sheet, sheet, sheet);
		h.assertTrue(cells.is(ModRareEarths.SEPARATION_CELL.asItem()) && cells.getCount() == 2,
			"seven steel sheets should make two separation cells, made " + cells);

		// monazite and xenotime
		BasinRecipe cracked = mixing(h, "cracked_monazite");
		h.assertTrue(takes(cracked, ModRareEarths.MONAZITE.get()) && cracked.getRequiredHeat() == HeatCondition.HEATED,
			"monazite should crack in hot caustic soda");
		BasinRecipe leached = mixing(h, "monazite_liquor");
		h.assertTrue(takes(leached, Chemical.HYDROCHLORIC_ACID.stack(250)) && gives(leached, Chemical.MONAZITE_LIQUOR, 250)
			&& gives(leached, ModRareEarths.THORIUM_HYDROXIDE.get()), "hydrochloric acid should take it up, leaving thorium");
		BasinRecipe bleached = mixing(h, "light_rare_earth_liquor");
		h.assertTrue(takes(bleached, Chemical.BLEACH.stack(100)) && gives(bleached, ModRareEarths.CERIC_HYDROXIDE.get())
			&& gives(bleached, Chemical.LIGHT_RARE_EARTH_LIQUOR, 250), "bleach should take its cerium out");
		fires(h, ModRareEarths.CERIC_HYDROXIDE.get(), ModRareEarths.CERIA.get(), HeatLevel.HOT);
		h.assertTrue(mixing(h, "cracked_xenotime").getRequiredHeat() == HeatCondition.SUPERHEATED,
			"xenotime should crack only Blazing");
		BasinRecipe heavy = mixing(h, "heavy_rare_earth_liquor");
		h.assertTrue(takes(heavy, ModRefinery.ZINC_DUST.get()) && gives(heavy, ModRareEarths.EUROPIUM_SULFATE.get())
			&& gives(heavy, Chemical.HEAVY_RARE_EARTH_LIQUOR, 250), "zinc dust should bring its europium down");
		KilnProcessing europium = KilnProcessing.find(h.getLevel(), ModRareEarths.EUROPIUM_SULFATE.asStack()).orElseThrow();
		h.assertTrue(europium.result().is(ModRareEarths.EUROPIUM_OXIDE.get()) && europium.minHeat() == HeatLevel.SEARING
			&& ColumnTests.holds(europium.byproduct(), Chemical.SULFUR_TRIOXIDE, 50),
			"europium sulfate should fire Searing into its oxide, giving off sulfur trioxide");
		h.assertTrue(gives(mixing(h, "columbite_liquor"), Chemical.COLUMBITE_LIQUOR, 250)
			&& mixing(h, "columbite_liquor").getRequiredHeat() == HeatCondition.HEATED
			&& gives(mixing(h, "red_mud_liquor"), Chemical.RED_MUD_LIQUOR, 250),
			"columbite should leach in hot hydrofluoric acid, red mud in hydrochloric");

		// zirconium and hafnium
		for (String metal : List.of("zirconium", "hafnium")) {
			var chlorinated = (SteelFurnaceRecipe) ours(h, "steel_furnace/" + metal + "_tetrachloride");
			h.assertTrue(chlorinated.heat() == HeatLevel.BLAZING && chlorinated.catalyst().test(ModRareEarths.get(metal
				+ "_briquette").getDefaultInstance()), metal + "'s briquette should chlorinate in a Blazing Steel Furnace");
			var kroll = (BasinRecipe) ours(h, "vat_mixing/" + metal + "_sponge");
			h.assertTrue(takes(kroll, MoltenMetal.MAGNESIUM.stack(100)) && gives(kroll, ModRareEarths.get(metal + "_sponge"))
				&& gives(kroll, Chemical.MOLTEN_MAGNESIUM_CHLORIDE, 100), "molten magnesium should take " + metal
					+ "'s tetrachloride to a sponge");
			var melted = (ArcFurnaceRecipe) ours(h, "arc_furnace/" + metal + "_ingot");
			h.assertTrue(melted.getRollableResults().get(0).getStack().is(ModRareEarths.get(metal + "_ingot")),
				"an Arc Furnace should melt the sponge into an ingot");
		}
		h.assertTrue(gives((BasinRecipe) ours(h, "vat_mixing/zirconium_liquor"), Chemical.ZIRCONIUM_LIQUOR, 250),
			"zirconium tetrachloride in water should give the liquor a bank parts hafnium out of");

		// the element liquors, the forms
		for (String element : List.of("lanthanum", "praseodymium", "neodymium", "samarium", "thulium", "ytterbium"))
			h.assertTrue(gives((BasinRecipe) ours(h, "boiling/" + element + "_oxide"), ModRareEarths.get(element + "_oxide")),
				element + " liquor should boil down to its oxide");
		for (String metal : ModRareEarths.CAST) {
			var split = (BasinRecipe) ours(h, "electrolysis/" + metal);
			MoltenMetal molten = MoltenMetal.valueOf(metal.toUpperCase());
			h.assertTrue(split.getFluidResults().stream().anyMatch(f -> f.isFluidEqual(molten.stack(1)) && f.getAmount() == 90),
				"a current should split " + metal + "'s oxide into an ingot's worth of the molten metal");
			Item ingot = ModRareEarths.get(metal + "_ingot");
			h.assertTrue(GT.craft(h, ingot, ingot, ingot, ingot, ingot, ingot, ingot, ingot, ingot).is(
				ForgeRegistries.ITEMS.getValue(McRemix.asResource(metal + "_block"))), "nine " + metal
					+ " ingots should make a block");
		}
		for (String metal : ModRareEarths.DISTILLED) {
			BasinRecipe distilled = mixing(h, metal + "_crystal");
			Item crystal = ModRareEarths.get(metal + "_crystal");
			h.assertTrue(takes(distilled, ModRareEarths.LANTHANUM_INGOT.get()) && gives(distilled, crystal)
				&& gives(distilled, ModRareEarths.LANTHANUM_OXIDE.get())
				&& distilled.getRequiredHeat() == HeatCondition.SUPERHEATED, "lanthanum should free " + metal
					+ " from its oxide at Blazing");
			h.assertTrue(Sublimation.sublimes(new ItemStack(crystal)) && Sublimation.vapour(new ItemStack(crystal))
				== Sublimation.METAL, metal + " should boil off as a metal's grey vapour, for a coil condenser to catch");
		}
		h.assertTrue(Sublimation.vapour(ModHalogens.IODINE.asStack()) == Sublimation.VIOLET, "iodine's vapour should stay violet");
		Item nugget = ModEarths.CALCIUM_NUGGET.get();
		for (String metal : ModRareEarths.CALCIUM_REDUCED) {
			Item fluoride = ModRareEarths.get(metal + "_fluoride"), charge = ModRareEarths.get(metal + "_charge");
			ItemStack made = GT.craft(h, fluoride, nugget, nugget, nugget);
			h.assertTrue(made.is(charge), "a " + metal + " fluoride and three calcium nuggets should make a charge, made " + made);
			List<ItemStack> left = ThermiteRecipe.of(h.getLevel(), new ItemStack(charge)).orElseThrow().leavesAtMost();
			h.assertTrue(left.size() == 2 && left.get(0).is(ModRareEarths.get(metal + "_button"))
				&& left.get(1).is(ModSilicon.FLUORITE.get()), "a " + metal + " charge should burn into a button and a "
					+ "fluorite, leaves " + left);
		}
		ItemStack thermite = GT.craft(h, ModRareEarths.NIOBIUM_OXIDE.get(), ModRareEarths.NIOBIUM_OXIDE.get(),
			ModRefinery.ALUMINIUM_POWDER.get());
		h.assertTrue(thermite.is(ModRareEarths.NIOBIUM_THERMITE.get()), "niobium oxide should make a thermite");
		List<ItemStack> niobium = ThermiteRecipe.of(h.getLevel(), thermite).orElseThrow().leavesAtMost();
		h.assertTrue(niobium.get(0).is(ModRareEarths.NIOBIUM_BUTTON.get()) && niobium.get(1).is(ModItems.ALUMINA.get()),
			"it should burn into a niobium button and an alumina, leaves " + niobium);
		BasinRecipe salt = mixing(h, "potassium_tantalum_fluoride");
		h.assertTrue(takes(salt, Chemical.TANTALUM_LIQUOR.stack(100)) && takes(salt, ModEarths.SYLVITE.get()),
			"sylvite should bring tantalum's salt down out of its liquor");
		BasinRecipe powder = mixing(h, "tantalum_powder");
		h.assertTrue(takes(powder, Chemical.MOLTEN_SODIUM.stack(100)) && gives(powder, ModRareEarths.TANTALUM_POWDER.get())
			&& gives(powder, ModHardMetals.POTASSIUM_FLUORIDE.get()), "molten sodium should take the salt to a powder");
		var sintered = (SinteringRecipe) ours(h, "sintering/tantalum_bar");
		h.assertTrue(takes(sintered, ModRareEarths.PRESSED_TANTALUM_BAR.get())
			&& sintered.getRollableResults().get(0).getStack().is(ModRareEarths.TANTALUM_BAR.get()),
			"a Sintering Clamp should sinter the pressed bar");
		h.succeed();
	}

	// ---------------------------------------------------------------- helpers

	/** A separation cell at {@code rel} along {@code axis}, joined to the cells beside it as one placed by hand is. */
	static void placeCell(GameTestHelper h, BlockPos rel, Direction.Axis axis) {
		BlockState state = ModRareEarths.SEPARATION_CELL.getDefaultState().setValue(SeparationCellBlock.AXIS, axis);
		h.setBlock(rel, Block.updateFromNeighbourShapes(state, h.getLevel(), h.absolutePos(rel)));
	}

	/**
	 * A bank of {@code length} cells along x from (2, 2, z), a Mechanical Mixer two blocks over each but the last
	 * {@code missing}, the row turned at 64 rpm by a cogwheel beside the first mixer under a creative motor: a mixer
	 * has no shaft, but meshes as a cog.
	 */
	static void bank(GameTestHelper h, int z, int length, int missing) {
		for (int i = 0; i < length; i++)
			placeCell(h, p(2 + i, 2, z), Direction.Axis.X);
		GT.motor(h, p(1, 5, z), Direction.DOWN, 64);
		h.setBlock(p(1, 4, z), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		for (int i = 0; i < length - missing; i++)
			h.setBlock(p(2 + i, 4, z), AllBlocks.MECHANICAL_MIXER.getDefaultState());
	}

	static SeparationCellBlockEntity cell(GameTestHelper h, BlockPos rel) {
		if (h.getBlockEntity(rel) instanceof SeparationCellBlockEntity cell)
			return cell;
		throw new GameTestAssertException("there should be a separation cell at " + rel);
	}

	/** What a pipe or bucket works with on the cell at {@code rel}. */
	static IFluidHandler port(GameTestHelper h, BlockPos rel) {
		return cell(h, rel).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
			.orElseThrow(() -> new GameTestAssertException("a cell should take pipes"));
	}

	/** Asserts the solvent in the cells of the bank along x from (2, 2, z), in turn. */
	private static void solvents(GameTestHelper h, int z, int... levels) {
		int[] found = new int[levels.length];
		for (int i = 0; i < levels.length; i++)
			found[i] = cell(h, p(2 + i, 2, z)).solvent();
		h.assertTrue(java.util.Arrays.equals(found, levels), "the cells should hold " + java.util.Arrays.toString(levels)
			+ " mB of solvent, hold " + java.util.Arrays.toString(found));
	}

	/** Asserts that {@code liquor}'s bank parts each result out at its cell, and needs {@code cells} in all. */
	private static void outlets(GameTestHelper h, Chemical liquor, Map<Chemical, Integer> at, int cells) {
		SeparatingRecipe recipe = SeparatingRecipe.of(h.getLevel(), liquor.stack(1)).orElse(null);
		h.assertTrue(recipe != null, liquor + " should go through a bank");
		h.assertTrue(recipe.results() == at.size() && recipe.cells() == cells, liquor + " should part into "
			+ at.size() + " in a bank of " + cells + ", parts into " + recipe.results() + " in " + recipe.cells());
		for (int i = 0; i < recipe.results(); i++) {
			FluidStack result = recipe.result(i);
			Integer cell = at.entrySet().stream().filter(e -> result.isFluidEqual(e.getKey().stack(1)))
				.map(Map.Entry::getValue).findFirst().orElse(null);
			h.assertTrue(cell != null && cell == recipe.outlet(i), liquor + "'s " + of(result) + " should come out at cell "
				+ cell + ", comes out at " + recipe.outlet(i));
		}
	}

	private static void fires(GameTestHelper h, Item input, Item output, HeatLevel heat) {
		KilnProcessing fired = KilnProcessing.find(h.getLevel(), new ItemStack(input)).orElseThrow();
		h.assertTrue(fired.result().is(output) && fired.minHeat() == heat, input + " should fire " + heat + " into "
			+ output);
	}

	/** Whether {@code line} or any part of it is the translation {@code key}. */
	private static boolean names(Component line, String key) {
		if (line.getContents() instanceof TranslatableContents text && text.getKey().equals(key))
			return true;
		return line.getSiblings().stream().anyMatch(part -> names(part, key));
	}
}
