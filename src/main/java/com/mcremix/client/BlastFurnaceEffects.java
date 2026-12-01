package com.mcremix.client;

import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceStack.Furnace;
import com.mcremix.blastfurnace.BlastFurnaceStack.Section;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of a blast furnace (0.53.0): while it burns, a wisp of smoke from its throat, the roar of its fire at the
 * bosh and a flicker at its tuyeres; while its top gas has nowhere to go, flames over the hopper's mouth (at its four
 * bleeders before 0.78.0); while it is tapped, sparks and smoke where the stream lands.
 */
public class BlastFurnaceEffects {
	/** Every client tick of the hearth's core. */
	public static void tick(BlastFurnaceBlockEntity be) {
		Level level = be.getLevel();
		RandomSource r = level.random;
		Furnace furnace = be.furnace();
		if (furnace == null)
			return;
		Section top = furnace.top(), bosh = furnace.bosh();
		boolean working = be.isLit() && be.status() == BlastFurnaceBlockEntity.Status.WORKING;
		if (be.isLit() && top != null && r.nextInt(working ? 3 : 8) == 0) {
			Vec3 throat = top.world(24 + (r.nextDouble() - .5) * 10, 17, 24 + (r.nextDouble() - .5) * 10);
			level.addParticle(ParticleTypes.SMOKE, throat.x, throat.y, throat.z, 0, 0.06, 0);
		}
		if (working && bosh != null) {
			if (r.nextInt(5) == 0) {
				double[] tuyere = BlastFurnaceSection.TUYERES[r.nextInt(BlastFurnaceSection.TUYERES.length)];
				Vec3 at = bosh.world(tuyere[0], tuyere[1] + 1, tuyere[2]);
				level.addParticle(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, 0.01, 0);
			}
			if (r.nextInt(60) == 0) {
				Vec3 at = bosh.world(24, 8, 24);
				level.playLocalSound(at.x, at.y, at.z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0f,
					0.6f + r.nextFloat() * 0.2f, false);
			}
		}
		if (be.flaring() && top != null) {
			double middle = BlastFurnaceSection.MOUTH_MIDDLE, reach = BlastFurnaceSection.MOUTH_REACH;
			for (int i = 0; i < 2; i++) {
				Vec3 at = top.world(middle + (r.nextDouble() * 2 - 1) * reach, BlastFurnaceSection.MOUTH_Y,
					middle + (r.nextDouble() * 2 - 1) * reach);
				level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, (r.nextDouble() - .5) * .02,
					0.04 + r.nextDouble() * .04, (r.nextDouble() - .5) * .02);
				if (r.nextInt(3) == 0)
					level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y + .6, at.z, 0, 0.05, 0);
			}
			if (r.nextInt(30) == 0) {
				Vec3 at = top.world(middle, BlastFurnaceSection.MOUTH_Y + 2, middle);
				level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.2f,
					0.7f + r.nextFloat() * 0.2f, false);
			}
		}
		if (!be.tapping().isEmpty()) {
			Vec3 lip = be.lip();
			Vec3 landing = new Vec3(lip.x, be.streamBottom(), lip.z);
			if (r.nextInt(2) == 0)
				level.addParticle(ParticleTypes.LAVA, landing.x, landing.y, landing.z, 0, 0, 0);
			if (r.nextInt(3) == 0)
				level.addParticle(ParticleTypes.SMOKE, landing.x + (r.nextDouble() - .5) * .3, landing.y,
					landing.z + (r.nextDouble() - .5) * .3, 0, 0.05, 0);
		}
	}
}
