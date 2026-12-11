package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.McRemix;
import com.mcremix.registry.ModEntities;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nickel carbonyl let loose (0.127.0, card 54's pick): a vapour six times as heavy as air, so it sinks and lingers,
 * showing only as the faintest haze low down. Its harm comes slowly, as the real gas's does a day or two after: at
 * first it only tires what breathes it, then, {@link #DELAY_TICKS} after the last breath of it, a long Wither sets in,
 * longer for every second it was breathed ({@link #withers}).
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class NickelCarbonylCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.86f, 0.85f, 0.80f), 0.8f);
	/** How long a bucket's worth lingers: thirty seconds, as heavy vapours do. */
	public static final int TICKS_PER_BUCKET = 600;
	/** How long after the last breath of it the Wither sets in: twenty seconds. */
	public static final int DELAY_TICKS = 400;
	/** Ticks of Wither for every second it was breathed: fifteen seconds of it. */
	public static final int WITHER_PER_SECOND = 300;
	/** The most Wither it builds up to: three minutes. */
	public static final int MOST_WITHER = 3600;
	/** Where a creature that breathed it keeps what it breathed, in its own saved data. */
	static final String DOSE = McRemix.ID + ":carbonyl_dose", WAIT = McRemix.ID + ":carbonyl_wait";

	public NickelCarbonylCloud(EntityType<? extends NickelCarbonylCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of nickel carbonyl let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.NICKEL_CARBONYL_CLOUD.get());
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

	/** A breath of it once a second: a little tiredness now, and the Wither to come. */
	@Override
	protected void act(float radius) {
		for (LivingEntity e : breathing(radius))
			breathe(e);
	}

	/** {@code e} breathes nickel carbonyl for a second. */
	public static void breathe(LivingEntity e) {
		e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true));
		CompoundTag data = e.getPersistentData();
		data.putInt(DOSE, Math.min(MOST_WITHER, data.getInt(DOSE) + WITHER_PER_SECOND));
		data.putInt(WAIT, DELAY_TICKS);
	}

	/** The Wither a creature has coming, in ticks; 0 if none. */
	public static int dose(LivingEntity e) {
		return e.getPersistentData().getInt(DOSE);
	}

	/** Once the wait after the last breath is over, the Wither it has coming sets in. */
	@SubscribeEvent
	public static void withers(LivingEvent.LivingTickEvent event) {
		LivingEntity e = event.getEntity();
		if (e.level().isClientSide)
			return;
		CompoundTag data = e.getPersistentData();
		if (!data.contains(DOSE))
			return;
		int wait = data.getInt(WAIT) - 1;
		if (wait > 0) {
			data.putInt(WAIT, wait);
			return;
		}
		int dose = data.getInt(DOSE);
		data.remove(DOSE);
		data.remove(WAIT);
		if (dose > 0)
			e.addEffect(new MobEffectInstance(MobEffects.WITHER, dose, 0, false, true));
	}
}
