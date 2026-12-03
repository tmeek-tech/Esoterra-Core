package com.mcremix.assembly;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.registry.ModAssembly;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Multiblocks built a block at a time from ordinary blocks (0.63.0; since 0.70.0 with no block of their own): a block
 * set down by a player or a deployer, or one broken out of a cell a multiblock leaves open, has every multiblock it
 * could finish looked at, at the end of that tick, so the last block in forms it at once. One all built but for
 * someone standing where it would stand is looked at again every half second until they move. And the guard that keeps
 * a multiblock coming apart from coming apart again for each block it turns back.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class Assembly {
	/** How long a multiblock all built but for someone in its way waits for them to move, in ticks. */
	public static final int WAIT = 600;
	/** How often a multiblock waiting for someone to move looks again, in ticks. */
	public static final int WAIT_EVERY = 10;

	/** A block set down, or a cell cleared, to look round at the end of the tick; {@code toward} its builder. */
	private record Check(BlockPos pos, @Nullable Direction toward, boolean cleared) {}

	/** A multiblock all built but for someone in its way: where it is, the ways it fits, and until when it waits. */
	private record Waiting(Blueprint blueprint, BlockPos origin, List<Direction> facings, @Nullable Direction toward,
		long until) {}

	private static final Map<ServerLevel, Map<BlockPos, Check>> QUEUE = new WeakHashMap<>();
	private static final Map<ServerLevel, List<Waiting>> WAITING = new WeakHashMap<>();
	/** Set while a multiblock comes apart, so its blocks don't each take the rest apart again. */
	private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

	private Assembly() {}

	public static boolean busy() {
		return BUSY.get();
	}

	static void busy(boolean busy) {
		BUSY.set(busy);
	}

	/** Has whatever multiblock the block at {@code pos} could finish looked at, at the end of this tick. */
	public static void queue(LevelAccessor level, BlockPos pos, @Nullable Direction toward, boolean cleared) {
		if (level instanceof ServerLevel server)
			QUEUE.computeIfAbsent(server, l -> new LinkedHashMap<>()).put(pos.immutable(),
				new Check(pos.immutable(), toward, cleared));
	}

	@Nullable
	private static Direction toward(@Nullable Entity entity) {
		return entity == null ? null : entity.getDirection().getOpposite();
	}

	@SubscribeEvent
	public static void onPlace(BlockEvent.EntityPlaceEvent event) {
		Direction toward = toward(event.getEntity());
		if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
			for (BlockSnapshot snapshot : multi.getReplacedBlockSnapshots())
				queue(event.getLevel(), snapshot.getPos(), toward, false);
			return;
		}
		queue(event.getLevel(), event.getPos(), toward, false);
	}

	/** An ordinary block broken out of where a multiblock leaves a cell open may finish it. */
	@SubscribeEvent
	public static void onBreak(BlockEvent.BreakEvent event) {
		if (formedPart(event.getState()) == null)
			queue(event.getLevel(), event.getPos(), toward(event.getPlayer()), true);
	}

	/** The blueprint a formed block belongs to, or null for any other block. */
	@Nullable
	public static Blueprint formedPart(BlockState state) {
		for (Blueprint blueprint : ModAssembly.blueprints())
			if (blueprint.part(state) >= 0)
				return blueprint;
		return null;
	}

	@SubscribeEvent
	public static void onLevelTick(TickEvent.LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level))
			return;
		Map<BlockPos, Check> queue = QUEUE.get(level);
		if (queue != null && !queue.isEmpty()) {
			List<Check> batch = new ArrayList<>(queue.values());
			queue.clear();
			for (Check check : batch)
				if (level.isLoaded(check.pos()))
					tryAt(level, check.pos(), check.toward(), check.cleared());
		}
		List<Waiting> waiting = WAITING.get(level);
		if (waiting == null || waiting.isEmpty() || level.getGameTime() % WAIT_EVERY != 0)
			return;
		for (Iterator<Waiting> it = new ArrayList<>(waiting).iterator(); it.hasNext();) {
			Waiting w = it.next();
			List<Direction> fits = new ArrayList<>();
			boolean stillThere = false;
			for (Direction facing : w.facings()) {
				Blueprint.Fit fit = w.blueprint().fit(level, w.origin(), facing);
				if (fit == Blueprint.Fit.COMPLETE)
					fits.add(facing);
				if (fit != Blueprint.Fit.INCOMPLETE)
					stillThere = true;
			}
			if (!fits.isEmpty()) {
				Direction preferred = w.blueprint().preferred(level, w.origin());
				w.blueprint().form(level, w.origin(), choose(fits, preferred != null ? preferred : w.toward()));
			}
			if (!fits.isEmpty() || !stillThere || level.getGameTime() >= w.until())
				waiting.remove(w);
		}
	}

	/**
	 * Forms the multiblock the block at {@code pos} finishes, or, {@code cleared}, the one whose open cell it is;
	 * returns whether one formed. A multiblock that fits more than one way (one the same all round) faces its builder,
	 * {@code toward} them; or, standing on another, the way that one does; or, rebuilt under one standing on it, the way
	 * that one does.
	 */
	public static boolean tryAt(ServerLevel level, BlockPos pos, @Nullable Direction toward, boolean cleared) {
		BlockState state = level.getBlockState(pos);
		if (cleared ? !state.canBeReplaced() : state.isAir())
			return false;
		Set<String> tried = new HashSet<>();
		for (Blueprint blueprint : ModAssembly.blueprints()) {
			int[] parts = cleared ? blueprint.openParts() : blueprint.partsOf(state.getBlock());
			if (parts.length == 0)
				continue;
			Map<BlockPos, List<Direction>> fits = new LinkedHashMap<>();
			Map<BlockPos, List<Direction>> occupied = new LinkedHashMap<>();
			for (int part : parts)
				for (Direction facing : Direction.Plane.HORIZONTAL) {
					BlockPos origin = blueprint.origin(pos, part, facing);
					if (!tried.add(blueprint.name() + origin.asLong() + facing))
						continue;
					if (blueprint.needsFooting() && blueprint.footing(level, origin) != facing)
						continue;
					switch (blueprint.fit(level, origin, facing)) {
						case COMPLETE -> fits.computeIfAbsent(origin, o -> new ArrayList<>()).add(facing);
						case OCCUPIED -> occupied.computeIfAbsent(origin, o -> new ArrayList<>()).add(facing);
						default -> {}
					}
				}
			for (Map.Entry<BlockPos, List<Direction>> fit : fits.entrySet()) {
				Direction preferred = blueprint.preferred(level, fit.getKey());
				blueprint.form(level, fit.getKey(), choose(fit.getValue(), preferred != null ? preferred : toward));
				return true;
			}
			for (Map.Entry<BlockPos, List<Direction>> wait : occupied.entrySet())
				wait(level, blueprint, wait.getKey(), wait.getValue(), toward);
		}
		return false;
	}

	private static Direction choose(List<Direction> facings, @Nullable Direction toward) {
		return toward != null && facings.contains(toward) ? toward : facings.get(0);
	}

	private static void wait(ServerLevel level, Blueprint blueprint, BlockPos origin, List<Direction> facings,
		@Nullable Direction toward) {
		List<Waiting> waiting = WAITING.computeIfAbsent(level, l -> new ArrayList<>());
		waiting.removeIf(w -> w.blueprint() == blueprint && w.origin().equals(origin));
		waiting.add(new Waiting(blueprint, origin, facings, toward, level.getGameTime() + WAIT));
	}

	/**
	 * A multiblock just formed: a puff from each block that went into it, and whatever was built on top of it waiting
	 * for something to stand on (a blast furnace's next section) looks again.
	 */
	static void formed(Level level, Blueprint blueprint, BlockPos origin, Direction facing) {
		if (!(level instanceof ServerLevel server))
			return;
		for (int part = 0; part < blueprint.parts(); part++) {
			if (blueprint.open(part))
				continue;
			BlockPos at = blueprint.at(origin, part, facing);
			server.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 1, .3, .3, .3,
				.01);
		}
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = blueprint.at(origin, part, facing);
			if (at.getY() != origin.getY())
				continue;
			BlockPos above = at.above(blueprint.height());
			if (stoodOn(server.getBlockState(above).getBlock()) && tryAt(server, above, null, false))
				return;
		}
	}

	/** Whether {@code block} goes into a multiblock that stands on another. */
	private static boolean stoodOn(Block block) {
		for (Blueprint blueprint : ModAssembly.blueprints())
			if (blueprint.needsFooting() && blueprint.uses(block))
				return true;
		return false;
	}

	// ------------------------------------------------------------------------------------------------ guessing

	/** Whether any multiblock is built from {@code block}. */
	public static boolean usedAnywhere(Block block) {
		for (Blueprint blueprint : ModAssembly.blueprints())
			if (blueprint.uses(block))
				return true;
		return false;
	}

	/**
	 * The multiblock someone looking at {@code aimed} is most likely building, for showing them the rest: the one with
	 * the most of its blocks in that the aimed block is part of, with two kinds of its blocks in at least, and half its
	 * blocks (three, in {@code goggles}); or the next section that goes on a formed one they look at. {@code held}, if
	 * any, has to be one of its blocks. Null if nothing looks begun.
	 */
	@Nullable
	public static Blueprint.Plan guess(BlockGetter level, BlockPos aimed, @Nullable Block held, boolean goggles) {
		BlockState state = level.getBlockState(aimed);
		Blueprint.Plan best = null;
		for (Blueprint blueprint : ModAssembly.blueprints()) {
			if (held != null && !blueprint.uses(held))
				continue;
			int least = goggles ? 3 : Math.max(3, blueprint.blocks() / 2);
			for (int part : blueprint.partsOf(state.getBlock()))
				for (Direction facing : Direction.Plane.HORIZONTAL) {
					BlockPos origin = blueprint.origin(aimed, part, facing);
					boolean footed = blueprint.needsFooting();
					if (footed && blueprint.footing(level, origin) != facing)
						continue;
					Blueprint.Plan plan = blueprint.plan(level, origin, facing);
					if (plan.complete() || !footed && (plan.built() < least || kinds(plan) < 2))
						continue;
					if (better(plan, best))
						best = plan;
				}
			if (!blueprint.needsFooting())
				continue;
			// a formed section looked at: what could go on it
			Blueprint below = formedPart(state);
			if (below == null)
				continue;
			Direction facing = below.facing(state);
			BlockPos origin = below.origin(aimed, below.part(state), facing).above(below.height());
			if (blueprint.footing(level, origin) != facing)
				continue;
			Blueprint.Plan plan = blueprint.plan(level, origin, facing);
			if (!plan.complete() && better(plan, best))
				best = plan;
		}
		return best;
	}

	/**
	 * What a plan still needs, for the action bar: "Blast Furnace Hearth: Needs 6 Steel Casing, 1 Crucible", and if
	 * anything is in the way, how many blocks are.
	 */
	public static MutableComponent needs(Blueprint.Plan plan) {
		MutableComponent list = Component.empty();
		boolean first = true;
		for (Map.Entry<Block, Integer> entry : plan.missing().entrySet()) {
			if (!first)
				list.append(", ");
			first = false;
			list.append(Component.translatable("esoterra_core.assembly.count", entry.getValue(), entry.getKey().getName()));
		}
		MutableComponent line = first ? Component.translatable("esoterra_core.assembly.clear")
			: Component.translatable("esoterra_core.assembly.needs", list);
		if (plan.blocked() > 0)
			line.append(" ").append(Component.translatable("esoterra_core.assembly.blocked", plan.blocked())
				.withStyle(ChatFormatting.RED));
		return Component.translatable("esoterra_core.assembly.of", plan.blueprint().icon().getHoverName(), line)
			.withStyle(ChatFormatting.GOLD);
	}

	private static boolean better(Blueprint.Plan plan, @Nullable Blueprint.Plan best) {
		return best == null || plan.built() > best.built()
			|| plan.built() == best.built() && plan.needs().size() < best.needs().size();
	}

	/** How many different blocks of its blueprint a plan has in. */
	private static int kinds(Blueprint.Plan plan) {
		Set<Block> in = new HashSet<>();
		Map<Block, Integer> missing = plan.missing();
		for (Block block : plan.blueprint().bill().keySet())
			if (missing.getOrDefault(block, 0) < plan.blueprint().bill().get(block))
				in.add(block);
		return in.size();
	}
}
