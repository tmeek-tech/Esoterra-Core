package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;

/**
 * The rocket's sums, the same for its nose's forecast and for the flight itself, so a rocket the nose passes makes the
 * trip: a block is a metre and a tick a twentieth of a second.
 * <ul>
 * <li>Each engine section pushes {@link #THRUST} newtons at full power, burning its stage's {@link Fuel} in liquid
 * oxygen at that fuel's mixture and giving the rocket the fuel's exhaust speed for every kilogram it throws out:
 * kerosene, dense and easy to keep, or liquid hydrogen (0.54.0), which goes further on a kilogram but takes about
 * three times the tank space.</li>
 * <li>A rocket is one or more {@link Stage}s, bottom first, with its holds, nose and crew on top (0.54.0, staging):
 * each stage an engine, the tanks over it and, under the next stage, a decoupler. Only the bottom stage burns, and when
 * it runs dry it drops away and the next one lights.</li>
 * <li>Each section weighs what it is made of, empty ({@link #ENGINE_MASS} and the rest), and each tank holds
 * {@link #TANK_CAPACITY} mB, about what a tank three blocks across and two tall really would.</li>
 * <li>A trip ({@link Route}) climbs straight up on full power to the edge of space, crosses out of sight, and comes down
 * {@link #ARRIVAL_HEIGHT} blocks over the far ground, braking on its engine to land, flown by its crew (0.54.0) or by
 * itself with no one to fly it. The crossing spends whatever the trip's delta-v leaves after the climb and the
 * landing's allowance, which is more than a perfect landing takes, so a crew has room to learn.</li>
 * </ul>
 * Pure Java, so it is tested without a world.
 */
public final class RocketPlan {
	public static final double DT = 0.05;

	/** An engine section's thrust at full power, in newtons. */
	public static final double THRUST = 1_500_000;
	/** Kilograms in a mB: the mod's kerosene, liquid oxygen and liquid hydrogen. */
	public static final double KEROSENE_DENSITY = 0.800, OXYGEN_DENSITY = 1.141, HYDROGEN_DENSITY = 0.071;

	/** What a stage burns in its liquid oxygen. */
	public enum Fuel {
		/** Exhaust speed near enough a kerosene engine's, at the mixture real ones run. */
		KEROSENE(2_900, 2.56, KEROSENE_DENSITY),
		/**
		 * Liquid hydrogen: about 40% more push from a kilogram, burnt six parts oxygen to one, but so light that a tank
		 * of it holds a fifteenth of a tank of kerosene's weight.
		 */
		HYDROGEN(4_000, 6.0, HYDROGEN_DENSITY);

		/** m/s for each kilogram thrown out; oxygen to fuel, by mass; kilograms in a mB of the fuel. */
		public final double exhaustSpeed, mixture, density;

		Fuel(double exhaustSpeed, double mixture, double density) {
			this.exhaustSpeed = exhaustSpeed;
			this.mixture = mixture;
			this.density = density;
		}

		/** Kilograms of propellant an engine burns a second at full power. */
		public double massFlow() {
			return THRUST / exhaustSpeed;
		}

		/** mB of the fuel, and of liquid oxygen, an engine burns a tick at full power. */
		public double fuelPerTick() {
			return massFlow() * DT / (1 + mixture) / density;
		}

		public double oxygenPerTick() {
			return massFlow() * DT * mixture / (1 + mixture) / OXYGEN_DENSITY;
		}

		/** Kilograms of propellant in these tanks that can burn, at the mixture: the rest is left over. */
		public double usable(double fuelMb, double oxygenMb) {
			double fuel = Math.max(0, fuelMb) * density;
			double oxygen = Math.max(0, oxygenMb) * OXYGEN_DENSITY;
			return Math.min(fuel * (1 + mixture), oxygen * (1 + mixture) / mixture);
		}

		/** mB of the fuel, and of liquid oxygen, in this much burnt propellant. */
		public double fuelIn(double propellant) {
			return propellant / (1 + mixture) / density;
		}

		public double oxygenIn(double propellant) {
			return propellant * mixture / (1 + mixture) / OXYGEN_DENSITY;
		}

		/** Propellant a burn of this delta-v takes from a rocket of this mass: the rocket equation. */
		public double propellantFor(double mass, double deltaV) {
			return mass * (1 - Math.exp(-deltaV / exhaustSpeed));
		}

