package com.mcremix.car.physics;

import org.joml.Vector3d;

/**
 * The off-roader's physics (0.48.0), stepped a tick at a time in {@link #SUBSTEPS} substeps.
 * <p>
 * The body is a rigid body of the car's mass and inertia. Each wheel hangs from the body on a spring, damper and bump
 * stop along the body's up axis, standing on the ground {@link GroundProbe} finds under it, and pushes the body with
 * the ground's whole reaction where its tyre touches: the spring's load against the ground's slope, and the tyre's
 * grip. A tyre grips through its tread, which stretches as the tyre slips and relaxes as it rolls, so it holds a car
 * still on a slope, builds grip with slip at speed, and slides past what the surface allows, keeping less. Each
 * wheel's spin is its own, driven through the gears, braked, and turned by the ground's push on its tread, solved
 * implicitly with it so that a light wheel stays steady. The body's box meets the blocks around it as
 * {@link BodyCollision} finds. Air drags it, water slows and lifts it a little and drowns its engine.
 * <p>
 * It is bottom heavy (0.53.3): its centre of mass sits low, and tipped past what its springs can hold, against the
 * ground and nearly still, it rolls back onto its wheels as if a weighted keel hung under it ({@link #righting}).
 */
public final class CarSim {
	public static final int SUBSTEPS = 10;
	public static final double TICK = 0.05;
	private static final double DT = TICK / SUBSTEPS;
	/** The spring's gravity: the springs are set up on Earth, so on the moon the car rides high. */
	private static final double EARTH = 9.81;
	private static final double AIR_DENSITY = 1.2, WATER_DENSITY = 1000;
	/** How fast the ground can rise under a wheel that isn't rolling (m/s), and a damper's fastest stroke. */
	private static final double RISE = 2, MAX_RATE = 5;
	/** How far past its travel a wheel's hard stop springs back; past that it is a solid stop. */
	private static final double HARD_STOP_REACH = 0.03;
	/** How fast the nose rising (rad/s) with the front wheels off the ground makes traction control lift off. */
	private static final double REARING = 0.3;
	/** The speed (m/s) under which traction control leaves the throttle be. */
	private static final double CRAWL = 3;
	/**
	 * How far up the body's up axis points (its cosine from the sky) for its springs to start holding it and to hold it
	 * fully: tipped further they lie too flat to hold it up. Tipped past {@link #SOLID_TYRES}, its tyres meet the ground
	 * as solid wheels instead.
	 */
	private static final double HOLD_FROM = 0.3, HOLD_FULL = 0.45, SOLID_TYRES = 0.45;
	/**
	 * Righting: how far up its up axis points for the keel to start pulling and to pull fully, the fastest it rolls it
	 * back (rad/s) and the fastest the car may be going for it to (m/s).
	 */
	private static final double RIGHTING_FROM = 0.65, RIGHTING_FULL = 0.45, RIGHTING_SPIN = 1.5, RIGHTING_SPEED = 4;
	/**
	 * Slower than this (m/s) with no foot on anything, it holds itself still on its brakes, rather than creeping on in
	 * gear, as it would from let go any faster: since 0.53.3 above the 1 m/s where a held brake turns to reverse, so
	 * letting go of the brake as it comes to a stop always holds it (it was 0.6, and a car let go between the two crept
	 * off at 9 km/h).
	 */
	private static final double HOLD_SPEED = 1.5;

	public final CarSpec spec;
	public final RigidBody body = new RigidBody();
	public final Wheel[] wheels = new Wheel[4];
	public final Drivetrain drive;
	private final GroundProbe probe = new GroundProbe();
	private final BodyCollision collision;

	// ---------------------------------------------------------------- what the driver asks
	/** Forward (W) positive, back (S) negative, -1 to 1. */
	public double inputForward;
	/** Left positive, -1 to 1. */
	public double inputSteer;
	public boolean inputHandbrake;
	/** No one at the wheel: parked, in gear with the brakes on. */
	public boolean parked = true;
	/** Whether someone is at the wheel to keep the engine running, and whether it has an engine. */
	public boolean driver, engine = true;

