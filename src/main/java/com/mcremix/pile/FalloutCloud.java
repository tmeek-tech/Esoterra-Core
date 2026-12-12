package com.mcremix.pile;

import org.joml.Vector3f;

import com.mcremix.fluids.GasCloud;
import com.mcremix.radiation.Radiation;
import com.mcremix.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The smoke of a pile on fire (0.132.0, card 107's pick): burning uranium and graphite, thick with the fission products
 * the fire lets loose, pouring out of a burning line's open ends. Hotter than the air, it rises a dozen blocks or until
 * something stops it, and drifts downwind as it thins, as Windscale's plume did over the Cumbrian fields in October 1957.
 * Breathing it gives a dose, more for each bucket in the cloud ({@link Radiation#inhale}), and a Radiation Counter hears
 * it ({@link #around}).
 */
public class FalloutCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.30f, 0.30f, 0.29f), 1.6f);
	/** How long a bucket's worth lingers: five minutes. */
	public static final int TICKS_PER_BUCKET = 6000;
	/** The dose a second breathing a bucket's worth gives. */
	public static final double DOSE_PER_BUCKET = 0.4;
	/** How high it rises over where it was let loose, and how fast it climbs and drifts, blocks a tick. */
	public static final double RISES = 12, CLIMB = 0.04, DRIFT = 0.012;

	private double from = Double.NaN;
	private float windX, windZ;

	public FalloutCloud(EntityType<? extends FalloutCloud> type, Level level) {
		super(type, level);
		double angle = level.random.nextDouble() * Math.PI * 2;
		windX = (float) Math.cos(angle);
		windZ = (float) Math.sin(angle);
	}

	/** {@code amount} mB of the smoke let loose at {@code at}: it feeds a cloud of it already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.FALLOUT_CLOUD.get());
	}

	@Override
	protected int ticksPerBucket() {
		return TICKS_PER_BUCKET;
	}

	/** It rises instead ({@link #tick}). */
	@Override
	protected boolean sinks() {
		return false;
	}

	@Override
	protected ParticleOptions haze() {
		return HAZE;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide || !isAlive())
			return;
		if (Double.isNaN(from))
			from = getY();
		BlockPos above = BlockPos.containing(getX(), getY() + 2.1, getZ());
		boolean open = level().getBlockState(above).getCollisionShape(level(), above).isEmpty();
		double dy = open && getY() < from + RISES ? CLIMB : 0;
		// smoke doesn't drift through walls: meeting one, the wind turns it along it
		double x = getX() + windX * DRIFT, z = getZ() + windZ * DRIFT;
		BlockPos ahead = BlockPos.containing(x, getY() + 0.5, z);
		if (!level().getBlockState(ahead).getCollisionShape(level(), ahead).isEmpty()) {
			float turned = windX;
			windX = -windZ;
			windZ = turned;
			x = getX();
			z = getZ();
		}
		setPos(x, getY() + dy, z);
	}

	/** How many buckets' worth it holds now. */
	public double buckets() {
		return life() / (double) TICKS_PER_BUCKET;
	}

	/** The dose a second the clouds of it about {@code at} give there: a placed Radiation Counter hears them. */
	public static double around(ServerLevel level, Vec3 at) {
		double dose = 0;
		for (FalloutCloud cloud : level.getEntities(ModEntities.FALLOUT_CLOUD.get(), new AABB(at, at).inflate(16),
			c -> c.isAlive())) {
			float r = cloud.radius();
			double dx = at.x - cloud.getX(), dz = at.z - cloud.getZ();
			if (dx * dx + dz * dz <= r * r && at.y >= cloud.getY() - 0.5 && at.y < cloud.getY() + 2)
				dose += cloud.buckets() * DOSE_PER_BUCKET;
		}
		return dose;
	}

	@Override
	protected void act(float radius) {
		double dose = buckets() * DOSE_PER_BUCKET;
		for (LivingEntity e : breathing(radius))
			if (e instanceof Player player)
				Radiation.inhale(player, dose);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		from = tag.contains("From") ? tag.getDouble("From") : Double.NaN;
		if (tag.contains("WindX")) {
			windX = tag.getFloat("WindX");
			windZ = tag.getFloat("WindZ");
		}
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		if (!Double.isNaN(from))
			tag.putDouble("From", from);
		tag.putFloat("WindX", windX);
		tag.putFloat("WindZ", windZ);
	}
}
