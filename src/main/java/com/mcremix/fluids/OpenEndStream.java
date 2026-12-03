package com.mcremix.fluids;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.fluids.PipeStreams.Outcome;
import com.mcremix.fluids.PipeStreams.Path;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;

/**
 * The stream out of one of Create's open pipe ends ({@link PipeStreams}), kept on the end itself (Create's
 * {@code OpenEndedPipe}, through {@code OpenEndedPipeMixin}). On the server it measures how much goes out each tick,
 * which sets how far the stream is thrown, lands each bucket's worth where the stream does, and tells the players near
 * when the flow starts, stops or changes. On a client it holds the flow it was told, for drawing the stream.
 */
public final class OpenEndStream {
	/** The end's own interface onto its stream, added to Create's {@code OpenEndedPipe}. */
	public interface Holder {
		OpenEndStream esoterra_core$stream();
	}

	/** How long a path is kept before it is worked out again, in ticks: the world under it may have changed. */
	static final int PATHS_KEPT = 10;
	/** How often an end with nowhere for its stream to land looks again, in ticks. */
	static final int BLOCKED_CHECKS = 4;
	/** Long before any game time, for what hasn't happened yet: far enough back, and not so far that taking it from now overflows. */
	public static final long NEVER = Long.MIN_VALUE / 4;

	private final BlockPos pipe;
	private final Direction side;

	// server
	private long tickAt = NEVER;
	private int thisTick, rate, throwRate;
	private int sentRate;
	private long sentAt = NEVER;
	private FluidStack fluid = FluidStack.EMPTY;
	private List<Path> paths = List.of();
	private long pathsAt = NEVER;
	private int pathsRate = -1;
	private int next;
	private long checkedAt = NEVER;
	private boolean room;

	// client
	private int shownRate;

	public OpenEndStream(BlockPos pipe, Direction side) {
		this.pipe = pipe;
		this.side = side;
	}

	public BlockPos pipe() {
		return pipe;
	}

	public Direction side() {
		return side;
	}

	/** Server: {@code amount} mB of {@code poured} went into the end this tick. */
	public void poured(Level level, FluidStack poured, int amount) {
		if (!PipeStreams.throwsInto(level, pipe.relative(side), poured))
			return;
		long now = level.getGameTime();
		if (now != tickAt) {
			rate = tickAt == NEVER ? amount : thisTick;
			thisTick = 0;
			tickAt = now;
		}
		thisTick += amount;
		if (rate <= 0)
			rate = thisTick;
		if (rate > 0)
			throwRate = rate;
		fluid = poured;
	}

	/**
	 * Server, every tick a flow goes out of the end: the flow stops counting a few ticks after nothing went out, the
	 * players near hear of a change, and what stands in the stream is shoved and splashed.
	 */
	public void tick(Level level) {
		if (!(level instanceof ServerLevel server))
			return;
		long now = level.getGameTime();
		if (now - tickAt > 3)
			rate = 0;
		boolean started = (rate == 0) != (sentRate == 0);
		if (started || Math.abs(rate - sentRate) > Math.max(1, sentRate / 12) && now - sentAt >= 10) {
			sentRate = rate;
			sentAt = now;
			if (level.getBlockEntity(pipe) instanceof SmartBlockEntity be)
				be.sendData();
		}
		if (rate > 0 && now % 2 == 0)
			PipeStreams.wet(server, paths(level, throwing()), fluid, rate);
	}

	/**
	 * How hard the stream is thrown, in mB a tick: as the players near were last told, so the stream they see lands
	 * where its fluid does; before they are told, as it was going out.
	 */
	public int throwing() {
		return sentRate > 0 ? sentRate : throwRate;
	}

	/** The ways the stream goes at {@code flow} mB a tick, worked out again now and then. */
	List<Path> paths(Level level, int flow) {
		long now = level.getGameTime();
		if (now - pathsAt >= PATHS_KEPT || flow != pathsRate) {
			paths = PipeStreams.paths(level, pipe, side, flow);
			pathsAt = now;
			pathsRate = flow;
		}
		return paths;
	}

	/**
	 * Server, for Create's open end: whether a bucket of {@code fluid} has somewhere to land ({@code simulate}), or
	 * lands it. Which of a fountain's ways it falls goes round in turn; if one is blocked, it tries the others.
	 */
	public boolean provide(ServerLevel level, FluidStack fluid, boolean simulate) {
		if (fluid.isEmpty())
			return false;
		// before any has gone out, what is on offer says how hard it will be thrown
		int flow = throwing() > 0 ? throwing() : Math.max(1, Math.min(fluid.getAmount(), 512));
		long now = level.getGameTime();
		if (simulate) {
			// room is taken on trust a while; none is looked for again soon, the way worked out afresh
			if (now - checkedAt < (room ? PATHS_KEPT : BLOCKED_CHECKS))
				return room;
			if (!room)
				pathsAt = NEVER;
			List<Path> ways = paths(level, flow);
			checkedAt = now;
			room = false;
			for (int i = 0; i < ways.size() && !room; i++)
				room = PipeStreams.land(level, ways.get((next + i) % ways.size()), fluid, true) != Outcome.BLOCKED;
			return room;
		}
		List<Path> ways = paths(level, flow);
		for (int i = 0; i < ways.size(); i++) {
			Path path = ways.get((next + i) % ways.size());
			if (PipeStreams.land(level, path, fluid, false) != Outcome.BLOCKED) {
				next = (next + i + 1) % ways.size();
				// the world changed where it landed
				pathsAt = NEVER;
				return true;
			}
		}
		room = false;
		checkedAt = now;
		return false;
	}

	/** Server: where Create's splash effects land, the block the stream lands in, or {@code fallback} with no stream. */
	public AABB effectArea(Level level, AABB fallback) {
		if (throwing() <= 0)
			return fallback;
		List<Path> ways = paths(level, throwing());
		if (ways.isEmpty())
			return fallback;
		AABB area = PipeStreams.splashArea(level, ways.get(next % ways.size()));
		return area == null ? fallback : area;
	}

	/** The flow going out now, in mB a tick, on the server; on a client, as last told. */
	public int rate(@Nullable Level level) {
		return level != null && level.isClientSide ? shownRate : rate;
	}

	public void write(CompoundTag tag) {
		if (sentRate > 0)
			tag.putInt("McRemixStream", sentRate);
	}

	public void read(CompoundTag tag) {
		shownRate = tag.getInt("McRemixStream");
	}
}
