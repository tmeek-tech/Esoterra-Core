package com.mcremix.client;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import com.mcremix.moon.Moon;
import com.mcremix.rocket.LaunchPadBlock;
import com.mcremix.rocket.RocketEntity;
import com.mcremix.rocket.RocketNoseBlockEntity;
import com.mcremix.rocket.RocketPlan;
import com.mcremix.rocket.RocketSectionBlock;
import com.mcremix.rocket.RocketSurvey;
import com.mcremix.rocket.RocketTankBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

/**
 * What a rocket looks and sounds like (0.46.0): flame and smoke from its nozzle, clouds rolling out along the ground
 * under it (dust thrown up on the moon), a roar that follows it, and the fade to black and back that hides the
 * crossing from its riders.
 * <p>
 * Since 0.54.0, a launch to watch: the smoke billows out of the vents in the sides of its pad and climbs behind it as
 * a plume seen from afar, its flame too, and its bell glows hotter as it climbs. A spent stage tumbles away trailing
 * vapour; a hydrogen tank puffs off what boils away; and whoever flies the landing has instruments.
 */
public final class RocketClient {
	/**
	 * The roar playing for each rocket and each counting nose. A roar holds on to what it follows, so stopped
	 * ones are let go as new ones start, and all of them when the world is left ({@link #forget}).
	 */
	private static final Map<Object, RocketSound> SOUNDS = new HashMap<>();
	/** Where each rocket's flame came out last tick, so its trail is laid along the way it went. */
	private static final Map<RocketEntity, Vec3> LAST = new WeakHashMap<>();
	/** The smoke trail stops this high, where the sky has gone black. */
	static final double TRAIL_TOP = 720;
	/** The smoke trail's puffs: blocks apart, and how wide. */
	static final double TRAIL_STEP = 2.5;

	private RocketClient() {}

	/** Lets every roar go, as the client's world unloads. */
	public static void forget() {
		SOUNDS.clear();
		LAST.clear();
	}

