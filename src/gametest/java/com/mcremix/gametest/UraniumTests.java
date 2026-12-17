package com.mcremix.gametest;

import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;
import static com.mcremix.gametest.RefineryTests.chance;

import java.util.List;
import java.util.UUID;

import com.mcremix.McRemix;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.electrolysis.ElectrolysisRecipe;
import com.mcremix.electrolysis.SettlingRecipe;
import com.mcremix.electrolysis.Vat;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceRecipe;
import com.mcremix.radiation.Radiation;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.rareearths.SeparatingRecipe;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModUranium;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.mcremix.thermite.ThermiteRecipe;
import com.mcremix.uranium.CounterDial;
import com.mcremix.uranium.Emanation;
import com.mcremix.uranium.LeadPigBlock;
import com.mcremix.uranium.LeadPigBlockEntity;
import com.mcremix.uranium.RadiationCounterBlock;
import com.mcremix.uranium.RadiationCounterBlockEntity;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Uranium and what decays out of it (0.131.0), the ninth stage of collecting every element, on the picks of cards 90 to
 * 102 and Taran's answers: uraninite leached to yellowcake, the dioxide, green salt and a derby of the metal; radium
 * crystallised four into one with barium, taken into mercury and boiled clean; radon frozen out of the emanation a vat
 * of radium solution fills its top with; actinium and protactinium found by the bank in the tailings; radiation that
 * builds up as a haze and hurts once full, cut by what lies between; the still air of caves by bare uranium ore; the
 * Radiation Counter; and the Lead Pig.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class UraniumTests {

	// ---------------------------------------------------------------- the roads

	/**
	 * Uraninite in sulfuric acid with a little bleach gives uranium liquor, a breath of helium and, half the time, the
	 * residue the radium is in; caustic soda brings yellowcake down; hydrogen at Hot takes it to the dioxide and hot
	 * hydrofluoric acid to green salt; two of that and a magnesium ingot in a steel can fire Hot to a derby, which
	 * melts at uranium's own heat.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void uraniumGoesFromOreToMetal(GameTestHelper h) {
		BasinRecipe leach = mixing(h, "uranium_liquor");
		h.assertTrue(takes(leach, ModUranium.URANINITE.get()) && takes(leach, Chemical.SULFURIC_ACID.stack(250))
			&& takes(leach, Chemical.BLEACH.stack(50)) && gives(leach, Chemical.URANIUM_LIQUOR, 250)
			&& gives(leach, Chemical.HELIUM, 5) && chance(leach, ModUranium.URANIUM_LEACH_RESIDUE.get()) == .5f,
			"uraninite should leach in sulfuric acid with bleach, giving helium and half the time a residue");
		BasinRecipe carnotite = mixing(h, "uranium_liquor_from_carnotite");
		h.assertTrue(takes(carnotite, ModUranium.CARNOTITE.get()) && gives(carnotite, Chemical.URANIUM_LIQUOR, 125),
			"carnotite should leach in plain acid, for half as much liquor");
		BasinRecipe yellowcake = mixing(h, "yellowcake");
		h.assertTrue(takes(yellowcake, Chemical.CAUSTIC_SODA.stack(100)) && gives(yellowcake, ModUranium.YELLOWCAKE.get()),
			"caustic soda should bring yellowcake down out of the liquor");
		SteelFurnaceRecipe dioxide = (SteelFurnaceRecipe) ours(h, "steel_furnace/uranium_dioxide");
		h.assertTrue(dioxide.heat() == HeatLevel.HOT && dioxide.feed().test(Chemical.HYDROGEN.stack(100))
			&& dioxide.catalyst().test(ModUranium.YELLOWCAKE.asStack())
			&& dioxide.deposit().is(ModUranium.URANIUM_DIOXIDE.get()) && dioxide.catalystLasts() == 100,
			"hydrogen over yellowcake at Hot should leave the dioxide, a yellowcake a batch");
		BasinRecipe greenSalt = mixing(h, "green_salt");
		h.assertTrue(takes(greenSalt, ModUranium.URANIUM_DIOXIDE.get())
			&& takes(greenSalt, Chemical.HYDROFLUORIC_ACID.stack(100)) && gives(greenSalt, ModUranium.GREEN_SALT.get())
			&& greenSalt.getRequiredHeat() == HeatCondition.HEATED, "hot hydrofluoric acid should make green salt");
		ItemStack can = GT.craft(h, ForgeRegistries.ITEMS.getValue(McRemix.asResource("steel_sheet")),
			ModUranium.GREEN_SALT.get(), ModUranium.GREEN_SALT.get(),
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("magnesium_ingot")));
		h.assertTrue(can.is(ModUranium.REDUCTION_CAN.get()), "steel sheet, two green salt and magnesium should seal a can, "
			+ "made " + can);
		KilnProcessing fired = KilnProcessing.find(h.getLevel(), ModUranium.REDUCTION_CAN.asStack()).orElseThrow();
		h.assertTrue(fired.result().is(ModUranium.URANIUM_DERBY.get()) && fired.minHeat() == HeatLevel.HOT,
			"the can should fire Hot into a derby");
		MeltingRecipe melted = (MeltingRecipe) ours(h, "melting/uranium_derby");
		h.assertTrue(melted.getResult().isFluidEqual(new FluidStack(ModFluids.molten(MoltenMetal.URANIUM).source().get(), 1))
			&& melted.getResult().getAmount() == 180 && melted.getHeat() == HeatLevel.SEARING,
			"a derby should melt Searing into 180 mB of molten uranium");
		h.succeed();
	}

	/**
	 * The residue in hot hydrochloric acid with barium chloride crystallises radium out with barium, leaving the
	 * tailings liquor; three rounds of four into one, each giving three barium chlorides back, make radium chloride. In
	 * water the Electrolyser takes it into mercury, and hydrogen at Hot boils the mercury off a bead.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void radiumCrystallisesFourIntoOneThreeTimes(GameTestHelper h) {
		BasinRecipe crude = mixing(h, "radium_barium_chloride");
		h.assertTrue(takes(crude, ModUranium.URANIUM_LEACH_RESIDUE.get()) && takes(crude,
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("barium_chloride")))
			&& gives(crude, Chemical.TAILINGS_LIQUOR, 250) && gives(crude, ModUranium.RADIUM_BARIUM_CHLORIDE.get())
			&& crude.getRequiredHeat() == HeatCondition.HEATED, "the residue should give crude radium-barium chloride "
				+ "and the tailings liquor, heated in hydrochloric acid");
		List<ItemStack> rounds = List.of(ModUranium.RADIUM_BARIUM_CHLORIDE.asStack(),
			ModUranium.ENRICHED_RADIUM_BARIUM_CHLORIDE.asStack(), ModUranium.CONCENTRATED_RADIUM_BARIUM_CHLORIDE.asStack(),
			ModUranium.RADIUM_CHLORIDE.asStack());
		String[] names = { "enriched_radium_barium_chloride", "concentrated_radium_barium_chloride", "radium_chloride" };
		for (int i = 0; i < names.length; i++) {
			BasinRecipe round = mixing(h, names[i]);
			ItemStack in = rounds.get(i), out = rounds.get(i + 1);
			h.assertTrue(round.getIngredients().size() == 4 && round.getIngredients().stream().allMatch(g -> g.test(in))
				&& gives(round, out.getItem()) && round.getRequiredHeat() == HeatCondition.HEATED
				&& round.getRollableResults().stream().anyMatch(r -> r.getStack().is(ForgeRegistries.ITEMS.getValue(
					McRemix.asResource("barium_chloride"))) && r.getStack().getCount() == 3),
				names[i] + " should come of four of the round before, heated, giving three barium chlorides back");
		}
		ElectrolysisRecipe amalgam = (ElectrolysisRecipe) ours(h, "electrolysis/radium_amalgam");
		h.assertTrue(takes(amalgam, Chemical.RADIUM_SOLUTION.stack(250)) && takes(amalgam, Chemical.MERCURY.stack(100))
			&& gives(amalgam, Chemical.RADIUM_AMALGAM, 100), "the Electrolyser should take radium into mercury");
		SteelFurnaceRecipe bead = (SteelFurnaceRecipe) ours(h, "steel_furnace/radium_bead");
		h.assertTrue(bead.heat() == HeatLevel.HOT && bead.feed().test(Chemical.RADIUM_AMALGAM.stack(100))
			&& bead.deposit().is(ModUranium.RADIUM_BEAD.get()), "hydrogen over the amalgam at Hot should leave a bead");
		h.succeed();
	}

	/**
	 * Liquid nitrogen freezes a millibucket of radon out of every twenty of the emanation; a bank of five finds
	 * protactinium at its first cell and actinium at its fifth in the tailings liquor; their fluorides with calcium
	 * light into buttons; the counter's crystal is pulled Hot and its tube sealed with caesium.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void radonActiniumProtactiniumAndTheCountersParts(GameTestHelper h) {
		SettlingRecipe radon = (SettlingRecipe) ours(h, "settling/radon");
		h.assertTrue(takes(radon, Chemical.RADIUM_EMANATION.stack(20)) && takes(radon, Chemical.LIQUID_NITROGEN.stack(25))
			&& gives(radon, Chemical.RADON, 1), "liquid nitrogen should freeze 1 mB of radon out of 20 of emanation");
		SeparatingRecipe bank = SeparatingRecipe.of(h.getLevel(), Chemical.TAILINGS_LIQUOR.stack(1)).orElse(null);
		h.assertTrue(bank != null && bank.amount() == 250 && bank.cells() == 5 && bank.results() == 2, "the tailings "
			+ "liquor should part into two in a bank of five, 250 mB a pass");
		for (int i = 0; i < 2; i++) {
			FluidStack result = bank.result(i);
			boolean pa = result.isFluidEqual(Chemical.PROTACTINIUM_LIQUOR.stack(1));
			h.assertTrue((pa || result.isFluidEqual(Chemical.ACTINIUM_LIQUOR.stack(1))) && result.getAmount() == 2
				&& bank.outlet(i) == (pa ? 1 : 5), "protactinium should come out at cell 1 and actinium at 5, 2 mB a pass");
		}
		for (var pair : List.of(List.of(ModUranium.PROTACTINIUM_CHARGE.asStack(), ModUranium.PROTACTINIUM_BUTTON.asStack()),
			List.of(ModUranium.ACTINIUM_CHARGE.asStack(), ModUranium.ACTINIUM_BUTTON.asStack()))) {
			ThermiteRecipe lit = ThermiteRecipe.of(h.getLevel(), pair.get(0)).orElse(null);
			h.assertTrue(lit != null && lit.leaves().stream().anyMatch(s -> s.is(pair.get(1).getItem())),
				pair.get(0) + " should light into " + pair.get(1));
		}
		CrystalPullingRecipe crystal = (CrystalPullingRecipe) ours(h, "crystal_pulling/scintillation_crystal");
		h.assertTrue(crystal.heat() == HeatLevel.HOT && takes(crystal, ModUranium.SODIUM_IODIDE.get())
			&& takes(crystal, ForgeRegistries.ITEMS.getValue(McRemix.asResource("thallium_nugget")))
			&& gives(crystal, ModUranium.SCINTILLATION_CRYSTAL.get()), "sodium iodide with thallium should pull Hot into "
				+ "the scintillation crystal");
		var tube = (com.mcremix.pressurizer.VacuumSealingRecipe) ours(h, "vacuum_sealing/photomultiplier_tube");
		h.assertTrue(takes(tube, ForgeRegistries.ITEMS.getValue(McRemix.asResource("antimony_nugget")))
			&& takes(tube, Chemical.CAESIUM_VAPOUR.stack(10)) && gives(tube, ModUranium.PHOTOMULTIPLIER_TUBE.get()),
			"the tube should be sealed with antimony and caesium vapour");
		h.succeed();
	}

	/**
	 * Radium solution in a vat fills its top with emanation, a third of a millibucket a second for each bucket, which a
	 * pipe draws off; the vat keeps the solution, which no pipe draws out.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void radiumSolutionInAVatGivesOffEmanation(GameTestHelper h) {
		BlockPos tank = p(4, 3, 4);
		ElectrolysisTests.smallVat(h, tank.below());
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(Vat.at(h.getLevel(), h.absolutePos(tank)) != null, "the vat should form"))
			.thenExecute(() -> h.assertTrue(pipes(h, tank).fill(Chemical.RADIUM_SOLUTION.stack(1000), FluidAction.EXECUTE)
				== 1000, "the vat should take a bucket of radium solution"))
			.thenIdle(200)
			.thenExecute(() -> {
				Vat vat = Vat.at(h.getLevel(), h.absolutePos(tank));
				int emanation = vat.layers().stream().filter(l -> Emanation.isEmanation(l.fluid()))
					.mapToInt(l -> l.fluid().getAmount()).sum();
				h.assertTrue(emanation >= 2 && emanation <= 4, "ten seconds over a bucket should give about 3 mB of "
					+ "emanation, gave " + emanation);
				IFluidHandler pipes = pipes(h, tank);
				h.assertTrue(pipes.drain(Chemical.RADIUM_SOLUTION.stack(1000), FluidAction.SIMULATE).isEmpty(),
					"no pipe should draw the radium solution out");
				h.assertTrue(pipes.drain(Chemical.RADIUM_EMANATION.stack(emanation), FluidAction.EXECUTE).getAmount()
					== emanation, "a pipe should draw the emanation off");
				h.assertTrue(Emanation.most(1000) == 100 && Emanation.perSecond(1000) == 1 / 3.0,
					"a bucket should give a third of a millibucket a second, up to 100");
			})
			.thenSucceed();
	}

	private static IFluidHandler pipes(GameTestHelper h, BlockPos tank) {
		return h.getBlockEntity(tank).getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
	}

	// ---------------------------------------------------------------- radiation

	/**
	 * What things give, from the data: a radium bead a dose a second, a stack of uraninite a little, a millibucket of
	 * radon half a dose; a pig full of radium beads lets out a hundredth, and carried never fills its carrier; the
	 * tooltips were worked out with the same build-up.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void radioactiveThingsGiveWhatTheirTooltipsSay(GameTestHelper h) {
		h.assertTrue(Radioactivity.of(ModUranium.RADIUM_BEAD.asStack()) == 1.0, "a radium bead should give a dose a second");
		h.assertTrue(near(Radioactivity.of(new ItemStack(ModUranium.URANINITE.get(), 64)), 64 * 0.0008),
			"64 uraninite should give 0.0512, give " + Radioactivity.of(new ItemStack(ModUranium.URANINITE.get(), 64)));
		h.assertTrue(near(Radioactivity.of(Chemical.RADON.stack(1)), 0.5) && near(Radioactivity.of(
			ModUranium.ACTINIUM_BUTTON.asStack()), 2.0), "a millibucket of radon should give half a dose, an actinium "
				+ "button two");
		h.assertTrue(Radioactivity.of(new ItemStack(Items.STONE)) == 0 && Radioactivity.of(new ItemStack(Items.IRON_INGOT))
			== 0, "stone and iron are not radioactive");
		ItemStack pig = ModUranium.LEAD_PIG.asStack();
		CompoundTag held = new CompoundTag();
		held.put(LeadPigBlockEntity.ITEM, new ItemStack(ModUranium.RADIUM_BEAD.get(), 64).save(new CompoundTag()));
		BlockItem.setBlockEntityData(pig, ModUranium.LEAD_PIG_BE.get(), held);
		double carried = Radioactivity.of(pig);
		h.assertTrue(near(carried, 0.64), "a pig of 64 radium beads should let out 0.64, lets out " + carried);
		h.assertTrue(carried * Radiation.GAIN / (1 - Radiation.FADE) < Radiation.FULL,
			"a pig full of radium carried should never fill its carrier");
		// gen_uranium's tooltips were written for these numbers
		h.assertTrue(Radiation.FULL == 100 && Radiation.SETTLE == 90 && Radiation.GAIN == 1 && Radiation.HURTS == 1,
			"the tooltips' fill times assume radiation fills at 100, settles by half in 90 s and builds a dose a second");
		h.succeed();
	}

	/**
	 * Radiation builds up by the dose a second and settles by half every minute and a half: a radium bead's dose fills
	 * a player in a little over three minutes, and once full they're hurt through any armour; a dose short of 0.767
	 * never fills them.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void radiationBuildsUpSettlesAndHurtsWhenFull(GameTestHelper h) {
		Player player = survivor(h);
		int seconds = 0;
		while (Radiation.builtUp(player) < Radiation.FULL && seconds < 600) {
			Radiation.expose(player, 1.0);
			seconds++;
		}
		h.assertTrue(seconds >= 180 && seconds <= 200, "a dose a second should fill a player in about three minutes, took "
			+ seconds + " s");
		h.assertTrue(player.getHealth() == player.getMaxHealth() - Radiation.HURTS,
			"filling up should hurt half a heart, health " + player.getHealth());
		for (int s = 0; s < 90; s++)
			Radiation.expose(player, 0);
		h.assertTrue(near(Radiation.builtUp(player), Radiation.FULL / 2), "it should settle by half in 90 s, is "
			+ Radiation.builtUp(player));
		Player short_ = survivor(h);
		for (int s = 0; s < 3000; s++)
			Radiation.expose(short_, 0.75);
		h.assertTrue(Radiation.builtUp(short_) < Radiation.FULL && short_.getHealth() == short_.getMaxHealth(),
			"a dose of 0.75 a second should never fill, built up " + Radiation.builtUp(short_));
		h.succeed();
	}

	/**
	 * Each block between cuts it: lead to a fiftieth, water to a quarter, stone by half, wood and glass by a fifth,
	 * and air, a torch or a slab nothing; the source's and the target's own blocks don't count.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void blocksBetweenCutRadiation(GameTestHelper h) {
		Block lead = ForgeRegistries.BLOCKS.getValue(McRemix.asResource("lead_block"));
		Object[][] cases = { { Blocks.AIR, 1.0 }, { lead, 0.02 }, { Blocks.WATER, 0.25 }, { Blocks.STONE, 0.5 },
			{ Blocks.IRON_BLOCK, 0.5 }, { Blocks.OAK_PLANKS, 0.8 }, { Blocks.GLASS, 0.8 }, { Blocks.TORCH, 1.0 } };
		for (int i = 0; i < cases.length; i++) {
			int z = 1 + i;
			h.setBlock(p(4, 3, z), (Block) cases[i][0]);
			Vec3 from = h.absoluteVec(Vec3.atCenterOf(p(1, 3, z))), to = h.absoluteVec(Vec3.atCenterOf(p(7, 3, z)));
			double got = Radiation.from(h.getLevel(), from, to, 1.0), expected = (double) cases[i][1] / 36;
			// taken away again before the water can flow
			h.setBlock(p(4, 3, z), Blocks.AIR);
			h.assertTrue(near(got, expected), cases[i][0] + " should let " + cases[i][1] + " through, lets "
				+ got * 36);
		}
		h.succeed();
	}

	/**
	 * In still cave air, under no sky, within four blocks of uraninite ore with air beside it, radon adds two and a half
	 * times the ore's own activity; under the sky, or once the ore is walled off, it doesn't. Each comparison is made in
	 * one tick, so nothing radioactive in the tests around can come or go between.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void caveAirByBareOreHoldsRadon(GameTestHelper h) {
		Block ore = ForgeRegistries.BLOCKS.getValue(McRemix.asResource("deepslate_uraninite_ore"));
		double activity = Radioactivity.block(ore.defaultBlockState());
		h.setBlock(p(4, 2, 4), ore);
		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> {
				h.assertTrue(activity > 0, "uraninite ore should be radioactive");
				double gone = bareLessWalled(h);
				h.assertTrue(near(gone, activity / 9 / 2), "under the sky, walling the ore off should only halve its rays "
					+ "through the stone: " + gone + " less, not " + activity / 18);
				// a roof over where it's measured: the sky light under it has to go out before it counts as a cave
				h.setBlock(p(4, 5, 7), Blocks.STONE);
			})
			.thenIdle(20)
			.thenExecute(() -> {
				double gone = bareLessWalled(h);
				h.assertTrue(near(gone, activity * Radiation.RADON + activity / 18), "roofed over, walling the ore off "
					+ "should take its radon away too: " + gone + " less, not " + (activity * Radiation.RADON + activity / 18));
			})
			.thenSucceed();
	}

	/** The dose three blocks from the ore with it bare, less the dose with it walled off; it is left bare. */
	private static double bareLessWalled(GameTestHelper h) {
		Vec3 at = h.absoluteVec(Vec3.atCenterOf(p(4, 2, 7)));
		List<BlockPos> sides = List.of(p(4, 3, 4), p(3, 2, 4), p(5, 2, 4), p(4, 2, 3), p(4, 2, 5));
		double bare = Radiation.rateAt(h.getLevel(), at, null);
		for (BlockPos side : sides)
			h.setBlock(side, Blocks.STONE);
		double walled = Radiation.rateAt(h.getLevel(), at, null);
		for (BlockPos side : sides)
			h.setBlock(side, Blocks.AIR);
		return bare - walled;
	}

	// ---------------------------------------------------------------- the counter and the pig

	/**
	 * A counter set down three blocks from a chest with a radium bead in it reads a ninth of a dose more than without,
	 * 10 or more on its dial, and gives its reading as a signal; with the bead taken out it reads what it did before.
	 * Each reading is made in one tick, against what the tests around hold then.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aCounterReadsWhatIsNearAndGivesASignal(GameTestHelper h) {
		BlockPos counterAt = p(4, 2, 2), chestAt = p(4, 2, 5);
		h.setBlock(counterAt, ModUranium.RADIATION_COUNTER.getDefaultState());
		h.setBlock(chestAt, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
		RadiationCounterBlockEntity counter = (RadiationCounterBlockEntity) h.getBlockEntity(counterAt);
		ChestBlockEntity chest = (ChestBlockEntity) h.getBlockEntity(chestAt);
		counter.read(h.getLevel());
		double around = counter.rate();
		int before = h.getBlockState(counterAt).getValue(RadiationCounterBlock.READING);
		chest.setItem(0, ModUranium.RADIUM_BEAD.asStack());
		counter.read(h.getLevel());
		int reading = h.getBlockState(counterAt).getValue(RadiationCounterBlock.READING);
		h.assertTrue(near(counter.rate() - around, 1.0 / 9), "a radium bead three blocks off should add a ninth of a "
			+ "dose, adds " + (counter.rate() - around));
		h.assertTrue(reading >= 10 && reading == CounterDial.reading(CounterDial.clicks(counter.rate(), false)),
			"its needle should stand at 10 or more, where its clicks put it, stands at " + reading);
		h.assertTrue(h.getLevel().getBestNeighborSignal(h.absolutePos(counterAt.east())) == reading,
			"the counter should give its reading as a signal");
		chest.setItem(0, ItemStack.EMPTY);
		counter.read(h.getLevel());
		h.assertTrue(h.getBlockState(counterAt).getValue(RadiationCounterBlock.READING) == before,
			"with the bead gone it should read what it did before, " + before);
		h.succeed();
	}

	/**
	 * A Lead Pig takes what is in hand, a stack, and gives it back to an empty hand; it lets out a hundredth of what
	 * it holds; broken, it comes away with what it holds.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aLeadPigHoldsAStackAndLetsOutAHundredth(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModUranium.LEAD_PIG.getDefaultState());
		TestPlayer player = GT.player(h, p(4, 2, 6));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModUranium.RADIUM_BEAD.get(), 5));
		BlockHitResult hit = new BlockHitResult(h.absoluteVec(Vec3.atCenterOf(at)), Direction.UP, h.absolutePos(at), false);
		h.getBlockState(at).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
		LeadPigBlockEntity pig = (LeadPigBlockEntity) h.getBlockEntity(at);
		h.assertTrue(pig.held().getCount() == 5 && player.getMainHandItem().isEmpty(), "the pig should take the beads");
		double inside = Radiation.holds(pig, new java.util.HashSet<>());
		h.assertTrue(near(inside, 5 * 0.01), "five beads in a pig should let out 0.05, let out " + inside);
		List<ItemStack> drops = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ModUranium.LEAD_PIG.asItem())
			&& near(Radioactivity.of(drops.get(0)), 0.05), "broken, the pig should come away with the beads in it: "
				+ drops);
		h.succeed();
	}

	/**
	 * A Lead Pig (cast as a pig since 0.152.0) is set down with its snout toward whoever set it down, and its outline
	 * turns with it: the snout sticks out past the head on that side and not on the tail's.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aLeadPigFacesWhoeverSetItDown(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		TestPlayer player = GT.player(h, p(4, 2, 6));
		player.setYRot(180); // looking north, at the pig
		ItemStack stack = ModUranium.LEAD_PIG.asStack();
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(h.absoluteVec(Vec3.atBottomCenterOf(at)), Direction.UP,
			h.absolutePos(at.below()), false);
		BlockState placed = ModUranium.LEAD_PIG.get().getStateForPlacement(
			new net.minecraft.world.item.context.BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit));
		h.assertTrue(placed != null && placed.getValue(LeadPigBlock.FACING) == Direction.SOUTH,
			"a pig set down by a player looking north should face south, toward them: " + placed);
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			var shape = ModUranium.LEAD_PIG.getDefaultState().setValue(LeadPigBlock.FACING, facing)
				.getShape(h.getLevel(), h.absolutePos(at));
			Vec3 snout = new Vec3(0.5 + facing.getStepX() * 0.4, 6.5 / 16, 0.5 + facing.getStepZ() * 0.4);
			Vec3 tail = new Vec3(0.5 - facing.getStepX() * 0.47, 6.5 / 16, 0.5 - facing.getStepZ() * 0.47);
			h.assertTrue(contains(shape, snout) && !contains(shape, tail),
				"a pig facing " + facing + " should have its snout on that side and nothing past its tail");
		}
		h.succeed();
	}

	private static boolean contains(net.minecraft.world.phys.shapes.VoxelShape shape, Vec3 p) {
		return shape.toAabbs().stream().anyMatch(b -> b.contains(p));
	}

	/** A survival player, not in the world, whom radiation can hurt. */
	private static Player survivor(GameTestHelper h) {
		return new Player(h.getLevel(), h.absolutePos(p(4, 2, 4)), 0, new GameProfile(UUID.randomUUID(), "irradiated")) {
			@Override
			public boolean isSpectator() {
				return false;
			}

			@Override
			public boolean isCreative() {
				return false;
			}
		};
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) <= 1e-6 + 1e-4 * Math.abs(b);
	}
}
