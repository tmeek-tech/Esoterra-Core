package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.GlassLabTests.fluids;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.column.SteelCondenserBlockEntity;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.crucible.CrucibleRecipes;
import com.mcremix.cupel.CupelBlock;
import com.mcremix.cupel.CupelBlockEntity;
import com.mcremix.fluids.ArsenicFumeCloud;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MercuryVapourCloud;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModOres;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * The old metals (0.121.0), the first stage of collecting every element, on the picks of cards 17 to 23: silver parted
 * from lead in a Cupel on Searing heat, mercury roasted out of cinnabar and cooled in a steel condenser, arsenic's fumes
 * settling there as white arsenic, antimony freed from stibnite by iron in a crucible, and bismuth set slowly into a
 * crystal in a basin; the poison clouds what escapes makes, and the gangue the ores give up.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class OldMetalsTests {

	static CupelBlockEntity cupel(GameTestHelper h, BlockPos rel) {
		h.setBlock(rel, ModOldMetals.CUPEL.getDefaultState());
		return (CupelBlockEntity) h.getBlockEntity(rel);
	}

	static int soak(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).getValue(CupelBlock.SOAK);
	}

	static int count(List<ItemStack> drops, Item item) {
		return drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * A cupel on Searing heat soaks the lead poured into it away, an ingot's worth in ten seconds, and leaves a silver
	 * nugget in its bead for every ingot, staining as it goes; when the last of the lead goes the bead is bare and an
	 * empty hand takes it. It takes only lead, four ingots at once, from above or a side but not from below, and a
	 * campfire (Warm) under one does nothing to its lead.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void aCupelOnSearingHeatSoaksLeadIntoASilverBead(GameTestHelper h) {
		BlockPos fire = p(3, 2, 3), hot = fire.above(), warmFire = p(9, 2, 3), warm = warmFire.above();
		CrucibleTests.searing(h, fire);
		h.setBlock(warmFire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		CupelBlockEntity cupel = cupel(h, hot), cold = cupel(h, warm);
		IFluidHandler top = fluids(cupel, Direction.UP);
		h.assertTrue(top.fill(MoltenMetal.TIN.stack(90), FluidAction.SIMULATE) == 0
			&& top.fill(MoltenMetal.SILVER.stack(90), FluidAction.SIMULATE) == 0, "a cupel should take only lead");
		h.assertTrue(top.fill(MoltenMetal.LEAD.stack(1000), FluidAction.SIMULATE) == CupelBlockEntity.CAPACITY,
			"a cupel should hold four ingots of lead at once");
		h.assertFalse(cupel.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).isPresent(),
			"nothing goes into a cupel from below");
		h.assertTrue(top.fill(MoltenMetal.LEAD.stack(180), FluidAction.EXECUTE) == 180, "180 mB of lead should go in");
		h.assertTrue(fluids(cold, Direction.NORTH).fill(MoltenMetal.LEAD.stack(90), FluidAction.EXECUTE) == 90,
			"lead should go in from a side");
		// 180 mB soaks away in 400 ticks at Searing
		h.runAtTickTime(200, () -> h.assertTrue(cupel.lead() > 60 && cupel.lead() < 120 && !cupel.beadReady()
			&& soak(h, hot) == 1, "halfway, about half the lead should be left, the bead under it, the cupel stained; "
				+ cupel.lead() + " mB left"));
		h.runAtTickTime(440, () -> {
			h.assertTrue(cupel.lead() == 0 && cupel.soaked() == 180 && cupel.bead() == 2 && cupel.beadReady(),
				"two ingots of lead should leave a bead of two silver nuggets, have " + cupel.lead() + " mB of lead, "
					+ cupel.soaked() + " soaked and a bead of " + cupel.bead());
			h.assertTrue(cold.lead() == 90 && cold.soaked() == 0 && cold.bead() == 0,
				"a campfire is too cool for a cupel: its lead should sit there, " + cold.lead() + " mB");
			h.assertTrue(cupel.saveWithoutMetadata().getBoolean("Flashed") && !cold.saveWithoutMetadata().getBoolean("Flashed"),
				"the bead should flash as the last of the lead goes, and the cold cupel's never");
			var player = GT.player(h, p(3, 2, 5));
			GT.click(h, player, hot, Direction.UP, 0, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModOldMetals.SILVER_NUGGET.get()) == 2 && cupel.bead() == 0,
				"an empty hand should take the bead, two silver nuggets; has "
					+ GT.count(player, ModOldMetals.SILVER_NUGGET.get()));
			h.succeed();
		});
	}

	/**
	 * Blazing soaks twice as fast. A cupel that has soaked up sixteen ingots of lead is spent: it takes no more, wears
	 * its last stain and breaks into a spent cupel and its bead, which a funnel could have taken; a fresh one breaks into
	 * itself. Bones fire Hot into bone ash, four press into a cupel, and a spent one crushes into two, not the lead.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aCupelIsSpentAfterSixteenIngots(GameTestHelper h) {
		BlockPos burner = p(3, 2, 3), at = burner.above();
		CrucibleTests.blazing(h, burner);
		CupelBlockEntity cupel = cupel(h, at);
		CompoundTag tag = cupel.saveWithoutMetadata();
		tag.putInt("Soaked", CupelBlockEntity.LIFE - MoltenMetal.INGOT);
		cupel.load(tag);
		h.assertTrue(fluids(cupel, Direction.UP).fill(MoltenMetal.LEAD.stack(360), FluidAction.EXECUTE) == MoltenMetal.INGOT,
			"with an ingot's worth of life left, a cupel should take one ingot of lead");
		BlockPos fresh = p(8, 2, 3);
		cupel(h, fresh);
		List<ItemStack> drops = GT.breakWith(h, fresh, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ModOldMetals.CUPEL.asItem()),
			"a fresh cupel should break into itself, not " + drops);
		TinLeadTests.fires(h, Items.BONE, ModOldMetals.BONE_ASH.get(), HeatLevel.HOT, false);
		ItemStack ash = ModOldMetals.BONE_ASH.asStack();
		h.assertTrue(GT.craftInInventory(h, ash.getItem(), ash.getItem(), ash.getItem(), ash.getItem())
			.is(ModOldMetals.CUPEL.asItem()), "four bone ash should press into a cupel");
		Recipe<?> crushing = ours(h, "crushing/spent_cupel");
		h.assertTrue(crushing instanceof ProcessingRecipe<?> p && p.getRollableResults().size() == 1
			&& p.getRollableResults().get(0).getStack().is(ModOldMetals.BONE_ASH.get())
			&& p.getRollableResults().get(0).getStack().getCount() == 2,
			"a spent cupel should crush into two bone ash and nothing else");
		// an ingot's worth soaks away in 100 ticks at Blazing
		h.runAtTickTime(130, () -> {
			h.assertTrue(cupel.spent() && cupel.lead() == 0 && cupel.bead() == 1 && soak(h, at) == 3,
				"Blazing, an ingot should soak in in 100 ticks and spend the cupel; " + cupel.lead() + " mB left, soak "
					+ soak(h, at));
			h.assertTrue(fluids(cupel, Direction.UP).fill(MoltenMetal.LEAD.stack(90), FluidAction.SIMULATE) == 0,
				"a spent cupel should take no more lead");
			IItemHandler out = cupel.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST)
				.orElseThrow(IllegalStateException::new);
			h.assertTrue(out.extractItem(0, 64, true).is(ModOldMetals.SILVER_NUGGET.get())
				&& out.insertItem(0, new ItemStack(Items.IRON_NUGGET), true).getCount() == 1,
				"a funnel should be able to take the bead, and put nothing in");
			List<ItemStack> spent = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
			h.assertTrue(spent.stream().anyMatch(s -> s.is(ModOldMetals.SPENT_CUPEL.get()))
				&& spent.stream().anyMatch(s -> s.is(ModOldMetals.SILVER_NUGGET.get()) && s.getCount() == 1)
				&& spent.stream().noneMatch(s -> s.is(ModOldMetals.CUPEL.asItem())),
				"a spent cupel should break into a spent cupel and its bead, not " + spent);
			h.succeed();
		});
	}

	/**
	 * Roasted Hot, cinnabar burns away, its mercury going off as 100 mB of vapour into the Furnace's tank, and
	 * arsenopyrite roasts into hematite giving off 100 mB of arsenic fumes; what the tank has no room for sinks round the
	 * chimney as a poison cloud. White arsenic fires Hot into grey arsenic.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void cinnabarAndArsenopyriteRoastIntoTheirFumes(GameTestHelper h) {
		var cinnabar = KilnProcessing.find(h.getLevel(), ModOldMetals.CINNABAR.asStack());
		h.assertTrue(cinnabar.isPresent() && cinnabar.get().result().isEmpty() && cinnabar.get().minHeat() == HeatLevel.HOT
			&& cinnabar.get().byproduct().isFluidEqual(Chemical.MERCURY_VAPOUR.stack(1))
			&& cinnabar.get().byproduct().getAmount() == 100, "cinnabar should roast Hot away into 100 mB of mercury vapour");
		var arsenopyrite = KilnProcessing.find(h.getLevel(), ModOldMetals.ARSENOPYRITE.asStack());
		h.assertTrue(arsenopyrite.isPresent() && arsenopyrite.get().result().is(ModOres.HEMATITE.get())
			&& arsenopyrite.get().minHeat() == HeatLevel.HOT
			&& arsenopyrite.get().byproduct().isFluidEqual(Chemical.ARSENIC_FUMES.stack(1))
			&& arsenopyrite.get().byproduct().getAmount() == 100,
			"arsenopyrite should roast Hot into hematite and 100 mB of arsenic fumes");
		TinLeadTests.fires(h, ModOldMetals.WHITE_ARSENIC.get(), ModOldMetals.ARSENIC.get(), HeatLevel.HOT, false);

		BlockPos kept = p(4, 3, 4), lost = p(11, 3, 4);
		KilnTests.walledLava(h, kept.below());
		KilnTests.walledLava(h, lost.below());
		h.setBlock(kept, ModBlocks.KILN.getDefaultState());
		h.setBlock(lost, ModBlocks.KILN.getDefaultState());
		KilnBlockEntity keeps = KilnTests.kiln(h, kept), full = KilnTests.kiln(h, lost);
		// the second Furnace's tank is full of coal tar, so its fumes have nowhere to go but the chimney
		CompoundTag tag = full.saveWithoutMetadata();
		tag.put("Byproducts", Chemical.COAL_TAR.stack(KilnBlockEntity.BYPRODUCT_CAPACITY).writeToNBT(new CompoundTag()));
		full.load(tag);
		keeps.insertIntoChamber(ModOldMetals.CINNABAR.asStack(2));
		full.insertIntoChamber(ModOldMetals.ARSENOPYRITE.asStack(1));
		// a lump's fumes linger only a few seconds, so watch for them as they go up
		boolean[] seen = { false };
		h.onEachTick(() -> seen[0] |= !CrudeOilTests.clouds(h, ArsenicFumeCloud.class, lost, 5).isEmpty());
		h.succeedWhen(() -> {
			FluidStack held = keeps.getByproducts();
			h.assertTrue(held.isFluidEqual(Chemical.MERCURY_VAPOUR.stack(1)) && held.getAmount() == 200,
				"waiting for 200 mB of mercury vapour, have " + held.getAmount());
			h.assertTrue(keeps.getChamberItem(0).isEmpty(), "both cinnabar should burn away");
			h.assertTrue(KilnTests.trayCount(full, ModOres.HEMATITE.get()) == 1,
				"waiting for the arsenopyrite to roast into hematite");
			h.assertTrue(seen[0], "arsenic fumes with no room in the tank should go up the chimney as a cloud");
			h.assertTrue(full.getByproducts().isFluidEqual(Chemical.COAL_TAR.stack(1)),
				"the coal tar should stay in the tank");
		});
	}

	/**
	 * A steel condenser on its own cools mercury vapour piped into an end into liquid mercury out of the other. Arsenic
	 * fumes don't come out at all: they settle on its tubes as white arsenic, one for every 100 mB, which the goggles
	 * show, a funnel takes and an empty hand takes.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aSteelCondenserCoolsMercuryAndSettlesWhiteArsenic(GameTestHelper h) {
		SteelCondenserBlockEntity mercury = ColumnTests.condenser(h, p(4, 2, 4), Direction.Axis.X, ColumnTests.water());
		BlockPos fumesAt = p(10, 2, 4);
		SteelCondenserBlockEntity arsenic = ColumnTests.condenser(h, fumesAt, Direction.Axis.X, ColumnTests.water());
		h.assertTrue(fluids(mercury, Direction.WEST).fill(Chemical.MERCURY_VAPOUR.stack(500), FluidAction.EXECUTE) == 500,
			"an end should take mercury vapour");
		h.assertTrue(fluids(arsenic, Direction.WEST).fill(Chemical.ARSENIC_FUMES.stack(450), FluidAction.EXECUTE) == 450,
			"an end should take arsenic fumes");
		h.succeedWhen(() -> {
			FluidStack cooled = fluids(mercury, Direction.EAST).drain(1000, FluidAction.SIMULATE);
			h.assertTrue(ColumnTests.holds(cooled, Chemical.MERCURY, 500),
				"waiting for the vapour to cool into 500 mB of mercury, the other end gives " + ColumnTests.of(cooled));
			ItemStack settled = arsenic.dust().getStackInSlot(0);
			h.assertTrue(settled.is(ModOldMetals.WHITE_ARSENIC.get()) && settled.getCount() == 4,
				"waiting for 450 mB of fumes to settle as four white arsenic, has " + settled);
			h.assertTrue(fluids(arsenic, Direction.EAST).drain(1000, FluidAction.SIMULATE).isEmpty(),
				"arsenic fumes should not come out as a liquid");
			h.assertTrue(ColumnTests.goggles(arsenic).contains("[esoterra_core.goggles.steel_condenser.settled]"),
				"the goggles should show the white arsenic: " + ColumnTests.goggles(arsenic));
			IItemHandler out = arsenic.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
				.orElseThrow(IllegalStateException::new);
			h.assertTrue(out.extractItem(0, 1, false).getCount() == 1, "a funnel should take a white arsenic");
			var player = GT.player(h, p(10, 2, 6));
			GT.click(h, player, fumesAt, Direction.UP, 0, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModOldMetals.WHITE_ARSENIC.get()) == 3 && arsenic.dust().getStackInSlot(0).isEmpty(),
				"an empty hand should take the other three");
		});
	}

	/**
	 * Stibnite and three iron nuggets in a crucible, Hot or hotter, join into an ingot of molten antimony, the iron taking
	 * the sulfur; neither alone makes anything. Native bismuth melts Warm, over a campfire, and antimony Hot.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void ironFreesAntimonyAndBismuthMeltsWarm(GameTestHelper h) {
		BlockPos fire = p(3, 2, 3), alone = p(7, 2, 3), campfire = p(11, 2, 3);
		CrucibleTests.searing(h, fire);
		CrucibleTests.searing(h, alone);
		h.setBlock(campfire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		CrucibleBlockEntity antimony = CrucibleTests.crucible(h, fire.above(), Direction.SOUTH);
		CrucibleBlockEntity stibnite = CrucibleTests.crucible(h, alone.above(), Direction.SOUTH);
		CrucibleBlockEntity bismuth = CrucibleTests.crucible(h, campfire.above(), Direction.SOUTH);
		h.assertTrue(antimony.insert(ModOldMetals.STIBNITE.asStack(), false).isEmpty()
			&& antimony.insert(new ItemStack(Items.IRON_NUGGET, 3), false).isEmpty(), "stibnite and iron should go in");
		h.assertTrue(stibnite.insert(ModOldMetals.STIBNITE.asStack(), false).isEmpty(), "stibnite alone should go in");
		h.assertTrue(bismuth.insert(ModOldMetals.NATIVE_BISMUTH.asStack(), false).isEmpty(), "native bismuth should go in");
		h.assertTrue(TinLeadTests.alloying(h, "alloying/antimony").getHeat() == HeatLevel.HOT,
			"antimony should be freed Hot");
		for (Item ingot : List.of(ModOldMetals.ANTIMONY_INGOT.get(), ModOldMetals.BISMUTH_INGOT.get(),
			ModOldMetals.SILVER_INGOT.get())) {
			var melt = CrucibleRecipes.melting(h.getLevel(), new ItemStack(ingot));
			h.assertTrue(melt.isPresent() && melt.get().getResult().getAmount() == MoltenMetal.INGOT, ingot + " should melt");
		}
		h.assertTrue(CrucibleRecipes.melting(h.getLevel(), ModOldMetals.BISMUTH_CRYSTAL.asStack())
			.map(r -> r.getResult().isFluidEqual(MoltenMetal.BISMUTH.stack(1)) && r.getResult().getAmount() == 360)
			.orElse(false), "a bismuth crystal should melt back into its 360 mB");
		h.runAtTickTime(250, () -> {
			h.assertTrue(CrucibleTests.metal(antimony, MoltenMetal.ANTIMONY) == MoltenMetal.INGOT,
				"stibnite and three iron nuggets should give an ingot of antimony, gave "
					+ CrucibleTests.metal(antimony, MoltenMetal.ANTIMONY));
			h.assertTrue(CrucibleTests.metal(stibnite, MoltenMetal.ANTIMONY) == 0,
				"stibnite alone should give no antimony");
			h.assertTrue(CrucibleTests.metal(bismuth, MoltenMetal.BISMUTH) == MoltenMetal.INGOT,
				"native bismuth should melt over a campfire, gave " + CrucibleTests.metal(bismuth, MoltenMetal.BISMUTH));
			h.succeed();
		});
	}

	/**
	 * 360 mB of molten bismuth in a basin with nothing heating or working it sets slowly into a Bismuth Crystal; less
	 * sets into nothing. Placed, the crystal is a stepped block short of a full one, mined back with a pickaxe.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 900)
	public static void bismuthSetsSlowlyIntoACrystal(GameTestHelper h) {
		BasinBlockEntity enough = ElectrolysisTests.basin(h, p(4, 2, 4), MoltenMetal.BISMUTH.stack(360));
		BasinBlockEntity short_ = ElectrolysisTests.basin(h, p(10, 2, 4), MoltenMetal.BISMUTH.stack(270));
		BlockPos placed = p(4, 2, 10);
		h.setBlock(placed, ModOldMetals.BISMUTH_CRYSTAL.getDefaultState());
		h.assertTrue(h.getBlockState(placed).getShape(h.getLevel(), h.absolutePos(placed)).max(Direction.Axis.Y) == .5,
			"a bismuth crystal should stand half a block high");
		List<ItemStack> mined = GT.breakWith(h, placed, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(mined.size() == 1 && mined.get(0).is(ModOldMetals.BISMUTH_CRYSTAL.asItem()),
			"a bismuth crystal should mine back into itself, not " + mined);
		h.succeedWhen(() -> {
			int crystals = DyesSulfurTests.count(enough.getOutputInventory(), ModOldMetals.BISMUTH_CRYSTAL.asItem());
			h.assertTrue(crystals == 1, "waiting for 360 mB of bismuth to set into a crystal");
			h.assertTrue(DyesSulfurTests.count(short_.getOutputInventory(), ModOldMetals.BISMUTH_CRYSTAL.asItem()) == 0,
				"270 mB is too little for a crystal");
		});
	}

	/**
	 * Mercury vapour poisons and sickens a pig and leaves plants be; arsenic fumes poison a pig and kill the plants under
	 * them.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void mercuryVapourAndArsenicFumesPoison(GameTestHelper h) {
		BlockPos mercury = p(4, 2, 4), arsenic = p(12, 2, 4);
		for (BlockPos at : new BlockPos[] { mercury, arsenic }) {
			h.setBlock(at.below().east(), Blocks.GRASS_BLOCK);
			h.setBlock(at.east(), Blocks.POPPY);
		}
		Mob sick = h.spawnWithNoFreeWill(EntityType.PIG, mercury.west());
		Mob poisoned = h.spawnWithNoFreeWill(EntityType.PIG, arsenic.west());
		MercuryVapourCloud.release(h.getLevel(), h.absoluteVec(Vec3.atBottomCenterOf(mercury)), 2000);
		ArsenicFumeCloud.release(h.getLevel(), h.absoluteVec(Vec3.atBottomCenterOf(arsenic)), 2000);
		h.runAtTickTime(60, () -> {
			h.assertTrue(sick.hasEffect(MobEffects.POISON) && sick.hasEffect(MobEffects.CONFUSION),
				"mercury vapour should poison and sicken the pig");
			h.assertTrue(poisoned.hasEffect(MobEffects.POISON), "arsenic fumes should poison the pig");
			h.assertBlockPresent(Blocks.POPPY, mercury.east());
			h.assertBlockPresent(Blocks.AIR, arsenic.east());
			h.succeed();
		});
	}

	/**
	 * Mined, gold quartz now and then gives arsenopyrite and stibnite, and cassiterite native bismuth, never with Silk
	 * Touch; cinnabar ore mines into cinnabar with any pickaxe, flint's too.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void veinsGiveTheOldMetalsOres(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE), silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH, 1);
		Block gold = ModOres.ore(Mineral.GOLD_QUARTZ, Host.STONE), tin = ModOres.ore(Mineral.CASSITERITE, Host.GRANITE);
		int arsenopyrite = 0, stibnite = 0, bismuth = 0, silky = 0;
		// 200 of each at 6%: none at all would be a chance in a hundred thousand
		for (int i = 0; i < 200; i++) {
			h.setBlock(at, gold);
			List<ItemStack> drops = GT.breakWith(h, at, pickaxe.copy());
			arsenopyrite += count(drops, ModOldMetals.ARSENOPYRITE.get());
			stibnite += count(drops, ModOldMetals.STIBNITE.get());
			h.setBlock(at, tin);
			bismuth += count(GT.breakWith(h, at, pickaxe.copy()), ModOldMetals.NATIVE_BISMUTH.get());
		}
		for (int i = 0; i < 50; i++)
			for (Block block : List.of(gold, tin)) {
				h.setBlock(at, block);
				List<ItemStack> drops = GT.breakWith(h, at, silk.copy());
				silky += count(drops, ModOldMetals.ARSENOPYRITE.get())
					+ count(drops, ModOldMetals.STIBNITE.get())
					+ count(drops, ModOldMetals.NATIVE_BISMUTH.get());
			}
		h.assertTrue(arsenopyrite > 0 && stibnite > 0, "gold quartz should now and then give arsenopyrite and stibnite, gave "
			+ arsenopyrite + " and " + stibnite);
		h.assertTrue(bismuth > 0, "cassiterite should now and then give native bismuth");
		h.assertTrue(silky == 0, "Silk Touch should leave the gangue in the block, it gave " + silky);
		for (Host host : List.of(Host.BASALT, Host.STONE, Host.BLACKSTONE)) {
			Block ore = ModOres.ore(Mineral.CINNABAR, host);
			h.assertTrue(ore != null, "cinnabar should occur in " + host);
			h.setBlock(at, ore);
			List<ItemStack> drops = GT.breakWith(h, at, com.mcremix.flint.FlintTools.PICKAXE.asStack());
			h.assertTrue(drops.size() == 1 && drops.get(0).is(ModOldMetals.CINNABAR.get()),
				"cinnabar ore in " + host + " should mine into cinnabar with a flint pickaxe, drops " + drops);
		}
		h.succeed();
	}
}
