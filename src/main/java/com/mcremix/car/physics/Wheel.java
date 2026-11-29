package com.mcremix.car.physics;

import org.joml.Vector3d;

/** One wheel: where it hangs, and what its spring, tyre and axle are doing. */
public final class Wheel {
	public static final int FRONT_LEFT = 0, FRONT_RIGHT = 1, REAR_LEFT = 2, REAR_RIGHT = 3;

	public final int index;
	public final boolean front, left;
	/** The top of its travel, in the body frame. */
	public final double hardX, hardY, hardZ;

	/** Whether it is on the car at all: a car short of a wheel stands on its hub's stub there. */
	public boolean fitted = true;
	/** Hardpoint to the wheel's middle, down the body's up axis: 0 at the bump stop, the spec's travel at full droop. */
	public double extension;
	/** How far in the spring is, from full droop; past the travel it is metal on metal. */
	public double compression;
	public boolean grounded;
	/** Spin about its axle, rad/s, positive rolling forward; and the angle it has turned, for drawing. */
	public double spin, angle;
	/** Steering angle, rad, positive to the car's left. */
	public double steer;
	/** The tread's deflection lengthways and sideways, and whether it is sliding. */
	public double treadX, treadY;
	public boolean sliding;
	/** Wheel load (N), the lengthways and sideways forces it last gave (N), and its slip, for effects and sounds. */
	public double load, forceX, forceY, slipSpeed;
	/** How fast the ground passes under it, along its heading. */
	public double forwardSpeed;
	/** What it stands on, and the block that is. */
	public Surface surface = Surface.DIRT;
	public int groundX, groundY, groundZ;

	// this substep's contact
	final Vector3d centre = new Vector3d(), contact = new Vector3d(), normal = new Vector3d(0, 1, 0);
	/** The ground's last push on the body along the body's up axis that the tyre itself made (N). */
	double tyreLift;
	double springForce;
	/** The height the ground held its middle at last substep (NaN off the ground), and where its middle was. */
	public double held = Double.NaN, lastX, lastZ;
	/** How far past its hard stop (and the few centimetres that stop gives) it is squashed, upwards in the world. */
	public double bottomed;

	Wheel(int index, CarSpec spec) {
		this.index = index;
		front = index < 2;
		left = index % 2 == 0;
		hardX = left ? spec.halfTrack : -spec.halfTrack;
		hardY = spec.hardpointY;
		hardZ = front ? spec.frontAxle : spec.rearAxle;
		extension = spec.travel - spec.restCompression;
		compression = spec.restCompression;
	}

	/** Its middle's height below the body's centre of mass, in the body frame, as it hangs now. */
	public double centreY() {
		return hardY - extension;
	}

	public void copyFrom(Wheel o) {
		extension = o.extension;
		compression = o.compression;
		grounded = o.grounded;
		spin = o.spin;
		angle = o.angle;
		steer = o.steer;
		treadX = o.treadX;
		treadY = o.treadY;
		sliding = o.sliding;
		held = o.held;
		lastX = o.lastX;
		lastZ = o.lastZ;
	}
}
