package com.mcremix.car.physics;

/**
 * What a tyre finds underfoot (0.48.0): how hard it can grip, as the peak friction coefficient of an off-road tyre on
 * it; how hard it is to roll over, as a share of the load (rolling resistance); and how far a tyre sinks into it, in
 * metres. Rain makes an open surface slicker ({@link #wet()}).
 */
public record Surface(String name, double grip, double rolling, double sink) {
	public static final Surface ROAD = new Surface("road", 0.95, 0.015, 0);
	public static final Surface PLANKS = new Surface("planks", 0.8, 0.02, 0);
	public static final Surface METAL = new Surface("metal", 0.6, 0.012, 0);
	public static final Surface GLASS = new Surface("glass", 0.6, 0.012, 0);
	public static final Surface PATH = new Surface("path", 0.82, 0.03, 0.01);
	public static final Surface DIRT = new Surface("dirt", 0.75, 0.05, 0.02);
	public static final Surface GRAVEL = new Surface("gravel", 0.62, 0.07, 0.03);
	public static final Surface SAND = new Surface("sand", 0.5, 0.15, 0.06);
	public static final Surface CLAY = new Surface("clay", 0.45, 0.1, 0.03);
	public static final Surface FARMLAND = new Surface("farmland", 0.55, 0.12, 0.04);
	public static final Surface MUD = new Surface("mud", 0.35, 0.22, 0.08);
	public static final Surface SOUL_SAND = new Surface("soul_sand", 0.4, 0.3, 0.1);
	public static final Surface SNOW = new Surface("snow", 0.32, 0.08, 0.05);
	public static final Surface ICE = new Surface("ice", 0.12, 0.01, 0);
	public static final Surface PACKED_ICE = new Surface("packed_ice", 0.09, 0.01, 0);
	public static final Surface BLUE_ICE = new Surface("blue_ice", 0.06, 0.01, 0);
	public static final Surface LEAVES = new Surface("leaves", 0.45, 0.2, 0.05);
	public static final Surface WOOL = new Surface("wool", 0.6, 0.04, 0.01);
	public static final Surface HONEY = new Surface("honey", 0.9, 0.6, 0.02);
	public static final Surface SLIME = new Surface("slime", 0.8, 0.05, 0.02);

	public static final Surface[] ALL = { ROAD, PLANKS, METAL, GLASS, PATH, DIRT, GRAVEL, SAND, CLAY, FARMLAND, MUD,
		SOUL_SAND, SNOW, ICE, PACKED_ICE, BLUE_ICE, LEAVES, WOOL, HONEY, SLIME };

	private static final Surface[] WET = new Surface[ALL.length];

	static {
		for (int i = 0; i < ALL.length; i++) {
			Surface s = ALL[i];
			WET[i] = new Surface(s.name, s.grip * 0.75, s.rolling * (s.sink > 0 ? 1.2 : 1), s.sink);
		}
	}

	/** The same surface in the rain: a quarter less grip, and loose ground a little softer. */
	public Surface wet() {
		for (int i = 0; i < ALL.length; i++)
			if (ALL[i] == this)
				return WET[i];
		return this;
	}

	public static Surface named(String name) {
		for (Surface s : ALL)
			if (s.name.equals(name))
				return s;
		return null;
	}
}
