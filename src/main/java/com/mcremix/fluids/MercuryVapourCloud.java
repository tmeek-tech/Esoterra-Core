package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.registry.ModEntities;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Mercury vapour let loose (0.121.0, the element goal's first stage): what roasting cinnabar gives off that the
 * Furnace's tank has no room for, or that leaks from a line. Real mercury vapour can't be seen; here it is a faint
 * silver shimmer, so a player can see what they are breathing. Seven times heavier than air, it sinks and lingers a
 * minute a bucket, and whatever breathes it is poisoned and sick, as the miners and hatters who breathed it were.
 * Plants don't mind it.
 */
public class MercuryVapourCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.82f, 0.85f, 0.88f), 0.8f);
	/** How long a bucket's worth lingers: a minute. */
	public static final int TICKS_PER_BUCKET = 1200;

	public MercuryVapourCloud(EntityType<? extends MercuryVapourCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of mercury vapour let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.MERCURY_VAPOUR_CLOUD.get());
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

	@Override
	protected void act(float radius) {
		for (LivingEntity e : breathing(radius)) {
			e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, true));
		}
	}
}
