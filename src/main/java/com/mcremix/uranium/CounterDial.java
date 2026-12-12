package com.mcremix.uranium;

import com.mcremix.radiation.Radiation;

import net.minecraft.util.Mth;

/**
 * A Radiation Counter's dial (0.131.0, card 94's pick): how fast it clicks for a dose a second, and where its needle
 * stands for that. The dial runs over four tens on a log scale, from the background's third of a click a second at
 * its left stop to 3,000 at its right: by a bare vein of uraninite it clicks a few dozen times a second, a little short
 * of the middle, and past about 770, near the right stop (13 of 15), radiation fills whoever stays. Placed, it gives a
 * redstone signal of where its needle stands, 0 to 15.
 */
public final class CounterDial {
	public static final int READINGS = 16;
	/** Clicks a second at the left stop, and the tens the dial runs over from there. */
	public static final double LOW = Radiation.BACKGROUND, DECADES = 4;

	private CounterDial() {}

	/** Clicks a second for a dose a second, on top of the background, which is ten times higher on the moon. */
	public static double clicks(double rate, boolean moon) {
		return Math.max(0, rate) * Radiation.CLICKS_PER_DOSE + (moon ? Radiation.MOON_BACKGROUND : Radiation.BACKGROUND);
	}

	/** Where the needle stands for so many clicks a second, from 0 at the left stop to 1 at the right. */
	public static double needle(double clicks) {
		return Mth.clamp(Math.log10(Math.max(clicks, LOW) / LOW) / DECADES, 0, 1);
	}

	/** The reading, 0 to 15, for so many clicks a second: its redstone signal, and its needle drawn to the nearest. */
	public static int reading(double clicks) {
		return (int) Math.round(needle(clicks) * (READINGS - 1));
	}

	/** About how fast it clicks at a reading, for a placed counter heard on a client, which knows only the reading. */
	public static double clicksAt(int reading) {
		return LOW * Math.pow(10, DECADES * reading / (double) (READINGS - 1));
	}
}