	/** The engine it carries, or would: the diesel unless told ({@link #fitEngine}). */
	public EngineSpec engineSpec() {
		return drive.engine();
	}

	/** Fits {@code spec}'s engine; a running engine of the other kind stops. */
	public void fitEngine(EngineSpec spec) {
		drive.engine(spec);
	}

	// ---------------------------------------------------------------- what it does
	/** The steering, -1 to 1, as the wheel has been turned so far. */
	public double steer;
	public double throttle, brake;
	/** mB of fuel in the tank, its power share (diesel 1, kerosene less) and what this tick burnt. */
	public double fuel;
	public double fuelPower = 1;
	public double burnt;
	/** Riders and cargo, kg. */
	public double extraMass;
	/** This tick's hardest hit: the body's speed into what it met, and its change of velocity over the tick but for
	 * gravity, m/s. */
	public double impact, jolt;
	/** How deep the water stands over the body's bottom, and whether it covers the engine's air intake. */
	public double waterDepth;
	public boolean flooded;
	/** Ticks spent still, and whether it has stopped working itself out until something disturbs it. */
	public int stillTicks;
	public boolean asleep;
	/** Speed along its heading this tick, m/s. */
	public double forwardSpeed;

	/** Traction control: the share of the throttle it lets through, eased off while the wheels spin up. */
	public double traction = 1;

	private double waterLevel = Double.NEGATIVE_INFINITY;
	/**
	 * How much of their push its springs give, tipped as it is this substep, and how far below its middle a tyre meets
	 * flat ground: its radius, and less tipped far over, down to half its width lying on its side.
	 */
	private double hold = 1, tyreReach;
	/** kJ the engine made this tick. */
	private double energy;
	/** Each wheel's drive torque, its brakes' (which anti-lock can ease off) and its handbrake's and parking lock's. */
	private final double[] driveTorque = new double[4], brakeTorque = new double[4], lockTorque = new double[4];

	private final Vector3d hard = new Vector3d(), up = new Vector3d(), centre = new Vector3d(), fw = new Vector3d(),
		f = new Vector3d(), l = new Vector3d(), v = new Vector3d(), force = new Vector3d(), at = new Vector3d(),
		tmp = new Vector3d(), before = new Vector3d(), axis = new Vector3d();

	public CarSim(CarSpec spec) {
		this.spec = spec;
		for (int i = 0; i < 4; i++)
			wheels[i] = new Wheel(i, spec);
		drive = new Drivetrain(spec);
		collision = new BodyCollision(spec);
		body.massOffset.set(0, spec.massY, 0);
		updateMass();
	}

	/**
	 * Sets the car down facing {@code yaw} (Minecraft's: degrees, 0 south, 90 west) with its middle over {@code x, z},
	 * on the ground its wheels find near {@code y}: tilted to it, and sitting on its springs.
	 */
	public void place(CarWorld world, double x, double y, double z, float yaw) {
		double r = spec.wheelRadius, rest = spec.travel - spec.restCompression;
		body.rot.identity().rotateY(Math.toRadians(-yaw));
		body.pos.set(x, y + restHeight(), z);
		body.vel.zero();
		body.spin.zero();
		body.updateFrame();
		double[] ground = new double[4];
		for (Wheel w : wheels) {
			body.pointToWorld(w.hardX, w.hardY, w.hardZ, hard);
			ground[w.index] = probe.probe(world, hard.x, y + 1 + r, hard.z, r, 3, 0, 0) ? probe.height : y + r;
		}
		// tilted to the ground under its wheels
		double front = (ground[0] + ground[1]) / 2, rear = (ground[2] + ground[3]) / 2;
		double left = (ground[0] + ground[2]) / 2, right = (ground[1] + ground[3]) / 2;
		double pitch = Math.atan2(front - rear, spec.frontAxle - spec.rearAxle);
		double roll = Math.atan2(left - right, 2 * spec.halfTrack);
		body.rot.rotateX(-pitch).rotateZ(roll);
		body.updateFrame();
		// as high as puts its wheels at rest on it, on average, and none into its bump stop
		double sum = 0;
		for (Wheel w : wheels)
			sum += ground[w.index] - body.toWorld(w.hardX, w.hardY - rest, w.hardZ, tmp).y;
		body.pos.y = sum / 4;
		up(up);
		double raise = 0;
		for (Wheel w : wheels) {
			body.pointToWorld(w.hardX, w.hardY, w.hardZ, hard);
			raise = Math.max(raise, spec.travel - (hard.y - ground[w.index]) / up.y - spec.bumpStop);
		}
		body.pos.y += raise * up.y;
		for (Wheel w : wheels) {
			body.pointToWorld(w.hardX, w.hardY, w.hardZ, hard);
			w.extension = Math.max(0, Math.min(spec.travel, (hard.y - ground[w.index]) / up.y));
			w.compression = spec.travel - w.extension;
			w.spin = 0;
			w.treadX = w.treadY = 0;
			w.held = Double.NaN;
		}
		wake();
	}

