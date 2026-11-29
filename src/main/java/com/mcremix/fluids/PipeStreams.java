package com.mcremix.fluids;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.mcremix.config.RemixConfig;
import com.mcremix.heat.HeatLevel;
import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import com.simibubi.create.api.event.PipeCollisionEvent;
import com.simibubi.create.foundation.fluid.FluidHelper;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.FluidStack;

/**
 * Fluid pushed out of an open pipe end leaves as a stream (0.50.0, Taran): thrown out in an arc from an end facing
 * sideways, straight up as a fountain that falls back round the pipe from one facing up, or straight down. How far it
 * goes follows the flow out of the end ({@link #speed}): 128 mB a tick, Create's pump at 256 RPM through copper, throws
 * a fountain 8 blocks up, and half the flow half as high, so a trickle just pours over the rim. Every bucket's worth
 * lands where the stream does ({@link #land}): a source block there, the pool it lands in growing outward; into water
 * it tints the water ({@link WaterTints}), lava turns the water to stone and molten metal sinks and sets on the
 * bottom. Gases still vent at the end, as clouds.
 * <p>
 * The path is the same on both sides, worked out from where the end is and how fast the fluid leaves it, so what a
 * player sees is where the fluid goes. The game ticks are real time and a block is a metre, so the stream falls at real
 * gravity.
 */
public final class PipeStreams {
	private PipeStreams() {}

	/** Real gravity, in blocks a tick, each tick. */
	public static final double GRAVITY = 9.81 / 400;
	/** How high a fountain rises for each mB a tick through the end. */
	public static final double HEIGHT_PER_FLOW = 8.0 / 128;
	/** The highest any stream is thrown, whatever pushes it. */
	public static final double MAX_HEIGHT = 32;
	/** How far the path is followed between checks for what it meets, in blocks. */
	private static final double STEP = .25;
	/** The longest a stream is followed, in ticks of flight, and the furthest it falls. */
	private static final double MAX_FLIGHT = 240, MAX_FALL = 160;
	/** How many ways a fountain falls back round its pipe: each bucket goes the next way round. */
	public static final int FOUNTAIN_WAYS = 8;
	/** A source of the same fluid with more than this many more joined to it takes in what lands in it. */
	static final int POOL = 64;

	/** What became of a bucket's worth that landed. */
	public enum Outcome {
		/** Nowhere for it to go: the pipe backs up. */
		BLOCKED,
		/** A source block where it landed, or in the pool it landed in. */
		PLACED,
		/** Into a big body of the same fluid, which takes it in. */
		ABSORBED,
		/** Into water, which takes on its colour. */
		TINTED,
		/** Into a fluid it reacts with, as Create's spills do: lava and water make stone. */
		REACTED,
		/** Molten metal into water: it sank and set on the bottom. */
		SET,
		/** Liquid air or nitrogen into water: the water froze. */
		FROZE,
		/** Off the edge of the world. */
		LOST
	}

	/** The way a stream goes: its points, from the nozzle on, and where it hit, if it did. */
	public record Path(List<Vec3> points, @Nullable BlockHitResult hit, boolean unloaded) {
		public Vec3 end() {
			return points.get(points.size() - 1);
		}

		public Vec3 start() {
			return points.get(0);
		}
	}

	/** The fluids a pipe end throws as a stream: liquids, not gases, which vent as clouds where the pipe ends. */
	public static boolean streams(FluidStack fluid) {
		return !fluid.isEmpty() && fluid.getFluid() instanceof FlowingFluid && !Leaks.isGas(fluid);
	}

	/** Whether this mod throws what comes out of an end into {@code front}: on, a liquid, and room for it to come out. */
	public static boolean throwsInto(Level level, BlockPos front, FluidStack fluid) {
		if (!RemixConfig.get(RemixConfig.PIPE_STREAMS) || !streams(fluid))
			return false;
		// a waterloggable block in front stays Create's: water waterlogs it, and nothing else comes out
		return level.getBlockState(front).canBeReplaced();
	}

	/** How fast fluid leaves an end at {@code flow} mB a tick, in blocks a tick: fast enough to rise {@link #height}. */
	public static double speed(double flow) {
		return Math.sqrt(2 * GRAVITY * height(flow));
	}

