package com.mcremix.car.physics;

import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * A rigid body: where it is, how it is turned (body frame to world), how fast its centre of mass moves and how fast it
 * spins (in the world frame), and the forces gathered on it during a step. Inertia is diagonal in the body frame, about
 * the centre of mass, which sits {@link #massOffset} from the body frame's origin (0.53.3: below it, so a car can be
 * bottom heavy without its parts moving); it turns about that.
 */
public final class RigidBody {
	/** The body frame's origin in the world. */
	public final Vector3d pos = new Vector3d();
	public final Quaterniond rot = new Quaterniond();
	public final Vector3d vel = new Vector3d();
	public final Vector3d spin = new Vector3d();

	double mass, invMass;
	final Vector3d inertia = new Vector3d(), invInertia = new Vector3d();
	/** The centre of mass in the body frame. */
	public final Vector3d massOffset = new Vector3d();

	/** Body to world, and the inverse inertia in the world frame, kept by {@link #updateFrame()}. */
	final Matrix3d rotation = new Matrix3d();
	final Matrix3d invInertiaWorld = new Matrix3d();

	final Vector3d force = new Vector3d(), torque = new Vector3d();
	/** Velocities that only push the body out of what it sank into, for one substep (split impulses). */
	final Vector3d pushVel = new Vector3d(), pushSpin = new Vector3d();

	private final Vector3d t1 = new Vector3d(), t2 = new Vector3d(), t3 = new Vector3d();
	private final Matrix3d m1 = new Matrix3d();

	public void setMass(double mass, double pitch, double yaw, double roll) {
		this.mass = mass;
		invMass = 1 / mass;
		inertia.set(pitch, yaw, roll);
		invInertia.set(1 / pitch, 1 / yaw, 1 / roll);
		updateFrame();
	}

	public double mass() {
		return mass;
	}

	public void updateFrame() {
		rot.normalize();
		rot.get(rotation);
		m1.set(rotation).transpose();
		invInertiaWorld.set(rotation).scale(invInertia).mul(m1);
	}

	/** A body-frame direction in the world frame. */
	public Vector3d toWorld(Vector3d body, Vector3d dest) {
		return rotation.transform(body, dest);
	}

	public Vector3d toWorld(double x, double y, double z, Vector3d dest) {
		return rotation.transform(dest.set(x, y, z));
	}

	/** A world-frame direction in the body frame. */
	public Vector3d toBody(Vector3d world, Vector3d dest) {
		return rotation.transformTranspose(world, dest);
	}

	/** A body-frame point in the world. */
	public Vector3d pointToWorld(double x, double y, double z, Vector3d dest) {
		return toWorld(x, y, z, dest).add(pos);
	}

	public Vector3d pointToBody(Vector3d world, Vector3d dest) {
		return toBody(dest.set(world).sub(pos), dest);
	}

	/** The centre of mass in the world. */
	public Vector3d massCentre(Vector3d dest) {
		return rotation.transform(massOffset, dest).add(pos);
	}

	/** From the centre of mass to a world point. */
	public Vector3d lever(Vector3d point, Vector3d dest) {
		rotation.transform(massOffset, t3);
		return dest.set(point).sub(pos).sub(t3);
	}

	/** The world velocity of the body at a world point. */
	public Vector3d velocityAt(Vector3d point, Vector3d dest) {
		lever(point, t1);
		return spin.cross(t1, dest).add(vel);
	}

	public void clearForces() {
		force.zero();
		torque.zero();
	}

	public void addForce(Vector3d f) {
		force.add(f);
	}

	/** A turning push about the centre of mass, world frame. */
	public void addTorque(Vector3d t) {
		torque.add(t);
	}

	/** A force at a world point. */
	public void addForceAt(Vector3d f, Vector3d point) {
		force.add(f);
		lever(point, t1).cross(f, t2);
		torque.add(t2);
	}

	/** An impulse at a world point, to the real velocities, or to the push velocities only. */
	public void applyImpulse(Vector3d impulse, Vector3d point, boolean push) {
		Vector3d v = push ? pushVel : vel, w = push ? pushSpin : spin;
		v.fma(invMass, impulse);
		lever(point, t1).cross(impulse, t2);
		invInertiaWorld.transform(t2);
		w.add(t2);
	}

	/** One over the body's effective mass for an impulse along {@code dir} at {@code point}. */
	public double inverseMassAlong(Vector3d point, Vector3d dir) {
		lever(point, t1);
		t1.cross(dir, t2);
		invInertiaWorld.transform(t2);
		t2.cross(t1);
		return invMass + t2.dot(dir);
	}

	/** Gathered forces into velocities over {@code dt}, the spin turned in the body frame with its gyroscopic term. */
	public void integrateForces(double dt) {
		vel.fma(dt * invMass, force);
		Vector3d w = toBody(spin, t1);
		Vector3d tau = toBody(torque, t2);
		double lx = inertia.x * w.x, ly = inertia.y * w.y, lz = inertia.z * w.z;
		// tau - w x L
		double gx = tau.x - (w.y * lz - w.z * ly);
		double gy = tau.y - (w.z * lx - w.x * lz);
		double gz = tau.z - (w.x * ly - w.y * lx);
		w.x += gx * invInertia.x * dt;
		w.y += gy * invInertia.y * dt;
		w.z += gz * invInertia.z * dt;
		toWorld(w, spin);
	}

	/**
	 * Velocities into the pose over {@code dt}, the push velocities with them, which are then spent: the centre of mass
	 * moves and the body turns about it.
	 */
	public void integratePose(double dt) {
		Vector3d centre = massCentre(t3);
		centre.fma(dt, vel).fma(dt, pushVel);
		double wx = spin.x + pushSpin.x, wy = spin.y + pushSpin.y, wz = spin.z + pushSpin.z;
		double angle = Math.sqrt(wx * wx + wy * wy + wz * wz) * dt;
		if (angle > 1e-12) {
			Quaterniond turn = new Quaterniond().fromAxisAngleRad(wx, wy, wz, angle);
			turn.mul(rot, rot);
		}
		pushVel.zero();
		pushSpin.zero();
		updateFrame();
		pos.set(centre).sub(rotation.transform(massOffset, t1));
	}
}