	/** How high its body frame's origin stands over flat ground at rest. */
	public double restHeight() {
		return spec.restHeight();
	}

	public void updateMass() {
		double share = (spec.mass + extraMass) / spec.mass;
		body.setMass(spec.mass + extraMass, spec.pitchInertia * share, spec.yawInertia * share,
			spec.rollInertia * share);
	}

	public void wake() {
		asleep = false;
		stillTicks = 0;
	}

	/** Its heading in the world, flattened: the way it points. */
	public Vector3d forward(Vector3d dest) {
		return body.toWorld(0, 0, 1, dest);
	}

	public Vector3d up(Vector3d dest) {
		return body.toWorld(0, 1, 0, dest);
	}

	/** Steps a tick. */
	public void tick(CarWorld world) {
		burnt = 0;
		impact = 0;
		jolt = 0;
		if (driver && (inputForward != 0 || inputSteer != 0 || inputHandbrake))
			wake();
		if (asleep) {
			body.vel.zero();
			body.spin.zero();
			return;
		}
		updateMass();
		forward(tmp);
		forwardSpeed = body.vel.dot(tmp);
		controls();
		water(world);
		drive.running = driver && engine && fuel > 0 && fuelPower > 0 && world.air() && !flooded;
		before.set(body.vel);
		energy = 0;
		double g = world.gravity();
		for (int s = 0; s < SUBSTEPS; s++)
			substep(world, g);
		jolt = tmp.set(body.vel).sub(before).add(0, g * TICK, 0).length();
		drive.shift(forwardSpeed, throttle);
		settle();
	}

	// ---------------------------------------------------------------- the driver's controls

	private void controls() {
		// the steering wheel turns at a hand's pace, and back faster
		double target = parked ? 0 : Math.max(-1, Math.min(1, inputSteer));
		double rate = target != 0 && (steer == 0 || Math.signum(target) == Math.signum(steer)) ? spec.steerRate
			: spec.steerReturn;
		steer += Math.max(-rate * TICK, Math.min(rate * TICK, target - steer));
		double speed = Math.abs(forwardSpeed);
		double lock = spec.maxSteer / (1 + (speed / spec.steerHalfSpeed) * (speed / spec.steerHalfSpeed));
		double angle = steer * lock;
		// Ackermann: the inner wheel turns tighter
		double wheelbase = spec.frontAxle - spec.rearAxle;
		double inner = angle, outer = angle;
		if (Math.abs(angle) > 1e-4) {
			double radius = wheelbase / Math.tan(Math.abs(angle));
			inner = Math.atan(wheelbase / (radius - spec.halfTrack)) * Math.signum(angle);
			outer = Math.atan(wheelbase / (radius + spec.halfTrack)) * Math.signum(angle);
		}
		// turning left (positive), the left wheel is inside
		wheels[Wheel.FRONT_LEFT].steer = angle > 0 ? inner : outer;
		wheels[Wheel.FRONT_RIGHT].steer = angle > 0 ? outer : inner;
		wheels[Wheel.REAR_LEFT].steer = 0;
		wheels[Wheel.REAR_RIGHT].steer = 0;

		throttle = 0;
		brake = 0;
		if (parked || !driver)
			return;
		double in = Math.max(-1, Math.min(1, inputForward));
		if (in > 0) {
			if (forwardSpeed < -1)
				brake = in;
			else {
				if (drive.gear <= 0)
					drive.gear = 1;
				throttle = in;
			}
		} else if (in < 0) {
			if (forwardSpeed > 1)
				brake = -in;
			else {
				drive.gear = -1;
				throttle = -in;
			}
		} else if (Math.abs(forwardSpeed) < HOLD_SPEED)
			brake = 0.5; // holds it still with no foot on anything
		// the governor
		if (drive.gear > 0 && forwardSpeed > drive.engine().topSpeed - 2)
			throttle *= Math.max(0, Math.min(1, (drive.engine().topSpeed - forwardSpeed) / 2));
		if (drive.gear < 0 && -forwardSpeed > spec.reverseTopSpeed - 1)
			throttle *= Math.max(0, Math.min(1, spec.reverseTopSpeed - -forwardSpeed));
		throttle *= fuelPower;
	}

