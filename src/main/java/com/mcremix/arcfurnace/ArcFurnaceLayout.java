package com.mcremix.arcfurnace;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModBlocks;
import com.simibubi.create.AllBlocks;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Where the Arc Furnace's blocks are and what fills them (0.49.0, Taran's ask: "Can you make the arc furnace a cool,
 * industrial-looking multiblock?"). It is three blocks wide, three deep and four tall, drawn facing north, its spout to
 * the north: a steel deck with two rails, the vessel in a cradle on rockers on the rails, a gantry of Create's girders on
 * four corner posts with a crossbeam behind the vessel, three copper arms reaching forward from it to the clamps the
 * electrodes hang in, and the transformer, with the furnace's two terminals, where the crossbeam meets the east beam.
 * <p>
 * Its blocks are its parts, numbered {@code x + 3z + 9y} from its lowest north-west corner as drawn facing north; faced
 * another way the whole turns about its middle column, as a block model turns with its facing. The core, the block the
 * transformer is in, is the furnace's Power Grid device and holds everything the furnace holds; the other parts pass on
 * what is asked of them. Pixel sizes here are across the whole furnace, as drawn facing north, and
 * tools/gen_arc_furnace.py draws it to the same numbers.
 */
public final class ArcFurnaceLayout {
	public static final int WIDTH = 3, DEPTH = 3, HEIGHT = 4, PARTS = WIDTH * DEPTH * HEIGHT;
	/** The transformer's block: the top of the furnace's back east corner. */
	public static final int CORE = part(2, 3, 2);
	/** Where the spout pours, from the lowest north-west corner: the block in front of the middle, on the ground. */
	public static final BlockPos POUR_TARGET = new BlockPos(1, 0, -1);

	/** The three electrodes' middles across the furnace, west to east, and their middle front to back, in pixels. */
	public static final int[] ELECTRODE_X = { 14, 24, 34 };
	public static final int ELECTRODE_Z = 24;
	/** An electrode's width, its tip's height at rest and its top's when new and when burnt down to its clamp. */
	public static final float ELECTRODE_SIZE = 6, ELECTRODE_TIP = 18, ELECTRODE_TOP_NEW = 72, ELECTRODE_TOP_SPENT = 58;
	/** How far the electrodes rise out of the vessel before it tips. */
	public static final float ELECTRODE_LIFT = 30;
	/** The line the vessel tips about, where its rockers sit on the rails: its height and how far back it is. */
	public static final float PIVOT_Y = 6, PIVOT_Z = 24;
	/** How far the vessel tips forward to pour, in degrees. */
	public static final float TILT = 12;
	/** The spout's lip, the middle of its floor's front edge, as drawn at rest: across, up and forward of the front. */
	public static final float LIP_X = 24, LIP_Y = 28, LIP_Z = -6;
	/** The slag door's opening on the vessel's front, where the arc shows while it burns: x, y from and to. */
	public static final float DOOR_X0 = 21, DOOR_X1 = 27, DOOR_Y0 = 16, DOOR_Y1 = 21, DOOR_Z = 5;

	/**
	 * What it is built from (0.63.0; since 0.70.0 of ordinary blocks only, Taran: "make them form when you place the
	 * right blocks down"): an industrial iron deck, girder posts and gantry, copper casing round the vessel (its middle
	 * left open), and Power Grid's Transformer Core on the gantry's back east corner, where its transformer stands. The
	 * gantry and the transformer fit only one way round, so whichever way they were built, the furnace faces that way.
	 */
	public static final Blueprint BLUEPRINT = Blueprint.builder("arc_furnace")
		.layer("III/III/III")
		.layer("GCG/C.C/GCG")
		.layer("GCG/C.C/GCG")
		.layer("G.G/G.G/GGT")
		.where('I', () -> AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
		.where('G', () -> AllBlocks.METAL_GIRDER.get())
		.where('C', () -> AllBlocks.COPPER_CASING.get())
		.where('T', ArcFurnaceLayout::transformerCore)
		.geometry(ArcFurnaceLayout::offset)
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return ArcFurnaceParts.partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				return ArcFurnaceParts.part(state);
			}

