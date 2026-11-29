package com.mcremix.car.physics;

/**
 * The off-roader's numbers (0.48.0), as a lifted, open-topped four-by-four with a turbo diesel is built; in 0.49.1 on
 * tyres two blocks tall (Taran: big enough that rolling up blocky hills doesn't look jarring), set wide to stay up.
 * Lengths are metres (a block is a metre), masses kilograms, forces newtons, torques newton-metres.
 * <p>
 * The body frame has its origin at the centre of mass, +x to the car's left, +y up and +z forward; the world's y is up.
 * The car's own collision box spans the body from just under its frame rails to the top of its roll bar and from
 * bumper to bumper, tyres included; under it the wheels stand on the ground through their springs.
 */
public final class CarSpec {
	public static final CarSpec OFF_ROADER = new CarSpec();

	// ---------------------------------------------------------------- the body
	/** Empty, with a full tank. Each rider adds {@link #RIDER_MASS}. */
	public final double mass = 2400;
	public static final double RIDER_MASS = 80;
	/** Moments of inertia about the body's x (pitch), y (yaw) and z (roll) axes. */
	public final double pitchInertia = 3400, yawInertia = 4200, rollInertia = 1500;
	/** The collision box, in the body frame. */
	public final double halfWidth = 1.47, boxBottom = -0.24, boxTop = 1.43, boxFront = 2.20, boxBack = -2.35;
	/** Drag area (drag coefficient times frontal area), m². */
	public final double dragArea = 2.3;

	// ---------------------------------------------------------------- the wheels and springs
	/** Half the distance between the left and right tyres' middles. */
	public final double halfTrack = 1.17;
	/** How far ahead of the centre of mass the front axle is, and behind it the rear. */
	public final double frontAxle = 1.175, rearAxle = -1.325;
	/** The wheel's middle at the top of its travel, below the centre of mass. */
	public final double hardpointY = -0.16;
	public final double wheelRadius = 1.0, wheelWidth = 0.60;
	/** The wheel's own inertia about its axle, tyre and rim. */
	public final double wheelInertia = 40;
	/** How far a wheel moves on its spring, from full droop up to the bump stop. */
	public final double travel = 0.40;
	/** Spring rates, front and rear, and how far in the springs sit at rest with no riders, from full droop. */
	public final double frontSpring = 39000, rearSpring = 34000, restCompression = 0.16;
	/**
	 * Where the rubber bump stop starts, as compression, its stiffness (force over compression squared), and the share
	 * of its push it gives back as it lets go: rubber soaks up a hard landing.
	 */
	public final double bumpStop = 0.32, bumpStopRate = 5.2e6, bumpStopReturn = 0.4;
	/**
	 * Past full compression: metal on metal, the tyre squashing and the frame flexing, which give back little; the tall
	 * tyre's sidewall soaks up the speed of a hard hit (0.49.1), so bottoming at speed lifts the car rather than kicks it.
	 */
	public final double hardStop = 780000, hardStopDamping = 2000, hardStopReturn = 0.25;
	/** Damping in bump and rebound below the knee, the knee itself in m/s, the slope above it as a share, and a cap. */
	public final double bumpDamping = 3400, reboundDamping = 5500, damperKnee = 0.25, damperHighShare = 0.33,
		damperCap = 23000;
	/** Anti-roll bars, front and rear: force per metre of difference in compression across the axle. */
	public final double frontAntiRoll = 15000, rearAntiRoll = 8000;
	/**
	 * How far above the ground the tyres' sideways and lengthways forces act on the body. Real tyres push at the
	 * ground; raising it half a metre stands for the roll centre a real suspension has (higher on these tall tyres),
	 * so that hard cornering alone tips the car only near its limit, and slopes and kerbs still can.
	 */
	public final double tyreForceHeight = 0.50;

