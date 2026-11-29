package com.mcremix.car.physics;

/** An axis-aligned box in world space: one box of a block's collision shape. */
public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
	public static final Box[] NONE = new Box[0];

	public boolean contains(double x, double y, double z) {
		return x > minX && x < maxX && y > minY && y < maxY && z > minZ && z < maxZ;
	}

	/** Whether this box fills the whole block cell at {@code x, y, z}. */
	public boolean isFullCell(int x, int y, int z) {
		return minX <= x + 1e-6 && minY <= y + 1e-6 && minZ <= z + 1e-6 && maxX >= x + 1 - 1e-6 && maxY >= y + 1 - 1e-6
			&& maxZ >= z + 1 - 1e-6;
	}
}
