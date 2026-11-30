package com.mcremix.client;

import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity.Blast;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Bessemer converter's look as it works (0.53.0): while it blows, a roaring flame stands out of its mouth with sparks
 * flying, brighter and harder on oxygen; while it pours, the stream spits where it lands.
 */
public final class BessemerConverterEffects {
	private BessemerConverterEffects() {}

	public static void tick(BessemerConverterBlockEntity converter) {
		Level level = converter.getLevel();
		if (level == null)
			return;
		RandomSource random = level.random;
		BlockPos pos = converter.getBlockPos();
		Blast blast = converter.blast();
		if (blast != Blast.NONE) {
			Vec3 mouth = converter.mouthPosition(converter.tilt).add(Vec3.atLowerCornerOf(pos));
			boolean oxygen = blast == Blast.OXYGEN;
			for (int i = 0; i < (oxygen ? 3 : 2); i++)
				level.addParticle(ParticleTypes.FLAME, mouth.x + (random.nextDouble() - 0.5) * 0.15, mouth.y,
					mouth.z + (random.nextDouble() - 0.5) * 0.15, (random.nextDouble() - 0.5) * 0.02,
					0.08 + random.nextDouble() * (oxygen ? 0.12 : 0.06), (random.nextDouble() - 0.5) * 0.02);
			if (random.nextInt(oxygen ? 2 : 4) == 0)
				level.addParticle(oxygen ? ParticleTypes.FIREWORK : ParticleTypes.LAVA, mouth.x, mouth.y, mouth.z,
					(random.nextDouble() - 0.5) * 0.2, 0.15 + random.nextDouble() * 0.15,
					(random.nextDouble() - 0.5) * 0.2);
			if (random.nextInt(3) == 0)
				level.addParticle(ParticleTypes.LARGE_SMOKE, mouth.x, mouth.y + 0.6, mouth.z, 0, 0.06, 0);
			if (random.nextInt(25) == 0)
				level.playLocalSound(mouth.x, mouth.y, mouth.z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS,
					1, oxygen ? 1.1f : 0.8f, false);
			if (random.nextInt(40) == 0)
				level.playLocalSound(mouth.x, mouth.y, mouth.z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.2f,
					0.6f, false);
		}
		if (!converter.getPouring().isEmpty() && random.nextInt(4) == 0) {
			Vec3 lip = converter.lipPosition(converter.tilt);
			double bottom = converter.getStreamBottom();
			level.addParticle(ParticleTypes.LAVA, pos.getX() + lip.x, bottom + 0.05, pos.getZ() + lip.z, 0, 0, 0);
		}
	}
}
