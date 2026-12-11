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
 * Carbon monoxide let loose (0.127.0, the element goal's sixth stage): what a Steel Furnace's or a vat's pipes don't
 * take away. A gas with no colour and no smell, as heavy as air, so nothing shows where it is: whatever breathes it
 * slows and weakens as the gas takes the place of the oxygen in its blood, and is poisoned if it stays.
 */
public class CarbonMonoxideCloud extends GasCloud {
	/** Never drawn ({@link #shows}): it has no colour. */
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.93f, 0.93f, 0.94f), 1f);
	/** How long a bucket's worth lingers: fifteen seconds, as carbon dioxide's. */
	public static final int TICKS_PER_BUCKET = 300;

	public CarbonMonoxideCloud(EntityType<? extends CarbonMonoxideCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of carbon monoxide let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.CARBON_MONOXIDE_CLOUD.get());
	}

	@Override
	protected int ticksPerBucket() {
		return TICKS_PER_BUCKET;
	}

	@Override
	protected boolean sinks() {
		return false;
	}

	@Override
	protected ParticleOptions haze() {
		return HAZE;
	}

	/** Nothing to see: the danger of it is that it gives no warning. */
	@Override
	protected boolean shows(float radius) {
		return false;
	}

	@Override
	protected void act(float radius) {
		for (LivingEntity e : breathing(radius)) {
			e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0, false, true));
		}
	}
}
