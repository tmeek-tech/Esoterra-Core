package com.mcremix.rocket;

import javax.annotation.Nullable;

import com.mcremix.registry.ModRocket;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A seat in a rocket's nose (0.47.0), as Create's own seats are, kept while its nose stands round it. Getting off, its
 * rider climbs out of the hatch onto whatever is under it: a gantry built up to the hatch, or the ground.
 */
public class RocketSeat extends SeatEntity {
	/** How far down from the hatch a rider getting off looks for somewhere to stand. */
	static final int CLIMB_DOWN = 64;
	/**
	 * How much lower than Create's seats a rocket seats its crew, standing or flying: enough to keep a rider's eyes
	 * under the cabin's ceiling.
	 */
	public static final double SIT_LOWER = 5 / 16d;

	public RocketSeat(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** Seats {@code entity} at {@code pos}, a seat of a nose. */
	public static void sitDown(Level level, BlockPos pos, Entity entity) {
		if (level.isClientSide)
			return;
		RocketSeat seat = new RocketSeat(ModRocket.SEAT.get(), level);
		seat.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
		level.addFreshEntity(seat);
		entity.getPersistentData().remove("ContraptionDismountLocation");
		entity.startRiding(seat, true);
	}

	@Override
	public void tick() {
		if (level().isClientSide)
			return;
		if (isVehicle() && level().getBlockState(blockPosition()).getBlock() instanceof RocketNoseBlock)
			return;
		discard();
	}

	@Override
	public double getPassengersRidingOffset() {
		return super.getPassengersRidingOffset() - SIT_LOWER;
	}

	/** Out of the hatch, onto the first thing under it that can be stood on. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
		Vec3 out = outside(level(), blockPosition(), rider);
		return out != null ? out : super.getDismountLocationForPassenger(rider);
	}

	@Nullable
	static Vec3 outside(Level level, BlockPos seat, @Nullable LivingEntity rider) {
		BlockState state = level.getBlockState(seat);
		if (!(state.getBlock() instanceof RocketNoseBlock nose))
			return null;
		Direction facing = nose.facing(state);
		BlockPos hatch = nose.origin(seat, state).offset(1, 0, 1).relative(facing, 2);
		EntityType<?> type = rider == null ? EntityType.PLAYER : rider.getType();
		for (int down = 0; down < CLIMB_DOWN && hatch.getY() - down >= level.getMinBuildHeight(); down++) {
			Vec3 at = DismountHelper.findSafeDismountLocation(type, level, hatch.below(down), true);
			if (at != null)
				return at;
		}
		return RocketEntity.groundAt(level, hatch.getX() + .5, hatch.getZ() + .5);
	}
}