			@Override
			public Direction facing(BlockState state) {
				return ArcFurnaceParts.facing(state);
			}
		})
		.heart(CORE)
		.icon(() -> ModBlocks.ARC_FURNACE_ITEM.get())
		.build();

	/** Power Grid's Transformer Core, which the furnace's transformer is built from. */
	public static Block transformerCore() {
		return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("powergrid", "transformer_core"));
	}

	/** What fills the furnace, roughly, for its blocks' shapes. */
	private static final List<AABB> SOLID = new ArrayList<>();

	static {
		// the deck, its rails, the rockers on them and the cradle
		solid(0, 0, 0, 48, 3, 48);
		solid(10, 3, 4, 16, 10, 44);
		solid(32, 3, 4, 38, 10, 44);
		solid(6, 10, 6, 42, 12, 42);
		// the vessel: an eight-sided shell 38 across between bands 40 across, its roof and the refractory on top
		solid(4, 12, 12, 44, 38, 36);
		solid(12, 12, 4, 36, 38, 44);
		solid(8, 12, 8, 40, 38, 40);
		solid(7, 38, 11, 41, 40, 37);
		solid(11, 38, 7, 37, 40, 41);
		solid(9, 40, 19, 39, 43, 29);
		// the gantry: four corner posts, a beam along each side and the crossbeam behind the vessel
		for (int x : new int[] { 0, 40 })
			for (int z : new int[] { 0, 40 })
				solid(x, 3, z, x + 8, 44, z + 8);
		solid(0, 44, 0, 8, 56, 48);
		solid(40, 44, 0, 48, 56, 48);
		solid(8, 44, 32, 40, 56, 40);
		// the clamps the electrodes hang in, the copper arms holding them out from the crossbeam (its bus bars lie in
		// it) and the transformer on its east end
		for (int x : ELECTRODE_X) {
			solid(x - 4, 46, 20, x + 4, 54, 28);
			solid(x - 2, 49, 28, x + 2, 53, 32);
		}
		solid(34, 56, 33, 47, 62, 46);
	}

	private static final VoxelShaper[] SHAPES = new VoxelShaper[PARTS];

	static {
		for (int part = 0; part < PARTS; part++)
			SHAPES[part] = VoxelShaper.forHorizontal(cellShape(part), Direction.NORTH);
	}

	private ArcFurnaceLayout() {}

	private static void solid(double x0, double y0, double z0, double x1, double y1, double z1) {
		SOLID.add(new AABB(x0, y0, z0, x1, y1, z1));
	}

	public static int part(int x, int y, int z) {
		return x + 3 * z + 9 * y;
	}

	/** Where a part is from the furnace's lowest north-west corner, as drawn facing north. */
	public static BlockPos local(int part) {
		return new BlockPos(part % 3, part / 9, part / 3 % 3);
	}

	/**
	 * Where something a local offset from the lowest north-west corner (as drawn facing north) is, faced
	 * {@code facing}: the whole turns about its middle column, as a block model turns about its middle.
	 */
	public static BlockPos turn(BlockPos local, Direction facing) {
		int a = local.getX() - 1, b = local.getZ() - 1;
		return switch (facing) {
			case EAST -> new BlockPos(1 - b, local.getY(), 1 + a);
			case SOUTH -> new BlockPos(1 - a, local.getY(), 1 - b);
			case WEST -> new BlockPos(1 + b, local.getY(), 1 - a);
			default -> local;
		};
	}

	/**
	 * Where a point {@code (x, y, z)} pixels across the furnace as drawn facing north is, in blocks from its lowest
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

	/** Where a point on the vessel, in pixels as drawn facing north, is with it tipped forward on its rockers. */
	public static Vec3 tipped(double x, double y, double z, float degrees) {
		double r = Math.toRadians(degrees), dy = y - PIVOT_Y, dz = z - PIVOT_Z;
		return new Vec3(x, PIVOT_Y + dy * Math.cos(r) + dz * Math.sin(r), PIVOT_Z - dy * Math.sin(r) + dz * Math.cos(r));
	}

	/** Where a part is from the lowest north-west corner of the furnace's square, faced {@code facing}. */
	public static BlockPos offset(int part, Direction facing) {
		return turn(local(part), facing);
	}

	/** The furnace's square's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** Every part's place for a furnace whose square's lowest north-west corner is {@code origin}, in part order. */
	public static List<BlockPos> parts(BlockPos origin, Direction facing) {
		List<BlockPos> list = new ArrayList<>(PARTS);
		for (int part = 0; part < PARTS; part++)
			list.add(origin.offset(offset(part, facing)));
		return list;
	}

	/** Which part is at {@code pos} of a furnace at {@code origin}, or -1 if it is outside it. */
	public static int partAt(BlockPos origin, BlockPos pos, Direction facing) {
		for (int part = 0; part < PARTS; part++)
			if (origin.offset(offset(part, facing)).equals(pos))
				return part;
		return -1;
	}

	/** A part's shape, faced {@code facing}. */
	public static VoxelShape shape(int part, Direction facing) {
		return SHAPES[Math.max(0, Math.min(PARTS - 1, part))].get(facing);
	}

	/** A part's share of the furnace's rough shape, as drawn facing north. */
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
