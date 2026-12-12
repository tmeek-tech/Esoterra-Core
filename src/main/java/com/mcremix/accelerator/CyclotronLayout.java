package com.mcremix.accelerator;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.AllBlocks;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a cyclotron's blocks are and what fills them (0.134.0, card 129's pick: one 5x5x3 magnet with its ion source,
 * target chamber and trap port in its sides). It is five blocks square and three tall, drawn facing north, its target
 * chamber to the north: an iron yoke, a plate below and a plate above held apart by four corner pillars, round two
 * poles; a ring of eight coils on each plate round its pole; between the poles the flat vacuum chamber with the dees in
 * it; and in the middle layer's sides, the target chamber in front, the ion source behind, the RF resonator to the
 * west with the machine's two terminals, and a viewport to the east.
 * <p>
 * Its blocks are its parts, numbered {@code x + 5z + 25y} from its lowest north-west corner as drawn facing north;
 * faced another way the whole turns about its middle column, as a block model turns with its facing. The core, the RF
 * resonator, is the cyclotron's Power Grid device and holds everything the cyclotron holds; the other parts pass on
 * what is asked of them. Pixel sizes here are across the whole cyclotron, as drawn facing north, and
 * tools/gen_accelerator.py draws it to the same numbers.
 */
public final class CyclotronLayout {
	public static final int WIDTH = 5, DEPTH = 5, HEIGHT = 3, PARTS = WIDTH * DEPTH * HEIGHT;
	/** The RF resonator, the core: the middle of the west side. */
	public static final int CORE = part(0, 1, 2);
	/** The target chamber, front middle, with the trap port in its face. */
	public static final int TARGET = part(2, 1, 0);
	/** The dee chamber, in the middle of everything. */
	public static final int DEE = part(2, 1, 2);
	/** The ion source, back middle. */
	public static final int SOURCE = part(2, 1, 4);
	/** The viewport, the middle of the east side. */
	public static final int VIEWPORT = part(4, 1, 2);
	/** Where filled traps go out, from the lowest north-west corner: the block in front of the target chamber. */
	public static final BlockPos PORT = new BlockPos(2, 1, -1);

	/**
	 * The target wheel's middle, inside the target chamber, halfway back from its open window (whose front is at z 1 and
	 * whose inside ends at z 6), and its radius, in pixels.
	 */
	public static final float WHEEL_X = 40, WHEEL_Y = 24, WHEEL_Z = 3.5f, WHEEL_RADIUS = 4.5f;
	/** The ion source's window, on its back face: its middle, and its half width and height. */
	public static final float SOURCE_X = 40, SOURCE_Y = 24, SOURCE_Z = 79, SOURCE_HALF = 3;
	/** The viewport's glass, on its flange's east face: its middle, and how far its glow reaches from it. */
	public static final float VIEW_X = 74, VIEW_Y = 24, VIEW_Z = 40, VIEW_RADIUS = 2;
	/**
	 * The coils' rings, eight-sided, seen from above: their straight sides, x 8 and 72 for z 22 to 58, z 8 and 72 for x
	 * 22 to 58; the lower ring from y 10 to 20, the upper from 28 to 38.
	 */
	public static final float RING_NEAR = 8, RING_FAR = 72, RING_SIDE_FROM = 22, RING_SIDE_TO = 58;
	public static final float LOW_RING_FROM = 10, LOW_RING_TO = 20, HIGH_RING_FROM = 28, HIGH_RING_TO = 38;

	/**
	 * What it is built from: Create's industrial iron for the yoke, poles and pillars (39 blocks), sixteen magnet coils,
	 * and the four machines of its middle layer. Copper coils make a cyclotron for the light beams; superconducting coils
	 * one that bends any beam, kept cold by liquid helium (card 130's pick). The target chamber, ion source and resonator
	 * fit only one way round, so whichever way it was built, it faces that way.
	 */
	public static final Blueprint COPPER = blueprint("cyclotron", false);
	public static final Blueprint SUPERCONDUCTING = blueprint("superconducting_cyclotron", true);

