package com.mcremix.car.physics;

/** What the car's physics asks of the world it drives in. */
public interface CarWorld {
	/** The collision boxes of the block at {@code x, y, z}, in world space; {@link Box#NONE} where it has none. */
	Box[] boxes(int x, int y, int z);

	/** What the top of the block at {@code x, y, z} is like to drive on. */
	Surface surface(int x, int y, int z);

	/** How high water stands in the block at {@code x, y, z}, as a share of the block: 0 for none, up to 1. */
	double water(int x, int y, int z);

	/** The pull of gravity, in m/s². */
	double gravity();

	/** Whether there is air: for the engine to breathe, and for drag. */
	boolean air();
}
