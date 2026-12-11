package com.mcremix.client;

import com.mcremix.registry.ModRefinery;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * A drop of molten metal spat out of burning thermite (0.125.0, {@link ModRefinery#MELT_DROP}): it leaps up out of the
 * crucible's mouth, arcs over and shrinks as it cools, glowing all the way, as the game's own lava drop does. The game's
 * drop trails a puff of soot every tick it falls, which showed burning thermite flecked with black specks; molten metal
 * gives off no soot, so this one trails none.
 */
public class MeltDropParticle extends TextureSheetParticle {
	private static final ResourceLocation LAVA = new ResourceLocation("minecraft", "lava");

	MeltDropParticle(ClientLevel level, double x, double y, double z) {
		// as the game's lava drop: a random push sideways, then a leap upward
		super(level, x, y, z, 0, 0, 0);
		setSprite(RocketParticles.sprite(LAVA));
		gravity = 0.75f;
		friction = 0.999f;
		xd *= 0.8;
		zd *= 0.8;
		yd = random.nextFloat() * 0.4f + 0.05f;
		quadSize *= random.nextFloat() * 2 + 0.2f;
		lifetime = (int) (16 / (random.nextFloat() * 0.8f + 0.2f));
	}

	public static void registerProviders(RegisterParticleProvidersEvent event) {
		event.registerSpecial(ModRefinery.MELT_DROP.get(),
			(type, level, x, y, z, dx, dy, dz) -> new MeltDropParticle(level, x, y, z));
	}

	@Override
	public float getQuadSize(float partialTick) {
		float t = (age + partialTick) / lifetime;
		return quadSize * (1 - t * t);
	}

	@Override
	protected int getLightColor(float partialTick) {
		return 0xF000F0;
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
	}
}