	// ---------------------------------------------------------------- water

	private void water(CarWorld world) {
		waterDepth = 0;
		flooded = false;
		waterLevel = Double.NEGATIVE_INFINITY;
		Vector3d p = body.pos;
		int bx = (int) Math.floor(p.x), bz = (int) Math.floor(p.z);
		int y0 = (int) Math.floor(p.y + spec.boxBottom) - 1, y1 = (int) Math.floor(p.y + spec.boxTop) + 1;
		for (int y = y0; y <= y1; y++) {
			double h = world.water(bx, y, bz);
			if (h > 0)
				waterLevel = y + h;
			else if (waterLevel > Double.NEGATIVE_INFINITY)
				break;
		}
		if (waterLevel == Double.NEGATIVE_INFINITY)
			return;
		body.pointToWorld(0, spec.boxBottom, 0, tmp);
		waterDepth = Math.max(0, waterLevel - tmp.y);
		body.pointToWorld(0, spec.intakeY, spec.intakeZ, tmp);
		flooded = waterLevel > tmp.y;
	}

	private void waterForces() {
		if (waterLevel == Double.NEGATIVE_INFINITY)
			return;
		double height = spec.boxTop - spec.boxBottom;
		double area = 2 * spec.halfWidth * (spec.boxFront - spec.boxBack) / 9;
		for (int i = 0; i < 3; i++)
			for (int k = 0; k < 3; k++) {
				double x = (i - 1) * spec.halfWidth;
				double z = k == 0 ? spec.boxBack : k == 1 ? (spec.boxBack + spec.boxFront) / 2 : spec.boxFront;
				body.pointToWorld(x, spec.boxBottom, z, at);
				double depth = Math.min(height, waterLevel - at.y);
				if (depth <= 0)
					continue;
				// lifted by what it displaces, though an open car fills
				force.set(0, WATER_DENSITY * 9.81 * depth * area * spec.buoyancyShare, 0);
				at.y += depth / 2;
				body.addForceAt(force, at);
				// and dragged hard through it
				body.velocityAt(at, v);
				double speed = v.length();
				force.set(v).mul(-0.5 * WATER_DENSITY * 0.9 * depth * Math.sqrt(area) * speed - 400 * depth);
				body.addForceAt(force, at);
			}
	}

	// ---------------------------------------------------------------- a substep

