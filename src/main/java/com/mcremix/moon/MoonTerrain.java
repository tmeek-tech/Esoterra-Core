package com.mcremix.moon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.ores.Hash;

/**
 * The shape of the moon's ground, as pure sums of the world's seed and where you are, so a chunk can be drawn on any
 * thread in any order and meet its neighbours (the design, "The moon, on the picks"). The ground is broad swells, low
 * where the dark plains (maria) lie and high where the bright highlands do, with craters laid on top of it: a few huge
 * basins, many middling ones with flat floors and a peak in the middle, and a great many small bowls. The plains are
 * younger, so they have fewer craters, no basins (they are what flooded them) and bright rays round their fresh ones.
 *
 * <p>Craters come from a grid for each size: each cell holds at most one, at a place and size drawn from the cell's
 * hash. A chunk gathers the craters that reach it once ({@link #craters}) and measures each column against those.
 */
public final class MoonTerrain {
	/** Where the highlands' ground lies on average, and the plains'. */
	public static final int HIGHLAND_LEVEL = 86, MARE_LEVEL = 66;
	/** The lowest and highest the ground goes. */
	public static final int FLOOR = 6, CEILING = 200;

	/** One size of crater: the grid it is drawn from, its radii and how many cells hold one, in highlands and plains. */
	private record Kind(int cell, double minRadius, double maxRadius, double highlands, double plains, int salt) {}

	private static final Kind[] KINDS = {
		new Kind(640, 90, 150, 0.55, 0.0, 11),
		new Kind(160, 22, 46, 0.60, 0.16, 12),
		new Kind(48, 6, 14, 0.55, 0.22, 13),
		new Kind(16, 2, 4.5, 0.40, 0.26, 14),
	};
	/** How far out a crater's rim and blanket of ejecta reach, in its radii. */
	public static final double REACH = 2.2;
	private static final double REACH_CUBED = 1 / (REACH * REACH * REACH);
	/** How far out a young crater's bright rays reach, in its radii. */
	public static final double RAY_REACH = 2.6;

	/**
	 * A crater: where it is, its radius to the rim's crest, how deep its floor lies below the ground round it and how
	 * high its rim stands above it. Complex ones have a flat floor and, if big, a peak in the middle; icy ones hold
	 * ice under their floors; young ones (on the plains) are bright, with rays.
	 */
	public record Crater(double x, double z, double radius, double depth, double rim, boolean complex, boolean peak,
		boolean icy, boolean young, long id) {

		double reach() {
			return radius * (young ? Math.max(REACH, RAY_REACH) : REACH);
		}
	}

	/** A boulder thrown out of a crater, lying half buried near its rim. */
	public record Boulder(double x, double y, double z, double radius, boolean plains) {}

