package com.mcremix.ores;

import com.mcremix.ores.Formation.Mode;
import com.mcremix.ores.Formation.Pattern;
import com.mcremix.ores.Formation.Shape;
import com.mcremix.ores.Formation.Spec;
import com.mcremix.registry.ModOven;

import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

/**
 * One planned ore body: where it is, its size and its shape, all drawn from a hash of the world's seed and its cell, so
 * any chunk it reaches can draw its own part of it, in any order, and the parts meet ({@link OreBodies}).
 *
 * <p>Inside it, {@link #at} says what each block is: nothing (the rock stays), the body's own mineral, the mineral that
 * goes with it ({@code accessory}: pyrite through zinc pods), the ring round its core ({@code halo}: pyrite round
 * porphyry copper) or its weathered top ({@code cap}: malachite over it). {@link #place} turns that into the ore of the
 * rock the block is. A body that is a rock of its own with its mineral in it (lapis in marble, diamonds in kimberlite)
 * also has {@code ROCK}, its own rock with no ore in it, and coal's seams have {@code UNDERCLAY}, the bed of fire clay a
 * block thick under each of them (0.113.0). A pegmatite dike's heart is {@code CORE} (0.128.0): pollucite, along the
 * middle of the sheet where it is thickest.
 *
 * <p>Where the land cuts a body open (0.163.0; Taran, 2026-12-28: refine how the ores look "when exposed to the
 * surface"), it is drawn to be seen whole. Deep in the rock an ore is grains strewn through its body, of which a miner
 * sees a few blocks at a time; on a cliff they looked like noise, and a body's side like a cut-out. So in the open the
 * same ore gathers in patches a few blocks wide ({@link #outcrop}) that thin out into {@link OreBlock#LEAN lean} blocks,
 * a coal seam runs on in one line with no fire clay to break it, and marble fades into the rock that baked it.
 *
 * <p>A geode (0.169.0) has a {@code HOLLOW} in it, a cave's air, its walls lined with ore a block thick and closed off all
 * round by its own rock, so that no water runs in; {@link CelestineCrystals} sets the crystals on them. And a body with a
 * rock of its own may hold a second mineral beside its {@code ACCESSORY}, its {@code TRACE}: the columbite in pegmatite.
 */
final class Body {
	/** The lowest height fire clay lies at: none under the vanilla world's floor, y -64 (Taran, 2026-12-14). */
	static final int FIRE_CLAY_FLOOR = -64;
	static final int NONE = 0, MAIN = 1, ACCESSORY = 2, HALO = 3, CAP = 4, ROCK = 5, UNDERCLAY = 6, CORE = 7, RIM = 8,
		HOLLOW = 9, TRACE = 10;
	/** Added to what a block is where only a little of its ore shows, at the edge of a patch in the open. */
	static final int LEAN = 16;
	/** A depth not looked up: the body does not need to know how far under the ground a block is. */
	static final int NO_DEPTH = Integer.MIN_VALUE;

	private static final long EDGE = 0x5ED6E1L, WAVE = 0xA7E5L, PINCH = 0x91C4L, WEB = 0x3EBL, CLUMP = 0xC1B9L,
		WITH = 0xACCE55L, CAP_LINE = 0xCA9L, XENO = 0x8E9011L, FRAY = 0xF4A7L, HEART = 0xC0E3L, OPEN = 0x09E2L,
		BAKED = 0xBA4EDL, ODD = 0x0DDL;
	/** How far a vein's middle wanders off its plane, in blocks. */
	private static final double WANDER = 1.5;
	/** How far a pipe's middle wanders off its line as it rises, in blocks. */
	static final double PIPE_WANDER = 1.5;
	/** How many blocks across the lumps in a geode's walls are. */
	private static final double GEODE_ROUGH = 4;
	/** How thick a geode's rock is round its hollow, its lining with it, in blocks. */
	static final int SHELL = 2;
	/** How much of a pipe is blocks of the rock it broke through, caught up in it: where this noise is higher. */
	private static final double XENOLITHS = 0.6;
	/** In the open, ore that is this little over the edge of its patch is lean ({@link #outcrop}). */
	private static final double FADE = 0.14;

