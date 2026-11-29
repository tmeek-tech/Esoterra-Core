package com.mcremix.gametest;

import static com.mcremix.gametest.ElectrolysisTests.amount;
import static com.mcremix.gametest.ElectrolysisTests.basin;
import static com.mcremix.gametest.ElectrolysisTests.fluids;
import static com.mcremix.gametest.ElectrolysisTests.smallVat;
import static com.mcremix.gametest.ElectrolysisTests.vat;
import static com.mcremix.gametest.GT.p;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.EthyleneCloud;
import com.mcremix.fluids.GasCloud;
import com.mcremix.fluids.HydrogenChlorideMist;
import com.mcremix.fluids.VinylChlorideHaze;
import com.mcremix.kinetics.KineticFamilies;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * Stage 4's chemistry: sugar fermenting into ethanol, in a basin or a vat left to stand, and what ethylene, vinyl
 * chloride and hydrogen chloride do let loose.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PlasticsTests {
	static FluidStack water(int amount) {
		return new FluidStack(Fluids.WATER, amount);
	}

	/**
	 * Two sugar in a bucket of water in a basin left alone ferment into a bucket of wash in 30 seconds, the CO2 going off
	 * into the air (0.31.0). Under a mixer, the same basin keeps its sugar and water.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 800)
	public static void sugarFermentsInABasinLeftAlone(GameTestHelper h) {
		BasinBlockEntity alone = basin(h, p(2, 2, 4), water(1000));
		BasinBlockEntity stirred = basin(h, p(8, 2, 4), water(1000));
		h.setBlock(p(8, 4, 4), AllBlocks.MECHANICAL_MIXER.getDefaultState());
		for (BasinBlockEntity basin : new BasinBlockEntity[] { alone, stirred })
			basin.getInputInventory().insertItem(0, new ItemStack(Items.SUGAR, 2), false);
		h.runAtTickTime(500, () -> h.assertTrue(amount(fluids(alone), Chemical.WASH) == 0,
			"sugar should take 30 seconds to ferment, not 25"));
		h.runAtTickTime(700, () -> {
			h.assertTrue(amount(fluids(alone), Chemical.WASH) == 1000,
				"two sugar in a bucket of water should ferment into a bucket of wash, made "
					+ amount(fluids(alone), Chemical.WASH));
			h.assertTrue(amount(fluids(alone), Chemical.CARBON_DIOXIDE) == 0, "an open basin should let its CO2 go");
			h.assertTrue(amount(fluids(alone), water(1)) == 0, "the water should be used up");
			h.assertTrue(alone.getInputInventory().getStackInSlot(0).isEmpty(), "the sugar should be used up");
			h.assertTrue(amount(fluids(stirred), water(1)) == 1000 && stirred.getInputInventory().getStackInSlot(0)
				.getCount() == 2, "a basin under a mixer should keep its sugar and water");
			h.succeed();
		});
	}

	/**
	 * Four buckets of water and ten sugar in a two-tank vat ferment as four batches at once, one for every bucket, into
	 * four buckets of wash (all a two-tank vat holds of what it makes), using eight of the sugar, and the vat keeps their
	 * CO2. Its pipes can draw the wash off, but not the sugar it could still ferment.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 800)
	public static void aVatFermentsABatchForEveryBucket(GameTestHelper h) {
		BlockPos tank = p(4, 3, 4);
		smallVat(h, tank.below());
		h.setBlock(tank.above(), AllBlocks.FLUID_TANK.getDefaultState());
		long[] started = { 0 };
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(vat(h, tank) != null, "the vat should form"))
			.thenExecute(() -> {
				fluids(h.getBlockEntity(tank)).fill(water(4000), FluidAction.EXECUTE);
				IItemHandler slots = h.getBlockEntity(tank).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
					.orElseThrow(IllegalStateException::new);
				ItemStack left = new ItemStack(Items.SUGAR, 10);
				for (int slot = 0; slot < slots.getSlots() && !left.isEmpty(); slot++)
					left = slots.insertItem(slot, left, false);
				h.assertTrue(left.isEmpty(), "a funnel should put ten sugar into the vat");
				started[0] = h.getTick();
			})
			.thenWaitUntil(() -> h.assertTrue(amount(fluids(h.getBlockEntity(tank)), Chemical.WASH) == 4000,
				"four batches should ferment at once into 4000 mB of wash, made "
					+ amount(fluids(h.getBlockEntity(tank)), Chemical.WASH)))
			.thenExecute(() -> {
				h.assertTrue(h.getTick() - started[0] < 700, "the four batches should ferment together, in one 30 seconds");
				IFluidHandler pipes = fluids(h.getBlockEntity(tank));
				h.assertTrue(amount(pipes, water(1)) == 0, "the four batches should take all 4000 mB of water");
				h.assertTrue(amount(pipes, Chemical.CARBON_DIOXIDE) == 200, "the vat should keep the batches' 200 mB of CO2");
				int sugar = 0;
				IItemHandler slots = h.getBlockEntity(tank).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
					.orElseThrow(IllegalStateException::new);
				for (int slot = 0; slot < slots.getSlots(); slot++)
					sugar += slots.getStackInSlot(slot).is(Items.SUGAR) ? slots.getStackInSlot(slot).getCount() : 0;
				h.assertTrue(sugar == 2, "four batches should use eight sugar and leave two, left " + sugar);
				for (int slot = 0; slot < slots.getSlots(); slot++)
					h.assertTrue(slots.extractItem(slot, 64, true).isEmpty(),
						"a funnel should not take out the sugar the vat could still ferment");
				FluidStack drawn = pipes.drain(Chemical.WASH.stack(4000), FluidAction.EXECUTE);
				h.assertTrue(drawn.getAmount() == 4000, "the pipes should draw off the wash, drew " + drawn.getAmount());
			})
			.thenSucceed();
	}

	static void letLoose(GameTestHelper h, BlockPos at, Chemical gas, int amount) {
		Gases.escape((ServerLevel) h.getLevel(), h.absoluteVec(Vec3.atBottomCenterOf(at)), List.of(gas.stack(amount)));
	}

	/**
	 * Saves the cloud of {@code kind} over {@code at} and loads it again in its place, as its chunk going and coming
	 * back does: the copy is a new cloud, with only what was saved.
	 */
	static void reload(GameTestHelper h, Class<? extends GasCloud> kind, BlockPos at) {
		List<? extends GasCloud> clouds = h.getLevel().getEntitiesOfClass(kind, new AABB(h.absolutePos(at)).inflate(4));
		h.assertTrue(clouds.size() == 1, "there should be one cloud to reload, there are " + clouds.size());
		GasCloud cloud = clouds.get(0);
		CompoundTag saved = cloud.saveWithoutId(new CompoundTag());
		cloud.discard();
		Entity copy = cloud.getType().create(h.getLevel());
		copy.load(saved);
		h.assertTrue(h.getLevel().addFreshEntity(copy), "the reloaded cloud should go back in");
	}

	static int age(GameTestHelper h, BlockPos wheat) {
		return h.getBlockState(wheat).getValue(CropBlock.AGE);
	}

	/**
	 * A bucket of ethylene let loose over a wheat field grows the wheat under it one stage, and only one however long it
	 * hangs there, saved and loaded again with its chunk too, and is gone in five seconds. Wheat out of its reach doesn't
	 * grow.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void ethyleneRipensCropsOnceACloud(GameTestHelper h) {
		BlockPos under = p(6, 3, 8), beside = p(7, 3, 8), far = p(13, 3, 8);
		for (BlockPos wheat : new BlockPos[] { under, beside, far }) {
			h.setBlock(wheat.below(), Blocks.FARMLAND);
			h.setBlock(wheat, Blocks.WHEAT);
		}
		letLoose(h, under, Chemical.ETHYLENE, 1000);
		h.runAtTickTime(30, () -> {
			h.assertTrue(age(h, under) == 1 && age(h, beside) == 1, "the wheat under the cloud should grow a stage");
			h.assertTrue(age(h, far) == 0, "wheat out of its reach should not grow");
			reload(h, EthyleneCloud.class, under);
		});
		h.runAtTickTime(90, () -> h.assertTrue(age(h, under) == 1 && age(h, beside) == 1,
			"each crop should grow only once for each cloud"));
		h.runAtTickTime(110, () -> {
			AABB area = new AABB(h.absolutePos(under)).inflate(4);
			h.assertTrue(h.getLevel().getEntitiesOfClass(EthyleneCloud.class, area).isEmpty(),
				"a bucket's worth should be gone in " + EthyleneCloud.TICKS_PER_BUCKET + " ticks");
			h.succeed();
		});
	}

	/** Vinyl chloride let loose makes a pig in it dizzy without hurting it; a husk, which doesn't breathe, is fine. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void vinylChlorideMakesYouDizzy(GameTestHelper h) {
		BlockPos centre = p(6, 2, 8);
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, centre.west());
		Mob husk = h.spawnWithNoFreeWill(EntityType.HUSK, centre.north());
		letLoose(h, centre, Chemical.VINYL_CHLORIDE, 1000);
		h.runAtTickTime(50, () -> {
			h.assertTrue(pig.hasEffect(MobEffects.CONFUSION), "the pig should be dizzy");
			h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the haze shouldn't hurt it");
			h.assertTrue(!husk.hasEffect(MobEffects.CONFUSION), "the husk doesn't breathe");
			h.assertTrue(!h.getLevel().getEntitiesOfClass(VinylChlorideHaze.class,
				new AABB(h.absolutePos(centre)).inflate(4)).isEmpty(), "the haze should still be hanging there");
			h.succeed();
		});
	}

	/**
	 * A bucket of hydrogen chloride let loose over metal rusts the iron shaft and weathers the copper under it a stage,
	 * once for the mist however long it hangs there, saved and loaded again with its chunk too. Waxed copper under it, and
	 * copper out of its reach, stay as they are.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void hydrogenChlorideMistRustsMetalOnce(GameTestHelper h) {
		BlockPos copper = p(6, 2, 8), shaft = p(7, 2, 8), waxed = p(6, 2, 9), far = p(13, 2, 8);
		h.setBlock(copper, Blocks.COPPER_BLOCK);
		h.setBlock(shaft, KineticFamilies.get("iron_shaft").get());
		h.setBlock(waxed, Blocks.WAXED_COPPER_BLOCK);
		h.setBlock(far, Blocks.COPPER_BLOCK);
		letLoose(h, copper.above(), Chemical.HYDROGEN_CHLORIDE, 1000);
		h.runAtTickTime(30, () -> {
			GT.assertIs(h, copper, Blocks.EXPOSED_COPPER);
			GT.assertIs(h, shaft, KineticFamilies.get("exposed_iron_shaft").get());
			GT.assertIs(h, waxed, Blocks.WAXED_COPPER_BLOCK);
			GT.assertIs(h, far, Blocks.COPPER_BLOCK);
			reload(h, HydrogenChlorideMist.class, copper.above());
		});
		h.runAtTickTime(90, () -> {
			GT.assertIs(h, copper, Blocks.EXPOSED_COPPER);
			GT.assertIs(h, shaft, KineticFamilies.get("exposed_iron_shaft").get());
			h.assertFalse(h.getLevel().getEntitiesOfClass(HydrogenChlorideMist.class,
				new AABB(h.absolutePos(copper)).inflate(4)).isEmpty(), "the mist should still be hanging there");
			h.succeed();
		});
	}
}
