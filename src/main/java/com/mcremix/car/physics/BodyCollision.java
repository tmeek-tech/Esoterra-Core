package com.mcremix.car.physics;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3d;

/**
 * The car's body against the blocks around it (0.48.0): its collision box, turned however the car is, meeting the
 * blocks' own collision boxes. Contacts are found both ways, points on the car's box inside a block and points of a
 * block's box inside the car's, and pushed apart with impulses: real ones for the velocity (with a little bounce and
 * scraping friction) and push-only ones that move it out of what it sank into without adding speed. Tipped too far for
 * its springs to hold it (0.53.0), its tyres are solid too: points round each one's two sidewalls meet the blocks as
 * the box's do, so a car on its side lies on its tyres rather than through them.
 */
final class BodyCollision {
	static final int MAX_CONTACTS = 24;
	/** Points round each sidewall of a tyre. */
	private static final int TYRE_POINTS = 12;
	private static final double FRICTION = 0.5, BOUNCE = 0.15, BOUNCE_SPEED = 2.0;
	private static final double SLOP = 0.005, PUSH = 0.3;
	private static final int ITERATIONS = 8;

	private final CarSpec spec;
	/** Points on the car's box, body frame. */
	private final List<double[]> samples = new ArrayList<>();
	/** Points round a tyre's sidewalls, from its middle: across, then round. */
	private final double[][] tyre = new double[2 * TYRE_POINTS][];
	private final Contact[] contacts = new Contact[MAX_CONTACTS * 6];
	private int count;

	/** The fastest the body met anything this substep, m/s. */
	double impactSpeed;

	private final Vector3d p = new Vector3d(), q = new Vector3d(), n = new Vector3d(), v = new Vector3d(),
		t = new Vector3d(), j = new Vector3d(), r = new Vector3d();

	static final class Contact {
		final Vector3d point = new Vector3d(), normal = new Vector3d(), friction = new Vector3d();
		double depth, massN, normalImpulse, pushImpulse, target;
		/** Only pushes out, adding no speed and no scrape: a wheel driven past its stop, the axle through the frame. */
		boolean pushOnly;
	}

	BodyCollision(CarSpec spec) {
		this.spec = spec;
		for (int i = 0; i < contacts.length; i++)
			contacts[i] = new Contact();
		double x0 = -spec.halfWidth, x1 = spec.halfWidth, y0 = spec.boxBottom, y1 = spec.boxTop, z0 = spec.boxBack,
			z1 = spec.boxFront;
		// corners and edges
		int nx = steps(x1 - x0, 0.45), ny = steps(y1 - y0, 0.45), nz = steps(z1 - z0, 0.45);
		for (int ix = 0; ix <= nx; ix++)
			for (int iy = 0; iy <= ny; iy++)
				for (int iz = 0; iz <= nz; iz++) {
					int ends = (ix == 0 || ix == nx ? 1 : 0) + (iy == 0 || iy == ny ? 1 : 0) + (iz == 0 || iz == nz ? 1 : 0);
					boolean bottomOrTop = iy == 0 || iy == ny;
					// edges (two coordinates at an end) everywhere; the bottom and top faces filled in
					if (ends >= 2 || bottomOrTop && ends >= 1)
						samples.add(new double[] { x0 + (x1 - x0) * ix / nx, y0 + (y1 - y0) * iy / ny,
							z0 + (z1 - z0) * iz / nz });
				}
		for (int side = 0; side < 2; side++)
			for (int k = 0; k < TYRE_POINTS; k++) {
				// the two sidewalls' points staggered, so between them they go round every half step
				double a = 2 * Math.PI * (k + 0.5 * side) / TYRE_POINTS;
				tyre[side * TYRE_POINTS + k] = new double[] { (side - 0.5) * spec.wheelWidth,
					spec.wheelRadius * Math.cos(a), spec.wheelRadius * Math.sin(a) };
			}
	}

	private static int steps(double length, double spacing) {
		return Math.max(1, (int) Math.ceil(length / spacing));
	}

