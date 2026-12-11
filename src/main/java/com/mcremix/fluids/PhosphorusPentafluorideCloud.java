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
 * Phosphorus pentafluoride let loose (0.128.0): four times as heavy as air, so it sinks, and it fumes white as the
 * damp in the air breaks it down into hydrogen fluoride, which poisons and weakens whatever breathes it.
 */
public class PhosphorusPentafluorideCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.96f, 0.96f, 0.95f), 1.5f);
	/** How long a bucket's worth hangs about: fifteen seconds, as the damp breaks it down. */
	public static final int TICKS_PER_BUCKET = 300;

	public PhosphorusPentafluorideCloud(EntityType<? extends PhosphorusPentafluorideCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of the gas let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.PHOSPHORUS_PENTAFLUORIDE_CLOUD.get());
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
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, true));
		}
	}
}