		/** The delta-v this much propellant gives a rocket of this mass. */
		public double deltaV(double mass, double propellant) {
			if (propellant <= 0 || mass <= 0)
				return 0;
			if (propellant >= mass)
				return Double.POSITIVE_INFINITY;
			return exhaustSpeed * Math.log(mass / (mass - propellant));
		}
	}

	/** Kerosene's figures, as the rocket had only kerosene before 0.54.0. */
	public static final double EXHAUST_SPEED = Fuel.KEROSENE.exhaustSpeed, MIXTURE = Fuel.KEROSENE.mixture;
	public static final double MASS_FLOW = THRUST / EXHAUST_SPEED;
	/** mB a kerosene engine burns a tick at full power: about 9.1 of kerosene and 16.3 of liquid oxygen. */
	public static final double KEROSENE_PER_TICK = Fuel.KEROSENE.fuelPerTick();
	public static final double OXYGEN_PER_TICK = Fuel.KEROSENE.oxygenPerTick();

	public static final double EARTH_G = 9.81, MOON_G = 1.62;
	/**
	 * Delta-v for the whole trip from launch to landing, scaled down from the real 15 km/s so one stage can do it, and so
	 * a rocket of five tanks flies there and back (0.47.0: 4,500 and 1,200, from 6,000 and 1,500, as tanks of a true size
	 * would otherwise stand twenty blocks tall).
	 */
	public static final double TO_MOON = 4_500, TO_EARTH = 1_200;

	/** mB a tank section holds, of whichever it holds. */
	public static final int TANK_CAPACITY = 12_000;
	/**
	 * Kilograms the sections weigh empty: the engine with its fins, a tank, a hydrogen tank in its blankets, a cargo hold,
	 * the nose and its seats, and a decoupler (the ring of bolts a stage drops away on, which falls with it).
	 */
	public static final double ENGINE_MASS = 1_200, TANK_MASS = 350, HYDROGEN_TANK_MASS = 450, CARGO_MASS = 500,
		NOSE_MASS = 1_000, DECOUPLER_MASS = 250;
	/** Kilograms an item in a cargo hold weighs, and a rider. */
	public static final double ITEM_MASS = 10, RIDER_MASS = 100;
	/** The nose seats three, as Apollo's capsule did; a cargo hold holds as much as a double chest. */
	public static final int NOSE_SEATS = 3, CARGO_SLOTS = 54;
	/** Where the climb ends and the crossing begins. */
	public static final double EARTH_EDGE = 1_000, MOON_EDGE = 500;
	/** The crossing hands the rocket over this far above the ground it lands on, falling this fast. */
	public static final double ARRIVAL_HEIGHT = 400, ARRIVAL_SPEED = 40;
	/**
	 * The speed the flight computer sets down at; the fastest touchdown its legs take, over which they crumple
	 * (0.54.0); and the fastest that hurts no one aboard.
	 */
	public static final double TOUCHDOWN = 1.5, SOFT_LANDING = 3, HARD_LANDING = 6;
	/**
	 * What the crossing keeps back for the landing: more on Earth, where gravity is stronger. Since 0.54.0 a crew flies
	 * the landing, so this is several times what the flight computer would burn.
	 */
	public static final double MOON_LANDING_DV = 250, EARTH_LANDING_DV = 400;
	/**
	 * Flown by hand, full throttle is this many times the rocket's weight where it lands, or the engine's whole thrust
	 * if that is less: a throttle a crew can hold a hover on, a fifth of the way up, with enough over it to stop the
	 * fall it arrives in once they can see.
	 */
	public static final double PILOT_LIFT = 5;
	/** A rocket lifts off only with this much more thrust than weight. */
	public static final double MIN_LIFT = 1.1;
	/** The landing burn starts once braking would take this share of what the engines can do. */
	static final double BURN_AT = 0.7;
	/** A forecast gives up after ten minutes of flight. */
	static final int MAX_TICKS = 20 * 600;

	private RocketPlan() {}

	/** One way: the gravity it leaves, where its climb ends, its delta-v, and the gravity it lands in. */
	public record Route(double fromG, double edge, double deltaV, double toG, double landingDeltaV) {
		public static final Route OUT = new Route(EARTH_G, EARTH_EDGE, TO_MOON, MOON_G, MOON_LANDING_DV);
		public static final Route HOME = new Route(MOON_G, MOON_EDGE, TO_EARTH, EARTH_G, EARTH_LANDING_DV);