	private void substep(CarWorld world, double g) {
		RigidBody b = body;
		b.clearForces();
		b.addForce(force.set(0, -b.mass * g, 0));
		if (world.air()) {
			double speed = b.vel.length();
			b.addForce(force.set(b.vel).mul(-0.5 * AIR_DENSITY * spec.dragArea * speed));
		}
		waterForces();

		b.toWorld(0, 1, 0, up);
		hold = smooth((up.y - HOLD_FROM) / (HOLD_FULL - HOLD_FROM));
		double camber = Math.min(1, Math.abs(b.toWorld(1, 0, 0, tmp).y));
		tyreReach = Math.min(spec.wheelRadius,
			spec.wheelRadius * Math.sqrt(1 - camber * camber) + spec.wheelWidth / 2 * camber);
		for (Wheel w : wheels)
			suspension(w, world);
		antiRoll(wheels[Wheel.FRONT_LEFT], wheels[Wheel.FRONT_RIGHT], spec.frontAntiRoll * hold);
		antiRoll(wheels[Wheel.REAR_LEFT], wheels[Wheel.REAR_RIGHT], spec.rearAntiRoll * hold);
		righting(g);

		driveline();
		energy += drive.power * DT;
		boolean spinning = false;
		for (Wheel w : wheels)
			spinning |= tyre(w);
		// traction control eases the throttle while a driven wheel spins up, and gives it back as they grip (at a crawl
		// it leaves the throttle be: the drive goes to the wheels that grip, and easing off would stall a climb); and like
		// a driver it lifts off while the nose rears up with the front wheels off the ground, before the car goes over
		b.toWorld(1, 0, 0, tmp);
		boolean rearing = !wheels[Wheel.FRONT_LEFT].grounded && !wheels[Wheel.FRONT_RIGHT].grounded
			&& (wheels[Wheel.REAR_LEFT].grounded || wheels[Wheel.REAR_RIGHT].grounded) && b.spin.dot(tmp) < -REARING;
		if (rearing)
			traction = Math.max(0.05, traction - 12 * DT);
		else if (spinning && Math.abs(forwardSpeed) > CRAWL)
			traction = Math.max(0.05, traction - 3 * DT);
		else
			traction = Math.min(1, traction + 0.8 * DT);

		b.integrateForces(DT);
		collision.detect(b, world, wheels, up.y < SOLID_TYRES);
		for (Wheel w : wheels)
			if (w.bottomed > 0)
				collision.addBottomed(b.pointToWorld(w.hardX, w.hardY, w.hardZ, hard), w.bottomed);
		collision.solve(b, DT);
		impact = Math.max(impact, collision.impactSpeed);
		b.integratePose(DT);
		for (Wheel w : wheels)
			w.angle = (w.angle + w.spin * DT) % (2 * Math.PI);
	}

	private void suspension(Wheel w, CarWorld world) {
		RigidBody b = body;
		double r = tyreReach;
		b.pointToWorld(w.hardX, w.hardY, w.hardZ, hard);
		// a wheel off the ground, or gone, no longer holds the body up on its stop
		w.bottomed = 0;
		if (!w.fitted) {
			w.grounded = false;
			w.held = Double.NaN;
			w.springForce = w.load = w.tyreLift = 0;
			w.extension = spec.travel;
			w.compression = 0;
			w.centre.set(hard).fma(-w.extension, up);
			return;
		}
		centre.set(hard).fma(-w.extension, up);
		b.velocityAt(centre, v);
		boolean ground = up.y > HOLD_FROM
			&& probe.probe(world, centre.x, centre.y, centre.z, r, spec.travel + 0.6, v.x, v.z);
		// a tyre sinks a little into soft ground
		double held = probe.height - w.surface.sink();
		if (ground && !Double.isNaN(w.held)) {
			// the ground rises under a rolling wheel no steeper than a step's steepest slope: where it seems to jump,
			// as where one slope gives way to another, it ramps
			double mx = centre.x - w.lastX, mz = centre.z - w.lastZ;
			held = Math.min(held, w.held + GroundProbe.SLOPE * Math.sqrt(mx * mx + mz * mz) + RISE * DT);
		}
		w.lastX = centre.x;
		w.lastZ = centre.z;
		double length = ground ? (hard.y - held) / up.y : Double.MAX_VALUE;
		if (length > spec.travel) {
			// in the air, it drops to full droop
			w.held = Double.NaN;
			w.grounded = false;
			w.extension = Math.min(spec.travel, w.extension + 3 * DT);
			w.compression = spec.travel - w.extension;
			w.springForce = 0;
			w.load = 0;
			w.tyreLift = 0;
			w.centre.set(hard).fma(-w.extension, up);
			return;
		}
		w.held = held;
		double x = spec.travel - length;
		// how fast it is compressing, as far as a damper's shaft can move
		double rate = Math.max(-MAX_RATE, Math.min(MAX_RATE, (x - w.compression) / DT));
		boolean front = w.front;
		double fs = spec.preload(front, EARTH) + spec.spring(front) * Math.min(x, spec.travel);
		// the stops push their whole as they are squashed and less as they let go
		double letGo = Math.max(0, Math.min(1, (rate + 0.05) / 0.1));
		if (x > spec.bumpStop) {
			double in = Math.min(x, spec.travel) - spec.bumpStop;
			fs += spec.bumpStopRate * in * in * (spec.bumpStopReturn + (1 - spec.bumpStopReturn) * letGo);
		}
		if (x > spec.travel) {
			// the stop springs back only from its first few centimetres: deeper, as set down in the ground, the body
			// is pushed out without being thrown
			double in = Math.min(x - spec.travel, HARD_STOP_REACH);
			fs += spec.hardStop * in * (spec.hardStopReturn + (1 - spec.hardStopReturn) * letGo)
				+ spec.hardStopDamping * Math.max(0, rate);
			w.bottomed = Math.max(0, x - spec.travel - HARD_STOP_REACH) * up.y * hold;
		}
		fs += damper(rate);
		w.springForce = Math.max(0, fs) * hold;
		w.compression = x;
		w.extension = Math.max(0, Math.min(spec.travel, length));
		w.grounded = true;
		w.centre.set(hard).fma(-w.extension, up);
		w.normal.set(probe.nx, probe.ny, probe.nz);
		// where the tyre touches: under its middle as the ground holds it
		w.contact.set(w.centre.x, held, w.centre.z).fma(-r, w.normal);
		w.groundX = probe.blockX;
		w.groundY = probe.blockY;
		w.groundZ = probe.blockZ;
		w.surface = world.surface(probe.blockX, probe.blockY, probe.blockZ);
	}

