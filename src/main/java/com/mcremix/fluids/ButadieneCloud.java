package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.registry.ModEntities;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Butadiene let loose (0.71.0): twice as heavy as air, so it sinks and pools in low places as the faintest warm haze,
 * {@link #TICKS_PER_BUCKET} ticks a bucket. It does nothing to what breathes it, but it burns: at a flame it flashes,
 * as fuel gas does.
 */
public class ButadieneCloud extends FlammableGasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.93f, 0.91f, 0.86f), 1f);
	/** How long a bucket's worth hangs about: fifteen seconds. */
	public static final int TICKS_PER_BUCKET = 300;

	public ButadieneCloud(EntityType<? extends ButadieneCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of butadiene let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.BUTADIENE_CLOUD.get());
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
}
