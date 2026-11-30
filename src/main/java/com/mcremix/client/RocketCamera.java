package com.mcremix.client;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mcremix.rocket.RocketView;
import com.mojang.blaze3d.platform.Window;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * The view from behind a rocket (0.62.1), for whoever sits in one ({@link RocketView}): it swings round the rocket's
 * middle, far enough out for the whole of it to fit the screen, and as each spent stage drops away it eases in and up
 * over about a second rather than jumping. Put in place by {@code CameraMixin}, after Minecraft's own.
 */
public final class RocketCamera {
	/** How quickly the view follows the rocket's size: two thirds of the way in this long, most of it in a second. */
	static final double EASE_MS = 350;
	/** Out of a rocket's view this long, it's framed afresh rather than eased from where it was. */
	static final long STALE_MS = 1000;

	/** The middle the view swings round, from where the rocket stands, and how far out it is: as last shown. */
	private static Vec3 shownMiddle;
	private static double shownDistance;
	private static long shownAt;

	private RocketCamera() {}

	/**
	 * Where the camera goes for {@code viewer}, looking along {@code look} from behind them: none if they're not in a
	 * rocket, or if there's no room round it that way, which leaves Minecraft's own view.
	 */
	@Nullable
	public static Vec3 place(BlockGetter level, Entity viewer, Vector3f look, float partialTick) {
		RocketView.Frame frame = RocketView.of(level, viewer, partialTick);
		if (frame == null)
			return null;
		Minecraft mc = Minecraft.getInstance();
		Window window = mc.getWindow();
		double aspect = window.getWidth() / (double) Math.max(1, window.getHeight());
		double distance = RocketView.distance(frame, mc.options.fov().get(), aspect);
		Vec3 middle = frame.middle().subtract(frame.base());
		long now = Util.getMillis();
		if (shownMiddle == null || now - shownAt > STALE_MS) {
			shownMiddle = middle;
			shownDistance = distance;
		} else {
			double k = 1 - Math.exp(-(now - shownAt) / EASE_MS);
			shownMiddle = shownMiddle.lerp(middle, k);
			shownDistance += (distance - shownDistance) * k;
		}
		shownAt = now;
		Vec3 back = new Vec3(-look.x(), -look.y(), -look.z());
		return RocketView.place(level, viewer, frame, frame.base().add(shownMiddle), back, shownDistance);
	}
}
