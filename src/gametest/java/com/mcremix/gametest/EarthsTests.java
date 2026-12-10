package com.mcremix.gametest;

import static com.mcremix.gametest.ElectrolysisTests.amount;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.GlassLabTests.fluids;
import static com.mcremix.gametest.OldMetalsTests.count;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.column.SteelCondenserBlockEntity;
import com.mcremix.crucible.CrucibleRecipes;
import com.mcremix.earths.AnodeMetal;
import com.mcremix.earths.SacrificialAnodeBlock;
import com.mcremix.earths.SacrificialAnodeBlockEntity;
import com.mcremix.electrolysis.BoilingRecipe;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.Patina;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModSilicon;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The light metals (0.122.0), the second stage of collecting every element, on the picks of cards 24 to 29: bittern
 * left by boiling salt water, running off when it has nowhere to go; magnesium, calcium, strontium and barium split out
 * of their molten chlorides; potassium boiled out of sylvite by molten sodium in a Steel Furnace and cooled in a steel
 * condenser, going off in water harder than sodium; boron and beryllium freed by magnesium; sacrificial anodes keeping
 * the iron joined to them bright; and the gangue the veins and the rock salt now give up.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class EarthsTests {

	/** A mixing recipe of the mod's, by its path. */
	static BasinRecipe mixing(GameTestHelper h, String path) {
		if (ours(h, "mixing/" + path) instanceof BasinRecipe basin)
			return basin;
		throw new IllegalStateException("mixing/" + path + " should be a mixing recipe");
	}

	static boolean gives(ProcessingRecipe<?> recipe, Item item) {
		return recipe.getRollableResults().stream().map(ProcessingOutput::getStack).anyMatch(s -> s.is(item));
	}

	static boolean gives(ProcessingRecipe<?> recipe, Chemical chemical, int amount) {
		return recipe.getFluidResults().stream().anyMatch(f -> f.isFluidEqual(chemical.stack(1)) && f.getAmount() == amount);
	}

	static boolean takes(ProcessingRecipe<?> recipe, Item item) {
		return recipe.getIngredients().stream().anyMatch(i -> i.test(new ItemStack(item)));
	}

	static boolean takes(ProcessingRecipe<?> recipe, FluidStack fluid) {
		return recipe.getFluidIngredients().stream().anyMatch(f -> f.test(fluid) && f.getRequiredAmount() == fluid.getAmount());
	}

	/**
	 * Salt water boiled down in a heated basin leaves 25 mB of bittern beside each salt. A basin whose output tanks are
	 * full goes on boiling salt all the same and lets the bittern run off (card 26's pick), and the batch it is
	 * part-way through isn't lost when it does.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void boilingSaltWaterLeavesBittern(GameTestHelper h) {
		KilnTests.fedBurner(h, p(2, 2, 4), new ItemStack(Items.COAL));
		BasinBlockEntity boiled = ElectrolysisTests.basin(h, p(2, 3, 4), Chemical.SALT_WATER.stack(1000));
		KilnTests.fedBurner(h, p(8, 2, 4), new ItemStack(Items.COAL));
		BasinBlockEntity full = ElectrolysisTests.basin(h, p(8, 3, 4), Chemical.SALT_WATER.stack(1000));
		// both its output tanks hold a bucket of water already, so its bittern has nowhere to go
		CompoundTag tag = full.saveWithoutMetadata();
		ListTag outputs = tag.getList("OutputTanks", Tag.TAG_COMPOUND);
		h.assertTrue(outputs.size() == 2, "a basin should have two output tanks, the save has " + outputs.size());
		for (int i = 0; i < outputs.size(); i++)
			outputs.getCompound(i).put("TankContent", new FluidStack(Fluids.WATER, 1000).writeToNBT(new CompoundTag()));
		full.load(tag);
		var recipe = ours(h, "boiling/salt");
		h.assertTrue(recipe instanceof BoilingRecipe boiling && boiling.dry().getFluidResults().isEmpty()
			&& gives(boiling.dry(), ModItems.SALT.get()) && boiling.dry().getId().equals(boiling.getId()),
			"boiling salt with nowhere for its bittern should still make salt, as the same recipe");
		h.runAtTickTime(260, () -> {
			IFluidHandler tanks = ElectrolysisTests.fluids(boiled);
			h.assertTrue(KilnBasinTests.count(boiled.getOutputInventory(), ModItems.SALT.get()) == 1
				&& amount(tanks, Chemical.BITTERN) == 25, "a batch should leave a salt and 25 mB of bittern, has "
					+ amount(tanks, Chemical.BITTERN) + " mB");
			IFluidHandler crowded = ElectrolysisTests.fluids(full);
			h.assertTrue(KilnBasinTests.count(full.getOutputInventory(), ModItems.SALT.get()) == 1,
				"a basin with no room for bittern should still boil salt in 200 ticks");
			h.assertTrue(amount(crowded, Chemical.SALT_WATER) == 500 && amount(crowded, Chemical.BITTERN) == 0
				&& amount(crowded, new FluidStack(Fluids.WATER, 1)) == 2000,
				"its bittern should run off, and the water in its outputs stay");
			h.succeed();
		});
	}

	/**
	 * Bittern and slaked lime bring down magnesium hydroxide, which hydrochloric acid turns into the chloride; limestone,
	 * calcite or chalk fizz into calcium chloride; barite and celestine fire Searing into their sulfides, which the
	 * acid turns into chlorides, giving off hydrogen sulfide. Each chloride melts Hot into 100 mB, and each metal's ingot
	 * melts back into 90 mB.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theLightMetalsChloridesAreMadeAndMelted(GameTestHelper h) {
		FluidStack acid = Chemical.HYDROCHLORIC_ACID.stack(100);
		BasinRecipe hydroxide = mixing(h, "magnesium_hydroxide"), magnesium = mixing(h, "magnesium_chloride"),
			calcium = mixing(h, "calcium_chloride");
		h.assertTrue(takes(hydroxide, ModItems.SLAKED_LIME.get()) && takes(hydroxide, Chemical.BITTERN.stack(100))
			&& gives(hydroxide, ModEarths.MAGNESIUM_HYDROXIDE.get()), "bittern and slaked lime should give magnesium hydroxide");
		h.assertTrue(takes(magnesium, ModEarths.MAGNESIUM_HYDROXIDE.get()) && takes(magnesium, acid)
			&& gives(magnesium, ModEarths.MAGNESIUM_CHLORIDE.get()), "the acid should turn it into magnesium chloride");
		for (Item rock : List.of(Items.CALCITE, ModItems.CHALK.get()))
			h.assertTrue(takes(calcium, rock), "calcium chloride should be made from " + rock);
		h.assertTrue(takes(calcium, acid) && gives(calcium, ModEarths.CALCIUM_CHLORIDE.get())
			&& gives(calcium, Chemical.CARBON_DIOXIDE, 50), "limestone and the acid should give calcium chloride and CO2");
		for (var spar : Map.of(ModEarths.BARITE.get(), ModEarths.BARIUM_SULFIDE.get(), ModEarths.CELESTINE.get(),
			ModEarths.STRONTIUM_SULFIDE.get()).entrySet()) {
			var fired = KilnProcessing.find(h.getLevel(), new ItemStack(spar.getKey()));
			h.assertTrue(fired.isPresent() && fired.get().result().is(spar.getValue())
				&& fired.get().minHeat() == HeatLevel.SEARING, spar.getKey() + " should fire Searing into " + spar.getValue());
		}
		for (String metal : List.of("barium", "strontium")) {
			BasinRecipe chloride = mixing(h, metal + "_chloride");
			h.assertTrue(takes(chloride, acid) && gives(chloride, Chemical.HYDROGEN_SULFIDE, 50),
				metal + "'s sulfide and the acid should give off hydrogen sulfide");
		}
		Map<Item, Chemical> chlorides = Map.of(ModEarths.MAGNESIUM_CHLORIDE.get(), Chemical.MOLTEN_MAGNESIUM_CHLORIDE,
			ModEarths.CALCIUM_CHLORIDE.get(), Chemical.MOLTEN_CALCIUM_CHLORIDE, ModEarths.STRONTIUM_CHLORIDE.get(),
			Chemical.MOLTEN_STRONTIUM_CHLORIDE, ModEarths.BARIUM_CHLORIDE.get(), Chemical.MOLTEN_BARIUM_CHLORIDE);
		chlorides.forEach((item, melt) -> {
			var melting = CrucibleRecipes.melting(h.getLevel(), new ItemStack(item));
			h.assertTrue(melting.isPresent() && melting.get().getResult().isFluidEqual(melt.stack(1))
				&& melting.get().getResult().getAmount() == 100 && melting.get().getHeat() == HeatLevel.HOT,
				item + " should melt Hot into 100 mB of " + melt.id);
		});
		Map<Item, MoltenMetal> ingots = Map.of(ModEarths.MAGNESIUM_INGOT.get(), MoltenMetal.MAGNESIUM,
			ModEarths.CALCIUM_INGOT.get(), MoltenMetal.CALCIUM, ModEarths.STRONTIUM_INGOT.get(), MoltenMetal.STRONTIUM,
			ModEarths.BARIUM_INGOT.get(), MoltenMetal.BARIUM);
		ingots.forEach((ingot, metal) -> {
			var melting = CrucibleRecipes.melting(h.getLevel(), new ItemStack(ingot));
			h.assertTrue(melting.isPresent() && melting.get().getResult().isFluidEqual(metal.stack(1))
				&& melting.get().getResult().getAmount() == MoltenMetal.INGOT, ingot + " should melt into an ingot of "
					+ metal.id);
			h.assertTrue(metal.heat == HeatLevel.HOT, metal.id + " should melt Hot");
		});
		h.succeed();
	}

	/**
	 * An Electrolyser on the side of a basin of molten magnesium chloride splits it as it splits molten salt: 45 mB of
	 * molten magnesium for every 100 mB, so two batches make an ingot, and the chlorine escapes over the basin.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 900)
	public static void moltenMagnesiumChlorideSplitsIntoMagnesium(GameTestHelper h) {
		BlockPos basinAt = p(4, 2, 4), at = p(3, 2, 4), sourceAt = p(8, 2, 4);
		BasinBlockEntity basin = ElectrolysisTests.basin(h, basinAt, Chemical.MOLTEN_MAGNESIUM_CHLORIDE.stack(200));
		ElectrolysisTests.electrolyser(h, at, Direction.EAST);
		ElectrolysisTests.feed(h, at, ElectrolysisTests.electrode(), ElectrolysisTests.electrode());
		ElectrolysisTests.source(h, sourceAt, ElectrolysisTests.VOLTS);
		ElectrolysisTests.wireUp(h, sourceAt, at);
		IFluidHandler tanks = ElectrolysisTests.fluids(basin);
		h.succeedWhen(() -> {
			int metal = amount(tanks, MoltenMetal.MAGNESIUM.stack(1)), left = amount(tanks, Chemical.MOLTEN_MAGNESIUM_CHLORIDE);
			h.assertTrue(metal == MoltenMetal.INGOT && left == 0,
				"two batches should leave an ingot of molten magnesium and no chloride, there is " + metal + " mB and "
					+ left + " mB");
			h.assertTrue(amount(tanks, Chemical.CHLORINE) == 0 && ElectrolysisTests.anyChlorine(h),
				"the chlorine should escape over the basin as a cloud");
		});
	}

	/**
	 * Molten sodium piped into a Steel Furnace at Searing over sylvite takes its chlorine as molten salt and boils the
	 * potassium off as vapour, 50 mB of each metal and a sylvite for every batch; Hot is too cool to.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void moltenSodiumBoilsPotassiumOutOfSylvite(GameTestHelper h) {
		// fuel gas at 2 mB a tick burns Searing, coal tar at 1 mB a tick Hot
		SteelFurnaceBlockEntity searing = SteelFurnaceTests.fed(h, p(3, 2, 4), Chemical.FUEL_GAS.stack(2),
			Chemical.MOLTEN_SODIUM.stack(100));
		SteelFurnaceBlockEntity hot = SteelFurnaceTests.fed(h, p(9, 2, 4), Chemical.COAL_TAR.stack(1),
			Chemical.MOLTEN_SODIUM.stack(100));
		searing.insertIntoChamber(ModEarths.SYLVITE.asStack(3));
		hot.insertIntoChamber(ModEarths.SYLVITE.asStack(3));
		h.succeedWhen(() -> {
			h.assertTrue(searing.feed().isEmpty(), "waiting for the sodium to be worked, " + searing.job() + " at "
				+ searing.getHeat());
			h.assertTrue(searing.product(0).isFluidEqual(Chemical.POTASSIUM_VAPOUR.stack(1))
				&& searing.product(0).getAmount() == 100 && searing.product(1).isFluidEqual(Chemical.MOLTEN_SALT.stack(1))
				&& searing.product(1).getAmount() == 200, "100 mB of sodium should give 100 mB of potassium vapour and "
					+ "200 of molten salt, gave " + searing.product(0).getAmount() + " and " + searing.product(1).getAmount());
			h.assertTrue(searing.getChamberItem(0).is(ModEarths.SYLVITE.get()) && searing.getChamberItem(0).getCount() == 1,
				"two batches should use up two of the three sylvite, left " + searing.getChamberItem(0));
			h.assertTrue(hot.product(0).isEmpty() && hot.feed().getAmount() == 100,
				"Hot is too cool to boil potassium out, the Hot furnace made " + hot.product(0).getAmount() + " mB");
		});
	}

	/** Potassium vapour piped through a steel condenser cools into molten potassium. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aSteelCondenserCoolsPotassiumVapour(GameTestHelper h) {
		SteelCondenserBlockEntity condenser = ColumnTests.condenser(h, p(4, 2, 4), Direction.Axis.X, ColumnTests.water());
		h.assertTrue(fluids(condenser, Direction.WEST).fill(Chemical.POTASSIUM_VAPOUR.stack(500), FluidAction.EXECUTE) == 500,
			"an end should take potassium vapour");
		h.succeedWhen(() -> {
			FluidStack cooled = fluids(condenser, Direction.EAST).drain(1000, FluidAction.SIMULATE);
			h.assertTrue(ColumnTests.holds(cooled, Chemical.MOLTEN_POTASSIUM, 500),
				"waiting for the vapour to cool into 500 mB of molten potassium, the other end gives " + ColumnTests.of(cooled));
		});
	}

	/**
	 * Molten potassium meeting water goes off harder than sodium (card 28's pick): a pig the same way from each is hurt
	 * more by the potassium, and neither breaks the glass beside it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void potassiumGoesOffHarderThanSodium(GameTestHelper h) {
		BlockPos potassiumAt = p(4, 2, 4), sodiumAt = p(4, 2, 14);
		Mob[] pigs = new Mob[2];
		BlockPos[] at = { potassiumAt, sodiumAt };
		Chemical[] metals = { Chemical.MOLTEN_POTASSIUM, Chemical.MOLTEN_SODIUM };
		for (int i = 0; i < 2; i++) {
			h.setBlock(at[i].north(), Blocks.GLASS);
			h.setBlock(at[i].south(), Blocks.GLASS);
			pigs[i] = h.spawnWithNoFreeWill(EntityType.PIG, at[i].east(4));
		}
		for (int i = 0; i < 2; i++) {
			h.setBlock(at[i].west(), Blocks.WATER);
			h.setBlock(at[i], ModFluids.chemical(metals[i]).block().getDefaultState());
		}
		h.runAtTickTime(10, () -> {
			for (int i = 0; i < 2; i++) {
				h.assertTrue(!h.getBlockState(at[i]).is(ModFluids.chemical(metals[i]).block().get()),
					metals[i].id + " should have gone off");
				h.assertBlockPresent(Blocks.GLASS, at[i].north());
				h.assertBlockPresent(Blocks.GLASS, at[i].south());
			}
			float potassium = pigs[0].isAlive() ? pigs[0].getHealth() : 0, sodium = pigs[1].isAlive() ? pigs[1].getHealth() : 0;
			h.assertTrue(potassium < sodium, "the potassium should hurt its pig more: " + potassium + " health left to "
				+ sodium);
			h.succeed();
		});
	}

	/**
	 * Boron oxide and magnesium stirred over Searing heat leave crude boron, which hydrochloric acid washes into boron and
	 * magnesium chloride. Emerald fuses with soda ash at Blazing into beryl frit, water leaches beryllium hydroxide out
	 * of it, hydrofluoric acid turns that into the fluoride, and molten magnesium frees beryllium pebbles from it,
	 * leaving magnesium fluoride, which hot sulfuric acid turns back into hydrofluoric acid.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void magnesiumFreesBoronAndBeryllium(GameTestHelper h) {
		BasinRecipe crude = mixing(h, "crude_boron"), boron = mixing(h, "boron");
		h.assertTrue(crude.getRequiredHeat() == HeatCondition.HEATED && takes(crude, ModSilicon.BORON_OXIDE.get())
			&& takes(crude, ModEarths.MAGNESIUM_INGOT.get()) && gives(crude, ModEarths.CRUDE_BORON.get()),
			"boron oxide and magnesium should leave crude boron over Searing heat");
		h.assertTrue(takes(boron, ModEarths.CRUDE_BORON.get()) && takes(boron, Chemical.HYDROCHLORIC_ACID.stack(100))
			&& gives(boron, ModEarths.BORON.get()) && gives(boron, ModEarths.MAGNESIUM_CHLORIDE.get()),
			"the acid should wash crude boron into boron and magnesium chloride");
		BasinRecipe frit = mixing(h, "beryl_frit"), hydroxide = mixing(h, "beryllium_hydroxide"),
			fluoride = mixing(h, "beryllium_fluoride"), pebbles = mixing(h, "beryllium_pebbles"),
			back = mixing(h, "hydrofluoric_acid_from_magnesium_fluoride");
		h.assertTrue(frit.getRequiredHeat() == HeatCondition.SUPERHEATED && takes(frit, Items.EMERALD)
			&& gives(frit, ModEarths.BERYL_FRIT.get()), "emerald and soda ash should fuse into beryl frit at Blazing");
		h.assertTrue(takes(hydroxide, ModEarths.BERYL_FRIT.get()) && gives(hydroxide, ModEarths.BERYLLIUM_HYDROXIDE.get()),
			"water should leach beryllium hydroxide out of the frit");
		h.assertTrue(takes(fluoride, Chemical.HYDROFLUORIC_ACID.stack(250))
			&& gives(fluoride, ModEarths.BERYLLIUM_FLUORIDE.get()), "hydrofluoric acid should give beryllium fluoride");
		h.assertTrue(takes(pebbles, ModEarths.BERYLLIUM_FLUORIDE.get())
			&& takes(pebbles, MoltenMetal.MAGNESIUM.stack(MoltenMetal.INGOT)) && gives(pebbles, ModEarths.BERYLLIUM_PEBBLES.get())
			&& gives(pebbles, ModEarths.MAGNESIUM_FLUORIDE.get()),
			"an ingot of molten magnesium should free beryllium pebbles, leaving magnesium fluoride");
		h.assertTrue(back.getRequiredHeat() == HeatCondition.HEATED && takes(back, ModEarths.MAGNESIUM_FLUORIDE.get())
			&& gives(back, Chemical.HYDROFLUORIC_ACID, 250), "hot sulfuric acid should get the hydrofluoric acid back");
		h.succeed();
	}

	/**
	 * Wet iron pipes in an L, {@code east} of them east from {@code from} and then {@code south} more south from the
	 * last, with water beside each on the outside of the L: one run of pipe, each a step further along it.
	 */
	static List<BlockPos> wetPipes(GameTestHelper h, BlockPos from, int east, int south) {
		List<BlockPos> line = new ArrayList<>();
		Block iron = FluidPartTests.pipe(FluidPartMaterial.IRON);
		for (int i = 0; i < east; i++) {
			BlockPos at = from.east(i);
			h.setBlock(at, iron);
			h.setBlock(at.north(), Blocks.WATER);
			line.add(at);
		}
		BlockPos corner = from.east(east - 1);
		for (int i = 1; i <= south; i++) {
			BlockPos at = corner.south(i);
			h.setBlock(at, iron);
			h.setBlock(at.east(), Blocks.STONE);
			h.setBlock(at.west(), Blocks.WATER);
			line.add(at);
		}
		return line;
	}

	/** An anode bolted on top of {@code mount}. */
	static void anode(GameTestHelper h, BlockPos mount, Block anode) {
		h.setBlock(mount.above(), anode.defaultBlockState().setValue(SacrificialAnodeBlock.FACE, AttachFace.FLOOR));
	}

	static SacrificialAnodeBlockEntity anodeAt(GameTestHelper h, BlockPos mount) {
		return (SacrificialAnodeBlockEntity) h.getBlockEntity(mount.above());
	}

	static String goggles(SacrificialAnodeBlockEntity anode) {
		List<Component> lines = new ArrayList<>();
		anode.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}

	/**
	 * Bolted to iron, an anode keeps the iron and steel joined to it through metal bright out to its reach (card 29's
	 * pick), counting from the block it is on: 16 blocks on for magnesium and 8 for zinc. Wet pipes past its reach rust
	 * and those within it don't, while the anode takes the rust instead. It bolts onto a pipe, whose faces aren't whole,
	 * and on stone it keeps nothing. Goggles say how far it reaches.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void anAnodeKeepsTheIronJoinedToItBright(GameTestHelper h) {
		List<BlockPos> magnesium = wetPipes(h, p(0, 2, 3), 15, 5), zinc = wetPipes(h, p(0, 2, 10), 10, 2);
		BlockPos stone = p(1, 2, 14);
		h.setBlock(stone, Blocks.STONE);
		anode(h, magnesium.get(0), ModEarths.MAGNESIUM_ANODE.get());
		anode(h, zinc.get(0), ModEarths.ZINC_ANODE.get());
		anode(h, stone, ModEarths.ZINC_ANODE.get());
		h.assertBlockPresent(ModEarths.MAGNESIUM_ANODE.get(), magnesium.get(0).above());
		h.assertTrue(h.getBlockState(magnesium.get(0).above()).canSurvive(h.getLevel(),
			h.absolutePos(magnesium.get(0).above())), "an anode should bolt onto an iron pipe");
		// a tick for the anodes to take up their places and walk their metal
		h.runAtTickTime(2, () -> {
			SacrificialAnodeBlockEntity mg = anodeAt(h, magnesium.get(0)), zn = anodeAt(h, zinc.get(0)),
				onStone = anodeAt(h, stone);
			h.assertTrue(mg.count() == AnodeMetal.MAGNESIUM.reach + 1 && zn.count() == AnodeMetal.ZINC.reach + 1,
				"a magnesium anode should keep 16 pipes past its own bright and zinc 8, they keep " + mg.count() + " and "
					+ zn.count());
			h.assertTrue(onStone.count() == 0, "on stone an anode should keep nothing, it keeps " + onStone.count());
			h.assertTrue(goggles(mg).contains("[esoterra_core.goggles.anode.covers]")
				&& goggles(onStone).contains("[esoterra_core.goggles.anode.not_on_iron]"),
				"goggles should say how far an anode reaches, or that it isn't on iron: " + goggles(mg) + ", "
					+ goggles(onStone));
			RandomSource random = RandomSource.create(1220);
			List<BlockPos> all = new ArrayList<>(magnesium);
			all.addAll(zinc);
			for (int tick = 0; tick < 12; tick++)
				for (BlockPos pos : all)
					h.getBlockState(pos).randomTick(h.getLevel(), h.absolutePos(pos), random);
			for (int i = 0; i < magnesium.size(); i++) {
				Patina rust = PatinaTests.patina(h, magnesium.get(i));
				boolean kept = i <= AnodeMetal.MAGNESIUM.reach;
				h.assertTrue((rust == Patina.NONE) == kept,
					"magnesium's pipe " + i + " should " + (kept ? "stay bright" : "rust") + ", it is " + rust);
			}
			for (int i = 0; i < zinc.size(); i++) {
				Patina rust = PatinaTests.patina(h, zinc.get(i));
				boolean kept = i <= AnodeMetal.ZINC.reach;
				h.assertTrue((rust == Patina.NONE) == kept,
					"zinc's pipe " + i + " should " + (kept ? "stay bright" : "rust") + ", it is " + rust);
			}
			h.assertBlockPresent(ModEarths.MAGNESIUM_ANODE.get(), magnesium.get(0).above());
			h.assertBlockPresent(ModEarths.ZINC_ANODE.get(), zinc.get(0).above());
			h.succeed();
		});
	}

	/**
	 * Each step of rust an anode takes eats it a little: through its four looks it lasts about 160 steps of magnesium
	 * and 320 of zinc, half as long again as the iron would last, then it is gone, leaving the water it stood in. Mined,
	 * it keeps how worn it was.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void anAnodeIsEatenAwayAsItWorks(GameTestHelper h) {
		BlockPos mount = p(4, 2, 4), at = mount.above();
		h.setBlock(mount, Blocks.IRON_BLOCK);
		RandomSource random = RandomSource.create(1221);
		Map<Block, Integer> steps = new java.util.HashMap<>();
		for (Block metal : List.of(ModEarths.MAGNESIUM_ANODE.get(), ModEarths.ZINC_ANODE.get())) {
			int total = 0;
			for (int trial = 0; trial < 30; trial++) {
				BlockState fresh = metal.defaultBlockState().setValue(SacrificialAnodeBlock.FACE, AttachFace.FLOOR)
					.setValue(SacrificialAnodeBlock.WATERLOGGED, true);
				h.setBlock(at, fresh);
				SacrificialAnodeBlockEntity anode = (SacrificialAnodeBlockEntity) h.getBlockEntity(at);
				int taken = 0, wear = 0;
				while (h.getBlockState(at).is(metal) && taken < 20000) {
					int now = h.getBlockState(at).getValue(SacrificialAnodeBlock.WEAR);
					h.assertTrue(now >= wear, "an anode should only wear further");
					wear = now;
					anode.absorb(random);
					taken++;
				}
				h.assertTrue(h.getBlockState(at).is(Blocks.WATER) && wear == SacrificialAnodeBlock.LOOKS - 1,
					metal + " should be eaten through all its looks and leave its water, it left "
						+ h.getBlockState(at));
				total += taken;
			}
			steps.put(metal, total / 30);
		}
		int mg = steps.get(ModEarths.MAGNESIUM_ANODE.get()), zn = steps.get(ModEarths.ZINC_ANODE.get());
		h.assertTrue(mg > 700 && mg < 1350 && zn > 1400 && zn < 2700,
			"magnesium should last about 1,000 steps and zinc about 2,000, they lasted " + mg + " and " + zn);
		h.setBlock(at, ModEarths.MAGNESIUM_ANODE.getDefaultState().setValue(SacrificialAnodeBlock.FACE, AttachFace.FLOOR)
			.setValue(SacrificialAnodeBlock.WEAR, 2));
		List<ItemStack> mined = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(mined.size() == 1 && mined.get(0).is(ModEarths.MAGNESIUM_ANODE.asItem())
			&& mined.get(0).getTag() != null
			&& "2".equals(mined.get(0).getTag().getCompound("BlockStateTag").getString("wear")),
			"a mined anode should keep its wear, dropped " + mined + " " + (mined.isEmpty() ? "" : mined.get(0).getTag()));
		h.succeed();
	}

	/** The chance a crushing result of {@code item} rolls, 0 if there's none. */
	private static float chance(List<ProcessingOutput> results, Item item) {
		return (float) results.stream().filter(r -> r.getStack().is(item)).mapToDouble(r -> r.getChance()).sum();
	}

	/**
	 * Mined, rock salt now and then gives sylvite, and galena and sphalerite barite and celestine, never with Silk
	 * Touch; crushing turns them up more often.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void veinsAndRockSaltGiveTheEarthsOres(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE), silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		Block galena = ModOres.ore(Mineral.GALENA, Host.STONE), sphalerite = ModOres.ore(Mineral.SPHALERITE, Host.STONE);
		int sylvite = 0, barite = 0, celestine = 0, silky = 0;
		// 300 of each: at 3% for celestine from two ores, none at all would be a chance in a hundred million
		for (int i = 0; i < 300; i++) {
			for (Block ore : List.of(galena, sphalerite)) {
				h.setBlock(at, ore);
				List<ItemStack> drops = GT.breakWith(h, at, pickaxe.copy());
				barite += count(drops, ModEarths.BARITE.get());
				celestine += count(drops, ModEarths.CELESTINE.get());
			}
			h.setBlock(at, ModOres.ROCK_SALT.get());
			sylvite += count(GT.breakWith(h, at, pickaxe.copy()), ModEarths.SYLVITE.get());
		}
		for (int i = 0; i < 50; i++)
			for (Block block : List.of(galena, sphalerite, ModOres.ROCK_SALT.get())) {
				h.setBlock(at, block);
				List<ItemStack> drops = GT.breakWith(h, at, silk.copy());
				silky += count(drops, ModEarths.BARITE.get()) + count(drops, ModEarths.CELESTINE.get())
					+ count(drops, ModEarths.SYLVITE.get());
			}
		h.assertTrue(sylvite > 0, "rock salt should now and then give sylvite");
		h.assertTrue(barite > celestine && celestine > 0, "galena and sphalerite should give barite, and celestine "
			+ "more rarely: " + barite + " barite and " + celestine + " celestine");
		h.assertTrue(silky == 0, "Silk Touch should leave the gangue in the block, it gave " + silky);
		h.assertTrue(((ProcessingRecipe<?>) ours(h, "crushing/rock_salt")).getRollableResults().stream()
			.anyMatch(r -> r.getStack().is(ModEarths.SYLVITE.get()) && r.getChance() > .1f),
			"crushing rock salt should give sylvite more often");
		var crushed = ((ProcessingRecipe<?>) ours(h, "crushing/sphalerite_ore")).getRollableResults();
		float crushedBarite = chance(crushed, ModEarths.BARITE.get()), crushedCelestine = chance(crushed,
			ModEarths.CELESTINE.get());
		h.assertTrue(crushedBarite > .1f, "crushing sphalerite should give barite more often, not " + crushedBarite);
		h.assertTrue(crushedCelestine > .05f && crushedCelestine < crushedBarite, "crushing sphalerite should give "
			+ "celestine more often than mining it, and less often than barite, not " + crushedCelestine);
		h.succeed();
	}
}