	private double damper(double rate) {
		double c = rate > 0 ? spec.bumpDamping : spec.reboundDamping;
		double a = Math.abs(rate);
		double f = a <= spec.damperKnee ? c * a : c * spec.damperKnee + c * spec.damperHighShare * (a - spec.damperKnee);
		return Math.signum(rate) * Math.min(f, spec.damperCap);
	}

	private void antiRoll(Wheel left, Wheel right, double rate) {
		double d = (left.compression - right.compression) * rate;
		if (left.grounded)
			left.springForce = Math.max(0, left.springForce + d);
		if (right.grounded)
			right.springForce = Math.max(0, right.springForce - d);
	}

	/** Drive and brake torque at each wheel. */
	private void driveline() {
		double mean = 0;
		int fitted = 0;
		for (Wheel w : wheels)
			if (w.fitted) {
				mean += w.spin;
				fitted++;
			}
		mean = fitted > 0 ? mean / fitted : 0;
		double t = drive.torque(mean, throttle * traction, DT);
		// traction control: a wheel spinning up on the drive gets less of it, and the others more
		double spare = 0;
		int gripping = 0;
		for (Wheel w : wheels) {
			boolean spinning = w.grounded && w.sliding && w.spin * t > 0
				&& Math.abs(w.spin * spec.wheelRadius) > Math.abs(w.forwardSpeed) + 0.5;
			driveTorque[w.index] = spinning ? t / 4 * 0.5 : t / 4;
			if (spinning)
				spare += t / 4 * 0.5;
			else
				gripping++;
		}
		if (gripping > 0)
			for (Wheel w : wheels)
				if (driveTorque[w.index] == t / 4)
					driveTorque[w.index] += spare / gripping;
		// limited slip: torque from the faster wheel of a pair to the slower
		pair(Wheel.FRONT_LEFT, Wheel.FRONT_RIGHT);
		pair(Wheel.REAR_LEFT, Wheel.REAR_RIGHT);
		double front = (wheels[0].spin + wheels[1].spin) / 2, rear = (wheels[2].spin + wheels[3].spin) / 2;
		double centre = spec.limitedSlip * (front - rear) / 4;
		driveTorque[0] -= centre;
		driveTorque[1] -= centre;
		driveTorque[2] += centre;
		driveTorque[3] += centre;

		for (Wheel w : wheels) {
			brakeTorque[w.index] = brake * (w.front ? spec.frontBrake : spec.rearBrake);
			double lock = 0;
			if (inputHandbrake && !w.front && !parked)
				lock += spec.handbrake;
			if (parked)
				lock += 4000;
			lockTorque[w.index] = lock;
		}
	}

