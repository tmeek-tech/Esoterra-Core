package com.mcremix.rocket;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The view from behind a rocket (0.59.1), for whoever sits in one: the whole rocket in frame. Minecraft puts that view
 * (F5) 4 blocks behind the rider's eyes, or nearer if a block is in the way: in a rocket's nose that's its own cabin on
 * the pad, and in flight a few blocks off its side, with most of it out of frame. Here the view swings round the
 * rocket's middle instead, as far out as it takes for all of it to fit, passing through the rocket and its pad and
 * stopping short of anything else in the way, as Minecraft's does. The client eases it in as each spent stage drops
 * away ({@code com.mcremix.client.RocketCamera}).
 */
public final class RocketView {
	/** Room round the rocket: the ball round it fills 1/MARGIN of the view, the narrower way. */
	public static final double MARGIN = 1.15;
	/** How far out of the rocket and its pad the view has to be: any nearer, Minecraft's own view is left as it is. */
	public static final double CLEAR = 0.25;
	/** How far apart round the line the rays looking for what's in the way are, as Minecraft's own (a tenth). */
	static final double SPREAD = 0.1;

	private RocketView() {}

	/**
	 * What there is to frame: where the rocket stands (its lowest north-west corner, between ticks as it's drawn), the
	 * box round its blocks, and that box with its pad under it, which the view passes through.
	 */
	public record Frame(Vec3 base, AABB box, AABB through) {
		public Vec3 middle() {
			return box.getCenter();
		}

		/** The radius of the ball round its box. */
		public double radius() {
			return 0.5 * Math.sqrt(box.getXsize() * box.getXsize() + box.getYsize() * box.getYsize()
				+ box.getZsize() * box.getZsize());
		}
	}

	/** The rocket {@code rider} sits in, as drawn {@code partialTick} into the tick: none if they're in none. */
	@Nullable
	public static Frame of(BlockGetter level, Entity rider, float partialTick) {
		Entity vehicle = rider.getVehicle();
		if (vehicle instanceof RocketEntity rocket)
			return of(rocket, partialTick);
		if (vehicle instanceof RocketSeat seat)
			return of(level, seat.blockPosition());
		return null;
	}

	/** A rocket in flight, as drawn {@code partialTick} into the tick, without the stages it has dropped. */
	@Nullable
	public static Frame of(RocketEntity rocket, float partialTick) {
		if (rocket.spent() || rocket.getContraption() == null || rocket.getContraption().bounds == null)
			return null;
		Vec3 base = new Vec3(Mth.lerp(partialTick, rocket.xOld, rocket.getX()),
			Mth.lerp(partialTick, rocket.yOld, rocket.getY()), Mth.lerp(partialTick, rocket.zOld, rocket.getZ()));
		AABB box = rocket.getContraption().bounds.move(base);
		return new Frame(base, box, box);
	}

	/** A rocket standing as blocks, found from any part of it ({@code pos}): its pad too, if it has one. */
	@Nullable
	public static Frame of(BlockGetter level, BlockPos pos) {
		RocketStack stack = RocketStack.of(level, pos);
		RocketStack.Section bottom = stack.bottom(), top = stack.top();
		if (bottom == null || top == null)
			return null;
		BlockPos corner = bottom.origin();
		AABB box = new AABB(corner.getX(), corner.getY(), corner.getZ(), corner.getX() + 3, top.top(), corner.getZ() + 3);
		AABB through = stack.pad == null ? box : box.setMinY(stack.pad.origin().getY());
		return new Frame(Vec3.atLowerCornerOf(corner), box, through);
	}

	/**
	 * How far from its middle the whole of it fits a view {@code fov} degrees high and {@code aspect} times as wide as
	 * it is high, from any side.
	 */
	public static double distance(Frame frame, double fov, double aspect) {
		double high = Math.toRadians(fov) / 2;
		double wide = Math.atan(Math.tan(high) * aspect);
		return MARGIN * frame.radius() / Math.sin(Math.min(high, wide));
	}

	/**
	 * Where the view goes, {@code distance} from {@code pivot} along {@code back} (a unit vector, the way the view looks
	 * reversed), out through the rocket and its pad and short of anything else in the way: none if something stands
	 * within {@link #CLEAR} of them that way, which leaves Minecraft's own view.
	 */
	@Nullable
	public static Vec3 place(BlockGetter level, Entity viewer, Frame frame, Vec3 pivot, Vec3 back, double distance) {
		double from = (frame.through().contains(pivot) ? exit(frame.through(), pivot, back) : 0) + CLEAR;
		if (from >= distance)
			return null;
		double far = distance;
		// eight rays round the line, as Minecraft's own view looks, so the near edge of the view stays out of walls
		for (int i = 0; i < 8; i++) {
			Vec3 off = new Vec3(((i & 1) * 2 - 1) * SPREAD, ((i >> 1 & 1) * 2 - 1) * SPREAD,
				((i >> 2 & 1) * 2 - 1) * SPREAD);
			Vec3 start = pivot.add(back.scale(from)).add(off);
			HitResult hit = level.clip(new ClipContext(start, pivot.add(back.scale(distance)).add(off),
				ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer));
			if (hit.getType() != HitResult.Type.MISS)
				far = Math.min(far, from + hit.getLocation().subtract(start).dot(back));
		}
		// a ray starting inside something stops where it starts: there's no room there
		if (far < from + SPREAD)
			return null;
		return pivot.add(back.scale(far));
	}

	/** How far {@code from}, inside {@code box}, goes along {@code dir} (a unit vector) to leave it. */
	public static double exit(AABB box, Vec3 from, Vec3 dir) {
		double t = Double.MAX_VALUE;
		t = Math.min(t, leave(from.x, dir.x, box.minX, box.maxX));
		t = Math.min(t, leave(from.y, dir.y, box.minY, box.maxY));
		t = Math.min(t, leave(from.z, dir.z, box.minZ, box.maxZ));
		return t == Double.MAX_VALUE ? 0 : Math.max(0, t);
	}

	private static double leave(double at, double step, double min, double max) {
		if (step > 1e-9)
			return (max - at) / step;
		if (step < -1e-9)
			return (min - at) / step;
		return Double.MAX_VALUE;
	}
}
