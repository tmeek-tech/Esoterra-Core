package com.mcremix.client;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

import org.patryk3211.powergrid.collections.ModdedSoundEvents;

import com.mcremix.arcfurnace.ArcFurnaceBlockEntity;
import com.mcremix.arcfurnace.ArcFurnaceBlockEntity.Status;
import com.mcremix.arcfurnace.ArcFurnaceLayout;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of an Arc Furnace: while the arc burns, Power Grid's crackle of an arc from the vessel and its
 * transformer's hum, sparks where the electrodes go into the roof and smoke from round them; while it pours, sparks
 * and smoke where the stream lands.
 */
public class ArcFurnaceEffects {

	/** Every client tick of the furnace's core. */
	public static void tick(ArcFurnaceBlockEntity be) {
		Level level = be.getLevel();
		RandomSource r = level.random;
		boolean working = be.status() == Status.WORKING;
		if (working && !be.isVirtual()) {
			Sound.start(be, ModdedSoundEvents.SPARK.getMainEvent(), be.world(24, 30, 24), 0.7f, false);
			Sound.start(be, ModdedSoundEvents.TRANSFORMER_HUM.getMainEvent(), Vec3.atCenterOf(be.getBlockPos()), 0.4f,
				true);
		}
		if (working) {
			for (int x : ArcFurnaceLayout.ELECTRODE_X) {
				Vec3 port = be.world(x + (r.nextDouble() - .5) * 7, 43.2, ArcFurnaceLayout.ELECTRODE_Z
					+ (r.nextDouble() - .5) * 7);
				if (r.nextInt(3) == 0)
					level.addParticle(ParticleTypes.ELECTRIC_SPARK, port.x, port.y, port.z, (r.nextDouble() - .5) * .1,
						r.nextDouble() * .1, (r.nextDouble() - .5) * .1);
				if (r.nextInt(12) == 0)
					level.addParticle(ParticleTypes.SMOKE, port.x, port.y, port.z, 0, 0.04, 0);
			}
			// the arc flickers in the slag door
			if (r.nextInt(4) == 0) {
				Vec3 door = be.world(ArcFurnaceLayout.DOOR_X0 + r.nextDouble() * (ArcFurnaceLayout.DOOR_X1
					- ArcFurnaceLayout.DOOR_X0), ArcFurnaceLayout.DOOR_Y0 + r.nextDouble() * 3, ArcFurnaceLayout.DOOR_Z - .5);
				level.addParticle(ParticleTypes.ELECTRIC_SPARK, door.x, door.y, door.z, 0, 0.02, 0);
			}
		}
		int pour = be.pour();
		if (pour >= 0 && ArcFurnaceBlockEntity.flowing(pour) && !be.pouring().isEmpty()) {
			Vec3 lip = ArcFurnaceLayout.tipped(ArcFurnaceLayout.LIP_X, ArcFurnaceLayout.LIP_Y, ArcFurnaceLayout.LIP_Z,
				ArcFurnaceBlockEntity.tilt(pour));
			Vec3 landing = be.world(lip.x, ArcFurnaceRenderer.STREAM_BOTTOM, lip.z);
			if (r.nextInt(2) == 0)
				level.addParticle(ParticleTypes.LAVA, landing.x, landing.y, landing.z, 0, 0, 0);
			if (r.nextInt(3) == 0)
				level.addParticle(ParticleTypes.SMOKE, landing.x + (r.nextDouble() - .5) * .3, landing.y,
					landing.z + (r.nextDouble() - .5) * .3, 0, 0.05, 0);
		}
	}

	/** The crackle and hum each furnace has playing, so neither starts twice. */
	private static final Map<ArcFurnaceBlockEntity, Sound[]> PLAYING = new WeakHashMap<>();

	/** A sound that keeps playing where it was started while its furnace's arc burns. */
	private static class Sound extends AbstractTickableSoundInstance {
		/** Held weakly, as the map holds it, or the map could never let a furnace go, nor its world (0.134.0). */
		private final WeakReference<ArcFurnaceBlockEntity> be;

		private Sound(ArcFurnaceBlockEntity be, SoundEvent event, Vec3 at, float volume) {
			super(event, SoundSource.BLOCKS, be.getLevel().random);
			this.be = new WeakReference<>(be);
			x = at.x;
			y = at.y;
			z = at.z;
			looping = true;
			delay = 0;
			this.volume = volume;
			attenuation = Attenuation.LINEAR;
		}

		/** Starts one, unless this furnace has that one playing already. */
		static void start(ArcFurnaceBlockEntity be, SoundEvent event, Vec3 at, float volume, boolean hum) {
			Sound[] playing = PLAYING.computeIfAbsent(be, k -> new Sound[2]);
			int i = hum ? 1 : 0;
			if (playing[i] != null && Minecraft.getInstance().getSoundManager().isActive(playing[i]))
				return;
			playing[i] = new Sound(be, event, at, volume);
			Minecraft.getInstance().getSoundManager().play(playing[i]);
		}

		@Override
		public void tick() {
			ArcFurnaceBlockEntity furnace = be.get();
			if (furnace == null || furnace.isRemoved() || furnace.status() != Status.WORKING)
				stop();
		}
	}
}
