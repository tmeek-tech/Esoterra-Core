package com.mcremix.pile;

/**
 * The physics of a graphite pile (0.132.0, the element goal's tenth stage), in one place, its numbers worked out by
 * simulation before any block was placed (project memory, element-goal-stage-10), and changed in 0.139.0 for a pile
 * more fun to run (Taran: "this might be a case of realism getting in the way of it being fun"): a pile goes critical
 * five blocks a side rather than eight, bigger ones have power to spare that rods hold back, it runs up in half a minute
 * and settles in two or three rather than swinging for ten, and a rod is worth three times what it was.
 * <p>
 * <b>How many neutrons each one makes.</b> Natural uranium in graphite multiplies neutrons by at most
 * {@link #K_MAX}, and only if the slugs are spread out in the graphite: each slug counts by how much graphite lies on
 * the four sides of its channel ({@link Pile#moderation}), and how many such slugs there are to the volume of the pile's
 * box, {@code s}, gives the multiplication of a pile too big to lose any, k-infinity = K_MAX s / (s + {@link #HALF}).
 * Neutrons leak out of a pile's faces, more the smaller it is: by 1 / (1 + {@link #MIGRATION} B²), B² the box's
 * buckling, pi² over each side plus one, squared, summed. Five blocks a side with four lines through it (two each way,
 * a block in from each face) is enough, 1.035; six or more a side with a line every other row makes 1.09 to 1.11, more
 * than its heat alone can hold back, so a bigger pile needs its rods.
 * <p>
 * <b>Where they are.</b> The flux is thickest in the middle and falls away to the faces as a cosine along each axis
 * ({@link Pile#flux}). A control rod or a block of gadolinium solution takes neutrons by the square of the flux where
 * it is, a block of rod {@link #ROD_WORTH} times that (a spent slug a tenth, a target a fifth): a shaft of rods down
 * through the middle takes an eight-block pile from 1.11 to 0.98, a five-block one from 1.035 to 0.79.
 * <p>
 * <b>How fast.</b> Power multiplies by k a generation, {@link #GENERATION} seconds counting the delayed neutrons, so a
 * pile one percent over grows about one and a half percent a second, and a five-block pile runs up past a kilowatt in
 * half a minute. A neutron source, or the slugs' own few spontaneous
 * fissions, keeps a pile below critical at a power its multiplication holds it up to, S / (1 - k).
 * <p>
 * <b>How hot.</b> All the power heats the graphite, {@link #HEAT_CAPACITY} kJ a degree a block; boilers on top draw
 * {@link #BOILER_DRAW} kW for each degree over 100 C under them, and its faces lose a little to the air. Hotter graphite
 * slows the neutrons less well: k falls by {@link #GRAPHITE_COEFF} a degree, so a pile left alone settles where its
 * heat holds it at k = 1: a five-block pile about 310 C, or 230 C with a boiler three across drawing on it, safe for
 * aluminium cans; a bigger one, its rods out, 750 C or more, past what aluminium stands. Each slug is hotter than the
 * graphite round it by its power over {@link #SLUG_CONDUCTANCE}, which takes off more ({@link #FUEL_COEFF}) at once,
 * so a pile running up checks itself before its graphite has warmed and settles without swinging.
 */
public final class PileModel {
	// ------------------------------------------------------------------------------------------------ criticality

	/** What a lattice of natural uranium in graphite multiplies neutrons by at best, with slugs to spare. */
	public static final double K_MAX = 1.26;
	/** Moderated slugs to the block of the box at which k-infinity is half its best. */
	public static final double HALF = 0.0216;
	/** How far neutrons wander before they are taken, squared, in blocks: the further, the more leak out. */
	public static final double MIGRATION = 0.08;
	/** What a box with holes in it (shafts, missing blocks) keeps: 1 - HOLE_LOSS for one all holes. */
	public static final double HOLE_LOSS = 0.2;
	/** What a fresh block of control rod takes for the flux squared where it is: three times what it took before 0.139.0. */
	public static final double ROD_WORTH = 3.0;

	// ------------------------------------------------------------------------------------------------ feedback

	/** What each degree of the graphite over 20 C takes off k. */
	public static final double GRAPHITE_COEFF = 1e-4;
	/** What each degree of the slugs over the graphite takes off k. */
	public static final double FUEL_COEFF = 1e-3;
	/** kW a slug gives the graphite round it for each degree it is hotter. */
	public static final double SLUG_CONDUCTANCE = 3.0;

	// ------------------------------------------------------------------------------------------------ kinetics

	/** Seconds a generation of neutrons takes, the delayed ones counted: slow enough to watch it climb. */
	public static final double GENERATION = 0.6;
	/** kW each slug's own spontaneous fissions give as a source. */
	public static final double SPONTANEOUS = 1e-7;
	/** The most power the sums are let run to, in kW, so a pile run away can't overflow them. */
	public static final double MOST_POWER = 2e6;

