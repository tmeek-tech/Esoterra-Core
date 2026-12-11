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
 * Ethylene oxide let loose (0.128.0): half again as heavy as air, so it sinks round where it came out, a faint haze
 * with a sweetish smell, {@link #TICKS_PER_BUCKET} ticks a bucket. Whatever breathes it is sickened and weakened, and
 * at a flame it flashes, as ethylene does.
 */
public class EthyleneOxideCloud extends FlammableGasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.94f, 0.94f, 0.9f), 1f);
	/** How long a bucket's worth hangs about: fifteen seconds. */
	public static final int TICKS_PER_BUCKET = 300;

	public EthyleneOxideCloud(EntityType<? extends EthyleneOxideCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of ethylene oxide let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.ETHYLENE_OXIDE_CLOUD.get());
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
	protected void breathed(float radius) {
		for (LivingEntity e : breathing(radius)) {
			e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, true));
		}
	}
}
