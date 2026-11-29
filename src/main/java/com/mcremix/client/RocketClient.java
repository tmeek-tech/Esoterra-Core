package com.mcremix.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import com.mcremix.moon.Moon;
import com.mcremix.rocket.FlightComputerBlockEntity;
import com.mcremix.rocket.RocketEntity;
import com.mcremix.rocket.RocketSurvey;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;

/**
 * What a rocket looks and sounds like (0.46.0): flame and smoke from its nozzles, clouds rolling out along the ground
 * under it (dust thrown up on the moon), a roar that follows it, and the fade to black and back that hides the
 * crossing from its riders.
 */
public final class RocketClient {
	/**
	 * The roar playing for each rocket and each counting Flight Computer. A roar holds on to what it follows, so stopped
	 * ones are let go as new ones start, and all of them when the world is left ({@link #forget}).
	 */
	private static final Map<Object, RocketSound> SOUNDS = new HashMap<>();

	private RocketClient() {}

	/** Lets every roar go, as the client's world unloads. */
	public static void forget() {
		SOUNDS.clear();
	}

	public static void registerOverlays(RegisterGuiOverlaysEvent event) {
		event.registerAboveAll("rocket_fade", (gui, graphics, partialTick, width, height) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || !(mc.player.getVehicle() instanceof RocketEntity rocket))
				return;
			float fade = rocket.fade(partialTick);
			if (fade <= 0)
				return;
			graphics.fill(0, 0, width, height, Mth.clamp((int) (fade * 255), 0, 255) << 24);
		});
	}

	public static void tick(RocketEntity rocket) {
		Level level = rocket.level();
		float throttle = rocket.throttle();
		sound(rocket, () -> rocket.position().add(0, 1, 0), () -> rocket.throttle(),
			() -> rocket.isAlive() && rocket.flying());
		if (throttle <= 0.01f)
			return;
		boolean air = !Moon.isAirless(level);
		for (Vec3 mouth : rocket.nozzleMouths())
			plume(level, mouth, throttle, air);
	}

	/** The engines lit on the pad, from three seconds before lift-off: their flames grow as they spool up. */
	public static void computerTick(FlightComputerBlockEntity computer) {
		int countdown = computer.countdown();
		RocketSurvey survey = computer.survey();
		if (countdown < 0 || countdown > FlightComputerBlockEntity.IGNITION || survey == null)
			return;
		Level level = computer.getLevel();
		Vec3 at = Vec3.atCenterOf(computer.getBlockPos());
		sound(computer, () -> at, () -> spool(computer), () -> !computer.isRemoved() && computer.countdown() >= 0);
		boolean air = level != null && !Moon.isAirless(level);
		for (BlockPos nozzle : survey.nozzles)
			plume(level, Vec3.atBottomCenterOf(nozzle), spool(computer), air);
	}

	/** How far the engines on the pad have spooled up: a third at ignition, all the way at lift-off. */
	private static float spool(FlightComputerBlockEntity computer) {
		return 0.3f + 0.7f * (1 - Math.max(0, computer.countdown()) / (float) FlightComputerBlockEntity.IGNITION);
	}

	private static void sound(Object source, Supplier<Vec3> where, DoubleSupplier loudness, BooleanSupplier alive) {
		RocketSound playing = SOUNDS.get(source);
		if (playing != null && !playing.isStopped())
			return;
		SOUNDS.values().removeIf(RocketSound::isStopped);
		RocketSound sound = new RocketSound(where, loudness, alive);
		SOUNDS.put(source, sound);
		Minecraft.getInstance().getSoundManager().play(sound);
	}

	/** One tick of one nozzle's exhaust, at {@code strength} of full power. */
	static void plume(Level level, Vec3 mouth, double strength, boolean air) {
		if (level == null)
			return;
		RandomSource random = level.random;
		int flames = 1 + Math.round((float) (3 * strength));
		for (int i = 0; i < flames; i++)
			level.addParticle(ParticleTypes.FLAME, mouth.x + spread(random, 0.3), mouth.y - random.nextDouble() * 0.3,
				mouth.z + spread(random, 0.3), spread(random, 0.04), -(0.4 + random.nextDouble() * 0.5) * strength,
				spread(random, 0.04));
		if (air && random.nextFloat() < 0.7f * strength)
			level.addParticle(ParticleTypes.LARGE_SMOKE, mouth.x + spread(random, 0.4), mouth.y - 1.5,
				mouth.z + spread(random, 0.4), spread(random, 0.05), -0.25 * strength, spread(random, 0.05));

		// what the exhaust hits
		BlockPos from = BlockPos.containing(mouth.x, mouth.y - 0.5, mouth.z);
		for (int down = 0; down < 16; down++) {
			BlockPos pos = from.below(down);
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || state.getCollisionShape(level, pos).isEmpty())
				continue;
			double top = pos.getY() + 1.05;
			double close = 1 - down / 16.0;
			int puffs = Math.round((float) ((1 + 3 * strength) * close));
			for (int i = 0; i < puffs; i++) {
				double angle = random.nextDouble() * Math.PI * 2;
				double speed = (0.25 + random.nextDouble() * 0.35) * close;
				double dx = Math.cos(angle), dz = Math.sin(angle);
				if (air) {
					level.addParticle(random.nextInt(5) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD,
						mouth.x + dx * 0.5, top, mouth.z + dz * 0.5, dx * speed, 0.02, dz * speed);
				} else if (state.getRenderShape() != RenderShape.INVISIBLE) {
					level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), mouth.x + dx * 0.5, top,
						mouth.z + dz * 0.5, dx * speed * 2, 0.2 + random.nextDouble() * 0.2, dz * speed * 2);
				}
			}
			break;
		}
	}

	private static double spread(RandomSource random, double by) {
		return (random.nextDouble() - 0.5) * 2 * by;
	}

	/** The engines' roar: a deep rushing loop that follows the rocket, as loud as its throttle. */
	static class RocketSound extends AbstractTickableSoundInstance {
		private final Supplier<Vec3> where;
		private final DoubleSupplier loudness;
		private final BooleanSupplier alive;

		RocketSound(Supplier<Vec3> where, DoubleSupplier loudness, BooleanSupplier alive) {
			super(SoundEvents.ELYTRA_FLYING, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
			this.where = where;
			this.loudness = loudness;
			this.alive = alive;
			this.looping = true;
			this.delay = 0;
			this.pitch = 0.5f;
			// how far a sound carries is set as it starts, 16 blocks to each unit of volume over one: the roar carries 64
			// (what is heard is no louder than at one)
			this.volume = 4f;
			Vec3 at = where.get();
			this.x = at.x;
			this.y = at.y;
			this.z = at.z;
		}

		@Override
		public void tick() {
			if (!alive.getAsBoolean()) {
				stop();
				return;
			}
			Vec3 at = where.get();
			x = at.x;
			y = at.y;
			z = at.z;
			volume = (float) Math.max(0.01, loudness.getAsDouble() * 4);
			pitch = 0.5f + (float) loudness.getAsDouble() * 0.1f;
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}
	}
}
