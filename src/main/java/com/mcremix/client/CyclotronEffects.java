package com.mcremix.client;

import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.IonInjectorBlockEntity;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

import org.patryk3211.powergrid.collections.ModdedSoundEvents;

import com.mcremix.element.Element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What a cyclotron shows and sounds like on a client, a tick at a time (0.134.0; since 0.135.0 round its separate
 * parts): the RF cavities' hum from the magnet while the beam runs, sparks of the beam's colour at the dee chamber's
 * viewports and the ion source's window, and on a superconducting magnet kept cold, wisps of frost falling from the
 * coils' cryostat.
 */
public final class CyclotronEffects {
	private CyclotronEffects() {}

	public static void tick(CyclotronBlockEntity be) {
		Level level = be.getLevel();
		if (level == null)
			return;
		RandomSource r = level.random;
		boolean running = be.running();
		if (running && !be.isVirtual())
			Hum.start(be, ModdedSoundEvents.TRANSFORMER_HUM.getMainEvent(), Vec3.atCenterOf(be.getBlockPos()), 0.5f);
		Element beam = be.beam();
		if (running && beam != null && r.nextInt(8) == 0) {
			float x = CyclotronLayout.VIEWPORT_X[r.nextInt(CyclotronLayout.VIEWPORT_X.length)];
			Vec3 at = be.world(x + (r.nextDouble() - .5) * 3, CyclotronLayout.VIEWPORT_Y + (r.nextDouble() - .5) * 3,
				CyclotronLayout.VIEWPORT_Z - 0.6);
			level.addParticle(dust(beam.colour()), at.x, at.y, at.z, 0, 0, 0);
		}
		// the cryostat's cold: frost falling off the rings' four straight sides, by their two bands of coils, clear of
		// the ports in the middle of each side
		if (be.cold() && r.nextInt(4) == 0) {
			int side = r.nextInt(4);
			double along = r.nextBoolean()
				? CyclotronLayout.RING_SIDE_FROM + r.nextDouble() * (CyclotronLayout.PORTS_FROM - CyclotronLayout.RING_SIDE_FROM)
				: CyclotronLayout.PORTS_TO + r.nextDouble() * (CyclotronLayout.RING_SIDE_TO - CyclotronLayout.PORTS_TO);
			double y = r.nextBoolean()
				? CyclotronLayout.LOW_RING_FROM + r.nextDouble() * (CyclotronLayout.LOW_RING_TO - CyclotronLayout.LOW_RING_FROM)
				: CyclotronLayout.HIGH_RING_FROM + r.nextDouble() * (CyclotronLayout.HIGH_RING_TO - CyclotronLayout.HIGH_RING_FROM);
			double across = side < 2 ? CyclotronLayout.RING_NEAR - 1 : CyclotronLayout.RING_FAR + 1;
			double out = side < 2 ? -8 : 8;
			boolean xSide = side % 2 == 0;
			Vec3 at = xSide ? be.world(across, y, along) : be.world(along, y, across);
			Vec3 away = (xSide ? be.world(across + out, y, along) : be.world(along, y, across + out)).subtract(at);
			level.addParticle(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, away.x * 0.02, -0.02, away.z * 0.02);
		}
	}

	/** The ion source's sparks, at its window, while the beam runs. */
	public static void tickInjector(IonInjectorBlockEntity be) {
		Level level = be.getLevel();
		if (level == null || be.glow() == 0)
			return;
		RandomSource r = level.random;
		if (r.nextInt(6) != 0)
			return;
		Vec3 at = be.window().add((r.nextDouble() - .5) * 0.2, (r.nextDouble() - .5) * 0.2, (r.nextDouble() - .5) * 0.2);
		level.addParticle(dust(be.glow()), at.x, at.y, at.z, 0, 0, 0);
	}

	private static DustParticleOptions dust(int c) {
		return new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f),
			0.6f);
	}

	/** The hum each cyclotron has playing, so it doesn't start twice. */
	private static final Map<CyclotronBlockEntity, Hum> PLAYING = new WeakHashMap<>();

	/**
	 * The resonator's hum, playing where it started while its cyclotron's beam runs. It holds its cyclotron weakly, as
	 * the map above does, or the map could never let a cyclotron go, nor the world it was in.
	 */
	private static class Hum extends AbstractTickableSoundInstance {
		private final WeakReference<CyclotronBlockEntity> be;

		private Hum(CyclotronBlockEntity be, SoundEvent event, Vec3 at, float volume) {
			super(event, SoundSource.BLOCKS, be.getLevel().random);
			this.be = new WeakReference<>(be);
			x = at.x;
			y = at.y;
			z = at.z;
			looping = true;
			delay = 0;
			this.volume = volume;
			pitch = 0.7f;
			attenuation = Attenuation.LINEAR;
		}

		static void start(CyclotronBlockEntity be, SoundEvent event, Vec3 at, float volume) {
			Hum playing = PLAYING.get(be);
			if (playing != null && Minecraft.getInstance().getSoundManager().isActive(playing))
				return;
			playing = new Hum(be, event, at, volume);
			PLAYING.put(be, playing);
			Minecraft.getInstance().getSoundManager().play(playing);
		}

		@Override
		public void tick() {
			CyclotronBlockEntity cyclotron = be.get();
			if (cyclotron == null || cyclotron.isRemoved() || !cyclotron.running())
				stop();
		}
	}
}