	public static void registerOverlays(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "rocket_instruments",
			(gui, graphics, partialTick, width, height) -> {
				Minecraft mc = Minecraft.getInstance();
				if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof RocketEntity rocket))
					return;
				instruments(graphics, mc, rocket, width, height);
			});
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
		if (!(level instanceof ClientLevel client))
			return;
		if (rocket.spent()) {
			vapour(client, rocket);
			return;
		}
		float throttle = rocket.throttle();
		sound(rocket, () -> rocket.position().add(0, 1, 0), () -> rocket.throttle(),
			() -> rocket.isAlive() && rocket.flying());
		alarm(rocket);
		boolean air = !Moon.isAirless(level);
		for (Vec3 mouth : rocket.nozzleMouths()) {
			Vec3 last = LAST.put(rocket, mouth);
			if (throttle <= 0.01f)
				continue;
			plume(level, mouth, throttle, air);
			if (air)
				trail(client, last, mouth, throttle);
			tongues(client, mouth, throttle);
		}
	}

	/** The engine lit on the pad, from three seconds before lift-off: its flame grows as it spools up. */
	public static void noseTick(RocketNoseBlockEntity nose) {
		int countdown = nose.countdown();
		RocketSurvey survey = nose.survey();
		if (countdown < 0 || countdown > RocketNoseBlockEntity.IGNITION || survey == null || survey.nozzles.isEmpty())
			return;
		Level level = nose.getLevel();
		Vec3 at = Vec3.atCenterOf(survey.nozzles.get(0));
		sound(nose, () -> at, () -> spool(nose), () -> !nose.isRemoved() && nose.countdown() >= 0);
		boolean air = level != null && !Moon.isAirless(level);
		for (BlockPos nozzle : survey.nozzles)
			plume(level, Vec3.atBottomCenterOf(nozzle), spool(nose), air);
	}

	/** How far the engine on the pad has spooled up: a third at ignition, all the way at lift-off. */
	private static float spool(RocketNoseBlockEntity nose) {
		return 0.3f + 0.7f * (1 - Math.max(0, nose.countdown()) / (float) RocketNoseBlockEntity.IGNITION);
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

	/**
	 * One tick of one nozzle's exhaust, at {@code strength} of full power: its flame, and whatever it hits, found looking
	 * down from the bell. Since 0.89.0 each part of it is a function of its own, as a Ponder scene makes the same
	 * particles (com.mcremix.ponder.Plume) where looking down would find the rocket's own blocks.
	 */
	public static void plume(Level level, Vec3 mouth, double strength, boolean air) {
		if (level == null)
			return;
		exhaust(level, mouth, strength, air);
		BlockPos from = BlockPos.containing(mouth.x, mouth.y - 0.5, mouth.z);
		for (int down = 0; down < 24; down++) {
			BlockPos pos = from.below(down);
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || state.getCollisionShape(level, pos).isEmpty())
				continue;
			hit(level, mouth, pos, state, down, strength, air);
			break;
		}
	}

	/**
	 * The exhaust hitting {@code state} at {@code pos}, the first thing under the bell, {@code down} blocks below the
	 * bell's own: a pad takes the flame into its trench and out of its vents, felt up to 24 blocks; plain ground takes it
	 * from 16.
	 */
	public static void hit(Level level, Vec3 mouth, BlockPos pos, BlockState state, int down, double strength,
		boolean air) {
		if (state.getBlock() instanceof LaunchPadBlock pad)
			vents(level, pad.origin(pos, state), pad.facing(state), strength * (1 - down / 24.0), air);
		else if (down < 16)
			wash(level, mouth, pos.getY() + 1, state, strength, 1 - down / 16.0, air);
	}

	/** The flame out of the bell, and in air the smoke under it, at {@code strength} of full power. */
	public static void exhaust(Level level, Vec3 mouth, double strength, boolean air) {
		RandomSource random = level.random;
		int flames = 1 + Math.round((float) (3 * strength));
		for (int i = 0; i < flames; i++)
			level.addParticle(ParticleTypes.FLAME, mouth.x + spread(random, 0.3), mouth.y - random.nextDouble() * 0.3,
				mouth.z + spread(random, 0.3), spread(random, 0.04), -(0.4 + random.nextDouble() * 0.5) * strength,
				spread(random, 0.04));
		if (air && random.nextFloat() < 0.7f * strength)
			level.addParticle(ParticleTypes.LARGE_SMOKE, mouth.x + spread(random, 0.4), mouth.y - 1.5,
				mouth.z + spread(random, 0.4), spread(random, 0.05), -0.25 * strength, spread(random, 0.05));
	}

	/**
	 * The exhaust washing over the ground under the bell, {@code top} its height and {@code ground} what it is made of,
	 * {@code close} how near (1 on it, 0 sixteen blocks above): smoke and cloud rolling out in air, and where there is
	 * none, the ground itself thrown up as dust.
	 */
	public static void wash(Level level, Vec3 mouth, int top, BlockState ground, double strength, double close,
		boolean air) {
		RandomSource random = level.random;
		double y = top + 0.05;
		int puffs = Math.round((float) ((1 + 3 * strength) * close));
		for (int i = 0; i < puffs; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double speed = (0.25 + random.nextDouble() * 0.35) * close;
			double dx = Math.cos(angle), dz = Math.sin(angle);
			if (air) {
				level.addParticle(random.nextInt(5) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD,
					mouth.x + dx * 0.5, y, mouth.z + dz * 0.5, dx * speed, 0.02, dz * speed);
			} else if (ground.getRenderShape() != RenderShape.INVISIBLE) {
				level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), mouth.x + dx * 0.5, y,
					mouth.z + dz * 0.5, dx * speed * 2, 0.2 + random.nextDouble() * 0.2, dz * speed * 2);
			}
		}
	}

	/** The flame as it's seen from afar, flying: two long tongues of it under the bell, as big as the throttle is open. */
	public static void tongues(Level level, Vec3 mouth, double throttle) {
		RandomSource random = level.random;
		for (int i = 0; i < 2; i++)
			RocketParticles.flame(level, mouth.add(spread(random, 0.3), -0.6 - random.nextDouble() * 1.5,
				spread(random, 0.3)), new Vec3(0, -0.6 * throttle, 0), (float) (0.9 + 0.9 * throttle));
	}

	/**
	 * The pad's flame trench: the exhaust driven down through its grate rolls out of the vents in the side it faces and
	 * the one opposite, in billows of smoke that grow as they slow and climb, with flame at the vents' mouths at full
	 * power. On the moon, there is no air to billow: dust and flame only.
	 */
	public static void vents(Level level, BlockPos origin, Direction facing, double strength, boolean air) {
		if (strength <= 0.02)
			return;
		RandomSource random = level.random;
		for (Direction out : new Direction[] {facing, facing.getOpposite()}) {
			Vec3 mouth = Vec3.atLowerCornerOf(origin).add(1.5 + out.getStepX() * 1.55, 0.45,
				1.5 + out.getStepZ() * 1.55);
			Vec3 along = Vec3.atLowerCornerOf(out.getNormal());
			Vec3 across = new Vec3(along.z, 0, -along.x);
			if (air) {
				int puffs = Math.max(1, Math.round((float) (3 * strength)));
				for (int i = 0; i < puffs; i++) {
					double speed = (0.45 + random.nextDouble() * 0.5) * strength;
					Vec3 velocity = along.scale(speed).add(across.scale(spread(random, 0.18)))
						.add(0, 0.02 + random.nextDouble() * 0.08, 0);
					RocketParticles.smoke(level, mouth.add(across.scale(spread(random, 0.4))), velocity,
						1.2f + random.nextFloat() * 1.4f, 140 + random.nextInt(120), 0.86f);
				}
			} else if (random.nextFloat() < strength)
				level.addParticle(ParticleTypes.WHITE_ASH, mouth.x, mouth.y, mouth.z, along.x * 0.4, 0.1, along.z * 0.4);
			if (strength > 0.5 && random.nextFloat() < strength)
				RocketParticles.flame(level, mouth, along.scale(0.35 * strength).add(0, 0.02, 0), 0.8f);
		}
	}

	/** The plume left behind as it climbs: puffs laid along the way it went, which hang in the air and spread. */
	public static void trail(Level level, Vec3 from, Vec3 to, double strength) {
		if (from == null || to.y > TRAIL_TOP || from.distanceToSqr(to) > 80 * 80)
			return;
		RandomSource random = level.random;
		double length = from.distanceTo(to);
		int puffs = Math.max(1, (int) Math.ceil(length / TRAIL_STEP));
		for (int i = 0; i < puffs; i++) {
			Vec3 at = from.lerp(to, (i + random.nextDouble()) / puffs).add(spread(random, 0.6), -2.5,
				spread(random, 0.6));
			float size = (float) (1.6 + 1.2 * strength) + random.nextFloat();
			RocketParticles.smoke(level, at, new Vec3(spread(random, 0.03), -0.02, spread(random, 0.03)), size,
				300 + random.nextInt(160), 0.9f);
		}
	}

	/** A spent stage trails what's left in its tanks, boiling off as white vapour. */
	static void vapour(ClientLevel level, RocketEntity stage) {
		if (Moon.isAirless(level) || stage.tickCount % 2 != 0)
			return;
		vapour(level, stage.position());
	}

	/** A puff of that vapour, from somewhere round the foot of a falling stage whose lowest corner is at {@code at}. */
	public static void vapour(Level level, Vec3 at) {
		RandomSource random = level.random;
		Vec3 puff = at.add(1.5 + spread(random, 1.2), 1 + random.nextDouble() * 3, 1.5 + spread(random, 1.2));
		RocketParticles.smoke(level, puff, Vec3.ZERO, 1.2f + random.nextFloat(), 120, 0.95f);
	}

	/** A hydrogen tank venting what boils off, in white puffs from the valve at the top of its fuel line. */
	public static void boilOff(RocketTankBlockEntity tank) {
		Level level = tank.getLevel();
		if (level == null || level.random.nextInt(12) != 0 || !(tank.getBlockState().getBlock() instanceof RocketSectionBlock<?> block))
			return;
		valve(level, block.origin(tank.getBlockPos(), tank.getBlockState()));
	}

	/** One puff of hydrogen let off from the valve of the tank whose lowest corner is {@code origin}. */
	public static void valve(Level level, BlockPos origin) {
		// the fuel line runs up the north-east flat
		Vec3 valve = Vec3.atLowerCornerOf(origin).add(1.5 + 1.15, 1.95, 1.5 - 1.15);
		RandomSource random = level.random;
		level.addParticle(ParticleTypes.CLOUD, valve.x, valve.y, valve.z, 0.04 + spread(random, 0.02), 0.03,
			-0.04 + spread(random, 0.02));
		if (random.nextInt(4) == 0)
			level.playLocalSound(valve.x, valve.y, valve.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.08f,
				1.8f, false);
	}

	private static double spread(RandomSource random, double by) {
		return (random.nextDouble() - 0.5) * 2 * by;
	}

	// ------------------------------------------------------------------------------------------------ instruments

	/** How hard it has to brake to stop in the height it has, as a share of what full throttle gives: over 1, too late. */
	static double braking(RocketEntity rocket) {
		double v = rocket.velocity(), h = Math.max(0.5, rocket.altitude());
		if (v >= 0)
			return 0;
		double g = rocket.gravity();
		double most = rocket.hover() <= 0 ? 0 : g / rocket.hover() - g;
		double need = (v * v - RocketPlan.TOUCHDOWN * RocketPlan.TOUCHDOWN) / (2 * h);
		return most <= 0 ? 10 : need / most;
	}

	/** Whoever flies it hears a warning, falling too fast to stop. */
	private static void alarm(RocketEntity rocket) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.player.getVehicle() != rocket || !rocket.flownBy(mc.player)
			|| rocket.phase() != RocketEntity.Phase.LANDING || rocket.fade(0) > 0.5f || rocket.tickCount % 8 != 0)
			return;
		if (braking(rocket) > 0.9)
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.get(), 1.8f, 0.6f));
	}

	/**
	 * Its instruments, at the right of the screen: height, speed, fuel in the burning stage and the throttle with a
	 * mark where it would hover; flying the landing, a sink rate that goes gold, then red, when it's falling too fast to
	 * stop, and a reminder of the keys.
	 */
	static void instruments(GuiGraphics graphics, Minecraft mc, RocketEntity rocket, int width, int height) {
		if (rocket.spent() || rocket.fade(0) > 0.6f)
			return;
		boolean landing = rocket.phase() == RocketEntity.Phase.LANDING;
		boolean flying = landing && rocket.flownBy(mc.player);
		int x = width - 104, y = height / 2 - 34;
		int label = 0xB4B4AC, text = 0xF0F0E8;
		graphics.fill(x - 6, y - 6, x + 98, y + 66, 0x58201E1C);
		// the throttle, a bar up its left side, with the hover mark
		int bx = x, by = y, bh = 60;
		graphics.fill(bx, by, bx + 6, by + bh, 0x80303030);
		int filled = Math.round(rocket.throttle() * bh);
		graphics.fill(bx, by + bh - filled, bx + 6, by + bh, 0xFFE0A050);
		if (landing) {
			int hover = by + bh - Math.round(rocket.hover() * bh);
			graphics.fill(bx - 2, hover, bx + 8, hover + 1, 0xFFF0F0E8);
		}
		int tx = x + 12;
		graphics.drawString(mc.font, Component.translatable("esoterra_core.rocket.hud.height", whole(rocket.altitude())), tx, y,
			text, true);
		double v = rocket.velocity();
		int colour = text;
		if (landing && v < 0) {
			double braking = braking(rocket);
			colour = braking > 0.9 ? 0xFFE0603C : braking > 0.6 ? 0xFFE0B040 : 0xFFB8D890;
		}
		graphics.drawString(mc.font, Component.translatable(v < 0 ? "esoterra_core.rocket.hud.sink" : "esoterra_core.rocket.hud.speed",
			String.format("%.1f", Math.abs(v))), tx, y + 12, colour, true);
		graphics.drawString(mc.font, Component.translatable("esoterra_core.rocket.hud.fuel"), tx, y + 24, label, true);
		float fuel = rocket.fuelLeft();
		int bars = (int) Math.ceil(fuel * 10 - 1e-6);
		for (int i = 0; i < 10; i++) {
			int c = i >= bars ? 0x60303030 : bars <= 2 ? 0xFFD8603C : bars <= 4 ? 0xFFE0B040 : 0xFFB8D890;
			graphics.fill(tx + 30 + i * 5, y + 25, tx + 33 + i * 5, y + 32, c);
		}
		graphics.drawString(mc.font, Component.translatable("esoterra_core.rocket.hud.throttle",
			Math.round(rocket.throttle() * 100)), tx, y + 36, label, true);
		if (flying)
			graphics.drawString(mc.font, Component.translatable("esoterra_core.rocket.hud.keys"), tx, y + 50, 0xFFE0C070, true);
		else if (landing)
			graphics.drawString(mc.font, Component.translatable("esoterra_core.rocket.hud.computer"), tx, y + 50, label, true);
	}

	static String whole(double value) {
		return String.format("%,d", Math.round(value));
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