		/** The delta-v the crossing spends, given what the climb used. */
		public double crossing(double climbed) {
			return Math.max(0, deltaV - climbed - landingDeltaV);
		}
	}

	/**
	 * One stage of a rocket: what it burns, the mB of that fuel and of liquid oxygen in its tanks, and what it weighs
	 * empty (its engine, its tanks and the decoupler that drops with it).
	 */
	public record Stage(Fuel fuel, double fuelMb, double oxygenMb, double dryMass) {
		public double fluidMass() {
			return Math.max(0, fuelMb) * fuel.density + Math.max(0, oxygenMb) * OXYGEN_DENSITY;
		}

		public double mass() {
			return dryMass + fluidMass();
		}

		/** Its propellant that can burn: fuel and oxygen at its mixture. */
		public double usable() {
			return fuel.usable(fuelMb, oxygenMb);
		}

		/** What it weighs once {@code burnt} kilograms of its propellant are gone. */
		public double massAfter(double burnt) {
			return mass() - burnt;
		}

		/** This stage with {@code burnt} kilograms of its propellant gone from its tanks. */
		public Stage after(double burnt) {
			return new Stage(fuel, Math.max(0, fuelMb - fuel.fuelIn(burnt)), Math.max(0, oxygenMb - fuel.oxygenIn(burnt)),
				dryMass);
		}
	}

	/** What a rocket weighs: its stages and what rides on top of them. */
	public static double mass(List<Stage> stages, double payload) {
		double mass = payload;
		for (Stage stage : stages)
			mass += stage.mass();
		return mass;
	}

	/**
	 * Delta-v its stages can give it, each burnt out in turn and dropped, as the rocket equation has it with no gravity to
	 * climb against.
	 */
	public static double deltaV(List<Stage> stages, double payload) {
		double mass = mass(stages, payload), dv = 0;
		for (Stage stage : stages) {
			double usable = stage.usable();
			dv += stage.fuel.deltaV(mass, usable);
			mass -= stage.mass();
		}
		return dv;
	}

	/** A rocket flying straight up or down: its speed (up is positive), height, mass, and what it has burnt. */
	public static final class Flight {
		public double velocity;
		public double height;
		public double mass;
		/** Delta-v the engines have given so far, and the propellant that took. */
		public double deltaV;
		public double burnt;
		public int ticks;

		public Flight(double mass, double height, double velocity) {
			this.mass = mass;
			this.height = height;
			this.velocity = velocity;
		}

		/** One tick at this share of full power of an engine of {@code thrust} newtons, burning kerosene. */
		public void step(double throttle, double thrust, double gravity) {
			step(throttle, thrust, gravity, EXHAUST_SPEED, Double.POSITIVE_INFINITY);
		}

		/**
		 * One tick at this share of full power, of an engine of {@code thrust} newtons throwing its exhaust out at
		 * {@code exhaust} m/s, with no more than {@code most} kilograms of propellant to burn: what it burnt.
		 */
		public double step(double throttle, double thrust, double gravity, double exhaust, double most) {
			double force = thrust * throttle;
			double want = force / exhaust * DT;
			double used = Math.min(Math.min(mass, want), Math.max(0, most));
			if (want > 0 && used < want)
				force *= used / want;
			double push = mass > 0 ? force / mass : 0;
			velocity += (push - gravity) * DT;
			height += velocity * DT;
			deltaV += push * DT;
			mass -= used;
			burnt += used;
			ticks++;
			return used;
		}

		/** A burn of this delta-v all at once, as the crossing is, at this exhaust speed: what it burns. */
		public double burn(double dv, double exhaust) {
			double used = mass * (1 - Math.exp(-dv / exhaust));
			mass -= used;
			burnt += used;
			deltaV += dv;
			return used;
		}
	}

	/** Kerosene propellant a burn of this delta-v takes from a rocket of this mass. */
	public static double propellantFor(double mass, double deltaV) {
		return Fuel.KEROSENE.propellantFor(mass, deltaV);
	}

	/** The delta-v this much kerosene propellant gives a rocket of this mass. */
	public static double deltaV(double mass, double propellant) {
		return Fuel.KEROSENE.deltaV(mass, propellant);
	}

