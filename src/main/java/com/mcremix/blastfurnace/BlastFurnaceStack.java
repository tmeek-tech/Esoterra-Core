package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The sections of a blast furnace stacked square on one another, found from any block of any of them (0.53.0): a
 * hearth, and on it, in order, a bosh, one to four stack rings and a top. Whether they make a furnace that works, and if
 * not what is wrong, is {@link Furnace#problem()}'s to say.
 */
public final class BlastFurnaceStack {
	/** One section: what it is, its lowest north-west corner and the way it faces. */
	public record Section(Kind kind, BlockPos origin, Direction facing) {
		public int top() {
			return origin.getY() + kind.height;
		}

		public List<BlockPos> parts() {
			return BlastFurnaceSection.parts(kind, origin, facing);
		}

		/** Where one of its parts is. */
		public BlockPos part(int part) {
			return origin.offset(BlastFurnaceSection.offset(part, facing));
		}

		/** Where something a local offset from its lowest north-west corner, as drawn facing north, is. */
		public BlockPos at(BlockPos local) {
			return origin.offset(BlastFurnaceSection.turn(local, facing));
		}

		/** Where a point {@code (x, y, z)} pixels across it, as drawn facing north, is in the world. */
		public Vec3 world(double x, double y, double z) {
			return Vec3.atLowerCornerOf(origin).add(BlastFurnaceSection.turn(x, y, z, facing));
		}

		/** Whether {@code pos} is one of its blocks. */
		public boolean contains(BlockPos pos) {
			int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
			return x >= 0 && x < 3 && z >= 0 && z < 3 && y >= 0 && y < kind.height;
		}
	}

	/** What keeps a stack from working as a furnace, from the hearth up; the first found is the one said. */
	public enum Problem {
		NONE, NO_BOSH, NO_RING, TOO_MANY_RINGS, NO_TOP, OUT_OF_ORDER, TURNED;

		public String key() {
			return "esoterra_core.goggles.blast_furnace." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * A hearth and what stands on it, as far as it makes a furnace: its bosh, its rings and its top, or as many of them
	 * as are there in order before something is missing or out of place.
	 */
	public record Furnace(Section hearth, @Nullable Section bosh, List<Section> rings, @Nullable Section top,
		Problem problem) {
		public boolean complete() {
			return problem == Problem.NONE;
		}

		/** Every section it is built of so far, from the hearth up. */
		public List<Section> sections() {
			List<Section> list = new ArrayList<>();
			list.add(hearth);
			if (bosh != null)
				list.add(bosh);
			list.addAll(rings);
			if (top != null)
				list.add(top);
			return list;
		}

		/** The section of it that {@code pos} is in, if any. */
		@Nullable
		public Section sectionOf(BlockPos pos) {
			for (Section section : sections())
				if (section.contains(pos))
					return section;
			return null;
		}

		/** Blocks tall, from the foot of its hearth to the top of what it has so far. */
		public int height() {
			List<Section> sections = sections();
			return sections.get(sections.size() - 1).top() - hearth.origin().getY();
		}
	}

	private BlastFurnaceStack() {}

	/** The section a block at {@code pos} belongs to, if it is part of one. */
	@Nullable
	public static Section sectionAt(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof BlastFurnaceSectionBlock block))
			return null;
		return new Section(block.kind, block.origin(pos, state), block.facing(state));
	}

	/** The section standing square under {@code section}, its top under the other's foot, if there is one. */
	@Nullable
	public static Section below(BlockGetter level, Section section) {
		Section under = sectionAt(level, section.origin().offset(1, -1, 1));
		return under != null && under.top() == section.origin().getY() && square(under, section) ? under : null;
	}

	/** The section standing square on {@code section}, if there is one. */
	@Nullable
	public static Section above(BlockGetter level, Section section) {
		Section over = sectionAt(level, section.origin().offset(1, section.kind().height, 1));
		return over != null && over.origin().getY() == section.top() && square(over, section) ? over : null;
	}

	private static boolean square(Section a, Section b) {
		return a.origin().getX() == b.origin().getX() && a.origin().getZ() == b.origin().getZ();
	}

	/** The hearth at the foot of the stack {@code pos} is in: the nearest under it, or its own. */
	@Nullable
	public static Section hearthUnder(BlockGetter level, BlockPos pos) {
		Section at = sectionAt(level, pos);
		for (int i = 0; at != null && i < 16; i++, at = below(level, at))
			if (at.kind() == Kind.HEARTH)
				return at;
		return null;
	}

	/** The furnace whose hearth is {@code hearth}, read up from it. */
	public static Furnace of(BlockGetter level, Section hearth) {
		Section bosh = above(level, hearth);
		if (bosh == null)
			return new Furnace(hearth, null, List.of(), null, Problem.NO_BOSH);
		if (bosh.kind() != Kind.BOSH)
			return new Furnace(hearth, null, List.of(), null, Problem.OUT_OF_ORDER);
		if (bosh.facing() != hearth.facing())
			return new Furnace(hearth, null, List.of(), null, Problem.TURNED);
		List<Section> rings = new ArrayList<>();
		Section at = above(level, bosh);
		while (at != null && at.kind() == Kind.STACK && rings.size() <= BlastFurnaceSection.MAX_RINGS) {
			if (at.facing() != hearth.facing())
				return new Furnace(hearth, bosh, Collections.unmodifiableList(rings), null, Problem.TURNED);
			rings.add(at);
			at = above(level, at);
		}
		List<Section> held = Collections.unmodifiableList(rings);
		if (rings.size() > BlastFurnaceSection.MAX_RINGS)
			return new Furnace(hearth, bosh, held.subList(0, BlastFurnaceSection.MAX_RINGS), null,
				Problem.TOO_MANY_RINGS);
		if (at == null)
			return new Furnace(hearth, bosh, held, null, rings.isEmpty() ? Problem.NO_RING : Problem.NO_TOP);
		if (at.kind() != Kind.TOP || rings.isEmpty())
			return new Furnace(hearth, bosh, held, null, rings.isEmpty() && at.kind() == Kind.TOP ? Problem.NO_RING
				: Problem.OUT_OF_ORDER);
		if (at.facing() != hearth.facing())
			return new Furnace(hearth, bosh, held, null, Problem.TURNED);
		return new Furnace(hearth, bosh, held, at, Problem.NONE);
	}

	/** The furnace a block at {@code pos} stands in, from its hearth up; null if there is no hearth under it. */
	@Nullable
	public static Furnace furnaceAt(BlockGetter level, BlockPos pos) {
		Section hearth = hearthUnder(level, pos);
		return hearth == null ? null : of(level, hearth);
	}
}
