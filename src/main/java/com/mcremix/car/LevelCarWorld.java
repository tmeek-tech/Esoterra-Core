package com.mcremix.car;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.car.physics.Box;
import com.mcremix.car.physics.CarWorld;
import com.mcremix.car.physics.Surface;
import com.mcremix.moon.Moon;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A car's view of the world it drives in (0.48.0): the blocks' collision boxes, what each is made of and whether rain
 * falls on it, the water standing there, and the pull of gravity. What it looks up it keeps for the tick, as each
 * substep asks again. Ground not loaded is a wall, so a car never drops through it.
 */
public final class LevelCarWorld implements CarWorld {
	private final Level level;
	private final Long2ObjectOpenHashMap<Box[]> boxes = new Long2ObjectOpenHashMap<>();
	private final Long2ObjectOpenHashMap<Surface> surfaces = new Long2ObjectOpenHashMap<>();
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	/** Other cars' bodies, as boxes in the cells they reach into, so cars bump rather than pass through each other. */
	private final Long2ObjectOpenHashMap<List<Box>> others = new Long2ObjectOpenHashMap<>();

	public LevelCarWorld(Level level) {
		this.level = level;
	}

	/** Forgets what it looked up, for a new tick. */
	public void clear() {
		boxes.clear();
		surfaces.clear();
		others.clear();
	}

	/** Adds another car's body for this tick, as boxes, each filed under the cells it reaches into. */
	public void addObstacle(Box box) {
		int x0 = floor(box.minX()), x1 = floor(box.maxX() - 1e-7), y0 = floor(box.minY()), y1 = floor(box.maxY() - 1e-7),
			z0 = floor(box.minZ()), z1 = floor(box.maxZ() - 1e-7);
		for (int x = x0; x <= x1; x++)
			for (int y = y0; y <= y1; y++)
				for (int z = z0; z <= z1; z++) {
					double ax = Math.max(box.minX(), x), ay = Math.max(box.minY(), y), az = Math.max(box.minZ(), z);
					double bx = Math.min(box.maxX(), x + 1), by = Math.min(box.maxY(), y + 1), bz = Math.min(box.maxZ(), z + 1);
					others.computeIfAbsent(BlockPos.asLong(x, y, z), k -> new ArrayList<>()).add(new Box(ax, ay, az, bx, by, bz));
					boxes.remove(BlockPos.asLong(x, y, z));
				}
	}

	@Override
	public Box[] boxes(int x, int y, int z) {
		long key = BlockPos.asLong(x, y, z);
		Box[] found = boxes.get(key);
		if (found == null) {
			found = look(x, y, z);
			List<Box> extra = others.get(key);
			if (extra != null) {
				Box[] all = new Box[found.length + extra.size()];
				System.arraycopy(found, 0, all, 0, found.length);
				for (int i = 0; i < extra.size(); i++)
					all[found.length + i] = extra.get(i);
				found = all;
			}
			boxes.put(key, found);
		}
		return found;
	}

	private Box[] look(int x, int y, int z) {
		pos.set(x, y, z);
		if (level.isOutsideBuildHeight(pos))
			return Box.NONE;
		if (!level.isLoaded(pos))
			return new Box[] { new Box(x, y, z, x + 1, y + 1, z + 1) };
		BlockState state = level.getBlockState(pos);
		if (state.isAir())
			return Box.NONE;
		VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.empty());
		if (shape.isEmpty())
			return Box.NONE;
		List<AABB> parts = shape.toAabbs();
		Box[] out = new Box[parts.size()];
		for (int i = 0; i < out.length; i++) {
			AABB a = parts.get(i);
			out[i] = new Box(x + a.minX, y + a.minY, z + a.minZ, x + a.maxX, y + a.maxY, z + a.maxZ);
		}
		return out;
	}

	@Override
	public Surface surface(int x, int y, int z) {
		long key = BlockPos.asLong(x, y, z);
		Surface found = surfaces.get(key);
		if (found == null) {
			pos.set(x, y, z);
			found = level.isLoaded(pos) ? CarSurfaces.of(level.getBlockState(pos)) : Surface.ROAD;
			if (level.isRainingAt(pos.move(0, 1, 0)))
				found = found.wet();
			surfaces.put(key, found);
		}
		return found;
	}

	@Override
	public double water(int x, int y, int z) {
		pos.set(x, y, z);
		if (!level.isLoaded(pos))
			return 0;
		FluidState fluid = level.getFluidState(pos);
		if (fluid.isEmpty() || !fluid.is(FluidTags.WATER))
			return 0;
		return fluid.getHeight(level, pos);
	}

	@Override
	public double gravity() {
		return Moon.is(level) ? Moon.MOON_G : Moon.EARTH_G;
	}

	@Override
	public boolean air() {
		return !Moon.is(level);
	}

	private static int floor(double v) {
		int i = (int) v;
		return v < i ? i - 1 : i;
	}
}
