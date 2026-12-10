package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.registry.ModEntities;

import net.minecraft.core.BlockPos;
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
 * White arsenic fumes let loose (0.121.0, the element goal's first stage): what roasting arsenopyrite gives off that
 * the Furnace's tank has no room for. A heavy white smoke that sinks round the Furnace and lingers half a minute a
 * bucket; whatever breathes it is poisoned, and the plants under it die ({@link ChlorineCloud#killPlant}), as round the
 * old arsenic works, whose smoke left the land about them bare.
 */
public class ArsenicFumeCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.95f, 0.94f, 0.9f), 1.6f);
	/** How long a bucket's worth lingers: half a minute. */
	public static final int TICKS_PER_BUCKET = 600;

	public ArsenicFumeCloud(EntityType<? extends ArsenicFumeCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of arsenic fumes let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.ARSENIC_FUME_CLOUD.get());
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
		for (LivingEntity e : breathing(radius))
			e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1, false, true));
		for (BlockPos pos : under(radius))
			ChlorineCloud.killPlant(level(), pos);
	}
}