	private void pair(int a, int b) {
		double d = spec.limitedSlip * (wheels[a].spin - wheels[b].spin) / 2;
		driveTorque[a] -= d;
		driveTorque[b] += d;
	}

	/** The tyre's grip on the ground and its push on the body; whether it is spinning up under the drive. */
	private boolean tyre(Wheel w) {
		RigidBody b = body;
		double r = spec.wheelRadius;
		double ratio = drive.ratio();
		double inertia = spec.wheelInertia
			+ (drive.coupled ? drive.engine().engineInertia * ratio * ratio * spec.efficiency / 4 : 0);
		double drive = driveTorque[w.index];
		double service = brakeTorque[w.index], lock = lockTorque[w.index];
		if (!w.fitted) {
			w.spin = 0;
			w.sliding = false;
			w.forceX = w.forceY = w.slipSpeed = 0;
			return false;
		}
		if (!w.grounded) {
			double spin = w.spin + DT * drive / inertia;
			w.spin = brake(spin, (service + lock) * DT / inertia);
			w.treadX *= 0.5;
			w.treadY *= 0.5;
			w.sliding = false;
			w.forceX = w.forceY = 0;
			w.slipSpeed = 0;
			return false;
		}
		// the tyre's heading on the ground
		double s = Math.sin(w.steer), c = Math.cos(w.steer);
		b.toWorld(s, 0, c, fw);
		Vector3d n = w.normal;
		f.set(fw).fma(-fw.dot(n), n);
		double fl = f.length();
		if (fl < 1e-6)
			return false;
		f.div(fl);
		n.cross(f, l);
		b.velocityAt(w.contact, v);
		double vx = v.dot(f), vy = v.dot(l);

		// its load: the spring's push, against the ground's slope
		double nu = Math.max(0.35, n.dot(up));
		double load = Math.max(0, (w.springForce - w.tyreLift) / nu);
		w.load = load;
		Surface surface = w.surface;
		// on a block's edge, or a staircase of them, the tread bites
		double grip = surface.grip() * (w.normal.y < 0.995 ? spec.edgeGrip : 1);

		double cornerMass = b.mass / 4;
		double vroll = Math.abs(w.spin) * r;
		double kx = spec.slipStiffness * load / spec.relaxLength, ky = spec.corneringStiffness * load / spec.relaxWidth;
		double cx = 2 * spec.treadDamping * Math.sqrt(kx * cornerMass),
			cy = 2 * spec.treadDamping * Math.sqrt(ky * cornerMass);
		double dX = 1 + DT * vroll / spec.relaxLength, dY = 1 + DT * Math.max(vroll, Math.abs(vx)) / spec.relaxWidth;
		// sideways
		double treadY = (w.treadY + DT * vy) / dY;
		double fy = -ky * treadY - cy * (treadY - w.treadY) / DT;
		// lengthways, solved with the wheel's spin
		double a = (w.treadX + DT * vx) / dX, bb = -DT * r / dX;
		double k = kx + cx / DT;
		double f0 = -k * a + cx * w.treadX / DT, f1 = -k * bb;
		double roll = surface.rolling() * load * r * Math.tanh(w.spin * r / 0.3);
		double torque = drive - roll;
		// anti-lock: the brakes never ask more of the tyre than it can give lengthways, beside its sideways grip
		double peak = grip * load, side = Math.min(Math.abs(fy), peak);
		double tb = Math.min(service, 0.95 * r * Math.sqrt(peak * peak - side * side)) + lock;
		double effective = inertia + DT * r * f1;
		double spin = (inertia * w.spin + DT * (torque - r * f0)) / effective;
		spin = brake(spin, tb * DT / effective);
		double fx = f0 + f1 * spin;
		double treadX = a + bb * spin;

		double limit = (w.sliding ? grip * spec.slidingGrip : grip) * load;
		double total = Math.sqrt(fx * fx + fy * fy);
		if (total > limit && total > 1e-9) {
			double share = grip * spec.slidingGrip * load / total;
			fx *= share;
			fy *= share;
			w.sliding = true;
			treadX = kx > 1 ? -fx / kx : 0;
			treadY = ky > 1 ? -fy / ky : 0;
			// and let a wheel that has locked anyway spin back up
			if (Math.abs(vx) > 1 && Math.abs(w.spin * r) < 0.7 * Math.abs(vx))
				tb = Math.min(service, 0.95 * r * peak) * 0.2 + lock;
			spin = w.spin + DT * (torque - r * fx) / inertia;
			spin = brake(spin, tb * DT / inertia);
		} else
			w.sliding = false;
		w.treadX = treadX;
		w.treadY = treadY;
		w.spin = spin;
		w.forceX = fx;
		w.forceY = fy;
		w.slipSpeed = Math.sqrt((vx - spin * r) * (vx - spin * r) + vy * vy);
		w.forwardSpeed = vx;

		// the ground's whole push on the body, the tyre's part raised to the roll centre
		force.set(n).mul(load).fma(fx, f).fma(fy, l);
		tmp.set(f).mul(fx).fma(fy, l);
		w.tyreLift = tmp.dot(up);
		at.set(w.contact).fma(spec.tyreForceHeight, n);
		b.addForceAt(force, at);
		return w.sliding && drive * spin > 0 && Math.abs(spin * r) > Math.abs(vx) * 1.1 + 0.4;
	}

