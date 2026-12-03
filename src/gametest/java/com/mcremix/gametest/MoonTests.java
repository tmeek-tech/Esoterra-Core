package com.mcremix.gametest;

import com.mcremix.flint.FlintTools;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.network.chat.Component;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModMoon;
import com.mcremix.registry.ModItems;
import com.mcremix.ores.Mineral;
import com.mcremix.ores.Host;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.fusion.FusionHeaterBlockEntity;
import java.util.Map;
import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.moon.Moon;
import com.mcremix.moon.MoonBiomeSource;
import com.mcremix.moon.MoonChunkGenerator;
import com.mcremix.moon.MoonTerrain;
import com.mcremix.oil.DieselEngineBlockEntity;
import com.mcremix.oil.GasolineEngineBlockEntity;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModOil;
import com.mojang.serialization.Lifecycle;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The moon (0.46.0) as a dimension: one vanilla doesn't count as an experiment, where things fall slowly, with its
 * biomes where its ground has them; and, with no air, where diesel engines burn only on oxygen piped in, nothing
 * weathers, a Furnace goes out and water boils off (0.46.1).
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class MoonTests {
	/** A world with the moon in it is made and opened without vanilla's experimental settings warning. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theMoonIsNoExperiment(GameTestHelper h) {
		Registry<LevelStem> stems = h.getLevel().getServer().registryAccess().registryOrThrow(Registries.LEVEL_STEM);
		h.assertTrue(stems.containsKey(Moon.STEM), "the moon should be one of the world's dimensions");
		h.assertTrue(stems.lifecycle(stems.get(Moon.STEM)) == Lifecycle.stable(),
			"the moon shouldn't count as experimental: " + stems.lifecycle(stems.get(Moon.STEM)));
		h.assertTrue(stems.registryLifecycle() == Lifecycle.stable(),
			"a world with the moon in it shouldn't count as experimental: " + stems.registryLifecycle() + ", "
				+ stems.keySet());
		h.succeed();
	}

	/**
	 * A dropped item and a thrown potion fall at a sixth of the speed on the moon. Each tick an item gains its gravity's
	 * pull and then keeps 98% of its speed, and a thrown thing keeps 99% and then gains its pull, so from rest either's
	 * gravity is its speed over the sum of what it has kept of each tick's pull. A potion has a gravity of its own.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void thingsFallSlowlyOnTheMoon(GameTestHelper h) {
		ServerLevel overworld = h.getLevel();
		ServerLevel moon = overworld.getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos over = h.absolutePos(p(2, 12, 2));
		ChunkPos chunk = new ChunkPos(over);
		moon.getChunk(chunk.x, chunk.z);
		moon.setChunkForced(chunk.x, chunk.z, true);
		// both in the one chunk kept loaded
		Vec3 high = new Vec3(chunk.getMinBlockX() + 4.5, moon.getMaxBuildHeight() - 16, chunk.getMinBlockZ() + 8.5);
		List<Entity> all = new ArrayList<>();
		h.startSequence()
			// all four set off together once the moon's chunk moves what is in it: one on Earth set off first lands
			// before those on the moon have fallen a while (0.46.1: in a full run the chunk can take a second or more)
			.thenWaitUntil(() -> h.assertTrue(moon.isPositionEntityTicking(BlockPos.containing(high)),
				"waiting for the moon's chunk to tick"))
			.thenExecute(() -> all.addAll(List.of(dropped(moon, high), dropped(overworld, Vec3.atCenterOf(over)),
				thrown(moon, high.add(8, 0, 0)), thrown(overworld, Vec3.atCenterOf(over).add(3, 0, 0)))))
			.thenWaitUntil(() -> {
				for (Entity entity : all)
					h.assertTrue(entity.tickCount >= 8, "everything should have fallen a while: " + entity);
			})
			.thenExecute(() -> {
				double there = gravity(all.get(0), .98, false), earth = gravity(all.get(1), .98, false);
				double potionThere = gravity(all.get(2), .99, true), potionEarth = gravity(all.get(3), .99, true);
				moon.setChunkForced(chunk.x, chunk.z, false);
				all.forEach(Entity::discard);
				h.assertTrue(Math.abs(earth - .04) < .002, "an item on Earth should fall as in vanilla: " + earth);
				h.assertTrue(Math.abs(there / earth - Moon.GRAVITY) < .01,
					"an item on the moon should fall at a sixth of Earth's gravity: " + there + " against " + earth);
				h.assertTrue(Math.abs(potionEarth - .05) < .002,
					"a potion on Earth should fall as in vanilla: " + potionEarth);
				h.assertTrue(Math.abs(potionThere / potionEarth - Moon.GRAVITY) < .01,
					"a potion on the moon should fall at a sixth of Earth's gravity: " + potionThere + " against "
						+ potionEarth);
			})
			.thenSucceed();
	}

	/**
	 * Far out where nothing is made yet, the moon's biome source answers from the world's own terrain, as /locate asks
	 * it: before anything here asks the generator for that terrain, which would tell the source its seed.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void moonBiomesFollowItsGround(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		MoonChunkGenerator generator = (MoonChunkGenerator) moon.getChunkSource().getGenerator();
		MoonBiomeSource source = (MoonBiomeSource) generator.getBiomeSource();
		RandomState random = moon.getChunkSource().randomState();
		List<Holder<Biome>> said = new ArrayList<>();
		for (int i = 0; i < 64; i++)
			said.add(source.getNoiseBiome(quart(400_000 + i * 600), 0, quart(-300_000 + i * 900), random.sampler()));
		MoonTerrain terrain = generator.terrain(random);
		int plains = 0;
		for (int i = 0; i < 64; i++) {
			Holder<Biome> ground = source.biomeAt(terrain, quart(400_000 + i * 600), quart(-300_000 + i * 900));
			h.assertTrue(said.get(i).equals(ground), "the biome at sample " + i + " should be the ground's: "
				+ said.get(i).unwrapKey() + ", not " + ground.unwrapKey());
			if (ground.unwrapKey().map(key -> key.location().getPath().contains("mare")).orElse(false))
				plains++;
		}
		h.assertTrue(plains > 0 && plains < 64, "the samples should take in both biomes: " + plains + " of 64 plains");
		h.succeed();
	}

	/**
	 * A place high over the moon, over this test's own place on Earth, in a chunk kept loaded and ticking for it until
	 * {@link #leave}: each test's place on Earth is a platform apart, so no two tests share one. The chunks round it are
	 * loaded at once too, as what a test sets near its chunk's edge can look into them: a jack o'lantern looking about it
	 * for a golem's iron throws on a chunk not loaded yet (0.47.2, where the tests' places moved).
	 */
	static BlockPos above(GameTestHelper h, ServerLevel moon) {
		BlockPos over = h.absolutePos(p(2, 2, 2));
		ChunkPos chunk = new ChunkPos(over);
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++)
				moon.getChunk(chunk.x + x, chunk.z + z);
		moon.setChunkForced(chunk.x, chunk.z, true);
		return new BlockPos(over.getX(), moon.getMaxBuildHeight() - 24, over.getZ());
	}

	/** Clears what a test put up over the moon and lets its chunk go. */
	static void leave(ServerLevel moon, BlockPos... placed) {
		for (BlockPos pos : placed)
			moon.removeBlock(pos, false);
		ChunkPos chunk = new ChunkPos(placed[0]);
		moon.setChunkForced(chunk.x, chunk.z, false);
	}

	/**
	 * A diesel engine on the moon burns only on oxygen piped in with its fuel (Taran, 0.46.1). With diesel but no oxygen
	 * it won't catch however long it is cranked, and its goggles say why; given 100 mB of oxygen it catches and burns a
	 * mB of it for every 2 of diesel, so it stalls after 200 mB, with diesel still in it, and stays stalled under the
	 * crank. On Earth it takes no oxygen and runs on the air.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void aDieselEngineOnTheMoonBurnsOnPipedOxygen(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos at = above(h, moon), crank = at.west();
		moon.setBlockAndUpdate(at, ModOil.DIESEL_ENGINE.getDefaultState()
			.setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
		moon.setBlockAndUpdate(crank, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.EAST));
		((CreativeMotorBlockEntity) moon.getBlockEntity(crank)).generatedSpeed.setValue(16);
		DieselEngineBlockEntity engine = (DieselEngineBlockEntity) moon.getBlockEntity(at);
		IFluidHandler back = GlassLabTests.fluids(engine, Direction.SOUTH);
		h.assertTrue(back.fill(Chemical.DIESEL.stack(1000), FluidAction.EXECUTE) == 1000, "it should take diesel there");

		DieselEngineBlockEntity onEarth = CrudeOilTests.engine(h, p(4, 2, 4), Chemical.DIESEL.stack(100), 16);
		h.assertTrue(GlassLabTests.fluids(onEarth, Direction.SOUTH).fill(Chemical.OXYGEN.stack(100),
			FluidAction.SIMULATE) == 0, "on Earth it should take no oxygen");
		int[] fuelAtStart = new int[1];
		h.startSequence()
			.thenExecuteAfter(DieselEngineBlockEntity.CRANK_TICKS * 2, () -> {
				h.assertTrue(onEarth.running(), "on Earth it should run on the air");
				h.assertTrue(!engine.running() && engine.cranked() == 0,
					"with no oxygen on the moon it should not catch, cranked " + engine.cranked());
				h.assertTrue(CrudeOilTests.goggles(engine).contains("[esoterra_core.goggles.diesel_engine.no_air]"),
					"its goggles should say it has no air: " + CrudeOilTests.goggles(engine));
				h.assertTrue(back.fill(Chemical.OXYGEN.stack(100), FluidAction.EXECUTE) == 100,
					"on the moon it should take oxygen at its back");
			})
			.thenWaitUntil(() -> h.assertTrue(engine.running(), "waiting for it to catch on the oxygen"))
			.thenExecute(() -> fuelAtStart[0] = engine.tank().getFluidAmount())
			.thenWaitUntil(() -> h.assertTrue(!engine.running(), "waiting for the oxygen to run out"))
			.thenExecuteAfter(DieselEngineBlockEntity.CRANK_TICKS + 5, () -> {
				int burnt = fuelAtStart[0] - engine.tank().getFluidAmount();
				String goggles = CrudeOilTests.goggles(engine);
				leave(moon, at, crank);
				h.assertTrue(engine.stall() == DieselEngineBlockEntity.Stall.NO_OXYGEN && !engine.running(),
					"it should have stalled for want of oxygen, and stay stalled under the crank: " + engine.stall());
				h.assertTrue(burnt >= 198 && burnt <= 202, "100 mB of oxygen should burn 200 mB of diesel, burnt " + burnt);
				h.assertTrue(engine.oxygen().isEmpty() && engine.tank().getFluidAmount() > 0,
					"the oxygen should be gone and diesel left: " + engine.tank().getFluidAmount() + " mB");
				h.assertTrue(goggles.contains("[esoterra_core.goggles.diesel_engine.stalled_no_oxygen]"),
					"its goggles should say it ran out of oxygen: " + goggles);
			})
			.thenSucceed();
	}

	/**
	 * A gasoline engine on the moon (0.55.0), given gasoline and a redstone signal but no oxygen, never turns over, and
	 * its goggles say why; given oxygen at its top it starts.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aGasolineEngineOnTheMoonStartsOnlyOnPipedOxygen(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos at = above(h, moon), key = at.north();
		moon.setBlockAndUpdate(at, ModOil.GASOLINE_ENGINE.getDefaultState()
			.setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
		GasolineEngineBlockEntity engine = (GasolineEngineBlockEntity) moon.getBlockEntity(at);
		IFluidHandler top = GlassLabTests.fluids(engine, Direction.UP);
		h.assertTrue(top.fill(Chemical.GASOLINE.stack(1000), FluidAction.EXECUTE) == 1000, "it should take gasoline");
		moon.setBlockAndUpdate(key, Blocks.REDSTONE_BLOCK.defaultBlockState());
		h.startSequence()
			.thenExecuteAfter(GasolineEngineBlockEntity.START_TICKS * 3, () -> {
				String said = GasolineTests.goggles(engine);
				h.assertTrue(engine.powered() && !engine.running() && engine.starting() == 0,
					"with no oxygen on the moon it should not turn over: powered " + engine.powered());
				h.assertTrue(said.contains("[esoterra_core.goggles.gasoline_engine.no_air]"),
					"its goggles should say it has no air: " + said);
				h.assertTrue(top.fill(Chemical.OXYGEN.stack(100), FluidAction.EXECUTE) == 100,
					"on the moon it should take oxygen at its top");
			})
			.thenWaitUntil(() -> h.assertTrue(engine.running(), "waiting for it to start on the oxygen"))
			.thenExecute(() -> leave(moon, at, key))
			.thenSucceed();
	}

	/**
	 * Nothing weathers on the moon, with no air (Taran, 0.46.1): vanilla's copper, Create's copper shingles and a
	 * copper pipe with its patina stay as they are through 300 random ticks, while the same copper block on Earth
	 * weathers.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void nothingWeathersOnTheMoon(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos at = above(h, moon);
		BlockState[] placed = { Blocks.COPPER_BLOCK.defaultBlockState(), Blocks.EXPOSED_COPPER.defaultBlockState(),
			WeatheringTests.block("create:copper_shingles").defaultBlockState(),
			AllBlocks.FLUID_PIPE.getDefaultState() };
		BlockPos[] spots = new BlockPos[placed.length];
		for (int i = 0; i < placed.length; i++) {
			spots[i] = at.east(2 * i);
			moon.setBlock(spots[i], placed[i], Block.UPDATE_ALL);
		}
		BlockPos earth = p(4, 2, 4);
		h.setBlock(earth, Blocks.COPPER_BLOCK);
		RandomSource random = RandomSource.create(5);
		for (int tick = 0; tick < 300; tick++) {
			for (BlockPos spot : spots)
				moon.getBlockState(spot).randomTick(moon, spot, random);
			h.getBlockState(earth).randomTick(h.getLevel(), h.absolutePos(earth), random);
		}
		BlockState[] after = new BlockState[spots.length];
		for (int i = 0; i < spots.length; i++)
			after[i] = moon.getBlockState(spots[i]);
		leave(moon, spots);
		for (int i = 0; i < spots.length; i++)
			h.assertTrue(after[i] == placed[i], placed[i] + " should not weather on the moon, it became " + after[i]);
		h.assertTrue(!h.getBlockState(earth).is(Blocks.COPPER_BLOCK), "the copper on Earth should have weathered");
		h.succeed();
	}

	/**
	 * A Furnace that reaches the moon lit, flown there on a rocket, goes out with no air, and its part-burnt fuel keeps
	 * its heat, to burn as hot once it is lit again back on Earth. A moon chunk just loaded may take a while to tick (it
	 * failed once in a full run, 0.47.1, checked after a fixed half second), so the test waits for it to go out.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aFurnaceGoingOutOnTheMoonKeepsItsFuelsHeat(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos at = above(h, moon);
		moon.setBlockAndUpdate(at, ModBlocks.KILN.getDefaultState());
		KilnBlockEntity kiln = (KilnBlockEntity) moon.getBlockEntity(at);
		CompoundTag lit = kiln.saveWithoutMetadata();
		lit.putBoolean("Lit", true);
		lit.putInt("BurnTime", 1600);
		lit.putInt("BurnTimeTotal", 1600);
		lit.putInt("FuelHeat", HeatLevel.HOT.ordinal());
		kiln.load(lit);
		h.succeedWhen(() -> {
			h.assertTrue(!kiln.isLit(), "with no air on the moon it should go out");
			CompoundTag saved = kiln.saveWithoutMetadata();
			h.assertTrue(saved.getInt("BurnTime") > 0, "its part-burnt fuel should still be in it");
			h.assertTrue(saved.getInt("FuelHeat") == HeatLevel.HOT.ordinal(), "the fuel should keep its heat, has "
				+ HeatLevel.byId(saved.getInt("FuelHeat")));
			leave(moon, at);
		});
	}

	/**
	 * Warm and cold water poured on the moon boil off, as plain water does there; on Earth they settle as water. A moon
	 * chunk just loaded may take a while to tick, so the test waits for it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void warmAndColdWaterBoilOffOnTheMoon(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos at = above(h, moon);
		Chemical[] waters = { Chemical.WARM_WATER, Chemical.COLD_WATER };
		BlockPos[] spots = { at, at.east(2) };
		for (int i = 0; i < spots.length; i++)
			moon.setBlockAndUpdate(spots[i], ModFluids.chemical(waters[i]).block().getDefaultState());
		BlockPos earth = p(4, 2, 4);
		for (Direction side : Direction.Plane.HORIZONTAL)
			h.setBlock(earth.relative(side), Blocks.STONE);
		h.setBlock(earth, ModFluids.chemical(Chemical.WARM_WATER).block().getDefaultState());
		h.succeedWhen(() -> {
			for (int i = 0; i < spots.length; i++)
				h.assertTrue(moon.getFluidState(spots[i]).isEmpty() && moon.getFluidState(spots[i].below()).isEmpty(),
					waters[i] + " should boil off on the moon");
			h.assertTrue(h.getBlockState(earth).is(Blocks.WATER), "warm water on Earth should settle as water");
			leave(moon, spots);
		});
	}

	/**
	 * Nothing set down burning on the moon stays lit, however it got there: a campfire a dispenser's flint and steel
	 * strikes goes out, a candle and a soul campfire set down lit (as a rocket landing them, or a burning arrow, sets
	 * them) go out, and a torch and a jack o'lantern drop (0.46.1: only one placed or lit by hand was stopped).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void nothingSetDownBurningOnTheMoonStaysLit(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos campfire = above(h, moon), dispenser = campfire.above(), power = dispenser.above();
		BlockPos shelf = campfire.east(3), candle = shelf.above(), soul = shelf.east(2), torch = shelf.south(2).above(),
			pumpkin = shelf.south(2).east(2);
		moon.setBlockAndUpdate(campfire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		moon.setBlockAndUpdate(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING,
			Direction.DOWN));
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		((DispenserBlockEntity) moon.getBlockEntity(dispenser)).setItem(0, flint);
		for (BlockPos under : new BlockPos[] { shelf, torch.below() })
			moon.setBlockAndUpdate(under, Blocks.STONE.defaultBlockState());
		moon.setBlockAndUpdate(candle, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true));
		moon.setBlockAndUpdate(soul, Blocks.SOUL_CAMPFIRE.defaultBlockState());
		moon.setBlockAndUpdate(torch, Blocks.TORCH.defaultBlockState());
		moon.setBlockAndUpdate(pumpkin, Blocks.JACK_O_LANTERN.defaultBlockState());
		h.runAtTickTime(2, () -> moon.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState()));
		h.runAtTickTime(20, () -> {
			BlockPos[] placed = { campfire, dispenser, power, shelf, candle, soul, torch.below(), torch, pumpkin };
			try {
				ItemStack struck = ((DispenserBlockEntity) moon.getBlockEntity(dispenser)).getItem(0);
				h.assertTrue(struck.getDamageValue() == 1, "the dispenser should have struck its flint and steel");
				h.assertFalse(moon.getBlockState(campfire).getValue(CampfireBlock.LIT), "the campfire should be out");
				h.assertFalse(moon.getBlockState(candle).getValue(CandleBlock.LIT), "the candle should be out");
				h.assertFalse(moon.getBlockState(soul).getValue(CampfireBlock.LIT), "the soul campfire should be out");
				h.assertTrue(HeatSources.heatOf(moon.getBlockState(soul)) == HeatLevel.COLD, "and give no heat");
				h.assertTrue(moon.getBlockState(torch).isAir() && moon.getBlockState(pumpkin).isAir(),
					"the torch and the jack o'lantern should have dropped");
				List<ItemEntity> drops = moon.getEntitiesOfClass(ItemEntity.class, new AABB(shelf).inflate(6));
				h.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Items.TORCH))
					&& drops.stream().anyMatch(item -> item.getItem().is(Items.JACK_O_LANTERN)),
					"as items: " + drops.stream().map(item -> item.getItem().toString()).toList());
				drops.forEach(Entity::discard);
			} finally {
				leave(moon, placed);
			}
			h.succeed();
		});
	}

	private static int quart(int block) {
		return QuartPos.fromBlock(block);
	}

	// ---------------------------------------------------------------- what the moon gives (0.54.0)

	/**
	 * The moon's own titanium ore: armalcolite at the hearts of the ilmenite beds under its plains, about a fifth of each
	 * bed and nowhere else, in smooth basalt alone. It wants an iron pickaxe, and crushes into rutile.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void armalcoliteLiesAtTheHeartsOfTheIlmeniteBeds(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		MoonChunkGenerator generator = (MoonChunkGenerator) moon.getChunkSource().getGenerator();
		MoonTerrain terrain = generator.terrain(moon.getChunkSource().randomState());
		int ilmenite = 0, armalcolite = 0;
		for (int x = 0; x < 240; x += 3)
			for (int z = 0; z < 240; z += 3)
				for (int depth = 0; depth < 16; depth++) {
					double bed = terrain.bed(x, 60 - depth, z, depth);
					if (depth < 3 || depth > 12)
						h.assertTrue(bed < 0, "no bed should lie " + depth + " down");
					if (bed > MoonTerrain.ARMALCOLITE)
						armalcolite++;
					else if (bed > MoonTerrain.ILMENITE)
						ilmenite++;
				}
		int beds = ilmenite + armalcolite;
		h.assertTrue(armalcolite > 0 && armalcolite * 8 > beds && armalcolite * 3 < beds,
			"about a fifth of the beds should be armalcolite: " + armalcolite + " of " + beds);
		BlockState ore = ModMoon.armalcoliteOre();
		h.assertTrue(ore.is(ModOres.ore(Mineral.ARMALCOLITE, Host.SMOOTH_BASALT)) && Mineral.ARMALCOLITE.hosts.equals(
			List.of(Host.SMOOTH_BASALT)), "armalcolite should be an ore in smooth basalt alone, is " + ore);
		BlockPos pos = p(4, 2, 4);
		h.setBlock(pos, ore);
		List<ItemStack> drops = GT.breakWith(h, pos, FlintTools.PICKAXE.asStack());
		h.assertTrue(drops.isEmpty(), "a flint pickaxe should get nothing out of it, gets " + drops);
		h.setBlock(pos, ore);
		drops = GT.breakWith(h, pos, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ModOres.ARMALCOLITE.get()) && drops.get(0).getCount() == 1,
			"an iron pickaxe should mine an armalcolite, gets " + drops);
		h.assertTrue(h.getLevel().getRecipeManager().byKey(McRemix.asResource("crushing/rutile_from_armalcolite"))
			.map(r -> r instanceof ProcessingRecipe<?> crushing && crushing.getRollableResults().get(0).getStack()
				.is(ModItems.RUTILE.get()) && crushing.getRollableResults().get(0).getStack().getCount() == 2)
			.orElse(false), "armalcolite should crush into two rutile");
		h.succeed();
	}

	/**
	 * Moon dust fired Hot is glass. Fired Blazing it gives off helium-3 too, the solar wind's of billions of years, more
	 * from the plains' dark dust; a Searing fire is not enough.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBlazingFireDrivesHeliumOutOfMoonDust(GameTestHelper h) {
		for (Map.Entry<Block, Integer> dust : Map.<Block, Integer>of(ModMoon.REGOLITH.get(), 10,
			ModMoon.DARK_REGOLITH.get(), 25).entrySet()) {
			KilnProcessing fired = KilnProcessing.find(h.getLevel(), new ItemStack(dust.getKey())).orElse(null);
			h.assertTrue(fired != null, dust.getKey() + " should fire in a kiln");
			for (HeatLevel heat : List.of(HeatLevel.HOT, HeatLevel.SEARING)) {
				KilnProcessing at = fired.at(heat);
				h.assertTrue(at.result().is(Items.GLASS) && at.byproduct().isEmpty(),
					dust.getKey() + " fired " + heat + " should give glass alone, gives " + at.result() + " and "
						+ at.byproduct().getAmount() + " mB");
			}
			KilnProcessing blazing = fired.at(HeatLevel.BLAZING);
			h.assertTrue(blazing.result().is(Items.GLASS) && blazing.byproduct().isFluidEqual(Chemical.HELIUM_3.stack(1))
				&& blazing.byproduct().getAmount() == dust.getValue(), dust.getKey() + " fired Blazing should give glass and "
					+ dust.getValue() + " mB of helium-3, gives " + blazing.result() + " and " + blazing.byproduct().getAmount()
					+ " mB of " + blazing.byproduct().getDisplayName().getString());
		}
		h.succeed();
	}

	/**
	 * Helium-3 burnt under a boiler with an engine to drive (Taran's card: fuel for a fusion heater): heat 4, two
	 * superheated blaze burners' worth, a mB at a time. Under nothing, or under a boiler with nothing to drive, it waits
	 * and burns none. It takes nothing but helium-3, and nothing through its top.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aFusionHeaterBoilsABoilerOnHelium3(GameTestHelper h) {
		BlockPos working = p(2, 2, 2), alone = p(7, 2, 2), idle = p(12, 2, 2);
		for (BlockPos pos : List.of(working, alone, idle)) {
			h.setBlock(pos, ModMoon.FUSION_HEATER.getDefaultState());
			FusionHeaterBlockEntity heater = heater(h, pos);
			IFluidHandler side = heater.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElse(null);
			h.assertTrue(side != null && side.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 0,
				"it should take no water");
			h.assertTrue(side.fill(Chemical.HELIUM_3.stack(100), FluidAction.EXECUTE) == 100, "it should take helium-3");
			h.assertFalse(heater.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent(),
				"nothing goes in through its top, where the boiler sits");
		}
		BoilerTests.boilerOn(h, working, true);
		BoilerTests.boilerOn(h, idle, false);
		h.succeedWhen(() -> {
			FusionHeaterBlockEntity burning = heater(h, working);
			h.assertTrue(burning.lit() && burning.fuel().getFluidAmount() < 100,
				"the heater under the working boiler should burn its helium-3, has " + burning.fuel().getFluidAmount());
			String heat = BoilerTests.boilerHeat(BoilerTests.tank(h, working.above()));
			h.assertTrue(heat.equals("4"), "it should boil the boiler at heat 4, is " + heat);
			h.assertTrue(goggles(burning).contains("[esoterra_core.goggles.fusion_heater.burning]"),
				"its goggles should say it burns: " + goggles(burning));
			for (BlockPos waiting : List.of(alone, idle))
				h.assertTrue(!heater(h, waiting).lit() && heater(h, waiting).fuel().getFluidAmount() == 100,
					"the heater at " + waiting + " should wait and burn nothing");
			h.assertTrue(BoilerTests.boilerHeat(BoilerTests.tank(h, idle.above())).equals("none"),
				"the boiler with nothing to drive should get no heat");
			h.assertTrue(goggles(heater(h, idle)).contains("[esoterra_core.goggles.fusion_heater.no_boiler]"),
				"and its heater should say why: " + goggles(heater(h, idle)));
		});
	}

	static FusionHeaterBlockEntity heater(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof FusionHeaterBlockEntity heater)
			return heater;
		h.fail("no fusion heater", pos);
		return null;
	}

	static String goggles(FusionHeaterBlockEntity heater) {
		List<Component> lines = new ArrayList<>();
		heater.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}

	private static ItemEntity dropped(ServerLevel level, Vec3 at) {
		ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE));
		item.setDeltaMovement(Vec3.ZERO);
		item.setNeverPickUp();
		item.setUnlimitedLifetime();
		level.addFreshEntity(item);
		return item;
	}

	private static ThrownPotion thrown(ServerLevel level, Vec3 at) {
		ThrownPotion potion = new ThrownPotion(level, at.x, at.y, at.z);
		potion.setItem(new ItemStack(Items.SPLASH_POTION));
		potion.setDeltaMovement(Vec3.ZERO);
		level.addFreshEntity(potion);
		return potion;
	}

	/**
	 * The gravity something fallen from rest must have had to be falling as fast as it is, keeping {@code drag} of its
	 * speed each tick, before its pull is added ({@code dragFirst}) or after.
	 */
	private static double gravity(Entity entity, double drag, boolean dragFirst) {
		double kept = 0, share = dragFirst ? 1 / drag : 1;
		for (int tick = 0; tick < entity.tickCount; tick++) {
			share *= drag;
			kept += share;
		}
		return -entity.getDeltaMovement().y / kept;
	}
}
