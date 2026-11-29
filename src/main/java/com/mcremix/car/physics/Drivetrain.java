package com.mcremix.car.physics;

/**
 * The engine, torque converter and automatic gearbox (0.48.0). The engine's speed follows the wheels through the gears
 * once the converter couples; below that the converter slips, letting the engine rev toward its stall speed with the
 * throttle and multiplying its torque, as a real one does pulling away. Shifts are by road speed and throttle, and cut
 * the drive for a moment.
 */
public final class Drivetrain {
	/** -1 reverse, 0 neutral, 1 to 5 forward. */
	public int gear = 1;
	public double rpm;
	public boolean running;
	/** Seconds left of a shift under way. */
	public double shifting;
	/** Whether the converter is coupled, so the engine's inertia is felt at the wheels. */
	public boolean coupled;
	/** kW the engine is making, for fuel. */
	public double power;
	/** The throttle the engine got this substep, after the governor and the shifts, 0 to 1. */
	public double throttle;

	private final CarSpec spec;

	Drivetrain(CarSpec spec) {
		this.spec = spec;
		rpm = spec.idleRpm;
	}

	/** The gear's ratio from engine to wheel, signed: negative in reverse, 0 in neutral. */
	public double ratio() {
		if (gear == 0)
			return 0;
		double g = gear < 0 ? -spec.reverseGear : spec.gears[gear - 1];
		return g * spec.finalDrive;
	}

	/**
	 * Torque at all four wheels together, from {@code wheelSpin} (the driven wheels' mean spin, rad/s) and
	 * {@code throttle} (0 to 1). Updates the engine's speed and power.
	 */
	double torque(double wheelSpin, double throttle, double dt) {
		shifting = Math.max(0, shifting - dt);
		double ratio = ratio();
		if (!running || ratio == 0) {
			coupled = false;
			power = 0;
			this.throttle = 0;
			double target = running ? spec.idleRpm + throttle * (spec.redlineRpm - spec.idleRpm) * 0.6 : 0;
			rpm += (target - rpm) * Math.min(1, dt * 4);
			return 0;
		}
		double effective = throttle * (shifting > 0 ? 0.3 : 1);
		// it idles in gear: a little torque goes through the converter even with the throttle shut
		double fuel = Math.max(effective, 0.06);
		this.throttle = effective;
		double turbine = wheelSpin * ratio * 60 / (2 * Math.PI); // rpm
		double free = spec.idleRpm + effective * (spec.stallRpm - spec.idleRpm);
		double engine, out;
		if (turbine >= free * spec.couplingRatio && turbine >= spec.idleRpm) {
			// coupled: the engine turns with the wheels, driving or braking them
			coupled = true;
			engine = turbine;
			double t = effective > 0.01 ? spec.torque(engine) * effective : 0;
			if (engine > spec.redlineRpm)
				t = 0;
			out = t - spec.engineDrag(engine);
			power = Math.max(0, t) * engine * 2 * Math.PI / 60 / 1000;
		} else {
			coupled = false;
			engine = free;
			double speedRatio = Math.max(0, turbine) / engine;
			double torqueRatio = speedRatio < spec.couplingRatio
				? spec.stallTorqueRatio - (spec.stallTorqueRatio - 1) * speedRatio / spec.couplingRatio : 1;
			double t = spec.torque(engine) * fuel;
			out = t * torqueRatio;
			power = t * engine * 2 * Math.PI / 60 / 1000;
		}
		rpm += (engine - rpm) * Math.min(1, dt * 30);
		return out * ratio * spec.efficiency;
	}

	/** Picks the gear for the road speed (m/s, forward positive) and throttle, as an automatic does. */
	void shift(double speed, double throttle) {
		if (gear < 1)
			return;
		double kmh = speed * 3.6;
		double share = Math.min(1, Math.max(0, (throttle - 0.3) / 0.7));
		if (gear < 5) {
			double up = spec.shiftLight[gear - 1] + (spec.shiftFull[gear - 1] - spec.shiftLight[gear - 1]) * share;
			if (kmh > up) {
				gear++;
				shifting = spec.shiftTime;
				return;
			}
		}
		if (gear > 1) {
			double up = spec.shiftLight[gear - 2] + (spec.shiftFull[gear - 2] - spec.shiftLight[gear - 2]) * share;
			if (kmh < up - spec.shiftGap) {
				gear--;
				shifting = spec.shiftTime * 0.7;
			}
		}
	}
}
