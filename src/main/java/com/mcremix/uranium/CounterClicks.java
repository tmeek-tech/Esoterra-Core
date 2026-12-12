package com.mcremix.uranium;

import com.mcremix.registry.ModUranium;

import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Radiation Counter's clicks (0.131.0): each one a decay its crystal caught, so they come at random, a tick's worth
 * at a time, as many on average as the dial says. Heard only on a client ({@link Level#playLocalSound} does nothing on
 * a server).
 */
public final class CounterClicks {
	/** The most clicks heard in one tick: past that they run together into a buzz anyway. */
	static final int MOST_A_TICK = 3;

	private CounterClicks() {}

	/** This tick's share of clicks at so many a second. */
	public static void click(Level level, Vec3 at, double perSecond, float volume, RandomSource random) {
		int clicks = poisson(perSecond / 20, random);
		for (int i = 0; i < Math.min(clicks, MOST_A_TICK); i++)
			level.playLocalSound(at.x, at.y, at.z, ModUranium.COUNTER_CLICK.get(), SoundSource.BLOCKS, volume,
				0.9f + random.nextFloat() * 0.25f, false);
	}

	/** How many of something that comes {@code mean} times a tick on average come this tick. */
	public static int poisson(double mean, RandomSource random) {
		if (mean > 8)
			return (int) Math.round(mean);
		double limit = Math.exp(-mean), p = 1;
		int n = -1;
		do {
			n++;
			p *= random.nextDouble();
		} while (p > limit && n < 16);
		return n;
	}
}
