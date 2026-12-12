package com.mcremix.magnets;

import org.patryk3211.powergrid.electricity.sim.calculation.Precalculated;

/**
 * A field magnet's field as Power Grid's rotors read a winding's: a value with a stamp that moves on whenever the value
 * does, so a rotor works its field out again only then. Kept to a hundredth, so a magnet warming by a fraction of a
 * degree doesn't set the circuit solving again each tick.
 */
public final class FieldValue extends Precalculated<Float> {
	public FieldValue() {
		super(0f);
	}

	/** Sets the field, to a hundredth; the stamp moves only if that changed it. */
	public void set(float field) {
		setValue(Math.round(field * 100f) / 100f);
	}

	@Override
	public Float get() {
		return value;
	}

	@Override
	public int getStamp() {
		return ourStamp;
	}

	@Override
	public void invalidate() {
	}
}
