package com.mcremix.accelerator;

import java.util.ArrayList;
import java.util.List;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where the blocks of one of the cyclotron's square multiblocks are (0.135.0): the magnet, an RF cavity, the ion
 * injector or the target station, each {@code size} blocks square and {@code height} tall. Its blocks are its parts,
 * numbered {@code x + size z + size² y} from its lowest north-west corner as drawn facing north; faced another way the
 * whole turns about its middle column, as a block model turns with its facing. Its rough shape is given in pixels
 * across the whole, as drawn facing north, and tools/gen_accelerator.py draws its models to the same numbers.
 */
public final class Footprint {
	private final int size, height, parts;
	private final List<AABB> solid = new ArrayList<>();
	private VoxelShaper[] shapes;

	public Footprint(int size, int height) {
		this.size = size;
		this.height = height;
		this.parts = size * size * height;
	}

	public int size() {
		return size;
	}

	public int height() {
		return height;
	}

	public int parts() {
		return parts;
	}

	/** Something solid, in pixels across the whole as drawn facing north, for its blocks' shapes. */
	public Footprint solid(double x0, double y0, double z0, double x1, double y1, double z1) {
		solid.add(new AABB(x0, y0, z0, x1, y1, z1));
		shapes = null;
		return this;
	}

	public int part(int x, int y, int z) {
		return x + size * z + size * size * y;
	}

	/** Where a part is from the lowest north-west corner, as drawn facing north. */
	public BlockPos local(int part) {
		return new BlockPos(part % size, part / (size * size), part / size % size);
	}

	/**
	 * Where something a local offset from the lowest north-west corner (as drawn facing north) is, faced
	 * {@code facing}: the whole turns about its middle column, as a block model turns about its middle.
	 */
	public BlockPos turn(BlockPos local, Direction facing) {
		int m = size - 1;
		int a = local.getX(), b = local.getZ();
		return switch (facing) {
			case EAST -> new BlockPos(m - b, local.getY(), a);
			case SOUTH -> new BlockPos(m - a, local.getY(), m - b);
			case WEST -> new BlockPos(b, local.getY(), m - a);
			default -> local;
		};
	}

	/**
	 * Where a point {@code (x, y, z)} pixels across the whole as drawn facing north is, in blocks from its lowest
	 * north-west corner, faced {@code facing}.
	 */
	public Vec3 turn(double x, double y, double z, Direction facing) {
		double half = size / 2.0;
		double a = x / 16 - half, b = z / 16 - half;
		return switch (facing) {
			case EAST -> new Vec3(half - b, y / 16, half + a);
			case SOUTH -> new Vec3(half - a, y / 16, half - b);
			case WEST -> new Vec3(half + b, y / 16, half - a);
			default -> new Vec3(half + a, y / 16, half + b);
		};
	}

	/** Where a part is from the lowest north-west corner, faced {@code facing}. */
	public BlockPos offset(int part, Direction facing) {
		return turn(local(part), facing);
	}

	/** The lowest north-west corner, from one of its parts. */
	public BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** Where something at {@code local} (as drawn facing north) is, for a whole whose corner is {@code origin}. */
	public BlockPos at(BlockPos origin, BlockPos local, Direction facing) {
		return origin.offset(turn(local, facing));
	}

	/** A part's shape, faced {@code facing}. */
	public VoxelShape shape(int part, Direction facing) {
		if (shapes == null) {
			VoxelShaper[] made = new VoxelShaper[parts];
			for (int p = 0; p < parts; p++)
				made[p] = VoxelShaper.forHorizontal(cellShape(p), Direction.NORTH);
			shapes = made;
		}
		return shapes[Math.max(0, Math.min(parts - 1, part))].get(facing);
	}

	/** A part's share of the whole's rough shape, as drawn facing north. */
	private VoxelShape cellShape(int part) {
		BlockPos cell = local(part);
		AABB box = new AABB(cell.getX() * 16, cell.getY() * 16, cell.getZ() * 16, cell.getX() * 16 + 16,
			cell.getY() * 16 + 16, cell.getZ() * 16 + 16);
		VoxelShape shape = Shapes.empty();
		for (AABB piece : solid) {
			if (!piece.intersects(box))
				continue;
			AABB in = piece.intersect(box).move(-box.minX, -box.minY, -box.minZ);
			if (in.getXsize() < 0.5 || in.getYsize() < 0.5 || in.getZsize() < 0.5)
				continue;
			shape = Shapes.or(shape, Block.box(in.minX, in.minY, in.minZ, in.maxX, in.maxY, in.maxZ));
		}
		return shape.optimize();
	}
}
