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
import net.minecraft.world.phys.Vec3;

/**
 * The gasoline engine at work (0.55.0, {@link FuelEngineBlockEntity}): on gasoline, or naphtha at three quarters, it
 * turns its shaft at {@link #SPEED} RPM, twice the diesel engine's speed, with {@link #SU_PER_RPM} su of capacity a
 * RPM, half its strength, on as much fuel a tick.
 * <ul>
 * <li>It needs no crank: a redstone signal is its key. Given one, with fuel in it and air or oxygen, its starter turns
 * it over for {@link #START_TICKS} ticks and it fires; it runs while the signal stays, and stops when it goes.</li>
 * <li>Stalled, dry or overloaded or out of oxygen on the moon, with the signal still on it tries again every
 * {@link #RETRY_TICKS} ticks.</li>
 * </ul>
 * Fuel goes in at its tank on top and at its bottom.
 */
public class GasolineEngineBlockEntity extends FuelEngineBlockEntity {
	public static final int SPEED = 64;
	/** Capacity a RPM at full power: 8,192 su at 64 RPM, half the diesel engine's. */
	public static final float SU_PER_RPM = 128;
	/** Ticks its starter turns it over before it fires, and ticks it waits after a stall before trying again. */
	public static final int START_TICKS = 10, RETRY_TICKS = 60;

	/** Whether it has a redstone signal, its key turned. */
	private boolean powered;
	/** Ticks its starter has turned it over, not yet running. */
	private int starting;
	/** Ticks left before it tries again after a stall. */
	private int retry;

	public GasolineEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public EngineFuel kind() {
		return EngineFuel.GASOLINE;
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
		return "gasoline_engine";
	}

	public boolean powered() {
		return powered;
	}

	public int starting() {
		return starting;
	}

	/** Its signal, from the block when a neighbour changes; when it goes, so does the engine. */
	public void setPowered(boolean on) {
		if (on == powered)
			return;
		powered = on;
		retry = 0;
		if (!on) {
			starting = 0;
			if (running)
				stop(Stall.NONE);
		}
		setChanged();
		sendData();
	}

	@Override
	public void initialize() {
		super.initialize();
		if (!level.isClientSide)
			setPowered(level.hasNeighborSignal(worldPosition));
	}

	/** With the signal on, fuel and air, its starter turns it over, and it fires. */
	@Override
	protected void startingTick() {
		if (!powered)
			return;
		if (retry > 0) {
			retry--;
			return;
		}
		if (!fuelled() || !hasAir()) {
			if (starting > 0) {
				starting = 0;
				sendData();
			}
			return;
		}
		if (starting == 0)
			level.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.25f, 1.6f);
		if (++starting >= START_TICKS) {
			starting = 0;
			level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 1.3f);
			start(facing().getClockWise().getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1);
		}
	}

	@Override
	protected void stopped(Stall why) {
		starting = 0;
		retry = why == Stall.NONE ? 0 : RETRY_TICKS;
		level.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4f, 0.9f);
	}

	/** Fuel goes in at its tank on top and at its bottom. */
	@Override
	protected boolean takesFuelFrom(@Nullable Direction side) {
		return side == null || side == Direction.DOWN || side == Direction.UP;
	}

	/** It putters quickly, and thin smoke puffs out of its muffler. */
	@Override
	protected void effects() {
		RandomSource random = level.random;
		long now = level.getGameTime();
		if (now % 3 == 0)
			level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
				SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 0.2f, 1.1f + random.nextFloat() * 0.1f,
				false);
		if (random.nextInt(4) == 0) {
			Vec3 at = mufflerEnd();
			level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, 0.03, 0);
		}
	}

	/** The end of its muffler, low on its left, toward its back. */
	public Vec3 mufflerEnd() {
		Direction facing = facing();
		Vec3 back = Vec3.atLowerCornerOf(facing.getOpposite().getNormal());
		Vec3 left = Vec3.atLowerCornerOf(facing.getCounterClockWise().getNormal());
		return Vec3.atCenterOf(worldPosition).add(back.scale(0.47)).add(left.scale(0.39)).add(0, -0.3, 0);
	}

	@Override
	protected void startingGoggles(List<Component> tooltip) {
		if (starting > 0)
			line(tooltip, lang("starting").withStyle(ChatFormatting.YELLOW));
		else if (!powered)
			line(tooltip, lang("switched_off").withStyle(ChatFormatting.GOLD));
		else if (retry > 0)
			line(tooltip, lang("retrying", (retry + 19) / 20).withStyle(ChatFormatting.GOLD));
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putBoolean("Powered", powered);
		tag.putInt("Starting", starting);
		tag.putInt("Retry", retry);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		powered = tag.getBoolean("Powered");
		starting = tag.getInt("Starting");
		retry = tag.getInt("Retry");
	}
}
