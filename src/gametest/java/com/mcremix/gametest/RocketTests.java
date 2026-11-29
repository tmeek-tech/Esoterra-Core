package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModRocket;
import com.mcremix.rocket.FlightComputerBlock;
import com.mcremix.rocket.FlightComputerBlockEntity;
import com.mcremix.rocket.RocketContraption;
import com.mcremix.rocket.RocketEngineBlock;
import com.mcremix.rocket.RocketEntity;
import com.mcremix.rocket.RocketPlan;
import com.mcremix.rocket.RocketSurvey;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.fluid.CombinedTankWrapper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The rocket (0.46.0): its sums, what its Flight Computer refuses to launch and says why, its countdown from a seat,
 * a whole flight to the moon and back down onto it, and its engine.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RocketTests {
	/**
	 * The test rocket, one block across: an engine, a copper tank of liquid oxygen on it, a steel tank of kerosene on
	 * that, and a seat on top with the Flight Computer beside it, facing east. Glued.
	 */
	static final BlockPos NOZZLE = p(7, 2, 7), CHAMBER = p(7, 3, 7), OXYGEN_TANK = p(7, 4, 7),
		KEROSENE_TANK = p(7, 5, 7), SEAT = p(7, 6, 7), COMPUTER = p(6, 6, 7);
	/** Enough for the moon with a little over: what the sums say it needs is about 4,100 and 7,400 mB. */
	static final int KEROSENE = 4_500, OXYGEN = 8_000;

	static Fluid kerosene() {
		return ModFluids.chemical(Chemical.KEROSENE).source().get();
	}

	static Fluid oxygen() {
		return ModFluids.chemical(Chemical.LIQUID_OXYGEN).source().get();
	}

	/** Builds the test rocket, with or without its engine, and fills its tanks. */
	static void build(GameTestHelper h, boolean engine, int kerosene, int oxygen) {
		if (engine) {
			h.setBlock(NOZZLE, ModRocket.ROCKET_ENGINE.getDefaultState());
			h.setBlock(CHAMBER, ModRocket.ROCKET_ENGINE.getDefaultState()
				.setValue(RocketEngineBlock.HALF, DoubleBlockHalf.UPPER));
		}
		h.setBlock(OXYGEN_TANK, AllBlocks.FLUID_TANK.getDefaultState());
		h.setBlock(KEROSENE_TANK, ModFluidBlocks.tank(FluidPartMaterial.STEEL).getDefaultState());
		h.setBlock(SEAT, AllBlocks.SEATS.get(DyeColor.WHITE).getDefaultState());
		h.setBlock(COMPUTER, ModRocket.FLIGHT_COMPUTER.getDefaultState().setValue(FlightComputerBlock.FACING,
			Direction.EAST));
		if (kerosene > 0)
			tank(h, KEROSENE_TANK).getTankInventory().fill(new FluidStack(kerosene(), kerosene), FluidAction.EXECUTE);
		if (oxygen > 0)
			tank(h, OXYGEN_TANK).getTankInventory().fill(new FluidStack(oxygen(), oxygen), FluidAction.EXECUTE);
		BlockPos from = h.absolutePos(engine ? NOZZLE : OXYGEN_TANK);
		BlockPos to = h.absolutePos(SEAT);
		// the glue's box runs from the rocket's lowest corner to past its highest, the computer's column included
		AABB box = new AABB(Math.min(from.getX(), h.absolutePos(COMPUTER).getX()), from.getY(), from.getZ(),
			to.getX() + 1, to.getY() + 1, to.getZ() + 1);
		h.getLevel().addFreshEntity(new SuperGlueEntity(h.getLevel(), box));
	}

	static FluidTankBlockEntity tank(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof FluidTankBlockEntity tank)
			return tank.getControllerBE();
		throw new IllegalStateException("no fluid tank at " + pos);
	}

	static RocketSurvey survey(GameTestHelper h) {
		return RocketSurvey.of(h.getLevel(), h.absolutePos(COMPUTER));
	}

	static List<String> problems(RocketSurvey survey) {
		List<String> keys = new ArrayList<>();
		for (RocketSurvey.Problem problem : survey.problems)
			keys.add(problem.key());
		return keys;
	}

	/** Sits {@code rider} in the rocket's seat. */
	static void seat(GameTestHelper h, Entity rider) {
		SeatBlock.sitDown(h.getLevel(), h.absolutePos(SEAT), rider);
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void rocketSumsAddUp(GameTestHelper h) {
		// the rocket equation both ways
		double mass = 12_000, propellant = 10_000;
		double dv = RocketPlan.deltaV(mass, propellant);
		h.assertTrue(Math.abs(dv - RocketPlan.EXHAUST_SPEED * Math.log(mass / (mass - propellant))) < 1e-6,
			"delta-v isn't the rocket equation's: " + dv);
		h.assertTrue(Math.abs(RocketPlan.propellantFor(mass, dv) - propellant) < 1e-6,
			"propellant for a delta-v doesn't undo the delta-v of that propellant");
		// kerosene and oxygen burn at the mixture: the one short sets what burns
		double both = RocketPlan.usable(1_000, 10_000);
		h.assertTrue(Math.abs(both - 1_000 * RocketPlan.KEROSENE_DENSITY * (1 + RocketPlan.MIXTURE)) < 1e-6,
			"short of kerosene, kerosene should set what burns: " + both);
		h.assertTrue(Math.abs(RocketPlan.keroseneIn(both) - 1_000) < 1e-6,
			"the kerosene in what burns isn't what there was: " + RocketPlan.keroseneIn(both));
		// a ten second burn of one engine takes 73 mB of kerosene and 130 mB of oxygen a second
		h.assertTrue(Math.abs(RocketPlan.KEROSENE_PER_TICK * 20 - 72.6) < 0.1
			&& Math.abs(RocketPlan.OXYGEN_PER_TICK * 20 - 130.4) < 0.1, "burn rates: "
				+ RocketPlan.KEROSENE_PER_TICK * 20 + " and " + RocketPlan.OXYGEN_PER_TICK * 20 + " mB/s");

		// the test rocket's trip: off the ground, a soft landing, and about 6,000 m/s
		RocketPlan.Forecast trip = RocketPlan.forecast(12_400, 1, 64, RocketPlan.Route.OUT);
		h.assertTrue(trip.lifts(), "a 12 tonne rocket on one engine should lift off");
		h.assertTrue(Math.abs(trip.deltaV() - RocketPlan.TO_MOON) < 100,
			"the trip to the moon should take about " + RocketPlan.TO_MOON + " m/s: " + trip.deltaV());
		h.assertTrue(trip.touchdown() <= RocketPlan.TOUCHDOWN + 0.5,
			"the landing should be soft: it hits at " + trip.touchdown() + " m/s");
		h.assertTrue(trip.burnt() < 12_400 - 1_500, "it burns more than all its fuel: " + trip.burnt());
		// too heavy for its engines: it never leaves
		h.assertFalse(RocketPlan.forecast(60_000, 1, 64, RocketPlan.Route.OUT).lifts(),
			"60 tonnes on one engine (thrust to weight 1.02) shouldn't lift off");
		h.assertTrue(RocketPlan.forecast(60_000, 1, 64, RocketPlan.Route.HOME).lifts(),
			"60 tonnes on one engine lifts off the moon");
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void flightComputerSaysWhatsMissing(GameTestHelper h) {
		build(h, false, 0, 0);
		h.runAfterDelay(2, () -> {
			RocketSurvey bare = survey(h);
			List<String> keys = problems(bare);
			h.assertTrue(keys.contains("no_engine") && keys.contains("no_crew"),
				"a rocket with no engine and nobody aboard should say so: " + keys);
			h.assertFalse(bare.canLaunch(), "it shouldn't launch");
			h.assertTrue(bare.blocks == 4, "it should be the two tanks, the seat and the computer: " + bare.blocks);

			build(h, true, 0, 0);
			h.runAfterDelay(2, () -> {
				RocketSurvey dry = survey(h);
				List<String> dryKeys = problems(dry);
				h.assertTrue(dry.engines == 1 && dryKeys.contains("short") && !dryKeys.contains("no_engine"),
					"an engine with empty tanks is short of fuel: " + dryKeys);
				// the engine's two halves weigh a tonne, the copper tank 160 kg, the steel one 140, the seat 20 and
				// the computer 100
				h.assertTrue(Math.abs(dry.dry - 1_420) < 1, "its blocks should weigh 1,420 kg: " + dry.dry);
				h.succeed();
			});
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void fullRocketIsReadyWithSomeoneAboard(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		h.runAfterDelay(2, () -> {
			RocketSurvey empty = survey(h);
			h.assertTrue(problems(empty).equals(List.of("no_crew", "spare_kerosene")) || problems(empty).equals(
				List.of("no_crew")), "fuelled, it only wants a crew: " + problems(empty));
			h.assertTrue(empty.kerosene == KEROSENE && empty.oxygen == OXYGEN,
				"it should count its fuel: " + empty.kerosene + ", " + empty.oxygen);

			TestPlayer player = GT.player(h, SEAT.east());
			seat(h, player);
			RocketSurvey ready = survey(h);
			h.assertTrue(ready.canLaunch(), "with someone in its seat it should launch: " + problems(ready));
			h.assertTrue(ready.trip == RocketSurvey.Trip.TO_MOON, "from Earth it flies to the moon: " + ready.trip);
			h.assertTrue(ready.players == 1 && ready.seated == 1, "one player aboard: " + ready.players);
			h.assertTrue(ready.deltaV() >= ready.needed(), "its fuel should cover the trip: " + ready.deltaV()
				+ " of " + ready.needed() + " m/s");
			h.assertTrue(problems(ready).contains("one_way"),
				"fuelled for one way, it should warn it can't come home: " + problems(ready));
			h.assertTrue(ready.forecast.equals(RocketPlan.forecast(ready.mass(), ready.engines,
				h.absolutePos(COMPUTER).getY(), ready.trip.route())),
				"its sums should climb from the computer's height, as the flight does: " + ready.forecast);
			double mass = ready.mass();
			double expected = 1_420 + KEROSENE * 0.8 + OXYGEN * 1.141 + 100;
			h.assertTrue(Math.abs(mass - expected) < 1, "its mass: " + mass + " kg, not " + expected);

			List<Component> lines = new ArrayList<>();
			((FlightComputerBlockEntity) h.getBlockEntity(COMPUTER)).addToGoggleTooltip(lines, true);
			player.stopRiding();
			h.succeed();
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void tooHeavyOrBlockedWontLaunch(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		// a lid over the rocket
		h.setBlock(SEAT.above(3), AllBlocks.ANDESITE_CASING.getDefaultState());
		h.runAfterDelay(2, () -> {
			List<String> keys = problems(survey(h));
			h.assertTrue(keys.contains("blocked"), "something over it should stop it: " + keys);
			h.setBlock(SEAT.above(3), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			// fifty tonnes of iron in its cargo: thrust to weight under 1.1
			for (int i = 0; i < 6; i++)
				h.setBlock(p(8, 2 + i, 7), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
			h.getLevel().addFreshEntity(new SuperGlueEntity(h.getLevel(),
				new AABB(h.absolutePos(p(7, 2, 7))).minmax(new AABB(h.absolutePos(p(8, 7, 7))))));
			h.runAfterDelay(2, () -> {
				List<String> heavy = problems(survey(h));
				h.assertTrue(heavy.contains("too_heavy"), "47 tonnes of iron should be too much: " + heavy);
				h.succeed();
			});
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void engineFiringIntoTheRocketWontLaunch(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		// a block under the nozzle, glued on
		h.setBlock(NOZZLE.below(), AllBlocks.ANDESITE_CASING.getDefaultState());
		h.getLevel().addFreshEntity(new SuperGlueEntity(h.getLevel(),
			new AABB(h.absolutePos(NOZZLE.below())).minmax(new AABB(h.absolutePos(NOZZLE)))));
		h.runAfterDelay(2, () -> {
			List<String> keys = problems(survey(h));
			h.assertTrue(keys.contains("fires_into"), "an engine firing into the rocket should stop it: " + keys);
			// a leg reaching under the nozzle two blocks down, with air between: the flame still plays on it
			h.setBlock(NOZZLE.below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			for (BlockPos leg : List.of(NOZZLE.east(), NOZZLE.east().below(), NOZZLE.east().below(2), NOZZLE.below(2)))
				h.setBlock(leg, AllBlocks.ANDESITE_CASING.getDefaultState());
			h.getLevel().addFreshEntity(new SuperGlueEntity(h.getLevel(),
				new AABB(h.absolutePos(NOZZLE.below(2))).minmax(new AABB(h.absolutePos(NOZZLE.east())))));
			h.runAfterDelay(2, () -> {
				List<String> leg = problems(survey(h));
				h.assertTrue(leg.contains("fires_into"), "an engine firing onto its own leg should stop it: " + leg);
				h.succeed();
			});
		});
	}

	/** The crossing's burn takes all it needs of both, or nothing: never one without the other to burn it with. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void crossingBurnsAllOrNothing(GameTestHelper h) {
		FluidTank kerosene1 = new FluidTank(1_000), kerosene2 = new FluidTank(1_000), oxygen = new FluidTank(1_000);
		kerosene1.fill(new FluidStack(kerosene(), 30), FluidAction.EXECUTE);
		kerosene2.fill(new FluidStack(kerosene(), 30), FluidAction.EXECUTE);
		oxygen.fill(new FluidStack(oxygen(), 40), FluidAction.EXECUTE);
		CombinedTankWrapper tanks = new CombinedTankWrapper(kerosene1, oxygen, kerosene2);
		h.assertFalse(RocketEntity.burnAll(tanks, 50, 50), "50 mB of oxygen isn't aboard");
		h.assertTrue(kerosene1.getFluidAmount() + kerosene2.getFluidAmount() == 60 && oxygen.getFluidAmount() == 40,
			"short of oxygen, it should burn nothing: " + (kerosene1.getFluidAmount() + kerosene2.getFluidAmount())
				+ " and " + oxygen.getFluidAmount() + " mB left");
		h.assertFalse(RocketEntity.burnAll(tanks, 70, 10), "70 mB of kerosene isn't aboard, in two tanks of 30");
		h.assertTrue(RocketEntity.burnAll(tanks, 50, 40), "50 and 40 mB are aboard");
		h.assertTrue(kerosene1.getFluidAmount() + kerosene2.getFluidAmount() == 10 && oxygen.isEmpty(),
			"it should have burnt 50 of kerosene from both tanks and all the oxygen");
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void countdownFromTheSeatLaunchesIt(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		h.runAfterDelay(2, () -> {
			TestPlayer player = GT.player(h, SEAT.east());
			seat(h, player);
			FlightComputerBlockEntity computer = (FlightComputerBlockEntity) h.getBlockEntity(COMPUTER);
			GT.click(h, player, COMPUTER, Direction.UP, 1, net.minecraft.world.item.ItemStack.EMPTY);
			h.assertTrue(computer.countdown() == FlightComputerBlockEntity.COUNTDOWN,
				"using it from the seat should start the count: " + computer.countdown() + ", "
					+ player.actionBar.stream().map(Keys::of).toList());
			h.runAfterDelay(FlightComputerBlockEntity.COUNTDOWN - FlightComputerBlockEntity.IGNITION + 5, () -> {
				BlockState nozzle = h.getBlockState(NOZZLE);
				h.assertTrue(RocketEngineBlock.isLit(nozzle), "the engine should light three seconds out");
				h.assertTrue(HeatSources.heatOf(nozzle) == HeatLevel.BLAZING, "a burning engine is Blazing");
			});
			h.runAfterDelay(FlightComputerBlockEntity.COUNTDOWN + 20, () -> {
				h.assertBlockNotPresent(ModRocket.FLIGHT_COMPUTER.get(), COMPUTER);
				h.assertBlockNotPresent(ModRocket.ROCKET_ENGINE.get(), NOZZLE);
				List<RocketEntity> rockets = h.getLevel().getEntitiesOfClass(RocketEntity.class,
					new AABB(h.absolutePos(COMPUTER)).inflate(4, 400, 4));
				h.assertTrue(rockets.size() == 1, "one rocket should be climbing: " + rockets.size());
				RocketEntity rocket = rockets.get(0);
				h.assertTrue(rocket.getY() > h.absolutePos(COMPUTER).getY() + 10,
					"a second after lift-off it should be well up: " + rocket.getY());
				h.assertTrue(rocket.getPassengers().contains(player), "its pilot should be aboard");
				h.assertTrue(rocket.throttle() == 1, "it climbs on full power: " + rocket.throttle());
				player.stopRiding();
				rocket.discard();
				h.succeed();
			});
		});
	}

	/**
	 * A whole flight: lift-off, the climb to the edge of space, the crossing to the moon and the landing there, with a
	 * husk (which needs no air and doesn't burn in the sun) in its seat. Launched straight from the computer's sums,
	 * as the count would at zero: only a player can start a count, and a test has none to send to the moon.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 3_000)
	public static void rocketFliesToTheMoonAndLands(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		ServerLevel overworld = h.getLevel();
		ServerLevel moon = overworld.getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		Husk husk = EntityType.HUSK.create(overworld);
		BlockPos seatAt = h.absolutePos(SEAT);
		husk.moveTo(seatAt.getX() + .5, seatAt.getY() + .5, seatAt.getZ() + .5);
		husk.setNoAi(true);
		husk.setPersistenceRequired();
		overworld.addFreshEntity(husk);
		UUID crew = husk.getUUID();
		BlockPos computerAt = h.absolutePos(COMPUTER);
		h.runAfterDelay(2, () -> {
			seat(h, husk);
			RocketSurvey survey = survey(h);
			h.assertTrue(problems(survey).equals(List.of("no_crew")),
				"a husk isn't crew, but nothing else should be wrong: " + problems(survey));
			RocketContraption contraption = new RocketContraption();
			try {
				h.assertTrue(contraption.assemble(overworld, computerAt), "the rocket should assemble");
			} catch (Exception e) {
				h.fail("the rocket wouldn't assemble: " + e);
			}
			contraption.removeBlocksFromWorld(overworld, BlockPos.ZERO);
			RocketEntity rocket = RocketEntity.launch(overworld, contraption, survey);
			overworld.addFreshEntity(rocket);
			// a second husk aboard with no seat of its own, as a command can put one
			Husk stowaway = EntityType.HUSK.create(overworld);
			stowaway.moveTo(rocket.getX(), rocket.getY(), rocket.getZ());
			stowaway.setNoAi(true);
			stowaway.setPersistenceRequired();
			overworld.addFreshEntity(stowaway);
			h.assertTrue(stowaway.startRiding(rocket, true), "a second husk should get aboard");
			UUID stowed = stowaway.getUUID();
			int[] ticks = { 0 };
			h.succeedWhen(() -> {
				ticks[0]++;
				// down on the moon, in blocks again, over the same spot
				moon.getChunk(computerAt.getX() >> 4, computerAt.getZ() >> 4);
				BlockPos landed = null;
				for (int y = moon.getMaxBuildHeight() - 1; y > moon.getMinBuildHeight(); y--) {
					BlockPos at = new BlockPos(computerAt.getX(), y, computerAt.getZ());
					if (moon.getBlockState(at).is(ModRocket.FLIGHT_COMPUTER.get())) {
						landed = at;
						break;
					}
				}
				h.assertTrue(landed != null, "the rocket should be down on the moon");
				BlockPos nozzle = landed.offset(NOZZLE.subtract(COMPUTER));
				h.assertTrue(moon.getBlockState(nozzle).is(ModRocket.ROCKET_ENGINE.get()),
					"its engine should have landed with it");
				h.assertFalse(RocketEngineBlock.isLit(moon.getBlockState(nozzle)), "its engine should be out");
				h.assertTrue(moon.getBlockState(nozzle.below()).isSolid(),
					"it should stand on the ground: " + moon.getBlockState(nozzle.below()));
				h.assertTrue(moon.getBlockState(nozzle.below(2)).isSolid(),
					"it shouldn't have landed a block up in the air");
				Entity rider = moon.getEntity(crew);
				h.assertTrue(rider instanceof Husk && rider.isAlive(), "its husk should be on the moon: " + rider);
				h.assertTrue(rider.getVehicle() instanceof SeatEntity, "still in its seat: " + rider.getVehicle());
				Entity second = moon.getEntity(stowed);
				h.assertTrue(second instanceof Husk && second.isAlive() && !second.isPassenger(),
					"the husk with no seat should be set down on the moon: " + second);
				int ground = moon.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
					second.getBlockX(), second.getBlockZ());
				h.assertTrue(Math.abs(second.getY() - ground) < 1.01 && Math.abs(second.getX() - landed.getX()) > 1,
					"on the ground beside the rocket: " + second.position() + ", ground " + ground);
				BlockPos oxygenAt = landed.offset(OXYGEN_TANK.subtract(COMPUTER));
				if (moon.getBlockEntity(oxygenAt) instanceof FluidTankBlockEntity tank) {
					int left = tank.getControllerBE().getTankInventory().getFluidAmount();
					h.assertTrue(left > 0 && left < OXYGEN - 6_000, "it should have burnt most of its oxygen: " + left);
				} else
					h.fail("its oxygen tank should have landed with it");
				h.assertTrue(overworld.getEntitiesOfClass(RocketEntity.class,
					new AABB(computerAt).inflate(8, 2_000, 8)).isEmpty(), "nothing should be left flying on Earth");
				McRemix.LOGGER.info("[gametest] the test rocket landed on the moon at y {}, {} s after lift-off",
					landed.getY(), ticks[0] / 20);
			});
		});
	}

	/** Starts the count from the seat, as a player sitting in it would. */
	static TestPlayer countDown(GameTestHelper h) {
		TestPlayer player = GT.player(h, SEAT.east());
		seat(h, player);
		GT.click(h, player, COMPUTER, Direction.UP, 1, net.minecraft.world.item.ItemStack.EMPTY);
		int countdown = ((FlightComputerBlockEntity) h.getBlockEntity(COMPUTER)).countdown();
		h.assertTrue(countdown == FlightComputerBlockEntity.COUNTDOWN, "the count should have started: " + countdown);
		return player;
	}

	static final int LIT_BY = FlightComputerBlockEntity.COUNTDOWN - FlightComputerBlockEntity.IGNITION + 5;

	static void assertEnginesOut(GameTestHelper h, String why) {
		for (BlockPos half : new BlockPos[] { NOZZLE, CHAMBER })
			h.assertFalse(RocketEngineBlock.isLit(h.getBlockState(half)), why);
		h.assertTrue(HeatSources.heatOf(h.getBlockState(NOZZLE)) == HeatLevel.COLD, "an engine out is cold");
	}

	/**
	 * Broken in the count, after the engines are lit, the Flight Computer leaves none of them burning (0.46.1: they
	 * burnt on for good, Blazing hot).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void theEnginesGoOutWithTheComputerBrokenInTheCount(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		h.runAfterDelay(2, () -> {
			TestPlayer player = countDown(h);
			h.runAfterDelay(LIT_BY, () -> {
				h.assertTrue(RocketEngineBlock.isLit(h.getBlockState(NOZZLE)), "the engine should be lit by now");
				h.destroyBlock(COMPUTER);
			});
			h.runAfterDelay(LIT_BY + 20, () -> {
				assertEnginesOut(h, "with the computer gone the engine should be out");
				player.stopRiding();
				h.succeed();
			});
		});
	}

	/**
	 * An engine cut off from the rocket after it is lit, its tank broken out from over it, goes out as the count stops,
	 * though it is no longer part of the rocket the computer finds (0.46.1: it burnt on for good).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void anEngineCutOffInTheCountGoesOut(GameTestHelper h) {
		build(h, true, KEROSENE, OXYGEN);
		h.runAfterDelay(2, () -> {
			TestPlayer player = countDown(h);
			FlightComputerBlockEntity computer = (FlightComputerBlockEntity) h.getBlockEntity(COMPUTER);
			h.runAfterDelay(LIT_BY, () -> {
				h.assertTrue(RocketEngineBlock.isLit(h.getBlockState(NOZZLE)), "the engine should be lit by now");
				h.destroyBlock(OXYGEN_TANK);
			});
			h.runAfterDelay(LIT_BY + 20, () -> {
				h.assertTrue(computer.countdown() < 0, "with no engine left on it the count should stop: "
					+ computer.countdown());
				assertEnginesOut(h, "the engine cut off should be out");
				player.stopRiding();
				h.succeed();
			});
		});
	}

	/**
	 * The ground beside a rocket arriving where nothing is loaded yet is found where it is, so a rider with no seat is
	 * set down on it (0.46.1: unloaded, the spot read as the bottom of the world, the moon's bedrock).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theGroundBesideAnArrivingRocketIsFoundUnloaded(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		BlockPos far = h.absolutePos(p(8, 0, 8)).offset(20_000, 0, 20_000);
		h.assertFalse(moon.hasChunk(far.getX() >> 4, far.getZ() >> 4), "that far out nothing should be loaded yet");
		Vec3 ground = RocketEntity.groundAt(moon, far.getX() + .5, far.getZ() + .5);
		int top = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, far.getX(), far.getZ());
		h.assertTrue(ground.y == top && top > moon.getMinBuildHeight() + 2,
			"it should be on the ground at y " + top + ", not at y " + ground.y);
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void engineHalvesBreakTogether(GameTestHelper h) {
		h.setBlock(NOZZLE, ModRocket.ROCKET_ENGINE.getDefaultState());
		h.setBlock(CHAMBER, ModRocket.ROCKET_ENGINE.getDefaultState()
			.setValue(RocketEngineBlock.HALF, DoubleBlockHalf.UPPER));
		h.destroyBlock(CHAMBER);
		h.runAfterDelay(1, () -> {
			h.assertBlockNotPresent(ModRocket.ROCKET_ENGINE.get(), NOZZLE);
			h.assertBlockNotPresent(ModRocket.ROCKET_ENGINE.get(), CHAMBER);
			int engines = 0;
			for (ItemEntity item : h.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(h.absolutePos(NOZZLE)).inflate(2)))
				if (item.getItem().is(ModRocket.ROCKET_ENGINE.get().asItem()))
					engines += item.getItem().getCount();
			h.assertTrue(engines == 1, "breaking one half should drop one engine: " + engines);
			h.assertTrue(HeatSources.heatOf(ModRocket.ROCKET_ENGINE.getDefaultState()) == HeatLevel.COLD,
				"an engine that isn't burning is cold");
			h.succeed();
		});
	}
}
