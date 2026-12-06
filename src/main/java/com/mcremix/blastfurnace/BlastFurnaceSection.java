package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.fluids.FluidPartMaterial;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The sections a blast furnace is stacked from (0.53.0, Taran's yes of 2026-11-30 to a blast furnace; built on Claude's
 * pick for the card, "stacked from sections"): each three blocks across and set down whole. From the bottom up: the
 * hearth, two tall, a stone brick plinth under the steel-jacketed hearth with the taphole and its runner at the front
 * and the slag notch on the left; the bosh, with the bustle pipe round it and the tuyeres blowing into it; one to four
 * stack rings of stone brick bound in steel; and the top, a steel cone up to the charging hopper, with a duct out of
 * the middle of each side a pipe joins, for its top gas (0.78.0, Taran: "Make it with stone bricks instead of normal
 * bricks and have fewer round shapes on the top", for four round gas uptakes and four round ducts).
 * <p>
 * A section's blocks are its parts, numbered {@code x + 3z + 9y} from its lowest north-west corner as drawn facing
 * north, the taphole to the north; faced another way the whole turns about its middle column, as a block model turns
 * with its facing. Pixel sizes are across the whole section as drawn facing north, and tools/gen_blast_furnace.py
 * draws it to the same numbers.
 */
public final class BlastFurnaceSection {
	public enum Kind {
		HEARTH(2), BOSH(1), STACK(1), TOP(1);

		/** Blocks tall. */
		public final int height;

		Kind(int height) {
			this.height = height;
		}

		public int parts() {
			return 9 * height;
		}

		/** Its block's and item's name. */
		public String id() {
			return "blast_furnace_" + name().toLowerCase(Locale.ROOT);
		}
	}

	public static final int WIDTH = 3;
	/** The most stack rings a furnace takes. */
	public static final int MAX_RINGS = 4;
	/** The hearth's core, the middle of its upper layer, which holds everything the furnace holds. */
	public static final int CORE = part(1, 1, 1);
	/** The part of each layer that draws it: its middle (a model reaches a block either side of its own). */
	public static final int DRAWN = part(1, 0, 1);

	/**
	 * The column the taphole's stream falls down, from the hearth's lowest north-west corner: in front of its middle,
	 * under the end of the runner, from the hearth's upper layer down.
	 */
	public static final BlockPos POUR_COLUMN = new BlockPos(1, 1, -1);
	/** The end of the runner, where the stream leaves it, in pixels across the hearth as drawn facing north. */
	public static final double LIP_X = 24, LIP_Y = 19, LIP_Z = -7;
	/** The block beside the hearth's left side, on the ground, that slag runs out onto from the notch's trough. */
	public static final BlockPos SLAG_TARGET = new BlockPos(-1, 0, 1);
	/** The end of the slag notch's trough, in pixels across the hearth as drawn facing north. */
	public static final double NOTCH_X = -6, NOTCH_Y = 20, NOTCH_Z = 24;
	/**
	 * The hopper's mouth on top of the cone, where top gas nothing draws off burns (0.78.0; at four bleeders before), in
	 * pixels across the top section: its middle, how far it reaches either side of it, and its rim's height.
	 */
	public static final double MOUTH_MIDDLE = 24, MOUTH_REACH = 7, MOUTH_Y = 16;
	/**
	 * The top's parts a duct stands out of where a pipe joins them, the middles of its sides, each by the way out of it
	 * as drawn facing north ({@link BlastFurnaceSectionBlock#DUCT}).
	 */
	private static final Map<Integer, Direction> DUCT_SIDES = Map.of(part(1, 0, 0), Direction.NORTH, part(2, 0, 1),
		Direction.EAST, part(1, 0, 2), Direction.SOUTH, part(0, 0, 1), Direction.WEST);
	/**
	 * Just out from the tuyeres' peepholes round the bosh, in pixels across it: where the fire shows through. Each is low
	 * on a stock down from the bustle pipe's middle on a flat of the bosh, 22 pixels from its axis: four face the sides
	 * and four, turned, the corners.
	 */
	public static final double[][] TUYERES = { { 24, 1.5, 2 }, { 46, 1.5, 24 }, { 24, 1.5, 46 }, { 2, 1.5, 24 },
		{ 8.4, 1.5, 8.4 }, { 39.6, 1.5, 8.4 }, { 8.4, 1.5, 39.6 }, { 39.6, 1.5, 39.6 } };

	/**
	 * What each section is built from (0.63.0; since 0.70.0 of ordinary blocks only, Taran: "make them form when you
	 * place the right blocks down"; stone bricks for bricks since 0.78.0): the hearth a stone brick floor under a ring
	 * of steel casing round a crucible, for the iron it holds; the bosh its bustle pipe, a ring of steel pipes; a stack
	 * ring stone bricks bound at the corners in steel casing; the top steel casing round a hopper, its charging hopper.
	 * The bosh's and a ring's middles are left open. Each is the same all round, so it faces its builder; but each
	 * above the hearth forms only square on the section it goes on, and faces as that one does.
	 */
	private static final Map<Kind, Blueprint> BLUEPRINTS = new EnumMap<>(Kind.class);

	static {
		blueprint(Kind.HEARTH, "BBB/BBB/BBB", "SSS/SCS/SSS");
		blueprint(Kind.BOSH, "PPP/P.P/PPP");
		blueprint(Kind.STACK, "SBS/B.B/SBS");
		blueprint(Kind.TOP, "SSS/SHS/SSS");
	}

	private static void blueprint(Kind kind, String... layers) {
		Blueprint.Builder builder = Blueprint.builder(kind.id());
		for (String layer : layers)
			builder.layer(layer);
		builder.where('B', () -> Blocks.STONE_BRICKS)
			.where('S', () -> ModBlocks.STEEL_CASING.get())
			.where('P', () -> ModFluidBlocks.pipe(FluidPartMaterial.STEEL).get())
			.where('C', () -> ModBlocks.CRUCIBLE.get())
			.where('H', () -> Blocks.HOPPER)
			.geometry(BlastFurnaceSection::offset)
			.formed(new Blueprint.Formed() {
				@Override
				public BlockState state(int part, Direction facing) {
					return BlastFurnaceSectionBlock.of(kind).partState(part, facing);
				}

				@Override
				public int part(BlockState state) {
					return state.getBlock() instanceof BlastFurnaceSectionBlock block && block.kind == kind
						? block.part(state) : -1;
				}

				@Override
				public Direction facing(BlockState state) {
					return state.getValue(BlastFurnaceSectionBlock.FACING);
				}
			})
			.heart(kind == Kind.HEARTH ? CORE : part(1, 0, 1))
			.prefers((level, origin) -> onIt(kind, level, origin))
			.icon(() -> ModBlastFurnace.icon(kind).get());
		if (kind != Kind.HEARTH)
			builder.footing((level, origin) -> under(kind, level, origin));
		BLUEPRINTS.put(kind, builder.build());
	}

	public static Blueprint blueprint(Kind kind) {
		return BLUEPRINTS.get(kind);
	}

	/** Whether a section of kind {@code kind} goes on one of kind {@code below}: the bosh on the hearth, and so on. */
	public static boolean goesOn(Kind kind, Kind below) {
		return switch (kind) {
			case HEARTH -> false;
			case BOSH -> below == Kind.HEARTH;
			case STACK -> below == Kind.BOSH || below == Kind.STACK;
			case TOP -> below == Kind.STACK;
		};
	}

	/**
	 * The way the section a section of kind {@code kind} at {@code origin} goes on faces, if it is there, square under
	 * it; else null, and it won't form.
	 */
	@Nullable
	private static Direction under(Kind kind, BlockGetter level, BlockPos origin) {
		BlockPos below = origin.offset(1, -1, 1);
		BlockState under = level.getBlockState(below);
		BlastFurnaceSectionBlock section = BlastFurnaceSectionBlock.of(under);
		if (section == null || !goesOn(kind, section.kind))
			return null;
		BlockPos its = section.origin(below, under);
		return its.equals(origin.below(section.kind.height)) ? section.facing(under) : null;
	}

	/**
	 * The way a section already standing on one of kind {@code kind} at {@code origin} faces, so a hearth rebuilt under
	 * its bosh (or a ring under the rest) faces as the furnace over it does; null if none stands on it.
	 */
	@Nullable
	private static Direction onIt(Kind kind, BlockGetter level, BlockPos origin) {
		BlockPos above = origin.offset(1, kind.height, 1);
		BlockState over = level.getBlockState(above);
		BlastFurnaceSectionBlock section = BlastFurnaceSectionBlock.of(over);
		if (section == null || !goesOn(section.kind, kind))
			return null;
		return section.origin(above, over).equals(origin.above(kind.height)) ? section.facing(over) : null;
	}

	/**
	 * The furnace's shape (0.105.0, Taran's pick of Claude's "A1", a real furnace's shape in its blocks): widths across
	 * the flats of its eight-sided body, in pixels. The hearth's jacket is straight; the bosh swells from its foot up to
	 * the belly, its widest; and the stack narrows from the belly up, each ring {@link #STEP} narrower at its top than at
	 * its foot, so the top's cone starts from the last ring's width. tools/gen_blast_furnace.py draws it to the same
	 * numbers.
	 */
	public static final double JACKET = 40, BOSH_FOOT = 36, BELLY = 44, STEP = 3;
	/**
	 * The bustle pipe round the bosh, from and to in pixels up it: a ring of steel pipe round its middle, out to the
	 * section's edge.
	 */
	public static final double BUSTLE_Y0 = 4, BUSTLE_Y1 = 12;
	/** The top's cone rises to a flat top this far from its axis, this high, where the hopper's bowl sits. */
	public static final double CONE_TOP_R = 9, CONE_TOP_Y = 10;

	/** How wide across its flats a stack ring of course {@code course} is at its foot (at its top, the next course's). */
	public static double ringWidth(int course) {
		return BELLY - STEP * course;
	}

	/** Each kind's rough shape, as boxes in pixels across the section as drawn facing north, for each course. */
	private static final Map<Kind, List<List<AABB>>> SOLID = new EnumMap<>(Kind.class);

	static {
		// the hearth: a plinth, the jacket (eight-sided, as the rest), the taphole's stone arch and the slag notch
		solid(Kind.HEARTH, 0, 0, 0, 0, 48, 8, 48);
		octagon(Kind.HEARTH, 0, 24 - JACKET / 2, 8, 32);
		solid(Kind.HEARTH, 0, 17, 8, 1, 31, 28, 4);
		solid(Kind.HEARTH, 0, 20, 16, 0, 28, 19, 4);
		solid(Kind.HEARTH, 0, 1, 8, 17, 4, 26, 31);
		// the bosh, swelling from its foot to the belly, and the bustle pipe round it
		for (int y = 0; y < 16; y += 4)
			octagon(Kind.BOSH, 0, 24 - (BOSH_FOOT + (BELLY - BOSH_FOOT) * (y + 2) / 16) / 2, y, y + 4);
		octagon(Kind.BOSH, 0, 0, BUSTLE_Y0, BUSTLE_Y1);
		for (int course = 0; course < MAX_RINGS; course++) {
			// a stack ring, narrowing up it
			for (int y = 0; y < 16; y += 4)
				octagon(Kind.STACK, course, 24 - (ringWidth(course) - STEP * (y + 2) / 16) / 2, y, y + 4);
			// the top: its cone, up from the last ring's edge to its flat top in steps of two pixels, and the
			// hopper's bowl on it, open at its middle as a Hopper's is (its ducts are DUCT's, only where a pipe joins)
			double foot = ringWidth(course + 1) / 2;
			for (int y = 0; y < CONE_TOP_Y; y += 2)
				octagon(Kind.TOP, course, 24 - (foot - (foot - CONE_TOP_R) * (y + 1) / CONE_TOP_Y), y, y + 2);
			solid(Kind.TOP, course, 16, 10, 16, 32, 11, 32);
			solid(Kind.TOP, course, 16, 11, 16, 18, 16, 32);
			solid(Kind.TOP, course, 30, 11, 16, 32, 16, 32);
			solid(Kind.TOP, course, 18, 11, 16, 30, 16, 18);
			solid(Kind.TOP, course, 18, 11, 30, 30, 16, 32);
		}
	}

	/** How many courses a kind's shape comes in: the stack's and top's one for each course, the others one. */
	private static int courses(Kind kind) {
		return kind == Kind.STACK || kind == Kind.TOP ? MAX_RINGS : 1;
	}

	/**
	 * A duct's rough shape in the block it stands out of, as drawn facing north: square, a pipe's size, from the block's
	 * outer face to the cone. One for the ducts north and south, one for those east and west.
	 */
	private static final VoxelShaper DUCT_ALONG_Z = VoxelShaper.forHorizontal(Block.box(4, 4, 0, 12, 12, 16),
		Direction.NORTH);
	private static final VoxelShaper DUCT_ALONG_X = VoxelShaper.forHorizontal(Block.box(0, 4, 4, 16, 12, 12),
		Direction.NORTH);

	private static final Map<Kind, VoxelShaper[][]> SHAPES = new EnumMap<>(Kind.class);

	static {
		for (Kind kind : Kind.values()) {
			VoxelShaper[][] shapes = new VoxelShaper[courses(kind)][kind.parts()];
			for (int course = 0; course < courses(kind); course++)
				for (int part = 0; part < kind.parts(); part++)
					shapes[course][part] = VoxelShaper.forHorizontal(cellShape(kind, course, part), Direction.NORTH);
			SHAPES.put(kind, shapes);
		}
	}

	private BlastFurnaceSection() {}

	private static void solid(Kind kind, int course, double x0, double y0, double z0, double x1, double y1,
		double z1) {
		List<List<AABB>> byCourse = SOLID.computeIfAbsent(kind, k -> new ArrayList<>());
		while (byCourse.size() <= course)
			byCourse.add(new ArrayList<>());
		byCourse.get(course).add(new AABB(x0, y0, z0, x1, y1, z1));
	}

	/** An eight-sided shell {@code inset} pixels in from the section's sides, from {@code y0} to {@code y1}. */
	private static void octagon(Kind kind, int course, double inset, double y0, double y1) {
		double a = inset, b = 48 - inset, cut = (b - a) * 0.2;
		solid(kind, course, a, y0, a + cut, b, y1, b - cut);
		solid(kind, course, a + cut, y0, a, b - cut, y1, b);
		solid(kind, course, a + cut / 2, y0, a + cut / 2, b - cut / 2, y1, b - cut / 2);
	}

	public static int part(int x, int y, int z) {
		return x + 3 * z + 9 * y;
	}

	/** Where a part is from its section's lowest north-west corner, as drawn facing north. */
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
	 * Where a point {@code (x, y, z)} pixels across a section as drawn facing north is, in blocks from its lowest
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

	/** Where a part is from its section's lowest north-west corner, faced {@code facing}. */
	public static BlockPos offset(int part, Direction facing) {
		return turn(local(part), facing);
	}

	/** The section's lowest north-west corner, from one of its parts. */
	public static BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** Every part's place for a section whose lowest north-west corner is {@code origin}, in part order. */
	public static List<BlockPos> parts(Kind kind, BlockPos origin, Direction facing) {
		List<BlockPos> list = new ArrayList<>(kind.parts());
		for (int part = 0; part < kind.parts(); part++)
			list.add(origin.offset(offset(part, facing)));
		return list;
	}

	/** Whether a part is on the outside of its layer: all but the middle column. */
	public static boolean outside(int part) {
		BlockPos at = local(part);
		return at.getX() != 1 || at.getZ() != 1;
	}

	/** A part's shape, faced {@code facing}, its section {@code course} rings up the stack (the stack and top). */
	public static VoxelShape shape(Kind kind, int part, Direction facing, int course) {
		VoxelShaper[][] shapes = SHAPES.get(kind);
		VoxelShaper[] its = shapes[Math.max(0, Math.min(shapes.length - 1, course))];
		return its[Math.max(0, Math.min(its.length - 1, part))].get(facing);
	}

	/**
	 * The way out of a top's part a duct stands out to, if a pipe joins it there: the middle of each side has one, the
	 * way that side faces once the section is faced {@code facing}; null for the rest.
	 */
	@Nullable
	public static Direction ductSide(Kind kind, int part, Direction facing) {
		Direction out = kind == Kind.TOP ? DUCT_SIDES.get(part) : null;
		if (out == null)
			return null;
		return switch (facing) {
			case EAST -> out.getClockWise();
			case SOUTH -> out.getOpposite();
			case WEST -> out.getCounterClockWise();
			default -> out;
		};
	}

	/** The shape of the duct out of a top's part, faced {@code facing}; empty for a part with none. */
	public static VoxelShape ductShape(Kind kind, int part, Direction facing) {
		Direction out = kind == Kind.TOP ? DUCT_SIDES.get(part) : null;
		if (out == null)
			return Shapes.empty();
		return (out.getAxis() == Direction.Axis.Z ? DUCT_ALONG_Z : DUCT_ALONG_X).get(facing);
	}

	/** A part's share of its section's rough shape, as drawn facing north; never quite empty, so it can be hit. */
	private static VoxelShape cellShape(Kind kind, int course, int part) {
		BlockPos cell = local(part);
		AABB box = new AABB(cell.getX() * 16, cell.getY() * 16, cell.getZ() * 16, cell.getX() * 16 + 16,
			cell.getY() * 16 + 16, cell.getZ() * 16 + 16);
		VoxelShape shape = Shapes.empty();
		for (AABB piece : SOLID.get(kind).get(course)) {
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
