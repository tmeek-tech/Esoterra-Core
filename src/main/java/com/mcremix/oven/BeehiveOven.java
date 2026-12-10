package com.mcremix.oven;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModOven;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A beehive oven's shape (0.112.0, Taran: "Can you add a beehive oven for smelting anything above hot?" and "Can you
 * also make it a multiblock?"): three blocks across and four tall, laid in Fire Bricks a block at a time (vanilla's
 * Bricks until 0.112.0; Taran's card: "Fire bricks, a new block") with a gap left in the front for its door, its middle
 * left hollow for its chamber and a hole left in its top for its chimney mouth ({@link #BLUEPRINT}). Formed, it is an
 * eight-sided brick oven on a footing course, its walls standing straight up to the height of its chamber's roof and then
 * narrowing in a cone two blocks high (Taran, 2026-12-10: "change the model back to a two block high slanted roof";
 * 0.113.0 to 0.116.0 had it in the top block alone) to a square chimney collar, as a beehive kiln is built but with no dome (Taran, 2026-12-09: no domes, spheres or large flat-textured
 * surfaces): a low firebox in the front of its footing, an arched door into its chamber over it, and its chimney mouth
 * in the top.
 * <p>
 * Its blocks are its parts, numbered {@code x + 3z + 9y} from its lowest north-west corner as drawn facing north, the
 * front to the north; faced another way the whole turns about its middle. Pixel sizes are across the whole oven as drawn
 * facing north (48 across, 64 tall), and tools/gen_oven.py draws it to the same numbers.
 */
public final class BeehiveOven {
	public static final int WIDTH = 3, HEIGHT = 4, PARTS = WIDTH * WIDTH * HEIGHT;

	/** The firebox, in the front of the footing course, where fuel goes and the fire is lit. */
	public static final int FIREBOX = part(1, 0, 0);
	/** The middle of the footing: the hearth the chamber stands on, the fire under it. */
	public static final int HEARTH = part(1, 0, 1);
	/** The arched door into the chamber, over the firebox. */
	public static final int DOOR = part(1, 1, 0);
	/** The chamber's lower block: the heart, which holds everything the oven holds and does its work. */
	public static final int CHAMBER = part(1, 1, 1);
	/** The chamber's upper block, under the cone. */
	public static final int VAULT = part(1, 2, 1);
	/** The chimney mouth in the top: whatever stands on it is heated as the chamber is. */
	public static final int CROWN = part(1, 3, 1);
	public static final int CORE = CHAMBER;

	/**
	 * What it is built from: Fire Bricks, nine for the footing, then three courses of eight round a hollow middle, the front
	 * one of the lowest left out for the door and the middle of the top left out for the chimney mouth. Thirty-two in
	 * all. Only the door's gap has a way about it, so the oven faces the way its door gap does.
	 */
	public static final Blueprint BLUEPRINT = Blueprint.builder("beehive_oven")
		.layer("BBB/BBB/BBB")
		.layer("B.B/B.B/BBB")
		.layer("BBB/B.B/BBB")
		.layer("BBB/B.B/BBB")
		.where('B', () -> ModOven.FIRE_BRICKS.get())
		.geometry(BeehiveOven::offset)
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return ModOven.OVEN.get().partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				return state.getBlock() instanceof BeehiveOvenBlock ? BeehiveOvenBlock.part(state) : -1;
			}

			@Override
			public Direction facing(BlockState state) {
				return BeehiveOvenBlock.facing(state);
			}
		})
		.heart(CORE)
		.icon(() -> ModOven.OVEN_ITEM.get())
		.build();

	// ------------------------------------------------------------------------------------------------ sizes, in pixels

	/** The footing course: how far its flats stand from the oven's axis, and its height. */
	public static final double FOOTING = 24, FOOTING_TOP = 4;
	/**
	 * The walls: how far their flats stand from the axis, and where they stop and the cone starts, part way up the third
	 * block, so the roof is two blocks high (Taran, 2026-12-10).
	 */
	public static final double WALL = 22, WALL_TOP = 36;
	/** The cone: from the walls in to how far its flats stand from the axis at its top, and how high that is. */
	public static final double CONE_TOP_R = 7, CONE_TOP = 57;
	/** The chimney collar: a square from {@link #COLLAR_IN} to {@link #COLLAR_OUT} out of the axis, up to the top. */
	public static final double COLLAR_OUT = 7, COLLAR_IN = 4, TOP = 64;
	/** The chamber, the hollow middle column of its second and third blocks. */
	public static final AABB CHAMBER_BOX = new AABB(16, 16, 16, 32, 48, 32);
	/** The door, an arch through the front wall: its sides, the height its arch springs from, and its crown. */
	public static final double DOOR_LEFT = 19, DOOR_RIGHT = 29, DOOR_SPRING = 26, DOOR_TOP = 30;
	/** The firebox's mouth in the front of the footing, and how deep it goes in. */
	public static final double FIREBOX_LEFT = 20, FIREBOX_RIGHT = 28, FIREBOX_BOTTOM = 4, FIREBOX_TOP = 10,
		FIREBOX_DEPTH = 10;

	/** Where the fire is seen and its flames lick out: the middle of the firebox's mouth. */
	public static final double[] FIREBOX_MOUTH = { 24, 6.5, 1 };
	/** The middle of the door's opening. */
	public static final double[] DOOR_MOUTH = { 24, 22, 1.5 };
	/** The middle of the chimney mouth, at its top. */
	public static final double[] CHIMNEY = { 24, 64, 24 };
	/** Where the chamber's floor is, under its middle, where its charge is drawn lying. */
	public static final double[] FLOOR = { 24, 16, 24 };

	private static final List<AABB> SOLID = new ArrayList<>();
	private static final List<AABB> HOLLOW = new ArrayList<>();

	static {
		octagon(FOOTING, 0, FOOTING_TOP);
		octagon(WALL, FOOTING_TOP, WALL_TOP);
		// the cone in steps of three pixels, each as wide as the cone is half way up it
		for (double y = WALL_TOP; y < CONE_TOP; y += 3) {
			double mid = Math.min(CONE_TOP, y + 1.5);
			octagon(coneRadius(mid), y, Math.min(CONE_TOP, y + 3));
		}
		// the collar, round its mouth
		double out0 = 24 - COLLAR_OUT, out1 = 24 + COLLAR_OUT, in0 = 24 - COLLAR_IN, in1 = 24 + COLLAR_IN;
		solid(out0, CONE_TOP, out0, out1, TOP, in0);
		solid(out0, CONE_TOP, in1, out1, TOP, out1);
		solid(out0, CONE_TOP, in0, in0, TOP, in1);
		solid(in1, CONE_TOP, in0, out1, TOP, in1);

		// the chamber, the door through to it, the firebox's mouth and the chimney up from it are hollow
		HOLLOW.add(CHAMBER_BOX);
		HOLLOW.add(new AABB(DOOR_LEFT, 16, 0, DOOR_RIGHT, DOOR_TOP, 16));
		HOLLOW.add(new AABB(FIREBOX_LEFT, FIREBOX_BOTTOM, 0, FIREBOX_RIGHT, FIREBOX_TOP, FIREBOX_DEPTH));
		HOLLOW.add(new AABB(in0, 48, in0, in1, TOP, in1));
	}

	/** How far the cone's flats stand from the axis at height {@code y}. */
	public static double coneRadius(double y) {
		double t = Math.max(0, Math.min(1, (y - WALL_TOP) / (CONE_TOP - WALL_TOP)));
		return WALL + (CONE_TOP_R - WALL) * t;
	}

	private static final VoxelShaper[] SHAPES = new VoxelShaper[PARTS];

	static {
		for (int part = 0; part < PARTS; part++)
			SHAPES[part] = VoxelShaper.forHorizontal(cellShape(part), Direction.NORTH);
	}

	private BeehiveOven() {}

	private static void solid(double x0, double y0, double z0, double x1, double y1, double z1) {
		SOLID.add(new AABB(x0, y0, z0, x1, y1, z1));
	}

	/** An eight-sided slice whose flats stand {@code r} pixels from the axis, from {@code y0} to {@code y1}. */
	private static void octagon(double r, double y0, double y1) {
		double a = 24 - r, b = 24 + r, cut = 2 * r * 0.29;
		solid(a, y0, a + cut, b, y1, b - cut);
		solid(a + cut, y0, a, b - cut, y1, b);
		solid(a + cut / 2, y0, a + cut / 2, b - cut / 2, y1, b - cut / 2);
	}

	public static int part(int x, int y, int z) {
		return x + 3 * z + 9 * y;
	}

	/** Where a part is from the oven's lowest north-west corner, as drawn facing north. */
	public static BlockPos local(int part) {
		return new BlockPos(part % 3, part / 9, part / 3 % 3);
	}

	/** The course a part is in, from 0 for the footing to 3 for the top. */
	public static int course(int part) {
		return part / 9;
	}

	/** Whether a part is one of the four the fire's glow shows at: the firebox, the door, the chamber and the mouth. */
	public static boolean glows(int part) {
		return part == FIREBOX || part == DOOR || part == CHAMBER || part == VAULT || part == CROWN;
	}

	/** Whether a part is on the outside of its course, all but its middle column. */
	public static boolean outside(int part) {
		BlockPos at = local(part);
		return at.getX() != 1 || at.getZ() != 1;
	}

	/**
	 * Where something a local offset from the lowest north-west corner (as drawn facing north) is, faced
	 * {@code facing}: the whole turns about its middle, as a block model turns about its own.
	 */
	public static BlockPos turn(BlockPos local, Direction facing) {
		int x = local.getX(), z = local.getZ();
		return switch (facing) {
			case EAST -> new BlockPos(2 - z, local.getY(), x);
			case SOUTH -> new BlockPos(2 - x, local.getY(), 2 - z);
			case WEST -> new BlockPos(z, local.getY(), 2 - x);
			default -> local;
		};
	}

	/**
	 * Where a point {@code (x, y, z)} pixels across the oven as drawn facing north is, in blocks from its lowest
	 * north-west corner, faced {@code facing}.
	 */
	public static Vec3 turn(double x, double y, double z, Direction facing) {
		double a = x / 16 - 1.5, b = z / 16 - 1.5;
		return switch (facing) {
			case EAST -> new Vec3(1.5 - b, y / 16, 1.5 + a);
			case SOUTH -> new Vec3(1.5 - a, y / 16, 1.5 - b);
			case WEST -> new Vec3(1.5 + b, y / 16, 1.5 - a);
			default -> new Vec3(1.5 + a, y / 16, 1.5 + b);
		};
	}

	/** Where a point given in pixels across the oven is in the world, for an oven at {@code origin}. */
	public static Vec3 world(BlockPos origin, Direction facing, double[] point) {
		return Vec3.atLowerCornerOf(origin).add(turn(point[0], point[1], point[2], facing));
	}

	/** The chamber's room in the world, for an oven at {@code origin}: what stands or lies in it is in the fire. */
	public static AABB chamber(BlockPos origin, Direction facing) {
		Vec3 a = world(origin, facing, new double[] { CHAMBER_BOX.minX, CHAMBER_BOX.minY, CHAMBER_BOX.minZ });
		Vec3 b = world(origin, facing, new double[] { CHAMBER_BOX.maxX, CHAMBER_BOX.maxY, CHAMBER_BOX.maxZ });
		return new AABB(a, b);
	}

	/** The firebox's hollow in the world, for an oven at {@code origin}: fuel thrown into it goes on the fire. */
	public static AABB fireboxRoom(BlockPos origin, Direction facing) {
		Vec3 a = world(origin, facing, new double[] { FIREBOX_LEFT, FIREBOX_BOTTOM, 0 });
		Vec3 b = world(origin, facing, new double[] { FIREBOX_RIGHT, FIREBOX_TOP, FIREBOX_DEPTH });
		return new AABB(a, b);
	}

	/**
	 * Where one of the sixteen places on the chamber floor is, in pixels across the oven as drawn facing north: four rows
	 * of four, the first row just inside the door.
	 */
	public static double[] slotPoint(int slot) {
		return new double[] { 18 + (slot % 4) * 4, FLOOR[1], 18 + (slot / 4) * 4 };
	}

	/** Where a part is from the oven's lowest north-west corner, faced {@code facing}. */
	public static BlockPos offset(int part, Direction facing) {
		return turn(local(part), facing);
	}

	/** The oven's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** Every part's place for an oven whose lowest north-west corner is {@code origin}, in part order. */
	public static List<BlockPos> parts(BlockPos origin, Direction facing) {
		List<BlockPos> list = new ArrayList<>(PARTS);
		for (int part = 0; part < PARTS; part++)
			list.add(origin.offset(offset(part, facing)));
		return list;
	}

	/**
	 * Which part draws the oven's smooth walls and cone for a course: the block at that course's north-west corner as
	 * it stands, whichever part that is, as the hot blast stove's body is drawn (a blockstate turns a model's faces but
	 * not the shading baked into a smooth one).
	 */
	public static int northWest(int course, Direction facing) {
		for (int x = 0; x < 3; x++)
			for (int z = 0; z < 3; z++) {
				int part = part(x, course, z);
				BlockPos at = offset(part, facing);
				if (at.getX() == 0 && at.getZ() == 0)
					return part;
			}
		return part(0, course, 0);
	}

	/** A part's shape, faced {@code facing}. */
	public static VoxelShape shape(int part, Direction facing) {
		return SHAPES[Math.max(0, Math.min(PARTS - 1, part))].get(facing);
	}

	/**
	 * A part's share of the oven's rough shape, as drawn facing north: its solid brick, with the chamber, the door, the
	 * firebox's mouth and the chimney left open. The chamber's own two blocks have none, so things go in through the
	 * door and a hand reaches in to the walls round it.
	 */
	private static VoxelShape cellShape(int part) {
		BlockPos cell = local(part);
		AABB box = new AABB(cell.getX() * 16, cell.getY() * 16, cell.getZ() * 16, cell.getX() * 16 + 16,
			cell.getY() * 16 + 16, cell.getZ() * 16 + 16);
		VoxelShape shape = Shapes.empty();
		for (AABB piece : SOLID)
			shape = Shapes.or(shape, local(piece, box));
		for (AABB piece : HOLLOW)
			shape = Shapes.join(shape, local(piece, box), BooleanOp.ONLY_FIRST);
		return shape.optimize();
	}

	/** The part of a box, in the oven's pixels, that falls in a cell, in that cell's pixels; empty if none or too thin. */
	private static VoxelShape local(AABB piece, AABB cell) {
		if (!piece.intersects(cell))
			return Shapes.empty();
		AABB in = piece.intersect(cell).move(-cell.minX, -cell.minY, -cell.minZ);
		if (in.getXsize() < 0.5 || in.getYsize() < 0.5 || in.getZsize() < 0.5)
			return Shapes.empty();
		return Block.box(in.minX, in.minY, in.minZ, in.maxX, in.maxY, in.maxZ);
	}
}
