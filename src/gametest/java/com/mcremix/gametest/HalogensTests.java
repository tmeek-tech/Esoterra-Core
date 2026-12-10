package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.GlassLabTests.amount;
import static com.mcremix.gametest.GlassLabTests.fluids;
import static com.mcremix.gametest.LiquidAirTests.side;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.column.Column;
import com.mcremix.column.ColumnLayout;
import com.mcremix.column.ColumnSectionBlockEntity;
import com.mcremix.fluids.BromineBlock;
import com.mcremix.fluids.BromineCloud;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.heat.HeatLevel;
import com.mcremix.lab.CoilCondenserBlock;
import com.mcremix.lab.DistillingRecipe;
import com.mcremix.lab.RoundFlaskBlockEntity;
import com.mcremix.lab.Sublimation;
import com.mcremix.registry.ModColumn;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModHalogens;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Salts and air (0.123.0), the third stage of collecting every element, on the picks of cards 20, 21 and 31 to 34:
 * chlorine stirred through bittern in a vat frees its bromine into an orange liquor, which a glass still splits at Warm,
 * the spent bittern left still good for magnesium; bromine burns aluminium and nothing else, and spilt it fumes off a
 * heavy choking cloud until none is left; kelp liquor heated with sulfuric acid gives off iodine, kept only by a coil
 * condenser on the basin's side; and the air's krypton and xenon gather at the air column's very bottom as crude
 * krypton, which a second air column splits.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class HalogensTests {

	/**
	 * The recipes, as the stage's routes need them: chlorine through bittern, never through spent bittern; the liquor
	 * split in a still at Warm; spent bittern still bringing down magnesium hydroxide; kelp ash soaked into kelp liquor,
	 * and the liquor heated with sulfuric acid into iodine and sulfur dioxide; liquid air carrying crude krypton, a mB
	 * for every 81.5 buckets (ten times the air's share, card 21), cryogenic, which only an air column splits.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theSaltsAndAirRoutesAreInPlace(GameTestHelper h) {
		var chlorinated = (ProcessingRecipe<?>) ours(h, "vat_mixing/bromine_liquor");
		h.assertTrue(takes(chlorinated, Chemical.BITTERN.stack(500)) && takes(chlorinated, Chemical.CHLORINE.stack(25))
			&& gives(chlorinated, Chemical.BROMINE_LIQUOR, 500), "chlorine through bittern should give bromine liquor");
		h.assertFalse(takes(chlorinated, Chemical.SPENT_BITTERN.stack(500)), "spent bittern has no bromine left to give");
		DistillingRecipe liquor = DistillingRecipe.find(h.getLevel(), Chemical.BROMINE_LIQUOR.stack(1000)).orElseThrow();
		h.assertTrue(liquor.heat() == HeatLevel.WARM && !liquor.airColumn() && liquor.cuts().size() == 1
			&& holds(liquor.cuts().get(0), Chemical.BROMINE, 50) && holds(liquor.residue(), Chemical.SPENT_BITTERN, 950)
			&& liquor.boilingPoint(0) == 59, "a still at Warm should draw 50 mB of bromine off a bucket of liquor");
		BasinRecipe magnesia = mixing(h, "magnesium_hydroxide");
		h.assertTrue(takes(magnesia, Chemical.BITTERN.stack(100)) && takes(magnesia, Chemical.SPENT_BITTERN.stack(100)),
			"bittern should bring down magnesium hydroxide with its bromine gone as well as with it");
		BasinRecipe soaked = mixing(h, "kelp_liquor");
		h.assertTrue(takes(soaked, ModItems.KELP_ASH.get()) && takes(soaked, new FluidStack(Fluids.WATER, 250))
			&& gives(soaked, Chemical.KELP_LIQUOR, 250) && soaked.getRequiredHeat() == HeatCondition.NONE,
			"kelp ash soaked in water should give kelp liquor");
		BasinRecipe iodine = mixing(h, "iodine");
		h.assertTrue(takes(iodine, Chemical.KELP_LIQUOR.stack(500)) && takes(iodine, Chemical.SULFURIC_ACID.stack(50))
			&& gives(iodine, ModHalogens.IODINE.get()) && gives(iodine, Chemical.SULFUR_DIOXIDE, 25)
			&& iodine.getRequiredHeat() == HeatCondition.HEATED,
			"kelp liquor heated with sulfuric acid should give iodine and sulfur dioxide");
		h.assertTrue(Sublimation.sublimes(new ItemStack(ModHalogens.IODINE.get()))
			&& !Sublimation.sublimes(new ItemStack(ModItems.SALT.get())), "iodine sublimes, salt doesn't");
		DistillingRecipe air = LiquidAirTests.liquidAir(h);
		h.assertTrue(air.heavy() == Chemical.CRUDE_KRYPTON.fluid() && air.heavyEvery() == 81500,
			"liquid air should carry crude krypton, a mB for every 81.5 buckets, not " + air.heavy() + " every "
				+ air.heavyEvery());
		h.assertTrue(FluidHeat.cryogenic(Chemical.CRUDE_KRYPTON.fluid()), "crude krypton is cryogenic");
		h.assertTrue(DistillingRecipe.find(h.getLevel(), Chemical.CRUDE_KRYPTON.stack(1000)).isEmpty(),
			"only an air column should split crude krypton");
		DistillingRecipe crude = DistillingRecipe.find(h.getLevel(), Chemical.CRUDE_KRYPTON.stack(1000), true)
			.orElseThrow();
		h.assertTrue(crude.cuts().size() == 1 && holds(crude.cuts().get(0), Chemical.KRYPTON, 929)
			&& holds(crude.residue(), Chemical.XENON, 71), "crude krypton should split 929 to 71 into krypton and xenon");
		h.assertTrue(Chemical.isGas(Chemical.KRYPTON.stack(1)) && Chemical.isGas(Chemical.XENON.stack(1)),
			"krypton and xenon are gases");
		h.succeed();
	}

	// ---------------------------------------------------------------- bromine

	/** Chlorine stirred through a bucket of bittern in a vat takes the bromide's place, two batches of orange liquor. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void chlorineThroughBitternGivesBromineLiquor(GameTestHelper h) {
		BlockPos tank = p(6, 3, 4);
		ElectrolysisTests.smallVat(h, tank.below());
		VatTests.mixer(h, tank, 128);
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(ElectrolysisTests.vat(h, tank) != null, "the vat should form"))
			.thenExecute(() -> {
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				pipes.fill(Chemical.BITTERN.stack(1000), FluidAction.EXECUTE);
				pipes.fill(Chemical.CHLORINE.stack(100), FluidAction.EXECUTE);
			})
			.thenWaitUntil(() -> {
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				h.assertTrue(amount(pipes, Chemical.BROMINE_LIQUOR) == 1000, "two batches should make a bucket of "
					+ "bromine liquor, there is " + amount(pipes, Chemical.BROMINE_LIQUOR));
			})
			.thenExecute(() -> {
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				h.assertTrue(amount(pipes, Chemical.BITTERN) == 0 && amount(pipes, Chemical.CHLORINE) == 50,
					"the bittern should be used up and 50 mB of chlorine left, there is " + amount(pipes, Chemical.BITTERN)
						+ " and " + amount(pipes, Chemical.CHLORINE));
				h.assertFalse(ElectrolysisTests.anyChlorine(h), "no chlorine should get out of the vat");
			})
			.thenSucceed();
	}

	/**
	 * A still on a campfire, Warm, brings bromine over first out of a bucket of its liquor, 50 mB into the receiver, and
	 * leaves 950 of spent bittern in the flask.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void aStillDrawsBromineOffItsLiquor(GameTestHelper h) {
		BlockPos flask = p(4, 3, 4);
		RoundFlaskBlockEntity still = GlassLabTests.still(h, flask, 0);
		h.assertTrue(still.handler().fill(Chemical.BROMINE_LIQUOR.stack(1000), FluidAction.EXECUTE) == 1000,
			"the flask should take a bucket of bromine liquor");
		h.succeedWhen(() -> {
			FluidStack bromine = GlassLabTests.cow(h, GlassLabTests.receiverOf(flask, 0)).flask(0).getFluid();
			h.assertTrue(holds(bromine, Chemical.BROMINE, 50), "the receiver should hold 50 mB of bromine, holds "
				+ of(bromine));
			h.assertTrue(holds(still.output(0), Chemical.SPENT_BITTERN, 950), "950 mB of spent bittern should be left, "
				+ "the flask holds " + of(still.output(0)));
		});
	}

	/**
	 * Bromine sets aluminium alight (card 32's pick): an aluminium tank of it glows and burns through, running as rough
	 * aluminium, and its bromine spills where it stood and fumes; steel and copper tanks hold it. Aluminium pipes and
	 * pumps burn too, and no other metal's do; the liquor it comes out of, and the spent bittern, burn nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void bromineBurnsAluminiumAndNothingElse(GameTestHelper h) {
		Block aluminium = FluidPartTests.tank(FluidPartMaterial.ALUMINIUM), steel = FluidPartTests.tank(
			FluidPartMaterial.STEEL), copper = AllBlocks.FLUID_TANK.get();
		Chemical bromine = Chemical.BROMINE;
		BlockPos[] at = FluidPartTests.twoTanks(h, aluminium, bromine.fluid(), steel, bromine.fluid());
		BlockPos copperAt = p(11, 2, 3);
		h.setBlock(copperAt, copper);
		FluidPartTests.fill(h, copperAt, bromine.fluid(), 4000);
		h.assertTrue(FluidHeat.attacks(FluidPartTests.pipe(FluidPartMaterial.ALUMINIUM).defaultBlockState(), bromine.fluid())
			&& FluidHeat.attacks(FluidPartTests.pump(FluidPartMaterial.ALUMINIUM).defaultBlockState(), bromine.fluid())
			&& FluidHeat.attacks(aluminium.defaultBlockState(), ModFluids.chemical(bromine).flowing().get()),
			"bromine should set aluminium pipes, pumps and tanks alight, flowing or still");
		for (FluidPartMaterial metal : new FluidPartMaterial[] { FluidPartMaterial.IRON, FluidPartMaterial.STEEL })
			h.assertFalse(FluidHeat.attacks(FluidPartTests.pipe(metal).defaultBlockState(), bromine.fluid())
				|| FluidHeat.attacks(FluidPartTests.pump(metal).defaultBlockState(), bromine.fluid()),
				metal + " pipes and pumps should hold bromine");
		h.assertFalse(FluidHeat.attacks(AllBlocks.FLUID_PIPE.getDefaultState(), bromine.fluid())
			|| FluidHeat.attacks(AllBlocks.MECHANICAL_PUMP.getDefaultState(), bromine.fluid())
			|| FluidHeat.attacks(copper.defaultBlockState(), bromine.fluid()), "copper should hold bromine");
		h.assertFalse(FluidHeat.attacks(aluminium.defaultBlockState(), Chemical.BROMINE_LIQUOR.fluid())
			|| FluidHeat.attacks(aluminium.defaultBlockState(), Chemical.SPENT_BITTERN.fluid()),
			"the liquor and the spent bittern should burn nothing");
		h.runAtTickTime(80, () -> GT.assertIs(h, at[0], aluminium));
		h.runAtTickTime(200, () -> {
			GT.assertNotIs(h, at[0], aluminium);
			h.assertTrue(FluidPartTests.roughAluminiumNear(h, at[0]), "the tank should run as rough aluminium");
			h.assertTrue(h.getBlockState(at[0]).getFluidState().getType().isSame(bromine.fluid()),
				"its bromine should spill where the tank stood");
			h.assertTrue(!h.getLevel().getEntitiesOfClass(BromineCloud.class, new AABB(h.absolutePos(at[0])).inflate(4))
				.isEmpty(), "the spilt bromine should be fuming");
			GT.assertIs(h, at[1], steel);
			GT.assertIs(h, copperAt, copper);
			h.assertTrue(holds(FluidPartTests.tankAt(h, at[1]).getTankInventory().getFluid(), bromine, 4000)
				&& holds(FluidPartTests.tankAt(h, copperAt).getTankInventory().getFluid(), bromine, 4000),
				"the steel and copper tanks should keep their bromine");
			h.succeed();
		});
	}

	/**
	 * Bromine poured out (card 33's pick) runs as wide as water and fumes off a red-brown cloud every second, heavy, so
	 * it lies over the spill, and choking, as chlorine is: a pig standing in it is hurt by bromine. The spill makes one
	 * cloud, over where it was poured, which the bromine running off thickens past what the poured block alone would
	 * make; a cloud let go higher up sinks to the ground. In a little over a quarter of a minute the bromine has all
	 * fumed away, and none is left on the ground.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void spiltBromineFumesAwayInAChokingCloud(GameTestHelper h) {
		BlockPos at = p(8, 2, 8), high = p(14, 6, 1);
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, at);
		h.setBlock(at, ModFluids.chemical(Chemical.BROMINE).block().getDefaultState());
		BromineCloud.release((ServerLevel) h.getLevel(), h.absoluteVec(Vec3.atBottomCenterOf(high)), 500);
		h.runAtTickTime(80, () -> {
			List<BromineCloud> clouds = spill(h, at);
			h.assertTrue(clouds.size() == 1, "the spill should fume into one cloud, there are " + clouds.size());
			h.assertTrue(clouds.get(0).getY() < h.absolutePos(at).getY() + 1, "the cloud should lie low over the spill");
			DamageSource last = pig.getLastDamageSource();
			h.assertTrue(pig.getHealth() < pig.getMaxHealth() && last != null && last.is(BromineCloud.BROMINE),
				"the pig should be choking on the bromine, it has " + pig.getHealth() + " health");
			List<BromineCloud> fallen = h.getLevel().getEntitiesOfClass(BromineCloud.class,
				new AABB(h.absolutePos(high)).inflate(1, 6, 1));
			h.assertTrue(fallen.size() == 1 && fallen.get(0).getY() < h.absolutePos(high).getY() - 3,
				"a cloud let go higher up should sink to the ground");
		});
		h.runAtTickTime(BromineBlock.FUMES * BromineBlock.FUME_EVERY - 60, () -> {
			h.assertTrue(h.getBlockState(at).getFluidState().isSource(), "the bromine should still be fuming off");
			List<BromineCloud> clouds = spill(h, at);
			// the poured block alone would have made a cloud about a block across by now
			h.assertTrue(clouds.size() == 1 && clouds.get(0).radius() > 1.5f, "the bromine running off should thicken "
				+ "the cloud, it reaches " + (clouds.isEmpty() ? 0 : clouds.get(0).radius()) + " blocks");
		});
		h.succeedWhen(() -> {
			h.assertTrue(h.getTick() > BromineBlock.FUMES * BromineBlock.FUME_EVERY, "waiting");
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 0, 7)))
				h.assertTrue(h.getBlockState(pos).getFluidState().isEmpty(), "waiting for the bromine to fume away");
		});
	}

	/** The bromine clouds over a spill at {@code at}. */
	static List<BromineCloud> spill(GameTestHelper h, BlockPos at) {
		return h.getLevel().getEntitiesOfClass(BromineCloud.class, new AABB(h.absolutePos(at)).inflate(5));
	}

	// ---------------------------------------------------------------- iodine

	/**
	 * Three heated basins mixing a bucket of kelp liquor with sulfuric acid, two batches each (card 34's pick): the
	 * bare one's iodine drifts off as violet vapour and is lost, and so is the one's whose coil condenser has no water;
	 * the one with water through its condenser keeps both crystals, and its condenser's water comes out warm, 25 mB a
	 * crystal.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void iodineIsKeptOnlyByACondenser(GameTestHelper h) {
		BlockPos bare = p(2, 3, 4), dry = p(7, 3, 4), cooled = p(12, 3, 4);
		IFluidHandler[] tanks = new IFluidHandler[3];
		int i = 0;
		for (BlockPos basin : new BlockPos[] { bare, dry, cooled }) {
			KilnTests.fedBurner(h, basin.below(), new ItemStack(Items.COAL));
			tanks[i++] = CoolingTests.mixingBasin(h, basin, Chemical.KELP_LIQUOR.stack(1000),
				Chemical.SULFURIC_ACID.stack(100));
		}
		GlassLabTests.condenser(h, dry.west(), Direction.EAST, CoilCondenserBlock.Shape.BASIN, FluidStack.EMPTY);
		GlassLabTests.condenser(h, cooled.west(), Direction.EAST, CoilCondenserBlock.Shape.BASIN,
			new FluidStack(Fluids.WATER, 1000));
		h.succeedWhen(() -> {
			for (IFluidHandler basin : tanks)
				h.assertTrue(amount(basin, Chemical.KELP_LIQUOR) == 0 && amount(basin, Chemical.SULFURIC_ACID) == 0,
					"waiting for every basin to run both batches: " + amount(basin, Chemical.KELP_LIQUOR) + " mB left");
			h.assertTrue(iodine(h, bare) == 0, "the bare basin's iodine should drift off, it has " + iodine(h, bare));
			h.assertTrue(iodine(h, dry) == 0, "a condenser with no water should catch none, the basin has "
				+ iodine(h, dry));
			h.assertTrue(iodine(h, cooled) == 2, "the condenser should catch both crystals, the basin has "
				+ iodine(h, cooled));
			int warmed = amount(fluids(h.getBlockEntity(cooled.west()), null), Chemical.WARM_WATER);
			h.assertTrue(warmed == 50, "the condenser should warm 50 mB of its water, warmed " + warmed);
		});
	}

	static int iodine(GameTestHelper h, BlockPos basin) {
		return KilnBasinTests.count(((BasinBlockEntity) h.getBlockEntity(basin)).getOutputInventory(),
			ModHalogens.IODINE.get());
	}

	// ---------------------------------------------------------------- krypton and xenon

	/**
	 * The air's krypton and xenon, too little for a cut and boiling well above oxygen, gather at the air column's very
	 * bottom as crude krypton, a mB for every 81.5 buckets of liquid air split; only a pipe on the bottom face of its
	 * bottom section draws it off, and that face takes nothing in. A steel column's bottom face has nothing for a pipe
	 * to join, as before.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 120)
	public static void crudeKryptonGathersAtTheVeryBottomOfAnAirColumn(GameTestHelper h) {
		BlockPos base = p(4, 2, 4);
		ColumnSectionBlockEntity column = LiquidAirTests.airColumn(h, base, 1, 7);
		fluids(column, Direction.NORTH).fill(Chemical.LIQUID_AIR.stack(1000), FluidAction.EXECUTE);
		BlockPos steel = p(11, 2, 4);
		h.setBlock(steel, ModColumn.COLUMN_SECTION.getDefaultState());
		h.assertFalse(ColumnTests.section(h, steel).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN)
			.isPresent(), "a steel column's bottom face should have nothing for a pipe to join");
		h.runAtTickTime(20, () -> {
			// as if all but 10 mB of 81.5 buckets had been split already
			CompoundTag tag = column.saveWithoutMetadata();
			tag.getCompound("Column").putLong("HeavyOwed", 81490);
			column.load(tag);
		});
		h.runAtTickTime(40, () -> {
			Column c = column.column();
			h.assertTrue(holds(c.heavy(), Chemical.CRUDE_KRYPTON, 1), "1 mB of crude krypton should have gathered at the "
				+ "bottom, has " + of(c.heavy()));
			IFluidHandler bottom = side(ColumnTests.section(h, base), Direction.DOWN);
			h.assertTrue(bottom.fill(Chemical.CRUDE_KRYPTON.stack(10), FluidAction.SIMULATE) == 0
				&& bottom.fill(Chemical.LIQUID_AIR.stack(10), FluidAction.SIMULATE) == 0, "its bottom should take nothing in");
			h.assertTrue(side(ColumnTests.section(h, base.above()), Direction.DOWN).drain(10, FluidAction.SIMULATE).isEmpty(),
				"a section above the bottom should give nothing through its bottom face");
			h.assertTrue(fluids(column, Direction.NORTH).drain(Chemical.CRUDE_KRYPTON.stack(10), FluidAction.SIMULATE)
				.isEmpty(), "a pipe on the bottom section's side should draw its oxygen, never the krypton");
			h.assertTrue(holds(bottom.drain(10, FluidAction.EXECUTE), Chemical.CRUDE_KRYPTON, 1),
				"a pipe on its bottom face should draw the crude krypton");
			h.assertTrue(c.heavy().isEmpty(), "and leave none behind");
			h.succeed();
		});
	}

	/**
	 * An air column two high, all crude krypton needs, boils a bucket of it into 929 mB of krypton in its top section and
	 * 71 of xenon in its bottom, nothing lost.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void anAirColumnSplitsCrudeKryptonIntoKryptonAndXenon(GameTestHelper h) {
		BlockPos base = p(4, 2, 4);
		DistillingRecipe recipe = DistillingRecipe.find(h.getLevel(), Chemical.CRUDE_KRYPTON.stack(1000), true)
			.orElseThrow();
		h.assertTrue(ColumnLayout.needed(recipe, 0) == 2, "it should need two sections, not "
			+ ColumnLayout.needed(recipe, 0));
		ColumnSectionBlockEntity column = LiquidAirTests.airColumn(h, base, 1, 2);
		h.assertTrue(fluids(column, Direction.NORTH).fill(Chemical.CRUDE_KRYPTON.stack(1000), FluidAction.EXECUTE) == 1000,
			"its bottom section should take a bucket of crude krypton");
		h.succeedWhen(() -> {
			Column c = column.column();
			h.assertTrue(c.feed().isEmpty(), "waiting for the crude krypton to boil: " + c.feed().getFluidAmount()
				+ " mB left");
			h.assertTrue(holds(c.section(1).getFluid(), Chemical.KRYPTON, 929), "the top should hold 929 mB of krypton, "
				+ "holds " + of(c.section(1).getFluid()));
			h.assertTrue(holds(c.section(0).getFluid(), Chemical.XENON, 71), "the bottom should hold 71 mB of xenon, "
				+ "holds " + of(c.section(0).getFluid()));
		});
	}
}