	private final long seed;
	/** The last few sky stone meteorites worked out, by their craters: each takes some doing, and dozens of chunks ask. */
	private final Map<Long, SkyStoneMeteorite> skyStones = new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, SkyStoneMeteorite> eldest) {
			return size() > 48;
		}
	};

	public MoonTerrain(long seed) {
		this.seed = seed;
	}

	public long seed() {
		return seed;
	}

	// ---------------------------------------------------------------------------------------------- the swells

	/** How much (x, z) is dark plain rather than highland, from 0 to 1: a third or so of the moon is plain. */
	public double plains(double x, double z) {
		double swell = 0.7 * Hash.noise(seed ^ 0x51A7E1L, x, z, 1100) + 0.3 * Hash.noise(seed ^ 0x51A7E2L, x, z, 420);
		return smoothstep(-0.06, -0.18, swell);
	}

	/** The ground before any crater: rolling highlands, flat plains, and a slope between. */
	public double base(double x, double z, double plains) {
		double highlands = HIGHLAND_LEVEL + 9 * Hash.noise(seed ^ 0xB1A5E1L, x, z, 190)
			+ 4 * Hash.noise(seed ^ 0xB1A5E2L, x, z, 61) + 1.2 * Hash.noise(seed ^ 0xB1A5E3L, x, z, 17);
		double mare = MARE_LEVEL + 1.4 * Hash.noise(seed ^ 0xB1A5E4L, x, z, 97) + 0.4 * Hash.noise(seed ^ 0xB1A5E5L, x, z, 23);
		return highlands + (mare - highlands) * plains;
	}

	// ---------------------------------------------------------------------------------------------- craters

	/** Every crater whose rim, ejecta or rays reach the box from (x0, z0) to (x1, z1). */
	public List<Crater> craters(int x0, int z0, int x1, int z1) {
		List<Crater> found = new ArrayList<>();
		for (int k = 0; k < KINDS.length; k++) {
			Kind kind = KINDS[k];
			double reach = kind.maxRadius * Math.max(REACH, RAY_REACH);
			int cx0 = Math.floorDiv((int) Math.floor(x0 - reach), kind.cell);
			int cx1 = Math.floorDiv((int) Math.ceil(x1 + reach), kind.cell);
			int cz0 = Math.floorDiv((int) Math.floor(z0 - reach), kind.cell);
			int cz1 = Math.floorDiv((int) Math.ceil(z1 + reach), kind.cell);
			for (int cx = cx0; cx <= cx1; cx++)
				for (int cz = cz0; cz <= cz1; cz++) {
					Crater crater = crater(k, cx, cz);
					if (crater == null)
						continue;
					double nx = Math.max(x0, Math.min(x1, crater.x)), nz = Math.max(z0, Math.min(z1, crater.z));
					double dx = nx - crater.x, dz = nz - crater.z;
					double r = crater.reach();
					if (dx * dx + dz * dz < r * r)
						found.add(crater);
				}
		}
		return found;
	}

	/** The crater in one cell of one size's grid, or null where the cell has none. */
	Crater crater(int k, int cx, int cz) {
		Kind kind = KINDS[k];
		long id = Hash.mix(seed, kind.salt, cx, cz);
		Hash.Dice dice = new Hash.Dice(id);
		double x = (cx + dice.range(0.1, 0.9)) * kind.cell, z = (cz + dice.range(0.1, 0.9)) * kind.cell;
		double plains = plains(x, z);
		double chance = kind.highlands + (kind.plains - kind.highlands) * plains;
		if (dice.unit() >= chance)
			return null;
		// small ones far outnumber big ones
		double radius = kind.minRadius + (kind.maxRadius - kind.minRadius) * Math.pow(dice.unit(), 1.6);
		boolean young = plains > 0.5;
		// old highland craters are worn shallower by the ones that came after
		double wear = young ? 1 : dice.range(0.65, 1.0);
		boolean complex = radius >= 18;
		double depth, rim;
		if (complex) {
			depth = Math.min(0.16 * radius + 2, 26) * wear;
			rim = 0.045 * radius + 0.8;
		} else {
			depth = 0.36 * radius * dice.range(0.85, 1.1) * wear;
			rim = Math.max(0.6, 0.08 * radius);
		}
		boolean peak = complex && radius >= 26;
		// the deepest floors never see the sun, and keep ice: every basin's, and some big craters'
		boolean icy = !young && (k == 0 || (radius >= 34 && dice.unit() < 0.35));
		return new Crater(x, z, radius, depth, rim, complex, peak, icy, young, id);
	}

	/** How much a crater raises (rim, ejecta) or lowers (bowl) the ground at a distance from its middle. */
	static double profile(Crater c, double d) {
		double t = d / c.radius;
		if (t >= REACH)
			return 0;
		if (t >= 1)
			return c.rim * (1 / (t * t * t) - REACH_CUBED) / (1 - REACH_CUBED);
		if (!c.complex)
			return -c.depth + (c.depth + c.rim) * t * t;
		double floor = 0.42;
		double h;
		if (t < floor)
			h = -c.depth;
		else {
			double w = (t - floor) / (1 - floor);
			h = -c.depth + (c.depth + c.rim) * (w * w * (3 - 2 * w));
		}
		if (c.peak && t < 0.16)
			h += c.depth * 0.55 * 0.5 * (1 + Math.cos(Math.PI * t / 0.16));
		return h;
	}

	// ---------------------------------------------------------------------------------------------- columns

	/** What one column of ground is: how high, plain or highland, bright or dark at the top, and ice under it. */
	public record Column(double height, double plains, double brightness, int iceDepth, boolean blueIce) {}

	public Column column(double x, double z, List<Crater> craters) {
		double plains = plains(x, z);
		double h = base(x, z, plains);
		double bright = 0;
		int ice = 0;
		boolean blue = false;
		for (Crater c : craters) {
			double dx = x - c.x, dz = z - c.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			h += profile(c, d);
			double t = d / c.radius;
			if (c.young && c.radius >= 5)
				bright = Math.max(bright, rays(c, dx, dz, t));
			if (c.icy && t < 0.36) {
				ice = Math.max(ice, t < 0.2 ? 4 : 3);
				blue |= t < 0.14;
			}
		}
		return new Column(Math.max(FLOOR, Math.min(CEILING, h)), plains, bright, ice, blue);
	}

	/** The ground's height at (x, z), crater and all. */
	public double height(double x, double z, List<Crater> craters) {
		double h = base(x, z, plains(x, z));
		for (Crater c : craters) {
			double dx = x - c.x, dz = z - c.z;
			h += profile(c, Math.sqrt(dx * dx + dz * dz));
		}
		return Math.max(FLOOR, Math.min(CEILING, h));
	}

	/** The ground's height at (x, z), finding the craters there itself. */
	public double height(double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		return height(x, z, craters(bx, bz, bx, bz));
	}

	/**
	 * How likely a young crater makes this column's top bright, from 0 to 1: its bowl is fresh rock, and rays of it
	 * thrown out reach a long way over the dark plain, fading as they go.
	 */
	private static double rays(Crater c, double dx, double dz, double t) {
		if (t < 1)
			return 0.85;
		if (t >= RAY_REACH)
			return 0;
		double fade = 1 - (t - 1) / (RAY_REACH - 1);
		double blanket = t < 1.35 ? 0.7 * (1 - (t - 1) / 0.35) : 0;
		Hash.Dice dice = new Hash.Dice(c.id ^ 0x5A75L);
		int count = dice.range(9, 15);
		double angle = Math.atan2(dz, dx);
		double ray = 0;
		for (int i = 0; i < count; i++) {
			double at = dice.range(-Math.PI, Math.PI);
			double width = dice.range(0.05, 0.12);
			double off = Math.abs(Math.IEEEremainder(angle - at, 2 * Math.PI));
			if (off < width)
				ray = Math.max(ray, 1 - off / width);
		}
		return Math.max(blanket, ray * fade * 0.75);
	}

	// ---------------------------------------------------------------------------------------------- boulders

	/** The boulders round the rims of these craters that reach the box from (x0, z0) to (x1, z1). */
	public List<Boulder> boulders(List<Crater> craters, int x0, int z0, int x1, int z1) {
		List<Boulder> found = new ArrayList<>();
		for (Crater c : craters) {
			if (c.radius < 6 || c.radius > 48)
				continue;
			Hash.Dice dice = new Hash.Dice(c.id ^ 0xB0D1L);
			int count = (int) Math.round(c.radius / 4 * dice.range(0.5, 1.2));
			for (int i = 0; i < count; i++) {
				double angle = dice.range(-Math.PI, Math.PI);
				double dist = c.radius * dice.range(0.95, 1.55);
				double r = 0.7 + dice.unit() * Math.min(1.6, c.radius / 14);
				double x = c.x + Math.cos(angle) * dist, z = c.z + Math.sin(angle) * dist;
				if (x + r < x0 || x - r > x1 + 1 || z + r < z0 || z - r > z1 + 1)
					continue;
				double ground = height(x, z, craters);
				found.add(new Boulder(x, ground + 1 + r * 0.2, z, r, c.young));
			}
		}
		return found;
	}

	// ---------------------------------------------------------------------------------------------- meteorites

	/**
	 * The iron meteorites (0.160.0) in these craters whose metal, glass or pieces reach the box from (x0, z0) to (x1, z1).
	 * With {@code skyStones} about, a crater that holds one of those holds no iron one.
	 */
	public List<Meteorite> meteorites(List<Crater> craters, int x0, int z0, int x1, int z1, boolean skyStones) {
		List<Meteorite> found = new ArrayList<>();
		for (Crater c : craters) {
			Meteorite meteorite = skyStones && SkyStoneMeteorite.holdsOne(c) ? null : Meteorite.in(this, c);
			if (meteorite == null)
				continue;
			double r = meteorite.reach;
			if (meteorite.x + r > x0 && meteorite.x - r < x1 + 1 && meteorite.z + r > z0 && meteorite.z - r < z1 + 1)
				found.add(meteorite);
		}
		return found;
	}

	/**
	 * The sky stone meteorites (0.165.0) in these craters that reach the box from (x0, z0) to (x1, z1), for a game that has
	 * Applied Energistics.
	 */
	public List<SkyStoneMeteorite> skyStones(List<Crater> craters, int x0, int z0, int x1, int z1) {
		List<SkyStoneMeteorite> found = new ArrayList<>();
		for (Crater c : craters) {
			double most = SkyStoneMeteorite.mostReach(c);
			if (c.x + most < x0 || c.x - most > x1 + 1 || c.z + most < z0 || c.z - most > z1 + 1
				|| !SkyStoneMeteorite.holdsOne(c))
				continue;
			SkyStoneMeteorite meteorite;
			synchronized (skyStones) {
				meteorite = skyStones.computeIfAbsent(c.id, id -> SkyStoneMeteorite.in(this, c));
			}
			double r = meteorite.reach;
			if (meteorite.x + r > x0 && meteorite.x - r < x1 + 1 && meteorite.z + r > z0 && meteorite.z - r < z1 + 1)
				found.add(meteorite);
		}
		return found;
	}

	// ---------------------------------------------------------------------------------------------- ilmenite

	/** Over this, the basalt under the plains is ilmenite: lenses a few blocks down. */
	public static final double ILMENITE = 0.34;
	/** And over this, armalcolite (0.54.0): the hearts of the lenses, about a fifth of each. */
	public static final double ARMALCOLITE = 0.6;

	/**
	 * How far into a bed of titanium ore the basalt at this depth under the plains is: over {@link #ILMENITE} it is
	 * ilmenite, over {@link #ARMALCOLITE} armalcolite, and outside the beds' depths -1.
	 */
	public double bed(int x, int y, int z, int depth) {
		if (depth < 3 || depth > 12)
			return -1;
		double band = 1 - Math.abs(depth - 7) / 5.5;
		double lens = Hash.noise(seed ^ 0x11E1L, x, y * 2.2, z, 9) + 0.35 * Hash.noise(seed ^ 0x11E2L, x, y, z, 3.5);
		return lens * band;
	}

	/** Whether the basalt at this depth under the plains is a bed of ilmenite, or armalcolite at its heart. */
	public boolean ilmenite(int x, int y, int z, int depth) {
		return bed(x, y, z, depth) > ILMENITE;
	}

	/** A number in [0, 1) for one block, for scattering. */
	public double scatter(int x, int y, int z, int salt) {
		return Hash.unit(Hash.mix(seed, x, y, z, salt));
	}

	private static double smoothstep(double edge0, double edge1, double x) {
		double t = Math.max(0, Math.min(1, (x - edge0) / (edge1 - edge0)));
		return t * t * (3 - 2 * t);
	}
}
