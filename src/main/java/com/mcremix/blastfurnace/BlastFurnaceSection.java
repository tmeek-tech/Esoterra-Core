package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.SectionCoreBlock;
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
 * hearth, two tall, a brick plinth under the steel-jacketed hearth with the taphole and its runner at the front and
 * the slag notch on the left; the bosh, with the bustle pipe round it and the tuyeres blowing into it; one to four
 * stack rings of fire brick bound in steel; and the top, a steel cone up to the charging hopper with four gas uptakes
 * round it.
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
	/** The four bleeders' mouths atop the top's uptakes, where unpiped gas burns off, in pixels across the top section. */
	public static final double[][] BLEEDERS = { { 14, 25.5, 14 }, { 34, 25.5, 14 }, { 14, 25.5, 34 },
		{ 34, 25.5, 34 } };
	/**
	 * Just out from the tuyeres' peepholes round the bosh, in pixels across it: where the fire shows through. Four face
	 * the sides; four, turned, reach out to the bustle pipe's corners.
	 */
	public static final double[][] TUYERES = { { 24, 3, -0.5 }, { 48.5, 3, 24 }, { 24, 3, 48.5 }, { -0.5, 3, 24 },
		{ 5.3, 3, 5.3 }, { 42.7, 3, 5.3 }, { 5.3, 3, 42.7 }, { 42.7, 3, 42.7 } };

	/**
	 * What each section is built from (0.63.0): its item in the middle (of the hearth's upper layer), and round it the
	 * hearth's brick floor under a ring of steel casing; the bosh's bustle pipe, a ring of steel pipes; a stack ring's
	 * bricks bound at the corners in steel casing; the top's steel casing with pipes at the corners for its uptakes.
	 * Each is the same all round, so it faces as the section under it does, or else its core.
	 */
	private static final Map<Kind, Blueprint> BLUEPRINTS = new EnumMap<>(Kind.class);

	static {
		blueprint(Kind.HEARTH, "BBB/BBB/BBB", "SSS/S@S/SSS");
		blueprint(Kind.BOSH, "PPP/P@P/PPP");
		blueprint(Kind.STACK, "SBS/B@B/SBS");
		blueprint(Kind.TOP, "PSP/S@S/PSP");
	}

	private static void blueprint(Kind kind, String... layers) {
		Blueprint.Builder builder = Blueprint.builder(kind.id());
		for (String layer : layers)
			builder.layer(layer);
		BLUEPRINTS.put(kind, builder
			.where('B', () -> Blocks.BRICKS)
			.where('S', () -> ModBlocks.STEEL_CASING.get())
			.where('P', () -> ModFluidBlocks.pipe(FluidPartMaterial.STEEL).get())
			.geometry(BlastFurnaceSection::offset)
			.formed(new Blueprint.Formed() {
				@Override
				public BlockState state(int part, Direction facing, BlockState core) {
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
			.core(() -> ModBlastFurnace.core(kind).get())
			.preferred(BlastFurnaceSection::under)
			.snap((level, at) -> onto(kind, level, at))
			.build());
	}

	public static Blueprint blueprint(Kind kind) {
		return BLUEPRINTS.get(kind);
	}

	/**
	 * Where a section's core set down at {@code at} goes: on top of a built section, square on it, so a furnace stacks
	 * straight, as the item that set a whole section down did; anywhere else, where it was set.
	 */
	private static BlockPos onto(Kind kind, BlockGetter level, BlockPos at) {
		BlockPos below = at.below();
		BlockState under = level.getBlockState(below);
		BlastFurnaceSectionBlock other = BlastFurnaceSectionBlock.of(under);
		if (other == null)
			return at;
		BlockPos origin = other.origin(below, under);
		Blueprint self = blueprint(kind);
		return origin.getY() + other.kind.height != at.getY() ? at
			: new BlockPos(origin.getX() + 1, at.getY() + self.offset(self.core(), Direction.NORTH).getY(),
				origin.getZ() + 1);
	}

	/** The way the section under a core faces, or the core under it, so a furnace stacks one way. */
	@Nullable
	private static Direction under(BlockGetter level, BlockPos core) {
		BlockState below = level.getBlockState(core.below());
		BlastFurnaceSectionBlock section = BlastFurnaceSectionBlock.of(below);
		if (section != null)
			return section.facing(below);
		if (below.getBlock() instanceof SectionCoreBlock other && other.blueprint().name().startsWith("blast_furnace_"))
			return SectionCoreBlock.facing(below);
		return null;
	}

	private static final Map<Kind, List<AABB>> SOLID = new EnumMap<>(Kind.class);

	static {
		// the hearth: a plinth, the jacket (eight-sided, as the rest), the taphole's brick arch and the slag notch
		solid(Kind.HEARTH, 0, 0, 0, 48, 8, 48);
		octagon(Kind.HEARTH, 4, 8, 32);
		solid(Kind.HEARTH, 17, 8, 1, 31, 28, 4);
		solid(Kind.HEARTH, 20, 16, 0, 28, 19, 4);
		solid(Kind.HEARTH, 1, 8, 17, 4, 26, 31);
		// the bosh, a little wider than the hearth, and the bustle pipe round it
		octagon(Kind.BOSH, 2, 0, 16);
		solid(Kind.BOSH, 0, 6, 0, 48, 13, 6);
		solid(Kind.BOSH, 0, 6, 42, 48, 13, 48);
		solid(Kind.BOSH, 0, 6, 0, 6, 13, 48);
		solid(Kind.BOSH, 42, 6, 0, 48, 13, 48);
		// a stack ring
		octagon(Kind.STACK, 5, 0, 16);
		// the top: its cone, up from the ring's edge at 45 degrees in steps of two pixels, the hopper on it, the uptakes
		// out of it and a duct at the middle of each side
		for (int y = 0; y < 12; y += 2)
			octagon(Kind.TOP, y + 6, y, y + 2);
		octagon(Kind.TOP, 17, 12, 16);
		for (int x : new int[] { 14, 34 })
			for (int z : new int[] { 14, 34 })
				solid(Kind.TOP, x - 2.5, 0, z - 2.5, x + 2.5, 16, z + 2.5);
		solid(Kind.TOP, 20.5, 4.5, 0, 27.5, 11.5, 17);
		solid(Kind.TOP, 20.5, 4.5, 31, 27.5, 11.5, 48);
		solid(Kind.TOP, 0, 4.5, 20.5, 17, 11.5, 27.5);
		solid(Kind.TOP, 31, 4.5, 20.5, 48, 11.5, 27.5);
	}

	private static final Map<Kind, VoxelShaper[]> SHAPES = new EnumMap<>(Kind.class);

	static {
		for (Kind kind : Kind.values()) {
			VoxelShaper[] shapes = new VoxelShaper[kind.parts()];
			for (int part = 0; part < kind.parts(); part++)
				shapes[part] = VoxelShaper.forHorizontal(cellShape(kind, part), Direction.NORTH);
			SHAPES.put(kind, shapes);
		}
	}

	private BlastFurnaceSection() {}

	private static void solid(Kind kind, double x0, double y0, double z0, double x1, double y1, double z1) {
		SOLID.computeIfAbsent(kind, k -> new ArrayList<>()).add(new AABB(x0, y0, z0, x1, y1, z1));
	}

	/** An eight-sided shell {@code inset} pixels in from the section's sides, from {@code y0} to {@code y1}. */
	private static void octagon(Kind kind, double inset, double y0, double y1) {
		double a = inset, b = 48 - inset, cut = (b - a) * 0.2;
		solid(kind, a, y0, a + cut, b, y1, b - cut);
		solid(kind, a + cut, y0, a, b - cut, y1, b);
		solid(kind, a + cut / 2, y0, a + cut / 2, b - cut / 2, y1, b - cut / 2);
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

	/** A part's shape, faced {@code facing}. */
	public static VoxelShape shape(Kind kind, int part, Direction facing) {
		VoxelShaper[] shapes = SHAPES.get(kind);
		return shapes[Math.max(0, Math.min(shapes.length - 1, part))].get(facing);
	}

	/** A part's share of its section's rough shape, as drawn facing north; never quite empty, so it can be hit. */
	private static VoxelShape cellShape(Kind kind, int part) {
		BlockPos cell = local(part);
		AABB box = new AABB(cell.getX() * 16, cell.getY() * 16, cell.getZ() * 16, cell.getX() * 16 + 16,
			cell.getY() * 16 + 16, cell.getZ() * 16 + 16);
		VoxelShape shape = Shapes.empty();
		for (AABB piece : SOLID.get(kind)) {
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