	/** Kilograms of kerosene propellant in these tanks that can burn, at the mixture. */
	public static double usable(double keroseneMb, double oxygenMb) {
		return Fuel.KEROSENE.usable(keroseneMb, oxygenMb);
	}

	/** mB of kerosene and of liquid oxygen in this much burnt kerosene propellant. */
	public static double keroseneIn(double propellant) {
		return Fuel.KEROSENE.fuelIn(propellant);
	}

	public static double oxygenIn(double propellant) {
		return Fuel.KEROSENE.oxygenIn(propellant);
	}

	/**
	 * The flight computer's landing burn, as a share of full power, {@code height} metres above where it lands: nothing
	 * until braking would take {@link #BURN_AT} of what the engine can do, then just enough to come to
	 * {@link #TOUCHDOWN} at the ground. Once {@code burning}, it keeps burning (at as little as nothing) to the ground.
	 */
	public static double landingThrottle(double height, double velocity, double mass, double thrust, double gravity,
		boolean burning) {
		if (thrust <= 0 || mass <= 0)
			return 0;
		double need = velocity >= 0 ? 0
			: (velocity * velocity - TOUCHDOWN * TOUCHDOWN) / (2 * Math.max(height, 0.05));
		double most = thrust / mass - gravity;
		if (!burning && need < BURN_AT * most)
			return 0;
		return Math.max(0, Math.min(1, (need + gravity) * mass / thrust));
	}

	/** The thrust a crew's full throttle gives a rocket of this mass, landing in this gravity. */
	public static double pilotThrust(double mass, double gravity) {
		return Math.min(THRUST, PILOT_LIFT * mass * gravity);
	}

	/** When a stage drops: in the climb, at a tick of it; in the crossing; or never, as it lands. */
	public static final int DROPS_IN_CROSSING = -2, LANDS = -1;

	/**
	 * What a trip will take, flown out in advance: whether it lifts off, and whether its fuel is enough; the delta-v of
	 * the climb, the crossing and the landing's allowance; how long the climb and a flight computer's landing take and
	 * how fast that lands; its mass on the ground after burning the whole allowance; which stage lands; when each stage
	 * drops ({@link #DROPS_IN_CROSSING}, {@link #LANDS}, or the climb's tick); and what each burns, in kilograms.
	 */
	public record Forecast(boolean lifts, boolean enough, double climbDeltaV, double crossingDeltaV,
		double landingDeltaV, int climbTicks, int landingTicks, double touchdown, double landedMass, int landingStage,
		int[] drops, double[] burnt) {
		public static final Forecast GROUNDED = new Forecast(false, false, 0, 0, 0, 0, 0, 0, 0, -1, new int[0],
			new double[0]);

		public double deltaV() {
			return climbDeltaV + crossingDeltaV + landingDeltaV;
		}

		/** Kilograms of propellant the whole trip burns, every stage's. */
		public double totalBurnt() {
			double sum = 0;
			for (double b : burnt)
				sum += b;
			return sum;
		}

		/** The stages left after it lands, with what is left in their tanks: what flies the next trip. */
		public List<Stage> left(List<Stage> stages) {
			List<Stage> list = new ArrayList<>();
			if (landingStage < 0)
				return list;
			for (int i = landingStage; i < stages.size(); i++)
				list.add(stages.get(i).after(burnt[i]));
			return list;
		}
	}

	/**
	 * The crossing's burn of {@code dv}, from stage {@code from} up, each stage burnt out in turn dropping away, then
	 * any bottom stage too short of fuel to make the landing alone dropped too, what it has left with it (a stage never
	 * drops in the landing, where it would fall on the ground under the rocket). {@code left} is each stage's kilograms
	 * still to burn, changed as it burns; {@code burnt} what each has burnt. What it hands on: the stage that lands, or -1
	 * if the fuel runs out, and the rocket's mass then.
	 */
	public record Crossing(int stage, double mass, List<Integer> dropped) {}

