package com.mcremix.rocket;

/**
 * The rocket's sums, the same for its nose's forecast and for the flight itself, so a rocket the nose passes makes the
 * trip: a block is a metre and a tick a twentieth of a second.
 * <ul>
 * <li>The engine section pushes {@link #THRUST} newtons at full power and burns kerosene and liquid oxygen at
 * {@link #MIXTURE} parts oxygen to one of kerosene by mass, {@link #KEROSENE_PER_TICK} and {@link #OXYGEN_PER_TICK} mB
 * a tick, giving the rocket {@link #EXHAUST_SPEED} m/s for every kilogram it throws out.</li>
 * <li>Each section weighs what it is made of, empty ({@link #ENGINE_MASS} and the rest), and each tank holds
 * {@link #TANK_CAPACITY} mB, about what a tank three blocks across and two tall really would: so nearly two oxygen
 * tanks burn with each kerosene tank (0.47.0).</li>
 * <li>A trip ({@link Route}) climbs straight up on full power to the edge of space, crosses out of sight, and comes down
 * {@link #ARRIVAL_HEIGHT} blocks over the far ground, braking on its engines to land. The crossing spends whatever the
 * trip's delta-v leaves after the climb and an allowance for the landing.</li>
 * </ul>
 * Pure Java, so it is tested without a world.
 */
public final class RocketPlan {
	public static final double DT = 0.05;

	/** The engine section's thrust at full power, in newtons. */
	public static final double THRUST = 1_500_000;
	/** Exhaust speed, m/s: a kerosene and oxygen engine's, near enough. */
	public static final double EXHAUST_SPEED = 2_900;
	/** Kilograms of propellant one engine burns a second at full power. */
	public static final double MASS_FLOW = THRUST / EXHAUST_SPEED;
	/** Oxygen to kerosene, by mass, as real kerosene engines run. */
	public static final double MIXTURE = 2.56;
	/** Kilograms in a mB: the mod's kerosene and liquid oxygen. */
	public static final double KEROSENE_DENSITY = 0.800, OXYGEN_DENSITY = 1.141;
	/** mB the engine burns a tick at full power: about 9.1 of kerosene and 16.3 of liquid oxygen. */
	public static final double KEROSENE_PER_TICK = MASS_FLOW * DT / (1 + MIXTURE) / KEROSENE_DENSITY;
	public static final double OXYGEN_PER_TICK = MASS_FLOW * DT * MIXTURE / (1 + MIXTURE) / OXYGEN_DENSITY;

	public static final double EARTH_G = 9.81, MOON_G = 1.62;
	/**
	 * Delta-v for the whole trip from launch to landing, scaled down from the real 15 km/s so one stage can do it, and so
	 * a rocket of five tanks flies there and back (0.47.0: 4,500 and 1,200, from 6,000 and 1,500, as tanks of a true size
	 * would otherwise stand twenty blocks tall).
	 */
	public static final double TO_MOON = 4_500, TO_EARTH = 1_200;

	/** mB of kerosene or of liquid oxygen a tank section holds. */
	public static final int TANK_CAPACITY = 12_000;
	/** Kilograms the sections weigh empty: the engine with its fins, a tank, a cargo hold, the nose and its seats. */
	public static final double ENGINE_MASS = 1_200, TANK_MASS = 350, CARGO_MASS = 500, NOSE_MASS = 1_000;
	/** Kilograms an item in a cargo hold weighs, and a rider. */
	public static final double ITEM_MASS = 10, RIDER_MASS = 100;
	/** The nose seats three, as Apollo's capsule did; a cargo hold holds as much as a double chest. */
	public static final int NOSE_SEATS = 3, CARGO_SLOTS = 54;
	/** Where the climb ends and the crossing begins. */
	public static final double EARTH_EDGE = 1_000, MOON_EDGE = 500;
	/** The crossing hands the rocket over this far above the ground it lands on, falling this fast. */
	public static final double ARRIVAL_HEIGHT = 400, ARRIVAL_SPEED = 40;
	/** The speed the landing burn sets down at, and the fastest touchdown that is still a landing. */
	public static final double TOUCHDOWN = 1.5, HARD_LANDING = 6;
	/** What the crossing keeps back for the landing: more on Earth, where gravity is stronger. */
	public static final double MOON_LANDING_DV = 60, EARTH_LANDING_DV = 120;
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

