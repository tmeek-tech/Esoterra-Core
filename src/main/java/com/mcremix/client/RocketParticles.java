package com.mcremix.client;

import com.mcremix.registry.ModRocket;
import com.mcremix.rocket.PlumeParticles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * A rocket's smoke and flame as they are seen from afar (0.54.0, the watchable launch): they show however far off the
 * rocket is, as the plume of a real launch does, where the game's own smoke shows only within 32 blocks. Both use the
 * game's own textures: its campfire smoke and its flame. Since 0.89.0 they are particle types of their own
 * ({@link PlumeParticles}), made through the level, so a Ponder scene shows the same ones.
 */
public final class RocketParticles {
	private RocketParticles() {}

	private static final ResourceLocation[] SMOKE = new ResourceLocation[12];
	private static final ResourceLocation FLAME = new ResourceLocation("minecraft", "flame");

	static {
		for (int i = 0; i < SMOKE.length; i++)
			SMOKE[i] = new ResourceLocation("minecraft", "big_smoke_" + i);
	}

	static TextureAtlasSprite sprite(ResourceLocation name) {
		AbstractTexture atlas = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
		return ((TextureAtlas) atlas).getSprite(name);
	}

	public static void registerProviders(RegisterParticleProvidersEvent event) {
		event.registerSpecial(ModRocket.ROCKET_SMOKE.get(), (options, level, x, y, z, dx, dy, dz) -> new Smoke(level,
			new Vec3(x, y, z), new Vec3(dx, dy, dz), options.size(), options.life(), options.shade()));
		event.registerSpecial(ModRocket.ROCKET_FLAME.get(), (options, level, x, y, z, dx, dy, dz) -> new Flame(level,
			new Vec3(x, y, z), new Vec3(dx, dy, dz), options.size()));
	}

	/**
	 * A puff of the plume: pale grey, growing as it rolls out and slows, rising a little and thinning away. {@code size}
	 * is how wide it starts, in blocks, and {@code life} about how long it lasts.
	 */
	public static void smoke(Level level, Vec3 at, Vec3 velocity, float size, int life, float shade) {
		// joined to a server without them (older than 0.89.0), the client has lost both types: no plume then
		if (!ModRocket.ROCKET_SMOKE.isPresent())
			return;
		level.addParticle(new PlumeParticles.Smoke(size, life, shade), at.x, at.y, at.z, velocity.x, velocity.y,
			velocity.z);
	}

	/** A tongue of the engine's flame, bright by day or night. */
	public static void flame(Level level, Vec3 at, Vec3 velocity, float size) {
		if (!ModRocket.ROCKET_FLAME.isPresent())
			return;
		level.addParticle(new PlumeParticles.Flame(size), at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
	}

	static final class Smoke extends TextureSheetParticle {
		private final float start;
		private final float grow;

		Smoke(ClientLevel level, Vec3 at, Vec3 velocity, float size, int life, float shade) {
			super(level, at.x, at.y, at.z);
			setSprite(sprite(SMOKE[random.nextInt(SMOKE.length)]));
			xd = velocity.x;
			yd = velocity.y;
			zd = velocity.z;
			friction = 0.94f;
			gravity = -0.004f;
			lifetime = life + random.nextInt(Math.max(1, life / 3));
			start = size;
			grow = 1.6f + random.nextFloat() * 1.4f;
			quadSize = size;
			float s = shade * (0.94f + random.nextFloat() * 0.06f);
			rCol = s;
			gCol = s;
			bCol = s * 0.99f;
			alpha = 0.9f;
			hasPhysics = false;
		}

		@Override
		public void tick() {
			super.tick();
			float t = age / (float) lifetime;
			quadSize = start * (1 + (grow - 1) * (float) Math.sqrt(t));
			alpha = t < 0.6f ? 0.9f : 0.9f * (1 - (t - 0.6f) / 0.4f);
		}

		@Override
		public ParticleRenderType getRenderType() {
			return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
		}
	}

	static final class Flame extends TextureSheetParticle {
		private final float start;

		Flame(ClientLevel level, Vec3 at, Vec3 velocity, float size) {
			super(level, at.x, at.y, at.z);
			setSprite(sprite(FLAME));
			xd = velocity.x;
			yd = velocity.y;
			zd = velocity.z;
			friction = 0.9f;
			gravity = 0;
			lifetime = 4 + random.nextInt(4);
			start = size;
			quadSize = size;
			hasPhysics = false;
		}

		@Override
		public void tick() {
			super.tick();
			quadSize = start * Mth.clamp(1 - age / (float) lifetime * 0.6f, 0.2f, 1);
		}

		@Override
		protected int getLightColor(float partialTick) {
			return 0xF000F0;
		}

		@Override
		public ParticleRenderType getRenderType() {
			return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
		}
	}
}
