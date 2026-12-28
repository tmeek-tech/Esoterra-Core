package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;
import static com.mcremix.gametest.RefineryTests.chance;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FuelGasCloud;
import com.mcremix.fluids.OsmiumTetroxideCloud;
import com.mcremix.fluids.RutheniumTetroxideCloud;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.kiln.SteelFurnaceFuels;
import com.mcremix.ores.ElementCaves;
import com.mcremix.platinum.PalladiumMembrane;
import com.mcremix.platinum.PalladiumMembraneBlock;
import com.mcremix.platinum.PalladiumMembraneBlockEntity;
import com.mcremix.platinum.ThermocoupleBlock;
import com.mcremix.platinum.ThermocoupleBlockEntity;
import com.mcremix.platinum.Thermocouples;
import com.mcremix.registry.ModAir;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModPlatinum;
import com.mcremix.registry.ModRefinery;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * The platinum metals (0.126.0), the fifth stage of collecting every element, on the picks of cards 46 to 50: aqua
 * regia parts crude platinum into platinum, palladium and rhodium, one nugget in four leaving a black residue that gives
 * ruthenium (osmium and iridium too until 0.160.0, when they went to the moon's meteorites, MeteoriteTests); hydrogen in
 * a Steel Furnace runs over a salt or oxide lying in its chamber, or beside a tetroxide; the tetroxides let loose blind
 * and weaken; a thermocouple gives a redstone signal by the heat of what it is bolted to; a palladium membrane parts fuel
 * gas over heat and cracks with hydrogen in it cold; methane is a fuel.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PlatinumTests {

	/**
	 * The recipes, as the stage's routes need them: aqua regia of a part nitric acid to three hydrochloric; a crude
	 * nugget dissolved in a quarter bucket of it, heated, with a black residue one nugget in four; ammonium chloride
	 * bringing platinum's salt down, fired Hot into sponge giving chlorine off; a bucket of palladium liquor and ammonia
	 * in a vat giving palladium's salt and rhodium's liquor, boiled down to its salt; the residue fused with soda ash and
	 * saltpetre, stirred under chlorine into ruthenium tetroxide; nine sponges pressed hot into an ingot;
	 * platinum-rhodium and the wires; the thermocouple and the membrane crafted.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void thePlatinumRoutesAreInPlace(GameTestHelper h) {
		BasinRecipe regia = mixing(h, "aqua_regia");
		h.assertTrue(takes(regia, Chemical.NITRIC_ACID.stack(250)) && takes(regia, Chemical.HYDROCHLORIC_ACID.stack(750))
			&& gives(regia, Chemical.AQUA_REGIA, 1000), "a part nitric acid to three hydrochloric should be aqua regia");
		// out of Esoterra: Depths' platinum reef where its element caves are, which hold the other metals (ElementCavesTests)
		boolean caves = ElementCaves.there();
		BasinRecipe dissolved = mixing(h, caves ? "platinum_liquor_from_reef" : "platinum_liquor");
		h.assertTrue(takes(dissolved, ModAir.PLATINUM_NUGGET.get()) == !caves && takes(dissolved, Chemical.AQUA_REGIA.stack(250))
			&& gives(dissolved, Chemical.PLATINUM_LIQUOR, 250) && chance(dissolved, ModPlatinum.BLACK_RESIDUE.get()) == .25f
			&& dissolved.getRequiredHeat() == HeatCondition.HEATED, "a crude nugget should dissolve heated in a quarter "
				+ "bucket of aqua regia, leaving a black residue one time in four");
		BasinRecipe platinum = mixing(h, "platinum_salt");
		h.assertTrue(takes(platinum, ModRefinery.AMMONIUM_CHLORIDE.get()) && takes(platinum,
			Chemical.PLATINUM_LIQUOR.stack(250)) && gives(platinum, ModPlatinum.PLATINUM_SALT.get())
			&& gives(platinum, Chemical.PALLADIUM_LIQUOR, 250), "ammonium chloride should bring platinum's salt down, "
				+ "leaving palladium's liquor");
		KilnProcessing sponge = KilnProcessing.find(h.getLevel(), ModPlatinum.PLATINUM_SALT.asStack()).orElseThrow();
		h.assertTrue(sponge.result().is(ModPlatinum.PLATINUM_SPONGE.get()) && sponge.minHeat() == HeatLevel.HOT
			&& holds(sponge.byproduct(), Chemical.CHLORINE, 50), "platinum's salt should fire Hot into sponge, giving "
				+ "off 50 mB of chlorine");
		var palladium = (ProcessingRecipe<?>) ours(h, "vat_mixing/palladium_salt");
		h.assertTrue(takes(palladium, Chemical.PALLADIUM_LIQUOR.stack(1000)) && takes(palladium, Chemical.AMMONIA.stack(100))
			&& gives(palladium, ModPlatinum.PALLADIUM_SALT.get()) && gives(palladium, Chemical.RHODIUM_LIQUOR, 1000),
			"ammonia in a vat should bring palladium's salt down out of a bucket of its liquor, leaving rhodium's");
		KilnProcessing palladiumSponge = KilnProcessing.find(h.getLevel(), ModPlatinum.PALLADIUM_SALT.asStack())
			.orElseThrow();
		h.assertTrue(palladiumSponge.result().is(ModPlatinum.PALLADIUM_SPONGE.get())
			&& palladiumSponge.minHeat() == HeatLevel.HOT, "palladium's salt should fire Hot into sponge");
		var foil = (ProcessingRecipe<?>) ours(h, "pressing/palladium_foil");
		h.assertTrue(takes(foil, ModPlatinum.PALLADIUM_SPONGE.get()) && gives(foil, ModPlatinum.PALLADIUM_FOIL.get()),
			"a palladium sponge should press into a foil");
		var rhodium = (ProcessingRecipe<?>) ours(h, "boiling/rhodium_salt");
		h.assertTrue(takes(rhodium, Chemical.RHODIUM_LIQUOR.stack(1000)) && gives(rhodium, ModPlatinum.RHODIUM_SALT.get()),
			"a bucket of rhodium's liquor should boil down to its salt");
		BasinRecipe fused = mixing(h, "fused_residue");
		h.assertTrue(takes(fused, ModPlatinum.BLACK_RESIDUE.get()) && takes(fused, ModItems.SODA_ASH.get())
			&& takes(fused, com.mcremix.registry.ModDyes.SALTPETRE.get()) && fused.getRequiredHeat() == HeatCondition.HEATED,
			"the residue should fuse with soda ash and saltpetre in a heated basin");
		var tetroxide = (ProcessingRecipe<?>) ours(h, "vat_mixing/ruthenium_tetroxide");
		h.assertTrue(takes(tetroxide, ModPlatinum.FUSED_RESIDUE.get()) && takes(tetroxide, Chemical.CHLORINE.stack(50))
			&& gives(tetroxide, Chemical.RUTHENIUM_TETROXIDE, 25) && tetroxide.getFluidResults().size() == 1
			&& tetroxide.getRollableResults().isEmpty(), "the fused residue under chlorine should give off ruthenium's "
				+ "tetroxide and nothing else");
		h.assertTrue(Chemical.isGas(Chemical.OSMIUM_TETROXIDE.stack(1)) && Chemical.isGas(Chemical.RUTHENIUM_TETROXIDE
			.stack(1)) && Chemical.isGas(Chemical.METHANE.stack(1)), "the tetroxides and methane are gases");
		for (var metal : List.of(ModPlatinum.PLATINUM_SPONGE, ModPlatinum.PALLADIUM_SPONGE)) {
			var pressed = (ProcessingRecipe<?>) ours(h, "compacting/" + metal.getId().getPath().replace("sponge", "ingot"));
			h.assertTrue(pressed.getIngredients().size() == 9 && pressed.getRequiredHeat() == HeatCondition.HEATED,
				metal.getId() + ": nine sponges should press hot into an ingot");
		}
		var alloy = (ProcessingRecipe<?>) ours(h, "compacting/platinum_rhodium_ingot");
		h.assertTrue(takes(alloy, ModPlatinum.RHODIUM_SPONGE.get()) && gives(alloy, ModPlatinum.PLATINUM_RHODIUM_INGOT
			.get()), "a rhodium sponge pressed into platinum should make platinum-rhodium");
		for (var wire : List.of(ModPlatinum.PLATINUM_WIRE, ModPlatinum.PLATINUM_RHODIUM_WIRE)) {
			var coiled = (ProcessingRecipe<?>) ours(h, "coiling/" + wire.getId().getPath());
			h.assertTrue(coiled.getRollableResults().get(0).getStack().getCount() == 8, wire.getId()
				+ " should come 8 to an ingot");
		}
		ItemStack thermocouple = GT.craft(h, ModPlatinum.PLATINUM_WIRE.get(), ModPlatinum.PLATINUM_RHODIUM_WIRE.get(),
			ModItems.ALUMINA.get(), Items.REDSTONE);
		h.assertTrue(thermocouple.is(ModPlatinum.THERMOCOUPLE.asItem()), "the two wires, alumina and redstone should "
			+ "make a thermocouple, made " + thermocouple);
		h.assertTrue(h.getLevel().getRecipeManager().byKey(McRemix.asResource("crafting/palladium_membrane"))
			.filter(r -> r.getType() == RecipeType.CRAFTING).map(r -> ((CraftingRecipe) r)
				.getResultItem(h.getLevel().registryAccess()).is(ModPlatinum.PALLADIUM_MEMBRANE.asItem())).orElse(false),
			"a palladium membrane should be crafted");
		h.succeed();
	}

	// ---------------------------------------------------------------- hydrogen in the Steel Furnace

	/**
	 * Hydrogen piped into a Hot Steel Furnace runs over what lies in its chamber: over a rhodium salt it goes in first and
	 * leaves rhodium sponge in the tray, coming out as hydrogen chloride; over iridium oxide, iridium sponge and water.
	 * Beside osmium tetroxide, as its second fluid, it leaves osmium powder. With nothing in the chamber it still waits
	 * as the second fluid, for trichlorosilane (polysilicon).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void hydrogenTakesTheOxygenAndChlorineOutOfTheMetals(GameTestHelper h) {
		SteelFurnaceBlockEntity rhodium = overChamber(h, p(2, 2, 3), ModPlatinum.RHODIUM_SALT.asStack());
		SteelFurnaceBlockEntity iridium = overChamber(h, p(6, 2, 3), ModPlatinum.IRIDIUM_OXIDE.asStack());
		h.assertTrue(holds(rhodium.feed(), Chemical.HYDROGEN, 100) && holds(iridium.feed(), Chemical.HYDROGEN, 100),
			"over a salt or oxide in the chamber, hydrogen should go in first, " + of(rhodium.feed()) + " and "
				+ of(iridium.feed()));
		SteelFurnaceBlockEntity osmium = SteelFurnaceTests.fed(h, p(10, 2, 3), Chemical.WOOD_SPIRIT.stack(2),
			Chemical.OSMIUM_TETROXIDE.stack(25));
		h.assertTrue(SteelFurnaceTests.pipes(osmium).fill(Chemical.HYDROGEN.stack(100), FluidAction.EXECUTE) == 100
			&& holds(osmium.coFeed(), Chemical.HYDROGEN, 100), "hydrogen should go in beside osmium tetroxide");

		BlockPos waiting = p(2, 2, 8);
		h.setBlock(waiting, ModBlocks.STEEL_FURNACE.getDefaultState());
		SteelFurnaceBlockEntity polysilicon = SteelFurnaceTests.furnace(h, waiting);
		h.assertTrue(SteelFurnaceTests.pipes(polysilicon).fill(Chemical.HYDROGEN.stack(100), FluidAction.EXECUTE) == 100
			&& polysilicon.feed().isEmpty() && holds(polysilicon.coFeed(), Chemical.HYDROGEN, 100),
			"with nothing in the chamber, hydrogen should still wait as the second fluid, for trichlorosilane");

		h.succeedWhen(() -> {
			h.assertTrue(tray(h, rhodium, ModPlatinum.RHODIUM_SPONGE.get()) == 1
				&& holds(rhodium.product(0), Chemical.HYDROGEN_CHLORIDE, 200), "waiting for rhodium sponge and 200 mB "
					+ "of hydrogen chloride: " + rhodium.job() + " at " + rhodium.getHeat() + ", " + of(rhodium.product(0)));
			h.assertTrue(tray(h, iridium, ModPlatinum.IRIDIUM_SPONGE.get()) == 1
				&& iridium.product(0).getFluid().isSame(Fluids.WATER) && iridium.product(0).getAmount() == 100,
				"waiting for iridium sponge and 100 mB of water: " + iridium.job() + ", " + of(iridium.product(0)));
			h.assertTrue(tray(h, osmium, ModPlatinum.OSMIUM_POWDER.get()) == 1 && osmium.feed().isEmpty()
				&& osmium.coFeed().isEmpty(), "waiting for osmium powder: " + osmium.job() + " at " + osmium.getHeat());
			h.assertTrue(rhodium.getChamberItem(0).isEmpty() && iridium.getChamberItem(0).isEmpty(),
				"the salt and the oxide should be used up");
		});
	}

	/** A Steel Furnace burning wood spirit Hot, {@code lying} in its chamber, then 100 mB of hydrogen piped in. */
	private static SteelFurnaceBlockEntity overChamber(GameTestHelper h, BlockPos at, ItemStack lying) {
		h.setBlock(at, ModBlocks.STEEL_FURNACE.getDefaultState());
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.furnace(h, at);
		furnace.insertIntoChamber(lying);
		SteelFurnaceTests.pipes(furnace).fill(Chemical.HYDROGEN.stack(100), FluidAction.EXECUTE);
		h.onEachTick(() -> {
			SteelFurnaceTests.burner(furnace).fill(Chemical.WOOD_SPIRIT.stack(2), FluidAction.EXECUTE);
			SteelFurnaceTests.keepLit(furnace);
		});
		return furnace;
	}

	/** How many of {@code item} lie in the furnace's tray. */
	private static int tray(GameTestHelper h, SteelFurnaceBlockEntity furnace, net.minecraft.world.item.Item item) {
		IItemHandler tray = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST)
			.orElseThrow(IllegalStateException::new);
		int laid = 0;
		for (int slot = 0; slot < tray.getSlots(); slot++)
			if (tray.getStackInSlot(slot).is(item))
				laid += tray.getStackInSlot(slot).getCount();
		return laid;
	}

	// ---------------------------------------------------------------- the tetroxides and methane

	/**
	 * Osmium tetroxide let loose blinds what breathes it and hurts it a little (card 47's pick); ruthenium tetroxide
	 * weakens and dizzies. A powder's worth of either, 25 mB, is enough (0.160.0). Methane let loose is fuel gas's haze;
	 * it fuels a Steel Furnace and a hot blast stove.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 80)
	public static void theTetroxidesBlindAndWeakenAndMethaneBurns(GameTestHelper h) {
		BlockPos osmiumAt = p(3, 2, 3), rutheniumAt = p(10, 2, 3), methaneAt = p(6, 2, 9);
		Mob blinded = h.spawnWithNoFreeWill(EntityType.PIG, osmiumAt);
		Mob weakened = h.spawnWithNoFreeWill(EntityType.PIG, rutheniumAt);
		ServerLevel level = h.getLevel();
		OsmiumTetroxideCloud.release(level, h.absoluteVec(Vec3.atBottomCenterOf(osmiumAt)), 25);
		RutheniumTetroxideCloud.release(level, h.absoluteVec(Vec3.atBottomCenterOf(rutheniumAt)), 25);
		Gases.escape(level, h.absoluteVec(Vec3.atBottomCenterOf(methaneAt)), List.of(Chemical.METHANE.stack(500)));
		h.assertTrue(!level.getEntitiesOfClass(FuelGasCloud.class, new AABB(h.absolutePos(methaneAt)).inflate(2))
			.isEmpty(), "methane let loose should hang as fuel gas does");
		SteelFurnaceFuels.Fuel fuel = SteelFurnaceFuels.of(Chemical.METHANE.stack(1));
		h.assertTrue(fuel != null && fuel.ceiling() == HeatLevel.BLAZING, "methane should burn Blazing in a Steel "
			+ "Furnace");
		h.assertTrue(HotBlastStoveBlockEntity.Gas.of(Chemical.METHANE.stack(1)) == HotBlastStoveBlockEntity.Gas.METHANE,
			"methane should heat a hot blast stove");
		h.runAtTickTime(60, () -> {
			h.assertTrue(blinded.hasEffect(MobEffects.BLINDNESS) && blinded.hasEffect(MobEffects.POISON),
				"osmium tetroxide should blind the pig and hurt it");
			h.assertTrue(weakened.hasEffect(MobEffects.WEAKNESS) && weakened.hasEffect(MobEffects.CONFUSION),
				"ruthenium tetroxide should weaken and dizzy the pig");
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- the thermocouple

	/**
	 * A thermocouple reads what it is bolted to and gives 1 for every 100 C: on a magma block, Warm, 2; on a tank, the
	 * fluid in it, lava's heat, and nothing for water; a lamp beside it lights. It powers every side but the block it
	 * reads.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aThermocoupleGivesASignalByTheHeatItReads(GameTestHelper h) {
		BlockPos magma = p(2, 2, 2), onMagma = magma.above();
		h.setBlock(magma, Blocks.MAGMA_BLOCK);
		h.setBlock(onMagma, thermocouple(AttachFace.FLOOR, Direction.NORTH));

		BlockPos tank = p(6, 2, 4), onTank = tank.north(), lamp = onTank.west();
		h.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
		FluidPartTests.fill(h, tank, Fluids.LAVA, 1000);
		h.setBlock(onTank, thermocouple(AttachFace.WALL, Direction.NORTH));
		h.setBlock(lamp, Blocks.REDSTONE_LAMP);

		BlockPos water = p(10, 2, 4), onWater = water.north();
		h.setBlock(water, AllBlocks.FLUID_TANK.getDefaultState());
		FluidPartTests.fill(h, water, Fluids.WATER, 1000);
		h.setBlock(onWater, thermocouple(AttachFace.WALL, Direction.NORTH));

		int lava = Thermocouples.signal(Thermocouples.celsius(new FluidStack(Fluids.LAVA, 1)));
		h.assertTrue(lava >= 10, "lava should read 1000 C or more, reads a " + lava);
		h.succeedWhen(() -> {
			h.assertTrue(power(h, onMagma) == 2, "on magma, Warm, it should give 2, gives " + power(h, onMagma));
			h.assertTrue(power(h, onTank) == lava, "on a tank of lava it should give " + lava + ", gives "
				+ power(h, onTank));
			h.assertTrue(power(h, onWater) == 0 && ((ThermocoupleBlockEntity) h.getBlockEntity(onWater)).celsius() < 30,
				"on a tank of water it should give nothing");
			h.assertTrue(h.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "the lamp beside it should light");
			BlockState state = h.getBlockState(onTank);
			Direction toTank = ThermocoupleBlock.readFace(state);
			h.assertTrue(state.getSignal(h.getLevel(), h.absolutePos(onTank), toTank) == 0
				&& state.getSignal(h.getLevel(), h.absolutePos(onTank), Direction.EAST) == lava,
				"it should power every side but the block it reads");
		});
	}

	private static BlockState thermocouple(AttachFace face, Direction facing) {
		return ModPlatinum.THERMOCOUPLE.getDefaultState().setValue(BlockStateProperties.ATTACH_FACE, face)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
	}

	private static int power(GameTestHelper h, BlockPos at) {
		return h.getBlockState(at).getValue(ThermocoupleBlock.POWER);
	}

	// ---------------------------------------------------------------- the membrane

	/**
	 * Over lava, Hot, a membrane parts the fuel gas piped into an end at 4 mB a tick, half into hydrogen out of its top
	 * and half into methane out of its ends; its ends take only fuel gas, its top takes nothing, and its sides offer
	 * pipes nothing. Hot, hydrogen in it never cracks it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aHotMembranePartsFuelGasIntoHydrogenAndMethane(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		PalladiumMembraneBlockEntity membrane = membraneOver(h, at, Blocks.LAVA);
		IFluidHandler end = fluids(h, at, Direction.WEST), top = fluids(h, at, Direction.UP);
		h.assertTrue(end.fill(Chemical.FUEL_GAS.stack(1000), FluidAction.EXECUTE) == 1000, "an end should take fuel gas");
		h.assertTrue(end.fill(Chemical.HYDROGEN.stack(100), FluidAction.SIMULATE) == 0
			&& end.fill(Chemical.METHANE.stack(100), FluidAction.SIMULATE) == 0, "an end should take only fuel gas");
		h.assertTrue(top.fill(Chemical.FUEL_GAS.stack(100), FluidAction.SIMULATE) == 0, "its top should take nothing");
		h.assertTrue(fluids(h, at, Direction.NORTH) == null && fluids(h, at, Direction.DOWN) == null,
			"its sides and underneath should have nothing for a pipe");
		h.runAtTickTime(60, () -> h.assertTrue(membrane.splitting() == PalladiumMembrane.rate(HeatLevel.HOT),
			"over lava it should part " + PalladiumMembrane.rate(HeatLevel.HOT) + " mB a tick, parts "
				+ membrane.splitting() + " at " + membrane.heat()));
		h.succeedWhen(() -> {
			h.assertTrue(membrane.feed().isEmpty(), "waiting for the fuel gas to be parted, "
				+ membrane.feed().getAmount() + " mB left at " + membrane.heat());
			h.assertTrue(holds(top.drain(1000, FluidAction.SIMULATE), Chemical.HYDROGEN, 500), "500 mB of hydrogen "
				+ "should come out of the top, " + of(top.drain(1000, FluidAction.SIMULATE)));
			h.assertTrue(holds(fluids(h, at, Direction.EAST).drain(1000, FluidAction.SIMULATE), Chemical.METHANE, 500),
				"500 mB of methane should come out of the far end");
			h.assertFalse(PalladiumMembraneBlock.cracked(h.getBlockState(at)), "Hot, it should never crack");
		});
	}

	/**
	 * Over a magma block, Warm, below Hot, a membrane parts nothing, and fuel gas in it cracks it after five seconds;
	 * cracked, it takes nothing in. A palladium foil mends it, and is used up; on one not cracked, it says so. An empty
	 * membrane in the cold never cracks.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void hydrogenInAColdMembraneCracksItAndAFoilMendsIt(GameTestHelper h) {
		BlockPos at = p(3, 3, 4), empty = p(8, 3, 4);
		PalladiumMembraneBlockEntity membrane = membraneOver(h, at, Blocks.MAGMA_BLOCK);
		membraneOver(h, empty, Blocks.STONE);
		IFluidHandler end = fluids(h, at, Direction.WEST);
		h.assertTrue(end.fill(Chemical.FUEL_GAS.stack(100), FluidAction.EXECUTE) == 100, "a cold one still takes gas");
		h.runAtTickTime(PalladiumMembrane.CRACK_TICKS - 20, () -> {
			h.assertFalse(PalladiumMembraneBlock.cracked(h.getBlockState(at)), "it should take five seconds to crack");
			h.assertTrue(membrane.splitting() == 0 && membrane.brittle() > 0, "Warm, it should part nothing and be "
				+ "turning brittle, " + membrane.brittle());
		});
		h.runAtTickTime(PalladiumMembrane.CRACK_TICKS + 20, () -> {
			h.assertTrue(PalladiumMembraneBlock.cracked(h.getBlockState(at)), "it should have cracked");
			h.assertTrue(fluids(h, at, Direction.WEST).fill(Chemical.FUEL_GAS.stack(100), FluidAction.SIMULATE) == 0,
				"cracked, it should take nothing in");
			h.assertFalse(PalladiumMembraneBlock.cracked(h.getBlockState(empty)), "an empty one should never crack");
			TestPlayer player = GT.player(h, at.west(2));
			ItemStack foils = ModPlatinum.PALLADIUM_FOIL.asStack(2);
			GT.click(h, player, at, Direction.WEST, .5, foils);
			h.assertFalse(PalladiumMembraneBlock.cracked(h.getBlockState(at)), "a palladium foil should mend it");
			h.assertTrue(player.getMainHandItem().getCount() == 1, "mending it should use a foil, left "
				+ player.getMainHandItem());
			GT.click(h, player, empty, Direction.WEST, .5, player.getMainHandItem());
			h.assertTrue(player.getMainHandItem().getCount() == 1 && Keys.of(player.actionBar).contains(
				"esoterra_core.palladium_membrane.not_cracked"), "on one not cracked, it should say so and keep the "
					+ "foil: " + Keys.of(player.actionBar));
			h.succeed();
		});
	}

	/**
	 * Pumps work it as they would a tank: one pushes fuel gas from a creative tank into its west end, over lava; one
	 * draws its methane out of its east end into a tank, and one its hydrogen out of its top into a tank above.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void pumpsFeedAMembraneAndDrawItsGasesOff(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		PalladiumMembraneBlockEntity membrane = membraneOver(h, at, Blocks.LAVA);
		FluidPartTests.source(h, at.west(2), Chemical.FUEL_GAS.fluid());
		pump(h, at.west(), Direction.EAST);
		pump(h, at.east(), Direction.EAST);
		h.setBlock(at.east(2), AllBlocks.FLUID_TANK.getDefaultState());
		pump(h, at.above(), Direction.UP);
		h.setBlock(at.above(2), AllBlocks.FLUID_TANK.getDefaultState());
		// the two pumps along x turned by cogs on one shaft behind them, the one on top by a cog beside it
		BlockPos behind = at.south();
		h.setBlock(behind.west(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.X));
		h.setBlock(behind, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.X));
		h.setBlock(behind.east(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.X));
		GT.motor(h, behind.west(2), Direction.EAST, 32);
		h.setBlock(at.above().south(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Y));
		GT.motor(h, at.above().south().above(), Direction.DOWN, 32);
		h.succeedWhen(() -> {
			int methane = FluidPartTests.tankAt(h, at.east(2)).getTankInventory().getFluidAmount();
			int hydrogen = FluidPartTests.tankAt(h, at.above(2)).getTankInventory().getFluidAmount();
			h.assertTrue(methane >= 100 && hydrogen >= 100, "waiting for the pumps to draw off methane and hydrogen: "
				+ methane + " and " + hydrogen + " mB, " + membrane.feed().getAmount() + " mB of fuel gas in it at "
				+ membrane.heat());
			h.assertTrue(FluidPartTests.tankAt(h, at.east(2)).getTankInventory().getFluid().getFluid()
				.isSame(Chemical.METHANE.fluid()) && FluidPartTests.tankAt(h, at.above(2)).getTankInventory().getFluid()
					.getFluid().isSame(Chemical.HYDROGEN.fluid()), "methane should go east and hydrogen up");
		});
	}

	/**
	 * A membrane pushes what it parts into tanks set against it (card 51's pick): its hydrogen into one on its top, its
	 * methane into one at an end, and none into a tank of fuel gas at its other end, which holds only that. An odd mB
	 * of fuel gas is parted too, its odd half going with the methane, so none is left in it to crack it once the fire
	 * goes out.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aMembranePushesItsGasesIntoTanksSetAgainstIt(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		PalladiumMembraneBlockEntity membrane = membraneOver(h, at, Blocks.LAVA);
		for (BlockPos tank : new BlockPos[] { at.above(), at.east(), at.west() })
			h.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
		FluidPartTests.tankAt(h, at.west()).getTankInventory().fill(Chemical.FUEL_GAS.stack(1000), FluidAction.EXECUTE);
		h.assertTrue(fluids(h, at, Direction.WEST).fill(Chemical.FUEL_GAS.stack(999), FluidAction.EXECUTE) == 999,
			"an end should take fuel gas");
		h.succeedWhen(() -> {
			FluidStack up = FluidPartTests.tankAt(h, at.above()).getTankInventory().getFluid();
			FluidStack east = FluidPartTests.tankAt(h, at.east()).getTankInventory().getFluid();
			FluidStack west = FluidPartTests.tankAt(h, at.west()).getTankInventory().getFluid();
			h.assertTrue(membrane.feed().isEmpty() && membrane.through().isEmpty() && membrane.left().isEmpty(),
				"waiting for it to part all 999 mB and push it out: " + of(membrane.feed()) + ", "
					+ of(membrane.through()) + " and " + of(membrane.left()) + " left in it");
			h.assertTrue(holds(up, Chemical.HYDROGEN, 499) && holds(east, Chemical.METHANE, 500),
				"its hydrogen should be pushed up and its methane east: " + of(up) + " and " + of(east));
			h.assertTrue(holds(west, Chemical.FUEL_GAS, 1000), "the tank of fuel gas should take no methane: "
				+ of(west));
		});
	}

	/**
	 * Turned as a wrench turns it, a membrane's ends turn with it: what a pipe held of its old end lets go, the old end
	 * is a side with nothing for a pipe, and its new ends take fuel gas.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void turningAMembraneTurnsItsEnds(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		PalladiumMembraneBlockEntity membrane = membraneOver(h, at, Blocks.STONE);
		LazyOptional<IFluidHandler> held = membrane.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST);
		h.assertTrue(held.isPresent(), "along x, its west end should take a pipe");
		h.setBlock(at, h.getBlockState(at).setValue(PalladiumMembraneBlock.AXIS, Axis.Z));
		h.assertTrue(h.getBlockEntity(at) == membrane, "turning it should keep what is in it");
		h.assertFalse(held.isPresent(), "what a pipe held of its old end should let go");
		h.assertTrue(fluids(h, at, Direction.WEST) == null, "turned, its old end is a side with nothing for a pipe");
		IFluidHandler north = fluids(h, at, Direction.NORTH);
		h.assertTrue(north != null && north.fill(Chemical.FUEL_GAS.stack(100), FluidAction.SIMULATE) == 100,
			"turned, its north end should take fuel gas");
		h.succeed();
	}

	private static void pump(GameTestHelper h, BlockPos at, Direction facing) {
		h.setBlock(at, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, facing));
	}

	/**
	 * A membrane along x at {@code at}, over {@code under}, walled round with stone at the level under it so that lava
	 * there stays put.
	 */
	private static PalladiumMembraneBlockEntity membraneOver(GameTestHelper h, BlockPos at,
		net.minecraft.world.level.block.Block under) {
		BlockPos below = at.below();
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (h.getBlockState(below.relative(side)).isAir())
				h.setBlock(below.relative(side), Blocks.STONE);
		h.setBlock(below, under);
		h.setBlock(at, ModPlatinum.PALLADIUM_MEMBRANE.getDefaultState().setValue(PalladiumMembraneBlock.AXIS, Axis.X));
		if (h.getBlockEntity(at) instanceof PalladiumMembraneBlockEntity membrane)
			return membrane;
		h.fail("no membrane", at);
		return null;
	}

	/** What a pipe on {@code side} of the block at {@code at} would reach, or null. */
	private static IFluidHandler fluids(GameTestHelper h, BlockPos at, Direction side) {
		return h.getBlockEntity(at).getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
	}
}
