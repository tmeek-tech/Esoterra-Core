package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sections stacked square on one another, found from any part of one of them (0.47.0): a launch pad, if there is
 * one, under the lowest, and the rocket's sections over it from the bottom up. Whether they make a rocket is
 * {@link RocketSurvey}'s to say.
 */
public final class RocketStack {
	/** One section: what it is, its lowest north-west corner and the way it faces. */
	public record Section(RocketSection.Kind kind, BlockPos origin, Direction facing) {
		public BlockPos core() {
			return origin.offset(RocketSection.offset(kind.core()));
		}

		public int top() {
			return origin.getY() + kind.height;
		}

		public List<BlockPos> parts() {
			return RocketSection.parts(kind, origin);
		}

		/** The middle of the bottom layer: an engine's nozzle. */
		public BlockPos bottomMiddle() {
			return origin.offset(1, 0, 1);
		}
	}

	/** Bottom to top: the rocket, without its pad. */
	public final List<Section> sections;
	@Nullable
	public final Section pad;

	private RocketStack(List<Section> sections, @Nullable Section pad) {
		this.sections = Collections.unmodifiableList(sections);
		this.pad = pad;
	}

	public static final RocketStack EMPTY = new RocketStack(List.of(), null);

	/** The section a part at {@code pos} belongs to, if it is one. */
	@Nullable
	public static Section sectionAt(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		RocketSectionBlock<?> block = RocketSectionBlock.of(state);
		if (block == null)
			return null;
		return new Section(block.kind, block.origin(pos, state), block.facing(state));
	}

	/**
	 * The stack the part at {@code pos} is in. A pad stands under a rocket, never in it: found from a pad, the stack
	 * is whatever stands on that pad.
	 */
	public static RocketStack of(BlockGetter level, BlockPos pos) {
		Section start = sectionAt(level, pos);
		if (start == null)
			return EMPTY;
		if (start.kind() == RocketSection.Kind.PAD) {
			Section on = above(level, start);
			if (on == null || on.kind() == RocketSection.Kind.PAD)
				return new RocketStack(List.of(), start);
			start = on;
		}
		List<Section> list = new ArrayList<>();
		list.add(start);
		Section pad = null;
		for (Section at = below(level, start); at != null; at = below(level, at)) {
			if (at.kind() == RocketSection.Kind.PAD) {
				pad = at;
				break;
			}
			list.add(0, at);
			if (list.size() > 64)
				break;
		}
		for (Section at = above(level, start); at != null && at.kind() != RocketSection.Kind.PAD; at = above(level, at)) {
			list.add(at);
			if (list.size() > 64)
				break;
		}
		return new RocketStack(list, pad);
	}

	@Nullable
	private static Section below(BlockGetter level, Section section) {
		Section under = sectionAt(level, section.origin().below());
		return under != null && under.top() == section.origin().getY() && square(under, section) ? under : null;
	}

	@Nullable
	private static Section above(BlockGetter level, Section section) {
		Section over = sectionAt(level, section.origin().above(section.kind().height));
		return over != null && over.origin().getY() == section.top() && square(over, section) ? over : null;
	}

	private static boolean square(Section a, Section b) {
		return a.origin().getX() == b.origin().getX() && a.origin().getZ() == b.origin().getZ();
	}

	public boolean isEmpty() {
		return sections.isEmpty();
	}

	@Nullable
	public Section bottom() {
		return sections.isEmpty() ? null : sections.get(0);
	}

	@Nullable
	public Section top() {
		return sections.isEmpty() ? null : sections.get(sections.size() - 1);
	}

	/** Its nose: the highest one, which belongs on top. */
	@Nullable
	public Section nose() {
		for (int i = sections.size() - 1; i >= 0; i--)
			if (sections.get(i).kind() == RocketSection.Kind.NOSE)
				return sections.get(i);
		return null;
	}

	/** Its engine: the bottom section, if that is one. */
	@Nullable
	public Section engine() {
		Section bottom = bottom();
		return bottom != null && bottom.kind() == RocketSection.Kind.ENGINE ? bottom : null;
	}

	@Nullable
	public RocketNoseBlockEntity noseEntity(BlockGetter level) {
		Section nose = nose();
		if (nose == null)
			return null;
		BlockEntity be = level.getBlockEntity(nose.core());
		return be instanceof RocketNoseBlockEntity n ? n : null;
	}

	public List<Section> of(RocketSection.Kind kind) {
		return sections.stream().filter(s -> s.kind() == kind).toList();
	}
}