	/** How far in from the open air a block lies ({@link Land#cover}): asked only of the blocks a body's shape holds. */
	interface Cover {
		int at(int x, int y, int z);
	}

	/** A body deep in the rock, or one looked at as if it were. */
	static final Cover BURIED = (x, y, z) -> Land.DEEP;

	final Formation formation;
	final Spec spec;
	final long seed;
	/** The centre: {@code cv} is its height, or for a body set by depth, how far under the ground it is. */
	final double cx, cv, cz;
	final double a, b, c;
	final double cos, sin;
	/** A bed's tilt across its strike, and a vein's dip from flat (its sign picks which way it leans). */
	final double tanDip, sinDip, cosDip;
	/** Its bounds: x and z in the world, v as {@link #cv} is measured. */
	final int minX, maxX, minZ, maxZ, minV, maxV;
	private final double[] podT, podV, podR, seams;

	private Body(Formation formation, long seed, double cx, double cv, double cz, Hash.Dice dice) {
		this.formation = formation;
		this.spec = formation.spec;
		this.seed = seed;
		this.cx = cx;
		this.cv = cv;
		this.cz = cz;
		Spec s = spec;
		a = dice.range(s.aMin, s.aMax);
		b = dice.range(s.bMin, s.bMax);
		c = dice.range(s.cMin, s.cMax);
		double strike = dice.unit() * Math.PI;
		cos = Math.cos(strike);
		sin = Math.sin(strike);
		double dip = Math.toRadians(dice.range(s.dipMin, s.dipMax));
		double lean = dice.unit() < 0.5 ? -1 : 1;
		tanDip = Math.tan(dip) * lean;
		sinDip = Math.sin(dip);
		cosDip = Math.cos(dip) * lean;
		double grow = Math.sqrt(1 + s.rough);
		double across, up;
		if (s.shape == Shape.PODS) {
			int n = dice.range(s.podsMin, s.podsMax);
			podT = new double[n];
			podV = new double[n];
			podR = new double[n];
			double far = 0, high = 0;
			for (int p = 0; p < n; p++) {
				podT[p] = (n == 1 ? 0 : -a + 2 * a * p / (n - 1)) + dice.range(-2.0, 2.0);
				podR[p] = dice.range(s.podMin, s.podMax);
				podV[p] = dice.range(-3.0, 3.0);
				far = Math.max(far, Math.abs(podT[p]) + podR[p] * grow);
				high = Math.max(high, Math.abs(podV[p]) + podR[p] * 0.75 * grow);
			}
			across = far;
			up = high;
		} else {
			podT = podV = podR = null;
			// seams that fray run on past their edge, as far again as a share of their size
			across = Math.max(a, c) * grow * (1 + s.fray);
			up = b * grow;
		}
		if (s.shape == Shape.SEAMS) {
			int n = dice.range(s.seamsMin, s.seamsMax);
			double spacing = dice.range(s.spacingMin, s.spacingMax);
			seams = new double[n];
			for (int p = 0; p < n; p++)
				seams[p] = (p - (n - 1) / 2.0) * spacing + dice.range(-0.5, 0.5);
			up = (n - 1) / 2.0 * spacing + 0.5 + b + s.undulate;
		} else
			seams = null;
		switch (s.shape) {
			case BED -> up = b + s.undulate + Math.abs(tanDip) * c * grow;
			case VEIN -> {
				double sheet = WANDER + 1.6 * c;
				across = Math.hypot(a * grow, sheet + b * grow * Math.abs(cosDip));
				up = sheet + b * grow;
			}
			case PIPE -> {
				across = Math.max(a, c) * grow + Math.abs(tanDip) * b + PIPE_WANDER;
				up = b;
			}
			case GEODE -> {
				across = (Math.max(a, c) + SHELL) * grow;
				up = (b + SHELL) * grow;
			}
			default -> {}
		}
		minX = (int) Math.floor(cx - across) - 1;
		maxX = (int) Math.ceil(cx + across) + 1;
		minZ = (int) Math.floor(cz - across) - 1;
		maxZ = (int) Math.ceil(cz + across) + 1;
		if (s.shape == Shape.BLANKET) {
			// from its top down, never above the ground
			minV = Math.max(0, (int) Math.round(cv));
			maxV = minV + (int) Math.ceil(2 * b) + 1;
		} else {
			// a block more under seams with underclay, for the bed under the lowest
			minV = (int) Math.floor(cv - up) - (s.underclay ? 2 : 1);
			maxV = (int) Math.ceil(cv + up) + 1;
		}
	}

