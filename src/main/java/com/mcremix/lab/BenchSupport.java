package com.mcremix.lab;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.mcremix.McRemix;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * How lab benches hold each other up (Taran, 2026-11-30: "Can you make a bench placed on the side of another bench
 * connect horizontally and not have a base? The whole thing should come down like scaffolding if its support is
 * broken."). A bench stands on what is under it, on its casing base; on a bench under it, its rod running on down; or,
 * with nothing under it but air or a liquid, it hangs from a bench beside it ({@link #HANG}), with no base, by a bar
 * across to that bench's rod. As scaffolding reaches, a bench hangs at most {@link #REACH} out from one held up from
 * below, counting each bench out sideways, while benches stacked on one count as it does. One that nothing holds comes
 * down, a block a tick, as scaffolding does ({@link #fall}): an empty bench drops as itself, and glass in one breaks as
 * it does without Silk Touch ({@link LabGlassBlock#comeDown}). Only lab benches, empty or holding glass, hold a bench
 * from beside it.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class BenchSupport {
	/** Which bench beside it a bench hangs from, if it hangs: none where it stands or is stacked. */
	public enum Hang implements StringRepresentable {
		NONE(null), NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST);

		@Nullable
		private final Direction side;

		Hang(@Nullable Direction side) {
			this.side = side;
		}

		/** The side the bench it hangs from is on, or null. */
		@Nullable
		public Direction side() {
			return side;
		}

		/** Turned as a structure or contraption turns the bench, the bench it hangs from turning with it. */
		public Hang rotate(Rotation rotation) {
			return side == null ? this : of(rotation.rotate(side));
		}

		/** Mirrored as a structure or contraption mirrors the bench. */
		public Hang mirror(Mirror mirror) {
			return side == null ? this : of(mirror.mirror(side));
		}

		static Hang of(@Nullable Direction side) {
			if (side == null)
				return NONE;
			return switch (side) {
				case NORTH -> NORTH;
				case EAST -> EAST;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				default -> NONE;
			};
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Which bench beside it a bench, empty or holding glass, hangs from. */
	public static final EnumProperty<Hang> HANG = EnumProperty.create("hang", Hang.class);
	/** How many benches out sideways one hangs at most, as far as scaffolding reaches. */
	public static final int REACH = 6;
	private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
	/** Benches to look at once this tick is over, to bring down what nothing holds up any more. */
	private static final Map<ServerLevel, LongLinkedOpenHashSet> FALLING = new WeakHashMap<>();

	private BenchSupport() {}

	/**
	 * How a bench at {@code pos} is held up: how many benches out sideways it is from one held up from below (more than
	 * {@link #REACH} if nothing holds it), whether it stands on its own base, and which bench beside it it hangs from.
	 */
	public record Support(int distance, boolean base, Hang hang) {
		/** Whether anything holds it up. */
		public boolean held() {
			return distance <= REACH;
		}

		/** {@code state}, a bench, drawn as held up so: on its base, on the bench under it, or hanging from one. */
		public BlockState shape(BlockState state) {
			return state.setValue(LabBenchBlock.BASE, base).setValue(HANG, hang);
		}
	}

	/** Whether a bench stands on {@code below}: on anything but air, a liquid or another bench. */
	static boolean standsOn(BlockState below) {
		return !below.isAir() && !below.liquid() && !(below.getBlock() instanceof LiquidBlock)
			&& !LabBenchBlock.isBench(below);
	}

	/** How a bench at {@code pos}, there or about to be, is held up. */
	public static Support of(LevelReader level, BlockPos pos) {
		return of(level, pos, Hang.NONE);
	}

	/**
	 * How a bench at {@code pos} is held up, keeping to the bench beside it it hangs from now ({@code hanging}) where
	 * another would hold it no better, so its bar stays put when a second bench comes alongside.
	 */
	public static Support of(LevelReader level, BlockPos pos, Hang hanging) {
		BlockState below = level.getBlockState(pos.below());
		if (standsOn(below))
			return new Support(0, true, Hang.NONE);
		Path path = search(level, pos, hanging.side());
		// on a bench, its rod runs on down into that bench's, whatever else holds it
		Hang hang = LabBenchBlock.isBench(below) ? Hang.NONE : Hang.of(path.first);
		return new Support(path.distance, false, hang);
	}

	/** Whether anything holds up a bench at {@code pos}. */
	public static boolean held(LevelReader level, BlockPos pos) {
		return of(level, pos).held();
	}

	private record Path(int distance, @Nullable Direction first) {}

	/** A bench the search reached, so many out, by a first step that way; unloaded, it is taken to be held. */
	private record Step(BlockPos pos, int distance, @Nullable Direction first, boolean unloaded) {}

	/**
	 * The fewest benches out sideways from {@code start} to a bench held up from below, and which way the first of them
	 * is, {@code preferred} first where two hold it as well: down through stacked benches costs nothing and each bench
	 * out sideways one, so the nearest is found first. A neighbour in a chunk not loaded is taken to hold, so nothing
	 * comes down at a loaded area's edge for want of it.
	 */
	private static Path search(LevelReader level, BlockPos start, @Nullable Direction preferred) {
		Map<BlockPos, Integer> best = new HashMap<>();
		ArrayDeque<Step> queue = new ArrayDeque<>();
		best.put(start, 0);
		queue.add(new Step(start, 0, null, false));
		while (!queue.isEmpty()) {
			Step at = queue.pollFirst();
			if (at.distance > best.getOrDefault(at.pos, Integer.MAX_VALUE))
				continue;
			if (at.unloaded)
				return new Path(at.distance, at.first);
			BlockPos down = at.pos.below();
			BlockState below = level.getBlockState(down);
			if (standsOn(below))
				return new Path(at.distance, at.first);
			if (LabBenchBlock.isBench(below) && at.distance < best.getOrDefault(down, Integer.MAX_VALUE)) {
				best.put(down, at.distance);
				queue.addFirst(new Step(down, at.distance, at.first, false));
			}
			if (at.distance >= REACH)
				continue;
			int distance = at.distance + 1;
			for (Direction side : at.first == null && preferred != null ? preferredFirst(preferred) : SIDES) {
				BlockPos next = at.pos.relative(side);
				if (distance >= best.getOrDefault(next, Integer.MAX_VALUE))
					continue;
				boolean unloaded = !level.hasChunkAt(next);
				if (!unloaded && !LabBenchBlock.isBench(level.getBlockState(next)))
					continue;
				best.put(next, distance);
				queue.addLast(new Step(next, distance, at.first == null ? side : at.first, unloaded));
			}
		}
		return new Path(REACH + 1, null);
	}

	/** The four sides, {@code first} first. */
	private static Direction[] preferredFirst(Direction first) {
		Direction[] sides = new Direction[SIDES.length];
		sides[0] = first;
		int i = 1;
		for (Direction side : SIDES)
			if (side != first)
				sides[i++] = side;
		return sides;
	}

	/**
	 * A bench whose neighbours changed: drawn as it is now held up, and, if nothing holds it any more, brought down once
	 * this tick is over. Changes above it change nothing.
	 */
	public static BlockState reshape(BlockState state, Direction changed, LevelAccessor level, BlockPos pos) {
		if (changed == Direction.UP)
			return state;
		Support support = of(level, pos, state.getValue(HANG));
		if (!support.held()) {
			fall(level, pos);
			return state;
		}
		return support.shape(state);
	}

	/** Looks at the bench at {@code pos} once this tick is over, and brings it down if nothing holds it up. */
	public static void fall(LevelAccessor level, BlockPos pos) {
		if (level instanceof ServerLevel server)
			FALLING.computeIfAbsent(server, l -> new LongLinkedOpenHashSet()).add(pos.asLong());
	}

	/**
	 * Brings down what nothing holds up, a bench at a time: as each goes, the benches beside and above it look again,
	 * once the next tick is over, so a stack and what hangs from it come down a block a tick, as scaffolding does.
	 */
	@SubscribeEvent
	public static void onLevelTick(TickEvent.LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level))
			return;
		LongLinkedOpenHashSet queue = FALLING.get(level);
		if (queue == null || queue.isEmpty())
			return;
		long[] batch = queue.toLongArray();
		queue.clear();
		for (long packed : batch) {
			BlockPos pos = BlockPos.of(packed);
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (!LabBenchBlock.isBench(state) || held(level, pos))
				continue;
			if (state.getBlock() instanceof LabGlassBlock glass)
				glass.comeDown(state, level, pos);
			else
				level.destroyBlock(pos, true);
		}
	}
}
