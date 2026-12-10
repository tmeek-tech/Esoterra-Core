package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.McRemix;
import com.mcremix.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Bromine vapour let loose (0.123.0, the element goal's third stage; card 33's pick): what spilt bromine fumes off
 * ({@link BromineBlock}). A red-brown cloud over five times as heavy as air, so it rolls low and lingers; once a second it
 * hurts anything inside that breathes, as chlorine does, and kills the plants under it ({@link ChlorineCloud#killPlant}).
 * Bromine is named for it: Greek bromos, stench.
 */
public class BromineCloud extends GasCloud {
	public static final ResourceKey<DamageType> BROMINE = ResourceKey.create(Registries.DAMAGE_TYPE,
		McRemix.asResource("bromine"));
	/** The red-brown haze it is drawn with, also used by the Ponder scenes. */
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.72f, 0.3f, 0.16f), 2.2f);
	/** How long a bucket's worth lingers: half a minute, as chlorine's. */
	public static final int TICKS_PER_BUCKET = 600;
	/** Two damage a second, a heart, as chlorine. */
	static final float DAMAGE = 2;

	public BromineCloud(EntityType<? extends BromineCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of bromine vapour let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.BROMINE_CLOUD.get());
	}

	/** {@code amount} mB more of bromine vapour at {@code at}, joining a cloud close by; none starts for it. */
	public static void thicken(ServerLevel level, Vec3 at, int amount) {
		thicken(level, at, amount, ModEntities.BROMINE_CLOUD.get());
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
		DamageSource source = new DamageSource(
			level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BROMINE));
		for (LivingEntity e : breathing(radius))
			e.hurt(source, DAMAGE);
		for (BlockPos pos : under(radius))
			ChlorineCloud.killPlant(level(), pos);
	}
}
