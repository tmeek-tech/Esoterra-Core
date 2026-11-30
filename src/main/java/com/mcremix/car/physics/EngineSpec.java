package com.mcremix.car.physics;

/**
 * An engine the off-roader carries, and the gearing it is matched to (0.55.0, Taran: "Can you add gasoline engines and
 * have one visible on the hood of the off-roader?"). The car's gearbox, torque converter and tank are its own
 * ({@link CarSpec}); its engine's speeds, torque, thirst, final drive, shift points and top speed are here.
 * <ul>
 * <li>{@link #DIESEL}: the turbo diesel it was built with (0.48.0, faster in 0.53.3): pulls hard low down and goes far on
 * a tank.</li>
 * <li>{@link #GASOLINE}: the gasoline engine block's V6, sat down in the hood with its pistons in sight (0.61.0; in
 * 0.55.0 a supercharged V8 whose blower stood up through it, its numbers kept), revving half as high again, geared
 * shorter: quicker off the line and at speed and faster flat out, thirstier at it. It weighs what the diesel does; a
 * lighter one reared and tipped over more on blocky hills.</li>
 * </ul>
 * Speeds are rpm, torques newton-metres, fuel mB.
 */
public final class EngineSpec {
	public static final EngineSpec DIESEL = new EngineSpec(750, 2000, 4300,
		// in 0.53.3 (Taran: "make offroaders faster") a bigger turbo's: the same as before to 1,700 rpm, where it
		// climbs and crawls, and above it a peak a third higher (820 Nm, from 620), held further up the revs
		new double[] { 0, 700, 1000, 1400, 1700, 2600, 3200, 3800, 4200, 4500 },
		new double[] { 205, 285, 395, 555, 640, 760, 820, 760, 660, 520 }, 0.3, 9.1,
		// since 0.53.3 it holds each gear to its strongest revs, near 3,300 rpm
		new double[] { 18, 34, 52, 72 }, new double[] { 38, 64, 94, 122 }, 40, 0.01, 0.0028, 18, 0.01, 3e-6);

	/**
	 * Its torque builds to a broad peak of 700 Nm at 4,300 rpm and holds most of it to 6,000:
	 * about 360 kW against the diesel's 300. It is geared a third shorter, so it pulls away as hard as the diesel at the
	 * wheels for all its weaker low end, runs to about 160 km/h, and burns about a third more for each kW.
	 */
	public static final EngineSpec GASOLINE = new EngineSpec(800, 2600, 6400,
		new double[] { 0, 800, 1500, 2500, 3500, 4300, 5000, 5800, 6200, 6600 },
		new double[] { 180, 300, 420, 560, 660, 700, 680, 600, 520, 380 }, 0.22, 12,
		new double[] { 22, 40, 62, 88 }, new double[] { 52, 84, 120, 150 }, 45, 0.012, 0.0036, 14, 0.008, 2e-6);

	public final double idleRpm, stallRpm, redlineRpm;
	/** Torque at full throttle, Nm, at each rpm in {@link #torqueRpm}. */
	public final double[] torqueRpm, torqueNm;
	/** The engine's own inertia, flywheel and crank. */
	public final double engineInertia;
	/** The final drive the gearbox turns its wheels through. */
	public final double finalDrive;
	/** Road speeds (km/h) to shift up from each gear, lightly and at full throttle ({@link Drivetrain#shift}). */
	public final double[] shiftLight, shiftFull;
	/** Top speed (m/s) forward, held by the governor. */
	public final double topSpeed;
	/** mB of fuel burnt a second idling, and for each kW made. */
	public final double idleBurn, burnPerKw;
	/** Its own drag, Nm: a constant, and parts that grow with its speed and its speed squared. */
	private final double dragBase, dragLinear, dragSquare;

	private EngineSpec(double idleRpm, double stallRpm, double redlineRpm, double[] torqueRpm,
		double[] torqueNm, double engineInertia, double finalDrive, double[] shiftLight, double[] shiftFull,
		double topSpeed, double idleBurn, double burnPerKw, double dragBase, double dragLinear, double dragSquare) {
		this.idleRpm = idleRpm;
		this.stallRpm = stallRpm;
		this.redlineRpm = redlineRpm;
		this.torqueRpm = torqueRpm;
		this.torqueNm = torqueNm;
		this.engineInertia = engineInertia;
		this.finalDrive = finalDrive;
		this.shiftLight = shiftLight;
		this.shiftFull = shiftFull;
		this.topSpeed = topSpeed;
		this.idleBurn = idleBurn;
		this.burnPerKw = burnPerKw;
		this.dragBase = dragBase;
		this.dragLinear = dragLinear;
		this.dragSquare = dragSquare;
	}

	/** Torque at full throttle at {@code rpm}. */
	public double torque(double rpm) {
		if (rpm <= torqueRpm[0])
			return torqueNm[0];
		for (int i = 1; i < torqueRpm.length; i++)
			if (rpm <= torqueRpm[i]) {
				double t = (rpm - torqueRpm[i - 1]) / (torqueRpm[i] - torqueRpm[i - 1]);
				return torqueNm[i - 1] + (torqueNm[i] - torqueNm[i - 1]) * t;
			}
		return torqueNm[torqueNm.length - 1];
	}

	/** The engine's own drag, Nm, at {@code rpm}: what slows the car with the throttle shut. */
	public double engineDrag(double rpm) {
		return dragBase + dragLinear * rpm + dragSquare * rpm * rpm;
	}
}
