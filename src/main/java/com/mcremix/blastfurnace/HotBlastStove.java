package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.assembly.Blueprint;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluidBlocks;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A hot blast stove's shape (0.53.0, built on Claude's pick for the card, "separate stoves burning its own top gas"):
 * two blocks across and seven tall, built block by block since 0.63.0 ({@link #BLUEPRINT}). A stone brick plinth
 * (0.78.0) with the burner at its front, and on it since 0.105.0 a steel body full of checker bricks, banded (Taran:
 * "the column and the domed stove are both cylinders in real life", "I also like how the domed stove sits on top of the
 * stone bricks"); since 0.147.0 eight-sided in riveted courses with a cone on top, in place of the round body and its
 * dome, so it fits the furnace beside it (Taran: "I just don't think it fits"), with a vent out of the cone's top.
 * <p>
 * Its blocks are its parts, numbered {@code x + 2z + 4y} from its lowest north-west corner as drawn facing north, the
 * burner to the north; faced another way the whole turns about its middle, the corner its four columns share. Its
 * plinth and burner are drawn by its north-west part as drawn facing north, turned with it, and each layer of its body by
 * the block at the layer's north-west corner as it stands, unturned (a blockstate can't turn the shading an OBJ model
 * bakes in), each model reaching over the other three blocks. Pixel sizes are across the whole
 * stove as drawn facing north, and tools/gen_blast_furnace.py draws it to the same numbers.
 */
public final class HotBlastStove {
	public static final int WIDTH = 2, HEIGHT = 7, PARTS = WIDTH * WIDTH * HEIGHT;
	/** The part that keeps everything the stove holds and does its work: the north-west block of its plinth. */
	public static final int CORE = 0;

	/** The burner's peephole on the plinth's front, and the vent's mouth atop the cone, in pixels. */
	public static final double[] BURNER = { 16, 6, -3.2 };
	public static final double[] FLUE = { 16, 114.5, 16 };

	/**
	 * What it is built from (0.63.0; since 0.70.0 of ordinary blocks only, Taran: "make them form when you place the
	 * right blocks down"; stone bricks since 0.78.0): a stone brick plinth with a steel pipe at one corner, for its
	 * burner's gas, a column of steel casing five tall on it, and the space over that left clear for its cone. Its
	 * burner goes on a side the pipe is at, the pipe on its right as you face it, so whichever corner the pipe is at,
	 * the stove faces that way.
	 */
	public static final Blueprint BLUEPRINT = Blueprint.builder("hot_blast_stove")
		.layer("PB/BB")
		.layer("SS/SS")
		.layer("SS/SS")
		.layer("SS/SS")
		.layer("SS/SS")
		.layer("SS/SS")
		.layer("../..")
		.where('P', () -> ModFluidBlocks.pipe(FluidPartMaterial.STEEL).get())
		.where('B', () -> Blocks.STONE_BRICKS)
		.where('S', () -> ModBlocks.STEEL_CASING.get())
		.geometry(HotBlastStove::offset)
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return ModBlastFurnace.STOVE.get().partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				return state.getBlock() instanceof HotBlastStoveBlock ? HotBlastStoveBlock.part(state) : -1;
			}

			@Override
			public Direction facing(BlockState state) {
				return HotBlastStoveBlock.facing(state);
			}
		})
		.heart(CORE)
		.icon(() -> ModBlastFurnace.STOVE_ITEM.get())
		.build();

	private static final List<AABB> SOLID = new ArrayList<>();

	/**
	 * The plinth's height; how far the stove's eight-sided body stands from its axis to its flats; the top of the band
	 * round its top; the height of the cone on that (0.147.0, in place of 0.105.0's dome, so it fits the furnace); and
	 * how far the flat ring at the cone's top reaches from its axis, in pixels.
	 */
	public static final double PLINTH = 8, BODY = 14, BAND_TOP = 101, CONE = 10.5, CONE_TOP = 4;

	static {
		// the plinth and the burner on its front
		solid(0, 0, 0, 32, PLINTH, 32);
		solid(11, 2, -3, 21, 10, 0);
		// the body, roughly eight-sided, its bands and the cone on it, in steps of two pixels, each as wide as the cone
		// at its foot
		octagon(16 - BODY, PLINTH, 99);
		octagon(16 - BODY - 0.75, 99, BAND_TOP);
		octagon(16 - BODY - 0.75, 52, 54);
		for (double y = BAND_TOP; y < BAND_TOP + CONE; y += 2) {
			double up = (y - BAND_TOP) / CONE;
			octagon(16 - (BODY - (BODY - CONE_TOP) * up), y, Math.min(y + 2, BAND_TOP + CONE));
		}
		// the vent out of the cone's top, which stands two and a half pixels over the top block
		solid(13.5, BAND_TOP + CONE, 13.5, 18.5, FLUE[1], 18.5);
	}

	private static final VoxelShaper[] SHAPES = new VoxelShaper[PARTS];

	static {
		for (int part = 0; part < PARTS; part++)
			SHAPES[part] = VoxelShaper.forHorizontal(cellShape(part), Direction.NORTH);
	}

	private HotBlastStove() {}

	private static void solid(double x0, double y0, double z0, double x1, double y1, double z1) {
		SOLID.add(new AABB(x0, y0, z0, x1, y1, z1));
	}

	/** An eight-sided shell {@code inset} pixels in from the stove's sides, from {@code y0} to {@code y1}. */
	private static void octagon(double inset, double y0, double y1) {
		double a = inset, b = 32 - inset, cut = (b - a) * 0.2;
		solid(a, y0, a + cut, b, y1, b - cut);
		solid(a + cut, y0, a, b - cut, y1, b);
		solid(a + cut / 2, y0, a + cut / 2, b - cut / 2, y1, b - cut / 2);
	}

	public static int part(int x, int y, int z) {
		return x + 2 * z + 4 * y;
	}

	/** Where a part is from the stove's lowest north-west corner, as drawn facing north. */
	public static BlockPos local(int part) {
		return new BlockPos(part % 2, part / 4, part / 2 % 2);
	}

	/** Whether a part is in the plinth, where pipes and fans meet it. */
	public static boolean base(int part) {
		return part < 4;
	}

	/**
	 * Where something a local offset from the lowest north-west corner (as drawn facing north) is, faced
	 * {@code facing}: the whole turns about its middle, as a block model turns about its own.
	 */
	public static BlockPos turn(BlockPos local, Direction facing) {
		int x = local.getX(), z = local.getZ();
		return switch (facing) {
			case EAST -> new BlockPos(1 - z, local.getY(), x);
			case SOUTH -> new BlockPos(1 - x, local.getY(), 1 - z);
			case WEST -> new BlockPos(z, local.getY(), 1 - x);
			default -> local;
		};
	}

	/**
	 * Where a point {@code (x, y, z)} pixels across the stove as drawn facing north is, in blocks from its lowest
	 * north-west corner, faced {@code facing}.
	 */
	public static Vec3 turn(double x, double y, double z, Direction facing) {
		double a = x / 16 - 1, b = z / 16 - 1;
		return switch (facing) {
			case EAST -> new Vec3(1 - b, y / 16, 1 + a);
			case SOUTH -> new Vec3(1 - a, y / 16, 1 - b);
			case WEST -> new Vec3(1 + b, y / 16, 1 - a);
			default -> new Vec3(1 + a, y / 16, 1 + b);
		};
	}

	/** Where a point given in pixels across the stove is in the world, for a stove at {@code origin}. */
	public static Vec3 world(BlockPos origin, Direction facing, double[] point) {
		return Vec3.atLowerCornerOf(origin).add(turn(point[0], point[1], point[2], facing));
	}

	/** Where a part is from the stove's lowest north-west corner, faced {@code facing}. */
	public static BlockPos offset(int part, Direction facing) {
		return turn(local(part), facing);
	}

	/** The stove's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** Every part's place for a stove whose lowest north-west corner is {@code origin}, in part order. */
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

	/** A part's share of the stove's rough shape, as drawn facing north; never quite empty, so it can be hit. */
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
		return shape.isEmpty() ? Block.box(4, 0, 4, 12, 2, 12) : shape.optimize();
	}
}