		/** One tick at this share of full power, of engines giving {@code thrust} newtons together. */
		public void step(double throttle, double thrust, double gravity) {
			double force = thrust * throttle;
			double push = mass > 0 ? force / mass : 0;
			velocity += (push - gravity) * DT;
			height += velocity * DT;
			deltaV += push * DT;
			double used = Math.min(mass, force / EXHAUST_SPEED * DT);
			mass -= used;
			burnt += used;
			ticks++;
		}

		/** A burn of this much delta-v all at once, as the crossing is: what it burns. */
		public double burn(double dv) {
			double used = propellantFor(mass, dv);
			mass -= used;
			burnt += used;
			deltaV += dv;
			return used;
		}
	}

	/** Propellant a burn of this delta-v takes from a rocket of this mass: the rocket equation. */
	public static double propellantFor(double mass, double deltaV) {
		return mass * (1 - Math.exp(-deltaV / EXHAUST_SPEED));
	}

	/** The delta-v this much propellant gives a rocket of this mass. */
	public static double deltaV(double mass, double propellant) {
		if (propellant <= 0 || mass <= 0)
			return 0;
		if (propellant >= mass)
			return Double.POSITIVE_INFINITY;
		return EXHAUST_SPEED * Math.log(mass / (mass - propellant));
	}

	/** Kilograms of propellant in these tanks that can burn, at the engines' mixture: the rest is left over. */
	public static double usable(double keroseneMb, double oxygenMb) {
		double kerosene = keroseneMb * KEROSENE_DENSITY;
		double oxygen = oxygenMb * OXYGEN_DENSITY;
		return Math.min(kerosene * (1 + MIXTURE), oxygen * (1 + MIXTURE) / MIXTURE);
	}

	/** mB of kerosene and of liquid oxygen in this much burnt propellant. */
	public static double keroseneIn(double propellant) {
		return propellant / (1 + MIXTURE) / KEROSENE_DENSITY;
	}

	public static double oxygenIn(double propellant) {
		return propellant * MIXTURE / (1 + MIXTURE) / OXYGEN_DENSITY;
	}

	/**
	 * The landing burn's share of full power, {@code height} metres above where it lands: nothing until braking would
	 * take {@link #BURN_AT} of what the engines can do, then just enough to come to {@link #TOUCHDOWN} at the ground.
	 * Once {@code burning}, it keeps burning (at as little as nothing) to the ground.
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

	/** What a trip will take, flown out in advance. */
	public record Forecast(boolean lifts, double burnt, double climbDeltaV, double crossingDeltaV,
		double landingDeltaV, int climbTicks, int landingTicks, double touchdown, double landedMass) {
		public static final Forecast GROUNDED = new Forecast(false, Double.POSITIVE_INFINITY, 0, 0, 0, 0, 0, 0, 0);

		public double deltaV() {
			return climbDeltaV + crossingDeltaV + landingDeltaV;
		}
	}

	/**
	 * Flies a trip of a rocket weighing {@code mass} kilograms with this many engines, from {@code startY}: the climb
	 * on full power to the route's edge, the crossing, and the landing. Its fuel is taken as endless; what it burnt is
	 * set against what the rocket carries.
	 */
	public static Forecast forecast(double mass, int engines, double startY, Route route) {
		double thrust = engines * THRUST;
		if (engines <= 0 || mass <= 0 || thrust < mass * route.fromG() * MIN_LIFT)
			return Forecast.GROUNDED;
		Flight climb = new Flight(mass, startY, 0);
		while (climb.height < route.edge() && climb.ticks < MAX_TICKS)
			climb.step(1, thrust, route.fromG());
		double climbed = climb.deltaV;
		double crossing = route.crossing(climbed);
		climb.burn(crossing);
		Flight landing = land(climb.mass, thrust, route.toG());
		return new Forecast(true, climb.burnt + landing.burnt, climbed, crossing, landing.deltaV, climb.ticks,
			landing.ticks, -landing.velocity, landing.mass);
	}

	/** The landing alone, from the crossing's hand-over to the ground. */
	public static Flight land(double mass, double thrust, double gravity) {
		Flight landing = new Flight(mass, ARRIVAL_HEIGHT, -ARRIVAL_SPEED);
		boolean burning = false;
		while (landing.height > 0 && landing.ticks < MAX_TICKS) {
			double throttle = landingThrottle(landing.height, landing.velocity, landing.mass, thrust, gravity,
				burning);
			burning |= throttle > 0;
			landing.step(throttle, thrust, gravity);
		}
		return landing;
	}
}