	public static Crossing cross(List<Stage> stages, int from, double mass, double dv, double landingDv, double[] left,
		double[] burnt) {
		List<Integer> dropped = new ArrayList<>();
		int s = from;
		double need = dv;
		while (need > 1e-9) {
			if (s >= stages.size())
				return new Crossing(-1, mass, dropped);
			Stage stage = stages.get(s);
			double can = stage.fuel.deltaV(mass, left[s]);
			if (can >= need) {
				double used = stage.fuel.propellantFor(mass, need);
				mass -= used;
				left[s] -= used;
				burnt[s] += used;
				need = 0;
			} else {
				mass -= left[s];
				burnt[s] += left[s];
				left[s] = 0;
				need -= can;
				mass -= dropWeight(stage, burnt[s]);
				dropped.add(s);
				s++;
			}
		}
		while (s < stages.size() && stages.get(s).fuel.deltaV(mass, left[s]) < landingDv) {
			if (s + 1 >= stages.size())
				return new Crossing(-1, mass, dropped);
			mass -= dropWeight(stages.get(s), burnt[s]);
			dropped.add(s);
			s++;
		}
		return new Crossing(s < stages.size() ? s : -1, mass, dropped);
	}

	/** What a stage weighs as it drops, having burnt this much of its propellant: everything else it carried. */
	public static double dropWeight(Stage stage, double burnt) {
		return stage.mass() - burnt;
	}

	/**
	 * Flies a trip of a rocket of these stages, bottom first, with {@code payload} kilograms riding on top, from
	 * {@code startY}: the climb on full power to the route's edge, staging as each stage runs dry; the crossing; and the
	 * landing on the stage left at the bottom.
	 */
	public static Forecast forecast(List<Stage> stages, double payload, double startY, Route route) {
		int n = stages.size();
		double mass = mass(stages, payload);
		if (n == 0 || mass <= 0 || THRUST < mass * route.fromG() * MIN_LIFT)
			return Forecast.GROUNDED;
		double[] left = new double[n], burnt = new double[n];
		int[] drops = new int[n];
		for (int i = 0; i < n; i++) {
			left[i] = stages.get(i).usable();
			drops[i] = LANDS;
		}
		Flight climb = new Flight(mass, startY, 0);
		int s = 0;
		while (climb.height < route.edge() && climb.ticks < MAX_TICKS) {
			if (left[s] <= 1e-9) {
				if (s + 1 >= n)
					break;
				climb.mass -= dropWeight(stages.get(s), burnt[s]);
				drops[s] = climb.ticks;
				s++;
			}
			double used = climb.step(1, THRUST, route.fromG(), stages.get(s).fuel.exhaustSpeed, left[s]);
			left[s] -= used;
			burnt[s] += used;
			if (climb.velocity < 0 && left[s] <= 1e-9 && s + 1 >= n)
				break;
		}
		double climbed = climb.deltaV;
		if (climb.height < route.edge())
			return new Forecast(true, false, climbed, 0, 0, climb.ticks, 0, 0, climb.mass, -1, drops, burnt);
		double crossingDv = route.crossing(climbed);
		Crossing crossing = cross(stages, s, climb.mass, crossingDv, route.landingDeltaV(), left, burnt);
		for (int dropped : crossing.dropped())
			drops[dropped] = DROPS_IN_CROSSING;
		if (crossing.stage() < 0)
			return new Forecast(true, false, climbed, crossingDv, 0, climb.ticks, 0, 0, crossing.mass(), -1, drops,
				burnt);
		Stage lander = stages.get(crossing.stage());
		Flight landing = land(crossing.mass(), THRUST, route.toG(), lander.fuel.exhaustSpeed);
		double allowance = lander.fuel.propellantFor(crossing.mass(), route.landingDeltaV());
		burnt[crossing.stage()] += allowance;
		return new Forecast(true, true, climbed, crossingDv, route.landingDeltaV(), climb.ticks, landing.ticks,
			-landing.velocity, crossing.mass() - allowance, crossing.stage(), drops, burnt);
	}

	/** The flight computer's landing alone, from the crossing's hand-over to the ground. */
	public static Flight land(double mass, double thrust, double gravity, double exhaust) {
		Flight landing = new Flight(mass, ARRIVAL_HEIGHT, -ARRIVAL_SPEED);
		boolean burning = false;
		while (landing.height > 0 && landing.ticks < MAX_TICKS) {
			double throttle = landingThrottle(landing.height, landing.velocity, landing.mass, thrust, gravity,
				burning);
			burning |= throttle > 0;
			landing.step(throttle, thrust, gravity, exhaust, Double.POSITIVE_INFINITY);
		}
		return landing;
	}
}