	// ------------------------------------------------------------------------------------------------ heat

	/** kJ to heat a block of the pile a degree: little enough that it warms in a few minutes. */
	public static final double HEAT_CAPACITY = 1.5;
	/** kW lost to the air for each degree over 20 C, at each face of the pile open to anything not its own. */
	public static final double AIR_LOSS = 0.005;
	/** kW a boiler draws for each degree over {@link #BOILS_FROM} C, at each block of the pile under it. */
	public static final double BOILER_DRAW = 0.5;
	public static final double BOILS_FROM = 100;
	/** The share of the power the fission products' decay goes on giving, and how many seconds it takes to follow. */
	public static final double DECAY_SHARE = 0.06, DECAY_TIME = 60;
	/** kW a burning channel adds: uranium and graphite burning in air. */
	public static final double FIRE = 30;
	/** The hottest the graphite is let go, in C. */
	public static final double HOTTEST = 3000;

	// ------------------------------------------------------------------------------------------------ heat given

	/** Graphite temperatures at which a boiler on top is warmed passively, then heated 1 a block, then 2 (C). */
	public static final double PASSIVE_FROM = 100, WARM_FROM = 200, HOT_FROM = 400;
	/** How far under each it has to fall again before the boilers are told it has. */
	public static final double HYSTERESIS = 5;

	// ------------------------------------------------------------------------------------------------ fuel

	/** kJ a slug makes before it is spent: 300 MJ, about two hours in a five-block pile heating a boiler. */
	public static final double SLUG_ENERGY = 300_000;
	/** How much a slug's fissions fall off as it burns: a slug nearly spent makes half what a fresh one does. */
	public static final double BURN_LOSS = 0.5;

	private PileModel() {}

	/** k-infinity of a lattice with {@code s} moderated slugs to the block. */
	public static double kInfinity(double s) {
		return s <= 0 ? 0 : K_MAX * s / (s + HALF);
	}

	/** What stays in of the neutrons in a box {@code a} by {@code b} by {@code c} blocks. */
	public static double nonLeakage(int a, int b, int c) {
		double buckling = Math.PI * Math.PI * (1.0 / sq(a + 1) + 1.0 / sq(b + 1) + 1.0 / sq(c + 1));
		return 1 / (1 + MIGRATION * buckling);
	}

	/** The flux along one axis of {@code n} blocks at block {@code i} (0 to n-1), 1 in the middle. */
	public static double cosine(int i, int n) {
		return Math.cos(Math.PI * (i + 0.5 - n / 2.0) / (n + 1));
	}

	/** The sum of the squared flux along one axis of {@code n} blocks. */
	public static double squares(int n) {
		double sum = 0;
		for (int i = 0; i < n; i++)
			sum += sq(cosine(i, n));
		return sum;
	}

	/** k as hot as it is: cold k, less what hot graphite and slugs hotter still take off. */
	public static double hot(double kCold, double graphite, double fuelOver) {
		return kCold * (1 - GRAPHITE_COEFF * (graphite - 20) - FUEL_COEFF * fuelOver);
	}

	/**
	 * The power {@code dt} seconds on at {@code k}, a source of {@code source} kW feeding it: exact for k held still,
	 * so steps of a tick stay true however fast it grows.
	 */
	public static double step(double power, double k, double source, double dt) {
		double excess = k - 1;
		double next;
		if (Math.abs(excess) < 1e-9)
			next = power + source / GENERATION * dt;
		else {
			double rate = excess / GENERATION;
			next = (power + source / excess) * Math.exp(Math.min(rate * dt, 50)) - source / excess;
		}
		return Math.max(0, Math.min(MOST_POWER, next));
	}

	/** Seconds for the power to double at {@code k}, or infinity if it isn't growing. */
	public static double doubling(double k) {
		return k <= 1 ? Double.POSITIVE_INFINITY : GENERATION * Math.log(2) / (k - 1);
	}

	/** What Create's boilers get from a block of the pile at {@code celsius}, the boilers having last been told {@code was}. */
	public static int boilerHeat(double celsius, int was) {
		int level = celsius >= HOT_FROM ? 2 : celsius >= WARM_FROM ? 1 : celsius >= PASSIVE_FROM ? 0 : -1;
		if (level < was) {
			// falling: only once it is a little under the line, so a pile hovering on one doesn't flicker
			double line = was == 2 ? HOT_FROM : was == 1 ? WARM_FROM : PASSIVE_FROM;
			if (celsius > line - HYSTERESIS)
				return was;
		}
		return level;
	}

	static double sq(double x) {
		return x * x;
	}
}