	// ---------------------------------------------------------------- the tyres
	/** Lengthways slip stiffness and cornering stiffness, per newton of load (per unit slip, per radian). */
	public final double slipStiffness = 14, corneringStiffness = 10;
	/** Relaxation lengths, lengthways and sideways: how far a tyre rolls for its grip to build. */
	public final double relaxLength = 0.15, relaxWidth = 0.4;
	/** Damping of the tyre's tread, as a share of critical. */
	public final double treadDamping = 0.4;
	/** The grip a sliding tyre keeps, as a share of its peak. */
	public final double slidingGrip = 0.85;
	/**
	 * A tyre's grip on a block's edge, or on a staircase of them, as a share of the block's own: its lugs bite the
	 * edges, so it climbs blocky hills steeper than the surface alone would let it (0.49.1).
	 */
	public final double edgeGrip = 1.3;

	// ---------------------------------------------------------------- the engine and gearbox
	public final double idleRpm = 750, stallRpm = 2000, redlineRpm = 4300;
	/** Torque at full throttle, Nm, at each rpm in {@link #torqueRpm}. */
	public final double[] torqueRpm = { 0, 700, 1000, 1400, 1700, 2600, 3200, 3800, 4200, 4500 };
	public final double[] torqueNm = { 205, 285, 395, 555, 620, 620, 575, 485, 405, 340 };
	/** The engine's own inertia, flywheel and crank. */
	public final double engineInertia = 0.3;
	/** Forward gears, reverse, the final drive and the driveline's efficiency. */
	public final double[] gears = { 3.5, 2.2, 1.5, 1.12, 0.85 };
	public final double reverseGear = 3.4, finalDrive = 9.1, efficiency = 0.88;
	/** The torque converter's torque ratio at stall, falling to 1 at {@link #couplingRatio} turbine over pump speed. */
	public final double stallTorqueRatio = 1.8, couplingRatio = 0.85;
	/** Road speeds (km/h) to shift up from each gear, lightly and at full throttle; down {@link #shiftGap} below. */
	public final double[] shiftLight = { 16, 30, 45, 62 }, shiftFull = { 32, 55, 80, 100 };
	public final double shiftGap = 10, shiftTime = 0.3;
	/** Top speed (m/s) forward, held by the governor, and in reverse. */
	public final double topSpeed = 29.2, reverseTopSpeed = 7;
	/** Limited-slip coupling across each axle and between them, Nm per rad/s of difference. */
	public final double limitedSlip = 160;

	// ---------------------------------------------------------------- brakes and steering
	public final double frontBrake = 8100, rearBrake = 5200, handbrake = 8700;
	/** The steering's lock at a crawl, and the speed (m/s) at which it is down to half. */
	public final double maxSteer = Math.toRadians(35), steerHalfSpeed = 14;
	/** How fast the wheel turns toward full lock, and back to straight, as shares of full lock a second. */
	public final double steerRate = 2.6, steerReturn = 4.5;

	// ---------------------------------------------------------------- fuel and water
	/** mB of diesel the tank holds, and mB burnt a second idling and for each kW made. */
	public final double tank = 2000, idleBurn = 0.01, burnPerKw = 0.0028;
	/** The engine's air intake, body frame: under water it stalls. */
	public final double intakeY = 0.55, intakeZ = 1.45;
	/** How much of the water it displaces holds it up: an open car fills. */
	public final double buoyancyShare = 0.3;

	private CarSpec() {}

	public double spring(boolean front) {
		return front ? frontSpring : rearSpring;
	}

	/** Each spring's preload, so the car sits {@link #restCompression} into its travel with no riders aboard. */
	public double preload(boolean front, double gravity) {
		double wheelbase = frontAxle - rearAxle;
		double share = front ? -rearAxle / wheelbase : frontAxle / wheelbase;
		return mass * gravity * share / 2 - spring(front) * restCompression;
	}

	/** How high the centre of mass stands over flat ground at rest. */
	public double restHeight() {
		return wheelRadius - (hardpointY - (travel - restCompression));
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
		return 18 + 0.01 * rpm + 3e-6 * rpm * rpm;
	}
}
