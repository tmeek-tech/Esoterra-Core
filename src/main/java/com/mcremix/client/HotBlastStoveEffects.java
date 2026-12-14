package com.mcremix.client;

import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A hot blast stove's look as it works (0.53.0): a flame at its burner's peephole while it burns, a low roar, and smoke
 * from the flue atop its cone; lit but at its hottest, the flame burns low. Shut and cracking gas (0.142.0), its flue
 * is closed, and a little black smoke seeps from its burner's shut port.
 */
public final class HotBlastStoveEffects {
	private HotBlastStoveEffects() {}

	public static void tick(HotBlastStoveBlockEntity stove) {
		Level level = stove.getLevel();
		if (level == null)
			return;
		RandomSource random = level.random;
		Vec3 burner = stove.world(HotBlastStove.BURNER);
		if (!stove.isLit()) {
			if (stove.cracked() > 0 && random.nextInt(10) == 0)
				level.addParticle(ParticleTypes.SMOKE, burner.x + (random.nextDouble() - 0.5) * 0.15, burner.y,
					burner.z + (random.nextDouble() - 0.5) * 0.15, 0, 0.01, 0);
			return;
		}
		boolean burning = stove.burning();
		if (random.nextInt(burning ? 2 : 8) == 0)
			level.addParticle(burning ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
				burner.x + (random.nextDouble() - 0.5) * 0.15, burner.y + (random.nextDouble() - 0.5) * 0.1,
				burner.z + (random.nextDouble() - 0.5) * 0.15, 0, 0.005, 0);
		if (!burning)
			return;
		if (random.nextInt(60) == 0)
			level.playLocalSound(burner.x, burner.y, burner.z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS,
				0.6f, 0.7f + random.nextFloat() * 0.2f, false);
		if (random.nextInt(4) == 0) {
			Vec3 flue = stove.world(HotBlastStove.FLUE);
			level.addParticle(ParticleTypes.SMOKE, flue.x + (random.nextDouble() - 0.5) * 0.2, flue.y,
				flue.z + (random.nextDouble() - 0.5) * 0.2, 0, 0.04, 0);
		}
	}
}
