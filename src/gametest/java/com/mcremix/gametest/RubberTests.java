package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.GlassLabTests.amount;
import static com.mcremix.gametest.GlassLabTests.fire;
import static com.mcremix.gametest.GlassLabTests.fluids;
import static com.mcremix.gametest.GlassLabTests.roof;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.fluids.ButadieneCloud;
import com.mcremix.fluids.Chemical;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.lab.BenchGlassBlockEntity;
import com.mcremix.pressurizer.PressurizerBlockEntity;
import com.mcremix.pressurizer.PressurizerBlockEntity.Job;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Synthetic rubber (0.71.0, Taran: "Can you add a way to get rubber synthetically without jungle trees?"): ethanol
 * over the zinc catalyst into butadiene and hydrogen, in a Steel Furnace or a hot tube, alumina still giving ethylene;
 * butadiene squeezed with a touch of molten sodium into polybutadiene; the recipes that press the catalyst and cure
 * polybutadiene into the same rubber latex makes; and butadiene let loose.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RubberTests {

	/** Puts {@code catalyst} in the hot tube at {@code tube}, as a funnel would. */
	private static void catalyse(GameTestHelper h, BlockPos tube, ItemStack catalyst) {
		h.getBlockEntity(tube).getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(slots -> h.assertTrue(
			slots.insertItem(0, catalyst, false).isEmpty(), "the hot tube should take " + catalyst + " as its catalyst"));
	}

	/**
	 * Ethanol in a Steel Furnace burning Hot with the zinc catalyst in its chamber comes off as butadiene and hydrogen,
	 * 125 mB of each for every 250; beside it, one with alumina still gives ethylene, 250 for 250. Hot tubes over a fire
	 * pick their job by their catalyst the same way, and a pipe draws the butadiene off the furnace.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void ethanolOverTheZincCatalystGivesButadiene(GameTestHelper h) {
		SteelFurnaceBlockEntity zinc = SteelFurnaceTests.fed(h, p(3, 2, 4), Chemical.WOOD_SPIRIT.stack(2),
			Chemical.ETHANOL.stack(500));
		SteelFurnaceBlockEntity alumina = SteelFurnaceTests.fed(h, p(9, 2, 4), Chemical.WOOD_SPIRIT.stack(2),
			Chemical.ETHANOL.stack(500));
		zinc.insertIntoChamber(ModCar.ZINC_CATALYST.asStack(2));
		alumina.insertIntoChamber(ModItems.ALUMINA.asStack(2));
		BlockPos zincTube = p(4, 3, 10), aluminaTube = p(9, 3, 10);
		for (BlockPos tube : new BlockPos[] { zincTube, aluminaTube }) {
			fire(h, tube.below());
			h.setBlock(tube, ModBlocks.HOT_TUBE.getDefaultState());
			roof(h, tube);
			fluids(h.getBlockEntity(tube), Direction.NORTH).fill(Chemical.ETHANOL.stack(250), FluidAction.EXECUTE);
		}
		catalyse(h, zincTube, ModCar.ZINC_CATALYST.asStack());
		catalyse(h, aluminaTube, ModItems.ALUMINA.asStack());
		h.succeedWhen(() -> {
			h.assertTrue(zinc.feed().isEmpty(), "waiting for the ethanol over zinc, " + zinc.feed().getAmount()
				+ " mB left; " + zinc.job() + " at " + zinc.getHeat());
			h.assertTrue(holds(zinc.product(0), Chemical.BUTADIENE, 250), "250 mB of butadiene, have "
				+ of(zinc.product(0)));
			h.assertTrue(holds(zinc.product(1), Chemical.HYDROGEN, 250), "250 mB of hydrogen, have "
				+ of(zinc.product(1)));
			h.assertTrue(alumina.feed().isEmpty() && holds(alumina.product(0), Chemical.ETHYLENE, 500),
				"over alumina it should still give 500 mB of ethylene, have " + of(alumina.product(0)) + ", "
					+ alumina.job());
			IFluidHandler zincMade = fluids(h.getBlockEntity(zincTube), Direction.DOWN);
			IFluidHandler aluminaMade = fluids(h.getBlockEntity(aluminaTube), Direction.DOWN);
			h.assertTrue(amount(zincMade, Chemical.BUTADIENE) == 125 && amount(zincMade, Chemical.HYDROGEN) == 125,
				"the zinc tube should give 125 mB of butadiene and 125 of hydrogen, made "
					+ amount(zincMade, Chemical.BUTADIENE) + " and " + amount(zincMade, Chemical.HYDROGEN) + ", "
					+ ((BenchGlassBlockEntity) h.getBlockEntity(zincTube)).job());
			h.assertTrue(amount(aluminaMade, Chemical.ETHYLENE) == 250 && amount(aluminaMade, Chemical.BUTADIENE) == 0,
				"the alumina tube should give 250 mB of ethylene, made " + amount(aluminaMade, Chemical.ETHYLENE));
			FluidStack drawn = SteelFurnaceTests.pipes(zinc).drain(100, FluidAction.SIMULATE);
			h.assertTrue(holds(drawn, Chemical.BUTADIENE, 100), "a pipe should draw the butadiene off, drew " + of(drawn));
		});
	}

	/**
	 * Ethanol with neither catalyst there: a Steel Furnace and a hot tube each say they need alumina or the zinc
	 * catalyst, not whichever the game happens to list first, so a furnace whose alumina wore out never asks for zinc.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void withNoCatalystEitherNamesBoth(GameTestHelper h) {
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.fed(h, p(3, 2, 4), Chemical.WOOD_SPIRIT.stack(2),
			Chemical.ETHANOL.stack(500));
		BlockPos tube = p(9, 3, 4);
		fire(h, tube.below());
		h.setBlock(tube, ModBlocks.HOT_TUBE.getDefaultState());
		roof(h, tube);
		fluids(h.getBlockEntity(tube), Direction.NORTH).fill(Chemical.ETHANOL.stack(250), FluidAction.EXECUTE);
		BenchGlassBlockEntity glass = (BenchGlassBlockEntity) h.getBlockEntity(tube);
		h.succeedWhen(() -> {
			h.assertTrue(furnace.job() == SteelFurnaceBlockEntity.Job.NO_CATALYST && glass.job().equals("no_catalyst"),
				"both should want a catalyst, the furnace is " + furnace.job() + " and the tube " + glass.job());
			List<Component> furnaceSays = new ArrayList<>(), tubeSays = new ArrayList<>();
			furnace.addToGoggleTooltip(furnaceSays, false);
			glass.addToGoggleTooltip(tubeSays, false);
			for (String says : new String[] { Keys.of(furnaceSays), Keys.of(tubeSays) })
				h.assertTrue(says.contains(ModItems.ALUMINA.get().getDescriptionId())
					&& says.contains(ModCar.ZINC_CATALYST.get().getDescriptionId()),
					"goggles should name alumina and the zinc catalyst, they show " + says);
		});
	}

	/**
	 * Cracking naphtha with its byproduct tank full of butadiene already: the batch still goes, ethylene and fuel gas
	 * into their tanks, and the butadiene with no room burns off at the chimney rather than holding the furnace up.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void butadieneFromCrackingBurnsOffWithNoRoom(GameTestHelper h) {
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.fed(h, p(4, 2, 4), Chemical.COAL_TAR.stack(2),
			Chemical.NAPHTHA.stack(250));
		SteelFurnaceTests.pipes(furnace).fill(Chemical.PRESSURIZED_STEAM.stack(100), FluidAction.EXECUTE);
		CompoundTag tag = furnace.saveWithoutMetadata();
		tag.put("Byproducts", Chemical.BUTADIENE.stack(KilnBlockEntity.BYPRODUCT_CAPACITY).writeToNBT(new CompoundTag()));
		furnace.load(tag);
		h.succeedWhen(() -> {
			h.assertTrue(furnace.feed().isEmpty() && holds(furnace.product(0), Chemical.ETHYLENE, 150)
				&& holds(furnace.product(1), Chemical.FUEL_GAS, 100), "waiting for a batch to crack, "
					+ furnace.feed().getAmount() + " mB left, " + furnace.job() + " at " + furnace.getHeat());
			h.assertTrue(furnace.isBurningOff(), "the butadiene with no room should burn off at the chimney");
			h.assertTrue(holds(furnace.getByproducts(), Chemical.BUTADIENE, KilnBlockEntity.BYPRODUCT_CAPACITY),
				"the byproduct tank should still hold its bucket, has " + of(furnace.getByproducts()));
		});
	}

	/**
	 * At 256 RPM with no heat under it, butadiene with molten sodium piped in beside it sets into polybutadiene, a bale
	 * for every 125 mB and 5 of sodium; with no sodium it waits for some, and at 128 RPM it is too slow.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void butadieneWithSodiumSetsIntoPolybutadiene(GameTestHelper h) {
		PressurizerBlockEntity buna = PressurizerTests.turned(h, p(4, 3, 3), 256);
		PressurizerBlockEntity dry = PressurizerTests.turned(h, p(4, 3, 8), 256);
		PressurizerBlockEntity slow = PressurizerTests.turned(h, p(4, 3, 13), 128);
		for (PressurizerBlockEntity p : List.of(buna, dry, slow))
			h.assertTrue(PressurizerTests.pipes(p, Direction.NORTH).fill(Chemical.BUTADIENE.stack(250),
				FluidAction.EXECUTE) == 250, "a Pressurizer should take butadiene in at its vessel's side");
		for (PressurizerBlockEntity p : List.of(buna, slow))
			h.assertTrue(PressurizerTests.pipes(p, Direction.SOUTH).fill(Chemical.MOLTEN_SODIUM.stack(10),
				FluidAction.EXECUTE) == 10 && p.coFeed().getAmount() == 10,
				"molten sodium should go in beside the butadiene, into its own tank");
		h.succeedWhen(() -> {
			h.assertTrue(buna.made().is(ModCar.POLYBUTADIENE.get()) && buna.made().getCount() == 2,
				"waiting for two bales of polybutadiene, made " + buna.made() + ", " + buna.job());
			h.assertTrue(buna.feed().isEmpty() && buna.coFeed().isEmpty(), "two bales should take all 250 mB of "
				+ "butadiene and 10 of sodium, left " + of(buna.feed()) + " and " + of(buna.coFeed()));
			h.assertTrue(dry.made().isEmpty() && dry.job() == Job.WAITING,
				"with no sodium it should wait for some, it is " + dry.job() + " and made " + dry.made());
			h.assertTrue(slow.made().isEmpty() && slow.job() == Job.TOO_SLOW,
				"at 128 RPM it should be too slow, it is " + slow.job() + " and made " + slow.made());
		});
	}

	/**
	 * Four zinc oxide and an alumina press into two zinc catalysts, and four polybutadiene mixed hot with sulfur cure
	 * into four rubber, as raw rubber does.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theCatalystPressesAndPolybutadieneCuresIntoRubber(GameTestHelper h) {
		var recipes = h.getLevel().getRecipeManager();
		var access = h.getLevel().registryAccess();
		for (String id : new String[] { "steel_furnace/butadiene", "pressurizing/polybutadiene" })
			h.assertTrue(recipes.byKey(McRemix.asResource(id)).isPresent(), "no recipe " + id);
		Recipe<?> pressed = recipes.byKey(McRemix.asResource("compacting/zinc_catalyst")).orElseThrow();
		h.assertTrue(pressed.getResultItem(access).is(ModCar.ZINC_CATALYST.get())
			&& pressed.getResultItem(access).getCount() == 2, "zinc oxide and alumina should press into two catalysts");
		Recipe<?> cured = recipes.byKey(McRemix.asResource("mixing/rubber_from_polybutadiene")).orElseThrow();
		h.assertTrue(cured.getResultItem(access).is(ModCar.RUBBER.get()) && cured.getResultItem(access).getCount() == 4,
			"polybutadiene should cure into four rubber, gives " + cured.getResultItem(access));
		h.assertTrue(cured.getIngredients().stream().filter(i -> i.test(ModCar.POLYBUTADIENE.asStack())).count() == 4,
			"it should take four polybutadiene");
		h.succeed();
	}

	/**
	 * Butadiene let loose sinks, as a gas twice as heavy as air does, and harms nothing that breathes it; beside a
	 * campfire it flashes, setting what stands in it alight.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void butadieneLetLooseSinksAndFlashesAtAFlame(GameTestHelper h) {
		BlockPos high = p(4, 6, 4), lit = p(11, 2, 11);
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, p(4, 2, 4));
		GlassLabTests.campfire(h, lit.east());
		ArmorStand burnt = h.spawn(EntityType.ARMOR_STAND, lit);
		double from = h.absoluteVec(Vec3.atBottomCenterOf(high)).y;
		PlasticsTests.letLoose(h, high, Chemical.BUTADIENE, 1000);
		PlasticsTests.letLoose(h, lit, Chemical.BUTADIENE, 1000);
		h.runAtTickTime(60, () -> {
			List<ButadieneCloud> sinking = CrudeOilTests.clouds(h, ButadieneCloud.class, high, 5);
			h.assertTrue(sinking.size() == 1, "butadiene let loose should hang as one cloud, there are "
				+ sinking.size());
			h.assertTrue(sinking.get(0).getY() < from - 1, "it should sink, from " + from + " it is at "
				+ sinking.get(0).getY());
			h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "butadiene should harm nothing that breathes it");
			h.assertTrue(CrudeOilTests.clouds(h, ButadieneCloud.class, lit, 2).isEmpty() && burnt.isOnFire(),
				"butadiene should flash at the campfire");
			h.succeed();
		});
	}
}