	/**
	 * Bottom heavy: tipped onto its side, nose, tail or roof against the ground, and all but still, it rolls back
	 * onto its wheels as if a keel weighted {@link CarSpec#keel} under it pulled it upright, no faster than
	 * {@link #RIGHTING_SPIN}. On its roof it goes over onto the side it leans to.
	 */
	private void righting(double g) {
		RigidBody b = body;
		double share = smooth((RIGHTING_FROM - up.y) / (RIGHTING_FROM - RIGHTING_FULL));
		if (share <= 0 || b.vel.lengthSquared() > RIGHTING_SPEED * RIGHTING_SPEED)
			return;
		boolean touching = collision.count() > 0;
		for (Wheel w : wheels)
			touching |= w.grounded;
		if (!touching)
			return;
		// the way up: its up axis toward the sky
		axis.set(-up.z, 0, up.x);
		if (axis.lengthSquared() < 0.25) {
			// all but upside down: over onto the side that is lower
			b.toWorld(1, 0, 0, tmp);
			tmp.mul(tmp.y < 0 ? -0.7 : 0.7).add(up);
			axis.set(-tmp.z, 0, tmp.x);
		}
		if (axis.lengthSquared() < 1e-9)
			return;
		axis.normalize();
		double faster = Math.max(0, Math.min(1, (RIGHTING_SPIN - b.spin.dot(axis)) / 0.5));
		b.addTorque(axis.mul(b.mass * g * spec.keel * share * faster));
	}

	/** 0 to 1, easing in and out. */
	private static double smooth(double t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	/** {@code spin} slowed by up to {@code stop} toward zero, never past it. */
	private static double brake(double spin, double stop) {
		if (stop <= 0)
			return spin;
		if (Math.abs(spin) <= stop)
			return 0;
		return spin - Math.signum(spin) * stop;
	}

	// ---------------------------------------------------------------- resting

	private void settle() {
		boolean still = parked && body.vel.lengthSquared() < 0.01 && body.spin.lengthSquared() < 0.01;
		stillTicks = still ? stillTicks + 1 : 0;
		if (stillTicks > 10) {
			asleep = true;
			body.vel.zero();
			body.spin.zero();
			for (Wheel w : wheels)
				w.spin = 0;
		}
	}

	/** Burns fuel for the tick just stepped; the caller takes {@link #burnt} from its tank. */
	public void burnFuel() {
		if (!drive.running)
			return;
		burnt = drive.engine().idleBurn * TICK + drive.engine().burnPerKw * energy;
		fuel = Math.max(0, fuel - burnt);
	}
}
