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
 * Selenium dioxide let loose (0.124.0, the element goal's fourth stage): what firing acid sludge gives off that the
 * Furnace's tank has no room for, or that a basin lets go. A yellow-green vapour four times as heavy as air, so it
 * sinks round where it came out and lingers twenty seconds a bucket; whatever breathes it is poisoned and sickened, as
 * the stench of it warns.
 */
public class SeleniumDioxideCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.84f, 0.87f, 0.6f), 1.6f);
	/** How long a bucket's worth lingers: twenty seconds. */
	public static final int TICKS_PER_BUCKET = 400;

	public SeleniumDioxideCloud(EntityType<? extends SeleniumDioxideCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of selenium dioxide let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.SELENIUM_DIOXIDE_CLOUD.get());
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
			e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, true));
		}
	}
}
