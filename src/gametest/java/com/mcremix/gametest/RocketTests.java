package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import com.mcremix.McRemix;
import com.mcremix.assembly.SectionCoreBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModRocket;
import com.mcremix.rocket.LaunchPadBlock;
import com.mcremix.rocket.RocketCargoBlockEntity;
import com.mcremix.rocket.RocketContraption;
import com.mcremix.rocket.RocketEngineBlock;
import com.mcremix.rocket.RocketEngineCoreBlock;
import com.mcremix.rocket.RocketEntity;
import com.mcremix.rocket.RocketNoseBlockEntity;
import com.mcremix.rocket.RocketPartBlockEntity;
import com.mcremix.rocket.RocketPlan;
import com.mcremix.rocket.RocketSeat;
import com.mcremix.rocket.RocketSection;
import com.mcremix.rocket.RocketSection.Kind;
import com.mcremix.rocket.RocketSectionBlock;
import com.mcremix.rocket.RocketStack;
import com.mcremix.rocket.RocketSurvey;
import com.mcremix.rocket.RocketTankBlockEntity;
import com.simibubi.create.content.contraptions.AssemblyException;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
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
 * The rocket of stacked sections (0.47.0): its sums; a stack found from any part, sized up, and what stops it; sections
 * placed and broken whole; fuel piped in through the pad; boarding, and the count from a seat or by redstone, held by
 * anyone; a whole flight to the moon and down onto it, crew and cargo aboard; and its engine going out whenever a count
 * stops.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RocketTests {
	/**
	 * The test rocket, by its sections' lowest north-west corners: on its pad, an engine, two kerosene tanks, three of
	 * liquid oxygen, a cargo hold and the nose, its hatch to the west; 20 blocks tall, its middle at x 7, z 7. Full, it
	 * flies to the moon and back.
	 */
	static final BlockPos PAD = p(6, 2, 6), ENGINE = p(6, 3, 6), KEROSENE = p(6, 5, 6), OXYGEN = p(6, 9, 6),
		HOLD = p(6, 15, 6), NOSE = p(6, 17, 6);
	static final Direction HATCH = Direction.WEST;
	static final List<Kind> TEST_ROCKET = List.of(Kind.ENGINE, Kind.KEROSENE_TANK, Kind.KEROSENE_TANK,
		Kind.OXYGEN_TANK, Kind.OXYGEN_TANK, Kind.OXYGEN_TANK, Kind.CARGO, Kind.NOSE);
	static final int KEROSENE_TANKS = 2, OXYGEN_TANKS = 3;
	/** What its sections weigh, empty. */
	static final double DRY = RocketPlan.ENGINE_MASS + (KEROSENE_TANKS + OXYGEN_TANKS) * RocketPlan.TANK_MASS
		+ RocketPlan.CARGO_MASS + RocketPlan.NOSE_MASS;
	/** What rides on its one stage with one aboard: its hold, its nose and its crew. */
	static final double PAYLOAD = RocketPlan.CARGO_MASS + RocketPlan.NOSE_MASS + RocketPlan.RIDER_MASS;
	/** Where someone stands to board it, west of its pad. */
	static final BlockPos BESIDE = p(4, 2, 7);
	/** Ticks from the start of a count to just after its engine lights. */
	static final int LIT_BY = RocketNoseBlockEntity.COUNTDOWN - RocketNoseBlockEntity.IGNITION + 5;

	static RocketSectionBlock<?> pad() {
		return ModRocket.LAUNCH_PAD.get();
	}

	static RocketSectionBlock<?> engine() {
		return ModRocket.ROCKET_ENGINE.get();
	}

	static RocketSectionBlock<?> keroseneTank() {
		return ModRocket.KEROSENE_TANK.get();
	}

	static RocketSectionBlock<?> oxygenTank() {
		return ModRocket.OXYGEN_TANK.get();
	}

	static RocketSectionBlock<?> hydrogenTank() {
		return ModRocket.HYDROGEN_TANK.get();
	}

	static RocketSectionBlock<?> decoupler() {
		return ModRocket.DECOUPLER.get();
	}

	static RocketSectionBlock<?> hold() {
		return ModRocket.CARGO_HOLD.get();
	}

	static RocketSectionBlock<?> nose() {
		return ModRocket.NOSE.get();
	}

	static FluidStack kerosene(int mb) {
		return new FluidStack(ModFluids.chemical(Chemical.KEROSENE).source().get(), mb);
	}

	static FluidStack oxygen(int mb) {
		return new FluidStack(ModFluids.chemical(Chemical.LIQUID_OXYGEN).source().get(), mb);
	}

	static FluidStack hydrogen(int mb) {
		return new FluidStack(ModFluids.chemical(Chemical.LIQUID_HYDROGEN).source().get(), mb);
	}

	/** Sets a whole section down with its lowest north-west corner at {@code origin}, part by part, facing west. */
	static void section(GameTestHelper h, RocketSectionBlock<?> block, BlockPos origin) {
		List<BlockPos> parts = RocketSection.parts(block.kind, origin);
		for (int part = 0; part < parts.size(); part++)
			h.setBlock(parts.get(part), block.partState(part, HATCH));
	}

	/** A section's core and hull laid as a player builds them, but for the parts in {@code skip}. */
	static void lay(GameTestHelper h, Kind kind, BlockPos origin, int... skip) {
		RocketSection.blueprint(kind).lay(h.getLevel(), h.absolutePos(origin), HATCH, skip);
	}

	/** Stacks these sections from {@code origin} up, each square on the last: their origins, bottom first. */
	static List<BlockPos> stack(GameTestHelper h, BlockPos origin, RocketSectionBlock<?>... blocks) {
		List<BlockPos> origins = new ArrayList<>();
		BlockPos at = origin;
		for (RocketSectionBlock<?> block : blocks) {
			section(h, block, at);
			origins.add(at);
			at = at.above(block.kind.height);
		}
		return origins;
	}

	/** The test rocket on its pad, its tanks filled through the pad, or empty. */
	static void build(GameTestHelper h, boolean full) {
		stack(h, PAD, pad(), engine(), keroseneTank(), keroseneTank(), oxygenTank(), oxygenTank(), oxygenTank(), hold(),
			nose());
		if (full) {
			IFluidHandler lines = fluids(h, PAD.south(), HATCH);
			lines.fill(kerosene(KEROSENE_TANKS * RocketPlan.TANK_CAPACITY), FluidAction.EXECUTE);
			lines.fill(oxygen(OXYGEN_TANKS * RocketPlan.TANK_CAPACITY), FluidAction.EXECUTE);
		}
	}

	static BlockPos core(RocketSectionBlock<?> block, BlockPos origin) {
		return origin.offset(RocketSection.offset(block.kind.core()));
	}

	static IFluidHandler fluids(GameTestHelper h, BlockPos rel, Direction side) {
		BlockEntity be = h.getBlockEntity(rel);
		IFluidHandler handler = be == null ? null
			: be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
		if (handler == null)
			h.fail("no fuel line into " + rel + " from the " + side);
		return handler;
	}

	static IItemHandler items(BlockEntity be) {
		IItemHandler handler = be == null ? null : be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
		if (handler == null)
			throw new IllegalStateException("no items in " + be);
		return handler;
	}

	/** mB a tank section holds, by its origin. */
	static int held(GameTestHelper h, BlockPos origin) {
		return ((RocketTankBlockEntity) h.getBlockEntity(core(keroseneTank(), origin))).fluid().getAmount();
	}

	static RocketNoseBlockEntity noseAt(GameTestHelper h, BlockPos origin) {
		return (RocketNoseBlockEntity) h.getBlockEntity(core(nose(), origin));
	}

	static RocketSurvey survey(GameTestHelper h, BlockPos rel) {
		return RocketSurvey.of(h.getLevel(), h.absolutePos(rel));
	}

	static List<String> problems(RocketSurvey survey) {
		return survey.problems.stream().map(RocketSurvey.Problem::key).toList();
	}

	static RocketSurvey.Problem problem(RocketSurvey survey, String key) {
		return survey.problems.stream().filter(p -> p.key().equals(key)).findFirst().orElse(null);
	}

	static List<Kind> kinds(RocketStack stack) {
		return stack.sections.stream().map(RocketStack.Section::kind).toList();
	}

	static String at(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}

	static List<String> actionBar(TestPlayer player) {
		return player.actionBar.stream().map(Keys::of).toList();
	}

	/** Uses the nose whose lowest north-west corner is at {@code origin}, on its hatch side, empty-handed. */
	static void use(GameTestHelper h, TestPlayer player, BlockPos origin) {
		GT.click(h, player, core(nose(), origin), HATCH, 0.5, ItemStack.EMPTY);
	}

	/** A player beside the rocket who climbs into its nose by using it. */
	static TestPlayer board(GameTestHelper h, BlockPos origin) {
		TestPlayer player = GT.player(h, BESIDE);
		use(h, player, origin);
		h.assertTrue(noseAt(h, origin).seatedHere(player), "using the nose should seat them: " + player.getVehicle()
			+ ", " + actionBar(player));
		return player;
	}

	/** Boards the test rocket and starts the count from the seat. */
	static TestPlayer countDown(GameTestHelper h) {
		TestPlayer player = board(h, NOSE);
		use(h, player, NOSE);
		int countdown = noseAt(h, NOSE).countdown();
		h.assertTrue(countdown == RocketNoseBlockEntity.COUNTDOWN, "using it from the seat should start the count: "
			+ countdown + ", " + actionBar(player));
		return player;
	}

	static boolean lit(GameTestHelper h) {
		return RocketEngineBlock.isLit(h.getBlockState(core(engine(), ENGINE)));
	}

	static void assertEngineOut(GameTestHelper h, String why) {
		for (BlockPos part : RocketSection.parts(Kind.ENGINE, ENGINE))
			h.assertFalse(RocketEngineBlock.isLit(h.getBlockState(part)), why + " (" + part + " is still lit)");
		h.assertTrue(HeatSources.heatOf(h.getBlockState(core(engine(), ENGINE))) == HeatLevel.COLD,
			"an engine out is cold");
	}

	static int count(GameTestHelper h, Item item) {
		int count = 0;
		for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class,
			new AABB(h.absolutePos(p(0, 0, 0))).minmax(new AABB(h.absolutePos(p(15, 8, 15))))))
			if (entity.getItem().is(item))
				count += entity.getItem().getCount();
		return count;
	}

	static Husk husk(ServerLevel level, Vec3 at) {
		Husk husk = EntityType.HUSK.create(level);
		husk.moveTo(at.x, at.y, at.z);
		husk.setNoAi(true);
		husk.setPersistenceRequired();
		level.addFreshEntity(husk);
		return husk;
	}

	// ------------------------------------------------------------------------------------------------ sums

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
		// about two tanks of liquid oxygen burn with each of kerosene (Taran's card)
		double share = RocketPlan.oxygenIn(both) / RocketPlan.keroseneIn(both);
		h.assertTrue(share > 1.7 && share < 1.9, "about 1.8 mB of oxygen should burn with each of kerosene: " + share);
		// one engine burns about 182 mB of kerosene and 326 of oxygen a second
		h.assertTrue(Math.abs(RocketPlan.KEROSENE_PER_TICK * 20 - 181.6) < 0.1
			&& Math.abs(RocketPlan.OXYGEN_PER_TICK * 20 - 326.0) < 0.1, "burn rates: "
				+ RocketPlan.KEROSENE_PER_TICK * 20 + " and " + RocketPlan.OXYGEN_PER_TICK * 20 + " mB/s");

		// the test rocket, full, with one aboard: off the ground, about 4,500 m/s to the moon, a soft landing there,
		// and fuel to spare
		RocketPlan.Stage stage = fullStage();
		RocketPlan.Forecast trip = RocketPlan.forecast(List.of(stage), PAYLOAD, 64, RocketPlan.Route.OUT);
		h.assertTrue(trip.lifts(), "the full test rocket (" + (stage.mass() + PAYLOAD) + " kg) should lift off");
		h.assertTrue(Math.abs(trip.deltaV() - RocketPlan.TO_MOON) < 100,
			"the trip to the moon should take about " + RocketPlan.TO_MOON + " m/s: " + trip.deltaV());
		h.assertTrue(trip.touchdown() <= RocketPlan.TOUCHDOWN + 0.5,
			"the landing should be soft: it hits at " + trip.touchdown() + " m/s");
		h.assertTrue(trip.totalBurnt() < stage.usable(), "it should have fuel to spare: it burns " + trip.totalBurnt()
			+ " of " + stage.usable() + " kg");
		h.assertTrue(trip.landingStage() == 0 && trip.drops()[0] == RocketPlan.LANDS,
			"a rocket of one stage lands on it: " + trip.landingStage());
		// the most one engine lifts off Earth is 139 tonnes, a tenth over its weight; off the moon, far more
		h.assertTrue(RocketPlan.forecast(List.of(weighing(138_000)), 0, 64, RocketPlan.Route.OUT).lifts(),
			"138 tonnes on one engine should lift off");
		h.assertFalse(RocketPlan.forecast(List.of(weighing(140_000)), 0, 64, RocketPlan.Route.OUT).lifts(),
			"140 tonnes on one engine (thrust to weight 1.09) shouldn't lift off");
		h.assertTrue(RocketPlan.forecast(List.of(weighing(140_000)), 0, 64, RocketPlan.Route.HOME).lifts(),
			"140 tonnes on one engine lifts off the moon");
		h.succeed();
	}

	/**
	 * Staging (0.54.0): the same tanks in two stages, the lower dropped once it runs dry, go much further than in one,
	 * though the second stage brings its own engine. Liquid hydrogen goes further on a kilogram than kerosene but takes
	 * nearly three times the tank room, so a rocket of it is far lighter for its delta-v: it takes a load to the moon
	 * that no kerosene rocket an engine can lift could.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void stagingAndHydrogenSumsAddUp(GameTestHelper h) {
		RocketPlan.Fuel kero = RocketPlan.Fuel.KEROSENE, hydrogen = RocketPlan.Fuel.HYDROGEN;
		double cap = RocketPlan.TANK_CAPACITY;
		RocketPlan.Stage stage = fullStage();
		RocketPlan.Stage big = new RocketPlan.Stage(kero, 2 * stage.fuelMb(), 2 * stage.oxygenMb(),
			RocketPlan.ENGINE_MASS + 10 * RocketPlan.TANK_MASS);
		RocketPlan.Stage booster = new RocketPlan.Stage(kero, stage.fuelMb(), stage.oxygenMb(),
			stage.dryMass() + RocketPlan.DECOUPLER_MASS);
		double one = RocketPlan.deltaV(List.of(big), PAYLOAD), two = RocketPlan.deltaV(List.of(booster, stage), PAYLOAD);
		h.assertTrue(two > one + 1_000, "ten tanks in two stages should go much further than in one: " + two + " and "
			+ one + " m/s");
		// the booster burns for half a minute and more, longer than the climb, so it drops in the crossing; the stage
		// over it lands, with what it has left for the next trip
		RocketPlan.Forecast staged = RocketPlan.forecast(List.of(booster, stage), PAYLOAD, 64, RocketPlan.Route.OUT);
		h.assertTrue(staged.lifts() && staged.enough() && staged.landingStage() == 1
			&& staged.drops()[0] == RocketPlan.DROPS_IN_CROSSING && staged.drops()[1] == RocketPlan.LANDS,
			"its booster should drop in the crossing and its top stage land: " + staged.landingStage() + ", "
				+ Arrays.toString(staged.drops()));
		List<RocketPlan.Stage> left = staged.left(List.of(booster, stage));
		h.assertTrue(left.size() == 1 && left.get(0).fuelMb() < stage.fuelMb() && left.get(0).fuelMb() > 0,
			"one stage should be left on the moon, with fuel in it: " + left);
		// a booster nearly empty burns out in the climb, a few seconds up
		RocketPlan.Stage small = new RocketPlan.Stage(kero, 1_000, 1_800, booster.dryMass());
		RocketPlan.Forecast early = RocketPlan.forecast(List.of(small, stage), PAYLOAD, 64, RocketPlan.Route.OUT);
		h.assertTrue(early.drops()[0] > 80 && early.drops()[0] < 140, "1,000 mB of kerosene should burn out about "
			+ "five and a half seconds up: " + early.drops()[0] + " ticks");

		// hydrogen: about two fifths more push from a kilogram, a fifteenth of kerosene's weight in a tank, and
		// nearly three times the room for a kilogram burnt
		h.assertTrue(Math.abs(hydrogen.exhaustSpeed / kero.exhaustSpeed - 1.38) < 0.01, "hydrogen's exhaust is "
			+ hydrogen.exhaustSpeed + " m/s");
		double room = (hydrogen.fuelIn(1) + hydrogen.oxygenIn(1)) / (kero.fuelIn(1) + kero.oxygenIn(1));
		h.assertTrue(room > 2.7 && room < 2.9, "a kilogram of hydrogen and its oxygen should take about 2.8 times the "
			+ "room: " + room);
		h.assertTrue(Math.abs(hydrogen.fuelPerTick() * 20 - 754.5) < 0.5 && Math.abs(hydrogen.oxygenPerTick() * 20
			- 281.7) < 0.5, "a hydrogen engine burns " + hydrogen.fuelPerTick() * 20 + " and " + hydrogen.oxygenPerTick()
				* 20 + " mB/s");
		// 25 tonnes of cargo: fifteen hydrogen tanks and six of oxygen take it to the moon; kerosene, filled as full as
		// an engine lifts, falls short
		double cargo = 25_000 + RocketPlan.NOSE_MASS + RocketPlan.RIDER_MASS;
		RocketPlan.Stage light = new RocketPlan.Stage(hydrogen, 15 * cap, 6 * cap,
			RocketPlan.ENGINE_MASS + 15 * RocketPlan.HYDROGEN_TANK_MASS + 6 * RocketPlan.TANK_MASS);
		RocketPlan.Forecast heavyLoad = RocketPlan.forecast(List.of(light), cargo, 64, RocketPlan.Route.OUT);
		h.assertTrue(heavyLoad.lifts() && heavyLoad.enough(), "hydrogen should take 25 t to the moon: "
			+ RocketPlan.deltaV(List.of(light), cargo) + " m/s");
		double dry = RocketPlan.ENGINE_MASS + 21 * RocketPlan.TANK_MASS;
		double burnable = 138_000 - dry - cargo;
		RocketPlan.Stage dense = new RocketPlan.Stage(kero, kero.fuelIn(burnable), kero.oxygenIn(burnable), dry);
		RocketPlan.Forecast kerosene = RocketPlan.forecast(List.of(dense), cargo, 64, RocketPlan.Route.OUT);
		h.assertTrue(kerosene.lifts() && !kerosene.enough(), "kerosene shouldn't: " + RocketPlan.deltaV(List.of(dense),
			cargo) + " m/s");

		// flown by hand, full throttle is five times its weight where it lands, so the hover sits a fifth of the way
		h.assertTrue(RocketPlan.pilotThrust(10_000, RocketPlan.MOON_G) == 5 * 10_000 * RocketPlan.MOON_G
			&& RocketPlan.pilotThrust(100_000, RocketPlan.EARTH_G) == RocketPlan.THRUST,
			"a pilot's full throttle should be five times the rocket's weight, or the engine's all");
		h.succeed();
	}

	/** The test rocket's one stage, full: its engine, two tanks of kerosene and three of oxygen. */
	static RocketPlan.Stage fullStage() {
		return new RocketPlan.Stage(RocketPlan.Fuel.KEROSENE, KEROSENE_TANKS * RocketPlan.TANK_CAPACITY,
			OXYGEN_TANKS * RocketPlan.TANK_CAPACITY,
			RocketPlan.ENGINE_MASS + (KEROSENE_TANKS + OXYGEN_TANKS) * RocketPlan.TANK_MASS);
	}

	/** A stage of nothing but this much weight, and no fuel. */
	static RocketPlan.Stage weighing(double kg) {
		return new RocketPlan.Stage(RocketPlan.Fuel.KEROSENE, 0, 0, kg);
	}

	static boolean same(RocketPlan.Forecast a, RocketPlan.Forecast b) {
		return a.lifts() == b.lifts() && a.enough() == b.enough() && a.climbTicks() == b.climbTicks()
			&& a.landingStage() == b.landingStage() && Math.abs(a.deltaV() - b.deltaV()) < 1e-6
			&& Arrays.equals(a.drops(), b.drops()) && Arrays.equals(a.burnt(), b.burnt());
	}

	// ------------------------------------------------------------------------------------------------ the stack

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aRocketIsFoundFromAnyPartAndSizedUp(GameTestHelper h) {
		build(h, true);
		// from its pad, a corner of a tank and the tip of its nose: the same rocket, on the same pad
		for (BlockPos from : List.of(PAD.offset(2, 0, 0), OXYGEN.offset(2, 1, 0), NOSE.offset(1, 4, 1))) {
			RocketStack stack = RocketStack.of(h.getLevel(), h.absolutePos(from));
			h.assertTrue(kinds(stack).equals(TEST_ROCKET), "from " + from + " it should be the whole rocket: "
				+ kinds(stack));
			h.assertTrue(stack.pad != null && stack.pad.origin().equals(h.absolutePos(PAD)),
				"from " + from + " it should stand on its pad: " + stack.pad);
		}

		RocketSurvey empty = survey(h, PAD);
		h.assertTrue(problems(empty).equals(List.of("no_crew", "spare_kerosene")),
			"full, it should want only a crew, and say it carries more kerosene than it can burn: " + problems(empty));
		h.assertTrue(empty.sections == 8 && empty.engines == 1 && empty.keroseneTanks == KEROSENE_TANKS
			&& empty.oxygenTanks == OXYGEN_TANKS && empty.holds == 1 && empty.seats == RocketPlan.NOSE_SEATS,
			"its sections: " + empty.sections + ", " + empty.keroseneTanks + " and " + empty.oxygenTanks + " tanks, "
				+ empty.holds + " holds, " + empty.seats + " seats");
		h.assertTrue(empty.kerosene == 24_000 && empty.oxygen == 36_000,
			"it should count its fuel: " + empty.kerosene + ", " + empty.oxygen);
		h.assertTrue(Math.abs(empty.dry - DRY) < 1e-6, "its sections should weigh " + DRY + " kg: " + empty.dry);
		double fuel = 24_000 * RocketPlan.KEROSENE_DENSITY + 36_000 * RocketPlan.OXYGEN_DENSITY;
		h.assertTrue(Math.abs(empty.mass() - DRY - fuel) < 1e-6, "its mass: " + empty.mass() + " kg");
		// three oxygen tanks burn with about 20,000 of its 24,000 mB of kerosene
		int spare = Integer.parseInt(problem(empty, "spare_kerosene").args().get(0).replaceAll("[^0-9]", ""));
		h.assertTrue(spare > 3_900 && spare < 4_000, "about 3,940 mB of kerosene should go unburnt: " + spare);

		// with someone aboard it is ready, with fuel enough to come home
		TestPlayer player = board(h, NOSE);
		RocketSurvey ready = survey(h, PAD);
		h.assertTrue(problems(ready).equals(List.of("spare_kerosene")) && ready.canLaunch(),
			"with someone aboard it should be ready: " + problems(ready));
		h.assertTrue(ready.trip == RocketSurvey.Trip.TO_MOON, "from Earth it flies to the moon: " + ready.trip);
		h.assertTrue(ready.players == 1 && ready.seated == 1 && ready.crew == RocketPlan.RIDER_MASS,
			"one aboard: " + ready.players + ", " + ready.seated + ", " + ready.crew + " kg");
		h.assertTrue(ready.deltaV() >= ready.needed(), "its fuel should cover the trip: " + ready.deltaV() + " of "
			+ ready.needed() + " m/s");
		h.assertTrue(ready.comesHome, "full, it should have what it takes to come home");
		h.assertTrue(ready.stages.size() == 1 && Math.abs(ready.payload - PAYLOAD) < 1e-6,
			"one stage, with its hold, nose and crew on top: " + ready.stages.size() + ", " + ready.payload + " kg");
		h.assertTrue(same(ready.forecast, RocketPlan.forecast(ready.planStages(), ready.payload,
			h.absolutePos(ENGINE).getY(), RocketPlan.Route.OUT)),
			"its sums should climb from its engine's foot, as the flight does: " + ready.forecast);
		player.stopRiding();
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aRocketSaysWhatStopsIt(GameTestHelper h) {
		// an engine and a nose on the ground: no tanks, no pad, nobody aboard
		stack(h, p(1, 2, 1), engine(), nose());
		List<String> bare = problems(survey(h, p(1, 2, 1)));
		h.assertTrue(bare.containsAll(List.of("no_fuel_tank", "no_oxygen_tank", "no_pad", "no_crew"))
			&& !bare.contains("no_engine") && !bare.contains("no_nose") && !bare.contains("out_of_order"),
			"it should say what it lacks: " + bare);
		// tanks on an engine on a pad, with no nose
		stack(h, p(11, 2, 1), pad(), engine(), keroseneTank(), oxygenTank());
		List<String> headless = problems(survey(h, p(11, 2, 1)));
		h.assertTrue(headless.contains("no_nose") && !headless.contains("no_crew"),
			"with no nose it should want one, and no crew to sit in it: " + headless);

		// a tank under the engine, named and placed
		List<BlockPos> engineHigh = stack(h, p(6, 2, 1), pad(), keroseneTank(), engine(), oxygenTank(), nose());
		RocketSurvey.Problem low = problem(survey(h, p(6, 2, 1)), "out_of_order");
		h.assertTrue(low != null && low.args().equals(List.of("block.mcremix.rocket_kerosene_tank",
			at(h.absolutePos(engineHigh.get(1).offset(1, 0, 1))))), "the tank under its engine is out of order: " + low);
		// a tank over a cargo hold
		stack(h, p(1, 2, 6), pad(), engine(), keroseneTank(), hold(), oxygenTank(), nose());
		RocketSurvey.Problem overHold = problem(survey(h, p(1, 2, 6)), "out_of_order");
		h.assertTrue(overHold != null && overHold.args().get(0).equals("block.mcremix.rocket_oxygen_tank"),
			"a tank over a hold is out of order: " + overHold);
		// anything on the nose
		stack(h, p(11, 2, 6), pad(), engine(), keroseneTank(), oxygenTank(), nose(), hold());
		RocketSurvey.Problem topped = problem(survey(h, p(11, 2, 6)), "out_of_order");
		h.assertTrue(topped != null && topped.args().get(0).equals("block.mcremix.rocket_cargo_hold"),
			"the nose belongs on top: " + topped);

		// a tank of kerosene and two of oxygen: empty, short of the trip; full, it gets there and no further
		List<BlockPos> small = stack(h, p(6, 2, 11), pad(), engine(), keroseneTank(), oxygenTank(), oxygenTank(),
			nose());
		TestPlayer player = board(h, small.get(5));
		List<String> dry = problems(survey(h, p(6, 2, 11)));
		h.assertTrue(dry.equals(List.of("short")), "with empty tanks it should be short of the trip: " + dry);
		IFluidHandler lines = fluids(h, p(6, 2, 12), HATCH);
		lines.fill(kerosene(RocketPlan.TANK_CAPACITY), FluidAction.EXECUTE);
		lines.fill(oxygen(2 * RocketPlan.TANK_CAPACITY), FluidAction.EXECUTE);
		RocketSurvey oneWay = survey(h, p(6, 2, 11));
		h.assertTrue(oneWay.canLaunch() && problems(oneWay).equals(List.of("spare_oxygen", "one_way")),
			"full, it should launch, warned that it can't come home: " + problems(oneWay));
		player.stopRiding();
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void tooHeavyOrBlockedItWontLaunch(GameTestHelper h) {
		// four holds full of cobblestone, 138 tonnes of it, over empty tanks
		List<BlockPos> at = stack(h, PAD, pad(), engine(), keroseneTank(), oxygenTank(), hold(), hold(), hold(), hold(),
			nose());
		for (int i = 4; i < 8; i++) {
			IItemHandler items = items(h.getBlockEntity(core(hold(), at.get(i))));
			for (int slot = 0; slot < items.getSlots(); slot++)
				items.insertItem(slot, new ItemStack(Items.COBBLESTONE, 64), false);
		}
		RocketSurvey heavy = survey(h, PAD);
		h.assertTrue(heavy.holds == 4 && heavy.cargo == 4 * RocketPlan.CARGO_SLOTS * 64 * RocketPlan.ITEM_MASS,
			"its holds should weigh what they hold: " + heavy.cargo + " kg");
		h.assertTrue(problems(heavy).contains("too_heavy"), "138 tonnes of cargo should be too much for one engine: "
			+ problems(heavy));
		// a block over its nose, named
		BlockPos lid = at.get(8).offset(2, 7, 2);
		h.setBlock(lid, Blocks.STONE.defaultBlockState());
		RocketSurvey.Problem blocked = problem(survey(h, PAD), "blocked");
		h.assertTrue(blocked != null && blocked.args().equals(List.of(at(h.absolutePos(lid)))),
			"a block over it should stop it: " + blocked);
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ whole sections

	/**
	 * Each section's item sets its core down and its hull goes up round it; the last block in assembles it, and the
	 * sections stack into a rocket. Something where its hull goes keeps a section from assembling, and its core says
	 * so; put right by anything but a hand, the core finds itself whole within a second.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void sectionsAreBuiltRoundTheirItemsAndStack(GameTestHelper h) {
		TestPlayer player = GT.player(h, BESIDE);
		BlockPos lox = KEROSENE.above(Kind.KEROSENE_TANK.height), stone = lox.offset(2, 1, 2);
		// a pad's hull laid on the floor and its item put in the middle, an engine's item on that and its hull round
		// it, and a kerosene tank's hull laid on the engine before its item goes in
		lay(h, Kind.PAD, PAD, Kind.PAD.core());
		GT.click(h, player, core(pad(), PAD).below(), Direction.UP, 1, ModRocket.LAUNCH_PAD_ITEM.asStack());
		GT.click(h, player, core(pad(), PAD), Direction.UP, 1, ModRocket.ENGINE_ITEM.asStack());
		lay(h, Kind.ENGINE, ENGINE, Kind.ENGINE.core());
		lay(h, Kind.KEROSENE_TANK, KEROSENE, Kind.KEROSENE_TANK.core());
		GT.click(h, player, core(keroseneTank(), KEROSENE).below(), Direction.UP, 1,
			ModRocket.KEROSENE_TANK_ITEM.asStack());
		// an oxygen tank on that, stone where a corner of its hull goes
		lay(h, Kind.OXYGEN_TANK, lox, Kind.OXYGEN_TANK.core(), RocketSection.part(2, 1, 2));
		h.setBlock(stone, Blocks.STONE);
		GT.click(h, player, core(oxygenTank(), lox).below(), Direction.UP, 1, ModRocket.OXYGEN_TANK_ITEM.asStack());
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				assertWhole(h, pad(), PAD);
				assertWhole(h, engine(), ENGINE);
				assertWhole(h, keroseneTank(), KEROSENE);
				RocketStack stack = RocketStack.of(h.getLevel(), h.absolutePos(PAD));
				h.assertTrue(kinds(stack).equals(List.of(Kind.ENGINE, Kind.KEROSENE_TANK)) && stack.pad != null,
					"they should stack: " + kinds(stack));
				h.assertBlockPresent(ModRocket.OXYGEN_TANK_CORE.get(), core(oxygenTank(), lox));
				// its core says nothing when used (Taran asked for no pop-up); goggles say a casing is wanted where
				// something is in the way
				player.actionBar.clear();
				GT.click(h, player, core(oxygenTank(), lox), Direction.NORTH, 0.5, ItemStack.EMPTY);
				h.assertTrue(actionBar(player).isEmpty(), "its core should say nothing: " + actionBar(player));
				List<Component> goggles = new ArrayList<>();
				((SectionCoreBlockEntity) h.getBlockEntity(core(oxygenTank(), lox))).addToGoggleTooltip(goggles, false);
				String read = Keys.of(goggles);
				h.assertTrue(read.contains("1[block.mcremix.aluminium_casing]")
					&& read.contains("[mcremix.assembly.blocked]1"),
					"goggles on its core should say a casing is wanted where something is in the way: " + read);
				// the stone mined out and the casing put in by a deployer or a schematicannon
				h.setBlock(stone, ModBlocks.ALUMINIUM_CASING.get());
			})
			.thenExecuteAfter(25, () -> {
				assertWhole(h, oxygenTank(), lox);
				RocketStack stack = RocketStack.of(h.getLevel(), h.absolutePos(PAD));
				h.assertTrue(kinds(stack).equals(List.of(Kind.ENGINE, Kind.KEROSENE_TANK, Kind.OXYGEN_TANK)),
					"it should stack on the rest: " + kinds(stack));
			})
			.thenSucceed();
	}

	/**
	 * A mob where a nose's cone goes keeps the nose from assembling, its core saying nothing (Taran asked for no
	 * pop-up); one in the air at a top corner, clear of the cone, doesn't.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void onlyAMobWhereItsConeGoesKeepsANoseFromAssembling(GameTestHelper h) {
		BlockPos origin = p(6, 2, 6), core = core(nose(), origin);
		Silverfish bug = EntityType.SILVERFISH.create(h.getLevel());
		bug.setNoAi(true);
		bug.setNoGravity(true);
		// at a corner of its fourth layer, where the cone's first steps reach
		Vec3 inCone = h.absoluteVec(new Vec3(6.5, 5.05, 6.5));
		bug.moveTo(inCone.x, inCone.y, inCone.z);
		h.getLevel().addFreshEntity(bug);
		lay(h, Kind.NOSE, origin);
		TestPlayer player = GT.player(h, BESIDE);
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				h.assertBlockPresent(ModRocket.NOSE_CORE.get(), core);
				GT.click(h, player, core, HATCH, 0.5, ItemStack.EMPTY);
				h.assertTrue(actionBar(player).isEmpty(), "with a mob where its cone goes, its core should say nothing: "
					+ actionBar(player));
				h.assertBlockPresent(ModRocket.NOSE_CORE.get(), core);
				// a top corner is open air but for the cone at its middle, so a mob there is out of the way
				Vec3 beside = h.absoluteVec(new Vec3(6.75, 6.05, 6.75));
				bug.moveTo(beside.x, beside.y, beside.z);
				GT.click(h, player, core, HATCH, 0.5, ItemStack.EMPTY);
				assertWhole(h, nose(), origin);
				bug.discard();
			})
			.thenSucceed();
	}

	static void assertWhole(GameTestHelper h, RocketSectionBlock<?> block, BlockPos origin) {
		List<BlockPos> parts = RocketSection.parts(block.kind, origin);
		for (int part = 0; part < parts.size(); part++) {
			BlockState state = h.getBlockState(parts.get(part));
			h.assertTrue(state.is(block) && block.part(state) == part,
				"part " + part + " of the " + block.kind + " should be at " + parts.get(part) + ": " + state);
		}
	}

	static void assertGone(GameTestHelper h, RocketSectionBlock<?> block, BlockPos origin) {
		for (BlockPos part : RocketSection.parts(block.kind, origin))
			h.assertBlockNotPresent(block, part);
	}

	/**
	 * Any part broken out of a section turns the rest back into its core and hull, and drops what was built into its
	 * place: titanium plating for a player with a pickaxe, aluminium casing for anything else that breaks it, nothing
	 * by hand. What a hold held spills.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aSectionComesApartIntoWhatItWasBuiltFrom(GameTestHelper h) {
		BlockPos tank = p(1, 2, 1), lox = p(6, 2, 1), cargo = p(11, 2, 1);
		section(h, keroseneTank(), tank);
		section(h, oxygenTank(), lox);
		section(h, hold(), cargo);
		items(h.getBlockEntity(core(hold(), cargo))).insertItem(0, new ItemStack(Items.APPLE, 3), false);
		TestPlayer player = GT.player(h, p(7, 2, 7));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		player.gameMode.destroyBlock(h.absolutePos(tank.offset(2, 1, 2)));
		h.getLevel().destroyBlock(h.absolutePos(lox.offset(0, 1, 0)), true);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.gameMode.destroyBlock(h.absolutePos(cargo.offset(2, 0, 0)));
		h.runAfterDelay(1, () -> {
			AssemblyTests.assertTakenApart(h, RocketSection.blueprint(Kind.KEROSENE_TANK), core(keroseneTank(), tank),
				HATCH, tank.offset(2, 1, 2));
			AssemblyTests.assertTakenApart(h, RocketSection.blueprint(Kind.OXYGEN_TANK), core(oxygenTank(), lox),
				HATCH, lox.offset(0, 1, 0));
			AssemblyTests.assertTakenApart(h, RocketSection.blueprint(Kind.CARGO), core(hold(), cargo), HATCH,
				cargo.offset(2, 0, 0));
			int plates = count(h, ModBlocks.TITANIUM_PLATING.get().asItem());
			int casings = count(h, ModBlocks.ALUMINIUM_CASING.get().asItem());
			h.assertTrue(plates == 1, "a kerosene tank broken with a pickaxe should drop its plate, once: " + plates);
			h.assertTrue(casings == 1, "an oxygen tank broken by anything else should drop its casing, once: "
				+ casings);
			h.assertTrue(count(h, ModBlocks.STEEL_CASING.get().asItem()) == 0, "a hold broken by hand shouldn't drop");
			h.assertTrue(count(h, ModRocket.KEROSENE_TANK_ITEM.get()) + count(h, ModRocket.OXYGEN_TANK_ITEM.get())
				+ count(h, ModRocket.CARGO_HOLD_ITEM.get()) == 0, "and none of them their item");
			h.assertTrue(count(h, Items.APPLE) == 3, "what a hold held should spill: " + count(h, Items.APPLE));
			h.succeed();
		});
	}

	/** A hold used at any part opens as a double chest: a stack shift-clicked in stays, and comes back out by hand. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aHoldOpensAsADoubleChest(GameTestHelper h) {
		BlockPos origin = p(6, 2, 6);
		section(h, hold(), origin);
		TestPlayer player = GT.player(h, BESIDE);
		GT.click(h, player, origin.offset(0, 1, 0), HATCH, 0.5, ItemStack.EMPTY);
		h.assertTrue(player.containerMenu instanceof ChestMenu, "using a hold should open it: " + player.containerMenu);
		ChestMenu menu = (ChestMenu) player.containerMenu;
		h.assertTrue(menu.getContainer().getContainerSize() == RocketPlan.CARGO_SLOTS
			&& menu.getContainer().getMaxStackSize() == 64, "it should hold a double chest, a full stack a slot: "
				+ menu.getContainer().getContainerSize() + " of " + menu.getContainer().getMaxStackSize());
		IItemHandler held = items(h.getBlockEntity(core(hold(), origin)));
		// shift-clicked in from the first hotbar slot, after the hold's slots and the inventory's three rows
		player.getInventory().setItem(0, new ItemStack(Items.APPLE, 64));
		menu.clicked(RocketPlan.CARGO_SLOTS + 27, 0, ClickType.QUICK_MOVE, player);
		h.assertTrue(held.getStackInSlot(0).getCount() == 64 && player.getInventory().getItem(0).isEmpty(),
			"a stack shift-clicked in should go in whole: " + held.getStackInSlot(0));
		// half picked up, then put down in the next slot
		menu.clicked(0, 1, ClickType.PICKUP, player);
		h.assertTrue(menu.getCarried().getCount() == 32 && held.getStackInSlot(0).getCount() == 32,
			"half should come out: " + menu.getCarried() + ", " + held.getStackInSlot(0));
		menu.clicked(1, 0, ClickType.PICKUP, player);
		h.assertTrue(held.getStackInSlot(1).getCount() == 32 && menu.getCarried().isEmpty(),
			"and go back in: " + held.getStackInSlot(1));
		player.closeContainer();
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ fuel

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void thePadFillsEachTankLowestFirst(GameTestHelper h) {
		section(h, pad(), PAD);
		IFluidHandler lines = fluids(h, PAD.south(), HATCH);
		h.assertTrue(lines.fill(kerosene(1_000), FluidAction.EXECUTE) == 0, "a pad with no rocket on it takes nothing");
		// kerosene and oxygen tanks in turn, so each fuel has to find its own
		List<BlockPos> at = stack(h, ENGINE, engine(), keroseneTank(), oxygenTank(), keroseneTank(), oxygenTank());
		BlockPos k1 = at.get(1), o1 = at.get(2), k2 = at.get(3), o2 = at.get(4);
		h.assertTrue(lines.fill(kerosene(15_000), FluidAction.EXECUTE) == 15_000, "15,000 mB of kerosene should go in");
		h.assertTrue(held(h, k1) == 12_000 && held(h, k2) == 3_000 && held(h, o1) == 0 && held(h, o2) == 0,
			"kerosene should fill the lowest kerosene tank first: " + held(h, k1) + ", " + held(h, k2));
		h.assertTrue(lines.fill(oxygen(30_000), FluidAction.EXECUTE) == 24_000,
			"it should take as much oxygen as there is room for");
		h.assertTrue(held(h, o1) == 12_000 && held(h, o2) == 12_000, "both oxygen tanks should be full: "
			+ held(h, o1) + ", " + held(h, o2));
		// nothing else goes in, and nothing comes back out
		h.assertTrue(lines.fill(new FluidStack(Fluids.WATER, 1_000), FluidAction.EXECUTE) == 0, "water has no tank");
		h.assertTrue(lines.drain(1_000, FluidAction.EXECUTE).isEmpty()
			&& lines.drain(kerosene(1_000), FluidAction.EXECUTE).isEmpty(), "the pad gives nothing back");
		h.assertTrue(lines.getFluidInTank(0).getAmount() == 15_000 && lines.getTankCapacity(0) == 24_000
			&& lines.getFluidInTank(1).getAmount() == 24_000, "the pad should show the fuel aboard and its room: "
				+ lines.getFluidInTank(0).getAmount() + " of " + lines.getTankCapacity(0));
		// none from on top, where the rocket stands
		h.assertFalse(h.getBlockEntity(PAD.offset(1, 0, 1)).getCapability(ForgeCapabilities.FLUID_HANDLER,
			Direction.UP).isPresent(), "a pad has no fuel line on top");
		// a tank piped straight takes its own fuel only, at any part, into its core
		IFluidHandler corner = fluids(h, k2.offset(2, 1, 0), Direction.EAST);
		h.assertTrue(corner.fill(oxygen(1_000), FluidAction.EXECUTE) == 0, "a kerosene tank takes no oxygen");
		h.assertTrue(corner.fill(kerosene(1_000), FluidAction.EXECUTE) == 1_000 && held(h, k2) == 4_000,
			"a kerosene tank piped at a corner should fill: " + held(h, k2));
		RocketSurvey survey = survey(h, PAD);
		h.assertTrue(survey.kerosene == 16_000 && survey.oxygen == 24_000,
			"the rocket should count it all: " + survey.kerosene + ", " + survey.oxygen);
		// goggles on a tank of a rocket with no nose yet show that tank
		List<Component> lines2 = new ArrayList<>();
		((RocketPartBlockEntity) h.getBlockEntity(k2.offset(2, 1, 0))).addToGoggleTooltip(lines2, false);
		String shown = Keys.of(lines2);
		h.assertTrue(shown.contains("[mcremix.goggles.rocket.tank]4,000") || shown.contains("[mcremix.goggles.rocket.tank]4000"),
			"goggles should show the tank's fuel: " + shown);
		h.assertTrue(shown.contains("[mcremix.goggles.rocket.no_nose]"), "and that it has no nose yet: " + shown);
		h.succeed();
	}

	/** A bucket of fuel used on a tank or on the pad pours in, only into the tank for it, and boards no one. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBucketPoursFuelInWithoutBoarding(GameTestHelper h) {
		build(h, false);
		TestPlayer player = GT.player(h, BESIDE);
		ItemStack kerosene = new ItemStack(ModFluids.chemical(Chemical.KEROSENE).bucket().get());
		ItemStack oxygen = new ItemStack(ModFluids.chemical(Chemical.LIQUID_OXYGEN).bucket().get());
		GT.click(h, player, KEROSENE.above(), HATCH, 0.5, kerosene.copy());
		h.assertTrue(held(h, KEROSENE) == 1_000, "kerosene poured on a tank should go in: " + held(h, KEROSENE));
		h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "leaving the bucket empty: " + player.getMainHandItem());
		GT.click(h, player, OXYGEN.above(), HATCH, 0.5, kerosene.copy());
		h.assertTrue(held(h, OXYGEN) == 0 && player.getMainHandItem().is(kerosene.getItem()),
			"an oxygen tank takes no kerosene: " + held(h, OXYGEN) + ", " + player.getMainHandItem());
		// the pad hands a bucket on to the lowest tank of its fuel
		GT.click(h, player, PAD, HATCH, 0.5, oxygen.copy());
		h.assertTrue(held(h, OXYGEN) == 1_000 && player.getMainHandItem().is(Items.BUCKET),
			"oxygen poured on the pad should fill the lowest oxygen tank: " + held(h, OXYGEN));
		h.assertFalse(player.isPassenger(), "a bucket used on the rocket shouldn't board it: " + player.getVehicle());
		h.succeed();
	}

	/**
	 * A rocket lifts off with the fuel its tanks held, and each tick its engine takes all it burns from them, or
	 * nothing: short of either, it burns nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aRocketCarriesItsTanksFuelAndBurnsAllOrNothing(GameTestHelper h) {
		List<BlockPos> at = stack(h, PAD, pad(), engine(), keroseneTank(), oxygenTank(), keroseneTank(), nose());
		IFluidHandler lines = fluids(h, PAD.south(), HATCH);
		lines.fill(kerosene(3_000), FluidAction.EXECUTE);
		lines.fill(oxygen(5_000), FluidAction.EXECUTE);
		fluids(h, at.get(4), HATCH).fill(kerosene(500), FluidAction.EXECUTE);
		RocketSurvey survey = survey(h, PAD);
		RocketEntity rocket = RocketEntity.launch(h.getLevel(), assemble(h, survey), survey);
		h.assertTrue(rocket.stagesLeft() == 1 && rocket.fuelIn(0) == 3_500 && rocket.oxygenIn(0) == 5_000,
			"it should carry its tanks' fuel: " + rocket.fuelIn(0) + ", " + rocket.oxygenIn(0));
		int ticks = 0;
		while (ticks < 1_000 && rocket.feed(1))
			ticks++;
		// 5,000 mB of oxygen at 16.3 a tick lasts 306 ticks, burning 9.08 of kerosene with each
		h.assertTrue(ticks == 306, "its oxygen should last 306 ticks: " + ticks);
		double kero = rocket.fuelIn(0), lox = rocket.oxygenIn(0);
		h.assertTrue(lox < RocketPlan.OXYGEN_PER_TICK && Math.abs(kero - (3_500 - 306 * RocketPlan.KEROSENE_PER_TICK)) < 1,
			"it should have burnt them at the mixture: " + kero + ", " + lox);
		h.assertFalse(rocket.feed(1), "short of oxygen it can't burn");
		h.assertTrue(rocket.fuelIn(0) == kero && rocket.oxygenIn(0) == lox,
			"short of either it should burn nothing: " + rocket.fuelIn(0) + ", " + rocket.oxygenIn(0));
		h.assertTrue(rocket.feed(0.01), "a hundredth of power takes so little it still burns");
		rocket.discard();
		h.succeed();
	}

	static RocketContraption assemble(GameTestHelper h, RocketSurvey survey) {
		RocketContraption contraption = new RocketContraption();
		try {
			h.assertTrue(contraption.assemble(h.getLevel(), survey.stack), "the rocket should assemble");
		} catch (AssemblyException e) {
			h.fail("the rocket wouldn't assemble: " + e.getMessage());
		}
		return contraption;
	}

	// ------------------------------------------------------------------------------------------------ stages

	/**
	 * A rocket in two stages (0.54.0): an engine and its tanks, a decoupler, and the next engine and its tanks under
	 * the nose. The pad fills the lowest tanks first, the booster's; each stage is summed on its own, and the booster,
	 * burning longer than the climb, drops in the crossing. Out of order, short of a tank, or with two fuels in one
	 * stage, it says so.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aStagedRocketIsSurveyedStageByStage(GameTestHelper h) {
		List<BlockPos> at = stack(h, PAD, pad(), engine(), keroseneTank(), oxygenTank(), decoupler(), engine(),
			keroseneTank(), oxygenTank(), oxygenTank(), nose());
		IFluidHandler lines = fluids(h, PAD.south(), HATCH);
		lines.fill(kerosene(24_000), FluidAction.EXECUTE);
		lines.fill(oxygen(36_000), FluidAction.EXECUTE);
		h.assertTrue(held(h, at.get(2)) == 12_000 && held(h, at.get(6)) == 12_000 && held(h, at.get(3)) == 12_000
			&& held(h, at.get(7)) == 12_000 && held(h, at.get(8)) == 12_000,
			"the pad should fill both stages' tanks, lowest first");
		TestPlayer player = board(h, at.get(9));
		RocketSurvey survey = survey(h, PAD);
		h.assertTrue(survey.stages.size() == 2 && survey.decouplers == 1 && survey.engines == 2,
			"it should be two stages: " + survey.stages.size() + ", " + survey.decouplers + " decouplers");
		RocketSurvey.StagePlan booster = survey.stages.get(0), top = survey.stages.get(1);
		h.assertTrue(booster.y0 == 0 && booster.y1 == 7 && top.y0 == 7 && top.y1 == 15,
			"the booster should be its lowest seven blocks, the stage over it the next eight: " + booster.y0 + "-"
				+ booster.y1 + ", " + top.y0 + "-" + top.y1);
		h.assertTrue(booster.decoupler && !top.decoupler && Math.abs(booster.dry - (RocketPlan.ENGINE_MASS + 2
			* RocketPlan.TANK_MASS + RocketPlan.DECOUPLER_MASS)) < 1e-6, "the booster carries the decoupler down with it: "
				+ booster.dry + " kg");
		h.assertTrue(booster.fuelMb == 12_000 && booster.oxygenMb == 12_000 && top.fuelMb == 12_000
			&& top.oxygenMb == 24_000, "each stage should count its own tanks: " + booster.fuelMb + ", "
				+ booster.oxygenMb + "; " + top.fuelMb + ", " + top.oxygenMb);
		h.assertTrue(Math.abs(survey.payload - RocketPlan.NOSE_MASS - RocketPlan.RIDER_MASS) < 1e-6,
			"its nose and crew ride on top: " + survey.payload);
		h.assertTrue(problems(survey).equals(List.of("spare_kerosene_in_stage", "spare_oxygen_in_stage"))
			&& survey.canLaunch(), "it should be ready, warned of what each stage can't burn: " + problems(survey));
		h.assertTrue(problem(survey, "spare_kerosene_in_stage").args().get(1).equals("1"), "the booster's kerosene");
		h.assertTrue(survey.forecast.landingStage() == 1 && survey.forecast.drops()[0] == RocketPlan.DROPS_IN_CROSSING,
			"its booster should drop in the crossing: " + Arrays.toString(survey.forecast.drops()));
		h.assertTrue(survey.deltaV() > RocketPlan.TO_MOON + RocketPlan.TO_EARTH && survey.comesHome,
			"it should go there and back: " + survey.deltaV() + " m/s");
		player.stopRiding();

		// a decoupler with no engine over it; a stage with no fuel tank; kerosene and hydrogen in one stage
		stack(h, p(1, 2, 1), pad(), engine(), keroseneTank(), oxygenTank(), decoupler(), keroseneTank(), nose());
		RocketSurvey.Problem headless = problem(survey(h, p(1, 2, 1)), "out_of_order");
		h.assertTrue(headless != null && headless.args().get(0).equals("block.mcremix.rocket_kerosene_tank"),
			"over a decoupler goes an engine: " + headless);
		stack(h, p(11, 2, 1), pad(), engine(), oxygenTank(), decoupler(), engine(), keroseneTank(), oxygenTank(),
			nose());
		RocketSurvey.Problem dry = problem(survey(h, p(11, 2, 1)), "stage_no_fuel_tank");
		h.assertTrue(dry != null && dry.args().equals(List.of("1")), "its booster has no fuel tank: " + dry);
		stack(h, p(1, 2, 11), pad(), engine(), keroseneTank(), hydrogenTank(), oxygenTank(), nose());
		h.assertTrue(problems(survey(h, p(1, 2, 11))).contains("mixed_fuels"), "one engine burns one fuel");
		stack(h, p(11, 2, 11), pad(), decoupler(), engine(), keroseneTank(), oxygenTank(), nose());
		RocketSurvey.Problem under = problem(survey(h, p(11, 2, 11)), "out_of_order");
		h.assertTrue(under != null && under.args().get(0).equals("block.mcremix.rocket_decoupler"),
			"a decoupler goes between stages, not under the engine: " + under);
		h.succeed();
	}

	/**
	 * A booster with only a little in it burns out a few seconds into the climb: it drops away, falling on its own,
	 * and the engine over it lights. The rocket keeps climbing, a stage shorter.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aSpentStageFallsAwayInTheClimb(GameTestHelper h) {
		List<BlockPos> at = stack(h, PAD, pad(), engine(), keroseneTank(), oxygenTank(), decoupler(), engine(),
			keroseneTank(), oxygenTank(), oxygenTank(), nose());
		IFluidHandler lines = fluids(h, PAD.south(), HATCH);
		lines.fill(kerosene(1_000), FluidAction.EXECUTE);
		lines.fill(oxygen(1_800), FluidAction.EXECUTE);
		fluids(h, at.get(6), HATCH).fill(kerosene(12_000), FluidAction.EXECUTE);
		fluids(h, at.get(7), HATCH).fill(oxygen(12_000), FluidAction.EXECUTE);
		fluids(h, at.get(8), HATCH).fill(oxygen(12_000), FluidAction.EXECUTE);
		RocketSurvey survey = survey(h, PAD);
		int dropsAt = survey.forecast.drops().length > 0 ? survey.forecast.drops()[0] : -9;
		h.assertTrue(dropsAt > 80 && dropsAt < 140, "its booster should burn out about five seconds up: " + dropsAt);
		RocketContraption contraption = assemble(h, survey);
		int blocks = contraption.getBlocks().size();
		contraption.removeBlocksFromWorld(h.getLevel(), BlockPos.ZERO);
		RocketEntity rocket = RocketEntity.launch(h.getLevel(), contraption, survey);
		h.getLevel().addFreshEntity(rocket);
		h.assertTrue(rocket.stagesLeft() == 2 && rocket.nozzles().equals(List.of(new BlockPos(1, 0, 1))),
			"it should lift off on its booster's engine: " + rocket.nozzles());
		h.succeedWhen(() -> {
			h.assertTrue(rocket.stage() == 1, "waiting for the booster to burn out: " + rocket.fuelIn(0) + " mB left");
			// the booster, its decoupler with it: two sections of tanks, an engine and the ring
			int booster = 3 * 18 + 9;
			h.assertTrue(rocket.getContraption().getBlocks().size() == blocks - booster,
				"it should have lost the booster's " + booster + " blocks: " + rocket.getContraption().getBlocks().size()
					+ " of " + blocks);
			h.assertTrue(rocket.nozzles().equals(List.of(new BlockPos(1, 7, 1))) && rocket.throttle() == 1,
				"the engine over it should burn now: " + rocket.nozzles() + ", throttle " + rocket.throttle());
			List<RocketEntity> spent = h.getLevel().getEntitiesOfClass(RocketEntity.class,
				rocket.getBoundingBox().inflate(64, 200, 64), RocketEntity::spent);
			h.assertTrue(spent.size() == 1 && spent.get(0).getContraption().getBlocks().size() == booster,
				"the booster should be falling on its own: " + spent.size());
			RocketEntity stage = spent.get(0);
			h.assertTrue(stage.getContraption().getBlocks().values().stream()
				.anyMatch(info -> RocketEngineBlock.isEngine(info.state())), "with its engine");
			h.assertTrue(stage.getY() < rocket.getY(), "under the rocket: " + stage.getY() + " and " + rocket.getY());
			stage.discard();
			rocket.discard();
		});
	}

	/**
	 * Liquid hydrogen (0.54.0) goes in a hydrogen tank, filled through the pad's third line: nothing else goes in it,
	 * and it goes in nothing else. It boils off wherever it waits, about 4 mB a second from each tank.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aHydrogenTankTakesLiquidHydrogenAndBoilsOff(GameTestHelper h) {
		List<BlockPos> at = stack(h, PAD, pad(), engine(), hydrogenTank(), oxygenTank(), nose());
		IFluidHandler lines = fluids(h, PAD.south(), HATCH);
		h.assertTrue(lines.fill(hydrogen(20_000), FluidAction.EXECUTE) == 12_000 && held(h, at.get(2)) == 12_000,
			"the pad should fill the hydrogen tank: " + held(h, at.get(2)));
		h.assertTrue(lines.getFluidInTank(2).getAmount() == 12_000, "and show it on its third line");
		h.assertTrue(lines.fill(kerosene(1_000), FluidAction.EXECUTE) == 0, "there's no kerosene tank");
		IFluidHandler tank = fluids(h, at.get(2).offset(2, 1, 0), Direction.EAST);
		h.assertTrue(tank.fill(kerosene(1_000), FluidAction.SIMULATE) == 0
			&& tank.fill(oxygen(1_000), FluidAction.SIMULATE) == 0, "a hydrogen tank takes nothing else");
		h.assertTrue(fluids(h, at.get(3), HATCH).fill(hydrogen(1_000), FluidAction.SIMULATE) == 0,
			"and an oxygen tank takes no hydrogen");
		lines.fill(oxygen(12_000), FluidAction.EXECUTE);
		RocketSurvey survey = survey(h, PAD);
		h.assertTrue(survey.hydrogenTanks == 1 && survey.hydrogen == 12_000
			&& survey.stages.get(0).fuel == RocketPlan.Fuel.HYDROGEN && survey.stages.get(0).fuelMb == 12_000,
			"it should burn hydrogen: " + survey.stages.get(0).fuel + ", " + survey.hydrogen);
		h.runAfterDelay(41, () -> {
			int left = held(h, at.get(2));
			h.assertTrue(left >= 12_000 - 3 * RocketTankBlockEntity.BOIL_OFF
				&& left <= 12_000 - 2 * RocketTankBlockEntity.BOIL_OFF, "two seconds should boil off about 8 mB: " + left);
			h.assertTrue(held(h, at.get(3)) == 12_000, "liquid oxygen keeps");
			List<Component> lines2 = new ArrayList<>();
			((RocketPartBlockEntity) h.getBlockEntity(at.get(2))).addToGoggleTooltip(lines2, false);
			h.assertTrue(Keys.of(lines2).contains("[mcremix.goggles.rocket.boiling]"),
				"goggles should say it boils away: " + Keys.of(lines2));
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ landing

	/** Sets its engine's legs crumpled, every part. */
	static void crumple(GameTestHelper h, BlockPos origin) {
		for (BlockPos part : RocketSection.parts(Kind.ENGINE, origin))
			h.setBlock(part, h.getBlockState(part).setValue(RocketEngineBlock.CRUMPLED, true));
	}

	static boolean crumpled(GameTestHelper h, BlockPos origin) {
		return RocketSection.parts(Kind.ENGINE, origin).stream()
			.allMatch(part -> RocketEngineBlock.isCrumpled(h.getBlockState(part)));
	}

	/**
	 * A crumpled engine (0.54.0) grounds its rocket until its legs are mended with four titanium sheets, used on any
	 * part; three aren't enough. Taken apart while crumpled, its core keeps it crumpled, and an engine built round it
	 * again stands crumpled.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aCrumpledEngineIsGroundedUntilMendedWithTitanium(GameTestHelper h) {
		build(h, true);
		TestPlayer crew = board(h, NOSE);
		crumple(h, ENGINE);
		RocketSurvey.Problem grounded = problem(survey(h, PAD), "crumpled");
		h.assertTrue(grounded != null && grounded.blocking(), "a crumpled engine should ground it: " + problems(
			survey(h, PAD)));
		TestPlayer fixer = GT.player(h, BESIDE);
		Item sheet = ModItems.TITANIUM_SHEET.get();
		GT.click(h, fixer, ENGINE.offset(0, 0, 1), HATCH, 0.5, new ItemStack(sheet, 3));
		h.assertTrue(crumpled(h, ENGINE) && fixer.getMainHandItem().getCount() == 3
			&& actionBar(fixer).contains("[mcremix.rocket.mend_short]" + RocketEngineBlock.MEND_SHEETS),
			"three sheets shouldn't mend it: " + actionBar(fixer));
		GT.click(h, fixer, ENGINE.offset(0, 1, 2), HATCH, 0.5, new ItemStack(sheet, 5));
		h.assertTrue(RocketSection.parts(Kind.ENGINE, ENGINE).stream()
			.noneMatch(part -> RocketEngineBlock.isCrumpled(h.getBlockState(part))), "four should mend every part");
		h.assertTrue(fixer.getMainHandItem().getCount() == 1 && actionBar(fixer).contains("[mcremix.rocket.mended]"),
			"using four of them: " + fixer.getMainHandItem() + ", " + actionBar(fixer));
		RocketSurvey mended = survey(h, PAD);
		h.assertTrue(mended.canLaunch() && problem(mended, "crumpled") == null, "mended, it can fly: "
			+ problems(mended));
		crew.stopRiding();

		// taken apart crumpled, its core stays crumpled, drops crumpled, and an engine built round it again is too
		crumple(h, ENGINE);
		TestPlayer miner = GT.player(h, p(7, 2, 3));
		miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		miner.gameMode.destroyBlock(h.absolutePos(ENGINE.offset(2, 0, 0)));
		BlockPos core = core(engine(), ENGINE), again = p(1, 2, 11);
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				BlockState left = h.getBlockState(core);
				h.assertTrue(left.is(ModRocket.ENGINE_CORE.get()) && RocketEngineCoreBlock.crumpled(left),
					"taken apart, its core should stay crumpled: " + left);
				miner.gameMode.destroyBlock(h.absolutePos(core));
			})
			.thenExecuteAfter(1, () -> {
				List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class,
					new AABB(h.absolutePos(p(0, 0, 0))).minmax(new AABB(h.absolutePos(p(15, 8, 15)))),
					e -> e.getItem().is(ModRocket.ENGINE_ITEM.get()));
				h.assertTrue(drops.size() == 1 && RocketEngineBlock.crumpled(drops.get(0).getItem()),
					"its core should drop once, crumpled: " + drops.stream().map(e -> e.getItem().getTag()).toList());
				ItemStack item = drops.get(0).getItem().copy();
				drops.get(0).discard();
				// set down on the floor beside the rocket, and its hull built round it
				TestPlayer builder = GT.player(h, p(5, 2, 12));
				GT.click(h, builder, core(engine(), again).below(), Direction.UP, 1, item);
				lay(h, Kind.ENGINE, again, Kind.ENGINE.core());
			})
			.thenExecuteAfter(1, () -> h.assertTrue(crumpled(h, again), "built again round it, it should still be "
				+ "crumpled: " + h.getBlockState(core(engine(), again))))
			.thenSucceed();
	}

	/** The test rocket, full, launched with this rider in its first seat and coming down from {@code height} m. */
	static RocketEntity landing(GameTestHelper h, Entity rider, double height, double speed) {
		RocketSurvey survey = survey(h, PAD);
		RocketContraption contraption = assemble(h, survey);
		rider.stopRiding();
		contraption.removeBlocksFromWorld(h.getLevel(), BlockPos.ZERO);
		RocketEntity rocket = RocketEntity.launch(h.getLevel(), contraption, survey);
		h.getLevel().addFreshEntity(rocket);
		rocket.addSittingPassenger(rider, 0);
		rocket.arrive(height, speed, 0);
		return rocket;
	}

	/**
	 * With a player aboard (0.54.0) the landing is flown by hand: W opens the throttle, S closes it, nothing leaves it
	 * where it is. Come down too fast and the legs crumple.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void aCrewFliesTheLandingByHand(GameTestHelper h) {
		build(h, true);
		TestPlayer pilot = board(h, NOSE);
		RocketEntity rocket = landing(h, pilot, 40, 0);
		double full = rocket.fuelIn(0);
		pilot.zza = 1;
		h.runAfterDelay(10, () -> {
			h.assertTrue(rocket.flownBy(pilot) && rocket.phase() == RocketEntity.Phase.LANDING, "its pilot flies it");
			h.assertTrue(rocket.throttle() > 0.3 && rocket.throttle() < 0.5, "half a second of W should open the "
				+ "throttle to about 0.4: " + rocket.throttle());
			h.assertTrue(rocket.fuelIn(0) < full, "it should burn: " + rocket.fuelIn(0));
			// the hover mark: its weight over the engine's thrust, this rocket being too heavy for five times its weight
			double hover = rocket.hover();
			h.assertTrue(hover > 0.4 && hover < 0.45, "it hovers at about 0.42: " + hover);
			pilot.zza = 0;
		});
		float[] held = new float[1];
		h.runAfterDelay(12, () -> held[0] = rocket.throttle());
		h.runAfterDelay(16, () -> {
			h.assertTrue(rocket.throttle() == held[0], "let go, the throttle stays: " + held[0] + ", "
				+ rocket.throttle());
			pilot.zza = -1;
		});
		h.runAfterDelay(30, () -> {
			h.assertTrue(rocket.throttle() == 0, "S should close it: " + rocket.throttle());
			pilot.zza = 0;
		});
		h.runAfterDelay(32, () -> h.succeedWhen(() -> {
			h.assertFalse(rocket.isAlive(), "waiting for it to come down: " + rocket.altitude() + " m");
			h.assertTrue(crumpled(h, ENGINE), "falling free from 40 m, its legs should crumple");
			h.assertTrue(actionBar(pilot).stream().anyMatch(m -> m.startsWith("[mcremix.rocket.crumpled]")),
				"its pilot should be told: " + actionBar(pilot));
			pilot.stopRiding();
		}));
	}

	/**
	 * Out of fuel on the way down, a rocket falls free: its legs crumple, and faster than 6 m/s its crew are hurt.
	 * With nobody to fly it, the flight computer lands it, soft.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aRocketOutOfFuelComesDownHard(GameTestHelper h) {
		build(h, false);
		ServerLevel level = h.getLevel();
		Husk husk = husk(level, Vec3.atBottomCenterOf(h.absolutePos(BESIDE)));
		RocketSeat.sitDown(level, noseAt(h, NOSE).seats().get(0), husk);
		h.runAfterDelay(2, () -> {
			float health = husk.getHealth();
			RocketEntity rocket = landing(h, husk, 8, 4);
			h.succeedWhen(() -> {
				h.assertFalse(rocket.isAlive(), "waiting for it to come down: " + rocket.altitude() + " m");
				h.assertTrue(crumpled(h, ENGINE), "with no fuel to brake, its legs should crumple");
				h.assertTrue(husk.getHealth() < health - 5, "hitting at 13 m/s should hurt its husk: "
					+ husk.getHealth());
				h.assertTrue(noseAt(h, NOSE).seatedHere(husk), "back in its seat");
				husk.stopRiding();
				husk.discard();
			});
		});
	}

	/** With nobody aboard to fly it, the flight computer sets a full rocket down soft from 60 m. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void theFlightComputerLandsItSoftly(GameTestHelper h) {
		build(h, true);
		ServerLevel level = h.getLevel();
		Husk husk = husk(level, Vec3.atBottomCenterOf(h.absolutePos(BESIDE)));
		RocketSeat.sitDown(level, noseAt(h, NOSE).seats().get(0), husk);
		h.runAfterDelay(2, () -> {
			float health = husk.getHealth();
			RocketEntity rocket = landing(h, husk, 60, 20);
			h.succeedWhen(() -> {
				h.assertFalse(rocket.isAlive(), "waiting for it to come down: " + rocket.altitude() + " m");
				assertWhole(h, engine(), ENGINE);
				h.assertFalse(crumpled(h, ENGINE), "the flight computer should land it soft");
				h.assertTrue(husk.getHealth() == health, "nobody hurt: " + husk.getHealth());
				husk.stopRiding();
				husk.discard();
			});
		});
	}

	// ------------------------------------------------------------------------------------------------ the count

	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void theCountFromASeatLaunchesTheRocket(GameTestHelper h) {
		build(h, true);
		RocketNoseBlockEntity nose = noseAt(h, NOSE);
		// three take a seat each; a fourth finds it full
		TestPlayer pilot = board(h, NOSE), second = board(h, NOSE), third = board(h, NOSE);
		h.assertTrue(pilot.getVehicle().blockPosition().equals(nose.seats().get(0))
			&& !second.getVehicle().blockPosition().equals(third.getVehicle().blockPosition()),
			"each should have a seat of their own, the first the middle one");
		TestPlayer fourth = GT.player(h, BESIDE);
		use(h, fourth, NOSE);
		h.assertTrue(!fourth.isPassenger() && actionBar(fourth).contains("[mcremix.rocket.full]"),
			"a fourth should find it full: " + actionBar(fourth));
		RocketSurvey three = survey(h, PAD);
		h.assertTrue(three.seated == 3 && three.players == 3 && three.crew == 3 * RocketPlan.RIDER_MASS,
			"three should be aboard: " + three.seated);
		second.stopRiding();
		third.stopRiding();

		// from a seat, using it starts the count, again holds it, and again starts it
		use(h, pilot, NOSE);
		h.assertTrue(nose.countdown() == RocketNoseBlockEntity.COUNTDOWN, "the count should start: "
			+ nose.countdown() + ", " + actionBar(pilot));
		use(h, pilot, NOSE);
		h.assertTrue(nose.countdown() < 0, "using it in the count should hold it: " + nose.countdown());
		use(h, pilot, NOSE);
		h.assertTrue(nose.countdown() == RocketNoseBlockEntity.COUNTDOWN, "the count should start again");
		// goggles on any part show the count, and the rocket's sums
		List<Component> lines = new ArrayList<>();
		((RocketPartBlockEntity) h.getBlockEntity(OXYGEN.offset(2, 1, 0))).addToGoggleTooltip(lines, false);
		String shown = Keys.of(lines);
		h.assertTrue(shown.contains("[mcremix.goggles.rocket.counting]")
			&& shown.contains("[mcremix.goggles.rocket.ready.to_moon]"), "goggles should show the count: " + shown);

		h.runAfterDelay(LIT_BY, () -> {
			h.assertTrue(lit(h), "the engine should light three seconds out");
			h.assertTrue(HeatSources.heatOf(h.getBlockState(core(engine(), ENGINE))) == HeatLevel.BLAZING,
				"a burning engine is Blazing");
		});
		h.runAfterDelay(RocketNoseBlockEntity.COUNTDOWN + 20, () -> {
			h.assertBlockNotPresent(nose(), core(nose(), NOSE));
			h.assertBlockNotPresent(engine(), core(engine(), ENGINE));
			assertWhole(h, pad(), PAD);
			List<RocketEntity> rockets = h.getLevel().getEntitiesOfClass(RocketEntity.class,
				new AABB(h.absolutePos(PAD)).inflate(4, 400, 4));
			h.assertTrue(rockets.size() == 1, "one rocket should be climbing: " + rockets.size());
			RocketEntity rocket = rockets.get(0);
			h.assertTrue(rocket.getY() > h.absolutePos(ENGINE).getY() + 3,
				"a second after lift-off it should be well up: " + rocket.getY());
			h.assertTrue(rocket.getPassengers().contains(pilot), "its pilot should be aboard");
			h.assertTrue(rocket.throttle() == 1, "it climbs on full power: " + rocket.throttle());
			pilot.stopRiding();
			rocket.discard();
			h.succeed();
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void redstoneIntoThePadStartsTheCountAndAnyoneHoldsIt(GameTestHelper h) {
		build(h, true);
		RocketNoseBlockEntity nose = noseAt(h, NOSE);
		BlockPos signal = PAD.south().west();
		// nobody aboard: no count
		h.setBlock(signal, Blocks.REDSTONE_BLOCK.defaultBlockState());
		h.assertTrue(h.getBlockState(PAD.south()).getValue(LaunchPadBlock.POWERED), "the pad should be powered");
		h.assertTrue(nose.countdown() < 0, "with nobody aboard it shouldn't count: " + nose.countdown());
		h.setBlock(signal, Blocks.AIR.defaultBlockState());
		TestPlayer pilot = board(h, NOSE);
		h.setBlock(signal, Blocks.REDSTONE_BLOCK.defaultBlockState());
		h.assertTrue(nose.countdown() == RocketNoseBlockEntity.COUNTDOWN,
			"a signal into the pad should start the count: " + nose.countdown());
		h.runAfterDelay(LIT_BY, () -> {
			h.assertTrue(lit(h), "the engine should be lit by now");
			// anyone at the pad can call a hold, and the engine goes out
			TestPlayer ground = GT.player(h, BESIDE);
			GT.click(h, ground, PAD.south(), Direction.WEST, 0.5, ItemStack.EMPTY);
			h.assertTrue(nose.countdown() < 0, "using the pad in the count should hold it: " + nose.countdown());
			assertEngineOut(h, "held, the engine should go out");
			pilot.stopRiding();
			h.succeed();
		});
	}

	/**
	 * The nose broken in the count, after the engine is lit, leaves it burning no longer (0.46.1, for its Flight
	 * Computer: it burnt on for good, Blazing hot).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void theEngineGoesOutWithTheNoseBrokenInTheCount(GameTestHelper h) {
		build(h, true);
		TestPlayer pilot = countDown(h);
		h.runAfterDelay(LIT_BY, () -> {
			h.assertTrue(lit(h), "the engine should be lit by now");
			h.destroyBlock(NOSE);
		});
		h.runAfterDelay(LIT_BY + 20, () -> {
			assertGone(h, nose(), NOSE);
			assertEngineOut(h, "with the nose gone the engine should be out");
			pilot.stopRiding();
			h.succeed();
		});
	}

	/**
	 * The engine cut off from the rocket after it is lit, the tank over it broken out, goes out as the count stops,
	 * though it is no longer part of the rocket the nose finds.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void anEngineCutOffInTheCountGoesOut(GameTestHelper h) {
		build(h, true);
		TestPlayer pilot = countDown(h);
		RocketNoseBlockEntity nose = noseAt(h, NOSE);
		h.runAfterDelay(LIT_BY, () -> {
			h.assertTrue(lit(h), "the engine should be lit by now");
			h.destroyBlock(core(keroseneTank(), KEROSENE));
		});
		h.runAfterDelay(LIT_BY + 20, () -> {
			h.assertTrue(nose.countdown() < 0, "with no engine under it the count should stop: " + nose.countdown());
			assertEngineOut(h, "the engine cut off should be out");
			pilot.stopRiding();
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ the flight

	/**
	 * A whole flight: lift-off, the climb to the edge of space, the crossing to the moon and the landing there, with
	 * a husk (which needs no air and doesn't burn in the sun) in its seat and five diamonds in its hold. Launched as
	 * its nose does at the end of a count: only a player can start one, and a test has none to send to the moon.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 3_000)
	public static void theRocketFliesToTheMoonAndLandsWithCrewAndCargo(GameTestHelper h) {
		build(h, true);
		ServerLevel overworld = h.getLevel();
		ServerLevel moon = overworld.getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		items(h.getBlockEntity(core(hold(), HOLD))).insertItem(0, new ItemStack(Items.DIAMOND, 5), false);
		Husk husk = husk(overworld, Vec3.atBottomCenterOf(h.absolutePos(BESIDE)));
		RocketSeat.sitDown(overworld, noseAt(h, NOSE).seats().get(0), husk);
		UUID crew = husk.getUUID();
		BlockPos column = h.absolutePos(core(engine(), ENGINE));
		h.runAfterDelay(2, () -> {
			RocketSurvey survey = survey(h, PAD);
			h.assertTrue(problems(survey).equals(List.of("no_crew", "spare_kerosene")),
				"a husk isn't crew, but nothing else should be wrong: " + problems(survey));
			h.assertTrue(survey.seated == 1 && survey.cargo == 5 * RocketPlan.ITEM_MASS,
				"a husk should be aboard and five diamonds in its hold: " + survey.seated + ", " + survey.cargo);
			RocketContraption contraption = new RocketContraption();
			try {
				h.assertTrue(contraption.assemble(overworld, survey.stack), "the rocket should assemble");
			} catch (AssemblyException e) {
				h.fail("the rocket wouldn't assemble: " + e.getMessage());
			}
			husk.removeVehicle();
			contraption.removeBlocksFromWorld(overworld, BlockPos.ZERO);
			RocketEntity rocket = RocketEntity.launch(overworld, contraption, survey);
			overworld.addFreshEntity(rocket);
			rocket.addSittingPassenger(husk, 0);
			// a second husk aboard with no seat of its own, as a command can put one
			Husk stowaway = husk(overworld, rocket.position());
			h.assertTrue(stowaway.startRiding(rocket, true), "a second husk should get aboard");
			UUID stowed = stowaway.getUUID();
			int[] ticks = { 0 };
			h.succeedWhen(() -> {
				ticks[0]++;
				// down on the moon, in blocks again, over the same spot
				moon.getChunk(column.getX() >> 4, column.getZ() >> 4);
				BlockPos landed = null;
				for (int y = moon.getMaxBuildHeight() - 1; y > moon.getMinBuildHeight(); y--) {
					BlockPos at = new BlockPos(column.getX(), y, column.getZ());
					BlockState state = moon.getBlockState(at);
					if (state.is(engine()) && engine().isCore(state)) {
						landed = at;
						break;
					}
				}
				h.assertTrue(landed != null, "the rocket should be down on the moon");
				RocketStack stack = RocketStack.of(moon, landed);
				h.assertTrue(kinds(stack).equals(TEST_ROCKET) && stack.pad == null,
					"the whole rocket should have landed, without its pad: " + kinds(stack));
				for (BlockPos part : stack.engine().parts())
					h.assertFalse(RocketEngineBlock.isLit(moon.getBlockState(part)), "its engine should be out");
				int foot = landed.getY();
				h.assertTrue(stack.engine().parts().stream().anyMatch(p -> p.getY() == foot
					&& moon.getBlockState(p.below()).isSolid()), "it should stand on the ground, not in the air");

				// its husk back in its seat in the nose that landed; the one with no seat set down beside it
				Entity rider = moon.getEntity(crew);
				RocketNoseBlockEntity nose = stack.noseEntity(moon);
				h.assertTrue(rider instanceof Husk && rider.isAlive(), "its husk should be on the moon: " + rider);
				h.assertTrue(nose != null && nose.seatedHere(rider), "in its seat: " + rider.getVehicle());
				Entity second = moon.getEntity(stowed);
				h.assertTrue(second instanceof Husk && second.isAlive() && !second.isPassenger(),
					"the husk with no seat should be set down on the moon: " + second);
				int ground = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, second.getBlockX(), second.getBlockZ());
				h.assertTrue(Math.abs(second.getY() - ground) < 1.01 && second.getX() > landed.getX() + 2,
					"on the ground beside the rocket: " + second.position() + ", ground " + ground);

				// what it didn't burn back in its tanks, the lowest kept fullest; its cargo with it
				int[] kero = amounts(moon, stack.of(Kind.KEROSENE_TANK)), lox = amounts(moon,
					stack.of(Kind.OXYGEN_TANK));
				int keroLeft = IntStream.of(kero).sum(), loxLeft = IntStream.of(lox).sum();
				h.assertTrue(lowestFullest(kero) && lowestFullest(lox), "the lowest tanks should be kept fullest: "
					+ Arrays.toString(kero) + ", " + Arrays.toString(lox));
				h.assertTrue(loxLeft > 1_000 && loxLeft < 8_000, "it should have burnt most of its oxygen: "
					+ Arrays.toString(lox));
				h.assertTrue(keroLeft > 3_000 && keroLeft < 10_000, "it should have kerosene left: "
					+ Arrays.toString(kero));
				BlockEntity hold = moon.getBlockEntity(stack.of(Kind.CARGO).get(0).core());
				h.assertTrue(hold instanceof RocketCargoBlockEntity cargo && cargo.itemCount() == 5
					&& items(cargo).getStackInSlot(0).is(Items.DIAMOND), "its diamonds should have come too");
				h.assertTrue(overworld.getEntitiesOfClass(RocketEntity.class,
					new AABB(column).inflate(8, 2_000, 8)).isEmpty(), "nothing should be left flying on Earth");
				McRemix.LOGGER.info("[gametest] the test rocket landed on the moon at y {}, {} s after lift-off, "
					+ "with {} mB of kerosene and {} of liquid oxygen left", foot, ticks[0] / 20, keroLeft, loxLeft);

				// nothing left on the moon for the next run
				rider.stopRiding();
				rider.discard();
				second.discard();
				for (RocketStack.Section section : stack.sections)
					for (BlockPos part : section.parts())
						moon.setBlock(part, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
			});
		});
	}

	/** mB in each tank section, bottom first; -1 for one with no tank. */
	static int[] amounts(ServerLevel level, List<RocketStack.Section> tanks) {
		return tanks.stream().mapToInt(s -> level.getBlockEntity(s.core()) instanceof RocketTankBlockEntity tank
			? tank.fluid().getAmount() : -1).toArray();
	}

	static boolean lowestFullest(int[] amounts) {
		for (int i = 0; i < amounts.length; i++)
			if (amounts[i] < 0 || i > 0 && amounts[i] > amounts[i - 1])
				return false;
		return true;
	}

	/** On the moon a rocket needs no pad: there is none to build, and it flies home off the ground. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aRocketOnTheMoonNeedsNoPad(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos over = h.absolutePos(PAD);
		BlockPos origin = new BlockPos(over.getX(), moon.getMaxBuildHeight() - 24, over.getZ());
		List<BlockPos> placed = new ArrayList<>();
		BlockPos at = origin;
		for (RocketSectionBlock<?> block : List.of(engine(), keroseneTank(), oxygenTank(), nose())) {
			List<BlockPos> parts = RocketSection.parts(block.kind, at);
			for (int part = 0; part < parts.size(); part++)
				moon.setBlock(parts.get(part), block.partState(part, HATCH), Block.UPDATE_ALL);
			placed.addAll(parts);
			at = at.above(block.kind.height);
		}
		RocketSurvey survey = RocketSurvey.of(moon, origin);
		for (BlockPos pos : placed)
			moon.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
		h.assertTrue(survey.trip == RocketSurvey.Trip.TO_EARTH, "from the moon it flies to Earth: " + survey.trip);
		h.assertTrue(problems(survey).equals(List.of("no_crew", "short")),
			"empty and with nobody aboard, it should need no pad: " + problems(survey));
		h.succeed();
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
}