	/** Finds where the body is in the blocks around it, as it stands, and its tyres too if they are solid. */
	void detect(RigidBody body, CarWorld world, Wheel[] wheels, boolean solidTyres) {
		count = 0;
		// the body's reach in the world
		double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE,
			maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
		for (int c = 0; c < 8; c++) {
			body.pointToWorld((c & 1) == 0 ? -spec.halfWidth : spec.halfWidth,
				(c & 2) == 0 ? spec.boxBottom : spec.boxTop, (c & 4) == 0 ? spec.boxBack : spec.boxFront, p);
			minX = Math.min(minX, p.x);
			minY = Math.min(minY, p.y);
			minZ = Math.min(minZ, p.z);
			maxX = Math.max(maxX, p.x);
			maxY = Math.max(maxY, p.y);
			maxZ = Math.max(maxZ, p.z);
		}
		// the car's points in blocks
		for (double[] s : samples)
			pointInBlocks(body, world, s[0], s[1], s[2]);
		if (solidTyres)
			for (Wheel w : wheels) {
				if (!w.fitted)
					continue;
				double y = w.centreY();
				for (double[] t : tyre)
					pointInBlocks(body, world, w.hardX + t[0], y + t[1], w.hardZ + t[2]);
			}
		// the blocks' points in the car
		int bx0 = floor(minX), bx1 = floor(maxX), by0 = floor(minY) - 1, by1 = floor(maxY), bz0 = floor(minZ),
			bz1 = floor(maxZ);
		for (int bx = bx0; bx <= bx1; bx++)
			for (int by = by0; by <= by1; by++)
				for (int bz = bz0; bz <= bz1; bz++)
					for (Box b : world.boxes(bx, by, bz)) {
						if (b.maxX() < minX || b.minX() > maxX || b.maxY() < minY || b.minY() > maxY
							|| b.maxZ() < minZ || b.minZ() > maxZ)
							continue;
						blockPointsInCar(body, b);
					}
		if (count > MAX_CONTACTS) {
			// keep the deepest
			java.util.Arrays.sort(contacts, 0, count, (a, b) -> Double.compare(b.depth, a.depth));
			count = MAX_CONTACTS;
		}
	}

	/** A point of the car, body frame, in whatever blocks it is in. */
	private void pointInBlocks(RigidBody body, CarWorld world, double x, double y, double z) {
		body.pointToWorld(x, y, z, p);
		int bx = floor(p.x), by = floor(p.y), bz = floor(p.z);
		for (int dy = 0; dy >= -1; dy--)
			for (Box b : world.boxes(bx, by + dy, bz))
				if (b.contains(p.x, p.y, p.z))
					carPointInBlock(world, b, bx, by + dy, bz);
	}

	private void carPointInBlock(CarWorld world, Box b, int bx, int by, int bz) {
		// the shallowest way out through a face that isn't against another full block
		double best = Double.MAX_VALUE;
		double bnx = 0, bny = 1, bnz = 0;
		double[] depth = { p.x - b.minX(), b.maxX() - p.x, p.y - b.minY(), b.maxY() - p.y, p.z - b.minZ(),
			b.maxZ() - p.z };
		int[][] dir = { { -1, 0, 0 }, { 1, 0, 0 }, { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 } };
		for (int f = 0; f < 6; f++) {
			if (depth[f] >= best)
				continue;
			if (covered(world, b, f, bx + dir[f][0], by + dir[f][1], bz + dir[f][2]))
				continue;
			best = depth[f];
			bnx = dir[f][0];
			bny = dir[f][1];
			bnz = dir[f][2];
		}
		if (best == Double.MAX_VALUE)
			best = depth[3]; // deep in solid ground: up
		add(p, bnx, bny, bnz, best);
	}

	/** Whether a box's face is against a full block, so nothing can be pushed out through it. */
	private static boolean covered(CarWorld world, Box b, int face, int nx, int ny, int nz) {
		// only a face on the cell's edge can be covered
		boolean onEdge = switch (face) {
			case 0 -> b.minX() <= nx + 1 + 1e-6 && b.minX() >= nx + 1 - 1e-6;
			case 1 -> b.maxX() >= nx - 1e-6 && b.maxX() <= nx + 1e-6;
			case 2 -> b.minY() <= ny + 1 + 1e-6 && b.minY() >= ny + 1 - 1e-6;
			case 3 -> b.maxY() >= ny - 1e-6 && b.maxY() <= ny + 1e-6;
			case 4 -> b.minZ() <= nz + 1 + 1e-6 && b.minZ() >= nz + 1 - 1e-6;
			default -> b.maxZ() >= nz - 1e-6 && b.maxZ() <= nz + 1e-6;
		};
		if (!onEdge)
			return false;
		for (Box o : world.boxes(nx, ny, nz))
			if (o.isFullCell(nx, ny, nz))
				return true;
		return false;
	}

