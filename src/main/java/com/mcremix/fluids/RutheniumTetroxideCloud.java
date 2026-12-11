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
 * Ruthenium tetroxide let loose (0.126.0, the element goal's fifth stage): the golden vapour that comes off the fused
 * black residue with osmium's. Six times as heavy as air, it sinks, and stings what breathes it, weakening it and turning
 * its stomach; it doesn't last, breaking down on what it meets into black ruthenium oxide, which its haze darkens with.
 */
public class RutheniumTetroxideCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.9f, 0.72f, 0.34f), 1.3f);
	/** Its oxide as it breaks down: a dark brown-grey speck. */
	public static final DustParticleOptions OXIDE = new DustParticleOptions(new Vector3f(0.3f, 0.28f, 0.27f), 0.8f);
	/** How long a bucket's worth lingers: ten seconds, as it breaks down. */
	public static final int TICKS_PER_BUCKET = 200;

	public RutheniumTetroxideCloud(EntityType<? extends RutheniumTetroxideCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of ruthenium tetroxide let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.RUTHENIUM_TETROXIDE_CLOUD.get());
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
		return tickCount % 3 == 0 ? OXIDE : HAZE;
	}

	@Override
	protected void act(float radius) {
		for (LivingEntity e : breathing(radius)) {
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, true));
		}
	}
}
