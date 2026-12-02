package com.mcremix.ponder;

import org.jetbrains.annotations.Nullable;

import com.mcremix.client.RocketClient;

import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A rocket's flame and smoke in a Ponder scene (0.89.0, Taran: "the real particle effects for rockets"): the very
 * particles a launch makes in the world, made by the same code ({@link RocketClient}), tick by tick, from a bell that
 * moves with its section of the scene. Ponder moves a section by drawing it elsewhere, its blocks staying where they
 * stood, so looking down from the bell, as the world does to find what the exhaust hits, would find the rocket's own
 * blocks: here the scene says what is under it.
 */
final class Plume {
	/** The world lays its smoke trail this far under the bell (RocketClient.trail). */
	private static final double TRAIL_DROP = 2.5;

	private Plume() {}

	/** What an emitter does each tick of its run, {@code age} ticks into it. */
	@FunctionalInterface
	interface Tick {
		void run(PonderLevel world, int age);
	}

	/**
	 * Runs {@code tick} each tick for {@code ticks}, counting from its first: again from 0 when the scene is replayed or
	 * skipped back into, as one emitter serves every play of the scene.
	 */
	static void emit(SceneBuilder scene, Vec3 at, int ticks, Tick tick) {
		scene.effects().emitParticles(at, new ParticleEmitter() {
			private int start, last = Integer.MIN_VALUE;

			@Override
			public void create(PonderLevel world, double x, double y, double z) {
				int now = world.scene.getCurrentTime();
				if (now != last + 1)
					start = now;
				last = now;
				tick.run(world, now - start);
			}
		}, 1, ticks);
	}

	/** Where {@code section} is drawn now, from where the scene stands it. */
	static Vec3 offset(PonderLevel world, @Nullable ElementLink<WorldSectionElement> section) {
		if (section == null)
			return Vec3.ZERO;
		WorldSectionElement element = world.scene.resolve(section);
		return element == null ? Vec3.ZERO : element.getAnimatedOffset();
	}

	/**
	 * The engine lit on the pad before lift-off, its bell's mouth at {@code mouth}: from a third of full power, spooling
	 * up over {@code ticks}, as a rocket counting down from three does, the pad's vents billowing as it does.
	 */
	static void ignite(SceneBuilder scene, Vec3 mouth, int ticks) {
		emit(scene, mouth, ticks, (world, age) -> RocketClient.plume(world, mouth, 0.3 + 0.7 * age / ticks, true));
	}

	/**
	 * An engine burning at {@code throttle} for {@code ticks}, its bell's mouth at {@code mouth} where the scene stands
	 * it, flying with {@code section}: the flame out of the bell and the long tongues of it under, in air smoke laid along
	 * the way it went, and what the exhaust hits: {@code ground}, the block under the bell where the scene stands it (a
	 * launch pad's or the floor's), or nothing, if it's high up.
	 */
	static void fly(SceneBuilder scene, ElementLink<WorldSectionElement> section, Vec3 mouth, @Nullable BlockPos ground,
		double throttle, boolean air, int ticks) {
		Vec3[] last = new Vec3[1];
		emit(scene, mouth, ticks, (world, age) -> {
			Vec3 at = mouth.add(offset(world, section));
			if (age == 0)
				last[0] = null;
			RocketClient.exhaust(world, at, throttle, air);
			if (ground != null) {
				int down = Mth.floor(at.y - 0.5) - ground.getY();
				if (down >= 0 && down < 24)
					RocketClient.hit(world, at, ground, world.getBlockState(ground), down, throttle, air);
			}
			// laid only as it moves (held still in the frame, it is still flying, its trail streaming away under it), and
			// only once it is clear of the ground: Ponder's floor floats, with nothing under it to hide smoke under it
			double floor = ground == null ? Double.NEGATIVE_INFINITY : ground.getY() + 1;
			if (air && last[0] != null && !at.equals(last[0]) && at.y - TRAIL_DROP > floor + 1)
				RocketClient.trail(world, last[0], at, throttle);
			RocketClient.tongues(world, at, throttle);
			last[0] = at;
		});
	}

	/**
	 * A spent stage falling away with {@code section}, its lowest corner at {@code corner} where the scene stands it,
	 * trailing vapour from what is left in its tanks for {@code ticks}.
	 */
	static void spent(SceneBuilder scene, ElementLink<WorldSectionElement> section, Vec3 corner, int ticks) {
		emit(scene, corner, ticks, (world, age) -> {
			if (age % 2 == 0)
				RocketClient.vapour(world, corner.add(offset(world, section)));
		});
	}

	/** A fuelled hydrogen tank, its lowest corner at {@code origin}, letting off what boils away, for {@code ticks}. */
	static void boilOff(SceneBuilder scene, BlockPos origin, int ticks) {
		emit(scene, Vec3.atLowerCornerOf(origin), ticks, (world, age) -> {
			if (world.random.nextInt(12) == 0)
				RocketClient.valve(world, origin);
		});
	}

	/**
	 * {@code count} of {@code options} at once round {@code at}, as the server sends them: each placed and thrown at
	 * random, {@code spread} and {@code speed} the spread of each.
	 */
	static void burst(SceneBuilder scene, ParticleOptions options, Vec3 at, int count, Vec3 spread, double speed) {
		emit(scene, at, 1, (world, age) -> {
			RandomSource random = world.random;
			for (int i = 0; i < count; i++)
				world.addParticle(options, at.x + random.nextGaussian() * spread.x, at.y + random.nextGaussian() * spread.y,
					at.z + random.nextGaussian() * spread.z, random.nextGaussian() * speed, random.nextGaussian() * speed,
					random.nextGaussian() * speed);
		});
	}
}