	/** How high a fountain at {@code flow} mB a tick rises. */
	public static double height(double flow) {
		return Math.min(MAX_HEIGHT, Math.max(0, flow) * HEIGHT_PER_FLOW);
	}

	/**
	 * The middle of the end of the pipe at {@code pipe} toward {@code side}, where its stream leaves: the middle of that
	 * face, or for a PVC pipe, which lies 4 px thick against one face of its block, the middle of its end there.
	 */
	public static Vec3 origin(BlockGetter level, BlockPos pipe, Direction side) {
		Vec3 o = Vec3.atCenterOf(pipe).add(side.getStepX() * .5, side.getStepY() * .5, side.getStepZ() * .5);
		BlockState state = level.getBlockState(pipe);
		if (PvcPipes.isPipe(state)) {
			Direction face = state.getValue(PvcPipeBlock.FACE);
			if (face.getAxis() != side.getAxis())
				o = o.add(face.getStepX() * .375, face.getStepY() * .375, face.getStepZ() * .375);
		}
		return o;
	}

	/**
	 * How thick a stream is, half across, in blocks: as thick as the bore of the pipe at full flow (thinner for a brass
	 * pipe, thinner still for PVC), and thinner as the flow drops.
	 */
	public static double radius(BlockState pipe, double flow) {
		double bore = PvcPipes.isPipe(pipe) ? 1.25 / 16 : FluidPartMaterial.of(pipe) == FluidPartMaterial.BRASS ? 2 / 16.
			: 3 / 16.;
		return bore * Math.max(.4, Math.min(1, Math.sqrt(Math.max(0, flow) / 64)));
	}

	/**
	 * How far from the pipe a fountain at {@code speed} falls back, at the height it left: 1 block for a low one, up
	 * to 3 for the highest.
	 */
	static double fountainSpread(double speed) {
		double height = speed * speed / (2 * GRAVITY);
		return Math.max(1, Math.min(3, 1 + height / 8));
	}

	/**
	 * The ways a stream out of the end of {@code pipe} toward {@code side} goes at {@code flow} mB a tick: one, or for
	 * a fountain, which falls back round the pipe, one each way it falls.
	 */
	public static List<Path> paths(Level level, BlockPos pipe, Direction side, double flow) {
		Vec3 from = origin(level, pipe, side);
		double v = speed(flow);
		Vec3 out = Vec3.atLowerCornerOf(side.getNormal());
		// a hair outside the pipe, so the path never meets the pipe it comes out of
		Vec3 start = from.add(out.scale(.02));
		if (side != Direction.UP)
			return List.of(trace(level, start, out.scale(v)));
		double spread = fountainSpread(v) * GRAVITY / (2 * Math.max(v, .05));
		List<Path> paths = new ArrayList<>(FOUNTAIN_WAYS);
		for (int i = 0; i < FOUNTAIN_WAYS; i++) {
			// north first, then round clockwise as seen from above
			double angle = Math.PI * 2 * i / FOUNTAIN_WAYS;
			paths.add(trace(level, start, new Vec3(Math.sin(angle) * spread, v, -Math.cos(angle) * spread)));
		}
		return paths;
	}

