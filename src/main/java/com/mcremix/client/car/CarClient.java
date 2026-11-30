package com.mcremix.client.car;

import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import com.mcremix.car.CarNetwork;
import com.mcremix.car.CarSurfaces;
import com.mcremix.car.OffRoader;
import com.mcremix.car.physics.Surface;
import com.mcremix.registry.ModCar;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * The off-roader on the client (0.48.0): the driver's hands on its controls, its engine's sound and exhaust, the dust
 * its wheels throw up, its riders leaning with it, the driver's view rolling with it, and the dial that shows its
 * speed, gear and fuel. {@link OffRoader} calls in here only on the client.
 */
public final class CarClient {
	/** The engine sounds playing for each car: low and high, crossfaded by its speed. */
	private static final Map<OffRoader, EngineSound[]> SOUNDS = new WeakHashMap<>();
	/** Each car's engine speed last tick, to hear it start. */
	private static final Map<OffRoader, Float> LAST_RPM = new WeakHashMap<>();
	/** The rider whose pose is tilted, so the tilt comes off again after. */
	private static Entity tilted;

	private CarClient() {}

	public static void init(IEventBus modBus) {
		modBus.addListener(CarClient::registerReloadListeners);
		modBus.addListener(CarClient::registerOverlays);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, CarClient::tiltRider);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, CarClient::untiltRider);
		MinecraftForge.EVENT_BUS.addListener(CarClient::rollCamera);
	}

	private static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
		event.registerReloadListener(CarModel.INSTANCE);
	}

	// ---------------------------------------------------------------- driving

	/** Whether this game's player sits at the wheel. */
	public static boolean drivenHere(OffRoader car) {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && car.driver() == player;
	}

	/** The server says where the car this game drives really is. */
	public static void correct(CarNetwork.Correction c) {
		Level level = Minecraft.getInstance().level;
		if (level != null && level.getEntity(c.id) instanceof OffRoader car)
			car.corrected(c);
	}

		/** The driver's keys: forward and back, left and right, and jump for the handbrake. */
	public static void readControls(OffRoader car) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null)
			return;
		Input input = player.input;
		car.sim.inputForward = Mth.clamp(input.forwardImpulse, -1, 1);
		car.sim.inputSteer = Mth.clamp(input.leftImpulse, -1, 1);
		car.sim.inputHandbrake = input.jumping;
	}

	// ---------------------------------------------------------------- sound and smoke

	/** A client tick's sound and smoke for a car. */
	public static void effects(OffRoader car) {
		Level level = car.level();
		float rpm = (float) car.engineRpm();
		Float last = LAST_RPM.put(car, rpm);
		if (rpm > 0) {
			boolean gasoline = car.has(OffRoader.GASOLINE);
			if (last != null && last <= 0)
				level.playLocalSound(car.getX(), car.getY(), car.getZ(),
					(gasoline ? ModCar.GASOLINE_START : ModCar.ENGINE_START).get(), SoundSource.NEUTRAL, 0.8f, 1, false);
			EngineSound[] playing = SOUNDS.get(car);
			if (playing != null && playing[0].gasoline != gasoline) {
				// its engine was changed under it
				playing[0].stopNow();
				playing[1].stopNow();
				playing = null;
			}
			if (playing == null || playing[0].isStopped() || playing[1].isStopped()) {
				EngineSound low = new EngineSound(car, (gasoline ? ModCar.GASOLINE_LOW : ModCar.ENGINE_LOW).get(),
					false, gasoline);
				EngineSound high = new EngineSound(car, (gasoline ? ModCar.GASOLINE_HIGH : ModCar.ENGINE_HIGH).get(),
					true, gasoline);
				SOUNDS.put(car, new EngineSound[] { low, high });
				Minecraft.getInstance().getSoundManager().play(low);
				Minecraft.getInstance().getSoundManager().play(high);
			}
			exhaust(car, level, gasoline);
		}
		wheelSpray(car, level);
	}

	/** Lets every engine sound go, as the client's world unloads. */
	public static void forget() {
		SOUNDS.clear();
		LAST_RPM.clear();
	}

	private static void exhaust(OffRoader car, Level level, boolean gasoline) {
		RandomSource random = level.random;
		double throttle = car.throttleNow();
		if (gasoline && throttle < 0.05 && car.engineRpm() > 3800 && random.nextInt(7) == 0) {
			// the gasoline engine coming off the throttle high in its revs pops and spits flame out of its pipe
			Vector3d pipe = car.toWorld(-0.46, -0.30, -2.18, new Vector3d());
			Vector3d back = car.toWorld(0, 0, -1, new Vector3d()).sub(car.getX(), car.getY(), car.getZ());
			Vector3d move = car.motion(new Vector3d());
			level.addParticle(ParticleTypes.FLAME, pipe.x, pipe.y, pipe.z, move.x / 20 + back.x * 0.08, 0.01,
				move.z / 20 + back.z * 0.08);
			level.playLocalSound(pipe.x, pipe.y, pipe.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 0.3f,
				1.6f + random.nextFloat() * 0.4f, false);
		}
		if (random.nextFloat() > 0.25 + throttle * 0.75)
			return;
		Vector3d at = car.toWorld(-0.46, -0.30, -2.14, new Vector3d());
		Vector3d back = car.toWorld(0, 0, -1, new Vector3d()).sub(car.getX(), car.getY(), car.getZ());
		Vector3d move = car.motion(new Vector3d());
		double out = 0.04 + throttle * 0.08;
		level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, move.x / 20 + back.x * out, move.y / 20 + 0.01,
			move.z / 20 + back.z * out);
		// a diesel pulling hard at low revs blows a puff of soot
		if (!gasoline && throttle > 0.8 && car.engineRpm() < 2200 && random.nextInt(4) == 0)
			level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, move.x / 20 + back.x * out, 0.02,
				move.z / 20 + back.z * out);
	}

	/** Dust off soft ground and spray out of water, thrown up behind wheels going fast enough. */
	private static void wheelSpray(OffRoader car, Level level) {
		double speed = car.speed();
		if (speed < 3)
			return;
		RandomSource random = level.random;
		Vector3d hub = new Vector3d();
		Vector3d move = car.motion(new Vector3d());
		for (int i = 0; i < 4; i++) {
			if (!car.hasWheel(i) || random.nextFloat() > (speed - 3) / 12)
				continue;
			car.wheelBottom(i, hub);
			BlockPos pos = BlockPos.containing(hub.x, hub.y - 0.05, hub.z);
			FluidState fluid = level.getFluidState(BlockPos.containing(hub.x, hub.y + 0.1, hub.z));
			double vx = -move.x / 20 * 0.3 + (random.nextDouble() - 0.5) * 0.1;
			double vz = -move.z / 20 * 0.3 + (random.nextDouble() - 0.5) * 0.1;
			if (!fluid.isEmpty()) {
				level.addParticle(ParticleTypes.SPLASH, hub.x, hub.y + 0.2, hub.z, vx, 0.2, vz);
				continue;
			}
			BlockState ground = level.getBlockState(pos);
			if (ground.isAir() || ground.getRenderShape() == RenderShape.INVISIBLE)
				continue;
			Surface surface = CarSurfaces.of(ground);
			if (surface.sink() <= 0 && surface != Surface.GRAVEL)
				continue;
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground).setPos(pos), hub.x, hub.y + 0.05,
				hub.z, vx, 0.15 + random.nextDouble() * 0.15, vz);
		}
	}

	/**
	 * An engine loop that follows its car: the low one is the engine at a tickover, the high one revving, and each is
	 * played faster or slower as the engine is, the two crossfaded across the middle of its range. The diesel's and the
	 * gasoline engine's loops are each their own (0.55.0; a V6's since 0.60.0).
	 */
	static class EngineSound extends AbstractTickableSoundInstance {
		/** The engine speed each loop was recorded at, and where the crossfade starts and ends: the diesel's, the V6's. */
		private static final float[] DIESEL = { 900, 2600, 1400, 2600 }, GASOLINE = { 1000, 4400, 1800, 4400 };
		private final OffRoader car;
		private final boolean high;
		final boolean gasoline;
		private final float lowRpm, highRpm, fadeFrom, fadeTo;

		EngineSound(OffRoader car, SoundEvent sound, boolean high, boolean gasoline) {
			super(sound, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
			this.car = car;
			this.high = high;
			this.gasoline = gasoline;
			float[] at = gasoline ? GASOLINE : DIESEL;
			lowRpm = at[0];
			highRpm = at[1];
			fadeFrom = at[2];
			fadeTo = at[3];
			looping = true;
			delay = 0;
			// it carries 32 blocks
			volume = 2f;
			pitch = 1;
			x = car.getX();
			y = car.getY();
			z = car.getZ();
		}

		@Override
		public void tick() {
			float rpm = (float) car.engineRpm();
			if (car.isRemoved() || rpm <= 0) {
				stop();
				return;
			}
			x = car.getX();
			y = car.getY();
			z = car.getZ();
			float fade = Mth.clamp((rpm - fadeFrom) / (fadeTo - fadeFrom), 0, 1);
			float share = high ? fade : 1 - fade;
			float load = 0.45f + 0.55f * (float) car.throttleNow();
			volume = Math.max(0.001f, share * load * 0.9f);
			pitch = Mth.clamp(rpm / (high ? highRpm : lowRpm), 0.5f, 2f);
		}

		/** Stops it now, its car's engine changed. */
		void stopNow() {
			stop();
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}
	}

	// ---------------------------------------------------------------- riders and the view

	/** A rider sits tilted with the car, about their hips. */
	private static void tiltRider(RenderLivingEvent.Pre<?, ?> event) {
		Entity rider = event.getEntity();
		if (!(rider.getVehicle() instanceof OffRoader car))
			return;
		Quaternionf tilt = car.tilt(event.getPartialTick(), new Quaternionf());
		PoseStack pose = event.getPoseStack();
		pose.pushPose();
		pose.translate(0, 0.75, 0);
		pose.mulPose(tilt);
		pose.translate(0, -0.75, 0);
		tilted = rider;
	}

	private static void untiltRider(RenderLivingEvent.Post<?, ?> event) {
		if (tilted != event.getEntity())
			return;
		event.getPoseStack().popPose();
		tilted = null;
	}

	/** In first person, the view rolls as the car does. */
	private static void rollCamera(ViewportEvent.ComputeCameraAngles event) {
		Camera camera = event.getCamera();
		Entity viewer = camera.getEntity();
		if (camera.isDetached() || viewer == null || !(viewer.getVehicle() instanceof OffRoader car))
			return;
		Quaternionf tilt = car.tilt((float) event.getPartialTick(), new Quaternionf());
		Vector3f up = tilt.transform(new Vector3f(0, 1, 0));
		double yaw = Math.toRadians(event.getYaw());
		// the camera's right, flat
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double side = up.x * rx + up.z * rz;
		event.setRoll(event.getRoll() + (float) Math.toDegrees(Math.atan2(side, up.y)));
	}

	// ---------------------------------------------------------------- the dial

	private static void registerOverlays(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "offroader_dial", (gui, graphics, partial, width, height) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof OffRoader car))
				return;
			dial(graphics, mc, car, width, height);
		});
	}

	private static void dial(GuiGraphics graphics, Minecraft mc, OffRoader car, int width, int height) {
		int x = width / 2 + 98, y = height - 22;
		int kmh = (int) Math.round(car.speed() * 3.6);
		int gear = car.gear();
		String gearText = !car.has(OffRoader.ENGINE) ? "-" : gear < 0 ? "R" : gear == 0 ? "N" : String.valueOf(gear);
		Component speed = Component.translatable("mcremix.offroader.dial.speed", kmh);
		Component geared = Component.translatable("mcremix.offroader.dial.gear", gearText);
		graphics.drawString(mc.font, speed, x, y, 0xF0F0E8, true);
		graphics.drawString(mc.font, geared, x, y + 10, 0xD8D8D0, true);
		// the fuel gauge: ten bars, the last ones going amber, then red
		double share = car.fuel() / OffRoader.SPEC.tank;
		int bars = (int) Math.ceil(share * 10 - 1e-6);
		// beside the speed, clear of the widest it shows (0.53.3: three figures, now it goes past 100 km/h)
		int column = Math.max(mc.font.width(Component.translatable("mcremix.offroader.dial.speed", 888)),
			mc.font.width(geared));
		int fx = x + column + 6, fy = y + 11;
		graphics.drawString(mc.font, Component.translatable("mcremix.offroader.dial.fuel"), fx, y, 0xD8D8D0, true);
		for (int i = 0; i < 10; i++) {
			int colour = i >= bars ? 0x60303030 : bars <= 2 ? 0xFFD8603C : bars <= 4 ? 0xFFE0B040 : 0xFFB8D890;
			graphics.fill(fx + i * 3, fy, fx + i * 3 + 2, fy + 6, colour);
		}
		if (!car.has(OffRoader.ENGINE))
			return;
		if (car.fuel() <= 0)
			graphics.drawString(mc.font, Component.translatable("mcremix.offroader.dial.empty"), x, y - 10, 0xE07050, true);
	}
}
