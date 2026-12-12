package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.radiation.Radiation;
import com.mcremix.registry.ModEntities;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Radon let loose (0.131.0) out of a vat or a pipe. It can't be seen or smelled, and only a Radiation Counter finds it.
 * Seven and a half times heavier than air, it sinks to the floor and gathers there, a bucket's worth lingering twenty
 * minutes. Breathing it gives a dose, a little for each bucket in the cloud ({@link Radiation#inhale}). The radon in
 * the air of caves by uranium ore is no cloud but the ore's own ({@link Radiation#RADON}).
 */
public class RadonCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.95f, 0.93f, 0.93f), 0.5f);
	/** How long a bucket's worth lingers in still air: twenty minutes. */
	public static final int TICKS_PER_BUCKET = 24000;
	/** The dose a second breathing a bucket's worth gives. */
	public static final double DOSE_PER_BUCKET = 0.015;

	public RadonCloud(EntityType<? extends RadonCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of radon let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.RADON_CLOUD.get());
	}

	@Override
	protected int ticksPerBucket() {
		return TICKS_PER_BUCKET;
	}

	@Override
	protected boolean sinks() {
		return true;
	}

	@Override
	protected ParticleOptions haze() {
		return HAZE;
	}

	/** Never seen. */
	@Override
	protected boolean shows(float radius) {
		return false;
	}

	/** How many buckets' worth it holds now. */
	public double buckets() {
		return life() / (double) TICKS_PER_BUCKET;
	}

	/** The dose a second the radon clouds about {@code at} give there: a placed Radiation Counter hears them. */
	public static double around(ServerLevel level, Vec3 at) {
		double dose = 0;
		for (RadonCloud cloud : level.getEntities(ModEntities.RADON_CLOUD.get(), new AABB(at, at).inflate(16),
			c -> c.isAlive())) {
			float r = cloud.radius();
			double dx = at.x - cloud.getX(), dz = at.z - cloud.getZ();
			if (dx * dx + dz * dz <= r * r && at.y >= cloud.getY() - 0.5 && at.y < cloud.getY() + HEIGHT)
				dose += cloud.buckets() * DOSE_PER_BUCKET;
		}
		return dose;
	}

	@Override
	protected void act(float radius) {
		double dose = buckets() * DOSE_PER_BUCKET;
		for (LivingEntity e : breathing(radius))
			if (e instanceof Player player)
				Radiation.inhale(player, dose);
	}
}
