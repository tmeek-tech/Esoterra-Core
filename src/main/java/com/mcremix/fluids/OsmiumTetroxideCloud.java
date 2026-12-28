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
 * Osmium tetroxide let loose (0.126.0, the element goal's fifth stage, card 47's pick): what comes out of the chimney of
 * a Furnace roasting a meteorite's residue with no room in its tank (0.160.0), or a pipe or basin lets go. A faintly
 * yellow vapour nine times as heavy as air, so it sinks round where it came out and lingers; its reek is the warning.
 * Its vapour clouds the eye's surface, so the world seems to swim in halos and then goes dark: whatever breathes it is
 * blinded a while and hurt a little. Real exposure clears in days; here, in seconds once out of it.
 */
public class OsmiumTetroxideCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.93f, 0.91f, 0.72f), 1.4f);
	/**
	 * How long a bucket's worth would linger: two minutes, so that the 25 mB one residue gives off hangs three seconds
	 * (0.160.0; at the twenty seconds a bucket it had, half a second, too short to blind anyone).
	 */
	public static final int TICKS_PER_BUCKET = 2400;
	/** How long it blinds for, refreshed while it's breathed: eight seconds. */
	public static final int BLIND_TICKS = 160;

	public OsmiumTetroxideCloud(EntityType<? extends OsmiumTetroxideCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of osmium tetroxide let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.OSMIUM_TETROXIDE_CLOUD.get());
	}

	@Override
	protected int ticksPerBucket() {
		return TICKS_PER_BUCKET;
	}

	@Override
	float radiusFor(int life) {
		return strong(life / (float) TICKS_PER_BUCKET);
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
			e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, true));
			e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0, false, true));
		}
	}
}