	private static Blueprint blueprint(String name, boolean superconducting) {
		Supplier<Block> coil = superconducting ? () -> ModAccelerator.SUPERCONDUCTING_MAGNET_COIL.get()
			: () -> ModAccelerator.COPPER_MAGNET_COIL.get();
		return Blueprint.builder(name)
			.layer("IIIII/ICCCI/ICICI/ICCCI/IIIII")
			.layer("I.T.I/...../R.D.V/...../I.S.I")
			.layer("IIIII/ICCCI/ICICI/ICCCI/IIIII")
			.where('I', () -> AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
			.where('C', coil)
			.where('T', () -> ModAccelerator.TARGET_CHAMBER.get())
			.where('D', () -> ModAccelerator.DEE_CHAMBER.get())
			.where('R', () -> ModAccelerator.RF_RESONATOR.get())
			.where('S', () -> ModAccelerator.ION_SOURCE.get())
			.where('V', () -> AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
			.geometry(CyclotronLayout::offset)
			.formed(new Blueprint.Formed() {
				@Override
				public BlockState state(int part, Direction facing) {
					return CyclotronParts.partState(part, facing, superconducting);
				}

				@Override
				public int part(BlockState state) {
					return CyclotronParts.superconducting(state) == superconducting ? CyclotronParts.part(state) : -1;
				}

				@Override
				public Direction facing(BlockState state) {
					return CyclotronParts.facing(state);
				}
			})
			.heart(CORE)
			.icon(superconducting ? () -> ModAccelerator.SUPERCONDUCTING_CYCLOTRON_ITEM.get()
				: () -> ModAccelerator.CYCLOTRON_ITEM.get())
			.build();
	}

	/** The blueprint a formed block of either kind belongs to. */
	public static Blueprint blueprint(BlockState state) {
		return CyclotronParts.superconducting(state) ? SUPERCONDUCTING : COPPER;
	}

	/** What fills the cyclotron, roughly, for its blocks' shapes. */
	private static final List<AABB> SOLID = new ArrayList<>();

	static {
		// the yoke's plates and its corner pillars (tools/gen_accelerator.py draws the same boxes)
		solid(0, 0, 0, 80, 10, 80);
		solid(0, 38, 0, 80, 48, 80);
		for (int x : new int[] { 0, 68 })
			for (int z : new int[] { 0, 68 })
				solid(x, 10, z, x + 12, 38, z + 12);
		// the coils and the chamber between them, an eight-sided ring taken as three boxes
		solid(8, 10, 22, 72, 38, 58);
		solid(22, 10, 8, 58, 38, 72);
		solid(15, 10, 15, 65, 38, 65);
		// the target chamber in front, on its beam pipe, the ion source behind, the resonator west on its stem, its
		// terminals, and the viewport east
		solid(33, 17, 1, 47, 31, 8);
		solid(37, 21, 8, 43, 27, 14);
		solid(34, 18, 72, 46, 30, 79);
		solid(37, 21, 66, 43, 27, 72);
		solid(2, 16, 32, 8, 32, 48);
		solid(8, 21, 37, 14, 27, 43);
		solid(0, 23, 35, 2, 27, 39);
		solid(0, 23, 41, 2, 27, 45);
		solid(66, 20, 36, 74, 28, 44);
	}

	private static final VoxelShaper[] SHAPES = new VoxelShaper[PARTS];

	static {
		for (int part = 0; part < PARTS; part++)
			SHAPES[part] = VoxelShaper.forHorizontal(cellShape(part), Direction.NORTH);
	}

	private CyclotronLayout() {}

	private static void solid(double x0, double y0, double z0, double x1, double y1, double z1) {
		SOLID.add(new AABB(x0, y0, z0, x1, y1, z1));
	}

	public static int part(int x, int y, int z) {
		return x + WIDTH * z + WIDTH * DEPTH * y;
	}

	/** Where a part is from the cyclotron's lowest north-west corner, as drawn facing north. */
	public static BlockPos local(int part) {
		return new BlockPos(part % WIDTH, part / (WIDTH * DEPTH), part / WIDTH % DEPTH);
	}

	/**
	 * Where something a local offset from the lowest north-west corner (as drawn facing north) is, faced
	 * {@code facing}: the whole turns about its middle column, as a block model turns about its middle.
	 */
	public static BlockPos turn(BlockPos local, Direction facing) {
		int a = local.getX() - 2, b = local.getZ() - 2;
		return switch (facing) {
			case EAST -> new BlockPos(2 - b, local.getY(), 2 + a);
			case SOUTH -> new BlockPos(2 - a, local.getY(), 2 - b);
			case WEST -> new BlockPos(2 + b, local.getY(), 2 - a);
			default -> local;
		};
	}

	/**
	 * Where a point {@code (x, y, z)} pixels across the cyclotron as drawn facing north is, in blocks from its lowest
	 * north-west corner, faced {@code facing}.
	 */
	public static Vec3 turn(double x, double y, double z, Direction facing) {
		double a = x / 16 - 2.5, b = z / 16 - 2.5;
		return switch (facing) {
			case EAST -> new Vec3(2.5 - b, y / 16, 2.5 + a);
			case SOUTH -> new Vec3(2.5 - a, y / 16, 2.5 - b);
			case WEST -> new Vec3(2.5 + b, y / 16, 2.5 - a);
			default -> new Vec3(2.5 + a, y / 16, 2.5 + b);
		};
	}

	/** Where a part is from the lowest north-west corner of the cyclotron's square, faced {@code facing}. */
	public static BlockPos offset(int part, Direction facing) {
		return turn(local(part), facing);
	}

	/** The cyclotron's square's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** Every part's place for a cyclotron whose square's lowest north-west corner is {@code origin}, in part order. */
	public static List<BlockPos> parts(BlockPos origin, Direction facing) {
		List<BlockPos> list = new ArrayList<>(PARTS);
		for (int part = 0; part < PARTS; part++)
			list.add(origin.offset(offset(part, facing)));
		return list;
	}

	/** A part's shape, faced {@code facing}. */
	public static VoxelShape shape(int part, Direction facing) {
		return SHAPES[Math.max(0, Math.min(PARTS - 1, part))].get(facing);
	}

	/** A part's share of the cyclotron's rough shape, as drawn facing north. */
	private static VoxelShape cellShape(int part) {
		BlockPos cell = local(part);
		AABB box = new AABB(cell.getX() * 16, cell.getY() * 16, cell.getZ() * 16, cell.getX() * 16 + 16,
			cell.getY() * 16 + 16, cell.getZ() * 16 + 16);
		VoxelShape shape = Shapes.empty();
		for (AABB piece : SOLID) {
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
