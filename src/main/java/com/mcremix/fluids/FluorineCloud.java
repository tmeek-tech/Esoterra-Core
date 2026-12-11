package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Fluorine let loose (0.127.0): a pale yellow gas, the most reactive element there is. Whatever breathes it is burnt,
 * inside and out, and catches fire; and wood, wool, leaves or anything else that burns under it bursts into flame, as
 * fluorine sets even damp wood and glass wool alight. It is about as heavy as air, so it spreads rather than sinks.
 */
public class FluorineCloud extends GasCloud {
	public static final DustParticleOptions HAZE = new DustParticleOptions(new Vector3f(0.95f, 0.93f, 0.62f), 1.2f);
	/** How long a bucket's worth lingers: ten seconds, as it reacts with whatever it meets. */
	public static final int TICKS_PER_BUCKET = 200;
	/** At most this many blocks catch fire each second. */
	public static final int FIRES_PER_SECOND = 3;

	public FluorineCloud(EntityType<? extends FluorineCloud> type, Level level) {
		super(type, level);
	}

	/** {@code amount} mB of fluorine let loose at {@code at}: it feeds a cloud already there, or starts one. */
	public static void release(ServerLevel level, Vec3 at, int amount) {
		release(level, at, amount, ModEntities.FLUORINE_CLOUD.get());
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
	protected void act(float radius) {
		Level level = level();
		for (LivingEntity e : breathing(radius)) {
			e.hurt(level.damageSources().inFire(), 3);
			e.setSecondsOnFire(3);
		}
		int lit = 0;
		for (BlockPos pos : under(radius)) {
			if (lit >= FIRES_PER_SECOND)
				break;
			if (random.nextInt(4) != 0 || !level.isEmptyBlock(pos))
				continue;
			BlockPos below = pos.below();
			BlockState floor = level.getBlockState(below);
			if (!floor.isFlammable(level, below, Direction.UP))
				continue;
			level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
			level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6f, 1.4f);
			lit++;
		}
	}
}
