package com.mcremix.client;

import com.mcremix.registry.ModPockets;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * The glint of a crystal's face (0.170.0, {@link ModPockets#CRYSTAL_GLINT}): a small star that opens, holds a moment and
 * closes where it is, in the colour it was given for a speed. It shines by its own light.
 */
public class GlintParticle extends TextureSheetParticle {
	private final SpriteSet stars;
	private final float size;

	GlintParticle(ClientLevel level, double x, double y, double z, double red, double green, double blue, SpriteSet stars) {
		super(level, x, y, z);
		this.stars = stars;
		xd = yd = zd = 0;
		gravity = 0;
		hasPhysics = false;
		lifetime = 9 + random.nextInt(7);
		size = 0.07f + random.nextFloat() * 0.06f;
		setColor((float) red, (float) green, (float) blue);
		star();
	}

	public static void registerProviders(RegisterParticleProvidersEvent event) {
		event.registerSpriteSet(ModPockets.CRYSTAL_GLINT.get(), stars -> (type, level, x, y, z, red, green, blue) ->
			new GlintParticle(level, x, y, z, red, green, blue, stars));
	}

	@Override
	public void tick() {
		super.tick();
		star();
	}

	/** The star it is at this moment: small, wide, small again. */
	private void star() {
		float open = Mth.sin(Mth.PI * Math.min(1, (age + 0.5f) / lifetime));
		quadSize = size * (0.5f + 0.5f * open);
		alpha = Math.min(1, 1.6f * open);
		setSprite(stars.get(Math.min(2, (int) (open * 3)), 2));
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
