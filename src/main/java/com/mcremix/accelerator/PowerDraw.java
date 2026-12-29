package com.mcremix.accelerator;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.sim.SwitchedWire;
import org.patryk3211.powergrid.electricity.sim.node.OwnedFloatingNode;

import net.minecraft.nbt.CompoundTag;

/**
 * A load that draws what it is asked whatever its supply's voltage, up to a most current, as a power supply does
 * (0.134.0's cyclotron; shared since 0.135.0 by the magnet and its RF cavities, each wired on its own, and since 0.166.0
 * by the Energy Acceptor of Applied Energistics): it feels for the resistance that takes the watts asked, a half step a
 * tick.
 */
public final class PowerDraw {
	public static final double START_OHMS = 20, LEAST_OHMS = 0.25, MOST_OHMS = 100_000;

	private double ohms = START_OHMS;
	private float watts, volts;

	/** Sets the load before Power Grid's tick: on and feeling for {@code need} watts, or off for none. */
	public void set(SwitchedWire load, double need, double mostAmps) {
		boolean on = need > 0;
		if (on) {
			double v = Math.max(volts, 0);
			double target = v < 1 ? MOST_OHMS : Math.max(v * v / need, v / mostAmps);
			ohms = Math.max(LEAST_OHMS, Math.min(MOST_OHMS, ohms + (target - ohms) * 0.5));
			load.setResistance(ohms);
		}
		if (load.getState() != on)
			load.setState(on);
	}

	/** Reads what it drew, after Power Grid's tick, and the voltage across its terminals. */
	public void measure(SwitchedWire load, @Nullable OwnedFloatingNode a, @Nullable OwnedFloatingNode b) {
		double power = load.getState() ? load.power() : 0;
		watts = Double.isFinite(power) && power > 0 ? (float) power : 0;
		volts = a == null || b == null ? 0 : (float) Math.abs(a.getVoltage() - b.getVoltage());
	}

	public float watts() {
		return watts;
	}

	public float volts() {
		return volts;
	}

	/** What a client is told. */
	public void shown(float watts, float volts) {
		this.watts = watts;
		this.volts = volts;
	}

	public void write(CompoundTag tag) {
		tag.putDouble("Ohms", ohms);
	}

	public void read(CompoundTag tag) {
		ohms = tag.contains("Ohms") ? tag.getDouble("Ohms") : START_OHMS;
	}
}