	/**
	 * The body of {@code formation} in cell ({@code i}, {@code k}) and slice {@code j} of its heights, or null where the
	 * cell has none. Only the climate over its centre is looked up, and only when a body is likely.
	 */
	static Body plan(Formation formation, long worldSeed, int i, int j, int k, WorldGenLevel level) {
		return plan(formation, worldSeed, i, j, k, (x, z) -> SurfaceClimate.at(level, x, z).is(formation.spec.biomes));
	}

	/** Whether the ground over a body's centre is in its formation's biomes. */
	interface Climate {
		boolean inBiomes(int x, int z);
	}

	/** As {@link #plan(Formation, long, int, int, int, WorldGenLevel)}, asking {@code climate} about its ground. */
	static Body plan(Formation formation, long worldSeed, int i, int j, int k, Climate climate) {
		Spec s = formation.spec;
		long seed = Hash.mix(worldSeed, i, j, k, 0x0B0D1E5L + formation.ordinal());
		Hash.Dice dice = new Hash.Dice(seed);
		double roll = dice.unit();
		if (roll >= Math.max(s.chanceIn, s.chanceOut))
			return null;
		double cx = (i + dice.unit()) * s.cell, cz = (k + dice.unit()) * s.cell;
		double cv;
		if (s.mode == Mode.HEIGHT) {
			double slice = (s.vMax - s.vMin) / (double) s.stack;
			cv = s.vMin + slice * (j + dice.unit());
		} else
			cv = dice.range((double) s.vMin, s.vMax);
		if (s.biomes != null && s.chanceIn != s.chanceOut) {
			boolean in = climate.inBiomes((int) Math.floor(cx), (int) Math.floor(cz));
			if (roll >= (in ? s.chanceIn : s.chanceOut))
				return null;
		}
		return new Body(formation, seed, cx, cv, cz, dice);
	}

	/** Whether any block of column ({@code x}, {@code z}) can be in the body: cheap, so most columns are passed over. */
	boolean reaches(int x, int z) {
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
		double u = dx * cos + dz * sin, s = -dx * sin + dz * cos;
		double grow = 1 + spec.rough;
		return switch (spec.shape) {
			case VEIN -> sq(u / a) <= grow;
			case PODS -> Math.abs(u) <= a + 2 + spec.podMax * 1.2 && Math.abs(s) <= spec.podMax * 1.2;
			case PIPE -> sq(Math.max(0, Math.abs(u) - Math.abs(tanDip) * b - PIPE_WANDER) / a) + sq(s / c) <= grow;
			case GEODE -> sq(u / (a + SHELL)) + sq(s / (c + SHELL)) <= grow;
			default -> sq(u / a) + sq(s / c) <= grow * sq(1 + spec.fray);
		};
	}

	/** As {@link #at(int, int, int, int, int, Cover)}, deep in the rock. */
	int at(int x, int y, int z, int v, int depth) {
		return at(x, y, z, v, depth, BURIED);
	}

