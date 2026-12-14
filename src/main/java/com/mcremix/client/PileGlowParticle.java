package com.mcremix.client;

import com.mcremix.registry.ModRefinery;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * A mote of a running graphite pile's glow (0.139.0, {@link ModRefinery#PILE_GLOW}): it drifts slowly out of a line's
 * open end and up, brightening as it leaves the bore and fading away, the blue the polonium heater's rays light the air
 * with. It shines by its own light, by day or night. The game's glow squid's sparkle, tinted.
 */
public class PileGlowParticle extends TextureSheetParticle {
	private static final ResourceLocation GLOW = new ResourceLocation("minecraft", "glow");

	PileGlowParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
		super(level, x, y, z);
		setSprite(RocketParticles.sprite(GLOW));
		xd = dx;
		yd = dy;
		zd = dz;
		friction = 0.96f;
		gravity = 0;
		hasPhysics = false;
		lifetime = 24 + random.nextInt(24);
		quadSize *= 0.45f + random.nextFloat() * 0.35f;
		// the polonium heater's blues (art_pile_uses), a little lighter or darker mote to mote
		float shade = 0.85f + random.nextFloat() * 0.15f;
		setColor(0.50f * shade, 0.66f * shade, 0.95f * shade);
		alpha = 0;
	}

	public static void registerProviders(RegisterParticleProvidersEvent event) {
		event.registerSpecial(ModRefinery.PILE_GLOW.get(),
			(type, level, x, y, z, dx, dy, dz) -> new PileGlowParticle(level, x, y, z, dx, dy, dz));
	}

	@Override
	public void tick() {
		super.tick();
		// in over its first fifth, out over the rest
		float t = (float) age / lifetime;
		alpha = t < 0.2f ? t / 0.2f : Math.max(0, 1 - (t - 0.2f) / 0.8f);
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
