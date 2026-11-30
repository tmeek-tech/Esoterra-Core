package com.mcremix.oil;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The diesel engine at work ({@link FuelEngineBlockEntity}): on diesel, or kerosene at three quarters, it turns its
 * shaft at {@link #SPEED} RPM with {@link #SU_PER_RPM} su of capacity a RPM, a whole steam engine's worth.
 * <ul>
 * <li>It starts only by being cranked (Taran): with fuel in it, its shaft turned at {@link #CRANK_SPEED} RPM or more by
 * something else, a hand crank or any turning shaft, for {@link #CRANK_TICKS} ticks, and it catches, turning the way
 * it was cranked, so it never fights the crank.</li>
 * <li>Stalled, dry or overloaded or out of oxygen on the moon, it must be cranked again.</li>
 * </ul>
 * Fuel goes in at its back and bottom.
 */
public class DieselEngineBlockEntity extends FuelEngineBlockEntity {
	public static final int SPEED = 32, CRANK_SPEED = 8, CRANK_TICKS = 40;
	/** It chugs and puffs smoke every this many ticks while it runs, and its rain cap jumps with each puff. */
	public static final int PUFF_TICKS = 7;
	/** Capacity a RPM at full power: 16,384 su at 32 RPM, as a full-size steam engine gives. */
	public static final float SU_PER_RPM = 512;

	/** Ticks it has been cranked for, not yet running. */
	private int cranked;

	public DieselEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public EngineFuel kind() {
		return EngineFuel.DIESEL;
	}

	@Override
	public int speed() {
		return SPEED;
	}

	@Override
	public float suPerRpm() {
		return SU_PER_RPM;
	}

	@Override
	protected String name() {
		return "diesel_engine";
	}

	/** Its flywheel reaches a quarter block past it on every side but its shaft's (Taran, 0.36.1). */
	@Override
	protected AABB createRenderBoundingBox() {
		return super.createRenderBoundingBox().inflate(0.25);
	}

	public int cranked() {
		return cranked;
	}

	/** Turned by something else, with fuel in it, and air or oxygen: after long enough, it catches. */
	@Override
	protected void startingTick() {
		boolean turned = hasSource() && Math.abs(getSpeed()) >= CRANK_SPEED && !isOverStressed();
		if (!turned || !fuelled() || !hasAir()) {
			if (cranked > 0) {
				cranked = 0;
				sendData();
			}
			return;
		}
		if (++cranked % 10 == 0)
			syncQueued = true;
		if (cranked >= CRANK_TICKS) {
			cranked = 0;
			level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 0.5f);
			start(getSpeed() < 0 ? -1 : 1);
		}
	}

	@Override
	protected void stopped(Stall why) {
		cranked = 0;
		level.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.6f, 0.5f);
	}

	/** Fuel goes in at its back and bottom. */
	@Override
	protected boolean takesFuelFrom(@Nullable Direction side) {
		return side == null || side == Direction.DOWN || side == facing().getOpposite();
	}

	/** Smoke puffs out of its stack and it chugs as it runs. */
	@Override
	protected void effects() {
		RandomSource random = level.random;
		long now = level.getGameTime();
		if (now % PUFF_TICKS == 0)
			level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
				SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 0.35f, 0.55f + random.nextFloat() * 0.05f,
				false);
		if (now % PUFF_TICKS == 0 || random.nextInt(6) == 0) {
			Vec3 stack = stackTop();
			level.addParticle(now % PUFF_TICKS == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
				stack.x + (random.nextDouble() - .5) * .1, stack.y, stack.z + (random.nextDouble() - .5) * .1, 0, 0.06,
				0);
		}
	}

	/**
	 * The top of its exhaust stack, over the cylinder head at its front, a pixel to the left of the block's middle, as
	 * its body sits, clear of the flywheel on its right.
	 */
	public Vec3 stackTop() {
		Direction facing = facing();
		Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
		Vec3 left = Vec3.atLowerCornerOf(facing.getCounterClockWise().getNormal());
		return Vec3.atCenterOf(worldPosition).add(front.scale(0.36)).add(left.scale(1 / 16d)).add(0, 0.5, 0);
	}

	@Override
	protected void startingGoggles(List<Component> tooltip) {
		if (cranked > 0)
			line(tooltip, lang("catching", 100 * cranked / CRANK_TICKS).withStyle(ChatFormatting.YELLOW));
		else
			line(tooltip, lang("crank", CRANK_SPEED, CRANK_TICKS / 20).withStyle(ChatFormatting.GOLD));
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putInt("Cranked", cranked);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		cranked = tag.getInt("Cranked");
	}
}