	/**
	 * What block ({@code x}, {@code y}, {@code z}) is in this body: {@link #NONE}, {@link #MAIN}, {@link #ACCESSORY},
	 * {@link #HALO}, {@link #CAP}, {@link #ROCK}, {@link #UNDERCLAY}, {@link #CORE}, {@link #RIM}, {@link #HOLLOW} or
	 * {@link #TRACE}, with {@link #LEAN} added where only a little of its ore shows.
	 *
	 * @param v     its height, or for a body set by depth, how far under the ground it is
	 * @param depth how far under the ground it is, or {@link #NO_DEPTH} where the body does not ask
	 * @param cover how far in from the open air a block is
	 */
	int at(int x, int y, int z, int v, int depth, Cover cover) {
		Spec s = spec;
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz, dv = v + 0.5 - cv;
		double u = dx * cos + dz * sin, w = -dx * sin + dz * cos;
		double d; // 0 at its heart, 1 at its edge
		double layer = 0; // a bed's height inside it, for its bands; how far down a pipe it is, 0 at its top
		double fromTop = 0; // how far under a bed's top a block's middle is
		double inner = -1; // how far from a vein's middle to its wall a block is, 0 to 1; elsewhere d
		double out = 0; // how far out into its fray a seam's block is: 0 within its edge, 1 where the last of it gives out
		switch (s.shape) {
			case LENS, STOCK -> {
				double q = sq(u / a) + sq(dv / b) + sq(w / c);
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, y, z, 7);
				if (q > edge)
					return NONE;
				d = q / edge;
			}
			case BED -> {
				double q = sq(u / a) + sq(w / c);
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, z, 9);
				if (q > edge)
					return NONE;
				d = q / edge;
				layer = dv - s.undulate * Hash.noise(seed ^ WAVE, x, z, 23) - tanDip * w;
				double half = Math.max(0.5, b * (1 - 0.45 * d));
				if (Math.abs(layer) > half)
					return NONE;
				// a bed set by depth is measured downward
				fromTop = s.mode == Mode.DEPTH ? half + layer : half - layer;
			}
			case VEIN -> {
				double across = w * sinDip + dv * cosDip, down = w * cosDip - dv * sinDip;
				double q = sq(u / a) + sq(down / b);
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, y, z, 9);
				if (q > edge)
					return NONE;
				d = q / edge;
				double middle = WANDER * Hash.noise(seed ^ WAVE, x, y, z, 14);
				double swell = 0.4 + 0.6 * (1 + Hash.noise(seed ^ PINCH, x, y, z, 10));
				double half = c * swell * (1 - 0.5 * d);
				if (Math.abs(across - middle) > half)
					return NONE;
				inner = Math.abs(across - middle) / Math.max(half, 1e-6);
			}
			case PODS -> {
				double best = Double.MAX_VALUE;
				for (int p = 0; p < podT.length; p++) {
					double r = podR[p];
					double q = sq((u - podT[p]) / r) + sq((dv - podV[p]) / (r * 0.75)) + sq(w / r);
					best = Math.min(best, q);
				}
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, y, z, 5);
				if (best > edge)
					return NONE;
				d = best / edge;
			}
			case BLANKET -> {
				double q = sq(u / a) + sq(w / c);
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, z, 8);
				if (q > edge)
					return NONE;
				d = q / edge;
				long thick = Math.round(2 * b * (0.55 + 0.45 * Hash.noise(seed ^ WAVE, x, z, 11)) * (1 - 0.4 * d));
				// where a bank cuts a solid bed open it starts right under the turf, or its ends stick out as odd squares
				boolean bank = s.pattern == Pattern.SOLID && v >= 1 && v < minV + Math.max(3, thick)
					&& cover.at(x, y, z) == 0;
				if (!bank && (v < minV || v >= minV + Math.max(1, thick)))
					return NONE;
			}
			case SEAMS -> {
				double q = sq(u / a) + sq(w / c);
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, z, 9);
				if (q > edge) {
					if (s.fray <= 0)
						return NONE;
					out = (Math.sqrt(q / edge) - 1) / s.fray;
					if (out >= 1)
						return NONE;
				}
				d = Math.min(1, q / edge);
				double h = dv - s.undulate * Hash.noise(seed ^ WAVE, x, z, 19);
				// a seam that frays thins to a block at its edge and runs on a block thick; one that does not stops there
				double half = s.fray > 0 ? 0.5 + Math.max(0, b - 0.5) * (1 - d) : Math.max(0.5, b * (1 - 0.4 * d));
				boolean in = false, under = false;
				for (int n = 0; n < seams.length && !in; n++) {
					// past its edge each seam breaks into patches, fewer and smaller the further out, until none is left
					if (out > 0 && 0.5 + 0.5 * Hash.noise(seed ^ FRAY ^ n, x, z, 4) <= 0.1 + 0.8 * out)
						continue;
					double off = h - seams[n];
					in = Math.abs(off) <= half;
					// the block under a seam's lowest, all along it: the soil its swamp grew in
					under |= s.underclay && y >= FIRE_CLAY_FLOOR && off < -half && off >= -half - 1;
				}
				// in the open its pale bed would break the seam's dark line up
				if (!in)
					return under && cover.at(x, y, z) == Land.DEEP ? UNDERCLAY : NONE;
			}
			case PIPE -> {
				double t = (dv + b) / (2 * b); // 0 at its root, 1 at its top
				if (t < 0 || t > 1)
					return NONE;
				double axis = tanDip * dv + PIPE_WANDER * Hash.noise(seed ^ WAVE, 0.5, y, 0.5, 21);
				double share = s.taper + (1 - s.taper) * t;
				double q = sq((u - axis) / (a * share)) + sq(w / (c * share));
				double edge = 1 + s.rough * Hash.noise(seed ^ EDGE, x, y, z, 6);
				if (q > edge)
					return NONE;
				// a block of the rock it broke through, caught up in it
				if (Hash.noise(seed ^ XENO, x, y, z, 5) > XENOLITHS)
					return NONE;
				d = q / edge;
				layer = 1 - t;
			}
			case GEODE -> {
				double q = sq(u / (a + SHELL)) + sq(dv / (b + SHELL)) + sq(w / (c + SHELL));
				if (q > 1 + s.rough)
					return NONE;
				if (hollow(x, y, z, v))
					return HOLLOW;
				// its lining is every block one side of which is the hollow's, so nothing outside ever touches it
				boolean lining = false;
				for (Direction side : Direction.values())
					lining |= hollow(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ(), v + side.getStepY());
				if (!lining)
					return q > 1 + s.rough * Hash.noise(seed ^ EDGE, x, y, z, GEODE_ROUGH) ? NONE : ROCK;
				d = 0;
			}
			default -> throw new IllegalStateException(s.shape.name());
		}

		boolean open = cover.at(x, y, z) != Land.DEEP;
		if (open && s.matrix == OwnRock.MARBLE && d > 0.74 + 0.2 * Hash.noise(seed ^ BAKED, x, y, z, 4))
			return RIM;
		// where a body that is a rock of its own has no ore, it is still that rock
		int bare = s.matrix != null ? ROCK : NONE;
		int what = MAIN;
		double grain = Hash.unit(Hash.mix(seed, x, y, z));
		int shows = open ? outcrop(x, y, z, v, depth, d, layer, fromTop, inner, out, grain) : MAIN;
		if (shows == NONE)
			return bare;
		if (!open)
			switch (s.pattern) {
				case SPECKS -> {
					double clump = 0.5 + 0.5 * Hash.noise(seed ^ CLUMP, x, y, z, 3);
					if (0.5 * grain + 0.5 * clump >= s.fill * (1.2 - 0.4 * d))
						return bare;
				}
				case BANDS -> {
					if ((Math.floorMod((int) Math.floor(layer), 2)) != 0 || grain >= s.fill)
						return bare;
				}
				case STOCKWORK -> {
					boolean veinlet = Math.abs(Hash.noise(seed ^ WEB, x, y, z, 5)) < (0.06 + 0.08 * (1 - d)) * s.fill;
					if (!veinlet && grain >= 0.1 * (1 - d) * s.fill)
						return bare;
				}
				case DENDRITIC -> {
					double ridge = 1 - Math.abs(Hash.noise(seed ^ WEB, x, y, z, 4));
					if (ridge < 0.82 && grain >= 0.12)
						return bare;
				}
				case SOLID -> {}
				case SCATTER -> {
					if (grain >= s.fill * (0.6 + 0.8 * layer))
						return bare;
				}
				case CROWN -> {
					if (crown(x, z, d, fromTop) <= 0)
						return bare;
				}
			}
		if (s.halo != null && d > 0.7)
			what = HALO;
		if (s.accessory != null && Hash.unit(Hash.mix(seed ^ WITH, x, y, z)) < s.accessoryShare)
			what = ACCESSORY;
		if (s.trace != null && Hash.unit(Hash.mix(seed ^ ODD, x, y, z)) < s.traceShare)
			what = TRACE;
		// a dike's heart, along its middle and the inner half of it: half its ore there is the core's mineral
		if (s.core != null && (inner < 0 ? d : inner) < s.coreShare && d < 0.5
			&& Hash.unit(Hash.mix(seed ^ HEART, x, y, z)) < 0.5)
			what = CORE;
		if (s.cap != null && depth != NO_DEPTH) {
			// leached bare in its last few blocks, weathered green above the cap line
			if (depth <= 3)
				return NONE;
			if (depth <= s.capDepth + 3 * Hash.noise(seed ^ CAP_LINE, x, z, 13)) {
				if (what != MAIN)
					return NONE;
				what = CAP;
			}
		}
		return shows == LEAN ? what | LEAN : what;
	}

	/** Whether a block is in a geode's hollow: an ellipsoid with walls as rough as a cave's. */
	private boolean hollow(int x, int y, int z, int v) {
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
		double u = dx * cos + dz * sin, w = -dx * sin + dz * cos;
		double q = sq(u / a) + sq((v + 0.5 - cv) / b) + sq(w / c);
		return q <= 1 - spec.rough || q <= 1 + spec.rough && q <= 1 + spec.rough * Hash.noise(seed ^ EDGE, x, y, z,
			GEODE_ROUGH);
	}

	/**
	 * How far a block is inside the seam that runs a block under a bed's top, in broad patches: 0 or less where it is not
	 * in it. The seam is a block thick, two where the bed is at its thickest.
	 */
	private double crown(int x, int z, double d, double fromTop) {
		if (fromTop < 1 || fromTop >= (b * (1 - 0.45 * d) >= 3 ? 3 : 2))
			return 0;
		return spec.fill * (1.2 - 0.4 * d) - (0.5 + 0.5 * Hash.noise(seed ^ CLUMP, x, z, 11));
	}

	/**
	 * How much ore shows at a block of the body in the open: none ({@link #NONE}), a little ({@link #LEAN}) or all a block
	 * holds ({@link #MAIN}). About as much ore as deep in the rock, but in patches a few blocks wide, or along veins and
	 * bands, thinner toward the body's edge, where the last of it is lean.
	 *
	 * @param d     how far out from the body's heart the block is: 1 at its edge
	 * @param inner how far from a vein's middle to its wall, or less than 0
	 * @param out   how far out into its fray a seam's block is
	 */
	private int outcrop(int x, int y, int z, int v, int depth, double d, double layer, double fromTop, double inner,
		double out, double grain) {
		Spec s = spec;
		return switch (s.pattern) {
			case SPECKS -> {
				double far = inner < 0 ? d : Math.max(d, 0.6 * inner * inner);
				double patch = 0.5 + 0.5 * Hash.noise(seed ^ OPEN, x, y, z, 3.5);
				// a flat bed has more of itself near its middle than a lens has, and a geode's lining is all of it as rich
				double most = s.shape == Shape.GEODE ? 1.2 : s.shape == Shape.BED || s.shape == Shape.BLANKET ? 1.45 : 1.55;
				yield fade(s.fill * (most - far) - 0.88 * patch - 0.12 * grain);
			}
			// each band in lengths of its own
			case BANDS -> {
				double band = Math.floor(layer);
				double run = 0.5 + 0.5 * Hash.noise(seed ^ OPEN, x, 9 * band, z, 5);
				yield Math.floorMod((int) band, 2) != 0 ? NONE : fade(s.fill * (1.35 - 0.8 * d) - 0.9 * run - 0.1 * grain);
			}
			// the veinlets alone, a little wider, with none of the grains between them
			case STOCKWORK -> along(Hash.noise(seed ^ WEB, x, y, z, 5), (0.08 + 0.08 * (1 - d)) * s.fill);
			case DENDRITIC -> along(Hash.noise(seed ^ WEB, x, y, z, 4), 0.22);
			case SOLID -> {
				// a seam pinches out into its fray, and lies thin where it comes out on a slope's tread
				if (s.fray > 0)
					yield out > 0 || depth == 0 || d > 0.8 ? LEAN : MAIN;
				if (s.shape != Shape.BLANKET)
					yield MAIN;
				// a bed of the soil is earth with a few of its grains right under the turf and round its edge
				double edge = d + 0.25 * Hash.noise(seed ^ OPEN, x, z, 5);
				yield edge > 0.95 ? NONE : v < 2 || edge > 0.65 ? LEAN : MAIN;
			}
			case SCATTER -> grain < s.fill * (0.6 + 0.8 * layer) ? MAIN : NONE;
			case CROWN -> fade(crown(x, z, d, fromTop));
		};
	}

	/** What shows of a vein that runs where {@code noise} is 0 and is {@code half} of it wide to each side. */
	private static int along(double noise, double half) {
		return fade(2 * FADE * (1 - Math.abs(noise) / half));
	}

	/** What shows of ore {@code over} the edge of its patch by so much. */
	private static int fade(double over) {
		return over <= 0 ? NONE : over < FADE ? LEAN : MAIN;
	}

	/**
	 * Whether a block is within {@code blocks} of a vein's sheet, in it or beside it, for what grows on the rock round one
	 * ({@link AutuniteCrusts}).
	 */
	boolean near(int x, int y, int z, double blocks) {
		double dx = x + 0.5 - cx, dz = z + 0.5 - cz, dv = y + 0.5 - cv;
		double u = dx * cos + dz * sin, w = -dx * sin + dz * cos;
		double across = w * sinDip + dv * cosDip, down = w * cosDip - dv * sinDip;
		return Math.abs(across) <= c + blocks && sq(u / (a + blocks)) + sq(down / (b + blocks)) <= 1;
	}

	/** The block {@code what} makes of {@code old}, or null where {@code old} is not a rock it occurs in. */
	BlockState place(int what, BlockState old) {
		return place(what, old, ElementCaves.there());
	}

	/** The same, given whether there are caves that hold the minerals of a body such as this one ({@link ElementCaves}). */
	BlockState place(int what, BlockState old, boolean caves) {
		if ((what & LEAN) != 0) {
			BlockState ore = place(what & ~LEAN, old, caves);
			return ore != null ? OreBlock.lean(ore) : null;
		}
		Spec s = spec;
		// the diorite whose heat baked the marble, where that lies in plain stone; other rocks meet it as they are
		if (what == RIM)
			return old.is(Blocks.STONE) ? Blocks.DIORITE.defaultBlockState() : null;
		if (what == HOLLOW)
			return hollowed(old) ? Blocks.CAVE_AIR.defaultBlockState() : null;
		if (s.matrix != null) {
			BlockState rock = s.matrix.place(old);
			if (rock == null || what == ROCK)
				return rock;
			// a pegmatite's lepidolite through it and pollucite at its heart (0.128.0), and the odd columbite (0.169.0), in
			// its own rock as its spodumene
			Mineral mineral = what == ACCESSORY && s.accessory != null ? s.accessory
				: what == TRACE && s.trace != null ? s.trace : what == CORE && s.core != null ? s.core : s.mineral;
			// barren of what the element caves hold
			BlockState ore = caves && s.inElementCaves && ElementCaves.MINERALS.contains(mineral) ? null
				: Rocks.ore(mineral, rock);
			return ore != null ? ore : rock;
		}
		if (s.rock != null)
			return s.rock.place(old);
		if (s.soft && !OwnRock.soft(old))
			return null;
		return switch (what) {
			case ACCESSORY -> {
				BlockState ore = Rocks.ore(s.accessory, old);
				yield ore != null ? ore : Rocks.ore(s.mineral, old);
			}
			// fire clay, only in the rock its seam's mineral lies in: never out in a cave's air or water, or in dirt
			case UNDERCLAY -> Rocks.ore(s.mineral, old) != null ? ModOven.FIRE_CLAY.getDefaultState() : null;
			case HALO -> Rocks.ore(s.halo, old);
			case CAP -> Rocks.ore(s.cap, old);
			default -> Rocks.ore(s.mineral, old);
		};
	}

	/**
	 * Whether a geode's hollow takes a block away: rock, ground, an ore, water or lava, but not what somebody built, nor an
	 * amethyst geode's shell.
	 */
	private static boolean hollowed(BlockState old) {
		return OwnRock.soft(old) || OwnRock.hard(old) || old.is(Tags.Blocks.ORES) || old.is(Blocks.WATER)
			|| old.is(Blocks.LAVA);
	}

	private static double sq(double t) {
		return t * t;
	}
}