	/** Follows a stream thrown from {@code from} at {@code velocity} until it meets a block or fluid. */
	public static Path trace(Level level, Vec3 from, Vec3 velocity) {
		List<Vec3> points = new ArrayList<>();
		points.add(from);
		Vec3 at = from, v = velocity;
		double flown = 0;
		while (flown < MAX_FLIGHT && at.y > from.y - MAX_FALL && at.y > level.getMinBuildHeight()) {
			double dt = Math.min(1, STEP / Math.max(v.length(), 1e-3));
			Vec3 next = new Vec3(at.x + v.x * dt, at.y + v.y * dt - GRAVITY * dt * dt / 2, at.z + v.z * dt);
			if (!level.isLoaded(BlockPos.containing(next)))
				return new Path(points, null, true);
			BlockHitResult hit = level.clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY,
				null));
			if (hit.getType() == HitResult.Type.BLOCK) {
				points.add(hit.getLocation());
				return new Path(points, hit, false);
			}
			points.add(next);
			at = next;
			v = v.add(0, -GRAVITY * dt, 0);
			flown += dt;
		}
		return new Path(points, null, false);
	}

	/** How fast the stream is going at the end of {@code path}, from its last two points. */
	public static Vec3 velocityAtEnd(Path path) {
		List<Vec3> points = path.points();
		if (points.size() < 2)
			return Vec3.ZERO;
		return points.get(points.size() - 1).subtract(points.get(points.size() - 2));
	}

	/** Where a bucket's worth landing at the end of {@code path} splashes what it lands on: the block it lands in. */
	@Nullable
	public static AABB splashArea(Level level, Path path) {
		BlockHitResult hit = path.hit();
		if (hit == null)
			return null;
		BlockPos at = hit.getBlockPos();
		if (level.getFluidState(at).isEmpty())
			at = at.relative(hit.getDirection());
		return new AABB(at).inflate(.5, .25, .5);
	}

	/**
	 * Lets a bucket of {@code fluid} land at the end of {@code path}. {@code simulate} only says what would happen,
	 * changing nothing. {@link Outcome#BLOCKED} means it had nowhere to go, and nothing changed.
	 */
	public static Outcome land(ServerLevel level, Path path, FluidStack fluid, boolean simulate) {
		if (path.unloaded())
			return Outcome.BLOCKED;
		BlockHitResult hit = path.hit();
		if (hit == null)
			return Outcome.LOST;
		BlockPos at = hit.getBlockPos();
		// into a liquid; a block with water in it is a block, which it lands on
		if (level.getBlockState(at).getBlock() instanceof LiquidBlock)
			return intoFluid(level, at, fluid, simulate);
		Outcome landed = landBeside(level, at.relative(hit.getDirection()), fluid, simulate);
		// grazing a corner, where the block beside the face it hit is filled too, it lands on top instead
		if (landed == Outcome.BLOCKED && hit.getDirection() != Direction.UP)
			landed = landBeside(level, at.above(), fluid, simulate);
		return landed;
	}

	/** Lands a bucket of {@code fluid} in {@code cell}, beside the block the stream hit, running down to rest. */
	private static Outcome landBeside(ServerLevel level, BlockPos cell, FluidStack fluid, boolean simulate) {
		BlockPos rest = settle(level, cell);
		if (rest == null)
			return Outcome.BLOCKED;
		if (level.getBlockState(rest).getBlock() instanceof LiquidBlock)
			return intoFluid(level, rest, fluid, simulate);
		return place(level, rest, fluid, simulate);
	}

	/**
	 * Where fluid landing in {@code cell} ends up: fluid never hangs in the air, so it runs down whatever it hit to
	 * rest on what is under it, or to the fluid there. Null if it would run into ground not loaded.
	 */
	@Nullable
	static BlockPos settle(Level level, BlockPos cell) {
		for (int i = 0; i < MAX_FALL; i++) {
			BlockPos below = cell.below();
			if (below.getY() < level.getMinBuildHeight())
				return cell;
			if (!level.isLoaded(below))
				return null;
			BlockState state = level.getBlockState(below);
			if (state.getBlock() instanceof LiquidBlock)
				return below;
			if (!state.getCollisionShape(level, below).isEmpty() || !(state.isAir() || state.canBeReplaced()))
				return cell;
			cell = below;
		}
		return cell;
	}

	/** Whether a source of {@code fluid} can go at {@code pos}: air, something running fluid washes away, or running fluid. */
	static boolean roomFor(Level level, BlockPos pos, Fluid fluid) {
		BlockState state = level.getBlockState(pos);
		FluidState there = state.getFluidState();
		if (!there.isEmpty())
			return !there.isSource() && state.canBeReplaced();
		return state.isAir() || state.canBeReplaced(fluid);
	}

	/** A source of {@code fluid} at {@code pos}, washing away what was there, if there is room. */
	static Outcome place(ServerLevel level, BlockPos pos, FluidStack fluid, boolean simulate) {
		Fluid still = FluidHelper.convertToStill(fluid.getFluid());
		if (!level.isLoaded(pos) || !roomFor(level, pos, still))
			return Outcome.BLOCKED;
		if (simulate)
			return Outcome.PLACED;
		if (!AllConfigs.server().fluids.pipesPlaceFluidSourceBlocks.get())
			return Outcome.PLACED;
		// water boils away in the Nether, as Create's open ends let it
		if (level.dimensionType().ultraWarm() && still.is(FluidTags.WATER)) {
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f,
				2.6f + (level.random.nextFloat() - level.random.nextFloat()) * .8f);
			return Outcome.PLACED;
		}
		BlockState there = level.getBlockState(pos);
		if (!there.isAir() && there.getFluidState().isEmpty())
			level.destroyBlock(pos, true);
		level.setBlockAndUpdate(pos, still.defaultFluidState().createLegacyBlock());
		return Outcome.PLACED;
	}

	/** A bucket of {@code fluid} landing in the fluid at {@code at}. */
	static Outcome intoFluid(ServerLevel level, BlockPos at, FluidStack fluid, boolean simulate) {
		Fluid poured = FluidHelper.convertToStill(fluid.getFluid());
		FluidState there = level.getFluidState(at);
		if (there.getType().isSame(poured))
			return pool(level, at, fluid, simulate);
		BlockState reacted = reaction(level, at, there, poured);
		if (reacted != null) {
			if (!simulate) {
				level.setBlockAndUpdate(at, reacted);
				level.levelEvent(1501, at, 0);
			}
			return Outcome.REACTED;
		}
		if (there.is(FluidTags.WATER)) {
			boolean open = level.getBlockState(at).is(Blocks.WATER);
			MoltenMetal metal = MoltenMetal.of(fluid);
			if (metal != null && open)
				return sink(level, at, metal, simulate);
			if (FluidHeat.cryogenic(fluid) && open) {
				if (!simulate) {
					level.setBlockAndUpdate(at, Blocks.ICE.defaultBlockState());
					level.playSound(null, at, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, .6f, 1.6f);
				}
				return Outcome.FROZE;
			}
			if (!simulate && RemixConfig.get(RemixConfig.WATER_TINTS))
				WaterTints.deposit(level, at, fluid, fluid.getAmount() / 1000f);
			return Outcome.TINTED;
		}
		// on another liquid it lies on top
		BlockPos above = at.above();
		return place(level, above, fluid, simulate);
	}

	/**
	 * A bucket of {@code fluid} landing in a pool of it at {@code at}: a source wherever the pool has room, nearest
	 * first and down before sideways, so the pool grows outward and fills its holes. A small pool with no room rises,
	 * and a big body of the fluid, a lake or the sea, takes it in.
	 */
	static Outcome pool(ServerLevel level, BlockPos at, FluidStack fluid, boolean simulate) {
		Fluid poured = FluidHelper.convertToStill(fluid.getFluid());
		Deque<BlockPos> frontier = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		frontier.add(at);
		seen.add(at);
		int sources = 0;
		while (!frontier.isEmpty()) {
			BlockPos pos = frontier.poll();
			if (!level.isLoaded(pos))
				continue;
			FluidState there = level.getFluidState(pos);
			if (!there.isSource()) {
				// running fluid of its own is filled in; air at the pool's edge takes it where it runs down to
				if (!there.isEmpty())
					if (there.getType().isSame(poured) && roomFor(level, pos, poured))
						return place(level, pos, fluid, simulate);
					else
						continue;
				if (!roomFor(level, pos, poured))
					continue;
				BlockPos rest = settle(level, pos);
				if (rest == null)
					return Outcome.BLOCKED;
				// it only ever runs down from here, so this ends
				return level.getBlockState(rest).getBlock() instanceof LiquidBlock ? intoFluid(level, rest, fluid, simulate)
					: place(level, rest, fluid, simulate);
			}
			if (!there.getType().isSame(poured))
				continue;
			if (++sources > POOL)
				return Outcome.ABSORBED;
			for (Direction d : new Direction[] { Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST,
				Direction.WEST }) {
				BlockPos next = pos.relative(d);
				if (seen.add(next))
					frontier.add(next);
			}
		}
		// a small pool full to the top: it rises, into the layer of it above if it has risen already
		BlockPos above = at.above();
		FluidState up = level.isLoaded(above) ? level.getFluidState(above) : Fluids.EMPTY.defaultFluidState();
		if (up.isSource() && up.getType().isSame(poured))
			return pool(level, above, fluid, simulate);
		return place(level, above, fluid, simulate);
	}

	/** Molten metal into water sinks, setting as it goes, and comes to rest as rough metal on the bottom. */
	static Outcome sink(ServerLevel level, BlockPos at, MoltenMetal metal, boolean simulate) {
		BlockPos bottom = at;
		for (int i = 0; i < MAX_FALL; i++) {
			BlockPos below = bottom.below();
			if (!level.isLoaded(below) || !level.getBlockState(below).is(Blocks.WATER))
				break;
			bottom = below;
		}
		if (simulate)
			return Outcome.SET;
		level.setBlock(bottom, Blocks.AIR.defaultBlockState(), 3);
		Spills.setRough(level, bottom, metal, MoltenMetal.SOURCE, 8);
		level.playSound(null, at, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, .6f, 1.2f);
		level.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 6, .3, .1, .3, .02);
		return Outcome.SET;
	}

	/** What fluid poured into {@code there} makes, as Create's spills and the mods that listen for them say, or null. */
	@Nullable
	static BlockState reaction(Level level, BlockPos pos, FluidState there, Fluid poured) {
		PipeCollisionEvent.Spill event = new PipeCollisionEvent.Spill(level, pos, there.getType(), poured, null);
		MinecraftForge.EVENT_BUS.post(event);
		return event.getState();
	}

	/**
	 * What stands in a stream of {@code fluid} at {@code flow} mB a tick is shoved along it, and the fluid splashes on
	 * it as Create's open ends splash what is in front of them: water puts out fire, lava sets it alight, potions work
	 * on it. Molten metal burns, and liquid air chills.
	 */
	public static void wet(ServerLevel level, List<Path> paths, FluidStack fluid, double flow) {
		double shove = Math.min(.12, .06 * flow / 128);
		// a fountain's ways rise together: what stands over it is in all of them, and wetted once
		Set<Entity> wetted = new HashSet<>();
		for (Path path : paths) {
			List<Vec3> points = path.points();
			if (points.size() < 2)
				continue;
			AABB box = new AABB(points.get(0), points.get(0));
			for (Vec3 p : points)
				box = box.minmax(new AABB(p, p));
			for (Entity entity : level.getEntities((Entity) null, box.inflate(.3), e -> !e.isSpectator() && !e.noPhysics
				&& !(e instanceof GasCloud))) {
				if (wetted.contains(entity))
					continue;
				AABB body = entity.getBoundingBox().inflate(.15);
				Vec3 along = null;
				for (int i = 1; i < points.size() && along == null; i++) {
					Vec3 a = points.get(i - 1), b = points.get(i);
					if (body.contains(a) || body.clip(a, b).isPresent())
						along = b.subtract(a);
				}
				if (along == null)
					continue;
				wetted.add(entity);
				Vec3 push = along.normalize().scale(shove);
				entity.push(push.x, push.y * .5, push.z);
				entity.hurtMarked = true;
				splash(level, entity, fluid);
			}
		}
	}

	/**
	 * {@code fluid} splashing on {@code entity}: what Create's open ends do to what is in front of them (water puts out
	 * fire, lava sets it alight, potions, milk and tea work), and for this mod's fluids, anything Hot or hotter sets it
	 * alight and liquid air or nitrogen chills it.
	 */
	static void splash(ServerLevel level, Entity entity, FluidStack fluid) {
		OpenPipeEffectHandler handler = OpenPipeEffectHandler.REGISTRY.get(fluid.getFluid());
		if (handler != null)
			handler.apply(level, entity.getBoundingBox(), fluid.copy());
		else if (FluidHeat.of(fluid).isAtLeast(HeatLevel.HOT)) {
			if (!entity.fireImmune())
				entity.setSecondsOnFire(3);
		} else if (FluidHeat.cryogenic(fluid) && entity.canFreeze())
			entity.setTicksFrozen(Math.min(entity.getTicksRequiredToFreeze() + 40, entity.getTicksFrozen() + 6));
	}
}
