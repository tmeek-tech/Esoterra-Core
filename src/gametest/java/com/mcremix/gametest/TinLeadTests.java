package com.mcremix.gametest;

import static com.mcremix.gametest.CrucibleTests.crucible;
import static com.mcremix.gametest.CrucibleTests.metal;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;
import static com.mcremix.gametest.PowerGridRecipeTests.recipe;
import static com.mcremix.gametest.PowerGridRecipeTests.takes;

import java.util.ArrayList;
import java.util.List;

import org.patryk3211.powergrid.collections.ModdedItems;
import org.patryk3211.powergrid.electricity.battery.SimpleBatterySpec;

import com.mcremix.McRemix;
import com.mcremix.battery.LeadAcidBatteryBlock;
import com.mcremix.battery.LeadAcidBatteryBlockEntity;
import com.mcremix.crucible.AlloyingRecipe;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.crucible.CrucibleRecipes;
import com.mcremix.crucible.SandMoldItem;
import com.mcremix.flint.FlintTools;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.SulfurTrioxideFog;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.metals.BronzeTools;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModMetals;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModPowerGrid;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.critereon.ItemUsedOnLocationTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Tin and lead (0.45.0), on the cards' picks: cassiterite and galena mined and smelted their own ways, both metals
 * melting Warm, bronze fired Hot into tools between flint and iron, solder in Power Grid's soldered parts, and the
 * lead-acid battery that gasses when charged past full.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class TinLeadTests {

	/**
	 * Cassiterite and galena break with a flint pickaxe into themselves, and stream tin in river gravel and sand with a
	 * flint shovel. Galena roasts Hot into litharge, giving off sulfur dioxide. Since 0.92.0, when every metal is cast,
	 * cassiterite and litharge melt Hot in a crucible into tin and lead, as hot as they fired until then, and fire into
	 * nothing; galena, a sulfide, still has to be roasted first. Neither ore is raw ore, and Create's crushing of any tin
	 * or lead ore, another mod's too, gives the mineral.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void cassiteriteAndGalenaGoTheirOwnWaysToTinAndLead(GameTestHelper h) {
		BlockPos pos = p(4, 2, 4);
		ItemStack pick = FlintTools.PICKAXE.asStack(), shovel = FlintTools.SHOVEL.asStack();
		record Dig(Block ore, ItemStack tool, Item drop) {}
		for (Dig dig : List.of(new Dig(ModOres.ore(Mineral.CASSITERITE, Host.GRANITE), pick, ModOres.CASSITERITE.get()),
			new Dig(ModOres.ore(Mineral.CASSITERITE, Host.GRAVEL), shovel, ModOres.CASSITERITE.get()),
			new Dig(ModOres.ore(Mineral.CASSITERITE, Host.SAND), shovel, ModOres.CASSITERITE.get()),
			new Dig(ModOres.ore(Mineral.GALENA, Host.LIMESTONE), pick, ModOres.GALENA.get()),
			new Dig(ModOres.ore(Mineral.GALENA, Host.DEEPSLATE), pick, ModOres.GALENA.get()))) {
			h.setBlock(pos, dig.ore());
			// galena's veins now and then give a fluorite beside it (0.116.0, SiliconTests) and cassiterite's native
			// bismuth (0.121.0, OldMetalsTests), left out here
			List<ItemStack> drops = GT.breakWith(h, pos, dig.tool().copy()).stream()
				.filter(drop -> !com.mcremix.ores.OreTests.gangue(drop)).toList();
			h.assertTrue(drops.size() == 1 && drops.get(0).is(dig.drop()) && drops.get(0).getCount() == 1,
				dig.ore() + " mined with " + dig.tool() + " should drop one " + dig.drop() + ", drops " + drops);
		}
		h.assertTrue(ModOres.ore(Mineral.CASSITERITE, Host.LIMESTONE) == null,
			"cassiterite should not occur in limestone");

		fires(h, ModOres.GALENA.get(), ModOres.LITHARGE.get(), HeatLevel.HOT, true);
		for (Item oxide : List.of(ModOres.CASSITERITE.get(), ModOres.LITHARGE.get())) {
			MoltenMetal metal = oxide == ModOres.CASSITERITE.get() ? MoltenMetal.TIN : MoltenMetal.LEAD;
			h.assertTrue(KilnProcessing.find(h.getLevel(), new ItemStack(oxide)).isEmpty(),
				oxide + " should no longer fire: tin and lead are cast");
			var melt = CrucibleRecipes.melting(h.getLevel(), new ItemStack(oxide));
			h.assertTrue(melt.isPresent() && melt.get().getHeat() == HeatLevel.HOT
				&& melt.get().getResult().isFluidEqual(metal.stack(1))
				&& melt.get().getResult().getAmount() == MoltenMetal.INGOT,
				oxide + " should melt Hot into an ingot's worth of " + metal + ", melts " + melt.map(
					r -> r.getHeat() + " into " + r.getResult().getAmount() + " mB of " + MoltenMetal.of(r.getResult()))
					.orElse("not at all"));
		}
		var raw = ItemTags.create(new ResourceLocation("forge", "raw_materials"));
		for (Item ore : List.of(ModOres.CASSITERITE.get(), ModOres.GALENA.get()))
			h.assertFalse(new ItemStack(ore).is(raw), ore + " should not be raw ore");
		h.assertTrue(CrucibleRecipes.melting(h.getLevel(), ModOres.GALENA.asStack()).isEmpty(),
			"galena should be roasted first, not melted straight into lead");
		var recipes = h.getLevel().getRecipeManager();
		record Crush(String metal, Block ore, Item mineral) {}
		for (Crush crush : List.of(new Crush("tin", ModOres.ore(Mineral.CASSITERITE, Host.GRANITE), ModOres.CASSITERITE.get()),
			new Crush("lead", ModOres.ore(Mineral.GALENA, Host.LIMESTONE), ModOres.GALENA.get()))) {
			Recipe<?> recipe = recipes.byKey(new ResourceLocation("create", "crushing/" + crush.metal() + "_ore")).orElse(null);
			h.assertTrue(recipe instanceof ProcessingRecipe<?> crushing
				&& crushing.getIngredients().get(0).toJson().toString().contains("forge:ores/" + crush.metal())
				&& crushing.getIngredients().get(0).test(new ItemStack(crush.ore()))
				&& crushing.getRollableResults().get(0).getStack().is(crush.mineral()),
				"Create's crushing of any " + crush.metal() + " ore, " + crush.ore() + " too, should give " + crush.mineral());
			h.assertTrue(recipes.byKey(McRemix.asResource("crushing/" + ForgeRegistries.ITEMS.getKey(crush.mineral()).getPath()
				+ "_ore")).isEmpty(), "its ores should have no second crushing recipe");
		}
		h.assertTrue(new ItemStack(ModOres.ore(Mineral.CASSITERITE, Host.STONE)).is(
			ItemTags.create(new ResourceLocation("forge", "ores/tin"))), "cassiterite ore should count as tin ore");
		h.succeed();
	}

	static void fires(GameTestHelper h, Item input, Item output, HeatLevel heat, boolean sulfurDioxide) {
		var p = KilnProcessing.find(h.getLevel(), new ItemStack(input));
		h.assertTrue(p.isPresent(), input + " should be fired in a kiln");
		h.assertTrue(p.get().result().is(output), input + " should fire into " + output + ", gives " + p.get().result());
		h.assertTrue(p.get().minHeat() == heat, input + " should need " + heat + ", needs " + p.get().minHeat());
		boolean fumes = p.get().byproduct() != null && p.get().byproduct().isFluidEqual(Chemical.SULFUR_DIOXIDE.stack(1));
		h.assertTrue(fumes == sulfurDioxide, input + (sulfurDioxide ? " should" : " should not")
			+ " give off sulfur dioxide, gives " + p.get().byproduct());
	}

	/**
	 * A campfire under a crucible melts tin and lead, an ingot to 90 mB, and joins two parts tin to one of lead into
	 * solder; copper and tin join into bronze only Searing, three parts to one. Bronze ingots melt Searing, as brass's.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void tinAndLeadMeltOverACampfireAndJoinIntoSolder(GameTestHelper h) {
		BlockPos fire = p(3, 2, 3);
		h.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		CrucibleBlockEntity warm = crucible(h, fire.above(), Direction.SOUTH);
		BlockPos other = p(8, 2, 3);
		h.setBlock(other, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		CrucibleBlockEntity solder = crucible(h, other.above(), Direction.SOUTH);
		h.assertTrue(warm.insert(ModMetals.TIN_INGOT.asStack(), false).isEmpty(), "tin should go in");
		h.assertTrue(warm.insert(ModMetals.LEAD_INGOT.asStack(), false).isEmpty(), "lead should go in");
		h.assertTrue(warm.insert(ModMetals.BRONZE_INGOT.asStack(), false).isEmpty(), "bronze should go in");
		solder.add(MoltenMetal.TIN.stack(180));
		solder.add(MoltenMetal.LEAD.stack(90));
		h.assertTrue(alloying(h, "alloying/bronze").getHeat() == HeatLevel.SEARING
			&& alloying(h, "alloying/bronze").getResult().getAmount() == 360, "copper and tin should make bronze Searing");
		h.runAtTickTime(250, () -> {
			h.assertTrue(metal(warm, MoltenMetal.TIN) == 90 && metal(warm, MoltenMetal.LEAD) == 90,
				"tin and lead should each melt over a campfire, an ingot to 90 mB, not " + metal(warm, MoltenMetal.TIN)
					+ " and " + metal(warm, MoltenMetal.LEAD));
			h.assertTrue(metal(warm, MoltenMetal.BRONZE) == 0, "bronze should not melt short of Searing");
			h.assertTrue(metal(solder, MoltenMetal.SOLDER) == 270 && metal(solder, MoltenMetal.TIN) == 0
				&& metal(solder, MoltenMetal.LEAD) == 0, "two parts tin to one of lead should make solder, not "
					+ metal(solder, MoltenMetal.SOLDER));
			h.succeed();
		});
	}

	static AlloyingRecipe alloying(GameTestHelper h, String path) {
		Recipe<?> recipe = ours(h, path);
		h.assertTrue(recipe instanceof AlloyingRecipe, path + " should be an alloying recipe");
		return (AlloyingRecipe) recipe;
	}

	/** Solder has no block: a full block mold of it breaks out as nine bars, and JEI shows it so. */
	@GameTest(template = GT.PLATFORM)
	public static void aBlockMoldOfSolderBreaksOutAsNineBars(GameTestHelper h) {
		SandMoldItem mold = ModBlocks.SAND_BLOCK_MOLD.get().item();
		ItemStack full = new ItemStack(mold);
		mold.fill(full, MoltenMetal.SOLDER, mold.capacity);
		List<ItemStack> out = mold.breakOut(full);
		h.assertTrue(out.stream().anyMatch(s -> s.is(ModMetals.SOLDER_BAR.get()) && s.getCount() == 9),
			"a block mold of solder should break out as nine bars, not " + out);
		ItemStack tin = new ItemStack(mold);
		mold.fill(tin, MoltenMetal.TIN, mold.capacity);
		h.assertTrue(mold.breakOut(tin).stream().anyMatch(s -> s.is(ModMetals.TIN_BLOCK.get().asItem())),
			"a block mold of tin should break out as a block of tin");
		h.succeed();
	}

	/**
	 * Three copper ingots, one of tin and a clay ball make a bronze mix, which fires Hot into four bronze ingots, so
	 * bronze comes before iron: since 0.92.0 the copper and tin are cast, poured by a hand crank of stone. Neither
	 * Create's mixer nor this mod's mixes bronze or brass any more. Bronze tools rank after flint and before iron: a
	 * bronze pickaxe mines what flint does but not gold quartz, and they last three times as long as flint.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void bronzeIsFiredHotIntoToolsBetweenFlintAndIron(GameTestHelper h) {
		Recipe<?> mix = ours(h, "bronze_mix");
		h.assertTrue(takes(mix, new ItemStack(Items.COPPER_INGOT)) && takes(mix, ModMetals.TIN_INGOT.asStack())
			&& takes(mix, new ItemStack(Items.CLAY_BALL)) && mix.getIngredients().size() == 5,
			"three copper, a tin and a clay ball should make a bronze mix");
		var recipes = h.getLevel().getRecipeManager();
		for (Recipe<?> r : recipes.getRecipes())
			if (r.getType() == AllRecipeTypes.MIXING.getType()) {
				ItemStack made = r.getResultItem(h.getLevel().registryAccess());
				h.assertFalse(made.is(ModMetals.BRONZE_INGOT.get()) || made.is(AllItems.BRASS_INGOT.get()),
					r.getId() + " should not mix brass or bronze: both are alloyed in the crucible");
			}
		var fired = KilnProcessing.find(h.getLevel(), ModMetals.BRONZE_MIX.asStack());
		h.assertTrue(fired.isPresent() && fired.get().minHeat() == HeatLevel.HOT
			&& fired.get().result().is(ModMetals.BRONZE_INGOT.get()) && fired.get().result().getCount() == 4,
			"a bronze mix should fire Hot into four bronze ingots");
		h.assertTrue(TierSortingRegistry.getTiersLowerThan(BronzeTools.BRONZE).contains(FlintTools.FLINT)
			&& TierSortingRegistry.getTiersLowerThan(Tiers.IRON).contains(BronzeTools.BRONZE),
			"bronze should rank after flint and before iron");
		h.assertTrue(BronzeTools.BRONZE.getUses() >= 3 * FlintTools.FLINT.getUses(),
			"bronze should last three times as long as flint");
		BlockPos pos = p(4, 2, 4);
		h.setBlock(pos, ModOres.ore(Mineral.GALENA, Host.STONE));
		h.assertTrue(GT.breakWith(h, pos, BronzeTools.PICKAXE.asStack()).stream().anyMatch(s -> s.is(ModOres.GALENA.get())),
			"a bronze pickaxe should mine galena");
		h.setBlock(pos, ModOres.ore(Mineral.GOLD_QUARTZ, Host.STONE));
		h.assertTrue(GT.breakWith(h, pos, BronzeTools.PICKAXE.asStack()).isEmpty(),
			"gold quartz should still want an iron pickaxe");
		for (var tool : BronzeTools.tools())
			h.assertTrue(ours(h, "crafting/" + tool.getId().getPath()) != null
				&& CrucibleRecipes.melting(h.getLevel(), tool.asStack()).map(r -> r.getResult().getFluid()
					.isSame(MoltenMetal.BRONZE.fluid())).orElse(false),
				tool.getId() + " should be crafted and melt back into bronze");
		h.succeed();
	}

	/**
	 * The bronze axe scrapes the wax off copper as any axe does, and Wax Off counts it. A test player earns no
	 * advancements (Forge's fake players never do), so the test asks the advancement's criterion itself what the axe's
	 * click asks it, with the copper still waxed.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theBronzeAxeScrapesWaxOffForWaxOff(GameTestHelper h) {
		BlockPos copper = p(4, 2, 4);
		h.setBlock(copper, Blocks.WAXED_COPPER_BLOCK);
		TestPlayer player = GT.player(h, p(4, 2, 6));
		ItemStack axe = BronzeTools.AXE.asStack();
		Advancement waxOff = h.getLevel().getServer().getAdvancements()
			.getAdvancement(new ResourceLocation("husbandry/wax_off"));
		h.assertTrue(waxOff != null
			&& waxOff.getCriteria().get("wax_off").getTrigger() instanceof ItemUsedOnLocationTrigger.TriggerInstance trigger
			&& trigger.matches(usedOn(h, player, copper, axe)),
			"scraping wax off with the bronze axe should count for Wax Off");
		GT.click(h, player, copper, Direction.UP, 0, axe);
		GT.assertIs(h, copper, Blocks.COPPER_BLOCK);
		h.succeed();
	}

	/** What an item used on a block tells the advancements, as vanilla's trigger for it puts it together. */
	private static LootContext usedOn(GameTestHelper h, ServerPlayer player, BlockPos rel, ItemStack stack) {
		ServerLevel level = h.getLevel();
		BlockPos pos = h.absolutePos(rel);
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos.getCenter())
			.withParameter(LootContextParams.THIS_ENTITY, player)
			.withParameter(LootContextParams.BLOCK_STATE, level.getBlockState(pos))
			.withParameter(LootContextParams.TOOL, stack).create(LootContextParamSets.ADVANCEMENT_LOCATION);
		return new LootContext.Builder(params).create(null);
	}

	/**
	 * Every soldered part takes solder wire (the solder card): resistors, relays, gauges, the multimeter, diodes, the
	 * static induction transistor, both BJTs (on their line) and the integrated circuit. The Coil Winder draws a bar
	 * into four.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void solderedPartsTakeSolderWire(GameTestHelper h) {
		ItemStack wire = ModMetals.SOLDER_WIRE.asStack();
		for (String path : List.of("crafting/resistor", "crafting/relay", "crafting/relay_dpdt", "crafting/voltage_gauge",
			"crafting/multimeter", "crafting/diode", "crafting/vfet", "mechanical_crafting/integrated_circuit"))
			h.assertTrue(takes(recipe(h, path), wire), "Power Grid's " + path + " should take solder wire");
		ItemStack copper = ModdedItems.WIRE.asStack();
		h.assertTrue(recipe(h, "mechanical_crafting/integrated_circuit").getIngredients().stream()
			.filter(i -> i.test(copper)).count() == 4, "the integrated circuit should keep its four copper leads");
		for (String bjt : List.of("bjt_npn", "bjt_pnp")) {
			List<SequencedRecipe<?>> steps = ((SequencedAssemblyRecipe) recipe(h, "sequenced_assembly/" + bjt))
				.getSequence();
			h.assertTrue(steps.stream().anyMatch(s -> s.getRecipe() instanceof DeployerApplicationRecipe
				&& takes(s.getRecipe(), wire)), "a " + bjt + "'s line should solder its die in");
		}
		Recipe<?> coiling = ours(h, "coiling/solder_wire");
		h.assertTrue(takes(coiling, ModMetals.SOLDER_BAR.asStack())
			&& coiling.getResultItem(h.getLevel().registryAccess()).is(ModMetals.SOLDER_WIRE.get())
			&& coiling.getResultItem(h.getLevel().registryAccess()).getCount() == 4,
			"the Coil Winder should draw a solder bar into four solder wire");
		h.succeed();
	}

	/**
	 * A block holds twice what Power Grid's Battery does and comes empty; its voltage runs 12.7 V full to 10.5 V empty,
	 * and its resistance stays low to the last tenth. It is built on a Conductive Casing from lead sheet, litharge and
	 * sulfuric acid, three times round.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theLeadAcidBatteryHoldsTwicePowerGrids(GameTestHelper h) {
		SimpleBatterySpec ours = LeadAcidBatteryBlock.SPEC, theirs = SimpleBatterySpec.ACID_BATTERY;
		h.assertTrue(Math.abs(ours.getMaxCharge() - 2 * theirs.getMaxCharge()) < 1,
			"a block should hold twice Power Grid's Battery, not " + ours.getMaxCharge());
		h.assertTrue(ours.getInitialCharge() == 0, "it should come empty");
		h.assertTrue(Math.abs(ours.calculateVoltage(1f) - 12.7f) < .01f && Math.abs(ours.calculateVoltage(0f) - 10.5f) < .01f,
			"its voltage should run 12.7 V full to 10.5 V empty");
		h.assertTrue(ours.calculateResistance(1f) < .1f && ours.calculateResistance(.2f) < .1f
			&& ours.calculateResistance(.05f) > ours.calculateResistance(.2f), "its resistance should be low but at the last");
		h.assertTrue(ours(h, "sequenced_assembly/lead_acid_battery") instanceof SequencedAssemblyRecipe line
			&& line.getLoops() == 3 && line.getResultItem(h.getLevel().registryAccess())
				.is(ModPowerGrid.LEAD_ACID_BATTERY.get().asItem()), "it should be built on the line, three times round");
		List<SequencedRecipe<?>> steps = ((SequencedAssemblyRecipe) ours(h, "sequenced_assembly/lead_acid_battery"))
			.getSequence();
		h.assertTrue(steps.size() == 3 && takes(steps.get(0).getRecipe(), ModMetals.LEAD_SHEET.asStack())
			&& takes(steps.get(1).getRecipe(), ModOres.LITHARGE.asStack())
			&& steps.get(2).getRecipe().getFluidIngredients().stream()
				.anyMatch(f -> f.test(Chemical.SULFURIC_ACID.stack(250))),
			"each round should set a lead sheet, paste litharge on it and fill it with sulfuric acid");
		h.succeed();
	}

	/**
	 * Charge pushed into it past full builds up, and every lot lets a bucket of acid fog loose over its top, which its
	 * goggles say. Less than a lot lets none.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void chargedPastFullItGassesAcidFog(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, ModPowerGrid.LEAD_ACID_BATTERY.get());
		h.runAfterDelay(5, () -> {
			LeadAcidBatteryBlockEntity battery = (LeadAcidBatteryBlockEntity) h.getBlockEntity(at);
			AABB above = new AABB(h.absolutePos(at)).inflate(3);
			battery.gas(LeadAcidBatteryBlockEntity.JOULES_PER_FOG / 2);
			h.assertTrue(h.getLevel().getEntitiesOfClass(SulfurTrioxideFog.class, above).isEmpty(),
				"half a lot past full should let no fog loose yet");
			h.assertTrue(goggles(battery).contains("[esoterra_core.goggles.lead_acid_battery.gassing]"),
				"its goggles should say it is gassing: " + goggles(battery));
			battery.gas(LeadAcidBatteryBlockEntity.JOULES_PER_FOG / 2 + 1);
			List<SulfurTrioxideFog> fog = h.getLevel().getEntitiesOfClass(SulfurTrioxideFog.class, above);
			h.assertTrue(fog.size() == 1 && fog.get(0).getY() > h.absolutePos(at).getY() + .9,
				"a whole lot should let fog loose over its top, finds " + fog);
			h.succeed();
		});
	}

	/**
	 * On live circuits, each a creative voltage source wired across a battery: an empty one on 14 V charges from empty
	 * (Power Grid's own Battery cannot), a full one on 14 V gasses and stays full, and a full one on 12 V, below its
	 * 12.7, gives charge back and does not gas.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void onALiveCircuitItChargesFromEmptyAndGassesOnlyPastFull(GameTestHelper h) {
		BlockPos[] at = { p(2, 2, 3), p(7, 2, 3), p(12, 2, 3) };
		float[] volts = { 14, 14, 12 };
		for (int i = 0; i < at.length; i++) {
			h.setBlock(at[i], ModPowerGrid.LEAD_ACID_BATTERY.get());
			ElectrolysisTests.source(h, at[i].south(6), volts[i]);
			ElectrolysisTests.wireUp(h, at[i].south(6), at[i]);
		}
		h.runAfterDelay(6, () -> {
			for (int i = 1; i < at.length; i++)
				battery(h, at[i]).setEnergy(battery(h, at[i]).getCapacity());
		});
		h.runAfterDelay(60, () -> {
			LeadAcidBatteryBlockEntity empty = battery(h, at[0]), full = battery(h, at[1]), under = battery(h, at[2]);
			h.assertTrue(empty.getEnergy() > 0, "an empty battery on 14 V should charge from empty, has " + empty.getEnergy());
			h.assertTrue(!empty.isGassing(), "a battery charging from empty should not gas");
			h.assertTrue(full.isGassing() && goggles(full).contains("[esoterra_core.goggles.lead_acid_battery.gassing]"),
				"a full battery on 14 V should gas and its goggles say so: " + goggles(full));
			h.assertTrue(Math.abs(full.getEnergy() - full.getCapacity()) < 1, "a full battery should stay full, has "
				+ full.getEnergy() + " of " + full.getCapacity());
			h.assertTrue(!under.isGassing() && under.getEnergy() < under.getCapacity(),
				"a full battery on 12 V should give charge back and not gas, has " + under.getEnergy());
			h.succeed();
		});
	}

	static LeadAcidBatteryBlockEntity battery(GameTestHelper h, BlockPos at) {
		return (LeadAcidBatteryBlockEntity) h.getBlockEntity(at);
	}

	static String goggles(LeadAcidBatteryBlockEntity battery) {
		List<Component> lines = new ArrayList<>();
		battery.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}
}
