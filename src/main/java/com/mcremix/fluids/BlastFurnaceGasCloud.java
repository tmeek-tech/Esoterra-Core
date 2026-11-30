package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.McRemix;
import com.mcremix.registry.ModEntities;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Blast furnace gas let loose (0.53.0): mostly nitrogen, with a quarter carbon monoxide, about as heavy as air, so it
 * hangs where it was let go as a faint grey haze, {@link #TICKS_PER_BUCKET} ticks a bucket. The carbon monoxide
 * poisons what breathes it, a damage a second and slowness as it starves the blood of air, and the gas burns: at a
 * flame it flashes, as fuel gas does.
 */
public class BlastFurnaceGasCloud extends FlammableGasCloud {
	public static final ResourceKey<DamageType> BLAST_FURNACE_GAS = ResourceKey.create(Registries.DAMAGE_TYPE,
		McRemix.asResource("blast_furnace_gas"));
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.72f, 0.71f, 0.69f), 1.2f);
	/** How long a bucket's worth hangs about: fifteen seconds. */
	public static final int TICKS_PER_BUCKET = 300;
	/** A damage a second. */
	static final float DAMAGE = 1;

	public BlastFurnaceGasCloud(EntityType<? extends BlastFurnaceGasCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of blast furnace gas let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.BLAST_FURNACE_GAS_CLOUD.get());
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

	@Override
	protected void breathed(float radius) {
		DamageSource source = new DamageSource(
			level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLAST_FURNACE_GAS));
		for (LivingEntity e : breathing(radius)) {
			e.hurt(source, DAMAGE);
			e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0, false, true));
		}
	}
}
