package com.mcremix.radiation;

/**
 * A block entity whose radioactivity is its own to say: what it gives off at a block away, a dose a second, counted by
 * {@link Radiation#holds} in place of anything it holds. The Radioisotope Generator gives its heat source's, and the
 * polonium heater a hundredth of its polonium's, as its casing stops the rest (0.133.0).
 */
public interface Radiating {
	double radioactivity();
}