	private void blockPointsInCar(RigidBody body, Box b) {
		double sx = b.maxX() - b.minX(), sy = b.maxY() - b.minY(), sz = b.maxZ() - b.minZ();
		int nx = steps(sx, 0.34), ny = steps(sy, 0.34), nz = steps(sz, 0.34);
		for (int ix = 0; ix <= nx; ix++)
			for (int iy = 0; iy <= ny; iy++)
				for (int iz = 0; iz <= nz; iz++) {
					int ends = (ix == 0 || ix == nx ? 1 : 0) + (iy == 0 || iy == ny ? 1 : 0) + (iz == 0 || iz == nz ? 1 : 0);
					if (ends < 2)
						continue;
					q.set(b.minX() + sx * ix / nx, b.minY() + sy * iy / ny, b.minZ() + sz * iz / nz);
					body.pointToBody(q, v);
					double[] depth = { v.x + spec.halfWidth, spec.halfWidth - v.x, v.y - spec.boxBottom,
						spec.boxTop - v.y, v.z - spec.boxBack, spec.boxFront - v.z };
					int f = -1;
					double best = Double.MAX_VALUE;
					for (int i = 0; i < 6; i++) {
						if (depth[i] <= 0) {
							f = -1;
							break;
						}
						if (depth[i] < best) {
							best = depth[i];
							f = i;
						}
					}
					if (f < 0)
						continue;
					// the car moves so the point leaves through that face: against the face's outward normal
					double ox = f == 0 ? -1 : f == 1 ? 1 : 0, oy = f == 2 ? -1 : f == 3 ? 1 : 0,
						oz = f == 4 ? -1 : f == 5 ? 1 : 0;
					body.toWorld(-ox, -oy, -oz, n);
					add(q, n.x, n.y, n.z, best);
				}
	}

	private void add(Vector3d point, double nx, double ny, double nz, double depth) {
		if (count >= contacts.length)
			return;
		Contact c = contacts[count++];
		c.point.set(point);
		c.normal.set(nx, ny, nz);
		c.depth = depth;
		c.pushOnly = false;
	}

	/**
	 * A wheel squashed past its stop, {@code depth} deep, as when the car is set down in the ground: the body is pushed
	 * up at its hardpoint as it is out of a wall, which adds no speed, rather than sprung out of it.
	 */
	void addBottomed(Vector3d point, double depth) {
		if (count >= contacts.length)
			return;
		add(point, 0, 1, 0, depth);
		contacts[count - 1].pushOnly = true;
	}

	int count() {
		return count;
	}

	/** Pushes the body out of what it touches, over a substep of {@code dt}. */
	void solve(RigidBody body, double dt) {
		impactSpeed = 0;
		if (count == 0)
			return;
		for (int i = 0; i < count; i++) {
			Contact c = contacts[i];
			c.massN = 1 / body.inverseMassAlong(c.point, c.normal);
			c.normalImpulse = 0;
			c.pushImpulse = 0;
			c.friction.zero();
			if (c.pushOnly)
				continue;
			body.velocityAt(c.point, v);
			double vn = v.dot(c.normal);
			c.target = vn < -BOUNCE_SPEED ? -BOUNCE * vn : 0;
			if (vn < 0)
				impactSpeed = Math.max(impactSpeed, -vn);
		}
		for (int it = 0; it < ITERATIONS; it++)
			for (int i = 0; i < count; i++) {
				Contact c = contacts[i];
				if (c.pushOnly) {
					push(body, c, dt);
					continue;
				}
				// along the normal
				body.velocityAt(c.point, v);
				double vn = v.dot(c.normal);
				double jn = (c.target - vn) * c.massN;
				double old = c.normalImpulse;
				c.normalImpulse = Math.max(0, old + jn);
				jn = c.normalImpulse - old;
				if (jn != 0)
					body.applyImpulse(j.set(c.normal).mul(jn), c.point, false);
				// scraping friction
				body.velocityAt(c.point, v);
				vn = v.dot(c.normal);
				t.set(v).fma(-vn, c.normal);
				double vt = t.length();
				if (vt > 1e-6) {
					t.div(vt);
					double mt = 1 / body.inverseMassAlong(c.point, t);
					j.set(t).mul(-vt * mt);
					r.set(c.friction);
					c.friction.add(j);
					double max = FRICTION * c.normalImpulse;
					double len = c.friction.length();
					if (len > max)
						c.friction.mul(max / len);
					j.set(c.friction).sub(r);
					body.applyImpulse(j, c.point, false);
				}
				push(body, c, dt);
			}
	}

	/** Out of the ground, by push velocity only. */
	private void push(RigidBody body, Contact c, double dt) {
		body.lever(c.point, r);
		body.pushSpin.cross(r, v).add(body.pushVel);
		double pn = v.dot(c.normal);
		double want = PUSH * Math.max(0, c.depth - SLOP) / dt;
		double jp = (want - pn) * c.massN;
		double oldP = c.pushImpulse;
		c.pushImpulse = Math.max(0, oldP + jp);
		jp = c.pushImpulse - oldP;
		if (jp != 0)
			body.applyImpulse(j.set(c.normal).mul(jp), c.point, true);
	}

	private static int floor(double v) {
		int i = (int) v;
		return v < i ? i - 1 : i;
	}
}
